package dev.goldpulse

import android.graphics.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.time.LocalDate
import kotlin.math.*

internal class Face(val pad:Pad,val now:Long,palette:Palette,record:Boolean=true):Art(WW,WH,palette,record) {
    // A visit reuses the other card's render path and real data in this
    // window. Navigation is transient and never changes the workspace tile.
    private val visiting=(pad.id==82 || pad.id==109) && pad.v.b("homeVisit")
    val item=if(visiting)spec(if(pad.id==82)109 else 82) else pad.item
    val id=item.id
    val d=if(visiting)pad.store.record(id) else pad.d
    val v=pad.v
    val ink=colors.primaryText
    val muted=colors.secondaryText
    val accent=colors.accent(item.category)
    val soft=colors.buttonFill
    val today:LocalDate=localDate(now)
    val day=today.toString()
    val actions=linkedMapOf<String,()->Unit>()
    var scene:SceneCard?=null
    var newsImage:String?=null
    val contentBottom=290
    fun action(title:String,x:Int,y:Int,w:Int,h:Int,block:()->Unit) {
        val k="tap"+actions.size
        hit(k,title,x,y,w,h)
        actions[k]=block
    }
    fun tap(key:String) {
        when(key) {
            "hub"->pad.store.showHome()
            "star"->pad.store.favorite(item)
            else->actions[key]?.invoke()
        }
    }
    fun label(str:String,x:Int,y:Int,width:Int,size:Int=18,color:Int=ink,bold:Int=560,align:Paint.Align=Paint.Align.LEFT) {
        fitText(str,x.toFloat(),y.toFloat(),width.toFloat(),size.toFloat(),color,bold,align)
    }
    fun middle(str:String,y:Int,size:Int=20,color:Int=ink,width:Int=426,x:Int=240,bold:Int=600) =
        label(str,x,y,width,size,color,bold,center)
    fun box(x:Int,y:Int,width:Int,height:Int,color:Int=soft,radius:Int=18)=
        rect(x.toFloat(),y.toFloat(),width.toFloat(),height.toFloat(),radius.toFloat(),color)
    fun btn(title:String,x:Int,y:Int,width:Int,height:Int=46,kind:Int=0,size:Int=17,block:()->Unit) {
        val bg=when(kind){1->colors.selectedFill;2->fade(accent,35);3->fade(colors.alertInk,26);else->soft}
        val fg=when(kind){1->colors.onAccent;2->accent;3->colors.alertInk;else->ink}
        box(x,y,width,height,bg,min(23,height/2))
        middle(title,y+height/2+size*35/100,size,fg,width-10,x+width/2,630)
        action(title,x,y,width,height,block)
    }
    fun buttons(vararg items:Pair<String,()->Unit>,y:Int=293,selected:Int=items.lastIndex,height:Int=46) {
        val n=items.size
        val dx=448/n
        for((i,it) in items.withIndex()) btn(it.first,20+dx*i,y,dx-8,height,if(i==selected)1 else 0,if(n>4)15 else 17,it.second)
    }
    fun strip(labels:List<String>,y:Int,selected:Int,block:(Int)->Unit) {
        val step=448/labels.size
        labels.forEachIndexed { i,l->btn(l,20+i*step,y,step-8,42,if(selected==i)2 else 0,16){block(i)} }
    }
    fun progressBar(x:Int,y:Int,width:Int,ratio:Double,color:Int=accent,h:Int=9) {
        box(x,y,width,h,fade(color,36),h/2)
        if(ratio>0)box(x,y,max(h,(width*ratio.coerceAtMost(1.0)).toInt()),h,color,h/2)
    }
    fun ring(x:Int,y:Int,r:Int,ratio:Double,color:Int=accent,stroke:Int=12) {
        dot(x.toFloat(),y.toFloat(),r.toFloat(),fade(color,32),stroke.toFloat())
        if(ratio>0.0)arc(x.toFloat(),y.toFloat(),r.toFloat(),-90f,360f*ratio.toFloat().coerceAtMost(1f),color,stroke.toFloat())
    }
    fun lines(body:String,y:Int,width:Int=410,size:Int=18,limit:Int=4,x:Int=35,color:Int=muted,spacing:Int=size+8) {
        val list=wrapLines(body,width,size)
        for((i,s)in list.take(limit).withIndex())label(if(i==limit-1 && list.size>limit)"$s…" else s,x,y+spacing*i,width,size,color)
    }
    fun empty(title:String,detail:String="") {
        dot(240f,126f,37f,fade(accent,27))
        glyph(id,240f,126f,37f,accent)
        middle(title,204,23)
        middle(detail,239,16,muted)
    }
    fun page(count:Int,size:Int=4,key:String="page")=v.n(key).coerceIn(0,max(0,(count-1)/size))
    fun pager(count:Int,cap:Int=4,x:Int=20,y:Int=293,width:Int=185,key:String="page") {
        val total=max(1,(count+cap-1)/cap)
        val cur=page(count,cap,key)
        btn("‹",x,y,48,46,0,26){v.set(key to Math.floorMod(cur-1,total))}
        middle("${cur+1} / $total",y+29,16,muted,width-100,x+width/2)
        btn("›",x+width-48,y,48,46,0,26){v.set(key to (cur+1)%total)}
    }
    fun row(y:Int,title:String,subtitle:String="",trailing:String="",color:Int=accent,click:(()->Unit)?=null) {
        box(20,y,440,51)
        val width=if(trailing.isEmpty())403 else 271
        label(title,36,y+if(subtitle.isEmpty())32 else 21,width,18,ink,630)
        if(subtitle.isNotEmpty())label(subtitle,36,y+42,width,14,muted)
        if(trailing.isNotEmpty())label(trailing,443,y+32,126,17,color,630,right)
        if(click!=null)action(title,20,y,440,51,click)
    }
    fun spark(values:List<Double>,x:Int,y:Int,width:Int,height:Int,color:Int=accent,zero:Boolean=false) {
        if(values.isEmpty())return
        val lo=if(zero)0.0 else values.min()
        val spread=(values.max()-lo).takeIf { it>0 }?:1.0
        val dx=width.toFloat()/max(1,values.size-1)
        val pts=values.mapIndexed { i,n->PointF(x+i*dx,(y+height-height*(n-lo)/spread).toFloat()) }
        for(i in 0..2) line(x.toFloat(),y+i*height*.5f,(x+width).toFloat(),y+i*height*.5f,colors.divider,1f)
        pts.zipWithNext { a,b->line(a.x,a.y,b.x,b.y,color,3f) }
        dot(pts.last().x,pts.last().y,5f,color)
    }
    private fun overlay() {
        val q=pad.question
        val p=pad.pick
        if(q!=null || p!=null) {
            targets.clear();actions.clear()
            box(0,0,w,h,colors.tone("F5E6E7EA","F51F2025"),34)
            if(q!=null) {
                middle(q.title,93,24)
                lines(q.body,139,404,18,5,38)
                buttons("取消" to {pad.question=null},q.yes to {pad.question=null;q.confirm()})
            } else if(p!=null) {
                label(p.title,25,43,401,22,ink,650)
                val start=pad.pickPage*6
                for((j,t) in p.options.drop(start).take(6).withIndex()) {
                    val x=20+j%2*224
                    btn(t,x,69+j/2*70,216,60,0,17){pad.pick=null;p.select(start+j)}
                }
                if(p.options.size>6) {
                    val count=(p.options.size+5)/6
                    btn("‹",22,293,57,46,0,25){pad.pickPage=(pad.pickPage+count-1)%count}
                    middle("${pad.pickPage+1} / $count",322,17,muted,99,134)
                    btn("›",188,293,57,46,0,25){pad.pickPage=(pad.pickPage+1)%count}
                }
                btn("取消",282,293,175,46,1){pad.pick=null}
            }
        }
        if(pad.notice.isNotBlank()) {
            box(15,8,450,49,colors.selectedFill,22)
            middle(pad.notice,39,17,colors.onAccent)
        }
    }
    fun render():Face {
        if(id==26 || id==77 || id==119) {
            if(id==119)newsCard() else musicCard()
            overlay()
            frame()
            picture?.endRecording()
            return this
        }
        panelSurface()
        glow(55f,0f,260f,fade(accent,if(colors.dark)21 else 16))
        glyph(id,35f,33f,25f,accent)
        val homeCard=id==82 || id==109
        val atHome=homeCard && v.n("home")!=0
        val title=if(atHome)"浮岛家园" else when(id){41->pad.currentPlace().name+" · 降雨";73->"窗外的"+pad.currentPlace().name;else->item.title}
        label(title,57,40,if(id==73)203 else 243,21,ink,680)
        if(id==73)btn("城市",268,12,82,42,0,17){pad.pickCity()}
        if(visiting)btn("回家",358,12,54,42,0,15){pad.goHome(0)}
        else{
            val favorite=item.key in pad.store.favorites
            star(385f,33f,11.5f,favorite)
            hit("star",if(favorite)"取消收藏" else "收藏",359,6,52,52)
        }
        grid(444,33)
        if(homeCard)homeShortcut(atHome)
        if(atHome)homePage() else when(id) {
            in 1..10->productivity()
            in 11..20->capture()
            in 21..30->desktop()
            in 31..40->timeSky()
            in 41..50->living()
            in 51..60->tools()
            in 61..70->feeds()
            in 71..80->ambience()
            in 81..90->company()
            in 91..99->games()
            109->moneyTree()
            110->fishTank()
            120->resetRadar()
            121->computer()
            122->measureCard()
            123->chimeCard()
        }
        if(!atHome)finalize3D()
        overlay()
        frame()
        picture?.endRecording()
        return this
    }
}

