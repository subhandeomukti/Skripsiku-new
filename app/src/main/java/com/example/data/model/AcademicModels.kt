package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DocumentType(val label: String, val shortDesc: String) {
    MAKALAH("Makalah", "Tanpa Abstrak • A4 4-3-3-3 cm • Times New Roman 12"),
    JURNAL("Artikel Jurnal", "IMRAD • Support Template 1/2 Kolom (.docx)"),
    SKRIPSI("Skripsi Lengkap", "Abstrak s.d. Bab V • Pedoman Kampus Nasional");

    companion object {
        fun safeValueOf(raw: String?): DocumentType =
            entries.firstOrNull { it.name == raw } ?: MAKALAH
    }
}

enum class CitationStyle(val label: String) {
    APA7("APA 7"),
    IEEE("IEEE"),
    CHICAGO("Chicago"),
    HARVARD("Harvard");

    companion object {
        fun safeValueOf(raw: String?): CitationStyle =
            entries.firstOrNull { it.name == raw } ?: APA7
    }
}

enum class CitationMode(val label: String) {
    IN_TEXT("Sitasi Dalam Teks"),
    FOOTNOTE("Catatan Kaki (Footnote)");

    companion object {
        fun safeValueOf(raw: String?): CitationMode =
            entries.firstOrNull { it.name == raw } ?: IN_TEXT
    }
}

enum class LogoPosition(val label: String) {
    ABOVE_TITLE("Di Atas Judul"),
    BELOW_TITLE("Di Bawah Judul"),
    BELOW_AUTHOR("Di Bawah Nama Penulis");

    companion object {
        fun safeValueOf(raw: String?): LogoPosition =
            entries.firstOrNull { it.name == raw } ?: ABOVE_TITLE
    }
}

enum class DocumentStatus(val label: String) {
    DRAFT("Draf"),
    REVIEW("Tinjauan"),
    COMPLETED("Siap Cetak");

