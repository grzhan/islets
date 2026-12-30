package dev.goldpulse

import android.os.Bundle
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import com.pico.spatial.ui.platform.containers.SpatialNavigator
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.lang.ref.WeakReference
import kotlin.math.*

internal const val MINI="Miniature"
private const val BAR_3D="actions"

// The spatial system owns each container's world pose. Only the open set and
// object-level preferences are persisted by Islets, separately from rails.
internal class Miniatures(val app:IsletsApp) {
    private val prefs=app.getSharedPreferences("miniatures",0)
    val audio=MiniAudio(app,prefs)
    var opened by mutableStateOf(prefs.getStringSet("open",emptySet()).orEmpty().mapNotNull {it.toIntOrNull()?.takeIf{n->n in 111..118}}.toSet())
        private set
    private val hosts=mutableMapOf<Int,WeakReference<MiniatureActivity>>()
    private val pending=mutableMapOf<Int,Job>()
    private val live=mutableStateMapOf<Int,Boolean>()
    internal val sessions=mutableMapOf<Int,MiniatureSession>()
    // Opening several models at once can otherwise queue many large
    // texture decodes in the native loader during workspace restoration.
    internal val slots=Semaphore(2)
    val activeCount get()=live.size
    fun active(id:Int)=live[id]==true
    private fun rememberOpen(id:Int,on:Boolean) {
        val next=if(on)opened+id else opened-id
        if(next==opened)return
        opened=next
        prefs.edit().putStringSet("open",next.map{it.toString()}.toSet()).apply()
    }
    fun started(host:MiniatureActivity) {
        val id=host.item
        if(id !in 111..118)return
        pending.remove(id)?.cancel()
        hosts[id]=WeakReference(host)
        live[id]=true
        rememberOpen(id,true)
    }
    fun stopped(host:MiniatureActivity) {
        val id=host.item
        if(hosts[id]?.get()!==host)return
        live.remove(id)
        if(host.isFinishing || host.isDestroyed || host.isChangingConfigurations)hosts.remove(id)
        if(host.isFinishing && !host.isChangingConfigurations)rememberOpen(id,false)
    }
    suspend fun restore(nav:SpatialNavigator) {
        for(id in opened.sorted()) if(id in opened && !active(id)){
            open(nav,id)
            delay(440L)
        }
    }
    fun open(nav:SpatialNavigator,id:Int){
        if(id !in 111..118 || id in pending || active(id))return
        pending[id]=app.scope.launch {
            delay(13000)
            pending.remove(id)
            if(hosts[id]?.get()==null){
                rememberOpen(id,false)
                app.workshop.message=spec(id).title+" 未能摆放，请检查窗口数量"
            }
        }
        rememberOpen(id,true)
        runCatching {
            nav.openWindowContainer(id=MINI,tag=spec(id).tag,bundle=Bundle().apply{putInt("miniature",id)})
        }.onFailure {
            pending.remove(id)?.cancel();rememberOpen(id,false)
            app.workshop.message="摆件未能打开，请重试"
            Log.w("Islets","Volume open $id",it)
        }
    }
    fun toggle(nav:SpatialNavigator,id:Int) {
        if(id !in opened){open(nav,id);return}
        pending.remove(id)?.cancel()
        runCatching {nav.closeWindowContainer(id=MINI,tag=spec(id).tag)}.onSuccess {
            rememberOpen(id,false)
        }.onFailure {
            hosts[id]?.get()?.finish()
            rememberOpen(id,false)
        }
    }
}

class MiniatureActivity:SpatialLaunchActivity() {
    internal var item=0
    private val toys get()=(application as IsletsApp).miniatures
    override fun onStart(){super.onStart();toys.started(this)}
    override fun onStop(){toys.stopped(this);super.onStop()}
    override fun onDestroy(){toys.stopped(this);super.onDestroy()}
}

private fun Entity.transformOf()=checkNotNull(components[TransformComponent::class.java])

internal class ModelRequest(val variant:Int) {
    var disposed=false
}