internal fun Art.star(x:Float,y:Float,r:Float,active:Boolean,overrideInk:Int?=null) {
    val p=Path()
    repeat(10){i->
        val a=PI*i/5-PI/2
        val d=if(i%2==0)r else r*.5f
        val px=x+cos(a).toFloat()*d;val py=y+sin(a).toFloat()*d
        if(i==0)p.moveTo(px,py) else p.lineTo(px,py)
    }
    p.close()
    g.drawPath(p,Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color=overrideInk?:if(active)colors.tone("D76A17","FFC16C") else colors.secondaryText
        strokeWidth=2f;strokeJoin=Paint.Join.ROUND
        style=if(active) Paint.Style.FILL_AND_STROKE else Paint.Style.STROKE
    })
}

@Composable
internal fun WidgetWindow(app:IsletsApp,item:WidgetSpec,modifier:Modifier,single:Boolean=false) {
    val context=LocalContext.current
    val store=app.workshop
    val pad=remember(context,item.id){ Pad(store,item,context) }
    val nav=com.pico.spatial.ui.platform.containers.LocalSpatialNavigator.current
    SideEffect {pad.navigator=nav}
    val host=if(single)context.findHost<WorkshopActivity>() else null
    DisposableEffect(pad) {
        if(host!=null) {
            host.widgetId=item.id
            if(host.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))store.started(host,item.id)
        }
        onDispose { pad.close() }
    }
    val active=store.active(item)
    var tick by remember(pad){mutableLongStateOf(System.currentTimeMillis())}
    val location=if(item.id in listOf(35,37,41,42,73))pad.currentPlace().id else null
    LaunchedEffect(pad,active,location) {
        if(!active)return@LaunchedEffect
        try {
            pad.onVisible()
            while(isActive) {
                tick=System.currentTimeMillis()
                val wait=pad.advance(tick)
                withTimeoutOrNull(wait.coerceAtLeast(40L)){pad.wake.receive()}
            }
        }finally { pad.pause?.invoke() }
    }
    if(pad.cityPicker) {
        CityChooser(app,modifier,WW,WH,pad.currentPlace(),follow=pad.followsWeather,
            onDismiss={pad.cityPicker=false},onSelect=pad::changePlace)
        return
    }
    val art by remember(pad) { derivedStateOf { Face(pad,tick,app.colors).render() } }
    Box(modifier.size(WW.dp,WH.dp)) {
        CanvasPanel(art,Modifier,item.title) { key->
            val frame=art
            runCatching {frame.tap(key)}.onFailure {
                android.util.Log.e("Islets","Widget ${item.id} tap ${it.javaClass.simpleName}")
                pad.toast("操作没有完成，请重试")
            }
            tick=System.currentTimeMillis()
            pad.wake.trySend(Unit)
        }
        art.scene?.let { ScenePanel(pad,it,active) }
        if(item.id==119 && active)art.newsImage?.let { url->
            LaunchedEffect(pad,url){pad.news.loadImage(url)}
        }
        if(pad.question==null && pad.pick==null) {
            InteractiveLayer(pad,art,active)
        }
        pad.edit?.let { draft->InputBox(draft,app.colors){if(pad.edit===draft)pad.edit=null;pad.wake.trySend(Unit)} }
    }
}

