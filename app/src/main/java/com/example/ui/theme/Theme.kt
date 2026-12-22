package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class TsgSemanticColors(
    val bankerText: Color = SignalCrimson,
    val bankerSolid: Color = SignalCrimsonSolid,
    val bankerBg: Color = SignalCrimsonBg,
    val playerText: Color = SignalPlayerText,
    val playerSolid: Color = SignalPlayerSolid,
    val playerBg: Color = SignalPlayerBg,
    val tieText: Color = SignalEmerald,
    val tieSolid: Color = SignalEmeraldSolid,
    val tieBg: Color = SignalEmeraldBg,
    val gold: Color = AmberGold,
    val goldBg: Color = AmberGoldBg,
    val winText: Color = SignalEmerald,
    val winBg: Color = SignalEmeraldBg,
    val lossText: Color = SignalCrimson,
    val lossBg: Color = SignalCrimsonBg,
    val cardBg: Color = ObsidianCard,
    val elevatedBg: Color = ObsidianElevated,
    val border: Color = ObsidianBorder,
    val borderActive: Color = ObsidianBorderActive,
    val gridLine: Color = GridLineColor,
    val textMuted: Color = TextMuted,
    val textSecondary: Color = TextSecondary
)

val LocalTsgColors = staticCompositionLocalOf { TsgSemanticColors() }

private val DarkColorScheme = darkColorScheme(
    primary = SkyCyan,
    onPrimary = ObsidianCanvas,
    primaryContainer = SkyCyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = AmberGold,
    onSecondary = ObsidianCanvas,
    secondaryContainer = AmberGoldBg,
    onSecondaryContainer = AmberGold,
    tertiary = SignalEmerald,
    onTertiary = ObsidianCanvas,
    tertiaryContainer = SignalEmeraldBg,
    onTertiaryContainer = SignalEmerald,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = Color(0xFF1D2C4D),
    outline = ObsidianBorder,
    outlineVariant = GridLineColor,
    error = SignalCrimson,
    onError = ObsidianCanvas,
    errorContainer = SignalCrimsonBg,
    onErrorContainer = SignalCrimson
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TsgDecoderTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    CompositionLocalProvider(LocalTsgColors provides TsgSemanticColors()) {
        MaterialTheme(
            colorScheme = DarkColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
