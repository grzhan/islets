package dev.goldpulse

private const val TODAY = 1
private const val SHOP = 2
private const val ALBUM = 3
private const val FLOWERS = 4
private const val LEDGER = 5
private val homeTabs = listOf("今日", "商店", "纪念册", "花历", "收支")

internal fun Pad.goHome(page: Int = TODAY, visit: Boolean = false) {
    hatch = null
    stopFlowers()
    notice = ""
    v.set("home" to page, "homeVisit" to visit, "product" to null, "homePage" to 0,
        "enlarged" to false, "selectPet" to false, "seek" to null, "talents" to null, "palm" to null,
        "collection" to null, "filter" to null, "portrait" to null, "flower" to null,
        "tuning" to null, "selectedBell" to null, "islePage" to null, "building" to null)
}

internal fun Pad.visitIsle(page: Int) {
    goHome(FLOWERS)
    val end = minOf(store.home.state.flowers.lastIndex, (page+1)*CareFlower.PAGE-1)
    v.set("islePage" to page, "flower" to end)
}

internal fun Pad.showProduct(item: HomeItem) {
    goHome(SHOP)
    v.set("product" to item.name, "homePage" to item.ordinal/4)
}

internal fun Face.homeShortcut(open: Boolean) {
    val balance = pad.store.home.state.balance
    val gold = colors.goldTint
    box(150, 12, 112, 42, fade(gold, if (colors.dark) 38 else 30), 21)
    homeCoin(169f, 33f, 11f)
    middle(if (open) "$balance 金币" else "家园 $balance", 39, 16, gold, 73, 219, 660)
    action(if (open) "金币收支" else "浮岛家园", 150, 12, 112, 42) { pad.goHome(if (open) LEDGER else TODAY) }
}

internal fun Face.homePage() {
    val page = v.n("home")
    val home = pad.store.home.state
    val island = v.n("islePage", -1)
    if (page == FLOWERS && island >= 0 && home.pageFlowers(island).isNotEmpty()) {
        flowerIsle(home, island)
        return
    }
    val shot = v.n("portrait", -1)
    if (shot == 0 || (shot > 0 && home.gift(shot)?.portrait != null)) {
        islandPortrait(home, home.gift(shot))
        return
    }
    btn("返回", 271, 12, 80, 42, 0, 16) {
        when {
            page == ALBUM && v.b("tuning") -> v.set("tuning" to null, "selectedBell" to null)
            page == ALBUM && v.b("collection") -> v.set("collection" to false)
            else -> pad.goHome(0)
        }
    }
    when (page) {
        TODAY -> homeToday(home)
        SHOP -> {
            val product = HomeItem.entries.find { it.name == v.s("product") }
            if (product == null) homeShop(home) else homeProduct(home, product)
        }
        ALBUM -> homeAlbum(home)
        FLOWERS -> flowerBook(home)
        LEDGER -> homeLedger(home)
    }
    homeTabs.forEachIndexed { i, title ->
        btn(title, 20+i*90, 293, 80, 46, if (page == i+1) 1 else 0) { pad.goHome(i+1) }
        if (i+1 == FLOWERS && page != FLOWERS && home.flowers.lastOrNull()?.date == today) {
            val flower = home.flowers.last()
            careFlower(flower, home.flowers.lastIndex, 361f, 300f, .59f)
        }
    }
}

private fun Pad.homeRules() = read("家园金币从哪里来？", """
    每天先陪伙伴或浇树，得 ${Homestead.FIRST} 金币。两边都照料再得 ${Homestead.TOGETHER} 金币和一颗金果，果盘只留一颗。
    照料一天开一朵花。花历每 28 个照料日翻一页，点花看当天陪的是谁、用了哪只花盆。点「听花曲」听这一页的伙伴和树合奏。
    每页花开满后，可花 ${Homestead.ISLE} 金币建一座花岛。建好后可以改名、换建筑，放到伙伴和树的窗外。往期也能建岛。
    在「今日」点「小岛合影」，转动小岛，轻点伙伴和树互送爱心。写一盏心愿灯，就能在纪念册重看当时的布置。
    每满七个陪伴日，伙伴带回挂饰和 ${Homestead.WEEK} 金币。换伙伴不会多领金币。
    每只伙伴和你相伴 3、7、14、28 天，会依次学会挥手、击掌、送心和流星雨。点相伴天数就能一起玩。
    每浇七天可摇钱，得纪念钱和 ${Homestead.WEEK} 金币。漏掉的收获会留在树上。
    纪念钱能送给伙伴，也能挂在树旁做风铃，最多四枚。花盆纹样决定音高，星纹越多余音越长。点已挂的纪念钱能调顺序，点小岛合影里的风铃能听当时的声音。
    前六天浇水后可以找金露。每找到一滴，纪念钱就多一颗星。跳过不影响金币。
    番茄钟每天累计完成 ${Homestead.MINUTES} 分钟，得 ${Homestead.FOCUS} 金币。所有进度都不要求连续。
    在商店试用装饰，也可以设一个攒币目标。到电子宠物点名字，可以花 ${Homestead.INVITE} 金币随机邀请新伙伴。
""".trimIndent())

