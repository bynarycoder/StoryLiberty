package com.bynarycoder.storyliberty

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.bynarycoder.storyliberty.data.SettingsRepository
import com.bynarycoder.storyliberty.ui.StoryLibertyNav
import com.bynarycoder.storyliberty.ui.theme.StoryLibertyTheme
import com.bynarycoder.storyliberty.vitals.VitalsManager

class MainActivity : ComponentActivity() {

    private lateinit var settings: SettingsRepository
    private lateinit var vitalsManager: VitalsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        settings = SettingsRepository(applicationContext)
        vitalsManager = VitalsManager(applicationContext)

        setContent {
            val highContrast by settings.highContrast.collectAsState(initial = false)
            StoryLibertyTheme(highContrast = highContrast) {
                StoryLibertyNav(
                    settings = settings,
                    vitalsManager = vitalsManager,
                )
            }
        }
    }
}
