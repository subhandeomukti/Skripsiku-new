package com.aistudio.skripsiku.admin.ui.theme

import android.graphics.Paint as AndroidPaint
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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

// Soft Light Neumorphism Palette (KALAM Admin)
val NeuBase = Color(0xFFE6EAEF)
val NeuTop = Color(0xFFEDF1F5)
val NeuBottom = Color(0xFFDDE3EB)
val NeuSurface = Color(0xFFE9EDF2)
val NeuRaised = Color(0xFFEEF1F5)
val NeuInset = Color(0xFFDCE2EA)
val NeuShadowLight = Color(0xFFFFFFFF)
val NeuShadowDark = Color(0xFFBCC5D3)
val NeuBorderSoft = Color(0x88FFFFFF)
val NeuBorderHairline = Color(0xFFD0D8E3)

// Kept token names mapped cleanly to Soft Light Neumorphism
val CharcoalBase = NeuBase
val CharcoalDeep = NeuBottom
val CharcoalElevated = NeuSurface
val CharcoalSoft = NeuInset
val SpotlightDarkTop = Color(0xFFF1F4F8)
val SpotlightDarkMid = Color(0xFFEAEFF4)
val SpotlightDarkBottom = Color(0xFFDFE5EE)

// Active accent: Crisp Neumorphic Steel/Periwinkle Blue
val GoldMain = Color(0xFF3E7BF0)
val GoldBright = Color(0xFF2459C2)
val GoldMuted = Color(0xFF6B99F2)
val GoldSubtle = Color(0xFFDCE7FA)
val GoldLine = Color(0xFFD0D8E3)
val GoldBorderStrong = Color(0xFFA7C1F0)

val EspressoBgTop = NeuTop
val EspressoBgMid = NeuBase
val EspressoBgBottom = NeuBottom

val SandSurface = NeuInset
val SandDeep = Color(0xFFD1D9E3)
val CharcoalCard = NeuSurface
val BronzeBadge = GoldBright

val CopperLight = GoldMuted
val CopperMid = GoldMain
val CopperDeep = GoldBright
val OnCopperDark = Color(0xFFFFFFFF)
val CreamBadge = GoldSubtle

val ActiveRowFill = GoldSubtle
val ActiveRowBorder = GoldBorderStrong
val LogoLightPlate = Color(0xFFF4F6F9)

// Semantic aliases used across all admin screens
val PureCanvas = NeuBase
val SoftCanvas = NeuSurface
val RoyalNavy = GoldMain
val RoyalNavyDark = GoldBright
val IceCard = NeuSurface
val IceCardPressed = NeuInset
val SearchPillBg = NeuInset
val HairlineOutline = NeuBorderHairline
val BannerOutline = GoldBorderStrong

val InkPrimary = Color(0xFF24313E)     // Bold Slate Charcoal
val InkSecondary = Color(0xFF566575)   // Crisp Muted Slate
val InkMuted = Color(0xFF7B8898)

val SuccessGreen = Color(0xFF0E9162)   // Readable Emerald on Alabaster
val SuccessGreenDot = Color(0xFF10B981)
val SuccessGreenSoft = Color(0xFFD6F0E6)
val SuccessGreenBorder = Color(0xFF8CCFB5)
val WarningAmber = Color(0xFFB56E12)
val DangerCoral = Color(0xFFC93636)

/**
 * Draws an authentic soft light Neumorphism raised surface using dual opposing shadows
 * (top-left pure white highlight + bottom-right cool slate drop shadow) plus a subtle white rim.
 */
