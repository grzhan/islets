package dev.goldpulse

import android.graphics.*
import android.os.SystemClock
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

internal fun Face.ambience() {
    when(id) {
        71->photos()
        72->whiteNoise()
        73->skyWindow()
        74->fishTank()
        75->hearth()
        76->radio()
        77->vinyl()
        78->metronome()
        79->synthesizer()
        80->gallery()
    }
}
private val tracks=listOf("ocean","rain","wind")
private val defaultLevels=listOf(50,25,10)
private fun Face.whiteNoise() {
    val playing=v.b("playing")
    val shades=listOf(colors.tone("166F92","62D4F7"),colors.tone("3D63A3","B0C7FF"),colors.tone("1A7B66","89E6CA"))
    val levels=tracks.mapIndexed{i,key->d.n(key,defaultLevels[i])}
    listOf("海浪","雨声","风声").forEachIndexed{i,name->
        val x=20+i*149
        val y=64
        val c=shades[i]
        val n=levels[i]
        box(x,y,142,210,fade(c,20),22)
        middle(name,98,19,c,100,x+71)
        for(j in 0..10){
            val px=x+20+j*10f
            val shift=if(playing)now%60000L/390.0 else 0.0
            val amp=(3+(.52+.48*cos(j*1.73+i*1.3+shift))*.39*n).toFloat()
            line(px,151f-amp,px,151f+amp,fade(c,if(playing)220 else 142),5f)
        }
        fun level(delta:Int){d.set(tracks[i] to (n+delta).coerceIn(0,100));pad.soundChanged()}
        btn("−",x+4,207,43,50,0,21){level(-10)}
        btn("＋",x+95,207,43,50,0,20){level(10)}
        middle("$n",239,18,c,42,x+71)
        action("输入${name}音量",x+3,y,136,133) {
            pad.number("$name · 强度",n.toString(),0.0,100.0,true){d.set(tracks[i] to it.toInt());pad.soundChanged()}
        }
    }
    val saved=d.rows()
    buttons("组合" to {
        val presets=listOf("潮汐" to listOf(80,0,20),"雨夜" to listOf(0,60,25),"林间" to listOf(0,15,70))
        pad.choose("选择组合",presets.map{it.first}+saved.map{it.optString("name")}){j->
            val combo=if(j<presets.size)presets[j].second else tracks.map{saved[j-presets.size].optInt(it)}
            d.set("ocean" to combo[0],"rain" to combo[1],"wind" to combo[2]);pad.soundChanged()
        }
    },"保存" to {
        pad.input("保存混音 · 保留最近 8 组",limit=20){name->
            val mix=obj("name" to name,"ocean" to levels[0],"rain" to levels[1],"wind" to levels[2])
            d.save((listOf(mix)+saved.filter{it.optString("name")!=name}).take(8));pad.toast("混音已保存")
        }
    },(if(playing)"停止" else "播放") to {pad.sound(!playing)})
}
private fun Face.skyWindow() {
    val city=pad.currentPlace()
    val clock=city.localTime(now)
    val weather=if(pad.store.sandbox)null else pad.app.daily.weatherFor(city)?.takeUnless{it.stale(now/1000)}
    val time=d.n("mode")
    val forced=d.n("sky")
    clip(20f,65f,440f,214f,22f)
    g.translate(20f,65f)
    landscape(440f,214f,city,SkyLight.at(city,now,weather,time,forced),!d.b("minimal"))
    if(!d.b("minimal")){
        val c=colors.skyLight
        label(city.name+"  ·  "+weekday(clock.toLocalDate()),26,49,184,17,c)
        label(city.time(now),23,102,208,43,c,620)
        label(when{
            time>0 || forced>0->"自选景色"
            weather!=null->"${weather.description}   ${weather.temp}°"
            else->"当地时间"
        },26,139,190,18,c)
        if(time==0 && forced==0 && weather!=null)label("Open-Meteo",26,165,179,14,fade(c,176))
    }
    g.restore()
    buttons(listOf("自动昼夜","白天","夜晚")[time] to {d.cycle("mode",3)},
        listOf("跟随天气","晴空","雨天")[forced] to {d.cycle("sky",3)},(if(d.b("minimal"))"显示时间" else "纯风景") to {d.toggle("minimal")})
}
internal fun Face.fishTank() {
    val dragon=id==110
    val count=d.n("count",5).coerceIn(3,9)
    val decor=d.n("decor").coerceIn(0,2)
    val frozen=d.b("frozen")
    fun feed(x:Float) {
        if(d.b("frozen"))d.set("frozen" to false)
        v.set("feed" to System.currentTimeMillis(),"x" to x.coerceIn(.05f,.95f).toDouble())
    }
    val state=obj("count" to count,"decor" to decor,"frozen" to frozen,"slow" to d.b("slow"),
        "close" to d.b("close"),"event" to v.l("feed"),"x" to v.f("x",.5))
    view3D("投喂",state,decor,if(dragon)"" else "tank$decor"){x,_->feed(x)}
    val pause=(if(frozen)"继续" else "暂停") to {d.toggle("frozen")}
    val meal="投喂" to {feed((21..79).random()/100f)}
    if(dragon){
        if(!v.b("enlarged"))btn(if(d.b("close"))"全景" else "近看",184,12,80,42,0,16){d.toggle("close")}
        buttons(listOf("深海光","琥珀光","月光")[decor] to {d.cycle("decor",3)},
            (if(d.b("slow"))"常速" else "慢游") to {d.toggle("slow")},pause,meal)
    }else buttons("布景" to {d.cycle("decor",3)},
        "鱼群 $count" to {pad.choose("鱼的数量",listOf("三条","五条","七条","九条")){d.set("count" to 3+it*2)}},
        pause,meal)
}

