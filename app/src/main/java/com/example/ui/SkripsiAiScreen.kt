package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AcademicDocument
import com.example.data.model.AiChatConversation
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSource
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.PendingAiAttachment
import com.example.ui.theme.DockActivePill
import com.example.ui.theme.FrostedLightCard
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.GlassDarkPanel
import com.example.ui.theme.InkDarkTeal
import com.example.ui.theme.LuminousBlueGlow
import com.example.ui.theme.LuminousBlueLight
import com.example.ui.theme.MintGlow
import com.example.ui.theme.StatusPill
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@OptIn(ExperimentalMaterial3Api::class)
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
    onOpenAutoWriter: () -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var input by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).height(460.dp)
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
        val wideLayout = maxWidth >= 760.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (wideLayout) {
                Surface(
                    color = GlassDarkPanel.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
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
                    .padding(horizontal = 12.dp)
                    .padding(top = 8.dp, bottom = 92.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!wideLayout) {
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("ai_open_history_button")
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = "Riwayat Percakapan", tint = TextOnDark)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(LuminousBlueLight, DockActivePill))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SkripsiKu AI",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Asisten umum & akademik · Streaming",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onNewConversation,
                        modifier = Modifier.testTag("ai_new_chat_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Percakapan Baru", tint = MintGlow)
                    }
                }

                // Quick mode row (Auto-Writer shortcut + Web Search toggle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = useWebSearch,
                        onClick = { onToggleWebSearch(!useWebSearch) },
                        leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (useWebSearch) "Cari Internet: ON" else "Cari Internet") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DockActivePill,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = MintGlow,
                            containerColor = Color.White.copy(alpha = 0.14f),
                            labelColor = TextOnDark,
                            iconColor = MintGlow
                        ),
                        modifier = Modifier.testTag("ai_toggle_web_search")
                    )
                    FilterChip(
                        selected = false,
                        onClick = onOpenAutoWriter,
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Subhan Deo Mukti AI (Auto-Writer)") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            labelColor = MintGlow,
                            iconColor = MintGlow
                        ),
                        modifier = Modifier.testTag("ai_open_autowriter_chip")
                    )
                }

                if (pinnedTemplate != null) {
                    Surface(
                        color = MintGlow.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Konteks Template Aktif", style = MaterialTheme.typography.labelSmall, color = MintGlow)
                                Text(
                                    pinnedTemplate.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextOnDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = onClearPinnedTemplate) {
                                Icon(Icons.Rounded.Close, contentDescription = "Lepas konteks template", tint = TextOnDark, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Messages Area
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    if (messages.isEmpty() && !streamState.isGenerating) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassDarkCard {
                                    Text(
                                        "Halo! Saya SkripsiKu AI ✨",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = TextOnDark
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tanyakan apa saja — pengetahuan umum, ekonomi, agama, teknologi, perhitungan, soal kuliah, atau unggah PDF/DOCX/foto materi untuk dianalisis.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMutedOnDark
                                    )
                                }
                                listOf(
                                    "Buatkan 3 rumusan masalah penelitian tentang ekonomi syariah digital",
                                    "Jelaskan perbedaan penelitian kualitatif dan kuantitatif dengan tabel",
                                    "Bantu hitung rata-rata & simpangan baku dari data 70, 75, 80, 85, 90",
                                    "Apa tips menulis Latar Belakang makalah agar sistematis dan akademik?"
                                ).forEach { starter ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSendMessage(starter) }
                                    ) {
                                        Text(
                                            text = starter,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextOnDark,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(messages, key = { it.id.ifBlank { "${it.orderIndex}_${it.role}" } }) { msg ->
                            if (msg.role == "user") {
                                UserMessageBubble(
                                    message = msg,
                                    onEdit = {
                                        editingMsg = msg
                                        editDraft = msg.text
                                    }
                                )
                            } else {
                                AiMessageBubble(
                                    text = msg.text,
                                    sources = msg.parsedSources,
                                    isStreaming = false,
                                    onCopy = { copyText(context, msg.text, onNotify) },
                                    onRegenerate = { onRegenerateAnswer(msg) },
                                    onShare = { shareText(context, msg.text) },
                                    onUseInEditor = { sendToEditorText = msg.text },
                                    onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                                )
                            }
                        }
                    }

                    if (streamState.isGenerating || streamState.streamingText.isNotBlank()) {
                        item(key = "streaming_bubble") {
                            AiMessageBubble(
                                text = streamState.streamingText,
                                sources = streamState.streamingSources,
                                isStreaming = streamState.isGenerating,
                                statusLabel = streamState.statusLabel,
                                onCopy = { copyText(context, streamState.streamingText, onNotify) },
                                onRegenerate = {},
                                onShare = { shareText(context, streamState.streamingText) },
                                onUseInEditor = { sendToEditorText = streamState.streamingText },
                                onOpenUrl = { url -> runCatching { uriHandler.openUri(url) } }
                            )
                        }
                    }
                }

                if (!streamState.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = Color(0xCC7F1D1D),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = streamState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Attachment preview chips
                if (attachments.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        attachments.forEach { att ->
                            Surface(
                                color = MintGlow.copy(alpha = 0.2f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        if (att.isImage) Icons.Rounded.Image else Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = MintGlow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        att.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextOnDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                    IconButton(onClick = { onRemoveAttachment(att.id) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Hapus lampiran", tint = TextOnDark, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Input Bar
                Surface(
                    color = GlassDarkPanel.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        IconButton(
                            onClick = {
                                docPicker.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "text/plain"
                                    )
                                )
                            },
                            modifier = Modifier.testTag("ai_upload_doc_button")
                        ) {
                            Icon(Icons.Rounded.AttachFile, contentDescription = "Unggah Dokumen PDF/DOCX", tint = TextMutedOnDark)
                        }
                        IconButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("ai_upload_image_button")
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = "Unggah Gambar / Foto Soal", tint = TextMutedOnDark)
                        }
                        OutlinedTextField(
                            value = input,
                            onValueChange = { input = it },
                            placeholder = { Text("Tanya SkripsiKu AI...", color = TextMutedOnDark, style = MaterialTheme.typography.bodySmall) },
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = TextOnDark,
                                unfocusedTextColor = TextOnDark,
                                cursorColor = MintGlow
                            ),
                            modifier = Modifier.weight(1f).testTag("ai_message_input")
                        )
                        if (streamState.isGenerating) {
                            IconButton(
                                onClick = onStopGeneration,
                                modifier = Modifier
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .testTag("ai_stop_button")
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Hentikan jawaban", tint = Color.White)
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    if (input.isNotBlank() || attachments.isNotEmpty()) {
                                        onSendMessage(input)
                                        input = ""
                                    }
                                },
                                modifier = Modifier
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(DockActivePill)
                                    .testTag("ai_send_button")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = "Kirim pesan", tint = Color.White)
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
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        if (conversations.isEmpty()) {
            Text(
                "Belum ada riwayat percakapan tersimpan.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedOnDark
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(conversations, key = { it.id }) { conv ->
                    val selected = conv.id == activeChatId
                    Surface(
                        color = if (selected) DockActivePill.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(14.dp),
                        border = if (selected) BorderStroke(1.dp, LuminousBlueGlow) else null,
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
    onEdit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            color = DockActivePill.copy(alpha = 0.92f),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp),
            modifier = Modifier.padding(start = 42.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (message.attachmentSummary.isNotBlank()) {
                    StatusPill(
                        text = "📎 ${message.attachmentSummary}",
                        containerColor = Color.White.copy(alpha = 0.2f),
                        contentColor = Color.White
                    )
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
            }
        }
        IconButton(onClick = onEdit) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit pesan", tint = TextMutedOnDark, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun AiMessageBubble(
    text: String,
    sources: List<AiChatSource>,
    isStreaming: Boolean,
    statusLabel: String = "",
    onCopy: () -> Unit,
    onRegenerate: () -> Unit,
    onShare: () -> Unit,
    onUseInEditor: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(end = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FrostedLightCard(padding = 14.dp) {
            if (isStreaming && text.isBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = DockActivePill)
                    Text(
                        text = statusLabel.ifBlank { "SkripsiKu AI sedang berpikir..." },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkDarkTeal
                    )
                }
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkDarkTeal,
                    lineHeight = 21.sp
                )
                if (isStreaming) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Sedang menulis...",
                        style = MaterialTheme.typography.labelSmall,
                        color = DockActivePill
                    )
                }
            }

            if (sources.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFCBD5E1))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sumber Internet / Akademik Terverifikasi:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = DockActivePill
                )
                Spacer(Modifier.height(4.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    sources.forEach { src ->
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = src.url.startsWith("http")) { onOpenUrl(src.url) }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = DockActivePill, modifier = Modifier.size(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(src.title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = InkDarkTeal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (src.snippet.isNotBlank()) {
                                        Text(src.snippet, style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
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
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin jawaban", tint = TextOnDark, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRegenerate) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Buat ulang jawaban", tint = TextOnDark, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "Bagikan jawaban", tint = TextOnDark, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onUseInEditor,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Gunakan di Editor", style = MaterialTheme.typography.labelSmall, color = MintGlow)
                }
            }
        }
    }
}

private fun copyText(context: Context, text: String, onNotify: (String) -> Unit) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("SkripsiKu AI", text))
    onNotify("Jawaban disalin ke clipboard.")
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan Jawaban SkripsiKu AI"))
}
