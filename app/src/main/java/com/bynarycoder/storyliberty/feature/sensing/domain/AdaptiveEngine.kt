package com.bynarycoder.storyliberty.feature.sensing.domain

import com.bynarycoder.storyliberty.feature.sensing.domain.Arousal
import com.bynarycoder.storyliberty.feature.sensing.domain.VitalsState

/** How the story should present itself right now, given the reader's vitals. */
data class Adaptation(
    /** Suggested typewriter / reveal pacing multiplier (lower = slower, calmer). */
    val pacingMultiplier: Float,
    /** Show a guided breathing pause before continuing. */
    val offerBreathingPause: Boolean,
    /** Gentle, supportive narration line to surface to the reader. */
    val supportiveMessage: String?,
    /** Emphasise gentle choices over adventurous ones. */
    val preferGentleChoices: Boolean,
)

/**
 * Maps sensed vitals to story adaptations. This is the heart of StoryLiberty:
 * the narrative responds to the reader's body, not just their taps.
 */
object AdaptiveEngine {

    fun adapt(vitals: VitalsState, adaptiveEnabled: Boolean): Adaptation {
        if (!adaptiveEnabled) {
            return Adaptation(
                pacingMultiplier = 1f,
                offerBreathingPause = false,
                supportiveMessage = null,
                preferGentleChoices = false,
            )
        }
        return when (vitals.arousal) {
            Arousal.STRESSED -> Adaptation(
                pacingMultiplier = 0.55f,
                offerBreathingPause = true,
                supportiveMessage = "Your pulse is up. Let's slow down and breathe together.",
                preferGentleChoices = true,
            )
            Arousal.ELEVATED -> Adaptation(
                pacingMultiplier = 0.8f,
                offerBreathingPause = false,
                supportiveMessage = "Take your time. There's no rush here.",
                preferGentleChoices = true,
            )
            Arousal.CALM -> Adaptation(
                pacingMultiplier = 1.1f,
                offerBreathingPause = false,
                supportiveMessage = null,
                preferGentleChoices = false,
            )
            Arousal.UNKNOWN -> Adaptation(
                pacingMultiplier = 1f,
                offerBreathingPause = false,
                supportiveMessage = null,
                preferGentleChoices = false,
            )
        }
    }

    /** A short guided-breathing script shown during a pause. */
    val breathingScript: List<String> = listOf(
        "Breathe in slowly… two… three… four…",
        "Hold gently…",
        "Breathe out… two… three… four… five…",
        "Rest. You are doing well.",
    )
}
