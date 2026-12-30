package com.example.ui.theme

import android.app.Activity
import android.graphics.Paint as AndroidPaint
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Draws an authentic soft Neumorphism raised surface using dual opposing shadows
 * (adapted automatically for both Light alabaster and Dark slate themes).
 */
fun Modifier.neuRaised(
    cornerRadius: Dp = 22.dp,
    elevation: Dp = 5.dp,
    backgroundColor: Color = NeuSurface,
    shadowLight: Color = NeuShadowLight.copy(alpha = if (ThemeController.isDarkMode) 0.52f else 0.90f),
    shadowDark: Color = NeuShadowDark.copy(alpha = if (ThemeController.isDarkMode) 0.85f else 0.62f),
    showInnerRim: Boolean = true
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
    val offsetPx = elevation.toPx()
    val blurPx = (elevation.toPx() * 2.0f).coerceAtLeast(1f)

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
        val rimHighlight = if (ThemeController.isDarkMode) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)
        val rimShadow = if (ThemeController.isDarkMode) Color.Black.copy(alpha = 0.28f) else NeuShadowDark.copy(alpha = 0.16f)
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
    depth: Dp = 3.5.dp,
    backgroundColor: Color = NeuInset,
    shadowLight: Color = if (ThemeController.isDarkMode) Color(0x38FFFFFF) else Color.White.copy(alpha = 0.82f),
    shadowDark: Color = NeuShadowDark.copy(alpha = if (ThemeController.isDarkMode) 0.75f else 0.55f)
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
        val strokeW = (depthPx * 2.1f).coerceAtLeast(2f)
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

val SkripsiKuShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkripsiKuTheme(content: @Composable () -> Unit) {
    val isDark = ThemeController.isDarkMode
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
            primary = AccentCobalt,
            onPrimary = Color.White,
            primaryContainer = AccentCobaltSoft,
            onPrimaryContainer = AccentCobaltDark,
            secondary = AccentCobaltDark,
            onSecondary = Color(0xFF0E1117),
            secondaryContainer = NeuInset,
            onSecondaryContainer = InkPrimary,
            background = NeuBase,
            onBackground = InkPrimary,
            surface = NeuSurface,
            onSurface = InkPrimary,
            surfaceVariant = NeuInset,
            onSurfaceVariant = InkSecondary,
            outline = NeuBorderHairline,
            outlineVariant = AccentCobaltBorder,
            error = CoralAlert,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = AccentCobalt,
            onPrimary = Color.White,
            primaryContainer = AccentCobaltSoft,
            onPrimaryContainer = AccentCobaltDark,
            secondary = AccentCobaltDark,
            onSecondary = Color.White,
            secondaryContainer = NeuInset,
            onSecondaryContainer = InkPrimary,
            background = NeuBase,
            onBackground = InkPrimary,
            surface = NeuSurface,
            onSurface = InkPrimary,
            surfaceVariant = NeuInset,
            onSurfaceVariant = InkSecondary,
            outline = NeuBorderHairline,
            outlineVariant = AccentCobaltBorder,
            error = CoralAlert,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SkripsiKuTypography,
        shapes = SkripsiKuShapes,
        content = content
    )
}
