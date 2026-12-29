package dev.goldpulse

import android.graphics.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.*
import java.time.*

// The launcher applies a circular mask. Use its composite here with the same crop.
internal fun Art.brand(app:IsletsApp) {
    val icon=app.badge
    val shader=BitmapShader(icon,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP)
    shader.setLocalMatrix(Matrix().apply {
        setScale(60f/icon.width,60f/icon.height)
        postTranslate(27f,19f)
    })
    g.drawCircle(57f,49f,30f,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        this.shader=shader
    })
    text("浮岛",102f,62f,33f,colors.primaryText,720)
    line(191f,35f,191f,64f,colors.divider,1.3f)
}

private fun Art.miniCalendar(d:LocalDate) {
    cardSurface(colors.tone("F0EDE8","393639"),colors.tone("E5E3E4","2C2B30"))
    val c=colors.primaryText
    text("${d.monthValue} 月",23f,37f,20f,colors.warmInk,690)
    text("${d.dayOfMonth}",21f,100f,62f,c,600,spacing=-.04f)
    text(weekday(d),24f,132f,17f,c,580)
    val first=d.withDayOfMonth(1)
    for(i in 1..d.lengthOfMonth()){
        val idx=first.dayOfWeek.value-2+i
        val x=115f+idx%7*22
        val y=24f+idx/7*21
        if(i==d.dayOfMonth) dot(x,y,10.2f,colors.sunFill)
        text("$i",x,y+4f,12f,if(i==d.dayOfMonth)colors.onSun else if(idx%7>=5)colors.warmInk else c,610,center)
    }
}
private fun Art.bullion(x:Float,y:Float) {
    g.save();g.translate(x,y)
    poly(col("DA7C14"),0f,21f,39f,0f,72f,11f,81f,31f,42f,56f,0f,42f)
    poly(col("FFB046"),0f,21f,39f,34f,42f,56f,0f,42f)
    poly(col("F9D38A"),0f,21f,39f,0f,72f,11f,39f,34f)
    line(1f,21f,39f,34f,col("FFF1BF"),1.7f)
    line(39f,34f,71f,11f,col("FFF5BB"),1.7f)
    line(30f,19f,44f,11f,col("DFA63C"),2.3f)
    line(37f,21f,51f,13f,col("DFA63C"),2.3f)
    g.restore()
}
private fun Art.marketCard(gold:Boolean,app:IsletsApp,now:Long,on:Boolean) {
    val c=if(gold)colors.goldTint else colors.actionInk
    cardSurface(if(gold)colors.tone("EFEBE4","3A352D") else colors.tone("EAF0F4","2C3948"),if(gold)colors.tone("E2DFD9","292829") else colors.tone("DAE2EB","24282F"))
    glow(228f,90f,125f,if(gold)col("26F1A452") else col("1B6D9DE9"))
    for(j in 0..4) line(0f,18f+22*j,272f,18f+22*j,colors.tone("0A373F4D","0CFFFFFF"))
    if(gold) {
        g.save();g.translate(176f,38f);g.scale(.82f,.82f)
        bullion(21f,3f);bullion(0f,34f);bullion(7f,0f)
        g.restore()
    } else {
        g.save();g.rotate(13f,214f,82f)
        dot(219f,84f,43f,col("C25A16"))
        dot(214f,81f,43f,col("F88B41"))
        dot(214f,81f,38f,col("FFD3A1"),1.4f)
        text("B",214f,99f,52f,col("FFF2DC"),870,center)
        for(dx in listOf(206f,216f)) line(dx,57f,dx,105f,col("FFF2DC"),3f)
        g.restore()
    }
    val q=app.goldPrice
    val book=app.btcPrice
    val value=if(gold)q?.last else book?.mid
    val age=now-((if(gold) q?.time else book?.time)?:0L)
    text(if(gold)"GC  /  USD" else "BTC  /  USD",20f,39f,15f,c,700,spacing=.05f)
    val display=if(value!=null && on) moneyText(value) else if(gold)"黄金期货" else "比特币"
    text(display,18f,88f,if(display.length>=9)27f else 31f,colors.primaryText,670,spacing=-.035f)
    text(when{
        !on -> if(gold)"延迟行情" else "买卖中间价"
        value==null->"正在连接"
        gold && age in 0..1200 ->"延迟约 ${maxOf(1,(age+30)/60)} 分钟"
        !gold && age in 0..20->"实时中间价"
        else->"上次报价"
    },20f,125f,16f,c,570)
}

