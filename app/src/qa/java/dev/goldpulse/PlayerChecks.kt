package dev.goldpulse

import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.abs

internal fun playerLooks(app:IsletsApp,out:(String,Face)->Unit){
    check(app.packageName.endsWith(".qa"))
    for((mode,palette)in listOf("D" to Palette.Dark,"L" to Palette.Light)){
        val demo=Workshop(app,true)
        val pad=Pad(demo,spec(26))
        try {
            val d=pad.deck
            fun show(key:String)=out("player"+mode+key,Face(pad,1765432100000L,palette).render())
            show("Off")
            d.settings=true
            show("Privacy")
            d.settings=false
            pad.example()
            show("Sleeve")
            d.details=true
            show("Info")
            d.details=false
            d.setLook(PlayerLook.Vinyl)
            show("Vinyl")
            d.setLook(PlayerLook.Poster)
            show("Poster")
            d.lyrics(true)
            show("Words")
            d.words.textSize()
            show("Large")
            d.words.textSize()
            d.settings=true
            show("Settings")
            val current=checkNotNull(d.song)
            d.showVersions(listOf(
                WordEdition(current,"示例音轨",page=d.words.page),
                WordEdition(current.copy(album="港口现场 · 2019"),"LRCLIB",123,page=SongText.parse("歌词示例")),
                WordEdition(current.copy(title="岛上的夏天（新编曲版）",artist="海岸线乐队 / 浮岛"),"网易云音乐",456),
                WordEdition(current.copy(album="城市标本",duration=228000),"示例音轨",instrumental=true)
            )){}
            show("Versions")
            d.select(-1)
            d.settings=false
            d.lyrics(false)
            d.setLook(PlayerLook.Sleeve)
            d.preview(.81f)
            check(abs(d.position()-204120)<10)
            show("Seek")
            d.cancelSeek()
            check(d.position()==98340L)
            d.seek(92000)
            d.jump(d.words.page!!.lines.indexOfFirst{it.text=="把晚霞收进口袋"})
            check(d.position()==96500L)
            d.command(MediaKey.Toggle)
            show("Paused")
            fun mock(color:Int?,label:String,lyrics:String){
                val art=color?.let{Bitmap.createBitmap(360,320,Bitmap.Config.ARGB_8888).apply{eraseColor(it)}}
                val song=SongInfo("A Little Summer Somewhere Along The Coast (Live)","海岸线乐队 / Amber Cove / 游园会","海岸 · 彩排现场",242300L)
                d.local(song,AlbumSkin.make(art,song),label,null)
                d.setLook(PlayerLook.Sleeve)
                d.words.sample(song,lyrics)
                show(label)
                d.details=true;show(label+"Info");d.details=false
                d.lyrics(true)
                show(label+"Words")
                d.words.textSize()
                show(label+"Big")
                d.words.textSize()
            }
            val verse="[01:30]海上的灯塔刚刚亮起来\n[01:36]We fold the fading light into a paper boat and let it sail away\n"+
                "[01:36]我们把最后一缕夕阳折成纸船，送它漂向远方\n[01:42]潮汐在足迹间刻下光的形状"
            d.lyrics(true);d.words.clear();show("NoWords")
            mock(Color.WHITE,"White",verse)
            mock(Color.BLACK,"Black","清晨，我拾起一颗被海浪磨圆的石头，等天色渐亮，海水慢慢退去。\n风吹过桅杆")
            mock(null,"Missing",verse)
            mock(0xffd6ff1b.toInt(),"Neon",verse)
        }finally{pad.close()}
    }
}
