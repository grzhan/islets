package dev.goldpulse

import android.app.Instrumentation
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import kotlinx.coroutines.*
import java.io.File

// Read-only integration QA. No player commands, user content, identifiers,
// artwork, song names or lyric text are saved. No persistent privilege change.
internal suspend fun Instrumentation.sessionFields(app:IsletsApp,folder:File){
    check(app.packageName=="dev.goldpulse.qa")
    val report=File(folder,"lookup.txt")
    report.writeText("No active media session")
    val session=withContext(Dispatchers.IO){
        val automation=uiAutomation
        automation.adoptShellPermissionIdentity("android.permission.MEDIA_CONTENT_CONTROL")
        try{
            val sessions=app.getSystemService(MediaSessionManager::class.java).getActiveSessions(null)
            sessions.firstOrNull{it.playbackState?.state==PlaybackState.STATE_PLAYING}?:sessions.firstOrNull()
        }finally{automation.dropShellPermissionIdentity()}
    }?:return
    // Isolate from the synthetic, explicitly offline transport test.
    val store=Workshop(app)
    store.record(26).set("automaticLyrics" to null,"lyricsOpen" to null)
    val pad=Pad(store,spec(26))
    val deck=pad.deck
    try{
        val signal=nowSignal(session,app)
        val start=SystemClock.elapsedRealtime()
        deck.bridge.attach(listOf(session))
        withTimeout(36000){
            while(deck.skin==null || deck.words.state==WordsState.Loading)delay(54)
        }
        val page=deck.words.page
        val image=deck.skin?.image
        val board=Bitmap.createBitmap(960,720,Bitmap.Config.ARGB_8888)
        try{
            val canvas=Canvas(board)
            canvas.scale(2f,2f)
            for(palette in listOf(Palette.Light,Palette.Dark)){
                for(open in listOf(false,true)){
                    deck.lyrics(open)
                    val picture=checkNotNull(Face(pad,System.currentTimeMillis(),palette).render().picture)
                    canvas.drawPicture(picture)
                    check(board.getPixel(250,216)!=0)
                }
            }
        }finally{board.recycle()}
        report.writeText("source=${session.packageName} state=${session.playbackState?.state} actions=${deck.bridge.state?.actions} "+
            "art=${image?.width}x${image?.height} native=${signal.text!=null} music=${signal.music} "+
            "kind=${session.playbackInfo?.audioAttributes?.contentType} searchable=${signal.info.searchable} "+
            "match=${deck.words.choice?.source} status=${deck.words.state} elapsed=${SystemClock.elapsedRealtime()-start} "+
            "lines=${page?.lines?.size} time=${page?.timed} dual=${page?.lines?.count{it.other.isNotEmpty()}} "+
            "hit=${page?.indexAt(deck.position())} drawn=4")
        if(deck.words.state==WordsState.Missing && deck.words.automatic && signal.music && signal.info.searchable){
            val info=signal.info
            val versions=store.songs.lookup(info,full=true)
            report.appendText(" cjk=${info.eastAsian} full=${versions.best?.source} related=${versions.choices.size}")
            for(item in versions.choices.take(6)){
                val b=item.song
                val exact=SongMatch.fold(SongMatch.base(info.title))==SongMatch.fold(SongMatch.base(b.title))
                val singer=SongMatch.fold(info.artist)==SongMatch.fold(b.artist)
                val album=info.album.isNotBlank()&&SongMatch.fold(info.album)==SongMatch.fold(b.album)
                val error=kotlin.math.abs(info.length-b.length)
                val bucket=when{error<1400->1;error<5600->5;error<10500->10;else->20}
                report.appendText(" [${item.source} t=$exact a=$singer lp=$album gap=$bucket rank=${SongMatch.score(info,b)}]")
            }
        }
    }finally{
        deck.bridge.stop();deck.clear();pad.close()
        pad.d.set("lyricsOpen" to null)
        app.getSharedPreferences("workshop",0).edit().commit()
    }
}
