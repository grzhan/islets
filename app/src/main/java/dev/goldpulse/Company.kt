package dev.goldpulse

import android.content.SharedPreferences
import android.graphics.*
import java.time.*
import java.time.temporal.ChronoUnit
import org.json.JSONObject
import kotlin.math.*
import kotlin.random.Random

internal fun Face.company() {
    when(id){
        81->oracle()
        82->pet()
        83->garden()
        84->letters()
        85->woodblock()
        86->story()
        87->wheel()
        88->diceCup()
        89->moods()
        90->capsules()
    }
}
// The least significant bit is the bottom line. Three tosses count 2 or 3 each.
private val names64=listOf(
    "坤 复 师 临 谦 明夷 升 泰","豫 震 解 归妹 小过 丰 恒 大壮",
    "比 屯 坎 节 蹇 既济 井 需","萃 随 困 兑 咸 革 大过 夬",
    "剥 颐 蒙 损 艮 贲 蛊 大畜","晋 噬嗑 未济 睽 旅 离 鼎 大有",
    "观 益 涣 中孚 渐 家人 巽 小畜","否 无妄 讼 履 遁 同人 姤 乾"
).flatMap{it.split(" ")}
private val reflections=listOf(
    "听完再开口 回到起点 分好角色 走近看看 留一分余地 护住微光 向前一小步 交换好消息",
    "分享期待 接住意外 解开一个结 说清边界 留心小事 记录丰收 保持节奏 给力量留方向",
    "找到同伴 耐心开局 辨认险滩 约定尺度 寻找另一条路 善始善终 回看源头 等风来",
    "相聚叙旧 顺应变化 先歇一会 真心交谈 倾听回应 换种做法 卸下一点负担 作出取舍",
    "舍去多余 照料自己 请教他人 给生活做减法 适时停步 修饰细节 整理旧事 积累准备",
    "把成果拿出来 直面难题 留待明日 尊重不同 轻装前行 看清当下 把想法煮熟 分享所得",
    "退一步观察 互相成就 让压力消散 言行一致 日进一步 关心身边人 以柔相待 积少成多",
    "先疏通再行动 保持真诚 听听另一面 谨慎落脚 留点距离 寻求共识 欢迎偶遇 主动开个头"
).flatMap{it.split(" ")}
internal fun hexagram(tosses:List<Int>,changed:Boolean):Int {
    require(tosses.size<=6 && tosses.all{it in 6..9})
    return tosses.withIndex().sumOf{(i,n)->if(if(changed)n==6 || n==7 else n%2==1)1 shl i else 0}
}
private fun Face.oracle() {
    val rows=d.strings("signs").mapNotNull{it.toIntOrNull()}
    val cast=hexagram(rows,false);val change=hexagram(rows,true)
    val done=rows.size==6
    val gold=colors.tone("90601B","FFD29B")
    val copper=colors.tone("AC493F","FF938B")
    val coins=d.strings("coins")
    box(20,65,440,213,fade(gold,22),23)
    fun drawHex(x:Int,code:Int,changed:Boolean) {
        for(i in 0..5){
            val y=218f-i*23
            val active=i<rows.size
            val moving=rows.getOrNull(i) in listOf(6,9)
            val c=when{!active->fade(muted,55);moving->copper;else->ink}
            if(!active || code and (1 shl i)!=0)line(x-48f,y,x+48f,y,c,7f)
            else {line(x-48f,y,x-8f,y,c,7f);line(x+8f,y,x+48f,y,c,7f)}
            if(moving && !changed)dot(x+64f,y,4f,copper)
        }
    }
    drawHex(117,cast,false)
    if(done) {
        middle("本卦 · ${names64[cast]}",90,17,gold,181,117)
        middle("变卦 · ${names64[change]}",90,17,gold,181,353)
        drawHex(353,change,true)
        middle("→",173,25,muted)
        middle("${reflections[cast]}   ·   ${reflections[change]}",258,17,ink)
    }else {
        middle("已得 ${rows.size} / 6 爻",91,16,muted,180,117)
        middle(if(rows.isEmpty())"三钱起卦" else listOf("老阴","少阳","少阴","老阳")[rows.last()-6],111,22,gold,208,327)
        val t=((now-v.l("toss"))/420f).coerceIn(0f,1f)
        for(i in 0..2) {
            val x=257f+i*68;val y=162-16*sin(t*PI).toFloat()
            val face=coins.getOrNull(i)=="3"
            g.save();g.translate(x,y);g.scale(1f,max(.12f,abs(cos(t*PI*3).toFloat())))
            dot(0f,0f,29f,col("AD6C23"));dot(0f,-1f,27f,if(face)col("FFC875") else col("D7A762"))
            dot(0f,-1f,21f,col("B97B31"),1.6f)
            box(-7,-8,15,15,col("835126"),2)
            if(face)for(j in 0..3){g.rotate(90f);dot(0f,15f,2f,col("A9671E"))}
            g.restore()
        }
        middle(if(coins.isEmpty())"从初爻往上" else coins.joinToString("  +  ")+"  =  "+rows.last(),227,16,muted,209,324)
        middle("模拟铜钱  ·  仅供娱乐",261,14,muted)
    }
    fun toss(){
        val a=List(3){Random.nextInt(2,4)}
        val next=rows+a.sum()
        val history=if(next.size==6)listOf(obj("at" to System.currentTimeMillis(),"a" to hexagram(next,false),"b" to hexagram(next,true)))+d.rows()else d.rows()
        d.set("signs" to next.map{it.toString()},"coins" to a.map{it.toString()},"rows" to history.take(20))
        v.set("toss" to System.currentTimeMillis())
    }
    fun reset(){d.set("signs" to null,"coins" to null)}
    buttons("回看" to {
        val history=d.rows()
        pad.choose("最近二十卦 · 仅供娱乐",history.map{briefTime(it.optLong("at"))+"  "+names64[it.optInt("a")]+" → "+names64[it.optInt("b")]}){i->
            val a=history[i].optInt("a");val b=history[i].optInt("b")
            pad.read("随想 · 仅供娱乐","${names64[a]}   ${reflections[a]}\n${names64[b]}   ${reflections[b]}")
        }
    },(if(done)"重起" else "说明") to {
        if(done)reset() else pad.read("起卦方法","每次掷三枚铜钱，每枚取 2 或 3，合计得一爻。自下而上共六次。6 是老阴，9 是老阳，变爻用红色标出。7 和 8 分别是少阳和少阴。仅供娱乐。")
    },(if(done)"看卦意" else if(rows.isEmpty())"掷铜钱" else "再掷一次") to {
        if(!done)toss()else pad.read("卦意随想 · 仅供娱乐","本卦 ${names64[cast]}    ${reflections[cast]}\n变卦 ${names64[change]}    ${reflections[change]}\n"+if(cast==change)"六爻无变化。" else "红色标出变化的爻。\n想一想，今天有什么可以试着改变？")
    })
}
private val looks=listOf("本色","海风围巾","小花冠","星星发卡","岛主帽")
private val rewards=listOf(0,1,3,6,10)
internal data class Creature(val food:Int,val play:Int,val sleep:Int)
internal fun petNeeds(r:Record,ms:Long):Creature {
    val hours=(ms-r.l("at",ms)).coerceAtLeast(0)/3600000.0
    val rest=r.b("asleep")
    // After a few hours the companion finds a snack and takes a nap.
    // Short breaks still retain the immediate effects of playing together.
    val selfCare=(hours/6.0).coerceIn(0.0,1.0)
    return Creature((r.n("food",75)-(hours*2).toInt()).coerceIn((54*selfCare).toInt(),100),
        (r.n("play",72)-hours.toInt()).coerceIn((46*selfCare).toInt(),100),
        (r.n("sleep",80)+(hours*if(rest)16 else -2).toInt()).coerceIn((62*selfCare).toInt(),100))
}
internal val coat=listOf(0,3,1,2,0)
private val greetings=listOf("在等海风","在听云说话","想晒太阳","在数星星","想去探险")
private val petAbout=listOf(
    "海风吹动头顶的小芽。它最爱刚摘下的莓果。",
    "长耳朵听得见云飘过。睡觉时爱歪着头。",
    "带着一条奶油尾巴，总把午后的阳光留给自己。",
    "入夜才精神，喜欢把闪亮的东西藏在翅膀下。",
    "扇着薄荷色小翅膀，想飞到云朵上。"
)

