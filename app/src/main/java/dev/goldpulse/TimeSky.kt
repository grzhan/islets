package dev.goldpulse

import android.graphics.*
import android.icu.util.ChineseCalendar
import android.icu.util.Calendar
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import io.github.cosinekitty.astronomy.*
import org.json.JSONArray
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.*

internal fun Face.timeSky() {
    when(id) {
        31,32->dates()
        33->planner()
        34->lunar()
        35->sun()
        36->moon()
        37->constellations()
        38->dayNight()
        39->yearMeter()
        40->stopwatch()
    }
}
private fun Face.dates() {
    val memory=id==31
    val rows=d.rows()
    val events=rows.withIndex().sortedBy {e->
        val date=dateOf(e.value.optString("date"))?:today
        if(date>=today)date.toEpochDay() else 100000000L-date.toEpochDay()
    }
    fun edit(index:Int=-1) {
        val r=rows.getOrNull(index)
        pad.input(if(memory)"纪念日名称" else "事件名称",r?.optString("title").orEmpty(),40){s->
            pad.dateInput("选择日期",r?.optString("date").orEmpty()){dt->
                val next=obj("title" to s,"date" to dt.toString())
                d.save(if(r==null)listOf(next)+rows else rows.replacing(index,next))
                v.set("page" to 0)
            }
        }
    }
    if(rows.isEmpty()){
        empty(if(memory)"记住值得纪念的那一天" else "下一个期待是什么？",if(memory)"看看已经过了多少天，下次周年还有多远" else "按时间排序，最早到来的排在前面")
        btn("＋ 添加",20,293,440,kind=1){edit()};return
    }
    if(memory) {
        val p=page(rows.size,1)
        val t=rows[p]
        val dt=dateOf(t.optString("date"))?:today
        val span=ChronoUnit.DAYS.between(dt,today)
        middle(t.optString("title"),100,24)
        middle(if(span==0L)"就是今天" else "${abs(span)} 天",174,49,accent)
        middle((if(span<0)"距离 " else "始于 ")+dt,208,17,muted)
        var next=dt.withYear(today.year)
        if(next<today)next=dt.withYear(today.year+1)
        middle(if(span<0)"期待第一次相遇" else "下次周年还有 ${ChronoUnit.DAYS.between(today,next)} 天",253,19)
        pager(rows.size,1)
        btn("编辑",215,293,107){pad.choose("纪念日",listOf("修改","删除")){if(it==0)edit(p)else pad.remove(t.optString("title")){d.save(rows.removed(p))}}}
    }else {
        events.drop(page(rows.size)*4).take(4).forEachIndexed {i,(j,r)->
            val date=dateOf(r.optString("date"))?:today
            val t=ChronoUnit.DAYS.between(today,date)
            row(66+i*56,r.optString("title"),date.toString(),when{t>0->"$t 天后";t<0->"已过 ${-t} 天";else->"今天"},if(t<0)muted else accent) {
                pad.choose(r.optString("title"),listOf("修改","删除")){if(it==0)edit(j) else pad.remove(r.optString("title")){d.save(rows.removed(j))}}
            }
        }
        pager(rows.size)
    }
    btn("＋ 添加",if(memory)331 else 217,293,if(memory)129 else 243,kind=1){edit()}
}

private val locations=zones+listOf("柏林" to ZoneId.of("Europe/Berlin"),"迪拜" to ZoneId.of("Asia/Dubai"),
    "新德里" to ZoneId.of("Asia/Kolkata"),"新加坡" to ZoneId.of("Asia/Singapore"),
    "芝加哥" to ZoneId.of("America/Chicago"),"温哥华" to ZoneId.of("America/Vancouver"))
