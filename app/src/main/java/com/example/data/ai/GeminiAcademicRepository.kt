package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramType
import com.example.data.model.DocumentSection
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import org.json.JSONObject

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

class GeminiAcademicRepository {

    private val textModel by lazy {
        Firebase.ai.generativeModel(modelName = "gemini-2.5-flash")
    }

    fun streamSectionDraft(
        doc: AcademicDocument,
        section: DocumentSection,
        references: List<ReferenceItem>,
        extraInstruction: String
    ): Flow<String> = flow {
        val refContext = if (references.isEmpty()) {
            "Belum ada referensi tersimpan. Jangan mengarang penulis atau DOI fiktif."
        } else {
            references.mapIndexed { idx, ref ->
                val tag = CitationFormatter.formatInTextOrFootnote(ref, doc.parsedCitationStyle, doc.parsedCitationMode, idx + 1)
                val entry = CitationFormatter.formatBibliography(ref, doc.parsedCitationStyle, idx + 1)
                "- [$tag] $entry | Kutipan: \"${ref.directQuote}\" (${ref.quotePageNote})"
            }.joinToString("\n")
        }

        val prompt = """
            Anda adalah penulis akademik senior Indonesia. Tulis bagian "${section.sectionTitle}" untuk ${doc.parsedDocType.label} berjudul "${doc.title}".
            Ketentuan wajib:
            - Bahasa Indonesia baku sesuai EYD V, alami, runtut, dan tanpa frasa klise AI.
            - Jangan mengulang judul utama bab ("${section.chapterGroup}") atau menulis simbol Markdown (** atau ###).
            - Gunakan sitasi ${doc.parsedCitationStyle.label} (${doc.parsedCitationMode.label}) hanya dari daftar referensi terverifikasi berikut:
            $refContext
            - Jika menulis bagian Penelitian Terdahulu atau Rekomendasi Penelitian yang Relevan, sertakan peneliti, tahun, judul, metode, temuan, serta DOI asli dari daftar referensi bila tersedia.
            - Arahan tambahan pengguna: ${extraInstruction.ifBlank { "Susun paragraf akademik yang mendalam, seimbang, dan terstruktur." }}
        """.trimIndent()

        val acc = StringBuilder()
        textModel.generateContentStream(prompt).collect { chunk ->
            val part = chunk.text.orEmpty()
            if (part.isNotBlank()) {
                acc.append(part)
                emit(cleanMarkdown(acc.toString()))
            }
        }
    }

    suspend fun paraphraseText(text: String, mode: String): String {
        val prompt = """
            Parafrasekan paragraf akademik berikut dalam Bahasa Indonesia baku (EYD V) dengan gaya "$mode" agar bebas plagiasi, tetap akurat secara ilmiah, alami, dan tanpa simbol Markdown (** atau ###).
            Teks sumber:
            $text
        """.trimIndent()
        return cleanMarkdown(textModel.generateContent(prompt).text.orEmpty())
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
        return cleanMarkdown(textModel.generateContent(prompt).text.orEmpty())
    }

    suspend fun extractCoverMetadata(bitmap: Bitmap): ExtractedCoverMetadata {
        val prompt = """
            Baca sampul/cover makalah atau skripsi pada gambar ini. Kembalikan HANYA JSON valid dengan kunci persis:
            {"title":"","courseName":"","authorName":"","nim":"","lecturerName":"","studyProgram":"","faculty":"","campusName":"","year":""}
            Kosongkan nilai jika tidak tertulis pada gambar. Jangan mengarang data.
        """.trimIndent()
        val resp = textModel.generateContent(
            content {
                image(bitmap)
                text(prompt)
            }
        )
        return parseCoverJson(resp.text.orEmpty())
    }

    suspend fun extractCoverMetadataFromText(rawText: String): ExtractedCoverMetadata {
        val prompt = """
            Ekstrak metadata sampul dari teks berikut dan kembalikan HANYA JSON valid:
            {"title":"","courseName":"","authorName":"","nim":"","lecturerName":"","studyProgram":"","faculty":"","campusName":"","year":""}
            Teks:
            ${rawText.take(4000)}
        """.trimIndent()
        return parseCoverJson(textModel.generateContent(prompt).text.orEmpty())
    }

    suspend fun generateLayeredDiagram(topic: String, type: DiagramType): LayeredDiagramSpec {
        val prompt = """
            Buat rancangan diagram ${type.label} untuk topik "$topic". Kembalikan HANYA JSON valid dengan format:
            {"title":"...","layers":[["Simpul 1","Simpul 2"],["Simpul 3"],["Simpul 4"]]}
            Maksimal 3 lapisan, masing-masing 1 sampai 3 simpul singkat (maks 28 karakter per simpul).
        """.trimIndent()
        val raw = textModel.generateContent(prompt).text.orEmpty()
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
