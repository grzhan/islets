package dev.goldpulse

import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject

private const val sseUrl="https://www.sse.com.cn/disclosure/dealinstruc/closed/"
private const val nyseUrl="https://www.nyse.com/markets/hours-calendars"
private const val blsCn="https://www.stats.gov.cn/sj/fbrc/bnxxfb/"
private const val beaUrl="https://www.bea.gov/news/schedule/ics/online-calendar-subscription.ics"
private const val fedUrl="https://www.federalreserve.gov/monetarypolicy/fomccalendars.htm"
private const val ecbUrl="https://www.ecb.europa.eu/press/calendars/mgcgc/html/index.en.html"
private val newYork=ZoneId.of("America/New_York")
private val frankfurt=ZoneId.of("Europe/Berlin")
private val englishMonths=Month.values().associateBy{it.getDisplayName(java.time.format.TextStyle.FULL,Locale.US)}
private val tags=Regex("<[^>]{1,2048}>")
private fun plain(text:String)=text.replace(tags," ").replace(Regex("\\s+")," ").trim()

// Retain the published years across the December changeover on the exchange websites.
private fun seedHolidays(vararg sets:Pair<Int,String>)=buildSet {
    for((year,text)in sets)for(code in text.split(" ")){
        val days=code.split("-")
        val start=LocalDate.of(year,days[0].take(2).toInt(),days[0].takeLast(2).toInt())
        val end=if(days.size==1)start else start.withDayOfMonth(days[1].toInt())
        for(n in start.toEpochDay()..end.toEpochDay())add(LocalDate.ofEpochDay(n).toString())
    }
}
private val chinaDates=seedHolidays(2026 to "0101-03 0215-23 0404-06 0501-05 0619-21 0925-27 1001-07",
    2027 to "0101-03 0205-13 0403-05 0501-05 0609 0915 1001-07")
private val usaDates=seedHolidays(2026 to "0101 0119 0216 0403 0525 0619 0703 0907 1126 1225",
    2027 to "0101 0118 0215 0326 0531 0618 0705 0906 1125 1224")
