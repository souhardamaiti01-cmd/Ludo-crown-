package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RoyalColorScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = RoyalNavyDeep,
    primaryContainer = RoyalGoldDeep,
    onPrimaryContainer = RoyalCream,
    secondary = GemCyan,
    onSecondary = RoyalNavyDeep,
    secondaryContainer = RoyalNavyElevated,
    onSecondaryContainer = RoyalCream,
    tertiary = EmeraldAccent,
    onTertiary = RoyalNavyDeep,
    background = RoyalNavyDeep,
    onBackground = RoyalCream,
    surface = RoyalNavy,
    onSurface = RoyalCream,
    surfaceVariant = RoyalNavyCard,
    onSurfaceVariant = RoyalMuted,
    outline = RoyalNavyStroke,
    error = RubyAccent,
    onError = RoyalCream
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LudoCrownTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RoyalColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