internal class MiniatureSession(val app:IsletsApp,val id:Int) {
    private var request:ModelRequest?=null
    val d=app.workshop.record(id)
    var foley=MiniFoley(id){app.miniatures.audio.emit(this,it)}
    var status by mutableStateOf("准备中")
    var reload by mutableIntStateOf(0)
    var ready by mutableStateOf(false)
    var playing by mutableStateOf(true)
    var closed=false
    var rig by mutableStateOf<Entity?>(null)
    var frames=0
    var attachment:Entity?=null
    var variantLoaded=-1
    var summary=""
    val variant get()=when(id){
        113->d.n("season").coerceIn(0,3)
        117->d.n("species").coerceIn(0,4)
        else->0
    }
    var eventTime=-60f
    var eventKind=0
    var clock=0f
    var previousTick=0L
    var motion:MiniMotion?=null
    var surfaces:MiniSurfaces?=null
    var effects:MiniEffects?=null
    var touch=MiniTouch(1f)
    var touching by mutableStateOf(false)
    var birdState by mutableIntStateOf(0)
    val flight=if(id==114)AirPost() else null
    var flightStage by mutableIntStateOf(0)
    var distance by mutableIntStateOf(0)
    fun routeMode(){
        flight?.switch()
        draw(clock)
    }
    var harvest:CitrusHarvest?=null
    var yieldCount by mutableIntStateOf(0)
    var picking by mutableStateOf(false)
    var growing by mutableStateOf(false)
    // A three-character action keeps neighbouring buttons still as the
    // basket fills. Also reachable for a seated user outside arm's reach.
    fun pickOne(){
        val crop=harvest?:return
        val map=surfaces?:return
        if(!ready || closed || touch.pressed || crop.returning)return
        if(crop.count==CitrusHarvest.CAPACITY){regrow();return}
        val i=intArrayOf(0,6,19,28,15,18).firstOrNull{crop.occupant(it)==null}?:return
        if(crop.take(i,map.branchPoint(i))){
            crop.drop()
            touching=true
            draw(clock)
        }
    }
    fun regrow(){
        harvest?.restore()
        if(harvest?.running==true)touching=true
        draw(clock)
    }
    var fireToast by mutableStateOf<CampToast?>(null)
    var toastStage by mutableIntStateOf(1)
    fun toggleToast(){
        cancelContact()
        fireToast=if(fireToast==null)CampToast() else null
        draw(clock)
    }
    fun turnToast(){
        val toast=fireToast?:return
        foley.flip()
        if(toast.ready){
            cancelContact()
            fireToast=CampToast()
        }else toast.flip(!playing)
        draw(clock)
    }
    var feedAt:Float?=null
    val sound=if(id==111)Pad(app.workshop,spec(id)) else null
    var compact:Boolean
        get()=d.b("compact")
        set(value){d.set("compact" to value)}
    var speed:Int
        get()=d.n("speed",1).coerceIn(0,2)
        set(value){d.set("speed" to value.coerceIn(0,2))}
    val weather:Int get() {
        val manual=d.n("weather")
        if(manual==5)return 3
        if(manual in 1..4)return manual
        return when(app.daily.weather?.code){
            0,1->1
            in 71..77,85,86->4
            in 51..67,in 80..82,in 95..99->3
            else->2
        }
    }
    val thunder get()=d.n("weather")==5 || d.n("weather")==0 && (app.daily.weather?.code?:0)>=95
    val bottleWind get()=if(d.n("weather")==0)app.daily.weather?.wind else null
    val weatherNight get()=if(d.n("weather")==0)app.daily.weather?.day==false else d.b("night")
    fun nextVariant(){
        eventTime=-60f
        when(id){
            // Preserve the variant numbers already used by saved spring and autumn trees.
            113->d.set("season" to intArrayOf(1,3,0,2)[variant])
            117->d.set("species" to ((variant+1)%5),"asleep" to false)
        }
    }
    fun mainAction(kind:Int=0,fromHand:Boolean=false) {
        if(!ready)return
        if(id in 111..113 || id==117)playing=true
        if(id==112)feedAt=if(kind==2)touch.point.x.coerceIn(-4.03f,4.03f) else null
        eventKind=kind
        eventTime=clock
        when(id) {
            111->{d.set("heat" to ((d.n("heat",1)+1)%3));sound?.soundChanged()}
            114->d.set("angle" to (d.n("angle")+45)%360)
            115->d.cycle("weather",weatherModes.size)
            116->d.cycle("planet",9)
            117->if(d.b("asleep"))d.set("asleep" to false)
            118->d.toggle("night")
        }
        if(!fromHand)foley.action(if(id==116)d.n("planet") else 0)
        if(!playing)draw(clock)
    }
    fun tick(ms:Long) {
        val seconds=if(previousTick>0L)(ms-previousTick).coerceIn(0,117)*.001f else 0f
        previousTick=ms
        if(touching){
            touch.step(seconds,ms)
            harvest?.step(touch,seconds)
            touching=touch.running || harvest?.running==true
        }
        if(playing)clock+=seconds*(if(speed==2)2.43f else if(speed==0).44f else 1f)
        draw(clock)
        foley.step(touch,seconds,yieldCount,if(fireToast==null)0 else toastStage,birdState)
    }
    fun draw(t:Float) {
        val driver=motion?:return
        driver.draw(this,t)
        effects?.draw(this)
        frames++
    }
    fun drop(owner:ModelRequest?=null){
        if(owner!=null){
            owner.disposed=true
            if(request!==owner)return
        }
        request=null
        val outgoing=rig
        cancelContact()
        surfaces=null;effects=null;harvest=null;yieldCount=0;picking=false;growing=false
        ready=false;rig=null;motion=null;attachment=null;previousTick=0;variantLoaded=-1
        // SpatialView detaches children on disposal but only weakly
        // tracks them afterwards. These GLBs are never reused by another
        // view. Retire the whole hierarchy on the main thread immediately.
        if(outgoing?.valid==true)outgoing.destroy()
    }

