package dev.goldpulse

private fun Art.railColor(r:Rail)=colors.rails[r.ordinal]
private fun Art.pill(k:String,label:String,x:Int,y:Int,w:Int,h:Int,
                     bg:Int=colors.buttonFill,ink:Int=colors.primaryText,size:Float=17f,enabled:Boolean=true) {
    rect(x.toFloat(),y.toFloat(),w.toFloat(),h.toFloat(),h*.47f,bg)
    text(label,x+w*.5f,y+h*.5f+size*.35f,size,if(enabled)ink else colors.quietText,640,center)
    if(enabled)hit(k,label,x,y,w,h)
}
internal fun groupArt(app:IsletsApp,gs:Groups=app.groups,ready:Boolean=app.restored,theme:Palette=app.colors):Art=Art(900,568,theme).apply {
    val list=gs.orderedCards()
    val maxPage=(list.size-1).coerceAtLeast(0)/6
    val page=gs.page.coerceIn(0,maxPage)
    hubSurface()
    hubHeader(app,true)
    for(r in Rail.entries) {
        val x=26+r.ordinal*288
        val n=gs.tiles(r).size
        val visible=gs.visible(r)
        val c=railColor(r)
        g.save();g.translate(x.toFloat(),91f)
        rect(0f,0f,272f,73f,21f,if(visible)colors.tone("A6FFFFFF","23FFFFFF") else colors.tone("62FFFFFF","0EFFFFFF"))
        rect(1f,1f,270f,71f,21f,if(visible)(c and 0xffffff) or 0x63000000 else colors.rim,1.4f)
        val schema=gs.plan(r)
        val dx=36f/schema.grid.cols
        val dy=34f/schema.grid.rows
        schema.slots.forEachIndexed { idx,k->
            rect(17f+(idx%schema.grid.cols)*dx,20f+(idx/schema.grid.cols)*dy,dx-2,dy-2,2f,if(k=="")colors.tone("272D3642","29FFFFFF") else c)
        }
        text(r.title,67f,33f,19f,colors.primaryText,660)
        text((if(n==0)"空组" else gs.plan(r).grid.label)+"  ·  $n 个",67f,56f,15f,c,580)
        if(n>0)text(if(visible)"收起" else "展开",223f,43f,17f,c,600,center)
        g.restore()
        if(n>0)hit(r.id,r.title,x,91,272,73)
    }
    val tip=when {
        gs.switching || !ready->"正在恢复窗口…"
        gs.note.isNotEmpty()->gs.note
        else->"点左、右、顶分配组件。也可以点组件右上角的四格按钮，直接移出或换组。"
    }
    text(tip,32f,199f,16f,if(gs.note.isEmpty())colors.secondaryText else colors.primaryText,520)
    for((j,c) in list.drop(6*page).take(6).withIndex()) {
        val x=26+j%2*432
        val y=215+j/2*89
        val owner=gs.owner(c.key)
        g.save();g.translate(x.toFloat(),y.toFloat())
        rect(0f,0f,416f,78f,20f,colors.tone("86FFFFFF","19FFFFFF"))
        val label=if(c.title.length>9)c.title.take(8)+"…" else c.title
        text(label,18f,34f,18f,colors.primaryText,640)
        text(if(owner==null)"未分组" else if(gs.visible(owner))owner.title+" · 已展开" else owner.title+" · 已收起",
            18f,59f,14f,owner?.let { railColor(it) }?:colors.secondaryText,540)
        g.restore()
        for(r in Rail.entries) {
            val on=r==owner
            val full=!on && gs.tiles(r).size>=LIMIT
            val title=when {
                on->"移出"
                full->r.title.take(1)+" · 满"
                else->r.title.take(1)
            }
            pill((if(on)"remove/" else "")+r.id+c.key,title,x+199+r.ordinal*70,y+11,62,56,
                when { on->fade(colors.alertInk,26);full->fade(colors.quietText,14);else->colors.tone("9FFFFFFF","1AFFFFFF") },
                if(on)colors.alertInk else colors.primaryText,when { on->16f;full->14f;else->19f },enabled=!full)
        }
    }
    val change=gs.actions.recent()
    if(change!=null) {
        fitText(change.card.title+"  ·  "+change.message,32f,530f,348f,17f,colors.primaryText,580)
        pill("undoChange","撤销",399,492,115,55,colors.selectedFill,colors.onAccent)
    } else text("每组最多 6 个   ·   自动保存",32f,530f,16f,colors.secondaryText,530)
    pill("previousGroup","上一页",566,492,115,55,enabled=page>0)
    text("${page+1}/${maxPage+1}",720f,526f,17f,colors.primaryText,590,center)
    pill("nextGroup","下一页",759,492,115,55,enabled=page<maxPage)
    frame()
}

