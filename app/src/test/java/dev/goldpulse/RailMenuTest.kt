package dev.goldpulse

import org.junit.Assert.*
import org.junit.Test

class RailMenuTest {
    @Test fun missingAndFullRailsAreNotActionable() {
        for(r in Rail.entries) {
            for(n in 0..LIMIT) {
                assertEquals(n<LIMIT,RailChoice(r,n,true).enabled)
                assertFalse(RailChoice(r,n,false).enabled)
            }
            assertEquals("已满",RailChoice(r,LIMIT,true).status)
            assertEquals("不可用",RailChoice(r,1,false).status)
        }
    }

    @Test fun removalKeepsCompatibleHolesAndOrder() {
        val order=listOf("one","two","three","four","five","six")
        for(r in Rail.entries)for(n in 1..LIMIT)for(grid in templates(n)) {
            val p=planFor(grid,order.take(n))
            for(key in p.keys) {
                val after=p.without(key,r)
                assertEquals(p.keys-key,after.keys)
                assertTrue(after.grid in templates(n-1))
                if(grid in templates(n-1)) {
                    assertEquals("",after.slots[p.slots.indexOf(key)])
                    assertEquals(p,after.add(key,r))
                }
            }
        }
    }

    @Test fun unscaledControlsStayInBoundsAndOffTheOpeningPinch() {
        // Workshop, clock, market, and the two extremes of provider sizing.
        val cards=listOf(480 to 360,400 to 400,640 to 420,648 to 297,470 to 616)
        for((w,h) in cards) {
            val card=Card("sample","sample",w,h)
            val hit=Hit("hub","",w-64,6,56,56)
            for(size in BoardSize.entries)for(width in listOf(160f,320f,632f)) {
                for(x in 0..size.w step 47)for(y in 0..size.h step 39) {
                    val t=Tile(card.key,x.toFloat(),y.toFloat(),width).fit(size,card)
                    val pos=menuPosition(size,t,card,hit)
                    assertTrue(pos.x>=0 && pos.y>=0 && pos.x+410<=size.w && pos.y+350<=size.h+BAR)
                    val dx=t.x+(hit.x+28)*t.width/card.w-pos.x
                    val dy=BAR+t.y+(hit.y+28)*t.width/card.w-pos.y
                    assertFalse(dx in 18f..392f && (dy in 88f..164f || dy in 209f..273f))
                }
            }
        }
    }
}