@Composable
internal fun TaskDrag(pad:Pad,face:Face) {
    val latest by rememberUpdatedState(face)
    Box(Modifier.offset(20.dp,64.dp).size(440.dp,219.dp).pointerInput(pad){
        awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false)
            val sx=440f/size.width;val sy=219f/size.height
            val x0=down.position.x*sx;val y0=down.position.y*sy
            val from=quadrantAt(x0,y0)?:return@awaitEachGesture
            val localY=y0-(from/2)*113
            val row=when{localY<31->-1;localY<66->0;else->1}
            val item=pad.store.record(2).rows().filter{!it.optBoolean("done") && it.optInt("q",1)==from}.getOrNull(row)
            down.consume()
            var moved=false
            try {
                do {
                    val p=awaitPointerEvent().changes.firstOrNull{it.id==down.id}?:break
                    val x=p.position.x*sx;val y=p.position.y*sy
                    if(hypot(x-x0,y-y0)>9f)moved=true
                    if(p.pressed && moved && item!=null)pad.v.set("drag" to item.optString("text"),"px" to (20+x).roundToInt(),"py" to (64+y).roundToInt())
                    if(!p.pressed){
                        val to=quadrantAt(x,y)
                        if(!moved)latest.tap("tap$from")
                        else if(to!=null && from!=to && item!=null)pad.movePriority(item.optString("id"),to)
                    }
                    p.consume()
                }while(p.pressed)
            }finally {if(moved)pad.v.set("drag" to null)}
        }
    })
}
