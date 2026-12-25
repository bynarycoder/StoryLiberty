package com.bynarycoder.storyliberty.feature.reader.presentation

import android.os.SystemClock
import android.content.Intent
import android.provider.Settings
import android.Manifest
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.bynarycoder.storyliberty.feature.sensing.domain.SignalQuality
import com.bynarycoder.storyliberty.feature.sensing.domain.signalQuality
import com.bynarycoder.storyliberty.feature.reader.domain.LightTrail
import com.bynarycoder.storyliberty.feature.reader.domain.isFreshSignal
import com.bynarycoder.storyliberty.feature.reader.domain.lightTrailFor
import com.bynarycoder.storyliberty.feature.reader.domain.LanternAppearance
import com.bynarycoder.storyliberty.feature.reader.domain.lanternAppearance
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.bynarycoder.storyliberty.BuildConfig
import com.bynarycoder.storyliberty.R
import com.bynarycoder.storyliberty.feature.settings.data.SettingsRepository
import com.bynarycoder.storyliberty.feature.story.domain.StoryRepository
import com.bynarycoder.storyliberty.feature.sensing.domain.AdaptiveEngine
import com.bynarycoder.storyliberty.feature.story.domain.StoryEngine
import com.bynarycoder.storyliberty.feature.sensing.domain.Arousal
import com.bynarycoder.storyliberty.feature.sensing.data.VitalsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    storyId: String,
    stories: StoryRepository,
    settings: SettingsRepository,
    vitalsManager: VitalsManager,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val story = remember(storyId, stories) { runCatching { stories.loadStory(storyId) }.getOrNull() }
    val engine = remember(story) { story?.let { StoryEngine(it) } }
    var nodeTick by remember { mutableIntStateOf(0) } // re-render on navigation

    val vitals by vitalsManager.state.collectAsState()
    val apiKey by settings.apiKey.collectAsState(initial = "")
    val adaptiveEnabled by settings.adaptive.collectAsState(initial = true)
    val largeText by settings.largeText.collectAsState(initial = false)
    val readAloud by settings.readAloud.collectAsState(initial = false)

    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
            // TextureView stays within Compose bounds instead of drawing over the story.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            contentDescription = "Live camera preview"
        }
    }
    var showSignalDetails by remember { mutableStateOf(true) }
    var expandedCamera by remember { mutableStateOf(false) }
    var selectedTrail by remember { mutableStateOf<LightTrail?>(null) }
    var trailResult by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(vitals.isSensing) {
        while (vitals.isSensing) {
            nowMs = SystemClock.elapsedRealtime()
            delay(1000)
        }
    }
    val expressionIsFresh = vitals.isSensing && signalQuality(vitals.expressionUpdatedAtMs, vitals.expressionStable, nowMs, 10_000) in listOf(SignalQuality.ESTIMATE, SignalQuality.SDK_STABLE)
    val liveExpression = if (expressionIsFresh && adaptiveEnabled) vitals.expression else null
    val offeredTrail = lightTrailFor(liveExpression, story?.genre ?: "Fantasy")
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) vitalsManager.stopInBackground()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            vitalsManager.stopInBackground()
        }
    }

    var showPermissionDialog by remember { mutableStateOf(false) }

    val effectiveKey = apiKey.ifBlank { BuildConfig.SMARTSPECTRA_API_KEY }

    // Bind SDK observers once.
    LaunchedEffect(lifecycleOwner) {
        vitalsManager.bind(lifecycleOwner)
    }

    // Read the currently displayed passage once the Android TTS engine is ready.
    var ttsStatus by remember { mutableStateOf<Int?>(null) }
    var ttsError by remember { mutableStateOf<String?>(null) }
    val tts = remember(context) {
        TextToSpeech(context) { status -> ttsStatus = status }
    }
    DisposableEffect(tts) { onDispose { tts.stop(); tts.shutdown() } }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch {
                vitalsManager.attachPreview(previewView.surfaceProvider)
                vitalsManager.start(effectiveKey)
            }
        }
    }

    fun startWithPermission() {
        if (effectiveKey.isBlank()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            scope.launch {
                vitalsManager.attachPreview(previewView.surfaceProvider)
                vitalsManager.start(effectiveKey)
            }
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (story == null || engine == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Story not found.")
        }
        return
    }

    // Force recomposition when the node changes.
    val node = engine.currentNode
    @Suppress("UNUSED_EXPRESSION") nodeTick
    val spokenPassage = selectedTrail?.let { trailResult ?: it.opening } ?: node?.text.orEmpty()
    fun speakPassage() {
        if (ttsStatus != TextToSpeech.SUCCESS) return
        val result = tts.speak(spokenPassage, TextToSpeech.QUEUE_FLUSH, null, "story")
        ttsError = if (result == TextToSpeech.ERROR) "Speech could not start. Check your phone's text-to-speech voice and media volume." else null
    }
    LaunchedEffect(spokenPassage, readAloud, ttsStatus) {
        if (readAloud && ttsStatus == TextToSpeech.SUCCESS && spokenPassage.isNotBlank()) {
            speakPassage()
        } else if (!readAloud) tts.stop()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(story.title, maxLines = 1) },
                actions = {
                    if (vitals.isSensing) {
                        TextButton(onClick = { scope.launch { vitalsManager.stop() } }, enabled = !vitals.isBusy) {
                            Text("Stop camera")
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onExit,
                        modifier = Modifier.semantics { contentDescription = "Back to library" },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            if (vitals.isSensing) {
                Text("CAMERA ON · LIVE SIGNAL", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                AndroidView(
                    factory = { previewView },
                    modifier = if (expandedCamera) Modifier.fillMaxWidth().height(screenHeight * 0.25f)
                        else Modifier.width(96.dp).height(112.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { expandedCamera = !expandedCamera }) {
                        Text(if (expandedCamera) "Make camera smaller" else "Expand camera")
                    }
                    TextButton(onClick = { showSignalDetails = !showSignalDetails }) {
                        Text(if (showSignalDetails) "Hide signals" else "Show signals")
                    }
                }
                ExpressionLantern(liveExpression, adaptiveEnabled)
                if (showSignalDetails) VitalsStrip(vitals, nowMs)
                Text("Face a steady light, hold your phone still, and keep your face and upper chest in view. Readings can take time or be unavailable.", style = MaterialTheme.typography.bodySmall)
            }

            // Sensing toggle.
            if (effectiveKey.isBlank()) {
                Text(
                    text = stringResource(R.string.reader_no_key),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            } else {
                OutlinedButton(
                    onClick = {
                        if (vitals.isSensing) {
                            scope.launch { vitalsManager.stop() }
                        } else {
                            showPermissionDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !vitals.isBusy,
                ) {
                    Text(
                        if (vitals.isBusy) "Please wait…"
                        else if (vitals.isSensing) stringResource(R.string.reader_stop_sensing)
                        else stringResource(R.string.reader_start_sensing),
                    )
                }
            }
            if (vitals.validationHint.isNotBlank() && vitals.isSensing) {
                Text(
                    text = vitals.validationHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Spacer(Modifier.height(16.dp))

            vitals.error?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            if (readAloud) {
                when (ttsStatus) {
                    null -> Text("Starting the phone's voice…", style = MaterialTheme.typography.bodySmall)
                    TextToSpeech.SUCCESS -> {
                        Row {
                            TextButton(onClick = { speakPassage() }) { Text("Read this passage") }
                            TextButton(onClick = { tts.stop() }) { Text("Stop reading") }
                        }
                    }
                    else -> Text("No text-to-speech voice is available. Check your phone's text-to-speech settings.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                }
                ttsError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (ttsStatus != null && ttsStatus != TextToSpeech.SUCCESS || ttsError != null) {
                    TextButton(onClick = {
                        val voiceSettings = Intent("com.android.settings.TTS_SETTINGS")
                        val fallback = Intent(Settings.ACTION_SETTINGS)
                        runCatching { context.startActivity(voiceSettings) }
                            .onFailure { runCatching { context.startActivity(fallback) } }
                    }) { Text("Open phone settings") }
                }
            }

            val textStyle = if (largeText) MaterialTheme.typography.headlineSmall
                else MaterialTheme.typography.bodyLarge
            val activeTrail = selectedTrail
            if (activeTrail != null) {
                Text("THE LANTERN'S PATH", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text(activeTrail.title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                Text(trailResult ?: activeTrail.opening, style = textStyle)
                Spacer(Modifier.height(16.dp))
                if (trailResult == null) {
                    Button(onClick = { trailResult = activeTrail.firstResult }, modifier = Modifier.fillMaxWidth()) {
                        Text(activeTrail.firstChoice)
                    }
                    OutlinedButton(onClick = { trailResult = activeTrail.secondResult }, modifier = Modifier.fillMaxWidth()) {
                        Text(activeTrail.secondChoice)
                    }
                }
                TextButton(onClick = { selectedTrail = null; trailResult = null }, modifier = Modifier.fillMaxWidth()) {
                    Text("Return to the story")
                }
            } else {
                Text(node?.text.orEmpty(), style = textStyle, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(16.dp))
                if (offeredTrail != null) {
                    Text("Your lantern reveals: ${offeredTrail.title}", style = MaterialTheme.typography.titleMedium)
                    Text("A live expression estimate opens this optional passage. Your main story choices stay yours.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { selectedTrail = offeredTrail; trailResult = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("Explore ${offeredTrail.title}")
                    }
                    Spacer(Modifier.height(12.dp))
                } else if (vitals.isSensing && adaptiveEnabled) {
                    Text("Waiting for a fresh expression signal to reveal a lantern path. You can continue the story meanwhile.", style = MaterialTheme.typography.bodySmall)
                }

                if (engine.isAtEnd) {
                    Text(stringResource(R.string.reader_the_end), style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = { engine.restart(); nodeTick++ }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.reader_restart))
                    }
                    TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.reader_back_to_library))
                    }
                } else {
                    node?.choices?.forEach { choice ->
                        Button(onClick = { engine.choose(choice.next); nodeTick++ },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(choice.text)
                        }
                    }
                    if (engine.history.isNotEmpty()) {
                        TextButton(onClick = { if (engine.goBack()) nodeTick++ }, modifier = Modifier.fillMaxWidth()) {
                            Text("Go back")
                        }
                    }
                }
            }
        }
    }

    // Camera permission rationale.
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("Camera access") },
            text = { Text("Sensing uses your front camera to estimate expressions, pulse and breathing with SmartSpectra. Expression estimates can reveal optional story paths; they do not determine your feelings. Estimates may be wrong or unavailable. Stop anytime or read without sensing. The app does not save camera video or signal history. SDK diagnostic telemetry is disabled; Presage services may still receive authentication and usage requests. Your API key is saved in app settings.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        startWithPermission()
                    },
                ) { Text(stringResource(R.string.reader_camera_allow)) }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text(stringResource(R.string.reader_camera_deny))
                }
            },
        )
    }
}

@Composable
private fun VitalsStrip(vitals: com.bynarycoder.storyliberty.feature.sensing.domain.VitalsState, nowMs: Long) {
    val pulseQuality = signalQuality(vitals.pulseUpdatedAtMs, vitals.pulseStable, nowMs, 15_000)
    val breathingQuality = signalQuality(vitals.breathingUpdatedAtMs, vitals.breathingStable, nowMs, 30_000)
    // HRV comes from a longer analysis window, so it is retained longer.
    val hrvQuality = signalQuality(vitals.hrvUpdatedAtMs, vitals.hrvStable, nowMs, 90_000)
    val expressionQuality = signalQuality(vitals.expressionUpdatedAtMs, vitals.expressionStable, nowMs, 10_000)
    fun fresh(quality: SignalQuality) = quality == SignalQuality.SDK_STABLE || quality == SignalQuality.ESTIMATE
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text("Live signal estimates", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        SignalRow("Pulse", if (fresh(pulseQuality)) vitals.pulseBpm?.let { "$it bpm" } else null, pulseQuality)
        SignalRow("Breathing", if (fresh(breathingQuality)) vitals.breathingBpm?.let { "$it breaths/min" } else null, breathingQuality)
        SignalRow("HRV", if (fresh(hrvQuality)) vitals.hrvRmssdMs?.let { "${it.toInt()} ms" } else null, hrvQuality)
        val score = vitals.expressionConfidence?.let { " (score ${it.toInt()}%)" }.orEmpty()
        SignalRow("Expression", if (fresh(expressionQuality)) vitals.expression?.let { it + score } else null, expressionQuality)
        Text("SDK stable means its quality flag is set—not a medical guarantee. Estimates may be inaccurate.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun SignalRow(label: String, value: String?, quality: SignalQuality) {
    val status = when (quality) {
        SignalQuality.WAITING -> "Waiting for a reading"
        SignalQuality.STALE -> "Signal paused — waiting for a new reading"
        SignalQuality.ESTIMATE -> "Estimate · signal settling"
        SignalQuality.SDK_STABLE -> "Estimate · SDK stable"
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text("$label: ${value ?: "—"}", style = MaterialTheme.typography.bodyMedium)
        Text(status, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ExpressionLantern(expression: String?, enabled: Boolean) {
    val appearance = lanternAppearance(expression, enabled)
    val color = when (appearance) {
        LanternAppearance.OFF -> Color(0xFF777777)
        LanternAppearance.WAITING -> Color(0xFF777777)
        LanternAppearance.HAPPY -> Color(0xFFFFC107)
        LanternAppearance.NEUTRAL -> Color(0xFF3F73C2)
        LanternAppearance.SAD -> Color(0xFF8E4CBC)
        LanternAppearance.SURPRISE -> Color(0xFFE9601B)
        LanternAppearance.ANGRY -> Color(0xFFBF3030)
        LanternAppearance.FEAR -> Color(0xFF007F80)
        LanternAppearance.DISGUST -> Color(0xFF517D27)
        LanternAppearance.CONTEMPT -> Color(0xFFB1387A)
        LanternAppearance.OTHER -> Color(0xFF687484)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Column {
            Text("Lantern", style = MaterialTheme.typography.labelLarge)
            Text(
                when {
                    !enabled -> "Response is off in Settings"
                    expression == null -> "Waiting for expression"
                    else -> "Expression: $expression"
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    Text("The lantern responds to detected expressions, not emotions.", style = MaterialTheme.typography.bodySmall)
}
