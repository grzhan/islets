package dev.goldpulse

import android.graphics.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

internal fun Art.choices(title:String,items:List<String>,index:Int,cols:Int) {
    base(col("20334D"),col("0C1427"))
    text(title,26f,54f,25f,ice,700)
    text("返回",w-48f,51f,18f,sea,600,center)
    hit("pick","返回",w-88,13,81,57)
    val cw=(w-38)/cols
    val ch=(h-98)/((items.size+cols-1)/cols)
    for(i in items.indices) {
        val x=19+cw*(i%cols);val y=77+ch*(i/cols)
        rect(x+4f,y+4f,cw-8f,ch-8f,17f,if(i==index)sea else col("18FFFFFF"))
        text(items[i],x+cw*.5f,y+ch*.5f+7f,19f,if(i==index) col("082B35") else ice,600,center)
        hit("option$i",items[i],x,y,cw,ch)
    }
    frame()
}

internal fun Art.clockPanel(time:ZonedDateTime,city:String) {
    base(col("193B44"),col("0B1D29"))
    glow(194f,118f,268f,col("5044AA9E"))
    face(200f,166f,148f,time,true)
    grid(364,36)
    rect(26f,327f,348f,55f,25f,col("18FFFFFF"))
    text(city,46f,361f,18f,ice,650)
    text(two(time.hour)+":"+two(time.minute),149f,363f,22f,sea,650,center)
    val dt=time.toLocalDate()
    text("${dt.monthValue}月${dt.dayOfMonth}日  ${weekday(dt)}",315f,361f,16f,dim,550,right)
    arrow(341f,354f,1,sea)
    hit("pick","选择时区",24,323,352,63)
    frame()
}