// w82 remains the active pet. Existing installations already have this slot.
// Focus rewards are shared. Care clocks, adopted names and outfits are not.
internal fun Record.switchPet(next:Int,editor:SharedPreferences.Editor?=null) {
    val old=n("species").coerceIn(pets.indices)
    if(next !in pets.indices)return
    if(old==next){
        if(n("species",-1)!=next)setIn(editor,"species" to next)
        return
    }
    val previous=obj("name" to s("name"),"skin" to n("skin",coat[old]),"hat" to n("hat"),
        "asleep" to b("asleep"),"at" to l("at"),"birth" to l("birth"),"food" to n("food",75),
        "play" to n("play",72),"sleep" to n("sleep",80))
    val target=sub("pet$next")
    val fields=previous.keys().asSequence().map { key->key to target?.opt(key) }.toList().toTypedArray()
    setIn(editor,"pet$old" to previous,"pet$next" to null,"species" to next,*fields)
}

private fun Face.selectPet(current:Int,home:Homestead) {
    btn("返回",270,12,81,42,0,16){v.set("selectPet" to false)}
    for((i,kind) in pets.withIndex()){
        val x=20+i%3*149
        val y=63+i/3*142
        val name=d.petName(i)
        box(x,y,141,133,if(i==current)fade(accent,46) else soft,19)
        if(home.bond(i)==null){
            middle("?",y+71,39,colors.quietText,126,x+70)
            middle("还未相遇",y+113,15,muted,126,x+70)
            continue
        }
        sceneImage(pad.app,82,i,x+5,y+5,131,94,15)
        middle(name.ifBlank{"待起名 · $kind"},y+122,16,if(i==current)accent else ink,124,x+70,650)
        if(i==current){
            dot(x+121f,y+19f,9f,accent)
            dot(x+121f,y+19f,4f,colors.onAccent)
        }
        action(kind,x,y,141,133){
            pad.hatch=null
            d.switchPet(i)
            v.set("selectPet" to false,"happy" to null,"eventKind" to null)
        }
    }
    val full=home.crew.size==pets.size
    val waiting=pad.store.home.unnamed
    box(318,205,141,133,fade(colors.goldTint,28),19)
    middle("伙伴小屋 ${home.crew.size}/5",236,16,ink,129,388)
    if(full)middle("全员到齐",289,17,colors.rising,129,388)
    else {
        val saving=home.goal==InviteGoal
        val price=when {
            waiting!=null->"还有伙伴等你"
            saving->"取消攒币目标 ›"
            else->"${Homestead.INVITE} 金币"
        }
        middle(price,265,16,colors.goldTint,129,388)
        if(saving && waiting==null)action("取消攒币目标",318,237,141,42){
            if(pad.store.home.save(home,home.aim(InviteGoal)))pad.toast("已取消目标，金币保留")
        }
        btn(if(waiting==null)"邀请新伙伴" else "去起名",327,280,123,46,1,16){
            if(waiting!=null){
                d.switchPet(waiting)
                v.set("selectPet" to false,"happy" to null)
            }else if(home.balance<Homestead.INVITE){
                if(saving)pad.goHome()
                else pad.ask("还差 ${Homestead.INVITE-home.balance} 金币",
                    "攒够 ${Homestead.INVITE} 金币，就能从还没见过的伙伴里随机邀请一只。可以在家园「今日」看进度，攒够后由你确认邀请。",
                    "设为攒币目标"){
                    if(pad.store.home.save(home,home.aim(InviteGoal)))pad.goHome()
                    else pad.toast("家园已更新，请重新查看进度")
                }
            }else pad.ask("邀请新伙伴？",
                "花 ${Homestead.INVITE} 金币，从剩下 ${pets.size-home.crew.size} 种伙伴中随机邀请一只，不会重复。\n余额 ${home.balance} → ${home.balance-Homestead.INVITE}","确认邀请"){
                if(!pad.receivePet(home))pad.toast("家园已更新，本次未扣款")
            }
        }
    }
}

private fun Pad.careNews(before:Homestead,after:Homestead,day:LocalDate) {
    val delta=after.balance-before.balance
    if(delta<=0)return
    val text=when{
        after.album.size>before.album.size->"带回了${after.album.first().title} · 见纪念册"
        after.ripe.size>before.ripe.size->"纪念钱熟了，点「摇钱」"
        after.visited==day && after.watered==day->"发财树送来一颗金果"
        after.visited==day->"花历开出一朵陪伴花"
        else->"花历开出一朵浇灌花"
    }
    toast("$text  +$delta 金币")
}

private fun Record.resting(ms:Long) = b("asleep") && ms-l("at")<6*3600000L

