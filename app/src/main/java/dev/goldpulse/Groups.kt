package dev.goldpulse

import android.content.Context
import kotlinx.coroutines.launch
import android.util.Log
import androidx.compose.runtime.*
import com.pico.spatial.ui.platform.containers.SpatialNavigator
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

internal enum class BoardSize(val w:Int,val h:Int) {
    Tall(648,984), Wide(1352,448), Single(648,500), Quad(1060,804),
    Landscape(1488,748), Portrait(988,1120), Stack(648,1570), Strip(1860,448)
}
internal enum class Rail(val title:String,val initial:BoardSize) {
    Left("左侧栏",BoardSize.Tall), Right("右侧栏",BoardSize.Tall), Top("顶部栏",BoardSize.Wide);
    val id get()="Rail$name"
    val tag get()="rail-$name"
}
internal const val BAR=80
internal const val LIMIT=6
internal data class Card(val key:String,val title:String,val w:Int,val h:Int,val source:Source?=null) {
    val ratio get()=h.toFloat()/w
}
internal fun IsletsApp.cards() = Island.entries.map { Card(it.name,it.title,it.w,it.h) } +
    external.sources.filter { it.key in external.linked }.map { Card(it.key,it.name,it.width+28,it.height+81,it) } +
    widgets.filter { it.panel }.map { Card(it.key,it.title,WW,WH) }

internal data class Tile(val key:String,val x:Float,val y:Float,val width:Float) {
    fun height(c:Card)=width*c.ratio
    fun fit(r:BoardSize,c:Card):Tile {
        val maxW=min(r.w-16f,(r.h-16f)/c.ratio)
        val size=width.coerceIn(min(160f,maxW),maxW)
        return copy(x=x.coerceIn(8f,max(8f,r.w-8f-size)),
            y=y.coerceIn(8f,max(8f,r.h-8f-size*c.ratio)),width=size)
    }
    fun resize(r:BoardSize,c:Card,w:Float):Tile {
        val cap=min(r.w-8-x,(r.h-8-y)/c.ratio)
        return copy(width=w.coerceAtMost(cap)).fit(r,c)
    }
    fun scaled(r:BoardSize,c:Card,f:Float):Tile {
        val size=copy(width=width*f).fit(r,c).width
        return copy(x=x+(width-size)/2,y=y+(width-size)*c.ratio/2,width=size).fit(r,c)
    }
}

// A template describes the slots. Pixel positions and drawing order are independent.
internal data class Grid(val rows:Int,val cols:Int) {
    val code get()="${rows}x$cols"
    val label get()="$rows × $cols"
    val capacity get()=rows*cols
    val board get()=when {
        rows==1 && cols==1->BoardSize.Single
        rows==1->if(cols<=3)BoardSize.Wide else BoardSize.Strip
        cols==1->if(rows<=3)BoardSize.Tall else BoardSize.Stack
        rows==2 && cols==2->BoardSize.Quad
        rows==2->BoardSize.Landscape
        else->BoardSize.Portrait
    }
}

internal fun templates(count:Int):List<Grid> {
    if(count<2)return listOf(Grid(1,1))
    return buildList {
        add(Grid(1,count))
        if(count in 3..4)add(Grid(2,2))
        if(count in 5..6){add(Grid(2,3));add(Grid(3,2))}
        add(Grid(count,1))
    }
}
internal fun defaultGrid(count:Int,rail:Rail):Grid = when(count) {
    0,1->Grid(1,1)
    2->if(rail==Rail.Top)Grid(1,2) else Grid(2,1)
    3,4->Grid(2,2)
    else->if(rail==Rail.Top)Grid(2,3) else Grid(3,2)
}
internal data class Plan(val grid:Grid,val slots:List<String>) {
    val keys get()=slots.filter { it.isNotEmpty() }
    fun swap(i:Int,j:Int):Plan {
        val order=slots.toMutableList()
        order[i]=slots[j]; order[j]=slots[i]
        return copy(slots=order)
    }
    fun add(key:String,rail:Rail):Plan {
        val space=slots.indexOf("")
        if(space>=0)return copy(slots=slots.mapIndexed { i,s->if(i==space)key else s })
        val n=keys.size+1
        val next=when {
            slots.size==1->defaultGrid(n,rail)
            grid.rows==1->Grid(1,n)
            grid.cols==1->Grid(n,1)
            else->defaultGrid(n,rail)
        }
        return planFor(next,keys+key)
    }
    fun without(key:String,rail:Rail):Plan {
        val rest=keys-key
        if(grid in templates(rest.size))return copy(slots=slots.map { if(it==key)"" else it })
        val next=when {
            rest.size<=1->Grid(1,1)
            grid.rows==1->Grid(1,rest.size)
            grid.cols==1->Grid(rest.size,1)
            else->defaultGrid(rest.size,rail)
        }
        return planFor(next,rest)
    }
}
internal fun planFor(grid:Grid,order:List<String>)=Plan(grid,List(grid.capacity) { order.getOrNull(it).orEmpty() })

