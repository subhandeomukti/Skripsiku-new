package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.data.model.GuidanceStatus
import com.example.data.model.PresentationSlide
import com.example.data.model.RoomType
import com.example.data.model.SlideTemplateStyle
import com.example.data.model.StudentDeckPurpose
import com.example.data.model.UserRole
import com.example.export.SlideDeckExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClassroomAndPptxTest {

    @Test
    fun `PresentationSlide encode and decode preserves structure and escapes`() {
        val slides = listOf(
            PresentationSlide(
                slideNumber = 1,
                layoutType = SlideTemplateStyle.TUJUAN_BELAJAR.name,
                title = "Metodologi & Etika Riset",
                bullets = listOf("Memahami desain penelitian", "Menguji validitas <instrumen>"),
                speakerNotes = "Jelaskan contoh kasus lapangan."
            ),
            PresentationSlide(
                slideNumber = 2,
                layoutType = SlideTemplateStyle.KUIS.name,
                title = "Kuis Formatif Pertemuan 2",
                bullets = listOf("Apa perbedaan data primer & sekunder?", "Sebutkan teknik triangulasi!"),
                speakerNotes = ""
            )
        )
        val encoded = PresentationSlide.encodeList(slides)
        val decoded = PresentationSlide.decodeList(encoded)
        assertEquals(2, decoded.size)
        assertEquals(SlideTemplateStyle.TUJUAN_BELAJAR, decoded[0].parsedLayout)
        assertEquals("Metodologi & Etika Riset", decoded[0].title)
        assertEquals(2, decoded[0].bullets.size)
        assertEquals("Jelaskan contoh kasus lapangan.", decoded[0].speakerNotes)
        assertEquals(SlideTemplateStyle.KUIS, decoded[1].parsedLayout)
    }

    @Test
    fun `Classroom enums fallback cleanly on unknown values`() {
        assertTrue(UserRole.ADMIN.isDosenOrAdmin)
        assertTrue(UserRole.DOSEN.isDosenOrAdmin)
        assertFalse(UserRole.MAHASISWA.isDosenOrAdmin)

        assertEquals(SlideTemplateStyle.STUDI_KASUS, SlideTemplateStyle.fromRaw("studi_kasus"))
        assertEquals(SlideTemplateStyle.CAMPURAN, SlideTemplateStyle.fromRaw("UNKNOWN_STYLE"))
        assertEquals(StudentDeckPurpose.SIDANG, StudentDeckPurpose.fromRaw("SIDANG"))
        assertEquals(StudentDeckPurpose.SEMPRO, StudentDeckPurpose.fromRaw("INVALID"))
        assertEquals(RoomType.BIMBINGAN, RoomType.fromRaw("bimbingan"))
        assertEquals(GuidanceStatus.ACC, GuidanceStatus.fromRaw("ACC"))
    }

    @Test
    fun `SlideDeckExporter exports valid OOXML pptx with notes and XML escaping`() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val slides = listOf(
            PresentationSlide(
                slideNumber = 1,
                layoutType = SlideTemplateStyle.POIN_KONSEP.name,
                title = "Hukum & Ekonomi <Syariah>",
                bullets = listOf("Prinsip 'keadilan' & transparansi", "Larangan riba & gharar"),
                speakerNotes = "Catatan dosen: bahas fatwa DSN-MUI."
            ),
            PresentationSlide(
                slideNumber = 2,
                layoutType = SlideTemplateStyle.RINGKASAN.name,
                title = "Penutup Pertemuan 1",
                bullets = listOf("Tugas ringkasan 2 jurnal"),
                speakerNotes = ""
            )
        )

        val pptxFile = SlideDeckExporter.exportPptx(
            context = ctx,
            deckTitle = "Kuliah Ekonomi Syariah P1",
            subtitleOrAuthor = "Dr. Ahmad Fauzi, M.E.I.",
            slides = slides
        )
        assertTrue(pptxFile.exists() && pptxFile.length() > 1500L)

        ZipFile(pptxFile).use { zip ->
            assertNotNull(zip.getEntry("[Content_Types].xml"))
            assertNotNull(zip.getEntry("ppt/presentation.xml"))
            assertNotNull(zip.getEntry("ppt/slides/slide1.xml"))
            assertNotNull(zip.getEntry("ppt/slides/slide2.xml"))
            assertNotNull(zip.getEntry("ppt/notesSlides/notesSlide1.xml"))

            val slide1Xml = zip.getInputStream(zip.getEntry("ppt/slides/slide1.xml")).bufferedReader().readText()
            assertTrue(slide1Xml.contains("Hukum &amp; Ekonomi &lt;Syariah&gt;"))
            assertTrue(slide1Xml.contains("Prinsip &apos;keadilan&apos; &amp; transparansi"))

            val notes1Xml = zip.getInputStream(zip.getEntry("ppt/notesSlides/notesSlide1.xml")).bufferedReader().readText()
            assertTrue(notes1Xml.contains("bahas fatwa DSN-MUI"))
        }
    }

    @Test
    @Config(sdk = [34], shadows = [ShadowClassroomPdfDocument::class])
    fun `SlideDeckExporter exports multi-page 16by9 PDF`() {
        ShadowClassroomPdfDocument.reset()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val slides = listOf(
            PresentationSlide(1, SlideTemplateStyle.TUJUAN_BELAJAR.name, "Slide 1", listOf("Poin A", "Poin B")),
            PresentationSlide(2, SlideTemplateStyle.POIN_KONSEP.name, "Slide 2", listOf("Poin C")),
            PresentationSlide(3, SlideTemplateStyle.RINGKASAN.name, "Slide 3", listOf("Simpulan"))
        )

        val pdfFile = SlideDeckExporter.exportSlidesPdf(
            context = ctx,
            deckTitle = "Bahan Ajar Pertemuan 3",
            subtitleOrAuthor = "Dosen Pengampu",
            slides = slides
        )
        assertTrue(pdfFile.exists() && pdfFile.readText().startsWith("%PDF-1.4"))
        assertEquals(3, ShadowClassroomPdfDocument.renderedPageCount)
    }

    @Test
    fun `SlideDeckExporter parses custom pptx template theme and applies it on export`() {
        val baos = java.io.ByteArrayOutputStream()
        java.util.zip.ZipOutputStream(baos).use { zip ->
            val themeXml = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="KampusBiru">
                  <a:themeElements>
                    <a:clrScheme name="KampusBiru">
                      <a:dk1><a:srgbClr val="102A43"/></a:dk1>
                      <a:lt1><a:srgbClr val="FFFFFF"/></a:lt1>
                      <a:dk2><a:srgbClr val="0B3D91"/></a:dk2>
                      <a:lt2><a:srgbClr val="F0F4F8"/></a:lt2>
                      <a:accent1><a:srgbClr val="D97706"/></a:accent1>
                      <a:accent2><a:srgbClr val="0284C7"/></a:accent2>
                    </a:clrScheme>
                    <a:fontScheme name="KampusFonts">
                      <a:majorFont><a:latin typeface="Georgia"/></a:majorFont>
                      <a:minorFont><a:latin typeface="Calibri"/></a:minorFont>
                    </a:fontScheme>
                  </a:themeElements>
                </a:theme>
            """.trimIndent()
            zip.putNextEntry(java.util.zip.ZipEntry("ppt/theme/theme1.xml"))
            zip.write(themeXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val parsed = SlideDeckExporter.parseThemeFromPptxBytes(baos.toByteArray(), "Template_Sidang_Kampus.pptx")
        assertNotNull(parsed)
        assertEquals("Template_Sidang_Kampus", parsed!!.templateName)
        assertEquals("0B3D91", parsed.headerBgHex)
        assertEquals("D97706", parsed.accentHex)
        assertEquals("F0F4F8", parsed.slideBgHex)
        assertEquals("Georgia", parsed.fontFamily)
        assertTrue(parsed.isCustom)

        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val outFile = SlideDeckExporter.exportPptx(
            context = ctx,
            deckTitle = "Sempro Mahasiswa",
            subtitleOrAuthor = "Subhan",
            slides = listOf(PresentationSlide(1, SlideTemplateStyle.POIN_KONSEP.name, "Latar Belakang", listOf("Poin utama"))),
            theme = parsed
        )
        ZipFile(outFile).use { zip ->
            val slideXml = zip.getInputStream(zip.getEntry("ppt/slides/slide1.xml")).bufferedReader().readText()
            assertTrue(slideXml.contains("0B3D91"))
            assertTrue(slideXml.contains("D97706"))
            assertTrue(slideXml.contains("typeface=\"Georgia\""))
        }
    }

    @org.robolectric.annotation.Implements(android.graphics.pdf.PdfDocument::class)
    class ShadowClassroomPdfDocument {
        private var pageCount = 0

        @org.robolectric.annotation.Implementation
        fun startPage(pageInfo: android.graphics.pdf.PdfDocument.PageInfo?): android.graphics.pdf.PdfDocument.Page {
            pageCount++
            val bmp = android.graphics.Bitmap.createBitmap(960, 540, android.graphics.Bitmap.Config.ARGB_8888)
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
            renderedPageCount = pageCount
            out.write("%PDF-1.4\n% Robolectric classroom slide test pages=$pageCount\n%%EOF\n".toByteArray())
        }

        @org.robolectric.annotation.Implementation
        fun close() {}

        companion object {
            var renderedPageCount = 0
            fun reset() {
                renderedPageCount = 0
            }
        }
    }
}
