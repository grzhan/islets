package dev.goldpulse

import kotlin.math.*

// Coordinates below are in the GLB root's space (Y up, +Z toward the viewer).
// A hit belongs to the part touched on entry, even while its joint moves.
internal enum class TouchPart {
    Coals, Skewer, Glass, Leaves, Pond, Earth, Moon, Bottle, Vane, Beacon, Water, Planet, Pet, Belly, Paw, Tail, Wing, Sails, Falls, Island, Puffin, Citrus, Basket, Aircraft, Joint, Clockwork
}
internal data class TouchZone(val part:TouchPart,val index:Int=0)
internal data class Tip(val x:Float,val y:Float,val z:Float) {
    val finite get()=x.isFinite() && y.isFinite() && z.isFinite()
    fun distance(other:Tip):Float {
        val a=x-other.x
        val b=y-other.y
        val c=z-other.z
        return sqrt(a*a+b*b+c*c)
    }
}

// A flywheel stores only the additional rotation. The model's own angular
// motion keeps its phase. Integrate the exponential exactly at every frame
// rate, including when several windows share the same device.
internal class Flywheel(private val drag:Float,private val maxSpeed:Float) {
    var angle=0f
        private set
    var rate=0f
        private set
    fun brake(){ rate=0f }
    fun spin(speed:Float){ rate=speed.coerceIn(-maxSpeed,maxSpeed) }
    fun turn(delta:Float,dt:Float){
        val step=delta.coerceIn(-maxSpeed*dt,maxSpeed*dt)
        angle=(angle+step)%360f
        spin(rate+(step/dt-rate)*(1f-exp(-24f*dt)))
    }
    fun run(dt:Float){
        if(abs(rate)<.4f){brake();return}
        val decayed=rate*exp(-drag*dt)
        angle=(angle+(rate-decayed)/drag)%360f
        rate=decayed
    }
}

internal class MiniTouch(val metersPerUnit:Float) {
    init { require(metersPerUnit.isFinite() && metersPerUnit>0f) }
    var zone=TouchZone(TouchPart.Island)
        private set
    var point=Tip(0f,0f,0f)
        private set
    private var start=point
    private var normal=Tip(0f,0f,0f)
    private var down=0L
    private var last=0L
    private var motionTime=0L
    private var owner:Long?=null
    val pressed get()=owner!=null
    var moved=false
        private set
    var stroke=0
        private set
    var age=99f
        private set
    var release=99f
        private set
    var amount=0f
        private set
    var sweep=0f
        private set
    var lift=0f
        private set
    var push=0f
        private set
    val dx get()=point.x-start.x
    val dy get()=point.y-start.y
    val dz get()=point.z-start.z
    val globe=Flywheel(2.17f,379f)
    val moon=Flywheel(1.82f,246f)
    val wheel=Flywheel(1.174f,624f)
    val face=Flywheel(2.04f,351f)
    val dial=Flywheel(2.31f,226f)
    private var selected:Flywheel?=null
    private var moving=false
    // Pose edits and winding have no trailing contact effects. Music drives its own clock.
    val running get()=pressed || moving ||
        (zone.part!=TouchPart.Joint && zone.part!=TouchPart.Clockwork && release<4.5f)

    fun owns(pointer:Long)=pointer==owner
    fun begin(pointer:Long,hit:TouchZone,p:Tip,time:Long,zoom:Boolean=false,surface:Tip?=null):Boolean {
        if(!p.finite || pressed || maxOf(abs(p.x),abs(p.y),abs(p.z))*metersPerUnit>.52f)return false
        owner=pointer
        stroke++
        down=time;last=time;motionTime=time
        start=p;point=p;zone=hit
        normal=surface?:Tip(0f,0f,0f)
        age=0f;release=0f;amount=.21f
        sweep=0f;push=0f;lift=0f;moved=false
        selected=when(hit.part){
            TouchPart.Earth->globe
            TouchPart.Moon->moon
            TouchPart.Sails->wheel
            TouchPart.Planet->if(zoom)face else dial
            else->null
        }
        selected?.brake()
        return true
    }

