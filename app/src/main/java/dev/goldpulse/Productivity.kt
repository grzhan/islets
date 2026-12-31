package dev.goldpulse

import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.*
import org.json.JSONObject

internal const val MINUTE=60000L
internal fun dateOf(s:String)=runCatching { LocalDate.parse(s) }.getOrNull()
internal fun Pad.dateInput(title:String,old:String="",save:(LocalDate)->Unit) {
    edit=Draft(title,old,10,hint="年-月-日，例如 2027-01-15"){
        val date=dateOf(it.trim().replace('/','-'))
        if(date==null || date.year !in 1..9999) "请输入有效日期，格式为 YYYY-MM-DD"
        else {save(date);null}
    }
}
internal fun Pad.read(title:String,body:String) {
    val pages=wrapLines(body,406,18).chunked(5)
    fun show(i:Int) {
        ask(title,pages.getOrNull(i)?.joinToString("\n").orEmpty(),if(i<pages.lastIndex)"下一页" else "知道了") {
            if(i<pages.lastIndex)show(i+1)
        }
    }
    show(0)
}
internal fun Pad.remove(title:String,run:()->Unit)=ask("确认删除？",title,"删除",run)

private fun Record.workMins()=n("work",25).coerceIn(1,120)
private fun Record.breakMins()=if(n("round")%4==0) n("long",15) else n("rest",5)
internal fun Record.focusLog()=rows("log")
internal fun Pad.syncTomato(ms:Long) {
    val t=store.record(1)
    val end=t.l("end")
    if(end<=0 || ms<end)return
    if(!t.b("break")) {
        val round=t.n("round")+1
        val log=t.focusLog()+obj("end" to end,"mins" to t.workMins(),"task" to t.s("task"))
        val rest=if(round%4==0)t.n("long",15) else t.n("rest",5)
        val until=end+rest*MINUTE
        val date=localDate(end)
        val home=store.home
        val before=home.state
        val next=if(before.focused==date)before else before.focus(date,
            log.filter{localDate(it.optLong("end"))==date}.sumOf{it.optInt("mins")})
        val bonus=home.save(before,next){editor->
            t.setIn(editor,"log" to log.takeLast(2000),"round" to round,"break" to (until>ms),
                "end" to if(until>ms)until else 0L,"left" to 0L)
        }
        if(ms-end<5000 && (id==1 || store.active(spec(1)))) {
            beep()
            if(id==1)toast("完成一轮，休息 $rest 分钟"+if(bonus)" · 家园 +${Homestead.FOCUS} 金币" else "")
        }
    } else {
        t.set("break" to false,"end" to 0L,"left" to 0L)
        if(ms-end<5000 && (id==1 || store.active(spec(1)))){beep();if(id==1)toast("休息结束，可以开始下一轮")}
    }
}

internal fun Face.productivity() {
    when(id) {
        1->tomato()
        2->tasks()
        3->timeline()
        4->quadrants()
        5->kanban()
        6->agenda()
        7->habits()
        8->goals()
        9->timesheet()
        10->reviewFocus()
    }
}

