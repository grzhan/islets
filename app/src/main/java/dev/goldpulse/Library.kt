package dev.goldpulse

import android.graphics.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlin.math.*

private fun Art.libraryButton(key:String,title:String,x:Int,y:Int,width:Int,selected:Boolean=false,h:Int=44,sz:Int=17) {
    rect(x.toFloat(),y.toFloat(),width.toFloat(),h.toFloat(),h*.5f,if(selected)colors.selectedFill else colors.buttonFill)
    fitText(title,x+width*.5f,y+h*.5f+sz*.35f,width-10f,sz.toFloat(),
        if(selected)colors.onAccent else colors.primaryText,620,center)
    hit(key,title,x,y,width,h)
}
private fun Art.demo(shop:Workshop,w:WidgetSpec,x:Int,y:Int,width:Int) {
    val sample=Pad(Workshop(shop.app,true),w)
    sample.example()
    val preview=Face(sample,System.currentTimeMillis(),colors).render()
    g.save()
    g.translate(x.toFloat(),y.toFloat())
    g.scale(width/WW.toFloat(),width/WW.toFloat())
    g.drawPicture(checkNotNull(preview.picture))
    g.restore()
    sample.close()
}
private fun Art.libraryTile(shop:Workshop,w:WidgetSpec,x:Int,y:Int,showPreview:Boolean,legacy:()->Bitmap) {
    val inUse=shop.inUse(w)
    val owner=if(shop.app.groups.enabled)shop.app.groups.owner(w.key) else null
    val accent=colors.accent(w.category)
    g.save();g.translate(x.toFloat(),y.toFloat())
    tint(0f,0f,278f,145f,23f,colors.tone("F4F5F6","3A3C42"),colors.tone("E8EAED","292C31"))
    rect(1f,1f,276f,143f,22f,if(inUse)fade(accent,195) else colors.rim,if(inUse)1.8f else 1f)
    if(showPreview) {
        if(w.volume){
            sceneImage(shop.app,w.id,0,10,15,150,115,15)
        }else if(w.legacy!=null){
            val i=w.id-101
            val left=thumbX(i);val top=thumbY(i)
            clip(10f,18f,150f,109f,12f)
            g.drawBitmap(legacy(),Rect(left*2,top*2,(left+THUMB_W)*2,(top+THUMB_H)*2),RectF(10f,18f,160f,127f),Paint(Paint.FILTER_BITMAP_FLAG))
            g.restore()
        }else demo(shop,w,10,16,150)
        fitText(if(w.remoteModel)"按需下载" else if(w.volume)"立体窗口" else if(w.id in sceneIds)"3D" else w.requirement,171f,37f,60f,14f,accent,610)
        val name=wrapLines(w.title,100,17)
        name.take(2).forEachIndexed { i,s->fitText(s,170f,if(name.size==1)76f else 64f+i*21,102f,17.5f,colors.primaryText,660) }
    }else {
        rect(14f,13f,42f,42f,14f,fade(accent,29))
        glyph(w.id,35f,34f,24f,accent)
        fitText(w.title,66f,41f,157f,20f,colors.primaryText,670)
        val lines=wrapLines(w.description.trimEnd('。'),242,15)
        for((j,s)in lines.take(2).withIndex())fitText(s,17f,77f+j*20,246f,15f,colors.secondaryText,510)
        val kind=when{
            w.remoteModel->"按需下载"
            w.requirement=="离线"->shelves[w.category]
            else->w.requirement
        }
        fitText(w.id.toString().padStart(2,'0')+"   /   "+kind,17f,127f,147f,14f,accent,610)
    }
    val saved=w.key in shop.favorites
    star(249f,32f,11.5f,saved)
    val title=when{
        w.volume->if(inUse)"收起" else "＋ 摆放"
        !shop.app.groups.enabled->if(inUse)"已打开" else "＋ 打开"
        owner!=null->owner.title
        else->"＋ 分组"
    }
    rect(170f,103f,96f,35f,18f,if(inUse)colors.selectedFill else colors.buttonFill)
    text(title,218f,127f,16f,if(inUse)colors.onAccent else colors.primaryText,620,center)
    g.restore()
    hit("view/${w.id}",w.title,x,y,278,145)
    hit("fav/${w.id}",if(saved)"取消收藏" else "收藏",x+221,y+3,54,54)
    hit("use/${w.id}",if(inUse)"管理"+w.title else title+w.title,x+161,y+99,115,45)
}

