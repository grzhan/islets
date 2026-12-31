package dev.goldpulse

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.*
import com.pico.spatial.ui.platform.containers.SpatialNavigator
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.lang.ref.WeakReference

// Copy on write so every window sees a single coherent version of a record.
internal class Record(private val prefs:SharedPreferences?=null,private val key:String="") {
    private var data by mutableStateOf(runCatching { JSONObject(prefs?.getString(key,"{}")?:"{}") }.getOrDefault(JSONObject()))
    fun sub(k:String):JSONObject?=data.optJSONObject(k)
    fun s(k:String,d:String="")=data.optString(k,d)
    fun n(k:String,d:Int=0)=data.optInt(k,d)
    fun l(k:String,d:Long=0L)=data.optLong(k,d)
    fun f(k:String,d:Double=0.0)=data.optDouble(k,d)
    fun b(k:String,d:Boolean=false)=data.optBoolean(k,d)
    fun count(k:String="rows")=data.optJSONArray(k)?.length()?:0
    fun strings(k:String):List<String> {
        val a=data.optJSONArray(k)?:return emptyList()
        return List(a.length()){ a.optString(it) }
    }
    fun rows(k:String="rows"):List<JSONObject> {
        val a=data.optJSONArray(k)?:return emptyList()
        return List(a.length()){ a.optJSONObject(it)?:JSONObject() }
    }
    fun set(vararg entries:Pair<String,Any?>) = write(null,entries)
    // A widget and the shared home can advance in the same preferences edit.
    fun setIn(editor:SharedPreferences.Editor?,vararg entries:Pair<String,Any?>) = write(editor,entries)
    private fun write(editor:SharedPreferences.Editor?,entries:Array<out Pair<String,Any?>>) {
        val next=JSONObject(data.toString())
        for((k,v) in entries)when(v) {
            null->next.remove(k)
            is List<*>->next.put(k,JSONArray(v))
            else->next.put(k,v)
        }
        data=next
        if(editor!=null && prefs!=null)editor.putString(key,next.toString())
        else prefs?.edit()?.putString(key,next.toString())?.apply()
    }
    fun toggle(k:String)=set(k to !b(k))
    fun add(k:String,delta:Int=1)=set(k to n(k)+delta)
    fun cycle(k:String,count:Int,delta:Int=1)=set(k to Math.floorMod(n(k)+delta,count))
    fun save(rows:List<JSONObject>,k:String="rows")=set(k to rows)
}
internal fun obj(vararg fields:Pair<String,Any?>)=JSONObject().apply { for((k,v) in fields)put(k,v) }
internal fun JSONObject.changed(vararg fields:Pair<String,Any?>)=JSONObject(toString()).apply { for((k,v) in fields)put(k,v) }
internal fun <T> List<T>.replacing(i:Int,v:T)=mapIndexed { j,t-> if(i==j)v else t }
internal fun <T> List<T>.removed(i:Int)=filterIndexed { j,_->j!=i }

