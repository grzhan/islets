package dev.goldpulse

import java.time.*

internal fun dialChecks(app:IsletsApp,theme:Palette,write:(String,Art)->Unit) {
    check(Dial.entries.size==9)
    val t=ZonedDateTime.of(2026,12,30,10,8,37,0,shanghai)
    val d=app.daily
    val old=d.dial
    val oldTime=d.clockPlace
    val oldIdx=d.zone
    try {
        for(dial in Dial.entries){
            d.wear(dial)
            check(Daily(app).dial==dial)
            check(dial.step(1).step(-1)==dial)
            val art=Art(400,400,theme).apply{clockPanel(t,"上海",dial)}
            checkButtons(art)
            write("dial"+dial.ordinal,art)
            for(h in listOf(0,5,7,12,17,20,23)){
                val at=t.withHour(h).withMinute(if(h==23)59 else h).withSecond(if(h==23)59 else 0)
                val frame=Art(400,400,theme,true).apply {
                    clockPanel(at,"圣彼得堡",dial);picture!!.endRecording()
                }
                if(dial==Dial.Coast && h in setOf(0,5,17,20))write("coast"+h,frame)
                checkButtons(frame)
            }
        }
        val gallery=Art(400,400,theme).apply{dialGallery(t,Dial.Silver)}
        checkButtons(gallery)
        write("dialMenu",gallery)
        val places=Art(400,400,theme).apply {
            clockPlaces(d,clockDefaults(d).take(8),t.toInstant().toEpochMilli(),0,true,false)
        }
        checkButtons(places);write("clockPlaces",places)
        val ny=City("纽约",40.7,-74.0,-5128581,"美国","US","America/New_York")
        d.clockAt(ny)
        check(Daily(app).clockZone==eastern)
        check(t.withZoneSameInstant(d.clockZone).hour==21)
        d.switchZone(0)
        check(Daily(app).clockPlace==null)
    } finally {
        d.wear(old)
        d.switchZone(oldIdx)
        oldTime?.let(d::clockAt)
    }
}
