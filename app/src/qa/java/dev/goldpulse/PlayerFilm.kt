package dev.goldpulse

import android.graphics.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.*

// Render frames with the app's actual card display list. Only the in-memory
// sample and the deterministic playhead are used. Never mirror a real screen.
internal suspend fun playerFilm(app:IsletsApp,folder:File){
    check(app.packageName=="dev.goldpulse.qa")
    val pad=Pad(Workshop(app,true),spec(26))
    val dest=File(folder,"film").apply{mkdirs()}
    val deck=pad.deck
    val clock=1765432100000L
    val bitmap=Bitmap.createBitmap(1440,1080,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bitmap).apply{scale(3f,3f)}
    val flash=Paint(Paint.ANTI_ALIAS_FLAG)
    val frameRate=24
    val frames=frameRate*22
    try{
        pad.example()
        val info=checkNotNull(deck.song)
        deck.words.sample(info,"""
            [01:12.40]清晨留了一道光
            [01:17.80]窗外是橙色的海
            [01:20.80]风吹过旧唱片
            [01:24.00]沿着潮声慢慢走
            [01:29.50]走过灯塔的影子
            [01:33.50]等海风吹过站台
            [01:36.50]<01:36.50>把<01:36.97>晚霞<01:38.05>收进<01:39.20>口袋
            [01:40.00]我们向着海的另一边
            [01:40.00]We turn towards the farther shore
            [01:42.70]帆影越过无人岛
            [01:42.70]A sail slips past an empty island
            [01:45.90]夏天还不肯离开
            [01:49.40]窗外是橙色的海
            [01:53.00]小岛的灯刚刚亮起
        """.trimIndent())
        fun look(value:PlayerLook,t:Long){
            deck.setLook(value)
            deck.animateIn(clock+t)
        }
        val touches=listOf(4000 to (321f to 33f),9000 to (49f to 310f),
            15833 to (49f to 310f),16417 to (321f to 33f),19250 to (321f to 33f))
        for(n in 0 until frames){
            val ms=(n*1000.0/frameRate).roundToLong()
            val current=clock+ms
            val fraction=((ms-6500f)/1500f).coerceIn(0f,1f)
            val scrub=fraction*fraction*(3f-2f*fraction)
            val pos=if(ms<8000)78000+ms else 95450+ms-8000
            pad.v.set("pos" to pos)
            when(n){
                0->look(PlayerLook.Sleeve,ms)
                96->look(PlayerLook.Vinyl,ms)
                192->deck.seek(95450L)
                216->deck.lyrics(true)
                380->deck.lyrics(false)
                394->look(PlayerLook.Poster,ms)
                462->look(PlayerLook.Sleeve,ms)
            }
            val finger=(84500f+10950f*scrub)/info.length
            if(ms in 6500L until 8000L)deck.preview(finger)
            val palette=if(ms<19250L)Palette.Dark else Palette.Light
            val f=Face(pad,current,palette).render()
            bitmap.eraseColor(if(palette.dark)col("15161A")else col("DFE1E6"))
            canvas.drawPicture(checkNotNull(f.picture))
            fun ring(x:Float,y:Float,t:Float){
                flash.style=Paint.Style.FILL
                flash.color=fade(Color.WHITE,(55f*(1-t)).toInt())
                canvas.drawCircle(x,y,9f+16f*t,flash)
                flash.style=Paint.Style.STROKE
                flash.strokeWidth=1.65f
                flash.color=fade(Color.WHITE,(218f*(1-t)).toInt())
                canvas.drawCircle(x,y,9f+16f*t,flash)
            }
            for((at,p) in touches){
                val phase=(ms-at+66)/420f
                if(phase in 0f..1f)ring(p.first,p.second,phase)
            }
            if(ms in 6500L..8000L)ring(25+430*finger,245f,.31f)
            withContext(Dispatchers.IO){
                File(dest,"frame"+n.toString().padStart(4,'0')+".jpg").outputStream().buffered().use{
                    check(bitmap.compress(Bitmap.CompressFormat.JPEG,96,it))
                }
            }
        }
        File(folder,"film.txt").writeText("frames=$frames fps=$frameRate pixels=1440x1080 synthetic=true")
    }finally{bitmap.recycle();pad.close()}
}