    private fun turn(a:Tip,b:Tip):Float {
        // atan2(cross, dot) avoids a 360-degree kick when crossing the seam.
        fun arc(x:Float,y:Float,u:Float,v:Float)=atan2(x*v-y*u,x*u+y*v)*57.29578f
        return when(zone.part){
            TouchPart.Sails->{
                // Project onto the plane of the windmill blades, yawed .217 rad.
                fun radial(p:Tip)=.97655f*(p.x+.571f)-.21530f*(p.z-.204f)
                val x=radial(a);val y=a.y-1.38f
                val u=radial(b);val v=b.y-1.38f
                if(min(hypot(x,y),hypot(u,v))>.204f) arc(x,y,u,v)
                else -97f*(u-x)
            }
            TouchPart.Earth->{
                // Rotation is about the inclined polar axis, not the Y axis of the window.
                val x=.91748f*a.x-.39780f*a.y
                val u=.91748f*b.x-.39780f*b.y
                if(min(hypot(x,a.z),hypot(u,b.z))>.57f) arc(a.z,x,b.z,u)
                else (u-x)*51f
            }
            TouchPart.Moon->arc(a.z,a.x,b.z,b.x)
            TouchPart.Planet->if(selected===dial){
                if(min(hypot(a.x,a.z),hypot(b.x,b.z))>1.58f)arc(a.z,a.x,b.z,b.x)
                else (b.x-a.x)*19f
            }else (b.x-a.x)*21f
            else->0f
        }
    }

    fun move(pointer:Long,p:Tip,time:Long):Boolean {
        if(!owns(pointer) || !p.finite || time<last)return false
        val dt=((time-last)*.001f).coerceIn(.006f,.09f)
        val dis=p.distance(point)*metersPerUnit
        // Reject invalid end-of-track coordinates instead of flinging the model.
        if(dis>.172f || p.distance(start)*metersPerUnit>.57f)return false
        last=time
        if(!moved){
            // A fingertip normally goes a few millimetres *into* an object.
            // Measure a swipe in the tangent plane, allowing for compression.
            val x=p.x-start.x;val y=p.y-start.y;val z=p.z-start.z
            val along=x*normal.x+y*normal.y+z*normal.z
            val tangent=sqrt(max(0f,x*x+y*y+z*z-along*along))
            if(tangent*metersPerUnit<.0047f && abs(along)*metersPerUnit<.021f)return true
        }
        if(dis<.00037f)return true
        moved=true
        val blend=1f-exp(-dt*26f)
        val scale=metersPerUnit*2.84f/dt
        fun damp(v:Float,d:Float)=v+blend*((d*scale).coerceIn(-1f,1f)-v)
        sweep=damp(sweep,p.x-point.x)
        lift=damp(lift,p.y-point.y)
        push=damp(push,p.z-point.z)
        selected?.turn(turn(point,p),dt)
        point=p
        motionTime=time
        return true
    }

    // Returns true only for a short, stationary contact. Drag release and
    // cancellation must not feed a fish, change focus, or toggle a preference.
    fun end(pointer:Long,time:Long):Boolean {
        if(!owns(pointer))return false
        val tap=!moved && time-down in 0L..475L
        if(time-motionTime>105L || !moved)selected?.brake()
        owner=null
        selected=null
        release=0f
        return tap
    }

    fun cancel(){
        owner=null
        selected=null
        amount=0f;release=99f;age=99f
        sweep=0f;lift=0f;push=0f
        globe.brake();moon.brake();wheel.brake();face.brake();dial.brake()
        moving=false
    }

    fun step(seconds:Float,time:Long){
        if(pressed && time-last>1250L) {
            selected?.brake()
            selected=null;owner=null;release=0f
        }
        val dt=seconds.coerceIn(0f,.117f)
        age=min(99f,age+dt)
        if(!pressed)release=min(99f,release+dt)
        amount=(1f-.79f*exp(-age*21f))*exp(-max(0f,release-.058f)*3.58f)
        if(amount<.001f)amount=0f
        val decay=exp(-dt*5.2f)
        sweep*=decay;lift*=decay;push*=decay
        if(pressed && time-motionTime>105L)selected?.brake()
        if(selected!==globe)globe.run(dt)
        if(selected!==moon)moon.run(dt)
        if(selected!==wheel)wheel.run(dt)
        if(selected!==face)face.run(dt)
        if(selected!==dial)dial.run(dt)
        moving=globe.rate!=0f||moon.rate!=0f||wheel.rate!=0f||face.rate!=0f||dial.rate!=0f
    }
}
