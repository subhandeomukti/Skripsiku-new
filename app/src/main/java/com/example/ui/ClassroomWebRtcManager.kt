package com.example.ui

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.example.data.model.RtcSignal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.JavaAudioDeviceModule
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

private const val RTC_TAG = "SkripsiKuWebRTC"

private val FACTORY_INITIALIZED = AtomicBoolean(false)

class ClassroomWebRtcManager(
    context: Context,
    private val myUid: String,
    private val onSendSignal: (
        toUid: String,
        type: String,
        sdp: String,
        candidate: String,
        sdpMid: String,
        sdpMLineIndex: Int
    ) -> Unit,
    private val onConsumeSignal: (signalId: String) -> Unit
) {
    private val appContext = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    val eglBase: EglBase = EglBase.create()
    val eglBaseContext: EglBase.Context get() = eglBase.eglBaseContext

    private var factory: PeerConnectionFactory? = null
    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrackInternal: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrackInternal: VideoTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var isCapturingVideo = false
    private var desiredCameraOn = false
    private var desiredMicOn = false
    private var desiredAudioOnly = false
    private var hasCamPermission = false
    private var hasMicPermission = false
    private var isDisposed = false

    private var prevAudioMode: Int = AudioManager.MODE_NORMAL
    private var prevSpeakerphone: Boolean = false
    private var audioStateSaved = false

    private val peerConnections = LinkedHashMap<String, PeerConnection>()
    private val pendingIceCandidates = LinkedHashMap<String, MutableList<IceCandidate>>()
    private val makingOfferPeers = HashSet<String>()
    private val processedSignalIds = HashSet<String>()
    private val remoteVideoMap = LinkedHashMap<String, VideoTrack>()
    private val remoteAudioMap = LinkedHashMap<String, AudioTrack>()
    private val peerStateMap = LinkedHashMap<String, PeerConnection.IceConnectionState>()

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val _peerStates = MutableStateFlow<Map<String, PeerConnection.IceConnectionState>>(emptyMap())
    val peerStates: StateFlow<Map<String, PeerConnection.IceConnectionState>> = _peerStates.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    private val _speakerphoneOn = MutableStateFlow(true)
    val speakerphoneOn: StateFlow<Boolean> = _speakerphoneOn.asStateFlow()

    @Volatile
    private var lastMicEmitMs = 0L

    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
    )

    private val mediaConstraints = MediaConstraints().apply {
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
        mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
    }

    init {
        executor.execute {
            runCatching {
                configureVoiceAudioMode(useSpeaker = true)
                ensureFactoryInitialized()
            }.onFailure { err ->
                Log.e(RTC_TAG, "Init WebRTC failed", err)
            }
        }
    }

    private fun ensureFactoryInitialized() {
        if (isDisposed || factory != null) return
        if (FACTORY_INITIALIZED.compareAndSet(false, true)) {
            val initOptions = PeerConnectionFactory.InitializationOptions.builder(appContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(initOptions)
        }

        val adm = JavaAudioDeviceModule.builder(appContext)
            .setUseHardwareAcousticEchoCanceler(true)
            .setUseHardwareNoiseSuppressor(true)
            .setSamplesReadyCallback { samples ->
                if (!desiredMicOn || !hasMicPermission) {
                    if (_micLevel.value != 0f) _micLevel.value = 0f
                    return@setSamplesReadyCallback
                }
                val now = System.currentTimeMillis()
                if (now - lastMicEmitMs < 110L) return@setSamplesReadyCallback
                lastMicEmitMs = now
                val data = samples.data ?: return@setSamplesReadyCallback
                val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
                var peak = 0
                while (buf.remaining() >= 2) {
                    val sample = abs(buf.short.toInt())
                    if (sample > peak) peak = sample
                }
                _micLevel.value = (peak / 14000f).coerceIn(0.04f, 1f)
            }
            .createAudioDeviceModule()
        audioDeviceModule = adm

        factory = PeerConnectionFactory.builder()
            .setAudioDeviceModule(adm)
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBaseContext))
            .createPeerConnectionFactory()
    }

    private fun configureVoiceAudioMode(useSpeaker: Boolean) {
        val am = audioManager ?: return
        runCatching {
            if (!audioStateSaved) {
                prevAudioMode = am.mode
                @Suppress("DEPRECATION")
                prevSpeakerphone = am.isSpeakerphoneOn
                audioStateSaved = true
            }
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = am.availableCommunicationDevices
                val hasExternal = devices.any {
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                }
                if (!hasExternal) {
                    val targetType = if (useSpeaker) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                    val target = devices.firstOrNull { it.type == targetType }
                    if (target != null) {
                        am.setCommunicationDevice(target)
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = useSpeaker
            }
            _speakerphoneOn.value = useSpeaker
        }.onFailure {
            Log.w(RTC_TAG, "Audio routing error", it)
        }
    }

    fun toggleSpeakerphone() {
        val next = !_speakerphoneOn.value
        executor.execute { configureVoiceAudioMode(next) }
    }

    fun switchCamera() {
        executor.execute {
            runCatching {
                videoCapturer?.switchCamera(null)
            }.onFailure {
                Log.w(RTC_TAG, "Switch camera failed", it)
            }
        }
    }

    fun updateLocalMedia(
        cameraOn: Boolean,
        micOn: Boolean,
        audioOnly: Boolean,
        camGranted: Boolean,
        micGranted: Boolean
    ) {
        executor.execute {
            if (isDisposed) return@execute
            ensureFactoryInitialized()
            val f = factory ?: return@execute

            desiredCameraOn = cameraOn
            desiredMicOn = micOn
            desiredAudioOnly = audioOnly
            hasCamPermission = camGranted
            hasMicPermission = micGranted

            var attachedNewTrack = false

            // 1. Local Audio Track
            if (micGranted && localAudioTrackInternal == null) {
                runCatching {
                    val constraints = MediaConstraints().apply {
                        mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                    }
                    audioSource = f.createAudioSource(constraints)
                    localAudioTrackInternal = f.createAudioTrack("skripsiku_audio_$myUid", audioSource)
                    attachedNewTrack = true
                }.onFailure { Log.e(RTC_TAG, "Create local audio track failed", it) }
            }
            localAudioTrackInternal?.setEnabled(micOn)
            if (!micOn) _micLevel.value = 0f

            // 2. Local Video Track + Camera Capture
            val shouldVideoBeActive = camGranted && cameraOn && !audioOnly
            if (camGranted && localVideoTrackInternal == null) {
                runCatching {
                    val capturer = createCameraCapturer()
                    if (capturer != null) {
                        videoCapturer = capturer
                        surfaceTextureHelper = SurfaceTextureHelper.create("SkripsiKuRtcCapture", eglBaseContext)
                        val src = f.createVideoSource(false)
                        videoSource = src
                        capturer.initialize(surfaceTextureHelper, appContext, src.capturerObserver)
                        val track = f.createVideoTrack("skripsiku_video_$myUid", src)
                        localVideoTrackInternal = track
                        _localVideoTrack.value = track
                        attachedNewTrack = true
                    }
                }.onFailure { Log.e(RTC_TAG, "Create local video track failed", it) }
            }

            if (shouldVideoBeActive) {
                if (!isCapturingVideo && videoCapturer != null) {
                    runCatching {
                        videoCapturer?.startCapture(480, 360, 20)
                        isCapturingVideo = true
                    }.onFailure { Log.e(RTC_TAG, "Start capture failed", it) }
                }
                localVideoTrackInternal?.setEnabled(true)
            } else {
                localVideoTrackInternal?.setEnabled(false)
                if (isCapturingVideo && videoCapturer != null) {
                    runCatching {
                        videoCapturer?.stopCapture()
                    }.onFailure { Log.w(RTC_TAG, "Stop capture failed", it) }
                    isCapturingVideo = false
                }
            }

            // Attach newly created local tracks to existing PeerConnections & renegotiate with ALL peers
            if (attachedNewTrack) {
                val streamIds = listOf("skripsiku_stream_$myUid")
                peerConnections.forEach { (remoteUid, pc) ->
                    runCatching {
                        val existingTrackIds = pc.senders.mapNotNull { it.track()?.id() }.toSet()
                        var changed = false
                        localAudioTrackInternal?.let { tr ->
                            if (tr.id() !in existingTrackIds) {
                                pc.addTrack(tr, streamIds)
                                changed = true
                            }
                        }
                        localVideoTrackInternal?.let { tr ->
                            if (tr.id() !in existingTrackIds) {
                                pc.addTrack(tr, streamIds)
                                changed = true
                            }
                        }
                        if (changed) {
                            createAndSendOffer(remoteUid, pc)
                        }
                    }.onFailure { Log.w(RTC_TAG, "Attach track failed for $remoteUid", it) }
                }
            }
        }
    }

    fun syncParticipants(activeParticipantUids: List<String>) {
        executor.execute {
            if (isDisposed) return@execute
            ensureFactoryInitialized()
            val remoteSet = activeParticipantUids.filter { it.isNotBlank() && it != myUid }.toSet()

            // Remove peers who left
            val toRemove = peerConnections.keys.filter { it !in remoteSet }
            toRemove.forEach { closePeer(it) }

            // Ensure PeerConnection for every active remote peer
            remoteSet.forEach { remoteUid ->
                if (!peerConnections.containsKey(remoteUid)) {
                    val pc = createPeerConnection(remoteUid)
                    if (pc != null && myUid > remoteUid) {
                        createAndSendOffer(remoteUid, pc)
                    }
                }
            }
        }
    }

    fun handleIncomingSignals(signals: List<RtcSignal>) {
        executor.execute {
            if (isDisposed) return@execute
            ensureFactoryInitialized()
            signals.forEach { sig ->
                if (sig.id.isBlank() || sig.fromUid.isBlank() || sig.fromUid == myUid) return@forEach
                if (!processedSignalIds.add(sig.id)) return@forEach
                onConsumeSignal(sig.id)

                when (sig.type.uppercase()) {
                    "OFFER" -> handleOffer(sig)
                    "ANSWER" -> handleAnswer(sig)
                    "ICE" -> handleRemoteIce(sig)
                    "HANGUP" -> closePeer(sig.fromUid)
                }
            }
        }
    }

    private fun createPeerConnection(remoteUid: String): PeerConnection? {
        peerConnections[remoteUid]?.let { return it }
        val f = factory ?: return null

        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        val pc = f.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
            override fun onSignalingChange(newState: PeerConnection.SignalingState?) = Unit

            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                if (newState == null) return
                executor.execute {
                    peerStateMap[remoteUid] = newState
                    _peerStates.value = peerStateMap.toMap()
                    if (newState == PeerConnection.IceConnectionState.FAILED) {
                        Log.w(RTC_TAG, "ICE failed with $remoteUid — attempting restart offer")
                        if (myUid > remoteUid) {
                            peerConnections[remoteUid]?.let { createAndSendOffer(remoteUid, it, iceRestart = true) }
                        }
                    }
                }
            }

            override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) = Unit

            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null) return
                onSendSignal(
                    remoteUid,
                    "ICE",
                    "",
                    candidate.sdp,
                    candidate.sdpMid.orEmpty(),
                    candidate.sdpMLineIndex
                )
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
            override fun onAddStream(stream: MediaStream?) = Unit
            override fun onRemoveStream(stream: MediaStream?) = Unit
            override fun onDataChannel(dc: DataChannel?) = Unit
            override fun onRenegotiationNeeded() = Unit

            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                val track = receiver?.track() ?: return
                handleRemoteTrack(remoteUid, track)
            }

            override fun onTrack(transceiver: RtpTransceiver?) {
                val track = transceiver?.receiver?.track() ?: return
                handleRemoteTrack(remoteUid, track)
            }
        }) ?: return null

        val streamIds = listOf("skripsiku_stream_$myUid")
        localAudioTrackInternal?.let { pc.addTrack(it, streamIds) }
        localVideoTrackInternal?.let { pc.addTrack(it, streamIds) }

        peerConnections[remoteUid] = pc
        peerStateMap[remoteUid] = PeerConnection.IceConnectionState.NEW
        _peerStates.value = peerStateMap.toMap()
        return pc
    }

    private fun handleRemoteTrack(remoteUid: String, track: org.webrtc.MediaStreamTrack) {
        executor.execute {
            if (isDisposed) return@execute
            track.setEnabled(true)
            when (track) {
                is VideoTrack -> {
                    remoteVideoMap[remoteUid] = track
                    _remoteVideoTracks.value = remoteVideoMap.toMap()
                }
                is AudioTrack -> {
                    track.setVolume(1.0)
                    remoteAudioMap[remoteUid] = track
                }
            }
        }
    }

    private fun createAndSendOffer(remoteUid: String, pc: PeerConnection, iceRestart: Boolean = false) {
        if (!makingOfferPeers.add(remoteUid)) return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }
        pc.createOffer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null) {
                    makingOfferPeers.remove(remoteUid)
                    return
                }
                pc.setLocalDescription(object : SdpObserverAdapter() {
                    override fun onSetSuccess() {
                        makingOfferPeers.remove(remoteUid)
                        onSendSignal(remoteUid, "OFFER", desc.description, "", "", 0)
                    }

                    override fun onSetFailure(error: String?) {
                        makingOfferPeers.remove(remoteUid)
                        Log.w(RTC_TAG, "setLocalDescription OFFER failed: $error")
                    }
                }, desc)
            }

            override fun onCreateFailure(error: String?) {
                makingOfferPeers.remove(remoteUid)
                Log.w(RTC_TAG, "createOffer failed: $error")
            }
        }, constraints)
    }

    private fun handleOffer(sig: RtcSignal) {
        val remoteUid = sig.fromUid
        val pc = createPeerConnection(remoteUid) ?: return
        val isPolite = myUid < remoteUid
        val hasCollision = makingOfferPeers.contains(remoteUid) ||
            pc.signalingState() != PeerConnection.SignalingState.STABLE

        if (hasCollision && !isPolite) {
            Log.d(RTC_TAG, "Ignoring colliding offer from $remoteUid (impolite peer)")
            return
        }

        val offerDesc = SessionDescription(SessionDescription.Type.OFFER, sig.sdp)
        val applyOffer = {
            pc.setRemoteDescription(object : SdpObserverAdapter() {
                override fun onSetSuccess() {
                    drainPendingIce(remoteUid, pc)
                    pc.createAnswer(object : SdpObserverAdapter() {
                        override fun onCreateSuccess(answerDesc: SessionDescription?) {
                            if (answerDesc == null) return
                            pc.setLocalDescription(object : SdpObserverAdapter() {
                                override fun onSetSuccess() {
                                    onSendSignal(remoteUid, "ANSWER", answerDesc.description, "", "", 0)
                                }

                                override fun onSetFailure(error: String?) {
                                    Log.w(RTC_TAG, "setLocalDescription ANSWER failed: $error")
                                }
                            }, answerDesc)
                        }

                        override fun onCreateFailure(error: String?) {
                            Log.w(RTC_TAG, "createAnswer failed: $error")
                        }
                    }, mediaConstraints)
                }

                override fun onSetFailure(error: String?) {
                    Log.w(RTC_TAG, "setRemoteDescription OFFER failed: $error")
                }
            }, offerDesc)
        }

        if (hasCollision && isPolite) {
            pc.setLocalDescription(object : SdpObserverAdapter() {
                override fun onSetSuccess() {
                    makingOfferPeers.remove(remoteUid)
                    applyOffer()
                }

                override fun onSetFailure(error: String?) {
                    applyOffer()
                }
            }, SessionDescription(SessionDescription.Type.ROLLBACK, ""))
        } else {
            applyOffer()
        }
    }

    private fun handleAnswer(sig: RtcSignal) {
        val remoteUid = sig.fromUid
        val pc = peerConnections[remoteUid] ?: return
        val answerDesc = SessionDescription(SessionDescription.Type.ANSWER, sig.sdp)
        pc.setRemoteDescription(object : SdpObserverAdapter() {
            override fun onSetSuccess() {
                drainPendingIce(remoteUid, pc)
            }

            override fun onSetFailure(error: String?) {
                Log.w(RTC_TAG, "setRemoteDescription ANSWER failed: $error")
            }
        }, answerDesc)
    }

    private fun handleRemoteIce(sig: RtcSignal) {
        val remoteUid = sig.fromUid
        if (sig.candidate.isBlank()) return
        val candidate = IceCandidate(sig.sdpMid, sig.sdpMLineIndex.toInt(), sig.candidate)
        val pc = peerConnections[remoteUid]
        if (pc != null && pc.remoteDescription != null) {
            runCatching { pc.addIceCandidate(candidate) }
        } else {
            val list = pendingIceCandidates.getOrPut(remoteUid) { mutableListOf() }
            list.add(candidate)
        }
    }

    private fun drainPendingIce(remoteUid: String, pc: PeerConnection) {
        val queued = pendingIceCandidates.remove(remoteUid) ?: return
        queued.forEach { ice ->
            runCatching { pc.addIceCandidate(ice) }
        }
    }

    private fun closePeer(remoteUid: String) {
        runCatching { peerConnections.remove(remoteUid)?.close() }
        pendingIceCandidates.remove(remoteUid)
        makingOfferPeers.remove(remoteUid)
        remoteVideoMap.remove(remoteUid)
        remoteAudioMap.remove(remoteUid)
        peerStateMap.remove(remoteUid)
        _remoteVideoTracks.value = remoteVideoMap.toMap()
        _peerStates.value = peerStateMap.toMap()
    }

    private fun createCameraCapturer(): CameraVideoCapturer? {
        val enumerator = Camera2Enumerator(appContext)
        val deviceNames = enumerator.deviceNames
        val front = deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
        val target = front ?: deviceNames.firstOrNull() ?: return null
        return enumerator.createCapturer(target, null)
    }

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        executor.execute {
            runCatching {
                val peers = peerConnections.keys.toList()
                peers.forEach { uid ->
                    runCatching { onSendSignal(uid, "HANGUP", "", "", "", 0) }
                    closePeer(uid)
                }
                if (isCapturingVideo) {
                    runCatching { videoCapturer?.stopCapture() }
                    isCapturingVideo = false
                }
                runCatching { videoCapturer?.dispose() }
                videoCapturer = null
                runCatching { localVideoTrackInternal?.dispose() }
                localVideoTrackInternal = null
                _localVideoTrack.value = null
                runCatching { videoSource?.dispose() }
                videoSource = null
                runCatching { surfaceTextureHelper?.dispose() }
                surfaceTextureHelper = null
                runCatching { localAudioTrackInternal?.dispose() }
                localAudioTrackInternal = null
                runCatching { audioSource?.dispose() }
                audioSource = null
                runCatching { audioDeviceModule?.release() }
                audioDeviceModule = null
                runCatching { factory?.dispose() }
                factory = null
                runCatching { eglBase.release() }

                // Restore system audio mode cleanly
                val am = audioManager
                if (am != null && audioStateSaved) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching { am.clearCommunicationDevice() }
                    }
                    runCatching {
                        am.mode = prevAudioMode
                        @Suppress("DEPRECATION")
                        am.isSpeakerphoneOn = prevSpeakerphone
                    }
                }
            }.onFailure { Log.w(RTC_TAG, "Dispose error", it) }
            executor.shutdown()
        }
    }

    private open class SdpObserverAdapter : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) = Unit
        override fun onSetSuccess() = Unit
        override fun onCreateFailure(error: String?) = Unit
        override fun onSetFailure(error: String?) = Unit
    }
}