internal fun pack(plan:Plan,all:Map<String,Card>):List<Tile> {
    val g=plan.grid
    val dim=g.board
    val gap=14f
    val cards=plan.keys.map { all.getValue(it) }
    if(cards.isEmpty())return emptyList()
    // One-dimensional layouts share the same height or width to avoid excessive gaps.
    if(g.rows==1 || g.cols==1) {
        val horizontal=g.rows==1
        val room=(if(horizontal)dim.w else dim.h)-gap*(cards.size+1)
        var lo=0f
        var hi=(if(horizontal)dim.h else dim.w)-2*gap
        fun width(c:Card,b:Float)=max(160f,if(horizontal)b/c.ratio else b)
        fun length(c:Card,b:Float)=width(c,b)*(if(horizontal)1f else c.ratio)
        repeat(22) {
            val mid=(lo+hi)*.5f
            if(cards.sumOf { length(it,mid).toDouble() }<=room)lo=mid else hi=mid
        }
        var pos=gap+(room-cards.sumOf { length(it,lo).toDouble() }.toFloat())*.5f
        return cards.map { c->
            val w=width(c,lo)
            val t=if(horizontal)Tile(c.key,pos,(dim.h-w*c.ratio)*.5f,w)
                else Tile(c.key,(dim.w-w)*.5f,pos,w)
            pos+=length(c,lo)+gap
            t.fit(dim,c)
        }
    }
    // Empty cells participate in sizing. Never stretch a card or centre a partial row.
    val cw=(dim.w-gap*(g.cols+1))/g.cols
    val ch=(dim.h-gap*(g.rows+1))/g.rows
    return plan.slots.mapIndexedNotNull { index,key->
        if(key.isEmpty())return@mapIndexedNotNull null
        val card=all.getValue(key)
        val w=min(cw,ch/card.ratio)
        val x=gap+(index%g.cols)*(cw+gap)+(cw-w)/2
        val y=gap+(index/g.cols)*(ch+gap)+(ch-w*card.ratio)/2
        Tile(key,x,y,w).fit(dim,card)
    }
}

