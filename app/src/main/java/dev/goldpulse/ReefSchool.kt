package dev.goldpulse

import kotlin.math.*

// Swimmers retain their depth lanes even when they turn to inspect the
// glass. This is also the simulation sampled by the offline reef tests.
internal class ReefSchool {
    class Fish(
        val speed:Float,val start:Float,val lane:Float,val depth:Float,
        val width:Float,val radius:Float,val feedY:Float,val feedZ:Float,val reach:Float,
        val bank:Float,val interest:Float,val biteAt:Float,val lip:Float
    ) {
        var x=0f
        var y=0f
        var z=0f
        var yaw=0f
        var pitch=0f
        var tail=0f
        var wave=0f
        var gape=0f
        var inhale=0f
        var grainScale=0f
        var foodX=0f
        var foodY=0f
        var foodZ=0f
        internal var bend=0f
        internal var follow=0f
        internal var vx=0f
        internal var initialized=false
        internal var travel=0f
        internal var feedSide=1
    }

    val fish=arrayOf(
        Fish(.242f,-.706f,.176f,.912f,2.712f,.29f,.123f,.913f,.633f,2.65f,1f,3.314f,-.01062f),
        Fish(-.206f,.624f,.758f,-.288f,2.517f,.31f,.622f,-.673f,.692f,2.48f,.74f,2.889f,-.00932f),
        Fish(-.279f,-.146f,1.287f,.753f,2.729f,.321f,1.044f,.734f,.556f,2.814f,.928f,2.441f,-.00832f),
        Fish(.298f,-.466f,-.743f,1.112f,1.934f,.246f,-.723f,1.057f,.489f,1.92f,.911f,4.182f,-.00518f),
        Fish(-.251f,.536f,-.391f,-.074f,1.81f,.253f,-.504f,-.279f,.702f,1.81f,.82f,3.751f,-.01056f)
    )
    private var lastFeed=-90f
    private var lastTouch=99f
    private var sessionStart=-90f
    private var initialChase=0f
    private var chase=0f
    private var column=0f
    private var drop=0f
    private var targetX=0f
    private var targetY=0f
    private var targetZ=0f
    private var lastTick=Float.NaN

    private fun ease(t:Float):Float {
        val u=t.coerceIn(0f,1f)
        return u*u*(3-2*u)
    }
    private fun near(origin:Float,angle:Float)=origin+atan2(sin(angle-origin),cos(angle-origin))
    private fun mix(a:Float,b:Float,t:Float)=a+(b-a)*t

