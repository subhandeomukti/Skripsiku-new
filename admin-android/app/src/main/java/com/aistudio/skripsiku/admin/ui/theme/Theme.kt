package com.aistudio.skripsiku.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Image 2 — Tactile Cool Slate & Frosted Claymorphic Admin Palette
val SlateCanvasTop = Color(0xFFD5E0E6)
val SlateCanvasBottom = Color(0xFFBECAD3)
val SlateCanvas = Color(0xFFC8D5DD)
val NavySidebar = Color(0xFF233546)
val NavySidebarDark = Color(0xFF1A2937)
val NavySidebarPill = Color(0xFFDCE6EC)
val FrostSurface = Color(0xFFDCE6EC)
val FrostCardLight = Color(0xFFE5EDF2)
val FrostBorderLight = Color(0xFFF6FAFC)
val FrostShadowTint = Color(0xFF97A9B5)

val HeroSlateStart = Color(0xFF475C6C)
val HeroSlateEnd = Color(0xFF5D7484)
val TealAction = Color(0xFF3A7D8C)
val TealActionLight = Color(0xFF5B9EAA)

val InkPrimary = Color(0xFF1B2B38)
val InkSecondary = Color(0xFF4A5E6D)
val InkMuted = Color(0xFF6B7F8E)

val TileMint = Color(0xFF8ECBC7)
val TileSlate = Color(0xFFB6C3CD)
val TileIce = Color(0xFFDDE7EE)
val TilePeriwinkle = Color(0xFF8D90B9)

val ChartIce = Color(0xFFD8E4EC)
val ChartAqua = Color(0xFF7BC4CD)
val ChartTeal = Color(0xFF316C7D)
val ChartBlue = Color(0xFF5A8FBA)
val ChartPurple = Color(0xFF5C56A8)

val SuccessGreen = Color(0xFF1E8E63)
val WarningAmber = Color(0xFFD9822B)
val DangerCoral = Color(0xFFD64545)

// Image 3 — Dark Theater Watch Party Palette
val TheaterBg = Color(0xFF071022)
val TheaterCard = Color(0xFF0F1C36)
val TheaterCardAlt = Color(0xFF162749)
val TheaterStroke = Color(0xFF253C66)
val TheaterStage = Color(0xFF050A14)
val TheaterBlue = Color(0xFF1474FF)
val TheaterRed = Color(0xFFE53935)
val TheaterGreen = Color(0xFF22C55E)
val TheaterGold = Color(0xFFFACC15)
val TheaterText = Color(0xFFF8FAFC)
val TheaterTextMuted = Color(0xFF94A3B8)

private val AdminLightColorScheme = lightColorScheme(
    primary = TealAction,
    onPrimary = Color.White,
    primaryContainer = TileMint,
    onPrimaryContainer = InkPrimary,
    secondary = NavySidebar,
    onSecondary = Color.White,
    secondaryContainer = FrostCardLight,
    onSecondaryContainer = InkPrimary,
    tertiary = ChartPurple,
    onTertiary = Color.White,
    background = SlateCanvas,
    onBackground = InkPrimary,
    surface = FrostSurface,
    onSurface = InkPrimary,
    surfaceVariant = FrostCardLight,
    onSurfaceVariant = InkSecondary,
    error = DangerCoral,
    onError = Color.White,
    outline = Color(0xFFA7B8C4),
    outlineVariant = Color(0xFFC2D0D9)
)

private val AdminTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, color = InkPrimary),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, color = InkSecondary),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkripsiKuAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminLightColorScheme,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content
    )
}
