package dev.goldpulse

import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.time.*
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

internal fun nowSecs()=System.currentTimeMillis()/1000L
internal fun goodPrice(v:Double)=v.isFinite() && v>0
internal data class Tick(val time:Long,val px:Double)
internal enum class PeriodView(val label:String,val historical:Boolean=false) {
    HOUR("1 小时"),DAY("日内"),WEEK("近一周",true),MONTH("近一月",true);
    fun label(asset:Instrument)=if(asset.coin && this==DAY)"24 小时" else label
}
internal data class Quote(
    val asset:Instrument,val time:Long,val last:Double,val previous:Double?,val high:Double?,
    val low:Double?,val ticks:List<Tick>,val source:String,val contract:String="",
    val issue:String="",val official:String="",val current:Boolean=false,val unit:String=asset.quotedUnit
) {
    init {
        require(time in 1600000000L..nowSecs()+120)
        require(unit==asset.quotedUnit || (asset.china && !asset.index && unit in setOf("CNY","USD","HKD","CNH")))
        require(listOfNotNull(last,previous,high,low).all(::goodPrice))
        require(high==null || low==null || high>=low)
        require(asset.coin || (previous!=null && high!=null && low!=null))
        require(ticks.isNotEmpty() && ticks.last()==Tick(time,last))
        require(ticks.indices.all {i->goodPrice(ticks[i].px) && (i==0 || ticks[i-1].time<ticks[i].time)})
    }
    val identity get()=listOf(asset.key,source,contract,issue).joinToString("/")
    val afterClose get()=asset.china && local.hour*60+local.minute>asset.closeHour*60
    val reference get()=when {
        asset.coin->"24h"
        asset.future && source!="Yahoo Finance"->"昨结"
        else->"昨收"
    }
    val diff get()=previous?.let{last-it}
    val pct get()=previous?.let{(last-it)*100/it}
    val local get()=Instant.ofEpochSecond(time).atZone(asset.sessionZone)
    val session get()=if(asset.future && local.hour>=18)local.toLocalDate().plusDays(1) else local.toLocalDate()
}
internal data class History(val identity:String,val quoteHour:Long,val rows:List<Tick>,val daily:List<Tick>)
internal fun rangeStart(time:Long,period:PeriodView,zone:ZoneId=shanghai):Long {
    val end=Instant.ofEpochSecond(time).atZone(zone)
    return when(period){
        PeriodView.WEEK->end.minusWeeks(1)
        PeriodView.MONTH->end.minusMonths(1)
        PeriodView.HOUR->end.minusHours(1)
        PeriodView.DAY->end.minusDays(1)
    }.toEpochSecond()
}

internal fun History.hourlyFor(q:Quote,period:PeriodView)=identity==q.identity && rows.isNotEmpty() &&
    rows.first().time<=rangeStart(q.time,period,q.asset.sessionZone) && q.time-rows.last().time in 0..4*86400L
internal fun chartPoints(q:Quote,period:PeriodView,history:History?):List<Tick> {
    if(period==PeriodView.DAY)return q.ticks
    if(period==PeriodView.HOUR) {
        // At closing auctions some providers timestamp the summary long after the last trade.
        val edge=if(q.asset.china && q.ticks.size>1)minOf(q.time,q.ticks[q.ticks.lastIndex-1].time+60) else q.time
        return q.ticks.filter{it.time>=edge-3600}
    }
    if(history==null || history.identity!=q.identity)return emptyList()
    val from=rangeStart(q.time,period,q.asset.sessionZone)
    val series=if(history.hourlyFor(q,period))history.rows else history.daily
    if(series.isEmpty() || series.first().time>from || q.time-series.last().time !in 0..12*86400L)return emptyList()
    val inView=series.filter{it.time in from until q.time}
    return if(inView.isEmpty())emptyList() else inView+Tick(q.time,q.last)
}
internal fun sortedTicks(entries:List<Tick>)=entries.filter { goodPrice(it.px) && it.time>0 }
    .associateBy{it.time}.toSortedMap().values.toList()