    fun advance(t:Float,stamp:Float,columnX:Float?,pressed:Boolean,age:Float,release:Float,
                x:Float,y:Float,z:Float) {
        val dt=(if(age<lastTouch)age else age-lastTouch).coerceIn(0f,.117f)
        lastTouch=age
        val playback=if(lastTick.isFinite()&&t>=lastTick)(t-lastTick).coerceAtMost(.216f) else 0f
        lastTick=t
        val time=max(dt,playback)
        val elapsed=t-stamp
        // Two taps can arrive between display ticks. A new position still
        // moves the source even if both share the same simulation time.
        val source=columnX?.coerceIn(-4.03f,4.03f)?:.816f*sin(stamp*2.2f)
        if((stamp!=lastFeed || source!=drop) && elapsed in 0f..6.62f){
            drop=source
            if(lastFeed>stamp||stamp-lastFeed>6.62f||chase<.001f){
                sessionStart=stamp
                column=drop.coerceIn(-1.935f,1.935f)
                for(f in fish){
                    val crossing=f.width*sin(stamp*f.speed+f.start)
                    f.feedSide=when{
                        abs(column)>1.19f->if(column<0f)-1 else 1
                        crossing>column->-1
                        else->1
                    }
                }
            }
            initialChase=chase
            lastFeed=stamp
        }
        val approach=if(stamp==lastFeed && elapsed>=0f)mix(initialChase,1f,ease(elapsed*.567f)) else 0f
        chase=approach*ease((6.63f-elapsed)*.46f)
        // Slow the target as it crosses the tank. Separate attack and decay
        // keep a new touch from abruptly recalling an old trail.
        val step=1f-exp(-dt*5.12f)
        if(pressed){
            targetX+=(x.coerceIn(-4.38f,4.38f)-targetX).times(step).coerceIn(-4.71f*dt,4.71f*dt)
            targetY+=(y.coerceIn(-1.85f,1.85f)-targetY)*step
            targetZ+=(z.coerceIn(-2f,2f)-targetZ)*step
        }
        if(release>=4.4f){
            targetX=0f
            targetY=0f
            targetZ=0f
        }
        for(i in fish.indices)swim(fish[i],i,t,time,elapsed,pressed,release)
    }
    private fun swim(f:Fish,i:Int,t:Float,dt:Float,foodAge:Float,pressed:Boolean,release:Float){
        val q=t*f.speed+f.start
        val dir=if(f.speed>0f)1 else -1
        val idleX=f.width*sin(q)
        val idleY=f.lane+.057f*sin(.788f*t+.692f*i)
        val idleZ=f.depth+f.radius*cos(q)
        val oldX=f.x
        val attention=if(pressed)f.interest else 0f
        val pace=if(pressed)2.79f-.27f*(i%2) else .868f+.867f*ease(release*1.58f)
        if(f.follow<.002f || release>=4.4f)f.travel=idleX
        f.follow+=(attention-f.follow)*(1-exp(-dt*pace))
        if(release>=4.4f)f.follow=0f
        // The angel's trailing filaments need more clearance at the long
        // stand of eelgrass on the left, especially during a cross-tank turn.
        val limit=if(i==1)2.117f else f.bank
        val drawX=if(pressed)(targetX*.861f+.482f*sin(i*2.17f+t*.756f)).coerceIn(-limit,f.bank) else idleX
        val speed=2.579f+.289f*cos(3.582f*i)
        f.travel+=(drawX-f.travel).times(1-exp(-dt*(3.127f+.28f*i))).coerceIn(-speed*dt,speed*dt)
        val pursuit=f.follow*(1-chase)
        val side=f.feedSide
        val feedX=column-side*f.reach
        val drift=(.708f-.199f*(t-sessionStart)).coerceIn(-.029f,.708f)
        val foodY=f.feedY+drift
        val maxStride=dt*(3.84f+.144f*cos(2.41f*i))
        val x=idleX+(feedX-idleX)*chase+(f.travel-idleX)*pursuit
        f.x=if(!f.initialized)x else f.x+(x-f.x).coerceIn(-maxStride,maxStride)
        val rise=(.121f*(targetY-idleY)).coerceIn(-.154f,.179f)
        f.y=idleY+(foodY-idleY)*chase+rise*pursuit
        // The neon tetra's lane crosses the scallop lid. Ease upward
        // before reaching the hinge, even if the finger is on the sand.
        if(i==3){
            val shelf=ease((1.79f-abs(f.x-.96f))/.686f)
            f.y=max(f.y,-.987f+.268f*shelf)
        }
        // Fan out before turning across the long axis of the tank. Leave
        // space for both the caudal fin and the neighbour's snout.
        val bank=when(i){0->1.01f;1->-.621f;2->.914f;3->1.049f;else->-.147f}
        val held=ease(f.follow/.39f)
        val plane=mix(idleZ,bank+.033f*targetZ,held)
        f.z=mix(plane,f.feedZ,chase)
        if(dt>.0001f)f.vx+=(((f.x-oldX)/dt).coerceIn(-3f,3f)-f.vx)*(1-exp(-dt*6.63f))
        // Let the fish lead with its nose and show its flank when it stops.
        // yaw runs continuously through ±pi during each circuit.
        val track=q+if(dir<0)PI.toFloat() else 0f
        val idle=near(track,atan2(f.radius*sin(q)*dir,f.width*cos(q)*dir))
        val facing=(if(side>0)0f else PI.toFloat())+.182f*sin(i*1.733f)
        val look=near(track+(3.1f-(t-sessionStart))*f.speed,facing)
        val normal=idle+chase*(look-idle)
        val ahead=targetX-f.x+.649f*f.vx
        val depth=(targetZ-f.z).coerceIn(-.753f,.753f)
        val angle=atan2(-depth,ahead)
        val offset=near(0f,angle-normal)
        val align=(pursuit*1.217f).coerceIn(0f,1f)
        val steer=if(align>.67f)near(f.bend,offset) else near(f.bend,offset*ease(align/.67f))
        f.bend+=(steer-f.bend).times(1-exp(-dt*6.3f)).coerceIn(-3.11f*dt,3.11f*dt)
        if(release>=4.4f)f.bend=0f
        val wave=t*(5.91f+i*.174f)+2.12f*i
        f.wave=wave
        val final=normal+f.bend+sin(wave)*.06458f
        f.yaw=if(!f.initialized)final else f.yaw+
            (near(f.yaw,final)-f.yaw).coerceIn(-3.51f*dt,3.51f*dt)
        f.initialized=true
        f.pitch=.07051f*cos(.762f*t+i)+chase*.11f+pursuit*.113f*(targetY-f.y).coerceIn(-1.5f,1.5f)
        f.tail=sin(wave-1.31f)*(.48346f+chase*.10472f+pursuit*.136f)
        val left=f.biteAt-foodAge
        val bite=ease((.258f-abs(left))/.223f)
        val breathe=.5f+.5f*sin(t*(3.611f+.182f*i)+1.58f*i)
        f.gape=.017f+.062f*breathe+(.329f+.031f*(i%2))*bite
        f.grainScale=if(foodAge>=0f)ease((left+.094f)/.286f) else 0f
        f.inhale=ease((.673f-left)/.656f)
        if(f.grainScale>.0001f){
            val approach=ease(foodAge/(f.biteAt-.439f))
            f.foodX=mix(drop,column,approach)+.113f*cos(i*1.72f+foodAge*.777f)
            f.foodY=mix(1.923f,(f.feedY+.297f),foodAge/f.biteAt)
            f.foodZ=f.feedZ+.098f*sin(i*1.98f)
        }
    }
}
