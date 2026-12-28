package com.aistudio.skripsiku.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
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

// Luxury Dark Matte Charcoal & Champagne Gold Palette (KALAM Admin)
val CharcoalBase = Color(0xFF1C1B1B)
val CharcoalDeep = Color(0xFF141313)
val CharcoalElevated = Color(0xFF242322)
val CharcoalSoft = Color(0xFF2C2A28)
val SpotlightDarkTop = Color(0xFF28241D)
val SpotlightDarkMid = Color(0xFF22201C)
val SpotlightDarkBottom = Color(0xFF1A1918)

val GoldMain = Color(0xFFC9A86A)
val GoldBright = Color(0xFFE2C688)
val GoldMuted = Color(0xFF9A8152)
val GoldSubtle = Color(0x1AC9A86A)
val GoldLine = Color(0x29C9A86A)
val GoldBorderStrong = Color(0x59C9A86A)

val EspressoBgTop = CharcoalBase
val EspressoBgMid = CharcoalBase
val EspressoBgBottom = CharcoalDeep

val SandSurface = CharcoalSoft
val SandDeep = Color(0xFF35322F)
val CharcoalCard = SpotlightDarkTop
val BronzeBadge = GoldBright

val CopperLight = GoldBright
val CopperMid = GoldMain
val CopperDeep = GoldMuted
val OnCopperDark = Color(0xFF1C1B1B)
val CreamBadge = GoldSubtle

val ActiveRowFill = GoldSubtle
val ActiveRowBorder = GoldBorderStrong
val LogoLightPlate = Color(0xFFF3EFE6)

// Semantic aliases used across all admin screens
val PureCanvas = CharcoalBase
val SoftCanvas = CharcoalElevated
val RoyalNavy = GoldMain
val RoyalNavyDark = GoldMuted
val IceCard = CharcoalElevated
val IceCardPressed = CharcoalSoft
val SearchPillBg = CharcoalSoft
val HairlineOutline = GoldLine
val BannerOutline = GoldBorderStrong

val InkPrimary = Color(0xFFF3EFE6)     // Warm Ivory
val InkSecondary = Color(0xFFA39E93)   // Warm Gray
val InkMuted = Color(0xFF7D786E)

val SuccessGreen = Color(0xFF5FB88F)   // Soft Emerald from reference
val SuccessGreenDot = Color(0xFF5FB88F)
val SuccessGreenSoft = Color(0xFF1D3028)
val SuccessGreenBorder = Color(0xFF438768)
val WarningAmber = Color(0xFFE2A94F)
val DangerCoral = Color(0xFFE06C61)

private val AdminLuxuryDarkGoldColorScheme = darkColorScheme(
    primary = GoldMain,
    onPrimary = OnCopperDark,
    primaryContainer = GoldSubtle,
    onPrimaryContainer = GoldBright,
    secondary = GoldBright,
    onSecondary = OnCopperDark,
    secondaryContainer = CharcoalSoft,
    onSecondaryContainer = InkPrimary,
    background = CharcoalBase,
    onBackground = InkPrimary,
    surface = CharcoalElevated,
    onSurface = InkPrimary,
    surfaceVariant = CharcoalSoft,
    onSurfaceVariant = InkSecondary,
    error = DangerCoral,
    onError = Color.White,
    outline = GoldLine,
    outlineVariant = GoldBorderStrong
)

private val AdminTypography = Typography(
    headlineMedium = TextStyle(fontFamily = PlayfairDisplayFamily, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    headlineSmall = TextStyle(fontFamily = PlayfairDisplayFamily, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    titleLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    titleMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary),
    bodyMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, color = InkPrimary),
    bodySmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, color = InkSecondary),
    labelMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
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
        colorScheme = AdminLuxuryDarkGoldColorScheme,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content
    )
}
