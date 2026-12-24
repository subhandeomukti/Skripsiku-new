package com.example.data.model

/**
 * Katalog terpusat untuk 5 template resmi institusi (Laporan PKM STIS Abu Zairi,
 * Proposal Penelitian LP2M IKHAS, Proposal PKM LP2M STIS, Proposal Skripsi STIS Abu Zairi,
 * dan Perangkat Pembelajaran OBE / RPS khusus Dosen).
 */
object AcademicTemplateCatalogHelper {
    const val LAPORAN_PKM_TEMPLATE_ID = "LAPORAN_PKM_IAZ"
    const val PROPOSAL_PENELITIAN_TEMPLATE_ID = "PROPOSAL_PENELITIAN_IKHAS"
    const val PROPOSAL_PKM_TEMPLATE_ID = "PROPOSAL_PKM_IAZ"
    const val PROPOSAL_SKRIPSI_TEMPLATE_ID = "PROPOSAL_SKRIPSI_IAZ"
    const val RPS_OBE_DOSEN_TEMPLATE_ID = "RPS_OBE_DOSEN"

    const val INSTITUTION_STIS_IAZ = "Institut KH. Abu Zairi, Bondowoso"
    const val INSTITUTION_IKHAS = "Institut KH. Abu Zairi, Bondowoso"
    const val INSTITUTION_LP2M_IKHAS = "LP2M — Institut KH. Abu Zairi, Bondowoso"
    const val INSTITUTION_LP2M_STIS = "LP2M — Institut KH. Abu Zairi, Bondowoso"
    const val INSTITUTION_LPM_IKHAS = "LPM — Institut KH. Abu Zairi, Bondowoso"

    val ALL_TEMPLATE_IDS = setOf(
        LAPORAN_PKM_TEMPLATE_ID,
        PROPOSAL_PENELITIAN_TEMPLATE_ID,
        PROPOSAL_PKM_TEMPLATE_ID,
        PROPOSAL_SKRIPSI_TEMPLATE_ID,
        RPS_OBE_DOSEN_TEMPLATE_ID
    )

    fun isInstitutionalCatalogId(id: String): Boolean = id.trim() in ALL_TEMPLATE_IDS

    fun isRpsObeTemplateId(id: String): Boolean =
        id.trim().equals(RPS_OBE_DOSEN_TEMPLATE_ID, ignoreCase = true)

    fun isDosenOnlyTemplateId(id: String): Boolean = isRpsObeTemplateId(id)

    fun isIazBranded(doc: AcademicDocument): Boolean {
        if (isInstitutionalCatalogId(doc.campusTemplate)) return true
        val tpl = doc.campusTemplate
        if (tpl.contains("IAZ", ignoreCase = true) ||
            tpl.contains("IKHAS", ignoreCase = true) ||
            tpl.contains("ABU_ZAIRI", ignoreCase = true)
        ) return true
        val campus = doc.campusName
        return campus.contains("Abu Zairi", ignoreCase = true) ||
            campus.contains("IAZ", ignoreCase = true) ||
            campus.contains("IKHAS", ignoreCase = true)
    }

    fun displayNameFor(id: String): String = when (id.trim()) {
        LAPORAN_PKM_TEMPLATE_ID -> "Wajib IAZ — Laporan Kegiatan PKM"
        PROPOSAL_PENELITIAN_TEMPLATE_ID -> "Wajib IAZ — Proposal Penelitian LP2M"
        PROPOSAL_PKM_TEMPLATE_ID -> "Wajib IAZ — Proposal PKM LP2M"
        PROPOSAL_SKRIPSI_TEMPLATE_ID -> "Wajib IAZ — Proposal Skripsi"
        RPS_OBE_DOSEN_TEMPLATE_ID -> "Wajib IAZ — Perangkat Pembelajaran & RPS OBE (Khusus Dosen)"
        else -> ""
    }

    fun customCoverHeading(doc: AcademicDocument): String? = when (doc.campusTemplate.trim()) {
        LAPORAN_PKM_TEMPLATE_ID -> "LAPORAN KEGIATAN PENGABDIAN KEPADA MASYARAKAT (PKM)"
        PROPOSAL_PENELITIAN_TEMPLATE_ID -> "PROPOSAL PENELITIAN"
        PROPOSAL_PKM_TEMPLATE_ID -> "PROPOSAL PENGABDIAN KEPADA MASYARAKAT"
        PROPOSAL_SKRIPSI_TEMPLATE_ID -> "PROPOSAL SKRIPSI"
        RPS_OBE_DOSEN_TEMPLATE_ID -> "PERANGKAT PEMBELAJARAN BERBASIS OBE"
        else -> null
    }

