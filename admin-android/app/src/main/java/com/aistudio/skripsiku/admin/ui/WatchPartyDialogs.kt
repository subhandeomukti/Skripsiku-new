package com.aistudio.skripsiku.admin.ui

import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.skripsiku.admin.data.WatchMessage
import com.aistudio.skripsiku.admin.data.WatchParticipant
import com.aistudio.skripsiku.admin.data.WatchRoomRecord
import com.aistudio.skripsiku.admin.ui.theme.TheaterBg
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
import org.webrtc.EglBase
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
            .background(TheaterBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TheaterCard,
                border = BorderStroke(1.dp, TheaterStroke)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.CastConnected, contentDescription = null, tint = TheaterBlue)
                        Column {
                            Text("Buat Ruang Nonton Bareng & Bagi Layar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TheaterText)
                            Text("Khusus Admin & Founder untuk nonton film bareng atau screen sharing real-time.", style = MaterialTheme.typography.bodySmall, color = TheaterTextMuted)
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
                        colors = ButtonDefaults.buttonColors(containerColor = TheaterBlue),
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
                color = TheaterCard,
                border = BorderStroke(1.dp, TheaterStroke)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Gabung dengan Kode Ruang", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TheaterText)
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
                            colors = ButtonDefaults.buttonColors(containerColor = TheaterBlue),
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
            Text("Ruang Live Saat Ini (${liveRooms.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TheaterText)
        }

        if (liveRooms.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TheaterCard,
                    border = BorderStroke(1.dp, TheaterStroke)
                ) {
                    Text(
                        text = "Belum ada ruang aktif. Buat ruang baru di atas untuk memulai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TheaterTextMuted,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )
                }
            }
        } else {
            items(liveRooms, key = { it.id }) { room ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TheaterCard,
                    border = BorderStroke(1.dp, TheaterStroke),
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
                                Text(room.title, fontWeight = FontWeight.Bold, color = TheaterText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("Host: ${room.hostName} • Kode: ${room.roomCode}", style = MaterialTheme.typography.bodySmall, color = TheaterTextMuted)
                        }
                        Button(
                            onClick = { onJoinRoom(room) },
                            colors = ButtonDefaults.buttonColors(containerColor = TheaterBlue),
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Masuk")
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

@Composable
fun WatchFullscreenDialog(
    activeVideoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context?,
    room: WatchRoomRecord,
    participantsCount: Int,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (activeVideoTrack != null && eglBaseContext != null) {
                WatchWebRtcVideoView(
                    videoTrack = activeVideoTrack,
                    eglBaseContext = eglBaseContext,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, tint = TheaterBlue, modifier = Modifier.size(48.dp))
                    Text(
                        room.videoTitle.ifBlank { "Mode Layar Penuh Aktif" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text("$participantsCount peserta • ${room.mediaMode}", color = TheaterTextMuted, style = MaterialTheme.typography.bodySmall)
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Tutup layar penuh", tint = Color.White)
            }
        }
    }
}
