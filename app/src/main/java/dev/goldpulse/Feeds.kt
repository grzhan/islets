package dev.goldpulse

import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.URI
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*

internal fun Face.feeds() {
    when(id) {
        61->subscriptions()
        62->project()
        63->watchlist()
        64->exchanges()
        65->economicDiary()
        66->assets()
        67->recurring()
        68->budget()
        69->scores()
        70->shows()
    }
}
private val feedFormat=DateTimeFormatter.ofPattern("MM/dd HH:mm").withZone(shanghai)
internal fun briefTime(ms:Long):String=if(ms>0)feedFormat.format(Instant.ofEpochMilli(ms))else "待定"
private fun parseRssDate(s:String)=runCatching {ZonedDateTime.parse(s,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()}
    .recoverCatching { Instant.parse(s).toEpochMilli() }.recoverCatching { OffsetDateTime.parse(s).toInstant().toEpochMilli() }.getOrDefault(0L)

internal fun rssEntries(xml:String,url:String,withSummary:Boolean=false):List<JSONObject> {
    require(!xml.contains("<!DOCTYPE",true) && !xml.contains("<!ENTITY",true))
    val parser=Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES,true)
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL,false)
    parser.setInput(xml.reader())
    val host=URI(url).host
    var depth=0;var title="";var link="";var at=0L
    var tag="";var summary=""
    val content=StringBuilder()
    val news=mutableListOf<JSONObject>()
    while(parser.next()!=XmlPullParser.END_DOCUMENT && news.size<32) {
        when(parser.eventType) {
            XmlPullParser.START_TAG->{
                val name=parser.name.lowercase()
                if(depth==0 && name in listOf("item","entry")){
                    depth=parser.depth;title="";link="";at=0L;summary=""
                }else if(depth!=0 && parser.depth==depth+1) {
                    tag=name;content.clear()
                    if(name=="link" && parser.getAttributeValue(null,"rel") in listOf(null,"alternate"))
                        parser.getAttributeValue(null,"href")?.let{link=it}
                }
            }
            XmlPullParser.TEXT->if(depth>0 && content.length<4096)content.append(parser.text.take(4096))
            XmlPullParser.END_TAG->if(depth>0) {
                if(parser.depth==depth+1) {
                    val text=content.toString().trim()
                    when(tag) {
                        "title"->title=text.replace(Regex("<[^>]{1,256}>"),"").take(256)
                        "link"->if(text.isNotEmpty())link=text
                        "description","summary"->if(withSummary)summary=text
                        "pubdate","date","published","updated"->if(at==0L)at=parseRssDate(text)
                    }
                    tag=""
                }
                if(parser.depth==depth) {
                    val resolved=runCatching {if(link.isNotEmpty())URI(url).resolve(link).toString()else ""}.getOrNull()
                    if(title.isNotBlank() && resolved!=null && validHttps(resolved)){
                        val entry=obj("title" to title,"url" to resolved,"ms" to at,"from" to host)
                        if(withSummary)entry.put("summary",summary)
                        news.add(entry)
                    }
                    depth=0
                }
            }
        }
    }
    return news
}
internal fun Record.urls()=if(b("custom"))strings("urls")else listOf("https://www.ithome.com/rss/")
internal fun rss(sources:List<String>)=if(sources.isEmpty())null else Request(sources.joinToString("\n"),30) {
    val news=mutableListOf<JSONObject>()
    var failed=0
    for(url in sources) {
        val part=runCatching{rssEntries(remoteText(url),url)}.getOrNull()
        if(part.isNullOrEmpty())failed++ else news+=part
    }
    check(news.isNotEmpty())
    feedRows(news.distinctBy{it.optString("url")}.sortedByDescending{it.optLong("ms")}.take(84),"failed" to failed)
}
private fun Face.subscriptions() {
    val urls=d.urls()
    val entries=feed?.list().orEmpty()
    val lost=feed?.optInt("failed")?:0
    if(urls.isEmpty())empty("从感兴趣的话题开始","添加一个 HTTPS 订阅地址")
    else if(entries.isEmpty())onlineEmpty("RSS / Atom")
    else {
        label("${urls.size} 个源   ·   ${entries.size} 条"+if(lost>0)"   ·   $lost 个失败" else "",24,86,284,15,muted)
        label(stamp(),455,86,156,15,muted,550,right)
        entries.drop(page(entries.size,3)*3).take(3).forEachIndexed{i,r->
            val y=97+i*63
            val ms=r.optLong("ms")
            box(20,y,440,58)
            label(r.optString("title"),33,y+25,408,18,ink,620)
            label(r.optString("from")+(if(ms>0)"   ·   "+briefTime(ms)else ""),33,y+47,401,14,accent)
            action("打开文章",20,y,440,58) {
                val url=r.optString("url")
                pad.ask("在浏览器打开？",r.optString("title")+"\n"+URI(url).host,"阅读原文"){pad.browse(url)}
            }
        }
    }
    fun change(next:List<String>){d.set("custom" to true,"urls" to next);pad.clearFeed();pad.refreshData(true)}
    pager(entries.size,3)
    btn("订阅源",216,293,123){
        pad.choose("订阅源",listOf("＋ 新增订阅")+urls.map{URI(it).host}){j->
            if(j==0){
                if(urls.size>=6)pad.toast("最多六个源")else pad.edit=Draft("订阅源 · HTTPS",limit=800,hint="https://…/feed.xml"){
                    val s=it.trim()
                    when{!validHttps(s)->"请输入有效 HTTPS 地址";s in urls->"已添加";else->{change(urls+s);null}}
                }
            }else pad.ask("移除此订阅？",urls[j-1],"移除"){change(urls.removed(j-1))}
        }
    }
    btn("刷新",347,293,113,kind=1){pad.refreshData(true)}
}
private val gitTabs=listOf("版本","提交","议题")
internal fun Record.repo()=s("repo","JetBrains/kotlin")
internal fun projects(repo:String,tab:Int)=Request("git/$repo/$tab",30) {
    val last=listOf("releases?per_page=2","commits?per_page=10","issues?state=open&per_page=20")[tab]
    val data=JSONArray(download("https://api.github.com/repos/$repo/$last",5*1024*1024,15500).decodeToString())
    val list=(0 until data.length()).mapNotNull{i->
        val r=data.getJSONObject(i)
        if(tab==2 && r.has("pull_request"))return@mapNotNull null
        val title=when(tab) {
            0->r.optString("name").takeIf{it.isNotBlank() && it!="null"}?:r.getString("tag_name")
            1->r.getJSONObject("commit").optString("message").lineSequence().first()
            else->"#${r.optInt("number")} "+r.optString("title")
        }
        val date=when(tab) {
            0->r.optString("published_at")
            1->r.getJSONObject("commit").getJSONObject("author").optString("date")
            else->r.optString("created_at")
        }
        obj("title" to title.take(256),"url" to r.getString("html_url"),"at" to parseRssDate(date))
    }
    feedRows(list)
}
private fun Face.project() {
    val repo=d.repo()
    val data=feed
    val list=data?.list().orEmpty()
    val tab=d.n("tab")
    label(repo,23,84,277,18,ink,620)
    label(stamp(),457,84,162,15,muted,520,right)
    strip(gitTabs,94,tab){i->if(tab!=i){d.set("tab" to i);pad.clearFeed();pad.refreshData(true)}}
    if(list.isEmpty()) {
        middle(when{data!=null->"暂无公开记录";v.b("loading")->"正在访问 GitHub";else->v.s("failure","请检查仓库或刷新")},211,19,muted)
    }
    list.drop(page(list.size,2)*2).take(2).forEachIndexed {i,r->
        row(151+i*65,r.optString("title"),"GitHub  ·  "+briefTime(r.optLong("at"))){
            pad.ask("打开 GitHub",r.optString("title"),"查看"){pad.browse(r.optString("url"))}
        }
    }
    pager(list.size,2)
    btn("换仓库",215,293,125){pad.edit=Draft("公开仓库",repo,160,hint="组织名/项目名") {s->
        val key=s.trim().removePrefix("https://github.com/").trim('/')
        if(!Regex("[A-Za-z0-9_-]{1,52}/[A-Za-z0-9_][A-Za-z0-9_.-]{0,100}").matches(key))"请使用 组织名/项目名"
        else{d.set("repo" to key);pad.clearFeed();pad.refreshData(true);null}
    }}
    btn("刷新",348,293,112,kind=1){pad.refreshData(true)}
}
internal fun Record.tickers()=strings("tickers").ifEmpty{listOf("1.000001","0.399001","100.HSI","105.AAPL","105.NVDA","1.000300")}
internal fun prices(keys:List<String>)=Request("east/"+keys.joinToString(","),3) {
    val url="https://push2.eastmoney.com/api/qt/ulist.np/get?secids="+keys.joinToString(",")+"&fields=f2,f3,f12,f13,f14,f124&fltt=2"
    val raw=JSONObject(remoteText(url)).getJSONObject("data").getJSONArray("diff")
    val data=(0 until raw.length()).mapNotNull{i->
        val r=raw.getJSONObject(i);val k="${r.optInt("f13")}.${r.optString("f12")}"
        if(k !in keys || !r.optDouble("f2").isFinite() || !r.optDouble("f3").isFinite())null
        else obj("symbol" to k,"name" to r.optString("f14"),"price" to r.optDouble("f2"),"pct" to r.optDouble("f3"),"time" to r.optLong("f124")*1000L)
    }
    check(data.isNotEmpty());feedRows(data)
}
private fun Face.watchlist() {
    val data=feed
    val list=data?.list().orEmpty().sortedByDescending{it.optDouble("pct")}
    val keys=d.tickers()
    if(list.isEmpty())onlineEmpty("东方财富")
    else {
        label("东方财富 · 延迟不定 · ${list.size}/${keys.size}",23,87,265,15,muted)
        label(stamp(),456,87,172,15,muted,530,right)
        list.drop(page(list.size,3)*3).take(3).forEachIndexed{i,r->
            val y=97+i*62
            val percent=r.optDouble("pct")
            val k=r.optString("symbol")
            val name=r.optString("name")
            val at=briefTime(r.optLong("time"))
            box(20,y,440,56)
            label(name,35,y+23,172,19,ink,640)
            label(k.substringAfter('.')+" · $at",35,y+46,198,14,muted)
            label(fmt(r.optDouble("price"),3),334,y+34,111,19,ink,580,right)
            label((if(percent>0)"+" else "")+fmt(percent,2)+"%",445,y+34,102,18,if(percent>0)colors.rising else if(percent<0)colors.alertInk else muted,620,right)
            action("报价时间",20,y,440,56){pad.read(name,"标识 $k\n北京时间 $at\n原市场计价，延迟随市场和授权变化，仅供参考。")}
        }
    }
    fun change(next:List<String>){d.set("tickers" to next);pad.clearFeed();pad.refreshData(true)}
    pager(list.size,3)
    btn("自选",214,293,119){
        pad.choose("自选行情",listOf("＋ 添加","移除代码","还原默认")){i->
            when(i){
                0->if(keys.size>=30)pad.toast("最多 30 项")else {
                    val labels=listOf("沪市","深市","港股","港股指数","纳斯达克","纽交所")
                    val ids=listOf("1","0","116","100","105","106")
                    pad.choose("选择市场",labels){j->
                        pad.edit=Draft(labels[j]+"代码",limit=15,hint=listOf("600519","000001","00700","HSI","AAPL","KO")[j]){t->
                            val symbol=t.trim().uppercase()
                            val key=ids[j]+"."+symbol
                            if(!Regex("[A-Z0-9_-]{1,15}").matches(symbol))"代码格式不符"
                            else if(key in keys)"已经添加" else {change(keys+key);null}
                        }
                    }
                }
                1->pad.choose("移除自选",keys){j->if(keys.size==1)pad.toast("请保留一项")else pad.remove(keys[j]){change(keys.removed(j))}}
                else->pad.ask("还原默认自选？"){change(emptyList())}
            }
        }
    }
    btn("刷新",341,293,119,kind=1){pad.refreshData(true)}
}

