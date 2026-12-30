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
    ILMIAH("Ilmiah", "Artikel ilmiah sistematis dengan bahasa akademik baku EYD V, alur logis, dan sitasi APA 7 ketat."),
    JURNAL("Jurnal", "Artikel jurnal siap tinjau berstandar IMRaD lengkap dengan abstrak dwibahasa (Indonesia & Inggris), metodologi jelas, pembahasan mendalam, dan daftar pustaka APA 7."),
    OPINI("Opini / Populer", "Artikel opini ilmiah mendalam yang tajam, komunikatif, tetap berlandaskan bukti & sitasi APA 7 nyata tanpa bahasa kaku.")
}

enum class AdminArticleLength(
    val label: String,
    val wordTarget: String,
    val minWords: Int,
    val maxWords: Int,
    val isMultiStageLong: Boolean
) {
    SHORT("Ringkas", "±750–950 kata", 750, 950, false),
    MEDIUM("Standar", "±1.200–1.600 kata", 1200, 1600, false),
    LONG("Mendalam", "±2.000–2.800 kata", 2000, 2800, false),
    JOURNAL_5K_7K("5.000–7.000", "5.000–7.000 kata", 5000, 7000, true)
}

data class ExpandedArticleQueries(
    val primaryEnglish: String,
    val indonesianQuery: String
)

data class ArticleSectionStage(
    val index: Int,
    val total: Int,
    val title: String,
    val targetWords: String,
    val instruction: String
)

sealed interface ArticleStreamEvent {
    data class Delta(val text: String) : ArticleStreamEvent
    data class Status(val label: String) : ArticleStreamEvent
    data class StageStarted(val stageIndex: Int, val totalStages: Int, val stageTitle: String) : ArticleStreamEvent
    data class StageCompleted(val completedStageCount: Int, val totalStages: Int) : ArticleStreamEvent
    data class PartialStop(val message: String, val completedStageCount: Int, val totalStages: Int) : ArticleStreamEvent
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
                AdminDeoArticleException("Artikel melebihi batas satu respons. Ketuk Lanjutkan untuk meneruskan bagian berikutnya.")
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

