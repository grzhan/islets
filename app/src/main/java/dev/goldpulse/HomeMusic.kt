package dev.goldpulse

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// The four pots have the same tonic pitches in the chime and flower book.
// A companion's mallet sound and the tree's higher bell are distinct voices.
private val scale = intArrayOf(0, 1, 2, 4, 5)
private val pots = intArrayOf(0, 2, 3, 4)
private val phrases = listOf(
    intArrayOf(0, 1, 2, 3, 2, 1, 0),
    intArrayOf(2, 3, 4, 3, 1, 2, 3),
    intArrayOf(4, 2, 1, 0, 1, 2, 4),
    intArrayOf(3, 4, 3, 2, 0, 1, 0)
)
private val beatLength = intArrayOf(360, 270, 270, 540, 360, 270, 670)

private fun chime(i: Int, style: Int, stars: Int) =
    SoundCue(i*186, Note(2*pitch(scale[pots[style]]), 760 + stars*40))

internal fun Homestead.chimeNotes(): List<SoundCue> = chimes.mapIndexedNotNull { i, id ->
    val coin = gift(id)?.takeIf { it.kind == GiftKind.Coin } ?: return@mapIndexedNotNull null
    chime(i, coin.style, coin.stars)
}

internal fun IslandPortrait.chimeNotes(): List<SoundCue> = bells.mapIndexed { i, style ->
    chime(i, style-1, bellStars.getOrNull(i) ?: 0)
}

internal fun Pad.playChimes(notes: List<SoundCue>) {
    val ms = SystemClock.elapsedRealtime()
    if (notes.isEmpty() || ms - v.l("chime", -2000) < 1000) return
    v.set("chime" to ms)
    synth.once(notes)
}

internal data class FlowerSong(val starts: List<Int>, val cues: List<SoundCue>) {
    val durationMs get() = cues.maxOfOrNull { it.atMs + it.note.ms } ?: 0
}

// Seven flowers make a phrase. Gaps between actual dates add no silence.
// The melody is derived only from saved care data, never the current roster.
internal fun flowerSong(page: List<CareFlower>): FlowerSong {
    val starts = mutableListOf<Int>()
    val notes = mutableListOf<SoundCue>()
    var elapsed = 0
    for ((i, flower) in page.take(CareFlower.PAGE).withIndex()) {
        starts.add(elapsed)
        val step = phrases[i/7][i%7]
        val length = beatLength[i%7]
        if (flower.species >= 0) {
            val hz = pitch(scale[(flower.species + step) % scale.size])
            notes.add(SoundCue(elapsed, Note(hz, length+80, wood=true)))
        }
        if (flower.pot >= 0) {
            val hz = 2 * pitch(scale[(pots[flower.pot] + step) % scale.size])
            val offset = if (flower.species >= 0) 78 else 0
            notes.add(SoundCue(elapsed+offset, Note(hz, length+265)))
        }
        elapsed += length
    }
    return FlowerSong(starts, notes)
}

internal fun Pad.stopFlowers(includeChime: Boolean = false) {
    val playing = v.n("listening", -1) >= 0
    if (playing) {
        v.set("listening" to null)
        sequenceJob?.cancel()
        sequenceJob = null
    }
    if (playing || includeChime) synth.stop()
}

internal fun Pad.playFlowers(days: List<CareFlower>, start: Int) {
    if (v.n("listening", -1) >= 0) {
        stopFlowers()
        return
    }
    val song = flowerSong(days.subList(start, minOf(days.size, start+CareFlower.PAGE)))
    if (song.cues.isEmpty()) return
    // A freshly struck chime must not sound on top of the first flower.
    synth.stop()
    synth.once(song.cues)
    // Animation may skip ahead on a slow frame. Audio timing is independent
    // and uses the generator's PCM sample clock.
    sequenceJob = scope.launch {
        val begin = SystemClock.elapsedRealtime()
        for ((i, ms) in song.starts.withIndex()) {
            delay(begin + ms - SystemClock.elapsedRealtime())
            v.set("listening" to start+i)
        }
        delay(begin + song.durationMs - SystemClock.elapsedRealtime())
        v.set("listening" to null)
    }
}
