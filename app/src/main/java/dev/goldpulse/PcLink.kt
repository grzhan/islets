package dev.goldpulse

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.*
import java.net.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.*
import java.util.Locale
import kotlin.math.*

internal fun InputStream.bounded(limit:Int):ByteArray {
    val out=ByteArrayOutputStream()
    val buffer=ByteArray(16384)
    while(true) {
        val n=read(buffer)
        if(n<0)break
        if(out.size()+n>limit)throw IOException("Too large")
        out.write(buffer,0,n)
    }
    return out.toByteArray()
}
private fun ByteArray.hexText()=joinToString(""){"%02x".format(it.toInt() and 255)}
private class PcException(val status:Int):IOException()
internal class PcSession(val address:String,private val pin:String) {
    private val token=ByteArray(32).also{SecureRandom().nextBytes(it)}.hexText()
    private val socketFactory by lazy {
        // Only this private-IP session uses the fresh, self-signed companion certificate.
        // Require an out-of-band pin and a valid self-signature in addition to HTTPS host checking.
        val trust=object:X509TrustManager {
            override fun checkClientTrusted(chain:Array<out X509Certificate>?,type:String?)=throw CertificateException()
            override fun getAcceptedIssuers():Array<X509Certificate> = emptyArray()
            override fun checkServerTrusted(chain:Array<out X509Certificate>,type:String) {
                val cert=chain.singleOrNull()?:throw CertificateException()
                cert.checkValidity()
                val hash=MessageDigest.getInstance("SHA-256").digest(cert.encoded).copyOf(10).hexText()
                if(!MessageDigest.isEqual(hash.toByteArray(),pin.toByteArray()))throw CertificateException("Pin mismatch")
                cert.verify(cert.publicKey)
            }
        }
        SSLContext.getInstance("TLS").apply{init(null,arrayOf(trust),null)}.socketFactory
    }

    fun request(path:String,body:ByteArray?=null,headers:Map<String,String> = emptyMap()):ByteArray {
        val c=URL("https://$address:39741/$path").openConnection(Proxy.NO_PROXY) as HttpsURLConnection
        try {
            c.sslSocketFactory=socketFactory
            c.connectTimeout=4800;c.readTimeout=18000
            c.instanceFollowRedirects=false
            c.requestMethod="POST"
            c.useCaches=false
            c.setRequestProperty("Authorization","Bearer $token")
            for((k,v) in headers)c.setRequestProperty(k,v)
            if(body!=null){
                c.doOutput=true
                c.setFixedLengthStreamingMode(body.size)
                c.setRequestProperty("Content-Type","application/octet-stream")
                c.outputStream.use{it.write(body)}
            }
            if(c.responseCode!=200)throw PcException(c.responseCode)
            return c.inputStream.use{it.bounded(if(path=="fetch")12*1024*1024 else 65536)}
        } finally {c.disconnect()}
    }

