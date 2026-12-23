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
    modifier: Modifier = Modifier,
    scalingType: RendererCommon.ScalingType = RendererCommon.ScalingType.SCALE_ASPECT_FIT,
    onFrameDimensionsChanged: (width: Int, height: Int) -> Unit = { _, _ -> }
) {
    val rendererHolder = remember { mutableStateOf<VideoTextureViewRenderer?>(null) }
    val attachedTrackHolder = remember { mutableStateOf<VideoTrack?>(null) }
    val lastScalingHolder = remember { mutableStateOf<RendererCommon.ScalingType?>(null) }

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
                        override fun onFrameResolutionChanged(videoWidth: Int, videoHeight: Int, rotation: Int) {
                            val rotated = rotation == 90 || rotation == 270
                            val effectiveW = if (rotated) videoHeight else videoWidth
                            val effectiveH = if (rotated) videoWidth else videoHeight
                            if (effectiveW > 0 && effectiveH > 0) {
                                post { onFrameDimensionsChanged(effectiveW, effectiveH) }
                            }
                        }
                    }
                )
                setScalingType(scalingType)
                setMirror(false)
                lastScalingHolder.value = scalingType
                rendererHolder.value = this
            }
        },
        update = { view ->
            if (lastScalingHolder.value != scalingType) {
                runCatching { view.setScalingType(scalingType) }
                lastScalingHolder.value = scalingType
            }
            val prev = attachedTrackHolder.value
            if (prev !== videoTrack) {
                if (prev != null) runCatching { prev.removeSink(view) }
                runCatching { videoTrack.addSink(view) }
                attachedTrackHolder.value = videoTrack
            }
        },
        onRelease = { view ->
            val prev = attachedTrackHolder.value
            if (prev != null) {
                runCatching { prev.removeSink(view) }
            }
            attachedTrackHolder.value = null
            rendererHolder.value = null
            lastScalingHolder.value = null
        },
        modifier = modifier
    )
}
