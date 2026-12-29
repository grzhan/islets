package dev.goldpulse

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import java.io.File
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import org.json.JSONObject

enum class Span(val label:String, val step:Int, val count:Int) {
    HOUR("1 小时",60,60), DAY("24 小时",900,96), WEEK("近一周",7200,84), MONTH("近一月",21600,124)
}
data class Bar(val t:Long,val o:Double,val h:Double,val l:Double,val c:Double,val v:Double)
data class Book(val time:Long,val bid:Double,val ask:Double) {
    val mid get()=(bid+ask)/2
}
data class Spot(val time:Long,val last:Double,val open:Double?,val hi:Double?,val lo:Double?)

private fun nowSecs()=System.currentTimeMillis()/1000L
private fun positive(v:Double)=v.also { require(it>0 && it.isFinite()) }
private fun publicSpot(endpoint:String):JSONObject {
    val conn=URL("https://data.alpaca.markets/v1beta3/crypto/us/"+endpoint).openConnection() as HttpsURLConnection
    return try {
        conn.connectTimeout=5000
        conn.readTimeout=10000
        conn.useCaches=false
        conn.setRequestProperty("User-Agent","Islets/2.1")
        conn.setRequestProperty("Accept","application/json")
        check(conn.responseCode==200) { "HTTP ${conn.responseCode}" }
        JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
    } finally { conn.disconnect() }
}

private fun book(j:JSONObject):Book {
    val d=j.getJSONObject("quotes").getJSONObject("BTC/USD")
    val time=Instant.parse(d.getString("t")).epochSecond
    val q=Book(time,positive(d.getDouble("bp")),positive(d.getDouble("ap")))
    require(q.ask>=q.bid && time in 1600000000L..nowSecs()+10)
    return q
}
private fun bars(frame:String,start:Long):List<Bar> {
    val url="bars?symbols=BTC%2FUSD&timeframe=$frame&start=${Instant.ofEpochSecond(start)}&limit=10000"
    val out=sortedMapOf<Long,Bar>()
    var page=""
    repeat(10) {
        val obj=publicSpot(url+page)
        val rows=obj.getJSONObject("bars").getJSONArray("BTC/USD")
        for(i in 0 until rows.length()) {
            val r=rows.getJSONObject(i)
            val t=Instant.parse(r.getString("t")).epochSecond
            val b=Bar(t,positive(r.getDouble("o")),positive(r.getDouble("h")),
                positive(r.getDouble("l")),positive(r.getDouble("c")),r.getDouble("v"))
            require(b.h>=b.l && b.v>=0 && b.v.isFinite())
            if(t>=start && t<=nowSecs()) out[t]=b
        }
        if(obj.isNull("next_page_token")) return out.values.toList()
        page="&page_token="+URLEncoder.encode(obj.getString("next_page_token"),"UTF-8")
    }
    error("Too many pages")
}

private fun rollup(rows:List<Bar>,step:Int)=rows.groupBy { it.t-it.t%step }.map { (t,g) ->
    Bar(t,g.first().o,g.maxOf { it.h },g.minOf { it.l },g.last().c,g.sumOf { it.v })
}
private fun spot(q:Book,minute:List<Bar>):Spot {
    val start=q.time-q.time%60-86400
    val d=minute.filter { it.t in start..q.time }
    if(d.size<1400 || d.first().t>start+60 || q.time-d.last().t>180)
        return Spot(q.time,q.mid,null,null,null)
    return Spot(q.time,q.mid,d.first().o,maxOf(q.mid,d.maxOf { it.h }),minOf(q.mid,d.minOf { it.l }))
}

