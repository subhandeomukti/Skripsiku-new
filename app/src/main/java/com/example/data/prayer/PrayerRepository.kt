package com.example.data.prayer

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

private val Context.prayerDataStore by preferencesDataStore(name = "skripsiku_prayer_prefs")

class PrayerRepository(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val keyEnabled = booleanPreferencesKey("prayer_reminders_enabled")
    private val keyAdzanEnabled = booleanPreferencesKey("prayer_adzan_enabled")
    private val keyAdzanCustomName = stringPreferencesKey("prayer_adzan_custom_name")
    private val keyAdzanCustomPath = stringPreferencesKey("prayer_adzan_custom_path")
    private val keyCity = stringPreferencesKey("prayer_city")
    private val keyUseCoords = booleanPreferencesKey("prayer_use_coords")
    private val keyLat = doublePreferencesKey("prayer_lat")
    private val keyLon = doublePreferencesKey("prayer_lon")
    private val keyLeadMinutes = intPreferencesKey("prayer_lead_minutes")
    private val keyEnabledPrayers = stringSetPreferencesKey("prayer_enabled_set")

    private val keyCachedDate = stringPreferencesKey("prayer_cached_date")
    private val keyCachedGregorian = stringPreferencesKey("prayer_cached_gregorian")
    private val keyCachedHijri = stringPreferencesKey("prayer_cached_hijri")
    private val keyCachedLocation = stringPreferencesKey("prayer_cached_location")
    private val keyCachedTimezone = stringPreferencesKey("prayer_cached_timezone")
    private val keyCachedImsak = stringPreferencesKey("prayer_cached_imsak")
    private val keyCachedSunrise = stringPreferencesKey("prayer_cached_sunrise")
    private val keyCachedSubuh = stringPreferencesKey("prayer_cached_subuh")
    private val keyCachedDzuhur = stringPreferencesKey("prayer_cached_dzuhur")
    private val keyCachedAshar = stringPreferencesKey("prayer_cached_ashar")
    private val keyCachedMaghrib = stringPreferencesKey("prayer_cached_maghrib")
    private val keyCachedIsya = stringPreferencesKey("prayer_cached_isya")

    private val defaultEnabledSet = PrayerName.entries.map { it.id }.toSet()

    val settingsFlow: Flow<PrayerSettings> = context.prayerDataStore.data.map { prefs ->
        PrayerSettings(
            remindersEnabled = prefs[keyEnabled] ?: false,
            adzanEnabled = prefs[keyAdzanEnabled] ?: true,
            adzanCustomName = prefs[keyAdzanCustomName].orEmpty(),
            adzanCustomPath = prefs[keyAdzanCustomPath].orEmpty(),
            city = prefs[keyCity]?.takeIf { it.isNotBlank() } ?: "Jakarta",
            useCoordinates = prefs[keyUseCoords] ?: false,
            latitude = prefs[keyLat] ?: 0.0,
            longitude = prefs[keyLon] ?: 0.0,
            leadMinutes = prefs[keyLeadMinutes] ?: 0,
            enabledPrayers = prefs[keyEnabledPrayers] ?: defaultEnabledSet
        )
    }

    val cachedScheduleFlow: Flow<DailyPrayerSchedule?> = context.prayerDataStore.data.map { prefs ->
        val dateIso = prefs[keyCachedDate].orEmpty()
        val subuh = prefs[keyCachedSubuh].orEmpty()
        val dzuhur = prefs[keyCachedDzuhur].orEmpty()
        val ashar = prefs[keyCachedAshar].orEmpty()
        val maghrib = prefs[keyCachedMaghrib].orEmpty()
        val isya = prefs[keyCachedIsya].orEmpty()
        if (dateIso.isBlank() || subuh.isBlank() || dzuhur.isBlank() ||
            ashar.isBlank() || maghrib.isBlank() || isya.isBlank()
        ) {
            null
        } else {
            DailyPrayerSchedule(
                dateIso = dateIso,
                gregorianLabel = prefs[keyCachedGregorian].orEmpty(),
                hijriLabel = prefs[keyCachedHijri].orEmpty(),
                locationLabel = prefs[keyCachedLocation].orEmpty(),
                timezone = prefs[keyCachedTimezone].orEmpty().ifBlank { TimeZone.getDefault().id },
                imsak = prefs[keyCachedImsak].orEmpty(),
                sunrise = prefs[keyCachedSunrise].orEmpty(),
                times = mapOf(
                    PrayerName.SUBUH to subuh,
                    PrayerName.DZUHUR to dzuhur,
                    PrayerName.ASHAR to ashar,
                    PrayerName.MAGHRIB to maghrib,
                    PrayerName.ISYA to isya
                )
            )
        }
    }

    suspend fun getSettingsOnce(): PrayerSettings = settingsFlow.first()

    suspend fun getCachedScheduleOnce(): DailyPrayerSchedule? = cachedScheduleFlow.first()

    suspend fun saveSettings(settings: PrayerSettings) {
        context.prayerDataStore.edit { prefs ->
            prefs[keyEnabled] = settings.remindersEnabled
            prefs[keyAdzanEnabled] = settings.adzanEnabled
            prefs[keyAdzanCustomName] = settings.adzanCustomName
            prefs[keyAdzanCustomPath] = settings.adzanCustomPath
            prefs[keyCity] = settings.city.trim().ifBlank { "Jakarta" }
            prefs[keyUseCoords] = settings.useCoordinates
            prefs[keyLat] = settings.latitude
            prefs[keyLon] = settings.longitude
            prefs[keyLeadMinutes] = settings.leadMinutes.coerceIn(0, 30)
            prefs[keyEnabledPrayers] = settings.enabledPrayers
        }
    }

    suspend fun fetchAndCacheSchedule(settings: PrayerSettings): Result<DailyPrayerSchedule> =
        withContext(Dispatchers.IO) {
            try {
                // Method 20 = Kementerian Agama Republik Indonesia (KEMENAG RI)
                val url = if (settings.useCoordinates && (settings.latitude != 0.0 || settings.longitude != 0.0)) {
                    val lat = String.format(Locale.US, "%.5f", settings.latitude)
                    val lon = String.format(Locale.US, "%.5f", settings.longitude)
                    "https://api.aladhan.com/v1/timings?latitude=$lat&longitude=$lon&method=20"
                } else {
                    val cityEncoded = URLEncoder.encode(settings.city.trim().ifBlank { "Jakarta" }, "UTF-8")
                    "https://api.aladhan.com/v1/timingsByCity?city=$cityEncoded&country=Indonesia&method=20"
                }

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Gagal memuat jadwal sholat (HTTP ${resp.code}). Periksa nama kota atau koneksi internet.")
                        )
                    }
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext Result.failure(IllegalStateException("Respon jadwal sholat kosong."))
                    }
                    val root = JSONObject(body)
                    val data = root.optJSONObject("data")
                        ?: return@withContext Result.failure(IllegalStateException("Format jadwal sholat tidak dikenali."))
                    val timings = data.optJSONObject("timings")
                        ?: return@withContext Result.failure(IllegalStateException("Data waktu sholat tidak tersedia."))
                    val dateObj = data.optJSONObject("date")
                    val metaObj = data.optJSONObject("meta")

                    fun cleanTime(raw: String): String {
                        val trimmed = raw.trim().substringBefore(" ")
                        return if (Regex("^\\d{2}:\\d{2}$").matches(trimmed)) trimmed else raw.trim()
                    }

                    val gregorianObj = dateObj?.optJSONObject("gregorian")
                    val hijriObj = dateObj?.optJSONObject("hijri")
                    val gregorianLabel = buildString {
                        val day = gregorianObj?.optString("day").orEmpty()
                        val month = gregorianObj?.optJSONObject("month")?.optString("en").orEmpty()
                        val year = gregorianObj?.optString("year").orEmpty()
                        if (day.isNotBlank()) append("$day $month $year".trim())
                    }.ifBlank { todayIso() }

                    val hijriLabel = buildString {
                        val day = hijriObj?.optString("day").orEmpty()
                        val month = hijriObj?.optJSONObject("month")?.optString("en").orEmpty()
                        val year = hijriObj?.optString("year").orEmpty()
                        if (day.isNotBlank()) append("$day $month $year H".trim())
                    }

                    val tz = metaObj?.optString("timezone").orEmpty().ifBlank { TimeZone.getDefault().id }
                    val locationLabel = if (settings.useCoordinates) {
                        settings.city.ifBlank { "Lokasi GPS" }
                    } else {
                        settings.city.trim().ifBlank { "Jakarta" }
                    }

                    val times = mapOf(
                        PrayerName.SUBUH to cleanTime(timings.optString("Fajr")),
                        PrayerName.DZUHUR to cleanTime(timings.optString("Dhuhr")),
                        PrayerName.ASHAR to cleanTime(timings.optString("Asr")),
                        PrayerName.MAGHRIB to cleanTime(timings.optString("Maghrib")),
                        PrayerName.ISYA to cleanTime(timings.optString("Isha"))
                    )
                    if (times.values.any { it.isBlank() || !it.contains(":") }) {
                        return@withContext Result.failure(IllegalStateException("Jadwal sholat dari server belum lengkap."))
                    }

                    val schedule = DailyPrayerSchedule(
                        dateIso = todayIso(tz),
                        gregorianLabel = gregorianLabel,
                        hijriLabel = hijriLabel,
                        locationLabel = locationLabel,
                        timezone = tz,
                        imsak = cleanTime(timings.optString("Imsak")),
                        sunrise = cleanTime(timings.optString("Sunrise")),
                        times = times
                    )
                    saveCachedSchedule(schedule)
                    Result.success(schedule)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.localizedMessage ?: "Tidak dapat terhubung ke server jadwal sholat.",
                        e
                    )
                )
            }
        }

    private suspend fun saveCachedSchedule(schedule: DailyPrayerSchedule) {
        context.prayerDataStore.edit { prefs ->
            prefs[keyCachedDate] = schedule.dateIso
            prefs[keyCachedGregorian] = schedule.gregorianLabel
            prefs[keyCachedHijri] = schedule.hijriLabel
            prefs[keyCachedLocation] = schedule.locationLabel
            prefs[keyCachedTimezone] = schedule.timezone
            prefs[keyCachedImsak] = schedule.imsak
            prefs[keyCachedSunrise] = schedule.sunrise
            prefs[keyCachedSubuh] = schedule.timeFor(PrayerName.SUBUH)
            prefs[keyCachedDzuhur] = schedule.timeFor(PrayerName.DZUHUR)
            prefs[keyCachedAshar] = schedule.timeFor(PrayerName.ASHAR)
            prefs[keyCachedMaghrib] = schedule.timeFor(PrayerName.MAGHRIB)
            prefs[keyCachedIsya] = schedule.timeFor(PrayerName.ISYA)
        }
    }

    companion object {
        fun todayIso(tzId: String = TimeZone.getDefault().id): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone(tzId)
            return fmt.format(Date())
        }

        fun computeNextPrayer(
            schedule: DailyPrayerSchedule,
            nowMillis: Long = System.currentTimeMillis()
        ): NextPrayerInfo? {
            val tz = TimeZone.getTimeZone(schedule.timezone.ifBlank { TimeZone.getDefault().id })
            for (prayer in PrayerName.entries) {
                val timeStr = schedule.timeFor(prayer)
                val target = parseTodayTimeMillis(timeStr, tz, nowMillis) ?: continue
                if (target > nowMillis) {
                    return NextPrayerInfo(
                        prayer = prayer,
                        timeText = timeStr,
                        isTomorrow = false,
                        remainingMillis = target - nowMillis
                    )
                }
            }
            val subuhStr = schedule.timeFor(PrayerName.SUBUH)
            val tomorrowTarget = parseTodayTimeMillis(subuhStr, tz, nowMillis)?.let { it + 24L * 60L * 60L * 1000L }
                ?: return null
            return NextPrayerInfo(
                prayer = PrayerName.SUBUH,
                timeText = subuhStr,
                isTomorrow = true,
                remainingMillis = (tomorrowTarget - nowMillis).coerceAtLeast(0L)
            )
        }

        fun parseTodayTimeMillis(timeStr: String, tz: TimeZone, nowMillis: Long): Long? {
            val parts = timeStr.trim().substringBefore(" ").split(":")
            if (parts.size < 2) return null
            val hour = parts[0].toIntOrNull() ?: return null
            val minute = parts[1].toIntOrNull() ?: return null
            val cal = Calendar.getInstance(tz).apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return cal.timeInMillis
        }

        fun formatCountdown(remainingMillis: Long): String {
            val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return when {
                hours > 0L -> String.format(Locale.US, "%d jam %02d mnt %02d dtk", hours, minutes, seconds)
                minutes > 0L -> String.format(Locale.US, "%d mnt %02d dtk", minutes, seconds)
                else -> String.format(Locale.US, "%d detik", seconds)
            }
        }
    }
}