internal fun libraryArt(shop:Workshop,theme:Palette=shop.app.colors,gr:Groups=shop.app.groups):Art=Art(900,568,theme,true).apply {
    val app=shop.app
    val detail=shop.detail
    val msg=shop.message.ifEmpty { if(gr.enabled)gr.note else app.warning }
    val mode=if(gr.enabled)"分组模式" else "独立模式"
    hubSurface()
    libraryButton("back",if(detail>0)"‹  组件库" else "‹  浮岛",21,18,110,false,48,18)
    if(detail>0) {
        val w=spec(detail)
        val accent=colors.accent(w.category)
        text(shelves[w.category],154f,49f,21f,colors.primaryText,650)
        text("№ "+w.id.toString().padStart(2,'0'),261f,49f,18f,colors.secondaryText,580)
        libraryButton("fav/$detail",if(w.key in shop.favorites)"已收藏" else "收藏",630,18,114,w.key in shop.favorites,48)
        libraryButton("hide","收起",755,18,122,false,48)
        tint(20f,86f,536f,448f,27f,colors.tone("ACFFFFFF","39000000"),colors.tone("66FFFFFF","17000000"))
        val old=w.legacy
        if(w.volume){
            sceneImage(app,w.id,0,43,103,490,382,23)
        }else if(old?.isTape==true) {
            val shelf=app.market(old)
            val image=tapePicker(theme,shelf,0,0,"",shelf.defaults)
            g.save();g.translate(39f,117f);g.scale(.78f,.78f)
            g.drawPicture(checkNotNull(image.picture));g.restore()
        } else if(old==Island.Clock) {
            val d=app.daily
            val gallery=Art(400,400,theme,true).apply {
                dialGallery(java.time.ZonedDateTime.now(d.clockZone),d.dial)
                picture!!.endRecording()
            }
            g.save();g.translate(101f,103f);g.scale(.93f,.93f)
            g.drawPicture(checkNotNull(gallery.picture));g.restore()
        } else if(old!=null) {
            val main=hubArt(app,System.currentTimeMillis(),true,theme)
            val i=old.ordinal
            val x=thumbX(i);val y=thumbY(i)
            g.drawBitmap(main.bmp,Rect(x*2,y*2,(x+THUMB_W)*2,(y+THUMB_H)*2),RectF(72f,126f,504f,455f),Paint(Paint.FILTER_BITMAP_FLAG))
        } else {
            demo(shop,w,48,111,WW)
        }
        val caption=when {
            w.volume->"立体窗口   ·   可从不同方向观赏"
            old==null->"示例预览"
            old.isTape->"可选标的  ·  共 "+listings(old).size+" 个预置"
            old==Island.Clock->"九款表盘"
            else->"缩略预览"
        }
        text(caption,288f,509f,16f,colors.secondaryText,550,center)
        rect(588f,100f,67f,67f,22f,fade(accent,32))
        glyph(w.id,621.5f,133.5f,38f,accent)
        fitText(w.title,588f,213f,286f,27f,colors.primaryText,740)
        val requirement=if(w.remoteModel)"首次联网" else w.requirement
        text(requirement+"    /    "+if(w.volume)"立体窗口" else mode,588f,248f,16f,accent,610)
        wrapLines(w.description,279,19).take(4).forEachIndexed { i,s->
            fitText(s,588f,292f+i*28,282f,19f,colors.secondaryText)
        }
        if(w.volume){
            val placed=shop.inUse(w)
            val tip=when {
                !w.remoteModel->"独立摆放，不占分组位置"
                w.id==113 || w.id==117->"每款单独下载，缓存后可离线用"
                else->"首次摆放时下载，缓存后可离线用"
            }
            text(tip,588f,429f,16f,colors.secondaryText,540)
            libraryButton("use/$detail",if(placed)"收起摆件" else "＋  摆放到空间",582,450,293,!placed,57,19)
        }else if(gr.enabled) {
            val owner=gr.owner(w.key)
            val change=gr.actions.recent()?.takeIf { it.card.key==w.key }
            text(if(owner==null)"添加到分组" else "当前在"+owner.title,588f,431f,16f,colors.primaryText,530)
            if(change!=null)libraryButton("undoChange","撤销",785,397,88,false,45,16)
            for(r in Rail.entries) {
                val x=584+r.ordinal*100
                when {
                    owner==r->{
                        rect(x.toFloat(),452f,93f,55f,27f,fade(colors.alertInk,28))
                        text("移出",x+46.5f,486f,17f,colors.alertInk,640,center)
                        hit("remove/"+r.ordinal,"移出",x,452,93,55)
                    }
                    gr.tiles(r).size>=LIMIT->{
                        rect(x.toFloat(),452f,93f,55f,27f,fade(colors.quietText,15))
                        text(r.title.take(2)+"已满",x+46.5f,485f,16f,colors.quietText,580,center)
                    }
                    else->libraryButton("assign/"+r.ordinal,r.title,x,452,93,false,55)
                }
            }
        } else {
            val on=shop.inUse(w)
            libraryButton("use/$detail",if(on)"关闭窗口" else "＋  打开独立窗口",582,450,293,!on,57,19)
        }
        fitText(msg,587f,540f,291f,15f,colors.alertInk)
    } else {
        val list=shop.collect()
        val query=shop.query
        text("组件库",151f,51f,26f,colors.primaryText,710)
        text(widgets.size.toString(),242f,50f,17f,colors.secondaryText,620)
        rect(290f,18f,269f,48f,24f,colors.buttonFill)
        dot(316f,40f,7.5f,colors.secondaryText,2f)
        line(322f,46f,328f,52f,colors.secondaryText,2.4f)
        fitText(query.ifEmpty {"搜索名称、功能或编号"},341f,48f,if(query.isEmpty())203f else 163f,16f,colors.secondaryText)
        hit("search","搜索组件",290,18,269,48)
        if(query.isNotBlank()) {
            text("×",534f,50f,25f,colors.primaryText,550,center)
            hit("reset","重置搜索",508,18,51,48)
        }
        libraryButton("filter/-2","收藏  "+shop.favorites.size,571,18,119,shop.shelf==-2 && query.isBlank(),48)
        libraryButton("filter/-3","已使用  "+widgets.count(shop::inUse),701,18,176,shop.shelf==-3 && query.isBlank(),48)
        val tabs=listOf(-1,-4)+shelves.indices.toList()
        tabs.forEachIndexed { i,n->
            val first=i<7
            val step=124
            val x=20+(if(first)i else i-7)*step
            val s=when(n){-1->"精选";-4->"全部";else->shelves[n]}
            libraryButton("filter/$n",s,x,if(first)80 else 129,step-8,shop.shelf==n && query.isBlank(),42,16)
        }
        val pages=max(1,(list.size+5)/6)
        val page=shop.page.coerceIn(0,pages-1)
        val preview=shop.memory.b("showPreview",(shop.shelf==-1 || shop.shelf==11) && query.isBlank())
        val old by lazy { hubArt(app,System.currentTimeMillis(),true,theme).bmp }
        for((i,w) in list.drop(page*6).take(6).withIndex())libraryTile(shop,w,20+i%3*291,183+i/3*155,preview){old}
        if(list.isEmpty()){
            text(when {query.isNotEmpty()->"没找到匹配的组件";shop.shelf==-2->"点卡片右上角的星标收藏";else->"当前模式还没有使用组件"},
                450f,302f,24f,colors.primaryText,640,center)
            libraryButton("filter/-4","浏览全部",372,336,156,true)
        }
        val waiting=shop.record(90).unsealed(System.currentTimeMillis())
        if(waiting>0 && msg.isBlank())libraryButton("view/90","时间胶囊 · $waiting 封信可以拆开",21,499,340,true,48)
        else fitText(msg.ifEmpty { "$mode   ·   ${list.size} 个组件   ·   "+if(preview)"示例预览" else "点卡片看详情" },25f,532f,348f,16.5f,
            if(msg.isEmpty())colors.secondaryText else colors.alertInk,560)
        libraryButton("preview",if(preview)"看介绍" else "看预览",381,499,130,false,48)
        if(pages>1) {
            libraryButton("prev","上一页",540,499,114,false,48)
            text("${page+1} / $pages",707f,530f,18f,colors.primaryText,650,center)
            libraryButton("next","下一页",761,499,116,false,48)
        }
    }
    frame();picture!!.endRecording()
}

