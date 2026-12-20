package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

enum class DocumentType(val label: String, val shortLabel: String, val description: String) {
    MAKALAH(
        label = "Makalah Akademik",
        shortLabel = "Makalah",
        description = "Tanpa Abstrak · Cover & Logo Kampus · BAB I–III"
    ),
    JURNAL(
        label = "Artikel Jurnal Ilmiah",
        shortLabel = "Jurnal",
        description = "Wajib Template Jurnal Baitul Hikmah · Institut KH Abu Zairi · APA"
    ),
    SKRIPSI(
        label = "Skripsi Lengkap",
        shortLabel = "Skripsi",
        description = "Abstrak hingga BAB V · Preset SN-Dikti & Kampus"
    )
}

enum class CitationStyle(val label: String) {
    APA7("APA 7"),
    IEEE("IEEE"),
    CHICAGO("Chicago"),
    HARVARD("Harvard")
}

enum class CitationMode(val label: String) {
    IN_TEXT("Sitasi Dalam Teks"),
    FOOTNOTE("Catatan Kaki")
}

enum class LogoPosition(val label: String) {
    ABOVE_TITLE("Di Atas Judul"),
    BELOW_TITLE("Di Bawah Judul"),
    BELOW_AUTHOR("Di Bawah Penulis")
}

enum class DocumentStatus(val label: String) {
    DRAFT("Draf"),
    REVIEW("Tinjauan"),
    COMPLETED("Selesai")
}

enum class DiagramType(val label: String) {
    KERANGKA_PEMIKIRAN("Kerangka Pemikiran"),
    ALUR_PENELITIAN("Alur Penelitian"),
    ARSITEKTUR("Arsitektur Sistem"),
    CUSTOM("Kustom")
}

data class UserProfile(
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
)

data class AcademicDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docType: String = DocumentType.MAKALAH.name,
    val title: String = "",
    val subtitle: String = "",
    val courseName: String = "",
    val authorName: String = "",
    val authorEmail: String = "",
    val nim: String = "",
    val lecturerName: String = "",
    val studyProgram: String = "",
    val faculty: String = "",
    val campusName: String = "",
    val year: String = "2026",
    val campusTemplate: String = "SN-Dikti",
    val citationStyle: String = CitationStyle.APA7.name,
    val citationMode: String = CitationMode.IN_TEXT.name,
    val logoPosition: String = LogoPosition.ABOVE_TITLE.name,
    val logoSizeCm: Double = 3.0,
    val journalColumns: Long = 1L,
    val fontName: String = "Times New Roman",
    val fontSizePt: Long = 12L,
    val lineSpacing: Double = 1.5,
    val marginTopCm: Double = 4.0,
    val marginLeftCm: Double = 3.0,
    val marginRightCm: Double = 3.0,
    val marginBottomCm: Double = 3.0,
    val wordCount: Long = 0L,
    val targetWords: Long = 2500L,
    val sectionCount: Long = 0L,
    val completedSections: Long = 0L,
    val status: String = DocumentStatus.DRAFT.name,
    val customTemplateAttached: Boolean = false,
    val customTemplateName: String = "",
    val logoLocalPath: String = "",
    val includeKataPengantar: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedDocType: DocumentType
        get() = DocumentType.entries.firstOrNull { it.name == docType } ?: DocumentType.MAKALAH

    val parsedCitationStyle: CitationStyle
        get() = CitationStyle.entries.firstOrNull { it.name == citationStyle } ?: CitationStyle.APA7

    val parsedCitationMode: CitationMode
        get() = CitationMode.entries.firstOrNull { it.name == citationMode } ?: CitationMode.IN_TEXT

    val parsedLogoPosition: LogoPosition
        get() = LogoPosition.entries.firstOrNull { it.name == logoPosition } ?: LogoPosition.ABOVE_TITLE

    val parsedStatus: DocumentStatus
        get() = DocumentStatus.entries.firstOrNull { it.name == status } ?: DocumentStatus.DRAFT
}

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
)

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
    val sourceDb: String = "Manual",
    val directQuote: String = "",
    val quotePageNote: String = "Halaman belum tersedia pada metadata sumber",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DiagramItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val docId: String = "",
    val title: String = "",
    val diagramType: String = DiagramType.KERANGKA_PEMIKIRAN.name,
    val svgContent: String = "",
    val nodesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: DiagramType
        get() = DiagramType.entries.firstOrNull { it.name == diagramType } ?: DiagramType.KERANGKA_PEMIKIRAN
}
