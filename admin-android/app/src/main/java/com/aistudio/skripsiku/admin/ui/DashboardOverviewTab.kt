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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.skripsiku.admin.BuildConfig
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.CharcoalBase
import com.aistudio.skripsiku.admin.ui.theme.CharcoalElevated
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBorderStrong
import com.aistudio.skripsiku.admin.ui.theme.GoldBright
import com.aistudio.skripsiku.admin.ui.theme.GoldLine
import com.aistudio.skripsiku.admin.ui.theme.GoldMain
import com.aistudio.skripsiku.admin.ui.theme.GoldMuted
import com.aistudio.skripsiku.admin.ui.theme.GoldSubtle
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.LogoLightPlate
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlayfairDisplayFamily
import com.aistudio.skripsiku.admin.ui.theme.SpotlightDarkBottom
import com.aistudio.skripsiku.admin.ui.theme.SpotlightDarkMid
import com.aistudio.skripsiku.admin.ui.theme.SpotlightDarkTop
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenBorder
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenDot
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenSoft
import java.util.Calendar
import kotlinx.coroutines.delay

@Composable
fun FrostCard(
    modifier: Modifier = Modifier,
    containerColor: Color = IceCard,
    border: BorderStroke? = BorderStroke(1.dp, HairlineOutline),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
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
        initialValue = 0.55f,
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
            .background(CharcoalBase)
            .drawBehind {
                // Subtle editorial vertical lines echoing the HTML prototype
                val step = size.width / 4f
                for (i in 1..3) {
                    val x = step * i
                    drawLine(
                        color = GoldMain.copy(alpha = 0.035f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                // Soft upper-right ambient champagne gold glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GoldMain.copy(alpha = 0.09f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.06f),
                        radius = size.width * 0.65f
                    ),
                    center = Offset(size.width * 0.9f, size.height * 0.06f),
                    radius = size.width * 0.65f
                )
            },
        contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Atmospheric Header + Founder Profile Card + Live System Status Pill
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                // Greeting & Top Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = greeting,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = GoldMain,
                            letterSpacing = 0.4.sp
                        )
                        Text(
                            text = "Kalam Admin",
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                            color = InkPrimary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(48.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = CharcoalElevated.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, GoldLine),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenTemplates)
                                    .testTag("home_notifications_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsNone,
                                        contentDescription = "Notifikasi laporan",
                                        tint = InkPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            if (pendingReports > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-10).dp, y = 10.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(GoldBright)
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = CharcoalElevated.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, GoldLine),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenProfile)
                                .testTag("home_card_profile")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Profil dan tim admin",
                                    tint = GoldMain,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Warm Founder Profile Card with Gold Avatar Ring + Online Emerald Dot
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = CharcoalElevated.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, GoldLine),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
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
                        Box(modifier = Modifier.size(70.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(GoldBright, GoldMain, GoldMuted)
                                        )
                                    )
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                                    .background(CharcoalElevated),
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
                                        fontFamily = PlayfairDisplayFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldBright
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-2).dp, y = (-2).dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreenDot)
                                    .border(2.dp, CharcoalElevated, CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = auth.displayName.ifBlank { "Administrator" },
                                    fontFamily = PlayfairDisplayFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 21.sp,
                                    lineHeight = 25.sp,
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
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = roleLine,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.4.sp,
                                color = GoldMain,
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

                Spacer(Modifier.height(10.dp))

                // Live System Status Pill
                val isMaint = ui.maintenance.isMaintenance
                Surface(
                    shape = CircleShape,
                    color = CharcoalElevated.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        if (isMaint) DangerCoral.copy(alpha = 0.45f) else SuccessGreenBorder.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_system_status_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 9.dp),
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
                                fontWeight = FontWeight.Medium,
                                color = InkPrimary
                            )
                            Text(
                                text = "• $onlineUsers online",
                                fontSize = 11.sp,
                                color = if (onlineUsers > 0) SuccessGreen else InkSecondary
                            )
                        }
                        Text(
                            text = "Build ${ui.updateConfig.latestVersionCode}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = GoldMain
                        )
                    }
                }
            }
        }

        // 2. Horizontal Quick Action Pills
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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

        // 3. 2x2 Bento Grid ("Modul Inti")
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Modul Inti",
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 20.sp,
                        color = InkPrimary
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenManageAll)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Kelola Semua",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = GoldMain
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = GoldMain,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoModuleCard(
                        title = "Peran Admin",
                        subtitle = "${ui.admins.size} akun aktif",
                        badge = "Aktif",
                        badgeColor = SuccessGreen,
                        icon = Icons.Rounded.AdminPanelSettings,
                        sparkColor = GoldMain.copy(alpha = 0.78f),
                        sparkPoints = listOf(0.25f, 0.45f, 0.35f, 0.80f, 0.68f),
                        onClick = onOpenAdmins,
                        testTag = "home_card_admin",
                        modifier = Modifier.weight(1f)
                    )
                    BentoModuleCard(
                        title = "Hak Dosen",
                        subtitle = "$activeLecturers aktif",
                        badge = "Verified",
                        badgeColor = GoldMain,
                        icon = Icons.Rounded.School,
                        sparkColor = GoldMain.copy(alpha = 0.78f),
                        sparkPoints = listOf(0.32f, 0.32f, 0.56f, 0.56f, 0.86f),
                        onClick = onOpenDosen,
                        testTag = "home_card_dosen",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoModuleCard(
                        title = "Laporan Template",
                        subtitle = if (pendingReports > 0) "$pendingReports menunggu" else "${ui.templates.size} terbit",
                        badge = if (pendingReports > 0) "Tinjau" else "Bersih",
                        badgeColor = if (pendingReports > 0) DangerCoral else InkSecondary,
                        icon = Icons.Rounded.Flag,
                        sparkColor = if (pendingReports > 0) DangerCoral else InkSecondary.copy(alpha = 0.55f),
                        sparkPoints = if (pendingReports > 0) listOf(0.3f, 0.65f, 0.48f, 0.85f, 0.72f) else listOf(0.42f, 0.42f, 0.42f, 0.42f, 0.42f),
                        highlight = pendingReports > 0,
                        onClick = onOpenTemplates,
                        testTag = "home_card_templates",
                        modifier = Modifier.weight(1f)
                    )
                    BentoModuleCard(
                        title = "Pengguna & Log",
                        subtitle = "${ui.userLogs.size} tercatat",
                        badge = if (onlineUsers > 0) "$onlineUsers online" else "Siaga",
                        badgeColor = if (onlineUsers > 0) SuccessGreen else InkSecondary,
                        icon = Icons.Rounded.Group,
                        sparkColor = SuccessGreen.copy(alpha = 0.85f),
                        sparkPoints = listOf(0.20f, 0.52f, 0.40f, 0.76f, 0.94f),
                        onClick = onOpenUsers,
                        testTag = "home_card_users",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Rilis Utama Spotlight Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, GoldMain.copy(alpha = 0.36f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(SpotlightDarkTop, SpotlightDarkMid, SpotlightDarkBottom)
                        )
                    )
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
                        Surface(
                            shape = CircleShape,
                            color = if (ui.maintenance.isMaintenance) DangerCoral.copy(alpha = 0.22f) else GoldSubtle,
                            border = BorderStroke(
                                1.dp,
                                if (ui.maintenance.isMaintenance) DangerCoral.copy(alpha = 0.45f) else GoldMain.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = if (ui.maintenance.isMaintenance) DangerCoral else GoldBright,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (ui.maintenance.isMaintenance) "MAINTENANCE" else "RILIS UTAMA",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.6.sp,
                                    color = if (ui.maintenance.isMaintenance) DangerCoral else GoldBright
                                )
                            }
                        }

                        Text(
                            text = "Update & Sistem",
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 23.sp,
                            lineHeight = 26.sp,
                            color = InkPrimary
                        )
                        Text(
                            text = "KALAM",
                            style = TextStyle(
                                fontFamily = PlayfairDisplayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                lineHeight = 25.sp,
                                brush = Brush.linearGradient(listOf(GoldBright, GoldMain, GoldMuted))
                            )
                        )
                        Text(
                            text = "Versi aktif v${ui.updateConfig.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }} • Build ${ui.updateConfig.latestVersionCode}",
                            fontSize = 11.sp,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = GoldMain,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenSystem)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 18.dp)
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
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // Right framed brand logo plate
                    Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(LogoLightPlate)
                            .border(1.5.dp, GoldMain.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            .padding(10.dp),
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
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 20.sp,
                    color = InkPrimary
                )
                Text(
                    text = "Semua Log",
                    fontSize = 11.5.sp,
                    color = InkSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenUsers)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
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
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isOnline) SuccessGreenSoft.copy(alpha = 0.45f) else CharcoalElevated.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (isOnline) SuccessGreenBorder.copy(alpha = 0.7f) else GoldLine
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(18.dp))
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isOnline) SuccessGreenSoft else GoldSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Login,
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = statusLabel,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (isOnline) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isOnline) SuccessGreen else GoldMain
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

        // 6. Session Action Bar & Editorial Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, GoldLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(GoldSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = GoldMain,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sesi Admin Aktif",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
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
                        Surface(
                            shape = CircleShape,
                            color = GoldSubtle,
                            border = BorderStroke(1.dp, GoldBorderStrong),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onSignOut)
                                .testTag("home_sign_out_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = "Keluar",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = GoldLine)
                        Text(
                            text = BuildConfig.APP_DISPLAY_NAME,
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = GoldMain
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = GoldLine)
                    }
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
    Surface(
        shape = CircleShape,
        color = CharcoalElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (emphasized) GoldMain.copy(alpha = 0.42f) else GoldLine),
        modifier = Modifier
            .height(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = GoldMain,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = InkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BentoModuleCard(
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
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CharcoalElevated,
        border = BorderStroke(
            1.dp,
            if (highlight) DangerCoral.copy(alpha = 0.55f) else GoldLine
        ),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldSubtle)
                        .border(1.dp, GoldMain.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = GoldMain,
                        modifier = Modifier.size(18.dp)
                    )
                }
                MiniSparkline(
                    points = sparkPoints,
                    color = sparkColor,
                    modifier = Modifier.size(width = 48.dp, height = 22.dp)
                )
            }

            Spacer(Modifier.height(22.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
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
                        fontWeight = FontWeight.SemiBold,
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
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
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
