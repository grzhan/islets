package dev.goldpulse

import java.io.File
import java.net.URL
import java.time.*
import java.time.format.DateTimeFormatter
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject
import android.util.Log
import kotlinx.coroutines.*

data class Tick(val time: Long, val px: Double)
enum class PeriodView(val label: String, val historical: Boolean = false) {
    HOUR("1 小时"), DAY("日内"), WEEK("近一周",true), MONTH("近一月",true)
}
data class History(val source: String, val rows: List<Tick>, val quoteHour: Long, val daily: List<Tick>)
data class Quote(val time: Long, val last: Double, val previous: Double, val high: Double,
                 val low: Double, val ticks: List<Tick>, val source: String) {
    init {
        require(time in 1600000000..(System.currentTimeMillis()/1000+120))
        require(listOf(last, previous, high, low).all { it.isFinite() && it > 0 })
        require(high >= low && ticks.isNotEmpty())
    }
}
val shanghai: ZoneId = ZoneId.of("Asia/Shanghai")
private val minute = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
private const val EAST = "https://push2his.eastmoney.com/api/qt/stock/trends2/get?secid=101.GC00Y&fields1=f1,f2,f3,f4,f5,f6,f7,f8,f9,f10,f11,f12,f13,f14&fields2=f51,f52,f53,f54,f55,f56,f57,f58&ndays=1"
private const val SNAPSHOT = "https://push2.eastmoney.com/api/qt/stock/get?secid=101.GC00Y&fields=f43,f44,f45,f46,f57,f58,f59,f60,f86,f124,f169,f170&fltt=2"
private const val YAHOO = "https://query1.finance.yahoo.com/v8/finance/chart/GC%3DF?range=1d&interval=1m"

// Private, replaceable, one file per feed. No tokens or device identifiers are stored.
private fun cachedFile(folder:File,url:String) = File(folder,when (url) {
    CNBC -> "cnbc.json"
    CNBC_DAY -> "cnbc-day.json"
    CNBC_WEEK -> "cnbc-week.json"
    CNBC_LONG -> "cnbc-long.json"
    EAST -> "east.json"
    SNAPSHOT -> "snapshot.json"
    YAHOO -> "yahoo.json"
    EAST_BARS -> "east-bars.json"
    YAHOO_BARS -> "yahoo-bars.json"
    else -> "east-days.json"
})

private fun readJson(folder:File,url: String, fromCache:Boolean=false): JSONObject {
    val file=cachedFile(folder,url)
    if (fromCache) return JSONObject(file.readText())
    val c = URL(url).openConnection() as HttpsURLConnection
    return try {
        c.connectTimeout = 4800
        c.readTimeout = 6500
        c.useCaches = false
        c.setRequestProperty("User-Agent", "Islets/2.1")
        c.setRequestProperty("Accept", "application/json")
        if (url.startsWith("https://push2")) c.setRequestProperty("Referer", "https://quote.eastmoney.com/")
        check(c.responseCode == 200) { "HTTP " + c.responseCode }
        val raw=c.inputStream.bufferedReader().use { it.readText() }
        val obj=JSONObject(raw)
        if (obj.has("barData") || obj.has("FormattedQuoteResult") || obj.optJSONObject("data")!=null ||
            obj.optJSONObject("chart")?.optJSONArray("result")?.optJSONObject(0)!=null) {
            runCatching {
                // Keep full cached history if the upstream response is truncated.
                if (url==EAST_BARS && file.exists() && obj.getJSONObject("data").getJSONArray("klines").length()<560) {
                    val prior=JSONObject(file.readText()).getJSONObject("data").getJSONArray("klines")
                    val current=obj.getJSONObject("data").getJSONArray("klines")
                    val combined=sortedMapOf<String,String>()
                    for (a in listOf(prior,current)) for (i in 0 until a.length()) {
                        val bar=a.getString(i)
                        combined[bar.substringBefore(',')]=bar
                    }
                    obj.getJSONObject("data").put("klines",org.json.JSONArray(combined.values.toList().takeLast(1024)))
                }
                val tmp=File(folder,file.name+".tmp")
                tmp.writeText(if (url==EAST_BARS) obj.toString() else raw)
                tmp.renameTo(file)
            }
        }
        obj
    } finally { c.disconnect() }
}

