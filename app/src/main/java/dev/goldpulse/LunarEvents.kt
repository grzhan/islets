package dev.goldpulse

import io.github.cosinekitty.astronomy.EclipseKind
import io.github.cosinekitty.astronomy.LunarEclipseInfo
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.lunarEclipsesAfter
import kotlin.math.ceil

// Windows use the astronomical contact intervals, with a short lead-in
// for comparing both quiet limbs. No location or network is needed.
internal data class LunarPass(
    val peak:Long,val partial:Double,val total:Double,val penumbra:Double
) {
    val minutes=ceil(penumbra).toInt()+4
    val name get()=if(total>0)"月全食" else "月偏食"
    fun instant(step:Int)=peak+minutes*60_000L*step.coerceIn(-256,256)/256

    companion object {
        fun find(since:Long,forward:Boolean,onlyTotal:Boolean=false):LunarPass {
            fun matches(e:LunarEclipseInfo)=e.kind==EclipseKind.Total||
                (!onlyTotal && e.kind==EclipseKind.Partial)
            val t=Time.fromMillisecondsSince1970(since)
            val event=if(forward)lunarEclipsesAfter(t.addDays(1.0)).first(::matches)
            else {
                var days=if(onlyTotal)1100.0 else 750.0
                var found:LunarEclipseInfo?=null
                while(found==null){
                    found=lunarEclipsesAfter(t.addDays(-days))
                        .takeWhile{it.peak.toMillisecondsSince1970()<since-86_400_000L}
                        .lastOrNull(::matches)
                    days*=2
                }
                found
            }
            return LunarPass(event.peak.toMillisecondsSince1970(),event.sdPartial,event.sdTotal,event.sdPenum)
        }
    }
}
