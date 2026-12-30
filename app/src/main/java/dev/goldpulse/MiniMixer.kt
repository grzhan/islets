package dev.goldpulse

import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.*

// Small transient samples from Kenney's CC0 packs. Keep the order in
// sync with docs/miniature-audio.md and the count in mini_taps.pcm.
internal enum class SurfaceSound {
    Grass, Snow, Glass, Felt, Wood, Page, Swish, Cloth, Leather, Clasp, Ratchet, Bloop, Hinge
}

internal enum class ColorVoice { Pluck, Pearl, Round, Drop, Chirp, Hum, Chord }
internal data class Accent(
    val level:Float, val pan:Float, val waitMs:Int,
    val sound:SurfaceSound?=null, val pitch:Float=1f, val durationMs:Int=400,
    val voice:ColorVoice=ColorVoice.Pluck, val bend:Float=1f
)

internal const val TAP_HZ=24000
internal class TapBank(stream:InputStream) {
    val clips=DataInputStream(stream.buffered(32768)).use{source->
        check(source.readInt()==0x49534c45 && source.readInt()==TAP_HZ)
        check(source.readInt()==SurfaceSound.entries.size)
        Array(SurfaceSound.entries.size){
            val count=source.readInt()
            check(count in 24..TAP_HZ)
            FloatArray(count){source.readShort()/32768f}
        }.also{check(source.read()==-1)}
    }
}

// The mixer runs on one audio thread, with a sample-accurate onset
// and decay for each layer. No Android dependencies in the renderer.
internal class MiniMixer(private val bank:TapBank){
    companion object {
        const val MAX_VOICES=28
        private const val SIZE=4096
        private val wave=FloatArray(SIZE+1){sin(2.0*PI*it/SIZE).toFloat()}
        private fun sine(phase:Float):Float{
            val i=phase.toInt()
            val j=i and (SIZE-1)
            return wave[j]+(wave[j+1]-wave[j])*(phase-i)
        }
    }

    private class Voice(val cue:Accent, val data:FloatArray?){
        var pos=-(cue.waitMs.coerceIn(0,1200)*TAP_HZ/1000)
        private val speed=cue.pitch.coerceIn(.48f,2.1f)
        private val step=cue.pitch.coerceIn(43f,2770f)*SIZE/TAP_HZ
        val end=if(data==null)cue.durationMs.coerceIn(20,2600)*TAP_HZ/1000
            else floor((data.size-1)/speed).toInt()
        private val pan=.683f*cue.pan.coerceIn(-1f,1f)
        val l=cue.level*sqrt(1f-pan)
        val r=cue.level*sqrt(1f+pan)
        private var phase=0f
        private var overtone=0f
        private val attack=when(cue.voice){
            ColorVoice.Hum->.211f
            ColorVoice.Chord->.078f
            ColorVoice.Chirp->.135f
            else->.018f
        }
        private val attackSize=if(data==null)max(49f,attack*end) else 12f
        private val ratio=when(cue.voice){
            ColorVoice.Pearl->2.726f
            ColorVoice.Round->1.989f
            ColorVoice.Pluck->3.473f
            ColorVoice.Drop->1.65f
            ColorVoice.Chirp->2.014f
            ColorVoice.Hum->1.0123f
            ColorVoice.Chord->1.497f
        }
        fun sample():Float{
            val frame=pos++
            if(frame<0)return 0f
            if(data!=null){
                val at=frame*speed
                val i=at.toInt().coerceAtMost(data.size-2)
                return data[i]+(data[i+1]-data[i])*(at-i)
            }
            val u=frame.toFloat()/end
            val v=1f-u
            val k=min(1f,frame/attackSize)
            val env=k*k*(3-2*k)*v*v
            // Continuous phase through glissandi. Retain a little beating
            // between the two resonances in a sustained celestial cue.
            val t=when(cue.voice){
                ColorVoice.Drop->1f-v*v*v
                ColorVoice.Chirp->u*(1.81f-.81f*u)
                else->u
            }
            val delta=step*(1+(cue.bend-1)*t)
            phase+=delta
            overtone+=delta*ratio
            if(phase>=SIZE)phase-=SIZE
            if(overtone>=SIZE)overtone-=SIZE
            val a=sine(phase)
            val b=sine(overtone)
            return when(cue.voice){
                ColorVoice.Pearl->(.733f*a+.267f*b*v)*env
                ColorVoice.Pluck->(.751f*a+.249f*b*v*v)*env*v
                ColorVoice.Round->(.808f*a+.192f*b)*env
                ColorVoice.Drop->(.917f*a+.083f*b)*env*v
                ColorVoice.Chirp->(.831f*a+.169f*b)*env*(1f+u)
                ColorVoice.Hum->(.53f*a+.47f*b)*env*(1f+2*u)
                ColorVoice.Chord->(.722f*a+.278f*b)*env
            }
        }
    }
    private val active=ArrayList<Voice>(MAX_VOICES)
    val playing get()=active.isNotEmpty()
    val count get()=active.size
    fun clear(){active.clear()}

    fun submit(cue:Accent){
        if(!cue.level.isFinite()||!cue.pan.isFinite()||!cue.pitch.isFinite()||
            !cue.bend.isFinite()||cue.level<=0f||cue.pitch<=0f)return
        // Reclaim a fading voice before cutting off a new attack.
        if(active.size==MAX_VOICES){
            var quiet=Float.POSITIVE_INFINITY
            var old=0
            for(i in active.indices){
                val a=active[i]
                val weight=a.cue.level*(1f-a.pos.toFloat()/a.end)
                if(weight<quiet){quiet=weight;old=i}
            }
            active.removeAt(old)
        }
        active.add(Voice(cue,cue.sound?.let{bank.clips[it.ordinal]}))
    }

    fun render(stereo:ShortArray,volume:Float=1f){
        val gain=volume.coerceIn(0f,1f)
        var index=0
        while(index<stereo.size){
            var l=0f;var r=0f
            var j=active.lastIndex
            while(j>=0){
                val a=active[j]
                val s=a.sample()
                l+=a.l*s;r+=a.r*s
                if(a.pos>=a.end)active.removeAt(j)
                j--
            }
            // A smooth saturator only matters on dense overlapping notes.
            val m=max(abs(l),abs(r))
            val amp=32767f*gain/sqrt(1f+1.89f*m*m)
            stereo[index++]=(l*amp).toInt().toShort()
            stereo[index++]=(r*amp).toInt().toShort()
        }
    }
}
