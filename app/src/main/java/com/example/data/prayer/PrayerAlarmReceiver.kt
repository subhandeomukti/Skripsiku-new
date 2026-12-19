package com.example.data.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val repo = PrayerRepository(context.applicationContext)
                        val settings = repo.getSettingsOnce()
                        val cached = repo.getCachedScheduleOnce()
                        if (settings.remindersEnabled && cached != null) {
                            PrayerScheduler.scheduleAll(context.applicationContext, cached, settings)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            PrayerScheduler.ACTION_PRAYER_REMINDER -> {
                val prayer = PrayerName.fromId(intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER_ID))
                    ?: return
                val timeStr = intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER_TIME).orEmpty()
                val location = intent.getStringExtra(PrayerScheduler.EXTRA_LOCATION).orEmpty().ifBlank { "wilayah Anda" }
                val leadMinutes = intent.getIntExtra(PrayerScheduler.EXTRA_LEAD_MINUTES, 0)
                val adzanEnabled = intent.getBooleanExtra(PrayerScheduler.EXTRA_ADZAN_ENABLED, true)
                val customPath = intent.getStringExtra(PrayerScheduler.EXTRA_CUSTOM_ADZAN_PATH).orEmpty()

                if (leadMinutes == 0 && adzanEnabled) {
                    val started = AdzanPlaybackService.startAdzan(
                        context = context.applicationContext,
                        prayer = prayer,
                        timeStr = timeStr,
                        locationLabel = location,
                        customPath = customPath,
                        isTest = false
                    )
                    if (!started) {
                        PrayerScheduler.showPrayerNotification(
                            context = context.applicationContext,
                            notificationId = prayer.requestCode,
                            title = "Waktu Sholat ${prayer.label} · $timeStr",
                            body = "Telah masuk waktu sholat ${prayer.label} ($location). Ketuk 'Putar Adzan' untuk mendengarkan.",
                            playAdzanPrayer = prayer,
                            prayerTimeStr = timeStr,
                            locationLabel = location,
                            customAdzanPath = customPath
                        )
                    }
                } else {
                    val title = if (leadMinutes > 0) {
                        "$leadMinutes menit menuju ${prayer.label}"
                    } else {
                        "Waktu Sholat ${prayer.label}"
                    }
                    val body = if (leadMinutes > 0) {
                        "Bersiap melaksanakan sholat ${prayer.label} pukul $timeStr ($location)."
                    } else {
                        "Saatnya melaksanakan sholat ${prayer.label} ($location · $timeStr)."
                    }
                    PrayerScheduler.showPrayerNotification(
                        context = context.applicationContext,
                        notificationId = prayer.requestCode,
                        title = title,
                        body = body
                    )
                }

                PrayerScheduler.scheduleNextDayForPrayer(
                    context = context.applicationContext,
                    prayer = prayer,
                    timeStr = timeStr,
                    locationLabel = location,
                    leadMinutes = leadMinutes,
                    adzanEnabled = adzanEnabled,
                    customAdzanPath = customPath,
                    isAdzanOnly = false
                )
            }
            PrayerScheduler.ACTION_ADZAN_TIME -> {
                val prayer = PrayerName.fromId(intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER_ID))
                    ?: return
                val timeStr = intent.getStringExtra(PrayerScheduler.EXTRA_PRAYER_TIME).orEmpty()
                val location = intent.getStringExtra(PrayerScheduler.EXTRA_LOCATION).orEmpty().ifBlank { "wilayah Anda" }
                val customPath = intent.getStringExtra(PrayerScheduler.EXTRA_CUSTOM_ADZAN_PATH).orEmpty()

                val started = AdzanPlaybackService.startAdzan(
                    context = context.applicationContext,
                    prayer = prayer,
                    timeStr = timeStr,
                    locationLabel = location,
                    customPath = customPath,
                    isTest = false
                )
                if (!started) {
                    PrayerScheduler.showPrayerNotification(
                        context = context.applicationContext,
                        notificationId = prayer.requestCode + 100,
                        title = "Waktu Sholat ${prayer.label} · $timeStr",
                        body = "Telah masuk waktu sholat ${prayer.label} ($location). Ketuk 'Putar Adzan' untuk mendengarkan.",
                        playAdzanPrayer = prayer,
                        prayerTimeStr = timeStr,
                        locationLabel = location,
                        customAdzanPath = customPath
                    )
                }
                PrayerScheduler.scheduleNextDayForPrayer(
                    context = context.applicationContext,
                    prayer = prayer,
                    timeStr = timeStr,
                    locationLabel = location,
                    leadMinutes = 0,
                    adzanEnabled = true,
                    customAdzanPath = customPath,
                    isAdzanOnly = true
                )
            }
        }
    }
}
