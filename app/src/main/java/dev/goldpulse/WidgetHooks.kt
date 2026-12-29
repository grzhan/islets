package dev.goldpulse

import androidx.compose.runtime.Composable

internal fun Pad.onVisible() {
    if(id==24 || id==27)listApps()
}
internal fun Pad.advance(ms:Long):Long {
    if(id in listOf(1,10,82,83))syncTomato(ms)
    if(id==6 && d.l("end")>0 && ms>=d.l("end") && d.l("warn")!=d.l("end")) {
        d.set("warn" to d.l("end"));beep()
    }
    if(id in 21..23)runCatching {deviceSample(ms)}.onFailure {v.set("possible" to false)}
    if(id==26)sessions()
    if(id in onlineIds)refreshData()
    if(id==44 || id==45 || id==49)lifestyleTick(ms)
    if(id in 28..30)store.pc.refresh()
    return when(id) {
        40->if(d.l("start")>0)60 else 250
        44,45,49->if(d.l("start")>0L)500 else 1000
        21->15000
        22->5000
        23,26,28,29,30->1000
        27->3000
        13->if(v.l("start")>0)50 else 250
        59->if(d.s("instant").isEmpty())1000 else 30000
        1,6,9,14,16,64->1000
        else->30000
    }
}
@Composable
internal fun InteractiveLayer(pad:Pad,art:Face) {
    if(pad.id==12)DrawLayer(pad)
    if(pad.id==33 || pad.id==37)TimeDrag(pad,pad.id==37)
}
