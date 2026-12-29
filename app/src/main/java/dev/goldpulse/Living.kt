package dev.goldpulse

import android.graphics.*
import org.json.JSONObject
import java.time.*
import java.time.temporal.ChronoUnit
import kotlin.math.*
import kotlin.random.Random

internal fun Face.living() {
    when(id) {
        41->rain()
        42->air()
        43->drink()
        44->stand()
        45->training()
        46->basket()
        47->fridge()
        48->recipe()
        49->coffee()
        50->packing()
    }
}
private val pollutants=listOf("pm2_5","pm10","ozone","nitrogen_dioxide","sulphur_dioxide","carbon_monoxide")
private val airLabels=listOf("PM2.5","PM10","O₃","NO₂","SO₂","CO")
internal fun conditions(id:Int,city:City):Request {
    val region=city.id
    val coords="latitude=${city.lat}&longitude=${city.lon}&timeformat=unixtime"
    if(id==41)return Request("rain$region",30) {
        val raw=remoteText("https://api.open-meteo.com/v1/forecast?$coords&hourly=precipitation_probability,precipitation&forecast_hours=25")
        val a=JSONObject(raw).getJSONObject("hourly")
        // The quantities describe the preceding hour. Display the start of each interval.
        val hrs=(1..24).mapNotNull { i->
            val prob=a.getJSONArray("precipitation_probability").optInt(i,-1)
            val volume=a.getJSONArray("precipitation").optDouble(i)
            if(prob in 0..100 && volume.isFinite())obj("t" to a.getJSONArray("time").getLong(i-1)*1000L,"p" to prob,"mm" to volume) else null
        }
        check(hrs.isNotEmpty());feedRows(hrs)
    }
    return Request("air$region",45) {
        val keys=(listOf("us_aqi")+pollutants.map{"us_aqi_$it"}+pollutants).joinToString(",")
        val r=JSONObject(remoteText("https://air-quality-api.open-meteo.com/v1/air-quality?$coords&current=$keys")).getJSONObject("current")
        require(r.getInt("us_aqi")>=0)
        r
    }
}
private fun Face.rain() {
    val city=pad.currentPlace()
    val data=feed
    val all=data?.list().orEmpty()
    if(all.isEmpty())onlineEmpty("Open-Meteo")
    else {
        val start=page(all.size,8)*8
        val range=all.drop(start).take(8)
        val best=range.minBy{it.optDouble("p")+it.optDouble("mm")*10}
        val low=best.optInt("p")<=25 && best.optDouble("mm")<=.1
        val at=best.optLong("t")
        val date=city.localTime(at).toLocalDate()
        label((if(low)"少雨时段  " else "相对少雨  ")+city.time(at)+"–"+city.time(at+3600000),22,90,291,19,ink,660)
        label("${date.monthValue}/${date.dayOfMonth} · 毫米",456,90,148,15,muted,520,right)
        range.forEachIndexed {i,r->
            val x=47+i*55
            val active=r==best
            val prob=r.optInt("p")
            val mm=r.optDouble("mm")
            val color=if(active)colors.rising else colors.tone("2E76B4","8DCAFF")
            if(active)box(x-25,102,50,144,fade(color,31),15)
            middle("$prob%",127,14,color,48,x)
            val h=max(3,prob*60/100)
            box(x-11,136,22,62,fade(color,20),10)
            box(x-11,198-h,22,h,fade(color,202),min(h/2,10))
            val hour=city.time(r.optLong("t"))
            middle(if(hour.endsWith(":00"))hour.take(2)+"时" else hour,217,14,ink,50,x)
            middle(fmt(mm,1),238,14,muted,50,x)
            action("逐时降水",x-26,102,52,145){
                pad.read("${city.time(r.optLong("t"))} 起一小时","降水概率 $prob%\n预计降水量 ${fmt(mm,2)} 毫米\n时间为${city.name}当地时间，模型预报仅供参考。")
            }
        }
        middle("Open-Meteo    ·    ${stamp()}",274,15,muted)
    }
    pager(all.size,8)
    btn("城市",215,293,109){pad.pickCity()}
    btn("刷新",334,293,126,kind=1){pad.refreshData(true)}
}
private fun Face.air() {
    val r=feed
    if(r==null)onlineEmpty("CAMS · Open-Meteo")
    else {
        val n=r.optInt("us_aqi")
        val i=listOf(50,100,150,200,300).count{it<n}
        val c=when(i){0->colors.rising;1->colors.tone("907019","FFDD83");2->colors.tone("AC5123","FFA765");else->colors.alertInk}
        val p=pollutants.indices.maxBy{r.optInt("us_aqi_"+pollutants[it])}
        ring(116,164,76,n/300.0,c,13)
        middle("US AQI",132,16,muted,127,116)
        middle(n.toString(),181,42,c,132,116)
        middle(listOf("优","良","敏感人群不佳","不健康","很不健康","严重")[i],207,16,c,130,116)
        label("首要  "+airLabels[p],228,99,212,21,ink,660)
        pollutants.indices.sortedByDescending{r.optInt("us_aqi_"+pollutants[it])}.take(4).forEachIndexed{j,k->
            val y=132+j*30
            label(airLabels[k],230,y,82,16,muted)
            label(fmt(r.optDouble(pollutants[k]),1)+" μg/m³",451,y,136,16,ink,580,right)
        }
        val t=r.optLong("time")*1000
        middle("CAMS / Open-Meteo   ·   当地 ${pad.currentPlace().time(t)}   ·   ${stamp()}",269,14,muted)
    }
    buttons(pad.currentPlace().name to {pad.pickCity()},"详情" to {
        if(r!=null)pad.read("模型估算 · 美标 AQI",pollutants.mapIndexed{i,k->"${airLabels[i]}   ${fmt(r.optDouble(k),1)} μg/m³"}.joinToString("\n")+"\nCAMS 全球预报 · Open-Meteo\n不等同于国内站点实测 AQI。") else pad.toast("等待更新")
    },"刷新" to {pad.refreshData(true)})
}

