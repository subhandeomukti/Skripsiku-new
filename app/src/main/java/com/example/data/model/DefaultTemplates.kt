package com.example.data.model

data class CampusPreset(
    val id: String,
    val name: String,
    val marginTopCm: Double,
    val marginLeftCm: Double,
    val marginRightCm: Double,
    val marginBottomCm: Double,
    val fontName: String,
    val fontSizePt: Long,
    val lineSpacing: Double,
    val isDosenOnly: Boolean = false
)

data class SectionTemplate(
    val chapterGroup: String,
    val sectionTitle: String,
    val initialContent: String = ""
)

object DefaultTemplates {
    val campusPresets: List<CampusPreset> = listOf(
        CampusPreset(
            id = BaitulHikmahJournalHelper.TEMPLATE_ID,
            name = "Jurnal Baitul Hikmah — Institut KH Abu Zairi",
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Book Antiqua",
            fontSizePt = 11L,
            lineSpacing = 1.15
        ),
        CampusPreset(
            id = IchesJournalHelper.TEMPLATE_ID,
            name = IchesJournalHelper.DISPLAY_NAME,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Cambria",
            fontSizePt = 12L,
            lineSpacing = 1.0
        ),
        CampusPreset(
            id = AbdiUnisapJournalHelper.TEMPLATE_ID,
            name = AbdiUnisapJournalHelper.DISPLAY_NAME,
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Times New Roman",
            fontSizePt = 11L,
            lineSpacing = 1.15
        ),
        CampusPreset(
            id = IazMakalahHelper.TEMPLATE_ID,
            name = IazMakalahHelper.DISPLAY_NAME,
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = IazMakalahHelper.DEFAULT_FONT,
            fontSizePt = IazMakalahHelper.DEFAULT_FONT_SIZE_PT,
            lineSpacing = IazMakalahHelper.DEFAULT_LINE_SPACING
        ),
        CampusPreset(
            id = LaporanPenelitianHelper.TEMPLATE_ID,
            name = LaporanPenelitianHelper.DISPLAY_NAME,
            marginTopCm = LaporanPenelitianHelper.MARGIN_TOP_CM,
            marginLeftCm = LaporanPenelitianHelper.MARGIN_LEFT_CM,
            marginRightCm = LaporanPenelitianHelper.MARGIN_RIGHT_CM,
            marginBottomCm = LaporanPenelitianHelper.MARGIN_BOTTOM_CM,
            fontName = LaporanPenelitianHelper.DEFAULT_FONT,
            fontSizePt = LaporanPenelitianHelper.DEFAULT_FONT_SIZE_PT,
            lineSpacing = LaporanPenelitianHelper.DEFAULT_LINE_SPACING
        ),
        CampusPreset(
            id = AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID,
            name = AcademicTemplateCatalogHelper.displayNameFor(AcademicTemplateCatalogHelper.LAPORAN_PKM_TEMPLATE_ID),
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5
        ),
        CampusPreset(
            id = AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID,
            name = AcademicTemplateCatalogHelper.displayNameFor(AcademicTemplateCatalogHelper.PROPOSAL_PENELITIAN_TEMPLATE_ID),
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5
        ),
        CampusPreset(
            id = AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID,
            name = AcademicTemplateCatalogHelper.displayNameFor(AcademicTemplateCatalogHelper.PROPOSAL_PKM_TEMPLATE_ID),
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5
        ),
        CampusPreset(
            id = AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID,
            name = AcademicTemplateCatalogHelper.displayNameFor(AcademicTemplateCatalogHelper.PROPOSAL_SKRIPSI_TEMPLATE_ID),
            marginTopCm = 4.0,
            marginLeftCm = 3.0,
            marginRightCm = 3.0,
            marginBottomCm = 3.0,
            fontName = "Times New Roman",
            fontSizePt = 12L,
            lineSpacing = 1.5
        ),
        CampusPreset(
            id = AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID,
            name = AcademicTemplateCatalogHelper.displayNameFor(AcademicTemplateCatalogHelper.RPS_OBE_DOSEN_TEMPLATE_ID),
            marginTopCm = 2.5,
            marginLeftCm = 2.5,
            marginRightCm = 2.5,
            marginBottomCm = 2.5,
            fontName = "Times New Roman",
            fontSizePt = 11L,
            lineSpacing = 1.15,
            isDosenOnly = true
        ),
        CampusPreset("SN-Dikti", "SN-Dikti (4-3-3-3)", 4.0, 3.0, 3.0, 3.0, "Times New Roman", 12L, 1.5),
        CampusPreset("UI", "Universitas Indonesia", 4.0, 4.0, 3.0, 3.0, "Times New Roman", 12L, 1.5),
        CampusPreset("UGM", "Universitas Gadjah Mada", 4.0, 4.0, 3.0, 3.0, "Times New Roman", 12L, 2.0),
        CampusPreset("ITB", "Institut Teknologi Bandung", 4.0, 4.0, 3.0, 3.0, "Times New Roman", 12L, 1.5),
        CampusPreset("UB", "Universitas Brawijaya", 4.0, 4.0, 3.0, 3.0, "Times New Roman", 12L, 1.5),
        CampusPreset("IPB", "IPB University", 3.0, 4.0, 3.0, 3.0, "Times New Roman", 12L, 1.5)
    )

