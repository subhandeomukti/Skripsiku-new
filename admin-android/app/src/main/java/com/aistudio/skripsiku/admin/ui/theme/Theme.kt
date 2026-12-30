package com.aistudio.skripsiku.admin.ui.theme

import android.app.Activity
import android.graphics.Paint as AndroidPaint
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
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

// Reactive Soft Light & Soft Dark Neumorphism Palette (KALAM Admin)
val NeuBase: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF1E242D) else Color(0xFFE6EAEF)

val NeuTop: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF232A35) else Color(0xFFEDF1F5)

val NeuBottom: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF181D25) else Color(0xFFDDE3EB)

val NeuSurface: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF242B36) else Color(0xFFE9EDF2)

val NeuRaised: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF2A323F) else Color(0xFFEEF1F5)

val NeuInset: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF191F27) else Color(0xFFDCE2EA)

val NeuShadowLight: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF333D4D) else Color(0xFFFFFFFF)

val NeuShadowDark: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF0E1117) else Color(0xFFBCC5D3)

val NeuBorderSoft: Color
    get() = if (AdminThemeController.isDarkMode) Color(0x28FFFFFF) else Color(0x88FFFFFF)

val NeuBorderHairline: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF313B4B) else Color(0xFFD0D8E3)

// Kept token names mapped dynamically to Soft Light / Dark Neumorphism
val CharcoalBase: Color get() = NeuBase
val CharcoalDeep: Color get() = NeuBottom
val CharcoalElevated: Color get() = NeuSurface
val CharcoalSoft: Color get() = NeuInset
val SpotlightDarkTop: Color get() = NeuRaised
val SpotlightDarkMid: Color get() = NeuSurface
val SpotlightDarkBottom: Color get() = NeuBottom

// Active accent: Crisp Neumorphic Steel/Periwinkle Blue
val GoldMain: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF528BFF) else Color(0xFF3E7BF0)

val GoldBright: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF82ADFF) else Color(0xFF2459C2)

val GoldMuted: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF6B99F2) else Color(0xFF6B99F2)

val GoldSubtle: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF243657) else Color(0xFFDCE7FA)

val GoldLine: Color get() = NeuBorderHairline

val GoldBorderStrong: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF3E5C96) else Color(0xFFA7C1F0)

val EspressoBgTop: Color get() = NeuTop
val EspressoBgMid: Color get() = NeuBase
val EspressoBgBottom: Color get() = NeuBottom

val SandSurface: Color get() = NeuInset
val SandDeep: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF151920) else Color(0xFFD1D9E3)
val CharcoalCard: Color get() = NeuSurface
val BronzeBadge: Color get() = GoldBright

val CopperLight: Color get() = GoldMuted
val CopperMid: Color get() = GoldMain
val CopperDeep: Color get() = GoldBright
val OnCopperDark = Color(0xFFFFFFFF)
val CreamBadge: Color get() = GoldSubtle

val ActiveRowFill: Color get() = GoldSubtle
val ActiveRowBorder: Color get() = GoldBorderStrong
val LogoLightPlate: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFFEDF1F5) else Color(0xFFF4F6F9)

// Semantic aliases used across all admin screens
val PureCanvas: Color get() = NeuBase
val SoftCanvas: Color get() = NeuSurface
val RoyalNavy: Color get() = GoldMain
val RoyalNavyDark: Color get() = GoldBright
val IceCard: Color get() = NeuSurface
val IceCardPressed: Color get() = NeuInset
val SearchPillBg: Color get() = NeuInset
val HairlineOutline: Color get() = NeuBorderHairline
val BannerOutline: Color get() = GoldBorderStrong

val InkPrimary: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFFEDF2F7) else Color(0xFF24313E)

val InkSecondary: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF9BA8B8) else Color(0xFF566575)

val InkMuted: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF728091) else Color(0xFF7B8898)

val SuccessGreen: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF34D399) else Color(0xFF0E9162)

val SuccessGreenDot = Color(0xFF10B981)

val SuccessGreenSoft: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF16362C) else Color(0xFFD6F0E6)

val SuccessGreenBorder: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFF2A6652) else Color(0xFF8CCFB5)

val WarningAmber: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFFF5B041) else Color(0xFFB56E12)

val DangerCoral: Color
    get() = if (AdminThemeController.isDarkMode) Color(0xFFF87171) else Color(0xFFC93636)

/**
 * Draws an authentic soft Neumorphism raised surface using dual opposing shadows
 * adapted automatically for Light and Dark modes.
 */
fun Modifier.neuRaised(
    cornerRadius: Dp = 22.dp,
    elevation: Dp = 6.dp,
    backgroundColor: Color = NeuSurface,
    shadowLight: Color = NeuShadowLight.copy(alpha = if (AdminThemeController.isDarkMode) 0.52f else 0.90f),
    shadowDark: Color = NeuShadowDark.copy(alpha = if (AdminThemeController.isDarkMode) 0.85f else 0.62f),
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
        val rimHighlight = if (AdminThemeController.isDarkMode) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)
        val rimShadow = if (AdminThemeController.isDarkMode) Color.Black.copy(alpha = 0.28f) else NeuShadowDark.copy(alpha = 0.16f)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(rimHighlight, Color.Transparent, rimShadow),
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
 * Draws a soft pressed/inset Neumorphic well adapted automatically for Light and Dark modes.
 */
fun Modifier.neuInset(
    cornerRadius: Dp = 18.dp,
    depth: Dp = 4.dp,
    backgroundColor: Color = NeuInset,
    shadowLight: Color = if (AdminThemeController.isDarkMode) Color(0x38FFFFFF) else Color.White.copy(alpha = 0.82f),
    shadowDark: Color = NeuShadowDark.copy(alpha = if (AdminThemeController.isDarkMode) 0.75f else 0.55f)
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
        drawRoundRect(
            color = shadowDark,
            topLeft = Offset(depthPx * 0.45f, depthPx * 0.45f),
            size = Size(size.width + depthPx, size.height + depthPx),
            cornerRadius = CornerRadius(radiusPx + depthPx * 0.3f, radiusPx + depthPx * 0.3f),
            style = Stroke(width = strokeW)
        )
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

private val AdminShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkripsiKuAdminTheme(content: @Composable () -> Unit) {
    val isDark = AdminThemeController.isDarkMode
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = GoldMain,
            onPrimary = OnCopperDark,
            primaryContainer = GoldSubtle,
            onPrimaryContainer = GoldBright,
            secondary = GoldBright,
            onSecondary = Color(0xFF0E1117),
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
    } else {
        lightColorScheme(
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
    }

    val typography = Typography(
        headlineMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 28.sp, lineHeight = 33.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary, letterSpacing = (-0.5).sp),
        headlineSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary, letterSpacing = (-0.3).sp),
        titleLarge = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = InkPrimary),
        titleMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary),
        bodyMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, color = InkPrimary),
        bodySmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, color = InkSecondary),
        labelMedium = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold),
        labelSmall = TextStyle(fontFamily = PlusJakartaSansFamily, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = AdminShapes,
        content = content
    )
}
