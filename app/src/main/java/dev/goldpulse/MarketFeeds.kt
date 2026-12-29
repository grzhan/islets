package dev.goldpulse

import android.util.Log
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

private val marketStamp=DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ",Locale.US)
private val chinaStamp=DateTimeFormatter.ofPattern("yyyyMMddHHmmss",Locale.US)
private const val cnbc="https://quote.cnbc.com/quote-html-webservice/restQuote/symbolType/symbol"
private const val charts="https://ts-api.cnbc.com/harmony/app/charts"
private const val qq="https://web.ifzq.gtimg.cn/appstock/app"
private fun fetchJson(url:String)=JSONObject(remoteText(url))
private inline fun <T> optionalFeed(tag:String,block:()->T):T?=try {block()}
    catch(cancel:CancellationException){throw cancel}
    catch(e:Exception){Log.w("IsletsMarket","$tag ${e.javaClass.simpleName}");null}
private fun JSONObject.price(key:String)=getString(key).replace(",","").toDouble().also{require(goodPrice(it))}
private fun Instrument.validMinute(t:Long,date:LocalDate):Boolean {
    val at=Instant.ofEpochSecond(t).atZone(sessionZone)
    val minute=at.hour*60+at.minute
    if(future) {
        val start=when {grain->20*60;board=="ICE"->19*60;else->18*60}
        return (at.toLocalDate()==date.minusDays(1) && minute>=start) ||
            (at.toLocalDate()==date && minute<=closeHour*60+if(grain)20 else 0)
    }
    if(at.toLocalDate()!=date || minute<570)return false
    return when {
        us->minute<=960
        hongKong->minute<=720 || minute in 780..970
        else->minute<=690 || minute in 780..900
    }
}
internal fun parseCnbc(a:Instrument,d:JSONObject):Quote {
    require((a.us || a.future) && d.getInt("code")==0 && d.getString("symbol")==a.vendorId)
    require(d.getString("currencyCode")=="USD")
    if(a.future) {
        require(d.getString("subType")=="Future")
        val prefix=a.vendorId.removePrefix("@").substringBefore('.')
        require(d.getString("altSymbol").startsWith(prefix))
        val exchange=d.getString("exchange")
        require(when(a.board) {
            "COMEX"->exchange.startsWith("CEC") || exchange.contains("COMEX")
            "CBOT"->exchange.contains("Chicago Board of Trade")
            "NYMEX"->exchange.contains("New York Mercantile")
            "ICE"->exchange.contains("Intercontinental")
            else->false
        })
    } else {
        require(d.getString("type")==if(a.index)"INDEX" else "STOCK")
        require(a.index || d.optString("countryCode")=="US")
    }
    val ts=OffsetDateTime.parse(d.getString("last_time"),marketStamp).toEpochSecond()
    val px=d.price("last")
    val prev=d.price(if(a.future)"settlePrice" else "previous_day_closing")
    return Quote(a,ts,px,prev,d.price("high"),d.price("low"),listOf(Tick(ts,px)),"CNBC",
        d.getString("altSymbol"),d.getString("issue_id"),d.getString("name"),
        !a.future && d.optBoolean("realTime") && d.optString("curmktstatus")=="REG_MKT")
}
private fun chart(q:Quote,span:String):JSONArray {
    val id=q.asset.vendorId
    val data=fetchJson("$charts/$span.json?symbol=${enc(id)}")
    require(data.getJSONObject("requestDetails").getString("symbol")==id)
    val b=data.getJSONObject("barData")
    // Short series identify a contract. Daily series use the provider's numeric issue ID.
    val got=b.getString("symbol").removePrefix("/")
    require(got==q.contract || got==q.issue)
    return b.getJSONArray("priceBars").also{check(it.length()>0)}
}
internal fun cnbcQuote(a:Instrument,prior:Quote?=null,reload:Boolean=true):Quote {
    val d=fetchJson("$cnbc?symbols=${enc(a.vendorId)}&requestMethod=itv&output=json")
        .getJSONObject("FormattedQuoteResult").getJSONArray("FormattedQuote").getJSONObject(0)
    val q=parseCnbc(a,d)
    val previous=prior?.takeIf{it.identity==q.identity && it.session==q.session &&
        it.time<=q.time && it.previous==q.previous && it.ticks.size>1}
    var ticks=previous?.ticks.orEmpty()
    if(reload || previous==null || q.time-previous.time>150) {
        val points=optionalFeed("CNBC day") {
            val ar=chart(q,"1D")
            buildList {
                for(i in 0 until ar.length()){
                    val row=ar.getJSONObject(i)
                    val t=row.getLong("tradeTimeinMills")/1000
                    if(t+60<q.time && a.validMinute(t,q.session))add(Tick(t+60,row.optDouble("close")))
                }
            }
        }
        if(!points.isNullOrEmpty())ticks=points
    }
    return q.copy(ticks=lastTicks(ticks,q.time,q.last))
}
private fun cnbcHistory(q:Quote):History {
    val a=q.asset
    val hours=optionalFeed("CNBC 5D") {
        val ar=chart(q,"5D")
        val out=sortedMapOf<Long,Tick>()
        for(i in 0 until ar.length()) {
            val row=ar.getJSONObject(i)
            val t=row.getLong("tradeTimeinMills")/1000
            val start=Instant.ofEpochSecond(t).atZone(eastern)
            if(a.us && start.hour*60+start.minute !in 570 until 960)continue
            val end=t+300
            val px=row.optDouble("close")
            if(end<q.time && goodPrice(px))out[t/3600]=Tick(end,px)
        }
        out.values.toList()
    }.orEmpty()
    val days=optionalFeed("CNBC 1M") {
        val ar=chart(q,"1M")
        buildList {
            for(i in 0 until ar.length()){
                val row=ar.getJSONObject(i)
                val date=LocalDate.parse(row.getString("tradeTime").take(8),DateTimeFormatter.BASIC_ISO_DATE)
                if(date>=q.session)continue
                add(Tick(date.atTime(a.closeHour,if(a.grain)20 else 0).atZone(eastern).toEpochSecond(),row.optDouble("close")))
            }
        }
    }.orEmpty()
    return History(q.identity,q.time/3600,hours,sortedTicks(days))
}

