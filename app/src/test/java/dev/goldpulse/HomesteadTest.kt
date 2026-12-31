package dev.goldpulse

import java.time.LocalDate
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class HomesteadTest {
    private val day = LocalDate.of(2028, 2, 28)
    private val start = Homestead(crew = listOf(CompanionBond(2)))

    @Test fun firstHatchIsFreeRandomAndSticky() {
        val all = (1..250).map { seed ->
            val home = Homestead().invite(day, 0, Random(seed))
            assertEquals(0, home.balance)
            assertTrue(home.ledger.isEmpty())
            assertSame(home, home.invite(day, 0))
            assertSame(home, home.invite(day, 1))
            home.crew.single().species
        }
        assertEquals(pets.indices.toSet(), all.toSet())
    }

    @Test fun paidInvitationsCannotRepeatOrChargeTwice() {
        var home = start.copy(balance = 4 * Homestead.INVITE + 13)
        repeat(4) {
            val before = home
            home = home.invite(day, before.crew.size)
            assertSame(home, home.invite(day, before.crew.size))
            assertEquals(Homestead.INVITE, before.balance - home.balance)
        }
        assertEquals(pets.indices.toSet(), home.crew.map { it.species }.toSet())
        assertEquals(13, home.balance)
        home = home.copy(balance = 900)
        assertSame(home, home.invite(day, 5))
    }

    @Test fun dailyOrderFruitAndDates() {
        for (waterFirst in listOf(true, false)) {
            val first = if (waterFirst) start.water(day, 0) else start.accompany(day, 2)
            assertEquals(12, first.balance)
            assertFalse(first.fruit)
            val both = if (waterFirst) first.accompany(day, 2) else first.water(day, 0)
            assertTrue(both.fruit)
            assertEquals(16, both.balance)
            assertSame(both, both.water(day, 1).accompany(day, 2))
            val ate = both.accompany(day, 2, eatFruit = true)
            assertFalse(ate.fruit)
            assertSame(ate, ate.water(day, 2).accompany(day, 2, eatFruit = true))
            val back = ate.accompany(day.plusDays(23), 2, -1)
            assertEquals(28, back.balance)
            assertEquals(2, back.bond(2)!!.days)
            assertEquals(-1, back.bond(2)!!.side)
            assertSame(back, back.accompany(day, 2).water(day, 1))
            assertTrue(back.water(day.plusDays(23), 0).fruit)
            // The old fruit can be eaten on the same action that earns a new one.
            assertTrue(both.water(day.plusDays(1), 0).accompany(day.plusDays(1), 2, eatFruit = true).fruit)
        }
    }

    @Test fun flowerRecordsBothInEitherOrderWithoutRewritingTheFirstVisitor() {
        val two = start.copy(crew=listOf(CompanionBond(2), CompanionBond(3)))
        assertTrue(two.focus(day, 15).flowers.isEmpty())
        val pet = two.accompany(day, 2)
        val tree = two.water(day, 3)
        assertEquals(listOf(1), pet.flowerBorder())
        assertEquals(listOf(2), tree.flowerBorder())
        val both = pet.water(day, 3)
        assertEquals(tree.accompany(day, 2).flowers, both.flowers)
        val other = both.accompany(day, 3).water(day, 1)
        assertEquals(listOf(CareFlower(day, 2, 3)), other.flowers)
        assertEquals(listOf(3), other.flowerBorder())
        assertEquals(16, other.balance)
        assertSame(pet, pet.water(day.minusDays(1), 0))
        assertSame(tree, tree.accompany(day.minusDays(1), 2))
    }

    @Test fun flowerPagesCountCareDaysAcrossGapsAndKeepTheLastFullBorder() {
        var h = start
        val dates = List(113) { day.plusDays(2L * it) }
        for ((i, date) in dates.withIndex()) {
            h = h.water(date, i%4)
            assertEquals(i + 1, h.flowers.size)
            assertEquals(minOf(28, i+1), h.flowerBorder().size)
            assertEquals(2 + 3*(i / 28 % 4), h.flowerBorder().first())
            if (i == 28) assertEquals(listOf(5) + List(27) { 2 }, h.flowerBorder())
        }
        assertEquals(dates, h.flowers.map { it.date })
        assertEquals(113*12, h.balance)
        val withPet = h.accompany(dates.last(),2)
        assertEquals(113, withPet.flowers.size)
        assertEquals(3, withPet.flowerBorder().first())
        assertEquals(2, h.flowerBorder().first())
    }

    @Test fun manyCompanionsEarnOneGift() {
        var home = Homestead(crew = pets.indices.map { CompanionBond(it) })
        for (i in 0L..6L) for (pet in pets.indices.reversed()) {
            val date = day.plusDays(3 * i)
            home = home.accompany(date, pet).accompany(date, pet, 1)
        }
        assertEquals(98, home.balance)
        assertEquals(7, home.petDays)
        assertEquals(4, home.album.single().style)
        assertTrue(home.crew.all { it.days == 7 })
        assertEquals(1, home.charm)
        assertEquals(0, home.display(1, false).charm)
        assertSame(start, start.accompany(day, 0))
    }

    @Test fun nextGreetingRemembersThreeVisitsWithRecentTieBreak() {
        val old = start.copy(crew = listOf(CompanionBond(0), CompanionBond(2)))
        var h = old.accompany(day, 2, activity = PetGreeting.Named)
            .accompany(day, 2, -1, activity = PetGreeting.Play)
        assertNull(h.bond(2)!!.welcome(day))
        assertEquals(PetGreeting.Play, h.bond(2)!!.welcome(day.plusDays(8)))
        assertNull(h.bond(0)!!.welcome(day.plusDays(8)))
        assertSame(h, h.accompany(day, 2, activity = PetGreeting.Meal))
        h = h.accompany(day.plusDays(8), 2, activity = PetGreeting.Meal)
        assertEquals(PetGreeting.Meal, h.bond(2)!!.greeting)
        h = h.accompany(day.plusDays(9), 2, activity = PetGreeting.Play)
        assertEquals(PetGreeting.Play, h.bond(2)!!.greeting)
        h = h.accompany(day.plusDays(40), 2, activity = PetGreeting.Rest)
        val pet = h.bond(2)!!
        assertEquals(listOf(PetGreeting.Rest, PetGreeting.Play, PetGreeting.Meal), pet.memories)
        assertEquals(PetGreeting.Rest, pet.welcome(day.plusDays(50)))
        assertEquals(48, h.balance)
    }

    @Test fun tricksBelongToThePetAndRequireActualCompanionship() {
        var home = start.copy(crew = listOf(CompanionBond(0), CompanionBond(2)))
        for (visit in 1..28) {
            val date = day.plusDays(visit * 3L)
            home = home.accompany(date, 2)
            repeat(5) { home = home.accompany(date, 2, if (it % 2 == 0) 1 else -1) }
            val pet = home.bond(2)!!
            assertEquals(visit, pet.days)
            assertEquals(PetTrick.entries.firstOrNull { it.days == visit }, pet.learnedOn(date))
            assertNull(pet.learnedOn(date.plusDays(1)))
            for (move in PetTrick.entries) {
                assertEquals(visit >= move.days, pet.knows(move))
                assertFalse(home.bond(0)!!.knows(move))
            }
        }
        assertEquals(392, home.balance)
    }

    @Test fun carryBudsAndUnclaimedWeeksThroughPotChanges() {
        var tree = Homestead(treeDays = 6).water(day, 1, false)
        assertTrue(tree.ripe.isEmpty())
        tree = tree.water(day.plusDays(1), 3)
        assertEquals(listOf(Harvest(3)), tree.ripe)
        for (i in 2L..8L) tree = tree.water(day.plusDays(i), 2)
        assertEquals(listOf(Harvest(3), Harvest(2)), tree.ripe)
        val paid = tree.shake(day.plusYears(1))
        assertSame(paid, paid.shake(day.plusYears(2)))
        assertEquals(28, paid.balance - tree.balance)
        assertEquals(2, paid.gift(2)!!.style)
        assertEquals(3, paid.gift(1)!!.style)
        assertNull(paid.gift(0))
        assertTrue(paid.ripe.isEmpty())
    }

    @Test fun oneCoinOneWearer() {
        val home = Homestead(crew = listOf(CompanionBond(0), CompanionBond(2)), ripe = listOf(Harvest(0), Harvest(2))).shake(day)
        val moved = home.display(1, true, 0).display(1, true, 2)
        assertEquals(1, moved.bond(2)!!.pendant)
        assertEquals(0, moved.bond(0)!!.pendant)
        assertEquals(0, moved.display(1, false, 2).bond(2)!!.pendant)
        assertEquals(home.balance, moved.balance)
        assertEquals(home.album, moved.album)
        assertSame(moved, moved.display(1, true, 4))
    }

    @Test fun aChimeCanBeArrangedWithoutLosingCoins() {
        val h = start.copy(ripe = List(5) { Harvest(it % 4, it) }).shake(day)
        val full = (1..4).fold(h) { home,id -> home.hangCoin(id) }
        assertSame(full, full.hangCoin(5))
        assertSame(full, full.hangCoin(0))
        assertSame(full, full.hangCoin(3))
        assertSame(full, full.hangCoin(5, 9))
        val swapped = full.hangCoin(5, 2)
        assertEquals(listOf(1,5,3,4), swapped.chimes)
        val worn = swapped.display(5, true, 2)
        assertEquals(listOf(1,3,4), worn.chimes)
        assertEquals(5, worn.bond(2)!!.pendant)
        val moved = worn.hangCoin(5)
        assertEquals(0, moved.bond(2)!!.pendant)
        assertEquals(listOf(1,3,4,5), moved.chimes)
        assertEquals(listOf(3,4,5), moved.unhangCoin(1).chimes)
        assertEquals(h.ledger, moved.ledger)
        assertEquals(h.album, moved.album)
    }

    @Test fun focusUsesCompletedMinutesAndOnlyOnce() {
        assertSame(start, start.focus(day, 14))
        val h = start.focus(day, 15)
        assertEquals(4, h.balance)
        assertSame(h, h.focus(day, 100).focus(day.minusDays(1), 120))
        assertEquals(8, h.focus(day.plusDays(1), 25).balance)
    }

    @Test fun dewIsOptionalAndStaysWithTheRightHarvest() {
        var h = Homestead()
        repeat(14) {
            val date = day.plusDays(it.toLong())
            assertSame(h, h.findDew(date))
            h = h.water(date, 0)
            if (it < 7) h = h.findDew(date)
            if (it < 7 || it == 13) assertSame(h, h.findDew(date))
        }
        assertEquals(listOf(Harvest(0,6), Harvest(0,0)), h.ripe)
        h = h.shake(day.plusDays(17))
        assertEquals(6, h.gift(1)!!.stars)
        assertEquals(0, h.gift(2)!!.stars)
        assertEquals(196, h.balance)
    }

    @Test fun shopAndKeepsakes() {
        var h = start.copy(balance = 40)
        assertSame(h, h.buy(day, HomeItem.Butterfly))
        assertSame(h, h.wear(HomeItem.Ball, true))
        h = h.buy(day, HomeItem.Ball)
        assertEquals(28, h.balance)
        assertSame(h, h.buy(day, HomeItem.Ball))
        assertSame(h, h.buy(day, HomeItem.Lantern, "  "))
        h = h.buy(day, HomeItem.Lantern, "夏天").copy(balance = 76)
            .buy(day, HomeItem.Lantern, "冬天").buy(day, HomeItem.Butterfly)
        assertEquals(2, h.album.size)
        assertEquals("冬天", h.gift(h.lantern)!!.note)
        assertEquals("夏天", h.display(1, true).gift(1)!!.note)
        assertEquals(0, h.balance)
        assertEquals(setOf(HomeItem.Butterfly), h.equipped)
        assertEquals(1, h.wear(HomeItem.Ball, true).style(HomeSlot.Toy))
        assertTrue(h.wear(HomeItem.Butterfly, false).equipped.isEmpty())
    }

    @Test fun simulateTwelveWeeks() {
        fun simulate(days: Int, weekly: Int, pet: Boolean, tree: Boolean, focus: Boolean): Int {
            var h = start
            repeat(days) {
                if (it % 7 >= weekly) return@repeat
                val today = day.plusDays(it.toLong())
                if (pet) h = h.accompany(today, 2)
                if (tree) h = h.water(today, 1).shake(today)
                if (focus) h = h.focus(today, 25)
            }
            assertTrue(h.ledger.size <= 60)
            h.ledger.zipWithNext().forEach { (a, b) -> assertEquals(a.after, b.after + a.change) }
            return h.balance
        }
        assertEquals(98, simulate(7, 7, true, false, false))
        assertEquals(98, simulate(7, 7, false, true, false))
        assertEquals(140, simulate(7, 7, true, true, false))
        assertEquals(168, simulate(7, 7, true, true, true))
        assertEquals(220, simulate(28, 3, true, true, false))
        assertEquals(716, simulate(84, 3, true, true, false))
        assertEquals(2016, simulate(84, 7, true, true, true))
    }

    @Test fun goalDoesNotReserveOrAutomaticallySpend() {
        var h = start.aim(HomeItem.Ball)
        assertNull(h.aim(HomeItem.Ball).goal)
        h = h.accompany(day, 2)
        assertEquals(12, h.balance)
        assertEquals(HomeItem.Ball, h.goal)
        assertTrue(h.owned.isEmpty())
        assertEquals(HomeItem.Ball, h.buy(day, HomeItem.Lights).goal)
        val bought = h.buy(day, HomeItem.Ball)
        assertNull(bought.goal)
        assertSame(bought, bought.aim(HomeItem.Ball))
    }

    @Test fun savingForAnInvitationStillRequiresASeparateInvitation() {
        assertNull(Homestead().aim(InviteGoal).goal)
        val goal = start.aim(InviteGoal)
        assertSame(goal, goal.invite(day, 1))
        assertNull(goal.aim(InviteGoal).goal)
        val ready = goal.copy(balance = 140)
        assertEquals(1, ready.crew.size)
        assertEquals(InviteGoal, ready.goal)
        val paid = ready.invite(day, 1)
        assertNull(paid.goal)
        assertEquals(2, paid.crew.size)
        assertEquals(0, paid.balance)
        val full = Homestead(crew = pets.indices.map { CompanionBond(it) })
        assertSame(full, full.aim(InviteGoal))
    }

    @Test fun fiveYearsOfMixedPlayStayBalanced() {
        val dice = Random(82_109)
        var h = Homestead().invite(day, 0, dice)
        var care = 0
        var tree = 0
        var together = 0
        var focused = 0
        var wishes = 0
        for (i in 0..1826) {
            val date = day.plusDays(i.toLong())
            val p = dice.nextInt(10) < 7
            val t = dice.nextInt(10) < 6
            if (p) care++
            if (t) tree++
            if (p && t) together++
            if (dice.nextBoolean()) {
                h = h.focus(date, 20).focus(date, 40)
                focused++
            }
            fun play() {
                if (p) repeat(4) {
                    h = h.accompany(date, h.crew.random(dice).species, if (dice.nextBoolean()) -1 else 1)
                }
            }
            val first = dice.nextBoolean()
            if (first) play()
            if (t) h = h.water(date, dice.nextInt(4)).water(date, 0).findDew(date).findDew(date)
            if (!first) play()
            if (i % 23 == 0) h = h.shake(date).shake(date)
            if (i % 31 == 0) h = h.invite(date, h.crew.size, dice)
            val item = HomeItem.entries.random(dice)
            if (dice.nextInt(4) == 0) {
                if (item == HomeItem.Lantern && h.balance >= item.price) wishes++
                h = h.buy(date, item, "一段时光")
            }
            val token = if (h.album.isNotEmpty()) h.album.random(dice) else null
            if (token != null) {
                h = if (dice.nextBoolean()) h.hangCoin(token.id, h.chimes.getOrNull(3))
                    else h.display(token.id, true, h.crew.random(dice).species)
            }
            val income = (care + tree - together) * 12 + together * 4 + focused * 4 +
                (care / 7 + tree / 7 - h.ripe.size) * 14
            val spent = h.owned.sumOf { it.price } + wishes * 28 + 140 * (h.crew.size - 1)
            assertEquals(income - spent, h.balance)
            assertEquals(care, h.petDays)
            assertEquals(tree, h.treeDays)
            assertEquals(care + tree - together, h.flowers.size)
            assertEquals(care / 7 + tree / 7 - h.ripe.size + wishes, h.album.size)
            assertEquals(h.crew.size, h.crew.map { it.species }.distinct().size)
            val worn = h.chimes + h.crew.map { it.pendant }.filter { it > 0 }
            assertEquals(worn, worn.distinct())
            assertTrue(worn.all { h.gift(it)?.kind == GiftKind.Coin })
            assertTrue(h.ledger.size <= 60)
            assertTrue(h.balance >= 0)
            if (h.ledger.isNotEmpty()) assertEquals(h.balance, h.ledger.first().after)
        }
        assertEquals(5, h.crew.size)
        assertEquals(7, h.owned.size)
        assertTrue(h.album.all { h.gift(it.id) == it })
    }
}
