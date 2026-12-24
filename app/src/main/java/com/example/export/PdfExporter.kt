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
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(36).ifBlank { "SkripsiKu" }
        val outFile = File(dir, "$safeName.pdf")

        // Routing template resmi Laporan Penelitian (STIS / LP2M)
        if (com.example.data.model.LaporanPenelitianHelper.isLaporanPenelitian(doc)) {
            return LaporanPenelitianPdfRenderer.export(context, outFile, doc, sections, references)
        }

        // Routing template wajib Makalah Institut KH. Abu Zairi
        if (com.example.data.model.IazMakalahHelper.isIazMakalah(doc)) {
            return IazMakalahPdfRenderer.export(context, outFile, doc, sections, references)
        }

        // Routing template jurnal resmi (ABDI UNISAP, ICHES, atau Jurnal Baitul Hikmah)
        // Hanya jika BUKAN template kustom yang diunggah pengguna
        if (doc.parsedDocType == DocumentType.JURNAL &&
            !doc.customTemplateAttached &&
            !doc.campusTemplate.equals("CUSTOM_UPLOAD", ignoreCase = true)
        ) {
            return when {
                com.example.data.model.AbdiUnisapJournalHelper.isAbdiUnisap(doc) ->
                    AbdiUnisapPdfRenderer.export(context, outFile, doc, sections, references)
                com.example.data.model.IchesJournalHelper.isIches(doc) ->
                    IchesPdfRenderer.export(context, outFile, doc, sections, references)
                else ->
                    BaitulHikmahPdfRenderer.export(context, outFile, doc, sections, references)
            }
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

        fun drawWrapped(
            text: String,
            paint: Paint,
            indent: Float = 0f,
            hangingIndent: Float = 0f,
            extraAfter: Float = 8f,
            lineSpacingMult: Float = doc.lineSpacing.toFloat().coerceIn(1.1f, 2.0f)
        ) {
            val lineH = paint.textSize * lineSpacingMult
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return
            var line = ""
            var first = true
            for (w in words) {
                val leftOff = if (first) indent else hangingIndent
                val avail = (maxW - leftOff).coerceAtLeast(80f)
                val cand = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(cand) > avail && line.isNotEmpty()) {
                    if (y + lineH > PAGE_H - marginB) newPage()
                    canvas.drawText(line, marginL + leftOff, y, paint)
                    y += lineH
                    line = w
                    first = false
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) {
                val leftOff = if (first) indent else hangingIndent
                if (y + lineH > PAGE_H - marginB) newPage()
                canvas.drawText(line, marginL + leftOff, y, paint)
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

        // Cover header with optional campus logo honoring size and position
        val logoBitmap = doc.logoLocalPath.takeIf { it.isNotBlank() }?.let { path ->
            val file = File(path)
            if (file.exists()) runCatching { android.graphics.BitmapFactory.decodeFile(path) }.getOrNull() else null
        }
        val logoPx = (doc.logoSizeCm.coerceIn(1.5, 5.5) * 28.35).toFloat()

        fun drawCoverLogo() {
            val bmp = logoBitmap ?: return
            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
            val drawW = if (aspect >= 1f) logoPx else logoPx * aspect
            val drawH = if (aspect >= 1f) logoPx / aspect else logoPx
            val left = (PAGE_W - drawW) / 2f
            val dest = android.graphics.RectF(left, y, left + drawW, y + drawH)
            canvas.drawBitmap(bmp, null, dest, null)
            y += drawH + 22f
        }

        y += 64f
        if (doc.parsedLogoPosition == com.example.data.model.LogoPosition.ABOVE_TITLE) drawCoverLogo()
        val coverHeading = com.example.data.model.AcademicTemplateCatalogHelper.customCoverHeading(doc)
            ?: doc.parsedDocType.label.uppercase()
        canvas.drawText(coverHeading, PAGE_W / 2f, y, titlePaint)
        y += 30f
        val coverTitle = doc.title.ifBlank { "Naskah Akademik" }
        coverTitle.chunked(42).forEach { chunk ->
            canvas.drawText(chunk.trim(), PAGE_W / 2f, y, titlePaint)
            y += 22f
        }
        y += 18f
        if (doc.parsedLogoPosition == com.example.data.model.LogoPosition.BELOW_TITLE) drawCoverLogo()
        y += 12f
        listOf(doc.authorName, if (doc.nim.isNotBlank()) "NIM: ${doc.nim}" else "", doc.courseName, doc.lecturerName)
            .filter { it.isNotBlank() }
            .forEach {
                canvas.drawText(it, PAGE_W / 2f, y, Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER })
                y += 20f
            }
        y += 10f
        if (doc.parsedLogoPosition == com.example.data.model.LogoPosition.BELOW_AUTHOR) drawCoverLogo()
        listOf(doc.studyProgram, doc.faculty, doc.campusName, doc.year)
            .filter { it.isNotBlank() }
            .forEach {
                canvas.drawText(it.uppercase(), PAGE_W / 2f, y, Paint(headingPaint).apply { textAlign = Paint.Align.CENTER })
                y += 20f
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
                            is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f)
                            is AcademicBlock.Table -> drawAcademicTable(b)
                            is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f)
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
                            is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f)
                            is AcademicBlock.Table -> drawAcademicTable(b)
                            is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f)
                        }
                    }
                }
            }

            // 2. Daftar Isi
            if (frontSections.isNotEmpty()) newPage()
            canvas.drawText("DAFTAR ISI", PAGE_W / 2f, y, titlePaint)
            y += 24f
            MakalahStructureHelper.buildTocEntries(sections, finalRefs.isNotEmpty(), includeKataPengantar = doc.includeKataPengantar).forEach { (label, isMajor) ->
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
                            drawWrapped("${b.marker} ${b.text}", bodyPaint, indent = subOffset, hangingIndent = subOffset + 16f, extraAfter = 4f)
                        } else {
                            drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f)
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
                                drawWrapped(t, footnotePaint, indent = subOffset, hangingIndent = subOffset + 14f, extraAfter = 4f)
                            } else if (isMakalah) {
                                drawWrapped(b.text, bodyPaint, indent = subOffset + 36f, hangingIndent = subOffset, extraAfter = 8f)
                            } else {
                                drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f)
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
                        is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, hangingIndent = 16f, extraAfter = 4f)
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
                            drawWrapped(b.text, bodyPaint, 24f, extraAfter = 8f)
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