    companion object {
        fun parse(s:String):PcSession? {
            val ip=s.trim().substringBefore(' ')
            val bytes=ip.split('.')
            if(bytes.size!=4 || bytes.any { it.toIntOrNull() !in 0..255 || it.toIntOrNull().toString()!=it })return null
            if(!(ip.startsWith("10.") || ip.startsWith("192.168.") || (bytes.first()=="172" && bytes[1].toInt() in 16..31)))return null
            val pin=s.trim().substringAfter(' ',"").filterNot{it.isWhitespace()||it=='-'}.lowercase(Locale.ROOT)
            if(!pin.matches(Regex("[0-9a-f]{20}")))return null
            return PcSession(ip,pin)
        }
    }
}
internal class PcLink(private val store:Workshop) {
    var session by mutableStateOf<PcSession?>(null)
        private set
    var code by mutableStateOf("")
    var info by mutableStateOf<JSONObject?>(null)
    var state by mutableStateOf("")
    private var polling:Job?=null
    private var next=0L
    private var timeout=0L
    fun pair(p:PcSession){
        polling?.cancel()
        session=p;code="";info=null;state="正在连接…"
        timeout=System.currentTimeMillis()+120000
        next=0
        polling=store.app.scope.launch{
            try{
                val data=withContext(Dispatchers.IO){JSONObject(p.request("pair").decodeToString())}
                if(session===p){code=data.getString("code");state="在电脑上核对并允许连接"}
            }catch(e:Exception){
                if(session!==p)return@launch
                session=null
                state=when(e){
                    is SSLException->"校验码或证书不匹配"
                    is PcException->"电脑已有连接，请先断开"
                    else->"无法连接，请检查电脑地址和网络"
                }
            }
        }
    }
    fun disconnect(){
        val p=session
        session=null;state="";code="";info=null;polling?.cancel()
        if(p!=null)store.app.scope.launch(Dispatchers.IO){runCatching {p.request("disconnect")}}
    }
    fun refresh(force:Boolean=false) {
        val p=session?:return
        val time=System.currentTimeMillis()
        if(polling?.isActive==true || (!force && time<next))return
        next=time+if(code=="")2700 else 1400
        polling=store.app.scope.launch {
            try {
                val data=withContext(Dispatchers.IO){JSONObject(p.request("state").decodeToString())}
                if(session===p){info=data;code="";state=""}
            }catch(e:Exception){
                if(session!==p)return@launch
                if(code!="" && time<timeout && e is PcException && e.status==401)return@launch
                info=null
                if(e is SSLException || e is PcException || code!="") {
                    session=null;code="";state="配对已结束，请重新连接"
                }else state="连接中断，正在重试"
            }
        }
    }
}

private val shortcuts=linkedMapOf("mute" to "静音","louder" to "调高音量","quieter" to "降低音量",
    "play" to "播放暂停","prev" to "上一首","next" to "下一首","pageup" to "向上翻页","pagedown" to "向下翻页",
    "snip" to "截图","desktop" to "显示桌面","switch" to "切换窗口")