private fun Face.homeToday(home: Homestead) {
    val pet = pad.store.record(82)
    val tree = pad.store.record(109)
    val species = pet.n("species").coerceIn(pets.indices)
    val p = home.visited == today
    val t = home.watered == today
    val name = pet.s("name").ifBlank { if (home.crew.isEmpty()) "等待相遇" else pets[species] }
    fun progress(x: Int, title: String, count: Int, done: Boolean, isTree: Boolean) {
        box(x, 63, 216, 117, soft, 20)
        if (isTree || home.crew.isNotEmpty()) {
            sceneImage(pad.app, if (isTree) 109 else 82, if (isTree) tree.n("pot") else species,
                x+9, 72, 70, 65, 15)
        } else {
            box(x+9, 72, 70, 65, colors.tone("D0E6F8","2E5266"), 15)
            middle("?", 117, 34, colors.blueInk, 64, x+44)
        }
        label(title, x+88, 96, 101, 18, ink, 660)
        arrow(x+199f,90f,1,muted)
        val status = when {
            isTree && home.ripe.isNotEmpty() -> "可摇钱 × ${home.ripe.size}"
            done && !isTree && home.bond(species)?.last != today -> "今日已领金币"
            done -> if (isTree) "今天浇过了" else "今天见过了"
            isTree -> "去浇水"
            home.crew.isEmpty() -> "去领养"
            else -> "去陪伴"
        }
        label(status, x+88, 124, 116, 15, if (done) colors.rising else colors.warmInk)
        val left = 7 - count%7
        for (i in 0..6) box(x+13+i*12, 153, 9, 7, if (i<count%7) colors.rising else colors.divider, 4)
        val countdown = when {
            isTree && home.ripe.isNotEmpty() -> "下枚还差${left}天"
            isTree -> "再${left}天摇钱"
            else -> "再${left}天收礼"
        }
        label(countdown, x+100, 162, 107, 14, muted)
        action(if (isTree) "去浇水" else "去看伙伴", x, 63, 216, 117) {
            pad.goHome(0, visit = isTree != (pad.id == 109))
        }
    }
    progress(20, name, home.petDays, p, false)
    progress(244, "发财树", home.treeDays, t, true)
    val tip = when {
        p && t && home.fruit -> "发财树送来了金果，去喂给伙伴吧"
        p && t -> "今天的金果已吃完，明天再见"
        p -> "再浇一次树，领金果和 4 金币"
        t -> "再陪陪伙伴，领金果和 4 金币"
        else -> "今天先陪伙伴或浇树，得 12 金币"
    }
    label(tip, 24, 211, 312, 17, ink, 630)
    btn("小岛合影", 348, 183, 112, 43, 0, 16) { v.set("portrait" to 0) }
    val goal = home.goal
    if (goal != null) {
        val left = goal.price - home.balance
        val status = if (left > 0) "还差 $left 金币" else "已攒够，去看看"
        label("目标 · ${goal.title}    $status ›", 24, 246, 308, 16, colors.goldTint, 640)
        progressBar(24, 259, 300, home.balance.toDouble()/goal.price, colors.goldTint, 8)
        action("查看攒币目标",20,225,316,53) {
            when (goal) {
                is HomeItem -> pad.showProduct(goal)
                is IsleGoal -> pad.visitIsle(goal.page)
                InviteGoal -> {
                    pad.goHome(0, visit = pad.id == 109)
                    v.set("selectPet" to true)
                }
            }
        }
    } else label(if (home.focused == today) "番茄专注已获 4 金币" else "今天专注满 15 分钟可得 4 金币",
        24, 254, 306, 16, muted)
    btn("玩法说明", 348, 226, 112, 47, 2, 16) { pad.homeRules() }
}

