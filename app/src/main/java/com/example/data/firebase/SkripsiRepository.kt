package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AcademicDocument
import com.example.data.model.CampusTemplate
import com.example.data.model.DefaultTemplates
import com.example.data.model.DiagramItem
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentStatus
import com.example.data.model.DocumentType
import com.example.data.model.ReferenceItem
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SkripsiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureProfileInitialized(displayName: String, email: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val profile = UserProfile(
                    userId = uid,
                    displayName = displayName.trim().take(100).ifBlank { "Mahasiswa" },
                    email = email.trim().take(150),
                    dailyWordGoal = 500L,
                    totalWordsWritten = 0L
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        university: String,
        studyProgram: String,
        nim: String,
        dailyWordGoal: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Belum login"))
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim().take(100).ifBlank { "Mahasiswa" },
                    "university" to university.trim().take(150),
                    "studyProgram" to studyProgram.trim().take(150),
                    "nim" to nim.trim().take(40),
                    "dailyWordGoal" to dailyWordGoal.coerceIn(100L, 50000L),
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

    fun observeDocuments(userId: String): Flow<List<AcademicDocument>> = flow {
        require(userId.isNotBlank()) { "userId tidak boleh kosong" }
        val path = "users/$userId/documents"
        emitAll(
            db.collection("users").document(userId).collection("documents")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AcademicDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSections(userId: String, docId: String): Flow<List<DocumentSection>> = flow {
        require(userId.isNotBlank() && docId.isNotBlank())
        val path = "users/$userId/documents/$docId/sections"
        emitAll(
            db.collection("users").document(userId)
                .collection("documents").document(docId)
                .collection("sections")
                .orderBy("orderIndex", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DocumentSection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeReferences(userId: String, docId: String): Flow<List<ReferenceItem>> = flow {
        require(userId.isNotBlank() && docId.isNotBlank())
        val path = "users/$userId/documents/$docId/references"
        emitAll(
            db.collection("users").document(userId)
                .collection("documents").document(docId)
                .collection("references")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferenceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeDiagrams(userId: String, docId: String): Flow<List<DiagramItem>> = flow {
        require(userId.isNotBlank() && docId.isNotBlank())
        val path = "users/$userId/documents/$docId/diagrams"
        emitAll(
            db.collection("users").document(userId)
                .collection("documents").document(docId)
                .collection("diagrams")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DiagramItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createDocumentWithSections(
        docInput: AcademicDocument,
        initialSections: List<DocumentSection>? = null
    ): Result<String> {
        var path = "users/unauthenticated/documents"
        return try {
            val uid = requireUserId()
            val docsCol = db.collection("users").document(uid).collection("documents")
            val docRef = docsCol.document()
            val newDocId = docRef.id
            path = docRef.path

            val blueprints = DefaultTemplates.sectionsFor(docInput.parsedDocType)
            val sectionsToWrite = initialSections ?: blueprints.mapIndexed { idx, bp ->
                DocumentSection(
                    userId = uid,
                    docId = newDocId,
                    orderIndex = idx.toLong(),
                    chapterGroup = bp.chapterGroup,
                    sectionTitle = bp.sectionTitle,
                    content = "",
                    wordCount = 0L,
                    completed = false
                )
            }

            val totalWords = sectionsToWrite.sumOf { it.wordCount }
            val completedCount = sectionsToWrite.count { it.completed }.toLong()
            val template = CampusTemplate.safeValueOf(docInput.campusTemplate)
            val finalDoc = docInput.copy(
                userId = uid,
                sectionCount = sectionsToWrite.size.toLong(),
                completedSections = completedCount,
                wordCount = totalWords,
                fontName = docInput.fontName.ifBlank { template.fontName },
                fontSizePt = if (docInput.fontSizePt in 10L..14L) docInput.fontSizePt else template.fontSizePt.toLong(),
                lineSpacing = if (docInput.lineSpacing in 1.0..2.5) docInput.lineSpacing else template.lineSpacing
            )

            val batch = db.batch()
            batch.set(docRef, finalDoc.toCreateMap())
            val secCol = docRef.collection("sections")
            sectionsToWrite.forEach { sec ->
                val secRef = secCol.document()
                batch.set(secRef, sec.copy(userId = uid, docId = newDocId).toCreateMap())
            }
            batch.commit().await()
            Result.success(newDocId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDocumentMetadata(doc: AcademicDocument): Result<Unit> {
        var path = "users/unauthenticated/documents/${doc.id}"
        return try {
            val uid = requireUserId()
            require(doc.id.isNotBlank()) { "ID dokumen tidak boleh kosong" }
            val docRef = db.collection("users").document(uid).collection("documents").document(doc.id)
            path = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "title" to doc.title.trim().take(300).ifBlank { "Naskah Akademik" },
                "subtitle" to doc.subtitle.trim().take(300),
                "courseName" to doc.courseName.trim().take(150),
                "authorName" to doc.authorName.trim().take(120),
                "nim" to doc.nim.trim().take(40),
                "lecturerName" to doc.lecturerName.trim().take(120),
                "studyProgram" to doc.studyProgram.trim().take(120),
                "faculty" to doc.faculty.trim().take(120),
                "campusName" to doc.campusName.trim().take(150),
                "year" to doc.year.trim().take(10).ifBlank { "2026" },
                "campusTemplate" to doc.parsedCampusTemplate.name,
                "citationStyle" to doc.parsedCitationStyle.name,
                "citationMode" to doc.parsedCitationMode.name,
                "logoPosition" to doc.parsedLogoPosition.name,
                "logoSizeCm" to doc.logoSizeCm.coerceIn(1.0, 6.0),
                "journalColumns" to doc.journalColumns.coerceIn(1L, 2L),
                "fontName" to doc.fontName.trim().take(60).ifBlank { "Times New Roman" },
                "fontSizePt" to doc.fontSizePt.coerceIn(10L, 14L),
                "lineSpacing" to doc.lineSpacing.coerceIn(1.0, 2.5),
                "marginTopCm" to doc.marginTopCm.coerceIn(1.0, 6.0),
                "marginLeftCm" to doc.marginLeftCm.coerceIn(1.0, 6.0),
                "marginRightCm" to doc.marginRightCm.coerceIn(1.0, 6.0),
                "marginBottomCm" to doc.marginBottomCm.coerceIn(1.0, 6.0),
                "customTemplateAttached" to doc.customTemplateAttached,
                "customTemplateName" to doc.customTemplateName?.trim()?.take(150),
                "logoLocalPath" to doc.logoLocalPath?.trim()?.take(300),
                "status" to doc.parsedStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val cleanPayload = payload.filterValues { it != null } as Map<String, Any>
            docRef.update(cleanPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSectionContent(
        docId: String,
        sectionId: String,
        content: String,
        completed: Boolean,
        allSections: List<DocumentSection>
    ): Result<Unit> {
        var path = "users/unauthenticated/documents/$docId/sections/$sectionId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank() && sectionId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("documents").document(docId)
            val secRef = docRef.collection("sections").document(sectionId)
            path = secRef.path

            val safeContent = content.take(150000)
            val secWordCount = DefaultTemplates.countWords(safeContent).toLong().coerceIn(0L, 100000L)

            val totalWords = allSections.sumOf {
                if (it.id == sectionId) secWordCount else it.wordCount
            }.coerceIn(0L, 500000L)
            val completedCount = allSections.count {
                if (it.id == sectionId) completed else it.completed
            }.toLong().coerceIn(0L, 100L)
            val newStatus = when {
                allSections.isNotEmpty() && completedCount >= allSections.size -> DocumentStatus.COMPLETED.name
                totalWords > 100L -> DocumentStatus.REVIEW.name
                else -> DocumentStatus.DRAFT.name
            }

            val batch = db.batch()
            batch.update(
                secRef,
                mapOf(
                    "content" to safeContent,
                    "wordCount" to secWordCount,
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                docRef,
                mapOf(
                    "wordCount" to totalWords,
                    "sectionCount" to allSections.size.toLong().coerceIn(0L, 100L),
                    "completedSections" to completedCount,
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> {
        var path = "users/unauthenticated/documents/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("documents").document(docId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addReference(docId: String, item: ReferenceItem): Result<Unit> {
        var path = "users/unauthenticated/documents/$docId/references"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val refCol = db.collection("users").document(uid)
                .collection("documents").document(docId)
                .collection("references")
            val refDoc = refCol.document()
            path = refDoc.path
            refDoc.set(item.copy(userId = uid, docId = docId).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReference(docId: String, refId: String): Result<Unit> {
        var path = "users/unauthenticated/documents/$docId/references/$refId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank() && refId.isNotBlank())
            val refDoc = db.collection("users").document(uid)
                .collection("documents").document(docId)
                .collection("references").document(refId)
            path = refDoc.path
            refDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDiagram(docId: String, item: DiagramItem): Result<Unit> {
        var path = "users/unauthenticated/documents/$docId/diagrams"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val diagCol = db.collection("users").document(uid)
                .collection("documents").document(docId)
                .collection("diagrams")
            val diagDoc = diagCol.document()
            path = diagDoc.path
            diagDoc.set(item.copy(userId = uid, docId = docId).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDiagram(docId: String, diagramId: String): Result<Unit> {
        var path = "users/unauthenticated/documents/$docId/diagrams/$diagramId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank() && diagramId.isNotBlank())
            val diagDoc = db.collection("users").document(uid)
                .collection("documents").document(docId)
                .collection("diagrams").document(diagramId)
            path = diagDoc.path
            diagDoc.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
