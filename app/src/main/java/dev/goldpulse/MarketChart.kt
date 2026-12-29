package dev.goldpulse

import android.graphics.*
import kotlin.math.*

internal const val PLOT_L=31f
internal const val PLOT_R=516f
internal fun Art.tapeChart(q:Quote,plot:TapePlot,period:PeriodView,cursor:Float?) {
    val a=q.asset
    val accent=a.accent(colors)
    val left=PLOT_L;val end=PLOT_R;val top=183f
    val bottom=if(a.coin)266f else 283f
    val n=plot.size
    val bars=plot.candles
    val pts=plot.points
    val low=if(a.coin)bars.minOf{it.l} else pts.minOf{it.px}
    val high=if(a.coin)bars.maxOf{it.h} else pts.maxOf{it.px}
    val spread=max(high-low,max(1e-10,q.last*0.000001))
    fun y(v:Double)= (top+bottom)*.5f+(((high+low)*.5-v)/spread).toFloat()*(bottom-top)
    fun x(i:Int)=left+(end-left)*if(a.coin)(i+.5f)/n else i.toFloat()/(n-1)
    fun tick(i:Int)=if(a.coin)bars[i].tick() else pts[i]
    val p=Paint(Paint.ANTI_ALIAS_FLAG).apply { style=Paint.Style.STROKE;strokeWidth=.9f
        color=colors.divider;pathEffect=DashPathEffect(floatArrayOf(3f,6f),0f) }
    for(i in 0..3) {
        val h=top+(bottom-top)*i/3
        g.drawLine(left,h,end,h,p)
    }
    fitText(a.money(high),609f,top+6f,83f,15.5f,colors.secondaryText,540,right,12f)
    if(high!=low)fitText(a.money(low),609f,bottom+5f,83f,15.5f,colors.secondaryText,540,right,12f)
    if(a.coin){
        val maxVol=max(1e-10,bars.maxOf{it.v})
        val half=((end-left)/n*.335f).coerceIn(1.0f,5f)
        p.color=fade(colors.secondaryText,130)
        g.drawLine(left,y(q.last),end,y(q.last),p)
        bars.forEachIndexed {i,b->
            val xx=x(i)
            val c=a.signColor(b.c-b.o,colors)
            val start=min(y(b.o),y(b.c));val stop=max(y(b.o),y(b.c))
            if(i==n-1)glow(xx,y(b.c),14f,fade(c,90))
            line(xx,y(b.h),xx,y(b.l),c,1.2f)
            rect(xx-half,start,half*2,max(1.45f,stop-start),.7f,c)
            val vh=(16*sqrt(b.v/maxVol)).toFloat()
            if(vh>0f)rect(xx-half,290f-vh,half*2,vh,.65f,fade(c,110))
        }
    } else {
        val c=if(a.future)accent else a.signColor(q.diff,colors)
        val path=Path().apply{
            moveTo(x(0),y(pts.first().px))
            for(i in 1 until n)lineTo(x(i),y(pts[i].px))
        }
        val fill=Path(path).apply{lineTo(end,bottom+8);lineTo(left,bottom+8);close()}
        p.pathEffect=null;p.style=Paint.Style.FILL;p.color=Color.WHITE
        p.shader=LinearGradient(0f,top-6f,0f,bottom+9f,fade(c,70),fade(c,0),Shader.TileMode.CLAMP)
        g.drawPath(fill,p)
        p.shader=null;p.style=Paint.Style.STROKE;p.strokeJoin=Paint.Join.ROUND;p.strokeCap=Paint.Cap.ROUND
        p.color=fade(c,25);p.strokeWidth=6f;g.drawPath(path,p)
        p.color=c;p.strokeWidth=if(n<135)2.65f else 2.05f;g.drawPath(path,p)
        val h=y(q.last)
        glow(end,h,17f,fade(c,88));dot(end,h,6.2f,c);dot(end,h,2.8f,colors.paper)
    }
    val timeFmt=if(period.historical)"MM/dd" else "HH:mm"
    val count=if(n<4 || !period.historical && q.time-tick(0).time<240)2 else 4
    for(i in 0 until count) {
        val k=(i*(n-1f)/(count-1)).roundToInt()
        val t=if(i==count-1)q.time else tick(k).time
        text(if(i==count-1 && q.afterClose && !period.historical)"收盘" else a.timeAt(t,timeFmt),left+(end-left)*i/(count-1),312f,15.5f,
            if(i==count-1)accent else colors.secondaryText,540,when(i){0->Paint.Align.LEFT;count-1->right;else->center})
    }
    if(cursor==null) {
        val color=colors.quietText
        line(547f,301f,547f,313f,color,1.35f);line(541f,307f,553f,307f,color,1.35f)
        dot(547f,307f,4.2f,color,1.1f)
        text("查价",607f,312f,14.5f,color,560,right)
    } else {
        val i=(cursor.coerceIn(0f,1f)*(n-1)).roundToInt()
        val t=tick(i)
        val px=x(i);val py=y(t.px)
        line(px,top,px,289f,colors.primaryText,1.4f)
        dot(px,py,6f,colors.primaryText);dot(px,py,3f,colors.paper)
        val bx=if(px<273f)288f else 29f
        val day=if(i==n-1)q.time else t.time
        val stamp=if(i==n-1 && q.afterClose)a.timeAt(day,"MM/dd")+" 收盘"
            else a.timeAt(day,if(period.historical && plot.sampling=="日线")"yyyy/MM/dd" else "MM/dd HH:mm")
        rect(bx,188f,229f,if(a.coin)87f else 68f,16f,fade(colors.selectedFill,248))
        text(stamp,bx+14f,210f,15f,colors.onAccent,525)
        fitText(a.money(t.px)+"  "+q.unit,bx+14f,239f,203f,22f,colors.onAccent,660)
        if(a.coin)fitText("高 "+a.money(bars[i].h)+"    低 "+a.money(bars[i].l),bx+14f,263f,205f,14f,colors.onAccent,500)
    }
}
