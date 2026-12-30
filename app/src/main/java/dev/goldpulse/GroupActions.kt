package dev.goldpulse

import androidx.compose.runtime.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal typealias DisplayRail = (Rail,Boolean)->Unit

// Only the rails involved in a transfer can be rolled back. Keep the exact sizes,
// slot holes, stacking order and user positions, including legacy free layouts.
internal data class RailState(val plan:Plan,val size:BoardSize,val tiles:List<Tile>,val shown:Boolean)
internal fun Groups.state(r:Rail)=RailState(plan(r),size(r),tiles(r).toList(),visible(r))

internal class RailChange(
    val card:Card,val from:Rail,val to:Rail?,
    val before:Map<Rail,RailState>,val after:Map<Rail,RailState>
) {
    val started=android.os.SystemClock.uptimeMillis()
    val message get()=if(to==null)"已从"+from.title+"移出" else "已移到"+to.title
}

internal const val GROUP_UNDO_MS=9000L

internal class GroupActions(private val gs:Groups,private val app:IsletsApp) {
    private var latest by mutableStateOf<RailChange?>(null)
    private var expiry:Job?=null
    private var dismiss:DisplayRail?=null

    // Never let an old window or a late pointer event restore over a newer edit.
    fun recent():RailChange?=latest?.takeIf { edit->
        gs.enabled && !gs.switching && gs.owner(edit.card.key)==edit.to &&
            edit.after.all { (r,s)->gs.state(r)==s } &&
            (edit.card.source==null || edit.card.key in app.external.linked)
    }

    fun discard() {
        expiry?.cancel()
        expiry=null
        latest=null
        dismiss=null
    }

    fun finish(change:RailChange?=latest) {
        if(change==null || latest!==change)return
        val close=dismiss
        discard()
        if(gs.enabled && gs.visible(change.from) && gs.tiles(change.from).isEmpty())
            close?.invoke(change.from,false)
    }

    // A null destination only removes group membership. In particular, no
    // AppWidgetHost id, provider configuration or independent window is changed.
    fun change(key:String,from:Rail,to:Rail?,display:DisplayRail):Boolean {
        fun fail(text:String):Boolean { gs.note=text;return false }
        if(!gs.enabled || gs.switching || !app.restored)return fail("请等待窗口恢复")
        if(to==from || gs.owner(key)!=from)return fail("分组已变化，请重新选择")
        val all=app.cards().associateBy { it.key }
        val card=all[key]?:return fail("组件暂时不可用")
        if(to!=null) {
            if(gs.tiles(to).size>=LIMIT)return fail(to.title+"已满，请先移出一个组件")
            if(gs.tiles(to).any { it.key !in all })return fail(to.title+"中有暂不可用的组件")
        }
        gs.note=""
        val rails=listOfNotNull(from,to)
        val before=rails.associateWith { rail->
            val state=gs.state(rail)
            // A previously emptied destination is visible only for its undo grace period.
            if(state.tiles.isEmpty())state.copy(shown=false) else state
        }
        if(to!=null) {
            gs.updateMembers(to,gs.plan(to).add(key,to),all)
            if(!gs.visible(to))display(to,true)
            if(!gs.visible(to)) {
                val old=before.getValue(to)
                gs.install(to,old.plan,old.size,old.tiles)
                return fail("无法展开"+to.title+"，请重试")
            }
        }
        gs.updateMembers(from,gs.plan(from).without(key,from),all)
        // The just-filled destination may itself be an empty rail awaiting dismissal.
        if(latest?.from==to || latest?.from==from)discard() else finish()
        val edit=RailChange(card,from,to,before,rails.associateWith(gs::state))
        latest=edit
        dismiss=display
        expiry=app.scope.launch {
            delay(GROUP_UNDO_MS)
            finish(edit)
        }
        return true
    }

    fun undo(change:RailChange,display:DisplayRail):Boolean {
        if(recent()!==change || !app.restored)return false
        if(change.card.source!=null && app.cards().none { it.key==change.card.key })return false
        discard()
        for((r,old) in change.before)gs.install(r,old.plan,old.size,old.tiles)
        for((r,old) in change.before)if(gs.visible(r)!=old.shown)display(r,old.shown)
        gs.note=""
        return true
    }
}

// The rail's main toolbar still opens the hub. The per-card shortcut goes to
// that exact item even if the library was showing a search or Android widgets.
internal fun IsletsApp.focusCard(card:Card) {
    val shop=workshop
    val host=external
    warning=""
    groups.note=""
    groups.page=groups.orderedCards().indexOfFirst { it.key==card.key }.coerceAtLeast(0)/6
    shop.search=false
    shop.message=""
    host.toRemove=null
    host.message=""
    host.focused=card.source?.key
    if(card.source!=null) {
        shop.browsing=false
        host.androidPage=true
        host.onlyLinked=true
        host.index=host.catalogItems().indexOfFirst { it.key==card.key }.coerceAtLeast(0)/6
    } else {
        val w=widgetsByKey[card.key]?:return
        host.androidPage=false
        shop.browsing=true
        if(shop.collect().none { it.key==card.key })shop.filter(-4)
        shop.page=shop.collect().indexOfFirst { it.key==card.key }.coerceAtLeast(0)/6
        shop.detail=w.id
    }
}
