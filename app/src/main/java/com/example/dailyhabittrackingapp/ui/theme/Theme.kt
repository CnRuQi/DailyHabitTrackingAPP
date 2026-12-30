package com.example.dailyhabittrackingapp.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.dailyhabittrackingapp.domain.model.ThemeMode
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

data class HabitColors(
    val streakAmber: Color,
    val streakAmberContainer: Color
)

val LocalHabitColors = staticCompositionLocalOf {
    HabitColors(
        streakAmber = StreakAmberLight,
        streakAmberContainer = StreakAmberContainerLight
    )
}

fun habitLightColorScheme(): Colors = lightColorScheme(
    primary = ForestGreenLight,
    onPrimary = OnForestGreenLight,
    primaryVariant = ForestGreenLight,
    onPrimaryVariant = OnForestGreenLight,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    disabledPrimary = SageTintLight,
    disabledOnPrimary = InkSecondaryLight,
    disabledPrimaryButton = SageTintLight,
    disabledOnPrimaryButton = InkSecondaryLight,
    disabledPrimarySlider = OutlineLight,
    primaryContainer = MintContainerLight,
    onPrimaryContainer = OnMintContainerLight,
    secondary = SageTintLight,
    onSecondary = OnSageTintLight,
    secondaryVariant = SageTintLight,
    onSecondaryVariant = OnSageTintLight,
    disabledSecondary = DividerLight,
    disabledOnSecondary = InkSecondaryLight,
    disabledSecondaryVariant = DividerLight,
    disabledOnSecondaryVariant = InkSecondaryLight,
    secondaryContainer = SageTintLight,
    onSecondaryContainer = OnSageTintLight,
    secondaryContainerVariant = SageTintLight,
    onSecondaryContainerVariant = InkSecondaryLight,
    tertiaryContainer = MintContainerLight,
    onTertiaryContainer = OnMintContainerLight,
    tertiaryContainerVariant = MintContainerLight,
    background = LedgerPaperLight,
    onBackground = InkPrimaryLight,
    onBackgroundVariant = InkSecondaryLight,
    surface = LedgerPaperLight,
    onSurface = InkPrimaryLight,
    surfaceVariant = CardWhiteLight,
    onSurfaceSecondary = InkSecondaryLight,
    onSurfaceVariantSummary = InkSecondaryLight,
    onSurfaceVariantActions = InkSecondaryLight,
    disabledOnSurface = OutlineLight,
    surfaceContainer = CardWhiteLight,
    onSurfaceContainer = InkPrimaryLight,
    onSurfaceContainerVariant = InkSecondaryLight,
    surfaceContainerHigh = SageTintLight,
    onSurfaceContainerHigh = InkSecondaryLight,
    surfaceContainerHighest = SageTintLight,
    onSurfaceContainerHighest = InkPrimaryLight,
    outline = OutlineLight,
    dividerLine = DividerLight,
    sliderKeyPoint = ForestGreenLight,
    sliderKeyPointForeground = ForestGreenLight
)

fun habitDarkColorScheme(): Colors = darkColorScheme(
    primary = ForestGreenDark,
    onPrimary = OnForestGreenDark,
    primaryVariant = ForestGreenDark,
    onPrimaryVariant = OnForestGreenDark,
    error = ErrorDark,
    onError = LedgerPaperDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    disabledPrimary = SageTintDark,
    disabledOnPrimary = InkSecondaryDark,
    disabledPrimaryButton = SageTintDark,
    disabledOnPrimaryButton = InkSecondaryDark,
    disabledPrimarySlider = OutlineDark,
    primaryContainer = MintContainerDark,
    onPrimaryContainer = OnMintContainerDark,
    secondary = SageTintDark,
    onSecondary = OnSageTintDark,
    secondaryVariant = SageTintDark,
    onSecondaryVariant = OnSageTintDark,
    disabledSecondary = CardWhiteDark,
    disabledOnSecondary = InkSecondaryDark,
    disabledSecondaryVariant = CardWhiteDark,
    disabledOnSecondaryVariant = InkSecondaryDark,
    secondaryContainer = SageTintDark,
    onSecondaryContainer = OnSageTintDark,
    secondaryContainerVariant = SageTintDark,
    onSecondaryContainerVariant = InkSecondaryDark,
    tertiaryContainer = MintContainerDark,
    onTertiaryContainer = OnMintContainerDark,
    tertiaryContainerVariant = MintContainerDark,
    background = LedgerPaperDark,
    onBackground = InkPrimaryDark,
    onBackgroundVariant = InkSecondaryDark,
    surface = LedgerPaperDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = CardWhiteDark,
    onSurfaceSecondary = InkSecondaryDark,
    onSurfaceVariantSummary = InkSecondaryDark,
    onSurfaceVariantActions = InkSecondaryDark,
    disabledOnSurface = OutlineDark,
    surfaceContainer = CardWhiteDark,
    onSurfaceContainer = InkPrimaryDark,
    onSurfaceContainerVariant = InkSecondaryDark,
    surfaceContainerHigh = SageTintDark,
    onSurfaceContainerHigh = InkSecondaryDark,
    surfaceContainerHighest = SageTintDark,
    onSurfaceContainerHighest = InkPrimaryDark,
    outline = OutlineDark,
    dividerLine = DividerDark,
    sliderKeyPoint = ForestGreenDark,
    sliderKeyPointForeground = ForestGreenDark
)

private val LightHabitExtraColors = HabitColors(
    streakAmber = StreakAmberLight,
    streakAmberContainer = StreakAmberContainerLight
)

private val DarkHabitExtraColors = HabitColors(
    streakAmber = StreakAmberDark,
    streakAmberContainer = StreakAmberContainerDark
)

/** 与 MiuixTheme 对应的扩展访问器：HabitTheme.colorScheme / textStyles / streakAmber。 */
object HabitTheme {
    val colorScheme: Colors
        @Composable
        @ReadOnlyComposable
        get() = MiuixTheme.colorScheme

    val textStyles: TextStyles
        @Composable
        @ReadOnlyComposable
        get() = MiuixTheme.textStyles

    val habitColors: HabitColors
        @Composable
        @ReadOnlyComposable
        get() = LocalHabitColors.current

    val streakAmber: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalHabitColors.current.streakAmber

    val streakAmberContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = LocalHabitColors.current.streakAmberContainer
}

@Composable
fun dangerTextButtonColors(): TextButtonColors = TextButtonColors(
    color = Color.Transparent,
    disabledColor = Color.Transparent,
    textColor = MiuixTheme.colorScheme.error,
    disabledTextColor = MiuixTheme.colorScheme.disabledOnSurface
)

@Composable
fun HabitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    DailyHabitTheme(themeMode = themeMode, darkTheme = darkTheme, content = content)
}

@Composable
fun DailyHabitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val isDark = darkTheme ?: when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = context.findActivity()
            activity?.window?.let { window ->
                runCatching {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !isDark
                        isAppearanceLightNavigationBars = !isDark
                    }
                }
            }
        }
    }
    val colors = if (isDark) habitDarkColorScheme() else habitLightColorScheme()
    val extraColors = if (isDark) DarkHabitExtraColors else LightHabitExtraColors
    MiuixTheme(
        colors = colors,
        textStyles = DailyHabitTextStyles
    ) {
        CompositionLocalProvider(LocalHabitColors provides extraColors) {
            content()
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
