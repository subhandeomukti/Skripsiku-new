package com.example.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TimPenelitiRow(
    val nama: String,
    val idNumber: String,
    val jabatan: String
)

data class PengesahanMetadata(
    val judulPenelitian: String,
    val peneliti: String,
    val tempatTanggalLahir: String,
    val nidnOrNim: String,
    val jabatanFungsional: String,
    val institusiProdi: String,
    val alamat: String,
    val nomorHp: String,
    val email: String,
    val lamaPenelitian: String,
    val biayaDiperlukan: String,
    val sumberLuarPt: String,
    val sumberPt: String,
    val namaKetuaLp2m: String,
    val nidnKetuaLp2m: String,
    val kota: String,
    val bulanTahun: String,
    val tanggalLengkap: String
)

data class LaporanAbstrakParts(
    val idHeader: String,
    val idBody: String,
    val idKeywords: String,
    val enHeader: String,
    val enBody: String,
    val enKeywords: String
)

data class LaporanKataPengantarParts(
    val bodyParagraphs: String,
    val placeDateLine: String,
    val roleLine: String,
    val authorLine: String,
    val nimLine: String
)

object LaporanPenelitianHelper {

    const val TEMPLATE_ID = "LAPORAN_PENELITIAN"
    const val DISPLAY_NAME = "Laporan Penelitian (STIS / LP2M)"
    const val SHORT_NAME = "Laporan Penelitian"
    const val DEFAULT_INSTITUTION = "SEKOLAH TINGGI ILMU SYARIAH ABU ZAIRI BONDOWOSO"
    const val DEFAULT_PRODI = "STIS Abu Zairi Bondowoso / Program Studi"
    const val DEFAULT_CITY = "Bondowoso"
    const val DEFAULT_YEAR = "2026"
    const val DEFAULT_FONT = "Times New Roman"
    const val DEFAULT_FONT_SIZE_PT = 12L
    const val DEFAULT_LINE_SPACING = 1.5
    const val MARGIN_TOP_CM = 4.0
    const val MARGIN_LEFT_CM = 3.0
    const val MARGIN_RIGHT_CM = 3.0
    const val MARGIN_BOTTOM_CM = 3.0
    const val TARGET_WORDS_MIN = 6000L

    const val GROUP_AWAL = "AWAL"
    const val GROUP_BAB_I = "BAB I PENDAHULUAN"
    const val GROUP_BAB_II = "BAB II KAJIAN PUSTAKA"
    const val GROUP_BAB_III = "BAB III METODOLOGI PENELITIAN"
    const val GROUP_BAB_IV = "BAB IV HASIL DAN PEMBAHASAN"
    const val GROUP_BAB_V = "BAB V PEMBAHASAN"
    const val GROUP_BAB_VI = "BAB VI PENUTUP"
    const val GROUP_LAMPIRAN = "LAMPIRAN"

    fun isLaporanTemplateId(id: String): Boolean =
        id.trim().equals(TEMPLATE_ID, ignoreCase = true)

    fun isLaporanPenelitian(doc: AcademicDocument): Boolean =
        doc.parsedDocType == DocumentType.SKRIPSI && isLaporanTemplateId(doc.campusTemplate)

    fun enforceDefaults(doc: AcademicDocument, fallbackEmail: String = ""): AcademicDocument {
        val resolvedEmail = doc.authorEmail.trim().ifBlank { fallbackEmail.trim() }
        return doc.copy(
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = TEMPLATE_ID,
            citationStyle = CitationStyle.APA7.name,
            fontName = DEFAULT_FONT,
            fontSizePt = DEFAULT_FONT_SIZE_PT,
            lineSpacing = DEFAULT_LINE_SPACING,
            marginTopCm = MARGIN_TOP_CM,
            marginLeftCm = MARGIN_LEFT_CM,
            marginRightCm = MARGIN_RIGHT_CM,
            marginBottomCm = MARGIN_BOTTOM_CM,
            campusName = doc.campusName.trim().ifBlank { DEFAULT_INSTITUTION },
            studyProgram = doc.studyProgram.trim().ifBlank { DEFAULT_PRODI },
            year = doc.year.trim().ifBlank { DEFAULT_YEAR },
            authorEmail = resolvedEmail,
            includeKataPengantar = true,
            targetWords = doc.targetWords.coerceAtLeast(TARGET_WORDS_MIN)
        )
    }

