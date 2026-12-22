package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.PresentationSlide
import com.example.data.model.SlideTemplateStyle
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Mengekspor deck presentasi akademik menjadi:
 * 1. PowerPoint (.pptx) OOXML 16:9 standar yang kompatibel dengan PowerPoint & Google Slides.
 * 2. PDF 16:9 Landscape (960 x 540 pt) sebagai fallback aman di web/HP tanpa kehilangan tata letak.
 */
/**
 * Tema visual yang diekstrak dari file template .pptx milik pengguna (atau tema bawaan SkripsiKu).
 */
data class PptxTemplateTheme(
    val templateName: String = "Tema Bawaan SkripsiKu",
    val headerBgHex: String = "18312D",
    val headerTextHex: String = "FFFFFF",
    val accentHex: String = "2A7D68",
    val accentTextHex: String = "FFFFFF",
    val slideBgHex: String = "F5F8F7",
    val cardBgHex: String = "FFFFFF",
    val cardBorderHex: String = "DCE7E3",
    val bodyTextHex: String = "112925",
    val footerTextHex: String = "546E69",
    val fontFamily: String = "Calibri",
    val isCustom: Boolean = false
) {
    companion object {
        val Default = PptxTemplateTheme()
    }
}

object SlideDeckExporter {

    private const val PDF_SLIDE_W = 960
    private const val PDF_SLIDE_H = 540
    private const val MAX_TEMPLATE_BYTES = 12 * 1024 * 1024

    fun extractTemplateThemeFromUri(context: Context, uri: Uri): PptxTemplateTheme? {
        val displayName = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull().orEmpty().ifBlank { "Template_PPTX.pptx" }

        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val buf = input.readBytes()
            if (buf.isEmpty() || buf.size > MAX_TEMPLATE_BYTES) return null
            buf
        } ?: return null

