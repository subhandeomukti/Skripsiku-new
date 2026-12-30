package com.example.ui

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import kotlinx.coroutines.delay

private val OpeningBackdrop = Color(0xFF030A04)
private val OpeningGoldBorder = Color(0x80D4AF37)
private const val OPENING_MAX_PLAY_MS = 3_600L
private const val OPENING_HARD_TIMEOUT_MS = 4_300L

@Composable
fun OpeningVideoOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentOnFinished by rememberUpdatedState(onFinished)
    var didFinish by remember { mutableStateOf(false) }
    var mediaReady by remember { mutableStateOf(false) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var surfaceRef by remember { mutableStateOf<Surface?>(null) }

    fun finishOnce() {
        if (!didFinish) {
            didFinish = true
            runCatching {
                mediaPlayerRef?.stop()
            }
            currentOnFinished()
        }
    }

    // Stop cleanly right after the logo settles (short & crisp opening),
    // and ensure a hard safety timeout so no device can ever stall here.
    LaunchedEffect(mediaReady) {
        if (mediaReady) {
            delay(OPENING_MAX_PLAY_MS)
            finishOnce()
        }
    }
    LaunchedEffect(Unit) {
        delay(OPENING_HARD_TIMEOUT_MS)
        finishOnce()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                mediaPlayerRef?.setSurface(null)
                mediaPlayerRef?.release()
            }
            mediaPlayerRef = null
            runCatching { surfaceRef?.release() }
            surfaceRef = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OpeningBackdrop)
            .clickable(enabled = false) {}
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    val textureView = this
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            if (didFinish) return
                            val surface = Surface(surfaceTexture)
                            surfaceRef = surface
                            try {
                                val videoUri = Uri.parse("android.resource://${context.packageName}/${R.raw.opening_kalam}")
                                val mp = MediaPlayer().apply {
                                    setDataSource(ctx, videoUri)
                                    setSurface(surface)
                                    setVolume(0f, 0f)
                                    isLooping = false
                                    setOnVideoSizeChangedListener { _, vWidth, vHeight ->
                                        applyVideoScaleTransform(textureView, vWidth, vHeight)
                                    }
                                    setOnPreparedListener { player ->
                                        if (!didFinish) {
                                            applyVideoScaleTransform(textureView, player.videoWidth, player.videoHeight)
                                            player.start()
                                            mediaReady = true
                                        }
                                    }
                                    setOnCompletionListener { finishOnce() }
                                    setOnErrorListener { _, _, _ ->
                                        finishOnce()
                                        true
                                    }
                                    prepareAsync()
                                }
                                mediaPlayerRef = mp
                            } catch (_: Exception) {
                                finishOnce()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            val mp = mediaPlayerRef ?: return
                            if (mp.videoWidth > 0 && mp.videoHeight > 0) {
                                applyVideoScaleTransform(textureView, mp.videoWidth, mp.videoHeight)
                            }
                        }

                        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                            runCatching {
                                mediaPlayerRef?.setSurface(null)
                                mediaPlayerRef?.release()
                            }
                            mediaPlayerRef = null
                            runCatching { surfaceRef?.release() }
                            surfaceRef = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Surface(
            shape = CircleShape,
            color = Color(0x66000000),
            border = BorderStroke(1.dp, OpeningGoldBorder),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
                .heightIn(min = 48.dp)
                .clickable(onClick = ::finishOnce)
                .testTag("opening_video_skip_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = stringResource(R.string.opening_video_skip),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun applyVideoScaleTransform(textureView: TextureView, videoWidth: Int, videoHeight: Int) {
    val viewW = textureView.width.toFloat()
    val viewH = textureView.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val ratioX = videoWidth.toFloat() / viewW
    val ratioY = videoHeight.toFloat() / viewH
    // Preserves true aspect ratio at full height: center-crops dark side margins on tall phones
    // and fits cleanly against matching #030A04 backdrop on wider tablets/landscape.
    val scaleX = ratioX / ratioY
    val matrix = Matrix().apply {
        setScale(scaleX, 1f, viewW / 2f, viewH / 2f)
    }
    textureView.setTransform(matrix)
}
