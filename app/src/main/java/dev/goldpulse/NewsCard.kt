package dev.goldpulse

import android.graphics.*
import android.graphics.text.LineBreaker
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils

internal fun Face.newsCard()=NewsPanel(this).draw()

// A neutral atlas for the preview and while a publisher's image is unavailable.
private fun Face.newsIllustration() {
    g.save()
    g.translate(332f,106f)
    tint(0f,0f,126f,74f,0f,col("0E214D"),col("106FD5"))
    glow(94f,31f,76f,col("C812A7FD"))
    g.save()
    g.translate(76f,79f)
    g.rotate(-17f)
    val p=Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader=RadialGradient(30f,-42f,103f,col("51D5FA"),col("102C92"),Shader.TileMode.CLAMP)
    g.drawCircle(0f,0f,71f,p)
    g.clipPath(Path().apply { addCircle(0f,0f,71f,Path.Direction.CW) })
    g.save()
    g.scale(.52f,.61f)
    g.translate(-340f,-149f)
    p.shader=null;p.color=col("CCCEFAFF")
    g.drawPath(landOutline(pad),p)
    g.restore()
    p.color=col("53FFFFFF");p.strokeWidth=.65f;p.style=Paint.Style.STROKE
    for(i in 1..3)g.drawOval(-i*20f,-71f,i*20f,71f,p)
    for(i in 1..4)g.drawOval(-72f,-i*15f,72f,i*15f,p)
    glow(-32f,9f,84f,col("C5113098"))
    g.restore()
    dot(76f,79f,71f,col("C1CCFBFF"),1.2f)
    p.color=col("E3FFFFFF");p.strokeWidth=1.25f
    g.drawPath(Path().apply { moveTo(3f,63f);quadTo(64f,13f,131f,31f) },p)
    g.drawPath(Path().apply { moveTo(9f,18f);quadTo(60f,4f,115f,74f) },p)
    for((x,y) in listOf(26f to 47f,74f to 29f,98f to 55f)){
        dot(x,y,5.5f,col("4AFFFFFF"));dot(x,y,2.35f,Color.WHITE)
    }
    g.restore()
}

private class NewsPanel(private val f:Face) {
    private val desk=f.pad.news
    private val blue=f.colors.tone("175BD9","83B6FF")
    private val headline=f.colors.tone("111E34","F3F6FC")
    private val sub=f.colors.tone("53647B","AEBCD1")
    private val quiet=f.colors.tone("64758A","93A6BC")
    private val rule=f.colors.tone("DFE6F0","303F54")
    private val softBlue=f.colors.tone("E7F0FF","20385C")
    private val focus=desk.channel=="焦点" && !desk.readingList
    private val capacity=4
    private val date=newsDate(f.now)