private fun tencentCode(asset:Instrument)=when {
    !asset.us->asset.code
    asset.code=="SPX"->"us.INX"
    else->"us"+asset.vendorId
}
private fun tencentData(asset:Instrument,daily:Boolean,contract:String=""):JSONObject {
    val k=if(asset.us && daily)"us"+contract else tencentCode(asset)
    val path=if(daily)"fqkline/get?param=$k,day,,,60," else if(asset.us)"usMinute/query?code=$k" else "minute/query?code=$k"
    val j=fetchJson("$qq/$path")
    require(j.getInt("code")==0)
    return j.getJSONObject("data").getJSONObject(k)
}
// Some equities use a second currency on the same exchange. The quote row identifies it.
internal fun tencentUnit(a:Instrument,field:(Int)->String):String {
    if(!a.china)return a.quotedUnit
    if(!a.hongKong && field(61).isNotBlank())require((field(61)=="ZS")==a.index)
    if(a.index)return "点"
    return field(if(a.hongKong)75 else 82).ifBlank {
        require(a in chinaListings)
        a.quotedUnit
    }
}
internal fun parseTencent(a:Instrument,d:JSONObject):Quote {
    require(a.china || a.us)
    val id=tencentCode(a)
    val fields=d.getJSONObject("qt").getJSONArray(id)
    val resolved=fields.getString(2)
    val match=id.drop(2)
    if(a.us && !a.index)require(resolved==match || resolved.startsWith(match+".") && resolved.matches(Regex("[A-Z.]{1,14}")))
    else require(resolved==match)
    val stamp=fields.getString(30).filter(Char::isDigit)
    val at=LocalDateTime.parse(stamp,chinaStamp).atZone(a.sessionZone)
    val ts=at.toEpochSecond()
    val series=d.getJSONObject("data")
    val day=LocalDate.parse(series.getString("date"),DateTimeFormatter.BASIC_ISO_DATE)
    val px=fields.getDouble(3)
    val ar=series.getJSONArray("data")
    val rows=mutableListOf<Tick>()
    if(day==at.toLocalDate())for(i in 0 until ar.length()) {
        val parts=ar.getString(i).split(' ')
        val hm=parts.first().toIntOrNull()?:continue
        val value=parts.getOrNull(1)?.toDoubleOrNull()?:continue
        if(hm%100>59 || hm !in 0..2359)continue
        val t=day.atTime(hm/100,hm%100).atZone(a.sessionZone).toEpochSecond()
        if(t<=ts && a.validMinute(t,day))rows.add(Tick(t,value))
    }
    return Quote(a,ts,px,fields.getDouble(4),fields.getDouble(33),fields.getDouble(34),lastTicks(rows,ts,px),
        "腾讯证券",contract=if(a.us)resolved else "",official=fields.getString(1),
        unit=tencentUnit(a){fields.optString(it)})
}
internal fun tencentQuote(a:Instrument)=parseTencent(a,tencentData(a,false)).also{
    require(nowSecs()-it.time<=15*86400L) // Do not accept delisted or discontinued aliases.
}
private fun tencentHistory(q:Quote):History {
    val d=tencentData(q.asset,true,q.contract)
    val key=if(q.asset.us)"us"+q.contract else q.asset.code
    // Request keys can be echoed even for the wrong instrument. Check the actual returned symbol.
    require(d.getJSONObject("qt").getJSONArray(key).getString(2)==key.drop(2))
    val ar=d.getJSONArray("day")
    val out=mutableListOf<Tick>()
    for(i in 0 until ar.length()) {
        val row=ar.getJSONArray(i)
        val date=LocalDate.parse(row.getString(0))
        if(date<q.session)out.add(Tick(date.atTime(q.asset.closeHour,0).atZone(q.asset.sessionZone).toEpochSecond(),row.optDouble(2)))
    }
    return History(q.identity,q.time/3600,emptyList(),sortedTicks(out))
}

