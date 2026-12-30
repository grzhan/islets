package dev.goldpulse

import java.nio.charset.Charset
import org.junit.Assert.*
import org.junit.Test

class MusicWordsTest {
    @Test fun introBlankBreaksAndMultipleTags(){
        val lrc="\ufeff[ar:海风]\r\n[00:20.9][00:01.000]第一行\r\n[00:01.0]译文\n[00:18.25]\n[00:25:01]尾声"
        val book=checkNotNull(SongText.parse(lrc))
        assertEquals(4,book.lines.size)
        assertEquals(-1,book.indexAt(999))
        assertEquals(0,book.indexAt(1000))
        assertEquals("译文",book.lines.first().other)
        assertEquals("",book.lines[book.indexAt(18250)].text)
        assertEquals(1,book.indexAt(20899))
        assertEquals(2,book.indexAt(20900))
        assertEquals(3,book.indexAt(25010))
        assertEquals(3,book.indexAt(123456789))
    }
    @Test fun wordAndLineTimesShiftTogether(){
        val doc=checkNotNull(SongText.parse("[offset:+150]\n[00:00.00]开场\n[00:02.15][01:12.15]<00:02.15>海<00:02.76>浪\n[01:02:03.405]尾音"))
        assertEquals(0L,doc.lines[0].at)
        assertEquals(listOf(WordCue(2000,1),WordCue(2610,2)),doc.lines[1].cues)
        assertEquals("海浪",doc.lines[2].text)
        assertEquals(72610L,doc.lines[2].cues.last().at)
        assertEquals(3723255L,doc.lines.last().at)
        assertEquals(1510L,SongText.parse("[offset:-510]\n[00:01]a")!!.lines[0].at)
    }
    @Test fun translationsUseTimesNotRowNumbers(){
        val a=SongText.parse("[00:01]A\n[00:10]B\n[00:20]C\n[00:30]D")!!
        val b=SongText.parse("[00:03.59]a\n[00:10.16]b\n[00:19.89]c\n[00:30.22]D")
        assertEquals(listOf("","b","c",""),a.translated(b).lines.map{it.other})
    }
    @Test fun plainTextAndInvalidFiles(){
        assertNull(SongText.parse(""))
        assertNull(SongText.parse("[ti:x]\n[ar:y]"))
        assertNull(SongText.parse("x".repeat(SongText.LIMIT+1)))
        for(set in listOf(Charsets.UTF_8,Charsets.UTF_16,Charset.forName("GB18030"))){
            val text="窗边\n沿海\n灯塔"
            val page=SongText.parse(SongText.decode(text.toByteArray(set)))!!
            assertFalse(page.timed)
            assertEquals("沿海",page.lines[1].text)
            assertEquals(-1,page.indexAt(4520))
        }
    }
    @Test fun credentialAndVersionGuard(){
        val t=SongInfo("曙光（电影《无眠》主题曲）","歌手 A / B","雨后",212300)
        assertTrue(SongMatch.score(t,t.copy(title="曙光",artist="歌手 A",duration=209000))>0)
        assertEquals(0,SongMatch.score(t,t.copy(title="曙光 (Live)")))
        assertEquals(0,SongMatch.score(t,t.copy(title="曙光",artist="歌手 A 的翻唱")))
        assertEquals(0,SongMatch.score(t,t.copy(duration=260300)))
        assertEquals(0,SongMatch.score(t,t.copy(artist="其他歌手")))
        assertTrue(t.searchable)
        assertFalse(t.copy(title="content://music/private").searchable)
        assertFalse(t.copy(artist="").searchable)
        assertFalse(t.copy(duration=0).searchable)
    }
    @Test fun albumAndClockCanConfirmASecondLanguageTitle(){
        val a=SongInfo("远方","歌者","录音室",220000L)
        val b=a.copy(title="远方（Far Away）",duration=221270L)
        assertTrue(SongMatch.score(a,b)>0)
        assertTrue(SongMatch.score(b,a)>0)
        assertTrue(SongMatch.score(a,a)>SongMatch.score(a,b))
        assertEquals(0,SongMatch.score(a,b.copy(album="别的专辑")))
        assertEquals(0,SongMatch.score(a,b.copy(duration=222100)))
        assertEquals(0,SongMatch.score(a,b.copy(artist="别的歌手")))
        for(s in listOf("现场版","Original Mix","Live","remix","Live in 2024","Remastered","Instrumental","伴奏","Off Vocal","カラオケ")){
            assertEquals(s,0,SongMatch.score(a,a.copy(title="远方 ($s)")))
        }
        assertEquals(0,SongMatch.score(a,a.copy(title="远方的灯塔")))
        assertTrue(SongMatch.related(a,a.copy(title="远方 - 现场版")))
        assertFalse(SongMatch.related(a,a.copy(title="故乡")))
    }
    @Test fun elapsedPlaybackNeverUsesWallTime(){
        assertEquals(8000L,playhead(3000,2000,2f,true,30000,4500))
        assertEquals(3000L,playhead(3000,2000,2f,false,30000,4500))
        assertEquals(3000L,playhead(3000,0,2f,true,30000,4500))
        assertEquals(0L,playhead(-1,100,1f,true,30000,4500))
        assertEquals(3000L,playhead(3000,9000,2f,true,30000,4500))
        assertEquals(30000L,playhead(29999,2000,2f,true,30000,4500))
        assertEquals(1000L,playhead(1000,2000,Float.NaN,true,30000,4500))
    }
}