        return parseThemeFromPptxBytes(bytes, displayName)
    }

    fun parseThemeFromPptxBytes(bytes: ByteArray, fileName: String): PptxTemplateTheme? {
        if (bytes.size < 4) return null
        var themeXml: String? = null
        var firstSlideXml: String? = null
        var hasPptEntries = false

        runCatching {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val lower = entry.name.lowercase()
                    if (lower.startsWith("ppt/")) hasPptEntries = true
                    if (themeXml == null && lower.startsWith("ppt/theme/theme") && lower.endsWith(".xml")) {
                        themeXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    } else if (firstSlideXml == null && lower == "ppt/slides/slide1.xml") {
                        firstSlideXml = zis.bufferedReader(Charsets.UTF_8).readText()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }.onFailure { return null }

        if (!hasPptEntries) return null

        val xml = themeXml.orEmpty()
        val dk1 = extractThemeColor(xml, "dk1") ?: "111827"
        val lt1 = extractThemeColor(xml, "lt1") ?: "FFFFFF"
        val dk2 = extractThemeColor(xml, "dk2")
        val lt2 = extractThemeColor(xml, "lt2")
        val accent1 = extractThemeColor(xml, "accent1") ?: "2563EB"
        val accent2 = extractThemeColor(xml, "accent2") ?: accent1
        val accent6 = extractThemeColor(xml, "accent6") ?: "546E69"

        val majorFont = Regex("""<a:majorFont>.*?<a:latin[^>]*typeface="([^"]+)"""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(xml)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotBlank() && !it.startsWith("+") }
        val minorFont = Regex("""<a:minorFont>.*?<a:latin[^>]*typeface="([^"]+)"""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(xml)?.groupValues?.getOrNull(1)?.trim()
            ?.takeIf { it.isNotBlank() && !it.startsWith("+") }
        val fontFamily = (majorFont ?: minorFont ?: "Calibri").replace(Regex("[^a-zA-Z0-9 \\-]"), "").trim().ifBlank { "Calibri" }

        val slideBgFromFirst = firstSlideXml?.let { sXml ->
            Regex("""<p:bg>.*?<a:srgbClr\s+val="([0-9A-Fa-f]{6})"""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(sXml)?.groupValues?.getOrNull(1)?.uppercase()
        }

        val headerHex = (dk2 ?: accent1).uppercase()
        val accentHex = (if (headerHex == accent1.uppercase()) accent2 else accent1).uppercase()
        val slideBgHex = (slideBgFromFirst ?: lt2 ?: "F4F6F9").uppercase()
        val isSlideDark = luminance(slideBgHex) < 0.35
        val cardBgHex = if (isSlideDark) "1E2430" else lt1.uppercase()
        val bodyHex = if (isSlideDark) "F8FAFC" else dk1.uppercase()
        val borderHex = if (isSlideDark) accentHex else blendHex(slideBgHex, headerHex, 0.16f)
        val footerHex = if (isSlideDark) "CBD5E1" else accent6.uppercase()

        return PptxTemplateTheme(
            templateName = fileName.substringBeforeLast('.').ifBlank { fileName },
            headerBgHex = headerHex,
            headerTextHex = contrastTextHex(headerHex),
            accentHex = accentHex,
            accentTextHex = contrastTextHex(accentHex),
            slideBgHex = slideBgHex,
            cardBgHex = cardBgHex,
            cardBorderHex = borderHex,
            bodyTextHex = bodyHex,
            footerTextHex = footerHex,
            fontFamily = fontFamily,
            isCustom = true
        )
    }

    private fun extractThemeColor(themeXml: String, tagName: String): String? {
        val block = Regex("""<a:$tagName>(.*?)</a:$tagName>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(themeXml)?.groupValues?.getOrNull(1) ?: return null
        Regex("""<a:srgbClr\s+val="([0-9A-Fa-f]{6})"""", RegexOption.IGNORE_CASE)
            .find(block)?.groupValues?.getOrNull(1)?.let { return it.uppercase() }
        Regex("""<a:sysClr[^>]*lastClr="([0-9A-Fa-f]{6})"""", RegexOption.IGNORE_CASE)
            .find(block)?.groupValues?.getOrNull(1)?.let { return it.uppercase() }
        return null
    }

    private fun luminance(hex: String): Double {
        val clean = hex.removePrefix("#").padStart(6, '0').take(6)
        val r = clean.substring(0, 2).toIntOrNull(16)?.div(255.0) ?: 0.5
        val g = clean.substring(2, 4).toIntOrNull(16)?.div(255.0) ?: 0.5
        val b = clean.substring(4, 6).toIntOrNull(16)?.div(255.0) ?: 0.5
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrastTextHex(bgHex: String): String =
        if (luminance(bgHex) > 0.55) "111827" else "FFFFFF"

    private fun blendHex(hexA: String, hexB: String, ratioB: Float): String {
        val a = hexA.removePrefix("#").padStart(6, '0').take(6)
        val b = hexB.removePrefix("#").padStart(6, '0').take(6)
        val rA = a.substring(0, 2).toIntOrNull(16) ?: 240
        val gA = a.substring(2, 4).toIntOrNull(16) ?: 240
        val bA = a.substring(4, 6).toIntOrNull(16) ?: 240
        val rB = b.substring(0, 2).toIntOrNull(16) ?: 30
        val gB = b.substring(2, 4).toIntOrNull(16) ?: 30
        val bB = b.substring(4, 6).toIntOrNull(16) ?: 30
        val r = (rA * (1f - ratioB) + rB * ratioB).toInt().coerceIn(0, 255)
        val g = (gA * (1f - ratioB) + gB * ratioB).toInt().coerceIn(0, 255)
        val bl = (bA * (1f - ratioB) + bB * ratioB).toInt().coerceIn(0, 255)
        return "%02X%02X%02X".format(r, g, bl)
    }

    private fun safeParseColor(hex: String, fallback: Int): Int =
        runCatching { Color.parseColor("#${hex.removePrefix("#").take(6)}") }.getOrDefault(fallback)

    fun exportPptx(
        context: Context,
        deckTitle: String,
        subtitleOrAuthor: String,
        slides: List<PresentationSlide>,
        theme: PptxTemplateTheme = PptxTemplateTheme.Default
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
            writeZipEntry(zip, "ppt/theme/theme1.xml", buildThemeXml(theme))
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
                        footerCourse = subtitleOrAuthor.ifBlank { deckTitle },
                        theme = theme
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
        slides: List<PresentationSlide>,
        theme: PptxTemplateTheme = PptxTemplateTheme.Default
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
                drawPdfSlide(page.canvas, slide, idx + 1, normalizedSlides.size, subtitleOrAuthor.ifBlank { deckTitle }, theme)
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
        footerCourse: String,
        theme: PptxTemplateTheme = PptxTemplateTheme.Default
    ) {
        val slideBgColor = safeParseColor(theme.slideBgHex, Color.parseColor("#F5F8F7"))
        val headerColor = safeParseColor(theme.headerBgHex, Color.parseColor("#18312D"))
        val headerTextColor = safeParseColor(theme.headerTextHex, Color.WHITE)
        val accentColor = safeParseColor(theme.accentHex, Color.parseColor("#2A7D68"))
        val accentTextColor = safeParseColor(theme.accentTextHex, Color.WHITE)
        val cardBgColor = safeParseColor(theme.cardBgHex, Color.WHITE)
        val cardBorderColor = safeParseColor(theme.cardBorderHex, Color.parseColor("#DCE7E3"))
        val bodyTextColor = safeParseColor(theme.bodyTextHex, Color.parseColor("#112925"))
        val footerTextColor = safeParseColor(theme.footerTextHex, Color.parseColor("#546E69"))

        val bgPaint = Paint().apply { color = slideBgColor }
        canvas.drawRect(0f, 0f, PDF_SLIDE_W.toFloat(), PDF_SLIDE_H.toFloat(), bgPaint)

        val headerBg = Paint().apply { color = headerColor }
        canvas.drawRect(0f, 0f, PDF_SLIDE_W.toFloat(), 116f, headerBg)

        val accentPaint = Paint().apply { color = accentColor }
        canvas.drawRect(0f, 112f, PDF_SLIDE_W.toFloat(), 118f, accentPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        val badgeRect = RectF(48f, 20f, 260f, 44f)
        canvas.drawRoundRect(badgeRect, 12f, 12f, badgePaint)

        val badgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentTextColor
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(slide.parsedLayout.label.uppercase(), 62f, 36f, badgeText)

        val titleTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = headerTextColor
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

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBgColor }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cardBorderColor
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val bodyCard = RectF(48f, 142f, PDF_SLIDE_W - 48f, PDF_SLIDE_H - 58f)
        canvas.drawRoundRect(bodyCard, 18f, 18f, cardPaint)
        canvas.drawRoundRect(bodyCard, 18f, 18f, cardBorder)

        val bulletTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bodyTextColor
            textSize = 18.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }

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
            color = footerTextColor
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
        footerCourse: String,
        theme: PptxTemplateTheme = PptxTemplateTheme.Default
    ): String {
        val safeFont = xmlEscape(theme.fontFamily.ifBlank { "Calibri" })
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
                  <a:solidFill><a:srgbClr val="${theme.bodyTextHex}"/></a:solidFill>
                  <a:latin typeface="$safeFont"/>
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
        <a:solidFill><a:srgbClr val="${theme.slideBgHex}"/></a:solidFill>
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
          <a:solidFill><a:srgbClr val="${theme.headerBgHex}"/></a:solidFill>
        </p:spPr>
        <p:txBody><a:bodyPr/><a:lstStyle/><a:p/></p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="3" name="LayoutTag"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="640000" y="210000"/><a:ext cx="3600000" cy="340000"/></a:xfrm>
          <a:prstGeom prst="roundRect"><a:avLst/></a:prstGeom>
          <a:solidFill><a:srgbClr val="${theme.accentHex}"/></a:solidFill>
        </p:spPr>
        <p:txBody>
          <a:bodyPr anchor="ctr"/>
          <a:lstStyle/>
          <a:p>
            <a:pPr algn="l"/>
            <a:r><a:rPr lang="id-ID" sz="1200" b="1"><a:solidFill><a:srgbClr val="${theme.accentTextHex}"/></a:solidFill><a:latin typeface="$safeFont"/></a:rPr><a:t>$tagText</a:t></a:r>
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
            <a:r><a:rPr lang="id-ID" sz="2800" b="1"><a:solidFill><a:srgbClr val="${theme.headerTextHex}"/></a:solidFill><a:latin typeface="$safeFont"/></a:rPr><a:t>$titleText</a:t></a:r>
          </a:p>
        </p:txBody>
      </p:sp>
      <p:sp>
        <p:nvSpPr><p:cNvPr id="5" name="BodyCard"/><p:cNvSpPr/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="640000" y="1780000"/><a:ext cx="10912000" cy="4300000"/></a:xfrm>
          <a:prstGeom prst="roundRect"><a:avLst/></a:prstGeom>
          <a:solidFill><a:srgbClr val="${theme.cardBgHex}"/></a:solidFill>
          <a:ln w="12700"><a:solidFill><a:srgbClr val="${theme.cardBorderHex}"/></a:solidFill></a:ln>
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
            <a:r><a:rPr lang="id-ID" sz="1200"><a:solidFill><a:srgbClr val="${theme.footerTextHex}"/></a:solidFill><a:latin typeface="$safeFont"/></a:rPr><a:t>$footerText</a:t></a:r>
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

    private fun buildThemeXml(theme: PptxTemplateTheme): String {
        val safeFont = xmlEscape(theme.fontFamily.ifBlank { "Calibri" })
        val safeName = xmlEscape(theme.templateName.ifBlank { "SkripsiKuTheme" })
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<a:theme xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" name="$safeName">
  <a:themeElements>
    <a:clrScheme name="$safeName">
      <a:dk1><a:srgbClr val="${theme.bodyTextHex}"/></a:dk1>
      <a:lt1><a:srgbClr val="${theme.cardBgHex}"/></a:lt1>
      <a:dk2><a:srgbClr val="${theme.headerBgHex}"/></a:dk2>
      <a:lt2><a:srgbClr val="${theme.slideBgHex}"/></a:lt2>
      <a:accent1><a:srgbClr val="${theme.accentHex}"/></a:accent1>
      <a:accent2><a:srgbClr val="${theme.headerBgHex}"/></a:accent2>
      <a:accent3><a:srgbClr val="3B82F6"/></a:accent3>
      <a:accent4><a:srgbClr val="F59E0B"/></a:accent4>
      <a:accent5><a:srgbClr val="${theme.cardBorderHex}"/></a:accent5>
      <a:accent6><a:srgbClr val="${theme.footerTextHex}"/></a:accent6>
      <a:hlink><a:srgbClr val="2563EB"/></a:hlink>
      <a:folHlink><a:srgbClr val="7C3AED"/></a:folHlink>
    </a:clrScheme>
    <a:fontScheme name="SkripsiKuFonts">
      <a:majorFont><a:latin typeface="$safeFont"/></a:majorFont>
      <a:minorFont><a:latin typeface="$safeFont"/></a:minorFont>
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
}