private fun yahooResult(a:Instrument,daily:Boolean):JSONObject {
    require(a.alternate.isNotEmpty())
    val args=if(daily)"range=3mo&interval=60m" else "range=1d&interval=1m"
    val url="https://query1.finance.yahoo.com/v8/finance/chart/${enc(a.alternate)}?$args"
    val data=fetchJson(url).getJSONObject("chart").getJSONArray("result").getJSONObject(0)
    val m=data.getJSONObject("meta")
    require(m.getString("symbol")==a.alternate)
    val type=m.getString("instrumentType")
    val currency=when {a.china && !a.index->a.unit;a.hongKong->"HKD";a.china->"CNY";a.grain->"USX";else->"USD"}
    require(m.getString("currency")==currency)
    when {
        a.future->{
            val exchange=when(a.board){"COMEX"->"CMX";"NYMEX"->"NYM";"CBOT"->"CBT";else->error("venue")}
            require(type=="FUTURE" && m.getString("exchangeName")==exchange)
        }
        a.index->require(type=="INDEX")
        else->require(type in setOf("EQUITY","ETF"))
    }
    return data
}
private fun yahooBars(d:JSONObject,step:Long,until:Long):List<Tick> {
    val ts=d.getJSONArray("timestamp")
    val close=d.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close")
    return sortedTicks(buildList {
        for(i in 0 until ts.length()){
            val end=ts.getLong(i)+step
            if(end<until)add(Tick(end,close.optDouble(i)))
        }
    })
}
internal fun yahooQuote(a:Instrument):Quote {
    val d=yahooResult(a,false)
    val m=d.getJSONObject("meta")
    val ts=m.getLong("regularMarketTime")
    val px=m.getDouble("regularMarketPrice")
    val rows=yahooBars(d,60,ts)
    return Quote(a,ts,px,m.getDouble("chartPreviousClose"),m.getDouble("regularMarketDayHigh"),
        m.getDouble("regularMarketDayLow"),rows+Tick(ts,px),"Yahoo Finance",
        if(a.future)a.alternate else "",official=m.optString("shortName"))
}