    suspend fun load(content:SpatialViewContent,panel:Entity?,density:Float,owner:ModelRequest){
        if(owner.disposed || closed || owner.variant!=variant)return
        request=owner
        val variant=owner.variant
        fun current()=!closed && !owner.disposed && owner===request && variant==this.variant
        var detached:Entity?=null
        ready=false
        status="准备中"
        summary=""
        try {
            val local=content.localSpatialCoordinateSpace
            val size=content.convertSize(Vector3(620f*density,584f*density,550f*density),ViewCoordinateSpace.Local,local)
            val span=min(abs(size.x),min(abs(size.y),abs(size.z)))
            Log.i("Islets","Volume $id local size $size density $density panel ${panel!=null}")
            attachment=panel
            panel?.transformOf()?.setPosition(Vector3(0f,-.419f*span,.302f*span))
            if(panel!=null)content.addEntity(panel)
            val name="models/${id}_$variant.glb"
            val next=app.miniatures.slots.withPermit {
                if(!current())return
                Entity.loadSuspend("asset://$name")
            }
            detached=next
            if(!current() || !currentCoroutineContext().isActive)return
            val bounds=next.getVisualBounds(next,true,false)
            // Account for motion beyond the loaded pose. Fire needs room
            // above the bowl when a tap feeds an already strong updraft.
            val spanLocal=when(id){
                111->Vector3(3.35f,3.5f,3.35f)
                // Use one origin for the tray even when seasonal bounds differ.
                113->Vector3(4.52f,3.61f,4.52f)
                114->Vector3(3.93f,3.05f,3.93f)
                116->Vector3(11.72f,8.64f,11.72f)
                // Ears and the waving tail clear the window during a full hop.
                117->Vector3(3.22f,2.8f,3.16f)
                // Swept footprint of the gulls, rotating clouds and waterfall.
                118->Vector3(4.32f,4.04f,4.32f)
                else->bounds.size
            }
            val center=when(id){
                111->Vector3(0f,1.48f,0f)
                113->Vector3(0f,1.731f,0f)
                114->Vector3(0f,-.121f,0f)
                116->Vector3(0f,0f,0f)
                117->Vector3(0f,1.32f,0f)
                118->Vector3(0f,.48f,0f)
                else->bounds.center
            }
            val height=max(spanLocal.y,.05f)
            val factor=min(.88f*span/max(spanLocal.x,spanLocal.z).coerceAtLeast(.05f),.727f*span/height)
            next.transformOf().apply {
                setScaleVector(Vector3(factor,factor,factor))
                setPosition(Vector3(-factor*center.x,.046f*span-factor*center.y,-factor*center.z))
            }
            // Measure the primary GLB before attaching the dormant contact
            // layer. A ring or a heart must never resize the actual toy.
            val accentName="touch/${id}_${if(id==113)variant else 0}.glb"
            val accents=try{
                val add=app.miniatures.slots.withPermit {
                    if(!current())return
                    Entity.loadSuspend("asset://$accentName")
                }
                try {
                    val fx=MiniEffects(next,add,id)
                    check(next.addChild(add))
                    fx
                }finally{
                    if(add.valid && !add.hasParent())add.destroy()
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
                Log.w("Islets","Optional touch effects $id",e)
                null
            }
            if(!current() || !currentCoroutineContext().isActive)return
            val contacts=MiniSurfaces(content,next,id,variant)
            effects=accents
            touch=MiniTouch(factor)
            harvest=if(id==113 && variant==0)CitrusHarvest() else null
            surfaces=contacts
            content.addEntity(next)
            detached=null // Release attached models in drop(), including on variant changes.
            rig=next
            motion=MiniMotion(next)
            draw(clock)
            variantLoaded=variant
            summary="size=$size mesh=$spanLocal center=$center scale=$factor joints=${next.getChildrenCount()} surfaces=${contacts.count} panel=${panel!=null}"
            Log.i("Islets","Volume ready $id $summary")
            status="";ready=true
        }catch(e:CancellationException){throw e}
        catch(e:Exception){
            if(!current())return
            status="加载失败"
            summary=e.toString().take(311)
            Log.e("Islets","Volume $id load",e)
        }finally{
            detached?.let { if(it.valid)it.destroy() }
        }
    }
}

@Composable
internal fun MiniatureWindow(app:IsletsApp,id:Int,modifier:Modifier){
    val toys=app.miniatures
    val ctx=LocalContext.current
    val nav=LocalSpatialNavigator.current
    val density=LocalDensity.current.density
    val host=ctx.findHost<MiniatureActivity>()
    val session=remember(ctx,id){MiniatureSession(app,id)}
    DisposableEffect(session,host){
        toys.sessions[id]=session
        if(host!=null){
            host.item=id
            if(host.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))toys.started(host)
        }
        onDispose {
            if(toys.sessions[id]===session)toys.sessions.remove(id)
            toys.audio.participate(session,false,false)
            session.closed=true
            if(session.sound?.v?.b("playing")==true)session.sound.sound(false)
            session.sound?.close()
            session.drop()
        }
    }
    val variant=session.variant
    key(variant,session.reload) {
        val request=remember(session){ModelRequest(variant)}
        DisposableEffect(request){onDispose{session.drop(request)}}
        val model=session.rig
        SpatialView(
            modifier=modifier.miniGestures(ctx,session,model),
            initial={content,attachments->
                session.load(content,attachments.entity(id=BAR_3D),density,request)
            },
            attachments={
                AttachmentPanel(id=BAR_3D){
                    ToyControls(session){toys.toggle(nav,id)}
                }
            }
        )
    }
    val visible=toys.active(id)
    val ticking=session.playing || session.touching
    val audible=visible && session.ready && !session.closed
    val advancing=session.playing
    SideEffect{toys.audio.participate(session,audible,advancing)}
    LaunchedEffect(session,visible,session.ready,ticking,variant){
        if(!visible)session.cancelContact()
        if(!visible && session.sound?.v?.b("playing")==true)session.sound.sound(false)
        session.previousTick=0
        if(session.ready && visible && ticking && variant==session.variantLoaded){
            while(isActive && !session.closed && session.ready && (session.playing || session.touching) && session.variantLoaded==session.variant){
                session.tick(android.os.SystemClock.uptimeMillis())
                delay(when { session.touch.pressed->20L;session.touching->32L;toys.activeCount>4->74L;toys.activeCount>2->56L;else->42L })
            }
        }
    }
    if(id==115 && !session.playing)LaunchedEffect(session.ready,visible,session.weather,session.weatherNight,session.thunder,session.bottleWind){
        if(visible && session.ready)session.draw(session.clock)
    }
    if(id==115)LaunchedEffect(visible,app.daily.city.id,session.d.n("weather")){
        if(visible && session.d.n("weather")==0)while(isActive){
            app.daily.refresh()
            delay(15*60*1000L)
        }
    }
}

