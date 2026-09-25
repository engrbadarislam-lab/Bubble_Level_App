package com.lw.bubble.level.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** App-specific colors not covered by Material's scheme (gauges, glows, tubes). */
@Immutable
data class LevelColors(
    val background: Color,
    val surface: Color,
    val surfaceHi: Color,
    val outline: Color,
    val accent: Color,
    val accentSoft: Color,
    val bubbleGood: Color,
    val bubbleBad: Color,
    val textPrimary: Color,
    val textMuted: Color,
)

enum class AppTheme { DEEP_BLUE, VIBRANT_YELLOW }

private val DeepBlueColors = LevelColors(
    background = DeepBlueBg,
    surface = DeepBlueSurface,
    surfaceHi = DeepBlueSurfaceHi,
    outline = DeepBlueOutline,
    accent = Lime,
    accentSoft = LimeSoft,
    bubbleGood = BubbleLevelGreen,
    bubbleBad = BubbleOffRed,
    textPrimary = TextPrimary,
    textMuted = TextMuted,
)

private val VibrantYellowColors = LevelColors(
    background = YellowBg,
    surface = YellowSurface,
    surfaceHi = YellowSurfaceHi,
    outline = YellowOutline,
    accent = Lime,
    accentSoft = LimeSoft,
    bubbleGood = BubbleLevelGreen,
    bubbleBad = BubbleOffRed,
    textPrimary = TextPrimary,
    textMuted = TextMuted,
)

val LocalLevelColors = staticCompositionLocalOf { DeepBlueColors }

/** Convenience accessor: LevelTheme.colors.accent, etc. */
object LevelTheme {
    val colors: LevelColors
        @Composable get() = LocalLevelColors.current
}

@Composable
fun BubbleLevelTheme(
    appTheme: AppTheme = AppTheme.DEEP_BLUE,
    content: @Composable () -> Unit,
) {
    val levelColors = when (appTheme) {
        AppTheme.DEEP_BLUE -> DeepBlueColors
        AppTheme.VIBRANT_YELLOW -> VibrantYellowColors
    }

    val scheme = darkColorScheme(
        primary = levelColors.accent,
        onPrimary = Color.Black,
        background = levelColors.background,
        onBackground = levelColors.textPrimary,
        surface = levelColors.surface,
        onSurface = levelColors.textPrimary,
        surfaceVariant = levelColors.surfaceHi,
        outline = levelColors.outline,
    )

    androidx.compose.runtime.CompositionLocalProvider(LocalLevelColors provides levelColors) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(),
            content = content,
        )
    }
}