    fun draw()=with(f){
        base(colors.tone("FFFFFF","172236"),colors.tone("F8FAFE","101927"))
        when {
            desk.reading.isNotEmpty()->article()
            desk.regions->regionPicker()
            desk.readingList->bookmarks()
            else->front()
        }
    }
    private fun topControls()=with(f){
        val favorite=item.key in pad.store.favorites
        star(386f,30f,11f,favorite,if(favorite)colors.sunFill else sub)
        hit("star",if(favorite)"取消收藏" else "收藏",362,2,48,55)
        grid(443,30)
    }
    private fun dropdown(x:Float,y:Float,c:Int)=with(f){
        line(x-4f,y-2f,x,y+2f,c,1.8f)
        line(x,y+2f,x+4f,y-2f,c,1.8f)
    }
    private fun ribbon(x:Float,y:Float,c:Int,filled:Boolean)=with(f){
        val p=Path().apply{
            moveTo(x-7,y+9);lineTo(x-7,y-8);quadTo(x-7,y-10,x-5,y-10)
            lineTo(x+5,y-10);quadTo(x+7,y-10,x+7,y-8)
            lineTo(x+7,y+9);lineTo(x,y+4);close()
        }
        g.drawPath(p,Paint(Paint.ANTI_ALIAS_FLAG).apply{
            color=c;style=if(filled)Paint.Style.FILL else Paint.Style.STROKE
            strokeWidth=2f;strokeJoin=Paint.Join.ROUND
        })
    }
    private fun masthead()=with(f){
        poly(col("148ED7"),21f,22f,41f,16f,41f,35f,21f,41f)
        poly(col("68DEF4"),21f,22f,30f,25f,30f,44f,21f,41f)
        poly(blue,30f,25f,49f,19f,49f,38f,30f,44f)
        line(35f,29f,44f,26f,colors.onAccent,1.6f)
        line(35f,34f,41f,32f,colors.onAccent,1.6f)
        text(item.title,57f,38f,22f,headline,820)
        val range=if(desk.rolling)"近24小时" else date.monthValue.toString()+"月"+date.dayOfMonth+"日"
        middle(range,36,15,if(desk.rolling)blue else sub,78,198)
        dropdown(245f,31f,sub)
        action("时间范围",151,2,109,54){
            pad.choose("时间范围 · 北京时间",listOf("今天","近24小时")) { desk.setWindow(it==1) }
        }
        val refresh=if(v.b("loading"))blue else sub
        arc(284f,30f,9.2f,18f,317f,refresh,2f)
        line(285.5f,26f,292.5f,26f,refresh,2f)
        line(292.5f,26f,292.5f,19f,refresh,2f)
        action("刷新新闻",260,2,50,54){pad.refreshData(true)}
        ribbon(335f,30f,if(desk.saved.isEmpty())sub else blue,desk.saved.isNotEmpty())
        action("稍后读",310,2,51,54){desk.readingList=true;desk.savedPage=0}
        topControls()
    }
    private fun tabs()=with(f){
        line(20f,96f,460f,96f,rule)
        for((i,ch) in newsChannels.withIndex()){
            val x=12+i*50
            val chosen=desk.channel==ch
            middle(ch,82,17,if(chosen)blue else sub,48,x+25,if(chosen)760 else 540)
            if(chosen)box(x+10,93,30,4,blue,2)
            action(ch,x,56,50,40){desk.filter(byChannel=ch)}
        }
        val selected=desk.region!="全部"
        val c=if(selected)blue else sub
        box(370,60,91,31,if(selected)softBlue else fade(sub,18),12)
        middle(if(selected)desk.region else "地区",81,16,c,64,407,650)
        dropdown(445f,76f,c)
        action("选择地区",363,57,107,39){desk.regions=true;desk.regionPage=0}
    }
    private fun front()=with(f){
        val entries=desk.stories(now)
        val pages=maxOf(1,(entries.size+capacity-1)/capacity)
        val current=desk.page.coerceIn(0,pages-1)
        if(desk.choosingPage){
            pagePicker(current,pages)
            return@with
        }
        masthead()
        tabs()
        val offset=current*capacity
        if(entries.isEmpty())emptyPage()
        entries.drop(offset).take(capacity).forEachIndexed { i,row->
            val y=if(!focus)97+i*54 else if(i==0)97 else 189+(i-1)*41
            val height=if(!focus)54 else if(i==0)92 else 41
            if(focus && i==0)lead(row)
            else {
                if(i>0)line(22f,y.toFloat(),458f,y.toFloat(),rule)
                if(focus){
                    label(row.label,22,y+26,40,15,blue,680)
                    title(row,68,y+21,391,17f,compact=true)
                }else{
                    label(if(newsDate(row.at)==date)newsTime(row.at) else "昨"+newsTime(row.at),22,y+22,60,15,blue,650)
                    label(row.source,22,y+42,60,14,sub,510)
                    title(row,92,y+27,367,17f)
                }
            }
            action(row.title,12,y,456,height){desk.open(entries,offset+i)}
        }
        line(21f,312f,459f,312f,rule)
        footer(entries.size)
        pager(current,pages){desk.page=it}
        if(pages>1)action("快速跳页",335,313,78,46){desk.choosingPage=true}
    }
    // Let Android keep Western words and Chinese punctuation together. Preserve a fixed row
    // height across sources, even if the fallback font has a different ascent.
    private fun title(row:NewsStory,x:Int,cy:Int,width:Int,size:Float,compact:Boolean=false) {
        val seen=desk.read.containsKey(row.url)
        val weight=if(size>=19)770 else if(seen)460 else 580
        val color=if(seen)quiet else headline
        val pen=TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface=Typeface.create(Typeface.SANS_SERIF,weight,false)
            textSize=size
        }
        val text=row.title
        if(compact && pen.measureText(text)<=width*1.09f){
            f.fitText(text,x.toFloat(),cy+5.5f,width.toFloat(),size,color,weight)
            return
        }
        fun layout()=StaticLayout.Builder.obtain(text,0,text.length,pen,width)
            .setBreakStrategy(LineBreaker.BREAK_STRATEGY_BALANCED).setIncludePad(false)
            .setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build()
        if(compact)pen.textSize=15f
        var lines=layout()
        if(!compact && lines.getEllipsisCount(lines.lineCount-1)>0){
            pen.textSize=size*.91f
            lines=layout()
        }
        val spacing=if(compact)17f else size+3f
        repeat(lines.lineCount){ i->
            val start=lines.getLineStart(i)
            val ellipsis=lines.getEllipsisCount(i)>0
            val end=if(ellipsis)start+lines.getEllipsisStart(i) else lines.getLineEnd(i)
            val label=text.substring(start,end).trim()+if(ellipsis)"…" else ""
            val y=cy+(i-(lines.lineCount-1)*.5f)*spacing+pen.textSize*.345f
            f.fitText(label,x.toFloat(),y,width.toFloat(),pen.textSize,color,weight)
        }
    }
    private fun pagePicker(current:Int,pages:Int)=with(f){
        back("快速跳页"){desk.choosingPage=false}
        label(desk.channel+"  ·  "+desk.region,347,37,150,16,sub,540,right)
        // At most 240 stories, four per page. All pages fit without a keyboard.
        repeat(pages){ index->
            val x=20+(index%10)*44
            val y=66+(index/10)*46
            val selected=index==current
            box(x+2,y+3,40,40,if(selected)blue else fade(sub,18),12)
            val number=(index+1).toString()
            middle(number,y+29,17,if(selected)colors.onAccent else headline,39,x+22,620)
            action("第"+number+"页",x,y,44,46){desk.page=index;desk.choosingPage=false}
        }
    }
    private fun lead(row:NewsStory)=with(f){
        val photo=desk.cover?.takeIf{it.first==row.image}?.second
        newsImage=row.image.ifBlank { null }
        val visual=row.image.isNotEmpty() || pad.store.sandbox
        if(visual){
            clip(332f,106f,126f,74f,11f)
            if(photo!=null)imageInside(photo,332,106,126,74,zoom=1.15f,dy=.24f) else newsIllustration()
            g.restore()
        }
        val width=if(visual)299 else 436
        title(row,22,132,width,20f)
        val tag=listOf(row.area,row.topic).filter{it.isNotBlank()}.joinToString(" · ").ifBlank{"综合"}
        val tagWidth=if(tag.length>2)78 else 34
        label(tag,22,175,tagWidth,14,blue,650)
        val at=if(newsDate(row.at)==date)newsTime(row.at) else "昨天 "+newsTime(row.at)
        label(row.source+"    "+at,32+tagWidth,175,width-tagWidth-10,14,sub,510)
    }

    private fun footer(count:Int)=with(f){
        val search=desk.query.isNotEmpty()
        dot(31f,333f,7f,if(search)blue else sub,1.9f)
        line(36.5f,338.5f,42f,344f,if(search)blue else sub,2f)
        action("搜索新闻",10,313,47,46){desk.search()}
        if(search){
            label(desk.query,61,341,116,15,blue,620)
            label("$count 条",182,341,59,14,sub)
            line(251f,331f,261f,341f,sub,1.8f);line(261f,331f,251f,341f,sub,1.8f)
            action("清除搜索",230,313,47,46){desk.query="";desk.page=0}
        }else{
            val time=d.l("fWhen")
            val cached=v.s("failure").isNotBlank() || (time>0 && now-time>20*MINUTE)
            val state=when{
                pad.store.sandbox->"示例"
                v.b("loading")->"更新中"
                time<=0->if(cached)"更新失败" else "等待更新"
                cached->"缓存 "+if(newsDate(time)==date)newsTime(time) else briefTime(time)
                d.sub("feed")?.optInt("failed",0)!=0->"部分更新 "+newsTime(time)
                else->newsTime(time)+" 更新"
            }
            dot(65f,335.5f,3.5f,if(cached)colors.warmInk else colors.tone("0A997C","45D5AB"))
            label("$count 条   ·   $state",77,341,201,14,sub,520)
        }
    }
    private fun pager(current:Int,pages:Int,change:(Int)->Unit)=with(f){
        if(pages<=1)return@with
        for(dir in listOf(-1,1)){
            val x=374+dir*65
            box(x-22,318,44,34,fade(sub,20),14)
            arrow(x.toFloat(),335f,dir,headline)
            action(if(dir<0)"上一页" else "下一页",x-26,313,52,46){change(Math.floorMod(current+dir,pages))}
        }
        middle((current+1).toString()+" / "+pages,341,15,sub,67,374,610)
    }
    private fun emptyPage()=with(f){
        val filtered=desk.channel!="焦点" || desk.region!="全部" || desk.query.isNotBlank()
        val waiting=v.b("loading") && desk.items().isEmpty()
        val offline=v.s("failure").isNotBlank() && newsWindow(desk.items(),now,true).isEmpty()
        val fallback=!desk.rolling && newsWindow(desk.items(),now,true).isNotEmpty()
        glyph(119,240f,142f,38f,blue)
        middle(when{
            waiting->"正在获取要闻"
            offline->"暂时无法更新"
            filtered->"没有匹配的新闻"
            desk.rolling->"近 24 小时暂无新闻"
            else->"今天还没有新报道"
        },194,21,headline)
        middle(when{
            waiting->"正在读取各频道的最新报道"
            offline->"请检查网络，已保存的文章仍可在稍后读中查看"
            filtered->"试试其他地区、频道或关键词"
            else->"每日按北京时间零点切换"
        },220,15,sub)
        if(!waiting) {
            val reset=filtered && !offline
            val title=when{reset->"清除筛选";fallback->"查看近 24 小时";else->"重新获取"}
            box(151,241,178,45,softBlue,21)
            middle(title,270,17,blue)
            action(title,151,241,178,45){
                when{
                    reset->{desk.query="";desk.filter("焦点","全部")}
                    fallback->desk.setWindow(true)
                    else->pad.refreshData(true)
                }
            }
        }
    }
    private fun back(title:String,close:()->Unit)=with(f){
        arrow(31f,31f,-1,blue)
        label(title,52,38,203,20,headline,720)
        action("返回",7,4,204,52,close)
        topControls()
    }
    private fun regionPicker()=with(f){
        back("选择地区"){desk.regions=false}
        val all=desk.stories(now,"全部")
        val counts=all.flatMap { it.places }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }
        fun option(key:String,count:Int,x:Int,y:Int,w:Int,h:Int) {
            val active=desk.region==key
            box(x,y,w,h,if(active)blue else fade(sub,19),13)
            val c=if(active)colors.onAccent else headline
            label(key,x+11,y+h/2+6,w-37,16,c,640)
            label("$count",x+w-10,y+h/2+5,32,14,if(active)c else sub,500,right)
            action(key,x,y,w,h){desk.filter(byRegion=key)}
        }
        newsScopes.forEachIndexed{i,key->option(key,all.count{it.inRegion(key)},21+111*i,66,104,46)}
        label("标题提及的地区",23,144,244,16,sub,630)
        label(desk.channel+"  ·  "+if(desk.rolling)"近24小时" else "今天",458,144,196,15,sub,510,right)
        val pages=maxOf(1,(counts.size+11)/12)
        val current=desk.regionPage.coerceIn(0,pages-1)
        if(counts.isEmpty())middle("当前频道暂无可选地名",229,17,sub)
        counts.drop(current*12).take(12).forEachIndexed { i,entry->
            option(entry.key,entry.value,21+i%4*111,159+i/4*49,104,42)
        }
        label("按标题匹配，不使用定位",23,341,252,14,sub)
        pager(current,pages){desk.regionPage=it}
    }
    private fun bookmarks()=with(f){
        back("稍后读"){desk.readingList=false}
        val rows=desk.saved
        val pages=maxOf(1,(rows.size+capacity-1)/capacity)
        val current=desk.savedPage.coerceIn(0,pages-1)
        if(rows.isEmpty()){
            ribbon(240f,146f,blue,false)
            middle("还没有保存新闻",198,21,headline)
            middle("打开新闻摘要，点书签即可保存到这里",233,16,sub)
        }
        rows.drop(current*capacity).take(capacity).forEachIndexed { i,row->
            val y=63+i*62
            line(22f,y.toFloat(),458f,y.toFloat(),rule)
            label(row.title,23,y+25,434,18,headline,650)
            label(row.source+"   ·   "+briefTime(row.at),23,y+47,350,14,sub)
            action(row.title,12,y,456,62){desk.open(rows,current*capacity+i)}
        }
        label("已保存 "+rows.size+" / 40",23,341,248,15,sub)
        pager(current,pages){desk.savedPage=it}
    }
    private fun article()=with(f){
        val row=desk.reading[desk.index]
        back(if(desk.readingList)"稍后读" else item.title){desk.closeArticle(now,capacity)}
        val saved=desk.saved.any{it.url==row.url}
        ribbon(333f,30f,if(saved)blue else sub,saved)
        action(if(saved)"移出稍后读" else "加入稍后读",306,2,54,55){desk.bookmark(row)}
        label(row.source+"   ·   "+row.label,22,80,202,15,blue,630)
        label(newsDate(row.at).toString()+" "+newsTime(row.at)+" 北京时间",458,80,240,14,sub,520,right)
        val lines=wrapLines(row.title,431,21)
        val n=minOf(3,lines.size)
        lines.take(n).forEachIndexed { i,s->
            label(if(i==n-1 && n<lines.size)"$s…" else s,22,111+i*26,436,21,headline,750)
        }
        val y=118+n*26
        val excerpt=row.summary.takeIf { it.isNotBlank() && it!=row.title }?:"来源未提供摘要，打开原文查看详情。"
        val body=wrapLines(excerpt,432,17)
        val max=(288-y)/23+1
        body.take(max).forEachIndexed { i,s->
            label(if(i==max-1 && body.size>max)"$s…" else s,22,y+i*23,436,17,sub,480)
        }
        if(desk.reading.size>1){
            for(dir in listOf(-1,1)){
                val x=if(dir<0)22 else 171
                box(x,299,62,44,fade(sub,20),18)
                arrow(x+31f,321f,dir,headline)
                action(if(dir<0)"上一篇" else "下一篇",x,299,62,44){
                    desk.open(desk.reading,Math.floorMod(desk.index+dir,desk.reading.size))
                }
            }
            middle((desk.index+1).toString()+" / "+desk.reading.size,327,15,sub,82,127)
        }
        box(257,299,201,44,blue,19)
        middle("阅读原文",327,17,colors.onAccent,146,348,670)
        val c=colors.onAccent
        line(406f,327f,418f,315f,c,1.8f);line(408f,315f,418f,315f,c,1.8f);line(418f,315f,418f,325f,c,1.8f)
        action("阅读原文",257,299,201,44){
            if(pad.store.sandbox)pad.toast("示例新闻") else if(newsLink(row.url))pad.browse(row.url) else pad.toast("链接不可用")
        }
    }
}
