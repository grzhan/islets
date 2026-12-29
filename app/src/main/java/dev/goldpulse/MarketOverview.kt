package dev.goldpulse

import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*
import org.json.JSONObject

// Overview requests are explicit and confined to the current twelve visible symbols.
internal data class Overview(val rows:Map<String,Quote>,val readAt:Long)
private const val overviewSpot="https://data.alpaca.markets/v1beta3/crypto/us/"
private suspend fun coinOverview(page:List<Instrument>):List<Quote> {
    val ids=enc(page.joinToString(","){it.vendorId})
    val json=JSONObject(remoteText(overviewSpot+"latest/quotes?symbols=$ids",65536))
    val books=page.mapNotNull{a->runCatching{a to parseBook(a,json)}.getOrNull()}
    val end=nowSecs()/60*60-86400
    val previous=try {
        currentCoroutineContext().ensureActive()
        val url=overviewSpot+"bars?symbols=$ids&timeframe=1Min&start=${Instant.ofEpochSecond(end-300)}"+
            "&end=${Instant.ofEpochSecond(end)}&limit=500"
        JSONObject(remoteText(url,192*1024)).getJSONObject("bars")
    } catch(cancel:CancellationException){throw cancel}
    catch(e:Exception){null}
    return books.map{(a,b)->
        val start=b.time/60*60-86400
        val bars=previous?.optJSONArray(a.vendorId)
        val open=bars?.let{
            (0 until it.length()).firstNotNullOfOrNull {i->
                val row=it.optJSONObject(i)?:return@firstNotNullOfOrNull null
                if(runCatching{Instant.parse(row.getString("t")).epochSecond}.getOrNull()==start)
                    row.optDouble("o").takeIf(::goodPrice) else null
            }
        }
        Quote(a,b.time,b.mid,open,null,null,listOf(Tick(b.time,b.mid)),"Alpaca",current=true)
    }
}
private fun usOverview(page:List<Instrument>):List<Quote> {
    val ids=enc(page.joinToString("|"){it.vendorId})
    val url="https://quote.cnbc.com/quote-html-webservice/restQuote/symbolType/symbol?symbols=$ids&requestMethod=itv&output=json"
    val ar=JSONObject(remoteText(url,512*1024)).getJSONObject("FormattedQuoteResult").getJSONArray("FormattedQuote")
    val lookup=page.associateBy{it.vendorId}
    return (0 until ar.length()).mapNotNull {i->
        val row=ar.optJSONObject(i)?:return@mapNotNull null
        val a=lookup[row.optString("symbol")]?:return@mapNotNull null
        runCatching{parseCnbc(a,row)}.getOrNull()
    }
}
private fun cnOverview(page:List<Instrument>):List<Quote> {
    val bytes=download("https://qt.gtimg.cn/q="+page.joinToString(","){it.code},128*1024)
    val stamp=DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
    val lookup=page.associateBy{it.code}
    // Tencent returns GB18030 assignments. Read them as text, never evaluate script.
    return bytes.toString(charset("GB18030")).lineSequence().mapNotNull{line->
        val code=line.substringBefore('=').removePrefix("v_")
        val a=lookup[code]?:return@mapNotNull null
        runCatching {
            val fields=line.substringAfter('"').substringBefore('"').split('~')
            require(fields[2]==code.drop(2))
            val t=LocalDateTime.parse(fields[30].filter(Char::isDigit),stamp).atZone(shanghai).toEpochSecond()
            val px=fields[3].toDouble()
            Quote(a,t,px,fields[4].toDouble(),fields[33].toDouble(),fields[34].toDouble(),
                listOf(Tick(t,px)),"腾讯证券",official=fields[1],unit=tencentUnit(a){fields.getOrNull(it).orEmpty()})
        }.getOrNull()
    }.toList()
}
internal suspend fun fetchOverview(page:List<Instrument>):Overview=withContext(Dispatchers.IO) {
    require(page.size in 1..12 && page.all{it.island==page.first().island})
    val rows=when {
        page.first().coin->coinOverview(page)
        page.first().china->cnOverview(page)
        else->usOverview(page)
    }
    check(rows.isNotEmpty())
    Overview(rows.associateBy{it.asset.code},nowSecs())
}
