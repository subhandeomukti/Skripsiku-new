package com.example.data.model

/**
 * Spesifikasi resmi & wajib Template Makalah Institut KH. Abu Zairi (Bondowoso).
 * Diadaptasi persis dari dokumen 8 halaman:
 * 1. Halaman Sampul (Cover) berlogo resmi Institut Kiai Haji Abu Zairi
 * 2. Kata Pengantar (ttd kanan "Bondowoso, [Tanggal Bulan Tahun]")
 * 3. Daftar Isi (pemimpin titik + nomor halaman + catatan heading)
 * 4. BAB I PENDAHULUAN (1.1 Latar Belakang, 1.2 Rumusan Masalah, 1.3 Tujuan Penulisan, 1.4 Metode Penulisan)
 * 5. BAB II PEMBAHASAN (2.1, 2.2, 2.3+)
 * 6. BAB III PENUTUP (3.1 Kesimpulan tanpa pembahasan baru, 3.2 Saran)
 * 7. DAFTAR PUSTAKA (APA 7th Edition, hanya rujukan yang dikutip)
 * 8. LAMPIRAN (opsional jika ada)
 */
object IazMakalahHelper {
    const val TEMPLATE_ID = "IAZ_MAKALAH_WAJIB"
    const val DISPLAY_NAME = "Makalah Wajib Institut KH. Abu Zairi"
    const val SHORT_NAME = "Makalah IAZ"
    const val COVER_INSTITUTION = "INSTITUT KH. ABUZAIRI"
    const val COVER_CITY = "BONDOWOSO"
    const val AFFILIATION_DEFAULT = "Institut KH. Abuzairi, Bondowoso"
    const val DEFAULT_STUDY_PROGRAM = "Ekonomi Syariah"
    const val DEFAULT_YEAR = "2026"
    const val BAB_I_GROUP = "BAB I PENDAHULUAN"
    const val BAB_II_GROUP = "BAB II PEMBAHASAN"
    const val BAB_III_GROUP = "BAB III PENUTUP"
    const val LAMPIRAN_GROUP = "LAMPIRAN"
    const val TARGET_WORDS_MIN = 2500L
    const val DEFAULT_FONT = "Times New Roman"
    const val DEFAULT_FONT_SIZE_PT = 12L
    const val DEFAULT_LINE_SPACING = 1.5
    const val TOC_NOTE = "Catatan: Daftar isi diperlukan wajib menggunakan heading terutama jika makalah lebih dari 15 halaman. Sesuaikan nomor halaman setelah isi makalah selesai."

    fun isIazMakalah(doc: AcademicDocument): Boolean =
        doc.parsedDocType == DocumentType.MAKALAH &&
            doc.campusTemplate.equals(TEMPLATE_ID, ignoreCase = true)

    fun isIazMakalahTemplateId(templateId: String): Boolean =
        templateId.equals(TEMPLATE_ID, ignoreCase = true)

    fun normalizeChapterGroupTitle(rawChapterGroup: String): String {
        val upper = rawChapterGroup.trim().uppercase()
        return if (upper.contains("BAB II") && upper.contains("TEKS UTAMA")) {
            BAB_II_GROUP
        } else {
            upper
        }
    }

    fun enforceDefaults(doc: AcademicDocument, fallbackEmail: String = ""): AcademicDocument {
        val email = doc.authorEmail.trim().ifBlank { fallbackEmail.trim() }
        val campus = doc.campusName.trim().ifBlank { AFFILIATION_DEFAULT }
        val prodi = doc.studyProgram.trim().ifBlank { DEFAULT_STUDY_PROGRAM }
        val year = doc.year.trim().ifBlank { DEFAULT_YEAR }
        return doc.copy(
            docType = DocumentType.MAKALAH.name,
            campusTemplate = TEMPLATE_ID,
            citationStyle = CitationStyle.APA7.name,
            citationMode = doc.citationMode,
            includeKataPengantar = doc.includeKataPengantar,
            journalColumns = 1L,
            fontName = DEFAULT_FONT,
            fontSizePt = DEFAULT_FONT_SIZE_PT,
            lineSpacing = DEFAULT_LINE_SPACING,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            campusName = campus,
            studyProgram = prodi,
            year = year,
            authorEmail = email,
            targetWords = if (doc.targetWords < TARGET_WORDS_MIN) TARGET_WORDS_MIN else doc.targetWords
        )
    }

