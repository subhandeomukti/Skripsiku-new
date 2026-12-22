package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import org.webrtc.EglBase
import org.webrtc.PeerConnection
import org.webrtc.VideoTrack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ClassRoom
import com.example.data.model.PresentationSlide
import com.example.data.model.RoomChatMessage
import com.example.data.model.RoomParticipant
import com.example.data.model.SlideCommentItem
import com.example.data.model.SlideCommentStatus
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralInk
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class SlideComparisonTable(
    val leftHeader: String,
    val rightHeader: String,
    val rows: List<Pair<String, String>>
)

internal fun formatElapsedSession(startMillis: Long, nowMillis: Long): String {
    val totalSeconds = ((nowMillis - startMillis).coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}

internal fun formatChatTimestamp(timestamp: Timestamp?): String {
    if (timestamp == null) return ""
    return runCatching {
        SimpleDateFormat("HH.mm", Locale("id", "ID")).format(Date(timestamp.toDate().time))
    }.getOrDefault("")
}

internal fun initialsOf(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "U"
    return if (parts.size == 1) parts[0].take(2).uppercase()
    else "${parts[0].first()}${parts[1].first()}".uppercase()
}

internal fun avatarTintFor(seed: String, isHostOrDosen: Boolean): Pair<Color, Color> {
    if (isHostOrDosen) return ObsidianBlack to Color.White
    val palette = listOf(
        Color(0xFFE5E7EB) to Color(0xFF1F2937),
        Color(0xFFDBEAFE) to Color(0xFF1E40AF),
        Color(0xFFDCFCE7) to Color(0xFF166534),
        Color(0xFFFEF3C7) to Color(0xFF92400E),
        Color(0xFFEDE9FE) to Color(0xFF5B21B6),
        Color(0xFFFFE4E6) to Color(0xFF9F1239)
    )
    val idx = (seed.hashCode() and 0x7FFFFFFF) % palette.size
    return palette[idx]
}

internal fun parseComparisonTable(title: String, bullets: List<String>): SlideComparisonTable? {
    val pipeRows = bullets.mapNotNull { b ->
        val parts = b.split("|").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.size == 2) parts[0] to parts[1] else null
    }
    if (pipeRows.size >= 2 && pipeRows.size == bullets.size) {
        val vsParts = title.replace(Regex("^\\d+[.)]\\s*"), "")
            .split(Regex("\\s+vs\\.?\\s+", RegexOption.IGNORE_CASE))
        return SlideComparisonTable(
            leftHeader = vsParts.getOrNull(0)?.trim().takeUnless { it.isNullOrBlank() } ?: "Aspek A",
            rightHeader = vsParts.getOrNull(1)?.trim().takeUnless { it.isNullOrBlank() } ?: "Aspek B",
            rows = pipeRows
        )
    }
    return null
}