internal fun Art.calendarPanel(today:LocalDate,off:Int) {
    val month=YearMonth.from(today).plusMonths(off.toLong())
    val ink=col("17253B")
    base(col("FFF5ED"),col("E5EAF2"))
    glow(30f,4f,192f,col("31FC9C8D"))
    text("${month.monthValue}月",25f,55f,32f,col("D33E38"),770)
    text(month.year.toString(),if(month.monthValue>=10)117f else 98f,53f,19f,col("5C6678"),630)
    arrow(205f,43f,-1,ink);arrow(319f,43f,1,ink)
    rect(229f,23f,66f,40f,19f,col("16D33E38"))
    text("今天",262f,49f,17f,col("C73C3D"),600,center)
    hit("back","上个月",178,12,50,60); hit("today","今天",228,12,68,60);hit("next","下个月",296,12,48,60)
    grid(380,42,true)
    for(i in 0..6) text("一二三四五六日"[i].toString(),48f+54*i,100f,16f,
        if(i>=5)col("CF6258") else col("727B8B"),620,center)
    line(23f,116f,397f,116f,col("23414E69"))
    val first=month.atDay(1)
    val start=first.minusDays(first.dayOfWeek.value-1L)
    for(i in 0..41) {
        val d=start.plusDays(i.toLong())
        val x=48f+i%7*54f;val y=142f+i/7*46f
        if(d==today) dot(x,y,20.5f,col("EC5047"))
        val c=when {
            d==today->Color.WHITE
            d.monthValue!=month.monthValue->col("A3ADBB")
            i%7>=5->col("BD5050")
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
    base(col("342329"),col("170F1B"))
    glow(159f,6f,220f,col("3AF96D36"))
    grid(371,37)
    progress(204f,142f,114f,ms/(60000f*f.minutes))
    text(status,204f,119f,18f,if(done)sea else col("FFD495"),610,center)
    text(countdown(ms),204f,174f,53f,ice,630,center,-.033f)
    for(i in lengths.indices) {
        val value=lengths[i]
        val x=26f+90*i
        if(value==f.minutes)rect(x,277f,86f,43f,18f,col("33F99758"))
        text("$value 分",x+43,305f,17f,if(value==f.minutes)col("FFB478") else if(run)col("99898F") else dim,570,center)
        if(!run) hit("option$i","$value 分钟",x.toInt(),273,87,52)
    }
    rect(26f,337f,235f,55f,26f,if(done)sea else col("FFA066"))
    text(label,144f,373f,21f,col("29101A"),720,center)
    rect(273f,337f,109f,55f,26f,col("1FFFFFFF"))
    text("重置",328f,372f,19f,ice,610,center)
    hit("toggle",label,24,331,239,67);hit("reset","重置",271,331,115,67)
    frame()
}

internal fun Art.weatherIcon(x:Float,y:Float,code:Int) {
    if(code<=2) {
        val cx=if(code==0)x else x+7
        val cy=if(code==0)y else y-6
        dot(cx,cy,if(code==0)9f else 7f,col("FFDB79"))
        if(code==0) for(i in 0..7) {
            g.save();g.rotate(45f*i,x,y);line(x,y-12f,x,y-15f,col("FFDB79"),2f);g.restore()
        }
    }
    if(code==0) return
    val c=col("DCEBFF")
    dot(x-9,y,6.5f,c);dot(x-2,y-4,9f,c);dot(x+8,y-1,7.5f,c)
    rect(x-10,y-4,19f,10.5f,2f,c)
    when(code) {
        45,48->line(x-10,y+11,x+10,y+11,dim,2f)
        in 71..77,85,86->for(i in -1..1)dot(x+8*i,y+12,2f,ice)
        in 95..99->poly(col("FFD27A"),x,y+4,x+5,y+4,x+1,y+10,x+5,y+10,x-4,y+19,x-1,y+12,x-5,y+12)
        in 51..82->for(i in -1..1)line(x+8*i,y+10,x+8*i-2,y+14,sea,2.2f)
    }
}
internal fun Art.sky(city:Int,q:Weather?,error:Boolean,now:Long) {
    base(col("183662"),col("0B1933"))
    skyline(500f,207f,q?.day?:false,(q?.code?:0)>=51,city==0)
    rect(23f,18f,111f,43f,21f,col("47253D66"))
    text(cities[city].name,43f,48f,22f,ice,680)
    arrow(111f,40f,1,ice)
    hit("pick","选择城市",17,10,124,59)
    grid(462,38)
    text(if(q==null)"—" else "${q.temp}°",29f,133f,if((q?.temp?:0)<=-10)61f else 72f,ice,540,spacing=-.04f)
    text(q?.description?:if(error)"暂时无法连接" else "正在更新",167f,101f,20f,ice,620)
    if(q!=null) {
        text("体感 ${q.feels}°",167f,133f,17f,ice,500)
        text("湿度 ${q.humidity}%    ·    ${if(q.stale(now)||error)"缓存预报" else "未来五天"}",32f,177f,16f,ice,560)
        for((i,d) in q.days.withIndex()){
            val x=62f+94*i
            val label=if(i==0 && d.date==LocalDate.now(shanghai))"今天" else weekday(d.date)
            text(label,x,236f,16f,if(i==0)sea else dim,560,center)
            weatherIcon(x,262f,d.code)
            text("${d.low}° / ${d.high}°",x,307f,16.5f,ice,620,center)
        }
    } else text("轻点下方刷新",250f,271f,19f,dim,530,center)
    line(23f,321f,477f,321f,col("26FFFFFF"))
    val stamp=q?.let { Instant.ofEpochSecond(it.at).atZone(shanghai).format(DateTimeFormatter.ofPattern("MM/dd HH:mm")) }
    text("Open-Meteo"+(stamp?.let { "   ·   $it" }?:""),26f,352f,15f,dim)
    text("刷新",452f,352f,17f,sea,620,right)
    arc(467f,345f,7.5f,-45f,275f,sea,1.8f)
    poly(sea,471f,335f,476f,342f,468f,342f)
    hit("refresh","刷新天气",366,321,130,49)
    frame()
}
