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
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.MakalahStructureHelper
import com.example.data.model.ReferenceItem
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

        // Routing template wajib Makalah Institut KH. Abu Zairi
        if (com.example.data.model.IazMakalahHelper.isIazMakalah(doc)) {
            return IazMakalahPdfRenderer.export(context, outFile, doc, sections, references)
        }

        // Routing template jurnal resmi (ABDI UNISAP, ICHES, atau Jurnal Baitul Hikmah)
        if (doc.parsedDocType == DocumentType.JURNAL) {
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

        fun drawWrapped(text: String, paint: Paint, indent: Float = 0f, extraAfter: Float = 8f) {
            val lineH = paint.textSize * doc.lineSpacing.toFloat().coerceIn(1.1f, 2.0f)
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return
            var line = ""
            var first = true
            for (w in words) {
                val avail = if (first) maxW - indent else maxW
                val cand = if (line.isEmpty()) w else "$line $w"
                if (paint.measureText(cand) > avail && line.isNotEmpty()) {
                    if (y + lineH > PAGE_H - marginB) newPage()
                    canvas.drawText(line, marginL + if (first) indent else 0f, y, paint)
                    y += lineH
                    line = w
                    first = false
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty()) {
                if (y + lineH > PAGE_H - marginB) newPage()
                canvas.drawText(line, marginL + if (first) indent else 0f, y, paint)
                y += lineH
            }
            y += extraAfter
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
        canvas.drawText(doc.parsedDocType.label.uppercase(), PAGE_W / 2f, y, titlePaint)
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

        newPage()
        if (doc.parsedDocType != DocumentType.JURNAL) {
            val frontSections = sections.filter { it.chapterGroup.equals("AWAL", ignoreCase = true) }
            val bodySections = sections.filterNot { it.chapterGroup.equals("AWAL", ignoreCase = true) }

            // 1. Kata Pengantar (dan Abstrak jika Skripsi)
            frontSections.forEachIndexed { idx, sec ->
                if (idx > 0) newPage()
                val isKataPengantar = sec.sectionTitle.contains("Kata Pengantar", ignoreCase = true)
                canvas.drawText(if (isKataPengantar) "Kata Pengantar" else sec.sectionTitle.uppercase(), PAGE_W / 2f, y, titlePaint)
                y += 24f
                if (isKataPengantar) {
                    val parts = MakalahStructureHelper.splitKataPengantar(sec.content, doc.authorName, doc.nim)
                    AcademicTextFormatter.parseBlocks(parts.bodyParagraphs).forEach { b ->
                        when (b) {
                            is AcademicBlock.Subheading -> drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, 6f)
                            is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, 4f)
                            is AcademicBlock.Table -> drawAcademicTable(b)
                            is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, 8f)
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
                            is AcademicBlock.Subheading -> drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, 6f)
                            is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, 4f)
                            is AcademicBlock.Table -> drawAcademicTable(b)
                            is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, 8f)
                        }
                    }
                }
            }

            // 2. Daftar Isi
            if (frontSections.isNotEmpty()) newPage()
            canvas.drawText("DAFTAR ISI", PAGE_W / 2f, y, titlePaint)
            y += 24f
            MakalahStructureHelper.buildTocEntries(sections, references.isNotEmpty()).forEach { (label, isMajor) ->
                if (isMajor) {
                    drawWrapped(label, headingPaint, indent = 0f, extraAfter = 3f)
                } else {
                    drawWrapped(label, bodyPaint, indent = 18f, extraAfter = 3f)
                }
            }

            // 3. BAB I, BAB II, BAB III
            var lastChapter = ""
            bodySections.forEach { sec ->
                if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter) {
                    newPage()
                    canvas.drawText(sec.chapterGroup.uppercase(), PAGE_W / 2f, y, titlePaint)
                    y += 24f
                    lastChapter = sec.chapterGroup
                }
                drawWrapped(sec.sectionTitle.trimEnd('.'), headingPaint, indent = 0f, extraAfter = 6f)
                AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, 6f)
                        is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, 4f)
                        is AcademicBlock.Table -> drawAcademicTable(b)
                        is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, 8f)
                    }
                }
                y += 8f
            }
        } else {
            sections.forEach { sec ->
                drawWrapped(sec.sectionTitle.trimEnd('.'), headingPaint, indent = 0f, extraAfter = 6f)
                AcademicTextFormatter.parseBlocks(sec.content).forEach { b ->
                    when (b) {
                        is AcademicBlock.Subheading -> drawWrapped(b.text.trimEnd('.'), headingPaint, 0f, 6f)
                        is AcademicBlock.ListItem -> drawWrapped("${b.marker} ${b.text}", bodyPaint, 16f, 4f)
                        is AcademicBlock.Table -> drawAcademicTable(b)
                        is AcademicBlock.Paragraph -> drawWrapped(b.text, bodyPaint, 24f, 8f)
                    }
                }
                y += 8f
            }
        }

        if (references.isNotEmpty()) {
            newPage()
            canvas.drawText("DAFTAR PUSTAKA", PAGE_W / 2f, y, titlePaint)
            y += 26f
            references.forEachIndexed { idx, ref ->
                drawWrapped(
                    CitationFormatter.formatBibliography(ref, doc.parsedCitationStyle, idx + 1),
                    bodyPaint,
                    indent = 0f,
                    extraAfter = 8f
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
