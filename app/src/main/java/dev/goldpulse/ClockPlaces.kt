package dev.goldpulse

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import java.time.*
import kotlin.math.abs

internal data class TimePlace(val label:String,val zone:ZoneId,val city:City?=null,val legacy:Int?=null)
internal fun clockDefaults(d:Daily):List<TimePlace> {
    val original=zones.mapIndexed{i,z->TimePlace(z.first,if(i==0)ZoneId.systemDefault() else z.second,legacy=i)}
    val recent=listOfNotNull(d.clockPlace)+d.saved
    return (original+recent.map{TimePlace(it.name,it.zone,it)}).distinctBy{it.label to it.zone}
}

internal fun Art.clockPlaces(d:Daily,places:List<TimePlace>,ms:Long,page:Int,more:Boolean,
                             typed:Boolean,loading:Boolean=false,failed:Boolean=false) {
    val ink=colors.primaryText;val accent=colors.actionInk
    panelSurface()
    rect(16f,14f,293f,47f,23.5f,colors.buttonFill)
    dot(36f,36f,7f,colors.secondaryText,2f);line(41f,41f,47f,47f,colors.secondaryText,2f)
    if(typed) {
        dot(286f,37f,11f,colors.quietText)
        line(282f,33f,290f,41f,colors.paper,2f);line(282f,41f,290f,33f,colors.paper,2f)
        hit("clear","清除搜索",264,12,45,52)
    }else fitText("搜索城市、拼音或英文",57f,43f,223f,16.5f,colors.quietText,490)
    text("完成",353f,44f,18f,accent,640,center)
    hit("done","返回表盘",316,10,75,55)
    for((i,slot) in places.withIndex()){
        val x=16+i%2*187;val y=73+i/2*68
        val on=d.clockLabel==slot.label && d.clockZone==slot.zone
        val t=Instant.ofEpochMilli(ms).atZone(slot.zone)
        rect(x.toFloat(),y.toFloat(),180f,62f,16f,if(on)fade(accent,28) else colors.buttonFill)
        if(on)rect(x+1f,y+1f,178f,60f,15f,accent,1.55f)
        fitText(slot.label,x+12f,y+27f,95f,17.5f,if(on)accent else ink,630)
        text(two(t.hour)+":"+two(t.minute),x+168f,y+27f,17.5f,accent,630,right)
        val offset="UTC"+t.offset.id.replace("Z","+00:00")
        val description=slot.city?.detail?:when(slot.legacy){0->"系统时区";else->offset}
        fitText(description,x+12f,y+48f,157f,13.8f,colors.secondaryText,520)
        hit("location/$i",slot.label+" "+offset,x,y,180,62)
    }
    if(places.isEmpty()) {
        val label=when {failed->"暂时无法读取地点";loading->"正在查找";else->"未找到匹配的城市"}
        text(label,200f,191f,21f,ink,625,center)
        if(!loading)text("试试其他地名或英文拼写",200f,228f,16f,colors.secondaryText,510,center)
    }
    fitText(if(typed)"本机城市库  ·  GeoNames" else "常用时区与天气收藏",21f,375f,204f,14.5f,colors.secondaryText,510)
    if(page>0 || more){
        for(dir in listOf(-1,1)){
            val x=if(dir<0)255 else 357
            val enabled=if(dir<0)page>0 else more
            dot(x.toFloat(),369f,20f,colors.buttonFill)
            arrow(x.toFloat(),369f,dir,if(enabled)accent else colors.quietText)
            if(enabled)hit(if(dir<0)"prev" else "next",if(dir<0)"上一页" else "下一页",x-24,345,48,48)
        }
        text("${page+1}",306f,375f,17f,ink,600,center)
    }
    frame()
}

@Composable
internal fun ClockPlaceChooser(d:Daily,p:Palette,modifier:Modifier,now:Long,done:()->Unit) {
    val keyboard=LocalSoftwareKeyboardController.current
    val focus=LocalFocusManager.current
    fun blur(){keyboard?.hide();focus.clearFocus()}
    var input by remember{mutableStateOf("")}
    var page by remember{mutableIntStateOf(0)}
    val query=input.trim()
    var matches by remember(query,page){mutableStateOf<List<TimePlace>?>(null)}
    var failed by remember(query,page){mutableStateOf(false)}
    LaunchedEffect(query,page) {
        if(query.isEmpty())return@LaunchedEffect
        delay(130)
        try {
            matches=withContext(Dispatchers.IO){
                d.index.search(query,page*8,9).map{TimePlace(it.name,it.zone,it)}
            }
        } catch(cancel:CancellationException){throw cancel}
        catch(e:Exception){failed=true;matches=emptyList()}
    }
    val items=if(query.isEmpty())clockDefaults(d).drop(page*8) else matches.orEmpty()
    val more=items.size>8
    val places=items.take(8)
    fun move(dir:Int){
        if(dir<0 && page==0 || dir>0 && !more)return
        blur();page+=dir
    }
    val data=remember(p,places,input,page,more,now/60000,failed,matches==null) {
        Art(400,400,p,true).apply{
            clockPlaces(d,places,now,page,more,input.isNotEmpty(),query.isNotEmpty() && matches==null,failed)
            picture!!.endRecording()
        }
    }
    val turn=if(page>0 || more)Modifier.pointerInput(page,more){
        var dx=0f
        detectHorizontalDragGestures(onDragStart={dx=0f},onDragEnd={
            if(abs(dx)>size.width*.16f)move(if(dx<0)1 else -1)
        }){c,x->dx+=x;c.consume()}
    } else Modifier
    Box(modifier.size(400.dp,400.dp).then(turn)) {
        CanvasPanel(data,Modifier,"世界时钟 · 时区选择"){k->
            when(k.substringBefore('/')){
                "done"->{blur();done()}
                "clear"->{input="";page=0}
                "prev"->move(-1)
                "next"->move(1)
                "location"->places.getOrNull(k.substringAfter('/').toInt())?.let{
                    blur()
                    if(it.city!=null)d.clockAt(it.city) else d.switchZone(checkNotNull(it.legacy))
                    done()
                }
            }
        }
        BasicTextField(value=input,onValueChange={input=it.take(64);page=0},singleLine=true,
            modifier=Modifier.offset(16.dp,14.dp).size(247.dp,47.dp).semantics{contentDescription="搜索时钟城市"},
            textStyle=TextStyle(color=Color(p.primaryText),fontSize=17.sp),cursorBrush=SolidColor(Color(p.actionInk)),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),
            keyboardActions=KeyboardActions(onSearch={blur()},onDone={blur()}),
            decorationBox={inner->Box(Modifier.fillMaxSize().padding(start=41.dp),contentAlignment=Alignment.CenterStart){inner()}})
    }
}
