package dev.goldpulse

import java.nio.charset.Charset
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

// Nothing in this file needs Android, wall time or a network connection.
internal data class SongInfo(
    val title:String,val artist:String,val album:String,val duration:Long
) {
    val length get()=duration.coerceAtLeast(0L)
    val eastAsian get()=(artist+title).any{it in '\u3040'..'\u30ff' || it in '\u3400'..'\u9fff' || it in '\uac00'..'\ud7af'}
    val searchable get()=title.length in 1..180 && artist.length in 1..140 &&
        duration in 10_000L..3_600_000L &&
        listOf(title,artist).none{it.contains("://") || it.lowercase(Locale.ROOT) in setOf("<unknown>","unknown","未知艺术家","未知歌手")}
}

internal data class WordCue(val at:Long,val endIndex:Int)
internal data class Verse(val at:Long,val text:String,val other:String="",val cues:List<WordCue> = emptyList())
internal data class SongPage(val lines:List<Verse>,val timed:Boolean) {
    fun indexAt(position:Long):Int {
        if(!timed)return -1
        var lo=0
        var hi=lines.size
        while(lo<hi){
            val mid=(lo+hi) ushr 1
            if(lines[mid].at<=position)lo=mid+1 else hi=mid
        }
        return lo-1
    }
    fun translated(by:SongPage?):SongPage {
        if(!timed || by==null || !by.timed)return this
        val merged=lines.map { main->
            if(main.text.isBlank()||main.other.isNotEmpty())return@map main
            val p=by.indexAt(main.at)
            val a=by.lines.getOrNull(p)
            val b=by.lines.getOrNull(p+1)
            val line=when{
                a==null->b
                b==null||main.at-a.at<=b.at-main.at->a
                else->b
            }
            if(line!=null && abs(line.at-main.at)<=450L && line.text!=main.text)
                main.copy(other=line.text) else main
        }
        return copy(lines=merged)
    }
}

internal object SongText {
    const val LIMIT=512*1024
    private const val MAX_LINES=2400
    private const val MAX_TEXT=420
    private const val CLOCK="""(?:(\d{1,2}):(?=\d{2}:\d{2}[.,]))?(\d{1,3}):([0-5]\d)(?:[.,:](\d{1,3}))?"""
    private val bracket=Regex("""\[$CLOCK]""")
    private val word=Regex("""<$CLOCK>""")
    private val offsetTag=Regex("""(?i)\[offset\s*:\s*([+-]?\d{1,7})\s*]""")
    private val attribute=Regex("""^\s*\[[a-zA-Z][a-zA-Z0-9_-]{0,22}\s*:[^]]*]\s*$""")
    private val notes=Regex("""(?i)</?(?:b|i|u|font(?:\s+[^<>]{1,120})?)>""")

    fun decode(raw:ByteArray):String {
        require(raw.size in 1..LIMIT)
        val charset=when{
            raw.size>=2&&raw[0]==(-1).toByte()&&raw[1]==(-2).toByte()->Charsets.UTF_16LE
            raw.size>=2&&raw[0]==(-2).toByte()&&raw[1]==(-1).toByte()->Charsets.UTF_16BE
            else->null
        }
        val text=if(charset!=null)String(raw,charset) else
            runCatching{raw.decodeToString(throwOnInvalidSequence=true)}.getOrElse{String(raw,Charset.forName("GB18030"))}
        require(text.count{it=='\u0000'||it=='\ufffd'}<=(text.length/100))
        return text.removePrefix("\ufeff")
    }

    private fun stamp(hit:MatchResult,offset:Long):Long {
        val p=hit.groupValues
        return (((p[1].toLongOrNull()?:0)*60+p[2].toLong())*60+p[3].toLong())*1000+
            p[4].padEnd(3,'0').toLong()-offset
    }

