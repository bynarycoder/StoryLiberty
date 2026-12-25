package com.bynarycoder.storyliberty.feature.sensing.data

import android.content.Context
import android.os.SystemClock
import com.bynarycoder.storyliberty.feature.sensing.domain.VitalsState
import androidx.lifecycle.LifecycleOwner
import com.presagetech.smartspectra.ProcessingStatus
import com.presagetech.smartspectra.SmartSpectraConfig
import com.presagetech.smartspectra.SmartSpectraSdk
import com.presagetech.smartspectra.proto.MetricTypesProto.MetricType
import com.presagetech.smartspectra.proto.MetricsProto.ExpressionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Owns the SmartSpectra SDK session and exposes a single [StateFlow] of
 * [VitalsState] for the UI. The SDK measures pulse, breathing, HRV, EDA and
 * facial expression from the front camera.
 *
 * API key resolution order: the key saved in Settings, then the build-time
 * `BuildConfig.SMARTSPECTRA_API_KEY` (set from a CI secret / Gradle property).
 */
class VitalsManager(private val context: Context) {

    private val sdk = SmartSpectraSdk.shared

    private val _state = MutableStateFlow(VitalsState())
    val state: StateFlow<VitalsState> = _state.asStateFlow()

    private var lastExpressionTimestamp = 0L
    private var lastPulseTimestamp = 0L
    private var lastBreathingTimestamp = 0L
    private var lastHrvTimestamp = 0L
    private var sessionStartUs = Long.MAX_VALUE
    private var boundOwner: LifecycleOwner? = null
    private val sessionLock = Mutex()
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Configure the SDK. Call once before [start], after the API key is known. */
    fun configure(apiKey: String) {
        sdk.config.apiKey = apiKey
        sdk.config.imageOutputEnabled = false
        sdk.config.enableTelemetry = false
        sdk.config.requestedMetrics =
            SmartSpectraConfig.breathingMetrics +
                SmartSpectraConfig.cardioMetrics +
                listOf(MetricType.EXPRESSIONS)
    }

    /** Attach the camera preview surface (a CameraX [androidx.camera.view.PreviewView]). */
    fun attachPreview(surfaceProvider: androidx.camera.core.Preview.SurfaceProvider) {
        sdk.config.previewSurfaceProvider = surfaceProvider
    }

