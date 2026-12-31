package dev.goldpulse

import androidx.compose.runtime.Composable

internal fun Pad.onVisible() {
    android.util.Log.i("Islets","Widget $id visible, host="+context.findHost<WidgetHostActivity>()?.javaClass?.simpleName)
    if(id==24 || id==27)listApps()
    if(id==71)showPhoto()
    if(id==26 || id==77)deck.begin()
    if(id==80)startGallery()
    if(id==76) {
        pause={music.pause()}
        release={music.stop()}
    }
    if(id in listOf(72,75,78,79,85)) {
        pause={synth.stop();v.set("playing" to false,"recording" to false)}
        release={synth.stop()}
    }
    if(id==123){pause={stopChime()};release={stopChime()}}
    if(id==82 || id==109)pause={stopFlowers(includeChime=true)}
}
internal fun Pad.advance(ms:Long):Long {
    if(id in listOf(1,10,82,83,109))syncTomato(ms)
    if(id==6 && d.l("end")>0 && ms>=d.l("end") && d.l("warn")!=d.l("end")) {
        d.set("warn" to d.l("end"));beep()
    }
    if(id in 21..23)runCatching {deviceSample(ms)}.onFailure {v.set("possible" to false)}
    if(id==26 || id==77)return deck.tick()
    if(id in onlineIds)refreshData()
    if(id==71 && !d.b("locked") && d.strings("files").size>1 && ms-v.l("last")>=d.n("every",20)*1000L)showPhoto(d.n("photo")+1)
    if(id==73 && !store.sandbox && (d.n("mode")==0 || d.n("sky")==0))app.daily.refresh(place=currentPlace())
    if(id==80 && imageJob?.isActive!=true)startGallery()
    if(id==79 && v.b("recording") && ms-v.l("recordAt")>=16000L)finishLoop(ms)
    if(id==44 || id==45 || id==49)lifestyleTick(ms)
    if(id in 28..30 || id==121)store.pc.refresh()
    if(id==121)checkTaskAlerts()
    return when(id) {
        40->if(d.l("start")>0)60 else 30000
        44->if(d.l("end")>ms)1000 else 30000
        45,49->if(d.l("start")>0L)500 else 30000
        71->if(d.count("files")>1 && !d.b("locked"))1000 else 30000
        72,76,78,79->if(v.b("playing") || v.b("recording") || ms-v.l("pressed") in 0..300)75 else 30000
        73->5000
        123->if(v.b("playing"))100 else 30000
        74,75,110->30000
        81->if(ms-v.l("toss")<520)48 else 30000
        82,109->if(ms-v.l("happy") in 0..2700)2800-(ms-v.l("happy")) else 30000
        84->if(d.l("until")>=ms)1000 else 30000
        85->if(ms-v.l("last")<2000)65 else 30000
        87->if(ms-v.l("spin")<2250)46 else 30000
        88->if(ms-v.l("roll")<500)62 else 30000
        92->if(d.l("start")>0 && d.n("status")==0)500 else 30000
        93->if(ms<v.l("hide"))100 else 30000
        21->15000
        22->5000
        23,28,29,30,121->1000
        27->3000
        13->prompterTick(ms)
        59->if(d.s("instant").isEmpty())1000 else 30000
        1,6->if(d.l("end")>0)1000 else 30000
        9->if(d.l("start")>0)1000 else 30000
        14->if(v.l("from")>0)500 else 30000
        64->1000
        else->30000
    }
}
@Composable
internal fun InteractiveLayer(pad:Pad,art:Face,active:Boolean) {
    if(pad.id==4)TaskDrag(pad,art)
    if(pad.id==12)DrawLayer(pad)
    if(pad.id==57 || pad.id==80 && pad.v.b("zoom"))MediaDrag(pad)
    if(pad.id==26 || pad.id==77)PlayerGestures(pad,active)
    if(pad.id==33 || (pad.id==37 && !pad.v.b("enlarged")))TimeDrag(pad,pad.id==37)
    if(pad.id==36)pad.v.lunarPass()?.let { LunarTimeline(pad,it,active) }
}
