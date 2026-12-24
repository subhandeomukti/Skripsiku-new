package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

enum class TemplateCategory(val label: String, val shortLabel: String) {
    MAKALAH("Template Makalah", "Makalah"),
    JURNAL("Template Jurnal", "Jurnal"),
    SKRIPSI("Template Skripsi", "Skripsi"),
    LAPORAN_PENELITIAN("Template Laporan Penelitian", "Laporan"),
    PROPOSAL_PENELITIAN("Template Proposal Penelitian", "Proposal"),
    ARTIKEL_ILMIAH("Template Artikel Ilmiah", "Artikel"),
    RPS_DOSEN("Template RPS (Khusus Dosen)", "RPS Dosen"),
    LAINNYA("Template Lainnya", "Lainnya")
}

@Keep
@IgnoreExtraProperties
data class LibraryTemplateItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = TemplateCategory.MAKALAH.name,
    val description: String = "",
    val creatorOrSource: String = "Tim SkripsiKu",
    val institution: String = "Umum / Nasional",
    val updatedLabel: String = "Desember 2026",
    val popularityScore: Long = 0L,
    val docType: String = DocumentType.MAKALAH.name,
    val campusTemplate: String = "SN-Dikti",
    val marginTopCm: Double = 4.0,
    val marginLeftCm: Double = 3.0,
    val marginRightCm: Double = 3.0,
    val marginBottomCm: Double = 3.0,
    val fontName: String = "Times New Roman",
    val fontSizePt: Long = 12L,
    val lineSpacing: Double = 1.5,
    val citationStyle: String = CitationStyle.APA7.name,
    val citationMode: String = CitationMode.IN_TEXT.name,
    val journalColumns: Long = 1L,
    val sectionsSummary: String = "",
    val rulesSummary: String = "",
    val previewLines: String = "",
    val fileUrl: String = "",
    val storagePath: String = "",
    @get:PropertyName("isBuiltin") @PropertyName("isBuiltin") val isBuiltin: Boolean = false,
    @get:PropertyName("isPublished") @PropertyName("isPublished") val isPublished: Boolean = true,
    @get:PropertyName("isDosenOnly") @PropertyName("isDosenOnly") val isDosenOnly: Boolean = false,
    val submittedByUid: String = "",
    val submittedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: TemplateCategory
        get() = TemplateCategory.entries.firstOrNull { it.name == category } ?: TemplateCategory.LAINNYA

    val parsedDocType: DocumentType
        get() = DocumentType.entries.firstOrNull { it.name == docType } ?: DocumentType.MAKALAH

    val parsedCitationStyle: CitationStyle
        get() = CitationStyle.entries.firstOrNull { it.name == citationStyle } ?: CitationStyle.APA7

    val parsedCitationMode: CitationMode
        get() = CitationMode.entries.firstOrNull { it.name == citationMode } ?: CitationMode.IN_TEXT

    fun formatSummaryText(): String {
        val marginStr = "${marginTopCm.cleanNum()}-${marginLeftCm.cleanNum()}-${marginRightCm.cleanNum()}-${marginBottomCm.cleanNum()} cm"
        val colStr = if (journalColumns > 1L) " · $journalColumns kolom" else ""
        return "Margin $marginStr · $fontName ${fontSizePt}pt · Spasi ${lineSpacing.cleanNum()} · ${parsedCitationStyle.label}$colStr"
    }

    fun toPrefilledDocument(): AcademicDocument = AcademicDocument(
        docType = parsedDocType.name,
        campusTemplate = campusTemplate.ifBlank { "SN-Dikti" },
        campusName = if (institution.equals("Umum / Nasional", ignoreCase = true)) "" else institution,
        citationStyle = parsedCitationStyle.name,
        citationMode = parsedCitationMode.name,
        journalColumns = journalColumns.coerceIn(1L, 2L),
        fontName = fontName.ifBlank { "Times New Roman" },
        fontSizePt = fontSizePt.coerceIn(10L, 14L),
        lineSpacing = lineSpacing.coerceIn(1.0, 2.5),
        marginTopCm = marginTopCm.coerceIn(1.0, 6.0),
        marginLeftCm = marginLeftCm.coerceIn(1.0, 6.0),
        marginRightCm = marginRightCm.coerceIn(1.0, 6.0),
        marginBottomCm = marginBottomCm.coerceIn(1.0, 6.0),
        targetWords = DefaultTemplates.defaultTargetWords(parsedDocType),
        customTemplateName = name.take(150)
    )

    private fun Double.cleanNum(): String =
        if (this % 1.0 == 0.0) this.toInt().toString() else this.toString()
}

