package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicDocument
import com.example.data.firebase.UserActivityLog
import com.example.ui.theme.AccentCobalt
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.GlassDarkCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HairlineBorderStrong
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MintGlow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.StatusPill
import com.example.ui.theme.SurfaceSubtle
import com.example.ui.theme.TextMutedOnDark
import com.example.ui.theme.TextOnDark

@Composable
fun AdminUserDocumentsScreen(
    userLog: UserActivityLog,
    documents: List<AcademicDocument>,
    isLoading: Boolean,
    onOpenDocumentEditor: (String, String) -> Unit, // (userId, docId)
    onDeleteDocument: (String, String) -> Unit, // (userId, docId)
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var pendingDeleteDoc by remember { mutableStateOf<AcademicDocument?>(null) }

    val filteredDocs = remember(documents, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) documents
        else documents.filter {
            it.title.lowercase().contains(q) ||
                it.courseName.lowercase().contains(q) ||
                it.authorName.lowercase().contains(q) ||
                it.campusName.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("admin_user_docs_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_user_docs_back")) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali", tint = TextOnDark)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kelola Naskah: ${userLog.email.ifBlank { userLog.displayName }}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextOnDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${documents.size} dokumen naskah ditemukan",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark
                    )
                }
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MintGlow, modifier = Modifier.size(24.dp))
            }
        }

        item {
            GlassDarkCard {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = InkSecondary)
                    },
                    placeholder = { Text("Cari judul naskah, mata kuliah, penulis…") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ObsidianBlack,
                        unfocusedBorderColor = HairlineBorderStrong,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                        cursorColor = ObsidianBlack
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("admin_doc_search_input")
                )
            }
        }

        if (filteredDocs.isEmpty()) {
            item {
                GlassDarkCard {
                    Text(
                        text = if (isLoading) "Memuat dokumen pengguna..." else "Pengguna ini belum memiliki naskah dokumen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedOnDark,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            }
        } else {
            items(filteredDocs, key = { it.id }) { doc ->
                Surface(
                    color = SurfaceSubtle,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth().testTag("admin_doc_item_${doc.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = doc.docType,
                                containerColor = ObsidianBlack,
                                contentColor = Color.White
                            )
                            StatusPill(
                                text = "${doc.wordCount} kata",
                                containerColor = AccentCobalt.copy(alpha = 0.15f),
                                contentColor = AccentCobalt
                            )
                        }
                        Text(
                            text = doc.title.ifBlank { "Naskah Tanpa Judul" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextOnDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Penulis: ${doc.authorName.ifBlank { userLog.displayName }} · Kampus: ${doc.campusName.ifBlank { "-" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedOnDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onOpenDocumentEditor(userLog.userId, doc.id) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_edit_doc_${doc.id}")
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Buka & Edit Judul/Isi", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { pendingDeleteDoc = doc },
                                modifier = Modifier.testTag("admin_delete_doc_${doc.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus dokumen",
                                    tint = CoralAlert,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val targetDel = pendingDeleteDoc
    if (targetDel != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteDoc = null },
            title = { Text("Hapus Naskah Ini?") },
            text = { Text("Naskah \"${targetDel.title}\" milik ${userLog.email} akan dihapus permanen beserta seluruh bab dan referensinya.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDocument(userLog.userId, targetDel.id)
                        pendingDeleteDoc = null
                    },
                    modifier = Modifier.testTag("confirm_admin_delete_doc")
                ) {
                    Text("Hapus Permanen", color = CoralAlert, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDoc = null }) {
                    Text("Batal")
                }
            }
        )
    }
}
