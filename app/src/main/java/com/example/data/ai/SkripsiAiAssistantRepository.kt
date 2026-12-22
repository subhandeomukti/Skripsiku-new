package com.example.data.ai

import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.model.AiChatGroundingPayload
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSource
import com.example.data.model.AiGroundingSupport
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.PendingAiAttachment
import com.example.data.network.AcademicSearchRepository
import com.example.data.network.AcademicSourceFilter
import com.example.export.ImportedDocBundle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GroundingMetadata
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val AI_CHAT_TAG = "SkripsiAiAssistant"
private const val CHAT_PRIMARY_TIMEOUT_MS = 35_000L
private const val CHAT_FALLBACK_TIMEOUT_MS = 45_000L
const val WEB_SEARCH_FALLBACK_NOTICE =
    "Pencarian web sedang tidak tersedia, menampilkan jawaban tanpa verifikasi web langsung."

private val CHAT_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val CHAT_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val CHAT_TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "overload", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests",
    "deadline exceeded", "unexpected", "internal error", "connection", "timeout",
    "busy", "try again", "gateway"
)

data class AiStreamEvent(
    val accumulatedText: String = "",
    val grounding: AiChatGroundingPayload = AiChatGroundingPayload(),
    val statusLabel: String = "",
    val done: Boolean = false
) {
    val sources: List<AiChatSource>
        get() = grounding.sources
}

data class TemplateMappedSection(
    val chapterGroup: String,
    val sectionTitle: String,
    val content: String
)

data class TemplateExtractedReference(
    val authors: String = "",
    val year: String = "",
    val title: String = "",
    val journalName: String = "",
    val volume: String = "",
    val issue: String = "",
    val pages: String = "",
    val publisherCity: String = "",
    val doi: String = "",
    val rawCitation: String = ""
)

