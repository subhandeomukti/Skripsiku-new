package com.aistudio.skripsiku.admin.ui

import com.aistudio.skripsiku.admin.BuildConfig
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.data.AdminConfig
import com.aistudio.skripsiku.admin.ui.theme.BronzeBadge
import com.aistudio.skripsiku.admin.ui.theme.CharcoalCard
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldBorderStrong
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.LogoLightPlate
import com.aistudio.skripsiku.admin.ui.theme.NeuInset
import com.aistudio.skripsiku.admin.ui.theme.NeuSurface
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PlusJakartaSansFamily
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.SandSurface
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber
import com.aistudio.skripsiku.admin.ui.theme.neuInset
import com.aistudio.skripsiku.admin.ui.theme.neuRaised
import java.util.Locale

private data class ControlFolderItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeCount: Int,
    val onClick: () -> Unit
)

@Composable
fun AdminProfileOverviewTab(
    ui: AdminDashboardUiState,
    auth: AdminAuthState.Authorized,
    onOpenAdmins: () -> Unit,
    onOpenDosen: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenDevStaging: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeLecturers = ui.lecturers.count { it.status == "ACTIVE" }
    val pendingReports = ui.reports.count { it.status == "MENUNGGU" }
    val folders = buildList {
        if (auth.isFounder) {
            add(
                ControlFolderItem(
                    "Server Tes",
                    if (ui.devStaging.latestVersionCode > 0L) "v${ui.devStaging.latestVersionName}" else "Pratinjau Dev",
                    Icons.Rounded.Science,
                    ui.devStaging.latestVersionCode.toInt(),
                    onOpenDevStaging
                )
            )
        }
        add(ControlFolderItem("Hak Dosen", "$activeLecturers aktif", Icons.Rounded.School, ui.lecturers.size, onOpenDosen))
        add(ControlFolderItem("Pengguna", "${ui.userLogs.size} akun", Icons.Rounded.Group, ui.userLogs.size, onOpenUsers))
        add(ControlFolderItem("Template", "$pendingReports menunggu", Icons.Rounded.Flag, ui.templates.size, onOpenTemplates))
        add(ControlFolderItem("Sistem & APK", if (ui.maintenance.isMaintenance) "Maint Aktif" else "Update All", Icons.Rounded.Settings, ui.updateConfig.latestVersionCode.toInt(), onOpenSystem))
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Deep Royal Navy Profile Card (Right Mockup)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 26.dp, elevation = 6.dp, backgroundColor = NeuSurface)
                    .clip(RoundedCornerShape(26.dp))
                    .background(NeuSurface)
            ) {
                Box(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("profile_sign_out_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Keluar akun",
                            tint = InkPrimary.copy(alpha = 0.88f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = LogoLightPlate,
                            border = BorderStroke(2.5.dp, RoyalNavy),
                            modifier = Modifier.size(80.dp)
                        ) {
                            if (auth.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = auth.photoUrl,
                                    contentDescription = "Foto profil Gmail ${auth.displayName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.admin_brand_logo),
                                    contentDescription = "Avatar ${auth.displayName}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = auth.displayName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = InkPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = "Terverifikasi",
                                tint = RoyalNavy,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (auth.isFounder) "Founder Utama • ${auth.email}" else "Admin ${BuildConfig.APP_DISPLAY_NAME.removeSuffix(" Admin")} • ${auth.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileMetric(value = ui.admins.size.toString(), label = "Admin")
                            ProfileMetric(value = ui.userLogs.size.toString(), label = "Pengguna")
                            ProfileMetric(value = ui.templates.size.toString(), label = "Template")
                        }
                    }
                }
            }
        }

        // "Folders" Horizontal Cards Section (Right Mockup)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Folder Kontrol", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Lihat Semua",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        modifier = Modifier
                            .clickable(onClick = onOpenSystem)
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                    )
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(folders, key = { it.title }) { folder ->
                        Box(
                            modifier = Modifier
                                .width(196.dp)
                                .neuRaised(cornerRadius = 20.dp, elevation = 4.dp, backgroundColor = NeuSurface)
                                .clip(RoundedCornerShape(20.dp))
                                .background(NeuSurface)
                                .clickable(onClick = folder.onClick)
                                .testTag("folder_${folder.title.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SandSurface,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(folder.icon, contentDescription = folder.title, tint = RoyalNavy, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(folder.title, fontWeight = FontWeight.Bold, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(folder.subtitle, style = MaterialTheme.typography.labelSmall, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                        repeat(3) { idx ->
                                            Surface(
                                                shape = CircleShape,
                                                color = if (idx == 0) RoyalNavy else SandSurface,
                                                border = BorderStroke(1.dp, CharcoalCard),
                                                modifier = Modifier.size(18.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Rounded.FolderOpen,
                                                        contentDescription = null,
                                                        tint = if (idx == 0) OnCopperDark else RoyalNavy,
                                                        modifier = Modifier.size(10.dp)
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
            }
        }

        // "Tim Admin" List Section (Right Mockup "My Team")
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tim Admin (${ui.admins.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "Atur Peran",
                    style = MaterialTheme.typography.bodySmall,
                    color = RoyalNavy,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable(onClick = onOpenAdmins)
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                )
            }
        }

        items(ui.admins.take(8), key = { it.email }) { admin ->
            val isFounderRow = admin.email.equals(AdminConfig.FOUNDER_EMAIL, ignoreCase = true)
            val usageSeconds = ui.userLogs.firstOrNull { it.email.equals(admin.email, ignoreCase = true) }?.totalUsageSeconds ?: 0L
            val usageHours = usageSeconds / 3600.0
            val unlimited = isFounderRow || admin.isUnlimitedAiActive(usageSeconds)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenAdmins)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = IceCard,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isFounderRow) Icons.Rounded.AdminPanelSettings
                            else if (unlimited) Icons.Rounded.VerifiedUser
                            else Icons.Rounded.LockClock,
                            contentDescription = admin.email,
                            tint = RoyalNavy,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = admin.email,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isFounderRow -> "Founder Utama • AI Bebas"
                            admin.isLegacy -> "Admin Lama • AI Tak Terbatas"
                            unlimited -> "Admin Baru • Terpenuhi (${String.format(Locale.US, "%.1f", usageHours)}/${admin.requiredUsageHours}j)"
                            else -> "Admin Baru • ${String.format(Locale.US, "%.1f", usageHours)}/${admin.requiredUsageHours} jam"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        unlimited -> SuccessGreen.copy(alpha = 0.14f)
                        admin.aiAccessMode == "FORCE_LIMITED" -> DangerCoral.copy(alpha = 0.14f)
                        else -> WarningAmber.copy(alpha = 0.14f)
                    }
                ) {
                    Text(
                        text = if (unlimited) "AI Bebas" else "45j",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            unlimited -> SuccessGreen
                            admin.aiAccessMode == "FORCE_LIMITED" -> DangerCoral
                            else -> WarningAmber
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = InkPrimary)
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
    }
}