private val worlds=listOf("太阳系","水星","金星","地球","火星","木星","土星","天王星","海王星")
private val weatherModes=listOf("自动","晴天","多云","下雨","下雪","雷雨")
private fun MiniatureSession.title():String=when(id){
    111->if(fireToast==null)spec(id).title else when(toastStage){
        0->"移到火上"
        1->"烘烤中"
        2->"逐渐上色"
        3->"该翻面啦"
        else->"两面烤好了"
    }
    113->if(variant==0)"夏绿 · 金桔 $yieldCount/6" else listOf("夏绿","秋枫","春樱","冬梅")[variant]
    114->when(flightStage){
        1->"选择起点"
        2->"选择终点"
        3,4->"约 $distance 公里"
        else->spec(id).title
    }
    115->{
        val day=app.daily
        val w=day.weather
        val mode=d.n("weather").coerceIn(weatherModes.indices)
        if(mode!=0) "天气预览"
        else if(w==null)"等待天气"
        else day.city.name.take(6)+" · "+w.temp+"°"+when{
            w.stale(System.currentTimeMillis()/1000L)->" 缓存"
            w.wind!=null->" "+w.wind.label
            else->""
        }
    }
    116->if(d.b("focus") && d.n("planet")==0)"太阳" else worlds[d.n("planet").coerceIn(0,8)]
    117->pets[variant]
    118->when(birdState){
        1->"海鹦起跳"
        2->"海鹦停在指尖"
        3->"飞回码头"
        4->"海鹦打招呼"
        else->spec(id).title
    }
    else->spec(id).title
}

