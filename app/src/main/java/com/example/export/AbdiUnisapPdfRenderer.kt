package com.example.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AbdiUnisapJournalHelper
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
 * Renderer PDF resmi sesuai template:
 * ABDI UNISAP: Jurnal Pengabdian Kepada Masyarakat.
 */
object AbdiUnisapPdfRenderer {

    private const val PAGE_W = 595 // A4 points (72 dpi)
    private const val PAGE_H = 842
    private val BRAND_SLATE = Color.rgb(66, 73, 73)
    private val BRAND_TEAL = Color.rgb(0, 121, 140)
    private val BRAND_GOLD = Color.rgb(212, 160, 23)
    private val RULE_DARK = Color.rgb(33, 37, 41)

    fun export(
        @Suppress("UNUSED_PARAMETER") context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val normalized = AbdiUnisapJournalHelper.enforceDefaults(doc)
        val pdf = PdfDocument()
        val marginL = 70f // ~2.5 cm
        val marginR = 70f
        val marginT = 92f // leave room for repeating journal header
        val marginB = 62f
        val contentW = PAGE_W - marginL - marginR

        val hdrTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val hdrMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = RULE_DARK
            style = Paint.Style.STROKE
            strokeWidth = 1.0f
        }
        val thinRulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 120, 120)
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val authorBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val authorMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val boxHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val infoLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val infoBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        // Template spec: ABSTRAK Times New Roman 10 pt, spasi tunggal, justify
        val abstractBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val licenseItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val sectionHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subHeadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.8f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        // Template spec: Isi artikel Times New Roman 11 pt, spasi 1.15
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val tableCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.4f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val tableBodyTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(75, 85, 99)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }
        val pageBadgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_SLATE
            style = Paint.Style.FILL
        }
        val pageBadgeNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val badgeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BRAND_SLATE
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val badgeTealFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_TEAL; style = Paint.Style.FILL }
        val badgeGoldFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND_GOLD; style = Paint.Style.FILL }
        val badgeLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 5.4f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val authorDisplay = normalized.authorName.trim().ifBlank { "Nama Penulis" }
        val affiliation = normalized.campusName.trim().ifBlank { AbdiUnisapJournalHelper.AFFILIATION_DEFAULT }
        val email = normalized.authorEmail.trim().ifBlank { AbdiUnisapJournalHelper.EMAIL_PLACEHOLDER }
        val titleText = normalized.title.trim().ifBlank { "JUDUL ARTIKEL PENGABDIAN KEPADA MASYARAKAT" }.uppercase()
        val volumeText = AbdiUnisapJournalHelper.volumeLine(normalized.year)

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = marginT

        fun drawHeaderAndFooterChrome() {
            // Geometric ABDI UNISAP cover badge (top-left)
            val badge = RectF(marginL, 28f, marginL + 42f, 74f)
            canvas.drawRect(badge, Paint().apply { color = Color.WHITE; style = Paint.Style.FILL })
            canvas.drawRect(badge, badgeStrokePaint)
            canvas.drawRect(badge.left + 3f, badge.top + 11f, badge.centerX() - 1f, badge.bottom - 14f, badgeGoldFill)
            canvas.drawRect(badge.centerX() + 1f, badge.top + 11f, badge.right - 3f, badge.bottom - 14f, badgeTealFill)
            canvas.drawRect(badge.left + 3f, badge.bottom - 11f, badge.right - 3f, badge.bottom - 3f, badgeGoldFill)
            canvas.drawText("ABDI UNISAP", badge.centerX(), badge.top + 8.5f, badgeLabelPaint)

            val infoX = badge.right + 12f
            canvas.drawText(AbdiUnisapJournalHelper.JOURNAL_TITLE, infoX, 38f, hdrTitlePaint)
            canvas.drawText(volumeText, infoX, 49f, hdrMetaPaint)
            canvas.drawText(AbdiUnisapJournalHelper.ISSN_LINE, infoX, 59f, hdrMetaPaint)
            canvas.drawText(AbdiUnisapJournalHelper.WEBSITE_LINE, infoX, 68.5f, hdrMetaPaint)
            canvas.drawText(AbdiUnisapJournalHelper.EMAIL_LINE, infoX, 78f, hdrMetaPaint)
            canvas.drawLine(marginL, 84f, PAGE_W - marginR, 84f, rulePaint)

            // Footer: right-aligned journal label + dark slate page number square
            val badgeW = 22f
            val badgeH = 19f
            val badgeRight = PAGE_W - marginR
            val badgeTop = PAGE_H - 42f
            canvas.drawRect(badgeRight - badgeW, badgeTop, badgeRight, badgeTop + badgeH, pageBadgeBgPaint)
            canvas.drawText(pageNum.toString(), badgeRight - badgeW / 2f, badgeTop + 13f, pageBadgeNumPaint)
            canvas.drawText(
                "${AbdiUnisapJournalHelper.JOURNAL_TITLE} | $volumeText",
                badgeRight - badgeW - 8f,
                badgeTop + 12.5f,
                footerTextPaint
            )
        }

        fun newPage() {
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas
            y = marginT + 8f
            drawHeaderAndFooterChrome()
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
            extraAfter: Float = 5f,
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
                            val totalW = parts.sumOf { paint.measureText(it).toDouble() }.toFloat()
                            val gap = ((lineAvail - totalW) / (parts.size - 1)).coerceAtLeast(paint.measureText(" "))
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

        // Booktabs-style horizontal table (Tabel 1. ...)
        fun drawBooktabsTable(table: AcademicBlock.Table) {
            if (table.headers.isEmpty()) return
            val weights = AcademicTextFormatter.computeColumnWeights(table)
            val colWidths = FloatArray(weights.size) { i -> contentW * weights[i] }
            val padH = 5f
            val padV = 4.5f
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
            canvas.drawLine(marginL, y, marginL + contentW, y, rulePaint)
            drawRow(hdrWrapped, hdrH, tableHeaderTextPaint)
            canvas.drawLine(marginL, y, marginL + contentW, y, thinRulePaint)

            table.rows.forEach { row ->
                val (rowH, rowWrapped) = measureRow(row, tableBodyTextPaint)
                if (y + rowH > PAGE_H - marginB) {
                    canvas.drawLine(marginL, y, marginL + contentW, y, rulePaint)
                    newPage()
                    canvas.drawLine(marginL, y, marginL + contentW, y, rulePaint)
                    drawRow(hdrWrapped, hdrH, tableHeaderTextPaint)
                    canvas.drawLine(marginL, y, marginL + contentW, y, thinRulePaint)
                }
                drawRow(rowWrapped, rowH, tableBodyTextPaint)
            }
            canvas.drawLine(marginL, y, marginL + contentW, y, rulePaint)
            y += 6f
        }

        drawHeaderAndFooterChrome()
        y = 110f

        // Title: Indonesian ALL CAPS Bold Times New Roman 14 pt Centered
        drawWrapped(
            text = titleText,
            paint = titlePaint,
            leftX = marginL,
            width = contentW,
            lineHeightFactor = 1.25f,
            extraAfter = 12f,
            centered = true
        )

        // Author Block
        canvas.drawText("$authorDisplay\u00B9*", PAGE_W / 2f, y, authorBoldPaint)
        y += 13f
        canvas.drawText("$affiliation\u00B9", PAGE_W / 2f, y, authorMetaPaint)
        y += 12.5f
        canvas.drawText(email, PAGE_W / 2f, y, authorMetaPaint)
        y += 12.5f
        canvas.drawText("Nomor WA: [Mohon Diisi untuk Kepentingan Korespondensi]", PAGE_W / 2f, y, authorMetaPaint)
        y += 16f

        // 2-Column Info Artikel | ABSTRAK table with horizontal top/bottom borders
        val absSection = sections.firstOrNull { BaitulHikmahJournalHelper.isAbstractSection(it) }
        val absParts = AbdiUnisapJournalHelper.parseAbstractParts(absSection?.content.orEmpty())
        val leftColW = 118f
        val colGap = 16f
        val rightColX = marginL + leftColW + colGap
        val rightColW = contentW - leftColW - colGap

        val absLines = wrapLines(absParts.abstractId, abstractBodyPaint, rightColW, rightColW)
        val absLineH = 11.4f
        val leftEntries = buildList {
            add("Masuk:" to "-- Desember ${normalized.year.ifBlank { "2026" }}")
            add("Diterima:" to "-- Desember ${normalized.year.ifBlank { "2026" }}")
            add("Diterbitkan:" to "-- Desember ${normalized.year.ifBlank { "2026" }}")
        }
        val kwList = absParts.keywords.ifEmpty { listOf("Pengabdian", "Mitra", "Pemberdayaan") }
        val leftEstimatedH = 20f + leftEntries.size * 22f + 16f + kwList.size * 11.5f + 10f
        val rightEstimatedH = 20f + absLines.size * absLineH + 10f
        val boxTopY = y
        val boxH = maxOf(leftEstimatedH, rightEstimatedH)

        // Top border
        canvas.drawLine(marginL, boxTopY, marginL + contentW, boxTopY, rulePaint)
        // Column headers
        val hdrY = boxTopY + 13f
        val savedAlign = boxHeadingPaint.textAlign
        boxHeadingPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("Info Artikel", marginL + leftColW / 2f, hdrY, boxHeadingPaint)
        canvas.drawText("ABSTRAK", rightColX + rightColW / 2f, hdrY, boxHeadingPaint)
        boxHeadingPaint.textAlign = savedAlign
        canvas.drawLine(marginL, hdrY + 5f, marginL + leftColW, hdrY + 5f, thinRulePaint)
        canvas.drawLine(rightColX, hdrY + 5f, rightColX + rightColW, hdrY + 5f, thinRulePaint)

        // Left column content
        var ly = hdrY + 18f
        canvas.drawText("Histori Artikel:", marginL, ly, infoLabelPaint)
        ly += 12f
        leftEntries.forEach { (k, v) ->
            canvas.drawText(k, marginL, ly, infoLabelPaint)
            ly += 10.5f
            canvas.drawText(v, marginL, ly, infoBodyPaint)
            ly += 12f
        }
        ly += 4f
        canvas.drawText("Kata Kunci:", marginL, ly, infoLabelPaint)
        ly += 11.5f
        kwList.forEachIndexed { idx, kw ->
            val suffix = if (idx == kwList.lastIndex) "." else ";"
            canvas.drawText("$kw$suffix", marginL, ly, infoBodyPaint)
            ly += 11f
        }

        // Right column content (10 pt single-spaced justified)
        var ry = hdrY + 17f
        absLines.forEachIndexed { idx, ln ->
            val isLast = idx == absLines.lastIndex
            if (!isLast) {
                val parts = ln.split(" ").filter { it.isNotBlank() }
                if (parts.size > 1) {
                    val totalW = parts.sumOf { abstractBodyPaint.measureText(it).toDouble() }.toFloat()
                    val gap = ((rightColW - totalW) / (parts.size - 1)).coerceAtLeast(abstractBodyPaint.measureText(" "))
                    var cx = rightColX
                    parts.forEach { w ->
                        canvas.drawText(w, cx, ry, abstractBodyPaint)
                        cx += abstractBodyPaint.measureText(w) + gap
                    }
                } else {
                    canvas.drawText(ln, rightColX, ry, abstractBodyPaint)
                }
            } else {
                canvas.drawText(ln, rightColX, ry, abstractBodyPaint)
            }
            ry += absLineH
        }

        val boxBottomY = maxOf(boxTopY + boxH, maxOf(ly, ry) + 6f)
        canvas.drawLine(marginL, boxBottomY, marginL + contentW, boxBottomY, rulePaint)

        // License line right-aligned + small CC BY-SA box
        val licY = boxBottomY + 14f
        val ccBoxW = 46f
        val ccBoxH = 14f
        val ccRect = RectF(PAGE_W - marginR - ccBoxW, licY - 10f, PAGE_W - marginR, licY + 4f)
        canvas.drawRect(ccRect, Paint().apply { color = Color.BLACK; style = Paint.Style.FILL })
        canvas.drawText(
            "CC BY-SA",
            ccRect.centerX(),
            ccRect.centerY() + 2.8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 7.4f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
        )
        licenseItalicPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(AbdiUnisapJournalHelper.LICENSE_LINE, ccRect.left - 6f, licY, licenseItalicPaint)
        licenseItalicPaint.textAlign = Paint.Align.LEFT

        y = licY + 24f

        // Body sections (PENDAHULUAN, METODE PELAKSANAAN, HASIL DAN PEMBAHASAN, PENUTUP, mandatory statements)
        val bodySections = sections.filterNot { BaitulHikmahJournalHelper.isAbstractSection(it) }
        bodySections.forEach { sec ->
            if (y + 38f > PAGE_H - marginB) newPage()
            canvas.drawText(sec.sectionTitle.trimEnd('.').uppercase(), marginL, y, sectionHeadingPaint)
            y += 15f

            val figCapPaint = Paint(tableCaptionPaint).apply {
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val figSrcPaint = Paint(licenseItalicPaint).apply {
                textSize = 9.4f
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
                            lineHeightFactor = 1.2f,
                            extraAfter = 4f
                        )
                    }
                    is AcademicBlock.ListItem -> {
                        drawWrapped(
                            text = "${block.marker} ${block.text}",
                            paint = bodyPaint,
                            hangingIndent = 18f,
                            lineHeightFactor = 1.22f,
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
                                leftX = marginL,
                                availW = contentW,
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
                                lineHeightFactor = 1.16f,
                                extraAfter = 3f,
                                centered = true
                            )
                            isSource -> drawWrapped(
                                text = block.text,
                                paint = licenseItalicPaint,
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
            y += 8f
        }

        // DAFTAR PUSTAKA (APA 7th, alphabetical, cited-only)
        if (references.isNotEmpty()) {
            if (y + 44f > PAGE_H - marginB) newPage()
            canvas.drawText("DAFTAR PUSTAKA", marginL, y, sectionHeadingPaint)
            y += 15f
            val citedSorted = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            citedSorted.forEachIndexed { idx, ref ->
                val formatted = CitationFormatter.formatBibliography(ref, CitationStyle.APA7, idx + 1)
                drawWrapped(
                    text = formatted,
                    paint = bodyPaint,
                    firstIndent = 0f,
                    hangingIndent = 24f,
                    lineHeightFactor = 1.2f,
                    extraAfter = 5f,
                    justify = false
                )
            }
        }

        pdf.finishPage(page)
        FileOutputStream(outFile).use { pdf.writeTo(it) }
        pdf.close()
        return outFile
    }
}
