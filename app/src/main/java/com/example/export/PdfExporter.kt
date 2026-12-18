package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.model.AcademicDocument
import com.example.data.model.DocumentSection
import com.example.data.model.DocumentType
import com.example.data.model.LogoPosition
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object PdfExporter {

    private const val PAGE_W = 595 // A4 width in pt
    private const val PAGE_H = 842 // A4 height in pt
    private fun cmToPt(cm: Double): Float = (cm * 28.3465).toFloat()

    suspend fun exportAndRenderPreview(
        context: Context,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): Pair<File, List<Bitmap>> = withContext(Dispatchers.IO) {
        val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = doc.title.replace(Regex("[^a-zA-Z0-9_\\-]+"), "_").take(40).ifBlank { "SkripsiKu" }
        val pdfFile = File(outDir, "${safeName}.pdf")

        val pdf = PdfDocument()
        val mTop = cmToPt(doc.marginTopCm)
        val mLeft = cmToPt(doc.marginLeftCm)
        val mRight = cmToPt(doc.marginRightCm)
        val mBottom = cmToPt(doc.marginBottomCm)
        val contentW = PAGE_W - mLeft - mRight

        val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.SERIF
            textSize = doc.fontSizePt.toFloat().coerceIn(10f, 14f)
        }
        val boldPaint = Paint(normalPaint).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint(boldPaint).apply {
            textSize = (doc.fontSizePt + 2).toFloat()
        }
        val lineHeight = normalPaint.textSize * doc.lineSpacing.toFloat().coerceIn(1.1f, 2.2f)

        var pageNum = 1
        var currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
        var canvas = currentPage.canvas
        var y = mTop

        fun newPage() {
            pdf.finishPage(currentPage)
            pageNum++
            currentPage = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create())
            canvas = currentPage.canvas
            y = mTop
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_H - mBottom) {
                newPage()
            }
        }

        fun drawCentered(text: String, paint: Paint, extraGap: Float = 8f) {
            val lines = wrapText(text, paint, contentW)
            for (line in lines) {
                ensureSpace(lineHeight)
                val w = paint.measureText(line)
                canvas.drawText(line, mLeft + (contentW - w) / 2f, y + paint.textSize, paint)
                y += lineHeight
            }
            y += extraGap
        }

        fun drawLogoIfPresent() {
            val path = doc.logoLocalPath ?: return
            val bmp = BitmapFactory.decodeFile(path) ?: return
            val targetW = cmToPt(doc.logoSizeCm.coerceIn(1.5, 5.0)).toInt()
            val targetH = ((targetW.toFloat() / bmp.width.coerceAtLeast(1)) * bmp.height).toInt().coerceAtLeast(24)
            ensureSpace(targetH + 16f)
            val left = (mLeft + (contentW - targetW) / 2f).toInt()
            val dest = Rect(left, y.toInt(), left + targetW, y.toInt() + targetH)
            canvas.drawBitmap(bmp, null, dest, null)
            y += targetH + 18f
        }

        fun drawJustifiedOrLeftParagraph(text: String, paint: Paint, firstLineIndentPt: Float, hangingIndentPt: Float = 0f, justify: Boolean = true) {
            val lines = wrapTextWithIndents(text, paint, contentW, firstLineIndentPt, hangingIndentPt)
            lines.forEachIndexed { idx, lineText ->
                ensureSpace(lineHeight)
                val xStart = mLeft + if (idx == 0) firstLineIndentPt else hangingIndentPt
                val availW = contentW - if (idx == 0) firstLineIndentPt else hangingIndentPt
                val isLastLine = idx == lines.lastIndex
                if (justify && !isLastLine && lineText.contains(" ")) {
                    drawJustifiedLine(canvas, lineText, xStart, y + paint.textSize, availW, paint)
                } else {
                    canvas.drawText(lineText, xStart, y + paint.textSize, paint)
                }
                y += lineHeight
            }
            y += 6f
        }

        // Cover page
        if (doc.parsedDocType != DocumentType.JURNAL) {
            if (doc.parsedLogoPosition == LogoPosition.ABOVE_TITLE) drawLogoIfPresent()
            drawCentered(if (doc.parsedDocType == DocumentType.MAKALAH) "MAKALAH" else "SKRIPSI", titlePaint, 12f)
            drawCentered(doc.title.uppercase(), titlePaint, 12f)
            if (doc.subtitle.isNotBlank()) drawCentered(doc.subtitle, normalPaint, 14f)
            if (doc.parsedLogoPosition == LogoPosition.BELOW_TITLE) drawLogoIfPresent()
            if (doc.courseName.isNotBlank()) drawCentered("Mata Kuliah: ${doc.courseName}", normalPaint, 12f)
            if (doc.lecturerName.isNotBlank()) drawCentered("Dosen Pengampu: ${doc.lecturerName}", normalPaint, 20f)
            drawCentered("Disusun oleh:", boldPaint, 6f)
            if (doc.authorName.isNotBlank()) drawCentered(doc.authorName, normalPaint, 4f)
            if (doc.nim.isNotBlank()) drawCentered("NIM. ${doc.nim}", normalPaint, 18f)
            if (doc.parsedLogoPosition == LogoPosition.BELOW_AUTHOR) drawLogoIfPresent()
            if (doc.studyProgram.isNotBlank()) drawCentered(doc.studyProgram.uppercase(), boldPaint, 4f)
            if (doc.faculty.isNotBlank()) drawCentered(doc.faculty.uppercase(), boldPaint, 4f)
            if (doc.campusName.isNotBlank()) drawCentered(doc.campusName.uppercase(), boldPaint, 4f)
            drawCentered(doc.year.ifBlank { "2026" }, boldPaint, 10f)
            newPage()
        } else {
            drawCentered(doc.title, titlePaint, 8f)
            if (doc.authorName.isNotBlank()) drawCentered("${doc.authorName} — ${doc.campusName}", normalPaint, 14f)
        }

        val sorted = sections.sortedBy { it.orderIndex }
        if (doc.parsedDocType != DocumentType.JURNAL) {
            val front = sorted.filter { it.chapterGroup.equals("Kata Pengantar", true) || it.chapterGroup.equals("Abstrak", true) }
            front.forEach { sec ->
                drawCentered(sec.chapterGroup.uppercase(), titlePaint, 12f)
                AcademicTextFormatter.parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach { block ->
                    when (block) {
                        is AcademicBlock.SubHeading -> {
                            y += 6f
                            drawJustifiedOrLeftParagraph(block.text, boldPaint, 0f, 0f, justify = false)
                        }
                        is AcademicBlock.NumberedItem -> {
                            drawJustifiedOrLeftParagraph("${block.numberPrefix} ${block.text}", normalPaint, 0f, 18f, justify = true)
                        }
                        is AcademicBlock.BodyParagraph -> {
                            drawJustifiedOrLeftParagraph(block.text, normalPaint, 36f, 0f, justify = true)
                        }
                        else -> Unit
                    }
                }
                newPage()
            }

            // Daftar Isi
            drawCentered("DAFTAR ISI", titlePaint, 14f)
            var lastGrp = ""
            sorted.forEach { sec ->
                if (sec.chapterGroup != lastGrp) {
                    lastGrp = sec.chapterGroup
                    drawJustifiedOrLeftParagraph(sec.chapterGroup, boldPaint, 0f, 0f, justify = false)
                }
                if (sec.sectionTitle != sec.chapterGroup) {
                    drawJustifiedOrLeftParagraph(AcademicTextFormatter.normalizeSubheading(sec.sectionTitle), normalPaint, 24f, 24f, justify = false)
                }
            }
            drawJustifiedOrLeftParagraph("DAFTAR PUSTAKA", boldPaint, 0f, 0f, justify = false)
            newPage()
        }

        var activeGroup = ""
        val mainSections = if (doc.parsedDocType == DocumentType.JURNAL) sorted else sorted.filterNot {
            it.chapterGroup.equals("Kata Pengantar", true) || it.chapterGroup.equals("Abstrak", true)
        }
        mainSections.forEachIndexed { idx, sec ->
            if (sec.chapterGroup != activeGroup) {
                if (idx > 0 && doc.parsedDocType != DocumentType.JURNAL) newPage()
                activeGroup = sec.chapterGroup
                if (doc.parsedDocType == DocumentType.JURNAL) {
                    y += 8f
                    drawJustifiedOrLeftParagraph(sec.chapterGroup, boldPaint, 0f, 0f, justify = false)
                } else {
                    drawCentered(sec.chapterGroup.uppercase(), titlePaint, 12f)
                }
            }
            AcademicTextFormatter.parseSectionBlocks(sec.chapterGroup, sec.sectionTitle, sec.content).forEach { block ->
                when (block) {
                    is AcademicBlock.SubHeading -> {
                        y += 6f
                        drawJustifiedOrLeftParagraph(block.text, boldPaint, 0f, 0f, justify = false)
                    }
                    is AcademicBlock.NumberedItem -> {
                        drawJustifiedOrLeftParagraph("${block.numberPrefix} ${block.text}", normalPaint, 0f, 18f, justify = true)
                    }
                    is AcademicBlock.BodyParagraph -> {
                        drawJustifiedOrLeftParagraph(block.text, normalPaint, 36f, 0f, justify = true)
                    }
                    else -> Unit
                }
            }
        }

        if (doc.parsedDocType != DocumentType.JURNAL) newPage()
        drawCentered("DAFTAR PUSTAKA", titlePaint, 12f)
        if (references.isEmpty()) {
            drawJustifiedOrLeftParagraph("(Belum ada referensi tersimpan.)", normalPaint, 0f, 0f, justify = false)
        } else {
            references.forEachIndexed { idx, ref ->
                val entry = CitationFormatter.formatBibliographyEntry(ref, doc.parsedCitationStyle, idx + 1)
                drawJustifiedOrLeftParagraph(entry, normalPaint, 0f, 22f, justify = true)
            }
        }

        pdf.finishPage(currentPage)
        FileOutputStream(pdfFile).use { pdf.writeTo(it) }
        pdf.close()

        val bitmaps = renderPdfPages(pdfFile)
        pdfFile to bitmaps
    }

    private fun renderPdfPages(pdfFile: File): List<Bitmap> {
        val pages = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount.coerceAtMost(25)) {
                    renderer.openPage(i).use { page ->
                        val bmp = Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        pages.add(bmp)
                    }
                }
            }
        }
        return pages
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> =
        wrapTextWithIndents(text, paint, maxWidth, 0f, 0f)

    private fun wrapTextWithIndents(
        text: String,
        paint: Paint,
        maxWidth: Float,
        firstIndent: Float,
        restIndent: Float
    ): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        var isFirst = true

        for (w in words) {
            val limit = maxWidth - if (isFirst) firstIndent else restIndent
            val candidate = if (current.isEmpty()) w else "$current $w"
            if (paint.measureText(candidate) <= limit) {
                if (current.isNotEmpty()) current.append(" ")
                current.append(w)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(w)
                isFirst = false
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    private fun drawJustifiedLine(
        canvas: Canvas,
        line: String,
        xStart: Float,
        baselineY: Float,
        targetWidth: Float,
        paint: Paint
    ) {
        val words = line.split(" ").filter { it.isNotBlank() }
        if (words.size <= 1) {
            canvas.drawText(line, xStart, baselineY, paint)
            return
        }
        val totalWordsWidth = words.sumOf { paint.measureText(it).toDouble() }.toFloat()
        val extraSpace = ((targetWidth - totalWordsWidth) / (words.size - 1)).coerceIn(2f, 24f)
        var x = xStart
        for (w in words) {
            canvas.drawText(w, x, baselineY, paint)
            x += paint.measureText(w) + extraSpace
        }
    }
}
