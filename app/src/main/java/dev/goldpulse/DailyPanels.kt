package dev.goldpulse

import android.graphics.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

internal fun Art.choices(title:String,items:List<String>,index:Int,cols:Int) {
    panelSurface()
    text(title,26f,54f,25f,colors.primaryText,700)
    text("返回",w-48f,51f,18f,colors.actionInk,600,center)
    hit("pick","返回",w-88,13,81,57)
    val cw=(w-38)/cols
    val ch=(h-98)/((items.size+cols-1)/cols)
    for(i in items.indices) {
        val x=19+cw*(i%cols);val y=77+ch*(i/cols)
        rect(x+4f,y+4f,cw-8f,ch-8f,17f,if(i==index)colors.selectedFill else colors.buttonFill)
        text(items[i],x+cw*.5f,y+ch*.5f+7f,19f,if(i==index)colors.onAccent else colors.primaryText,600,center)
        hit("option$i",items[i],x,y,cw,ch)
    }
    frame()
}

internal fun Art.clockPanel(time:ZonedDateTime,city:String) {
    panelSurface()
    glow(194f,118f,268f,colors.tone("3176B8DB","1676B8DB"))
    face(200f,166f,148f,time,true)
    grid(364,36)
    rect(26f,327f,348f,55f,25f,colors.buttonFill)
    text(city,46f,361f,18f,colors.primaryText,650)
    text(two(time.hour)+":"+two(time.minute),149f,363f,22f,colors.actionInk,650,center)
    val dt=time.toLocalDate()
    text("${dt.monthValue}月${dt.dayOfMonth}日  ${weekday(dt)}",315f,361f,16f,colors.secondaryText,550,right)
    arrow(341f,354f,1,colors.actionInk)
    hit("pick","选择时区",24,323,352,63)
    frame()
}

internal fun Art.calendarPanel(today:LocalDate,off:Int) {
    val month=YearMonth.from(today).plusMonths(off.toLong())
    val ink=colors.primaryText
    panelSurface()
    text("${month.monthValue}月",25f,55f,32f,colors.warmInk,770)
    text(month.year.toString(),if(month.monthValue>=10)117f else 98f,53f,19f,colors.secondaryText,630)
    arrow(205f,43f,-1,ink);arrow(319f,43f,1,ink)
    rect(229f,23f,66f,40f,19f,colors.buttonFill)
    text("今天",262f,49f,17f,colors.actionInk,600,center)
    hit("back","上个月",178,12,50,60); hit("today","今天",228,12,68,60);hit("next","下个月",296,12,48,60)
    grid(380,42)
    for(i in 0..6) text("一二三四五六日"[i].toString(),48f+54*i,100f,16f,
        if(i>=5)colors.warmInk else colors.secondaryText,620,center)
    line(23f,116f,397f,116f,colors.divider)
    val first=month.atDay(1)
    val start=first.minusDays(first.dayOfWeek.value-1L)
    for(i in 0..41) {
        val d=start.plusDays(i.toLong())
        val x=48f+i%7*54f;val y=142f+i/7*46f
        if(d==today) dot(x,y,20.5f,colors.sunFill)
        val c=when {
            d==today->colors.onSun
            d.monthValue!=month.monthValue->colors.quietText
            i%7>=5->colors.warmInk
            else->ink
        }
        text(d.dayOfMonth.toString(),x,y+7.4f,21f,c,if(d==today)720 else 570,center)
    }
    frame()
}

internal fun Art.timerPanel(f:Focus,now:Long) {
    val ms=f.left(now)
    val run=f.until>0 && ms>0
    val done=ms==0L
    val status=when { done->"时间到";run->"专注中";ms<f.minutes*60000L->"已暂停";else->"专注计时" }
    val label=when { done->"再来一次";run->"暂停";ms<f.minutes*60000L->"继续";else->"开始" }
    panelSurface()
    glow(204f,142f,151f,col("1EF78C43"))
    grid(371,37)
    progress(204f,142f,114f,ms/(60000f*f.minutes))
    text(status,204f,119f,18f,if(done)colors.actionInk else colors.warmInk,610,center)
    text(countdown(ms),204f,174f,53f,colors.primaryText,630,center,-.033f)
    for(i in lengths.indices) {
        val value=lengths[i]
        val x=26f+90*i
        if(value==f.minutes)rect(x,277f,86f,43f,18f,col("2BFF995D"))
        text("$value 分",x+43,305f,17f,if(value==f.minutes)colors.warmInk else if(run)colors.quietText else colors.secondaryText,570,center)
        if(!run) hit("option$i","$value 分钟",x.toInt(),273,87,52)
    }
    rect(26f,337f,235f,55f,26f,colors.selectedFill)
    rect(27f,338f,233f,53f,25f,colors.rim,1.4f)
    text(label,144f,373f,21f,colors.onAccent,700,center)
    rect(273f,337f,109f,55f,26f,colors.buttonFill)
    text("重置",328f,372f,19f,colors.primaryText,610,center)
    hit("toggle",label,24,331,239,67);hit("reset","重置",271,331,115,67)
    frame()
}

