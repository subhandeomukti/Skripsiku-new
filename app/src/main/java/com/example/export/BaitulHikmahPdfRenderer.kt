package com.example.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.R
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream

/**
 * Renderer PDF resmi & wajib untuk template Jurnal Baitul Hikmah
 * Abu Zairi College of Sharia Sciences (Institut KH Abu Zairi, Bondowoso).
 */
object BaitulHikmahPdfRenderer {

    private const val PAGE_W = 595 // A4 points (72 dpi)
    private const val PAGE_H = 842
    private val BH_GREEN = Color.rgb(0, 107, 0)
    private val BH_GREEN_DARK = Color.rgb(0, 92, 0)

    fun export(
        context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val normalized = BaitulHikmahJournalHelper.enforceDefaults(doc)
        val pdf = PdfDocument()
        val marginL = 70f // ~2.5 cm
        val marginR = 70f
        val marginT = 62f
        val marginB = 64f
        val contentW = PAGE_W - marginL - marginR

        val logoBmp = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_baitul_hikmah_logo)
        }.getOrNull()
        val ccBmp = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.img_cc_by_nc_nd)
        }.getOrNull()

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BH_GREEN_DARK
            textSize = 16.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BH_GREEN_DARK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headerVolPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BH_GREEN_DARK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
        }
        val headerMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BH_GREEN_DARK
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val issnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val journalTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BH_GREEN_DARK
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val authorBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val authorItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textAlign = Paint.Align.CENTER
        }
        val abstractLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val abstractItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val kwBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val kwBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val sectionHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BH_GREEN_DARK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.6f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val sourceLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val runningPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val greenBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BH_GREEN
            style = Paint.Style.FILL
        }

        val authorDisplay = normalized.authorName.trim().ifBlank { "Nama Penulis" }
        val authorAffiliation = normalized.campusName.trim().ifBlank { BaitulHikmahJournalHelper.AFFILIATION_DEFAULT }
        val authorEmail = normalized.authorEmail.trim().ifBlank { BaitulHikmahJournalHelper.EMAIL_PLACEHOLDER }
        val titleText = normalized.title.trim().ifBlank { "JUDUL ARTIKEL JURNAL BAITUL HIKMAH" }

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = 0f

        fun drawPageFooterNumber() {
            if (pageNum == 1) return
            pageNumPaint.textAlign = if (pageNum % 2 == 0) Paint.Align.LEFT else Paint.Align.RIGHT
            val x = if (pageNum % 2 == 0) marginL else PAGE_W - marginR
            canvas.drawText(pageNum.toString(), x, PAGE_H - 36f, pageNumPaint)
        }

        fun drawRunningHeader() {
            if (pageNum == 1) return
            val topY = 48f
            val isEven = pageNum % 2 == 0
            if (isEven) {
                runningPaint.textAlign = Paint.Align.LEFT
                canvas.drawText(authorDisplay.take(58), marginL, topY, runningPaint)
                canvas.drawRect(marginL, topY + 6f, marginL + contentW * 0.62f, topY + 11.5f, greenBarPaint)
                canvas.drawRect(marginL + contentW * 0.22f, topY + 15f, marginL + contentW * 0.96f, topY + 20.5f, greenBarPaint)
            } else {
                runningPaint.textAlign = Paint.Align.RIGHT
                val shortTitle = if (titleText.length > 52) titleText.take(49) + "..." else titleText
                canvas.drawText(shortTitle, PAGE_W - marginR, topY, runningPaint)
                canvas.drawRect(marginL + contentW * 0.16f, topY + 6f, PAGE_W - marginR, topY + 11.5f, greenBarPaint)
                canvas.drawRect(marginL + contentW * 0.04f, topY + 15f, PAGE_W - marginR - 18f, topY + 20.5f, greenBarPaint)
            }
            y = topY + 38f
        }

        fun newPage() {
            drawPageFooterNumber()
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas
            y = marginT
            drawRunningHeader()
        }

        fun wrapLines(text: String, paint: Paint, firstWidth: Float, otherWidth: Float): List<String> {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return emptyList()
            val out = mutableListOf<String>()
            var line = ""
            var first = true
            for (w in words) {
                val maxW = if (first) firstWidth else otherWidth
                val cand = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(cand) > maxW && line.isNotEmpty()) {
                    out += line
                    line = w
                    first = false
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) out += line
            return out
        }

        fun drawWrapped(
            text: String,
            paint: Paint,
            leftX: Float = marginL,
            width: Float = contentW,
            firstIndent: Float = 0f,
            hangingIndent: Float = 0f,
            lineHeightFactor: Float = 1.24f,
            extraAfter: Float = 6f,
            centered: Boolean = false,
            justify: Boolean = false
        ) {
            val lineH = paint.textSize * lineHeightFactor
            val lines = wrapLines(
                text = text,
                paint = paint,
                firstWidth = width - firstIndent,
                otherWidth = width - hangingIndent
            )
            lines.forEachIndexed { idx, ln ->
                if (y + lineH > PAGE_H - marginB) newPage()
                val isLast = idx == lines.lastIndex
                val xStart = leftX + if (idx == 0) firstIndent else hangingIndent
                val lineAvail = width - if (idx == 0) firstIndent else hangingIndent
                when {
                    centered -> {
                        val savedAlign = paint.textAlign
                        paint.textAlign = Paint.Align.CENTER
                        canvas.drawText(ln, leftX + width / 2f, y, paint)
                        paint.textAlign = savedAlign
                    }
                    justify && !isLast -> {
                        val parts = ln.split(" ").filter { it.isNotBlank() }
                        if (parts.size > 1) {
                            val totalWordsW = parts.sumOf { paint.measureText(it).toDouble() }.toFloat()
                            val gap = ((lineAvail - totalWordsW) / (parts.size - 1)).coerceAtLeast(paint.measureText(" "))
                            var cx = xStart
                            parts.forEach { w ->
                                canvas.drawText(w, cx, y, paint)
                                cx += paint.measureText(w) + gap
                            }
                        } else {
                            canvas.drawText(ln, xStart, y, paint)
                        }
                    }
                    else -> {
                        canvas.drawText(ln, xStart, y, paint)
                    }
                }
                y += lineH
            }
            y += extraAfter
        }

        val tableHeaderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(233, 242, 233)
            style = Paint.Style.FILL
        }
        val tableBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(31, 41, 55)
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.0f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val tableBodyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.9f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        fun drawAcademicTable(table: AcademicBlock.Table) {
            if (table.headers.isEmpty()) return
            val weights = AcademicTextFormatter.computeColumnWeights(table)
            val colWidths = FloatArray(weights.size) { i -> contentW * weights[i] }
            val padH = 5f
            val padV = 5f
            val lineH = 11.4f

            fun measureRow(cells: List<String>, paint: Paint): Pair<Float, List<List<String>>> {
                val wrapped = colWidths.mapIndexed { idx, w ->
                    wrapLines(
                        text = cells.getOrElse(idx) { "" },
                        paint = paint,
                        firstWidth = (w - padH * 2f).coerceAtLeast(18f),
                        otherWidth = (w - padH * 2f).coerceAtLeast(18f)
                    ).ifEmpty { listOf("") }
                }
                val maxLines = wrapped.maxOf { it.size }.coerceAtLeast(1)
                return (maxLines * lineH + padV * 2f) to wrapped
            }

            fun drawTableRow(wrappedCells: List<List<String>>, rowH: Float, paint: Paint, isHeader: Boolean) {
                var cx = marginL
                if (isHeader) {
                    canvas.drawRect(marginL, y, marginL + contentW, y + rowH, tableHeaderBgPaint)
                }
                colWidths.forEachIndexed { idx, w ->
                    canvas.drawRect(cx, y, cx + w, y + rowH, tableBorderPaint)
                    val lines = wrappedCells.getOrElse(idx) { listOf("") }
                    var ty = y + padV + paint.textSize * 0.9f
                    lines.forEach { ln ->
                        canvas.drawText(ln, cx + padH, ty, paint)
                        ty += lineH
                    }
                    cx += w
                }
                y += rowH
            }

            val (hdrH, hdrWrapped) = measureRow(table.headers, tableHeaderTextPaint)
            if (y + hdrH + 24f > PAGE_H - marginB) newPage()
            drawTableRow(hdrWrapped, hdrH, tableHeaderTextPaint, isHeader = true)

            table.rows.forEach { row ->
                val (rowH, rowWrapped) = measureRow(row, tableBodyTextPaint)
                if (y + rowH > PAGE_H - marginB) {
                    newPage()
                    drawTableRow(hdrWrapped, hdrH, tableHeaderTextPaint, isHeader = true)
                }
                drawTableRow(rowWrapped, rowH, tableBodyTextPaint, isHeader = false)
            }
            y += 8f
        }

        // =================== PAGE 1 OFFICIAL HEADER ===================
        // Top-right green E-ISSN / P-ISSN box
        canvas.drawRect(PAGE_W - 128f, 0f, PAGE_W.toFloat(), 44f, greenBarPaint)
        canvas.drawText(BaitulHikmahJournalHelper.E_ISSN_LINE, PAGE_W - 118f, 18f, issnPaint)
        canvas.drawText(BaitulHikmahJournalHelper.P_ISSN_LINE, PAGE_W - 118f, 32f, issnPaint)

        // Baitul Hikmah Logo (top-left)
        if (logoBmp != null) {
            val aspect = logoBmp.width.toFloat() / logoBmp.height.coerceAtLeast(1).toFloat()
            val drawH = 74f
            val drawW = drawH * aspect
            canvas.drawBitmap(logoBmp, null, RectF(46f, 28f, 46f + drawW, 28f + drawH), null)
        }

        val infoX = 132f
        canvas.drawText(BaitulHikmahJournalHelper.JOURNAL_NAME, infoX, 46f, headerTitlePaint)
        canvas.drawText(BaitulHikmahJournalHelper.INSTITUTION_EN, infoX, 62f, headerSubPaint)
        canvas.drawText(BaitulHikmahJournalHelper.volumeLine(normalized.year), infoX, 75f, headerVolPaint)
        canvas.drawText(BaitulHikmahJournalHelper.DOI_LINE, infoX, 87f, headerMetaPaint)
        canvas.drawText(BaitulHikmahJournalHelper.ADDRESS_LINE, infoX, 98f, headerMetaPaint)
        canvas.drawText(BaitulHikmahJournalHelper.PHONE_LINE, infoX, 109f, headerMetaPaint)

        y = 142f

        // Title (14pt Book Antiqua/Serif Bold Centered, Green)
        drawWrapped(
            text = titleText.uppercase(),
            paint = journalTitlePaint.apply { textAlign = Paint.Align.LEFT },
            leftX = marginL,
            width = contentW,
            lineHeightFactor = 1.28f,
            extraAfter = 14f,
            centered = true
        )

        // Authors
        canvas.drawText("$authorDisplay\u00B9", PAGE_W / 2f, y, authorBoldPaint)
        y += 14f
        canvas.drawText(authorAffiliation, PAGE_W / 2f, y, authorItalicPaint)
        y += 13f
        canvas.drawText("email: $authorEmail", PAGE_W / 2f, y, authorItalicPaint)
        y += 22f

        // Abstract & Abstrak (bilingual on Page 1!)
        val abstractSection = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = BaitulHikmahJournalHelper.parseAbstractParts(abstractSection?.content.orEmpty())
        val absLeft = marginL + 22f
        val absW = contentW - 44f

        if (absParts.abstractEn.isNotBlank()) {
            canvas.drawText("Abstract:", PAGE_W / 2f, y, abstractLabelPaint)
            y += 12f
            drawWrapped(
                text = absParts.abstractEn,
                paint = abstractItalicPaint,
                leftX = absLeft,
                width = absW,
                lineHeightFactor = 1.08f,
                extraAfter = 5f,
                justify = true
            )
            if (absParts.keywordsEn.isNotBlank()) {
                val kwLabel = "Keywords: "
                val lw = kwBoldPaint.measureText(kwLabel)
                if (y + 14f > PAGE_H - 96f) newPage()
                canvas.drawText(kwLabel, absLeft, y, kwBoldPaint)
                drawWrapped(
                    text = absParts.keywordsEn,
                    paint = kwBodyPaint,
                    leftX = absLeft,
                    width = absW,
                    firstIndent = lw,
                    lineHeightFactor = 1.08f,
                    extraAfter = 9f
                )
            }
        }

        if (absParts.abstractId.isNotBlank()) {
            canvas.drawText("Abstrak:", PAGE_W / 2f, y, abstractLabelPaint)
            y += 12f
            drawWrapped(
                text = absParts.abstractId,
                paint = abstractItalicPaint,
                leftX = absLeft,
                width = absW,
                lineHeightFactor = 1.08f,
                extraAfter = 5f,
                justify = true
            )
            if (absParts.keywordsId.isNotBlank()) {
                val kwLabel = "Kata Kunci: "
                val lw = kwBoldPaint.measureText(kwLabel)
                if (y + 14f > PAGE_H - 96f) newPage()
                canvas.drawText(kwLabel, absLeft, y, kwBoldPaint)
                drawWrapped(
                    text = absParts.keywordsId,
                    paint = kwBodyPaint,
                    leftX = absLeft,
                    width = absW,
                    firstIndent = lw,
                    lineHeightFactor = 1.08f,
                    extraAfter = 8f
                )
            }
        }

        // Correspondence email + CC BY-NC-ND badge near Page 1 bottom
        val footerY = maxOf(y + 18f, PAGE_H - 94f).coerceAtMost(PAGE_H - 72f)
        val corrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Korespondensi Penulis email: ", marginL, footerY + 12f, corrPaint)
        val prefixW = corrPaint.measureText("Korespondensi Penulis email: ")
        val emailLinkPaint = Paint(corrPaint).apply {
            color = Color.rgb(17, 85, 204)
            isUnderlineText = true
        }
        canvas.drawText(authorEmail, marginL + prefixW, footerY + 12f, emailLinkPaint)
        if (ccBmp != null) {
            val ccW = 78f
            val ccH = ccW * (ccBmp.height.toFloat() / ccBmp.width.coerceAtLeast(1).toFloat())
            canvas.drawBitmap(ccBmp, null, RectF(PAGE_W - marginR - ccW, footerY - 6f, PAGE_W - marginR, footerY - 6f + ccH), null)
        }

        // Start body sections cleanly on Page 2
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }
        if (bodySections.isNotEmpty() || references.isNotEmpty()) {
            newPage()
        }

        bodyPaint.textSize = 10.6f
        bodySections.forEach { sec ->
            if (y + 38f > PAGE_H - marginB) newPage()
            canvas.drawText(sec.sectionTitle.trimEnd('.'), marginL, y, sectionHeadingPaint)
            y += 16f
            val blocks = AcademicTextFormatter.parseBlocks(sec.content)
            var bi = 0
            while (bi < blocks.size) {
                when (val block = blocks[bi]) {
                    is AcademicBlock.Subheading -> {
                        if (y + 24f > PAGE_H - marginB) newPage()
                        drawWrapped(
                            text = block.text.trimEnd('.'),
                            paint = bodyBoldPaint,
                            firstIndent = 0f,
                            lineHeightFactor = 1.2f,
                            extraAfter = 4f
                        )
                    }
                    is AcademicBlock.ListItem -> {
                        drawWrapped(
                            text = "${block.marker} ${block.text}",
                            paint = bodyPaint,
                            firstIndent = 0f,
                            hangingIndent = 18f,
                            lineHeightFactor = 1.22f,
                            extraAfter = 4f,
                            justify = true
                        )
                    }
                    is AcademicBlock.Table -> {
                        y += 2f
                        drawAcademicTable(block)
                    }
                    is AcademicBlock.Paragraph -> {
                        val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                        if (consumedFig != null) {
                            val (nextCanvas, nextY) = FigureDiagramRenderer.drawPdfFigure(
                                entry = consumedFig.entry,
                                sourceLine = consumedFig.sourceLine,
                                leftX = marginL,
                                availW = contentW,
                                currentY = y,
                                pageBottom = PAGE_H - marginB,
                                captionPaint = bodyBoldPaint,
                                sourcePaint = sourceLinePaint,
                                startNewPage = { newPage(); canvas to y },
                                currentCanvas = canvas
                            )
                            canvas = nextCanvas
                            y = nextY
                            bi = consumedFig.nextBlockIndex
                            continue
                        }
                        val isCaption = BaitulHikmahJournalHelper.isTableCaption(block.text)
                        val isSource = BaitulHikmahJournalHelper.isSourceLine(block.text)
                        when {
                            isCaption -> drawWrapped(
                                text = block.text,
                                paint = bodyBoldPaint,
                                lineHeightFactor = 1.18f,
                                extraAfter = 4f,
                                centered = true
                            )
                            isSource -> drawWrapped(
                                text = block.text,
                                paint = sourceLinePaint,
                                firstIndent = 0f,
                                lineHeightFactor = 1.16f,
                                extraAfter = 7f,
                                justify = false
                            )
                            else -> drawWrapped(
                                text = block.text,
                                paint = bodyPaint,
                                firstIndent = 24f,
                                lineHeightFactor = 1.24f,
                                extraAfter = 6f,
                                justify = true
                            )
                        }
                    }
                }
                bi++
            }
            y += 10f
        }

        if (references.isNotEmpty()) {
            if (y + 44f > PAGE_H - marginB) newPage()
            canvas.drawText("Daftar Pustaka", marginL, y, sectionHeadingPaint)
            y += 16f
            val sortedRefs = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            sortedRefs.forEachIndexed { idx, ref ->
                val formatted = CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1)
                drawWrapped(
                    text = formatted,
                    paint = bodyPaint,
                    firstIndent = 0f,
                    hangingIndent = 24f,
                    lineHeightFactor = 1.22f,
                    extraAfter = 6f,
                    justify = false
                )
            }
        }

        drawPageFooterNumber()
        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }
}