private fun Face.planner() {
    val selection=listOf(7,2,3,4).mapIndexed { i,j->locations[d.n("z$i",j)] }
    val base=Instant.ofEpochMilli(now).atZone(selection.first().second).withMinute(0).withSecond(0).withNano(0)
    val cursor=v.n("cursor",0).coerceIn(0,23)
    val inst=base.plusHours(cursor.toLong())
    fun working(i:Int)=selection.all { base.plusHours(i.toLong()).withZoneSameInstant(it.second).hour in 9..17 }
    val overlap=(0..23).firstOrNull(::working)
    for((i,z)in selection.withIndex()){
        val y=63+i*53
        val h=inst.withZoneSameInstant(z.second)
        val date=h.toLocalDate()
        label(z.first,22,y+21,85,17,ink,620)
        label("${date.monthValue}/${date.dayOfMonth}  "+two(h.hour)+":"+two(h.minute),22,y+43,119,15,accent,610)
        action("选择城市",18,y,122,51){pad.choose("城市",locations.map{it.first}){d.set("z$i" to it)}}
        for(j in 0..23){
            val hour=base.plusHours(j.toLong()).withZoneSameInstant(z.second).hour
            val x=144+j*13
            box(x,y+5,11,41,when{j==cursor->accent;hour in 9..17->fade(colors.rising,117);else->soft},4)
        }
    }
    btn("此刻",20,293,99){v.set("cursor" to 0)}
    btn(if(overlap!=null)"共同工作时段" else "无共同工作时段",129,293,206,kind=2){
        if(overlap!=null)v.set("cursor" to overlap) else pad.toast("选定城市在 9 至 18 时没有重叠")
    }
    btn("＋ 1 小时",346,293,114,kind=1){v.cycle("cursor",24)}
}
@Composable
internal fun TimeDrag(pad:Pad,star:Boolean) {
    val x=if(star)250 else 144;val y=if(star)205 else 63
    val width=if(star)200 else 312;val height=if(star)60 else 210
    Box(Modifier.offset(x.dp,y.dp).size(width.dp,height.dp).pointerInput(pad){
        awaitEachGesture {
            val first=awaitFirstDown(requireUnconsumed=false)
            fun update(px:Float) {
                val f=(px/size.width).coerceIn(0f,.99999f)
                pad.v.set("cursor" to if(star)(f*24).roundToInt()-12 else (f*24).toInt())
            }
            update(first.position.x);first.consume()
            do {
                val p=awaitPointerEvent().changes.firstOrNull{it.id==first.id}?:break
                update(p.position.x);p.consume()
            }while(p.pressed)
        }
    })
}

private fun chinese(date:LocalDate)=ChineseCalendar(android.icu.util.TimeZone.getTimeZone("Asia/Shanghai")).apply {
    timeInMillis=date.atTime(12,0).atZone(shanghai).toInstant().toEpochMilli()
}
internal data class LunarDate(val year:Int,val month:Int,val day:Int,val leap:Boolean) {
    val monthText get()=(if(leap)"闰" else "")+"正二三四五六七八九十冬腊"[month-1]+"月"
    val dayText get()=when(day) {
        10->"初十";20->"二十";30->"三十"
        else->"初十廿"[day/10].toString()+"一二三四五六七八九"[(day-1)%10]
    }
    val yearText get()="甲乙丙丁戊己庚辛壬癸"[Math.floorMod(year-4,10)].toString()+"子丑寅卯辰巳午未申酉戌亥"[Math.floorMod(year-4,12)]
    val festival get()=if(leap)"" else when(month*100+day) {
        101->"春节";115->"元宵";505->"端午";707->"七夕";815->"中秋";909->"重阳";1208->"腊八";else->""
    }
}
internal fun lunarOf(date:LocalDate):LunarDate {
    val c=chinese(date)
    val month=c.get(Calendar.MONTH)+1
    return LunarDate(if(date.monthValue<4 && month>9)date.year-1 else date.year,month,c.get(Calendar.DATE),c.get(Calendar.IS_LEAP_MONTH)==1)
}
internal fun gregorian(l:LunarDate):LocalDate? =runCatching {
    val c=chinese(LocalDate.of(l.year,7,1))
    val year=c.get(Calendar.EXTENDED_YEAR)
    c.clear()
    c.set(Calendar.EXTENDED_YEAR,year);c.set(Calendar.MONTH,l.month-1);c.set(Calendar.IS_LEAP_MONTH,if(l.leap)1 else 0)
    c.set(Calendar.DAY_OF_MONTH,l.day);c.set(Calendar.HOUR_OF_DAY,12)
    Instant.ofEpochMilli(c.timeInMillis).atZone(shanghai).toLocalDate().takeIf {lunarOf(it)==l}
}.getOrNull()
private val solarTerms="春分 清明 谷雨 立夏 小满 芒种 夏至 小暑 大暑 立秋 处暑 白露 秋分 寒露 霜降 立冬 小雪 大雪 冬至 小寒 大寒 立春 雨水 惊蛰".split(" ")
internal fun termAfter(date:LocalDate):Pair<String,LocalDate> {
    val start=Time.fromMillisecondsSince1970(date.atStartOfDay(shanghai).toInstant().toEpochMilli())
    val idx=ceil(sunPosition(start).elon/15).toInt()%24
    val t=searchSunLongitude(idx*15.0,start,18.0)?:start
    return solarTerms[idx] to Instant.ofEpochMilli(t.toMillisecondsSince1970()).atZone(shanghai).toLocalDate()
}
private fun Face.lunar() {
    val date=dateOf(v.s("date"))?:Instant.ofEpochMilli(now).atZone(shanghai).toLocalDate()
    val l=lunarOf(date)
    val (term,whenTerm)=termAfter(date)
    val diff=ChronoUnit.DAYS.between(date,whenTerm)
    val red=colors.alertInk
    box(23,70,143,188,fade(red,29),19)
    middle("${date.monthValue} 月",114,20,red,120,94)
    middle(date.dayOfMonth.toString(),192,66,red,123,94,700)
    middle(weekday(date),233,18,red,123,94)
    label("${date.year} 年   ${l.yearText}年  "+l.festival,193,112,266,19)
    label(l.monthText+l.dayText,190,170,261,37,ink,660)
    label(if(diff==0L)"今天是 $term" else "距 $term 还有 $diff 天",193,222,255,18,accent)
    buttons("今天" to {v.set("date" to null)},"公历查" to {
        pad.dateInput("公历日期",date.toString()){if(it.year in 1901..2100)v.set("date" to it.toString())else pad.toast("支持 1901 至 2100 年")}
    },"农历查" to {
        pad.edit=Draft("农历年月日",limit=12,hint="例如 2026-01-01，闰月末尾加闰"){s->
            val res=runCatching {
                val (a,b,c)=s.trim().removeSuffix("闰").split("-","/").map{it.toInt()}
                require(a in 1901..2100 && b in 1..12 && c in 1..30)
                gregorian(LunarDate(a,b,c,s.trim().endsWith("闰")))
            }.getOrNull()
            if(res==null)"农历日期无效，请检查年月日" else {v.set("date" to res.toString());null}
        }
    })
}

