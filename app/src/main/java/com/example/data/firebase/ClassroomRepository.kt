package com.example.data.firebase

import com.example.data.model.ClassRoom
import com.example.data.model.GuidanceStatus
import com.example.data.model.GuidanceSubmission
import com.example.data.model.LecturerRoleRecord
import com.example.data.model.PresentationSlide
import com.example.data.model.RoleAuditLogItem
import com.example.data.model.RoomChatMessage
import com.example.data.model.RoomParticipant
import com.example.data.model.RoomType
import com.example.data.model.RtcSignal
import com.example.data.model.SlideCommentItem
import com.example.data.model.SlideCommentStatus
import com.example.data.model.SlideTemplateStyle
import com.example.data.model.StudentSlideDeck
import com.example.data.model.TeachingDeck
import com.example.data.model.TeachingDeckVersion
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
import kotlin.random.Random

class ClassroomRepository(private val db: FirebaseFirestore) {

    private fun lecturerRolesRef() = db.collection("lecturer_roles")
    private fun roleAuditLogsRef() = db.collection("role_audit_logs")
    private fun teachingDecksRef() = db.collection("teaching_decks")
    private fun studentSlidesRef(uid: String) = db.collection("users").document(uid).collection("student_slides")
    private fun classRoomsRef() = db.collection("class_rooms")
    private fun participantsRef(roomId: String) = classRoomsRef().document(roomId).collection("participants")
    private fun messagesRef(roomId: String) = classRoomsRef().document(roomId).collection("messages")
    private fun slideCommentsRef(roomId: String) = classRoomsRef().document(roomId).collection("slide_comments")
    private fun rtcSignalsRef(roomId: String) = classRoomsRef().document(roomId).collection("rtc_signals")
    private fun guidanceRef() = db.collection("guidance_submissions")

    // -------------------- RBAC & Manajemen Role Dosen --------------------

    private fun com.google.firebase.firestore.DocumentSnapshot.toLecturerRoleRecordOrNull(): LecturerRoleRecord? {
        if (!exists()) return null
        val mappedEmail = (getString("email") ?: id).trim().lowercase()
        if (mappedEmail.isBlank()) return null
        val rawStatus = when (val s = get("status")) {
            is String -> s.trim().uppercase()
            is Boolean -> if (s) "ACTIVE" else "REVOKED"
            else -> "REVOKED"
        }
        return LecturerRoleRecord(
            id = id,
            email = mappedEmail,
            displayName = getString("displayName").orEmpty().trim(),
            institution = getString("institution").orEmpty().trim(),
            status = rawStatus,
            assignedByUid = getString("assignedByUid").orEmpty(),
            assignedByEmail = getString("assignedByEmail").orEmpty().trim().lowercase(),
            createdAt = runCatching { getTimestamp("createdAt") }.getOrNull(),
            updatedAt = runCatching { getTimestamp("updatedAt") }.getOrNull()
        )
    }

