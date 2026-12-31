package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test

class MiniTouchTest {
    private val earth=TouchZone(TouchPart.Earth)
    private val p=Tip(0f,0f,1.26f)
    private val input=MiniTouch(.1f)

    @Test fun deskContactsStopOnReleaseOrTrackingLoss() {
        for(part in listOf(TouchPart.Joint,TouchPart.Clockwork)){
            val zone=TouchZone(part)
            assertTrue(input.begin(7L,zone,p,10))
            assertTrue(input.running)
            assertTrue(input.move(7L,p.copy(x=.10f),60))
            assertFalse(input.end(7L,70))
            assertFalse(input.running)
            assertTrue(input.begin(7L,zone,p,90))
            input.step(.02f,1400)
            assertFalse(input.running)
        }
        assertTrue(input.begin(7L,TouchZone(TouchPart.Pond),p,1500))
        assertTrue(input.end(7L,1510))
        assertTrue(input.running)
    }

    @Test fun tapUsesPhysicalDistanceAndMonotonicDuration() {
        for(scale in listOf(.033f,.04f,.08f,.114f)){
            val h=MiniTouch(scale)
            assertTrue(h.begin(0L,earth,p,10))
            assertTrue(h.move(0L,p.copy(x=.002f/scale),24))
            assertEquals(0f,h.globe.angle,0f)
            assertTrue(h.end(0L,32))
            assertFalse(h.end(0L,32))
            assertTrue(h.begin(0L,earth,p,40))
            assertTrue(h.move(0L,p.copy(x=.005f/scale),56))
            assertFalse(h.end(0L,85))
            assertTrue(h.begin(0L,earth,p,110))
            assertFalse(h.end(0L,721))
        }
    }

    @Test fun pressingIntoGlassDoesNotCountAsASwipe(){
        val glass=TouchZone(TouchPart.Glass)
        val z=Tip(0f,0f,1f)
        input.begin(1L,glass,p,2,surface=z)
        input.move(1L,p.copy(x=.016f,z=p.z-.136f),29)
        assertTrue(input.end(1L,98))
        input.begin(1L,glass,p,116,surface=z)
        input.move(1L,p.copy(x=.092f,z=p.z-.136f),163)
        assertFalse(input.end(1L,198))
        assertFalse(input.begin(1L,glass,p.copy(x=6700f),253,surface=z))
    }

    @Test fun aSecondHandCannotStealTheTouch() {
        assertTrue(input.begin(7L,earth,p,90))
        assertFalse(input.begin(1L,TouchZone(TouchPart.Moon),p,94))
        assertFalse(input.move(1L,p.copy(x=.1f),120))
        assertFalse(input.end(1L,140))
        assertTrue(input.owns(7L))
        assertTrue(input.end(7L,142))
    }

    @Test fun trackingLossAndDisposalAreNotTaps(){
        assertFalse(input.begin(1L,earth,p.copy(z=Float.NaN),2))
        assertTrue(input.begin(1L,earth,p,10))
        assertFalse(input.move(1L,p.copy(x=.4f),8))
        assertFalse(input.move(1L,p.copy(x=3.2f),18))
        assertFalse(input.move(1L,p.copy(y=Float.NEGATIVE_INFINITY),19))
        assertTrue(input.move(1L,p.copy(x=.52f),52))
        input.step(.05f,1422)
        assertFalse(input.pressed)
        assertFalse(input.end(1L,1460))
        assertEquals(0f,input.globe.rate,0f)
        input.cancel()
        assertFalse(input.running)
        assertEquals(0f,input.amount,0f)
    }

    @Test fun coastIndependentOfFrameInterval(){
        fun decay(hz:Int):Float {
            val wheel=Flywheel(2.17f,379f)
            wheel.spin(290f)
            repeat(hz*2){wheel.run(1f/hz)}
            return wheel.angle
        }
        assertEquals(decay(90),decay(13),.001f)
        assertEquals(decay(90),decay(40),.001f)
    }

    @Test fun globeFollowsFingerAndCanBeBraked(){
        input.begin(1L,earth,p,0)
        assertTrue(input.move(1L,p.copy(x=.14f),40))
        assertTrue(input.globe.rate>0f)
        input.end(1L,41)
        val initial=input.globe.angle
        input.step(.08f,121)
        assertTrue(input.globe.angle>initial)
        input.begin(1L,earth,p,153)
        assertEquals(0f,input.globe.rate,0f)
        input.move(1L,p.copy(x=-.28f),205)
        assertTrue(input.globe.rate<0f)
        input.end(1L,401)
        assertEquals(0f,input.globe.rate,0f)
    }

    @Test fun orbitDragAndCloseupDoNotShareInertia(){
        val hit=TouchZone(TouchPart.Planet,4)
        input.begin(4L,hit,p,2)
        input.move(4L,p.copy(x=.45f),47)
        assertFalse(input.end(4L,51))
        assertTrue(input.dial.angle>0f && input.face.angle==0f)
        val after=input.dial.angle
        input.begin(4L,hit,p,83,true)
        input.move(4L,p.copy(x=-.45f),108)
        assertFalse(input.end(4L,120))
        assertTrue(input.dial.angle==after && input.face.angle<0f)
    }

    @Test fun wheelFollowsTheShortArcThroughTheBranchCut(){
        val hit=TouchZone(TouchPart.Sails)
        input.begin(3L,hit,Tip(-1.19f,1.418f,.204f),10)
        input.move(3L,Tip(-1.19f,1.342f,.204f),55)
        assertTrue(input.wheel.angle in 5f..10f)
        input.cancel()
        assertEquals(input.wheel.rate,0f,0f)
    }
}
