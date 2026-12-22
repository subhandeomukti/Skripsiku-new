package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AcademicDocument
import com.example.data.model.CitationStyle
import com.example.data.model.DefaultTemplates
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.model.ReferenceItem
import com.example.export.DocxExporter
import com.example.export.HtmlShareExporter
import com.example.export.PdfExporter
import com.example.ui.parseElicitPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LaporanPenelitianTemplateTest {

    private fun sampleDoc(): AcademicDocument = LaporanPenelitianHelper.enforceDefaults(
        AcademicDocument(
            id = "doc_laporan_test",
            docType = DocumentType.SKRIPSI.name,
            title = "Perlindungan Hukum Anak di Era Digital",
            authorName = "Ahmad Fauzi, M.H.",
            nim = "2023010199",
            lecturerName = "Dr. H. Sulaiman, M.Sy. | 0712038801",
            courseName = "Budi Santoso, M.H. | 0715089002 | Anggota; Lama: 4 bulan; Biaya: Rp. 5.000.000",
            studyProgram = "Hukum Keluarga Islam",
            campusName = LaporanPenelitianHelper.DEFAULT_INSTITUTION,
            campusTemplate = LaporanPenelitianHelper.TEMPLATE_ID,
            year = "2026"
        )
    )

    private fun sampleSections(): List<DocumentSection> {
        val defs = DefaultTemplates.sectionsForDocument(DocumentType.SKRIPSI, LaporanPenelitianHelper.TEMPLATE_ID)
        return defs.mapIndexed { idx, tpl ->
            val content = when {
                tpl.sectionTitle.contains("Abstrak", ignoreCase = true) ->
                    """
                    Abstrak:
                    Fauzi, Ahmad, 2026, Perlindungan Hukum Anak di Era Digital
                    Penelitian ini mengkaji perlindungan hukum bagi anak menghadapi risiko ruang digital menggunakan pendekatan normatif-empiris. Hasil kajian menunjukkan perlunya penguatan regulasi dan pengawasan keluarga.
                    Kata Kunci: perlindungan anak, era digital, hukum positif, hukum Islam

                    Abstract:
                    Fauzi, Ahmad, 2026, Legal Protection of Children in the Digital Era
                    This study examines legal protection for children facing digital risks using a normative-empirical approach. Findings highlight the need for regulatory reinforcement and family supervision.
                    Keywords: child protection, digital era, positive law, Islamic law
                    """.trimIndent()
                tpl.sectionTitle.contains("Kajian Terdahulu", ignoreCase = true) ->
                    """
                    Pada bagian ini penulis menyajikan beberapa penelitian terdahulu sebagai pembanding dengan penelitian ini.

                    Tabel 1.1 Kajian Terdahulu
                    | No | Penulis, Tahun, Judul | Hasil Penelitian | Persamaan | Perbedaan |
                    | --- | --- | --- | --- | --- |
                    | 1 | Rahman (2024), Perlindungan Anak | Menekankan peran regulasi UU ITE | Sama-sama membahas anak digital | Fokus penelitian ini pada perspektif ganda |
                    Sumber: data diolah oleh peneliti, 2026.
                    """.trimIndent()
                tpl.sectionTitle.contains("Kerangka Berfikir", ignoreCase = true) ->
                    """
                    Alur penelitian menghubungkan identifikasi masalah dengan analisis hukum (Rahman, 2024).

                    Gambar 1. Bagan Kerangka Berfikir Penelitian
                    (Ilustrasi Konseptual: Fenomena Digital -> Kajian Pustaka -> Analisis Hukum -> Solusi)
                    Sumber: data diolah oleh peneliti, 2026.
                    """.trimIndent()
                tpl.sectionTitle.contains("Lampiran", ignoreCase = true) -> ""
                else ->
                    "Uraian akademik untuk bagian ${tpl.sectionTitle} yang membahas topik penelitian secara sistematis (Rahman, 2024)."
            }
            DocumentSection(
                id = "sec_$idx",
                chapterGroup = tpl.chapterGroup,
                sectionTitle = tpl.sectionTitle,
                content = content,
                orderIndex = idx.toLong(),
                completed = content.isNotBlank()
            )
        }
    }

    private fun sampleRefs(): List<ReferenceItem> = listOf(
        ReferenceItem(
            id = "ref_1",
            title = "Perlindungan Anak di Ruang Digital",
            authors = "Rahman, A.",
            year = "2024",
            journalName = "Jurnal Hukum Nasional",
            volume = "12",
            issue = "2",
            pages = "45-60",
            doi = "10.1234/jhn.2024.12",
            doiVerified = true,
            sourceDb = "Crossref"
        )
    )

    @Test
    fun `default templates returns complete 29 sections for Laporan Penelitian`() {
        val sections = DefaultTemplates.sectionsForDocument(DocumentType.SKRIPSI, LaporanPenelitianHelper.TEMPLATE_ID)
        assertEquals(29, sections.size)
        assertTrue(sections.any { it.sectionTitle == "Kata Pengantar" })
        assertTrue(sections.any { it.sectionTitle == "Abstrak & Abstract" })
        assertTrue(sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_I })
        assertTrue(sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_VI })
        assertTrue(sections.any { it.sectionTitle == "Lampiran 1 Dokumentasi Penelitian" })
    }

    @Test
    fun `enforceDefaults applies 4-3-3-3 margins Times New Roman and APA7`() {
        val doc = sampleDoc()
        assertEquals(DocumentType.SKRIPSI.name, doc.docType)
        assertEquals(LaporanPenelitianHelper.TEMPLATE_ID, doc.campusTemplate)
        assertEquals(CitationStyle.APA7.name, doc.citationStyle)
        assertEquals(4.0, doc.marginTopCm, 0.01)
        assertEquals(3.0, doc.marginLeftCm, 0.01)
        assertEquals("Times New Roman", doc.fontName)
        assertEquals(12L, doc.fontSizePt)
        assertEquals(1.5, doc.lineSpacing, 0.01)
    }

    @Test
    fun `stripLeadingDuplicateTitle removes repeated chapter and section headings`() {
        val raw = "BAB I PENDAHULUAN\nA. Latar Belakang\nFenomena perkembangan teknologi digital berlangsung pesat."
        val cleaned = LaporanPenelitianHelper.stripLeadingDuplicateTitle("A. Latar Belakang", raw)
        assertEquals("Fenomena perkembangan teknologi digital berlangsung pesat.", cleaned)
    }

    @Test
    fun `parseElicitPrompt detects laporan penelitian and cleans title`() {
        val parsed = parseElicitPrompt(
            "Buatkan laporan penelitian berjudul Perlindungan Hukum Anak di Era Digital",
            DocumentType.MAKALAH
        )
        assertEquals(DocumentType.SKRIPSI, parsed.detectedDocType)
        assertFalse(parsed.cleanTitle.lowercase().contains("buatkan"))
        assertTrue(parsed.cleanTitle.contains("Perlindungan Hukum Anak"))
    }

    @Test
    @Config(sdk = [34], shadows = [ShadowLaporanPdfDocument::class])
    fun `docx pdf and html exporters render Laporan Penelitian structure`() {
        ShadowLaporanPdfDocument.reset()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val doc = sampleDoc()
        val secs = sampleSections()
        val refs = sampleRefs()

        val docxFile = DocxExporter.export(ctx, doc, secs, refs)
        assertTrue(docxFile.exists() && docxFile.length() > 2000L)
        val xml = ZipFile(docxFile).use { zip ->
            val entry = zip.getEntry("word/document.xml")
            zip.getInputStream(entry).bufferedReader().readText()
        }
        assertTrue(xml.contains("LAPORAN PENELITIAN"))
        assertTrue(xml.contains("TIM PENELITI:"))
        assertTrue(xml.contains("HALAMAN PENGESAHAN"))
        assertTrue(xml.contains("KATA PENGANTAR"))
        assertTrue(xml.contains("BAB VI"))
        assertTrue(xml.contains("LAMPIRAN 1"))

        val pdfFile: File = PdfExporter.export(ctx, doc, secs, refs)
        assertTrue(pdfFile.exists() && pdfFile.readText().startsWith("%PDF-1.4"))
        assertTrue(ShadowLaporanPdfDocument.lastPassPageCount >= 12)

        val htmlFile = HtmlShareExporter.export(ctx, doc, secs, refs)
        assertTrue(htmlFile.exists())
        val html = htmlFile.readText()
        assertTrue(html.contains("LAPORAN PENELITIAN"))
        assertTrue(html.contains("TIM PENELITI:"))
        assertTrue(html.contains("HALAMAN PENGESAHAN"))
        assertTrue(html.contains("LAMPIRAN 1"))
    }

    @Test
    @Config(sdk = [34], shadows = [ShadowLaporanPdfDocument::class])
    fun `normalizeMappedPayload fixes messy AI cover sections and exports real Laporan Penelitian DOCX and PDF`() {
        ShadowLaporanPdfDocument.reset()
        assertTrue(
            LaporanPenelitianHelper.isTemplateTargetMatch(
                displayName = "Template Laporan Penelitian.pdf",
                extractedText = "",
                libraryTemplateId = "",
                extraInstructions = "Salin artikel ini ke template laporan"
            )
        )
        assertTrue(
            LaporanPenelitianHelper.isTemplateTargetMatch(
                displayName = "Custom Upload.docx",
                extractedText = "LAPORAN PENELITIAN\nHALAMAN PENGESAHAN\nTIM PENELITI\nSEKOLAH TINGGI ILMU SYARIAH ABU ZAIRI BONDOWOSO",
                libraryTemplateId = "",
                extraInstructions = ""
            )
        )

        val messyRawSections = listOf(
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "COVER",
                sectionTitle = "COVER TIM PENELITI & HALAMAN PENGESAHAN",
                content = """
                    LAPORAN PENELITIAN
                    "Preferensi Pengrajin Batu Bata dalam Memilih Pembiayaan Bank Syariah dan Bank Konvensional: Analisis Faktor Ekonomi, Sosial, dan Religius"
                    Ketua Peneliti: Supriyanto (Sekolah Tinggi Ilmu Syariah Abu Zairi Bondowoso)
                    Anggota Peneliti: Hoirul Ichfan (Universitas Islam Syarifuddin Lumajang)
                    [Lengkapi bagian ini sesuai data penelitian Anda]
                """.trimIndent()
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "AWAL",
                sectionTitle = "DAFTAR ISI",
                content = "BAB I ........ 1\nBAB II ........ 5"
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "AWAL",
                sectionTitle = "Abstrak",
                content = "Penelitian ini menganalisis preferensi pengrajin batu bata dalam memilih pembiayaan bank syariah dan bank konvensional.\nKata Kunci: preferensi, batu bata, bank syariah, bank konvensional"
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "AWAL",
                sectionTitle = "Abstract",
                content = "This study analyzes brickmakers' preferences in choosing Islamic and conventional bank financing.\nKeywords: preferences, brickmakers, Islamic bank, conventional bank"
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "PENDAHULUAN",
                sectionTitle = "1.1 Latar Belakang",
                content = "Industri batu bata rakyat membutuhkan akses pembiayaan produktif yang sesuai kondisi sosial dan religius pengrajin (Anwar, 2023)."
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "PENDAHULUAN",
                sectionTitle = "1.2 Rumusan Masalah",
                content = "1. Bagaimana faktor ekonomi memengaruhi pemilihan pembiayaan?\n2. Bagaimana faktor sosial dan religius berperan?"
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "BAB II TINJAUAN PUSTAKA",
                sectionTitle = "Konsep Pembiayaan Syariah dan Konvensional",
                content = "Pembiayaan syariah menekankan akad murabahah dan bagi hasil tanpa riba (Anwar, 2023)."
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "METODE",
                sectionTitle = "Metode Penelitian",
                content = "Penelitian menggunakan pendekatan deskriptif kualitatif dengan wawancara mendalam terhadap pengrajin batu bata."
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "HASIL",
                sectionTitle = "Hasil Penelitian",
                content = "Mayoritas pengrajin mempertimbangkan margin, kemudahan agunan, dan kehalalan transaksi."
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "PEMBAHASAN",
                sectionTitle = "Analisis Faktor Ekonomi, Sosial, dan Religius",
                content = "Faktor religius memperkuat preferensi pada bank syariah ketika literasi akad terpenuhi."
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "PENUTUP",
                sectionTitle = "Kesimpulan",
                content = "Pemilihan pembiayaan dipengaruhi secara simultan oleh aspek biaya, jaringan sosial, dan kepatuhan syariah."
            ),
            LaporanPenelitianHelper.RawSectionInput(
                chapterGroup = "AKHIR",
                sectionTitle = "DAFTAR PUSTAKA",
                content = """
                    Anwar, M. (2023). Pembiayaan Mikro Syariah dan UMKM Lokal. Jurnal Ekonomi Syariah, 8(2), 112-125.
                    Zakaria, R. (2024). Preferensi Pembiayaan Pengusaha Kecil. Jakarta: Kencana.
                """.trimIndent()
            )
        )

        val normalized = LaporanPenelitianHelper.normalizeMappedPayload(
            rawTitle = "\"Preferensi Pengrajin Batu Bata dalam Memilih Pembiayaan Bank Syariah dan Bank Konvensional: Analisis Faktor Ekonomi, Sosial, dan Religius\"",
            rawSections = messyRawSections
        )

        assertFalse(normalized.docTitle.startsWith("\""))
        assertEquals("Supriyanto", normalized.authorName)
        assertTrue(normalized.coAuthors.contains("Hoirul Ichfan"))
        assertEquals("Sekolah Tinggi Ilmu Syariah Abu Zairi Bondowoso", normalized.campusName)
        assertEquals(2, normalized.references.size)
        assertFalse(normalized.sections.any { it.sectionTitle.contains("COVER", ignoreCase = true) })
        assertFalse(normalized.sections.any { it.sectionTitle.equals("DAFTAR ISI", ignoreCase = true) })
        assertFalse(normalized.sections.any { it.sectionTitle.equals("DAFTAR PUSTAKA", ignoreCase = true) })
        assertTrue(normalized.sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_I && it.sectionTitle == "A. Latar Belakang" })
        assertTrue(normalized.sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_II })
        assertTrue(normalized.sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_III })
        assertTrue(normalized.sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_IV })
        assertTrue(normalized.sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_V })
        assertTrue(normalized.sections.any { it.chapterGroup == LaporanPenelitianHelper.GROUP_BAB_VI })

        val doc = LaporanPenelitianHelper.enforceDefaults(
            AcademicDocument(
                id = "doc_mapped_laporan",
                docType = DocumentType.SKRIPSI.name,
                title = normalized.docTitle,
                authorName = normalized.authorName,
                courseName = normalized.coAuthors,
                campusName = normalized.campusName,
                campusTemplate = LaporanPenelitianHelper.TEMPLATE_ID,
                year = normalized.year
            )
        )
        val sections = normalized.sections.mapIndexed { idx, s ->
            DocumentSection(
                id = "sec_$idx",
                chapterGroup = s.chapterGroup,
                sectionTitle = s.sectionTitle,
                content = s.content,
                orderIndex = idx.toLong(),
                completed = s.content.isNotBlank()
            )
        }
        val refs = normalized.references.mapIndexed { idx, r ->
            ReferenceItem(
                id = "ref_$idx",
                title = r.title,
                authors = r.authors,
                year = r.year,
                journalName = r.journalName,
                doi = r.doi
            )
        }

        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val docxFile = DocxExporter.export(ctx, doc, sections, refs)
        val xml = ZipFile(docxFile).use { zip ->
            zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
        }
        assertTrue(xml.contains("LAPORAN PENELITIAN"))
        assertTrue(xml.contains("Supriyanto"))
        assertTrue(xml.contains("Hoirul Ichfan"))
        assertTrue(xml.contains("TIM PENELITI:"))
        assertTrue(xml.contains("HALAMAN PENGESAHAN"))
        assertTrue(xml.contains("Anwar"))
        assertFalse(xml.contains("COVER TIM PENELITI"))
        assertFalse(xml.contains(">SKRIPSI<"))

        val pdfFile = PdfExporter.export(ctx, doc, sections, refs)
        assertTrue(pdfFile.exists() && pdfFile.readText().startsWith("%PDF-1.4"))
        assertTrue(ShadowLaporanPdfDocument.lastPassPageCount >= 11)
    }

    @org.robolectric.annotation.Implements(android.graphics.pdf.PdfDocument::class)
    class ShadowLaporanPdfDocument {
        private var pageCount = 0

        @org.robolectric.annotation.Implementation
        fun startPage(pageInfo: android.graphics.pdf.PdfDocument.PageInfo?): android.graphics.pdf.PdfDocument.Page {
            pageCount++
            val bmp = android.graphics.Bitmap.createBitmap(595, 842, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            return org.robolectric.util.ReflectionHelpers.callConstructor(
                android.graphics.pdf.PdfDocument.Page::class.java,
                org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.graphics.Canvas::class.java, canvas),
                org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.graphics.pdf.PdfDocument.PageInfo::class.java, pageInfo)
            )
        }

        @org.robolectric.annotation.Implementation
        fun finishPage(page: android.graphics.pdf.PdfDocument.Page?) {}

        @org.robolectric.annotation.Implementation
        fun writeTo(out: java.io.OutputStream) {
            lastPassPageCount = pageCount
            out.write("%PDF-1.4\n% Robolectric laporan test pages=$pageCount\n%%EOF\n".toByteArray())
        }

        @org.robolectric.annotation.Implementation
        fun close() {}

        companion object {
            var lastPassPageCount = 0
            fun reset() {
                lastPassPageCount = 0
            }
        }
    }
}
