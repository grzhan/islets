package dev.goldpulse

import java.io.File
import kotlin.math.*
import org.junit.Test
import org.junit.Assert.*

class MiniMixerTest {
    private fun samples():TapBank {
        val name="src/main/res/raw/mini_taps.pcm"
        return TapBank(listOf(File(name),File("app",name)).first{it.isFile}.inputStream())
    }

    @Test fun delayedAttackAndStereoPlacementRemainIndependentOfBufferSize(){
        val bank=samples()
        fun play(pan:Float,block:Int):ShortArray {
            val mixer=MiniMixer(bank)
            mixer.submit(Accent(.205f,pan,50,pitch=441f,durationMs=200,voice=ColorVoice.Pearl))
            val result=ShortArray(14400)
            for(i in result.indices step block){
                val part=ShortArray(min(block,result.size-i))
                mixer.render(part)
                part.copyInto(result,i)
            }
            assertFalse(mixer.playing)
            return result
        }
        val a=play(-.89f,480)
        val b=play(.89f,1600)
        assertArrayEquals(a,play(-.89f,826))
        assertTrue(a.take(2400).all{it==0.toShort()})
        assertTrue(a.takeLast(2400).all{it==0.toShort()})
        assertTrue(a[2402]>0)
        var l=0.0;var r=0.0
        for(i in a.indices step 2){
            assertEquals(a[i],b[i+1]);assertEquals(a[i+1],b[i])
            l+=a[i].toDouble().pow(2)
            r+=a[i+1].toDouble().pow(2)
        }
        assertTrue(l>3*r && r>10000.0)
    }

    @Test fun simultaneousInteractionsAndMuteAlwaysBounded(){
        val mixer=MiniMixer(samples())
        mixer.submit(Accent(Float.NaN,0f,0,pitch=441f))
        mixer.submit(Accent(1f,0f,0,pitch=Float.POSITIVE_INFINITY))
        assertFalse(mixer.playing)
        repeat(160){
            mixer.submit(Accent(.75f,0f,it%7,pitch=261f,voice=ColorVoice.Chord))
        }
        assertEquals(MiniMixer.MAX_VOICES,mixer.count)
        val a=ShortArray(4800)
        mixer.render(a)
        assertTrue(a.maxOf{abs(it.toInt())} in 22000..23900)
        mixer.render(a,0f)
        assertTrue(a.all{it==0.toShort()})
        mixer.clear()
        assertFalse(mixer.playing)
        mixer.render(a)
        assertTrue(a.all{it==0.toShort()})
    }

    @Test fun everyMiniatureAndSurfaceRespondsThenFallsSilent(){
        val bank=samples()
        val mixer=MiniMixer(bank)
        val block=ShortArray(4800)
        fun checkSound(label:String){
            mixer.render(block,.67f)
            assertTrue(label,block.maxOf{abs(it.toInt())} in 90..19500)
            repeat(36){mixer.render(block)}
            assertFalse(label,mixer.playing)
            assertTrue(label,block.all{it==0.toShort()})
        }
        for(id in (111..118)+listOf(124,125)){
            MiniFoley(id,mixer::submit).action()
            checkSound("action $id")
        }
        for(clip in SurfaceSound.entries){
            mixer.submit(Accent(.7f,.1f,0,clip))
            checkSound(clip.name)
        }
        for(zone in TouchPart.entries){
            val hand=MiniTouch(.1f)
            assertTrue(hand.begin(5,TouchZone(zone),Tip(.1f,.31f,.74f),500))
            MiniFoley(117,mixer::submit).down(hand,0)
            checkSound(zone.name)
        }
    }
}
