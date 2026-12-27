package com.aistudio.skripsiku.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.skripsiku.admin.R

val PlayfairDisplayFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Medium),
    Font(R.font.playfair_display, FontWeight.SemiBold),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans, FontWeight.ExtraBold)
)

val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

// Warm Editorial Alabaster, Sand & Charcoal Palette (KALAM Admin)
val EspressoBgTop = Color(0xFFF7F1E9)
val EspressoBgMid = Color(0xFFF7F1E9)
val EspressoBgBottom = Color(0xFFEFE6DA)

val SandSurface = Color(0xFFEDE3D7)
val SandDeep = Color(0xFFE0D2C1)
val CharcoalCard = Color(0xFF1A1715)
val BronzeBadge = Color(0xFFA8896E)

val CopperLight = Color(0xFFD8C3AD)
val CopperMid = Color(0xFF1A1715)
val CopperDeep = Color(0xFFA8896E)
val OnCopperDark = Color(0xFFFFFFFF)
val CreamBadge = Color(0xFFEDE3D7)

val ActiveRowFill = Color(0xFFEDE3D7)
val ActiveRowBorder = Color(0xFFD8C8B6)
val LogoLightPlate = Color(0xFFFFFFFF)

// Semantic aliases used across all admin screens
val PureCanvas = Color(0xFFF7F1E9)
val SoftCanvas = Color(0xFFFFFFFF)
val RoyalNavy = Color(0xFF1A1715)
val RoyalNavyDark = Color(0xFF0F0D0C)
val IceCard = Color(0xFFFFFFFF)
val IceCardPressed = Color(0xFFF2E8DC)
val SearchPillBg = Color(0xFFEDE3D7)
val HairlineOutline = Color(0xFFE6DBD0)
val BannerOutline = Color(0xFFD5C5B4)

val InkPrimary = Color(0xFF1A1715)
val InkSecondary = Color(0xFF6B5F55)
val InkMuted = Color(0xFF918479)

val SuccessGreen = Color(0xFF1F7A4D)
val SuccessGreenDot = Color(0xFF22C55E)
val SuccessGreenSoft = Color(0xFFE7F6EE)
val SuccessGreenBorder = Color(0xFF8CD4AE)
val WarningAmber = Color(0xFFB4690E)
val DangerCoral = Color(0xFFB9382C)

private val AdminEditorialLightColorScheme = lightColorScheme(
    primary = CharcoalCard,
    onPrimary = Color.White,
    primaryContainer = SandSurface,
    onPrimaryContainer = InkPrimary,
    secondary = BronzeBadge,
    onSecondary = Color.White,
    secondaryContainer = SandSurface,
    onSecondaryContainer = InkPrimary,
    background = PureCanvas,
    onBackground = InkPrimary,
    surface = SoftCanvas,
    onSurface = InkPrimary,
    surfaceVariant = SandSurface,
    onSurfaceVariant = InkSecondary,
    error = DangerCoral,
    onError = Color.White,
    outline = HairlineOutline,
    outlineVariant = BannerOutline
)

private val AdminTypography = Typography(
    headlineMedium = TextStyle(fontFamily = PlayfairDisplayFamily, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    headlineSmall = TextStyle(fontFamily = PlayfairDisplayFamily, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    titleLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    titleMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary),
    bodyMedium = TextStyle(fontFamily = InterFontFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, color = InkPrimary),
    bodySmall = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, color = InkSecondary),
    labelMedium = TextStyle(fontFamily = InterFontFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontFamily = InterFontFamily, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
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
        colorScheme = AdminEditorialLightColorScheme,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content
    )
}
