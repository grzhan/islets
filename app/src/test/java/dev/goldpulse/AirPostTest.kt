package dev.goldpulse

import kotlin.math.*
import org.junit.Test
import org.junit.Assert.*

class AirPostTest {
    private val c=cos(.4091f)
    private val s=sin(.4091f)
    private fun world(p:Tip,spin:Float=0f):Tip {
        val a=spin*(PI.toFloat()/180f)
        val x=p.x*cos(a)+p.z*sin(a)
        val z=p.z*cos(a)-p.x*sin(a)
        return Tip(c*x+s*p.y,c*p.y-s*x,z)
    }
    private fun globe(lon:Float,lat:Float=0f):Tip {
        val d=PI.toFloat()/180f
        return Tip(cos(lon*d)*cos(lat*d),sin(lat*d),-sin(lon*d)*cos(lat*d))
    }
    private fun drawn(q:FloatArray,p:Tip):Tip{
        val (x,y,z,w)=q
        val a=2*(y*p.z-z*p.y)
        val b=2*(z*p.x-x*p.z)
        val c=2*(x*p.y-y*p.x)
        return Tip(p.x+w*a+y*c-z*b,p.y+w*b+z*a-x*c,p.z+w*c+x*b-y*a)
    }
    @Test fun shortestArcAcrossDateLineAndPolarAntipodes(){
        val arc=AirPost()
        arc.pin(world(globe(171f)))
        arc.pin(world(globe(-174f)))
        assertEquals(1668f,arc.kilometers.toFloat(),3f)
        assertTrue(arc.point(.6f).distance(globe(180f))<.0001f)
        arc.pin(world(Tip(0f,1f,0f)))
        arc.pin(world(Tip(0f,-1f,0f)))
        assertTrue(arc.kilometers in 20013..20017)
        assertTrue(arc.point(.5f).finite)
        assertTrue(abs(arc.point(.5f).y)<.0001f)
    }
    @Test fun rotateBetweenPinsFrameRemainsOrthonormal(){
        for(i in 0 until 1600){
            val f=AirPost()
            val a=globe(i*1.1341f,89f*sin(i*.637f))
            val b=globe(i*8.737f+167f,89.96f*cos(i*.736f))
            f.angle=i*.133f
            f.pin(world(a,f.angle))
            f.angle=i*.532f
            f.pin(world(b,f.angle))
            if(f.stage==2)continue
            val q=f.frame()
            assertEquals(1f,q.map{it*it}.sum(),.00001f)
            assertTrue(a.distance(drawn(q,Tip(0f,1f,0f)))<.0001f)
            assertTrue(b.distance(drawn(q,Tip(sin(f.span),cos(f.span),0f)))<.0001f)
            for(j in 0..20)assertEquals(1f,f.point(j*.05f).distance(Tip(0f,0f,0f)),.0001f)
        }
    }
    @Test fun draggingThenReturningNeverMovesThePins(){
        val h=MiniTouch(.1f)
        val f=AirPost()
        f.switch()
        assertEquals(1,f.stage)
        f.pin(Tip(0f,0f,1.263f))
        f.pin(Tip(.03f,0f,1.26f))
        assertEquals(2,f.stage)
        f.pin(Tip(1.263f,0f,0f))
        assertEquals(3,f.stage)
        f.step(0f,h)
        val n=f.kilometers
        h.begin(7,TouchZone(TouchPart.Aircraft),Tip(0f,0f,1.35f),10)
        f.step(.01f,h)
        h.move(7,Tip(.79f,0f,.87f),40)
        f.step(.04f,h)
        assertTrue(f.progress in .4f.. .55f)
        h.end(7,45)
        repeat(800){f.step(.05f+.02f*it,h)}
        assertEquals(4,f.stage)
        assertEquals(1f,f.progress,0f)
        f.reverse()
        repeat(800){f.step(16.05f+.02f*it,h)}
        assertEquals(4,f.stage)
        assertEquals(0f,f.progress,0f)
        assertEquals(180f,f.yaw,0f)
        assertEquals(n,f.kilometers)
    }
}