private fun Face.petTalents(bond:CompanionBond,waiting:Boolean,reply:String?,record:()->Unit,perform:(PetTrick)->Unit) {
    val next=PetTrick.entries.firstOrNull{!bond.knows(it)}
    val title=when {
        waiting->"点画面和我击掌！"
        reply!=null->reply
        next!=null->"再 ${next.days-bond.days} 天学${next.title}"
        else->"四个本领都学会啦"
    }
    middle(title,88,17,ink,210,353,650)
    PetTrick.entries.forEachIndexed { index,trick->
        val x=245+index%2*111
        val y=103+index/2*72
        val known=bond.knows(trick)
        val ready=waiting && trick==PetTrick.HighFive
        box(x,y,104,64,if(known)fade(accent,if(ready)59 else 29) else soft,17)
        middle(trick.title,y+26,17,if(known)accent else muted,96,x+52,660)
        middle(when{ready->"等待击掌";known->"点我试试";else->"相伴 ${trick.days} 天"},
            y+49,14,if(ready)accent else muted,96,x+52)
        action(trick.title,x,y,104,64) { perform(trick) }
    }
    middle("相伴 ${bond.days} 天",272,16,ink,203,126)
    middle("再陪 ${7-pad.store.home.state.petDays%7} 天收挂饰",272,15,muted,212,353)
    buttons("相伴记录" to record,"重看破壳" to {pad.watchHatch(bond.species,true)},
        "返回照料" to {v.set("talents" to null,"palm" to null)})
}

private fun Face.pet() {
    val book=pad.store.home
    val home=book.state
    if(home.crew.isEmpty()){
        hatchArt(tall=true)
        middle("五种伙伴中，会有谁来和你见面？",275,18,ink)
        fun hatch(){pad.receivePet(home)}
        action("孵化",20,63,440,180){hatch()}
        btn("免费领养 · 随机相遇",20,293,440,kind=1){hatch()}
        return
    }
    val species=d.n("species").coerceIn(pets.indices)
    if(v.b("selectPet") || home.bond(species)==null){selectPet(species,home);return}
    val bond=checkNotNull(home.bond(species))
    val name=d.s("name")
    val needs=petNeeds(d,now)
    val rest=d.resting(now)
    val age=ChronoUnit.DAYS.between(localDate(d.l("birth",now)),today).coerceAtLeast(0)
    val focused=pad.store.record(1).count("log")
    val unlocked=max(d.n("earned"),focused)
    val happy=now-v.l("happy") in 0..2700 && v.n("performer",species)==species
    val skin=d.n("skin",coat[species]).coerceIn(0,3)
    val hat=d.n("hat").coerceIn(0,4)
    val talents=name.isNotBlank() && v.n("talents",-1)==species
    val palm=talents && !rest && v.n("palm",-1)==species && bond.knows(PetTrick.HighFive)
    // Another window may have switched or renamed the active companion while
    // this one had its keyboard or wardrobe open.
    fun stillHere():Boolean {
        if(d.n("species")==species && d.s("name")==name && book.state.bond(species)!=null)return true
        pad.toast("伙伴已切换，请重新操作")
        return false
    }
    fun react(ms:Long,kind:Int){
        v.set("happy" to ms,"eventKind" to kind,"performer" to species,"palm" to null)
    }
    fun accompany(ms:Long,activity:PetGreeting,side:Int=0,golden:Boolean=false,
                  update:((SharedPreferences.Editor?)->Unit)?=null){
        val before=book.state
        val date=localDate(ms)
        val after=before.accompany(date,species,side,golden,activity)
        if(book.save(before,after,update))pad.careNews(before,after,date)
    }
    fun color(){pad.choose("外观",listOf("海盐青","柑橘橙","天空蓝","丁香紫")){if(stillHere())d.set("skin" to it)}}
    val arrival=pad.hatch?.takeIf{it.species==species && it.replay==name.isNotBlank()}
    if(name.isEmpty() || arrival!=null){
        meetPet(species,skin,arrival,name,petAbout[species],home.crew.size>1,::color){
            if(!stillHere())return@meetPet
            pad.input("给它一个名字",listOf("团团","绵绵","橘子","点点","小糯")[species],10){t->
                if(!stillHere())return@input
                val ms=pad.store.wallTime()
                accompany(ms,PetGreeting.Named){editor->
                    d.setIn(editor,"name" to t,"at" to ms,"birth" to ms,"earned" to unlocked)
                }
                pad.hatch=null
                react(ms,2)
            }
        }
        return
    }
    val welcome=bond.welcome(today)?.takeUnless{rest || talents}
    val state=obj("species" to species,"skin" to skin,"hat" to hat,"asleep" to rest,
        "event" to (if(v.n("performer",species)==species)v.l("happy") else 0L),
        "eventKind" to v.n("eventKind"),"bond" to bond.days,"palm" to palm,
        "welcome" to (welcome?.motion?:0),
        "together" to (home.visited==today && home.watered==today))
    home.sceneProps(state,species)
    view3D("互动",state,species,"$species-$skin-$hat",20,62,213,180){x,_->
        if(!stillHere())return@view3D
        val ms=pad.store.wallTime()
        val sleeping=d.resting(ms)
        val side=if(sleeping || palm || book.state.style(HomeSlot.Toy)==0)0 else if(x<.5f)-1 else 1
        if(sleeping)pad.toast("它正在休息")
        else react(ms,when{palm->PetTrick.HighFive.event;side==0->2;else->4})
        val activity=when{palm->PetGreeting.Trick;side!=0->PetGreeting.Play;else->PetGreeting.Pat}
        accompany(ms,activity,side)
    }
    val reply=PetTrick.entries.find{happy && it.event==v.n("eventKind")}?.reply
    if(talents){
        petTalents(bond,palm,reply,{
            val memories=bond.memories.joinToString("、"){it.activity}
            val recent=if(memories.isBlank())"" else "最近的相伴  $memories\n"
            pad.read("$name · 领养第 ${age+1} 天","相伴 ${bond.days} 天 · 番茄 $focused 轮 · 装饰 ${rewards.count{it<=unlocked}}/5\n${recent}每只伙伴分别学习本领，漏一天也没关系。每七个陪伴日，家园收到挂饰和 14 金币，五位伙伴共享。")
        }){trick->
            if(!stillHere())return@petTalents
            val ms=pad.store.wallTime()
            when {
                !bond.knows(trick)->pad.toast("再陪 $name ${trick.days-bond.days} 天就会${trick.title}了")
                d.resting(ms)->pad.toast("它睡着了，先回去叫醒它吧")
                trick==PetTrick.HighFive->v.set("palm" to species)
                else->{ react(ms,trick.event); accompany(ms,PetGreeting.Trick) }
            }
        }
        return
    }
    box(20,246,213,40,soft,19)
    label(name,32,272,114,16,ink,650)
    label("换伙伴 ›",220,272,71,15,accent,620,right)
    action("换伙伴",20,244,213,44){v.set("selectPet" to true,"enlarged" to false)}
    label(when{
        rest->"嘘，睡着了"
        reply!=null->reply
        happy && v.n("eventKind")==3->"金果甜甜的！"
        happy->"好开心！"
        welcome==PetGreeting.Play && bond.side!=0 && home.style(HomeSlot.Toy)>0->
            if(bond.side<0)"还记得，左边！" else "还记得，右边！"
        welcome!=null->welcome.line
        home.fruit->"树送来一颗金果"
        needs.food<30->"有点饿"
        needs.sleep<30->"打了个哈欠"
        needs.play<30->"来陪我玩"
        home.style(HomeSlot.Toy)>0 && bond.side!=0->if(bond.side<0)"还想玩左边！" else "还想玩右边！"
        bond.days>=7->"又见到你啦！"
        else->greetings[species]
    },255,91,197,19,ink,630)
    listOf("饱腹" to needs.food,"快乐" to needs.play,"精力" to needs.sleep).forEachIndexed{i,(title,n)->
        val y=122+i*44
        label(title,256,y,71,16,muted)
        label("$n",449,y,52,16,accent,620,right)
        progressBar(255,y+10,194,n/100.0,if(n<24)colors.alertInk else accent)
    }
    val learned=bond.learnedOn(today)
    box(245,246,215,40,if(learned==null)soft else fade(accent,33),19)
    label("相伴 ${bond.days} 天",257,272,91,16,ink,650)
    label(learned?.let{"学会${it.title} ›"}?:"小本领 ›",448,272,98,15,accent,620,right)
    action("小本领",245,244,215,44){v.set("talents" to species,"palm" to null)}
    fun act(meal:Int=0,game:Int=0,sleeping:Boolean=false,golden:Boolean=false) {
        if(!stillHere())return
        val ms=pad.store.wallTime()
        val live=book.state
        if((golden && !live.fruit) || d.resting(ms)!=rest)return
        val current=petNeeds(d,ms)
        if(game>0 && !golden && current.sleep<8){pad.toast("让它先休息一会儿");return}
        val side=if(game>0 && !golden && live.style(HomeSlot.Toy)>0)
            if(checkNotNull(live.bond(species)).side<=0)1 else -1 else 0
        val event=when{golden->3;meal>0->1;side!=0->4;else->2}
        val activity=when{sleeping->PetGreeting.Rest;meal>0->PetGreeting.Meal;else->PetGreeting.Play}
        fun update(editor:SharedPreferences.Editor?){
            d.setIn(editor,"food" to (current.food+meal).coerceIn(0,100),"play" to (current.play+game).coerceIn(0,100),
                "sleep" to (if(golden)100 else current.sleep-if(game>0)8 else 0).coerceIn(0,100),"at" to ms,"asleep" to sleeping,
                "earned" to max(d.n("earned"),unlocked))
        }
        if(rest)update(null) else accompany(ms,activity,side,golden,::update)
        if(!sleeping)react(ms,event)
    }
    buttons((if(home.fruit)"喂金果" else "喂食") to {
        if(rest)pad.toast("先叫醒它")
        else if(home.fruit)act(100,100,golden=true)
        else act(meal=100)
    },"陪玩" to {if(rest || needs.sleep<8)pad.toast("让它先休息一会儿")else act(-4,22)},
        (if(rest)"叫醒" else "哄睡") to {act(sleeping=!rest)},"装扮" to {
            pad.choose("${name}的衣橱",looks.mapIndexed{i,t->if(rewards[i]<=unlocked)t else "$t · ${rewards[i]} 个番茄"}+listOf("换颜色","改名")){
                if(!stillHere())return@choose
                when{
                    it==looks.size->color()
                    it>looks.size->pad.input("改名",name,10){s->if(stillHere())d.set("name" to s)}
                    rewards[it]<=unlocked->d.set("hat" to it,"earned" to max(d.n("earned"),unlocked))
                    else->pad.toast("再完成 ${rewards[it]-unlocked} 个番茄")
                }
            }
        })
}

