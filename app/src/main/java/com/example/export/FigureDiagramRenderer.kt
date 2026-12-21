package com.example.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.example.data.model.FigureEntry
import java.io.ByteArrayOutputStream
import kotlin.math.roundToLong

data class DocxEmbeddedImage(
    val relId: String,
    val fileName: String,
    val pngBytes: ByteArray
)

object FigureDiagramRenderer {

    private data class DiagramBoxLayout(
        val rect: RectF,
        val lines: List<String>,
        val isLast: Boolean
    )

    private data class ComputedDiagramLayout(
        val cardW: Float,
        val cardH: Float,
        val isMultiNode: Boolean,
        val headerText: String,
        val rowLayouts: List<List<DiagramBoxLayout>>,
        val fallbackTitleLines: List<String>,
        val fallbackDescLines: List<String>
    )

    private fun computeLayout(entry: FigureEntry, cardW: Float, scale: Float): ComputedDiagramLayout {
        val nodes = entry.conceptNodes
        val headerText = if (nodes.size >= 2) {
            "${entry.label.uppercase()} — SKEMA KONSEPTUAL"
        } else {
            "${entry.label.uppercase()} — KERANGKA ILUSTRASI"
        }

        val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.5f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10.5f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9.2f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        if (nodes.size >= 2) {
            val colsPerRow = if (nodes.size <= 3) nodes.size else 2
            val padX = 16f * scale
            val gapX = 20f * scale
            val gapY = 18f * scale
            val topHeaderH = 26f * scale
            val bottomPad = 14f * scale
            val boxW = ((cardW - padX * 2f - gapX * (colsPerRow - 1)) / colsPerRow).coerceAtLeast(60f * scale)
            val textAvailW = (boxW - 14f * scale).coerceAtLeast(36f * scale)
            val lineH = 12.5f * scale

            val chunked = nodes.chunked(colsPerRow)
            var curY = topHeaderH
            var globalIdx = 0
            val rowLayouts = mutableListOf<List<DiagramBoxLayout>>()

            chunked.forEach { rowNodes ->
                val wrappedPerBox = rowNodes.map { wrapTextByPaint(it, nodePaint, textAvailW, maxLines = 4) }
                val maxLines = wrappedPerBox.maxOfOrNull { it.size } ?: 1
                val boxH = (maxLines * lineH + 16f * scale).coerceAtLeast(36f * scale)
                val rowTotalW = rowNodes.size * boxW + (rowNodes.size - 1) * gapX
                val startX = (cardW - rowTotalW) / 2f

                val boxes = rowNodes.mapIndexed { cIdx, _ ->
                    val bx = startX + cIdx * (boxW + gapX)
                    val isLast = globalIdx == nodes.lastIndex
                    globalIdx++
                    DiagramBoxLayout(
                        rect = RectF(bx, curY, bx + boxW, curY + boxH),
                        lines = wrappedPerBox[cIdx],
                        isLast = isLast
                    )
                }
                rowLayouts += boxes
                curY += boxH + gapY
            }

            val cardH = curY - gapY + bottomPad
            return ComputedDiagramLayout(
                cardW = cardW,
                cardH = cardH,
                isMultiNode = true,
                headerText = headerText,
                rowLayouts = rowLayouts,
                fallbackTitleLines = emptyList(),
                fallbackDescLines = emptyList()
            )
        } else {
            val textAvailW = (cardW - 44f * scale).coerceAtLeast(80f * scale)
            val titleLines = wrapTextByPaint(entry.title, titlePaint, textAvailW, maxLines = 3)
            val descLines = if (entry.descriptionLine.isNotBlank()) {
                wrapTextByPaint(entry.descriptionLine, descPaint, textAvailW, maxLines = 3)
            } else {
                emptyList()
            }
            val titleH = titleLines.size * 14f * scale
            val descH = if (descLines.isNotEmpty()) descLines.size * 12.5f * scale + 6f * scale else 0f
            val cardH = (32f * scale + titleH + descH + 14f * scale).coerceAtLeast(64f * scale)
            return ComputedDiagramLayout(
                cardW = cardW,
                cardH = cardH,
                isMultiNode = false,
                headerText = headerText,
                rowLayouts = emptyList(),
                fallbackTitleLines = titleLines,
                fallbackDescLines = descLines
            )
        }
    }

