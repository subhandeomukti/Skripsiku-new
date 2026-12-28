package com.aistudio.skripsiku.admin.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException

enum class AdminArticleStyle(val label: String, val guidance: String) {
    ILMIAH("Ilmiah", "Artikel ilmiah sistematis dengan bahasa akademik baku EYD V, alur logis, dan sitasi ketat."),
    JURNAL("Jurnal", "Artikel jurnal siap tinjau (IMRaD ringkas): Judul, Abstrak dwibahasa ringkas, Kata Kunci, Pendahuluan, Tinjauan Literatur, Metode/Pendekatan, Hasil & Pembahasan, Simpulan, Daftar Pustaka APA 7."),
    OPINI("Opini / Populer", "Artikel opini ilmiah populer yang tajam, komunikatif, tetap berlandaskan bukti & sitasi nyata tanpa bahasa kaku.")
}

enum class AdminArticleLength(val label: String, val wordTarget: String) {
    SHORT("Ringkas", "±600–850 kata"),
    MEDIUM("Standar", "±1.000–1.400 kata"),
    LONG("Mendalam", "±1.600–2.200 kata")
}

data class ExpandedArticleQueries(
    val primaryEnglish: String,
    val indonesianQuery: String
)

sealed interface ArticleStreamEvent {
    data class Delta(val text: String) : ArticleStreamEvent
    data class Status(val label: String) : ArticleStreamEvent
    data class PartialStop(val message: String) : ArticleStreamEvent
}

private const val TAG = "AdminDeoArticleRepo"
private const val QUERY_TIMEOUT_MS = 22_000L
private const val FIRST_CHUNK_TIMEOUT_MS = 35_000L
private const val IDLE_CHUNK_TIMEOUT_MS = 40_000L
private const val STREAM_TOTAL_TIMEOUT_MS = 180_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "overload",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "internal error",
    "unexpected",
    "gateway",
    "busy",
    "try again",
    "connection",
    "timeout",
    "timed out",
    "socket",
    "reset",
    "eof"
)

class AdminDeoArticleException(
    message: String,
    val isAppCheckError: Boolean = false
) : IllegalStateException(message)

class AdminDeoArticleRepository {

