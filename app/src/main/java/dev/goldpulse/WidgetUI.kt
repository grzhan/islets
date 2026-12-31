package dev.goldpulse

import android.content.Context
import android.graphics.*
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color as Ink
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import java.time.*
import java.util.Locale
import kotlin.math.*

internal val accentPairs=listOf(
    "AC411E" to "FFAC81","166F70" to "77DFDB","175CA7" to "8CC9FF",
    "5A4EA5" to "C5B5FF","27704A" to "8BDBAD","8A5B0B" to "FFD27E",
    "1E5FA0" to "8EC5FF","89478E" to "EDA8F2","A63B58" to "FFABC1",
    "38647B" to "96D7F8","44559F" to "BCC9FF",
    "286951" to "8BE0CA")
internal fun Palette.accent(category:Int):Int {
    val (day,night)=accentPairs[category]
    return tone(day,night)
}
internal fun fade(c:Int,a:Int)=c and 0xffffff or (a.coerceIn(0,255) shl 24)
internal fun fmt(v:Double,digits:Int=2)=when {
    !v.isFinite()->"—"
    abs(v)>=1e12 || (abs(v)>0 && abs(v)<1e-6)->String.format(Locale.US,"%.4g",v)
    digits==0->String.format(Locale.US,"%.0f",v)
    else->String.format(Locale.US,"%.${digits}f",v).trimEnd('0').trimEnd('.').let { if(it=="-0")"0" else it }
}
internal fun duration(ms:Long):String {
    val s=ms.coerceAtLeast(0)/1000
    val hours=s/3600
    return (if(hours>0)"${hours}:" else "")+two((s/60%60).toInt())+":"+two((s%60).toInt())
}
internal fun local(ms:Long)=Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
internal fun localDate(ms:Long)=local(ms).toLocalDate()
internal fun hhmm(ms:Long)=local(ms).let {two(it.hour)+":"+two(it.minute)}
internal fun Art.fitText(str:String,x:Float,y:Float,width:Float,size:Float,c:Int=colors.primaryText,
                         weight:Int=560,align:Paint.Align=Paint.Align.LEFT,minimum:Float=size*.8f) {
    if(width<=0f)return
    val face=Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface=Typeface.create(Typeface.SANS_SERIF,weight,false)
        textSize=size
    }
    val s=str.replace('\n',' ').replace('\r',' ')
    val n=face.measureText(s)
    val actual=if(n>width)max(minimum,size*width/n) else size
    face.textSize=actual
    val label=if(face.measureText(s)>width) {
        val count=face.breakText(s,true,(width-face.measureText("…")).coerceAtLeast(0f),null)
        s.take(count).trimEnd(' ')+ "…"
    } else s
    text(label,x,y,actual,c,weight,align)
}
internal fun wrapLines(s:String,width:Int,size:Int):List<String> {
    val p=Paint().apply { textSize=size.toFloat();typeface=Typeface.create(Typeface.SANS_SERIF,550,false) }
    return buildList {
        for(line in s.split('\n')) {
            if(line.isEmpty())add("")
            var start=0
            while(start<line.length) {
                val end=(start+p.breakText(line,start,line.length,true,width.toFloat(),null).coerceAtLeast(1)).coerceAtMost(line.length)
                add(line.substring(start,end));start=end
            }
        }
    }
}

internal data class Draft(val title:String,val initial:String="",val limit:Int=100,
                          val multiline:Boolean=false,val hint:String="点击输入",
                          val save:(String)->String?)
