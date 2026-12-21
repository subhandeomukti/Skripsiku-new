package com.example.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.IchesJournalHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream

/**
 * Renderer PDF resmi sesuai template ICHES:
 * International Conference on Humanity Education and Social.
 */
object IchesPdfRenderer {

    private const val PAGE_W = 595 // A4 points (72 dpi)
    private const val PAGE_H = 842
    private val ICHES_GREEN = Color.rgb(27, 94, 32)
    private val ICHES_ACCENT_GREEN = Color.rgb(76, 175, 80)
    private val ICHES_STAR_GOLD = Color.rgb(198, 167, 0)

    fun export(
        @Suppress("UNUSED_PARAMETER") context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val normalized = IchesJournalHelper.enforceDefaults(doc)
        val pdf = PdfDocument()
        val marginL = 70f // ~2.5 cm
        val marginR = 70f
        val marginT = 62f
        val marginB = 64f
        val contentW = PAGE_W - marginL - marginR

        val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val logoLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ICHES_GREEN
            textSize = 9.8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        val borderGreenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(80, 96, 80)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val greenFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ICHES_ACCENT_GREEN
            style = Paint.Style.FILL
        }
        val greenDarkFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ICHES_GREEN
            style = Paint.Style.FILL
        }
        val goldFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ICHES_STAR_GOLD
            style = Paint.Style.FILL
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val emailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val abstractLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        // ICHES spec: Cambria 12 pt, Italic, single spacing (1 spasi)
        val abstractItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val kwBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val kwBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val chapterHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val tableCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val tableBodyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.3f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val sourceLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val runningHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val footerPage1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }

        val authorDisplay = normalized.authorName.trim().ifBlank { "Nama Penulis" }
        val authorAffiliation = normalized.campusName.trim().ifBlank { IchesJournalHelper.AFFILIATION_DEFAULT }
        val authorEmail = normalized.authorEmail.trim().ifBlank { IchesJournalHelper.EMAIL_PLACEHOLDER }
        val titleText = normalized.title.trim().ifBlank { "JUDUL ARTIKEL ICHES" }.uppercase()

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = marginT

        fun drawFooter() {
            if (pageNum == 1) {
                canvas.drawText(IchesJournalHelper.FOOTER_LINE, PAGE_W / 2f, PAGE_H - 36f, footerPage1Paint)
            } else {
                pageNumPaint.textAlign = Paint.Align.RIGHT
                canvas.drawText(pageNum.toString(), PAGE_W - marginR, PAGE_H - 36f, pageNumPaint)
            }
        }

        fun drawRunningHeader() {
            if (pageNum == 1) return
            canvas.drawText(authorDisplay.take(72), marginL, 46f, runningHeaderPaint)
            y = 70f
        }

        fun newPage() {
            drawFooter()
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
            lineHeightFactor: Float = 1.18f,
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
                        val saved = paint.textAlign
                        paint.textAlign = Paint.Align.CENTER
                        canvas.drawText(ln, leftX + width / 2f, y, paint)
                        paint.textAlign = saved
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
                    else -> canvas.drawText(ln, xStart, y, paint)
                }
                y += lineH
            }
            y += extraAfter
        }

        // Booktabs-style table (top thick rule, header bottom thin rule, table bottom rule — no vertical lines)
        fun drawBooktabsTable(table: AcademicBlock.Table) {
            if (table.headers.isEmpty()) return
            val weights = AcademicTextFormatter.computeColumnWeights(table)
            val colWidths = FloatArray(weights.size) { i -> contentW * weights[i] }
            val padH = 5f
            val padV = 4.5f
            val lineH = 11.8f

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

            fun drawRow(wrappedCells: List<List<String>>, rowH: Float, paint: Paint) {
                var cx = marginL
                colWidths.forEachIndexed { idx, w ->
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
            if (y + hdrH + 26f > PAGE_H - marginB) newPage()

            // Top rule
            val thickRule = Paint(rulePaint).apply { strokeWidth = 1.1f }
            val thinRule = Paint(rulePaint).apply { strokeWidth = 0.65f }
            canvas.drawLine(marginL, y, marginL + contentW, y, thickRule)
            drawRow(hdrWrapped, hdrH, tableHeaderTextPaint)
            canvas.drawLine(marginL, y, marginL + contentW, y, thinRule)

            table.rows.forEachIndexed { rIdx, row ->
                val (rowH, rowWrapped) = measureRow(row, tableBodyTextPaint)
                if (y + rowH > PAGE_H - marginB) {
                    canvas.drawLine(marginL, y, marginL + contentW, y, thickRule)
                    newPage()
                    canvas.drawLine(marginL, y, marginL + contentW, y, thickRule)
                    drawRow(hdrWrapped, hdrH, tableHeaderTextPaint)
                    canvas.drawLine(marginL, y, marginL + contentW, y, thinRule)
                }
                drawRow(rowWrapped, rowH, tableBodyTextPaint)
                if (rIdx < table.rows.lastIndex) {
                    canvas.drawLine(marginL, y, marginL + contentW, y, Paint(thinRule).apply { color = Color.rgb(160, 160, 160); strokeWidth = 0.45f })
                }
            }
            // Bottom rule
            canvas.drawLine(marginL, y, marginL + contentW, y, thickRule)
            y += 6f
        }

        // =================== PAGE 1 OFFICIAL ICHES HEADER ===================
        val badgeRect = RectF(marginL, 42f, marginL + 56f, 92f)
        canvas.drawRect(badgeRect, borderGreenPaint)
        // Subtle green geometric motif mimicking ICHES emblem (drawn cleanly in-app)
        val crestPath = Path().apply {
            moveTo(badgeRect.left + 8f, badgeRect.top + 31f)
            lineTo(badgeRect.centerX() - 6f, badgeRect.top + 16f)
            lineTo(badgeRect.centerX() + 4f, badgeRect.top + 25f)
            lineTo(badgeRect.right - 8f, badgeRect.top + 14f)
            lineTo(badgeRect.right - 8f, badgeRect.top + 31f)
            close()
        }
        canvas.drawPath(crestPath, greenFillPaint)
        canvas.drawCircle(badgeRect.centerX(), badgeRect.top + 12f, 3.2f, goldFillPaint)
        canvas.drawText("ICHES", badgeRect.centerX(), badgeRect.top + 43.5f, logoLabelPaint)
        // Thin dark green base stripe inside logo box
        canvas.drawRect(badgeRect.left + 4f, badgeRect.bottom - 5.5f, badgeRect.right - 4f, badgeRect.bottom - 2.5f, greenDarkFillPaint)

        // Conference title on right of badge
        canvas.drawText(IchesJournalHelper.HEADER_TITLE, badgeRect.right + 14f, badgeRect.centerY() + 3f, headerTitlePaint)

        // Horizontal black rule beneath header
        canvas.drawLine(marginL, 108f, PAGE_W - marginR, 108f, rulePaint)

        y = 136f

        // Title: ALL CAPS, Bold, Cambria/Serif 12 pt, Centered
        drawWrapped(
            text = titleText,
            paint = titlePaint,
            leftX = marginL,
            width = contentW,
            lineHeightFactor = 1.25f,
            extraAfter = 14f,
            centered = true
        )

        // Author Block (no academic titles)
        canvas.drawText("$authorDisplay\u00B9", PAGE_W / 2f, y, authorPaint)
        y += 14f
        canvas.drawText(authorAffiliation, PAGE_W / 2f, y, authorPaint)
        y += 14f
        canvas.drawText("e-mail: \u00B9$authorEmail", PAGE_W / 2f, y, emailPaint)
        y += 26f

        // Bilingual Abstract/Abstrak (Cambria 12 pt, Italic, single spacing, max 200 words per language)
        val abstractSection = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = BaitulHikmahJournalHelper.parseAbstractParts(
            rawContent = abstractSection?.content.orEmpty(),
            maxWords = IchesJournalHelper.ABSTRACT_MAX_WORDS
        )

        if (absParts.abstractEn.isNotBlank() || absParts.abstractId.isNotBlank()) {
            canvas.drawText("Abstract/Abstrak", PAGE_W / 2f, y, abstractLabelPaint)
            y += 16f
        }

        if (absParts.abstractEn.isNotBlank()) {
            val absLabel = "Abstract: "
            val lw = abstractItalicPaint.measureText(absLabel)
            canvas.drawText(absLabel, marginL, y, Paint(abstractItalicPaint).apply {
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            })
            drawWrapped(
                text = absParts.abstractEn,
                paint = abstractItalicPaint,
                leftX = marginL,
                width = contentW,
                firstIndent = lw + 2f,
                lineHeightFactor = 1.05f,
                extraAfter = 6f,
                justify = true
            )
            if (absParts.keywordsEn.isNotBlank()) {
                val kwLabel = "Keywords: "
                val klw = kwBoldPaint.measureText(kwLabel)
                if (y + 15f > PAGE_H - marginB) newPage()
                canvas.drawText(kwLabel, marginL, y, kwBoldPaint)
                drawWrapped(
                    text = absParts.keywordsEn,
                    paint = kwBodyPaint,
                    leftX = marginL,
                    width = contentW,
                    firstIndent = klw,
                    lineHeightFactor = 1.05f,
                    extraAfter = 10f
                )
            }
        }

        if (absParts.abstractId.isNotBlank()) {
            val absLabel = "Abstrak: "
            val lw = abstractItalicPaint.measureText(absLabel)
            if (y + 24f > PAGE_H - marginB) newPage()
            canvas.drawText(absLabel, marginL, y, Paint(abstractItalicPaint).apply {
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            })
            drawWrapped(
                text = absParts.abstractId,
                paint = abstractItalicPaint,
                leftX = marginL,
                width = contentW,
                firstIndent = lw + 2f,
                lineHeightFactor = 1.05f,
                extraAfter = 6f,
                justify = true
            )
            if (absParts.keywordsId.isNotBlank()) {
                val kwLabel = "Kata Kunci: "
                val klw = kwBoldPaint.measureText(kwLabel)
                if (y + 15f > PAGE_H - marginB) newPage()
                canvas.drawText(kwLabel, marginL, y, kwBoldPaint)
                drawWrapped(
                    text = absParts.keywordsId,
                    paint = kwBodyPaint,
                    leftX = marginL,
                    width = contentW,
                    firstIndent = klw,
                    lineHeightFactor = 1.05f,
                    extraAfter = 14f
                )
            }
        }

        // Body sections (A, B, C [1. Hasil, 2. Pembahasan], D)
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }
        var lastGroup = ""
        bodySections.forEach { sec ->
            val group = sec.chapterGroup.trim()
            val showGroupHeading = group.startsWith("C.", ignoreCase = true) && !group.equals(lastGroup, ignoreCase = true)
            if (showGroupHeading) {
                if (y + 40f > PAGE_H - marginB) newPage()
                canvas.drawText("C. Hasil dan Pembahasan/ Results And Discussion", marginL, y, chapterHeadingPaint)
                y += 16f
            }
            lastGroup = group

            if (y + 34f > PAGE_H - marginB) newPage()
            val isSubUnderC = group.startsWith("C.", ignoreCase = true)
            val secIndent = if (isSubUnderC) 18f else 0f
            canvas.drawText(
                sec.sectionTitle.trimEnd('.'),
                marginL + secIndent,
                y,
                if (isSubUnderC) subHeadingPaint else chapterHeadingPaint
            )
            y += 15f

            val figCapPaint = Paint(tableCaptionPaint).apply {
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val figSrcPaint = Paint(sourceLinePaint).apply {
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            val blocks = AcademicTextFormatter.parseBlocks(sec.content)
            var bi = 0
            while (bi < blocks.size) {
                when (val block = blocks[bi]) {
                    is AcademicBlock.Subheading -> {
                        if (y + 24f > PAGE_H - marginB) newPage()
                        drawWrapped(
                            text = block.text.trimEnd('.'),
                            paint = subHeadingPaint,
                            leftX = marginL + secIndent,
                            width = contentW - secIndent,
                            lineHeightFactor = 1.18f,
                            extraAfter = 4f
                        )
                    }
                    is AcademicBlock.ListItem -> {
                        drawWrapped(
                            text = "${block.marker} ${block.text}",
                            paint = bodyPaint,
                            leftX = marginL + secIndent,
                            width = contentW - secIndent,
                            hangingIndent = 18f,
                            lineHeightFactor = 1.18f,
                            extraAfter = 4f,
                            justify = true
                        )
                    }
                    is AcademicBlock.Table -> {
                        y += 2f
                        drawBooktabsTable(block)
                    }
                    is AcademicBlock.Paragraph -> {
                        val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                        if (consumedFig != null) {
                            val (nextCanvas, nextY) = FigureDiagramRenderer.drawPdfFigure(
                                entry = consumedFig.entry,
                                sourceLine = consumedFig.sourceLine,
                                leftX = marginL + secIndent,
                                availW = contentW - secIndent,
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
                        val isCaption = BaitulHikmahJournalHelper.isTableCaption(block.text)
                        val isSource = BaitulHikmahJournalHelper.isSourceLine(block.text)
                        when {
                            isCaption -> drawWrapped(
                                text = block.text,
                                paint = tableCaptionPaint,
                                lineHeightFactor = 1.15f,
                                extraAfter = 3f,
                                centered = true
                            )
                            isSource -> drawWrapped(
                                text = block.text,
                                paint = sourceLinePaint,
                                firstIndent = 0f,
                                lineHeightFactor = 1.15f,
                                extraAfter = 8f,
                                justify = false
                            )
                            else -> drawWrapped(
                                text = block.text,
                                paint = bodyPaint,
                                firstIndent = 24f,
                                lineHeightFactor = 1.18f,
                                extraAfter = 6f,
                                justify = true
                            )
                        }
                    }
                }
                bi++
            }
            y += 8f
        }

        // Daftar Pustaka/ References (cited only, alphabetical A-Z, APA 7)
        if (references.isNotEmpty()) {
            if (y + 44f > PAGE_H - marginB) newPage()
            canvas.drawText("Daftar Pustaka/ References", marginL, y, chapterHeadingPaint)
            y += 16f
            val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            citedSorted.forEachIndexed { idx, ref ->
                val formatted = CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1)
                drawWrapped(
                    text = formatted,
                    paint = bodyPaint,
                    firstIndent = 0f,
                    hangingIndent = 24f,
                    lineHeightFactor = 1.16f,
                    extraAfter = 6f,
                    justify = false
                )
            }
        }

        drawFooter()
        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }
}