    fun parse(source:String?):SongPage? {
        if(source.isNullOrBlank()||source.length>LIMIT)return null
        val raw=source.removePrefix("\ufeff").replace("\u0000","")
        val offset=offsetTag.find(raw)?.groupValues?.get(1)?.toLongOrNull()?.coerceIn(-120000,120000)?:0L
        val timed=ArrayList<Verse>()
        val plain=ArrayList<Verse>()
        for(row in raw.lineSequence().take(MAX_LINES)){
            val clean=row.take(4096).trim()
            if(clean.isEmpty()||attribute.matches(clean))continue
            val input=notes.replace(offsetTag.replace(clean,""),"").trim()
            if(input.isEmpty())continue
            var pos=0
            val times=ArrayList<Long>(1)
            while(times.size<24){
                val tag=bracket.matchAt(input,pos)?:break
                times.add(stamp(tag,offset).coerceAtLeast(0L))
                pos=tag.range.last+1
                while(pos<input.length && input[pos].isWhitespace())pos++
            }
            val body=input.drop(pos).trim()
            if(times.isEmpty()){
                if(body.isNotBlank())plain.add(Verse(-1L,body.take(MAX_TEXT)))
                continue
            }
            val cues=ArrayList<WordCue>()
            var cursor=0
            var mark=times.first()
            val line=StringBuilder()
            for(tag in word.findAll(body).take(200)){
                line.append(body,cursor,tag.range.first)
                if(line.length>MAX_TEXT)break
                if(cursor<tag.range.first)cues.add(WordCue(mark,line.length))
                mark=stamp(tag,offset).coerceAtLeast(mark)
                cursor=tag.range.last+1
            }
            if(cursor<body.length && line.length<=MAX_TEXT){
                line.append(body.substring(cursor))
                if(cursor>0)cues.add(WordCue(mark,line.length))
            }
            val text=line.toString().trimEnd().take(MAX_TEXT)
            for(at in times){
                timed.add(Verse(at,text,cues=cues.filter{it.endIndex<=text.length}.map{it.copy(at=it.at+at-times[0])}))
                if(timed.size>=MAX_LINES)break
            }
            if(timed.size>=MAX_LINES)break
        }
        if(timed.none{it.text.isNotBlank()})return if(plain.isEmpty())null else SongPage(plain,false)
        val out=ArrayList<Verse>()
        for(line in timed.sortedBy{it.at}){
            val last=out.lastOrNull()
            if(last==null||last.at!=line.at){
                out+=line
            }else if(last.text.isBlank()){
                out[out.lastIndex]=line
            }else if(line.text.isNotBlank()&&line.text!=last.text&&last.other.isEmpty()){
                out[out.lastIndex]=last.copy(other=line.text)
            }
        }
        return SongPage(out,true)
    }
}

