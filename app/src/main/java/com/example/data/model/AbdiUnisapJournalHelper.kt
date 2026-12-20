package com.example.data.model

data class AbdiUnisapAbstractParts(
    val abstractId: String = "",
    val keywords: List<String> = emptyList()
)

/**
 * Spesifikasi resmi template jurnal pengabdian masyarakat
 * ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat.
 */
object AbdiUnisapJournalHelper {
    const val TEMPLATE_ID = "ABDI_UNISAP"
    const val SHORT_NAME = "ABDI UNISAP"
    const val DISPLAY_NAME = "ABDI UNISAP (Jurnal Pengabdian Kepada Masyarakat)"
    const val JOURNAL_TITLE = "ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat"
    const val VOLUME_LINE = "Volume 4, Nomor 2, Desember 2026"
    const val ISSN_LINE = "E-ISSN 2987-9175 | P-ISSN 2987-9183"
    const val WEBSITE_LINE = "Website: https://ejurnal-unisap.ac.id/abdiunisap"
    const val EMAIL_LINE = "Email: ejurnal.abdiunisap@gmail.com"
    const val LICENSE_LINE = "This is an open-access article under the CC BY-SA 4.0 license."
    const val AFFILIATION_DEFAULT = "Asal Institusi Penulis, Indonesia"
    const val EMAIL_PLACEHOLDER = "penulis@kampus.ac.id"
    const val TARGET_WORDS_MIN = 3500L
    const val TARGET_WORDS_MAX = 5500L
    const val ABSTRACT_MIN_WORDS = 150
    const val ABSTRACT_MAX_WORDS = 200
    const val MIN_REFERENCES = 15

    fun isAbdiUnisap(doc: AcademicDocument): Boolean =
        doc.parsedDocType == DocumentType.JURNAL &&
            doc.campusTemplate.equals(TEMPLATE_ID, ignoreCase = true)

    fun isAbdiUnisapTemplateId(templateId: String): Boolean =
        templateId.equals(TEMPLATE_ID, ignoreCase = true)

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
            fontName = "Times New Roman",
            fontSizePt = 11L,
            lineSpacing = 1.15,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            campusName = campus,
            authorEmail = email,
            targetWords = clampedTarget
        )
    }

    /**
     * Ekstrak 1 paragraf ABSTRAK Bahasa Indonesia (maks 200 kata, bebas sitasi)
     * dan daftar hingga 5 Kata Kunci untuk kolom kiri "Info Artikel".
     */
    fun parseAbstractParts(rawContent: String): AbdiUnisapAbstractParts {
        val text = rawContent
            .replace("\r\n", "\n")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace("**", "")
            .trim()
        if (text.isBlank()) return AbdiUnisapAbstractParts()

        val kwRegex = Regex("(?im)^\\s*(?:kata\\s+kunci|keywords?)\\s*[:\\-]?\\s*(.+)$")
        val absIdHeader = Regex("(?im)^\\s*abstrak\\s*[:\\-]?\\s*")
        val kwMatch = kwRegex.find(text)
        val rawKeywords = kwMatch?.groupValues?.get(1).orEmpty()
        var body = if (kwMatch != null) text.substring(0, kwMatch.range.first).trim() else text

        // If bilingual content somehow came in, prefer Indonesian Abstrak block
        val idMatch = absIdHeader.find(body)
        if (idMatch != null) {
            body = body.substring(idMatch.range.last + 1).trim()
        } else {
            body = body.replace(Regex("(?im)^\\s*abstract\\s*[:\\-]?\\s*"), "").trim()
        }

        // Remove citations, numbering, and excessive line breaks
        val cleanBody = body
            .replace(Regex("\\[?\\([^()\\n]*?(?:19|20)\\d{2}[a-z]?[^()\\n]*?\\)\\]?"), "")
            .replace(Regex("\\[\\s*\\d+(?:\\s*[,\\-–]\\s*\\d+)*\\s*]"), "")
            .replace(Regex("(?<!\\*)\\*([^\\*\\n]{1,120}?)\\*(?!\\*)"), "$1")
            .replace(Regex("\\s+([.,;:!?])"), "$1")
            .replace(Regex("\\n+"), " ")
            .replace(Regex("[ \\t]{2,}"), " ")
            .trim()

        val words = cleanBody.split(Regex("\\s+")).filter { it.isNotBlank() }
        val finalBody = if (words.size <= ABSTRACT_MAX_WORDS) {
            cleanBody
        } else {
            val sliced = words.take(ABSTRACT_MAX_WORDS).joinToString(" ")
            val lastDot = sliced.lastIndexOf('.')
            if (lastDot > sliced.length * 0.6) sliced.substring(0, lastDot + 1).trim()
            else sliced.trimEnd(',', ';', ':') + "."
        }

        val keywords = rawKeywords
            .replace(Regex("[“”\"']"), "")
            .split(Regex("[;,]"))
            .map { it.trim().trimEnd('.', ';') }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(5)

        return AbdiUnisapAbstractParts(
            abstractId = finalBody,
            keywords = keywords
        )
    }

    fun volumeLine(year: String): String {
        val cleanYear = year.trim().ifBlank { "2026" }
        return if (cleanYear == "2026") VOLUME_LINE else "Volume 4, Nomor 2, Desember $cleanYear"
    }
}
