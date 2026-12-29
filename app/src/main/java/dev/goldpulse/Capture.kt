package dev.goldpulse

import android.graphics.*
import android.media.*
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import kotlin.math.*

internal fun Face.capture() {
    when(id) {
        11->notes()
        12->whiteboard()
        13->prompter()
        14->recordings()
        15->phrases()
        16->flash()
        17->shelf()
        18->mind()
        19->poem()
        20->diary()
    }
}
private fun Face.notes() {
    val rows=d.rows()
    val p=d.n("index").coerceIn(0,max(0,rows.lastIndex))
    val t=rows.getOrNull(p)
    fun edit(create:Boolean) {
        pad.input(if(create)"新便签" else "编辑便签",if(create)"" else t?.optString("text").orEmpty(),1200,true) {s->
            if(create) {
                val at=rows.indexOfFirst{!it.optBoolean("pin")}.let{if(it<0)rows.size else it}
                d.set("rows" to rows.toMutableList().apply {add(at,obj("text" to s,"color" to rows.size%5))},"index" to at)
            } else if(t!=null)d.save(rows.replacing(p,t.changed("text" to s)))
            v.set("line" to 0)
        }
    }
    if(t==null) {
        empty("写一张放在手边的便签","可换色、置顶，也可以记多张")
        btn("＋ 新便签",20,293,440,kind=1){edit(true)}
        return
    }
    val color=listOf("FFF0B7" to "514329","C5E8FF" to "28475C","CFF2D9" to "284C3C","FFDBD7" to "5C3638","E7DDFD" to "44395F")[t.optInt("color")%5]
    val bg=colors.tone(color.first,color.second)
    val title=t.optString("text")
    val pinned=t.optBoolean("pin")
    val chunks=wrapLines(title,390,22).chunked(5)
    val line=v.n("line").coerceIn(0,max(0,chunks.lastIndex))
    box(18,61,444,220,bg,21)
    poly(fade(ink,25),425f,281f,462f,244f,425f,244f)
    chunks.getOrNull(line)?.forEachIndexed {i,s->label(s,40,100+31*i,396,22,ink,560)}
    label(if(pinned)"已置顶" else "轻点正文编辑",39,261,210,14,muted)
    if(chunks.size>1)btn("翻页  ${line+1}/${chunks.size}",275,232,147,41,0,15){v.set("line" to (line+1)%chunks.size)}
    action("编辑便签",20,61,440,167){edit(false)}
    label("${p+1} / ${rows.size}",198,39,118,16,muted)
    buttons("‹" to {d.set("index" to Math.floorMod(p-1,rows.size));v.set("line" to 0)},
        "›" to {d.set("index" to (p+1)%rows.size);v.set("line" to 0)},
        "换色" to {d.save(rows.replacing(p,t.changed("color" to (t.optInt("color")+1)%5)))},
        "更多" to {pad.choose("便签",listOf(if(pinned)"取消置顶" else "置顶","复制","删除","所有便签")){i->
            when(i){
                0->{
                    val changed=t.changed("pin" to !pinned)
                    val next=(listOf(changed)+rows.removed(p)).sortedByDescending{it.optBoolean("pin")}
                    d.set("rows" to next,"index" to next.indexOf(changed))
                }
                1->pad.copyText(title)
                2->pad.remove(title){d.set("rows" to rows.removed(p),"index" to 0);v.set("line" to 0)}
                else->pad.choose("所有便签",rows.map{it.optString("text")}){d.set("index" to it);v.set("line" to 0)}
            }
        }},"＋ 新建" to {edit(true)})
}

