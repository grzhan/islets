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
    Tall(648,984), Wide(1352,448)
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
    external.sources.filter { it.key in external.linked }.map { Card(it.key,it.name,it.width+28,it.height+81,it) }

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

// Select a row/column arrangement with the largest common scale, preserving aspect ratios.
internal fun arrange(r:BoardSize,cards:List<Card>):List<Tile> {
    if(cards.isEmpty()) return emptyList()
    val gap=14f
    var best=-1f
    var result=emptyList<Tile>()
    if(r==BoardSize.Wide) {
        // Even a mixed row of tall calendars and wide charts stays on a single line.
        val room=r.w-gap*(cards.size+1)
        var lo=0f
        var hi=r.h-gap*2
        repeat(22) {
            val mid=(lo+hi)*.5f
            val need=cards.sumOf { max(160f,mid/it.ratio).toDouble() }
            if(need<=room) lo=mid else hi=mid
        }
        val widths=cards.map { max(160f,lo/it.ratio) }
        var x=gap+(room-widths.sum())/2
        return cards.mapIndexed { index,c->
            val width=widths[index]
            val t=Tile(c.key,x,(r.h-width*c.ratio)*.5f,width)
            x+=width+gap
            t.fit(r,c)
        }
    }
    val outer=r.w
    val along=r.h
    for(n in 1..cards.size) {
        val across=(outer-gap*(n+1))/n
        val lines=List(n){ j->cards.filterIndexed { index,_->index%n==j } }
        fun aspect(c:Card)=c.ratio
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
                val t=Tile(c.key,start,pos,breadth)
                tiles.add(t.fit(r,c))
                pos+=length+gap
            }
        }
        best=breadth
        result=cards.map { c->tiles.first { it.key==c.key } }
    }
    return result
}

internal fun appendTile(r:BoardSize,tiles:List<Tile>,c:Card,all:Map<String,Card>):List<Tile>? {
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
    private val sizes=mutableStateMapOf<Rail,BoardSize>()
    fun size(r:Rail)=sizes[r]?:r.initial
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
    fun flip(r:Rail) {
        val old=tiles(r)
        val all=app.cards().associateBy { it.key }
        if(old.any { it.key !in all }) { note="组件加载中，请稍后再试";return }
        val next=if(size(r)==BoardSize.Wide)BoardSize.Tall else BoardSize.Wide
        val keys=old.map { it.key }.toSet()
        val saved=readTiles("other/"+r.name).filter { it.key in keys }
        // Spatial order matters here. The last touched widget is drawn last, not necessarily last in a row.
        val ordered=if(next==BoardSize.Wide)old.sortedWith(compareBy({it.y},{it.x}))
            else old.sortedWith(compareBy({it.x},{it.y}))
        val cards=ordered.map { all.getValue(it.key) }
        var restored=saved
        if(saved.isNotEmpty()) for(c in cards) {
            if(restored.any { it.key==c.key })continue
            restored=appendTile(next,restored,c,all)?:break
        }
        val target=if(restored.size==old.size)restored else arrange(next,cards)
        prefs.edit().putString("other/"+r.name,encode(old))
            .putString("size/"+r.name,next.name).putString(r.name,encode(target)).apply()
        sizes[r]=next
        layouts[r]=target
        note=""
        Log.i("Islets","Rail ${r.name} ${next.name} count=${target.size}")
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
        val mode=size(r)
        val lineup=prior.sortedBy { it.x }.mapNotNull { all[it.key] }
        val autoRow=mode==BoardSize.Wide && prior.sortedBy { it.x }==arrange(mode,lineup)
        val next=if(autoRow)arrange(mode,lineup+card) else appendTile(mode,prior,card,all)?:run {
            note="空间不足，已自动排列"+r.title
            arrange(mode,if(mode==BoardSize.Wide)lineup+card else prior.mapNotNull { all[it.key] }+card)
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
        for((r,cards) in lists) { save(r,arrange(size(r),cards));mark(r,cards.isNotEmpty()) }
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
