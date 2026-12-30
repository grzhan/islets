package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.*

class ReefSchoolTest {
    @Test fun edgeFeedingStartsOnTheRightPaneAndReachesFiveSeparateMouths(){
        val s=ReefSchool()
        s.advance(50f,50f,3.67f,false,99f,99f,0f,0f,0f)
        for(f in s.fish){
            assertEquals(1f,f.grainScale,1e-4f)
            assertEquals(3.67f,f.foodX,.115f)
            assertTrue(f.gape<.1f)
        }
        val seen=BooleanArray(5)
        for(j in 1..450){
            val t=j*.01f
            s.advance(50f+t,50f,3.67f,false,99f,99f,0f,0f,0f)
            for((i,f) in s.fish.withIndex())if(abs(f.biteAt-t)<.006f){
                assertTrue(f.inhale>.997f && f.gape>.29f && f.grainScale in .09f.. .48f)
                seen[i]=true
            }
        }
        assertTrue(seen.all{it})
        assertTrue(s.fish.all{it.grainScale==0f})
    }

    @Test fun brushFollowsTheFingerEvenWithTheTankClockStopped(){
        for(dir in listOf(-1,1)){
            val s=ReefSchool()
            for(j in 0..88)s.advance(27f,-60f,null,true,j*.04f,0f,dir*4.37f,.41f,2f)
            assertTrue(s.fish[0].x*dir>2.36f)
            assertTrue(s.fish[2].x*dir>2.2f)
            assertTrue(s.fish.all{it.x*dir>.75f})
            for(j in 1..115)s.advance(27f,-60f,null,false,3.52f+j*.04f,j*.04f,dir*4.37f,.41f,2f)
            for(f in s.fish)assertEquals(f.width*sin(27f*f.speed+f.start),f.x,.003f)
        }
    }

    @Test fun secondTapBetweenFramesRelocatesTheFood(){
        val s=ReefSchool()
        for(x in listOf(.68f,-3.672f,3.241f)){
            s.advance(31f,31f,x,false,.19f,0f,x,.48f,2f)
            for(f in s.fish)assertEquals(x,f.foodX,.115f)
        }
    }

    @Test fun rapidTapsDoNotSnapPositionOrReverseHeading(){
        val s=ReefSchool()
        val x=FloatArray(5)
        val yaw=FloatArray(5)
        var stamp=-60f
        for(j in 0..1650){
            val t=10f+j*.04f
            if(j%18==12 || j%36==0)stamp=t
            val p=3.731f*cos(.27f*j)
            s.advance(t,stamp,p,false,99f,99f,p,1f,2f)
            for((i,f) in s.fish.withIndex()){
                if(j!=0){
                    assertTrue(abs(f.x-x[i])<.16f)
                    assertTrue(abs(f.yaw-yaw[i])<.146f)
                }
                x[i]=f.x
                yaw[i]=f.yaw
            }
        }
    }
}
