package com.example.data.ai

import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.PresentationSlide
import com.example.data.model.SlideTemplateStyle
import com.example.data.model.StudentDeckPurpose
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class SlideGeneratorRepository {

    private val slideDeckSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "deckTitle" to Schema.string(description = "Concise presentation title in Indonesian"),
                "slides" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "layoutType" to Schema.string(
                                description = "One of: TUJUAN_BELAJAR, POIN_KONSEP, STUDI_KASUS, KUIS, RINGKASAN"
                            ),
                            "title" to Schema.string(description = "Short 1-idea slide heading (max 10 words)"),
                            "bullets" to Schema.array(
                                items = Schema.string(description = "Short concise bullet (max 16 words, 1 idea per bullet)")
                            ),
                            "speakerNotes" to Schema.string(description = "Concise presenter speaker notes in Indonesian")
                        )
                    )
                )
            )
        )
    }

    private fun createJsonModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = slideDeckSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
    private val tertiaryModel by lazy { createJsonModel("gemini-3.8-flash", ThinkingLevel.LOW) }

    suspend fun generateTeachingSlides(
        courseName: String,
        meetingNumber: Int,
        topicOrRps: String,
        templateStyle: SlideTemplateStyle,
        targetSlideCount: Int = 7
    ): Pair<String, List<PresentationSlide>> {
        val clampedCount = targetSlideCount.coerceIn(4, 15)
        val styleRule = when (templateStyle) {
            SlideTemplateStyle.CAMPURAN ->
                "Susun alur lengkap: 1 slide TUJUAN_BELAJAR, beberapa POIN_KONSEP, 1 STUDI_KASUS, 1 KUIS kelas, dan 1 RINGKASAN."
            else ->
                "Utamakan layoutType '${templateStyle.name}' sesuai fokus materi dosen."
        }
        val prompt = """
            Anda adalah asisten perancang bahan ajar kuliah untuk Dosen di Indonesia.
            Buat $clampedCount slide presentasi terstruktur dari materi / RPS berikut:
            Mata Kuliah: ${courseName.ifBlank { "Mata Kuliah Akademik" }}
            Pertemuan Ke-$meetingNumber
            Gaya Template: ${templateStyle.label} ($styleRule)

            Materi / RPS / Sumber Dokumen Dosen:
            ${topicOrRps.take(12000)}

            ATURAN WAJIB:
            - 1 ide pokok per slide agar terbaca jernih di layar HP mahasiswa maupun proyektor ruang kelas.
            - Setiap slide memiliki maksimal 4 poin bullet singkat (masing-masing maks 14 kata, padat, EYD V).
            - Sertakan speakerNotes singkat (1-2 kalimat) untuk panduan dosen saat mengajar.
            - layoutType wajib salah satu dari: TUJUAN_BELAJAR, POIN_KONSEP, STUDI_KASUS, KUIS, RINGKASAN.
        """.trimIndent()

        val raw = runJsonWithFallback(prompt)
        return parseSlidesJson(
            raw = raw,
            fallbackTitle = "Pertemuan $meetingNumber — ${courseName.ifBlank { "Bahan Ajar" }}",
            defaultStyle = templateStyle
        )
    }

    suspend fun generateStudentSlides(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        purpose: StudentDeckPurpose,
        targetSlideCount: Int = 8
    ): Pair<String, List<PresentationSlide>> {
        val clampedCount = targetSlideCount.coerceIn(5, 14)
        val contentDigest = sections.joinToString("\n\n") { sec ->
            "### ${sec.sectionTitle}\n${sec.content.ifBlank { "(belum diisi)" }.take(1500)}"
        }.take(14000)

        val focusInstruction = when (purpose) {
            StudentDeckPurpose.SEMPRO ->
                "Fokus Seminar Proposal: Judul & Urgensi, Latar Belakang Singkat, Rumusan Masalah & Tujuan, Kajian Pustaka/Teori Utama, Metodologi Penelitian, Rencana Jadwal."
            StudentDeckPurpose.SIDANG ->
                "Fokus Sidang Skripsi/Tugas Akhir: Judul & Kontribusi, Masalah & Tujuan, Metodologi Singkat, Temuan Utama, Pembahasan Kritis, Simpulan & Saran."
            StudentDeckPurpose.KELOMPOK ->
                "Fokus Presentasi Kuliah/Kelompok: Pengantar Masalah, Konsep Inti, Analisis Pembahasan, Contoh/Studi Kasus, Kesimpulan & Pertanyaan Diskusi."
        }

        val prompt = """
            Anda adalah asisten penyusun slide presentasi akademik mahasiswa Indonesia.
            Ubah naskah mahasiswa berikut menjadi $clampedCount slide presentasi siap tampil ($focusInstruction).
            Judul Naskah: ${doc.title}
            Jenis Naskah: ${doc.parsedDocType.label}
            Penulis: ${doc.authorName.ifBlank { "Mahasiswa" }}

            Ringkasan Isi Naskah:
            $contentDigest

            ATURAN WAJIB:
            - Ambil HANYA substansi dari naskah di atas, jangan mengarang angka statistik fiktif.
            - Maksimal 1 ide pokok per slide & 3–4 poin ringkas per slide agar terbaca jernih di ruang kelas online.
            - layoutType wajib salah satu dari: TUJUAN_BELAJAR, POIN_KONSEP, STUDI_KASUS, KUIS, RINGKASAN.
        """.trimIndent()

        val raw = runJsonWithFallback(prompt)
        return parseSlidesJson(
            raw = raw,
            fallbackTitle = "${purpose.label}: ${doc.title}",
            defaultStyle = SlideTemplateStyle.POIN_KONSEP
        )
    }

    private suspend fun runJsonWithFallback(prompt: String): String {
        val attempts = listOf(
            Triple(primaryModel, 32_000L, 0L),
            Triple(fallbackModel, 36_000L, 1_000L),
            Triple(tertiaryModel, 36_000L, 1_800L),
            Triple(fallbackModel, 40_000L, 2_500L)
        )
        var lastError: Exception? = null
        for ((model, timeoutMs, backoffMs) in attempts) {
            if (backoffMs > 0L) {
                currentCoroutineContext().ensureActive()
                delay(backoffMs)
            }
            try {
                val res = withTimeout(timeoutMs) {
                    val buf = StringBuilder()
                    model.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                    buf.toString().trim()
                }
                if (res.isNotBlank()) return res
                lastError = IllegalStateException("Respons slide AI kosong.")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
                if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) {
                    throw e
                }
                lastError = e
            }
        }
        val msg = "${lastError?.message.orEmpty()} ${lastError?.cause?.message.orEmpty()}".lowercase()
        if ("overload" in msg || "high demand" in msg || "unavailable" in msg || "503" in msg || "429" in msg) {
            throw IllegalStateException("Server AI sedang sibuk/overload setelah beberapa kali percobaan otomatis. Tunggu beberapa detik lalu coba lagi.")
        }
        throw (lastError ?: IllegalStateException("Gagal membuat slide AI."))
    }

    private fun parseSlidesJson(
        raw: String,
        fallbackTitle: String,
        defaultStyle: SlideTemplateStyle
    ): Pair<String, List<PresentationSlide>> {
        val obj = JSONObject(raw)
        val deckTitle = obj.optString("deckTitle").trim().ifBlank { fallbackTitle }
        val arr = obj.optJSONArray("slides")
        val list = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val bArr = s.optJSONArray("bullets")
                    val bullets = buildList {
                        if (bArr != null) {
                            for (j in 0 until bArr.length()) {
                                val txt = bArr.optString(j).trim()
                                if (txt.isNotBlank()) add(txt)
                            }
                        }
                    }
                    val rawLayout = s.optString("layoutType", defaultStyle.name)
                    val safeLayout = if (rawLayout == "CAMPURAN") SlideTemplateStyle.POIN_KONSEP.name else SlideTemplateStyle.fromRaw(rawLayout).name
                    add(
                        PresentationSlide(
                            slideNumber = i + 1,
                            layoutType = safeLayout,
                            title = s.optString("title").trim().ifBlank { "Slide ${i + 1}" },
                            bullets = bullets.ifEmpty { listOf("Poin pembahasan utama") },
                            speakerNotes = s.optString("speakerNotes").trim()
                        )
                    )
                }
            }
        }
        return deckTitle to list.ifEmpty {
            listOf(
                PresentationSlide(
                    slideNumber = 1,
                    layoutType = SlideTemplateStyle.TUJUAN_BELAJAR.name,
                    title = deckTitle,
                    bullets = listOf("Silakan sunting poin materi sesuai kebutuhan pertemuan")
                )
            )
        }
    }
}
