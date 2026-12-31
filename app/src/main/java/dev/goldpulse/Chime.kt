package dev.goldpulse

import android.os.SystemClock
import kotlinx.coroutines.*

internal val Record.songIndex get()=n("song").coerceIn(0,3)
internal val Record.chimeScore get()=Chime.tunes.getOrNull(songIndex)
    ?:s("custom").takeIf(Chime::valid)?:Chime.tunes.first()
internal val Record.beatMs get()=Chime.speeds[n("tempo",1).coerceIn(0,2)]
private fun bell(index:Int)=Note(pitch(index)*2,1360,bell=true)

internal fun Pad.stopChime(){
    if(store.activeChime===this)store.activeChime=null
    sequenceJob?.cancel()
    sequenceJob=null
    synth.stop()
    v.set("playing" to false)
}
internal fun Pad.wind(){
    if(store.sandbox)return
    store.activeChime?.takeIf {it!==this}?.stopChime()
    stopChime()
    store.activeChime=this
    val book=store.record(123)
    val step=book.beatMs
    val score=book.chimeScore
    val cue=buildList {
        repeat(4){bar->score.forEachIndexed { i,key->
            key.digitToIntOrNull()?.let {add(SoundCue(step*(16*bar+i),bell(it)))}
        }}
    }
    v.set("playing" to true,"start" to SystemClock.elapsedRealtime(),"step" to step,"score" to score)
    synth.once(cue)
    sequenceJob=scope.launch {
        delay(64L*step)
        if(store.activeChime===this@wind)store.activeChime=null
        v.set("playing" to false)
    }
}
internal fun Pad.toggleChime(){ if(v.b("playing"))stopChime() else wind() }
internal fun Face.chimeCard(){
    val on=v.b("playing")
    val step=if(on)v.n("step") else d.beatMs
    val pos=if(on)(SystemClock.elapsedRealtime()-v.l("start")).coerceAtLeast(0L).toDouble()/step else 0.0
    if(v.b("editScore")){
        val score=v.s("draft",d.chimeScore)
        val cursor=v.n("cursor").coerceIn(0,15)
        middle("第 ${cursor+1} 拍  ·  选位置，再点音高，自动前进",85,16,muted)
        repeat(16){i->
            val pitch=score[i].digitToIntOrNull()
            val x=20+(i%8)*56
            val y=98+i/8*49
            btn(if(pitch==null)"—" else if(pitch==7)"1↑" else (pitch+1).toString(),x,y,48,44,if(i==cursor)1 else 0,18){v.set("cursor" to i)}
        }
        fun change(note:Int){
            v.set("draft" to Chime.change(score,cursor,note),"cursor" to (cursor+1)%16)
            if(note>=0)pad.synth.hit(bell(note))
        }
        repeat(8){i->btn(listOf("Do","Re","Mi","Fa","Sol","La","Si","Do↑")[i],20+i*56,208,48,62,2,15){change(i)}}
        buttons("取消" to {v.set("editScore" to false)},"休止" to {change(-1)},"保存试听" to {
            if(!Chime.valid(score))pad.toast("至少保留一个音符")
            else {
                d.set("song" to 3,"custom" to score)
                v.set("editScore" to false)
                pad.wind()
            }
        })
        return
    }
    view3D("轻点上弦或停止",obj("playing" to on,"beat" to pos,"step" to step,"frozen" to !on,
        "notes" to org.json.JSONArray((if(on)v.s("score") else d.chimeScore).map {it.digitToIntOrNull()?:-1})),
        height=211){_,_->pad.toggleChime()}
    if(on)progressBar(26,278,428,(pos/64.0).coerceIn(0.0,1.0),h=5)
    btn(if(on)"停止" else "上弦",20,293,96,48,1){pad.toggleChime()}
    btn(Chime.names[d.songIndex]+" ›",124,293,107,48){
        pad.stopChime();d.cycle("song",if(Chime.valid(d.s("custom")))4 else 3)
        if(on)pad.wind()
    }
    btn(listOf("慢速","常速","快速")[d.n("tempo",1).coerceIn(0,2)],239,293,96,48){
        d.set("tempo" to (d.n("tempo",1)+1)%3)
        if(on)pad.wind()
    }
    btn("编曲",343,293,117,48,2){
        pad.stopChime()
        v.set("editScore" to true,"draft" to d.chimeScore,"cursor" to 0)
    }
}
