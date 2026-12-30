package dev.goldpulse

import kotlin.math.*

// One hinged spit. Moving it is independent of fanning the coals. The
// material on each half advances only when that side faces the updraft.
internal class CampToast {
    var x=.154f; private set
    var y=1.794f; private set
    var z=.704f; private set
    var yaw=-.499f; private set
    var pitch=.156f; private set
    var roll=0f; private set
    var finish=-1f; private set
    val level=IntArray(2)
    private val dose=FloatArray(2)
    private var startX=x
    private var startY=y
    private var startZ=z
    private var goalX=x
    private var goalY=y
    private var goalZ=z
    private var from=0f
    private var turning=0f
    private var savedStroke=-1
    private var lastTouchAge=99f
    private var lastTick=Float.NaN
    private var side=0
    private var lifting=0f
    private var lifted=false
    var intensity=0f
        private set
    val ready get()=finish>=0f
    val stage get()=when{
        ready->4
        intensity<.019f->0
        level[side]==7->3
        level[side]>=3->2
        else->1
    }

    fun flip(instant:Boolean=false){
        if(ready)return
        if(turning>0f){
            if(instant){
                turning=0f
                roll=side*PI.toFloat()
            }
            return
        }
        from=side*PI.toFloat()
        side=1-side
        turning=if(instant)0f else .427f
        roll=if(instant)side*PI.toFloat() else from
    }

    private fun ramp(v:Float):Float {
        val a=v.coerceIn(0f,1f)
        return a*a*(3-2*a)
    }

    fun draw(t:Float,hand:MiniTouch,heat:Int){
        // The model clock freezes on pause. A hand can still move the spit.
        val dt=if(lastTick.isFinite())(t-lastTick).coerceIn(0f,.117f) else 0f
        lastTick=t
        var motion=dt
        if(hand.zone.part==TouchPart.Skewer && hand.release<.61f){
            if(hand.stroke!=savedStroke){
                savedStroke=hand.stroke
                startX=x;startY=y;startZ=z
                lastTouchAge=0f
            }
            motion=max(dt,(hand.age-lastTouchAge).coerceIn(0f,.117f))
            lastTouchAge=hand.age
            if(hand.moved && (hand.pressed || hand.release<.094f)){
                goalX=(startX+hand.dx).coerceIn(-.904f,.50f)
                goalY=(startY+hand.dy).coerceIn(1.756f,2.521f)
                goalZ=(startZ+hand.dz).coerceIn(.113f,1.241f)
                if(ready)lifted=true
            }
        }
        if(turning>0f){
            turning=max(0f,turning-motion)
            roll=from+PI.toFloat()*ramp(1f-turning/.427f)
            if(turning==0f)roll=side*PI.toFloat()
        }
        if(ready && !lifted && !hand.pressed){
            lifting=min(1f,lifting+dt*1.66f)
            val f=ramp(lifting)
            goalY=max(goalY,1.756f+.586f*f)
            goalZ=max(goalZ,.653f+.392f*f)
            lifted=lifting>=1f
        }
        val follow=1f-exp(-32f*motion)
        x+=(goalX-x)*follow
        y+=(goalY-y)*follow
        z+=(goalZ-z)*follow
        pitch=.156f-.078f*(y-1.794f)
        yaw=-.499f-.168f*(z-.704f)
        val radius=hypot(x,z)
        val updraft=1f-ramp((y-1.802f)/.562f)
        val reach=1f-ramp((radius-.65f)/.554f)
        intensity=updraft*reach*when(heat){0->.599f;2->1.461f;else->1f}
        if(ready || dt<=0f || intensity<.019f)return
        val c=cos(roll)
        val face=if(c>=0f)0 else 1
        dose[face]=min(1f,dose[face]+dt*intensity*abs(c)/4.384f)
        level[face]=min(7,(dose[face]*7f+.0001f).toInt())
        if(level[0]==7 && level[1]==7)finish=t
    }
}
