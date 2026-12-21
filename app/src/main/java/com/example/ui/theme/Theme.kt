package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SkripsiKuColorScheme = lightColorScheme(
    primary = ObsidianBlack,
    onPrimary = Color.White,
    primaryContainer = PillSurfaceNeutral,
    onPrimaryContainer = InkPrimary,
    secondary = AccentCobalt,
    onSecondary = Color.White,
    secondaryContainer = AccentCobaltSoft,
    onSecondaryContainer = InkPrimary,
    background = CanvasLight,
    onBackground = InkPrimary,
    surface = SurfacePureWhite,
    onSurface = InkPrimary,
    surfaceVariant = PillSurfaceNeutral,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorderStrong,
    outlineVariant = HairlineBorder,
    error = CoralAlert,
    onError = Color.White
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
