package com.example.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.model.AcademicDocument
import com.example.data.model.BaitulHikmahJournalHelper
import com.example.data.model.CitationStyle
import com.example.data.model.DocumentSection
import com.example.data.model.FigureHelper
import com.example.data.model.IazMakalahLogoProvider
import com.example.data.model.LaporanPenelitianHelper
import com.example.data.model.ReferenceItem
import com.example.data.network.CitationFormatter
import java.io.File
import java.io.FileOutputStream

/**
 * Renderer PDF resmi sesuai Template Laporan Penelitian LP2M / STIS Abu Zairi Bondowoso:
 * - Sampul Depan (LAPORAN PENELITIAN, Judul, Logo, Tabel TIM PENELITI, Institusi & Tahun) [Romawi i]
 * - HALAMAN PENGESAHAN (Tabel metadata 13 baris + Tanda Tangan Ketua LP2M & Ketua Peneliti) [Romawi ii]
 * - KATA PENGANTAR [Romawi iii]
 * - DAFTAR ISI (Nomor halaman Romawi untuk bagian awal & Arab 1+ mulai BAB I) [Romawi iv]
 * - ABSTRAK & ABSTRACT [Romawi]
 * - BAB I PENDAHULUAN .. BAB VI PENUTUP (Halaman Arab 1+)
 * - DAFTAR PUSTAKA (APA 7th Edition)
 * - LAMPIRAN 1 DOKUMENTASI PENELITIAN
 */
object LaporanPenelitianPdfRenderer {

    private const val PAGE_W = 595 // A4 72 dpi
    private const val PAGE_H = 842

