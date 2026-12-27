package com.aistudio.skripsiku.admin.ui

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.aistudio.skripsiku.admin.ui.theme.BronzeBadge
import com.aistudio.skripsiku.admin.ui.theme.CharcoalCard
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkMuted
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.PlayfairDisplayFamily
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.SandDeep
import com.aistudio.skripsiku.admin.ui.theme.SandSurface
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
        shape = RoundedCornerShape(20.dp),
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
    val roleLine = if (auth.isFounder) {
        "FOUNDER  •  KALAM ADMIN  •  v${BuildConfig.VERSION_NAME}"
    } else {
        "CLOUD ADMIN  •  KALAM  •  v${BuildConfig.VERSION_NAME}"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Editorial Hero Banner + Overlapping Gmail Profile Photo
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                ) {
                    // Background banner photo (real Gmail profile photo if available)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(SandDeep, SandSurface, PureCanvas)
                                )
                            )
                    ) {
                        if (auth.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = auth.photoUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .blur(12.dp)
                                    .alpha(0.55f)
                            )
                        }
                        // Soft warm cream veil fading into the canvas below
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0x331A1715),
                                            PureCanvas.copy(alpha = 0.25f),
                                            PureCanvas.copy(alpha = 0.92f),
                                            PureCanvas
                                        )
                                    )
                                )
                        )

                        // Subtle editorial watermark at top-left
                        Text(
                            text = "Kalam\nAdmin",
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 20.sp,
                            lineHeight = 22.sp,
                            color = InkPrimary.copy(alpha = 0.58f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 20.dp, top = 16.dp)
                        )

                        // Top-right circular profile/more button
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 12.dp, end = 16.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onOpenProfile)
                                .testTag("home_card_profile")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Buka profil & tim",
                                    tint = InkPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Overlapping circular Gmail avatar matching reference layout
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .size(96.dp)
                            .shadow(10.dp, CircleShape, ambientColor = Color(0x331A1715), spotColor = Color(0x331A1715))
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(4.dp, Color.White, CircleShape)
                            .clickable(onClick = onOpenProfile),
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
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(SandSurface, SandDeep)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initials,
                                    fontFamily = PlayfairDisplayFamily,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Serif Display Name + Warm Bronze Verified Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(
                        text = auth.displayName.ifBlank { "Administrator" },
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        lineHeight = 32.sp,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Terverifikasi",
                        tint = BronzeBadge,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = roleLine,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                    color = InkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = auth.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )

                Spacer(Modifier.height(16.dp))

                // Row of 5 circular quick-action buttons (echoing social icon row in reference)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularQuickAction(
                        icon = Icons.Rounded.AdminPanelSettings,
                        label = "Admin",
                        onClick = onOpenAdmins
                    )
                    CircularQuickAction(
                        icon = Icons.Rounded.School,
                        label = "Dosen",
                        onClick = onOpenDosen
                    )
                    CircularQuickAction(
                        icon = Icons.Rounded.Group,
                        label = "Pengguna",
                        onClick = onOpenUsers
                    )
                    CircularQuickAction(
                        icon = Icons.Rounded.Flag,
                        label = "Template",
                        badgeCount = pendingReports,
                        onClick = onOpenTemplates
                    )
                    CircularQuickAction(
                        icon = Icons.Rounded.Settings,
                        label = "Sistem",
                        onClick = onOpenSystem
                    )
                }
            }
        }

        // 2. Editorial Quick-Access Cards Row (matching the 4-card strip in reference)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialShortcutCard(
                        title = "Peran Admin",
                        subtitle = "${ui.admins.size} akun aktif",
                        icon = Icons.Rounded.AdminPanelSettings,
                        tintBg = Color(0xFFEEE4D6),
                        onClick = onOpenAdmins,
                        testTag = "home_card_admin",
                        modifier = Modifier.weight(1f)
                    )
                    EditorialShortcutCard(
                        title = "Hak Dosen",
                        subtitle = "$activeLecturers aktif",
                        icon = Icons.Rounded.School,
                        tintBg = Color(0xFFE3EAEB),
                        onClick = onOpenDosen,
                        testTag = "home_card_dosen",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditorialShortcutCard(
                        title = "Laporan Template",
                        subtitle = if (pendingReports > 0) "$pendingReports menunggu" else "${ui.templates.size} terbit",
                        icon = Icons.Rounded.Flag,
                        tintBg = Color(0xFFF0E4DF),
                        highlight = pendingReports > 0,
                        onClick = onOpenTemplates,
                        testTag = "home_card_templates",
                        modifier = Modifier.weight(1f)
                    )
                    EditorialShortcutCard(
                        title = "Pengguna & Log",
                        subtitle = if (onlineUsers > 0) "$onlineUsers online • ${ui.userLogs.size} total" else "${ui.userLogs.size} tercatat",
                        icon = Icons.Rounded.Group,
                        tintBg = Color(0xFFE9E6E1),
                        onClick = onOpenUsers,
                        testTag = "home_card_users",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Featured Dark Charcoal Banner Card (matching "FEATURED — My Latest Vlog")
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = CharcoalCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenSystem)
                    .testTag("home_card_system")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (ui.maintenance.isMaintenance) DangerCoral else Color(0xFF3E352E)
                        ) {
                            Text(
                                text = if (ui.maintenance.isMaintenance) "MAINTENANCE" else "RILIS UTAMA",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Update &\nSistem KALAM",
                            fontFamily = PlayfairDisplayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            lineHeight = 27.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Versi aktif v${ui.updateConfig.latestVersionName.ifBlank { BuildConfig.VERSION_NAME }} • Build ${ui.updateConfig.latestVersionCode}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color.White
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = CharcoalCard,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Kelola Sistem",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CharcoalCard
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = CharcoalCard,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Right framed brand logo preview
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.96f))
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

        // 4. Secondary Overview Section (matching "Shop My Favorites" + "View All" dark pill)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ringkasan Cepat",
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = InkPrimary
                    )
                    Surface(
                        shape = CircleShape,
                        color = CharcoalCard,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_card_team")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Profil & Tim",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatTile(
                        label = "Tim Admin",
                        value = "${ui.admins.size} akun",
                        icon = Icons.Rounded.Person,
                        onClick = onOpenAdmins,
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatTile(
                        label = "Dosen Aktif",
                        value = "$activeLecturers / ${ui.lecturers.size}",
                        icon = Icons.Rounded.School,
                        onClick = onOpenDosen,
                        modifier = Modifier.weight(1f)
                    )
                    if (auth.isFounder) {
                        SummaryStatTile(
                            label = "Server Tes",
                            value = if (ui.devStaging.latestVersionCode > 0L) "B#${ui.devStaging.latestVersionCode}" else "Siap",
                            icon = Icons.Rounded.Science,
                            onClick = onOpenDevStaging,
                            testTag = "home_card_dev_staging",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SummaryStatTile(
                            label = "Template",
                            value = "${ui.templates.size} item",
                            icon = Icons.Rounded.Flag,
                            onClick = onOpenTemplates,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Soft Sand Bottom Action Bar (matching "Join my newsletter" card)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SandSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SandDeep.copy(alpha = 0.7f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sesi Admin Aktif",
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Text(
                            text = "Keluar atau ganti akun Google",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = CharcoalCard,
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
                                color = Color.White
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Subtle Editorial Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = HairlineOutline)
                    Text(
                        text = BuildConfig.APP_DISPLAY_NAME,
                        fontFamily = PlayfairDisplayFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = InkPrimary
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = HairlineOutline)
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

@Composable
private fun CircularQuickAction(
    icon: ImageVector,
    label: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(48.dp)) {
            IconButton(
                onClick = onClick,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SandSurface)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = InkPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(DangerCoral)
                        .border(1.5.dp, PureCanvas, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun EditorialShortcutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tintBg: Color,
    highlight: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = IceCard,
        border = BorderStroke(1.dp, if (highlight) BronzeBadge else HairlineOutline),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .background(tintBg)
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = InkPrimary.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(30.dp)
                        .align(Alignment.CenterStart)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(InkPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        tint = InkPrimary,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = if (highlight) DangerCoral else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val baseModifier = modifier
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = IceCard,
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = if (testTag != null) baseModifier.testTag(testTag) else baseModifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = value,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(CharcoalCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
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