internal class Sketch {
    var points by mutableStateOf(emptyList<Int>())
    private val paths=mutableMapOf<String,Path>()
    fun strokes(list:List<JSONObject>):List<Pair<Int,Path>> {
        if(paths.size>list.size+8)paths.clear()
        return list.map { stroke->
            val csv=stroke.getString("points")
            val path=paths.getOrPut(csv){path(csv.split(',').map{it.toInt()})}
            stroke.optInt("c") to path
        }
    }
    fun path(points:List<Int>)=Path().apply {
        if(points.size<2)return@apply
        moveTo(points[0].toFloat(),points[1].toFloat())
        if(points.size==2)rLineTo(.01f,0f)
        for(i in 2 until points.size step 2)lineTo(points[i].toFloat(),points[i+1].toFloat())
    }
}
private fun Face.whiteboard() {
    val strokes=d.rows()
    val pen=d.n("pen")
    val pigments=listOf(ink,colors.actionInk,colors.alertInk,colors.rising,colors.goldTint)
    val sketch=pad.pen
    box(15,61,450,220,soft)
    clip(15f,61f,450f,220f,18f)
    for(i in 0..20)for(j in 0..9)dot(30f+i*21,76f+j*21,1.25f,colors.divider)
    val brush=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        style=Paint.Style.STROKE;strokeWidth=3.8f
        strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND
    }
    for((i,path) in sketch.strokes(strokes)){
        brush.color=pigments[i]
        g.drawPath(path,brush)
    }
    if(sketch.points.isNotEmpty()){
        brush.color=pigments[pen]
        g.drawPath(sketch.path(sketch.points),brush)
    }
    g.restore()
    if(strokes.isEmpty() && sketch.points.isEmpty())middle("在这里画下你的想法",185,20,muted)
    for((i,c)in pigments.withIndex()){
        dot(42f+45*i,316f,11f,c)
        if(pen==i)dot(42f+45*i,316f,17f,c,2f)
        action("笔色 ${i+1}",20+i*45,293,43,46){d.set("pen" to i)}
    }
    btn("撤销",250,293,99){d.save(strokes.dropLast(1))}
    btn("清空",357,293,103,kind=3){pad.ask("清空画板？","笔迹平时会自动保存在头显。","清空"){d.save(emptyList())}}
}
@Composable
internal fun DrawLayer(pad:Pad) {
    val sketch=pad.pen
    Box(Modifier.offset(15.dp,61.dp).size(450.dp,220.dp).pointerInput(pad){
        awaitEachGesture {
            val first=awaitFirstDown(requireUnconsumed=false)
            first.consume()
            fun add(pos:androidx.compose.ui.geometry.Offset) {
                val x=15+(pos.x/density).roundToInt().coerceIn(0,449)
                val y=61+(pos.y/density).roundToInt().coerceIn(0,219)
                val p=sketch.points
                if(p.size<1400 && (p.size<2 || abs(x-p[p.size-2])+abs(y-p.last())>2))sketch.points=p+listOf(x,y)
            }
            add(first.position)
            try {
                do {
                    val next=awaitPointerEvent().changes.firstOrNull{it.id==first.id}?:break
                    add(next.position);next.consume()
                } while(next.pressed)
                val list=pad.d.rows()
                if(list.size<250)pad.d.save(list+obj("points" to sketch.points.joinToString(","),"c" to pad.d.n("pen")))
                else pad.toast("画板已满，请先清理笔迹")
            } finally { sketch.points=emptyList() }
        }
    })
}
internal class ScriptLayout {
    private var key="" to 0
    private var cached:List<String> = emptyList()
    fun measure(text:String,size:Int):List<String> {
        if(key.first!=text || key.second!=size) {
            key=text to size
            cached=wrapLines(text,411,size)
        }
        return cached
    }
}
internal fun Record.scriptSize()=listOf(23,29,36,44)[n("size",1)]
internal fun Record.scriptSpeed()=listOf(12,21,31,45,65)[n("speed",1)]
internal fun Pad.prompterTick(ms:Long):Long {
    val start=v.l("start")
    if(start<=0)return 30000
    val size=d.scriptSize()
    val last=max(0,script.measure(d.s("body"),size).lastIndex)*(size+13)
    if(v.n("top")+(ms-start)/1000f*d.scriptSpeed()>=last) {
        v.set("start" to 0,"top" to last)
        return 30000
    }
    return 50
}
private fun Face.prompter() {
    val text=d.s("body")
    val size=d.scriptSize()
    val lines=pad.script.measure(text,size)
    val speed=d.scriptSpeed()
    val start=v.l("start")
    val running=start>0
    val h=size+13
    val offset=(v.n("top")+if(running)(now-start)/1000f*speed else 0f).coerceIn(0f,max(0,lines.lastIndex*h).toFloat())
    val done=offset>=lines.lastIndex*h && lines.size>1
    fun stop(){v.set("top" to offset.roundToInt(),"start" to 0)}
    fun edit()=pad.input("输入讲稿",text,6000,true){d.set("body" to it);v.set("start" to 0,"top" to 0)}
    if(text.isEmpty()) {
        empty("把讲稿放在视线附近","滚动中轻点正文可以暂停")
        btn("导入文字",20,293,440,kind=1){edit()};return
    }
    clip(20f,61f,440f,221f,18f)
    box(20,61,440,221,fade(ink,13))
    box(20,134,440,h+7,fade(accent,34),6)
    val visible=max(0,(offset/h).toInt()-3)..min(lines.lastIndex,(offset/h).toInt()+6)
    for(i in visible) {
        val s=lines[i]
        val y=139+size+h*i-offset
        if(y>60 && y<290+size)label(s,34,y.toInt(),412,size,if(abs(i*h-offset)<h*.55)accent else ink)
    }
    g.restore()
    fun toggle() {
        if(lines.size==1){pad.toast("讲稿只有一行");return}
        if(running&&!done)stop()
        else v.set("start" to System.currentTimeMillis(),"top" to if(done)0 else offset.roundToInt())
    }
    action("播放或暂停",20,61,440,220){toggle()}
    buttons("讲稿" to {stop();edit()},"字号" to {stop();d.set("size" to (d.n("size",1)+1)%4);v.set("top" to 0)},
        "速度" to {stop();pad.choose("滚动速度",listOf("慢","舒缓","正常","较快","快")){d.set("speed" to it)}},
        (if(done)"重播" else if(running)"暂停" else "滚动") to {toggle()})
}

