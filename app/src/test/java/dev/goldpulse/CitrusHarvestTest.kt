package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class CitrusHarvestTest {
    private val point=Tip(-.471f,1.981f,1.384f)
    private val zone=TouchZone(TouchPart.Citrus,18)
    private val hand=MiniTouch(.08566f)

    @Test fun trackingLossAndCancelPutTheSameFruitBack(){
        val c=CitrusHarvest()
        assertFalse(c.take(-1,point))
        assertFalse(c.take(0,Tip(Float.NaN,0f,0f)))
        for(i in 0..1){
            assertTrue(hand.begin(1,zone,point,i*5000L))
            assertTrue(c.take(18,point))
            assertFalse(c.take(19,point))
            assertNotNull(c.occupant(18))
            if(i==0)hand.cancel() else hand.step(.11f,i*5000L+1251L)
            c.step(hand,.11f)
            assertNull(c.held)
            assertNull(c.occupant(18))
            assertTrue(c.fruit.all{it.source<0})
            assertEquals(0,c.count)
        }
    }

    @Test fun sixRapidPicksChaseSeparateLandingSpots(){
        val c=CitrusHarvest()
        for(i in 0..5){
            val p=point.copy(x=i*.39f-.86f)
            hand.begin(1,TouchZone(TouchPart.Citrus,i),p,90L*i)
            assertTrue(c.take(i,p))
            assertTrue(hand.end(1,90L*i+43L))
            c.drop(hand)
            c.step(hand,.072f)
            assertFalse(c.take(i,p))
        }
        assertFalse(c.take(6,point))
        assertTrue(c.count<6)
        repeat(95){c.step(hand,.027f)}
        assertEquals(6,c.count)
        assertEquals(1f,c.visit,0f)
        assertFalse(c.running)
        for(a in c.fruit){
            assertEquals(0f,a.target.distance(Tip(a.x,a.y,a.z)),.0001f)
            for(b in c.fruit)if(b!==a)assertTrue(a.target.distance(b.target)>.156f)
        }
        c.restore()
        assertTrue(c.returning)
        assertFalse(c.take(31,point))
        repeat(96){c.step(hand,.022f)}
        assertFalse(c.returning)
        assertTrue(c.take(0,point))
        assertEquals(0,c.count)
        assertEquals(0f,c.visit,0f)
    }

    @Test fun regrowthQueuesBehindAnyArcStillInTheAir(){
        val c=CitrusHarvest()
        hand.begin(1,zone,point,0)
        assertTrue(c.take(18,point))
        assertTrue(hand.end(1,31L))
        c.drop(hand)
        c.restore()
        c.step(hand,.08f)
        assertTrue(c.returning)
        assertEquals(0f,c.occupant(18)?.growth?:-1f,0f)
        var growing=false
        var arrived=false
        repeat(118){
            c.step(hand,.016f)
            if(c.count==1)arrived=true
            if((c.occupant(18)?.growth?:0f)>0f){
                assertTrue(arrived)
                growing=true
            }
        }
        assertTrue(growing)
        assertNull(c.occupant(18))
        assertFalse(c.running)
    }

    @Test fun liftedFruitStaysInWindowAtAllSpeeds(){
        for(fps in intArrayOf(12,30,72,90,120)){
            val dt=1f/fps
            for(x in listOf(-2.12f,-.18f,.13f,2.12f))for(y in listOf(.654f,1.238f,3.214f))
                for(z in listOf(-2.163f,-.611f,.674f,2.118f)){
                    val c=CitrusHarvest()
                    val p=Tip(x,y,z)
                    assertTrue(hand.begin(7,zone,p,0))
                    assertTrue(c.take(18,p))
                    hand.step(.114f,114L)
                    c.step(hand,dt)
                    hand.end(7,138L)
                    c.drop(hand)
                    val a=c.fruit[0]
                    repeat(fps*2){
                        c.step(hand,dt)
                        val extent=.131f*a.scale
                        assertTrue(abs(a.x)+extent<2.55f)
                        assertTrue(abs(a.z)+extent<2.55f)
                        assertTrue(a.y+extent<3.86f && a.y-extent>-.074f)
                    }
                    assertEquals(1,c.count)
                    assertFalse(c.running)
                }
        }
    }
}