internal fun lastTicks(ticks:List<Tick>,time:Long,px:Double)=
    sortedTicks(ticks.filter{it.time<time})+Tick(time,px)

// Cache only validated, normalized data, never raw responses or query strings.
internal class TapeCache(private val dir:File,private val asset:Instrument) {
    private fun file(kind:String)=File(dir,"market2-${asset.key}-$kind.gz")
    private fun read(kind:String):JSONObject?=runCatching {
        val f=file(kind)
        if(!f.isFile)return null
        val raw=GZIPInputStream(AtomicFile(f).openRead()).bufferedReader().use{it.readText()}
        JSONObject(raw).takeIf{it.getString("key")==asset.key}
    }.getOrNull()
    private fun write(kind:String,payload:JSONObject) {
        runCatching {
            val f=file(kind)
            val first=!f.exists()
            val out=AtomicFile(f)
            val stream=out.startWrite()
            try {
                val zip=GZIPOutputStream(stream)
                zip.write(payload.put("key",asset.key).toString().toByteArray())
                zip.finish()
                out.finishWrite(stream)
                zip.close()
            } catch(t:Throwable){out.failWrite(stream);throw t}
            if(first) {
                val all=dir.listFiles { f-> f.name.startsWith("market2-") && f.name.endsWith(".gz") }
                if(all!=null && all.size>144)all.sortedByDescending{it.lastModified()}.drop(128).forEach{it.delete()}
            }
        }
    }
    private fun List<Tick>.encode()=JSONArray().also{a->for(t in this){a.put(t.time);a.put(t.px)}}
    private fun JSONObject.ticks(k:String):List<Tick> {
        val raw=getJSONArray(k)
        return List(raw.length()/2){Tick(raw.getLong(it*2),raw.getDouble(it*2+1))}
    }
    fun quote():Quote?=runCatching {
        val j=read("day")?:return null
        Quote(asset,j.getLong("time"),j.getDouble("price"),j.optDouble("prev").takeIf(::goodPrice),
            j.optDouble("high").takeIf(::goodPrice),j.optDouble("low").takeIf(::goodPrice),
            j.ticks("points"),j.getString("source"),j.optString("contract"),j.optString("issue"),j.optString("name"),
            unit=j.optString("unit",asset.quotedUnit))
    }.getOrNull()
    fun save(q:Quote) {
        require(q.asset==asset)
        write("day",obj("time" to q.time,"price" to q.last,"prev" to q.previous,"high" to q.high,
            "low" to q.low,"points" to q.ticks.encode(),"source" to q.source,"contract" to q.contract,
            "issue" to q.issue,"name" to q.official,"unit" to q.unit))
    }
    fun history(q:Quote):History?=runCatching {
        val j=read("trend")?:return null
        if(j.getString("feed")!=q.identity)return null
        History(q.identity,j.getLong("hour"),j.ticks("hourly"),j.ticks("daily"))
    }.getOrNull()
    fun save(h:History) {
        require(h.identity.startsWith(asset.key+"/"))
        write("trend",obj("feed" to h.identity,"hour" to h.quoteHour,
            "hourly" to h.rows.encode(),"daily" to h.daily.encode()))
    }
    fun readCandles(view:PeriodView):List<Bar> = runCatching {
        val a=read(view.name)?.getJSONArray("bars")?:return emptyList()
        List(a.length()/6){i->
            val k=i*6
            Bar(a.getLong(k),a.getDouble(k+1),a.getDouble(k+2),a.getDouble(k+3),a.getDouble(k+4),a.getDouble(k+5))
        }
    }.getOrDefault(emptyList())
    fun saveCandles(view:PeriodView,bars:List<Bar>) {
        val a=JSONArray()
        for(b in bars){a.put(b.t);a.put(b.o);a.put(b.h);a.put(b.l);a.put(b.c);a.put(b.v)}
        write(view.name,obj("bars" to a))
    }
}
