package com.bynarycoder.storyliberty.feature.settings.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bynarycoder.storyliberty.R
import com.bynarycoder.storyliberty.feature.settings.data.SettingsRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsRepository,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val savedKey by settings.apiKey.collectAsState(initial = "")
    var keyField by remember(savedKey) { mutableStateOf(savedKey) }
    var justSaved by remember { mutableStateOf(false) }

    val largeText by settings.largeText.collectAsState(initial = false)
    val highContrast by settings.highContrast.collectAsState(initial = false)
    val readAloud by settings.readAloud.collectAsState(initial = false)
    val reducedMotion by settings.reducedMotion.collectAsState(initial = false)
    val adaptive by settings.adaptive.collectAsState(initial = true)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = "Back" },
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
            Text(
                text = stringResource(R.string.settings_api_key),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = keyField,
                onValueChange = { keyField = it; justSaved = false },
                label = { Text(stringResource(R.string.settings_api_key_hint)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        settings.setApiKey(keyField)
                        justSaved = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (justSaved) stringResource(R.string.settings_saved)
                    else stringResource(R.string.settings_save),
                )
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.settings_accessibility),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))

            SettingSwitch(
                title = stringResource(R.string.settings_large_text),
                description = stringResource(R.string.settings_large_text_desc),
                checked = largeText,
                onCheckedChange = { scope.launch { settings.setLargeText(it) } },
            )
            SettingSwitch(
                title = stringResource(R.string.settings_high_contrast),
                description = stringResource(R.string.settings_high_contrast_desc),
                checked = highContrast,
                onCheckedChange = { scope.launch { settings.setHighContrast(it) } },
            )
            SettingSwitch(
                title = stringResource(R.string.settings_read_aloud),
                description = stringResource(R.string.settings_read_aloud_desc),
                checked = readAloud,
                onCheckedChange = { scope.launch { settings.setReadAloud(it) } },
            )
            SettingSwitch(
                title = stringResource(R.string.settings_reduced_motion),
                description = stringResource(R.string.settings_reduced_motion_desc),
                checked = reducedMotion,
                onCheckedChange = { scope.launch { settings.setReducedMotion(it) } },
            )
            SettingSwitch(
                title = stringResource(R.string.settings_adaptive),
                description = stringResource(R.string.settings_adaptive_desc),
                checked = adaptive,
                onCheckedChange = { scope.launch { settings.setAdaptive(it) } },
            )
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
