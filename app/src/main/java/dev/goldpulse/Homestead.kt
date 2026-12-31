package dev.goldpulse

import java.time.LocalDate
import kotlin.random.Random

internal val pets = listOf("潮芽", "云团兔", "柑橘猫", "星点鸮", "糯糯龙")
internal val potMotifs = listOf("金莲", "青花", "金鱼", "山月")
internal val potNames = listOf("翡翠青", "暖瓷白", "朱砂红", "霁蓝")
internal val petGifts = listOf("春芽", "胡萝卜", "梅花爪", "小星星", "龙翼")

internal enum class HomeSlot(val title: String) {
    Toy("宠物玩具"), Garden("树下景致"), Sky("共用主题"), Wish("写下心愿")
}

internal sealed interface HomeGoal {
    val key: String
    val title: String
    val price: Int
}

internal data object InviteGoal : HomeGoal {
    override val key = "Invite"
    override val title = "邀请新伙伴"
    override val price = Homestead.INVITE
}

// Stable names go to disk. Only the small numeric style IDs reach the 3D scenes.
internal enum class HomeItem(
    override val title: String, override val price: Int, val slot: HomeSlot, val style: Int, val detail: String
) : HomeGoal {
    Ball("绒线球", 12, HomeSlot.Toy, 1, "点伙伴左边或右边传球。它会记住上次接球的位置。"),
    Lights("树下流萤", 12, HomeSlot.Garden, 1, "萤火虫在叶间缓缓亮起，浇水时四散飞开。"),
    Butterfly("追彩蝶", 48, HomeSlot.Toy, 2, "点一点伙伴身旁，蝴蝶会向那边飞去，伙伴也会望过去。"),
    Koi("池中锦鲤", 48, HomeSlot.Garden, 2, "花盆底座化作一圈水池，两尾锦鲤绕着发财树游动。"),
    Night("星月夜", 140, HomeSlot.Sky, 1, "换上深蓝夜空，看月亮和星星一起升起。"),
    Blossom("落樱", 360, HomeSlot.Sky, 2, "春日的粉色天空下，花瓣随风飘落。"),
    Aurora("极光", 720, HomeSlot.Sky, 3, "青绿与紫色的光带在夜幕里缓缓流动。"),
    Lantern("心愿灯", 28, HomeSlot.Wish, 1, "写一句话，连同此刻的小岛一起珍藏。点纪念册里的灯，随时重看。");

    override val key get() = name
}

internal enum class GiftKind { Coin, Charm, Lantern }

// Display and playback depend on this companion's own visits. Switching pets
// never transfers a trick or pays a second daily reward.
internal enum class PetTrick(val title: String, val days: Int, val event: Int, val reply: String) {
    Wave("挥挥手", 3, 5, "嗨，又见面啦！"),
    HighFive("击掌", 7, 6, "啪！说好啦！"),
    Heart("送颗心", 14, 7, "这颗心送给你"),
    Stars("流星雨", 28, 8, "一起许个愿吧")
}

// One first interaction per day. Names on disk are independent of the
// animation code, which is the only part passed to the renderer.
internal enum class PetGreeting(val activity: String, val line: String, val motion: Int) {
    Named("起名字", "还记得我的名字吗？", 1),
    Pat("摸摸", "再摸摸我的头吧", 1),
    Meal("喂食", "还想吃上次的点心", 2),
    Fruit("吃金果", "上次的金果好甜！", 2),
    Play("陪玩", "要再玩一回吗？", 3),
    Rest("哄睡", "睡饱了，伸个懒腰", 4),
    Trick("小本领", "再表演一次给你看！", 5)
}

internal data class Harvest(val motif: Int, val stars: Int = 0)

internal data class HomeMotif(val kind: GiftKind, val style: Int) {
    val title get() = when (kind) {
        GiftKind.Coin -> potMotifs[style] + "纪念钱"
        GiftKind.Charm -> petGifts[style] + "挂饰"
        GiftKind.Lantern -> "心愿灯"
    }
    val source get() = when (kind) {
        GiftKind.Coin -> potNames[style] + "盆"
        GiftKind.Charm -> pets[style]
        GiftKind.Lantern -> "商店"
    }
}

