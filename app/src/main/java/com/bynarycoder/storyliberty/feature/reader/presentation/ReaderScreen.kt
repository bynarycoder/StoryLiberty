package com.bynarycoder.storyliberty.feature.reader.presentation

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
import com.bynarycoder.storyliberty.feature.reader.domain.LanternAppearance
import com.bynarycoder.storyliberty.feature.reader.domain.lanternAppearance
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    var showSignalDetails by remember { mutableStateOf(false) }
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

    // Text-to-speech for read-aloud accessibility.
    val tts = remember {
        TextToSpeech(context) { /* initialised async; speak() guards on ready */ }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(story.title) },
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
            // Keep the camera preview small so the story remains readable.
            if (vitals.isSensing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.width(96.dp).height(112.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        ExpressionLantern(vitals.expression, adaptiveEnabled)
                        TextButton(onClick = { showSignalDetails = !showSignalDetails }) {
                            Text(if (showSignalDetails) "Hide signal details" else "Show signal details")
                        }
                    }
                }
                if (showSignalDetails) VitalsStrip(vitals)
                Text("Keep your face evenly lit and hold still. Pulse and breathing may take longer to appear.", style = MaterialTheme.typography.bodySmall)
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

            // Story text.
            val textStyle = if (largeText) MaterialTheme.typography.headlineSmall
            else MaterialTheme.typography.bodyLarge
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = node?.text.orEmpty(),
                    style = textStyle,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(Modifier.height(16.dp))

            // Choices / ending.
            if (engine.isAtEnd) {
                Text(
                    text = stringResource(R.string.reader_the_end),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { engine.restart(); nodeTick++ },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.reader_restart)) }
                TextButton(
                    onClick = onExit,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.reader_back_to_library)) }
            } else {
                node?.choices?.forEach { choice ->
                    Button(
                        onClick = {
                            if (readAloud) tts.speak(node.text, TextToSpeech.QUEUE_FLUSH, null, "story")
                            engine.choose(choice.next)
                            nodeTick++
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Text(choice.text)
                    }
                }
                if (engine.history.isNotEmpty()) {
                    TextButton(
                        onClick = { if (engine.goBack()) nodeTick++ },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Go back") }
                }
            }
        }
    }

    // Camera permission rationale.
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("Camera access") },
            text = { Text("Sensing uses your front camera to estimate expressions, pulse and breathing through SmartSpectra. Estimates may be unavailable or inaccurate. You can stop at any time, or read without sensing. SmartSpectra may communicate with Presage for authentication and SDK services.") },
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
private fun VitalsStrip(vitals: com.bynarycoder.storyliberty.feature.sensing.domain.VitalsState) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(stringResource(R.string.reader_vitals_title), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary)
        if (!vitals.isSensing) {
            Text("Sensing is off. You can read without it.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Text("${stringResource(R.string.reader_pulse)}: ${vitals.pulseBpm?.let { "$it ${stringResource(R.string.reader_bpm)}" } ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text("${stringResource(R.string.reader_breathing)}: ${vitals.breathingBpm?.let { "$it ${stringResource(R.string.reader_bpm)}" } ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text("${stringResource(R.string.reader_hrv)}: ${vitals.hrvRmssdMs?.let { "${it.toInt()} ${stringResource(R.string.reader_ms)}" } ?: "—"}", style = MaterialTheme.typography.bodyMedium)
            Text("${stringResource(R.string.reader_expression)}: ${vitals.expression ?: "—"}", style = MaterialTheme.typography.bodyMedium)
        }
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
