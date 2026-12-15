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
                SmartSpectraConfig.edaMetrics +
                SmartSpectraConfig.faceMetrics +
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
            if (metrics == null) return@observe
            _state.update { current ->
                var next = current
                if (metrics.hasCardio()) {
                    metrics.cardio.pulseRateList.lastOrNull { it.timestamp > 0 }?.value
                        ?.let { next = next.copy(pulseBpm = it.roundToInt()) }
                    metrics.cardio.hrvList.lastOrNull()?.rmssd
                        ?.let { next = next.copy(hrvRmssdMs = it) }
                }
                if (metrics.hasBreathing() && metrics.breathing.rateCount > 0) {
                    metrics.breathing.rateList.last().value.roundToInt()
                        .let { next = next.copy(breathingBpm = it) }
                }
                if (metrics.hasEda()) {
                    metrics.eda.traceList.lastOrNull()?.value
                        ?.let { next = next.copy(eda = it.toDouble()) }
                }
                if (metrics.hasFace()) {
                    val expression = metrics.face.expressionList.lastOrNull()
                    val top = expression?.scoresList
                        ?.filter { it.confidence > 0f }
                        ?.maxByOrNull { it.confidence }
                    if (expression != null && expression.timestamp > lastExpressionTimestamp) {
                        lastExpressionTimestamp = expression.timestamp
                        top?.type?.expressionName()?.let {
                            next = next.copy(expression = it, expressionUpdatedAtMs = SystemClock.elapsedRealtime())
                        }
                    }
                }
                next
            }
        }
    }

    suspend fun start(apiKey: String) = sessionLock.withLock {
        _state.value = VitalsState(isBusy = true)
        lastExpressionTimestamp = 0L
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
