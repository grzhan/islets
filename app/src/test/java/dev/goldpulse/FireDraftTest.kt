package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class FireDraftTest {
    @Test fun wakeTravelsDownwindAndDissipates(){
        for(fps in intArrayOf(13,25,30,50,90)){
            val h=MiniTouch(.091f)
            val d=FireDraft()
            val p=Tip(-.414f,1.32f,.328f)
            assertTrue(h.begin(1,TouchZone(TouchPart.Coals),p,0L))
            d.step(h)
            val n=(fps*.321f).roundToInt()
            for(i in 1..n){
                val t=1000L*i/fps
                assertTrue(h.move(1,Tip(p.x+.93f*i/n,p.y,p.z),t))
                h.step(1f/fps,t)
                d.step(h)
            }
            assertTrue(d.wind>.59f)
            assertTrue(d.x[0]>.32f && d.x[0]<=1f)
            assertTrue(d.x.max()-d.x.min()>.12f)
            assertFalse(h.end(1,1000L*n/fps))
            for(i in 1..(3*fps)){
                h.step(1f/fps,(n+i)*1000L/fps)
                d.step(h)
                if(i==1)assertTrue(d.wind>.47f)
                assertTrue(d.x.all{abs(it)<=1f} && d.z.all{abs(it)<=1f})
            }
            assertEquals(0f,d.fan,0f)
            assertTrue(d.x.all{it==0f} && d.z.all{it==0f})
        }
    }

    @Test fun touchingSpitDoesNotAlsoFanFire(){
        val h=MiniTouch(.091f)
        val d=FireDraft()
        val p=Tip(.308f,1.07f,.614f)
        for(part in listOf(TouchPart.Coals,TouchPart.Skewer)){
            h.begin(1,TouchZone(part),p,0L)
            for(i in 1..20){
                h.move(1,p.copy(z=p.z-.065f*i),i*20L)
                h.step(.02f,i*20L)
                d.step(h)
            }
            if(part==TouchPart.Coals)assertTrue(d.gust<-.67f)
            else assertTrue(d.gust==0f && d.heat.all{it==0f})
            h.end(1,410L)
        }
    }
}
