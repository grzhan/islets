package dev.goldpulse

import android.app.Notification
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import java.io.File

// Synthetic session, FileProvider and app-private paths only. Never connect to
// a real transport or fetch a catalog entry during the privacy and import test.
internal suspend fun bookChecks(app:IsletsApp,folder:File){
    check(app.packageName=="dev.goldpulse.qa")
    val report=File(folder,"book.txt")
    val store=app.workshop
    val local=Pad(store,spec(77))
    val remote=Pad(store,spec(26))
    val edition=remote.deck.words
    val file=File(File(folder,"media").apply{mkdirs()},"test.lrc")
    val uri=FileProvider.getUriForFile(app,"dev.goldpulse.qa.media",file)
    val track=SongInfo("海岛之外","测试","演示",114320)
    val other=track.copy(title="无歌词示例")
    val raw="[00:01]小镇的星光\n[00:10.80]落在沙滩上"
    val src=MediaSession(app,"inactive import")
    val second=MediaSession(app,"inactive notification")
    suspend fun loaded(book:LyricBook=edition){
        withTimeout(3500){while(book.state==WordsState.Loading)delay(22)}
    }
    try{
        remote.d.set("automaticLyrics" to null,"alignment" to null,"lyricsOpen" to null)
        check(edition.automatic)
        edition.toggle()
        check(!local.deck.words.automatic)
        edition.update(track,null,true,"key")
        loaded()
        check(edition.state==WordsState.Disabled && edition.page==null)
        check(store.songs.lookup(track).choices.isEmpty())
        report.writeText("Opt-out before playback, both widgets and direct provider OK\n")
        edition.update(track,raw,true,"key")
        loaded()
        check(edition.choice?.source=="播放应用")
        val lines="[00:04]<00:04>岸<00:04.50>边\n[00:04]By the shore\n[00:11]灯火和海浪"
        file.writeText(lines)
        checkNotNull(edition.acceptFile(uri)).join()
        check(edition.choice?.source=="已导入" && edition.page?.timed==true)
        check(edition.page?.lines?.first()?.cues?.size==2 && remote.deck.reading)
        check(edition.page?.lines?.first()?.other=="By the shore")
        edition.shift(-500)
        file.writeBytes(ByteArray(2048))
        checkNotNull(edition.acceptFile(uri)).join()
        check(edition.page?.lines?.first()?.text=="岸边")
        edition.update(other,null,true,"other")
        loaded()
        check(edition.page==null && edition.adjustment==0)
        edition.update(track,raw,true,"key")
        loaded()
        check(edition.choice?.source=="已导入" && edition.page?.lines?.first()?.text=="岸边" && edition.adjustment== -500)
        report.appendText("Import, translated and enhanced LRC, malformed input, change and restore, offset OK\n")
        edition.removeFile()
        val confirm=checkNotNull(remote.question).confirm
        remote.question=null
        confirm()
        withTimeout(4000){while(edition.choice?.source!="播放应用")delay(19)}
        check(edition.page?.lines?.first()?.text=="小镇的星光" && file.isFile)
        val b=local.deck.words
        b.update(other,null,false,"local")
        loaded(b)
        check(b.state==WordsState.Disabled)
        edition.toggle()
        b.checkSettings();loaded(b);loaded()
        check(b.state==WordsState.Private && b.automatic && edition.choice?.source=="播放应用")
        b.toggle()
        edition.checkSettings();loaded()
        check(!edition.automatic&&edition.choice?.source=="播放应用")
        report.appendText("Remove imported copy restores embedded text, no metadata no lookup, switches propagate OK\n")
        val cover=checkNotNull(AlbumSkin.example(app).image)
        src.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,track.title).build())
        val marker=Bitmap.createScaledBitmap(cover,196,196,true)
        fun note(session:MediaSession,title:String,visible:Boolean)=Notification.Builder(app,"test").apply{
            setStyle(Notification.MediaStyle().setMediaSession(session.sessionToken))
            setContentTitle(title)
            setLargeIcon(Icon.createWithBitmap(marker))
            setVisibility(if(visible)Notification.VISIBILITY_PUBLIC else Notification.VISIBILITY_SECRET)
            setContentText("not a lyric")
        }.build()
        val card=note(src,track.title,true)
        val matched=nowSignal(src.controller,app,card)
        val bitmap=(card.getLargeIcon()?.loadDrawable(app) as? android.graphics.drawable.BitmapDrawable)?.bitmap
        report.appendText("system icon width="+bitmap?.width+" captured="+matched.cover.bitmap?.width+
            " token="+card.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)+" type="+card.getLargeIcon()?.type+"\n")
        check(bitmap!=null && matched.cover.bitmap?.width==bitmap.width && matched.text==null)
        check(nowSignal(src.controller,app,note(second,track.title,true)).cover.bitmap==null)
        check(nowSignal(src.controller,app,note(src,"旧歌",true)).cover.bitmap==null)
        check(nowSignal(src.controller,app,note(src,track.title,false)).cover.bitmap==null)
        check(!src.isActive && !second.isActive)
        report.appendText("Notification album fallback; mismatched session, stale title, private card, body excluded OK\nPASS")
    }finally{
        src.release();second.release()
        remote.deck.clear();local.deck.clear();local.close();remote.close()
        withContext(Dispatchers.IO){
            file.delete()
            app.getSharedPreferences("workshop",0).edit().remove("w26").remove("w77").commit()
        }
    }
}
