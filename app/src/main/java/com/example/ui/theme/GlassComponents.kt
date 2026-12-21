package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

private val FrostedLightColorScheme = lightColorScheme(
    primary = DockActivePill,
    onPrimary = Color.White,
    primaryContainer = MintSoftBadge,
    onPrimaryContainer = Color.Black,
    secondary = DockActivePill,
    onSecondary = Color.White,
    secondaryContainer = MintSoftBadge,
    onSecondaryContainer = Color.Black,
    background = FrostedMintSurface,
    onBackground = Color.Black,
    surface = FrostedMintElevated,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE5ECF5),
    onSurfaceVariant = Color(0xFF1F2937),
    outline = Color(0xFF374151),
    outlineVariant = Color(0xFF9CA3AF),
    error = CoralInk,
    onError = Color.White
)

private val LiquidGlassBorderBrush: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            Color(0xC2FFFFFF),
            Color(0x4DFFFFFF),
            Color(0x88FFFFFF)
        )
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
                    colors = listOf(TealDeepTop, TealMid, TealBottom)
                )
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_misty_forest_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle atmospheric scrim: gives white header text strong contrast over pale mist
        // while keeping the foggy pine silhouettes clear in the middle and dark base below.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x42373E47),
                        0.28f to Color(0x1E2D333B),
                        0.55f to Color(0x1F181D24),
                        0.82f to Color(0x66090D12),
                        1.0f to Color(0xB805070A)
                    )
                )
        )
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
        shape = RoundedCornerShape(24.dp),
        color = FrostedMintSurface.copy(alpha = 0.96f),
        contentColor = Color.Black,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.78f)),
        shadowElevation = 6.dp
    ) {
        MaterialTheme(colorScheme = FrostedLightColorScheme) {
            CompositionLocalProvider(LocalContentColor provides Color.Black) {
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
    shape: Shape = RoundedCornerShape(24.dp),
    padding: Dp = 16.dp,
    darkStyle: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val bgBrush = if (darkStyle) {
        Brush.verticalGradient(
            colors = listOf(DarkGlassTop, DarkGlassBottom)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(LiquidGlassTop, LiquidGlassMid, LiquidGlassBottom)
        )
    }
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(width = 1.dp, brush = LiquidGlassBorderBrush, shape = shape)
            .then(clickMod)
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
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
        shape = RoundedCornerShape(24.dp),
        padding = padding,
        darkStyle = true,
        content = content
    )
}

@Composable
fun GlowingActionPill(
    text: String,
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    val bgColor = if (active) GlowingPillFill else Color(0x3DFFFFFF)
    val textColor = if (active) InkDarkTeal else Color.White
    val borderBrush = if (active) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White,
                GlowingPillBorder,
                LuminousBlueGlow
            )
        )
    } else {
        LiquidGlassBorderBrush
    }
    Box(
        modifier = modifier
            .then(
                if (active) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = shape,
                        ambientColor = LuminousBlueGlow,
                        spotColor = LuminousBlue
                    )
                } else Modifier
            )
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (active) 2.dp else 1.dp,
                brush = borderBrush,
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color = MintSoftBadge,
    contentColor: Color = InkDarkTeal,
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
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black,
                    spotColor = Color.Black
                )
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x88374151),
                            Color(0xBD0F172A),
                            Color(0xD605080D)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = LiquidGlassBorderBrush,
                    shape = CircleShape
                )
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 5.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val active = dest.route == currentRoute
                    if (dest.isProminent) {
                        Box(
                            modifier = Modifier
                                .weight(1.08f)
                                .height(60.dp)
                                .padding(horizontal = 2.dp)
                                .shadow(
                                    elevation = if (active) 18.dp else 12.dp,
                                    shape = CircleShape,
                                    ambientColor = LuminousBlueGlow,
                                    spotColor = if (active) MintGlow else LuminousBlue
                                )
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                MintGlow,
                                                LuminousBlueGlow,
                                                Color(0xFF1D4ED8)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF60A5FA),
                                                Color(0xFF2563EB),
                                                Color(0xFF0F3D5E)
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = if (active) 1.8.dp else 1.2.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White,
                                            LuminousBlueLight,
                                            MintGlow.copy(alpha = 0.8f)
                                        )
                                    ),
                                    shape = CircleShape
                                )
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
                                    tint = if (active) InkDarkTeal else Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) InkDarkTeal else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .then(
                                    if (active) {
                                        Modifier
                                            .shadow(
                                                elevation = 12.dp,
                                                shape = CircleShape,
                                                ambientColor = LuminousBlueGlow,
                                                spotColor = LuminousBlue
                                            )
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color(0xFF93C5FD),
                                                        Color(0xFF2563EB),
                                                        Color(0xFF1D4ED8)
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.2.dp,
                                                brush = Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color(0xE6FFFFFF),
                                                        Color(0x5593C5FD),
                                                        Color(0xB360A5FA)
                                                    )
                                                ),
                                                shape = CircleShape
                                            )
                                    } else {
                                        Modifier.clip(CircleShape)
                                    }
                                )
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
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                                Text(
                                    text = dest.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = Color.White,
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
