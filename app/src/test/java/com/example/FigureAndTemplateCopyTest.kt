package com.example

import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.MakalahStructureHelper
import com.example.export.HtmlShareExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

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
    fun buildFigureSvg_generatesValidEscapedSvgWithNodes() {
        val entry = FigureHelper.parseFigureCaption("Gambar 1. Perencanaan, Riset & Publikasi <Ilmiah>")!!
        val svg = FigureHelper.buildFigureSvg(entry)
        assertTrue(svg.startsWith("<svg"))
        assertTrue(svg.endsWith("</svg>"))
        assertTrue(svg.contains("Perencanaan"))
        assertTrue(svg.contains("Riset"))
        assertTrue(svg.contains("&lt;Ilmiah&gt;"))
        assertTrue(svg.contains("fig-arrow"))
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
    fun htmlShareExporter_rendersFigureCardSvgAndDaftarGambar() {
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

                    Gambar 1. Skema Hubungan Latar Belakang, Metodologi, dan Kualitas Publikasi Ilmiah
                    Sumber: Analisis konseptual penulis berdasarkan tinjauan literatur (2023–2026).
                """.trimIndent()
            )
        )
        val outFile = HtmlShareExporter.export(context, doc, sections, emptyList())
        val html = outFile.readText(Charsets.UTF_8)
        assertTrue(html.contains("DAFTAR GAMBAR"))
        assertTrue(html.contains("""<figure class="fig-card">"""))
        assertTrue(html.contains("<svg"))
        assertTrue(html.contains("Latar Belakang"))
        assertTrue(html.contains("Sumber: Analisis konseptual penulis"))
        // Ensure Sumber line appears only once (consumed into figure caption)
        val countSrc = Regex("Sumber: Analisis konseptual penulis").findAll(html).count()
        assertEquals(1, countSrc)
        outFile.delete()
    }
}
