package dev.goldpulse

import kotlinx.coroutines.*
import java.io.File
import java.time.Instant
import java.time.format.DateTimeFormatter

internal suspend fun checkNews(app:IsletsApp,live:Boolean,folder:File,write:(String,Art)->Unit) {
    check(app.packageName.endsWith(".qa"))
    check(spec(119).panel && spec(119).matches("头条") && spec(119).matches("新闻"))
    val shop=Workshop(app,!live)
    val p=Pad(shop,spec(119))
    val desk=p.news
    fun frame(palette:Palette=Palette.Light)=Face(p,System.currentTimeMillis(),palette).render().also { art->
        check(art.targets.map{it.key}.distinct().size==art.targets.size)
        for(t in art.targets)check(t.x>=0 && t.y>=0 && t.x+t.w<=WW && t.y+t.h<=WH){"outside $t"}
    }
    fun tap(label:String){
        val board=frame()
        val hit=board.targets.firstOrNull{it.label==label}?:error("Missing $label")
        board.tap(hit.key)
    }
    try {
        if(live){
            desk.filter("焦点","全部")
            p.refreshData(true)
            withTimeout(45000){checkNotNull(p.netJob).join()}
            check(p.v.s("failure").isBlank()){p.v.s("failure")}
            val now=System.currentTimeMillis()
            val all=desk.items()
            check(all.isNotEmpty() && all.all { newsLink(it.url) && it.at in (now-NEWS_DAY-60000)..now })
            check(all.map { it.url }.distinct().size==all.size)
            if(desk.stories(now).isEmpty())desk.setWindow(true)
            frame().newsImage?.let { desk.loadImage(it) }
            val report=File(folder,"news.txt")
            report.writeText("rows="+all.size+" failed="+p.d.sub("feed")?.optInt("failed")+" image="+(desk.cover!=null)+
                "\nsources="+all.groupingBy{it.source}.eachCount()+
                "\nregions="+all.groupingBy{it.area}.eachCount()+
                "\nchannels="+all.groupingBy{it.label}.eachCount()+"\n")
            write("newsLive",frame())
            write("newsNight",frame(Palette.Dark))
            if(frame().targets.any { it.label=="快速跳页" }){
                tap("快速跳页")
                write("newsPages",frame())
                tap("第1页")
            }
            tap("选择地区")
            write("newsRegions",frame())
            val stories=desk.stories(now)
            check(newsScopes.drop(1).sumOf { scope->stories.count { it.inRegion(scope) } }==stories.size)
            tap("未标明")
            check(desk.stories(now).toSet()==stories.filter { it.area.isEmpty() }.toSet())
            tap("选择地区");tap("全部")
            tap(desk.stories(now).first().title)
            write("newsBrief",frame())
            tap("返回")
            tap("最新")
            write("newsLatest",frame())
            tap("科技")
            write("newsTech",frame(Palette.Dark))
            tap("焦点")
            return
        }
        val now=System.currentTimeMillis()
        val stamp=DateTimeFormatter.RFC_1123_DATE_TIME.format(Instant.ofEpochMilli(now-10000).atZone(shanghai))
        val xml="""<rss><channel><item><title>北京铁路</title><link>https://www.chinanews.com.cn/sh/1.shtml</link>
          <description><![CDATA[<b>一班</b>  列车]]></description><pubDate>$stamp</pubDate></item>
          <item><title>其他</title><link>https://bad.example</link><pubDate>$stamp</pubDate></item></channel></rss>"""
        val partial=newsRequest(null){ url->if(url.endsWith("society.xml"))xml else throw java.io.IOException() }.load()
        check(partial.getInt("failed")>0 && partial.list().single().getString("summary")=="一班 列车")
        check(runCatching{newsRequest(partial){""}.load()}.isFailure)
        check(!newsLink("https://news.cctv.com.example.com/x") && !newsLink("http://news.cctv.com/x"))
        check(!newsLink("https://user@news.cctv.com/x") && !newsLink("https://example.com/1.jpg",true))
        check(runCatching{cctvStories("unexpected({})","china")}.isFailure)
        write("newsEmpty",frame())
        p.example()
        write("newsDemo",frame())
        write("newsDemoNight",frame(Palette.Dark))
        tap("下一页");check(desk.page==1)
        tap("快速跳页");tap("第1页");check(desk.page==0)
        tap("快速跳页");tap("第2页");check(desk.page==1)
        tap("上一页");check(desk.page==0)
        tap("财经");tap("选择地区");tap("上海")
        check(desk.region=="上海" && desk.channel=="财经")
        val title=desk.stories(System.currentTimeMillis()).single().title
        tap(title)
        tap("加入稍后读")
        check(NewsDesk(p).saved.single().title==title)
        write("newsArticle",frame())
        tap("返回");tap("稍后读")
        write("newsSaved",frame())
        tap(title);tap("移出稍后读");tap("返回");tap("返回")
        check(NewsDesk(p).saved.isEmpty())
        tap("体育");tap("清除筛选");check(desk.region=="全部")
        tap("搜索新闻");check(p.edit!!.save("卫星")==null);p.edit=null
        check(desk.stories(System.currentTimeMillis()).size==1)
        tap("清除搜索")
        tap("时间范围");tap("近24小时");check(desk.rolling)
        tap("时间范围");tap("今天");check(!desk.rolling)
        tap("选择地区");tap("国际")
        check(frame().targets.any{it.label.contains("珊瑚礁")})
        tap("选择地区");tap("全部")
        val first=desk.stories(System.currentTimeMillis()).first().title
        tap(first);tap("下一篇");check(desk.index==1)
        p.d.set("feed" to partial)
        tap("上一篇");check(desk.reading.first().title==first)
        tap("返回")
        p.v.set("failure" to "连接失败")
        check(frame().targets.isNotEmpty())
        p.example()
        tap("最新")
        val before=desk.stories(System.currentTimeMillis())
        tap(before[3].title)
        val inserted=before.first().copy(url="https://example.com/6",title="新增报道")
        p.d.set("feed" to feedRows((listOf(inserted)+before).map { it.toRecord() }))
        tap("返回")
        check(desk.page==1 && frame().targets.any { it.label==before[3].title })
    } finally {p.close()}
}
