package com.example.ui

import com.example.data.network.AcademicSearchResult

enum class ElicitStage {
    IDLE,
    SEARCHING_REFS,
    REVIEW_REFS,
    CREATING_DOC,
    SAVING_REFS,
    WRITING_SECTIONS,
    DONE,
    ERROR
}

data class ElicitPipelineState(
    val stage: ElicitStage = ElicitStage.IDLE,
    val statusText: String = "",
    val keywordsUsed: String = "",
    val foundResults: List<AcademicSearchResult> = emptyList(),
    val selectedKeys: Set<String> = emptySet(),
    val createdDocId: String = "",
    val currentSectionIndex: Int = 0,
    val totalSections: Int = 0,
    val currentSectionTitle: String = "",
    val streamingSnippet: String = "",
    val completedSectionsCount: Int = 0,
    val failedSections: List<String> = emptyList(),
    val errorMessage: String? = null
) {
    val isRunning: Boolean
        get() = stage == ElicitStage.SEARCHING_REFS ||
            stage == ElicitStage.CREATING_DOC ||
            stage == ElicitStage.SAVING_REFS ||
            stage == ElicitStage.WRITING_SECTIONS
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
        "the", "of", "in", "on", "to", "for", "and", "or", "with", "using", "study", "analysis"
    )
    val cleaned = title
        .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
        .split(Regex("\\s+"))
        .map { it.trim() }
        .filter { it.length >= 3 && it.lowercase() !in stopWords }
        .distinctBy { it.lowercase() }
        .take(5)
    return if (cleaned.isNotEmpty()) cleaned.joinToString(" ") else title.trim()
}
