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
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

class AdzanPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var usingFallbackTone = false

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

        val title = if (isTest) "Tes Adzan (${prayer.label})" else "Adzan ${prayer.label}"
        val body = if (isTest) {
            "Memutar audio adzan untuk pengujian. Ketuk Hentikan untuk berhenti."
        } else {
            val timePart = if (timeStr.isNotBlank()) " · $timeStr" else ""
            "Waktu sholat ${prayer.label} telah tiba ($location$timePart)."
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
            stopPlaybackAndFinish()
            return START_NOT_STICKY
        }

        _playingState.value = title
        acquireWakeLock()
        startAudioPlayback(prayer, customPath, isFallback = false)
        return START_NOT_STICKY
    }

    private fun startAudioPlayback(prayer: PrayerName, customPath: String, isFallback: Boolean) {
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
                startAudioPlayback(prayer, customPath, isFallback = true)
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
                player.prepareAsync()
                player.setOnPreparedListener { mp -> mp.start() }
            } else {
                val source = AdzanAudioManager.resolveSource(this, prayer, customPath)
                if (source.startsWith("http://") || source.startsWith("https://")) {
                    player.setDataSource(source)
                } else {
                    val file = File(source)
                    if (!file.exists()) {
                        startAudioPlayback(prayer, customPath, isFallback = true)
                        return
                    }
                    player.setDataSource(file.absolutePath)
                }
                player.setOnPreparedListener { mp -> mp.start() }
                player.prepareAsync()
            }
        } catch (_: Exception) {
            if (!isFallback) {
                startAudioPlayback(prayer, customPath, isFallback = true)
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

        return NotificationCompat.Builder(this, ADZAN_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_prayer_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(contentPi)
            .addAction(
                R.drawable.ic_prayer_notification,
                "Hentikan",
                stopPi
            )
            .build()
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
        releaseWakeLock()
        _playingState.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releasePlayer()
        releaseWakeLock()
        _playingState.value = null
        super.onDestroy()
    }

    companion object {
        const val ADZAN_CHANNEL_ID = "skripsiku_adzan_channel"
        const val ACTION_PLAY_ADZAN = "com.aistudio.skripsiku.mqzwrk.ACTION_PLAY_ADZAN"
        const val ACTION_STOP_ADZAN = "com.aistudio.skripsiku.mqzwrk.ACTION_STOP_ADZAN"
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_LOCATION = "extra_location"
        const val EXTRA_CUSTOM_PATH = "extra_custom_path"
        const val EXTRA_IS_TEST = "extra_is_test"
        private const val NOTIF_ID = 4201

        private val _playingState = MutableStateFlow<String?>(null)
        val playingState: StateFlow<String?> = _playingState.asStateFlow()

        fun ensureAdzanChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    ADZAN_CHANNEL_ID,
                    "Pemutaran Adzan",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Pemutaran audio adzan otomatis saat waktu sholat tiba."
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 250, 150, 250)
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
        ) {
            ensureAdzanChannel(context)
            val intent = Intent(context, AdzanPlaybackService::class.java).apply {
                action = ACTION_PLAY_ADZAN
                putExtra(EXTRA_PRAYER_ID, prayer.id)
                putExtra(EXTRA_PRAYER_TIME, timeStr)
                putExtra(EXTRA_LOCATION, locationLabel)
                putExtra(EXTRA_CUSTOM_PATH, customPath)
                putExtra(EXTRA_IS_TEST, isTest)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopAdzan(context: Context) {
            val intent = Intent(context, AdzanPlaybackService::class.java).apply {
                action = ACTION_STOP_ADZAN
            }
            runCatching { context.stopService(intent) }
            _playingState.value = null
        }
    }
}
