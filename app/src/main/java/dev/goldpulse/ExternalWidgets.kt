package dev.goldpulse

import android.appwidget.*
import android.content.*
import android.graphics.*
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.*
import android.widget.RemoteViews
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.pico.spatial.ui.platform.containers.SpatialNavigator
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import kotlinx.coroutines.*

private const val HOST=8244
internal const val BIND_CODE=6831
internal const val CONFIG_CODE=6832
internal const val CARD="AndroidCard"
internal const val FEISHU="com.ss.android.lark"
private const val CLOCK="com.android.deskclock"
private val featured=listOf("CalendarMediumWidgetProvider","CalendarSmallWidgetProvider","TodoMediumWidgetProvider",
    "TodoLargeWidgetProvider","DocMediumWidgetProvider","DocSmallWidgetProvider")
private val names=listOf("飞书日历 · 中","飞书日历 · 小","飞书任务 · 中","飞书任务 · 大","飞书文档 · 中","飞书文档 · 小")

internal data class Source(val info:AppWidgetProviderInfo,val name:String,val owner:String,val priority:Int,
    val width:Int,val height:Int,val icon:Bitmap?) {
    val component get()=info.provider
    val key get()=component.flattenToString()
    val size get()=when {width<360->"小号";height>300->"大号";else->"中号"}
    fun options()=Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,width)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,width)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,height)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,height)
        putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES,arrayListOf(SizeF(width.toFloat(),height.toFloat())))
    }
}

private fun source(app:Context,info:AppWidgetProviderInfo):Source {
    val pkg=info.provider.packageName
    val cls=info.provider.shortClassName.substringAfterLast('.')
    val pm=app.packageManager
    val owner=runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString() }.getOrDefault(pkg.substringAfterLast('.'))
    val idx=if(pkg==FEISHU)featured.indexOf(cls) else -1
    val priority=when { idx>=0->idx;pkg==CLOCK->6;pkg==FEISHU->7;else->8 }
    val name=when {
        idx>=0->names[idx]
        pkg==CLOCK && cls.startsWith("Analog")->"模拟时钟"
        pkg==CLOCK && cls.startsWith("Digital")->"数字时钟"
        else->runCatching { info.loadLabel(pm)?.toString()?.trim() }.getOrNull()?.takeIf { it.isNotEmpty() }?:owner
    }
    val density=app.resources.displayMetrics.density
    val minW=(info.minWidth/density).toInt()
    val minH=(info.minHeight/density).toInt()
    val compact=idx in listOf(1,5) || (idx<0 && minW<=210 && minH<=212 && minH>=minW*.68)
    val width=if(compact)304 else minW.coerceIn(442,620)
    val height=when {
        compact->300
        idx==3 || minH>=250 ->minH.coerceIn(370,535)
        else->minH.coerceIn(216,320)
    }
    val icon=runCatching {
        val d=info.loadIcon(app,app.resources.displayMetrics.densityDpi)?:pm.getApplicationIcon(pkg)
        val b=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888)
        d.setBounds(0,0,96,96); d.draw(Canvas(b)); b
    }.getOrNull()
    return Source(info,name,owner,priority,width,height,icon)
}

