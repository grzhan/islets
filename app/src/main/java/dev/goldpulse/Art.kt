package dev.goldpulse

import android.graphics.*
import java.time.*
import java.util.Locale
import kotlin.math.*

internal fun col(hex:String)=Color.parseColor("#$hex")
// The same semantic colours are used by the spatial windows and their thumbnails.
internal val ice=col("DEEDF8")
internal val dim=col("ACC4D9")
internal val sea=col("85DDEB")
internal val skyBlue=col("92C3FF")
internal val sunrise=col("FFAB72")
internal val coral=col("FF9786")
internal val inkBlue=col("0A2039")
internal val deepSea=col("0B192D")
internal val marine=col("153656")
internal val selectedBlue=col("20588D")
internal val glass=col("1B95C7F4")
internal val edgeBlue=col("46A1CDEB")
internal val goldTint=col("F6CA83")
internal val rising=col("6FDCC1")
internal val falling=col("FF9489")
internal val center=Paint.Align.CENTER
internal val right=Paint.Align.RIGHT
internal fun two(n:Int)=n.toString().padStart(2,'0')
internal fun weekday(d:LocalDate)="周"+"一二三四五六日"[d.dayOfWeek.value-1]
internal fun moneyText(v:Double)=String.format(Locale.US,"%,.2f",v)
internal data class Hit(val key:String,val label:String,val x:Int,val y:Int,val w:Int,val h:Int)

