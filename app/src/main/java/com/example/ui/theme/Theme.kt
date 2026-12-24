package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GharchKhorColorScheme = darkColorScheme(
    primary = MushroomCrimson,
    onPrimary = CapCream,
    primaryContainer = MushroomCrimsonDark,
    onPrimaryContainer = CapCream,
    secondary = CoinGold,
    onSecondary = TwilightIndigo,
    secondaryContainer = CoinGoldDeep,
    onSecondaryContainer = CapCream,
    tertiary = EmeraldGlow,
    onTertiary = TwilightIndigo,
    background = TwilightIndigo,
    onBackground = TextLight,
    surface = TwilightSurface,
    onSurface = TextLight,
    surfaceVariant = TwilightSurfaceHigh,
    onSurfaceVariant = TextMuted,
    outline = TwilightBorder,
    error = DangerRose,
    onError = TextLight
)

private val GharchKhorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GharchKhorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GharchKhorColorScheme,
        typography = AppTypography,
        shapes = GharchKhorShapes,
        content = content
    )
}
