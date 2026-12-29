package dev.goldpulse

import android.graphics.*
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

private fun c(s:String)=Color.parseColor("#$s")
private fun money(x:Double) = String.format(Locale.US,"%,.2f",x)
private fun signed(x:Double) = String.format(Locale.US,"%+.2f",x)
private fun time(ts:Long,format:String) =
    Instant.ofEpochSecond(ts).atZone(shanghai).format(DateTimeFormatter.ofPattern(format, Locale.US))

const val TAB_X = 326
const val TAB_W = 72

internal fun drawPanel(colors:Palette,q:Quote?, period:PeriodView, offline:Boolean, now:Long,
              history:History?, historyError:Boolean):Bitmap {
    val gold=colors.goldTint
    val up=colors.rising
    val down=colors.falling
    val b = Bitmap.createBitmap(1280,840,Bitmap.Config.ARGB_8888)
    val cv=Canvas(b)
    cv.scale(2f,2f)
    val p=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    val sans=Typeface.create("sans-serif", Typeface.NORMAL)
    fun ink(col:Int, width:Float=0f, shader:Shader?=null) {
        p.shader=shader; p.pathEffect=null; p.color=col
        p.style=if(width>0) Paint.Style.STROKE else Paint.Style.FILL
        p.strokeWidth=width
    }
    fun txt(s:String,x:Float,y:Float,sz:Float,col:Int,weight:Int=450,
            align:Paint.Align=Paint.Align.LEFT,spacing:Float=0f):Float {
        ink(col); p.textAlign=align; p.textSize=sz; p.letterSpacing=spacing
        p.typeface=Typeface.create(sans,weight,false)
        cv.drawText(s,x,y,p)
        return p.measureText(s)
    }
    fun rect(x:Float,y:Float,r:Float,d:Float,rad:Float,col:Int,w:Float=0f) {
        ink(col,w); cv.drawRoundRect(x,y,r,d,rad,rad,p)
    }
    fun line(x:Float,y:Float,x2:Float,y2:Float,col:Int,w:Float=1f) {
        ink(col,w); cv.drawLine(x,y,x2,y2,p)
    }
    fun halo(x:Float,y:Float,r:Float,col:Int) {
        ink(Color.WHITE,shader=RadialGradient(x,y,r,col,col and 0xffffff,Shader.TileMode.CLAMP))
        cv.drawCircle(x,y,r,p)
    }
    fun poly(col:Int,vararg a:Float) {
        val path=Path(); path.moveTo(a[0],a[1])
        for(i in 2 until a.size step 2) path.lineTo(a[i],a[i+1])
        path.close(); ink(col); cv.drawPath(path,p)
    }
    val right=Paint.Align.RIGHT
    val center=Paint.Align.CENTER
    cv.clipPath(Path().apply {addRoundRect(0f,0f,640f,420f,36f,36f,Path.Direction.CW)})
    ink(Color.WHITE,shader=LinearGradient(0f,0f,180f,420f,colors.paper,colors.porcelain,Shader.TileMode.CLAMP))
    cv.drawPaint(p)
    halo(90f,-60f,363f,c("1EE5AB65"))
    halo(610f,122f,295f,colors.tone("35FFFFFF","09FFFFFF"))
    // Gold remains the chart accent. Navigation uses the shared action color.
    val x=53f
    halo(x,41f,42f,c("28F6B325"))
    for (k in 0..1) {
        val y=if(k==0) 46f else 34f
        poly(if(k==0) c("E5A53C") else c("FFE4A2"),x-21,y,x,y-11,x+21,y,x,y+11)
        poly(c("FFBC44"),x-21,y,x,y+11,x,y+16,x-21,y+5)
        poly(c("B67619"),x,y+11,x+21,y,x+21,y+5,x,y+16)
        if(k==0) {
            line(x-21,y-2,x,y+9,c("FF352B1D"),2.8f)
            line(x,y+9,x+21,y-2,c("FF352B1D"),2.8f)
        }
    }
    txt("COMEX 黄金",87f,50f,25f,colors.primaryText,660)
    rect(246f,25f,294f,54f,9f,c("24F0BD58"))
    txt("GC",270f,46f,17f,gold,680,center,.04f)
    rect(309f,21f,390f,59f,14f,colors.buttonFill)
    txt("组件",340f,46f,17f,colors.actionInk,640,center)
    line(363f,45f,374f,34f,colors.actionInk,2f)
    line(364f,34f,374f,34f,colors.actionInk,2f)
    line(374f,34f,374f,44f,colors.actionInk,2f)
    val age = if(q!=null) max(0L,now-q.time) else 0L
    val old=age>1200
    val status=when {
        offline -> if(q==null) "网络异常" else "离线 · 上次报价"
        q==null -> "正在连接"
        old -> "暂无新报价"
        else -> "延迟约 ${max(1, (age+30)/60)} 分钟"
    }
    val tint=if(offline) down else gold
    val sw=txt(status,570f,47f,18f,tint,510,right)
    val cx=570f-sw-20f
    ink(tint,1.6f); cv.drawCircle(cx,40f,8.5f,p)
    p.strokeCap=Paint.Cap.ROUND
    line(cx,35f,cx,40f,tint,1.6f); line(cx,40f,cx+3.5f,42f,tint,1.6f)
    ink(colors.secondaryText,2f); cv.drawArc(587f,31f,605f,49f,-40f,285f,false,p)
    poly(colors.secondaryText,605f,29f,605f,37f,597f,36f)
    if(q==null) {
        txt(if(offline) "暂时无法获取黄金期货报价" else "正在获取 COMEX 行情",320f,210f,27f,colors.primaryText,600,center)
        txt(if(offline) "轻点重试 · 也会自动重新连接" else "GC   /   美元每金衡盎司",320f,252f,18f,colors.secondaryText,440,center)
        rect(1f,1f,639f,419f,36f,colors.rim,1.5f)
        return b
    }
    val diff=q.last-q.previous
    val accent=if(diff>0) up else if(diff<0) down else colors.secondaryText
    val n=money(q.last)
    val big=txt(n.substringBefore("."),30f,129f,78f,colors.primaryText,600,spacing=-.033f)
    val sm=txt("."+n.substringAfter("."),31f+big,129f,56f,gold,570,spacing=-.025f)
    txt("USD/oz",45f+big+sm,127f,20f,colors.secondaryText,490)
    val pct=signed(diff*100/q.previous)+"%"
    val pctW=if(pct.length>6) 158f else 142f
    rect(608f-pctW,76f,608f,121f,14f, (accent and 0xffffff) or 0x12000000)
    txt(pct,608f-pctW/2,108f,28f,accent,650,center)
    val reference = if(q.source == "Yahoo Finance") "昨收" else "昨结"
    txt(signed(diff)+"  较"+reference,606f,151f,18f,accent,550,right)
    val stamp=if(old || offline) "MM/dd HH:mm:ss" else "HH:mm:ss"
    val points = chartPoints(q,period,history)
    val sampling=when {
        !period.historical || points.isEmpty() -> ""
        history?.hourlyFor(q,period)==true -> "  ·  小时线"
        else -> "  ·  日线"
    }
    txt(q.source+"  ·  北京时间 "+time(q.time,stamp)+sampling,34f,160f,16.5f,colors.secondaryText,450)
    if(points.isEmpty()) {
        txt(if(historyError) "历史行情暂不可用" else "正在加载${period.label}走势…",
            320f,237f,22f,colors.primaryText,530,center)
        if(historyError) txt("轻点图表重试",320f,274f,17f,gold,480,center)
    } else {
        val first=points.first().time
        val span=(q.time-first).coerceAtLeast(1L)
        val left=35f; val end=604f; val top=184f; val bottom=283f
        val minPx=points.minOf{it.px}
        val maxPx=points.maxOf{it.px}
        val delta=max(.2,maxPx-minPx)
        fun yAt(v:Double) = (top+bottom)/2 - ((v-(maxPx+minPx)/2)/delta).toFloat()*(bottom-top)
        val lastY=yAt(q.last)
        for(j in 0..3) {
            val y=top+(bottom-top)*j/3
            ink(colors.divider,.8f)
            p.pathEffect=DashPathEffect(floatArrayOf(3f,6f),0f)
            cv.drawLine(left,y,end,y,p)
        }
        for(j in 0..3) {
            if (span<240 && j!=3) continue
            val tx=left+(end-left)*j/3
            val tm=if(period.historical) points[(points.lastIndex*j/3f).roundToInt()].time else first+span*j/3
            val labelAlign=when(j){0->Paint.Align.LEFT;3->right;else->center}
            txt(time(tm,if(period.historical) "MM/dd" else "HH:mm"),tx,310f,16f,if(j==3)gold else colors.secondaryText,500,labelAlign)
        }
        if(points.size>1) {
            val path=Path()
            // Give each completed bar one slot. Compress gaps when the exchange is closed.
            val coords=points.mapIndexed { i,v ->
                val fraction=if(period.historical) i.toFloat()/points.lastIndex else (v.time-first).toFloat()/span
                PointF(left+(end-left)*fraction,yAt(v.px))
            }
            path.moveTo(left,coords[0].y)
            for(i in 1 until coords.size) {
                val a=coords[i-1]; val z=coords[i]
                val mid=(a.x+z.x)/2
                path.cubicTo(mid,a.y,mid,z.y,z.x,z.y)
            }
            val fill=Path(path).apply { lineTo(end,bottom+10); lineTo(left,bottom+10); close() }
            ink(Color.WHITE,shader=LinearGradient(0f,top-4f,0f,bottom+10,
                intArrayOf(c("4AF8BA5B"),c("1BFFB257"),c("00FFBF33")),null,Shader.TileMode.CLAMP))
            cv.drawPath(fill,p)
            p.strokeJoin=Paint.Join.ROUND
            ink(c("12FFAC2A"),10f); cv.drawPath(path,p)
            ink(c("21FFBC33"),5.6f); cv.drawPath(path,p)
            ink(Color.WHITE,if(points.size<150)2.8f else 2.1f,LinearGradient(left,0f,end,0f,
                intArrayOf(colors.tone("9A5300","EBA652"),colors.tone("BB6506","FFD99C"),colors.tone("985007","FFBB60")),null,Shader.TileMode.CLAMP))
            cv.drawPath(path,p)
        }
        halo(end,lastY,24f,c("5AF9B551"))
        ink(c("47FFCB65")); cv.drawCircle(end,lastY,10f,p)
        ink(c("FFCC56")); cv.drawCircle(end,lastY,5.5f,p)
        ink(colors.primaryText); cv.drawCircle(end,lastY,3.2f,p)
    }
    line(33f,328f,607f,328f,colors.divider)
    listOf("日高" to q.high,"日低" to q.low,reference to q.previous).forEachIndexed { i,(title,price) ->
        val xpos=31f+i*98f
        txt(title,xpos,359f,16f,colors.secondaryText,460)
        txt(money(price),xpos,389f,20f,colors.primaryText,570)
    }
    val tabs = PeriodView.entries
    rect(TAB_X.toFloat(),343f,(TAB_X+tabs.size*TAB_W).toFloat(),397f,18f,colors.buttonFill)
    tabs.forEachIndexed { index, view ->
        val x0 = (TAB_X+index*TAB_W).toFloat()
        val selected = view == period
        if(selected) rect(x0+2.5f,346.5f,x0+TAB_W-2.5f,393.5f,14.5f,colors.selectedFill)
        txt(view.label,x0+TAB_W/2,376.5f,17f,if(selected)colors.onAccent else colors.secondaryText,600,center)
    }
    ink(Color.WHITE,1.6f,LinearGradient(10f,0f,500f,420f,
        intArrayOf(colors.tone("C4FFFFFF","48FFFFFF"),colors.tone("50FFFFFF","1FFFFFFF"),colors.rim),null,Shader.TileMode.CLAMP))
    cv.drawRoundRect(1f,1f,639f,419f,36f,36f,p)
    return b
}
