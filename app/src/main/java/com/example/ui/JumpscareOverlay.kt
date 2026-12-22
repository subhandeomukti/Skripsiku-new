package com.example.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.firebase.JumpscareConfig
import com.example.data.firebase.JumpscareMediaType
import com.example.data.firebase.JumpscareRepository
import com.example.data.firebase.JumpscareStorageMode
import com.example.ui.theme.CoralAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun JumpscareOverlay(
    config: JumpscareConfig,
    jumpscareRepo: JumpscareRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    BackHandler { onDismiss() }

    val scaleAnim = remember { Animatable(0.55f) }
    val flashAlpha = remember { Animatable(0.85f) }
    var shakeX by remember { mutableFloatStateOf(0f) }
    var shakeY by remember { mutableFloatStateOf(0f) }

    var resolvedChunkFile by remember(config.mediaVersion, config.storageMode) { mutableStateOf<File?>(null) }
    var isResolvingMedia by remember(config.mediaVersion, config.storageMode) {
        mutableStateOf(config.storageMode == JumpscareStorageMode.CHUNKS)
    }

    val inlineBitmap = remember(config.mediaBase64, config.mediaVersion) {
        if (config.storageMode == JumpscareStorageMode.INLINE && config.mediaBase64.isNotBlank()) {
            runCatching {
                val bytes = Base64.decode(config.mediaBase64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        } else null
    }

    LaunchedEffect(config.mediaVersion, config.storageMode) {
        if (config.storageMode == JumpscareStorageMode.CHUNKS) {
            isResolvingMedia = true
            resolvedChunkFile = jumpscareRepo.resolveChunkedMediaToFile(context, config)
            isResolvingMedia = false
        }
    }

    // Efek getar & animasi punch / guncang layar
    LaunchedEffect(config.mediaVersion, config.triggerNonce) {
        if (config.enableShake) {
            triggerJumpscareVibration(context)
        }
        scaleAnim.animateTo(
            targetValue = 1.14f,
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
        )
        flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 360))
        scaleAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
        )
        if (config.enableShake) {
            val endAt = System.currentTimeMillis() + 900L
            while (System.currentTimeMillis() < endAt) {
                shakeX = (Random.nextFloat() - 0.5f) * 32f
                shakeY = (Random.nextFloat() - 0.5f) * 28f
                delay(32L)
            }
            shakeX = 0f
            shakeY = 0f
        }
    }

    // Efek suara kejut sintetis untuk foto jumpscare (video memakai audio bawaan)
    DisposableEffect(config.mediaVersion, config.triggerNonce, config.playSound, config.mediaType) {
        var activeTrack: AudioTrack? = null
        var stopped = false
        var soundThread: Thread? = null
        if (config.playSound && config.mediaType == JumpscareMediaType.IMAGE) {
            soundThread = Thread {
                runCatching {
                    val sampleRate = 22050
                    val durationSec = 1.15f
                    val totalSamples = (sampleRate * durationSec).toInt()
                    val pcm = ShortArray(totalSamples)
                    for (i in 0 until totalSamples) {
                        if (stopped) return@Thread
                        val t = i.toFloat() / sampleRate.toFloat()
                        val env = exp(-t * 2.4f)
                        val subDrop = sin(2.0 * PI * (120.0 - 70.0 * (t / durationSec)) * t) * 0.55
                        val screech1 = sin(2.0 * PI * 980.0 * t) * 0.25
                        val screech2 = sin(2.0 * PI * 1037.0 * t) * 0.22 // dissonant clash
                        val noise = (Random.nextFloat() * 2f - 1f) * 0.18 * exp(-t * 5.0f)
                        val sample = ((subDrop + screech1 + screech2 + noise) * env).coerceIn(-0.98, 0.98)
                        pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                    }
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(pcm.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    activeTrack = track
                    track.write(pcm, 0, pcm.size)
                    track.play()
                }
            }.apply { isDaemon = true; start() }
        }
        onDispose {
            stopped = true
            soundThread?.interrupt()
            runCatching {
                activeTrack?.stop()
                activeTrack?.release()
            }
        }
    }

    // Tutup otomatis setelah durasi habis (dihitung setelah media siap tampil)
    LaunchedEffect(config.mediaVersion, config.triggerNonce, config.durationSeconds, isResolvingMedia) {
        if (isResolvingMedia) return@LaunchedEffect
        val safeMillis = config.durationSeconds.coerceIn(1, 30) * 1000L
        delay(safeMillis)
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("jumpscare_fullscreen_overlay")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(shakeX.roundToInt(), shakeY.roundToInt()) }
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                isResolvingMedia -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Memuat…", color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                config.mediaType == JumpscareMediaType.IMAGE -> {
                    when {
                        config.storageMode == JumpscareStorageMode.URL && config.mediaUrl.isNotBlank() -> {
                            AsyncImage(
                                model = config.mediaUrl,
                                contentDescription = config.caption.ifBlank { "Jumpscare" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        inlineBitmap != null -> {
                            Image(
                                bitmap = inlineBitmap.asImageBitmap(),
                                contentDescription = config.caption.ifBlank { "Jumpscare" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        resolvedChunkFile != null -> {
                            AsyncImage(
                                model = resolvedChunkFile,
                                contentDescription = config.caption.ifBlank { "Jumpscare" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                config.mediaType == JumpscareMediaType.VIDEO -> {
                    val videoUri: Uri? = when (config.storageMode) {
                        JumpscareStorageMode.URL -> config.mediaUrl.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                        JumpscareStorageMode.CHUNKS -> resolvedChunkFile?.let { Uri.fromFile(it) }
                        else -> null
                    }
                    if (videoUri != null) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setVideoURI(videoUri)
                                    setOnPreparedListener { mp: MediaPlayer ->
                                        mp.isLooping = false
                                        val vol = if (config.playSound) 1.0f else 0.0f
                                        mp.setVolume(vol, vol)
                                        mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                                        start()
                                    }
                                    setOnCompletionListener { onDismiss() }
                                    setOnErrorListener { _, _, _ ->
                                        onDismiss()
                                        true
                                    }
                                }
                            },
                            onRelease = { view ->
                                runCatching { view.stopPlayback() }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = config.caption.ifBlank { "BOO!" },
                            color = CoralAlert,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Flash merah tipis sesaat saat muncul
        if (flashAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                CoralAlert.copy(alpha = flashAlpha.value * 0.45f),
                                Color.Black.copy(alpha = flashAlpha.value * 0.8f)
                            )
                        )
                    )
            )
        }

        if (config.caption.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                        )
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = config.caption,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 32.sp
                )
            }
        }

        // Tombol tutup tetap tersedia agar pengguna tidak terjebak
        Surface(
            color = Color.Black.copy(alpha = 0.52f),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .safeDrawingPadding()
                .padding(14.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("jumpscare_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup jumpscare",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private fun triggerJumpscareVibration(context: Context) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            val pattern = longArrayOf(0, 220, 60, 280, 60, 180)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amps = intArrayOf(0, 255, 0, 255, 0, 220)
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }
}
