package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class PuffinMotionTest {
    private val p=Tip(.817f,.593f,1.501f)
    private val tip=TouchZone(TouchPart.Puffin)
    private fun home(b:PuffinMotion){
        assertEquals(0,b.state)
        assertEquals(.893f,b.x,0f)
        assertEquals(.355f,b.y,0f)
        assertEquals(1.357f,b.z,0f)
        assertEquals(0f,b.spread,0f)
        assertEquals(0f,b.lift,0f)
    }

    @Test fun aTapMakesItGreetWithoutLeavingTheDeck(){
        val hand=MiniTouch(.07917f)
        val b=PuffinMotion()
        hand.begin(7,tip,p,1)
        b.draw(hand)
        assertTrue(hand.end(7,58))
        b.draw(hand)
        var height=0f
        var opened=0f
        repeat(52){
            hand.step(.024f,82L+it*24L)
            b.draw(hand)
            assertTrue(b.state==4 || b.state==0)
            height=max(height,b.y)
            opened=max(opened,b.chirp)
        }
        assertTrue(height in .423f.. .427f && opened>.8f)
        home(b)
    }

    @Test fun reachesMovingHandAndReturnsFromAllCorners(){
        for(fps in listOf(11,18,30,60,90))for(x in listOf(-2.3f,-.1f,.8f,2.3f))
            for(y in listOf(.22f,.68f,1.76f))for(z in listOf(.44f,1.626f,2.4f)){
            val h=MiniTouch(.07917f)
            val b=PuffinMotion()
            val t=Tip(x,y,z)
            assertTrue(h.begin(1,tip,p,0L))
            b.draw(h)
            val dt=1f/fps
            val last=2*fps
            for(i in 1..last){
                val a=min(1f,i*dt)
                val q=Tip(p.x+(x-p.x)*a,p.y+(y-p.y)*a,p.z+(z-p.z)*a)
                assertTrue(h.move(1,q,i*1000L/fps))
                h.step(dt,i*1000L/fps)
                b.draw(h)
                assertTrue(b.z>=1.35f && b.x in -1.92f..1.98f)
                assertTrue(b.lift+.936f>b.y)
            }
            assertEquals(2,b.state)
            // Separate sub-millimetre input rejection from follow lag.
            val sample=h.point
            assertTrue(t.distance(sample)*h.metersPerUnit<.00037f)
            assertEquals(sample.x.coerceIn(-1.909f,1.976f),b.x,.0002f)
            assertEquals((sample.y+.027f).coerceIn(.428f,1.633f),b.y,.0002f)
            if(z in 1.56f..2.22f)assertEquals(sample.z,b.z,.0002f)
            val dx=.893f-b.x
            val dz=1.357f-b.z
            val range=hypot(dx,dz)
            assertFalse(h.end(1,2001))
            b.draw(h)
            var faced=false
            for(i in 1..3*fps){
                h.step(dt,(i+last)*1000L/fps)
                b.draw(h)
                assertTrue(b.z in 1.35f..2.48f && b.y in .353f..1.739f)
                assertTrue(b.spread in 0f..1.001f)
                if(b.spread>.9f && dx*sin(b.yaw)+dz*cos(b.yaw)>.994f*range)faced=true
                assertTrue(b.lift+.936f>b.y)
            }
            if(range>.626f)assertTrue("missed heading at $x $y $z $fps",faced)
            home(b)
        }
    }

    @Test fun trackingLossInterruptAndRetouchDoNotStrandIt(){
        val h=MiniTouch(.07917f)
        val b=PuffinMotion()
        h.begin(4,tip,p,1)
        b.draw(h)
        repeat(43){h.step(.02f,21L+20L*it);b.draw(h)}
        assertEquals(2,b.state)
        assertEquals(p.x,b.x,.001f)
        repeat(28){h.step(.02f,881L+20L*it);b.draw(h)}
        assertEquals(3,b.state)
        assertFalse(h.pressed)
        val here=Tip(b.x,b.y,b.z)
        h.begin(5,tip,here,1441L)
        b.draw(h)
        assertEquals(here.x,b.x,0f)
        assertEquals(here.y,b.y,0f)
        repeat(28){h.step(.02f,1461L+it*20L);b.draw(h)}
        assertEquals(2,b.state)
        h.end(5,2021L)
        assertTrue(h.begin(6,TouchZone(TouchPart.Sails),Tip(-.66f,1.29f,.33f),2024L))
        repeat(102){h.step(.02f,2044L+it*20L);b.draw(h)}
        home(b)
        h.cancel()
        h.begin(7,tip,p,4900L)
        repeat(32){h.step(.02f,4920L+it*20L);b.draw(h)}
        assertEquals(2,b.state)
        h.cancel()
        b.draw(h)
        home(b)
    }
}