internal class Groups(private val app:IsletsApp,storage:String="groups") {
    private val prefs=app.getSharedPreferences(storage,Context.MODE_PRIVATE)
    var enabled by mutableStateOf(prefs.getBoolean("mode",false))
        private set
    private var initialized=prefs.getBoolean("initialized",false)
    private val sizes=mutableStateMapOf<Rail,BoardSize>()
    fun size(r:Rail)=sizes[r]?:r.initial
    private val plans=mutableStateMapOf<Rail,Plan>()
    private val layouts=mutableStateMapOf<Rail,List<Tile>>()
    private val shown=mutableStateMapOf<Rail,Boolean>()
    private val live=mutableMapOf<Rail,GroupActivity>()
    private val running=mutableStateMapOf<Rail,Boolean>()
    var page by mutableIntStateOf(0)
    var note by mutableStateOf("")
    var switching by mutableStateOf(false)
    init {
        val used=mutableSetOf<String>()
        for(r in Rail.entries) {
            sizes[r]=BoardSize.entries.firstOrNull { it.name==prefs.getString("size/"+r.name,null) }?:r.initial
            layouts[r]=readTiles(r.name).filter { used.add(it.key) }
            readPlan("current/"+r.name,tiles(r))?.let { plans[r]=it }
            shown[r]=prefs.getBoolean("show"+r.name,false)
        }
    }
    fun tiles(r:Rail)=layouts[r].orEmpty()
    fun owner(k:String)=Rail.entries.firstOrNull { r->tiles(r).any { it.key==k } }
    fun visible(r:Rail)=shown[r]==true
    fun active(k:String)=enabled && owner(k)?.let { running[it]==true && visible(it) }==true
    private fun readTiles(name:String):List<Tile> {
        val json=runCatching { JSONArray(prefs.getString(name,"[]")) }.getOrDefault(JSONArray())
        val keys=mutableSetOf<String>()
        return buildList {
            for(i in 0 until json.length()) {
                val o=json.optJSONObject(i)?:continue
                val t=Tile(o.optString("key"),o.optDouble("x").toFloat(),o.optDouble("y").toFloat(),o.optDouble("w").toFloat())
                if(t.key in retiredWidgetKeys)continue
                if(t.key.isNotBlank() && t.width.isFinite() && t.x.isFinite() && t.y.isFinite() &&
                    size<LIMIT && keys.add(t.key)) add(t)
            }
        }
    }
    private fun encode(list:List<Tile>):String {
        val data=JSONArray()
        list.forEach { data.put(JSONObject().put("key",it.key).put("x",it.x).put("y",it.y).put("w",it.width)) }
        return data.toString()
    }
    fun save(r:Rail,list:List<Tile>) {
        layouts[r]=list
        prefs.edit().putString(r.name,encode(list)).apply()
    }
    private fun encodePlan(p:Plan)=JSONObject().put("rows",p.grid.rows)
        .put("cols",p.grid.cols).put("slots",JSONArray(p.slots)).toString()
    private fun readPlan(name:String,ts:List<Tile>):Plan?=runCatching {
        val raw=prefs.getString(name,null)?:return null
        val obj=JSONObject(raw)
        val grid=Grid(obj.getInt("rows"),obj.getInt("cols"))
        if(grid !in templates(ts.size))return null
        val a=obj.getJSONArray("slots")
        val p=Plan(grid,List(grid.capacity){ a.getString(it) })
        p.takeIf { it.keys.size==ts.size && it.keys.toSet()==ts.map { t->t.key }.toSet() }
    }.getOrNull()
    // A 3.2 / 3.3 install has positions and z-order, but no logical slots.
    fun plan(r:Rail):Plan {
        plans[r]?.let { return it }
        val old=tiles(r)
        val horizontal=size(r)==BoardSize.Wide
        val order=if(horizontal)old.sortedBy { it.x } else old.sortedBy { it.y }
        val grid=if(horizontal)templates(old.size).first() else templates(old.size).last()
        return planFor(grid,order.map { it.key })
    }
    private fun slot(r:Rail,g:Grid)="layout/"+r.name+"/"+g.code
    fun preview(r:Rail,g:Grid):Plan {
        val current=plan(r)
        if(current.grid==g)return current
        return readPlan(slot(r,g),tiles(r))?.takeIf { it.grid==g }?:planFor(g,current.keys)
    }
    internal fun install(r:Rail,next:Plan,dim:BoardSize,target:List<Tile>) {
        val old=plan(r)
        val ed=prefs.edit()
        if(old.keys.isNotEmpty()) {
            val key=slot(r,old.grid)
            ed.putString(key,encodePlan(old)).putString(key+"/tiles",encode(tiles(r))).putString(key+"/size",size(r).name)
        }
        // A visible empty window lives only for the current undo grace period.
        // Persist the empty state atomically, and persist visibility again on undo.
        if(visible(r))ed.putBoolean("show"+r.name,target.isNotEmpty())
        ed.putString("current/"+r.name,encodePlan(next)).putString("size/"+r.name,dim.name)
            .putString(r.name,encode(target)).apply()
        sizes[r]=dim
        plans[r]=next
        layouts[r]=target
        Log.i("Islets","Rail ${r.name} ${next.grid.code} count=${target.size}")
    }
    fun applyPlan(r:Rail,p:Plan,reset:Boolean=false):Boolean {
        val all=app.cards().associateBy { it.key }
        val old=plan(r)
        if(old.keys.toSet()!=p.keys.toSet() || p.keys.size!=old.keys.size || p.keys.any { it !in all }) {
            note="请先确认组件可用";return false
        }
        if(!reset && old==p)return true
        val key=slot(r,p.grid)
        if(!reset && old.grid!=p.grid) {
            val cache=readPlan(key,tiles(r))
            val legacy=cache==null && !prefs.contains(key) &&
                ((p.grid.rows==1 && size(r)==BoardSize.Tall) || (p.grid.cols==1 && size(r)==BoardSize.Wide))
            val saved=readTiles(if(legacy)"other/"+r.name else key+"/tiles")
            val dim=if(legacy) (if(p.grid.rows==1) BoardSize.Wide else BoardSize.Tall)
                else BoardSize.entries.firstOrNull { it.name==prefs.getString(key+"/size",null) }
            if(dim!=null && (cache==p || legacy && p.keys==old.keys) && saved.map { it.key }.toSet()==p.keys.toSet()) {
                install(r,p,dim,saved)
                return true
            }
        }
        install(r,p,p.grid.board,pack(p,all))
        return true
    }
    fun aligned(r:Rail,all:Map<String,Card>):List<Tile> {
        val p=plan(r)
        if(p.keys.any { it !in all })return tiles(r)
        return pack(p,all).map { it.fit(size(r),all.getValue(it.key)) }
    }
    internal fun updateMembers(r:Rail,p:Plan,all:Map<String,Card>) {
        val dim=p.grid.board
        val same=plan(r).grid==p.grid && size(r)==dim
        val previous=tiles(r).filter { it.key in p.keys }
        val fresh=if(p.keys.all { it in all })pack(p,all) else emptyList()
        val additions=fresh.filter { t->previous.none { it.key==t.key } }
        val preserve=same && additions.none { t->
            previous.any { a->
                val ac=all[a.key]?:return@any true
                t.x<a.x+a.width && t.x+t.width>a.x && t.y<a.y+a.height(ac) && t.y+t.height(all.getValue(t.key))>a.y
            }
        }
        if(preserve || fresh.isEmpty())install(r,p,if(fresh.isEmpty())size(r) else dim,previous+additions)
        else install(r,p,dim,fresh)
    }
    internal fun mark(r:Rail,on:Boolean) {
        shown[r]=on
        prefs.edit().putBoolean("show"+r.name,on).apply()
    }
    fun start(a:GroupActivity) { live[a.rail]=a;running[a.rail]=true }
    fun stop(a:GroupActivity) {
        if(live[a.rail]!==a)return
        running.remove(a.rail)
        if(a.isDestroyed || a.isFinishing || a.isChangingConfigurations) {
            live.remove(a.rail)
            if(a.isFinishing && enabled) mark(a.rail,false)
        }
    }
    fun open(nav:SpatialNavigator,r:Rail) {
        if(!enabled || tiles(r).isEmpty())return
        runCatching {
            if(!visible(r) || live[r]==null || live[r]?.isFinishing==true)
                nav.openWindowContainer(id=r.id,tag=r.tag)
            mark(r,true)
        }.onFailure { mark(r,false);note="打开失败，请重试";Log.w("Islets","Open group",it) }
    }
    private fun close(nav:SpatialNavigator,r:Rail,remember:Boolean=true) {
        if(visible(r)) runCatching { nav.closeWindowContainer(id=r.id,tag=r.tag) }
            .onFailure { live[r]?.finish() }
        if(remember) mark(r,false)
    }
    val actions=GroupActions(this,app)
    fun display(nav:SpatialNavigator,r:Rail,on:Boolean) {
        if(on)open(nav,r) else close(nav,r)
    }
    fun toggle(nav:SpatialNavigator,r:Rail) {
        note=""
        if(visible(r)) close(nav,r) else open(nav,r)
    }
    fun remove(k:String,nav:SpatialNavigator?=null) {
        val r=owner(k)?:return
        updateMembers(r,plan(r).without(k,r),app.cards().associateBy { it.key })
        if(tiles(r).isEmpty()) {
            if(enabled && nav!=null)close(nav,r)
            else { mark(r,false); live[r]?.finish() }
        }
    }
    fun assign(nav:SpatialNavigator,k:String,r:Rail,remove:Boolean=false) {
        val all=app.cards().associateBy { it.key }
        if(k !in all)return
        note=""
        val from=owner(k)
        if(remove) {
            if(from==r)actions.change(k,r,null) { rail,on->display(nav,rail,on) }
            return
        }
        if(from!=null) {
            if(from!=r)actions.change(k,from,r) { rail,on->display(nav,rail,on) }
            return
        }
        if(tiles(r).size>=LIMIT) { note="每组最多 6 个，请先移出一个";return }
        if(tiles(r).any { it.key !in all }) { note="请先确认组件可用";return }
        val next=plan(r).add(k,r)
        updateMembers(r,next,all)
        if(!visible(r))open(nav,r)
    }
    fun orderedCards()=app.cards().sortedBy { c->
        when {
            owner(c.key)!=null -> 0
            app.selected.any { it.name==c.key } || c.key in app.external.opened || c.key in app.workshop.opened -> 1
            c.key in app.workshop.favorites || c.source!=null -> 2
            else -> 3
        }
    }
    fun addSource(nav:SpatialNavigator,s:Source) {
        if(owner(s.key)!=null)return
        val r=Rail.entries.minBy { tiles(it).size }
        assign(nav,s.key,r)
    }
    fun initialize() {
        if(initialized)return
        val all=app.cards().associateBy { it.key }
        val keys=app.selected.map { it.name }+app.external.opened+app.workshop.opened
        val chosen=keys.mapNotNull { all[it] }
        val lists=Rail.entries.associateWith { mutableListOf<Card>() }
        for(c in chosen.sortedBy { when(it.key) { "Gold"->0;"Bitcoin"->1;else->2 } }) {
            val preferred=if(c.key=="Gold" || c.key=="Bitcoin")Rail.Left else Rail.Right
            val dest=if(lists.getValue(preferred).size<3) preferred else
                Rail.entries.filter { lists.getValue(it).size<LIMIT }.minByOrNull { lists.getValue(it).size }?:break
            lists.getValue(dest).add(c)
        }
        for((r,cards) in lists) {
            val p=planFor(defaultGrid(cards.size,r),cards.map { it.key })
            install(r,p,p.grid.board,pack(p,all))
            mark(r,cards.isNotEmpty())
        }
        initialized=true
        prefs.edit().putBoolean("initialized",true).apply()
    }
    var revision by mutableIntStateOf(0)
        private set

