package com.bynarycoder.storyliberty.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// StoryLiberty palette — deep indigo night with warm lantern accents.
private val IndigoPrimary = Color(0xFF8B7CFF)
private val IndigoPrimaryContainer = Color(0xFF3A2E7A)
private val LanternAmber = Color(0xFFFFC24B)
private val NightBackground = Color(0xFF0E0B1E)
private val NightSurface = Color(0xFF1B1730)
private val NightOnSurface = Color(0xFFF2EEFF)

private val DarkScheme = darkColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color(0xFF1B0F4B),
    primaryContainer = IndigoPrimaryContainer,
    secondary = LanternAmber,
    background = NightBackground,
    surface = NightSurface,
    onBackground = NightOnSurface,
    onSurface = NightOnSurface,
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF5B4BD6),
    secondary = Color(0xFFB97E10),
    background = Color(0xFFF7F4FF),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF1B1730),
    onSurface = Color(0xFF1B1730),
)

/** Extra-high-contrast scheme for the accessibility high-contrast option. */
private val HighContrastScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    secondary = Color(0xFFFFFF00),
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF),
)

@Composable
fun StoryLibertyTheme(
    highContrast: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val scheme = when {
        highContrast -> HighContrastScheme
        darkTheme -> DarkScheme
        else -> LightScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content,
    )
}
