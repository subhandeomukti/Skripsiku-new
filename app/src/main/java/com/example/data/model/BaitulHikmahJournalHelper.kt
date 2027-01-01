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
    const val MIN_REFERENCES = 10
    const val RECENCY_YEARS = 10
    const val TARGET_JOURNAL_REFS = 15

    fun isWithinLastYears(year: String, years: Int = RECENCY_YEARS): Boolean {
        val parsed = Regex("(19|20)\\d{2}").find(year)?.value?.toIntOrNull() ?: return false
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        return parsed in (currentYear - years + 1)..(currentYear + 1)
    }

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

    fun isBaitulHikmahTemplate(doc: AcademicDocument): Boolean {
        if (doc.parsedDocType != DocumentType.JURNAL) return false
        if (doc.customTemplateAttached) return false
        val tpl = doc.campusTemplate.trim()
        if (tpl.equals("CUSTOM_UPLOAD", ignoreCase = true)) return false
        if (LaporanPenelitianHelper.isLaporanTemplateId(tpl)) return false
        if (IazMakalahHelper.isIazMakalahTemplateId(tpl)) return false
        if (AcademicTemplateCatalogHelper.isInstitutionalCatalogId(tpl)) return false
        if (AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(tpl)) return false
        if (IchesJournalHelper.isIchesTemplateId(tpl)) return false
        return tpl.equals(TEMPLATE_ID, ignoreCase = true) ||
            tpl.isBlank() ||
            tpl.equals("SN-Dikti", ignoreCase = true)
    }

    /**
     * Terapkan pengaturan wajib template Jurnal Baitul Hikmah (Institut KH Abu Zairi):
     * - Format 1 kolom bersih, kertas A4, margin 2.5 cm merata
     * - Font Book Antiqua 11 pt (Abstrak Georgia 10 pt italic 1 spasi)
     * - Sitasi wajib APA 7
     * - Target kata 5.000 - 7.000 kata (bawaan 5.000)
     */
    fun enforceDefaults(doc: AcademicDocument, fallbackEmail: String = ""): AcademicDocument {
        if (AcademicTemplateCatalogHelper.isInstitutionalCatalogId(doc.campusTemplate)) {
            return AcademicTemplateCatalogHelper.enforceDefaults(doc.campusTemplate, doc, fallbackEmail)
        }
        if (LaporanPenelitianHelper.isLaporanTemplateId(doc.campusTemplate)) {
            return LaporanPenelitianHelper.enforceDefaults(doc, fallbackEmail)
        }
        if (IazMakalahHelper.isIazMakalahTemplateId(doc.campusTemplate)) {
            return IazMakalahHelper.enforceDefaults(doc, fallbackEmail)
        }
        if (doc.parsedDocType != DocumentType.JURNAL) return doc
        // Jangan timpa jika pengguna melampirkan template kustom sendiri atau memilih template kustom
        if (doc.customTemplateAttached || doc.campusTemplate.equals("CUSTOM_UPLOAD", ignoreCase = true)) {
            return doc
        }
        if (AbdiUnisapJournalHelper.isAbdiUnisap(doc)) {
            return AbdiUnisapJournalHelper.enforceDefaults(doc, fallbackEmail)
        }
        if (IchesJournalHelper.isIches(doc)) {
            return IchesJournalHelper.enforceDefaults(doc, fallbackEmail)
        }
        // Jangan timpa jika bukan template Baitul Hikmah atau SN-Dikti
        if (!isBaitulHikmahTemplate(doc)) {
            return doc
        }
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
    fun parseAbstractParts(rawContent: String, maxWords: Int = 250): BaitulHikmahAbstractParts {
        val text = rawContent
            .replace("\r\n", "\n")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("\\*{1,3}"), "")
            .replace(Regex("(?m)^\\s*[•\\-–—]\\s*(?=(?:abstract|abstrak|keywords?|kata[\\s\\-]+kunci)\\b)", RegexOption.IGNORE_CASE), "")
            .trim()
        if (text.isBlank()) return BaitulHikmahAbstractParts()

        val kwEnRegex = Regex("(?im)(?:^|[.\\n])\\s*keywords?\\s*[:\\-–]?\\s*([\\s\\S]+?)(?=\\n\\s*(?:abstrak|kata[\\s\\-]+kunci)\\b|$)")
        val kwIdRegex = Regex("(?im)(?:^|[.\\n])\\s*(?:kata[\\s\\-]+kunci|keywords?)\\s*[:\\-–]?\\s*([\\s\\S]+?)(?=\\n\\s*(?:abstract|keywords?)\\b|$)")
        val anyKataKunciRegex = Regex("(?im)(?:^|[.\\n])\\s*kata[\\s\\-]+kunci\\s*[:\\-–]?\\s*([^\\n]+)")
        val abstractEnHeader = Regex("(?im)(?:^|\\n)\\s*_?abstract_?\\s*[:\\-–]?\\s*")
        val abstractIdHeader = Regex("(?im)(?:^|\\n)\\s*_?abstrak_?\\s*[:\\-–]?\\s*")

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
                val keepPeriod = if (chunk.getOrNull(match.range.first) == '.') 1 else 0
                val body = chunk.substring(0, (match.range.first + keepPeriod).coerceAtMost(chunk.length)).trim()
                val kw = match.groupValues[1]
                    .replace(Regex("\\s*\\n+\\s*"), ", ")
                    .replace(Regex(",\\s*,"), ",")
                    .trim()
                    .trimEnd('.', ',', ';')
                body to kw
            } else {
                chunk.trim() to ""
            }
        }

        val (rawEnBody, rawEnKw) = splitBodyAndKeywords(enChunk, kwEnRegex)
        val (rawIdBody, rawIdKw) = splitBodyAndKeywords(idChunk, kwIdRegex)

        val cleanedEnBody = enforceMaxWords(stripCitationsFromAbstract(rawEnBody), maxWords)
        val cleanedIdBody = enforceMaxWords(stripCitationsFromAbstract(rawIdBody), maxWords)

        val parsedIdKw = normalizeKeywords(rawIdKw)
            .ifBlank {
                val stray = anyKataKunciRegex.find(text)?.groupValues?.getOrNull(1).orEmpty()
                normalizeKeywords(stray)
            }
            .ifBlank {
                if (cleanedIdBody.isNotBlank()) extractIndonesianKeywordsFromAbstract(cleanedIdBody) else ""
            }

        return BaitulHikmahAbstractParts(
            abstractEn = cleanedEnBody,
            keywordsEn = normalizeKeywords(rawEnKw),
            abstractId = cleanedIdBody,
            keywordsId = parsedIdKw
        )
    }

    private fun extractIndonesianKeywordsFromAbstract(abstractId: String): String {
        val stopwords = setOf(
            "yang", "dan", "di", "ke", "dari", "pada", "dalam", "untuk", "dengan", "atau",
            "ini", "itu", "tersebut", "adalah", "ialah", "merupakan", "sebagai", "oleh",
            "karena", "namun", "tetapi", "sedangkan", "melalui", "serta", "juga", "bahwa",
            "dapat", "akan", "telah", "sudah", "belum", "tidak", "bukan", "secara", "lebih",
            "sangat", "antara", "sehingga", "kendati", "demikian", "maupun", "agar", "saat",
            "ketika", "bagi", "tentang", "terhadap", "berupa", "seperti", "hanya", "masih",
            "menjadi", "meliputi", "mencakup", "menunjukkan", "penelitian", "studi", "kajian",
            "bertujuan", "mengkaji", "menguji", "menganalisis", "permasalahan", "utama",
            "menggunakan", "pendekatan", "hasil", "metode", "metodologi", "tujuan", "simpulan",
            "kesimpulan", "data", "analisis", "faktor", "dampak", "peran", "bagaimana", "apa",
            "para", "banyak", "semua", "setiap", "lain", "lainnya", "satu", "dua", "tiga"
        )
        val tokens = abstractId
            .lowercase()
            .replace(Regex("\\([^)]*\\)"), " ")
            .replace(Regex("[^\\p{L}\\s-]"), " ")
            .split(Regex("\\s+"))
            .map { it.trim().trim('-') }
            .filter { it.length >= 3 }

        if (tokens.isEmpty()) return ""

        // Score meaningful 2-word bigrams first (academic key phrases)
        val bigramCounts = LinkedHashMap<String, Int>()
        for (i in 0 until tokens.size - 1) {
            val a = tokens[i]
            val b = tokens[i + 1]
            if (a !in stopwords && b !in stopwords && a != b) {
                val phrase = "$a $b"
                bigramCounts[phrase] = (bigramCounts[phrase] ?: 0) + 1
            }
        }
        val unigramCounts = LinkedHashMap<String, Int>()
        tokens.filter { it !in stopwords && it.length >= 4 }.forEach { w ->
            unigramCounts[w] = (unigramCounts[w] ?: 0) + 1
        }

        val picked = mutableListOf<String>()
        // Prioritize repeated bigrams, then salient unique bigrams
        bigramCounts.entries
            .sortedByDescending { it.value }
            .forEach { (phrase, _) ->
                if (picked.size < 4 && picked.none { existing ->
                        val exWords = existing.split(" ")
                        val phWords = phrase.split(" ")
                        exWords.any { it in phWords } && existing != phrase
                    }
                ) {
                    picked.add(phrase)
                }
            }
        // Top up with highest-frequency single terms if fewer than 4 phrases
        if (picked.size < 4) {
            unigramCounts.entries
                .sortedByDescending { it.value }
                .forEach { (w, _) ->
                    if (picked.size < 4 && picked.none { it.contains(w) }) {
                        picked.add(w)
                    }
                }
        }
        return normalizeKeywords(picked.joinToString(", "))
    }

    private fun stripCitationsFromAbstract(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            // Strip parenthesized/bracketed citations containing a year, e.g. [(Ulum, 2023)], (Firdaus dkk., 2024, hlm. 130-146), (Smith & Jones, 2022)
            .replace(Regex("\\[?\\([^()\\n]*?(?:19|20)\\d{2}[a-z]?[^()\\n]*?\\)\\]?"), "")
            // Strip numeric bracket citations like [1], [1, 2], [1-3]
            .replace(Regex("\\[\\s*\\d+(?:\\s*[,\\-–]\\s*\\d+)*\\s*]"), "")
            // Strip stray inline asterisk italics
            .replace(Regex("(?<!\\*)\\*([^\\*\\n]{1,120}?)\\*(?!\\*)"), "$1")
            .replace("**", "")
            // Clean spacing before punctuation and collapse whitespace
            .replace(Regex("\\s+([.,;:!?])"), "$1")
            .replace(Regex("\\(\\s*\\)"), "")
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\\n{2,}"), " ")
            .trim()
    }

    private fun enforceMaxWords(text: String, maxWords: Int): String {
        val clean = text.trim()
        if (clean.isBlank()) return ""
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size <= maxWords) return clean
        val sliced = words.take(maxWords).joinToString(" ")
        val lastPeriod = sliced.lastIndexOf('.')
        return if (lastPeriod > sliced.length * 0.6) {
            sliced.substring(0, lastPeriod + 1).trim()
        } else {
            sliced.trimEnd(',', ';', ':') + "."
        }
    }

    private fun normalizeKeywords(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("[“”\"']"), "")
            .split(Regex("[,;]"))
            .map { it.trim().trimEnd('.') }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(5)
            .joinToString(", ")
    }

    fun isAbstractSection(section: DocumentSection): Boolean {
        val g = section.chapterGroup.lowercase()
        val t = section.sectionTitle.lowercase()
        return g.contains("abstrak") || g.contains("abstract") || t.contains("abstrak") || t.contains("abstract")
    }

    fun isTableCaption(line: String): Boolean =
        Regex("(?i)^(table|tabel)\\s+\\d+\\.?\\s*").containsMatchIn(line.trim())

    fun isFigureCaption(line: String): Boolean =
        FigureHelper.isFigureCaption(line)

    fun isSourceLine(line: String): Boolean =
        Regex("(?i)^(sumber|source)\\s*:").containsMatchIn(FigureHelper.stripMarkdownWrapper(line))

    /**
     * Sesuai aturan Jurnal Baitul Hikmah: hanya rujukan yang benar-benar disitasi
     * di dalam isi naskah (di luar Abstrak) yang dicantumkan dalam Daftar Pustaka,
     * diurutkan secara alfabetis (A–Z) berdasarkan nama penulis (APA 7).
     * Bila teks belum memiliki sitasi eksplisit, semua rujukan diurutkan A–Z sebagai cadangan aman.
     */
    fun filterCitedAndSortAlphabetically(
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): List<ReferenceItem> {
        if (references.isEmpty()) return emptyList()
        val bodyLower = sections
            .filterNot {
                isAbstractSection(it) ||
                    it.sectionTitle.contains("kata pengantar", ignoreCase = true)
            }
            .joinToString("\n") { it.content }
            .lowercase()

        val sortedAll = references.sortedWith(
            compareBy<ReferenceItem>(
                {
                    com.example.data.network.CitationFormatter
                        .extractFirstAuthorSurname(it.authors)
                        .ifBlank { "zzz" }
                        .lowercase()
                },
                { it.year.trim() },
                { it.title.trim().lowercase() }
            )
        )
        if (bodyLower.isBlank()) return sortedAll

        val cited = sortedAll.filter { ref ->
            val cleanDoi = ref.doi.trim().lowercase()
            if (cleanDoi.startsWith("10.") && bodyLower.contains(cleanDoi)) return@filter true

            val yearNum = Regex("(19|20)\\d{2}").find(ref.year)?.value.orEmpty()
            val firstAuthor = com.example.data.network.CitationFormatter
                .splitAuthorNames(ref.authors)
                .firstOrNull()
                .orEmpty()
                .trim()
            val surname = com.example.data.network.CitationFormatter
                .extractFirstAuthorSurname(ref.authors)
                .lowercase()
            val authorTokens = firstAuthor
                .replace(Regex("[^\\p{L}\\s-]"), " ")
                .split(Regex("\\s+"))
                .map { it.trim().lowercase() }
                .filter { it.length >= 3 && it !in setOf("dkk", "and", "dan", "bin", "binti", "prof", "drs", "dra", "phd") }

            val authorHit = authorTokens.any { token ->
                Regex("(?i)\\b${Regex.escape(token)}\\b").containsMatchIn(bodyLower)
            }
            if (yearNum.isNotBlank() && authorHit && bodyLower.contains(yearNum)) {
                return@filter true
            }
            if (surname.length >= 2 && yearNum.isNotBlank()) {
                val pattern = Regex("(?i)${Regex.escape(surname)}[^)\\n]{0,40}${Regex.escape(yearNum)}")
                if (pattern.containsMatchIn(bodyLower)) return@filter true
            }
            false
        }
        return if (cited.isNotEmpty()) cited else sortedAll
    }
}
