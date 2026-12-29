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
internal fun Art.sky(city:City,q:Weather?,error:Boolean,now:Long,saved:Boolean=false,options:List<City> = emptyList()) {
    panelSurface()
    val sky=SkyLight.at(city,now*1000,q)
    landscape(500f,207f,city,sky)
    val local=city.localTime(now*1000)
    val label=colors.skyLight
    val pill=(Paint().apply {textSize=22f}.measureText(city.headline)+66f).roundToInt().coerceIn(111,214)
    rect(19f,15f,pill.toFloat(),44f,22f,col("4D081524"))
    fitText(city.headline,37f,45f,pill-53f,22f,label,660)
    arrow(pill-3f,37f,1,label)
    hit("pick","选择城市，当前${city.headline}",12,7,pill+10,60)
    dot(48f+pill,37f,20f,col("58081524"))
    star(48f+pill,37f,11.5f,saved,if(saved)col("FFD073") else label)
    hit("save",if(saved)"取消收藏${city.name}" else "收藏${city.name}",23+pill,9,50,56)
    dot(462f,37f,20f,col("5C081524"))
    grid(462,37,true)
    val temperature=q?.let {"${it.temp}°"}?:"—"
    fitText(temperature,24f,134f,117f,71f,label,530,minimum=49f)
    if(q!=null) {
        text(q.description,151f,101f,20f,label,630)
        text("体感 ${q.feels}°",151f,132f,17f,label,510)
    } else fitText(if(error)"暂时离线" else "正在更新",141f,118f,118f,19f,label,620)
    val clock=two(local.hour)+":"+two(local.minute)
    text("当地 $clock",28f,174f,16.5f,label,580)
    if(q!=null) {
        text("湿度 ${q.humidity}%",147f,174f,16.5f,label,570)
        for((i,d) in q.days.withIndex()) {
            val x=62f+94*i
            val today=d.date==local.toLocalDate()
            val dayLabel=when {
                today->"今天"
                d.date.isBefore(local.toLocalDate()) || q.stale(now) && q.days.first().date!=local.toLocalDate()->"${d.date.monthValue}/${d.date.dayOfMonth}"
                else->weekday(d.date)
            }
            text(dayLabel,x,236f,16f,if(today)colors.actionInk else colors.secondaryText,600,center)
            weatherIcon(x,262f,d.code)
            fitText("${d.low}° / ${d.high}°",x,307f,89f,16.5f,colors.primaryText,620,center)
        }
    } else {
        text(if(error)"天气连接失败" else "正在获取未来五天预报",250f,258f,19f,colors.primaryText,620,center)
        text(if(error)"检查头显网络后，轻点右下角刷新" else "点城市名称切换地点",250f,288f,16f,colors.secondaryText,520,center)
    }
    line(23f,321f,477f,321f,colors.divider)
    val stamp=q?.let { city.localTime(it.at*1000).format(DateTimeFormatter.ofPattern("MM/dd HH:mm")) }
    val source=if(q!=null && (q.stale(now)||error))"缓存 · Open-Meteo" else "Open-Meteo"
    dot(29f,346f,8f,colors.secondaryText,1.35f)
    text("i",29f,351f,13f,colors.secondaryText,670,center)
    fitText(source+(stamp?.let { "  ·  $it" }?:""),44f,352f,191f,14.5f,colors.secondaryText)
    hit("details","地点信息与天气来源",10,321,232,49)
    if(options.size>1) {
        val index=options.indexOfFirst {it.id==city.id}.coerceAtLeast(0)
        arrow(268f,345f,-1,colors.actionInk)
        arrow(380f,345f,1,colors.actionInk)
        fitText("${index+1} / ${options.size}",324f,351f,60f,16f,colors.primaryText,580,center)
        hit("prevCity","上一个城市",243,321,51,49)
        hit("pick","管理城市",294,321,60,49)
        hit("nextCity","下一个城市",354,321,51,49)
    } else {
        text("管理城市",326f,352f,16.5f,colors.actionInk,600,center)
        hit("pick","管理城市",254,321,145,49)
    }
    text("刷新",452f,352f,16.5f,colors.actionInk,620,right)
    arc(467f,345f,7.5f,-45f,275f,colors.actionInk,1.8f)
    poly(colors.actionInk,471f,335f,476f,342f,468f,342f)
    hit("refresh","刷新天气",405,321,88,49)
    frame()
}

// Full location name, civil time and data credits stay readable for long place names.
internal fun Art.cityDetails(place:City,weather:Weather?,now:Long) {
    panelSurface()
    val local=place.localTime(now)
    val offset=local.offset.id.let {if(it=="Z")"UTC" else "UTC$it"}
    val c=colors.primaryText
    text("地点与数据",25f,46f,23f,c,680)
    rect(397f,13f,82f,45f,22f,colors.buttonFill)
    text("返回",438f,43f,17.5f,colors.actionInk,630,center)
    hit("details","返回天气",390,7,97,57)
    rect(20f,72f,460f,111f,22f,colors.buttonFill)
    fitText(place.name,35f,104f,289f,22f,c,710)
    fitText(place.detail,35f,134f,282f,16f,colors.secondaryText)
    fitText("${local.monthValue}月${local.dayOfMonth}日  ${place.time(now)}  ·  $offset",35f,162f,285f,16f,c)
    clip(327f,78f,147f,99f,17f)
    g.translate(327f,78f)
    landscape(147f,99f,place,SkyLight.at(place,now,weather),false,true)
    g.restore()
    fitText(place.tz+"    ·    ${fmt(place.lat,3)}, ${fmt(place.lon,3)}",26f,211f,449f,16f,colors.secondaryText)
    line(24f,227f,476f,227f,colors.divider)
    text("天气与联网搜索   Open-Meteo",26f,256f,16.5f,c,620)
    text("城市库   GeoNames · CC BY 4.0   /   Vant · MIT",26f,283f,15.5f,c,580)
    text("地点坐标为近似值，风景为插画。天气来自模型预报。",26f,315f,15f,colors.secondaryText,510)
    text("搜索默认在本机进行，无需定位权限。",26f,342f,15f,colors.secondaryText,510)
    frame()
}
