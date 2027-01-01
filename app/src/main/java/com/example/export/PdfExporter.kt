package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.model.AcademicDocument
import com.example.data.model.AcademicTemplateCatalogHelper
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.MakalahStructureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.BibSpan
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream

object PdfExporter {

    private const val PAGE_W = 595 // A4 points (72 dpi)
    private const val PAGE_H = 842

    fun export(
        context: Context,
        rawDoc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val doc = when {
            AcademicTemplateCatalogHelper.isInstitutionalCatalogId(rawDoc.campusTemplate) ->
                AcademicTemplateCatalogHelper.enforceDefaults(rawDoc.campusTemplate, rawDoc)
            com.example.data.model.LaporanPenelitianHelper.isLaporanTemplateId(rawDoc.campusTemplate) ->
                com.example.data.model.LaporanPenelitianHelper.enforceDefaults(rawDoc)
            IazMakalahHelper.isIazMakalahTemplateId(rawDoc.campusTemplate) ->
                IazMakalahHelper.enforceDefaults(rawDoc)
            else -> rawDoc
        }
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(36).ifBlank { "KALAM" }
        val outFile = File(dir, "$safeName.pdf")

        // Routing template resmi Laporan Penelitian (STIS / LP2M)
        if (com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(doc)) {
            return LaporanPenelitianPdfRenderer.export(context, outFile, doc, sections, references)
        }

        // Routing template wajib Makalah Institut KH. Abu Zairi
        if (IazMakalahHelper.isIazMakalah(doc)) {
            return IazMakalahPdfRenderer.export(context, outFile, doc, sections, references)
        }

        // Routing template jurnal resmi HANYA jika template dokumen benar-benar cocok
        when {
            com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisap(doc) ->
                return AbdiUnisapPdfRenderer.export(context, outFile, doc, sections, references)
            com.example.data.model.IchesJournalHelper.isIches(doc) ->
                return IchesPdfRenderer.export(context, outFile, doc, sections, references)
            BaitulHikmahJournalHelper.isBaitulHikmahTemplate(doc) ->
                return BaitulHikmahPdfRenderer.export(context, outFile, doc, sections, references)
        }

        val pdf = PdfDocument()
        val marginL = (doc.marginLeftCm * 28.35).toFloat().coerceIn(48f, 120f)
        val marginR = (doc.marginRightCm * 28.35).toFloat().coerceIn(48f, 120f)
        val marginT = (doc.marginTopCm * 28.35).toFloat().coerceIn(48f, 120f)
        val marginB = (doc.marginBottomCm * 28.35).toFloat().coerceIn(48f, 120f)
        val maxW = PAGE_W - marginL - marginR

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = doc.fontSizePt.toFloat().coerceIn(10f, 14f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = doc.fontSizePt.toFloat().coerceIn(10f, 14f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val bodyItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = doc.fontSizePt.toFloat().coerceIn(10f, 14f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = marginT

        fun newPage() {
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas
            y = marginT
        }

        fun drawCenteredWrapped(
            text: String,
            paint: Paint,
            stepH: Float = 22f,
            extraAfter: Float = 0f
        ) {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return
            val centeredPaint = Paint(paint).apply { textAlign = Paint.Align.CENTER }
            var line = ""
            for (w in words) {
                val cand = if (line.isEmpty()) w else "$line $w"
                if (centeredPaint.measureText(cand) > maxW && line.isNotEmpty()) {
                    if (y + stepH > PAGE_H - marginB) newPage()
                    canvas.drawText(line, PAGE_W / 2f, y, centeredPaint)
                    y += stepH
                    line = w
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) {
                if (y + stepH > PAGE_H - marginB) newPage()
                canvas.drawText(line, PAGE_W / 2f, y, centeredPaint)
                y += stepH
            }
            y += extraAfter
        }

        fun drawWrapped(
            text: String,
            paint: Paint,
            indent: Float = 0f,
            hangingIndent: Float = 0f,
            extraAfter: Float = 8f,
            lineSpacingMult: Float = doc.lineSpacing.toFloat().coerceIn(1.1f, 2.0f),
            justify: Boolean = false
        ) {
            val lineH = paint.textSize * lineSpacingMult
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return
            val lines = mutableListOf<String>()
            var line = ""
            var first = true
            for (w in words) {
                val leftOff = if (first) indent else hangingIndent
                val avail = (maxW - leftOff).coerceAtLeast(80f)
                val cand = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(cand) > avail && line.isNotEmpty()) {
                    lines += line
                    line = w
                    first = false
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) lines += line

            val spaceW = paint.measureText(" ").coerceAtLeast(1f)
            lines.forEachIndexed { idx, ln ->
                if (y + lineH > PAGE_H - marginB) newPage()
                val leftOff = if (idx == 0) indent else hangingIndent
                val startX = marginL + leftOff
                val isLast = idx == lines.lastIndex
                val tokens = ln.split(" ").filter { it.isNotBlank() }
                if (justify && !isLast && tokens.size > 1) {
                    val wordsW = tokens.sumOf { paint.measureText(it).toDouble() }.toFloat()
                    val avail = (maxW - leftOff).coerceAtLeast(80f)
                    val gap = ((avail - wordsW) / (tokens.size - 1)).coerceIn(spaceW, spaceW * 4.5f)
                    var cx = startX
                    tokens.forEach { tk ->
                        canvas.drawText(tk, cx, y, paint)
                        cx += paint.measureText(tk) + gap
                    }
                } else {
                    canvas.drawText(ln, startX, y, paint)
                }
                y += lineH
            }
            y += extraAfter
        }

        val subOffset = 22.7f
        val numberedSubRegex = Regex("^(\\d+\\.\\d+(?:\\.\\d+)*)\\.?\\s+(.+)$")

        fun drawSubheading(text: String) {
            val m = numberedSubRegex.find(text.trim())
            if (m != null) {
                val lineH = headingPaint.textSize * doc.lineSpacing.toFloat().coerceIn(1.1f, 2.0f)
                if (y + lineH > PAGE_H - marginB) newPage()
                canvas.drawText(m.groupValues[1], marginL, y, headingPaint)
                drawWrapped(m.groupValues[2], headingPaint, indent = subOffset, hangingIndent = subOffset, extraAfter = 6f)
            } else {
                drawWrapped(text, headingPaint, indent = 0f, extraAfter = 6f)
            }
        }

        fun drawBibSpans(spans: List<BibSpan>, isApa7: Boolean) {
            val hangingIndent = 36f
            val stepH = bodyPaint.textSize * (if (isApa7) 2.0f else doc.lineSpacing.toFloat().coerceIn(1.1f, 2.0f))
            data class Chunk(val text: String, val italic: Boolean)
            val chunks = mutableListOf<Chunk>()
            spans.forEach { sp ->
                Regex("\\S+|\\s+").findAll(sp.text).map { it.value }.forEach { part ->
                    if (part.isNotEmpty()) chunks += Chunk(part, sp.italic)
                }
            }
            val lines = mutableListOf<List<Chunk>>()
            var cur = mutableListOf<Chunk>()
            var curW = 0f
            var lineIdx = 0
            for (ch in chunks) {
                val p = if (ch.italic) bodyItalicPaint else bodyPaint
                val w = p.measureText(ch.text)
                val avail = (maxW - if (lineIdx == 0) 0f else hangingIndent).coerceAtLeast(80f)
                if (ch.text.isBlank()) {
                    if (cur.isNotEmpty()) {
                        cur += ch
                        curW += w
                    }
                } else if (curW + w > avail && cur.isNotEmpty()) {
                    while (cur.isNotEmpty() && cur.last().text.isBlank()) cur.removeAt(cur.lastIndex)
                    lines += cur
                    cur = mutableListOf(ch)
                    curW = w
                    lineIdx++
                } else {
                    cur += ch
                    curW += w
                }
            }
            if (cur.isNotEmpty()) {
                while (cur.isNotEmpty() && cur.last().text.isBlank()) cur.removeAt(cur.lastIndex)
                if (cur.isNotEmpty()) lines += cur
            }
            lines.forEachIndexed { idx, lineChunks ->
                if (y + stepH > PAGE_H - marginB) newPage()
                var cx = marginL + if (idx == 0) 0f else hangingIndent
                lineChunks.forEach { ch ->
                    val p = if (ch.italic) bodyItalicPaint else bodyPaint
                    canvas.drawText(ch.text, cx, y, p)
                    cx += p.measureText(ch.text)
                }
                y += stepH
            }
            if (!isApa7) y += 6f
        }

        val tblHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 245, 249)
            style = Paint.Style.FILL
        }
        val tblBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val tblHeaderText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val tblBodyText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.0f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        fun wrapCell(text: String, paint: Paint, width: Float): List<String> {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return listOf("")
            val out = mutableListOf<String>()
            var line = ""
            for (w in words) {
                val cand = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(cand) > width && line.isNotEmpty()) {
                    out += line
                    line = w
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) out += line
            return out
        }

        fun drawAcademicTable(table: AcademicBlock.Table) {
            if (table.headers.isEmpty()) return
            val weights = AcademicTextFormatter.computeColumnWeights(table)
            val colWidths = FloatArray(weights.size) { i -> maxW * weights[i] }
            val padH = 5f
            val padV = 5f
            val lineH = 11.6f

            fun measureRow(cells: List<String>, paint: Paint): Pair<Float, List<List<String>>> {
                val wrapped = colWidths.mapIndexed { idx, w ->
                    wrapCell(cells.getOrElse(idx) { "" }, paint, (w - padH * 2f).coerceAtLeast(18f))
                }
                val maxLines = wrapped.maxOf { it.size }.coerceAtLeast(1)
                return (maxLines * lineH + padV * 2f) to wrapped
            }

            fun drawRow(wrappedCells: List<List<String>>, rowH: Float, paint: Paint, isHeader: Boolean) {
                var cx = marginL
                if (isHeader) canvas.drawRect(marginL, y, marginL + maxW, y + rowH, tblHeaderBg)
                colWidths.forEachIndexed { idx, w ->
                    canvas.drawRect(cx, y, cx + w, y + rowH, tblBorder)
                    var ty = y + padV + paint.textSize * 0.9f
                    wrappedCells.getOrElse(idx) { listOf("") }.forEach { ln ->
                        canvas.drawText(ln, cx + padH, ty, paint)
                        ty += lineH
                    }
                    cx += w
                }
                y += rowH
            }

            val (hdrH, hdrWrapped) = measureRow(table.headers, tblHeaderText)
            if (y + hdrH + 22f > PAGE_H - marginB) newPage()
            drawRow(hdrWrapped, hdrH, tblHeaderText, isHeader = true)
            table.rows.forEach { row ->
                val (rowH, rowWrapped) = measureRow(row, tblBodyText)
                if (y + rowH > PAGE_H - marginB) {
                    newPage()
                    drawRow(hdrWrapped, hdrH, tblHeaderText, isHeader = true)
                }
                drawRow(rowWrapped, rowH, tblBodyText, isHeader = false)
            }
            y += 8f
        }

        // Cover header with campus logo (falls back to official IAZ logo for all IAZ-branded templates)
        val isIazDoc = AcademicTemplateCatalogHelper.isIazBranded(doc)
        val isCatalogDoc = AcademicTemplateCatalogHelper.isInstitutionalCatalogId(doc.campusTemplate)
        val logoBitmap = doc.logoLocalPath.takeIf { it.isNotBlank() }?.let { path ->
            val file = File(path)
            if (file.exists()) runCatching { android.graphics.BitmapFactory.decodeFile(path) }.getOrNull() else null
        } ?: if (isIazDoc) {
            runCatching { IazMakalahLogoProvider.loadBitmap(context) }.getOrNull()
        } else null
        val logoPx = (doc.logoSizeCm.coerceIn(1.5, 5.5) * 28.35).toFloat().let {
            if (isCatalogDoc && it < 96f) 108f else it
        }
        val effectiveLogoPos = if (isCatalogDoc && doc.logoLocalPath.isBlank()) {
            com.example.data.model.LogoPosition.BELOW_TITLE
        } else doc.parsedLogoPosition

        fun drawCoverLogo() {
            val bmp = logoBitmap ?: return
            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
            val drawW = if (aspect >= 1f) logoPx else logoPx * aspect
            val drawH = if (aspect >= 1f) logoPx / aspect else logoPx
            val left = (PAGE_W - drawW) / 2f
            val dest = android.graphics.RectF(left, y, left + drawW, y + drawH)
            canvas.drawBitmap(bmp, null, dest, null)
            y += drawH + 26f
        }

        y += 64f
        if (effectiveLogoPos == com.example.data.model.LogoPosition.ABOVE_TITLE) drawCoverLogo()
        val coverHeading = AcademicTemplateCatalogHelper.customCoverHeading(doc)
            ?: doc.parsedDocType.label.uppercase()
        drawCenteredWrapped(coverHeading, titlePaint, stepH = 22f, extraAfter = 14f)
        val coverTitle = doc.title.ifBlank { "Naskah Akademik" }
        drawCenteredWrapped(coverTitle, titlePaint, stepH = 22f, extraAfter = 22f)
        if (effectiveLogoPos == com.example.data.model.LogoPosition.BELOW_TITLE) drawCoverLogo()
        y += 10f
        listOf(doc.authorName, if (doc.nim.isNotBlank()) "NIM: ${doc.nim}" else "", doc.courseName, doc.lecturerName)
            .filter { it.isNotBlank() }
            .forEach {
                drawCenteredWrapped(it, bodyPaint, stepH = 19f, extraAfter = 2f)
            }
        y += 12f
        if (effectiveLogoPos == com.example.data.model.LogoPosition.BELOW_AUTHOR) drawCoverLogo()
        listOf(doc.studyProgram, doc.faculty, doc.campusName, doc.year)
            .filter { it.isNotBlank() }
            .forEach {
                drawCenteredWrapped(it.uppercase(), headingPaint, stepH = 19f, extraAfter = 2f)
            }

        val finalRefs = if (doc.parsedDocType == DocumentType.MAKALAH) {
            BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
        } else references

        newPage()
        if (doc.parsedDocType != DocumentType.JURNAL) {
            val isMakalah = doc.parsedDocType == DocumentType.MAKALAH
            val frontSections = sections.filter {
                it.chapterGroup.equals("AWAL", ignoreCase = true) &&
                    !(it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) && !doc.includeKataPengantar)
            }
            val bodySections = sections.filterNot {
                it.chapterGroup.equals("AWAL", ignoreCase = true) ||
                    (IazMakalahHelper.isLampiranSection(it) && it.content.isBlank())
            }

            // 1. Kata Pengantar (opsional) & Abstrak jika Skripsi
            frontSections.forEachIndexed { idx, sec ->
                if (idx > 0) newPage()
                val isKataPengantar = sec.sectionTitle.contains("Kata Pengantar", ignoreCase = true)
                canvas.drawText(if (isKataPengantar) "Kata Pengantar" else sec.sectionTitle.uppercase(), PAGE_W / 2f, y, titlePaint)
                y += 24f
                if (isKataPengantar) {
                    val parts = MakalahStructureHelper.splitKataPengantar(sec.content, doc.authorName, doc.nim)
                    AcademicTextFormatter.parseBlocks(parts.bodyParagraphs).forEach { b ->
                        when (b) {
                            is AcademicBlock.Subheading -> drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, extraAfter = 6f)
                            is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f, justify = true)
                            is AcademicBlock.Table -> drawAcademicTable(b)
                            is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f, justify = true)
                        }
                    }
                    val rightBody = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
                    val rightBold = Paint(headingPaint).apply { textAlign = Paint.Align.RIGHT }
                    val rightEdge = PAGE_W - marginR
                    y += 22f
                    if (y + 90f > PAGE_H - marginB) newPage()
                    canvas.drawText(parts.dateLine, rightEdge, y, rightBody)
                    y += 52f
                    canvas.drawText(parts.authorLine, rightEdge, y, rightBody)
                    if (parts.nimLine.isNotBlank()) {
                        y += 18f
                        canvas.drawText(parts.nimLine, rightEdge, y, rightBold)
                    }
                } else {
                    AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                        when (b) {
                            is AcademicBlock.Subheading -> drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, extraAfter = 6f)
                            is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f, justify = true)
                            is AcademicBlock.Table -> drawAcademicTable(b)
                            is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f, justify = true)
                        }
                    }
                }
            }

            // 2. Daftar Isi
            if (frontSections.isNotEmpty()) newPage()
            canvas.drawText("DAFTAR ISI", PAGE_W / 2f, y, titlePaint)
            y += 24f
            MakalahStructureHelper.buildTocEntries(sections, finalRefs.isNotEmpty(), includeKataPengantar = doc.includeKataPengantar)
                .filterNot { it.first.equals("DAFTAR ISI", ignoreCase = true) }
                .forEach { (label, isMajor) ->
                    if (isMajor) {
                        drawWrapped(label, headingPaint, indent = 0f, extraAfter = 3f)
                    } else {
                        drawWrapped(label, bodyPaint, indent = 18f, hangingIndent = 18f, extraAfter = 3f)
                    }
                }

            val stdFigures = com.example.data.model.FigureHelper.extractFigures(sections)
            if (stdFigures.isNotEmpty()) {
                newPage()
                canvas.drawText("DAFTAR GAMBAR", PAGE_W / 2f, y, titlePaint)
                y += 24f
                stdFigures.forEach { fig ->
                    drawWrapped(fig.rawCaption, bodyPaint, indent = 0f, extraAfter = 6f)
                }
            }

            // 3. BAB I, BAB II, BAB III
            var lastChapter = ""
            bodySections.forEach { sec ->
                if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter) {
                    newPage()
                    canvas.drawText(IazMakalahHelper.normalizeChapterGroupTitle(sec.chapterGroup), PAGE_W / 2f, y, titlePaint)
                    y += 24f
                    lastChapter = sec.chapterGroup
                }
                val titleClean = MakalahStructureHelper.cleanSubheadingForDisplay(sec.sectionTitle)
                if (isMakalah) {
                    drawSubheading(titleClean)
                } else {
                    drawWrapped(titleClean, headingPaint, indent = 0f, extraAfter = 6f)
                }
                val strippedContent = IazMakalahHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
                val blocks = AcademicTextFormatter.filterOutDuplicateHeading(
                    titleClean,
                    AcademicTextFormatter.parseBlocks(strippedContent)
                )
                val footnotePaint = Paint(bodyPaint).apply { textSize = 9.5f }
                val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    strokeWidth = 0.8f
                }
                val figCapPaint = Paint(bodyPaint).apply {
                    textSize = (bodyPaint.textSize - 0.5f).coerceAtLeast(10f)
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                }
                val figSrcPaint = Paint(bodyItalicPaint).apply {
                    textSize = (bodyPaint.textSize - 1.5f).coerceAtLeast(9.5f)
                }
                var bi = 0
                while (bi < blocks.size) {
                    when (val b = blocks[bi]) {
                        is AcademicBlock.Subheading -> if (isMakalah) drawSubheading(b.text.trimEnd('.')) else drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, extraAfter = 6f)
                        is AcademicBlock.ListItem -> if (isMakalah) {
                            drawWrapped("${b.marker} ${b.text}", bodyPaint, indent = subOffset, hangingIndent = subOffset + 16f, extraAfter = 4f, justify = true)
                        } else {
                            drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f, justify = true)
                        }
                        is AcademicBlock.Table -> drawAcademicTable(b)
                        is AcademicBlock.Paragraph -> {
                            val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                            if (consumedFig != null) {
                                val figLeft = if (isMakalah) marginL + subOffset else marginL
                                val figAvail = if (isMakalah) maxW - subOffset else maxW
                                val (nextCanvas, nextY) = FigureDiagramRenderer.drawPdfFigure(
                                    entry = consumedFig.entry,
                                    sourceLine = consumedFig.sourceLine,
                                    leftX = figLeft,
                                    availW = figAvail,
                                    currentY = y,
                                    pageBottom = PAGE_H - marginB,
                                    captionPaint = figCapPaint,
                                    sourcePaint = figSrcPaint,
                                    startNewPage = { newPage(); canvas to y },
                                    currentCanvas = canvas
                                )
                                canvas = nextCanvas
                                y = nextY
                                bi = consumedFig.nextBlockIndex
                                continue
                            }
                            val t = b.text.trim()
                            if (isMakalah && (t.startsWith("---") || t.startsWith("–—") || t == "___")) {
                                if (y + 18f > PAGE_H - marginB) newPage()
                                y += 6f
                                canvas.drawLine(marginL + subOffset, y, marginL + subOffset + 130f, y, dividerPaint)
                                y += 8f
                            } else if (isMakalah && t.startsWith("[") && Regex("^\\[\\d+]").containsMatchIn(t)) {
                                drawWrapped(t, footnotePaint, indent = subOffset, hangingIndent = subOffset + 14f, extraAfter = 4f, justify = true)
                            } else if (isMakalah) {
                                drawWrapped(b.text, bodyPaint, indent = subOffset + 36f, hangingIndent = subOffset, extraAfter = 8f, justify = true)
                            } else {
                                drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f, justify = true)
                            }
                        }
                    }
                    bi++
                }
                y += 8f
            }
        } else {
            val figCapPaint = Paint(bodyPaint).apply {
                textSize = (bodyPaint.textSize - 0.5f).coerceAtLeast(10f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val figSrcPaint = Paint(bodyItalicPaint).apply {
                textSize = (bodyPaint.textSize - 1.5f).coerceAtLeast(9.5f)
            }
            sections.forEach { sec ->
                drawWrapped(sec.sectionTitle.trimEnd('.'), headingPaint, indent = 0f, extraAfter = 6f)
                val blocks = AcademicTextFormatter.parseBlocks(sec.content)
                var bi = 0
                while (bi < blocks.size) {
                    when (val b = blocks[bi]) {
                        is AcademicBlock.Subheading -> drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, extraAfter = 6f)
                        is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f, justify = true)
                        is AcademicBlock.Table -> drawAcademicTable(b)
                        is AcademicBlock.Paragraph -> {
                            val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                            if (consumedFig != null) {
                                val (nextCanvas, nextY) = FigureDiagramRenderer.drawPdfFigure(
                                    entry = consumedFig.entry,
                                    sourceLine = consumedFig.sourceLine,
                                    leftX = marginL,
                                    availW = maxW,
                                    currentY = y,
                                    pageBottom = PAGE_H - marginB,
                                    captionPaint = figCapPaint,
                                    sourcePaint = figSrcPaint,
                                    startNewPage = { newPage(); canvas to y },
                                    currentCanvas = canvas
                                )
                                canvas = nextCanvas
                                y = nextY
                                bi = consumedFig.nextBlockIndex
                                continue
                            }
                            drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f, justify = true)
                        }
                    }
                    bi++
                }
                y += 8f
            }
        }

        if (finalRefs.isNotEmpty()) {
            newPage()
            canvas.drawText("DAFTAR PUSTAKA", PAGE_W / 2f, y, titlePaint)
            y += 26f
            finalRefs.forEachIndexed { idx, ref ->
                drawBibSpans(
                    CitationFormatter.formatBibliographySpans(ref, doc.parsedCitationStyle, idx + 1),
                    isApa7 = doc.parsedCitationStyle == CitationStyle.APA7
                )
            }
        }

        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }

    fun renderPreviewBitmaps(pdfFile: File, maxPages: Int = 5): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = minOf(renderer.pageCount, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { p ->
                            val bmp = Bitmap.createBitmap(p.width, p.height, Bitmap.Config.ARGB_8888)
                            Canvas(bmp).drawColor(Color.WHITE)
                            p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps += bmp
                        }
                    }
                }
            }
        }
        return bitmaps
    }
}
