package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ScannerDarkColorScheme = darkColorScheme(
    primary = SkyAccent,
    onPrimary = TextPrimary,
    primaryContainer = DeepNavyHeader,
    onPrimaryContainer = SkyPale,
    secondary = EmeraldAccent,
    onSecondary = TextPrimary,
    secondaryContainer = CardSurface,
    onSecondaryContainer = EmeraldTint,
    tertiary = GoldAccent,
    onTertiary = MidnightBg,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = GlassPanel,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextMuted,
    outline = BorderSubtle,
    outlineVariant = BorderGlow,
    error = DangerRed,
    onError = TextPrimary
)

private val ScannerShapes = Shapes(
    small = RoundedCornerShape(9.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun AkashScannerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ScannerDarkColorScheme,
        typography = AppTypography,
        shapes = ScannerShapes,
        content = content
    )
}
