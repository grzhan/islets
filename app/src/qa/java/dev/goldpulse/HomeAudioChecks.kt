package dev.goldpulse

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.LocalDate
import kotlin.math.abs

// Render into a buffer only. No AudioTrack, speaker, microphone or volume
// change. Use the same two voices and 20 ms blocks as the running app.
internal fun renderGameAudio(file: File, cues: List<SoundCue>) {
    val gen = Generator()
    gen.once(cues)
    val ms = cues.maxOf { it.atMs + it.note.ms }
    val samples = (ms/20+12)*480
    val bytes = ByteBuffer.allocate(44+samples*2).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray());putInt(samples*2+36);put("WAVEfmt ".toByteArray());putInt(16)
        putShort(1);putShort(1);putInt(24000);putInt(48000);putShort(2);putShort(16)
        put("data".toByteArray());putInt(samples*2)
    }
    val buf = ShortArray(480)
    var peak = 0
    repeat(samples/480) {
        gen.produce(null, buf)
        for (sample in buf) {
            peak = maxOf(peak, abs(sample.toInt()))
            bytes.putShort(sample)
        }
    }
    check(peak in 3200..27523 && !gen.hasNotes && buf.all { it.toInt() == 0 })
    file.writeBytes(bytes.array())
}

internal fun homeAudioChecks(folder: File) {
    fun render(name: String, cues: List<SoundCue>) = renderGameAudio(File(folder, "$name.wav"), cues)
    // Repeat the care choices from the Moonbun and owl example. The dates
    // intentionally differ from the screenshots. Only care order affects music.
    val start = LocalDate.of(2025,2,1)
    var h = Homestead(crew=listOf(CompanionBond(1),CompanionBond(3)))
    for (n in 1..28) {
        val day = start.plusDays(n-1L)
        h = h.accompany(day, if(n%14==0) 3 else 1).water(day, maxOf(0,n/7-1))
        if(n==1) h = h.findDew(day)
        if(n%7==0) h = h.shake(day)
    }
    h = h.hangCoin(8).hangCoin(6).hangCoin(4).hangCoin(2)
    val music = flowerSong(h.flowers)
    check(music.starts.size == 28 && music.cues.size == 56 && h.balance == 560)
    // Shorter pages have their own natural decay after the last flower.
    // Never trim a longer recording halfway through the next beat.
    for (n in listOf(1,7)) render("home-flowers-$n",flowerSong(h.flowers.take(n)).cues)
    File(folder,"home-beats.json").writeText(music.starts.joinToString(",", "[", "]"))
    render("home-flowers", music.cues)
    render("home-chimes", h.chimeNotes())
    for (species in pets.indices) {
        val notes = listOf(0,640,1390,2370).flatMapIndexed { index, start ->
            hatchSounds(index+1, species).map { it.copy(atMs = it.atMs + start) }
        }
        check(notes.zipWithNext().all { (a,b) -> a.atMs < b.atMs })
        render("hatch-$species",notes)
    }
}
