package com.example.data.prayer

enum class PrayerName(
    val id: String,
    val label: String,
    val apiKey: String,
    val requestCode: Int
) {
    SUBUH("subuh", "Subuh", "Fajr", 4101),
    DZUHUR("dzuhur", "Dzuhur", "Dhuhr", 4102),
    ASHAR("ashar", "Ashar", "Asr", 4103),
    MAGHRIB("maghrib", "Maghrib", "Maghrib", 4104),
    ISYA("isya", "Isya", "Isha", 4105);

    companion object {
        fun fromId(id: String?): PrayerName? = entries.firstOrNull { it.id == id }
    }
}

data class DailyPrayerSchedule(
    val dateIso: String,
    val gregorianLabel: String,
    val hijriLabel: String,
    val locationLabel: String,
    val timezone: String,
    val imsak: String,
    val sunrise: String,
    val times: Map<PrayerName, String>,
    val sourceTag: String = ""
) {
    fun timeFor(prayer: PrayerName): String = times[prayer].orEmpty()
}

data class PrayerSettings(
    val remindersEnabled: Boolean = true,
    val adzanEnabled: Boolean = true,
    val adzanCustomName: String = "",
    val adzanCustomPath: String = "",
    val city: String = "Jakarta",
    val useCoordinates: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val leadMinutes: Int = 0,
    val minuteOffset: Int = 0,
    val enabledPrayers: Set<String> = PrayerName.entries.map { it.id }.toSet()
) {
    fun isPrayerEnabled(prayer: PrayerName): Boolean = prayer.id in enabledPrayers
}

data class NextPrayerInfo(
    val prayer: PrayerName,
    val timeText: String,
    val isTomorrow: Boolean,
    val remainingMillis: Long
)

object PrayerDefaults {
    const val ADZAN_REGULAR_URL = "https://archive.org/download/adhan.notifications/Adhan%20-%20Nasser%20al-Qatami.mp3"
    const val ADZAN_FAJR_URL = "https://archive.org/download/adhan.notifications/Fajr%20Adhan%20-%20Mishary%20Rashid%20al-Afasy.mp3"

    val POPULAR_INDONESIAN_CITIES = listOf(
        "Bondowoso",
        "Jember",
        "Surabaya",
        "Malang",
        "Jakarta",
        "Bandung",
        "Yogyakarta",
        "Semarang",
        "Medan",
        "Makassar",
        "Palembang",
        "Denpasar",
        "Solo",
        "Balikpapan",
        "Pontianak",
        "Padang",
        "Banjarmasin"
    )

    val LEAD_MINUTE_OPTIONS = listOf(0, 5, 10, 15)
}
