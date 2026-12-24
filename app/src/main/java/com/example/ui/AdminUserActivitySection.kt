package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.ActivityTimeFormatter
import com.example.data.firebase.UserActivityLog
import com.example.data.update.AdminDefaults
import com.example.data.usage.WordUsageManager
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark
import java.text.NumberFormat
import java.util.Locale

private enum class UserLogSortMode(val label: String) {
    RECENT("Terbaru Aktif"),
    LONGEST_USAGE("Durasi Terlama"),
    MOST_LOGINS("Sering Login")
}

@Composable
fun AdminUserActivitySection(
    userLogs: List<UserActivityLog>,
    resettingQuotaUserId: String? = null,
    onResetUserQuota: (UserActivityLog) -> Unit = {},
    onOpenUserDocuments: (UserActivityLog) -> Unit = {},
    onDeleteUserLog: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(UserLogSortMode.RECENT) }
    var pendingDeleteLog by remember { mutableStateOf<UserActivityLog?>(null) }
    var pendingResetQuotaLog by remember { mutableStateOf<UserActivityLog?>(null) }
    val numberFmt = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID")) }

    val nowMillis = remember(userLogs) { System.currentTimeMillis() }
    val activeNowCount = remember(userLogs, nowMillis) {
        userLogs.count { ActivityTimeFormatter.isRecentlyActive(it.lastActiveAt, nowMillis) }
    }
    val totalAllUsageSec = remember(userLogs) {
        userLogs.sumOf { it.totalUsageSeconds }
    }

    val filteredLogs = remember(userLogs, searchQuery, sortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = if (q.isBlank()) {
            userLogs
        } else {
            userLogs.filter {
                it.email.lowercase().contains(q) ||
                    it.displayName.lowercase().contains(q) ||
                    it.deviceModel.lowercase().contains(q) ||
                    it.appVersion.lowercase().contains(q)
            }
        }
        when (sortMode) {
            UserLogSortMode.RECENT -> matched.sortedByDescending {
                it.lastActiveAt?.toDate()?.time ?: it.lastLoginAt?.toDate()?.time ?: 0L
            }
            UserLogSortMode.LONGEST_USAGE -> matched.sortedByDescending { it.totalUsageSeconds }
            UserLogSortMode.MOST_LOGINS -> matched.sortedByDescending { it.loginCount }
        }
    }

    GlassDarkCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ManageAccounts,
                    contentDescription = null,
                    tint = MintGlow,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.admin_gmail_logs_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextOnDark
                )
            }
            StatusPill(
                text = "${userLogs.size} akun",
                containerColor = ObsidianBlack,
                contentColor = Color.White
            )
        }

        Text(
            text = stringResource(R.string.admin_gmail_logs_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = TextMutedOnDark,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActivityKpiTile(
                label = "Total Gmail",
                value = "${userLogs.size}",
                modifier = Modifier.weight(1f)
            )
            ActivityKpiTile(
                label = "Aktif Saat Ini",
                value = "$activeNowCount",
                highlightGreen = activeNowCount > 0,
                modifier = Modifier.weight(1f)
            )
            ActivityKpiTile(
                label = "Total Pakai",
                value = ActivityTimeFormatter.formatDuration(totalAllUsageSec),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = InkSecondary
                )
            },
            placeholder = { Text(stringResource(R.string.admin_gmail_logs_search_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ObsidianBlack,
                unfocusedBorderColor = HairlineBorderStrong,
                focusedTextColor = InkPrimary,
                unfocusedTextColor = InkPrimary,
                cursorColor = ObsidianBlack
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_user_log_search_input")
        )

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            UserLogSortMode.entries.forEach { mode ->
                FilterChip(
                    selected = sortMode == mode,
                    onClick = { sortMode = mode },
                    label = { Text(mode.label, maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ObsidianBlack,
                        selectedLabelColor = Color.White,
                        containerColor = PillSurfaceNeutral,
                        labelColor = InkPrimary
                    ),
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        if (filteredLogs.isEmpty()) {
            Surface(
                color = SurfaceSubtle,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (userLogs.isEmpty()) {
                        stringResource(R.string.admin_gmail_logs_empty)
                    } else {
                        stringResource(R.string.admin_gmail_logs_no_match)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedOnDark,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            filteredLogs.take(50).forEach { log ->
                val isOnline = ActivityTimeFormatter.isRecentlyActive(log.lastActiveAt, nowMillis)
                val isFounderEntry = log.email.trim().equals(AdminDefaults.PRIMARY_ADMIN_EMAIL, ignoreCase = true)
                val statusLabel = ActivityTimeFormatter.formatRelativeStatus(log.lastActiveAt, nowMillis)
                Surface(
                    color = SurfaceSubtle,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        width = if (isFounderEntry) 1.5.dp else 1.dp,
                        color = when {
                            isFounderEntry -> AmberGold.copy(alpha = 0.65f)
                            isOnline -> SuccessGreen.copy(alpha = 0.4f)
                            else -> HairlineBorder
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("user_activity_card_${log.userId}")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(if (isOnline) SuccessGreen else InkSecondary.copy(alpha = 0.4f))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isFounderEntry) {
                                            Image(
                                                painter = painterResource(R.drawable.ic_founder_crown),
                                                contentDescription = "Mahkota Founder",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .testTag("founder_crown_log_${log.userId}")
                                            )
                                        }
                                        Text(
                                            text = log.email.ifBlank { "(Email tidak tercatat)" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = TextOnDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = log.displayName.ifBlank { "Pengguna ${BuildConfig.APP_DISPLAY_NAME}" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMutedOnDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isFounderEntry) {
                                            StatusPill(
                                                text = "Founder",
                                                containerColor = AmberSoft,
                                                contentColor = AmberGold
                                            )
                                        }
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    text = statusLabel,
                                    containerColor = if (isOnline) SuccessGreenSoft else PillSurfaceNeutral,
                                    contentColor = if (isOnline) Color(0xFF166534) else InkPrimary
                                )
                                IconButton(
                                    onClick = { pendingDeleteLog = log },
                                    modifier = Modifier.testTag("delete_user_log_${log.userId}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Hapus log ${log.email}",
                                        tint = CoralAlert,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessTime,
                                        contentDescription = null,
                                        tint = AccentCobalt,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text("Total Pakai", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                        Text(
                                            text = ActivityTimeFormatter.formatDuration(log.totalUsageSeconds),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = ObsidianBlack,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text("Sesi Terakhir", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                        Text(
                                            text = ActivityTimeFormatter.formatDuration(log.lastSessionSeconds),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Login, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "Login ${log.loginCount}x · Terakhir: ${ActivityTimeFormatter.formatTimestamp(log.lastLoginAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${log.deviceModel.ifBlank { "-" }} · ${log.appVersion.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val quotaLimit = WordUsageManager.DEFAULT_WINDOW_WORD_LIMIT
                        val quotaUsed = log.aiQuotaUsedWords.coerceAtLeast(0L)
                        val quotaProgress = (quotaUsed.toFloat() / quotaLimit.toFloat()).coerceIn(0f, 1f)
                        val isQuotaFull = quotaUsed >= quotaLimit
                        val isResettingThisUser = resettingQuotaUserId == log.userId

                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isQuotaFull) CoralAlert.copy(alpha = 0.45f) else HairlineBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kuota Kata AI: ${numberFmt.format(quotaUsed)} / ${numberFmt.format(quotaLimit)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isQuotaFull) CoralAlert else InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (log.aiQuotaResetCount > 0L) {
                                            Text(
                                                text = "Direset admin ${log.aiQuotaResetCount}x" +
                                                    if (log.aiQuotaResetByEmail.isNotBlank()) " · oleh ${log.aiQuotaResetByEmail}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { pendingResetQuotaLog = log },
                                        enabled = !isResettingThisUser,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DockActivePill,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("reset_user_quota_${log.userId}")
                                    ) {
                                        if (isResettingThisUser) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = Color.White,
                                                strokeWidth = 2.dp
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.RestartAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.size(4.dp))
                                            Text(
                                                text = stringResource(R.string.admin_reset_quota_button),
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { quotaProgress },
                                    color = if (isQuotaFull) CoralAlert else AccentCobalt,
                                    trackColor = PillSurfaceNeutral,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }

                        Button(
                            onClick = { onOpenUserDocuments(log) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_user_docs_${log.userId}")
                        ) {
                            Icon(
                                imageVector = androidx.compose.material.icons.Icons.Rounded.ManageAccounts,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(6.dp))
                            Text("Kelola Naskah & Judul Pengguna", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    val targetReset = pendingResetQuotaLog
    if (targetReset != null) {
        AlertDialog(
            onDismissRequest = { pendingResetQuotaLog = null },
            title = { Text(stringResource(R.string.admin_reset_quota_dialog_title)) },
            text = {
                Text(
                    "Kuota kata AI untuk ${targetReset.email.ifBlank { targetReset.displayName }} akan langsung dikembalikan ke 0 / 15.000 kata di perangkatnya."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetUserQuota(targetReset)
                        pendingResetQuotaLog = null
                    },
                    modifier = Modifier.testTag("confirm_reset_user_quota_button")
                ) {
                    Text("Reset Sekarang", color = DockActivePill, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingResetQuotaLog = null }) {
                    Text("Batal")
                }
            }
        )
    }

    val targetDelete = pendingDeleteLog
    if (targetDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteLog = null },
            title = { Text("Hapus Log Pengguna?") },
            text = {
                Text("Log aktivitas untuk ${targetDelete.email.ifBlank { targetDelete.displayName }} akan dihapus dari daftar pantauan. Catatan akan dibuat ulang jika akun ini masuk lagi.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteUserLog(targetDelete.userId)
                        pendingDeleteLog = null
                    }
                ) {
                    Text("Hapus", color = CoralAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteLog = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun ActivityKpiTile(
    label: String,
    value: String,
    highlightGreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceSubtle,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (highlightGreen) SuccessGreen else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