    fun sectionsFor(docType: DocumentType): List<SectionTemplate> = when (docType) {
        DocumentType.MAKALAH -> listOf(
            SectionTemplate("AWAL", "Kata Pengantar"),
            SectionTemplate("BAB I PENDAHULUAN", "1.1 Latar Belakang"),
            SectionTemplate("BAB I PENDAHULUAN", "1.2 Rumusan Masalah"),
            SectionTemplate("BAB I PENDAHULUAN", "1.3 Tujuan Penulisan"),
            SectionTemplate("BAB I PENDAHULUAN", "1.4 Metode Penulisan"),
            SectionTemplate("BAB II PEMBAHASAN", "2.1 Pembahasan"),
            SectionTemplate("BAB III PENUTUP", "3.1 Kesimpulan"),
            SectionTemplate("BAB III PENUTUP", "3.2 Saran")
        )
        // Struktur wajib Jurnal Baitul Hikmah — Institut KH Abu Zairi (Bondowoso)
        DocumentType.JURNAL -> listOf(
            SectionTemplate("ABSTRAK", "Abstract & Abstrak"),
            SectionTemplate("PENDAHULUAN", "Pendahuluan"),
            SectionTemplate("METODE PENELITIAN", "Metode Penelitian"),
            SectionTemplate("HASIL DAN PEMBAHASAN", "Hasil dan Pembahasan"),
            SectionTemplate("KESIMPULAN", "Kesimpulan")
        )
        DocumentType.SKRIPSI -> listOf(
            SectionTemplate("AWAL", "Abstrak"),
            SectionTemplate("AWAL", "Kata Pengantar"),
            SectionTemplate("BAB I PENDAHULUAN", "1.1 Latar Belakang"),
            SectionTemplate("BAB I PENDAHULUAN", "1.2 Rumusan Masalah"),
            SectionTemplate("BAB I PENDAHULUAN", "1.3 Tujuan Penelitian"),
            SectionTemplate("BAB I PENDAHULUAN", "1.4 Manfaat Penelitian"),
            SectionTemplate("BAB II TINJAUAN PUSTAKA", "2.1 Landasan Teori"),
            SectionTemplate("BAB II TINJAUAN PUSTAKA", "2.2 Penelitian Terdahulu"),
            SectionTemplate("BAB II TINJAUAN PUSTAKA", "2.3 Kerangka Pemikiran"),
            SectionTemplate("BAB III METODOLOGI PENELITIAN", "3.1 Jenis dan Pendekatan Penelitian"),
            SectionTemplate("BAB III METODOLOGI PENELITIAN", "3.2 Metode Pengumpulan Data"),
            SectionTemplate("BAB III METODOLOGI PENELITIAN", "3.3 Teknik Analisis Data"),
            SectionTemplate("BAB IV HASIL DAN PEMBAHASAN", "4.1 Hasil Penelitian"),
            SectionTemplate("BAB IV HASIL DAN PEMBAHASAN", "4.2 Pembahasan"),
            SectionTemplate("BAB V PENUTUP", "5.1 Kesimpulan"),
            SectionTemplate("BAB V PENUTUP", "5.2 Saran")
        )
    }

