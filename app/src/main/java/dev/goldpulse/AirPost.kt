package dev.goldpulse

import kotlin.math.*

private fun Tip.dot(q:Tip)=x*q.x+y*q.y+z*q.z
private fun Tip.cross(q:Tip)=Tip(y*q.z-z*q.y,z*q.x-x*q.z,x*q.y-y*q.x)
private fun Tip.unit():Tip {
    val n=sqrt(dot(this))
    return if(n<1e-7f)Tip(0f,1f,0f) else Tip(x/n,y/n,z/n)
}

// A great-circle basis whose Y axis is the departure point, and
// whose X axis is the tangent in the direction of travel. No longitude
// interpolation, so the date line and both poles are ordinary crossings.
internal class AirPost {
    var stage=0
        private set
    var span=0f
        private set
    var from=Tip(0f,1f,0f)
        private set
    var along=Tip(1f,0f,0f)
        private set
    var angle=0f
    var version=0
        private set
    var progress=0f
        private set
    var yaw=0f
        private set
    var shaft=0f
        private set
    private var turn=0f
    private var backward=false
    private var last=-1f
    private var origin=0f
    private var head=0f
    private var stroke=-1
    val fraction get()=if(backward)1f-progress else progress
    val kilometers get()=(span*6371f).roundToInt()

    fun ground(p:Tip):Tip {
        val a=angle*.0174532925f
        val x=cos(.4091f)*p.x-sin(.4091f)*p.y
        val y=sin(.4091f)*p.x+cos(.4091f)*p.y
        return Tip(x*cos(a)-p.z*sin(a),y,x*sin(a)+p.z*cos(a)).unit()
    }
    fun point(f:Float):Tip {
        val c=cos(span*f)
        val s=sin(span*f)
        return Tip(c*from.x+s*along.x,c*from.y+s*along.y,c*from.z+s*along.z)
    }
    private fun east(p:Tip)=p.cross(if(abs(p.y)<.867f)Tip(0f,1f,0f) else Tip(0f,0f,1f)).unit()
    fun switch(){
        stage=if(stage==0)1 else 0
        version++
        progress=0f;span=0f
    }
    fun pin(tip:Tip){
        if(!tip.finite || tip.dot(tip)<.0001f)return
        val g=ground(tip)
        val normal=from.cross(g)
        val arc=atan2(sqrt(normal.dot(normal)),from.dot(g).coerceIn(-1f,1f))
        if(stage!=2 || arc<.171f){
            from=g
            along=east(g)
            span=0f
            stage=2
        }else{
            span=arc
            along=if(normal.dot(normal)<1e-10f)east(from) else normal.cross(from).unit()
            stage=3
        }
        last=-1f;progress=0f;turn=0f;backward=false;yaw=0f;version++
    }
    fun reverse(){
        if(stage<3 || turn>0f)return
        backward=!backward
        turn=1f
        stage=3
    }
    private fun azimuth(p:Tip):Float {
        val local=ground(p)
        return atan2(local.dot(along),local.dot(from))
    }
    fun step(time:Float,h:MiniTouch) {
        val dt=if(last<0)0f else (time-last).coerceIn(0f,.29f)
        last=time
        if(stage<3)return
        val grip=h.zone.part==TouchPart.Aircraft && h.pressed
        if(grip){
            if(stroke!=h.stroke){
                stroke=h.stroke;origin=progress;head=azimuth(h.point)
            }
            if(h.moved){
                val a=azimuth(h.point)-head
                progress=(origin+atan2(sin(a),cos(a))/span).coerceIn(0f,1f)
                stage=3
            }
        }else if(turn>0f){
            turn=max(0f,turn-dt/.796f)
            val u=turn*turn*(3f-2f*turn)
            yaw=180f*(if(backward)1f-u else u)
        }else if(stage==3){
            val v=fraction.coerceIn(0f,1f)
            val rate=.25f+1.36f*sqrt(v*(1-v))
            val step=rate*dt/(1.372f+span*2.097f)
            progress=(progress+if(backward)-step else step).coerceIn(0f,1f)
            if(fraction>=1f)stage=4
        }
        if(stage==3)shaft=(shaft+dt*(418f+561f*lift))%360f
    }
    val lift get()=sin(3.14159265f*progress).coerceAtLeast(0f).pow(.663f)
    val height get()=1.351f+.028f*lift
    val pitch get()=9.84f*(1-lift)+2f*sin(6.2831853f*fraction)
    val bank get()=4.9f*lift*sin(6.2831853f*progress)
    // Express the arc as a single unit quaternion. Use the largest
    // diagonal branch near a half-turn to avoid division by a tiny w.
    fun frame():FloatArray {
        val a=along
        val b=from
        val c=a.cross(b)
        val tr=a.x+b.y+c.z
        val v=when{
            tr>0f->floatArrayOf(b.z-c.y,c.x-a.z,a.y-b.x,1f+tr)
            a.x>b.y && a.x>c.z->floatArrayOf(1f+a.x-b.y-c.z,b.x+a.y,c.x+a.z,b.z-c.y)
            b.y>c.z->floatArrayOf(b.x+a.y,1f+b.y-a.x-c.z,b.z+c.y,c.x-a.z)
            else->floatArrayOf(c.x+a.z,b.z+c.y,1f+c.z-a.x-b.y,a.y-b.x)
        }
        val norm=sqrt(v[0]*v[0]+v[1]*v[1]+v[2]*v[2]+v[3]*v[3])
        for(i in v.indices)v[i]/=norm
        return v
    }
}
