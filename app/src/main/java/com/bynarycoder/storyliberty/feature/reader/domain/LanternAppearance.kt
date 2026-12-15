package com.bynarycoder.storyliberty.feature.reader.domain

/** A visual mapping of SDK labels, not an inference about the reader's feelings. */
enum class LanternAppearance {
    OFF, WAITING, HAPPY, NEUTRAL, SAD, SURPRISE, ANGRY, FEAR, DISGUST, CONTEMPT, OTHER
}

fun lanternAppearance(expression: String?, enabled: Boolean): LanternAppearance {
    if (!enabled) return LanternAppearance.OFF
    return when (expression?.trim()?.lowercase()) {
        null, "" -> LanternAppearance.WAITING
        "happy" -> LanternAppearance.HAPPY
        "neutral" -> LanternAppearance.NEUTRAL
        "sad" -> LanternAppearance.SAD
        "surprise" -> LanternAppearance.SURPRISE
        "angry" -> LanternAppearance.ANGRY
        "fear" -> LanternAppearance.FEAR
        "disgust" -> LanternAppearance.DISGUST
        "contempt" -> LanternAppearance.CONTEMPT
        else -> LanternAppearance.OTHER
    }
}
