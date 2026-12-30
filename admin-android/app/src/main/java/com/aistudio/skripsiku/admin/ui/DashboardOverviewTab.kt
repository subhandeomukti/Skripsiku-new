package com.aistudio.skripsiku.admin.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.skripsiku.admin.BuildConfig
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBright
import com.aistudio.skripsiku.admin.ui.theme.GoldMain
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.LogoLightPlate
import com.aistudio.skripsiku.admin.ui.theme.NeuBase
import com.aistudio.skripsiku.admin.ui.theme.NeuInset
import com.aistudio.skripsiku.admin.ui.theme.NeuShadowDark
import com.aistudio.skripsiku.admin.ui.theme.NeuSurface
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlusJakartaSansFamily
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenDot
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenSoft
import com.aistudio.skripsiku.admin.ui.theme.AdminThemeController
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber
import com.aistudio.skripsiku.admin.ui.theme.neuInset
import com.aistudio.skripsiku.admin.ui.theme.neuRaised
import java.util.Calendar
import kotlinx.coroutines.delay

/**
 * Shared raised Neumorphism card used across all KALAM Admin screens.
 */
@Composable
fun FrostCard(
    modifier: Modifier = Modifier,
    containerColor: Color = IceCard,
    border: BorderStroke? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.neuRaised(
            cornerRadius = 22.dp,
            elevation = 5.dp,
            backgroundColor = containerColor
        ),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = border,
        shadowElevation = 0.dp
    ) {
        content()
    }
}

