package dev.goldpulse

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.MotionEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

// Only the QA package and its own spatial window. No shell input or global screenshots.
internal suspend fun checkWeatherWindow(app:IsletsApp,report:File) {
    val groups=app.groups
    val grouped=groups.enabled
    check(app.packageName.endsWith(".qa") && (grouped || app.selected==setOf(Island.Weather)))
    val hosts=mutableListOf<Activity>()
    val callback=object:Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(a:Activity,b:Bundle?) {if(if(grouped)a is TopRailActivity else a is WeatherActivity)hosts.add(a)}
        override fun onActivityStarted(a:Activity){}
        override fun onActivityResumed(a:Activity){}
        override fun onActivityPaused(a:Activity){}
        override fun onActivityStopped(a:Activity){}
        override fun onActivitySaveInstanceState(a:Activity,b:Bundle){}
        override fun onActivityDestroyed(a:Activity){}
    }
    report.writeText("QA launch grouped=$grouped\n")
    app.registerActivityLifecycleCallbacks(callback)
    try {
        val daily=app.daily
        app.bringHub()
        val host=withTimeout(13500){while(hosts.isEmpty())delay(150);hosts.first()}
        delay(1200)
        val root=host.window.decorView
        check(app.active(Island.Weather))
        report.appendText("Weather active ${root.width} × ${root.height}, ${daily.city.name}\n")
        val startingLayout=groups.tiles(Rail.Top).toList()
        val tile=if(grouped)groups.tiles(Rail.Top).first {it.key==Island.Weather.name} else Tile("Weather",0f,0f,500f)
        val scale=if(grouped)root.width.toFloat()/groups.size(Rail.Top).w else root.width/500f
        val x0=scale*tile.x;val y0=scale*(tile.y+if(grouped)BAR else 0)
        val unit=scale*tile.width/500f
        suspend fun gesture(x:Int,y:Int,toX:Int=x) {
            val start=SystemClock.uptimeMillis()
            fun event(action:Int,px:Int) {
                val e=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,x0+px*unit,y0+y*unit,0)
                e.source=android.view.InputDevice.SOURCE_TOUCHSCREEN
                try {root.dispatchTouchEvent(e)}finally{e.recycle()}
            }
            event(MotionEvent.ACTION_DOWN,x)
            delay(47)
            if(toX!=x)for(i in 1..10){event(MotionEvent.ACTION_MOVE,x+(toX-x)*i/10);delay(19)}
            event(MotionEvent.ACTION_UP,toX)
            delay(235)
        }
        fun input(v:View):InputConnection? {
            if(v.onCheckIsTextEditor())v.onCreateInputConnection(EditorInfo())?.let{return it}
            if(v is ViewGroup)for(i in 0 until v.childCount)input(v.getChildAt(i))?.let{return it}
            return null
        }
        gesture(78,36)
        gesture(335,85) // domestic
        delay(220)
        gesture(72,274) // Shanghai
        gesture(112,143)
        check(daily.city.id==0){"Expected Shanghai, found ${daily.city.name}"}
        report.appendText("Selected Shanghai through province list\n")
        gesture(70,35)
        gesture(250,84) // popular
        delay(300)
        if(!daily.favorite(cities.first()))gesture(222,145)
        val wasTokyo=daily.saved.any {it.id== -1850147}
        if(!wasTokyo)gesture(455,146)
        check(daily.saved.any {it.id== -1850147}){"Tokyo not starred"}
        gesture(344,144)
        check(daily.city.id== -1850147)
        report.appendText("Selected Tokyo and verified favorite\n")
        gesture(269,345)
        check(daily.city.id==0){"Prev ${daily.city.name}"}
        gesture(397,110,114)
        check(daily.city.id== -1850147){"Swipe ${daily.city.name}"}
        report.appendText("Arrow and swipe verified\n")
        gesture(68,36)
        gesture(129,35)
        delay(500)
        val edit=checkNotNull(input(root)){"No focused input connection"}
        check(edit.commitText("纽约",1))
        delay(680)
        gesture(105,141)
        check(daily.city.id== -5128581){"Search result ${daily.city.name}"}
        report.appendText("Committed Chinese query in Compose and selected New York\n")
        gesture(81,36);gesture(153,86) // recent
        gesture(343,143)
        check(daily.city.id== -1850147){"Recent ${daily.city.name}"}
        if(grouped) {
            check(app.workshop.record(41).s("city").isEmpty())
            check(groups.tiles(Rail.Top)==startingLayout)
        }
        report.appendText("Recent list and layout OK\n")
        gesture(80,345); gesture(443,36) // info, back
        gesture(78,35);gesture(432,85);gesture(102,218) // overseas, Americas
        gesture(66,145) // US
        delay(150)
        gesture(416,86) // regions
        gesture(175,148) // California
        gesture(94,144) // Los Angeles
        check(daily.city.id== -5368361){"Region ${daily.city.name}"}
        report.appendText("USA / California / Los Angeles OK\n")
        gesture(77,38);gesture(341,86);gesture(307,277) // domestic, Zhejiang
        gesture(220,145);gesture(99,142) // Hangzhou districts, first
        check(daily.city.anchor==330100 && daily.city.id!=4){"District ${daily.city.name}"}
        report.appendText("Zhejiang / Hangzhou district OK\n")
    } finally {app.unregisterActivityLifecycleCallbacks(callback)}
}