// One set of completed hourly bars covers both rolling periods, including long weekends.
private const val EAST_BARS = "https://push2his.eastmoney.com/api/qt/stock/kline/get?secid=101.GC00Y&fields1=f1,f2,f3,f4,f5,f6,f7,f8&fields2=f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61&fqt=0&end=20500101&lmt=1024&klt=60"
private const val YAHOO_BARS = "https://query1.finance.yahoo.com/v8/finance/chart/GC%3DF?range=3mo&interval=60m"

suspend fun fetchHistory(q: Quote,folder: File,fromCache:Boolean=false): History = withContext(Dispatchers.IO) {
    val bars = sortedMapOf<Long,Double>()
    val daily = mutableListOf<Tick>()
    fun add(t:Long, v:Double) {
        if (t < q.time && v.isFinite() && v > 0) bars[t] = v
    }
    if (q.source == "CNBC") {
        try {
            val a=gcBars(folder,CNBC_WEEK,fromCache)
            for(i in 0 until a.length()) {
                val row=a.getJSONObject(i)
                val t=row.getLong("tradeTimeinMills")/1000
                // Only use completed five-minute samples for the hourly chart.
                if(t%3600L==3300L) add(t+300,row.getDouble("close"))
            }
        } catch(e:Exception) {
            if(e is CancellationException) throw e
            Log.w("GoldPulse","CNBC weekly: ${e.message}")
        }
        val days=gcBars(folder,CNBC_LONG,fromCache)
        for(i in 0 until days.length()) {
            val row=days.getJSONObject(i)
            val close=row.getDouble("close")
            val t=row.getLong("tradeTimeinMills")/1000+17*3600
            if(t<q.time && close.isFinite() && close>0) daily.add(Tick(t,close))
        }
    } else if (q.source == "东方财富") {
        fun eastRows(url:String): org.json.JSONArray {
            val d=readJson(folder,url,fromCache).getJSONObject("data")
            require(d.getString("code")=="GC00Y" && d.getInt("market")==101)
            return d.getJSONArray("klines")
        }
        try {
            val a=eastRows(EAST_BARS)
            for (i in 0 until a.length()) {
                val row=a.getString(i).split(',')
                val end=LocalDateTime.parse(row[0],minute).atZone(shanghai).toEpochSecond()
                add(end,row[2].toDoubleOrNull() ?: continue)
            }
        } catch (e:Exception) {
            if(e is CancellationException) throw e
            Log.w("GoldPulse","Hourly bars: ${e.message}")
        }
        // Some responses cover just a few sessions. Fall back to a whole daily series
        // from the same contract instead of stitching together different intervals.
        if (bars.isEmpty() || bars.firstKey()>q.time-32L*86400 || bars.lastKey()<q.time-4L*86400) {
            try {
                val days=eastRows(EAST_BARS.substringBefore("&lmt=")+"&lmt=100&klt=101")
                val currentSession=Instant.ofEpochSecond(q.ticks.first().time).atZone(shanghai).toLocalDate()
                for (i in 0 until days.length()) {
                    val row=days.getString(i).split(',')
                    val date=LocalDate.parse(row[0])
                    val px=row[2].toDoubleOrNull() ?: continue
                    if(date < currentSession && px>0 && px.isFinite())
                        daily.add(Tick(date.atStartOfDay(shanghai).toEpochSecond(),px))
                }
            } catch (e:Exception) {
                if(e is CancellationException) throw e
                Log.w("GoldPulse","Daily bars: ${e.message}")
            }
        }
    } else {
        val raw=readJson(folder,YAHOO_BARS,fromCache)
        val d=raw.getJSONObject("chart").getJSONArray("result").getJSONObject(0)
        val m=d.getJSONObject("meta")
        require(m.getString("symbol")=="GC=F" && m.getString("exchangeName")=="CMX" &&
            m.getString("instrumentType")=="FUTURE" && m.getString("currency")=="USD")
        val ts=d.getJSONArray("timestamp")
        val values=d.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close")
        // Yahoo timestamps mark the start of each bar.
        for (i in 0 until ts.length()) add(ts.getLong(i)+3600,values.optDouble(i))
    }
    val result=History(q.source,bars.map { Tick(it.key,it.value) },q.time/3600,daily)
    require(chartPoints(q,PeriodView.WEEK,result).isNotEmpty() ||
        chartPoints(q,PeriodView.MONTH,result).isNotEmpty())
    result
}

fun rangeStart(time:Long, period:PeriodView):Long {
    val end=Instant.ofEpochSecond(time).atZone(shanghai)
    return (if(period==PeriodView.WEEK) end.minusWeeks(1) else end.minusMonths(1)).toEpochSecond()
}

