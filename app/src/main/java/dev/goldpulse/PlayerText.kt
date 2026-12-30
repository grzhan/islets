package dev.goldpulse

import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.*

internal data class SongRow(val start:Int,val label:String)
internal data class SongLayout(val rows:List<SongRow>,val size:Float,val step:Float) {
    val height get()=size+(rows.size-1)*step
}

// Preserve original character indices for enhanced LRC. Prefer boundaries
// between words in Latin titles, and avoid a lone punctuation mark in CJK.
internal fun splitSongLine(raw:String,width:Float,size:Float,weight:Int,maxRows:Int,minimum:Float):SongLayout {
    val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    paint.typeface=Typeface.create(Typeface.SANS_SERIF,weight,false)
    val source=raw.replace('\n',' ').replace('\r',' ')
    val close="。，、！？：；）》】｣」』….,:;!?)"
    fun rows(at:Float,span:Float=width):List<SongRow>{
        paint.textSize=at
        val slices=ArrayList<SongRow>(maxRows)
        var i=0
        while(i<source.length){
            while(i<source.length&&source[i].isWhitespace())i++
            if(i==source.length)break
            if(slices.size>=maxRows){
                val last=slices.last()
                slices[slices.lastIndex]=SongRow(last.start,source.substring(last.start))
                break
            }
            val count=paint.breakText(source,i,source.length,true,span-.8f,null)
            var end=(i+max(1,count)).coerceAtMost(source.length)
            if(end<source.length){
                val ws=source.lastIndexOf(' ',end)
                val latin=source[end].code<0x300&&source[end-1].code<0x300
                if(latin&&ws>i+count*.47f)end=ws
                if(source[end] in close && end>i+1)end--
                if(source[end].isLowSurrogate()&&end>i+1)end--
            }
            if(end==i+1&&source[i].isHighSurrogate()&&end<source.length&&source[end].isLowSurrogate())end++
            slices+=SongRow(i,source.substring(i,end).trimEnd())
            i=end
        }
        return slices
    }
    var font=size
    var pieces=rows(size)
    while(font>minimum&&pieces.isNotEmpty()&&paint.measureText(pieces.last().label)>width){
        font=max(minimum,font-1.3f)
        pieces=rows(font)
    }
    if(pieces.size>1&&paint.measureText(pieces.last().label)<width*.67f){
        val balanced=paint.measureText(source)/pieces.size
        for(tolerance in listOf(1.065f,1.14f,1.22f)){
            val span=balanced*tolerance
            if(span>=width)break
            val candidate=rows(font,span)
            if(candidate.size==pieces.size&&paint.measureText(candidate.last().label)<=span+.5f){
                pieces=candidate
                break
            }
        }
    }
    return SongLayout(pieces,font,font+4.5f)
}

internal data class LineBlock(val title:SongLayout,val translation:SongLayout?){
    val height=title.height+(translation?.let{it.height+5.5f}?:0f)
    val distance=max(if(title.size>25f)60f else 51f,max(if(translation!=null)61f else 0f, height*.5f+34f)).coerceAtMost(69f)
}

internal class LineLayouts {
    private var active:Verse?=null
    private var large=false
    private var dual=false
    private var cached:LineBlock?=null

    fun resolve(verse:Verse?,big:Boolean,translate:Boolean):LineBlock? {
        if(verse==null || verse.text.isBlank())return null
        if(verse===active&&large==big&&dual==translate)return cached
        active=verse;large=big;dual=translate
        val other=if(translate&&verse.other.isNotBlank())splitSongLine(
            verse.other,423f,if(big)18.5f else 16.5f,555,2,14.5f)else null
        val main=splitSongLine(verse.text,423f,if(big)29f else 24f,716,
            if(other==null)3 else 2,if(big)20f else 17.5f)
        return LineBlock(main,other).also{cached=it}
    }
}
