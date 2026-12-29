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

internal enum class Rail(val title:String,val w:Int,val h:Int) {
    Left("左侧栏",648,984), Right("右侧栏",648,984), Top("顶部栏",1352,448);
    val id get()="Rail$name"
    val tag get()="rail-$name"
}
internal const val BAR=80
internal const val LIMIT=6
internal data class Card(val key:String,val title:String,val w:Int,val h:Int,val source:Source?=null) {
    val ratio get()=h.toFloat()/w
}
internal fun IsletsApp.cards() = Island.entries.map { Card(it.name,it.title,it.w,it.h) } +
    external.sources.filter { it.key in external.linked }.map { Card(it.key,it.name,it.width+28,it.height+81,it) }

internal data class Tile(val key:String,val x:Float,val y:Float,val width:Float) {
    fun height(c:Card)=width*c.ratio
    fun fit(r:Rail,c:Card):Tile {
        val maxW=min(r.w-16f,(r.h-16f)/c.ratio)
        val size=width.coerceIn(min(160f,maxW),maxW)
        return copy(x=x.coerceIn(8f,max(8f,r.w-8f-size)),
            y=y.coerceIn(8f,max(8f,r.h-8f-size*c.ratio)),width=size)
    }
    fun resize(r:Rail,c:Card,w:Float):Tile {
        val cap=min(r.w-8-x,(r.h-8-y)/c.ratio)
        return copy(width=w.coerceAtMost(cap)).fit(r,c)
    }
    fun scaled(r:Rail,c:Card,f:Float):Tile {
        val size=copy(width=width*f).fit(r,c).width
        return copy(x=x+(width-size)/2,y=y+(width-size)*c.ratio/2,width=size).fit(r,c)
    }
}

// Select a row/column arrangement with the largest common scale, preserving aspect ratios.
internal fun arrange(r:Rail,cards:List<Card>):List<Tile> {
    if(cards.isEmpty()) return emptyList()
    val gap=14f
    var best=-1f
    var result=emptyList<Tile>()
    val horizontal=r==Rail.Top
    val outer=if(horizontal)r.h else r.w
    val along=if(horizontal)r.w else r.h
    for(n in 1..cards.size) {
        val across=(outer-gap*(n+1))/n
        val lines=List(n){ j->cards.filterIndexed { index,_->index%n==j } }
        fun aspect(c:Card)=if(horizontal)1f/c.ratio else c.ratio
        val breadth=lines.minOf { line->
            min(across,(along-gap*(line.size+1))/line.sumOf{aspect(it).toDouble()}.toFloat())
        }
        if(breadth<=best) continue
        val tiles=mutableListOf<Tile>()
        for((j,line) in lines.withIndex()) {
            var pos=gap
            val start=gap+j*(across+gap)+(across-breadth)/2
            for(c in line) {
                val length=breadth*aspect(c)
                val t=if(horizontal) Tile(c.key,pos,start,length) else Tile(c.key,start,pos,breadth)
                tiles.add(t.fit(r,c))
                pos+=length+gap
            }
        }
        best=breadth
        result=cards.map { c->tiles.first { it.key==c.key } }
    }
    return result
}

internal fun appendTile(r:Rail,tiles:List<Tile>,c:Card,all:Map<String,Card>):List<Tile>? {
    val boxes=tiles.mapNotNull { t-> all[t.key]?.let { t to t.height(it) } }
    val xs=listOf(14f)+boxes.map { it.first.x+it.first.width+14f }
    val ys=listOf(14f)+boxes.map { it.first.y+it.second+14f }
    for(w in listOf(c.w.toFloat(),480f,396f,312f,240f,180f).distinct().sortedDescending()) {
        for(y in ys.sorted()) for(x in xs.sorted()) {
            val t=Tile(c.key,x,y,w)
            if(t.fit(r,c)!=t) continue
            if(boxes.none { (a,h)->x<a.x+a.width+8 && x+w+8>a.x && y<a.y+h+8 && y+t.height(c)+8>a.y })
                return tiles+t
        }
    }
    return null
}

