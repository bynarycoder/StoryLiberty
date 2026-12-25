package com.bynarycoder.storyliberty.feature.sensing.domain

/** Display policy, not a medical quality guarantee or signal smoothing algorithm. */
enum class SignalQuality { WAITING, ESTIMATE, SDK_STABLE, STALE }

fun signalQuality(updatedAtMs: Long?, stable: Boolean, nowMs: Long, maxAgeMs: Long): SignalQuality {
    if (updatedAtMs == null) return SignalQuality.WAITING
    // A new sample may arrive between the periodic clock update and recomposition.
    val age = (nowMs - updatedAtMs).coerceAtLeast(0L)
    if (age > maxAgeMs) return SignalQuality.STALE
    return if (stable) SignalQuality.SDK_STABLE else SignalQuality.ESTIMATE
}