internal class ExternalWidgets(val app:IsletsApp) {
    val manager=AppWidgetManager.getInstance(app)
    private val prefs=app.getSharedPreferences("android-widgets",0)
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val delegate=object:AppWidgetHost(app,HOST) {
        override fun onCreateView(context:Context,id:Int,info:AppWidgetProviderInfo):AppWidgetHostView =
            WidgetSurface(context)
        override fun onProvidersChanged() { reload() }
        override fun onAppWidgetRemoved(appWidgetId:Int) {
            val key=linked.entries.firstOrNull { it.value==appWidgetId }?.key?:return
            linked=linked-key
            app.groups.remove(key)
            setOpen(opened-key)
            prefs.edit().remove("id/"+key).apply()
        }
        fun releaseViews() { clearViews() }
    }
    val host:AppWidgetHost get()=delegate
    var sources by mutableStateOf(emptyList<Source>())
    var loaded by mutableStateOf(false)
    var linked by mutableStateOf(emptyMap<String,Int>())
    var opened by mutableStateOf(prefs.getStringSet("shown",emptySet()).orEmpty().toSet())
    var message by mutableStateOf("")
    var busy by mutableStateOf(false)
    var requested by mutableStateOf<Int?>(null)
    var androidPage by mutableStateOf(false)
    var index by mutableIntStateOf(0)
    var onlyLinked by mutableStateOf(false)
    fun catalogItems()=if(onlyLinked) sources.filter { it.key in linked } else sources
    var toRemove by mutableStateOf<String?>(null)
    private val attached=mutableSetOf<WidgetSurface>()
    private var initialized=false
    private var scan:Job?=null
    private val pendingId get()=prefs.getInt("pending",0)
    private val pendingKey get()=prefs.getString("key",null)
    fun reload() {
        if(scan?.isActive==true)return
        scan=scope.launch {
            val list=withContext(Dispatchers.IO) {
                runCatching { manager.installedProviders }.getOrElse { emptyList() }
                    .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN!=0 &&
                        it.profile==android.os.Process.myUserHandle() }
                    .distinctBy { it.provider }
                    .mapNotNull { runCatching { source(app,it) }.getOrNull() }
                    .sortedWith(compareBy({it.priority},{it.owner},{it.name},{it.key}))
            }
            sources=list
            if(!initialized || list.isNotEmpty()) {
                initialized=true
                val known=mutableMapOf<String,Int>()
                for((k,v) in prefs.all) {
                    if(!k.startsWith("id/") || v !is Int) continue
                    val key=k.removePrefix("id/")
                    val real=runCatching { manager.getAppWidgetInfo(v)?.provider?.flattenToString() }.getOrNull()
                    if(real==key) known[key]=v
                }
                linked=known
                if(list.isNotEmpty() && !known.keys.containsAll(opened)) setOpen(opened.intersect(known.keys))
            }
            if(!loaded && list.isNotEmpty()) {
                // Provision a one-time preview only on a developer-marked installation.
                val preset=java.io.File(app.filesDir,"initial-horizontal")
                if(preset.exists() && app.groups.enabled) {
                    for(r in Rail.entries) {
                        val n=app.groups.tiles(r).size
                        val grid=when {
                            r==Rail.Left && n==2->Grid(1,2)
                            r==Rail.Right && n==3->Grid(2,2)
                            else->continue
                        }
                        app.groups.applyPlan(r,app.groups.preview(r,grid))
                    }
                    preset.delete()
                }
            }
            loaded=true
            if(java.io.File(app.filesDir,"rail-preview").delete()) {
                runCatching { checkGroupPreview(app) }.onFailure { Log.e("Islets","Preview check failed",it) }
            }
            Log.i("IsletsHost","Available=${list.size} calendar=${list.count { it.priority<2 }} linked=${linked.size}")
        }
    }
    fun setOpen(keys:Set<String>) {
        opened=keys
        prefs.edit().putStringSet("shown",keys).apply()
    }
    fun releaseIfClosed() {
        if(attached.isEmpty() && opened.isEmpty()) delegate.releaseViews()
    }
    fun attach(view:WidgetSurface) {
        if(attached.add(view) && attached.size==1) runCatching { host.startListening() }
            .onFailure { Log.w("IsletsHost","Listener failed ${it.javaClass.simpleName}") }
    }
    fun detach(view:WidgetSurface) {
        if(attached.remove(view) && attached.isEmpty()) runCatching { host.stopListening();releaseIfClosed() }
    }
    fun park(nav:SpatialNavigator) {
        for(key in opened) {
            val id=linked[key]?:continue
            runCatching { nav.closeWindowContainer(id=CARD,tag="widget-$id") }
        }
    }
    fun closeBySystem(id:Int) {
        if(app.groups.enabled)return
        val k=linked.entries.firstOrNull { it.value==id }?.key ?:return
        setOpen(opened-k)
        releaseIfClosed()
    }
    fun show(nav:SpatialNavigator,s:Source) {
        val id=linked[s.key]?:return
        if(runCatching {manager.getAppWidgetInfo(id)?.provider}.getOrNull()!=s.component) {
            remove(nav,s);message="组件已失效，请重新添加";return
        }
        runCatching {
            nav.openWindowContainer(id=CARD,tag="widget-$id",bundle=Bundle().apply {putInt("isletsId",id)})
            setOpen(opened+s.key)
            Log.i("IsletsHost","Opening id=$id")
        }.onFailure { message="打开失败，请重试";Log.w("IsletsHost","Open failed ${it.javaClass.simpleName}") }
    }
    fun close(nav:SpatialNavigator,s:Source):Boolean {
        val id=linked[s.key]?:return true
        return runCatching {
            nav.closeWindowContainer(id=CARD,tag="widget-$id")
            setOpen(opened-s.key)
        }.onFailure {message="关闭失败，请重试"}.isSuccess
    }
    fun remove(nav:SpatialNavigator,s:Source) {
        toRemove=null
        val id=linked[s.key]?:return
        if(!app.groups.enabled && s.key in opened && !close(nav,s))return
        if(runCatching {host.deleteAppWidgetId(id)}.isFailure){message="移除失败，请重试";return}
        app.groups.remove(s.key,nav)
        setOpen(opened-s.key)
        linked=linked-s.key
        prefs.edit().remove("id/"+s.key).apply()
        message="已解除此组件的绑定"
    }
    fun toggle(activity:LaunchActivity,nav:SpatialNavigator,s:Source) {
        if(busy)return
        toRemove=null;message=""
        when {
            app.groups.enabled && s.key in linked->{app.workshop.browsing=false;androidPage=false;app.groups.page=(app.groups.orderedCards().indexOfFirst { it.key==s.key }.coerceAtLeast(0))/6}
            s.key in opened->close(nav,s)
            linked.containsKey(s.key)->show(nav,s)
            else->begin(activity,s)
        }
    }
    @Suppress("DEPRECATION")
    private fun begin(activity:LaunchActivity,s:Source) {
        if(pendingId>0) cancel("")
        busy=true
        try {
            val id=host.allocateAppWidgetId()
            check(id>0)
            prefs.edit().putInt("pending",id).putString("key",s.key).apply()
            if(manager.bindAppWidgetIdIfAllowed(id,s.info.profile,s.component,s.options())) configure(activity)
            else {
                message="请在系统窗口中允许添加"
                val intent=Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,s.component)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE,s.info.profile)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS,s.options())
                }
                activity.startActivityForResult(intent,BIND_CODE)
                Log.i("IsletsHost","Requested system binding id=$id")
            }
        } catch(e:Exception) {
            Log.w("IsletsHost","Bind failed ${e.javaClass.simpleName}")
            cancel("系统暂时无法添加该组件")
        }
    }
    fun result(activity:LaunchActivity,code:Int,ok:Boolean) {
        if(pendingId<=0)return
        androidPage=true
        Log.i("IsletsHost","System result $code approved=$ok")
        if(!ok) { cancel("已取消添加"); return }
        try {
            if(code==BIND_CODE) configure(activity) else complete()
        } catch(e:Exception) {
            Log.w("IsletsHost","Setup failed ${e.javaClass.simpleName}")
            cancel("配置失败，请重新添加")
        }
    }
    private fun configure(activity:LaunchActivity) {
        val info=manager.getAppWidgetInfo(pendingId)?:error("Missing widget")
        check(info.provider.flattenToString()==pendingKey)
        val flags=AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL or AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE
        if(info.configure!=null && info.widgetFeatures and flags!=flags) {
            message="请完成组件配置"
            host.startAppWidgetConfigureActivityForResult(activity,pendingId,0,CONFIG_CODE,null)
        } else complete()
    }
    private fun complete() {
        val id=pendingId
        val key=pendingKey?:error("Missing provider")
        check(manager.getAppWidgetInfo(id)?.provider?.flattenToString()==key)
        prefs.edit().putInt("id/"+key,id).remove("pending").remove("key").apply()
        linked=linked+(key to id)
        if(!app.groups.enabled)setOpen(opened+key)
        busy=false;message="";requested=id
        Log.i("IsletsHost","Bound id=$id")
    }
    private fun cancel(reason:String) {
        val id=pendingId
        if(id>0) runCatching { host.deleteAppWidgetId(id) }
        prefs.edit().remove("pending").remove("key").apply()
        busy=false;message=reason
    }
}

