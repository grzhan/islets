package dev.goldpulse

private val albumFilters = listOf("全部", "纪念钱", "挂饰", "心愿灯", "展示中", "按年份")

private fun Face.filterAlbum(label: String) {
    v.set("collection" to false, "filter" to label, "homePage" to 0)
}

private fun Face.pickFilter(home: Homestead) {
    pad.choose("筛选纪念物", albumFilters) { i ->
        if (i < albumFilters.lastIndex) filterAlbum(albumFilters[i])
        else {
            val years = home.album.map { it.date.year }.distinct().sortedDescending().map { "${it}年" }
            pad.choose("哪一年的回忆？", years) { filterAlbum(years[it]) }
        }
    }
}

private fun Homestead.filteredAlbum(filter: String): List<Keepsake> = when (filter) {
    "全部" -> album
    "纪念钱" -> album.filter { it.kind == GiftKind.Coin }
    "挂饰" -> album.filter { it.kind == GiftKind.Charm }
    "心愿灯" -> album.filter { it.kind == GiftKind.Lantern }
    "展示中" -> {
        val visible = chimes + crew.map { it.pendant } + listOf(charm, lantern)
        album.filter { it.id in visible }
    }
    else -> {
        val year = filter.removeSuffix("年").toIntOrNull()
        if (year != null) album.filter { it.date.year == year }
        else album.filter { it.title == filter }
    }
}

private fun Face.homeCollection(home: Homestead) {
    val pages = home.album.groupBy { it.motif }
    homeMotifs.forEachIndexed { i, motif ->
        val entries = pages[motif].orEmpty()
        val found = entries.isNotEmpty()
        val x = 20 + i%3*149
        val y = 63 + i/3*75
        box(x,y,141,68,if (found) fade(colors.goldTint,26) else soft,17)
        keepsakeIcon(motif,x+25f,y+33f,found)
        label(motif.title,x+49,y+27,85,16,if (found) ink else muted,650)
        val info = when {
            !found -> motif.source + " ›"
            motif.kind == GiftKind.Coin -> "${entries.size} 枚 · ${entries.maxOf { it.stars }} 星"
            else -> "${entries.size} 件 · 查看"
        }
        label(info,x+49,y+51,85,14,if (found) colors.goldTint else muted)
        action(motif.title,x,y,141,68) {
            if (found) filterAlbum(motif.title)
            else if (motif.kind == GiftKind.Coin) {
                pad.ask("怎样获得${motif.title}？",
                    "在发财树里换成${motif.source}，用它完成本轮第七天浇水，再点「摇钱」。前六天找到的金露会在钱上留下星纹。",
                    "去看树") { pad.goHome(0, visit = pad.id != 109) }
            } else {
                pad.ask("怎样获得${motif.title}？",
                    "家园每累计七个陪伴日就会收到挂饰。第七天先和${motif.source}互动，就能收到这件礼物。还没遇见它时，可以在「换伙伴」里随机邀请新伙伴。",
                    "去看伙伴") { pad.goHome(0, visit = pad.id != 82) }
            }
        }
    }
}

internal fun Face.homeAlbum(home: Homestead) {
    if (v.b("tuning")) {
        tuneChimes(home)
        return
    }
    if (v.b("collection")) {
        homeCollection(home)
        return
    }
    val filter = v.s("filter", "全部")
    val gifts = home.filteredAlbum(filter)
    if (gifts.isEmpty()) {
        homeIcon(HomeItem.Lantern, 240f, 111f, 1.22f)
        if (home.album.isEmpty()) {
            middle("第一件纪念物", 179, 22, ink)
            middle("浇树七天摇下纪念钱，陪伴七天收挂饰", 215, 17, muted)
            btn("看看图鉴", 102, 237, 276, kind=2) { v.set("collection" to true) }
            return
        }
        middle("暂时没有“$filter”的纪念物", 185, 19, ink)
    }
    val page = page(gifts.size, 3, "homePage")
    gifts.asSequence().drop(page*3).take(3).forEachIndexed { i, gift ->
        val holder = home.crew.firstOrNull { it.pendant == gift.id }
        val y = 63 + i*57
        val status = when {
            holder != null -> pets[holder.species] + "佩戴"
            gift.id in home.chimes -> "风铃 ${home.chimes.indexOf(gift.id)+1} · 调音"
            home.lantern == gift.id -> "已点亮"
            home.charm == gift.id -> "已挂上"
            gift.kind == GiftKind.Coin -> "佩戴 / 挂风铃"
            gift.kind == GiftKind.Charm -> "挂上树"
            else -> "点亮"
        }
        val info = when (gift.kind) {
            GiftKind.Charm -> pets[gift.style] + "带回的礼物"
            GiftKind.Coin -> if (gift.stars == 0) "发财树的收获" else "金露星纹 × ${gift.stars}"
            GiftKind.Lantern -> if (gift.portrait == null) gift.title else "小岛合影"
        }
        val title = gift.note.ifEmpty { gift.title }
        box(20, y, 440, 51)
        keepsakeIcon(gift.motif,48f,y+25f)
        label(title,79,y+22,231,18,ink,630)
        label("${gift.date} · $info",79,y+42,237,14,muted)
        label(status,443,y+32,119,16,colors.rising,630,right)
        action(title,20,y,440,51) {
            if (gift.portrait != null) v.set("portrait" to gift.id)
            else pad.present(home,gift,holder?.species)
        }
    }
    if (gifts.size > 3) pager(gifts.size, 3, 20, 237, 174, "homePage")
    else if (filter != "全部") btn("查看全部",20,237,174) { filterAlbum("全部") }
    else middle("点纪念物布置家园",266,15,muted,174,107)
    val collected = home.album.asSequence().filter { it.kind != GiftKind.Lantern }.map { it.motif }.distinct().count()
    btn(if (filter == "全部") "筛选 · ${gifts.size} 件" else "$filter ›",202,237,136,kind=0,size=16) { pickFilter(home) }
    btn("图鉴 $collected/${homeMotifs.size}",346,237,114,kind=2,size=16) { v.set("collection" to true) }
}

