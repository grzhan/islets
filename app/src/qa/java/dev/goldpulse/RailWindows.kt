package dev.goldpulse

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import java.io.File

// After "layout 5", send local events to the disposable package's own PICO
// window roots. No system-wide input, screen recording, or access to user apps.
internal suspend fun checkRailWindows(app:IsletsApp,dir:File) {
    check(app.packageName=="dev.goldpulse.qa")
    val gs=app.groups
    val top=Rail.Top
    val right=Rail.Right
    check(gs.enabled && gs.visible(top) && gs.tiles(top).map { it.key }==listOf("w1","w2","w11"))
    val original=Rail.entries.associateWith(gs::state)
    val log=File(dir,"railWindows.txt").apply { writeText("") }
    val windows=mutableListOf<Activity>()
    val callback=object:Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(a:Activity,b:Bundle?) { windows+=a }
        override fun onActivityStarted(a:Activity) {}
        override fun onActivityResumed(a:Activity) {}
        override fun onActivityStopped(a:Activity) {}
        override fun onActivityPaused(a:Activity) {}
        override fun onActivitySaveInstanceState(a:Activity,b:Bundle) {}
        override fun onActivityDestroyed(a:Activity) { windows-=a }
    }
    fun window(r:Rail)=windows.filterIsInstance<GroupActivity>().lastOrNull { it.rail==r && !it.isFinishing }
    suspend fun awaitReady(test:()->Boolean) {
        withTimeout(16500) { while(!test())delay(95) }
        delay(520)
    }
    suspend fun tap(root:View,width:Int,x:Float,y:Float) {
        val start=SystemClock.uptimeMillis()
        val scale=root.width.toFloat()/width
        check(scale>0)
        fun send(kind:Int) {
            val e=MotionEvent.obtain(start,SystemClock.uptimeMillis(),kind,x*scale,y*scale,0)
            e.source=InputDevice.SOURCE_TOUCHSCREEN
            try { root.dispatchTouchEvent(e) } finally { e.recycle() }
        }
        send(MotionEvent.ACTION_DOWN);delay(60)
        send(MotionEvent.ACTION_UP);delay(310)
    }
    suspend fun onRail(r:Rail,x:Float,y:Float) {
        val root=checkNotNull(window(r)).window.decorView
        tap(root,gs.size(r).w,x,y)
    }
    suspend fun quick(key:String,x:Float,y:Float) {
        val r=checkNotNull(gs.owner(key))
        val card=app.cards().single { it.key==key }
        val tile=gs.tiles(r).single { it.key==key }.fit(gs.size(r),card)
        val pos=menuPosition(gs.size(r),tile,card,Hit("hub","",416,5,56,56))
        onRail(r,tile.x+444*tile.width/WW,BAR+tile.y+33*tile.width/WW)
        onRail(r,pos.x+x,pos.y+y)
    }
    fun restored() {
        val fresh=Groups(app)
        check(Rail.entries.associateWith(gs::state)==original)
        check(Rail.entries.associateWith(fresh::state)==original)
    }
    app.registerActivityLifecycleCallbacks(callback)
    try {
        app.bringHub()
        awaitReady { app.restored && gs.active("w1") && window(top)!=null }
        val root=checkNotNull(window(top)).window.decorView
        log.appendText("PICO top ${root.width}x${root.height}\n")
        quick("w2",155f,122f)
        check(gs.owner("w2")==null && gs.tiles(top).size==2)
        onRail(top,undoOrigin(gs.size(top).w)+55f,40f)
        restored()
        log.appendText("PASS two-pinch remove and toolbar undo\n")
        quick("w1",138f,312f)
        awaitReady { app.workshop.browsing && app.workshop.detail==1 && app.hub!=null }
        val hub=checkNotNull(app.hub).window.decorView
        log.appendText("PICO hub ${hub.width}x${hub.height} detail=1\n")
        tap(hub,900,830f,478f)
        check(gs.owner("w1")==null)
        tap(hub,900,827f,418f)
        restored()
        log.appendText("PASS focused library, explicit remove and detail undo\n")
        quick("w2",292f,238f)
        check(gs.owner("w2")==right)
        awaitReady { gs.active("w2") && window(right)!=null }
        val destination=checkNotNull(window(right)).window.decorView
        log.appendText("PICO right ${destination.width}x${destination.height}\n")
        onRail(right,undoOrigin(gs.size(right).w)+58f,40f)
        awaitReady { window(right)==null }
        restored()
        check(gs.active("w2"))
        log.appendText("PASS move via real navigator, undo on destination, closed empty destination\n")
        onRail(top,gs.size(top).w-72f,40f)
        val selected=gs.tiles(top).last()
        onRail(top,selected.x+selected.width-54f,BAR+selected.y+30)
        check(gs.owner(selected.key)==null)
        onRail(top,450f,40f)
        onRail(top,gs.size(top).w-72f,40f)
        restored()
        log.appendText("PASS edit mode remove / undo, positions and disk layout exact\n")
        for(k in listOf("w11","w2","w1")) {
            quick(k,121f,123f)
            check(gs.owner(k)==null) { "Failed to remove $k" }
            delay(450)
        }
        check(gs.visible(top) && gs.tiles(top).isEmpty())
        onRail(top,gs.size(top).w/2f+101f,(gs.size(top).h+BAR)/2f+61f)
        check(gs.owner("w1")==top && gs.active("w1"))
        quick("w1",135f,120f)
        onRail(top,gs.size(top).w/2f-105f,(gs.size(top).h+BAR)/2f+61f)
        awaitReady { window(top)==null }
        check(!gs.visible(top) && !Groups(app).visible(top))
        log.appendText("PASS last-member recovery, dismiss and actual PICO window closure\n")
    } finally {
        app.unregisterActivityLifecycleCallbacks(callback)
        windows.toList().asReversed().forEach { if(!it.isFinishing)it.finish() }
    }
}
