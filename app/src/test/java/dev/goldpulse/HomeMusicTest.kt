package dev.goldpulse

import java.time.LocalDate
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class HomeMusicTest {
    private val day = LocalDate.of(2028,2,28)
    private val duet = List(28) { CareFlower(day.plusDays(it*3L), it%5, it%4) }

    @Test fun colorsSelectTheTwoVoicesAndRespectGaps() {
        val empty = flowerSong(emptyList())
        assertTrue(empty.cues.isEmpty())
        assertEquals(0, empty.durationMs)
        val pet = flowerSong(listOf(CareFlower(day, 3)))
        val tree = flowerSong(listOf(CareFlower(day, pot=2)))
        val first = flowerSong(listOf(CareFlower(day, 3, 2)))
        assertTrue(pet.cues.single().note.wood)
        assertFalse(tree.cues.single().note.wood)
        assertEquals(listOf(pet.cues.single(), tree.cues.single().copy(atMs=78)), first.cues)
        assertEquals(5, pets.indices.map { flowerSong(listOf(CareFlower(day, it))) }.distinct().size)
        assertEquals(4, potNames.indices.map { flowerSong(listOf(CareFlower(day, pot=it))) }.distinct().size)
        val song = flowerSong(duet)
        assertEquals(song, flowerSong(duet.mapIndexed { i, f -> f.copy(date=day.plusDays(i.toLong())) }))
        assertEquals(song, flowerSong(duet + CareFlower(day.plusYears(3), 2)))
        assertEquals(28, song.starts.size)
        assertEquals(56, song.cues.size)
        assertTrue(song.cues.zipWithNext().all { (a,b)->a.atMs < b.atMs })
        assertEquals(song.starts, song.cues.filter { it.note.wood }.map { it.atMs })
        assertTrue(song.durationMs in 10000..13000)
    }

    @Test fun allChimesUseThePotTonesInHangingOrderAndKeepTheirStars() {
        val album = List(4) { Keepsake(it+1,day,GiftKind.Coin,it,stars=it*2) }
        val home = Homestead(album=album.reversed(),chimes=listOf(4,3,2,1))
        val bells = home.chimeNotes()
        assertEquals(listOf(0,186,372,558),bells.map { it.atMs })
        assertEquals(listOf(1000,920,840,760),bells.map { it.note.ms })
        assertEquals(listOf(880.0,784.0,659.26,523.26),bells.map { it.note.hz })
        assertEquals(bells.map { it.note.hz }, (3 downTo 0).map {
            flowerSong(listOf(CareFlower(day,pot=it))).cues.single().note.hz
        })
        assertEquals(3,home.unhangCoin(3).chimeNotes().size)
    }

    @Test fun tuningIsReversibleAndAnOldWishAlwaysPlaysTheSameNotes() {
        val album = List(4) { Keepsake(it+1,day,GiftKind.Coin,it,stars=it*2) }
        val h = Homestead(balance=12,album=album.reversed(),chimes=listOf(4,3,2,1))
        val before = IslandPortrait("",0,28,-1,0,0,2,6,1,2,1,0,0,0,1,
            bells=listOf(4,3,2,1),bellStars=listOf(6,4,2,0))
        assertSame(h,h.swapChimes(2,2))
        assertSame(h,h.swapChimes(3,5))
        assertEquals(h.chimeNotes(),before.chimeNotes())
        for (a in h.chimes) for (b in h.chimes) {
            val next = h.swapChimes(a,b)
            assertEquals(h,next.swapChimes(a,b))
            assertSame(h.album,next.album)
            assertEquals(h.balance,next.balance)
            assertEquals(h.chimeNotes()[h.chimes.indexOf(b)].note,next.chimeNotes()[h.chimes.indexOf(a)].note)
        }
        assertNotEquals(h.swapChimes(1,4).chimeNotes(),before.chimeNotes())
        assertEquals(List(4){760},before.copy(bellStars=emptyList()).chimeNotes().map{it.note.ms})
    }

    @Test fun samplePositionsAreIndependentOfAudioBufferSize() {
        val song = flowerSong(duet)
        val samples = song.durationMs*24 + 2400
        val output = ShortArray(samples)
        val gen = Generator()
        gen.once(song.cues)
        assertTrue(gen.hasNotes)
        gen.produce(null,output)
        assertFalse(gen.hasNotes)
        assertTrue(output.maxOf { abs(it.toInt()) } in 3500..27523)
        assertTrue(output.takeLast(2400).all { it.toInt()==0 })
        for (size in listOf(480, 1331)) {
            val other = Generator()
            other.once(song.cues)
            val blocks = ShortArray(samples)
            var pos=0
            while(pos<samples){
                val part=ShortArray(minOf(size,samples-pos))
                other.produce(null,part)
                part.copyInto(blocks,pos)
                pos+=part.size
            }
            assertArrayEquals(output,blocks)
        }
    }

    @Test fun aSilentLeadAndGapDoNotStopOrLoopTheGenerator() {
        val gen=Generator()
        gen.produce(null,ShortArray(777))
        val strike=Note(440.0,100)
        gen.once(listOf(SoundCue(20,strike),SoundCue(600,strike)))
        val silent=ShortArray(480)
        gen.produce(null,silent)
        assertTrue(silent.all{it.toInt()==0})
        val first=ShortArray(2400)
        gen.produce(null,first)
        assertTrue(gen.hasNotes && first.any{it.toInt()!=0})
        val gap=ShortArray(480*24)
        gen.produce(null,gap)
        assertTrue(gap.all{it.toInt()==0})
        val last=ShortArray(2400)
        gen.produce(null,last)
        assertArrayEquals(first,last)
        assertFalse(gen.hasNotes)
        gen.produce(null,last)
        assertTrue(last.all{it.toInt()==0})
    }
}
