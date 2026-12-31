package dev.goldpulse

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.Base64
import android.util.Log
import android.util.LruCache
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color as ComposeColor

internal val sceneIds=setOf(36,37,74,75,82,109,110,123)
internal data class SceneCard(
    val id:Int,val x:Int,val y:Int,val width:Int,val height:Int,
    val label:String,val props:JSONObject,val rig:String,
    val pick:((Boolean)->Unit)?=null,val hatch:PetHatch?=null,val tap:(Float,Float)->Unit
)

private object ScenePictures {
    val cache=object:LruCache<String,Bitmap>(12*1024*1024) {
        override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount
    }
    fun load(context:Context,id:Int,variant:Int):Bitmap? {
        val key="scenes/art/p${id}_$variant.webp"
        cache.get(key)?.let{return it}
        val bitmap=runCatching {context.assets.open(key).use {BitmapFactory.decodeStream(it)}}.getOrNull()
        if(bitmap!=null)cache.put(key,bitmap)
        return bitmap
    }
}

internal fun Art.sceneImage(app:IsletsApp,id:Int,variant:Int,x:Int,y:Int,width:Int,height:Int,corner:Int=20) {
    val image=ScenePictures.load(app,id,variant)?:return
    val scale=max(width.toFloat()/image.width,height.toFloat()/image.height)
    val dx=(image.width*scale-width)/2f
    val dy=(image.height*scale-height)/2f
    clip(x.toFloat(),y.toFloat(),width.toFloat(),height.toFloat(),corner.toFloat())
    g.drawBitmap(image,null,RectF(x-dx,y-dy,x+width+dx,y+height+dy),Paint(Paint.FILTER_BITMAP_FLAG))
    g.restore()
}

// The poster is also used by the offline catalog, during GPU initialization,
// and behind dialogs. No WebView is allocated for a catalog thumbnail.
internal fun Face.view3D(
    label:String,props:JSONObject,variant:Int=0,rig:String="",
    x:Int=20,y:Int=62,width:Int=440,height:Int=220,tap:(Float,Float)->Unit={_,_->}
) {
    if(id!=36 && id!=37)sceneImage(pad.app,id,variant,x,y,width,height)
    scene=SceneCard(id,x,y,width,height,label,props,rig,tap=tap)
}

internal fun Face.finalize3D() {
    val original=scene?:return
    val hatch=original.hatch
    if(hatch!=null && hatch.playing){
        btn("跳过",271,12,80,42,0,16){if(pad.hatch===hatch)hatch.phase=5}
        return
    }
    val large=v.b("enlarged")
    btn(if(large)"还原" else "放大",271,12,80,42,if(large)2 else 0,16){v.toggle("enlarged")}
    if(large){
        targets.removeAll{it.y>=59}
        box(13,59,454,289,colors.tone("F1F2F4","25262B"),22)
        val variant=when(id){
            74,110->d.n("decor")
            75->d.n("heat",1)
            82->d.n("species")
            109->d.n("pot")
            else->0
        }
        if(id!=36 && id!=37)sceneImage(pad.app,id,variant,14,60,452,286,21)
        scene=original.copy(x=14,y=60,width=452,height=286)
    }
    val area=checkNotNull(scene)
    action(area.label,area.x,area.y,area.width,area.height){area.tap(.5f,.5f)}
}

private object SceneFiles {
    private val source=LruCache<String,String>(14)
    private fun text(context:Context,file:String):String {
        return source.get(file)?:context.assets.open(file).bufferedReader().use { it.readText() }.also { source.put(file,it) }
    }
    private fun data(context:Context,name:String):String {
        return source.get(name)?:context.assets.open("scenes/$name").use {
            val mime=when(name.substringAfterLast('.')){
                "png"->"data:image/png;base64,"
                "webp"->"data:image/webp;base64,"
                "bin"->""
                else->"data:image/jpeg;base64,"
            }
            mime+Base64.encodeToString(it.readBytes(),Base64.NO_WRAP)
        }.also {source.put(name,it)}
    }

