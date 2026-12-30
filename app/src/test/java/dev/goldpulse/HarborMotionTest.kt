package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class HarborMotionTest {
    private val tau=2f*PI.toFloat()
    private fun gap(a:Float,b:Float)=abs(atan2(sin(a-b),cos(a-b)))

    @Test fun aStillFingertipCanArrestTheLampAtAnyClockSpeed(){
        for(scale in floatArrayOf(0f,.44f,1f,2.43f))for(n in 0..36){
            val h=MiniTouch(.08049f)
            val b=HarborMotion()
            val a=tau*n/36
            val p=Tip(1.214f*sin(a),1.759f,1.214f*cos(a))
            val start=73.1f+n*3f
            b.draw(start,h,0f)
            h.begin(7,TouchZone(TouchPart.Beacon),p,0L)
            for(j in 0..36){
                h.move(7,p,j*40L)
                h.step(.04f,j*40L)
                b.draw(start+scale*j*.04f,h,0f)
            }
            assertEquals(p.x,b.spotX,.003f)
            assertEquals(p.y,b.spotY,.003f)
            assertEquals(p.z,b.spotZ,.003f)
            assertTrue(b.light>.99f)
            h.end(7,1440L)
            for(j in 37..148){
                h.step(.04f,j*40L)
                b.draw(start+scale*j*.04f,h,0f)
            }
            assertEquals(0f,b.light,0f)
            assertTrue(gap(b.beam,(start+scale*148*.04f)*1.18f)<.002f)
        }
    }

    @Test fun aDragRoundTheBackDoesNotReverseAtTheSeam(){
        val h=MiniTouch(.08049f)
        val b=HarborMotion()
        var last=0f
        for(j in 0..480){
            val angle=j*tau/209
            val p=Tip(1.214f*sin(angle),1.75f,1.214f*cos(angle))
            if(j==0)h.begin(3,TouchZone(TouchPart.Beacon),p,0L) else assertTrue(h.move(3,p,25L*j))
            h.step(.025f,25L*j)
            b.draw(13.2f+j*.025f,h,0f)
            if(j>0)assertTrue(gap(b.beam,last)<.33f)
            if(j>24)assertTrue(gap(angle,b.azimuth)<.162f)
            assertEquals(1.214f,hypot(b.spotX,b.spotZ),.001f)
            last=b.beam
        }
    }

    @Test fun aPausedShowerDoesNotPlayBackwardsAsItClears(){
        val b=HarborMotion()
        val h=MiniTouch(.08049f)
        val p=Tip(.32f,2.195f,.82f)
        h.begin(7L,TouchZone(TouchPart.Bottle),p,0L)
        var prev=85f
        for(j in 0..320){
            val now=j*34L
            if(j<123)h.move(7L,p,now)
            if(j==123)h.end(7L,now)
            h.step(.034f,now)
            b.draw(85f,h,0f,true)
            val diff=b.precipitation-prev
            assertTrue(diff in 0f.. .0341f)
            if(j in 1..120)assertTrue(diff>.029f)
            if(j>225)assertEquals(0f,diff,1e-5f)
            prev=b.precipitation
        }
        b.draw(85.04f,h,0f)
        assertEquals(prev+.04f,b.precipitation,.0001f)
    }

    @Test fun rudderAndWeatherVaneSettleWhenReleased(){
        for(hz in intArrayOf(18,24,48,72)){
            val h=MiniTouch(.08049f)
            val b=HarborMotion()
            val dt=1f/hz
            var now=0L
            fun advance(n:Int) {
                repeat(n){
                    now+=1000L/hz
                    h.step(dt,now)
                    b.draw(11f,h,-2.2f)
                }
            }
            val start=Tip(-.14f,.817f,.966f)
            val end=Tip(.822f,.78f,.947f)
            h.begin(8,TouchZone(TouchPart.Water),start,now)
            h.move(8,end,now+1L)
            advance(hz/2)
            assertTrue(b.x>.579f)
            h.end(8,now)
            advance(5*hz)
            assertEquals(.472f,b.x,.001f)
            assertEquals(.51f,b.z,.001f)
            assertEquals(0f,b.swell,.001f)
            h.begin(8,TouchZone(TouchPart.Vane),start,now)
            h.move(8,end,now+1L)
            advance(hz/3)
            assertTrue(abs(b.wind+2.2f)>1f)
            h.end(8,now)
            advance(5*hz)
            assertEquals(-2.2f,b.wind,.001f)
        }
    }
}
