package com.aistudio.skripsiku.admin.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.skripsiku.admin.data.AdminAcademicRef
import com.aistudio.skripsiku.admin.data.AdminAcademicSearchRepository
import com.aistudio.skripsiku.admin.data.AdminArticleLength
import com.aistudio.skripsiku.admin.data.AdminArticleStyle
import com.aistudio.skripsiku.admin.data.AdminCitationFormatter
import com.aistudio.skripsiku.admin.data.AdminDeoArticleException
import com.aistudio.skripsiku.admin.data.AdminDeoArticleRepository
import com.aistudio.skripsiku.admin.data.AdminSourceFilter
import com.aistudio.skripsiku.admin.data.ArticleStreamEvent
import com.aistudio.skripsiku.admin.export.AdminArticleExporter
import com.aistudio.skripsiku.admin.export.ExportedArticleFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminArticleUiState(
    val topic: String = "",
    val refSearchQuery: String = "",
    val extraInstruction: String = "",
    val style: AdminArticleStyle = AdminArticleStyle.JURNAL,
    val length: AdminArticleLength = AdminArticleLength.MEDIUM,
    val sourceFilter: AdminSourceFilter = AdminSourceFilter.ALL,
    val references: List<AdminAcademicRef> = emptyList(),
    val selectedRefIds: Set<String> = emptySet(),
    val isSearchingRefs: Boolean = false,
    val isGenerating: Boolean = false,
    val isExporting: Boolean = false,
    val statusLabel: String = "",
    val generatedArticle: String = "",
    val usedReferences: List<AdminAcademicRef> = emptyList(),
    val errorMessage: String? = null,
    val isPartialResult: Boolean = false,
    val isAppCheckError: Boolean = false,
    val infoMessage: String? = null,
    val lastExportedFile: ExportedArticleFile? = null
) {
    val selectedReferences: List<AdminAcademicRef>
        get() = references.filter { it.id in selectedRefIds }

    val wordCount: Int
        get() = generatedArticle
            .trim()
            .split(Regex("\\s+"))
            .count { it.isNotBlank() }
}

