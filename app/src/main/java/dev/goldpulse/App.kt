package dev.goldpulse

import com.pico.spatial.ui.platform.containers.WindowContainerScope
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import com.pico.spatial.ui.foundation.dsl.*
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.SpatialNavigator
import androidx.compose.ui.unit.Dp
import java.lang.ref.WeakReference
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import com.pico.spatial.ui.design.PicoTheme
import kotlinx.coroutines.*
import java.io.File

enum class Island(val title:String,val w:Int,val h:Int,val target:Class<out IslandActivity>) {
    Weather("天气",500,370,WeatherActivity::class.java),
    Clock("世界时钟",400,400,ClockActivity::class.java),
    Calendar("月历",420,406,CalendarActivity::class.java),
    Timer("专注计时",408,414,TimerActivity::class.java),
    Gold("COMEX 黄金",640,420,GoldActivity::class.java),
    Bitcoin("BTC 现货",640,420,SpotActivity::class.java);
    val tag get()=name.lowercase()
}

// Empty means the user closed the last component. Only a missing preference uses migration defaults.
internal fun restoreSelection(saved:Set<String>):Set<Island> =
    listOf(Island.Gold,Island.Bitcoin,Island.Weather,Island.Clock,Island.Calendar,Island.Timer)
        .filter { it.name in saved }.toSet()

class LaunchActivity : SpatialLaunchActivity() {
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==BIND_CODE || requestCode==CONFIG_CODE) (application as IsletsApp).external.result(this,requestCode,resultCode==RESULT_OK)
    }
    override fun onStart() {
        super.onStart()
        (application as IsletsApp).hub=this
    }
    override fun onStop() {
        val app=application as IsletsApp
        if(app.hub===this) app.hub=null
        super.onStop()
    }
}

abstract class IslandActivity(val item:Island) : SpatialLaunchActivity() {
    private val host get()=application as IsletsApp
    override fun onStart() {
        super.onStart()
        host.started(item,this)
    }
    override fun onStop() {
        host.stopped(item,this,isFinishing)
        super.onStop()
    }
    override fun onDestroy() {
        host.stopped(item,this,isFinishing)
        super.onDestroy()
    }
}
class SpotActivity : IslandActivity(Island.Bitcoin)
class GoldActivity : IslandActivity(Island.Gold)
class WeatherActivity : IslandActivity(Island.Weather)
class ClockActivity : IslandActivity(Island.Clock)
class CalendarActivity : IslandActivity(Island.Calendar)
class TimerActivity : IslandActivity(Island.Timer)

private fun WindowContainerScope.fixed(w:Int,h:Int)=Modifier.windowConstraints(
    minWidth=w.dp,minHeight=h.dp,maxWidth=w.dp,maxHeight=h.dp)

class IsletsApp : Application() {
    internal val badge by lazy {
        android.graphics.BitmapFactory.decodeResource(resources,R.mipmap.ic_spatial_launcher,
            android.graphics.BitmapFactory.Options().apply { inScaled=false;inSampleSize=4 })
    }
    internal val workshop by lazy { Workshop(this) }
    internal val groups by lazy { Groups(this) }
    internal val external by lazy { ExternalWidgets(this) }
    internal val daily by lazy { Daily(this) }
    var hub by mutableStateOf<LaunchActivity?>(null)
    private val prefs by lazy { getSharedPreferences("islands",0) }
    private val owners=mutableMapOf<Island,WeakReference<IslandActivity>>()
    private val shown=mutableStateMapOf<Island,Boolean>()
    val visible get()=active(Island.Gold)
    val spotVisible get()=active(Island.Bitcoin)
    fun active(item:Island)=if(groups.enabled) groups.active(item.name) else shown[item]==true
    var selected by mutableStateOf(emptySet<Island>())
        private set
    var restored by mutableStateOf(false)
    var warning by mutableStateOf("")
    var goldPrice by mutableStateOf<Quote?>(null)
    var btcPrice by mutableStateOf<Book?>(null)
    internal val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val pending=mutableMapOf<Island,Job>()