private const val DAY_MS=86400000L
private val bjClock=DateTimeFormatter.ofPattern("HH:mm").withZone(shanghai)
internal fun bj(ms:Long)=bjClock.format(Instant.ofEpochMilli(ms))
private fun Face.skyCity()=pad.currentPlace()
private fun Face.sun() {
    val city=skyCity()
    val date=city.localTime(now).toLocalDate().plusDays(v.n("days").toLong())
    val begin=date.atStartOfDay(city.zone).toInstant().toEpochMilli()
    val finish=date.plusDays(1).atStartOfDay(city.zone).toInstant().toEpochMilli()
    val start=Time.fromMillisecondsSince1970(begin)
    val observer=Observer(city.lat,city.lon,0.0)
    val days=(finish-begin)/86400000.0
    fun at(dir:Direction,angle:Double?=null):Long? {
        val t=if(angle==null)searchRiseSet(Body.Sun,observer,dir,start,days)
            else searchAltitude(Body.Sun,observer,dir,start,days,angle)
        return t?.toMillisecondsSince1970()?.takeIf{it in begin until finish}
    }
    val a=at(Direction.Rise);val b=at(Direction.Set)
    val daylight=when {
        a!=null && b!=null->if(a<b)b-a else finish-a+b-begin
        a!=null->finish-a
        b!=null->b-begin
        city.sunAngle((begin+finish)/2)>-.83->finish-begin
        else->0L
    }
    val period=when {
        daylight==0L->"极夜 · 太阳未升起"
        a==null && b==null->"极昼 · 太阳不落"
        else->"白昼 ${daylight/3600000} 小时 ${daylight/MINUTE%60} 分"
    }
    val sunrise=col("FFC16C")
    clip(20f,64f,440f,169f,19f)
    tint(20f,64f,440f,169f,0f,col("283766"),if(daylight==0L)col("2E4261") else col("8C6083"))
    if(daylight!=0L) {
        glow(80f,235f,178f,col("E8F69D58"));glow(402f,235f,178f,col("E8F3807D"))
    }
    if(a!=null && b!=null && b>a) {
        for(i in 0..48) {
            val r=i/48.0
            dot(84+i*6.5f,(181-85*sin(PI*r)).toFloat(),1.7f,fade(Color.WHITE,190))
        }
        for(x in listOf(84f,396f)) dot(x,181f,5f,sunrise)
        if(now in a..b) {
            val p=(now-a).toDouble()/(b-a)
            val x=(84+p*312).toFloat();val y=(181-85*sin(PI*p)).toFloat()
            glow(x,y,42f,sunrise);dot(x,y,11f,col("FFF3C6"))
        }
    } else {
        if(daylight>0){
            glow(240f,104f,59f,sunrise);dot(240f,104f,13f,col("FFF3C6"))
        } else for(i in 1..57)dot(33f+i*73%415,71f+i*57%72,if(i%3==0)1.6f else 1f,col("CACCE6FF"))
    }
    line(33f,181f,447f,181f,fade(Color.WHITE,122),1f)
    fun stamp(t:Long?)=t?.let(city::time)?:"—"
    middle("日出  "+stamp(a),215,17,Color.WHITE,145,100)
    middle("日落  "+stamp(b),215,17,Color.WHITE,145,380)
    middle(period,164,16,Color.WHITE,226)
    g.restore()
    fun interval(dir:Direction,one:Double,two:Double):String {
        val x=at(dir,one)
        val y=at(dir,two)
        return if(x==null || y==null || x>=y)"—" else city.time(x)+"–"+city.time(y)
    }
    val am=interval(Direction.Rise,-4.0,6.0)
    val pm=interval(Direction.Set,6.0,-4.0)
    middle(if(am=="—" && pm=="—")"当天没有完整的黄金时段" else "黄金时段    $am    $pm",268,18,accent)
    buttons(city.name to {pad.pickCity()},"今天" to {v.set("days" to 0)},"${date.monthValue}/${date.dayOfMonth}  ＋1 日" to {v.cycle("days",366)})
}
// Mark each quarter on its local calendar day. Rounding the phase angle
// to the nearest eighth used to call several successive dates a full moon.
internal fun moonLabel(ms:Long,phase:Double):String {
    val at=local(ms)
    val day=at.toLocalDate()
    val start=day.atStartOfDay(at.zone).toInstant().toEpochMilli()
    val end=day.plusDays(1).atStartOfDay(at.zone).toInstant().toEpochMilli()
    val event=(phase/90.0).roundToInt()
    if(abs(phase-event*90.0)<18.0){
        val quarter=event%4
        val crossing=searchMoonPhase(quarter*90.0,Time.fromMillisecondsSince1970(start),
            (end-start).toDouble()/DAY_MS)?.toMillisecondsSince1970()
        if(crossing!=null && crossing in start until end){
            return when(quarter){0->"新月";1->"上弦月";2->"满月";else->"下弦月"}
        }
    }
    return when {
        phase<90 -> "娥眉月"
        phase<180 -> "盈凸月"
        phase<270 -> "亏凸月"
        else -> "残月"
    }
}

