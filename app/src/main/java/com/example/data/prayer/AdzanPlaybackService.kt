package com.example.data.prayer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AdzanPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null
    private var usingFallbackTone = false

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> stopPlaybackAndFinish()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> runCatching { mediaPlayer?.pause() }
            AudioManager.AUDIOFOCUS_GAIN -> runCatching { mediaPlayer?.start() }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_PLAY_ADZAN
        if (action == ACTION_STOP_ADZAN) {
            stopPlaybackAndFinish()
            return START_NOT_STICKY
        }

        val prayerId = intent?.getStringExtra(EXTRA_PRAYER_ID)
        val prayer = PrayerName.fromId(prayerId) ?: PrayerName.DZUHUR
        val timeStr = intent?.getStringExtra(EXTRA_PRAYER_TIME).orEmpty()
        val location = intent?.getStringExtra(EXTRA_LOCATION).orEmpty().ifBlank { "wilayah Anda" }
        val customPath = intent?.getStringExtra(EXTRA_CUSTOM_PATH).orEmpty()
        val isTest = intent?.getBooleanExtra(EXTRA_IS_TEST, false) ?: false

        val timeSuffix = if (timeStr.isNotBlank()) " · $timeStr" else ""
        val title = if (isTest) {
            "Tes Adzan Makkah (${prayer.label})"
        } else {
            "Waktu Sholat ${prayer.label}$timeSuffix"
        }
        val body = if (isTest) {
            "Suara Adzan Makkah sedang diputar. Ketuk 'Hentikan Adzan' untuk mematikan."
        } else {
            "Telah masuk waktu sholat ${prayer.label} ($location). Suara Adzan sedang diputar — ketuk 'Hentikan Adzan' untuk berhenti."
        }

        ensureAdzanChannel(this)
        val notif = buildNotification(title, body)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIF_ID, notif)
            }
        } catch (_: Exception) {
            // Still ensure user sees a notification with a play/open action if FGS start fails
            runCatching {
                NotificationManagerCompat.from(this).notify(NOTIF_ID, notif)
            }
            stopPlaybackAndFinish()
            return START_NOT_STICKY
        }

        _playingState.value = title
        acquireWakeLock()
        requestAudioFocus()
        startAudioPlayback(customPath = customPath, isFallback = false)
        return START_NOT_STICKY
    }

    private fun startAudioPlayback(customPath: String, isFallback: Boolean) {
        releasePlayer()
        usingFallbackTone = isFallback

        val player = MediaPlayer()
        mediaPlayer = player

        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        player.setAudioAttributes(audioAttrs)
        player.setOnCompletionListener {
            stopPlaybackAndFinish()
        }
        player.setOnErrorListener { _, _, _ ->
            if (!usingFallbackTone) {
                startAudioPlayback(customPath = "", isFallback = true)
            } else {
                stopPlaybackAndFinish()
            }
            true
        }

        try {
            if (isFallback) {
                val toneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                if (toneUri == null) {
                    stopPlaybackAndFinish()
                    return
                }
                player.setDataSource(this, toneUri)
                player.isLooping = false
                player.setOnPreparedListener { mp -> mp.start() }
                player.prepareAsync()
            } else {
                val customFile = AdzanAudioManager.resolveCustomFile(customPath)
                if (customFile != null) {
                    player.setDataSource(customFile.absolutePath)
                } else {
                    val afd = resources.openRawResourceFd(AdzanAudioManager.bundledRawResId)
                        ?: run {
                            startAudioPlayback(customPath = "", isFallback = true)
                            return
                        }
                    afd.use {
                        player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                    }
                }
                player.isLooping = false
                player.setOnPreparedListener { mp -> mp.start() }
                player.prepareAsync()
            }
        } catch (_: Exception) {
            if (!isFallback) {
                startAudioPlayback(customPath = "", isFallback = true)
            } else {
                stopPlaybackAndFinish()
            }
        }
    }

    private fun buildNotification(title: String, body: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            this,
            NOTIF_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AdzanPlaybackService::class.java).apply {
            action = ACTION_STOP_ADZAN
        }
        val stopPi = PendingIntent.getService(
            this,
            NOTIF_ID + 1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deletePi = PendingIntent.getService(
            this,
            NOTIF_ID + 2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ADZAN_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_prayer_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(false)
            .setAutoCancel(false)
            .setContentIntent(contentPi)
            .setDeleteIntent(deletePi)
            .addAction(
                R.drawable.ic_prayer_notification,
                "Hentikan Adzan",
                stopPi
            )
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun requestAudioFocus() {
        val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager = am
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            audioFocusRequest = req
            runCatching { am.requestAudioFocus(req) }
        } else {
            @Suppress("DEPRECATION")
            runCatching {
                am.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { req ->
                runCatching { am.abandonAudioFocusRequest(req) }
            }
            audioFocusRequest = null
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(audioFocusListener) }
        }
    }

    private fun acquireWakeLock() {
        releaseWakeLock()
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SkripsiKu:AdzanWakeLock").apply {
            setReferenceCounted(false)
            acquire(5 * 60 * 1000L)
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    private fun releasePlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
    }

    private fun stopPlaybackAndFinish() {
        releasePlayer()
        abandonAudioFocus()
        releaseWakeLock()
        _playingState.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        runCatching {
            NotificationManagerCompat.from(this).cancel(NOTIF_ID)
        }
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        abandonAudioFocus()
        releaseWakeLock()
        _playingState.value = null
        runCatching {
            NotificationManagerCompat.from(this).cancel(NOTIF_ID)
        }
        super.onDestroy()
    }

    companion object {
        // Fresh v2 channel ID ensures IMPORTANCE_HIGH & muted channel beep take effect cleanly
        const val ADZAN_CHANNEL_ID = "skripsiku_adzan_channel_v2"
        const val ACTION_PLAY_ADZAN = "com.aistudio.skripsiku.mqzwrk.ACTION_PLAY_ADZAN"
        const val ACTION_STOP_ADZAN = "com.aistudio.skripsiku.mqzwrk.ACTION_STOP_ADZAN"
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_LOCATION = "extra_location"
        const val EXTRA_CUSTOM_PATH = "extra_custom_path"
        const val EXTRA_IS_TEST = "extra_is_test"
        const val NOTIF_ID = 4201

        private val _playingState = MutableStateFlow<String?>(null)
        val playingState: StateFlow<String?> = _playingState.asStateFlow()

        fun ensureAdzanChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    ADZAN_CHANNEL_ID,
                    "Notifikasi & Suara Adzan",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Menampilkan notifikasi langsung dan memutar Adzan Makkah saat waktu sholat tiba."
                    // Mute channel beep so only the full Adzan MP3 plays cleanly without overlapping sound
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 350, 200, 350)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.createNotificationChannel(channel)
            }
        }

        fun startAdzan(
            context: Context,
            prayer: PrayerName,
            timeStr: String,
            locationLabel: String,
            customPath: String,
            isTest: Boolean = false
        ): Boolean {
            ensureAdzanChannel(context)
            val intent = Intent(context, AdzanPlaybackService::class.java).apply {
                action = ACTION_PLAY_ADZAN
                putExtra(EXTRA_PRAYER_ID, prayer.id)
                putExtra(EXTRA_PRAYER_TIME, timeStr)
                putExtra(EXTRA_LOCATION, locationLabel)
                putExtra(EXTRA_CUSTOM_PATH, customPath)
                putExtra(EXTRA_IS_TEST, isTest)
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        fun stopAdzan(context: Context) {
            val intent = Intent(context, AdzanPlaybackService::class.java).apply {
                action = ACTION_STOP_ADZAN
            }
            runCatching { context.stopService(intent) }
            runCatching { NotificationManagerCompat.from(context).cancel(NOTIF_ID) }
            _playingState.value = null
        }
    }
}