    fun enforceDefaults(
        templateId: String,
        doc: AcademicDocument,
        fallbackEmail: String = ""
    ): AcademicDocument {
        val id = templateId.trim()
        val email = doc.authorEmail.ifBlank { fallbackEmail }
        return when (id) {
            LAPORAN_PKM_TEMPLATE_ID -> doc.copy(
                docType = DocumentType.SKRIPSI.name,
                campusTemplate = LAPORAN_PKM_TEMPLATE_ID,
                campusName = doc.campusName.ifBlank { INSTITUTION_STIS_IAZ },
                studyProgram = doc.studyProgram.ifBlank { "Program Studi [Nama Prodi]" },
                authorEmail = email,
                citationStyle = CitationStyle.APA7.name,
                citationMode = CitationMode.IN_TEXT.name,
                journalColumns = 1L,
                fontName = "Times New Roman",
                fontSizePt = 12L,
                lineSpacing = 1.5,
                marginTopCm = 4.0,
                marginLeftCm = 3.0,
                marginRightCm = 3.0,
                marginBottomCm = 3.0,
                includeKataPengantar = true,
                logoPosition = LogoPosition.BELOW_TITLE.name,
                logoSizeCm = if (doc.logoSizeCm < 2.0) 3.4 else doc.logoSizeCm,
                targetWords = if (doc.targetWords <= 0L) 6000L else doc.targetWords
            )
            PROPOSAL_PENELITIAN_TEMPLATE_ID -> doc.copy(
                docType = DocumentType.SKRIPSI.name,
                campusTemplate = PROPOSAL_PENELITIAN_TEMPLATE_ID,
                campusName = doc.campusName.ifBlank { INSTITUTION_LP2M_IKHAS },
                authorEmail = email,
                citationStyle = CitationStyle.APA7.name,
                citationMode = CitationMode.IN_TEXT.name,
                journalColumns = 1L,
                fontName = "Times New Roman",
                fontSizePt = 12L,
                lineSpacing = 1.5,
                marginTopCm = 4.0,
                marginLeftCm = 3.0,
                marginRightCm = 3.0,
                marginBottomCm = 3.0,
                includeKataPengantar = false,
                logoPosition = LogoPosition.BELOW_TITLE.name,
                logoSizeCm = if (doc.logoSizeCm < 2.0) 3.4 else doc.logoSizeCm,
                targetWords = if (doc.targetWords <= 0L) 4500L else doc.targetWords
            )
            PROPOSAL_PKM_TEMPLATE_ID -> doc.copy(
                docType = DocumentType.SKRIPSI.name,
                campusTemplate = PROPOSAL_PKM_TEMPLATE_ID,
                campusName = doc.campusName.ifBlank { INSTITUTION_LP2M_STIS },
                authorEmail = email,
                citationStyle = CitationStyle.APA7.name,
                citationMode = CitationMode.IN_TEXT.name,
                journalColumns = 1L,
                fontName = "Times New Roman",
                fontSizePt = 12L,
                lineSpacing = 1.5,
                marginTopCm = 4.0,
                marginLeftCm = 3.0,
                marginRightCm = 3.0,
                marginBottomCm = 3.0,
                includeKataPengantar = false,
                logoPosition = LogoPosition.BELOW_TITLE.name,
                logoSizeCm = if (doc.logoSizeCm < 2.0) 3.4 else doc.logoSizeCm,
                targetWords = if (doc.targetWords <= 0L) 4000L else doc.targetWords
            )
            PROPOSAL_SKRIPSI_TEMPLATE_ID -> doc.copy(
                docType = DocumentType.SKRIPSI.name,
                campusTemplate = PROPOSAL_SKRIPSI_TEMPLATE_ID,
                campusName = doc.campusName.ifBlank { INSTITUTION_STIS_IAZ },
                studyProgram = doc.studyProgram.ifBlank { "Program Studi [Nama Prodi]" },
                authorEmail = email,
                citationStyle = CitationStyle.APA7.name,
                citationMode = CitationMode.IN_TEXT.name,
                journalColumns = 1L,
                fontName = "Times New Roman",
                fontSizePt = 12L,
                lineSpacing = 1.5,
                marginTopCm = 4.0,
                marginLeftCm = 3.0,
                marginRightCm = 3.0,
                marginBottomCm = 3.0,
                includeKataPengantar = false,
                logoPosition = LogoPosition.BELOW_TITLE.name,
                logoSizeCm = if (doc.logoSizeCm < 2.0) 3.4 else doc.logoSizeCm,
                targetWords = if (doc.targetWords <= 0L) 5500L else doc.targetWords
            )
            RPS_OBE_DOSEN_TEMPLATE_ID -> doc.copy(
                docType = DocumentType.SKRIPSI.name,
                campusTemplate = RPS_OBE_DOSEN_TEMPLATE_ID,
                title = doc.title.ifBlank { "Perangkat Pembelajaran OBE — Ekonomi Kepesantrenan" },
                subtitle = doc.subtitle.ifBlank { "Kontrak Perkuliahan, Analisis Pembelajaran, RPS 16 Minggu, Rubrik CPMK & RTM (PjBL)" },
                courseName = doc.courseName.ifBlank { "Ekonomi Kepesantrenan" },
                campusName = doc.campusName.ifBlank { INSTITUTION_IKHAS },
                faculty = doc.faculty.ifBlank { "Fakultas Ekonomi dan Bisnis Islam" },
                studyProgram = doc.studyProgram.ifBlank { "Program Studi Ekonomi Syariah (S1)" },
                lecturerName = doc.lecturerName.ifBlank { doc.authorName },
                authorEmail = email,
                citationStyle = CitationStyle.APA7.name,
                citationMode = CitationMode.IN_TEXT.name,
                journalColumns = 1L,
                fontName = "Times New Roman",
                fontSizePt = 11L,
                lineSpacing = 1.15,
                marginTopCm = 2.5,
                marginLeftCm = 2.5,
                marginRightCm = 2.5,
                marginBottomCm = 2.5,
                includeKataPengantar = false,
                logoPosition = LogoPosition.BELOW_TITLE.name,
                logoSizeCm = if (doc.logoSizeCm < 2.0) 3.2 else doc.logoSizeCm,
                targetWords = if (doc.targetWords <= 0L) 5000L else doc.targetWords
            )
            else -> doc
        }
    }

    fun sectionsList(templateId: String): List<SectionTemplate> = when (templateId.trim()) {
        LAPORAN_PKM_TEMPLATE_ID -> laporanPkmSections()
        PROPOSAL_PENELITIAN_TEMPLATE_ID -> proposalPenelitianIkhasSections()
        PROPOSAL_PKM_TEMPLATE_ID -> proposalPkmIazSections()
        PROPOSAL_SKRIPSI_TEMPLATE_ID -> proposalSkripsiIazSections()
        RPS_OBE_DOSEN_TEMPLATE_ID -> rpsObeDosenSections()
        else -> emptyList()
    }