private fun Face.moon() {
    val pass=v.lunarPass()
    val ms=pass?.instant(v.n("moment"))?:local(now).plusDays(v.n("delta").toLong()).toInstant().toEpochMilli()
    val t=Time.fromMillisecondsSince1970(ms)
    val aspect=lunarAspect(t)
    val f=aspect.fraction
    val phase=if(pass==null)moonPhase(t)else 180.0
    clip(20f,63f,218f,216f,26f)
    tint(20f,63f,218f,216f,0f,col("101328"),col("3F4964"))
    for(i in 0..35)dot(20+((i*71)%218).toFloat(),65+((i*i*7)%214).toFloat(),.5f+i%3*.4f,fade(Color.WHITE,132))
    glow(129f,171f,120f,col("457B90AF"))
    g.save();g.translate(129f,171f)
    val size=(aspect.angularSize*1.064).toFloat()
    g.scale(size,size)
    dot(0f,0f,82f,col("282F42"))
    g.rotate(Math.toDegrees(atan2(-aspect.sunY,aspect.sunX)).toFloat())
    val shape=Path().apply {
        for(i in -82..82)lineTo(sqrt(82f*82f-i*i),i.toFloat())
        for(i in 82 downTo -82)lineTo(sqrt(82f*82f-i*i)*(1-2*f.toFloat()),i.toFloat())
        close()
    }
    g.drawPath(shape,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=col("FFF3CE")})
    for(i in 1..27) {
        val r=66f*((i*7)%27)/27f
        dot(r*cos(i*3.71f),r*sin(i*3.71f),2f+(i*5%11),col("18312534"))
    }
    g.restore();g.restore()
    view3D("轻点放大月面",obj("fraction" to f,"waxing" to (phase<=180.0),"reset" to v.n("moonReset"),
        "libLon" to aspect.longitude,"libLat" to aspect.latitude,"axis" to aspect.roll,
        "sunX" to aspect.sunX,"sunY" to aspect.sunY,"sunZ" to aspect.sunZ,
        "apparent" to aspect.angularSize,"distance" to aspect.distanceKm,
        "eclipseEast" to aspect.eclipseEast,"eclipseUp" to aspect.eclipseUp,
        "solarParallax" to aspect.solarParallax),x=20,y=63,width=218,height=216)
    lunarHeader(ms,pass)
    if(pass!=null)return eclipsePanel(pass,ms)
    val name=moonLabel(ms,phase)
    val age=(ms-(searchMoonPhase(0.0,t,-31.0)?:t).toMillisecondsSince1970())/DAY_MS.toDouble()
    val full=((searchMoonPhase(180.0,t,31.0)?:t).toMillisecondsSince1970()-ms)/DAY_MS.toDouble()
    label(localDate(ms).toString(),263,89,195,16,muted)
    label(name,261,132,189,32,ink,670)
    label("照亮  ${fmt(f*100,1)}%",263,165,188,18,accent)
    label("月龄  ${fmt(age,1)} 天",263,197,188,18)
    label("地月距离  ${fmt(aspect.distanceKm/10000,1)} 万公里",263,229,196,17)
    label("下次满月  ${fmt(full,1)} 天",263,261,195,17)

    buttons("前一天" to {v.add("delta",-1)},"今天" to {v.set("delta" to 0)},"后一天" to {v.add("delta")},
        selected=if(v.n("delta")==0)1 else -1)
}