    fun snapshot(title:String):JSONObject {
        val snap=obj("name" to title,"group" to enabled)
        if(!enabled) {
            snap.put("keys",JSONArray(app.selected.map { it.name }+app.external.opened+app.workshop.opened))
            return snap
        }
        for(r in Rail.entries) {
            snap.put(r.name,obj("size" to size(r).name,"show" to visible(r),
                "plan" to JSONObject(encodePlan(plan(r))),"tiles" to JSONArray(encode(tiles(r)))))
        }
        return snap
    }

    private data class WorkspaceRail(val plan:Plan,val size:BoardSize,val tiles:List<Tile>,val show:Boolean)
    internal fun restoreGroupLayout(snap:JSONObject,onApplied:()->Unit={},showRail:(Rail,Boolean)->Unit):String {
        val all=app.cards().associateBy { it.key }
        val used=mutableSetOf<String>()
        val parts=Rail.entries.map { r->
            val o=snap.getJSONObject(r.name)
            val dim=BoardSize.valueOf(o.getString("size"))
            val p=o.getJSONObject("plan")
            val grid=Grid(p.getInt("rows"),p.getInt("cols"))
            val a=p.getJSONArray("slots")
            var order=Plan(grid,List(a.length()){a.getString(it)})
            if(order.keys.size>LIMIT || grid !in templates(order.keys.size) || grid.capacity!=a.length())return "布局不兼容"
            for(key in order.keys)if(key in retiredWidgetKeys)order=order.without(key,r)
            if(order.keys.any {it !in all || !used.add(it)})return "有组件未绑定或重复"
            val tiles=o.getJSONArray("tiles")
            val positions=(0 until tiles.length()).mapNotNull {
                val t=tiles.getJSONObject(it)
                val k=t.getString("key")
                if(k in retiredWidgetKeys)return@mapNotNull null
                if(k !in order.keys)return "布局数据不完整"
                Tile(k,t.getDouble("x").toFloat(),t.getDouble("y").toFloat(),t.getDouble("w").toFloat()).fit(dim,all.getValue(k))
            }
            if(positions.map{it.key}.sorted()!=order.keys.sorted())return "布局数据不完整"
            WorkspaceRail(order,dim,positions,o.getBoolean("show"))
        }
        for(r in Rail.entries) {
            val (order,dim,tiles,_)=parts[r.ordinal]
            install(r,order,dim,tiles)
        }
        actions.discard()
        revision++
        onApplied()
        for(r in Rail.entries) {
            val data=parts[r.ordinal]
            showRail(r,data.show && data.tiles.isNotEmpty())
        }
        return "已恢复组内布局"
    }

