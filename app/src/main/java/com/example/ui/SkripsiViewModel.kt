package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.ExtractedCoverMetadata
import com.example.data.ai.GeminiAcademicRepository
import com.example.data.ai.LayeredDiagramSpec
import com.example.data.firebase.CloudFileInfo
import com.example.data.firebase.SkripsiRepository
import com.example.data.firebase.StorageManager
import com.example.data.firebase.readableFirestoreMessage
import com.example.data.model.AcademicDocument
import com.example.data.model.CitationStyle
import com.example.data.model.DiagramItem
import com.example.data.model.DiagramType
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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

sealed interface FileUploadState {
    data object Idle : FileUploadState
    data class Uploading(val label: String, val progress: Float) : FileUploadState
    data class Success(val message: String, val file: CloudFileInfo) : FileUploadState
    data class Error(val message: String) : FileUploadState
}

@OptIn(ExperimentalCoroutinesApi::class)
class SkripsiViewModel(
    private val repository: SkripsiRepository,
    private val aiRepository: GeminiAcademicRepository,
    private val searchRepository: AcademicSearchRepository,
    val currentUserId: String,
    private val storageManager: StorageManager = StorageManager()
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

    private val _uploadState = MutableStateFlow<FileUploadState>(FileUploadState.Idle)
    val uploadState: StateFlow<FileUploadState> = _uploadState.asStateFlow()

    private val _cloudFiles = MutableStateFlow<List<CloudFileInfo>>(emptyList())
    val cloudFiles: StateFlow<List<CloudFileInfo>> = _cloudFiles.asStateFlow()

    private val _isLoadingCloudFiles = MutableStateFlow(false)
    val isLoadingCloudFiles: StateFlow<Boolean> = _isLoadingCloudFiles.asStateFlow()

    private val _pdfPreviewPages = MutableStateFlow<List<Bitmap>>(emptyList())
    val pdfPreviewPages: StateFlow<List<Bitmap>> = _pdfPreviewPages.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    private val _elicitState = MutableStateFlow(ElicitPipelineState())
    val elicitState: StateFlow<ElicitPipelineState> = _elicitState.asStateFlow()
    private var elicitJob: Job? = null

    init {
        viewModelScope.launch {
            runCatching {
                val u = Firebase.auth.currentUser
                val resolvedName = u?.displayName?.takeIf { it.isNotBlank() }
                    ?: u?.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
                    ?: "Mahasiswa Akademik"
                repository.ensureProfileInitialized(
                    uid = currentUserId,
                    displayName = resolvedName,
                    email = u?.email.orEmpty()
                )
            }
        }
    }

    fun clearBanner() { _bannerMessage.value = null }
    fun clearUploadState() { _uploadState.value = FileUploadState.Idle }

    fun loadCloudFiles(docKey: String) {
        if (docKey.isBlank()) {
            _cloudFiles.value = emptyList()
            return
        }
        viewModelScope.launch {
            _isLoadingCloudFiles.value = true
            storageManager.listDocumentFiles(currentUserId, docKey)
                .onSuccess { _cloudFiles.value = it }
                .onFailure { _cloudFiles.value = emptyList() }
            _isLoadingCloudFiles.value = false
        }
    }

    fun deleteCloudFile(docKey: String, file: CloudFileInfo) {
        viewModelScope.launch {
            storageManager.deleteFile(file.storagePath)
                .onSuccess {
                    _cloudFiles.value = _cloudFiles.value.filterNot { it.storagePath == file.storagePath }
                    _bannerMessage.value = "Berkas ${file.name} dihapus dari Firebase Storage."
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Gagal menghapus berkas dari Firebase Storage."
                }
        }
    }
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
                storageManager.deleteDocumentFolder(currentUserId, docId)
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
            try {
                var latest = ""
                aiRepository.streamSectionDraft(doc, section, referencesState.value, instruction).collect {
                    latest = it
                    _draftAiState.value = AiTaskState.Streaming("Menulis EYD V...", it)
                }
                if (latest.isNotBlank()) {
                    _draftAiState.value = AiTaskState.Success(latest)
                    repository.saveSection(currentUserId, doc.id, section.id, latest, false)
                } else {
                    _draftAiState.value = AiTaskState.Error("Respons AI kosong. Silakan ketuk Tulis Bab lagi.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _draftAiState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal memanggil Gemini AI.")
            }
        }
    }

    fun autoDraftWholeDocument(doc: AcademicDocument, sections: List<DocumentSection>) {
        viewModelScope.launch {
            _draftAiState.value = AiTaskState.Loading("Menyusun seluruh naskah otomatis...")
            try {
                sections.forEachIndexed { idx, sec ->
                    _draftAiState.value = AiTaskState.Loading("Menulis ${sec.sectionTitle}...")
                    var latest = ""
                    aiRepository.streamSectionDraft(
                        doc,
                        sec,
                        referencesState.value,
                        "Lengkapi secara mendalam, runtut, dan saling terhubung."
                    ).collect {
                        latest = it
                        _draftAiState.value = AiTaskState.Streaming(sec.sectionTitle, it)
                    }
                    if (latest.isNotBlank()) {
                        repository.saveSection(currentUserId, doc.id, sec.id, latest, true)
                    }
                    if (idx < sections.lastIndex) {
                        delay(450L)
                    }
                }
                _draftAiState.value = AiTaskState.Success("Seluruh bagian naskah telah selesai disusun otomatis.")
                _bannerMessage.value = "Pembuatan otomatis seluruh naskah selesai."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _draftAiState.value = AiTaskState.Error(e.localizedMessage ?: "Pembuatan otomatis terhenti.")
            }
        }
    }

    fun resetElicitState() {
        elicitJob?.cancel()
        elicitJob = null
        _elicitState.value = ElicitPipelineState()
    }

    fun cancelElicitPipeline() {
        elicitJob?.cancel()
        elicitJob = null
        val current = _elicitState.value
        _elicitState.value = current.copy(
            stage = if (current.foundResults.isNotEmpty()) ElicitStage.REVIEW_REFS else ElicitStage.IDLE,
            statusText = "Proses dihentikan. Anda dapat melanjutkan atau mengubah pilihan referensi."
        )
    }

    fun toggleElicitResultSelection(key: String) {
        val current = _elicitState.value
        val next = current.selectedKeys.toMutableSet().apply {
            if (!add(key)) remove(key)
        }
        _elicitState.value = current.copy(selectedKeys = next)
    }

    private suspend fun fetchRankedElicitReferences(
        title: String,
        filter: AcademicSourceFilter,
        targetCount: Int
    ): Pair<String, List<AcademicSearchResult>> {
        val keywords = extractAcademicKeywords(title)
        val pool = mutableListOf<AcademicSearchResult>()

        pool += searchRepository.search(title, filter)
        if (pool.distinctBy { elicitResultKey(it) }.size < targetCount && keywords.isNotBlank() && !keywords.equals(title.trim(), ignoreCase = true)) {
            pool += searchRepository.search(keywords, filter)
        }
        if (pool.distinctBy { elicitResultKey(it) }.size < targetCount && filter != AcademicSourceFilter.ALL) {
            pool += searchRepository.search(keywords.ifBlank { title }, AcademicSourceFilter.ALL)
        }

        val ranked = pool
            .distinctBy { elicitResultKey(it) }
            .sortedByDescending { item ->
                (if (item.doiVerified) 4 else 0) +
                    (if (item.abstractSnippet.isNotBlank() && !item.abstractSnippet.contains("belum tersedia", ignoreCase = true)) 3 else 0) +
                    (if (item.year.toIntOrNull() != null && item.year.toInt() >= 2019) 2 else 0) +
                    (if (item.pages.isNotBlank()) 1 else 0)
            }
            .take(targetCount.coerceIn(3, 15))

        return keywords to ranked
    }

    fun searchElicitReferencesOnly(
        title: String,
        filter: AcademicSourceFilter,
        targetCount: Int
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 5) {
            _elicitState.value = ElicitPipelineState(
                stage = ElicitStage.ERROR,
                errorMessage = "Masukkan judul minimal 5 karakter terlebih dahulu."
            )
            return
        }
        elicitJob?.cancel()
        elicitJob = viewModelScope.launch {
            _elicitState.value = ElicitPipelineState(
                stage = ElicitStage.SEARCHING_REFS,
                statusText = "Mencari referensi ilmiah asli untuk judul Anda..."
            )
            try {
                val (kw, ranked) = fetchRankedElicitReferences(cleanTitle, filter, targetCount)
                if (ranked.isEmpty()) {
                    _elicitState.value = ElicitPipelineState(
                        stage = ElicitStage.ERROR,
                        keywordsUsed = kw,
                        errorMessage = "Belum ditemukan referensi dari OpenAlex/Crossref/SINTA. Coba perpendek judul atau pilih sumber 'Semua'."
                    )
                } else {
                    _elicitState.value = ElicitPipelineState(
                        stage = ElicitStage.REVIEW_REFS,
                        statusText = "${ranked.size} referensi asli ditemukan. Periksa lalu ketuk Susun Naskah.",
                        keywordsUsed = kw,
                        foundResults = ranked,
                        selectedKeys = ranked.map { elicitResultKey(it) }.toSet()
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _elicitState.value = ElicitPipelineState(
                    stage = ElicitStage.ERROR,
                    errorMessage = e.localizedMessage ?: "Gagal mencari referensi ilmiah."
                )
            }
        }
    }

    fun runElicitAutoWrite(
        title: String,
        docType: DocumentType,
        citationStyle: CitationStyle,
        filter: AcademicSourceFilter,
        targetCount: Int,
        campusName: String,
        lecturerName: String,
        courseName: String,
        reuseReviewedSelection: Boolean,
        onCompleted: (String) -> Unit
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.length < 5) {
            _elicitState.value = ElicitPipelineState(
                stage = ElicitStage.ERROR,
                errorMessage = "Masukkan judul minimal 5 karakter terlebih dahulu."
            )
            return
        }

        elicitJob?.cancel()
        elicitJob = viewModelScope.launch {
            try {
                val existingState = _elicitState.value
                val keywords: String
                val chosenResults: List<AcademicSearchResult>

                if (reuseReviewedSelection && existingState.foundResults.isNotEmpty()) {
                    keywords = existingState.keywordsUsed
                    chosenResults = existingState.foundResults.filter { elicitResultKey(it) in existingState.selectedKeys }
                    if (chosenResults.isEmpty()) {
                        _elicitState.value = existingState.copy(
                            stage = ElicitStage.REVIEW_REFS,
                            statusText = "Pilih minimal 1 referensi terlebih dahulu."
                        )
                        return@launch
                    }
                } else {
                    _elicitState.value = ElicitPipelineState(
                        stage = ElicitStage.SEARCHING_REFS,
                        statusText = "Langkah 1/4: Mencari referensi ilmiah asli (OpenAlex/Crossref/SINTA)..."
                    )
                    val (kw, ranked) = fetchRankedElicitReferences(cleanTitle, filter, targetCount)
                    keywords = kw
                    chosenResults = ranked
                    if (chosenResults.isEmpty()) {
                        _elicitState.value = ElicitPipelineState(
                            stage = ElicitStage.ERROR,
                            keywordsUsed = kw,
                            errorMessage = "Belum ditemukan referensi ilmiah asli untuk judul tersebut. Coba kata kunci yang lebih umum atau pilih sumber 'Semua'."
                        )
                        return@launch
                    }
                }

                val selectedKeys = chosenResults.map { elicitResultKey(it) }.toSet()
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.CREATING_DOC,
                    keywordsUsed = keywords,
                    foundResults = chosenResults,
                    selectedKeys = selectedKeys,
                    statusText = "Langkah 2/4: Menyiapkan naskah ${docType.shortLabel} (A4, margin 4-3-3-3 cm)..."
                )

                val profile = (profileState.value as? UiState.Success)?.data
                val newDoc = AcademicDocument(
                    docType = docType.name,
                    title = cleanTitle,
                    courseName = courseName.trim(),
                    authorName = profile?.displayName.orEmpty(),
                    nim = profile?.nim.orEmpty(),
                    lecturerName = lecturerName.trim(),
                    studyProgram = profile?.studyProgram.orEmpty(),
                    campusName = campusName.trim().ifBlank { profile?.university.orEmpty() },
                    citationStyle = citationStyle.name,
                    marginTopCm = 4.0,
                    marginLeftCm = 3.0,
                    marginRightCm = 3.0,
                    marginBottomCm = 3.0,
                    targetWords = if (docType == DocumentType.JURNAL) 3500L else 2800L
                )
                val docId = repository.createDocumentWithSections(currentUserId, newDoc)
                val createdDoc = newDoc.copy(id = docId)
                _selectedDocId.value = docId

                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.SAVING_REFS,
                    createdDocId = docId,
                    statusText = "Langkah 3/4: Menyimpan ${chosenResults.size} referensi terverifikasi ke Daftar Pustaka..."
                )
                val savedRefs = mutableListOf<ReferenceItem>()
                for (item in chosenResults) {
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
                        directQuote = item.abstractSnippet,
                        quotePageNote = item.quotePageNote
                    )
                    repository.addReference(currentUserId, docId, ref)
                    savedRefs += ref
                }

                val docSections = repository.getSectionsOnce(currentUserId, docId)
                val failed = mutableListOf<String>()
                var completed = 0

                docSections.forEachIndexed { index, sec ->
                    _elicitState.value = _elicitState.value.copy(
                        stage = ElicitStage.WRITING_SECTIONS,
                        currentSectionIndex = index + 1,
                        totalSections = docSections.size,
                        currentSectionTitle = sec.sectionTitle,
                        streamingSnippet = "",
                        completedSectionsCount = completed,
                        statusText = "Langkah 4/4: Menulis ${sec.sectionTitle} (${index + 1}/${docSections.size})..."
                    )
                    try {
                        var latest = ""
                        aiRepository.streamSectionDraft(
                            doc = createdDoc,
                            section = sec,
                            references = savedRefs,
                            extraInstruction = "Gaya Elicit AI: utamakan sintesis dari ${savedRefs.size} referensi asli yang terlampir. Gunakan sitasi dalam teks yang sesuai dengan penulis dan tahun sumber asli. Jangan mengarang DOI, tahun, atau nama penulis di luar daftar referensi yang diberikan."
                        ).collect { chunk ->
                            latest = chunk
                            _elicitState.value = _elicitState.value.copy(
                                streamingSnippet = chunk.takeLast(260)
                            )
                        }
                        if (latest.isNotBlank()) {
                            repository.saveSection(currentUserId, docId, sec.id, latest, true)
                            completed++
                        } else {
                            failed += sec.sectionTitle
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        failed += sec.sectionTitle
                    }
                    if (index < docSections.lastIndex) {
                        delay(450L)
                    }
                }

                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.DONE,
                    completedSectionsCount = completed,
                    failedSections = failed,
                    streamingSnippet = "",
                    statusText = if (failed.isEmpty()) {
                        "Selesai! ${savedRefs.size} referensi asli tersimpan & $completed/${docSections.size} bagian telah ditulis otomatis."
                    } else {
                        "Selesai dengan catatan: $completed/${docSections.size} bagian tertulis (${failed.size} bagian perlu diulang di Editor)."
                    }
                )
                _bannerMessage.value = "Naskah ${docType.shortLabel} ala Elicit selesai dibuat ($completed bab)."
                onCompleted(docId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.ERROR,
                    errorMessage = e.localizedMessage ?: "Proses riset & penulisan otomatis terhenti."
                )
            }
        }
    }

    fun paraphraseText(text: String, mode: String) {
        viewModelScope.launch {
            _paraphraseState.value = AiTaskState.Loading("Memparafrasekan EYD V...")
            try {
                _paraphraseState.value = AiTaskState.Success(aiRepository.paraphraseText(text, mode))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _paraphraseState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal memparafrasekan.")
            }
        }
    }

    fun auditBibliography(doc: AcademicDocument) {
        viewModelScope.launch {
            _auditState.value = AiTaskState.Loading("Mengaudit daftar pustaka...")
            try {
                _auditState.value = AiTaskState.Success(aiRepository.auditBibliography(doc, referencesState.value))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _auditState.value = AiTaskState.Error(e.localizedMessage ?: "Gagal mengaudit pustaka.")
            }
        }
    }

    fun generateDiagram(docId: String, topic: String, type: DiagramType) {
        viewModelScope.launch {
            _isGeneratingDiagram.value = true
            try {
                val spec = aiRepository.generateLayeredDiagram(topic, type)
                _diagramSpec.value = spec
                repository.saveDiagram(
                    currentUserId, docId,
                    DiagramItem(title = spec.title, diagramType = type.name, svgContent = spec.svgContent, nodesCount = spec.nodesCount)
                )
                _bannerMessage.value = "Diagram berlapis berhasil dibuat."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerMessage.value = e.localizedMessage ?: "Gagal membuat diagram."
            }
            _isGeneratingDiagram.value = false
        }
    }

    fun extractCoverFromUri(context: Context, uri: Uri, docKey: String, onDone: (ExtractedCoverMetadata) -> Unit) {
        viewModelScope.launch {
            _isExtractingCover.value = true
            _uploadState.value = FileUploadState.Uploading("Mengunggah cover ke Firebase Storage...", 0f)
            runCatching {
                val uploadResult = storageManager.uploadCoverUri(
                    context = context,
                    uid = currentUserId,
                    docKey = docKey,
                    uri = uri,
                    onProgress = { progress ->
                        _uploadState.value = FileUploadState.Uploading("Mengunggah cover ke Firebase Storage...", progress)
                    }
                )
                uploadResult.onSuccess { info ->
                    _uploadState.value = FileUploadState.Success("Cover terunggah ke Firebase Storage.", info)
                    loadCloudFiles(docKey)
                }.onFailure { err ->
                    _uploadState.value = FileUploadState.Error(err.localizedMessage ?: "Gagal mengunggah cover.")
                }

                val bmp = withContext(Dispatchers.IO) { FileImportHelper.decodeCoverBitmap(context, uri) }
                val meta = if (bmp != null) {
                    aiRepository.extractCoverMetadata(bmp)
                } else {
                    val text = withContext(Dispatchers.IO) { FileImportHelper.extractTextFromCoverUri(context, uri) }
                    aiRepository.extractCoverMetadataFromText(text)
                }
                onDone(meta)
                _bannerMessage.value = if (uploadResult.isSuccess) {
                    "Cover terunggah ke cloud & metadata berhasil dibaca."
                } else {
                    "Metadata cover dibaca (unggah cloud gagal: ${uploadResult.exceptionOrNull()?.localizedMessage.orEmpty()})"
                }
            }.onFailure { _bannerMessage.value = "Gagal membaca cover: ${it.localizedMessage}" }
            _isExtractingCover.value = false
        }
    }

    fun importTemplateFromUri(context: Context, uri: Uri, key: String, onDone: (ImportedTemplateResult) -> Unit) {
        viewModelScope.launch {
            _uploadState.value = FileUploadState.Uploading("Menyiapkan template...", 0f)
            val res = withContext(Dispatchers.IO) { FileImportHelper.copyTemplateAndExtractText(context, uri, key) }
            if (res == null) {
                _uploadState.value = FileUploadState.Error("Gagal membaca berkas template.")
                _bannerMessage.value = "Gagal membaca berkas template."
                return@launch
            }
            onDone(res)
            storageManager.uploadTemplateFile(
                uid = currentUserId,
                docKey = key,
                localFile = File(res.localPath),
                displayName = res.displayName,
                onProgress = { progress ->
                    _uploadState.value = FileUploadState.Uploading("Mengunggah template ke Firebase Storage...", progress)
                }
            ).onSuccess { info ->
                _uploadState.value = FileUploadState.Success("Template ${res.displayName} tersinkron ke Firebase Storage.", info)
                _bannerMessage.value = "Template ${res.displayName} terunggah ke Firebase Storage."
                loadCloudFiles(key)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gagal mengunggah template ke Firebase Storage."
                _uploadState.value = FileUploadState.Error(msg)
                _bannerMessage.value = msg
            }
        }
    }

    fun saveLogoFromUri(context: Context, uri: Uri, key: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            _uploadState.value = FileUploadState.Uploading("Memproses logo kampus...", 0f)
            val path = withContext(Dispatchers.IO) { FileImportHelper.copyLogoToInternal(context, uri, key) }
            if (path == null) {
                _uploadState.value = FileUploadState.Error("Gagal memuat gambar logo.")
                _bannerMessage.value = "Gagal memuat gambar logo."
                return@launch
            }
            onDone(path)
            storageManager.uploadLogoFile(
                uid = currentUserId,
                docKey = key,
                localFile = File(path),
                onProgress = { progress ->
                    _uploadState.value = FileUploadState.Uploading("Mengunggah logo ke Firebase Storage...", progress)
                }
            ).onSuccess { info ->
                _uploadState.value = FileUploadState.Success("Logo kampus tersinkron ke Firebase Storage.", info)
                _bannerMessage.value = "Logo kampus terunggah ke Firebase Storage."
                loadCloudFiles(key)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Gagal mengunggah logo ke Firebase Storage."
                _uploadState.value = FileUploadState.Error(msg)
                _bannerMessage.value = msg
            }
        }
    }

    private suspend fun hydrateDocAssets(context: Context, doc: AcademicDocument): AcademicDocument {
        val syncedLogoPath = storageManager.downloadLogoIfMissing(
            context = context,
            uid = currentUserId,
            docKey = doc.id,
            localPath = doc.logoLocalPath
        )
        if (doc.customTemplateAttached && doc.customTemplateName.isNotBlank()) {
            storageManager.downloadTemplateIfMissing(
                context = context,
                uid = currentUserId,
                docKey = doc.id,
                templateName = doc.customTemplateName
            )
        }
        return if (syncedLogoPath != doc.logoLocalPath) doc.copy(logoLocalPath = syncedLogoPath) else doc
    }

    fun generatePdfPreview(context: Context, doc: AcademicDocument) {
        viewModelScope.launch {
            _isExporting.value = true
            runCatching {
                val hydratedDoc = hydrateDocAssets(context, doc)
                val pages = withContext(Dispatchers.IO) {
                    val file = PdfExporter.export(context, hydratedDoc, sectionsState.value, referencesState.value)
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
                val hydratedDoc = hydrateDocAssets(context, doc)
                val file = withContext(Dispatchers.IO) {
                    DocxExporter.export(context, hydratedDoc, sectionsState.value, referencesState.value)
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
                val hydratedDoc = hydrateDocAssets(context, doc)
                val file = withContext(Dispatchers.IO) {
                    PdfExporter.export(context, hydratedDoc, sectionsState.value, referencesState.value)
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
