package dev.goldpulse

import org.json.JSONObject

// Internal view of an existing home, never a separate widget in the catalog.
internal const val ISLAND_SCENE = 8200

internal fun Workshop.portrait(home: Homestead): IslandPortrait {
    val pet = record(82)
    val tree = record(109)
    val species = pet.n("species").takeIf { home.bond(it) != null } ?: -1
    val name = if (species < 0) "" else pet.s("name").ifBlank { pets[species] }
    val props = obj(
        "name" to name, "petDays" to (home.bond(species)?.days ?: 0), "treeDays" to home.treeDays,
        "species" to species, "skin" to pet.n("skin", coat.getOrNull(species) ?: 0),
        "hat" to pet.n("hat"), "pot" to tree.n("pot"), "growth" to tree.n("growth")
    )
    home.sceneProps(props, species)
    return props.readPortrait().copy(flowers = home.flowerBorder(),
        bellStars = home.chimes.map { home.gift(it)?.stars ?: 0 })
}

internal fun JSONObject.readPortrait(): IslandPortrait {
    fun small(key: String, max: Int) = optInt(key).coerceIn(0, max)
    val species = optInt("species", -1).takeIf { it in pets.indices } ?: -1
    val bells = List(Homestead.CHIME_SLOTS) { small("bell$it", potMotifs.size) }.takeWhile { it > 0 }
    val stars = optString("bellStars")
    val bellStars = List(bells.size) { i -> stars.getOrNull(i)?.digitToIntOrNull(7) ?: 0 }
    val flowers = if (has("border")) optString("border").take(CareFlower.PAGE)
        .mapNotNull { it.digitToIntOrNull(16) }.filter { it in 1..12 }
        else List(small("blooms", CareFlower.PAGE)) { small("flower$it", 12) }.filter { it > 0 }
    return IslandPortrait(
        if (species < 0) "" else optString("name").ifBlank { pets[species] },
        optInt("petDays").coerceAtLeast(0), optInt("treeDays").coerceAtLeast(0),
        species, small("skin", 3), small("hat", 4), small("pot", potNames.lastIndex), small("growth", 6),
        small("skyStyle", 3), small("gardenStyle", 2), small("toy", 2), optInt("side").coerceIn(-1, 1),
        small("pendant", potMotifs.size), small("stars", 6), small("charm", petGifts.size), bells, flowers, bellStars,
        small("horizon", Landmark.entries.size * 6)
    )
}

// Only explicitly listed numbers and flags ever reach the WebView. The name
// and the wish are drawn by Face, including when replaying an old portrait.
private fun IslandPortrait.renderProps() = obj(
    "species" to species, "skin" to skin, "hat" to hat, "pot" to pot, "growth" to growth,
    "skyStyle" to sky, "gardenStyle" to garden, "toy" to toy, "side" to side,
    "pendant" to pendant, "stars" to stars, "charm" to charm, "horizon" to horizon
).apply {
    repeat(Homestead.CHIME_SLOTS) { i -> put("bell$i", bells.getOrNull(i) ?: 0) }
}

// Each saved bloom has 12 possible colours/shapes. One hex digit preserves
// even a same-day photo taken before a pink or blue flower turns gold.
private val IslandPortrait.border get() = buildString {
    for (flower in flowers) append(flower.digitToChar(16))
}

internal fun IslandPortrait.record(): JSONObject = renderProps()
    .put("name", name).put("petDays", petDays).put("treeDays", treeDays).put("border", border)
    .apply { if (bellStars.isNotEmpty()) put("bellStars", bellStars.joinToString("")) }

internal fun Face.islandView(view: IslandPortrait, width: Int, height: Int, lamp: Boolean = true) {
    box(20, 63, width, height, soft, 20)
    homeIcon(HomeItem.Lantern, 20f + width/2f, 63f + height/2f)
    val props = view.renderProps().put("water", 90).put("lantern", lamp).put("chime", v.l("chime"))
    props.put("blooms", view.flowers.size)
    view.flowers.forEachIndexed { i, style -> props.put("flower$i", style) }
    val rig = "island-${view.species}-${view.skin}-${view.hat}-${view.sky}-${view.border}"
    scene = SceneCard(ISLAND_SCENE, 20, 63, width, height, "互送爱心", props, rig,
        pick = { bell -> if (bell) pad.playChimes(view.chimeNotes()) }) { _, _ -> }
}

internal fun Face.islandPortrait(home: Homestead, gift: Keepsake?) {
    val view = gift?.portrait ?: pad.store.portrait(home)
    btn("返回", 271, 12, 80, 42, 0, 16) { v.set("portrait" to null) }
    islandView(view, 440, 210, gift != null || home.lantern != 0)
    val company = if (view.species < 0) "浇树 ${view.treeDays} 天" else "${view.name} · 相伴 ${view.petDays} 天"
    if (gift == null) {
        label(company, 24, 302, 258, 18, ink, 650)
        label(if (view.bells.isEmpty()) "拖动转岛，轻点互送爱心" else "拖动转岛，轻点送心或拨风铃", 24, 330, 255, 15, muted)
        val item = HomeItem.Lantern
        btn("留影 · ${item.price} 金币", 293, 289, 167, 49, 1, 16) {
            if (home.balance < item.price) pad.showProduct(item) else pad.writeWish(view)
        }
    } else {
        label("${gift.date} · $company", 24, 299, 304, 15, muted)
        label(gift.note, 24, 330, 303, 18, ink, 640)
        val verb = if (gift.id == home.lantern) "收起心愿灯" else "点亮心愿灯"
        btn(verb, 336, 289, 124, 49, 2, 16) { pad.present(home, gift) }
        action("查看心愿", 20, 279, 307, 63) {
            val details = if (view.species < 0) company else "$company · 浇树 ${view.treeDays} 天"
            pad.read("${gift.date} · 小岛合影", "${gift.note}\n$details")
        }
    }
}