class AdminArticleViewModel(
    private val searchRepo: AdminAcademicSearchRepository = AdminAcademicSearchRepository(),
    private val articleRepo: AdminDeoArticleRepository = AdminDeoArticleRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminArticleUiState())
    val uiState: StateFlow<AdminArticleUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun onTopicChange(value: String) {
        _uiState.update { it.copy(topic = value.take(240), errorMessage = null, isAppCheckError = false) }
    }

    fun onRefQueryChange(value: String) {
        _uiState.update { it.copy(refSearchQuery = value.take(180)) }
    }

    fun onExtraInstructionChange(value: String) {
        _uiState.update { it.copy(extraInstruction = value.take(400)) }
    }

    fun onStyleChange(style: AdminArticleStyle) {
        _uiState.update { it.copy(style = style) }
    }

    fun onLengthChange(length: AdminArticleLength) {
        _uiState.update { it.copy(length = length) }
    }

    fun onSourceFilterChange(filter: AdminSourceFilter) {
        _uiState.update { it.copy(sourceFilter = filter) }
    }

    fun toggleReference(refId: String) {
        _uiState.update { state ->
            val next = if (refId in state.selectedRefIds) {
                state.selectedRefIds - refId
            } else {
                state.selectedRefIds + refId
            }
            state.copy(selectedRefIds = next)
        }
    }

    fun selectAllTopReferences(limit: Int = 6) {
        _uiState.update { state ->
            state.copy(selectedRefIds = state.references.take(limit).map { it.id }.toSet())
        }
    }

    fun clearSelectedReferences() {
        _uiState.update { it.copy(selectedRefIds = emptySet()) }
    }

    fun consumeInfo() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    fun showInfo(message: String) {
        _uiState.update { it.copy(infoMessage = message) }
    }

    fun stopActiveTask() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            it.copy(
                isSearchingRefs = false,
                isGenerating = false,
                statusLabel = "",
                isPartialResult = it.generatedArticle.isNotBlank(),
                infoMessage = "Proses dihentikan."
            )
        }
    }

    fun searchReferences() {
        val snapshot = _uiState.value
        val baseQuery = snapshot.refSearchQuery.ifBlank { snapshot.topic }.trim()
        if (baseQuery.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Masukkan topik atau kata kunci pencarian referensi terlebih dahulu.") }
            return
        }
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSearchingRefs = true,
                    statusLabel = "Mencari referensi SINTA/Garuda, OpenAlex, Semantic Scholar & Crossref...",
                    errorMessage = null,
                    isPartialResult = false,
                    isAppCheckError = false
                )
            }
            try {
                val expanded = if (snapshot.refSearchQuery.isBlank() && baseQuery.split(" ").size >= 4) {
                    articleRepo.expandQueries(baseQuery)
                } else {
                    null
                }
                val mainQ = expanded?.primaryEnglish?.ifBlank { baseQuery } ?: baseQuery
                val idQ = expanded?.indonesianQuery?.ifBlank { baseQuery } ?: baseQuery
                val found = searchRepo.search(
                    query = mainQ,
                    filter = snapshot.sourceFilter,
                    indonesianQuery = idQ
                )
                val autoPicked = found.take(6).map { it.id }.toSet()
                _uiState.update {
                    it.copy(
                        references = found,
                        selectedRefIds = if (found.isNotEmpty()) autoPicked else emptySet(),
                        isSearchingRefs = false,
                        statusLabel = "",
                        infoMessage = if (found.isNotEmpty()) {
                            "Ditemukan ${found.size} referensi ilmiah (${autoPicked.size} dipilih otomatis)."
                        } else {
                            "Belum ada referensi ditemukan. Coba kata kunci yang lebih umum."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSearchingRefs = false,
                        statusLabel = "",
                        errorMessage = e.localizedMessage ?: "Gagal mencari referensi akademik."
                    )
                }
            }
        }
    }

    fun generateArticle() {
        runGeneration(resumeExisting = false)
    }

    fun continueArticle() {
        if (_uiState.value.generatedArticle.isBlank()) {
            runGeneration(resumeExisting = false)
        } else {
            runGeneration(resumeExisting = true)
        }
    }

    private fun runGeneration(resumeExisting: Boolean) {
        val snapshot = _uiState.value
        val topic = snapshot.topic.trim()
        if (topic.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Isi judul atau topik artikel terlebih dahulu.") }
            return
        }
        val startingText = if (resumeExisting) snapshot.generatedArticle.trimEnd() else ""
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGenerating = true,
                    generatedArticle = startingText,
                    errorMessage = null,
                    isPartialResult = false,
                    isAppCheckError = false,
                    lastExportedFile = if (resumeExisting) it.lastExportedFile else null,
                    statusLabel = if (resumeExisting) "Menyambung sisa artikel..." else "Menyiapkan referensi ilmiah..."
                )
            }
            try {
                var refsToUse = if (resumeExisting) {
                    snapshot.usedReferences.ifEmpty { snapshot.selectedReferences }
                } else {
                    snapshot.selectedReferences
                }
                if (!resumeExisting && refsToUse.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isSearchingRefs = true,
                            statusLabel = "Mencari referensi SINTA & jurnal internasional..."
                        )
                    }
                    val expanded = articleRepo.expandQueries(topic)
                    val found = searchRepo.search(
                        query = expanded.primaryEnglish.ifBlank { topic },
                        filter = snapshot.sourceFilter,
                        indonesianQuery = expanded.indonesianQuery.ifBlank { topic }
                    )
                    val picked = found.take(6)
                    refsToUse = picked
                    _uiState.update {
                        it.copy(
                            references = found,
                            selectedRefIds = picked.map { r -> r.id }.toSet(),
                            isSearchingRefs = false
                        )
                    }
                }

                _uiState.update {
                    it.copy(
                        usedReferences = refsToUse,
                        statusLabel = if (resumeExisting) {
                            "Deo AI melanjutkan artikel dari ${refsToUse.size} referensi..."
                        } else if (refsToUse.isNotEmpty()) {
                            "Deo AI menulis artikel dari ${refsToUse.size} referensi terverifikasi..."
                        } else {
                            "Deo AI menulis kerangka artikel (tanpa sitasi fiktif)..."
                        }
                    )
                }

                val buffer = StringBuilder(startingText)
                if (resumeExisting && buffer.isNotEmpty() && !buffer.endsWith("\n")) {
                    buffer.append("\n\n")
                }
                var partialNote: String? = null

                articleRepo.streamArticle(
                    topic = topic,
                    style = snapshot.style,
                    length = snapshot.length,
                    extraInstruction = snapshot.extraInstruction.trim(),
                    references = refsToUse,
                    existingPrefix = if (resumeExisting) startingText else ""
                ).collect { event ->
                    when (event) {
                        is ArticleStreamEvent.Delta -> {
                            buffer.append(event.text)
                            _uiState.update {
                                it.copy(
                                    generatedArticle = buffer.toString(),
                                    statusLabel = "Menulis artikel secara langsung...",
                                    errorMessage = null,
                                    isPartialResult = false
                                )
                            }
                        }
                        is ArticleStreamEvent.Status -> {
                            _uiState.update { it.copy(statusLabel = event.label) }
                        }
                        is ArticleStreamEvent.PartialStop -> {
                            partialNote = event.message
                        }
                    }
                }

                _uiState.update {
                    if (partialNote != null) {
                        it.copy(
                            isGenerating = false,
                            statusLabel = "",
                            errorMessage = partialNote,
                            isPartialResult = true,
                            infoMessage = "Sebagian artikel tersimpan (${it.wordCount} kata)."
                        )
                    } else {
                        it.copy(
                            isGenerating = false,
                            statusLabel = "",
                            errorMessage = null,
                            isPartialResult = false,
                            infoMessage = "Artikel selesai disusun (${it.wordCount} kata)."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AdminDeoArticleException) {
                _uiState.update {
                    val hasText = it.generatedArticle.isNotBlank()
                    it.copy(
                        isSearchingRefs = false,
                        isGenerating = false,
                        statusLabel = "",
                        errorMessage = e.message,
                        isPartialResult = hasText && !e.isAppCheckError,
                        isAppCheckError = e.isAppCheckError
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    val hasText = it.generatedArticle.isNotBlank()
                    it.copy(
                        isSearchingRefs = false,
                        isGenerating = false,
                        statusLabel = "",
                        errorMessage = e.localizedMessage ?: "Gagal menyusun artikel.",
                        isPartialResult = hasText
                    )
                }
            }
        }
    }

    fun exportArticlePdf(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.generatedArticle.isBlank() || snapshot.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = AdminArticleExporter.exportPdf(
                context = context,
                topic = snapshot.topic.ifBlank { "Artikel Deo AI" },
                markdownBody = snapshot.generatedArticle,
                bibliography = formatSelectedBibliography(),
                styleLabel = snapshot.style.label,
                refCount = snapshot.usedReferences.size
            )
            result.fold(
                onSuccess = { exported ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = exported,
                            infoMessage = "PDF tersimpan di ${exported.displayLocation}"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            infoMessage = "Gagal menyimpan PDF: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
                        )
                    }
                }
            )
        }
    }

    fun exportArticleDocx(context: Context) {
        val snapshot = _uiState.value
        if (snapshot.generatedArticle.isBlank() || snapshot.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = AdminArticleExporter.exportDocx(
                context = context,
                topic = snapshot.topic.ifBlank { "Artikel Deo AI" },
                markdownBody = snapshot.generatedArticle,
                bibliography = formatSelectedBibliography(),
                styleLabel = snapshot.style.label,
                refCount = snapshot.usedReferences.size
            )
            result.fold(
                onSuccess = { exported ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            lastExportedFile = exported,
                            infoMessage = "Word tersimpan di ${exported.displayLocation}"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            infoMessage = "Gagal menyimpan Word: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}"
                        )
                    }
                }
            )
        }
    }

    fun formatSelectedBibliography(): String {
        val refs = _uiState.value.usedReferences.ifEmpty { _uiState.value.selectedReferences }
        return refs.sortedBy { it.authors.lowercase() }
            .joinToString("\n\n") { AdminCitationFormatter.formatBibliographyApa7(it) }
    }
}
