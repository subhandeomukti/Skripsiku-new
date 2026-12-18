package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AcademicDocument
import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.DiagramType
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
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

private const val TAG = "GeminiAcademicRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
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

data class ExtractedTemplateStyle(
    val fontName: String = "Times New Roman",
    val fontSizePt: Int = 12,
    val lineSpacing: Double = 1.5,
    val journalColumns: Int = 1,
    val marginTopCm: Double = 3.0,
    val marginLeftCm: Double = 3.0,
    val marginRightCm: Double = 3.0,
    val marginBottomCm: Double = 3.0
)

data class DiagramNode(
    val id: String,
    val label: String,
    val layer: Int,
    val detail: String
)

data class DiagramEdge(
    val fromId: String,
    val toId: String,
    val label: String
)

data class LayeredDiagramSpec(
    val title: String,
    val nodes: List<DiagramNode>,
    val edges: List<DiagramEdge>,
    val svgContent: String
)

class GeminiAcademicRepository {

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val coverSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul makalah atau karya ilmiah"),
            "courseName" to Schema.string(description = "Nama mata kuliah jika ada"),
            "authorName" to Schema.string(description = "Nama mahasiswa/penulis"),
            "nim" to Schema.string(description = "NIM / NPM mahasiswa"),
            "lecturerName" to Schema.string(description = "Nama dosen pengampu"),
            "studyProgram" to Schema.string(description = "Program studi"),
            "faculty" to Schema.string(description = "Fakultas"),
            "campusName" to Schema.string(description = "Nama universitas/kampus"),
            "year" to Schema.string(description = "Tahun penulisan")
        )
    )

    private fun coverConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = coverSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryCoverModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = coverConfig(ThinkingLevel.LOW))
    }
    private val fallbackCoverModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = coverConfig(ThinkingLevel.MINIMAL))
    }

    private val diagramSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Judul diagram"),
            "nodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(description = "ID singkat misal N1"),
                        "label" to Schema.string(description = "Label utama kotak maks 5 kata"),
                        "layer" to Schema.integer(description = "Indeks lapis vertikal 0, 1, 2, atau 3"),
                        "detail" to Schema.string(description = "Subteks singkat maks 6 kata")
                    )
                )
            ),
            "edges" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "fromId" to Schema.string(description = "ID node asal"),
                        "toId" to Schema.string(description = "ID node tujuan"),
                        "label" to Schema.string(description = "Label panah singkat")
                    )
                )
            )
        )
    )

    private fun diagramConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = diagramSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDiagramModel by lazy {
        Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = diagramConfig(ThinkingLevel.LOW))
    }
    private val fallbackDiagramModel by lazy {
        Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = diagramConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryTextModel,
        fallback: GenerativeModel = fallbackTextModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamSectionDraft(
        doc: AcademicDocument,
        section: DocumentSection,
        references: List<ReferenceItem>,
        extraInstruction: String = "",
        rumusanMasalahText: String = ""
    ): Flow<String> = flow {
        val refContext = if (references.isEmpty()) {
            "Belum ada referensi tersimpan. Jangan mengarang DOI atau nama peneliti fiktif."
        } else {
            references.mapIndexed { idx, ref ->
                val citationTag = CitationFormatter.formatInTextOrFootnote(
                    ref,
                    doc.parsedCitationStyle,
                    doc.parsedCitationMode,
                    idx + 1
                )
                val fullEntry = CitationFormatter.formatBibliographyEntry(ref, doc.parsedCitationStyle, idx + 1)
                "- Sumber ${idx + 1}: $fullEntry | Sitasi: $citationTag | Kutipan langsung: \"${ref.directQuote}\" (${ref.quotePageNote})"
            }.joinToString("\n")
        }

        val prompt = buildString {
            appendLine("Anda adalah penulis akademik Indonesia senior yang ahli menulis sesuai EYD V (Ejaan Yang Disempurnakan Edisi V).")
            appendLine("Tugas: Tulis isi bagian dokumen berikut dalam Bahasa Indonesia baku, alami seperti tulisan manusia akademisi, mendalam, dan runtut.")
            appendLine()
            appendLine("INFORMASI DOKUMEN:")
            appendLine("- Jenis Dokumen: ${doc.parsedDocType.label}")
            appendLine("- Judul: ${doc.title}")
            if (doc.subtitle.isNotBlank()) appendLine("- Subjudul: ${doc.subtitle}")
            if (doc.courseName.isNotBlank()) appendLine("- Mata Kuliah: ${doc.courseName}")
            if (doc.studyProgram.isNotBlank()) appendLine("- Program Studi: ${doc.studyProgram}")
            appendLine("- Gaya Sitasi: ${doc.parsedCitationStyle.label} (${doc.parsedCitationMode.label})")
            appendLine("- Bab Utama: ${section.chapterGroup}")
            appendLine("- Subbab Target: ${section.sectionTitle}")
            if (rumusanMasalahText.isNotBlank()) {
                appendLine("- Rumusan Masalah Dokumen:\n$rumusanMasalahText")
            }
            if (extraInstruction.isNotBlank()) {
                appendLine("- Instruksi Tambahan Pengguna: $extraInstruction")
            }
            appendLine()
            appendLine("REFERENSI TERVERIFIKASI DOI (GUNAKAN HANYA SUMBER INI, DILARANG MENGARANG PENULIS/DOI PALSU):")
            appendLine(refContext)
            appendLine()
            appendLine("ATURAN FORMAT & GAYA PENULISAN KETAT:")
            appendLine("1. DILARANG menggunakan simbol Markdown seperti **, ##, ###, *, atau blok kode ```.")
            appendLine("2. JANGAN mengulang judul bab utama (misal '${section.chapterGroup}') atau judul subbab ('${section.sectionTitle}') di awal teks.")
            appendLine("3. Pecah pembahasan menjadi 3 sampai 5 paragraf yang seimbang (masing-masing 4-6 kalimat), dipisahkan dengan satu baris kosong.")
            appendLine("4. Hindari frasa klise AI seperti 'Dalam era digital saat ini', 'Sebagai kesimpulan dapat dikatakan bahwa', atau 'Penting untuk dicatat bahwa'.")
            if (section.sectionTitle.contains("Rumusan Masalah", ignoreCase = true) || section.sectionTitle.contains("Tujuan", ignoreCase = true)) {
                appendLine("5. Gunakan daftar bernomor ke bawah (1., 2., 3.) yang formal dan spesifik sesuai judul.")
            }
            if (section.sectionTitle.contains("Penelitian Terdahulu", ignoreCase = true) ||
                section.sectionTitle.contains("Rekomendasi Penelitian", ignoreCase = true) ||
                section.sectionTitle.contains("Hasil dan Pembahasan", ignoreCase = true)
            ) {
                appendLine("5. Wajib menguraikan peneliti, tahun, judul penelitian, metode, temuan utama, serta DOI aktif dari daftar referensi terverifikasi di atas.")
            }
            if (doc.parsedDocType == DocumentType.MAKALAH && section.sectionTitle.contains("Kata Pengantar", ignoreCase = true)) {
                appendLine("5. Sertakan ucapan syukur, tujuan penulisan makalah mata kuliah '${doc.courseName}', ucapan terima kasih kepada '${doc.lecturerName.ifBlank { "dosen pengampu" }}', dan tempat/tahun '${doc.year}'.")
            }
        }

        val accumulated = StringBuilder()
        runWithFallback { model ->
            accumulated.clear()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(stripMarkdownArtifacts(accumulated.toString()))
                }
            }
        }
    }

    fun streamParaphrase(originalText: String, modeLabel: String): Flow<String> = flow {
        val prompt = buildString {
            appendLine("Parafrasekan teks akademik berikut ke dalam Bahasa Indonesia baku sesuai EYD V agar bebas plagiasi, tetap mempertahankan makna ilmiah asli, alami seperti tulisan dosen/peneliti manusia, dan tanpa simbol Markdown (** atau ###).")
            appendLine("Mode Parafrase: $modeLabel")
            appendLine()
            appendLine("Teks Asli:")
            appendLine(originalText.trim())
        }
        val accumulated = StringBuilder()
        runWithFallback { model ->
            accumulated.clear()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(stripMarkdownArtifacts(accumulated.toString()))
                }
            }
        }
    }

    fun streamBibliographyAudit(
        doc: AcademicDocument,
        references: List<ReferenceItem>,
        sections: List<DocumentSection>
    ): Flow<String> = flow {
        val bibText = references.mapIndexed { idx, ref ->
            val formatted = CitationFormatter.formatBibliographyEntry(ref, doc.parsedCitationStyle, idx + 1)
            "${idx + 1}. $formatted | DOI verified=${ref.doiVerified} | Pages=${ref.pages} | City=${ref.publisherCity}"
        }.joinToString("\n")

        val bodyPreview = sections.joinToString("\n") { "${it.sectionTitle}: ${it.content.take(400)}" }.take(4000)

        val prompt = buildString {
            appendLine("Lakukan Audit Daftar Pustaka Akademik (EYD V & gaya sitasi ${doc.parsedCitationStyle.label}, mode ${doc.parsedCitationMode.label}).")
            appendLine("Periksa hal berikut secara jujur dan objektif tanpa simbol Markdown (** atau ###):")
            appendLine("1. Kelengkapan metadata (penulis, tahun, nama jurnal, DOI aktif, catatan ketersediaan halaman/kota).")
            appendLine("2. Kesesuaian format dengan standar ${doc.parsedCitationStyle.label}.")
            appendLine("3. Kecocokan sitasi di naskah dengan daftar pustaka (apakah ada referensi yang belum disitir di bab pembahasan).")
            appendLine("4. Saran perbaikan konkret untuk setiap item yang kurang lengkap.")
            appendLine()
            appendLine("Daftar Referensi:")
            appendLine(bibText.ifBlank { "(Belum ada referensi)" })
            appendLine()
            appendLine("Cuplikan Naskah:")
            appendLine(bodyPreview.ifBlank { "(Naskah masih kosong)" })
        }

        val accumulated = StringBuilder()
        runWithFallback { model ->
            accumulated.clear()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(stripMarkdownArtifacts(accumulated.toString()))
                }
            }
        }
    }

    suspend fun extractCoverMetadata(
        rawText: String? = null,
        bitmap: Bitmap? = null
    ): Result<ExtractedCoverMetadata> = try {
        val jsonText = runWithFallback(primaryCoverModel, fallbackCoverModel) { model ->
            val buf = StringBuilder()
            val promptContent = content {
                if (bitmap != null) image(bitmap)
                text(
                    buildString {
                        appendLine("Ekstrak informasi halaman sampul (Cover Makalah) berikut menjadi JSON terstruktur.")
                        appendLine("Jika suatu informasi tidak ada di sumber, isi dengan string kosong \"\". Jangan mengarang data.")
                        if (!rawText.isNullOrBlank()) {
                            appendLine("\nTeks dari file cover:\n${rawText.take(6000)}")
                        }
                    }
                )
            }
            model.generateContentStream(promptContent).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val obj = JSONObject(jsonText)
        Result.success(
            ExtractedCoverMetadata(
                title = obj.optString("title", ""),
                courseName = obj.optString("courseName", ""),
                authorName = obj.optString("authorName", ""),
                nim = obj.optString("nim", ""),
                lecturerName = obj.optString("lecturerName", ""),
                studyProgram = obj.optString("studyProgram", ""),
                faculty = obj.optString("faculty", ""),
                campusName = obj.optString("campusName", ""),
                year = obj.optString("year", "")
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Cover extraction failed", e)
        Result.failure(e)
    }

    suspend fun generateLayeredDiagram(
        topic: String,
        diagramType: DiagramType
    ): Result<LayeredDiagramSpec> = try {
        val prompt = buildString {
            appendLine("Buat spesifikasi JSON untuk diagram ${diagramType.label} berbahasa Indonesia baku untuk topik penelitian:")
            appendLine("\"$topic\"")
            appendLine("Aturan: Buat 4 sampai 7 node yang terdistribusi pada layer 0, 1, 2, dan 3 secara logis dari atas ke bawah, beserta edges penghubung antar node.")
        }
        val jsonText = runWithFallback(primaryDiagramModel, fallbackDiagramModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val obj = JSONObject(jsonText)
        val title = obj.optString("title", topic.take(60))
        val nodesJson = obj.optJSONArray("nodes")
        val edgesJson = obj.optJSONArray("edges")
        val nodes = mutableListOf<DiagramNode>()
        if (nodesJson != null) {
            for (i in 0 until nodesJson.length()) {
                val n = nodesJson.optJSONObject(i) ?: continue
                nodes.add(
                    DiagramNode(
                        id = n.optString("id", "N${i + 1}"),
                        label = n.optString("label", "Tahap ${i + 1}"),
                        layer = n.optInt("layer", i % 4).coerceIn(0, 3),
                        detail = n.optString("detail", "")
                    )
                )
            }
        }
        val edges = mutableListOf<DiagramEdge>()
        if (edgesJson != null) {
            for (i in 0 until edgesJson.length()) {
                val e = edgesJson.optJSONObject(i) ?: continue
                edges.add(
                    DiagramEdge(
                        fromId = e.optString("fromId", ""),
                        toId = e.optString("toId", ""),
                        label = e.optString("label", "")
                    )
                )
            }
        }
        val svg = buildSvgFromSpec(title, nodes, edges)
        Result.success(LayeredDiagramSpec(title = title, nodes = nodes, edges = edges, svgContent = svg))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "Diagram generation failed", e)
        Result.failure(e)
    }

    private fun buildSvgFromSpec(
        title: String,
        nodes: List<DiagramNode>,
        edges: List<DiagramEdge>
    ): String {
        val width = 800
        val layerGroups = nodes.groupBy { it.layer }.toSortedMap()
        val rowHeight = 135
        val height = (layerGroups.size * rowHeight + 110).coerceAtLeast(360)
        val positions = mutableMapOf<String, Pair<Int, Int>>()

        val sb = StringBuilder()
        sb.appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $width $height" width="$width" height="$height">""")
        sb.appendLine("""  <defs><linearGradient id="bg" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#3C5954"/><stop offset="100%" stop-color="#18312D"/></linearGradient><marker id="arrow" markerWidth="10" markerHeight="10" refX="8" refY="3" orient="auto"><path d="M0,0 L0,6 L9,3 z" fill="#6EE7B7"/></marker></defs>""")
        sb.appendLine("""  <rect width="$width" height="$height" rx="20" fill="url(#bg)"/>""")
        sb.appendLine("""  <text x="400" y="42" text-anchor="middle" fill="#E8F0ED" font-family="sans-serif" font-size="18" font-weight="bold">${escapeXml(title)}</text>""")

        var rowIdx = 0
        for ((_, rowNodes) in layerGroups) {
            val count = rowNodes.size.coerceAtLeast(1)
            val boxW = if (count >= 3) 210 else 260
            val boxH = 74
            val gap = (width - count * boxW) / (count + 1)
            val y = 78 + rowIdx * rowHeight
            rowNodes.forEachIndexed { colIdx, node ->
                val x = gap + colIdx * (boxW + gap)
                positions[node.id] = (x + boxW / 2) to y
                sb.appendLine("""  <rect x="$x" y="$y" width="$boxW" height="$boxH" rx="14" fill="#E8F0ED" stroke="#6EE7B7" stroke-width="2"/>""")
                sb.appendLine("""  <text x="${x + boxW / 2}" y="${y + 32}" text-anchor="middle" fill="#0E2D29" font-family="sans-serif" font-size="14" font-weight="bold">${escapeXml(node.label)}</text>""")
                sb.appendLine("""  <text x="${x + boxW / 2}" y="${y + 53}" text-anchor="middle" fill="#3C5E58" font-family="sans-serif" font-size="11">${escapeXml(node.detail)}</text>""")
            }
            rowIdx++
        }

        edges.forEach { edge ->
            val from = positions[edge.fromId]
            val to = positions[edge.toId]
            if (from != null && to != null) {
                val x1 = from.first
                val y1 = from.second + 74
                val x2 = to.first
                val y2 = to.second
                sb.appendLine("""  <line x1="$x1" y1="$y1" x2="$x2" y2="$y2" stroke="#6EE7B7" stroke-width="2.2" marker-end="url(#arrow)"/>""")
            }
        }
        sb.appendLine("</svg>")
        return sb.toString()
    }

    private fun escapeXml(s: String): String =
        s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun stripMarkdownArtifacts(text: String): String =
        text.replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace("**", "")
            .replace("__", "")
            .replace("```", "")
}
