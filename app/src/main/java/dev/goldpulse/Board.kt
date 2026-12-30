package dev.goldpulse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.*

// Keep the widget's original coordinate space for RemoteViews and Compose hit targets.
internal fun Modifier.inTile(t:Tile,c:Card)=layout { measurable,_ ->
    val fullW=c.w.dp.roundToPx()
    val fullH=c.h.dp.roundToPx()
    val view=measurable.measure(Constraints.fixed(fullW,fullH))
    val scale=t.width.dp.toPx()/fullW
    layout((fullW*scale).roundToInt(),(fullH*scale).roundToInt()) {
        view.placeWithLayer(0,0) {
            transformOrigin=TransformOrigin(0f,0f)
            scaleX=scale;scaleY=scale
        }
    }
}

@Composable
private fun LiveCard(app:IsletsApp,c:Card) {
    val s=c.source
    if(s!=null) {
        val id=app.external.linked[s.key]?:return
        AndroidPanel(app,id,s,Modifier,c.w,c.h)
    } else if(c.key.startsWith("w")) {
        WidgetWindow(app,widgetsByKey.getValue(c.key),Modifier)
    } else {
        val i=Island.valueOf(c.key)
        if(i.isTape)MarketWindow(app,i,Modifier) else Everyday(app,i,Modifier)
    }
}

internal class Editor(val gs:Groups,val r:Rail) {
    val size=gs.size(r)
    var editing by mutableStateOf(false)
    var draft by mutableStateOf<List<Tile>?>(null)
    val tiles get()=draft?:gs.tiles(r)
    var selected by mutableStateOf(tiles.lastOrNull()?.key)
    val undo=mutableStateListOf<List<Tile>>()
    fun commit(next:List<Tile>) {
        val old=gs.tiles(r)
        if(next!=old && old.map { it.key }.toSet()==next.map { it.key }.toSet()) {
            if(undo.size>=24) undo.removeAt(0)
            undo.add(old)
            gs.save(r,next)
        }
        draft=null
    }
    fun transform(r0:Tile,c:Card,dx:Float,dy:Float,grow:Boolean):Tile =
        if(grow) r0.resize(size,c,r0.width+(dx+dy*c.ratio)/(1f+c.ratio*c.ratio))
        else r0.copy(x=r0.x+dx,y=r0.y+dy).fit(size,c)

    fun run(k:String,all:Map<String,Card>) {
        val list=tiles
        val pick=list.firstOrNull { it.key==selected }
        val c=all[selected]
        when(k) {
            "edit"->{editing=true;selected=list.lastOrNull()?.key}
            "finish"->{draft=null;editing=false}
            "cycle"->if(list.isNotEmpty()){
                val t=list[(list.indexOf(pick)+1)%list.size]
                selected=t.key
                commit(list-t+t)
            }
            "undo"->if(undo.isNotEmpty()){
                gs.save(r,undo.removeAt(undo.lastIndex))
                selected=gs.tiles(r).lastOrNull()?.key
            }
            "arrange"->commit(gs.aligned(r,all))
            "less","more"->if(pick!=null && c!=null)
                commit(list-pick+pick.scaled(size,c,if(k=="less")1/1.1f else 1.1f))
        }
    }
}

@Composable
internal fun Board(app:IsletsApp,r:Rail,modifier:Modifier) {
    val nav=com.pico.spatial.ui.platform.containers.LocalSpatialNavigator.current
    BoardContent(app,r,modifier,{ rail,on->app.groups.display(nav,rail,on) },
        { card->app.focusCard(card); app.bringHub() }) { LiveCard(app,it) }
}