private fun Face.drink() {
    val goal=d.n("goal",1800)
    val rows=d.rows()
    val entries=rows.filter{it.optString("day")==day}
    val n=entries.sumOf{it.optInt("ml")}
    val blue=colors.tone("1679AB","81D2FF")
    val p=(n.toDouble()/goal).coerceAtMost(1.0)
    clip(37f,88f,147f,172f,32f)
    box(37,88,147,172,fade(blue,28))
    for(i in 0..1) {
        val wave=Path().apply {
            moveTo(36f,264f)
            for(x in 36..185 step 2)lineTo(x.toFloat(),(266-p*184+6*sin(x*.06+i*3)).toFloat())
            lineTo(186f,264f);close()
        }
        g.drawPath(wave,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=fade(blue,if(i==0)78 else 118)})
    }
    for(i in 1..5)line(37f,260-i*28f,55f,260-i*28f,fade(ink,93),2f)
    middle("${(100.0*n/goal).roundToInt()}%",188,29,ink,126,112)
    g.restore()
    label("今天喝了",222,105,212,18,muted)
    label("$n ml",219,155,230,35,blue,670)
    label(if(n>=goal)"今天已达标" else "还差 ${goal-n} ml",222,193,208,18)
    btn("目标  $goal ml",216,214,238,46,2){pad.number("我的目标 · 毫升",goal.toString(),50.0,30000.0,true){d.set("goal" to it.toInt())}}
    fun add(ml:Int){d.save((listOf(obj("day" to day,"ml" to ml))+entries).take(500))}
    buttons("＋ 150" to {add(150)},"＋ 250" to {add(250)},"自定义" to {pad.number("杯型 · 毫升",min=1.0,max=5000.0,whole=true){add(it.toInt())}},
        "撤销" to {if(entries.isEmpty())pad.toast("今天还没有记录")else d.save(entries.drop(1))},selected=1)
}
private fun Face.stand() {
    val end=d.l("end")
    val span=d.n("mins",45)
    val due=end>0 && end<=now
    val remain=if(end<=0)span*MINUTE else end-now
    val c=if(due)colors.alertInk else accent
    val done=if(d.s("day")==day)d.n("done") else 0
    ring(138,170,85,1.0-remain.toDouble()/(span*MINUTE),c)
    middle(if(due)"活动一下" else duration(remain+999),181,29,c,155,138)
    label("今天起身",260,104,175,17,muted)
    label("$done 次",259,151,173,31)
    btn("间隔 $span 分钟",250,180,200,46,2){
        pad.number("活动间隔 · 分钟",span.toString(),1.0,360.0,true){
            d.set("mins" to it.toInt(),"end" to if(end>0)System.currentTimeMillis()+it.toLong()*MINUTE else 0L)
        }
    }
    middle("组件可见时提示",257,15,muted,210,350)
    fun reset(mins:Int){d.set("end" to System.currentTimeMillis()+mins*MINUTE)}
    buttons((if(end==0L)"开始" else "停止") to {if(end==0L)reset(span)else d.set("end" to 0L)},
        "5 分钟后" to {reset(5)},"已起身" to {d.set("day" to day,"done" to done+1);reset(span)})
}