    fun page(context:Context,card:SceneCard,glOnly:Boolean):String {
        val file=when(card.id){
            36,37->"sky"
            74,110->"water"
            75->"fire"
            82->"buddy"
            109->"plant"
            123->"musicbox"
            ISLAND_SCENE->"island"
            else->error("No renderer")
        }
        // Only numeric/boolean state is used in the page. The fixed placeholder
        // origin provides a secure context without WebView file or network access.
        val config=obj("id" to card.id,"initial" to card.props,"gpu" to (!glOnly && card.id!=123))
        if(card.id==37)config.put("catalog",data(context,"hip.bin")).put("galaxy",data(context,"milkyway.jpg")).put("hills",data(context,"ridge.webp"))
        if(card.id==36){
            config.put("map",org.json.JSONArray(listOf(data(context,"lroc.jpg"),data(context,"lola.png"))))
            config.put("terrain",data(context,"luna.bin"))
        }
        val raw=buildString {
            append("window.CONFIG=");append(config);append(";\n")
            if(card.id==37){
                append("window.CONFIG.stars="+text(context,"stars.json")+";\n")
                append("window.CONFIG.labels="+text(context,"scenes/labels.json")+";\n")
            }
            val landmark=card.props.optInt("landmark")!=0
            val layers=if(landmark || card.props.optInt("horizon")!=0) listOf("landmarks") else emptyList()
            val models=layers + when {
                card.id==ISLAND_SCENE -> listOf("buddy","plant",file)
                card.id==123 -> listOf("atelier",file)
                card.id==82 && card.props.has("hatch") -> listOf("hatch",file)
                else -> listOf(file)
            }
            val runtime=if(card.id==123)listOf("viewer") else listOf("gpu","$file.gpu","viewer")
            for(n in listOf("three.min","kit")+models+runtime){
                append(text(context,"scenes/$n.js"));append("\n;\n")
            }
        }
        return """<!doctype html><html><head><meta charset="utf-8">
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
          <meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:">
          <style>html,body,canvas{margin:0;padding:0;width:100%;display:block;overflow:hidden;touch-action:none}</style>
          </head><body><canvas></canvas><script>"""+raw.replace("</script","<\\/script",ignoreCase=true)+"</script></body></html>"
    }
}

private object SceneBudget {
    val visible=mutableStateMapOf<Any,Boolean>()
    val level:Double get()=when(visible.size) {0,1,2->1.0;3,4->.83;else->.69}
}

@SuppressLint("SetJavaScriptEnabled","ViewConstructor")
internal class SceneBrowser(context:Context,val instance:Int,val onGone:()->Unit):WebView(context) {
    var gone=false
    var shown3D=false
    var lastState=""
    var lastActive=false
    val acceptsInput get() = !gone && shown3D && lastActive
    var complete by mutableStateOf(false)
    init {
        setBackgroundColor(Color.TRANSPARENT)
        isFocusable=false
        isFocusableInTouchMode=false
        isVerticalScrollBarEnabled=false
        isHorizontalScrollBarEnabled=false
        overScrollMode=View.OVER_SCROLL_NEVER
        isSaveEnabled=false
        isLongClickable=false
        isForceDarkAllowed=false
        importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        settings.apply {
            javaScriptEnabled=true
            allowFileAccess=false
            allowContentAccess=false
            blockNetworkLoads=true
            domStorageEnabled=false
            setSupportZoom(false)
            setSupportMultipleWindows(false)
            javaScriptCanOpenWindowsAutomatically=false
            mediaPlaybackRequiresUserGesture=true
        }
        webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=true
            override fun onPageFinished(view:WebView?,url:String?){if(!gone)complete=true}
            override fun onRenderProcessGone(view:WebView,detail:RenderProcessGoneDetail):Boolean{
                gone=true;onGone();return true
            }
        }
    }
    fun input(op:Int,x:Float,y:Float,pick:((Boolean)->Unit)?=null) {
        if(acceptsInput && x.isFinite() && y.isFinite())
            evaluateJavascript("window.interact&&interact($op,$x,$y)",if(pick==null)null else
                android.webkit.ValueCallback { response -> if(!gone && lastActive)pick(response=="true") })
    }
    fun push(props:String,active:Boolean) {
        if(gone||!complete||lastState==props)return
        if(active && !lastActive)onResume()
        lastState=props
        evaluateJavascript("window.updateState&&updateState($props)",null)
        if(!active && lastActive)onPause()
        lastActive=active
    }
    suspend fun report():String {
        if(gone)return "lost"
        val result=CompletableDeferred<String>()
        evaluateJavascript("""(function(){
          const r=window.renderState;
          if(!r)return "pending";
          return r.errors.length?"failure":r.ok?r.backend:"pending"
        })()""") {result.complete(it.trim('"'))}
        return withTimeoutOrNull(1850L){result.await()}?:"pending"
    }
    fun dispose() {
        if(!gone){
            evaluateJavascript("window.releaseScene&&releaseScene()",null)
            stopLoading();onPause()
        }
        gone=true
        destroy()
    }
}

