package dev.goldpulse

import java.io.IOException
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import org.json.JSONObject

internal class RateLimited(val retryAfter:String?):IOException("HTTP 429")

internal fun resetRequest()=Request("whenreset-v1",10) {
    resetSnapshot(JSONObject(remoteText("https://data.whenreset.dev/resets.json",512*1024)))
}

// The minimum interval applies to manual refresh, failures and reopened windows too.
internal fun Pad.beginResetFetch(now:Long,force:Boolean):Boolean {
    val wait=d.l("retryAt")-now
    if(wait>0){
        if(force)toast("请在 "+(1+(wait-1)/MINUTE)+" 分钟后刷新")
        return false
    }
    d.set("retryAt" to now+5*MINUTE)
    return true
}

internal fun Pad.deferResetFetch(error:Exception) {
    val now=System.currentTimeMillis()
    val header=(error as? RateLimited)?.retryAfter?.trim()
    val retry=header?.toLongOrNull()?.takeIf { it in 0..(Long.MAX_VALUE-now)/1000 }?.let { now+1000*it }
        ?:header?.let { runCatching { ZonedDateTime.parse(it,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() }.getOrNull() }
    d.set("retryAt" to maxOf(now+15*MINUTE,retry?:0L))
}

internal data class ResetService(val key:String,val name:String,val product:String)
internal val resetServices=listOf(
    ResetService("gemini","Gemini","Antigravity"),
    ResetService("codex","GPT","Codex"),
    ResetService("claude","Claude","Claude Code")
)

private fun JSONObject.time(key:String)=runCatching { Instant.parse(getString(key)).toEpochMilli() }.getOrDefault(0L)
private fun JSONObject.zh(key:String)=optJSONObject(key)?.optString("zh-CN")?.trim()?.take(100).orEmpty()
private val postPattern=Regex("""https://(?:x|twitter)\.com/[A-Za-z0-9_]{1,30}/status/[0-9]{1,24}""")
internal fun resetPost(url:String)=postPattern.matches(url)

private fun JSONObject.audience()=zh("scopeName").ifBlank {
    when(optString("scope")){
        "all"->"全部用户"
        "paid"->"付费用户"
        "affected"->"受影响用户"
        "plus_pro_business"->"Plus / Pro / Business"
        "max"->"Max 用户"
        else->"范围未说明"
    }
}

private fun JSONObject.resetItem(at:Long):JSONObject {
    val reason=zh("reasonNote").ifBlank {
        when(optString("reason")){
            "compensation"->"补偿"
            "fix"->"问题修复"
            "milestone"->"里程碑"
            "new_model"->"新模型发布"
            "new_product"->"新产品发布"
            "weekend"->"周末活动"
            else->""
        }
    }
    val urls=(list("sources").sortedBy { it.optString("role")!="landed" }.map { it.optString("url") }+optString("url"))
        .filter(::resetPost).distinct()
    return obj("ms" to at,"card" to (optString("type")=="card"),"scope" to audience(),
        "note" to listOf(zh("timingNote"),zh("scopeNote"),reason).filter(String::isNotBlank).joinToString(" · "),
        "urls" to org.json.JSONArray(urls))
}

internal fun resetSnapshot(raw:JSONObject):JSONObject {
    val generated=raw.time("generatedAt")
    require(generated>0 && raw.optJSONArray("events")!=null)
    val stats=raw.getJSONObject("stats")
    val events=raw.list("events")
    val snapshot=obj("generated" to generated,"expires" to raw.time("expiresAt"))
    for(service in resetServices){
        val key=service.key
        val info=stats.getJSONObject(key)
        val rows=events.filter { it.optString("provider")==key && it.optString("type") in listOf("reset","card") &&
            !it.optBoolean("provisional") && it.time("landedAt") in 1..generated }
            .sortedByDescending { it.time("landedAt") }.distinctBy { it.getString("id") }
            .map { it.resetItem(it.time("landedAt")) }
        val watch=raw.optJSONObject("watch")?.optJSONObject(key)?.takeIf {
            it.optBoolean("open") && it.isNull("completedEventId")
        }
        snapshot.put(key,feedRows(rows,"estimate" to info.time("estimatedNextAt"),
            "watch" to watch?.resetItem(watch.time("scheduledAt"))))
    }
    return snapshot
}

// An open announcement takes precedence even when it doesn't specify a time.
internal fun JSONObject.resetOutlook(key:String,now:Long):Pair<String,Long> {
    val data=getJSONObject(key)
    if(optLong("expires")<=now)return "预测失效" to 0L
    val watch=data.optJSONObject("watch")
    if(watch!=null){
        val at=watch.optLong("ms")
        val kind=if(watch.optBoolean("card"))"发卡" else "重置"
        return when {
            at==0L->kind+"待定" to 0L
            at<=now->"待确认" to 0L
            else->kind+"预告" to at
        }
    }
    val estimate=data.optLong("estimate")
    return if(estimate>now)"预测" to estimate else "暂无预测" to 0L
}

internal fun resetExample(now:Long)=obj("generated" to now,"expires" to now+30*MINUTE).apply {
    resetServices.forEachIndexed { i,service->
        val days=listOf(2,1,8)[i]
        val rows=List(4){ j->obj("ms" to now-(days+7*j)*86400000L,"card" to (i+j==2),
            "scope" to if(i==2)"付费用户" else "全部用户","note" to "示例记录") }
        put(service.key,feedRows(rows,"estimate" to now+listOf(4,2,7)[i]*86400000L))
    }
}