// Keep the previous fallback for GC. Eastmoney's GC00Y is quoted in USD per troy ounce.
private fun eastGold(path:String):JSONObject {
    val u="https://push2his.eastmoney.com/api/qt/stock/$path"
    val conn=java.net.URL(u).openConnection() as javax.net.ssl.HttpsURLConnection
    try {
        conn.connectTimeout=4200;conn.readTimeout=5700
        conn.setRequestProperty("Referer","https://quote.eastmoney.com/")
        require(conn.responseCode==200 && conn.contentLengthLong<=1048576)
        val d=conn.inputStream.bufferedReader().use {JSONObject(it.readText())}.getJSONObject("data")
        require(d.getString("code")=="GC00Y" && d.getInt("market")==101)
        return d
    } finally {conn.disconnect()}
}
private const val eastFields="secid=101.GC00Y&fields1=f1,f2,f3,f4,f5,f6,f7,f8,f9,f10,f11,f12,f13,f14&fields2=f51,f52,f53,f54,f55,f56,f57,f58"
internal fun eastQuote(a:Instrument):Quote {
    require(a==commodities.first())
    val d=eastGold("trends2/get?$eastFields&ndays=1")
    val ts=d.getLong("time")
    val ar=d.getJSONArray("trends")
    val fmt=DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    val rows=mutableListOf<Tick>()
    var high=0.0;var low=Double.MAX_VALUE
    for(i in 0 until ar.length()){
        val b=ar.getString(i).split(',')
        val t=LocalDateTime.parse(b[0],fmt).atZone(shanghai).toEpochSecond()
        val c=b[2].toDoubleOrNull()?.takeIf(::goodPrice)?:continue
        if(t>ts+90)continue
        high=maxOf(high,b[3].toDoubleOrNull()?.takeIf(::goodPrice)?:c)
        low=minOf(low,b[4].toDoubleOrNull()?.takeIf(::goodPrice)?:c)
        rows.add(Tick(minOf(t,ts),c))
    }
    require(ts-rows.last().time in 0L..300L)
    val px=rows.last().px
    return Quote(a,ts,px,d.getDouble("preSettlement"),high,low,lastTicks(rows,ts,px),"东方财富","GC00Y")
}
private fun eastHistory(q:Quote):History {
    val ar=eastGold("kline/get?$eastFields,f59,f60,f61&fqt=0&end=20500101&lmt=75&klt=101").getJSONArray("klines")
    val rows=buildList {
        for(i in 0 until ar.length()) {
            val b=ar.getString(i).split(',')
            val day=LocalDate.parse(b[0])
            if(day<q.session)add(Tick(day.atStartOfDay(shanghai).toEpochSecond(),b[2].toDouble()))
        }
    }
    return History(q.identity,q.time/3600,emptyList(),sortedTicks(rows))
}

internal suspend fun fetchQuote(a:Instrument,previous:Quote?,reload:Boolean):Quote=withContext(Dispatchers.IO) {
    require(!a.coin)
    val q=optionalFeed("Primary"){
        if(a.china)tencentQuote(a) else cnbcQuote(a,previous,reload)
    }
    if(q!=null)return@withContext q
    ensureActive()
    if(a.us)optionalFeed("Tencent"){tencentQuote(a)}?.let{return@withContext it}
    ensureActive()
    val alternate=optionalFeed("Yahoo"){yahooQuote(a)}
    if(alternate!=null)return@withContext alternate
    ensureActive()
    if(a==commodities.first())eastQuote(a) else error("行情暂不可用")
}
internal suspend fun fetchHistory(q:Quote):History=withContext(Dispatchers.IO) {
    val h=when(q.source) {
        "CNBC"->cnbcHistory(q)
        "腾讯证券"->tencentHistory(q)
        "东方财富"->eastHistory(q)
        "Yahoo Finance"->History(q.identity,q.time/3600,yahooBars(yahooResult(q.asset,true),3600,q.time),emptyList())
        else->error("未知行情源")
    }
    check(chartPoints(q,PeriodView.WEEK,h).isNotEmpty() || chartPoints(q,PeriodView.MONTH,h).isNotEmpty())
    h
}
