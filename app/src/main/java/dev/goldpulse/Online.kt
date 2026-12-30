package dev.goldpulse

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*
import org.json.JSONObject

internal fun enc(s:String)=URLEncoder.encode(s,"UTF-8").replace("+","%20")
internal fun validHttps(url:String)=runCatching {
    val u=java.net.URI(url)
    u.scheme.equals("https",true) && !u.host.isNullOrBlank() && u.userInfo==null && url.length<=1800
}.getOrDefault(false)
internal fun download(url:String,limit:Int=2*1024*1024,timeout:Int=9500):ByteArray {
    require(validHttps(url))
    val conn=URL(url).openConnection() as HttpsURLConnection
    try {
        conn.readTimeout=timeout;conn.connectTimeout=6500
        conn.setRequestProperty("User-Agent","Islets-PICO/4.2 (Android 14; private dashboard)")
        val code=conn.responseCode
        if(code==429)throw RateLimited(conn.getHeaderField("Retry-After"))
        if(code!=200)throw IOException("HTTP $code")
        if(conn.contentLengthLong>limit)throw IOException("size")
        return conn.inputStream.use { input->
            val buf=ByteArray(8192)
            val bytes=ByteArrayOutputStream()
            while(true) {
                val n=input.read(buf)
                if(n<0)break
                if(n+bytes.size()>limit)throw IOException("size")
                bytes.write(buf,0,n)
            }
            bytes.toByteArray()
        }
    }finally {conn.disconnect()}
}
internal fun remoteText(url:String,limit:Int=2*1024*1024)=download(url,limit).decodeToString()
internal data class Request(val key:String,val minutes:Int,val load:suspend ()->JSONObject)
internal fun Pad.request():Request?=when(id) {
    41,42->conditions(id,currentPlace())
    53->rates()
    61->rss(d.urls())
    62->projects(d.repo(),d.n("tab"))
    63->prices(d.tickers())
    64->exchangeData()
    65->calendarData()
    69->football(d.n("league"))
    70->television(d.follows())
    119->newsRequest(d.sub("feed"))
    120->resetRequest()
    else->null
}
internal val onlineIds=setOf(41,42,53,61,62,63,64,65,69,70,119,120)
internal fun Pad.refreshData(force:Boolean=false) {
    if(store.sandbox)return
    val req=request()
    val t=System.currentTimeMillis()
    if(req==null){netJob?.cancel();v.set("loading" to false);return}
    val same=req.key==d.s("fKey")
    val previous=req.key==v.s("lastKey")
    val recent=same && t-d.l("fWhen") in 0 until req.minutes*MINUTE
    if(previous && (netJob?.isActive==true || t-v.l("attempt") in 0 until (if(force)3000L else MINUTE))) {
        if(force)toast("稍后可再次更新")
        return
    }
    if(!force && recent)return
    if(id==120 && !beginResetFetch(t,force))return
    netJob?.cancel()
    v.set("loading" to true,"attempt" to t,"lastKey" to req.key,"failure" to null)
    netJob=scope.launch {
        try {
            val data=withContext(Dispatchers.IO){req.load()}
            if(req.key==request()?.key) {
                d.set("fWhen" to System.currentTimeMillis(),"fKey" to req.key,"feed" to data)
                v.set("loading" to false)
                if(id==119)wake.trySend(Unit)
            }
        }catch(e:CancellationException){throw e}
        catch(e:Exception) {
            if(id==120)deferResetFetch(e)
            val reason=when {
                e is IOException && e.message?.startsWith("HTTP ")==true->e.message
                e is java.net.SocketTimeoutException->"请求超时"
                e is IOException->"连接失败"
                else->"数据不可用"
            }
            v.set("loading" to false,"failure" to reason)
        }
    }
}
internal fun Pad.clearFeed() {
    netJob?.cancel()
    d.set("fWhen" to null,"fKey" to null,"feed" to null)
    v.set("lastKey" to null,"loading" to false,"failure" to null,"page" to 0)
}
internal val Face.feed:JSONObject? get()=d.sub("feed")?.takeIf{pad.store.sandbox || d.s("fKey")==pad.request()?.key}
internal fun Face.stamp():String {
    if(pad.store.sandbox)return "示例"
    val ms=d.l("fWhen")
    val age=now-ms
    val selected=if(id==41 || id==42)pad.currentPlace() else null
    val txt=when {
        ms<=0->""
        selected!=null->selected.localTime(ms).let { if(it.toLocalDate()==selected.localTime(now).toLocalDate())selected.time(ms) else "${it.monthValue}/${it.dayOfMonth} "+selected.time(ms) }
        localDate(ms)!=today->localDate(ms).toString()+" "+hhmm(ms)
        else->hhmm(ms)
    }
    return when {
        v.b("loading")->"更新中  $txt"
        v.s("failure").isNotEmpty() || age>(pad.request()?.minutes?:60)*MINUTE*2->"缓存  $txt"
        else->"更新  $txt"
    }
}
internal fun Face.onlineEmpty(from:String) {
    val waiting=v.b("loading")
    empty(if(waiting)"正在获取数据" else if(v.s("failure").isNotEmpty())v.s("failure") else "暂无数据",
        if(waiting)from else "$from   ·   请检查网络并重试")
}
internal fun JSONObject.list(key:String="rows"):List<JSONObject> {
    val a=optJSONArray(key)?:return emptyList()
    return List(a.length()){a.optJSONObject(it)?:JSONObject()}
}
internal fun feedRows(rows:List<JSONObject>,vararg fields:Pair<String,Any?>)=obj(*fields).put("rows",org.json.JSONArray(rows))