internal fun Record.moisture(now:Long):Int {
    if(l("watered")==0L)return 62
    return (n("water",62)-((now-l("watered")).coerceAtLeast(0)/3600000.0*1.4).toInt()).coerceIn(0,100)
}

internal fun Record.waterTree(now:Long,editor:SharedPreferences.Editor?=null) {
    val day=localDate(now).toString()
    val next=(moisture(now)+28).coerceAtMost(100)
    val history=strings("days")
    val fresh=day !in history
    setIn(editor,"watered" to now,"water" to next,"days" to (history+day).distinct().takeLast(40),
        "growth" to (n("growth")+if(fresh)1 else 0).coerceAtMost(6),
        "total" to (n("total")+1),"care" to (n("care")+if(fresh)1 else 0))
}

internal fun Face.moneyTree() {
    val book=pad.store.home
    val home=book.state
    val pot=d.n("pot").coerceIn(0,3)
    val growth=d.n("growth").coerceIn(0,6)
    val moisture=d.moisture(now)
    fun water(){
        val ms=pad.store.wallTime()
        val date=localDate(ms)
        val before=book.state
        val after=before.water(date,d.n("pot"),date.toString() !in d.strings("days"))
        if(book.save(before,after){d.waterTree(ms,it)})pad.careNews(before,after,date)
        v.set("spray" to ms)
    }
    fun shake(){
        val ms=pad.store.wallTime()
        val after=home.shake(localDate(ms))
        if(book.save(home,after)){
            v.set("shake" to ms)
            pad.toast("收下 ${home.ripe.size} 枚纪念钱 · +${after.balance-home.balance} 金币")
        }
    }
    val step=home.treeDays%7
    val ready=home.ripe.isNotEmpty()
    val together=home.visited==today && home.watered==today
    val seeking=home.canFindDew(today) && v.s("seek")==day
    val props=obj("water" to moisture,"growth" to growth,"pot" to pot,"event" to v.l("spray"),
        "step" to step,"ripe" to ready,"shake" to v.l("shake"),"together" to (together && home.fruit),
        "seek" to if(seeking)home.treeDays else 0, "hint" to v.l("hint"),"chime" to v.l("chime"))
    home.sceneProps(props,0)
    if(seeking){
        view3D("寻找金露",props,pot,"pachira",20,62,232,218){_,_->pad.toast("转动花盆，点发光的水滴")}
        scene=scene?.copy(pick={found->
            val before=book.state
            if(v.s("seek")==day && localDate(pad.store.wallTime())==today && before.canFindDew(today)){
                if(!found)pad.toast("转动花盆，点发光的水滴")
                else if(book.save(before,before.findDew(today))){
                    v.set("seek" to null)
                    pad.toast("找到了！纪念钱上的星纹 +1")
                }
            }
        })
        label("寻找金露",272,98,181,22,ink,670)
        lines("转动花盆，找找叶子下发光的金色水滴。点中它，为纪念钱刻一颗星。",135,182,16,4,272,muted,23)
        label("本轮星纹  ${home.stars} / 6",272,254,181,17,colors.goldTint)
        buttons("稍后再找" to {v.set("seek" to null)},"帮我转过来" to {v.set("hint" to pad.store.wallTime())})
        return
    }
    view3D("浇水",props,pot,"pachira",20,62,232,218){_,_->water()}
    if(home.chimes.isNotEmpty())scene=scene?.copy(pick={bell->
        if(bell)pad.playChimes(book.state.chimeNotes()) else water()
    })
    label(when{ready->"枝头有喜";together && home.fruit->"给伙伴的金果";moisture<28->"有点渴了";day in d.strings("days")->"喝饱了水";growth==6->"枝繁叶茂";else->"小树向阳"},272,98,181,23,ink,670)
    label("土壤湿度  $moisture%",272,137,181,17,muted)
    progressBar(272,148,173,moisture/100.0,colors.tone("097F76","73E3BC"),8)
    label(if(ready)"已成熟 ${home.ripe.size} 枚" else "下次摇钱还需 ${7-step} 天",272,191,181,17,ink)
    for(i in 0..6)box(272+i*25,204,20,8,if(ready || i<step)colors.goldTint else colors.divider,4)
    if(ready)btn("摇钱",266,229,192,48,2,18){shake()}
    else if(home.canFindDew(today))btn("找金露 · 刻星纹",266,229,192,48,2,16){v.set("seek" to day)}
    else if(home.dewDay==today)label("已找到金露 · ${home.stars} 颗星",270,254,187,16,colors.goldTint)
    else label(if(growth==6)"${potMotifs[pot]}纹 · 七天一收" else "新芽 $growth / 6 · 每日长一颗",272,254,185,15,muted)
    val controls=buildList<Pair<String,()->Unit>> {
        add("换花盆" to {pad.choose("釉色",potNames.mapIndexed { i,title->
            "$title · ${potMotifs[i]}纹"
        }){d.set("pot" to it)}})
        add("照料记录" to {
            val stamp=if(d.l("watered")==0L)"还没有浇过水" else "上次浇水  ${localDate(d.l("watered"))}  ${hhmm(d.l("watered"))}"
            pad.read("照料 ${d.n("care")} 天 · 浇水 ${d.n("total")} 次",
                "$stamp\n每浇七天可摇下一枚纪念钱。成熟时的花盆决定钱纹。去家园纪念册，把它送给伙伴，或挂上风铃。四种纹样，四个音。")
        })
        if(home.chimes.isNotEmpty())add("拨风铃" to {pad.playChimes(book.state.chimeNotes())})
        add("浇水" to {water()})
    }
    buttons(*controls.toTypedArray())
}

