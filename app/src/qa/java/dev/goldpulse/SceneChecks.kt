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
    // The month-long walkthrough advances only this sandbox's care clock.
    val started=System.currentTimeMillis()
    var dayOffset by mutableLongStateOf(0L)
    val store=Workshop(app,true) { System.currentTimeMillis()+dayOffset }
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
    fun face(i:Int)=Face(all.getValue(i),store.wallTime(),palette).render()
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
                // The renderer can be ready one poll before Compose shows
                // the surface. Only touch it once the host accepts gestures.
                if(states.all{it.optBoolean("ok")&&it.getJSONArray("errors").length()==0} &&
                    pages.all{it is SceneBrowser && it.acceptsInput}){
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
                tap(id,"$label · ${potMotifs[(i+1)%4]}纹")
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
            123->{
                // Sandbox wind() is silent. Drive the same playback state as the live pad.
                suspend fun mechanism()=page.inspect("""JSON.stringify({
                    gear:currentScene.root.getObjectByName('GearCrown').rotation.x,
                    drum:currentScene.root.getObjectByName('Drum').rotation.x,
                    boat:!!currentScene.root.getObjectByName('Sailboat'),
                    errors:renderState.errors.length
                })""")
                val still=mechanism()
                check(still.getBoolean("boat") && still.getInt("errors")==0)
                pad.v.set("playing" to true,"start" to SystemClock.elapsedRealtime(),
                    "step" to pad.d.beatMs,"score" to pad.d.chimeScore)
                revision++
                delay(720)
                val moving=mechanism()
                log("Clockwork $still -> $moving")
                check(moving.getInt("errors")==0 && moving.getDouble("drum")>still.getDouble("drum"))
                check(moving.getDouble("gear")<still.getDouble("gear"))
            }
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
                tap(id,"喂食");check(pad.d.n("food")==100)
                tap(id,"哄睡");delay(420);snap("sleeping")
                tap(id,"叫醒")
                tap(id,"换伙伴");delay(320);snap("house")
                check(face(id).targets.none{it.label=="云团兔"})
                tap(id,"潮芽");ready();snap("newPet")
            }
        }
        tap(id,"放大");delay(620)
        val large=content.pages().single()
        check(large.inspect().getBoolean("ok"))
        snap("large$id")
        tap(id,"还原")
    }
    suspend fun checkHome(pet:Pad){
        val book=store.home
        val tree=all.getValue(109)
        val date=java.time.LocalDate.now()
        fun change(op:Homestead.()->Homestead){
            val before=book.state
            check(book.save(before,before.op()))
            revision++
        }
        suspend fun model(name:String,expected:Boolean=true){
            val page=content.pages().single()
            val state=page.inspect("""JSON.stringify({backend:renderState.backend,
                visible:currentScene.root.getObjectByName('$name')?.visible,error:renderState.errors})""")
            check(state.getBoolean("visible")==expected){"$name $state"}
            check(state.getJSONArray("error").length()==0)
            check(state.getString("backend")==if(test==821)"webgl2" else "webgpu"){"$name $state"}
        }
        change{
            copy(balance=2500,petDays=6,treeDays=6,ripe=listOf(Harvest(3,6)))
                .buy(date,HomeItem.Ball).buy(date,HomeItem.Lights).buy(date,HomeItem.Night)
                .buy(date,HomeItem.Lantern,"日子闪闪发光")
                .shake(date).display(2,true,2).accompany(date,2)
        }
        tree.d.set("pot" to 2,"growth" to 6,"care" to 6)
        show=listOf(109);ready()
        tap(109,"浇水")
        tree.notice=""
        delay(330)
        model("Firefly0");model("VisitorGift");model("PartnerDew");model("GoldBud5")
        check(book.state.fruit && book.state.ripe==listOf(Harvest(2)))
        snap("lights")
        tap(109,"摇钱");tree.notice=""
        delay(430)
        model("GoldHarvest")
        snap("shaking")
        change{
            copy(ripe=listOf(Harvest(0),Harvest(1),Harvest(3))).shake(date)
                .hangCoin(4).hangCoin(5).hangCoin(6).hangCoin(7)
                .buy(date,HomeItem.Koi).buy(date,HomeItem.Blossom)
        }
        delay(2800)
        model("KoiPond");model("Firefly0",false);model("GoldHarvest",false)
        model("Blossom0");model("WishLantern")
        model("WindChime");model("ChimePattern0_2");model("ChimePattern3_3")
        snap("koi")
        tap(109,"拨风铃")
        delay(90)
        snap("chiming")
        check(tree.v.l("chime")>0L)
        tap(109,"放大");delay(380);snap("bigKoi")
        tap(109,"还原")
        change{copy(watered=null).water(date,2)}
        tap(109,"找金露 · 刻星纹")
        delay(280)
        touch(36f,76f)
        check(book.state.stars==0)
        tap(109,"帮我转过来")
        delay(1450)
        model("HiddenDew")
        tree.notice=""
        snap("findDew")
        val drop=content.pages().single().inspect("""JSON.stringify((()=>{
            const s=currentScene,p=s.root.getObjectByName('HiddenDew').getWorldPosition(s.vec()).project(s.camera);
            return {x:.5+p.x*.5,y:.5-p.y*.5}
        })())""")
        val beforeFind=book.state.balance
        touch(20f+232f*drop.getDouble("x").toFloat(),62f+218f*drop.getDouble("y").toFloat())
        check(book.state.stars==1 && book.state.balance==beforeFind)
        check(tree.d.n("total")==1 && !book.state.canFindDew(date))
        tree.notice=""
        show=listOf(82);ready()
        model("TreePendant");model("DewStar5");model("YarnBall");model("WishLantern")
        snap("ball")
        tap(82,"喂金果");pet.notice=""
        delay(240)
        model("GoldenFruit");model("Snack",false)
        snap("golden")
        touch(68f,154f)
        check(book.state.bond(2)!!.side == -1)
        delay(1300)
        snap("ballLeft")
        change{buy(date,HomeItem.Butterfly).buy(date,HomeItem.Aurora)}
        delay(300)
        model("PlayButterfly");model("YarnBall",false);model("Blossom0",false)
        snap("aurora")
        tap(82,"放大");delay(380);snap("bigAurora")
        tap(82,"还原")
        change { copy(crew=crew.map { if(it.species==2)it.copy(days=28) else it }) }
        val coins=book.state.balance
        tap(82,"小本领")
        tap(82,"挥挥手");delay(310);snap("wave")
        tap(82,"击掌");delay(263)
        model("HighFive");snap("highFive")
        touch(194f,134f)
        check(pet.v.n("palm",-1)==-1 && pet.v.n("eventKind")==PetTrick.HighFive.event)
        tap(82,"送颗心")
        delay(310);model("HeartGift");snap("heart")
        tap(82,"流星雨")
        delay(702);model("StarShower");model("HeartGift",false);snap("shooting")
        check(book.state.balance==coins)
        tap(82,"返回照料")
        tap(82,"浮岛家园");tap(82,"商店");tap(82,"池中锦鲤")
        ready();model("KoiPond")
        snap("tryKoi")
        val before=book.state
        touch(95f,140f);check(book.state===before)
        tap(82,"回商店")
        tap(82,"›")
        tap(82,"星月夜")
        ready();snap("tryNight")
        tap(82,"使用");pet.notice=""
        ready();model("PlayButterfly")
        snap("night")
        tap(82,"浮岛家园")
        tap(82,"小岛合影")
        ready()
        model("Buddy");model("Garden");model("WindChime");model("KoiPond")
        model("PlayButterfly");model("WishLantern")
        val saved=book.state
        log("Live island")
        sample(2)
        touch(329f,172f)
        model("GiftOfLight")
        snap("island")
        touch(167f,130f,52f,9f)
        check(content.pages().single().inspect().getInt("touches")>1)
        snap("islandTurn")
        check(book.state===saved)
        tap(82,"留影 · 28 金币")
        check(checkNotNull(pet.edit).save("那天的月亮")==null)
        pet.edit=null
        tap(82,"确认购买");pet.notice=""
        check(book.state.balance==saved.balance-28)
        tap(82,"浮岛家园");tap(82,"纪念册")
        val photo=book.state
        pet.d.switchPet(0)
        tree.d.set("pot" to 0)
        tap(82,"那天的月亮")
        ready()
        model("Buddy");model("TreePendant");model("KoiPond")
        val props=face(82).scene!!.props
        check(props.getInt("species")==2 && props.getInt("pot")==2)
        snap("islandReplay")
        check(book.state===photo)
        tap(82,"返回")
        change{copy(flowers=List(28){i->CareFlower(date.minusDays(27L-i),if(i%3==1)-1 else 2,if(i%3==0)-1 else 3)})}
        tap(82,"花历")
        tap(82,"建花岛")
        val initial=book.state
        for(kind in Landmark.entries){
            if(kind!=Landmark.Mill){
                tap(82,"换建筑")
                tap(82,kind.title)
            }
            ready()
            model("Landmark");model("PageBloom27")
            touch(200f,149f)
            model("Spore0")
            tap(82,"听花曲")
            delay(382)
            snap("isle"+kind.name)
            tap(82,"停止")
        }
        check(book.state===initial)
        tap(82,"建岛 · 280 金币")
        tap(82,"确认建岛");pet.notice=""
        check(book.state.balance==initial.balance-280 && book.state.activeIsle==0)
        tap(82,"返回");tap(82,"返回")
        ready();model("FlowerHorizon");snap("islePet")
        show=listOf(109)
        ready();model("FlowerHorizon");snap("isleTree")
        log("Four landmarks, chime playback, bloom animation and skyline passed")
    }
    suspend fun checkHatching(pet:Pad){
        val book=store.home
        val backend=if(test==824)"webgl2" else "webgpu"
        val prefix="birth$test"
        fun click(title:String){tap(82,title);pet.notice=""}
        fun has(title:String)=face(82).targets.any{it.label==title}
        suspend fun observe()=content.pages().single().inspect("""JSON.stringify((()=>{
            const c=currentScene,h=c.hatching,t=renderState,o=n=>c.root.getObjectByName(n);
            return {pet:c.buddy.visible,chosen:c.state.species,egg:o('Hatching').visible,
              age:h.age,phase:h.phase,frames:t.frames,errors:t.errors,backend:t.backend}
        })())""")
        suspend fun play(first:Boolean){
            val chosen=checkNotNull(pet.hatch)
            val before=book.state
            check(!has("起名字") && has("跳过"))
            if(first)snap(prefix+"Warm")
            ready()
            val page=content.pages().single()
            val start=observe()
            check(!start.getBoolean("pet") && start.getBoolean("egg")){"Revealed early $start"}
            check(start.getString("backend")==backend && start.getInt("chosen")==chosen.species)
            suspend fun at(target:Double):JSONObject = withTimeout(8000){
                var state=observe()
                while(state.getDouble("age")<target){
                    delay(33)
                    state=observe()
                }
                state
            }
            if(first){
                val crack=at(.535)
                check(!crack.getBoolean("pet") && crack.getBoolean("egg"))
                snap(prefix+"Crack")
                val peek=at(1.26)
                check(peek.getBoolean("pet") && peek.getBoolean("egg"))
                snap(prefix+"Peek")
                at(1.984)
                snap(prefix+"Jump")
                at(2.732)
                snap(prefix+"Wave")
            }else{
                at(1.43)
                check(!has("起名字") && has("跳过"))
                snap(prefix+"Next")
            }
            withTimeout(8200){while(chosen.playing)delay(50)}
            delay(181)
            val end=observe()
            check(end.getDouble("age")==-1.0 && end.getBoolean("pet") && !end.getBoolean("egg")){"$end"}
            check(content.pages().single()===page && end.getJSONArray("errors").length()==0)
            check(has("起名字") && !has("跳过") && book.state===before && chosen.species==pet.d.n("species"))
            val count=end.getInt("frames")-start.getInt("frames")
            check(count>=30){"Missing frames: $count"}
            log("$backend ${pets[chosen.species]} $count frames, no early poster or second payment")
            if(first)snap(prefix+"Welcome")
        }
        show=listOf(82)
        delay(390)
        check(book.state==Homestead())
        snap(prefix+"Egg")
        click("免费领养 · 随机相遇")
        check(book.state.crew.size==1 && book.state.balance==0)
        play(true)
        val previous=book.state
        click("重看破壳")
        delay(581)
        check(!observe().getBoolean("pet"))
        click("跳过")
        delay(248)
        check(!observe().getBoolean("egg") && book.state===previous)
        click("起名字")
        val editor=checkNotNull(pet.edit)
        check(editor.save(editor.initial)==null)
        pet.edit=null;pet.notice=""
        check(book.state.balance==12)
        ready()
        val named=book.state
        click("小本领")
        snap(prefix+"Tools")
        click("重看破壳")
        ready()
        delay(470)
        active=false
        delay(360)
        val paused=observe()
        delay(330)
        check(observe().getInt("frames")==paused.getInt("frames"))
        active=true
        withTimeout(11000){while(pet.hatch?.playing==true)delay(73)}
        snap(prefix+"Replay")
        click("返回照料")
        check(book.state===named && pet.d.s("name")==editor.initial)
        val fixture=named.copy(balance=140)
        check(book.save(named,fixture))
        click("换伙伴")
        click("邀请新伙伴")
        click("确认邀请")
        check(book.state.crew.size==2 && book.state.balance==0)
        play(false)
        check(book.state.crew.last().species!=previous.crew.single().species)
        snap(prefix+"Friend")
    }
    suspend fun runCards(pet:Pad){
        if(benchmark && test in 823..824){
            // Capture only this isolated, own-content QA display. There is no
            // microphone, external display capture or access to the real app.
            show=listOf(82)
            delay(400)
            val video=android.media.MediaRecorder(app)
            try {
                video.setVideoSource(android.media.MediaRecorder.VideoSource.SURFACE)
                video.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
                video.setOutputFile(File(folder,"birth$test.mp4"))
                video.setVideoEncoder(android.media.MediaRecorder.VideoEncoder.H264)
                video.setVideoSize(width,height)
                video.setVideoFrameRate(30)
                video.setVideoEncodingBitRate(11_000_000)
                video.prepare()
                display.surface=video.surface
                video.start()
                val start=SystemClock.uptimeMillis()
                revision++
                content.postInvalidateOnAnimation()
                delay(630)
                tap(82,"免费领养 · 随机相遇")
                val meeting=checkNotNull(pet.hatch)
                val score=mutableListOf<SoundCue>()
                var phase=-1
                withTimeout(14800){
                    do {
                        if(phase!=meeting.phase){
                            phase=meeting.phase
                            val elapsed=(SystemClock.uptimeMillis()-start).toInt()
                            log("hatch ${meeting.species} phase $phase at $elapsed")
                            score+=hatchSounds(phase,meeting.species).map{it.copy(atMs=it.atMs+elapsed)}
                        }
                        delay(16)
                    }while(phase<5)
                }
                delay(1190)
                video.stop()
                // Record just the game's synthesized notes on the same time
                // base as the video, even though sandbox playback is disabled.
                withContext(Dispatchers.IO){renderGameAudio(File(folder,"birth$test.wav"),score)}
            }finally{
                display.surface=reader.surface
                video.release()
            }
            check(pet.hatch?.playing==false && store.home.state.balance==0)
        }
        else if(test==822){
            homeMonth(pet,all.getValue(109),::tap,::ready,::snap,::log,
                select={ show=listOf(it) },
                setDay={ day->
                    dayOffset=localDate(started).minusDays(28L-day).atTime(11,0)
                        .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()-started
                    revision++
                },
                touchAt={x,y->touch(x,y)},
                touchDew={
                    val dew=content.pages().single().inspect("""JSON.stringify((()=>{
                        const s=currentScene,p=s.root.getObjectByName('HiddenDew').getWorldPosition(s.vec()).project(s.camera);
                        return {x:.5+p.x*.5,y:.5-p.y*.5}
                    })())""")
                    touch(20f+232f*dew.getDouble("x").toFloat(),62f+218f*dew.getDouble("y").toFloat())
                })
        }
        else if(test in 823..824)checkHatching(pet)
        else if(test in 820..821)checkHome(pet)
        else if(many){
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

            for(id in listOf(82,74,75,109,110,36,37,123).filter{test<4 || it==test}){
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
                        art.scene?.let{ScenePanel(pad,it,active,glOnly=test==821 || test==824)}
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
        if(test in 822..824){
            runCards(pet)
            return
        }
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
