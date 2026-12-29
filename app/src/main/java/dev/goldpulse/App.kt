package dev.goldpulse

import android.app.Application
import android.content.Intent
import com.pico.spatial.ui.foundation.dsl.*
import com.pico.spatial.ui.platform.resize.ContainerResizeType
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import androidx.compose.ui.unit.Dp
import android.graphics.Bitmap
import android.util.Log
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

class LaunchActivity : SpatialLaunchActivity() {
    override fun onStart() {
        super.onStart()
        (application as IsletsApp).visible = true
    }
    override fun onStop() {
        (application as IsletsApp).visible = false
        super.onStop()
    }
}
class SpotActivity : SpatialLaunchActivity() {
    override fun onStart() { super.onStart(); (application as IsletsApp).spotVisible=true }
    override fun onStop() { (application as IsletsApp).spotVisible=false; super.onStop() }
}

class IsletsApp : Application() {
    var spotVisible by mutableStateOf(false)
    var openedPair = false
    fun bringGold() {
        startActivity(Intent(this,LaunchActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP))
    }
    var visible by mutableStateOf(false)
    override fun onCreate() {
        super.onCreate()
        launch {
            DefaultWindowContainer {
                PicoTheme {
                    Watch(this@IsletsApp, Modifier.windowConstraints(
                        minWidth=640.dp, minHeight=420.dp, maxWidth=640.dp, maxHeight=420.dp))
                }
            }
            WindowContainer(
                id="Bitcoin", form=Form.Planar, defaultSize=WindowContainerSize(width=640.dp,height=420.dp),
                resizeType=ContainerResizeType.ContentSize, enableMaterialBackground=false,
                targetActivity=SpotActivity::class.java,
                placement={
                    containers.firstOrNull { it.id=="Default" }?.let {
                        Placement.placement(it,Placement.Orientation.Right,Dp.Unspecified)
                    } ?: Placement.none()
                }
            ) {
                PicoTheme {
                    BitcoinWindow(this@IsletsApp,Modifier.windowConstraints(
                        minWidth=640.dp,minHeight=420.dp,maxWidth=640.dp,maxHeight=420.dp))
                }
            }
        }
    }
}

@Composable
private fun Watch(app: IsletsApp, modifier: Modifier) {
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
    val navigator=LocalSpatialNavigator.current
    fun openBitcoin() {
        runCatching { navigator.openWindowContainer(id="Bitcoin",tag="spot") }
            .onFailure { Log.e("Islets","BTC window failed",it) }
            .onSuccess { app.openedPair=true; Log.i("Islets","Requested Bitcoin window") }
    }
    LaunchedEffect(visible) {
        if (visible && !app.openedPair) {
            delay(650)
            if (!app.openedPair) openBitcoin()
        }
    }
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
    val frame = remember(data,period,offline,clock,bars,failed) {
        drawPanel(data,period,offline,clock,bars,failed)
    }
    LaunchedEffect(data?.source,bars,offline) {
        if (developerPreview && data != null && bars != null && File(app.filesDir,"preview").exists()) {
            val snapshotTime=clock
            withContext(Dispatchers.IO) {
                PeriodView.entries.forEach { view ->
                    val points = chartPoints(data,view,bars)
                    Log.i("GoldPulse","${view.name} n=${points.size} start=${points.firstOrNull()?.time} end=${points.lastOrNull()?.time} price=${points.lastOrNull()?.px}")
                    File(app.filesDir,view.name.lowercase()+".png").outputStream().use {
                        drawPanel(data,view,offline,snapshotTime,bars,false).compress(Bitmap.CompressFormat.PNG,100,it)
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
        Box(Modifier.offset(302.dp,6.dp).size(97.dp,66.dp).clickable(onClickLabel="打开比特币窗口"){openBitcoin()})
        if (quote == null && offline) Box(Modifier.offset(0.dp,80.dp).size(640.dp,340.dp).clickable(enabled=!busy,onClickLabel="重试"){request++})
    }
}