private val flora=listOf("FFE17B","FF9E99","CFB0FF","8AD7FC","EAF5E5","FFA56F","B7EDA2")
private fun Face.garden() {
    val monday=today.minusDays(today.dayOfWeek.value-1L).plusWeeks(v.n("week").toLong())
    val week=List(7){monday.plusDays(it.toLong())}
    val log=pad.store.record(1).focusLog()
    val times=log.groupBy{localDate(it.optLong("end"))}
    val n=week.sumOf{times[it].orEmpty().size}
    val mins=week.sumOf{day->times[day].orEmpty().sumOf {it.optInt("mins")}}
    val night=colors.dark
    val s=d.n("style")
    clip(20f,64f,440f,211f,20f)
    tint(20f,64f,440f,211f,0f,col(if(night)"1B3752" else "AEE3DC"),col(if(night)"398675" else "FFE7BB"))
    glow(407f,113f,79f,col("66FFF49A"));dot(407f,113f,23f,col("FFF7B4"))
    val color=if(night)Color.WHITE else col("1D5049")
    label("${monday.monthValue} 月 ${monday.dayOfMonth} 日起",33,94,169,16,color)
    label("$n 轮   ·   $mins 分钟",33,125,317,22,color,680)
    for(i in 0..8)dot(i*75f,353+i%3*12f,130f,col(if(i%2==0)"3B8670" else "357E67"))
    for((j,date)in week.withIndex()) {
        val blooms=times[date].orEmpty()
        val x=54+j*62f
        if(date==today)dot(x,255f,15f,col("61FFFFFF"))
        middle("一二三四五六日"[j].toString(),260,16,Color.WHITE,52,x.toInt())
        if(blooms.isEmpty())dot(x,227f,3f,col("B6E4F7BF"))
        for(i in 0 until min(8,blooms.size)){
            val tx=x+if(blooms.size==1)0 else ((i*23+17)%42)-21
            val y=216f-i*8-((i*7+j*31)%22)-min(24,blooms[i].optInt("mins")/2)
            line(x,232f,tx,y,col("1F6748"),2.4f)
            poly(col("75B561"),x,222f,x-11,209f,x-2,212f)
            for(k in 0..4) {
                val a=k*2*PI/5
                dot(tx+4*cos(a).toFloat(),y+4*sin(a).toFloat(),if(s==2)5.1f else 3.6f,col(flora[if(s==0)(i+3*j)%7 else if(s==1)4 else 5]))
            }
            dot(tx,y,3f,col("DF9239"))
        }
        if(blooms.isNotEmpty())middle(blooms.size.toString(),155,14,color,40,x.toInt())
        action("当日专注",23+j*62,132,61,142){
            pad.read("$date  ·  ${blooms.size} 轮",blooms.joinToString("\n"){r->"${hhmm(r.optLong("end"))}   ${r.optInt("mins")} 分钟   "+r.optString("task")}.ifBlank{"完成一次番茄钟，种下一朵花。"})
        }
    }
    if(n==0)middle("完成番茄钟，让这里开花",181,17,color,354)
    g.restore()
    buttons("上周" to {v.add("week",-1)},"本周" to {v.set("week" to 0)},"下周" to {if(v.n("week")<0)v.add("week")else pad.toast("已经是本周")},"花色" to {d.cycle("style",3)})
}
private val destinations=listOf(
    "银沙湾" to "退潮后，沙滩上多出一整条弯弯的小路。我跟着贝壳走到尽头，潮水正好把脚印寄给了你。",
    "蓝雾港" to "码头的灯塔每隔七秒眨一次眼。我趁它闭眼的时候，把晚安塞进了这封信。",
    "橘子山" to "今天住进一家只有一间房的旅馆。老板说窗外的落日归我，我把它分了一半给你。",
    "风铃岛" to "风从海面吹来，沿街的风铃一只接一只响。邮筒旁最小的那只，声音像一颗玻璃糖。",
    "鲸落屿" to "一艘蓝色小船在月光里靠岸。船长说他在海上捡到了一句诗，可惜还差一个句号。",
    "霞光谷" to "清早的云像一排排等着出发的小羊。要是今天没什么安排，就和我一起数到天黑。",
    "白帆镇" to "有人把帆布裁成了信封。信里没有写天气，但你拆开时应该能闻到一点海盐。",
    "流萤湖" to "我用半个晚上画星图，最后才发现，水面上多出来的星星全是萤火虫。",
    "枫叶岬" to "山路尽头有一棵老枫树，每年只在这一天把影子投进海里。我来得正好。"
)
private fun Face.letters() {
    val mail=d.rows()
    val end=d.l("until");val enRoute=end>now
    val pending=end>0 && !enRoute
    val active=page(mail.size,1)
    val k=if(end>0)d.n("to")else mail.getOrNull(active)?.optInt("to")?:0
    val (where,message)=destinations[k]
    clip(20f,62f,440f,217f,20f);postcard(20,62,440,217,k)
    box(34,79,if(enRoute)221 else 186,38,col("99112130"))
    label(when{enRoute->"前往 $where";pending->"$where · 新来信";mail.isEmpty()->"邮差在等你";else->"来自 $where"},50,104,189,17,Color.WHITE)
    if(enRoute) {
        box(41,208,397,55,col("B4182D40"))
        progressBar(55,250,369,1.0-(end-now).toDouble()/max(1L,end-d.l("sent")),Color.WHITE,4)
        middle("还有 "+duration(end-now+999),237,17,Color.WHITE)
    }
    g.restore()
    fun begin(){
        pad.choose("旅行时长",listOf("1 分钟","15 分钟","1 小时","8 小时")){i->
            val candidates=destinations.indices.filter{a->mail.none{it.optInt("to")==a}}
            val n=candidates.randomOrNull()?:destinations.indices.filter{it!=k}.random()
            val stamp=System.currentTimeMillis()
            d.set("to" to n,"sent" to stamp,"until" to stamp+listOf(1,15,60,480)[i]*MINUTE)
        }
    }
    if(end!=0L) {
        btn(if(enRoute)"查看邮袋 · ${mail.size} 封" else "拆开信件",20,293,440,kind=1){
            if(enRoute){
                pad.choose("已经收到",mail.map{destinations[it.optInt("to")].first}){i->
                    val p=destinations[mail[i].optInt("to")];pad.read(p.first,p.second)
                }
            }else {
                d.set("rows" to (listOf(obj("to" to k,"at" to end))+mail).take(54),"until" to 0)
                v.set("page" to 0);pad.read("来自$where",message)
            }
        }
    }else if(mail.isEmpty())btn("让邮差出发",20,293,440,kind=1){begin()}
    else {
        pager(mail.size,1)
        btn("读信",213,293,117){pad.read(where,message)}
        btn("再出发",340,293,120,kind=1){begin()}
    }
}
private fun Face.woodblock() {
    val t=now-v.l("last")
    val n=d.n("total")
    val chain=if(t<1650)v.n("chain") else 0
    val wood=colors.tone("AC6039","C57B46")
    val rim=colors.tone("6F3E27","7F4633")
    middle("敲击 $n 次    ·    连击 $chain",82,17,muted)
    if(t in 0..720)for(i in 0..1){
        val p=(t/720f-.17f*i).coerceIn(0f,1f)
        if(p>0)dot(235f,189f,72+48*p,fade(accent,(120*(1-p)).toInt()),2f)
    }
    g.save();g.translate(240f,194f)
    if(t in 0..150)g.scale(1.02f,.94f)
    val brush=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=rim}
    g.drawOval(-91f,-53f,94f,70f,brush)
    brush.color=wood;g.drawOval(-91f,-67f,94f,52f,brush)
    for(i in 0..4)arc(1f,-1f,32f+i*6,185f,150f,col("30FFE5A6"),3f)
    arc(0f,-13f,65f,46f,88f,rim,8f)
    dot(-50f,31f,11f,rim)
    g.rotate(if(t in 0..166)18f else -4f,140f,-91f)
    line(47f,-49f,151f,-100f,col("C58851"),12f)
    dot(48f,-49f,24f,col("E5A962"));dot(42f,-55f,9f,col("64FFEBA6"))
    g.restore()
    fun knock() {
        val ms=System.currentTimeMillis()
        d.add("total");v.set("last" to ms,"chain" to if(ms-v.l("last")<1650)v.n("chain")+1 else 1)
        if(!d.b("mute"))pad.playNote(452.0,268,true)
    }
    action("敲一下",36,90,407,188){knock()}
    buttons("清零" to {pad.ask("清空次数？"){d.set("total" to 0);v.set("chain" to 0)}},
        (if(d.b("mute"))"静音中" else "有声") to {d.toggle("mute")},"敲一下" to {knock()})
}
private val prompts=listOf(
    "候鸟" to "一只候鸟回到了不再熟悉的故乡","岛屿" to "地图上多了一座一夜之间出现的岛",
    "月亮" to "月亮给你留了一封不能白天拆的信","花种" to "花盆里长出一棵会翻译的树",
    "钥匙" to "钥匙记得门后最后一次谈话","星尘" to "走过的人留下一行微亮的脚印",
    "潮汐" to "退潮后出现了一列旧火车","风塔" to "塔顶的风第一次停了下来",
    "黎明" to "今天是第一个没有日出的清晨","钟摆" to "小镇的钟只会倒着走",
    "双生" to "镜子里的人抢先眨了一下眼","纸船" to "折成纸船的愿望顺流回来了"
)
private fun Face.story() {
    val cards=d.strings("hand").map{it.toInt()}
    val colors=listOf("4E5C97","9D576C","256B72")
    val saved=d.rows()
    fun read(){pad.choose("故事本",saved.map{it.optString("text").take(16)}){i->
        val r=saved[i]
        pad.choose(r.optString("title"),listOf("阅读","复制","删除")){
            when(it){0->pad.read(r.optString("title"),r.optString("text"));1->pad.copyText(r.optString("text"));else->pad.remove(r.optString("title")){d.save(saved.removed(i))}}
        }
    }}
    for(i in 0..2){
        val x=20+i*149;val n=cards.getOrNull(i);val c=col(colors[i])
        tint(x.toFloat(),66f,141f,205f,18f,c,col("242240"))
        rect(x+7f,73f,127f,191f,14f,col("80FFE3AD"),1f)
        middle(listOf("起因","转折","结局")[i],102,15,col("FFEAC8"),110,x+70)
        dot(x+70f,163f,39f,col("50FFDEA7"),1.5f)
        for(j in 0..11)dot(x+70f+46f*cos(j*PI/6).toFloat(),163f+46f*sin(j*PI/6).toFloat(),1.45f,col("FFE9AB"))
        if(n==null)star(x+70f,163f,22f,false)
        else glyph(listOf(84,96,36,83,8,86,43,95,35,40,93,50)[n],x+70f,163f,46f,col("FFE8BE"))
        middle(if(n==null)"?" else prompts[n].first,244,19,Color.WHITE,113,x+70)
        if(n!=null)action("灵感提示",x,66,141,205){pad.read(prompts[n].first,prompts[n].second+"。接下来会怎样？")}
    }
    buttons("故事本" to {read()},"写故事" to {
        if(cards.isEmpty())pad.toast("先抽三张牌")else {
            val title=cards.joinToString(" · "){prompts[it].first}
            pad.input(title,limit=2600,multi=true,hint=prompts[cards[0]].second){t->
                d.save(listOf(obj("title" to title,"text" to t))+saved);pad.toast("已存入故事本")
            }
        }
    },(if(cards.isEmpty())"抽三张" else "重新抽牌") to {d.set("hand" to prompts.indices.shuffled().take(3).map{it.toString()})})
}

