package dev.goldpulse

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.*

@Composable
internal fun PlayerGestures(pad:Pad,active:Boolean){
    val deck=pad.deck
    if(!active||!deck.loaded||deck.inSettings||deck.versions.isNotEmpty()||pad.edit!=null)return
    if(deck.canDrag){
        SeekTarget(deck,0,229,480,49,false)
        if(deck.look==PlayerLook.Vinyl&&!deck.inLyrics)SeekTarget(deck,127,75,109,150,true)
    }
    val page=deck.words.page
    if(deck.inLyrics&&page!=null){
        val book=deck.words
        Box(Modifier.offset(8.dp,59.dp).size(464.dp,171.dp).pointerInput(deck,page,book.big,book.bilingual){
            awaitEachGesture{
                val first=awaitFirstDown(requireUnconsumed=false)
                val y0=59f+first.position.y*171f/size.height
                val view=VerseView(deck,page,deck.position())
                val origin=view.focus
                var drag=false
                first.consume()
                do{
                    val point=awaitPointerEvent().changes.firstOrNull{it.id==first.id}?:break
                    if(point.isConsumed)break
                    val y=59f+point.position.y*171f/size.height
                    if(abs(y-y0)>8)drag=true
                    if(drag)book.browse(origin+((y0-y)/view.distance).roundToInt())
                    if(!point.pressed&&!drag){
                        if(book.browsing!=null&&first.position.x>size.width*.80f && y0<101f){
                            book.follow()
                        }else{
                            val i=view.nearest(y)
                            if(i in page.lines.indices)deck.jump(i)
                        }
                    }
                    point.consume()
                }while(point.pressed)
            }
        })
    }
}

@Composable
private fun SeekTarget(deck:PlayerDesk,left:Int,top:Int,width:Int,height:Int,arm:Boolean){
    val sequence=deck.serial
    Box(Modifier.offset(left.dp,top.dp).size(width.dp,height.dp).pointerInput(deck,sequence,arm){
        awaitEachGesture{
            val first=awaitFirstDown(requireUnconsumed=false)
            fun where(x:Float,y:Float):Float {
                val px=left+x*width/size.width
                val py=top+y*height/size.height
                return if(arm)armProgress(px,py) else ((px-25)/430).coerceIn(0f,1f)
            }
            val sx=first.position.x
            val sy=first.position.y
            val thumb=deck.length
            if(!deck.canDrag||sequence!=deck.serial||thumb<=0)return@awaitEachGesture
            var dragged=false
            first.consume()
            try{
                if(!arm)deck.preview(where(sx,sy))
                do{
                    val p=awaitPointerEvent().changes.firstOrNull{it.id==first.id}?:break
                    // Compose dispatches consumed releases when Android cancels a pointer.
                    if(p.isConsumed||sequence!=deck.serial||!deck.canDrag)break
                    if(hypot((p.position.x-sx)*width/size.width,(p.position.y-sy)*height/size.height)>4.5f)dragged=true
                    val f=where(p.position.x,p.position.y)
                    if(!arm||dragged)deck.preview(f)
                    p.consume()
                    if(!p.pressed){
                        if(arm&&!dragged)deck.setLook(PlayerLook.Poster)
                        else deck.seek((thumb*f.toDouble()).roundToLong())
                    }
                }while(p.pressed)
            }finally{
                if(deck.serial==sequence)deck.cancelSeek()
            }
        }
    })
}
