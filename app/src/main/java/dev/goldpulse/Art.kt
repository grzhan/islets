package dev.goldpulse

import android.graphics.*
import java.time.*
import java.util.Locale
import kotlin.math.*

internal fun col(hex:String)=Color.parseColor("#$hex")
internal val center=Paint.Align.CENTER
internal val right=Paint.Align.RIGHT
internal fun two(n:Int)=n.toString().padStart(2,'0')
internal fun weekday(d:LocalDate)="周"+"一二三四五六日"[d.dayOfWeek.value-1]
internal fun moneyText(v:Double)=String.format(Locale.US,"%,.2f",v)
internal data class Hit(val key:String,val label:String,val x:Int,val y:Int,val w:Int,val h:Int)

internal open class Art(val w:Int,val h:Int,val colors:Palette,record:Boolean=false) {
    // Animated widgets record display lists so a redraw doesn't allocate a 2x bitmap.
    private val raster=if(record)null else Bitmap.createBitmap(w*2,h*2,Bitmap.Config.ARGB_8888)
    val bmp get()=checkNotNull(raster)
    val picture=if(record) Picture() else null
    val g=picture?.beginRecording(w,h) ?: Canvas(bmp).apply { scale(2f,2f) }
    val targets=mutableListOf<Hit>()
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val face=Typeface.create("sans-serif",Typeface.NORMAL)
    fun hit(key:String,label:String,x:Int,y:Int,w:Int,h:Int) { targets.add(Hit(key,label,x,y,w,h)) }
    fun paint(c:Int,s:Float=0f,shader:Shader?=null) {
        p.shader=shader; p.color=c; p.strokeWidth=s; p.strokeCap=Paint.Cap.ROUND
        p.style=if(s>0f) Paint.Style.STROKE else Paint.Style.FILL
    }
    fun text(v:String,x:Float,y:Float,size:Float,c:Int=colors.primaryText,weight:Int=550,a:Paint.Align=Paint.Align.LEFT,spacing:Float=0f) {
        paint(c); p.typeface=Typeface.create(face,weight,false); p.textSize=size
        p.textAlign=a; p.letterSpacing=spacing
        g.drawText(v,x,y,p)
    }
    fun dot(x:Float,y:Float,r:Float,c:Int,s:Float=0f) {
        paint(c,s); g.drawCircle(x,y,r,p)
    }
    fun arc(x:Float,y:Float,r:Float,start:Float,angle:Float,c:Int,s:Float) {
        paint(c,s); g.drawArc(x-r,y-r,x+r,y+r,start,angle,false,p)
    }
    fun rect(x:Float,y:Float,w:Float,h:Float,r:Float,c:Int,s:Float=0f) {
        paint(c,s); g.drawRoundRect(x,y,x+w,y+h,r,r,p)
    }
    fun tint(x:Float,y:Float,w:Float,h:Float,r:Float,a:Int,b:Int) {
        paint(Color.WHITE,shader=LinearGradient(x,y,x+w*.55f,y+h,a,b,Shader.TileMode.CLAMP))
        g.drawRoundRect(x,y,x+w,y+h,r,r,p)
    }
    fun line(x:Float,y:Float,xx:Float,yy:Float,c:Int,s:Float=1f) {
        paint(c,s);g.drawLine(x,y,xx,yy,p)
    }
    fun poly(c:Int,vararg pts:Float) {
        val path=Path().apply { moveTo(pts[0],pts[1]);for(i in 2 until pts.size step 2) lineTo(pts[i],pts[i+1]);close() }
        paint(c);g.drawPath(path,p)
    }
    fun glow(x:Float,y:Float,r:Float,c:Int) {
        paint(Color.WHITE,shader=RadialGradient(x,y,r,c,c and 0xffffff,Shader.TileMode.CLAMP))
        g.drawCircle(x,y,r,p)
    }
    fun clip(x:Float,y:Float,w:Float,h:Float,r:Float) {
        g.save();g.clipPath(Path().apply { addRoundRect(x,y,x+w,y+h,r,r,Path.Direction.CW) })
    }
    fun base(a:Int,b:Int) {
        clip(0f,0f,w.toFloat(),h.toFloat(),34f)
        tint(0f,0f,w.toFloat(),h.toFloat(),0f,a,b)
    }
    // Only the hub gets PICO's window material. An added tint bounds contrast over passthrough.
    fun hubSurface() {
        base(colors.tone("D8DFE0E2","E137393E"),colors.tone("E2CCCED1","E81B1C20"))
        glow(w*.05f,-h*.15f,w*.7f,colors.tone("29FFFFFF","0FFFFFFF"))
    }
    fun panelSurface() {
        base(colors.paper,colors.porcelain)
        glow(w*.12f,0f,w*.6f,colors.tone("34FFFFFF","0FFFFFFF"))
    }
    fun cardSurface(start:Int=colors.paper,end:Int=colors.porcelain) {
        tint(0f,0f,272f,154f,0f,start,end)
    }
    fun frame() {
        g.restore()
        rect(1f,1f,w-2f,h-2f,33f,colors.rim,1.6f)
    }
    fun grid(x:Int,y:Int,night:Boolean=false) {
        dot(x.toFloat(),y.toFloat(),20f,if(night)col("3EFFFFFF") else colors.buttonFill)
        for(i in listOf(-9,1)) for(j in listOf(-9,1))
            rect((x+i).toFloat(),(y+j).toFloat(),8f,8f,2.4f,if(night)colors.skyLight else colors.primaryText)
        hit("hub","组件中心",x-28,y-28,56,56)
    }
    fun arrow(x:Float,y:Float,dir:Int,c:Int) {
        line(x-dir*3,y-7f,x+dir*3,y,c,2.5f); line(x-dir*3,y+7f,x+dir*3,y,c,2.5f)
    }