private val halfDates=seedHolidays(2026 to "1127 1224",2027 to "1126",2028 to "0703 1124",2029 to "0703 1123 1224")
internal fun sseDates(raw:String):List<String> {
    val text=plain(raw).replace(" ","")
    val year=Regex("""(20\d\d)年休市安排""").find(text)?.groupValues?.get(1)?.toInt()?:return emptyList()
    val pattern=Regex("""(\d{1,2})月(\d{1,2})日（星期.）(?:至(\d{1,2})月(\d{1,2})日（星期.）)?休市""")
    return buildList {
        for(m in pattern.findAll(text)){
            val a=m.groupValues
            val first=LocalDate.of(year,a[1].toInt(),a[2].toInt())
            val last=if(a[3].isEmpty())first else LocalDate.of(year,a[3].toInt(),a[4].toInt())
            if(last.toEpochDay()-first.toEpochDay() in 0..16)for(i in first.toEpochDay()..last.toEpochDay())add(LocalDate.ofEpochDay(i).toString())
        }
    }.distinct().also{check(it.size>=15)}
}
internal fun nyseDates(raw:String):List<String> {
    val table=raw.substringAfter("Holiday</span>").substringBefore("</tbody>").replace(Regex("<sup>[^\\n]*?</sup>"),"")
    val years=Regex("""<th>(20\d{2})</th>""").findAll(table.substringBefore("</thead>")).map{it.groupValues[1].toInt()}.toList()
    val out=mutableListOf<String>()
    for(line in table.split("<tr>").drop(1)){
        val cells=line.split("<td>").drop(1)
        if(cells.size!=years.size)continue
        cells.forEachIndexed { i,c->
            val text=plain(c.substringBefore("</td>"))
            val g=Regex("""([A-Z][a-z]+) (\d{1,2})""").find(text)?.groupValues?:return@forEachIndexed
            val m=englishMonths[g[1]]?:return@forEachIndexed
            out.add(LocalDate.of(years[i],m,g[2].toInt()).toString())
        }
    }
    return out.distinct().groupBy{it.take(4)}.values.filter{it.size>=9}.flatten().also{check(it.isNotEmpty())}
}
private fun <T> together(jobs:List<()->T>):List<T?> = runBlocking {
    jobs.map{job->async(Dispatchers.IO){runCatching(job).getOrNull()}}.awaitAll()
}
internal fun exchangeData()=Request("trading",24*60) {
    val (cn,us)=together(listOf({sseDates(remoteText(sseUrl)).also{require(it.isNotEmpty())}},{nyseDates(remoteText(nyseUrl))}))
    check(cn!=null || us!=null)
    obj("cn" to JSONArray(cn.orEmpty()),"us" to JSONArray(us.orEmpty()))
}
internal fun holidays(feed:JSONObject?,cn:Boolean):Set<String> {
    val a=feed?.optJSONArray(if(cn)"cn" else "us")
    val base=if(cn)chinaDates else usaDates
    if(a==null)return base
    val all=List(a.length()){a.optString(it)}
    val years=all.map{it.take(4)}.toSet()
    return base.filter{it.take(4) !in years}.toSet()+all
}
internal data class Trading(val state:String,val transition:Long,val open:Boolean,val known:Boolean,val early:Boolean)
internal fun trading(now:Long,cn:Boolean,off:Set<String>):Trading {
    val zone=if(cn)shanghai else newYork
    val local=Instant.ofEpochMilli(now).atZone(zone)
    val day=local.toLocalDate()
    val early=!cn && day.toString() in halfDates
    val years=off.map{it.take(4)}.toSet()
    fun closed(d:LocalDate)=d.dayOfWeek.value>=6 || d.toString() in off
    fun t(d:LocalDate,h:Int,m:Int)=d.atTime(h,m).atZone(zone).toInstant().toEpochMilli()
    fun schedule(state:String,ms:Long,open:Boolean=false):Trading {
        val next=Instant.ofEpochMilli(ms).atZone(zone).year.toString()
        return Trading(state,ms,open,next in years && day.year.toString() in years,early)
    }
    val close=t(day,if(cn)15 else if(early)13 else 16,0)
    when {
        closed(day) || now>=close->{
            var next=day.plusDays(1)
            while(closed(next))next=next.plusDays(1)
            return schedule(if(closed(day))"休市日" else "已收盘",t(next,9,30))
        }
        now<t(day,9,30)->return schedule("盘前",t(day,9,30))
        cn && now<t(day,11,30)->return schedule("早盘",t(day,11,30),true)
        cn && now<t(day,13,0)->return schedule("午休",t(day,13,0))
        else->return schedule(if(cn && now>=t(day,14,57))"收盘竞价" else "交易中",close,true)
    }
}
internal fun Face.exchanges() {
    val data=feed
    val index=d.n("market")
    val cn=index==0
    val off=holidays(data,cn)
    val state=trading(now,cn,off)
    val color=if(state.open)colors.rising else accent
    strip(listOf("上交所 · A 股","纽交所 · 股票"),64,index){d.set("market" to it)}
    label(state.state+(if(state.early)" · 提前收盘" else ""),26,148,231,22,color,650)
    val closing=when{!state.open->"距开盘";state.state=="早盘"->"距午休";else->"距收盘"}
    label("$closing  "+duration(state.transition-now+999),453,148,210,19,ink,630,right)
    middle((if(cn)"09:30 – 11:30    /    13:00 – 15:00" else if(state.early)"09:30 – 13:00  纽约" else "09:30 – 16:00  纽约"),194,23)
    middle("下一节点  "+briefTime(state.transition)+"  北京时间",231,17,muted)
    middle(when {
        !state.known->"缺少该年度休市表 · 仅按常规周末估算"
        data?.optJSONArray(if(cn)"cn" else "us")?.length().let{it==null || it==0}->"内置休市表 · 常规时段 · 以交易所公告为准"
        else->"常规时段   ·   ${stamp()}   ·   仅供参考"
    },268,14,muted)
    buttons("休市日" to {
        val local=Instant.ofEpochMilli(now).atZone(if(cn)shanghai else newYork).toLocalDate()
        val list=off.filter{it>=local.toString() && LocalDate.parse(it).dayOfWeek.value<6}.sorted()
        pad.read("节假日休市 · 交易所当地时间",if(list.isEmpty())"暂无后续休市数据" else list.take(30).joinToString("\n"))
    },"交易所" to {pad.browse(if(cn)sseUrl else nyseUrl)},"更新日历" to {pad.refreshData(true)})
}