    /** Observe SDK LiveData. Call once from the owning Activity/Fragment. */
    fun bind(owner: LifecycleOwner) {
        if (boundOwner == owner) return
        boundOwner?.let { old ->
            sdk.processingStatus.removeObservers(old)
            sdk.validationStatus.removeObservers(old)
            sdk.error.removeObservers(old)
            sdk.metrics.removeObservers(old)
        }
        boundOwner = owner

        sdk.processingStatus.observe(owner) { status ->
            _state.update {
                it.copy(
                    isSensing = status == ProcessingStatus.RUNNING ||
                        status == ProcessingStatus.STARTING,
                    error = if (status == ProcessingStatus.ERROR) it.error ?: "Sensing stopped unexpectedly. Tap Start sensing to retry." else it.error,
                )
            }
        }

        sdk.validationStatus.observe(owner) { status ->
            _state.update { it.copy(validationHint = status?.hint.orEmpty()) }
        }

        sdk.error.observe(owner) { error ->
            if (error != null) _state.update { it.copy(error = error.message) }
        }

        sdk.metrics.observe(owner) { metrics ->
            // LiveData can replay old data after re-observation: accept only
            // samples newer than the start of this session and each prior sample.
            if (metrics == null || !_state.value.isSensing) return@observe
            val now = SystemClock.elapsedRealtime()
            _state.update { current ->
                var next = current
                if (metrics.hasCardio()) {
                    val pulse = metrics.cardio.pulseRateList.lastOrNull { it.timestamp >= sessionStartUs && it.timestamp > lastPulseTimestamp && it.value.isFinite() && it.value > 0 }
                    if (pulse != null) {
                        lastPulseTimestamp = pulse.timestamp
                        next = next.copy(pulseBpm = pulse.value.roundToInt(), pulseUpdatedAtMs = now, pulseStable = pulse.stable)
                    }
                    val hrv = metrics.cardio.hrvList.lastOrNull { it.timestamp >= sessionStartUs && it.timestamp > lastHrvTimestamp && it.rmssd.isFinite() && it.rmssd > 0 }
                    if (hrv != null) {
                        lastHrvTimestamp = hrv.timestamp
                        next = next.copy(hrvRmssdMs = hrv.rmssd, hrvUpdatedAtMs = now, hrvStable = hrv.stable)
                    }
                }
                if (metrics.hasBreathing()) {
                    val breathing = metrics.breathing.rateList.lastOrNull { it.timestamp >= sessionStartUs && it.timestamp > lastBreathingTimestamp && it.value.isFinite() && it.value > 0 }
                    if (breathing != null) {
                        lastBreathingTimestamp = breathing.timestamp
                        next = next.copy(breathingBpm = breathing.value.roundToInt(), breathingUpdatedAtMs = now, breathingStable = breathing.stable)
                    }
                }
                if (metrics.hasFace()) {
                    val expression = metrics.face.expressionList.lastOrNull { it.timestamp >= sessionStartUs && it.timestamp > lastExpressionTimestamp }
                    val top = expression?.scoresList
                        ?.filter { it.confidence.isFinite() && it.confidence > 0f && it.confidence <= 100f && it.type.expressionName() != null }
                        ?.maxByOrNull { it.confidence }
                    if (expression != null) {
                        lastExpressionTimestamp = expression.timestamp
                        if (top != null) next = next.copy(
                            expression = top.type.expressionName(), expressionUpdatedAtMs = now,
                            expressionConfidence = top.confidence, expressionStable = expression.stable,
                        )
                    }
                }
                next
            }
        }
    }

    suspend fun start(apiKey: String) = sessionLock.withLock {
        _state.value = VitalsState(isBusy = true)
        lastExpressionTimestamp = 0L
        lastPulseTimestamp = 0L
        lastBreathingTimestamp = 0L
        lastHrvTimestamp = 0L
        // SDK timestamps are Unix epoch microseconds. Allow minor scheduling skew.
        sessionStartUs = (System.currentTimeMillis() - 2_000L) * 1_000L
        try {
            // The SDK requires cleanup after a failed session before starting again.
            if (sdk.processingStatus.value == ProcessingStatus.ERROR) sdk.stop()
            configure(apiKey)
            sdk.start()
        } catch (e: Exception) {
            _state.update { it.copy(isSensing = false, error = "Could not start sensing: ${e.message ?: "Please try again."}") }
        } finally {
            _state.update { it.copy(isBusy = false) }
        }
    }

    suspend fun stop() = sessionLock.withLock {
        _state.update { it.copy(isBusy = true) }
        try {
            if (sdk.processingStatus.value != ProcessingStatus.IDLE) sdk.stop()
            _state.value = VitalsState()
        } catch (e: Exception) {
            _state.update { it.copy(error = "Could not stop sensing: ${e.message ?: "Please try again."}", isBusy = false) }
        }
    }

    // This scope survives disposal of the reader composable, so leaving the story
    // or backgrounding the app can release the camera even during a pending start.
    fun stopInBackground() { sessionScope.launch { stop() } }

    private fun ExpressionType.expressionName(): String? = when (this) {
        ExpressionType.ANGRY -> "Angry"
        ExpressionType.CONTEMPT -> "Contempt"
        ExpressionType.DISGUST -> "Disgust"
        ExpressionType.FEAR -> "Fear"
        ExpressionType.HAPPY -> "Happy"
        ExpressionType.NEUTRAL -> "Neutral"
        ExpressionType.SAD -> "Sad"
        ExpressionType.SURPRISE -> "Surprise"
        else -> null
    }
}
