package dev.goldpulse

// Each page spans 28 active days, not a calendar month. A week off never
// creates empty slots. The selected date stays put when another window plays.
internal fun Face.flowerBook(home: Homestead) {
    val days = home.flowers
    if (days.isEmpty()) {
        val sample = listOf(CareFlower(today, 0), CareFlower(today, 0, 1), CareFlower(today, pot = 1))
        sample.forEachIndexed { i, flower -> careFlower(flower, i, 178f + 62*i, 110f, if (i == 1) 2f else 1.44f) }
        middle("第一朵花会是什么颜色？", 171, 21, ink, 425)
        middle("陪伙伴开粉花，浇树开蓝花，两边都照料变金花", 201, 16, muted)
        btn("去照料", 102, 234, 276, kind = 2) { pad.goHome() }
        return
    }
    val playing = v.n("listening", -1)
    val selected = if (playing in days.indices) playing else v.n("flower", days.lastIndex).coerceIn(days.indices)
    val flower = days[selected]
    val cap = CareFlower.PAGE
    val page = selected / cap
    val pages = days.lastIndex / cap + 1
    val start = page * cap
    val count = minOf(cap, days.size - start)
    box(20, 63, 280, 168, soft, 19)
    repeat(cap) { slot ->
        val index = start + slot
        val x = 20 + slot%7 * 40
        val y = 63 + slot/7 * 42
        val entry = days.getOrNull(index)
        val cx = x+20f
        val cy = y+21f
        if (entry == null) {
            dot(cx, cy, 4f, colors.divider)
            return@repeat
        }
        if (index == selected) {
            dot(cx, cy, 18.4f, fade(accent, 28))
            dot(cx, cy, 18.4f, accent, 1.5f)
        }
        careFlower(entry, index, cx, cy, if (playing == index) 1.17f else 1f)
        action("第${index+1}朵 · ${entry.date}", x, y, 40, 42) {
            pad.stopFlowers()
            v.set("flower" to index)
        }
    }
    fun openPage(target: Int) {
        pad.stopFlowers()
        val end = (Math.floorMod(target, pages)+1) * cap - 1
        v.set("flower" to minOf(days.lastIndex, end))
    }
    if (pages > 1) {
        btn("上一页", 20, 238, 61, 44, 0, 15) { openPage(page-1) }
        btn("下一页", 183, 238, 61, 44, 0, 15) { openPage(page+1) }
        btn("第 ${page+1} / $pages 页", 86, 238, 92, 44, 0, 15) {
            pad.stopFlowers()
            pad.choose("翻到哪一页？", List(pages) { i ->
                val number = pages-i
                "第 $number 页 · " + days[(number-1)*cap].date
            }) { openPage(pages-1-it) }
        }
    } else {
        middle(if (count == cap) "第一页开满啦" else "$count 朵 · 再开 ${cap-count} 朵可建岛",
            265, 16, muted, 220, 132)
    }
    box(308, 63, 152, 164, soft, 18)
    middle(flower.date.toString(), 88, 15, muted, 142, 384)
    careFlower(flower, selected, 384f, 121f, 1.53f)
    middle("第 ${selected+1} 朵 · ${flower.title}", 164, 16, ink, 141, 384, 660)
    val pet = pets.getOrNull(flower.species)
    val pot = potNames.getOrNull(flower.pot)
    middle(pet?.let { "陪了$it" } ?: "给树浇了水", 189, 15, muted, 142, 384)
    middle(pot?.let { "$it 盆" } ?: "一起度过的一天", 212, 15, muted, 142, 384)
    btn(if (playing >= 0) "停止" else "听花曲", 252, 238, 88, 44, if (playing >= 0) 1 else 0, 16) {
        pad.playFlowers(days, start)
    }
    val destination = when {
        home.isle(page) != null -> "去花岛"
        count == cap -> "建花岛"
        else -> "花岛预览"
    }
    btn(destination, 348, 238, 112, 44, 2, 16) { pad.visitIsle(page) }
}
