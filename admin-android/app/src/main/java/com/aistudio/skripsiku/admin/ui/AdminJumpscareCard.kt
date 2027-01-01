package com.aistudio.skripsiku.admin.ui

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.skripsiku.admin.data.AdminJumpscareMediaType
import com.aistudio.skripsiku.admin.data.AdminJumpscareStorageMode
import com.aistudio.skripsiku.admin.data.JumpscareConfig
import com.aistudio.skripsiku.admin.ui.theme.DangerCoral
import com.aistudio.skripsiku.admin.ui.theme.GoldMain
import com.aistudio.skripsiku.admin.ui.theme.HairlineOutline
import com.aistudio.skripsiku.admin.ui.theme.IceCard
import com.aistudio.skripsiku.admin.ui.theme.InkPrimary
import com.aistudio.skripsiku.admin.ui.theme.InkSecondary
import com.aistudio.skripsiku.admin.ui.theme.NeuInset
import com.aistudio.skripsiku.admin.ui.theme.OnCopperDark
import com.aistudio.skripsiku.admin.ui.theme.PureCanvas
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreen
import com.aistudio.skripsiku.admin.ui.theme.SuccessGreenSoft
import com.aistudio.skripsiku.admin.ui.theme.WarningAmber

@Composable
fun AdminJumpscareCard(
    config: JumpscareConfig,
    isUploading: Boolean,
    uploadProgress: Float,
    uploadStatusText: String,
    isTriggering: Boolean,
    onUploadMedia: (uri: Uri, isVideo: Boolean, caption: String, durationSeconds: Int, playSound: Boolean, enableShake: Boolean) -> Unit,
    onTriggerNow: (caption: String, durationSeconds: Int, playSound: Boolean, enableShake: Boolean) -> Unit,
    onStopActive: () -> Unit,
    onDeleteMedia: () -> Unit,
    onPreviewLocal: (JumpscareConfig) -> Unit
) {
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedIsVideo by remember { mutableStateOf(true) }
    var captionDraft by remember(config.caption) { mutableStateOf(config.caption) }
    var durationDraft by remember(config.durationSeconds) { mutableIntStateOf(config.durationSeconds.coerceIn(1, 30)) }
    var playSoundDraft by remember(config.playSound) { mutableStateOf(config.playSound) }
    var enableShakeDraft by remember(config.enableShake) { mutableStateOf(config.enableShake) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedIsVideo = true
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedIsVideo = false
        }
    }

    val inlinePreviewBitmap = remember(config.mediaBase64, config.mediaVersion) {
        if (config.storageMode == AdminJumpscareStorageMode.INLINE && config.mediaBase64.isNotBlank()) {
            runCatching {
                val bytes = Base64.decode(config.mediaBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } else null
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldMain,
        unfocusedBorderColor = HairlineOutline,
        focusedLabelColor = GoldMain,
        unfocusedLabelColor = InkSecondary,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
        cursorColor = GoldMain
    )

    FrostCard(containerColor = IceCard, border = null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(DangerCoral.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = DangerCoral,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "Jumpscare Admin",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkPrimary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Khusus Founder",
                                tint = GoldMain,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = "Khusus aplikasi KALAM Admin (tidak muncul di aplikasi pengguna). Hanya Founder yang bisa upload video & memicu.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (config.active) DangerCoral.copy(alpha = 0.16f) else WarningAmber.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (config.active) "AKTIF" else "Siaga",
                        color = if (config.active) DangerCoral else WarningAmber,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Pratinjau media baru dipilih atau media yang tersimpan di cloud
            Surface(
                color = NeuInset,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, HairlineOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                when {
                    pickedUri != null -> {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (pickedIsVideo) "Video baru dipilih (belum diupload)" else "Foto baru dipilih (belum diupload)",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarningAmber,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!pickedIsVideo) {
                                AsyncImage(
                                    model = pickedUri,
                                    contentDescription = "Pratinjau foto jumpscare admin",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF14181F))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White)
                                    Text(
                                        text = "Video siap diupload — ketuk Simpan & Upload Media di bawah",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    config.hasMedia -> {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${config.mediaType.label} tersimpan · ${formatAdminMediaSize(config.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "Picu #${config.triggerNonce}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                            if (config.mediaType == AdminJumpscareMediaType.IMAGE) {
                                when {
                                    config.storageMode == AdminJumpscareStorageMode.URL && config.mediaUrl.isNotBlank() -> {
                                        AsyncImage(
                                            model = config.mediaUrl,
                                            contentDescription = "Foto jumpscare admin aktif",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }

                                    inlinePreviewBitmap != null -> {
                                        Image(
                                            bitmap = inlinePreviewBitmap.asImageBitmap(),
                                            contentDescription = "Foto jumpscare admin aktif",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF14181F))
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = config.fileName.ifBlank { "Video Jumpscare Admin" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Sumber: ${config.storageMode.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            }
                            if (config.active) {
                                Surface(
                                    color = SuccessGreenSoft,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Sedang aktif untuk akun admin lain (Picu #${config.triggerNonce}). Tekan Hentikan jika sudah selesai.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(28.dp))
                                Text(
                                    text = "Belum ada video atau foto jumpscare admin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Pemilih media tanpa izin (Android Photo Picker)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    enabled = !isUploading,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldMain, contentColor = OnCopperDark),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_jumpscare_pick_video_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pilih Video", maxLines = 1, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isUploading,
                    border = BorderStroke(1.dp, HairlineOutline),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_jumpscare_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pilih Foto", maxLines = 1)
                }
            }

            OutlinedTextField(
                value = captionDraft,
                onValueChange = { if (it.length <= 160) captionDraft = it },
                label = { Text("Teks / pesan jumpscare (opsional)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_jumpscare_caption_input")
            )

            Text("Durasi tampil", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 5, 8, 12).forEach { sec ->
                    FilterChip(
                        selected = durationDraft == sec,
                        onClick = { durationDraft = sec },
                        label = { Text("$sec dtk") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldMain,
                            selectedLabelColor = OnCopperDark,
                            containerColor = NeuInset,
                            labelColor = InkPrimary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_jumpscare_duration_${sec}s")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Putar suara / audio video", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                Switch(
                    checked = playSoundDraft,
                    onCheckedChange = { playSoundDraft = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = GoldMain),
                    modifier = Modifier.testTag("admin_jumpscare_sound_switch")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Efek getar & guncang layar", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
                Switch(
                    checked = enableShakeDraft,
                    onCheckedChange = { enableShakeDraft = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = GoldMain),
                    modifier = Modifier.testTag("admin_jumpscare_shake_switch")
                )
            }

            if (isUploading) {
                LinearProgressIndicator(
                    progress = { uploadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = GoldMain,
                    trackColor = HairlineOutline
                )
                if (uploadStatusText.isNotBlank()) {
                    Text(uploadStatusText, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                }
            }

            if (pickedUri != null) {
                Button(
                    onClick = {
                        val uri = pickedUri ?: return@Button
                        onUploadMedia(uri, pickedIsVideo, captionDraft, durationDraft, playSoundDraft, enableShakeDraft)
                        pickedUri = null
                    },
                    enabled = !isUploading,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldMain, contentColor = OnCopperDark),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_jumpscare_upload_button")
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Simpan & Upload Media", fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = {
                    onTriggerNow(captionDraft, durationDraft, playSoundDraft, enableShakeDraft)
                },
                enabled = config.hasMedia && !isUploading && !isTriggering,
                colors = ButtonDefaults.buttonColors(containerColor = DangerCoral, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_jumpscare_trigger_button")
            ) {
                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isTriggering) "Mengirim Jumpscare Admin…" else "PICU JUMPSCARE ADMIN",
                    fontWeight = FontWeight.Bold
                )
            }

            if (config.hasMedia) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onPreviewLocal(
                                config.copy(
                                    caption = captionDraft,
                                    durationSeconds = durationDraft,
                                    playSound = playSoundDraft,
                                    enableShake = enableShakeDraft
                                )
                            )
                        },
                        enabled = !isUploading,
                        border = BorderStroke(1.dp, HairlineOutline),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_jumpscare_preview_button")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Uji Coba", maxLines = 1)
                    }

                    if (config.active) {
                        OutlinedButton(
                            onClick = onStopActive,
                            enabled = !isUploading,
                            border = BorderStroke(1.dp, WarningAmber),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_jumpscare_stop_button")
                        ) {
                            Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hentikan", maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = !isUploading,
                            border = BorderStroke(1.dp, DangerCoral.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerCoral),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_jumpscare_delete_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hapus", maxLines = 1)
                        }
                    }
                }
                if (config.active) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .align(Alignment.End)
                            .height(48.dp)
                            .testTag("admin_jumpscare_delete_active_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DangerCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus Media", color = DangerCoral)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = PureCanvas,
            title = { Text("Hapus Media Jumpscare Admin?", color = InkPrimary) },
            text = { Text("Video atau foto jumpscare khusus admin akan dihapus dari Cloud dan dinonaktifkan.", color = InkSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteMedia()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCoral, contentColor = Color.White),
                    modifier = Modifier.testTag("admin_jumpscare_confirm_delete_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal", color = InkPrimary)
                }
            }
        )
    }
}

private fun formatAdminMediaSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) "${kb.toInt()} KB" else String.format("%.1f MB", kb / 1024.0)
}
