package dev.goldpulse

import android.graphics.*
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.*
import org.json.JSONObject
import java.time.*
import java.io.File
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry
import kotlin.math.abs

private class Trial(val shop:Workshop,id:Int) {
    val p=Pad(shop,spec(id))
    val d get()=p.d
    val v get()=p.v
    fun view()=Face(p,System.currentTimeMillis(),Palette.Light).render()
    fun tap(s:String){
        val f=view()
        val key=f.targets.firstOrNull{it.label==s}?.key?:error("${p.id}: missing $s in ${f.targets.map{it.label}}")
        f.tap(key)
    }
    fun type(text:String){
        val draft=checkNotNull(p.edit){"${p.id}: no input"}
        val problem=draft.save(text)
        check(problem==null){"${draft.title}: $problem"}
        if(p.edit===draft)p.edit=null
    }
    fun select(i:Int) {
        val pick=checkNotNull(p.pick){"${p.id}: no menu"}
        check(i in pick.options.indices)
        p.pick=null
        pick.select(i)
    }
    fun confirm(){
        val q=checkNotNull(p.question)
        p.question=null;q.confirm()
    }
}
internal fun fullBehavior(app:IsletsApp) {
    val s=Workshop(app,true)
    fun test(i:Int,body:Trial.()->Unit) {
        val t=Trial(s,i)
        try {t.body();t.view()}catch(e:Throwable){throw IllegalStateException("Behavior $i: ${e.message}",e)}finally {t.p.close()}
    }
    val today=LocalDate.now()
    val now=System.currentTimeMillis()
    test(2){
        tap("＋ 添加");type("准备演示")
        tap("编辑待办");select(1);type(today.plusDays(1).toString())
        check(d.rows().single().getString("due")==today.plusDays(1).toString())
        tap("编辑待办");select(3)
        check(s.record(1).s("task")=="准备演示")
        val id=d.rows().single().getString("id")
        p.movePriority(id,3)
        check(d.rows().single().getInt("q")==3)
        tap("勾选");check(d.rows().single().getBoolean("done"))
        tap("勾选")
    }
    test(1){
        tap("选择待办".takeIf{d.s("task").isEmpty()}?:"准备演示");select(1)
        tap("开始");check(d.l("end")>now)
        tap("暂停");check(d.l("end")==0L && d.l("left")>0)
        tap("继续");check(d.l("end")>now)
        repeat(4){ j->
            d.set("break" to false,"end" to now-2000L)
            p.syncTomato(now)
            check(d.b("break") && d.l("end")==now-2000+(if(j<3)5 else 15)*MINUTE)
            p.syncTomato(now);check(d.focusLog().size==j+1)
            p.syncTomato(d.l("end"));check(!d.b("break"))
        }
    }
    test(3){
        tap("＋ 添加时间块");type("09:00-10:20 晨会")
        tap("＋ 添加时间块")
        check(p.edit?.save?.invoke("10:00-11:30 设计")?.contains("已有") == true)
        type("10:20-11:30 设计")
        check(nextGap(566,d.rows())==Pair(690,1440))
        check(nextGap(0,d.rows())==Pair(0,540))
        check(nextGap(0,listOf(obj("from" to 0,"to" to 1440)))==null)
    }
    test(5){
        tap("＋ 新任务");type("整理项目")
        tap("管理任务");select(1);check(d.rows("project0").first().optInt("lane")==1)
        tap("管理任务");select(2);check(d.rows("project0").first().optInt("lane")==2)
    }
    test(6){
        tap("添加议题");type("现状");type("5")
        tap("议程");select(0);type("计划");type("3")
        tap("开始");check(d.l("end")>=now+300000L)
        tap("暂停");tap("继续");tap("下一项");check(d.n("pos")==1 && d.l("end")>=now+180000L)
        tap("结束");check(d.n("pos")==0 && d.l("end")==0L)
    }
    test(7) {
        tap("添加习惯");type("阅读")
        tap("管理");select(2);type("135")
        tap("今天打卡");check(d.strings("habit0").contains(today.toString()))
        tap("管理");select(0);type("喝水")
        tap("管理");select(2);type("24")
        tap("喝水  ▾");select(0)
        tap("管理");select(3);confirm()
        check(d.strings("names")==listOf("喝水") && d.strings("days0")==listOf("2","4") && d.strings("habit0").isEmpty())
    }
    test(8) {
        tap("设置目标名称");type("小目标")
        tap("＋ 里程碑");type("开始")
        tap("○  开始");check(d.rows().single().getBoolean("done"))
    }
    test(9) {
        tap("开始");tap("开始");tap("停止")
        check(d.n("active")==-1 && d.count()==2 && p.advance(now)==30000L)
    }
    test(11){
        tap("＋ 新便签");type("第一张\n第二行")
        tap("换色");check(d.rows().single().optInt("color")==1)
        tap("更多");select(0);check(d.rows().single().optBoolean("pin"))
        tap("编辑便签");type("好好睡觉");check(d.rows().single().getString("text")=="好好睡觉")
    }
    test(12){
        p.example()
        val paths=p.pen.strokes(d.rows())
        check(paths.size==5 && paths.first().second===p.pen.strokes(d.rows()).first().second)
        tap("撤销");check(d.count()==4)
        tap("清空");confirm();check(d.count()==0)
    }
    test(13) {
        tap("导入文字");type("第一行\n第二行\n第三行")
        tap("滚动");check(p.advance(now+300)==50L)
        check(p.advance(now+60000)==30000L && v.l("start")==0L)
        tap("重播");tap("暂停");check(v.l("start")==0L)
    }
    test(16){
        tap("制作闪卡");type("问题");type("答案")
        tap("翻面");tap("再学一次");val a=d.rows().single().getLong("due")
        tap("看答案");tap("记住了");check(d.rows().single().getLong("due")>a)
    }
    test(17){
        tap("＋ 添加书籍");type("书名");type("310")
        tap("摘录");type("今日阅读");tap("记录页码");type("77")
        check(d.rows().single().getInt("pos")==77 && d.rows().single().getString("quote")=="今日阅读")
    }
    test(18){
        repeat(3){tap("＋ 分支");type("分支 $it");tap("进入分支")}
        check(d.count()==3)
        tap("上一级");tap("编辑");select(2);confirm()
        check(d.count()==1)
    }
    test(31){
        tap("＋ 添加");type("第一天");type("2024-02-29")
        check(d.rows().first().optString("date")=="2024-02-29")
    }
    test(40){
        tap("开始");d.set("start" to now-2500);tap("计圈");tap("暂停")
        check(d.rows().first().optLong("span")>=2500)
        tap("重置");confirm();check(d.rows().isEmpty())
    }
    test(43){
        tap("＋ 150");tap("＋ 250");tap("自定义");type("400");check(d.rows().sumOf{it.getInt("ml")}==800)
        tap("撤销");check(d.rows().size==2)
    }
    test(45){
        val a=d.routine();check(a.size==11 && a[1].name=="休息")
        check(phaseIndex(a,30000)==1 && phaseIndex(a,45000)==2)
        tap("开始");p.lifestyleTick(d.l("start")+31000);check(d.n("prev")==1)
        p.lifestyleTick(d.l("start")+500000);check(d.l("start")==0L)
    }
    test(46){tap("＋ 商品");type("日用品");select(4);type("18.50");type("2");tap("勾选商品");check(d.rows().single().getBoolean("got"))}
    test(47){tap("＋ 添加食材");type("鸡蛋");type(today.plusDays(1).toString());check(d.rows().size==1)}
    test(50){val count=view().targets.size;tap("重置");check(view().targets.size==count)}
    test(51){
        for(x in listOf("8","0","+","5","%","="))tap(x)
        check(d.s("val")=="84")
        for(x in listOf("AC","1","÷","0","="))tap(x)
        check(p.notice.contains("零"));tap("AC")
        tap("历史");select(0);check(d.s("val")=="84")
    }
    test(52){
        check(abs(convertUnit(2,0,1,100.0)-212)<1e-6)
        check(convertUnit(4,1,7,1.0)==1024.0)
        check(abs(convertUnit(0,4,1,1.0)-2.54)<1e-6)
        tap("交换");check(d.f("v")==100.0)
    }
    test(54){
        tap("添加参与人");type("甲 乙 丙")
        tap("＋ 支出");type("交通费");type("100");select(0);tap("保存")
        val net=balances(d.strings("people"),d.rows())
        check(net.contentEquals(longArrayOf(6666,-3333,-3333)))
        check(settle(d.strings("people"),net).size==2)
        tap("结算")
    }
    test(56){
        val value="浮岛 · https://example.org/hello?x=41&y=中文"
        tap("输入文字或链接");type(value)
        val qr=makeQr(value)
        val n=qr.width*6
        val pixels=IntArray(n*n){i-> if(qr[(i%n)/6,(i/n)/6])Color.BLACK else Color.WHITE}
        check(QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(n,n,pixels)))).text==value)
        tap("放大");tap("缩小")
    }
    test(57) {
        for(color in listOf("#177CC6","#8CACB4","#F4BCFE","#010201","#999999","#EB8DCC","#FF00CC")){
            tap("输入 HEX");type(color)
            tap("输入 HEX");check(p.edit?.initial==color){"HEX changed from $color to ${p.edit?.initial}"};p.edit=null
        }
    }
    test(58){check(matchesOf("([A-Z]+)([0-9]+)","PICO123").single().contains("#2  123"));check(matchesOf("(a+)+$","a".repeat(1500)+"x").isEmpty())}
    check(parseTime("1970-01-01 00:00:00",ZoneOffset.UTC)==0L)
    check(parseTime("2027-02-29 00:00:01",shanghai)==null)
    val body="<rss><channel><item><title>A &amp; B</title><link>https://example.org/story</link></item></channel></rss>"
    check(rssEntries(body,"https://example.org/").single().optString("title")=="A & B")
    val atom="""<feed xmlns="http://www.w3.org/2005/Atom"><entry><title>试试</title><link rel="alternate" href="/posts/1"/></entry></feed>"""
    check(rssEntries(atom,"https://example.org/").single().optString("url")=="https://example.org/posts/1")
    check(rssEntries(body.replace("https://example.org/story","javascript:foo"),"https://example.org/").isEmpty())
    check(runCatching{rssEntries("<!DOCTYPE root>"+body,"https://example.org/")}.isFailure)
    val noon=parseTime("2027-01-04 12:00:00",shanghai)!!
    check(trading(noon,true,holidays(null,true)).state=="午休")
    check(trading(noon-86400000L,true,holidays(null,true)).state=="休市日")
    val ny=ZoneId.of("America/New_York")
    val shortDay=trading(parseTime("2027-11-26 12:00:00",ny)!!,false,holidays(null,false))
    check(shortDay.early && shortDay.open && shortDay.transition==parseTime("2027-11-26 13:00:00",ny))
    check(renewal(obj("date" to "2026-01-31","period" to 0),LocalDate.parse("2026-02-02")).toString()=="2026-02-28")
    check(renewal(obj("date" to "2026-01-31","period" to 0),LocalDate.parse("2026-03-01")).toString()=="2026-03-31")
    test(66){tap("＋ 资产");type("现金");type("188.50");tap("快照");confirm();check(d.rows("months").single().optDouble("total")==188.5)}
    test(68){
        tap("＋ 记一笔");select(1);type("18.60");type(today.toString())
        check(d.rows().single().getDouble("cost")==18.6);tap("明细")
    }
    for(i in 0..12){
        val p=i/12f
        val a=Math.toRadians(armAngle(p).toDouble())+kotlin.math.atan2(20.0,108.0)
        check(abs(armProgress(228f-110*kotlin.math.sin(a).toFloat(),87f+110*kotlin.math.cos(a).toFloat())-p)<0.0001)
    }
    test(81) {
        repeat(6){tap(if(it==0)"掷铜钱" else "再掷一次")}
        check(d.rows().size==1);tap("看卦意");confirm();tap("重起");check(d.strings("signs").isEmpty())
        for(i in 0..63){
            val toss=(0..5).map{j->if(i and (1 shl j)>0)9 else 6}
            check(hexagram(toss,false)==i && hexagram(toss,true)==63-i)
        }
    }
    test(82){tap("领养");type("芽芽");tap("装扮");select(2);check(d.n("hat")==2);tap("哄睡");check(petNeeds(d,now+3*3600000L).sleep==100);tap("叫醒");tap("喂食")}
    test(84){tap("让邮差出发");select(0);d.set("until" to now-1);tap("拆开信件");check(d.rows().size==1)}
    test(85){tap("敲一下");tap("敲一下");check(d.n("total")==2 && v.n("chain")==2)}
    test(86){tap("抽三张");check(d.strings("hand").toSet().size==3);tap("写故事");type("一次落潮");check(d.rows().size==1)}
    test(87){tap("转起来");v.set("spin" to now-5000L);tap("排除此项");check(d.rows().size==3)}
    test(88){tap("锁定骰子");tap("重掷");check(d.rows().first().getInt("n")==2)}
    test(89){tap("今天");select(1);type("今天顺利");check(d.rows().single().getInt("index")==1)}
    test(90){tap("写一封信");type("测试");type(today.toString());type("收到！");check(d.unsealed(now)==1);tap("测试");select(0);check(d.unsealed(now)==0)}
}

