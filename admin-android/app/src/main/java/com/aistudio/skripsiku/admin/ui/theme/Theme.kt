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

// Warm Espresso & Brushed Copper-Bronze Workspace Palette (KALAM Admin)
val EspressoBgTop = Color(0xFF33231D)
val EspressoBgMid = Color(0xFF241915)
val EspressoBgBottom = Color(0xFF1A120F)

val CopperLight = Color(0xFFE7BC9A)
val CopperMid = Color(0xFFC88D66)
val CopperDeep = Color(0xFF8C5A3C)
val OnCopperDark = Color(0xFF201410)
val CreamBadge = Color(0xFFF3EAD7)

val ActiveRowFill = Color(0x28C88D66)
val ActiveRowBorder = Color(0x66D9AE8B)
val LogoLightPlate = Color(0xFFF7F7F7)

// Preserved semantic aliases remapped to warm dark espresso-bronze theme
val PureCanvas = EspressoBgMid
val SoftCanvas = Color(0xFF2C1F1A)
val RoyalNavy = CopperDeep
val RoyalNavyDark = Color(0xFF6F452C)
val IceCard = Color(0xFF31231D)
val IceCardPressed = Color(0xFF3D2C24)
val SearchPillBg = Color(0xFF2C1F1A)
val HairlineOutline = Color(0xFF4A372E)
val BannerOutline = Color(0xFF7B5C4A)

val InkPrimary = Color(0xFFF6EFEA)
val InkSecondary = Color(0xFFC3B0A2)
val InkMuted = Color(0xFF938073)

val SuccessGreen = Color(0xFF4ADE80)
val WarningAmber = Color(0xFFF5B942)
val DangerCoral = Color(0xFFF87171)

private val AdminDarkColorScheme = darkColorScheme(
    primary = CopperMid,
    onPrimary = OnCopperDark,
    primaryContainer = IceCard,
    onPrimaryContainer = InkPrimary,
    secondary = CopperLight,
    onSecondary = OnCopperDark,
    secondaryContainer = SearchPillBg,
    onSecondaryContainer = InkPrimary,
    background = EspressoBgMid,
    onBackground = InkPrimary,
    surface = SoftCanvas,
    onSurface = InkPrimary,
    surfaceVariant = IceCard,
    onSurfaceVariant = InkSecondary,
    error = DangerCoral,
    onError = OnCopperDark,
    outline = HairlineOutline,
    outlineVariant = BannerOutline
)

private val AdminTypography = Typography(
    headlineMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    headlineSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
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
        colorScheme = AdminDarkColorScheme,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content
    )
}
