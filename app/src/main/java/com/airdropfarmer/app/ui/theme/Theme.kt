package com.airdropfarmer.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkCryptoColorScheme = darkColorScheme(
    primary = SignalEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = SignalEmeraldContainer,
    onPrimaryContainer = SignalEmerald,
    secondary = IntelCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = IntelCyanContainer,
    onSecondaryContainer = IntelCyan,
    tertiary = PulseViolet,
    onTertiary = ObsidianBg,
    tertiaryContainer = PulseVioletContainer,
    onTertiaryContainer = PulseViolet,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceVariant,
    surfaceContainerHigh = SlateSurfaceHigh,
    surfaceContainerHighest = SlateBorder,
    outline = SlateBorder,
    outlineVariant = ColorTokens.SubtleDividerDark,
    error = CoralRisk,
    onError = ObsidianBg,
    errorContainer = CoralContainer,
    onErrorContainer = CoralRisk
)

private val LightCryptoColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightSurface,
    secondary = LightSecondary,
    onSecondary = LightSurface,
    tertiary = LightTertiary,
    onTertiary = LightSurface,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightBg,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightBorder,
    surfaceContainerHighest = LightBorder,
    outline = LightBorder,
    error = androidx.compose.ui.graphics.Color(0xFFBE123C),
    onError = LightSurface
)

object ColorTokens {
    val SubtleDividerDark = androidx.compose.ui.graphics.Color(0xFF1A263D)
}

val AirdropShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AirdropFarmerTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkCryptoColorScheme else LightCryptoColorScheme,
        typography = AirdropTypography,
        shapes = AirdropShapes,
        content = content
    )
}