internal val homeMotifs = potMotifs.indices.map { HomeMotif(GiftKind.Coin, it) } +
    petGifts.indices.map { HomeMotif(GiftKind.Charm, it) }

// A miniature, reproducible diorama rather than a device screenshot. Keep
// the original name and days, even after switching or renaming a companion.
internal data class IslandPortrait(
    val name: String, val petDays: Int, val treeDays: Int,
    val species: Int, val skin: Int, val hat: Int, val pot: Int, val growth: Int,
    val sky: Int, val garden: Int, val toy: Int, val side: Int,
    val pendant: Int, val stars: Int, val charm: Int, val bells: List<Int>,
    val flowers: List<Int> = emptyList(), val bellStars: List<Int> = emptyList(), val horizon: Int = 0
)

// One flower per date shared by both cards. Only the first companion and
// the pot used for watering belong here. Later changes never rewrite a day.
internal data class CareFlower(val date: LocalDate, val species: Int = -1, val pot: Int = -1) {
    val color get() = when {
        species < 0 -> 2
        pot < 0 -> 1
        else -> 3
    }
    val title get() = when (color) {
        1 -> "陪伴花"
        2 -> "浇灌花"
        else -> "相遇花"
    }
    // A page changes the petal silhouette. The newest 28 form a rolling
    // border, so turning the page never leaves a bare island.
    fun style(index: Int) = color + 3 * (index / PAGE % 4)
    companion object {
        const val PAGE = 28
    }
}

internal data class Keepsake(
    val id: Int, val date: LocalDate, val kind: GiftKind, val style: Int, val note: String = "",
    val stars: Int = 0, val portrait: IslandPortrait? = null
) {
    val motif = HomeMotif(kind,style)
    val title get() = motif.title
}

internal data class CompanionBond(
    val species: Int, val days: Int = 0, val last: LocalDate? = null,
    val side: Int = 0, val pendant: Int = 0, val memories: List<PetGreeting> = emptyList()
) {
    fun knows(trick: PetTrick) = days >= trick.days
    fun learnedOn(day: LocalDate) = PetTrick.entries.find { last == day && days == it.days }
    // Most frequent of the last three encounters. Newest wins a tie.
    val greeting get() = memories.maxByOrNull { entry -> memories.count { it == entry } }
    fun welcome(day: LocalDate) = greeting?.takeIf { last != null && day > last }
}

internal data class CoinEntry(val date: LocalDate, val label: String, val change: Int, val after: Int)