    companion object {
        fun safeValueOf(raw: String?): DocumentStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class CampusTemplate(
    val label: String,
    val fontName: String,
    val fontSizePt: Int,
    val lineSpacing: Double,
    val topCm: Double,
    val leftCm: Double,
    val rightCm: Double,
    val bottomCm: Double
) {
    STANDAR_MAKALAH("Standar Makalah", "Times New Roman", 12, 1.5, 4.0, 3.0, 3.0, 3.0),
    SN_DIKTI("SN-Dikti Nasional", "Times New Roman", 12, 1.5, 4.0, 4.0, 3.0, 3.0),
    UI("Universitas Indonesia (UI)", "Times New Roman", 12, 1.5, 4.0, 4.0, 3.0, 3.0),
    UGM("Universitas Gadjah Mada (UGM)", "Times New Roman", 12, 1.5, 4.0, 4.0, 3.0, 3.0),
    ITB("Institut Teknologi Bandung (ITB)", "Times New Roman", 12, 1.5, 3.0, 3.5, 2.5, 3.0),
    UB("Universitas Brawijaya (UB)", "Times New Roman", 12, 1.5, 4.0, 4.0, 3.0, 3.0),
    IPB("IPB University", "Times New Roman", 12, 1.5, 3.0, 3.5, 2.5, 3.0),
    CUSTOM_TEMPLATE("Template Kustom Unggahan", "Times New Roman", 12, 1.5, 3.0, 3.0, 3.0, 3.0);

    companion object {
        fun safeValueOf(raw: String?): CampusTemplate =
            entries.firstOrNull { it.name == raw } ?: STANDAR_MAKALAH
    }
}

enum class DiagramType(val label: String) {
    KERANGKA_PEMIKIRAN("Kerangka Pemikiran"),
    ALUR_PENELITIAN("Alur Penelitian"),
    ARSITEKTUR("Arsitektur Sistem"),
    CUSTOM("Diagram Kustom");

    companion object {
        fun safeValueOf(raw: String?): DiagramType =
            entries.firstOrNull { it.name == raw } ?: KERANGKA_PEMIKIRAN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val university: String = "",
    val studyProgram: String = "",
    val nim: String = "",
    val dailyWordGoal: Long = 500L,
    val totalWordsWritten: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(100).ifBlank { "Mahasiswa" },
        "email" to email.take(150),
        "university" to university.take(150),
        "studyProgram" to studyProgram.take(150),
        "nim" to nim.take(40),
        "dailyWordGoal" to dailyWordGoal.coerceIn(100L, 50000L),
        "totalWordsWritten" to totalWordsWritten.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AcademicDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docType: String = DocumentType.MAKALAH.name,
    val title: String = "",
    val subtitle: String = "",
    val courseName: String = "",
    val authorName: String = "",
    val nim: String = "",
    val lecturerName: String = "",
    val studyProgram: String = "",
    val faculty: String = "",
    val campusName: String = "",
    val year: String = "2026",
    val campusTemplate: String = CampusTemplate.STANDAR_MAKALAH.name,
    val citationStyle: String = CitationStyle.APA7.name,
    val citationMode: String = CitationMode.IN_TEXT.name,
    val logoPosition: String = LogoPosition.ABOVE_TITLE.name,
    val logoSizeCm: Double = 3.2,
    val journalColumns: Long = 1L,
    val fontName: String = "Times New Roman",
    val fontSizePt: Long = 12L,
    val lineSpacing: Double = 1.5,
    val marginTopCm: Double = 4.0,
    val marginLeftCm: Double = 3.0,
    val marginRightCm: Double = 3.0,
    val marginBottomCm: Double = 3.0,
    val wordCount: Long = 0L,
    val targetWords: Long = 3500L,
    val sectionCount: Long = 0L,
    val completedSections: Long = 0L,
    val status: String = DocumentStatus.DRAFT.name,
    val customTemplateAttached: Boolean = false,
    val customTemplateName: String? = null,
    val logoLocalPath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedDocType: DocumentType get() = DocumentType.safeValueOf(docType)
    val parsedCitationStyle: CitationStyle get() = CitationStyle.safeValueOf(citationStyle)
    val parsedCitationMode: CitationMode get() = CitationMode.safeValueOf(citationMode)
    val parsedLogoPosition: LogoPosition get() = LogoPosition.safeValueOf(logoPosition)
    val parsedStatus: DocumentStatus get() = DocumentStatus.safeValueOf(status)
    val parsedCampusTemplate: CampusTemplate get() = CampusTemplate.safeValueOf(campusTemplate)

    fun toCreateMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "docType" to parsedDocType.name,
            "title" to title.trim().take(300).ifBlank { "Naskah Akademik Baru" },
            "subtitle" to subtitle.trim().take(300),
            "courseName" to courseName.trim().take(150),
            "authorName" to authorName.trim().take(120),
            "nim" to nim.trim().take(40),
            "lecturerName" to lecturerName.trim().take(120),
            "studyProgram" to studyProgram.trim().take(120),
            "faculty" to faculty.trim().take(120),
            "campusName" to campusName.trim().take(150),
            "year" to year.trim().take(10).ifBlank { "2026" },
            "campusTemplate" to parsedCampusTemplate.name,
            "citationStyle" to parsedCitationStyle.name,
            "citationMode" to parsedCitationMode.name,
            "logoPosition" to parsedLogoPosition.name,
            "logoSizeCm" to logoSizeCm.coerceIn(1.0, 6.0),
            "journalColumns" to journalColumns.coerceIn(1L, 2L),
            "fontName" to fontName.trim().take(60).ifBlank { "Times New Roman" },
            "fontSizePt" to fontSizePt.coerceIn(10L, 14L),
            "lineSpacing" to lineSpacing.coerceIn(1.0, 2.5),
            "marginTopCm" to marginTopCm.coerceIn(1.0, 6.0),
            "marginLeftCm" to marginLeftCm.coerceIn(1.0, 6.0),
            "marginRightCm" to marginRightCm.coerceIn(1.0, 6.0),
            "marginBottomCm" to marginBottomCm.coerceIn(1.0, 6.0),
            "wordCount" to wordCount.coerceIn(0L, 500000L),
            "targetWords" to targetWords.coerceIn(100L, 500000L),
            "sectionCount" to sectionCount.coerceIn(0L, 100L),
            "completedSections" to completedSections.coerceIn(0L, 100L),
            "status" to parsedStatus.name,
            "customTemplateAttached" to customTemplateAttached,
            "customTemplateName" to customTemplateName?.trim()?.take(150),
            "logoLocalPath" to logoLocalPath?.trim()?.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class DocumentSection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docId: String = "",
    val orderIndex: Long = 0L,
    val chapterGroup: String = "",
    val sectionTitle: String = "",
    val content: String = "",
    val wordCount: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "docId" to docId,
        "orderIndex" to orderIndex.coerceIn(0L, 100L),
        "chapterGroup" to chapterGroup.trim().take(100).ifBlank { "Bagian" },
        "sectionTitle" to sectionTitle.trim().take(150).ifBlank { "Subbab" },
        "content" to content.take(150000),
        "wordCount" to wordCount.coerceIn(0L, 100000L),
        "completed" to completed,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class ReferenceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docId: String = "",
    val title: String = "",
    val authors: String = "",
    val year: String = "",
    val journalName: String = "",
    val publisherCity: String = "",
    val volume: String = "",
    val issue: String = "",
    val pages: String = "",
    val doi: String = "",
    val doiVerified: Boolean = false,
    val sourceDb: String = "Crossref",
    val directQuote: String = "",
    val quotePageNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "docId" to docId,
        "title" to title.trim().take(400).ifBlank { "Referensi Ilmiah" },
        "authors" to authors.trim().take(300).ifBlank { "Penulis Tidak Tercantum" },
        "year" to year.trim().take(10),
        "journalName" to journalName.trim().take(250),
        "publisherCity" to publisherCity.trim().take(120),
        "volume" to volume.trim().take(30),
        "issue" to issue.trim().take(30),
        "pages" to pages.trim().take(60),
        "doi" to doi.trim().take(150),
        "doiVerified" to doiVerified,
        "sourceDb" to sourceDb.trim().take(40).ifBlank { "Crossref" },
        "directQuote" to directQuote.trim().take(3000),
        "quotePageNote" to quotePageNote.trim().take(120),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class DiagramItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docId: String = "",
    val title: String = "",
    val diagramType: String = DiagramType.KERANGKA_PEMIKIRAN.name,
    val svgContent: String = "",
    val nodesCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedDiagramType: DiagramType get() = DiagramType.safeValueOf(diagramType)

    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "docId" to docId,
        "title" to title.trim().take(200).ifBlank { "Diagram Penelitian" },
        "diagramType" to parsedDiagramType.name,
        "svgContent" to svgContent.take(100000).ifBlank { "<svg xmlns='http://www.w3.org/2000/svg'></svg>" },
        "nodesCount" to nodesCount.coerceIn(1L, 50L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