private val tournaments=listOf("英超" to "en.1","德甲" to "de.1","西甲" to "es.1","意甲" to "it.1","法甲" to "fr.1")
private val countries=listOf("London","Berlin","Madrid","Rome","Paris")
internal fun football(league:Int):Request {
    val zone=ZoneId.of("Europe/"+countries[league])
    val today=LocalDate.now(zone)
    val season=if(today.monthValue>=7)today.year else today.year-1
    return Request("league$league-$season",120) {
        val path="$season-${(season+1)%100}/${tournaments[league].second}.json"
        val raw=runCatching {
            val response=JSONObject(remoteText("https://api.github.com/repos/openfootball/football.json/contents/$path"))
            check(response.getString("encoding")=="base64")
            android.util.Base64.decode(response.getString("content"),android.util.Base64.DEFAULT).decodeToString()
        }.recoverCatching {remoteText("https://cdn.jsdelivr.net/gh/openfootball/football.json@master/$path")}.getOrElse {
            remoteText("https://raw.githubusercontent.com/openfootball/football.json/master/$path")
        }
        val obj=JSONObject(raw)
        val rows=obj.list("matches").mapNotNull{m->
            val date=dateOf(m.optString("date"))?:return@mapNotNull null
            val time=runCatching{LocalTime.parse(m.optString("time").take(5))}.getOrNull()
            val at=date.atTime(time?:LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
            val result=m.optJSONObject("score")?.optJSONArray("ft")
            obj("a" to m.optString("team1"),"b" to m.optString("team2"),"ms" to at,
                "date" to date.toString(),"exact" to (time!=null),"score" to if(result!=null && result.length()==2)"${result.optInt(0)} : ${result.optInt(1)}" else "")
        }.sortedBy{it.optLong("ms")}
        check(rows.isNotEmpty());scoresFromCsv(league,season,rows)
    }
}
private fun Face.scores() {
    val league=d.n("league")
    val rows=feed?.list().orEmpty()
    val teams=rows.flatMap{listOf(it.optString("a"),it.optString("b"))}.distinct().sorted()
    val club=d.s("team$league")
    val list=rows.filter{club.isBlank() || it.optString("a")==club || it.optString("b")==club}
    val before=list.filter{it.optString("score").isNotBlank()}.reversed()
    val after=list.filter{it.optLong("ms")>=now && it.optString("score").isBlank()}
    if(rows.isEmpty())onlineEmpty("OpenFootball")
    else {
        label(club.ifEmpty{"全部球队"},25,86,248,18,ink,650)
        label(stamp(),454,86,186,14,muted,520,right)
        fun match(y:Int,r:JSONObject?,title:String,all:List<JSONObject>){
            box(20,y,440,72)
            if(r==null)middle("暂无$title",y+43,17,muted)
            else {
                val t=if(r.optBoolean("exact"))briefTime(r.optLong("ms"))+" 北京" else r.optString("date")+" 当地 · 时间待定"
                middle("$title    ·    $t",y+23,15,muted)
                middle(r.optString("a"),y+53,17,ink,158,107)
                middle(r.optString("score").ifEmpty{"VS"},y+54,23,accent,83,240)
                middle(r.optString("b"),y+53,17,ink,158,372)
                action(title,20,y,440,72) {
                    pad.read(title,all.take(10).joinToString("\n"){m->
                        (if(m.optBoolean("exact"))briefTime(m.optLong("ms")) else m.optString("date")+" 当地")+"   "+m.optString("a")+" "+m.optString("score").ifEmpty{" / "}+" "+m.optString("b")
                    })
                }
            }
        }
        match(96,after.firstOrNull(),"接下来",after)
        match(175,before.firstOrNull(),"已有赛果",before)
        middle(if((feed?.optInt("matched")?:0)>0)"OpenFootball / Football-Data.co.uk · 比分有延迟" else "OpenFootball · 可能缺少近期赛果",272,14,muted)
    }
    buttons(tournaments[league].first+" ▾" to {
        pad.choose("欧洲足球",tournaments.map{it.first}){d.set("league" to it);pad.clearFeed();pad.refreshData(true)}
    },"关注球队" to {pad.choose("选择球队",listOf("全部球队")+teams){d.set("team$league" to if(it==0)"" else teams[it-1])}},"刷新" to {pad.refreshData(true)})
}
internal fun Record.follows()=strings("titles")
internal fun television(titles:List<String>):Request? {
    if(titles.isEmpty())return null
    return Request("tv/"+titles.joinToString("\n"),360) {
        val rows=titles.map { q->
            runCatching {
                val tv=JSONObject(remoteText("https://api.tvmaze.com/singlesearch/shows?q=${enc(q)}&embed=nextepisode",512*1024))
                val episode=tv.optJSONObject("_embedded")?.optJSONObject("nextepisode")
                val at=episode?.optString("airstamp")?.let(::parseRssDate)?:0L
                val num=if(episode==null)"" else "S${episode.optInt("season")} E${episode.optInt("number")}"
                obj("key" to q,"name" to tv.getString("name"),"url" to tv.getString("url"),
                    "episode" to num,"at" to at,"ended" to (tv.optString("status")=="Ended"))
            }.getOrElse{obj("name" to q,"key" to q,"failed" to true)}
        }.sortedBy{it.optLong("at").takeIf{it>0}?:Long.MAX_VALUE}
        check(rows.any{!it.optBoolean("failed")});feedRows(rows)
    }
}
private fun Face.shows() {
    val saved=d.follows()
    val list=feed?.list().orEmpty().ifEmpty{saved.map{obj("name" to it,"key" to it,"failed" to true)}}
    fun replace(t:List<String>){d.set("titles" to t);pad.clearFeed();pad.refreshData(true)}
    if(list.isEmpty())empty("在追哪部剧？","输入英文剧名，通过 TVmaze 匹配播出日程")
    else {
        label("TVmaze · 北京时间",25,83,202,15,muted)
        action("TVmaze",22,58,208,34){pad.browse("https://www.tvmaze.com")}
        label(if(v.s("failure").isBlank())stamp() else "未匹配或网络异常",453,83,190,15,muted,560,right)
        list.drop(3*page(list.size,3)).take(3).forEachIndexed{i,r->
            val q=r.optString("key");val p="watched:$q"
            val next=when{
                r.optBoolean("failed")->if(v.b("loading"))"匹配中" else "请核对剧名与网络"
                r.optBoolean("ended")->"已完结"
                r.optLong("at")<=0->"暂无下集时间"
                else->"${r.optString("episode")}   ${briefTime(r.optLong("at"))}"
            }
            row(99+61*i,r.optString("name"),next,d.s(p,"记进度")){
                pad.choose(r.optString("name"),listOf("已看到","TVmaze 详情","重新匹配","取消追剧")){
                    when(it){
                        0->pad.input("观看进度",d.s(p),24,hint="如 S2 E3"){x->d.set(p to x)}
                        1->pad.browse(r.optString("url","https://www.tvmaze.com/search?q=${enc(q)}"))
                        2->pad.refreshData(true)
                        else->pad.remove(q){d.set(p to null);replace(saved-q)}
                    }
                }
            }
        }
    }
    pager(list.size,3)
    btn("刷新",214,293,104){pad.refreshData(true)}
    btn("＋ 追剧",327,293,133,kind=1){
        if(saved.size>=8)pad.toast("最多追踪 8 部")else pad.input("剧名 · 优先用英文",limit=72){q->
            if(saved.any{it.equals(q,true)})pad.toast("已添加此剧")else replace(saved+q)
        }
    }
}