data class TemplateCopyResult(
    val docTitle: String,
    val docType: String,
    val campusTemplateId: String = "",
    val templateSummary: String,
    val authorName: String = "",
    val authorIdNumber: String = "",
    val coAuthors: String = "",
    val authorEmail: String = "",
    val lecturerName: String = "",
    val faculty: String = "",
    val studyProgram: String = "",
    val campusName: String = "",
    val year: String = "",
    val researchDuration: String = "",
    val researchCost: String = "",
    val fontName: String = "Times New Roman",
    val fontSizePt: Long = 12L,
    val lineSpacing: Double = 1.5,
    val marginTopCm: Double = 4.0,
    val marginLeftCm: Double = 3.0,
    val marginRightCm: Double = 3.0,
    val marginBottomCm: Double = 3.0,
    val journalColumns: Long = 1L,
    val sections: List<TemplateMappedSection> = emptyList(),
    val references: List<TemplateExtractedReference> = emptyList(),
    val notes: String = ""
) {
    fun formatSummary(): String {
        val sp = "%.2f".format(lineSpacing).trimEnd('0').trimEnd('.')
        val mg = "${"%.1f".format(marginTopCm)}/${"%.1f".format(marginLeftCm)}/${"%.1f".format(marginRightCm)}/${"%.1f".format(marginBottomCm)} cm"
        val cols = if (journalColumns >= 2L) " · $journalColumns kolom" else ""
        return "$fontName ${fontSizePt}pt · Spasi $sp · Margin $mg$cols"
    }

    fun toPlainFormattedText(): String = buildString {
        appendLine(docTitle.uppercase())
        if (authorName.isNotBlank()) {
            appendLine("Peneliti: $authorName")
        }
        if (coAuthors.isNotBlank()) {
            appendLine("Tim: $coAuthors")
        }
        appendLine()
        var lastGroup = ""
        sections.forEach { sec ->
            if (sec.chapterGroup.isNotBlank() && !sec.chapterGroup.equals(lastGroup, ignoreCase = true)) {
                appendLine(sec.chapterGroup.uppercase())
                lastGroup = sec.chapterGroup
            }
            if (sec.sectionTitle.isNotBlank()) appendLine(sec.sectionTitle)
            appendLine(sec.content.trim())
            appendLine()
        }
        if (references.isNotEmpty()) {
            appendLine("DAFTAR PUSTAKA")
            references.forEach { ref ->
                val line = ref.rawCitation.ifBlank {
                    listOfNotNull(
                        ref.authors.takeIf { it.isNotBlank() },
                        ref.year.takeIf { it.isNotBlank() }?.let { "($it)." },
                        ref.title.takeIf { it.isNotBlank() },
                        ref.journalName.takeIf { it.isNotBlank() }
                    ).joinToString(" ")
                }
                if (line.isNotBlank()) appendLine(line)
            }
        }
    }.trim()
}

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
        5. Jika fitur pencarian web / Google Search aktif, gunakan hasil pencarian web sebagai acuan utama untuk fakta terkini, regulasi, statistik, atau data yang bisa berubah.
        6. DILARANG mengarang URL, judul sumber, jurnal, penulis, atau DOI yang tidak ada di metadata grounding/hasil pencarian.
        7. Jika hasil pencarian web tidak cukup, terbatas, atau kosong, katakan secara jujur keterbatasan datanya.
        8. Bedakan secara jelas mana informasi yang bersumber dari hasil web/dokumen dan mana yang merupakan analisis atau opini umum.
    """.trimIndent()

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        useGoogleSearch: Boolean
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(systemPrompt) },
            tools = if (useGoogleSearch) listOf(Tool.googleSearch()) else null,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, useGoogleSearch = false)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, useGoogleSearch = false)
    }

    private val secondaryModel by lazy {
        createModel("gemini-3.8-flash", ThinkingLevel.LOW, useGoogleSearch = false)
    }

    private val primaryGroundedModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, useGoogleSearch = true)
    }

    private val fallbackGroundedModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, useGoogleSearch = true)
    }

    private val secondaryGroundedModel by lazy {
        createModel("gemini-3.8-flash", ThinkingLevel.LOW, useGoogleSearch = true)
    }

    private fun createTemplateCopyModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    """
                    Kamu adalah asisten penataan dokumen akademik SkripsiKu.
                    Tugasmu adalah menyalin, mengadaptasi gaya bahasa sesuai perintah pengguna, dan merapikan isi artikel milik pengguna ke dalam struktur & urutan bagian dari template yang diberikan.
                    ATURAN WAJIB (ANTI-HALUSINASI):
                    1. Pertahankan seluruh fakta, angka, argumen, kutipan, nama penulis, tahun, dan DOI dari artikel pengguna secara akurat.
                    2. DILARANG mengarang data, angka statistik, sitasi, judul jurnal, penulis, atau DOI baru.
                    3. Sesuaikan urutan bab/subbab persis mengikuti template pengguna.
                    4. Ikuti perintah gaya bahasa dan penulisan dari pengguna (misalnya: bahasa pelaporan yang objektif/pasif-formal, bahasa laporan resmi, bahasa akademik baku EYD V, atau format jurnal) selama tidak mengubah atau menambah fakta sumber.
                    5. Jika ada bagian wajib di template yang belum ada datanya di artikel pengguna, isi tepat dengan: "[Lengkapi bagian ini sesuai data penelitian Anda]".
                    6. Kembalikan HANYA objek JSON valid tanpa teks tambahan di luar JSON.
                    """.trimIndent()
                )
            },
            generationConfig = generationConfig {
                maxOutputTokens = 8192
                temperature = 0.2f
                responseMimeType = "application/json"
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val templateCopyPrimaryModel by lazy {
        createTemplateCopyModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val templateCopyFallbackModel by lazy {
        createTemplateCopyModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val templateCopyTertiaryModel by lazy {
        createTemplateCopyModel("gemini-3.8-flash", ThinkingLevel.LOW)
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
        return CHAT_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || CHAT_TRANSIENT_PHRASES.any { it in msg }
    }

    private fun mapException(e: Exception): Exception {
        if (isAppCheckFailure(e)) {
            return IllegalStateException(
                "Token App Check perangkat belum terdaftar. Buka Menu Admin > Diagnostik Sistem untuk menyalin Debug Token."
            )
        }
        val msg = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}".lowercase()
        return when {
            e is QuotaExceededException || "rate limit" in msg || "429" in msg || "quota" in msg ->
                IllegalStateException("Batas permintaan AI sementara tercapai. Tunggu beberapa detik lalu ketuk Coba Lagi.")
            e is TimeoutCancellationException || e is RequestTimeoutException ->
                IllegalStateException("Waktu permintaan AI habis karena server sedang padat. Silakan ketuk Coba Lagi.")
            "overload" in msg || "high demand" in msg || "unavailable" in msg || "503" in msg || "504" in msg ->
                IllegalStateException("Server AI sedang padat/overload setelah beberapa kali percobaan otomatis. Tunggu beberapa detik lalu ketuk Coba Lagi.")
            else -> e
        }
    }

    private suspend fun runTemplateStreamWithFailover(requestContent: Content): String {
        val attempts = listOf(
            Triple(templateCopyPrimaryModel, 32_000L, 0L),
            Triple(templateCopyFallbackModel, 36_000L, 1_100L),
            Triple(templateCopyTertiaryModel, 36_000L, 2_000L),
            Triple(templateCopyFallbackModel, 40_000L, 2_800L)
        )
        var lastError: Exception? = null
        for ((idx, attempt) in attempts.withIndex()) {
            val (model, timeoutMs, backoffMs) = attempt
            if (backoffMs > 0L) {
                currentCoroutineContext().ensureActive()
                delay(backoffMs)
            }
            try {
                val streamed = withTimeout(timeoutMs) {
                    val buf = StringBuilder()
                    model.generateContentStream(requestContent).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) buf.append(delta)
                    }
                    buf.toString().trim()
                }
                if (streamed.isNotBlank()) return streamed
                lastError = IOException("Respons AI kosong.")
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(AI_CHAT_TAG, "Template copy attempt ${idx + 1} timed out after ${timeoutMs}ms", e)
                lastError = e
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) {
                    throw mapException(e)
                }
                Log.w(AI_CHAT_TAG, "Template copy attempt ${idx + 1} hit transient error (${e.message})", e)
                lastError = e
            }
        }
        throw mapException(lastError ?: IllegalStateException("Layanan AI sedang sibuk."))
    }

    private fun extractGroundingPayload(
        metadata: GroundingMetadata?,
        previous: AiChatGroundingPayload
    ): AiChatGroundingPayload {
        if (metadata == null) return previous

        val mergedQueries = buildList {
            addAll(previous.webSearchQueries)
            runCatching { metadata.webSearchQueries }.getOrDefault(emptyList()).forEach { rawQ ->
                val q = rawQ.trim()
                if (q.isNotBlank() && q !in this) add(q)
            }
        }

        val mergedSources = previous.sources.toMutableList()
        val keyToIndex = mutableMapOf<String, Int>()
        mergedSources.forEachIndexed { idx, s ->
            val key = s.url.trim().ifBlank { s.title.trim() }.lowercase()
            if (key.isNotBlank()) keyToIndex[key] = idx
        }

        val rawChunks = runCatching { metadata.groundingChunks }.getOrDefault(emptyList())
        val rawIndexToCleanIndex = mutableMapOf<Int, Int>()
        rawChunks.forEachIndexed { rawIdx, chunk ->
            val web = runCatching { chunk.web }.getOrNull() ?: return@forEachIndexed
            val rawUri = runCatching { web.uri }.getOrNull().orEmpty().trim()
            val safeUri = if (rawUri.startsWith("https://", true) || rawUri.startsWith("http://", true)) {
                rawUri
            } else {
                ""
            }
            val rawDomain = runCatching { web.domain }.getOrNull().orEmpty().trim().removePrefix("www.")
            val rawTitle = runCatching { web.title }.getOrNull().orEmpty().trim()
            val cleanTitle = rawTitle.ifBlank { rawDomain.ifBlank { safeUri } }
            if (safeUri.isBlank() && cleanTitle.isBlank()) return@forEachIndexed

            val candidate = AiChatSource(
                title = cleanTitle.take(200),
                url = safeUri.take(600),
                domain = rawDomain.take(120)
            )
            val resolvedDomain = candidate.resolvedDomain()
            val normalizedCandidate = if (candidate.domain.isBlank() && resolvedDomain.isNotBlank()) {
                candidate.copy(domain = resolvedDomain)
            } else {
                candidate
            }

            val dedupKey = normalizedCandidate.url.ifBlank { normalizedCandidate.title }.lowercase()
            val existingIdx = keyToIndex[dedupKey]
            if (existingIdx != null) {
                rawIndexToCleanIndex[rawIdx] = existingIdx
            } else {
                val newIdx = mergedSources.size
                mergedSources.add(normalizedCandidate)
                keyToIndex[dedupKey] = newIdx
                rawIndexToCleanIndex[rawIdx] = newIdx
            }
        }

        val mergedSupports = previous.supports.toMutableList()
        val seenSupportKeys = mergedSupports.map { "${it.text.trim().lowercase()}|${it.sourceIndices.joinToString(",")}" }.toMutableSet()
        val rawSupports = runCatching { metadata.groundingSupports }.getOrDefault(emptyList())
        rawSupports.forEach { sup ->
            val segText = runCatching { sup.segment.text }.getOrDefault("").trim()
            if (segText.length < 3) return@forEach
            val rawIndices = runCatching { sup.groundingChunkIndices }.getOrDefault(emptyList())
            val mappedIndices = rawIndices.mapNotNull { rawIdx -> rawIndexToCleanIndex[rawIdx] }.distinct().sorted()
            if (mappedIndices.isEmpty()) return@forEach
            val key = "${segText.lowercase()}|${mappedIndices.joinToString(",")}"
            if (seenSupportKeys.add(key)) {
                mergedSupports.add(AiGroundingSupport(text = segText.take(220), sourceIndices = mappedIndices))
            }
        }

        val grounded = mergedSources.isNotEmpty() || mergedQueries.isNotEmpty()
        return AiChatGroundingPayload(
            sources = mergedSources.take(12),
            webSearchQueries = mergedQueries.take(6),
            supports = mergedSupports.take(16),
            fallbackNotice = previous.fallbackNotice,
            isGrounded = grounded || previous.isGrounded
        )
    }

    /**
     * Pencarian sumber akademik/ensiklopedia tambahan (bila dibutuhkan secara terpisah).
     */
    suspend fun searchRealSources(query: String): List<AiChatSource> = withContext(Dispatchers.IO) {
        val trimmed = query.trim().take(120)
        if (trimmed.length < 3) return@withContext emptyList()
        val found = mutableListOf<AiChatSource>()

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

    private data class StreamRunResult(
        val text: String,
        val grounding: AiChatGroundingPayload
    )

    fun streamReply(
        historyMessages: List<AiChatMessage>,
        userPrompt: String,
        attachments: List<PendingAiAttachment>,
        useWebSearch: Boolean,
        pinnedContextText: String = ""
    ): Flow<AiStreamEvent> = flow {
        emit(
            AiStreamEvent(
                statusLabel = if (useWebSearch) {
                    "Mencari informasi di Google Search..."
                } else {
                    "SkripsiKu AI sedang berpikir..."
                }
            )
        )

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

        suspend fun runStream(
            model: GenerativeModel,
            fallbackNotice: String = "",
            isGroundedAttempt: Boolean = false
        ): StreamRunResult {
            val chat = model.startChat(history = historyContent)
            val sb = StringBuilder()
            var grounding = AiChatGroundingPayload(fallbackNotice = fallbackNotice)
            chat.sendMessageStream(userTurnContent).collect { chunk ->
                val meta = runCatching { chunk.candidates.firstOrNull()?.groundingMetadata }.getOrNull()
                if (meta != null) {
                    grounding = extractGroundingPayload(meta, grounding)
                }
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                }
                if (!delta.isNullOrEmpty() || meta != null) {
                    val label = when {
                        sb.isNotEmpty() -> "Menulis jawaban..."
                        isGroundedAttempt && grounding.webSearchQueries.isNotEmpty() -> "Membaca hasil pencarian web..."
                        isGroundedAttempt -> "Mencari informasi di Google Search..."
                        else -> "SkripsiKu AI sedang berpikir..."
                    }
                    emit(
                        AiStreamEvent(
                            accumulatedText = sb.toString(),
                            grounding = grounding,
                            statusLabel = label,
                            done = false
                        )
                    )
                }
            }
            return StreamRunResult(text = sb.toString(), grounding = grounding)
        }

        suspend fun runStandardPair(fallbackNotice: String): StreamRunResult {
            val attempts = listOf(
                Triple(primaryModel, CHAT_PRIMARY_TIMEOUT_MS, 0L),
                Triple(fallbackModel, CHAT_FALLBACK_TIMEOUT_MS, 900L),
                Triple(secondaryModel, CHAT_FALLBACK_TIMEOUT_MS, 1_600L),
                Triple(fallbackModel, CHAT_FALLBACK_TIMEOUT_MS, 2_400L)
            )
            var lastError: Exception? = null
            for ((idx, attempt) in attempts.withIndex()) {
                val (model, timeoutMs, backoffMs) = attempt
                if (backoffMs > 0L) {
                    currentCoroutineContext().ensureActive()
                    emit(
                        AiStreamEvent(
                            accumulatedText = "",
                            grounding = AiChatGroundingPayload(fallbackNotice = fallbackNotice),
                            statusLabel = "Server AI sibuk, mencoba jalur cadangan (${idx + 1}/${attempts.size})..."
                        )
                    )
                    delay(backoffMs)
                }
                try {
                    val res = withTimeout(timeoutMs) {
                        runStream(model, fallbackNotice = fallbackNotice, isGroundedAttempt = false)
                    }
                    if (res.text.isNotBlank()) return res
                    lastError = IOException("Empty AI response")
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(AI_CHAT_TAG, "Chat attempt ${idx + 1} timed out", e)
                    lastError = e
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!isTransientFailure(e)) {
                        Log.e(AI_CHAT_TAG, "Chat non-transient failure", e)
                        throw mapException(e)
                    }
                    Log.w(AI_CHAT_TAG, "Chat attempt ${idx + 1} transient error (${e.message})", e)
                    lastError = e
                }
            }
            throw mapException(lastError ?: IllegalStateException("Layanan AI sedang sibuk."))
        }

        suspend fun runGroundedPair(): StreamRunResult? {
            val groundedAttempts = listOf(
                Triple(primaryGroundedModel, CHAT_PRIMARY_TIMEOUT_MS, 0L),
                Triple(fallbackGroundedModel, CHAT_FALLBACK_TIMEOUT_MS, 800L),
                Triple(secondaryGroundedModel, CHAT_FALLBACK_TIMEOUT_MS, 1_400L)
            )
            for ((idx, attempt) in groundedAttempts.withIndex()) {
                val (model, timeoutMs, backoffMs) = attempt
                if (backoffMs > 0L) {
                    currentCoroutineContext().ensureActive()
                    emit(
                        AiStreamEvent(
                            accumulatedText = "",
                            grounding = AiChatGroundingPayload(),
                            statusLabel = "Pencarian web sibuk, mencoba jalur cadangan (${idx + 1}/${groundedAttempts.size})..."
                        )
                    )
                    delay(backoffMs)
                }
                try {
                    val res = withTimeout(timeoutMs) {
                        runStream(model, isGroundedAttempt = true)
                    }
                    if (res.text.isNotBlank()) return res
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    Log.w(AI_CHAT_TAG, "Grounded search attempt ${idx + 1} timed out", e)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (isAppCheckFailure(e)) {
                        Log.e(AI_CHAT_TAG, "App Check error on grounded request", e)
                        throw mapException(e)
                    }
                    Log.w(AI_CHAT_TAG, "Grounded search attempt ${idx + 1} failed (${e.message})", e)
                }
            }
            return null
        }

        val finalResult = if (useWebSearch) {
            runGroundedPair() ?: run {
                emit(
                    AiStreamEvent(
                        accumulatedText = "",
                        grounding = AiChatGroundingPayload(fallbackNotice = WEB_SEARCH_FALLBACK_NOTICE),
                        statusLabel = "Melanjutkan tanpa pencarian web..."
                    )
                )
                runStandardPair(fallbackNotice = WEB_SEARCH_FALLBACK_NOTICE)
            }
        } else {
            runStandardPair(fallbackNotice = "")
        }

        if (finalResult.text.isBlank()) {
            throw IllegalStateException("AI tidak mengembalikan jawaban. Silakan coba ulangi pertanyaanmu.")
        }
        emit(
            AiStreamEvent(
                accumulatedText = finalResult.text,
                grounding = finalResult.grounding,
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
            val attempts = listOf(
                Triple(primaryModel, 20_000L, 0L),
                Triple(fallbackModel, 25_000L, 900L),
                Triple(secondaryModel, 25_000L, 1_600L)
            )
            var lastErr: Exception? = null
            var replyText = ""
            for ((model, timeoutMs, backoffMs) in attempts) {
                if (backoffMs > 0L) {
                    currentCoroutineContext().ensureActive()
                    delay(backoffMs)
                }
                try {
                    val resp = withTimeout(timeoutMs) { model.generateContent(prompt) }
                    replyText = resp.text?.trim().orEmpty()
                    if (replyText.isNotBlank()) break
                } catch (e: CancellationException) {
                    if (e is TimeoutCancellationException) {
                        currentCoroutineContext().ensureActive()
                        lastErr = e
                    } else {
                        throw e
                    }
                } catch (e: Exception) {
                    if (!isTransientFailure(e)) throw mapException(e)
                    lastErr = e
                }
            }
            if (replyText.isBlank() && lastErr != null) throw lastErr
            Result.success(replyText.ifBlank { "Pemeriksaan selesai, silakan pastikan semua kolom penting sudah terisi." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapException(e))
        }
    }

    private fun detectTargetTemplateId(
        templateBundle: ImportedDocBundle?,
        libraryTemplate: LibraryTemplateItem?,
        extraInstructions: String
    ): String {
        val libId = libraryTemplate?.campusTemplate?.trim().orEmpty()
        val tplName = templateBundle?.displayName ?: libraryTemplate?.name.orEmpty()
        val tplText = templateBundle?.extractedText.orEmpty()

        if (com.example.data.model.LaporanPenelitianHelper.isTemplateTargetMatch(
                displayName = tplName,
                extractedText = tplText,
                libraryTemplateId = libId,
                extraInstructions = extraInstructions
            )
        ) {
            return com.example.data.model.LaporanPenelitianHelper.TEMPLATE_ID
        }
        if (libId.isNotBlank() && !libId.equals("SN-Dikti", ignoreCase = true)) {
            return libId
        }
        val combinedLower = "$tplName ${tplText.take(2500)}".lowercase()
        return when {
            combinedLower.contains("baitul hikmah") ->
                com.example.data.model.BaitulHikmahJournalHelper.TEMPLATE_ID
            combinedLower.contains("abdi unisap") ->
                com.example.data.model.AbdiUnisapJournalHelper.TEMPLATE_ID
            combinedLower.contains("iches") ->
                com.example.data.model.IchesJournalHelper.TEMPLATE_ID
            combinedLower.contains("abu zairi") && combinedLower.contains("makalah") ->
                com.example.data.model.IazMakalahHelper.TEMPLATE_ID
            else -> ""
        }
    }

    suspend fun mapArticleIntoTemplate(
        templateBundle: ImportedDocBundle?,
        libraryTemplate: LibraryTemplateItem?,
        articleBundle: ImportedDocBundle?,
        pastedArticleText: String,
        extraInstructions: String = ""
    ): Result<TemplateCopyResult> {
        val hasTemplate = templateBundle != null || libraryTemplate != null
        val hasArticle = articleBundle != null || pastedArticleText.trim().isNotBlank()
        if (!hasTemplate) {
            return Result.failure(IllegalArgumentException("Pilih atau unggah file template terlebih dahulu."))
        }
        if (!hasArticle) {
            return Result.failure(IllegalArgumentException("Unggah file artikel atau tempelkan teks artikel yang ingin dirapikan."))
        }

        val targetTemplateId = detectTargetTemplateId(templateBundle, libraryTemplate, extraInstructions)
        val isLaporanTarget = com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(targetTemplateId)

        val resolvedFontName = if (isLaporanTarget) {
            com.example.data.model.LaporanPenelitianHelper.DEFAULT_FONT
        } else {
            templateBundle?.fontName?.takeIf { it.isNotBlank() }
                ?: libraryTemplate?.fontName?.takeIf { it.isNotBlank() }
                ?: "Times New Roman"
        }
        val resolvedFontSize = if (isLaporanTarget) {
            com.example.data.model.LaporanPenelitianHelper.DEFAULT_FONT_SIZE_PT
        } else {
            templateBundle?.fontSizePt?.takeIf { it in 10L..14L }
                ?: libraryTemplate?.fontSizePt?.takeIf { it in 10L..14L }
                ?: 12L
        }
        val resolvedLineSpacing = if (isLaporanTarget) {
            com.example.data.model.LaporanPenelitianHelper.DEFAULT_LINE_SPACING
        } else {
            templateBundle?.lineSpacing?.takeIf { it in 1.0..2.5 }
                ?: libraryTemplate?.lineSpacing?.takeIf { it in 1.0..2.5 }
                ?: 1.5
        }
        val resolvedMarginTop = if (isLaporanTarget) {
            com.example.data.model.LaporanPenelitianHelper.MARGIN_TOP_CM
        } else {
            templateBundle?.marginTopCm?.takeIf { it in 1.0..6.0 }
                ?: libraryTemplate?.marginTopCm?.takeIf { it in 1.0..6.0 }
                ?: 4.0
        }
        val resolvedMarginLeft = if (isLaporanTarget) {
            com.example.data.model.LaporanPenelitianHelper.MARGIN_LEFT_CM
        } else {
            templateBundle?.marginLeftCm?.takeIf { it in 1.0..6.0 }
                ?: libraryTemplate?.marginLeftCm?.takeIf { it in 1.0..6.0 }
                ?: 4.0
        }
        val resolvedMarginRight = if (isLaporanTarget) {
            com.example.data.model.LaporanPenelitianHelper.MARGIN_RIGHT_CM
        } else {
            templateBundle?.marginRightCm?.takeIf { it in 1.0..6.0 }
                ?: libraryTemplate?.marginRightCm?.takeIf { it in 1.0..6.0 }
                ?: 3.0
        }
        val resolvedMarginBottom = if (isLaporanTarget) {
            com.example.data.model.LaporanPenelitianHelper.MARGIN_BOTTOM_CM
        } else {
            templateBundle?.marginBottomCm?.takeIf { it in 1.0..6.0 }
                ?: libraryTemplate?.marginBottomCm?.takeIf { it in 1.0..6.0 }
                ?: 3.0
        }
        val resolvedColumns = if (isLaporanTarget) {
            1L
        } else {
            templateBundle?.journalColumns?.takeIf { it in 1L..2L }
                ?: libraryTemplate?.journalColumns?.takeIf { it in 1L..2L }
                ?: 1L
        }

        val combinedArticleText = buildString {
            if (articleBundle?.extractedText?.isNotBlank() == true) {
                appendLine(articleBundle.extractedText)
            }
            if (pastedArticleText.isNotBlank()) {
                appendLine(pastedArticleText.trim())
            }
        }.trim()

        val promptText = buildString {
            appendLine("Salin dan rapikan artikel pengguna berikut ke dalam struktur template target.")
            appendLine()
            appendLine("[TEMPLATE TARGET]")
            if (templateBundle != null) {
                appendLine("Nama file template: ${templateBundle.displayName}")
                val specs = templateBundle.formatSpecsSummary()
                if (specs.isNotBlank()) appendLine("Format terdeteksi dari DOCX: $specs")
                if (templateBundle.extractedText.isNotBlank()) {
                    appendLine("Isi/kerangka template:")
                    appendLine(templateBundle.extractedText.take(14_000))
                } else if (templateBundle.rawBytes != null) {
                    appendLine("(Struktur template terdapat pada lampiran PDF pertama.)")
                }
            } else if (libraryTemplate != null) {
                appendLine(buildTemplateContextText(libraryTemplate))
            }
            appendLine("[/TEMPLATE TARGET]")
            appendLine()
            appendLine("[ARTIKEL SUMBER PENGGUNA]")
            if (articleBundle != null) {
                appendLine("Nama file artikel: ${articleBundle.displayName}")
                if (articleBundle.extractedText.isNotBlank()) {
                    appendLine(articleBundle.extractedText.take(18_000))
                } else if (articleBundle.rawBytes != null) {
                    appendLine("(Isi artikel terdapat pada lampiran PDF artikel.)")
                }
            }
            if (pastedArticleText.isNotBlank()) {
                appendLine(pastedArticleText.trim().take(18_000))
            }
            appendLine("[/ARTIKEL SUMBER PENGGUNA]")
            if (extraInstructions.isNotBlank()) {
                appendLine()
                appendLine("[PERINTAH PENGGUNA YANG HARUS DIIKUTI]")
                appendLine(extraInstructions.trim().take(1200))
                appendLine("Pastikan gaya bahasa, nada penulisan (mis. bahasa pelaporan/laporan resmi/EYD V), serta penataan bab benar-benar mengikuti perintah di atas tanpa mengarang data baru.")
                appendLine("[/PERINTAH PENGGUNA YANG HARUS DIIKUTI]")
            }
            if (isLaporanTarget) {
                appendLine()
                appendLine("[ATURAN KHUSUS TEMPLATE LAPORAN PENELITIAN (WAJIB DIPATUHI)]")
                appendLine("1. JANGAN membuat bagian/section berjudul 'COVER', 'COVER TIM PENELITI', 'HALAMAN PENGESAHAN', 'DAFTAR ISI', atau 'DAFTAR PUSTAKA' di dalam array 'sections'! Sampul Tim Peneliti, Halaman Pengesahan (13 baris + tanda tangan), Daftar Isi (Romawi & Arab), dan Daftar Pustaka APA 7 dirender OTOMATIS oleh sistem aplikasi dari field metadata JSON dan array 'references'.")
                appendLine("2. Ekstrak metadata asli artikel ke field JSON: authorName (hanya nama Ketua Peneliti + gelar tanpa nama kampus), authorIdNumber (NIDN/NIM jika ada), coAuthors (format 'Nama Anggota (Kampus jika ada) | NIDN/NIM atau - | Anggota', dipisah titik koma jika >1), campusName (nama institusi ketua peneliti), studyProgram, year, lecturerName (jika ada Ketua LP2M), researchDuration, researchCost. Jika tidak ada di artikel, isi string kosong \"\".")
                appendLine("3. Gunakan HANYA 'chapterGroup' persis berikut pada 'sections' (urutan harus rapi):")
                appendLine("   - \"AWAL\":")
                appendLine("     * \"Kata Pengantar\" (isi kalimat kata pengantar laporan penelitian yang formal & menyebut judul penelitian; JANGAN tulis tanggal/tanda tangan di akhir)")
                appendLine("     * \"Abstrak & Abstract\" (format persis:\n       Abstrak:\n       [Nama Belakang, Nama Depan], [Tahun], [Judul Penelitian]\n       <1 paragraf ringkasan 150-250 kata>\n       Kata Kunci: k1, k2, k3, k4\n\n       Abstract:\n       [Last Name, First Name], [Year], [English Title]\n       <1 paragraf terjemahan bahasa Inggris>\n       Keywords: k1, k2, k3, k4)")
                appendLine("   - \"BAB I PENDAHULUAN\": \"A. Latar Belakang\", \"B. Rumusan Masalah\", \"C. Tujuan Penelitian\", \"D. Kajian Terdahulu\" (jika artikel memuat kajian/penelitian terdahulu, sajikan pengantar + tabel Markdown 'Tabel 1.1 Kajian Terdahulu' dengan kolom | No | Penulis, Tahun, Judul | Hasil Penelitian | Persamaan | Perbedaan | + baris 'Sumber: data diolah oleh peneliti, <tahun>.')")
                appendLine("   - \"BAB II KAJIAN PUSTAKA\": \"A. Konsep <Topik Utama 1>\", \"B. Konsep <Topik Utama 2>\", \"C. <Topik> dalam Perspektif <Teori/Hukum A>\", \"D. <Topik> dalam Perspektif <Teori/Hukum B>\", \"E. Kerangka Berfikir Penelitian\" (jika cocok sertakan 'Gambar 1. Bagan Kerangka Berfikir Penelitian' + '(Ilustrasi Konseptual: ... -> ... -> ...)' + 'Sumber: data diolah oleh peneliti, <tahun>.')")
                appendLine("   - \"BAB III METODOLOGI PENELITIAN\": \"A. Pendekatan dan Jenis Penelitian\", \"B. Kehadiran Peneliti\", \"C. Jenis dan Sumber Data\", \"D. Teknik Pengumpulan Data\", \"E. Teknik Analisis Data\", \"F. Rencana Pembahasan\", \"G. Pengecekan Keabsahan Data\"")
                appendLine("   - \"BAB IV HASIL DAN PEMBAHASAN\": \"A. Dampak dan Kondisi Aktual Masalah Penelitian\", \"B. Hasil Penelitian\" (seluruh temuan empiris/data artikel dipetakan rapi dengan penomoran 1., 2., 3., ... atau tabel Markdown)")
                appendLine("   - \"BAB V PEMBAHASAN\": \"A. Pengertian <Topik Utama>\", \"B. Dampak <Topik> terhadap <Objek Penelitian>\", \"C. Perspektif <Teori/Hukum A>\", \"D. Perspektif <Teori/Hukum B>\", \"E. Problematika dan Tantangan\", \"F. Upaya Solusi dan Perlindungan\"")
                appendLine("   - \"BAB VI PENUTUP\": \"A. Kesimpulan\", \"B. Saran\"")
                appendLine("   - \"LAMPIRAN\": \"Lampiran 1 Dokumentasi Penelitian\" (isi \"\" jika artikel tidak punya foto/lampiran)")
                appendLine("4. Gunakan gaya bahasa PELAPORAN PENELITIAN yang baku, objektif, dan sistematis sesuai EYD V tanpa mengarang angka/temuan/sitasi yang tidak ada pada artikel asli.")
                appendLine("5. Ekstrak seluruh pustaka/daftar referensi dari artikel sumber ke array 'references'. Jangan buang atau duplikasi Daftar Pustaka ke dalam BAB VI.")
                appendLine("[/ATURAN KHUSUS TEMPLATE LAPORAN PENELITIAN]")
            }
            appendLine()
            appendLine("Kembalikan JSON dengan skema persis berikut:")
            appendLine(
                """
                {
                  "docTitle": "Judul artikel sesuai sumber pengguna tanpa kata LAPORAN PENELITIAN",
                  "docType": "${if (isLaporanTarget) "SKRIPSI" else "MAKALAH atau JURNAL atau SKRIPSI"}",
                  "authorName": "Nama Ketua Peneliti / Penulis pertama + gelar (jika tercantum)",
                  "authorIdNumber": "NIDN/NIM/NPM ketua peneliti (jika tercantum, jika tidak kosongkan)",
                  "coAuthors": "Daftar anggota peneliti format: Nama Anggota (Institusi jika ada) | NIDN/NIM atau - | Anggota",
                  "authorEmail": "Email penulis jika tercantum",
                  "lecturerName": "Nama Ketua LP2M | NIDN (jika tercantum)",
                  "faculty": "Jabatan Fungsional / Fakultas (jika tercantum)",
                  "studyProgram": "Program studi jika tercantum",
                  "campusName": "Nama institusi penelitian/kampus jika tercantum",
                  "year": "Tahun penelitian (mis. 2026)",
                  "researchDuration": "Lama penelitian jika tercantum",
                  "researchCost": "Biaya penelitian jika tercantum",
                  "templateSummary": "Ringkasan singkat struktur template yang diikuti (1 kalimat)",
                  "notes": "Catatan singkat bagian yang perlu dilengkapi pengguna (bila ada)",
                  "sections": [
                    {
                      "chapterGroup": "AWAL atau BAB I PENDAHULUAN .. BAB VI PENUTUP atau LAMPIRAN",
                      "sectionTitle": "Nama subbab sesuai template",
                      "content": "Teks artikel yang sudah dirapikan ke bagian ini (gunakan baris kosong antar paragraf, jaga semua fakta & sitasi asli)."
                    }
                  ],
                  "references": [
                    {
                      "authors": "Nama penulis (mis. Rahman, A.)",
                      "year": "Tahun terbit",
                      "title": "Judul buku/artikel",
                      "journalName": "Nama jurnal / penerbit",
                      "volume": "",
                      "issue": "",
                      "pages": "",
                      "publisherCity": "",
                      "doi": "",
                      "rawCitation": "Teks sitasi lengkap APA 7"
                    }
                  ]
                }
                """.trimIndent()
            )
        }

        val requestContent = content("user") {
            val tplBytes = templateBundle?.rawBytes
            if (templateBundle?.mimeType == "application/pdf" && tplBytes != null && tplBytes.isNotEmpty()) {
                inlineData(tplBytes, "application/pdf")
            }
            val artBytes = articleBundle?.rawBytes
            if (articleBundle?.mimeType == "application/pdf" && artBytes != null && artBytes.isNotEmpty()) {
                inlineData(artBytes, "application/pdf")
            }
            text(promptText)
        }

        return try {
            val rawText = runTemplateStreamWithFailover(requestContent)
            val cleanedJson = rawText
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val obj = JSONObject(cleanedJson)
            val arr = obj.optJSONArray("sections") ?: JSONArray()
            val rawSections = buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val title = item.optString("sectionTitle").trim()
                    val body = item.optString("content").trim()
                    val group = item.optString("chapterGroup").trim().ifBlank { "BAGIAN" }
                    if (title.isNotBlank() || body.isNotBlank()) {
                        add(
                            TemplateMappedSection(
                                chapterGroup = group.take(100),
                                sectionTitle = title.ifBlank { "Bagian ${i + 1}" }.take(150),
                                content = body
                            )
                        )
                    }
                }
            }
            if (rawSections.isEmpty()) {
                throw IllegalStateException("AI tidak menghasilkan bagian terstruktur. Coba periksa isi file template/artikel dan ulangi.")
            }

            val refsArr = obj.optJSONArray("references") ?: JSONArray()
            val rawRefs = buildList {
                for (i in 0 until refsArr.length()) {
                    val r = refsArr.optJSONObject(i) ?: continue
                    val title = r.optString("title").trim()
                    val authors = r.optString("authors").trim()
                    val rawCite = r.optString("rawCitation").trim()
                    if (title.isNotBlank() || authors.isNotBlank() || rawCite.isNotBlank()) {
                        val fallbackParsed = if (title.isBlank() && rawCite.isNotBlank()) {
                            com.example.data.model.LaporanPenelitianHelper.parseCitationLine(rawCite)
                        } else null
                        add(
                            TemplateExtractedReference(
                                authors = authors.ifBlank { fallbackParsed?.authors.orEmpty() },
                                year = r.optString("year").trim().ifBlank { fallbackParsed?.year.orEmpty() },
                                title = title.ifBlank { fallbackParsed?.title ?: rawCite },
                                journalName = r.optString("journalName").trim().ifBlank { fallbackParsed?.journalName.orEmpty() },
                                volume = r.optString("volume").trim(),
                                issue = r.optString("issue").trim(),
                                pages = r.optString("pages").trim(),
                                publisherCity = r.optString("publisherCity").trim(),
                                doi = r.optString("doi").trim().ifBlank { fallbackParsed?.doi.orEmpty() },
                                rawCitation = rawCite
                            )
                        )
                    }
                }
            }

            val rawTitle = obj.optString("docTitle").trim().ifBlank {
                articleBundle?.displayName?.substringBeforeLast('.')?.replace('_', ' ')
                    ?: "Dokumen Hasil Template"
            }

            if (isLaporanTarget) {
                val normalized = com.example.data.model.LaporanPenelitianHelper.normalizeMappedPayload(
                    rawTitle = rawTitle,
                    rawSections = rawSections.map {
                        com.example.data.model.LaporanPenelitianHelper.RawSectionInput(
                            chapterGroup = it.chapterGroup,
                            sectionTitle = it.sectionTitle,
                            content = it.content
                        )
                    },
                    rawAuthorName = obj.optString("authorName").trim(),
                    rawAuthorId = obj.optString("authorIdNumber").trim(),
                    rawCoAuthors = obj.optString("coAuthors").trim(),
                    rawLecturerName = obj.optString("lecturerName").trim(),
                    rawFaculty = obj.optString("faculty").trim(),
                    rawStudyProgram = obj.optString("studyProgram").trim(),
                    rawCampusName = obj.optString("campusName").trim(),
                    rawYear = obj.optString("year").trim(),
                    rawDuration = obj.optString("researchDuration").trim(),
                    rawCost = obj.optString("researchCost").trim(),
                    rawReferences = rawRefs.map {
                        com.example.data.model.LaporanPenelitianHelper.ParsedReferenceDraft(
                            authors = it.authors,
                            year = it.year,
                            title = it.title,
                            journalName = it.journalName,
                            volume = it.volume,
                            issue = it.issue,
                            pages = it.pages,
                            publisherCity = it.publisherCity,
                            doi = it.doi,
                            rawCitation = it.rawCitation
                        )
                    },
                    articleFallbackText = combinedArticleText
                )
                return Result.success(
                    TemplateCopyResult(
                        docTitle = normalized.docTitle,
                        docType = com.example.data.model.DocumentType.SKRIPSI.name,
                        campusTemplateId = com.example.data.model.LaporanPenelitianHelper.TEMPLATE_ID,
                        templateSummary = obj.optString("templateSummary").trim()
                            .ifBlank { "Menyesuaikan struktur baku Template Laporan Penelitian (STIS / LP2M): Cover Tim Peneliti, Pengesahan, Kata Pengantar, Daftar Isi, Abstrak/Abstract, BAB I–VI, Daftar Pustaka APA 7, & Lampiran." },
                        authorName = normalized.authorName,
                        authorIdNumber = normalized.authorIdNumber,
                        coAuthors = normalized.coAuthors,
                        authorEmail = obj.optString("authorEmail").trim(),
                        lecturerName = normalized.lecturerName,
                        faculty = normalized.faculty,
                        studyProgram = normalized.studyProgram,
                        campusName = normalized.campusName,
                        year = normalized.year,
                        researchDuration = normalized.researchDuration,
                        researchCost = normalized.researchCost,
                        fontName = resolvedFontName,
                        fontSizePt = resolvedFontSize,
                        lineSpacing = resolvedLineSpacing,
                        marginTopCm = resolvedMarginTop,
                        marginLeftCm = resolvedMarginLeft,
                        marginRightCm = resolvedMarginRight,
                        marginBottomCm = resolvedMarginBottom,
                        journalColumns = 1L,
                        sections = normalized.sections.map {
                            TemplateMappedSection(
                                chapterGroup = it.chapterGroup,
                                sectionTitle = it.sectionTitle,
                                content = it.content
                            )
                        },
                        references = normalized.references.map {
                            TemplateExtractedReference(
                                authors = it.authors,
                                year = it.year,
                                title = it.title,
                                journalName = it.journalName,
                                volume = it.volume,
                                issue = it.issue,
                                pages = it.pages,
                                publisherCity = it.publisherCity,
                                doi = it.doi,
                                rawCitation = it.rawCitation
                            )
                        },
                        notes = obj.optString("notes").trim()
                    )
                )
            }

            val rawType = obj.optString("docType").uppercase()
            val safeDocType = when {
                rawType.contains("JURNAL") -> "JURNAL"
                rawType.contains("SKRIPSI") -> "SKRIPSI"
                libraryTemplate?.parsedCategory?.name?.contains("JURNAL") == true -> "JURNAL"
                libraryTemplate?.parsedCategory?.name?.contains("SKRIPSI") == true -> "SKRIPSI"
                else -> "MAKALAH"
            }

            Result.success(
                TemplateCopyResult(
                    docTitle = rawTitle,
                    docType = safeDocType,
                    campusTemplateId = targetTemplateId,
                    templateSummary = obj.optString("templateSummary").trim()
                        .ifBlank { "Menyesuaikan struktur ${templateBundle?.displayName ?: libraryTemplate?.name.orEmpty()}" },
                    authorName = obj.optString("authorName").trim(),
                    authorIdNumber = obj.optString("authorIdNumber").trim(),
                    coAuthors = obj.optString("coAuthors").trim(),
                    authorEmail = obj.optString("authorEmail").trim(),
                    lecturerName = obj.optString("lecturerName").trim(),
                    faculty = obj.optString("faculty").trim(),
                    studyProgram = obj.optString("studyProgram").trim(),
                    campusName = obj.optString("campusName").trim(),
                    year = obj.optString("year").trim(),
                    researchDuration = obj.optString("researchDuration").trim(),
                    researchCost = obj.optString("researchCost").trim(),
                    fontName = resolvedFontName,
                    fontSizePt = resolvedFontSize,
                    lineSpacing = resolvedLineSpacing,
                    marginTopCm = resolvedMarginTop,
                    marginLeftCm = resolvedMarginLeft,
                    marginRightCm = resolvedMarginRight,
                    marginBottomCm = resolvedMarginBottom,
                    journalColumns = resolvedColumns,
                    sections = rawSections,
                    references = rawRefs,
                    notes = obj.optString("notes").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_CHAT_TAG, "mapArticleIntoTemplate failed", e)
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
