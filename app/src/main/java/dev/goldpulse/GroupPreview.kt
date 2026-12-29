package dev.goldpulse

import android.graphics.Bitmap
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// Developer opt-in only. Use separate storage and render controls, never RemoteViews.
internal suspend fun checkGroupPreview(app:IsletsApp) {
    val test="rail-preview-test"
    app.deleteSharedPreferences(test)
    try {
        val r=Rail.Left
        val group=groupArt(app,ready=true)
        val controls=barArt(r,true,3,true)
        val now=System.currentTimeMillis()
        val local=java.time.ZonedDateTime.now()
        val main=hubArt(app,now,ready=true)
        val all=app.cards().associateBy { it.key }
        val c=all.getValue("Clock")
        val keys=listOf("Clock","Bitcoin","Gold")
        // Exercise the actual slot and preference code with synthetic cards.
        val clean=Groups(app,test)
        clean.save(r,pack(planFor(Grid(3,1),keys),all))
        val initial=clean.tiles(r)
        val editor=Editor(clean,r)
        editor.run("edit",all)
        val old=initial.first()
        val small=editor.transform(old,c,-64f,-64f,true)
        val moved=editor.transform(small,c,37.5f,46.25f,false)
        check(moved.width<old.width && moved.x>old.x && moved.y>old.y)
        val after=initial-old+moved
        editor.commit(after)
        check(Groups(app,test).tiles(r)==after)
        val quad=clean.preview(r,Grid(2,2)).swap(1,3)
        check(clean.applyPlan(r,quad))
        val restarted=Groups(app,test)
        check(restarted.plan(r)==quad && restarted.tiles(r)==pack(quad,all))
        check(restarted.applyPlan(r,restarted.preview(r,Grid(3,1))))
        check(restarted.tiles(r)==after)
        check(restarted.applyPlan(r,restarted.preview(r,Grid(2,2))))
        check(restarted.plan(r)==quad)
        val panel=app.groups.plan(Rail.Right)
        val dialog=if(panel.keys.size==3)layoutPicker(Rail.Right,panel,null,all) else layoutPicker(r,quad,null,all)
        val zone=zones[app.daily.zone]
        val city=app.daily.city
        val weather=app.daily.weather
        val focus=app.daily.focus
        withContext(Dispatchers.IO) {
            fun write(name:String,a:Art) {
                File(app.filesDir,"rail-"+name+".png").outputStream().use {
                    a.bmp.compress(Bitmap.CompressFormat.PNG,100,it)
                }
            }
            write("group",group)
            write("edit",controls)
            write("home",main)
            write("picker",dialog)
            write("calendar",Art(420,406).apply { calendarPanel(local.toLocalDate(),0) })
            write("clock",Art(400,400).apply { clockPanel(local.withZoneSameInstant(zone.second),zone.first) })
            write("timer",Art(408,414).apply { timerPanel(focus,now) })
            write("weather",Art(500,370).apply { sky(city,weather,false,now/1000) })
            write("day",Art(500,210).apply { skyline(500f,210f,true,false,city==0) })
        }
        Log.i("Islets","Group check passed: empty slot, resize, drag, reload, templates")
    } finally { app.deleteSharedPreferences(test) }
}