internal fun Art.hubHeader(app:IsletsApp,grouped:Boolean,ready:Boolean=true) {
    brand(app)
    val ink=colors.primaryText
    text(if(grouped)"分组模式" else "组件中心",210f,58f,22f,ink,610)
    fun button(key:String,label:String,x:Int,width:Int,offset:Float=0f) {
        rect(x.toFloat(),23f,width.toFloat(),52f,26f,colors.buttonFill)
        text(label,x+width*.5f+offset,56f,17f,ink,620,center)
        hit(key,label,x,20,width,58)
    }
    rect(316f,23f,138f,52f,26f,colors.selectedFill)
    glyph(25,340f,49f,20f,colors.onAccent)
    text("组件库",385f,55f,17f,colors.onAccent,640,center)
    text(widgets.size.toString(),431f,55f,13.5f,colors.onAccent,620,center)
    hit("library","组件库",316,20,138,58)
    if(app.workshop.record(90).unsealed(System.currentTimeMillis())>0)dot(443f,25f,7f,colors.alertInk)
    button("android","Android 组件",463,134)
    if(!ready || app.groups.switching || app.warning.isNotEmpty()) {
        text(app.warning.ifEmpty { "正在打开组件…" }.take(10),660f,55f,12f,ink,580,center)
    } else {
        button("groups",if(grouped)"独立模式" else "分组模式",606,108)
    }
    button("appearance","外观",723,72)
    button("hide","收起",804,72)
}

internal fun Art.appearanceMenu(mode:Appearance,systemDark:Boolean) {
    targets.clear()
    hit("dismiss","关闭外观菜单",0,0,w,h)
    rect(0f,0f,w.toFloat(),h.toFloat(),34f,col("5406090E"))
    rect(519f,92f,350f,212f,29f,col("27000000"))
    rect(520f,85f,348f,212f,28f,colors.tone("F6F7F8","2D2F34"))
    rect(521f,86f,346f,210f,27f,colors.rim,1.3f)
    for((i,item) in Appearance.entries.withIndex()) {
        val y=97+i*64
        val active=mode==item
        val ink=if(active)colors.onAccent else colors.primaryText
        if(active) rect(532f,y.toFloat(),324f,60f,21f,colors.selectedFill)
        text(item.label,554f,y+37f,19f,ink,620)
        if(item==Appearance.System) {
            text(if(systemDark)"当前深色" else "当前浅色",785f,y+36f,16f,if(active)ink else colors.secondaryText,510,right)
        }
        if(active) {
            line(812f,y+30f,819f,y+37f,ink,2.8f)
            line(819f,y+37f,832f,y+23f,ink,2.8f)
        }
        hit("theme/"+item.name,item.label,532,y,324,60)
    }
}