@Composable
internal fun ScenePanel(pad:Pad,card:SceneCard,active:Boolean,glOnly:Boolean=false) {
    val visible=active && pad.edit==null && pad.pick==null && pad.question==null
    DisposableEffect(pad,visible){
        if(visible)SceneBudget.visible[pad]=true
        onDispose {SceneBudget.visible.remove(pad)}
    }
    val horizon=card.props.optInt("horizon")
    var attempt by remember(pad,card.rig,horizon){mutableIntStateOf(0)}
    var failed by remember(pad,card.rig,horizon){mutableStateOf(false)}
    val current by rememberUpdatedState(card)
    val state=remember(card.props.toString(),visible,SceneBudget.level) {
        JSONObject(card.props.toString()).put("active",visible).put("level",SceneBudget.level).toString()
    }
    val region=Modifier.offset(card.x.dp,card.y.dp).size(card.width.dp,card.height.dp)
        .clip(RoundedCornerShape(20.dp))
    if(failed){
        card.hatch?.let{hatch->LaunchedEffect(hatch){hatch.phase=5}}
        if(visible)Box(region,contentAlignment=Alignment.BottomCenter) {
            BasicText("重新加载 3D",Modifier.padding(10.dp).clip(RoundedCornerShape(18.dp))
                .background(ComposeColor(0xdd182431)).clickable {attempt=0;failed=false}
                .padding(horizontal=16.dp,vertical=8.dp),
                style=TextStyle(color=ComposeColor.White,fontSize=15.sp))
        }
        return
    }
    key(pad,card.rig,horizon,attempt) {
        val index=attempt
        var browser by remember{mutableStateOf<SceneBrowser?>(null)}
        var ready by remember{mutableStateOf(false)}
        fun recover() {
            if(index!=attempt)return
            if(index==0)attempt=1 else failed=true
        }
        Box(region){
            AndroidView(
                factory={ctx->SceneBrowser(ctx,index){recover()}.also{browser=it}},
                modifier=Modifier.fillMaxSize().graphicsLayer {
                    val birth=current.hatch
                    alpha=when{
                        !visible || !ready -> 0f
                        birth?.phase==0 -> birth.opacity
                        else -> 1f
                    }
                },
                onReset=null,
                onRelease={it.dispose()},
                update={w->w.push(state,visible)}
            )
            val v=browser
            val hatching=card.hatch?.takeIf{it.playing}
            if(hatching!=null)WaitForHatch(pad,hatching,v,visible,ready)
            LaunchedEffect(v) {
                if(v==null)return@LaunchedEffect
                val page=try {
                    withContext(Dispatchers.IO){SceneFiles.page(pad.app,card,glOnly || index!=0)}
                }catch(e:CancellationException){throw e}
                catch(_:Exception){recover();return@LaunchedEffect}
                if(!v.gone)v.loadDataWithBaseURL("https://islets.invalid/",page,"text/html","utf-8",null)
            }
            LaunchedEffect(v,visible) {
                if(v==null||!visible)return@LaunchedEffect
                var unreadySince=android.os.SystemClock.uptimeMillis()
                while(isActive&&!v.gone) {
                    val result=if(v.complete)v.report() else "pending"
                    if(result=="webgpu" || result=="webgl2"){
                        if(!ready)Log.i("Islets","Scene ${pad.id} $result")
                        ready=true;v.shown3D=true;unreadySince=0L
                    }else{
                        val now=android.os.SystemClock.uptimeMillis()
                        if(unreadySince==0L)unreadySince=now
                        ready=false;v.shown3D=false
                        if(result=="failure" || now-unreadySince>=11700L){
                            recover();return@LaunchedEffect
                        }
                    }
                    delay(if(ready)4200L else 130L)
                }
            }
            // Compose already maps these coordinates through Board.inTile. Sending
            // normalized deltas avoids dispatching unscaled MotionEvents to WebView.
            if(visible && hatching==null)Box(Modifier.fillMaxSize().pointerInput(pad,index) {
                awaitEachGesture {
                    val down=awaitFirstDown(requireUnconsumed=false)
                    down.consume()
                    val w=size.width.coerceAtLeast(1).toFloat()
                    val h=size.height.coerceAtLeast(1).toFloat()
                    val start=down.position
                    var prev=start
                    var moved=false
                    do {
                        val e=awaitPointerEvent().changes.firstOrNull{it.id==down.id}?:break
                        if(e.isConsumed)break
                        val pos=e.position
                        if(!moved && (pos-start).getDistance()>viewConfiguration.touchSlop)moved=true
                        if(moved){
                            val step=pos-prev
                            if(abs(step.x)+abs(step.y)>.03f)browser?.input(1,step.x/w,step.y/h)
                            prev=pos
                        } else if(!e.pressed && pos.x in 0f..w && pos.y in 0f..h){
                            val x=pos.x/w;val y=pos.y/h
                            val pick=current.pick
                            browser?.input(0,x,y,pick)
                            if(pick==null)current.tap(x,y)
                            pad.wake.trySend(Unit)
                        }
                        e.consume()
                    }while(e.pressed)
                }
            })
        }
    }
}