internal data class Question(val title:String,val body:String,val yes:String,val confirm:()->Unit)
internal data class Pick(val title:String,val options:List<String>,val select:(Int)->Unit)
internal class Pad(val store:Workshop,val item:WidgetSpec,val context:Context=store.app) {
    val app get()=store.app
    val id get()=item.id
    var navigator:com.pico.spatial.ui.platform.containers.SpatialNavigator?=null
    val d=store.record(id)
    val v=Record()
    val wake=kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    val scope=CoroutineScope(Dispatchers.Main.immediate+SupervisorJob())
    var edit by mutableStateOf<Draft?>(null)
    var question by mutableStateOf<Question?>(null)
    var pick by mutableStateOf<Pick?>(null)
    var cityPicker by mutableStateOf(false)
    var pickPage by mutableIntStateOf(0)
    var notice by mutableStateOf("")
    var hatch by mutableStateOf<PetHatch?>(null)
    val synth by lazy { SynthPlayer(this) }
    val music by lazy { StreamPlayer(this) }
    val deck by lazy { PlayerDesk(this) }
    val news by lazy { NewsDesk(this) }
    var sequenceJob:Job?=null
    var imageJob:Job?=null
    var netJob:Job?=null
    var resource by mutableStateOf<Any?>(null)
    var photo by mutableStateOf<Bitmap?>(null)
    var release:(()->Unit)?=null
    var pause:(()->Unit)?=null
    // Transient drawing and line layout caches belong to one window.
    val pen by lazy { Sketch() }
    val script by lazy { ScriptLayout() }
    private var messageJob:Job?=null
    fun toast(s:String) {
        notice=s
        messageJob?.cancel()
        if(!store.sandbox)messageJob=scope.launch { delay(2600);notice="" }
    }
    fun choose(title:String,items:List<String>,action:(Int)->Unit) {
        if(items.isEmpty()){toast("暂无可选内容");return}
        pickPage=0;pick=Pick(title,items,action)
    }
    fun ask(title:String,body:String="",yes:String="确认",action:()->Unit) {
        question=Question(title,body,yes,action)
    }
    fun input(title:String,start:String="",limit:Int=100,multi:Boolean=false,hint:String="点击输入",save:(String)->Unit) {
        edit=Draft(title,start,limit,multi,hint) { if(it.isBlank())"内容不能为空" else {save(it.trim());null} }
    }
    fun number(title:String,start:String="",min:Double=0.0,max:Double=1e9,whole:Boolean=false,save:(Double)->Unit) {
        edit=Draft(title,start,20,hint=if(whole)"请输入整数" else "请输入数字") {
            val n=it.trim().toDoubleOrNull()
            when {
                n==null || !n.isFinite() || (whole && n!=floor(n))->if(whole)"请输入整数" else "请输入有效数字"
                n !in min..max->"范围为 ${fmt(min,5)} 到 ${fmt(max,5)}"
                else->{save(n);null}
            }
        }
    }
    fun beep() {
        if(store.sandbox)return
        val tone=runCatching { ToneGenerator(AudioManager.STREAM_MUSIC,38) }.getOrNull()?:return
        scope.launch {try {tone.startTone(ToneGenerator.TONE_PROP_ACK,220);delay(250)} finally {tone.release()}}
    }
    fun close() {scope.cancel();runCatching {release?.invoke()};release=null;pause=null;photo=null}
}

@Composable
internal fun InputBox(draft:Draft,c:Palette,done:()->Unit) {
    key(draft) {
        var text by remember {mutableStateOf(draft.initial)}
        var warning by remember {mutableStateOf("")}
        val requester=remember {FocusRequester()}
        val keyboard=LocalSoftwareKeyboardController.current
        fun submit() {
            val error=if(text.length>draft.limit)"内容过长" else draft.save(text)
            if(error==null){keyboard?.hide();done()} else warning=error
        }
        val panel=remember(draft,c,warning,text.length) {
            Art(460,326,c,true).apply {
                panelSurface()
                fitText(draft.title,23f,42f,322f,21f,c.primaryText,670)
                text("${text.length}/${draft.limit}",435f,42f,14f,c.secondaryText,490,right)
                rect(20f,60f,420f,148f,19f,c.buttonFill)
                fitText(warning.ifEmpty {if(draft.multiline)"可换行，完成后点保存" else "输入完成后点保存"},24f,236f,410f,16f,
                    if(warning.isEmpty())c.secondaryText else c.alertInk)
                rect(20f,256f,151f,50f,25f,c.buttonFill)
                text("取消",95f,287f,18f,c.primaryText,620,center)
                rect(182f,256f,258f,50f,25f,c.selectedFill)
                text("保存",311f,287f,18f,c.onAccent,620,center)
                hit("cancel","取消",20,254,151,54);hit("save","保存",182,254,258,54)
                frame();picture!!.endRecording()
            }
        }
        Box(Modifier.fillMaxSize().background(Ink(0x77000000),RoundedCornerShape(30.dp)).clickable { },contentAlignment=Alignment.Center) {
            Box(Modifier.size(460.dp,326.dp)) {
                CanvasPanel(panel,Modifier,"编辑内容") { if(it=="save")submit() else {keyboard?.hide();done()} }
                BasicTextField(value=text,onValueChange={ if(it.length<=draft.limit || it.length<text.length){text=it;warning=""}else warning="最多 ${draft.limit} 个字符" },
                    modifier=Modifier.offset(35.dp,76.dp).size(390.dp,118.dp).focusRequester(requester),
                    textStyle=TextStyle(fontSize=21.sp,lineHeight=28.sp,color=Ink(c.primaryText)),
                    cursorBrush=SolidColor(Ink(c.actionInk)),singleLine=!draft.multiline,
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Text,imeAction=if(draft.multiline)ImeAction.Default else ImeAction.Done),
                    keyboardActions=KeyboardActions(onDone={submit()}), decorationBox={ inner->
                        Box { if(text.isEmpty()) androidx.compose.foundation.text.BasicText(draft.hint,style=TextStyle(color=Ink(c.quietText),fontSize=19.sp));inner() }
                    })
                LaunchedEffect(draft){delay(160);runCatching {requester.requestFocus();keyboard?.show()}}
            }
        }
    }
}