private class Voice(val pad:Pad) {
    var recorder:MediaRecorder?=null
    var output:File?=null
    var player:MediaPlayer?=null
    val folder=File(pad.app.filesDir,"voice")
    fun stopPlayer() {
        player?.release();player=null;pad.v.set("playing" to "")
    }
    fun start() {
        if(recorder!=null || !pad.scope.isActive)return
        folder.mkdirs()
        stopPlayer()
        val file=File(folder,"${System.currentTimeMillis()}.m4a")
        try {
            val r=MediaRecorder(pad.context)
            recorder=r; output=file
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100)
            r.setOutputFile(file.absolutePath)
            r.setMaxDuration(600000)
            r.setOnInfoListener { _,what,_->if(what==MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED)finish() }
            r.prepare();r.start()
            pad.v.set("from" to System.currentTimeMillis());pad.wake.trySend(Unit)
        } catch(_:Exception) {
            recorder?.release();recorder=null;output=null;file.delete()
            pad.toast("无法开始录音，请检查麦克风是否被占用")
        }
    }
    fun finish() {
        val r=recorder?:return
        recorder=null
        val out=output?:return
        val from=pad.v.l("from")
        val success=runCatching {r.stop()}.isSuccess
        r.release();output=null;pad.v.set("from" to 0)
        if(success && out.length()>0){
            val row=obj("file" to out.name,"title" to (localDate(from).toString()+"  "+hhmm(from)),"length" to (System.currentTimeMillis()-from))
            pad.d.save(listOf(row)+pad.d.rows())
            pad.v.set("page" to 0)
        } else {out.delete();pad.toast("录音过短，未保存")}
    }
    fun play(t:JSONObject) {
        stopPlayer()
        val p=MediaPlayer()
        player=p
        try {
            p.setDataSource(File(folder,t.optString("file")).absolutePath)
            p.setOnCompletionListener {stopPlayer()}
            p.setOnErrorListener {_,_,_->stopPlayer();pad.toast("无法播放");true}
            p.setOnPreparedListener {if(it==player)it.start()}
            p.prepareAsync()
            pad.v.set("playing" to t.optString("file"))
        }catch(_:Exception){stopPlayer();pad.toast("录音暂时不可用")}
    }
    fun stop(){finish();stopPlayer()}
}
private fun Face.recordings() {
    val rows=d.rows()
    val started=v.l("from")
    val playing=v.s("playing")
    fun voice()=(pad.resource as? Voice)?:Voice(pad).also{
        pad.resource=it;pad.release=it::stop;pad.pause=it::stop
    }
    if(started>0) {
        dot(240f,112f,if(now/500%2==0L)15f else 11f,colors.alertInk)
        middle(duration(now-started),196,47)
        middle("正在录音，最长 10 分钟",247,18,muted)
        btn("停止并保存",20,293,440,kind=3){voice().finish()};return
    }
    if(rows.isEmpty())empty("随时记下灵感","录音保存在头显内，切到后台会停止录制")
    rows.drop(page(rows.size)*4).take(4).forEachIndexed {j,t->
        val pos=j+page(rows.size)*4
        val title=t.optString("title")
        val file=t.optString("file")
        val y=65+j*56
        row(y,title,(if(playing==file)"停止" else "播放")+"  ·  "+duration(t.optLong("length")),"更多"){
            if(playing==file)voice().stopPlayer() else voice().play(t)
        }
        action("录音管理",336,y,124,50){
            pad.choose(title,listOf("播放","改名","删除")) {i->
                when(i) {
                    0->voice().play(t)
                    1->pad.input("标题",title){d.save(rows.replacing(pos,t.changed("title" to it)))}
                    else->pad.remove(title){
                        voice().stopPlayer()
                        val f=File(voice().folder,file)
                        if(!f.exists() || f.delete())d.save(rows.removed(pos)) else pad.toast("录音删除失败")
                    }
                }
            }
        }
    }
    pager(rows.size)
    btn("录音",220,293,240,kind=3){
        val a=pad.context.findHost<WidgetHostActivity>()
        if(a==null)pad.toast("需在头显窗口中录音")
        else a.microphone { if(it && a.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED))voice().start()
            else pad.toast("请允许麦克风权限后重试") }
    }
}
private fun Face.phrases() {
    val rows=d.rows()
    val groups=listOf("常用","回复","命令","其他")
    val group=d.n("group")
    strip(groups,63,group){d.set("group" to it);v.set("page" to 0)}
    val list=rows.withIndex().filter {it.value.optInt("g")==group}
    if(list.isEmpty())middle("把常用内容放在这里，点一下复制",199,17,muted)
    list.drop(page(list.size,3)*3).take(3).forEachIndexed { i,(index,r)->
        val y=112+i*56
        val s=r.optString("text")
        row(y,s,"","复制"){pad.copyText(s)}
        action("管理短语",20,y,307,51){
            pad.choose("常用短语",listOf("复制","修改","移动到","删除")){j->
                fun save(t:JSONObject)=d.save(rows.replacing(index,t))
                when(j){
                    0->pad.copyText(s)
                    1->pad.input("修改短语",s,600,true){save(r.changed("text" to it))}
                    2->pad.choose("移动到",groups){save(r.changed("g" to it))}
                    else->pad.remove(s){d.save(rows.removed(index))}
                }
            }
        }
    }
    pager(list.size,3)
    btn("＋ 添加短语",220,293,240,kind=1){pad.input("添加到"+groups[group],limit=600,multi=true){
        d.save(listOf(obj("text" to it,"g" to group))+rows);v.set("page" to 0)
    }}
}
private fun Face.flash() {
    val rows=d.rows()
    fun edit(index:Int=-1) {
        val old=rows.getOrNull(index)
        pad.input("问题",old?.optString("q").orEmpty(),96,true){q->
            pad.input("答案",old?.optString("answer").orEmpty(),160,true){a->
                val r=obj("q" to q,"answer" to a,"due" to 0,"level" to 0)
                d.save(if(index<0) listOf(r)+rows else rows.replacing(index,r))
                v.set("answer" to false)
            }
        }
    }
    val ordered=rows.withIndex().sortedBy{it.value.optLong("due")}
    val t=ordered.firstOrNull()
    val r=t?.value
    val answer=v.b("answer")
    if(t==null || r==null){empty("开始第一张记忆卡","写下问题和答案，按熟悉程度安排复习");btn("制作闪卡",20,293,440,kind=1){edit()};return}
    val num=rows.count{it.optLong("due")<=now}
    label("待复习  $num / ${rows.size}",186,40,158,16,muted)
    box(20,63,440,217,if(answer)fade(accent,24) else soft,22)
    label(if(answer)"答案" else "问题",39,94,143,17,accent,640)
    val text=r.optString(if(answer)"answer" else "q")
    val lines=wrapLines(text,394,19).chunked(5)
    val page=v.n("side").coerceIn(lines.indices)
    lines[page].forEachIndexed{i,s->label(s,40,128+i*24,394,19)}
    middle(if(page<lines.lastIndex)"轻点继续阅读" else if(num==0)"可提前复习，轻点翻面" else "轻点翻面",261,15,muted)
    action("翻面",20,63,440,217){
        if(page<lines.lastIndex)v.add("side") else v.set("answer" to !answer,"side" to 0)
    }
    fun mark(known:Boolean){
        val level=if(known)min(6,r.optInt("level")+1)else 0
        val next=System.currentTimeMillis()+listOf(10L,1440L,4320L,10080L,20160L,43200L,86400L)[level]*MINUTE
        d.save(rows.replacing(t.index,r.changed("level" to level,"due" to next)))
        v.set("answer" to false,"side" to 0)
        pad.toast("下次复习  "+localDate(next)+"  "+hhmm(next))
    }
    if(answer)buttons("再学一次" to {mark(false)},"记住了" to {mark(true)})
    else buttons("管理" to {pad.choose("全部闪卡",rows.map {it.optString("q")}){i->
        pad.choose("管理闪卡",listOf("修改","删除")){if(it==0)edit(i) else pad.remove(rows[i].optString("q")){d.save(rows.removed(i))}}
    }},"＋ 新卡" to {edit()},"看答案" to {v.set("answer" to true,"side" to 0)})
}
private fun Face.shelf() {
    val books=d.rows()
    val idx=d.n("book").coerceIn(0,max(0,books.lastIndex))
    fun add()=pad.input("书名",limit=55){title->
        pad.number("全书页数",min=1.0,max=99999.0,whole=true){d.set("rows" to books+obj("name" to title,"total" to it.toInt()),"book" to books.size)}
    }
    val book=books.getOrNull(idx)
    if(book==null){empty("最近在读什么？","收藏书名、阅读页码和摘录");btn("＋ 添加书籍",20,293,440,kind=1){add()};return}
    val total=book.optInt("total").coerceAtLeast(1)
    val pos=book.optInt("pos")
    val quote=book.optString("quote")
    fun save(k:String,value:Any)=d.save(books.replacing(idx,book.changed(k to value)))
    tint(24f,71f,135f,198f,14f,accent,colors.rails[1])
    line(41f,75f,41f,264f,fade(colors.onAccent,155),1.6f)
    glyph(17,96f,124f,47f,colors.onAccent)
    middle("${pos*100/total}%",214,27,colors.onAccent,108,95)
    label(book.optString("name"),183,103,271,24,ink,660)
    label("$pos / $total 页",183,142,250,18,accent)
    progressBar(183,158,261,pos.toDouble()/total)
    lines(quote.ifEmpty{"点这里写下最喜欢的一段"},205,262,17,3,183)
    action("摘录",176,177,283,98){if(quote.isEmpty())pad.input("摘录",limit=500,multi=true){save("quote",it)}
        else pad.choose("摘录",listOf("阅读","修改")){if(it==0)pad.read("摘录",quote) else pad.input("摘录",quote,500,true){t->save("quote",t)}}}
    buttons("切换书籍" to {pad.choose("书架",books.map {it.optString("name")}+"删除当前书籍"){if(it==books.size)pad.remove(book.optString("name")){d.save(books.removed(idx))}else d.set("book" to it)}},
        "＋ 新书" to {add()},"记录页码" to {pad.number("读到哪一页？",pos.toString(),0.0,total.toDouble(),true){save("pos",it.toInt())}})
}

