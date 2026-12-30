package dev.goldpulse

import android.content.Context
import android.content.SharedPreferences
import android.media.*
import android.util.Log
import androidx.compose.runtime.*
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.*
import kotlin.math.*

// Lives with the application, never with an individual volume. Each
// session owns one entry, including during a rapid close and reopen.
internal class MiniAudio(private val app:IsletsApp,private val prefs:SharedPreferences) {
    private val visible=mutableMapOf<MiniatureSession,Boolean>()
    private val manager=app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val playback=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val impacts=AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    var music by mutableStateOf(prefs.getBoolean("bgmOn",true))
        private set
    var effects by mutableStateOf(prefs.getBoolean("cuesOn",true))
        private set
    var level by mutableIntStateOf(prefs.getInt("bgmLevel",3).coerceIn(1,7))
        private set
    var fxLevel by mutableIntStateOf(prefs.getInt("cuesLevel",5).coerceIn(1,7))
        private set
    var status by mutableStateOf("")
        private set
    private val gains=floatArrayOf(0f,.068f,.12f,.206f,.319f,.453f,.632f,.86f)
    @Volatile internal var master=1f
    @Volatile private var output=gains[fxLevel]*1.48f
    internal val listeners get()=visible.size
    internal val playing get()=prepared && runCatching{player?.isPlaying}.getOrNull()==true
    internal val activeOutput get()=channel?.isActive==true
    internal val position get()=if(prepared)player?.currentPosition?:0 else 0
    internal val bgmDuration get()=if(prepared)player?.duration?:0 else 0
    internal var opens=0
        private set
    @Volatile internal var blocks=0
        private set

    fun participate(session:MiniatureSession,shown:Boolean,moving:Boolean){
        if(shown){
            if(visible[session]==moving)return
            visible[session]=moving
            if(effects)warm()
        }else if(visible.remove(session)==null)return
        if(visible.isEmpty())silence()
        update()
    }

    fun switchMusic(){
        music=!music
        prefs.edit().putBoolean("bgmOn",music).apply()
        if(music)blocked=false
        update(manual=music)
    }
    fun switchEffects(){
        effects=!effects
        prefs.edit().putBoolean("cuesOn",effects).apply()
        if(!effects)silence() else if(visible.isNotEmpty())warm()
    }
    fun gain(delta:Int,bed:Boolean){
        if(bed){
            level=(level+delta).coerceIn(1,7)
            if(!music){music=true;blocked=false}
            prefs.edit().putInt("bgmLevel",level).putBoolean("bgmOn",true).apply()
            update(manual=true)
        }else{
            fxLevel=(fxLevel+delta).coerceIn(1,7)
            output=gains[fxLevel]*1.48f
            effects=true
            prefs.edit().putInt("cuesLevel",fxLevel).putBoolean("cuesOn",true).apply()
        }
    }

