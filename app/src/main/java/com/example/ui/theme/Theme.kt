package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KamarajLightColors = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = RoyalBlueContainer,
    onPrimaryContainer = RoyalBlueDark,
    secondary = GoldenAmber,
    onSecondary = InkDark,
    secondaryContainer = GoldenSoft,
    onSecondaryContainer = GoldenDeep,
    tertiary = EmeraldGreen,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldGreenSoft,
    onTertiaryContainer = Color(0xFF064E29),
    error = FestiveRed,
    onError = Color.White,
    errorContainer = FestiveRedSoft,
    onErrorContainer = Color(0xFF7D0D12),
    background = PosterIvory,
    onBackground = InkDark,
    surface = CardWhite,
    onSurface = InkDark,
    surfaceVariant = PosterCream,
    onSurfaceVariant = InkMuted,
    outline = OutlineSoft,
    outlineVariant = OutlineGold
)

val KamarajShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KamarajTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KamarajLightColors,
        typography = KamarajTypography,
        shapes = KamarajShapes,
        content = content
    )
}