private fun Face.mind() {
    val nodes=d.rows()
    val parent=nodes.firstOrNull{it.optString("id")==d.s("focus")}
    val key=parent?.optString("id")?:""
    val title=parent?.optString("title")?:d.s("root","中心主题")
    val kids=nodes.filter{it.optString("parent")==key}
    val page=page(kids.size,6)
    val hidden=v.b("fold")
    if(!hidden) kids.drop(page*6).take(6).forEachIndexed {i,node->
        val x=if(i%2==0)15 else 332
        val y=69+i/2*73
        val ex=if(i%2==0)148f else 332f
        line(240f,172f,ex,y+28f,fade(accent,117),2.5f)
        box(x,y,133,56)
        middle(node.optString("title"),y+33,16,ink,120,x+66)
        val children=nodes.count {it.optString("parent")==node.optString("id")}
        if(children>0)dot(x+119f,y+10f,3.8f,accent)
        action("进入分支",x,y,133,56){d.set("focus" to node.optString("id"));v.set("page" to 0)}
    }
    box(163,119,154,102,colors.selectedFill,30)
    middle(title,163,19,colors.onAccent,134)
    middle(if(hidden)"展开" else "${kids.size} 个分支",195,15,colors.onAccent,133)
    action("折叠或展开",163,119,154,102){v.toggle("fold")}
    if(kids.size>6)btn("翻页 ${page+1}/${(kids.size+5)/6}",166,234,148,42){v.cycle("page",(kids.size+5)/6)}
    buttons("上一级" to {d.set("focus" to parent?.optString("parent").orEmpty());v.set("page" to 0,"fold" to false)},
        "编辑" to {pad.choose(title,listOf("重命名","阅读完整标题")+if(parent==null)emptyList()else listOf("删除分支")){i->
            when(i) {
                0->pad.input("主题",title,75){t->if(parent==null)d.set("root" to t) else d.save(nodes.map {if(it===parent)it.changed("title" to t)else it})}
                1->pad.read("主题",title)
                else->pad.remove("$title 及全部子节点"){
                    val ids=mutableSetOf(key)
                    nodes.forEach { if(it.optString("parent") in ids)ids.add(it.optString("id")) }
                    d.set("rows" to nodes.filter{it.optString("id") !in ids},"focus" to parent?.optString("parent").orEmpty())
                }
            }
        }},"＋ 分支" to {pad.input("分支标题",limit=75){t->
            d.save(nodes+obj("title" to t,"parent" to key,"id" to java.util.UUID.randomUUID().toString()))
            v.set("page" to kids.size/6,"fold" to false)
        }})
}