private fun event(title:String,time:ZonedDateTime,from:String,area:Int)=obj("title" to title,"ms" to time.toInstant().toEpochMilli(),"from" to from,"area" to area)
internal fun beaEvents(raw:String):List<JSONObject> {
    val f=DateTimeFormatter.ofPattern("uuuuMMdd'T'HHmmss'Z'")
    return raw.replace("\r\n ","").split("BEGIN:VEVENT").drop(1).mapNotNull {r->
        val at=Regex("""DTSTART:(\d{8}T\d{6}Z)""").find(r)?.groupValues?.get(1)?:return@mapNotNull null
        val name=r.substringAfter("SUMMARY:").substringBefore("\n").trim().replace("\\,",",")
        val title=when{
            name.startsWith("GDP") || name.contains("Gross Domestic Product")->"美国 GDP"
            name.startsWith("Personal Income")->"美国个人收入与支出"
            name.contains("International Trade")->"美国国际贸易"
            name.contains("International Transactions")->"美国国际收支"
            else->return@mapNotNull null
        }
        event(title,LocalDateTime.parse(at,f).atZone(ZoneOffset.UTC),"BEA",2)
    }
}
internal fun fedEvents(raw:String):List<JSONObject> {
    val years=Regex("""(20\d\d) FOMC Meetings""").findAll(raw).toList()
    return buildList {
        for((i,header)in years.withIndex()){
            val year=header.groupValues[1].toInt()
            val block=raw.substring(header.range.last,years.getOrNull(i+1)?.range?.first?:raw.length)
            for(section in block.split("fomc-meeting__month").drop(1)) {
                val month=englishMonths[section.substringAfter("<strong>").substringBefore("</strong>").substringAfter("/")]?:continue
                val line=section.substringAfter("fomc-meeting__date").substringAfter(">").substringBefore("<")
                val day=Regex("""(\d{1,2})-(\d{1,2})""").find(line)?.groupValues?.get(2)?.toInt()?:continue
                val at=runCatching{LocalDate.of(year,month,day).atTime(14,0).atZone(newYork)}.getOrNull()?:continue
                add(event("美联储议息 · 预计",at,"FOMC",2))
            }
        }
    }
}
internal fun ecbEvents(raw:String):List<JSONObject> {
    val f=DateTimeFormatter.ofPattern("dd/MM/uuuu")
    return raw.split("<dt>").mapNotNull{r->
        val name=r.substringAfter("<dd>").substringBefore("</dd>")
        if(!name.contains("monetary policy meeting") || !name.contains("Day 2"))return@mapNotNull null
        val day=runCatching{LocalDate.parse(r.substringBefore("</dt>").trim(),f)}.getOrNull()?:return@mapNotNull null
        event("欧洲央行议息 · 预计",day.atTime(14,15).atZone(frankfurt),"ECB",3)
    }
}
internal fun nbsEvents(raw:String):List<JSONObject> {
    val year=Regex("""(20\d{2})年国家统计局主要统计信息""").find(raw)?.groupValues?.get(1)?.toInt()?:return emptyList()
    val rows=raw.split(Regex("<tr[ >]")).drop(1).map{r->
        r.split(Regex("<td(?=[ >])")).drop(1).map{cell->plain(cell.substringAfter(">").substringBefore("</td>")).replace(" ","").replace("&nbsp;","")}
    }
    return buildList {
        for((r,cells)in rows.withIndex()){
            if(cells.size!=14)continue
            val title=when {
                cells[1].contains("国民经济运行")->"国民经济运行"
                cells[1].contains("采购经理")->"采购经理指数 PMI"
                cells[1].contains("居民消费价格")->"居民消费价格 CPI"
                cells[1].contains("工业生产者价格")->"工业生产者价格 PPI"
                cells[1].contains("社会消费品零售")->"社会消费品零售总额"
                else->continue
            }
            val times=rows.getOrNull(r+1)?:continue
            var j=0
            for(month in 1..12) {
                val days=Regex("""(\d{1,2})/[一二三四五六日]""").findAll(cells[month+1]).toList()
                if(days.isEmpty())continue
                val text=times.getOrNull(j++)?.replace('：',':')?:continue
                val hm=Regex("""(\d{1,2}):(\d\d)""").find(text)?.groupValues?:continue
                for(day in days) {
                    val at=runCatching {LocalDate.of(year,month,day.groupValues[1].toInt()).atTime(hm[1].toInt(),hm[2].toInt()).atZone(shanghai)}.getOrNull()?:continue
                    add(event(title,at,"国家统计局",1))
                }
            }
        }
    }
}
internal fun calendarData()=Request("economic",720) {
    val now=System.currentTimeMillis()
    val sources=together(listOf({nbsEvents(remoteText(blsCn,4*1024*1024))},{beaEvents(remoteText(beaUrl))},
        {fedEvents(remoteText(fedUrl))},{ecbEvents(remoteText(ecbUrl))}))
    val rows=sources.filterNotNull().flatten().filter{it.optLong("ms")>now-86400000L}.distinctBy{it.optString("title")+it.optLong("ms")}.sortedBy{it.optLong("ms")}
    check(rows.isNotEmpty())
    feedRows(rows.take(240),"sources" to sources.count{!it.isNullOrEmpty()})
}
internal fun Face.economicDiary() {
    val data=feed
    val area=d.n("area")
    val list=data?.list().orEmpty().filter{(area==0 || it.optInt("area")==area) && it.optLong("ms")>=now}
    if(data==null)onlineEmpty("官方公布日程")
    else {
        val n=data.optInt("sources")
        label("北京时间  ·  已读取 $n/4 个来源",23,86,266,15,muted)
        label(stamp(),456,86,166,15,muted,520,right)
        if(list.isEmpty())middle("此地区暂无后续日程",187,19,muted)
        list.drop(3*page(list.size,3)).take(3).forEachIndexed{i,r->
            val src=r.optString("from")
            row(100+61*i,r.optString("title"),src,briefTime(r.optLong("ms"))){
                val url=when(src){"国家统计局"->blsCn;"FOMC"->fedUrl;"ECB"->ecbUrl;else->"https://www.bea.gov/news/schedule"}
                pad.ask(r.optString("title"),"北京时间 ${briefTime(r.optLong("ms"))}。议息发布时刻按惯例估计，实际以 $src 通告为准。","查看来源"){pad.browse(url)}
            }
        }
    }
    pager(list.size,3)
    val labels=listOf("全部地区","中国","美国","欧元区")
    btn(labels[area],211,293,130){pad.choose("地区",labels){d.set("area" to it);v.set("page" to 0)}}
    btn("刷新",349,293,111,kind=1){pad.refreshData(true)}
}