    // Restore only after the entire scene validates, including all bound external widgets.
    fun restoreSnapshot(nav:SpatialNavigator,snap:JSONObject,onApplied:()->Unit):String {
        if(switching || !app.restored)return "请等待窗口恢复"
        if(enabled!=snap.optBoolean("group"))return if(enabled)"请切回独立模式" else "请先进入分组模式"
        val all=app.cards().associateBy { it.key }
        if(!enabled) {
            val keys=snap.getJSONArray("keys")
            val desired=List(keys.length()){keys.getString(it)}.toSet()-retiredWidgetKeys+spec(25).key
            if(desired.any {it !in all})return "有组件未绑定，请检查"
            val active=app.selected.map {it.name}.toSet()+app.workshop.opened+app.external.opened
            switching=true
            app.scope.launch {
                try {
                    for(k in active-desired) {
                        val w=widgetsByKey[k]
                        if(w!=null)app.workshop.toggle(nav,w) else all[k]?.source?.let{app.external.close(nav,it)}
                    }
                    for(k in desired-active) {
                        kotlinx.coroutines.delay(320)
                        val w=widgetsByKey[k]
                        if(w!=null)app.workshop.toggle(nav,w) else all[k]?.source?.let{app.external.show(nav,it)}
                    }
                } finally {switching=false}
            }
            onApplied()
            return "正在切换工作区"
        }
        return restoreGroupLayout(snap,onApplied) { r,show->
            if(show)open(nav,r) else if(visible(r))close(nav,r)
        }
    }
    fun switch(nav:SpatialNavigator) {
        if(switching || !app.restored)return
        switching=true
        app.scope.launch {
            try {
                note=""
                actions.finish()
                if(!enabled)initialize()
                enabled=!enabled
                prefs.edit().putBoolean("mode",enabled).apply()
                if(enabled) {
                    app.parkSingles(nav)
                    app.external.park(nav)
                } else {
                    Rail.entries.forEach { close(nav,it,false) }
                }
                kotlinx.coroutines.delay(460)
                app.restoreWindows(nav)
            } finally { switching=false }
        }
    }
}
abstract class GroupActivity internal constructor(internal val rail:Rail):WidgetHostActivity() {
    private val groups get()=(application as IsletsApp).groups
    override fun onStart() { super.onStart();groups.start(this) }
    override fun onStop() { groups.stop(this);super.onStop() }
    override fun onDestroy() { super.onDestroy();groups.stop(this) }
}
class LeftRailActivity:GroupActivity(Rail.Left)
class RightRailActivity:GroupActivity(Rail.Right)
class TopRailActivity:GroupActivity(Rail.Top)
