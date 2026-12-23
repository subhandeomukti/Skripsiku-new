package com.aistudio.skripsiku.admin.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.ChartAqua
import com.aistudio.skripsiku.admin.ui.theme.ChartBlue
import com.aistudio.skripsiku.admin.ui.theme.ChartIce
import com.aistudio.skripsiku.admin.ui.theme.ChartPurple
import com.aistudio.skripsiku.admin.ui.theme.ChartTeal
import com.aistudio.skripsiku.admin.ui.theme.FrostBorderLight
import com.aistudio.skripsiku.admin.ui.theme.FrostCardLight
import com.aistudio.skripsiku.admin.ui.theme.FrostSurface
import com.aistudio.skripsiku.admin.ui.theme.HeroSlateEnd
import com.aistudio.skripsiku.admin.ui.theme.HeroSlateStart
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.NavySidebar
import com.aistudio.skripsiku.admin.ui.theme.TealAction
import com.aistudio.skripsiku.admin.ui.theme.TileIce
import com.aistudio.skripsiku.admin.ui.theme.TileMint
import com.aistudio.skripsiku.admin.ui.theme.TilePeriwinkle
import com.aistudio.skripsiku.admin.ui.theme.TileSlate
import java.util.Locale

@Composable
fun FrostCard(
    modifier: Modifier = Modifier,
    containerColor: Color = FrostSurface,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.shadow(
            elevation = 6.dp,
            shape = RoundedCornerShape(22.dp),
            ambientColor = Color(0xFF7D919E).copy(alpha = 0.25f),
            spotColor = Color(0xFF7D919E).copy(alpha = 0.25f)
        ),
        shape = RoundedCornerShape(22.dp),
        color = containerColor,
        border = BorderStroke(1.dp, FrostBorderLight.copy(alpha = 0.75f))
    ) {
        content()
    }
}

