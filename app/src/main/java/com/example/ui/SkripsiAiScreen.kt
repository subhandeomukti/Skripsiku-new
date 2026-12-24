package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.model.AcademicDocument
import com.example.data.model.AiChatConversation
import com.example.data.model.AiChatGroundingPayload
import com.example.data.model.AiChatMessage
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.PendingAiAttachment
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.AccentCobaltSoft
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.GlassDarkPanel
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillSurfaceNeutral
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SurfacePureWhite
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

private val GeminiCanvasWhite = Color(0xFFFFFFFF)
private val GeminiEmptyGlowBottom = Color(0xFFEDF3FF)
private val GeminiUserBubbleBg = Color(0xFFE9EEF6)
private val GeminiSurfaceMuted = Color(0xFFF3F6FA)
private val GeminiPillBorder = Color(0xFFDCE1E8)
private val GeminiSendReadyBg = Color(0xFFD3E3FD)
private val GeminiSendReadyInk = Color(0xFF041E49)
private val GeminiSendIdleBg = Color(0xFFF1F3F6)
private val GeminiBlueAccent = Color(0xFF1A73E8)
private val GeminiBlueSoft = Color(0xFFE8F0FE)
private val GeminiInkPrimary = Color(0xFF1F1F1F)
private val GeminiInkMuted = Color(0xFF5F6368)
private val GeminiInkSubtle = Color(0xFF747775)

enum class SkripsiAiMode(val label: String) {
    CHAT("Chat"),
    AUTO_WRITER("Riset AI"),
    TEMPLATE_COPY("Template")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SkripsiAiScreen(
    conversations: List<AiChatConversation>,
    activeChatId: String?,
    messages: List<AiChatMessage>,
    streamState: SkripsiAiStreamState,
    attachments: List<PendingAiAttachment>,
    useWebSearch: Boolean,
    pinnedTemplate: LibraryTemplateItem?,
    activeDoc: AcademicDocument?,
    aiMode: SkripsiAiMode = SkripsiAiMode.CHAT,
    canUseAutoWriter: Boolean = false,
    onSelectAiMode: (SkripsiAiMode) -> Unit = {},
    isAutoWriterReportOpen: Boolean = false,
    autoWriterContent: @Composable () -> Unit = {},
    templateCopyContent: @Composable () -> Unit = {},
    onSelectConversation: (String) -> Unit,
    onNewConversation: () -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onToggleWebSearch: (Boolean) -> Unit,
    onAttachDocument: (android.net.Uri) -> Unit,
    onAttachImage: (android.net.Uri) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onClearPinnedTemplate: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onEditUserMessage: (AiChatMessage, String) -> Unit,
    onRegenerateAnswer: (AiChatMessage) -> Unit,
    onAppendToEditor: (String) -> Unit,
    onCreateNewDocFromAi: (String) -> Unit,
    onNotify: (String) -> Unit,
    userDisplayName: String = ""
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var input by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showPlusMenu by remember { mutableStateOf(false) }
    var editingMsg by remember { mutableStateOf<AiChatMessage?>(null) }
    var editDraft by remember { mutableStateOf("") }
    var sendToEditorText by remember { mutableStateOf<String?>(null) }
    var renamingChat by remember { mutableStateOf<AiChatConversation?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    val listState = rememberLazyListState()

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onAttachDocument(uri)
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAttachImage(uri)
    }

    LaunchedEffect(messages.size, streamState.streamingText.length) {
        val totalItems = messages.size + if (streamState.isGenerating || streamState.streamingText.isNotBlank()) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = GlassDarkPanel
        ) {
            AiHistoryPanel(
                conversations = conversations,
                activeChatId = activeChatId,
                onNewChat = {
                    onNewConversation()
                    showHistorySheet = false
                },
                onSelect = { id ->
                    onSelectConversation(id)
                    showHistorySheet = false
                },
                onRename = { conv ->
                    renamingChat = conv
                    renameDraft = conv.title
                },
                onDelete = onDeleteConversation,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(460.dp)
            )
        }
    }

    if (renamingChat != null) {
        AlertDialog(
            onDismissRequest = { renamingChat = null },
            title = { Text("Ubah Nama Percakapan") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    label = { Text("Judul percakapan") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = renamingChat ?: return@Button
                    onRenameConversation(target.id, renameDraft.trim().ifBlank { target.title })
                    renamingChat = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { renamingChat = null }) { Text("Batal") }
            }
        )
    }