internal class WidgetSurface(context:Context):AppWidgetHostView(context) {
    private val service get()=(context.applicationContext as IsletsApp).external
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        service.attach(this)
        Log.i("IsletsHost","Attached id=$appWidgetId")
    }
    override fun onDetachedFromWindow() {
        service.detach(this);super.onDetachedFromWindow()
    }
    private var received=false
    override fun updateAppWidget(remoteViews:RemoteViews?) {
        super.updateAppWidget(remoteViews)
        if(received || remoteViews==null)return
        received=true
        Log.i("IsletsHost","RemoteViews received id=$appWidgetId")
        postDelayed({if(isAttachedToWindow) Log.i("IsletsHost","Layout id=$appWidgetId ${width}x$height children=$childCount shown=$isShown")},550)
    }
    override fun getErrorView():View {
        Log.w("IsletsHost","RemoteViews error id=$appWidgetId")
        return super.getErrorView()
    }
}

class AndroidCardActivity:SpatialLaunchActivity() {
    var cardId=0
    override fun onDestroy() {
        val ext=(application as IsletsApp).external
        if(isFinishing && cardId>0) ext.closeBySystem(cardId)
        super.onDestroy()
        ext.releaseIfClosed()
    }
}

private fun Context.activityForCard():AndroidCardActivity? {
    var c=this
    while(c is ContextWrapper) {
        if(c is AndroidCardActivity)return c
        val next=c.baseContext?:return null
        if(next===c)break
        c=next
    }
    return null
}

