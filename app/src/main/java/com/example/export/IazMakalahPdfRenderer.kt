package com.example.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream

/**
 * Renderer PDF resmi sesuai template 8 halaman Makalah Wajib Institut KH. Abu Zairi:
 * - Page 1: Cover berlogo resmi Institut Kiai Haji Abu Zairi
 * - Page 2: KATA PENGANTAR (ttd kanan "Bondowoso, [Tanggal Bulan Tahun]")
 * - Page 3: DAFTAR ISI (pemimpin titik + nomor halaman aktual + catatan heading)
 * - Page 4+: BAB I PENDAHULUAN (1.1–1.4)
 * - BAB II PEMBAHASAN (2.1+)
 * - BAB III PENUTUP (3.1–3.2)
 * - DAFTAR PUSTAKA (APA 7th Edition)
 * - LAMPIRAN (opsional jika berisi konten)
 */
object IazMakalahPdfRenderer {

    private const val PAGE_W = 595 // A4 72 dpi
    private const val PAGE_H = 842

    fun export(
        context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val norm = IazMakalahHelper.enforceDefaults(doc)
        // Two-pass layout so Daftar Isi prints real page numbers
        val pageMap = renderPass(context, null, norm, sections, references, emptyMap())
        renderPass(context, outFile, norm, sections, references, pageMap)
        return outFile
    }

    private fun renderPass(
        context: Context,
        outFile: File?,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>,
        tocPages: Map<String, Int>
    ): Map<String, Int> {
        val computedPages = mutableMapOf<String, Int>()
        val pdf = PdfDocument()
        val marginL = (doc.marginLeftCm * 28.35).toFloat().coerceIn(56f, 108f)
        val marginR = (doc.marginRightCm * 28.35).toFloat().coerceIn(56f, 108f)
        val marginT = (doc.marginTopCm * 28.35).toFloat().coerceIn(64f, 114f)
        val marginB = (doc.marginBottomCm * 28.35).toFloat().coerceIn(64f, 108f)
        val maxW = PAGE_W - marginL - marginR

        val coverTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val coverSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val coverBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val chapterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val bodyItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val footnotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#64748B")
            strokeWidth = 0.8f
        }

        val lineH = 18.5f

        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = page.canvas
        var y = marginT

        fun drawFooterPageNum() {
            canvas.drawText(pageNum.toString(), PAGE_W / 2f, PAGE_H - 36f, pageNumPaint)
        }

        fun newPage() {
            drawFooterPageNum()
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = page.canvas
            y = marginT
        }

        fun drawCenteredWrapped(text: String, paint: Paint, stepH: Float, extraAfter: Float = 0f) {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return
            var line = ""
            for (w in words) {
                val cand = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(cand) > maxW && line.isNotEmpty()) {
                    if (y + stepH > PAGE_H - marginB) newPage()
                    canvas.drawText(line, PAGE_W / 2f, y, paint)
                    y += stepH
                    line = w
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) {
                if (y + stepH > PAGE_H - marginB) newPage()
                canvas.drawText(line, PAGE_W / 2f, y, paint)
                y += stepH
            }
            y += extraAfter
        }

        fun drawJustifiedOrLeft(
            text: String,
            paint: Paint,
            firstIndent: Float = 0f,
            hangingIndent: Float = 0f,
            stepH: Float = lineH,
            extraAfter: Float = 6f,
            justify: Boolean = true
        ) {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return
            val lines = mutableListOf<String>()
            var line = ""
            var isFirst = true
            for (w in words) {
                val leftOff = if (isFirst) firstIndent else hangingIndent
                val avail = (maxW - leftOff).coerceAtLeast(80f)
                val cand = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(cand) > avail && line.isNotEmpty()) {
                    lines += line
                    line = w
                    isFirst = false
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) lines += line

            lines.forEachIndexed { idx, ln ->
                if (y + stepH > PAGE_H - marginB) newPage()
                val leftOff = if (idx == 0) firstIndent else hangingIndent
                val startX = marginL + leftOff
                val isLast = idx == lines.lastIndex
                val tokens = ln.split(" ").filter { it.isNotBlank() }
                if (justify && !isLast && tokens.size > 1) {
                    val wordsW = tokens.sumOf { paint.measureText(it).toDouble() }.toFloat()
                    val avail = maxW - leftOff
                    val gap = ((avail - wordsW) / (tokens.size - 1)).coerceAtLeast(paint.measureText(" "))
                    var cx = startX
                    tokens.forEach { tk ->
                        canvas.drawText(tk, cx, y, paint)
                        cx += paint.measureText(tk) + gap
                    }
                } else {
                    canvas.drawText(ln, startX, y, paint)
                }
                y += stepH
            }
            y += extraAfter
        }

