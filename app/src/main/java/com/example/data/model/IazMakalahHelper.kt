package com.example.data.model

/**
 * Spesifikasi resmi & wajib Template Makalah Institut KH. Abu Zairi (Bondowoso).
 * Diadaptasi persis dari dokumen 8 halaman:
 * 1. Halaman Sampul (Cover) berlogo resmi Institut Kiai Haji Abu Zairi
 * 2. Kata Pengantar (ttd kanan "Bondowoso, [Tanggal Bulan Tahun]")
 * 3. Daftar Isi (pemimpin titik + nomor halaman + catatan heading)
 * 4. BAB I PENDAHULUAN (1.1 Latar Belakang, 1.2 Rumusan Masalah, 1.3 Tujuan Penulisan, 1.4 Metode Penulisan)
 * 5. BAB II TEKS UTAMA / PEMBAHASAN (2.1, 2.2, 2.3+)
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
    const val BAB_II_GROUP = "BAB II TEKS UTAMA / PEMBAHASAN"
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

    fun enforceDefaults(doc: AcademicDocument, fallbackEmail: String = ""): AcademicDocument {
        val email = doc.authorEmail.trim().ifBlank { fallbackEmail.trim() }
        val campus = doc.campusName.trim().ifBlank { AFFILIATION_DEFAULT }
        val prodi = doc.studyProgram.trim().ifBlank { DEFAULT_STUDY_PROGRAM }
        val year = doc.year.trim().ifBlank { DEFAULT_YEAR }
        return doc.copy(
            docType = DocumentType.MAKALAH.name,
            campusTemplate = TEMPLATE_ID,
            citationStyle = CitationStyle.APA7.name,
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
}
