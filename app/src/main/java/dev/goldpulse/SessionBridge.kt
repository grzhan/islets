package dev.goldpulse

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import java.util.Locale

internal data class PlayerSource(val session:MediaController,val name:String)
internal data class SleeveInput(val bitmap:Bitmap?=null,val uri:String?=null)
internal data class SongSignal(val info:SongInfo,val id:String,val cover:SleeveInput,
    val text:String?,val music:Boolean,val app:String)

private val textKeys=setOf("lyrics","lyric","lrc","syncedlyrics","unsyncedlyrics","plainlyrics","uslt","lyrictext")
private fun lyricField(name:String)=name.lowercase(Locale.ROOT).substringAfterLast('.').substringAfterLast('/')
    .replace("_","").replace("-","") in textKeys
private fun lyricRank(key:String)=when(key.lowercase(Locale.ROOT).substringAfterLast('.').replace("_","").replace("-","")){
    "syncedlyrics","lrc"->2
    "plainlyrics","uslt","unsyncedlyrics"->0
    else->1
}
private fun CharSequence?.wordsOrNull()=this?.takeIf{it.length in 1..SongText.LIMIT}?.toString()?.trim()?.takeIf{it.isNotEmpty()}
private fun Bundle?.verseText():String?=runCatching{
    this?.keySet()?.asSequence()?.filter(::lyricField)?.sortedByDescending(::lyricRank)
        ?.firstNotNullOfOrNull{getCharSequence(it).wordsOrNull()}
}.getOrNull()
private fun MediaMetadata?.tag(vararg keys:String):String {
    if(this==null)return ""
    for(key in keys){
        val entry=runCatching{getText(key)?.take(220)?.toString()?.trim()}.getOrNull()
        if(!entry.isNullOrEmpty()&&entry!="<unknown>")return entry
    }
    return ""
}