@Composable
private fun ToyControls(toy:MiniatureSession,close:()->Unit){
    val d=toy.d
    val dark=toy.app.colors.dark
    val panel=if(dark)Color(0xed222528) else Color(0xedf4f5f7)
    val ink=if(dark)Color.White else Color(0xff26282b)
    var editingSound by remember { mutableStateOf(false) }
    val bus=toy.app.miniatures.audio
    Row(Modifier.clip(RoundedCornerShape(36.dp)).background(panel).padding(6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)){
        if(editingSound && toy.ready){
            Control("返回"){editingSound=false}
            Column(Modifier.padding(horizontal=5.dp)){
                BasicText("摆件声音",style=TextStyle(color=ink,fontSize=16.sp,fontWeight=FontWeight.SemiBold))
                BasicText("所有摆件共用",style=TextStyle(color=ink.copy(alpha=.72f),fontSize=12.sp))
            }
            SoundAdjust(bus,toy,true,ink)
            SoundAdjust(bus,toy,false,ink)
            return@Row
        }
        if(!toy.compact || !toy.ready){
            Column(Modifier.widthIn(max=132.dp).padding(horizontal=8.dp)){
                BasicText(toy.status.ifEmpty{toy.title()},
                    style=TextStyle(color=ink,fontSize=16.sp,fontWeight=FontWeight.SemiBold),maxLines=1)
                if(toy.ready)BasicText(toy.handHint(),style=TextStyle(
                    color=if(toy.touching)if(dark)Color(0xff83f2ce) else Color(0xff056855)
                        else ink.copy(alpha=.72f),fontSize=12.sp),maxLines=1)
            }
            if(toy.status=="加载失败")Control("重试"){toy.reload++}
            if(toy.ready) {
                when(toy.id) {
                    111->{
                        Control("火势 "+listOf("微","中","旺")[d.n("heat",1)]){toy.mainAction()}
                        Control(if(toy.fireToast==null)"烤棉花糖" else "收串"){toy.toggleToast()}
                        if(toy.fireToast!=null)Control(if(toy.toastStage==4)"新一串" else "翻面"){toy.turnToast()}
                        val pad=checkNotNull(toy.sound)
                        Control(if(pad.v.b("playing"))"停柴火声" else "柴火声"){pad.sound(!pad.v.b("playing"))}
                    }
                    112->Control("投喂"){toy.mainAction()}
                    113->{
                        Control("换季"){toy.nextVariant()}
                        Control("洒水"){toy.mainAction()}
                        if(toy.variant==0)Control(if(toy.yieldCount==6)"再一篮" else "摘一颗"){toy.pickOne()}
                    }
                    114->{
                        Control("转动"){toy.mainAction()}
                        Control(if(toy.flightStage==0)"航线" else "清除"){toy.routeMode()}
                        Control(listOf("晨昏","白昼","夜景")[d.n("light").coerceIn(0,2)]+" ›"){
                            d.cycle("light",3)
                            toy.draw(toy.clock)
                        }
                        Control(if(d.b("clouds",true))"去云" else "云层"){d.set("clouds" to !d.b("clouds",true));toy.draw(toy.clock)}
                        Control(if(d.b("moon",true))"隐月" else "月球"){d.set("moon" to !d.b("moon",true));toy.draw(toy.clock)}
                    }
                    115->{
                        Control(weatherModes[d.n("weather").coerceIn(weatherModes.indices)]+" ›"){toy.mainAction()}
                        if(d.n("weather")!=0){
                            Control(if(toy.weatherNight)"白天" else "夜晚"){d.toggle("night");toy.draw(toy.clock)}
                            Control("跟随"){d.set("weather" to 0);toy.draw(toy.clock)}
                        }else Control("刷新"){toy.app.daily.refresh(force=true)}
                    }
                    116->{
                        Control("下一颗"){toy.mainAction()}
                        Control(if(d.b("focus"))"全景" else "特写"){d.toggle("focus");toy.draw(toy.clock)}
                        val inclined=d.b("tilt",true)
                        Control(if(inclined)"平放" else "倾斜"){d.set("tilt" to !inclined);toy.draw(toy.clock)}
                    }
                    117->{
                        Control("换伙伴"){toy.nextVariant()}
                        Control("喂食"){toy.mainAction(1)}
                        Control(if(d.b("asleep"))"唤醒" else "哄睡"){d.toggle("asleep");toy.playing=true}
                    }
                    118->Control(if(d.b("night"))"白天" else "夜晚"){toy.mainAction()}
                }
                if(toy.id in listOf(112,116,118))Control(listOf("慢速","常速","快速")[toy.speed]){
                    toy.speed=(toy.speed+1)%3
                }
                Control(if(!bus.music && !bus.effects)"已静音" else "声音"){editingSound=true}
                Control(if(toy.playing)"暂停" else "继续"){toy.playing=!toy.playing}
            }
            Control("收起",close)
        }
        if(toy.ready)Control(if(toy.compact)"•••" else "−"){toy.compact=!toy.compact}
    }
}