    fun buildJournal5k7kStages(): List<ArticleSectionStage> = listOf(
        ArticleSectionStage(
            index = 0,
            total = 6,
            title = "Judul & Abstrak (ID & EN)",
            targetWords = "450–580 kata",
            instruction = """
                Tulis TEPAT bagian berikut (tanpa bagian lain):
                1. `# [Judul artikel akademik yang kuat, spesifik, dan sesuai topik]` (1 baris).
                2. `## Abstrak` — 1 paragraf padat dalam Bahasa Indonesia baku (200–250 kata) mencakup latar belakang singkat, tujuan kajian, pendekatan/metode, sintesis temuan utama, serta implikasi. WAJIB TANPA sitasi dalam teks (DILARANG menulis nama penulis, tahun seperti (Rahmawati, 2023), atau nomor referensi [1]).
                3. `*Kata Kunci:*` diikuti 5 kata kunci akademik Indonesia dipisahkan koma.
                4. `## Abstract` — terjemahan akademik berbahasa Inggris yang alami dan presisi dari Abstrak Bahasa Indonesia di atas (200–250 words). STRICTLY NO in-text citations (do NOT include author-year or numeric citations such as (Smith, 2023) or [1]).
                5. `*Keywords:*` diikuti 5 kata kunci akademik Inggris dipisahkan koma.
                JANGAN menulis Pendahuluan atau Daftar Pustaka di tahap ini.
            """.trimIndent()
        ),
        ArticleSectionStage(
            index = 1,
            total = 6,
            title = "Pendahuluan",
            targetWords = "950–1.150 kata",
            instruction = """
                Tulis TEPAT bagian `## Pendahuluan` sepanjang **950–1.150 kata** (jangan ulang judul/abstrak).
                Gunakan paragraf akademik utuh yang mengalir dan subbagian bila perlu:
                - Latar belakang makro dan konteks mutakhir sesuai topik.
                - Urgensi permasalahan serta bukti awal dari referensi terverifikasi (sitasi APA 7).
                - Identifikasi kesenjangan penelitian (*research gap*) dari kajian terdahulu.
                - Rumusan masalah / fokus pertanyaan penelitian dan tujuan artikel secara tajam.
                - Kontribusi teoretis dan praktis serta uraian singkat sistematika penulisan.
                JANGAN menulis Daftar Pustaka.
            """.trimIndent()
        ),
        ArticleSectionStage(
            index = 2,
            total = 6,
            title = "Tinjauan Literatur",
            targetWords = "1.250–1.500 kata",
            instruction = """
                Tulis TEPAT bagian `## Tinjauan Literatur` sepanjang **1.250–1.500 kata** (tanpa mengulang Pendahuluan).
                Bagi ke dalam 3–4 subbagian `###` yang logis, misalnya:
                - `### Landasan Konseptual dan Teoretis`
                - `### Sintesis Temuan Penelitian Terdahulu`
                - `### Dinamika Kontemporer dan Faktor Penentu`
                - `### Kerangka Konseptual Kajian`
                Wajib mengintegrasikan, membandingkan, dan mengontraskan berbagai referensi terverifikasi dengan sitasi dalam teks APA 7 persis sesuai daftar.
                JANGAN menulis Daftar Pustaka.
            """.trimIndent()
        ),
        ArticleSectionStage(
            index = 3,
            total = 6,
            title = "Metodologi",
            targetWords = "700–850 kata",
            instruction = """
                Tulis TEPAT bagian `## Metodologi` sepanjang **700–850 kata**.
                Uraikan secara transparan dan sistematis sebagai studi literatur/tinjauan pustaka ilmiah (tanpa mengarang data survei lapangan fiktif!):
                - `### Desain dan Pendekatan Kajian`
                - `### Sumber Data dan Strategi Penelusuran Literatur` (sebutkan basis data nyata seperti SINTA/Garuda, OpenAlex, Semantic Scholar, dan Crossref).
                - `### Kriteria Inklusi, Eksklusi, dan Verifikasi Referensi` (jumlah referensi terpilih nyata dari daftar).
                - `### Prosedur Ekstraksi dan Analisis Sintesis Tematik`
                JANGAN menulis Daftar Pustaka.
            """.trimIndent()
        ),
        ArticleSectionStage(
            index = 4,
            total = 6,
            title = "Hasil dan Pembahasan",
            targetWords = "1.500–1.800 kata",
            instruction = """
                Tulis TEPAT bagian `## Hasil dan Pembahasan` sepanjang **1.500–1.800 kata**.
                Susun dalam 4 subbagian `###` yang mendalam, analitis, dan tidak repetitif:
                - `### Pemetaan Temuan Utama Literatur`
                - `### Analisis Kritis dan Dialog Teoretis`
                - `### Implikasi Praktis, Kelembagaan, dan Kebijakan`
                - `### Tantangan Implementasi dan Rekomendasi Strategis`
                Setiap klaim empiris harus proporsional dan merujuk pada referensi nyata dengan sitasi APA 7.
                JANGAN mengarang angka statistik fiktif. JANGAN menulis Daftar Pustaka.
            """.trimIndent()
        ),
        ArticleSectionStage(
            index = 5,
            total = 6,
            title = "Kesimpulan & Saran",
            targetWords = "450–600 kata",
            instruction = """
                Tulis TEPAT bagian akhir berikut sepanjang **450–600 kata**:
                - `## Kesimpulan` (sintesis padat yang menjawab seluruh fokus penelitian secara tegas tanpa menambahkan sitasi baru).
                - `### Keterbatasan Kajian` (batasan berbasis studi literatur/abstrak secara jujur).
                - `### Rekomendasi dan Agenda Riset Lanjutan` (langkah konkret bagi praktisi, pembuat kebijakan, dan peneliti berikutnya).
                JANGAN menulis `## Daftar Pustaka` karena sistem akan melampirkannya otomatis dalam format APA 7 yang terverifikasi.
            """.trimIndent()
        )
    )

