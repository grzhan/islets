package dev.goldpulse

import kotlin.math.*

/** All samples are transient, in metres and in one tracking session. */
internal class TipMeasure {
    var start:Tip?=null
        private set
    var result:Float?=null
        private set
    var progress=0f
        private set
    private var since=0L
    private var last=0L
    private var anchor:Tip?=null
    private var mean:Tip?=null

    fun lost(){anchor=null;mean=null;progress=0f}

    // Fixed reference for the whole dwell. A slow continuous sweep must not qualify.
    fun sample(p:Tip?,ms:Long){
        if(result!=null)return
        if(p==null || !p.finite || p==Tip(0f,0f,0f) || (start?.distance(p)?:1f)<.03f){
            lost()
            return
        }
        if(ms-last !in 0..180 || (anchor?.distance(p)?:1f)>.012f){
            anchor=p;mean=p;since=ms
        }
        last=ms
        val a=mean?:p
        val avg=Tip(.8f*a.x+.2f*p.x,.8f*a.y+.2f*p.y,.8f*a.z+.2f*p.z)
        mean=avg
        progress=((ms-since)/1200f).coerceIn(0f,1f)
        if(progress==1f){
            val fixed=start
            if(fixed==null)start=avg else result=fixed.distance(avg)
            lost()
        }
    }
}

internal object Chime {
    val tunes=listOf("0247474202421070","4274574242102100","0754245702457420")
    val names=listOf("星港","潮汐","晴空","自编")
    val speeds=listOf(420,320,240)
    fun valid(score:String)=score.length==16 && score.all { it in '0'..'7' || it=='-' } && score.any {it!='-'}
    fun change(score:String,step:Int,note:Int):String =
        score.replaceRange(step,step+1,if(note<0)"-" else note.toString())
}
