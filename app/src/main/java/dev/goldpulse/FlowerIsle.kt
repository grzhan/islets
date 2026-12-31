package dev.goldpulse

import java.time.LocalDate

// A completed flower page can support one permanent island. Ownership is
// tied to the original page, not the currently displayed building or pet.
internal enum class Landmark(val code: Int, val title: String, val hint: String) {
    Mill(1, "风车", "点一下让风车转得更快"),
    Beacon(2, "灯塔", "轻点亮灯，照向远方"),
    Balloon(3, "热气球", "轻点让气球升空"),
    Stars(4, "星象仪", "点一下让行星绕着太阳飞")
}

internal data class IsleGoal(val page: Int) : HomeGoal {
    override val key get() = "Isle/$page"
    override val title get() = "第 ${page+1} 页花岛"
    override val price get() = Homestead.ISLE
}

internal data class FlowerIsle(val page: Int, val date: LocalDate, val landmark: Landmark, val name: String = "") {
    val title get() = name.ifBlank { landmark.title + "花岛" }
}

internal fun Homestead.isle(page: Int) = isles.firstOrNull { it.page == page }
internal fun Homestead.completePage(page: Int) = page in 0 until flowers.size / CareFlower.PAGE
internal fun Homestead.pageFlowers(page: Int): List<CareFlower> {
    if (page < 0 || page > flowers.size / CareFlower.PAGE) return emptyList()
    val start = page * CareFlower.PAGE
    return flowers.subList(start, minOf(start + CareFlower.PAGE, flowers.size))
}

// The most frequently used pot determines the paint. First use resolves
// ties. A pet-only page borrows its colour from the most frequent visitor.
private fun List<CareFlower>.mostUsed(value: (CareFlower) -> Int): Int? =
    map(value).filter { it >= 0 }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

internal fun List<CareFlower>.isleColor(): Int =
    mostUsed { it.pot }?.plus(1) ?: mostUsed { it.species }?.let { listOf(1, 5, 3, 4, 2)[it] } ?: 0

internal fun Homestead.horizon(): Int {
    val built = isle(activeIsle) ?: return 0
    return built.landmark.code + Landmark.entries.size * pageFlowers(built.page).isleColor()
}

internal fun Homestead.buildIsle(date: LocalDate, page: Int, landmark: Landmark): Homestead {
    if (!completePage(page) || isle(page) != null || balance < Homestead.ISLE) return this
    val built = FlowerIsle(page, date, landmark)
    return copy(isles = isles + built, activeIsle = page, goal = goal?.takeUnless { it == IsleGoal(page) })
        .post(date, "建造" + built.title, -Homestead.ISLE)
}

internal fun Homestead.decorateIsle(page: Int, landmark: Landmark? = null, name: String? = null): Homestead {
    val old = isle(page) ?: return this
    val title = name?.trim() ?: old.name
    if (title.length > 10 || (name != null && title.isBlank())) return this
    val next = old.copy(landmark = landmark ?: old.landmark, name = title)
    if (next == old) return this
    return copy(isles = isles.map { if (it.page == page) next else it })
}

internal fun Homestead.showIsle(page: Int) =
    if (isle(page) == null) this else copy(activeIsle = if (activeIsle == page) -1 else page)
