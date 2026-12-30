package dev.goldpulse

import android.content.Intent
import android.media.session.PlaybackState
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import kotlin.math.*

internal enum class PlayerLook { Sleeve, Vinyl, Poster }

internal class PlayerDesk(val pad:Pad) {
    private val v=pad.v
    private val d=pad.d
    val remote=pad.id==26
    val bridge by lazy{SessionBridge(this)}
    val words=LyricBook(pad)
    val demo get()=pad.store.sandbox
    val look get()=PlayerLook.entries[d.n("musicLook",if(remote)0 else 1).coerceIn(0,2)]
    var settings by mutableStateOf(false)
    var details by mutableStateOf(false)
    val reading get()=d.b("lyricsOpen")
    var versions by mutableStateOf(emptyList<WordEdition>())
        private set
    private var applyEdition:((WordEdition)->Unit)?=null
    var sheet by mutableIntStateOf(0)
    var song by mutableStateOf<SongInfo?>(null)
        private set
    private var identity=""
    private var artwork:Job?=null
    private var lastArt:SleeveInput?=null
    var skin by mutableStateOf<AlbumSkin?>(null)
        private set
    var scrubbing by mutableStateOf<Float?>(null)
        private set
    private var titleRows:Pair<String,SongLayout>?=null
    private var captionRows:Pair<String,SongLayout>?=null
    fun displayName(s:String)=titleRows?.takeIf{it.first==s}?.second ?:
        splitSongLine(s,214f,23f,715,2,19.5f).also{titleRows=s to it}
    fun displayCaption(s:String)=captionRows?.takeIf{it.first==s}?.second ?:
        splitSongLine(s,211f,18f,625,2,16f).also{captionRows=s to it}
    var serial=0
        private set
    private var provisional:Long?=null
    private var expectUntil=0L
    private var transientTill=0L
    private var arrival=0L
    internal fun animateIn(at:Long=System.currentTimeMillis()){
        arrival=at
        transientTill=SystemClock.elapsedRealtime()+685
        pad.wake.trySend(Unit)
    }
    fun revealed(now:Long):Float{
        val ms=now-arrival
        if(ms !in -2000L..650L)return 1f
        val t=max(ms,0L)/650f
        return t*t*(3f-2f*t)
    }
    private var foreground=false
    val granted get()=!remote||demo||bridge.permission||bridge.choices.isNotEmpty()
    val source get()=when{
        demo->if(remote)"示例音轨" else "本地音乐"
        !remote->"本地音乐"
        else->bridge.application.ifBlank{"音乐播放器"}
    }
    val running get()=if(!remote||demo)v.b("playing") else bridge.state?.state==PlaybackState.STATE_PLAYING
    val pending get()=if(remote&&!demo)bridge.state?.state in listOf(
        PlaybackState.STATE_CONNECTING,PlaybackState.STATE_BUFFERING) else v.b("preparing")
    val length get()=if(!remote)v.l("len").coerceAtLeast(0L) else song?.length?:0L
    val canSeek get()=length>0 && (demo||!remote||bridge.supports(MediaKey.Seek))
    val inLyrics get()=reading&&song!=null
    val inSettings get()=settings||details
    val canDrag get()=canSeek&&!inSettings&&versions.isEmpty()
    val hasCover get()=skin?.image!=null
    val loaded get()=song!=null
    // Wall time may be changed by the OS. Playback uses elapsedRealtime only.
    fun position(now:Long=SystemClock.elapsedRealtime()):Long {
        val total=length
        if(total>0)scrubbing?.let{return (total*it.toDouble()).roundToLong()}
        if(!remote||demo)return v.l("pos").coerceIn(0L,if(total>0)total else Long.MAX_VALUE)
        val s=bridge.state?:return 0L
        if(now<expectUntil)provisional?.let{return it}
        return playhead(s.position,s.lastPositionUpdateTime,s.playbackSpeed,running,total,now)
    }
    fun onProgress(){
        val value=provisional
        if(value!=null&&abs((bridge.state?.position?:0)-value)<1600)expectUntil=0
        pad.wake.trySend(Unit)
    }

