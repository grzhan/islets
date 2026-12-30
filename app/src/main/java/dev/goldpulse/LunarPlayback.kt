package dev.goldpulse

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import kotlin.math.abs
import kotlin.math.roundToInt

internal fun Record.lunarPass()=sub("eclipse")?.let{
    LunarPass(it.getLong("peak"),it.getDouble("partial"),it.getDouble("total"),it.getDouble("penumbra"))
}

private fun Pad.seekEclipse(epoch:Long,forward:Boolean=false,onlyTotal:Boolean=false){
    sequenceJob?.cancel()
    v.set("replaying" to false,"searchPass" to true)
    sequenceJob=scope.launch {
        try{
            val pass=withContext(Dispatchers.Default){LunarPass.find(epoch,forward,onlyTotal)}
            v.set("searchPass" to false,"moment" to 0,"moonReset" to v.n("moonReset")+1,
                "eclipse" to obj("peak" to pass.peak,"total" to pass.total,
                    "partial" to pass.partial,"penumbra" to pass.penumbra))
        }catch(cancel:CancellationException){
            throw cancel
        }catch(_:Exception){
            v.set("searchPass" to false)
            toast("没能计算这场月食")
        }
    }
}

internal fun Face.lunarHeader(ms:Long,pass:LunarPass?){
    val loading=v.b("searchPass")
    btn(if(loading)"计算中" else if(pass==null)"月食" else "月相",127,12,62,42,if(pass!=null)2 else 0,16){
        if(pass==null && !loading)pad.seekEclipse(ms+86_400_000L,onlyTotal=true)
        else {
            pad.sequenceJob?.cancel()
            v.set("searchPass" to false,"replaying" to false,"eclipse" to null,"moment" to 0,
                "moonReset" to v.n("moonReset")+1)
        }
    }
    btn("正面",196,12,67,42,0,16){v.add("moonReset")}
}

internal fun Face.eclipsePanel(pass:LunarPass,ms:Long){
    val step=v.n("moment")
    val playing=v.b("replaying")
    val elapsed=abs(ms-pass.peak)/60000.0
    val state=when {
        step==0->"食甚"
        elapsed<=pass.total->"全食"
        elapsed<=pass.partial->"偏食"
        elapsed<=pass.penumbra->"半影"
        ms<pass.peak->"食前"
        else->"结束"
    }
    val day=localDate(ms)
    middle("$day   ${pass.name}",89,15,muted,202,354)
    middle("${hhmm(ms)}  $state",128,27,ink,202,354)
    if(step==0){
        val duration=if(pass.total>0)"全食持续 "+(2*pass.total).roundToInt()
            else "偏食持续 "+(2*pass.partial).roundToInt()
        middle("$duration 分钟",166,17,accent,199,354)
    }else btn("食甚   ${hhmm(pass.peak)}",267,140,172,41,0,16){
        v.set("replaying" to false,"moment" to 0)
    }
    val mid=354f
    val w=95f
    val y=211f
    fun segment(length:Double,tint:Int){
        val span=(w*length/pass.minutes).toFloat()
        if(span>.01f)line(mid-span,y,mid+span,y,tint,7f)
    }
    segment(pass.minutes.toDouble(),fade(accent,47))
    segment(pass.partial,fade(accent,125))
    segment(pass.total,colors.tone("BB5928","FF996A"))
    line(mid,202f,mid,220f,accent,1.3f)
    val cx=mid+step*w/256
    dot(cx,y,10.5f,colors.buttonFill)
    dot(cx,y,8f,accent)
    middle(hhmm(pass.instant(-256)),243,15,muted,81,281)
    middle(hhmm(pass.instant(256)),243,15,muted,81,425)
    middle("地心模拟  ·  本地时间",271,14,muted,204,354)
    val play=when {
        playing->"暂停"
        step>=256->"重播"
        step==0->"播放"
        else->"继续"
    }
    buttons("上一场" to {pad.seekEclipse(pass.peak)},play to {
        if(playing)v.set("replaying" to false)
        else v.set("moment" to if(step==0||step>=256)-256 else step,"replaying" to true)
    },"下一场" to {pad.seekEclipse(pass.peak,forward=true)},selected=1)
}

@Composable
internal fun LunarTimeline(pad:Pad,pass:LunarPass,active:Boolean){
    val v=pad.v
    val playing=v.b("replaying")
    // The replay is confined to this visible widget and stops at egress.
    LaunchedEffect(pad,pass.peak,playing,active){
        if(!playing||!active)return@LaunchedEffect
        while(isActive && v.b("replaying")){
            delay(62)
            if(!v.b("replaying"))break
            val step=(v.n("moment")+2).coerceAtMost(256)
            v.set("moment" to step,"replaying" to (step<256))
        }
    }
    if(v.b("enlarged"))return
    Box(Modifier.offset(259.dp,187.dp).size(190.dp,62.dp).pointerInput(pad,pass.peak){
        awaitEachGesture {
            val first=awaitFirstDown(requireUnconsumed=false)
            fun update(x:Float){
                val step=((x/size.width).coerceIn(0f,1f)*512-256).roundToInt()
                v.set("moment" to step,"replaying" to false)
            }
            update(first.position.x)
            first.consume()
            do{
                val p=awaitPointerEvent().changes.firstOrNull{it.id==first.id}?:break
                update(p.position.x)
                p.consume()
            }while(p.pressed)
        }
    })
}
