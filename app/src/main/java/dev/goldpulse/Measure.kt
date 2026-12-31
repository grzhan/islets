package dev.goldpulse

import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.tracking.hand.HandJoint
import com.pico.spatial.tracking.hand.HandTrackingProvider
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.platform.containers.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.conflate
import kotlin.math.*

private const val HAND="com.picovr.permission.HAND_TRACKING"
private fun lengthText(m:Float,inch:Boolean=false)=if(inch)fmt(m*39.37008,1)+" in" else fmt(m*100.0,1)+" cm"

internal fun Face.measureCard(){
    val recent=d.rows()
    val inch=d.b("inch")
    box(20,66,440,116,fade(accent,22))
    middle(if(recent.isEmpty())"用食指标记两端" else "最近测量 · 估算",94,16,accent)
    middle(recent.firstOrNull()?.let {lengthText(it.optDouble("m").toFloat(),inch)}?:"起点  →  终点",137,31,ink)
    repeat(41){i->
        val x=40f+i*10f
        line(x,177f,x,if(i%5==0)153f else 165f,accent,if(i%5==0)2f else 1f)
    }
    middle("进入透视全空间，其他应用会暂时隐藏",211,16,muted)
    middle("将食指尖放在两端各停稳 1.2 秒，间距至少 3 厘米",237,16,muted)
    middle(if(recent.isEmpty())"仅作估算 · 保存最近三次长度" else recent.joinToString("    "){lengthText(it.optDouble("m").toFloat(),inch)},270,17,accent)
    btn("开始测量",20,292,215,48,1){
        val nav=pad.navigator?:return@btn
        if(!pad.store.sandbox)pad.app.scope.launch {
            try{
                if(nav.openStage(id="Measure",style=StageStyle.Mixed) !is OpenStageResult.Allowed)
                    pad.toast("未进入全空间，请重试")
            }catch(e:CancellationException){throw e}
            catch(e:Exception){pad.toast("无法进入测量空间")}
        }
    }
    btn(if(inch)"英寸" else "厘米",244,292,100,48){d.toggle("inch")}
    btn("清空",353,292,107,48){pad.ask("清空测量记录？"){d.save(emptyList())}}
}

private fun Entity.transform()=checkNotNull(components[TransformComponent::class.java])
private fun Tip.vector()=Vector3(x,y,z)

// The rod is modelled along +Y. Its transform always uses stage metres, never panel pixels.
private class Guide(val root:Entity){
    val pin=checkNotNull(root.findEntity("Fixed"))
    val tip=checkNotNull(root.findEntity("Probe"))
    val rod=checkNotNull(root.findEntity("Length"))
    @Suppress("DEPRECATION")
    fun move(a:Tip?,b:Tip?){
        pin.enabled=a!=null
        tip.enabled=b!=null
        if(a!=null)pin.transform().setPosition(a.vector())
        if(b!=null)tip.transform().setPosition(b.vector())
        rod.enabled=a!=null && b!=null && a.distance(b)>.002f
        if(a==null || b==null)return
        val m=a.distance(b)
        if(m<.002f)return
        val x=(b.x-a.x)/m;val y=(b.y-a.y)/m;val z=(b.z-a.z)/m
        val len=hypot(x,z)
        val axis=if(len>.00001f)Vector3(z/len,0f,-x/len) else Vector3(1f,0f,0f)
        rod.transform().apply {
            setPosition(a.vector())
            setScaleVector(Vector3(1f,m,1f))
            setQuaternion(Quat(axis,acos(y.coerceIn(-1f,1f))))
        }
    }
}