private fun Face.tomato() {
    val rest=d.b("break")
    val end=d.l("end")
    val active=end>0
    val total=if(rest)d.breakMins() else d.workMins()
    val left=if(active)(end-now).coerceAtLeast(0L) else d.l("left").takeIf { it>0 }?:total*MINUTE
    val red=if(rest)colors.rising else accent
    val records=d.focusLog().filter {localDate(it.optLong("end"))==today}
    val task=d.s("task")
    val timed=active || d.l("left")>0
    val phase=if(rest)if(d.n("round")%4==0)"长休息" else "短休息" else "专注"
    ring(131,170,93,left.toDouble()/(total*MINUTE),red,13)
    middle(phase,138,17,red,145,131)
    middle(duration(left+999),188,44,ink,167,131,670)
    middle(if(active)"至 "+hhmm(end) else if(timed)"已暂停" else "准备就绪",219,15,muted,154,131)
    label("今日番茄",258,100,174,17,muted)
    for(i in 0..3) {
        val x=270f+35*i
        val c=if(i<(d.n("round")-if(rest)1 else 0)%4+(if(rest)1 else 0))red else fade(red,43)
        dot(x,124f,10.5f,c)
        line(x-2,115f,x+3,111f,colors.rising,2.6f)
    }
    label("${records.size} 轮   ${records.sumOf {it.optInt("mins")}} 分钟",258,167,192,18,ink,640)
    label("当前任务",258,208,190,15,muted)
    btn(task.ifEmpty { "选择待办" },253,221,204,45,2,16) {
        val options=pad.store.record(2).rows().filterNot{it.optBoolean("done")}.map {it.optString("text")}
        if(options.isEmpty())pad.input("专注任务",task,48){d.set("task" to it)}
        else pad.choose("专注哪件事？",listOf("自由专注")+options){d.set("task" to if(it==0)"" else options[it-1])}
    }
    fun reset()=d.set("end" to 0L,"left" to 0L,"break" to false)
    buttons("时长" to {
        if(timed || rest)pad.toast("请先完成本轮或重置")
        else pad.choose("时长设置",listOf("专注  ${d.workMins()} 分","短休  ${d.n("rest",5)} 分","长休  ${d.n("long",15)} 分")) { i->
            pad.number("设置分钟数",min=1.0,max=120.0,whole=true){ d.set(listOf("work","rest","long")[i] to it.toInt()) }
        }
    },(if(rest)"跳过" else "重置") to {if(!rest && timed)pad.ask("重置本轮？","已完成的番茄会保留。"){reset()} else reset()},
        (if(active)"暂停" else if(timed)"继续" else "开始") to {
            if(active)d.set("end" to 0L,"left" to (end-System.currentTimeMillis()).coerceAtLeast(1L)) else d.set("end" to (System.currentTimeMillis()+left),"left" to 0L)
        })
}
private val priorities=listOf("立即做","安排时间","尽快委派","暂时搁置")
private fun Pad.newTask(priority:Int=1) {
    val tasks=store.record(2)
    input("添加待办",limit=140) {
        tasks.save(listOf(obj("id" to UUID.randomUUID().toString(),"text" to it,"q" to priority))+tasks.rows())
        v.set("page" to 0)
    }
}
private fun Pad.taskMenu(index:Int) {
    val tasks=store.record(2)
    val task=tasks.rows().getOrNull(index)?:return
    val title=task.optString("text")
    fun update(vararg fields:Pair<String,Any?>) {
        tasks.save(tasks.rows().map { if(it.optString("id")==task.optString("id"))it.changed(*fields) else it })
    }
    choose(title,listOf("修改文字","截止日期","调整优先级","设为专注任务","清除截止日","删除")) { op->
        when(op){
            0->input("修改待办",title,140){update("text" to it)}
            1->dateInput("截止日期",task.optString("due")){update("due" to it.toString())}
            2->choose("重要和紧急程度",priorities){update("q" to it)}
            3->{store.record(1).set("task" to title);toast("已放入番茄钟")}
            4->update("due" to "")
            else->remove(title){ tasks.save(tasks.rows().filter {it.optString("id")!=task.optString("id")}) }
        }
    }
}
private fun Face.tasks() {
    val rows=d.rows()
    val hide=d.b("hide")
    val list=rows.withIndex().filter { !hide || !it.value.optBoolean("done") }
        .sortedWith(compareBy({it.value.optBoolean("done")},{it.value.optString("due").ifEmpty {"9999"}},{it.value.optInt("q",1)}))
    val p=page(list.size)
    label("${rows.count{!it.optBoolean("done")}} 项待办",202,39,148,16,muted)
    if(list.isEmpty())empty(if(rows.isEmpty())"把想做的事写下来" else "今天的清单已完成","点右下角添加，点任务文字设置日期")
    list.drop(p*4).take(4).forEachIndexed {i,(index,t)->
        val y=65+i*56
        val done=t.optBoolean("done")
        val due=t.optString("due")
        val urgent=!done && due.isNotBlank() && due<day
        box(20,y,440,50)
        val c=if(done)colors.rising else if(urgent)colors.alertInk else muted
        dot(49f,y+25f,11.5f,c,if(done)0f else 1.9f)
        if(done){line(44f,y+25f,48f,y+29f,colors.onAccent,2f);line(48f,y+29f,55f,y+21f,colors.onAccent,2f)}
        label(t.optString("text"),77,y+32,248,18,if(done)muted else ink,600)
        label(when {done->"已完成";urgent->"逾期 "+due.takeLast(5);due==day->"今天";due!=""->due.takeLast(5);else->priorities[t.optInt("q",1)]},444,y+31,111,15,c,560,right)
        action("勾选",20,y,53,50){d.save(rows.replacing(index,t.changed("done" to !done)))}
        action("编辑待办",74,y,386,50){pad.taskMenu(index)}
    }
    pager(list.size)
    btn(if(hide)"显示全部" else "未完成",212,293,108){d.toggle("hide");v.set("page" to 0)}
    btn("＋ 添加",328,293,132,kind=1){pad.newTask()}
}
private fun Face.quadrants() {
    val tasks=pad.store.record(2)
    val rows=tasks.rows()
    val left=rows.withIndex().filter { !it.value.optBoolean("done") }
    for(i in 0..3) {
        val x=20+i%2*224;val y=64+i/2*113
        val list=left.filter { it.value.optInt("q",1)==i }
        val color=listOf(colors.alertInk,colors.actionInk,colors.goldTint,colors.rising)[i]
        box(x,y,216,106,fade(color,25))
        label(listOf("重要且紧急","重要不紧急","紧急不重要","不紧急不重要")[i],x+14,y+26,163,16,color,680)
        label(list.size.toString(),x+200,y+26,36,16,color,650,right)
        list.take(2).forEachIndexed {j,t->label(t.value.optString("text"),x+14,y+57+j*27,186,16)}
        if(list.isEmpty())label("＋ "+priorities[i],x+14,y+73,184,16,muted)
        action(priorities[i],x,y,216,106){
            pad.choose(priorities[i],listOf("＋ 新任务")+list.map{it.value.optString("text")}) { k->
                if(k==0)pad.newTask(i) else pad.taskMenu(list[k-1].index)
            }
        }
    }
    if(v.s("drag").isNotEmpty()) {
        val px=v.n("px").coerceIn(121,360);val py=v.n("py").coerceIn(78,269)
        box(px-101,py-21,202,42,colors.selectedFill,16)
        middle(v.s("drag"),py+6,16,colors.onAccent,180,px)
    }
    btn("整理待办",20,296,211,43){pad.choose("选择任务",left.map{it.value.optString("text")}){pad.taskMenu(left[it].index)}}
    btn("＋ 添加",240,296,220,43,1){pad.newTask()}
}