@Composable
fun DashboardOverviewTab(
    ui: AdminDashboardUiState,
    auth: AdminAuthState.Authorized,
    searchQuery: String,
    onOpenNobar: () -> Unit,
    onOpenAdmins: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    val totalUsageHours = ui.userLogs.sumOf { it.totalUsageSeconds } / 3600.0
    val legacyAdmins = ui.admins.count { it.isLegacy }
    val newAdmins = ui.admins.count { !it.isLegacy }
    val activeLecturers = ui.lecturers.count { it.status == "ACTIVE" }
    val pendingReports = ui.reports.count { it.status == "MENUNGGU" }

    val filteredUsers = if (searchQuery.isBlank()) ui.userLogs else ui.userLogs.filter {
        it.email.contains(searchQuery, ignoreCase = true) ||
            it.displayName.contains(searchQuery, ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Card (Image 2 style)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(HeroSlateStart, HeroSlateEnd)))
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.admin_brand_logo),
                        contentDescription = "Logo SkripsiKu Admin",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (auth.isFounder) "Selamat Datang, Founder ${auth.displayName}!" else "Halo, Admin ${auth.displayName}!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Pantau admin (${legacyAdmins} lama, ${newAdmins} baru 45 jam), dosen, dan ruang nobar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenNobar,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = TealAction),
                                modifier = Modifier.testTag("hero_open_nobar_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Nobar & Layar", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // 4 Tactile Pastel/Frosted Stat Cards (Image 2 style)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 560.dp
                val tiles = listOf(
                    Triple("Total Admin", ui.admins.size.toString(), "${legacyAdmins} Lama • ${newAdmins} Baru") to Pair(TileMint, Icons.Rounded.AdminPanelSettings),
                    Triple("Dosen Aktif", activeLecturers.toString(), "Total ${ui.lecturers.size} terdaftar") to Pair(TileSlate, Icons.Rounded.School),
                    Triple("Jam Aplikasi", String.format(Locale.US, "%.1f", totalUsageHours), "${ui.userLogs.size} pengguna aktif") to Pair(TileIce, Icons.Rounded.Schedule),
                    Triple("Laporan", pendingReports.toString(), "${ui.liveWatchRooms.size} ruang live") to Pair(TilePeriwinkle, Icons.Rounded.Flag)
                )
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        tiles.forEach { (info, style) ->
                            DashboardStatTile(
                                title = info.first,
                                value = info.second,
                                subtitle = info.third,
                                tileColor = style.first,
                                icon = style.second,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            DashboardStatTile(tiles[0].first.first, tiles[0].first.second, tiles[0].first.third, tiles[0].second.first, tiles[0].second.second, Modifier.weight(1f))
                            DashboardStatTile(tiles[1].first.first, tiles[1].first.second, tiles[1].first.third, tiles[1].second.first, tiles[1].second.second, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            DashboardStatTile(tiles[2].first.first, tiles[2].first.second, tiles[2].first.third, tiles[2].second.first, tiles[2].second.second, Modifier.weight(1f))
                            DashboardStatTile(tiles[3].first.first, tiles[3].first.second, tiles[3].first.third, tiles[3].second.first, tiles[3].second.second, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Charts Row (Rounded Capsule Bar Chart + Donut Chart matching Image 2)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 560.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ActivityBarsCard(ui = ui, modifier = Modifier.weight(1f))
                        RoleCompositionDonutCard(
                            legacyAdmins = legacyAdmins,
                            newAdmins = newAdmins,
                            activeLecturers = activeLecturers,
                            templates = ui.templates.size,
                            liveRooms = ui.liveWatchRooms.size,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ActivityBarsCard(ui = ui, modifier = Modifier.fillMaxWidth())
                        RoleCompositionDonutCard(
                            legacyAdmins = legacyAdmins,
                            newAdmins = newAdmins,
                            activeLecturers = activeLecturers,
                            templates = ui.templates.size,
                            liveRooms = ui.liveWatchRooms.size,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Bottom Dual Cards (Admin Roles & Live Watch Room card)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 560.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RecentAdminsListCard(
                            ui = ui,
                            onSeeAll = onOpenAdmins,
                            modifier = Modifier.weight(1f)
                        )
                        FeaturedWatchCard(
                            liveRooms = ui.liveWatchRooms.size,
                            filteredUsersCount = filteredUsers.size,
                            onOpenNobar = onOpenNobar,
                            onOpenTemplates = onOpenTemplates,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RecentAdminsListCard(ui = ui, onSeeAll = onOpenAdmins, modifier = Modifier.fillMaxWidth())
                        FeaturedWatchCard(
                            liveRooms = ui.liveWatchRooms.size,
                            filteredUsersCount = filteredUsers.size,
                            onOpenNobar = onOpenNobar,
                            onOpenTemplates = onOpenTemplates,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Bottom Banner Strip (Image 2 bottom pill)
        item {
            FrostCard(containerColor = FrostCardLight) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TileIce,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = TealAction)
                            }
                        }
                        Column {
                            Text("Kontrol Ekosistem SkripsiKu", fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text(
                                if (ui.updateConfig.latestVersionCode > 0L)
                                    "Rilis v${ui.updateConfig.latestVersionName} • ${if (ui.maintenance.isMaintenance) "Maintenance Aktif" else "Layanan Normal"}"
                                else "Kelola Update All, Maintenance & Akses AI",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                    Button(
                        onClick = onOpenSystem,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = TealAction)
                    ) {
                        Text("Kelola")
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStatTile(
    title: String,
    value: String,
    subtitle: String,
    tileColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val isDarkTile = tileColor == TilePeriwinkle
    val primaryText = if (isDarkTile) Color.White else InkPrimary
    val secondaryText = if (isDarkTile) Color.White.copy(alpha = 0.85f) else InkSecondary
    FrostCard(containerColor = tileColor, modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = if (isDarkTile) 0.22f else 0.55f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = InkPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = secondaryText)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = primaryText)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ActivityBarsCard(ui: AdminDashboardUiState, modifier: Modifier = Modifier) {
    val bars = listOf(
        "Adm" to ui.admins.size.coerceAtLeast(1),
        "Dsn" to ui.lecturers.count { it.status == "ACTIVE" }.coerceAtLeast(1),
        "Usr" to ui.userLogs.size.coerceAtLeast(1),
        "Tpl" to ui.templates.size.coerceAtLeast(1),
        "Lap" to ui.reports.size.coerceAtLeast(1),
        "Aud" to ui.auditLogs.size.coerceAtLeast(1),
        "Nob" to ui.liveWatchRooms.size.coerceAtLeast(1)
    )
    val barColors = listOf(ChartIce, ChartAqua, ChartTeal, ChartAqua, ChartTeal, ChartBlue, ChartPurple)
    val maxVal = (bars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(4).toFloat()

    FrostCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Ringkasan Aktivitas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(50), color = FrostCardLight) {
                    Text("Live Cloud", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = InkSecondary)
                }
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
            ) {
                val count = bars.size
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.56f).coerceAtMost(28.dp.toPx())
                bars.forEachIndexed { idx, (_, raw) ->
                    val ratio = (raw / maxVal).coerceIn(0.18f, 1f)
                    val h = size.height * ratio
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val y = size.height - h
                    drawRoundRect(
                        color = barColors[idx % barColors.size],
                        topLeft = Offset(x, y),
                        size = Size(barWidth, h),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                bars.forEach { (label, count) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Text(count.toString(), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleCompositionDonutCard(
    legacyAdmins: Int,
    newAdmins: Int,
    activeLecturers: Int,
    templates: Int,
    liveRooms: Int,
    modifier: Modifier = Modifier
) {
    val entries = listOf(
        Triple("Admin Lama", legacyAdmins.coerceAtLeast(1), ChartBlue),
        Triple("Admin Baru 45j", newAdmins, ChartTeal),
        Triple("Dosen Aktif", activeLecturers, ChartPurple),
        Triple("Template", templates, ChartIce),
        Triple("Ruang Nobar", liveRooms, ChartAqua)
    )
    val total = entries.sumOf { it.second }.coerceAtLeast(1).toFloat()

    FrostCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Komposisi Peran & Layanan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 20.dp.toPx()
                        var startAngle = -90f
                        entries.forEach { (_, count, color) ->
                            val sweep = (count / total) * 360f
                            if (sweep > 0f) {
                                drawArc(
                                    color = color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep.coerceAtLeast(8f),
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                                    topLeft = Offset(stroke / 2f, stroke / 2f),
                                    size = Size(size.width - stroke, size.height - stroke)
                                )
                                startAngle += sweep
                            }
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entries.forEach { (label, count, color) ->
                        val pct = ((count / total) * 100).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
                                Text(label, style = MaterialTheme.typography.bodySmall, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("$pct%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InkSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentAdminsListCard(
    ui: AdminDashboardUiState,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    FrostCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Peran Admin & AI", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FrostCardLight,
                    modifier = Modifier.clickable(onClick = onSeeAll)
                ) {
                    Text("Lihat Semua", style = MaterialTheme.typography.labelSmall, color = InkPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            if (ui.admins.isEmpty()) {
                Text("Belum ada admin terdaftar.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            } else {
                ui.admins.take(3).forEach { adm ->
                    val usageSeconds = ui.userLogs.firstOrNull { it.email.equals(adm.email, ignoreCase = true) }?.totalUsageSeconds ?: 0L
                    val activeAi = adm.isUnlimitedAiActive(usageSeconds)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = if (activeAi) TileMint else TileIce, modifier = Modifier.size(36.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column {
                                Text(adm.email, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    if (adm.isLegacy) "Admin Lama • AI Bebas"
                                    else "Admin Baru • ${String.format(Locale.US, "%.1f", usageSeconds / 3600.0)}/${adm.requiredUsageHours}j",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = TealAction,
                            modifier = Modifier
                                .size(32.dp)
                                .clickable(onClick = onSeeAll)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Atur admin", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedWatchCard(
    liveRooms: Int,
    filteredUsersCount: Int,
    onOpenNobar: () -> Unit,
    onOpenTemplates: () -> Unit,
    modifier: Modifier = Modifier
) {
    FrostCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Nonton & Bagi Layar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = FrostCardLight,
                    modifier = Modifier.clickable(onClick = onOpenTemplates)
                ) {
                    Text("Template", style = MaterialTheme.typography.labelSmall, color = InkPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(NavySidebar, HeroSlateStart)))
                    .clickable(onClick = onOpenNobar)
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.TopStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.CastConnected, contentDescription = null, tint = TileMint, modifier = Modifier.size(26.dp))
                    Text("Ruang Nobar Admin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (liveRooms > 0) "$liveRooms ruang sedang live • Siap gabung" else "Mulai nonton bareng atau bagi layar langsung",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("$filteredUsersCount pengguna", style = MaterialTheme.typography.labelSmall, color = TileMint)
                    Surface(shape = CircleShape, color = TealAction, modifier = Modifier.size(38.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.LiveTv, contentDescription = "Buka Ruang Nobar", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
