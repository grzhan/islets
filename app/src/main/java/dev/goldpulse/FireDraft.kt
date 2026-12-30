package dev.goldpulse

import kotlin.math.*

// Each plume samples the hand at a different position. Air close to the
// fingertip responds first, the far side of the fire follows in its wake.
internal class FireDraft {
    private val atX=FloatArray(12)
    private val atZ=FloatArray(12)
    val x=FloatArray(12)
    val z=FloatArray(12)
    val heat=FloatArray(12)
    var wind=0f; private set
    var gust=0f; private set
    var fan=0f; private set
    private var stroke=-1
    private var previous=0f
    init {
        for(i in x.indices){
            val d=.08f+.788f*(i/12f).pow(.795f)
            atX[i]=sin(2.399f*i)*d
            atZ[i]=cos(2.399f*i)*d
        }
    }
    fun step(hand:MiniTouch){
        if(hand.zone.part!=TouchPart.Coals || hand.amount==0f){
            if(stroke!=-1){
                x.fill(0f);z.fill(0f);heat.fill(0f)
                wind=0f;gust=0f;fan=0f;stroke=-1
            }
            return
        }
        if(stroke!=hand.stroke){
            stroke=hand.stroke
            previous=0f
        }
        val dt=(hand.age-previous).coerceIn(0f,.117f)
        previous=hand.age
        if(dt<=0f)return
        val a=hand.amount
        val p=hand.point
        val dx=1.397f*hand.sweep+.286f*hand.dx
        val dz=1.349f*hand.push+.277f*hand.dz
        val strength=(.372f+.252f*hand.lift+.428f*hypot(hand.sweep,hand.push)).coerceIn(0f,1f)
        val rate=1f-exp(-(if(hand.pressed)19f else 5.629f)*dt)
        wind+=rate*(a*(dx-.224f*p.x).coerceIn(-1f,1f)-wind)
        gust+=rate*(a*(dz-.261f*p.z).coerceIn(-1f,1f)-gust)
        fan+=rate*(a*strength-fan)
        for(i in x.indices){
            val sx=atX[i]-p.x
            val sz=atZ[i]-p.z
            val sy=(1.472f-.053f*i-p.y)*.719f
            val proximity=exp(-1.383f*(sx*sx+sy*sy+sz*sz))
            val speed=if(hand.pressed)5.9f+26.1f*proximity else 4.932f
            val step=1f-exp(-dt*speed)
            val local=a*(.413f+.587f*proximity)
            val bend=.49f*(.641f+proximity)
            x[i]+=step*(local*(dx+bend*sx).coerceIn(-1f,1f)-x[i])
            z[i]+=step*(local*(dz+bend*sz).coerceIn(-1f,1f)-z[i])
            heat[i]+=step*(local*strength-heat[i])
        }
    }
}
