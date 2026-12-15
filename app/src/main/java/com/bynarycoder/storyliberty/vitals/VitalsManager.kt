package com.bynarycoder.storyliberty.vitals

import android.content.Context
import androidx.lifecycle.LifecycleOwner
import com.presagetech.smartspectra.ProcessingStatus
import com.presagetech.smartspectra.SmartSpectraConfig
import com.presagetech.smartspectra.SmartSpectraSdk
import com.presagetech.smartspectra.proto.MetricTypesProto.MetricType
import com.presagetech.smartspectra.proto.MetricsProto.ExpressionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Owns the SmartSpectra SDK session and exposes a single [StateFlow] of
 * [VitalsState] for the UI. The SDK measures pulse, breathing, HRV, EDA and
 * facial expression from the front camera, entirely on-device.
 *
 * API key resolution order: the key saved in Settings, then the build-time
 * `BuildConfig.SMARTSPECTRA_API_KEY` (set from a CI secret / Gradle property).
 */
class VitalsManager(private val context: Context) {

    private val sdk = SmartSpectraSdk.shared

    private val _state = MutableStateFlow(VitalsState())
    val state: StateFlow<VitalsState> = _state.asStateFlow()

    private var bound = false

    /** Configure the SDK. Call once before [start], after the API key is known. */
    fun configure(apiKey: String) {
        sdk.config.apiKey = apiKey
        sdk.config.imageOutputEnabled = false
        sdk.config.requestedMetrics =
            SmartSpectraConfig.breathingMetrics +
                SmartSpectraConfig.cardioMetrics +
                SmartSpectraConfig.edaMetrics +
                SmartSpectraConfig.faceMetrics +
                listOf(MetricType.EXPRESSIONS)
    }

    /** Attach the camera preview surface (a CameraX [androidx.camera.view.PreviewView]). */
    fun attachPreview(surfaceProvider: androidx.camera.view.PreviewView.SurfaceProvider) {
        sdk.config.previewSurfaceProvider = surfaceProvider
    }

    /** Observe SDK LiveData. Call once from the owning Activity/Fragment. */
    fun bind(owner: LifecycleOwner) {
        if (bound) return
        bound = true

        sdk.processingStatus.observe(owner) { status ->
            _state.update {
                it.copy(
                    isSensing = status == ProcessingStatus.RUNNING ||
                        status == ProcessingStatus.STARTING,
                    error = if (status == ProcessingStatus.ERROR) it.error else it.error,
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
                        ?.let { next = next.copy(eda = it) }
                }
                if (metrics.hasFace()) {
                    val expression = metrics.face.expressionList.lastOrNull()
                    val top = expression?.scoresList
                        ?.filter { it.confidence > 0f }
                        ?.maxByOrNull { it.confidence }
                    top?.type?.expressionName()?.let { next = next.copy(expression = it) }
                }
                next
            }
        }
    }

    suspend fun start() {
        sdk.start()
    }

    suspend fun stop() {
        runCatching { sdk.stop() }
        _state.update { it.copy(isSensing = false) }
    }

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
