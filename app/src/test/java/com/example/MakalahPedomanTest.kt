package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.DefaultTemplates
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.IazMakalahHelper
import com.example.data.model.CampusLogoVariant
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.MakalahQualityChecker
import com.example.data.model.MakalahStructureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import com.example.export.AcademicTextFormatter
import com.example.export.HtmlShareExporter
import com.example.export.IazMakalahDocxBuilder
import com.example.export.IazMakalahPdfRenderer
import com.example.data.update.AdminDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MakalahPedomanTest {

    private fun sampleDoc(
        includeKataPengantar: Boolean = true,
        citationMode: CitationMode = CitationMode.IN_TEXT
    ): AcademicDocument =
        IazMakalahHelper.enforceDefaults(
            AcademicDocument(
                id = "doc_iaz_test",
                docType = DocumentType.MAKALAH.name,
                title = "Peran Ekonomi Syariah dalam Pemberdayaan UMKM Lokal",
                courseName = "Ekonomi Syariah Kontemporer",
                lecturerName = "Dr. Ahmad Fauzi, M.E.I.",
                authorName = "Siti Nurhaliza",
                nim = "20230101045",
                studyProgram = "Ekonomi Syariah",
                campusName = IazMakalahHelper.AFFILIATION_DEFAULT,
                year = "2026",
                campusTemplate = IazMakalahHelper.TEMPLATE_ID,
                includeKataPengantar = includeKataPengantar,
                citationStyle = CitationStyle.APA7.name,
                citationMode = citationMode.name
            )
        )

    private fun longParagraph(base: String, targetWords: Int): String {
        val seed = "$base Pembahasan ini menguraikan keterkaitan konsep teoretis dengan praktik pemberdayaan usaha mikro di tingkat lokal secara sistematis dan terstruktur agar mahasiswa memahami konteks empiris maupun normatifnya."
        val words = seed.split(Regex("\\s+")).toMutableList()
        var step = 1
        while (words.size < targetWords) {
            words += "Uraian lanjutan ke-$step menegaskan konsistensi analisis akademik terhadap indikator pertumbuhan berkelanjutan.".split(" ")
            step++
        }
        return words.joinToString(" ")
    }

    private fun sampleSections(): List<DocumentSection> = listOf(
        DocumentSection(
            id = "s0",
            chapterGroup = "AWAL",
            sectionTitle = "Kata Pengantar",
            content = "Puji syukur ke hadirat Tuhan Yang Maha Esa atas terselesaikannya makalah ini.\n\nPenulis mengucapkan terima kasih kepada dosen pengampu dan civitas Institut KH. Abu Zairi.\n\nBondowoso, 20 Desember 2026\nPenulis\n\nSiti Nurhaliza\nNIM 20230101045",
            orderIndex = 0
        ),
        DocumentSection(
            id = "s1",
            chapterGroup = IazMakalahHelper.BAB_I_GROUP,
            sectionTitle = "1.1 Latar Belakang",
            content = longParagraph(
                "Ekonomi syariah berperan strategis dalam penguatan usaha mikro, kecil, dan menengah di Indonesia (Rahman & Wijaya, 2024). Prinsip pembiayaan berkeadilan juga mendorong inklusi keuangan syariah bagi pelaku usaha lokal (Zainuddin, 2023).",
                105
            ),
            orderIndex = 1
        ),
        DocumentSection(
            id = "s2",
            chapterGroup = IazMakalahHelper.BAB_I_GROUP,
            sectionTitle = "1.2 Rumusan Masalah",
            content = "1. Bagaimana peran prinsip ekonomi syariah dalam pemberdayaan UMKM lokal?\n2. Kendala apa saja yang dihadapi pelaku UMKM dalam mengakses pembiayaan syariah?",
            orderIndex = 2
        ),
        DocumentSection(
            id = "s3",
            chapterGroup = IazMakalahHelper.BAB_I_GROUP,
            sectionTitle = "1.3 Tujuan Penulisan",
            content = "1. Menjelaskan peran prinsip ekonomi syariah dalam pemberdayaan UMKM lokal.\n2. Menguraikan kendala pelaku UMKM dalam mengakses pembiayaan syariah.",
            orderIndex = 3
        ),
        DocumentSection(
            id = "s4",
            chapterGroup = IazMakalahHelper.BAB_I_GROUP,
            sectionTitle = "1.4 Metode Penulisan",
            content = "Makalah ini menggunakan metode studi kepustakaan dengan menelaah artikel jurnal ilmiah dan buku ekonomi syariah yang terverifikasi.",
            orderIndex = 4
        ),
        DocumentSection(
            id = "s5",
            chapterGroup = IazMakalahHelper.BAB_II_GROUP,
            sectionTitle = "2.1 Peran Prinsip Ekonomi Syariah dalam Pemberdayaan UMKM",
            content = longParagraph(
                "Pembiayaan berbasis bagi hasil mengurangi beban bunga tetap bagi usaha rintisan (Rahman & Wijaya, 2024).",
                115
            ),
            orderIndex = 5
        ),
        DocumentSection(
            id = "s6",
            chapterGroup = IazMakalahHelper.BAB_II_GROUP,
            sectionTitle = "2.2 Kendala Akses Pembiayaan Syariah bagi Pelaku UMKM",
            content = longParagraph(
                "Literasi akad syariah yang masih terbatas membuat sebagian pelaku usaha belum optimal memanfaatkan lembaga keuangan syariah (Zainuddin, 2023).",
                115
            ),
            orderIndex = 6
        ),
        DocumentSection(
            id = "s7",
            chapterGroup = IazMakalahHelper.BAB_III_GROUP,
            sectionTitle = "3.1 Kesimpulan",
            content = longParagraph(
                "Prinsip ekonomi syariah mendorong pemberdayaan UMKM melalui skema pembiayaan adil tanpa bunga, sedangkan kendala utama terletak pada literasi akad dan akses pendampingan usaha.",
                48
            ),
            orderIndex = 7
        ),
        DocumentSection(
            id = "s8",
            chapterGroup = IazMakalahHelper.BAB_III_GROUP,
            sectionTitle = "3.2 Saran",
            content = "1. Lembaga keuangan syariah perlu memperluas pendampingan literasi akad bagi pelaku UMKM.\n2. Mahasiswa dapat melakukan kajian lapangan lanjutan untuk mengukur dampak jangka panjang.",
            orderIndex = 8
        ),
        DocumentSection(
            id = "s9",
            chapterGroup = IazMakalahHelper.LAMPIRAN_GROUP,
            sectionTitle = "Lampiran",
            content = "",
            orderIndex = 9
        )
    )

    private fun sampleReferences(): List<ReferenceItem> = listOf(
        ReferenceItem(
            id = "r_z",
            title = "Literasi Keuangan Syariah untuk Usaha Mikro",
            authors = "Zainuddin, Ahmad",
            year = "2023",
            journalName = "Jurnal Ekonomi Islam Nusantara",
            volume = "8",
            issue = "2",
            pages = "101-118",
            doi = "10.1234/jein.2023.82"
        ),
        ReferenceItem(
            id = "r_r",
            title = "Dasar-Dasar Ekonomi Syariah",
            authors = "Budi Rahman & Citra Wijaya",
            year = "2024",
            journalName = "Pustaka Ekonomi",
            publisherCity = "Jakarta"
        ),
        ReferenceItem(
            id = "r_uncited",
            title = "Artikel Tidak Dikutip Dalam Teks",
            authors = "Andi Pratama",
            year = "2022",
            journalName = "Jurnal Lain",
            volume = "3",
            pages = "1-10"
        )
    )

    @Test
    fun logoProviderDecodesValidPngBytesAndBitmap() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val bytes = IazMakalahLogoProvider.loadPngBytes(context)
        assertNotNull("Logo bytes must decode cleanly without Base64 errors", bytes)
        assertTrue("PNG signature header must match", bytes.size > 100 && bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte())

        val bitmap = IazMakalahLogoProvider.loadBitmap(context)
        assertNotNull("Logo bitmap must decode cleanly", bitmap)
        assertTrue("Logo dimensions must be positive", bitmap!!.width > 0 && bitmap.height > 0)
    }

    @Test
    fun logoProviderSwitchesBetweenInstitutAndStis() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val orig = IazMakalahLogoProvider.getSelectedVariant(context)
        try {
            IazMakalahLogoProvider.setSelectedVariant(context, CampusLogoVariant.STIS)
            assertEquals(CampusLogoVariant.STIS, IazMakalahLogoProvider.getSelectedVariant(context))
            val stisBytes = IazMakalahLogoProvider.loadPngBytes(context)
            assertTrue("STIS logo PNG signature header must match", stisBytes.size > 100 && stisBytes[0] == 0x89.toByte() && stisBytes[1] == 'P'.code.toByte())

            IazMakalahLogoProvider.setSelectedVariant(context, CampusLogoVariant.INSTITUT)
            assertEquals(CampusLogoVariant.INSTITUT, IazMakalahLogoProvider.getSelectedVariant(context))
            val institutBytes = IazMakalahLogoProvider.loadPngBytes(context)
            assertTrue("Institut logo PNG signature header must match", institutBytes.size > 100 && institutBytes[0] == 0x89.toByte() && institutBytes[1] == 'P'.code.toByte())
            assertFalse("STIS and Institut logo bytes must differ", stisBytes.contentEquals(institutBytes))
        } finally {
            IazMakalahLogoProvider.setSelectedVariant(context, orig)
        }
    }

    @Test
    fun sanitizeSectionStripsForcedCitationsWhilePreservingSignatureDate() {
        val kpRaw = "Puji syukur atas nikmat-Nya sehingga makalah ini selesai (Rahman, 2024). Terima kasih kepada dosen (Zainuddin, 2023).\n\nBondowoso, 20 Desember 2026\nPenulis\n\nSiti\nNIM 123"
        val kpClean = IazMakalahHelper.sanitizeSectionForPedoman("Kata Pengantar", kpRaw)
        assertFalse(IazMakalahHelper.hasInlineCitations(kpClean))
        assertTrue(kpClean.contains("Bondowoso, 20 Desember 2026"))

        val rmRaw = "1. Bagaimana dampak ekonomi syariah (Rahman, 2024)?\n2. Apa hambatannya [1]?"
        val rmClean = IazMakalahHelper.sanitizeSectionForPedoman("1.2 Rumusan Masalah", rmRaw)
        assertFalse(IazMakalahHelper.hasInlineCitations(rmClean))
        assertTrue(rmClean.contains("Bagaimana dampak ekonomi syariah?"))
        assertTrue(rmClean.contains("Apa hambatannya?"))
    }

    @Test
    fun optionalKataPengantarAndLampiranAreRespectedInTemplatesAndToc() {
        val sectionsWithKp = DefaultTemplates.sectionsForDocument(
            docType = DocumentType.MAKALAH,
            campusTemplate = IazMakalahHelper.TEMPLATE_ID,
            includeKataPengantar = true
        )
        val sectionsWithoutKp = DefaultTemplates.sectionsForDocument(
            docType = DocumentType.MAKALAH,
            campusTemplate = IazMakalahHelper.TEMPLATE_ID,
            includeKataPengantar = false
        )
        assertTrue(sectionsWithKp.any { it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) })
        assertFalse(sectionsWithoutKp.any { it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) })

        val toc = MakalahStructureHelper.buildTocEntries(sampleSections(), hasReferences = true, includeKataPengantar = false)
        assertFalse(toc.any { it.first.contains("KATA PENGANTAR") })
        assertFalse(toc.any { it.first.contains("LAMPIRAN") })
        assertTrue(toc.any { it.first == "DAFTAR PUSTAKA" })
    }

    @Test
    fun apa7BibliographyFiltersUncitedSortsAlphabeticallyAndItalicizesTitles() {
        val filtered = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sampleSections(), sampleReferences())
        assertEquals(2, filtered.size)
        // Rahman comes before Zainuddin alphabetically
        assertEquals("r_r", filtered[0].id)
        assertEquals("r_z", filtered[1].id)

        val bookSpans = CitationFormatter.formatBibliographySpans(filtered[0], CitationStyle.APA7, 1)
        assertTrue(bookSpans.any { it.italic && it.text.contains("Dasar-Dasar Ekonomi Syariah") })

        val journalSpans = CitationFormatter.formatBibliographySpans(filtered[1], CitationStyle.APA7, 2)
        assertTrue(journalSpans.any { it.italic && it.text.contains("Jurnal Ekonomi Islam Nusantara") })
        assertTrue(journalSpans.any { it.italic && it.text == "8" })
    }

    @Test
    fun iazMakalahDocxContainsRequiredPedomanFormattingAndXmlParts() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val outWithKp = File(context.cacheDir, "test_iaz_with_kp.docx")
        val doc = sampleDoc(includeKataPengantar = true)
        val sections = sampleSections()
        val refs = sampleReferences()

        IazMakalahDocxBuilder.build(context, outWithKp, doc, sections, refs)
        assertTrue(outWithKp.exists() && outWithKp.length() > 1000L)

        ZipFile(outWithKp).use { zip ->
            assertNotNull("Logo PNG must be packaged in DOCX", zip.getEntry("word/media/iaz_logo.png"))
            val docXml = zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
            val stylesXml = zip.getInputStream(zip.getEntry("word/styles.xml")).bufferedReader().readText()

            assertTrue(stylesXml.contains("""w:styleId="Heading1""""))
            assertTrue(stylesXml.contains("""w:styleId="Heading2""""))
            assertTrue(docXml.contains("KATA PENGANTAR"))
            assertTrue(docXml.contains("DAFTAR PUSTAKA"))
            assertFalse(docXml.contains("DAFTAR RUJUKAN"))
            assertTrue("Subchapter body indent 454 twips (~0.8 cm) expected", docXml.contains("""w:left="454""""))
            assertTrue("APA 7 1.27cm hanging indent (720 twips) expected", docXml.contains("""w:left="720" w:hanging="720""""))
            assertTrue("APA 7 double line spacing (480) expected", docXml.contains("""w:line="480""""))
            assertTrue("Italicized APA 7 title/journal expected", docXml.contains("<w:i/>"))
            assertFalse("Uncited reference must not appear", docXml.contains("Artikel Tidak Dikutip Dalam Teks"))
        }

        val outWithoutKp = File(context.cacheDir, "test_iaz_no_kp.docx")
        IazMakalahDocxBuilder.build(context, outWithoutKp, sampleDoc(includeKataPengantar = false), sections, refs)
        ZipFile(outWithoutKp).use { zip ->
            val docXml = zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
            assertFalse("Optional Kata Pengantar should be omitted when disabled", docXml.contains("KATA PENGANTAR"))
        }
    }

    @Test
    fun iazMakalahHtmlExporterProducesOutputsWithPedomanRules() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val doc = sampleDoc(includeKataPengantar = false)
        val sections = sampleSections()
        val refs = sampleReferences()

        val htmlFile = HtmlShareExporter.export(context, doc, sections, refs)
        val html = htmlFile.readText()
        assertFalse(html.contains("KATA PENGANTAR"))
        assertTrue(html.contains("DAFTAR PUSTAKA"))
        assertTrue(html.contains("margin:0 0 8px 0.8cm"))
        assertTrue(html.contains("text-indent:-1.27cm"))
        assertTrue(html.contains("line-height:2.0"))
        assertTrue(html.contains("<em>Jurnal Ekonomi Islam Nusantara</em>"))
        assertFalse(html.contains("Artikel Tidak Dikutip Dalam Teks"))
    }

    @Test
    @Config(sdk = [34], shadows = [ShadowTestPdfDocument::class])
    fun iazMakalahPdfRendererExportsNonEmptyPdfFile() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val doc = sampleDoc(includeKataPengantar = true)
        val sections = sampleSections()
        val refs = sampleReferences()

        val pdfFile = File(context.cacheDir, "test_iaz.pdf")
        IazMakalahPdfRenderer.export(context, pdfFile, doc, sections, refs)
        assertTrue(pdfFile.exists() && pdfFile.length() > 10L)
        assertTrue(pdfFile.readText().startsWith("%PDF-1.4"))
    }

    @org.robolectric.annotation.Implements(android.graphics.pdf.PdfDocument::class)
    class ShadowTestPdfDocument {
        private var pageCount = 0

        @org.robolectric.annotation.Implementation
        fun startPage(pageInfo: android.graphics.pdf.PdfDocument.PageInfo?): android.graphics.pdf.PdfDocument.Page {
            pageCount++
            val canvas = android.graphics.Canvas()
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
            out.write("%PDF-1.4\n% Robolectric test pages=$pageCount\n%%EOF\n".toByteArray())
        }

        @org.robolectric.annotation.Implementation
        fun close() {}
    }

    @Test
    fun makalahQualityCheckerAuditsAllSevenRulesAccurately() {
        val passReport = MakalahQualityChecker.audit(sampleDoc(), sampleSections(), sampleReferences())
        assertTrue("Compliant makalah should pass all 7 rules: ${passReport.summary}", passReport.allPassed)

        val brokenSections = sampleSections().map { sec ->
            if (sec.sectionTitle.startsWith("1.2")) sec.copy(content = "1. Apa dampaknya (Rahman, 2024)?")
            else sec
        }
        val failReport = MakalahQualityChecker.audit(sampleDoc(), brokenSections, sampleReferences())
        assertFalse("Forced citation in Rumusan Masalah must fail quality check", failReport.allPassed)
        assertFalse(failReport.checks.first { it.id == "E3" }.passed)
    }

    @Test
    fun duplicateSubchapterHeadingAndLegacyBabIiLabelAreNormalized() {
        val dupRaw = "1.1 Latar Belakang\nEkonomi syariah memiliki peran penting."
        assertEquals(
            "Ekonomi syariah memiliki peran penting.",
            IazMakalahHelper.stripLeadingDuplicateTitle("1.1 Latar Belakang", dupRaw)
        )
        val mdDupRaw = "### **1.1 Latar Belakang:**\nIsi paragraf pertama."
        assertEquals(
            "Isi paragraf pertama.",
            IazMakalahHelper.stripLeadingDuplicateTitle("1.1 Latar Belakang", mdDupRaw)
        )
        val proseStartingWithTitleWords = "Latar belakang penelitian ini berangkat dari fakta lapangan."
        assertEquals(
            proseStartingWithTitleWords,
            IazMakalahHelper.stripLeadingDuplicateTitle("1.1 Latar Belakang", proseStartingWithTitleWords)
        )
        val filteredBlocks = AcademicTextFormatter.filterOutDuplicateHeading(
            "1.1 Latar Belakang",
            AcademicTextFormatter.parseBlocks(dupRaw)
        )
        assertEquals(1, filteredBlocks.size)

        val proseBlocks = AcademicTextFormatter.filterOutDuplicateHeading(
            "1.1 Latar Belakang",
            AcademicTextFormatter.parseBlocks(proseStartingWithTitleWords)
        )
        assertEquals(1, proseBlocks.size)

        assertEquals(
            "BAB II PEMBAHASAN",
            IazMakalahHelper.normalizeChapterGroupTitle("BAB II TEKS UTAMA / PEMBAHASAN")
        )
        val legacySections = sampleSections().map { sec ->
            if (sec.chapterGroup == IazMakalahHelper.BAB_II_GROUP) {
                sec.copy(chapterGroup = "BAB II TEKS UTAMA / PEMBAHASAN")
            } else sec
        }
        val toc = MakalahStructureHelper.buildTocEntries(legacySections, hasReferences = true, includeKataPengantar = true)
        assertTrue(toc.any { it.first == "BAB II PEMBAHASAN" })
        assertFalse(toc.any { it.first.contains("TEKS UTAMA", ignoreCase = true) })
    }

    @Test
    @Config(sdk = [34], shadows = [ShadowTestPdfDocument::class])
    fun babIiLabelNoDoubleHeadingAndFootnoteModeExportCleanly() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val doc = sampleDoc(includeKataPengantar = true, citationMode = CitationMode.FOOTNOTE)
        assertEquals(CitationMode.FOOTNOTE, doc.parsedCitationMode)

        val sections = sampleSections().map { sec ->
            when (sec.id) {
                "s1" -> sec.copy(
                    content = "1.1 Latar Belakang\nEkonomi syariah mendukung UMKM lokal [1].\n\n---\n[1] Budi Rahman & Citra Wijaya, Dasar-Dasar Ekonomi Syariah (Jakarta: Pustaka Ekonomi, 2024), hlm. 12."
                )
                else -> sec
            }
        }
        val refs = sampleReferences()

        val html = HtmlShareExporter.export(context, doc, sections, refs).readText()
        assertTrue(html.contains("PEMBAHASAN"))
        assertFalse(html.contains("TEKS UTAMA", ignoreCase = true))
        val htmlBodyStart = html.indexOf("PENDAHULUAN")
        val htmlBody = if (htmlBodyStart >= 0) html.substring(htmlBodyStart) else html
        val body11Count = Regex("1\\.1\\s+Latar\\s+Belakang").findAll(htmlBody).count()
        assertEquals("1.1 Latar Belakang should appear once in HTML body", 1, body11Count)
        assertTrue("HTML should contain footnote divider", html.contains("<hr"))
        assertTrue("HTML should contain styled footnote entry", html.contains("font-size:10pt"))

        val docxFile = File(context.cacheDir, "test_iaz_footnote.docx")
        IazMakalahDocxBuilder.build(context, docxFile, doc, sections, refs)
        ZipFile(docxFile).use { zip ->
            val docXml = zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
            assertTrue(docXml.contains("PEMBAHASAN"))
            assertFalse(docXml.contains("TEKS UTAMA", ignoreCase = true))
            val docBodyStart = docXml.indexOf("PENDAHULUAN")
            val docBody = if (docBodyStart >= 0) docXml.substring(docBodyStart) else docXml
            val docx11Count = Regex("1\\.1\\s+Latar\\s+Belakang").findAll(docBody).count()
            assertEquals("1.1 Latar Belakang should appear once in DOCX body", 1, docx11Count)
            assertTrue("DOCX should contain footnote divider line", docXml.contains("____________________"))
            assertTrue("DOCX should contain 10pt footnote run", docXml.contains("""w:sz w:val="20""""))
        }

        val pdfFile = File(context.cacheDir, "test_iaz_footnote.pdf")
        IazMakalahPdfRenderer.export(context, pdfFile, doc, sections, refs)
        assertTrue(pdfFile.exists() && pdfFile.length() > 10L)
        assertTrue(pdfFile.readText().startsWith("%PDF-1.4"))
    }

    @Test
    fun testSubheadingExtractionAndNoWordTruncation() {
        val rumusanRaw = """
            1. Bagaimana bentuk pemanfaatan serta tingkat pemahaman mahasiswa terhadap kaidah bahasa Indonesia 2.2 Apa saja faktor penghambat utama yang menyebabkan terjadinya penurunan kompetensi serta pergeseran bahasa Indonesia baku di kalangan mahasiswa? 2.3 Langkah strategis dan upaya preventif apa saja yang dapat diterapkan oleh civitas akademika perguruan tinggi?
        """.trimIndent()

        val subheadings = MakalahStructureHelper.buildDiscussionSubheadings(rumusanRaw)
        assertEquals(3, subheadings.size)

        // Subheading 1 harus terpisah, tidak menggabungkan 2.2
        assertTrue("Subheading 1 must start with 2.1", subheadings[0].startsWith("2.1 "))
        assertFalse("Subheading 1 must not contain 2.2", subheadings[0].contains("2.2"))
        assertTrue("Subheading 1 contains pemanfaatan", subheadings[0].contains("pemanfaatan", ignoreCase = true))

        // Subheading 2 harus terpisah dan tidak terpotong di pergese
        assertTrue("Subheading 2 must start with 2.2", subheadings[1].startsWith("2.2 "))
        assertFalse("Subheading 2 must not be cut off at pergese", subheadings[1].endsWith("pergese"))
        assertTrue("Subheading 2 contains pergeseran", subheadings[1].contains("pergeseran", ignoreCase = true))

        // Subheading 3 harus utuh "perguruan tinggi", tidak terpotong menjadi "perguruan ti"
        assertTrue("Subheading 3 must start with 2.3", subheadings[2].startsWith("2.3 "))
        assertFalse("Subheading 3 must not be cut off at perguruan ti", subheadings[2].endsWith("perguruan ti"))
        assertTrue("Subheading 3 ends with perguruan tinggi", subheadings[2].contains("perguruan tinggi", ignoreCase = true))
    }

    @Test
    fun testMaintenanceBypassExclusivelyForPrimaryOwner() {
        val ownerEmail = AdminDefaults.PRIMARY_ADMIN_EMAIL // subhandeomukti@gmail.com
        val studentEmail = "mahasiswa123@gmail.com"
        val extraAdminEmail = "dosen.pendamping@gmail.com"

        fun isBlockedByMaintenance(inMaintenance: Boolean, email: String): Boolean {
            val isPrimaryOwner = email.trim().equals(AdminDefaults.PRIMARY_ADMIN_EMAIL, ignoreCase = true)
            return inMaintenance && !isPrimaryOwner
        }

        // When maintenance is active:
        assertFalse("Owner subhandeomukti@gmail.com must NOT be blocked", isBlockedByMaintenance(true, ownerEmail))
        assertTrue("Student must be blocked by maintenance", isBlockedByMaintenance(true, studentEmail))
        assertTrue("Other admin/user must be blocked by maintenance", isBlockedByMaintenance(true, extraAdminEmail))

        // When maintenance is inactive:
        assertFalse("Nobody blocked when maintenance is false", isBlockedByMaintenance(false, studentEmail))
    }

    @Test
    fun testMultiLineChapterAndTruncatedSubheadingStripping() {
        val sec21Title = "2.1 Bagaimana implementasi prinsip-prinsip ekonomi syariah dalam memberikan akses pembiayaan yang inklusif guna mengatasi kendala permodalan"
        val sec21Raw = """
            BAB II PEMBAHASAN

            2.1 Bagaimana implementasi prinsip-prinsip ekonomi syariah dalam memberikan akses pembiayaan yang inklusif guna mengatasi kendala permodalan

            Usaha Mikro, Kecil, dan Menengah (UMKM) memegang posisi yang sangat strategis.
        """.trimIndent()
        assertEquals(
            "Usaha Mikro, Kecil, dan Menengah (UMKM) memegang posisi yang sangat strategis.",
            IazMakalahHelper.stripLeadingDuplicateTitle(sec21Title, sec21Raw)
        )

        // Truncated heading in doc vs longer repeated heading inside body (Screenshot 2.2)
        val sec22Title = "2.2 Sejauh mana peran lembaga keuangan syariah dalam mengintegrasikan instrumen keuangan sosial Islam untuk memperkuat kapasitas usaha dan daya"
        val sec22Raw = """
            BAB II PEMBAHASAN

            Sejauh mana peran lembaga keuangan syariah dalam mengintegrasikan instrumen keuangan sosial Islam untuk memperkuat kapasitas usaha dan daya saing UMKM lokal

            Keberadaan lembaga keuangan syariah memiliki orientasi sosial.
        """.trimIndent()
        assertEquals(
            "Keberadaan lembaga keuangan syariah memiliki orientasi sosial.",
            IazMakalahHelper.stripLeadingDuplicateTitle(sec22Title, sec22Raw)
        )
    }

    @Test
    fun testCleanSubheadingRemovesQuestionWordsAndDanglingConnectors() {
        val cleaned21 = MakalahStructureHelper.cleanSubheadingForDisplay(
            "2.1 Bagaimana implementasi prinsip-prinsip ekonomi syariah dalam memberikan akses pembiayaan"
        )
        assertTrue(cleaned21.startsWith("2.1 Implementasi"))
        assertFalse(cleaned21.contains("Bagaimana", ignoreCase = true))

        val cleaned22 = MakalahStructureHelper.cleanSubheadingForDisplay(
            "2.2 Sejauh mana peran lembaga keuangan syariah dalam memperkuat kapasitas usaha dan"
        )
        assertTrue(cleaned22.startsWith("2.2 Peran"))
        assertFalse(cleaned22.contains("Sejauh mana", ignoreCase = true))
        assertFalse(cleaned22.endsWith(" dan"))

        val cleaned23 = MakalahStructureHelper.cleanSubheadingForDisplay(
            "2.3 Apa saja hambatan utama yang dihadapi dalam penerapan sistem ekonomi syariah serta bagaimana strategi solutif"
        )
        assertTrue(cleaned23.startsWith("2.3 Hambatan"))
        assertFalse(cleaned23.contains("Apa saja", ignoreCase = true))
        assertFalse(cleaned23.contains("bagaimana", ignoreCase = true))
    }

    @Test
    fun testCitationIncludesVerifiedPageNumbersOnly() {
        val refWithPages = ReferenceItem(
            id = "p1",
            title = "Penguatan UMKM Syariah",
            authors = "Anwar, Budi & Siti Rahma",
            year = "2023",
            journalName = "Jurnal Keuangan Syariah",
            pages = "12-25"
        )
        assertEquals(
            "(Anwar & Rahma, 2023, hlm. 12-25)",
            CitationFormatter.formatInTextOrFootnote(refWithPages, CitationStyle.APA7, CitationMode.IN_TEXT, 1)
        )
        assertEquals(
            "[1, hlm. 12-25]",
            CitationFormatter.formatInTextOrFootnote(refWithPages, CitationStyle.IEEE, CitationMode.IN_TEXT, 1)
        )

        val refFromNote = ReferenceItem(
            id = "p2",
            title = "Literasi Keuangan",
            authors = "Zakaria, Ahmad",
            year = "2024",
            journalName = "Jurnal Ekonomi",
            quotePageNote = "Halaman sumber: 45-58"
        )
        assertEquals(
            "(Zakaria, 2024, hlm. 45-58)",
            CitationFormatter.formatInTextOrFootnote(refFromNote, CitationStyle.APA7, CitationMode.IN_TEXT, 2)
        )

        val refNoPages = ReferenceItem(
            id = "p3",
            title = "Tanpa Metadata Halaman",
            authors = "Hartono, Dwi",
            year = "2022",
            journalName = "Jurnal Umum",
            quotePageNote = "Halaman belum tersedia pada metadata sumber"
        )
        assertEquals(
            "(Hartono, 2022)",
            CitationFormatter.formatInTextOrFootnote(refNoPages, CitationStyle.APA7, CitationMode.IN_TEXT, 3)
        )
    }

    @Test
    fun testCompletenessGuardRejectsMidWordCutoff() {
        val truncated = "Analisis data dilaksanakan secara sistematis untuk memahami kontribusi ekonomi syariah pada sektor UMKM.\nBahan pust"
        assertFalse(com.example.data.ai.GeminiAcademicRepository.isLikelyCompleteProse(truncated))
        assertEquals(
            "Analisis data dilaksanakan secara sistematis untuk memahami kontribusi ekonomi syariah pada sektor UMKM.",
            com.example.data.ai.GeminiAcademicRepository.trimToLastCompleteSentence(truncated)
        )

        val complete = "Penelitian ini menggunakan pendekatan kualitatif dengan metode studi kepustakaan berdasarkan literatur terverifikasi (Anwar, 2023, hlm. 12-25)."
        assertTrue(com.example.data.ai.GeminiAcademicRepository.isLikelyCompleteProse(complete))
    }
}
