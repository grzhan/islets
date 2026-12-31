package dev.goldpulse

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class FlowerIsleTest {
    private val date = LocalDate.of(2028,2,28)
    private fun garden(days: Int): Homestead {
        var h = Homestead(crew=listOf(CompanionBond(2)))
        repeat(days) { i ->
            val d = date.plusDays(i*2L)
            h = h.accompany(d,2).water(d,i/28%4).shake(d)
        }
        return h
    }

    @Test fun oneOptionalBuildPerFullPage() {
        val h = garden(55)
        assertEquals(55,h.flowers.size)
        assertTrue(h.completePage(0))
        for (p in listOf(-1,1,2,Int.MAX_VALUE)) {
            assertFalse(h.completePage(p))
            assertSame(h,h.aim(IsleGoal(p)))
            assertSame(h,h.buildIsle(date,p,Landmark.Mill))
        }
        val poor=h.copy(balance=279)
        assertSame(poor,poor.buildIsle(date,0,Landmark.Mill))
        val plan=poor.aim(IsleGoal(0))
        assertEquals(280,plan.goal!!.price)
        assertEquals(poor,plan.aim(IsleGoal(0)))
        val next=plan.copy(balance=280).buildIsle(date,0,Landmark.Mill)
        assertEquals(0,next.balance)
        assertEquals(-280,next.ledger.first().change)
        assertEquals(0,next.activeIsle)
        assertNull(next.goal)
        assertSame(next,next.aim(IsleGoal(0)))
        assertSame(next,next.buildIsle(date,0,Landmark.Beacon))
        assertSame(next,next.showIsle(1))
        assertSame(next.flowers,h.flowers)
        assertSame(next.album,h.album)
    }

    @Test fun islandsCanBeBuiltInAnyOrderAndRedecoratedFreely() {
        val h=garden(85).aim(IsleGoal(1))
        val a=h.buildIsle(date,2,Landmark.Balloon)
        assertEquals(h.goal,a.goal)
        assertEquals(2,a.activeIsle)
        assertSame(a,a.buildIsle(date,2,Landmark.Stars))
        val b=a.buildIsle(date,0,Landmark.Mill)
        val c=b.buildIsle(date,1,Landmark.Beacon)
        assertEquals(listOf(2,0,1),c.isles.map{it.page})
        assertEquals(h.balance-840,c.balance)
        assertEquals(1,c.activeIsle)
        assertNull(c.goal)
        assertSame(c,c.decorateIsle(1,name="   "))
        assertSame(c,c.decorateIsle(1,name="1".repeat(11)))
        val d=c.decorateIsle(2,Landmark.Stars,"夜风").showIsle(2)
        assertEquals("夜风",d.isle(2)!!.title)
        assertEquals(16,d.horizon())
        assertEquals(0,d.showIsle(2).horizon())
        assertEquals(5,d.showIsle(0).horizon())
        assertEquals(c.balance,d.balance)
        assertSame(c.ledger,d.ledger)
        assertEquals(d,d.showIsle(2).showIsle(2))
    }

    @Test fun singleCareStylesIgnoreGapsAndSwitchOnlyWithTheRecordedFlower() {
        val empty=Homestead()
        assertEquals(0,empty.horizon())
        var pet=Homestead(crew=listOf(CompanionBond(1)))
        var tree=empty
        repeat(28) { i ->
            val d=date.plusDays(7*i.toLong())
            pet=pet.accompany(d,1)
            tree=tree.water(d,i%2).shake(d)
        }
        for(h in listOf(pet,tree)){
            assertEquals(392,h.balance)
            assertEquals(112,h.buildIsle(date,0,Landmark.Mill).balance)
            assertEquals(28,h.pageFlowers(0).size)
            assertTrue(h.pageFlowers(Int.MAX_VALUE).isEmpty())
        }
        assertEquals(5,pet.flowers.isleColor())
        assertEquals(1,tree.flowers.isleColor())
        val built=pet.buildIsle(date,0,Landmark.Mill)
        assertEquals(21,built.horizon())
        val together=built.water(pet.visited!!,3)
        assertEquals(17,together.horizon())
        assertEquals(116,together.balance)
    }

    @Test fun actualBudgetsForAFullYearAndWeeklyWishes() {
        for (mode in 0..2) {
            var h=Homestead(crew=listOf(CompanionBond(1)))
            var cost=0
            repeat(365) { i ->
                val d=date.plusDays(i.toLong())
                h=h.accompany(d,1)
                if(mode>0)h=h.water(d,i%4).shake(d)
                if(mode==2)h=h.focus(d,15)
                if(i%28==27) {
                    h=h.buildIsle(d,i/28,Landmark.entries[i/28%4])
                    cost+=280
                }
                if(i%7==6) {
                    h=h.buy(d,HomeItem.Lantern,"第 ${i/7+1} 周")
                    cost+=28
                }
                assertTrue(h.balance>=0)
            }
            assertEquals(13,h.isles.size)
            assertEquals(52,h.album.count{it.kind==GiftKind.Lantern})
            assertEquals(5096,cost)
            assertEquals(listOf(5108,7296,8756)[mode],h.balance+cost)
        }
    }
}