    fun sectionsList(): List<Triple<String, String, String>> = listOf(
        Triple(
            GROUP_AWAL,
            "Kata Pengantar",
            "Assalamu'alaikum Warahmatullahi Wabarakatuh\n\n" +
                "Penulis ucapkan hamdan wa syukron lillah atas limpahan rahmat dan bimbingan Allah SWT, " +
                "penelitian ini dapat selesai dengan baik. Semoga hasil penelitian ini bermanfaat bagi semuanya. " +
                "Sholawat dan salam semoga tetap tercurahkan kepada junjungan kita Nabi Agung Muhammad SAW " +
                "yang telah membimbing kita minadz al dzulum ila an-nur."
        ),
        Triple(
            GROUP_AWAL,
            "Abstrak & Abstract",
            "Abstrak:\n[Ringkasan penelitian dalam satu paragraf 150-250 kata memuat latar belakang masalah, tujuan penelitian, metode penelitian, hasil/temuan utama, serta kesimpulan dan rekomendasi singkat.]\n" +
                "Kata Kunci: [kata kunci 1], [kata kunci 2], [kata kunci 3], [kata kunci 4]\n\n" +
                "Abstract:\n[Write an English translation of the Indonesian abstract in one paragraph covering background, research purpose, methodology, main findings, and brief recommendations.]\n" +
                "Keywords: [keyword 1], [keyword 2], [keyword 3], [keyword 4]"
        ),
        Triple(GROUP_BAB_I, "A. Latar Belakang", ""),
        Triple(GROUP_BAB_I, "B. Rumusan Masalah", ""),
        Triple(GROUP_BAB_I, "C. Tujuan Penelitian", ""),
        Triple(GROUP_BAB_I, "D. Kajian Terdahulu", ""),
        Triple(GROUP_BAB_II, "A. Konsep Topik Utama 1", ""),
        Triple(GROUP_BAB_II, "B. Konsep Topik Utama 2", ""),
        Triple(GROUP_BAB_II, "C. Perspektif Hukum/Teori A", ""),
        Triple(GROUP_BAB_II, "D. Perspektif Hukum/Teori B", ""),
        Triple(GROUP_BAB_II, "E. Kerangka Berfikir Penelitian", ""),
        Triple(GROUP_BAB_III, "A. Pendekatan dan Jenis Penelitian", ""),
        Triple(GROUP_BAB_III, "B. Kehadiran Peneliti", ""),
        Triple(GROUP_BAB_III, "C. Jenis dan Sumber Data", ""),
        Triple(GROUP_BAB_III, "D. Teknik Pengumpulan Data", ""),
        Triple(GROUP_BAB_III, "E. Teknik Analisis Data", ""),
        Triple(GROUP_BAB_III, "F. Rencana Pembahasan", ""),
        Triple(GROUP_BAB_III, "G. Pengecekan Keabsahan Data", ""),
        Triple(GROUP_BAB_IV, "A. Dampak dan Kondisi Aktual Masalah Penelitian", ""),
        Triple(GROUP_BAB_IV, "B. Hasil Penelitian", ""),
        Triple(GROUP_BAB_V, "A. Pengertian Topik Utama", ""),
        Triple(GROUP_BAB_V, "B. Dampak Topik terhadap Objek Penelitian", ""),
        Triple(GROUP_BAB_V, "C. Perspektif Hukum/Teori A", ""),
        Triple(GROUP_BAB_V, "D. Perspektif Hukum/Teori B", ""),
        Triple(GROUP_BAB_V, "E. Problematika dan Tantangan", ""),
        Triple(GROUP_BAB_V, "F. Upaya Solusi dan Perlindungan", ""),
        Triple(GROUP_BAB_VI, "A. Kesimpulan", ""),
        Triple(GROUP_BAB_VI, "B. Saran", ""),
        Triple(GROUP_LAMPIRAN, "Lampiran 1 Dokumentasi Penelitian", "")
    )

    fun isKataPengantarSection(sec: DocumentSection): Boolean =
        sec.sectionTitle.contains("kata pengantar", ignoreCase = true)

    fun isAbstrakSection(sec: DocumentSection): Boolean =
        sec.sectionTitle.contains("abstrak", ignoreCase = true)

    fun isLampiranSection(sec: DocumentSection): Boolean =
        sec.chapterGroup.equals(GROUP_LAMPIRAN, ignoreCase = true) ||
            sec.sectionTitle.contains("lampiran", ignoreCase = true)

