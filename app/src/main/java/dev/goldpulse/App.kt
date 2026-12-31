package dev.goldpulse

import com.pico.spatial.ui.platform.containers.WindowContainerScope
import android.app.Application
import android.content.Intent
import android.util.Log
import com.pico.spatial.ui.foundation.dsl.*
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import com.pico.spatial.ui.platform.containers.SpatialNavigator
import androidx.compose.ui.unit.Dp
import java.lang.ref.WeakReference
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import com.pico.spatial.ui.design.PicoTheme
import kotlinx.coroutines.*

enum class Island(val title:String,val w:Int,val h:Int,val target:Class<out IslandActivity>) {
    Weather("天气",500,370,WeatherActivity::class.java),
    Clock("世界时钟",400,400,ClockActivity::class.java),
    Calendar("月历",420,406,CalendarActivity::class.java),
    Timer("专注计时",408,414,TimerActivity::class.java),
    Gold("大宗商品",640,420,GoldActivity::class.java),
    Bitcoin("加密货币",640,420,SpotActivity::class.java),
    UsMarket("美股行情",640,420,UsMarketActivity::class.java),
    ChinaMarket("中国股市",640,420,ChinaMarketActivity::class.java);
    val tag get()=name.lowercase()
}

// Empty means the user closed the last component. Only a missing preference uses migration defaults.
internal fun restoreSelection(saved:Set<String>):Set<Island> =
    listOf(Island.Gold,Island.Bitcoin,Island.Weather,Island.Clock,Island.Calendar,Island.Timer,Island.UsMarket,Island.ChinaMarket)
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
class UsMarketActivity : IslandActivity(Island.UsMarket)
class ChinaMarketActivity : IslandActivity(Island.ChinaMarket)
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
    internal val miniatures by lazy { Miniatures(this) }
    internal val workshop by lazy { Workshop(this) }
    internal val groups by lazy { Groups(this) }
    internal val external by lazy { ExternalWidgets(this) }
    internal val daily by lazy { Daily(this) }
    var hub by mutableStateOf<LaunchActivity?>(null)
    private val prefs by lazy { getSharedPreferences("islands",0) }
    private val owners=mutableMapOf<Island,WeakReference<IslandActivity>>()
    private val shown=mutableStateMapOf<Island,Boolean>()
    private val markets=mutableMapOf<Island,MarketShelf>()
    internal fun market(item:Island)=markets.getOrPut(item){MarketShelf(this,item)}
    fun active(item:Island)=if(groups.enabled) groups.active(item.name) else shown[item]==true
    var selected by mutableStateOf(emptySet<Island>())
        private set
    var restored by mutableStateOf(false)
    var warning by mutableStateOf("")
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
        miniatures.restore(nav)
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
            Stage(id="Measure"){PicoTheme { MeasureStage(this@IsletsApp) }}
            DefaultWindowContainer { PicoTheme { Hub(this@IsletsApp,fixed(900,568)) } }
            WindowContainer(
                id=MINI,form=Form.Volumetric,defaultSize=WindowContainerSize(width=620.dp,height=584.dp,depth=550.dp),
                resizeType=ContainerResizeType.ContentSize,enableMaterialBackground=false,
                volumeAlignment=VolumeAlignment.Gravity,
                defaultVolumeBasePanelType=com.pico.spatial.ui.platform.resize.VolumeBasePanelType.None,
                targetActivity=MiniatureActivity::class.java,
                placement={
                    val ref=containers.lastOrNull {it.id==MINI}?:containers.firstOrNull{it.id=="Default"}
                    if(ref==null)Placement.none() else Placement.placement(ref,Placement.Orientation.Right,Dp.Unspecified)
                }
            ) {
                val id=bundle?.getInt("miniature",0)?:0
                if(widgetsById[id]?.volume==true) PicoTheme {
                    MiniatureWindow(this@IsletsApp,id,Modifier.windowConstraints(
                        minWidth=620.dp,maxWidth=620.dp,minHeight=584.dp,maxHeight=584.dp,
                        minDepth=550.dp,maxDepth=550.dp))
                }
            }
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
                val w=widgetsById[id]
                if(w?.panel==true) PicoTheme { WidgetWindow(this@IsletsApp,w,fixed(WW,WH),single=true) }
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
                            Island.Gold,Island.UsMarket->Placement.Orientation.Left
                            Island.Bitcoin,Island.ChinaMarket->Placement.Orientation.Right
                            Island.Weather->Placement.Orientation.Top
                            Island.Clock->if(containers.any { it.id=="Bitcoin" }) Placement.Orientation.Top else Placement.Orientation.Right
                            Island.Timer->if(containers.any { it.id=="Gold" }) Placement.Orientation.Bottom else Placement.Orientation.Left
                            else->Placement.Orientation.Bottom
                        }
                        val preferred=when(item) {
                            Island.Clock->"Bitcoin"
                            Island.Timer,Island.UsMarket->"Gold"
                            Island.ChinaMarket->"Bitcoin"
                            else->"Default"
                        }
                        val ref=containers.firstOrNull { it.id==preferred }
                            ?:containers.firstOrNull { it.id=="Default" }
                        if(ref==null) Placement.none() else Placement.placement(ref,direction,Dp.Unspecified)
                    }
                ) {
                    PicoTheme {
                        val m=fixed(item.w,item.h)
                        if(item.isTape) MarketWindow(this@IsletsApp,item,m)
                        else Everyday(this@IsletsApp,item,m)
                    }
                }
            }
        }
    }
}
