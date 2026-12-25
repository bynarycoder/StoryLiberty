package com.bynarycoder.storyliberty.feature.sensing.domain

/** High-level physiological state derived from the raw SmartSpectra vitals. */
enum class Arousal {
    /** No reliable signal yet. */
    UNKNOWN,

    /** Pulse and breathing in a calm range. */
    CALM,

    /** Pulse moderately elevated. */
    ELEVATED,

    /** Pulse clearly elevated — the story should slow down and offer a breath. */
    STRESSED,
}

/** Immutable snapshot of the latest sensed vitals, surfaced to the UI. */
data class VitalsState(
    val pulseBpm: Int? = null,
    val pulseUpdatedAtMs: Long? = null,
    val pulseStable: Boolean = false,
    val breathingBpm: Int? = null,
    val breathingUpdatedAtMs: Long? = null,
    val breathingStable: Boolean = false,
    val hrvRmssdMs: Double? = null,
    val hrvUpdatedAtMs: Long? = null,
    val hrvStable: Boolean = false,
    val eda: Double? = null,
    val expression: String? = null,
    val expressionUpdatedAtMs: Long? = null,
    val expressionConfidence: Float? = null,
    val expressionStable: Boolean = false,
    val validationHint: String = "",
    val isSensing: Boolean = false,
    val isBusy: Boolean = false,
    val error: String? = null,
) {
    val arousal: Arousal
        get() {
            val pulse = pulseBpm ?: return Arousal.UNKNOWN
            return when {
                pulse >= 100 -> Arousal.STRESSED
                pulse >= 85 -> Arousal.ELEVATED
                pulse >= 45 -> Arousal.CALM
                else -> Arousal.UNKNOWN
            }
        }
}