@Composable
internal fun BoardContent(app:IsletsApp,r:Rail,modifier:Modifier,display:DisplayRail,detail:(Card)->Unit,
                          gs:Groups=app.groups,colors:Palette=app.colors,content:@Composable (Card)->Unit) {
    val ext=app.external
    val all=remember(ext.sources,ext.linked) { app.cards().associateBy { it.key } }
    val membership=gs.tiles(r).map { it.key }.toSet()
    val dim=gs.size(r)
    val current=gs.plan(r)
    var menu by remember(r,current,membership,gs.revision) { mutableStateOf<RailAnchor?>(null) }
    var picker by remember(r,current,membership,gs.revision) { mutableStateOf<Plan?>(null) }
    var selected by remember(picker) { mutableStateOf<Int?>(null) }
    var failed by remember(picker) { mutableStateOf(false) }
    var keepEditing by remember(r,gs.revision) { mutableStateOf(false) }
    val editor=remember(r,membership,dim,current,gs.revision) {
        Editor(gs,r).also {
            it.editing=keepEditing
            // Do not silently arm a different card after removal and reflow.
            if(keepEditing)it.selected=null
        }
    }
    val list=editor.tiles
    val count=list.size
    val editing=editor.editing
    val canUndo=editor.undo.isNotEmpty()
    val change=gs.actions.recent()?.takeIf { r in it.after }
    val bar=remember(colors,editing,count,canUndo,dim,current.grid,change) {
        barArt(colors,r,editing,count,canUndo,dim,current.grid,change)
    }
    Box(modifier.size(dim.w.dp,(dim.h+BAR).dp).onSizeChanged {
        android.util.Log.i("Islets","Board ${r.name} ${dim.name} measured ${it.width}x${it.height}")
    }) {
        if(count==0) {
            EmptyRail(r,dim,colors,change,{ if(change!=null)gs.actions.undo(change,display) },
                { if(change!=null)gs.actions.finish(change) else if(gs.tiles(r).isEmpty())display(r,false) })
            return@Box
        }
        CanvasPanel(bar,Modifier,r.title) { k->
            if(k=="home") { app.workshop.browsing=false;ext.androidPage=false;app.bringHub() }
            else if(k=="layout")picker=current
            else if(k=="undoChange" && change!=null)gs.actions.undo(change,display)
            else if(k=="dismissChange" && change!=null)gs.actions.finish(change)
            else { editor.run(k,all);keepEditing=editor.editing }
        }
        if(change!=null && !editing)UndoClock(change,colors,Modifier.offset((undoOrigin(dim.w)+143).dp,20.dp))
        Box(Modifier.offset(y=BAR.dp).size(dim.w.dp,dim.h.dp)) {
            if(editing) Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(Color(if(colors.dark)0xE0212226 else 0xDDD9DADD),cornerRadius=CornerRadius(27.dp.toPx()))
                for(y in 20 until dim.h step 32) for(x in 20 until dim.w step 32)
                    drawCircle(Color(if(colors.dark)0x45FFFFFF else 0x48383D43),1.6.dp.toPx(),Offset(x.dp.toPx(),y.dp.toPx()))
            }
            list.forEach { raw->
                val c=all[raw.key]?:return@forEach
                val t=raw.fit(dim,c)
                key(raw.key) {
                    val request:(Hit)->Unit=remember(raw.key,r,current,gs.revision) {
                        { h->menu=RailAnchor(raw.key,h) }
                    }
                    Box(Modifier.offset(t.x.dp,t.y.dp).inTile(t,c)) {
                        CompositionLocalProvider(LocalRailMenu provides request) { content(c) }
                    }
                }
            }
            if(editing) {
                Handles(dim,editor,all,colors)
                val active=list.firstOrNull { it.key==editor.selected }
                val card=all[active?.key]
                if(active!=null && card!=null && editor.draft==null) {
                    val t=active.fit(dim,card)
                    val badge=remember(colors,card,t.width){editRemove(colors,card,t.width.roundToInt())}
                    key(active.key) {
                        CanvasPanel(badge,Modifier.offset((t.x+2).dp,(t.y+2).dp),"移出当前分组") {
                            gs.actions.change(active.key,r,null,display)
                        }
                    }
                }
            }
        }
        if(!editing && picker==null)menu?.let { anchor->
            val c=all[anchor.key]?:return@let
            val t=list.firstOrNull { it.key==anchor.key }?.fit(dim,c)?:return@let
            RailMenu(anchor,gs,r,t,c,all,colors,display,detail) { menu=null }
        }
        picker?.let { p->
            Box(Modifier.fillMaxSize().background(Color(if(colors.dark)0x99000000 else 0x99313539)).clickable { picker=null },
                contentAlignment=Alignment.Center) {
                val art=remember(colors,p,selected,all,failed) { layoutPicker(colors,r,p,selected,all,failed) }
                CanvasPanel(art,Modifier.clickable { },"选择布局") { action->
                    when {
                        action=="cancel"->picker=null
                        action=="apply"->if(gs.applyPlan(r,p))picker=null else failed=true
                        action.startsWith("slot")-> {
                            val i=action.drop(4).toInt()
                            val j=selected
                            if(j==null)selected=i
                            else {
                                if(i!=j)picker=p.swap(j,i)
                                selected=null
                            }
                        }
                        else->templates(count).firstOrNull { it.code==action }?.let { g->
                            picker=gs.preview(r,g)
                            selected=null
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Handles(r:BoardSize,e:Editor,all:Map<String,Card>,colors:Palette) {
    Canvas(Modifier.fillMaxSize().pointerInput(e,all) {
        awaitEachGesture {
            val down=awaitFirstDown(requireUnconsumed=false)
            down.consume()
            val p=down.position/density
            val list=e.tiles
            val hit=list.asReversed().firstOrNull { t->
                val c=all[t.key]?:return@firstOrNull false
                p.x in t.x..(t.x+t.width) && p.y in t.y..(t.y+t.height(c))
            }
            val raw=hit?:list.firstOrNull { it.key==e.selected }?:return@awaitEachGesture
            val card=all[raw.key]?:return@awaitEachGesture
            val original=raw.fit(r,card)
            val right=original.x+original.width
            val bottom=original.y+original.height(card)
            val grow=hit!=null && p.x>right-68 && p.y>bottom-68
            e.selected=raw.key
            var next=original
            var ended=false
            try {
                while(true) {
                    val change=awaitPointerEvent().changes.firstOrNull { it.id==down.id }?:break
                    val delta=change.position/density-p
                    change.consume()
                    val moved=delta.getDistance()>3f
                    next=when {
                        hit==null->original.copy(x=p.x+delta.x-original.width/2,
                            y=p.y+delta.y-original.height(card)/2).fit(r,card)
                        !moved->original
                        else->e.transform(original,card,delta.x,delta.y,grow)
                    }
                    e.draft=list-raw+next
                    if(!change.pressed) { ended=true;break }
                }
            } finally {
                if(ended)e.commit(list-raw+next) else e.draft=null
            }
        }
    }) {
        for(raw in e.tiles) {
            val c=all[raw.key]?:continue
            val t=raw.fit(r,c)
            val selected=raw.key==e.selected
            val color=if(selected)Color(colors.actionInk) else Color(if(colors.dark)0x99DFE4EB else 0x995A5E64)
            val x=t.x.dp.toPx()
            val y=t.y.dp.toPx()
            val w=t.width.dp.toPx()
            val h=t.height(c).dp.toPx()
            val corner=CornerRadius(20.dp.toPx())
            drawRoundRect(Color(if(selected)0x123C98FF else 0x17252B32),Offset(x,y),Size(w,h),corner)
            drawRoundRect(color,Offset(x,y),Size(w,h),corner,Stroke(if(selected)3.5.dp.toPx() else 2.dp.toPx()))
            val handle=Offset(x+w-32.dp.toPx(),y+h-32.dp.toPx())
            drawCircle(Color(colors.paper),28.dp.toPx(),handle)
            drawCircle(color,27.dp.toPx(),handle,style=Stroke(2.dp.toPx()))
            fun lineAt(a:Int,b:Int,xx:Int,yy:Int) {
                drawLine(color,handle+Offset(a.dp.toPx(),b.dp.toPx()),handle+Offset(xx.dp.toPx(),yy.dp.toPx()),3.dp.toPx())
            }
            lineAt(-10,-10,10,10)
            lineAt(-11,-11,1,-11);lineAt(-11,-11,-11,1)
            lineAt(11,11,-1,11);lineAt(11,11,11,-1)
            if(selected) {
                val centerX=x+w/2
                val mid=y+h/2
                drawCircle(Color(colors.selectedFill),25.dp.toPx(),Offset(centerX,mid))
                for(i in -1..1)for(j in 0..1)
                    drawCircle(Color(colors.onAccent),2.7.dp.toPx(),Offset(centerX+(j*10-5).dp.toPx(),mid+(i*9).dp.toPx()))
            }
        }
    }
}