@Composable
internal fun LiveRoomTopBar(
    room: ClassRoom,
    activeParticipantCount: Int,
    elapsedLabel: String,
    isHostOrAdmin: Boolean,
    audioOnly: Boolean,
    rtcStatusText: String = "",
    onExitRoom: () -> Unit,
    onOpenParticipants: () -> Unit,
    onCopyCode: () -> Unit,
    onOpenExternalCall: (() -> Unit)?,
    onToggleDataSaver: () -> Unit,
    onToggleRoomLock: () -> Unit,
    onRequestEndRoom: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(color = SurfacePureWhite, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onExitRoom,
                    modifier = Modifier.testTag("live_room_exit_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Keluar ruang",
                        tint = InkPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = room.title.ifBlank { "Ruang Kuliah Live" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (room.isLive) CoralAlert else InkTertiary)
                        )
                        Text(
                            text = if (room.isLive) "LIVE" else "BERAKHIR",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (room.isLive) CoralAlert else InkSecondary
                        )
                        Text(
                            text = "· $elapsedLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 1
                        )
                    }
                }

                // Participant Count Pill (48.dp touch target around crisp 32.dp pill)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onOpenParticipants)
                        .padding(horizontal = 4.dp, vertical = 8.dp)
                        .testTag("live_room_participants_pill"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, HairlineBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.People,
                                contentDescription = "Daftar peserta",
                                tint = InkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = activeParticipantCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Menu ruang kuliah",
                            tint = InkPrimary
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = SurfacePureWhite
                    ) {
                        DropdownMenuItem(
                            text = { Text("Salin Kode (${room.roomCode})") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                menuExpanded = false
                                onCopyCode()
                            }
                        )
                        if (onOpenExternalCall != null) {
                            DropdownMenuItem(
                                text = { Text("Buka Tautan Video/WebRTC") },
                                leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = AccentCobalt, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenExternalCall()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (audioOnly) "Matikan Hemat Data" else "Mode Hemat Data (Audio)") },
                            leadingIcon = { Icon(Icons.Rounded.DataSaverOn, contentDescription = null, tint = if (audioOnly) SuccessGreen else InkPrimary, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                menuExpanded = false
                                onToggleDataSaver()
                            }
                        )
                        if (isHostOrAdmin) {
                            HorizontalDivider(color = HairlineBorder)
                            DropdownMenuItem(
                                text = { Text(if (room.isLocked) "Buka Kunci Ruang" else "Kunci Ruang") },
                                leadingIcon = { Icon(if (room.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    menuExpanded = false
                                    onToggleRoomLock()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Berhenti & Akhiri Sesi", color = CoralAlert, fontWeight = FontWeight.SemiBold) },
                                leadingIcon = { Icon(Icons.Rounded.StopCircle, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    menuExpanded = false
                                    onRequestEndRoom()
                                }
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = HairlineBorder)
            // Slim Topic & Presenter Strip + Live Audio/Video Connection Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfacePureWhite)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Topik: ${room.courseName.ifBlank { room.title }} · ${room.presenterName.ifBlank { room.hostName }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (rtcStatusText.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = rtcStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (rtcStatusText.contains("Terhubung")) SuccessGreen else AmberGold,
                        maxLines = 1
                    )
                }
            }
            HorizontalDivider(color = HairlineBorder)
        }
    }
}

