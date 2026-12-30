package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOverlaySubtle = androidx.compose.ui.graphics.Color(0xFF1F2A44)

private val FaceTalkColorScheme = darkColorScheme(
    primary = ElectricCoral,
    onPrimary = PearlText,
    primaryContainer = CoralContainer,
    onPrimaryContainer = CoralLight,
    secondary = HoloCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanLight,
    tertiary = StudioGold,
    onTertiary = ObsidianBg,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = StudioGold,
    background = ObsidianBg,
    onBackground = PearlText,
    surface = MidnightSurface,
    onSurface = PearlText,
    surfaceVariant = SlateCard,
    onSurfaceVariant = MutedText,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateCardHigh,
    surfaceContainerHighest = SlateBorder,
    outline = SlateBorder,
    outlineVariant = ColorOverlaySubtle,
    error = RoseAlert,
    onError = ObsidianBg,
)

val FaceTalkShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FaceTalkTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FaceTalkColorScheme,
        typography = FaceTalkTypography,
        shapes = FaceTalkShapes,
        content = content,
    )
}
