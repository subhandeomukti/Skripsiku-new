package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ExtractedCoverMetadata
import com.example.data.ai.GeminiAcademicRepository
import com.example.data.ai.LayeredDiagramSpec
import com.example.data.firebase.SkripsiRepository
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramItem
import com.example.data.model.DiagramType
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.ReferenceItem
import com.example.data.model.UserProfile
import com.example.data.network.AcademicSearchRepository
import com.example.data.network.AcademicSearchResult
import com.example.data.network.AcademicSourceFilter
import com.example.export.AcademicTextFormatter
import com.example.export.DocxExporter
import com.example.export.FileImportHelper
import com.example.export.HtmlShareExporter
import com.example.export.ImportedTemplateResult
import com.example.export.PdfExporter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val statusLabel: String) : AiTaskState
    data class Streaming(val statusLabel: String, val text: String) : AiTaskState
    data class Success(val text: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SkripsiViewModel(
    private val repository: SkripsiRepository,
    private val aiRepository: GeminiAcademicRepository,
    private val searchRepository: AcademicSearchRepository,
    val currentUserId: String
) : ViewModel() {

    private val _selectedDocId = MutableStateFlow<String?>(null)
    val selectedDocId: StateFlow<String?> = _selectedDocId.asStateFlow()

    private val _selectedSectionId = MutableStateFlow<String?>(null)
    val selectedSectionId: StateFlow<String?> = _selectedSectionId.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError(err, "Gagal memuat profil.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val documentsState: StateFlow<UiState<List<AcademicDocument>>> = repository.observeDocuments(currentUserId)
        .map<List<AcademicDocument>, UiState<List<AcademicDocument>>> { docs ->
            if (_selectedDocId.value == null && docs.isNotEmpty()) {
                _selectedDocId.value = docs.first().id
            }
            UiState.Success(docs)
        }
        .catch { err -> emit(unwrapFirestoreError(err, "Gagal memuat daftar naskah.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val sectionsState: StateFlow<List<DocumentSection>> = _selectedDocId
        .flatMapLatest { docId ->
            if (docId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSections(currentUserId, docId)
                .catch { err ->
                    unwrapFirestoreError<List<DocumentSection>>(err, "Gagal memuat bab.")
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val referencesState: StateFlow<List<ReferenceItem>> = _selectedDocId
        .flatMapLatest { docId ->
            if (docId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeReferences(currentUserId, docId)
                .catch { err ->
                    unwrapFirestoreError<List<ReferenceItem>>(err, "Gagal memuat pustaka.")
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val diagramsState: StateFlow<List<DiagramItem>> = _selectedDocId
        .flatMapLatest { docId ->
            if (docId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDiagrams(currentUserId, docId)
                .catch { err ->
                    unwrapFirestoreError<List<DiagramItem>>(err, "Gagal memuat diagram.")
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Search & Research
    private val _searchResults = MutableStateFlow<List<AcademicSearchResult>>(emptyList())
    val searchResults: StateFlow<List<AcademicSearchResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    // AI Tasks
    private val _draftAiState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val draftAiState: StateFlow<AiTaskState> = _draftAiState.asStateFlow()

    private val _paraphraseState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val paraphraseState: StateFlow<AiTaskState> = _paraphraseState.asStateFlow()

    private val _auditState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val auditState: StateFlow<AiTaskState> = _auditState.asStateFlow()

    private val _diagramSpec = MutableStateFlow<LayeredDiagramSpec?>(null)
    val diagramSpec: StateFlow<LayeredDiagramSpec?> = _diagramSpec.asStateFlow()

    private val _isGeneratingDiagram = MutableStateFlow(false)
    val isGeneratingDiagram: StateFlow<Boolean> = _isGeneratingDiagram.asStateFlow()

    // Cover & Template Import
    private val _isExtractingCover = MutableStateFlow(false)
    val isExtractingCover: StateFlow<Boolean> = _isExtractingCover.asStateFlow()

    // PDF Preview & Export
    private val _pdfPreviewPages = MutableStateFlow<List<Bitmap>>(emptyList())
    val pdfPreviewPages: StateFlow<List<Bitmap>> = _pdfPreviewPages.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            repository.ensureProfileInitialized(
                displayName = user?.displayName ?: "Mahasiswa",
                email = user?.email ?: ""
            )
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun selectDocument(docId: String) {
        _selectedDocId.value = docId
        _selectedSectionId.value = null
        _pdfPreviewPages.value = emptyList()
    }

    fun selectSection(sectionId: String) {
        _selectedSectionId.value = sectionId
    }

    fun updateProfile(name: String, university: String, prodi: String, nim: String, goal: Long) {
        viewModelScope.launch {
            val res = repository.updateProfile(name, university, prodi, nim, goal)
            _bannerMessage.value = if (res.isSuccess) "Profil akademik disimpan." else "Gagal menyimpan profil."
        }
    }

    fun createNewDocument(doc: AcademicDocument, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.createDocumentWithSections(doc)
            res.onSuccess { newId ->
                _selectedDocId.value = newId
                _bannerMessage.value = "${doc.parsedDocType.label} berhasil dibuat."
                onCreated(newId)
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Gagal membuat dokumen."
            }
        }
    }

    fun updateDocumentMetadata(doc: AcademicDocument) {
        viewModelScope.launch {
            val res = repository.updateDocumentMetadata(doc)
            _bannerMessage.value = if (res.isSuccess) "Metadata & tata letak diperbarui." else "Gagal memperbarui metadata."
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            val res = repository.deleteDocument(docId)
            if (res.isSuccess && _selectedDocId.value == docId) {
                _selectedDocId.value = null
            }
            _bannerMessage.value = if (res.isSuccess) "Naskah dihapus." else "Gagal menghapus naskah."
        }
    }

    fun saveSection(docId: String, sectionId: String, content: String, completed: Boolean) {
        viewModelScope.launch {
            val cleaned = content.replace("**", "").replace("###", "")
            val res = repository.saveSectionContent(
                docId = docId,
                sectionId = sectionId,
                content = cleaned,
                completed = completed,
                allSections = sectionsState.value
            )
            _bannerMessage.value = if (res.isSuccess) "Bab tersimpan ke cloud." else "Gagal menyimpan bab."
        }
    }

    fun searchAcademicPapers(query: String, filter: AcademicSourceFilter) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _isSearching.value = true
            _searchError.value = null
            val res = searchRepository.searchPapers(query, filter)
            _isSearching.value = false
            res.onSuccess { list ->
                _searchResults.value = list
                if (list.isEmpty()) {
                    _searchError.value = "Tidak ditemukan artikel ber-DOI untuk kata kunci tersebut."
                }
            }.onFailure { err ->
                _searchError.value = err.localizedMessage ?: "Pencarian gagal. Periksa koneksi internet."
            }
        }
    }

    fun saveSearchResultToDoc(docId: String, item: AcademicSearchResult) {
        viewModelScope.launch {
            val ref = ReferenceItem(
                docId = docId,
                title = item.title,
                authors = item.authors,
                year = item.year,
                journalName = item.journalName,
                publisherCity = item.publisherCity,
                volume = item.volume,
                issue = item.issue,
                pages = item.pages,
                doi = item.doi,
                doiVerified = item.doiVerified,
                sourceDb = item.sourceDb,
                directQuote = item.directQuote,
                quotePageNote = item.quotePageNote
            )
            val res = repository.addReference(docId, ref)
            _bannerMessage.value = if (res.isSuccess) "Referensi ber-DOI disimpan ke Daftar Pustaka." else "Gagal menyimpan referensi."
        }
    }

    fun addManualReference(docId: String, title: String, authors: String, year: String, journal: String, doi: String, pages: String, city: String) {
        viewModelScope.launch {
            val verified = if (doi.isNotBlank()) searchRepository.verifyDoiActive(doi) else false
            val ref = ReferenceItem(
                docId = docId,
                title = title,
                authors = authors,
                year = year,
                journalName = journal,
                publisherCity = city.ifBlank { "Kota penerbit tidak tercantum" },
                pages = pages.ifBlank { "Belum tersedia pada metadata sumber" },
                doi = doi.trim(),
                doiVerified = verified,
                sourceDb = if (verified) "Crossref DOI" else "Manual",
                directQuote = "",
                quotePageNote = if (pages.isNotBlank()) "hlm. $pages" else "Halaman belum tersedia pada metadata sumber"
            )
            val res = repository.addReference(docId, ref)
            _bannerMessage.value = if (res.isSuccess) {
                if (verified) "Referensi disimpan (DOI aktif terverifikasi)." else "Referensi disimpan."
            } else "Gagal menambah referensi."
        }
    }

    fun deleteReference(docId: String, refId: String) {
        viewModelScope.launch {
            repository.deleteReference(docId, refId)
        }
    }

    fun assistActiveSection(doc: AcademicDocument, section: DocumentSection, instruction: String) {
        viewModelScope.launch {
            _draftAiState.value = AiTaskState.Loading("Menyusun ${section.sectionTitle}...")
            try {
                val rumusan = sectionsState.value.firstOrNull {
                    it.sectionTitle.contains("Rumusan Masalah", ignoreCase = true)
                }?.content.orEmpty()
                var finalResult = ""
                aiRepository.streamSectionDraft(
                    doc = doc,
                    section = section,
                    references = referencesState.value,
                    extraInstruction = instruction,
                    rumusanMasalahText = rumusan
                ).collect { streamed ->
                    finalResult = AcademicTextFormatter.cleanBodyText(streamed, section.chapterGroup, section.sectionTitle)
                    _draftAiState.value = AiTaskState.Streaming("Menulis ${section.sectionTitle}...", finalResult)
                }
                if (finalResult.isNotBlank()) {
                    _draftAiState.value = AiTaskState.Success(finalResult)
                    repository.saveSectionContent(
                        docId = doc.id,
                        sectionId = section.id,
                        content = finalResult,
                        completed = true,
                        allSections = sectionsState.value
                    )
                    _bannerMessage.value = "${section.sectionTitle} selesai disusun dan disimpan."
                } else {
                    _draftAiState.value = AiTaskState.Error("Model mengembalikan teks kosong.")
                }
            } catch (e: TimeoutCancellationException) {
                _draftAiState.value = AiTaskState.Error("Waktu koneksi AI habis. Silakan coba kembali.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SkripsiVM", "AI section assist failed", e)
                _draftAiState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal memanggil asisten AI.")
            }
        }
    }

    fun autoDraftWholeDocument(doc: AcademicDocument, sections: List<DocumentSection>) {
        if (sections.isEmpty()) return
        viewModelScope.launch {
            _draftAiState.value = AiTaskState.Loading("Mencari referensi jurnal ber-DOI aktif untuk '${doc.title}'...")
            try {
                // Step 1: Fetch real verified DOI papers first
                var refs = referencesState.value
                if (refs.size < 3) {
                    val searchRes = searchRepository.searchPapers(doc.title, AcademicSourceFilter.ALL)
                    val found = searchRes.getOrNull().orEmpty().take(4)
                    found.forEach { item ->
                        repository.addReference(
                            doc.id,
                            ReferenceItem(
                                docId = doc.id,
                                title = item.title,
                                authors = item.authors,
                                year = item.year,
                                journalName = item.journalName,
                                publisherCity = item.publisherCity,
                                volume = item.volume,
                                issue = item.issue,
                                pages = item.pages,
                                doi = item.doi,
                                doiVerified = item.doiVerified,
                                sourceDb = item.sourceDb,
                                directQuote = item.directQuote,
                                quotePageNote = item.quotePageNote
                            )
                        )
                    }
                    refs = found.map {
                        ReferenceItem(
                            docId = doc.id, title = it.title, authors = it.authors, year = it.year,
                            journalName = it.journalName, publisherCity = it.publisherCity, volume = it.volume,
                            issue = it.issue, pages = it.pages, doi = it.doi, doiVerified = it.doiVerified,
                            sourceDb = it.sourceDb, directQuote = it.directQuote, quotePageNote = it.quotePageNote
                        )
                    } + refs
                }

                // Step 2: Stream each section sequentially
                val ordered = sections.sortedBy { it.orderIndex }
                var rumusanText = ""
                val updatedMap = ordered.associateBy { it.id }.toMutableMap()

                ordered.forEachIndexed { idx, sec ->
                    _draftAiState.value = AiTaskState.Loading("Menyusun otomatis (${idx + 1}/${ordered.size}): ${sec.sectionTitle}...")
                    var secText = ""
                    aiRepository.streamSectionDraft(
                        doc = doc,
                        section = sec,
                        references = refs,
                        extraInstruction = if (doc.parsedDocType == DocumentType.MAKALAH) {
                            "Pastikan bahasa EYD V alami dan koheren sebagai satu kesatuan makalah."
                        } else {
                            "Pastikan gaya penulisan artikel jurnal ilmiah bereputasi."
                        },
                        rumusanMasalahText = rumusanText
                    ).collect { partial ->
                        secText = AcademicTextFormatter.cleanBodyText(partial, sec.chapterGroup, sec.sectionTitle)
                        _draftAiState.value = AiTaskState.Streaming("Menulis ${sec.sectionTitle} (${idx + 1}/${ordered.size})...", secText)
                    }
                    if (sec.sectionTitle.contains("Rumusan Masalah", ignoreCase = true)) {
                        rumusanText = secText
                    }
                    if (secText.isNotBlank()) {
                        val wc = com.example.data.model.DefaultTemplates.countWords(secText).toLong()
                        updatedMap[sec.id] = sec.copy(content = secText, wordCount = wc, completed = true)
                        repository.saveSectionContent(
                            docId = doc.id,
                            sectionId = sec.id,
                            content = secText,
                            completed = true,
                            allSections = updatedMap.values.toList()
                        )
                    }
                }
                _draftAiState.value = AiTaskState.Success("Pembuatan otomatis seluruh bab selesai!")
                _bannerMessage.value = "Seluruh bab ${doc.parsedDocType.label} berhasil disusun dengan referensi DOI aktif."
            } catch (e: TimeoutCancellationException) {
                _draftAiState.value = AiTaskState.Error("Proses AI melebihi batas waktu. Bab yang sudah selesai tetap tersimpan.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SkripsiVM", "Auto draft failed", e)
                _draftAiState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal menyusun naskah otomatis.")
            }
        }
    }

    fun paraphraseText(input: String, mode: String) {
        if (input.isBlank()) return
        viewModelScope.launch {
            _paraphraseState.value = AiTaskState.Loading("Memparafrase teks EYD V...")
            try {
                var out = ""
                aiRepository.streamParaphrase(input, mode).collect { partial ->
                    out = partial
                    _paraphraseState.value = AiTaskState.Streaming("Menghaluskan kalimat...", partial)
                }
                _paraphraseState.value = if (out.isNotBlank()) AiTaskState.Success(out) else AiTaskState.Error("Hasil kosong.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _paraphraseState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal memparafrase.")
            }
        }
    }

    fun auditBibliography(doc: AcademicDocument) {
        viewModelScope.launch {
            _auditState.value = AiTaskState.Loading("Mengaudit Daftar Pustaka & Sitasi...")
            try {
                var out = ""
                aiRepository.streamBibliographyAudit(doc, referencesState.value, sectionsState.value).collect { partial ->
                    out = partial
                    _auditState.value = AiTaskState.Streaming("Memeriksa DOI & EYD V...", partial)
                }
                _auditState.value = if (out.isNotBlank()) AiTaskState.Success(out) else AiTaskState.Error("Audit kosong.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _auditState.value = AiTaskState.Error(e.localizedMessage ?: "Audit pustaka gagal.")
            }
        }
    }

    fun generateDiagram(docId: String?, topic: String, diagramType: DiagramType) {
        if (topic.isBlank()) return
        viewModelScope.launch {
            _isGeneratingDiagram.value = true
            val res = aiRepository.generateLayeredDiagram(topic, diagramType)
            _isGeneratingDiagram.value = false
            res.onSuccess { spec ->
                _diagramSpec.value = spec
                if (!docId.isNullOrBlank()) {
                    repository.saveDiagram(
                        docId,
                        DiagramItem(
                            docId = docId,
                            title = spec.title,
                            diagramType = diagramType.name,
                            svgContent = spec.svgContent,
                            nodesCount = spec.nodes.size.toLong().coerceAtLeast(1L)
                        )
                    )
                    _bannerMessage.value = "Diagram berlapis disimpan ke dokumen."
                }
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Gagal membuat diagram."
            }
        }
    }

    fun extractCoverFromUri(context: Context, uri: Uri, onExtracted: (ExtractedCoverMetadata) -> Unit) {
        viewModelScope.launch {
            _isExtractingCover.value = true
            try {
                val (text, bmp) = FileImportHelper.decodeCoverVisualOrText(context, uri)
                val res = aiRepository.extractCoverMetadata(rawText = text, bitmap = bmp)
                res.onSuccess { meta ->
                    onExtracted(meta)
                    _bannerMessage.value = "Data Cover berhasil dibaca otomatis."
                }.onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Gagal membaca cover."
                }
            } finally {
                _isExtractingCover.value = false
            }
        }
    }

    fun importTemplateFromUri(
        context: Context,
        uri: Uri,
        templateKey: String,
        onImported: (ImportedTemplateResult) -> Unit
    ) {
        viewModelScope.launch {
            val res = FileImportHelper.importTemplateFile(context, uri, templateKey)
            onImported(res)
            _bannerMessage.value = "Template '${res.fileName}' dimuat (${res.style.journalColumns} kolom, ${res.style.fontName} ${res.style.fontSizePt}pt)."
        }
    }

    fun saveLogoFromUri(context: Context, uri: Uri, docKey: String, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val path = FileImportHelper.saveCampusLogo(context, uri, docKey)
            if (path != null) {
                onSaved(path)
                _bannerMessage.value = "Logo kampus berhasil dipasang."
            } else {
                _bannerMessage.value = "Gagal memproses logo kampus."
            }
        }
    }

    fun generatePdfPreview(context: Context, doc: AcademicDocument) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val (_, bitmaps) = PdfExporter.exportAndRenderPreview(context, doc, sectionsState.value, referencesState.value)
                _pdfPreviewPages.value = bitmaps
            } catch (e: Exception) {
                _bannerMessage.value = e.localizedMessage ?: "Gagal merender pratinjau PDF."
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun exportDocxFile(context: Context, doc: AcademicDocument, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val tpl = FileImportHelper.getStoredTemplateFile(context, doc.id)
                    ?: FileImportHelper.getStoredTemplateFile(context, "draft")
                val file = DocxExporter.exportToDocx(context, doc, sectionsState.value, referencesState.value, tpl)
                onReady(file)
            } catch (e: Exception) {
                _bannerMessage.value = e.localizedMessage ?: "Gagal mengekspor Word (.docx)."
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun exportPdfFile(context: Context, doc: AcademicDocument, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val (file, bitmaps) = PdfExporter.exportAndRenderPreview(context, doc, sectionsState.value, referencesState.value)
                _pdfPreviewPages.value = bitmaps
                onReady(file)
            } catch (e: Exception) {
                _bannerMessage.value = e.localizedMessage ?: "Gagal mengekspor PDF."
            } finally {
                _isExporting.value = false
            }
        }
    }

    fun exportStandaloneHtmlFile(context: Context, doc: AcademicDocument, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val file = HtmlShareExporter.exportStandaloneHtml(
                    context, doc, sectionsState.value, referencesState.value, diagramsState.value
                )
                onReady(file)
            } catch (e: Exception) {
                _bannerMessage.value = e.localizedMessage ?: "Gagal mengekspor HTML mandiri."
            } finally {
                _isExporting.value = false
            }
        }
    }

    private fun <T> unwrapFirestoreError(error: Throwable, fallback: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w("SkripsiVM", "Firestore stream error", root)
        return UiState.Error(root.message ?: fallback)
    }
}
