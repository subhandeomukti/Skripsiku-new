package com.example.data.ai

import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSource
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.PendingAiAttachment
import com.example.data.network.AcademicSearchRepository
import com.example.data.network.AcademicSourceFilter
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val AI_CHAT_TAG = "SkripsiAiAssistant"
private const val CHAT_PRIMARY_TIMEOUT_MS = 35_000L
private const val CHAT_FALLBACK_TIMEOUT_MS = 45_000L

private val CHAT_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val CHAT_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val CHAT_TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests",
    "deadline exceeded", "unexpected", "internal error", "connection", "timeout"
)

data class AiStreamEvent(
    val accumulatedText: String = "",
    val sources: List<AiChatSource> = emptyList(),
    val statusLabel: String = "",
    val done: Boolean = false
)

class SkripsiAiAssistantRepository(
    private val academicSearchRepo: AcademicSearchRepository = AcademicSearchRepository()
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        Kamu adalah SkripsiKu AI — asisten cerdas multifungsi berbahasa Indonesia untuk mahasiswa dan pengguna umum.
        Aturan utama:
        1. Mampu menjawab pertanyaan umum (teknologi, ekonomi, bisnis, pendidikan, agama, sains, sejarah, logika, brainstorming, perhitungan) sekaligus akademik (soal kuliah, makalah, jurnal, proposal, skripsi, rumusan masalah, tujuan, kesimpulan, EYD V).
        2. Gunakan bahasa Indonesia yang natural, ramah, rapi, bertahap, mudah dipahami mahasiswa, dan sesuaikan panjang jawaban dengan kebutuhan.
        3. Gunakan tabel Markdown, poin terstruktur, atau langkah perhitungan rumus bila mempermudah pemahaman.
        4. Jika pengguna mengunggah dokumen (PDF/DOCX/TXT) atau gambar/foto soal, jawab secara ketat berdasarkan isi file/gambar tersebut.
        5. Jika diberikan blok [SUMBER INTERNET/AKADEMIK TERVERIFIKASI], pisahkan secara jelas antara informasi dari sumber tersebut dan analisis/penjelasanmu sendiri.
        6. DILARANG mengarang sumber, jurnal, penulis, DOI, atau tautan palsu. Jika tidak yakin atau informasi belum tersedia, katakan secara jujur.
    """.trimIndent()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isAppCheckFailure(e: Exception): Boolean {
        val combined = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}"
        return combined.contains("app check", ignoreCase = true)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (isAppCheckFailure(e)) return false
        if (e is RequestTimeoutException || e is QuotaExceededException || e is UnknownException || e is IOException) {
            return true
        }
        val msg = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        if (CHAT_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
        if (e is ServerException) {
            return CHAT_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || CHAT_TRANSIENT_PHRASES.any { it in msg }
        }
        return CHAT_TRANSIENT_PHRASES.any { it in msg }
    }

    private fun mapException(e: Exception): Exception {
        if (isAppCheckFailure(e)) {
            return IllegalStateException(
                "Token App Check perangkat belum terdaftar. Buka Menu Admin > Diagnostik Sistem untuk menyalin Debug Token."
            )
        }
        return when (e) {
            is QuotaExceededException -> IllegalStateException("Batas permintaan AI sementara tercapai. Tunggu beberapa detik lalu coba lagi.")
            is TimeoutCancellationException, is RequestTimeoutException -> IllegalStateException("Waktu permintaan AI habis. Periksa koneksi internet dan coba lagi.")
            else -> e
        }
    }

    /**
     * Pencarian sumber nyata (Wikipedia ID OpenSearch + CrossRef/OpenAlex) — tanpa tautan/DOI fiktif.
     */
    suspend fun searchRealSources(query: String): List<AiChatSource> = withContext(Dispatchers.IO) {
        val trimmed = query.trim().take(120)
        if (trimmed.length < 3) return@withContext emptyList()
        val found = mutableListOf<AiChatSource>()

        // 1. Academic verified papers (OpenAlex / CrossRef / Semantic Scholar)
        runCatching {
            val res = academicSearchRepo.search(trimmed, AcademicSourceFilter.ALL)
            res.take(3).forEach { paper ->
                val url = when {
                    paper.doi.isNotBlank() -> "https://doi.org/${paper.doi.trim()}"
                    paper.openAccessPdfUrl.isNotBlank() -> paper.openAccessPdfUrl
                    else -> ""
                }
                if (url.isNotBlank() || paper.title.isNotBlank()) {
                    found += AiChatSource(
                        title = "${paper.title} (${paper.year.ifBlank { "n.d." }})",
                        url = url,
                        snippet = listOfNotNull(
                            paper.authors.takeIf { it.isNotBlank() }?.take(80),
                            paper.journalName.takeIf { it.isNotBlank() }?.take(80)
                        ).joinToString(" · ")
                    )
                }
            }
        }

        // 2. Wikipedia Indonesia OpenSearch (API publik nyata untuk pengetahuan umum)
        if (found.size < 4) {
            runCatching {
                val enc = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://id.wikipedia.org/w/api.php?action=opensearch&search=$enc&limit=3&namespace=0&format=json"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SkripsiKuAndroid/1.0")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val root = JSONArray(body)
                        val titles = root.optJSONArray(1)
                        val descs = root.optJSONArray(2)
                        val links = root.optJSONArray(3)
                        if (titles != null && links != null) {
                            for (i in 0 until minOf(titles.length(), links.length())) {
                                val t = titles.optString(i)
                                val l = links.optString(i)
                                val d = descs?.optString(i).orEmpty()
                                if (t.isNotBlank() && l.startsWith("https://")) {
                                    found += AiChatSource(
                                        title = "$t — Wikipedia ID",
                                        url = l,
                                        snippet = d.take(180)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        found.distinctBy { it.url.ifBlank { it.title } }.take(5)
    }

    fun streamReply(
        historyMessages: List<AiChatMessage>,
        userPrompt: String,
        attachments: List<PendingAiAttachment>,
        useWebSearch: Boolean,
        pinnedContextText: String = ""
    ): Flow<AiStreamEvent> = flow {
        val sources = if (useWebSearch) {
            emit(AiStreamEvent(statusLabel = "Mencari sumber internet & jurnal terverifikasi..."))
            searchRealSources(userPrompt)
        } else {
            emptyList()
        }

        emit(AiStreamEvent(sources = sources, statusLabel = "SkripsiKu AI sedang berpikir..."))

        val historyContent: List<Content> = historyMessages.takeLast(14).map { msg ->
            val role = if (msg.role == "model") "model" else "user"
            content(role) {
                text(msg.text.ifBlank { "(lampiran)" })
            }
        }

        val enrichedPrompt = buildString {
            if (pinnedContextText.isNotBlank()) {
                append("[KONTEKS TEMPLATE AKTIF]\n")
                append(pinnedContextText.take(2500))
                append("\n[/KONTEKS TEMPLATE AKTIF]\n\n")
            }
            if (sources.isNotEmpty()) {
                append("[SUMBER INTERNET/AKADEMIK TERVERIFIKASI]\n")
                sources.forEachIndexed { i, src ->
                    append("${i + 1}. ${src.title}\n   URL: ${src.url}\n")
                    if (src.snippet.isNotBlank()) append("   Ringkasan: ${src.snippet}\n")
                }
                append("[/SUMBER INTERNET/AKADEMIK TERVERIFIKASI]\n")
                append("Instruksi: Gunakan sumber di atas jika relevan, bedakan dengan jelas fakta sumber dari analisismu, dan jangan membuat tautan/DOI baru.\n\n")
            } else if (useWebSearch) {
                append("Catatan: Pencarian sumber eksternal tidak mengembalikan hasil relevan untuk kueri ini. Jangan mengarang URL, DOI, atau jurnal palsu.\n\n")
            }

            val docTexts = attachments.filter { !it.isImage && it.extractedText.isNotBlank() }
            if (docTexts.isNotEmpty()) {
                append("[DOKUMEN TERLAMPIR]\n")
                docTexts.forEach { att ->
                    append("--- File: ${att.displayName} ---\n")
                    append(att.extractedText.take(9000))
                    append("\n")
                }
                append("[/DOKUMEN TERLAMPIR]\n\n")
            }
            append(userPrompt.trim())
        }

        val userTurnContent = content("user") {
            attachments.forEach { att ->
                val rawBytes = att.bytes
                if (att.isImage && rawBytes != null && rawBytes.isNotEmpty() && rawBytes.size <= 15 * 1024 * 1024) {
                    val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    if (bmp != null) {
                        image(bmp)
                    }
                } else if (!att.isImage && att.mimeType == "application/pdf" && rawBytes != null && rawBytes.isNotEmpty() && rawBytes.size <= 10 * 1024 * 1024) {
                    inlineData(rawBytes, "application/pdf")
                }
            }
            text(enrichedPrompt)
        }

        suspend fun runStream(model: GenerativeModel): String {
            val chat = model.startChat(history = historyContent)
            val sb = StringBuilder()
            chat.sendMessageStream(userTurnContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(
                        AiStreamEvent(
                            accumulatedText = sb.toString(),
                            sources = sources,
                            statusLabel = "Menulis jawaban...",
                            done = false
                        )
                    )
                }
            }
            return sb.toString()
        }

        val finalText = try {
            withTimeout(CHAT_PRIMARY_TIMEOUT_MS) { runStream(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_CHAT_TAG, "Primary chat timed out; falling back", e)
            withTimeout(CHAT_FALLBACK_TIMEOUT_MS) { runStream(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                Log.e(AI_CHAT_TAG, "Primary chat non-transient failure", e)
                throw mapException(e)
            }
            Log.w(AI_CHAT_TAG, "Primary chat transient error; falling back", e)
            try {
                withTimeout(CHAT_FALLBACK_TIMEOUT_MS) { runStream(fallbackModel) }
            } catch (e2: CancellationException) {
                throw e2
            } catch (e2: Exception) {
                Log.e(AI_CHAT_TAG, "Fallback chat failed", e2)
                throw mapException(e2)
            }
        }

        if (finalText.isBlank()) {
            throw IllegalStateException("AI tidak mengembalikan jawaban. Silakan coba ulangi pertanyaanmu.")
        }
        emit(
            AiStreamEvent(
                accumulatedText = finalText,
                sources = sources,
                statusLabel = "",
                done = true
            )
        )
    }

    suspend fun reviewReportSubmission(
        submissionTypeLabel: String,
        templateName: String,
        institution: String,
        categoryLabel: String,
        description: String,
        detail: String,
        hasAttachment: Boolean
    ): Result<String> {
        val prompt = """
            Bantu periksa kelengkapan pengajuan "$submissionTypeLabel" untuk Perpustakaan Template SkripsiKu secara singkat (maksimal 5 poin pendek berbahasa Indonesia):
            - Nama template: ${templateName.ifBlank { "(kosong)" }}
            - Institusi/kampus: ${institution.ifBlank { "(kosong)" }}
            - Kategori: $categoryLabel
            - Deskripsi: ${description.ifBlank { "(kosong)" }}
            - Alasan / detail masalah: ${detail.ifBlank { "(kosong)" }}
            - Lampiran file/screenshot: ${if (hasAttachment) "Ada" else "Belum ada"}

            Berikan: (1) status kelengkapan, (2) saran singkat apa yang sebaiknya ditambahkan, dan (3) klasifikasi jenis masalah/kategori yang disarankan. Jangan mengambil keputusan persetujuan akhir (itu wewenang admin).
        """.trimIndent()
        return try {
            val resp = try {
                withTimeout(20_000L) { primaryModel.generateContent(prompt) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw mapException(e)
                withTimeout(25_000L) { fallbackModel.generateContent(prompt) }
            }
            Result.success(resp.text?.trim().orEmpty().ifBlank { "Pemeriksaan selesai, silakan pastikan semua kolom penting sudah terisi." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    fun buildTemplateContextText(template: LibraryTemplateItem): String = buildString {
        appendLine("Nama Template: ${template.name}")
        appendLine("Kategori: ${template.parsedCategory.label}")
        appendLine("Institusi: ${template.institution}")
        appendLine("Format: ${template.formatSummaryText()}")
        appendLine("Deskripsi: ${template.description}")
        if (template.sectionsSummary.isNotBlank()) appendLine("Struktur Bagian: ${template.sectionsSummary}")
        if (template.rulesSummary.isNotBlank()) appendLine("Aturan Penulisan: ${template.rulesSummary}")
        if (template.previewLines.isNotBlank()) appendLine("Contoh Kerangka:\n${template.previewLines}")
    }
}
