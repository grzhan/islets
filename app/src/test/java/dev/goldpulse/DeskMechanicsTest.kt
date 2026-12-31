package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class DeskMechanicsTest {
    @Test fun dwellThenMeasureInThreeDimensions(){
        val m=TipMeasure()
        val a=Tip(.2f,1f,-.5f)
        val b=Tip(.5f,1.4f,-.5f)
        for(i in 0..12)m.sample(a,i*100L)
        assertNotNull(m.start)
        for(i in 13..28)m.sample(a.copy(x=.218f),i*100L)
        assertNull(m.result)
        for(i in 29..41)m.sample(b,i*100L)
        assertEquals(.5f,m.result!!,.0001f)
        m.sample(Tip(8f,0f,2f),5000L)
        assertEquals(.5f,m.result!!,.0001f)
    }
    @Test fun noMeasurementAcrossTrackingGapsOrMovingHand(){
        val m=TipMeasure()
        val point=Tip(1f,1f,-1f)
        for(i in 0..20)m.sample(point.copy(x=1+i*.003f),i*100L)
        assertNull(m.start)
        for(i in 21..28)m.sample(point,i*100L)
        m.sample(null,2900)
        m.sample(point.copy(x=Float.NaN),3000)
        m.sample(Tip(0f,0f,0f),3100)
        assertEquals(0f,m.progress,0f)
        for(i in 32..40)m.sample(point,i*100L)
        for(i in 46..51)m.sample(point,i*100L)
        assertNull(m.start)
    }
    @Test fun scoresArePlayableAndEditable(){
        assertTrue(Chime.tunes.all(Chime::valid))
        val score=Chime.change(Chime.tunes.first(),15,-1)
        assertTrue(Chime.valid(score))
        assertEquals('-',score[15])
        assertEquals('7',Chime.change(score,0,7)[0])
        assertFalse(Chime.valid("-".repeat(16)))
        assertFalse(Chime.valid("9".repeat(16)))
        val gen=Generator()
        val pcm=ShortArray(24000*2)
        gen.once(listOf(SoundCue(100,Note(880.0,1360,bell=true))))
        gen.produce(null,pcm)
        assertTrue(pcm.take(2400).all{it.toInt()==0})
        assertTrue(pcm.drop(2400).take(1000).any{abs(it.toInt())>500})
        assertFalse(gen.hasNotes)
    }
    @Test fun originalSketchPosesKeepTheirJointOrder(){
        val old=(listOf(-23f)+(0..10).map {it.toFloat()}+(0..10).map {-it.toFloat()}).joinToString(",")
        val rig=PoseRig().apply {select(8);restore(old)}
        assertEquals(-23f,rig.yaw)
        assertEquals(-10f,rig.z[PoseRig.joints.indexOf("RKnee")])
        assertEquals(6f,rig.x[PoseRig.joints.indexOf("RElbow")])
        assertTrue(rig.y.all {it==0f})
        for(i in 11..14)assertTrue(rig.x[i]==0f && rig.z[i]==0f)
    }
    @Test fun articulatedExtremitiesMoveAndSurviveReopen(){
        val rig=PoseRig().apply {select(8)}
        for(name in listOf("Head","LHand","RHand","LFoot","RFoot")){
            val i=PoseRig.joints.indexOf(name)
            val before=rig.encode()
            rig.begin(Tip(0f,0f,0f),i)
            rig.drag(Tip(.23f,.06f,.17f),i)
            assertNotEquals(before,rig.encode())
        }
        assertEquals(rig.encode(),PoseRig().apply {restore(rig.encode())}.encode())
    }
    @Test fun poseIsBoundedAndRestored(){
        val pose=PoseRig()
        val versions=PoseRig.names.indices.map {pose.select(it);pose.encode()}
        assertEquals(versions.size,versions.distinct().size)
        for(i in PoseRig.joints.indices){
            pose.begin(Tip(0f,0f,0f),i)
            pose.drag(Tip(.8f,.6f,-.1f),i)
        }
        assertTrue(pose.x[8] in 0f..135f)
        assertTrue(pose.x[4] in -140f..0f)
        assertTrue(pose.yaw!=0f)
        val other=PoseRig()
        other.restore(pose.encode())
        other.restore("NaN,0")
        assertEquals(pose.encode(),other.encode())
    }
}
