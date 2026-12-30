package dev.goldpulse

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.util.LruCache
import androidx.compose.runtime.*
import java.nio.ByteBuffer
import kotlinx.coroutines.*
import org.json.JSONObject

internal class NewsDesk(private val pad:Pad) {
    private val prefs=pad.store.newsPreferences
    var region by mutableStateOf(prefs.s("region","全部"))
        private set
    var channel by mutableStateOf(prefs.s("channel").takeIf { it in newsChannels }?:"焦点")
        private set
    var rolling by mutableStateOf(false)
    var query by mutableStateOf("")
    var page by mutableIntStateOf(0)
    var choosingPage by mutableStateOf(false)
    var regions by mutableStateOf(false)
    var regionPage by mutableIntStateOf(0)
    var readingList by mutableStateOf(false)
    var savedPage by mutableIntStateOf(0)
    var saved by mutableStateOf(prefs.rows("saved").map(::newsStory))
        private set
    val read=mutableStateMapOf<String,Boolean>()
    // Pin the article and its neighbours while the background fetch replaces the live page.
    var reading by mutableStateOf<List<NewsStory>>(emptyList())
        private set
    var index by mutableIntStateOf(0)
        private set
    private var cached:JSONObject?=null
    private var items=listOf<NewsStory>()
    private val thumbnails=LruCache<String,Bitmap>(6)
    var cover by mutableStateOf<Pair<String,Bitmap>?>(null)
        private set

    fun items():List<NewsStory> {
        val data=pad.d.sub("feed")
        if(cached!==data){
            items=data?.list().orEmpty().map(::newsStory)
            cached=data
        }
        return items
    }
    fun stories(now:Long,byRegion:String=region):List<NewsStory> {
        val all=newsWindow(items(),now,rolling)
        val filtered=all.filter {
            it.inRegion(byRegion) && (query.isBlank() || it.title.contains(query,true) ||
                it.summary.contains(query,true) || it.source.contains(query,true))
        }
        return newsOrder(filtered,channel)
    }
    fun filter(byChannel:String=channel,byRegion:String=region) {
        channel=byChannel;region=byRegion;regions=false;page=0
        prefs.set("channel" to channel,"region" to region)
    }
    fun setWindow(recent:Boolean) {
        rolling=recent;page=0
    }
    fun search() {
        pad.edit=Draft("搜索新闻",query,32,hint="输入标题、摘要关键词或来源，留空可清除"){
            query=it.trim();page=0;null
        }
    }
    fun open(list:List<NewsStory>,position:Int) {
        index=position
        reading=list
        read[list[position].url]=true
    }
    fun closeArticle(now:Long,capacity:Int) {
        val rows=if(readingList)saved else stories(now)
        val position=rows.indexOfFirst { it.url==reading[index].url }
        val current=(if(position>=0)position else index.coerceAtMost(rows.lastIndex).coerceAtLeast(0))/capacity
        if(readingList)savedPage=current else page=current
        reading=emptyList()
    }
    fun bookmark(story:NewsStory) {
        val next=if(saved.any{it.url==story.url})saved.filterNot{it.url==story.url} else {
            if(saved.size>=40){pad.toast("稍后读已满，请先移除一篇");return}
            listOf(story)+saved
        }
        saved=next
        prefs.set("saved" to next.map { it.toRecord() })
    }
    suspend fun loadImage(url:String) {
        if(pad.store.sandbox || !newsLink(url,true))return
        val bitmap=thumbnails[url]?:withContext(Dispatchers.IO) {
            try {
                val bytes=download(url,1536*1024,4500)
                imageFrom(ImageDecoder.createSource(ByteBuffer.wrap(bytes)),440).takeIf { it.width>=100 && it.height>=55 }
            } catch(e:CancellationException){throw e}
            catch(_:Exception){null}
        }?:return
        thumbnails.put(url,bitmap)
        cover=url to bitmap
    }

    fun sample(now:Long) {
        check(pad.store.sandbox)
        val start=newsMidnight(now)
        val rows=listOf(
            Triple("新一代海洋观测卫星升空，全球海洋有了立体地图","科技","国内"),
            Triple("上海港新增两条直航航线，连接东南亚港口","财经","国内"),
            Triple("多国研究团队公布深海珊瑚礁保护计划","社会","国际"),
            Triple("北京城市博物馆开启周末夜游季","文化","国内"),
            Triple("广州马拉松公布新赛道，沿江路段首次开放","体育","国内"),
            Triple("长三角铁路增开多趟周末夜间列车","社会","国内")
        ).mapIndexed { i,(title,section,scope)->
            NewsStory(title,"https://example.com/$i",maxOf(start,now-(i*27+3)*MINUTE),"示例快讯",
                if(i==0)"卫星将从不同角度观测海面高度、海温与洋流。科研团队将用这些数据追踪海洋环境变化，为海上航行和沿海防灾提供参考。" else "这是用于展示阅读效果的示例内容。",
                section=section,scope=scope,featured=i==0).toRecord()
        }
        pad.d.set("feed" to feedRows(rows))
    }
}
