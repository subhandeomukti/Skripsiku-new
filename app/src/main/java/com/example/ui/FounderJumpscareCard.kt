package com.example.ui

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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.firebase.JumpscareConfig
import com.example.data.firebase.JumpscareMediaType
import com.example.data.firebase.JumpscareStorageMode
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralInk
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.SurfaceSubtle

@Composable
fun FounderJumpscareCard(
    config: JumpscareConfig?,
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
    var pickedIsVideo by remember { mutableStateOf(false) }
    var captionDraft by remember(config?.caption) { mutableStateOf(config?.caption.orEmpty()) }
    var durationDraft by remember(config?.durationSeconds) { mutableIntStateOf(config?.durationSeconds ?: 5) }
    var playSoundDraft by remember(config?.playSound) { mutableStateOf(config?.playSound ?: true) }
    var enableShakeDraft by remember(config?.enableShake) { mutableStateOf(config?.enableShake ?: true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedIsVideo = false
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedIsVideo = true
        }
    }

    val inlinePreviewBitmap = remember(config?.mediaBase64, config?.mediaVersion) {
        if (config?.storageMode == JumpscareStorageMode.INLINE && !config.mediaBase64.isNullOrBlank()) {
            runCatching {
                val bytes = Base64.decode(config.mediaBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } else null
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ObsidianBlack,
        unfocusedBorderColor = HairlineBorderStrong,
        focusedLabelColor = ObsidianBlack,
        unfocusedLabelColor = InkSecondary,
        focusedTextColor = InkPrimary,
        unfocusedTextColor = InkPrimary,
        cursorColor = ObsidianBlack
    )

    GlassDarkCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CoralAlert.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = CoralAlert,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Jumpscare Global",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkPrimary
                        )
                        Image(
                            painter = painterResource(R.drawable.ic_founder_crown),
                            contentDescription = "Khusus Founder",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "Upload foto/video lalu picu ke seluruh pengguna lain secara real-time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }
            if (config?.active == true) {
                StatusPill(
                    text = "AKTIF",
                    containerColor = CoralAlert.copy(alpha = 0.14f),
                    contentColor = CoralInk
                )
            } else {
                StatusPill(
                    text = "Siaga",
                    containerColor = AmberSoft,
                    contentColor = AmberGold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Preview media terpilih atau media yang tersimpan di cloud
        Surface(
            color = SurfaceSubtle,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, HairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            when {
                pickedUri != null -> {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (pickedIsVideo) "Video baru dipilih (belum diupload)" else "Foto baru dipilih (belum diupload)",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberGold,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!pickedIsVideo) {
                            AsyncImage(
                                model = pickedUri,
                                contentDescription = "Pratinjau foto jumpscare",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianBlack)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = Color.White)
                                Text(
                                    text = "Video siap diupload — ketuk Simpan & Upload di bawah",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
                config?.hasMedia == true -> {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${config.mediaType.label} tersimpan · ${formatMediaSize(config.fileSizeBytes)}",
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
                        if (config.mediaType == JumpscareMediaType.IMAGE) {
                            when {
                                config.storageMode == JumpscareStorageMode.URL && config.mediaUrl.isNotBlank() -> {
                                    AsyncImage(
                                        model = config.mediaUrl,
                                        contentDescription = "Foto jumpscare aktif",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                inlinePreviewBitmap != null -> {
                                    Image(
                                        bitmap = inlinePreviewBitmap.asImageBitmap(),
                                        contentDescription = "Foto jumpscare aktif",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ObsidianBlack)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = config.fileName.ifBlank { "Video Jumpscare" },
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
                                    text = "Sedang aktif untuk pengguna lain (Picu #${config.triggerNonce}). Tekan Hentikan jika sudah selesai.",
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
                            .padding(vertical = 22.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = InkSecondary, modifier = Modifier.size(28.dp))
                            Text(
                                text = "Belum ada foto atau video jumpscare.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Pemilih media tanpa izin (Android Photo Picker)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !isUploading,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("jumpscare_pick_photo_button"),
                border = BorderStroke(1.dp, HairlineBorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary)
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pilih Foto", maxLines = 1)
            }
            OutlinedButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                enabled = !isUploading,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("jumpscare_pick_video_button"),
                border = BorderStroke(1.dp, HairlineBorderStrong),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary)
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pilih Video", maxLines = 1)
            }
        }

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = captionDraft,
            onValueChange = { if (it.length <= 160) captionDraft = it },
            label = { Text("Teks / pesan jumpscare (opsional)") },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("jumpscare_caption_input")
        )

        Spacer(Modifier.height(10.dp))

        Text("Durasi tampil", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 5, 8, 12).forEach { sec ->
                FilterChip(
                    selected = durationDraft == sec,
                    onClick = { durationDraft = sec },
                    label = { Text("$sec dtk") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ObsidianBlack,
                        selectedLabelColor = Color.White,
                        containerColor = PillSurfaceNeutral,
                        labelColor = InkPrimary
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("jumpscare_duration_${sec}s")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Putar suara / audio video", style = MaterialTheme.typography.bodySmall, color = InkPrimary)
            Switch(
                checked = playSoundDraft,
                onCheckedChange = { playSoundDraft = it },
                colors = SwitchDefaults.colors(checkedTrackColor = ObsidianBlack),
                modifier = Modifier.testTag("jumpscare_sound_switch")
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
                colors = SwitchDefaults.colors(checkedTrackColor = ObsidianBlack),
                modifier = Modifier.testTag("jumpscare_shake_switch")
            )
        }

        if (isUploading) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { uploadProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = ObsidianBlack,
                trackColor = HairlineBorder
            )
            if (uploadStatusText.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(uploadStatusText, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            }
        }

        if (pickedUri != null) {
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val uri = pickedUri ?: return@Button
                    onUploadMedia(uri, pickedIsVideo, captionDraft, durationDraft, playSoundDraft, enableShakeDraft)
                    pickedUri = null
                },
                enabled = !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("jumpscare_upload_button")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Simpan & Upload Media")
            }
        }

        Spacer(Modifier.height(10.dp))

        Button(
            onClick = {
                onTriggerNow(captionDraft, durationDraft, playSoundDraft, enableShakeDraft)
            },
            enabled = config?.hasMedia == true && !isUploading && !isTriggering,
            colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("jumpscare_trigger_button")
        ) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isTriggering) "Mengirim Jumpscare…" else "PICU JUMPSCARE SEKARANG",
                fontWeight = FontWeight.Bold
            )
        }

        if (config?.hasMedia == true) {
            Spacer(Modifier.height(8.dp))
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
                    border = BorderStroke(1.dp, HairlineBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("jumpscare_preview_button")
                ) {
                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Uji Coba", maxLines = 1)
                }

                if (config.active) {
                    OutlinedButton(
                        onClick = onStopActive,
                        enabled = !isUploading,
                        border = BorderStroke(1.dp, AmberGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("jumpscare_stop_button")
                    ) {
                        Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hentikan", maxLines = 1)
                    }
                } else {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !isUploading,
                        border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralAlert),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("jumpscare_delete_button")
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
                        .testTag("jumpscare_delete_active_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hapus Media", color = CoralAlert)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfacePureWhite,
            title = { Text("Hapus Media Jumpscare?", color = InkPrimary) },
            text = { Text("Foto atau video jumpscare akan dihapus dari Cloud dan dinonaktifkan untuk semua pengguna.", color = InkSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteMedia()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color.White),
                    modifier = Modifier.testTag("jumpscare_confirm_delete_button")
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

private fun formatMediaSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) "${kb.toInt()} KB" else String.format("%.1f MB", kb / 1024.0)
}
