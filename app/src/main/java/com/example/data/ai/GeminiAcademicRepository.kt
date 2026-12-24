package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramType
import com.example.data.model.DocumentSection
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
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
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException

private const val TAG = "GeminiAcademicRepo"
private const val PRIMARY_TIMEOUT_MS = 50_000L
private const val FALLBACK_TIMEOUT_MS = 45_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "something unexpected",
    "unexpected",
    "internal error",
    "connection",
    "reset by peer",
    "timeout",
    "timed out",
    "eof"
)

data class ExtractedCoverMetadata(
    val title: String = "",
    val courseName: String = "",
    val authorName: String = "",
    val nim: String = "",
    val lecturerName: String = "",
    val studyProgram: String = "",
    val faculty: String = "",
    val campusName: String = "",
    val year: String = ""
)

data class LayeredDiagramSpec(
    val title: String,
    val svgContent: String,
    val nodesCount: Long
)

data class EvidenceMatrixRow(
    val refIndex: Int,
    val citationLabel: String,
    val method: String,
    val sampleOrContext: String,
    val keyFinding: String,
    val limitationOrNote: String
)

class GeminiAcademicRepository {

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val secondaryModel by lazy {
        createModel(modelName = "gemini-3.8-flash", level = ThinkingLevel.LOW)
    }

