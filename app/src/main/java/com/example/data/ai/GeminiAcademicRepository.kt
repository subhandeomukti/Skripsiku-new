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
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.IOException

private const val TAG = "GeminiAcademicRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
        return TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }

    private fun mapAiException(e: Exception): Exception {
        if (isAppCheckFailure(e)) {
            return IllegalStateException(
                "Token App Check perangkat ini belum terdaftar di Firebase Console. Buka Menu Admin > Diagnostik Sistem untuk menyalin Debug Token, lalu tambahkan di Firebase Console > App Check > Manage debug tokens."
            )
        }
        val msg = e.message.orEmpty()
        val causeMsg = e.cause?.message?.takeIf { it.isNotBlank() }
        if (e is UnknownException || msg.contains("Something unexpected happened", ignoreCase = true)) {
            val detail = causeMsg?.let { " ($it)" } ?: ""
            return IllegalStateException(
                "Layanan AI mengalami gangguan sementara$detail. Silakan coba ketuk Tulis Bab lagi beberapa detik lagi."
            )
        }
        if (e is QuotaExceededException) {
            return IllegalStateException("Batas permintaan AI sementara tercapai. Tunggu beberapa detik lalu coba lagi.")
        }
        if (e is RequestTimeoutException || e is TimeoutCancellationException) {
            return IllegalStateException("Waktu permintaan AI habis. Periksa koneksi internet lalu coba lagi.")
        }
        return e
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary model non-transient failure", e)
                throw mapAiException(e)
            }
            Log.w(TAG, "Primary model transient failure (${e.javaClass.simpleName}: ${e.message}); falling back", e)
        }
        return try {
            withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback model failed (${e.javaClass.simpleName}: ${e.message})", e)
            throw mapAiException(e)
        }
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

    private val primaryMatrixModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, evidenceMatrixSchema, 8192)
    }

    private val fallbackMatrixModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, evidenceMatrixSchema, 8192)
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
            val raw = runJsonWithFallback(primaryQueryModel, fallbackQueryModel, prompt)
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
            val raw = runJsonWithFallback(primaryMatrixModel, fallbackMatrixModel, prompt)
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
        prompt: String
    ): String {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                val buf = StringBuilder()
                primary.generateContentStream(prompt).collect { chunk ->
                    buf.append(chunk.text.orEmpty())
                }
                buf.toString()
            }.also { if (it.isBlank()) throw IllegalStateException("Respons JSON kosong.") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary JSON model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw mapAiException(e)
            Log.w(TAG, "Primary JSON model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            val buf = StringBuilder()
            fallback.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
    }

    private fun formatShortAuthorYear(ref: ReferenceItem): String {
        val list = ref.authors.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val firstSurname = list.firstOrNull()?.split(" ")?.lastOrNull().orEmpty().ifBlank { "Anonim" }
        val year = ref.year.ifBlank { "t.t." }
        return when {
            list.size >= 3 -> "$firstSurname dkk., $year"
            list.size == 2 -> "$firstSurname & ${list[1].split(" ").lastOrNull().orEmpty()}, $year"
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
                "- $formattedTag $entry$matrixNote | Abstrak/Kutipan: \"${ref.directQuote.take(700)}\" (${ref.quotePageNote})"
            }.joinToString("\n")
        }

        val currentIndoDate = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("id", "ID")).format(java.util.Date())
        val authorDisplay = doc.authorName.ifBlank { "Penyusun" }
        val courseDisplay = doc.courseName.ifBlank { "mata kuliah terkait" }
        val lecturerDisplay = if (doc.lecturerName.isNotBlank()) "dosen pengampu mata kuliah $courseDisplay (${doc.lecturerName})" else "dosen pengampu mata kuliah $courseDisplay"
        val refCountNote = if (references.isNotEmpty()) "${references.size} artikel penelitian" else "literatur akademik yang tersedia"

        val lowerTitle = section.sectionTitle.lowercase()
        val isJournal = doc.parsedDocType == com.example.data.model.DocumentType.JURNAL
        val sectionSpecificGuidance = if (isJournal) {
            when {
                lowerTitle.contains("abstrak") || lowerTitle.contains("abstract") -> """
                    - WAJIB mengikuti format dwibahasa resmi Jurnal Baitul Hikmah (Institut KH Abu Zairi) dengan urutan PERSIS seperti berikut:
                      Abstract:
                      [1 paragraf bahasa Inggris akademik formal, maksimal 250 kata, memuat purpose of research, issue/problem, method, dan result of research]

                      Keywords: keyword 1, keyword 2, keyword 3, keyword 4

                      Abstrak:
                      [1 paragraf Bahasa Indonesia baku EYD V, maksimal 250 kata, memuat tujuan penelitian, rumusan masalah, metode penelitian, dan hasil penelitian]

                      Kata Kunci: kata kunci 1, kata kunci 2, kata kunci 3, kata kunci 4
                    - Pilih 3–5 kata atau frase paling relevan untuk Keywords dan Kata Kunci.
                    - Jangan menambah subjudul lain, simbol Markdown (** / ###), atau kalimat pengantar di luar format di atas.
                """.trimIndent()
                lowerTitle.contains("pendahuluan") -> """
                    - Tulis Pendahuluan artikel Jurnal Baitul Hikmah secara jelas dan padat (4–6 paragraf substansial):
                      1. Latar belakang masalah & konteks isu terkini.
                      2. Permasalahan yang dikaji dan tujuan penelitian secara eksplisit.
                      3. Tinjauan penelitian terdahulu dari sumber primer/jurnal relevan (gunakan HANYA daftar referensi terverifikasi di atas dengan sitasi APA!).
                      4. Penegasan kesenjangan penelitian (research gap), urgensi, dan kebaruan (novelty).
                """.trimIndent()
                lowerTitle.contains("metode") -> """
                    - Tulis bagian Metode Penelitian secara sistematis sebagai bab tersendiri (2–4 paragraf substansial) sesuai standar Jurnal Baitul Hikmah (Abu Zairi College of Sharia Sciences):
                      * Jelaskan jenis penelitian (penelitian hukum normatif/yuridis-normatif atau kajian pustaka syariah, atau penelitian empiris/lapangan sesuai topik).
                      * Sebutkan metode pendekatan (misalnya pendekatan perundang-undangan, konseptual, kasus, historis, atau komparatif; atau studi dokumen & lapangan).
                      * Jelaskan sumber bahan hukum/data (primer, sekunder, tersier), teknik pengumpulan, serta metode analisis data/bahan hukum.
                """.trimIndent()
                lowerTitle.contains("hasil") || lowerTitle.contains("pembahasan") -> """
                    - Tulis bagian Hasil dan Pembahasan secara ilmiah, analitis, kritis, dan deskriptif (minimal 5–7 paragraf substansial, boleh dipecah menjadi subjudul 1., 2., 3. mengikuti urutan permasalahan!).
                    - Elaborasi teori yang relevan dan penelitian terdahulu dari daftar referensi terverifikasi dengan sitasi APA wajib: (Penulis, Tahun) atau (Penulis & Penulis, Tahun).
                    - Jika menampilkan ringkasan data/perbandingan, boleh sertakan 1 tabel teks rapi dengan judul "Table 1. Judul Tabel" dan baris "Sumber: ..." di bawahnya, lalu diikuti ulasan analisis peneliti.
                    - Jangan mengarang pasal, ayat, penulis, tahun, atau DOI fiktif.
                """.trimIndent()
                lowerTitle.contains("kesimpulan") -> """
                    - Tulis Kesimpulan sesuai standar Jurnal Baitul Hikmah (1–3 paragraf padat atau poin 1., 2., 3.):
                      * Memuat intisari penelitian sekaligus jawaban langsung atas urutan permasalahan dan relevan dengan tujuan.
                      * TIDAK BOLEH memunculkan pembahasan baru atau sitasi baru yang belum dibahas pada Hasil dan Pembahasan.
                      * Boleh diakhiri rekomendasi ringkas penulis jika relevan.
                """.trimIndent()
                else -> "- Susun bagian ini sesuai gaya selingkung resmi Jurnal Baitul Hikmah (Institut KH Abu Zairi) dengan sitasi APA wajib."
            }
        } else when {
            lowerTitle.contains("kata pengantar") -> """
                - Tulis Kata Pengantar memakai gaya bahasa mahasiswa Indonesia yang alami, jujur, sederhana, sopan, dan hangat (sudut pandang "saya") dengan PERSIS 3 paragraf singkat seperti contoh ini:
                  * Paragraf 1: "Puji syukur saya panjatkan kepada Tuhan Yang Maha Esa karena atas rahmat-Nya makalah ini dapat saya selesaikan." Lalu jelaskan secara singkat mengapa saya memilih topik "${doc.title}" dan apa yang ingin saya pahami melalui makalah ini.
                  * Paragraf 2: Ceritakan singkat hal utama yang saya pelajari saat menyusun makalah ini, lalu ucapkan terima kasih kepada $lecturerDisplay atas arahan yang diberikan serta semua pihak yang membantu menyelesaikan tugas ini.
                  * Paragraf 3: "Saya menyadari makalah ini masih memiliki kekurangan. Saya berharap saran dan kritik dari pembaca dapat membantu saya belajar menulis dengan lebih baik. Semoga makalah ini bermanfaat, khususnya bagi mahasiswa ..."
                - Di akhir (setelah baris kosong), tulis blok tanda tangan dengan format persis:
                  $currentIndoDate
                  [BLANK]
                  $authorDisplay
                  ${if (doc.nim.isNotBlank()) "NIM: ${doc.nim}" else ""}
                - Jangan menambahkan judul "Kata Pengantar" lagi di dalam isi teks.
            """.trimIndent()
            lowerTitle.contains("latar belakang") -> """
                - Tulis latar belakang akademik yang kuat, mengalir dari konteks umum menuju isu spesifik sesuai judul "${doc.title}" (3–5 paragraf substansial).
                - Sertakan urgensi masalah dan sitasi dari daftar referensi terverifikasi.
            """.trimIndent()
            lowerTitle.contains("rumusan masalah") -> """
                - LANGSUNG tulis TEPAT 3 poin pertanyaan penelitian bernomor (1., 2., 3.) TANPA kalimat atau paragraf pengantar sebelumnya.
                - Buat pertanyaan yang ringkas, jelas, dan alami seperti contoh ini:
                  1. Apa yang dimaksud dengan ...?
                  2. Bentuk-bentuk/faktor-faktor apa yang ditemukan ...?
                  3. Bagaimana mahasiswa/pihak terkait ...?
                - Satu pertanyaan per baris, diakhiri tanda tanya (?). Setiap poin otomatis menjadi subbab 2.1, 2.2, dan 2.3 pada BAB II Pembahasan.
            """.trimIndent()
            lowerTitle.contains("tujuan penulisan") || lowerTitle.contains("tujuan penelitian") -> """
                - LANGSUNG tulis TEPAT 3 poin tujuan bernomor (1., 2., 3.) TANPA kalimat atau paragraf pengantar sebelumnya.
                - Setiap poin sejajar 1-banding-1 dengan 1.2 Rumusan Masalah, langsung diawali kata kerja operasional seperti "Menjelaskan ...", "Menguraikan ...", atau "Menganalisis ..." (BUKAN "Untuk ..."), dan diakhiri titik (.).
            """.trimIndent()
            lowerTitle.contains("metode penulisan") -> """
                - Tulis Metode Penulisan dalam 1 paragraf ringkas, lugas, dan jujur seperti contoh ini:
                  "Makalah ini disusun dengan studi pustaka sederhana. Pembahasan menggunakan $refCountNote yang relevan dengan topik "${doc.title}". Makalah ini tidak melakukan survei sendiri, sehingga kesimpulannya terbatas pada sumber yang dibahas dan tidak mewakili seluruh populasi."
                - Sesuaikan kalimat secara alami dengan topik dan jumlah referensi asli yang benar-benar tersedia di atas.
            """.trimIndent()
            lowerTitle.contains("penelitian terdahulu") -> """
                - Sajikan daftar penelitian terdahulu yang relevan secara terstruktur per studi dengan komponen: Peneliti, Tahun, Judul, Metode, Hasil/Temuan, dan Sumber/DOI.
                - Gunakan hanya data dari daftar referensi terverifikasi di atas; bila metode, halaman, atau kota penerbit belum tersedia di metadata, tulis jujur bahwa data belum tersedia dan JANGAN mengarang DOI.
            """.trimIndent()
            lowerTitle.contains("rekomendasi penelitian") -> """
                - Berikan rekomendasi penelitian relevan berdasarkan judul naskah, sintesis celah penelitian (research gap), dan cantumkan Peneliti, Tahun, Judul, Metode, Hasil, serta Sumber/DOI yang dapat diperiksa dari daftar referensi terverifikasi.
            """.trimIndent()
            lowerTitle.contains("kesimpulan") -> """
                - Tulis kesimpulan secara padat, tegas, dan objektif (boleh paragraf ringkas diikuti poin 1., 2., 3.) yang langsung menjawab seluruh poin pada 1.2 Rumusan Masalah.
                - Jangan memperkenalkan fakta atau sitasi baru yang belum dibahas pada BAB II Pembahasan.
            """.trimIndent()
            lowerTitle.contains("saran") -> """
                - Tulis saran yang konkret, realistis, dan aplikatif (3–4 poin bernomor) bagi mahasiswa, dosen/institusi pendidikan, serta peneliti berikutnya yang relevan dengan judul "${doc.title}".
            """.trimIndent()
            section.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) || lowerTitle.contains("pembahasan") || lowerTitle.contains("analisis") -> """
                - Bahas subbab "${section.sectionTitle}" secara mendalam, luas, dan runtut (3–5 paragraf substansial), tidak terlalu singkat.
                - Jawab langsung poin rumusan masalah yang sesuai dengan subbab ini, hubungkan dengan teori, bukti empiris, manfaat maupun tantangan/risiko, serta sertakan sitasi hanya dari daftar referensi terverifikasi.
            """.trimIndent()
            else -> "- Kembangkan argumen secara lengkap, runtut, dan relevan dengan judul naskah."
        }

        val journalHeaderNote = if (isJournal) {
            "Naskah ini WAJIB mengikuti template resmi Jurnal Baitul Hikmah — Abu Zairi College of Sharia Sciences (Institut KH Abu Zairi, Bondowoso) dengan sitasi APA (American Psychological Association)."
        } else ""

        val prompt = """
            Anda adalah penulis akademik senior Indonesia. Tulis bagian "${section.sectionTitle}" untuk ${doc.parsedDocType.label} berjudul "${doc.title}".
            $journalHeaderNote
            Ketentuan wajib:
            - Bahasa Indonesia baku sesuai EYD V, alami, runtut, dan tanpa frasa klise AI.
            - Jangan mengulang judul utama bab ("${section.chapterGroup}") atau menulis simbol Markdown (** atau ###).
            - Gunakan sitasi ${if (isJournal) "APA 7 (Wajib Jurnal Baitul Hikmah)" else doc.parsedCitationStyle.label} (${doc.parsedCitationMode.label}) hanya dari daftar referensi terverifikasi berikut:
            $refContext
            $sectionSpecificGuidance
            - Jika ada kutipan langsung, sertakan nomor halaman asli bila tersedia; bila belum tersedia, beri catatan bahwa halaman belum tersedia pada metadata sumber.
            - Arahan tambahan pengguna: ${extraInstruction.ifBlank { "Susun paragraf akademik yang mendalam, seimbang, dan terstruktur." }}
        """.trimIndent()

        var emittedAny = false
        var lastError: Exception? = null

        // Attempt 1: Primary model streaming
        try {
            val acc = StringBuilder()
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryModel.generateContentStream(prompt).collect { chunk ->
                    val part = chunk.text.orEmpty()
                    if (part.isNotBlank()) {
                        acc.append(part)
                        emittedAny = true
                        emit(cleanMarkdown(acc.toString()))
                    }
                }
            }
            if (emittedAny) return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            lastError = e
            Log.w(TAG, "Primary stream timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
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
                        emittedAny = true
                        emit(cleanMarkdown(acc.toString()))
                    }
                }
            }
            if (emittedAny) return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            lastError = e
            Log.w(TAG, "Fallback stream timed out; trying unary generateContent", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Fallback stream non-transient failure", e)
                throw mapAiException(e)
            }
            lastError = e
            Log.w(TAG, "Fallback stream failed (${e.javaClass.simpleName}: ${e.message}); trying unary generateContent", e)
        }

        // Attempt 3: Fallback model unary (bypasses SSE streaming parse glitches)
        try {
            val text = withTimeout(FALLBACK_TIMEOUT_MS) {
                cleanMarkdown(fallbackModel.generateContent(prompt).text.orEmpty())
            }
            if (text.isNotBlank()) {
                emit(text)
            } else {
                throw mapAiException(lastError ?: IllegalStateException("Respons AI kosong. Silakan coba lagi."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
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
}