// All economic transitions are pure. An ineligible or repeated command returns
// the same instance. Payment, ownership, day stamps and history move together.
internal data class Homestead(
    val balance: Int = 0,
    val ledger: List<CoinEntry> = emptyList(),
    val crew: List<CompanionBond> = emptyList(),
    val petDays: Int = 0,
    val treeDays: Int = 0,
    val watered: LocalDate? = null,
    val focused: LocalDate? = null,
    val fruit: Boolean = false,
    val ripe: List<Harvest> = emptyList(),
    val dewDay: LocalDate? = null,
    val stars: Int = 0,
    val owned: Set<HomeItem> = emptySet(),
    val equipped: Set<HomeItem> = emptySet(),
    val goal: HomeGoal? = null,
    val album: List<Keepsake> = emptyList(),
    val flowers: List<CareFlower> = emptyList(),
    val chimes: List<Int> = emptyList(),
    val charm: Int = 0,
    val lantern: Int = 0,
    val isles: List<FlowerIsle> = emptyList(),
    val activeIsle: Int = -1
) {
    companion object {
        const val FIRST = 12
        const val TOGETHER = 4
        const val FOCUS = 4
        const val MINUTES = 15
        const val WEEK = 14
        const val INVITE = 140
        const val ISLE = 280
        const val HISTORY = 60
        const val CHIME_SLOTS = 4
    }

    val visited get() = crew.mapNotNull { it.last }.maxOrNull()
    private fun past(date: LocalDate) = watered?.let { date < it } == true ||
        visited?.let { date < it } == true || flowers.lastOrNull()?.let { date < it.date } == true

    fun flowerBorder() = List(minOf(CareFlower.PAGE, flowers.size)) { n ->
        val index = flowers.lastIndex - n
        flowers[index].style(index)
    }

    private fun bloom(date: LocalDate, species: Int = -1, pot: Int = -1): Homestead {
        val last = flowers.lastOrNull()
        if (last == null || date > last.date) return copy(flowers = flowers + CareFlower(date, species, pot))
        if (date < last.date) return this
        val joint = last.copy(species = if (last.species < 0) species else last.species,
            pot = if (last.pot < 0) pot else last.pot)
        return if (last == joint) this else copy(flowers = flowers.dropLast(1) + joint)
    }
    fun bond(species: Int) = crew.firstOrNull { it.species == species }
    fun gift(id: Int) = album.getOrNull(album.size - id)?.takeIf { it.id == id }
    fun style(slot: HomeSlot) = equipped.firstOrNull { it.slot == slot }?.style ?: 0
    internal fun post(date: LocalDate, label: String, change: Int): Homestead {
        val after = balance + change
        check(after >= 0)
        val entry = CoinEntry(date, label, change, after)
        return copy(balance = after, ledger = listOf(entry) + ledger.take(HISTORY - 1))
    }

    // Confirm against the roster size that the user saw. A second click on a
    // free hatch (or an old invitation dialog) can never purchase another pet.
    fun invite(date: LocalDate, expectedSize: Int, random: Random = Random.Default): Homestead {
        if (crew.size != expectedSize || crew.size >= pets.size) return this
        val price = if (crew.isEmpty()) 0 else INVITE
        if (balance < price) return this
        val species = pets.indices.filter { bond(it) == null }.random(random)
        val next = copy(crew = crew + CompanionBond(species), goal = goal?.takeUnless { it == InviteGoal })
        return if (price == 0) next else next.post(date, "邀请" + pets[species], -price)
    }

    private fun daily(date: LocalDate, reason: String, together: Boolean): Homestead =
        if (together) copy(fruit = true).post(date, "伙伴与树相遇", TOGETHER)
        else post(date, reason, FIRST)

    fun accompany(date: LocalDate, species: Int, side: Int = 0, eatFruit: Boolean = false,
                  activity: PetGreeting = PetGreeting.Pat): Homestead {
        val pet = bond(species) ?: return this
        if (eatFruit && !fruit) return this
        val first = (pet.last == null || date > pet.last) && !past(date)
        val action = if (eatFruit) PetGreeting.Fruit else activity
        val memories = when {
            first -> listOf(action) + pet.memories.take(2)
            date == pet.last && pet.memories.firstOrNull() == PetGreeting.Named -> listOf(action)
            else -> pet.memories
        }
        val updated = pet.copy(
            days = pet.days + if (first) 1 else 0,
            last = if (first) date else pet.last,
            side = if (side == -1 || side == 1) side else pet.side, memories = memories
        )
        if (pet == updated && !eatFruit) return this
        val next = copy(crew = crew.map { if (it == pet) updated else it }, fruit = fruit && !eatFruit)
        if (!first || visited == date) return next
        val count = petDays + 1
        val rewarded = next.copy(petDays = count).bloom(date, species = species)
            .daily(date, "陪伴" + pets[species], watered == date)
        if (count % 7 != 0) return rewarded
        val gift = Keepsake(album.size + 1, date, GiftKind.Charm, species)
        return rewarded.copy(album = listOf(gift) + album, charm = charm.takeIf { it > 0 } ?: gift.id)
            .post(date, "伙伴带回" + gift.title, WEEK)
    }

    fun water(date: LocalDate, pot: Int, newGrowth: Boolean = true): Homestead {
        if (watered == date || past(date)) return this
        // An old save may have already grown today's bud before the update.
        val count = treeDays + if (newGrowth) 1 else 0
        val mature = newGrowth && count % 7 == 0
        val ready = if (mature) ripe + Harvest(pot.coerceIn(potMotifs.indices), stars) else ripe
        return copy(treeDays = count, watered = date, ripe = ready, stars = if (mature) 0 else stars)
            .bloom(date, pot = pot.coerceIn(potMotifs.indices))
            .daily(date, "浇灌发财树", visited == date)
    }

    fun canFindDew(date: LocalDate) = watered == date && dewDay != date && treeDays % 7 in 1..6

    fun findDew(date: LocalDate): Homestead =
        if (canFindDew(date)) copy(dewDay = date, stars = (stars + 1).coerceAtMost(6)) else this

    fun shake(date: LocalDate): Homestead {
        if (ripe.isEmpty()) return this
        val gifts = ripe.mapIndexed { i, fruit ->
            Keepsake(album.size + 1 + i, date, GiftKind.Coin, fruit.motif, stars = fruit.stars)
        }
        return copy(ripe = emptyList(), album = gifts.asReversed() + album)
            .post(date, "摇钱收获 × " + gifts.size, gifts.size * WEEK)
    }

    fun focus(date: LocalDate, minutes: Int): Homestead {
        if (minutes < MINUTES || focused?.let { date <= it } == true) return this
        return copy(focused = date).post(date, "番茄专注", FOCUS)
    }

    fun buy(date: LocalDate, item: HomeItem, note: String = "", portrait: IslandPortrait? = null): Homestead {
        if (balance < item.price || item in owned) return this
        val next = if (item == HomeItem.Lantern) {
            if (note.isBlank() || note.length > 24) return this
            val gift = Keepsake(album.size + 1, date, GiftKind.Lantern, 0, note.trim(), portrait = portrait)
            copy(album = listOf(gift) + album, lantern = gift.id)
        } else copy(owned = owned + item).wear(item, true)
        return next.copy(goal = goal?.takeUnless { it == item }).post(date, item.title, -item.price)
    }

    fun aim(target: HomeGoal): Homestead = when {
        target is IsleGoal && (!completePage(target.page) || isle(target.page) != null) -> this
        target is HomeItem && target in owned -> this
        target == InviteGoal && crew.size !in 1 until pets.size -> this
        goal == target -> copy(goal = null)
        else -> copy(goal = target)
    }

    fun wear(item: HomeItem, show: Boolean): Homestead {
        if (item !in owned || (item in equipped) == show) return this
        val next = if (show) equipped.filterNot { it.slot == item.slot }.toSet() + item else equipped - item
        return copy(equipped = next)
    }

    // The chime and collars share the same keepsakes. A change of display
    // only moves the original coin and never changes the balance or album.
    fun hangCoin(id: Int, replace: Int? = null): Homestead {
        if (gift(id)?.kind != GiftKind.Coin || id in chimes) return this
        val next = when {
            replace != null && replace in chimes -> chimes.map { if (it == replace) id else it }
            replace == null && chimes.size < CHIME_SLOTS -> chimes + id
            else -> return this
        }
        return copy(chimes = next, crew = crew.map { if (it.pendant == id) it.copy(pendant = 0) else it })
    }

    fun unhangCoin(id: Int) = if (id in chimes) copy(chimes = chimes - id) else this

    fun swapChimes(first: Int, second: Int): Homestead {
        if (first == second || first !in chimes || second !in chimes) return this
        return copy(chimes = chimes.map { when (it) {
            first -> second
            second -> first
            else -> it
        } })
    }

    fun display(id: Int, show: Boolean, species: Int = -1): Homestead {
        val gift = gift(id) ?: return this
        return when (gift.kind) {
            GiftKind.Coin -> {
                if (bond(species) == null) return this
                copy(chimes = if (show) chimes - id else chimes, crew = crew.map {
                    when {
                        it.species == species && show -> it.copy(pendant = id)
                        it.pendant == id && (show || it.species == species) -> it.copy(pendant = 0)
                        else -> it
                    }
                })
            }
            GiftKind.Charm -> if (show || charm == id) copy(charm = if (show) id else 0) else this
            GiftKind.Lantern -> if (show || lantern == id) copy(lantern = if (show) id else 0) else this
        }
    }
}
