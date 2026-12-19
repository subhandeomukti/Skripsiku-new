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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    surfaceVariant = Color(0xFFDDE7E3),
    onSurfaceVariant = Color(0xFF1F2937),
    outline = Color(0xFF374151),
    outlineVariant = Color(0xFF9CA3AF),
    error = CoralInk,
    onError = Color.White
)

data class DockDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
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
            ),
        content = content
    )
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
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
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
fun GlassDarkCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = GlassDarkPanel.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, GlassBorderLight),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(padding),
            content = content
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
        Surface(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = CircleShape,
            color = DockWhite,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, InkDarkTeal.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEach { dest ->
                    val active = dest.route == currentRoute
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(CircleShape)
                            .background(if (active) DockActivePill else Color.Transparent)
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
                                tint = if (active) MintGlow else InkMutedTeal,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else InkMutedTeal,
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
