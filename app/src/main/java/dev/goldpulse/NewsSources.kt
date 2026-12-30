package dev.goldpulse

import java.net.URI
import java.time.LocalDateTime
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONObject

internal fun NewsStory.toRecord()=obj(
    "title" to title,"url" to url,"ms" to at,"from" to source,"summary" to summary,
    "image" to image,"section" to section,"scope" to scope,"featured" to featured
)
internal fun newsStory(row:JSONObject)=NewsStory(
    row.optString("title"),row.optString("url"),row.optLong("ms"),row.optString("from"),row.optString("summary"),
    row.optString("image"),row.optString("section"),row.optString("scope"),row.optBoolean("featured")
)

private val tagPattern=Regex("<[^>]{1,1024}>")
private val spacePattern=Regex("[\\s\\u00a0\\u3000]+")
private val leadPhoto=Regex("""<img\b[^>]{0,500}?\bsrc=["'](https://img\.ithome\.com/[^"']+)["']""")
private val imageHost=Regex("""p[1-5]\.img\.cctvpic\.com|img\.ithome\.com""")
private val storyHosts=setOf("news.cctv.com","photo.cctv.com","jingji.cctv.com","www.chinanews.com.cn","www.chinanews.com","www.ithome.com")
internal fun newsLink(url:String,image:Boolean=false):Boolean {
    if(!validHttps(url))return false
    val uri=URI(url)
    return uri.port in listOf(-1,443) && (if(image)imageHost.matches(uri.host) else uri.host in storyHosts)
}
private fun newsText(value:String,limit:Int):String {
    val clean=value.replace(tagPattern," ").replace("&nbsp;"," ").replace("&quot;","\"")
        .replace("&#39;","'").replace("&amp;","&").replace(spacePattern," ").trim()
    if(clean.length<=limit)return clean
    return clean.take(limit-1).trimEnd { it.isWhitespace() || it.isHighSurrogate() }+"…"
}

internal fun cctvStories(raw:String,channel:String):List<NewsStory> {
    // Parse only the JSON argument. Never evaluate the JSONP callback.
    val text=raw.trim().removeSuffix(";")
    require(text.startsWith("$channel(") && text.endsWith(")"))
    val articles=JSONObject(text.substring(channel.length+1,text.length-1)).getJSONObject("data").list("list")
    return articles.take(80).mapNotNull { row->
        val url=row.optString("url")
        val title=newsText(row.optString("title"),120)
        if(title.isBlank() || !newsLink(url))return@mapNotNull null
        val time=runCatching {
            LocalDateTime.parse(row.getString("focus_date").replace(' ','T')).atZone(shanghai).toInstant().toEpochMilli()
        }.getOrNull()?:return@mapNotNull null
        NewsStory(title,url,time,"央视网",newsText(row.optString("brief"),165),
            row.optString("image").takeIf { newsLink(it,true) }.orEmpty(),
            scope=if(channel=="world")"国际" else "国内",featured=true)
    }
}

internal fun wireStories(xml:String,source:String,section:String):List<NewsStory> {
    val tech=section=="科技"
    return rssEntries(xml,source,withSummary=true).mapNotNull { row->
        val url=row.getString("url")
        val at=row.optLong("ms")
        if(at<=0 || !newsLink(url))return@mapNotNull null
        val route=URI(url).path.split('/').getOrNull(1)
        val scope=when {
            route=="gj"->"国际"
            tech->""
            else->"国内"
        }
        val category=section.ifBlank { when(route) {
            "cj","gsztc"->"财经"
            "sh","fz"->"社会"
            "ty"->"体育"
            "cul"->"文化"
            else->""
        }}
        val html=row.optString("summary")
        val image=if(tech)leadPhoto.find(html)?.groupValues?.get(1)?.takeIf{newsLink(it,true)} else null
        NewsStory(newsText(row.getString("title"),120),url,at,if(tech)"IT之家" else "中新网",
            newsText(if(tech)html.substringBefore("</p>") else html,165),image.orEmpty(),category,scope,
            featured=source.endsWith("/importnews.xml"))
    }
}

private data class NewsSource(val url:String,val parse:(String)->List<NewsStory>)
private val newsSources=buildList {
    for(channel in listOf("china","world")){
        val url="https://news.cctv.com/2019/07/gaiban/cmsdatainterface/page/${channel}_1.jsonp"
        add(NewsSource(url){ cctvStories(it,channel) })
    }
    for((name,section) in listOf("importnews" to "","world" to "","finance" to "财经","society" to "社会","culture" to "文化","sports" to "体育")){
        val url="https://www.chinanews.com.cn/rss/$name.xml"
        add(NewsSource(url){ wireStories(it,url,section) })
    }
    val url="https://www.ithome.com/rss/"
    add(NewsSource(url){wireStories(it,url,"科技")})
}

internal fun newsRequest(previous:JSONObject?,fetch:(String)->String={download(it,768*1024,5500).decodeToString()})=
    Request("news/v1",10) {
        // On PICO, resolving hosts during process startup can cache negative DNS responses.
        val uptime=android.os.SystemClock.elapsedRealtime()-android.os.Process.getStartElapsedRealtime()
        if(uptime<1600L)delay(1600L-uptime)
        val gate=Semaphore(4)
        val results=coroutineScope {
            newsSources.map { source->async(Dispatchers.IO) {
                gate.withPermit {
                    try { Result.success(source.parse(fetch(source.url))) }
                    catch(e:CancellationException){throw e}
                    catch(e:Exception){Result.failure(e)}
                }
            }}.awaitAll()
        }
        if(results.all { it.isFailure })throw checkNotNull(results.first().exceptionOrNull())
        val now=System.currentTimeMillis()
        val parts=results.map { result->result.getOrNull().orEmpty().filter { it.at in (now-NEWS_DAY)..now } }
        val incoming=parts.flatten()
        check(incoming.isNotEmpty())
        val items=mergeNews(incoming,previous?.list().orEmpty().map(::newsStory),now)
        feedRows(items.map { it.toRecord() },"failed" to parts.count { it.isEmpty() })
    }
