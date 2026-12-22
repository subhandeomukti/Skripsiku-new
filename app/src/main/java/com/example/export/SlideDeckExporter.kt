package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.PresentationSlide
import com.example.data.model.SlideTemplateStyle
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Mengekspor deck presentasi akademik menjadi:
 * 1. PowerPoint (.pptx) OOXML 16:9 standar yang kompatibel dengan PowerPoint & Google Slides.
 * 2. PDF 16:9 Landscape (960 x 540 pt) sebagai fallback aman di web/HP tanpa kehilangan tata letak.
 */
object SlideDeckExporter {

    private const val PDF_SLIDE_W = 960
    private const val PDF_SLIDE_H = 540

    fun exportPptx(
        context: Context,
        deckTitle: String,
        subtitleOrAuthor: String,
        slides: List<PresentationSlide>
    ): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = sanitizeFilename(deckTitle.ifBlank { "SkripsiKu_Presentasi" })
        val outFile = File(outDir, "${safeName}_Slide.pptx")
        val normalizedSlides = slides.ifEmpty {
            listOf(
                PresentationSlide(
                    slideNumber = 1,
                    layoutType = SlideTemplateStyle.TUJUAN_BELAJAR.name,
                    title = deckTitle.ifBlank { "Presentasi Akademik SkripsiKu" },
                    bullets = listOf(subtitleOrAuthor.ifBlank { "Materi Pembelajaran SkripsiKu" })
                )
            )
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", buildContentTypesXml(normalizedSlides.size))
            writeZipEntry(zip, "_rels/.rels", ROOT_RELS_XML)
            writeZipEntry(zip, "docProps/core.xml", buildCorePropsXml(deckTitle, subtitleOrAuthor))
            writeZipEntry(zip, "docProps/app.xml", buildAppPropsXml(normalizedSlides.size))
            writeZipEntry(zip, "ppt/presentation.xml", buildPresentationXml(normalizedSlides.size))
            writeZipEntry(zip, "ppt/_rels/presentation.xml.rels", buildPresentationRelsXml(normalizedSlides.size))
            writeZipEntry(zip, "ppt/theme/theme1.xml", THEME_XML)
            writeZipEntry(zip, "ppt/slideMasters/slideMaster1.xml", SLIDE_MASTER_XML)
            writeZipEntry(zip, "ppt/slideMasters/_rels/slideMaster1.xml.rels", SLIDE_MASTER_RELS_XML)
            writeZipEntry(zip, "ppt/slideLayouts/slideLayout1.xml", SLIDE_LAYOUT_XML)
            writeZipEntry(zip, "ppt/slideLayouts/_rels/slideLayout1.xml.rels", SLIDE_LAYOUT_RELS_XML)

            normalizedSlides.forEachIndexed { idx, slide ->
                val slideNo = idx + 1
                writeZipEntry(
                    zip,
                    "ppt/slides/slide$slideNo.xml",
                    buildSlideXml(
                        slide = slide,
                        slideNumber = slideNo,
                        totalSlides = normalizedSlides.size,
                        footerCourse = subtitleOrAuthor.ifBlank { deckTitle }
                    )
                )
                writeZipEntry(
                    zip,
                    "ppt/slides/_rels/slide$slideNo.xml.rels",
                    buildSlideRelsXml(includeNotes = slide.speakerNotes.isNotBlank(), slideNumber = slideNo)
                )
                if (slide.speakerNotes.isNotBlank()) {
                    writeZipEntry(
                        zip,
                        "ppt/notesSlides/notesSlide$slideNo.xml",
                        buildNotesSlideXml(slide.speakerNotes, slideNo)
                    )
                    writeZipEntry(
                        zip,
                        "ppt/notesSlides/_rels/notesSlide$slideNo.xml.rels",
                        buildNotesSlideRelsXml(slideNo)
                    )
                }
            }
        }
        return outFile
    }

    fun exportSlidesPdf(
        context: Context,
        deckTitle: String,
        subtitleOrAuthor: String,
        slides: List<PresentationSlide>
    ): File {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = sanitizeFilename(deckTitle.ifBlank { "SkripsiKu_Presentasi" })
        val outFile = File(outDir, "${safeName}_Slide.pdf")
        val normalizedSlides = slides.ifEmpty {
            listOf(
                PresentationSlide(
                    slideNumber = 1,
                    layoutType = SlideTemplateStyle.TUJUAN_BELAJAR.name,
                    title = deckTitle.ifBlank { "Presentasi Akademik SkripsiKu" },
                    bullets = listOf(subtitleOrAuthor.ifBlank { "Materi Pembelajaran SkripsiKu" })
                )
            )
        }

        val pdf = PdfDocument()
        try {
            normalizedSlides.forEachIndexed { idx, slide ->
                val pageInfo = PdfDocument.PageInfo.Builder(PDF_SLIDE_W, PDF_SLIDE_H, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                drawPdfSlide(page.canvas, slide, idx + 1, normalizedSlides.size, subtitleOrAuthor.ifBlank { deckTitle })
                pdf.finishPage(page)
            }
            FileOutputStream(outFile).use { fos ->
                pdf.writeTo(fos)
            }
        } finally {
            pdf.close()
        }
        return outFile
    }

    private fun drawPdfSlide(
        canvas: Canvas,
        slide: PresentationSlide,
        slideNumber: Int,
        totalSlides: Int,
        footerCourse: String
    ) {
        val bgPaint = Paint().apply { color = Color.parseColor("#F5F8F7") }
        canvas.drawRect(0f, 0f, PDF_SLIDE_W.toFloat(), PDF_SLIDE_H.toFloat(), bgPaint)

        val headerBg = Paint().apply { color = Color.parseColor("#18312D") }
        canvas.drawRect(0f, 0f, PDF_SLIDE_W.toFloat(), 116f, headerBg)

        val accentPaint = Paint().apply { color = Color.parseColor("#2A7D68") }
        canvas.drawRect(0f, 112f, PDF_SLIDE_W.toFloat(), 118f, accentPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A7D68") }
        val badgeRect = RectF(48f, 20f, 260f, 44f)
        canvas.drawRoundRect(badgeRect, 12f, 12f, badgePaint)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(slide.parsedLayout.label.uppercase(), 62f, 36f, badgeText)

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(slide.title, 0, slide.title.length, titleTp, PDF_SLIDE_W - 96)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setMaxLines(2)
            .build()
        canvas.save()
        canvas.translate(48f, 52f)
        titleLayout.draw(canvas)
        canvas.restore()

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE7E3")
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val bodyCard = RectF(48f, 142f, PDF_SLIDE_W - 48f, PDF_SLIDE_H - 58f)
        canvas.drawRoundRect(bodyCard, 18f, 18f, cardPaint)
        canvas.drawRoundRect(bodyCard, 18f, 18f, cardBorder)

        val bulletTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#112925")
            textSize = 18.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D4E44") }

        var cursorY = 172f
        val bulletsToDraw = slide.bullets.ifEmpty { listOf("Poin utama ${slide.title}") }.take(5)
        bulletsToDraw.forEach { bullet ->
            if (cursorY > PDF_SLIDE_H - 86f) return@forEach
            canvas.drawCircle(78f, cursorY + 11f, 5f, dotPaint)
            val bLayout = StaticLayout.Builder.obtain(bullet, 0, bullet.length, bulletTp, PDF_SLIDE_W - 156)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.05f)
                .setMaxLines(3)
                .build()
            canvas.save()
            canvas.translate(98f, cursorY)
            bLayout.draw(canvas)
            canvas.restore()
            cursorY += bLayout.height + 16f
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#546E69")
            textSize = 12f
        }
        canvas.drawText(footerCourse.take(75), 48f, PDF_SLIDE_H - 22f, footerPaint)
        val slideNumLabel = "Slide $slideNumber / $totalSlides • SkripsiKu"
        val w = footerPaint.measureText(slideNumLabel)
        canvas.drawText(slideNumLabel, PDF_SLIDE_W - 48f - w, PDF_SLIDE_H - 22f, footerPaint)
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun sanitizeFilename(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").trim('_').take(44).ifBlank { "SkripsiKu_Slide" }

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun buildContentTypesXml(slideCount: Int): String {
        val slides = (1..slideCount).joinToString("\n") { i ->
            """  <Override PartName="/ppt/slides/slide$i.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slide+xml"/>"""
        }
        val notes = (1..slideCount).joinToString("\n") { i ->
            """  <Override PartName="/ppt/notesSlides/notesSlide$i.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.notesSlide+xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>
  <Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>
  <Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>
  <Override PartName="/ppt/theme/theme1.xml" ContentType="application/vnd.openxmlformats-officedocument.theme+xml"/>
  <Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
  <Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>
$slides
$notes
</Types>"""
    }

    private fun buildCorePropsXml(title: String, author: String): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<cp:coreProperties xmlns:cp="http://schemas.openxmlformats.org/package/2006/metadata/core-properties" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:dcterms="http://purl.org/dc/terms/" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance">
  <dc:title>${xmlEscape(title.ifBlank { "Presentasi SkripsiKu" })}</dc:title>
  <dc:creator>${xmlEscape(author.ifBlank { "SkripsiKu" })}</dc:creator>
</cp:coreProperties>"""

    private fun buildAppPropsXml(slideCount: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties">
  <Application>SkripsiKu Classroom Presenter</Application>
  <Slides>$slideCount</Slides>
  <PresentationFormat>On-screen Show (16:9)</PresentationFormat>
</Properties>"""

    private fun buildPresentationXml(slideCount: Int): String {
        val sldIds = (1..slideCount).joinToString("\n") { i ->
            """    <p:sldId id="${255 + i}" r:id="rId${i + 2}"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldMasterIdLst>
    <p:sldMasterId id="2147483648" r:id="rId1"/>
  </p:sldMasterIdLst>
  <p:sldIdLst>
$sldIds
  </p:sldIdLst>
  <p:sldSz cx="12192000" cy="6858000"/>
  <p:notesSz cx="6858000" cy="9144000"/>
</p:presentation>"""
    }

    private fun buildPresentationRelsXml(slideCount: Int): String {
        val slideRels = (1..slideCount).joinToString("\n") { i ->
            """  <Relationship Id="rId${i + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="slides/slide$i.xml"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="theme/theme1.xml"/>
$slideRels
</Relationships>"""
    }

    private fun buildSlideRelsXml(includeNotes: Boolean, slideNumber: Int): String {
        val notesRel = if (includeNotes) {
            """  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/notesSlide" Target="../notesSlides/notesSlide$slideNumber.xml"/>"""
        } else ""
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
$notesRel
</Relationships>"""
    }

    private fun buildNotesSlideRelsXml(slideNumber: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide" Target="../slides/slide$slideNumber.xml"/>
</Relationships>"""

    private fun buildSlideXml(
        slide: PresentationSlide,
        slideNumber: Int,
        totalSlides: Int,
        footerCourse: String
    ): String {
        val bulletsXml = slide.bullets.ifEmpty { listOf("Poin inti materi ${slide.title}") }.take(5).joinToString("\n") { bullet ->
            """
            <a:p>
              <a:pPr marL="342900" indent="-228600" algn="l">
                <a:spcBef><a:spcPts val="600"/></a:spcBef>
                <a:spcAft><a:spcPts val="600"/></a:spcAft>
                <a:buFont typeface="Arial"/>
                <a:buChar char="•"/>
              </a:pPr>
              <a:r>
                <a:rPr lang="id-ID" sz="2200" dirty="0">
                  <a:solidFill><a:srgbClr val="112925"/></a:solidFill>
                  <a:latin typeface="Calibri"/>
                </a:rPr>
                <a:t>${xmlEscape(bullet)}</a:t>
              </a:r>
            </a:p>"""
        }
        val tagText = xmlEscape(slide.parsedLayout.label.uppercase())
        val titleText = xmlEscape(slide.title.ifBlank { "Slide $slideNumber" })
        val footerText = xmlEscape("${footerCourse.take(70)}  |  Slide $slideNumber / $totalSlides • SkripsiKu")
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:bg>
      <p:bgPr>
        <a:solidFill><a:srgbClr val="F5F8F7"/></a:solidFill>
        <a:effectLst/>
      </p:bgPr>
    </p:bg>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="2" name="HeaderBand"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="0" y="0"/><a:ext cx="12192000" cy="1480000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
          <a:solidFill><a:srgbClr val="18312D"/></a:solidFill>
        </p:spPr>
        <p:txBody><a:bodyPr/><a:lstStyle/><a:p/></p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="3" name="LayoutTag"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="640000" y="210000"/><a:ext cx="3600000" cy="340000"/></a:xfrm>
          <a:prstGeom prst="roundRect"><a:avLst/></a:prstGeom>
          <a:solidFill><a:srgbClr val="2A7D68"/></a:solidFill>
        </p:spPr>
        <p:txBody>
          <a:bodyPr anchor="ctr"/>
          <a:lstStyle/>
          <a:p>
            <a:pPr algn="l"/>
            <a:r><a:rPr lang="id-ID" sz="1200" b="1"><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:latin typeface="Calibri"/></a:rPr><a:t>$tagText</a:t></a:r>
          </a:p>
        </p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="4" name="SlideTitle"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="640000" y="610000"/><a:ext cx="10900000" cy="760000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
          <a:noFill/>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square"/>
          <a:lstStyle/>
          <a:p>
            <a:pPr algn="l"/>
            <a:r><a:rPr lang="id-ID" sz="2800" b="1"><a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill><a:latin typeface="Calibri"/></a:rPr><a:t>$titleText</a:t></a:r>
          </a:p>
        </p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="5" name="BodyCard"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="640000" y="1780000"/><a:ext cx="10912000" cy="4300000"/></a:xfrm>
          <a:prstGeom prst="roundRect"><a:avLst/></a:prstGeom>
          <a:solidFill><a:srgbClr val="FFFFFF"/></a:solidFill>
          <a:ln w="12700"><a:solidFill><a:srgbClr val="DCE7E3"/></a:solidFill></a:ln>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square" lIns="320000" tIns="260000" rIns="320000" bIns="260000"/>
          <a:lstStyle/>
$bulletsXml
        </p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="6" name="Footer"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="640000" y="6250000"/><a:ext cx="10912000" cy="420000"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
          <a:noFill/>
        </p:spPr>
        <p:txBody>
          <a:bodyPr/>
          <a:lstStyle/>
          <a:p>
            <a:r><a:rPr lang="id-ID" sz="1200"><a:solidFill><a:srgbClr val="546E69"/></a:solidFill><a:latin typeface="Calibri"/></a:rPr><a:t>$footerText</a:t></a:r>
          </a:p>
        </p:txBody>
      </p:sp>
    </p:spTree>
  </p:cSld>
</p:sld>"""
    }

    private fun buildNotesSlideXml(notes: String, slideNumber: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:notes xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="2" name="NotesBox"/><p:cNvSpPr/><p:nvPr><p:ph type="body" idx="1"/></p:nvPr></p:nvSpPr>
        <p:spPr><a:xfrm><a:off x="685800" y="1371600"/><a:ext cx="5486400" cy="6400800"/></a:xfrm></p:spPr>
        <p:txBody>
          <a:bodyPr/>
          <a:lstStyle/>
          <a:p><a:r><a:rPr lang="id-ID" sz="1400"/><a:t>Catatan Slide $slideNumber: ${xmlEscape(notes)}</a:t></a:r></a:p>
        </p:txBody>
      </p:sp>
    </p:spTree>
  </p:cSld>
</p:notes>"""

    private const val ROOT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
</Relationships>"""

    private const val SLIDE_MASTER_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/theme" Target="../theme/theme1.xml"/>
</Relationships>"""

    private const val SLIDE_LAYOUT_RELS_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="../slideMasters/slideMaster1.xml"/>
</Relationships>"""

    private const val SLIDE_MASTER_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
  <p:clrMap bg1="lt1" tx1="dk1" bg2="lt2" tx2="dk2" accent1="accent1" accent2="accent2" accent3="accent3" accent4="accent4" accent5="accent5" accent6="accent6" hlink="hlink" folHlink="folHlink"/>
  <p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>
</p:sldMaster>"""

    private const val SLIDE_LAYOUT_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank" preserve="1">
  <p:cSld name="Blank">
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/><a:chOff x="0" y="0"/><a:chExt cx="0" cy="0"/></a:xfrm></p:grpSpPr>
    </p:spTree>
  </p:cSld>
</p:sldLayout>"""

    private const val THEME_XML = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="SkripsiKuTheme">
  <a:themeElements>
    <a:clrScheme name="SkripsiKu">
      <a:dk1><a:srgbClr val="112925"/></a:dk1>
      <a:lt1><a:srgbClr val="FFFFFF"/></a:lt1>
      <a:dk2><a:srgbClr val="18312D"/></a:dk2>
      <a:lt2><a:srgbClr val="F5F8F7"/></a:lt2>
      <a:accent1><a:srgbClr val="2A7D68"/></a:accent1>
      <a:accent2><a:srgbClr val="1D4E44"/></a:accent2>
      <a:accent3><a:srgbClr val="3B82F6"/></a:accent3>
      <a:accent4><a:srgbClr val="F59E0B"/></a:accent4>
      <a:accent5><a:srgbClr val="9ED8C8"/></a:accent5>
      <a:accent6><a:srgbClr val="546E69"/></a:accent6>
      <a:hlink><a:srgbClr val="2563EB"/></a:hlink>
      <a:folHlink><a:srgbClr val="7C3AED"/></a:folHlink>
    </a:clrScheme>
    <a:fontScheme name="SkripsiKuFonts">
      <a:majorFont><a:latin typeface="Calibri"/></a:majorFont>
      <a:minorFont><a:latin typeface="Calibri"/></a:minorFont>
    </a:fontScheme>
    <a:fmtScheme name="SkripsiKuFmt">
      <a:fillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:fillStyleLst>
      <a:lnStyleLst><a:ln w="9525"><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:ln></a:lnStyleLst>
      <a:effectStyleLst><a:effectStyle><a:effectLst/></a:effectStyle></a:effectStyleLst>
      <a:bgFillStyleLst><a:solidFill><a:schemeClr val="phClr"/></a:solidFill></a:bgFillStyleLst>
    </a:fmtScheme>
  </a:themeElements>
</a:theme>"""
}
