package dev.goldpulse

import android.graphics.*
import kotlin.math.*

// Hit testing and text layout share the same scroll interpolation. Never
// invent timestamps for lyrics supplied as plain text.
internal class VerseView(deck:PlayerDesk,val page:SongPage,pos:Long) {
    val time=pos+deck.words.adjustment
    val live=page.indexAt(time)
    val manual=deck.words.browsing!=null
    val focus=(deck.words.browsing?:live).coerceIn(if(page.timed)-1 else 0,page.lines.lastIndex)
    val line=page.lines.getOrNull(focus)
    val large=deck.words.big
    val block=deck.words.blocks.resolve(line,large,deck.words.bilingual)
    val distance=block?.distance?:if(large)60f else 51f
    private val phase=if(page.timed && !manual && line!=null && focus>=0 && deck.running && deck.scrubbing==null){
        val t=((time-line.at)/320f).coerceIn(0f,1f)
        t*t*(3-2*t)
    }else 1f
    private val shift=(1f-phase)*distance
    val weight=phase
    fun center(i:Int)=145f+shift+(i-focus)*distance
    fun nearest(y:Float)=focus+((y-145f-shift)/distance).roundToInt()
}

internal fun PlayerPanel.verses()=with(face){
    val page=words.page
    if(page==null){
        val hint=when(words.state){
            WordsState.Loading->"正在查找歌词"
            WordsState.Disabled->"自动补全已关闭"
            WordsState.Offline->"歌词服务暂时不可用"
            WordsState.Private->"播放来源未提供歌词"
            WordsState.Instrumental->"纯音乐"
            else->"未找到匹配的歌词"
        }
        for(i in -3..3){
            val h=if(words.state==WordsState.Loading)4f+17f*abs(sin(i*1.02+now*.0064)).toFloat() else
                listOf(5f,13f,22f,10f,20f,13f,5f)[i+3]
            line(240f+i*6.2f,99f-h*.5f,240f+i*6.2f,99f+h*.5f,accent,3.5f)
        }
        middle(hint,149,22,fg)
        if(words.state==WordsState.Loading)middle("播放和切歌不受影响",184,16,sub)
        else{
            when(words.state){
                WordsState.Offline->pill("重试",86,170,150,true){words.retry()}
                WordsState.Private,WordsState.Disabled->pill("歌词设置",86,170,150){deck.settings=true}
                else->pill("换版本",86,170,150){words.alternate()}
            }
            pill("导入歌词",244,170,150){words.importFile()}
        }
        return@with
    }
    val view=VerseView(deck,page,pos)
    clip(11f,59f,458f,171f,13f)
    val posX=27f
    val liveHeight=if(view.large)29f else 24f
    val width=423f
    val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    val block=view.block
    for(i in view.focus-3..view.focus+3){
        if(i<0 && (i< -1||!page.timed||view.focus>=0&&page.lines.first().at<3000))continue
        if(i>page.lines.lastIndex)continue
        val offset=i-view.focus
        val cy=view.center(i)
        if(cy<40f||cy>260f)continue
        val verse=page.lines.getOrNull(i)
        val primary=verse?.text?.ifBlank{null}?:when{
            i<0->"前奏"
            i==page.lines.lastIndex->"尾奏"
            else->"间奏"
        }
        val k=when{
            offset==0->view.weight
            offset== -1->1-view.weight
            else->0f
        }
        val row=(if(view.large)20f else 17f)
        val size=row+(liveHeight-row)*k
        val alpha=if(offset==0)1f else (1f-.0088f*abs(cy-145f)).coerceIn(.15f,.78f)
        val tint=fade(fg,(255f*(alpha+(1f-alpha)*k)).roundToInt())
        if(offset!=0){
            fitText(primary,posX,cy+size*.34f,if(view.manual&&cy<101f)344f else width,size,tint,510+(k*205).roundToInt())
            continue
        }
        if(block==null){
            fitText(primary,posX,cy+size*.34f,width,size,tint,685)
            continue
        }
        val active=i==view.live&&page.timed
        val marks=if(active)verse?.cues.orEmpty() else emptyList()
        val end=marks.lastOrNull{it.at<=view.time}?.endIndex?:0
        val main=block.title
        val top=cy-block.height*.5f
        val actual=main.size*(.94f+.06f*k)
        val base=top+main.size*.84f
        for((j,slice) in main.rows.withIndex()){
            val y=base+j*main.step
            paint.textSize=actual
            paint.typeface=Typeface.create(Typeface.SANS_SERIF,716,false)
            val run=slice.label
            if(marks.isEmpty()||paint.measureText(run)>width){
                fitText(run,posX,y,width,actual,tint,716)
                continue
            }
            val offsetInRun=(end-slice.start).coerceIn(0,run.length)
            if(offsetInRun<run.length)text(run,posX,y,actual,fade(fg,126),716)
            if(offsetInRun>0){
                g.save()
                g.clipRect(posX-2f,y-actual*1.3f,posX+paint.measureText(run,0,offsetInRun)+.72f,y+actual*.36f)
                text(run,posX,y,actual,fg,716)
                g.restore()
            }
        }
        block.translation?.let{extra->
            val y=top+main.height+5.5f+extra.size*.84f
            extra.rows.forEachIndexed{j,r->fitText(r.label,posX,y+j*extra.step,width,extra.size,sub,555)}
        }
    }
    if(view.manual&&page.timed){
        box(379,63,81,35,fg,18)
        middle("跟随",86,15,if(dark)col("24242A")else Color.WHITE,75,420)
    }
    g.restore()
    val fixed=when{
        !page.timed->"纯文本 · 滑动查看"
        view.manual->"点句跳转"
        words.adjustment!=0->if(words.adjustment>0)"提前 "+fmt(words.adjustment/1000.0,1)+" 秒" else
            "延后 "+fmt(-words.adjustment/1000.0,1)+" 秒"
        else->words.choice?.source.orEmpty()
    }
    if(deck.scrubbing==null)middle(fixed,268,13,low,188)
}