    if (editingMsg != null) {
        AlertDialog(
            onDismissRequest = { editingMsg = null },
            title = { Text("Edit Pesan & Kirim Ulang") },
            text = {
                OutlinedTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val target = editingMsg ?: return@Button
                    onEditUserMessage(target, editDraft)
                    editingMsg = null
                }) { Text("Kirim Ulang") }
            },
            dismissButton = {
                TextButton(onClick = { editingMsg = null }) { Text("Batal") }
            }
        )
    }

    if (sendToEditorText != null) {
        val textToSend = sendToEditorText.orEmpty()
        AlertDialog(
            onDismissRequest = { sendToEditorText = null },
            title = { Text("Gunakan Jawaban di Editor") },
            text = {
                Text(
                    if (activeDoc != null) {
                        "Pilih cara membawa jawaban AI ini ke Editor tanpa menimpa naskahmu secara otomatis:"
                    } else {
                        "Belum ada dokumen aktif. Kamu dapat langsung membuat draf dokumen baru dari jawaban AI ini."
                    }
                )
            },
            confirmButton = {
                if (activeDoc != null) {
                    Button(onClick = {
                        onAppendToEditor(textToSend)
                        sendToEditorText = null
                    }) { Text("Tambahkan ke Bab Aktif") }
                } else {
                    Button(onClick = {
                        onCreateNewDocFromAi(textToSend)
                        sendToEditorText = null
                    }) { Text("Buat Dokumen Baru") }
                }
            },
            dismissButton = {
                Row {
                    if (activeDoc != null) {
                        TextButton(onClick = {
                            onCreateNewDocFromAi(textToSend)
                            sendToEditorText = null
                        }) { Text("Dokumen Baru") }
                    }
                    TextButton(onClick = { sendToEditorText = null }) { Text("Batal") }
                }
            }
        )
    }

    if (aiMode == SkripsiAiMode.AUTO_WRITER && isAutoWriterReportOpen) {
        Box(modifier = Modifier.fillMaxSize().imePadding()) {
            autoWriterContent()
        }
        return
    }

    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    val isChatEmpty = aiMode == SkripsiAiMode.CHAT && messages.isEmpty() && !streamState.isGenerating
    val chatBackgroundModifier = when {
        aiMode == SkripsiAiMode.CHAT && isChatEmpty -> {
            Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(GeminiCanvasWhite, Color(0xFFF7FAFF), GeminiEmptyGlowBottom)
                )
            )
        }
        aiMode == SkripsiAiMode.CHAT -> Modifier.background(GeminiCanvasWhite)
        else -> Modifier
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .then(chatBackgroundModifier)
            .imePadding()
    ) {
        val wideLayout = maxWidth >= 760.dp
        val bottomClearance = if (wideLayout || imeVisible) 8.dp else 84.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (wideLayout && aiMode == SkripsiAiMode.CHAT) {
                Surface(
                    color = SurfacePureWhite,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.width(268.dp).fillMaxHeight()
                ) {
                    AiHistoryPanel(
                        conversations = conversations,
                        activeChatId = activeChatId,
                        onNewChat = onNewConversation,
                        onSelect = onSelectConversation,
                        onRename = { conv ->
                            renamingChat = conv
                            renameDraft = conv.title
                        },
                        onDelete = onDeleteConversation,
                        modifier = Modifier.fillMaxSize().padding(12.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = if (aiMode == SkripsiAiMode.CHAT) 12.dp else 12.dp)
                    .padding(top = 4.dp, bottom = bottomClearance)
            ) {
                // Gemini-style Ultra-Clean Top Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!wideLayout && aiMode == SkripsiAiMode.CHAT) {
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("ai_open_history_button")
                        ) {
                            Icon(
                                Icons.Rounded.Menu,
                                contentDescription = "Riwayat Percakapan",
                                tint = GeminiInkPrimary
                            )
                        }
                    } else {
                        Spacer(Modifier.width(12.dp))
                    }

                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = if (!wideLayout && aiMode == SkripsiAiMode.CHAT) Arrangement.Center else Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GeminiBlueAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${BuildConfig.APP_DISPLAY_NAME} AI",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = GeminiInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (aiMode == SkripsiAiMode.CHAT) {
                        IconButton(
                            onClick = onNewConversation,
                            modifier = Modifier.testTag("ai_new_chat_button")
                        ) {
                            Icon(
                                Icons.Rounded.EditNote,
                                contentDescription = "Percakapan Baru",
                                tint = GeminiInkPrimary
                            )
                        }
                    } else if (!wideLayout) {
                        Spacer(Modifier.width(48.dp))
                    }
                }

                // Slim Centered Mode Switcher Pill (Chat | Riset AI | Template)
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = GeminiSurfaceMuted,
                        shape = CircleShape,
                        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val availableModes = remember(canUseAutoWriter) {
                                if (canUseAutoWriter) SkripsiAiMode.entries
                                else listOf(SkripsiAiMode.CHAT, SkripsiAiMode.TEMPLATE_COPY)
                            }
                            availableModes.forEach { mode ->
                                val selected = aiMode == mode || (!canUseAutoWriter && aiMode == SkripsiAiMode.AUTO_WRITER && mode == SkripsiAiMode.CHAT)
                                Surface(
                                    color = if (selected) GeminiCanvasWhite else Color.Transparent,
                                    shape = CircleShape,
                                    shadowElevation = if (selected) 1.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag(
                                            when (mode) {
                                                SkripsiAiMode.CHAT -> "ai_mode_chat_tab"
                                                SkripsiAiMode.AUTO_WRITER -> "ai_mode_autowriter_tab"
                                                SkripsiAiMode.TEMPLATE_COPY -> "ai_mode_template_copy_tab"
                                            }
                                        )
                                        .clickable { onSelectAiMode(mode) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 9.dp, horizontal = 6.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            when (mode) {
                                                SkripsiAiMode.CHAT -> Icons.Rounded.Search
                                                SkripsiAiMode.AUTO_WRITER -> Icons.Rounded.AutoAwesome
                                                SkripsiAiMode.TEMPLATE_COPY -> Icons.Rounded.Description
                                            },
                                            contentDescription = null,
                                            tint = if (selected) GeminiInkPrimary else GeminiInkMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) GeminiInkPrimary else GeminiInkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (canUseAutoWriter && aiMode == SkripsiAiMode.AUTO_WRITER) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        autoWriterContent()
                    }
                    return@Column
                }

                if (aiMode == SkripsiAiMode.TEMPLATE_COPY) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        templateCopyContent()
                    }
                    return@Column
                }

                if (pinnedTemplate != null) {
                    Surface(
                        color = GeminiBlueSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Konteks Template Aktif",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeminiBlueAccent
                                )
                                Text(
                                    pinnedTemplate.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GeminiInkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onClearPinnedTemplate) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Lepas konteks template",
                                    tint = GeminiInkMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                val lastAiMessageIndex = remember(messages) {
                    messages.indexOfLast { it.role != "user" }
                }

                // Conversation / Empty Greeting Area
                if (isChatEmpty) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val cleanName = userDisplayName.trim()
                        Text(
                            text = if (cleanName.isNotBlank()) "Halo, $cleanName" else "Halo, ada yang bisa dibantu?",
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Medium,
                            color = GeminiInkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tanya apa saja, cari referensi web terkini, atau unggah PDF/DOCX/foto.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = GeminiInkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 360.dp)
                        )
                        Spacer(Modifier.height(20.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                "Rumusan masalah ekonomi syariah",
                                "Tabel kualitatif vs kuantitatif",
                                "Hitung rata-rata & simpangan baku",
                                "Tips Latar Belakang makalah"
                            ).forEach { starter ->
                                Surface(
                                    color = GeminiCanvasWhite,
                                    shape = RoundedCornerShape(22.dp),
                                    border = BorderStroke(1.dp, GeminiPillBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSendMessage(starter) }
                                ) {
                                    Text(
                                        text = starter,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = GeminiInkPrimary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 14.dp, start = 4.dp, end = 4.dp)
                    ) {
                        itemsIndexed(
                            items = messages,
                            key = { idx, msg -> msg.id.ifBlank { "${msg.orderIndex}_${msg.role}_$idx" } }
                        ) { idx, msg ->
                            if (msg.role == "user") {
                                UserMessageBubble(
                                    message = msg,
                                    onCopy = { copyText(context, msg.text, onNotify) },
                                    onEdit = {
                                        editingMsg = msg
                                        editDraft = msg.text
                                    }
                                )
                            } else {
                                val showFollowUps = !streamState.isGenerating && idx == lastAiMessageIndex
                                AiMessageBubble(
                                    text = msg.text,
                                    grounding = msg.parsedGrounding,
                                    isStreaming = false,
                                    showFollowUps = showFollowUps,
                                    onFollowUpClick = onSendMessage,
                                    onCopy = { copyText(context, msg.text, onNotify) },
                                    onCopySnippet = { snippet -> copyText(context, snippet, onNotify) },
                                    onRegenerate = { onRegenerateAnswer(msg) },
                                    onShare = { shareText(context, msg.text) },
                                    onUseInEditor = { sendToEditorText = msg.text },
                                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                                )
                            }
                        }

                        if (streamState.isGenerating || streamState.streamingText.isNotBlank()) {
                            item(key = "streaming_bubble") {
                                AiMessageBubble(
                                    text = streamState.streamingText,
                                    grounding = streamState.streamingGrounding,
                                    isStreaming = streamState.isGenerating,
                                    statusLabel = streamState.statusLabel,
                                    showFollowUps = false,
                                    onFollowUpClick = {},
                                    onCopy = { copyText(context, streamState.streamingText, onNotify) },
                                    onCopySnippet = { snippet -> copyText(context, snippet, onNotify) },
                                    onRegenerate = {},
                                    onShare = { shareText(context, streamState.streamingText) },
                                    onUseInEditor = { sendToEditorText = streamState.streamingText },
                                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                                )
                            }
                        }
                    }
                }

                if (!streamState.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = streamState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF991B1B),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                // Gemini-Style Unified Single-Layer Floating Bottom Pill Composer
                Surface(
                    color = GeminiCanvasWhite,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, GeminiPillBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp)) {
                        if (attachments.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                attachments.forEach { att ->
                                    Surface(
                                        color = GeminiBlueSoft,
                                        shape = CircleShape
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                if (att.isImage) Icons.Rounded.Image else Icons.Rounded.Description,
                                                contentDescription = null,
                                                tint = GeminiBlueAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                att.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GeminiInkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            IconButton(onClick = { onRemoveAttachment(att.id) }) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Hapus lampiran",
                                                    tint = GeminiInkMuted,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = {
                                Text(
                                    "Tanya ${BuildConfig.APP_DISPLAY_NAME} AI...",
                                    color = GeminiInkMuted,
                                    fontSize = 15.sp
                                )
                            },
                            maxLines = 5,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 15.5.sp,
                                color = GeminiInkPrimary
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                                focusedTextColor = GeminiInkPrimary,
                                unfocusedTextColor = GeminiInkPrimary,
                                cursorColor = GeminiBlueAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .testTag("ai_message_input")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                IconButton(
                                    onClick = { showPlusMenu = true },
                                    modifier = Modifier.testTag("ai_plus_menu_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.Add,
                                        contentDescription = "Tambahkan file atau gambar",
                                        tint = GeminiInkPrimary
                                    )
                                }
                                DropdownMenu(
                                    expanded = showPlusMenu,
                                    onDismissRequest = { showPlusMenu = false },
                                    containerColor = GeminiCanvasWhite,
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Dokumen (PDF, DOCX, TXT)", color = GeminiInkPrimary) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = GeminiInkPrimary)
                                        },
                                        onClick = {
                                            showPlusMenu = false
                                            docPicker.launch(
                                                arrayOf(
                                                    "application/pdf",
                                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                    "text/plain"
                                                )
                                            )
                                        },
                                        modifier = Modifier.testTag("ai_upload_doc_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Gambar / Foto Soal", color = GeminiInkPrimary) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Image, contentDescription = null, tint = GeminiInkPrimary)
                                        },
                                        onClick = {
                                            showPlusMenu = false
                                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        modifier = Modifier.testTag("ai_upload_image_button")
                                    )
                                }
                            }

                            // Compact 1-tap Google Search Grounding chip
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ai_toggle_web_search")
                                    .clickable { onToggleWebSearch(!useWebSearch) }
                            ) {
                                Surface(
                                    color = if (useWebSearch) GeminiBlueSoft else GeminiSendIdleBg,
                                    shape = CircleShape
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Language,
                                            contentDescription = null,
                                            tint = if (useWebSearch) GeminiBlueAccent else GeminiInkMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (useWebSearch) "Search" else "Search Off",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = if (useWebSearch) GeminiBlueAccent else GeminiInkMuted
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            if (streamState.isGenerating) {
                                IconButton(
                                    onClick = onStopGeneration,
                                    modifier = Modifier.testTag("ai_stop_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(GeminiSendIdleBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Stop,
                                            contentDescription = "Hentikan jawaban",
                                            tint = GeminiInkPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                val canSend = input.isNotBlank() || attachments.isNotEmpty()
                                IconButton(
                                    onClick = {
                                        if (canSend) {
                                            onSendMessage(input)
                                            input = ""
                                        }
                                    },
                                    enabled = canSend,
                                    modifier = Modifier.testTag("ai_send_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(if (canSend) GeminiSendReadyBg else GeminiSendIdleBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = "Kirim pesan",
                                            tint = if (canSend) GeminiSendReadyInk else GeminiInkSubtle,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiHistoryPanel(
    conversations: List<AiChatConversation>,
    activeChatId: String?,
    onNewChat: () -> Unit,
    onSelect: (String) -> Unit,
    onRename: (AiChatConversation) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onNewChat,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = DockActivePill, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Percakapan Baru", fontWeight = FontWeight.Bold)
        }
        Text("Riwayat Chat", style = MaterialTheme.typography.labelLarge, color = MintGlow)
        HorizontalDivider(color = HairlineBorder)
        if (conversations.isEmpty()) {
            Text(
                "Belum ada riwayat percakapan tersimpan.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedOnDark
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                itemsIndexed(conversations, key = { _, conv -> conv.id }) { _, conv ->
                    val selected = conv.id == activeChatId
                    Surface(
                        color = if (selected) AccentCobaltSoft else PillSurfaceNeutral,
                        shape = RoundedCornerShape(14.dp),
                        border = if (selected) BorderStroke(1.dp, ObsidianBlack) else null,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(conv.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    conv.title.ifBlank { "Percakapan" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextOnDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (conv.lastMessagePreview.isNotBlank()) {
                                    Text(
                                        conv.lastMessagePreview,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMutedOnDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(onClick = { onRename(conv) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Ubah nama", tint = TextMutedOnDark, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { onDelete(conv.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus chat", tint = TextMutedOnDark, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(
    message: AiChatMessage,
    onCopy: () -> Unit,
    onEdit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            color = GeminiUserBubbleBg,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp),
            modifier = Modifier.padding(start = 52.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (message.attachmentSummary.isNotBlank()) {
                    StatusPill(
                        text = "📎 ${message.attachmentSummary}",
                        containerColor = Color.White,
                        contentColor = GeminiInkPrimary
                    )
                }
                Text(
                    text = message.text,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = GeminiInkPrimary
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCopy) {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Salin pertanyaan",
                    tint = GeminiInkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Edit pesan",
                    tint = GeminiInkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    text: String,
    grounding: AiChatGroundingPayload,
    isStreaming: Boolean,
    statusLabel: String = "",
    showFollowUps: Boolean = false,
    onFollowUpClick: (String) -> Unit,
    onCopy: () -> Unit,
    onCopySnippet: (String) -> Unit,
    onRegenerate: () -> Unit,
    onShare: () -> Unit,
    onUseInEditor: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var sourcesExpanded by remember { mutableStateOf(false) }
    val domainPills = remember(grounding.sources) {
        grounding.sources
            .mapNotNull { src ->
                val d = src.resolvedDomain()
                if (d.isBlank()) null else d to src.url.takeIf { src.isClickableWebUrl() }
            }
            .distinctBy { it.first.lowercase() }
            .take(5)
    }
    val followUpSuggestions = remember(text, showFollowUps) {
        if (showFollowUps && text.isNotBlank()) extractFollowUpSuggestions(text) else emptyList()
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (grounding.fallbackNotice.isNotBlank()) {
            Surface(
                color = GeminiSurfaceMuted,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = GeminiInkMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = grounding.fallbackNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = GeminiInkMuted
                    )
                }
            }
        }

        if (isStreaming && text.isBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 6.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = GeminiBlueAccent
                )
                Text(
                    text = statusLabel.ifBlank { "Berpikir..." },
                    fontSize = 14.5.sp,
                    color = GeminiInkMuted
                )
            }
        } else {
            GeminiMarkdownResponse(
                rawText = text,
                supports = grounding.supports,
                maxSourceCount = grounding.sources.size,
                isStreaming = isStreaming,
                onCopySnippet = onCopySnippet
            )
            if (isStreaming) {
                Text(
                    text = statusLabel.ifBlank { "Sedang menulis..." },
                    style = MaterialTheme.typography.labelSmall,
                    color = GeminiBlueAccent
                )
            }
        }

        if (grounding.sources.isNotEmpty() || grounding.webSearchQueries.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Language,
                        contentDescription = null,
                        tint = GeminiBlueAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (grounding.sources.isNotEmpty()) {
                            "Sumber (${grounding.sources.size})"
                        } else {
                            "Pencarian Web"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = GeminiInkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ai_sources_toggle")
                            .clickable { sourcesExpanded = !sourcesExpanded }
                    ) {
                        Surface(
                            color = GeminiBlueSoft,
                            shape = CircleShape
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (sourcesExpanded) "Tutup" else "Lihat detail",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = GeminiBlueAccent
                                )
                                Icon(
                                    if (sourcesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (sourcesExpanded) "Tutup sumber" else "Tampilkan sumber",
                                    tint = GeminiBlueAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                if (domainPills.isNotEmpty() && !sourcesExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        domainPills.forEach { (domain, url) ->
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = !url.isNullOrBlank()) {
                                        if (!url.isNullOrBlank()) onOpenUrl(url)
                                    }
                            ) {
                                Surface(
                                    color = GeminiSurfaceMuted,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, GeminiPillBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = GeminiBlueAccent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = domain,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GeminiInkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = sourcesExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (grounding.webSearchQueries.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                grounding.webSearchQueries.forEach { q ->
                                    Surface(
                                        color = GeminiSurfaceMuted,
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, GeminiPillBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Search,
                                                contentDescription = null,
                                                tint = GeminiInkMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = q,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GeminiInkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        grounding.sources.forEachIndexed { idx, src ->
                            val clickable = src.isClickableWebUrl()
                            val domainLabel = src.resolvedDomain()
                            Surface(
                                color = GeminiSurfaceMuted,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GeminiPillBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_source_card_${idx + 1}")
                                    .clickable(enabled = clickable) { onOpenUrl(src.url) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(GeminiBlueAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = src.title.ifBlank { domainLabel.ifBlank { src.url } },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GeminiInkPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (domainLabel.isNotBlank()) {
                                            Text(
                                                text = domainLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GeminiBlueAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (src.snippet.isNotBlank()) {
                                            Text(
                                                text = src.snippet,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GeminiInkMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (clickable) {
                                        Icon(
                                            Icons.Rounded.OpenInNew,
                                            contentDescription = "Buka sumber ${idx + 1}",
                                            tint = GeminiBlueAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (followUpSuggestions.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Jika ingin mendalami bagian tertentu:",
                    fontSize = 14.sp,
                    color = GeminiInkPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    followUpSuggestions.take(2).forEach { suggestion ->
                        Surface(
                            color = GeminiSurfaceMuted,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { onFollowUpClick(suggestion) }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = GeminiInkPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Rounded.SubdirectoryArrowRight,
                                    contentDescription = null,
                                    tint = GeminiInkMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!isStreaming && text.isNotBlank()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = onCopy) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Salin jawaban",
                        tint = GeminiInkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onRegenerate) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = "Buat ulang jawaban",
                        tint = GeminiInkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Bagikan jawaban",
                        tint = GeminiInkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                OutlinedButton(
                    onClick = onUseInEditor,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, GeminiPillBorder),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Description,
                        contentDescription = null,
                        tint = GeminiInkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Gunakan di Editor",
                        style = MaterialTheme.typography.labelSmall,
                        color = GeminiInkPrimary
                    )
                }
            }

            if (showFollowUps) {
                Text(
                    text = "${BuildConfig.APP_DISPLAY_NAME} AI dapat membuat kesalahan. Periksa kembali sitasi & informasi penting.",
                    fontSize = 11.5.sp,
                    color = GeminiInkSubtle,
                    modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                )
            }
        }
    }
}

private fun copyText(context: Context, text: String, onNotify: (String) -> Unit) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("${BuildConfig.APP_DISPLAY_NAME} AI", text))
    onNotify("Jawaban disalin ke clipboard.")
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan Jawaban ${BuildConfig.APP_DISPLAY_NAME} AI"))
}
