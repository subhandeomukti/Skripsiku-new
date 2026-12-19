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
    val times: Map<PrayerName, String>
) {
    fun timeFor(prayer: PrayerName): String = times[prayer].orEmpty()
}

data class PrayerSettings(
    val remindersEnabled: Boolean = false,
    val city: String = "Jakarta",
    val useCoordinates: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val leadMinutes: Int = 0,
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
    val POPULAR_INDONESIAN_CITIES = listOf(
        "Jakarta",
        "Bandung",
        "Surabaya",
        "Yogyakarta",
        "Semarang",
        "Medan",
        "Makassar",
        "Palembang",
        "Denpasar",
        "Malang",
        "Solo",
        "Balikpapan",
        "Pontianak",
        "Padang",
        "Banjarmasin"
    )

    val LEAD_MINUTE_OPTIONS = listOf(0, 5, 10, 15)
}