internal fun hubArt(app:IsletsApp,now:Long,ready:Boolean=app.restored,theme:Palette=app.colors):Art=Art(900,568,theme).apply {
    val tools=app.daily
    val current=Instant.ofEpochMilli(now)
    val local=current.atZone(ZoneId.systemDefault())
    val date=local.toLocalDate()
    hubSurface()
    hubHeader(app,false,ready)
    for((n,i) in Island.entries.withIndex()){
        val on=i in app.selected
        val left=26+n%3*288
        val top=96+n/3*231
        g.save();g.translate(left.toFloat(),top.toFloat())
        clip(0f,0f,272f,214f,25f)
        rect(0f,0f,272f,214f,0f,colors.tone("E9EBED","282A2F"))
        clip(0f,0f,272f,154f,0f)
        when(i){
            Island.Clock->{
                cardSurface(colors.tone("E1ECEC","2D3A40"),colors.tone("D5DFE2","232A30"))
                val t=current.atZone(zones[tools.zone].second)
                face(74f,77f,60f,t,false)
                text(zones[tools.zone].first,155f,48f,16f,colors.actionInk,620)
                text(two(t.hour)+":"+two(t.minute),153f,94f,36f,colors.primaryText,650,spacing=-.04f)
                text("${t.monthValue} 月 ${t.dayOfMonth} 日",156f,125f,15.5f,colors.primaryText)
            }
            Island.Weather->{
                val q=tools.weather
                val label=colors.skyLabel(q?.day==true)
                skyline(272f,154f,q?.day?:false,(q?.code?:0)>=51,tools.city==0)
                text(cities[tools.city].name,20f,39f,20f,label,630)
                text(if(q==null)"—" else "${q.temp}°",17f,99f,54f,label,560)
                text(when {q==null->if(tools.failed)"暂时离线" else "更新中"
                    q.stale(now/1000)||tools.failed->"缓存 · "+q.description
                    else->q.description},21f,130f,16.5f,label,600)
            }
            Island.Calendar->miniCalendar(date)
            Island.Timer->{
                cardSurface(colors.tone("F2E9E2","40332E"),colors.tone("E6DEDB","29262A"))
                val f=tools.focus
                val leftMs=f.left(now)
                progress(75f,77f,53f,leftMs/(f.minutes*60000f))
                for(sign in listOf(-1,1)) {
                    val y=77f+19*sign
                    line(61f,y,89f,y,colors.primaryText,3f)
                    line(65f,y,65f,77f+11*sign,colors.primaryText,2.5f)
                    line(85f,y,85f,77f+11*sign,colors.primaryText,2.5f)
                    line(65f,77f+11*sign,85f,77f-11*sign,colors.primaryText,2.5f)
                }
                poly(colors.sunFill,66f,94f,75f,85f,84f,94f)
                poly(col("FFBE82"),68f,66f,82f,66f,75f,73f)
                text(when {leftMs==0L->"时间到";f.until>0->"专注中";f.remaining<f.minutes*60000L->"已暂停";else->"倒计时"},147f,60f,17f,colors.warmInk,610)
                text(countdown(leftMs),144f,104f,35f,colors.primaryText,660,spacing=-.04f)
            }
            else->marketCard(i==Island.Gold,app,now/1000,on)
        }
        g.restore()
        text(i.title,18f,191f,19f,colors.primaryText,630)
        val c=if(on)colors.onAccent else colors.primaryText
        rect(167f,164f,91f,40f,20f,if(on)colors.selectedFill else colors.tone("D9FFFFFF","20FFFFFF"))
        line(183f,184f,195f,184f,c,2.4f)
        if(!on)line(189f,178f,189f,190f,c,2.4f)
        text(if(on)"关闭" else "打开",223f,190f,16f,c,660,center)
        g.restore()
        rect(1f,1f,270f,212f,24f,if(on)colors.tone("C4377AC6","E584C6FF") else colors.rim,if(on)1.6f else 1f)
        g.restore()
        hit(i.name,(if(on)"关闭" else "打开")+i.title,left,top,272,214)
    }
    frame()
}

