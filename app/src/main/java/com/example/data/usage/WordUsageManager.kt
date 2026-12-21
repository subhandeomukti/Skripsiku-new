package com.example.data.usage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.wordUsageDataStore by preferencesDataStore(name = "skripsiku_word_usage_prefs")

data class WordUsageSnapshot(
    val usedWords: Long = 0L,
    val limitWords: Long = WordUsageManager.DEFAULT_WINDOW_WORD_LIMIT,
    val windowStartMillis: Long = 0L,
    val windowDurationMillis: Long = WordUsageManager.WINDOW_DURATION_MS,
    val justReset: Boolean = false
) {
    fun remainingWords(): Long = (limitWords - usedWords).coerceAtLeast(0L)

    fun remainingResetMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        if (windowStartMillis <= 0L) return windowDurationMillis
        val expiresAt = windowStartMillis + windowDurationMillis
        return (expiresAt - nowMillis).coerceAtLeast(0L)
    }

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        windowStartMillis > 0L && nowMillis >= windowStartMillis + windowDurationMillis

    fun effectiveUsedWords(nowMillis: Long = System.currentTimeMillis()): Long =
        if (isExpired(nowMillis)) 0L else usedWords

    fun progress(nowMillis: Long = System.currentTimeMillis()): Float =
        (effectiveUsedWords(nowMillis).toFloat() / limitWords.toFloat()).coerceIn(0f, 1f)

    fun isLimitReached(nowMillis: Long = System.currentTimeMillis()): Boolean =
        effectiveUsedWords(nowMillis) >= limitWords

    fun formatCountdown(nowMillis: Long = System.currentTimeMillis()): String {
        val ms = remainingResetMillis(nowMillis)
        if (windowStartMillis <= 0L || effectiveUsedWords(nowMillis) == 0L) {
            return "Siap dipakai · reset tiap 24 jam"
        }
        if (ms <= 0L) return "Direset otomatis sekarang"
        val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "Reset dalam $hours jam $minutes mnt"
            hours > 0L -> "Reset dalam $hours jam"
            minutes > 0L -> "Reset dalam $minutes mnt"
            else -> "Reset kurang dari 1 mnt"
        }
    }
}

class WordUsageManager(private val context: Context) {

    companion object {
        const val WINDOW_DURATION_MS: Long = 24L * 60L * 60L * 1000L // 24 jam
        const val DEFAULT_WINDOW_WORD_LIMIT: Long = 10_000L

        fun countWords(text: String): Long =
            text.trim()
                .split(Regex("\\s+"))
                .count { it.isNotBlank() }
                .toLong()
    }

    private val keyUsedWords = longPreferencesKey("used_words")
    private val keyWindowStart = longPreferencesKey("window_start_millis")
    private val keyAppliedCloudResetCount = longPreferencesKey("applied_cloud_reset_count")

    val appliedCloudResetCountFlow: Flow<Long> = context.wordUsageDataStore.data.map { prefs ->
        (prefs[keyAppliedCloudResetCount] ?: 0L).coerceAtLeast(0L)
    }

    val snapshotFlow: Flow<WordUsageSnapshot> = context.wordUsageDataStore.data.map { prefs ->
        val now = System.currentTimeMillis()
        val storedStart = prefs[keyWindowStart] ?: 0L
        val storedUsed = prefs[keyUsedWords] ?: 0L
        if (storedStart > 0L && now >= storedStart + WINDOW_DURATION_MS) {
            WordUsageSnapshot(
                usedWords = 0L,
                limitWords = DEFAULT_WINDOW_WORD_LIMIT,
                windowStartMillis = 0L,
                justReset = true
            )
        } else {
            WordUsageSnapshot(
                usedWords = storedUsed.coerceAtLeast(0L),
                limitWords = DEFAULT_WINDOW_WORD_LIMIT,
                windowStartMillis = storedStart,
                justReset = false
            )
        }
    }

    suspend fun getOrResetSnapshot(nowMillis: Long = System.currentTimeMillis()): WordUsageSnapshot {
        val current = context.wordUsageDataStore.data.first()
        val storedStart = current[keyWindowStart] ?: 0L
        val storedUsed = current[keyUsedWords] ?: 0L
        if (storedStart > 0L && nowMillis >= storedStart + WINDOW_DURATION_MS) {
            context.wordUsageDataStore.edit { prefs ->
                prefs[keyUsedWords] = 0L
                prefs[keyWindowStart] = 0L
            }
            return WordUsageSnapshot(
                usedWords = 0L,
                limitWords = DEFAULT_WINDOW_WORD_LIMIT,
                windowStartMillis = 0L,
                justReset = true
            )
        }
        return WordUsageSnapshot(
            usedWords = storedUsed.coerceAtLeast(0L),
            limitWords = DEFAULT_WINDOW_WORD_LIMIT,
            windowStartMillis = storedStart,
            justReset = false
        )
    }

    suspend fun recordWords(wordsAdded: Long, nowMillis: Long = System.currentTimeMillis()): WordUsageSnapshot {
        if (wordsAdded <= 0L) return getOrResetSnapshot(nowMillis)
        var result = WordUsageSnapshot()
        context.wordUsageDataStore.edit { prefs ->
            val storedStart = prefs[keyWindowStart] ?: 0L
            val storedUsed = prefs[keyUsedWords] ?: 0L
            val expired = storedStart <= 0L || nowMillis >= storedStart + WINDOW_DURATION_MS
            val nextStart = if (expired) nowMillis else storedStart
            val nextUsed = (if (expired) 0L else storedUsed) + wordsAdded
            prefs[keyWindowStart] = nextStart
            prefs[keyUsedWords] = nextUsed.coerceAtLeast(0L)
            result = WordUsageSnapshot(
                usedWords = nextUsed.coerceAtLeast(0L),
                limitWords = DEFAULT_WINDOW_WORD_LIMIT,
                windowStartMillis = nextStart,
                justReset = expired && storedUsed > 0L
            )
        }
        return result
    }

    suspend fun resetIfExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        var didReset = false
        context.wordUsageDataStore.edit { prefs ->
            val storedStart = prefs[keyWindowStart] ?: 0L
            val storedUsed = prefs[keyUsedWords] ?: 0L
            if (storedStart > 0L && nowMillis >= storedStart + WINDOW_DURATION_MS) {
                prefs[keyUsedWords] = 0L
                prefs[keyWindowStart] = 0L
                didReset = storedUsed > 0L
            }
        }
        return didReset
    }

    /**
     * Menerapkan reset kuota dari Cloud Firestore jika counter admin lebih baru daripada
     * yang terakhir diterapkan di perangkat ini. Mengembalikan `true` bila sebelumnya ada
     * kuota terpakai yang direset (untuk notifikasi ke pengguna).
     */
    suspend fun applyCloudResetIfNewer(cloudResetCount: Long): Boolean {
        if (cloudResetCount <= 0L) return false
        var hadUsedWords = false
        context.wordUsageDataStore.edit { prefs ->
            val applied = prefs[keyAppliedCloudResetCount] ?: 0L
            if (cloudResetCount > applied) {
                hadUsedWords = (prefs[keyUsedWords] ?: 0L) > 0L
                prefs[keyUsedWords] = 0L
                prefs[keyWindowStart] = 0L
                prefs[keyAppliedCloudResetCount] = cloudResetCount
            }
        }
        return hadUsedWords
    }

    suspend fun resetNow() {
        context.wordUsageDataStore.edit { prefs ->
            prefs[keyUsedWords] = 0L
            prefs[keyWindowStart] = 0L
        }
    }
}