    fun face(x:Float,y:Float,r:Float,time:ZonedDateTime,large:Boolean) {
        val ink=colors.primaryText
        g.save();g.translate(x,y);g.scale(r/150f,r/150f)
        dot(0f,2f,152f,col("300D141B"))
        paint(Color.WHITE,shader=LinearGradient(-110f,-120f,104f,145f,
            intArrayOf(colors.tone("FFFFFF","969BA3"),colors.tone("A1A6AE","484C53"),colors.tone("F8F9FA","757B85"),colors.tone("828691","464952")),null,Shader.TileMode.CLAMP))
        g.drawCircle(0f,0f,150f,p)
        dot(0f,0f,145f,colors.tone("959AA2","141518"))
        paint(Color.WHITE,shader=RadialGradient(-36f,-56f,210f,colors.tone("FAFBFB","383B42"),colors.tone("DFE2E6","15171A"),Shader.TileMode.CLAMP))
        g.drawCircle(0f,0f,142f,p)
        for(i in 0..59){
            g.save();g.rotate(i*6f)
            line(0f,-132f,0f,if(i%5==0)-122f else -128f,if(i%5==0) ink else colors.tone("818893","8C919A"),if(i%5==0) 3.8f else 1.6f)
            g.restore()
        }
        for(i in 1..12) if(large || i%3==0) {
            val a=PI*i/6
            text("$i",(sin(a)*102).toFloat(),(-cos(a)*102+9).toFloat(),if(large)25f else 31f,ink,620,center)
        }
        if(large) {
            text("浮 岛",0f,-51f,13f,colors.secondaryText,600,center)
        }
        fun hand(angle:Float,len:Float,bottom:Float,c:Int,s:Float) {
            g.save();g.rotate(angle);line(0f,bottom,0f,-len,c,s);g.restore()
        }
        hand(time.hour*30f+time.minute/2f,65f,8f,ink,10f)
        hand(time.minute*6f+time.second/10f,95f,10f,colors.actionInk,7f)
        hand(time.second*6f,117f,28f,col("F37028"),2.6f)
        dot(0f,0f,7f,col("F37028"));dot(0f,0f,3f,ink)
        g.restore()
    }

    fun progress(x:Float,y:Float,r:Float,amount:Float) {
        glow(x,y,r*1.43f,col("16FFAB65"))
        dot(x,y,r,colors.tone("27282C31","2AFFFFFF"),r*.11f)
        for(i in 0..59){
            g.save(); g.rotate(i*6f,x,y)
            line(x,y-r*.83f,x,y-r*(if(i%5==0).76f else .805f),if(i%5==0)colors.tone("AB585D64","B8EDF0F4") else colors.tone("785B6169","77D4D9E3"),r*.012f)
            g.restore()
        }
        if(amount<=0f) return
        paint(Color.WHITE,r*.105f,SweepGradient(x,y,intArrayOf(col("FF994A"),colors.sunFill,col("E45A20"),colors.sunFill,col("FF994A")),null))
        g.drawArc(x-r,y-r,x+r,y+r,-90f,amount*360f,false,p)
        val t=amount*2*PI
        dot(x+sin(t).toFloat()*r,y-cos(t).toFloat()*r,r*.039f,col("FFE5BC"))
    }
}
