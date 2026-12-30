package dev.goldpulse

import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// Only provided around LiveCard. Standalone windows and toolbar buttons retain
// their ordinary navigation. The menu is drawn in unscaled board coordinates.
internal val LocalRailMenu=compositionLocalOf<((Hit)->Unit)?> { null }
internal data class RailAnchor(val key:String,val hit:Hit)
private const val MENU_W=410
private const val MENU_H=350

internal fun menuPosition(size:BoardSize,t:Tile,c:Card,h:Hit):Offset {
    val scale=t.width/c.w
    val x=t.x+(h.x+h.w*.5f)*scale
    val y=BAR+t.y+(h.y+h.h*.5f)*scale
    // When there is room, leave the selected card visible on the left.
    // Otherwise keep the controls within a short reach of the original tap.
    val left=when {
        t.x+t.width+MENU_W+32<=size.w -> t.x+t.width+16
        else -> x-(MENU_W-44)
    }
    val x0=left.coerceIn(12f,size.w-MENU_W-12f)
    val y0=(y-45).coerceIn(BAR+8f,size.h+BAR-MENU_H-12f)
    // A second pinch in place must not land on Remove or a destination.
    if(x-x0 in 0f..MENU_W.toFloat() && y-y0 in 75f..280f) {
        if(x>=MENU_W+32)return Offset(x-MENU_W-16,y0)
        if(y>=MENU_H+20)return Offset(x0,y-MENU_H-12)
        return Offset(x0,if(y-y0<=186f)y-186f else 8f)
    }
    return Offset(x0,y0)
}

private fun Art.railMark(x:Float,y:Float,r:Rail,c:Int) {
    rect(x,y,28f,22f,5f,c,1.9f)
    when(r) {
        Rail.Left->rect(x+3.5f,y+3.5f,7f,15f,1.8f,c)
        Rail.Right->rect(x+17.5f,y+3.5f,7f,15f,1.8f,c)
        Rail.Top->rect(x+3.5f,y+3.5f,21f,6f,1.8f,c)
    }
}

internal data class RailChoice(val rail:Rail,val count:Int,val available:Boolean) {
    val enabled get()=count<LIMIT && available
    val status get()=when {
        count>=LIMIT->"已满"
        !available->"不可用"
        else->"$count / $LIMIT"
    }
}

internal fun actionMenu(theme:Palette,card:Card,from:Rail,choices:List<RailChoice>,error:String="")=
    Art(MENU_W,MENU_H,theme,true).apply {
        val ink=colors.primaryText
        val muted=colors.secondaryText
        val accent=colors.rails[from.ordinal]
        panelSurface()
        val id=widgetsByKey[card.key]?.id
        val icon=card.source?.icon
        rect(20f,18f,54f,54f,17f,fade(accent,26))
        when {
            id!=null->glyph(id,47f,45f,32f,accent)
            icon!=null->g.drawBitmap(icon,null,RectF(26f,24f,68f,66f),null)
            else->railMark(33f,34f,from,accent)
        }
        fitText(card.title,89f,41f,240f,23f,ink,690)
        dot(94f,61f,4f,accent)
        text(from.title,106f,67f,16f,accent,610)
        dot(366f,45f,23f,colors.buttonFill)
        line(359f,38f,373f,52f,muted,2.6f)
        line(359f,52f,373f,38f,muted,2.6f)
        hit("cancel","关闭菜单",336,14,60,61)

        val remove="移出"+from.title
        val red=colors.alertInk
        rect(18f,88f,374f,76f,21f,colors.tone("C8FFF1EE","29F58178"))
        dot(51f,126f,13f,red,2.4f)
        line(45f,126f,57f,126f,red,2.6f)
        text(remove,81f,120f,21f,red,670)
        text(if(card.source==null)"保留组件设置和数据" else "保留 Android 组件绑定",81f,145f,15.5f,muted,510)
        hit("remove",remove,18,88,374,76)

        fitText(error.ifEmpty { "移到其他分组" },24f,197f,366f,16f,if(error.isEmpty())muted else red,570)
        choices.forEachIndexed { index,choice->
            val r=choice.rail
            val x=18+index*193
            val enabled=choice.enabled
            val c=if(enabled)colors.rails[r.ordinal] else colors.quietText
            rect(x.toFloat(),209f,181f,64f,18f,if(enabled)colors.buttonFill else fade(muted,14))
            railMark(x+16f,230f,r,c)
            text(r.title,x+56f,248f,18.5f,if(enabled)ink else c,640)
            fitText(choice.status,x+166f,247f,48f,15.5f,c,580,right)
            if(enabled)hit(r.id,"移到"+r.title,x,209,181,64)
        }
        val link=if(card.source==null)"组件详情" else "已绑定的 Android 组件"
        for(i in 0..1)for(j in 0..1)rect(33f+i*11f,302f+j*11f,8.5f,8.5f,2.4f,muted)
        text(link,69f,318f,18f,ink,580)
        arrow(366f,312f,1,muted)
        hit("detail",link,18,283,374,56)
        frame()
        picture!!.endRecording()
    }