private fun Face.tuneChimes(home: Homestead) {
    val first = v.n("selectedBell").takeIf { it in home.chimes }
    val cue = when {
        home.chimes.size < 2 -> "挂上第二枚就可以换顺序了"
        first == null -> "点两枚纪念钱交换位置"
        else -> "再点一枚交换，点原位取消"
    }
    label("我的风铃", 22, 88, 116, 21, ink, 650)
    label(cue, 458, 86, 296, 16, muted, 500, right)
    repeat(Homestead.CHIME_SLOTS) { i ->
        val x = 20 + 112*i
        val cx = x + 52
        val coin = home.chimes.getOrNull(i)?.let(home::gift)
        val active = first != null && coin?.id == first
        box(x, 102, 104, 124, if (active) fade(accent, 38) else soft, 18)
        if (coin == null) {
            middle("空位", 170, 16, muted, 92, cx)
            return@repeat
        }
        val color = if (active) accent else ink
        val motif = potMotifs[coin.style]
        val tone = listOf("Do", "Mi", "Sol", "La")[coin.style]
        middle("第 ${i+1} 枚", 124, 14, if (active) color else muted, 94, cx)
        keepsakeIcon(coin.motif, cx.toFloat(), 151f)
        middle("$motif · $tone", 193, 16, color, 94, cx, 630)
        middle("${coin.stars} 颗星", 215, 14, muted, 94, cx)
        if (home.chimes.size > 1) action("第 ${i+1} 枚 · ${coin.title}", x, 102, 104, 124) {
            if (first == null) v.set("selectedBell" to coin.id)
            else {
                v.set("selectedBell" to null)
                if (first != coin.id && !pad.store.home.save(home, home.swapChimes(first, coin.id))) {
                    pad.toast("风铃已更新，请重新选择")
                }
            }
        }
    }
    btn("选纪念钱", 20, 237, 216) {
        v.set("tuning" to null, "selectedBell" to null)
        filterAlbum("纪念钱")
    }
    if (home.chimes.isNotEmpty()) btn("拨风铃", 244, 237, 216, kind=2) {
        pad.playChimes(pad.store.home.state.chimeNotes())
    }
}

internal fun Pad.present(home: Homestead, gift: Keepsake, wearer: Int? = null) {
    fun set(show: Boolean, species: Int = -1) {
        if (store.home.save(home, home.display(gift.id, show, species))) {
            toast(if (!show) "已收回纪念册" else when (gift.kind) {
                GiftKind.Coin -> "已给${pets[species]}戴上${gift.title}"
                GiftKind.Charm -> "发财树已挂上${gift.title}"
                GiftKind.Lantern -> "心愿灯亮了 · ${gift.note}"
            })
        } else toast("家园已更新，请重新选择")
    }
    val pet = store.record(82)
    if (gift.kind == GiftKind.Coin) {
        val options = home.crew.map { it.species }.filter { pet.petName(it).isNotBlank() && it != wearer }
        val hung = gift.id in home.chimes
        fun move(replace: Int? = null) {
            val next = if (hung) home.unhangCoin(gift.id) else home.hangCoin(gift.id, replace)
            if (store.home.save(home, next)) {
                toast(if (hung) "已收回纪念册" else "已挂上 · 到发财树点「拨风铃」")
            } else toast("家园已更新，请重新选择")
        }
        val choices = buildList {
            addAll(options.map { pet.petName(it) + " · " + pets[it] })
            add(if (hung) "从风铃取下" else "挂上风铃")
            if (hung) add("调整风铃")
            else if (wearer != null) add("取下纪念钱")
        }
        choose(gift.title + " · 放在哪里？", choices) { i ->
            when {
                i < options.size -> set(true, options[i])
                i > options.size && hung -> v.set("tuning" to true, "selectedBell" to null)
                i > options.size -> wearer?.let { set(false, it) }
                hung || home.chimes.size < Homestead.CHIME_SLOTS -> move()
                else -> choose("风铃已满 · 换下哪一枚？", home.chimes.mapIndexed { index,id ->
                    "第 ${index+1} 枚 · ${home.gift(id)?.title}"
                }) { move(home.chimes[it]) }
            }
        }
    } else {
        val show = gift.id != home.charm && gift.id != home.lantern
        val verb = if (!show) "收起" else if (gift.kind == GiftKind.Charm) "挂上树" else "点亮"
        ask(gift.title, gift.note.ifEmpty { "这是${pets[gift.style]}在 ${gift.date} 带回的礼物。" }, verb) { set(show) }
    }
}