    fun observeMyLecturerRole(
        email: String,
        onError: (Throwable) -> Unit = {}
    ): Flow<LecturerRoleRecord?> {
        val clean = email.trim().lowercase()
        if (clean.isBlank()) return flowOf(null)
        val path = "lecturer_roles/$clean"
        return callbackFlow {
            val reg = lecturerRolesRef().document(clean)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.GET, path)
                        onError(err)
                        trySend(null)
                        return@addSnapshotListener
                    }
                    trySend(snap?.toLecturerRoleRecordOrNull())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            onError(err)
            emit(null)
        }
    }

    suspend fun fetchMyLecturerRoleServer(email: String): Result<LecturerRoleRecord?> {
        val clean = email.trim().lowercase()
        if (clean.isBlank()) return Result.success(null)
        val path = "lecturer_roles/$clean"
        return try {
            val docRef = lecturerRolesRef().document(clean)
            val snap = runCatching {
                docRef.get(com.google.firebase.firestore.Source.SERVER).await()
            }.getOrElse {
                docRef.get().await()
            }
            Result.success(snap.toLecturerRoleRecordOrNull())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeAllLecturerRoles(enabled: Boolean): Flow<List<LecturerRoleRecord>> {
        if (!enabled) return flowOf(emptyList())
        return callbackFlow {
            val reg = lecturerRolesRef()
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "lecturer_roles")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toLecturerRoleRecordOrNull() }
                        ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                        .orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, "lecturer_roles")
            emit(emptyList())
        }
    }

    fun observeRoleAuditLogs(enabled: Boolean): Flow<List<RoleAuditLogItem>> {
        if (!enabled) return flowOf(emptyList())
        return callbackFlow {
            val reg = roleAuditLogsRef()
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "role_audit_logs")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toObject(RoleAuditLogItem::class.java) }.orEmpty())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, "role_audit_logs")
            emit(emptyList())
        }
    }

    suspend fun setLecturerRole(
        targetEmail: String,
        displayName: String,
        institution: String,
        active: Boolean,
        reason: String,
        adminUid: String,
        adminEmail: String
    ): Result<Unit> {
        val cleanEmail = targetEmail.trim().lowercase()
        val path = "lecturer_roles/$cleanEmail"
        return try {
            val docRef = lecturerRolesRef().document(cleanEmail)
            val existing = runCatching {
                docRef.get(com.google.firebase.firestore.Source.SERVER).await()
            }.getOrElse {
                docRef.get().await()
            }
            val statusStr = if (active) "ACTIVE" else "REVOKED"
            val cleanActor = adminEmail.trim().lowercase()
            if (existing.exists()) {
                docRef.update(
                    hashMapOf<String, Any>(
                        "displayName" to displayName.trim().ifBlank { existing.getString("displayName").orEmpty().ifBlank { cleanEmail.substringBefore("@") } }.take(120),
                        "institution" to institution.trim().ifBlank { existing.getString("institution").orEmpty() }.take(150),
                        "status" to statusStr,
                        "assignedByUid" to adminUid.take(128),
                        "assignedByEmail" to cleanActor.take(150),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    hashMapOf<String, Any>(
                        "email" to cleanEmail,
                        "displayName" to displayName.trim().ifBlank { cleanEmail.substringBefore("@") }.take(120),
                        "institution" to institution.trim().take(150),
                        "status" to statusStr,
                        "assignedByUid" to adminUid.take(128),
                        "assignedByEmail" to cleanActor.take(150),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val logId = "audit_${System.currentTimeMillis()}"
            runCatching {
                roleAuditLogsRef().document(logId).set(
                    hashMapOf<String, Any>(
                        "targetEmail" to cleanEmail,
                        "action" to if (active) "GRANT_DOSEN" else "REVOKE_DOSEN",
                        "actorUid" to adminUid.take(128),
                        "actorEmail" to cleanActor.take(150),
                        "reason" to reason.trim().ifBlank { if (active) "Verifikasi akun dosen" else "Pencabutan akses dosen" }.take(300),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }.onFailure { auditErr ->
                handleFirestoreError(auditErr, OperationType.CREATE, "role_audit_logs/$logId")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(Exception(readableFirestoreMessage(e, "Gagal memperbarui role Dosen.")))
        }
    }

    suspend fun deleteLecturerRole(
        targetEmail: String,
        adminUid: String,
        adminEmail: String
    ): Result<Unit> {
        val cleanEmail = targetEmail.trim().lowercase()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Email dosen tidak valid."))
        }
        val path = "lecturer_roles/$cleanEmail"
        return try {
            lecturerRolesRef().document(cleanEmail).delete().await()
            val logId = "audit_${System.currentTimeMillis()}"
            val cleanActor = adminEmail.trim().lowercase()
            runCatching {
                roleAuditLogsRef().document(logId).set(
                    hashMapOf<String, Any>(
                        "targetEmail" to cleanEmail,
                        "action" to "REVOKE_DOSEN",
                        "actorUid" to adminUid.take(128),
                        "actorEmail" to cleanActor.take(150),
                        "reason" to "Data dosen yang dicabut dihapus permanen",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }.onFailure { auditErr ->
                handleFirestoreError(auditErr, OperationType.CREATE, "role_audit_logs/$logId")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(Exception(readableFirestoreMessage(e, "Gagal menghapus data dosen.")))
        }
    }

    // -------------------- Bank Materi Dosen (Pertemuan 1–16) --------------------

    fun observeMyTeachingDecks(uid: String, isLecturerOrAdmin: Boolean): Flow<List<TeachingDeck>> {
        if (uid.isBlank() || !isLecturerOrAdmin) return flowOf(emptyList())
        return callbackFlow {
            val reg = teachingDecksRef()
                .whereEqualTo("ownerUid", uid)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, "teaching_decks")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toObject(TeachingDeck::class.java) }
                        ?.sortedWith(compareBy<TeachingDeck> { it.courseName.lowercase() }.thenBy { it.meetingNumber })
                        .orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, "teaching_decks")
            emit(emptyList())
        }
    }

    fun observePublishedTeachingDecks(): Flow<List<TeachingDeck>> = callbackFlow {
        val reg = teachingDecksRef()
            .whereEqualTo("isPublished", true)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "teaching_decks")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(TeachingDeck::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        handleFirestoreError(err, OperationType.LIST, "teaching_decks")
        emit(emptyList())
    }

    fun observeDeckVersions(deckId: String, enabled: Boolean): Flow<List<TeachingDeckVersion>> {
        if (!enabled || deckId.isBlank()) return flowOf(emptyList())
        val path = "teaching_decks/$deckId/versions"
        return callbackFlow {
            val reg = teachingDecksRef().document(deckId).collection("versions")
                .orderBy("version", Query.Direction.DESCENDING)
                .limit(12)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toObject(TeachingDeckVersion::class.java) }.orEmpty())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    suspend fun saveTeachingDeck(
        deck: TeachingDeck,
        slides: List<PresentationSlide>,
        actorUid: String,
        versionNote: String
    ): Result<String> {
        val isNew = deck.id.isBlank()
        val deckId = deck.id.takeIf { it.isNotBlank() } ?: "tdeck_${System.currentTimeMillis()}"
        val path = "teaching_decks/$deckId"
        return try {
            val safeSlides = slides.take(60)
            val slidesJson = PresentationSlide.encodeList(safeSlides).take(295_000)
            val nextVersion = if (isNew) 1L else (deck.version + 1L).coerceIn(1L, 1000L)
            val meeting = deck.meetingNumber.coerceIn(1L, 16L)
            val styleName = SlideTemplateStyle.fromRaw(deck.templateStyle).name

            if (isNew) {
                teachingDecksRef().document(deckId).set(
                    hashMapOf<String, Any>(
                        "ownerUid" to deck.ownerUid.ifBlank { actorUid }.take(128),
                        "ownerEmail" to deck.ownerEmail.trim().lowercase().take(150),
                        "ownerName" to deck.ownerName.trim().ifBlank { "Dosen" }.take(120),
                        "courseCode" to deck.courseCode.trim().take(40),
                        "courseName" to deck.courseName.trim().ifBlank { "Mata Kuliah" }.take(150),
                        "meetingNumber" to meeting,
                        "title" to deck.title.trim().ifBlank { "Materi Pertemuan $meeting" }.take(200),
                        "templateStyle" to styleName,
                        "version" to 1L,
                        "slidesJson" to slidesJson,
                        "slideCount" to safeSlides.size.toLong().coerceIn(1L, 60L),
                        "isPublished" to deck.isPublished,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                teachingDecksRef().document(deckId).update(
                    hashMapOf<String, Any>(
                        "courseCode" to deck.courseCode.trim().take(40),
                        "courseName" to deck.courseName.trim().ifBlank { "Mata Kuliah" }.take(150),
                        "meetingNumber" to meeting,
                        "title" to deck.title.trim().ifBlank { "Materi Pertemuan $meeting" }.take(200),
                        "templateStyle" to styleName,
                        "version" to nextVersion,
                        "slidesJson" to slidesJson,
                        "slideCount" to safeSlides.size.toLong().coerceIn(1L, 60L),
                        "isPublished" to deck.isPublished,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            teachingDecksRef().document(deckId).collection("versions")
                .document("v_${nextVersion}_${System.currentTimeMillis()}")
                .set(
                    hashMapOf<String, Any>(
                        "version" to nextVersion,
                        "slidesJson" to slidesJson,
                        "editedByUid" to actorUid.take(128),
                        "note" to versionNote.trim().ifBlank { if (isNew) "Versi awal" else "Pembaruan materi" }.take(200),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(deckId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeachingDeck(deckId: String): Result<Unit> {
        val path = "teaching_decks/$deckId"
        return try {
            teachingDecksRef().document(deckId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- Slide Mahasiswa Terisolasi --------------------

    fun observeStudentSlides(uid: String): Flow<List<StudentSlideDeck>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/student_slides"
        return callbackFlow {
            val reg = studentSlidesRef(uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toObject(StudentSlideDeck::class.java) }.orEmpty())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    suspend fun saveStudentSlideDeck(uid: String, deck: StudentSlideDeck, slides: List<PresentationSlide>): Result<String> {
        val isNew = deck.id.isBlank()
        val deckId = deck.id.takeIf { it.isNotBlank() } ?: "sdeck_${System.currentTimeMillis()}"
        val path = "users/$uid/student_slides/$deckId"
        return try {
            val safeSlides = slides.take(60)
            val slidesJson = PresentationSlide.encodeList(safeSlides).take(295_000)
            val purpose = deck.parsedPurpose.name
            if (isNew) {
                studentSlidesRef(uid).document(deckId).set(
                    hashMapOf<String, Any>(
                        "userId" to uid,
                        "sourceDocId" to deck.sourceDocId.take(128),
                        "sourceDocTitle" to deck.sourceDocTitle.trim().take(300),
                        "deckPurpose" to purpose,
                        "title" to deck.title.trim().ifBlank { "Presentasi ${deck.parsedPurpose.label}" }.take(200),
                        "slidesJson" to slidesJson,
                        "slideCount" to safeSlides.size.toLong().coerceIn(1L, 60L),
                        "sharedInRoomId" to deck.sharedInRoomId.take(128),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                studentSlidesRef(uid).document(deckId).update(
                    hashMapOf<String, Any>(
                        "deckPurpose" to purpose,
                        "title" to deck.title.trim().ifBlank { "Presentasi Mahasiswa" }.take(200),
                        "slidesJson" to slidesJson,
                        "slideCount" to safeSlides.size.toLong().coerceIn(1L, 60L),
                        "sharedInRoomId" to deck.sharedInRoomId.take(128),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(deckId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudentSlideDeck(uid: String, deckId: String): Result<Unit> {
        val path = "users/$uid/student_slides/$deckId"
        return try {
            studentSlidesRef(uid).document(deckId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------- Ruang Kuliah Online & Live Presenter --------------------

    fun observeLiveClassRooms(): Flow<List<ClassRoom>> = callbackFlow {
        val reg = classRoomsRef()
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "class_rooms")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val liveOnly = snap?.documents
                    ?.mapNotNull { it.toObject(ClassRoom::class.java) }
                    ?.filter { it.isLive }
                    .orEmpty()
                trySend(liveOnly)
            }
        awaitClose { reg.remove() }
    }.catch { err ->
        if (err is CancellationException) throw err
        handleFirestoreError(err, OperationType.LIST, "class_rooms")
        emit(emptyList())
    }

    fun observeClassRoom(roomId: String): Flow<ClassRoom?> {
        if (roomId.isBlank()) return flowOf(null)
        val path = "class_rooms/$roomId"
        return callbackFlow {
            val reg = classRoomsRef().document(roomId)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.GET, path)
                        trySend(null)
                        return@addSnapshotListener
                    }
                    trySend(snap?.toObject(ClassRoom::class.java))
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.GET, path)
            emit(null)
        }
    }

    suspend fun createClassRoom(
        title: String,
        courseName: String,
        roomType: RoomType,
        hostUid: String,
        hostEmail: String,
        hostName: String,
        deckId: String = "",
        deckTitle: String = "",
        slides: List<PresentationSlide> = emptyList(),
        dataSaverDefault: Boolean = false,
        externalCallUrl: String = ""
    ): Result<ClassRoom> {
        val roomId = "room_${System.currentTimeMillis()}"
        val roomCode = generateRoomCode()
        val path = "class_rooms/$roomId"
        return try {
            val slidesJson = if (slides.isNotEmpty()) PresentationSlide.encodeList(slides).take(295_000) else "[]"
            val payload = hashMapOf<String, Any>(
                "roomCode" to roomCode,
                "title" to title.trim().ifBlank { "Kelas SkripsiKu" }.take(200),
                "courseName" to courseName.trim().take(150),
                "roomType" to roomType.name,
                "hostUid" to hostUid.take(128),
                "hostEmail" to hostEmail.trim().lowercase().take(150),
                "hostName" to hostName.trim().ifBlank { "Dosen" }.take(120),
                "activeDeckId" to deckId.take(128),
                "activeDeckTitle" to deckTitle.trim().take(200),
                "activeSlidesJson" to slidesJson,
                "currentSlideIndex" to 0L,
                "presenterUid" to hostUid.take(128),
                "presenterName" to hostName.trim().ifBlank { "Dosen" }.take(120),
                "isLocked" to false,
                "isLive" to true,
                "dataSaverDefault" to dataSaverDefault,
                "externalCallUrl" to externalCallUrl.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            classRoomsRef().document(roomId).set(payload).await()
            val snap = classRoomsRef().document(roomId).get().await()
            Result.success(snap.toObject(ClassRoom::class.java) ?: ClassRoom(id = roomId, roomCode = roomCode, hostUid = hostUid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun findClassRoomByCode(rawCode: String): Result<ClassRoom?> {
        val code = rawCode.trim().uppercase()
        return try {
            val snap = classRoomsRef().whereEqualTo("roomCode", code).limit(1).get().await()
            val room = snap.documents.firstOrNull()?.toObject(ClassRoom::class.java)?.takeIf { it.isLive }
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "class_rooms")
            Result.failure(e)
        }
    }

    suspend fun updateRoomSlideState(
        roomId: String,
        slideIndex: Long,
        deckId: String? = null,
        deckTitle: String? = null,
        slides: List<PresentationSlide>? = null
    ): Result<Unit> {
        val path = "class_rooms/$roomId"
        return try {
            val updates = hashMapOf<String, Any>(
                "currentSlideIndex" to slideIndex.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (deckId != null) updates["activeDeckId"] = deckId.take(128)
            if (deckTitle != null) updates["activeDeckTitle"] = deckTitle.trim().take(200)
            if (slides != null) updates["activeSlidesJson"] = PresentationSlide.encodeList(slides).take(295_000)
            classRoomsRef().document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setRoomLockOrLive(
        roomId: String,
        isLocked: Boolean? = null,
        isLive: Boolean? = null,
        externalCallUrl: String? = null
    ): Result<Unit> {
        val path = "class_rooms/$roomId"
        return try {
            val updates = hashMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isLocked != null) updates["isLocked"] = isLocked
            if (isLive != null) updates["isLive"] = isLive
            if (externalCallUrl != null) updates["externalCallUrl"] = externalCallUrl.trim().take(300)
            classRoomsRef().document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Marks the room stopped first so connected students immediately receive the stop event and exit,
     * cleans up subcollections while the parent doc still exists (required by security rules),
     * and finally deletes the room document so it disappears completely from all clients.
     */
    suspend fun endAndDeleteClassRoom(roomId: String): Result<Unit> {
        if (roomId.isBlank()) return Result.success(Unit)
        val path = "class_rooms/$roomId"
        return try {
            runCatching {
                classRoomsRef().document(roomId).update(
                    hashMapOf<String, Any>(
                        "isLive" to false,
                        "isLocked" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            for (subRef in listOf(participantsRef(roomId), messagesRef(roomId), slideCommentsRef(roomId), rtcSignalsRef(roomId))) {
                runCatching {
                    val docs = subRef.get().await().documents
                    docs.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { batch.delete(it.reference) }
                        batch.commit().await()
                    }
                }
            }
            classRoomsRef().document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAllClassRooms(actorUid: String, isAdmin: Boolean): Result<Int> {
        return try {
            val snap = classRoomsRef().get().await()
            val targets = snap.documents.filter { doc ->
                isAdmin || doc.getString("hostUid") == actorUid
            }
            var deletedCount = 0
            for (doc in targets) {
                if (endAndDeleteClassRoom(doc.id).isSuccess) {
                    deletedCount++
                }
            }
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "class_rooms")
            Result.failure(e)
        }
    }

    suspend fun assignPresenter(roomId: String, presenterUid: String, presenterName: String): Result<Unit> {
        val path = "class_rooms/$roomId"
        return try {
            classRoomsRef().document(roomId).update(
                hashMapOf<String, Any>(
                    "presenterUid" to presenterUid.take(128),
                    "presenterName" to presenterName.trim().ifBlank { "Peserta" }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Sync participants canPresent flag for host & target
            runCatching {
                val snap = participantsRef(roomId).get().await()
                val batch = db.batch()
                snap.documents.forEach { doc ->
                    val shouldPresent = doc.id == presenterUid
                    batch.update(doc.reference, mapOf("canPresent" to shouldPresent, "updatedAt" to FieldValue.serverTimestamp()))
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinClassRoom(
        room: ClassRoom,
        uid: String,
        displayName: String,
        email: String,
        firestoreRole: String
    ): Result<Unit> {
        val path = "class_rooms/${room.id}/participants/$uid"
        if (!room.isLive) {
            return Result.failure(IllegalStateException("Sesi ruang kuliah sudah berakhir dan tidak dapat diakses."))
        }
        return try {
            val existing = participantsRef(room.id).document(uid).get().await()
            val isHost = room.hostUid == uid
            if (!existing.exists()) {
                participantsRef(room.id).document(uid).set(
                    hashMapOf<String, Any>(
                        "userId" to uid,
                        "roomId" to room.id,
                        "displayName" to displayName.trim().ifBlank { email.substringBefore("@").ifBlank { "Peserta" } }.take(120),
                        "email" to email.trim().lowercase().take(150),
                        "role" to firestoreRole,
                        "cameraOn" to false,
                        "micOn" to false,
                        "handRaised" to false,
                        "audioOnlyMode" to room.dataSaverDefault,
                        "canPresent" to isHost,
                        "isMutedByHost" to false,
                        "isRemoved" to false,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeRoomParticipants(roomId: String): Flow<List<RoomParticipant>> {
        if (roomId.isBlank()) return flowOf(emptyList())
        val path = "class_rooms/$roomId/participants"
        return callbackFlow {
            val reg = participantsRef(roomId)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toObject(RoomParticipant::class.java) }
                        ?.sortedWith(compareByDescending<RoomParticipant> { it.handRaised }.thenBy { it.displayName })
                        .orEmpty()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    suspend fun updateMyMediaState(
        roomId: String,
        uid: String,
        displayName: String,
        cameraOn: Boolean,
        micOn: Boolean,
        handRaised: Boolean,
        audioOnlyMode: Boolean
    ): Result<Unit> {
        val path = "class_rooms/$roomId/participants/$uid"
        return try {
            participantsRef(roomId).document(uid).update(
                hashMapOf<String, Any>(
                    "displayName" to displayName.trim().ifBlank { "Peserta" }.take(120),
                    "cameraOn" to (cameraOn && !audioOnlyMode),
                    "micOn" to micOn,
                    "handRaised" to handRaised,
                    "audioOnlyMode" to audioOnlyMode,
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

    suspend fun moderateParticipant(
        roomId: String,
        targetUid: String,
        muteByHost: Boolean? = null,
        removeFromRoom: Boolean? = null,
        lowerHand: Boolean = false
    ): Result<Unit> {
        val path = "class_rooms/$roomId/participants/$targetUid"
        return try {
            val updates = hashMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (muteByHost != null) {
                updates["isMutedByHost"] = muteByHost
                if (muteByHost) updates["micOn"] = false
            }
            if (removeFromRoom != null) {
                updates["isRemoved"] = removeFromRoom
                if (removeFromRoom) {
                    updates["micOn"] = false
                    updates["cameraOn"] = false
                    updates["canPresent"] = false
                }
            }
            if (lowerHand) updates["handRaised"] = false
            participantsRef(roomId).document(targetUid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------- Chat & Komentar per Slide --------------------

    fun observeRoomMessages(roomId: String): Flow<List<RoomChatMessage>> {
        if (roomId.isBlank()) return flowOf(emptyList())
        val path = "class_rooms/$roomId/messages"
        return callbackFlow {
            val reg = messagesRef(roomId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(200)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toObject(RoomChatMessage::class.java) }.orEmpty())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    suspend fun sendRoomMessage(
        roomId: String,
        uid: String,
        senderName: String,
        senderRole: String,
        text: String
    ): Result<Unit> {
        val msgId = "msg_${System.currentTimeMillis()}"
        val path = "class_rooms/$roomId/messages/$msgId"
        return try {
            messagesRef(roomId).document(msgId).set(
                hashMapOf<String, Any>(
                    "roomId" to roomId,
                    "userId" to uid,
                    "senderName" to senderName.trim().ifBlank { "Peserta" }.take(120),
                    "senderRole" to senderRole,
                    "text" to text.trim().take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeSlideComments(roomId: String): Flow<List<SlideCommentItem>> {
        if (roomId.isBlank()) return flowOf(emptyList())
        val path = "class_rooms/$roomId/slide_comments"
        return callbackFlow {
            val reg = slideCommentsRef(roomId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toObject(SlideCommentItem::class.java) }.orEmpty())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    suspend fun addSlideComment(
        roomId: String,
        slideNumber: Int,
        uid: String,
        authorName: String,
        authorRole: String,
        comment: String
    ): Result<Unit> {
        val commentId = "cmt_${System.currentTimeMillis()}"
        val path = "class_rooms/$roomId/slide_comments/$commentId"
        return try {
            slideCommentsRef(roomId).document(commentId).set(
                hashMapOf<String, Any>(
                    "roomId" to roomId,
                    "slideNumber" to slideNumber.coerceIn(1, 100),
                    "authorUid" to uid,
                    "authorName" to authorName.trim().ifBlank { "Peserta" }.take(120),
                    "authorRole" to authorRole,
                    "comment" to comment.trim().take(1500),
                    "status" to SlideCommentStatus.TERBUKA.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------- WebRTC Signaling (Kamera & Audio Live) --------------------

    fun observeIncomingRtcSignals(roomId: String, myUid: String): Flow<List<RtcSignal>> {
        if (roomId.isBlank() || myUid.isBlank()) return flowOf(emptyList())
        val path = "class_rooms/$roomId/rtc_signals"
        return callbackFlow {
            val reg = rtcSignalsRef(roomId)
                .whereEqualTo("toUid", myUid)
                .limit(120)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        handleFirestoreError(err, OperationType.LIST, path)
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { doc ->
                        doc.toObject(RtcSignal::class.java)
                    }.orEmpty())
                }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, path)
            emit(emptyList())
        }
    }

    suspend fun sendRtcSignal(
        roomId: String,
        fromUid: String,
        toUid: String,
        type: String,
        sdp: String = "",
        candidate: String = "",
        sdpMid: String = "",
        sdpMLineIndex: Int = 0
    ): Result<Unit> {
        if (roomId.isBlank() || fromUid.isBlank() || toUid.isBlank() || fromUid == toUid) {
            return Result.success(Unit)
        }
        val cleanType = type.trim().uppercase()
        if (cleanType !in setOf("OFFER", "ANSWER", "ICE", "HANGUP")) {
            return Result.failure(IllegalArgumentException("Tipe sinyal tidak valid: $type"))
        }
        val sigId = "sig_${System.nanoTime()}_${Random.nextInt(1000, 9999)}"
        val path = "class_rooms/$roomId/rtc_signals/$sigId"
        return try {
            rtcSignalsRef(roomId).document(sigId).set(
                hashMapOf<String, Any>(
                    "roomId" to roomId,
                    "fromUid" to fromUid,
                    "toUid" to toUid,
                    "type" to cleanType,
                    "sdp" to sdp.take(30000),
                    "candidate" to candidate.take(2000),
                    "sdpMid" to sdpMid.take(64),
                    "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 16),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRtcSignal(roomId: String, signalId: String): Result<Unit> {
        if (roomId.isBlank() || signalId.isBlank()) return Result.success(Unit)
        return try {
            rtcSignalsRef(roomId).document(signalId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
        }
    }

    suspend fun toggleSlideCommentStatus(
        roomId: String,
        commentId: String,
        resolved: Boolean
    ): Result<Unit> {
        val path = "class_rooms/$roomId/slide_comments/$commentId"
        return try {
            slideCommentsRef(roomId).document(commentId).update(
                hashMapOf<String, Any>(
                    "status" to if (resolved) SlideCommentStatus.SELESAI.name else SlideCommentStatus.TERBUKA.name,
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

    // -------------------- Antrean Bimbingan & ACC --------------------

    fun observeGuidanceSubmissions(uid: String, isLecturerOrAdmin: Boolean): Flow<List<GuidanceSubmission>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val baseQuery = if (isLecturerOrAdmin) guidanceRef() else guidanceRef().whereEqualTo("studentUid", uid)
            val reg = baseQuery.addSnapshotListener { snap, err ->
                if (err != null) {
                    handleFirestoreError(err, OperationType.LIST, "guidance_submissions")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(GuidanceSubmission::class.java) }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(list)
            }
            awaitClose { reg.remove() }
        }.catch { err ->
            if (err is CancellationException) throw err
            handleFirestoreError(err, OperationType.LIST, "guidance_submissions")
            emit(emptyList())
        }
    }

    suspend fun submitGuidance(
        studentUid: String,
        studentName: String,
        studentEmail: String,
        dosenEmail: String,
        docId: String,
        docTitle: String,
        docType: String,
        targetChapter: String,
        studentNote: String
    ): Result<String> {
        val id = "g_${System.currentTimeMillis()}"
        val path = "guidance_submissions/$id"
        return try {
            guidanceRef().document(id).set(
                hashMapOf<String, Any>(
                    "studentUid" to studentUid,
                    "studentName" to studentName.trim().ifBlank { "Mahasiswa" }.take(120),
                    "studentEmail" to studentEmail.trim().lowercase().take(150),
                    "dosenEmail" to dosenEmail.trim().lowercase().take(150),
                    "docId" to docId.take(128),
                    "docTitle" to docTitle.trim().ifBlank { "Draf Naskah" }.take(300),
                    "docType" to docType.take(40),
                    "targetChapter" to targetChapter.trim().take(150),
                    "studentNote" to studentNote.trim().take(2000),
                    "status" to GuidanceStatus.MENUNGGU.name,
                    "dosenFeedback" to "",
                    "reviewedByUid" to "",
                    "reviewedByName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewGuidanceSubmission(
        submissionId: String,
        status: GuidanceStatus,
        feedback: String,
        reviewerUid: String,
        reviewerName: String
    ): Result<Unit> {
        val path = "guidance_submissions/$submissionId"
        return try {
            guidanceRef().document(submissionId).update(
                hashMapOf<String, Any>(
                    "status" to status.name,
                    "dosenFeedback" to feedback.trim().take(2000),
                    "reviewedByUid" to reviewerUid.take(128),
                    "reviewedByName" to reviewerName.trim().ifBlank { "Dosen" }.take(120),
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

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            append("SK-")
            repeat(5) { append(chars[Random.nextInt(chars.length)]) }
        }
    }
}
