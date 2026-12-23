package com.aistudio.skripsiku.admin.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.aistudio.skripsiku.admin.data.WatchMessage
import com.aistudio.skripsiku.admin.data.WatchParticipant
import com.aistudio.skripsiku.admin.data.WatchRoomRecord
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.RoyalNavy
import com.aistudio.skripsiku.admin.ui.theme.TheaterBlue
import com.aistudio.skripsiku.admin.ui.theme.TheaterCard
import com.aistudio.skripsiku.admin.ui.theme.TheaterCardAlt
import com.aistudio.skripsiku.admin.ui.theme.TheaterGold
import com.aistudio.skripsiku.admin.ui.theme.TheaterGreen
import com.aistudio.skripsiku.admin.ui.theme.TheaterRed
import com.aistudio.skripsiku.admin.ui.theme.TheaterStroke
import com.aistudio.skripsiku.admin.ui.theme.TheaterText
import com.aistudio.skripsiku.admin.ui.theme.TheaterTextMuted
import com.aistudio.skripsiku.admin.watch.WatchWebRtcVideoView
import kotlinx.coroutines.delay
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.VideoTrack

@Composable
fun WatchRoomLobby(
    liveRooms: List<WatchRoomRecord>,
    isBusy: Boolean,
    onCreateRoom: (String, String) -> Unit,
    onJoinByCode: (String) -> Unit,
    onJoinRoom: (WatchRoomRecord) -> Unit
) {
    var titleInput by remember { mutableStateOf("Ruang Nonton Bareng") }
    var subtitleInput by remember { mutableStateOf("Belajar bersama, lebih seru!") }
    var joinCodeInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = IceCard
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CastConnected, contentDescription = null, tint = RoyalNavy)
                        Column {
                            Text("Buat Ruang Nonton Bareng & Bagi Layar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                            Text("Khusus Admin & Founder untuk nonton film bareng atau screen sharing real-time.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                    }
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Judul Ruang") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("watch_room_title_input")
                    )
                    OutlinedTextField(
                        value = subtitleInput,
                        onValueChange = { subtitleInput = it },
                        label = { Text("Subjudul") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onCreateRoom(titleInput, subtitleInput) },
                        enabled = !isBusy && titleInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_watch_room_button")
                    ) {
                        Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buat Ruang Baru", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PureCanvas,
                border = BorderStroke(1.dp, HairlineOutline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gabung dengan Kode Ruang", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = joinCodeInput,
                            onValueChange = { joinCodeInput = it.uppercase().take(16) },
                            label = { Text("Kode (mis. SK1234)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("join_watch_code_input")
                        )
                        Button(
                            onClick = { onJoinByCode(joinCodeInput) },
                            enabled = !isBusy && joinCodeInput.trim().length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp).testTag("join_watch_code_button")
                        ) {
                            Icon(Icons.Rounded.MeetingRoom, contentDescription = "Gabung")
                            Spacer(Modifier.width(4.dp))
                            Text("Gabung")
                        }
                    }
                }
            }
        }

        item {
            Text("Ruang Live Saat Ini (${liveRooms.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
        }

        if (liveRooms.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = IceCard
                ) {
                    Text(
                        text = "Belum ada ruang aktif. Buat ruang baru di atas untuk memulai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )
                }
            }
        } else {
            items(liveRooms, key = { it.id }) { room ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RoyalNavy,
                    modifier = Modifier.fillMaxWidth().clickable { onJoinRoom(room) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(TheaterRed))
                                Text(room.title, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("Host: ${room.hostName} • Kode: ${room.roomCode}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                        }
                        Button(
                            onClick = { onJoinRoom(room) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = RoyalNavy),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Masuk", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WatchParticipantsDialog(
    participants: List<WatchParticipant>,
    myUid: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TheaterCard,
        titleContentColor = TheaterText,
        textContentColor = TheaterText,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Group, contentDescription = null, tint = TheaterBlue)
                Text("Daftar Peserta (${participants.size})")
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(participants, key = { it.userId }) { p ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(TheaterCardAlt)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(TheaterBlue.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(p.displayName.take(1).uppercase(), color = TheaterText, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        if (p.userId == myUid) "${p.displayName} (Anda)" else p.displayName,
                                        color = TheaterText,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (p.hostFlag) {
                                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = "Host", tint = TheaterGold, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(
                                    buildString {
                                        append(if (p.hostFlag) "Host" else "Admin")
                                        if (p.screenSharing) append(" • Bagi Layar")
                                        append(if (p.micOn) " • Mic On" else " • Mic Off")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TheaterTextMuted
                                )
                            }
                        }
                        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(TheaterGreen))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = TheaterBlue) }
        }
    )
}

@Composable
fun WatchRoomMoreDialog(
    room: WatchRoomRecord,
    isHostOrFounder: Boolean,
    messages: List<WatchMessage>,
    onLoadRemoteVideo: (title: String, url: String) -> Unit,
    onPickLocalVideo: () -> Unit,
    onUpdateSettings: (title: String, subtitle: String, locked: Boolean) -> Unit,
    onSendMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var videoTitle by remember { mutableStateOf(room.videoTitle.ifBlank { "Pemutaran Film Bersama" }) }
    var videoUrl by remember { mutableStateOf(room.videoUrl) }
    var chatInput by remember { mutableStateOf("") }
    var editTitle by remember { mutableStateOf(room.title) }
    var editSubtitle by remember { mutableStateOf(room.subtitle) }
    var locked by remember { mutableStateOf(room.locked) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TheaterCard,
        titleContentColor = TheaterText,
        textContentColor = TheaterText,
        title = { Text("Media, Chat & Pengaturan") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Putar Video / Film Bersama", fontWeight = FontWeight.Bold, color = TheaterText)
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = videoTitle,
                        onValueChange = { videoTitle = it },
                        label = { Text("Judul Video") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = videoUrl,
                        onValueChange = { videoUrl = it },
                        label = { Text("URL Video (.mp4 / .m3u8)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("watch_video_url_input")
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (videoUrl.isNotBlank()) {
                                    onLoadRemoteVideo(videoTitle, videoUrl)
                                    onDismiss()
                                }
                            },
                            enabled = videoUrl.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = TheaterBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Putar URL")
                        }
                        OutlinedButton(
                            onClick = {
                                onPickLocalVideo()
                                onDismiss()
                            },
                            border = BorderStroke(1.dp, TheaterBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = TheaterBlue, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("File HP", color = TheaterBlue)
                        }
                    }
                    Text(
                        "Tip: Untuk memutar film dari file HP agar terlihat semua admin, pilih File HP lalu aktifkan Bagikan Layar.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TheaterTextMuted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                item { HorizontalDivider(color = TheaterStroke) }

                item {
                    Text("Obrolan Ruang (${messages.size})", fontWeight = FontWeight.Bold, color = TheaterText)
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TheaterCardAlt,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp, max = 140.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (messages.isEmpty()) {
                                Text("Belum ada pesan.", style = MaterialTheme.typography.bodySmall, color = TheaterTextMuted)
                            } else {
                                messages.takeLast(8).forEach { msg ->
                                    Text("${msg.senderName}: ${msg.text}", style = MaterialTheme.typography.bodySmall, color = TheaterText)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            label = { Text("Tulis pesan...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    onSendMessage(chatInput)
                                    chatInput = ""
                                }
                            }
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Kirim pesan", tint = TheaterBlue)
                        }
                    }
                }

                if (isHostOrFounder) {
                    item { HorizontalDivider(color = TheaterStroke) }
                    item {
                        Text("Pengaturan Ruang", fontWeight = FontWeight.Bold, color = TheaterText)
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(editTitle, { editTitle = it }, label = { Text("Judul Ruang") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(editSubtitle, { editSubtitle = it }, label = { Text("Subjudul") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = TheaterTextMuted, modifier = Modifier.size(16.dp))
                                Text("Kunci Ruang", color = TheaterText)
                            }
                            Switch(checked = locked, onCheckedChange = { locked = it })
                        }
                        Button(
                            onClick = {
                                onUpdateSettings(editTitle, editSubtitle, locked)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TheaterBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Simpan Pengaturan") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup", color = TheaterBlue) }
        }
    )
}

private tailrec fun Context.findWatchActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWatchActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun WatchFullscreenStage(
    activeVideoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context?,
    exoPlayer: ExoPlayer,
    hasVideoSource: Boolean,
    room: WatchRoomRecord,
    participantsCount: Int,
    defaultLandscape: Boolean,
    speakerMuted: Boolean,
    sliderFraction: Float,
    playerDurationMs: Long,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onSliderChange: (Float) -> Unit,
    onSeekCommit: () -> Unit,
    onToggleHd: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findWatchActivity() }

    var showHud by remember { mutableStateOf(true) }
    var fillScreen by remember { mutableStateOf(false) }
    var isLandscape by remember(room.id) { mutableStateOf(defaultLandscape) }

    BackHandler(enabled = true) {
        onDismiss()
    }

    LaunchedEffect(showHud) {
        if (showHud) {
            delay(4000L)
            showHud = false
        }
    }

    DisposableEffect(activity, view) {
        val window = activity?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        val prevCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && window != null) {
            window.attributes.layoutInDisplayCutoutMode
        } else 0

        if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
        controller?.apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val lp = window.attributes
                lp.layoutInDisplayCutoutMode = prevCutoutMode
                window.attributes = lp
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(activity, isLandscape) {
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { showHud = !showHud }
    ) {
        when {
            room.mediaMode == "SCREEN_SHARE" && activeVideoTrack != null && eglBaseContext != null -> {
                WatchWebRtcVideoView(
                    videoTrack = activeVideoTrack,
                    eglBaseContext = eglBaseContext,
                    scalingType = if (fillScreen) {
                        RendererCommon.ScalingType.SCALE_ASPECT_FILL
                    } else {
                        RendererCommon.ScalingType.SCALE_ASPECT_FIT
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            hasVideoSource -> {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            player = exoPlayer
                            resizeMode = if (fillScreen) {
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            } else {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        }
                    },
                    update = { pv ->
                        if (pv.player !== exoPlayer) pv.player = exoPlayer
                        val targetResize = if (fillScreen) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        if (pv.resizeMode != targetResize) {
                            pv.resizeMode = targetResize
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = TheaterBlue, modifier = Modifier.size(48.dp))
                    Text(
                        if (room.mediaMode == "SCREEN_SHARE") "Menghubungkan siaran layar ${room.presenterName}..."
                        else room.videoTitle.ifBlank { "Mode Layar Penuh Aktif" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "$participantsCount peserta • ${room.mediaMode}",
                        color = TheaterTextMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Top Overlay Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                            )
                        )
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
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
                        Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.55f)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.RemoveRedEye, contentDescription = "Penonton", tint = Color.White, modifier = Modifier.size(13.dp))
                                Text(participantsCount.toString(), fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = if (room.mediaMode == "SCREEN_SHARE") "Layar ${room.presenterName}" else room.title,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (fillScreen) TheaterBlue else Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { fillScreen = !fillScreen }
                                .testTag("fullscreen_scale_toggle_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "Ubah skala layar", tint = Color.White, modifier = Modifier.size(15.dp))
                                Text(
                                    if (fillScreen) "Isi Penuh" else "Utuh",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.6f)
                        ) {
                            IconButton(
                                onClick = { isLandscape = !isLandscape },
                                modifier = Modifier.testTag("fullscreen_rotate_button")
                            ) {
                                Icon(
                                    Icons.Rounded.ScreenRotation,
                                    contentDescription = if (isLandscape) "Putar ke Portrait" else "Putar ke Landscape",
                                    tint = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.6f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("fullscreen_exit_button")
                            ) {
                                Icon(Icons.Rounded.FullscreenExit, contentDescription = "Keluar layar penuh", tint = Color.White)
                            }
                        }
                    }
                }

                // Bottom Overlay Control Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f))
                            )
                        )
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (room.mediaMode != "SCREEN_SHARE") {
                        IconButton(onClick = onTogglePlayPause) {
                            Icon(
                                if (room.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (room.playing) "Jeda" else "Putar",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            if (speakerMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Suara",
                            tint = Color.White
                        )
                    }
                    if (room.mediaMode != "SCREEN_SHARE" && playerDurationMs > 0L) {
                        Slider(
                            value = sliderFraction,
                            onValueChange = onSliderChange,
                            onValueChangeFinished = onSeekCommit,
                            colors = SliderDefaults.colors(
                                thumbColor = TheaterBlue,
                                activeTrackColor = TheaterBlue,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Text(
                            text = if (room.mediaMode == "SCREEN_SHARE") "Siaran Layar Langsung • Ketuk layar untuk sembunyikan tombol"
                            else room.videoTitle.ifBlank { "Siap Memutar" },
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (room.hdEnabled) TheaterBlue.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (room.hdEnabled) TheaterBlue else Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onToggleHd)
                    ) {
                        Text(
                            "HD",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.FullscreenExit, contentDescription = "Perkecil layar", tint = Color.White)
                    }
                }
            }
        }
    }
}
