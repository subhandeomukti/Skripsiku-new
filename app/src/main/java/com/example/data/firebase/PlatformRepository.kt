package com.example.data.firebase

import com.example.data.model.AiChatConversation
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSource
import com.example.data.model.BuiltinTemplateCatalog
import com.example.data.model.LibraryTemplateItem
import com.example.data.model.ReportStatus
import com.example.data.model.TemplateReportItem
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PlatformRepository(private val db: FirebaseFirestore) {

    private fun libraryRef() = db.collection("library_templates")
    private fun reportsRef() = db.collection("template_reports")
    private fun aiChatsRef(uid: String) = db.collection("users").document(uid).collection("ai_chats")
    private fun aiMessagesRef(uid: String, chatId: String) = aiChatsRef(uid).document(chatId).collection("messages")

    // -------------------- Perpustakaan Template --------------------

    fun observePublishedTemplates(): Flow<List<LibraryTemplateItem>> = callbackFlow {
        val reg = libraryRef()
            .whereEqualTo("isPublished", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "library_templates")
                    trySend(BuiltinTemplateCatalog.all)
                    return@addSnapshotListener
                }
                val cloud = snap?.documents?.mapNotNull { it.toObject(LibraryTemplateItem::class.java) }.orEmpty()
                val cloudIds = cloud.map { it.id }.toSet()
                val merged = cloud + BuiltinTemplateCatalog.all.filterNot { it.id in cloudIds }
                trySend(merged)
            }
        awaitClose { reg.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        handleFirestoreError(err, OperationType.LIST, "library_templates")
        emit(BuiltinTemplateCatalog.all)
    }

    suspend fun publishTemplate(item: LibraryTemplateItem): Result<String> {
        val id = item.id.takeIf { it.isNotBlank() && it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
            ?: "tpl_${System.currentTimeMillis()}"
        val path = "library_templates/$id"
        return try {
            val todayLabel = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
            val payload = hashMapOf<String, Any>(
                "name" to item.name.trim().ifBlank { "Template Baru" }.take(180),
                "category" to item.parsedCategory.name,
                "description" to item.description.trim().take(2000),
                "creatorOrSource" to item.creatorOrSource.trim().ifBlank { "Kontributor Mahasiswa" }.take(150),
                "institution" to item.institution.trim().ifBlank { "Umum / Nasional" }.take(150),
                "updatedLabel" to item.updatedLabel.ifBlank { todayLabel }.take(60),
                "popularityScore" to item.popularityScore.coerceIn(0L, 1_000_000L),
                "docType" to item.parsedDocType.name,
                "campusTemplate" to item.campusTemplate.trim().ifBlank { "SN-Dikti" }.take(60),
                "marginTopCm" to item.marginTopCm.coerceIn(1.0, 6.0),
                "marginLeftCm" to item.marginLeftCm.coerceIn(1.0, 6.0),
                "marginRightCm" to item.marginRightCm.coerceIn(1.0, 6.0),
                "marginBottomCm" to item.marginBottomCm.coerceIn(1.0, 6.0),
                "fontName" to item.fontName.trim().ifBlank { "Times New Roman" }.take(60),
                "fontSizePt" to item.fontSizePt.coerceIn(10L, 14L),
                "lineSpacing" to item.lineSpacing.coerceIn(1.0, 2.5),
                "citationStyle" to item.parsedCitationStyle.name,
                "citationMode" to item.parsedCitationMode.name,
                "journalColumns" to item.journalColumns.coerceIn(1L, 2L),
                "sectionsSummary" to item.sectionsSummary.trim().take(1000),
                "rulesSummary" to item.rulesSummary.trim().take(1000),
                "previewLines" to item.previewLines.trim().take(3000),
                "fileUrl" to item.fileUrl.trim().take(1000),
                "storagePath" to item.storagePath.trim().take(400),
                "isBuiltin" to item.isBuiltin,
                "isPublished" to item.isPublished,
                "submittedByUid" to item.submittedByUid.take(128),
                "submittedByEmail" to item.submittedByEmail.take(150),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            libraryRef().document(id).set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLibraryTemplate(templateId: String): Result<Unit> {
        val path = "library_templates/$templateId"
        return try {
            libraryRef().document(templateId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- Report / Usulan Template --------------------

    fun observeMyReports(uid: String): Flow<List<TemplateReportItem>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val reg = reportsRef()
                .whereEqualTo("submittedByUid", uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "template_reports")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toObject(TemplateReportItem::class.java) }
                        ?.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                        .orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, "template_reports")
            emit(emptyList())
        }
    }

    fun observeAllReports(enabled: Boolean): Flow<List<TemplateReportItem>> {
        if (!enabled) return flowOf(emptyList())
        return callbackFlow {
            val reg = reportsRef()
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "template_reports")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toObject(TemplateReportItem::class.java) }
                        ?.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                        .orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, "template_reports")
            emit(emptyList())
        }
    }

    suspend fun submitReport(report: TemplateReportItem, reportId: String = ""): Result<String> {
        val id = reportId.takeIf { it.isNotBlank() && it.matches(Regex("^[a-zA-Z0-9_\\-]+$")) }
            ?: "rep_${System.currentTimeMillis()}"
        val path = "template_reports/$id"
        return try {
            val payload = hashMapOf<String, Any>(
                "submissionType" to report.parsedSubmissionType.name,
                "targetTemplateId" to report.targetTemplateId.take(128),
                "targetTemplateName" to report.targetTemplateName.take(180),
                "templateName" to report.templateName.trim().take(180),
                "institution" to report.institution.trim().take(150),
                "category" to report.parsedCategory.name,
                "description" to report.description.trim().take(3000),
                "reasonOrDetail" to report.reasonOrDetail.trim().take(3000),
                "problemType" to report.parsedProblemType.name,
                "attachmentName" to report.attachmentName.take(200),
                "attachmentUrl" to report.attachmentUrl.take(1000),
                "attachmentStoragePath" to report.attachmentStoragePath.take(400),
                "attachmentMime" to report.attachmentMime.take(150),
                "screenshotName" to report.screenshotName.take(200),
                "screenshotUrl" to report.screenshotUrl.take(1000),
                "screenshotStoragePath" to report.screenshotStoragePath.take(400),
                "status" to ReportStatus.MENUNGGU.name,
                "adminNote" to "",
                "aiHint" to report.aiHint.take(1500),
                "publishedTemplateId" to "",
                "submittedByUid" to report.submittedByUid.take(128),
                "submittedByEmail" to report.submittedByEmail.take(150),
                "submittedByName" to report.submittedByName.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            reportsRef().document(id).set(payload).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resubmitReportAfterRevision(
        reportId: String,
        templateName: String,
        institution: String,
        description: String,
        reasonOrDetail: String
    ): Result<Unit> {
        val path = "template_reports/$reportId"
        return try {
            reportsRef().document(reportId).update(
                hashMapOf<String, Any>(
                    "templateName" to templateName.trim().take(180),
                    "institution" to institution.trim().take(150),
                    "description" to description.trim().take(3000),
                    "reasonOrDetail" to reasonOrDetail.trim().take(3000),
                    "status" to ReportStatus.MENUNGGU.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(
        reportId: String,
        status: ReportStatus,
        adminNote: String,
        publishedTemplateId: String = "",
        aiHint: String? = null
    ): Result<Unit> {
        val path = "template_reports/$reportId"
        return try {
            val updates = hashMapOf<String, Any>(
                "status" to status.name,
                "adminNote" to adminNote.trim().take(1500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (publishedTemplateId.isNotBlank()) {
                updates["publishedTemplateId"] = publishedTemplateId.take(128)
            }
            if (aiHint != null) {
                updates["aiHint"] = aiHint.take(1500)
            }
            reportsRef().document(reportId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReport(reportId: String): Result<Unit> {
        val path = "template_reports/$reportId"
        return try {
            reportsRef().document(reportId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- SkripsiKu AI Chats --------------------

    fun observeAiChats(uid: String): Flow<List<AiChatConversation>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/ai_chats"
        return callbackFlow {
            val reg = aiChatsRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toObject(AiChatConversation::class.java) }.orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    fun observeAiMessages(uid: String, chatId: String): Flow<List<AiChatMessage>> {
        if (uid.isBlank() || chatId.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/ai_chats/$chatId/messages"
        return callbackFlow {
            val reg = aiMessagesRef(uid, chatId)
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toObject(AiChatMessage::class.java) }.orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    suspend fun createAiChat(uid: String, title: String, pinnedContextLabel: String = ""): Result<String> {
        val chatId = "chat_${System.currentTimeMillis()}"
        val path = "users/$uid/ai_chats/$chatId"
        return try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Percakapan Baru" }.take(160),
                "lastMessagePreview" to "",
                "messageCount" to 0L,
                "pinnedContextLabel" to pinnedContextLabel.trim().take(180),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            aiChatsRef(uid).document(chatId).set(payload).await()
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameAiChat(uid: String, chatId: String, newTitle: String): Result<Unit> {
        val path = "users/$uid/ai_chats/$chatId"
        return try {
            aiChatsRef(uid).document(chatId).update(
                hashMapOf<String, Any>(
                    "title" to newTitle.trim().ifBlank { "Percakapan Baru" }.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAiChatMeta(uid: String, chatId: String, title: String? = null, preview: String, messageCount: Long): Result<Unit> {
        val path = "users/$uid/ai_chats/$chatId"
        return try {
            val updates = hashMapOf<String, Any>(
                "lastMessagePreview" to preview.replace("\n", " ").trim().take(280),
                "messageCount" to messageCount.coerceIn(0L, 5000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!title.isNullOrBlank()) {
                updates["title"] = title.trim().take(160)
            }
            aiChatsRef(uid).document(chatId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiChat(uid: String, chatId: String): Result<Unit> {
        val path = "users/$uid/ai_chats/$chatId"
        return try {
            val msgs = aiMessagesRef(uid, chatId).get().await()
            if (!msgs.isEmpty) {
                val batch = db.batch()
                msgs.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            aiChatsRef(uid).document(chatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiMessage(
        uid: String,
        chatId: String,
        role: String,
        text: String,
        attachmentSummary: String = "",
        sources: List<AiChatSource> = emptyList(),
        sourcesJsonOverride: String = "",
        orderIndex: Long
    ): Result<String> {
        val safeRole = if (role == "model") "model" else "user"
        val msgId = "msg_${System.currentTimeMillis()}_${orderIndex}"
        val path = "users/$uid/ai_chats/$chatId/messages/$msgId"
        return try {
            val encodedSources = sourcesJsonOverride.ifBlank { AiChatSource.encodeList(sources) }.take(9000)
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "conversationId" to chatId,
                "role" to safeRole,
                "text" to text.take(100000),
                "attachmentSummary" to attachmentSummary.take(500),
                "sourcesJson" to encodedSources,
                "orderIndex" to orderIndex.coerceIn(0L, 10000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            aiMessagesRef(uid, chatId).document(msgId).set(payload).await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAiMessageText(uid: String, chatId: String, messageId: String, newText: String): Result<Unit> {
        val path = "users/$uid/ai_chats/$chatId/messages/$messageId"
        return try {
            aiMessagesRef(uid, chatId).document(messageId).update(
                hashMapOf<String, Any>(
                    "text" to newText.take(100000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiMessagesFrom(uid: String, chatId: String, fromOrderIndexInclusive: Long): Result<Unit> {
        val path = "users/$uid/ai_chats/$chatId/messages"
        return try {
            val snap = aiMessagesRef(uid, chatId)
                .whereGreaterThanOrEqualTo("orderIndex", fromOrderIndexInclusive)
                .get()
                .await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    @Suppress("unused")
    private fun DocumentSnapshot.safeString(key: String): String = getString(key).orEmpty()
}
