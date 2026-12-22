package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CharcoalTile
import com.example.ui.theme.TextMutedOnDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.abs

@SuppressLint("MissingPermission")
@Composable
fun LiveLocalCameraPreview(
    cameraOn: Boolean,
    audioOnlyMode: Boolean,
    permissionGranted: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val active = cameraOn && !audioOnlyMode && permissionGranted

    if (!active) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(CharcoalTile),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideocamOff,
                    contentDescription = "Kamera Nonaktif",
                    tint = TextMutedOnDark,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = when {
                        audioOnlyMode -> "Mode Hemat Data"
                        !permissionGranted -> "Izin Kamera Belum Aktif"
                        else -> "Kamera Off"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMutedOnDark
                )
            }
        }
        return
    }

    val holder = remember { CameraPreviewController(context.applicationContext) }

    DisposableEffect(active) {
        onDispose {
            holder.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        holder.openFrontCamera(surface, width, height)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        holder.release()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
    )
}

private class CameraPreviewController(private val appContext: Context) {
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var previewSurface: Surface? = null

    @SuppressLint("MissingPermission")
    fun openFrontCamera(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        release()
        runCatching {
            val manager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            val cameraId = manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_FRONT
            } ?: manager.cameraIdList.firstOrNull() ?: return

            val bgThread = HandlerThread("SkripsiKuCamThread").also { it.start() }
            thread = bgThread
            val bgHandler = Handler(bgThread.looper)
            handler = bgHandler

            surfaceTexture.setDefaultBufferSize(width.coerceAtLeast(320), height.coerceAtLeast(240))
            val targetSurface = Surface(surfaceTexture)
            previewSurface = targetSurface

            manager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(camera: CameraDevice) {
                        cameraDevice = camera
                        runCatching {
                            val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                addTarget(targetSurface)
                            }
                            @Suppress("DEPRECATION")
                            camera.createCaptureSession(
                                listOf(targetSurface),
                                object : CameraCaptureSession.StateCallback() {
                                    override fun onConfigured(session: CameraCaptureSession) {
                                        captureSession = session
                                        runCatching {
                                            session.setRepeatingRequest(req.build(), null, bgHandler)
                                        }
                                    }

                                    override fun onConfigureFailed(session: CameraCaptureSession) = Unit
                                },
                                bgHandler
                            )
                        }
                    }

                    override fun onDisconnected(camera: CameraDevice) {
                        camera.close()
                        cameraDevice = null
                    }

                    override fun onError(camera: CameraDevice, error: Int) {
                        camera.close()
                        cameraDevice = null
                    }
                },
                bgHandler
            )
        }
    }

    fun release() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { previewSurface?.release() }
        previewSurface = null
        runCatching { thread?.quitSafely() }
        thread = null
        handler = null
    }
}

@SuppressLint("MissingPermission")
@Composable
fun rememberMicSpeakingLevel(
    micOn: Boolean,
    permissionGranted: Boolean
): State<Float> {
    val levelState = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(micOn, permissionGranted) {
        if (!micOn || !permissionGranted) {
            levelState.floatValue = 0f
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 8000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(1024)
            var recorder: AudioRecord? = null
            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    levelState.floatValue = 0.25f
                    return@withContext
                }
                recorder.startRecording()
                val buf = ShortArray(minBuf / 2)
                while (isActive) {
                    val read = recorder.read(buf, 0, buf.size)
                    if (read > 0) {
                        var peak = 0
                        for (i in 0 until read) {
                            val v = abs(buf[i].toInt())
                            if (v > peak) peak = v
                        }
                        levelState.floatValue = (peak / 14000f).coerceIn(0.05f, 1f)
                    }
                    delay(110L)
                }
            } catch (_: Exception) {
                levelState.floatValue = 0.15f
            } finally {
                runCatching { recorder?.stop() }
                runCatching { recorder?.release() }
                levelState.floatValue = 0f
            }
        }
    }

    return levelState
}
