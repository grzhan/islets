package dev.goldpulse

import android.app.*
import android.content.*
import android.graphics.*
import android.media.MediaMetadata
import android.media.session.*
import android.net.*
import android.os.*
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import java.io.File
import kotlin.math.*

internal fun Face.desktop() {
    when(id){
        21->battery()
        22->resources()
        23->network()
        24->dock()
        25->spaces()
        26->remote()
        27->messages()
        else->computer()
    }
}
internal fun bytes(n:Long):String {
    val units=listOf("B","KB","MB","GB","TB")
    var i=0;var value=n.toDouble()
    while(value>=1024 && i<4){value/=1024;i++}
    return fmt(value,if(i<2)0 else 1)+" "+units[i]
}
internal fun Pad.deviceSample(ms:Long) {
    if(store.sandbox)return
    when(id) {
        21->{
            val state=context.registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))?:return
            val raw=state.getIntExtra(BatteryManager.EXTRA_LEVEL,-1)
            val scale=state.getIntExtra(BatteryManager.EXTRA_SCALE,100)
            if(raw<0 || scale<=0)return
            val pct=(100f*raw/scale).roundToInt().coerceIn(0,100)
            val plugged=state.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)>0
            val status=state.getIntExtra(BatteryManager.EXTRA_STATUS,0)
            v.set("pct" to pct,"plugged" to plugged,"status" to status)
            val prev=d.rows()
            val last=prev.lastOrNull()
            if(last==null || ms-last.optLong("at")>=120000 || pct!=last.optInt("pct")) {
                d.save((prev+obj("at" to ms,"pct" to pct)).takeLast(180))
            }
        }
        22->{
            val info=ActivityManager.MemoryInfo()
            context.getSystemService(ActivityManager::class.java).getMemoryInfo(info)
            val volume=StatFs(context.filesDir.absolutePath)
            v.set("mem" to info.totalMem,"free" to info.availMem,"size" to volume.totalBytes,
                "usable" to volume.availableBytes,"up" to SystemClock.elapsedRealtime())
        }
        23->{
            val cm=context.getSystemService(ConnectivityManager::class.java)
            val c=cm.getNetworkCapabilities(cm.activeNetwork)
            val kind=when {
                c==null->"未连接"
                c.hasTransport(NetworkCapabilities.TRANSPORT_VPN)->"VPN"
                c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)->"Wi-Fi"
                c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)->"有线网络"
                c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)->"蜂窝网络"
                else->"其他网络"
            }
            val rx=TrafficStats.getTotalRxBytes()
            val tx=TrafficStats.getTotalTxBytes()
            val dt=ms-v.l("at")
            val valid=rx>=0 && tx>=0 && dt in 200..8000 && rx>=v.l("rx") && tx>=v.l("tx")
            val down=if(valid)(rx-v.l("rx"))*1000/dt else 0L
            val up=if(valid)(tx-v.l("tx"))*1000/dt else 0L
            val points=(v.rows()+obj("down" to down,"up" to up)).takeLast(60)
            v.set("kind" to kind,"possible" to (rx>=0 && tx>=0),"rx" to rx,"tx" to tx,
                "down" to down,"up" to up,"at" to ms,"rows" to points,"valid" to valid)
        }
    }
}
private fun Face.battery() {
    val value=v.n("pct",-1)
    if(value<0){empty("等待读取电量","打开后从设备获取电池数据");return}
    val color=if(value<20)colors.alertInk else colors.rising
    ring(127,183,89,value/100.0,color,15)
    middle("$value%",193,42,ink,161,127)
    middle(when {
        v.n("status")==BatteryManager.BATTERY_STATUS_FULL ->"已充满"
        v.n("status")==BatteryManager.BATTERY_STATUS_CHARGING ->"充电中"
        v.b("plugged")->"已接电源"
        else->"使用电池"
    },228,18,color,149,127)
    val samples=d.rows().filter {now-it.optLong("at") in 0..21600000L}
    label("近期电量",253,109,191,21)
    spark(samples.map{it.optDouble("pct")},252,136,190,80,color,true)
    label(if(samples.size<2)"正在积累样本" else "自 "+hhmm(samples.first().optLong("at"))+" 起",252,253,193,16,muted)
    middle("仅在组件打开时采样，最多显示六小时",323,16,muted)
}
private fun Face.resources() {
    for(i in 0..1) {
        val total=v.l(if(i==0)"mem" else "size")
        val free=v.l(if(i==0)"free" else "usable")
        val c=if(i==0)accent else colors.rising
        val y=73+i*110
        box(20,y,440,98)
        label(if(i==0)"可用内存" else "可用存储",38,y+34,130,19)
        label(if(total>0)bytes(free)+" / "+bytes(total) else "暂无数据",440,y+35,264,19,c,640,right)
        progressBar(39,y+58,397,free.toDouble()/max(1L,total),c,12)
    }
    middle("设备运行时间   "+duration(v.l("up")),324,18,muted)
}
private fun Face.network() {
    val available=v.b("possible",true)
    label(v.s("kind","检测中"),206,39,141,16,muted)
    val selected=d.n("series")
    for(i in 0..1) {
        val x=20+224*i
        val c=if(i==0)accent else colors.rising
        box(x,66,216,90,if(i==selected)fade(c,30)else soft)
        label(if(i==0)"↓ 下载" else "↑ 上传",x+16,95,144,16,c)
        label(if(v.b("valid"))bytes(v.l(if(i==0)"down"else "up"))+"/s" else "—",x+16,134,187,25,ink,670)
        action("查看曲线",x,66,216,90){d.set("series" to i)}
    }
    spark(v.rows().map{it.optDouble(if(selected==0)"down"else "up",0.0)},34,184,410,91,if(selected==0)accent else colors.rising,true)
    middle(if(available)"设备网络流量   /   最近 60 个采样点" else "系统未开放流量统计",325,16,muted)
}
private data class AppEntry(val pkg:String,val title:String,val icon:Bitmap?)
private class Launcher {
    var apps by mutableStateOf(emptyList<AppEntry>())
    var loaded by mutableStateOf(false)
}
internal fun Pad.listApps() {
    if(store.sandbox)return
    val launcher=Launcher()
    resource=launcher
    scope.launch {
        launcher.apps=withContext(Dispatchers.IO) {
            runCatching {
                val pm=context.packageManager
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0)
                    .filter {it.activityInfo.packageName!=app.packageName}
                    .distinctBy {it.activityInfo.packageName}
                    .map {resolve->
                        val bmp=if(id!=24)null else runCatching {
                            val icon=resolve.loadIcon(pm)
                            Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888).apply{
                                icon.setBounds(0,0,96,96);icon.draw(Canvas(this))
                            }
                        }.getOrNull()
                        AppEntry(resolve.activityInfo.packageName,resolve.loadLabel(pm).toString(),bmp)
                    }.sortedBy{it.title}
            }.getOrDefault(emptyList())
        }
        launcher.loaded=true
    }
}
private fun Face.dock() {
    val launcher=pad.resource as? Launcher
    val list=launcher?.apps.orEmpty()
    val keys=d.strings("pins")
    val items=keys.mapNotNull {k->list.find{it.pkg==k}}
    val edit=v.b("edit")
    if(items.isEmpty())empty(if(launcher?.loaded==false)"正在查找应用" else "常用应用放这里","最多固定 8 个可启动的应用")
    for((i,t)in items.withIndex()){
        val x=20+i%4*111;val y=63+i/4*111
        box(x,y,106,104)
        if(t.icon!=null)g.drawBitmap(t.icon,null,Rect(x+24,y+8,x+82,y+66),Paint(Paint.FILTER_BITMAP_FLAG))
        else glyph(if(pad.store.sandbox)listOf(23,30,103,77,71,11)[i] else 24,x+53f,y+39f,36f,accent)
        middle(if(edit)"移除" else t.title,y+90,16,if(edit)colors.alertInk else ink,96,x+53)
        action(t.title,x,y,106,104){
            if(edit)d.set("pins" to keys-t.pkg)
            else{
                val intent=pad.context.packageManager.getLaunchIntentForPackage(t.pkg)
                if(intent==null)pad.toast("应用暂时无法启动") else pad.launch(intent)
            }
        }
    }
    buttons("刷新" to {pad.listApps()},(if(edit)"完成" else "整理") to {v.toggle("edit")},"＋ 固定" to {
        if(items.size>=8)pad.toast("请先移除一个应用")
        else {
            val choices=list.filter{it.pkg !in keys}
            pad.choose("固定应用",choices.map{it.title}){i->d.set("pins" to (items.map{it.pkg}+choices[i].pkg));v.set("edit" to false)}
        }
    })
}
private fun Face.spaces() {
    val gs=pad.app.groups
    val rows=d.rows()
    val grouped=gs.enabled
    val list=rows.withIndex().filter{it.value.optBoolean("group")==grouped}
    label(if(grouped)"分组模式" else "独立模式",219,40,123,16,muted)
    if(list.isEmpty())empty("保存你的工作区",if(grouped)"记录组内位置、尺寸和展开状态" else "记录打开的窗口，房间位置由系统决定")
    list.drop(page(list.size)*4).take(4).forEachIndexed {i,(index,r)->
        val name=r.optString("name")
        val count=if(grouped)Rail.entries.sumOf {r.getJSONObject(it.name).getJSONArray("tiles").length()}
            else r.getJSONArray("keys").length()
        val y=65+i*56
        fun apply() {
            val nav=pad.navigator?:return
            val previous=gs.snapshot("切换前")
            val msg=runCatching{gs.restoreSnapshot(nav,r){pad.store.previousSpaces[grouped]=previous}}
                .getOrElse{"工作区已失效"}
            pad.toast(msg)
        }
        row(y,name,"$count 个组件","切换"){apply()}
        action("管理工作区",20,y,274,50){
            pad.choose(name,listOf("切换","更新布局","重命名","删除")){j->
                when(j){
                    0->apply()
                    1->pad.ask("覆盖原有布局？",name){d.save(rows.replacing(index,gs.snapshot(name)))}
                    2->pad.input("工作区名称",name,30){d.save(rows.replacing(index,r.changed("name" to it)))}
                    3->pad.remove(name){d.save(rows.removed(index))}
                }
            }
        }
    }
    pager(list.size,width=161)
    btn("撤销",191,293,100){
        val nav=pad.navigator
        val prev=pad.store.previousSpaces[grouped]
        if(nav!=null && prev!=null) {
            val msg=runCatching {gs.restoreSnapshot(nav,prev){pad.store.previousSpaces.remove(grouped)}}
                .getOrElse{"工作区已失效"}
            pad.toast(msg)
        }
        else pad.toast("暂无可撤销的切换")
    }
    btn("保存当前",302,293,158,kind=1) {
        pad.input("工作区名称",limit=30) {d.save(listOf(gs.snapshot(it))+rows);v.set("page" to 0)}
    }
}