internal fun barArt(theme:Palette,r:Rail,editing:Boolean,count:Int,undo:Boolean,dimens:BoardSize=r.initial,grid:Grid?=null,change:RailChange?=null)=Art(dimens.w,BAR,theme).apply {
    val c=railColor(r)
    val end=dimens.w
    rect(8f,6f,w-16f,68f,32f,colors.tone("F5D8D9DC","F52C2D32"))
    rect(9f,7f,w-18f,66f,31f,colors.rim,1.3f)
    if(editing) {
        pill("cycle","换一个",18,13,104,54,ink=c,enabled=count>1)
        pill("less","−",131,13,64,54,size=28f)
        pill("more","＋",203,13,64,54,size=24f)
        pill("arrange","自动排版",275,13,121,54)
        if(change==null)pill("undo","撤销",404,13,98,54,enabled=undo)
        else pill("undoChange",if(change.to==null)"撤销移出" else "撤销移动",404,13,98,54,colors.selectedFill,colors.onAccent,16f)
        if(w>=988)fitText("拖动组件移动   ·   拖右下角缩放   ·   松手保存",524f,47f,end-675f,17f,colors.secondaryText)
        pill("finish","完成",end-136,13,116,54,c,colors.onAccent,19f)
    } else {
        if(change==null) {
            dot(39f,40f,6f,c)
            text(r.title,59f,47f,21f,colors.primaryText,660)
            text("$count 个组件",152f,46f,16f,colors.secondaryText,550)
            if(w>=988)text("点组件右上角四格移出或换组",264f,46f,16f,colors.quietText,520)
        } else {
            val wide=end>=988
            val x=undoOrigin(end)
            if(wide)fitText(change.card.title+"  ·  "+change.message,31f,46f,x-48f,18f,colors.primaryText,600)
            pill("undoChange",if(change.to==null)"撤销移出" else "撤销移动",x,13,132,54,colors.selectedFill,colors.onAccent,18f)
            line(x+156f,33f,x+170f,47f,colors.secondaryText,2.4f)
            line(x+156f,47f,x+170f,33f,colors.secondaryText,2.4f)
            hit("dismissChange","关闭提示",x+136,13,54,54)
        }
        pill("layout","布局  "+(grid?.label?:""),end-418,13,123,54,colors.buttonFill,c,16f,count>0)
        pill("home","组件中心",end-285,13,138,54)
        pill("edit","编辑",end-136,13,116,54,c,colors.onAccent,19f,enabled=count>0)
    }
}


// The picker only uses provider labels. Third-party widget contents stay in the live view.
internal fun layoutPicker(theme:Palette,r:Rail,p:Plan,selected:Int?,all:Map<String,Card>,error:Boolean=false)=Art(648,444,theme).apply {
    val accent=railColor(r)
    val grid=p.grid
    panelSurface()
    text("选择布局",24f,46f,24f,colors.primaryText,700)
    text(r.title+"  ·  "+p.keys.size+" 个组件",143f,45f,16f,colors.secondaryText,550)
    pill("cancel","取消",406,13,99,50)
    pill("apply","应用",515,13,111,50,accent,colors.onAccent)
    line(20f,75f,628f,75f,colors.divider)
    text("行 × 列",25f,106f,16f,colors.secondaryText,580)
    text(when {
        error->"有组件暂时不可用，请稍后再试"
        selected!=null->"再点一个格子交换位置，再点原格取消"
        "" in p.slots->"点两个格子互换，也能移动空格"
        else->"点两个格子互换位置"
    },185f,106f,16f,if(error)colors.alertInk else accent,570)
    val choices=templates(p.keys.size)
    for((idx,gc) in choices.withIndex()) {
        val y=121+idx*77
        val on=grid==gc
        val ink=if(on)accent else colors.secondaryText
        rect(18f,y.toFloat(),150f,66f,17f,if(on)(accent and 0xffffff) or 0x16000000 else colors.buttonFill)
        if(on)rect(19f,y+1f,148f,64f,16f,accent,1.6f)
        val a=44f/gc.cols
        val b=36f/gc.rows
        for(i in 0 until gc.capacity) {
            val x=32f+a*(i%gc.cols)
            val top=y+15f+b*(i/gc.cols)
            rect(x,top,a-2.5f,b-2.5f,1.6f,if(i<p.keys.size)ink else colors.tone("33333841","36FFFFFF"))
        }
        text(gc.label,119f,y+40f,18f,if(on)colors.primaryText else colors.secondaryText,650,center)
        hit(gc.code,gc.label,18,y,150,66)
    }
    val cw=444f/grid.cols
    val ch=307f/grid.rows
    for((i,k) in p.slots.withIndex()) {
        val x=184f+cw*(i%grid.cols)
        val y=121f+ch*(i/grid.cols)
        val w=cw-6f
        val h=ch-6f
        val on=i==selected
        val mid=x+w/2
        val cy=y+h/2
        val empty=k==""
        val rad=minOf(18f,h*.28f)
        rect(x,y,w,h,rad,when {on->(accent and 0xffffff) or 0x19000000;empty->colors.tone("0A202632","33000000");else->colors.tone("B3FFFFFF","19FFFFFF")})
        rect(x+1,y+1,w-2,h-2,rad,when {on->accent;empty->colors.tone("5557585E","50FFFFFF");else->colors.rim},if(on)3f else 1.5f)
        val label=all[k]?.title?:if(empty)"空格" else "不可用"
        val limit=((w-16)/16).toInt().coerceAtLeast(2)
        val name=if(label.length<=limit)label else label.take(limit-1)+"…"
        if(!empty && h>84) {
            val ink=when(k) {
                "Gold"->colors.goldTint
                "Bitcoin"->colors.blueInk
                "Weather"->colors.actionInk
                else->accent
            }
            dot(mid,cy-18,16f,ink)
            text("${i+1}",mid,cy-12,16f,colors.onAccent,750,center)
        }
        if(empty && h>84) {
            line(mid-11,cy-18,mid+11,cy-18,colors.secondaryText,2f)
            line(mid,cy-29,mid,cy-7,colors.secondaryText,2f)
        }
        text(name,mid,cy+if(h>84)26f else 6f,if(w<105)14f else 17f,if(empty)colors.secondaryText else colors.primaryText,600,center)
        hit("slot$i",label,x.toInt(),y.toInt(),w.toInt(),h.toInt())
    }
    frame()
}
