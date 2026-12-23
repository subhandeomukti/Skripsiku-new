package com.aistudio.skripsiku.admin.ui

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.aistudio.skripsiku.admin.R
import com.aistudio.skripsiku.admin.data.AdminAuthState
import com.aistudio.skripsiku.admin.data.WatchParticipant
import com.aistudio.skripsiku.admin.data.WatchRoomRecord
import com.aistudio.skripsiku.admin.ui.theme.TheaterBg
import com.aistudio.skripsiku.admin.ui.theme.TheaterBlue
import com.aistudio.skripsiku.admin.ui.theme.TheaterCard
import com.aistudio.skripsiku.admin.ui.theme.TheaterCardAlt
import com.aistudio.skripsiku.admin.ui.theme.TheaterGold
import com.aistudio.skripsiku.admin.ui.theme.TheaterGreen
import com.aistudio.skripsiku.admin.ui.theme.TheaterRed
import com.aistudio.skripsiku.admin.ui.theme.TheaterStage
import com.aistudio.skripsiku.admin.ui.theme.TheaterStroke
import com.aistudio.skripsiku.admin.ui.theme.TheaterText
import com.aistudio.skripsiku.admin.ui.theme.TheaterTextMuted
import com.aistudio.skripsiku.admin.watch.ScreenShareForegroundService
import com.aistudio.skripsiku.admin.watch.WatchRtcManager
import com.aistudio.skripsiku.admin.watch.WatchWebRtcVideoView
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun WatchPartyTab(
    ui: AdminDashboardUiState,
    auth: AdminAuthState.Authorized,
    viewModel: AdminViewModel,
    isFullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit
) {
    val activeRoom = ui.activeWatchRoom
    if (activeRoom == null) {
        WatchRoomLobby(
            liveRooms = ui.liveWatchRooms,
            isBusy = ui.isBusy,
            onCreateRoom = viewModel::createWatchRoom,
            onJoinByCode = viewModel::joinWatchRoomByCode,
            onJoinRoom = viewModel::joinWatchRoom
        )
        return
    }

    WatchRoomStage(
        room = activeRoom,
        ui = ui,
        auth = auth,
        viewModel = viewModel,
        isFullscreen = isFullscreen,
        onFullscreenChange = onFullscreenChange
    )
}