object BuiltinTemplateCatalog {
    val all: List<LibraryTemplateItem> = listOf(
        LibraryTemplateItem(
            id = "builtin_rps_obe_dosen",
            name = "Wajib IAZ — Perangkat Pembelajaran & RPS OBE (Khusus Dosen)",
            category = TemplateCategory.RPS_DOSEN.name,
            description = "Template Wajib Institut KH. Abu Zairi (KHUSUS DOSEN): Kontrak Perkuliahan, Analisis Pembelajaran (CPL -> CPMK), Matriks RPS 16 Minggu lengkap (bobot 100%), Daftar Referensi APA, Rubrik Penilaian CPMK (0–100), dan Rencana Tugas Mahasiswa (RTM) PjBL.",
            creatorOrSource = "LPM — Institut KH. Abu Zairi Bondowoso",
            institution = AcademicTemplateCatalogHelper.INSTITUTION_IKHAS,
            updatedLabel = "Desember 2026",
            popularityScore = 995L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Times New Roman",
            fontSizePt = 11L,
            lineSpacing = 1.15,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "1. Kontrak Perkuliahan · 2. Analisis Pembelajaran (CPL-CPMK) · 3. RPS & Matriks 16 Minggu (100%) + Referensi APA · 4. Rubrik CPMK · 5. RTM PjBL",
            rulesSummary = "Template Wajib Institut KH. Abu Zairi khusus Dosen Terverifikasi, Admin, dan Founder. Tabel matriks RPS 16 minggu, rubrik skala 0–100, dan RTM otomatis terisi siap disesuaikan.",
            previewLines = "PERANGKAT PEMBELAJARAN BERBASIS OBE — INSTITUT KH. ABU ZAIRI\n1. Kontrak Perkuliahan (CPL-1 s.d. CPL-4)\n2. Analisis Pembelajaran (CPMK 1–4, UTS, UAS)\n3. RPS & Matriks Rencana Pembelajaran 16 Minggu\n4. Rubrik Penilaian Pencapaian CPMK\n5. Rencana Tugas Mahasiswa (RTM) — PjBL",
            isBuiltin = true,
            isPublished = true,
            isDosenOnly = true
        ),
        LibraryTemplateItem(
            id = "builtin_laporan_pkm_iaz",
            name = "Wajib IAZ — Laporan Kegiatan PKM",
            category = TemplateCategory.LAPORAN_PENELITIAN.name,
            description = "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Laporan Pengabdian kepada Masyarakat (PKM): Cover PKM, Lembar Pengesahan LP2M, Placeholder SK Bantuan & Surat Keterangan Selesai Mitra, Kata Pengantar, Daftar Isi, serta BAB I–IV lengkap.",
            creatorOrSource = "LP2M — Institut KH. Abu Zairi Bondowoso",
            institution = AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ,
            updatedLabel = "Desember 2026",
            popularityScore = 965L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Cover PKM · Lembar Pengesahan · SK & Surat Keterangan Selesai · Kata Pengantar · BAB I (A–F) · BAB II Pelaksanaan (A–G) · BAB III Evaluasi · BAB IV Kesimpulan & Rekomendasi",
            rulesSummary = "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, sesuai pedoman wajib pelaporan PKM Institut KH. Abu Zairi.",
            previewLines = "LAPORAN KEGIATAN PKM — INSTITUT KH. ABU ZAIRI\nLEMBAR PENGESAHAN LP2M & SK BANTUAN\nKATA PENGANTAR & DAFTAR ISI\nBAB I PENDAHULUAN (A–F)\nBAB II PELAKSANAAN KEGIATAN (A–G)\nBAB III EVALUASI KEGIATAN\nBAB IV KESIMPULAN DAN REKOMENDASI",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_proposal_skripsi_iaz",
            name = "Wajib IAZ — Proposal Skripsi",
            category = TemplateCategory.PROPOSAL_PENELITIAN.name,
            description = "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Proposal Skripsi lengkap dengan Cover, Kop Yayasan & Surat Keterangan Layak Seminar Proposal (Pembimbing I, II & Kaprodi), BAB I Pendahuluan, BAB II Kajian Pustaka + Tabel Penelitian Terdahulu 6 kolom, BAB III Metode Penelitian, dan Daftar Pustaka.",
            creatorOrSource = "Akademik — Institut KH. Abu Zairi Bondowoso",
            institution = AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ,
            updatedLabel = "Desember 2026",
            popularityScore = 960L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Cover Proposal · Surat Keterangan Seminar Proposal · BAB I Pendahuluan · BAB II Kajian Pustaka (Tabel 6 Kolom) · BAB III Metode Penelitian · Daftar Pustaka",
            rulesSummary = "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, Surat Keterangan Pembimbing I/II & Tabel Penelitian Terdahulu siap pakai.",
            previewLines = "PROPOSAL SKRIPSI — INSTITUT KH. ABU ZAIRI\nSURAT KETERANGAN LAYAK SEMINAR PROPOSAL\nBAB I PENDAHULUAN\nBAB II KAJIAN PUSTAKA (Tabel Penelitian Terdahulu)\nBAB III METODE PENELITIAN\nDAFTAR PUSTAKA",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_proposal_penelitian_ikhas",
            name = "Wajib IAZ — Proposal Penelitian LP2M",
            category = TemplateCategory.PROPOSAL_PENELITIAN.name,
            description = "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Proposal Penelitian LP2M (bagian A s.d. M): Judul, Analisis Situasi, Landasan Teori, Identifikasi & Rumusan Masalah, Tujuan, Manfaat, Kerangka Pemecahan, Literatur Review, Informan, Metode, Evaluasi, Jadwal Bulan I–IV, Anggaran & Daftar Pustaka.",
            creatorOrSource = "LP2M — Institut KH. Abu Zairi Bondowoso",
            institution = AcademicTemplateCatalogHelper.INSTITUTION_IKHAS,
            updatedLabel = "Desember 2026",
            popularityScore = 958L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "A. Judul · B. Analisis Situasi · C–G. Teori & Masalah · H–K. Literatur, Informan, Metode & Evaluasi · L. Tabel Jadwal Bulan I–IV · M. Anggaran · Daftar Pustaka",
            rulesSummary = "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, tabel jadwal 4 bulan terstruktur otomatis sesuai pedoman wajib LP2M Institut KH. Abu Zairi.",
            previewLines = "PROPOSAL PENELITIAN — LP2M INSTITUT KH. ABU ZAIRI\nA. Judul & B. Analisis Situasi\nC–G. Landasan Teori, Rumusan, Tujuan, Manfaat\nH–K. Literatur, Informan, Metode, Evaluasi\nL. Tabel Jadwal Kerja (Bulan I–IV)\nM. Rencana Anggaran & Daftar Pustaka",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_proposal_pkm_iaz",
            name = "Wajib IAZ — Proposal Pengabdian (PKM) LP2M",
            category = TemplateCategory.PROPOSAL_PENELITIAN.name,
            description = "Template Wajib Institut KH. Abu Zairi Bondowoso untuk Proposal Pengabdian kepada Masyarakat (PKM) LP2M (bagian A s.d. P): Analisis Situasi hingga Metode, Tabel Jadwal Kerja Bulan I–IV, Tabel Rencana Anggaran 6 komponen, Tabel Tim Pelaksana, Luaran, dan Daftar Pustaka.",
            creatorOrSource = "LP2M — Institut KH. Abu Zairi Bondowoso",
            institution = AcademicTemplateCatalogHelper.INSTITUTION_STIS_IAZ,
            updatedLabel = "Desember 2026",
            popularityScore = 956L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "A–K. Analisis Situasi, Teori, Masalah, Metode & Evaluasi · L. Tabel Jadwal · M. Tabel Anggaran · N. Tabel Tim Pelaksana · O. Luaran · P. Daftar Pustaka",
            rulesSummary = "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, memuat 3 tabel baku (Jadwal, Anggaran 6 komponen, Tim Pelaksana) wajib Institut KH. Abu Zairi.",
            previewLines = "PROPOSAL PENGABDIAN (PKM) — INSTITUT KH. ABU ZAIRI\nA–K. Analisis s.d. Rancangan Evaluasi\nL. Rencana & Jadwal Kerja (Bulan I–IV)\nM. Rencana Anggaran (6 Komponen)\nN. Tim Pelaksana & Pembagian Tugas\nO. Luaran & P. Daftar Pustaka",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_laporan_penelitian",
            name = LaporanPenelitianHelper.DISPLAY_NAME,
            category = TemplateCategory.LAPORAN_PENELITIAN.name,
            description = "Template resmi Laporan Penelitian 7 bagian (STIS Abu Zairi / LP2M): Cover Tim Peneliti, Halaman Pengesahan, Kata Pengantar, Daftar Isi Romawi/Arab, Abstrak & Abstract, BAB I (termasuk Tabel 1.1 Kajian Terdahulu), BAB II (dengan Kerangka Berfikir), BAB III–VI, Daftar Pustaka APA 7, dan Lampiran Dokumentasi.",
            creatorOrSource = "LP2M STIS Abu Zairi Bondowoso",
            institution = LaporanPenelitianHelper.DEFAULT_INSTITUTION,
            updatedLabel = "Desember 2026",
            popularityScore = 955L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = LaporanPenelitianHelper.TEMPLATE_ID,
            marginTopCm = LaporanPenelitianHelper.MARGIN_TOP_CM,
            marginLeftCm = LaporanPenelitianHelper.MARGIN_LEFT_CM,
            marginRightCm = LaporanPenelitianHelper.MARGIN_RIGHT_CM,
            marginBottomCm = LaporanPenelitianHelper.MARGIN_BOTTOM_CM,
            fontName = LaporanPenelitianHelper.DEFAULT_FONT,
            fontSizePt = LaporanPenelitianHelper.DEFAULT_FONT_SIZE_PT,
            lineSpacing = LaporanPenelitianHelper.DEFAULT_LINE_SPACING,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Cover Tim Peneliti · Halaman Pengesahan · Kata Pengantar · Daftar Isi · Abstrak & Abstract · BAB I–VI (Pendahuluan, Kajian Pustaka, Metodologi, Hasil & Pembahasan, Pembahasan, Penutup) · Daftar Pustaka · Lampiran",
            rulesSummary = "Times New Roman 12 pt, spasi 1.5, margin 4-3-3-3 cm, tabel Tim Peneliti & Pengesahan otomatis, Tabel 1.1 Kajian Terdahulu, Bagan Kerangka Berfikir, sitasi APA 7.",
            previewLines = "LAPORAN PENELITIAN\n\"[TULIS JUDUL PENELITIAN ANDA DI SINI]\"\nTabel Tim Peneliti (Ketua & Anggota)\n\nHALAMAN PENGESAHAN & KATA PENGANTAR\nDAFTAR ISI (i–viii & 1–...)\nABSTRAK / ABSTRACT\nBAB I PENDAHULUAN (A–D + Tabel 1.1)\nBAB II KAJIAN PUSTAKA (A–E + Kerangka Berfikir)\nBAB III METODOLOGI PENELITIAN (A–G)\nBAB IV HASIL DAN PEMBAHASAN\nBAB V PEMBAHASAN (A–F)\nBAB VI PENUTUP (A. Kesimpulan, B. Saran)\nDAFTAR PUSTAKA & LAMPIRAN 1",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_iaz_makalah",
            name = IazMakalahHelper.DISPLAY_NAME,
            category = TemplateCategory.MAKALAH.name,
            description = "Template resmi wajib mahasiswa Institut KH. Abu Zairi Bondowoso lengkap dengan cover berlogo resmi, Kata Pengantar opsional, Daftar Isi otomatis, BAB I–III, dan Daftar Pustaka APA 7.",
            creatorOrSource = "Pedoman Institut KH. Abu Zairi",
            institution = "Institut KH. Abuzairi, Bondowoso",
            updatedLabel = "Desember 2026",
            popularityScore = 980L,
            docType = DocumentType.MAKALAH.name,
            campusTemplate = IazMakalahHelper.TEMPLATE_ID,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = IazMakalahHelper.DEFAULT_FONT,
            fontSizePt = IazMakalahHelper.DEFAULT_FONT_SIZE_PT,
            lineSpacing = IazMakalahHelper.DEFAULT_LINE_SPACING,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Cover Resmi · Kata Pengantar (Opsional) · Daftar Isi · BAB I Pendahuluan (1.1–1.4) · BAB II Pembahasan (2.1+) · BAB III Penutup (3.1–3.2) · Daftar Pustaka · Lampiran",
            rulesSummary = "Mendukung pilihan Sitasi Dalam Teks (Bodynote APA 7) maupun Catatan Kaki (Footnote). Judul subbab tidak berulang otomatis.",
            previewLines = "MAKALAH\n[JUDUL MAKALAH]\nLogo Resmi IAZ\n\nBAB I PENDAHULUAN\n1.1 Latar Belakang\n1.2 Rumusan Masalah\n1.3 Tujuan Penulisan\n1.4 Metode Penulisan\n\nBAB II PEMBAHASAN\n2.1 Subjudul Pertama\n\nBAB III PENUTUP\n3.1 Kesimpulan\n3.2 Saran",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_iaz_jurnal_bh",
            name = "Jurnal Baitul Hikmah — Institut KH. Abu Zairi",
            category = TemplateCategory.JURNAL.name,
            description = "Template artikel jurnal resmi Baitul Hikmah (Institut KH. Abu Zairi) dengan abstrak dwibahasa (EN/ID), heading kapital standar, dan sitasi APA 7.",
            creatorOrSource = "Redaksi Jurnal Baitul Hikmah",
            institution = "Institut KH. Abuzairi, Bondowoso",
            updatedLabel = "Desember 2026",
            popularityScore = 910L,
            docType = DocumentType.JURNAL.name,
            campusTemplate = BaitulHikmahJournalHelper.TEMPLATE_ID,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Book Antiqua",
            fontSizePt = 11L,
            lineSpacing = 1.15,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Judul & Afiliasi · Abstract & Abstrak · Pendahuluan · Metode Penelitian · Hasil dan Pembahasan · Kesimpulan · Daftar Pustaka",
            rulesSummary = "Book Antiqua 11 pt, spasi 1.15, margin 2.5 cm merata, daftar pustaka otomatis disaring hanya dari referensi yang dikutip.",
            previewLines = "JUDUL ARTIKEL\nPenulis, Afiliasi\nAbstract (English) & Abstrak (Indonesia)\n\nPENDAHULUAN\nMETODE PENELITIAN\nHASIL DAN PEMBAHASAN\nKESIMPULAN\nDAFTAR PUSTAKA",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_iches_proceeding",
            name = IchesJournalHelper.DISPLAY_NAME,
            category = TemplateCategory.ARTIKEL_ILMIAH.name,
            description = "Format prosiding konferensi internasional ICHES dengan struktur dwibahasa A–D (Introduction, Research Method, Results & Discussion, Conclusion).",
            creatorOrSource = "Komite Prosiding ICHES",
            institution = "ICHES Conference",
            updatedLabel = "November 2026",
            popularityScore = 760L,
            docType = DocumentType.JURNAL.name,
            campusTemplate = IchesJournalHelper.TEMPLATE_ID,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Cambria",
            fontSizePt = 12L,
            lineSpacing = 1.0,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Abstract & Abstrak · A. Pendahuluan/Introduction · B. Metode/Research Method · C. Hasil dan Pembahasan · D. Kesimpulan/Conclusion",
            rulesSummary = "Cambria 12 pt, spasi tunggal 1.0, abstrak ringkas sesuai batas prosiding ICHES.",
            previewLines = "TITLE / JUDUL ARTIKEL\nAbstract & Keywords\nA. PENDAHULUAN / INTRODUCTION\nB. METODE / RESEARCH METHOD\nC. HASIL DAN PEMBAHASAN\n  1. Hasil / Results\n  2. Pembahasan / Discussion\nD. KESIMPULAN / CONCLUSION",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_abdi_unisap",
            name = AbdiUnisapJournalHelper.DISPLAY_NAME,
            category = TemplateCategory.JURNAL.name,
            description = "Template jurnal pengabdian kepada masyarakat ABDI UNISAP lengkap dengan bagian Ucapan Terima Kasih, Pernyataan AI, Kontribusi Penulis, Pendanaan, dan Konflik Kepentingan.",
            creatorOrSource = "Redaksi ABDI UNISAP",
            institution = "UNISAP",
            updatedLabel = "November 2026",
            popularityScore = 720L,
            docType = DocumentType.JURNAL.name,
            campusTemplate = AbdiUnisapJournalHelper.TEMPLATE_ID,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Times New Roman",
            fontSizePt = 11L,
            lineSpacing = 1.15,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Abstrak · Pendahuluan · Metode Pelaksanaan · Hasil dan Pembahasan · Penutup · Ucapan Terima Kasih · Pernyataan (AI, Kontribusi, Pendanaan, Konflik)",
            rulesSummary = "Times New Roman 11 pt, spasi 1.15, wajib memuat pernyataan etika publikasi lengkap.",
            previewLines = "JUDUL PENGABDIAN\nAbstrak & Kata Kunci\nPendahuluan\nMetode Pelaksanaan\nHasil dan Pembahasan\nPenutup\nUcapan Terima Kasih\nPernyataan Penggunaan AI",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_makalah_sndikti",
            name = "Makalah Akademik Standar (SN-Dikti)",
            category = TemplateCategory.MAKALAH.name,
            description = "Template makalah umum perguruan tinggi Indonesia dengan format margin 4-3-3-3 cm, font Times New Roman 12 pt, spasi 1.5, dan struktur BAB I–III.",
            creatorOrSource = "Tim SkripsiKu (Standar SN-Dikti)",
            institution = "Umum / Nasional",
            updatedLabel = "Desember 2026",
            popularityScore = 880L,
            docType = DocumentType.MAKALAH.name,
            campusTemplate = "SN-Dikti",
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Kata Pengantar · Daftar Isi · BAB I Pendahuluan · BAB II Pembahasan · BAB III Penutup · Daftar Pustaka",
            rulesSummary = "Format umum tugas mata kuliah semua jurusan. Mendukung pilihan sitasi APA 7, IEEE, Chicago, atau Harvard.",
            previewLines = "COVER MAKALAH\nKATA PENGANTAR\nDAFTAR ISI\nBAB I PENDAHULUAN\nBAB II PEMBAHASAN\nBAB III PENUTUP\nDAFTAR PUSTAKA",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_skripsi_sndikti",
            name = "Skripsi Lengkap Standar SN-Dikti (4-3-3-3)",
            category = TemplateCategory.SKRIPSI.name,
            description = "Struktur skripsi lengkap mulai dari Abstrak, Kata Pengantar, hingga BAB V Penutup dengan format baku margin 4-3-3-3 cm.",
            creatorOrSource = "Tim SkripsiKu (Standar SN-Dikti)",
            institution = "Umum / Nasional",
            updatedLabel = "Desember 2026",
            popularityScore = 940L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = "SN-Dikti",
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Abstrak · Kata Pengantar · BAB I Pendahuluan · BAB II Tinjauan Pustaka · BAB III Metodologi · BAB IV Hasil & Pembahasan · BAB V Penutup",
            rulesSummary = "Target minimum 12.000 kata dengan kerangka teori, penelitian terdahulu, dan metodologi lengkap.",
            previewLines = "HALAMAN JUDUL SKRIPSI\nABSTRAK\nBAB I PENDAHULUAN\nBAB II TINJAUAN PUSTAKA\nBAB III METODOLOGI PENELITIAN\nBAB IV HASIL DAN PEMBAHASAN\nBAB V PENUTUP",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_skripsi_ui",
            name = "Skripsi Format Universitas Indonesia (4-4-3-3)",
            category = TemplateCategory.SKRIPSI.name,
            description = "Preset margin kiri-atas 4 cm dan kanan-bawah 3 cm dengan spasi 1.5 sesuai gaya penulisan tugas akhir UI.",
            creatorOrSource = "Referensi Pedoman Kampus",
            institution = "Universitas Indonesia",
            updatedLabel = "Oktober 2026",
            popularityScore = 690L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = "UI",
            marginTopCm = 4.0,
            marginLeftCm = 4.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Abstrak · Kata Pengantar · BAB I–V lengkap",
            rulesSummary = "Margin 4-4-3-3 cm, Times New Roman 12 pt, spasi 1.5, sitasi APA 7.",
            previewLines = "TUGAS AKHIR / SKRIPSI\nMargin: Atas 4cm, Kiri 4cm, Kanan 3cm, Bawah 3cm\nBAB I–V Lengkap",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_skripsi_ugm",
            name = "Skripsi Format UGM (Spasi Ganda 2.0)",
            category = TemplateCategory.SKRIPSI.name,
            description = "Preset penulisan skripsi dengan margin 4-4-3-3 cm dan spasi ganda 2.0 sesuai tradisi akademik Universitas Gadjah Mada.",
            creatorOrSource = "Referensi Pedoman Kampus",
            institution = "Universitas Gadjah Mada",
            updatedLabel = "Oktober 2026",
            popularityScore = 670L,
            docType = DocumentType.SKRIPSI.name,
            campusTemplate = "UGM",
            marginTopCm = 4.0,
            marginLeftCm = 4.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 2.0,
            citationStyle = CitationStyle.HARVARD.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Abstrak · Kata Pengantar · BAB I–V lengkap",
            rulesSummary = "Margin 4-4-3-3 cm, Times New Roman 12 pt, spasi 2.0, sitasi Harvard.",
            previewLines = "SKRIPSI\nFormat UGM (Spasi 2.0, Harvard)\nBAB I–V Lengkap",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_proposal_penelitian",
            name = "Proposal Penelitian (BAB I–III)",
            category = TemplateCategory.PROPOSAL_PENELITIAN.name,
            description = "Template khusus seminar proposal penelitian kuantitatif maupun kualitatif meliputi Pendahuluan, Tinjauan Pustaka, dan Metode Penelitian.",
            creatorOrSource = "Tim SkripsiKu",
            institution = "Umum / Nasional",
            updatedLabel = "Desember 2026",
            popularityScore = 820L,
            docType = DocumentType.MAKALAH.name,
            campusTemplate = "SN-Dikti",
            marginTopCm = 4.0,
            marginLeftCm = 4.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 1L,
            sectionsSummary = "Cover Proposal · Kata Pengantar · BAB I Pendahuluan · BAB II Tinjauan Pustaka · BAB III Metode Penelitian · Daftar Pustaka",
            rulesSummary = "Cocok untuk persiapan seminar proposal (sempro) sebelum pengambilan data lapangan.",
            previewLines = "PROPOSAL PENELITIAN\nBAB I PENDAHULUAN\nBAB II TINJAUAN PUSTAKA\nBAB III METODE PENELITIAN\nDAFTAR PUSTAKA",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_artikel_imrad",
            name = "Artikel Ilmiah Standar IMRaD (2 Kolom)",
            category = TemplateCategory.ARTIKEL_ILMIAH.name,
            description = "Format artikel ilmiah dua kolom berbasis struktur IMRaD (Introduction, Methods, Results, and Discussion) siap kirim ke seminar atau jurnal nasional.",
            creatorOrSource = "Tim SkripsiKu",
            institution = "Umum / Nasional",
            updatedLabel = "November 2026",
            popularityScore = 640L,
            docType = DocumentType.JURNAL.name,
            campusTemplate = "SN-Dikti",
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Times New Roman",
            fontSizePt = 11L,
            lineSpacing = 1.15,
            citationStyle = CitationStyle.IEEE.name,
            citationMode = CitationMode.IN_TEXT.name,
            journalColumns = 2L,
            sectionsSummary = "Abstrak · Pendahuluan · Metode · Hasil dan Pembahasan · Kesimpulan · Referensi IEEE",
            rulesSummary = "Tata letak 2 kolom ringkas, cocok untuk artikel teknik, sains, dan prosiding.",
            previewLines = "JUDUL ARTIKEL ILMIAH\n[2 Kolom — IMRaD]\n1. Pendahuluan\n2. Metode\n3. Hasil & Pembahasan\n4. Kesimpulan",
            isBuiltin = true,
            isPublished = true
        ),
        LibraryTemplateItem(
            id = "builtin_lainnya_resensi",
            name = "Laporan Studi Kasus / Esai Kritis",
            category = TemplateCategory.LAINNYA.name,
            description = "Format ringkas untuk laporan praktikum, tugas studi kasus, review buku, atau esai kritis perkuliahan.",
            creatorOrSource = "Tim SkripsiKu",
            institution = "Umum / Nasional",
            updatedLabel = "November 2026",
            popularityScore = 510L,
            docType = DocumentType.MAKALAH.name,
            campusTemplate = "SN-Dikti",
            marginTopCm = 3.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5,
            citationStyle = CitationStyle.APA7.name,
            citationMode = CitationMode.FOOTNOTE.name,
            journalColumns = 1L,
            sectionsSummary = "Identitas & Judul · Pendahuluan · Analisis / Pembahasan · Penutup · Referensi",
            rulesSummary = "Default menggunakan Catatan Kaki (Footnote) dengan margin rapi 3 cm merata.",
            previewLines = "LAPORAN STUDI KASUS / ESAI\n1. Pendahuluan\n2. Pembahasan & Analisis\n3. Kesimpulan & Refleksi",
            isBuiltin = true,
            isPublished = true
        )
    )
}