private fun Pad.pcTask(block:suspend (PcSession)->String) {
    val link=store.pc
    val p=link.session?:return
    if(v.b("busy"))return
    v.set("busy" to true)
    scope.launch {
        try {
            val msg=block(p)
            if(link.session===p){toast(msg);link.refresh(true)}
        }catch(e:Exception){
            if(e is CancellationException)throw e
            toast(when((e as? PcException)?.status){
                403->"按键过快或没有授权"
                409->"请先接收上一条内容"
                413->"内容过长或文件为空"
                else->"操作失败，请检查网络或文件大小"
            })
        } finally {v.set("busy" to false)}
    }
}
private fun Pad.upload(name:String,kind:String,read:()->ByteArray) {
    pcTask { p->
        withContext(Dispatchers.IO) {
            val data=read()
            require(data.isNotEmpty())
            p.request("put",data,mapOf("X-Kind" to kind,"X-Filename" to URLEncoder.encode(name,"UTF-8")))
        }
        "已发送，请在电脑上接收"
    }
}
private fun Pad.fetch(info:JSONObject) {
    val row=info.optJSONObject("in")?:return
    val headers=mapOf("X-Item" to row.getString("id"))
    if(row.optString("type")=="text"){
        pcTask { p->
            val data=withContext(Dispatchers.IO){p.request("fetch",headers=headers).decodeToString()}
            v.set("received" to data)
            withContext(Dispatchers.IO){p.request("ack",headers=headers)}
            "已接收，点文字查看或复制"
        }
    } else {
        val name=URLDecoder.decode(row.optString("name"),"UTF-8").substringAfterLast('/').substringAfterLast('\\').take(90)
        selectFile("*/*",false,name) {uri->
            pcTask {p->
                withContext(Dispatchers.IO){
                    val data=p.request("fetch",headers=headers)
                    check(data.size==row.getInt("size"))
                    checkNotNull(app.contentResolver.openOutputStream(uri)).use{it.write(data)}
                    p.request("ack",headers=headers)
                }
                "文件已保存"
            }
        }
    }
}
internal fun Face.computer() {
    val pc=pad.store.pc
    val info=pc.info
    if(info==null) {
        if(pc.code!=""){
            middle("核对配对码",109,19,muted)
            middle(pc.code,195,58,accent)
            middle(pc.state,245,17,muted)
        }else {
            glyph(id,240f,102f,56f,accent)
            middle("连接 Windows 电脑",172,23)
            middle("在同一局域网运行浮岛互联客户端",208,17,muted)
            middle(pc.state,246,16,colors.alertInk)
        }
        if(pc.session==null)btn("配对电脑",20,293,440,kind=1){
            pad.edit=Draft("电脑地址和校验码",limit=70,hint="输入客户端显示的完整配对信息"){
                val p=PcSession.parse(it)
                if(p==null)"格式为局域网 IP、空格和 20 位校验码" else {pc.pair(p);null}
            }
        } else btn("取消连接",20,293,440){pc.disconnect()}
        return
    }
    btn("断开",265,12,85,43,0,16){pad.ask("断开电脑？","所有互联组件会同时断开，未接收的内容会被清空。","断开"){pc.disconnect()}}
    when(id){
        121->taskMonitor(info)
        28->{
            val m=info.optJSONObject("metrics")?:JSONObject()
            fun value(name:String,unit:String)=if(m.has(name))fmt(m.optDouble(name),1)+unit else "—"
            for(i in 0..1){
                val name=if(i==0)"cpu" else "gpu"
                val x=124+232*i
                ring(x,151,67,m.optDouble(name,0.0)/100,if(i==0)accent else colors.rising,12)
                middle(name.uppercase(),141,17,muted,120,x)
                middle(value(name,"%"),176,27,ink,119,x)
            }
            label(if(m.has("ram"))"内存  "+bytes(m.optLong("ram"))+" / "+bytes(m.optLong("ramTotal")) else "内存  —",29,262,424,18)
            label("显存  "+value("vram"," MB")+" / "+value("vramTotal"," MB"),29,296,424,18)
            label("显卡温度  "+value("temperature","°C")+"       风扇  "+value("fan","%"),29,331,424,18,muted)
        }
        29->{
            val edit=v.b("config")
            val allowed=info.optBoolean("keys")
            val keys=d.strings("keys").ifEmpty{listOf("mute","quieter","louder","play","prev","next","snip","desktop","switch")}
            for((i,k)in keys.withIndex()){
                btn(shortcuts[k].orEmpty(),20+i%3*149,68+i/3*71,141,62,if(edit)2 else 0,18){
                    if(edit)pad.choose("选择快捷键",shortcuts.values.toList()){j->d.set("keys" to keys.replacing(i,shortcuts.keys.elementAt(j)))}
                    else if(!allowed)pad.toast("请先在电脑端授权快捷键")
                    else pad.pcTask{p->withContext(Dispatchers.IO){p.request("key",headers=mapOf("X-Key" to k))};"已发送"}
                }
            }
            label(if(allowed)"已允许预设快捷键" else "请在电脑端允许快捷键",23,322,245,16,muted)
            btn(if(edit)"完成" else "自定义",284,293,176,kind=1){v.toggle("config")}
        }
        30->{
            val received=v.s("received")
            val inbound=info.optJSONObject("in")
            val sent=info.optJSONObject("out")
            label(if(v.b("busy"))"传输中…" else if(sent!=null)"等待电脑接收" else "每次一个文件，最多 12 MB",23,95,422,17,muted)
            box(20,117,440,97)
            if(inbound!=null) {
                val name=URLDecoder.decode(inbound.optString("name"),"UTF-8")
                label(if(inbound.optString("type")=="text")"来自电脑的文字" else name,38,159,257,19)
                label(bytes(inbound.optLong("size")),38,190,255,15,muted)
                btn("接收",319,142,121,kind=1){pad.fetch(info)}
            }else middle("暂无新内容",173,19,muted)
            if(received!="")btn(received,20,232,440,kind=2){
                pad.choose("收到的文字",listOf("查看","复制","清除")){when(it){0->pad.read("来自电脑",received);1->pad.copyText(received);else->v.set("received" to "")}}
            }
            buttons("发送文字" to {pad.input("文字或链接",limit=5000,multi=true){s->pad.upload("note.txt","text"){s.toByteArray()}}},
                "发送文件" to {pad.selectFile("*/*",false){uri->pad.upload(pad.context.fileName(uri),"file"){
                    checkNotNull(pad.app.contentResolver.openInputStream(uri)).use{it.bounded(12*1024*1024)}
                }}})
        }
    }
}