    // Struktur resmi template prosiding ICHES (A, B, C [1 & 2], D)
    fun ichesJournalSections(): List<SectionTemplate> = listOf(
        SectionTemplate("ABSTRAK", "Abstract & Abstrak"),
        SectionTemplate("A. PENDAHULUAN/ INTRODUCTION", "A. Pendahuluan/ Introduction"),
        SectionTemplate("B. METODE/ RESEARCH METHOD", "B. Metode/ Research Method"),
        SectionTemplate("C. HASIL DAN PEMBAHASAN/ RESULTS AND DISCUSSION", "1. Hasil/ Results"),
        SectionTemplate("C. HASIL DAN PEMBAHASAN/ RESULTS AND DISCUSSION", "2. Pembahasan/ Discussion"),
        SectionTemplate("D. KESIMPULAN/ CONCLUSION", "D. Kesimpulan/ Conclusion")
    )

    // Struktur resmi template ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat
    fun abdiUnisapJournalSections(): List<SectionTemplate> = listOf(
        SectionTemplate("ABSTRAK", "Abstrak"),
        SectionTemplate("PENDAHULUAN", "Pendahuluan"),
        SectionTemplate("METODE PELAKSANAAN", "Metode Pelaksanaan"),
        SectionTemplate("HASIL DAN PEMBAHASAN", "Hasil dan Pembahasan"),
        SectionTemplate("PENUTUP", "Penutup"),
        SectionTemplate("UCAPAN TERIMA KASIH", "Ucapan Terima Kasih"),
        SectionTemplate("PERNYATAAN", "Pernyataan Penggunaan AI"),
        SectionTemplate("PERNYATAAN", "Kontribusi Penulis"),
        SectionTemplate("PERNYATAAN", "Pendanaan"),
        SectionTemplate("PERNYATAAN", "Konflik Kepentingan")
    )

    // Struktur wajib Makalah Institut KH. Abu Zairi (Bondowoso) — sesuai PDF resmi 8 halaman
    fun iazMakalahSections(): List<SectionTemplate> = listOf(
        SectionTemplate("AWAL", "Kata Pengantar"),
        SectionTemplate(IazMakalahHelper.BAB_I_GROUP, "1.1 Latar Belakang"),
        SectionTemplate(IazMakalahHelper.BAB_I_GROUP, "1.2 Rumusan Masalah"),
        SectionTemplate(IazMakalahHelper.BAB_I_GROUP, "1.3 Tujuan Penulisan"),
        SectionTemplate(IazMakalahHelper.BAB_I_GROUP, "1.4 Metode Penulisan"),
        SectionTemplate(IazMakalahHelper.BAB_II_GROUP, "2.1 Pembahasan Pertama"),
        SectionTemplate(IazMakalahHelper.BAB_II_GROUP, "2.2 Pembahasan Kedua"),
        SectionTemplate(IazMakalahHelper.BAB_II_GROUP, "2.3 Pembahasan Ketiga"),
        SectionTemplate(IazMakalahHelper.BAB_III_GROUP, "3.1 Kesimpulan"),
        SectionTemplate(IazMakalahHelper.BAB_III_GROUP, "3.2 Saran"),
        SectionTemplate(IazMakalahHelper.LAMPIRAN_GROUP, "Lampiran")
    )

    fun laporanPenelitianSections(): List<SectionTemplate> =
        LaporanPenelitianHelper.sectionsList().map { SectionTemplate(it.first, it.second) }

    fun sectionsForDocument(
        docType: DocumentType,
        campusTemplate: String,
        includeKataPengantar: Boolean = true
    ): List<SectionTemplate> {
        val base = when {
            AcademicTemplateCatalogHelper.isInstitutionalCatalogId(campusTemplate) ->
                AcademicTemplateCatalogHelper.sectionsList(campusTemplate)
            docType == DocumentType.MAKALAH && IazMakalahHelper.isIazMakalahTemplateId(campusTemplate) ->
                iazMakalahSections()
            docType == DocumentType.SKRIPSI && LaporanPenelitianHelper.isLaporanTemplateId(campusTemplate) ->
                laporanPenelitianSections()
            docType == DocumentType.JURNAL && AbdiUnisapJournalHelper.isAbdiUnisapTemplateId(campusTemplate) ->
                abdiUnisapJournalSections()
            docType == DocumentType.JURNAL && IchesJournalHelper.isIchesTemplateId(campusTemplate) ->
                ichesJournalSections()
            else -> sectionsFor(docType)
        }
        return if (includeKataPengantar) {
            base
        } else {
            base.filterNot { it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) }
        }
    }

    fun defaultTargetWords(docType: DocumentType): Long = when (docType) {
        DocumentType.MAKALAH -> 2500L
        DocumentType.JURNAL -> BaitulHikmahJournalHelper.TARGET_WORDS_MIN
        DocumentType.SKRIPSI -> 12000L
    }
}
