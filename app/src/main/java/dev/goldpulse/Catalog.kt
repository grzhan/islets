package dev.goldpulse

import android.graphics.RectF

private fun Art.cutLabel(s:String,n:Int)=if(s.length>n) s.take(n-1)+"…" else s

internal fun catalog(app:IsletsApp):Art=Art(900,568,app.colors).apply {
    val widget=app.external
    val items=widget.catalogItems()
    val total=items.size
    val pages=maxOf(1,(total+5)/6)
    val page=widget.index.coerceIn(0,pages-1)
    hubSurface()
    rect(26f,23f,116f,52f,25f,colors.buttonFill)
    arrow(50f,49f,-1,colors.primaryText);text("浮岛",70f,56f,19f,colors.primaryText,640)
    hit("native","返回浮岛",20,15,130,67)
    text("Android 组件",164f,59f,27f,colors.primaryText,680)
    val status=widget.message.ifEmpty {
        if(!widget.loaded)"正在查找组件" else "已绑定 ${widget.linked.size} 个    ·    共 ${widget.sources.size} 个"
    }
    text(status,720f,56f,17f,if(widget.message.isEmpty())colors.secondaryText else colors.primaryText,530,right)
    rect(745f,23f,124f,53f,25f,colors.buttonFill)
    text("收起",796f,57f,18f,colors.primaryText,590,center)
    line(827f,44f,834f,51f,colors.primaryText,2.3f);line(834f,51f,841f,44f,colors.primaryText,2.3f)
    hit("hide","收起",734,15,146,71)
    if(total==0) text(when {widget.onlyLinked->"还没有绑定，点「全部」选择组件";widget.loaded->"当前没有可添加的 Android 组件";else->"正在加载…"},450f,296f,21f,colors.secondaryText,540,center)
    for((j,s) in items.drop(page*6).take(6).withIndex()) {
        val x=26+j%2*432
        val y=96+j/2*128
        val bound=widget.linked.containsKey(s.key)
        val on=if(app.groups.enabled)app.groups.owner(s.key)!=null else s.key in widget.opened
        val pending=widget.toRemove==s.key
        val focus=widget.focused==s.key
        g.save();g.translate(x.toFloat(),y.toFloat())
        tint(0f,0f,416f,114f,24f,if(on)colors.tone("E7EEF5","333F4A") else colors.paper, colors.tone("E0E2E4","292B30"))
        if(focus)rect(2f,2f,412f,110f,22f,colors.actionInk,3f)
        else rect(1f,1f,414f,112f,23f,if(on)colors.tone("A6377AC6","C17EBCFF") else colors.rim,1.4f)
        rect(18f,25f,64f,64f,17f,colors.buttonFill)
        if(s.icon!=null)g.drawBitmap(s.icon,null,RectF(22f,29f,78f,85f),null)
        else text(s.owner.take(1),50f,65f,25f,colors.primaryText,660,center)
        if(pending) {
            text("解除此组件的绑定？",99f,42f,18f,colors.primaryText,650)
            text("取消",142f,86f,17f,colors.secondaryText,600,center)
            rect(240f,55f,146f,44f,22f,col("20EC553E"))
            text("确认解绑",313f,83f,17f,colors.alertInk,650,center)
            hit("cancel","取消",x+86,y+50,133,59)
            hit("remove"+s.key,"确认解绑",x+230,y+50,166,59)
        } else {
            val label=cutLabel(s.name,if(s.name.any{it.code>255})10 else 16)
            text(label,98f,49f,19f,colors.primaryText,640)
            val subtitle=if(s.priority<6) "飞书   ·   ${s.width} × ${s.height}" else cutLabel(s.owner,9)+"  ·  "+s.size
            text(subtitle,99f,81f,14.5f,colors.secondaryText,510)
            val label2=when {bound && app.groups.enabled->"分组";on->"关闭";bound->"打开";else->"+ 添加"}
            val top=if(bound)10f else 32f
            rect(304f,top,96f,49f,22f,if(on)colors.selectedFill else colors.buttonFill)
            text(label2,352f,top+31f,17f,if(on)colors.onAccent else colors.actionInk,660,center)
            hit("use"+s.key,label2+s.name,x+5,y+3,289,105)
            hit("use"+s.key,label2+s.name,x+294,y+2,117,if(bound)60 else 107)
            if(bound) {
                text("解除绑定",352f,90f,15.5f,colors.alertInk,600,center)
                hit("ask"+s.key,"解除绑定",x+294,y+63,117,49)
            }
        }
        g.restore()
    }
    rect(26f,489f,120f,55f,24f,colors.buttonFill)
    text("刷新列表",86f,524f,17f,colors.primaryText,590,center)
    hit("refresh","刷新组件列表",21,481,135,68)
    rect(162f,489f,234f,55f,25f,colors.tone("180F1012","44000000"))
    for(i in 0..1) {
        val x=166+i*113
        val name=if(i==0)"全部" else "已绑定"
        val active=(i==1)==widget.onlyLinked
        if(active)rect(x.toFloat(),493f,113f,47f,22f,colors.selectedFill)
        text(name,x+56f,523f,17f,if(active)colors.onAccent else colors.primaryText,620,center)
        hit(if(i==0)"all" else "linked",name,x,485,112,62)
    }
    for(i in 0..1) {
        val x=if(i==0)584 else 762
        val enabled=if(i==0)page>0 else page<pages-1
        val c=if(enabled)colors.primaryText else colors.quietText
        rect(x.toFloat(),489f,112f,55f,24f,colors.buttonFill)
        text(if(i==0)"上一页" else "下一页",x+56f,523f,17f,c,600,center)
        if(enabled)hit(if(i==0)"prev" else "next","翻页",x,482,112,68)
    }
    text("${page+1}/$pages",729f,523f,15f,colors.secondaryText,600,center)
    frame()
}
