package com.bynarycoder.storyliberty.feature.reader.domain

/** Fictional routes selected by a live SDK label, not interpretations of the reader. */
data class LightTrail(
    val title: String,
    val opening: String,
    val firstChoice: String,
    val firstResult: String,
    val secondChoice: String,
    val secondResult: String,
)

fun lightTrailFor(expression: String?): LightTrail? = when (lanternAppearance(expression, true)) {
    LanternAppearance.HAPPY, LanternAppearance.SURPRISE -> LightTrail(
        "The scattered stars",
        "The lantern throws a spray of sparks across your path. One becomes a tiny paper bird; another lands beside a locked music box.",
        "Follow the paper bird", "It leads you to a rooftop where a forgotten bell rings once. Across Emberfall, a window answers with a warm square of light.",
        "Open the music box", "Inside is a tune with one missing note. You hum it, and the lantern catches the sound like a firefly."
    )
    LanternAppearance.NEUTRAL -> LightTrail(
        "The hidden map",
        "A steady beam reveals fine writing in the dust: a map with two paths that were invisible a moment ago.",
        "Trace the winding path", "Your finger follows the line to a little bridge. In its shadow you find an old keeper's note: Every path begins by looking closely.",
        "Trace the straight path", "The line ends at a brass compass. Its needle points not north but toward the next small light in the valley."
    )
    LanternAppearance.SAD, LanternAppearance.FEAR -> LightTrail(
        "The quiet garden",
        "The light settles on a gate in the wall. Beyond it grows a garden of silver leaves, each holding one bright drop of rain.",
        "Listen at the gate", "A cricket answers from the other side. Its song is so small that the whole garden seems to lean closer to hear it.",
        "Gather a silver leaf", "The leaf leaves a shining mark on your palm. When you look back, the gate is gone, but the mark remains."
    )
    LanternAppearance.ANGRY, LanternAppearance.DISGUST, LanternAppearance.CONTEMPT -> LightTrail(
        "The red thread",
        "A ribbon of coloured light slips between the stones. It catches on a loose brick and tugs twice, as though inviting you to investigate.",
        "Lift the loose brick", "Beneath it rests a small key wrapped in red thread. You turn it once in your hand and tuck it safely into your pocket.",
        "Follow the thread", "It winds around an empty bench and ends at a painted sign: This place is saved for the next keeper."
    )
    else -> null
}

/** Never use a previously received label after the signal has stopped updating. */
fun isFreshSignal(sensing: Boolean, updatedAtMs: Long?, nowMs: Long, maxAgeMs: Long = 10_000): Boolean =
    sensing && updatedAtMs != null && nowMs >= updatedAtMs && nowMs - updatedAtMs <= maxAgeMs
