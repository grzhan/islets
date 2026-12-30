package dev.goldpulse

import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.net.ssl.HttpsURLConnection
import kotlin.math.*
import kotlin.random.Random

internal data class WordEdition(
    val song:SongInfo, val source:String, val remoteId:Long=0,
    val page:SongPage?=null, val instrumental:Boolean=false
) {
    val label get()=when {
        instrumental->"纯音乐"
        page?.timed==true->if(page.lines.any{it.other.isNotEmpty()})"双语同步" else "同步歌词"
        page!=null->"纯文本"
        else->"点选查看"
    }
}
internal data class SearchPages(
    val best:WordEdition?, val choices:List<WordEdition>, val failed:Boolean=false
)

internal interface SongCatalog {
    fun clear()
    suspend fun retrieve(edition:WordEdition):WordEdition
    suspend fun lookup(info:SongInfo,full:Boolean=false,refresh:Boolean=false):SearchPages
}

// The search sends a song title and artist. Album and duration break ties locally.
// Keep online text in a small process-local cache. Never store a listening log.
internal class SongShelf(private val enabled:()->Boolean):SongCatalog {
    private data class Entry(val until:Long,val pages:SearchPages,val full:Boolean)
    private val cache=linkedMapOf<SongInfo,Entry>()
    private val lock=Mutex()
    private val next=mutableMapOf<String,Long>()
    private val netease="网易云音乐"
    private val lrclib="LRCLIB"
    private val empty=SearchPages(null,emptyList())
    private var generation=0

