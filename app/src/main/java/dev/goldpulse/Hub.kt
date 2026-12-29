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
    text("浮岛",102f,62f,33f,ice,720)
    line(191f,35f,191f,64f,col("45DEEDFC"),1.3f)
}

private fun Art.miniCalendar(d:LocalDate) {
    previewSea(col("204575"),col("122845"))
    val c=ice
    text("${d.monthValue} 月",23f,37f,20f,sunrise,690)
    text("${d.dayOfMonth}",21f,100f,62f,c,600,spacing=-.04f)
    text(weekday(d),24f,132f,17f,c,580)
    val first=d.withDayOfMonth(1)
    for(i in 1..d.lengthOfMonth()){
        val idx=first.dayOfWeek.value-2+i
        val x=115f+idx%7*22
        val y=24f+idx/7*21
        if(i==d.dayOfMonth) dot(x,y,10.2f,sunrise)
        text("$i",x,y+4f,12f,if(i==d.dayOfMonth)inkBlue else if(idx%7>=5)col("FFBA8A") else c,610,center)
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
    val c=if(gold)goldTint else sea
    previewSea(if(gold)col("24435F") else col("164778"),col("0F233F"))
    glow(228f,90f,125f,if(gold)col("2DFBA13D") else col("253B98F8"))
    for(j in 0..4) line(0f,18f+22*j,272f,18f+22*j,col("0CA1D9FF"))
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
    text(display,18f,88f,if(display.length>=9)27f else 31f,ice,670,spacing=-.035f)
    text(when{
        !on -> if(gold)"延迟行情" else "买卖中间价"
        value==null->"正在连接"
        gold && age in 0..1200 ->"延迟约 ${maxOf(1,(age+30)/60)} 分钟"
        !gold && age in 0..20->"实时中间价"
        else->"上次报价"
    },20f,125f,16f,c,570)
}

internal fun hubArt(app:IsletsApp,now:Long,ready:Boolean=app.restored):Art=Art(900,568).apply {
    val tools=app.daily
    val current=Instant.ofEpochMilli(now)
    val local=current.atZone(ZoneId.systemDefault())
    val date=local.toLocalDate()
    oceanBase()
    brand(app)
    text("组件中心",212f,59f,22f,sea,570)
    rect(338f,23f,179f,52f,25f,glass)
    text("Android 组件",357f,56f,17f,sea,650)
    arrow(493f,49f,1,sea)
    hit("android","Android 组件",330,15,194,68)
    if(!ready || app.groups.switching || app.warning.isNotEmpty()) text(app.warning.ifEmpty { "正在打开组件…" }.take(11),725f,57f,15f,sea,580,right)
    else {
        rect(535f,23f,190f,52f,25f,col("306AA9FF"))
        rect(558f,39f,10f,20f,3f,ice,1.8f)
        rect(573f,39f,10f,9f,2f,ice,1.8f)
        rect(573f,52f,10f,7f,2f,ice,1.8f)
        text("分组模式",596f,56f,18f,ice,640)
        arrow(703f,49f,1,ice)
        hit("groups","切换分组模式",530,15,200,68)
    }
    rect(745f,23f,124f,53f,25f,glass)
    text("收起",796f,57f,18f,ice,590,center)
    line(827f,44f,834f,51f,ice,2.3f);line(834f,51f,841f,44f,ice,2.3f)
    hit("hide","收起组件中心",734,15,146,71)
    for((n,i) in Island.entries.withIndex()){
        val on=i in app.selected
        val left=26+n%3*288
        val top=96+n/3*231
        g.save();g.translate(left.toFloat(),top.toFloat())
        clip(0f,0f,272f,214f,25f)
        rect(0f,0f,272f,214f,0f,if(on)col("1A3B5D") else col("162F4B"))
        clip(0f,0f,272f,154f,0f)
        when(i){
            Island.Clock->{
                previewSea(col("17506A"),col("0B2747"))
                val t=current.atZone(zones[tools.zone].second)
                face(74f,77f,60f,t,false)
                text(zones[tools.zone].first,155f,48f,16f,sea,620)
                text(two(t.hour)+":"+two(t.minute),153f,94f,36f,ice,650,spacing=-.04f)
                text("${t.monthValue} 月 ${t.dayOfMonth} 日",156f,125f,15.5f,ice)
            }
            Island.Weather->{
                val q=tools.weather
                skyline(272f,154f,q?.day?:false,(q?.code?:0)>=51,tools.city==0)
                text(cities[tools.city].name,20f,39f,20f,ice,630)
                text(if(q==null)"—" else "${q.temp}°",17f,99f,54f,ice,560)
                text(when {q==null->if(tools.failed)"暂时离线" else "更新中"
                    q.stale(now/1000)||tools.failed->"缓存 · "+q.description
                    else->q.description},21f,130f,16.5f,ice,600)
            }
            Island.Calendar->miniCalendar(date)
            Island.Timer->{
                previewSea(col("283E60"),col("152542"))
                val f=tools.focus
                val leftMs=f.left(now)
                progress(75f,77f,53f,leftMs/(f.minutes*60000f))
                for(sign in listOf(-1,1)) {
                    val y=77f+19*sign
                    line(61f,y,89f,y,ice,3f)
                    line(65f,y,65f,77f+11*sign,ice,2.5f)
                    line(85f,y,85f,77f+11*sign,ice,2.5f)
                    line(65f,77f+11*sign,85f,77f-11*sign,ice,2.5f)
                }
                poly(coral,66f,94f,75f,85f,84f,94f)
                poly(col("FFBE82"),68f,66f,82f,66f,75f,73f)
                text(when {leftMs==0L->"时间到";f.until>0->"专注中";f.remaining<f.minutes*60000L->"已暂停";else->"倒计时"},147f,60f,17f,sunrise,610)
                text(countdown(leftMs),144f,104f,35f,ice,660,spacing=-.04f)
            }
            else->marketCard(i==Island.Gold,app,now/1000,on)
        }
        g.restore()
        text(i.title,18f,191f,19f,ice,630)
        val c=if(on)ice else sea
        rect(167f,164f,91f,40f,20f,if(on)selectedBlue else glass)
        line(183f,184f,195f,184f,c,2.4f)
        if(!on)line(189f,178f,189f,190f,c,2.4f)
        text(if(on)"关闭" else "打开",223f,190f,16f,c,660,center)
        g.restore()
        rect(1f,1f,270f,212f,24f,if(on)col("B479D5EA") else edgeBlue,if(on)1.8f else 1f)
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
            "weather" to Art(500,370).apply { sky(d.city,d.weather,d.failed,n/1000) },
            "clock" to Art(400,400).apply { clockPanel(local.withZoneSameInstant(zones[d.zone].second),zones[d.zone].first) },
            "timer" to Art(408,414).apply { timerPanel(d.focus,n) },
            "calendar" to Art(420,406).apply { calendarPanel(local.toLocalDate(),0) })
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
    val art by remember { derivedStateOf { if(ext.androidPage) catalog(app) else if(groups.enabled) groupArt(app) else hubArt(app,now) } }
    CanvasPanel(art,m,"浮岛组件中心") { k->
        if(groups.switching || restoring || !app.restored) return@CanvasPanel
        app.warning=""
        when(k) {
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
