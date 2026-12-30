package dev.goldpulse

import kotlin.math.*

// The pivot is between the feet, expressed in the island's coordinates.
// A short tap greets the bird. Keeping a finger there lets it hop aboard.
// Finger time stays in seconds, independent of the speed of the windmill.
internal class PuffinMotion {
    var x=DOCK_X; private set
    var y=DOCK_Y; private set
    var z=DOCK_Z; private set
    var yaw=HOME; private set
    var bank=0f; private set
    var forward=0f; private set
    var spread=0f; private set
    var flex=0f; private set
    var tuck=0f; private set
    var chirp=0f; private set
    var wink=0f; private set
    var bow=0f; private set
    var attention=0f; private set
    var phase=0f; private set
    var state=0; private set
    // Leave the air above the bird free when it follows a high hand.
    val lift get()=.876f*smooth((y-.696f)/.771f)
    private var startX=x
    private var startY=y
    private var startZ=z
    private var startYaw=yaw
    private var raised=false
    private var active=false
    private var stroke=-1
    private var lastAge=0f
    private var elapsed=0f
    private var duration=0f
    private var leap=0f
    private var previousFlight=0f
    private var heading=HOME
    private var travelWeight=0f
    private var handTurn=0f
    private var tailwind=0f

    private fun smooth(v:Float):Float {
        val u=v.coerceIn(0f,1f)
        return u*u*(3-2*u)
    }
    private fun arch(u:Float)=sin(PI.toFloat()*u.coerceIn(0f,1f)).coerceAtLeast(0f)
    private fun snapshot(){
        startX=x;startY=y;startZ=z;startYaw=yaw
        previousFlight=spread
        elapsed=0f
    }
    private fun turn(a:Float,b:Float,u:Float)=a+atan2(sin(b-a),cos(b-a))*u
    private fun restore(){
        x=DOCK_X;y=DOCK_Y;z=DOCK_Z;yaw=HOME
        bank=0f;forward=0f;spread=0f;flex=0f;tuck=0f
        chirp=0f;wink=0f;bow=0f;attention=0f
        handTurn=0f;tailwind=0f
        active=false;raised=false;state=0
        elapsed=0f;leap=0f;phase=0f
    }
    fun draw(hand:MiniTouch){
        val own=hand.zone.part==TouchPart.Puffin
        if(hand.release>2.6f){
            if(state!=0)restore()
            return
        }
        if(stroke!=hand.stroke){
            stroke=hand.stroke
            lastAge=0f
            if(own){
                snapshot()
                active=true
                raised=state!=0 && (y>DOCK_Y+.025f || abs(x-DOCK_X)>.02f)
                state=1
                leap=0f
            }
        }
        if(state==0)return
        val dt=(hand.age-lastAge).coerceIn(0f,.117f)
        lastAge=hand.age
        phase+=dt
        elapsed+=dt
        val held=own && hand.pressed
        val follow=1-exp(-30f*dt)
        if(held){
            val p=hand.point
            attention=smooth(elapsed/.17f)
            if(hand.moved || elapsed>.174f)raised=true
            if(raised)leap+=dt
            val u=(leap/.338f).coerceIn(0f,1f)
            val f=smooth(u)
            val ex=p.x.coerceIn(-1.909f,1.976f)
            val ey=(p.y+.027f).coerceIn(.428f,1.633f)
            // The waterfall protrudes over the rim below the bridge.
            // Keep the tail in front of the cliff while the hand passes.
            val front=1.367f+.166f*smooth((.819f-ex)/.34f)*(1-smooth((ey-.475f)/.329f))
            val ez=p.z.coerceIn(front,2.228f)
            x+=follow*(startX+(ex-startX)*f-x)
            y+=follow*(startY+(ey-startY)*f+.133f*arch(u)-y)
            z+=follow*(startZ+(ez-startZ)*f+.053f*arch(u)-z)
            state=if(u>=1f)2 else 1
            handTurn+=follow*(hand.sweep-handTurn)
            tailwind+=follow*(hand.push-tailwind)
            val settle=smooth((leap-.28f)/.27f)
            val balancing=hypot(handTurn,tailwind).coerceAtMost(1f)*.364f
            val flying=smooth(u/.41f)*(1-settle)
            spread=max(previousFlight*(1-f),max(flying,balancing*f))
            tuck=.847f*arch(u)
            yaw=startYaw+(-.282f*ex+.246f*handTurn-startYaw)*f
            bank=-.163f*handTurn*f
            forward=.185f*tailwind*f+.112f*arch(u)
            chirp=.81f*arch((elapsed-.074f)/.307f)+.57f*arch((elapsed-.665f)/.252f)
            wink=.88f*arch((elapsed-.255f)/.201f)
            bow=.132f*arch(elapsed/.244f)+.143f*arch((leap-.291f)/.22f)
        }else{
            if(active){
                active=false
                snapshot()
                val d=hypot(x-DOCK_X,z-DOCK_Z)
                duration=if(raised)(.491f+.217f*d+.084f*abs(y-DOCK_Y)).coerceIn(.483f,1.271f) else .512f
                heading=atan2(DOCK_X-x,DOCK_Z-z)
                travelWeight=if(raised)smooth((d-.166f)/.427f) else 0f
                state=if(raised)3 else 4
            }
            val u=(elapsed/duration).coerceIn(0f,1f)
            val f=smooth(u)
            val bell=arch(u)
            val settle=arch((elapsed-duration)/.243f)
            val takeoff=smooth(u/.201f)
            val land=smooth((u-.736f)/.264f)
            val travel=takeoff*(1-land)
            val direction=(DOCK_X-startX).coerceIn(-1f,1f)
            // The return path bows away from the shoreline. Bank into
            // the turn and open the feet before touching down.
            x=startX+(DOCK_X-startX)*f
            y=startY+(DOCK_Y-startY)*f+(if(raised).236f else .071f)*bell
            z=startZ+(DOCK_Z-startZ)*f+(if(raised).231f else .031f)*bell
            // Face the destination in midair, then brake and face out
            // again. Use shortest arcs even when returning from the front.
            val guide=turn(startYaw,heading,travelWeight)
            val outbound=turn(startYaw,guide,smooth(u/.384f))
            yaw=turn(outbound,HOME,smooth((u-.574f)/.426f))+
                (1-travelWeight)*(if(raised).35f*direction else .328f)*bell
            bank=bank*(1-follow)-follow*direction*.246f*bell
            forward=forward*(1-follow)+follow*(if(raised).361f else .076f)*bell
            spread=previousFlight*(1-takeoff)+travel*(if(raised)1f else .536f)
            tuck=if(raised)travel*.93f else 0f
            chirp=if(raised).67f*settle else .839f*arch(elapsed/.309f)+.589f*arch((elapsed-.36f)/.173f)
            wink=.87f*arch((elapsed-duration+.023f)/.164f)
            bow=.163f*settle-.062f*bell
            attention=1-smooth((elapsed-duration+.023f)/.28f)
            if(elapsed>duration+.329f){restore();return}
        }
        flex=sin(phase*21.725f+.814f)
    }
    private companion object {
        const val DOCK_X=.893f
        const val DOCK_Y=.355f
        const val DOCK_Z=1.357f
        const val HOME=-.563f
    }
}
