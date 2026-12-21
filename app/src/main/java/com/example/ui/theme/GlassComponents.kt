package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FrostedLightColorScheme = lightColorScheme(
    primary = ObsidianBlack,
    onPrimary = Color.White,
    primaryContainer = AccentCobaltSoft,
    onPrimaryContainer = InkPrimary,
    secondary = AccentCobalt,
    onSecondary = Color.White,
    secondaryContainer = PillSurfaceNeutral,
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

data class DockDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val isProminent: Boolean = false
)

@Composable
fun MistyBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(CanvasLightTop, CanvasLight, CanvasLightBottom)
                )
            )
    ) {
        content()
    }
}

@Composable
fun FrostedLightCard(
    modifier: Modifier = Modifier,
    padding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SurfacePureWhite,
        contentColor = InkPrimary,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 2.dp
    ) {
        MaterialTheme(colorScheme = FrostedLightColorScheme) {
            CompositionLocalProvider(LocalContentColor provides InkPrimary) {
                Column(
                    modifier = Modifier.padding(padding),
                    content = content
                )
            }
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    padding: Dp = 16.dp,
    darkStyle: Boolean = false,
    featuredDark: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgColor = if (featuredDark) ObsidianBlack else SurfacePureWhite
    val borderColor = if (featuredDark) Color(0xFF232730) else HairlineBorder
    val contentInk = if (featuredDark) Color.White else InkPrimary
    val elevation = if (featuredDark) 6.dp else 2.dp

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = bgColor,
        contentColor = contentInk,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = elevation
    ) {
        CompositionLocalProvider(LocalContentColor provides contentInk) {
            Column(
                modifier = Modifier.padding(padding),
                content = content
            )
        }
    }
}

@Composable
fun GlassDarkCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        padding = padding,
        featuredDark = false,
        content = content
    )
}

@Composable
fun GlowingActionPill(
    text: String,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) ObsidianBlack else PillSurfaceNeutral
    val textColor = if (active) Color.White else InkPrimary
    val borderColor = if (active) ObsidianBlack else HairlineBorder
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = PillSurfaceNeutral,
    contentColor: Color = InkPrimary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun FloatingBottomDock(
    destinations: List<DockDestination>,
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    AnimatedVisibility(
        visible = !imeVisible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .widthIn(max = 540.dp)
                .fillMaxWidth()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = Color(0x280F1115),
                        spotColor = Color(0x280F1115)
                    ),
                shape = RoundedCornerShape(28.dp),
                color = SurfacePureWhite,
                border = BorderStroke(1.dp, HairlineBorder)
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEach { dest ->
                        val active = dest.route == currentRoute
                        if (dest.isProminent) {
                            Box(
                                modifier = Modifier
                                    .weight(1.05f)
                                    .height(58.dp)
                                    .clickable { onSelect(dest.route) }
                                    .testTag("dock_${dest.route}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(y = (-4).dp)
                                        .size(52.dp)
                                        .shadow(
                                            elevation = if (active) 10.dp else 6.dp,
                                            shape = CircleShape,
                                            ambientColor = Color(0x330F1115),
                                            spotColor = Color(0x330F1115)
                                        )
                                        .clip(CircleShape)
                                        .background(Color(0xFFECEFF4))
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(if (active) ObsidianBlack else Color(0xFF1B1F27)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = dest.icon,
                                            contentDescription = dest.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = dest.label,
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (active) PillSurfaceNeutral else Color.Transparent)
                                    .clickable { onSelect(dest.route) }
                                    .testTag("dock_${dest.route}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        tint = if (active) ObsidianBlack else InkSecondary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = dest.label,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) ObsidianBlack else InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
