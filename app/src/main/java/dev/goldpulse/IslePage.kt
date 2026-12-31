package dev.goldpulse

private fun Pad.commissionIsle(home: Homestead, page: Int, design: Landmark) {
    val book = store.home
    val price = Homestead.ISLE
    val target = IsleGoal(page)
    if (home.balance < price) {
        val saving = home.goal == target
        val text = if (saving) "取消后，金币和花都保留。" else
            "把第 ${page+1} 页的花岛设为攒币目标？攒够后由你确认建岛，什么时候回来都可以。"
        ask("建岛还差 ${price-home.balance} 金币", text, if (saving) "取消攒币目标" else "设为攒币目标") {
            if (book.save(home,home.aim(target))) goHome() else toast("家园已更新，请重新查看进度")
        }
        return
    }
    ask("花 $price 金币建造${design.title}花岛？",
        "第 ${page+1} 页的 28 朵花都会留在岛上。宠物和树都能望见它，以后改名、换建筑都免费。\n余额 ${home.balance} → ${home.balance-price}",
        "确认建岛") {
        val next = home.buildIsle(localDate(store.wallTime()), page, design)
        if (book.save(home,next)) toast("建好啦！在伙伴和树身旁可以看到它")
        else toast("家园已更新，本次未扣款")
    }
}

internal fun Face.flowerIsle(home: Homestead, page: Int) {
    val flowers = home.pageFlowers(page)
    val built = home.isle(page)
    val design = built?.landmark ?: Landmark.entries.find { it.name == v.s("building") }
        ?: Landmark.entries[page % Landmark.entries.size]
    val title = built?.title ?: design.title + "花岛"
    val active = home.activeIsle == page
    val full = home.completePage(page)
    val price = Homestead.ISLE
    val target = IsleGoal(page)
    val start = page * CareFlower.PAGE
    val beat = v.n("listening",-1) - start
    val styles = flowers.mapIndexed { i, flower -> flower.style(start+i) }
    val paint = flowers.isleColor()
    val sky = home.style(HomeSlot.Sky)
    val props = obj("landmark" to design.code, "paint" to paint, "skyStyle" to sky,
        "blooms" to flowers.size, "playing" to beat, "species" to -1)
    styles.forEachIndexed { i, color -> props.put("flower$i",color) }
    box(20,63,440,164)
    homeIcon(HomeItem.Blossom,240f,145f)
    val rig = "flowers-${design.code}-$paint-$sky-" + styles.joinToString("-")
    scene = SceneCard(ISLAND_SCENE,20,63,440,164,"点亮花岛",props,rig) { _,_-> }
    btn("返回",271,12,80,42,0,16) {
        pad.stopFlowers()
        v.set("islePage" to null,"building" to null)
    }
    val progress = if (full) "第 ${page+1} 页" else "${flowers.size} / 28 朵"
    label("$progress · $title",24,253,310,18,ink,650)
    val hint = when {
        beat in flowers.indices -> "第 ${beat+1} 朵 · ${flowers[beat].title} · ${flowers[beat].date}"
        !full -> "再开 ${28-flowers.size} 朵可建岛，${design.hint}"
        built == null -> "建好后，两张卡片都能看见这座岛"
        else -> "${built.date} · ${design.hint}"
    }
    label(hint,24,278,324,15,muted)
    if (built != null) btn("改岛名",356,235,104,46,0,16) {
        pad.stopFlowers()
        pad.input("给花岛起个名字",title,10) { name ->
            if (name != title && !pad.store.home.save(home,home.decorateIsle(page,name=name)))
                pad.toast("家园已更新，请重新起名")
        }
    } else {
        val saving = home.goal == target
        if (saving && home.balance >= price) btn("取消目标",356,235,104,46,0,16) {
            if (pad.store.home.save(home,home.aim(target))) pad.toast("已取消目标，金币保留")
        } else label(if (saving) "已设目标" else "免费预览",456,264,103,16,colors.goldTint,630,right)
    }
    btn("换建筑",20,293,123,46,0,17) {
        pad.stopFlowers()
        pad.choose(if (built == null) "想预览哪种建筑？" else "免费更换建筑",Landmark.entries.map { it.title }) { i ->
            val chosen = Landmark.entries[i]
            if (built == null) v.set("building" to chosen.name)
            else if (chosen != design && !pad.store.home.save(home,home.decorateIsle(page,landmark=chosen)))
                pad.toast("家园已更新，请重新选择")
        }
    }
    btn(if (beat >= 0) "停止" else "听花曲",151,293,123,46,if (beat >= 0) 1 else 0,17) {
        pad.playFlowers(home.flowers,start)
    }
    val action = when {
        built != null -> if (active) "收起远景" else "设为远景"
        !full -> "建岛条件"
        home.balance >= price -> "建岛 · $price 金币"
        else -> "还差 ${price-home.balance} 金币"
    }
    btn(action,282,293,178,46,2,17) {
        pad.stopFlowers()
        when {
            built != null -> {
                if (pad.store.home.save(home,home.showIsle(page)))
                    pad.toast(if (active) "已收起，随时可以再展示" else "已放到伙伴和树的窗外")
            }
            full -> pad.commissionIsle(home,page,design)
            else -> pad.read("花开满一页，就能建岛",
                "每个照料日留一朵花。满 28 朵，可以花 $price 金币给这一页建一座花岛。每页只付一次，随时可以回来补建。\n\n常用的花盆决定配色。只陪伙伴时，岛会用最常相伴的伙伴色。预览和听花曲都免费。")
        }
    }
}