// Album credits and punctuation vary across catalogs. Keep version markers
// such as Live, Cover and Remix significant. A common title alone is never a hit.
internal object SongMatch {
    private val decoration=Regex("""(?i)\s*(?:[-–—]\s*)?[（(【]?(?:\d{4})?(?:电影|剧集|电视剧|动画|游戏|影视|网剧|综艺|TV动画|TVアニメ|《)[^()（）【】]{0,84}(?:主题曲|片头曲|主题歌|片尾曲|插曲|推广曲|宣传曲|印象曲|主題歌|オープニングテーマ)[）)】]?\s*$""")
    private val credit=Regex("""(?i)\s*(?:[（(]\s*)?(?:ft\.|feat\.|featuring)\s+.*$""")
    private val split=Regex("""(?i)\s+(?:&|and|x|with|feat\.?|ft\.?)\s+|[,、，/;；&]""")
    fun fold(s:String)=Normalizer.normalize(s.take(240),Normalizer.Form.NFKC).lowercase(Locale.ROOT).filter(Char::isLetterOrDigit)
    fun base(s:String)=decoration.replace(credit.replace(s.take(240),""),"").trim()
    fun names(s:String)=split.split(s.take(200)).filter{it.isNotBlank()}.map{it.trim()}.take(8)
    // More lenient for a manual picker than for automatic matching.
    fun related(a:SongInfo,b:SongInfo):Boolean {
        val first=fold(base(a.title))
        val second=fold(base(b.title))
        if(first.isBlank()||second.isBlank())return false
        if(first==second)return true
        val singers=names(a.artist).map(::fold).filter{it.isNotEmpty()}
        val same=names(b.artist).any{fold(it) in singers}
        return same && (first.startsWith(second)||second.startsWith(first))
    }
    // Some catalogs append a translated title or the name of a film.
    // Treat this only as a tie-break with matching primary artist, album,
    // and clock, never as permission to pick a different performance.
    private val alternate=Regex("""live|remix|mix|cover|instrumental|offvocal|karaoke|demo|acoustic|unplugged|edit|version|short|extended|speedup|spedup|slowed|remaster|rework|radio|symphonic|piano|clean|explicit|concert|reprise|reverb|nightcore|伴奏|现场|現場|翻唱|翻录|不插电|混音|纯音|純音|片段|加速|降调|慢速|变速|清唱|合唱|独唱|原唱|剪辑|重制|录音|卡拉|钢琴|演唱会|演唱會|ライブ|カバー|カラオケ|インスト|버전|라이브|版|^ver|ver$|^dj|^part\d|^\d+$""")
    private fun caption(a:SongInfo,b:SongInfo,first:String,second:String):Boolean{
        val small=if(first.length<second.length)first else second
        val big=if(first.length<second.length)second else first
        if(small.length<2||!big.startsWith(small))return false
        val suffix=big.drop(small.length)
        if(suffix.length<2||alternate.containsMatchIn(suffix))return false
        val raw=base(if(first.length<second.length)b.title else a.title)
        val splitAt=raw.indices.firstOrNull{i->
            !raw[i].isLetterOrDigit() && fold(raw.take(i))==small
        }
        return splitAt!=null&&raw.drop(splitAt).any{it in "([（【《〈［「—–-/／:：·『~～"} ||
            small.last().code<256 && suffix.first().code>=0x2e80 ||
            small.last().code>=0x2e80 && suffix.first().code<256
    }
    fun score(a:SongInfo,b:SongInfo):Int {
        val title=fold(base(a.title))
        val target=fold(base(b.title))
        if(title.isEmpty()||target.isEmpty())return 0
        val artist=fold(a.artist)
        val album=fold(a.album)
        val sameAlbum=album.isNotEmpty()&&album==fold(b.album)
        val full=artist.isNotEmpty()&&artist==fold(b.artist)
        val guests=names(b.artist).map(::fold).filter{it.isNotEmpty()}.toSet()
        val shared=full||names(a.artist).any{fold(it) in guests}
        val gap=abs(a.length-b.length)
        val known=a.length>0&&b.length>0
        if(!shared || known && gap>5500 || !known && !full && !sameAlbum)return 0
        if(title!=target){
            if(!full||!sameAlbum||!known||gap>1500L||!caption(a,b,title,target))return 0
            return 72
        }
        return (if(full)48 else 34)+(if(sameAlbum)12 else 0)+
            (if(!known)0 else if(gap<1200)20 else if(gap<3300)14 else 8)+
            (if(fold(a.title)==fold(b.title))16 else 9)
    }
}

internal fun playhead(position:Long,updated:Long,rate:Float,running:Boolean,length:Long,elapsed:Long):Long {
    val dt=if(running && position>=0 && rate.isFinite() && updated in 1L..elapsed)elapsed-updated else 0L
    val extra=if(dt>0) (dt*rate.toDouble().coerceIn(-32.0,32.0)).toLong() else 0L
    return (position.coerceIn(0L,Long.MAX_VALUE/2)+extra.coerceIn(-Long.MAX_VALUE/2,Long.MAX_VALUE/2))
        .coerceIn(0L,if(length>0)length else Long.MAX_VALUE)
}