@Composable
internal fun Library(app:IsletsApp,modifier:Modifier,restoring:Boolean) {
    val nav=LocalSpatialNavigator.current
    val shop=app.workshop
    val gs=app.groups
    val host=app.hub
    val art by remember(shop) { derivedStateOf { libraryArt(shop) } }
    Box(modifier.size(900.dp,568.dp)) {
        CanvasPanel(art,Modifier,"浮岛组件库"){key->
            if(restoring || !app.restored || gs.switching)return@CanvasPanel
            shop.message="";app.warning="";gs.note=""
            val n=key.substringAfter('/').toIntOrNull()?:0
            when(key.substringBefore('/')) {
                "back"->if(shop.detail==0)shop.browsing=false else shop.detail=0
                "hide"->host?.finish()
                "search"->shop.search=true
                "preview"->shop.memory.set("showPreview" to !shop.memory.b("showPreview",(shop.shelf==-1 || shop.shelf==11) && shop.query.isBlank()))
                "reset"->shop.filter(-4)
                "view"->shop.detail=n
                "fav"->shop.favorite(spec(n))
                "use"->if(gs.enabled && !spec(n).volume)shop.detail=n else shop.toggle(nav,spec(n))
                "assign","remove"->gs.assign(nav,spec(shop.detail).key,Rail.entries[n],remove=key.startsWith("remove/"))
                "undoChange"->gs.actions.recent()?.takeIf { it.card.key==spec(shop.detail).key }?.let { edit->
                    gs.actions.undo(edit) { rail,on->gs.display(nav,rail,on) }
                }
                "filter"->shop.filter(n)
                "next","prev"->{
                    val pages=max(1,(shop.collect().size+5)/6)
                    shop.page=Math.floorMod(shop.page.coerceIn(0,pages-1)+if(key=="next")1 else -1,pages)
                }
            }
        }
        if(shop.search) {
            val draft=remember { Draft("搜索组件",shop.query,40,hint="例如 番茄、Todo 或 82"){ shop.filter(-4,it.trim());null } }
            InputBox(draft,app.colors){shop.search=false}
        }
    }
}