private fun Face.homeShop(home: Homestead) {
    val items = HomeItem.entries
    val page = page(items.size, 4, "homePage")
    items.drop(page*4).take(4).forEachIndexed { i, item ->
        val x = 20 + i%2*224
        val y = 63 + i/2*87
        box(x, y, 216, 79, soft, 19)
        homeIcon(item, x+40f, y+39f)
        label(item.title, x+82, y+32, 124, 18, ink, 660)
        val status = when (item) {
            in home.equipped -> "使用中"
            in home.owned -> "已拥有"
            home.goal -> "目标 · ${item.price} 金币"
            HomeItem.Lantern -> "${item.price} 金币 / 盏"
            else -> "${item.price} 金币"
        }
        label(status, x+82, y+59, 122, 16, if (item in home.owned) colors.rising else colors.goldTint)
        action(item.title, x, y, 216, 79) { v.set("product" to item.name) }
    }
    pager(items.size, 4, 20, 237, 174, "homePage")
    label("点商品试用 · 已购可换装", 454, 266, 249, 16, muted, 550, right)
}

// Use a standalone SceneCard so a shop preview cannot water a tree, feed a pet
// or write to the collection. Only numbers and booleans cross into WebView.
private fun Face.tryItem(home: Homestead, item: HomeItem) {
    if (item == HomeItem.Lantern) {
        islandView(pad.store.portrait(home), 203, 162)
        return
    }
    // A tree-only player can browse or buy before hatching. The default
    // value of w82.species is not an adoption result.
    if (home.crew.isEmpty()) {
        when (item.slot) {
            HomeSlot.Toy -> {
                clip(20f, 63f, 203f, 162f, 20f)
                g.translate(-138f, 0f)
                hatchArt()
                g.restore()
                homeIcon(item, 182f, 183f)
                return
            }
            HomeSlot.Sky -> {
                islandView(pad.store.portrait(home).copy(sky = item.style), 203, 162, home.lantern != 0)
                return
            }
            else -> Unit
        }
    }
    val tree = item.slot == HomeSlot.Garden || (id == 109 && item.slot != HomeSlot.Toy)
    val widget = if (tree) 109 else 82
    val data = pad.store.record(widget)
    val variant = if (tree) data.n("pot").coerceIn(0,3) else data.n("species").coerceIn(pets.indices)
    val props = if (tree) obj("pot" to variant, "growth" to data.n("growth"), "water" to 90)
        else obj("species" to variant, "skin" to data.n("skin", coat[variant]), "hat" to data.n("hat"))
    home.sceneProps(props, variant, item)
    sceneImage(pad.app, widget, variant, 20, 63, 203, 162)
    scene = SceneCard(widget, 20, 63, 203, 162, "试用", props, "preview-$widget-$variant-${item.name}") { _, _ -> }
}

internal fun Homestead.sceneProps(props: org.json.JSONObject, species: Int, preview: HomeItem? = null) {
    fun styleFor(slot: HomeSlot) = if (preview?.slot == slot) preview.style else style(slot)
    val pet = bond(species)
    props.put("skyStyle", styleFor(HomeSlot.Sky))
        .put("horizon", horizon())
        .put("toy", styleFor(HomeSlot.Toy))
        .put("gardenStyle", styleFor(HomeSlot.Garden))
        .put("lantern", lantern > 0 || preview == HomeItem.Lantern)
        .put("side", pet?.side ?: 0)
        .put("pendant", gift(pet?.pendant ?: 0)?.style?.plus(1) ?: 0)
        .put("stars", gift(pet?.pendant ?: 0)?.stars ?: 0)
        .put("charm", gift(charm)?.style?.plus(1) ?: 0)
    if (props.has("pot")) repeat(Homestead.CHIME_SLOTS) { i ->
        val bell = chimes.getOrNull(i)?.let(::gift)
        props.put("bell$i", bell?.style?.plus(1) ?: 0)
    }
}

