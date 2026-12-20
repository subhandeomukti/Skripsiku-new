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
    private val keyMinuteOffset = intPreferencesKey("prayer_minute_offset")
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
    private val keyCachedSource = stringPreferencesKey("prayer_cached_source")

    private val defaultEnabledSet = PrayerName.entries.map { it.id }.toSet()

    val settingsFlow: Flow<PrayerSettings> = context.prayerDataStore.data.map { prefs ->
        PrayerSettings(
            remindersEnabled = prefs[keyEnabled] ?: true,
            adzanEnabled = prefs[keyAdzanEnabled] ?: true,
            adzanCustomName = prefs[keyAdzanCustomName].orEmpty(),
            adzanCustomPath = prefs[keyAdzanCustomPath].orEmpty(),
            city = prefs[keyCity]?.takeIf { it.isNotBlank() } ?: "Jakarta",
            useCoordinates = prefs[keyUseCoords] ?: false,
            latitude = prefs[keyLat] ?: 0.0,
            longitude = prefs[keyLon] ?: 0.0,
            leadMinutes = prefs[keyLeadMinutes] ?: 0,
            minuteOffset = (prefs[keyMinuteOffset] ?: 0).coerceIn(-10, 10),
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
                ),
                sourceTag = prefs[keyCachedSource].orEmpty()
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
            prefs[keyMinuteOffset] = settings.minuteOffset.coerceIn(-10, 10)
            prefs[keyEnabledPrayers] = settings.enabledPrayers
        }
    }

    suspend fun fetchAndCacheSchedule(settings: PrayerSettings): Result<DailyPrayerSchedule> =
        withContext(Dispatchers.IO) {
            try {
                // 1) Sumber utama: Bimas Islam KEMENAG RI via MyQuran API v2 (identik dengan aplikasi Al-Quran Indonesia)
                val official = fetchFromMyQuranKemenag(settings)
                if (official != null) {
                    saveCachedSchedule(official)
                    return@withContext Result.success(official)
                }

                // 2) Cadangan: AlAdhan API method=20 (KEMENAG RI) dengan tanggal lokal + ihtiyat resmi
                //    Imsak+2, Fajr+2, Sunrise+0, Dhuhr+2, Asr+2, Maghrib+3, Sunset+0, Isha+2, Midnight+0
                val fallback = fetchFromAlAdhanTuned(settings)
                if (fallback.isSuccess) {
                    saveCachedSchedule(fallback.getOrThrow())
                }
                fallback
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

    private fun fetchFromMyQuranKemenag(settings: PrayerSettings): DailyPrayerSchedule? {
        val rawCity = settings.city.trim().ifBlank { "Jakarta" }
        val normalized = normalizeCityQuery(rawCity)
        if (normalized.keyword.length < 3 || normalized.keyword.equals("lokasi gps", ignoreCase = true)) {
            return null
        }

        val candidates = listOf(normalized.keyword, rawCity)
            .map { it.trim() }
            .filter { it.length >= 3 }
            .distinctBy { it.lowercase() }

        var matchedId = ""
        var matchedLokasi = ""
        var matchedDaerah = ""
        for (kw in candidates) {
            val encoded = URLEncoder.encode(kw, "UTF-8").replace("+", "%20")
            val searchUrl = "https://api.myquran.com/v2/sholat/kota/cari/$encoded"
            val found = runCatching {
                val req = Request.Builder().url(searchUrl).header("Accept", "application/json").build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val root = JSONObject(resp.body?.string().orEmpty())
                    if (!root.optBoolean("status", false)) return@runCatching null
                    val arr = root.optJSONArray("data") ?: return@runCatching null
                    if (arr.length() == 0) return@runCatching null
                    pickBestCityMatch(arr, normalized)
                }
            }.getOrNull()
            if (found != null) {
                matchedId = found.first
                matchedLokasi = found.second
                matchedDaerah = found.third
                break
            }
        }
        if (matchedId.isBlank()) return null

        val initialTzId = resolveIndonesianTimezone(matchedDaerah, matchedLokasi)
        val initialDateIso = todayIso(initialTzId)
        val firstPayload = fetchMyQuranJadwalPayload(matchedId, initialDateIso) ?: return null
        val actualDaerah = firstPayload.optString("daerah").trim().ifBlank { matchedDaerah }
        val tzId = resolveIndonesianTimezone(actualDaerah, matchedLokasi)
        val dateIso = todayIso(tzId)
        val data = if (dateIso != initialDateIso) {
            fetchMyQuranJadwalPayload(matchedId, dateIso) ?: firstPayload
        } else {
            firstPayload
        }
        val jadwal = data.optJSONObject("jadwal") ?: return null

        val subuh = cleanClock(jadwal.optString("subuh"))
        val dzuhur = cleanClock(jadwal.optString("dzuhur"))
        val ashar = cleanClock(jadwal.optString("ashar"))
        val maghrib = cleanClock(jadwal.optString("maghrib"))
        val isya = cleanClock(jadwal.optString("isya"))
        val times = mapOf(
            PrayerName.SUBUH to subuh,
            PrayerName.DZUHUR to dzuhur,
            PrayerName.ASHAR to ashar,
            PrayerName.MAGHRIB to maghrib,
            PrayerName.ISYA to isya
        )
        if (times.values.any { it.isBlank() || !it.contains(":") }) return null

        val gregorianLabel = jadwal.optString("tanggal").trim().ifBlank { dateIso }
        val hijriLabel = fetchMyQuranHijriLabel(dateIso)
        val prettyLocation = formatPrettyLokasi(matchedLokasi, rawCity)

        return DailyPrayerSchedule(
            dateIso = dateIso,
            gregorianLabel = gregorianLabel,
            hijriLabel = hijriLabel,
            locationLabel = prettyLocation,
            timezone = tzId,
            imsak = cleanClock(jadwal.optString("imsak")),
            sunrise = cleanClock(jadwal.optString("terbit")),
            times = times,
            sourceTag = SOURCE_MYQURAN_KEMENAG
        )
    }

    private fun fetchMyQuranJadwalPayload(cityId: String, dateIso: String): JSONObject? {
        val scheduleUrl = "https://api.myquran.com/v2/sholat/jadwal/$cityId/$dateIso"
        val req = Request.Builder().url(scheduleUrl).header("Accept", "application/json").build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val root = JSONObject(resp.body?.string().orEmpty())
                if (!root.optBoolean("status", false)) return@runCatching null
                root.optJSONObject("data")
            }
        }.getOrNull()
    }

    private fun fetchMyQuranHijriLabel(dateIso: String): String = runCatching {
        val url = "https://api.myquran.com/v2/cal/hijr/$dateIso"
        val req = Request.Builder().url(url).header("Accept", "application/json").build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching ""
            val root = JSONObject(resp.body?.string().orEmpty())
            val dateArr = root.optJSONObject("data")?.optJSONArray("date") ?: return@runCatching ""
            // Format array: [hariMasehi, tanggalHijriah, tahunMasehi]
            val hijriText = dateArr.optString(1).trim()
            if (hijriText.isNotBlank()) "$hijriText" else ""
        }
    }.getOrDefault("")

    private fun fetchFromAlAdhanTuned(settings: PrayerSettings): Result<DailyPrayerSchedule> {
        val localTz = TimeZone.getDefault().id
        val localDateParam = todayDdMmYyyy(localTz)
        // Ihtiyat standar KEMENAG RI: Imsak+2, Fajr+2, Sunrise+0, Dhuhr+2, Asr+2, Maghrib+3, Sunset+0, Isha+2, Midnight+0
        val tune = "2,2,0,2,2,3,0,2,0"
        val url = if (settings.useCoordinates && (settings.latitude != 0.0 || settings.longitude != 0.0)) {
            val lat = String.format(Locale.US, "%.5f", settings.latitude)
            val lon = String.format(Locale.US, "%.5f", settings.longitude)
            "https://api.aladhan.com/v1/timings/$localDateParam?latitude=$lat&longitude=$lon&method=20&tune=$tune"
        } else {
            val cityEncoded = URLEncoder.encode(settings.city.trim().ifBlank { "Jakarta" }, "UTF-8")
            "https://api.aladhan.com/v1/timingsByCity/$localDateParam?city=$cityEncoded&country=Indonesia&method=20&tune=$tune"
        }

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                return Result.failure(
                    IllegalStateException("Gagal memuat jadwal sholat (HTTP ${resp.code}). Periksa nama kota atau koneksi internet.")
                )
            }
            val body = resp.body?.string().orEmpty()
            if (body.isBlank()) {
                return Result.failure(IllegalStateException("Respon jadwal sholat kosong."))
            }
            val root = JSONObject(body)
            val data = root.optJSONObject("data")
                ?: return Result.failure(IllegalStateException("Format jadwal sholat tidak dikenali."))
            val timings = data.optJSONObject("timings")
                ?: return Result.failure(IllegalStateException("Data waktu sholat tidak tersedia."))
            val dateObj = data.optJSONObject("date")
            val metaObj = data.optJSONObject("meta")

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

            val tz = metaObj?.optString("timezone").orEmpty().ifBlank { localTz }
            val locationLabel = if (settings.useCoordinates) {
                settings.city.ifBlank { "Lokasi GPS" }
            } else {
                settings.city.trim().ifBlank { "Jakarta" }
            }

            val times = mapOf(
                PrayerName.SUBUH to cleanClock(timings.optString("Fajr")),
                PrayerName.DZUHUR to cleanClock(timings.optString("Dhuhr")),
                PrayerName.ASHAR to cleanClock(timings.optString("Asr")),
                PrayerName.MAGHRIB to cleanClock(timings.optString("Maghrib")),
                PrayerName.ISYA to cleanClock(timings.optString("Isha"))
            )
            if (times.values.any { it.isBlank() || !it.contains(":") }) {
                return Result.failure(IllegalStateException("Jadwal sholat dari server belum lengkap."))
            }

            return Result.success(
                DailyPrayerSchedule(
                    dateIso = todayIso(tz),
                    gregorianLabel = gregorianLabel,
                    hijriLabel = hijriLabel,
                    locationLabel = locationLabel,
                    timezone = tz,
                    imsak = cleanClock(timings.optString("Imsak")),
                    sunrise = cleanClock(timings.optString("Sunrise")),
                    times = times,
                    sourceTag = SOURCE_ALADHAN_TUNED
                )
            )
        }
    }

    private data class NormalizedCityQuery(
        val keyword: String,
        val preferKab: Boolean,
        val preferKota: Boolean
    )

    private fun normalizeCityQuery(raw: String): NormalizedCityQuery {
        val lower = raw.trim().substringBefore(",").lowercase()
        val preferKab = lower.startsWith("kabupaten ") ||
            lower.startsWith("kab. ") ||
            lower.startsWith("kab ") ||
            lower.contains("regency")
        val preferKota = lower.startsWith("kota ") || lower.endsWith(" city")
        var stripped = lower
            .removePrefix("kabupaten ")
            .removePrefix("kab. ")
            .removePrefix("kab ")
            .removePrefix("regency of ")
            .removePrefix("city of ")
            .removePrefix("kota administrasi ")
            .removePrefix("kotamadya ")
            .removePrefix("kota ")
            .removePrefix("kecamatan ")
            .removePrefix("kec. ")
            .removePrefix("daerah khusus ibukota ")
            .removePrefix("dki ")
            .removePrefix("daerah istimewa ")
            .removeSuffix(" regency")
            .removeSuffix(" city")
            .replace(Regex("\\b(pusat|utara|selatan|timur|barat)\\b"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (stripped == "jakarta" || lower.contains("jakarta")) {
            stripped = "jakarta"
        }
        return NormalizedCityQuery(
            keyword = stripped.ifBlank { lower },
            preferKab = preferKab,
            preferKota = preferKota || stripped == "jakarta"
        )
    }

    private fun pickBestCityMatch(
        arr: org.json.JSONArray,
        query: NormalizedCityQuery
    ): Triple<String, String, String>? {
        val kw = query.keyword.lowercase()
        var bestScore = Int.MIN_VALUE
        var best: Triple<String, String, String>? = null
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            val lokasi = obj.optString("lokasi").trim()
            val daerah = obj.optString("daerah").trim()
            if (id.isBlank() || lokasi.isBlank()) continue
            val lokLower = lokasi.lowercase()
            var score = 0
            if (lokLower == "kota $kw") score += 40
            if (lokLower == "kab. $kw") score += 35
            if (lokLower.contains(kw)) score += 20
            if (query.preferKota && lokLower.startsWith("kota ")) score += 25
            if (query.preferKab && lokLower.startsWith("kab.")) score += 25
            if (!query.preferKab && !query.preferKota && lokLower.startsWith("kota ")) score += 10
            if (score > bestScore) {
                bestScore = score
                best = Triple(id, lokasi, daerah)
            }
        }
        return best
    }

    private fun resolveIndonesianTimezone(daerah: String, lokasi: String): String {
        val text = "$daerah $lokasi".uppercase(Locale.US)
        return when {
            listOf("PAPUA", "MALUKU").any { text.contains(it) } -> "Asia/Jayapura"
            listOf(
                "BALI", "NUSA TENGGARA", "NTB", "NTT",
                "SULAWESI", "GORONTALO",
                "KALIMANTAN TIMUR", "KALIMANTAN SELATAN", "KALIMANTAN UTARA"
            ).any { text.contains(it) } -> "Asia/Makassar"
            else -> "Asia/Jakarta"
        }
    }

    private fun formatPrettyLokasi(apiLokasi: String, fallback: String): String {
        val trimmed = apiLokasi.trim()
        if (trimmed.isBlank()) return fallback
        return trimmed.lowercase(Locale("id", "ID"))
            .split(" ")
            .joinToString(" ") { word ->
                if (word.startsWith("kab.")) "Kab."
                else word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString() }
            }
    }

    private fun cleanClock(raw: String): String {
        val trimmed = raw.trim().substringBefore(" ")
        return if (Regex("^\\d{2}:\\d{2}$").matches(trimmed)) trimmed else raw.trim()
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
            prefs[keyCachedSource] = schedule.sourceTag
        }
    }

    companion object {
        const val SOURCE_MYQURAN_KEMENAG = "kemenag_bimas_v2"
        const val SOURCE_ALADHAN_TUNED = "aladhan_kemenag_tuned"

        fun isSyncedOfficialSource(tag: String): Boolean =
            tag == SOURCE_MYQURAN_KEMENAG || tag == SOURCE_ALADHAN_TUNED

        fun adjustSchedule(schedule: DailyPrayerSchedule, offsetMinutes: Int): DailyPrayerSchedule {
            val delta = offsetMinutes.coerceIn(-10, 10)
            if (delta == 0) return schedule
            return schedule.copy(
                imsak = shiftTime(schedule.imsak, delta),
                sunrise = shiftTime(schedule.sunrise, delta),
                times = schedule.times.mapValues { (_, value) -> shiftTime(value, delta) }
            )
        }

        private fun shiftTime(timeStr: String, offsetMinutes: Int): String {
            val parts = timeStr.trim().substringBefore(" ").split(":")
            if (parts.size < 2) return timeStr
            val hour = parts[0].toIntOrNull() ?: return timeStr
            val minute = parts[1].toIntOrNull() ?: return timeStr
            val total = (hour * 60 + minute + offsetMinutes + 1440) % 1440
            val newH = total / 60
            val newM = total % 60
            return String.format(Locale.US, "%02d:%02d", newH, newM)
        }

        fun todayIso(tzId: String = TimeZone.getDefault().id): String {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone(tzId)
            return fmt.format(Date())
        }

        fun todayDdMmYyyy(tzId: String = TimeZone.getDefault().id): String {
            val fmt = SimpleDateFormat("dd-MM-yyyy", Locale.US)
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
