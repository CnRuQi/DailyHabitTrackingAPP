package com.example.dailyhabittrackingapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.dailyhabittrackingapp.domain.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = Teal,
    onPrimary = Mist,
    primaryContainer = TealContainer,
    onPrimaryContainer = Ink,
    secondary = Warm,
    onSecondary = Mist,
    secondaryContainer = WarmContainer,
    onSecondaryContainer = Ink,
    tertiary = ColorSchemeDefaults.TertiaryLight,
    background = Mist,
    onBackground = Ink,
    surface = Mist,
    onSurface = Ink,
    surfaceVariant = SurfaceContainer,
    onSurfaceVariant = InkMuted,
    error = ErrorRed,
    errorContainer = ErrorContainer
)

private val DarkColors = darkColorScheme(
    primary = TealDark,
    onPrimary = TealContainerDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealDark,
    secondary = ColorSchemeDefaults.WarmDark,
    onSecondary = WarmContainerDark,
    secondaryContainer = WarmContainerDark,
    onSecondaryContainer = WarmContainer,
    tertiary = ColorSchemeDefaults.TertiaryDark,
    background = MistDark,
    onBackground = ColorSchemeDefaults.OnDark,
    surface = MistDark,
    onSurface = ColorSchemeDefaults.OnDark,
    surfaceVariant = SurfaceContainerDark,
    onSurfaceVariant = ColorSchemeDefaults.MutedDark,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF5F1412)
)

@Composable
fun DailyHabitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = DailyHabitTypography,
        shapes = DailyHabitShapes,
        content = content
    )
}

private object ColorSchemeDefaults {
    val TertiaryLight = Warm
    val TertiaryDark = Color(0xFFFFB979)
    val WarmDark = Color(0xFFFFB979)
    val OnDark = Color(0xFFE2E9E6)
    val MutedDark = Color(0xFFB5C3BF)
}
