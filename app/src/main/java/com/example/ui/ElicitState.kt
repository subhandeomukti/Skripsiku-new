package com.example.ui

import com.example.data.ai.EvidenceMatrixRow
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.IazMakalahHelper
import com.example.data.model.MakalahQualityReport
import com.example.data.model.ReferenceItem
import com.example.data.network.AcademicSearchResult
import com.example.data.network.AcademicSourceFilter
import com.example.data.network.CitationFormatter

enum class ElicitStage {
    IDLE,
    THINKING,
    SEARCHING_REFS,
    REVIEW_REFS,
    CREATING_DOC,
    SAVING_REFS,
    EXTRACTING_MATRIX,
    WRITING_SECTIONS,
    REFINING,
    DONE,
    ERROR
}

enum class ElicitStepStatus {
    PENDING,
    ACTIVE,
    DONE,
    ERROR
}

data class ElicitAgentStep(
    val id: String,
    val title: String,
    val detail: String = "",
    val status: ElicitStepStatus = ElicitStepStatus.PENDING
)

data class ElicitSearchBatch(
    val query: String,
    val filter: AcademicSourceFilter,
    val label: String,
    val foundCount: Int = 0,
    val done: Boolean = false
)

enum class ElicitMessageRole {
    USER,
    ASSISTANT
}

data class ElicitChatMessage(
    val id: String,
    val role: ElicitMessageRole,
    val text: String,
    val isReportCard: Boolean = false,
    val reportTitle: String = "",
    val reportDocType: DocumentType = DocumentType.MAKALAH,
    val reportRefCount: Int = 0,
    val reportWordCount: Long = 0L,
    val reportSnippet: String = ""
)

data class ElicitParsedPrompt(
    val rawPrompt: String,
    val cleanTitle: String,
    val detectedDocType: DocumentType
)

data class ElicitPipelineState(
    val stage: ElicitStage = ElicitStage.IDLE,
    val rawPrompt: String = "",
    val cleanTitle: String = "",
    val docType: DocumentType = DocumentType.MAKALAH,
    val journalTemplateId: String = IazMakalahHelper.TEMPLATE_ID,
    val citationStyle: CitationStyle = CitationStyle.APA7,
    val statusText: String = "",
    val keywordsUsed: String = "",
    val searchBatches: List<ElicitSearchBatch> = emptyList(),
    val completedSearches: Int = 0,
    val totalSearches: Int = 0,
    val totalScreenedCount: Int = 0,
    val foundResults: List<AcademicSearchResult> = emptyList(),
    val selectedKeys: Set<String> = emptySet(),
    val savedReferences: List<ReferenceItem> = emptyList(),
    val evidenceMatrix: List<EvidenceMatrixRow> = emptyList(),
    val sourceMetaByKey: Map<String, AcademicSearchResult> = emptyMap(),
    val reportSections: List<DocumentSection> = emptyList(),
    val makalahQualityReport: MakalahQualityReport? = null,
    val agentSteps: List<ElicitAgentStep> = emptyList(),
    val messages: List<ElicitChatMessage> = emptyList(),
    val createdDocId: String = "",
    val currentSectionIndex: Int = 0,
    val totalSections: Int = 0,
    val currentSectionTitle: String = "",
    val streamingSnippet: String = "",
    val completedSectionsCount: Int = 0,
    val failedSections: List<String> = emptyList(),
    val showReportViewer: Boolean = false,
    val errorMessage: String? = null
) {
    val isRunning: Boolean
        get() = stage == ElicitStage.THINKING ||
            stage == ElicitStage.SEARCHING_REFS ||
            stage == ElicitStage.CREATING_DOC ||
            stage == ElicitStage.SAVING_REFS ||
            stage == ElicitStage.EXTRACTING_MATRIX ||
            stage == ElicitStage.WRITING_SECTIONS ||
            stage == ElicitStage.REFINING

    val totalReportWords: Long
        get() = reportSections.sumOf { sec ->
            sec.content.trim().split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
        }
}

fun elicitResultKey(item: AcademicSearchResult): String =
    item.doi.trim().lowercase().ifBlank { item.title.trim().lowercase() }

