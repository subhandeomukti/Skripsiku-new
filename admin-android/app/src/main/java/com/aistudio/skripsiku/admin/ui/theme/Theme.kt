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

// Clean White + Deep Royal Navy + Soft Ice Lavender-Blue Palette (Reference UI)
val PureCanvas = Color(0xFFFFFFFF)
val SoftCanvas = Color(0xFFF8FAFC)
val RoyalNavy = Color(0xFF0B356A)
val RoyalNavyDark = Color(0xFF07254C)
val IceCard = Color(0xFFEEF3FA)
val IceCardPressed = Color(0xFFE3ECF7)
val SearchPillBg = Color(0xFFF3F6FB)
val HairlineOutline = Color(0xFFE1E7F1)
val BannerOutline = Color(0xFF475569)

val InkPrimary = Color(0xFF101D33)
val InkSecondary = Color(0xFF6B788E)
val InkMuted = Color(0xFF94A3B8)

val SuccessGreen = Color(0xFF16A34A)
val WarningAmber = Color(0xFFD97706)
val DangerCoral = Color(0xFFDC2626)

// Dark Theater Watch Room Palette (Nobar Active Stage)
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
    primary = RoyalNavy,
    onPrimary = Color.White,
    primaryContainer = IceCard,
    onPrimaryContainer = RoyalNavy,
    secondary = RoyalNavyDark,
    onSecondary = Color.White,
    secondaryContainer = SearchPillBg,
    onSecondaryContainer = InkPrimary,
    background = PureCanvas,
    onBackground = InkPrimary,
    surface = PureCanvas,
    onSurface = InkPrimary,
    surfaceVariant = IceCard,
    onSurfaceVariant = InkSecondary,
    error = DangerCoral,
    onError = Color.White,
    outline = HairlineOutline,
    outlineVariant = Color(0xFFCBD5E1)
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
        colorScheme = AdminLightColorScheme,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content
    )
}