internal fun nowSignal(session:MediaController,context:android.content.Context,notification:Notification?=null):SongSignal{
    val m=session.metadata
    val desc=runCatching{m?.description}.getOrNull()
    val title=m.tag(MediaMetadata.METADATA_KEY_TITLE,MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        .ifBlank{desc?.title?.take(200)?.toString().orEmpty()}
    val artist=m.tag(MediaMetadata.METADATA_KEY_ARTIST,MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
        MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,MediaMetadata.METADATA_KEY_AUTHOR)
    val album=m.tag(MediaMetadata.METADATA_KEY_ALBUM)
    val duration=runCatching{m?.getLong(MediaMetadata.METADATA_KEY_DURATION)}.getOrNull()?.coerceAtLeast(0L)?:0L
    val note=notification?.takeIf{n->
        // Only artwork and explicitly named lyric fields of a matching media card.
        // Do not read a message, an unrelated app notification or a stale title.
        runCatching{
            n.visibility!=Notification.VISIBILITY_SECRET &&
                n.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION,MediaSession.Token::class.java)==session.sessionToken &&
                n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().let{
                    it.isNullOrEmpty()||it==title||title.isEmpty()
                }
        }.getOrDefault(false)
    }
    val image=listOf(MediaMetadata.METADATA_KEY_ALBUM_ART,MediaMetadata.METADATA_KEY_ART,MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        .mapNotNull{key->runCatching{m?.getBitmap(key)}.getOrNull()}
        .plus(listOfNotNull(desc?.iconBitmap,runCatching{(note?.getLargeIcon()?.takeIf{it.type==android.graphics.drawable.Icon.TYPE_BITMAP||it.type==android.graphics.drawable.Icon.TYPE_ADAPTIVE_BITMAP}?.loadDrawable(context) as? android.graphics.drawable.BitmapDrawable)?.bitmap}.getOrNull()))
        .filterNot{it.isRecycled}.maxByOrNull{minOf(it.width,it.height)}
    val uri=listOf(MediaMetadata.METADATA_KEY_ALBUM_ART_URI,MediaMetadata.METADATA_KEY_ART_URI,
        MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI).firstNotNullOfOrNull{key->
        runCatching{m?.getText(key)?.toString()?.takeIf{it.isNotBlank()&&it.length<=4096}}.getOrNull()
    }?:desc?.iconUri?.toString().orEmpty()
    val text=runCatching{m?.keySet()?.filter(::lyricField)?.sortedByDescending(::lyricRank)
        ?.firstNotNullOfOrNull{m.getText(it).wordsOrNull()}}.getOrNull() ?: desc?.extras.verseText()
        ?:session.playbackState?.extras.verseText() ?:runCatching{session.extras.verseText()}.getOrNull()
        ?:note?.extras.verseText()
    val kind=runCatching{session.playbackInfo?.audioAttributes?.contentType}.getOrNull()
    val music=when(kind){
        AudioAttributes.CONTENT_TYPE_MUSIC->true
        null,AudioAttributes.CONTENT_TYPE_UNKNOWN->album.isNotBlank()
        else->false
    }
    val song=SongInfo(title,artist,album,duration)
    return SongSignal(song,m.tag(MediaMetadata.METADATA_KEY_MEDIA_ID),SleeveInput(image,uri.ifBlank{null}),text,music,
        session.packageName)
}

internal enum class MediaKey { Previous, Toggle, Next, Seek }
internal class SessionBridge(private val deck:PlayerDesk){
    private val pad=deck.pad
    private val context=pad.context
    private val component=ComponentName(context,TrayListener::class.java)
    private val manager=context.getSystemService(MediaSessionManager::class.java)
    private val main=Handler(Looper.getMainLooper())
    private var subscribed=false
    private var listening=false
    private var active:MediaController?=null
    private var locked:MediaSession.Token?=null
    private var callback:MediaController.Callback?=null
    private var lastCheck=0L
    private var queued:Job?=null
    private val names=mutableMapOf<String,String>()
    var permission by mutableStateOf(false)
        private set
    var choices by mutableStateOf(emptyList<PlayerSource>())
        private set
    var application by mutableStateOf("")
        private set
    var state by mutableStateOf<PlaybackState?>(null)
        private set
    var manual by mutableStateOf(false)
        private set

    private val sessionChange=MediaSessionManager.OnActiveSessionsChangedListener{if(listening)refresh()}
    private val trayChange:(String?)->Unit={name->
        if(listening&&(name==null||name==active?.packageName))schedule(name==null)
    }
    private fun schedule(all:Boolean){
        queued?.cancel()
        queued=pad.scope.launch{
            delay(158)
            if(listening){if(all)refresh() else updateInfo()}
        }
    }
    fun start(){
        if(listening||pad.store.sandbox)return
        listening=true
        TrayListener.musicChanges.add(trayChange)
        refresh()
    }
    fun stop(){
        listening=false
        queued?.cancel()
        TrayListener.musicChanges.remove(trayChange)
        detach()
        choices=emptyList()
        if(subscribed)runCatching{manager.removeOnActiveSessionsChangedListener(sessionChange)}
        subscribed=false
    }
    private fun detach(){
        val c=callback
        if(c!=null)runCatching{active?.unregisterCallback(c)}
        callback=null
        active=null;state=null
    }
    private fun allowed()=runCatching{
        context.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(component)
    }.getOrDefault(false)
    fun maintain(now:Long){
        if(!listening)return
        if(now-lastCheck>=when{
            !permission || active==null->2300L
            !subscribed->3600L
            else->10000L
        })refresh()
    }
    fun refresh(){
        if(!listening)return
        lastCheck=SystemClock.elapsedRealtime()
        permission=allowed()
        if(permission&&!subscribed){
            subscribed=runCatching{manager.addOnActiveSessionsChangedListener(sessionChange,component,main)}.isSuccess
        }
        val sessions=if(permission)runCatching{manager.getActiveSessions(component)}
            .getOrElse{if(it is SecurityException)permission=false;emptyList()} else emptyList()
        attach(sessions)
    }

    private fun title(c:MediaController)=names.getOrPut(c.packageName){
        val pm=context.packageManager
        runCatching{pm.getApplicationLabel(pm.getApplicationInfo(c.packageName,0)).toString().take(80)}
            .getOrDefault(c.packageName.substringAfterLast('.'))
    }
    internal fun attach(controllers:List<MediaController>){
        val shown=controllers.map{PlayerSource(it,title(it))}
        if(shown.map{it.session.sessionToken}!=choices.map{it.session.sessionToken})choices=shown
        val pin=controllers.firstOrNull{it.sessionToken==locked}
        if(pin==null)locked=null
        manual=pin!=null
        val chosen=pin?:controllers.firstOrNull{it.playbackState?.state==PlaybackState.STATE_PLAYING}
            ?:controllers.firstOrNull{it.playbackState?.state==PlaybackState.STATE_BUFFERING}
            ?:controllers.firstOrNull()
        if(chosen==null){
            application=""
            detach()
            if(deck.loaded)deck.clear()
            return
        }
        if(chosen.sessionToken==active?.sessionToken){
            state=chosen.playbackState
            if(deck.song==null)updateInfo()
            return
        }
        if(active!=null)deck.clear()
        detach()
        active=chosen
        application=title(chosen)
        state=chosen.playbackState
        val listener=object:MediaController.Callback(){
            private fun valid()=active===chosen&&callback===this
            override fun onMetadataChanged(metadata:MediaMetadata?){if(valid())updateInfo()}
            override fun onSessionDestroyed(){if(valid()){detach();deck.clear();schedule(true)}}
            override fun onPlaybackStateChanged(value:PlaybackState?){
                if(!valid())return
                val before=state
                state=value
                deck.onProgress()
                if(value?.state!=PlaybackState.STATE_PLAYING&&before?.state==PlaybackState.STATE_PLAYING&&locked==null)
                    schedule(true)
                val words=value?.extras.verseText()
                if(words!=null)deck.liveWords(words)
            }
            override fun onExtrasChanged(extras:Bundle?){if(valid())updateInfo()}
            override fun onSessionEvent(event:String,extras:Bundle?){
                if(valid())extras.verseText()?.let(deck::liveWords)
            }
        }
        callback=listener
        runCatching{chosen.registerCallback(listener,main)}
        updateInfo()
    }
    private fun updateInfo(){
        val c=active?:return
        val signal=runCatching{nowSignal(c,context,TrayListener.musicNotification(c.sessionToken,c.packageName))}.getOrNull()
        if(signal!=null){
            state=c.playbackState
            deck.receive(signal)
        }else deck.clear()
        pad.wake.trySend(Unit)
    }
    fun sources(){
        if(pad.store.sandbox)return
        refresh()
        val snapshot=choices
        if(snapshot.isEmpty()){pad.toast("先在音乐应用中播放一首歌");return}
        val list=snapshot.map{c->
            val title=runCatching{c.session.metadata.tag(MediaMetadata.METADATA_KEY_TITLE)}.getOrDefault("")
            (if(c.session.sessionToken==locked)"✓ " else "")+c.name+if(title.isEmpty())"" else " · "+title
        }
        pad.choose("选择播放来源",listOf(if(locked==null)"✓ 跟随播放" else "跟随播放")+list){which->
            locked=snapshot.getOrNull(which-1)?.session?.sessionToken
            refresh()
        }
    }
    fun openApp(){
        if(pad.store.sandbox)return
        val c=active?:return
        if(runCatching{c.sessionActivity?.send()!=null}.getOrDefault(false))return
        context.packageManager.getLaunchIntentForPackage(c.packageName)?.let(pad::launch)?:pad.toast("无法打开音乐应用")
    }
    fun supports(key:MediaKey):Boolean{
        if(pad.store.sandbox)return true
        val st=state?:return false
        val flag=when(key){
            MediaKey.Previous->PlaybackState.ACTION_SKIP_TO_PREVIOUS
            MediaKey.Next->PlaybackState.ACTION_SKIP_TO_NEXT
            MediaKey.Seek->PlaybackState.ACTION_SEEK_TO
            MediaKey.Toggle->PlaybackState.ACTION_PLAY_PAUSE or
                if(deck.running||deck.pending)PlaybackState.ACTION_PAUSE else PlaybackState.ACTION_PLAY
        }
        return st.actions and flag!=0L
    }
    fun send(key:MediaKey,at:Long=0):Boolean {
        if(pad.store.sandbox)return true
        val c=active?:return false
        if(!supports(key)){pad.toast("当前应用没有开放这个操作");return false}
        return runCatching{
            val tc=c.transportControls
            when(key){
                MediaKey.Previous->tc.skipToPrevious()
                MediaKey.Next->tc.skipToNext()
                MediaKey.Toggle->if(deck.running||deck.pending)tc.pause() else tc.play()
                MediaKey.Seek->tc.seekTo(at)
            }
            true
        }.getOrElse{pad.toast("播放器暂时没有响应");schedule(true);false}
    }
}