    @Synchronized override fun clear() {cache.clear();generation++}
    @Synchronized private fun cached(info:SongInfo,full:Boolean):SearchPages? {
        val data=cache[info]?:return null
        if(data.until<=SystemClock.elapsedRealtime() || (full&&!data.full))return null
        return data.pages
    }
    @Synchronized private fun save(info:SongInfo,report:SearchPages,full:Boolean,epoch:Int){
        if(generation!=epoch)return
        val ttl=when{
            report.best!=null->90*60_000L
            report.failed->30_000L
            else->300_000L
        }
        cache[info]=Entry(SystemClock.elapsedRealtime()+ttl,report,full)
        while(cache.size>12)cache.remove(cache.keys.first())
    }
    // Serialise requests per app, including when a group and a standalone
    // window are being swapped. A cancelled window cannot start a fallback.
    private suspend fun request(address:String):String {
        val url=URL(address)
        val host=url.host
        val wait=(next[host]?:0)-SystemClock.elapsedRealtime()
        if(wait>1550L)throw IOException("cooldown")
        if(wait>0)delay(wait)
        currentCoroutineContext().ensureActive()
        if(!enabled())throw CancellationException("Lyrics disabled")
        val c=url.openConnection() as HttpsURLConnection
        try {
            c.useCaches=false
            c.instanceFollowRedirects=false
            c.connectTimeout=4100
            c.readTimeout=5900
            c.setRequestProperty("Accept","application/json")
            c.setRequestProperty("User-Agent","Islets/4.4.0 (android-app://dev.goldpulse)")
            val code=c.responseCode
            if(code==429 || code==503){
                val h=c.getHeaderField("Retry-After").orEmpty().trim()
                val seconds=h.toLongOrNull()?:runCatching{
                    val ts=ZonedDateTime.parse(h,DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli()
                    (ts-System.currentTimeMillis()+999)/1000
                }.getOrDefault(60L)
                val backoff=seconds.coerceIn(2L,31_536_000L)*1000L
                next[host]=SystemClock.elapsedRealtime()+backoff+Random.nextLong(backoff/6+1)
            }
            if(code==404)return ""
            if(code!=200 || c.contentLengthLong>2_097_152L)throw IOException("service")
            return c.inputStream.use { it.bounded(2_097_152).decodeToString() }
        }finally{
            next[host]=max(next[host]?:0L,SystemClock.elapsedRealtime()+315L)
            c.disconnect()
        }
    }

    private suspend fun neteaseList(info:SongInfo,titleOnly:Boolean):List<WordEdition>{
        val key=SongMatch.base(info.title)+if(titleOnly)"" else " "+(SongMatch.names(info.artist).firstOrNull()?:info.artist)
        val data=request("https://music.163.com/api/search/get/web?s=${enc(key)}&type=1&limit=12&offset=0")
        if(data.isEmpty())return emptyList()
        val doc=JSONObject(data)
        if(doc.optInt("code")!=200)throw IOException("search")
        val songs=doc.optJSONObject("result")?.optJSONArray("songs")?:return emptyList()
        return buildList {
            for(i in 0 until min(12,songs.length())){
                val obj=songs.optJSONObject(i)?:continue
                val id=obj.optLong("id")
                val people=obj.optJSONArray("artists")?:continue
                val singer=(0 until min(people.length(),8)).mapNotNull{people.optJSONObject(it)?.optString("name")}
                    .joinToString(" / ").take(160)
                val track=SongInfo(obj.optString("name").take(180),singer,
                    obj.optJSONObject("album")?.optString("name").orEmpty().take(160),obj.optLong("duration"))
                if(id>0 && track.title.isNotBlank())add(WordEdition(track,netease,id))
            }
        }
    }

    private suspend fun neteaseWords(item:WordEdition):WordEdition {
        require(item.remoteId>0)
        val data=request("https://music.163.com/api/song/lyric?id=${item.remoteId}&lv=-1&tv=-1")
        if(data.isEmpty())return item
        val doc=JSONObject(data)
        if(doc.optInt("code")!=200)throw IOException("words")
        val page=SongText.parse(doc.optJSONObject("lrc")?.optString("lyric"))
        val translated=SongText.parse(doc.optJSONObject("tlyric")?.optString("lyric"))
        val musicOnly=doc.optBoolean("nolyric")||page?.lines?.singleOrNull{it.text.isNotBlank()}?.text?.contains("纯音乐，请欣赏")==true
        return item.copy(page=if(musicOnly)null else page?.translated(translated),instrumental=musicOnly)
    }
    private fun libraryEntry(doc:JSONObject):WordEdition? {
        fun get(field:String)=if(doc.isNull(field))"" else doc.optString(field)
        val title=get("trackName").ifBlank{get("name")}
        val singer=get("artistName")
        val duration=doc.optDouble("duration",0.0)
        if(title.isBlank()||singer.isBlank()|| !duration.isFinite()||duration !in 0.0..7200.0)return null
        val raw=get("syncedLyrics").takeIf{it.isNotBlank()}?:get("plainLyrics")
        val page=SongText.parse(raw)
        val musicOnly=doc.optBoolean("instrumental")
        if(page==null&&!musicOnly)return null
        return WordEdition(SongInfo(title.take(180),singer.take(160),get("albumName").take(160),(duration*1000).roundToLong()),
            lrclib,doc.optLong("id"),page,musicOnly)
    }

    private suspend fun libraryList(info:SongInfo,titleOnly:Boolean):List<WordEdition>{
        val track=enc(SongMatch.base(info.title))
        val extra=if(titleOnly)"" else "&artist_name="+enc(SongMatch.names(info.artist).firstOrNull()?:info.artist)
        val data=request("https://lrclib.net/api/search?track_name=$track$extra")
        if(data.isEmpty())return emptyList()
        val a=JSONArray(data)
        return (0 until min(20,a.length())).mapNotNull{a.optJSONObject(it)?.let(::libraryEntry)}
    }

    override suspend fun retrieve(edition:WordEdition):WordEdition=withContext(Dispatchers.IO){
        if(edition.source==netease&&edition.page==null&&!edition.instrumental)lock.withLock{neteaseWords(edition)}
        else edition
    }

    override suspend fun lookup(info:SongInfo,full:Boolean,refresh:Boolean):SearchPages=withContext(Dispatchers.IO){
        if(!enabled()||!info.searchable)return@withContext empty
        val epoch=synchronized(this@SongShelf){generation}
        lock.withLock {
            if(!enabled())return@withLock empty
            if(!refresh)cached(info,full)?.let{return@withLock it}
            val found=linkedMapOf<Pair<String,Long>,WordEdition>()
            var error=false
            fun collect(items:List<WordEdition>) {
                for(entry in items)found[entry.source to entry.remoteId]=entry
            }
            fun rank(ed:WordEdition)=SongMatch.score(info,ed.song)
            fun best()=found.values.filter{(it.page!=null||it.instrumental)&&rank(it)>0}
                .maxByOrNull{rank(it)+(if(it.page?.timed==true)36 else 0)}
            suspend fun visit(provider:String,onlyTitle:Boolean=false){
                currentCoroutineContext().ensureActive()
                try{
                    if(provider==netease){
                        val items=neteaseList(info,onlyTitle)
                        collect(items)
                        val candidate=items.maxByOrNull(::rank)
                        if(candidate!=null&&rank(candidate)>0)collect(listOf(neteaseWords(candidate)))
                    }else collect(libraryList(info,onlyTitle))
                }catch(cancel:CancellationException){throw cancel}
                catch(_:Exception){error=true}
            }
            val first=if(info.eastAsian)netease else lrclib
            visit(first)
            if(full||best()?.page?.timed!=true && best()?.instrumental!=true)
                visit(if(first==lrclib)netease else lrclib)
            if(full && found.values.none{it.source==lrclib&&rank(it)>0})visit(lrclib,true)
            if(full && found.values.none{it.source==netease&&rank(it)>0})visit(netease,true)
            val chosen=best()
            // Never automatically switch to an unrelated cover or similarly named song.
            // Alternate releases remain available through the explicit version picker.
            val order=found.values.filter{SongMatch.related(info,it.song)}.sortedByDescending{
                rank(it)*1000+(if(it.page?.timed==true)300 else 0)-min(299L,abs(it.song.length-info.length)/1000)
            }
            val options=(listOfNotNull(chosen)+order).distinctBy{it.source to it.remoteId}.take(16)
            currentCoroutineContext().ensureActive()
            SearchPages(chosen,options,error).also{save(info,it,full,epoch)}
        }
    }
}
