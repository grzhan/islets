package dev.goldpulse

import android.graphics.*
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

private fun color(s:String)=Color.parseColor("#$s")
private fun formatPrice(x:Double)=String.format(Locale.US,"%,.2f",x)
private fun fmtTime(t:Long,fmt:String)=Instant.ofEpochSecond(t).atZone(shanghai)
    .format(DateTimeFormatter.ofPattern(fmt,Locale.US))

internal fun drawSpot(colors:Palette,q:Spot?,history:List<Bar>,span:Span,stale:Boolean):Bitmap {
    val b=Bitmap.createBitmap(1280,840,Bitmap.Config.ARGB_8888)
    val g=Canvas(b); g.scale(2f,2f)
    val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    val base=Typeface.create("sans-serif",Typeface.NORMAL)
    val mid=Paint.Align.CENTER; val right=Paint.Align.RIGHT
    fun paint(col:Int,w:Float=0f,sh:Shader?=null) {
        p.shader=sh; p.pathEffect=null; p.color=col; p.strokeWidth=w
        p.style=if(w>0) Paint.Style.STROKE else Paint.Style.FILL
    }
    fun text(s:String,x:Float,y:Float,z:Float,col:Int,weight:Int=500,align:Paint.Align=Paint.Align.LEFT,space:Float=0f):Float {
        paint(col); p.typeface=Typeface.create(base,weight,false); p.textSize=z; p.textAlign=align; p.letterSpacing=space
        g.drawText(s,x,y,p);return p.measureText(s)
    }
    fun box(l:Float,t:Float,r:Float,d:Float,radius:Float,col:Int) {
        paint(col);g.drawRoundRect(l,t,r,d,radius,radius,p)
    }
    fun line(x:Float,y:Float,r:Float,d:Float,col:Int,w:Float=1f) {
        paint(col,w); g.drawLine(x,y,r,d,p)
    }
    fun glow(x:Float,y:Float,r:Float,col:Int) {
        paint(Color.WHITE,sh=RadialGradient(x,y,r,col,col and 0xffffff,Shader.TileMode.CLAMP));g.drawCircle(x,y,r,p)
    }
    fun dot(x:Float,y:Float,r:Float,col:Int){paint(col);g.drawCircle(x,y,r,p)}
    g.clipPath(Path().apply{addRoundRect(0f,0f,640f,420f,36f,36f,Path.Direction.CW)})
    paint(Color.WHITE,sh=LinearGradient(0f,0f,540f,420f,colors.paper,colors.porcelain,Shader.TileMode.CLAMP));g.drawPaint(p)
    glow(64f,-25f,320f,colors.tone("4BFFFFFF","0FFFFFFF")); glow(570f,100f,256f,color("18BDDCFF"))
    glow(55f,41f,42f,color("36FF8817"))
    dot(54f,41f,22f,color("EE863E"))
    g.save(); g.rotate(14f,54f,41f)
    text("B",54f,51f,29f,Color.WHITE,870,mid)
    for(x in listOf(49.5f,55f)) {
        line(x,27f,x,32f,Color.WHITE,2.3f);line(x,50f,x,55f,Color.WHITE,2.3f)
    }
    g.restore()
    text("BTC / USD",89f,50f,26f,colors.primaryText,710)
    box(231f,25f,288f,55f,9f,colors.buttonFill)
    text("现货",259.5f,46f,16.5f,colors.blueInk,600,mid)
    box(309f,21f,390f,59f,14f,colors.buttonFill)
    val link=colors.actionInk
    text("组件",340f,46f,17f,link,600,mid)
    line(363f,45f,374f,34f,link,2f);line(364f,34f,374f,34f,link,2f);line(374f,34f,374f,44f,link,2f)
    val title=when {q==null -> "连接行情";stale -> "报价已过期";else -> "实时中间价"}
    val tc=if(stale)colors.warmInk else colors.rising
    val tw=text(title,606f,48f,19f,tc,580,right)
    glow(589f-tw,41f,15f,(tc and 0xffffff) or 0x77000000)
    dot(589f-tw,41f,4.7f,tc)
    if(q==null) {
        text("等待 BTC/USD 现货行情",320f,208f,27f,colors.primaryText,580,mid)
        text("检查头显网络，点右上角重试",320f,251f,18f,colors.secondaryText,450,mid)
    } else {
        val valStr=formatPrice(q.last)
        val change=q.last-(q.open?:q.last)
        val accent=if(change>=0)colors.rising else colors.falling
        val dollars=valStr.substringBefore(".")
        val num=text(dollars,30f,127f,if(dollars.length<=6)72f else 63f,colors.primaryText,610,space=-.029f)
        text("."+valStr.substringAfter("."),32f+num,127f,53f,colors.blueInk,570,space=-.025f)
        val pct=if(q.open==null)"—" else String.format(Locale.US,"%+.2f%%",change*100/q.open)
        box(448f,77f,608f,120f,14f,(accent and 0xffffff) or 0x12000000)
        text(pct,528f,108f,28f,accent,650,mid)
        text(if(q.open==null)"—  /  24h" else String.format(Locale.US,"%+,.2f  /  24h",change),606f,151f,18f,accent,560,right)
        val stamp=fmtTime(q.time,if(stale)"MM/dd HH:mm:ss" else "HH:mm:ss")
        text( "Alpaca  ·  买卖中间价  ·  北京时间 "+stamp,34f,158f,16f,colors.secondaryText)
        val firstBound=if(span==Span.MONTH)rangeStart(q.time,PeriodView.MONTH) else q.time-span.step*span.count
        val data=history.filter{it.t in firstBound..q.time}.takeLast(span.count).toMutableList()
        if(data.size<2 || q.time-data.last().t>span.step*2L){
            text("等待${span.label} K 线",320f,247f,20f,colors.secondaryText,500,mid)
        } else {
            val last=data.last()
            if(q.time>=last.t+span.step) {
                data.add(Bar(q.time-q.time%span.step,q.last,q.last,q.last,q.last,0.0))
                if(data.size>span.count) data.removeAt(0)
            } else data[data.lastIndex]=last.copy(c=q.last,h=max(last.h,q.last),l=min(last.l,q.last))
            val high=data.maxOf{it.h};val low=data.minOf{it.l}
            fun py(v:Double)=178f+89f*((high-v)/max(.01,high-low)).toFloat()
            val maxVol=max(1e-9,data.maxOf{it.v})
            val step=572f/data.size
            val half=(step*.35f).coerceIn(1.1f,5f)
            for (i in 0..3) {
                val y=179f+29f*i
                line(33f,y,607f,y,colors.divider,.9f)
            }
            val lineY=py(q.last)
            paint(colors.tone("80636B75","809BA3AC"),.9f);p.pathEffect=DashPathEffect(floatArrayOf(3f,4f),0f)
            g.drawLine(33f,lineY,607f,lineY,p)
            data.forEachIndexed { i,v ->
                val x=33f+step*(i+.5f)
                val col=if(v.c>=v.o) colors.rising else colors.falling
                val minY=min(py(v.o),py(v.c));val maxY=max(minY+1.5f,max(py(v.c),py(v.o)))
                if(i==data.lastIndex) glow(x,lineY,15f,(col and 0xffffff) or 0x79000000)
                line(x,py(v.h),x,py(v.l),col,1.2f)
                box(x-half,minY,x+half,maxY,0.75f,col)
                val vh=16f*sqrt(v.v/maxVol).toFloat()
                box(x-half,290f-vh,x+half,290f,0.6f,(col and 0xffffff) or 0x77000000)
            }
            for(i in 0..3) {
                val t=if(i==3)q.time else data[(i*data.lastIndex/3f).roundToInt()].t
                val align=when(i){0->Paint.Align.LEFT;3->right;else->mid}
                text(fmtTime(t,if(span==Span.WEEK || span==Span.MONTH)"MM/dd" else "HH:mm"),
                    33f+572f*i/3f,312f,16f,if(i==3)colors.blueInk else colors.secondaryText,500,align)
            }
        }
        line(32f,328f,608f,328f,colors.divider)
        listOf("24h 高" to q.hi,"24h 低" to q.lo).forEachIndexed { i,(name,v) ->
            val x=32f+145f*i
            text(name,x,359f,16f,colors.secondaryText)
            text(v?.let { formatPrice(it) }?:"—",x,389f,21f,colors.primaryText,590)
        }
        box(326f,343f,614f,397f,18f,colors.buttonFill)
        Span.entries.forEachIndexed { i,v ->
            val x=TAB_X+i*TAB_W.toFloat()
            if(span==v) box(x+2.5f,346.5f,x+TAB_W-2.5f,393.5f,14.5f,colors.selectedFill)
            text(v.label,x+TAB_W/2,376f,16.5f,if(span==v)colors.onAccent else colors.secondaryText,600,mid)
        }
    }
    paint(Color.WHITE,1.6f,LinearGradient(0f,0f,600f,420f,colors.tone("C4FFFFFF","47FFFFFF"),colors.rim,Shader.TileMode.CLAMP))
    g.drawRoundRect(1f,1f,639f,419f,36f,36f,p)
    return b
}
