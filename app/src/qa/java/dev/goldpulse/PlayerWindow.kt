package dev.goldpulse

import android.app.Presentation
import android.graphics.*
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.*
import android.view.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.savedstate.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.*

// An inactive test session on our private display. Never sends a command
// to the system, the device's screen or the real music app.
internal suspend fun verifyPlayer(app:IsletsApp,dir:File,compact:Boolean){
    check(app.packageName=="dev.goldpulse.qa")
    val log=File(dir,if(compact)"compact.txt" else "player.txt")
    log.writeText("")
    val owner=SceneLifecycle()
    val reader=ImageReader.newInstance(1040,800,PixelFormat.RGBA_8888,3)
    val display=checkNotNull(app.getSystemService(DisplayManager::class.java).createVirtualDisplay(
        "Islets audio UI QA",1040,800,320,reader.surface,DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY))
    val presentation=Presentation(app,display.display,android.R.style.Theme_Material_NoActionBar_Fullscreen)
    val content=ComposeView(presentation.context)
    val root=checkNotNull(presentation.window).decorView
    val pad=Pad(app.workshop,spec(26),presentation.context)
    val d=pad.deck
    val edition=d.words
    val source=MediaSession(app,"private player")
    val other=MediaSession(app,"other private player")
    val width=if(compact)317 else 480
    val theme=if(compact)Palette.Light else Palette.Dark
    var taps=0
    var seeks=0
    var playing=false
    var position=71000L
    var flags=PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
        PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS
    val art=checkNotNull(AlbumSkin.example(app).image)
    val regular="[00:10.1]听见风穿过松林\n[01:01]晚风吹过小岛\n[01:10]听见海浪的呼吸\n[01:15.5]我把星星藏在掌心\n[01:23.01]与潮水一起出发\n[01:52.0]直到很远很远"
    fun meta(name:String,text:String?,bitmap:Bitmap?=art)=MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_TITLE,name)
        .putString(MediaMetadata.METADATA_KEY_ARTIST,"测试歌手")
        .putString(MediaMetadata.METADATA_KEY_ALBUM,"测试专辑")
        .putLong(MediaMetadata.METADATA_KEY_DURATION,200000L)
        .apply{if(bitmap!=null)putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART,bitmap)
            if(text!=null)putString("demo.metadata.LYRICS",text)}
        .build()
    fun send(){
        source.setPlaybackState(PlaybackState.Builder().setActions(flags)
            .setState(if(playing)PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,position,1f).build())
    }
    source.setCallback(object:MediaSession.Callback(){
        override fun onPlay(){playing=true;send()}
        override fun onPause(){playing=false;send()}
        override fun onSkipToNext(){taps++;source.setMetadata(meta("第二曲",regular,null))}
        override fun onSkipToPrevious(){taps--;source.setMetadata(meta("第一曲",regular))}
        override fun onSeekTo(pos:Long){seeks++;position=pos;send()}
    },Handler(Looper.getMainLooper()))
    val tile=Tile("w26",20f,20f,width.toFloat())
    var revision by mutableIntStateOf(0)
    val card=Card("w26",pad.item.title,WW,WH)
    var frames=0
    // A dozing headset may hold the virtual display compositor. In addition
    // to counting presented buffers, verify the actual scaled Compose view.
    fun renderCheck(page:String){
        val image=Bitmap.createBitmap(root.width,root.height,Bitmap.Config.ARGB_8888)
        try{
            root.draw(Canvas(image))
            val palette=mutableSetOf<Int>()
            for(row in 16..331 step 7)for(column in 24..455 step 8){
                palette+=image.getPixel(40+column*width/240,40+row*width/240)
            }
            log.appendText("view $page colors="+palette.size+"\n")
            check(palette.size>=50){"unpainted $page"}
            File(dir,"view"+width+page+".png").outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}
        }finally{image.recycle()}
    }
    suspend fun finger(x:Float,y:Float,X:Float=x,Y:Float=y,cancel:Boolean=false){
        val at=SystemClock.uptimeMillis()
        fun ev(type:Int,h:Float) {
            val s=width/240f
            val event=MotionEvent.obtain(at,SystemClock.uptimeMillis(),type,40f+(x+(X-x)*h)*s,40f+(y+(Y-y)*h)*s,0)
            event.source=InputDevice.SOURCE_TOUCHSCREEN
            try{root.dispatchTouchEvent(event)}finally{event.recycle()}
        }
        ev(MotionEvent.ACTION_DOWN,0f)
        delay(58)
        if(x!=X||y!=Y)for(i in 1..10){
            ev(MotionEvent.ACTION_MOVE,i/10f)
            delay(22)
        }
        ev(if(cancel) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP,1f)
        delay(243)
    }
    try{
        check(!source.isActive && !other.isActive)
        pad.d.set("automaticLyrics" to false,"lyricsOpen" to false,"musicLook" to 0,"translation" to true,"bigLyrics" to false)
        source.setMetadata(meta("第一曲",regular))
        send()
        d.bridge.attach(listOf(source.controller))
        withTimeout(5000){while(d.skin==null || edition.page==null)delay(31)}
        check(d.song?.title=="第一曲" && d.hasCover && edition.page?.timed==true)
        check(edition.page?.lines?.size==6)
        log.appendText("Session album & explicit lyrics ready, ${width}dp\n")
        root.setViewTreeLifecycleOwner(owner)
        root.setViewTreeSavedStateRegistryOwner(owner)
        owner.lifecycle.currentState=Lifecycle.State.RESUMED
        reader.setOnImageAvailableListener({r->r.acquireLatestImage()?.use{frames++}},Handler(Looper.getMainLooper()))
        content.setContent{
            val artFrame=remember(pad,revision){derivedStateOf{Face(pad,System.currentTimeMillis(),theme).render()}}.value
            Box(Modifier.fillMaxSize()){
                Box(Modifier.offset(20.dp,20.dp).inTile(tile,card)){
                    CanvasPanel(artFrame,Modifier,pad.item.title){artFrame.tap(it);revision++}
                    if(pad.question==null&&pad.pick==null)InteractiveLayer(pad,artFrame,true)
                }
            }
        }
        presentation.setContentView(content,ViewGroup.LayoutParams(-1,-1))
        presentation.show()
        delay(510)
        log.appendText("Compose display ${root.width}x${root.height} frames=$frames\n")
        renderCheck("Sleeve")
        finger(296f,108f);check(d.details){"details"}
        finger(390f,319f);check(!d.inSettings){"close details"}
        finger(240f,311f);check(playing&&d.running){"play"}
        finger(240f,311f);check(!playing&&!d.running){"pause"}
        finger(335f,311f);check(taps==1&&d.song?.title=="第二曲"&&!d.hasCover){"next"}
        finger(145f,310f);check(taps==0&&d.song?.title=="第一曲"&&d.hasCover){"previous"}
        log.appendText("play pause next previous clear old art OK\n")
        finger(35f,245f,240f,246f)
        check(seeks==1&&abs(position-100000)<1100){"seek $seeks $position"}
        finger(154f,245f,90f,244f,true)
        check(seeks==1&&d.scrubbing==null){"cancelled seek $seeks"}
        finger(321f,33f);check(d.look==PlayerLook.Vinyl){"vinyl"}
        renderCheck("Vinyl")
        finger(98f,147f);check(d.look==PlayerLook.Poster)
        finger(176f,162f);check(d.look==PlayerLook.Vinyl)
        val target=Math.toRadians(armAngle(.355f).toDouble())
        finger(176f,177f,ARM_X-ARM_LENGTH*sin(target).toFloat(),ARM_Y+ARM_LENGTH*cos(target).toFloat())
        check(seeks==2&&abs(position-71000)<3000){"tonearm $seeks $position"}
        log.appendText("one seek per drag, cancel, arm=$position OK\n")
        position=71000L;send();delay(282)
        finger(49f,311f);check(d.reading)
        renderCheck("Lyrics")
        finger(132f,193f,cancel=true)
        check(seeks==2){"cancelled verse committed"}
        finger(132f,193f)
        check(seeks==3&&position==75500L){"verse jump $seeks $position"}
        finger(155f,191f,165f,77f)
        check(edition.browsing==5){"scroll "+edition.browsing}
        finger(419f,81f);check(edition.browsing==null){"follow"}
        finger(321f,32f);check(edition.big)
        log.appendText("lyrics seek browse follow font OK\n")
        finger(431f,311f);check(d.settings)
        finger(212f,262f);check(edition.adjustment==500)
        finger(420f,260f);check(edition.adjustment==0)
        finger(396f,202f);check(!edition.bilingual)
        finger(410f,143f);check(edition.automatic)
        finger(410f,143f);check(!edition.automatic)
        finger(379f,88f);check(d.look==PlayerLook.Poster&&!d.settings&&!d.reading)
        log.appendText("language offset permission switch appearance OK\n")
        flags=PlaybackState.ACTION_PLAY
        send();delay(300)
        check(!d.canSeek)
        finger(120f,246f,335f,245f)
        finger(335f,308f)
        check(seeks==3&&taps==0){"disabled controls"}
        other.setMetadata(meta("另一来源",null,null))
        other.setPlaybackState(PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING,10000L,1f).build())
        d.bridge.attach(listOf(source.controller,other.controller))
        delay(290)
        check(d.song?.title=="另一来源"&&!d.hasCover&&edition.page==null)
        source.setMetadata(meta("旧回调",regular))
        delay(195)
        check(d.song?.title=="另一来源"&&edition.page==null)
        d.bridge.attach(emptyList())
        check(d.song==null&&edition.page==null&&!d.hasCover)
        delay(165)
        finger(321f,33f)
        d.bridge.attach(emptyList())
        check(d.inSettings){"privacy before first track"}
        finger(410f,143f);check(edition.automatic)
        finger(410f,143f);check(!edition.automatic)
        finger(227f,317f);check(!d.inSettings)
        check(!source.isActive&&!other.isActive)
        log.appendText("disabled skip/seek, switch, stale callbacks ignored, clear OK frames=$frames\nPASS\n")
    }finally{
        reader.setOnImageAvailableListener(null,null)
        d.bridge.stop();pad.close()
        presentation.dismiss();content.disposeComposition()
        owner.lifecycle.currentState=Lifecycle.State.DESTROYED
        reader.close();display.release()
        source.release();other.release()
        pad.d.set("automaticLyrics" to null,"lyricsOpen" to null,"musicLook" to null,"translation" to null,"bigLyrics" to null,"alignment" to null)
        app.getSharedPreferences("workshop",0).edit().commit()
    }
}
