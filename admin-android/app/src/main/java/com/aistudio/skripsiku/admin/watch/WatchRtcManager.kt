package com.aistudio.skripsiku.admin.watch

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.projection.MediaProjection
import android.os.Build
import android.util.Log
import com.aistudio.skripsiku.admin.data.WatchRtcSignal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.ScreenCapturerAndroid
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

private const val WATCH_RTC_TAG = "SkripsiKuWatchRTC"
private val WATCH_FACTORY_INITIALIZED = AtomicBoolean(false)

class WatchRtcManager(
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
    private val onConsumeSignal: (signalId: String) -> Unit,
    private val onScreenShareStoppedUnexpectedly: () -> Unit = {}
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
    private var localScreenTrackInternal: VideoTrack? = null
    private var screenCapturer: ScreenCapturerAndroid? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var isCapturingScreen = false
    private var desiredMicOn = false
    private var hasMicPermission = false
    private var isDisposed = false
    private var hdEnabled = true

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

    private val _localScreenTrack = MutableStateFlow<VideoTrack?>(null)
    val localScreenTrack: StateFlow<VideoTrack?> = _localScreenTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val _peerStates = MutableStateFlow<Map<String, PeerConnection.IceConnectionState>>(emptyMap())
    val peerStates: StateFlow<Map<String, PeerConnection.IceConnectionState>> = _peerStates.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    private val _isSharingScreen = MutableStateFlow(false)
    val isSharingScreen: StateFlow<Boolean> = _isSharingScreen.asStateFlow()

    @Volatile
    private var lastMicEmitMs = 0L

    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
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
                Log.e(WATCH_RTC_TAG, "Init WatchRTC failed", err)
            }
        }
    }

    private fun ensureFactoryInitialized() {
        if (isDisposed || factory != null) return
        if (WATCH_FACTORY_INITIALIZED.compareAndSet(false, true)) {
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
                if (now - lastMicEmitMs < 120L) return@setSamplesReadyCallback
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
                    devices.firstOrNull { it.type == targetType }?.let { am.setCommunicationDevice(it) }
                }
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = useSpeaker
            }
        }
    }

    fun updateMicState(micOn: Boolean, micGranted: Boolean) {
        executor.execute {
            if (isDisposed) return@execute
            ensureFactoryInitialized()
            val f = factory ?: return@execute
            desiredMicOn = micOn
            hasMicPermission = micGranted

            var attachedNew = false
            if (micGranted && localAudioTrackInternal == null) {
                runCatching {
                    val constraints = MediaConstraints().apply {
                        mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                        mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                    }
                    audioSource = f.createAudioSource(constraints)
                    localAudioTrackInternal = f.createAudioTrack("watch_audio_$myUid", audioSource)
                    attachedNew = true
                }.onFailure { Log.e(WATCH_RTC_TAG, "Create local audio failed", it) }
            }
            localAudioTrackInternal?.setEnabled(micOn && micGranted)
            if (!micOn || !micGranted) _micLevel.value = 0f

            if (attachedNew) {
                renegotiateAllPeers()
            }
        }
    }

    fun updateQuality(hd: Boolean) {
        executor.execute {
            hdEnabled = hd
            if (isCapturingScreen) {
                val width = if (hd) 1280 else 854
                val height = if (hd) 720 else 480
                val fps = if (hd) 20 else 12
                runCatching { screenCapturer?.changeCaptureFormat(width, height, fps) }
            }
        }
    }

    fun startScreenShare(permissionData: Intent, hd: Boolean = hdEnabled) {
        executor.execute {
            if (isDisposed) return@execute
            ensureFactoryInitialized()
            val f = factory ?: return@execute
            hdEnabled = hd

            stopScreenShareInternal(sendRenegotiate = false)

            runCatching {
                val callback = object : MediaProjection.Callback() {
                    override fun onStop() {
                        executor.execute {
                            stopScreenShareInternal(sendRenegotiate = true)
                            onScreenShareStoppedUnexpectedly()
                        }
                    }
                }
                val capturer = ScreenCapturerAndroid(permissionData, callback)
                val helper = SurfaceTextureHelper.create("SkripsiKuScreenCapture", eglBaseContext)
                val source = f.createVideoSource(true)
                capturer.initialize(helper, appContext, source.capturerObserver)

                val width = if (hd) 1280 else 854
                val height = if (hd) 720 else 480
                val fps = if (hd) 20 else 12
                capturer.startCapture(width, height, fps)

                val track = f.createVideoTrack("watch_screen_$myUid", source)
                track.setEnabled(true)

                screenCapturer = capturer
                surfaceTextureHelper = helper
                videoSource = source
                localScreenTrackInternal = track
                isCapturingScreen = true
                _localScreenTrack.value = track
                _isSharingScreen.value = true

                renegotiateAllPeers()
            }.onFailure { err ->
                Log.e(WATCH_RTC_TAG, "Start screen share failed", err)
                stopScreenShareInternal(sendRenegotiate = false)
            }
        }
    }

    fun stopScreenShare() {
        executor.execute {
            stopScreenShareInternal(sendRenegotiate = true)
        }
    }

    private fun stopScreenShareInternal(sendRenegotiate: Boolean) {
        if (isCapturingScreen) {
            runCatching { screenCapturer?.stopCapture() }
            isCapturingScreen = false
        }
        runCatching { screenCapturer?.dispose() }
        screenCapturer = null

        val trackToRemove = localScreenTrackInternal
        if (trackToRemove != null) {
            peerConnections.values.forEach { pc ->
                pc.senders.firstOrNull { it.track()?.id() == trackToRemove.id() }?.let { sender ->
                    runCatching { pc.removeTrack(sender) }
                }
            }
        }
        runCatching { trackToRemove?.dispose() }
        localScreenTrackInternal = null
        _localScreenTrack.value = null
        _isSharingScreen.value = false

        runCatching { videoSource?.dispose() }
        videoSource = null
        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null

        if (sendRenegotiate && peerConnections.isNotEmpty()) {
            renegotiateAllPeers()
        }
    }

    private fun renegotiateAllPeers() {
        val streamIds = listOf("watch_stream_$myUid")
        peerConnections.forEach { (remoteUid, pc) ->
            runCatching {
                val existingTrackIds = pc.senders.mapNotNull { it.track()?.id() }.toSet()
                localAudioTrackInternal?.let { tr ->
                    if (tr.id() !in existingTrackIds) {
                        pc.addTrack(tr, streamIds)
                    }
                }
                localScreenTrackInternal?.let { tr ->
                    if (tr.id() !in existingTrackIds) {
                        pc.addTrack(tr, streamIds)
                    }
                }
                createAndSendOffer(remoteUid, pc)
            }
        }
    }

    fun syncParticipants(activeParticipantUids: List<String>) {
        executor.execute {
            if (isDisposed) return@execute
            ensureFactoryInitialized()
            val remoteSet = activeParticipantUids.filter { it.isNotBlank() && it != myUid }.toSet()
            peerConnections.keys.filter { it !in remoteSet }.forEach { closePeer(it) }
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

    fun handleIncomingSignals(signals: List<WatchRtcSignal>) {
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
                    if (newState == PeerConnection.IceConnectionState.FAILED && myUid > remoteUid) {
                        peerConnections[remoteUid]?.let { createAndSendOffer(remoteUid, it, iceRestart = true) }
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
            override fun onRemoveStream(stream: MediaStream?) {
                executor.execute {
                    remoteVideoMap.remove(remoteUid)
                    _remoteVideoTracks.value = remoteVideoMap.toMap()
                }
            }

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

        val streamIds = listOf("watch_stream_$myUid")
        localAudioTrackInternal?.let { pc.addTrack(it, streamIds) }
        localScreenTrackInternal?.let { pc.addTrack(it, streamIds) }

        peerConnections[remoteUid] = pc
        peerStateMap[remoteUid] = PeerConnection.IceConnectionState.NEW
        _peerStates.value = peerStateMap.toMap()
        return pc
    }

    private fun handleRemoteTrack(remoteUid: String, track: MediaStreamTrack) {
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
            if (iceRestart) mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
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
                    }
                }, desc)
            }

            override fun onCreateFailure(error: String?) {
                makingOfferPeers.remove(remoteUid)
            }
        }, constraints)
    }

    private fun handleOffer(sig: WatchRtcSignal) {
        val remoteUid = sig.fromUid
        val pc = createPeerConnection(remoteUid) ?: return
        val isPolite = myUid < remoteUid
        val hasCollision = makingOfferPeers.contains(remoteUid) ||
            pc.signalingState() != PeerConnection.SignalingState.STABLE

        if (hasCollision && !isPolite) return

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
                            }, answerDesc)
                        }
                    }, mediaConstraints)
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

    private fun handleAnswer(sig: WatchRtcSignal) {
        val pc = peerConnections[sig.fromUid] ?: return
        pc.setRemoteDescription(object : SdpObserverAdapter() {
            override fun onSetSuccess() {
                drainPendingIce(sig.fromUid, pc)
            }
        }, SessionDescription(SessionDescription.Type.ANSWER, sig.sdp))
    }

    private fun handleRemoteIce(sig: WatchRtcSignal) {
        if (sig.candidate.isBlank()) return
        val candidate = IceCandidate(sig.sdpMid, sig.sdpMLineIndex.toInt(), sig.candidate)
        val pc = peerConnections[sig.fromUid]
        if (pc != null && pc.remoteDescription != null) {
            runCatching { pc.addIceCandidate(candidate) }
        } else {
            pendingIceCandidates.getOrPut(sig.fromUid) { mutableListOf() }.add(candidate)
        }
    }

    private fun drainPendingIce(remoteUid: String, pc: PeerConnection) {
        pendingIceCandidates.remove(remoteUid)?.forEach { ice ->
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

    fun dispose() {
        if (isDisposed) return
        isDisposed = true
        executor.execute {
            runCatching {
                peerConnections.keys.toList().forEach { uid ->
                    runCatching { onSendSignal(uid, "HANGUP", "", "", "", 0) }
                    closePeer(uid)
                }
                stopScreenShareInternal(sendRenegotiate = false)
                runCatching { localAudioTrackInternal?.dispose() }
                localAudioTrackInternal = null
                runCatching { audioSource?.dispose() }
                audioSource = null
                runCatching { audioDeviceModule?.release() }
                audioDeviceModule = null
                runCatching { factory?.dispose() }
                factory = null
                runCatching { eglBase.release() }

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
            }.onFailure { Log.w(WATCH_RTC_TAG, "Dispose error", it) }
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