    private val querySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "primaryEnglish" to Schema.string(description = "Concise academic English search query (4-7 keywords)"),
                "indonesianQuery" to Schema.string(description = "Concise Indonesian academic search query for SINTA/Garuda (3-6 keywords)")
            )
        )
    }

    private fun createArticleModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createQueryModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = querySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryArticleModel by lazy {
        createArticleModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val secondaryArticleModel by lazy {
        createArticleModel("gemini-3.8-flash", ThinkingLevel.LOW)
    }
    private val fallbackArticleModel by lazy {
        createArticleModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryQueryModel by lazy {
        createQueryModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackQueryModel by lazy {
        createQueryModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isAppCheckFailure(e: Exception): Boolean {
        val combined = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}"
        return combined.contains("app check", ignoreCase = true) ||
            combined.contains("appcheck", ignoreCase = true)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (isAppCheckFailure(e)) return false
        if (e is RequestTimeoutException || e is QuotaExceededException || e is UnknownException || e is IOException) {
            return true
        }
        val lower = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        if (NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower)) return false
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in lower } ||
                lower.isBlank()
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { it in lower }
    }

    private fun mapException(e: Exception): AdminDeoArticleException {
        if (e is AdminDeoArticleException) return e
        if (isAppCheckFailure(e)) {
            return AdminDeoArticleException(
                message = "Token App Check perangkat belum terdaftar di Firebase Console. Salin Debug Token di bawah, lalu tambahkan di Firebase Console > App Check > Manage debug tokens.",
                isAppCheckError = true
            )
        }
        val lower = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        return when {
            e is QuotaExceededException || "429" in lower || "quota" in lower || "rate limit" in lower ->
                AdminDeoArticleException("Batas permintaan Deo AI sementara tercapai. Tunggu beberapa detik lalu ketuk Coba Lagi.")
            e is RequestTimeoutException || e is TimeoutCancellationException || e is SocketTimeoutException ->
                AdminDeoArticleException("Koneksi ke Deo AI melambat sehingga waktu habis. Ketuk Coba Lagi.")
            e is ResponseStoppedException || "max_tokens" in lower ->
                AdminDeoArticleException("Artikel melebihi batas satu respons. Pilih panjang Ringkas atau Standar, atau ketuk Lanjutkan.")
            "403" in lower ->
                AdminDeoArticleException(
                    message = "Akses Deo AI ditolak (HTTP 403). Periksa pendaftaran App Check Debug Token.",
                    isAppCheckError = true
                )
            "503" in lower || "overload" in lower || "high demand" in lower || "unavailable" in lower ->
                AdminDeoArticleException("Layanan Deo AI sedang sibuk sesaat. Ketuk Coba Lagi dalam beberapa detik.")
            else ->
                AdminDeoArticleException(e.localizedMessage ?: "Gagal terhubung ke Deo AI.")
        }
    }

    suspend fun expandQueries(topic: String): ExpandedArticleQueries {
        val clean = topic.trim()
        if (clean.isBlank()) return ExpandedArticleQueries("", "")
        val prompt = """
            Anda adalah asisten pencarian literatur akademik untuk Deo AI Artikel.
            Ubah topik artikel berikut menjadi 2 kueri kata kunci riset murni (tanpa kata perintah seperti "buatkan/tulis/artikel"):
            Topik: "$clean"
            - primaryEnglish: kata kunci bahasa Inggris untuk OpenAlex & Semantic Scholar (4–7 kata).
            - indonesianQuery: kata kunci bahasa Indonesia untuk SINTA/Garuda & Crossref (3–6 kata).
        """.trimIndent()
        return try {
            val raw = runQueryWithFallback(prompt)
            val obj = JSONObject(raw)
            ExpandedArticleQueries(
                primaryEnglish = obj.optString("primaryEnglish").trim().ifBlank { clean },
                indonesianQuery = obj.optString("indonesianQuery").trim().ifBlank { clean }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Query expansion skipped: ${e.message}")
            ExpandedArticleQueries(clean, clean)
        }
    }

    private suspend fun runQueryWithFallback(prompt: String): String {
        val models = listOf(primaryQueryModel, fallbackQueryModel)
        var lastError: Exception? = null
        for ((idx, model) in models.withIndex()) {
            if (idx > 0) delay(700L)
            try {
                return withTimeout(QUERY_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Query expansion failed")
    }

    private fun buildReferenceBlock(references: List<AdminAcademicRef>): String {
        if (references.isEmpty()) {
            return "Belum ada referensi terpilih. JANGAN mengarang nama penulis, tahun, judul jurnal, halaman, atau DOI fiktif."
        }
        val abstractLimit = if (references.size > 10) 560 else 850
        return references.mapIndexed { idx, ref ->
            val citeTag = AdminCitationFormatter.formatInTextApa7(ref)
            val apaEntry = AdminCitationFormatter.formatBibliographyApa7(ref)
            val abstractText = ref.fullAbstract.ifBlank { ref.directQuote }.take(abstractLimit)
            """
            [${idx + 1}] Sitasi dalam teks: $citeTag | Sumber DB: ${ref.sourceDb} | DOI Terverifikasi: ${if (ref.doiVerified) "Ya" else "Tidak"}
            Entri APA 7: $apaEntry
            Abstrak/Kutipan Asli: "$abstractText"
            """.trimIndent()
        }.joinToString("\n\n")
    }

    private fun buildArticlePrompt(
        topic: String,
        style: AdminArticleStyle,
        length: AdminArticleLength,
        extraInstruction: String,
        references: List<AdminAcademicRef>
    ): String {
        val refsBlock = buildReferenceBlock(references)
        val bibliographyBlock = if (references.isNotEmpty()) {
            references.sortedBy { it.authors.lowercase() }
                .joinToString("\n") { "- ${AdminCitationFormatter.formatBibliographyApa7(it)}" }
        } else {
            ""
        }
        return """
            PERAN KHUSUS:
            Anda adalah **Deo AI (Mode Khusus Penulis Artikel)** di dalam aplikasi **KALAM Admin**.
            Anda HANYA bertugas menulis artikel berkualitas tinggi berdasarkan referensi ilmiah nyata yang diberikan di bawah.
            JANGAN melayani obrolan di luar penulisan artikel, kode program, atau dokumen selain artikel.

            DETAIL PERMINTAAN:
            - Topik / Judul Artikel: "$topic"
            - Gaya Artikel: ${style.label} — ${style.guidance}
            - Target Panjang: ${length.label} (${length.wordTarget})
            ${if (extraInstruction.isNotBlank()) "- Fokus / Catatan Tambahan Admin: $extraInstruction" else ""}

            DAFTAR REFERENSI TERVERIFIKASI (SINTA/Garuda, OpenAlex, Semantic Scholar, Crossref):
            $refsBlock

            STRUKTUR WAJIB ARTIKEL:
            1. Judul artikel yang kuat, spesifik, dan sesuai topik (1 baris dengan awalan `# `).
            2. Abstrak singkat (100–160 kata) + Kata Kunci (3–5 kata).
            3. Pendahuluan (latar belakang, urgensi masalah, fokus pembahasan).
            4. Tinjauan Literatur / Landasan Konsep (sintesis temuan dari referensi di atas).
            5. Pembahasan Mendalam (analisis kritis, implikasi praktis/kebijakan, tantangan & solusi).
            6. Kesimpulan (ringkas, menjawab fokus artikel tanpa sitasi baru).
            7. Daftar Pustaka (format APA 7, HANYA memuat referensi nyata dari daftar di atas — salin persis agar DOI & nama penulis 100% akurat).

            ATURAN KEJUJURAN & KUALITAS (WAJIB):
            - Tulis dalam Bahasa Indonesia yang jernih, mengalir, dan baku (EYD V).
            - Gunakan sitasi dalam teks format APA 7 persis seperti kolom "Sitasi dalam teks" di atas (contoh: (Rahmawati, 2023)).
            - DILARANG KERAS mengarang penulis, tahun, judul jurnal, DOI, statistik angka, atau temuan yang tidak ada di abstrak/metadata sumber.
            - Jika data abstrak suatu sumber terbatas, bahas secara proporsional tanpa melebih-lebihkan klaim.
            - Tulis rapi memakai heading Markdown sederhana (`# `, `## `, `### `) tanpa pembuka basa-basi seperti "Tentu, ini artikelnya".
            ${if (bibliographyBlock.isNotBlank()) "\nSalinan entri Daftar Pustaka resmi untuk dicantumkan di bagian akhir:\n$bibliographyBlock" else ""}
        """.trimIndent()
    }

    private fun buildContinuationPrompt(
        topic: String,
        style: AdminArticleStyle,
        existingArticle: String,
        references: List<AdminAcademicRef>
    ): String {
        val tail = existingArticle.takeLast(1400)
        val bibEntries = if (references.isNotEmpty()) {
            references.sortedBy { it.authors.lowercase() }
                .joinToString("\n") { "- ${AdminCitationFormatter.formatBibliographyApa7(it)}" }
        } else ""
        return """
            Lanjutkan artikel ilmiah **${style.label}** berjudul "$topic" di bawah ini TEPAT setelah teks terakhirnya.
            JANGAN mengulang judul, abstrak, atau paragraf yang sudah ditulis.
            Langsung lanjutkan kalimat/subbagian berikutnya secara mulus sampai Kesimpulan dan Daftar Pustaka APA 7.

            AKHIR TEKS SEBELUMNYA:
            ---
            $tail
            ---

            ATURAN:
            - Tetap Bahasa Indonesia baku EYD V dengan Markdown heading sederhana (`## `, `### `).
            - Jangan mengarang penulis/tahun/DOI baru di luar referensi yang diberikan.
            ${if (bibEntries.isNotBlank()) "\nDaftar Pustaka resmi (hanya jika belum dicantumkan di atas):\n$bibEntries" else ""}
        """.trimIndent()
    }

    fun streamArticle(
        topic: String,
        style: AdminArticleStyle,
        length: AdminArticleLength,
        extraInstruction: String,
        references: List<AdminAcademicRef>,
        existingPrefix: String = ""
    ): Flow<ArticleStreamEvent> = channelFlow {
        val accumulated = StringBuilder(existingPrefix)
        val isResume = existingPrefix.isNotBlank()
        val initialPrompt = if (isResume) {
            buildContinuationPrompt(topic, style, existingPrefix, references)
        } else {
            buildArticlePrompt(topic, style, length, extraInstruction, references)
        }

        val modelChain = listOf(
            "Model Utama" to primaryArticleModel,
            "Model Cadangan" to secondaryArticleModel,
            "Model Ringan" to fallbackArticleModel,
            "Model Ringan (ulang)" to fallbackArticleModel
        )

        var lastError: Exception? = null
        var producedAnyNewText = false
        var needsContinuation = isResume

        try {
            for ((attemptIdx, pair) in modelChain.withIndex()) {
                val (label, model) = pair
                if (attemptIdx > 0) {
                    currentCoroutineContext().ensureActive()
                    val waitMs = when (attemptIdx) {
                        1 -> 900L
                        2 -> 1_600L
                        else -> 2_600L
                    }
                    send(
                        ArticleStreamEvent.Status(
                            if (producedAnyNewText || needsContinuation) {
                                "Menyambung bagian akhir artikel lewat $label..."
                            } else {
                                "Mengalihkan ke $label agar proses lancar..."
                            }
                        )
                    )
                    delay(waitMs)
                }

                val activePrompt = if (needsContinuation && accumulated.isNotBlank()) {
                    buildContinuationPrompt(topic, style, accumulated.toString(), references)
                } else {
                    initialPrompt
                }

                try {
                    val emittedThisAttempt = collectStreamWithIdleTimeout(
                        model = model,
                        prompt = activePrompt,
                        onDelta = { delta ->
                            producedAnyNewText = true
                            accumulated.append(delta)
                            send(ArticleStreamEvent.Delta(delta))
                        }
                    )
                    if (emittedThisAttempt) {
                        return@channelFlow
                    }
                    lastError = IllegalStateException("Respons Deo AI kosong.")
                } catch (e: CancellationException) {
                    if (e !is TimeoutCancellationException) throw e
                    currentCoroutineContext().ensureActive()
                    Log.w(TAG, "Attempt ${attemptIdx + 1} ($label) timed out", e)
                    lastError = e
                    if (producedAnyNewText) {
                        needsContinuation = true
                    }
                } catch (e: Exception) {
                    if (!isTransientFailure(e)) {
                        if (producedAnyNewText && accumulated.toString().split(Regex("\\s+")).size >= 120) {
                            send(
                                ArticleStreamEvent.PartialStop(
                                    "Penulisan berhenti di tengah. Hasil yang sudah tertulis tetap aman — ketuk Lanjutkan untuk melengkapi."
                                )
                            )
                            return@channelFlow
                        }
                        throw mapException(e)
                    }
                    Log.w(TAG, "Attempt ${attemptIdx + 1} ($label) transient error: ${e.message}")
                    lastError = e
                    if (producedAnyNewText) {
                        needsContinuation = true
                    }
                }
            }

            if (producedAnyNewText || isResume) {
                send(
                    ArticleStreamEvent.PartialStop(
                        "Koneksi ke Deo AI sempat padat di tengah penulisan. Hasil sementara sudah tersimpan — ketuk Lanjutkan untuk menuntaskan artikel."
                    )
                )
            } else {
                throw mapException(lastError ?: IllegalStateException("Layanan Deo AI sedang sibuk."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Article generation failed", e)
            throw mapException(e)
        }
    }

    private suspend fun collectStreamWithIdleTimeout(
        model: GenerativeModel,
        prompt: String,
        onDelta: suspend (String) -> Unit
    ): Boolean = coroutineScope {
        var gotAny = false
        val chunkChannel = Channel<Result<String>>(capacity = Channel.BUFFERED)
        val producer = launch {
            try {
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        chunkChannel.send(Result.success(delta))
                    }
                }
                chunkChannel.close()
            } catch (e: CancellationException) {
                chunkChannel.close()
                throw e
            } catch (e: Exception) {
                chunkChannel.send(Result.failure(e))
                chunkChannel.close()
            }
        }
        try {
            withTimeout(STREAM_TOTAL_TIMEOUT_MS) {
                while (true) {
                    val waitMs = if (gotAny) IDLE_CHUNK_TIMEOUT_MS else FIRST_CHUNK_TIMEOUT_MS
                    val next = withTimeoutOrNull(waitMs) {
                        chunkChannel.receiveCatching()
                    } ?: throw SocketTimeoutException(
                        if (gotAny) "Timeout menunggu lanjutan teks Deo AI."
                        else "Timeout menunggu respons awal Deo AI."
                    )
                    if (next.isClosed) break
                    val result = next.getOrNull() ?: break
                    result.fold(
                        onSuccess = { text ->
                            gotAny = true
                            onDelta(text)
                        },
                        onFailure = { err ->
                            if (err is Exception) throw err else throw IllegalStateException(err)
                        }
                    )
                }
            }
        } finally {
            producer.cancel()
        }
        gotAny
    }
}
