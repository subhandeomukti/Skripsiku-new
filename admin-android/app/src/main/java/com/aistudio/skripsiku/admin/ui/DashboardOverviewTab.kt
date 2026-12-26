package com.aistudio.skripsiku.admin.ui

import com.aistudio.skripsiku.admin.BuildConfig
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.ui.theme.ActiveRowBorder
import com.aistudio.skripsiku.admin.ui.theme.ActiveRowFill
import com.aistudio.skripsiku.admin.ui.theme.CopperDeep
import com.aistudio.skripsiku.admin.ui.theme.CopperLight
import com.aistudio.skripsiku.admin.ui.theme.CopperMid
import com.aistudio.skripsiku.admin.ui.theme.CreamBadge
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.LogoLightPlate
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark

@Composable
fun FrostCard(
    modifier: Modifier = Modifier,
    containerColor: Color = IceCard,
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
    onOpenAdmins: () -> Unit,
    onOpenDosen: () -> Unit,
    onOpenUsers: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenSystem: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenDevStaging: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeLecturers = ui.lecturers.count { it.status == "ACTIVE" }
    val pendingReports = ui.reports.count { it.status == "MENUNGGU" }
    val initials = rememberInitials(auth.displayName)
    val workspaceSubtitle = if (auth.isFounder) {
        "Founder workspace • ${BuildConfig.APP_DISPLAY_NAME}"
    } else {
        "Admin workspace • ${BuildConfig.APP_DISPLAY_NAME}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Subtle window-style brand indicator dots at top matching reference aesthetic
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFD97C63)))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFDDBB6E)))
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF9BB488)))
                }
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
            HorizontalDivider(color = HairlineOutline.copy(alpha = 0.75f))
            Spacer(Modifier.height(14.dp))
        }

        // Profile Monogram Header matching mockup
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenProfile)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(CopperLight.copy(alpha = 0.9f), CopperDeep)
                            )
                        )
                        .border(1.dp, CopperLight.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = auth.displayName.ifBlank { "Administrator" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = workspaceSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 13.sp,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LogoLightPlate)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.admin_brand_logo),
                        contentDescription = BuildConfig.APP_DISPLAY_NAME,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = HairlineOutline.copy(alpha = 0.75f))
            Spacer(Modifier.height(14.dp))
        }

        // WORKSPACE Section Header
        item {
            Text(
                text = "WORKSPACE",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.4.sp,
                color = InkMuted,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
            )
        }

        // Vertical Workspace Navigation Rows matching mockup
        item {
            WorkspaceMenuRow(
                icon = Icons.Rounded.Home,
                label = "Ringkasan",
                selected = true,
                onClick = onOpenProfile,
                testTag = "home_card_profile"
            )
        }

        item {
            WorkspaceMenuRow(
                icon = Icons.Rounded.AdminPanelSettings,
                label = "Peran Admin",
                badgeText = ui.admins.size.takeIf { it > 0 }?.toString(),
                subtleBadge = true,
                onClick = onOpenAdmins,
                testTag = "home_card_admin"
            )
        }

        item {
            WorkspaceMenuRow(
                icon = Icons.Rounded.School,
                label = "Hak Dosen",
                badgeText = activeLecturers.takeIf { it > 0 }?.toString(),
                subtleBadge = true,
                onClick = onOpenDosen,
                testTag = "home_card_dosen"
            )
        }

        item {
            WorkspaceMenuRow(
                icon = Icons.Rounded.Flag,
                label = "Laporan Template",
                badgeText = if (pendingReports > 0) pendingReports.toString() else null,
                subtleBadge = false,
                onClick = onOpenTemplates,
                testTag = "home_card_templates"
            )
        }

        item {
            WorkspaceMenuRow(
                icon = Icons.Rounded.Group,
                label = "Pengguna & Log",
                badgeText = ui.userLogs.size.takeIf { it > 0 }?.toString(),
                subtleBadge = true,
                onClick = onOpenUsers,
                testTag = "home_card_users"
            )
        }

        if (auth.isFounder) {
            item {
                WorkspaceMenuRow(
                    icon = Icons.Rounded.Science,
                    label = "Server Tes (Founder)",
                    onClick = onOpenDevStaging,
                    testTag = "home_card_dev_staging"
                )
            }
        }

        item {
            WorkspaceMenuRow(
                icon = Icons.Rounded.Person,
                label = "Profil & Tim",
                onClick = onOpenProfile,
                testTag = "home_card_team"
            )
        }

        // Featured Copper-Champagne Banner Card matching "Material studies" card
        item {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(CopperLight, CopperMid, Color(0xFF9C6949))
                        )
                    )
                    .clickable(onClick = onOpenSystem)
                    .testTag("home_card_system")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (ui.maintenance.isMaintenance) "MODE MAINTENANCE" else "RILIS TERBARU",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = OnCopperDark.copy(alpha = 0.72f)
                        )
                        Text(
                            text = "Update & Sistem\nKALAM v${ui.updateConfig.latestVersionName.ifBlank { "1.1.0" }}",
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = OnCopperDark
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Kelola",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OnCopperDark
                            )
                            Icon(
                                imageVector = Icons.Rounded.NorthEast,
                                contentDescription = null,
                                tint = OnCopperDark,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Right emblem framed softly inside the bronze card
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(LogoLightPlate.copy(alpha = 0.94f))
                            .border(1.dp, OnCopperDark.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                            .padding(8.dp),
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
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = HairlineOutline.copy(alpha = 0.75f))
            Spacer(Modifier.height(8.dp))
        }

        // Bottom Utility Rows ("Preferences" & "Sign out" matching mockup)
        item {
            WorkspaceMenuRow(
                icon = Icons.Rounded.Tune,
                label = "Preferensi & Sistem",
                onClick = onOpenSystem,
                testTag = "home_preferences_button"
            )
        }

        item {
            WorkspaceMenuRow(
                icon = Icons.AutoMirrored.Rounded.Logout,
                label = "Keluar",
                onClick = onSignOut,
                testTag = "home_sign_out_button"
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WorkspaceMenuRow(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    badgeText: String? = null,
    subtleBadge: Boolean = false,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor = if (selected) ActiveRowFill else Color.Transparent
    val border = if (selected) BorderStroke(1.dp, ActiveRowBorder) else null
    val contentColor = if (selected) InkPrimary else InkPrimary.copy(alpha = 0.86f)
    val iconColor = if (selected) InkPrimary else InkSecondary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconColor,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!badgeText.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = if (subtleBadge) IceCard else CreamBadge
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (subtleBadge) InkSecondary else OnCopperDark,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

private fun rememberInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "KA"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
}
