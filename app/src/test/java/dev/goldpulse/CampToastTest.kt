package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class CampToastTest {
    @Test fun eachSideIsIndependentAndLiftIsGentle(){
        for(heat in 0..2)for(fps in listOf(13,30,60,90)){
            val h=MiniTouch(.0914f)
            val s=CampToast()
            var tick=0
            fun frame(){
                tick++
                s.draw(1092f+tick.toFloat()/fps,h,heat)
            }
            frame()
            assertEquals(1,s.stage)
            val levels=mutableSetOf(0)
            while(s.stage!=3 && tick<fps*10){
                frame()
                levels.add(s.level[0])
                assertEquals(0,s.level[1])
            }
            assertEquals((0..7).toSet(),levels)
            val ideal=floatArrayOf(7.69f,4.61f,3.16f)[heat]
            assertEquals(ideal,tick.toFloat()/fps,.207f)
            repeat(4*fps){frame()}
            assertFalse(s.ready)
            s.flip()
            s.flip()
            repeat(fps){frame()}
            assertEquals(PI.toFloat(),s.roll,.0001f)
            assertTrue(s.level[1]>=0 && s.level[1]<3)
            assertEquals(7,s.level[0])
            repeat(9*fps){frame()}
            assertTrue(s.ready)
            assertEquals(4,s.stage)
            assertTrue(s.y>2.32f && s.z>1f)
            assertTrue(s.intensity<.02f)
            assertArrayEquals(intArrayOf(7,7),s.level)
        }
    }

    @Test fun pausedDragDoesNotTurnOrHeatAndOutOfReachStaysCold(){
        val h=MiniTouch(.0914f)
        val s=CampToast()
        var t=0f
        var now=1L
        fun frame(running:Boolean){
            if(running)t+=.033f
            now+=33L
            h.step(.033f,now)
            s.draw(t,h,1)
        }
        fun drag(x:Float,y:Float,z:Float,part:TouchPart){
            val p=Tip(s.x,s.y,s.z)
            assertTrue(h.begin(7,TouchZone(part),p,now))
            s.draw(t,h,1)
            for(i in 1..12){
                val f=i/12f
                assertTrue(h.move(7,Tip(p.x+x*f,p.y+y*f,p.z+z*f),now+25))
                frame(false)
            }
            assertFalse(h.end(7,now+8))
            repeat(10){frame(false)}
        }
        drag(1.5f,2f,1.9f,TouchPart.Skewer)
        assertEquals(.5f,s.x,.001f)
        assertEquals(2.521f,s.y,.001f)
        assertEquals(1.241f,s.z,.001f)
        repeat(300){frame(true)}
        assertEquals(0,s.stage)
        s.flip(true)
        assertEquals(PI.toFloat(),s.roll,.001f)
        drag(-1.5f,-.8f,-1.3f,TouchPart.Coals)
        assertEquals(.5f,s.x,.001f)
        drag(-.5f,-.8f,-1.3f,TouchPart.Skewer)
        assertEquals(.113f,s.z,.001f)
        assertEquals(1.756f,s.y,.001f)
        repeat(300){frame(false)}
        assertArrayEquals(intArrayOf(0,0),s.level)
        repeat(160){frame(true)}
        assertArrayEquals(intArrayOf(0,7),s.level)
        s.flip()
        repeat(19){frame(true)}
        assertEquals(0f,s.roll,.001f)
        assertEquals(1,s.stage)
    }
}