@Composable
fun DashboardOverviewTab(
    ui: AdminDashboardUiState,
    auth: AdminAuthState.Authorized,
    onOpenAdmins: () -> Unit,
    onOpenDosen: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDevStaging: () -> Unit,
    onOpenDeoAi: () -> Unit,
    onOpenManageAll: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeLecturers = ui.lecturers.count { it.status == "ACTIVE" }
    val pendingReports = ui.reports.count { it.status == "MENUNGGU" }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val onlineUsers = ui.userLogs.count { it.isRecentlyActive(nowMillis) }
    val initials = rememberInitials(auth.displayName)
    val greeting = remember(nowMillis) { timeGreeting() }
    val roleLine = if (auth.isFounder) {
        "FOUNDER  •  KALAM ADMIN  •  v${BuildConfig.VERSION_NAME}"
    } else {
        "CLOUD ADMIN  •  KALAM  •  v${BuildConfig.VERSION_NAME}"
    }
    val recentFeed = remember(ui.userLogs, nowMillis) {
        ui.userLogs.take(4)
    }

    val pulseTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(NeuBase)
            .drawBehind {
                // Subtle Neumorphic halftone dot cluster accent (echoing reference artwork)
                val dotColor = NeuShadowDark.copy(alpha = 0.28f)
                val spacing = 14.dp.toPx()
                for (row in 0..4) {
                    for (col in 0..5) {
                        drawCircle(
                            color = dotColor,
                            radius = 1.4.dp.toPx(),
                            center = Offset(
                                x = size.width - (col * spacing) - 24.dp.toPx(),
                                y = (row * spacing) + 18.dp.toPx()
                            )
                        )
                    }
                }
            },
        contentPadding = PaddingValues(top = 14.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Bold Neumorphism Editorial Header + Raised Metric Tile ("ONLINE 04")
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top pill eyebrow + circular raised action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .neuRaised(cornerRadius = 50.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                            .clip(CircleShape)
                            .background(NeuSurface)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (ui.maintenance.isMaintenance) DangerCoral else SuccessGreenDot)
                            )
                            Text(
                                text = greeting.uppercase(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = InkSecondary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val toggleCtx = androidx.compose.ui.platform.LocalContext.current
                        val isDark = AdminThemeController.isDarkMode
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                .clip(CircleShape)
                                .background(NeuSurface)
                                .clickable { AdminThemeController.toggle(toggleCtx) }
                                .testTag("admin_theme_toggle_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (isDark) "Aktifkan mode terang" else "Aktifkan mode gelap",
                                tint = if (isDark) WarningAmber else InkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(modifier = Modifier.size(48.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                    .clip(CircleShape)
                                    .background(NeuSurface)
                                    .clickable(onClick = onOpenTemplates)
                                    .testTag("home_notifications_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsNone,
                                    contentDescription = "Notifikasi laporan",
                                    tint = if (pendingReports > 0) GoldMain else InkPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            if (pendingReports > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-10).dp, y = 10.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(DangerCoral)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                .clip(CircleShape)
                                .background(NeuSurface)
                                .clickable(onClick = onOpenProfile)
                                .testTag("home_card_profile"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Profil dan tim admin",
                                tint = InkPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }

                // Bold Typographic Title + Raised Square Online Counter Badge (echoing DAY 08)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "KALAM",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.8).sp,
                            color = InkPrimary
                        )
                        Text(
                            text = "ADMIN.",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 32.sp,
                            lineHeight = 33.sp,
                            letterSpacing = (-0.8).sp,
                            color = GoldMain
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "SOFT CONTROL  •  CLOUD SYNC",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.6.sp,
                            color = InkSecondary
                        )
                    }

                    // Raised Counter Badge matching "DAY 08"
                    Box(
                        modifier = Modifier
                            .size(width = 86.dp, height = 88.dp)
                            .neuRaised(cornerRadius = 22.dp, elevation = 6.dp, backgroundColor = NeuSurface)
                            .clip(RoundedCornerShape(22.dp))
                            .background(NeuSurface)
                            .clickable(onClick = onOpenUsers),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "ONLINE",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = if (onlineUsers > 0) SuccessGreen else InkSecondary
                            )
                            Text(
                                text = onlineUsers.toString().padStart(2, '0'),
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 32.sp,
                                lineHeight = 34.sp,
                                color = if (onlineUsers > 0) SuccessGreen else InkMuted
                            )
                        }
                    }
                }

                // Raised Founder Profile Card with Recessed Avatar Ring
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(cornerRadius = 26.dp, elevation = 6.dp, backgroundColor = NeuSurface)
                        .clip(RoundedCornerShape(26.dp))
                        .background(NeuSurface)
                        .clickable(onClick = onOpenProfile)
                        .testTag("home_profile_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(modifier = Modifier.size(66.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .neuInset(cornerRadius = 33.dp, depth = 3.dp, backgroundColor = NeuInset)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(LogoLightPlate),
                                contentAlignment = Alignment.Center
                            ) {
                                if (auth.photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = auth.photoUrl,
                                        contentDescription = "Foto profil Gmail ${auth.displayName}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                } else {
                                    Text(
                                        text = initials,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GoldMain
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-1).dp, y = (-1).dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreenDot)
                                    .border(2.dp, NeuSurface, CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = auth.displayName.ifBlank { "Administrator" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = "Terverifikasi",
                                    tint = GoldMain,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = roleLine,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp,
                                color = GoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = auth.email,
                                fontSize = 11.5.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Inset Live System Status Bar
                val isMaint = ui.maintenance.isMaintenance
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 50.dp, depth = 3.dp, backgroundColor = NeuInset)
                        .testTag("home_system_status_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        (if (isMaint) DangerCoral else SuccessGreenDot).copy(alpha = pulseScale)
                                    )
                            )
                            Text(
                                text = if (isMaint) "Mode Maintenance" else "Sistem Optimal",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "• $onlineUsers online",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (onlineUsers > 0) SuccessGreen else InkSecondary
                            )
                        }
                        Text(
                            text = "Build ${ui.updateConfig.latestVersionCode}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldBright
                        )
                    }
                }
            }
        }

        // 2. Raised Quick Action Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Deo AI Artikel",
                    emphasized = true,
                    onClick = onOpenDeoAi
                )
                QuickActionPill(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = "Peran Admin",
                    onClick = onOpenAdmins
                )
                QuickActionPill(
                    icon = Icons.Rounded.School,
                    label = "Hak Dosen",
                    onClick = onOpenDosen
                )
                QuickActionPill(
                    icon = Icons.Rounded.Group,
                    label = "Pengguna & Log",
                    onClick = onOpenUsers
                )
                QuickActionPill(
                    icon = Icons.Rounded.Flag,
                    label = "Laporan",
                    onClick = onOpenTemplates
                )
                if (auth.isFounder) {
                    QuickActionPill(
                        icon = Icons.Rounded.Science,
                        label = "Server Tes",
                        onClick = onOpenDevStaging
                    )
                }
                QuickActionPill(
                    icon = Icons.Rounded.Tune,
                    label = "Pengaturan",
                    onClick = onOpenSystem
                )
            }
        }

        // 3. 2x2 Bento Grid ("Modul Inti") echoing numbered reference cards 01–04
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Modul Inti",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.3).sp,
                        color = InkPrimary
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenManageAll)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Kelola Semua",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldBright
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BentoModuleCard(
                        indexLabel = "01",
                        title = "Peran Admin",
                        subtitle = "${ui.admins.size} akun aktif",
                        badge = "Aktif",
                        badgeColor = SuccessGreen,
                        icon = Icons.Rounded.AdminPanelSettings,
                        sparkColor = GoldMain,
                        sparkPoints = listOf(0.25f, 0.45f, 0.35f, 0.80f, 0.68f),
                        onClick = onOpenAdmins,
                        testTag = "home_card_admin",
                        modifier = Modifier.weight(1f)
                    )
                    BentoModuleCard(
                        indexLabel = "02",
                        title = "Hak Dosen",
                        subtitle = "$activeLecturers aktif",
                        badge = "Verified",
                        badgeColor = GoldBright,
                        icon = Icons.Rounded.School,
                        sparkColor = GoldMain,
                        sparkPoints = listOf(0.32f, 0.32f, 0.56f, 0.56f, 0.86f),
                        onClick = onOpenDosen,
                        testTag = "home_card_dosen",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BentoModuleCard(
                        indexLabel = "03",
                        title = "Laporan Template",
                        subtitle = if (pendingReports > 0) "$pendingReports menunggu" else "${ui.templates.size} terbit",
                        badge = if (pendingReports > 0) "Tinjau" else "Bersih",
                        badgeColor = if (pendingReports > 0) DangerCoral else InkSecondary,
                        icon = Icons.Rounded.Flag,
                        sparkColor = if (pendingReports > 0) DangerCoral else InkMuted,
                        sparkPoints = if (pendingReports > 0) listOf(0.3f, 0.65f, 0.48f, 0.85f, 0.72f) else listOf(0.42f, 0.42f, 0.42f, 0.42f, 0.42f),
                        highlight = pendingReports > 0,
                        onClick = onOpenTemplates,
                        testTag = "home_card_templates",
                        modifier = Modifier.weight(1f)
                    )
                    BentoModuleCard(
                        indexLabel = "04",
                        title = "Pengguna & Log",
                        subtitle = "${ui.userLogs.size} tercatat",
                        badge = if (onlineUsers > 0) "$onlineUsers online" else "Siaga",
                        badgeColor = if (onlineUsers > 0) SuccessGreen else InkSecondary,
                        icon = Icons.Rounded.Group,
                        sparkColor = SuccessGreenDot,
                        sparkPoints = listOf(0.20f, 0.52f, 0.40f, 0.76f, 0.94f),
                        onClick = onOpenUsers,
                        testTag = "home_card_users",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Rilis Utama Spotlight Card (echoing "DESIGN YOU CAN FEEL." hero block)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .neuRaised(cornerRadius = 26.dp, elevation = 7.dp, backgroundColor = NeuSurface)
                    .clip(RoundedCornerShape(26.dp))
                    .background(NeuSurface)
                    .clickable(onClick = onOpenSystem)
                    .testTag("home_card_system")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .neuInset(cornerRadius = 50.dp, depth = 2.dp, backgroundColor = NeuInset)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = if (ui.maintenance.isMaintenance) DangerCoral else GoldBright,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (ui.maintenance.isMaintenance) "MAINTENANCE" else "RILIS UTAMA",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp,
                                    color = if (ui.maintenance.isMaintenance) DangerCoral else GoldBright
                                )
                            }
                        }

                        Text(
                            text = "UPDATE &\nSISTEM.",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp,
                            lineHeight = 25.sp,
                            letterSpacing = (-0.5).sp,
                            color = InkPrimary
                        )
                        Text(
                            text = "v${ui.updateConfig.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }} • Build ${ui.updateConfig.latestVersionCode}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = GoldMain, showInnerRim = false)
                                .clip(CircleShape)
                                .background(GoldMain)
                                .clickable(onClick = onOpenSystem),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 20.dp)
                            ) {
                                Text(
                                    text = "Lihat Detail",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnCopperDark
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = OnCopperDark,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Right raised circular/squircle brand logo plate
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .neuRaised(cornerRadius = 24.dp, elevation = 5.dp, backgroundColor = LogoLightPlate)
                            .clip(RoundedCornerShape(24.dp))
                            .background(LogoLightPlate)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.admin_brand_logo),
                            contentDescription = "Logo ${BuildConfig.APP_DISPLAY_NAME}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // 5. Aktivitas Terkini (Live Feed from user_activity_logs)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Aktivitas Terkini",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.3).sp,
                    color = InkPrimary
                )
                Text(
                    text = "Semua Log",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenUsers)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        if (recentFeed.isEmpty()) {
            item {
                FrostCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                ) {
                    Text(
                        text = "Belum ada aktivitas pengguna tercatat.",
                        fontSize = 12.sp,
                        color = InkSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(recentFeed, key = { "feed_${it.userId}" }) { log ->
                val isOnline = log.isRecentlyActive(nowMillis)
                val statusLabel = log.formatRelativeStatus(nowMillis)
                val cardBg = if (isOnline) SuccessGreenSoft else NeuSurface
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .neuRaised(cornerRadius = 20.dp, elevation = 4.dp, backgroundColor = cardBg)
                        .clip(RoundedCornerShape(20.dp))
                        .background(cardBg)
                        .clickable(onClick = onOpenUsers)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .neuRaised(
                                    cornerRadius = 20.dp,
                                    elevation = 3.dp,
                                    backgroundColor = cardBg
                                )
                                .clip(CircleShape)
                                .background(cardBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                tint = if (isOnline) SuccessGreen else GoldMain,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = log.displayName.ifBlank { log.email },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = statusLabel,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOnline) SuccessGreen else GoldBright
                                )
                            }
                            Text(
                                text = "${log.deviceModel.ifBlank { "Perangkat" }} • ${log.appVersion.ifBlank { "-" }}",
                                fontSize = 11.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 6. Session Action Bar & Minimal Neumorphic Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(cornerRadius = 22.dp, elevation = 5.dp, backgroundColor = NeuSurface)
                        .clip(RoundedCornerShape(22.dp))
                        .background(NeuSurface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .neuInset(cornerRadius = 21.dp, depth = 3.dp, backgroundColor = NeuInset),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sesi Admin Aktif",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Text(
                                text = "Keluar atau ganti akun Google",
                                fontSize = 11.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(48.dp)
                                .neuRaised(cornerRadius = 24.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                .clip(CircleShape)
                                .background(NeuSurface)
                                .clickable(onClick = onSignOut)
                                .testTag("home_sign_out_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Keluar",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DangerCoral,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = BuildConfig.APP_DISPLAY_NAME.uppercase(),
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 2.0.sp,
                        color = GoldBright
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} • Dikembangkan oleh Subhan Deo Mukti",
                        fontSize = 11.sp,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    emphasized: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (emphasized) GoldMain else NeuSurface
    Box(
        modifier = Modifier
            .height(48.dp)
            .neuRaised(
                cornerRadius = 24.dp,
                elevation = 4.dp,
                backgroundColor = bg,
                showInnerRim = !emphasized
            )
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (emphasized) OnCopperDark else GoldMain,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (emphasized) OnCopperDark else InkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BentoModuleCard(
    indexLabel: String,
    title: String,
    subtitle: String,
    badge: String,
    badgeColor: Color,
    icon: ImageVector,
    sparkColor: Color,
    sparkPoints: List<Float>,
    highlight: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .neuRaised(cornerRadius = 24.dp, elevation = 5.dp, backgroundColor = NeuSurface)
            .clip(RoundedCornerShape(24.dp))
            .background(NeuSurface)
            .then(
                if (highlight) Modifier.border(1.5.dp, DangerCoral.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = indexLabel,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = InkMuted.copy(alpha = 0.65f)
                    )
                    MiniSparkline(
                        points = sparkPoints,
                        color = sparkColor,
                        modifier = Modifier.size(width = 48.dp, height = 20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .neuRaised(cornerRadius = 22.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                        .clip(CircleShape)
                        .background(NeuSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (highlight) DangerCoral else InkPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 4.dp)
                    )
                    Text(
                        text = badge,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSparkline(
    points: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val path = Path()
        val stepX = size.width / (points.size - 1)
        points.forEachIndexed { idx, value ->
            val x = stepX * idx
            val y = size.height * (1f - value.coerceIn(0f, 1f))
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun timeGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when (hour) {
        in 4..10 -> "Selamat Pagi"
        in 11..14 -> "Selamat Siang"
        in 15..17 -> "Selamat Sore"
        else -> "Selamat Malam"
    }
}

private fun rememberInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "KA"
    }
}