    private fun isAppCheckFailure(e: Exception): Boolean {
        val combined = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}"
        return combined.contains("app check", ignoreCase = true)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isAppCheckFailure(e)) return false
        if (e is RequestTimeoutException || e is QuotaExceededException || e is UnknownException || e is IOException) {
            return true
        }
        val message = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        if (NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }

    private fun mapAiException(e: Exception): Exception {
        if (isAppCheckFailure(e)) {
            return IllegalStateException(
                "Token App Check perangkat ini belum terdaftar di Firebase Console. Buka Menu Admin > Diagnostik Sistem untuk menyalin Debug Token, lalu tambahkan di Firebase Console > App Check > Manage debug tokens."
            )
        }
        val msg = e.message.orEmpty()
        val lower = "$msg ${e.cause?.message.orEmpty()}".lowercase()
        val causeMsg = e.cause?.message?.takeIf { it.isNotBlank() }
        if (e is UnknownException || "something unexpected happened" in lower) {
            val detail = causeMsg?.let { " ($it)" } ?: ""
            return IllegalStateException(
                "Layanan AI mengalami gangguan sementara$detail. Silakan coba ketuk Tulis Bab lagi beberapa detik lagi."
            )
        }
        if (e is QuotaExceededException || "rate limit" in lower || "429" in lower || "quota" in lower) {
            return IllegalStateException("Batas permintaan AI sementara tercapai. Tunggu beberapa detik lalu coba lagi.")
        }
        if (e is RequestTimeoutException || e is TimeoutCancellationException) {
            return IllegalStateException("Waktu permintaan AI habis karena server sedang padat. Silakan coba lagi.")
        }
        if (e is ResponseStoppedException || "max_tokens" in lower || "max tokens" in lower) {
            return IllegalStateException(
                "Hasil teks AI melebihi batas panjang satu respons. Coba ringkas instruksi atau proses bagian yang lebih kecil."
            )
        }
        if ("overload" in lower || "high demand" in lower || "unavailable" in lower || "503" in lower || "504" in lower) {
            return IllegalStateException("Server AI sedang padat/overload setelah beberapa kali percobaan otomatis. Tunggu beberapa detik lalu coba lagi.")
        }
        return e
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        val attempts = listOf(
            Triple(primaryModel, PRIMARY_TIMEOUT_MS, 0L),
            Triple(fallbackModel, FALLBACK_TIMEOUT_MS, 1_000L),
            Triple(secondaryModel, FALLBACK_TIMEOUT_MS, 1_800L),
            Triple(fallbackModel, FALLBACK_TIMEOUT_MS, 2_500L)
        )
        var lastError: Exception? = null
        for ((idx, attempt) in attempts.withIndex()) {
            val (model, timeoutMs, backoffMs) = attempt
            if (backoffMs > 0L) {
                currentCoroutineContext().ensureActive()
                delay(backoffMs)
            }
            try {
                return withTimeout(timeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Academic attempt ${idx + 1} timed out after ${timeoutMs}ms", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) {
                    Log.e(TAG, "Academic attempt ${idx + 1} non-transient failure", e)
                    throw mapAiException(e)
                }
                Log.w(TAG, "Academic attempt ${idx + 1} transient failure (${e.message})", e)
                lastError = e
            }
        }
        throw mapAiException(lastError ?: IllegalStateException("Layanan AI sedang sibuk."))
    }

    private val queryExpansionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "primaryEnglish" to Schema.string(description = "Concise academic English search query for the main topic (4-7 words)"),
                "impactEnglish" to Schema.string(description = "Academic English query focusing on outcomes, effects, or benefits (4-7 words)"),
                "riskEnglish" to Schema.string(description = "Academic English query focusing on challenges, risks, limitations, or ethics (4-7 words)"),
                "indonesianQuery" to Schema.string(description = "Concise Indonesian academic search query (3-6 words)")
            )
        )
    }

    private val evidenceMatrixSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "rows" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "refIndex" to Schema.integer(description = "1-based index matching the provided reference list"),
                            "method" to Schema.string(description = "Study design or method in Indonesian, e.g. Kuantitatif survei, Kualitatif, SLR, Yuridis normatif, or Tidak disebutkan di abstrak"),
                            "sampleOrContext" to Schema.string(description = "Sample, population, or context in Indonesian, max 12 words, or Tidak disebutkan di abstrak"),
                            "keyFinding" to Schema.string(description = "Concise factual main finding ONLY from the provided abstract/title in Indonesian, max 28 words"),
                            "limitationOrNote" to Schema.string(description = "Short honesty note on evidence availability, e.g. Berdasarkan abstrak publik or Abstrak belum tersedia")
                        )
                    ),
                    description = "One row per provided reference in exact refIndex order"
                )
            )
        )
    }

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryQueryModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, queryExpansionSchema, 4096)
    }

    private val fallbackQueryModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, queryExpansionSchema, 4096)
    }

    private val secondaryQueryModel by lazy {
        createJsonModel("gemini-3.8-flash", ThinkingLevel.LOW, queryExpansionSchema, 4096)
    }

    private val primaryMatrixModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, evidenceMatrixSchema, 8192)
    }

    private val fallbackMatrixModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, evidenceMatrixSchema, 8192)
    }

    private val secondaryMatrixModel by lazy {
        createJsonModel("gemini-3.8-flash", ThinkingLevel.LOW, evidenceMatrixSchema, 8192)
    }

    suspend fun expandAcademicQueries(topicTitle: String): Map<String, String> {
        val prompt = """
            Anda adalah asisten riset akademik setara Elicit AI.
            Dari topik penelitian berikut: "$topicTitle"
            Susun 4 kueri pencarian jurnal ilmiah yang spesifik, bebas kata perintah ("buatkan/makalah/jurnal"), dan optimal untuk OpenAlex, Semantic Scholar, dan Crossref:
            - primaryEnglish: kueri akademik bahasa Inggris utama (4–7 kata kunci).
            - impactEnglish: kueri bahasa Inggris untuk dampak/manfaat/efektivitas.
            - riskEnglish: kueri bahasa Inggris untuk tantangan/risiko/keterbatasan/etika.
            - indonesianQuery: kueri akademik bahasa Indonesia untuk SINTA/Garuda.
        """.trimIndent()
        return try {
            val raw = runJsonWithFallback(primaryQueryModel, fallbackQueryModel, secondaryQueryModel, prompt)
            val obj = JSONObject(raw)
            mapOf(
                "primaryEnglish" to obj.optString("primaryEnglish").trim(),
                "impactEnglish" to obj.optString("impactEnglish").trim(),
                "riskEnglish" to obj.optString("riskEnglish").trim(),
                "indonesianQuery" to obj.optString("indonesianQuery").trim()
            ).filterValues { it.length >= 3 }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Query expansion skipped (${e.message}); falling back to deterministic keywords")
            emptyMap()
        }
    }

    suspend fun extractEvidenceMatrix(
        topicTitle: String,
        references: List<ReferenceItem>
    ): List<EvidenceMatrixRow> {
        if (references.isEmpty()) return emptyList()
        val sourceList = references.mapIndexed { idx, ref ->
            val absText = ref.directQuote.ifBlank { "Abstrak belum tersedia pada metadata sumber." }.take(1200)
            """
            [${idx + 1}] Judul: ${ref.title}
            Penulis: ${ref.authors} | Tahun: ${ref.year.ifBlank { "t.t." }} | Jurnal: ${ref.journalName.ifBlank { "-" }} | Sumber: ${ref.sourceDb}
            Abstrak/Kutipan: $absText
            """.trimIndent()
        }.joinToString("\n\n")

        val prompt = """
            Anda adalah mesin ekstraksi bukti ilmiah bergaya Elicit AI.
            Untuk topik "$topicTitle", ekstrak matriks perbandingan terstruktur dari ${references.size} artikel berikut.
            ATURAN KEJUJURAN KETAT:
            - Gunakan HANYA fakta yang benar-benar tertulis pada judul dan abstrak di bawah.
            - Jika metode, sampel, atau temuan tidak disebutkan dalam abstrak, tulis jujur "Tidak disebutkan di abstrak".
            - JANGAN mengarang angka statistik, jumlah sampel, atau hasil penelitian.
            - Tulis dalam Bahasa Indonesia baku (EYD V) yang ringkas dan padat.

            Daftar Sumber:
            $sourceList
        """.trimIndent()

        return try {
            val raw = runJsonWithFallback(primaryMatrixModel, fallbackMatrixModel, secondaryMatrixModel, prompt)
            val rowsArr = JSONObject(raw).optJSONArray("rows") ?: return emptyList()
            val extracted = mutableMapOf<Int, EvidenceMatrixRow>()
            for (i in 0 until rowsArr.length()) {
                val r = rowsArr.optJSONObject(i) ?: continue
                val refIdx = r.optInt("refIndex", i + 1)
                if (refIdx !in 1..references.size) continue
                val ref = references[refIdx - 1]
                extracted[refIdx] = EvidenceMatrixRow(
                    refIndex = refIdx,
                    citationLabel = formatShortAuthorYear(ref),
                    method = r.optString("method").trim().ifBlank { "Tidak disebutkan di abstrak" },
                    sampleOrContext = r.optString("sampleOrContext").trim().ifBlank { "Tidak disebutkan di abstrak" },
                    keyFinding = r.optString("keyFinding").trim().ifBlank { ref.directQuote.take(160).ifBlank { "Temuan belum tersedia pada abstrak." } },
                    limitationOrNote = r.optString("limitationOrNote").trim().ifBlank {
                        if (ref.directQuote.length >= 60 && !ref.directQuote.contains("belum tersedia", ignoreCase = true)) {
                            "Berdasarkan abstrak publik"
                        } else {
                            "Abstrak terbatas"
                        }
                    }
                )
            }
            references.mapIndexed { idx, ref ->
                extracted[idx + 1] ?: EvidenceMatrixRow(
                    refIndex = idx + 1,
                    citationLabel = formatShortAuthorYear(ref),
                    method = "Tidak disebutkan di abstrak",
                    sampleOrContext = "Tidak disebutkan di abstrak",
                    keyFinding = ref.directQuote.take(180).ifBlank { "Abstrak belum tersedia pada metadata sumber." },
                    limitationOrNote = "Metadata ringkas"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Evidence matrix extraction failed (${e.message})")
            emptyList()
        }
    }

    private suspend fun runJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        tertiary: GenerativeModel,
        prompt: String
    ): String {
        val attempts = listOf(
            Triple(primary, PRIMARY_TIMEOUT_MS, 0L),
            Triple(fallback, FALLBACK_TIMEOUT_MS, 1_000L),
            Triple(tertiary, FALLBACK_TIMEOUT_MS, 1_800L),
            Triple(fallback, FALLBACK_TIMEOUT_MS, 2_500L)
        )
        var lastError: Exception? = null
        for ((idx, attempt) in attempts.withIndex()) {
            val (model, timeoutMs, backoffMs) = attempt
            if (backoffMs > 0L) {
                currentCoroutineContext().ensureActive()
                delay(backoffMs)
            }
            try {
                val res = withTimeout(timeoutMs) {
                    val buf = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buf.append(chunk.text.orEmpty())
                    }
                    buf.toString()
                }
                if (res.isNotBlank()) return res
                lastError = IllegalStateException("Respons JSON kosong.")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "JSON attempt ${idx + 1} timed out", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientAiFailure(e)) throw mapAiException(e)
                Log.w(TAG, "JSON attempt ${idx + 1} transient error (${e.message})", e)
                lastError = e
            }
        }
        throw mapAiException(lastError ?: IllegalStateException("Layanan AI sedang sibuk."))
    }

    private fun formatShortAuthorYear(ref: ReferenceItem): String {
        val list = CitationFormatter.splitAuthorNames(ref.authors)
        val firstSurname = CitationFormatter.extractFirstAuthorSurname(ref.authors)
        val year = ref.year.ifBlank { "t.t." }
        return when {
            list.size >= 3 -> "$firstSurname dkk., $year"
            list.size == 2 -> {
                val secondSurname = CitationFormatter.extractFirstAuthorSurname(list[1])
                if (secondSurname.isNotBlank() && secondSurname != "Anonim") {
                    "$firstSurname & $secondSurname, $year"
                } else {
                    "$firstSurname dkk., $year"
                }
            }
            else -> "$firstSurname, $year"
        }
    }

    fun streamSectionDraft(
        doc: AcademicDocument,
        section: DocumentSection,
        references: List<ReferenceItem>,
        extraInstruction: String,
        evidenceMatrix: List<EvidenceMatrixRow> = emptyList()
    ): Flow<String> = flow {
        val refContext = if (references.isEmpty()) {
            "Belum ada referensi tersimpan. Jangan mengarang penulis atau DOI fiktif."
        } else {
            val matrixByIdx = evidenceMatrix.associateBy { it.refIndex }
            references.mapIndexed { idx, ref ->
                val tag = CitationFormatter.formatInTextOrFootnote(ref, doc.parsedCitationStyle, doc.parsedCitationMode, idx + 1)
                val entry = CitationFormatter.formatBibliography(ref, doc.parsedCitationStyle, idx + 1)
                val row = matrixByIdx[idx + 1]
                val matrixNote = if (row != null) {
                    " | Metode: ${row.method} | Konteks: ${row.sampleOrContext} | Temuan inti: ${row.keyFinding}"
                } else ""
                val formattedTag = if (tag.startsWith("(") || tag.startsWith("[")) tag else "[$tag]"
                val pageLabel = CitationFormatter.extractPageLabel(ref)
                val pageNote = if (pageLabel.isNotBlank()) "hlm. $pageLabel" else "nomor halaman tidak tersedia"
                "- $formattedTag $entry$matrixNote | Halaman: $pageNote | Abstrak/Kutipan: \"${ref.directQuote.take(700)}\" (${ref.quotePageNote})"
            }.joinToString("\n")
        }

        val currentIndoDate = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("id", "ID")).format(java.util.Date())
        val authorDisplay = doc.authorName.ifBlank { "Penyusun" }
        val courseDisplay = doc.courseName.ifBlank { "mata kuliah terkait" }
        val lecturerDisplay = if (doc.lecturerName.isNotBlank()) "dosen pengampu mata kuliah $courseDisplay (${doc.lecturerName})" else "dosen pengampu mata kuliah $courseDisplay"
        val refCountNote = if (references.isNotEmpty()) "${references.size} artikel penelitian" else "literatur akademik yang tersedia"

        val lowerTitle = section.sectionTitle.lowercase()
        val isJournal = doc.parsedDocType == com.example.data.model.DocumentType.JURNAL
        val isIazMakalah = com.example.data.model.IazMakalahHelper.isIazMakalah(doc)
        val isLaporanPenelitian = com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(doc)
        val isCatalogTemplate = com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(doc.campusTemplate)
        val isRpsObe = com.example.data.model.AcademicTemplateCatalogHelper.isRpsObeTemplateId(doc.campusTemplate)
        val isLaporanPkm = doc.campusTemplate.trim() == com.example.data.model.AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID
        val isProposalPenelitian = doc.campusTemplate.trim() == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID
        val isProposalPkm = doc.campusTemplate.trim() == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID
        val isProposalSkripsi = doc.campusTemplate.trim() == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID
        val isAbdiUnisap = com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisap(doc)
        val isIches = com.example.data.model.IchesJournalHelper.isIches(doc)
        val isJournalAbstract = isJournal && (lowerTitle.contains("abstrak") || lowerTitle.contains("abstract"))
        val isJournalConclusion = isJournal && (lowerTitle.contains("kesimpulan") || lowerTitle.contains("simpulan") || lowerTitle.contains("conclusion") || lowerTitle.contains("penutup"))
        val sectionSpecificGuidance = if (isRpsObe) {
            val mkName = doc.courseName.ifBlank { doc.title.ifBlank { "Mata Kuliah" } }
            val prodiName = doc.studyProgram.ifBlank { "Program Studi Ekonomi Syariah (S1)" }
            val facultyName = doc.faculty.ifBlank { "Fakultas Ekonomi dan Bisnis Islam" }
            val lecturerText = doc.lecturerName.ifBlank { doc.authorName.ifBlank { "[Nama Lengkap Dosen, Gelar]" } }
            when {
                lowerTitle.contains("kontrak perkuliahan") -> """
                    - Tulis **Identitas & Kontrak Perkuliahan** resmi Institut KH. Abu Zairi ($facultyName — $prodiName) untuk mata kuliah "$mkName" dengan dosen pengampu $lecturerText.
                    - Sertakan tabel Markdown identitas MK (`| Komponen | Keterangan | Komponen | Keterangan |` — biarkan `[Kode MK]`, `[2/3] SKS`, dan `[Nomor]` sebagai placeholder bila tidak diberikan, JANGAN mengarang NIDN/kode dokumen fiktif), lalu DESKRIPSI MATA KULIAH, CPL PRODI (CPL-1 s.d. CPL-4 berbasis nilai Islam/OBE), STRATEGI PEMBELAJARAN (16 pertemuan blended learning, Case Study, PBL, PjBL), dan ETIKA PERKULIAHAN (toleransi 15 menit, kehadiran min. 75%, etika berpakaian).
                    - Jangan mengulang judul subbab di baris pertama.
                """.trimIndent()
                lowerTitle.contains("analisis pembelajaran") -> """
                    - Tulis **Pemetaan Alur CPL ke CPMK (Minggu 1–16)** untuk mata kuliah "$mkName" secara jelas dan sistematis:
                      * Baris pemetaan: CPL-1 & CPL-2 -> CPMK-1 (Minggu 1–3) | CPL-2 & CPL-3 -> CPMK-2 (Minggu 4–7) | CPL-3 -> CPMK-3 (Minggu 9–11) | CPL-4 -> CPMK-4 (Minggu 12–15).
                      * Alur bernomor 1–6 mencakup CPMK-1 (Mg 1–3), CPMK-2 (Mg 4–7 termasuk Case Study 1), MINGGU 8: EVALUASI / UTS (15%), CPMK-3 (Mg 9–11), CPMK-4 (Mg 12–15 termasuk PjBL Minggu 14), dan MINGGU 16: EVALUASI / UAS (15%).
                """.trimIndent()
                lowerTitle.contains("identitas rps") || lowerTitle.contains("otorisasi") -> """
                    - Tulis tabel Markdown **Identitas RPS** (`| Mata Kuliah | Kode | Rumpun MK | Bobot (SKS) | Semester | Tgl Penyusunan |`) untuk "$mkName" (pakai placeholder `[Kode MK]`, `[Ganjil/Genap]`, `[Tanggal]` bila belum diberikan) diikuti blok Otorisasi Dokumen (Pengembang RPS: $lecturerText, Koordinator RMK: [Nama Koordinator], Ka. Prodi: [Nama Kaprodi]). JANGAN mengarang nama pejabat atau NIP/NIDN.
                """.trimIndent()
                lowerTitle.contains("matriks") || lowerTitle.contains("16 minggu") -> """
                    - WAJIB tulis **Matriks Rencana Pembelajaran 16 Minggu** dalam tabel Markdown baku TANPA baris kosong antarbaris tabel:
                      | Mg | Sub-CPMK | Indikator Penilaian | Kriteria & Teknik | Bentuk, Metode & Media | Materi [Referensi] | Bobot (%) |
                      |---|---|---|---|---|---|---|
                    - WAJIB lengkap TEPAT 16 baris (Mg 1 s.d. Mg 16): Mg 8 adalah UTS (bobot 15%), Mg 16 adalah UAS (bobot 15%), Mg 5 memuat Case Study 1 (10%), Mg 14 memuat Project Based Learning / PjBL (10%), dan minggu lainnya masing-masing 5% sehingga **TOTAL BOBOT TEPAT 100%** (10×5 + 2×10 + 2×15 = 100%).
                    - Setiap topik minggu, indikator, metode, dan materi harus spesifik dan relevan untuk mata kuliah "$mkName". Gunakan referensi nyata dari daftar terverifikasi bila ada atau buku rujukan akademik standar yang kredibel tanpa mengarang DOI palsu.
                """.trimIndent()
                lowerTitle.contains("referensi") -> """
                    - Tulis **Daftar Referensi Utama (Format APA)** berisi 6–10 referensi buku/regulasi/artikel ilmiah yang relevan dengan mata kuliah "$mkName", diurutkan alfabetis A–Z. Utamakan sumber dari daftar referensi terverifikasi di atas; bila menggunakan literatur buku ajar klasik, JANGAN mengarang DOI atau URL palsu.
                """.trimIndent()
                lowerTitle.contains("rubrik") -> """
                    - Tulis kalimat pengantar singkat lalu tabel Markdown **Rubrik Penilaian CPMK (Skala 0–100)** yang disesuaikan dengan konteks "$mkName":
                      | Kriteria | Beginning (0–30) | Developing (31–50) | Proficient (51–79) | Exemplary (80–100) |
                      |---|---|---|---|---|
                    - Sertakan 4 baris kriteria wajib: Deskripsi, Pemahaman, Kelengkapan, dan Relevansi.
                """.trimIndent()
                lowerTitle.contains("rencana tugas") || lowerTitle.contains("rtm") -> """
                    - Tulis tabel Markdown **Rencana Tugas Mahasiswa (RTM) — Project Based Learning (PjBL)** untuk mata kuliah "$mkName":
                      | Komponen RTM | Uraian Tugas |
                      |---|---|
                    - Sertakan 6 baris wajib: Mata Kuliah / Kode, Bentuk Tugas (Project Based Learning / PjBL), Judul Tugas (Minggu ke-14), Sub-CPMK (Minggu 9–13), Format Luaran, dan Indikator Penilaian (persentase bobot komponen tugas WAJIB berjumlah 100%).
                """.trimIndent()
                else -> "- Susun bagian \"$section.sectionTitle\" sesuai Template Wajib Perangkat Pembelajaran & RPS OBE Institut KH. Abu Zairi untuk mata kuliah \"$mkName\"."
            }
        } else if (isLaporanPkm) {
            val docYear = doc.year.ifBlank { "2026" }
            when {
                lowerTitle.contains("kata pengantar") -> """
                    - Tulis **Kata Pengantar** Laporan Kegiatan PKM berjudul "${doc.title}" (2–3 paragraf resmi, diawali rasa syukur kepada Allah Swt., terima kasih kepada pengurus mitra, tokoh masyarakat, pemerintah desa, dan LP2M Institut KH. Abu Zairi Bondowoso).
                    - DILARANG menambahkan sitasi akademik dan DILARANG mengarang nama pejabat atau nomor SK.
                """.trimIndent()
                lowerTitle.contains("tujuan") -> """
                    - Tulis 4 poin bernomor (1.–4.) tujuan kegiatan PKM "${doc.title}" yang operasional dan konkret, TANPA sitasi.
                """.trimIndent()
                lowerTitle.contains("kesimpulan") || lowerTitle.contains("rekomendasi") -> """
                    - Tulis bagian "${section.sectionTitle}" secara padat, konkret, dan aplikatif berdasarkan ruang lingkup PKM "${doc.title}". DILARANG menambahkan sitasi baru atau mengarang angka statistik lapangan fiktif.
                """.trimIndent()
                else -> """
                    - Tulis bagian "${section.sectionTitle}" sesuai **Template Wajib Laporan Kegiatan PKM Institut KH. Abu Zairi** (tahun $docYear), bahasa Indonesia baku EYD V, sistematis dan aplikatif (2–4 paragraf atau poin rapi).
                    - Jangan mengarang data lapangan, jumlah peserta, tanggal pelaksanaan, nominal anggaran, atau nama desa/pejabat fiktif — gunakan placeholder `[...]` jika belum diberikan pengguna.
                    - DILARANG mengulang judul subbab di baris pertama.
                """.trimIndent()
            }
        } else if (isProposalSkripsi) {
            when {
                lowerTitle.contains("penelitian terdahulu") -> """
                    - Tulis kalimat pengantar singkat lalu sajikan tabel Markdown baku 6 kolom:
                      | No | Peneliti (Tahun) — Judul | Metode | Hasil Penelitian | Persamaan | Perbedaan |
                      |---|---|---|---|---|---|
                    - Isi 3–5 baris studi terbaik yang BENAR-BENAR ada pada daftar referensi terverifikasi di atas. JANGAN mengarang peneliti, tahun, judul, atau DOI fiktif.
                """.trimIndent()
                lowerTitle.contains("kerangka berfikir") -> """
                    - Tulis narasi singkat alur pikir penelitian lalu diagram konseptual format persis agar dirender otomatis:
                      Gambar 1. Bagan Kerangka Berfikir Penelitian
                      (Ilustrasi Konseptual: Fenomena & Masalah -> Kajian Teori & Penelitian Terdahulu -> Analisis Data -> Temuan & Kesimpulan)
                      Sumber: data diolah oleh peneliti.
                """.trimIndent()
                lowerTitle.contains("identifikasi") || lowerTitle.contains("rumusan masalah") || lowerTitle.contains("tujuan penelitian") -> """
                    - Tulis poin bernomor (1., 2., 3.) yang tajam, operasional, dan selaras satu sama lain dengan judul "${doc.title}". DILARANG menambahkan sitasi pada bagian ini.
                """.trimIndent()
                else -> """
                    - Tulis bagian "${section.sectionTitle}" sesuai **Template Wajib Proposal Skripsi Institut KH. Abu Zairi** (BAB I–III), bahasa Indonesia akademik baku EYD V (2–5 paragraf padat atau poin rapi), sitasi APA 7 hanya dari daftar referensi terverifikasi di atas.
                    - DILARANG mengulang judul subbab di baris pertama dan DILARANG mengarang data lapangan, responden, atau NUPTK fiktif.
                """.trimIndent()
            }
        } else if (isProposalPenelitian) {
            when {
                lowerTitle.contains("jadwal kerja") -> """
                    - Tulis tabel Markdown **L. Rencana dan Jadwal Kerja** 4 bulan:
                      | No. | Kegiatan | Bulan I | Bulan II | Bulan III | Bulan IV |
                      |---|---|---|---|---|---|
                    - Isi 6 tahap kegiatan penelitian yang relevan dengan "${doc.title}" menggunakan tanda ✓ pada kolom bulan pelaksanaan.
                """.trimIndent()
                lowerTitle.contains("rencana anggaran") -> """
                    - Uraikan komponen biaya penelitian sesuai pagu LP2M Institut KH. Abu Zairi (transportasi & pengumpulan data, bahan habis pakai/ATK, dokumentasi & transkripsi, pengolahan data, FGD/seminar validasi, serta publikasi luaran). Gunakan placeholder `Rp [Nominal]` bila angka belum ditentukan pengguna.
                """.trimIndent()
                lowerTitle.contains("identifikasi") || lowerTitle.contains("tujuan") || lowerTitle.contains("manfaat") || lowerTitle.contains("kerangka pemecahan") || lowerTitle.contains("evaluasi") -> """
                    - Tulis poin bernomor yang konkret, operasional, dan selaras dengan judul "${doc.title}" sesuai Template Wajib Proposal Penelitian LP2M Institut KH. Abu Zairi. Tanpa sitasi paksa.
                """.trimIndent()
                else -> """
                    - Tulis bagian "${section.sectionTitle}" sesuai **Template Wajib Proposal Penelitian LP2M Institut KH. Abu Zairi** (format A–M), bahasa Indonesia baku EYD V, sitasi APA 7 hanya dari daftar referensi terverifikasi di atas.
                    - DILARANG mengulang judul subbab di baris pertama dan DILARANG mengarang data lapangan atau DOI palsu.
                """.trimIndent()
            }
        } else if (isProposalPkm) {
            when {
                lowerTitle.contains("jadwal kerja") -> """
                    - Tulis tabel Markdown **L. Rencana dan Jadwal Kerja** 4 bulan:
                      | No | Kegiatan | Bulan I | Bulan II | Bulan III | Bulan IV |
                      |---|---|---|---|---|---|
                    - Isi 6 tahap kegiatan pengabdian untuk "${doc.title}" menggunakan tanda ✓ pada kolom bulan pelaksanaan.
                """.trimIndent()
                lowerTitle.contains("rencana anggaran") -> """
                    - Tulis tabel Markdown **M. Rencana Anggaran** 6 komponen:
                      | NO | KOMPONEN | VOLUME | SATUAN | KETERANGAN |
                      |---|---|---|---|---|
                    - Sertakan 6 komponen wajib: Persiapan dan koordinasi, Bahan sosialisasi dan ATK, Pelaksanaan kegiatan, Transportasi lokal, Monitoring dan tindak lanjut, Dokumentasi dan pelaporan (gunakan satuan `paket` tanpa mengarang pagu nominal fiktif).
                """.trimIndent()
                lowerTitle.contains("tim pelaksana") -> """
                    - Tulis tabel Markdown **N. Tim Pelaksana dan Pembagian Tugas**:
                      | NO | NAMA | KEDUDUKAN | TUGAS UTAMA |
                      |---|---|---|---|
                    - Gunakan placeholder `[Nama Ketua, Gelar]` dan `[Nama Anggota, Gelar]` bila belum diberikan pengguna; JANGAN mengarang NIDN/nama orang.
                """.trimIndent()
                lowerTitle.contains("identifikasi") || lowerTitle.contains("tujuan") || lowerTitle.contains("manfaat") || lowerTitle.contains("kerangka pemecahan") || lowerTitle.contains("evaluasi") || lowerTitle.contains("luaran") -> """
                    - Tulis poin bernomor yang konkret, terukur, dan selaras dengan "${doc.title}" sesuai Template Wajib Proposal PKM LP2M Institut KH. Abu Zairi. Tanpa sitasi paksa.
                """.trimIndent()
                else -> """
                    - Tulis bagian "${section.sectionTitle}" sesuai **Template Wajib Proposal PKM LP2M Institut KH. Abu Zairi** (format A–P), bahasa Indonesia baku EYD V, sitasi APA 7 hanya dari daftar referensi terverifikasi di atas.
                    - DILARANG mengulang judul subbab di baris pertama dan DILARANG mengarang data lapangan atau DOI palsu.
                """.trimIndent()
            }
        } else if (isLaporanPenelitian) {
            val authorRev = com.example.data.model.LaporanPenelitianHelper.formatAuthorReverse(doc.authorName)
            val docYear = doc.year.ifBlank { com.example.data.model.LaporanPenelitianHelper.DEFAULT_YEAR }
            val campus = doc.campusName.ifBlank { com.example.data.model.LaporanPenelitianHelper.DEFAULT_INSTITUTION }
            when {
                lowerTitle.contains("kata pengantar") -> """
                    - Tulis **KATA PENGANTAR** persis mengikuti format Template Laporan Penelitian LP2M ($campus) — TANPA mengulang judul "KATA PENGANTAR":
                      Assalamu'alaikum Warahmatullahi Wabarakatuh

                      Penulis ucapkan hamdan wa syukron lillah atas limpahan rahmat dan bimbingan Allah SWT, penelitian yang berjudul "${doc.title}" dapat selesai dengan baik. Semoga hasil penelitian ini bermanfaat bagi semuanya. Sholawat dan salam semoga tetap tercurahkan kepada junjungan kita Nabi Agung Muhammad SAW yang telah membimbing kita minadz al dzulum ila an-nur.

                      Penulis menyampaikan rasa hormat serta ucapan terima kasih kepada berbagai pihak yang telah memberikan kontribusi baik secara moril maupun materiil, baik langsung maupun tidak langsung, di antaranya:
                      1. Ketua $campus, [Nama Pimpinan & Gelar].
                      2. Pimpinan, rekan-rekan dosen, dan segenap civitas akademika $campus.
                      3. Lembaga Penelitian dan Pengabdian kepada Masyarakat (LP2M) $campus yang telah membantu penulis.

                      Semoga semua kebaikan dan keikhlasan yang telah membantu mendapat balasan dari Allah SWT. Akhir kata kami berharap semoga hasil penelitian ini bermanfaat bagi para pembaca. Amin...
                    - ATURAN WAJIB: JANGAN menambahkan sitasi akademik dan JANGAN menambahkan blok tanda tangan (tanda tangan otomatis dirender di sisi kanan halaman).
                """.trimIndent()
                lowerTitle.contains("abstrak") || lowerTitle.contains("abstract") -> """
                    - Tulis bagian **ABSTRAK & ABSTRACT** dwibahasa sesuai Template Laporan Penelitian dengan urutan PERSIS:
                      Abstrak:
                      $authorRev, $docYear, ${doc.title}
                      [Satu paragraf 150–250 kata memuat latar belakang masalah, tujuan penelitian, metode penelitian (pendekatan dan sumber data), hasil/temuan utama, serta kesimpulan dan rekomendasi singkat.]
                      Kata Kunci: [kata kunci 1], [kata kunci 2], [kata kunci 3], [kata kunci 4]

                      Abstract:
                      $authorRev, $docYear, [English translation of "${doc.title}"]
                      [One paragraph English translation of 150–250 words covering background, research purpose, methodology, main findings, and brief recommendations.]
                      Keywords: [keyword 1], [keyword 2], [keyword 3], [keyword 4]
                    - ATURAN KETAT: DILARANG mencantumkan sitasi atau daftar pustaka di dalam Abstrak/Abstract.
                """.trimIndent()
                lowerTitle.contains("latar belakang") -> """
                    - Tulis **A. Latar Belakang** (4–6 paragraf sistematis) menguraikan fenomena/masalah secara global hingga nasional/lokal, fakta atau regulasi pendukung, serta urgensi mengapa penelitian "${doc.title}" penting dilakukan.
                    - DILARANG mengulang judul subbab di baris pertama. Gunakan sitasi APA 7 hanya dari daftar referensi terverifikasi di atas (sertakan hlm. jika tersedia di metadata).
                """.trimIndent()
                lowerTitle.contains("rumusan masalah") -> """
                    - Tulis **B. Rumusan Masalah** langsung berupa 3 poin pertanyaan bernomor:
                      1. Bagaimana [pertanyaan penelitian 1 terkait "${doc.title}"]?
                      2. Bagaimana [pertanyaan penelitian 2]?
                      3. Bagaimana [pertanyaan penelitian 3]?
                    - DILARANG mengulang judul subbab dan DILARANG menambahkan sitasi apa pun.
                """.trimIndent()
                lowerTitle.contains("tujuan penelitian") -> """
                    - Tulis **C. Tujuan Penelitian** langsung berupa 3 poin bernomor sejajar dengan Rumusan Masalah:
                      1. Untuk mengetahui ...
                      2. Untuk memahami ...
                      3. Untuk menganalisis ...
                    - DILARANG mengulang judul subbab dan DILARANG menambahkan sitasi apa pun.
                """.trimIndent()
                lowerTitle.contains("kajian terdahulu") -> """
                    - Tulis **D. Kajian Terdahulu** diawali kalimat pengantar:
                      Pada bagian ini penulis menyajikan beberapa penelitian terdahulu sebagai pembanding dengan penelitian ini.
                    - Lalu sajikan tepat di bawahnya tabel Markdown baku berjudul:
                      Tabel 1.1 Kajian Terdahulu
                      | No | Penulis, Tahun, Judul | Hasil Penelitian | Persamaan | Perbedaan |
                      | --- | --- | --- | --- | --- |
                      (Isi 3–5 baris studi terbaik yang BENAR-BENAR berasal dari daftar referensi terverifikasi di atas — JANGAN mengarang nama penulis atau tahun!)
                    - Tepat di bawah tabel, tulis baris sumber:
                      Sumber: data diolah oleh peneliti, $docYear.
                """.trimIndent()
                lowerTitle.contains("kerangka berfikir") -> """
                    - Tulis **E. Kerangka Berfikir Penelitian** berupa 1–2 paragraf penjelasan alur pikir penelitian yang menghubungkan topik, perspektif teori/hukum, hingga temuan solusi.
                    - Kemudian wajib tulis diagram konseptual format persis agar dirender sebagai bagan alur:
                      Gambar 1. Bagan Kerangka Berfikir Penelitian
                      (Ilustrasi Konseptual: Fenomena & Masalah -> Kajian Pustaka & Regulasi -> Analisis Normatif/Empiris -> Temuan & Solusi)
                      Sumber: data diolah oleh peneliti, $docYear.
                """.trimIndent()
                section.chapterGroup.contains("KAJIAN PUSTAKA", ignoreCase = true) -> """
                    - Tulis uraian subbab **${section.sectionTitle}** pada **BAB II KAJIAN PUSTAKA** secara mendalam (3–5 paragraf mengalir), menjelaskan pengertian, konsep dasar, atau perspektif hukum/teori terkait "${doc.title}".
                    - DILARANG mengulang judul subbab di baris pertama. Gunakan sitasi APA 7 hanya dari daftar referensi terverifikasi.
                """.trimIndent()
                section.chapterGroup.contains("METODOLOGI", ignoreCase = true) -> """
                    - Tulis subbab **${section.sectionTitle}** pada **BAB III METODOLOGI PENELITIAN** (1–3 paragraf ringkas, jujur, metodologis) tanpa mengulang judul subbab dan tanpa mengarang responden, informan, tanggal wawancara, atau nomor surat fiktif.
                """.trimIndent()
                section.chapterGroup.contains("BAB IV", ignoreCase = true) -> {
                    if (lowerTitle.contains("hasil penelitian")) {
                        """
                        - Tulis **B. Hasil Penelitian** pada **BAB IV HASIL DAN PEMBAHASAN** memuat keempat butir bernomor:
                          1. Upaya [Solusi/Perlindungan]: [Penjelasan temuan mendalam didukung referensi terverifikasi].
                          2. Bentuk [Perlindungan/Analisis]: [Penjelasan temuan mendalam].
                          3. Tantangan dalam Implementasi: [Penjelasan kendala faktual].
                          4. Upaya dan Solusi Penguatan: [Penjelasan solusi konkret].
                        - DILARANG mengulang judul subbab di baris pertama. Gunakan sitasi APA 7 hanya dari referensi terverifikasi.
                        """.trimIndent()
                    } else {
                        """
                        - Tulis **A. Dampak dan Kondisi Aktual** pada **BAB IV HASIL DAN PEMBAHASAN** (3–5 paragraf analitis) menguraikan dampak hukum, sosial, atau kondisi faktual berdasarkan temuan penelitian dan referensi terverifikasi.
                        - DILARANG mengulang judul subbab di baris pertama.
                        """.trimIndent()
                    }
                }
                section.chapterGroup.contains("BAB V", ignoreCase = true) -> """
                    - Tulis subbab **${section.sectionTitle}** pada **BAB V PEMBAHASAN** secara analitis, kritis, dan mendalam (3–5 paragraf) mengaitkan temuan penelitian dengan konsep, perspektif hukum/teori, problematika, dan solusi dalam "${doc.title}".
                    - DILARANG mengulang judul subbab di baris pertama. Gunakan sitasi APA 7 hanya dari referensi terverifikasi.
                """.trimIndent()
                lowerTitle.contains("kesimpulan") -> """
                    - Tulis **A. Kesimpulan** pada **BAB VI PENUTUP** berupa kesimpulan padat yang menjawab langsung seluruh Rumusan Masalah pada BAB I.
                    - DILARANG mengulang judul subbab dan **DILARANG KERAS** menambahkan pembahasan baru atau sitasi baru.
                """.trimIndent()
                lowerTitle.contains("saran") -> """
                    - Tulis **B. Saran** pada **BAB VI PENUTUP** berupa poin saran konkret bagi pemerintah/instansi terkait, masyarakat, pembuat kebijakan, akademisi/peneliti selanjutnya, dan lembaga terkait (tanpa mengulang judul subbab dan tanpa referensi fiktif).
                """.trimIndent()
                else -> "- Susun bagian ini sesuai Template Laporan Penelitian (EYD V, sitasi APA 7, tanpa mengulang judul subbab)."
            }
        } else if (isIazMakalah) {
            when {
                lowerTitle.contains("kata pengantar") -> """
                    - Tulis **KATA PENGANTAR** sesuai Buku Pedoman Penulisan Skripsi dan Makalah **Institut KH. Abu Zairi** (Bondowoso) dengan bahasa Indonesia akademik yang mudah dipahami mahasiswa (3 paragraf ringkas):
                      1. Ungkapan rasa syukur kepada Tuhan Yang Maha Esa atas terselesaikannya makalah berjudul "${doc.title}" untuk mata kuliah $courseDisplay.
                      2. Tujuan penulisan makalah serta ucapan terima kasih kepada $lecturerDisplay dan pihak yang membantu di Institut KH. Abu Zairi.
                      3. Harapan penulis agar makalah bermanfaat serta keterbukaan terhadap kritik dan saran membangun.
                    - **ATURAN WAJIB**: JANGAN membuat sitasi akademik, (Penulis, Tahun), atau rujukan daftar pustaka apa pun di dalam Kata Pengantar.
                    - Di akhir (setelah baris kosong), tulis blok tanda tangan kanan dengan format persis:
                      Bondowoso, $currentIndoDate
                      Penulis
                      [BLANK]
                      $authorDisplay
                      ${if (doc.nim.isNotBlank()) "NIM ${doc.nim}" else ""}
                    - Jangan menambah judul "KATA PENGANTAR" lagi di dalam isi teks.
                """.trimIndent()
                lowerTitle.contains("latar belakang") -> {
                    val citNote = if (doc.parsedCitationMode == com.example.data.model.CitationMode.FOOTNOTE) {
                        "Gunakan penomoran catatan kaki [1], [2] pada kalimat rujukan, dan di akhir subbab cantumkan pemisah '---' diikuti rincian catatan kaki [1] Penulis, Judul, dst. beserta nomor halaman asli (hlm. X-Y) bila tersedia di daftar referensi."
                    } else {
                        "Gunakan kutipan langsung atau tidak langsung dengan sitasi APA 7 persis sesuai tag daftar referensi di atas: sertakan nomor halaman (Penulis, Tahun, hlm. X-Y) apabila tersedia di daftar referensi; bila tidak tersedia, gunakan (Penulis, Tahun) tanpa mengarang nomor halaman."
                    }
                    """
                    - Tulis isi **1.1 Latar Belakang** sesuai pedoman Makalah Institut KH. Abu Zairi (3–5 paragraf sistematis dari konteks umum ke masalah khusus):
                      * DILARANG KERAS menuliskan atau mengulang judul bab ("BAB I PENDAHULUAN") maupun judul/nomor subbab ("${section.sectionTitle}") sebagai baris pertama. Langsung mulai dari kalimat pertama paragraf!
                      * Jelaskan alasan topik "${doc.title}" dipilih, konteks faktual, serta urgensinya untuk dikaji.
                      * Setiap kali memuat teori, konsep ilmiah, data, atau fakta, WAJIB didukung sumber ilmiah terverifikasi dari daftar referensi di atas. $citNote
                      * **LARANGAN KERAS**: Jangan pernah mengarang penulis, judul jurnal, tahun, nomor halaman, DOI, atau URL di luar daftar referensi terverifikasi.
                    """.trimIndent()
                }
                lowerTitle.contains("rumusan masalah") -> """
                    - Tulis **1.2 Rumusan Masalah** langsung berupa TEPAT 3 poin pertanyaan bernomor (1., 2., 3.) yang selaras langsung dengan konteks pada 1.1 Latar Belakang.
                    - DILARANG menuliskan kembali judul "1.2 Rumusan Masalah" di awal teks. Langsung mulai dari poin 1.
                    - Setiap poin WAJIB berbentuk kalimat tanya yang jelas dan diakhiri tanda tanya (?). Cantumkan batasan masalah singkat bila perlu agar pembahasan terarah.
                    - **ATURAN WAJIB**: JANGAN menambahkan sitasi, (Penulis, Tahun), atau rujukan pustaka pada setiap pertanyaan rumusan masalah.
                """.trimIndent()
                lowerTitle.contains("tujuan penulisan") -> """
                    - Tulis **1.3 Tujuan Penulisan** langsung berupa TEPAT 3 poin bernomor (1., 2., 3.) yang sejajar 1-banding-1 dengan 1.2 Rumusan Masalah, diawali kata kerja operasional seperti "Menjelaskan ...", "Menguraikan ...", atau "Menganalisis ..." dan diakhiri titik (.).
                    - DILARANG menuliskan kembali judul "1.3 Tujuan Penulisan" di awal teks. Langsung mulai dari poin 1.
                    - **ATURAN WAJIB**: JANGAN menambahkan sitasi atau rujukan pustaka pada daftar tujuan penulisan.
                """.trimIndent()
                lowerTitle.contains("metode penulisan") -> """
                    - Tulis isi **1.4 Metode Penulisan** (1–2 paragraf jelas) yang menjelaskan metode studi kepustakaan/kajian pustaka untuk membahas "${doc.title}" berdasarkan $refCountNote terverifikasi secara jujur tanpa mengarang survei atau wawancara fiktif.
                    - DILARANG menuliskan judul "1.4 Metode Penulisan" sebagai baris pertama. Langsung mulai dari kalimat paragraf isi.
                """.trimIndent()
                lowerTitle.contains("kesimpulan") -> """
                    - Tulis isi **3.1 Kesimpulan** sesuai pedoman Makalah Institut KH. Abu Zairi: rangkum intisari pembahasan BAB II dan jawab seluruh poin pada 1.2 Rumusan Masalah secara sistematis.
                    - DILARANG menuliskan judul "3.1 Kesimpulan" di awal teks. Langsung mulai dari kalimat isi kesimpulan.
                    - **LARANGAN TEGAS**: JANGAN menambahkan pembahasan baru, data baru, atau sitasi apa pun pada Kesimpulan.
                """.trimIndent()
                lowerTitle.contains("saran") -> """
                    - Tulis **3.2 Saran** berupa saran yang relevan dengan kesimpulan dan topik makalah "${doc.title}" (2–4 poin bernomor yang realistis dan aplikatif bagi mahasiswa, dosen/institusi, serta peneliti berikutnya, tanpa referensi fiktif).
                    - DILARANG menuliskan judul "3.2 Saran" di awal teks. Langsung mulai dari poin 1.
                """.trimIndent()
                section.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) || lowerTitle.contains("pembahasan") -> {
                    val citNote = if (doc.parsedCitationMode == com.example.data.model.CitationMode.FOOTNOTE) {
                        "Gunakan penomoran catatan kaki [1], [2] pada kalimat rujukan, dan di akhir subbab berikan pemisah '---' diikuti rincian lengkap catatan kaki [1] Penulis, Judul, dst. beserta nomor halaman asli (hlm. X-Y) bila tersedia."
                    } else {
                        "Gunakan sitasi APA 7 persis sesuai tag daftar referensi terverifikasi di atas: sertakan nomor halaman (Penulis, Tahun, hlm. X-Y) apabila tersedia di daftar referensi; bila tidak tersedia, gunakan (Penulis, Tahun) tanpa mengarang nomor halaman."
                    }
                    """
                    - Tulis subjudul "${section.sectionTitle}" dalam **BAB II PEMBAHASAN** secara sistematis, logis, dan mendalam (3–5 paragraf substansial, bukan ringkasan singkat atau pengulangan):
                      * DILARANG KERAS menuliskan atau mengulang judul bab ("BAB II PEMBAHASAN") maupun judul/nomor subbab ("${section.sectionTitle}") sebagai baris pertama teks. Langsung mulai dari kalimat pertama paragraf!
                      * Jawab langsung poin rumusan masalah yang relevan berdasarkan kajian pustaka, teori, dan data/fakta yang dapat dipertanggungjawabkan.
                      * $citNote
                      * **LARANGAN KERAS**: Jangan pernah mengarang penulis, judul jurnal, tahun, nomor halaman, DOI, atau URL fiktif.
                    """.trimIndent()
                }
                else -> "- Susun bagian ini sesuai Pedoman Makalah Institut KH. Abu Zairi (bahasa Indonesia akademik mudah dipahami, EYD V, langsung isi tanpa mengulang judul subbab)."
            }
        } else if (isAbdiUnisap) {
            when {
                isJournalAbstract -> """
                    - WAJIB mengikuti format resmi template **ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat** dengan urutan PERSIS seperti berikut (HANYA Bahasa Indonesia, 1 paragraf):
                      Abstrak:
                      [1 paragraf Bahasa Indonesia baku EYD V, 150–200 kata (MAKSIMAL 200 kata), TANPA penomoran, tabel, gambar, kutipan, maupun referensi pustaka. Wajib memuat secara ringkas dan informatif: (1) tujuan kegiatan Pengabdian kepada Masyarakat, (2) metode atau pendekatan pelaksanaan, (3) hasil atau temuan utama berupa capaian/perubahan/dampak nyata, dan (4) kesimpulan atau dampak kegiatan.]

                      Kata Kunci: kata kunci satu; kata kunci dua; kata kunci tiga; kata kunci empat; kata kunci lima
                    - ATURAN KETAT BEBAS SITASI: DILARANG mencantumkan sitasi dalam teks, nama penulis rujukan, tahun terbit, DOI, atau nomor halaman di dalam Abstrak.
                    - Hindari uraian latar belakang terlalu panjang, istilah terlalu umum, dan pengulangan informasi dari judul.
                    - Jangan menambah simbol Markdown (** / * / ###) atau blok bahasa Inggris.
                """.trimIndent()
                lowerTitle.contains("pendahuluan") -> """
                    - Tulis bagian **PENDAHULUAN** sesuai template **ABDI UNISAP** (target ~700–1.000 kata dalam 4–6 paragraf mengalir, tanpa simbol Markdown) yang WAJIB memuat keenam unsur berikut secara utuh:
                      1. Latar belakang dan akar masalah faktual yang dihadapi masyarakat atau mitra berdasarkan observasi/data/sumber ilmiah.
                      2. Urgensi kegiatan Pengabdian kepada Masyarakat.
                      3. Kajian literatur terdahulu (state of the art) yang didukung minimal 10 rujukan artikel jurnal relevan dan mutakhir dari daftar referensi terverifikasi di atas dengan sitasi APA 7 wajib (Penulis, Tahun).
                      4. Argumentasi ilmiah dan kebaruan kegiatan pengabdian dibanding pendekatan sebelumnya (tunjukkan kesenjangan kebutuhan mitra).
                      5. Tujuan pelaksanaan kegiatan pengabdian secara jelas.
                      6. Manfaat kegiatan bagi masyarakat, mitra, lembaga, atau pihak terkait.
                    - DILARANG mengarang penulis, tahun, angka statistik, lokasi mitra fiktif, atau DOI di luar daftar referensi terverifikasi.
                """.trimIndent()
                lowerTitle.contains("metode") -> """
                    - Tulis bagian **METODE PELAKSANAAN** sesuai template **ABDI UNISAP** (3–5 paragraf mengalir, tanpa simbol Markdown) yang WAJIB memuat unsur-unsur berikut secara sistematis:
                      1. Subjek, kelompok sasaran, atau mitra kegiatan.
                      2. Waktu dan lokasi kegiatan (nyatakan secara jujur bila data lapangan spesifik belum diberikan).
                      3. Langkah atau tahapan pelaksanaan kegiatan secara sistematis untuk memecahkan masalah mitra.
                      4. Metode atau pendekatan untuk menilai efektivitas atau keberhasilan program.
                      5. Instrumen atau teknik evaluasi apabila digunakan (angket, tes, lembar observasi, wawancara).
                      6. Penjelasan singkat bila diagram alir pelaksanaan diperlukan.
                      7. Indikator keberhasilan kegiatan.
                      8. Catatan Persetujuan Etik (Ethical Clearance), informed consent, dan perlindungan data pribadi/kerahasiaan identitas peserta bila relevan.
                    - DILARANG mengarang nomor surat etik, jumlah responden, tanggal pelaksanaan, atau nama komite fiktif.
                """.trimIndent()
                lowerTitle.contains("hasil") || lowerTitle.contains("pembahasan") -> """
                    - Tulis bagian **HASIL DAN PEMBAHASAN** secara terpadu sesuai template **ABDI UNISAP** (target ~1.400–2.200 kata agar naskah utuh dan mendalam, tanpa simbol Markdown) yang WAJIB mencakup:
                      1. Hasil atau temuan utama kegiatan (bukan sekadar kronologis daftar aktivitas, tetapi capaian, perubahan, dan dampak).
                      2. Data pendukung capaian kegiatan yang faktual.
                      3. Ketercapaian tujuan kegiatan.
                      4. Perbandingan kondisi mitra sebelum dan sesudah kegiatan apabila data tersedia.
                      5. Analisis dan interpretasi makna temuan.
                      6. Keterkaitan temuan dengan teori, hasil penelitian, atau kegiatan pengabdian terdahulu menggunakan sitasi APA 7 hanya dari daftar referensi terverifikasi.
                      7. Luaran atau dampak kegiatan (produk, modul, media, teknologi, peningkatan pengetahuan/keterampilan/kapasitas mitra).
                      8. Jika menyajikan tabel pendukung, gunakan format Markdown baku (tanpa baris kosong antarbaris tabel!) dengan judul "Tabel 1. Judul Tabel" di atas tabel dan rujuk/jelaskan tabel di dalam teks; untuk skema/gambar ilustrasi gunakan format persis:
                         Gambar 1. Judul Gambar
                         (Ilustrasi Konseptual: Tahap 1 -> Tahap 2 -> Tahap 3 -> Tahap 4)
                         Sumber: ...
                         agar aplikasi merender diagram kotak & panah secara otomatis; jangan mengarang URL gambar fiktif.
                    - DILARANG mengarang angka statistik, persentase peningkatan fiktif, atau DOI di luar referensi terverifikasi.
                """.trimIndent()
                isJournalConclusion -> """
                    - Tulis bagian **PENUTUP** sesuai template **ABDI UNISAP**:
                      1. WAJIB ditulis dalam **bentuk paragraf naratif** (1–3 paragraf padat, **BUKAN dalam bentuk penomoran/daftar poin**).
                      2. Menjawab tujuan kegiatan pengabdian secara langsung.
                      3. Ringkasan temuan utama tanpa mengulang uraian panjang Hasil dan Pembahasan.
                      4. Menggambarkan dampak atau perubahan yang diperoleh mitra atau masyarakat sasaran.
                      5. Mencantumkan inovasi/model/produk/praktik baik bila relevan serta rekomendasi/tindak lanjut keberlanjutan bagi mitra.
                      6. TIDAK BOLEH menambahkan pembahasan baru, data baru, atau sitasi baru.
                """.trimIndent()
                lowerTitle.contains("ucapan terima kasih") -> """
                    - Tulis bagian **UCAPAN TERIMA KASIH** secara ringkas, formal, dan proporsional (1 paragraf singkat) untuk menyampaikan penghargaan kepada mitra kegiatan, lembaga/institusi pendukung, dan pihak yang berkontribusi namun tidak memenuhi kriteria penulis.
                    - Jangan mengarang nama lembaga atau nomor hibah fiktif; gunakan penanda [Nama Mitra/Lembaga] bila belum ditentukan pengguna.
                """.trimIndent()
                lowerTitle.contains("penggunaan ai") -> """
                    - Tulis **PERNYATAAN PENGGUNAAN AI** wajib sesuai template ABDI UNISAP (1 paragraf singkat): sebutkan secara transparan bahwa penulis menggunakan perangkat Kecerdasan Artifisial generatif [nama dan versi perangkat AI] sebagai alat bantu [tujuan penggunaan, misalnya penelusuran kerangka literatur dan penyuntingan bahasa], seluruh keluaran telah diperiksa dan diverifikasi oleh penulis, penulis bertanggung jawab penuh atas keakuratan, orisinalitas, dan integritas artikel, serta perangkat AI tidak dicantumkan sebagai penulis.
                """.trimIndent()
                lowerTitle.contains("kontribusi penulis") -> """
                    - Tulis **KONTRIBUSI PENULIS** wajib sesuai template ABDI UNISAP (1 paragraf singkat) dengan format ringkas: "Penulis 1: konseptualisasi, pelaksanaan kegiatan, analisis, dan penyusunan naskah. [Penulis 2: pengumpulan data, validasi, dan penyuntingan naskah jika ada]. Seluruh penulis telah membaca dan menyetujui versi akhir artikel."
                """.trimIndent()
                lowerTitle.contains("pendanaan") -> """
                    - Tulis **PENDANAAN** wajib sesuai template ABDI UNISAP (1 paragraf singkat): nyatakan secara eksplisit bahwa apabila kegiatan tidak menerima pendanaan khusus maka "Kegiatan ini tidak menerima pendanaan khusus dari lembaga pendanaan publik, komersial, maupun nirlaba." (atau cantumkan placeholder [Nama Lembaga/Program/Nomor Kontrak] jika didanai).
                """.trimIndent()
                lowerTitle.contains("konflik kepentingan") -> """
                    - Tulis **KONFLIK KEPENTINGAN** wajib sesuai template ABDI UNISAP (1 paragraf singkat): "Penulis menyatakan tidak terdapat konflik kepentingan yang berkaitan dengan pelaksanaan kegiatan maupun penerbitan artikel ini."
                """.trimIndent()
                else -> "- Susun bagian ini sesuai template resmi ABDI UNISAP (Bahasa Indonesia baku EYD V, sitasi APA 7)."
            }
        } else if (isIches) {
            when {
                isJournalAbstract -> """
                    - WAJIB mengikuti format dwibahasa resmi template ICHES (International Conference on Humanity Education and Social) dengan urutan PERSIS seperti berikut:
                      Abstract:
                      [1 paragraf bahasa Inggris akademik formal, 150–200 kata (MAKSIMAL 200 kata), memuat secara ringkas dan jelas: isu dan fokus penelitian secara singkat, tujuan penelitian, metode penelitian, dan hasil penelitian serta kesimpulan]

                      Keywords: kata kunci satu, kata kunci dua, kata kunci tiga, kata kunci empat

                      Abstrak:
                      [1 paragraf Bahasa Indonesia baku EYD V, 150–200 kata (MAKSIMAL 200 kata), memuat secara ringkas dan jelas: isu dan fokus penelitian secara singkat, tujuan penelitian, metode penelitian, dan hasil penelitian serta kesimpulan]

                      Kata Kunci: kata kunci satu, kata kunci dua, kata kunci tiga, kata kunci empat
                    - ATURAN KETAT BEBAS SITASI: DILARANG mencantumkan sitasi dalam teks dalam bentuk apa pun di dalam Abstract maupun Abstrak — tanpa (Penulis, Tahun), tanpa [1], tanpa nama peneliti rujukan, tanpa tahun terbit, tanpa DOI, dan tanpa nomor halaman.
                    - Keywords dan Kata Kunci WAJIB terdiri atas 3–5 kata atau frase singkat (dipisahkan koma, tanpa tanda kutip dan tanpa titik di akhir).
                    - Jika terdapat istilah Arab, gunakan transliterasi **Library of Congress**.
                    - Pastikan isi Abstract (Inggris) dan Abstrak (Indonesia) saling padan dan masing-masing 150–200 kata (tidak melebihi 200 kata).
                    - Jangan menambah subjudul lain, simbol Markdown (** / * / ###), atau kalimat pengantar di luar format di atas.
                """.trimIndent()
                lowerTitle.contains("pendahuluan") || lowerTitle.contains("introduction") -> """
                    - Tulis bagian **A. Pendahuluan/ Introduction** sesuai template resmi ICHES (target ~700–1.000 kata dalam 4–6 paragraf substansial mengalir, tanpa simbol Markdown) yang WAJIB memuat:
                      1. Alasan penelitian dan konteks isu terkini topik "${doc.title}".
                      2. Rumusan masalah secara eksplisit.
                      3. Manfaat penelitian (teoretis dan/atau praktis).
                      4. Keterbaruan (novelty) dibandingkan penelitian terdahulu yang relevan dengan sitasi **innote** APA (Penulis, Tahun) hanya dari daftar referensi terverifikasi di atas.
                    - Jika terdapat istilah Arab, gunakan sistem transliterasi **Library of Congress**.
                    - DILARANG mengarang penulis, tahun, nama jurnal, angka statistik, atau DOI di luar daftar referensi terverifikasi.
                """.trimIndent()
                lowerTitle.contains("metode") || lowerTitle.contains("method") -> """
                    - Tulis bagian **B. Metode/ Research Method** sesuai template resmi ICHES (3–5 paragraf mengalir, tanpa simbol Markdown) yang WAJIB memuat kelima unsur berikut secara jelas:
                      1. Jenis penelitian.
                      2. Lokasi penelitian (atau nyatakan secara jujur jika penelitian berbasis studi pustaka/dokumen tanpa lokasi lapangan khusus).
                      3. Sumber data (primer dan/atau sekunder yang relevan).
                      4. Teknik pengumpulan data.
                      5. Alat analisis data.
                    - Kejujuran metodologis: JANGAN mengarang jumlah responden, tanggal wawancara, nama instrumen survei, atau nomor putusan fiktif apabila tidak diberikan pengguna atau sumber terverifikasi.
                    - Jika terdapat istilah Arab, gunakan sistem transliterasi **Library of Congress**.
                """.trimIndent()
                lowerTitle.contains("1. hasil") || (lowerTitle.contains("hasil") && !lowerTitle.contains("pembahasan")) -> """
                    - Tulis bagian **1. Hasil/ Results** (subbagian dari C. Hasil dan Pembahasan/ Results And Discussion) sesuai template resmi ICHES (target ~1.000–1.500 kata, tanpa simbol Markdown).
                    - Sajikan data dan temuan penelitian yang didukung sumber data valid dari daftar referensi terverifikasi dengan sitasi **innote** APA (Penulis, Tahun).
                    - Apabila menyajikan tabel pendukung, gunakan format Markdown baku (tanpa baris kosong antarbaris tabel!) dengan nomor, judul, sumber, dan tahun yang jelas:
                      Table 1. Judul Tabel
                      | No. | Kolom 1 | Kolom 2 | Keterangan |
                      | --- | --- | --- | --- |
                      | 1. | isi | isi | isi |
                      Source: Nama sumber data, 2025
                    - Apabila merujuk gambar/skema ilustrasi, gunakan format dua baris persis: "Figure 1. Judul Gambar" lalu di baris berikutnya "(Ilustrasi Konseptual: Tahap 1 -> Tahap 2 -> Tahap 3 -> Tahap 4)" beserta "Source: ..., 2025" agar dirender sebagai diagram visual otomatis; jangan mengarang URL gambar fiktif.
                    - Jika terdapat istilah Arab, gunakan sistem transliterasi **Library of Congress**.
                """.trimIndent()
                lowerTitle.contains("2. pembahasan") || lowerTitle.contains("pembahasan") || lowerTitle.contains("discussion") -> """
                    - Tulis bagian **2. Pembahasan/ Discussion** (subbagian dari C. Hasil dan Pembahasan/ Results And Discussion) sesuai template resmi ICHES (target ~1.400–2.200 kata agar total artikel mencapai 4.000–6.000 kata, tanpa simbol Markdown).
                    - Uraikan temuan penelitian, analisis kritis, dan pembahasan mendalam yang menjawab rumusan masalah serta mengaitkan hasil dengan teori dan penelitian terdahulu menggunakan sitasi **innote** APA (Penulis, Tahun) hanya dari daftar referensi terverifikasi.
                    - Jika menyajikan tabel perbandingan pendukung, beri nomor, judul ("Table 2. ..."), dan sumber beserta tahun ("Source: ..., 2025"), lalu iringi dengan analisis penulis.
                    - Jika terdapat istilah Arab, gunakan sistem transliterasi **Library of Congress**.
                    - DILARANG mengarang penulis, tahun, angka statistik, pasal, atau DOI fiktif di luar daftar referensi terverifikasi.
                """.trimIndent()
                isJournalConclusion -> """
                    - Tulis bagian **D. Kesimpulan/ Conclusion** sesuai template resmi ICHES (2–4 paragraf padat atau poin 1., 2., 3. rapi, tanpa simbol Markdown):
                      1. Memuat **intisari dari pembahasan** yang menjawab rumusan masalah.
                      2. **Ditindaklanjuti dengan rekomendasi** yang konkret dan relevan dengan hasil pembahasan.
                      3. **LARANGAN TEGAS**: TIDAK BOLEH menambahkan pembahasan baru, data/temuan baru, maupun sitasi baru di luar bagian Hasil dan Pembahasan.
                    - Jika terdapat istilah Arab, gunakan sistem transliterasi **Library of Congress**.
                """.trimIndent()
                else -> "- Susun bagian ini sesuai template resmi ICHES dengan sitasi innote APA dan transliterasi Arab Library of Congress bila relevan."
            }
        } else if (isJournal) {
            when {
                isJournalAbstract -> """
                    - WAJIB mengikuti format dwibahasa resmi Jurnal Baitul Hikmah (Institut KH Abu Zairi) dengan urutan PERSIS seperti berikut:
                      Abstract:
                      [1 paragraf bahasa Inggris akademik formal, maksimal 250 kata, memuat secara eksplisit keempat unsur: (1) tujuan penulisan/penelitian (research purpose), (2) rumusan masalah (research problem), (3) metode penulisan/penelitian (research method), dan (4) hasil penulisan/penelitian (research findings)]

                      Keywords: frase kunci satu, frase kunci dua, frase kunci tiga, frase kunci empat

                      Abstrak:
                      [1 paragraf Bahasa Indonesia baku EYD V, maksimal 250 kata, memuat secara eksplisit keempat unsur: (1) tujuan penulisan/penelitian, (2) rumusan masalah, (3) metode penulisan/penelitian, dan (4) hasil penulisan/penelitian]

                      Kata Kunci: frase kunci satu, frase kunci dua, frase kunci tiga, frase kunci empat
                    - ATURAN KETAT BEBAS SITASI: DILARANG KERAS mencantumkan sitasi dalam teks dalam bentuk apa pun di dalam Abstract maupun Abstrak — tanpa (Penulis, Tahun), tanpa (Penulis dkk., Tahun), tanpa [1], tanpa nama peneliti rujukan, tanpa tahun terbit, tanpa DOI, dan tanpa nomor halaman (hlm.).
                    - WAJIB ada DUA baris kata kunci terpisah (TIDAK BOLEH salah satu hilang): "Keywords: ..." tepat di bawah paragraf Abstract, dan "Kata Kunci: ..." tepat di bawah paragraf Abstrak.
                    - Keywords dan Kata Kunci WAJIB terdiri atas 3–5 kata atau 3–5 frase (SEBAIKNYA berupa frase bermakna 2–3 kata, dipisahkan koma, tanpa tanda kutip dan tanpa titik di akhir).
                    - Pastikan isi Abstract (Inggris) dan Abstrak (Indonesia) saling padan dan masing-masing TIDAK melebihi 250 kata.
                    - Jangan menambah subjudul lain, simbol Markdown (** / * / ###), atau kalimat pengantar di luar format di atas.
                """.trimIndent()
                lowerTitle.contains("pendahuluan") -> """
                    - Tulis bagian Pendahuluan artikel Jurnal Baitul Hikmah secara jelas, sistematis, dan padat (target ~800–1.100 kata dalam 5–7 paragraf substansial mengalir, tanpa subjudul tambahan atau simbol Markdown) yang WAJIB memuat seluruh unsur berikut secara utuh:
                      1. Latar belakang masalah: konteks isu terkini, fenomena empiris/normatif, dan alasan topik "${doc.title}" penting untuk dikaji.
                      2. Tinjauan penelitian terdahulu sebagai pembanding: sajikan dan bandingkan temuan dari penelitian dan publikasi terdahulu — utamakan sumber primer berupa artikel jurnal relevan dan publikasi terkini (baik jurnal internasional maupun nasional) yang benar-benar ada pada daftar referensi terverifikasi di atas dengan sitasi APA 7 wajib. Tegaskan posisi artikel ini sebagai karya sendiri yang orisinal.
                      3. Kesenjangan penelitian (research gap) dan urgensi: jelaskan secara eksplisit apa yang belum terjawab, belum dikaji, atau masih menyisakan perbedaan temuan dalam publikasi terdahulu sehingga penelitian ini mendesak dan diperlukan.
                      4. Penegasan kebaruan (novelty): nyatakan secara tegas kontribusi baru penelitian ini terhadap ilmu pengetahuan yang penting untuk dipublikasikan, diperkuat perbandingan langsung dengan penelitian terdahulu.
                      5. Masalah yang akan dijabarkan (rumusan masalah) dan tujuan penelitian secara eksplisit dan selaras di paragraf penutup Pendahuluan.
                    - DILARANG mengarang penulis, tahun, nama jurnal, status indeksasi, angka statistik, atau DOI di luar daftar referensi terverifikasi. Bila data publikasi belum lengkap di metadata, jelaskan secara jujur tanpa mereka-reka.
                """.trimIndent()
                lowerTitle.contains("metode") -> """
                    - Tulis bagian Metode Penelitian secara sistematis sebagai bab tersendiri setelah Pendahuluan (3–5 paragraf substansial dalam prosa mengalir, tanpa simbol Markdown) sesuai standar Jurnal Baitul Hikmah (Abu Zairi College of Sharia Sciences). WAJIB mencakup keenam unsur berikut secara berurutan dan eksplisit:
                      1. Jenis penelitian.
                      2. Metode pendekatan.
                      3. Sumber bahan hukum dan sumber data (primer, sekunder, tersier yang relevan).
                      4. Teknik pengumpulan bahan hukum.
                      5. Teknik pengumpulan data.
                      6. Metode analisis bahan hukum dan analisis data.
                    - Pilih jalur metodologis yang paling tepat sesuai fokus kajian "${doc.title}":
                      * JIKA fokus kajian berangkat dari kekaburan norma, kekosongan hukum, atau norma yang saling bertentangan: gunakan jenis **penelitian hukum normatif** dengan pendekatan yang relevan dari daftar berikut: pendekatan perundang-undangan (statute approach), pendekatan konseptual (conceptual approach), pendekatan kasus (case approach), pendekatan historis (historical approach), dan/atau pendekatan komparatif (comparative approach). Uraikan teknik penelusuran/pengumpulan bahan hukum (studi dokumen/kepustakaan) dan metode analisis bahan hukum secara preskriptif/yuridis-kualitatif.
                      * JIKA fokus kajian berangkat dari realitas atau fenomena empiris di lapangan: gunakan pendekatan **penelitian lapangan (Field Research)**, **teknik studi dokumen** untuk penelusuran bahan hukum, serta **analisis empiris** untuk analisis kajian/data.
                    - Kejujuran metodologis: JANGAN mengarang jumlah responden, lokasi survei, tanggal wawancara, nomor putusan, atau pasal fiktif apabila tidak diberikan oleh pengguna atau sumber terverifikasi. Jika data lapangan belum tersedia, jelaskan rancangan/batasan studi dokumen secara jujur.
                """.trimIndent()
                lowerTitle.contains("hasil") || lowerTitle.contains("pembahasan") -> """
                    - Tulis bagian Hasil dan Pembahasan secara ilmiah, gamblang, analitis, kritis, dan deskriptif (target mendalam menuju total naskah 5.000–7.000 kata; idealnya ~3.200–4.500 kata atau 8–12+ paragraf substansial yang boleh dipecah dengan subjudul bernomor 1., 2., 3. mengikuti urutan permasalahan hukum!).
                    - WAJIB memenuhi seluruh ketentuan berikut:
                      1. Urutan pembahasan disesuaikan secara konsisten dengan urutan permasalahan hukum (rumusan masalah) yang telah dinyatakan pada Pendahuluan.
                      2. Teori yang sejalan dengan topik penelitian wajib dikutip dan dielaborasi dalam analisis kerangka teori pada bab ini.
                      3. Penelitian terdahulu yang disebut pada Bagian Pendahuluan wajib ditelaah kembali dan dielaborasi sebagai pembanding pada Bagian Hasil dan Pembahasan dengan sitasi APA 7 hanya dari daftar referensi terverifikasi: (Penulis, Tahun) atau (Penulis & Penulis, Tahun).
                      4. Apabila menyajikan data perbandingan/ringkasan sebagai bahan pendukung, sajikan sebagai **tabel horizontal** dalam format Markdown baku (tanpa baris kosong antarbaris tabel!) dengan struktur persis:
                         Table 1. Judul Tabel
                         | Sub Tabel 1 | Sub Tabel 2 | Sub Tabel 3 |
                         | --- | --- | --- |
                         | isi | isi | isi |
                         Sumber: ...
                         Setiap tabel WAJIB diikuti paragraf tinjauan dan komentar peneliti sebagai analisis kritis terhadap isi tabel.
                      5. Apabila menampilkan gambar/skema ilustrasi sebagai bahan pendukung, WAJIB menulis format persis:
                         Gambar 1. Judul Gambar
                         (Ilustrasi Konseptual: Komponen/Tahap 1 -> Komponen/Tahap 2 -> Komponen/Tahap 3 -> Dampak/Hasil)
                         Sumber: ...
                         diiringi ulasan analisis penulis agar dirender otomatis menjadi diagram visual kotak & panah; jangan mengarang URL gambar fiktif.
                      6. Setiap ketentuan peraturan perundang-undangan atau peraturan lain yang dikutip/disajikan WAJIB disertai kajian yuridis dan pendapat penulis sendiri untuk memperkuat dan mempertajam analisis.
                    - DILARANG mengarang nomor pasal, ayat, putusan, penulis, tahun, angka statistik, atau DOI fiktif di luar daftar referensi terverifikasi.
                """.trimIndent()
                isJournalConclusion -> """
                    - Tulis bagian Kesimpulan sesuai standar resmi Jurnal Baitul Hikmah (2–4 paragraf padat atau poin 1., 2., 3. yang rapi, tanpa simbol Markdown):
                      1. Memuat **intisari penelitian** sekaligus menjadi **jawaban langsung atas permasalahan** yang dikaji dalam artikel.
                      2. Penulisan kesimpulan **wajib disesuaikan dengan urutan permasalahan** yang dikaji dan **relevan dengan tujuan penelitian** yang dinyatakan pada Pendahuluan.
                      3. **LARANGAN TEGAS**: TIDAK BOLEH terdapat pembahasan baru, komentar baru, interpretasi baru, data/temuan baru, maupun sitasi baru dari penulis yang belum dibahas pada bagian Hasil dan Pembahasan.
                      4. Di paragraf/poin penutup, **rekomendasi penulis dapat dicantumkan secara ringkas**, jika memang relevan dan bertumpu pada temuan yang telah dibahas.
                """.trimIndent()
                else -> "- Susun bagian ini sesuai gaya selingkung resmi Jurnal Baitul Hikmah (Institut KH Abu Zairi) dengan sitasi APA wajib."
            }
        } else when {
            lowerTitle.contains("kata pengantar") -> """
                - Tulis Kata Pengantar memakai bahasa Indonesia akademik yang santun dan mudah dipahami mahasiswa (3 paragraf ringkas):
                  * Paragraf 1: Ungkapan rasa syukur kepada Tuhan Yang Maha Esa atas selesainya makalah "${doc.title}".
                  * Paragraf 2: Tujuan penulisan makalah serta ucapan terima kasih kepada $lecturerDisplay dan semua pihak yang membantu.
                  * Paragraf 3: Harapan penulis agar makalah bermanfaat serta keterbukaan terhadap saran dan kritik membangun.
                - **ATURAN WAJIB**: JANGAN membuat sitasi akademik atau rujukan daftar pustaka di dalam Kata Pengantar.
                - Di akhir (setelah baris kosong), tulis blok tanda tangan dengan format persis:
                  Bondowoso, $currentIndoDate
                  Penulis
                  [BLANK]
                  $authorDisplay
                  ${if (doc.nim.isNotBlank()) "NIM ${doc.nim}" else ""}
                - Jangan menambahkan judul "Kata Pengantar" lagi di dalam isi teks.
            """.trimIndent()
            lowerTitle.contains("latar belakang") -> """
                - Tulis latar belakang sistematis dari konteks umum menuju masalah spesifik sesuai judul "${doc.title}" (3–5 paragraf substansial) dengan bahasa Indonesia akademik yang mudah dipahami mahasiswa.
                - Setiap kali memuat teori, data, atau fakta, WAJIB didukung sumber ilmiah terverifikasi dengan kutipan langsung atau tidak langsung. Jangan pernah mengarang penulis, judul jurnal, tahun, halaman, DOI, atau URL.
            """.trimIndent()
            lowerTitle.contains("rumusan masalah") -> """
                - LANGSUNG tulis TEPAT 3 poin pertanyaan penelitian bernomor (1., 2., 3.) yang sesuai dengan 1.1 Latar Belakang.
                - Setiap pertanyaan harus spesifik, jelas, dan diakhiri tanda tanya (?). Setiap poin otomatis menjadi subbab 2.1, 2.2, dan 2.3 pada BAB II Pembahasan.
                - **ATURAN WAJIB**: JANGAN menambahkan sitasi paksa pada setiap pertanyaan rumusan masalah.
            """.trimIndent()
            lowerTitle.contains("tujuan penulisan") || lowerTitle.contains("tujuan penelitian") -> """
                - LANGSUNG tulis TEPAT 3 poin tujuan bernomor (1., 2., 3.) TANPA kalimat pengantar panjang.
                - Setiap poin sejajar 1-banding-1 dengan 1.2 Rumusan Masalah, langsung diawali kata kerja operasional seperti "Menjelaskan ...", "Menguraikan ...", atau "Menganalisis ..." (BUKAN "Untuk ..."), dan diakhiri titik (.).
                - **ATURAN WAJIB**: JANGAN menambahkan sitasi pada bagian tujuan penulisan.
            """.trimIndent()
            lowerTitle.contains("metode penulisan") -> """
                - Tulis Metode Penulisan dalam 1–2 paragraf ringkas, lugas, dan jujur yang menjelaskan studi pustaka berdasarkan $refCountNote terverifikasi yang relevan dengan topik "${doc.title}". Jangan mengarang survei atau wawancara fiktif.
            """.trimIndent()
            lowerTitle.contains("penelitian terdahulu") -> """
                - Sajikan daftar penelitian terdahulu yang relevan secara terstruktur per studi dengan komponen: Peneliti, Tahun, Judul, Metode, Hasil/Temuan, dan Sumber/DOI.
                - Gunakan hanya data dari daftar referensi terverifikasi di atas; bila metode, halaman, atau kota penerbit belum tersedia di metadata, tulis jujur bahwa data belum tersedia dan JANGAN mengarang DOI.
            """.trimIndent()
            lowerTitle.contains("rekomendasi penelitian") -> """
                - Berikan rekomendasi penelitian relevan berdasarkan judul naskah, sintesis celah penelitian (research gap), dan cantumkan Peneliti, Tahun, Judul, Metode, Hasil, serta Sumber/DOI yang dapat diperiksa dari daftar referensi terverifikasi.
            """.trimIndent()
            lowerTitle.contains("kesimpulan") -> """
                - Tulis kesimpulan secara padat, tegas, dan objektif yang langsung menjawab seluruh poin pada 1.2 Rumusan Masalah berdasarkan pembahasan BAB II.
                - **LARANGAN TEGAS**: JANGAN menambahkan pembahasan baru, fakta baru, atau sitasi apa pun pada bagian Kesimpulan.
            """.trimIndent()
            lowerTitle.contains("saran") -> """
                - Tulis saran yang konkret, realistis, dan aplikatif (3–4 poin bernomor) bagi mahasiswa, dosen/institusi pendidikan, serta peneliti berikutnya yang relevan dengan kesimpulan dan judul "${doc.title}" tanpa referensi fiktif.
            """.trimIndent()
            section.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) || lowerTitle.contains("pembahasan") || lowerTitle.contains("analisis") -> """
                - Bahas subbab "${section.sectionTitle}" secara sistematis, logis, dan mendalam (3–5 paragraf substansial), tidak terlalu singkat dan tidak berulang-ulang.
                - Jawab langsung poin rumusan masalah yang sesuai dengan subbab ini, gunakan kutipan langsung dan tidak langsung secara benar hanya dari daftar referensi terverifikasi. Jangan pernah mengarang penulis, judul jurnal, tahun, halaman, DOI, atau URL.
                - Jika menyertakan skema konseptual/alur gambar, WAJIB tulis dalam format persis agar dirender sebagai diagram kotak & panah otomatis (tanpa URL gambar fiktif):
                  Gambar 1. Judul Skema
                  (Ilustrasi Konseptual: Tahap 1 -> Tahap 2 -> Tahap 3 -> Tahap 4)
                  Sumber: ...
            """.trimIndent()
            else -> "- Kembangkan argumen secara lengkap, runtut, dan relevan dengan judul naskah tanpa referensi fiktif."
        }

        val journalHeaderNote = when {
            isRpsObe -> "Naskah ini WAJIB mengikuti Template Wajib Perangkat Pembelajaran & RPS Berbasis OBE Institut KH. Abu Zairi Bondowoso (Khusus Dosen/Admin): Kontrak Perkuliahan (CPL 1–4), Analisis Pembelajaran, Identitas RPS & Otorisasi, Matriks 16 Minggu (TOTAL BOBOT 100%), Referensi APA, Rubrik CPMK (0–100), dan RTM PjBL."
            isLaporanPkm -> "Naskah ini WAJIB mengikuti Template Wajib Laporan Kegiatan PKM Institut KH. Abu Zairi Bondowoso: Times New Roman 12 pt spasi 1,5, Margin 4-3-3-3 cm, Cover PKM, Lembar Pengesahan, SK/Surat Selesai, Kata Pengantar, Daftar Isi, BAB I–IV."
            isProposalSkripsi -> "Naskah ini WAJIB mengikuti Template Wajib Proposal Skripsi Institut KH. Abu Zairi Bondowoso: Times New Roman 12 pt spasi 1,5, Margin 4-3-3-3 cm, Cover Proposal, Surat Keterangan Layak Seminar Proposal, BAB I–III (Tabel Penelitian Terdahulu 6 kolom), Daftar Pustaka APA 7."
            isProposalPenelitian -> "Naskah ini WAJIB mengikuti Template Wajib Proposal Penelitian LP2M Institut KH. Abu Zairi Bondowoso: struktur A–M lengkap dengan Tabel Jadwal Kerja Bulan I–IV, Rencana Anggaran, dan Daftar Pustaka APA 7."
            isProposalPkm -> "Naskah ini WAJIB mengikuti Template Wajib Proposal PKM LP2M Institut KH. Abu Zairi Bondowoso: struktur A–P lengkap dengan Tabel Jadwal Bulan I–IV, Tabel Anggaran 6 komponen, Tabel Tim Pelaksana, dan Daftar Pustaka APA 7."
            isLaporanPenelitian -> "Naskah ini WAJIB mengikuti Template Laporan Penelitian (STIS Abu Zairi / LP2M): Times New Roman 12 pt spasi 1,5, Margin 4-3-3-3 cm, Cover Tim Peneliti, Halaman Pengesahan, Kata Pengantar, Daftar Isi, Abstrak & Abstract, BAB I–VI, Daftar Pustaka APA 7, Lampiran 1."
            isIazMakalah -> "Naskah ini WAJIB mengikuti Template Makalah Institut KH. Abu Zairi (Bondowoso): Times New Roman 12 pt spasi 1,5, tanpa Abstrak, struktur Kata Pengantar, Daftar Isi, BAB I Pendahuluan, BAB II Pembahasan, BAB III Penutup, Daftar Pustaka APA 7."
            isAbdiUnisap -> "Naskah ini WAJIB mengikuti template resmi ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat (Volume 4, Nomor 2, Desember 2026) dengan Times New Roman 11 pt spasi 1,15, sitasi APA 7th Edition, dan judul Bahasa Indonesia maksimal 15 kata."
            isIches -> "Naskah ini WAJIB mengikuti template resmi ICHES (International Conference on Humanity Education and Social) dengan sitasi innote APA (Penulis, Tahun), transliterasi Arab Library of Congress (jika ada), font Cambria 12 pt, dan target total artikel 4.000–6.000 kata."
            isJournal -> "Naskah ini WAJIB mengikuti template resmi Jurnal Baitul Hikmah — Abu Zairi College of Sharia Sciences (Institut KH Abu Zairi, Bondowoso) dengan sitasi APA 7 (American Psychological Association) dan target total artikel 5.000–7.000 kata."
            else -> ""
        }
        val journalBibliographyNote = when {
            isRpsObe -> "- Ketentuan rujukan RPS OBE: gunakan format APA yang rapi dan alfabetis; jangan mengarang DOI atau URL palsu."
            isCatalogTemplate && !(lowerTitle.contains("pengesahan") || lowerTitle.contains("sk penetapan") || lowerTitle.contains("surat keterangan") || lowerTitle.contains("kata pengantar") || lowerTitle.contains("rumusan masalah") || lowerTitle.contains("tujuan") || lowerTitle.contains("kesimpulan") || lowerTitle.contains("saran") || lowerTitle.contains("rekomendasi") || lowerTitle.contains("jadwal") || lowerTitle.contains("anggaran") || lowerTitle.contains("tim pelaksana") || lowerTitle.contains("luaran")) -> """
                - Ketentuan rujukan Template Wajib Institut KH. Abu Zairi: gunakan sitasi APA 7 hanya dari daftar referensi terverifikasi di atas; seluruh rujukan yang dikutip otomatis masuk ke Daftar Pustaka APA 7 secara alfabetis.
            """.trimIndent()
            isLaporanPenelitian && !(lowerTitle.contains("kata pengantar") || lowerTitle.contains("abstrak") || lowerTitle.contains("rumusan masalah") || lowerTitle.contains("tujuan penelitian") || lowerTitle.contains("kesimpulan") || lowerTitle.contains("saran")) -> """
                - Ketentuan rujukan Laporan Penelitian: gunakan sitasi APA 7 hanya dari daftar referensi terverifikasi di atas; seluruh rujukan yang dikutip akan otomatis masuk ke Daftar Pustaka APA 7 secara alfabetis.
            """.trimIndent()
            isAbdiUnisap && !isJournalAbstract && !isJournalConclusion -> """
                - Ketentuan rujukan ABDI UNISAP: minimal 10–15 sumber referensi, minimal 80% sumber primer (artikel jurnal ilmiah) dengan prioritas publikasi 10 tahun terakhir. Setiap sumber yang dikutip wajib tercantum di Daftar Pustaka APA 7th Edition secara alfabetis (A–Z) beserta DOI aktif bila tersedia.
            """.trimIndent()
            isIches && !isJournalAbstract && !isJournalConclusion -> """
                - Ketentuan rujukan ICHES: sumber bacaan dalam penulisan wajib menggunakan **innote** gaya APA (Penulis, Tahun). **Hanya rujukan yang benar-benar dikutip di dalam artikel** yang akan otomatis masuk ke Daftar Pustaka/ References dan diurutkan secara **alfabetis (A–Z)**.
            """.trimIndent()
            isJournal && !isJournalAbstract && !isJournalConclusion -> """
                - Ketentuan rujukan Jurnal Baitul Hikmah: utamakan publikasi **10 tahun terakhir** dan maksimalkan **sumber primer** (jurnal nasional, jurnal internasional, tesis, disertasi, prosiding konferensi; target ~80% primer, sisanya buku/web relevan). Minimal 10 rujukan (ideal: 15 jurnal ilmiah, buku, dan web yang benar-benar tersedia di daftar terverifikasi). **Hanya rujukan yang benar-benar disitasi di teks** yang akan otomatis masuk ke Daftar Pustaka APA 7 secara alfabetis (A–Z).
            """.trimIndent()
            else -> ""
        }

        val isNonCitedMakalahSection = (doc.parsedDocType == com.example.data.model.DocumentType.MAKALAH || isLaporanPenelitian || isCatalogTemplate) && (
            lowerTitle.contains("kata pengantar") ||
                lowerTitle.contains("abstrak") ||
                lowerTitle.contains("abstract") ||
                lowerTitle.contains("lembar pengesahan") ||
                lowerTitle.contains("sk penetapan") ||
                lowerTitle.contains("surat keterangan") ||
                lowerTitle.contains("kontrak perkuliahan") ||
                lowerTitle.contains("analisis pembelajaran") ||
                lowerTitle.contains("identitas rps") ||
                lowerTitle.contains("otorisasi") ||
                lowerTitle.contains("rubrik") ||
                lowerTitle.contains("rencana tugas") ||
                lowerTitle.contains("rtm") ||
                lowerTitle.contains("jadwal kerja") ||
                lowerTitle.contains("rencana anggaran") ||
                lowerTitle.contains("tim pelaksana") ||
                lowerTitle.contains("luaran") ||
                lowerTitle.contains("identifikasi") ||
                lowerTitle.contains("rumusan masalah") ||
                lowerTitle.contains("tujuan penulisan") ||
                lowerTitle.contains("tujuan penelitian") ||
                lowerTitle.contains("tujuan kegiatan") ||
                lowerTitle == "b. tujuan" ||
                lowerTitle.contains("kesimpulan") ||
                lowerTitle.contains("saran") ||
                lowerTitle.contains("rekomendasi")
            )

        val prompt = when {
            isJournalAbstract -> """
            Anda adalah penulis akademik senior Indonesia. Tulis bagian "${section.sectionTitle}" untuk ${doc.parsedDocType.label} berjudul "${doc.title}".
            $journalHeaderNote
            Ketentuan wajib:
            - ${if (isAbdiUnisap) "Abstrak ditulis dalam 1 paragraf Bahasa Indonesia baku EYD V (150–200 kata), informatif, dan tanpa frasa klise AI." else "Abstrak ditulis dalam 2 bahasa (Inggris lalu Indonesia baku EYD V), ringkas, ilmiah, dan tanpa frasa klise AI."}
            - Jangan mengulang judul utama bab ("${section.chapterGroup}") atau menulis simbol Markdown (** / * / ###).
            - DILARANG KERAS menuliskan sitasi, nama penulis rujukan, tahun terbit, DOI, tautan, atau nomor halaman di dalam Abstract maupun Abstrak. Gunakan konteks riset berikut hanya sebagai latar pengetahuan untuk merangkum tujuan, rumusan masalah, metode, dan hasil secara orisinal:
            $refContext
            $sectionSpecificGuidance
            - Arahan tambahan pengguna: ${extraInstruction.ifBlank { if (isAbdiUnisap || isIches) "Susun abstrak 150–200 kata tanpa sitasi." else "Susun abstrak dwibahasa yang padat, utuh, maksimal 250 kata per bahasa, tanpa sitasi." }}
            """.trimIndent()
            isJournalConclusion -> """
            Anda adalah penulis akademik senior Indonesia. Tulis bagian "${section.sectionTitle}" untuk ${doc.parsedDocType.label} berjudul "${doc.title}".
            $journalHeaderNote
            Ketentuan wajib:
            - Bahasa Indonesia baku sesuai EYD V, tegas, padat, objektif, dan tanpa frasa klise AI.
            - Jangan mengulang judul utama bab ("${section.chapterGroup}") atau menulis simbol Markdown (** / * / ###).
            - Gunakan konteks penelitian berikut HANYA untuk menjaga konsistensi istilah dengan pembahasan yang sudah ada — JANGAN menambahkan pembahasan baru, komentar baru, teori baru, kutipan langsung baru, atau sitasi baru:
            $refContext
            $sectionSpecificGuidance
            - Arahan tambahan pengguna: ${extraInstruction.ifBlank { if (isAbdiUnisap) "Susun penutup dalam bentuk paragraf naratif (bukan penomoran) yang menjawab tujuan kegiatan dan dampak bagi mitra." else "Susun kesimpulan sebagai intisari dan jawaban berurutan atas permasalahan yang dikaji sesuai tujuan penelitian." }}
            """.trimIndent()
            isNonCitedMakalahSection -> """
            Anda adalah penulis akademik senior Indonesia yang berpedoman pada Buku Pedoman Penulisan Skripsi dan Makalah Institut KH. Abu Zairi. Tulis bagian "${section.sectionTitle}" untuk ${doc.parsedDocType.label} berjudul "${doc.title}".
            $journalHeaderNote
            Ketentuan wajib:
            - Bahasa Indonesia akademik baku sesuai EYD V yang mudah dipahami mahasiswa, alami, dan bebas frasa klise AI.
            - Jangan mengulang judul utama bab ("${section.chapterGroup}") atau menulis simbol Markdown (** atau ###).
            - ATURAN KETAT BEBAS SITASI: Pada bagian "${section.sectionTitle}", DILARANG menambahkan sitasi dalam teks seperti (Penulis, Tahun) atau [1], serta DILARANG mengarang referensi fiktif.
            $sectionSpecificGuidance
            - Arahan tambahan pengguna: ${extraInstruction.ifBlank { "Susun bagian ini secara ringkas, rapi, dan selaras dengan struktur makalah." }}
            """.trimIndent()
            else -> """
            Anda adalah penulis akademik senior Indonesia. Tulis bagian "${section.sectionTitle}" untuk ${doc.parsedDocType.label} berjudul "${doc.title}".
            $journalHeaderNote
            Ketentuan wajib:
            - Bahasa Indonesia akademik baku sesuai EYD V yang mudah dipahami mahasiswa, alami, runtut, dan tanpa frasa klise AI.
            - Jangan mengulang judul utama bab ("${section.chapterGroup}") atau menulis simbol Markdown (** atau ###).
            - ATURAN ANTI-FABRIKASI: Jangan pernah mengarang nama penulis, judul jurnal/buku, tahun terbit, nomor halaman, DOI, atau URL.
            - Gunakan sitasi ${when { isCatalogTemplate -> "APA 7 (Wajib Institut KH. Abu Zairi)"; isAbdiUnisap -> "APA 7th Edition (Wajib ABDI UNISAP)"; isIches -> "innote APA (Wajib ICHES)"; isJournal -> "APA 7 (Wajib Jurnal Baitul Hikmah)"; else -> doc.parsedCitationStyle.label }} (${doc.parsedCitationMode.label}) HANYA dari daftar referensi terverifikasi berikut:
            $refContext
            $sectionSpecificGuidance
            $journalBibliographyNote
            - Gunakan tag sitasi persis seperti tertera di daftar referensi (termasuk nomor halaman ", hlm. X" atau ", hlm. X-Y" jika tersedia pada metadata). Jika nomor halaman tidak tersedia pada metadata sumber, JANGAN mengarang nomor halaman.
            - Arahan tambahan pengguna: ${extraInstruction.ifBlank { "Susun paragraf akademik yang mendalam, seimbang, dan terstruktur." }}
            """.trimIndent()
        }

        var emittedAny = false
        var bestPartial = ""
        var lastError: Exception? = null

        // Attempt 1: Primary model streaming
        try {
            val acc = StringBuilder()
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val part = chunk.text.orEmpty()
                    if (part.isNotBlank()) {
                        acc.append(part)
                        val cleaned = cleanMarkdown(acc.toString())
                        emittedAny = true
                        if (cleaned.length > bestPartial.length) bestPartial = cleaned
                        emit(cleaned)
                    }
                }
            }
            val finalPrimary = cleanMarkdown(acc.toString())
            if (isLikelyCompleteProse(finalPrimary)) return@flow
            if (finalPrimary.isNotBlank()) {
                Log.w(TAG, "Primary stream ended mid-sentence/incomplete; falling back to flash-lite")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (isLikelyCompleteProse(bestPartial)) {
                Log.w(TAG, "Primary stream timed out after complete sentence; finalizing draft")
                return@flow
            }
            lastError = e
            Log.w(TAG, "Primary stream timed out mid-sentence; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isLikelyCompleteProse(bestPartial)) {
                Log.w(TAG, "Primary stream threw ${e.message} after complete sentence; finalizing draft")
                return@flow
            }
            if (!isTransientAiFailure(e) && bestPartial.isBlank()) {
                Log.e(TAG, "Primary stream non-transient failure", e)
                throw mapAiException(e)
            }
            lastError = e
            Log.w(TAG, "Primary stream failed (${e.javaClass.simpleName}: ${e.message}); falling back to flash-lite", e)
        }

        // Attempt 2: Fallback model streaming
        try {
            val acc = StringBuilder()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                fallbackModel.generateContentStream(prompt).collect { chunk ->
                    val part = chunk.text.orEmpty()
                    if (part.isNotBlank()) {
                        acc.append(part)
                        val cleaned = cleanMarkdown(acc.toString())
                        emittedAny = true
                        if (cleaned.length > bestPartial.length) bestPartial = cleaned
                        emit(cleaned)
                    }
                }
            }
            val finalFallback = cleanMarkdown(acc.toString())
            if (isLikelyCompleteProse(finalFallback)) return@flow
            if (finalFallback.isNotBlank()) {
                Log.w(TAG, "Fallback stream ended mid-sentence/incomplete; trying unary generateContent")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (isLikelyCompleteProse(bestPartial)) {
                Log.w(TAG, "Fallback stream timed out after complete sentence; finalizing draft")
                return@flow
            }
            lastError = e
            Log.w(TAG, "Fallback stream timed out mid-sentence; trying unary generateContent", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isLikelyCompleteProse(bestPartial)) {
                Log.w(TAG, "Fallback stream threw ${e.message} after complete sentence; finalizing draft")
                return@flow
            }
            if (!isTransientAiFailure(e) && bestPartial.isBlank()) {
                Log.e(TAG, "Fallback stream non-transient failure", e)
                throw mapAiException(e)
            }
            lastError = e
            Log.w(TAG, "Fallback stream failed (${e.javaClass.simpleName}: ${e.message}); trying unary generateContent", e)
        }

        // Attempt 3: Fallback model unary (bypasses SSE streaming parse glitches & mid-word cutoffs)
        try {
            val text = withTimeout(FALLBACK_TIMEOUT_MS) {
                cleanMarkdown(fallbackModel.generateContent(prompt).text.orEmpty())
            }
            if (text.isNotBlank()) {
                emit(if (isLikelyCompleteProse(text)) text else trimToLastCompleteSentence(text).ifBlank { text })
            } else if (emittedAny && bestPartial.isNotBlank()) {
                emit(trimToLastCompleteSentence(bestPartial).ifBlank { bestPartial })
            } else {
                throw mapAiException(lastError ?: IllegalStateException("Respons AI kosong. Silakan coba lagi."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny && bestPartial.isNotBlank()) {
                val safePartial = trimToLastCompleteSentence(bestPartial)
                if (safePartial.isNotBlank()) {
                    Log.w(TAG, "Unary fallback failed; emitting trimmed complete-sentence partial", e)
                    emit(safePartial)
                    return@flow
                }
            }
            Log.e(TAG, "Unary fallback failed (${e.javaClass.simpleName}: ${e.message})", e)
            throw mapAiException(e)
        }
    }

    suspend fun paraphraseText(text: String, mode: String): String {
        val prompt = """
            Parafrasekan paragraf akademik berikut dalam Bahasa Indonesia baku (EYD V) dengan gaya "$mode" agar bebas plagiasi, tetap akurat secara ilmiah, alami, dan tanpa simbol Markdown (** atau ###).
            Teks sumber:
            $text
        """.trimIndent()
        return runWithFallback { model ->
            cleanMarkdown(model.generateContent(prompt).text.orEmpty())
        }
    }

    suspend fun auditBibliography(doc: AcademicDocument, references: List<ReferenceItem>): String {
        val refsText = references.mapIndexed { idx, ref ->
            "${idx + 1}. ${CitationFormatter.formatBibliography(ref, doc.parsedCitationStyle, idx + 1)} | DOI: ${ref.doi.ifBlank { "Kosong" }} | Kota: ${ref.publisherCity.ifBlank { "Tidak tersedia" }} | Halaman: ${ref.pages.ifBlank { "Belum tersedia" }}"
        }.joinToString("\n")
        val prompt = """
            Lakukan Audit Daftar Pustaka akademik untuk naskah "${doc.title}" bergaya ${doc.parsedCitationStyle.label}.
            Periksa kelengkapan penulis, tahun, judul, nama jurnal, DOI, kota penerbit, dan konsistensi format EYD V. Jangan mengarang data yang hilang. Tulis laporan dalam Bahasa Indonesia baku tanpa Markdown (** atau ###).
            Daftar Pustaka:
            $refsText
        """.trimIndent()
        return runWithFallback { model ->
            cleanMarkdown(model.generateContent(prompt).text.orEmpty())
        }
    }

    suspend fun extractCoverMetadata(bitmap: Bitmap): ExtractedCoverMetadata {
        val prompt = """
            Baca sampul/cover makalah atau skripsi pada gambar ini. Kembalikan HANYA JSON valid dengan kunci persis:
            {"title":"","courseName":"","authorName":"","nim":"","lecturerName":"","studyProgram":"","faculty":"","campusName":"","year":""}
            Kosongkan nilai jika tidak tertulis pada gambar. Jangan mengarang data.
        """.trimIndent()
        val resp = runWithFallback { model ->
            model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )
        }
        return parseCoverJson(resp.text.orEmpty())
    }

    suspend fun extractCoverMetadataFromText(rawText: String): ExtractedCoverMetadata {
        val prompt = """
            Ekstrak metadata sampul dari teks berikut dan kembalikan HANYA JSON valid:
            {"title":"","courseName":"","authorName":"","nim":"","lecturerName":"","studyProgram":"","faculty":"","campusName":"","year":""}
            Teks:
            ${rawText.take(4000)}
        """.trimIndent()
        return runWithFallback { model ->
            parseCoverJson(model.generateContent(prompt).text.orEmpty())
        }
    }

    suspend fun generateLayeredDiagram(topic: String, type: DiagramType): LayeredDiagramSpec {
        val prompt = """
            Buat rancangan diagram ${type.label} untuk topik "$topic". Kembalikan HANYA JSON valid dengan format:
            {"title":"...","layers":[["Simpul 1","Simpul 2"],["Simpul 3"],["Simpul 4"]]}
            Maksimal 3 lapisan, masing-masing 1 sampai 3 simpul singkat (maks 28 karakter per simpul).
        """.trimIndent()
        val raw = runWithFallback { model ->
            model.generateContent(prompt).text.orEmpty()
        }
        val jsonStr = raw.substringAfter("{").substringBeforeLast("}", missingDelimiterValue = "")
        val parsed = runCatching { JSONObject("{$jsonStr}") }.getOrNull()
        val title = parsed?.optString("title").orEmpty().ifBlank { "${type.label}: ${topic.take(40)}" }
        val layersJson = parsed?.optJSONArray("layers")
        val layers = mutableListOf<List<String>>()
        if (layersJson != null) {
            for (i in 0 until minOf(layersJson.length(), 4)) {
                val row = layersJson.optJSONArray(i) ?: continue
                val nodes = mutableListOf<String>()
                for (j in 0 until minOf(row.length(), 3)) {
                    val label = row.optString(j).trim()
                    if (label.isNotBlank()) nodes += label.take(36)
                }
                if (nodes.isNotEmpty()) layers += nodes
            }
        }
        if (layers.isEmpty()) {
            layers += listOf("Masalah Penelitian", "Kajian Pustaka")
            layers += listOf("Metode & Analisis Data")
            layers += listOf("Temuan & Rekomendasi")
        }
        val svg = buildLayeredSvg(title, layers)
        val count = layers.sumOf { it.size }.toLong().coerceAtLeast(1L)
        return LayeredDiagramSpec(title, svg, count)
    }

    private fun buildLayeredSvg(title: String, layers: List<List<String>>): String {
        val width = 800
        val rowH = 135
        val height = (layers.size * rowH + 110).coerceAtLeast(360)
        val sb = StringBuilder()
        sb.appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $width $height" width="$width" height="$height">""")
        sb.appendLine("""<rect width="$width" height="$height" rx="20" fill="#1E3B36"/>""")
        sb.appendLine("""<text x="400" y="42" text-anchor="middle" fill="#E8F0ED" font-family="sans-serif" font-size="18" font-weight="bold">${esc(title)}</text>""")
        layers.forEachIndexed { rIdx, nodes ->
            val y = 78 + rIdx * rowH
            val gap = 24
            val boxW = ((width - 80) - gap * (nodes.size - 1)) / nodes.size
            nodes.forEachIndexed { cIdx, label ->
                val x = 40 + cIdx * (boxW + gap)
                sb.appendLine("""<rect x="$x" y="$y" width="$boxW" height="72" rx="14" fill="#E8F0ED"/>""")
                sb.appendLine("""<text x="${x + boxW / 2}" y="${y + 42}" text-anchor="middle" fill="#0E2D29" font-family="sans-serif" font-size="14" font-weight="bold">${esc(label)}</text>""")
            }
            if (rIdx < layers.lastIndex) {
                val ay1 = y + 76
                val ay2 = y + rowH - 8
                sb.appendLine("""<line x1="400" y1="$ay1" x2="400" y2="$ay2" stroke="#6EE7B7" stroke-width="3"/>""")
            }
        }
        sb.appendLine("</svg>")
        return sb.toString()
    }

    private fun parseCoverJson(raw: String): ExtractedCoverMetadata {
        val inner = raw.substringAfter("{").substringBeforeLast("}", missingDelimiterValue = "")
        val obj = runCatching { JSONObject("{$inner}") }.getOrNull() ?: return ExtractedCoverMetadata()
        return ExtractedCoverMetadata(
            title = obj.optString("title").trim(),
            courseName = obj.optString("courseName").trim(),
            authorName = obj.optString("authorName").trim(),
            nim = obj.optString("nim").trim(),
            lecturerName = obj.optString("lecturerName").trim(),
            studyProgram = obj.optString("studyProgram").trim(),
            faculty = obj.optString("faculty").trim(),
            campusName = obj.optString("campusName").trim(),
            year = obj.optString("year").trim()
        )
    }

    private fun cleanMarkdown(s: String): String = s
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace("[BLANK]", "")
        .replace("**", "")
        .replace("__", "")
        .replace("```", "")
        .trim()

    private fun esc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    companion object {
        /**
         * Memeriksa apakah teks draf AI berakhir wajar pada tanda baca kalimat/blok catatan kaki,
         * bukan terpotong di tengah kata seperti "Bahan pust".
         */
        fun isLikelyCompleteProse(text: String): Boolean {
            val trimmed = text.trim()
            if (trimmed.length < 40) return false
            val lastChar = trimmed.last()
            if (lastChar in charArrayOf('.', '!', '?', ')', ']', '"', '”', '’', ':')) {
                return true
            }
            // Allow Kata Pengantar closing signature lines (e.g., "NIM 20230101045" or author name after Bondowoso date)
            val tailLines = trimmed.lines().map { it.trim() }.filter { it.isNotBlank() }.takeLast(4)
            if (tailLines.any { it.startsWith("NIM", ignoreCase = true) || it.contains("Bondowoso,", ignoreCase = true) }) {
                return true
            }
            return false
        }

        /**
         * Memangkas potongan teks yang berakhir di tengah kata/kalimat kembali ke batas kalimat
         * lengkap terakhir (., !, ?) agar naskah tidak pernah berakhir menggantung.
         */
        fun trimToLastCompleteSentence(text: String): String {
            val trimmed = text.trim()
            if (trimmed.isBlank()) return ""
            if (isLikelyCompleteProse(trimmed)) return trimmed
            val lastBoundary = maxOf(
                trimmed.lastIndexOf('.'),
                trimmed.lastIndexOf('!'),
                trimmed.lastIndexOf('?')
            )
            return if (lastBoundary >= 25) {
                trimmed.substring(0, lastBoundary + 1).trim()
            } else {
                ""
            }
        }
    }
}
