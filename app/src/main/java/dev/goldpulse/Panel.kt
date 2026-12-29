package dev.goldpulse

import android.graphics.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

internal const val TAB_X=322
internal const val TAB_W=73
internal fun Instrument.accent(p:Palette):Int=when {
    coin->p.blueInk
    us->p.tone("1355A2","8CC4FF")
    china->p.tone("993C32","FFB19E")
    code in setOf("SI","PL","PA")->p.tone("485E75","BBD4EE")
    grain->p.tone("6E5706","E5D278")
    board in setOf("NYMEX","ICE")->p.tone("126463","82D7CA")
    else->p.goldTint
}
internal fun Instrument.signColor(change:Double?,p:Palette):Int=when {
    change==null || change==0.0->p.secondaryText
    (change>0)!=china->p.rising
    else->p.falling
}
internal fun Quote.caption(now:Long,offline:Boolean):String {
    val age=now-time
    if(offline)return "离线缓存"
    if(age< -10)return "核对设备时间"
    if(asset.coin)return when {
        age<=20->"实时中间价"
        age<60->"$age 秒前"
        else->"上次报价"
    }
    if(!asset.future && age>90) {
        val last=local.hour*60+local.minute
        val at=Instant.ofEpochSecond(now).atZone(asset.sessionZone)
        val minutes=at.hour*60+at.minute
        val same=at.toLocalDate()==local.toLocalDate()
        if(last>=asset.closeHour*60 && (same || minutes<570 || at.dayOfWeek.value>5))return "收盘报价"
        if(asset.china && same && minutes in (if(asset.hongKong)720 else 690) until 780)return "午间休市"
    }
    return when {
        age>=3600->"上次报价"
        asset.future && age>=90->"延迟约 ${(age+30)/60} 分"
        age>=90->"约 ${(age+30)/60} 分钟前"
        asset.future->"延迟行情"
        current && age<=60->"交易时段"
        else->"可能延迟"
    }
}
internal fun Instrument.timeAt(t:Long,format:String):String=
    Instant.ofEpochSecond(t).atZone(clock).format(DateTimeFormatter.ofPattern(format,Locale.US))

internal fun Art.assetBadge(a:Instrument,x:Float,y:Float,r:Float) {
    val ink=col("FFFFFF")
    val base=when(a.code) {
        "BTC"->col("E88825");"ETH"->col("536FCE");"SOL"->col("19232E")
        "XRP"->col("29303C");"DOGE"->col("B78C27");"ADA"->col("226BC5")
        "LTC"->col("436797");"BCH"->col("218969");"LINK"->col("305FCD")
        "AVAX"->col("CF3849");"DOT"->col("C5307C");"UNI"->col("CA3377")
        else->when {a.us->col("246BC3");a.china->col("B84140");a.grain->col("92711A")
            a.code=="GC"->col("BF782B");a.code=="HG"->col("AD5334");a.board in setOf("NYMEX","ICE") &&
                a.code !in listOf("PL","PA")->col("137274");else->col("65778C")}
    }
    g.save();g.translate(x,y);g.scale(r/22,r/22)
    glow(0f,1f,34f,fade(base,60))
    dot(0f,0f,22f,base)
    dot(0f,0f,21f,col("30FFFFFF"),1.2f)
    when {
        a.us || a.china->glyph(if(a.us)107 else 108,0f,0f,26f,ink)
        a.code=="BTC" || a.code=="BCH"->{
            g.rotate(if(a.code=="BTC")13f else -13f)
            text("B",0f,10f,29f,ink,860,center)
            for(x0 in listOf(-5f,1f)){line(x0,-14f,x0,-9f,ink,2.4f);line(x0,7f,x0,14f,ink,2.4f)}
        }
        a.code=="ETH"->{
            poly(ink,-10f,1f,0f,-16f,0f,6f)
            poly(col("B9D2FF"),10f,1f,0f,-16f,0f,6f)
            poly(ink,-10f,4f,0f,9f,10f,4f,0f,16f)
        }
        a.code=="SOL"->for(i in 0..2){
            val y0=-11f+8.5f*i
            val d=if(i==1)1f else -1f
            poly(listOf(col("65F5C7"),col("66BFFF"),col("C391FF"))[i],
                -11f-d*2,y0,11f-d*2,y0,11f+d*2,y0+5,-11f+d*2,y0+5)
        }
        a.coin->text(a.code.take(1),0f,9f,26f,ink,710,center)
        a.code in setOf("GC","SI","HG","PL","PA")->{
            poly(ink,-11f,-6f,7f,-10f,13f,-4f,-5f,1f)
            poly(col("BCFFFFFF"),-5f,3f,14f,-2f,16f,5f,-5f,10f)
            poly(col("DEFFFFFF"),-11f,-4f,-7f,3f,-7f,10f,-15f,4f)
        }
        a.grain->{
            g.rotate(29f);line(0f,14f,0f,-11f,ink,1.7f)
            for(i in 0..2)for(s in listOf(1,-1))line(0f,7f-i*6,6f*s,2f-i*6,ink,3.4f)
        }
        else->{
            val drop=Path()
            drop.moveTo(0f,-14f);drop.cubicTo(-4f,-6f,-10f,-2f,-10f,3f)
            drop.cubicTo(-10f,16f,10f,16f,10f,3f);drop.cubicTo(10f,-2f,4f,-6f,0f,-14f)
            g.drawPath(drop,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=ink})
            arc(0f,3f,6f,104f,65f,base,2.5f)
        }
    }
    g.restore()
}