@Composable
private fun Control(label:String,onClick:()->Unit){
    Box(Modifier.clip(RoundedCornerShape(24.dp)).background(Color(0xff49505a))
        .clickable(onClick=onClick).height(46.dp).padding(horizontal=13.dp),contentAlignment=Alignment.Center) {
        BasicText(label,style=TextStyle(color=Color.White,fontSize=16.sp,fontWeight=FontWeight.Medium),maxLines=1)
    }
}

@Composable
private fun SoundAdjust(bus:MiniAudio,toy:MiniatureSession,bed:Boolean,ink:Color){
    val n=if(bed)bus.level else bus.fxLevel
    val on=if(bed)bus.music else bus.effects
    val state=when{
        !on->"关"
        bed && bus.status.isNotEmpty()->bus.status
        else->"开"
    }
    val label=if(bed)"音乐" else "音效"
    val active=if(toy.app.colors.dark)Color(0xff8fe5d1) else Color(0xff06605c)
    Control("$label · $state"){
        if(bed){
            bus.switchMusic()
        }else{
            bus.switchEffects()
            if(bus.effects)toy.foley.action()
        }
    }
    Control("−"){bus.gain(-1,bed);if(!bed)toy.foley.action()}
    BasicText("$n/7",style=TextStyle(fontSize=14.sp,fontWeight=FontWeight.Medium,
        color=if(on)active else ink.copy(alpha=.52f)),maxLines=1)
    Control("+"){bus.gain(1,bed);if(!bed)toy.foley.action()}
}
