package com.example.data.model

/**
 * Spesifikasi resmi template prosiding/jurnal
 * ICHES: International Conference on Humanity Education and Social.
 */
object IchesJournalHelper {
    const val TEMPLATE_ID = "ICHES_CONFERENCE"
    const val DISPLAY_NAME = "ICHES (International Conference on Humanity Education and Social)"
    const val SHORT_NAME = "ICHES"
    const val HEADER_TITLE = "ICHES: International Conference on Humanity Education and Social"
    const val FOOTER_LINE = "ICHES6 : International Conference on Humanity Education and Social"
    const val AFFILIATION_DEFAULT = "Nama Perguruan Tinggi, Indonesia"
    const val EMAIL_PLACEHOLDER = "emailpenulis1@gmail.com"
    const val TARGET_WORDS_MIN = 4000L
    const val TARGET_WORDS_MAX = 6000L
    const val ABSTRACT_MIN_WORDS = 150
    const val ABSTRACT_MAX_WORDS = 200
    const val MIN_REFERENCES = 10

    fun isIches(doc: AcademicDocument): Boolean =
        doc.parsedDocType == DocumentType.JURNAL &&
            doc.campusTemplate.equals(TEMPLATE_ID, ignoreCase = true)

    fun isIchesTemplateId(templateId: String): Boolean =
        templateId.equals(TEMPLATE_ID, ignoreCase = true)

    /**
     * Terapkan pengaturan wajib template ICHES:
     * - Kertas A4, 1 kolom, margin 2.5 cm merata
     * - Font Cambria 12 pt, spasi 1.0 (khusus Abstrak: Cambria 12 pt italic 1 spasi)
     * - Sitasi wajib APA (innote)
     * - Target kata 4.000 - 6.000 kata (bawaan 4.000)
     */
    fun enforceDefaults(doc: AcademicDocument, fallbackEmail: String = ""): AcademicDocument {
        if (doc.parsedDocType != DocumentType.JURNAL) return doc
        val email = doc.authorEmail.trim().ifBlank { fallbackEmail.trim() }
        val campus = doc.campusName.trim().ifBlank { AFFILIATION_DEFAULT }
        val clampedTarget = when {
            doc.targetWords < TARGET_WORDS_MIN -> TARGET_WORDS_MIN
            doc.targetWords > TARGET_WORDS_MAX -> TARGET_WORDS_MAX
            else -> doc.targetWords
        }
        return doc.copy(
            campusTemplate = TEMPLATE_ID,
            citationStyle = CitationStyle.APA7.name,
            journalColumns = 1L,
            fontName = "Cambria",
            fontSizePt = 12L,
            lineSpacing = 1.0,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            campusName = campus,
            authorEmail = email,
            targetWords = clampedTarget
        )
    }
}