enum class ReportSubmissionType(val label: String) {
    USULAN_TEMPLATE("Usulkan Template Baru"),
    LAPORAN_MASALAH("Laporkan Masalah Template")
}

enum class ReportProblemType(val label: String) {
    FORMAT_TIDAK_SESUAI("Format tidak sesuai"),
    FILE_RUSAK("File rusak"),
    TIDAK_DAPAT_DIGUNAKAN("Template tidak dapat digunakan"),
    INFORMASI_SALAH("Informasi template salah"),
    TIDAK_BERLAKU("Template sudah tidak berlaku"),
    LAINNYA("Masalah lainnya")
}

enum class ReportStatus(val label: String) {
    MENUNGGU("Menunggu pemeriksaan"),
    DIPERIKSA("Sedang diperiksa"),
    DISETUJUI("Disetujui"),
    DITOLAK("Ditolak"),
    PERLU_REVISI("Perlu revisi")
}

@Keep
@IgnoreExtraProperties
data class TemplateReportItem(
    @DocumentId val id: String = "",
    val submissionType: String = ReportSubmissionType.USULAN_TEMPLATE.name,
    val targetTemplateId: String = "",
    val targetTemplateName: String = "",
    val templateName: String = "",
    val institution: String = "",
    val category: String = TemplateCategory.MAKALAH.name,
    val description: String = "",
    val reasonOrDetail: String = "",
    val problemType: String = ReportProblemType.FORMAT_TIDAK_SESUAI.name,
    val attachmentName: String = "",
    val attachmentUrl: String = "",
    val attachmentStoragePath: String = "",
    val attachmentMime: String = "",
    val screenshotName: String = "",
    val screenshotUrl: String = "",
    val screenshotStoragePath: String = "",
    val status: String = ReportStatus.MENUNGGU.name,
    val adminNote: String = "",
    val aiHint: String = "",
    val publishedTemplateId: String = "",
    val submittedByUid: String = "",
    val submittedByEmail: String = "",
    val submittedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedSubmissionType: ReportSubmissionType
        get() = ReportSubmissionType.entries.firstOrNull { it.name == submissionType } ?: ReportSubmissionType.USULAN_TEMPLATE

    val parsedCategory: TemplateCategory
        get() = TemplateCategory.entries.firstOrNull { it.name == category } ?: TemplateCategory.LAINNYA

    val parsedProblemType: ReportProblemType
        get() = ReportProblemType.entries.firstOrNull { it.name == problemType } ?: ReportProblemType.LAINNYA

    val parsedStatus: ReportStatus
        get() = ReportStatus.entries.firstOrNull { it.name == status } ?: ReportStatus.MENUNGGU
}

