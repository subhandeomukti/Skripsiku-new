package com.aistudio.skripsiku.admin.watch

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.getstream.webrtc.android.ui.VideoTextureViewRenderer
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.VideoTrack

@Composable
fun WatchWebRtcVideoView(
    videoTrack: VideoTrack,
    eglBaseContext: EglBase.Context,
    modifier: Modifier = Modifier
) {
    val rendererHolder = remember { mutableStateOf<VideoTextureViewRenderer?>(null) }
    val attachedTrackHolder = remember { mutableStateOf<VideoTrack?>(null) }

    DisposableEffect(videoTrack) {
        onDispose {
            val view = rendererHolder.value
            val prev = attachedTrackHolder.value
            if (view != null && prev != null) {
                runCatching { prev.removeSink(view) }
            }
            attachedTrackHolder.value = null
        }
    }

    DisposableEffect(eglBaseContext) {
        onDispose {
            val view = rendererHolder.value
            val prev = attachedTrackHolder.value
            if (view != null && prev != null) {
                runCatching { prev.removeSink(view) }
            }
            rendererHolder.value = null
            attachedTrackHolder.value = null
        }
    }

    AndroidView(
        factory = { ctx ->
            VideoTextureViewRenderer(ctx).apply {
                init(
                    eglBaseContext,
                    object : RendererCommon.RendererEvents {
                        override fun onFirstFrameRendered() = Unit
                        override fun onFrameResolutionChanged(videoWidth: Int, videoHeight: Int, rotation: Int) = Unit
                    }
                )
                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FIT)
                setMirror(false)
                rendererHolder.value = this
            }
        },
        update = { view ->
            val prev = attachedTrackHolder.value
            if (prev !== videoTrack) {
                if (prev != null) runCatching { prev.removeSink(view) }
                runCatching { videoTrack.addSink(view) }
                attachedTrackHolder.value = videoTrack
            }
        },
        modifier = modifier
    )
}
