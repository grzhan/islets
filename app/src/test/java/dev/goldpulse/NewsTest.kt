package dev.goldpulse

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class NewsTest {
    private val now=Instant.parse("2026-12-30T16:01:00Z").toEpochMilli()
    private fun story(title:String,at:Long=now,url:String=title)=NewsStory(title,url,at,"通讯社","摘要")

    @Test fun beijingMidnightAndRollingWindow(){
        val midnight=now-60000
        val all=listOf(story("未来",now+1),story("今天",midnight),story("昨晚",midnight-1),
            story("边界",now-NEWS_DAY),story("过期",now-NEWS_DAY-1))
        assertEquals("00:01",newsTime(now))
        assertEquals(midnight,newsMidnight(now))
        assertEquals(listOf("今天"),newsWindow(all,now,false).map{it.title})
        assertEquals(listOf("今天","昨晚","边界"),newsWindow(all,now,true).map{it.title})
    }
    @Test fun duplicateReportsAndPartialUpdate(){
        val old=story("上海航线开通",now-1200,"a")
        val latest=story("上海航线，开通！",now-100,"b").copy(featured=true)
        val kept=story("昨日晚间消息",now-100000)
        val incoming=listOf(old,latest,latest.copy(title="改标题"),story("还未发布",now+1))
        assertEquals(listOf(latest,kept),mergeNews(incoming,listOf(old,kept,story("很早",now-NEWS_DAY-1)),now))
        assertEquals(240,mergeNews(List(300){story("新闻$it",now-it)},emptyList(),now).size)
    }
    @Test fun combinedFiltersAndPublisherLabels(){
        val cn=story("深圳举办人工智能展")
        val world=story("德国科学家公布研究成果").copy(scope="国际")
        val sport=story("上海体育文化节开幕").copy(section="文化")
        val items=listOf(cn,world,sport)
        assertEquals(listOf(cn),newsOrder(items,"科技").filter{it.inRegion("广东")})
        assertEquals(listOf(world),newsOrder(items,"科技").filter{it.inRegion("国际")})
        assertTrue(world.inRegion("欧洲"))
        assertTrue(cn.inRegion("国内"))
        assertFalse(sport.inRegion("广东"))
        assertEquals(listOf(sport),newsOrder(items,"文化"))
        assertTrue(newsOrder(items,"财经").isEmpty())
    }
    @Test fun regionTotalsIncludeUnspecifiedStoriesAndAllowMultipleMentions(){
        val unmarked=story("新一代芯片发布")
        val local=story("内蒙古开行首趟旅游列车")
        val joint=story("广东与德国企业联合开发机器人").copy(scope="国际")
        val items=listOf(unmarked,local,joint)
        assertEquals(listOf(3,1,1,1),newsScopes.map { region->items.count { it.inRegion(region) } })
        assertTrue(unmarked.inRegion("未标明"))
        assertEquals(listOf("内蒙古"),local.places)
        assertTrue(joint.inRegion("广东") && joint.inRegion("欧洲"))
    }
    @Test fun leadSelectionWithoutLosingTheTimeline(){
        val stories=listOf(story("即时动态"),story("要闻",now-30000).copy(featured=true),
            story("首图",now-50000).copy(featured=true,image="photo"),
            story("旧图片",now-14400000).copy(featured=true,image="yesterday"))
        assertEquals("首图",newsOrder(stories,"焦点").first().title)
        assertEquals(stories.toSet(),newsOrder(stories,"焦点").toSet())
        assertEquals(stories,newsOrder(stories,"最新"))
        assertEquals("即时动态",newsOrder(listOf(stories.first(),stories.last()),"焦点").first().title)
    }
}