    private var player:MediaPlayer?=null
    private var prepared=false
    private var request:AudioFocusRequest?=null
    private var blocked=false
    private var duck=false
    private var levelNow=0f
    private var fade:Job?=null
    private var cursor=0
    private val wanted get()=music && visible.containsValue(true)
    private val focusListener=AudioManager.OnAudioFocusChangeListener{ event->
        if(request!=null){
            when(event){
                AudioManager.AUDIOFOCUS_GAIN->{duck=false;blocked=false;update()}
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK->{duck=true;update()}
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT->{
                    blocked=true
                    status="暂歇"
                    fadeTo(0f,110)
                }
                AudioManager.AUDIOFOCUS_LOSS->{
                    blocked=true
                    status="暂歇"
                    silence()
                    retire()
                }
            }
        }
    }
    private fun focus(manual:Boolean):Boolean {
        if(master<=0f||request!=null)return true
        if(!manual && manager.isMusicActive)return false
        val ticket=AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(playback).setOnAudioFocusChangeListener(focusListener).build()
        if(manager.requestAudioFocus(ticket)!=AudioManager.AUDIOFOCUS_REQUEST_GRANTED)return false
        request=ticket
        return true
    }
    private fun update(manual:Boolean=false){
        if(!wanted){
            status=if(music && visible.isNotEmpty())"暂停" else ""
            if(visible.isEmpty()||!music)blocked=false
            if(prepared && levelNow>.004f)fadeTo(0f,350) else retire()
            return
        }
        if(manual)blocked=false
        if(blocked)return
        try{
            if(player==null){
                if(!focus(manual)){
                    blocked=true
                    status="待播"
                    return
                }
                val next=MediaPlayer()
                player=next;opens++
                next.setAudioAttributes(playback)
                next.setVolume(0f,0f)
                app.resources.openRawResourceFd(R.raw.mini_dawn).use{fd->
                    next.setDataSource(fd.fileDescriptor,fd.startOffset,fd.length)
                }
                next.isLooping=true
                next.setOnPreparedListener{m->
                    if(player===m){
                        prepared=true
                        if(cursor in 1 until m.duration)m.seekTo(cursor)
                        update()
                    }
                }
                next.setOnErrorListener{m,_,_->
                    if(player===m){status="不可用";retire()}
                    true
                }
                next.prepareAsync()
            }else if(prepared){
                status=""
                val m=player?:return
                if(!m.isPlaying)m.start()
                fadeTo(gains[level]*if(duck).24f else 1f,if(levelNow<.01f)944 else 181)
            }
        }catch(e:Exception){
            status="不可用";retire()
            Log.w("Islets","Miniature score unavailable",e)
        }
    }
    private fun fadeTo(target:Float,ms:Int){
        fade?.cancel()
        val m=player?:return
        val start=levelNow
        fade=app.scope.launch{
            val n=ms/22
            try{
                for(i in 1..n){
                    delay(22)
                    if(player!==m)return@launch
                    val u=i.toFloat()/n
                    levelNow=start+(target-start)*u*u*(3-2*u)
                    val gain=master*levelNow.coerceIn(0f,1f)
                    m.setVolume(gain,gain)
                }
                if(target==0f && player===m){
                    if(wanted&&blocked)m.pause() else retire()
                }
            }catch(e:CancellationException){throw e}
            catch(_:Exception){if(player===m)retire()}
        }
    }
    private fun retire(){
        fade?.cancel();fade=null
        val m=player
        player=null
        if(m!=null){
            if(prepared)runCatching{cursor=m.currentPosition}
            runCatching{m.release()}
        }
        prepared=false;levelNow=0f;duck=false
        val ticket=request
        request=null
        if(ticket!=null)runCatching{manager.abandonAudioFocusRequest(ticket)}
    }

    private val pending=ConcurrentLinkedQueue<Accent>()
    private var bank:Deferred<TapBank>?=null
    private var channel:Job?=null
    private fun warm(){
        if(bank==null)bank=app.scope.async(Dispatchers.IO){
            TapBank(app.resources.openRawResource(R.raw.mini_taps))
        }
    }
    private fun silence(){
        pending.clear();channel?.cancel();channel=null
    }
    fun emit(session:MiniatureSession,c:Accent){
        if(!effects || session !in visible || session.closed || pending.size>=52)return
        pending.add(c)
        ensure()
    }
    private fun ensure(){
        if(channel?.isActive==true || pending.isEmpty())return
        warm()
        channel=app.scope.launch{
            try{
                val samples=checkNotNull(bank).await()
                withContext(Dispatchers.IO){
                    val minBytes=AudioTrack.getMinBufferSize(TAP_HZ,AudioFormat.CHANNEL_OUT_STEREO,
                        AudioFormat.ENCODING_PCM_16BIT)
                    val format=AudioFormat.Builder().setSampleRate(TAP_HZ).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()
                    val track=AudioTrack.Builder().setAudioAttributes(impacts).setAudioFormat(format)
                        .setTransferMode(AudioTrack.MODE_STREAM).setBufferSizeInBytes(max(minBytes,2880)).build()
                    try{
                        val mix=MiniMixer(samples)
                        val block=ShortArray(480)
                        track.play()
                        var tail=0
                        while(isActive){
                            while(true){
                                val cue=pending.poll()?:break
                                mix.submit(cue)
                            }
                            if(!mix.playing){if(++tail>63)break}else tail=0
                            mix.render(block,output*master)
                            var at=0
                            while(isActive && at<block.size){
                                val wrote=track.write(block,at,block.size-at,AudioTrack.WRITE_BLOCKING)
                                check(wrote>0);at+=wrote
                            }
                            blocks++
                        }
                    }finally{
                        runCatching{track.pause();track.flush()};track.release()
                    }
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
                pending.clear()
                if(bank?.isCancelled==true)bank=null
                Log.w("Islets","Miniature touch sound unavailable",e)
            }finally{
                if(channel===coroutineContext[Job]){
                    channel=null
                    if(effects && visible.isNotEmpty())ensure()
                }
            }
        }
    }
}
