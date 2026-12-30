package dev.goldpulse

import android.app.Presentation
import android.graphics.*
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.os.*
import android.view.*
import android.webkit.WebView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.savedstate.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File

internal class SceneLifecycle:LifecycleOwner,SavedStateRegistryOwner {
    private val state=SavedStateRegistryController.create(this)
    override val savedStateRegistry get()=state.savedStateRegistry
    override val lifecycle=LifecycleRegistry(this)
    init {state.performAttach();state.performRestore(null)}
}

private fun View.pages():List<WebView> = when(this) {
    is WebView->listOf(this)
    is ViewGroup->(0 until childCount).flatMap{getChildAt(it).pages()}
    else->emptyList()
}
private suspend fun WebView.inspect(script:String="JSON.stringify(window.renderState||{})"):JSONObject {
    val result=CompletableDeferred<String>()
    evaluateJavascript(script){result.complete(it)}
    val encoded=withTimeout(3500){result.await()}
    return if(encoded.startsWith('"'))JSONObject(org.json.JSONArray("[$encoded]").getString(0)) else JSONObject()
}

// A private, own-content-only display. The reader sees just the QA widgets,
// including Chromium compositor layers missed by a software bitmap of a View.
internal suspend fun sceneChecks(app:IsletsApp,folder:File,test:Int,palette:Palette,benchmark:Boolean=false) {
    check(app.packageName.endsWith(".qa"))
    val many=test==2 || test==3
    val width=if(many)1424 else 1040
    val height=if(many)1088 else 800
    val report=File(folder,"scenes$test.txt").apply {writeText("")}
    fun log(s:String){report.appendText(s+"\n");android.util.Log.i("WidgetCheck",s.take(235))}
    val reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,3)
    val display=checkNotNull(app.getSystemService(DisplayManager::class.java)
        .createVirtualDisplay("Islets scenes QA",width,height,320,reader.surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY))
    val dialog=Presentation(app,display.display,android.R.style.Theme_Material_NoActionBar_Fullscreen)
    val win=checkNotNull(dialog.window)
    val life=SceneLifecycle()
    val content=ComposeView(dialog.context)
    val store=Workshop(app,true)
    val all=sceneIds.associateWith{Pad(store,spec(it),dialog.context)}
    var show by mutableStateOf(listOf<Int>())
    var tileWidth by mutableIntStateOf(if(many)328 else 480)
    var active by mutableStateOf(true)
    var revision by mutableIntStateOf(0)
    var last:Bitmap?=null
    var capture=false
    var captured=0
    suspend fun snap(name:String){
        // Only publish a new compositor frame. Off-head the display can
        // take longer than a frame interval to resume delivering images.
        val previous=captured
        capture=true
        try {
            revision++
            content.postInvalidateOnAnimation()
            delay(205)
            withTimeout(3400){
                while(captured==previous){
                    win.decorView.postInvalidateOnAnimation()
                    delay(75)
                }
            }
        }finally{capture=false}
        check(captured>previous){"No new frame for $name"}
        val b=checkNotNull(last)
        val r=Bitmap.createBitmap(b,0,0,width,height)
        withContext(Dispatchers.IO){
            File(folder,"$name.png").outputStream().use {r.compress(Bitmap.CompressFormat.PNG,100,it)}
        }
        if(r!==b)r.recycle()
    }
    fun face(i:Int)=Face(all.getValue(i),System.currentTimeMillis(),palette).render()
    fun tap(id:Int,title:String){
        val a=face(id)
        val h=a.targets.firstOrNull{it.label==title}?:error("$id $title ${a.targets.map{it.label}}")
        a.tap(h.key);revision++
    }
    suspend fun touch(px:Float,py:Float,dx:Float=0f,dy:Float=0f) {
        val at=SystemClock.uptimeMillis()
        fun send(kind:Int,x:Float,y:Float){
            val e=MotionEvent.obtain(at,SystemClock.uptimeMillis(),kind,40f+x*tileWidth/240f,40f+y*tileWidth/240f,0)
            e.source=InputDevice.SOURCE_TOUCHSCREEN
            try {win.decorView.dispatchTouchEvent(e)}finally{e.recycle()}
        }
        send(MotionEvent.ACTION_DOWN,px,py);delay(48)
        if(dx!=0f || dy!=0f)for(i in 1..10){
            send(MotionEvent.ACTION_MOVE,px+dx*i/10f,py+dy*i/10f);delay(22)
        }
        send(MotionEvent.ACTION_UP,px+dx,py+dy)
        delay(232)
    }
    suspend fun ready() {
        delay(310)
        var states=listOf<JSONObject>()
        for(i in 1..74){
            val pages=content.pages()
            if(pages.size==show.size){
                states=pages.map{it.inspect()}
                if(states.all{it.optBoolean("ok")&&it.getJSONArray("errors").length()==0}){
                    check(pages.all{it.isHardwareAccelerated})
                    log("$show "+states.joinToString {it.optString("backend")+"/"+it.optJSONArray("size")+
                        " ready "+it.optInt("first")+"ms "+it.optString("fallback").take(116)})
                    return
                }
            }
            delay(150)
        }
        error("Loading $show got ${content.pages().size} $states")
    }
    // Split high-suspension probes into separate state machines. This also
    // keeps the outer coroutine within Android verifier register limits.
    suspend fun checkTank(id:Int,pad:Pad,page:WebView){
        check(pad.v.l("feed")>0)
        tap(id,"暂停");delay(760)
        val frames=page.inspect().getInt("frames")
        delay(380)
        check(page.inspect().getInt("frames")==frames)
        tap(id,"继续")
        if(id==110){
            tap(id,"近看")
            tap(id,"慢游")
            delay(641)
            suspend fun probe()=content.pages().single().inspect("""JSON.stringify({
                close:currentScene.state.close,slow:currentScene.state.slow,
                tint:currentScene.state.decor,count:currentScene.water.fish[0].spine.length,
                time:currentScene.view.time,flow:currentScene.water.uniforms.uT.value
            })""")
            val before=probe()
            check(before.getBoolean("close") && before.getBoolean("slow") && before.getInt("count")==20)
            delay(630)
            val after=probe()
            val ratio=(after.getDouble("flow")-before.getDouble("flow"))/
                (after.getDouble("time")-before.getDouble("time"))
            check(ratio in 0.409..0.451)
            log("Arowana close view, slow rate=" +ratio)
            for((n,name) in listOf("深海光","琥珀光","月光").withIndex()){
                tap(id,name)
                delay(383)
                check(probe().getInt("tint")== (n+1)%3)
                snap("light$n")
            }
            tap(id,"常速");tap(id,"全景");delay(333)
            check(!probe().getBoolean("close") && !probe().getBoolean("slow"))
        }
    }
    suspend fun checkHearth(id:Int,pad:Pad,page:WebView){
        check(pad.d.n("heat")==2)
        tap(id,"静止画面");delay(540)
        val frames=page.inspect().getInt("frames")
        delay(317)
        check(page.inspect().getInt("frames")==frames)
        for((j,heat) in listOf("旺","微","中").withIndex()){
            tap(id,"火势 $heat")
            delay(338)
            val level=page.inspect("""JSON.stringify({
                heat:currentScene.glow.heat.value,
                lamps:currentScene.candles.length
            })""")
            check(level.getInt("heat")==j && level.getInt("lamps")==4)
            snap("hearth$j")
        }
        tap(id,"继续画面");delay(483)
        check(page.inspect().getInt("frames")>frames+5)
        log("Hearth pause, 3 heat levels and resume OK")
    }
    suspend fun sample(seconds:Int){
        val pages=content.pages()
        val before=pages.map{it.inspect()}
        delay(seconds*1000L)
        val after=pages.map{it.inspect()}
        for(i in after.indices){
            val a=after[i];val b=before[i]
            val frames=a.getInt("frames")-b.getInt("frames")
            check(a.optBoolean("ok") && a.optInt("lost")==0 && a.getJSONArray("errors").length()==0)
            log("${show[i]} frames/s "+frames.toFloat()/seconds+" draws "+a.optInt("calls")+" triangles "+a.optInt("triangles"))
            if(show[i]>37)check(frames>=seconds*4)
        }
    }
    suspend fun checkEclipse(id:Int,pad:Pad){
        // Calibrate the Earth shadow against a total eclipse and its
        // neighbouring partial eclipse, independently of headset time.
        val date=java.time.LocalDate.of(2026,6,1)
        pad.v.set("delta" to java.time.temporal.ChronoUnit.DAYS.between(localDate(System.currentTimeMillis()),date).toInt())
        suspend fun event(action:String):LunarPass {
            tap(id,action)
            withTimeout(4200){while(pad.v.b("searchPass"))delay(55)}
            delay(360)
            return checkNotNull(pad.v.lunarPass())
        }
        val total=event("月食")
        check(total.total in 28.0..31.0)
        check(kotlin.math.abs(total.peak-java.time.Instant.parse("2026-03-03T11:34:00Z").toEpochMilli())<120000L)
        val page=content.pages().single()
        suspend fun state()=page.inspect("""JSON.stringify({
            power:currentScene.darkness.value,
            geo:currentScene.state.distance,
            exact:currentScene.scale(),
            off:currentScene.cone.w,
            north:currentScene.north.length(),
            zoom:currentScene.view.zoom,
            roll:currentScene.state.axis
        })""")
        val peak=state()
        log("Lunar maximum $peak")
        check(peak.getDouble("power")>.97 && peak.getDouble("off")>0)
        check(peak.getDouble("geo") in 350000.0..413000.0 && peak.getDouble("zoom")==1.0)
        check(peak.getDouble("north") in .9999..1.0001)
        snap("totality")
        tap(id,"播放")
        delay(625)
        check(pad.v.b("replaying")&&pad.v.n("moment") in -255..-56)
        tap(id,"暂停")
        val paused=pad.v.n("moment")
        delay(357)
        check(!pad.v.b("replaying")&&paused==pad.v.n("moment"))
        tap(id,"继续")
        delay(335)
        check(pad.v.n("moment")>paused)
        touch(279f,210f,114f,0f)
        check(!pad.v.b("replaying")&&pad.v.n("moment") in 92..121)
        snap("lunarEdge")
        touch(445f,209f)
        check(state().getDouble("power")<.128)
        tap(id,"食甚   "+hhmm(total.peak))
        check(pad.v.n("moment")==0)
        val last=event("下一场")
        check(last.peak>total.peak&&last.total==0.0)
        snap("partial")
        val again=event("上一场")
        check(kotlin.math.abs(again.peak-total.peak)<2000L)
        tap(id,"月相")
        tap(id,"今天")
        delay(380)
        check(pad.v.lunarPass()==null && !pad.v.b("replaying") && pad.v.n("delta")==0)
        log("Eclipse peak, playback, scrub, contact times, browse and return OK")
    }
    suspend fun checkTree(id:Int,pad:Pad,page:WebView){
        check(pad.d.n("growth")==1 && pad.d.n("care")==1)
        suspend fun live(p:WebView)=p.inspect("""JSON.stringify((()=>{
           const s=window.currentScene, get=id=>s.root.getObjectByName(id)
           return {spray:get("WateringCan").visible,dew:get("Dew0").visible,
             wet:s.state.water,n:s.state.growth,pot:s.state.pot,bud:get("Sprig0").scale.y,
             first:get("Sprig0").visible,second:get("Sprig1").visible,
             yaw:s.view.yaw,backend:window.renderState.backend,
             chosen:[0,1,2,3].filter(i=>get('Glaze'+i).visible).join(',')}
        })())""")
        delay(470)
        snap("watering")
        val poured=live(page)
        log("Watering $poured")
        check(poured.getBoolean("spray") && !poured.getBoolean("second"))
        check(poured.getInt("wet")==90 && poured.getInt("n")==1)
        check(kotlin.math.abs(poured.getDouble("yaw"))>.1)
        withTimeout(7000){
            while(true){
                val after=live(page)
                if(!after.getBoolean("spray")&&after.getBoolean("dew")&&after.getBoolean("first")){
                    log("Sprouted $after")
                    check(after.getDouble("bud") in .73..1.17)
                    break
                }
                delay(173)
            }
        }
        tap(id,"浇水")
        check(pad.d.n("growth")==1 && pad.d.n("total")==2 && pad.d.n("care")==1)
        delay(380)
        val second=live(page)
        check(second.getInt("wet")==100&&!second.getBoolean("second"))
        if(test==109){
            withTimeout(6000){while(live(page).getBoolean("spray"))delay(181)}
            for((i,label) in listOf("暖瓷白","朱砂红","霁蓝","翡翠青").withIndex()){
                tap(id,"换花盆")
                delay(210)
                val before=SystemClock.uptimeMillis()
                tap(id,label)
                ready()
                check(content.pages().single()===page)
                val state=live(page)
                check(state.getString("chosen")==((i+1)%4).toString())
                check(kotlin.math.abs(state.getDouble("yaw")-poured.getDouble("yaw"))<.0001)
                log("Glaze $label ready and camera retained at ${SystemClock.uptimeMillis()-before}ms check")
                check(state.getInt("pot")==((i+1)%4) && state.getInt("n")==1 && state.getInt("wet")==100)
                check(state.getBoolean("first") && !state.getBoolean("second") && !state.getBoolean("spray"))
                snap("porcelain$i")
            }
        }
    }
    suspend fun checkCard(id:Int){
        show=listOf(id);ready();delay(410)
        val pad=all.getValue(id)
        if(!benchmark && (id==74 || id==75))sample(3)
        if(benchmark){
            check(id!=37)
            tap(id,"放大")
            delay(840)
            val large=content.pages().single()
            val state=large.inspect("window.currentScene.fps=120;JSON.stringify(window.renderState)")
            log("Large $id "+state)
            delay(510)
            sample(6)
            snap("bench$id")
            tap(id,"还原");delay(280)
            return
        }
        snap("scene$id")
        val page=content.pages().single()
        val x=if(id==36||id==37||id==82||id==109)111f else 202f
        touch(x,152f,60f,12f)
        check(page.inspect().optInt("touches")>0){"$id drag"}
        touch(x,173f)
        when(id){
            74,110->checkTank(id,pad,page)
            109->checkTree(id,pad,page)
            75->checkHearth(id,pad,page)
            37->{
                suspend fun checkDome(guide:Int){
                    delay(270)
                    val inspect=content.pages().single().inspect("""JSON.stringify({
                        count:currentScene.catalogSize,
                        guide:currentScene.uniform.guide.value,
                        horizon:currentScene.state.horizon.length,
                        latitude:currentScene.uniform.forward.value.dot(currentScene.uniform.zenith.value),
                        aim:Math.sin(currentScene.view.pitch)
                    })""")
                    check(inspect.getInt("count")==5044 && inspect.getInt("horizon")==9)
                    check(inspect.getInt("guide")==guide)
                    check(kotlin.math.abs(inspect.getDouble("latitude")-inspect.getDouble("aim"))<.0001)
                }
                checkDome(0)
                tap(id,"星名");checkDome(0);snap("namedSky")
                suspend fun firstName()=content.pages().single().inspect("""JSON.stringify((()=>{
                    const a=currentScene.atlas,t=a.texts[0];
                    return {count:a.targets.length,pin:a.pin,bodies:currentScene.state.bodies.length,
                        key:t?.key,x:(t?.x+t?.w/2)/a.w,y:(t?.y+t?.h/2)/a.h}
                })())""")
                val target=firstName()
                log("Sky marker "+target)
                check(target.getInt("count")>0 && target.getInt("bodies")==18)
                touch(21+218*target.getDouble("x").toFloat(),63+218*target.getDouble("y").toFloat())
                checkDome(0)
                check(firstName().getInt("pin")==target.getInt("key"))
                snap("starPin")
                tap(id,"全部连线  ›");checkDome(1);snap("selectedStars")
                tap(id,"仅选中星座  ›");checkDome(2);snap("skyOnly")
                check(firstName().getInt("count")==0)
                tap(id,"纯净星空  ›");checkDome(0)
                tap(id,"放大");delay(420);checkDome(0)
                snap("large37")
                tap(id,"星名");checkDome(0);snap("largeNamed")
                tap(id,"星名");checkDome(0)
                val dragBefore=content.pages().single().inspect().optInt("touches")
                touch(257f,158f,-82f,-85f)
                checkDome(0);snap("pan37")
                check(content.pages().single().inspect().optInt("touches")>dragBefore)
                tap(id,"还原");delay(310)
                tap(id,"今晚 21 时");checkDome(0);snap("night37")
                touch(348f,228f,63f,0f)
                check(pad.v.n("cursor")>0)
                tap(id,"现在");checkDome(0)
                check(pad.v.n("cursor")==0)
                tap(id,"俯视");delay(390);check(content.pages().isEmpty());snap("skyDial")
                tap(id,"仰望");ready()
                checkDome(0)
                return
            }
            36->{
                val checkZoom=page.inspect("JSON.stringify({zoom:window.currentScene.view.zoom,terrain:window.currentScene.sphere.geometry.attributes.position.count})")
                check(checkZoom.getDouble("zoom")>1.9 && checkZoom.getInt("terrain")>51000)
                tap(id,"后一天");delay(360)
                val labels=mutableListOf<String>()
                val day0=java.time.LocalDate.of(2026,12,1)
                for(j in 0..30){
                    val ms=day0.plusDays(j.toLong()).atTime(12,0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val moment=io.github.cosinekitty.astronomy.Time.fromMillisecondsSince1970(ms)
                    labels+=moonLabel(ms,io.github.cosinekitty.astronomy.moonPhase(moment))
                }
                check(labels.toSet().size==8){"Lunar labels $labels"}
                check(labels.count{it=="满月"}==1)
                checkEclipse(id,pad)
                check(labels.windowed(2).none{it[0]==it[1] && it[0] in setOf("满月","新月","上弦月","下弦月")})
            }
            82->{
                check(pad.v.l("happy")>0)
                tap(id,"喂食");check(pad.d.n("food")==99)
                tap(id,"哄睡");delay(420);snap("sleeping")
                tap(id,"叫醒")
                tap(id,"换伙伴");delay(320);snap("house")
                tap(id,"云团兔");ready();snap("newPet")
            }
        }
        tap(id,"放大");delay(620)
        val large=content.pages().single()
        check(large.inspect().getBoolean("ok"))
        snap("large$id")
        tap(id,"还原")
    }
    suspend fun runCards(pet:Pad){
        if(many){
            show=if(test==2) listOf(82,75,74,109) else listOf(110,36,37,82)
            ready();delay(880);sample(5)
            if(test==2){
                val before=content.pages().first().inspect().optInt("touches")
                touch(130f,137f,68f,18f)
                check(content.pages().first().inspect().optInt("touches")>before){"Scaled drag"}
                touch(135f,117f)
                check(pet.v.l("happy")>0){"Scaled tap"}
            }
            snap("groupScene$test")
        }else{

            for(id in listOf(82,74,75,109,110,36,37).filter{test<4 || it==test}){
                checkCard(id)
            }
        }
        active=false
        delay(760)
        val pages=content.pages()
        val suspended=pages.map{it.inspect().optInt("frames")}
        delay(520)
        check(pages.map{it.inspect().optInt("frames")}==suspended)
        active=true
        delay(630)
        pages.forEachIndexed {i,w->if(show[i]>37)check(w.inspect().optInt("frames")>suspended[i])}
        log("PASS")
    }
    try {
        win.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        win.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.rgb(31,38,42)))
        win.decorView.setViewTreeLifecycleOwner(life)
        win.decorView.setViewTreeSavedStateRegistryOwner(life)
        life.lifecycle.currentState=Lifecycle.State.RESUMED
        val bg=androidx.compose.ui.graphics.Color(if(palette.dark)0xff242626 else 0xffccd1d3)
        content.setContent {
            Box(Modifier.fillMaxSize().background(bg)){
                show.forEachIndexed {i,id->key(id){
                    val pad=all.getValue(id)
                    val t=Tile("w$id",20f+(i%2)*344,20f+(i/2)*262,tileWidth.toFloat())
                    val card=Card("w$id",pad.item.title,WW,WH)
                    val art=remember(pad,revision){derivedStateOf{face(id)}}.value
                    Box(Modifier.offset(t.x.dp,t.y.dp).inTile(t,card)){
                        CanvasPanel(art,Modifier,pad.item.title){art.tap(it);revision++}
                        art.scene?.let{ScenePanel(pad,it,active)}
                        if(pad.pick==null)InteractiveLayer(pad,art,active)
                    }
                }}
            }
        }
        reader.setOnImageAvailableListener({r->
            r.acquireLatestImage()?.use { frame->
                if(capture){
                    val p=frame.planes[0]
                    val b=last?:Bitmap.createBitmap(p.rowStride/p.pixelStride,frame.height,Bitmap.Config.ARGB_8888)
                    b.copyPixelsFromBuffer(p.buffer);last=b;captured++
                }
            }
        },Handler(Looper.getMainLooper()))
        dialog.setContentView(content,ViewGroup.LayoutParams(-1,-1))
        dialog.show()
        val pet=all.getValue(82)
        val now=System.currentTimeMillis()
        pet.d.set("name" to "小芽","birth" to now-3*86_400_000L,"at" to now,"hat" to 1,"earned" to 10)
        pet.d.switchPet(2)
        check(pet.d.s("name")=="")
        pet.d.set("name" to "橘子","birth" to now,"at" to now,"hat" to 3,"play" to 88)
        pet.d.switchPet(0)
        check(pet.d.s("name")=="小芽"&&pet.d.n("hat")==1)
        pet.d.switchPet(2)
        check(pet.d.s("name")=="橘子"&&pet.d.n("play")==88)
        val water=Record()
        water.waterTree(now);water.waterTree(now)
        check(water.n("growth")==1&&water.n("total")==2&&water.moisture(now)==100)
        water.waterTree(now+86_400_000L)
        check(water.n("growth")==2&&water.moisture(now+86_400_000L)<100)
        all.getValue(37).d.set("dome" to true)
        all.getValue(74).d.set("count" to if(many)5 else 9)
        runCards(pet)
    }finally{
        reader.setOnImageAvailableListener(null,null)
        dialog.dismiss()
        content.disposeComposition()
        all.values.forEach {it.close()}
        life.lifecycle.currentState=Lifecycle.State.DESTROYED
        display.release();reader.close();last?.recycle()
    }
}