internal fun nextGap(minute:Int,blocks:List<JSONObject>):Pair<Int,Int>? {
    var start=minute
    for(block in blocks.sortedBy { it.optInt("from") }) {
        val from=block.optInt("from")
        if(from>start)return start to from
        start=max(start,block.optInt("to"))
    }
    return if(start<1440)start to 1440 else null
}
private fun Face.timeline() {
    val all=d.rows()
    val delta=d.n("delta").coerceIn(-3650,3650)
    val date=today.plusDays(delta.toLong())
    val rows=all.withIndex().filter { it.value.optString("date")==date.toString() }.sortedBy {it.value.optInt("from")}
    val curr=local(now).toLocalTime().toSecondOfDay()/60
    fun clock(n:Int)=two(n/60)+":"+two(n%60)
    fun add(index:Int=-1){
        val old=all.getOrNull(index)
        val existing=old?.let { clock(it.optInt("from"))+"-"+clock(it.optInt("to"))+" "+it.optString("text") }.orEmpty()
        pad.edit=Draft("安排 $date",existing,95,hint="09:00-10:20 晨会"){ s->
            val m=Regex("""(\d{1,2})[:：]([0-5]\d)\s*[-~至]\s*(\d{1,2})[:：]([0-5]\d)\s+(.+)""").matchEntire(s.trim())
            if(m==null)"格式示例 09:00-10:20 晨会" else {
                val parts=m.groupValues
                val a=parts[1].toInt()*60+parts[2].toInt()
                val b=parts[3].toInt()*60+parts[4].toInt()
                when{
                    a>=b || b>1440->"请检查起止时间"
                    rows.any {it.index!=index && a<it.value.optInt("to") && b>it.value.optInt("from")}->"这个时段已有安排"
                    else->{
                        val r=obj("date" to date.toString(),"from" to a,"to" to b,"text" to parts[5])
                        d.save(if(index<0)all+r else all.replacing(index,r))
                        v.set("page" to 0);null
                    }
                }
            }
        }
    }
    val focus=rows.firstOrNull{curr in it.value.optInt("from") until it.value.optInt("to")}
    val gap=nextGap(if(delta==0)curr else 0,rows.map { it.value })
    btn("‹",20,61,48,41,size=25){d.set("delta" to delta-1);v.set("page" to 0)}
    middle(if(delta==0)"今天" else date.toString(),88,17,ink,125,140)
    action("今天",70,61,140,41){d.set("delta" to 0);v.set("page" to 0)}
    btn("›",213,61,48,41,size=25){d.set("delta" to delta+1);v.set("page" to 0)}
    label(gap?.let{"空档  "+clock(it.first)+" – "+clock(it.second)}?:"没有剩余空档",458,89,190,16,accent,590,right)
    if(rows.isEmpty())middle("这天还没有安排",207,20,muted)
    rows.drop(page(rows.size,3)*3).take(3).forEachIndexed { j,(i,t)->
        val active=delta==0 && i==focus?.index
        val y=112+56*j
        box(20,y,440,50,if(active)fade(accent,42) else soft)
        label(clock(t.optInt("from"))+" – "+clock(t.optInt("to")),33,y+32,146,17,accent,610)
        label(t.optString("text"),188,y+32,255,18)
        action("编辑安排",20,y,440,50){
            pad.choose(t.optString("text"),listOf("修改","删除")){if(it==0)add(i) else pad.remove(t.optString("text")){d.save(all.removed(i))}}
        }
    }
    pager(rows.size,3)
    btn("＋ 添加时间块",216,293,244,kind=1){add()}
}
private fun Face.kanban() {
    val projects=d.strings("projects").ifEmpty {listOf("我的项目")}
    val project=d.n("p").coerceIn(projects.indices)
    val key="project$project"
    val rows=d.rows(key)
    val lanes=listOf("待办","进行中","已完成")
    fun manage(index:Int) {
        val t=rows[index]
        val title=t.optString("text")
        pad.choose(title,lanes.map{"移至"+it}+listOf("修改","删除")) {i->
            fun update(v:JSONObject)=d.save(rows.replacing(index,v),key)
            when(i) {
                3->pad.input("修改任务",title){update(t.changed("text" to it))}
                4->pad.remove(title){d.save(rows.removed(index),key)}
                else->update(t.changed("lane" to i))
            }
        }
    }
    btn(projects[project]+"  ▾",173,11,172,43,2){pad.choose("切换项目",projects+listOf("＋ 新项目","重命名")){i->
        when {
            i<projects.size->d.set("p" to i)
            i==projects.size->pad.input("项目名称",limit=20){d.set("projects" to projects+it,"p" to projects.size)}
            else->pad.input("重命名",projects[project],20){d.set("projects" to projects.replacing(project,it))}
        }
    }}
    for(i in 0..2) {
        val x=20+i*149
        val set=rows.withIndex().filter{it.value.optInt("lane")==i}
        val c=listOf(muted,colors.actionInk,colors.rising)[i]
        box(x,69,142,209,fade(c,22))
        label(lanes[i]+"   "+set.size,x+11,95,120,17,c,650)
        action(lanes[i],x,69,142,35){pad.choose(lanes[i],set.map {it.value.optString("text")}){manage(set[it].index)}}
        for((j,t) in set.take(3).withIndex()){
            val y=106+56*j
            box(x+7,y,128,50,soft,13)
            label(t.value.optString("text"),x+16,y+31,111,16)
            action("管理任务",x+7,y,128,50){manage(t.index)}
        }
    }
    buttons("全部任务" to {pad.choose(projects[project],rows.map {it.optString("text")}){manage(it)}},
        "＋ 新任务" to {pad.input("添加到待办"){d.save(listOf(obj("text" to it,"lane" to 0))+rows,key)}})
}
private fun Face.agenda() {
    val rows=d.rows()
    val current=d.n("pos").coerceIn(0,max(0,rows.lastIndex))
    val t=rows.getOrNull(current)
    val end=d.l("end")
    val full=(t?.optInt("min")?:5)*MINUTE
    val left=if(end>0)end-now else if(d.b("paused"))d.l("remain") else full
    val c=if(left<0)colors.alertInk else accent
    fun reset(i:Int)=d.set("pos" to i,"end" to 0,"paused" to false,"warn" to 0)
    fun append()=pad.input("新议题",limit=60){title->
        pad.number("分配几分钟？","5",1.0,240.0,true){d.save(rows+obj("title" to title,"min" to it.toInt()))}
    }
    if(t==null) {
        empty("这场会议要聊什么？","为每个议题设置时间，到点会标红")
        btn("添加议题",20,293,440,kind=1){append()};return
    }
    middle("第 ${current+1} / ${rows.size} 项     ${t.optInt("min")} 分钟",97,17,muted)
    middle(t.optString("title"),144,25)
    middle((if(left<0)"超时 " else "")+duration(abs(left)+999),219,55,c)
    progressBar(45,252,390,1.0-left.toDouble()/full,c)
    buttons("议程" to {pad.choose("管理议程",listOf("＋ 新议题","删除当前","重头开始")+rows.map {it.optString("title")}){i->
        when(i) {
            0->append()
            1->pad.remove(t.optString("title")){d.save(rows.removed(current));reset(0)}
            2->reset(0)
            else->reset(i-3)
        }
    }},(if(current==rows.lastIndex)"结束" else "下一项") to {
        if(current==rows.lastIndex){reset(0);pad.toast("所有议题已完成")}
        else {reset(current+1);if(end>0)d.set("end" to System.currentTimeMillis()+rows[current+1].optInt("min")*MINUTE)}
    },(if(end>0)"暂停" else if(d.b("paused"))"继续" else "开始") to {
        if(end>0)d.set("end" to 0,"remain" to end-System.currentTimeMillis(),"paused" to true)
        else d.set("end" to System.currentTimeMillis()+left,"paused" to false,"warn" to 0)
    })
}