private fun Art.tapeHeader(a:Instrument,q:Quote?,now:Long,offline:Boolean,saved:Boolean,busy:Boolean) {
    val accent=a.accent(colors)
    rect(19f,13f,267f,53f,26.5f,colors.buttonFill)
    assetBadge(a,47f,39f,20f)
    val name=when {
        a.coin->a.label
        a.code in setOf("GC","SI","HG")->a.board+" "+a.name
        else->a.title(q?.official.orEmpty())
    }
    fitText(name,78f,48f,166f,24f,colors.primaryText,685,minimum=17f)
    arrow(261f,39f,1,accent)
    hit("choose","切换"+a.island.title,12,6,272,65)
    star(313f,39f,12.5f,saved)
    hit("star",if(saved)"取消收藏" else "收藏"+a.name,286,9,54,60)
    rect(346f,19f,56f,40f,14f,colors.buttonFill)
    text("总览",374f,45f,16f,colors.actionInk,620,center)
    hit("overview","查看报价总览",343,9,62,60)
    val status=q?.caption(now,offline)?:if(offline)"点此重试" else "连接行情"
    val tc=when {
        offline || (q!=null && now-q.time>if(a.coin)20L else 3600L)->colors.warmInk
        else->accent
    }
    fitText(status,514f,46f,105f,17f,tc,600,right,13.5f)
    arc(535f,39f,8.1f,if(busy)35f else -64f,if(busy)220f else 302f,tc,1.9f)
    if(!busy){line(542f,34f,542f,28f,tc,1.8f);line(542f,34f,536f,34f,tc,1.8f)}
    hit("refresh","刷新行情",407,7,152,64)
    grid(593,39)
}

private fun Art.tapePrice(q:Quote,now:Long,offline:Boolean,sampling:String) {
    val a=q.asset
    val accent=a.accent(colors)
    val unit=if(a.coin)"" else q.unit
    val width=when {unit.isBlank()->387f;unit.length<=3->319f;unit.length>=8->270f;else->293f}
    val price=a.money(q.last)
    val style=Paint(Paint.ANTI_ALIAS_FLAG).apply {typeface=Typeface.create(Typeface.SANS_SERIF,650,false);textSize=68f;letterSpacing=-.025f}
    val big=min(68f,68f*width/style.measureText(price))
    style.textSize=big
    text(price,27f,130f,big,colors.primaryText,650,spacing=-.025f)
    if(unit.isNotBlank())fitText(unit,38f+style.measureText(price),126f,423f-38f-style.measureText(price),
        19f,accent,590,minimum=13f)
    val c=a.signColor(q.diff,colors)
    rect(442f,78f,168f,45f,16f,fade(c,23))
    val pct=q.pct?.let{String.format(Locale.US,"%+.2f%%",it)}?:"—"
    fitText(pct,526f,110f,152f,29f,c,680,center,18f)
    val diff=q.diff?.let{a.money(it,true)}?:"—"
    fitText(diff+"  /  "+q.reference,607f,153f,194f,18f,c,570,right)
    val id=when {
        a.coin->"买卖中间价"
        a.future->a.board+" "+q.contract
        else->a.label
    }
    val zone=if(a.us)"美东" else "北京"
    val stamp=a.timeAt(q.time,if(offline || !a.coin || now-q.time>60)"MM/dd HH:mm" else "HH:mm:ss")
    val update=zone+" "+stamp+if(q.afterClose)" 更新" else ""
    val info=listOf(q.source,id,update,sampling).filter(String::isNotEmpty).joinToString("  ·  ")
    fitText(info,31f,158f,375f,16f,colors.secondaryText,510,minimum=13f)
}