fun Modifier.neuRaised(
    cornerRadius: Dp = 22.dp,
    elevation: Dp = 6.dp,
    backgroundColor: Color = NeuSurface,
    shadowLight: Color = NeuShadowLight.copy(alpha = 0.90f),
    shadowDark: Color = NeuShadowDark.copy(alpha = 0.62f),
    showInnerRim: Boolean = true
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val offsetPx = elevation.toPx()
    val blurPx = (elevation.toPx() * 2.1f).coerceAtLeast(1f)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        drawIntoCanvas { canvas ->
            val native = canvas.nativeCanvas
            val darkPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = backgroundColor.toArgb()
                setShadowLayer(blurPx, offsetPx, offsetPx, shadowDark.toArgb())
            }
            native.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, darkPaint)

            val lightPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = backgroundColor.toArgb()
                setShadowLayer(blurPx, -offsetPx * 0.85f, -offsetPx * 0.85f, shadowLight.toArgb())
            }
            native.drawRoundRect(0f, 0f, size.width, size.height, radiusPx, radiusPx, lightPaint)
        }
    } else {
        drawRoundRect(
            color = shadowDark.copy(alpha = shadowDark.alpha * 0.45f),
            topLeft = Offset(offsetPx * 0.65f, offsetPx * 0.65f),
            size = size,
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
        drawRoundRect(
            color = shadowLight.copy(alpha = shadowLight.alpha * 0.65f),
            topLeft = Offset(-offsetPx * 0.55f, -offsetPx * 0.55f),
            size = size,
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
        drawRoundRect(
            color = backgroundColor,
            size = size,
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
    }

    if (showInnerRim) {
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color.Transparent,
                    NeuShadowDark.copy(alpha = 0.16f)
                ),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            size = size,
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/**
 * Draws a soft pressed/inset Neumorphic well (ideal for active toggles, stat badges, and recessed containers).
 */
fun Modifier.neuInset(
    cornerRadius: Dp = 18.dp,
    depth: Dp = 4.dp,
    backgroundColor: Color = NeuInset,
    shadowLight: Color = Color.White.copy(alpha = 0.82f),
    shadowDark: Color = NeuShadowDark.copy(alpha = 0.55f)
): Modifier = this.drawWithContent {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val depthPx = depth.toPx()
    val outerClip = Path().apply {
        addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(radiusPx, radiusPx)))
    }

    drawRoundRect(
        color = backgroundColor,
        size = size,
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )

    clipPath(outerClip) {
        val strokeW = (depthPx * 2.2f).coerceAtLeast(2f)
        // Top-left inner cool shadow
        drawRoundRect(
            color = shadowDark,
            topLeft = Offset(depthPx * 0.45f, depthPx * 0.45f),
            size = Size(size.width + depthPx, size.height + depthPx),
            cornerRadius = CornerRadius(radiusPx + depthPx * 0.3f, radiusPx + depthPx * 0.3f),
            style = Stroke(width = strokeW)
        )
        // Bottom-right inner white highlight
        drawRoundRect(
            color = shadowLight,
            topLeft = Offset(-depthPx * 1.45f, -depthPx * 1.45f),
            size = Size(size.width + depthPx, size.height + depthPx),
            cornerRadius = CornerRadius(radiusPx + depthPx * 0.3f, radiusPx + depthPx * 0.3f),
            style = Stroke(width = strokeW)
        )
    }

    drawContent()
}

private val AdminNeumorphismLightColorScheme = lightColorScheme(
    primary = GoldMain,
    onPrimary = OnCopperDark,
    primaryContainer = GoldSubtle,
    onPrimaryContainer = GoldBright,
    secondary = GoldBright,
    onSecondary = OnCopperDark,
    secondaryContainer = NeuInset,
    onSecondaryContainer = InkPrimary,
    background = NeuBase,
    onBackground = InkPrimary,
    surface = NeuSurface,
    onSurface = InkPrimary,
    surfaceVariant = NeuInset,
    onSurfaceVariant = InkSecondary,
    error = DangerCoral,
    onError = Color.White,
    outline = NeuBorderHairline,
    outlineVariant = GoldBorderStrong
)

private val AdminTypography = Typography(
    headlineMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 28.sp, lineHeight = 33.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
    titleMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary),
    bodyMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, color = InkPrimary),
    bodySmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, color = InkSecondary),
    labelMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkripsiKuAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminNeumorphismLightColorScheme,
        typography = AdminTypography,
        shapes = AdminShapes,
        content = content
    )
}