private fun Face.homeProduct(home: Homestead, item: HomeItem) {
    tryItem(home, item)
    val later = item.slot == HomeSlot.Toy && home.crew.isEmpty()
    label(item.slot.title + if (later) " · 领养后可玩" else " · 试用", 240, 84, 217, 15, muted)
    label(item.title, 240, 115, 215, 23, ink, 680)
    lines(item.detail, 142, 218, 16, 3, 240, muted, 21)
    val owned = item in home.owned
    val active = item in home.equipped
    val shortfall = item.price - home.balance
    val cost = when {
        owned -> "已拥有 · 免费切换"
        shortfall > 0 -> "${item.price} 金币 · 还差 $shortfall"
        else -> "${item.price} 金币 · 购后余 ${home.balance-item.price}"
    }
    label(cost, 240, 217, 216, 16, colors.goldTint, 620)
    val reached = home.goal == item && shortfall <= 0
    btn("回商店", 20, 237, if (reached) 106 else 151) { v.set("product" to null) }
    if (reached) btn("取消攒币目标", 134, 237, 146) {
        if (pad.store.home.save(home, home.aim(item))) pad.goHome(TODAY)
    }
    val title = when {
        active -> "收起"
        owned -> "使用"
        shortfall > 0 -> if (home.goal == item) "取消攒币目标" else "设为攒币目标"
        item == HomeItem.Lantern -> "写心愿"
        else -> "购买并使用"
    }
    val x = if (reached) 288 else 179
    btn(title, x, 237, 460-x, kind=2) {
        when {
            owned -> {
                if (pad.store.home.save(home, home.wear(item, !active))) {
                    pad.goHome(0)
                    pad.toast(if (active) "已收起${item.title}" else "已使用${item.title}")
                }
            }
            shortfall > 0 -> {
                if (pad.store.home.save(home, home.aim(item))) pad.goHome(TODAY)
            }
            item == HomeItem.Lantern -> pad.writeWish(pad.store.portrait(home))
            else -> pad.confirmPurchase(item)
        }
    }
}

internal fun Pad.writeWish(view: IslandPortrait) {
    input("为这盏灯写一句话", limit=24) { note -> confirmPurchase(HomeItem.Lantern, note, view) }
}

private fun Pad.confirmPurchase(item: HomeItem, note: String = "", portrait: IslandPortrait? = null) {
    val book = store.home
    val before = book.state
    if (item in before.owned || before.balance < item.price) {
        toast("家园已更新，请查看商店")
        return
    }
    val where = when (item.slot) {
        HomeSlot.Toy -> "购买后五位伙伴都能玩。"
        HomeSlot.Garden -> "购买后会布置在发财树下。"
        HomeSlot.Sky -> "电子宠物与发财树将同时换上新主题。"
        HomeSlot.Wish -> "「$note」\n在纪念册留一张小岛合影，随时重看。"
    }
    ask("花 ${item.price} 金币购买${item.title}？", "$where\n余额 ${before.balance} → ${before.balance-item.price}", "确认购买") {
        if (book.save(before, before.buy(localDate(store.wallTime()), item, note, portrait))) {
            goHome(0)
            toast(when (item.slot) {
                HomeSlot.Toy -> "已放入电子宠物 · ${item.title}"
                HomeSlot.Garden -> "已布置在发财树下 · ${item.title}"
                HomeSlot.Wish -> "心愿灯已点亮，去纪念册看合影吧"
                else -> "家园已换上${item.title}"
            })
        } else toast("家园已更新，本次未扣款")
    }
}

private fun Face.homeLedger(home: Homestead) {
    if (home.ledger.isEmpty()) {
        homeCoin(240f, 114f, 36f)
        middle("从第一笔金币开始", 190, 22)
        middle("陪伙伴玩或浇一次树，就有 12 金币", 226, 16, muted)
        return
    }
    val page = page(home.ledger.size, 4, "homePage")
    home.ledger.drop(page*4).take(4).forEachIndexed { i, entry ->
        val y = 62 + 43*i
        box(20, y, 440, 39, soft, 14)
        label(entry.date.toString().takeLast(5), 33, y+25, 64, 15, muted)
        label(entry.label, 100, y+25, 166, 16, ink, 600)
        val plus = entry.change > 0
        label(if (plus) "+${entry.change}" else entry.change.toString(), 336, y+25, 65, 17,
            if (plus) colors.rising else colors.warmInk, 670, right)
        label("余 ${entry.after}", 446, y+25, 105, 15, muted, 520, right)
    }
    pager(home.ledger.size, 4, 20, 237, 174, "homePage")
    label("最近 ${Homestead.HISTORY} 笔 · 本机保存", 454, 266, 248, 15, muted, 550, right)
}
