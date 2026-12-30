package dev.goldpulse

import java.io.DataOutputStream
import java.io.File
import kotlin.math.*

// Records only generated motion, in local model units, at several frame
// rates. check-bottle.cjs uses the poses on the same hull as the renderer.
fun main(args:Array<String>) {
    var frames=0
    var maxTurn=0f
    var maxSpeed=0f
    DataOutputStream(File(args[0]).outputStream().buffered()).use { out ->
        for(i in 0 until (args.getOrNull(1)?.toInt()?:32)){
            val hand=MiniTouch(.08049f)
            val toy=HarborMotion()
            val hz=intArrayOf(18,25,48,72)[i%4]
            val dt=1f/hz
            val dtMs=1000L/hz
            val paused=i%6==2
            val phase=i*7.419f
            val rate=when{
                paused->0f
                i%4==0->.44f
                i%4==3->2.43f
                else->1f
            }
            val side=if(i%3==1)1 else -1
            val turn=if(i%2==1)2.17f else -4.32f
            val skip=max(1,hz/22)
            var px=0f
            var yaw=0f
            var now=10000L
            for(j in 0..hz*10){
                val sec=j*dt
                val t=phase+sec*rate
                val angle=sec*turn+.233f*i
                val x=when(i/3%6){
                    0->.963f
                    1->-.976f
                    2->cos(2.12f*sec)
                    3->.708f*sin(6.43f*sec)
                    4->.944f*sin(21.32f*sec)
                    else->sin(angle)
                }
                val p=Tip(x,.629f+.084f*sin(3f*sec),side*sqrt(1.51f-x*x))
                now+=dtMs
                val drag=sec in .126f..5.383f && (i%3!=2 || sec%.754f<.511f)
                if(drag){
                    if(!hand.pressed)check(hand.begin(13L,TouchZone(TouchPart.Water),p,now))
                    else hand.move(13L,p,now)
                }else if(hand.pressed)hand.end(13L,now)
                hand.step(dt,now)
                toy.draw(t,hand,0f)
                if(j>0){
                    maxSpeed=max(maxSpeed,abs(toy.x-px)*hz)
                    maxTurn=max(maxTurn,abs(toy.yaw-yaw)*hz)
                }
                px=toy.x
                yaw=toy.yaw
                if(j%skip!=0)continue
                for(v in floatArrayOf(t,toy.x,toy.y,toy.z,toy.pitch,toy.yaw,toy.bank,
                        toy.rudder,toy.sail,toy.jib,toy.flag,toy.swell)){
                    check(v.isFinite())
                    out.writeFloat(v)
                }
                frames++
            }
            check(abs(toy.x-.472f)<1e-4f)
            check(abs(toy.yaw-(-1.148f+.188f*sin((phase+10f*rate)*.91f)))<.002f)
        }
    }
    check(maxSpeed<.89f && maxTurn<2.26f){"Discontinuity in hull path"}
    println("Harbor $frames poses, peak horizontal speed $maxSpeed, peak heading change $maxTurn rad/s")
}
