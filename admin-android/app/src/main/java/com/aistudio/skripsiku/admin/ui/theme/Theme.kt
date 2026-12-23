package com.aistudio.skripsiku.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val EmeraldBg = Color(0xFF18312D)
val EmeraldSurface = Color(0xFF26433E)
val EmeraldSurfaceHigh = Color(0xFF2F524C)
val EmeraldAccent = Color(0xFF1B8A6B)
val EmeraldMint = Color(0xFF7DE2C6)
val FrostedLight = Color(0xFFE8F0ED)
val InkOnLight = Color(0xFF0E2D29)
val AmberGold = Color(0xFFF2C94C)
val DangerCoral = Color(0xFFE05A5A)
val TextMutedDark = Color(0xFFB7CCC6)

private val AdminDarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color.White,
    primaryContainer = EmeraldSurfaceHigh,
    onPrimaryContainer = FrostedLight,
    secondary = AmberGold,
    onSecondary = InkOnLight,
    background = EmeraldBg,
    onBackground = FrostedLight,
    surface = EmeraldSurface,
    onSurface = FrostedLight,
    surfaceVariant = EmeraldSurfaceHigh,
    onSurfaceVariant = TextMutedDark,
    error = DangerCoral,
    onError = Color.White,
    outline = Color(0xFF426A63)
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun SkripsiKuAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminDarkColorScheme,
        shapes = AdminShapes,
        content = content
    )
}