    fun stripLeadingDuplicateTitle(sectionTitle: String, rawContent: String): String {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) return ""
        val cleanTarget = sectionTitle.trim()
            .replace(Regex("^(?:BAB\\s+[IVXLC]+|[A-G]\\.|\\d+\\.)\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
            .lowercase()

        val lines = trimmed.lines().toMutableList()
        while (lines.isNotEmpty()) {
            val first = lines.first().trim()
            if (first.isBlank()) {
                lines.removeAt(0)
                continue
            }
            val cleanedFirst = first.removePrefix("#").removePrefix("##").removePrefix("###")
                .replace("**", "").trim()
            val normFirst = cleanedFirst.lowercase()
            val normTargetFull = sectionTitle.trim().lowercase()
            val isStandaloneChapter = Regex(
                "^(?:BAB\\s+(?:I|II|III|IV|V|VI)\\b.*|PENDAHULUAN|KAJIAN PUSTAKA|METODOLOGI PENELITIAN|HASIL DAN PEMBAHASAN|PEMBAHASAN|PENUTUP|KATA PENGANTAR|LAMPIRAN\\s*1?(?:\\s+DOKUMENTASI PENELITIAN)?)$",
                RegexOption.IGNORE_CASE
            ).matches(cleanedFirst)
            val matchesTarget = normFirst == normTargetFull ||
                (cleanTarget.length >= 4 && normFirst.removePrefix("a. ").removePrefix("b. ")
                    .removePrefix("c. ").removePrefix("d. ").removePrefix("e. ")
                    .removePrefix("f. ").removePrefix("g. ").trim() == cleanTarget)
            if (isStandaloneChapter || matchesTarget) {
                lines.removeAt(0)
            } else {
                break
            }
        }
        return lines.joinToString("\n").trim()
    }

    fun parseTimPeneliti(doc: AcademicDocument): List<TimPenelitiRow> {
        val rows = mutableListOf<TimPenelitiRow>()
        val ketuaName = doc.authorName.trim().ifBlank { "[Nama Ketua Peneliti, Gelar]" }
        val ketuaId = doc.nim.trim().ifBlank { "[Nomor]" }
        rows += TimPenelitiRow(nama = ketuaName, idNumber = ketuaId, jabatan = "Ketua")

        val extraRaw = doc.courseName.trim()
        if (extraRaw.isNotBlank()) {
            val entries = extraRaw.split(Regex("[;\n]+")).map { it.trim() }.filter { it.isNotBlank() }
            var addedMember = false
            for (entry in entries) {
                val parts = entry.split("|").map { it.trim() }
                if (parts.size >= 2) {
                    val nama = parts[0].ifBlank { "[Nama Anggota Peneliti, Gelar]" }
                    val idNum = parts[1].ifBlank { if (nama.startsWith("[")) "[Nomor]" else "-" }
                    val jab = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "Anggota"
                    if (jab.equals("Ketua", ignoreCase = true) && doc.authorName.isBlank()) {
                        rows[0] = TimPenelitiRow(nama, idNum, "Ketua")
                    } else {
                        rows += TimPenelitiRow(nama, idNum, jab)
                        addedMember = true
                    }
                } else if (!entry.contains("bulan", ignoreCase = true) &&
                    !entry.startsWith("Lama", ignoreCase = true) &&
                    !entry.startsWith("Biaya", ignoreCase = true) &&
                    !entry.startsWith("Rp", ignoreCase = true)
                ) {
                    rows += TimPenelitiRow(entry, "-", "Anggota")
                    addedMember = true
                }
            }
            if (!addedMember) {
                rows += TimPenelitiRow("[Nama Anggota Peneliti, Gelar]", "[Nomor]", "Anggota")
            }
        } else {
            rows += TimPenelitiRow("[Nama Anggota Peneliti, Gelar]", "[Nomor]", "Anggota")
        }
        return rows
    }

    fun parsePengesahanMetadata(doc: AcademicDocument): PengesahanMetadata {
        val idLocale = Locale("id", "ID")
        val now = Date()
        val fullDate = SimpleDateFormat("dd MMMM yyyy", idLocale).format(now)
        val monthYear = SimpleDateFormat("MMMM yyyy", idLocale).format(now)
        val kota = DEFAULT_CITY
        val prodiLine = when {
            doc.studyProgram.isNotBlank() && doc.campusName.isNotBlank() &&
                !doc.studyProgram.contains(doc.campusName.take(10), ignoreCase = true) ->
                "${doc.campusName} / ${doc.studyProgram}"
            doc.studyProgram.isNotBlank() -> doc.studyProgram
            else -> DEFAULT_PRODI
        }
        val lecturerRaw = doc.lecturerName.trim()
        val lp2mParts = lecturerRaw.split("|").map { it.trim() }
        val namaLp2m = lp2mParts.getOrNull(0)?.takeIf { it.isNotBlank() } ?: "[Nama Ketua LP2M, Gelar]"
        val nidnLp2m = lp2mParts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: "[Nomor]"
        val lama = Regex("Lama\\s*:\\s*([^;\\n]+)", RegexOption.IGNORE_CASE)
            .find(doc.courseName)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
            ?: "3 bulan"
        val biaya = Regex("Biaya\\s*:\\s*([^;\\n]+)", RegexOption.IGNORE_CASE)
            .find(doc.courseName)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
            ?: "Rp. [Jumlah]"

        return PengesahanMetadata(
            judulPenelitian = "\"${doc.title.trim().ifBlank { "[Tulis Judul Penelitian Anda]" }}\"",
            peneliti = doc.authorName.trim().ifBlank { "[Nama Lengkap & Gelar]" },
            tempatTanggalLahir = "[Kota, Tanggal Bulan Tahun]",
            nidnOrNim = doc.nim.trim().ifBlank { "[Nomor]" },
            jabatanFungsional = doc.faculty.trim().ifBlank { "[Jabatan / Status Mahasiswa]" },
            institusiProdi = prodiLine,
            alamat = "[Alamat Lengkap]",
            nomorHp = "[+62 xxx xxxx xxxx]",
            email = doc.authorEmail.trim().ifBlank { "[alamat@email.com]" },
            lamaPenelitian = lama,
            biayaDiperlukan = biaya,
            sumberLuarPt = "Rp. [Jumlah / -]",
            sumberPt = "Rp. [Jumlah / -]",
            namaKetuaLp2m = namaLp2m,
            nidnKetuaLp2m = nidnLp2m,
            kota = kota,
            bulanTahun = monthYear,
            tanggalLengkap = fullDate
        )
    }

    fun formatAuthorReverse(authorName: String): String {
        val clean = authorName.trim().substringBefore(",").trim()
        if (clean.isBlank()) return "[Nama Belakang, Nama Depan]"
        val parts = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (parts.size <= 1) return clean
        val last = parts.last()
        val first = parts.dropLast(1).joinToString(" ")
        return "$last, $first"
    }

    fun splitAbstrakAndAbstract(raw: String, doc: AcademicDocument): LaporanAbstrakParts {
        val defaultIdHeader = "${formatAuthorReverse(doc.authorName)}, ${doc.year.ifBlank { DEFAULT_YEAR }}, ${doc.title.ifBlank { "[Judul Penelitian]" }}"
        val defaultEnHeader = "${formatAuthorReverse(doc.authorName)}, ${doc.year.ifBlank { DEFAULT_YEAR }}, ${doc.title.ifBlank { "[Research Title in English]" }}"

        val cleaned = raw.trim()
        val enMarker = Regex("(?im)^\\s*(?:ABSTRACT)\\s*:?\\s*$")
        val enInline = Regex("(?im)^\\s*ABSTRACT\\s*:")
        val enSplitIdx = enMarker.find(cleaned)?.range?.first
            ?: enInline.find(cleaned)?.range?.first

        val idBlock = if (enSplitIdx != null) cleaned.substring(0, enSplitIdx).trim() else cleaned
        val enBlock = if (enSplitIdx != null) cleaned.substring(enSplitIdx).trim() else ""

        fun parseSingle(block: String, isEnglish: Boolean): Triple<String, String, String> {
            val kwRegex = if (isEnglish) Regex("(?im)^\\s*Keywords?\\s*:\\s*(.+)$") else Regex("(?im)^\\s*Kata\\s+Kunci\\s*:\\s*(.+)$")
            val kwMatch = kwRegex.find(block)
            val kw = kwMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val withoutKw = if (kwMatch != null) {
                (block.substring(0, kwMatch.range.first) + "\n" + block.substring(kwMatch.range.last + 1)).trim()
            } else block

            val lines = withoutKw.lines().map { it.trim() }.filter { line ->
                line.isNotBlank() &&
                    !line.equals("Abstrak", ignoreCase = true) &&
                    !line.equals("Abstrak:", ignoreCase = true) &&
                    !line.equals("Abstract", ignoreCase = true) &&
                    !line.equals("Abstract:", ignoreCase = true)
            }
            val firstLine = lines.firstOrNull().orEmpty()
            val hasYearInFirst = Regex("\\b(19|20)\\d{2}\\b").containsMatchIn(firstLine)
            val hasCitationHeader = hasYearInFirst && firstLine.length < 240 && firstLine.contains(",")
            val header = if (hasCitationHeader) firstLine else if (isEnglish) defaultEnHeader else defaultIdHeader
            val body = (if (hasCitationHeader) lines.drop(1) else lines).joinToString("\n\n").trim()
            return Triple(header, body, kw)
        }

        val (idH, idB, idK) = parseSingle(idBlock, isEnglish = false)
        val (enH, enB, enK) = parseSingle(enBlock, isEnglish = true)
        return LaporanAbstrakParts(
            idHeader = idH,
            idBody = idB.ifBlank { "[Tuliskan ringkasan penelitian dalam satu paragraf (±150–250 kata).]" },
            idKeywords = idK.ifBlank { "[kata kunci 1], [kata kunci 2], [kata kunci 3], [kata kunci 4]" },
            enHeader = enH,
            enBody = enB.ifBlank { "[Write an English translation of the Indonesian abstract in one paragraph.]" },
            enKeywords = enK.ifBlank { "[keyword 1], [keyword 2], [keyword 3], [keyword 4]" }
        )
    }

    fun splitKataPengantar(rawContent: String, doc: AcademicDocument): LaporanKataPengantarParts {
        val cleaned = rawContent.trim()
            .replace(Regex("(?im)^\\s*KATA\\s+PENGANTAR\\s*$"), "")
            .trim()
        val meta = parsePengesahanMetadata(doc)
        val lines = cleaned.lines().toMutableList()
        while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.lastIndex)
        // Strip AI signature tail if present so template signature is never duplicated
        val sigStart = lines.indexOfLast {
            it.trim().startsWith(meta.kota, ignoreCase = true) && it.trim().contains(",")
        }
        val bodyText = if (sigStart >= 0 && lines.size - sigStart <= 5) {
            lines.subList(0, sigStart).joinToString("\n").trim()
        } else {
            lines.joinToString("\n").trim()
        }
        val institusi = doc.campusName.trim().ifBlank { DEFAULT_INSTITUTION }
        val normalizedBodyText = bodyText
            .replace("[Nama Institusi]", institusi, ignoreCase = true)
            .replace("[Nama Sekolah Tinggi / Universitas]", institusi, ignoreCase = true)
            .trim()
        val finalBody = normalizedBodyText.ifBlank {
            val judul = "\"${doc.title.trim().ifBlank { "[Tulis Judul Penelitian Anda]" }}\""
            "Assalamu'alaikum Warahmatullahi Wabarakatuh\n\n" +
                "Penulis ucapkan hamdan wa syukron lillah atas limpahan rahmat dan bimbingan Allah SWT, " +
                "penelitian yang berjudul $judul dapat selesai dengan baik. Semoga hasil penelitian ini bermanfaat bagi semuanya. " +
                "Sholawat dan salam semoga tetap tercurahkan kepada junjungan kita Nabi Agung Muhammad SAW " +
                "yang telah membimbing kita minadz al dzulum ila an-nur.\n\n" +
                "Penulis menyampaikan rasa hormat serta ucapan terima kasih kepada berbagai pihak yang telah memberikan kontribusi baik secara moril maupun materiil, baik langsung maupun tidak langsung, di antaranya:\n" +
                "1. Ketua $institusi, [Nama Pimpinan & Gelar].\n" +
                "2. Pimpinan, rekan-rekan dosen, dan segenap civitas akademika $institusi.\n" +
                "3. Lembaga Penelitian dan Pengabdian kepada Masyarakat (LP2M) $institusi yang telah membantu penulis.\n\n" +
                "Semoga semua kebaikan dan keikhlasan yang telah membantu mendapat balasan dari Allah SWT. Akhir kata kami berharap semoga hasil penelitian ini bermanfaat bagi para pembaca. Amin..."
        }
        return LaporanKataPengantarParts(
            bodyParagraphs = finalBody,
            placeDateLine = "${meta.kota}, ${meta.tanggalLengkap}",
            roleLine = "Ketua Peneliti,",
            authorLine = meta.peneliti,
            nimLine = if (doc.nim.isNotBlank()) "NIDN/NIM. ${doc.nim.trim()}" else ""
        )
    }