// Isolated sample records for previews. Never read or change the user's records.
internal fun Pad.example() {
    check(store.sandbox)
    val now=System.currentTimeMillis()
    val today=localDate(now)
    val tasks=listOf("确定本周设计方案","整理工作笔记","预约周五会议","阅读产品周报")
    when(id) {
        1->d.set("task" to tasks[0],"end" to now+1050000,"round" to 2,
            "log" to List(2){obj("end" to now,"mins" to 25)})
        2,4->store.record(2).save(tasks.mapIndexed{i,t->obj("id" to i.toString(),"text" to t,"q" to i,"due" to today.plusDays(i-1L).toString())})
        3->d.save(tasks.take(3).mapIndexed{i,t->obj("date" to today.toString(),"text" to t,"from" to 540+i*90,"to" to 590+i*90)})
        5->d.save(tasks.mapIndexed{i,t->obj("lane" to i%3,"text" to t)},"project0")
        6->d.save(listOf(obj("title" to "评审设计方案","min" to 12),obj("title" to "下一步","min" to 5)))
        7->d.set("names" to listOf("阅读半小时"),"habit0" to (0..130).filter{it%7<5 && it%11<9}.map{today.minusDays(it.toLong()).toString()})
        8->d.set("goal" to "独立开发应用","rows" to listOf("原型","设计","发布").mapIndexed { i,t->obj("name" to t,"done" to (i<2)) })
        9->d.set("active" to 1,"start" to now-3300000)
        10->store.record(1).set("log" to (0..14).map{obj("end" to now-it*2800000L,"mins" to 25)})
        11->d.save(listOf(obj("text" to "关于周末的小事\n\n去江边吹吹风。\n回来的路上带一束花。","color" to 0,"pin" to true)))
        12->d.save(listOf(
            obj("points" to "59,226,147,132,179,170,240,100,355,231","c" to 3),
            obj("points" to "58,238,124,238,181,230,261,230,352,237,414,236","c" to 1),
            obj("points" to "127,154,147,132,162,150,155,154,143,149,137,157,127,154","c" to 1),
            obj("points" to "206,142,240,100,269,135,254,138,244,131,233,145,224,139,206,142","c" to 1),
            obj("points" to (0..30).joinToString(","){i->"${337+(28*kotlin.math.cos(i*Math.PI/15)).toInt()},${131+(28*kotlin.math.sin(i*Math.PI/15)).toInt()}"},"c" to 4)))
        14->d.save(listOf("想法 · 日落电台","明天的安排","会议小结").mapIndexed{i,t->obj("title" to t,"file" to "sample$i","length" to 35000+i*18000)})
        13->d.set("body" to "欢迎来到浮岛。\n在你身边的空间里，放上几张最常用的卡片。\n留一点位置给你的想象。")
        15->d.save(listOf(obj("text" to "收到，我来看一下。"),obj("text" to "会议结束后我会发出纪要。")))
        16->d.save(listOf(obj("q" to "「Serendipity」是什么意思？","answer" to "意外发现美好事物的幸运。")))
        18->d.set("root" to "旅行计划","rows" to listOf("路线","交通","住宿","美食","行李","预算").mapIndexed {i,name->obj("id" to i.toString(),"title" to name)})
        20->d.set("entry$today" to "走出地铁时，正好碰见今天最后一抹夕阳。","dates" to listOf(today.toString()))
        21->{v.set("pct" to 78,"plugged" to false);d.save(List(23){obj("at" to now-(22-it)*240000L,"pct" to 100-it)})}
        22->v.set("mem" to 16000000000L,"free" to 9548394433L,"size" to 256000000000L,"usable" to 193000000000L,"up" to 29400000)
        23->v.set("kind" to "Wi-Fi","down" to 13902082,"up" to 452720,"valid" to true,"rows" to List(40){obj("down" to 15+10*kotlin.math.sin(it*.45)+it%6)})
        24,25,26,27->desktopExample(now)
        28,29,30->store.pc.info=obj("metrics" to obj("cpu" to 34,"gpu" to 68,"ram" to 21474836480L,"ramTotal" to 34359738368L,
            "vram" to 6144,"vramTotal" to 12288,"temperature" to 59,"fan" to 43),"keys" to false,
            "in" to obj("name" to "island-notes.pdf","size" to 2038146))
        31->d.save(listOf(obj("title" to "第一次到上海","date" to today.minusDays(735).toString())))
        32->d.save(listOf("项目交付","环岛旅行","摄影展").mapIndexed{i,t->obj("title" to t,"date" to today.plusDays(3L+i*7).toString())})
        40->d.set("total" to 93160,"rows" to listOf(obj("span" to 30940,"total" to 93160),obj("span" to 30510,"total" to 62220),obj("span" to 31710,"total" to 31710)))
        41->d.set("feed" to feedRows(listOf(70,65,49,30,15,5,12,26).mapIndexed{i,p->obj("p" to p,"t" to now/3600000*3600000+3600000L*i,"mm" to maxOf(0.0,(p-22)*.035))}))
        42->d.set("feed" to obj("us_aqi" to 66,"us_aqi_pm2_5" to 66,"time" to now/1000,"pm2_5" to 17,"pm10" to 35,"ozone" to 45,"nitrogen_dioxide" to 19))
        43->d.save(List(4){obj("day" to today.toString(),"ml" to 250)})
        44->d.set("end" to now+860000,"day" to today.toString(),"done" to 4)
        46->d.save(listOf("苹果","三文鱼","燕麦片").mapIndexed{i,t->obj("name" to t,"a" to i,"q" to i+1,"price" to (i+1)*7.2,"got" to (i==1))})
        47->d.save(listOf("牛奶","鸡蛋","黄油").mapIndexed{i,t->obj("name" to t,"date" to today.plusDays(1L+i*4).toString())})
        49->d.set("run" to 64000)
        51->d.set("val" to "1024")
        53->d.set("feed" to obj("date" to today.toString(),"rates" to obj("CNY" to 1,"USD" to .14,"EUR" to .13,"JPY" to 21,"HKD" to 1.09,"GBP" to .11,"AUD" to .21,"SGD" to .18,"KRW" to 192)))
        54->d.set("people" to listOf("小林","阿禾","小舟"),"rows" to listOf(obj("name" to "晚饭","payer" to 0,"cents" to 22200,"mask" to 7),obj("name" to "电影","payer" to 1,"cents" to 8100,"mask" to 3)))
        56->d.set("code" to "浮岛 · 让常用的东西触手可及")
        61->d.set("feed" to feedRows(listOf("博物馆里的冬季新展","如何在城市里找到冬季星空","开发者周刊 · 第 42 期").mapIndexed{i,t->obj("title" to t,"from" to "示例订阅源","ms" to now-i*5600000L,"url" to "https://example.com")}))
        62->d.set("feed" to feedRows(listOf("v2.4.0 · Stable","v2.4.0 · RC").mapIndexed{i,t->obj("title" to t,"at" to now-i*86100000L)}))
        63->d.set("feed" to feedRows(listOf("上证指数","恒生指数","苹果").mapIndexed{i,t->obj("name" to t,"symbol" to listOf("1.000001","100.HSI","105.AAPL")[i],"time" to now-1200000,"price" to listOf(3520.0,22629.0,176.04)[i],"pct" to (1.44-i))}))
        65->d.set("feed" to feedRows(listOf("中国消费者价格","美国 GDP","欧洲央行议息 · 预计").mapIndexed{i,t->obj("title" to t,"ms" to now+(i+1)*86400000L,"from" to listOf("国家统计局","BEA","ECB")[i],"area" to i+1)},"sources" to 4))
        66->d.save(listOf("存款","基金","现金","其他").mapIndexed{i,t->obj("name" to t,"value" to listOf(31500,21600,9100,4800)[i])})
        67->d.save(listOf("云存储","音乐会员","书影音").mapIndexed{i,t->obj("name" to t,"price" to (i+1)*12,"period" to i,"date" to today.plusDays(3L+i*10).toString())})
        68->{for(i in 0..5)d.set("limit$i" to 1000);d.save(List(6){obj("day" to today.toString(),"cat" to it,"cost" to (it+1)*147)})}
        69->d.set("feed" to feedRows(listOf(-1,1).map{i->obj("a" to "North FC","b" to if(i>0)"Island FC" else "City FC","ms" to now+i*86400000L,"score" to if(i>0)"" else "3 : 1","exact" to true)}))
        70->d.set("feed" to feedRows(listOf("Once Upon a Tide","Winter Garden","Float").mapIndexed{i,t->obj("name" to t,"key" to t,"at" to now+(i+1)*86400000L,"episode" to "S1 E${i+2}")}))
        71->v.set("sample" to true)
        80->photo=runCatching{artBitmap(curated(),640)}.getOrNull()
        76->{d.save(listOf(obj("name" to "深夜漫游 · 示例")));v.set("playing" to true)}
        77->deck.sample()
        79->d.set("len" to 3200,"rows" to listOf(0,2,4,7,5,4,2,0).mapIndexed{i,t->obj("note" to t,"at" to i*400)})
        81->d.set("signs" to listOf("7","6","8","8","9","7"))
        82->d.set("name" to "团团","birth" to now-86400000L*6,"at" to now,"hat" to 2,"earned" to 5)
        83->store.record(1).set("log" to List(29){obj("end" to now-it*14900000L,"mins" to 25)})
        84->d.set("until" to now+2420000,"sent" to now-1180000,"to" to 1)
        85->d.set("total" to 128)
        86->d.set("hand" to listOf("0","2","7"))
        88->d.save(listOf(6,8,12,20,6,6).mapIndexed{i,t->obj("sides" to t,"n" to i+1,"hold" to (i==1))})
        89->d.save(List(today.dayOfMonth){obj("day" to today.minusDays(it.toLong()).toString(),"index" to it*it%5)})
        90->d.save(listOf("周末快乐","给下一年的我").mapIndexed{i,t->obj("title" to t,"date" to today.plusDays(i*365L).toString())})
        92->{val mines=setOf(3,11,19,25,34,43,46,55,57,59);d.set("cells" to reveal(".".repeat(64),mines,8,0),"mines" to mines.map{it.toString()})}
        93->d.set("matched" to listOf("1","6","2","8"),"moves" to 6)
        94->d.set("moves" to listOf("60","59","70","71","50","40","72","61","37"))
        98->d.set("level" to 5)
        99->d.set("progress" to ".1.1.11111.111.**1.......".replace('*','.'))
        119->news.sample(now)
        120->d.set("feed" to resetExample(now))
        121->store.pc.info=taskExample()
    }
}
