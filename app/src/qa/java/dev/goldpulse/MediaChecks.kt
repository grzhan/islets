package dev.goldpulse

import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

// Only open two files created by this test. The 8-second WAV contains digital silence.
internal suspend fun mediaChecks(app:IsletsApp,folder:File) {
    check(app.packageName=="dev.goldpulse.qa")
    val dir=File(folder,"media").apply{mkdirs()}
    val wave=File(dir,"silence.wav")
    val photo=File(dir,"photo.jpg")
    val album=Pad(app.workshop,spec(77))
    val frame=Pad(app.workshop,spec(71))
    withContext(Dispatchers.IO) {
        val size=8*16000*2
        val bytes=ByteBuffer.allocate(44+size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray());putInt(size+36);put("WAVEfmt ".toByteArray());putInt(16)
            putShort(1);putShort(1);putInt(16000);putInt(32000);putShort(2);putShort(16)
            put("data".toByteArray());putInt(size)
        }
        wave.writeBytes(bytes.array())
        app.assets.open("met/10154.jpg").use{src->photo.outputStream().use{src.copyTo(it)}}
    }
    fun uri(file:File)=FileProvider.getUriForFile(app,"dev.goldpulse.qa.media",file).toString()
    try {
        val test=uri(photo)
        frame.d.set("files" to listOf(test,test),"photo" to 0,"every" to 10,"locked" to false)
        frame.onVisible()
        frame.imageJob?.join()
        check(checkNotNull(frame.photo).width>32)
        frame.advance(System.currentTimeMillis()+12000L)
        frame.imageJob?.join()
        check(frame.d.n("photo")==1 && frame.photo!=null)
        frame.d.set("locked" to true)
        frame.advance(System.currentTimeMillis()+15000L)
        check(frame.d.n("photo")==1)
        album.d.set("track" to uri(wave),"position" to 0)
        album.onVisible()
        album.imageJob?.join()
        check(album.v.n("len") in 7900..8100)
        album.music.start(uri(wave))
        withTimeout(6000) {while(!album.v.b("playing")){check(album.notice==""){album.notice};delay(50)}}
        delay(350)
        album.music.tick()
        check(album.v.n("pos")>0)
        album.music.seek(0.5f);delay(550);album.music.pause()
        check(!album.v.b("playing") && abs(album.d.n("position")-4000)<1400){"seek=${album.d.n("position")}"}
        album.music.start(uri(wave));delay(250);check(album.v.b("playing"))
        album.music.stop()
    }finally {
        album.close();frame.close()
        frame.d.set("files" to null,"photo" to null,"locked" to null,"every" to null)
        album.d.set("track" to null,"position" to null)
        // Instrumentation.finish ends this process immediately, before pending apply() writes can drain.
        withContext(Dispatchers.IO){
            check(app.getSharedPreferences("workshop",0).edit().remove("w71").remove("w77").commit())
            wave.delete();photo.delete()
        }
    }
}