    fun begin(){
        if(demo)return
        foreground=true
        pad.pause=::pause
        pad.release=::close
        if(remote)bridge.start() else{
            pad.album(d.s("track"))
            words.checkSettings()
        }
    }
    private fun pause(){
        foreground=false
        cancelSeek()
        if(remote){
            bridge.stop()
            artwork?.cancel()
        }else pad.music.pause()
        words.pause()
    }
    private fun close(){
        if(foreground)pause()
        if(!remote)pad.music.stop()
        clear()
    }
    fun clear(){
        serial++
        titleRows=null;captionRows=null
        identity="";lastArt=null
        provisional=null;expectUntil=0L
        scrubbing=null;settings=false;details=false;versions=emptyList();applyEdition=null
        artwork?.cancel();words.clear()
        skin=null;song=null
    }
    fun receive(incoming:SongSignal) {
        val info=incoming.info
        val key=incoming.app+'\u0000'+incoming.id
        val changed=info!=song||identity!=key
        if(changed){
            clear()
            identity=key
            song=info
            words.update(info,incoming.text,incoming.music,key)
        }else {
            if(incoming.text!=null)words.receive(incoming.text)
            words.checkSettings()
        }
        val art=incoming.cover
        if(changed||art!=lastArt||skin==null){
            lastArt=art
            artwork?.cancel()
            val number=serial
            artwork=pad.scope.launch {
                val prepared=withContext(Dispatchers.IO){AlbumSkin.from(pad.app,art,info)}
                if(isActive&&number==serial){
                    val first=skin==null||(!hasCover&&prepared.image!=null)
                    skin=prepared
                    if(first)animateIn()
                }
            }
        }
    }
    fun local(info:SongInfo,sleeve:AlbumSkin,songUri:String,tags:String?){
        if(song!=info || songUri!=identity){
            clear()
            identity=songUri;song=info
            words.update(info,tags,info.artist.isNotBlank(),songUri)
        }
        if(skin==null)animateIn()
        skin=sleeve
    }
    fun liveWords(raw:String){if(song!=null)words.receive(raw)}
    fun sample(){
        check(demo)
        val info=SongInfo("岛上的夏天","海岸线乐队","落日航行",252000)
        song=info
        skin=AlbumSkin.example(pad.app)
        v.set("mock" to true,"len" to info.duration,"pos" to 98340,"playing" to true)
        words.sample(info,
            "[00:02.00]\n[01:18.00]窗外是橙色的海\n[01:24.00]风吹过旧唱片\n[01:30.40]沿着潮声慢慢走\n"+
            "[01:36.50]<01:36.50>把<01:36.93>晚霞<01:37.98>收进<01:39.00>口袋\n[01:42.00]等海风吹过站台\n"+
            "[01:47.00]帆影越过无人岛\n[01:51.20]夏天还不肯离开")
    }
    fun tick():Long{
        if(demo)return 1500L
        if(remote)bridge.maintain(SystemClock.elapsedRealtime()) else pad.music.tick()
        words.checkSettings()
        val lite=inSettings||versions.isNotEmpty()||pad.pick!=null||pad.question!=null
        return when{
            !lite && (scrubbing!=null||SystemClock.elapsedRealtime()<transientTill)->40L
            !lite && running && loaded->if(inLyrics)52L else if(look==PlayerLook.Poster)100L else 42L
            !demo && remote && (!granted||!loaded)->1250L
            else->1500L
        }
    }
    fun showVersions(list:List<WordEdition>,pick:(WordEdition)->Unit){
        applyEdition=pick;versions=list;sheet=0
    }
    fun select(index:Int){
        if(index>=0)versions.getOrNull(index)?.let{applyEdition?.invoke(it)}
        applyEdition=null;versions=emptyList()
    }
    fun setLook(style:PlayerLook){
        if(look!=style)animateIn()
        if(style==PlayerLook.Poster&&look!=style)d.set("underPoster" to look.ordinal)
        d.set("musicLook" to style.ordinal)
        lyrics(false);settings=false
    }
    fun closePoster(){setLook(PlayerLook.entries[d.n("underPoster",if(remote)0 else 1).coerceIn(0,1)])}
    fun lyrics(show:Boolean=!reading){
        if(reading!=show)d.set("lyricsOpen" to show)
        words.follow()
    }
    fun choose(){
        if(demo)return
        val uri=d.s("track")
        pad.selectFile("audio/*"){u->
            pad.music.stop(false)
            if(uri.isNotBlank()&&uri!=u.toString())runCatching{
                pad.app.contentResolver.releasePersistableUriPermission(Uri.parse(uri),Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            clear()
            d.set("track" to u.toString(),"name" to pad.context.fileName(u),"position" to 0)
            v.set("pos" to 0,"len" to 0,"title" to null,"artist" to null)
            pad.album(u.toString())
        }
    }
    fun startAction(){
        if(demo)return
        if(!remote)choose()
        else if(granted)bridge.refresh()
        else pad.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }
    fun command(key:MediaKey){
        if(demo){
            if(key==MediaKey.Toggle)v.toggle("playing")
            return
        }
        if(remote){bridge.send(key);return}
        val uri=d.s("track")
        when{
            key==MediaKey.Next || uri.isBlank()->choose()
            key==MediaKey.Previous->seek(0L)
            running||pending->pad.music.pause()
            else->pad.music.start(uri)
        }
    }
    fun preview(fraction:Float){
        if(canDrag&&fraction.isFinite()){
            scrubbing=fraction.coerceIn(0f,1f)
            pad.wake.trySend(Unit)
        }
    }
    fun cancelSeek(){scrubbing=null}
    fun seek(ms:Long){
        cancelSeek()
        if(!canSeek){pad.toast("播放来源未开放进度调整");return}
        val at=ms.coerceIn(0,length)
        if(demo)v.set("pos" to at)
        else if(remote){
            if(bridge.send(MediaKey.Seek,at)){
                provisional=at
                expectUntil=SystemClock.elapsedRealtime()+900
                transientTill=expectUntil+90
            }
        }else pad.music.seek(at.toFloat()/length)
        words.follow();pad.wake.trySend(Unit)
    }
    fun jump(line:Int){
        val book=words.page?:return
        val row=book.lines.getOrNull(line)?:return
        if(book.timed&&row.at>=0&&canSeek)seek(row.at-words.adjustment)
        else words.browse(line)
    }
}
