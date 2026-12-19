package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
    background = TealBottom,
    onBackground = TextOnDark,
    surface = GlassDarkPanel,
    onSurface = TextOnDark,
    surfaceVariant = TealMid,
    onSurfaceVariant = TextMutedOnDark,
    error = Color(0xFFFCA5A5),
    onError = CoralInk
)

val SkripsiKuShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkripsiKuTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SkripsiKuColorScheme,
        typography = SkripsiKuTypography,
        shapes = SkripsiKuShapes,
        content = content
    )
}
