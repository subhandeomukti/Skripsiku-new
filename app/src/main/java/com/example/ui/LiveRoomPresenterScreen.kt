package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ClassRoom
import com.example.data.model.PresentationSlide
import com.example.data.model.RoomChatMessage
import com.example.data.model.RoomParticipant
import com.example.data.model.SlideCommentItem
import com.example.data.model.SlideCommentStatus
import com.example.data.model.StudentSlideDeck
import com.example.data.model.TeachingDeck
import com.example.data.model.UserRole
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfacePureWhite

private enum class LiveWorkspacePane(val label: String) {
    SLIDES("Slide & Komentar"),
    CHAT("Chat Kelas"),
    PARTICIPANTS("Peserta & Moderasi")
}

@Composable
fun LiveRoomPresenterScreen(
    room: ClassRoom,
    currentUserId: String,
    currentUserName: String,
    userRole: UserRole,
    participants: List<RoomParticipant>,
    messages: List<RoomChatMessage>,
    slideComments: List<SlideCommentItem>,
    availableTeachingDecks: List<TeachingDeck>,
    availableStudentDecks: List<StudentSlideDeck>,
    onChangeSlideIndex: (Long) -> Unit,
    onSwitchRoomDeck: (deckId: String, title: String, slides: List<PresentationSlide>) -> Unit,
    onUpdateMyMedia: (cameraOn: Boolean, micOn: Boolean, handRaised: Boolean, audioOnly: Boolean) -> Unit,
    onModerateParticipant: (targetUid: String, mute: Boolean?, remove: Boolean?, lowerHand: Boolean) -> Unit,
    onAssignPresenter: (targetUid: String, targetName: String) -> Unit,
    onToggleRoomLock: (Boolean) -> Unit,
    onEndRoom: () -> Unit,
    onSendChat: (String) -> Unit,
    onAddSlideComment: (slideNum: Int, comment: String) -> Unit,
    onToggleSlideCommentResolved: (commentId: String, resolved: Boolean) -> Unit,
    onNotify: (String) -> Unit,
    onExitRoom: () -> Unit
) {
    BackHandler { onExitRoom() }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val isHostOrAdmin = room.hostUid == currentUserId || userRole == UserRole.ADMIN
    val isAssignedPresenter = room.presenterUid == currentUserId
    val canControlSlides = (isHostOrAdmin || isAssignedPresenter) && room.isLive

    val myParticipant = participants.firstOrNull { it.userId == currentUserId }
    val slides = room.parsedSlides
    val currentIdx = room.currentSlideIndex.toInt().coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val currentSlide = slides.getOrNull(currentIdx)

    var camGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val camPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        camGranted = granted
        if (granted) {
            onUpdateMyMedia(true, myParticipant?.micOn == true, myParticipant?.handRaised == true, false)
        } else {
            onNotify("Izin kamera ditolak. Kamera tetap nonaktif.")
        }
    }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
        if (granted) {
            onUpdateMyMedia(myParticipant?.cameraOn == true, true, myParticipant?.handRaised == true, myParticipant?.audioOnlyMode == true)
        } else {
            onNotify("Izin mikrofon ditolak.")
        }
    }

    val cameraOn = (myParticipant?.cameraOn == true) && !(myParticipant?.audioOnlyMode == true)
    val micOn = (myParticipant?.micOn == true) && !(myParticipant?.isMutedByHost == true)
    val handRaised = myParticipant?.handRaised == true
    val audioOnly = myParticipant?.audioOnlyMode ?: room.dataSaverDefault
    val micLevel by rememberMicSpeakingLevel(micOn = micOn, permissionGranted = micGranted)

    var activePane by remember { mutableStateOf(LiveWorkspacePane.SLIDES) }
    var chatDraft by remember { mutableStateOf("") }
    var slideCommentDraft by remember { mutableStateOf("") }
    var showNotes by remember { mutableStateOf(false) }
    var showDeckSwitcher by remember { mutableStateOf(false) }
    var showEndRoomDialog by remember { mutableStateOf(false) }

    if (myParticipant?.isRemoved == true && !isHostOrAdmin) {
        AlertDialog(
            onDismissRequest = onExitRoom,
            title = { Text("Sesi Diakhiri untuk Anda") },
            text = { Text("Host telah mengeluarkan Anda dari ruang kuliah ini.") },
            confirmButton = {
                Button(onClick = onExitRoom) { Text("Kembali") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Focus Mode Top Bar (Compact, dock hidden automatically by MainActivity)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(onClick = onExitRoom, modifier = Modifier.testTag("live_room_exit_button")) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Keluar ruang", tint = InkPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(
                        text = room.roomCode,
                        containerColor = if (room.isLive) SuccessGreenSoft else PillSurfaceNeutral,
                        contentColor = if (room.isLive) SuccessGreen else InkSecondary
                    )
                    Text(
                        text = "Presenter: ${room.presenterName.ifBlank { room.hostName }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = {
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText("Kode Ruang", room.roomCode))
                    onNotify("Kode ruang ${room.roomCode} disalin.")
                }
            ) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin kode ruang", tint = InkPrimary)
            }
            if (room.externalCallUrl.isNotBlank()) {
                IconButton(onClick = { runCatching { uriHandler.openUri(room.externalCallUrl) } }) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Buka tautan WebRTC/Video", tint = AccentCobalt)
                }
            }
            if (isHostOrAdmin) {
                IconButton(
                    onClick = { showEndRoomDialog = true },
                    modifier = Modifier.testTag("live_room_topbar_end_button")
                ) {
                    Icon(Icons.Rounded.StopCircle, contentDescription = "Berhenti & akhiri sesi", tint = CoralAlert)
                }
            }
        }

        // Media Control Strip (Kamera, Mic + Speaking Meter, Raise Hand, Mode Hemat Data Audio-Only)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfacePureWhite,
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveLocalCameraPreview(
                        cameraOn = cameraOn,
                        audioOnlyMode = audioOnly,
                        permissionGranted = camGranted,
                        modifier = Modifier.size(width = 84.dp, height = 62.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (audioOnly) "Hemat Data (Audio-Only)" else if (cameraOn) "Kamera Aktif (Lokal)" else "Kamera Nonaktif",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        LinearProgressIndicator(
                            progress = { if (micOn) micLevel.coerceIn(0.05f, 1f) else 0f },
                            color = SuccessGreen,
                            trackColor = PillSurfaceNeutral,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                        )
                        Text(
                            text = when {
                                myParticipant?.isMutedByHost == true -> "Dibisukan oleh Host/Dosen"
                                micOn -> "Mikrofon Aktif (${(micLevel * 100).toInt()}%)"
                                else -> "Mikrofon Senyap (Auto-mute)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (myParticipant?.isMutedByHost == true) CoralAlert else InkSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = cameraOn,
                        onClick = {
                            if (audioOnly) {
                                onNotify("Matikan Mode Hemat Data terlebih dahulu untuk menyalakan kamera.")
                            } else if (!cameraOn && !camGranted) {
                                camPermLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                onUpdateMyMedia(!cameraOn, micOn, handRaised, false)
                            }
                        },
                        leadingIcon = {
                            Icon(if (cameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(if (cameraOn) "Kamera On" else "Kamera Off") },
                        modifier = Modifier.height(48.dp).testTag("room_camera_toggle")
                    )
                    FilterChip(
                        selected = micOn,
                        enabled = myParticipant?.isMutedByHost != true,
                        onClick = {
                            if (!micOn && !micGranted) {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                onUpdateMyMedia(cameraOn, !micOn, handRaised, audioOnly)
                            }
                        },
                        leadingIcon = {
                            Icon(if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(if (micOn) "Mic On" else "Mic Off") },
                        modifier = Modifier.height(48.dp).testTag("room_mic_toggle")
                    )
                    FilterChip(
                        selected = handRaised,
                        onClick = { onUpdateMyMedia(cameraOn, micOn, !handRaised, audioOnly) },
                        leadingIcon = { Icon(Icons.Rounded.PanTool, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (handRaised) "Turunkan Tangan" else "Raise Hand") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberSoft,
                            selectedLabelColor = AmberGold
                        ),
                        modifier = Modifier.height(48.dp).testTag("room_raise_hand_toggle")
                    )
                    FilterChip(
                        selected = audioOnly,
                        onClick = { onUpdateMyMedia(false, micOn, handRaised, !audioOnly) },
                        leadingIcon = { Icon(Icons.Rounded.DataSaverOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Hemat Data") },
                        modifier = Modifier.height(48.dp).testTag("room_data_saver_toggle")
                    )
                }
            }
        }

        // Workspace Pane Tabs
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiveWorkspacePane.entries.forEach { pane ->
                val countSuffix = when (pane) {
                    LiveWorkspacePane.CHAT -> " (${messages.size})"
                    LiveWorkspacePane.PARTICIPANTS -> " (${participants.count { !it.isRemoved }})"
                    LiveWorkspacePane.SLIDES -> if (slides.isNotEmpty()) " (${currentIdx + 1}/${slides.size})" else ""
                }
                FilterChip(
                    selected = activePane == pane,
                    onClick = { activePane = pane },
                    label = { Text("${pane.label}$countSuffix", maxLines = 1) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ObsidianBlack,
                        selectedLabelColor = Color.White,
                        containerColor = PillSurfaceNeutral,
                        labelColor = InkPrimary
                    ),
                    modifier = Modifier.height(48.dp).testTag("room_pane_${pane.name.lowercase()}")
                )
            }
        }

        // Main Workspace Body
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activePane) {
                LiveWorkspacePane.SLIDES -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = ObsidianBlack,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = currentSlide?.parsedLayout?.label ?: "Slide Presentasi",
                                            containerColor = Color(0xFF2A7D68),
                                            contentColor = Color.White
                                        )
                                        if (canControlSlides) {
                                            OutlinedButton(
                                                onClick = { showDeckSwitcher = true },
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                                modifier = Modifier.height(48.dp).testTag("switch_room_deck_button")
                                            ) {
                                                Icon(Icons.Rounded.Slideshow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Ganti Slide", color = Color.White, maxLines = 1)
                                            }
                                        }
                                    }

                                    if (currentSlide == null) {
                                        Text(
                                            text = "Belum ada dek slide dimuat ke ruang ini.",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (canControlSlides) "Ketuk Ganti Slide untuk menampilkan PPT Dosen atau Slide Mahasiswa Anda." else "Menunggu dosen / presenter menampilkan materi.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFD1D5DB)
                                        )
                                    } else {
                                        Text(
                                            text = currentSlide.title,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = SurfacePureWhite,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                currentSlide.bullets.forEach { b ->
                                                    Text("• $b", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                                                }
                                            }
                                        }
                                        if (currentSlide.speakerNotes.isNotBlank() && canControlSlides) {
                                            TextButton(onClick = { showNotes = !showNotes }) {
                                                Text(if (showNotes) "Sembunyikan Catatan Presenter" else "Lihat Catatan Presenter", color = Color(0xFF9ED8C8))
                                            }
                                            if (showNotes) {
                                                Text(currentSlide.speakerNotes, style = MaterialTheme.typography.bodySmall, color = Color(0xFFE5E7EB))
                                            }
                                        }
                                    }

                                    if (slides.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            OutlinedButton(
                                                onClick = { if (currentIdx > 0) onChangeSlideIndex((currentIdx - 1).toLong()) },
                                                enabled = canControlSlides && currentIdx > 0,
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                                modifier = Modifier.height(48.dp).testTag("slide_prev_button")
                                            ) {
                                                Icon(Icons.Rounded.ArrowBack, contentDescription = "Slide Sebelumnya", tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Prev", color = Color.White)
                                            }
                                            Text(
                                                text = "Slide ${currentIdx + 1} / ${slides.size}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            Button(
                                                onClick = { if (currentIdx < slides.lastIndex) onChangeSlideIndex((currentIdx + 1).toLong()) },
                                                enabled = canControlSlides && currentIdx < slides.lastIndex,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = ObsidianBlack),
                                                modifier = Modifier.height(48.dp).testTag("slide_next_button")
                                            ) {
                                                Text("Next", fontWeight = FontWeight.Bold)
                                                Spacer(Modifier.size(4.dp))
                                                Icon(Icons.Rounded.ArrowForward, contentDescription = "Slide Berikutnya", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Komentar & Revisi per Slide + Rekap
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfacePureWhite,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Komentar Revisi Slide #${currentIdx + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedTextField(
                                            value = slideCommentDraft,
                                            onValueChange = { slideCommentDraft = it },
                                            label = { Text("Tulis catatan atau revisi slide...") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("slide_comment_input")
                                        )
                                        Button(
                                            onClick = {
                                                if (slideCommentDraft.isNotBlank()) {
                                                    onAddSlideComment(currentIdx + 1, slideCommentDraft)
                                                    slideCommentDraft = ""
                                                }
                                            },
                                            shape = CircleShape,
                                            colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                            modifier = Modifier.height(48.dp).testTag("slide_comment_send_button")
                                        ) {
                                            Icon(Icons.Rounded.Send, contentDescription = "Kirim komentar slide", modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    val filteredComments = slideComments.filter { it.slideNumber.toInt() == currentIdx + 1 }
                                    if (filteredComments.isEmpty()) {
                                        Text("Belum ada komentar pada slide ini.", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                    } else {
                                        filteredComments.forEach { cmt ->
                                            val resolved = cmt.parsedStatus == SlideCommentStatus.SELESAI
                                            Surface(
                                                color = PillSurfaceNeutral,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("${cmt.authorName} (${cmt.authorRole})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AccentCobalt)
                                                        Text(cmt.comment, style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                                                    }
                                                    if (isHostOrAdmin || cmt.authorUid == currentUserId) {
                                                        IconButton(onClick = { onToggleSlideCommentResolved(cmt.id, !resolved) }) {
                                                            Icon(
                                                                Icons.Rounded.CheckCircle,
                                                                contentDescription = "Tandai selesai",
                                                                tint = if (resolved) SuccessGreen else InkSecondary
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

                LiveWorkspacePane.CHAT -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val isMine = msg.userId == currentUserId
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isMine) ObsidianBlack else SurfacePureWhite,
                                    border = if (isMine) null else BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "${msg.senderName} · ${msg.senderRole}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMine) Color(0xFF9ED8C8) else AccentCobalt
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(msg.text, style = MaterialTheme.typography.bodySmall, color = if (isMine) Color.White else InkPrimary)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = chatDraft,
                                onValueChange = { chatDraft = it },
                                placeholder = { Text("Tulis pertanyaan atau diskusi kelas...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("room_chat_input")
                            )
                            Button(
                                onClick = {
                                    if (chatDraft.isNotBlank()) {
                                        onSendChat(chatDraft)
                                        chatDraft = ""
                                    }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                modifier = Modifier.height(48.dp).testTag("room_chat_send_button")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = "Kirim pesan", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                LiveWorkspacePane.PARTICIPANTS -> {
                    val activeParticipants = participants.filter { !it.isRemoved }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfacePureWhite,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Rekap Hadir: ${activeParticipants.size} Peserta",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkPrimary
                                    )
                                    if (isHostOrAdmin) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            OutlinedButton(
                                                onClick = { onToggleRoomLock(!room.isLocked) },
                                                shape = CircleShape,
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("room_lock_toggle_button")
                                            ) {
                                                Icon(if (room.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text(if (room.isLocked) "Buka Kunci" else "Kunci Ruang", color = InkPrimary, maxLines = 1)
                                            }
                                            Button(
                                                onClick = onEndRoom,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                                                modifier = Modifier.weight(1f).height(48.dp).testTag("room_end_button")
                                            ) {
                                                Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
                                                Text("Akhiri Sesi", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(activeParticipants, key = { it.userId }) { p ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfacePureWhite,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${p.displayName} (${p.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = InkPrimary)
                                            Text(
                                                text = buildString {
                                                    append(if (p.cameraOn) "Cam On" else "Cam Off")
                                                    append(" · ")
                                                    append(if (p.micOn && !p.isMutedByHost) "Mic On" else "Mic Mute")
                                                    if (p.audioOnlyMode) append(" · Hemat Data")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkSecondary
                                            )
                                        }
                                        if (p.handRaised) {
                                            StatusPill(text = "Angkat Tangan", containerColor = AmberSoft, contentColor = AmberGold)
                                        }
                                    }

                                    if (isHostOrAdmin && p.userId != currentUserId) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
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
                                                Spacer(Modifier.size(4.dp))
                                                Text(if (room.presenterUid == p.userId) "Presenter" else "Beri Hak Presentasi", color = AccentCobalt)
                                            }
                                            OutlinedButton(
                                                onClick = { onModerateParticipant(p.userId, null, true, true) },
                                                shape = CircleShape,
                                                modifier = Modifier.height(48.dp)
                                            ) {
                                                Icon(Icons.Rounded.PersonRemove, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.size(4.dp))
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
    }

    if (showEndRoomDialog) {
        AlertDialog(
            onDismissRequest = { showEndRoomDialog = false },
            title = { Text("Akhiri Sesi Ruang Kuliah?") },
            text = {
                Text(
                    "Begitu dihentikan, ruang kuliah ini akan otomatis hilang dari daftar mahasiswa dan semua peserta langsung dikeluarkan.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEndRoomDialog = false
                        onEndRoom()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) { Text("Berhenti & Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showEndRoomDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text("Batal")
                }
            }
        )
    }

    if (showDeckSwitcher) {
        AlertDialog(
            onDismissRequest = { showDeckSwitcher = false },
            title = { Text("Pilih Slide Presentasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isHostOrAdmin && availableTeachingDecks.isNotEmpty()) {
                        Text("Bank Materi Dosen:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        availableTeachingDecks.take(6).forEach { d ->
                            OutlinedButton(
                                onClick = {
                                    onSwitchRoomDeck(d.id, d.title, d.parsedSlides)
                                    showDeckSwitcher = false
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("P${d.meetingNumber}: ${d.title.take(28)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (availableStudentDecks.isNotEmpty()) {
                        Text("Slide Mahasiswa Saya:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        availableStudentDecks.take(6).forEach { sd ->
                            OutlinedButton(
                                onClick = {
                                    onSwitchRoomDeck(sd.id, sd.title, sd.parsedSlides)
                                    showDeckSwitcher = false
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("${sd.parsedPurpose.label}: ${sd.title.take(24)}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    if (availableTeachingDecks.isEmpty() && availableStudentDecks.isEmpty()) {
                        Text("Belum ada deck presentasi tersimpan.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDeckSwitcher = false }) { Text("Tutup") } }
        )
    }
}