@Composable
private fun WatchRoomStage(
    room: WatchRoomRecord,
    ui: AdminDashboardUiState,
    auth: AdminAuthState.Authorized,
    viewModel: AdminViewModel,
    isFullscreen: Boolean,
    onFullscreenChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var localVideoUri by remember(room.id) { mutableStateOf<Uri?>(null) }
    var micOn by remember(room.id) { mutableStateOf(false) }
    var speakerMuted by remember(room.id) { mutableStateOf(false) }
    var sharedVideoIsLandscape by remember(room.id) { mutableStateOf(false) }
    var showParticipantsDialog by remember { mutableStateOf(false) }
    var showMoreDialog by remember { mutableStateOf(false) }
    var sliderFraction by remember { mutableFloatStateOf(0f) }
    var playerDurationMs by remember { mutableLongStateOf(0L) }

    val exoPlayer = remember(room.id) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    val rtcManager = remember(room.id, auth.uid) {
        WatchRtcManager(
            context = context,
            myUid = auth.uid,
            onSendSignal = viewModel::sendWatchRtcSignal,
            onConsumeSignal = viewModel::consumeWatchRtcSignal,
            onScreenShareStoppedUnexpectedly = {
                ScreenShareForegroundService.stop(context)
                viewModel.setWatchScreenSharing(false)
            }
        )
    }

    val localScreenTrack by rtcManager.localScreenTrack.collectAsStateWithLifecycle()
    val remoteVideoTracks by rtcManager.remoteVideoTracks.collectAsStateWithLifecycle()
    val isSharingScreen by rtcManager.isSharingScreen.collectAsStateWithLifecycle()

    DisposableEffect(room.id) {
        onDispose {
            ScreenShareForegroundService.stop(context)
            exoPlayer.release()
            rtcManager.dispose()
        }
    }

    LaunchedEffect(ui.watchParticipants) {
        rtcManager.syncParticipants(ui.watchParticipants.map { it.userId })
    }

    LaunchedEffect(ui.incomingWatchSignals) {
        if (ui.incomingWatchSignals.isNotEmpty()) {
            rtcManager.handleIncomingSignals(ui.incomingWatchSignals)
        }
    }

    LaunchedEffect(room.hdEnabled) {
        rtcManager.updateQuality(room.hdEnabled)
    }

    LaunchedEffect(room.videoUrl, localVideoUri, room.mediaMode) {
        val targetUri = localVideoUri?.toString() ?: room.videoUrl.takeIf { it.isNotBlank() }
        if (room.mediaMode != "SCREEN_SHARE" && !targetUri.isNullOrBlank()) {
            val currentUri = exoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
            if (currentUri != targetUri) {
                exoPlayer.setMediaItem(MediaItem.fromUri(targetUri))
                exoPlayer.prepare()
            }
            if (room.positionMs > 0L && kotlin.math.abs(exoPlayer.currentPosition - room.positionMs) > 2500L) {
                exoPlayer.seekTo(room.positionMs)
            }
            exoPlayer.playWhenReady = room.playing
        } else if (room.mediaMode == "SCREEN_SHARE") {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(room.playing, room.positionMs, speakerMuted) {
        exoPlayer.volume = if (speakerMuted) 0f else 1f
        if (room.mediaMode == "VIDEO" || localVideoUri != null) {
            if (exoPlayer.playWhenReady != room.playing) {
                exoPlayer.playWhenReady = room.playing
            }
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            val dur = exoPlayer.duration.takeIf { it > 0L } ?: 0L
            playerDurationMs = dur
            if (dur > 0L) {
                sliderFraction = (exoPlayer.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            }
            delay(500L)
        }
    }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val data = res.data
        if (res.resultCode == Activity.RESULT_OK && data != null) {
            scope.launch {
                ScreenShareForegroundService.start(context)
                val ready = withTimeoutOrNull(2500L) {
                    ScreenShareForegroundService.isForegroundReady.first { it }
                } ?: false
                if (ready) {
                    rtcManager.startScreenShare(data, room.hdEnabled)
                    viewModel.setWatchScreenSharing(true)
                    viewModel.showStatus("Berbagi layar dimulai untuk seluruh peserta.")
                } else {
                    ScreenShareForegroundService.stop(context)
                    viewModel.showStatus("Gagal mengaktifkan layanan latar berbagi layar.")
                }
            }
        } else {
            viewModel.showStatus("Izin berbagi layar dibatalkan.")
        }
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm != null) {
            screenCaptureLauncher.launch(mpm.createScreenCaptureIntent())
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micOn = true
            rtcManager.updateMicState(micOn = true, micGranted = true)
            viewModel.setWatchMicState(true)
        } else {
            viewModel.showStatus("Izin mikrofon diperlukan untuk berbicara di ruang.")
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localVideoUri = uri
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
            viewModel.updateWatchPlayback(
                mediaMode = "VIDEO",
                videoTitle = "Video Perangkat Host",
                videoUrl = room.videoUrl,
                playing = true,
                positionMs = 0L,
                hdEnabled = room.hdEnabled
            )
            viewModel.showStatus("Video lokal diputar! Tekan Bagikan Layar agar semua peserta ikut menonton.")
        }
    }

    val startOrStopScreenShare: () -> Unit = {
        if (isSharingScreen) {
            rtcManager.stopScreenShare()
            ScreenShareForegroundService.stop(context)
            viewModel.setWatchScreenSharing(false)
        } else {
            val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
            if (mpm != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    screenCaptureLauncher.launch(mpm.createScreenCaptureIntent())
                }
            } else {
                viewModel.showStatus("Perangkat tidak mendukung MediaProjection.")
            }
        }
    }

    val toggleMic: () -> Unit = {
        if (micOn) {
            micOn = false
            rtcManager.updateMicState(micOn = false, micGranted = true)
            viewModel.setWatchMicState(false)
        } else {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                micOn = true
                rtcManager.updateMicState(micOn = true, micGranted = true)
                viewModel.setWatchMicState(true)
            } else {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val activeScreenTrack = localScreenTrack
        ?: remoteVideoTracks[room.presenterUid]
        ?: remoteVideoTracks.values.firstOrNull()

    val isHostOrFounder = room.hostUid == auth.uid || auth.isFounder
    val hasVideoSource = (room.mediaMode == "VIDEO" && room.videoUrl.isNotBlank()) || localVideoUri != null

    val togglePlayPause: () -> Unit = {
        val nextPlay = !room.playing
        exoPlayer.playWhenReady = nextPlay
        viewModel.updateWatchPlayback(
            mediaMode = if (localVideoUri != null || room.videoUrl.isNotBlank()) "VIDEO" else room.mediaMode,
            videoTitle = room.videoTitle,
            videoUrl = room.videoUrl,
            playing = nextPlay,
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
            hdEnabled = room.hdEnabled
        )
    }

    val toggleMute: () -> Unit = {
        speakerMuted = !speakerMuted
        exoPlayer.volume = if (speakerMuted) 0f else 1f
    }

    val commitSeek: () -> Unit = {
        val targetMs = (sliderFraction * playerDurationMs).toLong().coerceAtLeast(0L)
        if (playerDurationMs > 0L) {
            exoPlayer.seekTo(targetMs)
            viewModel.updateWatchPlayback(
                mediaMode = room.mediaMode,
                videoTitle = room.videoTitle,
                videoUrl = room.videoUrl,
                playing = room.playing,
                positionMs = targetMs,
                hdEnabled = room.hdEnabled
            )
        }
    }

    val toggleHd: () -> Unit = {
        viewModel.updateWatchPlayback(
            mediaMode = room.mediaMode,
            videoTitle = room.videoTitle,
            videoUrl = room.videoUrl,
            playing = room.playing,
            positionMs = room.positionMs,
            hdEnabled = !room.hdEnabled
        )
    }

    if (isFullscreen) {
        WatchFullscreenStage(
            activeVideoTrack = activeScreenTrack,
            eglBaseContext = rtcManager.eglBaseContext,
            exoPlayer = exoPlayer,
            hasVideoSource = hasVideoSource,
            room = room,
            participantsCount = ui.watchParticipants.size,
            defaultLandscape = if (room.mediaMode == "SCREEN_SHARE") sharedVideoIsLandscape else true,
            speakerMuted = speakerMuted,
            sliderFraction = sliderFraction,
            playerDurationMs = playerDurationMs,
            onTogglePlayPause = togglePlayPause,
            onToggleMute = toggleMute,
            onSliderChange = { sliderFraction = it },
            onSeekCommit = commitSeek,
            onToggleHd = toggleHd,
            onDismiss = { onFullscreenChange(false) }
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(TheaterBg),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header matching Image 3
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.admin_brand_logo),
                        contentDescription = "SkripsiKu Admin Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Box(modifier = Modifier.width(1.dp).height(26.dp).background(TheaterStroke))
                    Column {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) { append("Skripsi") }
                                withStyle(SpanStyle(color = TheaterBlue, fontWeight = FontWeight.ExtraBold)) { append("Ku") }
                            },
                            fontSize = 18.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Live Watch", style = MaterialTheme.typography.labelSmall, color = TheaterTextMuted)
                            Box(
                                modifier = Modifier.size(16.dp).clip(CircleShape).background(TheaterBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(
                            onClick = { showMoreDialog = true },
                            modifier = Modifier.testTag("watch_notifications_button")
                        ) {
                            Icon(Icons.Rounded.Notifications, contentDescription = "Notifikasi & Obrolan", tint = TheaterText)
                        }
                        if (ui.watchMessages.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-6).dp, y = 6.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(TheaterRed),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    ui.watchMessages.size.coerceAtMost(99).toString(),
                                    fontSize = 9.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TheaterCardAlt,
                        border = BorderStroke(1.dp, TheaterStroke)
                    ) {
                        IconButton(
                            onClick = {
                                ScreenShareForegroundService.stop(context)
                                viewModel.leaveWatchRoom(closeRoomIfHost = isHostOrFounder)
                            },
                            modifier = Modifier.testTag("watch_top_exit_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = "Keluar ruang", tint = TheaterText)
                        }
                    }
                }
            }
        }

        // 2. Room Title Banner Card (Image 3)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TheaterCard,
                border = BorderStroke(1.dp, TheaterStroke)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CastConnected, contentDescription = null, tint = TheaterBlue, modifier = Modifier.size(28.dp))
                        Column {
                            Text(room.title, fontWeight = FontWeight.Bold, color = TheaterText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(room.subtitle, style = MaterialTheme.typography.bodySmall, color = TheaterTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0D2E2A),
                        border = BorderStroke(1.dp, TheaterGreen.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(TheaterGreen))
                            Text("Online • ${ui.watchParticipants.size}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TheaterGreen)
                            Icon(Icons.Rounded.Group, contentDescription = null, tint = TheaterGreen, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }
        }

        // 3. 16:9 Theater Player Stage + Controls Strip (Image 3)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF17274D), TheaterStage))
                        )
                ) {
                    when {
                        room.mediaMode == "SCREEN_SHARE" && activeScreenTrack != null -> {
                            WatchWebRtcVideoView(
                                videoTrack = activeScreenTrack,
                                eglBaseContext = rtcManager.eglBaseContext,
                                onFrameDimensionsChanged = { w, h -> sharedVideoIsLandscape = w > h },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        hasVideoSource -> {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        useController = false
                                        player = exoPlayer
                                    }
                                },
                                update = { pv ->
                                    if (pv.player !== exoPlayer) pv.player = exoPlayer
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center).padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Cast, contentDescription = null, tint = TheaterBlue, modifier = Modifier.size(40.dp))
                                Text(
                                    if (room.mediaMode == "SCREEN_SHARE") "Menghubungkan siaran layar ${room.presenterName}..."
                                    else "Siap Nonton Bareng atau Bagi Layar",
                                    color = TheaterText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "Tekan 'Bagikan Layar' atau buka 'Lainnya' untuk memutar video URL / file HP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TheaterTextMuted
                                )
                            }
                        }
                    }

                    // Top-left LIVE & Eye counter badges
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(8.dp), color = TheaterRed) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color.White))
                                Text("LIVE", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.65f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.RemoveRedEye, contentDescription = "Penonton", tint = Color.White, modifier = Modifier.size(13.dp))
                                Text(ui.watchParticipants.size.toString(), fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Top-right Fullscreen icon with high-contrast pill
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.6f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        IconButton(
                            onClick = { onFullscreenChange(true) },
                            modifier = Modifier.testTag("watch_fullscreen_button")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Layar penuh", tint = Color.White)
                        }
                    }
                }

                // Player Control Strip right below video (Image 3)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TheaterCard,
                    border = BorderStroke(1.dp, TheaterStroke)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = togglePlayPause,
                            modifier = Modifier.testTag("watch_play_pause_button")
                        ) {
                            Icon(
                                if (room.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (room.playing) "Jeda" else "Putar",
                                tint = TheaterText
                            )
                        }
                        IconButton(onClick = toggleMute) {
                            Icon(
                                if (speakerMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Suara",
                                tint = TheaterText
                            )
                        }
                        Slider(
                            value = sliderFraction,
                            onValueChange = { sliderFraction = it },
                            onValueChangeFinished = commitSeek,
                            colors = SliderDefaults.colors(
                                thumbColor = TheaterBlue,
                                activeTrackColor = TheaterBlue,
                                inactiveTrackColor = TheaterStroke
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (room.hdEnabled) TheaterBlue.copy(alpha = 0.25f) else TheaterCardAlt,
                            border = BorderStroke(1.dp, if (room.hdEnabled) TheaterBlue else TheaterStroke),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = toggleHd)
                        ) {
                            Text(
                                "HD",
                                color = if (room.hdEnabled) Color.White else TheaterTextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = { onFullscreenChange(true) },
                            modifier = Modifier.testTag("watch_controls_fullscreen_button")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "Layar penuh", tint = TheaterText)
                        }
                    }
                }
            }
        }

        // 4. Kode Ruang & Tautan Undangan Card (Image 3)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TheaterCard,
                border = BorderStroke(1.dp, TheaterStroke)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = TheaterBlue, modifier = Modifier.size(20.dp))
                        Column {
                            Text("Kode Ruang", fontSize = 11.sp, color = TheaterTextMuted)
                            Text(room.roomCode, fontWeight = FontWeight.ExtraBold, color = TheaterText)
                        }
                    }
                    Box(modifier = Modifier.width(1.dp).height(30.dp).background(TheaterStroke))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = TheaterTextMuted, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Tautan Undangan", fontSize = 11.sp, color = TheaterTextMuted)
                            Text(room.inviteUrl, fontSize = 12.sp, color = TheaterText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = TheaterCardAlt) {
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Undangan Nobar", "Kode: ${room.roomCode} | ${room.inviteUrl}"))
                                viewModel.showStatus("Kode & tautan undangan disalin!")
                            },
                            modifier = Modifier.testTag("copy_watch_invite_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin undangan", tint = TheaterText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // 5. 4 Action Tiles Row (Image 3)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WatchActionTile(
                    icon = if (isSharingScreen) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                    label = if (isSharingScreen) "Hentikan\nLayar" else "Bagikan\nLayar",
                    bgColor = if (isSharingScreen) TheaterRed else TheaterBlue,
                    iconTint = Color.White,
                    onClick = startOrStopScreenShare,
                    modifier = Modifier.weight(1f).testTag("watch_share_screen_button")
                )
                WatchActionTile(
                    icon = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                    label = if (micOn) "Mic\n(On)" else "Mic\n(Off)",
                    bgColor = if (micOn) Color(0xFF154E3E) else TheaterCardAlt,
                    iconTint = if (micOn) TheaterGreen else TheaterRed,
                    onClick = toggleMic,
                    modifier = Modifier.weight(1f).testTag("watch_mic_button")
                )
                WatchActionTile(
                    icon = Icons.Rounded.Group,
                    label = "Peserta\n(${ui.watchParticipants.size})",
                    bgColor = TheaterCardAlt,
                    iconTint = Color(0xFFC5D5F5),
                    onClick = { showParticipantsDialog = true },
                    modifier = Modifier.weight(1f).testTag("watch_participants_button")
                )
                WatchActionTile(
                    icon = Icons.Rounded.MoreHoriz,
                    label = "Lainnya\n",
                    bgColor = TheaterCardAlt,
                    iconTint = Color(0xFFC5D5F5),
                    onClick = { showMoreDialog = true },
                    modifier = Modifier.weight(1f).testTag("watch_more_button")
                )
            }
        }

        // 6. Daftar Peserta Card (Image 3)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TheaterCard,
                border = BorderStroke(1.dp, TheaterStroke)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Group, contentDescription = null, tint = Color(0xFFC5D5F5), modifier = Modifier.size(20.dp))
                            Text("Daftar Peserta (${ui.watchParticipants.size})", fontWeight = FontWeight.Bold, color = TheaterText)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = TheaterCardAlt,
                            border = BorderStroke(1.dp, TheaterStroke),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { showParticipantsDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Lihat Semua", fontSize = 11.sp, color = TheaterBlue, fontWeight = FontWeight.SemiBold)
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = TheaterBlue, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    val previewList = ui.watchParticipants.take(4)
                    val overflow = (ui.watchParticipants.size - previewList.size).coerceAtLeast(0)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        previewList.forEach { p ->
                            ParticipantAvatarItem(p = p, isMe = p.userId == auth.uid, modifier = Modifier.weight(1f))
                        }
                        if (overflow > 0) {
                            Column(
                                modifier = Modifier.weight(1f).clickable { showParticipantsDialog = true },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp).clip(CircleShape).background(TheaterCardAlt),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+$overflow", color = TheaterText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Keluar dari Ruang CTA (Image 3)
        item {
            Button(
                onClick = {
                    ScreenShareForegroundService.stop(context)
                    viewModel.leaveWatchRoom(closeRoomIfHost = isHostOrFounder)
                },
                colors = ButtonDefaults.buttonColors(containerColor = TheaterRed),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("leave_watch_room_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ExitToApp, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isHostOrFounder) "Keluar & Tutup Ruang" else "Keluar dari Ruang",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
            }
        }
    }

    if (showParticipantsDialog) {
        WatchParticipantsDialog(
            participants = ui.watchParticipants,
            myUid = auth.uid,
            onDismiss = { showParticipantsDialog = false }
        )
    }

    if (showMoreDialog) {
        WatchRoomMoreDialog(
            room = room,
            isHostOrFounder = isHostOrFounder,
            messages = ui.watchMessages,
            onLoadRemoteVideo = { vTitle, vUrl ->
                localVideoUri = null
                viewModel.updateWatchPlayback(
                    mediaMode = "VIDEO",
                    videoTitle = vTitle,
                    videoUrl = vUrl,
                    playing = true,
                    positionMs = 0L,
                    hdEnabled = room.hdEnabled
                )
            },
            onPickLocalVideo = {
                pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onUpdateSettings = viewModel::updateRoomSettings,
            onSendMessage = viewModel::sendWatchMessage,
            onDismiss = { showMoreDialog = false }
        )
    }
}

@Composable
private fun WatchActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    bgColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, if (bgColor == TheaterBlue || bgColor == TheaterRed) Color.Transparent else TheaterStroke),
        modifier = modifier
            .height(82.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun ParticipantAvatarItem(
    p: WatchParticipant,
    isMe: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(50.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(if (p.hostFlag) TheaterBlue.copy(alpha = 0.35f) else TheaterCardAlt),
                contentAlignment = Alignment.Center
            ) {
                Text(p.displayName.take(2).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
            }
            if (p.hostFlag) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(TheaterGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Host", tint = Color.Black, modifier = Modifier.size(12.dp))
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(TheaterGreen)
                )
            }
        }
        if (p.hostFlag) {
            Surface(shape = RoundedCornerShape(50), color = TheaterBlue) {
                Text("Host", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
            }
        }
        Text(
            text = if (isMe) "Anda" else p.displayName,
            fontSize = 11.sp,
            color = TheaterText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
