package dev.goldpulse

import android.app.Presentation
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.graphics.*
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.os.*
import android.view.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.*
import androidx.savedstate.*
import kotlinx.coroutines.*
import java.io.File

// Private QA-only board, fake provider and a separate preference file. No real
// launch, close, AppWidget bind, touch injection or media transport commands.
internal suspend fun railChecks(app:IsletsApp,dir:File) {
    check(app.packageName=="dev.goldpulse.qa")
    val log=File(dir,"railActions.txt").apply { writeText("") }
    fun passed(s:String)=log.appendText(s+"\n")
    val storage="quick-rail-checks"
    val prefs=app.getSharedPreferences(storage,0)
    check(prefs.edit().clear().putBoolean("mode",true).putBoolean("initialized",true).commit())
    val gs=Groups(app,storage)
    val left=Rail.Left
    val right=Rail.Right
    val top=Rail.Top
    val host=app.external
    // Wait for the real provider discovery kicked off by Application.onCreate
    // before replacing its in-memory lists with our isolated provider fixtures.
    withTimeout(12000) { while(!host.loaded)delay(30) }
    val oldSources=host.sources
    val oldLinked=host.linked
    val ready=app.restored
    app.restored=true
    val samples=List(8) { n->
        val provider=AppWidgetProviderInfo().apply { provider=ComponentName("qa.example","qa.example.Widget$n") }
        Source(provider,"日程示例 $n","测试",8,442,320,null)
    }
    val external=samples.last()
    host.sources=samples
    host.linked=samples.mapIndexed { i,s->s.key to i+1 }.toMap()
    val bound=host.linked
    val all=app.cards().associateBy { it.key }
    val demo=Workshop(app,true)
    val pad=mutableMapOf<String,Pad>()
    fun render(card:Card,theme:Palette):Art {
        if(card.key=="Clock")return Art(card.w,card.h,theme).apply {
            clockPanel(java.time.ZonedDateTime.now(),"上海",Dial.entries.first())
        }
        val sample=pad.getOrPut(card.key) { Pad(demo,widgetsByKey.getValue(card.key)).apply { example() } }
        return Face(sample,System.currentTimeMillis(),theme).render()
    }
    fun seed(r:Rail,keys:List<String>,show:Boolean=true) {
        val p=planFor(defaultGrid(keys.size,r),keys)
        gs.install(r,p,p.grid.board,pack(p,all))
        gs.mark(r,show)
    }
    fun states(g:Groups=gs)=Rail.entries.associateWith(g::state)
    val display:DisplayRail={ rail,on->gs.mark(rail,on) }
    val keys=listOf("w1","w26","w2","w11")
    val defaultLeft=planFor(Grid(2,2),keys)
    val original=pack(defaultLeft,all).toMutableList()
    original[0]=original[0].copy(x=32.5f,y=40.25f,width=457f)
    gs.install(left,defaultLeft,BoardSize.Quad,original)
    gs.mark(left,true)
    seed(right,listOf("w19"),false)
    seed(top,listOf("w3","w4","w5","w6","w7","w8"))
    val expected=states()
    val actions=gs.actions
    val owner=SceneLifecycle()
    val reader=ImageReader.newInstance(1664,1664,PixelFormat.RGBA_8888,3)
    val screen=checkNotNull(app.getSystemService(DisplayManager::class.java).createVirtualDisplay(
        "Private group action checks",1664,1664,240,reader.surface,DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY))
    val presentation=Presentation(app,screen.display,android.R.style.Theme_Material_NoActionBar_Fullscreen)
    val content=ComposeView(presentation.context)
    val root=checkNotNull(presentation.window).decorView
    val scale=presentation.context.resources.displayMetrics.density
    var theme by mutableStateOf(Palette.Light)
    var standalone by mutableStateOf(false)
    var underlying=0
    var detail=""
    val faces=mutableMapOf<String,Art>()
    var frames=0
    fun picture(name:String) {
        val w=(gs.size(left).w*scale).toInt()
        val h=((gs.size(left).h+BAR)*scale).toInt()
        check(root.width>=w && root.height>=h)
        val out=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
        try {
            root.draw(Canvas(out))
            val pixels=mutableSetOf<Int>()
            for(i in 0 until w step 13)for(j in 0 until h step 11)pixels+=out.getPixel(i,j)
            check(pixels.size>36) { "No drawing $name" }
            File(dir,"$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG,100,it) }
        } finally { out.recycle() }
    }
    suspend fun tap(x:Float,y:Float,cancel:Boolean=false) {
        val start=SystemClock.uptimeMillis()
        fun send(action:Int) {
            val event=MotionEvent.obtain(start,SystemClock.uptimeMillis(),action,x*scale,y*scale,0)
            event.source=InputDevice.SOURCE_TOUCHSCREEN
            try { root.dispatchTouchEvent(event) } finally { event.recycle() }
        }
        send(MotionEvent.ACTION_DOWN);delay(55)
        send(if(cancel)MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP)
        delay(210)
    }
    suspend fun button(key:String) {
        val change=actions.recent()
        val a=barArt(theme,left,false,gs.tiles(left).size,false,gs.size(left),gs.plan(left).grid,change)
        val h=a.targets.single { it.key==key }
        tap(h.x+h.w*.5f,h.y+h.h*.5f)
        a.bmp.recycle()
    }
    suspend fun open(key:String):androidx.compose.ui.geometry.Offset {
        val t=gs.tiles(left).single { it.key==key }
        val c=all.getValue(key)
        val h=if(c.source==null)faces.getValue(key).targets.single { it.key=="hub" }
            else Hit("hub","",c.w-62,6,56,56)
        tap(t.x+(h.x+h.w*.5f)*t.width/c.w,t.y+BAR+(h.y+h.h*.5f)*t.width/c.w)
        return menuPosition(gs.size(left),t,c,h)
    }
    try {
        check(gs.enabled && states(Groups(app,storage))==expected)
        check(!actions.change("w1",left,top,display)) // full
        check(!actions.change("w1",right,left,display)) // stale source
        check(!actions.change("w1",left,right) { _,_-> }) // failed open
        check(states()==expected)
        gs.note=""
        val local=app.workshop
        val initial=app.selected
        val opens=local.opened
        for(c in all.values) {
            local.filter(-4,"stale-query")
            local.search=true
            app.focusCard(c)
            if(c.source==null) {
                check(local.browsing && !local.search && !host.androidPage && spec(local.detail).key==c.key)
                check(local.collect().drop(local.page*6).take(6).any { it.key==c.key })
            } else check(!local.browsing && host.androidPage && host.onlyLinked &&
                host.catalogItems().drop(host.index*6).take(6).any { it.key==c.key })
        }
        app.focusCard(all.getValue(external.key))
        check(host.index==1 && host.focused==external.key)
        passed("PASS detail + back page for ${all.size} cards, full / stale / failed destination rollback")
        for(n in 1..LIMIT)for(grid in templates(n)) {
            val p=planFor(grid,keys.plus(listOf("w19","Clock")).take(n))
            for(t in pack(p,all)) {
                val c=all.getValue(t.key)
                val off=menuPosition(grid.board,t,c,Hit("hub","",c.w-64,5,56,56))
                check(off.x>=0 && off.y>=BAR && off.x+410<=grid.board.w && off.y+350<=grid.board.h+BAR)
            }
        }
        val testCard=all.getValue("w1")
        val gridHit=Hit("hub","",416,5,56,56)
        val menu=actionMenu(theme,testCard,left,listOf(RailChoice(right,2,true),RailChoice(top,1,true)))
        val moves=menu.targets.filter { it.key in setOf("remove",right.id,top.id) }
        check(moves.size==3)
        for(dim in BoardSize.entries)for(width in listOf(160f,245f,480f)) {
            for(x in 8..dim.w step 57)for(y in 8..dim.h step 49) {
                val t=Tile("w1",x.toFloat(),y.toFloat(),width).fit(dim,testCard)
                val off=menuPosition(dim,t,testCard,gridHit)
                val px=t.x+444*t.width/WW-off.x
                val py=BAR+t.y+33*t.width/WW-off.y
                check(moves.none { px>=it.x && px<it.x+it.w && py>=it.y && py<it.y+it.h })
                check(off.x>=0 && off.y>=0 && off.x+menu.w<=dim.w && off.y+menu.h<=dim.h+BAR)
            }
        }
        passed("PASS every template (1–6 members) and repeat-pinch safety in all board sizes")
        root.setViewTreeLifecycleOwner(owner)
        root.setViewTreeSavedStateRegistryOwner(owner)
        owner.lifecycle.currentState=Lifecycle.State.RESUMED
        reader.setOnImageAvailableListener({ r->r.acquireLatestImage()?.use { frames++ } },Handler(Looper.getMainLooper()))
        content.setContent {
            Box(Modifier.fillMaxSize()) {
                if(standalone)CanvasPanel(faces.getValue("w1"),Modifier,"单独组件") { if(it=="hub")underlying++ }
                else BoardContent(app,left,Modifier,display,{ detail=it.key;app.focusCard(it) },gs,theme) { card->
                    if(card.source!=null) {
                        AndroidPanel(app,0,card.source,Modifier,card.w,card.h)
                        // Exercise AndroidView pointer interop where a RemoteViews provider would draw.
                        androidx.compose.ui.viewinterop.AndroidView(factory={ ctx->
                            android.widget.TextView(ctx).apply {
                                text="    09:30    每周计划";textSize=21f
                                setTextColor(android.graphics.Color.DKGRAY)
                                setBackgroundColor(android.graphics.Color.WHITE)
                                setOnClickListener { underlying++ }
                            }
                        },modifier=Modifier.offset(14.dp,67.dp).size(card.source.width.dp,card.source.height.dp))
                    }
                    else {
                        val art=remember(card,theme) { render(card,theme).also { faces[card.key]=it } }
                        CanvasPanel(art,Modifier,card.title) { underlying++ }
                    }
                }
            }
        }
        presentation.setContentView(content,ViewGroup.LayoutParams(-1,-1))
        presentation.show()
        delay(690)
        passed("Board ${root.width}x${root.height} scale=$scale")
        picture("railBoard")
        var pos=open("w1")
        check(underlying==0)
        picture("railActions")
        tap(pos.x+316,pos.y+239) // full target must not dismiss or move
        tap(pos.x+172,pos.y+120,true) // cancelled press
        check(states()==expected && underlying==0)
        tap(pos.x+151,pos.y+311)
        check(detail=="w1" && local.detail==1 && states()==expected)
        fun screenshot(name:String,art:Art) {
            val out=art.picture?.let { p->
                Bitmap.createBitmap(art.w*2,art.h*2,Bitmap.Config.ARGB_8888).apply {
                    Canvas(this).apply { scale(2f,2f);drawPicture(p) }
                }
            }?:art.bmp
            File(dir,"$name.png").outputStream().use { out.compress(Bitmap.CompressFormat.PNG,100,it) }
            out.recycle()
        }
        val info=libraryArt(local,theme,gs)
        check(info.targets.single { it.label=="移出" }.key=="remove/0")
        check(info.targets.none { it.key=="assign/2" })
        screenshot("railDetail",info)
        val hub=groupArt(app,gs,true,theme)
        check(hub.targets.any { it.key=="remove/RailLeftw1" && it.label=="移出" })
        check(hub.targets.none { it.key=="RailTopw1" })
        screenshot("railHub",hub)
        passed("PASS scaled grid, disabled option, cancel, detail and explicit hub removal")
        open("w1")
        tap(212f,772f)
        check(underlying==0 && states()==expected)
        pos=open("w1")
        tap(pos.x+116,pos.y+124)
        check(gs.owner("w1")==null && gs.plan(left).slots.first().isEmpty() && gs.tiles(left)==original.drop(1))
        check(states(Groups(app,storage))==states())
        picture("railRemoved")
        val undoInfo=libraryArt(local,theme,gs)
        check(undoInfo.targets.any { it.key=="undoChange" })
        screenshot("railDetailUndo",undoInfo)
        val old=checkNotNull(actions.recent())
        check(old.card.key=="w1" && old.to==null)
        button("undoChange")
        check(states()==expected && states(Groups(app,storage))==expected && !actions.undo(old,display))
        passed("PASS outside tap absorbed, 2-tap removal, serialized hole, precise undo and stale undo rejection")
        theme=Palette.Dark
        delay(285)
        pos=open("w26")
        picture("railDark")
        tap(pos.x+100,pos.y+236)
        check(gs.owner("w26")==right && gs.visible(right) && gs.tiles(right).size==2)
        check(states(Groups(app,storage))==states())
        button("undoChange")
        check(states()==expected && states(Groups(app,storage))==expected)
        passed("PASS transfer into closed rail, undo both layouts and visibility")
        button("edit")
        picture("railEditing")
        val selected=gs.tiles(left).last()
        tap(selected.x+selected.width-52f,selected.y+BAR+30f)
        check(gs.owner(selected.key)==null)
        tap(452f,40f)
        check(states()==expected)
        tap(gs.size(left).w-74f,40f)
        passed("PASS edit badge removes selected card, edit undo, finish")
        seed(left,listOf("Clock"))
        delay(275)
        val single=states()
        pos=open("Clock")
        tap(pos.x+140,pos.y+116)
        check(gs.tiles(left).isEmpty() && !Groups(app,storage).visible(left))
        picture("railEmpty")
        tap(428f,353f)
        check(states()==single)
        passed("PASS last card empty state and exact recovery")
        theme=Palette.Light
        seed(left,listOf(external.key))
        delay(270)
        val linked=states()
        pos=open(external.key)
        picture("railAndroid")
        tap(pos.x+120,pos.y+316)
        check(detail==external.key && host.index==1 && host.onlyLinked && host.toRemove==null && host.focused==external.key)
        screenshot("railCatalog",catalog(app))
        open(external.key)
        tap(107f,320f)
        check(underlying==0) { "outside leaked into AndroidView" }
        pos=open(external.key)
        tap(pos.x+120,pos.y+124)
        check(gs.owner(external.key)==null && host.linked==bound && underlying==0)
        tap(428f,353f)
        check(states()==linked && host.linked==bound)
        passed("PASS external shortcut, focus linked page, remove / undo without unbinding")
        standalone=true
        delay(270)
        tap(444f,33f)
        check(underlying==1 && detail==external.key)
        check(app.selected==initial && local.opened==opens)
        passed("PASS standalone grid still reaches its original handler")
        seed(left,keys)
        check(actions.change("w1",left,right,display))
        val beforeOtherEdit=checkNotNull(actions.recent())
        gs.save(right,gs.tiles(right).reversed())
        check(actions.recent()==null && !actions.undo(beforeOtherEdit,display))
        check(gs.owner("w1")==right)
        check(actions.change("w26",left,null,display))
        val prior=checkNotNull(actions.recent())
        check(actions.change("w2",left,null,display))
        check(!actions.undo(prior,display))
        check(actions.change("w11",left,null,display))
        check(gs.visible(left))
        check(actions.change("w1",right,left,display))
        check(gs.visible(left) && gs.owner("w1")==left)
        check(actions.undo(checkNotNull(actions.recent()),display))
        check(!gs.visible(left) && gs.owner("w1")==right)
        check(actions.change("w1",right,left,display))
        actions.finish()
        check(gs.visible(left))
        check(actions.change("w1",left,null,display))
        check(gs.visible(left) && gs.tiles(left).isEmpty())
        actions.finish()
        check(!gs.visible(left) && actions.recent()==null)
        passed("PASS intervening edits block undo, consecutive removals, reusing and closing an empty group")
        seed(left,listOf("w1"))
        check(actions.change("w1",left,null,display))
        delay(GROUP_UNDO_MS+240)
        check(!gs.visible(left) && actions.recent()==null && gs.tiles(left).isEmpty())
        passed("PASS timeout closes only an empty group, frames=$frames")
    } finally {
        actions.discard()
        reader.setOnImageAvailableListener(null,null)
        presentation.dismiss()
        content.disposeComposition()
        owner.lifecycle.currentState=Lifecycle.State.DESTROYED
        reader.close()
        screen.release()
        pad.values.forEach { it.close() }
        host.sources=oldSources
        host.linked=oldLinked
        app.restored=ready
        app.deleteSharedPreferences(storage)
    }
}