private fun Face.habits() {
    val habits=d.strings("names")
    val idx=d.n("i").coerceIn(0,max(0,habits.lastIndex))
    val key="habit$idx"
    val history=d.strings(key).toSet()
    val days=d.strings("days$idx").mapNotNull {it.toIntOrNull()}.toSet().ifEmpty {(1..7).toSet()}
    fun add()=pad.input("习惯名称",limit=24){d.set("names" to habits+it,"i" to habits.size)}
    if(habits.isEmpty()){empty("每天做一点","每个习惯有自己的打卡日和记录");btn("添加习惯",20,293,440,kind=1){add()};return}
    var streak=0
    var date=if(day in history)today else today.minusDays(1)
    while(streak<=history.size){
        if(date.dayOfWeek.value in days){
            if(date.toString() !in history)break
            streak++
        }
        date=date.minusDays(1)
    }
    btn(habits[idx]+"  ▾",20,66,201,46,2){pad.choose("切换习惯",habits+listOf("＋ 添加习惯")){if(it==habits.size)add() else d.set("i" to it)}}
    label("连续 $streak 次  /  共 ${history.size} 次",453,96,209,16,ink,600,right)
    val start=today.minusDays((today.dayOfWeek.value-1L)+7*19)
    for(i in 0..139) {
        val dt=start.plusDays(i.toLong())
        val c=when {dt>today->fade(muted,12);dt.toString() in history->colors.rising
            dt.dayOfWeek.value in days->fade(colors.rising,45);else->fade(muted,24)}
        box(22+i/7*22,127+i%7*18,18,14,c,4)
    }
    label("过去 20 周",23,278,154,15,muted)
    val plan=if(days.size==7)"每天" else "每周"+days.sorted().joinToString(""){"一二三四五六日"[it-1].toString()}
    label(plan,454,278,260,16,accent,600,right)
    buttons("管理" to {pad.choose("管理习惯",listOf("添加","改名","设置打卡日","删除习惯")){i->
        when(i){
            0->add()
            1->pad.input("习惯名称",habits[idx],24){d.set("names" to habits.replacing(idx,it))}
            3->pad.remove(habits[idx]+" 和它的打卡记录"){
                val entries=mutableListOf<Pair<String,Any?>>("names" to habits.removed(idx),"i" to max(0,idx-1))
                for(prefix in listOf("habit","days")){
                    for(j in idx until habits.lastIndex)entries.add(prefix+j to d.strings(prefix+(j+1)))
                    entries.add(prefix+habits.lastIndex to null)
                }
                d.set(*entries.toTypedArray())
            }
            else->{
                pad.edit=Draft("打卡日，周一至周日用 1 到 7 表示",days.sorted().joinToString(""),7,hint="例如 12345") { str->
                    if(str.isEmpty() || str.any {it !in '1'..'7'})"请输入 1 到 7" else {d.set("days$idx" to str.toSet().map{it.toString()});null}
                }
            }
        }
    }},(if(day in history)"撤销今天" else "今天打卡") to {d.set(key to (if(day in history)history-day else history+day).toList())})
}
private fun Face.goals() {
    val rows=d.rows()
    val count=rows.count {it.optBoolean("done")}
    val value=count.toDouble()/max(1,rows.size)
    val title=d.s("goal","设置目标名称")
    ring(117,167,77,value,accent,15)
    middle("${(value*100).roundToInt()}%",179,36,ink,136,117)
    middle("$count / ${rows.size}",207,16,muted,135,117)
    btn(title,218,66,242,46,2){pad.input("目标名称",d.s("goal"),32){d.set("goal" to it)}}
    val p=page(rows.size,3)
    rows.drop(p*3).take(3).forEachIndexed {i,r->
        val j=i+p*3
        val done=r.optBoolean("done")
        btn((if(done)"✓  " else "○  ")+r.optString("name"),218,122+i*53,242,45,if(done)2 else 0,16){
            d.save(rows.replacing(j,r.changed("done" to !done)))
        }
    }
    if(rows.isEmpty())label("添加第一个里程碑",239,189,204,17,muted)
    pager(rows.size,3,width=172)
    btn("管理",198,293,96){pad.choose("选择要修改的里程碑",rows.map{it.optString("name")}){i->
        val name=rows[i].optString("name")
        pad.choose(name,listOf("修改","删除")){if(it==0)pad.input("里程碑",name){d.save(rows.replacing(i,rows[i].changed("name" to it)))}
            else pad.remove(name){d.save(rows.removed(i))}}
    }}
    btn("＋ 里程碑",301,293,159,kind=1){pad.input("添加里程碑"){d.save(rows+obj("name" to it));v.set("page" to rows.size/3)}}
}
private fun Face.timesheet() {
    val names=d.strings("names").ifEmpty{listOf("工作","学习","个人")}
    val start=d.l("start")
    val active=d.n("active",-1)
    val since=today.minusDays(today.dayOfWeek.value-1L).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val history=d.rows()
    val totals=names.indices.map {i->
        history.filter {it.optInt("id")==i}.sumOf {(it.optLong("end")-max(since,it.optLong("start"))).coerceAtLeast(0L)}+
            if(i==active)(now-max(since,start)).coerceAtLeast(0) else 0L
    }
    label("本周 ${duration(totals.sum())}",172,39,176,16,muted)
    val p=page(names.size)
    fun switch(i:Int) {
        val end=System.currentTimeMillis()
        val entries=if(active<0)history else history+obj("id" to active,"start" to start,"end" to end)
        d.set("rows" to entries.takeLast(4000),"start" to (if(i<0)0L else end),"active" to i)
    }
    names.drop(p*4).take(4).forEachIndexed {j,name->
        val i=p*4+j;val y=64+j*56
        box(20,y,440,50,if(i==active)fade(accent,30) else soft)
        label(name,35,y+25,204,17)
        label(duration(totals[i]),363,y+29,132,18,accent,610,right)
        progressBar(35,y+35,210,totals[i].toDouble()/max(1L,totals.sum()),accent,5)
        btn(if(active==i)"停止" else "开始",373,y+3,82,44,if(active==i)1 else 2,16){switch(if(active==i)-1 else i)}
    }
    pager(names.size,width=170)
    btn("改名",198,293,96){pad.choose("项目",names){i->pad.input("项目名称",names[i],32){d.set("names" to names.replacing(i,it))}}}
    btn("＋ 新项目",301,293,159,kind=1){pad.input("项目名称",limit=32){d.set("names" to names+it);v.set("page" to names.size/4)}}
}
private fun Face.reviewFocus() {
    val all=pad.store.record(1).focusLog()
    val range=listOf(1L,7L,30L)[v.n("period",1)]
    val log=all.filter { localDate(it.optLong("end"))>today.minusDays(range) }
    val hours=IntArray(24)
    log.forEach { hours[local(it.optLong("end")-it.optInt("mins")*MINUTE).hour]+=it.optInt("mins") }
    label("${log.sumOf{it.optInt("mins")}} 分钟",28,116,259,37,ink,670)
    label("共 ${log.size} 轮",450,113,142,20,accent,590,right)
    val peak=hours.max()
    for(i in hours.indices) {
        val h=if(peak>0)hours[i]*92/peak else 0
        box(27+i*18,238-h,12,h+3,if(h>0)if(hours[i]==peak)accent else fade(accent,134) else colors.divider,5)
        if(i%4==0)label(two(i),25+i*18,264,34,13,muted)
    }
    label(if(peak>0)"高峰时段  ${hours.indexOf(peak)} 时   /   按开始时间" else "在番茄钟完成一轮后，这里会有记录",29,149,414,16,muted)
    strip(listOf("今天","近 7 天","近 30 天"),294,v.n("period",1)){v.set("period" to it)}
}

internal fun quadrantAt(x:Float,y:Float):Int? {
    if(x !in 0f..440f || y !in 0f..219f)return null
    return (if(x>=220f)1 else 0)+(if(y>=110f)2 else 0)
}
internal fun Pad.movePriority(taskId:String,priority:Int) {
    if(priority !in 0..3 || taskId.isEmpty())return
    val all=store.record(2)
    all.save(all.rows().map {if(it.optString("id")==taskId)it.changed("q" to priority) else it})
}
