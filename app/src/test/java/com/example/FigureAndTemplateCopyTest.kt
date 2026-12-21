package com.example

import com.example.data.model.AbdiUnisapJournalHelper
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IchesJournalHelper
import com.example.data.model.MakalahStructureHelper
import com.example.export.AbdiUnisapDocxBuilder
import com.example.export.AbdiUnisapPdfRenderer
import com.example.export.AcademicTextFormatter
import com.example.export.BaitulHikmahDocxBuilder
import com.example.export.BaitulHikmahPdfRenderer
import com.example.export.DocxExporter
import com.example.export.HtmlShareExporter
import com.example.export.IazMakalahDocxBuilder
import com.example.export.IazMakalahPdfRenderer
import com.example.export.IchesDocxBuilder
import com.example.export.IchesPdfRenderer
import com.example.export.PdfExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FigureAndTemplateCopyTest {

    @Test
    fun parseFigureCaption_extractsLabelTitleAndConceptNodes() {
        val raw = "Gambar 1. Skema Hubungan Latar Belakang, Metodologi, dan Kualitas Publikasi Ilmiah"
        val entry = FigureHelper.parseFigureCaption(raw)
        assertNotNull(entry)
        assertEquals("Gambar 1", entry?.label)
        assertEquals("1", entry?.number)
        assertEquals(
            "Skema Hubungan Latar Belakang, Metodologi, dan Kualitas Publikasi Ilmiah",
            entry?.title
        )
        assertEquals(
            listOf("Latar Belakang", "Metodologi", "Kualitas Publikasi Ilmiah"),
            entry?.conceptNodes
        )
    }

    @Test
    fun parseFigureCaption_handlesMarkdownWrappedAndAlternateKinds() {
        val md = "**Gambar 2. Diagram Alur Pengumpulan Data dan Analisis**"
        val entry = FigureHelper.parseFigureCaption(md)
        assertNotNull(entry)
        assertEquals("Gambar 2", entry?.label)
        assertEquals(listOf("Pengumpulan Data", "Analisis"), entry?.conceptNodes)

        val en = FigureHelper.parseFigureCaption("Figure 3: Conceptual Model of Research Quality")
        assertNotNull(en)
        assertEquals("Figure 3", en?.label)

        val skema = FigureHelper.parseFigureCaption("Skema 1. Input, Proses, dan Output")
        assertNotNull(skema)
        assertEquals("Skema 1", skema?.label)
        assertEquals(listOf("Input", "Proses", "Output"), skema?.conceptNodes)
    }

    @Test
    fun consumeFigureBlock_parsesIlustrasiKonseptualArrowsAndSource() {
        val raw = """
            Paragraf pengantar.

            Gambar 1. Skema Hubungan Akad dan Potensi Penyimpangan Syariah dalam Transaksi Paylater
            (Ilustrasi Konseptual: Pengguna mengajukan limit -> Penarikan akad qardh/jual beli -> Penetapan biaya cicilan dan denda -> Potensi unsur riba dan gharar).
            Sumber: Analisis Penulis berdasarkan literatur terkait.

            Paragraf lanjutan.
        """.trimIndent()
        val blocks = AcademicTextFormatter.parseBlocks(raw)
        val consumed = FigureHelper.consumeFigureBlock(blocks, 1)
        assertNotNull(consumed)
        assertEquals(
            listOf(
                "Pengguna mengajukan limit",
                "Penarikan akad qardh/jual beli",
                "Penetapan biaya cicilan dan denda",
                "Potensi unsur riba dan gharar"
            ),
            consumed?.entry?.conceptNodes
        )
        assertEquals("Sumber: Analisis Penulis berdasarkan literatur terkait.", consumed?.sourceLine)
        assertEquals(4, consumed?.nextBlockIndex)

        val extracted = FigureHelper.extractFigures(
            listOf(
                DocumentSection(
                    id = "s1",
                    chapterGroup = "BAB II PEMBAHASAN",
                    sectionTitle = "2.1 Akad Paylater",
                    content = raw
                )
            )
        )
        assertEquals(1, extracted.size)
        assertEquals(4, extracted.first().conceptNodes.size)
        assertEquals("Sumber: Analisis Penulis berdasarkan literatur terkait.", extracted.first().sourceLine)
    }

    @Test
    fun extractFigures_attachesSourceLineAndDeduplicates() {
        val sections = listOf(
            DocumentSection(
                id = "s0",
                chapterGroup = "AWAL",
                sectionTitle = "Kata Pengantar",
                content = "Gambar 9. Harus diabaikan di halaman awal"
            ),
            DocumentSection(
                id = "s1",
                chapterGroup = "BAB II PEMBAHASAN",
                sectionTitle = "2.1 Kerangka Konseptual",
                content = """
                    Paragraf pengantar penelitian.

                    Gambar 1. Skema Hubungan Latar Belakang, Metodologi, dan Kualitas Publikasi Ilmiah
                    Sumber: Analisis konseptual penulis berdasarkan tinjauan literatur (2023–2026).

                    Gambar 1. Skema Hubungan Latar Belakang, Metodologi, dan Kualitas Publikasi Ilmiah
                """.trimIndent()
            )
        )
        val figures = FigureHelper.extractFigures(sections)
        assertEquals(1, figures.size)
        assertEquals("Gambar 1", figures.first().label)
        assertTrue(figures.first().sourceLine.startsWith("Sumber:"))
    }

    @Test
    fun buildFigureSvg_generatesValidEscapedSvgAndWrapsFourNodesWithoutTruncation() {
        val entry = FigureHelper.parseFigureCaption("Gambar 1. Perencanaan, Riset & Publikasi <Ilmiah>")!!
        val svg = FigureHelper.buildFigureSvg(entry)
        assertTrue(svg.startsWith("<svg"))
        assertTrue(svg.endsWith("</svg>"))
        assertTrue(svg.contains("Perencanaan"))
        assertTrue(svg.contains("Riset"))
        assertTrue(svg.contains("&lt;Ilmiah&gt;"))
        assertTrue(svg.contains("fig-arrow"))

        val flowEntry = entry.copy(
            conceptNodes = listOf(
                "Pengguna mengajukan limit",
                "Penarikan akad qardh/jual beli",
                "Penetapan biaya cicilan dan denda",
                "Potensi unsur riba dan gharar"
            )
        )
        val flowSvg = FigureHelper.buildFigureSvg(flowEntry)
        assertTrue(flowSvg.contains("Penarikan akad qardh/jual"))
        assertTrue(flowSvg.contains("Potensi unsur riba dan"))
    }

    @Test
    fun buildTocEntries_includesDaftarGambarOnlyWhenFiguresExist() {
        val withoutFigs = listOf(
            DocumentSection(id = "s1", chapterGroup = "BAB I PENDAHULUAN", sectionTitle = "1.1 Latar Belakang", content = "Teks biasa tanpa gambar.")
        )
        val tocNoFig = MakalahStructureHelper.buildTocEntries(withoutFigs, hasReferences = true)
        assertFalse(tocNoFig.any { it.first == "DAFTAR GAMBAR" })

        val withFigs = listOf(
            DocumentSection(
                id = "s1",
                chapterGroup = "BAB II PEMBAHASAN",
                sectionTitle = "2.1 Analisis",
                content = "Gambar 1. Skema Input, Proses, dan Output"
            )
        )
        val tocWithFig = MakalahStructureHelper.buildTocEntries(withFigs, hasReferences = true)
        assertTrue(tocWithFig.any { it.first == "DAFTAR GAMBAR" && it.second })
    }

    @Test
    fun htmlShareExporter_rendersFigureCardSvgAndConsumesFlowDescription() {
        val context = RuntimeEnvironment.getApplication()
        val doc = AcademicDocument(
            id = "doc_fig_test",
            docType = "MAKALAH",
            title = "Uji Daftar Gambar",
            campusTemplate = "SN-Dikti"
        )
        val sections = listOf(
            DocumentSection(
                id = "s1",
                chapterGroup = "BAB II PEMBAHASAN",
                sectionTitle = "2.1 Skema Konseptual",
                content = """
                    Berikut uraian singkat.

                    Gambar 1. Skema Hubungan Akad dan Potensi Penyimpangan Syariah dalam Transaksi Paylater
                    (Ilustrasi Konseptual: Pengguna mengajukan limit -> Penarikan akad qardh/jual beli -> Penetapan biaya cicilan dan denda -> Potensi unsur riba dan gharar).
                    Sumber: Analisis Penulis berdasarkan literatur terkait.
                """.trimIndent()
            )
        )
        val outFile = HtmlShareExporter.export(context, doc, sections, emptyList())
        val html = outFile.readText(Charsets.UTF_8)
        assertTrue(html.contains("DAFTAR GAMBAR"))
        assertTrue(html.contains("""<figure class="fig-card">"""))
        assertTrue(html.contains("<svg"))
        assertTrue(html.contains("Pengguna mengajukan limit"))
        assertTrue(html.contains("Potensi unsur riba dan"))
        assertFalse(html.contains("Ilustrasi Konseptual:"))
        val countSrc = Regex("Sumber: Analisis Penulis berdasarkan literatur terkait").findAll(html).count()
        assertEquals(1, countSrc)
        outFile.delete()
    }

    @Test
    @Config(sdk = [34], shadows = [ShadowFigPdfDocument::class])
    fun docxAndPdfExporters_embedVisualFiguresAndConsumeRawFlowDescription() {
        val context = RuntimeEnvironment.getApplication()
        val sections = listOf(
            DocumentSection(
                id = "s1",
                chapterGroup = IazMakalahHelper.BAB_I_GROUP,
                sectionTitle = "1.1 Latar Belakang",
                content = "Paragraf pendahuluan singkat."
            ),
            DocumentSection(
                id = "s2",
                chapterGroup = IazMakalahHelper.BAB_II_GROUP,
                sectionTitle = "2.1 Mekanisme Paylater",
                content = """
                    Penjelasan mengenai akad paylater dalam perspektif syariah.

                    Gambar 1. Skema Hubungan Akad dan Potensi Penyimpangan Syariah dalam Transaksi Paylater
                    (Ilustrasi Konseptual: Pengguna mengajukan limit -> Penarikan akad qardh/jual beli -> Penetapan biaya cicilan dan denda -> Potensi unsur riba dan gharar).
                    Sumber: Analisis Penulis berdasarkan literatur terkait.
                """.trimIndent()
            )
        )
        val iazDoc = AcademicDocument(
            id = "doc_iaz_fig",
            docType = "MAKALAH",
            title = "Transaksi Paylater dalam Perspektif Syariah",
            campusTemplate = IazMakalahHelper.TEMPLATE_ID,
            includeKataPengantar = false
        )

        val iazDocx = File(context.cacheDir, "test_iaz_fig.docx")
        IazMakalahDocxBuilder.build(context, iazDocx, iazDoc, sections, emptyList())
        ZipFile(iazDocx).use { zip ->
            val docXml = zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
            val relsXml = zip.getInputStream(zip.getEntry("word/_rels/document.xml.rels")).bufferedReader().readText()
            val ctXml = zip.getInputStream(zip.getEntry("[Content_Types].xml")).bufferedReader().readText()
            assertTrue(docXml.contains("<w:drawing>"))
            assertTrue(docXml.contains("rIdFig1"))
            assertFalse(docXml.contains("Ilustrasi Konseptual:"))
            assertTrue(relsXml.contains("media/fig_11.png"))
            assertTrue(ctXml.contains("""Extension="png""""))
            assertNotNull(zip.getEntry("word/media/fig_11.png"))
        }
        iazDocx.delete()

        val stdDoc = AcademicDocument(
            id = "doc_std_fig",
            docType = "MAKALAH",
            title = "Uji Ekspor Gambar Standar",
            campusTemplate = "SN-Dikti",
            includeKataPengantar = false
        )
        val stdDocx = DocxExporter.export(context, stdDoc, sections, emptyList())
        ZipFile(stdDocx).use { zip ->
            val docXml = zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
            assertTrue(docXml.contains("<w:drawing>"))
            assertFalse(docXml.contains("Ilustrasi Konseptual:"))
            assertNotNull(zip.getEntry("word/media/fig_11.png"))
        }
        stdDocx.delete()

        // Verify all 3 journal DOCX builders embed DrawingML diagrams and namespaces cleanly
        val jSections = listOf(
            DocumentSection(
                id = "j1",
                chapterGroup = "Pembahasan",
                sectionTitle = "2. Pembahasan",
                content = """
                    Gambar 1. Skema Hubungan Akad dan Potensi Penyimpangan Syariah dalam Transaksi Paylater
                    (Ilustrasi Konseptual: Pengguna mengajukan limit -> Penarikan akad qardh/jual beli -> Penetapan biaya cicilan dan denda -> Potensi unsur riba dan gharar).
                    Sumber: Analisis Penulis.
                """.trimIndent()
            )
        )
        listOf(
            File(context.cacheDir, "bh.docx") to { f: File ->
                BaitulHikmahDocxBuilder.build(context, f, AcademicDocument(id = "bh", docType = "JURNAL", title = "Uji BH"), jSections, emptyList())
            },
            File(context.cacheDir, "iches.docx") to { f: File ->
                IchesDocxBuilder.build(context, f, AcademicDocument(id = "ic", docType = "JURNAL", campusTemplate = IchesJournalHelper.TEMPLATE_ID, title = "Uji ICHES"), jSections, emptyList())
            },
            File(context.cacheDir, "abdi.docx") to { f: File ->
                AbdiUnisapDocxBuilder.build(context, f, AcademicDocument(id = "ab", docType = "JURNAL", campusTemplate = AbdiUnisapJournalHelper.TEMPLATE_ID, title = "Uji ABDI"), jSections, emptyList())
            }
        ).forEach { (f, builder) ->
            builder(f)
            ZipFile(f).use { zip ->
                val docXml = zip.getInputStream(zip.getEntry("word/document.xml")).bufferedReader().readText()
                val relsXml = zip.getInputStream(zip.getEntry("word/_rels/document.xml.rels")).bufferedReader().readText()
                assertTrue(docXml.contains("xmlns:wp="))
                assertTrue(docXml.contains("rIdFig1"))
                assertFalse(docXml.contains("Ilustrasi Konseptual:"))
                assertTrue(relsXml.contains("media/fig_11.png"))
                assertNotNull(zip.getEntry("word/media/fig_11.png"))
            }
            f.delete()
        }

        val iazPdf = File(context.cacheDir, "test_iaz_fig.pdf")
        IazMakalahPdfRenderer.export(context, iazPdf, iazDoc, sections, emptyList())
        assertTrue(iazPdf.exists() && iazPdf.readText().startsWith("%PDF-1.4"))
        iazPdf.delete()

        val stdPdf = PdfExporter.export(context, stdDoc, sections, emptyList())
        assertTrue(stdPdf.exists() && stdPdf.readText().startsWith("%PDF-1.4"))
        stdPdf.delete()

        val bhPdf = File(context.cacheDir, "bh.pdf")
        BaitulHikmahPdfRenderer.export(context, bhPdf, AcademicDocument(id = "bh", docType = "JURNAL", title = "Uji BH"), jSections, emptyList())
        assertTrue(bhPdf.exists() && bhPdf.readText().startsWith("%PDF-1.4"))
        bhPdf.delete()

        val ichesPdf = File(context.cacheDir, "iches.pdf")
        IchesPdfRenderer.export(context, ichesPdf, AcademicDocument(id = "ic", docType = "JURNAL", campusTemplate = IchesJournalHelper.TEMPLATE_ID, title = "Uji ICHES"), jSections, emptyList())
        assertTrue(ichesPdf.exists() && ichesPdf.readText().startsWith("%PDF-1.4"))
        ichesPdf.delete()

        val abdiPdf = File(context.cacheDir, "abdi.pdf")
        AbdiUnisapPdfRenderer.export(context, abdiPdf, AcademicDocument(id = "ab", docType = "JURNAL", campusTemplate = AbdiUnisapJournalHelper.TEMPLATE_ID, title = "Uji ABDI"), jSections, emptyList())
        assertTrue(abdiPdf.exists() && abdiPdf.readText().startsWith("%PDF-1.4"))
        abdiPdf.delete()
    }

    @org.robolectric.annotation.Implements(android.graphics.pdf.PdfDocument::class)
    class ShadowFigPdfDocument {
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
            out.write("%PDF-1.4\n% Robolectric fig test pages=$pageCount\n%%EOF\n".toByteArray())
        }

        @org.robolectric.annotation.Implementation
        fun close() {}
    }
}
