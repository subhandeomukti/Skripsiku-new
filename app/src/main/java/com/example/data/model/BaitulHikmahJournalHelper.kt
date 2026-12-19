package com.example.data.model

data class BaitulHikmahAbstractParts(
    val abstractEn: String = "",
    val keywordsEn: String = "",
    val abstractId: String = "",
    val keywordsId: String = ""
)

/**
 * Spesifikasi resmi & wajib template Jurnal Baitul Hikmah
 * Abu Zairi College of Sharia Sciences (Institut KH Abu Zairi, Bondowoso).
 */
object BaitulHikmahJournalHelper {
    const val TEMPLATE_ID = "BAITUL_HIKMAH_IAZ"
    const val JOURNAL_NAME = "Jurnal Baitul Hikmah"
    const val INSTITUTION_EN = "Abu Zairi College of Sharia Sciences"
    const val INSTITUTION_ID = "Institut KH Abu Zairi"
    const val AFFILIATION_DEFAULT = "Institut KH Abu Zairi, Bondowoso"
    const val ADDRESS_LINE = "Jln. Raya Pakisan RT/RW 06/01 Pakisan Tlogosari Bondowoso 68272"
    const val PHONE_LINE = "Phone: 0823-3063-4877"
    const val E_ISSN_LINE = "E-ISSN: XXX-XXX"
    const val P_ISSN_LINE = "P-ISSN: XXX-XXX"
    const val DOI_LINE = "Doi- xxxxxxxxxxxxxxxxxxx"
    const val EMAIL_PLACEHOLDER = "address@mail.ac.id"
    const val TARGET_WORDS_MIN = 5000L
    const val TARGET_WORDS_MAX = 7000L

    fun volumeLine(year: String): String {
        val cleanYear = year.trim().ifBlank { "2025" }
        return "Volume 01 No 01 Tahun $cleanYear"
    }

    /**
     * Sesuai ketetapan pengguna, template Jurnal Baitul Hikmah wajib digunakan
     * pada setiap pembuatan naskah bertipe JURNAL.
     */
    fun isMandatoryJournalTemplate(doc: AcademicDocument): Boolean =
        doc.parsedDocType == DocumentType.JURNAL

    /**
     * Terapkan pengaturan wajib template Jurnal Baitul Hikmah (Institut KH Abu Zairi):
     * - Format 1 kolom bersih, kertas A4, margin 2.5 cm merata
     * - Font Book Antiqua 11 pt (Abstrak Georgia 10 pt italic 1 spasi)
     * - Sitasi wajib APA 7
     * - Target kata 5.000 - 7.000 kata (bawaan 5.000)
     */
    fun enforceDefaults(doc: AcademicDocument, fallbackEmail: String = ""): AcademicDocument {
        if (doc.parsedDocType != DocumentType.JURNAL) return doc
        val email = doc.authorEmail.trim().ifBlank { fallbackEmail.trim() }
        val campus = doc.campusName.trim().ifBlank { AFFILIATION_DEFAULT }
        return doc.copy(
            campusTemplate = TEMPLATE_ID,
            citationStyle = CitationStyle.APA7.name,
            journalColumns = 1L,
            fontName = "Book Antiqua",
            fontSizePt = 11L,
            lineSpacing = 1.15,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            campusName = campus,
            authorEmail = email,
            targetWords = if (doc.targetWords < TARGET_WORDS_MIN) TARGET_WORDS_MIN else doc.targetWords
        )
    }

    /**
     * Pisahkan isi bagian "Abstract & Abstrak" menjadi 4 blok baku:
     * Abstract (EN), Keywords (EN), Abstrak (ID), dan Kata Kunci (ID).
     */
    fun parseAbstractParts(rawContent: String): BaitulHikmahAbstractParts {
        val text = rawContent
            .replace("\r\n", "\n")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace("**", "")
            .trim()
        if (text.isBlank()) return BaitulHikmahAbstractParts()

        val kwEnRegex = Regex("(?im)^\\s*(?:keywords?)\\s*[:\\-]?\\s*(.+)$")
        val kwIdRegex = Regex("(?im)^\\s*(?:kata\\s+kunci)\\s*[:\\-]?\\s*(.+)$")
        val abstractEnHeader = Regex("(?im)^\\s*abstract\\s*[:\\-]?\\s*")
        val abstractIdHeader = Regex("(?im)^\\s*abstrak\\s*[:\\-]?\\s*")

        val enStart = abstractEnHeader.find(text)
        val idStart = abstractIdHeader.find(text)

        val enChunk = when {
            enStart != null && idStart != null && enStart.range.first < idStart.range.first ->
                text.substring(enStart.range.last + 1, idStart.range.first).trim()
            enStart != null && idStart == null ->
                text.substring(enStart.range.last + 1).trim()
            else -> ""
        }

        val idChunk = when {
            idStart != null && enStart != null && idStart.range.first < enStart.range.first ->
                text.substring(idStart.range.last + 1, enStart.range.first).trim()
            idStart != null ->
                text.substring(idStart.range.last + 1).trim()
            enStart == null -> text
            else -> ""
        }

        fun splitBodyAndKeywords(chunk: String, kwRegex: Regex): Pair<String, String> {
            val match = kwRegex.find(chunk)
            return if (match != null) {
                val body = chunk.substring(0, match.range.first).trim()
                val kw = match.groupValues[1].trim().trimEnd('.')
                body to kw
            } else {
                chunk.trim() to ""
            }
        }

        val (enBody, enKw) = splitBodyAndKeywords(enChunk, kwEnRegex)
        val (idBody, idKw) = splitBodyAndKeywords(idChunk, kwIdRegex)

        return BaitulHikmahAbstractParts(
            abstractEn = enBody,
            keywordsEn = enKw,
            abstractId = idBody,
            keywordsId = idKw
        )
    }

    fun isAbstractSection(section: DocumentSection): Boolean {
        val g = section.chapterGroup.lowercase()
        val t = section.sectionTitle.lowercase()
        return g.contains("abstrak") || g.contains("abstract") || t.contains("abstrak") || t.contains("abstract")
    }

    fun isTableCaption(line: String): Boolean =
        Regex("(?i)^(table|tabel)\\s+\\d+\\.?\\s*").containsMatchIn(line.trim())

    fun isFigureCaption(line: String): Boolean =
        Regex("(?i)^(gambar|figure)\\s+\\d+\\.?\\s*").containsMatchIn(line.trim())
}