    private fun choose(i:Island,on:Boolean) {
        val next=if(on) selected+i else selected-i
        if(next==selected) return
        selected=next
        prefs.edit().putStringSet("open",next.map { it.name }.toSet()).apply()
        Log.i("Islets","Selected $next")
    }
    fun started(i:Island,a:IslandActivity) {
        pending.remove(i)?.cancel()
        owners[i]=WeakReference(a)
        shown[i]=true
        if(!groups.enabled) choose(i,true)
        Log.i("Islets","Started $i")
    }
    fun stopped(i:Island,a:IslandActivity,finished:Boolean) {
        if(owners[i]?.get()!==a) return
        shown.remove(i)
        if(finished) {
            owners.remove(i)
            if(!groups.enabled && !pending.containsKey(i)) choose(i,false)
        } else if(a.isDestroyed || a.isChangingConfigurations) owners.remove(i)
        Log.i("Islets","Stopped $i finished=$finished")
    }
    internal fun parkSingles(nav:SpatialNavigator) {
        workshop.park(nav)
        pending.values.forEach { it.cancel() }
        pending.clear()
        selected.toList().forEach { i->
            runCatching { nav.closeWindowContainer(id=i.name,tag=i.tag) }
                .onFailure { owners[i]?.get()?.finish() }
        }
    }
    internal suspend fun restoreWindows(nav:SpatialNavigator) {
        if(groups.enabled) {
            for(r in Rail.entries) if(groups.visible(r)) {
                groups.open(nav,r)
                delay(380)
            }
            return
        }
        for(i in selected.toList()) if(i in selected && !active(i)) {
            open(nav,i)
            delay(380)
        }
        for(k in workshop.opened.toList()) {
            if(k !in workshop.opened || groups.enabled)continue
            widgetsByKey[k]?.let { workshop.open(nav,it); delay(350) }
        }
        for(s in external.sources.filter { it.key in external.opened }) {
            if(s.key in external.opened) {
                external.show(nav,s)
                delay(350)
            }
        }
    }
    fun bringHub() {
        startActivity(Intent(this,LaunchActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }
    fun toggle(nav:SpatialNavigator,i:Island) {
        warning=""
        if(i !in selected) open(nav,i) else {
            pending.remove(i)?.cancel()
            runCatching { nav.closeWindowContainer(id=i.name,tag=i.tag) }
                .onSuccess { choose(i,false) }
                .onFailure { warning="关闭失败，请重试"; Log.w("Islets",warning,it) }
        }
    }
    fun open(nav:SpatialNavigator,i:Island) {
        if(active(i) || i in pending) return
        choose(i,true)
        pending[i]=scope.launch {
            delay(8500)
            pending.remove(i)
            if(owners[i]?.get()==null) {
                choose(i,false)
                warning="${i.title} 未能打开，请重试"
            }
        }
        runCatching { nav.openWindowContainer(id=i.name,tag=i.tag) }.onFailure {
            pending.remove(i)?.cancel()
            choose(i,false)
            warning="${i.title} 未能打开，请重试"
            Log.w("Islets",warning,it)
        }
    }
    internal val appearance by lazy { AppearanceState(prefs,resources.configuration) }
    internal val colors get()=appearance.colors

    override fun onConfigurationChanged(newConfig:android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        appearance.update(newConfig)
        Log.i("Islets","Appearance updated mode=${appearance.mode} dark=${colors.dark}")
    }

    override fun onCreate() {
        super.onCreate()
        Log.i("Islets","Appearance mode=${appearance.mode} systemDark=${appearance.systemDark}")
        val saved=prefs.getStringSet("open",setOf("Gold","Bitcoin")).orEmpty()
        selected=restoreSelection(saved)
        Log.i("Islets","Restoring $selected")
        external.reload()
        launch {
            DefaultWindowContainer { PicoTheme { Hub(this@IsletsApp,fixed(900,568)) } }
            WindowContainer(
                id=DESK,form=Form.Planar,defaultSize=WindowContainerSize(width=WW.dp,height=WH.dp),
                resizeType=ContainerResizeType.ContentSize,enableMaterialBackground=false,
                targetActivity=WorkshopActivity::class.java,
                placement={
                    val ref=containers.lastOrNull { it.id==DESK } ?: containers.firstOrNull { it.id=="Default" }
                    if(ref==null) Placement.none() else Placement.placement(ref,Placement.Orientation.Right,Dp.Unspecified)
                }
            ) {
                val id=bundle?.getInt("widgetId",0)?:0
                if(id in 1..100) PicoTheme { WidgetWindow(this@IsletsApp,spec(id),fixed(WW,WH),single=true) }
            }
            WindowContainer(
                id=CARD,form=Form.Planar,defaultSize=WindowContainerSize(width=470.dp,height=297.dp),
                resizeType=ContainerResizeType.ContentSize,enableMaterialBackground=false,
                targetActivity=AndroidCardActivity::class.java,
                placement={
                    val ref=containers.firstOrNull { it.id==CARD } ?: containers.firstOrNull { it.id=="Default" }
                    if(ref==null) Placement.none() else Placement.placement(ref,Placement.Orientation.Right,Dp.Unspecified)
                }
            ) {
                val id=bundle?.getInt("isletsId",0)?:0
                val ext=this@IsletsApp.external
                val source=ext.sources.firstOrNull { ext.linked[it.key]==id }
                val width=(source?.width?:442)+28
                val height=(source?.height?:216)+81
                PicoTheme { AndroidPanel(this@IsletsApp,id,source,fixed(width,height),width,height) }
            }
            for(r in Rail.entries) {
                WindowContainer(
                    id=r.id,form=Form.Planar,
                    defaultSize=WindowContainerSize(width=r.initial.w.dp,height=(r.initial.h+BAR).dp),
                    resizeType=ContainerResizeType.ContentSize,enableMaterialBackground=false,
                    targetActivity=when(r){
                        Rail.Left->LeftRailActivity::class.java
                        Rail.Right->RightRailActivity::class.java
                        Rail.Top->TopRailActivity::class.java
                    },
                    placement={
                        val ref=containers.firstOrNull { it.id=="Default" }
                        if(ref==null)Placement.none() else Placement.placement(ref,
                            when(r) {
                                Rail.Left->Placement.Orientation.Left
                                Rail.Right->Placement.Orientation.Right
                                Rail.Top->Placement.Orientation.Top
                            },Dp.Unspecified)
                    }
                ) {
                    val dim=this@IsletsApp.groups.size(r)
                    PicoTheme { Board(this@IsletsApp,r,fixed(dim.w,dim.h+BAR)) }
                }
            }
            for(item in Island.entries) {
                WindowContainer(
                    id=item.name, form=Form.Planar,
                    defaultSize=WindowContainerSize(width=item.w.dp,height=item.h.dp),
                    resizeType=ContainerResizeType.ContentSize, enableMaterialBackground=false,
                    targetActivity=item.target,
                    placement={
                        val direction=when(item) {
                            Island.Gold->Placement.Orientation.Left
                            Island.Bitcoin->Placement.Orientation.Right
                            Island.Weather->Placement.Orientation.Top
                            Island.Clock->if(containers.any { it.id=="Bitcoin" }) Placement.Orientation.Top else Placement.Orientation.Right
                            Island.Timer->if(containers.any { it.id=="Gold" }) Placement.Orientation.Bottom else Placement.Orientation.Left
                            else->Placement.Orientation.Bottom
                        }
                        val preferred=when(item) {
                            Island.Clock->"Bitcoin"
                            Island.Timer->"Gold"
                            else->"Default"
                        }
                        val ref=containers.firstOrNull { it.id==preferred }
                            ?:containers.firstOrNull { it.id=="Default" }
                        if(ref==null) Placement.none() else Placement.placement(ref,direction,Dp.Unspecified)
                    }
                ) {
                    PicoTheme {
                        val m=fixed(item.w,item.h)
                        when(item) {
                            Island.Gold -> Watch(this@IsletsApp,m)
                            Island.Bitcoin -> BitcoinWindow(this@IsletsApp,m)
                            else -> Everyday(this@IsletsApp,item,m)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Watch(app: IsletsApp, modifier: Modifier) {
    var quote by remember { mutableStateOf<Quote?>(null) }
    var offline by remember { mutableStateOf(false) }
    val prefs = remember { app.getSharedPreferences("gold",0) }
    var period by remember {
        mutableStateOf(PeriodView.entries.firstOrNull { it.name == prefs.getString("period",null) }
            ?: PeriodView.WEEK)
    }
    var history by remember { mutableStateOf<History?>(null) }
    var historyError by remember { mutableStateOf(false) }
    var historyRetry by remember { mutableIntStateOf(0) }
    val developerPreview = remember { File(app.filesDir,"preview").exists() }
    var request by remember { mutableIntStateOf(0) }
    var clock by remember { mutableLongStateOf(System.currentTimeMillis()/1000) }
    var busy by remember { mutableStateOf(false) }
    val visible = app.visible
    LaunchedEffect(quote) { app.goldPrice=quote }
    LaunchedEffect(request,visible) {
        if (!visible) return@LaunchedEffect
        clock = System.currentTimeMillis()/1000
        var refreshCount=0
        while (isActive) {
            busy = true
            try {
                val next = fetchQuote(app.cacheDir,quote,refreshCount++ % 12 == 0)
                if (next.time >= (quote?.time ?: 0)) {
                    quote = next
                    offline = false
                }
                Log.i("GoldPulse","GC ${next.source} ${next.last} time=${next.time} ticks=${next.ticks.size}")
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                offline = true
                if (quote==null) quote=previousQuote(app.cacheDir)
                Log.w("GoldPulse",e.message.orEmpty())
            }
            finally { busy = false }
            clock = System.currentTimeMillis()/1000
            if (!visible) break
            delay(if (offline || clock - (quote?.time ?: clock) > 3600) 90000L else 15000L)
        }
    }
    val data = quote
    val needBars = period.historical || developerPreview
    LaunchedEffect(data?.source, data?.time?.div(3600), needBars, historyRetry, visible) {
        if (!visible || data == null || !needBars) return@LaunchedEffect
        val cached = history
        if (cached != null && cached.source == data.source && cached.quoteHour == data.time/3600 &&
            chartPoints(data,PeriodView.MONTH,cached).isNotEmpty()) return@LaunchedEffect
        while (isActive) {
            historyError = false
            try {
                val loaded = fetchHistory(data,app.cacheDir)
                history = loaded
                Log.i("GoldPulse","GC bars: ${loaded.rows.size} hourly, ${loaded.daily.size} daily from ${loaded.source}")
                break
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if(history?.source != data.source) {
                    history=try { fetchHistory(data,app.cacheDir,true) }
                    catch(cancel:CancellationException) { throw cancel }
                    catch(_:Exception) { null }
                }
                historyError = true
                Log.w("GoldPulse","History unavailable: ${e.message}")
            }
            if (!visible) break
            delay(60000L)
        }
    }
    val bars = history?.takeIf { it.source == data?.source }
    val failed = historyError || (bars!=null && data!=null && period.historical &&
        chartPoints(data,period,bars).isEmpty())
    val colors=app.colors
    val frame = remember(colors,data,period,offline,clock,bars,failed) {
        drawPanel(colors,data,period,offline,clock,bars,failed)
    }
    LaunchedEffect(data?.source,bars,offline) {
        if (developerPreview && data != null && bars != null && File(app.filesDir,"preview").exists()) {
            val snapshotTime=clock
            withContext(Dispatchers.IO) {
                PeriodView.entries.forEach { view ->
                    val points = chartPoints(data,view,bars)
                    Log.i("GoldPulse","${view.name} n=${points.size} start=${points.firstOrNull()?.time} end=${points.lastOrNull()?.time} price=${points.lastOrNull()?.px}")
                    File(app.filesDir,view.name.lowercase()+".png").outputStream().use {
                        drawPanel(colors,data,view,offline,snapshotTime,bars,false).compress(Bitmap.CompressFormat.PNG,100,it)
                    }
                }
            }
        }
    }
    Box(modifier.size(640.dp,420.dp)) {
        Image(remember(frame){frame.asImageBitmap()},contentDescription=if(data == null) "正在连接行情"
              else "COMEX 黄金期货 ${data.last} 美元每盎司，${period.label}走势，延迟行情",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds)
        PeriodView.entries.forEachIndexed { index, view ->
            Box(Modifier.offset((TAB_X+index*TAB_W).dp,336.dp).size(TAB_W.dp,68.dp)
                .clickable(onClickLabel=view.label) {
                    if (view.historical && failed) historyRetry++
                    period=view
                    prefs.edit().putString("period",view.name).apply()
                })
        }
        if (period.historical && failed) {
            Box(Modifier.offset(32.dp,176.dp).size(576.dp,144.dp)
                .clickable(onClickLabel="重试历史行情") { historyRetry++ })
        }
        Box(Modifier.offset(408.dp,6.dp).size(220.dp,66.dp).clickable(enabled=!busy,onClickLabel="刷新行情"){request++; if (failed) historyRetry++})
        Box(Modifier.offset(302.dp,6.dp).size(97.dp,66.dp).clickable(onClickLabel="打开组件中心"){app.bringHub()})
        if (quote == null && offline) Box(Modifier.offset(0.dp,80.dp).size(640.dp,340.dp).clickable(enabled=!busy,onClickLabel="重试"){request++})
    }
}
