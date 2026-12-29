package dev.goldpulse

import android.util.Log
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlin.math.abs

private class TapeSession(val cache:TapeCache,val shelf:MarketShelf,val asset:Instrument) {
    var quote by mutableStateOf(shelf.latest?.takeIf{it.asset==asset})
    var history by mutableStateOf<History?>(null)
    var minute by mutableStateOf(emptyList<Bar>())
    var longBars by mutableStateOf(emptyMap<PeriodView,List<Bar>>())
    var book by mutableStateOf<Book?>(null)
    val offline get()=shelf.unavailable
    var busy by mutableStateOf(true)
    var failed by mutableStateOf(false)
    var minuteError by mutableStateOf(false)
    var retry by mutableIntStateOf(0)
    fun publish(next:Quote,fromDisk:Boolean=false) {
        require(next.asset==asset)
        if(next.time<(quote?.time?:0L))return
        quote=next
        shelf.publish(next,fromDisk)
    }
    fun request() {retry++}
}
@Composable
private fun PriceFeed(session:TapeSession,active:Boolean,view:PeriodView) {
    val s=session
    val a=s.asset
    val cache=s.cache
    LaunchedEffect(active,s.retry) {
        if(!active)return@LaunchedEffect
        s.busy=true
        if(s.quote==null)withContext(Dispatchers.IO){cache.quote()}?.let{s.publish(it,true)}
        var count=0
        var wait=3000L
        var stored=0L
        var misses=0
        while(isActive){
            s.busy=true
            try {
                if(a.coin) {
                    val book=readBook(a)
                    if(book.time>=(s.quote?.time?:0L)){
                        s.book=book
                        val next=coinQuote(a,book,s.minute)
                        s.publish(next)
                        if(next.time-stored>=60) {
                            withContext(Dispatchers.IO){cache.save(next)}
                            stored=next.time
                        }
                    }else s.shelf.markUnavailable(a)
                    misses=0
                    wait=3000L
                } else {
                    val next=fetchQuote(a,s.quote,count++%6==0)
                    val last=s.quote
                    if(next.time>=(last?.time?:0L)){
                        s.publish(next)
                        if(last==null || next.time!=last.time || next.identity!=last.identity || next.ticks.size!=last.ticks.size)
                            withContext(Dispatchers.IO){cache.save(next)}
                    }else s.shelf.markUnavailable(a)
                    misses=0
                    val age=nowSecs()-next.time
                    wait=when {age>3600->90000L;a.china->30000L;else->15000L}
                }
            } catch(cancel:CancellationException){throw cancel}
            catch(e:Exception) {
                Log.w("IsletsMarket","Quote unavailable ${a.label} ${e.javaClass.simpleName}")
                s.shelf.markUnavailable(a)
                misses++
                wait=if(misses==1)2000L else if(a.coin)minOf(60000L,wait*2) else 45000L
            } finally{s.busy=false}
            delay(wait)
        }
    }
    if(a.coin) {
        LaunchedEffect(active,s.retry){
            if(!active)return@LaunchedEffect
            if(s.minute.isEmpty())s.minute=withContext(Dispatchers.IO){cache.readCandles(PeriodView.DAY)}
            while(isActive) {
                try {
                    val fresh=coinCandles(a,PeriodView.DAY,s.minute)
                    s.minute=fresh
                    s.minuteError=false
                    s.book?.let {s.publish(coinQuote(a,it,fresh),s.offline)}
                    withContext(Dispatchers.IO){cache.saveCandles(PeriodView.DAY,fresh)}
                    delay((65-nowSecs()%60)*1000)
                } catch(cancel:CancellationException){throw cancel}
                catch(e:Exception){s.minuteError=true;delay(30000)}
            }
        }
        LaunchedEffect(active,view,s.retry){
            s.failed=false
            if(!active || !view.historical)return@LaunchedEffect
            if(view !in s.longBars)s.longBars=s.longBars+(view to withContext(Dispatchers.IO){cache.readCandles(view)})
            while(isActive){
                try {
                    val rows=coinCandles(a,view,s.longBars[view].orEmpty())
                    s.longBars=s.longBars+(view to rows)
                    s.failed=false
                    withContext(Dispatchers.IO){cache.saveCandles(view,rows)}
                    delay(180000)
                } catch(cancel:CancellationException){throw cancel}
                catch(e:Exception){s.failed=true;delay(45000)}
            }
        }
    } else {
        val q=s.quote
        LaunchedEffect(active,view.historical,q?.identity,q?.time?.div(3600),s.retry) {
            s.failed=false
            if(!active || q==null || !view.historical)return@LaunchedEffect
            if(s.history?.identity!=q.identity)s.history=withContext(Dispatchers.IO){cache.history(q)}
            val cached=s.history
            if(s.retry==0 && cached!=null && cached.quoteHour==q.time/3600 &&
                chartPoints(q,PeriodView.WEEK,cached).isNotEmpty() && chartPoints(q,PeriodView.MONTH,cached).isNotEmpty())return@LaunchedEffect
            while(isActive){
                try {
                    val h=fetchHistory(q)
                    s.history=h;s.failed=false
                    withContext(Dispatchers.IO){cache.save(h)}
                    break
                }catch(cancel:CancellationException){throw cancel}
                catch(e:Exception){s.failed=true;delay(60000)}
            }
        }
    }
}

