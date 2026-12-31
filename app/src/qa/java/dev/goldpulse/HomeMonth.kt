package dev.goldpulse

import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

// Exercise the real cards from an empty workshop. No currency, companion,
// keepsake or dew is seeded. The only shortcut is skipping the nights.
internal suspend fun homeMonth(
    pet:Pad, tree:Pad, tap:(Int,String)->Unit, ready:suspend ()->Unit,
    snap:suspend (String)->Unit, log:(String)->Unit, select:(Int)->Unit,
    setDay:(Int)->Unit, touchAt:suspend (Float,Float)->Unit, touchDew:suspend ()->Unit
) {
    val book=pet.store.home
    fun petTap(label:String){tap(82,label);pet.notice=""}
    fun treeTap(label:String){tap(109,label);tree.notice=""}
    suspend fun reveal() {
        val encounter = checkNotNull(pet.hatch)
        val before = book.state
        ready()
        withTimeout(12000) { while(encounter.playing) delay(60) }
        check(before === book.state && encounter.species == pet.d.n("species"))
    }
    fun name():String {
        petTap("起名字")
        val editor=checkNotNull(pet.edit)
        check(editor.save(editor.initial)==null)
        pet.edit=null
        pet.notice=""
        return editor.initial
    }
    suspend fun perform(label:String,frame:String) {
        petTap("小本领")
        petTap(label)
        delay(if(label=="流星雨")779 else 312)
        snap(frame)
        if(label=="击掌")touchAt(178f,148f)
        petTap("返回照料")
    }
    setDay(1)
    select(82)
    delay(630)
    check(book.state==Homestead())
    snap("m01egg")
    petTap("免费领养 · 随机相遇")
    reveal()
    val first=book.state.crew.single().species
    check(book.state.balance==0)
    snap("m01meet")
    val friend=name()
    check(book.state.balance==12)
    petTap("浮岛家园")
    snap("m01home")
    petTap("花历")
    petTap("听花曲")
    check(pet.v.n("listening",-1)==0)
    delay(660)
    check(pet.v.n("listening",-1)==-1)
    petTap("商店")
    snap("m01shop")
    petTap("绒线球")
    ready()
    snap("m01try")
    petTap("购买并使用")
    snap("m01order")
    petTap("确认购买")
    ready()
    check(book.state.balance==0)
    touchAt(60f,155f)
    check(book.state.bond(first)!!.side == -1)
    snap("m01ball")
    petTap("浮岛家园")
    petTap("去浇水")
    ready()
    petTap("浇水")
    delay(420)
    snap("m01water")
    petTap("找金露 · 刻星纹")
    delay(176)
    petTap("帮我转过来")
    delay(1442)
    snap("m01dew")
    touchDew()
    check(book.state.stars==1 && book.state.fruit && book.state.balance==4)
    petTap("回家")
    ready()
    petTap("喂金果")
    delay(231)
    snap("m01fruit")
    check(!book.state.fruit)
    log("Day 1. ${pets[first]} $friend, ball, one star, 4 coins.")
    var second=-1
    for(day in 2..28){
        setDay(day)
        if(day==2){
            delay(366)
            check(book.state.bond(first)!!.greeting==PetGreeting.Play)
            snap("m02memory")
        }
        if(day==14 || day==28){
            petTap("换伙伴")
            petTap(pets[second])
            petTap("陪玩")
            petTap("换伙伴")
            petTap(pets[first])
        }
        petTap("陪玩")
        if(day%7==0){
            val pot=day/7-1
            treeTap("换花盆")
            treeTap(potNames[pot]+" · "+potMotifs[pot]+"纹")
        }
        treeTap("浇水")
        check(book.state.fruit)
        if(day%7==0){
            check(book.state.ripe.single().motif==day/7-1)
            if(day==7){
                select(109);ready()
                snap("m07ripe")
            }
            treeTap("摇钱")
            if(day==7){
                delay(538);snap("m07shake")
                check(book.state.balance==128 && book.state.gift(2)!!.stars==1)
                treeTap("浮岛家园")
                treeTap("纪念册")
                snap("m07album")
                treeTap("金莲纪念钱")
                treeTap("$friend · ${pets[first]}")
                check(book.state.bond(first)!!.pendant==2)
                treeTap("返回")
                select(82);ready()
                snap("m07gift")
            }
        }
        // Every day the same player can feed the fruit and still claim just
        // one daily payment per card, even after playing with both pets.
        petTap("喂金果")
        check(!book.state.fruit)
        check(book.state.treeDays==day && book.state.petDays==day && book.state.bond(first)!!.days==day)
        when(day){
            3 -> perform("挥挥手","m03wave")
            7 -> perform("击掌","m07high")
            8 -> {
                check(book.state.balance==144)
                petTap("换伙伴")
                snap("m08house")
                petTap("邀请新伙伴")
                snap("m08invite")
                petTap("确认邀请")
                second=book.state.crew.last().species
                check(first!=second && book.state.balance==4)
                reveal()
                snap("m08friend")
                name()
                petTap("换伙伴")
                snap("m08two")
                petTap(pets[first])
                ready()
            }
            14 -> {
                ready()
                perform("送颗心","m14heart")
            }
            15 -> {
                petTap("浮岛家园")
                petTap("商店")
                petTap("›")
                petTap("星月夜")
                petTap("购买并使用")
                petTap("确认购买")
                check(book.state.balance==4)
                ready()
                snap("m15night")
            }
            28 -> {
                ready()
                perform("流星雨","m28stars")
            }
        }
        val spent=12+(if(day>=8)140 else 0)+(if(day>=15)140 else 0)
        check(book.state.balance==day*16+day/7*28-spent){"Day $day ${book.state.balance}"}
        log("Day $day. ${book.state.balance} coins after spending $spent, ${book.state.album.size} gifts.")
    }
    check(tree.d.n("total")==28 && tree.d.n("care")==28)
    treeTap("浮岛家园")
    treeTap("纪念册")
    select(109)
    delay(267)
    treeTap("图鉴 6/9")
    snap("m28collection")
    treeTap("返回")
    var page=0
    for(style in 3 downTo 0){
        val target=book.state.album.indexOfFirst{it.kind==GiftKind.Coin && it.style==style}/3
        while(page<target){treeTap("›");page++}
        treeTap(potMotifs[style]+"纪念钱")
        treeTap("挂上风铃")
    }
    check(book.state.chimes==listOf(8,6,4,2) && book.state.bond(first)!!.pendant==0)
    treeTap("商店")
    treeTap("池中锦鲤")
    treeTap("购买并使用")
    treeTap("确认购买")
    treeTap("浮岛家园")
    treeTap("商店")
    treeTap("›")
    treeTap("心愿灯")
    treeTap("写心愿")
    check(checkNotNull(tree.edit).save("第一个月，一起看过流星")==null)
    tree.edit=null
    treeTap("确认购买")
    check(book.state.balance==192)
    treeTap("浮岛家园")
    treeTap("花历")
    check(book.state.flowers.size==28 && book.state.flowers.all{it.color==3})
    check(book.state.flowers[13].species==second)
    snap("m28flowers")
    treeTap("听花曲")
    delay(740)
    check(tree.v.n("listening",-1) in 1..6)
    snap("m28music")
    treeTap("停止")
    check(tree.v.n("listening",-1)==-1)
    treeTap("听花曲")
    tree.onVisible()
    checkNotNull(tree.pause).invoke()
    delay(425)
    check(tree.v.n("listening",-1)==-1)
    check(book.state.balance==192)
    log("A single flower ended. The full page advanced, stopped and paused without changing the balance.")
    treeTap("收支")
    snap("m28ledger")
    treeTap("纪念册")
    snap("m28album")
    treeTap("第一个月，一起看过流星")
    ready()
    val wish=book.state.album.first()
    val shot=checkNotNull(wish.portrait)
    check(shot.species==first && shot.name==friend && shot.petDays==28 && shot.treeDays==28)
    check(shot.sky==1 && shot.garden==2 && shot.toy==1 && shot.bells==listOf(4,3,2,1))
    check(shot.flowers==List(28){3})
    check(shot.bellStars==listOf(0,0,0,1) && shot.chimeNotes()==book.state.chimeNotes())
    touchAt(68f,119f)
    check(tree.v.l("chime")>0)
    touchAt(343f,185f)
    snap("m28portrait")
    check(book.state.balance==192 && book.state.visited==wish.date)
    treeTap("返回")
    treeTap("返回")
    ready()
    val previous=tree.v.l("chime")
    delay(1030)
    touchAt(45f,112f)
    check(tree.v.l("chime")>previous && tree.d.n("total")==28)
    delay(1030)
    treeTap("拨风铃")
    delay(230)
    snap("m28final")
    treeTap("放大")
    delay(580)
    snap("m28large")
    log("Day 28. Four chimes, koi and a wish. Balance 192, total income 560.")
    treeTap("还原")
    treeTap("浮岛家园")
    treeTap("花历")
    treeTap("建花岛")
    ready()
    snap("m28plan")
    treeTap("还差 88 金币")
    treeTap("设为攒币目标")
    check(book.state.goal==IsleGoal(0) && book.state.balance==192)
    snap("m28target")
    treeTap("返回")
    for (day in 29..34) {
        setDay(day)
        petTap("陪玩")
        treeTap("浇水")
        petTap("喂金果")
        check(book.state.balance==192+16*(day-28))
    }
    treeTap("浮岛家园")
    snap("m34saved")
    treeTap("查看攒币目标")
    ready()
    treeTap("建岛 · 280 金币")
    snap("m34order")
    treeTap("确认建岛")
    check(book.state.balance==8 && book.state.goal==null && book.state.activeIsle==0)
    treeTap("改岛名")
    check(checkNotNull(tree.edit).save("第一缕风")==null)
    tree.edit=null
    treeTap("听花曲")
    delay(654)
    touchAt(229f,146f)
    snap("m34island")
    treeTap("返回")
    check(tree.v.n("listening",-1)==-1 && book.state.flowers.size==34)
    treeTap("返回")
    ready()
    snap("m34tree")
    select(82)
    ready()
    snap("m34pet")
    check(book.state.isles.single().title=="第一缕风" && book.state.isle(0)?.landmark==Landmark.Mill)
    check(book.state.horizon()>0 && book.state.album.first().portrait?.horizon==0)
    log("Day 34. Reopened page one from savings goal, built the windmill for 280. Balance 8, total income 656.")
}
