package dev.goldpulse

import org.json.JSONObject

private val harnesses=linkedMapOf("codex" to "Codex","antigravity" to "Antigravity","claude" to "Claude Code","dsh" to "DSH")

internal fun taskExample():JSONObject {
    fun row(running:Int,done:Int)=obj("running" to running,"done" to done,"alerts" to 0)
    return obj("tasks" to obj("epoch" to "sample","rows" to obj(
        "codex" to row(2,4),"antigravity" to row(1,2),"claude" to row(0,1),"dsh" to row(0,0))))
}

// Baseline on the first snapshot of each monitoring session. Counts can fall when
// a conversation resumes, so use the companion's cumulative completion counters.
internal fun Pad.checkTaskAlerts() {
    val report=store.pc.info?.optJSONObject("tasks")
    val rows=report?.optJSONObject("rows")
    if(rows==null){
        if(v.s("epoch").isNotEmpty())v.set("epoch" to "")
        return
    }
    val epoch=report.optString("epoch")
    val same=v.s("epoch")==epoch
    val completed=mutableListOf<String>()
    for((key,name) in harnesses){
        val count=rows.optJSONObject(key)?.optInt("alerts")?:continue
        val delta=count-v.n(key)
        if(same && delta>0)completed.add(if(delta==1)name else "$name × $delta")
        if(delta!=0)v.set(key to count)
    }
    if(!same)v.set("epoch" to epoch)
    if(completed.isNotEmpty()){
        toast(completed.joinToString("、")+" 已完成")
        if(!d.b("silent"))beep()
    }
}

internal fun Face.taskMonitor(info:JSONObject) {
    val report=info.optJSONObject("tasks")
    val rows=report?.optJSONObject("rows")
    if(rows==null){
        glyph(id,240f,126f,60f,accent)
        middle(when {
            report==null->"请更新电脑端的浮岛互联"
            report.optString("epoch").isEmpty()->"请在电脑端开启「AI 任务」"
            else->"正在读取会话状态…"
        },210,23)
        middle("只同步数量和状态，不传会话内容",249,17,muted)
        return
    }
    val active=harnesses.keys.mapNotNull { rows.optJSONObject(it) }.filter { it.optString("issue") !in listOf("missing","error") }
    val green=colors.tone("177553","80E3BA")
    for((i,key) in listOf("running","done").withIndex()){
        val x=20+223*i
        val color=if(i==0)accent else green
        box(x,65,217,69,fade(color,24))
        label(if(i==0)"进行中" else "今日完成",x+17,106,101,18,color,620)
        middle(if(active.isEmpty())"—" else active.sumOf{it.optInt(key)}.toString(),112,34,color,82,x+162,720)
    }
    for((i,entry) in harnesses.entries.withIndex()){
        val row=rows.optJSONObject(entry.key)
        val y=163+i*35
        val issue=row?.optString("issue")
        val running=row?.optInt("running")?:0
        dot(32f,y-6f,4f,when {issue=="error" || issue=="stale"->colors.alertInk;running>0->accent;else->fade(muted,92)})
        label(entry.value,48,y,158,18,ink,590)
        if(row==null || issue=="missing" || issue=="error"){
            middle(if(issue=="error")"读取失败" else "未检测到",y,16,muted,185,343)
        }else{
            middle("$running  进行中",y,17,if(running>0)accent else muted,113,267)
            middle("${row.optInt("done")}  完成",y,17,if(row.optInt("done")>0)green else muted,118,401)
        }
    }
    val stale=active.any{it.optString("issue")=="stale"}
    btn(if(stale)"部分超时 · 统计说明" else "统计说明",20,293,214,kind=if(stale)3 else 0){
        pad.read("按会话统计","每个会话只看最新一轮。今日完成按电脑本地日期计算，继续提问会重新计入进行中。\n\nAntigravity 回到空闲视为完成。超过一小时无更新的进行中会话不计入，橙点表示超时或读取失败。Claude Code、DSH 为试验支持。")
    }
    btn(if(d.b("silent"))"提示音关" else "提示音开",246,293,214,kind=if(d.b("silent"))0 else 2){d.toggle("silent")}
}