internal class Groups(private val app:IsletsApp,storage:String="groups") {
    private val prefs=app.getSharedPreferences(storage,Context.MODE_PRIVATE)
    var enabled by mutableStateOf(prefs.getBoolean("mode",false))
        private set
    private var initialized=prefs.getBoolean("initialized",false)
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
            val json=runCatching { JSONArray(prefs.getString(r.name,"[]")) }.getOrDefault(JSONArray())
            layouts[r]=buildList {
                for(i in 0 until json.length()) {
                    val o=json.optJSONObject(i)?:continue
                    val t=Tile(o.optString("key"),o.optDouble("x").toFloat(),o.optDouble("y").toFloat(),o.optDouble("w").toFloat())
                    if(t.key.isNotBlank() && t.width.isFinite() && t.x.isFinite() && t.y.isFinite() &&
                        size<LIMIT && used.add(t.key)) add(t)
                }
            }
            shown[r]=prefs.getBoolean("show"+r.name,false)
        }
    }
    fun tiles(r:Rail)=layouts[r].orEmpty()
    fun owner(k:String)=Rail.entries.firstOrNull { r->tiles(r).any { it.key==k } }
    fun visible(r:Rail)=shown[r]==true
    fun active(k:String)=enabled && owner(k)?.let { running[it]==true && visible(it) }==true
    fun save(r:Rail,list:List<Tile>) {
        layouts[r]=list
        val data=JSONArray()
        list.forEach { data.put(JSONObject().put("key",it.key).put("x",it.x).put("y",it.y).put("w",it.width)) }
        prefs.edit().putString(r.name,data.toString()).apply()
    }
    private fun mark(r:Rail,on:Boolean) {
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
    fun toggle(nav:SpatialNavigator,r:Rail) {
        note=""
        if(visible(r)) close(nav,r) else open(nav,r)
    }
    fun remove(k:String,nav:SpatialNavigator?=null) {
        val r=owner(k)?:return
        save(r,tiles(r).filterNot { it.key==k })
        if(tiles(r).isEmpty()) {
            if(enabled && nav!=null)close(nav,r)
            else { mark(r,false); live[r]?.finish() }
        }
    }
    fun assign(nav:SpatialNavigator,k:String,r:Rail) {
        val all=app.cards().associateBy { it.key }
        val card=all[k]?:return
        note=""
        if(owner(k)==r) { remove(k,nav); return }
        if(tiles(r).size>=LIMIT) { note="每组最多 6 个，请先移出一个";return }
        val prior=tiles(r)
        val next=appendTile(r,prior,card,all)?:run {
            note="空间不足，已自动排列"+r.title
            arrange(r,prior.mapNotNull { all[it.key] }+card)
        }
        remove(k,nav)
        save(r,next)
        if(!visible(r))open(nav,r)
    }
    fun orderedCards()=app.cards().sortedBy { c->
        if(app.selected.any { it.name==c.key } || c.key in app.external.opened)0 else 1
    }
    fun addSource(nav:SpatialNavigator,s:Source) {
        if(owner(s.key)!=null)return
        val r=Rail.entries.minBy { tiles(it).size }
        assign(nav,s.key,r)
    }
    fun initialize() {
        if(initialized)return
        val all=app.cards().associateBy { it.key }
        val keys=app.selected.map { it.name }+app.external.opened
        val chosen=keys.mapNotNull { all[it] }
        val lists=Rail.entries.associateWith { mutableListOf<Card>() }
        for(c in chosen.sortedBy { when(it.key) { "Gold"->0;"Bitcoin"->1;else->2 } }) {
            val preferred=if(c.key=="Gold" || c.key=="Bitcoin")Rail.Left else Rail.Right
            val dest=if(lists.getValue(preferred).size<3) preferred else
                Rail.entries.filter { lists.getValue(it).size<LIMIT }.minByOrNull { lists.getValue(it).size }?:break
            lists.getValue(dest).add(c)
        }
        for((r,cards) in lists) { save(r,arrange(r,cards));mark(r,cards.isNotEmpty()) }
        initialized=true
        prefs.edit().putBoolean("initialized",true).apply()
    }
    fun switch(nav:SpatialNavigator) {
        if(switching || !app.restored)return
        switching=true
        app.scope.launch {
            try {
                note=""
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
abstract class GroupActivity internal constructor(internal val rail:Rail):SpatialLaunchActivity() {
    private val groups get()=(application as IsletsApp).groups
    override fun onStart() { super.onStart();groups.start(this) }
    override fun onStop() { groups.stop(this);super.onStop() }
    override fun onDestroy() { super.onDestroy();groups.stop(this) }
}
class LeftRailActivity:GroupActivity(Rail.Left)
class RightRailActivity:GroupActivity(Rail.Right)
class TopRailActivity:GroupActivity(Rail.Top)