@Composable
internal fun MeasureStage(app:IsletsApp){
    val host=LocalContext.current.findHost<ComponentActivity>()?:return
    val nav=LocalSpatialNavigator.current
    val scope=rememberCoroutineScope()
    val d=app.workshop.record(122)
    var authorized by remember { mutableStateOf(host.checkSelfPermission(HAND)==PackageManager.PERMISSION_GRANTED) }
    var request by remember { mutableStateOf<androidx.activity.result.ActivityResultLauncher<String>?>(null) }
    DisposableEffect(host){
        val launcher=host.activityResultRegistry.register("islets.hand",ActivityResultContracts.RequestPermission()){authorized=it}
        request=launcher
        onDispose {launcher.unregister()}
    }
    var left by remember {mutableStateOf(false)}
    var cycle by remember {mutableIntStateOf(0)}
    var caption by remember {mutableStateOf("请授权手部追踪")}
    var progress by remember {mutableFloatStateOf(0f)}
    var guide by remember {mutableStateOf<Guide?>(null)}
    var modelFailed by remember { mutableStateOf(false) }
    var live by remember {mutableStateOf("随手卷尺")}
    var armed by remember {mutableStateOf(false)}
    SpatialView(modifier=Modifier.fillMaxSize(),initial={content,attachments->
        attachments.entity(id="measure-controls")?.let {
            it.transform().setPosition(Vector3(0f,1.37f,-1.22f))
            content.addEntity(it)
        }
        try {
            val model=Entity.loadSuspend("asset://desk/ruler.glb")
            val ready=Guide(model).also {it.move(null,null)}
            content.addEntity(model)
            guide=ready
        }catch(e:CancellationException){throw e}
        catch(e:Exception){modelFailed=true}
    },attachments={
        AttachmentPanel(id="measure-controls"){
            Column(Modifier.width(510.dp).background(Color(0xee102b35),RoundedCornerShape(28.dp)).padding(18.dp),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)){
                BasicText(live,style=TextStyle(color=Color.White,fontSize=30.sp))
                BasicText(if(modelFailed)"标尺加载失败，请退出后重试" else if(!authorized)"测量期间使用手部追踪，仅保存长度" else caption,
                    style=TextStyle(color=Color(0xffaff3de),fontSize=17.sp))
                Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xff365260))){
                    Box(Modifier.fillMaxWidth(progress).height(5.dp).background(Color(0xff70edd3)))
                }
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)){
                    @Composable fun key(label:String,click:()->Unit){
                        BasicText(label,Modifier.background(Color(0xff27665f),RoundedCornerShape(26.dp))
                            .clickable(onClick=click).padding(18.dp,12.dp),style=TextStyle(color=Color.White,fontSize=17.sp))
                    }
                    if(!modelFailed && !authorized)key("授权手势"){request?.launch(HAND)}
                    else if(guide!=null){
                        key(if(left)"左手" else "右手"){left=!left;armed=false;cycle=0;progress=0f;guide?.move(null,null)}
                        key(if(armed)"重新开始" else "标记两端"){cycle++;armed=true}
                    }
                    key("退出测量"){scope.launch {nav.closeStage()}}
                }
            }
        }
    })
    DisposableEffect(guide){
        val model=guide?.root
        onDispose { if(model?.valid==true)model.destroy() }
    }
    LaunchedEffect(left,authorized,cycle,guide,armed){
        val display=guide?:return@LaunchedEffect
        if(!authorized)return@LaunchedEffect
        if(!armed){
            if(cycle==0){caption="选择惯用手，点「标记两端」";live="随手卷尺"}
            return@LaunchedEffect
        }
        host.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED){
            val tape=TipMeasure()
            display.move(null,null)
            live="寻找起点";progress=0f;caption="请伸出"+(if(left)"左" else "右")+"手食指"
            delay(950)
            try {
                val tracker=HandTrackingProvider()
                try{
                    tracker.start()
                    coroutineScope {
                        var last=SystemClock.uptimeMillis()
                        launch {
                            while(isActive){
                                delay(300)
                                if(SystemClock.uptimeMillis()-last>500 && tape.result==null){
                                    tape.lost();display.move(tape.start,null);progress=0f
                                    caption="未跟踪到手指，请检查手势设置或重新开始"
                                }
                            }
                        }
                        tracker.dataFlow.conflate().collect { frame->
                            if(tape.result!=null)return@collect
                            val hand=if(left)frame.left else frame.right
                            val point=hand?.joint(HandJoint.Index.INDEX_TIP)?.position
                            val p=point?.let {Tip(it.x,it.y,it.z)}?.takeIf {it.finite && it!=Tip(0f,0f,0f)}
                            val t=SystemClock.uptimeMillis()
                            if(p!=null)last=t
                            tape.sample(p,t)
                            display.move(tape.start,p)
                            progress=tape.progress
                            val distance=if(p!=null)tape.start?.distance(p) else null
                            live=distance?.let { "约 "+lengthText(it,d.b("inch")) }?:"随手卷尺"
                            caption=when{
                                p==null->"请将食指移入视野"
                                tape.start==null->"起点 · 指尖停稳 1.2 秒"
                                distance!=null && distance<.03f->"起点已定 · 移向终点，至少相隔 3 厘米"
                                else->"终点 · 指尖停稳 1.2 秒"
                            }
                            tape.result?.let { m->
                                d.save((listOf(obj("m" to m))+d.rows()).take(3))
                                live="约 "+lengthText(m,d.b("inch"))
                                caption="已保存 · 仅用于估算";progress=1f;armed=false
                            }
                        }
                    }
                }finally{tracker.stop()}
            }catch(e:CancellationException){throw e}
            catch(e:Exception){caption="手部追踪不可用，请检查授权";armed=false}
        }
    }
}