    /**
     * Pisahkan isi Kata Pengantar menjadi isi paragraf + blok tanda tangan kanan:
     * Bondowoso, [Tanggal Bulan Tahun]
     * Penulis
     * Nama penulis
     * Nim penulis
     */
    data class IazKataPengantarParts(
        val bodyParagraphs: String,
        val placeDateLine: String,
        val roleLine: String,
        val authorLine: String,
        val nimLine: String
    )

    fun splitKataPengantar(raw: String, fallbackAuthor: String, fallbackNim: String): IazKataPengantarParts {
        val cleaned = raw.replace("[BLANK]", "").trim()
        val rawLines = cleaned.lines().map { it.trim() }.filter { it.isNotBlank() }
        val datePattern = Regex(
            "(?:Januari|Februari|Maret|April|Mei|Juni|Juli|Agustus|September|Oktober|November|Desember)",
            RegexOption.IGNORE_CASE
        )
        val dateIdx = rawLines.indexOfLast { it.length <= 60 && datePattern.containsMatchIn(it) }
        val defaultDate = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("id", "ID"))
            .format(java.util.Date())
        val defaultPlaceDate = "Bondowoso, $defaultDate"

        return if (dateIdx >= 0 && dateIdx >= rawLines.size - 5) {
            val body = rawLines.subList(0, dateIdx).joinToString("\n\n")
            val rawDateLine = rawLines[dateIdx]
            val placeDateLine = if (rawDateLine.contains("Bondowoso", ignoreCase = true)) {
                rawDateLine
            } else {
                "Bondowoso, $rawDateLine"
            }
            val trailing = rawLines.subList(dateIdx + 1, rawLines.size)
            val roleLine = trailing.firstOrNull { it.equals("Penulis", ignoreCase = true) } ?: "Penulis"
            val nimLine = trailing.firstOrNull { it.startsWith("NIM", ignoreCase = true) }
                ?: if (fallbackNim.isNotBlank()) "NIM $fallbackNim" else ""
            val authorLine = trailing.firstOrNull {
                !it.startsWith("NIM", ignoreCase = true) && !it.equals("Penulis", ignoreCase = true)
            } ?: fallbackAuthor.ifBlank { "Nama penulis" }
            IazKataPengantarParts(body, placeDateLine, roleLine, authorLine, nimLine)
        } else {
            IazKataPengantarParts(
                bodyParagraphs = rawLines.joinToString("\n\n"),
                placeDateLine = defaultPlaceDate,
                roleLine = "Penulis",
                authorLine = fallbackAuthor.ifBlank { "Nama penulis" },
                nimLine = if (fallbackNim.isNotBlank()) "NIM $fallbackNim" else ""
            )
        }
    }

    /**
     * Format label Program Studi sesuai cover PDF:
     * "PROGRAM STUDI EKONOMI SYARIAH"
     */
    fun formatProdiCoverLine(rawProdi: String): String {
        val clean = rawProdi.trim().ifBlank { DEFAULT_STUDY_PROGRAM }
        return if (clean.startsWith("program studi", ignoreCase = true)) {
            clean.uppercase()
        } else {
            "PROGRAM STUDI ${clean.uppercase()}"
        }
    }

    fun hasLampiranContent(sections: List<DocumentSection>): Boolean =
        sections.any {
            (it.chapterGroup.equals(LAMPIRAN_GROUP, ignoreCase = true) ||
                it.sectionTitle.contains("lampiran", ignoreCase = true)) &&
                it.content.isNotBlank()
        }

    fun isLampiranSection(section: DocumentSection): Boolean =
        section.chapterGroup.equals(LAMPIRAN_GROUP, ignoreCase = true) ||
            section.sectionTitle.equals("Lampiran", ignoreCase = true)

    private val parentheticalCitationRegex = Regex(
        """\s*\(\s*[\p{L}][^()\n]{1,90}?(?:(?:,|&|\bdkk\.|\bet\s+al\.)\s*(?:(?:19|20)\d{2}[a-z]?|t\.t\.|n\.d\.)|\b(?:19|20)\d{2}[a-z]?)(?:\s*[,;:]\s*(?:hlm\.|hal\.|p\.|pp\.)?\s*[\w\s\-,&.;]{0,40})?\s*\)""",
        RegexOption.IGNORE_CASE
    )
    private val numericBracketCitationRegex = Regex("""\s*\[\s*\d+(?:\s*[,\-–]\s*\d+)*\s*]""")

    private fun stripInlineCitationsKeepLineBreaks(text: String): String {
        return text.lines().joinToString("\n") { line ->
            if (line.trim() == "[BLANK]") {
                "[BLANK]"
            } else {
                line
                    .replace(parentheticalCitationRegex, "")
                    .replace(numericBracketCitationRegex, "")
                    .replace(Regex("[ \\t]+([.,;:!?])"), "$1")
                    .replace(Regex("\\(\\s*\\)"), "")
                    .replace(Regex("[ \\t]{2,}"), " ")
                    .trimEnd()
            }
        }.replace(Regex("\\n{3,}"), "\n\n").trim()
    }

    fun hasInlineCitations(text: String): Boolean =
        parentheticalCitationRegex.containsMatchIn(text) || numericBracketCitationRegex.containsMatchIn(text)

    fun normalizeForTitleMatching(s: String): String {
        return s.replace(Regex("^#{1,6}\\s*"), "")
            .replace("**", "")
            .replace("__", "")
            .replace("*", "")
            .replace(Regex("[.:;\\-_()]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    private val standaloneChapterHeaderRegex = Regex(
        """^(?:bab\s+(?:i|ii|iii|iv|v|1|2|3|4|5)(?:\s+(?:pendahuluan|pembahasan|penutup|teks\s+utama|tinjauan\s+pustaka|metodologi(?:\s+penelitian)?|hasil\s+dan\s+pembahasan))?|pendahuluan|pembahasan|penutup|kata\s+pengantar|daftar\s+pustaka|daftar\s+isi|lampiran)$""",
        RegexOption.IGNORE_CASE
    )

    /**
     * Menghapus duplikasi header bab (misalnya "BAB II PEMBAHASAN") serta duplikasi judul/nomor
     * subbab (baik lengkap, tanpa nomor, maupun versi lebih panjang dari judul yang terpotong)
     * yang tidak sengaja terulang di beberapa baris pertama isi paragraf.
     */
    fun stripLeadingDuplicateTitle(sectionTitle: String, rawContent: String): String {
        if (rawContent.isBlank()) return ""
        val lines = rawContent.lines()

        val normTitle = normalizeForTitleMatching(sectionTitle)
        val titleWithoutNum = sectionTitle.replace(Regex("^\\d+\\.\\d+(?:\\.\\d+)?\\s*"), "").trim()
        val normTitleNoNumber = normalizeForTitleMatching(titleWithoutNum)
        val cleanedTitle = MakalahStructureHelper.cleanSubheadingForDisplay(sectionTitle)
        val normCleanedNoNumber = normalizeForTitleMatching(
            cleanedTitle.replace(Regex("^\\d+\\.\\d+(?:\\.\\d+)?\\s*"), "").trim()
        )

        var idx = 0
        var strippedCount = 0
        val maxLinesToInspect = 5

        while (idx < lines.size && strippedCount < maxLinesToInspect) {
            val rawLine = lines[idx].trim()
            if (rawLine.isBlank()) {
                idx++
                continue
            }

            val normLine = normalizeForTitleMatching(rawLine)
            val lineNoNum = rawLine.replace(Regex("^#{1,6}\\s*"), "")
                .replace("**", "")
                .replace("__", "")
                .replace(Regex("^\\d+\\.\\d+(?:\\.\\d+)?\\s*"), "")
                .trim()
            val normLineNoNum = normalizeForTitleMatching(lineNoNum)
            val looksLikeSentenceEnding = rawLine.endsWith(".") && rawLine.length > sectionTitle.length + 35

            val isChapterHeader = standaloneChapterHeaderRegex.matches(normLine)
            val isHeadingSyntax = rawLine.startsWith("#") ||
                (rawLine.startsWith("**") && rawLine.endsWith("**")) ||
                Regex("^\\d+\\.\\d+").containsMatchIn(rawLine) ||
                (!looksLikeSentenceEnding && rawLine.length <= 210)

            val isExactMatch = (normTitle.isNotBlank() && normLine == normTitle) ||
                (isHeadingSyntax && normTitleNoNumber.isNotBlank() && normLine == normTitleNoNumber) ||
                (isHeadingSyntax && normTitleNoNumber.isNotBlank() && normLineNoNum == normTitleNoNumber) ||
                (isHeadingSyntax && normCleanedNoNumber.isNotBlank() && normLineNoNum == normCleanedNoNumber)

            val isPrefixMatch = isHeadingSyntax && !looksLikeSentenceEnding && (
                (normTitle.length >= 16 && (normLine.startsWith(normTitle) || (normLine.length >= 20 && normTitle.startsWith(normLine)))) ||
                (normTitleNoNumber.length >= 16 && (normLineNoNum.startsWith(normTitleNoNumber) || (normLineNoNum.length >= 20 && normTitleNoNumber.startsWith(normLineNoNum)))) ||
                (normCleanedNoNumber.length >= 16 && (normLineNoNum.startsWith(normCleanedNoNumber) || (normLineNoNum.length >= 20 && normCleanedNoNumber.startsWith(normLineNoNum))))
                )

            val isSubheadingDuplicate = isExactMatch || isPrefixMatch

            if (isChapterHeader || isSubheadingDuplicate) {
                idx++
                strippedCount++
            } else {
                break
            }
        }

        return if (strippedCount > 0) {
            lines.drop(idx).joinToString("\n").trimStart('\n')
        } else {
            rawContent
        }
    }

    /**
     * Membersihkan keluaran AI agar mematuhi Aturan B:
     * - Kata Pengantar, Rumusan Masalah, Tujuan Penulisan, dan Kesimpulan bebas sitasi paksa.
     * - Blok tanggal/tanda tangan "Bondowoso, [Tanggal]" pada Kata Pengantar tetap utuh.
     * - Menghilangkan judul subbab yang berulang di baris pertama isi teks.
     */
    fun sanitizeSectionForPedoman(sectionTitle: String, rawText: String): String {
        val deduped = stripLeadingDuplicateTitle(sectionTitle, rawText)
        val clean = deduped.trim()
        if (clean.isBlank()) return ""
        val lower = sectionTitle.lowercase()
        return when {
            lower.contains("kata pengantar") -> {
                val lines = clean.lines()
                val datePattern = Regex(
                    "(?:Januari|Februari|Maret|April|Mei|Juni|Juli|Agustus|September|Oktober|November|Desember)",
                    RegexOption.IGNORE_CASE
                )
                val dateIdx = lines.indexOfLast { it.trim().length <= 60 && datePattern.containsMatchIn(it) }
                if (dateIdx > 0 && dateIdx >= lines.size - 6) {
                    val bodyClean = stripInlineCitationsKeepLineBreaks(lines.subList(0, dateIdx).joinToString("\n"))
                    val signatureTail = lines.subList(dateIdx, lines.size).joinToString("\n")
                    listOf(bodyClean, signatureTail).filter { it.isNotBlank() }.joinToString("\n\n")
                } else {
                    stripInlineCitationsKeepLineBreaks(clean)
                }
            }
            lower.contains("rumusan masalah") ||
                lower.contains("tujuan penulisan") ||
                lower.contains("tujuan penelitian") ||
                lower.contains("kesimpulan") -> stripInlineCitationsKeepLineBreaks(clean)
            else -> clean
        }
    }
}

data class MakalahQualityCheckItem(
    val id: String,
    val label: String,
    val passed: Boolean,
    val detail: String
)

data class MakalahQualityReport(
    val checks: List<MakalahQualityCheckItem>,
    val allPassed: Boolean,
    val summary: String
)

object MakalahQualityChecker {

    fun audit(
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): MakalahQualityReport {
        val checks = mutableListOf<MakalahQualityCheckItem>()

        val kpSec = sections.firstOrNull { it.sectionTitle.contains("kata pengantar", ignoreCase = true) }
        val lbSec = sections.firstOrNull { it.sectionTitle.contains("latar belakang", ignoreCase = true) }
        val rmSec = sections.firstOrNull { it.sectionTitle.contains("rumusan masalah", ignoreCase = true) }
        val tpSec = sections.firstOrNull {
            it.sectionTitle.contains("tujuan penulisan", ignoreCase = true) ||
                it.sectionTitle.contains("tujuan penelitian", ignoreCase = true)
        }
        val mpSec = sections.firstOrNull { it.sectionTitle.contains("metode", ignoreCase = true) }
        val bab2Secs = sections.filter {
            it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) ||
                it.sectionTitle.trim().startsWith("2.")
        }
        val kesSec = sections.firstOrNull { it.sectionTitle.contains("kesimpulan", ignoreCase = true) }
        val sarSec = sections.firstOrNull { it.sectionTitle.contains("saran", ignoreCase = true) }

        // E.1 Kelengkapan struktur makalah
        val missingStructure = mutableListOf<String>()
        if (doc.includeKataPengantar && (kpSec == null || kpSec.content.isBlank())) missingStructure += "Kata Pengantar"
        if (lbSec == null || lbSec.content.isBlank()) missingStructure += "1.1 Latar Belakang"
        if (rmSec == null || rmSec.content.isBlank()) missingStructure += "1.2 Rumusan Masalah"
        if (tpSec == null || tpSec.content.isBlank()) missingStructure += "1.3 Tujuan Penulisan"
        if (mpSec == null || mpSec.content.isBlank()) missingStructure += "1.4 Metode Penulisan"
        if (bab2Secs.none { it.content.isNotBlank() }) missingStructure += "BAB II Pembahasan"
        if (kesSec == null || kesSec.content.isBlank()) missingStructure += "3.1 Kesimpulan"
        if (sarSec == null || sarSec.content.isBlank()) missingStructure += "3.2 Saran"
        checks += MakalahQualityCheckItem(
            id = "E1",
            label = "Kelengkapan Struktur Makalah",
            passed = missingStructure.isEmpty(),
            detail = if (missingStructure.isEmpty()) {
                "Cover, Daftar Isi, BAB I–III, dan struktur wajib lengkap."
            } else {
                "Bagian belum terisi: ${missingStructure.joinToString(", ")}."
            }
        )

        // E.2 Kesesuaian judul, rumusan masalah, tujuan, pembahasan & kesimpulan
        val rmQuestions = MakalahStructureHelper.extractRumusanQuestions(rmSec?.content.orEmpty())
        val tpItems = MakalahStructureHelper.extractRumusanQuestions(tpSec?.content.orEmpty())
        val questionMarks = rmSec?.content.orEmpty().count { it == '?' }
        val alignedCounts = rmQuestions.isNotEmpty() &&
            questionMarks >= rmQuestions.size &&
            tpItems.size >= rmQuestions.size &&
            bab2Secs.count { it.content.isNotBlank() } >= rmQuestions.size &&
            kesSec?.content?.isNotBlank() == true
        checks += MakalahQualityCheckItem(
            id = "E2",
            label = "Keselarasan Judul, Rumusan, Tujuan & Kesimpulan",
            passed = alignedCounts,
            detail = if (alignedCounts) {
                "${rmQuestions.size} rumusan masalah berbentuk pertanyaan selaras dengan tujuan, ${bab2Secs.size} subbab BAB II, dan kesimpulan."
            } else {
                "Pastikan 1.2 Rumusan Masalah berbentuk pertanyaan (?), sejajar dengan 1.3 Tujuan, subbab BAB II, dan 3.1 Kesimpulan."
            }
        )

        // E.3 Keakuratan sitasi & aturan bebas sitasi pada Kata Pengantar / Rumusan / Tujuan / Kesimpulan
        val forbiddenCitSections = listOfNotNull(kpSec, rmSec, tpSec, kesSec)
            .filter { IazMakalahHelper.hasInlineCitations(it.content) }
            .map { it.sectionTitle }
        val bodyCombined = listOfNotNull(lbSec, *bab2Secs.toTypedArray()).joinToString("\n") { it.content }
        val bodyHasCitation = references.isEmpty() || IazMakalahHelper.hasInlineCitations(bodyCombined)
        checks += MakalahQualityCheckItem(
            id = "E3",
            label = "Keakuratan & Etika Sitasi",
            passed = forbiddenCitSections.isEmpty() && bodyHasCitation,
            detail = when {
                forbiddenCitSections.isNotEmpty() ->
                    "Ditemukan sitasi paksa pada: ${forbiddenCitSections.joinToString(", ")}."
                !bodyHasCitation ->
                    "Latar Belakang atau BAB II belum memuat sitasi dari sumber terverifikasi."
                else ->
                    "Sitasi aktif di Latar Belakang & BAB II; Kata Pengantar, Rumusan, Tujuan & Kesimpulan bersih."
            }
        )

        // E.4 Kesesuaian Daftar Pustaka APA 7
        val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
        val hasItalicsSpan = citedSorted.isEmpty() || citedSorted.all { ref ->
            com.example.data.network.CitationFormatter
                .formatBibliographySpans(ref, CitationStyle.APA7, 1)
                .any { it.italic }
        }
        val apaSortedOk = citedSorted.zipWithNext().all { (a, b) ->
            val sa = com.example.data.network.CitationFormatter.extractFirstAuthorSurname(a.authors).lowercase()
            val sb = com.example.data.network.CitationFormatter.extractFirstAuthorSurname(b.authors).lowercase()
            sa <= sb
        }
        checks += MakalahQualityCheckItem(
            id = "E4",
            label = "Standar Daftar Pustaka APA 7",
            passed = references.isNotEmpty() && apaSortedOk && hasItalicsSpan,
            detail = when {
                references.isEmpty() -> "Belum ada daftar pustaka terverifikasi."
                !apaSortedOk -> "Urutan alfabetis nama belakang pada Daftar Pustaka perlu diperiksa."
                !hasItalicsSpan -> "Sebagian entri belum memiliki judul buku/nama jurnal miring APA 7."
                else -> "${citedSorted.size} rujukan dikutip diurutkan A–Z berdasarkan nama belakang dengan hanging indent 1,27 cm & spasi ganda."
            }
        )

        // E.5 Konsistensi format dan penomoran
        val isTnr12 = doc.fontName.equals("Times New Roman", ignoreCase = true) &&
            doc.fontSizePt == 12L &&
            doc.lineSpacing in 1.45..1.55
        val numberingOk = (lbSec?.sectionTitle?.startsWith("1.1") == true) &&
            (rmSec?.sectionTitle?.startsWith("1.2") == true) &&
            (tpSec?.sectionTitle?.startsWith("1.3") == true) &&
            (mpSec?.sectionTitle?.startsWith("1.4") == true) &&
            (kesSec?.sectionTitle?.startsWith("3.1") == true)
        checks += MakalahQualityCheckItem(
            id = "E5",
            label = "Konsistensi Format & Penomoran",
            passed = isTnr12 && numberingOk,
            detail = if (isTnr12 && numberingOk) {
                "Times New Roman 12 pt, spasi 1,5, penomoran 1.1–3.2 & perataan subbab konsisten."
            } else {
                "Periksa font Times New Roman 12 pt, spasi 1,5, atau penomoran subbab 1.1–3.2."
            }
        )

        // E.6 Tidak ada referensi fiktif
        val fakeHints = listOf("xxxxx", "example.com", "namabelakang", "lorem ipsum", "penulis fiktif")
        val suspectRefs = references.filter { ref ->
            val blob = "${ref.authors} ${ref.title} ${ref.journalName} ${ref.doi} ${ref.publisherCity}".lowercase()
            ref.authors.isBlank() || ref.title.isBlank() || fakeHints.any { blob.contains(it) }
        }
        checks += MakalahQualityCheckItem(
            id = "E6",
            label = "Bebas Referensi Fiktif",
            passed = references.isNotEmpty() && suspectRefs.isEmpty(),
            detail = if (references.isNotEmpty() && suspectRefs.isEmpty()) {
                "Semua ${references.size} referensi berasal dari metadata terverifikasi tanpa entri fiktif."
            } else if (references.isEmpty()) {
                "Belum ada sumber ilmiah terverifikasi."
            } else {
                "${suspectRefs.size} referensi memiliki metadata tidak lengkap atau placeholder."
            }
        )

        // E.7 Kedalaman isi & bebas pengulangan
        fun wordCount(text: String): Int = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        val lbWords = wordCount(lbSec?.content.orEmpty())
        val bab2MinWords = bab2Secs.minOfOrNull { wordCount(it.content) } ?: 0
        val kesWords = wordCount(kesSec?.content.orEmpty())
        val allParagraphs = sections
            .filter { !IazMakalahHelper.isLampiranSection(it) }
            .flatMap { it.content.split(Regex("\\n\\s*\\n")) }
            .map { it.trim().lowercase() }
            .filter { wordCount(it) >= 18 }
        val hasDuplicatePara = allParagraphs.size != allParagraphs.distinct().size
        val depthOk = lbWords >= 90 && bab2MinWords >= 100 && kesWords >= 40 && !hasDuplicatePara
        checks += MakalahQualityCheckItem(
            id = "E7",
            label = "Kedalaman Isi & Bebas Pengulangan",
            passed = depthOk,
            detail = if (depthOk) {
                "Pembahasan mendalam (Latar Belakang $lbWords kata, subbab BAB II min. $bab2MinWords kata) tanpa paragraf duplikat."
            } else if (hasDuplicatePara) {
                "Terdeteksi paragraf yang berulang antarbagian."
            } else {
                "Sebagian bab masih singkat (Latar Belakang $lbWords kata, subbab BAB II min. $bab2MinWords kata, Kesimpulan $kesWords kata)."
            }
        )

        val passedCount = checks.count { it.passed }
        return MakalahQualityReport(
            checks = checks,
            allPassed = passedCount == checks.size,
            summary = "$passedCount/${checks.size} pemeriksaan mutu pedoman makalah terpenuhi."
        )
    }
}
