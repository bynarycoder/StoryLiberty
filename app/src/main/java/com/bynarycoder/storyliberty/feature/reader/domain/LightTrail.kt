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

fun lightTrailFor(expression: String?, genre: String = "Fantasy"): LightTrail? {
    val signal = lanternAppearance(expression, true)
    if (signal in listOf(LanternAppearance.WAITING, LanternAppearance.OFF, LanternAppearance.OTHER)) return null
    val brightTrail = signal in listOf(LanternAppearance.HAPPY, LanternAppearance.SURPRISE, LanternAppearance.NEUTRAL)
    if (genre.equals("Adventure", ignoreCase = true)) {
        return if (brightTrail) LightTrail(
            "The sea bird's message",
            "A small sea bird lands near your lantern. A note is tied around its leg, and a tiny shell is tucked beneath its wing.",
            "Read the note", "The note says: Follow the low song of the rocks. Someone has drawn a little boat underneath.",
            "Look at the shell", "Inside the shell is a drawing of a lighthouse. On the back are the words: You're on the right path."
        ) else LightTrail(
            "The secret tide pool",
            "Your lantern shines on a pool of water. Inside are a smooth blue stone and a little crab holding a piece of seaweed.",
            "Look at the blue stone", "The stone has a star scratched on it. It points toward a picture of the sea.",
            "Watch the little crab", "The crab lifts the seaweed like a flag, then scurries safely beneath a rock."
        )
    }
    if (genre.equals("Mystery", ignoreCase = true)) {
        return if (brightTrail) LightTrail(
            "The paper clue",
            "Your lantern picks out two things near a book: a folded note and a yellow feather.",
            "Read the note", "The note says: Remember to look carefully. At the bottom, someone has drawn a small bell.",
            "Examine the feather", "You spot a tiny bit of blue thread caught on the feather. Perhaps the bird has been near the decorations."
        ) else LightTrail(
            "The quiet shelf",
            "A flicker from your lantern reveals a small envelope on a shelf. Beside it sits a toy bird.",
            "Open the envelope", "Inside is a picture of the library garden. Someone has drawn a circle around the shed.",
            "Look at the toy bird", "The toy bird has a message painted on its wing: Ask questions before making up your mind."
        )
    }
    return when (signal) {
    LanternAppearance.HAPPY, LanternAppearance.SURPRISE -> LightTrail(
        "The scattered stars",
        "The lantern sends little sparks into the air. One becomes a paper bird. Another lands beside a small music box.",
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
        "The lantern lights up a gate in the wall. Behind it is a garden of silver leaves covered in drops of rain.",
        "Listen at the gate", "A cricket answers from the other side. Its song is so small that the whole garden seems to lean closer to hear it.",
        "Gather a silver leaf", "The leaf leaves a shining mark on your palm. When you look back, the gate is gone, but the mark remains."
    )
    LanternAppearance.ANGRY, LanternAppearance.DISGUST, LanternAppearance.CONTEMPT -> LightTrail(
        "The red thread",
        "A ribbon of coloured light slips between the stones. It catches on a loose brick and gives two little tugs.",
        "Lift the loose brick", "Beneath it rests a small key wrapped in red thread. You turn it once in your hand and tuck it safely into your pocket.",
        "Follow the thread", "It winds around an empty bench and ends at a painted sign: This place is saved for the next keeper."
    )
    else -> null
    }
}

/** Never use a previously received label after the signal has stopped updating. */
fun isFreshSignal(sensing: Boolean, updatedAtMs: Long?, nowMs: Long, maxAgeMs: Long = 10_000): Boolean =
    sensing && updatedAtMs != null && nowMs >= updatedAtMs && nowMs - updatedAtMs <= maxAgeMs
