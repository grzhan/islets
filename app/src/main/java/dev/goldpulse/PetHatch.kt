package dev.goldpulse

import android.os.SystemClock
import androidx.compose.runtime.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

// This belongs to the window which accepted the egg. The roster and payment
// have already been saved together before the first animation frame.
internal class PetHatch(val species: Int, val replay: Boolean) {
    val ticket = SystemClock.uptimeMillis().coerceAtLeast(1)
    var phase by mutableIntStateOf(0)
    var waiting by mutableFloatStateOf(0f)
    var opacity by mutableFloatStateOf(0f)
    val playing get() = phase < 5
}

internal fun Pad.receivePet(before: Homestead): Boolean {
    val species = store.home.invite(before, localDate(store.wallTime())) ?: return false
    watchHatch(species, false)
    return true
}

internal fun Pad.watchHatch(species: Int, replay: Boolean) {
    val pet = store.record(82)
    if (pet.n("species") != species || store.home.state.bond(species) == null ||
        pet.s("name").isNotBlank() != replay) return
    v.set("selectPet" to false, "enlarged" to false, "happy" to null, "eventKind" to null,
        "talents" to null, "palm" to null)
    hatch = PetHatch(species, replay)
}

// The two wood taps, shell opening and short welcome use the same instrument
// as the home flower book. The pet's own note is heard as it lands.
internal fun hatchSounds(phase: Int, species: Int): List<SoundCue> = when (phase) {
    1 -> listOf(SoundCue(0, Note(349.23, 128, true)), SoundCue(382, Note(392.0, 135, true)))
    2 -> listOf(SoundCue(25, Note(587.32, 98, true)), SoundCue(146, Note(783.99, 421)),
        SoundCue(242, Note(1046.5, 607)))
    3 -> listOf(SoundCue(396, Note(392.0, 285, true)), SoundCue(496, Note(523.25, 382)),
        SoundCue(604, Note(659.26, 452)), SoundCue(727, Note(783.99, 573)))
    4 -> listOf(SoundCue(50, Note(pitch(intArrayOf(0,1,2,4,5)[species]), 536, true)),
        SoundCue(192, Note(1046.5, 635)))
    else -> emptyList()
}

private suspend fun SceneBrowser.hatchPhase(): Int {
    val result = CompletableDeferred<Int>()
    evaluateJavascript("window.currentScene?.hatching?.phase || 0") {
        result.complete(it.toIntOrNull() ?: 0)
    }
    return withTimeoutOrNull(525L) { result.await() } ?: 0
}

@Composable
internal fun WaitForHatch(pad: Pad, meeting: PetHatch, browser: SceneBrowser?, visible: Boolean, ready: Boolean) {
    // A cold device may still be compiling the shaders. Wiggle the original
    // egg until a real frame can be shown, without displaying the pet poster.
    val page by rememberUpdatedState(browser?.takeIf { ready && !it.gone })
    LaunchedEffect(meeting, visible) {
        if (!visible) return@LaunchedEffect
        try {
            val started = SystemClock.uptimeMillis()
            while (page == null && SystemClock.uptimeMillis() - started < 6800L) {
                meeting.waiting = (SystemClock.uptimeMillis() - started)/1000f
                delay(40)
            }
            if (pad.hatch !== meeting) return@LaunchedEffect
            if (page == null) {
                meeting.phase = 5
                return@LaunchedEffect
            }
            // The animation clock starts with the visible scene. Polling the
            // actual phase keeps the naming controls behind the landing even
            // at reduced frame rates, with no script-to-Android bridge.
            if (meeting.phase == 0) {
                val start = withFrameNanos { it }
                while (meeting.opacity < 1f) {
                    val elapsed = withFrameNanos { it } - start
                    meeting.opacity = (elapsed / 165_000_000f).coerceIn(0f, 1f)
                }
                if (!meeting.playing || pad.hatch !== meeting) return@LaunchedEffect
                meeting.phase = 1
                pad.synth.once(hatchSounds(1, meeting.species))
            }
            withTimeoutOrNull(8200L) {
                while (meeting.playing && pad.hatch === meeting) {
                    val phase = page?.hatchPhase() ?: 0
                    if (phase > meeting.phase && phase <= 5) {
                        meeting.phase = phase
                        pad.synth.once(hatchSounds(phase, meeting.species))
                    }
                    if (meeting.playing) delay(83)
                }
            }
        } finally {
            pad.synth.stop()
        }
        // A lost renderer or a sluggish device must never lock an adoption.
        if (pad.hatch === meeting) meeting.phase = 5
    }
}

internal fun Face.meetPet(
    species: Int, skin: Int, meeting: PetHatch?, name: String, description: String,
    hasFriends: Boolean, color: () -> Unit, namePet: () -> Unit
) {
    val playing = meeting?.takeIf { it.playing }
    val replay = meeting?.replay == true
    val dye = if (replay) coat[species] else skin
    val props = obj("species" to species, "skin" to dye, "hat" to 0, "hatch" to (playing?.ticket ?: 0L),
        "crack" to ((playing?.phase ?: 0) > 0))
    if (playing != null) hatchArt(tall = true, waiting = playing.waiting, reveal = playing.opacity)
    else {
        box(20, 63, 440, 180, soft, 20)
        sceneImage(pad.app, 82, species, 133, 63, 214, 180)
    }
    scene = SceneCard(82, 20, 63, 440, 180, "互动", props, "meet-$species-$dye", hatch = meeting) { _, _ -> }
    if (playing != null) {
        val line = when (playing.phase) {
            0, 1 -> "咚、咚……"
            2 -> "咔嚓！"
            else -> "你好，${pets[species]}！"
        }
        hatchCaption(line)
        return
    }
    if (replay) {
        middle("第一次见到${name}的那天", 276, 19, ink)
        buttons("再看一次" to { pad.watchHatch(species, true) }, "返回照料" to { pad.hatch = null })
        return
    }
    val centerX = if (hasFriends) 188 else 240
    middle("初次见面，${pets[species]}！", 264, 19, ink, 330, centerX, 675)
    middle(description, 284, 14, muted, if (hasFriends) 327 else 425, centerX)
    if (hasFriends) btn("换伙伴", 361, 246, 99, 42, 0, 16) {
        pad.hatch = null
        v.set("selectPet" to true)
    }
    buttons("重看破壳" to { pad.watchHatch(species, false) }, "换个颜色" to color, "起名字" to namePet)
}
