package dev.goldpulse

import androidx.compose.runtime.*
import kotlinx.coroutines.*
import java.io.File
import java.security.MessageDigest
import kotlin.math.*

internal enum class WordsState { Idle, Loading, Found, Missing, Instrumental, Offline, Disabled, Private }

internal class LyricBook(private val pad:Pad,private val catalog:SongCatalog=pad.store.songs) {
    var blocks=LineLayouts()
        private set
    private val settings=pad.store.record(26)
    val automatic get()=settings.b("automaticLyrics",true)
    val bilingual get()=settings.b("translation",true)
    val big get()=settings.b("bigLyrics",false)
    var state by mutableStateOf(WordsState.Idle)
        private set
    var choice by mutableStateOf<WordEdition?>(null)
        private set
    val page get()=choice?.page
    var adjustment by mutableIntStateOf(0)
        private set
    var browsing by mutableStateOf<Int?>(null)
        private set
    private var autoAtRead=false
    private var forTrack:SongInfo?=null
    private var fileKey=""
    private var permitted=false
    private var deviceText:String?=null
    private var id=0
    private var read:Job?=null
    private var selection:Job?=null
    private var resume:Job?=null

    private fun status(value:WordEdition?){
        blocks=LineLayouts()
        choice=value
        state=when{
            value?.instrumental==true->WordsState.Instrumental
            value?.page!=null->WordsState.Found
            else->WordsState.Missing
        }
        follow()
    }
    fun clear(){
        id++
        read?.cancel();selection?.cancel();resume?.cancel()
        blocks=LineLayouts()
        choice=null;state=WordsState.Idle;forTrack=null
        deviceText=null;fileKey="";browsing=null;adjustment=0
    }
    fun pause(){
        read?.cancel();selection?.cancel();resume?.cancel()
        browsing=null
        if(state==WordsState.Loading)state=WordsState.Idle
    }
    fun follow(){resume?.cancel();browsing=null}
    fun browse(at:Int){
        val words=page?:return
        browsing=at.coerceIn(0,words.lines.lastIndex)
        resume?.cancel()
        if(words.timed&&!pad.store.sandbox)resume=pad.scope.launch{delay(5400);browsing=null}
    }
    fun sample(info:SongInfo,text:String){
        check(pad.store.sandbox)
        forTrack=info
        status(WordEdition(info,"示例歌词",page=SongText.parse(text)))
    }
    fun update(info:SongInfo,raw:String?,allowLookup:Boolean,sourceKey:String){
        if(pad.store.sandbox)return
        clear()
        forTrack=info;deviceText=raw;permitted=allowLookup
        val key=listOf(sourceKey,info.title,info.artist,info.album).joinToString("\u0000")
        fileKey=MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).take(16).joinToString(""){"%02x".format(it)}
        adjustment=settings.sub("alignment")?.optInt(fileKey)?.coerceIn(-15000,15000)?:0
        load()
    }
    fun receive(text:String){
        if(text==deviceText||forTrack==null)return
        deviceText=text
        if(choice?.source!="已导入")load()
    }
    private val preferred get()=settings.sub("lyricVersions")?.optString(fileKey).orEmpty()
    val hasPreferred get()=fileKey.isNotEmpty()&&preferred.isNotEmpty()
    private fun token(item:WordEdition)=item.source+"#"+item.remoteId
    private fun remember(item:WordEdition?){
        if(fileKey.isEmpty()||pad.store.sandbox)return
        val entries=settings.sub("lyricVersions")?.changed()?:obj()
        if(item!=null&&item.remoteId>0)entries.put(fileKey,token(item))
        else entries.remove(fileKey)
        while(entries.length()>48)entries.remove(entries.keys().next())
        settings.set("lyricVersions" to entries)
    }
    fun restoreAutomatic(){
        if(!hasPreferred)return
        remember(null)
        pad.deck.select(-1)
        load()
    }
    private suspend fun fetch(item:WordEdition):WordEdition?{
        val edition=try{catalog.retrieve(item)}
            catch(e:CancellationException){throw e}
            catch(_:Exception){null}
        return edition?.takeIf{it.page!=null||it.instrumental}
    }
    private fun folder()=File(pad.app.filesDir,"lyrics")
    private fun file()=File(folder(),"$fileKey.lrc")
    private fun load(fresh:Boolean=false){
        val info=forTrack?:return
        val value=id
        read?.cancel();selection?.cancel()
        val current=file()
        val raw=deviceText
        choice=null;state=WordsState.Loading
        autoAtRead=automatic
        read=pad.scope.launch {
            val local=withContext(Dispatchers.IO){
                val imported=runCatching{
                    current.takeIf{it.isFile}?.inputStream()?.use{SongText.parse(SongText.decode(it.bounded(SongText.LIMIT)))}
                }.getOrNull()
                val embedded=if(imported==null)SongText.parse(raw) else null
                when{
                    imported!=null->WordEdition(info,"已导入",page=imported)
                    embedded!=null->WordEdition(info,if(pad.id==26)"播放应用" else "音频标签",page=embedded)
                    else->null
                }
            }
            if(value!=id)return@launch
            if(local!=null){status(local);return@launch}
            if(!automatic){state=WordsState.Disabled;return@launch}
            if(!permitted||!info.searchable){state=WordsState.Private;return@launch}
            delay(if(fresh)1 else 425)
            if(!automatic||value!=id)return@launch
            val saved=preferred
            val res=catalog.lookup(info,full=saved.isNotEmpty(),refresh=fresh)
            ensureActive()
            if(!automatic||id!=value)return@launch
            val pick=res.choices.firstOrNull{saved.isNotEmpty()&&token(it)==saved}?.let{fetch(it)}
            ensureActive()
            if(!automatic||id!=value)return@launch
            status(pick?:res.best)
            if(choice==null&&res.failed)state=WordsState.Offline
        }
    }
    fun retry(){
        if(state==WordsState.Offline && !pad.store.sandbox)load(fresh=true)
    }
    fun checkSettings(){
        if(pad.store.sandbox||forTrack==null)return
        if(automatic!=autoAtRead || state==WordsState.Idle)load()
    }
    fun toggle(){
        settings.set("automaticLyrics" to !automatic)
        catalog.clear()
        if(!pad.store.sandbox)load()
    }
    fun translation(){settings.set("translation" to !bilingual)}
    fun textSize(){settings.set("bigLyrics" to !big)}
    fun shift(delta:Int){
        adjustment=if(delta==0)0 else (adjustment+delta).coerceIn(-15000,15000)
        follow()
        if(fileKey.isEmpty()||pad.store.sandbox)return
        val map=settings.sub("alignment")?.changed(fileKey to adjustment)?:obj(fileKey to adjustment)
        if(adjustment==0)map.remove(fileKey)
        while(map.length()>80)map.remove(map.keys().next())
        settings.set("alignment" to map)
    }

    fun alternate(){
        if(pad.store.sandbox)return
        val info=forTrack?:return
        if(!automatic){pad.toast("可先开启自动补全，或导入本地歌词");return}
        if(!permitted||!info.searchable){pad.toast("缺少可匹配的音乐信息，可导入歌词");return}
        val original=id
        val previous=choice
        selection?.cancel()
        selection=pad.scope.launch{
            pad.toast("正在查找其他版本")
            val res=catalog.lookup(info,full=true,refresh=state==WordsState.Offline)
            ensureActive()
            pad.notice=""
            if(id!=original||!automatic)return@launch
            if(res.choices.isEmpty()){
                pad.toast(if(res.failed)"暂时无法连接歌词服务" else "没有找到相符的版本")
                return@launch
            }
            pad.deck.showVersions(res.choices){result->
                if(!automatic||id!=original){pad.toast("当前曲目已更换");return@showVersions}
                selection?.cancel()
                read?.cancel()
                selection=pad.scope.launch choose@{
                    state=WordsState.Loading
                    val edition=fetch(result)
                    ensureActive()
                    if(!automatic||id!=original)return@choose
                    status(edition?:previous)
                    if(edition==null)pad.toast("这一版暂无歌词")
                    else {
                        if(deviceText==null&&previous?.source!="已导入")remember(edition)
                        pad.deck.lyrics(true);pad.deck.settings=false
                    }
                }
            }
        }
    }
    fun importFile(){
        if(pad.store.sandbox)return
        if(forTrack==null)return
        val original=id
        pad.selectFile("*/*",persist=false){uri->
            if(original!=id)pad.toast("已换歌，请重新选择歌词")
            else acceptFile(uri)
        }
    }
    internal fun acceptFile(uri:android.net.Uri):Job?{
        val info=forTrack?:return null
        val original=id
        val target=file()
        return pad.scope.launch {
            val page=withContext(Dispatchers.IO){
                runCatching{
                    val bytes=pad.app.contentResolver.openInputStream(uri)?.use{it.bounded(SongText.LIMIT)}
                    val text=SongText.decode(checkNotNull(bytes))
                    val parsed=checkNotNull(SongText.parse(text))
                    check(folder().isDirectory||folder().mkdirs())
                    val out=android.util.AtomicFile(target)
                    val stream=out.startWrite()
                    try{stream.write(bytes);out.finishWrite(stream)}
                    catch(e:Exception){out.failWrite(stream);throw e}
                    parsed
                }.getOrNull()
            }
            if(original!=id)return@launch
            if(page==null){
                pad.toast("请选择 512 KB 以内的 LRC 或文本歌词")
                return@launch
            }
            read?.cancel();selection?.cancel()
            status(WordEdition(info,"已导入",page=page))
            pad.deck.settings=false
            pad.deck.lyrics(true)
            pad.toast(if(page.timed)"已导入同步歌词" else "已导入文本歌词，滑动查看")
        }
    }
    fun removeFile(){
        if(pad.store.sandbox)return
        val f=file()
        val original=id
        pad.ask("移除本曲导入的歌词？","保留原始文件，浮岛将恢复自动匹配。","移除"){
            pad.scope.launch{
                val ok=withContext(Dispatchers.IO){!f.exists()||f.delete()}
                if(original==id&&ok)load()
                else if(!ok)pad.toast("未能移除歌词")
            }
        }
    }
}