    private fun countWords(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    private fun buildVerifiedBibliographyMarkdown(references: List<AdminAcademicRef>): String {
        if (references.isEmpty()) return ""
        val entries = references
            .sortedBy { it.authors.lowercase() }
            .joinToString("\n\n") { AdminCitationFormatter.formatBibliographyApa7(it, markdownItalics = true) }
        return "## Daftar Pustaka\n\n$entries"
    }

    private fun buildReferenceBlock(references: List<AdminAcademicRef>, perAbstractCap: Int): String {
        if (references.isEmpty()) {
            return "Belum ada referensi terpilih. JANGAN mengarang nama penulis, tahun, judul jurnal, halaman, atau DOI fiktif."
        }
        return references.mapIndexed { idx, ref ->
            val citeTag = AdminCitationFormatter.formatInTextApa7(ref)
            val apaEntry = AdminCitationFormatter.formatBibliographyApa7(ref, markdownItalics = false)
            val abstractText = ref.fullAbstract.ifBlank { ref.directQuote }.take(perAbstractCap)
            """
            [${idx + 1}] Sitasi APA 7: $citeTag | DB: ${ref.sourceDb} | DOI Valid: ${if (ref.doiVerified) "Ya" else "Tidak"}
            Metadata APA 7: $apaEntry
            Abstrak/Kutipan: "$abstractText"
            """.trimIndent()
        }.joinToString("\n\n")
    }

    private fun buildStagePrompt(
        topic: String,
        style: AdminArticleStyle,
        extraInstruction: String,
        references: List<AdminAcademicRef>,
        stage: ArticleSectionStage,
        priorSummaryTail: String
    ): String {
        val cap = if (references.size > 10) 520 else 780
        val refsBlock = buildReferenceBlock(references, cap)
        val contextNote = if (priorSummaryTail.isNotBlank()) {
            """
            KONTEKS BAGIAN SEBELUMNYA (agar alur mulus dan tidak mengulang kalimat):
            ---
            $priorSummaryTail
            ---
            """.trimIndent()
        } else {
            ""
        }
        return """
            PERAN KHUSUS:
            Anda adalah **Deo AI (Mode Khusus Penulis Artikel Jurnal 5.000–7.000 Kata)** di aplikasi **KALAM Admin**.
            Anda menulis tahap **${stage.index + 1}/${stage.total}: ${stage.title}** dengan target **${stage.targetWords}**.
            JANGAN melayani obrolan di luar penulisan artikel ini dan JANGAN menulis pembuka basa-basi seperti "Tentu, berikut bagiannya".

            INFORMASI ARTIKEL:
            - Topik / Judul: "$topic"
            - Gaya Penulisan: ${style.label} — ${style.guidance}
            - Jumlah Referensi Terverifikasi: ${references.size}
            ${if (extraInstruction.isNotBlank()) "- Fokus Tambahan Admin: $extraInstruction" else ""}

            $contextNote

            DAFTAR REFERENSI TERVERIFIKASI (SINTA/Garuda, OpenAlex, Semantic Scholar, Crossref):
            $refsBlock

            TUGAS TAHAP INI:
            ${stage.instruction}

            ATURAN WAJIB (APA 7 & KEJUJURAN ILMIAH):
            - Tulis Bahasa Indonesia akademik baku (EYD V), mengalir, dalam, argumentatif, dan tidak mengulang-ulang kalimat yang sama. (Khusus bagian `## Abstract` dan `*Keywords:*`, tulis dalam Bahasa Inggris akademik yang natural.)
            - Khusus bagian `## Abstrak` dan `## Abstract`: **WAJIB TANPA SITASI** (jangan mencantumkan `(Penulis, Tahun)` maupun `[1]` di dalam abstrak).
            - Untuk bagian isi (Pendahuluan, Tinjauan Literatur, Metodologi, Hasil dan Pembahasan), gunakan sitasi dalam teks **APA 7** persis seperti kolom "Sitasi APA 7" (contoh: (Rahmawati, 2023) atau (Putra & Sari, 2022) atau (Hidayat dkk., 2024)).
            - DILARANG mengarang penulis, tahun, judul jurnal, DOI, atau angka statistik fiktif yang tidak ada di abstrak/metadata sumber.
            - Gunakan heading Markdown rapi (`# `, `## `, `### `), cetak tebal `**...**` seperlunya, dan cetak miring `*...*` untuk istilah asing/bahasa daerah.
            - Patuhi target panjang **${stage.targetWords}** agar total keseluruhan artikel benar-benar mencapai **5.000–7.000 kata**.
        """.trimIndent()
    }

    private fun buildShortArticlePrompt(
        topic: String,
        style: AdminArticleStyle,
        length: AdminArticleLength,
        extraInstruction: String,
        references: List<AdminAcademicRef>
    ): String {
        val refsBlock = buildReferenceBlock(references, if (references.size > 10) 560 else 850)
        return """
            PERAN KHUSUS:
            Anda adalah **Deo AI (Mode Khusus Penulis Artikel)** di dalam aplikasi **KALAM Admin**.
            Anda HANYA bertugas menulis artikel berkualitas tinggi berdasarkan referensi ilmiah nyata yang diberikan di bawah.

            DETAIL PERMINTAAN:
            - Topik / Judul Artikel: "$topic"
            - Gaya Artikel: ${style.label} — ${style.guidance}
            - Target Panjang: ${length.label} (${length.wordTarget})
            ${if (extraInstruction.isNotBlank()) "- Fokus / Catatan Tambahan Admin: $extraInstruction" else ""}

            DAFTAR REFERENSI TERVERIFIKASI (SINTA/Garuda, OpenAlex, Semantic Scholar, Crossref):
            $refsBlock

            STRUKTUR WAJIB ARTIKEL:
            1. Judul artikel kuat & spesifik (`# Judul`).
            2. `## Abstrak` (Bahasa Indonesia, 120–180 kata, **TANPA sitasi dalam teks**) + `*Kata Kunci:*` (4–5 kata).
            3. `## Abstract` (Bahasa Inggris akademik, 120–180 words, **NO in-text citations**) + `*Keywords:*` (4–5 words).
            4. `## Pendahuluan`
            5. `## Tinjauan Literatur`
            6. `## Pembahasan`
            7. `## Kesimpulan` (tanpa sitasi baru).
            JANGAN menulis `## Daftar Pustaka` karena sistem akan melampirkan **Daftar Pustaka format APA 7** yang terverifikasi secara otomatis di akhir artikel.

            ATURAN WAJIB:
            - Bahasa Indonesia baku (EYD V), kecuali `## Abstract` dan `*Keywords:*` dalam Bahasa Inggris akademik.
            - Bagian `## Abstrak` dan `## Abstract` **DILARANG** memuat sitasi apa pun (tanpa `(Penulis, Tahun)` dan tanpa `[1]`).
            - Gunakan sitasi dalam teks format **APA 7** hanya di bagian isi persis seperti kolom "Sitasi APA 7".
            - DILARANG mengarang penulis, tahun, judul jurnal, DOI, atau statistik fiktif.
            - Gunakan heading Markdown sederhana (`# `, `## `, `### `) dan cetak miring `*...*` untuk istilah asing.
        """.trimIndent()
    }

    private fun buildExpansionPrompt(
        topic: String,
        style: AdminArticleStyle,
        deficitWords: Int,
        references: List<AdminAcademicRef>,
        existingTail: String
    ): String {
        val targetAdd = deficitWords.coerceIn(450, 1200)
        val refsBlock = buildReferenceBlock(references, 480)
        return """
            Tulis 1 subbagian tambahan yang mendalam untuk memperkaya artikel **${style.label}** berjudul "$topic" agar mencapai minimal 5.000 kata.
            Gunakan heading `### Diskusi Lanjutan dan Sintesis Perspektif` sepanjang sekitar **$targetAdd kata**.
            Fokus pada pendalaman implikasi teoretis, perbandingan konteks Indonesia vs global, serta rekomendasi operasional berbasis referensi nyata di bawah.
            JANGAN mengulang teks sebelumnya, JANGAN menulis Kesimpulan ulang, dan JANGAN menulis Daftar Pustaka.

            AKHIR TEKS SEBELUMNYA:
            ---
            $existingTail
            ---

            REFERENSI TERVERIFIKASI (Sitasi APA 7):
            $refsBlock
        """.trimIndent()
    }

    private fun buildContinuationPrompt(
        topic: String,
        style: AdminArticleStyle,
        existingArticle: String,
        references: List<AdminAcademicRef>
    ): String {
        val tail = existingArticle.takeLast(1400)
        return """
            Lanjutkan artikel ilmiah **${style.label}** berjudul "$topic" di bawah ini TEPAT setelah kalimat terakhirnya.
            JANGAN mengulang judul, abstrak, atau paragraf yang sudah tertulis.
            Gunakan Bahasa Indonesia baku EYD V, sitasi dalam teks APA 7 hanya dari ${references.size} referensi yang telah dibahas, dan JANGAN menulis Daftar Pustaka (sistem melampirkannya otomatis).

            AKHIR TEKS SEBELUMNYA:
            ---
            $tail
            ---
        """.trimIndent()
    }

    fun streamArticle(
        topic: String,
        style: AdminArticleStyle,
        length: AdminArticleLength,
        extraInstruction: String,
        references: List<AdminAcademicRef>,
        existingPrefix: String = "",
        startStageIndex: Int = 0
    ): Flow<ArticleStreamEvent> = channelFlow {
        val accumulated = StringBuilder(existingPrefix)

        try {
            if (length.isMultiStageLong) {
                val stages = buildJournal5k7kStages()
                val totalStages = stages.size
                val safeStart = startStageIndex.coerceIn(0, totalStages)

                for (idx in safeStart until totalStages) {
                    val stage = stages[idx]
                    currentCoroutineContext().ensureActive()
                    send(ArticleStreamEvent.StageStarted(idx, totalStages, stage.title))
                    send(ArticleStreamEvent.Status("Tahap ${idx + 1}/$totalStages: Menulis ${stage.title} (${stage.targetWords})..."))

                    if (accumulated.isNotEmpty() && !accumulated.endsWith("\n\n")) {
                        val sep = if (accumulated.endsWith("\n")) "\n" else "\n\n"
                        accumulated.append(sep)
                        send(ArticleStreamEvent.Delta(sep))
                    }

                    val priorTail = if (idx == 0) "" else accumulated.toString().takeLast(900)
                    val prompt = buildStagePrompt(
                        topic = topic,
                        style = style,
                        extraInstruction = extraInstruction,
                        references = references,
                        stage = stage,
                        priorSummaryTail = priorTail
                    )

                    val stageOk = runSingleStageWithFallback(
                        prompt = prompt,
                        stageLabel = "Tahap ${idx + 1}/$totalStages (${stage.title})",
                        topic = topic,
                        style = style,
                        references = references,
                        accumulated = accumulated,
                        onDelta = { delta ->
                            accumulated.append(delta)
                            send(ArticleStreamEvent.Delta(delta))
                        },
                        onStatus = { label -> send(ArticleStreamEvent.Status(label)) }
                    )

                    if (!stageOk) {
                        send(
                            ArticleStreamEvent.PartialStop(
                                message = "Penulisan terjeda di tahap ${idx + 1}/$totalStages (${stage.title}). Bagian sebelumnya sudah tersimpan (${countWords(accumulated.toString())} kata) — ketuk Lanjutkan untuk meneruskan.",
                                completedStageCount = idx,
                                totalStages = totalStages
                            )
                        )
                        return@channelFlow
                    }
                    send(ArticleStreamEvent.StageCompleted(idx + 1, totalStages))
                }

                // Ensure minimum 5,000 words before appending verified APA 7 bibliography
                var currentWords = countWords(accumulated.toString())
                if (currentWords < length.minWords && accumulated.isNotBlank()) {
                    val deficit = length.minWords - currentWords + 180
                    send(ArticleStreamEvent.Status("Memperdalam pembahasan agar mencapai minimal 5.000 kata ($currentWords kata)..."))
                    val sep = if (accumulated.endsWith("\n\n")) "" else "\n\n"
                    if (sep.isNotEmpty()) {
                        accumulated.append(sep)
                        send(ArticleStreamEvent.Delta(sep))
                    }
                    val expandPrompt = buildExpansionPrompt(
                        topic = topic,
                        style = style,
                        deficitWords = deficit,
                        references = references,
                        existingTail = accumulated.toString().takeLast(1100)
                    )
                    // Best-effort expansion — ignore soft failure since all 6 stages are already done
                    runCatching {
                        runSingleStageWithFallback(
                            prompt = expandPrompt,
                            stageLabel = "Pengayaan Pembahasan",
                            topic = topic,
                            style = style,
                            references = references,
                            accumulated = accumulated,
                            onDelta = { delta ->
                                accumulated.append(delta)
                                send(ArticleStreamEvent.Delta(delta))
                            },
                            onStatus = { label -> send(ArticleStreamEvent.Status(label)) }
                        )
                    }
                    currentWords = countWords(accumulated.toString())
                    Log.d(TAG, "Multi-stage article body word count before bibliography: $currentWords")
                }

                appendBibliographyIfNeeded(references, accumulated) { text ->
                    send(ArticleStreamEvent.Delta(text))
                }
                return@channelFlow
            }

            // Standard single-stage flow (Ringkas / Standar / Mendalam) — still includes bilingual Abstract + verified APA 7!
            val isResume = existingPrefix.isNotBlank()
            val prompt = if (isResume) {
                buildContinuationPrompt(topic, style, existingPrefix, references)
            } else {
                buildShortArticlePrompt(topic, style, length, extraInstruction, references)
            }
            val ok = runSingleStageWithFallback(
                prompt = prompt,
                stageLabel = "Artikel",
                topic = topic,
                style = style,
                references = references,
                accumulated = accumulated,
                onDelta = { delta ->
                    accumulated.append(delta)
                    send(ArticleStreamEvent.Delta(delta))
                },
                onStatus = { label -> send(ArticleStreamEvent.Status(label)) }
            )
            if (!ok) {
                send(
                    ArticleStreamEvent.PartialStop(
                        message = "Koneksi ke Deo AI sempat padat di tengah penulisan. Hasil sementara sudah tersimpan — ketuk Lanjutkan untuk menuntaskan artikel.",
                        completedStageCount = 0,
                        totalStages = 1
                    )
                )
                return@channelFlow
            }
            appendBibliographyIfNeeded(references, accumulated) { text ->
                send(ArticleStreamEvent.Delta(text))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Article generation failed", e)
            throw mapException(e)
        }
    }

    private suspend fun appendBibliographyIfNeeded(
        references: List<AdminAcademicRef>,
        accumulated: StringBuilder,
        emitDelta: suspend (String) -> Unit
    ) {
        if (references.isEmpty()) return
        if (accumulated.toString().contains("## Daftar Pustaka", ignoreCase = true)) return
        val bibMarkdown = buildVerifiedBibliographyMarkdown(references)
        if (bibMarkdown.isBlank()) return
        val prefix = when {
            accumulated.endsWith("\n\n") -> ""
            accumulated.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        val chunk = "$prefix$bibMarkdown"
        accumulated.append(chunk)
        emitDelta(chunk)
    }

    private suspend fun runSingleStageWithFallback(
        prompt: String,
        stageLabel: String,
        topic: String,
        style: AdminArticleStyle,
        references: List<AdminAcademicRef>,
        accumulated: StringBuilder,
        onDelta: suspend (String) -> Unit,
        onStatus: suspend (String) -> Unit
    ): Boolean {
        val modelChain = listOf(
            "Model Utama" to primaryArticleModel,
            "Model Cadangan" to secondaryArticleModel,
            "Model Ringan" to fallbackArticleModel,
            "Model Ringan (ulang)" to fallbackArticleModel
        )
        var lastError: Exception? = null
        var emittedThisStage = false

        for ((attemptIdx, pair) in modelChain.withIndex()) {
            val (modelLabel, model) = pair
            if (attemptIdx > 0) {
                currentCoroutineContext().ensureActive()
                val waitMs = when (attemptIdx) {
                    1 -> 900L
                    2 -> 1_600L
                    else -> 2_600L
                }
                onStatus(
                    if (emittedThisStage) "Menyambung $stageLabel lewat $modelLabel..."
                    else "Mengalihkan $stageLabel ke $modelLabel..."
                )
                delay(waitMs)
            }

            val activePrompt = if (emittedThisStage && accumulated.isNotBlank()) {
                buildContinuationPrompt(topic, style, accumulated.toString(), references)
            } else {
                prompt
            }

            try {
                val gotAny = collectStreamWithIdleTimeout(
                    model = model,
                    prompt = activePrompt,
                    onDelta = { delta ->
                        emittedThisStage = true
                        onDelta(delta)
                    }
                )
                if (gotAny) return true
                lastError = IllegalStateException("Respons Deo AI kosong.")
            } catch (e: CancellationException) {
                if (e !is TimeoutCancellationException) throw e
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "$stageLabel attempt ${attemptIdx + 1} ($modelLabel) timed out")
                lastError = e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) {
                    if (emittedThisStage) return false
                    throw mapException(e)
                }
                Log.w(TAG, "$stageLabel attempt ${attemptIdx + 1} ($modelLabel) transient error: ${e.message}")
                lastError = e
            }
        }

        if (emittedThisStage || accumulated.isNotBlank()) {
            return false
        }
        throw mapException(lastError ?: IllegalStateException("Layanan Deo AI sedang sibuk."))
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

    companion object {
        private val ABSTRACT_HEADING_REGEX = Regex("""^#{1,3}\s+(?:abstrak|abstract)\s*$""", RegexOption.IGNORE_CASE)
        private val ANY_HEADING_REGEX = Regex("""^#{1,3}\s+.+$""")
        private val KEYWORDS_LINE_REGEX = Regex("""^\*{0,2}(?:kata\s+kunci|keywords?)\s*:\*{0,2}""", RegexOption.IGNORE_CASE)
        private val AUTHOR_YEAR_CITATION_REGEX = Regex("""\s*\((?=[^()]*[A-Za-zÀ-ÿ])[^()]*,\s*(?:19|20)\d{2}[a-z]?(?:\s*[:;,]\s*[^()]*)?\)""")
        private val NUMERIC_CITATION_REGEX = Regex("""\s*\[\d+(?:\s*[,;–-]\s*\d+)*\]""")
        private val SPACE_BEFORE_PUNCT_REGEX = Regex("""\s+([.,;:!?])""")
        private val MULTI_SPACE_REGEX = Regex(""" {2,}""")

        /**
         * Ensures Indonesian `## Abstrak` and English `## Abstract` paragraphs never contain
         * author-year or numeric in-text citations while keeping keywords, acronyms, and body sections intact.
         */
        fun stripCitationsFromAbstracts(markdown: String): String {
            if (markdown.isBlank()) return markdown
            var inAbstract = false
            return markdown.lines().joinToString("\n") { line ->
                val trimmed = line.trim()
                when {
                    ABSTRACT_HEADING_REGEX.matches(trimmed) -> {
                        inAbstract = true
                        line
                    }
                    inAbstract && (KEYWORDS_LINE_REGEX.containsMatchIn(trimmed) || ANY_HEADING_REGEX.matches(trimmed)) -> {
                        inAbstract = false
                        line
                    }
                    inAbstract && trimmed.isNotEmpty() -> {
                        var cleaned = AUTHOR_YEAR_CITATION_REGEX.replace(line, "")
                        cleaned = NUMERIC_CITATION_REGEX.replace(cleaned, "")
                        cleaned = SPACE_BEFORE_PUNCT_REGEX.replace(cleaned, "$1")
                        MULTI_SPACE_REGEX.replace(cleaned, " ").trimEnd()
                    }
                    else -> line
                }
            }
        }
    }
}