internal fun Art.weatherIcon(x:Float,y:Float,code:Int) {
    if(code<=2) {
        val cx=if(code==0)x else x+7
        val cy=if(code==0)y else y-6
        dot(cx,cy,if(code==0)9f else 7f,colors.tone("E47829","FFB461"))
        if(code==0) for(i in 0..7) {
            g.save();g.rotate(45f*i,x,y);line(x,y-12f,x,y-15f,colors.tone("E47829","FFB461"),2f);g.restore()
        }
    }
    if(code==0) return
    val c=colors.tone("617692","C4D9EA")
    dot(x-9,y,6.5f,c);dot(x-2,y-4,9f,c);dot(x+8,y-1,7.5f,c)
    rect(x-10,y-4,19f,10.5f,2f,c)
    when(code) {
        45,48->line(x-10,y+11,x+10,y+11,colors.secondaryText,2f)
        in 71..77,85,86->for(i in -1..1)dot(x+8*i,y+12,2f,colors.primaryText)
        in 95..99->poly(colors.tone("D66622","FFB560"),x,y+4,x+5,y+4,x+1,y+10,x+5,y+10,x-4,y+19,x-1,y+12,x-5,y+12)
        in 51..82->for(i in -1..1)line(x+8*i,y+10,x+8*i-2,y+14,colors.actionInk,2.2f)
    }
}
internal fun Art.sky(city:Int,q:Weather?,error:Boolean,now:Long) {
    panelSurface()
    val label=colors.skyLabel(q?.day==true)
    skyline(500f,207f,q?.day?:false,(q?.code?:0)>=51,city==0)
    rect(23f,18f,111f,43f,21f,if(q?.day==true && !colors.dark)colors.buttonFill else col("48242B39"))
    text(cities[city].name,43f,48f,22f,label,680)
    arrow(111f,40f,1,label)
    hit("pick","选择城市",17,10,124,59)
    grid(462,38,q?.day!=true || colors.dark)
    text(if(q==null)"—" else "${q.temp}°",29f,133f,if((q?.temp?:0)<=-10)61f else 72f,label,540,spacing=-.04f)
    text(q?.description?:if(error)"暂时无法连接" else "正在更新",167f,101f,20f,label,620)
    if(q!=null) {
        text("体感 ${q.feels}°",167f,133f,17f,label,500)
        text("湿度 ${q.humidity}%    ·    ${if(q.stale(now)||error)"缓存预报" else "未来五天"}",32f,177f,16f,label,560)
        for((i,d) in q.days.withIndex()){
            val x=62f+94*i
            val label=if(i==0 && d.date==LocalDate.now(shanghai))"今天" else weekday(d.date)
            text(label,x,236f,16f,if(i==0)colors.actionInk else colors.secondaryText,560,center)
            weatherIcon(x,262f,d.code)
            text("${d.low}° / ${d.high}°",x,307f,16.5f,colors.primaryText,620,center)
        }
    } else text("轻点下方刷新",250f,271f,19f,colors.secondaryText,530,center)
    line(23f,321f,477f,321f,colors.divider)
    val stamp=q?.let { Instant.ofEpochSecond(it.at).atZone(shanghai).format(DateTimeFormatter.ofPattern("MM/dd HH:mm")) }
    text("Open-Meteo"+(stamp?.let { "   ·   $it" }?:""),26f,352f,15f,colors.secondaryText)
    text("刷新",452f,352f,17f,colors.actionInk,620,right)
    arc(467f,345f,7.5f,-45f,275f,colors.actionInk,1.8f)
    poly(colors.actionInk,471f,335f,476f,342f,468f,342f)
    hit("refresh","刷新天气",366,321,130,49)
    frame()
}
