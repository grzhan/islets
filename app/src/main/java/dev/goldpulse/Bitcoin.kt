package dev.goldpulse

import kotlinx.coroutines.*
import java.time.Instant
import org.json.JSONObject

internal data class Bar(val t:Long,val o:Double,val h:Double,val l:Double,val c:Double,val v:Double) {
    init {
        require(t>0 && listOf(o,h,l,c).all(::goodPrice) && h>=l && v>=0 && v.isFinite())
    }
    fun tick()=Tick(t,c)
}
internal data class Book(val time:Long,val bid:Double,val ask:Double) {
    init {require(goodPrice(bid) && goodPrice(ask) && ask>=bid && time in 1600000000L..nowSecs()+10)}
    val mid get()=(bid+ask)/2
}
private const val alpaca="https://data.alpaca.markets/v1beta3/crypto/us/"
internal fun parseBook(a:Instrument,json:JSONObject):Book {
    require(a.coin)
    val d=json.getJSONObject("quotes").getJSONObject(a.vendorId)
    return Book(Instant.parse(d.getString("t")).epochSecond,d.getDouble("bp"),d.getDouble("ap"))
}
internal suspend fun readBook(a:Instrument):Book=withContext(Dispatchers.IO) {
    parseBook(a,JSONObject(remoteText(alpaca+"latest/quotes?symbols="+enc(a.vendorId),65536)))
}
internal val PeriodView.seconds get()=when(this) {
    PeriodView.HOUR->60;PeriodView.DAY->900;PeriodView.WEEK->7200;PeriodView.MONTH->21600
}
internal val PeriodView.count get()=when(this) {
    PeriodView.HOUR->60;PeriodView.DAY->96;PeriodView.WEEK->84;PeriodView.MONTH->124
}
internal suspend fun coinCandles(a:Instrument,view:PeriodView,prior:List<Bar> = emptyList()):List<Bar> =
    withContext(Dispatchers.IO) {
        require(a.coin)
        val now=nowSecs()
        val step=if(view.historical)view.seconds else 60
        val start=now/step*step-if(view.historical)view.count*step else 86580
        val frame=if(step==60)"1Min" else "${step/3600}Hour"
        val old=prior.filter{it.t in start..now}
        val minimum=if(view.historical)view.count-2 else 1400
        val from=if(old.size>=minimum && old.first().t<=start+step && now-old.last().t<=step*6)
            old.last().t-2*step else start
        val url=alpaca+"bars?symbols=${enc(a.vendorId)}&timeframe=$frame&start=${Instant.ofEpochSecond(from)}&limit=10000"
        val out=sortedMapOf<Long,Bar>()
        for(b in old)out[b.t]=b
        var page=""
        var hasNew=false
        repeat(5) {
            ensureActive()
            val obj=JSONObject(remoteText(url+page))
            val rows=obj.getJSONObject("bars").getJSONArray(a.vendorId)
            for(i in 0 until rows.length()){
                val r=rows.getJSONObject(i)
                val t=Instant.parse(r.getString("t")).epochSecond
                if(t in start..now) {
                    out[t]=Bar(t,r.getDouble("o"),r.getDouble("h"),r.getDouble("l"),r.getDouble("c"),r.getDouble("v"))
                    hasNew=true
                }
            }
            if(obj.isNull("next_page_token")){
                check(hasNew && out.size>=minimum && now-out.lastKey()<=step+180)
                return@withContext out.values.toList()
            }
            page="&page_token="+enc(obj.getString("next_page_token"))
        }
        error("过多分页")
    }
internal fun rolledMinutes(minute:List<Bar>)=minute.groupBy{it.t-it.t%900}.map{(t,g)->
    Bar(t,g.first().o,g.maxOf{it.h},g.minOf{it.l},g.last().c,g.sumOf{it.v})
}
internal fun coinQuote(a:Instrument,q:Book,minute:List<Bar>):Quote {
    val start=q.time-q.time%60-86400
    val rows=minute.filter{it.t in start..q.time}
    val complete=rows.size>=1400 && rows.first().t<=start+60 && q.time-rows.last().t<=180
    return Quote(a,q.time,q.mid,if(complete)rows.first().o else null,
        if(complete)maxOf(q.mid,rows.maxOf{it.h}) else null,if(complete)minOf(q.mid,rows.minOf{it.l}) else null,
        listOf(Tick(q.time,q.mid)),"Alpaca",current=true)
}
internal fun candlesFor(q:Quote,bars:List<Bar>,view:PeriodView):List<Bar> {
    val start=rangeStart(q.time,view)
    val step=view.seconds
    val data=bars.filter{it.t in start..q.time}.takeLast(view.count).toMutableList()
    if(data.size<2 || data.first().t>start+step*2 || q.time-data.last().t>step*2L)return emptyList()
    val b=data.last()
    if(q.time>=b.t+step){
        data.add(Bar(q.time-q.time%step,q.last,q.last,q.last,q.last,0.0))
        if(data.size>view.count)data.removeAt(0)
    }else data[data.lastIndex]=b.copy(c=q.last,h=maxOf(b.h,q.last),l=minOf(b.l,q.last))
    return data
}