    private fun laporanPkmSections(): List<SectionTemplate> = listOf(
        SectionTemplate(
            "AWAL",
            "Lembar Pengesahan",
            """
1. Judul : [Tulis Judul Kegiatan PKM]
2. Tim Pelaksana
Ketua
- Nama Lengkap : [Nama Lengkap & Gelar]
- Tempat, Tanggal Lahir : [Kota, Tanggal Bulan Tahun]
- NIDN : [Nomor]
- Jabatan Fungsional : [Jabatan]
- Institusi / Prodi : [Institut KH. Abu Zairi / Prodi]
- Alamat : [Alamat Lengkap]
- No. HP / Email : [No. HP] / [Email]

Anggota
- Nama Lengkap / NIDN : [Nama Lengkap & Gelar] / [NIDN]
- Institusi / Prodi : [Nama Institusi / Prodi]

3. Lokasi PKM : [Desa, Kec., Kab.]
4. Kerjasama Instansi Lain : [Nama Mitra / -]
5. Lama Kegiatan : [Misal: 1 Bulan]
6. Biaya yang diperlukan : Rp [Jumlah]
7. Sumber dari Luar PT : Rp [Jumlah / -]
8. Sumber dari PT : Rp [Jumlah]

| Pihak Mengetahui | Pihak Pelaksana |
|---|---|
| Mengetahui, Ketua LP2M | [Kota], [Tanggal Bulan Tahun] / Tim Pelaksana |
| [Nama Ketua LP2M, Gelar] (NIDN. [Nomor]) | [Nama Ketua Tim, Gelar] (NIDN. [Nomor]) |
            """.trimIndent()
        ),
        SectionTemplate(
            "AWAL",
            "SK Penetapan & Surat Keterangan Selesai PKM",
            """
KEPUTUSAN KETUA TENTANG PENETAPAN PENERIMA BANTUAN PKM
[Lampirkan Salinan SK Penetapan Penerima Bantuan PKM & Daftar Penerima dari LP2M]

SURAT KETERANGAN SELESAI PKM
[Lampirkan Surat Keterangan Selesai Melaksanakan PKM dari Mitra / Lokasi Kegiatan]
            """.trimIndent()
        ),
        SectionTemplate(
            "AWAL",
            "Kata Pengantar",
            """
Puji syukur kehadirat Allah Swt. atas segala rahmat, taufik, dan hidayah-Nya sehingga laporan kegiatan Pengabdian kepada Masyarakat (PKM) yang berjudul "[Judul Kegiatan PKM]" dapat diselesaikan dengan baik sebagai bentuk pertanggungjawaban dan dokumentasi kegiatan.

Tim pengabdian menyampaikan terima kasih kepada pengurus mitra, tokoh masyarakat, pemerintah desa, serta seluruh pihak yang telah berpartisipasi dalam tahap persiapan, pelaksanaan, pendampingan, hingga evaluasi kegiatan.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "A. Latar Belakang",
            "[Uraikan potensi lokasi/mitra, kondisi awal masyarakat, permasalahan utama yang ditemukan, serta alasan mengapa kegiatan PKM ini relevan dilaksanakan.]"
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "B. Tujuan",
            """
1. Mengidentifikasi kondisi awal [objek/sasaran PKM].
2. Meningkatkan pemahaman dan kapasitas masyarakat/mitra mengenai [topik].
3. Memberikan pendampingan dan solusi praktis atas kendala yang dihadapi.
4. Mendorong keberlanjutan program bersama mitra lokal.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "C. Bentuk Kegiatan",
            "[Jelaskan bentuk kegiatan secara partisipatif dan bertahap mulai dari observasi, koordinasi, sosialisasi, pendampingan, hingga evaluasi dan tindak lanjut.]"
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "D. Tempat Kegiatan",
            "[Sebutkan lokasi utama pelaksanaan kegiatan PKM beserta alasan pemilihannya.]"
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "E. Waktu Kegiatan",
            "Kegiatan dilaksanakan selama [durasi], yaitu pada tanggal [tanggal mulai] sampai dengan [tanggal selesai]."
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "F. Kegiatan",
            """
1. Pengambilan Data (Observasi Lokasi Pengabdian): [Deskripsi singkat.]
2. Musyawarah Bersama Mitra / Pemuda / Masyarakat: [Deskripsi singkat.]
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB II PELAKSANAAN KEGIATAN",
            "A. Observasi Awal",
            "[Uraikan hasil pengamatan awal di lokasi kegiatan dan komunikasi dengan mitra.]"
        ),
        SectionTemplate(
            "BAB II PELAKSANAAN KEGIATAN",
            "B. Identifikasi Masalah",
            "[Sebutkan dan jelaskan poin-poin permasalahan utama yang ditemukan dari hasil observasi.]"
        ),
        SectionTemplate(
            "BAB II PELAKSANAAN KEGIATAN",
            "C. Koordinasi dengan Mitra dan Pemerintah Desa",
            "[Jelaskan proses koordinasi, penyamaan persepsi, dan pembagian peran.]"
        ),
        SectionTemplate(
            "BAB II PELAKSANAAN KEGIATAN",
            "D. Sosialisasi",
            "[Jelaskan penyampaian materi, respons masyarakat, dan partisipasi peserta.]"
        ),
        SectionTemplate(
            "BAB II PELAKSANAAN KEGIATAN",
            "E. Pendampingan Kegiatan",
            "[Jelaskan proses pendampingan langsung di lapangan dan penguatan kapasitas mitra.]"
        ),
        SectionTemplate(
            "BAB II PELAKSANAAN KEGIATAN",
            "F. Evaluasi",
            "[Uraikan hasil evaluasi pelaksanaan, peningkatan pemahaman peserta, dan kendala.]"
        ),
        SectionTemplate(
            "BAB II PELAKSANAAN KEGIATAN",
            "G. Monitoring dan Tindak Lanjut",
            "[Jelaskan upaya pemantauan pascakegiatan dan rencana pembaruan/keberlanjutan.]"
        ),
        SectionTemplate(
            "BAB III EVALUASI KEGIATAN",
            "Evaluasi Pelaksanaan Kegiatan",
            "[Ulasan menyeluruh dari aspek pelaksanaan kegiatan, capaian pendataan/program, peningkatan kapasitas mitra, pemahaman masyarakat, kendala yang dihadapi, serta prospek keberlanjutan.]"
        ),
        SectionTemplate(
            "BAB IV KESIMPULAN DAN REKOMENDASI",
            "A. Kesimpulan",
            "[Ringkasan padat mengenai pelaksanaan, hasil utama, dan sinergi yang terbentuk selama kegiatan PKM.]"
        ),
        SectionTemplate(
            "BAB IV KESIMPULAN DAN REKOMENDASI",
            "B. Rekomendasi",
            "[Berikan rekomendasi konkret bagi mitra, pengurus lembaga lokal, pemerintah desa, masyarakat, dan kegiatan pengabdian selanjutnya.]"
        )
    )

    private fun proposalPenelitianIkhasSections(): List<SectionTemplate> = listOf(
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "A. Judul",
            "[Tuliskan judul lengkap penelitian Anda secara spesifik dan jelas.]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "B. Analisis Situasi",
            "[Uraikan gambaran umum objek penelitian, kondisi aktual di lapangan, masalah/kesenjangan utama yang terjadi, serta alasan mengapa penelitian ini penting dilakukan.]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "C. Landasan Teori",
            """
1. [Konsep/Teori Utama 1]: [Penjelasan definisi dan ruang lingkup.]
2. [Konsep/Teori Utama 2]: [Penjelasan teori pendukung.]
3. [Konsep/Teori Utama 3]: [Penjelasan variabel/perspektif penelitian.]
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "D. Identifikasi dan Perumusan Masalah",
            """
1. Identifikasi Masalah
1. [Identifikasi masalah 1.]
2. [Identifikasi masalah 2.]
3. [Identifikasi masalah 3.]

2. Rumusan Masalah
1. Bagaimana [rumusan masalah 1]?
2. Bagaimana [rumusan masalah 2]?
3. Apa saja [rumusan masalah 3]?
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "E. Tujuan Penelitian",
            """
1. Menganalisis [tujuan 1].
2. Menganalisis [tujuan 2].
3. Merumuskan rekomendasi [tujuan 3].
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "F. Manfaat Penelitian",
            """
1. Secara teoritis, [manfaat bagi keilmuan].
2. Secara praktis, [manfaat bagi objek/mitra penelitian].
3. Bagi lembaga/instansi terkait, [manfaat kebijakan/pengembangan].
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "G. Kerangka Pemecahan Masalah",
            """
1. Memetakan kondisi awal / objek penelitian.
2. Mengidentifikasi sumber masalah dan kesenjangan utama.
3. Menganalisis dampak dan faktor penghambat/pendukung.
4. Memverifikasi data melalui informan kunci/lembaga terkait.
5. Menyusun model/rekomendasi strategis.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "H. Literatur Review (Penelitian Terdahulu)",
            "[Ringkas temuan penelitian terdahulu yang relevan dan jelaskan research gap atau kebaruan penelitian Anda.]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "I. Khalayak/Informan Sasaran yang Strategis",
            "[Jelaskan teknik pemilihan informan (misal: purposive), informan utama, dan informan pendukung yang relevan.]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "J. Metode Penelitian",
            """
1. Pendekatan dan Jenis Penelitian: [Kualitatif studi kasus / kuantitatif / dll.]
2. Lokasi dan Fokus Penelitian: [Lokasi dan poin-poin fokus kajian.]
3. Teknik Pengumpulan Data: [Wawancara mendalam, observasi, dokumentasi.]
4. Teknik Analisis Data: [Kondensasi data, penyajian data, penarikan/verifikasi kesimpulan.]
5. Keabsahan Data: [Triangulasi sumber/teknik, member check, dokumen pendukung.]
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "K. Rancangan Evaluasi/Indikator Capaian",
            """
1. [Indikator capaian 1.]
2. [Indikator capaian 2.]
3. Tersusunnya artikel ilmiah yang siap disubmit pada jurnal nasional terakreditasi.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "L. Rencana dan Jadwal Kerja",
            """
| No. | Kegiatan | Bulan I | Bulan II | Bulan III | Bulan IV |
|---|---|---|---|---|---|
| 1 | Persiapan, perizinan, dan penyusunan instrumen | ✓ | | | |
| 2 | Wawancara dan observasi lapangan | ✓ | ✓ | | |
| 3 | Pengumpulan dan verifikasi dokumen | | ✓ | | |
| 4 | Analisis dan triangulasi data | | | ✓ | |
| 5 | Penyusunan laporan dan artikel ilmiah | | | ✓ | ✓ |
| 6 | Finalisasi dan submit artikel | | | | ✓ |
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PENELITIAN",
            "M. Rencana Anggaran",
            "[Uraikan komponen biaya utama sesuai pagu LP2M: transportasi dan pengumpulan data, bahan habis pakai/ATK, dokumentasi dan transkripsi, pengolahan data, FGD/seminar validasi, serta publikasi luaran.]"
        )
    )

    private fun proposalPkmIazSections(): List<SectionTemplate> = listOf(
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "A. Judul",
            "\"[Tuliskan judul lengkap kegiatan pengabdian kepada masyarakat.]\""
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "B. Analisis Situasi",
            "[Uraikan latar belakang kebutuhan masyarakat di lokasi mitra, permasalahan nyata yang dihadapi, serta pendekatan partisipatif yang akan ditawarkan.]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "C. Landasan Teori",
            "[Uraikan konsep pemberdayaan masyarakat, regulasi/undang-undang yang mendasari kegiatan, serta metode pendampingan.]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "D. Identifikasi dan Perumusan Masalah",
            """
1. Identifikasi Masalah
1. [Masalah 1 yang dihadapi masyarakat mitra.]
2. [Masalah 2 yang dihadapi masyarakat mitra.]
3. [Masalah 3 yang dihadapi masyarakat mitra.]

2. Rumusan Masalah
1. Bagaimana memetakan permasalahan [objek kegiatan] di [lokasi]?
2. Bagaimana meningkatkan pemahaman masyarakat mengenai [topik]?
3. Bagaimana melaksanakan pendampingan yang efektif agar [target kegiatan] tercapai?
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "E. Tujuan Kegiatan",
            """
1. Mengidentifikasi dan memetakan sasaran kegiatan.
2. Meningkatkan pemahaman dan kesadaran masyarakat mengenai [topik].
3. Mendampingi dan memfasilitasi penyelesaian masalah mitra.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "F. Manfaat Kegiatan",
            """
1. Bagi masyarakat: [manfaat langsung].
2. Bagi pemerintah desa/mitra: [manfaat kelembagaan].
3. Bagi perguruan tinggi: implementasi tridharma.
4. Bagi tim pelaksana: pengalaman dan model pendampingan.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "G. Kerangka Pemecahan Masalah",
            """
1. Koordinasi awal dengan mitra dan tokoh masyarakat.
2. Pemetaan sasaran dan verifikasi awal masalah.
3. Sosialisasi dan edukasi kepada peserta.
4. Pendampingan teknis / klinik / pelatihan langsung.
5. Monitoring status dan evaluasi hasil kegiatan.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "H. Literatur Review (Pengabdian/Penelitian Terdahulu)",
            "[Ringkas kajian atau program pengabdian terdahulu yang relevan dan jelaskan kebaruan/gap pendekatan kegiatan Anda.]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "I. Khalayak Sasaran Antara yang Strategis",
            "[Sebutkan kelompok masyarakat sasaran dan mitra strategis (pemerintah desa, RT/RW, kader, tokoh masyarakat).]"
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "J. Metode Kegiatan",
            """
1. Koordinasi dan penemuan masalah secara partisipatif.
2. Pemetaan komunitas dan pendataan sasaran.
3. Sosialisasi, edukasi, dan pendampingan langsung.
4. Fasilitasi tindak lanjut, monitoring, dan pelaporan.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "K. Rancangan Evaluasi",
            """
1. Sekurang-kurangnya [80%] sasaran yang terdata mengikuti tahapan sosialisasi/pendampingan.
2. Seluruh kasus/sasaran berhasil dipetakan sesuai kebutuhan.
3. Tersedia daftar monitoring status dan umpan balik kepuasan peserta serta mitra.
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "L. Rencana dan Jadwal Kerja",
            """
| No | Kegiatan | Bulan I | Bulan II | Bulan III | Bulan IV |
|---|---|---|---|---|---|
| 1 | Koordinasi awal, persiapan, dan pemetaan sasaran | ✓ | | | |
| 2 | Pendataan dan verifikasi awal | ✓ | ✓ | | |
| 3 | Sosialisasi dan edukasi | | ✓ | | |
| 4 | Pendampingan langsung | | ✓ | ✓ | |
| 5 | Monitoring dan evaluasi | | | ✓ | ✓ |
| 6 | Dokumentasi dan penyusunan laporan | | | | ✓ |
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "M. Rencana Anggaran",
            """
| NO | KOMPONEN | VOLUME | SATUAN | KETERANGAN |
|---|---|---|---|---|
| 1 | Persiapan dan koordinasi | 1 | paket | Rapat, surat, koordinasi |
| 2 | Bahan sosialisasi dan ATK | 1 | paket | Materi, formulir, fotokopi |
| 3 | Pelaksanaan kegiatan | 1 | paket | Konsumsi dan perlengkapan |
| 4 | Transportasi lokal | 1 | paket | Mobilitas tim |
| 5 | Monitoring dan tindak lanjut | 1 | paket | Pemantauan hasil |
| 6 | Dokumentasi dan pelaporan | 1 | paket | Cetak dan penjilidan |
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "N. Tim Pelaksana dan Pembagian Tugas",
            """
| NO | NAMA | KEDUDUKAN | TUGAS UTAMA |
|---|---|---|---|
| 1 | [Nama Ketua, Gelar] | Ketua Tim Pelaksana | Koordinasi mitra, supervisi, monev, dan laporan. |
| 2 | [Nama Anggota, Gelar] | Anggota | Pendataan, sosialisasi, pendampingan, dokumentasi. |
            """.trimIndent()
        ),
        SectionTemplate(
            "BAGIAN UTAMA PROPOSAL PKM",
            "O. Luaran yang Diharapkan",
            """
1. Tersusunnya data pemetaan sasaran kegiatan.
2. Meningkatnya pemahaman dan kapasitas masyarakat mitra.
3. Tersusunnya laporan pengabdian kepada masyarakat beserta dokumentasi kegiatan.
            """.trimIndent()
        )
    )

    private fun proposalSkripsiIazSections(): List<SectionTemplate> = listOf(
        SectionTemplate(
            "AWAL",
            "Surat Keterangan Layak Seminar Proposal",
            """
YAYASAN PONDOK PESANTREN ISLAM SALAFIYAH ABU ZAIRI
INSTITUT KH. ABU ZAIRI BONDOWOSO
Jln. Raya Pakisan Rt 06 Rw 01 Pakisan – Tlogosari – Bondowoso 68272
Telp. +6285238077775 | Website: www.abuzairi.ac.id | Email: admin@abuzairi.ac.id

SURAT KETERANGAN

Kami yang bertanda tangan di bawah ini menerangkan bahwa:
- Nama : [Nama Mahasiswa]
- NIM : [Nomor]
- Program Studi : [Nama Program Studi]
- Judul Skripsi : [Judul Lengkap Skripsi]

Benar-benar telah menyelesaikan bimbingan Proposal Penelitian Skripsi, mohon diperkenankan untuk mendaftar dan mengikuti Ujian Seminar Proposal. Demikian atas perhatiannya disampaikan terima kasih.

Bondowoso, [Tanggal Bulan Tahun]

| Pembimbing I | Pembimbing II |
|---|---|
| [Nama Pembimbing I, Gelar] — NUPTK. [Nomor] | [Nama Pembimbing II, Gelar] — NUPTK. [Nomor] |

Mengetahui, Ketua Program Studi: [Nama Kaprodi, Gelar] (NUPTK. [Nomor])
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "Latar Belakang Masalah",
            "[Uraikan konteks global, nasional, hingga lokasi objek penelitian dengan data pendukung yang relevan.]"
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "Identifikasi Masalah",
            """
1. [Poin identifikasi masalah 1.]
2. [Poin identifikasi masalah 2.]
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "Batasan Masalah",
            "[Tentukan ruang lingkup objek, fokus kajian, pendekatan, dan periode penelitian.]"
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "Rumusan Masalah",
            """
1. Apa saja [rumusan masalah 1]?
2. Bagaimana [rumusan masalah 2]?
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "Tujuan Penelitian",
            """
1. Menganalisis [tujuan 1].
2. Merumuskan [tujuan 2].
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "Manfaat Penelitian",
            """
Manfaat Teoritis: [Kontribusi keilmuan.]
Manfaat Praktis: [Kontribusi bagi objek/pemerintah/praktisi.]
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB I PENDAHULUAN",
            "Definisi Operasional",
            "[Jelaskan batasan operasional dari setiap variabel/konsep utama yang diteliti.]"
        ),
        SectionTemplate(
            "BAB II KAJIAN PUSTAKA",
            "Penelitian Terdahulu",
            """
| No | Peneliti (Tahun) — Judul | Metode | Hasil Penelitian | Persamaan | Perbedaan |
|---|---|---|---|---|---|
| 1 | [Nama (Tahun) — Judul] | [Metode] | [Ringkasan] | [Persamaan] | [Perbedaan] |
| 2 | [Nama (Tahun) — Judul] | [Metode] | [Ringkasan] | [Persamaan] | [Perbedaan] |
| 3 | [Nama (Tahun) — Judul] | [Metode] | [Ringkasan] | [Persamaan] | [Perbedaan] |
            """.trimIndent()
        ),
        SectionTemplate(
            "BAB II KAJIAN PUSTAKA",
            "Kajian Teori",
            "[Uraikan teori-teori utama dari para ahli yang relevan dengan variabel penelitian serta buat tabel ringkasan perbandingan teori jika diperlukan.]"
        ),
        SectionTemplate(
            "BAB II KAJIAN PUSTAKA",
            "Kerangka Berfikir",
            "[Sisipkan Bagan / Diagram Kerangka Berfikir Penelitian di Sini]"
        ),
        SectionTemplate(
            "BAB III METODE PENELITIAN",
            "Pendekatan dan Jenis Penelitian",
            "[Jelaskan pendekatan (kualitatif/kuantitatif) dan jenis/desain penelitian (studi kasus, dll.).]"
        ),
        SectionTemplate(
            "BAB III METODE PENELITIAN",
            "Lokasi Penelitian & Jadwal",
            "[Sebutkan lokasi penelitian dan lampirkan tabel jadwal pelaksanaan penelitian.]"
        ),
        SectionTemplate(
            "BAB III METODE PENELITIAN",
            "Subjek Penelitian",
            "[Jelaskan kriteria informan kunci (purposive sampling) dan perkiraan jumlah informan.]"
        ),
        SectionTemplate(
            "BAB III METODE PENELITIAN",
            "Sumber Data",
            "[Sebutkan Data Primer dan Data Sekunder yang digunakan.]"
        ),
        SectionTemplate(
            "BAB III METODE PENELITIAN",
            "Teknik Pengumpulan Data",
            "[Jelaskan teknik wawancara mendalam (sertakan ringkasan kisi-kisi pertanyaan), FGD, observasi, dan studi dokumentasi.]"
        ),
        SectionTemplate(
            "BAB III METODE PENELITIAN",
            "Metode Analisis Data",
            "[Jelaskan tahapan analisis data: persiapan/transkripsi, reduksi data, penyajian data (data display), penarikan kesimpulan, serta triangulasi/validasi.]"
        )
    )

