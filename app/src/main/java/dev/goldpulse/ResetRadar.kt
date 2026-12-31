package dev.goldpulse

import org.json.JSONObject

private fun Face.radarDate(ms:Long):String {
    val date=localDate(ms)
    return (if(date.year==today.year)"" else date.year.toString()+"/")+two(date.monthValue)+"/"+two(date.dayOfMonth)
}

private fun JSONObject.kind()=if(optBoolean("card"))"重置卡" else "额度重置"

internal fun Face.resetRadar() {
    val snapshot=feed
    val service=resetServices.firstOrNull { it.key==v.s("service") }
    if(snapshot!=null && service!=null){
        resetHistory(snapshot,service)
        return
    }
    if(snapshot==null){
        onlineEmpty("WhenReset")
    } else {
        label("平台",37,78,90,15,muted)
        label("最近一次",176,78,125,15,muted)
        label("下次福利",330,78,114,15,muted)
        resetServices.forEachIndexed { i,s->
            val y=88+67*i
            val c=colors.accent(listOf(3,4,0)[i])
            box(20,y,440,60)
            box(33,y+13,5,34,c,3)
            label(s.name,49,y+26,112,21,ink,680)
            label(s.product,49,y+47,117,14,muted)
            val last=snapshot.getJSONObject(s.key).list().firstOrNull()
            if(last==null)label("暂无记录",176,y+36,134,16,muted)
            else {
                label(radarDate(last.getLong("ms")),176,y+26,143,20,ink,640)
                label(last.kind()+" · "+last.optString("scope"),176,y+47,143,14,muted)
            }
            val (state,at)=snapshot.resetOutlook(s.key,now)
            if(at>0){
                label(radarDate(at),330,y+26,107,20,c,670)
                label(if(state=="预测")"按历史估算" else state,330,y+47,105,14,c)
            } else label(state,330,y+36,103,16,muted)
            middle("›",y+38,24,muted,18,443)
            action(s.name,20,y,440,60){v.set("service" to s.key,"page" to 0,"cards" to false)}
        }
    }
    btn("WhenReset · 说明",20,293,172,kind=2,size=16){
        val time=snapshot?.getLong("generated")?.let { "数据时间 "+localDate(it)+" "+hhmm(it)+"（本地）" }.orEmpty()
        pad.ask("WhenReset · 公开福利","点平台查看发卡、重置记录和原帖。预测按历史间隔估算，可能随时变化。预告尚未确认发放。个人到账以账号为准。\n"+time,"查看来源"){
            pad.browse("https://whenreset.dev/zh-cn")
        }
    }
    val status=when {
        snapshot==null && !v.b("loading")->"暂无记录"
        snapshot!=null && snapshot.optLong("expires")<=now->"缓存 "+radarDate(snapshot.getLong("generated"))
        else->stamp()
    }
    middle(status,322,15,muted,151,272)
    btn("刷新",356,293,104,kind=1){pad.refreshData(true)}
}

private fun Face.resetHistory(snapshot:JSONObject,s:ResetService) {
    val data=snapshot.getJSONObject(s.key)
    val cards=v.b("cards")
    val list=data.list().filter { !cards || it.optBoolean("card") }
    val watch=data.optJSONObject("watch")?.takeIf { snapshot.optLong("expires")>now }
    val (state,at)=snapshot.resetOutlook(s.key,now)
    val next=state+if(at>0)" "+radarDate(at) else ""
    label(s.product,24,94,126,19,ink,650)
    if(watch!=null)btn(next+" ›",149,64,171,43,2,16){showReset(s,watch,true)}
    else middle(next,93,16,muted,169,232)
    btn(if(cards)"全部记录" else "只看发卡",328,64,132,43,if(cards)2 else 0,16){
        v.set("cards" to !cards,"page" to 0)
    }
    if(list.isEmpty())middle(if(cards)"暂无重置卡记录" else "暂无公开记录",205,18,muted)
    list.drop(3*page(list.size,3)).take(3).forEachIndexed { i,event->
        val ms=event.getLong("ms")
        row(115+57*i,event.kind()+" · "+event.optString("scope"),
            event.optString("note").ifBlank { "查看详情" },radarDate(ms)+" "+hhmm(ms)){
            showReset(s,event,false)
        }
    }
    btn("‹  返回",20,293,110){v.set("service" to null)}
    middle("本地时间",322,15,muted,103,192)
    pager(list.size,3,259,293,201)
}

private fun Face.showReset(service:ResetService,event:JSONObject,preview:Boolean) {
    val ms=event.optLong("ms")
    val links=event.optJSONArray("urls")?.let { a->List(a.length()){ a.optString(it) }.filter(::resetPost) }.orEmpty()
    val time=if(ms>0)localDate(ms).toString()+" "+hhmm(ms)+"（本地）" else "时间待定"
    val title=service.product+" · "+event.kind()+if(preview)"预告" else ""
    val body=listOf(time,event.optString("scope"),event.optString("note"),
        if(preview)"尚未确认发放" else "实际到账以个人账号为准").filter(String::isNotBlank).joinToString("\n")
    pad.ask(title,body,if(links.isEmpty())"知道了" else "查看原帖"){
        if(links.size==1)pad.browse(links.first())
        else if(links.isNotEmpty()){
            val labels=links.mapIndexed { i,url->(i+1).toString()+" · @"+java.net.URI(url).path.split('/')[1] }
            pad.choose("选择原帖",labels){ pad.browse(links[it]) }
        }
    }
}