internal fun gameChecks(app:IsletsApp) {
    val s=Workshop(app,true)
    fun test(i:Int,body:Trial.()->Unit) {
        val t=Trial(s,i)
        try {t.body();t.view()}catch(e:Throwable){throw IllegalStateException("Game $i: ${e.message}",e)}finally{t.p.close()}
    }
    test(91) {
        val date=LocalDate.now()
        val initial=dailySudoku(p,date)
        check(initial.length==81 && initial.indices.none{conflict(initial,it)})
        val i=initial.indexOf('0')
        val duplicate=initial.indices.first{initial[it]!='0' && sameCellUnit(it,i)}
        tap("第 ${i/9+1} 行 ${i%9+1} 列");tap("候选 · 关");tap("7")
        check(d.numbers("notes")[i]==64)
        tap("候选 · 开");tap(initial[duplicate].toString());check(conflict(d.s("grid"),i))
        tap("擦除");check(d.s("grid")==initial)
    }
    test(92) {
        tap("格子 1")
        val mines=d.numbers("mines")
        check(mines.size==10 && d.s("cells")[0]=='0' && neighbors(0,8).none{it in mines})
        for(i in 0 until 64)if(i !in mines && d.s("cells")[i]=='.')tap("格子 ${i+1}")
        check(d.n("status")==1)
        tap("新一局");tap("格子 24");tap("格子 "+(d.numbers("mines").first()+1));check(d.n("status")==2)
    }
    test(93){
        tap("重新洗牌")
        val deck=d.numbers("deck")
        for(i in 0..5){tap("翻牌 ${deck.indexOf(i)+1}");tap("翻牌 ${deck.lastIndexOf(i)+1}")}
        check(d.numbers("matched").size==12 && d.n("best")==12)
    }
    check(winLine(listOf(9,15,10,29,11,19,12,31,13)).isEmpty())
    for(delta in listOf(1,10,11,12))check(winLine(List(9){if(it%2==0)5+delta*(it/2)else 96+it}).size==5)
    test(94){
        val moves=listOf(31,23,42,24,53,25,64,26,75)
        for(i in moves){val frame=view();frame.tap(frame.targets.single{it.label=="选择落点" && it.x==22+i%11*25 && it.y==64+i/11*25}.key);tap("落子")}
        check(winLine(d.numbers("moves")).isNotEmpty());tap("悔棋");check(winLine(d.numbers("moves")).isEmpty())
    }
    test(95){
        repeat(3){tap("提示");tap("灯 ${v.n("hint")+1}")}
        check(lampState(d.n("bits"))==0x1ffffff);tap("下一关");check(d.n("level")==2)
    }
    test(96) {
        tap("图块 1");tap("图块 5")
        val q=d.numbers("piece")
        check(q.size==9 && q[0]==0)
        for(j in 0..8) {
            val i=d.numbers("piece").indexOf(j)
            if(i!=j){tap("图块 ${j+1}");tap("图块 ${i+1}")}
        }
        check(d.numbers("piece")==List(9){it})
    }
    test(97){
        check(answer24(listOf(5,5,5,1).map{Value(it.toDouble(),"$it")})!=null)
        tap("1");tap("÷");tap("5");tap("5");tap("−");tap("0.2");tap("5");tap("×");tap("4.8")
        check(abs(d.rows().single().optDouble("n")-24.0)<1e-7)
        check(answer24(List(4){Value(1.0,"1")})==null)
    }
    test(98) {
        val maps=levels(p).list("docks")
        check(maps.size==12)
        for((i,m)in maps.withIndex()) {
            val board=Dock(m.getString("map"))
            val solution=m.getString("answer")
            check(board.solved(board.after(solution)))
            for(c in solution)tap("↑→↓←"["URDL".indexOf(c)].toString())
            check(d.s("path")==solution)
            tap("撤销");tap("↑→↓←"["URDL".indexOf(solution.last())].toString())
            tap("下一关");check(d.n("level")==(i+1)%maps.size)
        }
    }
    test(99){
        val pics=levels(p).list("shapes")
        check(pics.size==16)
        for(r in pics) {
            val s=r.getString("grid").replace("/","")
            for(i in s.indices)if(s[i]=='1') tap("方格 ${i+1}")
            tap("下一幅")
        }
    }
    test(100) {
        v.set("sequence" to listOf("0","2","1"),"cursor" to 0)
        tap("音符 1");tap("音符 3");tap("音符 2")
        check(d.n("best")==3)
        v.set("cursor" to 0);tap("音符 4");check(v.b("miss"))
    }
}

