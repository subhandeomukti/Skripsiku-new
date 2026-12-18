package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SkripsiKuColorScheme = darkColorScheme(
    primary = MintGlow,
    onPrimary = InkDarkTeal,
    primaryContainer = GlassDarkPanel,
    onPrimaryContainer = TextOnDark,
    secondary = FrostedMintSurface,
    onSecondary = InkDarkTeal,
    secondaryContainer = TealMid,
    onSecondaryContainer = TextOnDark,
    tertiary = AmberGold,
    onTertiary = InkDarkTeal,
    background = TealBottom,
    onBackground = TextOnDark,
    surface = GlassDarkPanel,
    onSurface = TextOnDark,
    surfaceVariant = FrostedMintSurface,
    onSurfaceVariant = InkDarkTeal,
    outline = GlassBorderLight,
    error = CoralAlert,
    onError = CoralInk
)

val SkripsiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SkripsiKuTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkripsiKuColorScheme,
        typography = Typography,
        shapes = SkripsiShapes,
        content = content
    )
}
