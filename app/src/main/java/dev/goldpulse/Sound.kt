package dev.goldpulse

import android.media.*
import android.net.Uri
import android.os.SystemClock
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.random.Random

private const val HZ=24000
internal data class Note(val hz:Double,val ms:Int,val wood:Boolean=false,val bell:Boolean=false)
internal data class SoundCue(val atMs:Int,val note:Note)
internal data class SoundPlan(
    val ocean:Int=0,val rain:Int=0,val wind:Int=0,val crackle:Int=0,
    val bpm:Int=0,val beats:Int=4,val accent:Boolean=true,
    val notes:List<Pair<Int,Int>> = emptyList(),val length:Int=0,val start:Long=0
)
private val pitches=listOf(261.63,293.66,329.63,349.23,392.0,440.0,493.88,523.25,277.18,311.13,369.99,415.30,466.16)
internal fun pitch(note:Int)=pitches[note.coerceIn(pitches.indices)]
private val playback by lazy {
    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
}
private data class SynthVoice(val tone:Note,var n:Int=0) {
    val frames=tone.ms*HZ/1000
    val step=2*PI*tone.hz/HZ
    fun value():Double {
        val phase=n*step
        val p=n.toDouble()/frames
        val envelope=min(1.0,n++/65.0)*(1-p)*(1-p)
        if(tone.bell){
            val metal=sin(phase)+.33*sin(phase*2.006)+.21*exp(-9*p)*sin(phase*5.43)
            return metal*min(1.0,n/24.0)*exp(-4.2*p)*(1-p)*.29
        }
        return if(tone.wood)(sin(phase)+.41*sin(phase*2.47)+.2*sin(phase*4.17))*envelope*.22
        else (sin(phase)+.23*sin(phase*2)+.11*sin(phase*3))*envelope*.24
    }
}
// Generate mono PCM in small sample-counted blocks. Neither card rendering nor network
// delays affect the spacing of metronome beats and recorded notes.
internal class Generator {
    private val rnd=Random(System.nanoTime())
    private val voices=mutableListOf<SynthVoice>()
    private var high=0.0;private var low=0.0;private var rumble=0.0;private var pop=0.0
    private var n=0L;private var epoch=-1L;private var nextBeat=0L;private var beats=0
    private var nextNote=0;private var loops=0
    private var cues=emptyList<SoundCue>()
    private var cueIndex=0
    private var cueStart=0L
    private var nextCue=Long.MAX_VALUE
    fun note(v:Note){if(voices.size>11)voices.removeAt(0);voices.add(SynthVoice(v))}
    fun once(score:List<SoundCue>){
        if(score.isEmpty())return
        if(score.size==1 && score[0].atMs==0){note(score[0].note);return}
        cues=score;cueIndex=0;cueStart=n;nextCue=cueStart+cues[0].atMs.toLong()*HZ/1000
    }
    val hasNotes get()=voices.isNotEmpty() || cueIndex<cues.size
    fun produce(p:SoundPlan?,out:ShortArray) {
        if(p!=null && p.start!=epoch){n=0;epoch=p.start;nextBeat=0;beats=0;nextNote=0;loops=0}
        val noise=p!=null && (p.ocean+p.rain+p.wind+p.crackle)>0
        val level=.53+.42*sin(2*PI*n/HZ/7.7)+.10*sin(2*PI*n/HZ/3.17)
        val breeze=.5+.19*sin(2*PI*n/HZ/13.1)+.22*cos(2*PI*n/HZ/4.9)
        for(i in out.indices) {
            var x=0.0
            while(n>=nextCue){
                note(cues[cueIndex++].note)
                nextCue=if(cueIndex<cues.size)cueStart+cues[cueIndex].atMs.toLong()*HZ/1000 else Long.MAX_VALUE
            }
            if(p!=null) {
                if(p.bpm>0 && n>=nextBeat){
                    note(Note(if(p.accent && beats%p.beats==0)1380.0 else 770.0,76,true))
                    beats++;nextBeat=beats.toLong()*HZ*60/p.bpm
                }
                if(p.notes.isNotEmpty() && p.length>0) {
                    val a=p.notes[nextNote]
                    if(n>=(loops.toLong()*p.length+a.first)*HZ/1000) {
                        note(Note(pitch(a.second),455));nextNote++
                        if(nextNote==p.notes.size){nextNote=0;loops++}
                    }
                }
                if(noise) {
                    val white=rnd.nextDouble()*2-1
                    high+=.24*(white-high)
                    low+=.035*(white-low)
                    rumble+=.009*(white-rumble)
                    x+=p.ocean*.00165*level*(1.8*high+3*low)
                    x+=p.rain*.00092*(white*.61+high*1.6)
                    x+=p.wind*.0019*breeze*(low*4.6-rumble*2.5)
                    if(p.crackle>0) {
                        if(rnd.nextInt(2500)==0)pop=rnd.nextDouble()
                        pop*=.985
                        x+=p.crackle*.00175*(pop*white*1.4+rumble*2.5+high*.35)
                    }
                }
            }
            var j=voices.lastIndex
            while(j>=0) {
                val voice=voices[j];x+=voice.value()
                if(voice.n>=voice.frames)voices.removeAt(j)
                j--
            }
            out[i]=(x.coerceIn(-.84,.84)*32767).toInt().toShort()
            n++
        }
    }
}
internal class SynthPlayer(private val pad:Pad) {
    private val queue=ConcurrentLinkedQueue<List<SoundCue>>()
    @Volatile private var plan:SoundPlan?=null
    private var job:Job?=null
    fun play(s:SoundPlan){plan=s;ensure()}
    fun hit(t:Note){once(listOf(SoundCue(0,t)))}
    fun once(score:List<SoundCue>){
        if(score.isEmpty() || pad.store.sandbox)return
        queue.add(score);ensure()
    }
    fun stop(){queue.clear();plan=null;job?.cancel();job=null}
    private fun ensure() {
        if(pad.store.sandbox || job?.isActive==true)return
        job=pad.scope.launch {
            try {
                withContext(Dispatchers.IO){
                    val format=AudioFormat.Builder().setSampleRate(HZ).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                    val minSize=AudioTrack.getMinBufferSize(HZ,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT)
                    val track=AudioTrack.Builder().setAudioAttributes(playback).setAudioFormat(format)
                        .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(max(1920,minSize)).build()
                    try {
                        val gen=Generator();val buf=ShortArray(480)
                        var tail=0
                        track.play()
                        while(isActive) {
                            while(true)gen.once(queue.poll()?:break)
                            if(plan==null && !gen.hasNotes){if(++tail>18)break}else tail=0
                            gen.produce(plan,buf)
                            var pos=0
                            while(pos<buf.size && isActive) {
                                val written=track.write(buf,pos,buf.size-pos,AudioTrack.WRITE_BLOCKING)
                                check(written>0);pos+=written
                            }
                        }
                    }finally {runCatching{track.pause();track.flush()};track.release()}
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
                if(job===coroutineContext[Job]){
                    queue.clear();plan=null;pad.v.set("playing" to false)
                    if(pad.id==82 || pad.id==109)pad.stopFlowers()
                    pad.toast("音频输出不可用")
                }
            }
            finally {
                if(job===coroutineContext[Job]){
                    job=null
                    if(plan!=null || queue.isNotEmpty())ensure()
                }
            }
        }
    }
}
internal fun Pad.playNote(hz:Double,ms:Int=440,wood:Boolean=false) {
    if(store.sandbox)return
    synth.hit(Note(hz,ms,wood))
}
internal class StreamPlayer(private val pad:Pad) {
    private var media:MediaPlayer?=null
    private var ready=false
    private var watchdog:Job?=null
    private val local get()=pad.id==77
    private val v get()=pad.v
    fun stop(remember:Boolean=true) {
        watchdog?.cancel();watchdog=null
        val m=media;media=null
        if(m!=null) {
            if(ready && local && remember)runCatching{pad.d.set("position" to m.currentPosition)}
            runCatching{m.release()}
        }
        ready=false
        v.set("playing" to false,"preparing" to false)
    }
    fun pause() {
        val m=media?:return
        if(!ready || !local)stop()
        else runCatching {
            m.pause();pad.d.set("position" to m.currentPosition)
            v.set("playing" to false,"pos" to m.currentPosition)
        }.onFailure{stop()}
    }
    fun seek(f:Float) {
        val n=(v.n("len")*f.coerceIn(0f,1f)).roundToInt()
        if(ready)runCatching {media?.seekTo(n)}
        if(local){pad.d.set("position" to n);v.set("pos" to n)}
    }
    fun tick() {
        if(ready && local && v.b("playing") && !v.b("seeking"))runCatching{
            media?.let{v.set("pos" to it.currentPosition)}
        }
    }
    fun start(url:String) {
        if(pad.store.sandbox)return
        if(ready && media!=null && local) {
            runCatching{media?.start();v.set("playing" to true)}.onFailure{stop();pad.toast("无法继续播放")}
            return
        }
        stop()
        v.set("preparing" to true)
        runCatching {
            val m=MediaPlayer()
            media=m
            m.setAudioAttributes(playback)
            m.setOnPreparedListener {
                if(media===it) {
                    watchdog?.cancel()
                    runCatching {
                        if(local) {
                            val duration=it.duration.coerceAtLeast(0)
                            val pos=pad.d.n("position").coerceIn(0,duration)
                            if(pos>0 && pos<duration)it.seekTo(pos)
                            v.set("len" to duration,"pos" to pos)
                        }
                        ready=true
                        it.start()
                        v.set("preparing" to false,"playing" to true);pad.wake.trySend(Unit)
                    }.onFailure{stop();pad.toast("无法播放")}
                }
            }
            m.setOnCompletionListener {
                if(media===it){stop(false);v.set("pos" to 0);if(local)pad.d.set("position" to 0)}
            }
            m.setOnErrorListener {source,_,_->
                if(media===source){stop();pad.toast(if(local)"无法读取，请重新选择音乐" else "音频流不可用，请检查地址或网络")}
                true
            }
            if(local)m.setDataSource(pad.app,Uri.parse(url))else {require(validHttps(url));m.setDataSource(url)}
            m.prepareAsync()
            watchdog=pad.scope.launch{delay(18000);if(!ready && media===m){stop();pad.toast("连接超时")}}
        }.onFailure {stop();pad.toast("无法打开音频")}
    }
}
internal fun Pad.soundPlan(begin:Long=SystemClock.elapsedRealtime()):SoundPlan=when(id){
    72->SoundPlan(d.n("ocean",50),d.n("rain",25),d.n("wind",10),start=begin)
    75,111->SoundPlan(crackle=28+d.n("heat",1)*26,start=begin)
    78->SoundPlan(bpm=d.n("bpm",100),beats=d.n("beats",4),accent=d.b("accent",true),start=begin)
    else->SoundPlan(notes=d.rows().map {it.optInt("at") to it.optInt("note")},length=d.n("len"),start=begin)
}
internal fun Pad.sound(on:Boolean) {
    if(on){
        val t=SystemClock.elapsedRealtime()
        v.set("playing" to true,"begin" to t)
        if(!store.sandbox)synth.play(soundPlan(t))
    }else {synth.stop();v.set("playing" to false)}
}
internal fun Pad.soundChanged() {
    if(v.b("playing") && !store.sandbox)synth.play(soundPlan(v.l("begin")))
}

internal fun Pad.finishLoop(ms:Long) {
    val rows=v.rows("melody")
    val duration=(ms-v.l("recordAt")).coerceIn(450,16000).toInt()
    if(rows.isNotEmpty())d.set("rows" to rows,"len" to duration)
    v.set("recording" to false,"melody" to null)
    if(rows.isNotEmpty())toast("乐句已保存")else toast("没有录入音符")
}