    fun isTemplateTargetMatch(
        displayName: String,
        extractedText: String,
        libraryTemplateId: String,
        extraInstructions: String
    ): Boolean {
        if (isLaporanTemplateId(libraryTemplateId)) return true
        val lowerName = displayName.lowercase()
        if (lowerName.contains("laporan penelitian") || lowerName.contains("template laporan")) return true
        val upperText = extractedText.uppercase()
        val markers = listOf(
            "LAPORAN PENELITIAN",
            "HALAMAN PENGESAHAN",
            "TIM PENELITI",
            "STIS ABU ZAIRI",
            "LP2M",
            "KERANGKA BERFIKIR PENELITIAN",
            "BAB IV HASIL DAN PEMBAHASAN",
            "BAB VI PENUTUP",
            "LAMPIRAN 1",
            "DOKUMENTASI PENELITIAN"
        )
        val hitCount = markers.count { upperText.contains(it) }
        if (hitCount >= 2) return true
        if (lowerName.contains("laporan") && (extraInstructions.contains("laporan", ignoreCase = true) || upperText.contains("LAPORAN PENELITIAN"))) {
            return true
        }
        return false
    }

    data class RawSectionInput(
        val chapterGroup: String,
        val sectionTitle: String,
        val content: String
    )

    data class ParsedReferenceDraft(
        val authors: String = "",
        val year: String = "",
        val title: String = "",
        val journalName: String = "",
        val volume: String = "",
        val issue: String = "",
        val pages: String = "",
        val publisherCity: String = "",
        val doi: String = "",
        val rawCitation: String = ""
    )

