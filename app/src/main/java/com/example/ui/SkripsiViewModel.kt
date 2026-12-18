package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ExtractedCoverMetadata
import com.example.data.ai.GeminiAcademicRepository
import com.example.data.ai.LayeredDiagramSpec
import com.example.data.firebase.SkripsiRepository
import com.example.data.firebase.readableFirestoreMessage
import com.example.data.model.AcademicDocument
import com.example.data.model.DiagramItem
import com.example.data.model.DiagramType
import com.example.data.model.DocumentSection
import com.example.data.model.ReferenceItem
import com.example.data.model.UserProfile
import com.example.data.network.AcademicSearchRepository
import com.example.data.network.AcademicSearchResult
import com.example.data.network.AcademicSourceFilter
import com.example.export.DocxExporter
import com.example.export.FileImportHelper
import com.example.export.HtmlShareExporter
import com.example.export.ImportedTemplateResult
import com.example.export.PdfExporter
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlinx.coroutines.withContext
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
        .catch { emit(UiState.Error(readableFirestoreMessage(it, "Gagal memuat profil."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val documentsState: StateFlow<UiState<List<AcademicDocument>>> = repository.observeDocuments(currentUserId)
        .map<List<AcademicDocument>, UiState<List<AcademicDocument>>> { docs ->
            if (_selectedDocId.value == null && docs.isNotEmpty()) {
                _selectedDocId.value = docs.first().id
            }
            UiState.Success(docs)
        }
        .catch { emit(UiState.Error(readableFirestoreMessage(it, "Gagal memuat naskah."))) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val sectionsState: StateFlow<List<DocumentSection>> = _selectedDocId
        .flatMapLatest { docId ->
            if (docId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeSections(currentUserId, docId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val referencesState: StateFlow<List<ReferenceItem>> = _selectedDocId
        .flatMapLatest { docId ->
            if (docId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeReferences(currentUserId, docId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val diagramsState: StateFlow<List<DiagramItem>> = _selectedDocId
        .flatMapLatest { docId ->
            if (docId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeDiagrams(currentUserId, docId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _searchResults = MutableStateFlow<List<AcademicSearchResult>>(emptyList())
    val searchResults: StateFlow<List<AcademicSearchResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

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

    private val _isExtractingCover = MutableStateFlow(false)
    val isExtractingCover: StateFlow<Boolean> = _isExtractingCover.asStateFlow()

    private val _pdfPreviewPages = MutableStateFlow<List<Bitmap>>(emptyList())
    val pdfPreviewPages: StateFlow<List<Bitmap>> = _pdfPreviewPages.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                val u = Firebase.auth.currentUser
                repository.ensureProfileInitialized(
                    uid = currentUserId,
                    displayName = u?.displayName.orEmpty().ifBlank { "Mahasiswa Akademik" },
                    email = u?.email.orEmpty()
                )
            }
        }
    }

    fun clearBanner() { _bannerMessage.value = null }
    fun selectDocument(docId: String) {
        _selectedDocId.value = docId
        _selectedSectionId.value = null
        _pdfPreviewPages.value = emptyList()
    }
    fun selectSection(sectionId: String) { _selectedSectionId.value = sectionId }

    fun updateProfile(name: String, uni: String, prog: String, nim: String, goal: Long) {
        viewModelScope.launch {
            runCatching {
                repository.updateProfile(currentUserId, name, uni, prog, nim, goal)
                _bannerMessage.value = "Profil akademik diperbarui."
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal memperbarui profil.") }
        }
    }

    fun createNewDocument(doc: AcademicDocument, onCreated: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                val docId = repository.createDocumentWithSections(currentUserId, doc)
                _selectedDocId.value = docId
                _bannerMessage.value = "Naskah ${doc.parsedDocType.shortLabel} berhasil dibuat."
                onCreated()
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal membuat naskah.") }
        }
    }

    fun updateDocumentMetadata(doc: AcademicDocument) {
        viewModelScope.launch {
            runCatching {
                repository.updateDocumentMetadata(currentUserId, doc)
                _bannerMessage.value = "Pengaturan dokumen disimpan."
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal menyimpan pengaturan.") }
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            runCatching {
                repository.deleteDocument(currentUserId, docId)
                if (_selectedDocId.value == docId) _selectedDocId.value = null
                _bannerMessage.value = "Naskah dihapus."
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal menghapus naskah.") }
        }
    }

    fun saveSection(docId: String, sectionId: String, text: String, completed: Boolean) {
        viewModelScope.launch {
            runCatching {
                repository.saveSection(currentUserId, docId, sectionId, text, completed)
                _bannerMessage.value = "Bagian tersimpan ke cloud."
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal menyimpan bagian.") }
        }
    }

    fun searchAcademicPapers(query: String, filter: AcademicSourceFilter) {
        viewModelScope.launch {
            _isSearching.value = true
            _searchError.value = null
            runCatching {
                _searchResults.value = searchRepository.search(query, filter)
                if (_searchResults.value.isEmpty()) _searchError.value = "Tidak ada jurnal ditemukan untuk kata kunci tersebut."
            }.onFailure {
                _searchError.value = it.localizedMessage ?: "Gagal terhubung ke OpenAlex/Crossref."
            }
            _isSearching.value = false
        }
    }

    fun saveSearchResultToDoc(docId: String, item: AcademicSearchResult) {
        viewModelScope.launch {
            runCatching {
                repository.addReference(
                    currentUserId, docId,
                    ReferenceItem(
                        title = item.title, authors = item.authors, year = item.year,
                        journalName = item.journalName, publisherCity = item.publisherCity,
                        volume = item.volume, issue = item.issue, pages = item.pages,
                        doi = item.doi, doiVerified = item.doiVerified, sourceDb = item.sourceDb,
                        directQuote = item.abstractSnippet, quotePageNote = item.quotePageNote
                    )
                )
                _bannerMessage.value = "Referensi disimpan ke daftar pustaka."
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal menyimpan referensi.") }
        }
    }

    fun addManualReference(
        docId: String, title: String, authors: String, year: String,
        journal: String, doi: String, pages: String, city: String
    ) {
        viewModelScope.launch {
            runCatching {
                val note = if (pages.isNotBlank()) "Halaman sumber: $pages" else "Halaman belum tersedia pada metadata sumber"
                repository.addReference(
                    currentUserId, docId,
                    ReferenceItem(
                        title = title, authors = authors, year = year, journalName = journal,
                        publisherCity = city, pages = pages, doi = doi,
                        doiVerified = doi.startsWith("10."), sourceDb = "Manual",
                        directQuote = "", quotePageNote = note
                    )
                )
                _bannerMessage.value = "Referensi manual ditambahkan."
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal menambahkan referensi.") }
        }
    }

    fun deleteReference(docId: String, refId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteReference(currentUserId, docId, refId) }
        }
    }

    fun assistActiveSection(doc: AcademicDocument, section: DocumentSection, instruction: String) {
        viewModelScope.launch {
            _draftAiState.value = AiTaskState.Loading("Menyusun ${section.sectionTitle}...")
            runCatching {
                var latest = ""
                aiRepository.streamSectionDraft(doc, section, referencesState.value, instruction).collect {
                    latest = it
                    _draftAiState.value = AiTaskState.Streaming("Menulis EYD V...", it)
                }
                _draftAiState.value = AiTaskState.Success(latest)
                repository.saveSection(currentUserId, doc.id, section.id, latest, false)
            }.onFailure {
                _draftAiState.value = AiTaskState.Error(it.localizedMessage ?: "Gagal memanggil Gemini AI.")
            }
        }
    }

    fun autoDraftWholeDocument(doc: AcademicDocument, sections: List<DocumentSection>) {
        viewModelScope.launch {
            _draftAiState.value = AiTaskState.Loading("Menyusun seluruh naskah otomatis...")
            runCatching {
                for (sec in sections) {
                    _draftAiState.value = AiTaskState.Loading("Menulis ${sec.sectionTitle}...")
                    var latest = ""
                    aiRepository.streamSectionDraft(doc, sec, referencesState.value, "Lengkapi secara mendalam, runtut, dan saling terhubung.").collect {
                        latest = it
                        _draftAiState.value = AiTaskState.Streaming(sec.sectionTitle, it)
                    }
                    repository.saveSection(currentUserId, doc.id, sec.id, latest, true)
                }
                _draftAiState.value = AiTaskState.Success("Seluruh bagian naskah telah selesai disusun otomatis.")
                _bannerMessage.value = "Pembuatan otomatis seluruh naskah selesai."
            }.onFailure {
                _draftAiState.value = AiTaskState.Error(it.localizedMessage ?: "Pembuatan otomatis terhenti.")
            }
        }
    }

    fun paraphraseText(text: String, mode: String) {
        viewModelScope.launch {
            _paraphraseState.value = AiTaskState.Loading("Memparafrasekan EYD V...")
            runCatching {
                _paraphraseState.value = AiTaskState.Success(aiRepository.paraphraseText(text, mode))
            }.onFailure {
                _paraphraseState.value = AiTaskState.Error(it.localizedMessage ?: "Gagal memparafrasekan.")
            }
        }
    }

    fun auditBibliography(doc: AcademicDocument) {
        viewModelScope.launch {
            _auditState.value = AiTaskState.Loading("Mengaudit daftar pustaka...")
            runCatching {
                _auditState.value = AiTaskState.Success(aiRepository.auditBibliography(doc, referencesState.value))
            }.onFailure {
                _auditState.value = AiTaskState.Error(it.localizedMessage ?: "Gagal mengaudit pustaka.")
            }
        }
    }

    fun generateDiagram(docId: String, topic: String, type: DiagramType) {
        viewModelScope.launch {
            _isGeneratingDiagram.value = true
            runCatching {
                val spec = aiRepository.generateLayeredDiagram(topic, type)
                _diagramSpec.value = spec
                repository.saveDiagram(
                    currentUserId, docId,
                    DiagramItem(title = spec.title, diagramType = type.name, svgContent = spec.svgContent, nodesCount = spec.nodesCount)
                )
                _bannerMessage.value = "Diagram berlapis berhasil dibuat."
            }.onFailure { _bannerMessage.value = it.localizedMessage ?: "Gagal membuat diagram." }
            _isGeneratingDiagram.value = false
        }
    }

    fun extractCoverFromUri(context: Context, uri: Uri, onDone: (ExtractedCoverMetadata) -> Unit) {
        viewModelScope.launch {
            _isExtractingCover.value = true
            runCatching {
                val bmp = withContext(Dispatchers.IO) { FileImportHelper.decodeCoverBitmap(context, uri) }
                val meta = if (bmp != null) {
                    aiRepository.extractCoverMetadata(bmp)
                } else {
                    val text = withContext(Dispatchers.IO) { FileImportHelper.extractTextFromCoverUri(context, uri) }
                    aiRepository.extractCoverMetadataFromText(text)
                }
                onDone(meta)
                _bannerMessage.value = "Metadata cover berhasil dibaca."
            }.onFailure { _bannerMessage.value = "Gagal membaca cover: ${it.localizedMessage}" }
            _isExtractingCover.value = false
        }
    }

    fun importTemplateFromUri(context: Context, uri: Uri, key: String, onDone: (ImportedTemplateResult) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { FileImportHelper.copyTemplateAndExtractText(context, uri, key) }
            if (res != null) {
                onDone(res)
                _bannerMessage.value = "Template ${res.displayName} terpasang."
            } else {
                _bannerMessage.value = "Gagal membaca berkas template."
            }
        }
    }

    fun saveLogoFromUri(context: Context, uri: Uri, key: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { FileImportHelper.copyLogoToInternal(context, uri, key) }
            if (path != null) {
                onDone(path)
                _bannerMessage.value = "Logo kampus tersimpan."
            } else {
                _bannerMessage.value = "Gagal memuat gambar logo."
            }
        }
    }

    fun generatePdfPreview(context: Context, doc: AcademicDocument) {
        viewModelScope.launch {
            _isExporting.value = true
            runCatching {
                val pages = withContext(Dispatchers.IO) {
                    val file = PdfExporter.export(context, doc, sectionsState.value, referencesState.value)
                    PdfExporter.renderPreviewBitmaps(file)
                }
                _pdfPreviewPages.value = pages
            }.onFailure { _bannerMessage.value = "Gagal membuat pratinjau PDF." }
            _isExporting.value = false
        }
    }

    fun exportDocxFile(context: Context, doc: AcademicDocument, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _isExporting.value = true
            runCatching {
                val file = withContext(Dispatchers.IO) {
                    DocxExporter.export(context, doc, sectionsState.value, referencesState.value)
                }
                onReady(file)
            }.onFailure { _bannerMessage.value = "Gagal mengekspor DOCX: ${it.localizedMessage}" }
            _isExporting.value = false
        }
    }

    fun exportPdfFile(context: Context, doc: AcademicDocument, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _isExporting.value = true
            runCatching {
                val file = withContext(Dispatchers.IO) {
                    PdfExporter.export(context, doc, sectionsState.value, referencesState.value)
                }
                onReady(file)
            }.onFailure { _bannerMessage.value = "Gagal mengekspor PDF: ${it.localizedMessage}" }
            _isExporting.value = false
        }
    }

    fun exportStandaloneHtmlFile(context: Context, doc: AcademicDocument, onReady: (File) -> Unit) {
        viewModelScope.launch {
            _isExporting.value = true
            runCatching {
                val file = withContext(Dispatchers.IO) {
                    HtmlShareExporter.export(context, doc, sectionsState.value, referencesState.value)
                }
                onReady(file)
            }.onFailure { _bannerMessage.value = "Gagal mengekspor HTML." }
            _isExporting.value = false
        }
    }
}
