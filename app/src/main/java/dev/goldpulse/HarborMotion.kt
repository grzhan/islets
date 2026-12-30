package dev.goldpulse

import kotlin.math.*

// Distances are in the bottle model's coordinates. The simulation follows
// touch time, independent of the selected speed or pause state of the clock.
internal class HarborMotion {
    private var lastAge=99f
    private var stroke=-1
    private var surge=0f
    private var speed=0f
    private var phase=0f
    private var deflection=0f
    private var rollSpeed=0f
    private var drift=0f
    private var lastAuto=Float.NaN
    private var high=0f
    private var vaneAngle=0f
    private var vaneVelocity=0f

    var x=0f
    var y=0f
    var z=0f
    var pitch=0f
    var yaw=0f
    var bank=0f
    var swell=0f
    var wave=0f
    var breeze=0f
    var rudder=0f
    var jib=0f
    var sail=0f
    var flag=0f
    var precipitation=0f
        private set
    private var delay=0f
    var wind=0f
    var beam=0f
    var elevation=0f
    var range=0f
    var light=0f
    var spotX=0f
    var spotY=0f
    var spotZ=0f
    var azimuth=0f

    private fun wrapped(angle:Float)=atan2(sin(angle),cos(angle))
    private fun mix(a:Float,b:Float,t:Float)=a+(b-a)*t
    private fun fade(u:Float):Float {
        val a=u.coerceIn(0f,1f)
        return a*a*(3-2*a)
    }

    fun draw(t:Float,h:MiniTouch,north:Float,paused:Boolean=false){
        val fresh=stroke!=h.stroke
        val dt=(if(fresh)h.age else h.age-lastAge).coerceIn(0f,.117f)
        lastAge=h.age
        // Easing the elapsed time itself would make rain run backwards.
        if(paused && h.zone.part==TouchPart.Bottle)delay+=dt*fade((3.26f-h.release)/.86f)
        precipitation=t+delay
        stroke=h.stroke
        val water=h.zone.part==TouchPart.Water
        val steady=h.pressed && water
        val paddle=h.pressed && h.zone.part==TouchPart.Vane
        val lamp=h.zone.part==TouchPart.Beacon
        val point=h.point
        val aim=if(steady)(point.x*1.16f+.217f*h.sweep).coerceIn(-1f,1f) else 0f
        val drive=if(steady)(h.sweep*1.36f-h.push*.44f+.342f*aim).coerceIn(-1f,1f) else 0f
        val gust=if(paddle)(.77f*h.sweep-.47f*h.push+h.dx*1.84f).coerceIn(-1f,1f) else 0f
        if(fresh){
            if(steady)rollSpeed+=if(point.x<.44f)-4.72f else 4.72f
            if(paddle)vaneVelocity+=if(point.x<0f)-10.71f else 10.71f
        }
        // Substep the springs so a slow frame cannot inject energy. Both
        // mooring tension and the restoring moment from the keel persist
        // between contacts. Let the hull roll back through the upright.
        val ticks=max(1,ceil(dt*150f).toInt())
        val step=dt/ticks
        repeat(ticks){
            speed+=step*(50.2f*(aim-surge)-10.8f*speed)
            surge=(surge+speed*step).coerceIn(-1.074f,1.074f)
            rollSpeed+=step*(88.6f*(drive-deflection)-5.311f*rollSpeed)
            deflection=(deflection+rollSpeed*step).coerceIn(-1.49f,1.49f)
            vaneVelocity+=step*(45.6f*(gust*2.43f-vaneAngle)-4.998f*vaneVelocity)
            vaneAngle=(vaneAngle+vaneVelocity*step).coerceIn(-3.106f,3.106f)
        }
        if(h.release>4.36f){
            surge=0f;speed=0f;deflection=0f;rollSpeed=0f;vaneAngle=0f;vaneVelocity=0f
        }
        val contact=if(water)h.amount else 0f
        phase=(phase+dt*8.53f)%6.2831853f
        wave=.51f*contact*sin(phase)+.46f*deflection
        swell=(.537f*contact+.309f*abs(deflection)+.085f*abs(speed)+.198f*abs(surge)).coerceAtMost(1f)
        breeze=(.389f*surge+.53f*deflection+.08f*speed).coerceIn(-1f,1f)
        // The forward end of the keel passes the pier to port. Travel
        // describes an arc around its mooring, clear of the shallows.
        x=.472f+.139f*surge
        z=.51f+.061f*abs(surge)+.019f*swell+.009f*wave
        y=.608f+.009f*sin(t*2.68f)+.0113f*wave
        pitch=.075f*sin(t*2.19f)+.098f*wave
        yaw=-1.148f+.188f*sin(t*.91f)-.267f*surge-.052f*deflection
        bank=.085f*cos(2.38f*t)+.156f*deflection-.062f*wave
        rudder=sin(2.81f*t)*.041f-.324f*breeze
        sail=.058f*sin(1.79f*t)+.21f*breeze+.039f*wave
        jib=.054f*sin(2.17f*t-.519f)-.139f*breeze+.033f*wave
        wind=north+vaneAngle
        flag=.196f*sin(5.61f*t)+.097f*sin(3.77f*t)+.569f*breeze+.229f*vaneAngle

        // Follow the shortest angular path through the ±pi seam. Project
        // the forward beam from the off-centre tower onto an inner circle
        // of the glass. Its contact glint stays within the bottle's wall.
        val auto=wrapped(t*1.18f)
        // Do not let the automatic motor pull the beam away from a still
        // finger. Remove its rotation before steering in the fixed frame.
        if(lamp && (h.pressed || h.release<.132f) && lastAuto.isFinite()){
            drift=wrapped(drift-wrapped(auto-lastAuto))
        }
        lastAuto=auto
        val target=atan2(-point.z-.418f,point.x-.338f)
        val goal=if(lamp && (h.pressed || h.release<.132f))wrapped(target-auto) else 0f
        val limit=if(h.pressed && lamp)12.43f else 5.47f
        drift=wrapped(drift+(wrapped(goal-drift)*(1-exp(-dt*16.13f))).coerceIn(-dt*limit,dt*limit))
        if(h.release>2.1f)drift=0f
        beam=wrapped(auto+drift)
        high=mix(high,if(lamp && h.pressed)(point.y-1.641f).coerceIn(-.244f,.239f) else 0f,
            1-exp(-dt*11.34f))
        light=if(lamp)fade((h.age+.024f)/.185f)*fade((.461f-h.release)/.46f) else 0f
        val vx=cos(beam)
        val vz=-sin(beam)
        val dot=vx*.338f-vz*.418f
        val travel=-dot+sqrt(dot*dot+1.214f*1.214f-.338f*.338f-.418f*.418f)
        spotX=.338f+travel*vx
        spotZ=-.418f+travel*vz
        spotY=1.641f+high
        azimuth=atan2(spotX,spotZ)
        elevation=atan2(high,travel)
        range=hypot(travel,high)
    }
}