private fun Record.options()=if(b("made"))rows()else listOf("出去走走","看电影","读书","喝咖啡").map{obj("name" to it,"weight" to 1)}
private fun Face.wheel() {
    val list=d.options()
    val sum=list.sumOf{it.optInt("weight")}
    val p=((now-v.l("spin"))/2150.0).coerceIn(0.0,1.0)
    val spinning=p<1.0
    val offset=v.f("offset")+(1-p).pow(3.0)*-1080
    val selected=v.n("result",-1)
    val chosen=list.getOrNull(selected)
    val colors=listOf("397CA4","B95746","537B49","AA6F32","5960AE","387469","A34976","5E6579","92547B","4762A4","935135","316F75")
    fun update(next:List<JSONObject>){d.set("made" to true,"rows" to next);v.set("result" to -1,"offset" to 0)}
    fun edit(j:Int=-1) {
        val old=list.getOrNull(j)
        pad.input("选项",old?.optString("name").orEmpty(),30){s->
            pad.number("权重 · 数字越大机会越多",old?.optInt("weight")?.toString()?:"1",1.0,999.0,true){
                val item=obj("name" to s,"weight" to it.toInt())
                update(if(j<0)list+item else list.replacing(j,item))
            }
        }
    }
    var angle=-90f+offset.toFloat()
    for((i,r)in list.withIndex()) {
        val deg=360f*r.optInt("weight")/sum
        g.drawArc(26f,68f,233f,275f,angle,deg,true,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=col(colors[i])})
        val a=(angle+deg/2)*PI/180
        if(deg>=18)middle((i+1).toString(),178+(73*sin(a)).toInt(),18,Color.WHITE,34,129+(73*cos(a)).toInt())
        angle+=deg
    }
    dot(129f,171f,18f,col("FFE6AA"));dot(129f,171f,10f,col("926127"))
    poly(ink,115f,61f,143f,61f,129f,86f)
    label("${list.size} 个选项",257,98,191,17,muted)
    label(when{spinning->"转动中…";chosen!=null->chosen.optString("name");else->"交给转盘"},255,143,200,24,ink,670)
    if(chosen!=null && !spinning) {
        label("机会 ${fmt(100.0*chosen.optInt("weight")/sum,1)}%",257,177,188,16,accent)
        btn("排除此项",254,211,198,49,2){if(list.size>1)update(list.removed(selected))else pad.toast("请至少保留一项")}
    }else {
        for((j,r)in list.take(4).withIndex())label("${j+1}   "+r.optString("name"),258,176+j*30,192,16,muted)
    }
    buttons("＋ 添加" to {if(!spinning){if(list.size>=12)pad.toast("最多 12 项")else edit()}},
        "权重" to {if(!spinning)pad.choose("编辑选项",list.mapIndexed{i,r->"${i+1}  ${r.optString("name")} ×${r.optInt("weight")}"}){j->
            pad.choose("调整",listOf("修改","删除")){if(it==0)edit(j)else if(list.size>1)update(list.removed(j))else pad.toast("请至少保留一项")}
        }},
        "转起来" to {
            if(!spinning && sum>0){
                val ticket=Random.nextInt(sum)
                var cumulative=0
                val idx=list.indices.first{i->cumulative+=list[i].optInt("weight");ticket<cumulative}
                val landing=(cumulative-list[idx].optInt("weight")*.5)*360/sum
                v.set("spin" to System.currentTimeMillis(),"result" to idx,"offset" to -landing)
            }
        })
}
private val faces=listOf(4,6,8,10,12,20,100)
private fun die(sides:Int)=obj("sides" to sides,"n" to Random.nextInt(1,sides+1))
private fun Face.diceCup() {
    val rows=d.rows().ifEmpty { List(3){obj("sides" to 6,"n" to (it+1)*2)} }
    val moving=now-v.l("roll")<450
    val total=rows.sumOf{it.optInt("n")}
    val fixed=rows.count{it.optBoolean("hold")}
    label(if(moving)"摇动中…" else "合计  $total",23,91,181,22,accent,660)
    label("已保留 $fixed / ${rows.size}   ·   点骰子锁定",454,90,261,15,muted,540,right)
    rows.forEachIndexed{i,r->
        val x=20+i%4*112;val y=105+i/4*92
        val n=r.optInt("n")
        val hold=r.optBoolean("hold")
        box(x,y,104,85,if(hold)fade(accent,42)else soft,21)
        middle((if(hold)"✓ " else "")+"D${r.optInt("sides")}",y+23,14,if(hold)accent else muted,89,x+52)
        val face=if(moving && !hold)(now/64+i).mod(r.optInt("sides"))+1 else n
        if(r.optInt("sides")==6) {
            for(j in 0..8)if(j in listOf(listOf(4),listOf(0,8),listOf(0,4,8),listOf(0,2,6,8),listOf(0,2,4,6,8),listOf(0,2,3,5,6,8))[face-1])
                dot(x+35f+17*(j%3),y+37f+15*(j/3),4.4f,if(hold)accent else ink)
        }else middle(face.toString(),y+66,29,if(hold)accent else ink,88,x+52)
        action("锁定骰子",x,y,104,85){if(!moving)d.save(rows.replacing(i,r.changed("hold" to !hold)))}
    }
    buttons("加骰" to {
        if(rows.size<8)pad.choose("添加骰子",faces.map{"D$it"}){d.save(rows+die(faces[it]))}else pad.toast("最多 8 枚")
    },"移除" to {
        if(rows.size<=1)pad.toast("请至少保留一枚")else pad.choose("移除一枚",rows.mapIndexed{i,r->"${i+1} · D${r.optInt("sides")}"}){d.save(rows.removed(it))}
    },"解锁" to {d.save(rows.map{it.changed("hold" to false)})},"重掷" to {
        if(fixed==rows.size)pad.toast("先解除至少一枚锁定")else{
            d.save(rows.map{if(it.optBoolean("hold"))it else die(it.optInt("sides"))})
            v.set("roll" to System.currentTimeMillis())
        }
    })
}
private val skies=listOf("晴朗","微风","多云","小雨","雷阵雨")
private fun Face.moodIcon(index:Int,x:Float,y:Float,u:Float) {
    val c=colors.tone("4A6882","CCD9EF")
    val sun=colors.tone("D58A12","FFCD63")
    g.save();g.translate(x,y);g.scale(u,u)
    when(index){
        0->{dot(0f,0f,5f,sun);for(j in 0..7){g.rotate(45f);line(0f,-8f,0f,-10f,sun,1.8f)}}
        1->{for(j in 0..2)line(-7f+j%2*3,-5f+j*5,6f+j,-5f+j*5,accent,2.4f)}
        else->{
            dot(0f,-3f,6f,c);rect(-10f,-4f,20f,8f,4f,c)
            if(index==3)for(j in -1..1)line(j*5f,7f,j*5f-1,10f,c,1.8f)
            if(index==4)poly(sun,0f,1f,6f,1f,2f,6f,6f,6f,-3f,13f,0f,7f,-4f,7f)
        }
    }
    g.restore()
}
private fun Face.moods() {
    val month=YearMonth.from(today).plusMonths(v.n("offset").toLong())
    val rows=d.rows()
    val map=rows.associateBy{it.optString("day")}
    val start=month.atDay(1).dayOfWeek.value-1
    fun edit(date:LocalDate) {
        val key=date.toString()
        val current=map[key]
        pad.choose("${date.monthValue} 月 ${date.dayOfMonth} 日",skies){i->
            pad.edit=Draft("心情原因 · 可留空",current?.optString("note").orEmpty(),260,true,"记下这一刻"){
                d.save(listOf(obj("day" to key,"index" to i,"note" to it))+rows.filterNot{r->r.optString("day")==key});null
            }
        }
    }
    label("${month.year} 年 ${month.monthValue} 月",24,89,176,20,ink,630)
    val count=map.keys.count{it.startsWith(month.toString())}
    label("已记录 $count 天",454,88,180,15,muted,560,right)
    for(i in 1..month.lengthOfMonth()) {
        val col=(start+i-1)%7;val row=(start+i-1)/7
        val x=20+col*64;val y=101+row*31
        val date=month.atDay(i);val key=date.toString();val r=map[key]
        if(date==today)box(x,y,55,29,fade(accent,41),12)
        if(r!=null)moodIcon(r.optInt("index"),x+28f,y+14f,1f)
        else middle(i.toString(),y+20,15,if(date<=today)muted else fade(muted,84),44,x+28)
        action("${date.monthValue} 月 $i 日",x,y,58,30){
            if(date>today)pad.toast("这一天还没到")else if(r==null)edit(date)else pad.choose("$key · "+skies[r.optInt("index")],listOf("看原因","修改","删除")){
                when(it){0->pad.read(key,r.optString("note").ifBlank{"没有写原因"});1->edit(date);else->pad.remove(key){d.save(rows.filterNot{a->a.optString("day")==key})}}
            }
        }
    }
    buttons("上月" to {v.add("offset",-1)},"下月" to {if(v.n("offset")<0)v.add("offset")},"今天" to {v.set("offset" to 0);edit(today)})
}
internal fun Record.unsealed(now:Long)=rows().count{!it.optBoolean("opened") && it.optString("date")<=localDate(now).toString()}
private fun Face.capsules() {
    val rows=d.rows()
    val list=rows.withIndex().sortedWith(compareBy<IndexedValue<JSONObject>>{it.value.optBoolean("opened")}.thenBy{it.value.optString("date")})
    val ready=d.unsealed(now)
    if(list.isEmpty())empty("写一封给未来的信","到期后在这里拆开，内容只保存在本机")
    else {
        label("${rows.size} 封信",23,91,151,19)
        label(if(ready>0)"$ready 封可以拆开" else "时间会保守秘密",453,90,241,17,accent,650,right)
        list.drop(page(list.size,3)*3).take(3).forEachIndexed {i,(j,r)->
            val opened=r.optBoolean("opened")
            val title=r.optString("title")
            val date=r.optString("date")
            val left=ChronoUnit.DAYS.between(today,dateOf(date)?:today)
            row(103+i*59,title,date+"  开启",when{opened->"再读";left<=0->"拆信";else->"还有 $left 天"},if(left<=0)accent else muted){
                pad.choose(title,listOf(if(left<=0)"打开" else "等待中","删除")){u->
                    if(u==1)pad.remove(title){d.save(rows.removed(j))}
                    else if(left>0)pad.toast("请在 $date 再来看")
                    else {d.save(rows.replacing(j,r.changed("opened" to true)));pad.read(title,r.optString("letter"))}
                }
            }
        }
    }
    pager(list.size,3)
    btn("写一封信",215,293,245,kind=1){
        pad.input("信封标题",limit=38){title->
            pad.dateInput("开启日期",today.plusDays(7).toString()){at->
                if(at<today)pad.toast("请选择今天或未来")else pad.input("写给未来的自己",limit=4000,multi=true){letter->
                    d.save(listOf(obj("title" to title,"letter" to letter,"date" to at.toString()))+rows)
                    v.set("page" to 0);pad.toast("已封存至 $at")
                }
            }
        }
    }
}