@Composable
fun BitcoinWindow(app:IsletsApp,m:Modifier) {
    val prefs=remember { app.getSharedPreferences("bitcoin",0) }
    var span by remember { mutableStateOf(Span.entries.firstOrNull{it.name==prefs.getString("span","DAY")} ?: Span.DAY) }
    var quote by remember { mutableStateOf<Book?>(null) }
    var minute by remember { mutableStateOf(emptyList<Bar>()) }
    var longer by remember { mutableStateOf(emptyMap<Span,List<Bar>>()) }
    var clock by remember { mutableLongStateOf(nowSecs()) }
    var retry by remember { mutableIntStateOf(0) }
    val active=app.spotVisible
    val checkFrame=remember { File(app.filesDir,"preview").exists() }
    LaunchedEffect(active) {
        while(active && isActive) { clock=nowSecs(); delay(1000) }
    }
    LaunchedEffect(active,retry) {
        if(!active) return@LaunchedEffect
        if(quote==null) prefs.getString("book",null)?.let { saved ->
            quote=runCatching { book(JSONObject(saved)) }.getOrNull()
        }
        var backoff=3000L
        while(isActive) {
            try {
                val raw=withContext(Dispatchers.IO) { publicSpot("latest/quotes?symbols=BTC%2FUSD") }
                val next=book(raw)
                if(next.time>=(quote?.time?:0L)) {
                    if(quote==null || next.time/15 != (quote?.time?:0L)/15)
                        Log.i("Islets","BTC/USD direct Alpaca t=${next.time} age=${nowSecs()-next.time}s")
                    quote=next
                    if(next.time-prefs.getLong("bookTime",0)>=60)
                        prefs.edit().putString("book",raw.toString()).putLong("bookTime",next.time).apply()
                }
                backoff=3000L
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { Log.w("Islets","BTC quote: ${e.message}"); backoff=minOf(backoff*2,60000L) }
            delay(backoff)
        }
    }
    LaunchedEffect(active,retry) {
        if(!active) return@LaunchedEffect
        while(isActive) {
            try {
                val start=nowSecs()/60*60-86580
                val prev=minute.filter { it.t>=start }
                val from=if(prev.size>1400 && prev.first().t<=start+60) prev.last().t-120 else start
                val fresh=withContext(Dispatchers.IO) { bars("1Min",from) }
                val merged=(prev.filter { it.t<from }+fresh)
                require(fresh.isNotEmpty() && merged.size>1400 && nowSecs()-merged.last().t<180)
                minute=merged
                Log.i("Islets","BTC direct HOUR/DAY ${minute.size} min")
                delay((65-nowSecs()%60)*1000)
            } catch(e:CancellationException) { throw e }
            catch(e:Exception) { Log.w("Islets","BTC minutes: ${e.message}"); delay(20000) }
        }
    }
    LaunchedEffect(active,span,retry) {
        if(!active) return@LaunchedEffect
        val targets=if(checkFrame) listOf(Span.WEEK,Span.MONTH) else listOf(span).filter { it.step>=7200 }
        if(targets.isEmpty()) return@LaunchedEffect
        while(isActive) {
            var failed=false
            for(view in targets) {
                try {
                    val step=view.step
                    val start=nowSecs()/step*step-view.count*step
                    val old=longer[view].orEmpty().filter { it.t>=start }
                    val from=if(old.size>=view.count-2) old.last().t-step else start
                    val fresh=withContext(Dispatchers.IO) { bars("${step/3600}Hour",from) }
                    val merged=old.filter { it.t<from }+fresh
                    require(fresh.isNotEmpty() && merged.size>=view.count-2 && nowSecs()-merged.last().t<=step+120)
                    longer=longer+(view to merged)
                    Log.i("Islets","BTC direct $view ${merged.size} bars")
                } catch(e:CancellationException) { throw e }
                catch(e:Exception) { Log.w("Islets","BTC $view: ${e.message}"); failed=true }
            }
            delay(if(failed) 30000L else 180000L)
        }
    }
    val snap=remember(quote,minute) { quote?.let { spot(it,minute) } }
    LaunchedEffect(quote) { app.btcPrice=quote }
    val day=remember(minute) { rollup(minute,900) }
    fun history(view:Span)=when(view) {
        Span.HOUR->minute
        Span.DAY->day
        else->longer[view].orEmpty()
    }
    val rows=history(span)
    val stale=snap==null || clock-snap.time>20 || snap.time-clock>10
    val colors=app.colors
    val picture=remember(colors,snap,rows,span,stale) { drawSpot(colors,snap,rows,span,stale) }
    LaunchedEffect(longer,minute,snap?.open) {
        if(checkFrame && snap?.open!=null && longer.size==2 && File(app.filesDir,"preview").exists()) {
            val frames=Span.entries.associateWith { history(it) }
            withContext(Dispatchers.IO) {
                frames.forEach { (view,series) ->
                    File(app.filesDir,"btc-$view.png").outputStream().use {
                        drawSpot(colors,snap,series,view,stale).compress(Bitmap.CompressFormat.PNG,100,it)
                    }
                }
            }
        }
    }
    Box(m.size(640.dp,420.dp)) {
        Image(remember(picture){picture.asImageBitmap()},contentDescription="BTC/USD 现货 ${snap?.last ?: "连接中"}，${span.label}",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds)
        Box(Modifier.offset(302.dp,6.dp).size(97.dp,66.dp).clickable(onClickLabel="打开组件中心"){app.bringHub()})
        Box(Modifier.offset(405.dp,6.dp).size(212.dp,66.dp).clickable(onClickLabel="重新连接"){retry++})
        Span.entries.forEachIndexed { i,entry ->
            Box(Modifier.offset((TAB_X+i*TAB_W).dp,336.dp).size(TAB_W.dp,68.dp)
                .clickable(onClickLabel=entry.label) {
                    span=entry; prefs.edit().putString("span",entry.name).apply()
                })
        }
    }
}