    fun export(
        context: Context,
        outFile: File,
        doc: AcademicDocument,
        sections: List<DocumentSection>,
        references: List<ReferenceItem>
    ): File {
        val norm = LaporanPenelitianHelper.enforceDefaults(doc)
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
        tocLabels: Map<String, String>
    ): Map<String, String> {
        val computedLabels = mutableMapOf<String, String>()
        val pdf = PdfDocument()
        val marginL = (doc.marginLeftCm * 28.35).toFloat().coerceIn(56f, 108f)
        val marginR = (doc.marginRightCm * 28.35).toFloat().coerceIn(56f, 108f)
        val marginT = (doc.marginTopCm * 28.35).toFloat().coerceIn(64f, 114f)
        val marginB = (doc.marginBottomCm * 28.35).toFloat().coerceIn(64f, 108f)
        val maxW = PAGE_W - marginL - marginR

        val coverHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val coverTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val coverInstPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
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
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyItalicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val sourcePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        val pageNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            style = Paint.Style.STROKE
            strokeWidth = 1f
            pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
        }
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }

        val lineH = 18.5f
        var physicalPageNum = 1
        var isRomanPhase = true
        var romanCounter = 1
        var arabicCounter = 0
        var suppressFooterOnCurrentPage = true // Sampul depan tidak mencetak angka di kaki halaman

        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, physicalPageNum).create())
        var canvas = page.canvas
        var y = marginT

        fun currentPageLabel(): String =
            if (isRomanPhase) toRoman(romanCounter) else arabicCounter.toString()

        fun drawFooterPageNum() {
            if (!suppressFooterOnCurrentPage) {
                canvas.drawText(currentPageLabel(), PAGE_W / 2f, PAGE_H - 36f, pageNumPaint)
            }
        }

        fun newPage(startArabic: Boolean = false) {
            drawFooterPageNum()
            pdf.finishPage(page)
            physicalPageNum++
            if (startArabic) {
                isRomanPhase = false
                arabicCounter = 1
            } else if (isRomanPhase) {
                romanCounter++
            } else {
                arabicCounter++
            }
            suppressFooterOnCurrentPage = false
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, physicalPageNum).create())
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

        fun drawLabeledBoldLine(label: String, value: String) {
            val full = "$label $value".trim()
            val words = full.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return
            val labelWordsCount = label.split(Regex("\\s+")).count { it.isNotBlank() }
            val lines = mutableListOf<List<Pair<String, Boolean>>>()
            var cur = mutableListOf<Pair<String, Boolean>>()
            var curW = 0f
            words.forEachIndexed { idx, w ->
                val isBold = idx < labelWordsCount
                val p = if (isBold) bodyBoldPaint else bodyPaint
                val spaceW = if (cur.isEmpty()) 0f else bodyPaint.measureText(" ")
                val wPx = p.measureText(w)
                if (curW + spaceW + wPx > maxW && cur.isNotEmpty()) {
                    lines += cur
                    cur = mutableListOf(w to isBold)
                    curW = wPx
                } else {
                    cur += (w to isBold)
                    curW += spaceW + wPx
                }
            }
            if (cur.isNotEmpty()) lines += cur
            lines.forEach { lineTokens ->
                if (y + lineH > PAGE_H - marginB) newPage()
                var cx = marginL
                lineTokens.forEachIndexed { idx, (w, isBold) ->
                    val p = if (isBold) bodyBoldPaint else bodyPaint
                    canvas.drawText(w, cx, y, p)
                    cx += p.measureText(w)
                    if (idx < lineTokens.lastIndex) cx += bodyPaint.measureText(" ")
                }
                y += lineH
            }
            y += 6f
        }

        val tblHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(248, 250, 252); style = Paint.Style.FILL }
        val tblBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 0.85f }
        val tblHdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.5f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
        val tblBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 9.5f; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL) }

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

        fun drawTable(table: AcademicBlock.Table, weightsOverride: FloatArray? = null, centerHeader: Boolean = false) {
            if (table.headers.isEmpty()) return
            val weights = weightsOverride ?: AcademicTextFormatter.computeColumnWeights(table)
            val colW = FloatArray(weights.size) { i -> maxW * weights[i] }
            val padH = 5f
            val padV = 5f
            val rowLineH = 12.2f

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
                        if (isHdr && centerHeader) {
                            val lw = p.measureText(line)
                            canvas.drawText(line, cx + (cw - lw) / 2f, ty, p)
                        } else {
                            canvas.drawText(line, cx + padH, ty, p)
                        }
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
            y += 8f
        }

        fun drawBibSpans(
            spans: List<com.example.data.network.BibSpan>,
            hangingIndent: Float = 36f,
            stepH: Float = 22f
        ) {
            data class Chunk(val text: String, val italic: Boolean)
            val chunks = mutableListOf<Chunk>()
            spans.forEach { sp ->
                Regex("\\S+|\\s+").findAll(sp.text).forEach { m ->
                    if (m.value.isNotEmpty()) chunks += Chunk(m.value, sp.italic)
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

        // ============ PAGE 1 (i): COVER LAPORAN PENELITIAN ============
        computedLabels["COVER"] = "i"
        y = 92f
        canvas.drawText("LAPORAN PENELITIAN", PAGE_W / 2f, y, coverHeaderPaint)
        y += 28f
        val quotedTitle = "\"${doc.title.trim().ifBlank { "[TULIS JUDUL PENELITIAN ANDA DI SINI]" }.uppercase()}\""
        drawCenteredWrapped(quotedTitle, coverTitlePaint, 20f, 24f)

        val logoBitmap = doc.logoLocalPath.takeIf { it.isNotBlank() && File(it).exists() }
            ?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
            ?: runCatching { IazMakalahLogoProvider.loadBitmap(context) }.getOrNull()
        if (logoBitmap != null) {
            val targetH = 124f
            val aspect = logoBitmap.width.toFloat() / logoBitmap.height.coerceAtLeast(1).toFloat()
            val drawW = targetH * aspect
            val left = (PAGE_W - drawW) / 2f
            canvas.drawBitmap(logoBitmap, null, RectF(left, y, left + drawW, y + targetH), null)
            y += targetH + 28f
        } else {
            val boxW = 110f
            val boxH = 100f
            val bx = (PAGE_W - boxW) / 2f
            canvas.drawRect(bx, y, bx + boxW, y + boxH, dashedPaint)
            canvas.drawText("[Logo Institusi]", PAGE_W / 2f, y + boxH / 2f + 4f, placeholderPaint)
            y += boxH + 28f
        }

        canvas.drawText("TIM PENELITI:", PAGE_W / 2f, y, coverInstPaint)
        y += 14f
        val timRows = LaporanPenelitianHelper.parseTimPeneliti(doc)
        val timTable = AcademicBlock.Table(
            headers = listOf("NAMA", "NIDN / NIM / NPM", "JABATAN"),
            rows = timRows.map { listOf(it.nama, it.idNumber, it.jabatan) }
        )
        drawTable(timTable, weightsOverride = floatArrayOf(0.46f, 0.34f, 0.20f), centerHeader = true)

        y = (y + 38f).coerceAtLeast(630f)
        drawCenteredWrapped(
            doc.campusName.trim().ifBlank { LaporanPenelitianHelper.DEFAULT_INSTITUTION }.uppercase(),
            coverInstPaint,
            18f,
            4f
        )
        canvas.drawText(
            doc.year.trim().ifBlank { LaporanPenelitianHelper.DEFAULT_YEAR },
            PAGE_W / 2f,
            y,
            coverInstPaint
        )

        // ============ PAGE 2 (ii): HALAMAN PENGESAHAN ============
        newPage()
        computedLabels["PENGESAHAN"] = currentPageLabel()
        canvas.drawText("HALAMAN PENGESAHAN", PAGE_W / 2f, y, chapterPaint)
        y += 28f

        val meta = LaporanPenelitianHelper.parsePengesahanMetadata(doc)
        val pengesahanRows = listOf(
            "Judul Penelitian" to meta.judulPenelitian,
            "Peneliti" to meta.peneliti,
            "Tempat, Tanggal Lahir" to meta.tempatTanggalLahir,
            "NIDN / NUPTK / NIM" to meta.nidnOrNim,
            "Jabatan Fungsional" to meta.jabatanFungsional,
            "Institusi / Prodi" to meta.institusiProdi,
            "Alamat" to meta.alamat,
            "Nomor HP" to meta.nomorHp,
            "E-mail" to meta.email,
            "Lama Penelitian" to meta.lamaPenelitian,
            "Biaya yang diperlukan" to meta.biayaDiperlukan,
            "Sumber dari luar PT" to meta.sumberLuarPt,
            "Sumber dari PT" to meta.sumberPt
        )
        val keyW = 148f
        val colonW = 14f
        val valW = (maxW - keyW - colonW).coerceAtLeast(120f)
        pengesahanRows.forEach { (label, value) ->
            val valLines = wrapCell(value, bodyPaint, valW)
            val neededH = valLines.size * lineH + 4f
            if (y + neededH > PAGE_H - marginB) newPage()
            canvas.drawText(label, marginL, y, bodyPaint)
            canvas.drawText(":", marginL + keyW, y, bodyPaint)
            valLines.forEachIndexed { idx, ln ->
                canvas.drawText(ln, marginL + keyW + colonW, y + idx * lineH, bodyPaint)
            }
            y += valLines.size * lineH + 2f
        }

        y += 28f
        if (y + 125f > PAGE_H - marginB) newPage()
        val rightColX = marginL + maxW * 0.56f
        canvas.drawText("Mengetahui,", marginL, y, bodyPaint)
        canvas.drawText("${meta.kota}, ${meta.bulanTahun}", rightColX, y, bodyPaint)
        y += lineH
        canvas.drawText("Ketua LP2M", marginL, y, bodyPaint)
        canvas.drawText("Ketua Peneliti", rightColX, y, bodyPaint)
        y += 64f
        canvas.drawText(meta.namaKetuaLp2m, marginL, y, bodyBoldPaint)
        canvas.drawText(meta.peneliti, rightColX, y, bodyBoldPaint)
        y += lineH
        canvas.drawText("NIDN. ${meta.nidnKetuaLp2m}", marginL, y, bodyPaint)
        canvas.drawText("NIDN. ${meta.nidnOrNim}", rightColX, y, bodyPaint)

        // ============ PAGE 3 (iii): KATA PENGANTAR ============
        val kataPengantarSec = sections.firstOrNull { LaporanPenelitianHelper.isKataPengantarSection(it) }
        newPage()
        computedLabels["KATA_PENGANTAR"] = currentPageLabel()
        canvas.drawText("KATA PENGANTAR", PAGE_W / 2f, y, chapterPaint)
        y += 26f
        val kpParts = LaporanPenelitianHelper.splitKataPengantar(kataPengantarSec?.content.orEmpty(), doc)
        AcademicTextFormatter.parseBlocks(kpParts.bodyParagraphs).forEach { b ->
            when (b) {
                is AcademicBlock.Subheading -> drawJustifiedOrLeft(b.text, headingPaint, justify = false, extraAfter = 4f)
                is AcademicBlock.ListItem -> drawJustifiedOrLeft("${b.marker} ${b.text}", bodyPaint, firstIndent = 14f, hangingIndent = 30f, extraAfter = 4f)
                is AcademicBlock.Table -> drawTable(b)
                is AcademicBlock.Paragraph -> {
                    val isSalam = b.text.trim().startsWith("Assalamu", ignoreCase = true)
                    drawJustifiedOrLeft(
                        b.text,
                        bodyPaint,
                        firstIndent = if (isSalam) 0f else 26f,
                        justify = !isSalam,
                        extraAfter = 8f
                    )
                }
            }
        }
        val rightEdge = PAGE_W - marginR
        val rightSub = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
        val rightSubBold = Paint(bodyBoldPaint).apply { textAlign = Paint.Align.RIGHT }
        y += 18f
        if (y + 92f > PAGE_H - marginB) newPage()
        canvas.drawText(kpParts.placeDateLine, rightEdge, y, rightSub)
        y += 58f
        canvas.drawText(kpParts.authorLine, rightEdge, y, rightSubBold)

        // ============ PAGE 4 (iv): DAFTAR ISI ============
        newPage()
        computedLabels["DAFTAR_ISI"] = currentPageLabel()
        canvas.drawText("DAFTAR ISI", PAGE_W / 2f, y, chapterPaint)
        y += 26f

        val bab1 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_I, ignoreCase = true) }
        val bab2 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_II, ignoreCase = true) }
        val bab3 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_III, ignoreCase = true) }
        val bab4 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_IV, ignoreCase = true) }
        val bab5 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_V, ignoreCase = true) }
        val bab6 = sections.filter { it.chapterGroup.equals(LaporanPenelitianHelper.GROUP_BAB_VI, ignoreCase = true) }
        val lampiran = sections.filter { LaporanPenelitianHelper.isLampiranSection(it) }
        val sortedRefs = BaitulHikmahJournalHelper.filterCitedAndSortAlphabetically(sections, references)
            .ifEmpty { references }

        fun drawTocRow(label: String, pageKey: String, indent: Float, isBold: Boolean) {
            val p = if (isBold) headingPaint else bodyPaint
            val pgText = tocLabels[pageKey] ?: " "
            val displayLabel = if (label.length > 52) label.take(49).trimEnd() + "..." else label
            if (y + 18f > PAGE_H - marginB) newPage()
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
                val dots = buildString { repeat(count) { append(". ") } }.trimEnd()
                canvas.save()
                canvas.clipRect(dotStart, y - 12f, dotEnd, y + 6f)
                canvas.drawText(dots, dotStart, y, bodyPaint)
                canvas.restore()
            }
            y += 18f
        }

        drawTocRow("LAPORAN PENELITIAN", "COVER", 0f, false)
        drawTocRow("HALAMAN PENGESAHAN", "PENGESAHAN", 0f, false)
        drawTocRow("KATA PENGANTAR", "KATA_PENGANTAR", 0f, false)
        drawTocRow("DAFTAR ISI", "DAFTAR_ISI", 0f, false)
        drawTocRow("ABSTRAK / ABSTRACT", "ABSTRAK", 0f, false)
        drawTocRow("BAB I PENDAHULUAN", "BAB_I", 0f, true)
        bab1.forEach { drawTocRow(it.sectionTitle.trimEnd('.'), "SEC_${it.id}", 18f, false) }
        drawTocRow("BAB II KAJIAN PUSTAKA", "BAB_II", 0f, true)
        bab2.forEach { drawTocRow(it.sectionTitle.trimEnd('.'), "SEC_${it.id}", 18f, false) }
        drawTocRow("BAB III METODOLOGI PENELITIAN", "BAB_III", 0f, true)
        bab3.forEach { drawTocRow(it.sectionTitle.trimEnd('.'), "SEC_${it.id}", 18f, false) }
        drawTocRow("BAB IV HASIL DAN PEMBAHASAN", "BAB_IV", 0f, true)
        drawTocRow("BAB V PEMBAHASAN", "BAB_V", 0f, true)
        drawTocRow("BAB VI PENUTUP", "BAB_VI", 0f, true)
        bab6.forEach { drawTocRow(it.sectionTitle.trimEnd('.'), "SEC_${it.id}", 18f, false) }
        if (sortedRefs.isNotEmpty()) drawTocRow("DAFTAR PUSTAKA", "DAFTAR_PUSTAKA", 0f, false)
        drawTocRow("LAMPIRAN", "LAMPIRAN", 0f, false)

        // ============ ABSTRAK & ABSTRACT ============
        val abstrakSec = sections.firstOrNull { LaporanPenelitianHelper.isAbstrakSection(it) }
        val absParts = LaporanPenelitianHelper.splitAbstrakAndAbstract(abstrakSec?.content.orEmpty(), doc)
        newPage()
        computedLabels["ABSTRAK"] = currentPageLabel()
        canvas.drawText("ABSTRAK", PAGE_W / 2f, y, chapterPaint)
        y += 24f
        drawJustifiedOrLeft(absParts.idHeader, bodyBoldPaint, justify = false, extraAfter = 6f)
        drawJustifiedOrLeft(absParts.idBody, bodyPaint, firstIndent = 26f, justify = true, extraAfter = 8f)
        drawLabeledBoldLine("Kata Kunci:", absParts.idKeywords)

        y += 18f
        if (y + 150f > PAGE_H - marginB) newPage()
        canvas.drawText("ABSTRACT", PAGE_W / 2f, y, chapterPaint)
        y += 24f
        drawJustifiedOrLeft(absParts.enHeader, bodyBoldPaint, justify = false, extraAfter = 6f)
        drawJustifiedOrLeft(absParts.enBody, bodyPaint, firstIndent = 26f, justify = true, extraAfter = 8f)
        drawLabeledBoldLine("Keywords:", absParts.enKeywords)

        // ============ HELPER BAB I..VI ============
        val figCapPaint = Paint(bodyPaint).apply {
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val figSrcPaint = Paint(bodyItalicPaint).apply { textSize = 9.5f }

        fun drawDashedPlaceholder(message: String, height: Float = 86f) {
            if (y + height + 12f > PAGE_H - marginB) newPage()
            canvas.drawRect(marginL, y, marginL + maxW, y + height, dashedPaint)
            canvas.drawText(message, PAGE_W / 2f, y + height / 2f + 4f, placeholderPaint)
            y += height + 14f
        }

        fun renderSectionBody(sec: DocumentSection) {
            val stripped = LaporanPenelitianHelper.stripLeadingDuplicateTitle(sec.sectionTitle, sec.content)
            val blocks = AcademicTextFormatter.filterOutDuplicateHeading(sec.sectionTitle, AcademicTextFormatter.parseBlocks(stripped))
            var bi = 0
            while (bi < blocks.size) {
                when (val b = blocks[bi]) {
                    is AcademicBlock.Subheading -> {
                        if (b.text.startsWith("Tabel ", ignoreCase = true)) {
                            drawCenteredWrapped(b.text, captionPaint, 16f, 4f)
                        } else {
                            drawJustifiedOrLeft(b.text, headingPaint, justify = false, extraAfter = 4f)
                        }
                    }
                    is AcademicBlock.ListItem -> {
                        drawJustifiedOrLeft("${b.marker} ${b.text}", bodyPaint, firstIndent = 14f, hangingIndent = 30f, extraAfter = 4f)
                    }
                    is AcademicBlock.Table -> {
                        drawTable(b, centerHeader = true)
                    }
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
                        val t = b.text.trim()
                        when {
                            t.startsWith("Tabel ", ignoreCase = true) && t.length < 140 ->
                                drawCenteredWrapped(t, captionPaint, 16f, 4f)
                            t.startsWith("Sumber:", ignoreCase = true) ->
                                drawJustifiedOrLeft(t, sourcePaint, justify = false, extraAfter = 8f)
                            else ->
                                drawJustifiedOrLeft(t, bodyPaint, firstIndent = 26f, justify = true, extraAfter = 6f)
                        }
                    }
                }
                bi++
            }
            if (blocks.isEmpty() && sec.sectionTitle.contains("kerangka berfikir", ignoreCase = true)) {
                drawDashedPlaceholder("[Sisipkan Bagan / Alur Kerangka Berpikir Penelitian di Sini]")
            }
        }

        fun renderChapter(
            headLines: List<String>,
            pageKey: String,
            secs: List<DocumentSection>,
            startArabic: Boolean = false
        ) {
            newPage(startArabic = startArabic)
            computedLabels[pageKey] = currentPageLabel()
            headLines.forEach { hl ->
                canvas.drawText(hl, PAGE_W / 2f, y, chapterPaint)
                y += 18f
            }
            y += 10f
            secs.forEach { sec ->
                if (y + 34f > PAGE_H - marginB) newPage()
                computedLabels["SEC_${sec.id}"] = currentPageLabel()
                drawJustifiedOrLeft(sec.sectionTitle.trimEnd('.'), headingPaint, justify = false, extraAfter = 4f)
                renderSectionBody(sec)
                y += 4f
            }
        }

        renderChapter(listOf("BAB I", "PENDAHULUAN"), "BAB_I", bab1, startArabic = true)
        renderChapter(listOf("BAB II", "KAJIAN PUSTAKA"), "BAB_II", bab2)
        renderChapter(listOf("BAB III", "METODOLOGI PENELITIAN"), "BAB_III", bab3)
        renderChapter(listOf("BAB IV", "HASIL DAN PEMBAHASAN"), "BAB_IV", bab4)
        renderChapter(listOf("BAB V", "PEMBAHASAN"), "BAB_V", bab5)
        renderChapter(listOf("BAB VI", "PENUTUP"), "BAB_VI", bab6)

        // ============ DAFTAR PUSTAKA (APA 7) ============
        if (sortedRefs.isNotEmpty()) {
            newPage()
            computedLabels["DAFTAR_PUSTAKA"] = currentPageLabel()
            canvas.drawText("DAFTAR PUSTAKA", PAGE_W / 2f, y, chapterPaint)
            y += 26f
            sortedRefs.forEachIndexed { idx, ref ->
                val spans = CitationFormatter.formatBibliographySpans(ref, CitationStyle.APA7, idx + 1)
                drawBibSpans(spans, hangingIndent = 36f, stepH = 22f)
            }
        }

        // ============ LAMPIRAN 1 DOKUMENTASI PENELITIAN ============
        newPage()
        computedLabels["LAMPIRAN"] = currentPageLabel()
        canvas.drawText("LAMPIRAN 1", PAGE_W / 2f, y, chapterPaint)
        y += 18f
        canvas.drawText("DOKUMENTASI PENELITIAN", PAGE_W / 2f, y, chapterPaint)
        y += 24f
        val nonEmptyLampiran = lampiran.filter { it.content.isNotBlank() }
        if (nonEmptyLampiran.isNotEmpty()) {
            nonEmptyLampiran.forEach { sec -> renderSectionBody(sec) }
        } else {
            drawDashedPlaceholder("[Tempel Foto / Dokumentasi Kegiatan Penelitian di Sini]", height = 100f)
        }

        drawFooterPageNum()
        pdf.finishPage(page)
        if (outFile != null) {
            FileOutputStream(outFile).use { pdf.writeTo(it) }
        }
        pdf.close()
        return computedLabels
    }

    private fun toRoman(n: Int): String {
        val numerals = listOf(10 to "x", 9 to "ix", 5 to "v", 4 to "iv", 1 to "i")
        var rem = n.coerceAtLeast(1)
        val sb = StringBuilder()
        for ((v, sym) in numerals) {
            while (rem >= v) {
                sb.append(sym)
                rem -= v
            }
        }
        return sb.toString()
    }
}
