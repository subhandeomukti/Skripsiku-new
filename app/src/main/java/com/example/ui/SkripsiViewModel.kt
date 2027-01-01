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
import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.DiagramItem
import com.example.data.model.DiagramType
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.MakalahStructureHelper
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
import com.example.data.usage.WordUsageManager
import com.example.data.usage.WordUsageSnapshot
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
    private val storageManager: StorageManager = StorageManager(),
    private val wordUsageManager: WordUsageManager? = null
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
    private var elicitPendingCampus: String = ""
    private var elicitPendingStyle: CitationStyle = CitationStyle.APA7
    private var elicitPendingDocType: DocumentType = DocumentType.MAKALAH
    private var elicitPendingJournalTemplate: String = com.example.data.model.BaitulHikmahJournalHelper.TEMPLATE_ID
    private var elicitPendingMetadataDoc: AcademicDocument? = null
    private var elicitPendingIncludeKataPengantar: Boolean = true
    private var elicitPendingCitationMode: CitationMode = CitationMode.IN_TEXT

    private val _isUnlimitedWordQuota = MutableStateFlow(false)
    fun setUnlimitedWordQuota(unlimited: Boolean) {
        _isUnlimitedWordQuota.value = unlimited
    }

    val wordUsageState: StateFlow<WordUsageSnapshot> =
        (wordUsageManager?.snapshotFlow ?: flowOf(WordUsageSnapshot()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), WordUsageSnapshot())

    fun checkAndResetExpiredWordUsage() {
        if (_isUnlimitedWordQuota.value) return
        val mgr = wordUsageManager ?: return
        viewModelScope.launch {
            if (mgr.resetIfExpired()) {
                _bannerMessage.value = "Kuota kata AI telah direset otomatis (siklus 3 jam)."
            }
        }
    }

    private suspend fun checkAiWordQuotaBeforeRun(): Boolean {
        if (_isUnlimitedWordQuota.value) return true
        val mgr = wordUsageManager ?: return true
        val snap = mgr.getOrResetSnapshot()
        if (snap.isLimitReached()) {
            _bannerMessage.value = "Kuota kata AI 3 jam tercapai (${snap.usedWords}/${snap.limitWords}). ${snap.formatCountdown()}."
            return false
        }
        return true
    }

    private suspend fun recordAiWords(text: String) {
        if (_isUnlimitedWordQuota.value) return
        val mgr = wordUsageManager ?: return
        val words = WordUsageManager.countWords(text)
        if (words > 0L) mgr.recordWords(words)
    }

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

    private fun normalizeDocForTemplate(doc: AcademicDocument, email: String): AcademicDocument = when {
        com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(doc.campusTemplate) ->
            com.example.data.model.AcademicTemplateCatalogHelper.enforceDefaults(doc.campusTemplate, doc, email)
        com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(doc.campusTemplate) ->
            com.example.data.model.LaporanPenelitianHelper.enforceDefaults(doc, email)
        com.example.data.model.IazMakalahHelper.isIazMakalahTemplateId(doc.campusTemplate) ->
            com.example.data.model.IazMakalahHelper.enforceDefaults(doc, email)
        com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisap(doc) ->
            com.example.data.model.AbdiUnisapJournalHelper.enforceDefaults(doc, email)
        com.example.data.model.IchesJournalHelper.isIches(doc) ->
            com.example.data.model.IchesJournalHelper.enforceDefaults(doc, email)
        com.example.data.model.BaitulHikmahJournalHelper.isBaitulHikmahTemplate(doc) ->
            com.example.data.model.BaitulHikmahJournalHelper.enforceDefaults(doc, email)
        else -> doc
    }

    private fun isDocxZipBytes(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()

    fun createNewDocument(doc: AcademicDocument, onCreated: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                val email = (profileState.value as? UiState.Success)?.data?.email.orEmpty()
                val normalized = normalizeDocForTemplate(doc, email)
                val docId = repository.createDocumentWithSections(currentUserId, normalized)
                _selectedDocId.value = docId
                _bannerMessage.value = when {
                    com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(normalized.campusTemplate) ->
                        "${com.example.data.model.AcademicTemplateCatalogHelper.displayNameFor(normalized.campusTemplate)} berhasil dibuat."
                    com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(normalized) ->
                        "${com.example.data.model.LaporanPenelitianHelper.DISPLAY_NAME} berhasil dibuat."
                    com.example.data.model.IazMakalahHelper.isIazMakalah(normalized) ->
                        "Makalah Wajib Institut KH. Abu Zairi berhasil dibuat."
                    com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisap(normalized) ->
                        "Artikel ABDI UNISAP berhasil dibuat."
                    com.example.data.model.IchesJournalHelper.isIches(normalized) ->
                        "Artikel ICHES berhasil dibuat."
                    com.example.data.model.BaitulHikmahJournalHelper.isBaitulHikmahTemplate(normalized) ->
                        "Jurnal Baitul Hikmah (Institut KH Abu Zairi) berhasil dibuat."
                    else ->
                        "Naskah ${normalized.parsedDocType.shortLabel} berhasil dibuat."
                }
                onCreated()
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal membuat naskah.") }
        }
    }

    fun createDocumentWithInitialText(doc: AcademicDocument, initialContent: String, onCreated: () -> Unit) {
        viewModelScope.launch {
            runCatching {
                val email = (profileState.value as? UiState.Success)?.data?.email.orEmpty()
                val normalized = normalizeDocForTemplate(doc, email)
                val docId = repository.createDocumentWithSections(currentUserId, normalized)
                if (initialContent.isNotBlank()) {
                    val secs = repository.getSectionsOnce(currentUserId, docId)
                    val targetSec = secs.firstOrNull { it.sectionTitle.contains("Latar Belakang", true) } ?: secs.firstOrNull()
                    if (targetSec != null) {
                        repository.saveSection(currentUserId, docId, targetSec.id, initialContent.trim(), false)
                        _selectedSectionId.value = targetSec.id
                    }
                }
                _selectedDocId.value = docId
                _bannerMessage.value = "Draf baru berhasil dibuat dari Deo AI."
                onCreated()
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal membuat draf baru dari AI.") }
        }
    }

    fun createDocumentWithMappedSections(
        result: com.example.data.ai.TemplateCopyResult,
        templateName: String,
        context: Context? = null,
        templateBytes: ByteArray? = null,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            runCatching {
                val profile = (profileState.value as? UiState.Success)?.data
                val resolvedCampusTemplate = result.campusTemplateId.trim().ifBlank {
                    if (templateName.isNotBlank()) "CUSTOM_UPLOAD" else "SN-Dikti"
                }
                val isOfficialBuiltin = result.campusTemplateId.isNotBlank() &&
                    !result.campusTemplateId.equals("CUSTOM_UPLOAD", ignoreCase = true)

                val combinedCourse = buildList {
                    if (result.coAuthors.isNotBlank()) add(result.coAuthors.trim())
                    if (result.researchDuration.isNotBlank()) add("Lama: ${result.researchDuration.trim()}")
                    if (result.researchCost.isNotBlank()) add("Biaya: ${result.researchCost.trim()}")
                }.joinToString("; ")

                val rawDoc = AcademicDocument(
                    userId = currentUserId,
                    docType = result.docType,
                    title = result.docTitle.ifBlank { "Dokumen Hasil Template" },
                    courseName = combinedCourse,
                    authorName = result.authorName.ifBlank { profile?.displayName.orEmpty() },
                    authorEmail = result.authorEmail.ifBlank { profile?.email.orEmpty() },
                    nim = result.authorIdNumber.ifBlank { profile?.nim.orEmpty() },
                    lecturerName = result.lecturerName,
                    faculty = result.faculty,
                    campusName = result.campusName.ifBlank { profile?.university.orEmpty() },
                    studyProgram = result.studyProgram.ifBlank { profile?.studyProgram.orEmpty() },
                    year = result.year.ifBlank { "2026" },
                    campusTemplate = resolvedCampusTemplate,
                    fontName = result.fontName.ifBlank { "Times New Roman" },
                    fontSizePt = result.fontSizePt.coerceIn(10L, 14L),
                    lineSpacing = result.lineSpacing.coerceIn(1.0, 2.5),
                    marginTopCm = result.marginTopCm.coerceIn(1.0, 6.0),
                    marginLeftCm = result.marginLeftCm.coerceIn(1.0, 6.0),
                    marginRightCm = result.marginRightCm.coerceIn(1.0, 6.0),
                    marginBottomCm = result.marginBottomCm.coerceIn(1.0, 6.0),
                    journalColumns = result.journalColumns.coerceIn(1L, 2L),
                    customTemplateAttached = !isOfficialBuiltin && templateName.isNotBlank(),
                    customTemplateName = templateName.take(150),
                    includeKataPengantar = result.sections.any { it.sectionTitle.contains("Kata Pengantar", true) }
                )
                val normalizedDoc = normalizeDocForTemplate(rawDoc, profile?.email.orEmpty())
                val triples = result.sections.map { Triple(it.chapterGroup, it.sectionTitle, it.content) }
                val docId = repository.createDocumentWithCustomSections(currentUserId, normalizedDoc, triples)

                if (context != null && !isOfficialBuiltin && templateBytes != null && isDocxZipBytes(templateBytes)) {
                    runCatching {
                        val dir = File(context.filesDir, "templates").apply { mkdirs() }
                        File(dir, "tpl_${docId}.docx").writeBytes(templateBytes)
                    }
                }

                result.references.forEach { ref ->
                    runCatching {
                        repository.addReference(
                            currentUserId,
                            docId,
                            ReferenceItem(
                                title = ref.title.ifBlank { ref.rawCitation }.take(300),
                                authors = ref.authors.ifBlank { "Penulis Tidak Tercantum" }.take(250),
                                year = ref.year.ifBlank { "2024" }.take(16),
                                journalName = ref.journalName.take(200),
                                publisherCity = ref.publisherCity.take(120),
                                volume = ref.volume.take(30),
                                issue = ref.issue.take(30),
                                pages = ref.pages.take(40),
                                doi = ref.doi.take(120),
                                doiVerified = false,
                                sourceDb = "Salin Template AI"
                            )
                        )
                    }
                }

                _selectedDocId.value = docId
                _selectedSectionId.value = "sec_0"
                _bannerMessage.value = if (result.references.isNotEmpty()) {
                    "Artikel berhasil disalin ke template (${result.references.size} pustaka ditambahkan)!"
                } else {
                    "Artikel berhasil disalin & dirapikan ke template!"
                }
                onCreated(docId)
            }.onFailure { _bannerMessage.value = readableFirestoreMessage(it, "Gagal menyimpan dokumen hasil template.") }
        }
    }

    fun updateDocumentMetadata(doc: AcademicDocument) {
        viewModelScope.launch {
            runCatching {
                val email = (profileState.value as? UiState.Success)?.data?.email.orEmpty()
                val normalized = normalizeDocForTemplate(doc, email)
                repository.updateDocumentMetadata(currentUserId, normalized)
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
                        directQuote = item.fullAbstract.ifBlank { item.abstractSnippet }, quotePageNote = item.quotePageNote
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
            if (!checkAiWordQuotaBeforeRun()) {
                val snap = wordUsageState.value
                _draftAiState.value = AiTaskState.Error("Kuota kata AI 3 jam tercapai. ${snap.formatCountdown()}.")
                return@launch
            }
            _draftAiState.value = AiTaskState.Loading("Menyusun ${section.sectionTitle}...")
            try {
                val allSecs = sectionsState.value
                val latarBelakangText = allSecs.firstOrNull {
                    it.sectionTitle.contains("latar belakang", ignoreCase = true)
                }?.content.orEmpty()
                val rumusanText = allSecs.firstOrNull {
                    it.sectionTitle.contains("rumusan masalah", ignoreCase = true)
                }?.content.orEmpty()
                val bab2Summary = allSecs.filter {
                    it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) || it.sectionTitle.trim().startsWith("2.")
                }.filter { it.content.isNotBlank() }.joinToString("\n\n") {
                    "${it.sectionTitle}: ${it.content.take(750)}"
                }
                val alignedInstruction = buildAlignedSectionInstruction(
                    docType = doc.parsedDocType,
                    section = section,
                    latarBelakangText = latarBelakangText,
                    rumusanText = rumusanText,
                    bab2Summary = bab2Summary,
                    baseExtra = instruction.ifBlank { "Lengkapi secara sistematis, ilmiah, dan mudah dipahami mahasiswa." }
                )
                var latest = ""
                aiRepository.streamSectionDraft(doc, section, referencesState.value, alignedInstruction).collect {
                    latest = it
                    _draftAiState.value = AiTaskState.Streaming("Menulis EYD V...", it)
                }
                val finalOutput = when {
                    doc.parsedDocType == DocumentType.MAKALAH ->
                        com.example.data.model.IazMakalahHelper.sanitizeSectionForPedoman(section.sectionTitle, latest)
                    com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(doc) ->
                        com.example.data.model.LaporanPenelitianHelper.stripLeadingDuplicateTitle(section.sectionTitle, latest)
                    else -> latest
                }
                if (finalOutput.isNotBlank()) {
                    recordAiWords(finalOutput)
                    _draftAiState.value = AiTaskState.Success(finalOutput)
                    repository.saveSection(currentUserId, doc.id, section.id, finalOutput, false)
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
            if (!checkAiWordQuotaBeforeRun()) {
                val snap = wordUsageState.value
                _draftAiState.value = AiTaskState.Error("Kuota kata AI 3 jam tercapai. ${snap.formatCountdown()}.")
                return@launch
            }
            _draftAiState.value = AiTaskState.Loading("Menyusun seluruh naskah otomatis...")
            try {
                val workingSections = sections.toMutableList()
                var latarBelakangText = workingSections.firstOrNull {
                    it.sectionTitle.contains("latar belakang", ignoreCase = true)
                }?.content.orEmpty()
                var rumusanText = workingSections.firstOrNull {
                    it.sectionTitle.contains("rumusan masalah", ignoreCase = true)
                }?.content.orEmpty()
                var idx = 0
                var expandedMakalah = false

                while (idx < workingSections.size) {
                    val sec = workingSections[idx]
                    if (!doc.includeKataPengantar && sec.sectionTitle.contains("kata pengantar", ignoreCase = true)) {
                        idx++
                        continue
                    }
                    if ((com.example.data.model.IazMakalahHelper.isIazMakalah(doc) &&
                            com.example.data.model.IazMakalahHelper.isLampiranSection(sec)) ||
                        (com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(doc) &&
                            com.example.data.model.LaporanPenelitianHelper.isLampiranSection(sec))
                    ) {
                        idx++
                        continue
                    }
                    _draftAiState.value = AiTaskState.Loading("Menulis ${sec.sectionTitle}...")
                    val bab2Summary = workingSections.filter {
                        it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) || it.sectionTitle.trim().startsWith("2.")
                    }.filter { it.content.isNotBlank() }.joinToString("\n\n") {
                        "${it.sectionTitle}: ${it.content.take(750)}"
                    }
                    val alignedInstruction = buildAlignedSectionInstruction(
                        docType = doc.parsedDocType,
                        section = sec,
                        latarBelakangText = latarBelakangText,
                        rumusanText = rumusanText,
                        bab2Summary = bab2Summary,
                        baseExtra = "Lengkapi secara mendalam, runtut, dan saling terhubung."
                    )
                    var latest = ""
                    aiRepository.streamSectionDraft(
                        doc,
                        sec,
                        referencesState.value,
                        alignedInstruction
                    ).collect {
                        latest = it
                        _draftAiState.value = AiTaskState.Streaming(sec.sectionTitle, it)
                    }
                    val finalOutput = when {
                        doc.parsedDocType == DocumentType.MAKALAH ->
                            com.example.data.model.IazMakalahHelper.sanitizeSectionForPedoman(sec.sectionTitle, latest)
                        com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(doc) ->
                            com.example.data.model.LaporanPenelitianHelper.stripLeadingDuplicateTitle(sec.sectionTitle, latest)
                        else -> latest
                    }
                    if (finalOutput.isNotBlank()) {
                        recordAiWords(finalOutput)
                        repository.saveSection(currentUserId, doc.id, sec.id, finalOutput, true)
                        workingSections[idx] = sec.copy(content = finalOutput, completed = true)

                        if (sec.sectionTitle.contains("latar belakang", ignoreCase = true)) {
                            latarBelakangText = finalOutput
                        }
                        if (doc.parsedDocType == DocumentType.MAKALAH &&
                            sec.sectionTitle.contains("rumusan masalah", ignoreCase = true) &&
                            !expandedMakalah
                        ) {
                            rumusanText = finalOutput
                            val subheadings = MakalahStructureHelper.buildDiscussionSubheadings(finalOutput)
                            if (subheadings.isNotEmpty()) {
                                val nextList = rebuildMakalahSectionsWithSubheadings(
                                    current = workingSections,
                                    subheadings = subheadings,
                                    docId = doc.id,
                                    uid = currentUserId
                                )
                                val persisted = repository.replaceDocumentSections(currentUserId, doc.id, nextList)
                                workingSections.clear()
                                workingSections.addAll(persisted)
                                expandedMakalah = true
                            }
                        }
                    }
                    idx++
                    if (idx < workingSections.size) {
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

    private fun buildAlignedSectionInstruction(
        docType: DocumentType,
        section: DocumentSection,
        latarBelakangText: String,
        rumusanText: String,
        bab2Summary: String,
        baseExtra: String
    ): String {
        if (docType != DocumentType.MAKALAH) return baseExtra
        val lower = section.sectionTitle.lowercase()
        return when {
            lower.contains("rumusan masalah") && latarBelakangText.isNotBlank() ->
                "$baseExtra\nSusun pertanyaan yang selaras langsung dengan konteks 1.1 Latar Belakang berikut (TANPA sitasi pada pertanyaan):\n${latarBelakangText.take(1200)}"
            (lower.contains("tujuan penulisan") || lower.contains("tujuan penelitian")) && rumusanText.isNotBlank() ->
                "$baseExtra\nSelaraskan 1-banding-1 dengan poin 1.2 Rumusan Masalah berikut (TANPA sitasi):\n$rumusanText"
            (section.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) || section.sectionTitle.trim().startsWith("2.")) && rumusanText.isNotBlank() ->
                "$baseExtra\nFokus bahas subbab \"${section.sectionTitle}\" untuk menjawab poin terkait pada 1.2 Rumusan Masalah secara sistematis & logis:\n$rumusanText"
            lower.contains("kesimpulan") -> buildString {
                append(baseExtra)
                if (rumusanText.isNotBlank()) append("\nJawab seluruh poin 1.2 Rumusan Masalah berikut:\n$rumusanText")
                if (bab2Summary.isNotBlank()) append("\nRangkum hanya dari temuan BAB II berikut (JANGAN tambah pembahasan baru atau sitasi):\n${bab2Summary.take(2200)}")
            }
            else -> baseExtra
        }
    }

    private fun rebuildMakalahSectionsWithSubheadings(
        current: List<DocumentSection>,
        subheadings: List<String>,
        docId: String,
        uid: String
    ): List<DocumentSection> {
        val existingBab2Group = current.firstOrNull {
            it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true)
        }?.chapterGroup?.ifBlank { "BAB II PEMBAHASAN" } ?: "BAB II PEMBAHASAN"
        val beforeBab2 = current.filter {
            !it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) &&
                !it.chapterGroup.contains("PENUTUP", ignoreCase = true) &&
                !com.example.data.model.IazMakalahHelper.isLampiranSection(it)
        }
        val bab3 = current.filter { it.chapterGroup.contains("PENUTUP", ignoreCase = true) }
        val lampiran = current.filter { com.example.data.model.IazMakalahHelper.isLampiranSection(it) }
        val newBab2 = subheadings.map { heading ->
            DocumentSection(
                userId = uid,
                docId = docId,
                chapterGroup = existingBab2Group,
                sectionTitle = heading,
                content = "",
                wordCount = 0L,
                completed = false
            )
        }
        return (beforeBab2 + newBab2 + bab3 + lampiran).mapIndexed { i, s ->
            s.copy(orderIndex = i.toLong())
        }
    }

    fun openElicitReportViewer() {
        _elicitState.value = _elicitState.value.copy(showReportViewer = true)
    }

    fun closeElicitReportViewer() {
        _elicitState.value = _elicitState.value.copy(showReportViewer = false)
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
            stage = when {
                current.reportSections.any { it.content.isNotBlank() } -> ElicitStage.DONE
                current.foundResults.isNotEmpty() -> ElicitStage.REVIEW_REFS
                else -> ElicitStage.IDLE
            },
            statusText = "Proses dihentikan. Anda dapat melanjutkan atau mengubah pilihan sumber."
        )
    }

    fun toggleElicitResultSelection(key: String) {
        val current = _elicitState.value
        val next = current.selectedKeys.toMutableSet().apply {
            if (!add(key)) remove(key)
        }
        _elicitState.value = current.copy(selectedKeys = next)
    }

    fun handleElicitPrompt(
        rawPrompt: String,
        fallbackDocType: DocumentType,
        citationStyle: CitationStyle,
        sourceFilter: AcademicSourceFilter,
        targetCount: Int,
        campusName: String,
        reviewFirst: Boolean,
        journalTemplateId: String = com.example.data.model.IazMakalahHelper.TEMPLATE_ID,
        metadataDoc: AcademicDocument? = null,
        includeKataPengantar: Boolean = metadataDoc?.includeKataPengantar ?: true,
        citationMode: CitationMode = metadataDoc?.parsedCitationMode ?: CitationMode.IN_TEXT,
        isDosenOrAdmin: Boolean = false
    ) {
        val trimmed = rawPrompt.trim()
        if (trimmed.length < 4) return

        val requestedTemplateId = metadataDoc?.campusTemplate?.takeIf { it.isNotBlank() } ?: journalTemplateId
        if (com.example.data.model.AcademicTemplateCatalogHelper.isDosenOnlyTemplateId(requestedTemplateId) && !isDosenOrAdmin) {
            _elicitState.value = ElicitPipelineState(
                stage = ElicitStage.ERROR,
                rawPrompt = trimmed,
                errorMessage = "Template Wajib IAZ RPS OBE hanya dapat disusun oleh akun Dosen, Founder, atau Admin."
            )
            return
        }

        val current = _elicitState.value
        val lower = trimmed.lowercase()
        val looksLikeNewPaper = current.createdDocId.isBlank() ||
            lower.startsWith("buatkan") ||
            lower.startsWith("buat ") ||
            lower.startsWith("susunkan") ||
            lower.contains("judul baru") ||
            lower.contains("makalah baru") ||
            lower.contains("jurnal baru") ||
            lower.contains("laporan baru") ||
            lower.contains("laporan penelitian") ||
            lower.contains("laporan pkm") ||
            lower.contains("proposal skripsi") ||
            lower.contains("proposal penelitian") ||
            lower.contains("proposal pkm") ||
            lower.contains("rps ")

        if (!looksLikeNewPaper && current.createdDocId.isNotBlank() && current.savedReferences.isNotEmpty()) {
            refineElicitReport(trimmed)
            return
        }

        val rawParsed = parseElicitPrompt(trimmed, fallbackDocType)
        val isCatalogMeta = metadataDoc != null &&
            com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(metadataDoc.campusTemplate)
        val isCatalogParam = com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(requestedTemplateId)
        val isLaporanMeta = metadataDoc != null && com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(metadataDoc)
        val effectiveTemplateId = when {
            isCatalogMeta -> metadataDoc!!.campusTemplate.trim()
            isCatalogParam -> requestedTemplateId.trim()
            rawParsed.detectedDocType == DocumentType.SKRIPSI &&
                !com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(journalTemplateId) ->
                com.example.data.model.LaporanPenelitianHelper.TEMPLATE_ID
            else -> journalTemplateId
        }
        val parsed = when {
            isCatalogMeta -> rawParsed.copy(
                cleanTitle = metadataDoc!!.title.trim().ifBlank { rawParsed.cleanTitle },
                detectedDocType = DocumentType.SKRIPSI
            )
            isCatalogParam -> rawParsed.copy(
                detectedDocType = DocumentType.SKRIPSI
            )
            isLaporanMeta -> rawParsed.copy(
                cleanTitle = metadataDoc!!.title.trim().ifBlank { rawParsed.cleanTitle },
                detectedDocType = DocumentType.SKRIPSI
            )
            metadataDoc != null && com.example.data.model.IazMakalahHelper.isIazMakalah(metadataDoc) -> rawParsed.copy(
                cleanTitle = metadataDoc.title.trim().ifBlank { rawParsed.cleanTitle },
                detectedDocType = DocumentType.MAKALAH
            )
            else -> rawParsed
        }
        elicitPendingCampus = campusName
        elicitPendingStyle = citationStyle
        elicitPendingDocType = parsed.detectedDocType
        elicitPendingJournalTemplate = effectiveTemplateId
        elicitPendingMetadataDoc = metadataDoc
        elicitPendingIncludeKataPengantar = metadataDoc?.includeKataPengantar ?: includeKataPengantar
        elicitPendingCitationMode = metadataDoc?.parsedCitationMode ?: citationMode

        val userMsg = ElicitChatMessage(
            id = "u_${System.currentTimeMillis()}",
            role = ElicitMessageRole.USER,
            text = trimmed
        )

        elicitJob?.cancel()
        elicitJob = viewModelScope.launch {
            if (!checkAiWordQuotaBeforeRun()) {
                val snap = wordUsageState.value
                _elicitState.value = ElicitPipelineState(
                    stage = ElicitStage.ERROR,
                    rawPrompt = trimmed,
                    cleanTitle = parsed.cleanTitle,
                    docType = parsed.detectedDocType,
                    citationStyle = citationStyle,
                    messages = listOf(
                        userMsg,
                        ElicitChatMessage(
                            id = "a_quota_${System.currentTimeMillis()}",
                            role = ElicitMessageRole.ASSISTANT,
                            text = "Kuota kata AI 3 jam tercapai. ${snap.formatCountdown()}."
                        )
                    ),
                    errorMessage = "Kuota kata AI 3 jam tercapai. ${snap.formatCountdown()}."
                )
                return@launch
            }

            val initialBatches = buildElicitSearchBatches(parsed.cleanTitle, sourceFilter)
            val keywords = extractAcademicKeywords(parsed.cleanTitle)
            val isCatalogRun = com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(effectiveTemplateId)
            val isRpsObeRun = com.example.data.model.AcademicTemplateCatalogHelper.isRpsObeTemplateId(effectiveTemplateId)
            val isLaporanPenelitianRun = !isCatalogRun && parsed.detectedDocType == DocumentType.SKRIPSI &&
                com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(effectiveTemplateId)
            val isIazMakalahRun = parsed.detectedDocType == DocumentType.MAKALAH &&
                com.example.data.model.IazMakalahHelper.isIazMakalahTemplateId(effectiveTemplateId)
            val isAbdiRun = parsed.detectedDocType == DocumentType.JURNAL &&
                com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(effectiveTemplateId)
            val isIchesRun = parsed.detectedDocType == DocumentType.JURNAL &&
                com.example.data.model.IchesJournalHelper.isIchesTemplateId(effectiveTemplateId)
            val effectiveCitationStyle = if (parsed.detectedDocType == DocumentType.JURNAL || isIazMakalahRun || isLaporanPenelitianRun || isCatalogRun) CitationStyle.APA7 else citationStyle
            val docTypeLabel = when {
                isCatalogRun -> com.example.data.model.AcademicTemplateCatalogHelper.displayNameFor(effectiveTemplateId)
                isLaporanPenelitianRun -> "Laporan Penelitian (STIS / LP2M)"
                isIazMakalahRun -> "makalah wajib Institut KH. Abu Zairi"
                parsed.detectedDocType == DocumentType.MAKALAH -> "makalah (tanpa Abstrak)"
                isAbdiRun -> "artikel ABDI UNISAP (Pengabdian Masyarakat)"
                isIchesRun -> "artikel ICHES Conference"
                else -> "artikel Jurnal Baitul Hikmah (Institut KH Abu Zairi)"
            }
            val layoutNote = when {
                isRpsObeRun -> "Template Wajib IAZ · Khusus Dosen · Kontrak, CPMK, Matriks 16 Mg (100%), Rubrik & RTM"
                isCatalogRun -> "Template Wajib Institut KH. Abu Zairi · APA 7 · Tabel & Struktur Resmi"
                isLaporanPenelitianRun -> "Template Laporan Penelitian STIS/LP2M · Cover Tim Peneliti, Pengesahan, BAB I–VI & APA 7"
                isIazMakalahRun -> "Template Wajib Makalah IAZ · Cover, Kata Pengantar, Daftar Isi & BAB I-III"
                isAbdiRun -> "Template ABDI UNISAP · Times New Roman 11 pt · Abstrak ID 150–200 kata · APA 7"
                isIchesRun -> "Template ICHES · Cambria 12 pt · Abstract EN/ID 150–200 kata · Innote APA"
                parsed.detectedDocType == DocumentType.JURNAL -> "Template wajib Jurnal Baitul Hikmah · APA 7 · Abstract EN/ID"
                else -> "Bahasa baku EYD V · Format A4 (4-3-3-3 cm)"
            }

            val initialSteps = listOf(
                ElicitAgentStep(
                    id = "plan",
                    title = "Memahami topik & menyusun kueri dwibahasa",
                    detail = "Merumuskan judul \"${parsed.cleanTitle}\" dan kueri pencarian akademik EN/ID",
                    status = ElicitStepStatus.ACTIVE
                ),
                ElicitAgentStep(
                    id = "search",
                    title = "Mengumpulkan bukti ilmiah",
                    detail = "Mencari lintas OpenAlex, Semantic Scholar, Crossref & SINTA/ID",
                    status = ElicitStepStatus.PENDING
                ),
                ElicitAgentStep(
                    id = "screen",
                    title = "Menyaring & menyimpan sumber terverifikasi",
                    detail = "Memprioritaskan DOI aktif, abstrak lengkap & jumlah sitasi tinggi",
                    status = ElicitStepStatus.PENDING
                ),
                ElicitAgentStep(
                    id = "matrix",
                    title = "Mengekstrak matriks perbandingan studi",
                    detail = "Merangkum metode, sampel, dan temuan utama dari abstrak asli",
                    status = ElicitStepStatus.PENDING
                ),
                ElicitAgentStep(
                    id = "write",
                    title = "Merangkai laporan dengan sitasi sumber",
                    detail = layoutNote,
                    status = ElicitStepStatus.PENDING
                )
            )

            _elicitState.value = ElicitPipelineState(
                stage = ElicitStage.THINKING,
                rawPrompt = trimmed,
                cleanTitle = parsed.cleanTitle,
                docType = parsed.detectedDocType,
                journalTemplateId = effectiveTemplateId,
                citationStyle = effectiveCitationStyle,
                keywordsUsed = keywords,
                searchBatches = initialBatches,
                totalSearches = initialBatches.size,
                agentSteps = initialSteps,
                messages = listOf(userMsg),
                statusText = "Menyusun $docTypeLabel untuk \"${parsed.cleanTitle}\"..."
            )

            try {
                // Step 1: AI bilingual academic query expansion (graceful fallback if unavailable)
                val expandedQueries = aiRepository.expandAcademicQueries(parsed.cleanTitle)
                val batches = buildElicitSearchBatches(parsed.cleanTitle, sourceFilter, expandedQueries)

                updateElicitStep(
                    stepId = "plan",
                    status = ElicitStepStatus.DONE,
                    detail = if (expandedQueries.isNotEmpty()) {
                        "Judul ditetapkan & ${expandedQueries.size} kueri dwibahasa siap (${parsed.detectedDocType.shortLabel})"
                    } else {
                        "Judul ditetapkan: \"${parsed.cleanTitle}\" (${parsed.detectedDocType.shortLabel})"
                    }
                )
                updateElicitStep(
                    stepId = "search",
                    status = ElicitStepStatus.ACTIVE,
                    detail = "Menjalankan ${batches.size} pencarian paralel lintas 4 sumber..."
                )
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.SEARCHING_REFS,
                    searchBatches = batches,
                    totalSearches = batches.size
                )

                // Step 2: Run multi-search batches in parallel
                val pool = mutableListOf<AcademicSearchResult>()
                val mutableBatches = batches.toMutableList()
                val batchResults = coroutineScope {
                    batches.mapIndexed { idx, batch ->
                        async {
                            val found = searchRepository.search(batch.query, batch.filter)
                            idx to found
                        }
                    }.awaitAll()
                }
                batchResults.forEachIndexed { orderIdx, (idx, found) ->
                    pool += found
                    mutableBatches[idx] = batches[idx].copy(foundCount = found.size, done = true)
                    val uniqueCount = pool.distinctBy { elicitResultKey(it) }.size
                    _elicitState.value = _elicitState.value.copy(
                        searchBatches = mutableBatches.toList(),
                        completedSearches = orderIdx + 1,
                        totalScreenedCount = pool.size,
                        statusText = "Pencarian ${orderIdx + 1}/${batches.size} selesai · Menyaring $uniqueCount sumber unik..."
                    )
                }

                val ranked = pool
                    .groupBy { elicitResultKey(it) }
                    .values
                    .map { grp ->
                        grp.maxByOrNull {
                            (if (it.doiVerified) 4 else 0) +
                                (if (it.fullAbstract.length >= 120) 4 else 0) +
                                (if (it.openAccessPdfUrl.isNotBlank()) 1 else 0)
                        } ?: grp.first()
                    }
                    .sortedByDescending { item ->
                        val isRecent10Y = com.example.data.model.BaitulHikmahJournalHelper.isWithinLastYears(item.year)
                        val isPrimaryJournal = item.journalName.isNotBlank() && item.doiVerified
                        (if (item.doiVerified) 40 else 0) +
                            (if (isPrimaryJournal && parsed.detectedDocType == DocumentType.JURNAL) 22 else 0) +
                            (if (item.fullAbstract.length >= 120) 35 else if (item.abstractSnippet.isNotBlank() && !item.abstractSnippet.contains("belum tersedia", ignoreCase = true)) 15 else 0) +
                            (if (item.openAccessPdfUrl.isNotBlank()) 10 else 0) +
                            (if (isRecent10Y) 24 else 0) +
                            (if ((item.year.toIntOrNull() ?: 0) >= 2020) 8 else 0) +
                            (if (item.pages.isNotBlank()) 4 else 0) +
                            minOf(item.citationCount / 5, 25)
                    }
                    .take(
                        if (parsed.detectedDocType == DocumentType.JURNAL || isLaporanPenelitianRun) {
                            targetCount.coerceIn(com.example.data.model.BaitulHikmahJournalHelper.MIN_REFERENCES, 24)
                        } else {
                            targetCount.coerceIn(4, 15)
                        }
                    )

                if (ranked.isEmpty() && !isRpsObeRun) {
                    updateElicitStep("search", ElicitStepStatus.ERROR, "Tidak ditemukan sumber relevan.")
                    _elicitState.value = _elicitState.value.copy(
                        stage = ElicitStage.ERROR,
                        errorMessage = "Belum ditemukan referensi ilmiah asli dari OpenAlex, Semantic Scholar, Crossref, maupun SINTA. Coba perpendek judul atau gunakan kata kunci yang lebih umum."
                    )
                    return@launch
                }

                updateElicitStep(
                    stepId = "search",
                    status = ElicitStepStatus.DONE,
                    detail = "Selesai ${batches.size} pencarian · ${pool.size} kandidat disaring (${ranked.count { it.citationCount > 0 }} berdata sitasi)"
                )

                val selectedKeys = ranked.map { elicitResultKey(it) }.toSet()
                if (reviewFirst) {
                    updateElicitStep(
                        stepId = "screen",
                        status = ElicitStepStatus.ACTIVE,
                        detail = "Menunggu konfirmasi pilihan (${ranked.size} referensi terbaik)"
                    )
                    _elicitState.value = _elicitState.value.copy(
                        stage = ElicitStage.REVIEW_REFS,
                        foundResults = ranked,
                        selectedKeys = selectedKeys,
                        statusText = "${ranked.size} referensi asli siap ditinjau. Ketuk Susun untuk menulis laporan."
                    )
                    return@launch
                }

                executeElicitWritePhase(
                    cleanTitle = parsed.cleanTitle,
                    docType = parsed.detectedDocType,
                    citationStyle = citationStyle,
                    campusName = campusName,
                    chosenResults = ranked,
                    journalTemplateId = effectiveTemplateId
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                com.example.data.firebase.handleFirestoreError(
                    e,
                    com.example.data.firebase.OperationType.WRITE,
                    "users/$currentUserId/documents"
                )
                val msg = readableFirestoreMessage(e, "Proses riset otomatis terhenti.")
                val markedSteps = _elicitState.value.agentSteps.map { st ->
                    if (st.status == ElicitStepStatus.ACTIVE) st.copy(status = ElicitStepStatus.ERROR, detail = msg) else st
                }
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.ERROR,
                    agentSteps = markedSteps,
                    errorMessage = msg
                )
            }
        }
    }

    fun proceedSelectedElicitRefs(campusName: String) {
        val current = _elicitState.value
        val chosen = current.foundResults.filter { elicitResultKey(it) in current.selectedKeys }
        if (chosen.isEmpty()) {
            _bannerMessage.value = "Pilih minimal 1 referensi terlebih dahulu."
            return
        }
        elicitJob?.cancel()
        elicitJob = viewModelScope.launch {
            try {
                executeElicitWritePhase(
                    cleanTitle = current.cleanTitle.ifBlank { current.rawPrompt },
                    docType = current.docType,
                    citationStyle = current.citationStyle,
                    campusName = campusName.ifBlank { elicitPendingCampus },
                    chosenResults = chosen,
                    journalTemplateId = current.journalTemplateId.ifBlank { elicitPendingJournalTemplate }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                com.example.data.firebase.handleFirestoreError(
                    e,
                    com.example.data.firebase.OperationType.WRITE,
                    "users/$currentUserId/documents"
                )
                val msg = readableFirestoreMessage(e, "Gagal menyusun laporan.")
                val markedSteps = _elicitState.value.agentSteps.map { st ->
                    if (st.status == ElicitStepStatus.ACTIVE) st.copy(status = ElicitStepStatus.ERROR, detail = msg) else st
                }
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.ERROR,
                    agentSteps = markedSteps,
                    errorMessage = msg
                )
            }
        }
    }

    private suspend fun executeElicitWritePhase(
        cleanTitle: String,
        docType: DocumentType,
        citationStyle: CitationStyle,
        campusName: String,
        chosenResults: List<AcademicSearchResult>,
        journalTemplateId: String = com.example.data.model.BaitulHikmahJournalHelper.TEMPLATE_ID
    ) {
        val selectedKeys = chosenResults.map { elicitResultKey(it) }.toSet()
        val isJournal = docType == DocumentType.JURNAL
        val isCatalogTemplate = com.example.data.model.AcademicTemplateCatalogHelper.isInstitutionalCatalogId(journalTemplateId)
        val isRpsObe = com.example.data.model.AcademicTemplateCatalogHelper.isRpsObeTemplateId(journalTemplateId)
        val isLaporanPkm = journalTemplateId.trim() == com.example.data.model.AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID
        val isProposalSkripsi = journalTemplateId.trim() == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID
        val isProposalPenelitian = journalTemplateId.trim() == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID
        val isProposalPkm = journalTemplateId.trim() == com.example.data.model.AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID
        val isLaporanPenelitian = !isCatalogTemplate && docType == DocumentType.SKRIPSI &&
            com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(journalTemplateId)
        val isIazMakalah = docType == DocumentType.MAKALAH &&
            com.example.data.model.IazMakalahHelper.isIazMakalahTemplateId(journalTemplateId)
        val isAbdi = isJournal && com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(journalTemplateId)
        val isIches = isJournal && com.example.data.model.IchesJournalHelper.isIchesTemplateId(journalTemplateId)
        _elicitState.value = _elicitState.value.copy(
            stage = ElicitStage.CREATING_DOC,
            journalTemplateId = journalTemplateId,
            foundResults = chosenResults,
            selectedKeys = selectedKeys,
            statusText = when {
                isCatalogTemplate -> "Menyiapkan ${com.example.data.model.AcademicTemplateCatalogHelper.displayNameFor(journalTemplateId)}..."
                isLaporanPenelitian -> "Menyiapkan Template Laporan Penelitian (STIS / LP2M)..."
                isIazMakalah -> "Menyiapkan Template Wajib Makalah Institut KH. Abu Zairi..."
                isAbdi -> "Menyiapkan Template ABDI UNISAP (Pengabdian Masyarakat)..."
                isIches -> "Menyiapkan Template ICHES (Cambria 12 pt, A/B/C/D)..."
                isJournal -> "Menyiapkan Template Wajib Jurnal Baitul Hikmah (Institut KH Abu Zairi)..."
                else -> "Menyiapkan naskah ${docType.shortLabel} (A4, margin 4-3-3-3 cm)..."
            }
        )
        updateElicitStep(
            stepId = "screen",
            status = ElicitStepStatus.ACTIVE,
            detail = "Menyimpan ${chosenResults.size} referensi terverifikasi ke Daftar Pustaka..."
        )

        val profile = (profileState.value as? UiState.Success)?.data
        val meta = elicitPendingMetadataDoc
        val rawNewDoc = AcademicDocument(
            docType = docType.name,
            title = cleanTitle,
            courseName = meta?.courseName?.takeIf { it.isNotBlank() }
                ?: if (isRpsObe) cleanTitle.replace(Regex("^(perangkat pembelajaran obe|rps)\\s*[—:-]?\\s*", RegexOption.IGNORE_CASE), "").trim().ifBlank { cleanTitle } else "",
            lecturerName = meta?.lecturerName?.takeIf { it.isNotBlank() }
                ?: if (isRpsObe) profile?.displayName.orEmpty() else "",
            authorName = meta?.authorName?.takeIf { it.isNotBlank() } ?: profile?.displayName.orEmpty(),
            authorEmail = meta?.authorEmail?.takeIf { it.isNotBlank() } ?: profile?.email.orEmpty(),
            nim = meta?.nim?.takeIf { it.isNotBlank() } ?: profile?.nim.orEmpty(),
            faculty = meta?.faculty.orEmpty(),
            studyProgram = meta?.studyProgram?.takeIf { it.isNotBlank() } ?: profile?.studyProgram.orEmpty(),
            year = meta?.year?.takeIf { it.isNotBlank() } ?: "2026",
            campusName = meta?.campusName?.takeIf { it.isNotBlank() }
                ?: campusName.trim().ifBlank { profile?.university.orEmpty() },
            campusTemplate = when {
                isCatalogTemplate -> journalTemplateId.trim()
                isLaporanPenelitian -> com.example.data.model.LaporanPenelitianHelper.TEMPLATE_ID
                isIazMakalah -> com.example.data.model.IazMakalahHelper.TEMPLATE_ID
                isJournal -> journalTemplateId
                else -> "SN-Dikti"
            },
            includeKataPengantar = when {
                isLaporanPkm || isLaporanPenelitian -> true
                isCatalogTemplate -> false
                else -> meta?.includeKataPengantar ?: elicitPendingIncludeKataPengantar
            },
            citationStyle = if (isIazMakalah || isJournal || isLaporanPenelitian || isCatalogTemplate) CitationStyle.APA7.name else citationStyle.name,
            citationMode = (meta?.parsedCitationMode ?: elicitPendingCitationMode).name,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            targetWords = when {
                isLaporanPenelitian -> com.example.data.model.LaporanPenelitianHelper.TARGET_WORDS_MIN
                isIazMakalah -> com.example.data.model.IazMakalahHelper.TARGET_WORDS_MIN
                isAbdi -> com.example.data.model.AbdiUnisapJournalHelper.TARGET_WORDS_MIN
                isIches -> com.example.data.model.IchesJournalHelper.TARGET_WORDS_MIN
                isJournal -> com.example.data.model.BaitulHikmahJournalHelper.TARGET_WORDS_MIN
                else -> 2800L
            }
        )
        val newDoc = when {
            isCatalogTemplate -> com.example.data.model.AcademicTemplateCatalogHelper.enforceDefaults(journalTemplateId.trim(), rawNewDoc, profile?.email.orEmpty())
            isLaporanPenelitian -> com.example.data.model.LaporanPenelitianHelper.enforceDefaults(rawNewDoc, profile?.email.orEmpty())
            isIazMakalah -> com.example.data.model.IazMakalahHelper.enforceDefaults(rawNewDoc, profile?.email.orEmpty())
            isAbdi -> com.example.data.model.AbdiUnisapJournalHelper.enforceDefaults(rawNewDoc, profile?.email.orEmpty())
            isIches -> com.example.data.model.IchesJournalHelper.enforceDefaults(rawNewDoc, profile?.email.orEmpty())
            isJournal -> com.example.data.model.BaitulHikmahJournalHelper.enforceDefaults(rawNewDoc, profile?.email.orEmpty())
            else -> rawNewDoc
        }
        val docId = repository.createDocumentWithSections(currentUserId, newDoc)
        val createdDoc = newDoc.copy(id = docId)
        _selectedDocId.value = docId

        _elicitState.value = _elicitState.value.copy(
            stage = ElicitStage.SAVING_REFS,
            createdDocId = docId
        )

        val savedRefs = mutableListOf<ReferenceItem>()
        val sourceMetaMap = mutableMapOf<String, AcademicSearchResult>()
        for (item in chosenResults) {
            val richAbstract = item.fullAbstract.ifBlank { item.abstractSnippet }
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
                directQuote = richAbstract,
                quotePageNote = item.quotePageNote
            )
            repository.addReference(currentUserId, docId, ref)
            savedRefs += ref
            sourceMetaMap[referenceSourceKey(ref)] = item
        }

        updateElicitStep(
            stepId = "screen",
            status = ElicitStepStatus.DONE,
            detail = "${savedRefs.size} referensi asli tersimpan (DOI & abstrak lengkap)"
        )

        // Step 4: Extract Elicit-style structured Evidence Matrix from real abstracts
        updateElicitStep(
            stepId = "matrix",
            status = ElicitStepStatus.ACTIVE,
            detail = "Mengekstrak metode, sampel & temuan inti dari ${savedRefs.size} abstrak..."
        )
        _elicitState.value = _elicitState.value.copy(
            stage = ElicitStage.EXTRACTING_MATRIX,
            savedReferences = savedRefs,
            sourceMetaByKey = sourceMetaMap.toMap(),
            statusText = "Menyusun matriks perbandingan studi dari ${savedRefs.size} sumber asli..."
        )
        val matrixRows = aiRepository.extractEvidenceMatrix(cleanTitle, savedRefs)
        updateElicitStep(
            stepId = "matrix",
            status = ElicitStepStatus.DONE,
            detail = if (matrixRows.isNotEmpty()) {
                "Matriks bukti siap (${matrixRows.size} studi dibandingkan)"
            } else {
                "Menggunakan ringkasan abstrak langsung (${savedRefs.size} studi)"
            }
        )

        val docSections = repository.getSectionsOnce(currentUserId, docId).toMutableList()
        _elicitState.value = _elicitState.value.copy(
            stage = ElicitStage.WRITING_SECTIONS,
            savedReferences = savedRefs,
            evidenceMatrix = matrixRows,
            sourceMetaByKey = sourceMetaMap.toMap(),
            reportSections = docSections.toList(),
            totalSections = docSections.size,
            completedSectionsCount = 0
        )

        val failed = mutableListOf<String>()
        var completed = 0
        var latarBelakangText = ""
        var rumusanText = ""
        var expandedMakalah = false
        var index = 0

        while (index < docSections.size) {
            val sec = docSections[index]
            if (!createdDoc.includeKataPengantar && sec.sectionTitle.contains("kata pengantar", ignoreCase = true)) {
                index++
                continue
            }
            val secLowerSkip = sec.sectionTitle.lowercase()
            if ((isIazMakalah && com.example.data.model.IazMakalahHelper.isLampiranSection(sec)) ||
                (isLaporanPenelitian && com.example.data.model.LaporanPenelitianHelper.isLampiranSection(sec)) ||
                (isCatalogTemplate && (
                    secLowerSkip.contains("lembar pengesahan") ||
                        secLowerSkip.contains("sk penetapan") ||
                        secLowerSkip.contains("surat keterangan layak seminar") ||
                        secLowerSkip == "a. judul"
                    ))
            ) {
                index++
                continue
            }
            updateElicitStep(
                stepId = "write",
                status = ElicitStepStatus.ACTIVE,
                detail = "Menulis ${sec.sectionTitle} (${index + 1}/${docSections.size})..."
            )
            _elicitState.value = _elicitState.value.copy(
                totalSections = docSections.size,
                currentSectionIndex = index + 1,
                currentSectionTitle = sec.sectionTitle,
                streamingSnippet = "",
                completedSectionsCount = completed,
                statusText = "Menulis ${sec.sectionTitle} (${index + 1}/${docSections.size})..."
            )
            try {
                val isJournalAbstract = docType == DocumentType.JURNAL &&
                    com.example.data.model.BaitulHikmahJournalHelper.isAbstractSection(sec)
                val isJournalIntro = docType == DocumentType.JURNAL &&
                    sec.sectionTitle.contains("pendahuluan", ignoreCase = true)
                val isJournalMethod = docType == DocumentType.JURNAL &&
                    sec.sectionTitle.contains("metode", ignoreCase = true)
                val isJournalDiscussion = docType == DocumentType.JURNAL &&
                    (sec.sectionTitle.contains("hasil", ignoreCase = true) || sec.sectionTitle.contains("pembahasan", ignoreCase = true))
                val isJournalConclusion = docType == DocumentType.JURNAL &&
                    (sec.sectionTitle.contains("kesimpulan", ignoreCase = true) || sec.sectionTitle.contains("simpulan", ignoreCase = true))
                val secLower = sec.sectionTitle.lowercase()
                val baseInstruction = when {
                    isRpsObe ->
                        "Susun bagian '${sec.sectionTitle}' sesuai Template Wajib Perangkat Pembelajaran & RPS OBE Institut KH. Abu Zairi untuk mata kuliah '${createdDoc.courseName.ifBlank { cleanTitle }}'. Pertahankan format tabel Markdown baku; untuk Matriks 16 Minggu WAJIB 16 baris dengan TOTAL BOBOT TEPAT 100%."
                    isLaporanPkm ->
                        "Susun bagian '${sec.sectionTitle}' sesuai Template Wajib Laporan Kegiatan PKM Institut KH. Abu Zairi (EYD V, tanpa mengulang judul, tanpa mengarang data lapangan/SK/nominal)."
                    isProposalSkripsi ->
                        "Susun bagian '${sec.sectionTitle}' sesuai Template Wajib Proposal Skripsi Institut KH. Abu Zairi (EYD V, sitasi APA 7 dari ${savedRefs.size} referensi terverifikasi, tanpa mengulang judul)."
                    isProposalPenelitian ->
                        "Susun bagian '${sec.sectionTitle}' sesuai Template Wajib Proposal Penelitian LP2M Institut KH. Abu Zairi (A–M, EYD V, sitasi APA 7 dari ${savedRefs.size} referensi terverifikasi, tanpa mengulang judul)."
                    isProposalPkm ->
                        "Susun bagian '${sec.sectionTitle}' sesuai Template Wajib Proposal PKM LP2M Institut KH. Abu Zairi (A–P, EYD V, pertahankan tabel jadwal/anggaran/tim pelaksana, tanpa mengarang nominal/NIDN)."
                    isLaporanPenelitian && com.example.data.model.LaporanPenelitianHelper.isKataPengantarSection(sec) ->
                        "Susun KATA PENGANTAR sesuai Template Laporan Penelitian (STIS Abu Zairi / LP2M) dengan Assalamu'alaikum Warahmatullahi Wabarakatuh, hamdan wa syukron lillah, minadz al dzulum ila an-nur, dan 3 pihak berjasa (Ketua, dosen/civitas, LP2M), tanpa sitasi."
                    isLaporanPenelitian && com.example.data.model.LaporanPenelitianHelper.isAbstrakSection(sec) ->
                        "Susun Abstrak (150-250 kata + Kata Kunci 4 frase) dan Abstract bahasa Inggris (150-250 words + Keywords 4 phrases), diawali baris '[Nama Belakang, Nama Depan], [Tahun], [Judul]', TANPA sitasi apa pun."
                    isLaporanPenelitian && secLower.contains("kajian terdahulu") ->
                        "Susun D. Kajian Terdahulu dengan kalimat pengantar singkat dan Tabel 1.1 Kajian Terdahulu dalam format Markdown baku (| No | Penulis, Tahun, Judul | Hasil Penelitian | Persamaan | Perbedaan |) dari ${savedRefs.size} referensi terverifikasi di atas, diakhiri 'Sumber: data diolah oleh peneliti, ${createdDoc.year.ifBlank { "2026" }}.'."
                    isLaporanPenelitian && secLower.contains("kerangka berfikir") ->
                        "Susun E. Kerangka Berfikir Penelitian berupa narasi alur pikir singkat dan diagram 'Gambar 1. Bagan Kerangka Berfikir Penelitian' diikuti '(Ilustrasi Konseptual: Tahap 1 -> Tahap 2 -> Tahap 3 -> Tahap 4)' dan 'Sumber: data diolah oleh peneliti, ${createdDoc.year.ifBlank { "2026" }}.'."
                    isLaporanPenelitian && secLower.contains("rumusan masalah") ->
                        "Susun 3 pertanyaan bernomor (1. Bagaimana ...?, 2. Bagaimana ...?, 3. Bagaimana ...?) selaras dengan Latar Belakang, TANPA sitasi."
                    isLaporanPenelitian && secLower.contains("tujuan penelitian") ->
                        "Susun 3 tujuan bernomor (1. Untuk mengetahui..., 2. Untuk memahami..., 3. Untuk menganalisis...) sejajar dengan Rumusan Masalah, TANPA sitasi."
                    isLaporanPenelitian && secLower.contains("kesimpulan") ->
                        "Susun A. Kesimpulan yang padat dan langsung menjawab seluruh Rumusan Masalah BAB I tanpa menambah pembahasan baru atau sitasi baru."
                    isLaporanPenelitian && secLower.contains("saran") ->
                        "Susun B. Saran yang konkret bagi pemerintah/instansi terkait, masyarakat, pembuat kebijakan, akademisi/peneliti selanjutnya, dan lembaga terkait tanpa referensi fiktif."
                    isLaporanPenelitian ->
                        "Susun subbab '${sec.sectionTitle}' sesuai Template Laporan Penelitian (STIS / LP2M), bahasa Indonesia baku EYD V, sitasi APA 7 hanya dari ${savedRefs.size} referensi terverifikasi di atas, tanpa mengulang judul subbab."
                    isAbdi && isJournalAbstract ->
                        "Susun 1 paragraf Abstrak Bahasa Indonesia 150-200 kata (maks 200 kata), TANPA sitasi/penomoran/tabel/gambar, memuat tujuan pengabdian, metode pelaksanaan, hasil/temuan utama, dan kesimpulan/dampak. Sertakan 3-5 Kata Kunci dipisahkan titik koma."
                    isAbdi && isJournalIntro ->
                        "Susun Pendahuluan ABDI UNISAP memuat latar belakang & akar masalah mitra, urgensi, kajian literatur terdahulu (state of the art) minimal 10 rujukan jurnal mutakhir dari ${savedRefs.size} sumber asli terlampir dengan sitasi APA 7, kebaruan, tujuan kegiatan, dan manfaat bagi mitra."
                    isAbdi && isJournalMethod ->
                        "Susun Metode Pelaksanaan memuat subjek/mitra, waktu & lokasi (jujur bila belum diberikan), tahapan pelaksanaan sistematis, metode penilaian efektivitas, instrumen evaluasi, indikator keberhasilan, serta catatan Persetujuan Etik/informed consent bila relevan."
                    isAbdi && isJournalDiscussion ->
                        "Susun Hasil dan Pembahasan terpadu memuat capaian/perubahan/dampak faktual, perbandingan sebelum-sesudah bila ada, interpretasi & keterkaitan dengan literatur (APA 7), luaran kegiatan, serta tabel/gambar bernomor ('Tabel 1. ...' atau 'Gambar 1. Judul' diikuti '(Ilustrasi Konseptual: Tahap 1 -> Tahap 2 -> Tahap 3)' dan 'Sumber: ...') bila relevan."
                    isAbdi && sec.sectionTitle.contains("penutup", ignoreCase = true) ->
                        "Susun Penutup dalam bentuk paragraf naratif (BUKAN penomoran) yang menjawab tujuan kegiatan, merangkum temuan utama tanpa mengulang Hasil dan Pembahasan, dampak bagi mitra, dan rekomendasi keberlanjutan."
                    isAbdi && sec.sectionTitle.contains("ucapan terima kasih", ignoreCase = true) ->
                        "Susun Ucapan Terima Kasih singkat, formal, proporsional tanpa mengarang nama lembaga atau hibah."
                    isAbdi && sec.sectionTitle.contains("penggunaan ai", ignoreCase = true) ->
                        "Susun Pernyataan Penggunaan AI wajib sesuai template ABDI UNISAP."
                    isAbdi && sec.sectionTitle.contains("kontribusi penulis", ignoreCase = true) ->
                        "Susun Kontribusi Penulis wajib sesuai template ABDI UNISAP."
                    isAbdi && sec.sectionTitle.contains("pendanaan", ignoreCase = true) ->
                        "Susun Pendanaan wajib sesuai template ABDI UNISAP."
                    isAbdi && sec.sectionTitle.contains("konflik kepentingan", ignoreCase = true) ->
                        "Susun Konflik Kepentingan wajib sesuai template ABDI UNISAP."
                    isIches && isJournalAbstract ->
                        "Susun Abstract (Inggris) dan Abstrak (Indonesia) 150-200 kata per bahasa (maks 200 kata), TANPA sitasi dalam teks, memuat isu/fokus penelitian secara singkat, tujuan, metode, hasil, dan kesimpulan. Keywords dan Kata Kunci 3-5 kata."
                    isIches && isJournalIntro ->
                        "Susun A. Pendahuluan/ Introduction (alasan penelitian, rumusan masalah, manfaat, dan keterbaruan/novelty) menggunakan sitasi innote APA dari ${savedRefs.size} sumber asli terlampir. Gunakan transliterasi Arab Library of Congress jika ada istilah Arab."
                    isIches && isJournalMethod ->
                        "Susun B. Metode/ Research Method memuat jenis penelitian, lokasi penelitian, sumber data, teknik pengumpulan data, dan alat analisis data secara jujur tanpa mengarang data lapangan."
                    isIches && sec.sectionTitle.contains("1. Hasil", ignoreCase = true) ->
                        "Susun 1. Hasil/ Results memuat data penelitian didukung sumber data valid dari ${savedRefs.size} referensi terlampir (sitasi innote APA). Gunakan format 'Table 1. Judul Tabel' di atas tabel Markdown dan 'Source: ..., 2025' di bawah tabel bila ada tabel."
                    isIches && sec.sectionTitle.contains("2. Pembahasan", ignoreCase = true) ->
                        "Susun 2. Pembahasan/ Discussion memuat temuan penelitian, analisis kritis, dan pembahasan mendalam menjawab rumusan masalah dengan sitasi innote APA. Target total naskah 4.000-6.000 kata."
                    isIches && isJournalConclusion -> {
                        val discExcerpt = docSections.filter {
                            it.sectionTitle.contains("hasil", ignoreCase = true) || it.sectionTitle.contains("pembahasan", ignoreCase = true)
                        }.joinToString("\n") { it.content.take(1500) }
                        buildString {
                            append("Susun D. Kesimpulan/ Conclusion berupa intisari dari pembahasan yang ditindaklanjuti dengan rekomendasi ringkas. TIDAK BOLEH ada pembahasan baru atau sitasi baru.")
                            if (discExcerpt.isNotBlank()) append("\nRujukan intisari dari Hasil & Pembahasan:\n$discExcerpt")
                        }
                    }
                    isJournalAbstract ->
                        "Susun abstrak dwibahasa (Abstract Inggris lalu Abstrak Indonesia) TANPA sitasi dalam teks apa pun, tanpa nama penulis rujukan, tanpa tahun, dan tanpa nomor halaman. Masing-masing maksimal 250 kata, wajib memuat tujuan penulisan/penelitian, rumusan masalah, metode penulisan/penelitian, dan hasil penulisan/penelitian. Keywords dan Kata Kunci terdiri dari 3-5 frase (utamakan frase, bukan kalimat panjang)."
                    isJournalIntro ->
                        "Susun Pendahuluan artikel jurnal secara runtut (5-7 paragraf mengalir) yang memuat: latar belakang masalah, tinjauan penelitian terdahulu sebagai pembanding (utamakan artikel jurnal primer terkini baik internasional maupun nasional dari ${savedRefs.size} sumber asli dan matriks bukti terlampir), penegasan orisinalitas karya, kesenjangan penelitian (research gap) dan urgensi penelitian, pernyataan kebaruan (novelty) bagi ilmu pengetahuan, serta masalah yang akan dijabarkan dan tujuan penelitian. Sertakan sitasi APA 7 seperti (Penulis, Tahun) atau (Penulis dkk., Tahun) secara jujur tanpa mengarang sumber atau DOI."
                    isJournalMethod ->
                        "Susun Metode Penelitian sebagai bab tersendiri setelah Pendahuluan yang mencakup jenis penelitian, metode pendekatan, sumber bahan hukum dan sumber data, teknik pengumpulan bahan hukum, teknik pengumpulan data, serta metode analisis bahan hukum dan analisis data. Jika fokusnya kekaburan norma/kekosongan hukum/konflik norma, gunakan penelitian hukum normatif dengan pendekatan perundang-undangan, konseptual, kasus, historis, dan/atau komparatif; jika fokusnya empiris, gunakan penelitian lapangan (Field Research), teknik studi dokumen untuk penelusuran bahan hukum, serta analisis empiris. Jangan mengarang jumlah responden, wawancara, pasal, atau putusan fiktif."
                    isJournalDiscussion ->
                        "Susun Hasil dan Pembahasan secara ilmiah, gamblang, analitis, kritis, dan deskriptif sesuai urutan permasalahan hukum. Wajib mengutip teori yang relevan serta menelaah kembali dan mengelaborasi penelitian terdahulu dari ${savedRefs.size} sumber asli dan matriks bukti terlampir (sitasi APA 7). Sertakan tabel horizontal dalam format Markdown baku dengan judul 'Table 1. Judul Tabel' di atas tabel, 'Sumber: ...' di bawah tabel, lalu diikuti tinjauan dan komentar peneliti; jika menyertakan gambar/skema, tulis 'Gambar 1. Judul Gambar' diikuti '(Ilustrasi Konseptual: Tahap 1 -> Tahap 2 -> Tahap 3 -> Tahap 4)' dan 'Sumber: ...' agar dirender menjadi diagram visual. Setiap ketentuan peraturan perundang-undangan yang disajikan wajib disertai kajian dan pendapat penulis. Jangan mengarang pasal, angka, atau DOI fiktif."
                    isJournalConclusion -> {
                        val introExcerpt = docSections.firstOrNull { it.sectionTitle.contains("pendahuluan", ignoreCase = true) }
                            ?.content.orEmpty().takeLast(900)
                        val discExcerpt = docSections.firstOrNull {
                            it.sectionTitle.contains("hasil", ignoreCase = true) || it.sectionTitle.contains("pembahasan", ignoreCase = true)
                        }?.content.orEmpty().take(2400)
                        buildString {
                            append("Susun Kesimpulan sebagai intisari penelitian sekaligus jawaban atas permasalahan yang dikaji, disesuaikan dengan urutan permasalahan dan relevan dengan tujuan penelitian. ")
                            append("TIDAK BOLEH ada pembahasan baru, komentar baru, atau sitasi baru di luar bagian Hasil dan Pembahasan. ")
                            append("Rekomendasi penulis boleh dicantumkan secara ringkas di bagian akhir jika relevan.")
                            if (introExcerpt.isNotBlank()) append("\nRujukan urutan masalah/tujuan dari Pendahuluan:\n$introExcerpt")
                            if (discExcerpt.isNotBlank()) append("\nRujukan intisari dari Hasil dan Pembahasan:\n$discExcerpt")
                        }
                    }
                    docType == DocumentType.MAKALAH && secLower.contains("kata pengantar") ->
                        "Bahasa Indonesia akademik yang mudah dipahami mahasiswa: rasa syukur, tujuan penulisan, ucapan terima kasih, dan harapan. DILARANG menambahkan sitasi akademik."
                    docType == DocumentType.MAKALAH && secLower.contains("rumusan masalah") ->
                        "Susun tepat 3 pertanyaan penelitian bernomor (1., 2., 3.) sesuai Latar Belakang. DILARANG menambahkan sitasi pada pertanyaan."
                    docType == DocumentType.MAKALAH && (secLower.contains("tujuan penulisan") || secLower.contains("tujuan penelitian")) ->
                        "Susun tepat 3 tujuan bernomor (1., 2., 3.) sejajar 1-banding-1 dengan Rumusan Masalah, tanpa sitasi."
                    docType == DocumentType.MAKALAH && secLower.contains("kesimpulan") ->
                        "Jawab seluruh poin Rumusan Masalah berdasarkan pembahasan BAB II. DILARANG menambahkan pembahasan baru, data baru, atau sitasi."
                    else -> {
                        val modeHint = if (createdDoc.parsedCitationMode == CitationMode.FOOTNOTE) {
                            "Gunakan catatan kaki (footnote) dengan penanda [1], [2] di dalam kalimat dan cantumkan rincian catatan kaki di akhir subbab setelah pemisah '---'."
                        } else {
                            "Gunakan kutipan langsung & tidak langsung (bodynote APA 7 dalam teks)."
                        }
                        "Ikuti Buku Pedoman Makalah Institut KH. Abu Zairi: bahasa Indonesia akademik mudah dipahami, $modeHint Hanya dari ${savedRefs.size} sumber terverifikasi dan matriks bukti terlampir. Bila menyertakan gambar/skema pada pembahasan, tulis 'Gambar 1. Judul Skema' diikuti baris '(Ilustrasi Konseptual: Tahap 1 -> Tahap 2 -> Tahap 3 -> Tahap 4)' dan 'Sumber: ...' agar dirender menjadi diagram visual. DILARANG mengulang judul subbab di baris pertama. Jangan mengarang penulis, judul jurnal, tahun, halaman, DOI, atau URL."
                    }
                }
                val bab2Summary = docSections.filter {
                    it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) || it.sectionTitle.trim().startsWith("2.")
                }.filter { it.content.isNotBlank() }.joinToString("\n\n") {
                    "${it.sectionTitle}: ${it.content.take(750)}"
                }
                val alignedInstruction = buildAlignedSectionInstruction(
                    docType = docType,
                    section = sec,
                    latarBelakangText = latarBelakangText,
                    rumusanText = rumusanText,
                    bab2Summary = bab2Summary,
                    baseExtra = baseInstruction
                )
                var latest = ""
                try {
                    aiRepository.streamSectionDraft(
                        doc = createdDoc,
                        section = sec,
                        references = savedRefs,
                        extraInstruction = alignedInstruction,
                        evidenceMatrix = matrixRows
                    ).collect { chunk ->
                        latest = chunk
                        val sanitizedChunk = when {
                            docType == DocumentType.MAKALAH ->
                                com.example.data.model.IazMakalahHelper.sanitizeSectionForPedoman(sec.sectionTitle, chunk)
                            isLaporanPenelitian ->
                                com.example.data.model.LaporanPenelitianHelper.stripLeadingDuplicateTitle(sec.sectionTitle, chunk)
                            else -> chunk
                        }
                        docSections[index] = sec.copy(content = sanitizedChunk)
                        _elicitState.value = _elicitState.value.copy(
                            reportSections = docSections.toList(),
                            streamingSnippet = sanitizedChunk.takeLast(240)
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("SkripsiViewModel", "Exception streaming ${sec.sectionTitle}: ${e.message}")
                }

                val finalCandidate = latest.ifBlank { sec.content }
                val finalOutput = when {
                    docType == DocumentType.MAKALAH ->
                        com.example.data.model.IazMakalahHelper.sanitizeSectionForPedoman(sec.sectionTitle, finalCandidate)
                    isLaporanPenelitian ->
                        com.example.data.model.LaporanPenelitianHelper.stripLeadingDuplicateTitle(sec.sectionTitle, finalCandidate)
                    else -> finalCandidate
                }

                if (finalOutput.isNotBlank()) {
                    recordAiWords(finalOutput)
                    repository.saveSection(currentUserId, docId, sec.id, finalOutput, true)
                    docSections[index] = sec.copy(content = finalOutput, completed = true)
                    completed++

                    if (sec.sectionTitle.contains("latar belakang", ignoreCase = true)) {
                        latarBelakangText = finalOutput
                    }
                    if (docType == DocumentType.MAKALAH &&
                        sec.sectionTitle.contains("rumusan masalah", ignoreCase = true) &&
                        !expandedMakalah
                    ) {
                        rumusanText = finalOutput
                        val subheadings = MakalahStructureHelper.buildDiscussionSubheadings(finalOutput)
                        if (subheadings.isNotEmpty()) {
                            val rebuilt = rebuildMakalahSectionsWithSubheadings(
                                current = docSections,
                                subheadings = subheadings,
                                docId = docId,
                                uid = currentUserId
                            )
                            val persisted = repository.replaceDocumentSections(currentUserId, docId, rebuilt)
                            docSections.clear()
                            docSections.addAll(persisted)
                            expandedMakalah = true
                            _elicitState.value = _elicitState.value.copy(
                                reportSections = docSections.toList(),
                                totalSections = docSections.size
                            )
                        }
                    }
                } else {
                    failed += sec.sectionTitle
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failed += sec.sectionTitle
            }
            index++
            if (index < docSections.size) {
                delay(400L)
            }
        }

        val totalWords = docSections.sumOf { WordUsageManager.countWords(it.content) }
        val firstSnippet = docSections.firstOrNull { it.content.isNotBlank() }?.content?.take(220).orEmpty()
        val qualityReport = if (docType == DocumentType.MAKALAH) {
            com.example.data.model.MakalahQualityChecker.audit(createdDoc, docSections, savedRefs)
        } else null
        updateElicitStep(
            stepId = "write",
            status = if (failed.isEmpty()) ElicitStepStatus.DONE else ElicitStepStatus.ACTIVE,
            detail = "$completed/${docSections.size} bab selesai ($totalWords kata)"
        )

        val reportCard = ElicitChatMessage(
            id = "report_${System.currentTimeMillis()}",
            role = ElicitMessageRole.ASSISTANT,
            text = if (qualityReport != null) {
                "Laporan selesai disusun berdasarkan ${savedRefs.size} referensi asli. ${qualityReport.summary}"
            } else {
                "Laporan selesai disusun berdasarkan ${savedRefs.size} referensi asli."
            },
            isReportCard = true,
            reportTitle = cleanTitle,
            reportDocType = docType,
            reportRefCount = savedRefs.size,
            reportWordCount = totalWords,
            reportSnippet = firstSnippet
        )

        _elicitState.value = _elicitState.value.copy(
            stage = ElicitStage.DONE,
            reportSections = docSections.toList(),
            makalahQualityReport = qualityReport,
            completedSectionsCount = completed,
            failedSections = failed,
            streamingSnippet = "",
            messages = _elicitState.value.messages + reportCard,
            statusText = if (qualityReport != null) {
                "Selesai! ${savedRefs.size} sumber asli · ${qualityReport.summary}"
            } else {
                "Selesai! ${savedRefs.size} sumber asli · $completed/${docSections.size} bagian tertulis."
            }
        )
        _bannerMessage.value = "Laporan ${docType.shortLabel} selesai dibuat ($totalWords kata)."
    }

    private fun refineElicitReport(followUpPrompt: String) {
        val current = _elicitState.value
        val docId = current.createdDocId
        if (docId.isBlank() || current.reportSections.isEmpty()) return

        val userMsg = ElicitChatMessage(
            id = "u_ref_${System.currentTimeMillis()}",
            role = ElicitMessageRole.USER,
            text = followUpPrompt
        )
        _elicitState.value = current.copy(
            stage = ElicitStage.REFINING,
            messages = current.messages + userMsg,
            statusText = "Memperbarui bagian yang relevan sesuai arahan Anda..."
        )

        elicitJob?.cancel()
        elicitJob = viewModelScope.launch {
            if (!checkAiWordQuotaBeforeRun()) {
                val snap = wordUsageState.value
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.DONE,
                    errorMessage = "Kuota kata AI 3 jam tercapai. ${snap.formatCountdown()}."
                )
                return@launch
            }
            try {
                val lower = followUpPrompt.lowercase()
                val targetIndex = current.reportSections.indexOfFirst { sec ->
                    val s = sec.sectionTitle.lowercase()
                    (lower.contains("pendahuluan") || lower.contains("latar")) && (s.contains("latar") || s.contains("pendahuluan")) ||
                        (lower.contains("kesimpulan") || lower.contains("simpulan")) && s.contains("kesimpulan") ||
                        lower.contains("saran") && s.contains("saran") ||
                        lower.contains("metode") && s.contains("metode") ||
                        (lower.contains("pembahasan") || lower.contains("analisis") || lower.contains("dampak")) && s.contains("pembahasan")
                }.takeIf { it >= 0 } ?: current.reportSections.indexOfFirst {
                    it.sectionTitle.lowercase().contains("pembahasan")
                }.takeIf { it >= 0 } ?: current.reportSections.lastIndex

                val targetSec = current.reportSections[targetIndex]
                val meta = elicitPendingMetadataDoc
                val doc = AcademicDocument(
                    id = docId,
                    docType = current.docType.name,
                    title = current.cleanTitle,
                    courseName = meta?.courseName.orEmpty(),
                    lecturerName = meta?.lecturerName.orEmpty(),
                    authorName = meta?.authorName.orEmpty(),
                    authorEmail = meta?.authorEmail.orEmpty(),
                    nim = meta?.nim.orEmpty(),
                    studyProgram = meta?.studyProgram.orEmpty(),
                    campusName = meta?.campusName?.takeIf { it.isNotBlank() } ?: elicitPendingCampus,
                    campusTemplate = current.journalTemplateId,
                    includeKataPengantar = meta?.includeKataPengantar ?: elicitPendingIncludeKataPengantar,
                    citationStyle = current.citationStyle.name,
                    citationMode = (meta?.parsedCitationMode ?: elicitPendingCitationMode).name
                )
                var latest = ""
                aiRepository.streamSectionDraft(
                    doc = doc,
                    section = targetSec,
                    references = current.savedReferences,
                    extraInstruction = "Perbarui bagian \"${targetSec.sectionTitle}\" berdasarkan permintaan lanjutan pengguna: \"$followUpPrompt\". Pertahankan sitasi jujur hanya dari daftar referensi terverifikasi.",
                    evidenceMatrix = current.evidenceMatrix
                ).collect { chunk ->
                    latest = chunk
                    val cleanChunk = if (current.docType == DocumentType.MAKALAH) {
                        com.example.data.model.IazMakalahHelper.sanitizeSectionForPedoman(targetSec.sectionTitle, chunk)
                    } else chunk
                    val nextSections = current.reportSections.toMutableList()
                    nextSections[targetIndex] = targetSec.copy(content = cleanChunk)
                    _elicitState.value = _elicitState.value.copy(
                        reportSections = nextSections,
                        streamingSnippet = cleanChunk.takeLast(240)
                    )
                }
                val finalOutput = if (current.docType == DocumentType.MAKALAH) {
                    com.example.data.model.IazMakalahHelper.sanitizeSectionForPedoman(targetSec.sectionTitle, latest)
                } else latest
                if (finalOutput.isNotBlank()) {
                    recordAiWords(finalOutput)
                    repository.saveSection(currentUserId, docId, targetSec.id, finalOutput, true)
                }
                val refreshedSections = _elicitState.value.reportSections
                val refreshedReport = if (current.docType == DocumentType.MAKALAH) {
                    com.example.data.model.MakalahQualityChecker.audit(doc, refreshedSections, current.savedReferences)
                } else null
                val reply = ElicitChatMessage(
                    id = "a_ref_${System.currentTimeMillis()}",
                    role = ElicitMessageRole.ASSISTANT,
                    text = "Bagian \"${targetSec.sectionTitle}\" telah diperbarui sesuai permintaan Anda. Ketuk Baca Laporan untuk meninjau perubahan."
                )
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.DONE,
                    makalahQualityReport = refreshedReport ?: _elicitState.value.makalahQualityReport,
                    streamingSnippet = "",
                    messages = _elicitState.value.messages + reply,
                    statusText = "Pembaruan selesai."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _elicitState.value = _elicitState.value.copy(
                    stage = ElicitStage.ERROR,
                    errorMessage = e.localizedMessage ?: "Gagal memperbarui laporan."
                )
            }
        }
    }

    private fun updateElicitStep(stepId: String, status: ElicitStepStatus, detail: String) {
        val current = _elicitState.value
        val updated = current.agentSteps.map { step ->
            if (step.id == stepId) step.copy(status = status, detail = detail) else step
        }
        _elicitState.value = current.copy(agentSteps = updated)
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
