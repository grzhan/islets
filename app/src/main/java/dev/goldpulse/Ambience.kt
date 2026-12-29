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
    val clock=Instant.ofEpochMilli(now).atZone(shanghai)
    val weather=if(pad.store.sandbox)null else pad.app.daily.shanghaiWeather?.takeUnless{it.stale(now/1000)}
    val time=d.n("mode")
    val forced=d.n("sky")
    val daylight=when(time){0->weather?.day?:(clock.hour in 6..17);1->true;else->false}
    val wet=when(forced){0->(weather?.code?:0) in 51..99;1->false;else->true}
    clip(20f,65f,440f,214f,22f)
    g.translate(20f,65f)
    skyline(440f,214f,daylight,wet,true)
    if(daylight && clock.hour in listOf(6,7,16,17))glow(290f,99f,169f,col("7FF99D65"))
    if(wet)for(i in 0..39) {
        val x=(i*97%440).toFloat();val y=(i*41+(now/1000)%210)%210f
        line(x,y,x-3,y+10,col("59DCEBFF"),1.5f)
    }
    if(!d.b("minimal")){
        val c=if(!daylight || colors.dark)col("FBFDFF") else col("1F3445")
        label("上海  ·  "+weekday(clock.toLocalDate()),26,49,184,17,c)
        label(bj(now),23,102,208,43,c,620)
        label(when{
            time>0 || forced>0->"自选景色"
            weather!=null->"${weather.description}   ${weather.temp}°"
            else->"按上海时间"
        },26,139,190,18,c)
        if(time==0 && forced==0 && weather!=null)label("Open-Meteo",26,165,179,14,fade(c,176))
    }
    g.restore()
    buttons(listOf("自动昼夜","白天","夜晚")[time] to {d.cycle("mode",3)},
        listOf("跟随天气","晴空","雨天")[forced] to {d.cycle("sky",3)},(if(d.b("minimal"))"显示时间" else "纯风景") to {d.toggle("minimal")})
}
private fun Face.fishTank() {
    val t=if(d.b("frozen"))d.f("still") else now%3600000/1000.0
    val age=(now-v.l("feed"))/1000.0
    val target=v.f("x",225.0)
    val count=d.n("count",5)
    val mode=d.n("decor")
    clip(20f,62f,440f,220f,22f)
    tint(20f,62f,440f,220f,0f,col("408E9E"),col("073957"))
    glow(90f,64f,240f,col("8659F6E8"))
    for(i in 0..3){
        val x=74+i*67f
        poly(col("106BFFFF"),x,62f,x+25f,62f,x-25,281f,x-90f,281f)
    }
    for(i in 1..29) {
        val x=22f+(i*127)%432+3*sin(i+t).toFloat()
        val y=279-((i*79+t*(13+i%4*4))%224).toFloat()
        dot(x,y,1.1f+i%3,col("59DDFBFF"),.9f)
    }
    for(i in 0..42)dot(18+i*11f,284f+(i*37%11),13f+i%4,col(if(i%2==0)"326171" else "447B79"))
    if(mode!=2)for(i in 0..18){
        val x=26f+i*16%93+if(i>9)326 else 0
        val a=10*sin(t*1.3+i).toFloat()
        val high=26+i*47%84
        val path=Path().apply {
            moveTo(x,287f);quadTo(x-16,251f,x+a,276f-high);quadTo(x-4+a,233f,x+8f,287f);close()
        }
        g.drawPath(path,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=col(if(i%2==0)"379D85" else "185D60")})
    }
    if(mode!=1)for(i in 1..6) {
        val x=311f+i*18
        dot(x,275f-i%3*9f,16f+i%4*7,col(if(i%2==0)"245571" else "547985"))
        arc(x,275f-i%3*9f,13f+i%4*7,210f,71f,col("505DBAD0"),3f)
    }
    for(i in 0 until count){
        val phase=t*(.38+i%3*.07)+i*2.31
        val homeX=240+sin(phase)*(143+i%4*9)
        val homeY=163+cos(phase*.63+2*i)*66
        val mix=if(age in .0..7.0 && !d.b("frozen"))min(1.0,age/(1.4+i*.17))*min(1.0,(7-age)*.39) else 0.0
        val x=(homeX*(1-mix)+(target+sin(i*1.62)*33)*mix).toFloat()
        val y=(homeY*(1-mix)+(83+min(136.0,age*34)+cos(2.2*i)*21)*mix).toFloat()
        val dir=if(if(mix>.2)target>x else cos(phase)>0)1f else -1f
        val scale=.72f+(i%4)*.14f
        val c=listOf("FF9665","FFE284","E3F9F7","67DBD6","FFE2B6")[i%5]
        g.save();g.translate(x,y);g.scale(dir*scale,scale)
        g.rotate((sin(t*3+i)*8).toFloat())
        val tail=(sin(t*7+i)*5).toFloat()
        poly(col(c),-12f,0f,-31f,-12f+tail,-27f,tail,-31f,13f+tail)
        val oval=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=col(c)}
        g.drawOval(-17f,-10f,20f,10f,oval)
        arc(2f,-1f,8f,101f,156f,col("94FFFFFF"),4f)
        dot(12f,-2f,2.7f,col("173450"));dot(13f,-3f,.95f,Color.WHITE)
        g.restore()
    }
    if(age in 0.0..4.0)for(i in 0..6)dot((target+cos(i*2.5)*i*5).toFloat(),(71+age*34+i*4).toFloat(),2.6f,col("FFC174"))
    g.restore()
    fun feedAt(x:Int){if(d.b("frozen"))d.set("frozen" to false);v.set("feed" to System.currentTimeMillis(),"x" to x)}
    for(i in 0..7)action("投喂",20+i*55,63,55,218){feedAt(48+i*55)}
    buttons("布景" to {d.cycle("decor",3)},"鱼群" to {pad.choose("鱼的数量",listOf("三条","五条","七条","九条")){d.set("count" to 3+it*2)}},
        (if(d.b("frozen"))"继续" else "暂停") to {d.set("still" to t,"frozen" to !d.b("frozen"))},"投喂" to {feedAt((82..395).random())})
}
private fun Face.hearth() {
    val t=if(d.b("frozen"))0.0 else now%600000L/1000.0
    val level=d.n("heat",1)
    val fire=level+1
    val speaker=v.b("playing")
    clip(20f,63f,440f,217f,22f)
    tint(20f,63f,440f,217f,0f,col("201924"),col("351E25"))
    val amount=(1+.13*sin(6*t)+.08*sin(13*t)).toFloat()
    glow(239f,210f,100f+(29f+level*26)*amount,col("CAF95626"))
    for(i in 0..16){
        val h=(t*(34+i*39%48)+i*51)%(90+level*39)
        dot((230+sin(i*4.3)*96+sin(t*3+i*8)*13).toFloat(),(240-h).toFloat(),1f+i%3*.68f,fade(col("FFD378"),(255-h).toInt()))
    }
    for(layer in 0..2)for(i in 0..8) {
        val x=126f+i*28f
        val h=(51+level*25+sin(5*t+2*i)*18+cos(t*7+i)*11+33*(1-abs(4-i)/4.0))*(1-.27*layer)
        val bend=(sin(t*4+4*i)*19+cos(t*7+i)*10).toFloat()
        val top=(244-h).toFloat()
        val path=Path().apply{
            moveTo(x-26,246f)
            cubicTo(x-51,210f,x+6,top+42,x+bend,top)
            cubicTo(x+11+bend,top+28,x+49,205f,x+24,246f);close()
        }
        g.drawPath(path,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=col(listOf("C5FF6128","E8FFA632","FBEDE894")[layer])})
    }
    for(i in 0..2){
        g.save();g.translate(239f+(i-1)*62,244f+if(i==1)12 else 0)
        g.rotate((i-1)*(12+level*3f))
        tint(-83f,-12f,166f,25f,11f,col("9E5034"),col("442329"))
        for(j in 0..7)line(-73f+j*19,-6f+j%4*4,-58f+j*19,-8f+j%4*4,col("5CD66B37"),2f)
        dot(79f,0f,12f,col("C47B50"));dot(79f,0f,6f,col("805133"),2f)
        g.restore()
    }
    g.restore()
    fun heat(i:Int){d.set("heat" to i);pad.soundChanged()}
    action("拨动木柴",20,62,440,217){heat(fire%3)}
    buttons(("火势 "+listOf("微","中","旺")[level]) to {heat(fire%3)},
        (if(d.b("frozen"))"继续画面" else "静止画面") to {d.toggle("frozen")},(if(speaker)"静音" else "打开柴火声") to {pad.sound(!speaker)})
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