private fun Face.hearth() {
    val heat=d.n("heat",1).coerceIn(0,2)
    fun stoke(){
        d.set("heat" to ((heat+1)%3))
        pad.soundChanged()
    }
    view3D("拨动木柴",obj("heat" to heat,"frozen" to d.b("frozen")),heat){_,_->stoke()}
    buttons(("火势 "+listOf("微","中","旺")[heat]) to {stoke()},
        (if(d.b("frozen"))"继续画面" else "静止画面") to {d.toggle("frozen")},
        (if(v.b("playing"))"静音" else "打开柴火声") to {pad.sound(!v.b("playing"))})
}

private fun Face.radio() {
    val list=d.rows()
    val index=d.n("station").coerceIn(0,max(0,list.lastIndex))
    val r=list.getOrNull(index)
    val playing=v.b("playing")
    val active=playing || v.b("preparing")
    fun add(){
        pad.input("电台名称",limit=40){name->
            pad.edit=Draft("直播流 · HTTPS",limit=1024,hint="音频流直链，如 MP3 或 AAC"){url->
                if(!validHttps(url.trim()))"请填写 HTTPS 音频流地址" else {
                    if(!pad.store.sandbox)pad.music.stop()
                    d.set("station" to 0,"rows" to listOf(obj("name" to name,"url" to url.trim()))+list)
                    null
                }
            }
        }
    }
    if(r==null) {
        empty("收听你喜欢的网络电台","请添加可直接播放的 HTTPS 音频流")
        btn("＋ 添加电台",20,293,440,kind=1){add()};return
    }
    val name=r.optString("name")
    middle(name,112,25)
    box(20,132,440,92,fade(accent,25))
    for(i in 0..39){
        val h=if(playing)(8+24*abs(sin((now%12000)/360.0+i*1.37))).toFloat() else 3f+i%5
        line(45+i*10f,178-h,45+i*10f,178+h,if(i%6==0)accent else fade(accent,122),4f)
    }
    middle((if(playing)"播放中" else if(active)"连接中" else "已停止")+"   ·   ${index+1} / ${list.size}",262,17,muted)
    buttons("换台" to {pad.choose("收藏电台",list.map{it.optString("name")}){i->
        if(!pad.store.sandbox)pad.music.stop()
        d.set("station" to i)
        if(active && !pad.store.sandbox)pad.music.start(list[i].optString("url"))
    }},"＋ 添加" to {add()},"移除" to {pad.remove(name){
        if(!pad.store.sandbox)pad.music.stop()
        d.set("station" to 0,"rows" to list.removed(index))
    }},(if(active)"停止" else "播放") to {
        if(!pad.store.sandbox){if(active)pad.music.stop()else pad.music.start(r.optString("url"))}
    })
}
private fun Face.vinyl() {
    val uri=d.s("track")
    val playing=v.b("playing");val preparing=v.b("preparing")
    val progress=v.n("pos");val len=max(1,v.n("len"))
    val p=progress.toDouble()/len
    val disc=col("1A1B23")
    g.save();g.rotate(progress%4000/4000f*360,130f,172f)
    dot(130f,172f,103f,disc)
    for(n in 4..13)dot(130f,172f,12f+n*6.6f,col("4F757678"),1.1f)
    for(i in 1..2)for(j in 1..5)arc(130f,172f,49+j*9f,i*180f+15f,38f,col("248CAABF"),8f)
    val cover=pad.photo
    dot(130f,172f,43f,col("EA9164"))
    if(cover!=null){
        clip(87f,129f,86f,86f,43f);imageInside(cover,87,129,86,86);g.restore()
    }else {
        dot(130f,172f,35f,col("FFCC8A"))
        glyph(77,130f,172f,44f,disc)
    }
    dot(130f,172f,5f,disc)
    g.restore()
    g.save();g.translate(9f,-1f)
    dot(219f,88f,15f,col("969AAB"))
    g.save();g.rotate(if(len>1)armAngle(p.toFloat()) else -12f,219f,88f)
    line(219f,88f,220f,163f,col("D8DFEB"),7f);line(220f,163f,203f,189f,col("D8DFEB"),7f)
    line(205f,185f,199f,196f,col("D07055"),11f);g.restore();g.restore()
    label(v.s("title").ifEmpty{d.s("name","未选择音乐")},252,111,197,21,ink,630)
    label(v.s("artist").ifEmpty{"本地音频"},252,144,198,16,muted)
    progressBar(252,185,192,p)
    dot((252+p.coerceIn(0.0,1.0)*192).toFloat(),189f,7f,accent)
    label(duration(progress.toLong())+" / "+duration(len.toLong()),252,222,201,16,ink)
    label(when{preparing->"正在打开";uri.isBlank() && len<=1->"选取本地音频";else->"拨唱臂或拖动进度条"},252,251,190,15,muted)
    fun chooseTrack(){
        if(!pad.store.sandbox)pad.selectFile("audio/*"){u->
            pad.music.stop(false)
            if(uri.isNotBlank() && uri!=u.toString())runCatching{
                pad.app.contentResolver.releasePersistableUriPermission(android.net.Uri.parse(uri),android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            d.set("track" to u.toString(),"name" to pad.context.fileName(u),"position" to 0)
            v.set("pos" to 0,"len" to 0,"title" to null,"artist" to null)
            pad.album(u.toString())
        }
    }
    buttons("选音乐" to {chooseTrack()},"从头" to {if(!pad.store.sandbox)pad.music.seek(0f)},
        (if(playing)"暂停" else if(preparing)"取消" else "播放") to {
            if(uri.isBlank())chooseTrack() else if(!pad.store.sandbox) {
                if(playing || preparing)pad.music.pause()else pad.music.start(uri)
            }
        })
}
private fun Face.metronome() {
    val n=d.n("bpm",100);val beats=d.n("beats",4)
    val playing=v.b("playing")
    val delta=if(playing)(SystemClock.elapsedRealtime()-v.l("begin")).coerceAtLeast(0)else 0
    val pos=delta*n/60000.0
    val beat=pos.toInt()%beats
    for(i in 0 until beats){
        val x=240f+(i-(beats-1)*.5f)*min(44f,352f/beats)
        val color=if(i==0 && d.b("accent",true))colors.alertInk else accent
        val active=playing && i==beat
        if(active)glow(x,95f,30f,fade(color,93))
        dot(x,95f,if(active)13f else 9f,fade(color,if(active)250 else 78))
    }
    fun change(bpm:Int){d.set("bpm" to bpm.coerceIn(30,260));if(playing)pad.sound(true)}
    btn("−",35,142,72,66,0,29){change(n-5)}
    middle("$n",186,51,ink,210,240)
    middle("BPM",220,16,muted)
    action("输入速度",119,128,239,96){pad.number("每分钟拍数",n.toString(),30.0,260.0,true){change(it.toInt())}}
    btn("＋",373,142,72,66,0,27){change(n+5)}
    middle((if(d.b("accent",true))"首拍重音" else "均匀拍点")+"   ·   每小节 $beats 拍",262,17,accent)
    buttons("$beats / 4" to {
        pad.choose("每小节拍数",(1..9).map{"$it / 4"}){d.set("beats" to it+1);if(playing)pad.sound(true)}
    },"重音" to {d.set("accent" to !d.b("accent",true));pad.soundChanged()},"点按测速" to {
        val ms=SystemClock.elapsedRealtime()
        val last=v.l("tap")
        val diff=ms-last
        val taps=if(diff in 200..2000)(v.strings("taps")+diff.toString()).takeLast(5)else emptyList()
        v.set("taps" to taps,"tap" to ms)
        if(taps.isNotEmpty())change((60000/taps.map{it.toDouble()}.average()).roundToInt())else pad.toast("按节奏继续点击")
    },(if(playing)"停止" else "开始") to {pad.sound(!playing)})
}
private fun Face.synthesizer() {
    val playing=v.b("playing");val recording=v.b("recording")
    val list=if(recording)v.rows("melody")else d.rows()
    val len=if(recording)16000 else d.n("len",1)
    val cursor=when{
        recording->(now-v.l("recordAt")).toInt().coerceAtLeast(0)
        playing->((SystemClock.elapsedRealtime()-v.l("begin"))%len).toInt()
        else->0
    }
    val playingKey=list.lastOrNull{it.optInt("at")<=cursor}?.optInt("note")
    label(when{recording->"录音符  ${fmt(cursor/1000.0,1)} / 16 秒";playing->"循环乐句";list.isEmpty()->"点琴键试音";else->"${list.size} 个音符 · ${fmt(len/1000.0,1)} 秒"},23,87,272,17,if(recording)colors.alertInk else accent)
    label("C4 – C5",451,87,130,16,muted,550,right)
    box(20,101,440,45,soft,12)
    for(note in list){
        val x=30+420f*note.optInt("at")/len
        dot(x,138-note.optInt("note")*2.7f,3.5f,accent)
    }
    if(recording || playing){
        val x=30+420f*cursor/len
        line(x,106f,x,141f,colors.alertInk,2f)
    }
    fun touch(i:Int) {
            val ms=System.currentTimeMillis()
            pad.playNote(pitch(i),485)
            v.set("key" to i,"pressed" to ms)
            if(recording && list.size<128 && ms-v.l("recordAt") in 0..15999)v.save(list+obj("at" to (ms-v.l("recordAt")).toInt(),"note" to i),"melody")
    }
    fun lit(i:Int)=(playing && playingKey==i) || (v.n("key",-1)==i && now-v.l("pressed")<280)
    val dark=listOf(0,1,3,4,5)
    for(i in 0..7){
        val x=20+i*55
        val c=if(lit(i))col("FFCB82") else col("F4F2F0")
        box(x,158,52,118,c,11)
        middle("CDEFGABC"[i].toString(),259,18,col("333542"),48,x+25)
        action("白键 ${i+1}",x,218,54,60){touch(i)}
        val start=if(i-1 in dark)12 else 0
        action("琴键 ${i+1}",x+start,158,54-start-(if(i in dark)14 else 0),60){touch(i)}
    }
    for((j,i)in dark.withIndex()){
        val x=20+i*55+40
        box(x,158,26,60,if(lit(8+j))col("FFAC5C") else col("282A33"),6)
        action("黑键 ${j+1}",x,158,26,60){touch(8+j)}
    }
    buttons("清除" to {pad.ask("清除已存乐句？"){pad.sound(false);v.set("recording" to false);d.set("rows" to null,"len" to null)}},
        (if(recording)"保存" else "录制") to {
            if(recording)pad.finishLoop(System.currentTimeMillis())else {
                pad.sound(false);v.set("recording" to true,"recordAt" to System.currentTimeMillis(),"melody" to null)
            }
        },(if(playing)"停止" else "循环播放") to {
            if(recording)pad.finishLoop(System.currentTimeMillis())
            if(d.rows().isEmpty())pad.toast("请先录制乐句")else pad.sound(!playing)
        })
}
