package com.bynarycoder.storyliberty

import android.os.Bundle
import com.bynarycoder.storyliberty.feature.story.data.AssetStoryRepository
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.bynarycoder.storyliberty.feature.settings.data.SettingsRepository
import com.bynarycoder.storyliberty.app.navigation.StoryLibertyNav
import com.bynarycoder.storyliberty.core.design.StoryLibertyTheme
import com.bynarycoder.storyliberty.feature.sensing.data.VitalsManager

class MainActivity : ComponentActivity() {

    private lateinit var settings: SettingsRepository
    private lateinit var vitalsManager: VitalsManager
    private lateinit var stories: AssetStoryRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        settings = SettingsRepository(applicationContext)
        vitalsManager = VitalsManager(applicationContext)
        stories = AssetStoryRepository(applicationContext)

        setContent {
            val highContrast by settings.highContrast.collectAsState(initial = false)
            StoryLibertyTheme(highContrast = highContrast) {
                StoryLibertyNav(
                    settings = settings,
                    vitalsManager = vitalsManager,
                    stories = stories,
                )
            }
        }
    }
}
