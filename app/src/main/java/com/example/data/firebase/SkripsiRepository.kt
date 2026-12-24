package com.example.data.firebase

import com.example.data.model.AcademicDocument
import com.example.data.model.DefaultTemplates
import com.example.data.model.DiagramItem
import com.example.data.model.DocumentSection
import com.example.data.model.ReferenceItem
import com.example.data.model.UserProfile
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class SkripsiRepository(private val db: FirebaseFirestore) {

    private fun userRef(uid: String) = db.collection("users").document(uid)
    private fun docsRef(uid: String) = userRef(uid).collection("documents")
    private fun sectionsRef(uid: String, docId: String) = docsRef(uid).document(docId).collection("sections")
    private fun refsRef(uid: String, docId: String) = docsRef(uid).document(docId).collection("references")
    private fun diagramsRef(uid: String, docId: String) = docsRef(uid).document(docId).collection("diagrams")

    fun observeProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = userRef(uid).addSnapshotListener { snap, err ->
            if (err != null) {
                close(err)
                return@addSnapshotListener
            }
            trySend(snap?.toObject(UserProfile::class.java))
        }
        awaitClose { reg.remove() }
    }

    suspend fun ensureProfileInitialized(
        uid: String,
        displayName: String,
        email: String
    ) {
        val snap = userRef(uid).get().await()
        if (!snap.exists()) {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "displayName" to displayName.ifBlank { "Mahasiswa Akademik" }.take(100),
                "email" to email.take(150),
                "university" to "",
                "studyProgram" to "",
                "nim" to "",
                "dailyWordGoal" to 500L,
                "totalWordsWritten" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef(uid).set(payload).await()
        }
    }

    suspend fun updateProfile(
        uid: String,
        displayName: String,
        university: String,
        studyProgram: String,
        nim: String,
        dailyWordGoal: Long
    ) {
        val updates = hashMapOf<String, Any>(
            "displayName" to displayName.ifBlank { "Mahasiswa Akademik" }.take(100),
            "university" to university.take(150),
            "studyProgram" to studyProgram.take(150),
            "nim" to nim.take(40),
            "dailyWordGoal" to dailyWordGoal.coerceIn(100L, 50000L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        userRef(uid).update(updates).await()
    }

    fun observeDocuments(uid: String): Flow<List<AcademicDocument>> = callbackFlow {
        val reg = docsRef(uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { it.toObject(AcademicDocument::class.java) }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeSections(uid: String, docId: String): Flow<List<DocumentSection>> = callbackFlow {
        val reg = sectionsRef(uid, docId)
            .orderBy("orderIndex", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(DocumentSection::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun getSectionsOnce(uid: String, docId: String): List<DocumentSection> {
        val snap = sectionsRef(uid, docId)
            .orderBy("orderIndex", Query.Direction.ASCENDING)
            .get()
            .await()
        return snap.documents.mapNotNull { it.toObject(DocumentSection::class.java) }
    }

    fun observeReferences(uid: String, docId: String): Flow<List<ReferenceItem>> = callbackFlow {
        val reg = refsRef(uid, docId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(ReferenceItem::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    fun observeDiagrams(uid: String, docId: String): Flow<List<DiagramItem>> = callbackFlow {
        val reg = diagramsRef(uid, docId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toObject(DiagramItem::class.java) }.orEmpty())
            }
        awaitClose { reg.remove() }
    }

    suspend fun createDocumentWithSections(uid: String, doc: AcademicDocument): String {
        val newDocRef = docsRef(uid).document()
        val docId = newDocRef.id
        val templates = DefaultTemplates.sectionsForDocument(
            docType = doc.parsedDocType,
            campusTemplate = doc.campusTemplate,
            includeKataPengantar = doc.includeKataPengantar
        )
        val batch = db.batch()

        val totalInitialWords = templates.sumOf { tpl ->
            val t = tpl.initialContent.trim()
            if (t.isBlank()) 0L else t.split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
        }

        val docData = hashMapOf<String, Any>(
            "userId" to uid,
            "docType" to doc.docType,
            "title" to doc.title.ifBlank { "Naskah Tanpa Judul" }.take(300),
            "subtitle" to doc.subtitle.take(300),
            "courseName" to doc.courseName.take(150),
            "authorName" to doc.authorName.take(120),
            "nim" to doc.nim.take(40),
            "lecturerName" to doc.lecturerName.take(120),
            "studyProgram" to doc.studyProgram.take(120),
            "faculty" to doc.faculty.take(120),
            "campusName" to doc.campusName.take(150),
            "year" to doc.year.ifBlank { "2026" }.take(10),
            "campusTemplate" to doc.campusTemplate.ifBlank { "SN-Dikti" }.take(40),
            "citationStyle" to doc.citationStyle,
            "citationMode" to doc.citationMode,
            "logoPosition" to doc.logoPosition,
            "logoSizeCm" to doc.logoSizeCm.coerceIn(1.0, 6.0),
            "journalColumns" to doc.journalColumns.coerceIn(1L, 2L),
            "fontName" to doc.fontName.ifBlank { "Times New Roman" }.take(60),
            "fontSizePt" to doc.fontSizePt.coerceIn(10L, 14L),
            "lineSpacing" to doc.lineSpacing.coerceIn(1.0, 2.5),
            "marginTopCm" to doc.marginTopCm.coerceIn(1.0, 6.0),
            "marginLeftCm" to doc.marginLeftCm.coerceIn(1.0, 6.0),
            "marginRightCm" to doc.marginRightCm.coerceIn(1.0, 6.0),
            "marginBottomCm" to doc.marginBottomCm.coerceIn(1.0, 6.0),
            "wordCount" to totalInitialWords,
            "targetWords" to doc.targetWords.coerceIn(100L, 500000L),
            "sectionCount" to templates.size.toLong(),
            "completedSections" to 0L,
            "status" to doc.status,
            "customTemplateAttached" to doc.customTemplateAttached,
            "customTemplateName" to doc.customTemplateName.take(150),
            "logoLocalPath" to doc.logoLocalPath.take(300),
            "includeKataPengantar" to doc.includeKataPengantar,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        batch.set(newDocRef, docData)

        templates.forEachIndexed { idx, tpl ->
            val secRef = sectionsRef(uid, docId).document("sec_${idx}")
            val body = tpl.initialContent.trim()
            val secWords = if (body.isBlank()) 0L else body.split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
            val secData = hashMapOf<String, Any>(
                "userId" to uid,
                "docId" to docId,
                "orderIndex" to idx.toLong().coerceIn(0L, 100L),
                "chapterGroup" to tpl.chapterGroup.ifBlank { "BAGIAN" }.take(100),
                "sectionTitle" to tpl.sectionTitle.ifBlank { "Subbab ${idx + 1}" }.take(150),
                "content" to body,
                "wordCount" to secWords,
                "completed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(secRef, secData)
        }

        batch.commit().await()
        return docId
    }

    suspend fun createDocumentWithCustomSections(
        uid: String,
        doc: AcademicDocument,
        customSections: List<Triple<String, String, String>>
    ): String {
        val newDocRef = docsRef(uid).document()
        val docId = newDocRef.id
        val batch = db.batch()
        val safeSections = customSections.take(100)
        val totalWords = safeSections.sumOf { (_, _, body) ->
            body.trim().split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
        }
        val completedCount = safeSections.count { (_, _, body) -> body.trim().length >= 30 }.toLong()

        val docData = hashMapOf<String, Any>(
            "userId" to uid,
            "docType" to doc.docType,
            "title" to doc.title.ifBlank { "Naskah Tanpa Judul" }.take(300),
            "subtitle" to doc.subtitle.take(300),
            "courseName" to doc.courseName.take(150),
            "authorName" to doc.authorName.take(120),
            "nim" to doc.nim.take(40),
            "lecturerName" to doc.lecturerName.take(120),
            "studyProgram" to doc.studyProgram.take(120),
            "faculty" to doc.faculty.take(120),
            "campusName" to doc.campusName.take(150),
            "year" to doc.year.ifBlank { "2026" }.take(10),
            "campusTemplate" to doc.campusTemplate.ifBlank { "SN-Dikti" }.take(40),
            "citationStyle" to doc.citationStyle,
            "citationMode" to doc.citationMode,
            "logoPosition" to doc.logoPosition,
            "logoSizeCm" to doc.logoSizeCm.coerceIn(1.0, 6.0),
            "journalColumns" to doc.journalColumns.coerceIn(1L, 2L),
            "fontName" to doc.fontName.ifBlank { "Times New Roman" }.take(60),
            "fontSizePt" to doc.fontSizePt.coerceIn(10L, 14L),
            "lineSpacing" to doc.lineSpacing.coerceIn(1.0, 2.5),
            "marginTopCm" to doc.marginTopCm.coerceIn(1.0, 6.0),
            "marginLeftCm" to doc.marginLeftCm.coerceIn(1.0, 6.0),
            "marginRightCm" to doc.marginRightCm.coerceIn(1.0, 6.0),
            "marginBottomCm" to doc.marginBottomCm.coerceIn(1.0, 6.0),
            "wordCount" to totalWords,
            "targetWords" to doc.targetWords.coerceIn(100L, 500000L),
            "sectionCount" to safeSections.size.toLong(),
            "completedSections" to completedCount,
            "status" to doc.status,
            "customTemplateAttached" to doc.customTemplateAttached,
            "customTemplateName" to doc.customTemplateName.take(150),
            "logoLocalPath" to doc.logoLocalPath.take(300),
            "includeKataPengantar" to doc.includeKataPengantar,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        batch.set(newDocRef, docData)

        safeSections.forEachIndexed { idx, (chapterGroup, sectionTitle, content) ->
            val secRef = sectionsRef(uid, docId).document("sec_${idx}")
            val wc = content.trim().split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
            val secData = hashMapOf<String, Any>(
                "userId" to uid,
                "docId" to docId,
                "orderIndex" to idx.toLong().coerceIn(0L, 100L),
                "chapterGroup" to chapterGroup.ifBlank { "BAGIAN" }.take(100),
                "sectionTitle" to sectionTitle.ifBlank { "Bagian ${idx + 1}" }.take(150),
                "content" to content.take(40_000),
                "wordCount" to wc,
                "completed" to (content.trim().length >= 30),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(secRef, secData)
        }

        batch.commit().await()
        return docId
    }

    suspend fun updateDocumentMetadata(uid: String, doc: AcademicDocument) {
        if (doc.id.isBlank()) return
        val updates = hashMapOf<String, Any>(
            "title" to doc.title.ifBlank { "Naskah Tanpa Judul" }.take(300),
            "subtitle" to doc.subtitle.take(300),
            "courseName" to doc.courseName.take(150),
            "authorName" to doc.authorName.take(120),
            "nim" to doc.nim.take(40),
            "lecturerName" to doc.lecturerName.take(120),
            "studyProgram" to doc.studyProgram.take(120),
            "faculty" to doc.faculty.take(120),
            "campusName" to doc.campusName.take(150),
            "year" to doc.year.take(10),
            "campusTemplate" to doc.campusTemplate.ifBlank { "SN-Dikti" }.take(40),
            "citationStyle" to doc.citationStyle,
            "citationMode" to doc.citationMode,
            "logoPosition" to doc.logoPosition,
            "logoSizeCm" to doc.logoSizeCm.coerceIn(1.0, 6.0),
            "journalColumns" to doc.journalColumns.coerceIn(1L, 2L),
            "fontName" to doc.fontName.ifBlank { "Times New Roman" }.take(60),
            "fontSizePt" to doc.fontSizePt.coerceIn(10L, 14L),
            "lineSpacing" to doc.lineSpacing.coerceIn(1.0, 2.5),
            "marginTopCm" to doc.marginTopCm.coerceIn(1.0, 6.0),
            "marginLeftCm" to doc.marginLeftCm.coerceIn(1.0, 6.0),
            "marginRightCm" to doc.marginRightCm.coerceIn(1.0, 6.0),
            "marginBottomCm" to doc.marginBottomCm.coerceIn(1.0, 6.0),
            "customTemplateAttached" to doc.customTemplateAttached,
            "customTemplateName" to doc.customTemplateName.take(150),
            "logoLocalPath" to doc.logoLocalPath.take(300),
            "includeKataPengantar" to doc.includeKataPengantar,
            "status" to doc.status,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docsRef(uid).document(doc.id).update(updates).await()
    }

    suspend fun saveSection(
        uid: String,
        docId: String,
        sectionId: String,
        content: String,
        completed: Boolean
    ) {
        val trimmed = content.take(150000)
        val words = countWords(trimmed)
        sectionsRef(uid, docId).document(sectionId).update(
            hashMapOf<String, Any>(
                "content" to trimmed,
                "wordCount" to words,
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recomputeDocumentStats(uid, docId)
    }

    suspend fun updateSectionFull(
        uid: String,
        docId: String,
        sectionId: String,
        sectionTitle: String,
        content: String,
        completed: Boolean
    ) {
        val safeTitle = sectionTitle.trim().ifBlank { "Bagian" }.take(150)
        val trimmed = content.take(150000)
        val words = countWords(trimmed).coerceIn(0L, 100000L)
        sectionsRef(uid, docId).document(sectionId).update(
            hashMapOf<String, Any>(
                "sectionTitle" to safeTitle,
                "content" to trimmed,
                "wordCount" to words,
                "completed" to completed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recomputeDocumentStats(uid, docId)
    }

    suspend fun replaceDocumentSections(
        uid: String,
        docId: String,
        newSections: List<DocumentSection>
    ): List<DocumentSection> {
        val existing = sectionsRef(uid, docId).get().await()
        val existingIds = existing.documents.map { it.id }.toSet()
        val newIds = newSections.indices.map { "sec_$it" }.toSet()
        val batch = db.batch()
        for (snap in existing.documents) {
            if (snap.id !in newIds) {
                batch.delete(snap.reference)
            }
        }
        val persisted = mutableListOf<DocumentSection>()
        newSections.forEachIndexed { idx, sec ->
            val newId = "sec_$idx"
            val ref = sectionsRef(uid, docId).document(newId)
            val trimmed = sec.content.take(150000)
            val words = countWords(trimmed).coerceIn(0L, 100000L)
            val safeOrder = idx.toLong().coerceIn(0L, 100L)
            val safeGroup = sec.chapterGroup.ifBlank { "BAGIAN" }.take(100)
            val safeTitle = sec.sectionTitle.ifBlank { "Subbab ${idx + 1}" }.take(150)
            if (newId in existingIds) {
                val updateData = hashMapOf<String, Any>(
                    "orderIndex" to safeOrder,
                    "chapterGroup" to safeGroup,
                    "sectionTitle" to safeTitle,
                    "content" to trimmed,
                    "wordCount" to words,
                    "completed" to sec.completed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(ref, updateData)
            } else {
                val createData = hashMapOf<String, Any>(
                    "userId" to uid,
                    "docId" to docId,
                    "orderIndex" to safeOrder,
                    "chapterGroup" to safeGroup,
                    "sectionTitle" to safeTitle,
                    "content" to trimmed,
                    "wordCount" to words,
                    "completed" to sec.completed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, createData)
            }
            persisted += sec.copy(
                id = newId,
                orderIndex = safeOrder,
                chapterGroup = safeGroup,
                sectionTitle = safeTitle,
                content = trimmed,
                wordCount = words
            )
        }
        batch.commit().await()
        recomputeDocumentStats(uid, docId)
        return persisted
    }

    suspend fun recomputeDocumentStats(uid: String, docId: String) {
        val secSnap = sectionsRef(uid, docId).get().await()
        var totalWords = 0L
        var completedCount = 0L
        for (s in secSnap.documents) {
            totalWords += (s.getLong("wordCount") ?: 0L)
            if (s.getBoolean("completed") == true) completedCount++
        }
        val sectionCount = secSnap.size().toLong()
        val status = when {
            sectionCount > 0L && completedCount == sectionCount -> "COMPLETED"
            totalWords > 0L -> "REVIEW"
            else -> "DRAFT"
        }
        docsRef(uid).document(docId).update(
            hashMapOf<String, Any>(
                "wordCount" to totalWords.coerceIn(0L, 500000L),
                "sectionCount" to sectionCount.coerceIn(0L, 100L),
                "completedSections" to completedCount.coerceIn(0L, 100L),
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteDocument(uid: String, docId: String) {
        val childCollections = listOf(
            sectionsRef(uid, docId),
            refsRef(uid, docId),
            diagramsRef(uid, docId)
        )
        for (col in childCollections) {
            val snap = runCatching { col.get().await() }.getOrNull() ?: continue
            val docsToDelete = snap.documents
            for (chunk in docsToDelete.chunked(450)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
        docsRef(uid).document(docId).delete().await()
    }

    suspend fun addReference(uid: String, docId: String, item: ReferenceItem) {
        val refDoc = refsRef(uid, docId).document()
        refDoc.set(
            hashMapOf<String, Any>(
                "userId" to uid,
                "docId" to docId,
                "title" to item.title.ifBlank { "Tanpa Judul" }.take(400),
                "authors" to item.authors.ifBlank { "Anonim" }.take(300),
                "year" to item.year.take(10),
                "journalName" to item.journalName.take(250),
                "publisherCity" to item.publisherCity.take(120),
                "volume" to item.volume.take(30),
                "issue" to item.issue.take(30),
                "pages" to item.pages.take(60),
                "doi" to item.doi.take(150),
                "doiVerified" to item.doiVerified,
                "sourceDb" to item.sourceDb.ifBlank { "Manual" }.take(40),
                "directQuote" to item.directQuote.take(3000),
                "quotePageNote" to item.quotePageNote.ifBlank { "Halaman belum tersedia pada metadata sumber" }.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteReference(uid: String, docId: String, refId: String) {
        refsRef(uid, docId).document(refId).delete().await()
    }

    suspend fun saveDiagram(uid: String, docId: String, item: DiagramItem) {
        val diagDoc = diagramsRef(uid, docId).document()
        diagDoc.set(
            hashMapOf<String, Any>(
                "userId" to uid,
                "docId" to docId,
                "title" to item.title.ifBlank { "Diagram" }.take(200),
                "diagramType" to item.diagramType,
                "svgContent" to item.svgContent.take(100000),
                "nodesCount" to item.nodesCount.coerceIn(1L, 50L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun countWords(text: String): Long {
        if (text.isBlank()) return 0L
        return text.trim().split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
    }
}