internal data class Phase(val name:String,val seconds:Int,val detail:String)
internal fun Record.routine():List<Phase> {
    val list=rows().ifEmpty { listOf(obj("move" to "开合跳","sec" to 30),obj("move" to "高抬腿","sec" to 20)) }
    val rest=n("rest",15)
    val count=n("rounds",3)
    return buildList {
        for(r in 1..count) for((i,row)in list.withIndex()) {
            add(Phase(row.optString("move"),row.optInt("sec"),"第 $r / $count 轮"))
            if(rest>0 && (r<count || i<list.lastIndex))add(Phase("休息",rest,"下一组  "+list[(i+1)%list.size].optString("move")))
        }
    }
}
private fun Record.brew():List<Phase> {
    val g=f("coffee",15.0);val total=(g*f("ratio",15.0)).roundToInt()
    return listOf(Phase("闷蒸",30,"累计 ${(g*2).roundToInt()} g"),Phase("环形注水",45,"累计 ${(total*.6).roundToInt()} g"),
        Phase("中心注水",35,"累计 $total g"),Phase("等待滴滤",40,"总注水 $total g"))
}
private fun Record.phaseTime(ms:Long)=l("run")+if(l("start")>0L)(ms-l("start")).coerceAtLeast(0)else 0L
internal fun phaseIndex(steps:List<Phase>,elapsed:Long):Int {
    var end=0L
    for((i,s)in steps.withIndex()){end+=s.seconds*1000L;if(elapsed<end)return i}
    return steps.size
}
internal fun Pad.lifestyleTick(ms:Long) {
    if(id==44){
        val end=d.l("end")
        if(end>0 && end<=ms && d.l("warn")!=end){d.set("warn" to end);beep()}
        return
    }
    if(d.l("start")<=0)return
    val steps=if(id==45)d.routine()else d.brew()
    val i=phaseIndex(steps,d.phaseTime(ms))
    if(i!=d.n("prev")) {
        if(!d.b("silent"))beep()
        if(i>=steps.size)d.set("prev" to 0,"run" to steps.sumOf{it.seconds}*1000L,"start" to 0L)
        else d.set("prev" to i)
    }
}
private fun Face.phaseControls(steps:List<Phase>,setup:()->Unit) {
    val running=d.l("start")>0
    val elapsed=d.phaseTime(now)
    val i=phaseIndex(steps,elapsed)
    val step=steps.getOrNull(i)
    val done=step==null
    val end=steps.take(i+1).sumOf{it.seconds}*1000L
    val remain=(end-elapsed).coerceAtLeast(0)
    val width=if(id==45)225 else 210
    val x=if(id==45)135 else 130
    middle(step?.name?:"已完成",104,23,ink,width,x)
    middle(duration(remain+999),168,42,accent,width,x)
    middle(step?.detail?:"本次结束",207,17,muted,width,x)
    progressBar(32,235,width-20,if(done)1.0 else 1.0-remain/(step!!.seconds*1000.0))
    middle("第 ${min(i+1,steps.size)} / ${steps.size} 段",272,15,muted,width,x)
    fun reset(){d.set("start" to 0,"run" to 0,"prev" to 0)}
    buttons((if(id==45)"编排" else "配方") to {
        if(elapsed>0 && !done)pad.ask("重置并修改？","当前计时会清零。"){reset();setup()} else {reset();setup()}
    },"重置" to {reset()},(if(d.b("silent"))"静音中" else "有声") to {d.toggle("silent")},
        (if(running && !done)"暂停" else if(done)"再来" else if(elapsed>0)"继续" else "开始") to {
            val t=System.currentTimeMillis()
            if(running && !done)d.set("run" to d.phaseTime(t),"start" to 0)
            else {if(done)reset();d.set("start" to t)}
        })
}
private fun Face.training() {
    val steps=d.routine()
    val i=phaseIndex(steps,d.phaseTime(now))
    val rows=d.rows().ifEmpty{steps.takeWhile{it.detail!="第 2 / ${d.n("rounds",3)} 轮"}.filter{it.detail.startsWith("第")}.map{obj("move" to it.name,"sec" to it.seconds)}}
    fun add(index:Int=-1){
        val row=rows.getOrNull(index)
        pad.input("动作名称",row?.optString("move").orEmpty(),24){t->
            pad.number("持续秒数",row?.optInt("sec")?.toString()?:"30",1.0,3600.0,true){
                val s=obj("move" to t,"sec" to it.toInt());d.save(if(index<0)rows+s else rows.replacing(index,s))
            }
        }
    }
    box(252,70,208,205)
    middle("总计  "+duration(steps.sumOf{it.seconds}*1000L),101,18,ink,182,356)
    val offset=i.coerceAtMost((steps.size-4).coerceAtLeast(0))
    steps.drop(offset).take(4).forEachIndexed {j,r->
        val y=141+j*36
        label(r.name,266,y,117,17,if(j+offset==i)accent else muted)
        label("${r.seconds}s",441,y,65,16,ink,550,right)
    }
    phaseControls(steps){
        pad.choose("间歇训练",listOf("添加动作","调整动作","轮数 · ${d.n("rounds",3)}","休息 · ${d.n("rest",15)} 秒")){
            when(it) {
                0->if(rows.size>=20)pad.toast("最多 20 个动作")else add()
                1->pad.choose("选择动作",rows.map{r->r.optString("move")}){j->pad.choose("动作",listOf("编辑","上移","删除")){
                    when(it){
                        0->add(j)
                        1->if(j>0)d.save(rows.replacing(j,rows[j-1]).replacing(j-1,rows[j]))
                        else->if(rows.size>1)d.save(rows.removed(j))else pad.toast("请保留一个动作")
                    }
                }}
                2->pad.number("轮数",d.n("rounds",3).toString(),1.0,40.0,true){n->d.set("rounds" to n.toInt())}
                3->pad.number("休息秒数",d.n("rest",15).toString(),0.0,600.0,true){n->d.set("rest" to n.toInt())}
            }
        }
    }
}
private fun Face.coffee() {
    val g=d.f("coffee",15.0);val ratio=d.f("ratio",15.0)
    val steps=d.brew()
    val i=phaseIndex(steps,d.phaseTime(now))
    val brown=colors.tone("99522F","E5AC7F")
    box(245,67,215,211,fade(brown,25))
    middle("${fmt(g)} g  ·  1 : ${fmt(ratio)}",104,19,brown,196,351)
    line(316f,135f,391f,135f,brown,4f)
    line(316f,135f,343f,169f,brown,4f);line(391f,135f,364f,169f,brown,4f)
    dot(353f,181f,4f,brown)
    box(319,193,69,39,fade(brown,92),10)
    if(i>0)box(319,232-9*i,69,9*i,brown,9)
    middle("总水量  ${(g*ratio).roundToInt()} g",261,17,ink,188,350)
    phaseControls(steps) {
        pad.number("咖啡粉 · 克",fmt(g),5.0,120.0){mass->
            pad.number("粉水比 · 每克粉的水量",fmt(ratio),8.0,24.0){r->d.set("coffee" to mass,"ratio" to r)}
        }
    }
}

