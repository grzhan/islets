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
        val prefs=app.getSharedPreferences(test,0)
        fun config(night:Int)=android.content.res.Configuration(app.resources.configuration).apply {
            uiMode=(uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
        val day=config(android.content.res.Configuration.UI_MODE_NIGHT_NO)
        val night=config(android.content.res.Configuration.UI_MODE_NIGHT_YES)
        val state=AppearanceState(prefs,day)
        check(state.mode==Appearance.System && state.colors==Palette.Light)
        state.update(night)
        check(state.colors==Palette.Dark)
        state.select(Appearance.Light)
        check(state.colors==Palette.Light && AppearanceState(prefs,night).colors==Palette.Light)
        state.select(Appearance.Dark)
        state.update(day)
        check(state.colors==Palette.Dark && AppearanceState(prefs,day).colors==Palette.Dark)
        state.select(Appearance.System)
        check(state.colors==Palette.Light && AppearanceState(prefs,night).colors==Palette.Dark)
        checkWorkspaces(app)
        val theme=app.colors
        val r=Rail.Left
        val group=groupArt(app,ready=true)
        val controls=barArt(theme,r,true,3,true)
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
        val dialog=if(panel.keys.size==3)layoutPicker(theme,Rail.Right,panel,null,all) else layoutPicker(theme,r,quad,null,all)
        val dark=Palette.Dark
        val darkHome=hubArt(app,now,ready=true,theme=dark)
        val darkGroup=groupArt(app,ready=true,theme=dark)
        val darkPicker=layoutPicker(dark,r,quad,null,all)
        val menu=hubArt(app,now,ready=true,theme=Palette.Light)
        check(listOf(menu,darkHome,darkGroup).all { a->a.targets.count { it.key=="appearance" }==1 })
        menu.appearanceMenu(app.appearance.mode,app.appearance.systemDark)
        check(menu.targets.map { it.key }==listOf("dismiss","theme/System","theme/Light","theme/Dark"))
        Log.i("Islets","Appearance check passed: configuration, overrides, reload, menu")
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
            write("dark-home",darkHome)
            write("dark-group",darkGroup)
            write("dark-picker",darkPicker)
            write("dark-clock",Art(400,400,dark).apply { clockPanel(local.withZoneSameInstant(zone.second),zone.first) })
            write("dark-calendar",Art(420,406,dark).apply { calendarPanel(local.toLocalDate(),0) })
            write("dark-timer",Art(408,414,dark).apply { timerPanel(focus,now) })
            write("dark-day",Art(500,210,dark).apply { landscape(500f,210f,city,SkyLight(true,false,false,0)) })
            write("dark-weather",Art(500,370,dark).apply { sky(city,weather,false,now/1000) })
            write("dark-edit",barArt(dark,r,true,3,true))
            write("menu",menu)
            write("group",group)
            write("edit",controls)
            write("home",main)
            write("picker",dialog)
            write("calendar",Art(420,406,theme).apply { calendarPanel(local.toLocalDate(),0) })
            write("clock",Art(400,400,theme).apply { clockPanel(local.withZoneSameInstant(zone.second),zone.first) })
            write("timer",Art(408,414,theme).apply { timerPanel(focus,now) })
            write("weather",Art(500,370,theme).apply { sky(city,weather,false,now/1000) })
            write("day",Art(500,210,theme).apply { landscape(500f,210f,city,SkyLight(true,false,false,0)) })
        }
        Log.i("Islets","Group check passed: empty slot, resize, drag, reload, templates")
    } finally { app.deleteSharedPreferences(test) }
}

private fun checkWorkspaces(app:IsletsApp) {
    val test="workspaces-preview-test"
    app.deleteSharedPreferences(test)
    try {
        val prefs=app.getSharedPreferences(test,0)
        check(prefs.edit().putBoolean("mode",true).putBoolean("initialized",true)
            .putBoolean("showLeft",true).putBoolean("showTop",true).commit())
        val groups=Groups(app,test)
        val all=app.cards().associateBy {it.key}
        val ids=listOf(25,1,2,11,81,82,74,75,80,12,13,15,83,85,87,91,92,99)
        val keys=ids.map{spec(it).key}
        val grids=listOf(Grid(2,3),Grid(3,2),Grid(1,6))
        for(r in Rail.entries){
            val part=keys.drop(r.ordinal*6).take(6)
            val plan=planFor(grids[r.ordinal],part)
            groups.save(r,pack(plan,all))
            check(groups.applyPlan(r,plan,true))
            val ts=groups.tiles(r)
            groups.save(r,ts.drop(1)+ts.first().copy(width=212f,x=44f,y=67f))
        }
        val saved=groups.snapshot("全部十八个")
        check(saved.getBoolean("group"))
        val expected=Rail.entries.associateWith{groups.tiles(it)}
        val swapped=org.json.JSONObject(saved.toString())
        swapped.put("Left",saved.getJSONObject("Top"))
        swapped.put("Top",saved.getJSONObject("Left"))
        val shown=mutableMapOf<Rail,Boolean>()
        var applied=0
        groups.restoreGroupLayout(swapped,{applied++}) { rail,show->shown[rail]=show }
        check(groups.owner("w25")==Rail.Top && applied==1)
        check(shown[Rail.Right]==false && shown[Rail.Top]==true && shown[Rail.Left]==true)
        val before=groups.snapshot("before").toString()
        val broken=org.json.JSONObject(saved.toString()).apply {put("Right",saved.getJSONObject("Left"))}
        groups.restoreGroupLayout(broken,{error("bad snapshot applied")}) { _,_->error("should validate all before opening") }
        check(before==groups.snapshot("before").toString())
        groups.restoreGroupLayout(saved,{applied++}) { r,show->shown[r]=show }
        check(applied==2 && groups.owner("w25")==Rail.Left)
        val reloaded=Groups(app,test)
        for(r in Rail.entries){
            check(reloaded.plan(r).grid==grids[r.ordinal])
            check(reloaded.tiles(r)==expected.getValue(r)){"Lost positions on $r"}
        }
        val oldLayout=org.json.JSONObject(saved.toString().replace("\"w99\"","\"w100\""))
        reloaded.restoreGroupLayout(oldLayout) { _,_-> }
        check(reloaded.tiles(Rail.Top)==expected.getValue(Rail.Top).filterNot{it.key=="w99"})
        check(reloaded.plan(Rail.Top).keys==keys.takeLast(6).dropLast(1))
    } finally {app.deleteSharedPreferences(test)}
}
