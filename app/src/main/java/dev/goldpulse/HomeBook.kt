package dev.goldpulse

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

internal fun Record.petName(species: Int): String =
    if (n("species") == species) s("name") else sub("pet$species")?.optString("name").orEmpty()

// One book per Workshop, shared by windows and groups, isolated for previews.
// No preferences are written by rendering or by opening the catalog.
internal class HomeBook(private val prefs: SharedPreferences?, private val pet: Record, tree: Record) {
    private var format = 0
    var state by mutableStateOf(load(tree))
        private set

    // Append in chronological order on disk. The UI shows the newest gifts
    // first, but prepending to an on-disk list would shift every older page.
    private fun pages(key: String, count: Int): List<JSONArray> = buildList {
        for (start in 0 until count step HISTORY_PAGE) {
            val raw = prefs?.getString("$key.$start", null) ?: break
            add(runCatching { JSONArray(raw) }.getOrNull() ?: break)
        }
    }

    private fun gifts(data: Record): List<JSONObject> {
        if (format == 1) return data.rows("album")
        if (format == 2) return Record(prefs, "homestead.album").rows("album")
        val pages = pages("homestead.album", data.n("gifts"))
        return buildList {
            for (page in pages.asReversed()) {
                for (i in page.length()-1 downTo 0) page.optJSONObject(i)?.let(::add)
            }
        }
    }

    // Compact chronological triples. Never reconstruct flowers from older
    // saves that lack the original species or pot used on a particular day.
    private fun flowerHistory(count: Int): List<CareFlower> {
        val history = if (format >= 3) pages("homestead.flowers", count) else {
            val raw = prefs?.getString("homestead.flowers", null) ?: return emptyList()
            listOfNotNull(runCatching { JSONArray(raw) }.getOrNull())
        }
        return buildList {
            for (rows in history) for (i in 0 until rows.length()) {
                val row = rows.optJSONArray(i) ?: continue
                val date = runCatching { LocalDate.ofEpochDay(row.getLong(0)) }.getOrNull() ?: continue
                if (lastOrNull()?.let { date <= it.date } == true) continue
                val species = row.optInt(1, -1).takeIf { it in pets.indices } ?: -1
                val pot = row.optInt(2, -1).takeIf { it in potNames.indices } ?: -1
                if (species >= 0 || pot >= 0) add(CareFlower(date, species, pot))
            }
        }
    }

    private fun load(tree: Record): Homestead {
        val data = Record(prefs, "homestead")
        format = data.n("version")
        if (format == 0) {
            // The old default was index zero, without a stored "species" until
            // the user explicitly chose another pet. An untouched preview of
            // Tidebud must not count as a first adoption.
            val selected = pet.n("species", -1)
            val crew = pets.indices.filter {
                it == selected || pet.petName(it).isNotBlank() ||
                    (it == 0 && selected == -1 && pet.n("skin", -1) in 0..3)
            }
            return Homestead(crew = crew.map { CompanionBond(it) }, treeDays = tree.n("growth").coerceIn(0, 6))
        }
        fun items(key: String) = data.strings(key).mapNotNull { name ->
            HomeItem.entries.find { it.name == name && it != HomeItem.Lantern }
        }.toSet()
        val owned = items("owned")
        val ledgerData = if (format >= 2) Record(prefs, "homestead.ledger") else data
        val album = gifts(data).mapNotNull {
            val kind = GiftKind.entries.find { k -> k.name == it.optString("kind") } ?: return@mapNotNull null
            val style = when (kind) {
                GiftKind.Coin -> it.optInt("style").coerceIn(potMotifs.indices)
                GiftKind.Charm -> it.optInt("style").coerceIn(pets.indices)
                GiftKind.Lantern -> 0
            }
            val portrait = if (kind == GiftKind.Lantern) it.optJSONObject("portrait")?.readPortrait() else null
            Keepsake(it.optInt("id"), dateOf(it.optString("date")) ?: return@mapNotNull null,
                kind, style, it.optString("note"), it.optInt("stars").coerceIn(0,6), portrait)
        }
        val flowers = flowerHistory(data.n("days"))
        val fullPages = flowers.size / CareFlower.PAGE
        val isles = Record(prefs, "homestead.isles").rows().mapNotNull { row ->
            val page = row.optInt("page", -1).takeIf { it in 0 until fullPages } ?: return@mapNotNull null
            val building = Landmark.entries.find { it.name == row.optString("landmark") } ?: return@mapNotNull null
            FlowerIsle(page, dateOf(row.optString("date")) ?: return@mapNotNull null, building,
                row.optString("name").take(10))
        }.distinctBy { it.page }
        val target = data.s("goal")
        val goal = when {
            target == InviteGoal.key && data.count("crew") in 1 until pets.size -> InviteGoal
            target.startsWith("Isle/") -> target.substringAfter('/').toIntOrNull()
                ?.takeIf { page -> page in 0 until fullPages && isles.none { it.page == page } }?.let(::IsleGoal)
            else -> HomeItem.entries.find { it.key == target && it !in owned }
        }
        val home = Homestead(
            balance = data.n("balance").coerceAtLeast(0),
            ledger = ledgerData.rows("ledger").mapNotNull {
                CoinEntry(dateOf(it.optString("date")) ?: return@mapNotNull null,
                    it.optString("label"), it.optInt("change"), it.optInt("after"))
            },
            crew = data.rows("crew").mapNotNull {
                val species = it.optInt("species", -1)
                if (species !in pets.indices) return@mapNotNull null
                val memory = it.optJSONArray("memories")
                val memories = List(minOf(3, memory?.length() ?: 0)) { i ->
                    PetGreeting.entries.find { entry -> entry.name == memory?.optString(i) }
                }.filterNotNull()
                CompanionBond(species, it.optInt("days"), dateOf(it.optString("last")),
                    it.optInt("side"), it.optInt("pendant"), memories)
            }.distinctBy { it.species },
            petDays = data.n("petDays"), treeDays = data.n("treeDays"),
            watered = dateOf(data.s("watered")), focused = dateOf(data.s("focused")),
            fruit = data.b("fruit"), ripe = data.rows("ripe").map {
                Harvest(it.optInt("motif").coerceIn(potMotifs.indices), it.optInt("stars").coerceIn(0,6))
            },
            dewDay = dateOf(data.s("dewDay")), stars = data.n("stars").coerceIn(0,6),
            owned = owned, equipped = items("equipped").intersect(owned),
            goal = goal, isles = isles,
            activeIsle = data.n("activeIsle", -1).takeIf { page -> isles.any { it.page == page } } ?: -1,
            album = album, flowers = flowers, charm = data.n("charm"), lantern = data.n("lantern")
        )
        return home.copy(chimes = data.strings("chimes").mapNotNull { it.toIntOrNull() }.distinct().filter { id ->
            home.gift(id)?.kind == GiftKind.Coin && home.crew.none { it.pendant == id }
        }.take(Homestead.CHIME_SLOTS))
    }