@Composable
internal fun AndroidPanel(app:IsletsApp,id:Int,s:Source?,m:Modifier,w:Int,h:Int) {
    val context=LocalContext.current
    val remote=app.external
    val activity=context.activityForCard()
    SideEffect { activity?.cardId=id }
    val colors=app.colors
    val bg=remember(colors,s,w,h,remote.loaded) {
        Art(w,h,colors).apply {
            panelSurface()
            val short=s?.name?:"Android 组件"
            text(if(short.length>13) short.take(12)+"…" else short,23f,41f,19f,colors.primaryText,630)
            grid(w-34,34)
            if(s==null)text(if(remote.loaded)"请从组件中心重新添加" else "正在连接组件",w*.5f,h*.56f,18f,colors.secondaryText,500,center)
            frame()
        }
    }
    Box(m.size(w.dp,h.dp)){
        CanvasPanel(bg,Modifier,"Android 小组件"){app.external.androidPage=true;app.bringHub()}
        if(s!=null && id>0 && remote.linked[s.key]==id) {
            key(id) {
                AndroidView(factory={ ctx->
                    Log.i("IsletsHost","Creating id=$id activity=${activity!=null}")
                    val view=remote.host.createView(ctx,id,s.info)
                    view.setPadding(0,0,0,0)
                    view.updateAppWidgetSize(s.options(),listOf(SizeF(s.width.toFloat(),s.height.toFloat())))
                    view
                },modifier=Modifier.offset(14.dp,67.dp).size(s.width.dp,s.height.dp))
            }
        }
    }
}