internal class Art(val w:Int,val h:Int) {
    val bmp=Bitmap.createBitmap(w*2,h*2,Bitmap.Config.ARGB_8888)
    val g=Canvas(bmp).apply { scale(2f,2f) }
    val targets=mutableListOf<Hit>()
    private val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val face=Typeface.create("sans-serif",Typeface.NORMAL)
    fun hit(key:String,label:String,x:Int,y:Int,w:Int,h:Int) { targets.add(Hit(key,label,x,y,w,h)) }
    fun paint(c:Int,s:Float=0f,shader:Shader?=null) {
        p.shader=shader; p.color=c; p.strokeWidth=s; p.strokeCap=Paint.Cap.ROUND
        p.style=if(s>0f) Paint.Style.STROKE else Paint.Style.FILL
    }
    fun text(v:String,x:Float,y:Float,size:Float,c:Int=ice,weight:Int=550,a:Paint.Align=Paint.Align.LEFT,spacing:Float=0f) {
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
    fun oceanBase() {
        base(marine,deepSea)
        glow(w*.09f,-h*.10f,w*.56f,col("255BCFDC"))
        glow(w*.95f,h*.98f,w*.53f,col("20296FE9"))
    }
    // A low contrast echo of the crest in the launcher. Scale to the available illustration area.
    fun tide(width:Float,height:Float) {
        g.save()
        g.clipRect(0f,0f,width,height)
        g.scale(width/272f,height/154f)
        val ridge=Path().apply {
            moveTo(-12f,117f)
            cubicTo(47f,74f,99f,131f,153f,128f)
            cubicTo(205f,125f,229f,86f,286f,97f)
        }
        val shelf=Path(ridge).apply { lineTo(286f,170f);lineTo(-12f,170f);close() }
        paint(Color.WHITE,shader=LinearGradient(0f,95f,0f,154f,col("29358DE4"),col("064DA8FD"),Shader.TileMode.CLAMP))
        g.drawPath(shelf,p)
        paint(col("1F82CBFA"),minOf(1.1f,168f/height));g.drawPath(ridge,p)
        val swell=Path().apply {
            moveTo(-6f,148f)
            cubicTo(42f,164f,66f,115f,130f,124f)
            cubicTo(193f,133f,219f,166f,286f,126f)
            lineTo(286f,162f);lineTo(-6f,162f);close()
        }
        paint(col("174ECADA"));g.drawPath(swell,p)
        g.restore()
    }
    fun previewSea(start:Int,end:Int=deepSea) {
        tint(0f,0f,272f,154f,0f,start,end)
        tide(272f,154f)
    }
    fun frame() {
        g.restore()
        rect(1f,1f,w-2f,h-2f,33f,edgeBlue,1.6f)
    }
    fun grid(x:Int,y:Int) {
        dot(x.toFloat(),y.toFloat(),20f,col("5D356D99"))
        for(i in listOf(-9,1)) for(j in listOf(-9,1))
            rect((x+i).toFloat(),(y+j).toFloat(),8f,8f,2.4f,ice)
        hit("hub","组件中心",x-28,y-28,56,56)
    }
    fun arrow(x:Float,y:Float,dir:Int,c:Int) {
        line(x-dir*3,y-7f,x+dir*3,y,c,2.5f); line(x-dir*3,y+7f,x+dir*3,y,c,2.5f)
    }

    fun face(x:Float,y:Float,r:Float,time:ZonedDateTime,large:Boolean) {
        val ink=ice
        g.save();g.translate(x,y);g.scale(r/150f,r/150f)
        dot(0f,2f,152f,col("70101B25"))
        paint(Color.WHITE,shader=LinearGradient(-110f,-120f,104f,145f,
            intArrayOf(col("94DDED"),col("3F6588"),col("729AC4"),col("243E66")),null,Shader.TileMode.CLAMP))
        g.drawCircle(0f,0f,150f,p)
        dot(0f,0f,145f,col("122944"))
        paint(Color.WHITE,shader=RadialGradient(-36f,-56f,210f,col("21476D"),col("09192F"),Shader.TileMode.CLAMP))
        g.drawCircle(0f,0f,142f,p)
        for(i in 0..59){
            g.save();g.rotate(i*6f)
            line(0f,-132f,0f,if(i%5==0)-122f else -128f,if(i%5==0) ink else col("7299BB"),if(i%5==0) 3.8f else 1.6f)
            g.restore()
        }
        for(i in 1..12) if(large || i%3==0) {
            val a=PI*i/6
            text("$i",(sin(a)*102).toFloat(),(-cos(a)*102+9).toFloat(),if(large)25f else 31f,ink,620,center)
        }
        if(large) {
            text("浮 岛",0f,-51f,13f,dim,600,center)
        }
        fun hand(angle:Float,len:Float,bottom:Float,c:Int,s:Float) {
            g.save();g.rotate(angle);line(0f,bottom,0f,-len,c,s);g.restore()
        }
        hand(time.hour*30f+time.minute/2f,65f,8f,ink,10f)
        hand(time.minute*6f+time.second/10f,95f,10f,sea,7f)
        hand(time.second*6f,117f,28f,col("FF9155"),2.6f)
        dot(0f,0f,7f,col("FF9155"));dot(0f,0f,3f,ink)
        g.restore()
    }

    fun progress(x:Float,y:Float,r:Float,amount:Float) {
        glow(x,y,r*1.43f,col("225991DE"))
        dot(x,y,r,col("5C527EAE"),r*.11f)
        for(i in 0..59){
            g.save(); g.rotate(i*6f,x,y)
            line(x,y-r*.83f,x,y-r*(if(i%5==0).76f else .805f),if(i%5==0)col("B6A7C9EA") else col("657CA3C9"),r*.012f)
            g.restore()
        }
        if(amount<=0f) return
        paint(Color.WHITE,r*.105f,SweepGradient(x,y,intArrayOf(col("FFD398"),sunrise,col("F7804E"),sunrise,col("FFD398")),null))
        g.drawArc(x-r,y-r,x+r,y+r,-90f,amount*360f,false,p)
        val t=amount*2*PI
        dot(x+sin(t).toFloat()*r,y-cos(t).toFloat()*r,r*.039f,col("FFE5BC"))
    }

    // Layered skyline, drawn in a common 500 by 210 viewport for both card sizes.
    fun skyline(width:Float,height:Float,day:Boolean,wet:Boolean,shanghaiView:Boolean) {
        g.save();g.scale(width/500f,height/210f)
        val sky=if(day) intArrayOf(col("155089"),col("1979B6"),col("72C9D4"))
            else intArrayOf(col("102042"),col("1F4575"),col("586589"))
        paint(Color.WHITE,shader=LinearGradient(0f,0f,0f,210f,sky,null,Shader.TileMode.CLAMP))
        g.drawRect(0f,0f,500f,210f,p)
        if(!day) for(i in 1..49) dot((245+i*89%255).toFloat(),(3+i*59%135).toFloat(),if(i%5==0)1.3f else .68f,col("BBE4F5FF"))
        glow(352f,79f,112f,if(day)col("6DFFAC52") else col("487BC9FF"))
        dot(352f,79f,27f,if(day)col("FFD09A") else col("C9EBFC"))
        if(!day) dot(364f,69f,24f,col("2A5586"))
        if(wet) for(i in 0..17) {
            val x=224f+(i*39%273);val y=44f+(i*27%97)
            line(x,y,x-5,y+9,col("60CAEBFF"),1.6f)
        }
        for(i in 0..4) {
            val y=101f+i*8
            line(242f+17*i,y,336f+i*19,y,col("20FBE8FA"),4.2f)
        }
        for(layer in 0..1) for(i in 0..34) {
            val x=i*15f-6f
            val ht=12f+(i*43%36)*(if(i<15).32f else 1f)+17*(1-layer)
            rect(x,210f-ht,17f,ht,1f,if(layer==0)col("60445A8A") else col("FF142F53"))
            if(layer==1) for(k in 0..2) line(x+3,215f-ht+k*5,x+8,215f-ht+k*5,col("80FADAB5"),1.4f)
        }
        if(shanghaiView){
        val deep=col("17264C"); val edge=col("7192C2")
        poly(deep,384f,210f,389f,106f,413f,96f,419f,210f)
        poly(edge,389f,106f,413f,96f,413f,100f,389f,112f)
        for(i in 0..12) line(391f,120f+i*6,410f,114f+i*6,col("804E73B5"),1.3f)
        poly(deep,426f,210f,429f,75f,445f,65f,457f,210f)
        poly(edge,429f,75f,445f,65f,438f,142f,429f,199f)
        line(445f,65f,457f,210f,col("81F4E1CE"),1.5f)
        for(i in 0..2) line(290f+16f*i,208f,306f,141f,deep,5f)
        line(306f,58f,306f,190f,deep,4f)
        line(306f,51f,306f,88f,col("FFB899"),1.3f)
        for((cy,r) in listOf(90f to 5f,117f to 11f,153f to 17f)){
            dot(306f,cy,r,deep);arc(306f,cy,r-2,195f,125f,sunrise,2.6f)
            line(306f-r,cy,306f+r,cy,col("D37756"),2f)
        }
        } else {
            for(i in 0..7) {
                val x=254f+i*31f
                val y=112f+i*23%47
                rect(x,y,26f,210f-y,1f,col("142249"))
                line(x+16f,y-12,x+16f,y,col("193050"),2f)
                for(j in 0..5) line(x+4,y+5+j*7,x+15,y+5+j*7,col("6686D8FF"),2f)
            }
        }
        for(i in 0..9) line(248f+23*i,205f,256f+23*i,205f,col("EDFFC079"),2.2f)
        // The left-hand weather readout remains legible even on a clear day.
        val veil=if(day)col("96082042") else col("58081B39")
        paint(Color.WHITE,shader=LinearGradient(0f,0f,371f,0f,
            intArrayOf(veil,veil,col("00082042")),floatArrayOf(0f,.72f,1f),Shader.TileMode.CLAMP))
        g.drawRect(0f,0f,500f,210f,p)
        g.restore()
    }
}