internal data class TrayItem(val key:String,val app:String,val label:String,val title:String,val body:String,val at:Long)
class TrayListener:NotificationListenerService() {
    companion object {
        private var instance:TrayListener?=null
        internal var items by mutableStateOf(emptyList<TrayItem>())
            private set
        internal fun refresh() {
            items=emptyList()
            val listener=instance?:return
            runCatching {listener.activeNotifications?.take(100)?.forEach {listener.onNotificationPosted(it)}}
        }
    }
    override fun onListenerConnected() {instance=this;refresh()}
    override fun onListenerDisconnected() {instance=null;items=emptyList()}
    override fun onDestroy() {if(instance===this){instance=null;items=emptyList()};super.onDestroy()}
    override fun onNotificationRemoved(sbn:StatusBarNotification) {
        items=items.filterNot {it.key==sbn.key}
    }
    override fun onNotificationPosted(sbn:StatusBarNotification) {
        val d=(application as IsletsApp).workshop.record(27)
        val name=sbn.packageName
        if(name !in d.strings("sources") || sbn.notification.visibility==Notification.VISIBILITY_SECRET)return
        val extras=sbn.notification.extras
        val label=runCatching{packageManager.getApplicationLabel(packageManager.getApplicationInfo(name,0)).toString()}.getOrDefault(name)
        val hide=!d.b("content")
        fun part(key:String)=if(hide)"" else runCatching{extras.getCharSequence(key)?.toString()?.take(350).orEmpty()}.getOrDefault("")
        val item=TrayItem(sbn.key,name,label,part(Notification.EXTRA_TITLE),part(Notification.EXTRA_TEXT),sbn.postTime)
        items=(listOf(item)+items.filterNot{it.key==item.key}).sortedByDescending {it.at}.take(32)
    }
}
private fun Pad.enabled()= !store.sandbox && runCatching {
    context.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(
        ComponentName(context,TrayListener::class.java))
}.getOrDefault(false)
private fun Face.access() {
    empty("需要通知访问权限",if(id==26)"读取播放会话并发送控制指令" else "默认不显示正文，消息不会写入磁盘")
    buttons("重新检测" to {pad.sessions()}, "打开系统设置" to {pad.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))})
}
private fun Face.messages() {
    if(!pad.enabled() && !v.b("mock")){access();return}
    val sources=d.strings("sources")
    val list=if(v.b("mock"))sources.mapIndexed{i,k->TrayItem(k,k,k,"","",now-i*730000)}else TrayListener.items.filter {it.app in sources}
    val body=d.b("content")
    if(list.isEmpty())empty(if(sources.isEmpty())"选择消息来源" else "暂无新消息","仅显示已选应用的当前通知")
    list.drop(page(list.size)*3).take(3).forEachIndexed {j,m->
        val y=63+j*57
        row(y,m.label,if(body)m.title else "正文已隐藏",hhmm(m.at)){
            if(body)pad.read(m.label,m.title+"\n"+m.body)else pad.toast("已隐藏正文")
        }
    }
    pager(list.size,3,20,236,185)
    btn("更新消息",219,236,241){TrayListener.refresh()}
    buttons("来源 ${sources.size}" to {
        val apps=(pad.resource as? Launcher)?.apps.orEmpty()
        val all=(sources+apps.map{it.pkg}).distinct()
        pad.choose("点选应用开启或关闭",all.map{k->(if(k in sources)"✓ " else "")+(apps.find{it.pkg==k}?.title?:k)}){i->
            val k=all[i];d.set("sources" to if(k in sources)sources-k else sources+k)
            TrayListener.refresh()
        }
    },(if(body)"隐藏正文" else "显示正文") to {d.toggle("content");TrayListener.refresh()},
        "权限" to {pad.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))})
}
private class Playing(val player:MediaController)
internal fun Pad.sessions() {
    if(id!=26 || !enabled()){if(id==26)resource=null;return}
    val result=runCatching {
        val manager=context.getSystemService(MediaSessionManager::class.java)
        val all=manager.getActiveSessions(ComponentName(context,TrayListener::class.java))
        val player=all.firstOrNull{it.playbackState?.state==PlaybackState.STATE_PLAYING}?:all.firstOrNull()
        val m=player?.metadata
        val state=player?.playbackState
        val offset=if(state?.state==PlaybackState.STATE_PLAYING) (SystemClock.elapsedRealtime()-state.lastPositionUpdateTime)*state.playbackSpeed else 0f
        v.set("track" to m?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
            "artist" to (m?.getString(MediaMetadata.METADATA_KEY_ARTIST)?:player?.packageName.orEmpty()),
            "dur" to (m?.getLong(MediaMetadata.METADATA_KEY_DURATION)?:0L),
            "pos" to ((state?.position?:0L)+offset.toLong()).coerceAtLeast(0),
            "playing" to (state?.state==PlaybackState.STATE_PLAYING))
        player?.let(::Playing)
    }
    resource=result.getOrNull()
}
private fun Face.remote() {
    if(!pad.enabled() && !v.b("mock")){access();return}
    val player=(pad.resource as? Playing)?.player
    if(player==null && !v.b("mock")) {
        empty("没有活跃的播放会话","请先在支持媒体控制的应用中播放音频")
        btn("重新检测",20,293,440,kind=1){pad.sessions()};return
    }
    val tc=player?.transportControls
    dot(113f,154f,79f,colors.tone("34383C","101115"))
    for(i in 1..6)dot(113f,154f,32f+i*6,0x26ffffff,1f)
    dot(113f,154f,26f,colors.sunFill)
    glyph(26,113f,154f,26f,colors.onSun)
    label(v.s("track").ifEmpty{"正在播放"},216,144,232,23,ink,650)
    label(v.s("artist"),216,183,232,17,muted)
    val length=v.l("dur")
    progressBar(25,251,428,v.l("pos").toDouble()/max(1L,length))
    action("调整进度",25,232,428,45){if(length>0)pad.number("跳转到第几秒？",min=0.0,max=length/1000.0){tc?.seekTo((it*1000).toLong())}}
    buttons("上一首" to {tc?.skipToPrevious()}, "下一首" to {tc?.skipToNext()},
        (if(v.b("playing"))"暂停" else "播放") to {if(v.b("playing"))tc?.pause() else tc?.play()})
}

internal fun Pad.desktopExample(now:Long) {
    check(store.sandbox)
    when(id){
        24->{
            val labels=listOf("浏览器","文件","日历","音乐","相册","笔记")
            resource=Launcher().apply { apps=labels.map{AppEntry(it,it,null)};loaded=true }
            d.set("pins" to labels)
        }
        25->d.save(listOf("办公","观影","休闲").mapIndexed{i,name->
            val sample=obj("name" to name,"group" to app.groups.enabled,"keys" to org.json.JSONArray(List(5-i){"sample"}))
            for(rail in Rail.entries)sample.put(rail.name,obj("tiles" to org.json.JSONArray(List(3-i){"sample"})))
            sample
        })
        26->v.set("mock" to true,"track" to "岛上的夏天","artist" to "示例音轨","dur" to 252000,"pos" to 98500,"playing" to true)
        27->{v.set("mock" to true);d.set("sources" to listOf("日历","消息","邮件"))}
    }
}