fun History.hourlyFor(q:Quote, period:PeriodView):Boolean =
    rows.isNotEmpty() && rows.first().time <= rangeStart(q.time,period) && q.time-rows.last().time<=4L*86400

fun chartPoints(q:Quote, period:PeriodView, history:History?):List<Tick> {
    if (period == PeriodView.DAY) return q.ticks
    if (period == PeriodView.HOUR) return q.ticks.filter { it.time >= q.time-3600 }
    if (history == null || history.source != q.source) return emptyList()
    val hourly=history.hourlyFor(q,period)
    val series=if(hourly) history.rows else history.daily
    val from=rangeStart(q.time,period)
    if (series.isEmpty() || series.first().time>from || q.time-series.last().time>5L*86400) return emptyList()
    val rows=series.filter { it.time >= from && it.time < q.time }
    if (rows.isEmpty()) return emptyList()
    return rows + Tick(q.time,q.last)
}
private fun east(folder:File,fromCache:Boolean=false): Quote {
    val d = readJson(folder,EAST,fromCache).getJSONObject("data")
    require(d.getString("code") == "GC00Y" && d.getInt("market") == 101)
    val ts = d.getLong("time")
    val arr = d.getJSONArray("trends")
    val rows = mutableListOf<Tick>()
    var hi = 0.0
    var lo = Double.MAX_VALUE
    for (i in 0 until arr.length()) {
        val a = arr.getString(i).split(',')
        val close = a[2].toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() } ?: continue
        hi = maxOf(hi, close, a[3].toDoubleOrNull() ?: close)
        lo = minOf(lo, close, a[4].toDoubleOrNull()?.takeIf { it > 0 } ?: close)
        // Eastmoney labels bars by end minute. Use the actual exchange timestamp on the live edge.
        val end = LocalDateTime.parse(a[0], minute).atZone(shanghai).toEpochSecond()
        if (end <= ts + 90) rows.add(Tick(minOf(end, ts), close))
    }
    require(rows.isNotEmpty() && ts - rows.last().time < 300)
    rows[rows.lastIndex] = rows.last().copy(time=ts)
    return Quote(ts,rows.last().px,d.getDouble("preSettlement"),hi,lo,rows,"东方财富")
}
private fun yahoo(folder:File,fromCache:Boolean=false): Quote {
    val raw=readJson(folder,YAHOO,fromCache)
    val d = raw.getJSONObject("chart").getJSONArray("result").getJSONObject(0)
    val m = d.getJSONObject("meta")
    require(m.getString("symbol") == "GC=F" && m.getString("exchangeName") == "CMX" &&
            m.getString("instrumentType") == "FUTURE" && m.getString("currency") == "USD")
    val ts = m.getLong("regularMarketTime")
    val last = m.getDouble("regularMarketPrice")
    val times = d.getJSONArray("timestamp")
    val close = d.getJSONObject("indicators").getJSONArray("quote").getJSONObject(0).getJSONArray("close")
    val rows = mutableListOf<Tick>()
    for (i in 0 until times.length()) {
        val v = close.optDouble(i)
        val t = times.getLong(i)
        if (v.isFinite() && v > 0 && t < ts) rows.add(Tick(t, v))
    }
    rows.add(Tick(ts, last))
    return Quote(ts,last,m.getDouble("chartPreviousClose"),m.getDouble("regularMarketDayHigh"),
        m.getDouble("regularMarketDayLow"),rows,"Yahoo Finance")
}

private const val CNBC="https://quote.cnbc.com/quote-html-webservice/restQuote/symbolType/symbol?symbols=%40GC.1&requestMethod=itv&output=json"
private const val CHART="https://ts-api.cnbc.com/harmony/app/charts/"
private const val CNBC_DAY=CHART+"1D.json?symbol=%40GC.1"
private const val CNBC_WEEK=CHART+"5D.json?symbol=%40GC.1"
private const val CNBC_LONG=CHART+"1M.json?symbol=%40GC.1"
private val newYork=ZoneId.of("America/New_York")
private fun gcBars(folder:File,url:String,cached:Boolean,contract:String?=null):org.json.JSONArray {
    val j=readJson(folder,url,cached)
    require(j.getJSONObject("requestDetails").getString("symbol")=="@GC.1")
    val d=j.getJSONObject("barData")
    require(d.getString("companyName").contains("Gold COMEX"))
    if(contract!=null) require(d.getString("symbol")==contract)
    return d.getJSONArray("priceBars")
}