private fun Art.tapeFooter(a:Instrument,q:Quote?,period:PeriodView) {
    line(28f,328f,612f,328f,colors.divider)
    val fields=if(a.coin)listOf("24h 高" to q?.high,"24h 低" to q?.low) else
        listOf("日高" to q?.high,"日低" to q?.low,(q?.reference?:if(a.future)"昨结" else "昨收") to q?.previous)
    val cell=286f/fields.size
    fields.forEachIndexed {i,(title,num)->
        val x=26+i*cell
        text(title,x,359f,15.5f,colors.secondaryText,510)
        fitText(num?.let{a.money(it)}?:"—",x,389f,cell-11f,19f,colors.primaryText,625,minimum=13f)
    }
    rect(TAB_X.toFloat(),343f,4f*TAB_W,54f,18f,colors.buttonFill)
    PeriodView.entries.forEachIndexed{i,t->
        val x=TAB_X+i*TAB_W
        if(t==period)rect(x+3f,346f,TAB_W-6f,48f,15f,colors.selectedFill)
        text(t.label(a),x+TAB_W*.5f,376f,16.5f,if(t==period)colors.onAccent else colors.secondaryText,610,center)
        hit("view/$i",t.label(a),x,335,TAB_W,68)
    }
}
internal data class TapePlot(val points:List<Tick> = emptyList(),val candles:List<Bar> = emptyList(),val sampling:String="") {
    val size get()=max(points.size,candles.size)
}
internal fun plotFor(q:Quote?,period:PeriodView,history:History?,bars:List<Bar>):TapePlot {
    if(q==null)return TapePlot()
    if(q.asset.coin)return TapePlot(candles=candlesFor(q,bars,period),
        sampling=listOf("1 分","15 分","2 小时","6 小时")[period.ordinal])
    val points=chartPoints(q,period,history)
    val sampling=when {
        !period.historical || points.size<2->""
        history?.hourlyFor(q,period)==true->"小时线"
        else->"日线"
    }
    return TapePlot(points,sampling=sampling)
}
internal fun tapeArt(theme:Palette,a:Instrument,q:Quote?,period:PeriodView,plot:TapePlot,now:Long,
                     saved:Boolean=false,offline:Boolean=false,busy:Boolean=false,chartFailed:Boolean=false,
                     cursor:Float?=null)=Art(640,420,theme,true).apply {
    require(q==null || q.asset==a)
    panelSurface()
    glow(72f,-18f,337f,if(a.code=="GC")col("28E5AB65") else fade(a.accent(colors),23))
    glow(612f,117f,285f,colors.tone("35FFFFFF","09FFFFFF"))
    tapeHeader(a,q,now,offline,saved,busy)
    if(q==null) {
        text(if(offline)"暂时无法获取行情" else "正在连接"+a.name,320f,188f,25f,colors.primaryText,645,center)
        text(if(offline)"点按重试，或从左上角切换标的" else a.label+"  ·  "+a.kind,
            320f,230f,17f,colors.secondaryText,520,center)
        if(offline)hit("retry","重试行情",30,80,580,242)
    } else {
        tapePrice(q,now,offline,plot.sampling)
        if(plot.size>=2)tapeChart(q,plot,period,cursor)
        else {
            val subtitle=when {
                offline || chartFailed->"点此重试，或切换其他周期"
                period.historical || a.coin->"等待数据源返回足够的样本"
                else->"当前交易时段数据较少，可查看周、月走势"
            }
            text(if(offline || chartFailed)"这段走势暂不可用" else "等待"+period.label(a)+"走势",320f,232f,21f,colors.primaryText,595,center)
            fitText(subtitle,320f,267f,515f,16.5f,colors.secondaryText,500,center)
            hit("retry","重新请求走势",29,174,582,148)
        }
    }
    tapeFooter(a,q,period)
    frame()
    picture!!.endRecording()
}
