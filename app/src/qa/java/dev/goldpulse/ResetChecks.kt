package dev.goldpulse

import java.time.Instant
import org.json.JSONArray

internal fun checkResets(shop:Workshop,write:(String,Art)->Unit) {
    check(shop.sandbox && spec(120).matches("Tibo") && spec(120).matches("重置卡"))
    val now=Instant.parse("2026-12-30T07:00:00Z").toEpochMilli()
    fun iso(minutes:Int)=Instant.ofEpochMilli(now+minutes*MINUTE).toString()
    val url="https://x.com/thsottiaux/status/123456"
    check(resetPost(url) && !resetPost("https://x.com.example.net/thsottiaux/status/123456"))
    val post=obj("role" to "landed","url" to url)
    val card=obj("provider" to "codex","id" to "gift","type" to "card","landedAt" to iso(-20),
        "scope" to "paid","sources" to JSONArray(listOf(post)))
    val followup=obj("role" to "followup","url" to "https://x.com/OpenAI/status/654321")
    val reset=card.changed("id" to "reset","type" to "reset","landedAt" to iso(-10),
        "sources" to JSONArray(listOf(followup,post)))
    val events=listOf(card,reset,card,reset.changed("id" to "soon","landedAt" to iso(10)),
        reset.changed("id" to "tentative","provisional" to true),card.changed("id" to "other","provider" to "grok"))
    val stats=obj("codex" to obj("estimatedNextAt" to iso(90)),"claude" to obj(),"gemini" to obj())
    val raw=obj("generatedAt" to iso(0),"expiresAt" to iso(30),"stats" to stats,"events" to JSONArray(events))
    val data=resetSnapshot(raw)
    val rows=data.getJSONObject("codex").list()
    check(rows.size==2 && !rows.first().getBoolean("card") && rows.last().getBoolean("card"))
    check(rows.last().getString("scope")=="付费用户" && rows.last().getJSONArray("urls").getString(0)==url)
    check(data.resetOutlook("codex",now)==("预测" to now+90*MINUTE))
    check(data.resetOutlook("codex",now+30*MINUTE).second==0L)
    check(resetSnapshot(raw.changed("expiresAt" to null)).resetOutlook("codex",now).second==0L)
    val watch=obj("type" to "card","open" to true,"scheduledAt" to iso(10),"url" to url)
    raw.put("watch",obj("codex" to watch))
    val preview=resetSnapshot(raw)
    check(preview.resetOutlook("codex",now)==("发卡预告" to now+10*MINUTE))
    check(preview.resetOutlook("codex",now+11*MINUTE).first=="待确认")
    watch.remove("scheduledAt")
    check(resetSnapshot(raw).resetOutlook("codex",now).second==0L)
    val pad=Pad(shop,spec(120))
    try {
        check(pad.beginResetFetch(now,false) && !pad.beginResetFetch(now+4*MINUTE,true))
        pad.notice=""
        pad.d.set("feed" to preview)
        fun view()=Face(pad,now,Palette.Dark).render()
        fun tap(label:String){
            val frame=view()
            frame.tap(frame.targets.first { it.label==label }.key)
        }
        tap("GPT")
        write("resetHistory",view())
        tap("额度重置 · 付费用户")
        tap("查看原帖")
        check(pad.pick?.options==listOf("1 · @thsottiaux","2 · @OpenAI"))
        tap("取消")
        tap("只看发卡")
        check(view().targets.none { it.label.startsWith("额度重置") })
        tap("重置卡 · 付费用户")
        check(pad.question?.yes=="查看原帖")
        tap("取消")
        tap("‹  返回")
        check(pad.v.s("service").isEmpty())
    } finally { pad.close() }
}