@Composable
internal fun Hub(app:IsletsApp,m:Modifier) {
    val groups=app.groups
    val nav=LocalSpatialNavigator.current
    val host=app.hub
    val ext=app.external
    var menu by remember(host) { mutableStateOf(false) }
    var restoring by remember { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(host,ext.loaded) {
        if(host==null || !ext.loaded) return@LaunchedEffect
        if(!app.restored) {
            restoring=true
            delay(450)
            app.restoreWindows(nav)
            ext.requested=null
            app.restored=true
            restoring=false
        }
    }
    LaunchedEffect(host) {
        while(host!=null && isActive) {
            now=System.currentTimeMillis()
            app.daily.refresh()
            val step=if(app.daily.focus.until>0)1000 else 15000
            delay(step-now%step+10)
        }
    }
    // Render the catalog only. Never include a provider's RemoteViews in previews.
    LaunchedEffect(host,ext.loaded) {
        if(host==null || !ext.loaded) return@LaunchedEffect
        val file=java.io.File(app.filesDir,"catalog-preview")
        if(file.delete()) {
            val preview=catalog(app)
            val original=hubArt(app,System.currentTimeMillis())
            withContext(Dispatchers.IO) {
                for((key,a) in mapOf("catalog" to preview,"main" to original))
                    java.io.File(app.filesDir,key+".png").outputStream().use {
                        a.bmp.compress(Bitmap.CompressFormat.PNG,100,it)
                    }
            }
        }
    }
    // On-device preview generation is opt-in via an app-private marker.
    LaunchedEffect(host) {
        val marker=java.io.File(app.filesDir,"preview")
        if(host==null || !marker.exists()) return@LaunchedEffect
        delay(7200)
        if(!marker.exists()) return@LaunchedEffect
        val d=app.daily
        val n=System.currentTimeMillis()
        val local=Instant.ofEpochMilli(n).atZone(ZoneId.systemDefault())
        val views=mapOf("center" to hubArt(app,n),
            "weather" to Art(500,370,app.colors).apply { sky(d.city,d.weather,d.failed,n/1000) },
            "clock" to Art(400,400,app.colors).apply { clockPanel(local.withZoneSameInstant(zones[d.zone].second),zones[d.zone].first) },
            "timer" to Art(408,414,app.colors).apply { timerPanel(d.focus,n) },
            "calendar" to Art(420,406,app.colors).apply { calendarPanel(local.toLocalDate(),0) })
        withContext(Dispatchers.IO) {
            for((key,a) in views) java.io.File(app.filesDir,key+".png").outputStream().use {
                a.bmp.compress(Bitmap.CompressFormat.PNG,100,it)
            }
        }
        android.util.Log.i("Islets","Preview ready")
    }
    LaunchedEffect(host,ext.loaded,ext.requested,restoring) {
        if(host==null || !ext.loaded || restoring || !app.restored) return@LaunchedEffect
        val id=ext.requested?:return@LaunchedEffect
        ext.sources.firstOrNull { ext.linked[it.key]==id }?.let {
            if(groups.enabled) {
                groups.addSource(nav,it)
                groups.page=groups.orderedCards().indexOfFirst { c->c.key==it.key }.coerceAtLeast(0)/6
                ext.androidPage=false
            } else ext.show(nav,it)
        }
        ext.requested=null
    }
    if(app.workshop.browsing && !ext.androidPage) {
        Library(app,m,restoring)
        return
    }
    val art by remember { derivedStateOf {
        val a=when {
            ext.androidPage -> catalog(app)
            groups.enabled -> groupArt(app)
            else -> hubArt(app,now)
        }
        if(menu && !ext.androidPage) a.appearanceMenu(app.appearance.mode,app.appearance.systemDark)
        a
    } }
    CanvasPanel(art,m,"浮岛组件中心") { k->
        if(groups.switching || restoring || !app.restored) return@CanvasPanel
        app.warning=""
        when(k) {
            "library"->{app.workshop.browsing=true;app.workshop.message="";groups.note=""}
            "appearance"->menu=true
            "dismiss"->menu=false
            "theme/System","theme/Light","theme/Dark"->{
                app.appearance.select(Appearance.valueOf(k.substringAfter('/')))
                menu=false
            }
            "groups"->groups.switch(nav)
            "previousGroup"->{groups.note="";groups.page=(groups.page-1).coerceAtLeast(0)}
            "nextGroup"->{groups.note="";groups.page++}
            "hide"->host?.finish()
            "android"->{ext.androidPage=true;ext.message="";ext.toRemove=null;ext.reload()}
            "native"->{ext.androidPage=false;ext.toRemove=null}
            "linked","all"->{ext.onlyLinked=k=="linked";ext.index=0;ext.toRemove=null;ext.message=""}
            "refresh"->{ext.reload();ext.message="";ext.toRemove=null}
            "next","prev"->{ext.index=(ext.index+if(k=="next")1 else -1).coerceIn(0,maxOf(0,(ext.catalogItems().size-1)/6));ext.toRemove=null}
            "cancel"->ext.toRemove=null
            else->if(ext.androidPage && host!=null){
                ext.sources.firstOrNull { k=="use"+it.key || k=="ask"+it.key || k=="remove"+it.key }?.let { s->
                    when {
                        k.startsWith("ask")->ext.toRemove=s.key
                        k.startsWith("remove")->ext.remove(nav,s)
                        else->ext.toggle(host,nav,s)
                    }
                }
            } else if(groups.enabled) {
                val r=Rail.entries.firstOrNull { k.startsWith(it.id) }
                if(r!=null) {
                    val key=k.removePrefix(r.id)
                    if(key.isEmpty())groups.toggle(nav,r) else groups.assign(nav,key,r)
                }
            } else Island.entries.firstOrNull { it.name==k }?.let { app.toggle(nav,it) }
        }
        now=System.currentTimeMillis()
    }
}