    data class NormalizedLaporanPayload(
        val docTitle: String,
        val authorName: String,
        val authorIdNumber: String,
        val coAuthors: String,
        val lecturerName: String,
        val faculty: String,
        val studyProgram: String,
        val campusName: String,
        val year: String,
        val researchDuration: String,
        val researchCost: String,
        val sections: List<RawSectionInput>,
        val references: List<ParsedReferenceDraft>
    )

    fun cleanTitle(rawTitle: String): String {
        var t = rawTitle.trim()
        t = t.replace(Regex("^(?:LAPORAN\\s+PENELITIAN|JUDUL\\s+PENELITIAN)\\s*[:\\-]?\\s*", RegexOption.IGNORE_CASE), "").trim()
        if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("“") && t.endsWith("”"))) {
            t = t.substring(1, t.length - 1).trim()
        }
        return t
    }

    fun parseCitationLine(line: String): ParsedReferenceDraft? {
        val clean = line.trim()
            .removePrefix("-").removePrefix("•").removePrefix("*")
            .replace(Regex("^\\d+[.)]\\s*"), "")
            .trim()
        if (clean.length < 15) return null
        if (clean.startsWith("[") && clean.endsWith("]")) return null

        val doi = Regex("10\\.\\d{4,9}/[-._;()/:A-Za-z0-9]+").find(clean)?.value?.trimEnd('.', ',', ';').orEmpty()
        val yearMatch = Regex("(?:\\(|,\\s*|\\s+)((?:19|20)\\d{2}[a-z]?)(?:\\)|\\.|,|\\s+)").find(clean)
        val year = yearMatch?.groupValues?.getOrNull(1).orEmpty()

        val authors = if (yearMatch != null && yearMatch.range.first > 1) {
            clean.substring(0, yearMatch.range.first).trim().trimEnd('(', ',', '.', ' ')
        } else {
            clean.substringBefore(".").trim()
        }

        val afterYear = if (yearMatch != null && yearMatch.range.last + 1 < clean.length) {
            clean.substring(yearMatch.range.last + 1).trim().trimStart('.', ',', ')', ' ')
        } else {
            ""
        }

        val title = when {
            afterYear.startsWith("\"") && afterYear.indexOf('"', 1) > 1 ->
                afterYear.substring(1, afterYear.indexOf('"', 1)).trim()
            afterYear.contains(".") -> afterYear.substringBefore(".").trim()
            else -> afterYear.ifBlank { clean }
        }

        val rest = when {
            afterYear.startsWith("\"") && afterYear.indexOf('"', 1) > 1 ->
                afterYear.substring(afterYear.indexOf('"', 1) + 1).trim().trimStart(',', '.', ' ')
            afterYear.contains(".") -> afterYear.substringAfter(".").trim()
            else -> ""
        }
        val cleanRest = if (doi.isNotBlank()) rest.replace(Regex("https?://(?:dx\\.)?doi\\.org/\\S+|doi:\\s*\\S+", RegexOption.IGNORE_CASE), "").trim() else rest
        val journalPart = cleanRest.substringBefore(",").trim().trimEnd('.')

        return ParsedReferenceDraft(
            authors = authors.ifBlank { "Penulis Tidak Tercantum" },
            year = year.ifBlank { "2024" },
            title = title.ifBlank { clean },
            journalName = journalPart,
            doi = doi,
            rawCitation = clean
        )
    }

    fun normalizeMappedPayload(
        rawTitle: String,
        rawSections: List<RawSectionInput>,
        rawAuthorName: String = "",
        rawAuthorId: String = "",
        rawCoAuthors: String = "",
        rawLecturerName: String = "",
        rawFaculty: String = "",
        rawStudyProgram: String = "",
        rawCampusName: String = "",
        rawYear: String = "",
        rawDuration: String = "",
        rawCost: String = "",
        rawReferences: List<ParsedReferenceDraft> = emptyList(),
        articleFallbackText: String = ""
    ): NormalizedLaporanPayload {
        val cleanedTitle = cleanTitle(rawTitle).ifBlank { "Laporan Penelitian" }
        var campusName = rawCampusName.trim()
        val rawAuthorTrimmed = rawAuthorName.trim()
        val authorParenInst = Regex("\\(([^)]+)\\)").find(rawAuthorTrimmed)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        var authorName = rawAuthorTrimmed.replace(Regex("\\([^)]*\\)"), "").trim()
        if (campusName.isBlank() && authorParenInst.isNotBlank() && !authorParenInst.startsWith("[")) {
            campusName = authorParenInst
        }
        var authorId = rawAuthorId.trim()
        val coAuthorList = rawCoAuthors.split(Regex("[;\n]+")).map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
        var lecturerName = rawLecturerName.trim()
        var faculty = rawFaculty.trim()
        var studyProgram = rawStudyProgram.trim()
        var year = rawYear.trim()
        var duration = rawDuration.trim()
        var cost = rawCost.trim()
        val collectedRefs = rawReferences.toMutableList()

        fun harvestMetadataFromLines(text: String) {
            text.lines().forEach { rawLine ->
                val line = rawLine.trim().replace("**", "")
                if (line.isBlank()) return@forEach
                val ketuaMatch = Regex("(?i)^(?:Ketua\\s+Peneliti|Peneliti\\s+Utama|Penulis\\s+1|Ketua)\\s*[:\\-]\\s*(.+)$").find(line)
                if (ketuaMatch != null) {
                    val v = ketuaMatch.groupValues[1].trim()
                    val instInParens = Regex("\\(([^)]+)\\)").find(v)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                    val nameOnly = v.replace(Regex("\\([^)]*\\)"), "").trim()
                    if (authorName.isBlank() && nameOnly.isNotBlank() && !nameOnly.startsWith("[")) {
                        authorName = nameOnly
                    }
                    if (campusName.isBlank() && instInParens.isNotBlank() && !instInParens.startsWith("[")) {
                        campusName = instInParens
                    }
                }
                val anggotaMatch = Regex("(?i)^(?:Anggota\\s+Peneliti|Anggota|Penulis\\s+2|Peneliti\\s+2)\\s*[:\\-]\\s*(.+)$").find(line)
                if (anggotaMatch != null) {
                    val v = anggotaMatch.groupValues[1].trim()
                    if (v.isNotBlank() && !v.startsWith("[") && coAuthorList.none { it.contains(v.take(12), ignoreCase = true) }) {
                        coAuthorList += "$v | - | Anggota"
                    }
                }
                val nidnMatch = Regex("(?i)^(?:NIDN|NUPTK|NIM|NPM)(?:\\s*/\\s*\\w+)*\\s*[:\\-]\\s*(.+)$").find(line)
                if (nidnMatch != null && authorId.isBlank()) {
                    val v = nidnMatch.groupValues[1].trim()
                    if (v.isNotBlank() && !v.startsWith("[")) authorId = v
                }
                val instMatch = Regex("(?i)^(?:Institusi|Perguruan\\s+Tinggi|Kampus|Afiliasi)(?:\\s*/\\s*Prodi)?\\s*[:\\-]\\s*(.+)$").find(line)
                if (instMatch != null && campusName.isBlank()) {
                    val v = instMatch.groupValues[1].trim()
                    if (v.isNotBlank() && !v.startsWith("[")) campusName = v
                }
                val prodiMatch = Regex("(?i)^(?:Program\\s+Studi|Prodi)\\s*[:\\-]\\s*(.+)$").find(line)
                if (prodiMatch != null && studyProgram.isBlank()) {
                    val v = prodiMatch.groupValues[1].trim()
                    if (v.isNotBlank() && !v.startsWith("[")) studyProgram = v
                }
                val lamaMatch = Regex("(?i)^(?:Lama\\s+Penelitian)\\s*[:\\-]\\s*(.+)$").find(line)
                if (lamaMatch != null && duration.isBlank()) {
                    val v = lamaMatch.groupValues[1].trim()
                    if (v.isNotBlank() && !v.startsWith("[")) duration = v
                }
                val biayaMatch = Regex("(?i)^(?:Biaya(?:\\s+yang\\s+diperlukan)?)\\s*[:\\-]\\s*(.+)$").find(line)
                if (biayaMatch != null && cost.isBlank()) {
                    val v = biayaMatch.groupValues[1].trim()
                    if (v.isNotBlank() && !v.startsWith("[")) cost = v
                }
                if (year.isBlank() && Regex("^(20\\d{2})$").matches(line)) {
                    year = line
                }
            }
        }

        if (articleFallbackText.isNotBlank()) {
            harvestMetadataFromLines(articleFallbackText.take(2500))
        }

        val bodyCandidates = mutableListOf<RawSectionInput>()
        val abstrakChunks = mutableListOf<String>()
        var kataPengantarRaw = ""

        for (sec in rawSections) {
            val gLower = sec.chapterGroup.trim().lowercase()
            val tLower = sec.sectionTitle.trim().lowercase()
            val combined = "$gLower $tLower"

            when {
                // Rogue cover / pengesahan / tim peneliti / daftar isi sections: harvest metadata & discard
                tLower.contains("cover") || tLower.contains("sampul") ||
                    tLower.contains("pengesahan") || tLower.contains("tim peneliti") ||
                    tLower == "daftar isi" || gLower == "cover" -> {
                    harvestMetadataFromLines(sec.content)
                }
                // Rogue daftar pustaka section: extract citations & discard from body sections
                tLower.contains("daftar pustaka") || tLower == "pustaka" ||
                    tLower == "referensi" || tLower == "references" ||
                    gLower.contains("daftar pustaka") -> {
                    sec.content.lines().forEach { line ->
                        val parsed = parseCitationLine(line)
                        if (parsed != null && collectedRefs.none { it.title.equals(parsed.title, ignoreCase = true) }) {
                            collectedRefs += parsed
                        }
                    }
                }
                tLower.contains("kata pengantar") -> {
                    if (kataPengantarRaw.isBlank()) {
                        val cleanedKp = sec.content
                            .replace("[Lengkapi bagian ini sesuai data penelitian Anda]", "", ignoreCase = true)
                            .trim()
                        if (cleanedKp.length > 40) kataPengantarRaw = cleanedKp
                    }
                }
                combined.contains("abstrak") || combined.contains("abstract") -> {
                    val cleanedAbs = sec.content
                        .replace("[Lengkapi bagian ini sesuai data penelitian Anda]", "", ignoreCase = true)
                        .trim()
                    if (cleanedAbs.isNotBlank()) {
                        val hasHeader = cleanedAbs.startsWith("abstrak", ignoreCase = true) ||
                            cleanedAbs.startsWith("abstract", ignoreCase = true)
                        abstrakChunks += if (hasHeader) {
                            cleanedAbs
                        } else if (tLower.contains("abstract") && !tLower.contains("abstrak")) {
                            "Abstract:\n$cleanedAbs"
                        } else {
                            "Abstrak:\n$cleanedAbs"
                        }
                    }
                }
                else -> bodyCandidates += sec
            }
        }

        // Also scan articleFallbackText tail for Daftar Pustaka if collectedRefs is still empty
        if (collectedRefs.isEmpty() && articleFallbackText.isNotBlank()) {
            val refHeader = Regex("(?im)^\\s*(?:DAFTAR\\s+PUSTAKA|REFERENCES?|REFERENSI)\\s*$").find(articleFallbackText)
            if (refHeader != null) {
                val tail = articleFallbackText.substring(refHeader.range.last + 1)
                tail.lines().forEach { line ->
                    val parsed = parseCitationLine(line)
                    if (parsed != null && collectedRefs.none { it.title.equals(parsed.title, ignoreCase = true) }) {
                        collectedRefs += parsed
                    }
                }
            }
        }

        fun classifyGroup(sec: RawSectionInput): String {
            val g = sec.chapterGroup.trim().uppercase()
            val t = sec.sectionTitle.trim().lowercase()
            return when {
                t.contains("lampiran") || t.contains("dokumentasi penelitian") || g.contains("LAMPIRAN") -> GROUP_LAMPIRAN
                t.contains("kesimpulan") || t.contains("simpulan") || t.contains("saran") ||
                    t.contains("penutup") || g.contains("BAB VI") || g.contains("PENUTUP") -> GROUP_BAB_VI
                g == GROUP_BAB_V || g.startsWith("BAB V ") || g == "BAB V" -> {
                    if (t.contains("kesimpulan") || t.contains("saran")) GROUP_BAB_VI else GROUP_BAB_V
                }
                g == GROUP_BAB_IV || g.startsWith("BAB IV") ||
                    t.contains("hasil penelitian") || t.contains("kondisi aktual") || t.contains("temuan") -> GROUP_BAB_IV
                g == GROUP_BAB_III || g.startsWith("BAB III") ||
                    t.contains("metodologi") || t.contains("metode penelitian") ||
                    t.contains("pendekatan dan jenis") || t.contains("kehadiran peneliti") ||
                    t.contains("sumber data") || t.contains("pengumpulan data") ||
                    t.contains("analisis data") || t.contains("keabsahan data") ||
                    t.contains("rencana pembahasan") -> GROUP_BAB_III
                g == GROUP_BAB_II || g.startsWith("BAB II") ||
                    t.contains("kajian pustaka") || t.contains("tinjauan pustaka") ||
                    t.contains("landasan teori") || t.contains("kerangka berfikir") ||
                    t.contains("kerangka berpikir") || t.contains("kerangka pemikiran") ||
                    t.contains("konsep ") -> GROUP_BAB_II
                g == GROUP_BAB_I || g.startsWith("BAB I") ||
                    t.contains("pendahuluan") || t.contains("latar belakang") ||
                    t.contains("rumusan masalah") || t.contains("tujuan penelitian") ||
                    t.contains("kajian terdahulu") || t.contains("penelitian terdahulu") -> GROUP_BAB_I
                // Ambiguous "Pembahasan" outside BAB I..III goes to BAB V unless BAB IV empty
                t.contains("pembahasan") || t.contains("problematika") || t.contains("upaya solusi") || t.contains("perspektif") -> GROUP_BAB_V
                else -> GROUP_BAB_IV
            }
        }

        val grouped = linkedMapOf<String, MutableList<RawSectionInput>>(
            GROUP_BAB_I to mutableListOf(),
            GROUP_BAB_II to mutableListOf(),
            GROUP_BAB_III to mutableListOf(),
            GROUP_BAB_IV to mutableListOf(),
            GROUP_BAB_V to mutableListOf(),
            GROUP_BAB_VI to mutableListOf(),
            GROUP_LAMPIRAN to mutableListOf()
        )

        bodyCandidates.forEach { sec ->
            val targetGroup = classifyGroup(sec)
            val cleanedBody = stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
            val cleanSecTitle = sec.sectionTitle.trim()
                .replace(Regex("^(?:BAB\\s+[IVXLC]+\\s*[-:]?\\s*)", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { sec.sectionTitle.trim() }
            grouped.getValue(targetGroup).add(
                RawSectionInput(targetGroup, cleanSecTitle, cleanedBody)
            )
        }

        fun formatLetteredSubsections(group: String, list: List<RawSectionInput>, fallbackTemplates: List<Pair<String, String>>): List<RawSectionInput> {
            if (list.isEmpty()) {
                return fallbackTemplates.map { (title, defaultBody) -> RawSectionInput(group, title, defaultBody) }
            }
            val letters = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")
            return list.mapIndexed { idx, sec ->
                val bareTitle = sec.sectionTitle.trim()
                    .replace(Regex("^(?:[A-Z]\\.|\\d+(?:\\.\\d+)*)\\s*"), "")
                    .trim()
                    .ifBlank { fallbackTemplates.getOrNull(idx)?.first?.substringAfter(". ") ?: "Subbagian ${idx + 1}" }
                val prefix = letters.getOrElse(idx) { "${idx + 1}" }
                sec.copy(chapterGroup = group, sectionTitle = "$prefix. $bareTitle")
            }
        }

        val normalizedSections = mutableListOf<RawSectionInput>()

        // AWAL
        val kpContent = if (kataPengantarRaw.isNotBlank()) {
            kataPengantarRaw
        } else {
            val judulQuoted = "\"$cleanedTitle\""
            val inst = campusName.ifBlank { DEFAULT_INSTITUTION }
            "Assalamu'alaikum Warahmatullahi Wabarakatuh\n\n" +
                "Penulis ucapkan hamdan wa syukron lillah atas limpahan rahmat dan bimbingan Allah SWT, " +
                "penelitian yang berjudul $judulQuoted dapat selesai dengan baik. Semoga hasil penelitian ini bermanfaat bagi semuanya. " +
                "Sholawat dan salam semoga tetap tercurahkan kepada junjungan kita Nabi Agung Muhammad SAW " +
                "yang telah membimbing kita minadz al dzulum ila an-nur.\n\n" +
                "Penulis menyampaikan rasa hormat serta ucapan terima kasih kepada berbagai pihak yang telah memberikan kontribusi baik secara moril maupun materiil, baik langsung maupun tidak langsung, di antaranya:\n" +
                "1. Pimpinan $inst.\n" +
                "2. Rekan-rekan dosen dan segenap civitas akademika $inst.\n" +
                "3. Lembaga Penelitian dan Pengabdian kepada Masyarakat (LP2M) $inst yang telah membantu penulis.\n\n" +
                "Semoga semua kebaikan dan keikhlasan yang telah membantu mendapat balasan dari Allah SWT. Akhir kata kami berharap semoga hasil penelitian ini bermanfaat bagi para pembaca. Amin..."
        }
        normalizedSections += RawSectionInput(GROUP_AWAL, "Kata Pengantar", kpContent)

        val mergedAbstrak = abstrakChunks.joinToString("\n\n").trim()
        normalizedSections += RawSectionInput(GROUP_AWAL, "Abstrak & Abstract", mergedAbstrak)

        val canonicalDefaults = sectionsList().groupBy({ it.first }, { it.second to it.third })
        normalizedSections += formatLetteredSubsections(GROUP_BAB_I, grouped.getValue(GROUP_BAB_I), canonicalDefaults[GROUP_BAB_I].orEmpty())
        normalizedSections += formatLetteredSubsections(GROUP_BAB_II, grouped.getValue(GROUP_BAB_II), canonicalDefaults[GROUP_BAB_II].orEmpty())
        normalizedSections += formatLetteredSubsections(GROUP_BAB_III, grouped.getValue(GROUP_BAB_III), canonicalDefaults[GROUP_BAB_III].orEmpty())
        normalizedSections += formatLetteredSubsections(GROUP_BAB_IV, grouped.getValue(GROUP_BAB_IV), canonicalDefaults[GROUP_BAB_IV].orEmpty())
        normalizedSections += formatLetteredSubsections(GROUP_BAB_V, grouped.getValue(GROUP_BAB_V), canonicalDefaults[GROUP_BAB_V].orEmpty())
        normalizedSections += formatLetteredSubsections(GROUP_BAB_VI, grouped.getValue(GROUP_BAB_VI), canonicalDefaults[GROUP_BAB_VI].orEmpty())

        val lampiranItems = grouped.getValue(GROUP_LAMPIRAN)
        if (lampiranItems.isEmpty()) {
            normalizedSections += RawSectionInput(GROUP_LAMPIRAN, "Lampiran 1 Dokumentasi Penelitian", "")
        } else {
            lampiranItems.forEach { sec ->
                val cleanLampBody = if (sec.content.contains("Lengkapi bagian ini", ignoreCase = true) && sec.content.length < 80) "" else sec.content
                normalizedSections += RawSectionInput(GROUP_LAMPIRAN, sec.sectionTitle, cleanLampBody)
            }
        }

        return NormalizedLaporanPayload(
            docTitle = cleanedTitle,
            authorName = authorName,
            authorIdNumber = authorId,
            coAuthors = coAuthorList.distinctBy { it.lowercase() }.joinToString("; "),
            lecturerName = lecturerName,
            faculty = faculty,
            studyProgram = studyProgram,
            campusName = campusName.ifBlank { DEFAULT_INSTITUTION },
            year = year.ifBlank { DEFAULT_YEAR },
            researchDuration = duration,
            researchCost = cost,
            sections = normalizedSections,
            references = collectedRefs
        )
    }
}
