package com.aistudio.skripsiku.admin.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportedArticleFile(
    val uri: Uri,
    val fileName: String,
    val mimeType: String,
    val displayLocation: String,
    val formatLabel: String
)

private sealed interface DocBlock {
    data class Heading(val level: Int, val text: String) : DocBlock
    data class Bullet(val text: String) : DocBlock
    data class Paragraph(val text: String) : DocBlock
    data object Blank : DocBlock
}

private data class InlineSpan(
    val text: String,
    val bold: Boolean = false,
    val italic: Boolean = false
)

object AdminArticleExporter {

    private const val PDF_MIME = "application/pdf"
    private const val DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    private const val SUBDIR_NAME = "KALAM-Admin"

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN_X = 54f
    private const val MARGIN_TOP = 54f
    private const val MARGIN_BOTTOM = 58f

    suspend fun exportPdf(
        context: Context,
        topic: String,
        markdownBody: String,
        bibliography: String,
        styleLabel: String,
        refCount: Int
    ): Result<ExportedArticleFile> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = buildPdfBytes(topic, markdownBody, bibliography, styleLabel, refCount)
            val safeName = buildFileName(topic, "pdf")
            saveBytes(context, bytes, safeName, PDF_MIME, "PDF")
        }
    }

    suspend fun exportDocx(
        context: Context,
        topic: String,
        markdownBody: String,
        bibliography: String,
        styleLabel: String,
        refCount: Int
    ): Result<ExportedArticleFile> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = buildDocxBytes(topic, markdownBody, bibliography, styleLabel, refCount)
            val safeName = buildFileName(topic, "docx")
            saveBytes(context, bytes, safeName, DOCX_MIME, "Word")
        }
    }

    fun openExportedFile(context: Context, exported: ExportedArticleFile): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(exported.uri, exported.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Buka ${exported.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareExportedFile(context: Context, exported: ExportedArticleFile): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = exported.mimeType
            putExtra(Intent.EXTRA_STREAM, exported.uri)
            putExtra(Intent.EXTRA_SUBJECT, exported.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Bagikan ${exported.fileName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildFileName(topic: String, ext: String): String {
        val slug = topic.trim()
            .replace(Regex("[^A-Za-z0-9\\s-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(44)
            .ifBlank { "Artikel_Deo_AI" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "${slug}_${stamp}.$ext"
    }

    private fun saveBytes(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        formatLabel: String
    ): ExportedArticleFile {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$SUBDIR_NAME")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Gagal membuat file di folder Downloads.")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: run {
                resolver.delete(uri, null, null)
                error("Tidak dapat menulis file ke folder Downloads.")
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return ExportedArticleFile(
                uri = uri,
                fileName = fileName,
                mimeType = mimeType,
                displayLocation = "Download/$SUBDIR_NAME/$fileName",
                formatLabel = formatLabel
            )
        } else {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { out ->
                out.write(bytes)
                out.flush()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            return ExportedArticleFile(
                uri = uri,
                fileName = fileName,
                mimeType = mimeType,
                displayLocation = "File sementara ($fileName)",
                formatLabel = formatLabel
            )
        }
    }

    private fun parseBlocks(markdown: String, bibliography: String): List<DocBlock> {
        val result = mutableListOf<DocBlock>()
        val hasBibliographyHeading = markdown.contains("daftar pustaka", ignoreCase = true)
        markdown.lines().forEach { raw ->
            val line = raw.trimEnd()
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> {
                    if (result.lastOrNull() != DocBlock.Blank) {
                        result.add(DocBlock.Blank)
                    }
                }
                trimmed.startsWith("### ") -> result.add(DocBlock.Heading(3, trimmed.removePrefix("### ").trim()))
                trimmed.startsWith("## ") -> result.add(DocBlock.Heading(2, trimmed.removePrefix("## ").trim()))
                trimmed.startsWith("# ") -> result.add(DocBlock.Heading(1, trimmed.removePrefix("# ").trim()))
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> result.add(DocBlock.Bullet(trimmed.drop(2).trim()))
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> result.add(DocBlock.Paragraph(trimmed))
                else -> result.add(DocBlock.Paragraph(trimmed))
            }
        }
        if (!hasBibliographyHeading && bibliography.isNotBlank()) {
            result.add(DocBlock.Blank)
            result.add(DocBlock.Heading(2, "Daftar Pustaka"))
            bibliography.lines().map { it.trim() }.filter { it.isNotBlank() }.forEach { ref ->
                result.add(DocBlock.Paragraph(ref))
            }
        }
        return result
    }

    private fun parseInlineSpans(input: String): List<InlineSpan> {
        val tokens = mutableListOf<InlineSpan>()
        val regex = Regex("""\*\*(.+?)\*\*|\*([^\*\n]+?)\*""")
        var cursor = 0
        for (match in regex.findAll(input)) {
            if (match.range.first > cursor) {
                tokens.add(InlineSpan(input.substring(cursor, match.range.first)))
            }
            val boldText = match.groups[1]?.value
            val italicText = match.groups[2]?.value
            when {
                boldText != null -> tokens.add(InlineSpan(boldText, bold = true))
                italicText != null -> tokens.add(InlineSpan(italicText, italic = true))
            }
            cursor = match.range.last + 1
        }
        if (cursor < input.length) {
            tokens.add(InlineSpan(input.substring(cursor)))
        }
        return if (tokens.isEmpty()) listOf(InlineSpan(input)) else tokens
    }

    private fun toSpannable(text: String): SpannableStringBuilder {
        val sb = SpannableStringBuilder()
        parseInlineSpans(text).forEach { span ->
            val start = sb.length
            sb.append(span.text)
            val end = sb.length
            val style = when {
                span.bold && span.italic -> Typeface.BOLD_ITALIC
                span.bold -> Typeface.BOLD
                span.italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            if (style != Typeface.NORMAL && end > start) {
                sb.setSpan(StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return sb
    }

    private fun buildPdfBytes(
        topic: String,
        markdownBody: String,
        bibliography: String,
        styleLabel: String,
        refCount: Int
    ): ByteArray {
        val contentWidth = (PAGE_W - MARGIN_X * 2).toInt()
        val maxY = PAGE_H - MARGIN_BOTTOM
        val blocks = parseBlocks(markdownBody, bibliography)
        val hasH1 = blocks.any { it is DocBlock.Heading && it.level == 1 }

        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(184, 150, 74)
            strokeWidth = 1.6f
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 110, 110)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(130, 130, 130)
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val h1Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 17f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val h2Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(28, 28, 28)
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val h3Paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 55, 55)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 30, 30)
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        val doc = PdfDocument()
        val pages = mutableListOf<PdfDocument.Page>()
        var currentPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        pages.add(currentPage)
        var canvas: Canvas = currentPage.canvas
        var y = MARGIN_TOP

        fun startNewPage() {
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pages.size + 1).create()
            currentPage = doc.startPage(info)
            pages.add(currentPage)
            canvas = currentPage.canvas
            y = MARGIN_TOP
        }

        fun makeLayout(text: CharSequence, paint: TextPaint, width: Int, spacingMult: Float = 1.38f): StaticLayout {
            return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(1))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(0f, spacingMult)
                .setIncludePad(false)
                .build()
        }

        fun drawLayout(text: CharSequence, paint: TextPaint, indent: Float = 0f, extraAfter: Float = 6f, spacingMult: Float = 1.38f) {
            val layout = makeLayout(text, paint, contentWidth - indent.toInt(), spacingMult)
            if (y + layout.height > maxY && y > MARGIN_TOP + 20f) {
                startNewPage()
            }
            if (layout.height <= maxY - y) {
                canvas.save()
                canvas.translate(MARGIN_X + indent, y)
                layout.draw(canvas)
                canvas.restore()
                y += layout.height + extraAfter
            } else {
                // Split very long paragraph line by line across pages
                for (lineIdx in 0 until layout.lineCount) {
                    val lineStart = layout.getLineStart(lineIdx)
                    val lineEnd = layout.getLineEnd(lineIdx)
                    val lineHeight = (layout.getLineBottom(lineIdx) - layout.getLineTop(lineIdx)).toFloat()
                    if (y + lineHeight > maxY && y > MARGIN_TOP + 8f) {
                        startNewPage()
                    }
                    val slice = text.subSequence(lineStart, lineEnd)
                    val sliceLayout = makeLayout(slice, paint, contentWidth - indent.toInt(), 1.0f)
                    canvas.save()
                    canvas.translate(MARGIN_X + indent, y)
                    sliceLayout.draw(canvas)
                    canvas.restore()
                    y += lineHeight
                }
                y += extraAfter
            }
        }

        // Elegant top header bar on page 1
        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())
        canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, rulePaint)
        y += 12f
        val metaText = "KALAM Admin • Deo AI Artikel  |  Gaya: $styleLabel  |  $refCount Referensi  |  $dateStr"
        drawLayout(metaText, metaPaint, extraAfter = 10f, spacingMult = 1.2f)

        if (!hasH1 && topic.isNotBlank()) {
            drawLayout(topic.trim(), h1Paint, extraAfter = 10f, spacingMult = 1.22f)
        }

        var inBibliography = false
        for (block in blocks) {
            when (block) {
                DocBlock.Blank -> y += 4f
                is DocBlock.Heading -> {
                    if (block.text.contains("daftar pustaka", ignoreCase = true)) {
                        inBibliography = true
                    }
                    if (y > MARGIN_TOP + 12f) y += if (block.level == 1) 4f else 9f
                    val paint = when (block.level) {
                        1 -> h1Paint
                        2 -> h2Paint
                        else -> h3Paint
                    }
                    drawLayout(
                        toSpannable(block.text),
                        paint,
                        extraAfter = if (block.level == 1) 10f else 5f,
                        spacingMult = 1.22f
                    )
                    if (block.level == 2) {
                        canvas.drawLine(MARGIN_X, y - 2f, MARGIN_X + 72f, y - 2f, rulePaint)
                        y += 4f
                    }
                }
                is DocBlock.Bullet -> {
                    drawLayout(toSpannable("•  ${block.text}"), bodyPaint, indent = 12f, extraAfter = 4f, spacingMult = 1.35f)
                }
                is DocBlock.Paragraph -> {
                    if (inBibliography) {
                        val spannable = toSpannable(block.text)
                        val hangPx = 24f
                        val firstLineLayout = makeLayout(spannable, bodyPaint, contentWidth, 1.25f)
                        if (y + 18f > maxY && y > MARGIN_TOP + 20f) startNewPage()
                        if (firstLineLayout.lineCount <= 1) {
                            drawLayout(spannable, bodyPaint, indent = 0f, extraAfter = 7f, spacingMult = 1.25f)
                        } else {
                            val firstEnd = firstLineLayout.getLineEnd(0)
                            val firstSlice = spannable.subSequence(0, firstEnd)
                            val firstH = (firstLineLayout.getLineBottom(0) - firstLineLayout.getLineTop(0)).toFloat()
                            val restSlice = spannable.subSequence(firstEnd, spannable.length)
                            val line1 = makeLayout(firstSlice, bodyPaint, contentWidth, 1.0f)
                            canvas.save()
                            canvas.translate(MARGIN_X, y)
                            line1.draw(canvas)
                            canvas.restore()
                            y += firstH + 2f
                            drawLayout(restSlice, bodyPaint, indent = hangPx, extraAfter = 7f, spacingMult = 1.25f)
                        }
                    } else {
                        drawLayout(
                            toSpannable(block.text),
                            bodyPaint,
                            indent = 0f,
                            extraAfter = 6f,
                            spacingMult = 1.4f
                        )
                    }
                }
            }
        }

        // Add subtle footer to last page (Android PdfDocument writes pages sequentially, so finish current page last)
        val out = ByteArrayOutputStream()
        pages.forEachIndexed { idx, page ->
            val fc = page.canvas
            val footerText = "Halaman ${idx + 1} dari ${pages.size}  •  KALAM Admin — Deo AI Artikel"
            fc.drawText(footerText, PAGE_W / 2f, PAGE_H - 28f, footerPaint)
            doc.finishPage(page)
        }
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    private fun buildDocxBytes(
        topic: String,
        markdownBody: String,
        bibliography: String,
        styleLabel: String,
        refCount: Int
    ): ByteArray {
        val blocks = parseBlocks(markdownBody, bibliography)
        val hasH1 = blocks.any { it is DocBlock.Heading && it.level == 1 }
        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("id-ID")).format(Date())

        val bodyXml = StringBuilder()
        // Subtle meta header
        bodyXml.append(
            docxParagraphXml(
                runs = listOf(
                    InlineSpan(
                        "KALAM Admin • Deo AI Artikel  |  Gaya: $styleLabel  |  $refCount Referensi  |  $dateStr",
                        italic = true
                    )
                ),
                fontSizeHalfPt = 18,
                colorHex = "6E6E6E",
                spaceAfterTwips = 180,
                lineTwips = 240
            )
        )
        if (!hasH1 && topic.isNotBlank()) {
            bodyXml.append(
                docxParagraphXml(
                    runs = listOf(InlineSpan(topic.trim(), bold = true)),
                    fontSizeHalfPt = 32,
                    colorHex = "181818",
                    spaceAfterTwips = 200,
                    lineTwips = 280,
                    styleId = "Heading1"
                )
            )
        }

        var inBibliography = false
        for (block in blocks) {
            when (block) {
                DocBlock.Blank -> continue
                is DocBlock.Heading -> {
                    if (block.text.contains("daftar pustaka", ignoreCase = true)) {
                        inBibliography = true
                    }
                    val (sz, spaceBefore, spaceAfter, styleId) = when (block.level) {
                        1 -> Quad(32, 80, 180, "Heading1")
                        2 -> Quad(26, 220, 100, "Heading2")
                        else -> Quad(24, 160, 80, "Heading3")
                    }
                    bodyXml.append(
                        docxParagraphXml(
                            runs = parseInlineSpans(block.text).map { it.copy(bold = true) },
                            fontSizeHalfPt = sz,
                            colorHex = "1E1E1E",
                            spaceBeforeTwips = spaceBefore,
                            spaceAfterTwips = spaceAfter,
                            lineTwips = 276,
                            styleId = styleId
                        )
                    )
                }
                is DocBlock.Bullet -> {
                    bodyXml.append(
                        docxParagraphXml(
                            runs = listOf(InlineSpan("•  ")) + parseInlineSpans(block.text),
                            fontSizeHalfPt = 24,
                            spaceAfterTwips = 80,
                            lineTwips = 340,
                            indentLeftTwips = 420
                        )
                    )
                }
                is DocBlock.Paragraph -> {
                    if (inBibliography) {
                        bodyXml.append(
                            docxParagraphXml(
                                runs = parseInlineSpans(block.text),
                                fontSizeHalfPt = 22,
                                spaceAfterTwips = 120,
                                lineTwips = 276,
                                indentLeftTwips = 720,
                                hangingTwips = 720
                            )
                        )
                    } else {
                        bodyXml.append(
                            docxParagraphXml(
                                runs = parseInlineSpans(block.text),
                                fontSizeHalfPt = 24,
                                spaceAfterTwips = 120,
                                lineTwips = 360,
                                justify = true
                            )
                        )
                    }
                }
            }
        }

        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:body>
    $bodyXml
    <w:sectPr>
      <w:pgSz w:w="11906" w:h="16838"/>
      <w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440" w:header="708" w:footer="708" w:gutter="0"/>
    </w:sectPr>
  </w:body>
</w:document>"""

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
  <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

        val docRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
  <w:docDefaults>
    <w:rPrDefault>
      <w:rPr>
        <w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman" w:cs="Times New Roman"/>
        <w:sz w:val="24"/>
        <w:szCs w:val="24"/>
      </w:rPr>
    </w:rPrDefault>
  </w:docDefaults>
  <w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>
  <w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="32"/></w:rPr></w:style>
  <w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="26"/></w:rPr></w:style>
  <w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:basedOn w:val="Normal"/><w:rPr><w:b/><w:sz w:val="24"/></w:rPr></w:style>
</w:styles>"""

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypesXml)
            addEntry("_rels/.rels", rootRelsXml)
            addEntry("word/document.xml", documentXml)
            addEntry("word/_rels/document.xml.rels", docRelsXml)
            addEntry("word/styles.xml", stylesXml)
        }
        return baos.toByteArray()
    }

    private data class Quad(val a: Int, val b: Int, val c: Int, val d: String)

    private fun docxParagraphXml(
        runs: List<InlineSpan>,
        fontSizeHalfPt: Int = 24,
        colorHex: String = "1A1A1A",
        spaceBeforeTwips: Int = 0,
        spaceAfterTwips: Int = 120,
        lineTwips: Int = 360,
        indentLeftTwips: Int = 0,
        hangingTwips: Int = 0,
        justify: Boolean = false,
        styleId: String? = null
    ): String {
        val sb = StringBuilder("<w:p><w:pPr>")
        if (!styleId.isNullOrBlank()) sb.append("<w:pStyle w:val=\"$styleId\"/>")
        sb.append("<w:spacing w:before=\"$spaceBeforeTwips\" w:after=\"$spaceAfterTwips\" w:line=\"$lineTwips\" w:lineRule=\"auto\"/>")
        if (indentLeftTwips > 0 || hangingTwips > 0) {
            sb.append("<w:ind w:left=\"$indentLeftTwips\"")
            if (hangingTwips > 0) sb.append(" w:hanging=\"$hangingTwips\"")
            sb.append("/>")
        }
        if (justify) sb.append("<w:jc w:val=\"both\"/>")
        sb.append("</w:pPr>")
        runs.forEach { run ->
            val escaped = xmlEscape(run.text)
            sb.append("<w:r><w:rPr>")
            sb.append("<w:rFonts w:ascii=\"Times New Roman\" w:hAnsi=\"Times New Roman\" w:cs=\"Times New Roman\"/>")
            sb.append("<w:color w:val=\"$colorHex\"/>")
            sb.append("<w:sz w:val=\"$fontSizeHalfPt\"/><w:szCs w:val=\"$fontSizeHalfPt\"/>")
            if (run.bold) sb.append("<w:b/>")
            if (run.italic) sb.append("<w:i/>")
            sb.append("</w:rPr><w:t xml:space=\"preserve\">$escaped</w:t></w:r>")
        }
        sb.append("</w:p>\n")
        return sb.toString()
    }

    private fun xmlEscape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
