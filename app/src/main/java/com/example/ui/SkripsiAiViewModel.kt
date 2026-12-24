package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import java.io.File
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ai.SkripsiAiAssistantRepository
import com.example.data.ai.TemplateCopyResult
import com.example.data.firebase.PlatformRepository
import com.example.data.model.AiChatConversation
import com.example.data.model.AiChatGroundingPayload
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSource
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.PendingAiAttachment
import com.example.export.FileImportHelper
import com.example.export.ImportedDocBundle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SkripsiAiStreamState(
    val isGenerating: Boolean = false,
    val statusLabel: String = "",
    val streamingText: String = "",
    val streamingGrounding: AiChatGroundingPayload = AiChatGroundingPayload(),
    val errorMessage: String? = null
) {
    val streamingSources: List<AiChatSource>
        get() = streamingGrounding.sources
}

data class TemplateCopyUiState(
    val templateBundle: ImportedDocBundle? = null,
    val selectedLibraryTemplate: LibraryTemplateItem? = null,
    val articleBundle: ImportedDocBundle? = null,
    val pastedArticleText: String = "",
    val extraInstructions: String = "",
    val isProcessing: Boolean = false,
    val statusLabel: String = "",
    val result: TemplateCopyResult? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class SkripsiAiViewModel(
    private val platformRepo: PlatformRepository,
    private val aiAssistant: SkripsiAiAssistantRepository,
    val currentUserId: String
) : ViewModel() {

    val conversations: StateFlow<List<AiChatConversation>> = platformRepo.observeAiChats(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    val messages: StateFlow<List<AiChatMessage>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) flowOf(emptyList())
            else platformRepo.observeAiMessages(currentUserId, chatId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _streamState = MutableStateFlow(SkripsiAiStreamState())
    val streamState: StateFlow<SkripsiAiStreamState> = _streamState.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<PendingAiAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<PendingAiAttachment>> = _pendingAttachments.asStateFlow()

    private val _useWebSearch = MutableStateFlow(true)
    val useWebSearch: StateFlow<Boolean> = _useWebSearch.asStateFlow()

    private val _pinnedTemplate = MutableStateFlow<LibraryTemplateItem?>(null)
    val pinnedTemplate: StateFlow<LibraryTemplateItem?> = _pinnedTemplate.asStateFlow()

    private val _templateCopyState = MutableStateFlow(TemplateCopyUiState())
    val templateCopyState: StateFlow<TemplateCopyUiState> = _templateCopyState.asStateFlow()

    private var streamJob: Job? = null

    fun setUseWebSearch(enabled: Boolean) {
        _useWebSearch.value = enabled
    }

    fun selectConversation(chatId: String) {
        stopGeneration()
        _streamState.value = SkripsiAiStreamState()
        _activeChatId.value = chatId
    }

    fun startNewConversation(clearTemplateContext: Boolean = false) {
        stopGeneration()
        _activeChatId.value = null
        _pendingAttachments.value = emptyList()
        _streamState.value = SkripsiAiStreamState()
        if (clearTemplateContext) _pinnedTemplate.value = null
    }

    fun pinTemplateAndAsk(template: LibraryTemplateItem, starterPrompt: String = "") {
        stopGeneration()
        _activeChatId.value = null
        _pinnedTemplate.value = template
        _streamState.value = SkripsiAiStreamState()
        if (starterPrompt.isNotBlank()) {
            sendMessage(starterPrompt)
        }
    }

    fun clearPinnedTemplate() {
        _pinnedTemplate.value = null
    }

    fun removeAttachment(id: String) {
        _pendingAttachments.value = _pendingAttachments.value.filterNot { it.id == id }
    }

    fun clearError() {
        _streamState.value = _streamState.value.copy(errorMessage = null)
    }

    fun addAttachmentFromUri(
        context: Context,
        uri: Uri,
        isImage: Boolean,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val name = FileImportHelper.queryDisplayName(context, uri)
                    val mime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() }
                        ?: if (isImage) "image/jpeg" else guessMime(name)
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Tidak dapat membaca berkas yang dipilih.")
                    val limitBytes = 15 * 1024 * 1024
                    if (bytes.size > limitBytes) {
                        throw IllegalStateException("Ukuran berkas melebihi batas 15 MB.")
                    }
                    val extracted = when {
                        isImage -> ""
                        name.endsWith(".docx", ignoreCase = true) -> {
                            FileImportHelper.copyTemplateAndExtractText(context, uri, "aichat_${System.currentTimeMillis()}")?.extractedText.orEmpty()
                        }
                        name.endsWith(".txt", ignoreCase = true) || mime.startsWith("text/") -> {
                            String(bytes, Charsets.UTF_8).take(10_000)
                        }
                        name.endsWith(".pdf", ignoreCase = true) || mime == "application/pdf" -> ""
                        else -> ""
                    }
                    PendingAiAttachment(
                        displayName = name.ifBlank { if (isImage) "gambar.jpg" else "dokumen" },
                        mimeType = mime,
                        sizeBytes = bytes.size.toLong(),
                        isImage = isImage,
                        extractedText = extracted,
                        bytes = bytes
                    )
                }
            }
            result.onSuccess { att ->
                _pendingAttachments.value = (_pendingAttachments.value + att).take(3)
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Gagal melampirkan berkas.")
            }
        }
    }

    fun renameConversation(chatId: String, newTitle: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            platformRepo.renameAiChat(currentUserId, chatId, newTitle)
                .onSuccess { onDone("Nama percakapan diperbarui.") }
                .onFailure { onDone(it.localizedMessage ?: "Gagal mengubah nama percakapan.") }
        }
    }

    fun deleteConversation(chatId: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            if (_activeChatId.value == chatId) {
                startNewConversation()
            }
            platformRepo.deleteAiChat(currentUserId, chatId)
                .onSuccess { onDone("Percakapan dihapus.") }
                .onFailure { onDone(it.localizedMessage ?: "Gagal menghapus percakapan.") }
        }
    }

    fun stopGeneration() {
        val wasGenerating = _streamState.value.isGenerating
        val partial = _streamState.value.streamingText
        val grounding = _streamState.value.streamingGrounding
        val chatId = _activeChatId.value
        streamJob?.cancel()
        streamJob = null
        _streamState.value = SkripsiAiStreamState(isGenerating = false)
        if (wasGenerating && partial.isNotBlank() && !chatId.isNullOrBlank()) {
            val nextIdx = (messages.value.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
            viewModelScope.launch {
                platformRepo.saveAiMessage(
                    uid = currentUserId,
                    chatId = chatId,
                    role = "model",
                    text = partial,
                    sources = grounding.sources,
                    sourcesJsonOverride = grounding.encode(),
                    orderIndex = nextIdx
                )
                platformRepo.updateAiChatMeta(
                    uid = currentUserId,
                    chatId = chatId,
                    preview = partial,
                    messageCount = nextIdx + 1L
                )
            }
        }
    }

    fun sendMessage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        val atts = _pendingAttachments.value
        if (prompt.isBlank() && atts.isEmpty()) return
        if (_streamState.value.isGenerating) return

        val finalPrompt = prompt.ifBlank { "Tolong jelaskan dan analisis lampiran ini secara jelas dan terstruktur." }
        val attachmentSummary = atts.joinToString(", ") { it.displayName }
        val pinned = _pinnedTemplate.value
        val priorMessages = messages.value.toList()
        val webSearch = _useWebSearch.value

        _pendingAttachments.value = emptyList()
        _streamState.value = SkripsiAiStreamState(
            isGenerating = true,
            statusLabel = if (webSearch) "Mencari informasi di Google Search..." else "${BuildConfig.APP_DISPLAY_NAME} AI sedang berpikir..."
        )

        streamJob = viewModelScope.launch {
            try {
                val chatId = _activeChatId.value ?: run {
                    val autoTitle = finalPrompt.replace("\n", " ").take(48)
                    val created = platformRepo.createAiChat(
                        uid = currentUserId,
                        title = autoTitle,
                        pinnedContextLabel = pinned?.name.orEmpty()
                    ).getOrElse { throw it }
                    _activeChatId.value = created
                    created
                }

                val nextUserIdx = (priorMessages.maxOfOrNull { it.orderIndex } ?: -1L) + 1L
                platformRepo.saveAiMessage(
                    uid = currentUserId,
                    chatId = chatId,
                    role = "user",
                    text = finalPrompt,
                    attachmentSummary = attachmentSummary,
                    orderIndex = nextUserIdx
                )
                platformRepo.updateAiChatMeta(
                    uid = currentUserId,
                    chatId = chatId,
                    title = if (priorMessages.isEmpty()) finalPrompt.take(52) else null,
                    preview = finalPrompt,
                    messageCount = nextUserIdx + 1L
                )

                var finalReply = ""
                var finalGrounding = AiChatGroundingPayload()
                aiAssistant.streamReply(
                    historyMessages = priorMessages,
                    userPrompt = finalPrompt,
                    attachments = atts,
                    useWebSearch = webSearch,
                    pinnedContextText = pinned?.let { aiAssistant.buildTemplateContextText(it) }.orEmpty()
                ).collect { event ->
                    finalReply = event.accumulatedText.ifBlank { finalReply }
                    finalGrounding = event.grounding
                    _streamState.value = SkripsiAiStreamState(
                        isGenerating = !event.done,
                        statusLabel = event.statusLabel,
                        streamingText = event.accumulatedText,
                        streamingGrounding = event.grounding
                    )
                }

                val modelIdx = nextUserIdx + 1L
                platformRepo.saveAiMessage(
                    uid = currentUserId,
                    chatId = chatId,
                    role = "model",
                    text = finalReply,
                    sources = finalGrounding.sources,
                    sourcesJsonOverride = finalGrounding.encode(),
                    orderIndex = modelIdx
                )
                platformRepo.updateAiChatMeta(
                    uid = currentUserId,
                    chatId = chatId,
                    preview = finalReply,
                    messageCount = modelIdx + 1L
                )
                _streamState.value = SkripsiAiStreamState(isGenerating = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("SkripsiAiVM", "Chat stream failed", e)
                _streamState.value = SkripsiAiStreamState(
                    isGenerating = false,
                    errorMessage = e.localizedMessage ?: "Gagal terhubung ke ${BuildConfig.APP_DISPLAY_NAME} AI."
                )
            } finally {
                streamJob = null
            }
        }
    }

    fun editUserMessageAndResend(message: AiChatMessage, newText: String) {
        val chatId = _activeChatId.value ?: return
        val cleaned = newText.trim()
        if (cleaned.isBlank() || _streamState.value.isGenerating) return
        val historyBefore = messages.value.filter { it.orderIndex < message.orderIndex }

        streamJob = viewModelScope.launch {
            try {
                _streamState.value = SkripsiAiStreamState(isGenerating = true, statusLabel = "Memperbarui & menulis ulang...")
                platformRepo.deleteAiMessagesFrom(currentUserId, chatId, message.orderIndex + 1L)
                platformRepo.updateAiMessageText(currentUserId, chatId, message.id, cleaned)

                var finalReply = ""
                var finalGrounding = AiChatGroundingPayload()
                aiAssistant.streamReply(
                    historyMessages = historyBefore,
                    userPrompt = cleaned,
                    attachments = emptyList(),
                    useWebSearch = _useWebSearch.value,
                    pinnedContextText = _pinnedTemplate.value?.let { aiAssistant.buildTemplateContextText(it) }.orEmpty()
                ).collect { ev ->
                    finalReply = ev.accumulatedText.ifBlank { finalReply }
                    finalGrounding = ev.grounding
                    _streamState.value = SkripsiAiStreamState(
                        isGenerating = !ev.done,
                        statusLabel = ev.statusLabel,
                        streamingText = ev.accumulatedText,
                        streamingGrounding = ev.grounding
                    )
                }

                val modelIdx = message.orderIndex + 1L
                platformRepo.saveAiMessage(
                    uid = currentUserId,
                    chatId = chatId,
                    role = "model",
                    text = finalReply,
                    sources = finalGrounding.sources,
                    sourcesJsonOverride = finalGrounding.encode(),
                    orderIndex = modelIdx
                )
                platformRepo.updateAiChatMeta(
                    uid = currentUserId,
                    chatId = chatId,
                    preview = finalReply,
                    messageCount = modelIdx + 1L
                )
                _streamState.value = SkripsiAiStreamState(isGenerating = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _streamState.value = SkripsiAiStreamState(
                    isGenerating = false,
                    errorMessage = e.localizedMessage ?: "Gagal memperbarui jawaban AI."
                )
            } finally {
                streamJob = null
            }
        }
    }

    fun regenerateAnswer(modelMessage: AiChatMessage) {
        val chatId = _activeChatId.value ?: return
        if (_streamState.value.isGenerating) return
        val prior = messages.value.filter { it.orderIndex < modelMessage.orderIndex }
        val lastUser = prior.lastOrNull { it.role == "user" } ?: return
        val historyBeforeUser = prior.filter { it.orderIndex < lastUser.orderIndex }

        streamJob = viewModelScope.launch {
            try {
                _streamState.value = SkripsiAiStreamState(isGenerating = true, statusLabel = "Membuat ulang jawaban...")
                platformRepo.deleteAiMessagesFrom(currentUserId, chatId, modelMessage.orderIndex)

                var finalReply = ""
                var finalGrounding = AiChatGroundingPayload()
                aiAssistant.streamReply(
                    historyMessages = historyBeforeUser,
                    userPrompt = lastUser.text,
                    attachments = emptyList(),
                    useWebSearch = _useWebSearch.value,
                    pinnedContextText = _pinnedTemplate.value?.let { aiAssistant.buildTemplateContextText(it) }.orEmpty()
                ).collect { ev ->
                    finalReply = ev.accumulatedText.ifBlank { finalReply }
                    finalGrounding = ev.grounding
                    _streamState.value = SkripsiAiStreamState(
                        isGenerating = !ev.done,
                        statusLabel = ev.statusLabel,
                        streamingText = ev.accumulatedText,
                        streamingGrounding = ev.grounding
                    )
                }

                platformRepo.saveAiMessage(
                    uid = currentUserId,
                    chatId = chatId,
                    role = "model",
                    text = finalReply,
                    sources = finalGrounding.sources,
                    sourcesJsonOverride = finalGrounding.encode(),
                    orderIndex = modelMessage.orderIndex
                )
                platformRepo.updateAiChatMeta(
                    uid = currentUserId,
                    chatId = chatId,
                    preview = finalReply,
                    messageCount = modelMessage.orderIndex + 1L
                )
                _streamState.value = SkripsiAiStreamState(isGenerating = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _streamState.value = SkripsiAiStreamState(
                    isGenerating = false,
                    errorMessage = e.localizedMessage ?: "Gagal membuat ulang jawaban."
                )
            } finally {
                streamJob = null
            }
        }
    }

    fun pickTemplateFileForCopy(context: Context, uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) { FileImportHelper.readDocumentBundle(context, uri) }
            if (bundle == null) {
                onError("Gagal membaca file template. Gunakan format .docx, .pdf, atau .txt.")
                return@launch
            }
            if (bundle.extension == "pdf" && bundle.rawBytes == null) {
                onError("Ukuran PDF template terlalu besar (maksimal 10 MB).")
                return@launch
            }
            if (bundle.extension.equals("docx", ignoreCase = true) && bundle.rawBytes != null) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val dir = File(context.filesDir, "templates").apply { mkdirs() }
                        File(dir, "tpl_latest_imported.docx").writeBytes(bundle.rawBytes)
                    }
                }
            }
            _templateCopyState.value = _templateCopyState.value.copy(
                templateBundle = bundle,
                selectedLibraryTemplate = null,
                errorMessage = null
            )
        }
    }

    fun selectLibraryTemplateForCopy(template: LibraryTemplateItem) {
        _templateCopyState.value = _templateCopyState.value.copy(
            templateBundle = null,
            selectedLibraryTemplate = template,
            errorMessage = null
        )
    }

    fun clearTemplateForCopy() {
        _templateCopyState.value = _templateCopyState.value.copy(
            templateBundle = null,
            selectedLibraryTemplate = null
        )
    }

    fun pickArticleFileForCopy(context: Context, uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            val bundle = withContext(Dispatchers.IO) { FileImportHelper.readDocumentBundle(context, uri) }
            if (bundle == null) {
                onError("Gagal membaca file artikel. Gunakan format .docx, .pdf, atau .txt.")
                return@launch
            }
            if (bundle.extension == "pdf" && bundle.rawBytes == null) {
                onError("Ukuran PDF artikel terlalu besar (maksimal 10 MB).")
                return@launch
            }
            _templateCopyState.value = _templateCopyState.value.copy(
                articleBundle = bundle,
                errorMessage = null
            )
        }
    }

    fun clearArticleForCopy() {
        _templateCopyState.value = _templateCopyState.value.copy(articleBundle = null)
    }

    fun updatePastedArticleForCopy(text: String) {
        _templateCopyState.value = _templateCopyState.value.copy(pastedArticleText = text, errorMessage = null)
    }

    fun updateExtraInstructionsForCopy(text: String) {
        _templateCopyState.value = _templateCopyState.value.copy(extraInstructions = text)
    }

    fun clearTemplateCopyResult() {
        _templateCopyState.value = _templateCopyState.value.copy(result = null, errorMessage = null)
    }

    fun runTemplateCopy() {
        val st = _templateCopyState.value
        if (st.isProcessing) return
        _templateCopyState.value = st.copy(
            isProcessing = true,
            statusLabel = "Memulai pemrosesan dokumen...",
            errorMessage = null
        )
        viewModelScope.launch {
            val res = aiAssistant.mapArticleIntoTemplate(
                templateBundle = st.templateBundle,
                libraryTemplate = st.selectedLibraryTemplate,
                articleBundle = st.articleBundle,
                pastedArticleText = st.pastedArticleText,
                extraInstructions = st.extraInstructions,
                onProgress = { label ->
                    _templateCopyState.value = _templateCopyState.value.copy(statusLabel = label)
                }
            )
            res.onSuccess { mapped ->
                _templateCopyState.value = _templateCopyState.value.copy(
                    isProcessing = false,
                    statusLabel = "",
                    result = mapped,
                    errorMessage = null
                )
            }.onFailure { err ->
                _templateCopyState.value = _templateCopyState.value.copy(
                    isProcessing = false,
                    statusLabel = "",
                    errorMessage = err.localizedMessage ?: "Gagal merapikan artikel ke template."
                )
            }
        }
    }

    private fun guessMime(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            lower.endsWith(".txt") -> "text/plain"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            else -> "application/octet-stream"
        }
    }
}
