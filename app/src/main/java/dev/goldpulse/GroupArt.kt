package dev.goldpulse

private val railColors=listOf(sea,col("B4B4FF"),col("FFD198"))
private val Rail.accent get()=railColors[ordinal]
private fun Art.pill(k:String,label:String,x:Int,y:Int,w:Int,h:Int,
                     bg:Int=col("1EFFFFFF"),ink:Int=ice,size:Float=17f,enabled:Boolean=true) {
    rect(x.toFloat(),y.toFloat(),w.toFloat(),h.toFloat(),h*.47f,bg)
    text(label,x+w*.5f,y+h*.5f+size*.35f,size,if(enabled)ink else col("718598"),640,center)
    if(enabled)hit(k,label,x,y,w,h)
}
internal fun groupArt(app:IsletsApp,gs:Groups=app.groups):Art=Art(900,568).apply {
    val list=gs.orderedCards()
    val maxPage=(list.size-1).coerceAtLeast(0)/6
    val page=gs.page.coerceIn(0,maxPage)
    base(col("192D44"),col("0C1326"))
    glow(150f,-80f,560f,col("4031A098"));glow(765f,490f,434f,col("302E58CB"))
    text("浮岛",30f,57f,29f,ice,740)
    line(109f,34f,109f,59f,col("55DEEDFC"),1.5f)
    text("分组模式",128f,56f,23f,sea,650)
    pill("android","Android 组件",357,21,179,52,col("20ACF3E8"),sea)
    pill("groups","切回独立模式",550,21,178,52)
    pill("hide","收起",742,21,130,52)
    for(r in Rail.entries) {
        val x=26+r.ordinal*288
        val n=gs.tiles(r).size
        val visible=gs.visible(r)
        val c=r.accent
        g.save();g.translate(x.toFloat(),91f)
        rect(0f,0f,272f,73f,21f,col("2AAACFFF"))
        rect(1f,1f,270f,71f,21f,if(visible)c else col("35CEDEEE"),1.4f)
        if(gs.size(r)==BoardSize.Wide){
            rect(18f,24f,36f,23f,5f,c,2f)
            line(29f,30f,29f,41f,c,2f);line(36f,30f,36f,41f,c,2f)
        } else {
            rect(22f,18f,26f,37f,6f,c,2f)
            rect(if(r==Rail.Left)26f else 36f,22f,8f,29f,3f,c)
        }
        text(r.title,67f,33f,19f,ice,660)
        text((if(gs.size(r)==BoardSize.Wide)"横排" else "竖排")+"  ·  $n 个",67f,56f,15f,c,580)
        text(if(n==0)"空组" else if(visible)"收起" else "展开",223f,43f,17f,if(n==0)dim else c,600,center)
        g.restore()
        if(n>0)hit(r.id,r.title,x,91,272,73)
    }
    val tip=when {
        gs.switching || !app.restored->"正在恢复窗口…"
        gs.note.isNotEmpty()->gs.note
        else->"点左、右、顶分配组件，再点移出。每组顶部可切换横排和竖排。"
    }
    text(tip,32f,199f,16f,if(gs.note.isEmpty())dim else col("FFE5AA"),520)
    for((j,c) in list.drop(6*page).take(6).withIndex()) {
        val x=26+j%2*432
        val y=215+j/2*89
        val owner=gs.owner(c.key)
        g.save();g.translate(x.toFloat(),y.toFloat())
        rect(0f,0f,416f,78f,20f,col("1C9EBBDA"))
        val label=if(c.title.length>9)c.title.take(8)+"…" else c.title
        text(label,18f,34f,18f,ice,640)
        text(if(owner==null)"未分组" else if(gs.visible(owner))owner.title+" · 已展开" else owner.title+" · 已收起",
            18f,59f,14f,owner?.accent?:dim,540)
        g.restore()
        for(r in Rail.entries) {
            val on=r==owner
            pill(r.id+c.key,r.title.take(1),x+199+r.ordinal*70,y+11,62,56,
                if(on)r.accent else col("17DDEAFF"),if(on)col("142B3B") else ice,19f)
        }
    }
    text("每组最多 6 个   ·   自动保存",32f,530f,16f,dim,530)
    pill("previousGroup","上一页",566,492,115,55,enabled=page>0)
    text("${page+1}/${maxPage+1}",720f,526f,17f,ice,590,center)
    pill("nextGroup","下一页",759,492,115,55,enabled=page<maxPage)
    frame()
}

internal fun barArt(r:Rail,editing:Boolean,count:Int,undo:Boolean,dimens:BoardSize=r.initial)=Art(dimens.w,BAR).apply {
    val c=r.accent
    val end=dimens.w
    rect(8f,6f,w-16f,68f,32f,col("F01A2A40"))
    rect(9f,7f,w-18f,66f,31f,col("55BFE5FF"),1.3f)
    if(editing) {
        pill("cycle","换一个",18,13,104,54,ink=c,enabled=count>1)
        pill("less","−",131,13,64,54,size=28f)
        pill("more","＋",203,13,64,54,size=24f)
        pill("arrange","自动排版",275,13,121,54)
        pill("undo","撤销",404,13,98,54,enabled=undo)
        if(w>750)text("拖动组件移动   ·   拖右下角缩放   ·   松手保存",540f,47f,18f,dim)
        pill("finish","完成",end-136,13,116,54,c,col("122B3F"),19f)
    } else {
        dot(39f,40f,6f,c)
        text(r.title,59f,47f,21f,ice,660)
        text("$count 个组件",152f,46f,16f,dim,550)
        pill("flip",if(dimens==BoardSize.Wide)"改为竖排" else "改为横排",end-418,13,123,54,col("244FCAEA"),c)
        pill("home","组件中心",end-285,13,138,54)
        pill("edit","编辑",end-136,13,116,54,c,col("122B3F"),19f,enabled=count>0)
    }
}
