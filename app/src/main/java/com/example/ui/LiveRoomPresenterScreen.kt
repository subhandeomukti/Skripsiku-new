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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.model.ClassRoom
import com.example.data.model.PresentationSlide
import com.example.data.model.RoomChatMessage
import com.example.data.model.RoomParticipant
import com.example.data.model.RtcSignal
import com.example.data.model.SlideCommentItem
import com.example.data.model.StudentSlideDeck
import com.example.data.model.TeachingDeck
import com.example.data.model.UserRole
import org.webrtc.PeerConnection
import com.example.ui.theme.CanvasLight
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle
import kotlinx.coroutines.delay

private enum class DiscussionSectionTab(val label: String) {
    CHAT("Diskusi"),
    SLIDE_NOTES("Komentar Slide")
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
    onExitRoom: () -> Unit,
    incomingRtcSignals: List<RtcSignal> = emptyList(),
    onSendRtcSignal: (
        toUid: String,
        type: String,
        sdp: String,
        candidate: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) -> Unit = { _, _, _, _, _, _ -> },
    onConsumeRtcSignal: (signalId: String) -> Unit = {}
) {
    BackHandler { onExitRoom() }

    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val isHostOrAdmin = room.hostUid == currentUserId || userRole == UserRole.ADMIN
    val isAssignedPresenter = room.presenterUid == currentUserId
    val canControlSlides = (isHostOrAdmin || isAssignedPresenter) && room.isLive

    val myParticipant = participants.firstOrNull { it.userId == currentUserId }
    val activeParticipantCount = remember(participants) { participants.count { !it.isRemoved } }
    val slides = room.parsedSlides
    val currentIdx = room.currentSlideIndex.toInt().coerceIn(0, (slides.size - 1).coerceAtLeast(0))
    val filteredSlideComments = remember(slideComments, currentIdx) {
        slideComments.filter { it.slideNumber.toInt() == currentIdx + 1 }
    }

    // Live session elapsed timer
    val sessionStartMillis = remember(room.id, room.createdAt) {
        room.createdAt?.toDate()?.time ?: System.currentTimeMillis()
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(room.id, room.isLive) {
        while (room.isLive) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val elapsedLabel = remember(sessionStartMillis, nowMillis) {
        formatElapsedSession(sessionStartMillis, nowMillis)
    }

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

    val sendSignalRef by rememberUpdatedState(onSendRtcSignal)
    val consumeSignalRef by rememberUpdatedState(onConsumeRtcSignal)

    val rtcManager = remember(room.id, currentUserId) {
        ClassroomWebRtcManager(
            context = context,
            myUid = currentUserId,
            onSendSignal = { toUid, type, sdp, cand, mid, idx ->
                sendSignalRef(toUid, type, sdp, cand, mid, idx)
            },
            onConsumeSignal = { sigId ->
                consumeSignalRef(sigId)
            }
        )
    }
    DisposableEffect(rtcManager) {
        onDispose { rtcManager.dispose() }
    }

    val localVideoTrack by rtcManager.localVideoTrack.collectAsStateWithLifecycle()
    val remoteVideoTracks by rtcManager.remoteVideoTracks.collectAsStateWithLifecycle()
    val peerStates by rtcManager.peerStates.collectAsStateWithLifecycle()
    val micLevel by rtcManager.micLevel.collectAsStateWithLifecycle()
    val speakerOn by rtcManager.speakerphoneOn.collectAsStateWithLifecycle()

    LaunchedEffect(cameraOn, micOn, audioOnly, camGranted, micGranted, rtcManager) {
        rtcManager.updateLocalMedia(
            cameraOn = cameraOn,
            micOn = micOn,
            audioOnly = audioOnly,
            camGranted = camGranted,
            micGranted = micGranted
        )
    }

    val activeRemoteUids = remember(participants, currentUserId) {
        participants.filter { !it.isRemoved && it.userId != currentUserId }.map { it.userId }
    }
    LaunchedEffect(activeRemoteUids, rtcManager) {
        rtcManager.syncParticipants(activeRemoteUids)
    }

    LaunchedEffect(incomingRtcSignals, rtcManager) {
        if (incomingRtcSignals.isNotEmpty()) {
            rtcManager.handleIncomingSignals(incomingRtcSignals)
        }
    }

    val connectedPeerCount = remember(peerStates) {
        peerStates.values.count {
            it == PeerConnection.IceConnectionState.CONNECTED ||
                it == PeerConnection.IceConnectionState.COMPLETED
        }
    }
    val rtcStatusText = remember(activeRemoteUids.size, connectedPeerCount) {
        when {
            activeRemoteUids.isEmpty() -> ""
            connectedPeerCount > 0 -> "Terhubung ($connectedPeerCount)"
            else -> "Menghubungkan..."
        }
    }

    var showDiscussion by remember { mutableStateOf(true) }
    var discussionTab by remember { mutableStateOf(DiscussionSectionTab.CHAT) }
    var chatDraft by remember { mutableStateOf("") }
    var slideCommentDraft by remember { mutableStateOf("") }
    var showNotes by remember { mutableStateOf(false) }
    var showDeckSwitcher by remember { mutableStateOf(false) }
    var showEndRoomDialog by remember { mutableStateOf(false) }
    var showParticipantsSheet by remember { mutableStateOf(false) }
    var showFullscreenSlide by remember { mutableStateOf(false) }

    if (myParticipant?.isRemoved == true && !isHostOrAdmin) {
        AlertDialog(
            onDismissRequest = onExitRoom,
            title = { Text("Sesi Diakhiri untuk Anda") },
            text = { Text("Host telah mengeluarkan Anda dari ruang kuliah ini.") },
            confirmButton = {
                Button(onClick = onExitRoom, modifier = Modifier.height(48.dp)) { Text("Kembali") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasLight)
            .imePadding()
            .navigationBarsPadding()
    ) {
        LiveRoomTopBar(
            room = room,
            activeParticipantCount = activeParticipantCount,
            elapsedLabel = elapsedLabel,
            isHostOrAdmin = isHostOrAdmin,
            audioOnly = audioOnly,
            rtcStatusText = rtcStatusText,
            onExitRoom = onExitRoom,
            onOpenParticipants = { showParticipantsSheet = true },
            onCopyCode = {
                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cb?.setPrimaryClip(ClipData.newPlainText("Kode Ruang", room.roomCode))
                onNotify("Kode ruang ${room.roomCode} disalin.")
            },
            onOpenExternalCall = if (room.externalCallUrl.isNotBlank()) {
                { runCatching { uriHandler.openUri(room.externalCallUrl) } }
            } else null,
            onToggleDataSaver = { onUpdateMyMedia(false, micOn, handRaised, !audioOnly) },
            onToggleRoomLock = { onToggleRoomLock(!room.isLocked) },
            onRequestEndRoom = { showEndRoomDialog = true }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Clean Editorial Slide Showcase Card
            item(key = "slide_showcase") {
                LiveSlideShowcaseCard(
                    deckTitle = room.activeDeckTitle,
                    slides = slides,
                    currentIdx = currentIdx,
                    canControlSlides = canControlSlides,
                    showNotes = showNotes,
                    onToggleNotes = { showNotes = !showNotes },
                    onPrevSlide = { if (currentIdx > 0) onChangeSlideIndex((currentIdx - 1).toLong()) },
                    onNextSlide = { if (currentIdx < slides.lastIndex) onChangeSlideIndex((currentIdx + 1).toLong()) },
                    onOpenDeckSwitcher = { showDeckSwitcher = true },
                    onExpandSlide = { showFullscreenSlide = true }
                )
            }

            // 2. Horizontal Participant Video / Avatar Tile Strip
            item(key = "participants_strip") {
                LiveParticipantsStrip(
                    room = room,
                    currentUserId = currentUserId,
                    currentUserName = currentUserName,
                    participants = participants,
                    eglBaseContext = rtcManager.eglBaseContext,
                    localVideoTrack = localVideoTrack,
                    remoteVideoTracks = remoteVideoTracks,
                    peerStates = peerStates,
                    cameraOn = cameraOn,
                    audioOnly = audioOnly,
                    camGranted = camGranted,
                    myMicOn = micOn,
                    myHandRaised = handRaised,
                    onOpenParticipants = { showParticipantsSheet = true }
                )
            }

            // 3. Compact Horizontal Action Pill Bar
            item(key = "action_pill_bar") {
                LiveActionPillBar(
                    micOn = micOn,
                    mutedByHost = myParticipant?.isMutedByHost == true,
                    micLevel = micLevel,
                    cameraOn = cameraOn,
                    speakerOn = speakerOn,
                    handRaised = handRaised,
                    audioOnly = audioOnly,
                    discussionCount = messages.size,
                    discussionVisible = showDiscussion,
                    canControlSlides = canControlSlides,
                    isHostOrAdmin = isHostOrAdmin,
                    onToggleMic = {
                        if (!micOn && !micGranted) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            onUpdateMyMedia(cameraOn, !micOn, handRaised, audioOnly)
                        }
                    },
                    onToggleCamera = {
                        if (audioOnly) {
                            onNotify("Matikan Mode Hemat Data terlebih dahulu untuk menyalakan kamera.")
                        } else if (!cameraOn && !camGranted) {
                            camPermLauncher.launch(Manifest.permission.CAMERA)
                        } else {
                            onUpdateMyMedia(!cameraOn, micOn, handRaised, false)
                        }
                    },
                    onFlipCamera = { rtcManager.switchCamera() },
                    onToggleSpeaker = { rtcManager.toggleSpeakerphone() },
                    onToggleHand = { onUpdateMyMedia(cameraOn, micOn, !handRaised, audioOnly) },
                    onToggleDiscussion = {
                        if (showDiscussion && discussionTab == DiscussionSectionTab.CHAT) {
                            showDiscussion = false
                        } else {
                            showDiscussion = true
                            discussionTab = DiscussionSectionTab.CHAT
                        }
                    },
                    onOpenMaterials = {
                        if (canControlSlides) {
                            showDeckSwitcher = true
                        } else {
                            showDiscussion = true
                            discussionTab = DiscussionSectionTab.SLIDE_NOTES
                        }
                    },
                    onToggleDataSaver = { onUpdateMyMedia(false, micOn, handRaised, !audioOnly) },
                    onRequestEndRoom = { showEndRoomDialog = true }
                )
            }

            // 4. Collapsible Inline Discussion & Slide Comments Card Header
            item(key = "discussion_card") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Header Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Diskusi Sesi & Pertanyaan (${messages.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { showDiscussion = !showDiscussion },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(
                                    text = if (showDiscussion) "Sembunyikan" else "Tampilkan",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        if (showDiscussion) {
                            HorizontalDivider(color = HairlineBorder)

                            // Compact sub-tabs for Diskusi vs Komentar Slide
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DiscussionSectionTab.entries.forEach { tab ->
                                    val selected = discussionTab == tab
                                    val count = if (tab == DiscussionSectionTab.CHAT) messages.size else filteredSlideComments.size
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable { discussionTab = tab },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) ObsidianBlack else PillSurfaceNeutral
                                        ) {
                                            Text(
                                                text = "${tab.label} ($count)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) Color.White else InkPrimary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = HairlineBorder)

                            if (discussionTab == DiscussionSectionTab.CHAT) {
                                if (messages.isEmpty()) {
                                    EmptyDiscussionState("Belum ada pesan diskusi. Mulai bertanya ke dosen atau kelas.")
                                } else {
                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                        messages.forEachIndexed { idx, msg ->
                                            val isDosen = msg.senderRole.equals("DOSEN", true) || msg.userId == room.hostUid
                                            LiveDiscussionMessageRow(
                                                senderName = msg.senderName,
                                                senderRole = msg.senderRole,
                                                timestampLabel = formatChatTimestamp(msg.createdAt),
                                                text = msg.text,
                                                isHostOrDosen = isDosen
                                            )
                                            if (idx < messages.lastIndex) {
                                                HorizontalDivider(
                                                    color = HairlineBorder.copy(alpha = 0.6f),
                                                    modifier = Modifier.padding(start = 58.dp, end = 14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (filteredSlideComments.isEmpty()) {
                                    EmptyDiscussionState("Belum ada catatan revisi pada slide #${currentIdx + 1}.")
                                } else {
                                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                        filteredSlideComments.forEachIndexed { idx, item ->
                                            LiveSlideCommentRow(
                                                item = item,
                                                canToggleResolve = isHostOrAdmin || item.authorUid == currentUserId,
                                                onToggleResolve = {
                                                    val isDone = item.parsedStatus == com.example.data.model.SlideCommentStatus.SELESAI
                                                    onToggleSlideCommentResolved(item.id, !isDone)
                                                }
                                            )
                                            if (idx < filteredSlideComments.lastIndex) {
                                                HorizontalDivider(
                                                    color = HairlineBorder.copy(alpha = 0.6f),
                                                    modifier = Modifier.padding(horizontal = 14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = HairlineBorder)

                            // Inline Pill Composer inside Card (matching mockup)
                            val isChatTab = discussionTab == DiscussionSectionTab.CHAT
                            val draft = if (isChatTab) chatDraft else slideCommentDraft
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SurfaceSubtle,
                                    border = BorderStroke(1.dp, HairlineBorderStrong),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (draft.isEmpty()) {
                                            Text(
                                                text = if (isChatTab) "Ketik pesan atau pertanyaan..." else "Tulis revisi slide #${currentIdx + 1}...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkTertiary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = draft,
                                            onValueChange = {
                                                if (isChatTab) chatDraft = it else slideCommentDraft = it
                                            },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = InkPrimary),
                                            cursorBrush = SolidColor(ObsidianBlack),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag(if (isChatTab) "room_chat_input" else "slide_comment_input")
                                        )
                                    }
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianBlack,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            if (isChatTab) {
                                                if (chatDraft.isNotBlank()) {
                                                    onSendChat(chatDraft.trim())
                                                    chatDraft = ""
                                                }
                                            } else {
                                                if (slideCommentDraft.isNotBlank()) {
                                                    onAddSlideComment(currentIdx + 1, slideCommentDraft.trim())
                                                    slideCommentDraft = ""
                                                }
                                            }
                                        }
                                        .testTag(if (isChatTab) "room_chat_send_button" else "slide_comment_send_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = if (isChatTab) "Kirim pesan" else "Kirim komentar slide",
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Subtle Footer Line matching mockup
            item(key = "room_footer") {
                Text(
                    text = "Ruang Kuliah ${BuildConfig.APP_DISPLAY_NAME} · ${if (room.isLive) "Kuliah Berlangsung" else "Sesi Berakhir"} · Kode ${room.roomCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 10.dp)
                )
            }
        }
    }

    if (showFullscreenSlide) {
        LiveSlideFullscreenDialog(
            deckTitle = room.activeDeckTitle,
            slides = slides,
            currentIdx = currentIdx,
            canControlSlides = canControlSlides,
            showNotes = showNotes,
            onToggleNotes = { showNotes = !showNotes },
            onPrevSlide = { if (currentIdx > 0) onChangeSlideIndex((currentIdx - 1).toLong()) },
            onNextSlide = { if (currentIdx < slides.lastIndex) onChangeSlideIndex((currentIdx + 1).toLong()) },
            onDismiss = { showFullscreenSlide = false }
        )
    }

    if (showParticipantsSheet) {
        LiveParticipantsSheetDialog(
            room = room,
            currentUserId = currentUserId,
            isHostOrAdmin = isHostOrAdmin,
            participants = participants,
            onModerateParticipant = onModerateParticipant,
            onAssignPresenter = onAssignPresenter,
            onToggleRoomLock = onToggleRoomLock,
            onRequestEndRoom = { showEndRoomDialog = true },
            onDismiss = { showParticipantsSheet = false }
        )
    }

    if (showEndRoomDialog) {
        AlertDialog(
            onDismissRequest = { showEndRoomDialog = false },
            containerColor = SurfacePureWhite,
            title = { Text("Akhiri Sesi Ruang Kuliah?") },
            text = {
                Text(
                    "Begitu dihentikan, ruang kuliah ini akan otomatis hilang dari daftar mahasiswa dan semua peserta langsung dikeluarkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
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
            containerColor = SurfacePureWhite,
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
                        Text("Belum ada deck presentasi tersimpan.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDeckSwitcher = false }, modifier = Modifier.height(48.dp)) {
                    Text("Tutup")
                }
            }
        )
    }
}

@Composable
private fun EmptyDiscussionState(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ChatBubbleOutline,
            contentDescription = null,
            tint = InkTertiary,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            textAlign = TextAlign.Center
        )
    }
}