@Composable
internal fun RailMenu(
    anchor:RailAnchor,gs:Groups,r:Rail,t:Tile,card:Card,all:Map<String,Card>,colors:Palette,
    display:DisplayRail,detail:(Card)->Unit,dismiss:()->Unit
) {
    val choices=Rail.entries.filter { it!=r }.map { dest->
        val entries=gs.tiles(dest)
        RailChoice(dest,entries.size,entries.all { it.key in all })
    }
    var error by remember(anchor) { mutableStateOf("") }
    val panel=remember(colors,card,r,choices,error) { actionMenu(colors,card,r,choices,error) }
    val pos=menuPosition(gs.size(r),t,card,anchor.hit)
    val events=remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().clickable(events,indication=null,onClickLabel="关闭菜单",onClick=dismiss)) {
        Canvas(Modifier.fillMaxSize()) {
            val start=Offset(t.x.dp.toPx(),(BAR+t.y).dp.toPx())
            val bounds=Size(t.width.dp.toPx(),t.height(card).dp.toPx())
            val corner=CornerRadius((34*t.width/card.w).dp.toPx())
            val selected=Path().apply { addRoundRect(RoundRect(Rect(start,bounds),corner)) }
            clipPath(selected,ClipOp.Difference) {
                drawRoundRect(Color(if(colors.dark)0x91000000 else 0x80303339),cornerRadius=CornerRadius(31.dp.toPx()))
            }
            drawRoundRect(Color(colors.rails[r.ordinal]),start,bounds,corner,Stroke(3.2.dp.toPx()))
            drawRoundRect(Color(0x22000000),Offset((pos.x-4).dp.toPx(),(pos.y+4).dp.toPx()),
                Size((panel.w+8).dp.toPx(),(panel.h+4).dp.toPx()),CornerRadius(37.dp.toPx()))
        }
        CanvasPanel(panel,Modifier.offset(pos.x.dp,pos.y.dp).clickable(events,indication=null) { },"管理"+card.title) { action->
            when(action) {
                "cancel"->dismiss()
                "detail"->{ dismiss();detail(card) }
                else->{
                    val dest=choices.firstOrNull { it.rail.id==action && it.enabled }?.rail
                    if(action=="remove" || dest!=null) {
                        if(gs.actions.change(card.key,r,dest,display))dismiss() else error=gs.note
                    }
                }
            }
        }
    }
}

internal fun editRemove(colors:Palette,c:Card,width:Int)=
    Art(width-4,(width*64/c.w).coerceIn(58,96),colors,true).apply {
        val mid=h*.5f
        val ink=colors.alertInk
        val label=colors.primaryText
        val button=if(w>=225)105f else 76f
        val x=w-button-7
        rect(0f,0f,w.toFloat(),h.toFloat(),18f,colors.paper)
        rect(0f,mid,w.toFloat(),mid,0f,colors.paper)
        line(0f,h-1f,w.toFloat(),h-1f,colors.divider)
        val id=widgetsByKey[c.key]?.id
        val hasIcon=id!=null && w>=260
        val titleX=if(hasIcon)55f else 13f
        if(hasIcon)glyph(checkNotNull(id),29f,mid,26f,colors.actionInk)
        fitText(c.title,titleX,mid+7f,x-titleX-7,if(w>=260)20f else 17f,label,650)
        rect(x,mid-22,button,44f,22f,fade(ink,28))
        if(button>80) {
            dot(x+24f,mid,10f,ink)
            line(x+19f,mid,x+29f,mid,colors.onAccent,2.2f)
            text("移出",x+47f,mid+6.5f,18f,ink,660)
        } else text("移出",x+button/2,mid+6.5f,18f,ink,660,center)
        hit("remove","移出"+c.title,x.toInt()-2,(mid-28).toInt(),button.toInt()+8,56)
        picture!!.endRecording()
    }

internal fun undoOrigin(width:Int)=if(width>=988)width-618 else 18

// Only the small arc is invalidated while time runs out, never the card surfaces.
@Composable
internal fun UndoClock(change:RailChange,colors:Palette,modifier:Modifier) {
    fun left()=(1f-(android.os.SystemClock.uptimeMillis()-change.started).toFloat()/GROUP_UNDO_MS).coerceIn(0f,1f)
    val fraction=remember(change) { mutableFloatStateOf(left()) }
    LaunchedEffect(change) {
        while(fraction.floatValue>0f) {
            kotlinx.coroutines.delay(100)
            fraction.floatValue=left()
        }
    }
    Canvas(modifier.size(40.dp)) {
        drawCircle(Color(colors.divider),style=Stroke(2.dp.toPx()))
        drawArc(Color(colors.actionInk),-90f,360f*fraction.floatValue,false,style=Stroke(2.5.dp.toPx()))
    }
}

@Composable
internal fun EmptyRail(r:Rail,dim:BoardSize,colors:Palette,change:RailChange?,undo:()->Unit,close:()->Unit) {
    val panel=remember(colors,r,change) {
        Art(470,225,colors,true).apply {
            panelSurface()
            val accent=colors.rails[r.ordinal]
            railMark(27f,29f,r,accent)
            text(r.title+"已清空",70f,48f,23f,colors.primaryText,680)
            val info=if(change==null)"这里暂时没有组件" else change.card.title+"  ·  "+change.message
            fitText(info,28f,91f,414f,18f,colors.primaryText,600)
            text(if(change==null)"可以从组件中心重新添加" else "倒计时结束后自动收起",28f,123f,16f,colors.secondaryText,540)
            rect(24f,147f,if(change!=null)197f else 422f,57f,28f,colors.buttonFill)
            text("收起",if(change!=null)122f else 235f,182f,19f,colors.primaryText,630,center)
            hit("close","收起",24,147,if(change!=null)197 else 422,57)
            if(change!=null) {
                val title=if(change.to==null)"撤销移出" else "撤销移动"
                rect(233f,147f,213f,57f,28f,accent)
                text(title,339f,182f,19f,colors.onAccent,650,center)
                hit("undoChange",title,233,147,213,57)
            }
            frame()
            picture!!.endRecording()
        }
    }
    val origin=Modifier.offset(((dim.w-panel.w)/2).dp,((dim.h+BAR-panel.h)/2).dp)
    CanvasPanel(panel,origin,r.title) {
        if(it=="undoChange")undo() else close()
    }
    if(change!=null)UndoClock(change,colors,origin.offset(397.dp,20.dp))
}