@Composable
internal fun LiveSlideShowcaseCard(
    deckTitle: String,
    slides: List<PresentationSlide>,
    currentIdx: Int,
    canControlSlides: Boolean,
    showNotes: Boolean,
    onToggleNotes: () -> Unit,
    onPrevSlide: () -> Unit,
    onNextSlide: () -> Unit,
    onOpenDeckSwitcher: () -> Unit,
    onExpandSlide: () -> Unit
) {
    val currentSlide = slides.getOrNull(currentIdx)
    val eyebrow = (deckTitle.ifBlank { currentSlide?.parsedLayout?.label ?: "SLIDE PRESENTASI" }).uppercase()
    val comparisonTable = remember(currentSlide) {
        if (currentSlide != null) parseComparisonTable(currentSlide.title, currentSlide.bullets) else null
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfacePureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (currentSlide == null && canControlSlides) {
                        TextButton(
                            onClick = onOpenDeckSwitcher,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Slideshow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Muat Slide")
                        }
                    }
                }

                if (currentSlide == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceSubtle)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 16.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Slideshow,
                            contentDescription = null,
                            tint = InkTertiary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Belum ada slide yang ditampilkan",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (canControlSlides) "Ketuk tombol Bahan Ajar di bawah untuk memuat materi presentasi."
                            else "Menunggu dosen atau presenter menampilkan materi kuliah.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Text(
                        text = currentSlide.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, lineHeight = 26.sp),
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )

                    if (comparisonTable != null) {
                        ComparisonSlideTableView(comparisonTable)
                    } else if (currentSlide.bullets.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                        ) {
                            currentSlide.bullets.forEachIndexed { idx, bullet ->
                                if (idx > 0) HorizontalDivider(color = HairlineBorder)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (idx % 2 == 0) SurfacePureWhite else SurfaceSubtle)
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(ObsidianBlack)
                                    )
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (currentSlide.speakerNotes.isNotBlank() && canControlSlides) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (showNotes) "Sembunyikan catatan presenter" else "Lihat catatan presenter",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentCobalt,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onToggleNotes)
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                            AnimatedVisibility(visible = showNotes) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = AccentCobaltSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = currentSlide.speakerNotes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkPrimary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            // Slide Footer Strip: "Slide X dari Y" | < Slide dikontrol Dosen > | Perbesar Slide
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (slides.isEmpty()) "0 Slide" else "Slide ${currentIdx + 1} dari ${slides.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkPrimary,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    val prevEnabled = canControlSlides && currentIdx > 0
                    val nextEnabled = canControlSlides && currentIdx < slides.lastIndex
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = prevEnabled, onClick = onPrevSlide)
                            .testTag("slide_prev_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (prevEnabled) PillSurfaceNeutral else SurfaceSubtle,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronLeft,
                                    contentDescription = "Slide Sebelumnya",
                                    tint = if (prevEnabled) InkPrimary else InkTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (canControlSlides) "Kontrol Slide" else "Slide dikontrol Dosen",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = nextEnabled, onClick = onNextSlide)
                            .testTag("slide_next_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = if (nextEnabled) PillSurfaceNeutral else SurfaceSubtle,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Slide Berikutnya",
                                    tint = if (nextEnabled) InkPrimary else InkTertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = currentSlide != null, onClick = onExpandSlide),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = SurfacePureWhite,
                        border = BorderStroke(1.dp, HairlineBorderStrong)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "Perbesar slide",
                                tint = if (currentSlide != null) InkPrimary else InkTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Perbesar",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (currentSlide != null) InkPrimary else InkTertiary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComparisonSlideTableView(table: SlideComparisonTable) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .border(1.dp, HairlineBorderStrong, RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceSubtle)
        ) {
            Text(
                text = table.leftHeader,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = InkPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp)
            )
            VerticalDivider(color = HairlineBorderStrong, modifier = Modifier.height(40.dp))
            Text(
                text = table.rightHeader,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = InkPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp)
            )
        }
        table.rows.forEach { (left, right) ->
            HorizontalDivider(color = HairlineBorder)
            Row(
                modifier = Modifier.fillMaxWidth().background(SurfacePureWhite),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = left,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp)
                )
                VerticalDivider(color = HairlineBorder, modifier = Modifier.height(44.dp))
                Text(
                    text = right,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
internal fun LiveParticipantsStrip(
    room: ClassRoom,
    currentUserId: String,
    currentUserName: String,
    participants: List<RoomParticipant>,
    eglBaseContext: EglBase.Context,
    localVideoTrack: VideoTrack?,
    remoteVideoTracks: Map<String, VideoTrack>,
    peerStates: Map<String, PeerConnection.IceConnectionState>,
    cameraOn: Boolean,
    audioOnly: Boolean,
    camGranted: Boolean,
    myMicOn: Boolean,
    myHandRaised: Boolean,
    onOpenParticipants: () -> Unit
) {
    val active = remember(participants) { participants.filter { !it.isRemoved } }
    val hostParticipant = remember(active, room.hostUid) {
        active.firstOrNull { it.userId == room.hostUid }
    }
    val ordered = remember(active, currentUserId, room.hostUid) {
        buildList {
            if (hostParticipant != null && hostParticipant.userId != currentUserId) {
                add(hostParticipant)
            }
            active.filter { it.userId != currentUserId && it.userId != room.hostUid }
                .forEach { add(it) }
        }
    }
    val overflowCount = (active.size - 1 - ordered.size).coerceAtLeast(0)

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        // Host tile first if someone else is host
        if (hostParticipant != null && hostParticipant.userId != currentUserId) {
            item(key = "host_${hostParticipant.userId}") {
                val remoteTrack = remoteVideoTracks[hostParticipant.userId]
                val iceState = peerStates[hostParticipant.userId]
                ParticipantVideoTile(
                    name = "${hostParticipant.displayName.ifBlank { room.hostName }} (Dosen)",
                    initials = initialsOf(hostParticipant.displayName.ifBlank { room.hostName }),
                    isHostOrDosen = true,
                    cameraOn = hostParticipant.cameraOn && !hostParticipant.audioOnlyMode,
                    videoTrack = remoteTrack,
                    eglBaseContext = eglBaseContext,
                    iceState = iceState,
                    micOn = hostParticipant.micOn && !hostParticipant.isMutedByHost,
                    handRaised = hostParticipant.handRaised,
                    isLiveSpeaker = true,
                    audioOnly = hostParticipant.audioOnlyMode,
                    onClick = onOpenParticipants
                )
            }
        }

        // Self tile ("Anda") with real WebRTC VideoTextureViewRenderer
        item(key = "self_tile") {
            SelfCameraTile(
                displayName = "$currentUserName (Anda)",
                initials = initialsOf(currentUserName),
                cameraOn = cameraOn,
                audioOnly = audioOnly,
                camGranted = camGranted,
                localVideoTrack = localVideoTrack,
                eglBaseContext = eglBaseContext,
                micOn = myMicOn,
                handRaised = myHandRaised,
                onClick = onOpenParticipants
            )
        }

        // Other visible participants with real remote WebRTC video streams
        items(ordered.filter { it.userId != hostParticipant?.userId }, key = { it.userId }) { p ->
            val isDosen = p.role.equals("DOSEN", ignoreCase = true) || p.userId == room.hostUid
            val remoteTrack = remoteVideoTracks[p.userId]
            val iceState = peerStates[p.userId]
            ParticipantVideoTile(
                name = if (isDosen) "${p.displayName} (Dosen)" else p.displayName,
                initials = initialsOf(p.displayName),
                isHostOrDosen = isDosen,
                cameraOn = p.cameraOn && !p.audioOnlyMode,
                videoTrack = remoteTrack,
                eglBaseContext = eglBaseContext,
                iceState = iceState,
                micOn = p.micOn && !p.isMutedByHost,
                handRaised = p.handRaised,
                isLiveSpeaker = isDosen,
                audioOnly = p.audioOnlyMode,
                onClick = onOpenParticipants
            )
        }

        // Overflow / "+N Mahasiswa" or "Kelola Peserta" card
        item(key = "overflow_participants") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfacePureWhite,
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .width(106.dp)
                    .height(88.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenParticipants)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val badgeAvatars = active.take(3)
                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                        if (badgeAvatars.isEmpty()) {
                            Box(
                                modifier = Modifier.size(28.dp).clip(CircleShape).background(PillSurfaceNeutral).border(1.5.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.People, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(16.dp))
                            }
                        } else {
                            badgeAvatars.forEach { p ->
                                val (bg, fg) = avatarTintFor(p.userId, p.role.equals("DOSEN", true))
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(bg)
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(initialsOf(p.displayName), fontSize = 9.sp, fontWeight = FontWeight.Bold, color = fg)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (overflowCount > 0) "+$overflowCount Peserta" else "${active.size} Peserta",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = InkPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SelfCameraTile(
    displayName: String,
    initials: String,
    cameraOn: Boolean,
    audioOnly: Boolean,
    camGranted: Boolean,
    localVideoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context,
    micOn: Boolean,
    handRaised: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1F242D),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .width(128.dp)
            .height(88.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (cameraOn && !audioOnly && camGranted && localVideoTrack != null) {
                WebRtcVideoView(
                    videoTrack = localVideoTrack,
                    eglBaseContext = eglBaseContext,
                    mirror = true,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color(0xFF2B313B), Color(0xFF191D24)))),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // Top-left status badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.58f),
                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (cameraOn && !audioOnly) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = if (audioOnly) "Hemat" else if (cameraOn) "Kamera Aktif" else "Off",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            // Top-right mic / hand badges
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (handRaised) {
                    Box(
                        modifier = Modifier.size(20.dp).clip(CircleShape).background(AmberGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PanTool, contentDescription = "Tangan diangkat", tint = Color.White, modifier = Modifier.size(11.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(if (micOn) SuccessGreen else Color.Black.copy(alpha = 0.58f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            // Bottom name gradient scrim
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Text(
                    text = displayName,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ParticipantVideoTile(
    name: String,
    initials: String,
    isHostOrDosen: Boolean,
    cameraOn: Boolean,
    videoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context,
    iceState: PeerConnection.IceConnectionState?,
    micOn: Boolean,
    handRaised: Boolean,
    isLiveSpeaker: Boolean,
    audioOnly: Boolean,
    onClick: () -> Unit
) {
    val (avatarBg, avatarFg) = avatarTintFor(name, isHostOrDosen)
    val showRemoteVideo = cameraOn && !audioOnly && videoTrack != null
    val isConnected = iceState == PeerConnection.IceConnectionState.CONNECTED ||
        iceState == PeerConnection.IceConnectionState.COMPLETED
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isHostOrDosen || showRemoteVideo) Color(0xFF28303B) else SurfaceSubtle,
        border = BorderStroke(1.dp, if (isConnected) SuccessGreen.copy(alpha = 0.55f) else HairlineBorder),
        modifier = Modifier
            .width(128.dp)
            .height(88.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (showRemoteVideo && videoTrack != null) {
                WebRtcVideoView(
                    videoTrack = videoTrack,
                    eglBaseContext = eglBaseContext,
                    mirror = false,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (isHostOrDosen) Brush.verticalGradient(listOf(Color(0xFF39424E), Color(0xFF1E242C)))
                            else Brush.verticalGradient(listOf(Color(0xFFF3F4F6), Color(0xFFE5E7EB)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(avatarBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(initials, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = avatarFg)
                    }
                }
            }

            if (isLiveSpeaker) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (micOn) SuccessGreen else Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = if (micOn) "On" else "Muted",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CoralAlert,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(Color.White))
                        Text("LIVE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (handRaised) {
                        Box(
                            modifier = Modifier.size(20.dp).clip(CircleShape).background(AmberGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PanTool, contentDescription = "Tangan diangkat", tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (micOn) SuccessGreen else Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                if (audioOnly) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                    ) {
                        Text(
                            text = "Audio",
                            fontSize = 9.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))))
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Text(
                    text = name,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun LiveActionPillBar(
    micOn: Boolean,
    mutedByHost: Boolean,
    micLevel: Float,
    cameraOn: Boolean,
    speakerOn: Boolean,
    handRaised: Boolean,
    audioOnly: Boolean,
    discussionCount: Int,
    discussionVisible: Boolean,
    canControlSlides: Boolean,
    isHostOrAdmin: Boolean,
    onToggleMic: () -> Unit,
    onToggleCamera: () -> Unit,
    onFlipCamera: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHand: () -> Unit,
    onToggleDiscussion: () -> Unit,
    onOpenMaterials: () -> Unit,
    onToggleDataSaver: () -> Unit,
    onRequestEndRoom: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfacePureWhite,
        border = BorderStroke(1.dp, HairlineBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Mic Pill
            ActionBarPill(
                label = when {
                    mutedByHost -> "Dibisukan"
                    micOn -> "Mic ${(micLevel * 100).toInt().coerceAtLeast(1)}%"
                    else -> "Muted"
                },
                icon = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                containerColor = if (micOn) SuccessGreen else SurfacePureWhite,
                contentColor = if (micOn) Color.White else CoralAlert,
                borderColor = if (micOn) SuccessGreen else CoralAlert.copy(alpha = 0.55f),
                enabled = !mutedByHost,
                testTag = "room_mic_toggle",
                onClick = onToggleMic
            )

            // Camera Pill
            ActionBarPill(
                label = if (cameraOn && !audioOnly) "Kamera On" else "Kamera Off",
                icon = if (cameraOn && !audioOnly) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                containerColor = if (cameraOn && !audioOnly) ObsidianBlack else SurfacePureWhite,
                contentColor = if (cameraOn && !audioOnly) Color.White else InkPrimary,
                borderColor = if (cameraOn && !audioOnly) ObsidianBlack else HairlineBorderStrong,
                testTag = "room_camera_toggle",
                onClick = onToggleCamera
            )

            // Flip Camera Pill (only shown when camera is actively streaming)
            if (cameraOn && !audioOnly) {
                ActionBarPill(
                    label = "Putar",
                    icon = Icons.Rounded.FlipCameraAndroid,
                    containerColor = SurfacePureWhite,
                    contentColor = InkPrimary,
                    borderColor = HairlineBorderStrong,
                    testTag = "room_camera_flip",
                    onClick = onFlipCamera
                )
            }

            // Speakerphone / Earpiece Toggle Pill
            ActionBarPill(
                label = if (speakerOn) "Speaker" else "Telepon",
                icon = if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.PhoneInTalk,
                containerColor = if (speakerOn) AccentCobaltSoft else SurfacePureWhite,
                contentColor = if (speakerOn) AccentCobalt else InkPrimary,
                borderColor = if (speakerOn) AccentCobalt.copy(alpha = 0.45f) else HairlineBorderStrong,
                testTag = "room_speaker_toggle",
                onClick = onToggleSpeaker
            )

            // Raise Hand Pill
            ActionBarPill(
                label = if (handRaised) "Diangkat" else "Angkat Tangan",
                icon = Icons.Rounded.PanTool,
                containerColor = if (handRaised) AmberSoft else SurfacePureWhite,
                contentColor = if (handRaised) AmberGold else InkPrimary,
                borderColor = if (handRaised) AmberGold.copy(alpha = 0.6f) else HairlineBorderStrong,
                testTag = "room_raise_hand_toggle",
                onClick = onToggleHand
            )

            // Discussion Pill
            ActionBarPill(
                label = "Diskusi ($discussionCount)",
                icon = Icons.Rounded.ChatBubbleOutline,
                containerColor = if (discussionVisible) PillSurfaceNeutral else SurfacePureWhite,
                contentColor = InkPrimary,
                borderColor = if (discussionVisible) HairlineBorderStrong else HairlineBorder,
                testTag = "room_pane_chat",
                onClick = onToggleDiscussion
            )

            // Bahan Ajar / Slide Deck Switcher Pill
            ActionBarPill(
                label = "Bahan Ajar",
                icon = Icons.Rounded.Slideshow,
                containerColor = SurfacePureWhite,
                contentColor = InkPrimary,
                borderColor = HairlineBorderStrong,
                testTag = if (canControlSlides) "switch_room_deck_button" else "room_materials_button",
                onClick = onOpenMaterials
            )

            // Hemat Data Pill
            ActionBarPill(
                label = "Hemat Data",
                icon = Icons.Rounded.DataSaverOn,
                containerColor = if (audioOnly) SuccessGreenSoft else SurfacePureWhite,
                contentColor = if (audioOnly) SuccessGreen else InkSecondary,
                borderColor = if (audioOnly) SuccessGreen.copy(alpha = 0.45f) else HairlineBorder,
                testTag = "room_data_saver_toggle",
                onClick = onToggleDataSaver
            )

            // Stop Session quick pill for Host / Admin
            if (isHostOrAdmin) {
                ActionBarPill(
                    label = "Berhenti",
                    icon = Icons.Rounded.StopCircle,
                    containerColor = Color(0xFFFEF2F2),
                    contentColor = CoralInk,
                    borderColor = CoralAlert.copy(alpha = 0.5f),
                    testTag = "live_room_topbar_end_button",
                    onClick = onRequestEndRoom
                )
            }
        }
    }
}

@Composable
private fun ActionBarPill(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else InkTertiary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) contentColor else InkTertiary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun LiveDiscussionMessageRow(
    senderName: String,
    senderRole: String,
    timestampLabel: String,
    text: String,
    isHostOrDosen: Boolean
) {
    val (bg, fg) = avatarTintFor(senderName, isHostOrDosen)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initialsOf(senderName),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val isFounderSender = senderName.contains("subhandeomukti@gmail.com", ignoreCase = true) || senderRole.equals("FOUNDER", true)
                val isAdminSender = !isFounderSender && (senderRole.equals("ADMIN", true) || senderRole.equals("Admin", true))
                val roleLabel = when {
                    isFounderSender -> " (FOUNDER)"
                    isAdminSender -> " (Admin)"
                    isHostOrDosen -> " (Dosen)"
                    else -> ""
                }
                val textColor = if (isFounderSender) AmberGold else InkPrimary
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    if (isFounderSender) {
                        Image(
                            painter = painterResource(R.drawable.ic_founder_crown),
                            contentDescription = "Mahkota Founder",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "$senderName$roleLabel",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (timestampLabel.isNotBlank()) {
                    Text(
                        text = "· $timestampLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = InkPrimary
            )
        }
    }
}

@Composable
internal fun LiveSlideCommentRow(
    item: SlideCommentItem,
    canToggleResolve: Boolean,
    onToggleResolve: () -> Unit
) {
    val resolved = item.parsedStatus == SlideCommentStatus.SELESAI
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "${item.authorName} (${item.authorRole})",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = AccentCobalt
                )
                if (resolved) {
                    StatusPill(text = "Selesai", containerColor = SuccessGreenSoft, contentColor = SuccessGreen)
                }
            }
            Text(
                text = item.comment,
                style = MaterialTheme.typography.bodySmall,
                color = if (resolved) InkSecondary else InkPrimary
            )
        }
        if (canToggleResolve) {
            IconButton(onClick = onToggleResolve) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = if (resolved) "Tandai belum selesai" else "Tandai selesai",
                    tint = if (resolved) SuccessGreen else InkTertiary
                )
            }
        }
    }
}

@Composable
internal fun LiveSlideFullscreenDialog(
    deckTitle: String,
    slides: List<PresentationSlide>,
    currentIdx: Int,
    canControlSlides: Boolean,
    showNotes: Boolean,
    onToggleNotes: () -> Unit,
    onPrevSlide: () -> Unit,
    onNextSlide: () -> Unit,
    onDismiss: () -> Unit
) {
    val slide = slides.getOrNull(currentIdx) ?: return
    val comparisonTable = remember(slide) { parseComparisonTable(slide.title, slide.bullets) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = SurfacePureWhite,
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                        Text(
                            text = deckTitle.ifBlank { slide.parsedLayout.label },
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Slide ${currentIdx + 1} dari ${slides.size}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Tutup layar penuh", tint = InkPrimary)
                    }
                }
                HorizontalDivider(color = HairlineBorder)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = slide.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    if (comparisonTable != null) {
                        ComparisonSlideTableView(comparisonTable)
                    } else {
                        slide.bullets.forEach { bullet ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(ObsidianBlack)
                                )
                                Text(bullet, style = MaterialTheme.typography.bodyLarge, color = InkPrimary)
                            }
                        }
                    }
                    if (slide.speakerNotes.isNotBlank() && canControlSlides) {
                        TextButton(onClick = onToggleNotes) {
                            Text(if (showNotes) "Sembunyikan catatan presenter" else "Tampilkan catatan presenter")
                        }
                        if (showNotes) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AccentCobaltSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(slide.speakerNotes, style = MaterialTheme.typography.bodyMedium, color = InkPrimary, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(color = HairlineBorder)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPrevSlide,
                        enabled = canControlSlides && currentIdx > 0,
                        shape = CircleShape,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sebelumnya")
                    }
                    Button(
                        onClick = onNextSlide,
                        enabled = canControlSlides && currentIdx < slides.lastIndex,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Berikutnya")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveParticipantsSheetDialog(
    room: ClassRoom,
    currentUserId: String,
    isHostOrAdmin: Boolean,
    participants: List<RoomParticipant>,
    onModerateParticipant: (targetUid: String, mute: Boolean?, remove: Boolean?, lowerHand: Boolean) -> Unit,
    onAssignPresenter: (targetUid: String, targetName: String) -> Unit,
    onToggleRoomLock: (Boolean) -> Unit,
    onRequestEndRoom: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeParticipants = remember(participants) { participants.filter { !it.isRemoved } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfacePureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Peserta & Moderasi (${activeParticipants.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary
                )
                StatusPill(
                    text = room.roomCode,
                    containerColor = PillSurfaceNeutral,
                    contentColor = InkPrimary
                )
            }

            if (isHostOrAdmin) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onToggleRoomLock(!room.isLocked) },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("room_lock_toggle_button")
                    ) {
                        Icon(if (room.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (room.isLocked) "Buka Kunci" else "Kunci Ruang", color = InkPrimary, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onDismiss()
                            onRequestEndRoom()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("room_end_button")
                    ) {
                        Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Akhiri Sesi", maxLines = 1)
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeParticipants, key = { it.userId }) { p ->
                    val isDosen = p.role.equals("DOSEN", true) || p.userId == room.hostUid
                    val (bg, fg) = avatarTintFor(p.userId, isDosen)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceSubtle,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(36.dp).clip(CircleShape).background(bg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(initialsOf(p.displayName), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${p.displayName}${if (p.userId == currentUserId) " (Anda)" else ""}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append(p.role)
                                            append(" · ")
                                            append(if (p.cameraOn) "Cam On" else "Cam Off")
                                            append(" · ")
                                            append(if (p.micOn && !p.isMutedByHost) "Mic On" else "Muted")
                                            if (p.audioOnlyMode) append(" · Hemat")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }
                                if (p.handRaised) {
                                    StatusPill(text = "Angkat", containerColor = AmberSoft, contentColor = AmberGold)
                                }
                            }

                            if (isHostOrAdmin && p.userId != currentUserId) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    OutlinedButton(
                                        onClick = { onModerateParticipant(p.userId, !p.isMutedByHost, null, true) },
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text(if (p.isMutedByHost) "Izinkan Mic" else "Mute", color = InkPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = { onAssignPresenter(p.userId, p.displayName) },
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CoPresent, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (room.presenterUid == p.userId) "Presenter" else "Beri Presentasi", color = AccentCobalt)
                                    }
                                    OutlinedButton(
                                        onClick = { onModerateParticipant(p.userId, null, true, true) },
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PersonRemove, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Keluarkan", color = CoralAlert)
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
