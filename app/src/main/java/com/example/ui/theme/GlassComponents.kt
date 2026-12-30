package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
                    colors = listOf(NeuTop, NeuBase, NeuBottom)
                )
            )
            .drawBehind {
                // Subtle Neumorphic halftone dot cluster accent matching KALAM Admin
                val dotColor = NeuShadowDark.copy(alpha = 0.25f)
                val spacing = 14.dp.toPx()
                for (row in 0..4) {
                    for (col in 0..5) {
                        drawCircle(
                            color = dotColor,
                            radius = 1.3.dp.toPx(),
                            center = Offset(
                                x = size.width - (col * spacing) - 20.dp.toPx(),
                                y = (row * spacing) + 42.dp.toPx()
                            )
                        )
                    }
                }
            }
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
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 22.dp, elevation = 5.dp, backgroundColor = NeuSurface),
        shape = RoundedCornerShape(22.dp),
        color = NeuSurface,
        contentColor = InkPrimary,
        shadowElevation = 0.dp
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
    val bgColor = if (featuredDark) ObsidianBlack else NeuSurface
    val contentInk = if (featuredDark) Color.White else InkPrimary
    val elevation = if (featuredDark) 7.dp else 5.dp

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .neuRaised(
                cornerRadius = 22.dp,
                elevation = elevation,
                backgroundColor = bgColor,
                showInnerRim = !featuredDark
            )
            .clip(shape)
            .then(clickMod),
        shape = shape,
        color = bgColor,
        contentColor = contentInk,
        shadowElevation = 0.dp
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
    val bgColor = if (active) AccentCobalt else NeuInset
    val textColor = if (active) Color.White else InkPrimary
    val pillModifier = if (active) {
        modifier.neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = bgColor, showInnerRim = false)
    } else {
        modifier.neuInset(cornerRadius = 24.dp, depth = 2.dp, backgroundColor = bgColor)
    }
    Box(
        modifier = pillModifier
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = NeuInset,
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
            fontWeight = FontWeight.Bold,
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
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .widthIn(max = 540.dp)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 32.dp, elevation = 8.dp, backgroundColor = NeuSurface)
                    .clip(CircleShape)
                    .background(NeuSurface)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEach { dest ->
                        val active = dest.route == currentRoute
                        if (dest.isProminent) {
                            Box(
                                modifier = Modifier
                                    .weight(1.05f)
                                    .height(56.dp)
                                    .clickable { onSelect(dest.route) }
                                    .testTag("dock_${dest.route}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(y = (-3).dp)
                                        .size(52.dp)
                                        .neuRaised(
                                            cornerRadius = 26.dp,
                                            elevation = if (active) 6.dp else 4.dp,
                                            backgroundColor = if (active) AccentCobalt else ObsidianBlack,
                                            showInnerRim = false
                                        )
                                        .clip(CircleShape)
                                        .background(if (active) AccentCobalt else ObsidianBlack),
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
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = dest.label,
                                            fontSize = 8.5.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        } else {
                            val itemMod = if (active) {
                                Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .neuInset(cornerRadius = 22.dp, depth = 3.dp, backgroundColor = NeuInset)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { onSelect(dest.route) }
                                    .testTag("dock_${dest.route}")
                            } else {
                                Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable { onSelect(dest.route) }
                                    .testTag("dock_${dest.route}")
                            }
                            Box(
                                modifier = itemMod,
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = dest.label,
                                        tint = if (active) AccentCobalt else InkSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = dest.label,
                                        fontSize = 10.5.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) AccentCobaltDark else InkSecondary,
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