private val aisles=listOf("蔬菜水果","肉蛋水产","零食饮料","主食调味","日用品","其他")
private fun Face.basket() {
    val rows=d.rows()
    fun edit(i:Int=-1) {
        val r=rows.getOrNull(i)
        pad.input("商品名称",r?.optString("name").orEmpty(),32){s->
            pad.choose("货架",aisles){a->
                pad.number("单价 · 元",r?.optDouble("price")?.let{fmt(it)}?:"0",0.0,999999.0){price->
                    pad.number("数量",r?.optDouble("q")?.let{fmt(it)}?:"1",.01,10000.0){q->
                        val next=obj("name" to s,"a" to a,"price" to price,"q" to q,"got" to (r?.optBoolean("got")?:false))
                        d.save(if(i<0)rows+next else rows.replacing(i,next))
                        v.set("page" to 0)
                    }
                }
            }
        }
    }
    fun cost(r:JSONObject)=r.optDouble("price",0.0)*r.optDouble("q",1.0)
    if(rows.isEmpty())empty("购物车是空的","商品按货架排列，点圆圈勾选，点名称编辑")
    else {
        label("合计 ¥${moneyText(rows.sumOf(::cost))}",24,91,216,19,accent)
        label("已选 ¥${moneyText(rows.filter{it.optBoolean("got")}.sumOf(::cost))}",452,91,211,16,muted,550,right)
        rows.withIndex().sortedBy{it.value.optInt("a")}.drop(page(rows.size,3)*3).take(3).forEachIndexed {i,(j,r)->
            val y=104+60*i;val got=r.optBoolean("got")
            box(20,y,440,54)
            dot(48f,y+27f,12f,if(got)accent else muted,if(got)0f else 2f)
            if(got)middle("✓",y+33,17,colors.paper,28,48)
            label(r.optString("name"),76,y+23,227,18,if(got)muted else ink)
            label(aisles[r.optInt("a")]+"  ·  ¥${fmt(r.optDouble("price"))} × ${fmt(r.optDouble("q"))}",76,y+44,235,14,muted)
            label("¥"+moneyText(cost(r)),444,y+33,129,18,ink,610,right)
            action("勾选商品",21,y,51,54){d.save(rows.replacing(j,r.changed("got" to !got)))}
            action("编辑商品",73,y,385,54){pad.choose(r.optString("name"),listOf("修改","删除")){if(it==0)edit(j)else pad.remove(r.optString("name")){d.save(rows.removed(j))}}}
        }
    }
    pager(rows.size,3)
    btn("移除已选",215,293,113){pad.ask("移除已勾选商品？"){d.save(rows.filterNot{it.optBoolean("got")})}}
    btn("＋ 商品",337,293,123,kind=1){edit()}
}
private fun Face.fridge() {
    val rows=d.rows()
    fun edit(j:Int=-1) {
        val r=rows.getOrNull(j)
        pad.input("食材名称",r?.optString("name").orEmpty(),32){s->
            pad.dateInput("到期日",r?.optString("date")?:today.plusDays(3).toString()){
                val next=obj("name" to s,"date" to it.toString())
                d.save(if(j<0)rows+next else rows.replacing(j,next));v.set("page" to 0)
            }
        }
    }
    if(rows.isEmpty())empty("冰箱里有什么？","记录到期日，也能在「今晚吃什么」里挑菜")
    rows.withIndex().sortedBy{it.value.optString("date")}.drop(page(rows.size)*4).take(4).forEachIndexed {i,(j,r)->
        val span=ChronoUnit.DAYS.between(today,dateOf(r.optString("date"))?:today)
        row(66+56*i,r.optString("name"),r.optString("date"),when{span==0L->"今天到期";span<0->"已过 ${-span} 天";else->"$span 天后"},if(span<=2)colors.alertInk else accent){
            pad.choose(r.optString("name"),listOf("已用完","修改","删除")){when(it){0->d.save(rows.removed(j));1->edit(j);else->pad.remove(r.optString("name")){d.save(rows.removed(j))}}}
        }
    }
    pager(rows.size)
    btn("＋ 添加食材",216,293,244,kind=1){edit()}
}
private val menu=listOf(
    "番茄炒蛋|12|番茄 鸡蛋|蛋液炒至凝固后盛出。番茄切块炒出汁，加少许盐，再放入鸡蛋翻炒至熟。",
    "青椒土豆丝|15|青椒 土豆|土豆切丝冲洗沥干，热锅下油炒土豆，加入青椒丝和盐，沿锅边烹醋翻炒至熟。",
    "葱油拌面|15|面条 小葱|小葱分白绿两段，依次小火熬香，加生抽和少许糖。面条煮熟捞出，用葱油拌匀。",
    "蘑菇豆腐煲|22|蘑菇 豆腐|蘑菇切片煸香，加水和生抽，放入豆腐块小火煮透，最后勾薄芡。",
    "玉米蛋炒饭|10|玉米 鸡蛋 米饭|将鸡蛋摊熟打散，加入熟玉米和熟米饭，翻炒热透，加盐调味。",
    "西蓝花虾仁|18|西蓝花 虾仁|西蓝花洗净切小朵焯水。虾仁先下锅，再加入西蓝花和少许盐，翻炒至熟。",
    "蒜蓉青菜|8|青菜 大蒜|蒜末小火炒香。先放菜梗再放叶片，大火快炒至熟，出锅前加盐。",
    "红薯小米粥|35|红薯 小米|红薯去皮切丁，小米淘净。加水煮沸，转小火煮到软糯，期间搅拌防止糊底。"
).map { val a=it.split("|");obj("name" to a[0],"min" to a[1].toInt(),"need" to a[2],"how" to a[3]) }
internal fun ingredients(s:String)=s.split(Regex("[,，、\\s]+")).filter{it.isNotEmpty()}
private fun Face.recipe() {
    val list=if(d.b("custom"))d.rows() else menu
    val stock=pad.store.record(47).rows().filter{it.optString("date")>=day}.map{it.optString("name")}
    val manual=d.s("available")
    val available=when(d.n("filter")){1->stock;2->ingredients(manual);else->emptyList()}
    val limit=d.n("time",60)
    val hits=list.withIndex().filter{(_,r)->
        r.optInt("min")<=limit && (d.n("filter")==0 || ingredients(r.optString("need")).all{it in available})
    }
    val selected=hits.firstOrNull{it.index==v.n("dish",-1)}?:hits.firstOrNull()
    fun save(next:List<JSONObject>){d.set("custom" to true,"rows" to next)}
    fun manage(i:Int) {
        val r=list[i]
        pad.choose(r.optString("name"),listOf("查看","移除")){
            if(it==0)pad.read(r.optString("name"),r.optString("need")+"\n"+r.optString("how"))else pad.remove(r.optString("name")){save(list.removed(i))}
        }
    }
    if(selected==null)empty("暂无符合条件的菜谱","可放宽食材或时间条件，或添加自己的菜谱")
    else {
        val r=selected.value
        label("符合条件  ${hits.size} 道",24,89,190,16,muted)
        label("${r.optInt("min")} 分钟",453,89,170,17,accent,650,right)
        middle(r.optString("name"),142,31)
        middle(r.optString("need"),176,18,accent)
        lines(r.optString("how"),211,418,17,3,31)
        action("查看做法",20,104,440,176){manage(selected.index)}
    }
    buttons("菜谱" to {pad.choose("我的菜谱",listOf("＋ 添加","管理","还原内置菜谱")){i->
        when(i){
            0->pad.input("菜名",limit=32){name->pad.input("食材 · 空格分隔",limit=140){need->
                pad.number("所需分钟","15",1.0,999.0,true){min->pad.input("做法",limit=1400,multi=true){how->
                    save(list+obj("name" to name,"min" to min.toInt(),"need" to need,"how" to how))
                    d.set("filter" to 0,"time" to max(limit,min.toInt()));v.set("dish" to list.size)
                }}
            }}
            1->pad.choose("收藏菜谱",list.map {it.optString("name")}){manage(it)}
            else->pad.ask("补回内置菜谱？","保留你添加的菜谱。"){save((list+menu).distinctBy {it.toString()})}
        }
    }},listOf("所有食材","按冰箱","自选食材")[d.n("filter")] to {
        pad.choose("筛选食材 · 名称需一致",listOf("不限制","读取冰箱 · ${stock.size} 种","手动输入")){i->
            if(i==2)pad.input("食材 · 空格分隔",manual,240){d.set("available" to it,"filter" to 2)}
            else d.set("filter" to i)
        }
    },"≤ $limit 分钟" to {pad.number("最长用时 · 分钟",limit.toString(),1.0,999.0,true){d.set("time" to it.toInt())}},
        "抽一道" to {val next=hits.filter{it!=selected}.randomOrNull();if(next==null)pad.toast("可尝试放宽筛选条件")else v.set("dish" to next.index)})
}
private val bagNames=listOf("通勤","旅行","运动","自定义")
private val kits=listOf("手机 钥匙 工牌 耳机 雨伞","证件 手机 充电器 洗漱用品 衣物","水杯 毛巾 运动鞋 换洗衣物","")
private fun Face.packing() {
    val tab=d.n("tab")
    val key="kit$tab"
    val name=d.s("title$tab",bagNames[tab])
    val rows=if(d.b("made$tab"))d.rows(key)else ingredients(kits[tab]).map{obj("name" to it)}
    fun set(r:List<JSONObject>){d.set("made$tab" to true,key to r)}
    fun edit(i:Int=-1){pad.input("物品名称",rows.getOrNull(i)?.optString("name").orEmpty(),32){s->
        val r=obj("name" to s)
        set(if(i<0)rows+r else rows.replacing(i,r))
        if(i<0)v.set("page" to rows.size/6)
    }}
    val done=rows.count{it.optBoolean("ok")}
    btn("$name ▾",20,62,179,44,2){pad.choose("场景",bagNames.mapIndexed{i,t->d.s("title$i",t)}+"修改当前名称"){i->
        if(i==bagNames.size)pad.input("清单名称",name,12){d.set("title$tab" to it)}
        else {d.set("tab" to i);v.set("page" to 0)}
    }}
    progressBar(219,78,142,done.toDouble()/max(1,rows.size))
    label("$done / ${rows.size}",453,92,82,17,accent,600,right)
    val start=page(rows.size,6)*6
    if(rows.isEmpty())middle("点「添加」准备清单",196,19,muted)
    rows.drop(start).take(6).forEachIndexed{i,r->
        val x=20+224*(i%2);val y=116+i/2*57
        val ok=r.optBoolean("ok")
        btn((if(ok)"✓  " else "○  ")+r.optString("name"),x,y,216,51,if(ok)2 else 0){set(rows.replacing(start+i,r.changed("ok" to !ok)))}
    }
    pager(rows.size,6,width=159)
    btn("管理",187,293,83){
        pad.choose("选择物品",rows.map{it.optString("name")}){j->pad.choose("修改清单",listOf("编辑","删除")){if(it==0)edit(j)else pad.remove(rows[j].optString("name")){set(rows.removed(j))}}}
    }
    btn("重置",278,293,83){set(rows.map{it.changed("ok" to false)})}
    btn("＋ 添加",369,293,91,kind=1){edit()}
}