private data class StarLine(val id:Int,val name:String,val points:List<Pair<Double,Double>>)
private object SkyFiles {
    private val stars=mutableListOf<StarLine>()
    private var map:Path?=null
    private fun points(a:JSONArray)=List(a.length()){idx->a.getJSONArray(idx).let{it.getDouble(0) to it.getDouble(1)}}
    fun lines(p:Pad):List<StarLine> {
        if(stars.isEmpty()) {
            val data=JSONArray(p.app.assets.open("stars.json").bufferedReader().use{it.readText()})
            for(i in 0 until data.length()) {
                val obj=data.getJSONArray(i);val a=obj.getJSONArray(1)
                for(j in 0 until a.length())stars.add(StarLine(i,obj.getString(0),points(a.getJSONArray(j))))
            }
        }
        return stars
    }
    fun land(p:Pad)=map?:Path().apply {
        val a=JSONArray(p.app.assets.open("land.json").bufferedReader().use{it.readText()})
        for(j in 0 until a.length()){
            for((i,pt)in points(a.getJSONArray(j)).withIndex()) {
                val x=mapX(pt.first);val y=mapY(pt.second)
                if(i==0)moveTo(x,y)else lineTo(x,y)
            }
            close()
        }
        map=this
    }
}
internal fun landOutline(p:Pad)=SkyFiles.land(p)
private fun mapX(lon:Double)=(240+lon*440/360).toFloat()
private fun mapY(lat:Double)=(172-lat*220/180).toFloat()
private val starNames=mapOf(
    "And" to "仙女","Ant" to "唧筒","Aps" to "天燕","Aqr" to "宝瓶","Aql" to "天鹰","Ara" to "天坛","Ari" to "白羊",
    "Aur" to "御夫","Boo" to "牧夫","Cae" to "雕具","Cam" to "鹿豹","Cnc" to "巨蟹","CVn" to "猎犬","CMa" to "大犬",
    "CMi" to "小犬","Cap" to "摩羯","Car" to "船底","Cas" to "仙后","Cen" to "半人马","Cep" to "仙王","Cet" to "鲸鱼",
    "Cha" to "蝘蜓","Cir" to "圆规","Col" to "天鸽","Com" to "后发","CrA" to "南冕","CrB" to "北冕","Crv" to "乌鸦",
    "Crt" to "巨爵","Cru" to "南十字","Cyg" to "天鹅","Del" to "海豚","Dor" to "剑鱼","Dra" to "天龙","Equ" to "小马",
    "Eri" to "波江","For" to "天炉","Gem" to "双子","Gru" to "天鹤","Her" to "武仙","Hor" to "时钟","Hya" to "长蛇",
    "Hyi" to "水蛇","Ind" to "印第安","Lac" to "蝎虎","Leo" to "狮子","LMi" to "小狮","Lep" to "天兔","Lib" to "天秤",
    "Lup" to "豺狼","Lyn" to "天猫","Lyr" to "天琴","Men" to "山案","Mic" to "显微镜","Mon" to "麒麟","Mus" to "苍蝇",
    "Nor" to "矩尺","Oct" to "南极","Oph" to "蛇夫","Ori" to "猎户","Pav" to "孔雀","Peg" to "飞马","Per" to "英仙",
    "Phe" to "凤凰","Pic" to "绘架","Psc" to "双鱼","PsA" to "南鱼","Pup" to "船尾","Pyx" to "罗盘","Ret" to "网罟",
    "Sge" to "天箭","Sgr" to "人马","Sco" to "天蝎","Scl" to "玉夫","Sct" to "盾牌","Ser" to "巨蛇","Sex" to "六分仪",
    "Tau" to "金牛","Tel" to "望远镜","Tri" to "三角","TrA" to "南三角","Tuc" to "杜鹃","UMa" to "大熊","UMi" to "小熊",
    "Vel" to "船帆","Vir" to "室女","Vol" to "飞鱼","Vul" to "狐狸"
)
private val famous=setOf("UMa","Cas","Ori","Cyg","Sco","Leo","CMa","Tau","Gem","Peg","Cru","Lyr","Sgr")

