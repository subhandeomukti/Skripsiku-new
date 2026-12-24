package com.aistudio.skripsiku.admin.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.BannerOutline
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SearchPillBg

@Composable
fun FrostCard(
    modifier: Modifier = Modifier,
    containerColor: Color = PureCanvas,
    border: BorderStroke? = BorderStroke(1.dp, HairlineOutline),
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = border
    ) {
        content()
    }
}

@Composable
fun DashboardOverviewTab(
    ui: AdminDashboardUiState,
    auth: AdminAuthState.Authorized,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenNobar: () -> Unit,
    onOpenAdmins: () -> Unit,
    onOpenDosen: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDevStaging: () -> Unit
) {
    val legacyAdmins = ui.admins.count { it.isLegacy }
    val newAdmins = ui.admins.count { !it.isLegacy }
    val activeLecturers = ui.lecturers.count { it.status == "ACTIVE" }
    val pendingReports = ui.reports.count { it.status == "MENUNGGU" }

    val adminProgressAvg = if (ui.admins.isEmpty()) 1f else {
        ui.admins.map { adm ->
            val sec = ui.userLogs.firstOrNull { it.email.equals(adm.email, ignoreCase = true) }?.totalUsageSeconds ?: 0L
            adm.progressFraction(sec)
        }.average().toFloat().coerceIn(0.15f, 1f)
    }
    val lecturerRatio = if (ui.lecturers.isEmpty()) 0f else (activeLecturers.toFloat() / ui.lecturers.size.toFloat()).coerceIn(0f, 1f)
    val nobarRatio = if (ui.liveWatchRooms.isNotEmpty()) 0.85f else 0.35f
    val systemRatio = if (ui.updateConfig.latestVersionCode > 0L) 0.90f else 0.50f

    val q = searchQuery.trim()
    val matchingAdmins = if (q.isBlank()) emptyList() else ui.admins.filter { it.email.contains(q, ignoreCase = true) }.take(3)
    val matchingLecturers = if (q.isBlank()) emptyList() else ui.lecturers.filter {
        it.email.contains(q, ignoreCase = true) || it.displayName.contains(q, ignoreCase = true)
    }.take(3)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting block matching Left Mockup
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Halo ${auth.displayName}!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = InkPrimary
                )
                Text(
                    text = if (auth.isFounder) "Selamat Datang • Founder Utama" else "Selamat Datang • Admin SkripsiKu",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
            }
        }

        // Rounded Search Pill matching Left Mockup
        item {
            Surface(
                shape = RoundedCornerShape(50),
                color = SearchPillBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Cari", tint = InkSecondary, modifier = Modifier.size(20.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        cursorBrush = SolidColor(RoyalNavy),
                        textStyle = TextStyle(color = InkPrimary, fontSize = 14.sp),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text("Cari admin, dosen, atau pengguna...", color = InkMuted, fontSize = 14.sp)
                            }
                            inner()
                        },
                        modifier = Modifier.weight(1f).testTag("home_search_input")
                    )
                }
            }
        }

        // Welcome Banner Card with hairline outline matching Left Mockup
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PureCanvas,
                border = BorderStroke(1.dp, BannerOutline.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenNobar)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Selamat Datang!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                        Text(
                            "Atur peran admin 45 jam, nobar & bagi layar, serta rilis aplikasi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(IceCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.admin_brand_logo),
                            contentDescription = "SkripsiKu Admin",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }
        }

        // Search Results Quick List when searching
        if (q.isNotBlank()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hasil Pencarian \"$q\"", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (matchingAdmins.isEmpty() && matchingLecturers.isEmpty()) {
                        Text("Tidak ada kecocokan langsung di Admin/Dosen.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    } else {
                        matchingAdmins.forEach { a ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = IceCard,
                                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAdmins)
                            ) {
                                Text("Admin: ${a.email} (${if (a.isLegacy) "Lama" else "Baru"})", modifier = Modifier.padding(12.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        matchingLecturers.forEach { d ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = IceCard,
                                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDosen)
                            ) {
                                Text("Dosen: ${d.displayName.ifBlank { d.email }} (${d.status})", modifier = Modifier.padding(12.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        // "Modul Utama" Section Header + 2x2 Grid Cards matching Left Mockup
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Modul Utama", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    modifier = Modifier
                        .clickable(onClick = onOpenProfile)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleGridCard(
                        topNote = "${ui.liveWatchRooms.size} ruang aktif",
                        title = "Nobar & Layar",
                        subtitle = "Nonton & Screen Share",
                        progressLabel = "Siap Live",
                        progressValueText = if (ui.liveWatchRooms.isNotEmpty()) "LIVE" else "Siap",
                        progress = nobarRatio,
                        icon = Icons.Rounded.LiveTv,
                        featuredNavy = true,
                        onClick = onOpenNobar,
                        modifier = Modifier.weight(1f).testTag("home_card_nobar")
                    )
                    ModuleGridCard(
                        topNote = "${legacyAdmins} Lama • ${newAdmins} Baru",
                        title = "Peran Admin",
                        subtitle = "${ui.admins.size} akun terdaftar",
                        progressLabel = "Target 45j",
                        progressValueText = "${(adminProgressAvg * 100).toInt()}%",
                        progress = adminProgressAvg,
                        icon = Icons.Rounded.AdminPanelSettings,
                        featuredNavy = false,
                        onClick = onOpenAdmins,
                        modifier = Modifier.weight(1f).testTag("home_card_admin")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModuleGridCard(
                        topNote = "${ui.lecturers.size} total dosen",
                        title = "Hak Dosen",
                        subtitle = "$activeLecturers dosen aktif",
                        progressLabel = "Aktif",
                        progressValueText = "${(lecturerRatio * 100).toInt()}%",
                        progress = lecturerRatio.coerceAtLeast(0.08f),
                        icon = Icons.Rounded.School,
                        featuredNavy = false,
                        onClick = onOpenDosen,
                        modifier = Modifier.weight(1f).testTag("home_card_dosen")
                    )
                    ModuleGridCard(
                        topNote = "$pendingReports laporan baru",
                        title = "Sistem & APK",
                        subtitle = "v${ui.updateConfig.latestVersionName.ifBlank { "1.0" }} • ${ui.userLogs.size} user",
                        progressLabel = "Status",
                        progressValueText = if (ui.maintenance.isMaintenance) "Maint" else "Normal",
                        progress = systemRatio,
                        icon = Icons.Rounded.Settings,
                        featuredNavy = false,
                        onClick = onOpenSystem,
                        modifier = Modifier.weight(1f).testTag("home_card_system")
                    )
                }
            }
        }

        if (auth.isFounder) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoyalNavy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDevStaging)
                        .testTag("home_card_dev_staging")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Science,
                                    contentDescription = "Server Tes Developer",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Server Tes Developer (Khusus Founder)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Text(
                                text = if (ui.devStaging.latestVersionCode > 0L) {
                                    "Build tes v${ui.devStaging.latestVersionName} • Uji Android & Windows"
                                } else {
                                    "Cek build staging & pratinjau sebelum Update All"
                                },
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Buka Server Tes",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleGridCard(
    topNote: String,
    title: String,
    subtitle: String,
    progressLabel: String,
    progressValueText: String,
    progress: Float,
    icon: ImageVector,
    featuredNavy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (featuredNavy) RoyalNavy else IceCard
    val titleColor = if (featuredNavy) Color.White else InkPrimary
    val mutedColor = if (featuredNavy) Color.White.copy(alpha = 0.72f) else InkSecondary
    val barColor = if (featuredNavy) Color.White else RoyalNavy
    val trackColor = if (featuredNavy) Color.White.copy(alpha = 0.25f) else Color(0xFFD5DFED)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        modifier = modifier
            .height(166.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = topNote,
                    fontSize = 11.sp,
                    color = mutedColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = null,
                    tint = mutedColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (featuredNavy) Color.White.copy(alpha = 0.16f) else Color.White,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = title, tint = if (featuredNavy) Color.White else RoyalNavy, modifier = Modifier.size(18.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = mutedColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(progressLabel, fontSize = 11.sp, color = mutedColor)
                    Text(progressValueText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = titleColor)
                }
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0.05f, 1f) },
                    color = barColor,
                    trackColor = trackColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}