    // UI callbacks run on the main thread. Never apply a stale confirmation
    // to a newer state, including after a purchase in the other card.
    fun save(before: Homestead, next: Homestead,
             updateCard: ((SharedPreferences.Editor?) -> Unit)? = null): Boolean {
        if (before !== state) return false
        // Repeated care still changes the widget (e.g. soil moisture) even
        // when there are no more daily coins. A stale action changes neither.
        val changed = before != next
        if (!changed && updateCard == null) return false
        val editor = prefs?.edit()
        if (editor != null && changed) persist(editor, before, next)
        updateCard?.invoke(editor)
        if (changed) state = next
        editor?.apply()
        return changed
    }

    private inline fun <T> SharedPreferences.Editor.savePages(
        key: String, old: List<T>, rows: List<T>, encode: (T) -> Any
    ) {
        for (start in 0 until maxOf(old.size, rows.size) step HISTORY_PAGE) {
            if (start >= rows.size) {
                remove("$key.$start")
                continue
            }
            val end = minOf(start + HISTORY_PAGE, rows.size)
            if (format >= 3 && end == minOf(start + HISTORY_PAGE, old.size) &&
                old.subList(start, end) == rows.subList(start, end)) continue
            val page = JSONArray()
            for (i in start until end) page.put(encode(rows[i]))
            putString("$key.$start", page.toString())
        }
        if (format < 3) remove(key)
    }

    // A toy moves far more often than a gift arrives. Avoid parsing and
    // re-encoding years of keepsakes on every tap. One editor publishes all
    // affected sections together, including the upgrade from a single record.
    private fun persist(editor: SharedPreferences.Editor, before: Homestead, next: Homestead) {
        val data = obj(
            "version" to 3, "balance" to next.balance,
            "gifts" to next.album.size, "days" to next.flowers.size,
            "crew" to JSONArray(next.crew.map {
                obj("species" to it.species, "days" to it.days, "last" to it.last?.toString(),
                    "side" to it.side, "pendant" to it.pendant,
                    "memories" to JSONArray(it.memories.map { entry -> entry.name }))
            }),
            "petDays" to next.petDays, "treeDays" to next.treeDays,
            "watered" to next.watered?.toString(), "focused" to next.focused?.toString(),
            "fruit" to next.fruit,
            "ripe" to JSONArray(next.ripe.map { obj("motif" to it.motif, "stars" to it.stars) }),
            "dewDay" to next.dewDay?.toString(), "stars" to next.stars,
            "owned" to JSONArray(next.owned.map { it.name }), "equipped" to JSONArray(next.equipped.map { it.name }),
            "goal" to next.goal?.key, "activeIsle" to next.activeIsle,
            "chimes" to JSONArray(next.chimes), "charm" to next.charm, "lantern" to next.lantern
        )
        editor.putString("homestead", data.toString())
        if (before.isles !== next.isles) {
            val rows = JSONArray(next.isles.map {
                obj("page" to it.page, "date" to it.date.toString(), "landmark" to it.landmark.name, "name" to it.name)
            })
            editor.putString("homestead.isles", obj("rows" to rows).toString())
        }
        if (format < 3 || before.flowers !== next.flowers) {
            editor.savePages("homestead.flowers", before.flowers, next.flowers) {
                JSONArray().put(it.date.toEpochDay()).put(it.species).put(it.pot)
            }
        }
        if (format < 3 || before.ledger !== next.ledger) {
            val ledger = JSONArray(next.ledger.map {
                obj("date" to it.date.toString(), "label" to it.label, "change" to it.change, "after" to it.after)
            })
            editor.putString("homestead.ledger", obj("ledger" to ledger).toString())
        }
        if (format < 3 || before.album !== next.album) {
            editor.savePages("homestead.album", before.album.asReversed(), next.album.asReversed()) {
                obj("id" to it.id, "date" to it.date.toString(), "kind" to it.kind.name,
                    "style" to it.style, "note" to it.note, "stars" to it.stars,
                    "portrait" to it.portrait?.record())
            }
        }
        format = 3
    }

    val unnamed get() = state.crew.firstOrNull { pet.petName(it.species).isBlank() }?.species

    fun invite(before: Homestead, date: LocalDate): Int? {
        if (before !== state || unnamed != null) return null
        val next = before.invite(date, before.crew.size)
        if (next === before) return null
        val species = next.crew.last().species
        return if (save(before, next) { pet.switchPet(species, it) }) species else null
    }
}

private const val HISTORY_PAGE = 32
