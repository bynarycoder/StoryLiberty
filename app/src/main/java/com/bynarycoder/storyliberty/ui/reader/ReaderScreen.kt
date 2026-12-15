package com.bynarycoder.storyliberty.ui.reader

import android.Manifest
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.bynarycoder.storyliberty.BuildConfig
import com.bynarycoder.storyliberty.R
import com.bynarycoder.storyliberty.data.SettingsRepository
import com.bynarycoder.storyliberty.data.StoryRepository
import com.bynarycoder.storyliberty.story.AdaptiveEngine
import com.bynarycoder.storyliberty.story.StoryEngine
import com.bynarycoder.storyliberty.vitals.Arousal
import com.bynarycoder.storyliberty.vitals.VitalsManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    storyId: String,
    settings: SettingsRepository,
    vitalsManager: VitalsManager,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val story = remember(storyId) { StoryRepository(context).loadStory(storyId) }
    val engine = remember(story) { story?.let { StoryEngine(it) } }
    var nodeTick by remember { mutableIntStateOf(0) } // re-render on navigation

    val vitals by vitalsManager.state.collectAsState()
    val apiKey by settings.apiKey.collectAsState(initial = "")
    val adaptiveEnabled by settings.adaptive.collectAsState(initial = true)
    val largeText by settings.largeText.collectAsState(initial = false)
    val readAloud by settings.readAloud.collectAsState(initial = false)

    val adaptation = remember(vitals, adaptiveEnabled) {
        AdaptiveEngine.adapt(vitals, adaptiveEnabled)
    }

    var showBreathingPause by remember { mutableStateOf(false) }
    var breathingStep by remember { mutableIntStateOf(0) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var sensingWanted by remember { mutableStateOf(false) }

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

    // Auto-offer a breathing pause when the reader is stressed.
    LaunchedEffect(vitals.arousal) {
        if (vitals.arousal == Arousal.STRESSED && adaptiveEnabled && !showBreathingPause) {
            showBreathingPause = true
        }
    }

    // Advance the breathing script.
    LaunchedEffect(showBreathingPause) {
        if (!showBreathingPause) return@LaunchedEffect
        breathingStep = 0
        while (showBreathingPause && breathingStep < AdaptiveEngine.breathingScript.size) {
            delay(4000)
            breathingStep++
        }
        if (showBreathingPause) showBreathingPause = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            sensingWanted = true
            scope.launch {
                vitalsManager.configure(effectiveKey)
                runCatching { vitalsManager.start() }
            }
        } else {
            sensingWanted = false
        }
    }

    fun requestSensing() {
        if (effectiveKey.isBlank()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            sensingWanted = true
            scope.launch {
                vitalsManager.configure(effectiveKey)
                runCatching { vitalsManager.start() }
            }
        } else {
            showPermissionDialog = true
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
                .padding(16.dp),
        ) {
            // Camera preview (only while sensing).
            if (vitals.isSensing) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                            contentDescription = "Camera preview for sensing"
                        }
                    },
                    update = { preview ->
                        vitalsManager.attachPreview(preview.surfaceProvider)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f),
                )
                Spacer(Modifier.height(12.dp))
            }

            // Vitals strip.
            VitalsStrip(vitals = vitals)
            Spacer(Modifier.height(12.dp))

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
                            sensingWanted = false
                        } else {
                            requestSensing()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (vitals.isSensing) stringResource(R.string.reader_stop_sensing)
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

            // Supportive adaptive message.
            adaptation.supportiveMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.height(8.dp))
            }

            // Story text.
            val textStyle = if (largeText) MaterialTheme.typography.headlineSmall
            else MaterialTheme.typography.bodyLarge
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            ) {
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

    // Breathing pause dialog.
    if (showBreathingPause) {
        AlertDialog(
            onDismissRequest = { showBreathingPause = false },
            title = { Text(stringResource(R.string.reader_breath_pause_title)) },
            text = {
                val step = AdaptiveEngine.breathingScript
                    .getOrElse(breathingStep) { "Well done." }
                Text(step)
            },
            confirmButton = {
                TextButton(onClick = { showBreathingPause = false }) {
                    Text(stringResource(R.string.reader_breath_pause_button))
                }
            },
        )
    }

    // Camera permission rationale.
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("Camera access") },
            text = { Text(stringResource(R.string.reader_camera_permission)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        permissionLauncher.launch(Manifest.permission.CAMERA)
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
private fun VitalsStrip(vitals: com.bynarycoder.storyliberty.vitals.VitalsState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            VitalCell(
                label = stringResource(R.string.reader_pulse),
                value = vitals.pulseBpm?.let { "$it ${stringResource(R.string.reader_bpm)}" } ?: "--",
            )
            VitalCell(
                label = stringResource(R.string.reader_breathing),
                value = vitals.breathingBpm?.let { "$it ${stringResource(R.string.reader_bpm)}" } ?: "--",
            )
            VitalCell(
                label = stringResource(R.string.reader_hrv),
                value = vitals.hrvRmssdMs?.let { "${it.toInt()} ${stringResource(R.string.reader_ms)}" } ?: "--",
            )
            VitalCell(
                label = stringResource(R.string.reader_expression),
                value = vitals.expression ?: "--",
            )
        }
    }
}

@Composable
private fun VitalCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