internal class Workshop(val app:IsletsApp,val sandbox:Boolean=false,val wallTime:()->Long=System::currentTimeMillis) {
    private val prefs=if(sandbox)null else app.getSharedPreferences("workshop",0)
    private val records=mutableMapOf<Int,Record>()
    fun record(id:Int)=records.getOrPut(id){ Record(prefs,"w$id") }
    val memory=Record(prefs,"library")
    val home by lazy { HomeBook(prefs,record(82),record(109)) }
    val newsPreferences by lazy { Record(prefs,"newsPreferences") }
    // A workspace can move its own switcher into another window. Keep undo across that move.
    val previousSpaces=mutableMapOf<Boolean,JSONObject>()
    var activeChime:Pad?=null
    val pc by lazy { PcLink(this) }
    val songs by lazy {
        val settings=record(26)
        SongShelf { settings.b("automaticLyrics",true) }
    }
    var opened by mutableStateOf(memory.strings("open").mapNotNull(widgetsByKey::get).filter { it.panel }.map{it.key}.toSet())
        private set
    var favorites by mutableStateOf(memory.strings("favorites").filter { it in widgetsByKey }.toSet())
        private set
    var browsing by mutableStateOf(false)
    var shelf by mutableIntStateOf(-1)
    var page by mutableIntStateOf(0)
    var query by mutableStateOf("")
    var detail by mutableIntStateOf(0)
    var message by mutableStateOf("")
    var search by mutableStateOf(false)
    private val live=mutableMapOf<Int,WeakReference<WorkshopActivity>>()
    private val running=mutableStateMapOf<Int,Boolean>()
    private val pending=mutableMapOf<Int,Job>()
    fun active(w:WidgetSpec)=if(app.groups.enabled)app.groups.active(w.key) else running[w.id]==true
    private fun rememberOpen(key:String,on:Boolean) {
        val next=if(on)opened+key else opened-key
        if(next==opened)return
        opened=next
        memory.set("open" to next.toList())
    }
    fun favorite(w:WidgetSpec) {
        favorites=if(w.key in favorites) favorites-w.key else favorites+w.key
        memory.set("favorites" to favorites.toList())
    }
    fun inUse(w:WidgetSpec)=if(w.volume)w.id in app.miniatures.opened else if(app.groups.enabled)app.groups.owner(w.key)!=null
        else if(w.legacy!=null)w.legacy in app.selected else w.key in opened
    fun collect():List<WidgetSpec> = when {
        query.isNotBlank()->widgets.filter { it.matches(query) }
        shelf==-1->featuredIds.map(::spec)
        shelf==-2->favorites.mapNotNull(widgetsByKey::get)
        shelf==-3->widgets.filter(::inUse)
        shelf==-4->widgets
        shelf==8->widgets.filter{it.category==shelf}.sortedByDescending{it.id in sceneIds}
        shelf==6->widgets.filter{it.category==shelf}.sortedByDescending{it.legacy?.isTape==true || it.id==119}
        else->widgets.filter { it.category==shelf }
    }
    fun filter(s:Int,q:String="") {
        shelf=s;page=0;query=q;detail=0;message=""
    }
    fun showHome() {
        app.external.androidPage=false
        browsing=true; search=false;detail=0;message=""
        app.bringHub()
    }
    fun started(a:WorkshopActivity,id:Int) {
        val w=widgetsById[id]?:return
        if(!w.panel || app.groups.enabled)return
        pending.remove(id)?.cancel()
        live[id]=WeakReference(a)
        running[id]=true
        Log.i("Islets","Widget started $id")
        rememberOpen(w.key,true)
    }
    fun stopped(a:WorkshopActivity) {
        val id=a.widgetId
        if(live[id]?.get()!==a)return
        running.remove(id)
        if(a.isFinishing || a.isDestroyed) {
            live.remove(id)
            if(a.isFinishing && !app.groups.enabled && id !in pending)rememberOpen(spec(id).key,false)
        }
    }
    fun park(nav:SpatialNavigator) {
        pending.values.forEach { it.cancel() };pending.clear()
        for(key in opened) {
            val w=widgetsByKey[key]?:continue
            runCatching { nav.closeWindowContainer(id=DESK,tag=w.tag) }.onFailure {live[w.id]?.get()?.finish()}
        }
    }
    fun open(nav:SpatialNavigator,w:WidgetSpec) {
        if(!w.panel || app.groups.enabled || w.id in pending || active(w))return
        val previous=w.key in opened
        rememberOpen(w.key,true)
        pending[w.id]=app.scope.launch {
            delay(12000)
            pending.remove(w.id)
            if(live[w.id]?.get()==null) {
                if(!previous)rememberOpen(w.key,false)
                message="${w.title} 未打开，请检查窗口数量"
            }
        }
        runCatching {
            nav.openWindowContainer(id=DESK,tag=w.tag,bundle=Bundle().apply { putInt("widgetId",w.id) })
        }.onFailure {
            pending.remove(w.id)?.cancel()
            if(!previous)rememberOpen(w.key,false)
            message="窗口打开失败，请稍后重试"
            Log.w("Islets","Widget open ${w.id}",it)
        }
    }
    fun toggle(nav:SpatialNavigator,w:WidgetSpec) {
        message=""
        if(w.volume){app.miniatures.toggle(nav,w.id);return}
        val old=w.legacy
        if(old!=null) { app.toggle(nav,old);return }
        if(w.key !in opened) {open(nav,w);return}
        pending.remove(w.id)?.cancel()
        runCatching { nav.closeWindowContainer(id=DESK,tag=w.tag) }.onSuccess {
            rememberOpen(w.key,false)
        }.onFailure {
            if(live[w.id]?.get()==null)rememberOpen(w.key,false) else message="关闭失败，请重试"
        }
    }
}

class WorkshopActivity:WidgetHostActivity() {
    internal var widgetId=0
    private val workshop get()=(application as IsletsApp).workshop
    override fun onStart() {super.onStart();workshop.started(this,widgetId)}
    override fun onStop() {workshop.stopped(this);super.onStop()}
    override fun onDestroy() {super.onDestroy();workshop.stopped(this)}
}

internal inline fun <reified T:android.app.Activity> Context.findHost():T? {
    var ctx=this
    while(ctx is ContextWrapper) {
        if(ctx is T)return ctx
        val next=ctx.baseContext ?:return null
        if(next===ctx)break
        ctx=next
    }
    return null
}