    private fun rpsObeDosenSections(): List<SectionTemplate> = listOf(
        SectionTemplate(
            "1. KONTRAK PERKULIAHAN",
            "Identitas & Kontrak Perkuliahan",
            """
KEMENTERIAN AGAMA REPUBLIK INDONESIA
INSTITUT KIAI HAJI ABU ZAIRI BONDOWOSO
FAKULTAS EKONOMI DAN BISNIS ISLAM — PROGRAM STUDI EKONOMI SYARIAH (S1)
Jl. Raya Pakisan Rt. 006/Rw. 001 Bondowoso 68272 | website: abuzairi.ac.id
Kode Dokumen: [Kode] | Semester [Gasal/Genap] TA. [XXXX/XXXX]

| Komponen | Keterangan | Komponen | Keterangan |
|---|---|---|---|
| Mata Kuliah (MK) | Ekonomi Kepesantrenan | Dosen Pengampu | [Nama Lengkap Dosen, Gelar] |
| Kode / Bobot | [Kode MK] / [2/3] SKS | NIDN / NIP | [Nomor] |

DESKRIPSI MATA KULIAH
Mata kuliah Ekonomi Kepesantrenan membekali mahasiswa S1 Ekonomi Syariah dengan pemahaman historis, kelembagaan, dan kebijakan pesantren; konsep serta pengelolaan sumber daya dan keuangan pesantren; penguatan wakaf produktif, model bisnis, kewirausahaan, digitalisasi, serta strategi keberlanjutan ekonomi pesantren yang berlandaskan nilai dan etika Islam.

CAPAIAN PEMBELAJARAN LULUSAN (CPL PRODI)
- CPL-1: Mahasiswa mampu menunjukkan sikap religius dalam praktik ekonomi pesantren berdasarkan ajaran Islam, moral, dan etika dalam kehidupan bermasyarakat.
- CPL-2: Mahasiswa mampu menguasai ruang lingkup pesantren dan ekonomi yang relevan dengan ajaran Islam.
- CPL-3: Mahasiswa mampu mengidentifikasi berbagai upaya pembangunan pesantren dan keberlanjutan ekonomi.
- CPL-4: Mahasiswa mampu menganalisis nilai-nilai pesantren dan kewirausahaan yang berlandaskan etika Islam, inovasi, dan kemandirian.

STRATEGI PEMBELAJARAN
Pembelajaran dilaksanakan dalam 16 pertemuan (termasuk UTS di minggu ke-8 dan UAS di minggu ke-16) dengan mode blended learning (luring & daring), menggunakan metode ceramah interaktif, diskusi kelompok, Case Study (mengcover minggu ke-2 s.d. ke-5), Problem Based Learning, dan Project Based Learning (minggu ke-14 mengcover minggu ke-9 s.d. ke-13).

ETIKA PERKULIAHAN
Kedisiplinan: Hadir tepat waktu (toleransi keterlambatan 15 menit), kehadiran minimal 75% untuk mengikuti UAS, serta mengumpulkan tugas sesuai jadwal.
Etika Berpakaian: Berpakaian sopan, rapi, sesuai norma kesusilaan kampus, dan bersepatu.
            """.trimIndent()
        ),
        SectionTemplate(
            "2. ANALISIS PEMBELAJARAN",
            "Pemetaan Alur CPL ke CPMK (Minggu 1–16)",
            """
Pemetaan CPL ke CPMK Mata Kuliah:
CPL-1 & CPL-2 -> CPMK-1 (Minggu 1–3) | CPL-2 & CPL-3 -> CPMK-2 (Minggu 4–7) | CPL-3 -> CPMK-3 (Minggu 9–11) | CPL-4 -> CPMK-4 (Minggu 12–15)

Alur Pencapaian Kompetensi:
1. CPMK-1 (Minggu 1–3): Sejarah & Perkembangan Pesantren, Tipologi & Struktur Pesantren, serta Peran & Kebijakan tentang Pesantren.
2. CPMK-2 (Minggu 4–7): Konsep Dasar Ekonomi Pesantren, Sumber Daya, Perencanaan, Manajemen Keuangan, dan Wakaf Produktif (termasuk Case Study 1 mencakup Minggu 2–5).
3. MINGGU 8: EVALUASI / UJIAN TENGAH SEMESTER (UTS) — Menguji CPMK 1 & CPMK 2 (Bobot 15%).
4. CPMK-3 (Minggu 9–11): Model Bisnis Ekonomi Berbasis Pesantren, Kewirausahaan Pesantren, dan Digitalisasi Ekonomi Pesantren.
5. CPMK-4 (Minggu 12–15): Pesantren & Ekonomi Berkelanjutan, Tantangan/Solusi, Keberlanjutan Ekonomi (PjBL di Minggu 14), dan Studi Kasus Ekonomi Pesantren Sukses.
6. MINGGU 16: EVALUASI / UJIAN AKHIR SEMESTER (UAS) — Menguji CPMK 3 & CPMK 4 (Bobot 15%).
            """.trimIndent()
        ),
        SectionTemplate(
            "3. RENCANA PEMBELAJARAN SEMESTER (RPS)",
            "Identitas RPS & Otorisasi",
            """
| Mata Kuliah | Kode | Rumpun MK | Bobot (SKS) | Semester | Tgl Penyusunan |
|---|---|---|---|---|---|
| Ekonomi Kepesantrenan | [Kode MK] | Ekonomi Syariah | T=[2] \| P=[0/1] | [Ganjil/Genap] | [Tanggal] |

Otorisasi Dokumen:
- Pengembang RPS: [Nama Dosen]
- Koordinator RMK: [Nama Koordinator]
- Ka. Prodi Ekonomi Syariah: [Nama Kaprodi]
            """.trimIndent()
        ),
        SectionTemplate(
            "3. RENCANA PEMBELAJARAN SEMESTER (RPS)",
            "Matriks Rencana Pembelajaran (16 Minggu)",
            """
| Mg | Sub-CPMK | Indikator Penilaian | Kriteria & Teknik | Bentuk, Metode & Media | Materi [Referensi] | Bobot (%) |
|---|---|---|---|---|---|---|
| 1 | Sub-CPMK 1 (CPMK 1): Menjelaskan sejarah dan perkembangan pesantren secara kronologis. | Ketepatan menguraikan fase sejarah dan transformasi pesantren di Indonesia. | Tes: Kuis tertulis singkat. Non-tes: Partisipasi diskusi. | Kuliah luring, ceramah interaktif, diskusi kelas (PPT & LMS). | Sejarah & Perkembangan Pesantren [Dhofier, 2011; Ziemek, 1986] | 5 |
| 2 | Sub-CPMK 2 (CPMK 1): Membedakan tipologi dan struktur organisasi pesantren. | Ketepatan memetakan pesantren salafiyah, khalafiyah, dan struktur kepemimpinannya. | Non-tes: Resume kelompok & bagian awal Case Study 1. | Small Group Discussion & penelusuran literatur daring. | Tipologi & Struktur Pesantren [Dhofier, 2011; Kemenag RI, 2020] | 5 |
| 3 | Sub-CPMK 3 (CPMK 1): Menjelaskan peran dan kebijakan negara tentang pesantren. | Ketepatan menganalisis UU Pesantren dan peran ekonomi pesantren. | Tes: Pertanyaan lisan/kuis. Non-tes: Diskusi regulasi. | Blended Learning, bedah regulasi UU No. 18/2019. | Peran & Kebijakan Pesantren [UU No. 18/2019; Kemenag RI, 2020] | 5 |
| 4 | Sub-CPMK 4 (CPMK 2): Menguraikan konsep dasar ekonomi pesantren berbasis syariah. | Ketepatan menjelaskan prinsip, tujuan, dan nilai religius ekonomi pesantren. | Non-tes: Peta konsep & analisis lanjutan Case Study 1. | Contextual Learning, diskusi kelas, kajian artikel jurnal di LMS. | Konsep Dasar Ekonomi Pesantren [Aziz, 2016; Bank Indonesia, 2020] | 5 |
| 5 | Sub-CPMK 5 (CPMK 2): Mengidentifikasi sumber daya ekonomi pesantren. | Ketepatan memetakan SDM, aset lahan, jaringan alumni, dan modal sosial. | Non-tes: Laporan & presentasi Case Study 1 (mengcover Mg 2–5). | Case Method (diskusi kelompok & presentasi kajian kasus). | Sumber Daya Ekonomi Pesantren [Aziz, 2016; BI, 2020] | 10 |
| 6 | Sub-CPMK 6 (CPMK 2): Menyusun konsep perencanaan ekonomi pesantren. | Ketepatan merumuskan rencana strategis pengembangan unit usaha pesantren. | Non-tes: PBL "Solusi Masalah Perencanaan Ekonomi pada Pesantren Pemula". | Problem Based Learning (PBL), konsultasi daring. | Perencanaan & Manajemen Keuangan [BI, 2020; Antonio, 2011] | 5 |
| 7 | Sub-CPMK 7 (CPMK 2): Menganalisis pengelolaan wakaf produktif dalam ekonomi pesantren. | Ketepatan menjelaskan akad, model, dan tata kelola wakaf produktif pesantren. | Tes: Kuis review pra-UTS. Non-tes: Diskusi kelas. | Kuliah luring, diskusi kasus wakaf produktif, video pembelajaran. | Wakaf Produktif Ekonomi Pesantren [Antonio, 2011; BWI, 2021] | 5 |
| 8 | UTS — Evaluasi Tengah Semester | Menguji capaian CPMK 1 & CPMK 2 (Minggu 1–7). | Ujian Tertulis / Studi Kasus Terstruktur | Evaluasi Tengah Semester | Materi Minggu 1–7 | 15 |
| 9 | Sub-CPMK 8 (CPMK 3): Mengidentifikasi model bisnis ekonomi berbasis pesantren. | Ketepatan membandingkan model bisnis koperasi, agribisnis, dan ritel pesantren. | Non-tes: Lembar kerja Business Model Canvas (BMC) pesantren. | Cooperative Learning, bedah model bisnis. | Model Bisnis Ekonomi Pesantren [BI, 2020; Osterwalder, 2010] | 5 |
| 10 | Sub-CPMK 9 (CPMK 3): Menganalisis nilai-nilai kewirausahaan pesantren. | Ketepatan mengaitkan etika Islam, kemandirian, dan inovasi santri. | Non-tes: Diskusi kelompok & analisis profil sociopreneur pesantren. | Discovery Learning, kuliah daring asinkron di LMS. | Kewirausahaan Pesantren [Alma, 2018; Aziz, 2016] | 5 |
| 11 | Sub-CPMK 10 (CPMK 3): Menganalisis digitalisasi ekonomi pesantren. | Ketepatan merancang pemanfaatan e-commerce, QRIS, dan pencatatan digital. | Tes: Kuis tertulis. Non-tes: Simulasi alat digital UMKM pesantren. | Blended Learning, demonstrasi aplikasi kasir/keuangan syariah digital. | Digitalisasi Ekonomi Pesantren [BI, 2020; OJK, 2022] | 5 |
| 12 | Sub-CPMK 11 (CPMK 4): Menguraikan konsep pesantren dengan ekonomi berkelanjutan. | Ketepatan menghubungkan ekonomi pesantren dengan SDGs dan lingkungan. | Non-tes: Resume kritis & diskusi kelompok. | Contextual Learning, kajian jurnal keberlanjutan ekonomi syariah. | Ekonomi Berkelanjutan [Bappenas, 2020; BI, 2020] | 5 |
| 13 | Sub-CPMK 12 (CPMK 4): Menganalisis tantangan dan solusi pengelolaan ekonomi pesantren. | Ketepatan mengidentifikasi kendala manajerial, modal, SDM, serta solusinya. | Non-tes: Matriks SWOT & rekomendasi solusi. | Small Group Discussion, persiapan akhir proyek kelompok. | Tantangan & Solusi Ekonomi Pesantren [Aziz, 2016; Kemenag RI, 2020] | 5 |
| 14 | Sub-CPMK 13 (CPMK 4): Merancang model keberlanjutan ekonomi pesantren. | Ketepatan menghasilkan rancangan proyek yang aplikatif, inovatif, dan islami. | Non-tes: Project Based Learning (PjBL) Model Bisnis Digital & Keberlanjutan (Mg 9–13). | Project Based Learning (PjBL), presentasi produk proyek & umpan balik. | Keberlanjutan Ekonomi Pesantren [BI, 2020; BWI, 2021] | 10 |
| 15 | Sub-CPMK 14 (CPMK 4): Mengevaluasi studi kasus ekonomi pesantren sukses. | Ketepatan menarik pelajaran praktik terbaik (best practice) pesantren mandiri. | Non-tes: Case Study 2 "Analisis Faktor Kunci Keberhasilan Ekonomi Pesantren Mandiri". | Case Method, presentasi kelompok & refleksi akhir perkuliahan. | Studi Kasus Ekonomi Pesantren Sukses [BI, 2020; Kemenag RI, 2020] | 5 |
| 16 | UAS — Evaluasi Akhir Semester | Menguji capaian CPMK 3 & CPMK 4 (Minggu 9–15). | Ujian Akhir Semester / Portofolio Proyek | Evaluasi Akhir Semester | Materi Minggu 9–15 (Total Bobot 100%) | 15 |
            """.trimIndent()
        ),
        SectionTemplate(
            "3. RENCANA PEMBELAJARAN SEMESTER (RPS)",
            "Daftar Referensi Utama (Format APA)",
            """
- Alma, B. (2018). Kewirausahaan. Bandung: Alfabeta.
- Antonio, M. S. (2011). Bank Syariah: Dari Teori ke Praktik. Jakarta: Gema Insani.
- Aziz, A. (2016). Ekonomi Pesantren: Menggali Potensi Kemandirian. Jakarta: RajaGrafindo Persada.
- Bank Indonesia. (2020). Pedoman Kemandirian Ekonomi Pesantren. Jakarta: Departemen Ekonomi dan Keuangan Syariah BI.
- Dhofier, Z. (2011). Tradisi Pesantren: Studi Pandangan Hidup Kyai dan Visinya Mengenai Masa Depan Indonesia. Jakarta: LP3ES.
- Kementerian Agama RI. (2020). Peta Jalan Kemandirian Pesantren. Jakarta: Direktorat Jenderal Pendidikan Islam.
- Republik Indonesia. (2019). Undang-Undang Nomor 18 Tahun 2019 tentang Pesantren. Jakarta: Sekretariat Negara.
            """.trimIndent()
        ),
        SectionTemplate(
            "4. RUBRIK PENILAIAN PENCAPAIAN CPMK",
            "Rubrik Penilaian CPMK (Skala 0–100)",
            """
Rubrik penilaian ini digunakan untuk mengukur pencapaian tugas, studi kasus, dan proyek mahasiswa pada mata kuliah yang diampu:

| Kriteria | Beginning (0–30) | Developing (31–50) | Proficient (51–79) | Exemplary (80–100) |
|---|---|---|---|---|
| Deskripsi | Deskripsi konsep tidak jelas, tidak terstruktur, dan banyak kekeliruan. | Deskripsi cukup terbaca namun belum lengkap dan kurang sistematis. | Deskripsi jelas, runtut, dan sesuai dengan ruang lingkup materi. | Deskripsi sangat jelas, sistematis, mendalam, dan kaya contoh kontekstual. |
| Pemahaman | Pemahaman sangat terbatas terhadap teori dan nilai Islam terkait. | Memahami konsep dasar namun kesulitan mengaitkan dengan praktik lapangan. | Memahami teori dan prinsip syariah dengan baik serta mampu menerapkannya. | Menguasai teori, regulasi, dan praktik ekonomi pesantren secara komprehensif. |
| Kelengkapan | Komponen analisis/tugas sangat kurang (banyak bagian utama hilang). | Hanya memenuhi sebagian kecil komponen tugas yang diminta. | Seluruh komponen utama terpenuhi sesuai instruksi tugas. | Sangat lengkap dengan data pendukung, referensi mutakhir, dan solusi kreatif. |
| Relevansi | Isi tidak relevan dengan topik dan target CPMK. | Sebagian kecil isi relevan, namun fokus kajian masih melebar. | Relevan dengan studi kasus, masalah, dan CPMK yang ditargetkan. | Sangat relevan, tajam, aplikatif, serta memberikan nilai tambah strategis. |
            """.trimIndent()
        ),
        SectionTemplate(
            "5. RENCANA TUGAS MAHASISWA (RTM) — PJBL",
            "Rencana Tugas Mahasiswa (Project Based Learning)",
            """
| Komponen RTM | Uraian Tugas |
|---|---|
| Mata Kuliah / Kode | Ekonomi Kepesantrenan / [Kode] |
| Bentuk Tugas | Project Based Learning (PjBL) |
| Judul Tugas | Rancangan Model Bisnis Digital dan Keberlanjutan Ekonomi Pesantren (Minggu ke-14) |
| Sub-CPMK | Mengcover materi Minggu ke-9 s.d. Minggu ke-13 (Model Bisnis, Kewirausahaan, Digitalisasi, Ekonomi Berkelanjutan, Tantangan & Solusi). |
| Format Luaran | Proposal model bisnis pesantren (format dokumen PDF) + Business Model Canvas (BMC) + slide presentasi kelompok. |
| Indikator Penilaian | Ketepatan analisis model bisnis (30%), inovasi digital & prinsip syariah (30%), kelayakan keberlanjutan (20%), kualitas presentasi (20%). |
            """.trimIndent()
        )
    )
}