@Keep
@IgnoreExtraProperties
data class AiChatConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Percakapan Baru",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    val pinnedContextLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiChatSource(
    val title: String = "",
    val url: String = "",
    val snippet: String = "",
    val domain: String = ""
) {
    fun resolvedDomain(): String {
        val explicit = domain.trim().removePrefix("www.")
        if (explicit.isNotBlank()) return explicit
        if (url.isBlank()) return ""
        return runCatching {
            val host = java.net.URI(url.trim()).host.orEmpty()
            host.removePrefix("www.")
        }.getOrDefault("")
    }

    fun isClickableWebUrl(): Boolean =
        url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

    companion object {
        fun encodeList(list: List<AiChatSource>): String {
            if (list.isEmpty()) return ""
            val arr = JSONArray()
            list.take(12).forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("title", s.title.take(200))
                        put("url", s.url.take(600))
                        put("snippet", s.snippet.take(400))
                        put("domain", s.resolvedDomain().take(120))
                    }
                )
            }
            return arr.toString().take(8000)
        }

        fun decodeList(raw: String): List<AiChatSource> =
            AiChatGroundingPayload.decode(raw).sources
    }
}

data class AiGroundingSupport(
    val text: String = "",
    val sourceIndices: List<Int> = emptyList()
)

data class AiChatGroundingPayload(
    val sources: List<AiChatSource> = emptyList(),
    val webSearchQueries: List<String> = emptyList(),
    val supports: List<AiGroundingSupport> = emptyList(),
    val fallbackNotice: String = "",
    val isGrounded: Boolean = false
) {
    val hasAnyMetadata: Boolean
        get() = sources.isNotEmpty() || webSearchQueries.isNotEmpty() || fallbackNotice.isNotBlank()

    fun encode(): String {
        if (!hasAnyMetadata && supports.isEmpty() && !isGrounded) return ""
        val obj = JSONObject()
        obj.put("grounded", isGrounded)
        if (fallbackNotice.isNotBlank()) {
            obj.put("fallbackNotice", fallbackNotice.take(300))
        }
        val srcArr = JSONArray()
        sources.take(12).forEach { s ->
            srcArr.put(
                JSONObject().apply {
                    put("title", s.title.take(200))
                    put("url", s.url.take(600))
                    put("snippet", s.snippet.take(300))
                    put("domain", s.resolvedDomain().take(120))
                }
            )
        }
        obj.put("sources", srcArr)
        if (webSearchQueries.isNotEmpty()) {
            val qArr = JSONArray()
            webSearchQueries.distinct().take(6).forEach { qArr.put(it.take(160)) }
            obj.put("queries", qArr)
        }
        if (supports.isNotEmpty()) {
            val supArr = JSONArray()
            supports.take(16).forEach { sup ->
                if (sup.text.isNotBlank() && sup.sourceIndices.isNotEmpty()) {
                    val idxArr = JSONArray()
                    sup.sourceIndices.distinct().take(5).forEach { idxArr.put(it) }
                    supArr.put(
                        JSONObject().apply {
                            put("text", sup.text.take(220))
                            put("indices", idxArr)
                        }
                    )
                }
            }
            obj.put("supports", supArr)
        }
        val serialized = obj.toString()
        return if (serialized.length <= 8900) serialized else {
            // Trim supports first if payload approaches Firestore field limit
            obj.remove("supports")
            obj.toString().take(8900)
        }
    }

    companion object {
        fun decode(raw: String): AiChatGroundingPayload {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return AiChatGroundingPayload()
            return runCatching {
                if (trimmed.startsWith("[")) {
                    AiChatGroundingPayload(sources = parseSourceArray(JSONArray(trimmed)))
                } else {
                    val obj = JSONObject(trimmed)
                    val sources = obj.optJSONArray("sources")?.let { parseSourceArray(it) }.orEmpty()
                    val queries = obj.optJSONArray("queries")?.let { arr ->
                        buildList {
                            for (i in 0 until arr.length()) {
                                val q = arr.optString(i).trim()
                                if (q.isNotBlank()) add(q)
                            }
                        }
                    }.orEmpty()
                    val supports = obj.optJSONArray("supports")?.let { arr ->
                        buildList {
                            for (i in 0 until arr.length()) {
                                val item = arr.optJSONObject(i) ?: continue
                                val txt = item.optString("text").trim()
                                val idxArr = item.optJSONArray("indices")
                                val idxs = buildList {
                                    if (idxArr != null) {
                                        for (j in 0 until idxArr.length()) {
                                            val idx = idxArr.optInt(j, -1)
                                            if (idx >= 0) add(idx)
                                        }
                                    }
                                }
                                if (txt.isNotBlank() && idxs.isNotEmpty()) {
                                    add(AiGroundingSupport(text = txt, sourceIndices = idxs))
                                }
                            }
                        }
                    }.orEmpty()
                    AiChatGroundingPayload(
                        sources = sources,
                        webSearchQueries = queries,
                        supports = supports,
                        fallbackNotice = obj.optString("fallbackNotice").trim(),
                        isGrounded = obj.optBoolean("grounded", sources.isNotEmpty())
                    )
                }
            }.getOrDefault(AiChatGroundingPayload())
        }

        private fun parseSourceArray(arr: JSONArray): List<AiChatSource> = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url").trim()
                val title = obj.optString("title").trim()
                val domain = obj.optString("domain").trim()
                if (url.isNotBlank() || title.isNotBlank()) {
                    add(
                        AiChatSource(
                            title = title.ifBlank { domain.ifBlank { url } },
                            url = url,
                            snippet = obj.optString("snippet").trim(),
                            domain = domain
                        )
                    )
                }
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class AiChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val text: String = "",
    val attachmentSummary: String = "",
    val sourcesJson: String = "",
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedGrounding: AiChatGroundingPayload
        get() = AiChatGroundingPayload.decode(sourcesJson)

    val parsedSources: List<AiChatSource>
        get() = parsedGrounding.sources
}

data class PendingAiAttachment(
    val id: String = java.util.UUID.randomUUID().toString(),
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean,
    val extractedText: String = "",
    val bytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PendingAiAttachment) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}
