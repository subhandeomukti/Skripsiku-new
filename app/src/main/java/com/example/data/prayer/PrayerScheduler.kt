package com.example.data.prayer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.TimeZone

object PrayerScheduler {
    const val CHANNEL_ID = "skripsiku_prayer_channel"
    const val ACTION_PRAYER_REMINDER = "com.aistudio.skripsiku.mqzwrk.ACTION_PRAYER_REMINDER"
    const val ACTION_ADZAN_TIME = "com.aistudio.skripsiku.mqzwrk.ACTION_ADZAN_TIME"
    const val EXTRA_PRAYER_ID = "extra_prayer_id"
    const val EXTRA_PRAYER_TIME = "extra_prayer_time"
    const val EXTRA_LOCATION = "extra_location"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
    const val EXTRA_ADZAN_ENABLED = "extra_adzan_enabled"
    const val EXTRA_CUSTOM_ADZAN_PATH = "extra_custom_adzan_path"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat Sholat",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi pengingat waktu sholat harian (KEMENAG RI)."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 150, 300)
                setSound(soundUri, attrs)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
        AdzanPlaybackService.ensureAdzanChannel(context)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun scheduleAll(
        context: Context,
        schedule: DailyPrayerSchedule,
        settings: PrayerSettings
    ) {
        ensureNotificationChannel(context)
        if (!settings.remindersEnabled) {
            cancelAll(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val tz = TimeZone.getTimeZone(schedule.timezone.ifBlank { TimeZone.getDefault().id })
        val lead = settings.leadMinutes.coerceIn(0, 30)

        PrayerName.entries.forEach { prayer ->
            if (!settings.isPrayerEnabled(prayer)) {
                cancelSingle(context, alarmManager, prayer)
                return@forEach
            }
            val timeStr = schedule.timeFor(prayer)
            val baseMillis = PrayerRepository.parseTodayTimeMillis(timeStr, tz, now) ?: return@forEach

            var reminderTrigger = baseMillis - lead * 60_000L
            if (reminderTrigger <= now + 5_000L) {
                reminderTrigger += 24L * 60L * 60L * 1000L
            }
            scheduleTrigger(
                context = context,
                alarmManager = alarmManager,
                action = ACTION_PRAYER_REMINDER,
                requestCode = prayer.requestCode,
                prayer = prayer,
                timeStr = timeStr,
                locationLabel = schedule.locationLabel,
                leadMinutes = lead,
                adzanEnabled = settings.adzanEnabled,
                customAdzanPath = settings.adzanCustomPath,
                triggerMillis = reminderTrigger
            )

            // If user wants a heads-up reminder BEFORE prayer time, schedule a separate exact-time Adzan alarm.
            if (settings.adzanEnabled && lead > 0) {
                var adzanTrigger = baseMillis
                if (adzanTrigger <= now + 5_000L) {
                    adzanTrigger += 24L * 60L * 60L * 1000L
                }
                scheduleTrigger(
                    context = context,
                    alarmManager = alarmManager,
                    action = ACTION_ADZAN_TIME,
                    requestCode = prayer.requestCode + 100,
                    prayer = prayer,
                    timeStr = timeStr,
                    locationLabel = schedule.locationLabel,
                    leadMinutes = 0,
                    adzanEnabled = true,
                    customAdzanPath = settings.adzanCustomPath,
                    triggerMillis = adzanTrigger
                )
            } else {
                cancelByRequestCode(context, alarmManager, ACTION_ADZAN_TIME, prayer.requestCode + 100)
            }
        }
    }

    fun scheduleNextDayForPrayer(
        context: Context,
        prayer: PrayerName,
        timeStr: String,
        locationLabel: String,
        leadMinutes: Int,
        adzanEnabled: Boolean,
        customAdzanPath: String,
        isAdzanOnly: Boolean = false
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val baseMillis = PrayerRepository.parseTodayTimeMillis(timeStr, TimeZone.getDefault(), now) ?: return
        val effectiveLead = if (isAdzanOnly) 0 else leadMinutes.coerceIn(0, 30)
        var triggerMillis = baseMillis - effectiveLead * 60_000L
        while (triggerMillis <= now + 60_000L) {
            triggerMillis += 24L * 60L * 60L * 1000L
        }
        scheduleTrigger(
            context = context,
            alarmManager = alarmManager,
            action = if (isAdzanOnly) ACTION_ADZAN_TIME else ACTION_PRAYER_REMINDER,
            requestCode = if (isAdzanOnly) prayer.requestCode + 100 else prayer.requestCode,
            prayer = prayer,
            timeStr = timeStr,
            locationLabel = locationLabel,
            leadMinutes = effectiveLead,
            adzanEnabled = adzanEnabled,
            customAdzanPath = customAdzanPath,
            triggerMillis = triggerMillis
        )
    }

    private fun scheduleTrigger(
        context: Context,
        alarmManager: AlarmManager,
        action: String,
        requestCode: Int,
        prayer: PrayerName,
        timeStr: String,
        locationLabel: String,
        leadMinutes: Int,
        adzanEnabled: Boolean,
        customAdzanPath: String,
        triggerMillis: Long
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_PRAYER_ID, prayer.id)
            putExtra(EXTRA_PRAYER_TIME, timeStr)
            putExtra(EXTRA_LOCATION, locationLabel)
            putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
            putExtra(EXTRA_ADZAN_ENABLED, adzanEnabled)
            putExtra(EXTRA_CUSTOM_ADZAN_PATH, customAdzanPath)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val showPi = PendingIntent.getActivity(
            context,
            requestCode + 500,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                // setAlarmClock ensures prompt wakeup in Doze mode and allows immediate Adzan FGS playback
                val alarmInfo = AlarmManager.AlarmClockInfo(triggerMillis, showPi)
                alarmManager.setAlarmClock(alarmInfo, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            }
        } catch (_: SecurityException) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pi)
            }
        }
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        PrayerName.entries.forEach { prayer ->
            cancelSingle(context, alarmManager, prayer)
        }
    }

    private fun cancelSingle(context: Context, alarmManager: AlarmManager, prayer: PrayerName) {
        cancelByRequestCode(context, alarmManager, ACTION_PRAYER_REMINDER, prayer.requestCode)
        cancelByRequestCode(context, alarmManager, ACTION_ADZAN_TIME, prayer.requestCode + 100)
    }

    private fun cancelByRequestCode(
        context: Context,
        alarmManager: AlarmManager,
        action: String,
        requestCode: Int
    ) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            this.action = action
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }

    fun showPrayerNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        playAdzanPrayer: PrayerName? = null,
        prayerTimeStr: String = "",
        locationLabel: String = "",
        customAdzanPath: String = ""
    ) {
        ensureNotificationChannel(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_prayer_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPi)

        if (playAdzanPrayer != null) {
            val playIntent = Intent(context, AdzanPlaybackService::class.java).apply {
                action = AdzanPlaybackService.ACTION_PLAY_ADZAN
                putExtra(AdzanPlaybackService.EXTRA_PRAYER_ID, playAdzanPrayer.id)
                putExtra(AdzanPlaybackService.EXTRA_PRAYER_TIME, prayerTimeStr)
                putExtra(AdzanPlaybackService.EXTRA_LOCATION, locationLabel)
                putExtra(AdzanPlaybackService.EXTRA_CUSTOM_PATH, customAdzanPath)
                putExtra(AdzanPlaybackService.EXTRA_IS_TEST, false)
            }
            val playPi = PendingIntent.getService(
                context,
                notificationId + 50,
                playIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(
                R.drawable.ic_prayer_notification,
                "Putar Adzan",
                playPi
            )
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun sendTestNotification(context: Context, city: String) {
        showPrayerNotification(
            context = context,
            notificationId = 4199,
            title = "Tes Pengingat Sholat SkripsiKu",
            body = "Notifikasi aktif untuk wilayah $city (metode KEMENAG RI). Istirahat sejenak dari menulis saat adzan tiba."
        )
    }
}
