package dev.goldpulse

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val newsChannels=listOf("焦点","最新","财经","科技","社会","文化","体育")
internal val newsScopes=listOf("全部","国内","国际","未标明")
internal const val NEWS_DAY=86_400_000L
private val newsZone=ZoneId.of("Asia/Shanghai")
private val newsClock=DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT).withZone(newsZone)
internal fun newsDate(ms:Long):LocalDate=Instant.ofEpochMilli(ms).atZone(newsZone).toLocalDate()
internal fun newsTime(ms:Long):String=newsClock.format(Instant.ofEpochMilli(ms))
internal fun newsMidnight(ms:Long)=newsDate(ms).atStartOfDay(newsZone).toInstant().toEpochMilli()

// Regions are facets of the headline, not the location of the publisher, reporter or reader.
private val provinces=listOf(
    "北京","天津","上海","重庆","香港","澳门","台湾 台北 高雄 台中",
    "河北 石家庄 雄安 唐山","山西 太原","辽宁 沈阳 大连","吉林 长春","黑龙江 哈尔滨",
    "江苏 南京 苏州 无锡 常州 南通","浙江 杭州 宁波 温州 义乌","安徽 合肥","福建 福州 厦门 泉州",
    "江西 南昌","山东 济南 青岛 烟台","河南 郑州 洛阳","湖北 武汉 宜昌","湖南 长沙",
    "广东 广州 深圳 珠海 东莞 佛山 汕头","海南 海口 三亚","四川 成都 绵阳","贵州 贵阳",
    "云南 昆明","陕西 西安","甘肃 兰州","青海 西宁","内蒙古 呼和浩特 包头","广西 南宁 桂林",
    "西藏 拉萨","宁夏 银川","新疆 乌鲁木齐 喀什"
).map { it.split(' ') }
private val worldRegions=listOf(
    "亚洲 日本 韩国 朝鲜 蒙古 印度 巴基斯坦 孟加拉 泰国 老挝 越南 新加坡 马来西亚 印尼 菲律宾 柬埔寨 缅甸 尼泊尔 哈萨克斯坦 阿富汗 东京 首尔 曼谷",
    "中东 伊朗 以色列 巴勒斯坦 加沙 黎巴嫩 叙利亚 伊拉克 沙特 也门 卡塔尔 阿联酋 土耳其 阿曼 霍尔木兹",
    "欧洲 英国 法国 德国 意大利 西班牙 俄罗斯 乌克兰 波兰 芬兰 瑞典 挪威 荷兰 瑞士 丹麦 葡萄牙 希腊 比利时 奥地利 欧盟 伦敦 巴黎 莫斯科",
    "美洲 美国 加拿大 巴西 墨西哥 阿根廷 智利 古巴 委内瑞拉 哥伦比亚 秘鲁 纽约 华盛顿 美联储 白宫 美股",
    "非洲 埃及 苏丹 肯尼亚 埃塞俄比亚 摩洛哥 尼日利亚 刚果 索马里",
    "大洋洲 澳大利亚 澳洲 新西兰 斐济 悉尼 墨尔本"
).map { it.split(' ') }
private fun List<List<String>>.matching(title:String)=filter { names->names.any { title.contains(it) } }.map { it.first() }
private val topics=listOf(
    "体育" to "体育|运动员|联赛|世界杯|奥运|足球|篮球|网球|乒乓|羽毛球|马拉松|锦标赛|冠军|CBA|NBA",
    "科技" to "科技|科学|航天|卫星|空间站|人工智能|芯片|机器人|量子|天文|AI|互联网|大模型|算力|火箭|半导体|科研",
    "财经" to "财经|金融|经济|央行|货币|银行|财政|市场|消费|利率|债券|贸易|关税|股市|股指|股价|收盘|融资|基金|进出口|外汇|投资|能源|油价|金价|GDP",
    "文化" to "文化|艺术|文物|遗址|电影|文学|博物馆|非遗|展览|演出|歌剧|春晚|舞剧",
    "社会" to "社会|民生|医疗|健康|警方|天气|冷空气|气温|高铁|铁路|出行|假期|养老|教育|交通|地震|台风|暴雨|降雪|旅游"
).map { it.first to Regex(it.second,RegexOption.IGNORE_CASE) }

internal data class NewsStory(
    val title:String,val url:String,val at:Long,val source:String,val summary:String,
    val image:String="",val section:String="",val scope:String="",val featured:Boolean=false
) {
    val places:List<String> by lazy { provinces.matching(title)+worldRegions.matching(title.replace("内蒙古","")) }
    val area:String by lazy {
        scope.ifBlank {
            when {
                places.any { name->provinces.any { it.first()==name } } || "中国" in title || "我国" in title || "国产" in title ->"国内"
                places.isNotEmpty() ->"国际"
                else ->""
            }
        }
    }
    val topic:String by lazy { section.ifBlank { topics.firstOrNull { it.second.containsMatchIn(title) }?.first.orEmpty() } }
    val label get()=topic.ifBlank { area.ifBlank { "综合" } }
    fun inRegion(region:String)=when(region){
        "全部"->true
        "未标明"->area.isEmpty()
        else->area==region || region in places
    }
}

private val punctuation=Regex("[^\\p{L}\\p{N}]")
internal fun mergeNews(incoming:List<NewsStory>,cached:List<NewsStory>,now:Long):List<NewsStory> {
    val seenUrls=hashSetOf<String>()
    val seenTitles=hashSetOf<String>()
    // Keep the editorial selection on duplicate wire stories. Never replace a current link with a stale one.
    return (incoming.sortedByDescending { it.featured }+cached).filter {
        it.at in (now-NEWS_DAY)..now && it.title.isNotBlank() && it.url.isNotBlank() &&
            seenUrls.add(it.url) && seenTitles.add(it.title.lowercase().replace(punctuation,""))
    }.sortedByDescending { it.at }.take(240)
}

internal fun newsWindow(items:List<NewsStory>,now:Long,rolling:Boolean):List<NewsStory> {
    val since=if(rolling)now-NEWS_DAY else newsMidnight(now)
    return items.filter { it.at in since..now }
}

// The front page mixes the publishers' lead stories and fresh reports from different desks.
// The other channels always preserve descending publication time.
internal fun newsOrder(items:List<NewsStory>,channel:String):List<NewsStory> {
    if(channel=="最新")return items
    if(channel!="焦点")return items.filter { it.topic==channel }
    if(items.isEmpty())return items
    val front=linkedSetOf<NewsStory>()
    val fresh=items.takeWhile { items.first().at-it.at<=3_600_000L*3 }
    front+=fresh.firstOrNull { it.featured && it.image.isNotEmpty() }
        ?:fresh.firstOrNull { it.featured }?:items.first()
    val sections=mutableSetOf(front.first().label)
    for(story in fresh.sortedByDescending { it.featured }){
        if(sections.add(story.label))front+=story
        if(front.size>=4)break
    }
    front+=items
    return front.toList()
}
