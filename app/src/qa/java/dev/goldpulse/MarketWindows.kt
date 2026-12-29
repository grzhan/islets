package dev.goldpulse

import android.app.*
import android.os.Bundle
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.*
import org.json.JSONArray
import java.io.File

private val testedWindows=listOf(Island.Gold,Island.Bitcoin,Island.UsMarket,Island.ChinaMarket,Island.Clock)

// All gestures go to the debug package's own window roots. No system input or screen capture.
internal fun prepareTapes(app:IsletsApp,grouped:Boolean) {
    check(app.packageName.endsWith(".qa"))
    val cards=JSONArray()
    for((i,item)in testedWindows.withIndex()){
        val clock=item==Island.Clock
        val x=if(clock)868 else 125+i%2*346
        val y=if(clock)26 else 10+i/2*219
        val w=if(clock)394 else 316
        cards.put(obj("key" to item.name,"x" to x,"y" to y,"w" to w))
        if(item.isTape)check(app.getSharedPreferences(item.tag,0).edit().clear().commit())
    }
    check(app.getSharedPreferences("everyday",0).edit().remove("clock-place").remove("dial").remove("zone").commit())
    check(app.getSharedPreferences("groups",0).edit().clear().putBoolean("mode",grouped)
        .putBoolean("initialized",true).putBoolean("showTop",grouped).putString("Top",cards.toString()).commit())
    check(app.getSharedPreferences("islands",0).edit().clear().putStringSet("open",
        if(grouped)emptySet() else setOf("UsMarket","ChinaMarket")).commit())
    check(app.getSharedPreferences("workshop",0).edit().clear().commit())
}
internal suspend fun testTapes(app:IsletsApp,report:File,restored:Boolean) {
    check(app.packageName.endsWith(".qa"))
    val groups=app.groups
    val grouped=groups.enabled
    val all=if(grouped)testedWindows else testedWindows.filter{it==Island.UsMarket || it==Island.ChinaMarket}
    val windows=mutableListOf<Activity>()
    val callback=object:Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(a:Activity,b:Bundle?){windows.add(a)}
        override fun onActivityStarted(a:Activity){}
        override fun onActivityResumed(a:Activity){}
        override fun onActivityStopped(a:Activity){}
        override fun onActivityPaused(a:Activity){}
        override fun onActivitySaveInstanceState(a:Activity,b:Bundle){}
        override fun onActivityDestroyed(a:Activity){windows.remove(a)}
    }
    report.writeText("test grouped=$grouped restore=$restored\n")
    app.registerActivityLifecycleCallbacks(callback)
    try {
        app.bringHub()
        val before=groups.tiles(Rail.Top)
        withTimeout(17500) {while(!all.all {app.active(it)})delay(120)}
        delay(1100)
        report.appendText("active $all\n")
        fun root(item:Island):View {
            val activity=windows.last{if(grouped)it is TopRailActivity else it is IslandActivity && it.item==item}
            return activity.window.decorView
        }
        suspend fun act(item:Island,x:Int,y:Int,to:Int=x) {
            val v=root(item)
            val scale=if(grouped)v.width.toFloat()/groups.size(Rail.Top).w else v.width.toFloat()/item.w
            val tile=if(grouped)groups.tiles(Rail.Top).first {it.key==item.name} else Tile(item.name,0f,0f,item.w.toFloat())
            val ratio=scale*tile.width/item.w
            val start=SystemClock.uptimeMillis()
            fun send(kind:Int,px:Int){
                val e=MotionEvent.obtain(start,SystemClock.uptimeMillis(),kind,tile.x*scale+px*ratio,
                    (tile.y+if(grouped)BAR else 0)*scale+y*ratio,0)
                e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
                try {v.dispatchTouchEvent(e)}finally{e.recycle()}
            }
            send(MotionEvent.ACTION_DOWN,x);delay(if(y==368)185 else 35)
            if(to!=x)for(i in 1..10){send(MotionEvent.ACTION_MOVE,x+(to-x)*i/10);delay(17)}
            send(MotionEvent.ACTION_UP,to)
            delay(225)
        }
        fun input(v:View):InputConnection? {
            if(v.onCheckIsTextEditor())v.onCreateInputConnection(EditorInfo())?.let{return it}
            if(v is ViewGroup)for(i in 0 until v.childCount)input(v.getChildAt(i))?.let{return it}
            return null
        }
        suspend fun query(item:Island,phrase:String){
            delay(410)
            check(checkNotNull(input(root(item))){"no editor in $item"}.commitText(phrase,1))
            delay(420)
        }
        for(item in all) {
            if(item==Island.Clock) {
                val d=app.daily
                if(!restored) {
                    act(item,194,172)
                    act(item,72,321)
                    check(d.dial==Dial.Flip){"gallery pick ${d.dial}"}
                    act(item,307,206,88)
                    check(d.dial==Dial.Pixel){"swipe ${d.dial}"}
                    act(item,128,354)
                    act(item,120,34)
                    query(item,"纽约")
                    act(item,92,107)
                }
                check(d.dial==Dial.Pixel && d.clockZone==eastern)
                report.appendText("clock OK ${d.dial} ${d.clockLabel}\n")
                continue
            }
            val shelf=app.market(item)
            if(!restored) {
                check(shelf.current==shelf.defaults.first())
                act(item,313,40)
                act(item,122,39)
                act(item,391,104)
                check(shelf.favorites.size==2){"pins $item ${shelf.favorites}"}
                act(item,266,105)
                check(shelf.current==shelf.defaults[1]){"pick $item"}
                act(item,116,124,541)
                check(shelf.current==shelf.defaults.first()){"switch $item"}
                act(item,374,41)
                delay(420)
                act(item,266,105)
                check(shelf.current==shelf.defaults[1]){"overview $item"}
                act(item,132,120,533)
                check(shelf.current==shelf.defaults.first())
                act(item,568,368)
                check(shelf.period==PeriodView.MONTH){"period $item got ${shelf.period}"}
                if(item==Island.UsMarket || item==Island.ChinaMarket){
                    act(item,120,32)
                    act(item,462,42)
                    query(item,if(item==Island.UsMarket)"PLTR" else "SH601857")
                    act(item,387,305)
                    act(item,89,109)
                    withTimeout(30000){while(shelf.current in shelf.defaults)delay(120)}
                }
            }
            val code=when(item){Island.UsMarket->"PLTR";Island.ChinaMarket->"sh601857";else->shelf.defaults.first().code}
            check(shelf.current.code==code && shelf.favorites.size==2 && shelf.period==PeriodView.MONTH) {
                "selection $item ${shelf.current.code} ${shelf.favorites.size} ${shelf.period}"
            }
            report.appendText("$item selection $code OK\n")
            withTimeout(30000){while(shelf.latest?.asset?.code!=code)delay(150)}
            act(item,105,213,500)
            check(shelf.current.code==code)
            report.appendText("$item data ${shelf.latest?.source} OK\n")
        }
        check(groups.tiles(Rail.Top)==before)
        report.appendText("layout unchanged\n")
    }finally{app.unregisterActivityLifecycleCallbacks(callback)}
}
