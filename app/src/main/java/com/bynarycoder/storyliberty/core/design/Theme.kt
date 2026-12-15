package com.bynarycoder.storyliberty.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

// Paper and ink in daylight; a warm, low-glare reading surface at night.
private val LightScheme = lightColorScheme(
    primary = Color(0xFF714500), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDA8), onPrimaryContainer = Color(0xFF271900),
    secondary = Color(0xFF704C1E), onSecondary = Color.White,
    background = Color(0xFFF9F4E9), onBackground = Color(0xFF211B14),
    surface = Color(0xFFFFFBF3), onSurface = Color(0xFF211B14),
)
private val DarkScheme = darkColorScheme(
    primary = Color(0xFFFFBA55), onPrimary = Color(0xFF432B00),
    primaryContainer = Color(0xFF5B3900), onPrimaryContainer = Color(0xFFFFDDA8),
    secondary = Color(0xFFE9C18B), onSecondary = Color(0xFF402B0A),
    background = Color(0xFF17130F), onBackground = Color(0xFFF2EADF),
    surface = Color(0xFF241F19), onSurface = Color(0xFFF2EADF),
)
private val HighContrastScheme = darkColorScheme(
    primary = Color.White, onPrimary = Color.Black,
    primaryContainer = Color.White, onPrimaryContainer = Color.Black,
    secondary = Color.Yellow, onSecondary = Color.Black,
    background = Color.Black, onBackground = Color.White,
    surface = Color.Black, onSurface = Color.White,
    outline = Color.White,
)
private val DefaultType = Typography()
private val EditorialType = Typography(
    headlineMedium = DefaultType.headlineMedium.copy(fontFamily = FontFamily.Serif),
    headlineSmall = DefaultType.headlineSmall.copy(fontFamily = FontFamily.Serif),
    titleLarge = DefaultType.titleLarge.copy(fontFamily = FontFamily.Serif),
    bodyLarge = DefaultType.bodyLarge.copy(lineHeight = 28.sp),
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
    MaterialTheme(colorScheme = scheme, typography = EditorialType, content = content)
}