internal suspend fun matrix(app:IsletsApp,start:Int,end:Int,folder:File,clicks:Boolean):String {
    var count=0
    var taps=0
    fun validate(f:Art){
        check(f.targets.isNotEmpty())
        check(f.targets.map{it.key}.toSet().size==f.targets.size)
        f.targets.forEach { h->
            check(h.x>=0 && h.y>=0 && h.x+h.w<=f.w && h.y+h.h<=f.h && h.w>0 && h.h>0){"outside $h"}
        }
    }
    for(dark in listOf(false,true))for(demo in listOf(true,false)){
        val palette=if(dark)Palette.Dark else Palette.Light
        val theme=if(dark)"dark" else "day"
        val name=theme+if(demo)"" else "-empty"
        val zip=if(clicks)null else ZipOutputStream(File(folder,"$name.zip").outputStream().buffered()).apply{setLevel(0)}
        val bitmap=Bitmap.createBitmap(WW*2,WH*2,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(bitmap).apply{scale(2f,2f)}
        try {
            for(i in start..end){
                val s=Workshop(app,true)
                var step="example"
                fun open():Pad=Pad(Workshop(app,true),spec(i)).also {if(demo)it.example()}
                try {
                    val pad=open()
                    val time=System.currentTimeMillis()
                    val face=Face(pad,time,palette).render()
                    validate(face)
                    if(zip!=null){
                        bitmap.eraseColor(Color.TRANSPARENT)
                        canvas.drawPicture(checkNotNull(face.picture))
                        zip.putNextEntry(ZipEntry("$name/card$i.webp"))
                        check(bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY,94,zip));zip.closeEntry()
                    }
                    if(clicks && !dark && i !in listOf(14,24,26,27,28,29,30,71,76,77,80)) {
                        val keys=face.targets.filter{it.key.startsWith("tap")}
                        for(hit in keys) {
                            step="tap ${hit.label}"
                            val trial=open()
                            try{
                                val before=Face(trial,time,palette).render()
                                before.tap(hit.key)
                                validate(Face(trial,time+125,palette).render())
                                taps++
                            }finally{trial.close()}
                            if(taps%30==0)yield()
                        }
                    }
                    count++
                    pad.close()
                    if(clicks){
                        step="detail";s.detail=i;validate(libraryArt(s,palette))
                    }
                }catch(e:Throwable){throw IllegalStateException("Matrix $i $name $step ${e.message}",e)}
                yield()
            }
        }finally{bitmap.recycle();zip?.close()}
    }
    return "$count frames, $taps independent tap sequences"
}