        val subOffset = 22.7f // ~0.8 cm sejajar huruf pertama judul subbab
        val numberedSubRegex = Regex("^(\\d+\\.\\d+(?:\\.\\d+)*)\\.?\\s+(.+)$")

        fun drawSubheading(text: String) {
            val m = numberedSubRegex.find(text.trim())
            if (m != null) {
                if (y + lineH > PAGE_H - marginB) newPage()
                canvas.drawText(m.groupValues[1], marginL, y, headingPaint)
                drawJustifiedOrLeft(
                    m.groupValues[2],
                    headingPaint,
                    firstIndent = subOffset,
                    hangingIndent = subOffset,
                    stepH = lineH,
                    extraAfter = 4f,
                    justify = false
                )
            } else {
                drawJustifiedOrLeft(text, headingPaint, justify = false, extraAfter = 4f)
            }
        }

        fun drawBibSpans(
            spans: List<com.example.data.network.BibSpan>,
            hangingIndent: Float = 36f, // 1,27 cm
            stepH: Float = 24f // spasi ganda
        ) {
            data class Chunk(val text: String, val italic: Boolean)
            val chunks = mutableListOf<Chunk>()
            spans.forEach { sp ->
                val parts = Regex("\\S+|\\s+").findAll(sp.text).map { it.value }
                parts.forEach { part ->
                    if (part.isNotEmpty()) chunks += Chunk(part, sp.italic)
                }
            }
            val lines = mutableListOf<List<Chunk>>()
            var currentLine = mutableListOf<Chunk>()
            var currentW = 0f
            var lineIdx = 0
            for (ch in chunks) {
                val p = if (ch.italic) bodyItalicPaint else bodyPaint
                val w = p.measureText(ch.text)
                val leftOff = if (lineIdx == 0) 0f else hangingIndent
                val avail = (maxW - leftOff).coerceAtLeast(80f)
                if (ch.text.isBlank()) {
                    if (currentLine.isNotEmpty()) {
                        currentLine += ch
                        currentW += w
                    }
                } else if (currentW + w > avail && currentLine.isNotEmpty()) {
                    while (currentLine.isNotEmpty() && currentLine.last().text.isBlank()) {
                        currentLine.removeAt(currentLine.lastIndex)
                    }
                    lines += currentLine
                    currentLine = mutableListOf(ch)
                    currentW = w
                    lineIdx++
                } else {
                    currentLine += ch
                    currentW += w
                }
            }
            if (currentLine.isNotEmpty()) {
                while (currentLine.isNotEmpty() && currentLine.last().text.isBlank()) {
                    currentLine.removeAt(currentLine.lastIndex)
                }
                if (currentLine.isNotEmpty()) lines += currentLine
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
        }

        val tblHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(241, 245, 249); style = Paint.Style.FILL }
        val tblBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(51, 65, 85); style = Paint.Style.STROKE; strokeWidth = 0.7f }
        val tblHdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.5f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
        val tblBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.2f; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL) }

        fun wrapCell(text: String, paint: Paint, w: Float): List<String> {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return listOf("")
            val out = mutableListOf<String>()
            var ln = ""
            for (word in words) {
                val cand = if (ln.isEmpty()) word else "$ln $word"
                if (paint.measureText(cand) > w && ln.isNotEmpty()) {
                    out += ln
                    ln = word
                } else ln = cand
            }
            if (ln.isNotEmpty()) out += ln
            return out
        }

        fun drawTable(table: AcademicBlock.Table) {
            if (table.headers.isEmpty()) return
            val weights = AcademicTextFormatter.computeColumnWeights(table)
            val colW = FloatArray(weights.size) { i -> maxW * weights[i] }
            val padH = 5f
            val padV = 5f
            val rowLineH = 11.8f

            fun measure(cells: List<String>, p: Paint): Pair<Float, List<List<String>>> {
                val wrapped = colW.mapIndexed { i, cw ->
                    wrapCell(cells.getOrElse(i) { "" }, p, (cw - padH * 2f).coerceAtLeast(18f))
                }
                val maxL = wrapped.maxOf { it.size }.coerceAtLeast(1)
                return (maxL * rowLineH + padV * 2f) to wrapped
            }

            fun drawRow(cells: List<List<String>>, rowH: Float, p: Paint, isHdr: Boolean) {
                var cx = marginL
                if (isHdr) canvas.drawRect(marginL, y, marginL + maxW, y + rowH, tblHeaderBg)
                colW.forEachIndexed { i, cw ->
                    canvas.drawRect(cx, y, cx + cw, y + rowH, tblBorder)
                    var ty = y + padV + p.textSize * 0.9f
                    cells.getOrElse(i) { listOf("") }.forEach { line ->
                        canvas.drawText(line, cx + padH, ty, p)
                        ty += rowLineH
                    }
                    cx += cw
                }
                y += rowH
            }

            val (hdrH, hdrW) = measure(table.headers, tblHdrPaint)
            if (y + hdrH + 20f > PAGE_H - marginB) newPage()
            drawRow(hdrW, hdrH, tblHdrPaint, true)
            table.rows.forEach { r ->
                val (rH, rW) = measure(r, tblBodyPaint)
                if (y + rH > PAGE_H - marginB) {
                    newPage()
                    drawRow(hdrW, hdrH, tblHdrPaint, true)
                }
                drawRow(rW, rH, tblBodyPaint, false)
            }
            y += 10f
        }

        // ============ PAGE 1: COVER ============
        y = 110f
        canvas.drawText("MAKALAH", PAGE_W / 2f, y, coverTitlePaint)
        y += 30f
        drawCenteredWrapped(doc.title.ifBlank { "[JUDUL MAKALAH]" }.uppercase(), coverTitlePaint, 20f, 18f)

        canvas.drawText("Makalah ini disusun untuk memenuhi tugas mata kuliah:", PAGE_W / 2f, y, coverSubPaint)
        y += 20f
        drawCenteredWrapped(doc.courseName.ifBlank { "[NAMA MATA KULIAH]" }.uppercase(), coverBoldPaint, 18f, 4f)
        canvas.drawText("Dosen Pengampu: ${doc.lecturerName.ifBlank { "[NAMA DOSEN]" }}", PAGE_W / 2f, y, coverSubPaint)
        y += 34f

        // Official logo from template PDF (or custom uploaded logo if user replaced it)
        val logoBitmap = doc.logoLocalPath.takeIf { it.isNotBlank() && File(it).exists() }
            ?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
            ?: runCatching { IazMakalahLogoProvider.loadBitmap(context) }.getOrNull()
        if (logoBitmap != null) {
            val targetH = 148f
            val aspect = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
            val drawW = targetH * aspect
            val left = (PAGE_W - drawW) / 2f
            canvas.drawBitmap(logoBitmap, null, RectF(left, y, left + drawW, y + targetH), null)
            y += targetH + 34f
        } else {
            y += 120f
        }

        canvas.drawText("Disusun oleh:", PAGE_W / 2f, y, coverSubPaint)
        y += 20f
        canvas.drawText(doc.authorName.ifBlank { "Nama penulis" }, PAGE_W / 2f, y, coverBoldPaint)
        y += 19f
        canvas.drawText(
            if (doc.nim.isNotBlank()) "NIM ${doc.nim.uppercase()}" else "NIM PENULIS",
            PAGE_W / 2f, y, coverSubPaint
        )
        y += 42f

        canvas.drawText(IazMakalahHelper.formatProdiCoverLine(doc.studyProgram), PAGE_W / 2f, y, coverBoldPaint)
        y += 20f
        canvas.drawText(IazMakalahHelper.COVER_INSTITUTION, PAGE_W / 2f, y, coverBoldPaint)
        y += 20f
        canvas.drawText(IazMakalahHelper.COVER_CITY, PAGE_W / 2f, y, coverBoldPaint)
        y += 20f
        canvas.drawText(doc.year.ifBlank { IazMakalahHelper.DEFAULT_YEAR }, PAGE_W / 2f, y, coverBoldPaint)

        // ============ PAGE 2: KATA PENGANTAR (OPSIONAL) ============
        val kataPengantarSec = sections.firstOrNull {
            it.sectionTitle.contains("kata pengantar", ignoreCase = true)
        }
        val showKataPengantar = doc.includeKataPengantar && (kataPengantarSec != null || sections.isEmpty())
        if (showKataPengantar) {
            newPage()
            computedPages["KATA_PENGANTAR"] = pageNum
            canvas.drawText("KATA PENGANTAR", PAGE_W / 2f, y, chapterPaint)
            y += 28f
            val kpParts = IazMakalahHelper.splitKataPengantar(
                kataPengantarSec?.content.orEmpty(),
                doc.authorName,
                doc.nim
            )
            val kpBody = kpParts.bodyParagraphs.ifBlank {
                "Puji syukur ke hadirat Tuhan Yang Maha Esa atas rahmat dan hidayah-Nya sehingga makalah ini dapat diselesaikan. Ucapan terima kasih disampaikan kepada dosen pengampu serta semua pihak yang telah membantu penyusunan makalah ini."
            }
            AcademicTextFormatter.parseBlocks(kpBody).forEach { b ->
                when (b) {
                    is AcademicBlock.Subheading -> drawJustifiedOrLeft(b.text, headingPaint, justify = false, extraAfter = 4f)
                    is AcademicBlock.ListItem -> drawJustifiedOrLeft("${b.marker} ${b.text}", bodyPaint, hangingIndent = 18f, extraAfter = 3f)
                    is AcademicBlock.Table -> drawTable(b)
                    is AcademicBlock.Paragraph -> drawJustifiedOrLeft(b.text, bodyPaint, firstIndent = 26f, extraAfter = 8f)
                }
            }
            val rightEdge = PAGE_W - marginR
            val rightSub = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
            y += 24f
            if (y + 110f > PAGE_H - marginB) newPage()
            canvas.drawText(kpParts.placeDateLine, rightEdge, y, rightSub)
            y += 20f
            canvas.drawText(kpParts.roleLine, rightEdge, y, rightSub)
            y += 58f
            canvas.drawText(kpParts.authorLine, rightEdge, y, rightSub)
            if (kpParts.nimLine.isNotBlank()) {
                y += 18f
                canvas.drawText(kpParts.nimLine, rightEdge, y, rightSub)
            }
        }

        // ============ PAGE 3: DAFTAR ISI ============
        newPage()
        canvas.drawText("DAFTAR ISI", PAGE_W / 2f, y, chapterPaint)
        y += 28f

        val bab1Sections = sections.filter { it.chapterGroup.equals(IazMakalahHelper.BAB_I_GROUP, ignoreCase = true) }
        val bab2Sections = sections.filter { it.chapterGroup.contains("PEMBAHASAN", ignoreCase = true) }
        val bab3Sections = sections.filter { it.chapterGroup.contains("PENUTUP", ignoreCase = true) }
        val lampiranSections = sections.filter { IazMakalahHelper.isLampiranSection(it) && it.content.isNotBlank() }

        fun drawTocRow(label: String, pageKey: String, indent: Float, isBold: Boolean) {
            val p = if (isBold) headingPaint else bodyPaint
            val pgText = tocPages[pageKey]?.toString() ?: " "
            val displayLabel = if (label.length > 52) label.take(49).trimEnd() + "..." else label
            if (y + 19f > PAGE_H - marginB) newPage()
            val labelX = marginL + indent
            val labelW = p.measureText(displayLabel)
            val pgW = p.measureText(pgText)
            val rightX = PAGE_W - marginR
            canvas.drawText(displayLabel, labelX, y, p)
            canvas.drawText(pgText, rightX - pgW, y, p)
            val dotStart = labelX + labelW + 6f
            val dotEnd = rightX - pgW - 8f
            if (dotEnd > dotStart + 10f) {
                val dotW = bodyPaint.measureText(".")
                val count = ((dotEnd - dotStart) / (dotW * 1.4f)).toInt().coerceAtLeast(1)
                val dots = buildString {
                    repeat(count) { append(". ") }
                }.trimEnd()
                canvas.save()
                canvas.clipRect(dotStart, y - 12f, dotEnd, y + 6f)
                canvas.drawText(dots, dotStart, y, bodyPaint)
                canvas.restore()
            }
            y += 19f
        }

        val figures = FigureHelper.extractFigures(sections)
        if (showKataPengantar) {
            drawTocRow("KATA PENGANTAR", "KATA_PENGANTAR", 0f, true)
        }
        if (figures.isNotEmpty()) {
            drawTocRow("DAFTAR GAMBAR", "DAFTAR_GAMBAR", 0f, true)
        }
        drawTocRow("BAB I PENDAHULUAN", "BAB_I", 0f, true)
        bab1Sections.forEach { sec ->
            drawTocRow(sec.sectionTitle.trimEnd('.'), "SEC_${sec.id}", 18f, false)
        }
        drawTocRow("BAB II PEMBAHASAN", "BAB_II", 0f, true)
        bab2Sections.forEach { sec ->
            drawTocRow(sec.sectionTitle.trimEnd('.'), "SEC_${sec.id}", 18f, false)
        }
        drawTocRow("BAB III PENUTUP", "BAB_III", 0f, true)
        bab3Sections.forEach { sec ->
            drawTocRow(sec.sectionTitle.trimEnd('.'), "SEC_${sec.id}", 18f, false)
        }
        val sortedRefs = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
        if (sortedRefs.isNotEmpty()) {
            drawTocRow("DAFTAR PUSTAKA", "DAFTAR_PUSTAKA", 0f, true)
        }
        if (lampiranSections.isNotEmpty()) {
            drawTocRow("LAMPIRAN", "LAMPIRAN", 0f, true)
        }
        y += 18f
        drawJustifiedOrLeft(IazMakalahHelper.TOC_NOTE, notePaint, justify = true, stepH = 16f, extraAfter = 6f)

        if (figures.isNotEmpty()) {
            newPage()
            computedPages["DAFTAR_GAMBAR"] = pageNum
            canvas.drawText("DAFTAR GAMBAR", PAGE_W / 2f, y, chapterPaint)
            y += 28f
            figures.forEach { fig ->
                drawJustifiedOrLeft(fig.rawCaption, bodyPaint, justify = false, stepH = 16f, extraAfter = 6f)
            }
        }

        fun renderChapter(chapterLines: List<String>, pageKey: String, chapterSecs: List<DocumentSection>) {
            if (chapterSecs.isEmpty()) return
            newPage()
            computedPages[pageKey] = pageNum
            chapterLines.forEach { cl ->
                canvas.drawText(cl, PAGE_W / 2f, y, chapterPaint)
                y += 18f
            }
            y += 12f
            chapterSecs.forEach { sec ->
                if (y + 32f > PAGE_H - marginB) newPage()
                computedPages["SEC_${sec.id}"] = pageNum
                var titleClean = sec.sectionTitle.trimEnd('.')
                if (titleClean.endsWith(" perguruan ti", ignoreCase = true)) {
                    titleClean += "nggi"
                } else if (titleClean.endsWith(" pergese", ignoreCase = true)) {
                    titleClean += "ran"
                }
                drawSubheading(titleClean)
                val strippedContent = IazMakalahHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
                val rawBlocks = AcademicTextFormatter.parseBlocks(strippedContent)
                val blocks = AcademicTextFormatter.filterOutDuplicateHeading(titleClean, rawBlocks)
                val figCapPaint = Paint(bodyPaint).apply {
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                }
                val figSrcPaint = Paint(bodyItalicPaint).apply {
                    textSize = 9.5f
                }
                var bi = 0
                while (bi < blocks.size) {
                    when (val b = blocks[bi]) {
                        is AcademicBlock.Subheading -> drawSubheading(b.text.trimEnd('.'))
                        is AcademicBlock.ListItem -> drawJustifiedOrLeft("${b.marker} ${b.text}", bodyPaint, firstIndent = subOffset, hangingIndent = subOffset + 18f, extraAfter = 4f)
                        is AcademicBlock.Table -> drawTable(b)
                        is AcademicBlock.Paragraph -> {
                            val consumedFig = FigureHelper.consumeFigureBlock(blocks, bi)
                            if (consumedFig != null) {
                                val (nextCanvas, nextY) = FigureDiagramRenderer.drawPdfFigure(
                                    entry = consumedFig.entry,
                                    sourceLine = consumedFig.sourceLine,
                                    leftX = marginL + subOffset,
                                    availW = maxW - subOffset,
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
                            if (t.startsWith("---") || t.startsWith("–—") || t == "___") {
                                if (y + 18f > PAGE_H - marginB) newPage()
                                y += 6f
                                canvas.drawLine(marginL + subOffset, y, marginL + subOffset + 130f, y, dividerPaint)
                                y += 8f
                            } else if (t.startsWith("[") && Regex("^\\[\\d+]").containsMatchIn(t)) {
                                drawJustifiedOrLeft(t, footnotePaint, firstIndent = subOffset, hangingIndent = subOffset + 14f, stepH = 14f, extraAfter = 4f)
                            } else {
                                drawJustifiedOrLeft(b.text, bodyPaint, firstIndent = subOffset, hangingIndent = subOffset, extraAfter = 7f)
                            }
                        }
                    }
                    bi++
                }
                y += 6f
            }
        }

        // ============ BAB I, II, III ============
        renderChapter(listOf("BAB I", "PENDAHULUAN"), "BAB_I", bab1Sections)
        renderChapter(listOf("BAB II", "PEMBAHASAN"), "BAB_II", bab2Sections)
        renderChapter(listOf("BAB III", "PENUTUP"), "BAB_III", bab3Sections)

        // ============ DAFTAR PUSTAKA (APA 7: hanging indent 1,27 cm, spasi ganda, judul miring) ============
        if (sortedRefs.isNotEmpty()) {
            newPage()
            computedPages["DAFTAR_PUSTAKA"] = pageNum
            canvas.drawText("DAFTAR PUSTAKA", PAGE_W / 2f, y, chapterPaint)
            y += 26f
            sortedRefs.forEachIndexed { idx, ref ->
                val spans = CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1)
                drawBibSpans(spans, hangingIndent = 36f, stepH = 24f)
            }
        }

        // ============ LAMPIRAN (opsional jika berisi konten) ============
        if (lampiranSections.isNotEmpty()) {
            newPage()
            computedPages["LAMPIRAN"] = pageNum
            canvas.drawText("LAMPIRAN", PAGE_W / 2f, y, chapterPaint)
            y += 26f
            val lampFigCapPaint = Paint(bodyPaint).apply {
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val lampFigSrcPaint = Paint(bodyItalicPaint).apply { textSize = 9.5f }
            lampiranSections.forEach { sec ->
                val lBlocks = AcademicTextFormatter.parseBlocks(sec.content)
                var li = 0
                while (li < lBlocks.size) {
                    when (val b = lBlocks[li]) {
                        is AcademicBlock.Subheading -> drawJustifiedOrLeft(b.text, headingPaint, justify = false, extraAfter = 4f)
                        is AcademicBlock.ListItem -> drawJustifiedOrLeft("${b.marker} ${b.text}", bodyPaint, hangingIndent = 18f, extraAfter = 4f)
                        is AcademicBlock.Table -> drawTable(b)
                        is AcademicBlock.Paragraph -> {
                            val consumedFig = FigureHelper.consumeFigureBlock(lBlocks, li)
                            if (consumedFig != null) {
                                val (nextCanvas, nextY) = FigureDiagramRenderer.drawPdfFigure(
                                    entry = consumedFig.entry,
                                    sourceLine = consumedFig.sourceLine,
                                    leftX = marginL,
                                    availW = maxW,
                                    currentY = y,
                                    pageBottom = PAGE_H - marginB,
                                    captionPaint = lampFigCapPaint,
                                    sourcePaint = lampFigSrcPaint,
                                    startNewPage = { newPage(); canvas to y },
                                    currentCanvas = canvas
                                )
                                canvas = nextCanvas
                                y = nextY
                                li = consumedFig.nextBlockIndex
                                continue
                            }
                            drawJustifiedOrLeft(b.text, bodyPaint, firstIndent = 0f, extraAfter = 7f)
                        }
                    }
                    li++
                }
            }
        }

        drawFooterPageNum()
        pdf.finishPage(page)
        if (outFile != null) {
            FileOutputStream(outFile).use { pdf.writeTo(it) }
        }
        pdf.close()
        return computedPages
    }
}