    private fun drawDiagramOnCanvas(
        canvas: Canvas,
        layout: ComputedDiagramLayout,
        originX: Float,
        originY: Float,
        scale: Float
    ) {
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 1.0f * scale
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 116, 144)
            textSize = 8.2f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.04f
        }
        val boxFillNormal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val boxFillLast = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(236, 254, 255)
            style = Paint.Style.FILL
        }
        val boxStrokeNormal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            style = Paint.Style.STROKE
            strokeWidth = 1.0f * scale
        }
        val boxStrokeLast = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(8, 145, 178)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
        }
        val nodeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 116, 144)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * scale
            strokeCap = Paint.Cap.ROUND
        }
        val arrowHeadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(14, 116, 144)
            style = Paint.Style.FILL
        }

        val cardRect = RectF(originX, originY, originX + layout.cardW, originY + layout.cardH)
        canvas.drawRoundRect(cardRect, 7f * scale, 7f * scale, cardBgPaint)
        canvas.drawRoundRect(cardRect, 7f * scale, 7f * scale, cardStrokePaint)

        if (layout.isMultiNode) {
            canvas.drawText(layout.headerText, originX + 16f * scale, originY + 17f * scale, headerPaint)
            val lineH = 12.5f * scale
            layout.rowLayouts.forEachIndexed { rIdx, rowBoxes ->
                rowBoxes.forEachIndexed { cIdx, box ->
                    val shifted = RectF(
                        originX + box.rect.left,
                        originY + box.rect.top,
                        originX + box.rect.right,
                        originY + box.rect.bottom
                    )
                    canvas.drawRoundRect(
                        shifted,
                        5f * scale,
                        5f * scale,
                        if (box.isLast) boxFillLast else boxFillNormal
                    )
                    canvas.drawRoundRect(
                        shifted,
                        5f * scale,
                        5f * scale,
                        if (box.isLast) boxStrokeLast else boxStrokeNormal
                    )
                    val cx = shifted.centerX()
                    val totalTextH = box.lines.size * lineH
                    var ty = shifted.centerY() - totalTextH / 2f + 9.2f * scale
                    box.lines.forEach { ln ->
                        canvas.drawText(ln, cx, ty, nodeTextPaint)
                        ty += lineH
                    }
                    if (cIdx < rowBoxes.lastIndex) {
                        val nextShiftedLeft = originX + rowBoxes[cIdx + 1].rect.left
                        val ay = shifted.centerY()
                        drawArrow(canvas, shifted.right + 2f * scale, ay, nextShiftedLeft - 2f * scale, ay, scale, arrowPaint, arrowHeadPaint)
                    }
                }
                if (rIdx < layout.rowLayouts.lastIndex) {
                    val midX = originX + layout.cardW / 2f
                    val topBottom = originY + rowBoxes.first().rect.bottom
                    val nextTop = originY + layout.rowLayouts[rIdx + 1].first().rect.top
                    drawArrow(canvas, midX, topBottom + 2f * scale, midX, nextTop - 2f * scale, scale, arrowPaint, arrowHeadPaint)
                }
            }
        } else {
            val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(8, 145, 178)
                style = Paint.Style.FILL
            }
            val barRect = RectF(
                originX + 12f * scale,
                originY + 11f * scale,
                originX + 16f * scale,
                originY + layout.cardH - 11f * scale
            )
            canvas.drawRoundRect(barRect, 2f * scale, 2f * scale, accentBarPaint)
            canvas.drawText(layout.headerText, originX + 26f * scale, originY + 21f * scale, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10.5f * scale
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            var ty = originY + 37f * scale
            layout.fallbackTitleLines.forEach { ln ->
                canvas.drawText(ln, originX + 26f * scale, ty, titlePaint)
                ty += 14f * scale
            }
            if (layout.fallbackDescLines.isNotEmpty()) {
                val descPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(51, 65, 85)
                    textSize = 9.2f * scale
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                ty += 2f * scale
                layout.fallbackDescLines.forEach { dln ->
                    canvas.drawText(dln, originX + 26f * scale, ty, descPaint)
                    ty += 12.5f * scale
                }
            }
        }
    }

    private fun drawArrow(
        canvas: Canvas,
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        scale: Float,
        linePaint: Paint,
        headPaint: Paint
    ) {
        val dx = x2 - x1
        val dy = y2 - y1
        val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val ux = dx / len
        val uy = dy / len
        val headLen = 5.5f * scale
        val headW = 3.2f * scale

        canvas.drawLine(x1, y1, x2 - ux * (headLen * 0.6f), y2 - uy * (headLen * 0.6f), linePaint)

        val bx = x2 - ux * headLen
        val by = y2 - uy * headLen
        val px = -uy * headW
        val py = ux * headW

        val path = Path().apply {
            moveTo(x2, y2)
            lineTo(bx + px, by + py)
            lineTo(bx - px, by - py)
            close()
        }
        canvas.drawPath(path, headPaint)
    }

    /**
     * Draws a crisp academic figure card + centered bold caption + optional italic source line
     * onto a PDF Canvas, ensuring diagram and caption stay together across page breaks.
     */
    fun drawPdfFigure(
        entry: FigureEntry,
        sourceLine: String,
        leftX: Float,
        availW: Float,
        currentY: Float,
        pageBottom: Float,
        captionPaint: Paint,
        sourcePaint: Paint,
        startNewPage: () -> Pair<Canvas, Float>,
        currentCanvas: Canvas
    ): Pair<Canvas, Float> {
        val layout = computeLayout(entry, availW, scale = 1f)
        val captionLines = wrapTextByPaint(entry.rawCaption, captionPaint, availW, maxLines = 4)
        val captionStep = (captionPaint.textSize * 1.24f).coerceAtLeast(12f)
        val sourceLines = if (sourceLine.isNotBlank()) {
            wrapTextByPaint(sourceLine, sourcePaint, availW, maxLines = 3)
        } else emptyList()
        val sourceStep = (sourcePaint.textSize * 1.2f).coerceAtLeast(11f)

        val totalBlockH = 6f + layout.cardH + 13f +
            captionLines.size * captionStep +
            (if (sourceLines.isNotEmpty()) 2f + sourceLines.size * sourceStep else 0f) + 10f

        var canvas = currentCanvas
        var y = currentY
        if (y + totalBlockH > pageBottom) {
            val (nextCanvas, topY) = startNewPage()
            canvas = nextCanvas
            y = topY
        }

        y += 6f
        drawDiagramOnCanvas(canvas, layout, leftX, y, scale = 1f)
        y += layout.cardH + 14f

        val centerX = leftX + availW / 2f
        val capOrigAlign = captionPaint.textAlign
        captionPaint.textAlign = Paint.Align.CENTER
        captionLines.forEach { ln ->
            canvas.drawText(ln, centerX, y, captionPaint)
            y += captionStep
        }
        captionPaint.textAlign = capOrigAlign

        if (sourceLines.isNotEmpty()) {
            y += 1f
            val srcOrigAlign = sourcePaint.textAlign
            sourcePaint.textAlign = Paint.Align.CENTER
            sourceLines.forEach { ln ->
                canvas.drawText(ln, centerX, y, sourcePaint)
                y += sourceStep
            }
            sourcePaint.textAlign = srcOrigAlign
        }
        return canvas to (y + 8f)
    }

    /**
     * Renders a crisp high-resolution PNG of the diagram for embedding in DOCX exports.
     */
    fun renderFigurePngBytes(entry: FigureEntry, targetWidthPx: Int = 1080): Triple<ByteArray, Int, Int> {
        val scale = targetWidthPx / 480f
        val layout = computeLayout(entry, cardW = targetWidthPx.toFloat(), scale = scale)
        val widthPx = targetWidthPx.coerceAtLeast(320)
        val heightPx = layout.cardH.toInt().coerceAtLeast(140)

        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        drawDiagramOnCanvas(canvas, layout, originX = 0f, originY = 0f, scale = scale)

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return Triple(out.toByteArray(), widthPx, heightPx)
    }

    fun buildDocxFigureBlockXml(
        entry: FigureEntry,
        sourceLine: String,
        relId: String,
        docPrId: Int,
        widthPx: Int,
        heightPx: Int,
        fontName: String,
        captionHalfPt: Int = 21,
        boldCaption: Boolean = true
    ): String {
        val widthEmu = 5_040_000L // ~14 cm centered cleanly on A4 printable area
        val heightEmu = (widthEmu.toDouble() * heightPx.coerceAtLeast(1) / widthPx.coerceAtLeast(1))
            .roundToLong()
            .coerceIn(720_000L, 4_200_000L)
        val escFont = escapeXml(fontName)
        val cleanName = "fig_$docPrId.png"
        val captionBoldXml = if (boldCaption) "<w:b/>" else ""

        return buildString {
            appendLine(
                """<w:p><w:pPr><w:jc w:val="center"/><w:keepNext/><w:spacing w:before="140" w:after="60"/></w:pPr>""" +
                    """<w:r><w:drawing><wp:inline><wp:extent cx="$widthEmu" cy="$heightEmu"/><wp:docPr id="$docPrId" name="$cleanName"/>""" +
                    """<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""" +
                    """<pic:pic><pic:nvPicPr><pic:cNvPr id="0" name="$cleanName"/><pic:cNvPicPr/></pic:nvPicPr>""" +
                    """<pic:blipFill><a:blip r:embed="$relId"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""" +
                    """<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$widthEmu" cy="$heightEmu"/></a:xfrm>""" +
                    """<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>""" +
                    """</a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"""
            )
            appendLine(
                """<w:p><w:pPr><w:jc w:val="center"/><w:keepNext/><w:spacing w:before="40" w:after="${if (sourceLine.isNotBlank()) "20" else "140"}" w:line="260" w:lineRule="auto"/></w:pPr>""" +
                    """<w:r><w:rPr><w:rFonts w:ascii="$escFont" w:hAnsi="$escFont" w:cs="$escFont"/><w:color w:val="000000"/><w:sz w:val="$captionHalfPt"/><w:szCs w:val="$captionHalfPt"/>$captionBoldXml</w:rPr>""" +
                    """<w:t xml:space="preserve">${escapeXml(entry.rawCaption)}</w:t></w:r></w:p>"""
            )
            if (sourceLine.isNotBlank()) {
                val srcHalfPt = (captionHalfPt - 2).coerceAtLeast(18)
                appendLine(
                    """<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:before="0" w:after="140" w:line="240" w:lineRule="auto"/></w:pPr>""" +
                        """<w:r><w:rPr><w:rFonts w:ascii="$escFont" w:hAnsi="$escFont" w:cs="$escFont"/><w:color w:val="334155"/><w:sz w:val="$srcHalfPt"/><w:szCs w:val="$srcHalfPt"/><w:i/></w:rPr>""" +
                        """<w:t xml:space="preserve">${escapeXml(sourceLine)}</w:t></w:r></w:p>"""
                )
            }
        }
    }

    private fun wrapTextByPaint(text: String, paint: Paint, maxWidth: Float, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var cur = StringBuilder()
        var idx = 0
        while (idx < words.size) {
            val w = words[idx]
            val candidate = if (cur.isEmpty()) w else "$cur $w"
            if (paint.measureText(candidate) <= maxWidth || cur.isEmpty()) {
                cur = StringBuilder(candidate)
                idx++
            } else {
                lines += cur.toString()
                cur = StringBuilder()
                if (lines.size == maxLines - 1) {
                    val rest = words.drop(idx).joinToString(" ")
                    var clipped = rest
                    while (paint.measureText(clipped) > maxWidth && clipped.length > 4) {
                        clipped = clipped.dropLast(2).trimEnd() + "…"
                    }
                    lines += clipped
                    return lines
                }
            }
        }
        if (cur.isNotEmpty()) lines += cur.toString()
        return lines.take(maxLines)
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