private fun cnbc(folder:File,latest:Quote?,reload:Boolean,cached:Boolean=false):Quote {
    val d=readJson(folder,CNBC,cached).getJSONObject("FormattedQuoteResult")
        .getJSONArray("FormattedQuote").getJSONObject(0)
    require(d.getInt("code")==0 && d.getString("symbol")=="@GC.1" &&
        d.getString("subType")=="Future" && d.getString("currencyCode")=="USD" &&
        d.getString("name").contains("Gold COMEX"))
    val ts=OffsetDateTime.parse(d.getString("last_time"),DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSZ")).toEpochSecond()
    fun price(key:String)=d.getString(key).replace(",","").toDouble()
    val last=price("last")
    val settlement=price("settlePrice")
    val local=Instant.ofEpochSecond(ts).atZone(newYork)
    val start=local.minusHours(18).toLocalDate().atTime(18,0).atZone(newYork).toEpochSecond()
    val prior=latest?.takeIf { it.source=="CNBC" && it.previous==settlement && it.time>=start }
    val points=sortedMapOf<Long,Double>()
    if(reload || prior==null || prior.ticks.size<2) {
        try {
            val rows=gcBars(folder,CNBC_DAY,cached,d.getString("altSymbol"))
            for(i in 0 until rows.length()) {
                val bar=rows.getJSONObject(i)
                val end=bar.getLong("tradeTimeinMills")/1000+60
                val px=bar.getDouble("close")
                if(end>start && end<ts && px.isFinite() && px>0) points[end]=px
            }
        } catch(e:Exception) {
            if(e is CancellationException) throw e
            Log.w("GoldPulse","CNBC day: ${e.message}")
        }
    }
    if(points.isEmpty()) prior?.ticks?.forEach { if(it.time<ts) points[it.time]=it.px }
    points[ts]=last
    return Quote(ts,last,settlement,price("high"),price("low"),points.map { Tick(it.key,it.value) },"CNBC")
}
// A small quote request can keep the latest price moving while the intraday chart is cached.
private fun snapshot(folder:File, latest:Quote?, cached:Boolean=false):Quote {
    val d=readJson(folder,SNAPSHOT,cached).getJSONObject("data")
    require(d.getString("f57")=="GC00Y")
    val ts=d.getLong("f86")
    val last=d.getDouble("f43")
    val settlement=d.getDouble("f60")
    val base=latest?.takeIf { it.source=="东方财富" }
        ?: runCatching { east(folder,true) }.getOrNull()
    val prior=base?.takeIf { it.previous==settlement && ts-it.time in 0..82800 }
        ?.ticks.orEmpty().filter { it.time<ts }
    return Quote(ts,last,settlement,d.getDouble("f44"),d.getDouble("f45"),
        prior+Tick(ts,last),"东方财富")
}

suspend fun previousQuote(folder:File):Quote? = withContext(Dispatchers.IO) {
    listOfNotNull(runCatching { cnbc(folder,null,true,true) }.getOrNull(),runCatching { snapshot(folder,null,true) }.getOrNull(),runCatching { east(folder,true) }.getOrNull(),
        runCatching { yahoo(folder,true) }.getOrNull()).maxByOrNull { it.time }
}

suspend fun fetchQuote(folder:File,latest:Quote?,reload:Boolean): Quote = withContext(Dispatchers.IO) {
    val direct=try { cnbc(folder,latest,reload) }
    catch(e:Exception) {
        if(e is CancellationException) throw e
        Log.w("GoldPulse","CNBC: ${e.message}")
        null
    }
    if(direct!=null && System.currentTimeMillis()/1000-direct.time<950) return@withContext direct
    val one = try {
        if(reload) east(folder) else snapshot(folder,latest)
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w("GoldPulse","Primary feed: ${e.message}")
        try { if(reload) snapshot(folder,latest) else east(folder) }
        catch (err:Exception) {
            if (err is CancellationException) throw err
            Log.w("GoldPulse","Eastmoney: ${err.message}"); null
        }
    }
    if (one != null && System.currentTimeMillis()/1000 - one.time < 950) return@withContext one
    val two = try { yahoo(folder) } catch (e: Exception) {
        if (e is CancellationException) throw e
        Log.w("GoldPulse","Yahoo: ${e.message}"); null
    }
    listOfNotNull(direct,one,two).maxByOrNull { it.time } ?: error("No valid GC quote")
}
