package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp

private val ShalimarColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = MaroonDeepest,
    primaryContainer = MaroonCrimson,
    onPrimaryContainer = CreamPure,
    secondary = GoldBright,
    onSecondary = MaroonDeepest,
    secondaryContainer = MaroonElevated,
    onSecondaryContainer = CreamSoft,
    tertiary = CreamCard,
    onTertiary = EspressoInk,
    background = MaroonDeepest,
    onBackground = CreamPure,
    surface = MaroonDark,
    onSurface = CreamPure,
    surfaceVariant = MaroonSurface,
    onSurfaceVariant = CreamMuted,
    surfaceContainerLowest = MaroonDeepest,
    surfaceContainerLow = MaroonDark,
    surfaceContainer = MaroonSurface,
    surfaceContainerHigh = MaroonElevated,
    surfaceContainerHighest = MaroonPrimary,
    outline = GoldPrimary,
    outlineVariant = GoldSubtle,
    error = StatusCancelledFg,
    onError = MaroonDeepest,
    errorContainer = StatusCancelledBg,
    onErrorContainer = StatusCancelledFg
)

val ShalimarShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object ShalimarBrushes {
    val goldGradient = Brush.horizontalGradient(
        colors = listOf(GoldRich, GoldBright, GoldPrimary, GoldRich)
    )
    val goldBorder = Brush.linearGradient(
        colors = listOf(GoldBright, GoldPrimary, GoldDark, GoldBright)
    )
    val maroonBackdrop = Brush.verticalGradient(
        colors = listOf(MaroonDark, MaroonDeepest, ColorMaroonBottom)
    )
    val maroonCard = Brush.verticalGradient(
        colors = listOf(MaroonElevated, MaroonSurface, MaroonDark)
    )
    val heroScrim = Brush.verticalGradient(
        colors = listOf(
            MaroonDeepest.copy(alpha = 0.35f),
            MaroonDeepest.copy(alpha = 0.55f),
            MaroonDeepest.copy(alpha = 0.96f)
        )
    )
}

private val ColorMaroonBottom = MaroonDeepest

@Composable
fun ShalimarTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShalimarColorScheme,
        typography = ShalimarTypography,
        shapes = ShalimarShapes,
        content = content
    )
}