private val poems=listOf(
    listOf("登鹳雀楼","王之涣","白日依山尽，黄河入海流。","欲穷千里目，更上一层楼。","穷，在这里是尽览的意思。"),
    listOf("鹿柴","王维","空山不见人，但闻人语响。","返景入深林，复照青苔上。","返景指傍晚折回林中的日光。"),
    listOf("相思","王维","红豆生南国，春来发几枝。","愿君多采撷，此物最相思。","采撷即采摘。红豆寄托对友人的想念。"),
    listOf("竹里馆","王维","独坐幽篁里，弹琴复长啸。","深林人不知，明月来相照。","幽篁是幽深的竹林。"),
    listOf("鸟鸣涧","王维","人闲桂花落，夜静春山空。","月出惊山鸟，时鸣春涧中。","时鸣是偶尔鸣叫，衬出山间的安静。"),
    listOf("春晓","孟浩然","春眠不觉晓，处处闻啼鸟。","夜来风雨声，花落知多少。","晓是天刚亮的时候。"),
    listOf("宿建德江","孟浩然","移舟泊烟渚，日暮客愁新。","野旷天低树，江清月近人。","烟渚是江中笼罩着雾气的小洲。"),
    listOf("静夜思","李白","床前明月光，疑是地上霜。","举头望明月，低头思故乡。","举头和低头，写出思绪的变化。"),
    listOf("独坐敬亭山","李白","众鸟高飞尽，孤云独去闲。","相看两不厌，只有敬亭山。","诗人把山写成了相伴的朋友。"),
    listOf("夜宿山寺","李白","危楼高百尺，手可摘星辰。","不敢高声语，恐惊天上人。","危楼指高楼。"),
    listOf("早发白帝城","李白","朝辞白帝彩云间，千里江陵一日还。","两岸猿声啼不住，轻舟已过万重山。","朝辞指清晨离开。"),
    listOf("望庐山瀑布","李白","日照香炉生紫烟，遥看瀑布挂前川。","飞流直下三千尺，疑是银河落九天。","香炉指庐山的香炉峰。"),
    listOf("江雪","柳宗元","千山鸟飞绝，万径人踪灭。","孤舟蓑笠翁，独钓寒江雪。","蓑是蓑衣，笠是斗笠。"),
    listOf("寻隐者不遇","贾岛","松下问童子，言师采药去。","只在此山中，云深不知处。","把问句藏进童子的回答里。"),
    listOf("乐游原","李商隐","向晚意不适，驱车登古原。","夕阳无限好，只是近黄昏。","向晚指将近傍晚。"),
    listOf("绝句","杜甫","迟日江山丽，春风花草香。","泥融飞燕子，沙暖睡鸳鸯。","迟日是春天渐长的白昼。"),
    listOf("枫桥夜泊","张继","月落乌啼霜满天，江枫渔火对愁眠。","姑苏城外寒山寺，夜半钟声到客船。","姑苏是苏州的别称。"),
    listOf("江南春","杜牧","千里莺啼绿映红，水村山郭酒旗风。","南朝四百八十寺，多少楼台烟雨中。","山郭指依山而建的城镇。"),
    listOf("小池","杨万里","泉眼无声惜细流，树阴照水爱晴柔。","小荷才露尖尖角，早有蜻蜓立上头。","尖尖角是刚出水、还没舒展的荷叶。"),
    listOf("题西林壁","苏轼","横看成岭侧成峰，远近高低各不同。","不识庐山真面目，只缘身在此山中。","缘是因为。试着换个位置看问题。")
)
private fun Face.poem() {
    val i=Math.floorMod(today.toEpochDay().toInt()+v.n("delta"),poems.size)
    val p=poems[i]
    val hide=v.b("hide")
    val hint=v.b("hint")
    dot(369f,101f,36f,fade(colors.sunFill,57))
    for(i0 in 0..2){
        val x=310f+i0*43;val y=119f+i0*12
        poly(fade(accent,18),x-96,y+34,x,y-25,x+99,y+34)
    }
    middle(p[0],99,27,ink)
    middle(p[1],133,16,accent)
    middle(p[2],180,23)
    middle(if(hide)"轻点这里揭晓下句" else p[3],218,if(hide)17 else 23,if(hide)muted else ink)
    action("显示或遮住下句",28,190,424,47){v.toggle("hide")}
    middle(if(hint)p[4] else "第 ${i+1} 首   /   共 ${poems.size} 首",262,16,muted)
    buttons("今天" to {v.set("delta" to 0)},"注释" to {v.toggle("hint")},(if(hide)"揭晓" else "背诵") to {v.toggle("hide")},"下一首" to {v.add("delta")})
}
private fun Face.diary() {
    val days=d.strings("dates")
    val key=v.s("date",day)
    val date=dateOf(key)?:today
    val s=d.s("entry$key")
    val old=days.filter {it.takeLast(5)==key.takeLast(5) && it<key}.maxOrNull()
    label(key+"   "+weekday(date),178,40,175,16,muted)
    box(20,68,440,158)
    if(s.isEmpty())middle("这一天，最想记住什么？",157,21,muted) else lines(s,102,400,19,5,40,ink,26)
    label(if(old!=null)"往年今日  "+d.s("entry$old") else "已记录 ${days.size} 天",24,263,427,16,muted)
    if(old!=null)action("往年今日",24,231,420,49){v.set("date" to old)}
    action("查看全文",20,68,440,158){if(s.isNotEmpty())pad.read(key,s)}
    buttons("今天" to {v.set("date" to day)},"往日" to {pad.choose("全部日期",days.sortedDescending()){v.set("date" to days.sortedDescending()[it])}},
        (if(s.isEmpty())"写一句" else "修改") to {
            pad.edit=Draft(key,s,180,true,hint="写下一句话") {text->
                if(text.isBlank() && s.isNotBlank())pad.remove("删除 $key 的日记"){d.set("entry$key" to null,"dates" to days-key)}
                else if(text.isNotBlank())d.set("entry$key" to text.trim(),"dates" to (days+key).distinct())
                null
            }
        })
}