fun extractAcademicKeywords(title: String): String {
    val stopWords = setOf(
        "pengaruh", "analisis", "hubungan", "peranan", "peran", "studi", "kasus",
        "terhadap", "pada", "di", "ke", "dari", "dan", "atau", "yang", "dalam",
        "untuk", "dengan", "sebagai", "tentang", "melalui", "berbasis", "menuju",
        "menurut", "antara", "serta", "oleh", "adalah", "yaitu", "era", "suatu",
        "tinjauan", "kajian", "evaluasi", "penerapan", "implementasi", "efektivitas",
        "faktor", "faktornya", "dampak", "upaya", "strategi", "model", "pendekatan",
        "buatkan", "buat", "tolong", "saya", "makalah", "jurnal", "artikel", "laporan", "penelitian", "berjudul", "judul",
        "the", "of", "in", "on", "to", "for", "and", "or", "with", "using", "study", "analysis"
    )
    val cleaned = title
        .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        .split(Regex("\\s+"))
        .map { it.trim() }
        .filter { it.length >= 2 && it.lowercase() !in stopWords }
        .distinctBy { it.lowercase() }
        .take(5)
    return if (cleaned.isNotEmpty()) cleaned.joinToString(" ") else title.trim()
}

fun parseElicitPrompt(rawInput: String, fallbackDocType: DocumentType): ElicitParsedPrompt {
    val trimmed = rawInput.replace(Regex("\\s+"), " ").trim()
    val lower = trimmed.lowercase()
    val detectedType = when {
        lower.contains("laporan penelitian") || lower.contains("laporan lp2m") -> DocumentType.SKRIPSI
        lower.contains("jurnal") || lower.contains("artikel") -> DocumentType.JURNAL
        lower.contains("makalah") || lower.contains("paper") -> DocumentType.MAKALAH
        else -> fallbackDocType
    }

    var titlePart = trimmed
    val prefixPatterns = listOf(
        Regex("(?i)^(?:tolong\\s+|coba\\s+|bisa\\s+)?(?:buatkan|buatin|buat|susunkan|susun|tuliskan|tulis)(?:\\s+saya|\\s+aku)?(?:\\s+sebuah)?(?:\\s+laporan\\s+penelitian|\\s+laporan|\\s+makalah|\\s+artikel\\s+jurnal|\\s+jurnal|\\s+artikel|\\s+paper|\\s+karya\\s+ilmiah)?(?:\\s+yang)?(?:\\s+berjudul|\\s+judulnya|\\s+judul|\\s+tentang|\\s+mengenai|\\s+topik)?[:\\s]+"),
        Regex("(?i)^(?:laporan\\s+penelitian|laporan|makalah|artikel\\s+jurnal|jurnal|artikel)(?:\\s+yang)?(?:\\s+berjudul|\\s+tentang|\\s+mengenai)?[:\\s]+")
    )
    for (pattern in prefixPatterns) {
        val replaced = titlePart.replaceFirst(pattern, "").trim()
        if (replaced.length >= 5) {
            titlePart = replaced
            break
        }
    }
    titlePart = titlePart
        .trim('"', '\'', '“', '”', '.', ',', ':', ';', '!', '?')
        .replace(Regex("\\s+"), " ")
        .trim()

    if (titlePart.length < 4) titlePart = trimmed

    val acronyms = setOf("ai", "it", "ti", "sd", "smp", "sma", "smk", "umkm", "iot", "sdm", "bumn", "pdf", "covid", "eyd", "ui", "ux", "vr", "ar", "nft", "bps", "who")
    val smallWords = setOf("di", "ke", "dari", "dan", "atau", "yang", "pada", "dalam", "untuk", "dengan", "terhadap", "tentang", "sebagai", "oleh", "serta")
    val titled = titlePart.split(" ").mapIndexed { index, rawWord ->
        val w = rawWord.lowercase()
        when {
            w in acronyms -> w.uppercase()
            index > 0 && w in smallWords -> w
            else -> rawWord.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }.joinToString(" ")

    return ElicitParsedPrompt(
        rawPrompt = trimmed,
        cleanTitle = titled,
        detectedDocType = detectedType
    )
}

fun buildElicitSearchBatches(
    cleanTitle: String,
    primaryFilter: AcademicSourceFilter,
    expandedQueries: Map<String, String> = emptyMap()
): List<ElicitSearchBatch> {
    val keywords = extractAcademicKeywords(cleanTitle).ifBlank { cleanTitle }
    val coreTerms = keywords.split(" ").take(3).joinToString(" ")
    val lowerTitle = cleanTitle.lowercase()
    val hasAiTerm = lowerTitle.contains("ai") || lowerTitle.contains("kecerdasan buatan") || lowerTitle.contains("artificial intelligence")

    val primaryEn = expandedQueries["primaryEnglish"]?.takeIf { it.isNotBlank() } ?: cleanTitle
    val impactEn = expandedQueries["impactEnglish"]?.takeIf { it.isNotBlank() }
        ?: if (hasAiTerm) "$coreTerms artificial intelligence students" else "$coreTerms impact effect"
    val riskEn = expandedQueries["riskEnglish"]?.takeIf { it.isNotBlank() }
        ?: if (hasAiTerm) "artificial intelligence higher education challenges risks ethics" else "$coreTerms challenge risk"
    val idQuery = expandedQueries["indonesianQuery"]?.takeIf { it.isNotBlank() }
        ?: if (hasAiTerm) "kecerdasan buatan mahasiswa pendidikan" else "$coreTerms Indonesia"

    val batches = mutableListOf<ElicitSearchBatch>()
    batches += ElicitSearchBatch(
        query = primaryEn,
        filter = primaryFilter,
        label = "Topik utama (Global)"
    )
    batches += ElicitSearchBatch(
        query = impactEn,
        filter = if (primaryFilter == AcademicSourceFilter.SINTA) AcademicSourceFilter.SINTA else AcademicSourceFilter.SEMANTIC_SCHOLAR,
        label = "Dampak & bukti (S2)"
    )
    batches += ElicitSearchBatch(
        query = riskEn,
        filter = AcademicSourceFilter.CROSSREF,
        label = "Risiko & tantangan"
    )
    batches += ElicitSearchBatch(
        query = idQuery,
        filter = AcademicSourceFilter.SINTA,
        label = "Konteks Indonesia"
    )
    batches += ElicitSearchBatch(
        query = keywords,
        filter = AcademicSourceFilter.ALL,
        label = "Sintesis kata kunci"
    )
    return batches.distinctBy { "${it.query.lowercase()}_${it.filter.name}" }
}

fun referenceSourceKey(ref: ReferenceItem): String =
    ref.doi.trim().lowercase().ifBlank { ref.title.trim().lowercase() }

fun hasFullAbstractMetadata(ref: ReferenceItem): Boolean =
    ref.directQuote.isNotBlank() &&
        !ref.directQuote.contains("belum tersedia", ignoreCase = true) &&
        ref.directQuote.length >= 30

fun formatShortCitationChip(ref: ReferenceItem, style: CitationStyle, index: Int): String {
    if (style == CitationStyle.IEEE) return "$index"
    val authorsList = CitationFormatter.splitAuthorNames(ref.authors)
    val firstSurname = CitationFormatter.extractFirstAuthorSurname(ref.authors)
    val year = ref.year.ifBlank { "t.t." }
    return when {
        authorsList.size >= 3 -> "$firstSurname dkk. $year"
        authorsList.size == 2 -> {
            val secondSurname = CitationFormatter.extractFirstAuthorSurname(authorsList[1])
            if (secondSurname.isNotBlank() && secondSurname != "Anonim") "$firstSurname & $secondSurname $year" else "$firstSurname dkk. $year"
        }
        else -> "$firstSurname $year"
    }
}

fun matchReferenceForCitation(token: String, refs: List<ReferenceItem>): ReferenceItem? {
    val clean = token.trim().trim('(', ')', '[', ']')
    val asNum = clean.toIntOrNull()
    if (asNum != null && asNum in 1..refs.size) {
        return refs[asNum - 1]
    }
    val lower = clean.lowercase()
    val yearMatch = Regex("(19|20)\\d{2}").find(lower)?.value.orEmpty()
    return refs.firstOrNull { ref ->
        val surname = CitationFormatter.extractFirstAuthorSurname(ref.authors).lowercase()
        surname.length >= 2 && lower.contains(surname) && (yearMatch.isBlank() || ref.year == yearMatch)
    } ?: refs.firstOrNull { ref ->
        val surname = CitationFormatter.extractFirstAuthorSurname(ref.authors).lowercase()
        surname.length >= 2 && lower.contains(surname)
    }
}