private fun Face.constellations() {
    val city=skyCity()
    val delta=v.n("cursor").coerceIn(-12,12)
    val tonight=v.b("tonight")
    val date=city.localTime(now).toLocalDate()
    val base=if(tonight)date.atTime(21,0).atZone(city.zone).toInstant().toEpochMilli() else now
    val at=base+3600000L*delta
    val offset=when(city.localTime(at).toLocalDate().compareTo(date).sign){
        -1->"昨 "
        1->"明 "
        else->""
    }
    val time=Time.fromMillisecondsSince1970(at)
    // Both cameras use one J2000 -> horizontal rotation including precession.
    // Astronomy Engine returns north, west, up. The dome is east, up, south.
    val m=rotationEqjHor(time,Observer(city.lat,city.lon,0.0)).rot
    val stars=linkedMapOf<String,MutableList<Pair<PointF?,Double>>>()
    val lines=SkyFiles.lines(pad)
    for(group in lines) {
        val list=stars.getOrPut(group.name){mutableListOf()}
        list.add(null to -1.0)
        for((ra,dec)in group.points) {
            val d=Math.toRadians(dec);val a=Math.toRadians(ra)
            val x=cos(d)*cos(a);val y=cos(d)*sin(a);val z=sin(d)
            fun coord(i:Int)=x*m[0][i]+y*m[1][i]+z*m[2][i]
            val h=coord(2)
            val pt=SkyDial.position(coord(0),coord(1),h)
            list.add(pt to h)
        }
    }
    val names=stars.filter { (k,p)->k in starNames && p.mapNotNull{it.first}.distinct().size>=2 }
        .toList().sortedByDescending{(_,l)->l.maxOf{it.second}}.map{it.first}
    val selected=v.s("star").takeIf{it in names}?:names.firstOrNull{it in famous}?:names.firstOrNull()
    val dome=d.b("dome",true)
    val style=d.n("guide").coerceIn(0,2)
    SkyDial.base(this,m,!dome)
    for((k,list)in stars) {
        var prev:PointF?=null
        val chosen=k==selected
        val color=if(chosen)col("FFCD72")else col("5082BDEF")
        for((p,_)in list) {
            if(p!=null) {
                if(prev!=null)line(prev.x,prev.y,p.x,p.y,color,if(chosen)1.5f else .59f)
                if(chosen||dome)dot(p.x,p.y,if(chosen)2f else .84f,if(chosen)color else col("E0E8F9FF"))
            }
            prev=p
        }
    }
    if(!dome)SkyDial.stars(this,m)
    if(dome) {
        val horizon=JSONArray()
        for(i in listOf(1,2,0))for(j in 0..2)horizon.put(m[j][i]*(if(i==2)1.0 else -1.0))
        val choice=lines.firstOrNull{it.name==selected}?.id?:0
        val labels=d.b("labels")&&style!=2
        val objects=if(labels)JSONArray(SkyEphemeris.coordinates(at,city.lat,city.lon)) else JSONArray()
        view3D(if(labels)"点亮星看方位，点空白对准星座" else "拖动环视，点图对准星座",
            obj("choice" to choice,"horizon" to horizon,"guide" to style,"reset" to v.n("aim"),
                "labels" to labels,"bodies" to objects),x=21,y=63,width=218,height=218)
        btn("星名",126,12,63,42,if(labels)2 else 0,16){
            d.set("labels" to !labels,"guide" to if(style==2)1 else style)
        }
        btn("俯视",196,12,67,42,0,16){d.set("dome" to false);v.set("enlarged" to false)}
    }else{
        btn("仰望",265,12,86,42,2,16){d.set("dome" to true)}
        action("仰望星空",21,63,218,218){d.set("dome" to true)}
    }
    middle("${city.name}   $offset${city.time(at)}",94,19,ink,204,352)
    middle((starNames[selected]?:"星空")+"座  ›",138,26,accent,204,352)
    action("选择星座",251,102,201,47){pad.choose("地平线上方的星座",names.map{"${starNames[it]}座"}){
        v.set("star" to names[it]);v.add("aim")
        if(style==2)d.set("guide" to 1)
    }}
    if(dome)btn(listOf("全部连线","仅选中星座","纯净星空")[style]+"  ›",265,155,174,40,0,16){
        if(style==1)d.set("guide" to 2,"labels" to false)else d.cycle("guide",3)
    }
    else middle("点图仰望  ·  拖动时间",181,15,muted,208,352)
    line(250f,225f,450f,225f,fade(accent,92),4f)
    dot(350f+delta*100f/12,225f,9f,accent)
    middle(if(!tonight)"−12 h        现在        +12 h" else "−12 h      21 时      +12 h",261,15,muted,220,350)
    buttons("城市" to {pad.pickCity()},"现在" to {
        v.set("tonight" to false,"cursor" to 0);v.add("aim")
    },"今晚 21 时" to {
        v.set("cursor" to 0,"star" to null,"tonight" to true);v.add("aim")
    },selected=when {delta!=0->-1;tonight->2;else->1})
}