@Composable
internal fun MarketWindow(app:IsletsApp,item:Island,modifier:Modifier) {
    val shelf=app.market(item)
    val a=shelf.current
    val theme=app.colors
    val active=app.active(item)
    val view=shelf.period
    var chooser by remember{mutableStateOf(false)}
    var overview by remember{mutableStateOf(false)}
    // Switching symbols disposes the old feed and its candle jobs, even within the same rail.
    key(a.key) {
        val session=remember{TapeSession(TapeCache(app.cacheDir,a),shelf,a)}
        PriceFeed(session,active,view)
        if(chooser){
            TapeChooser(shelf,theme,modifier,active,overview){chooser=false}
        }else {
            var now by remember{mutableLongStateOf(nowSecs())}
            LaunchedEffect(active){
                if(!active)return@LaunchedEffect
                while(isActive){now=nowSecs();delay(if(a.coin)3000L else 15000L)}
            }
            val q=session.quote
            val bars=when {
                !a.coin->emptyList()
                view.historical->session.longBars[view].orEmpty()
                view==PeriodView.DAY->remember(session.minute){rolledMinutes(session.minute)}
                else->session.minute
            }
            val plot=remember(q,view,session.history,bars){plotFor(q,view,session.history,bars)}
            val failed=if(view.historical)session.failed ||
                (!a.coin && session.history?.identity==q?.identity && session.history!=null && plot.size<2)
                else a.coin && session.minuteError
            val saved=a in shelf.favorites
            var cursor by remember(view){mutableStateOf<Float?>(null)}
            var dragging by remember(view){mutableStateOf(false)}
            LaunchedEffect(cursor,dragging){if(cursor!=null && !dragging){delay(5000);cursor=null}}
            val offline=session.offline && (!session.busy || q!=null)
            val busy=session.busy && q==null
            val drawing=remember(theme,q,view,plot,saved,offline,busy,failed,now,cursor) {
                tapeArt(theme,a,q,view,plot,now,saved,offline,busy,failed,cursor)
            }
            Box(modifier.size(640.dp,420.dp)){
                CanvasPanel(drawing,Modifier,a.island.title+"，"+a.name+"，"+
                    (q?.let{a.money(it.last)+" "+it.unit+" "+it.caption(now,offline)}?:"连接中")+"，"+view.label(a)
                ){k->
                    when(k.substringBefore('/')){
                        "hub"->app.bringHub()
                        "choose","overview"->{cursor=null;overview=k=="overview";chooser=true}
                        "star"->shelf.star(a)
                        "retry","refresh"->if(!session.busy)session.request()
                        "view"->{
                            val v=PeriodView.entries[k.substringAfter('/').toInt()]
                            if(v==view && (failed || offline || plot.size<2))session.request()
                            shelf.changePeriod(v)
                        }
                    }
                }
                Box(Modifier.offset(20.dp,75.dp).size(600.dp,92.dp).pointerInput(shelf) {
                    var dx=0f
                    detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
                        if(abs(dx)>size.width*.13f)shelf.step(if(dx<0)1 else -1)
                    }){c,d->dx+=d;c.consume()}
                })
                if(plot.size>1)Box(Modifier.offset(21.dp,172.dp).size(596.dp,151.dp).pointerInput(view) {
                    fun position(px:Float)=((px*596f/size.width+21f-PLOT_L)/(PLOT_R-PLOT_L)).coerceIn(0f,1f)
                    awaitEachGesture {
                        val first=awaitFirstDown(requireUnconsumed=false)
                        first.consume()
                        dragging=true
                        cursor=position(first.position.x)
                        try {
                            while(true) {
                                val event=awaitPointerEvent()
                                val change=event.changes.firstOrNull{it.id==first.id}?:break
                                if(!change.pressed)break
                                cursor=position(change.position.x)
                                change.consume()
                            }
                        }finally{dragging=false}
                    }
                })
            }
        }
    }
}