private val worldCities=listOf(cities[0],City("伦敦",51.5,-.13),City("纽约",40.71,-74.01),City("悉尼",-33.87,151.21),
    City("东京",35.69,139.69),City("新加坡",1.35,103.8),City("洛杉矶",34.05,-118.24),City("巴黎",48.86,2.35),City("圣保罗",-23.55,-46.63),
    City("开罗",30.05,31.23),City("迪拜",25.2,55.27),City("墨西哥城",19.43,-99.13))+cities.drop(1)
private fun Face.dayNight() {
    val at=now+v.n("hrs")*3600000L
    val t=Time.fromMillisecondsSince1970(at)
    val sun=Math.toRadians(sunPosition(t).elon)
    val ob=Math.toRadians(23.436)
    val asc=Math.toDegrees(atan2(sin(sun)*cos(ob),cos(sun)))
    val lon=(asc-siderealTime(t)*15+900)%360-180
    val dec=asin(sin(ob)*sin(sun))
    clip(20f,62f,440f,220f,21f)
    tint(20f,62f,440f,220f,0f,col("79C7DB"),col("5496C6"))
    g.drawPath(SkyFiles.land(pad),Paint(Paint.ANTI_ALIAS_FLAG).apply{color=col("CEE0C8")})
    for(i in -2..2)line(20f,mapY(i*30.0),460f,mapY(i*30.0),col("3AFFFFFF"))
    for(i in -5..5)line(mapX(i*30.0),62f,mapX(i*30.0),282f,col("3AFFFFFF"))
    val pole=if(dec>=0)282f else 62f
    val shade=Path().apply {
        moveTo(20f,pole)
        for(x in -180..180) {
            val h=Math.toRadians(x-lon)
            val lat=atan(-cos(h)/tan(dec))
            lineTo(mapX(x.toDouble()),mapY(Math.toDegrees(lat)))
        }
        lineTo(460f,pole);close()
    }
    g.drawPath(shade,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=col("C617203E")})
    val sx=mapX(lon);val sy=mapY(Math.toDegrees(dec))
    glow(sx,sy,70f,col("CCFFF1A9"));dot(sx,sy,7f,col("FFEE9C"))
    val keys=(0..2).map{d.n("p$it",it)}
    for((i,city) in keys.map{worldCities[it]}.withIndex()) {
        val x=mapX(city.lon);val y=mapY(city.lat)
        dot(x,y,5f,col("FFFCFB"));dot(x,y,3f,col("C15334"))
        val left=(x.toInt()-34).coerceIn(22,389)
        val top=y.toInt()+if(i==1)-31 else 7
        box(left,top,68,22,col("AA162139"),10)
        middle(city.name,top+16,13,Color.WHITE,65,left+34)
    }
    box(28,244,151,29,col("AC1A2431"))
    middle("北京时间  "+bj(at),264,15,Color.WHITE,143,103)
    g.restore()
    buttons("标记城市" to {
        pad.choose("替换标记",keys.map {worldCities[it].name}) {i->
            pad.choose("选择城市",worldCities.map {it.name}) {j->
                if(j in keys)pad.toast("已标记此城市")else d.set("p$i" to j)
            }
        }
    },"现在" to {v.set("hrs" to 0)},"＋ 2 小时" to {v.cycle("hrs",24,2)})
}
private fun Face.yearMeter() {
    val year=today.year+v.n("year")
    val first=LocalDate.of(year,1,1);val count=first.lengthOfYear()
    val n=ChronoUnit.DAYS.between(first,today).toInt().coerceIn(0,count)
    val p=v.n("month",today.monthValue)
    var weekends=0
    for(i in 0 until count) {
        val date=first.plusDays(i.toLong())
        val weekend=date.dayOfWeek.value>5
        if(weekend && date>=today)weekends++
        val c=when {
            date==today->colors.alertInk
            date.monthValue==p->accent
            i<n->fade(accent,137)
            weekend->fade(colors.rising,140)
            else->fade(muted,52)
        }
        box(23+(i%31)*14,116+i/31*11,11,8,c,3)
    }
    label("$year",22,99,88,25,ink,680)
    label("已过 ${fmt(100.0*n/count,1)}%",121,98,165,19,accent)
    label("剩余 ${count-n} 天",456,98,160,18,ink,560,right)
    middle("重点  ${p} 月    ·    红色是今天    ·    余下 $weekends 个周末日",274,15,muted)
    buttons("年份" to {val range=(-2..3).toList();pad.choose("选择年份",range.map{(today.year+it).toString()}) {v.set("year" to range[it])}},
        "回到今天" to {v.set("month" to today.monthValue,"year" to 0)},"高亮月份" to {pad.choose("高亮月份",(1..12).map{"$it 月"}){v.set("month" to it+1)}})
}
private fun stopwatchTime(ms:Long)=duration(ms)+"."+two((ms.coerceAtLeast(0)%1000/10).toInt())
private fun Face.stopwatch() {
    val active=d.l("start")>0
    fun elapsed(t:Long)=(d.l("total")+if(active)t-d.l("start") else 0).coerceAtLeast(0)
    val laps=d.rows()
    val best=laps.minOfOrNull {it.optLong("span")}
    middle(stopwatchTime(elapsed(now)),118,45,ink,426,240,540)
    if(laps.isEmpty())middle("开始后点「计圈」记录分段时间",207,17,muted)
    val page=page(laps.size,3)
    laps.drop(3*page).take(3).forEachIndexed {i,r->
        val j=i+3*page
        val dt=r.optLong("span")
        val prev=laps.getOrNull(j+1)?.optLong("span")
        val y=163+i*48
        label("第 ${laps.size-j} 圈",26,y,84,16,muted)
        label(stopwatchTime(dt),116,y,138,20)
        if(dt==best)label("最快",255,y,55,15,colors.rising)
        if(prev!=null)label((if(dt>=prev)"+" else "−")+stopwatchTime(abs(dt-prev)),453,y,126,16,if(dt>prev)colors.alertInk else colors.rising,560,right)
    }
    buttons((if(laps.size<=3)"记录" else "翻页 ${page+1}") to {
        if(laps.size>3)v.cycle("page",(laps.size+2)/3) else pad.toast("已记录 ${laps.size} 圈")
    },(if(active)"计圈" else "重置") to {
        if(active){
            val total=elapsed(System.currentTimeMillis())
            val gap=total-(laps.firstOrNull()?.optLong("total")?:0L)
            if(gap>0)d.save((listOf(obj("total" to total,"span" to gap))+laps).take(999))
            v.set("page" to 0)
        } else pad.ask("清空秒表和圈速？"){d.set("total" to 0,"rows" to null);v.set("page" to 0)}
    },(if(active)"暂停" else if(d.l("total")>0)"继续" else "开始") to {
        val t=System.currentTimeMillis()
        if(active)d.set("total" to elapsed(t),"start" to 0) else d.set("start" to t)
    })
}
