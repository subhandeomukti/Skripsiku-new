package com.example.data.model

import com.example.export.AcademicBlock

data class FigureEntry(
    val label: String,
    val number: String,
    val title: String,
    val rawCaption: String,
    val sourceLine: String = "",
    val sectionTitle: String = "",
    val conceptNodes: List<String> = emptyList(),
    val descriptionLine: String = ""
)

data class ConsumedFigureBlock(
    val entry: FigureEntry,
    val sourceLine: String,
    val nextBlockIndex: Int
)

object FigureHelper {
    private val captionRegex = Regex(
        """(?i)^(gambar|figure|skema|bagan|grafik|diagram)\s+(\d+(?:\.\d+)?)\s*[:.\-–]?\s*(.*)$"""
    )

    private val leadingGenericWords = Regex(
        """(?i)^(?:skema|bagan|diagram|grafik|gambar|figure|alur|hubungan|kerangka|konsep|model|proses|struktur|siklus|peta|interaksi|keterkaitan|pengaruh|dinamika|arsitektur|skenario)\s+"""
    )

    private val flowDescPrefixRegex = Regex(
        """(?i)^(?:ilustrasi\s+konseptual|ilustrasi|skema\s+konseptual|skema|alur\s+gambar|alur_gambar|alur|diagram|bagan|visualisasi)\s*[:.\-–]\s*(.+)$"""
    )

    private val arrowSplitRegex = Regex("""\s*(?:→|->|=>|↔|<->)\s*""")

    fun stripMarkdownWrapper(raw: String): String {
        var s = raw.trim()
        s = s.replace(Regex("^#{1,6}\\s+"), "").replace(Regex("^>\\s+"), "").trim()
        repeat(3) {
            when {
                s.startsWith("**") && s.endsWith("**") && s.length > 4 ->
                    s = s.substring(2, s.length - 2).trim()
                s.startsWith("__") && s.endsWith("__") && s.length > 4 ->
                    s = s.substring(2, s.length - 2).trim()
                s.startsWith("*") && s.endsWith("*") && s.length > 2 && !s.startsWith("**") ->
                    s = s.substring(1, s.length - 1).trim()
                s.startsWith("_") && s.endsWith("_") && s.length > 2 && !s.startsWith("__") ->
                    s = s.substring(1, s.length - 1).trim()
            }
        }
        s = s.replace("**", "").replace("__", "").trim()
        return s
    }

    fun isFigureFlowDescription(line: String): Boolean {
        val clean = stripMarkdownWrapper(line).trim()
        if (clean.length < 6 || clean.length > 520) return false
        val unwrapped = unwrapBrackets(clean)
        if (flowDescPrefixRegex.matches(unwrapped)) return true
        val looksWrapped = (clean.startsWith("(") && clean.endsWith(").")) ||
            (clean.startsWith("(") && clean.endsWith(")")) ||
            (clean.startsWith("[") && clean.endsWith("]"))
        return looksWrapped && arrowSplitRegex.containsMatchIn(unwrapped)
    }

    fun parseFlowDescription(rawLine: String): Pair<List<String>, String> {
        val clean = stripMarkdownWrapper(rawLine).trim()
        val unwrapped = unwrapBrackets(clean)
        val body = flowDescPrefixRegex.find(unwrapped)?.groupValues?.get(1)?.trim() ?: unwrapped
        val cleanBody = body.trimEnd('.').trim()
        val parts = if (arrowSplitRegex.containsMatchIn(cleanBody)) {
            cleanBody.split(arrowSplitRegex)
        } else if (cleanBody.contains(';')) {
            cleanBody.split(';')
        } else {
            emptyList()
        }
        val nodes = parts
            .map { it.trim().trim('(', ')', '.', ':', '-', '–', '"') }
            .filter { it.length in 2..64 }
            .distinctBy { it.lowercase() }
            .take(6)
            .map { p -> p.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.uppercaseChar() else ch } }
        return if (nodes.size >= 2) nodes to cleanBody else emptyList<String>() to cleanBody
    }

    private fun unwrapBrackets(raw: String): String {
        var s = raw.trim().trimEnd('.').trim()
        if ((s.startsWith("(") && s.endsWith(")")) || (s.startsWith("[") && s.endsWith("]"))) {
            s = s.substring(1, s.length - 1).trim().trimEnd('.').trim()
        }
        return s
    }

    fun parseFigureCaption(line: String, sectionTitle: String = "", sourceLine: String = ""): FigureEntry? {
        val clean = stripMarkdownWrapper(line)
        if (clean.length < 7 || clean.length > 260) return null
        val match = captionRegex.find(clean) ?: return null
        val rawKind = match.groupValues[1].replaceFirstChar { it.uppercaseChar() }
        val number = match.groupValues[2].trim()
        val rawTitle = match.groupValues[3].trim().trimEnd('.')
        if (rawTitle.isBlank()) return null

        val normalizedKind = when (rawKind.lowercase()) {
            "gambar" -> "Gambar"
            "figure" -> "Figure"
            "skema" -> "Skema"
            "bagan" -> "Bagan"
            "grafik" -> "Grafik"
            "diagram" -> "Diagram"
            else -> rawKind
        }

        val label = "$normalizedKind $number"
        val cleanCaption = "$label. $rawTitle"
        val nodes = extractConceptNodes(rawTitle)
        return FigureEntry(
            label = label,
            number = number,
            title = rawTitle,
            rawCaption = cleanCaption,
            sourceLine = sourceLine.trim(),
            sectionTitle = sectionTitle.trim(),
            conceptNodes = nodes
        )
    }

    fun consumeFigureBlock(blocks: List<AcademicBlock>, captionIndex: Int): ConsumedFigureBlock? {
        val captionBlock = blocks.getOrNull(captionIndex) as? AcademicBlock.Paragraph ?: return null
        var entry = parseFigureCaption(captionBlock.text) ?: return null
        var cursor = captionIndex + 1
        var srcLine = ""

        val next1 = blocks.getOrNull(cursor)
        if (next1 is AcademicBlock.Paragraph && isFigureFlowDescription(next1.text)) {
            val (parsedNodes, descText) = parseFlowDescription(next1.text)
            entry = entry.copy(
                conceptNodes = if (parsedNodes.size >= 2) parsedNodes else entry.conceptNodes,
                descriptionLine = descText
            )
            cursor++
        }

        val next2 = blocks.getOrNull(cursor)
        if (next2 is AcademicBlock.Paragraph && BaitulHikmahJournalHelper.isSourceLine(next2.text)) {
            srcLine = stripMarkdownWrapper(next2.text)
            entry = entry.copy(sourceLine = srcLine)
            cursor++
        }

        return ConsumedFigureBlock(
            entry = entry,
            sourceLine = srcLine,
            nextBlockIndex = cursor
        )
    }

    fun isFigureCaption(line: String): Boolean = parseFigureCaption(line) != null

    fun extractConceptNodes(title: String): List<String> {
        var working = title.trim().trimEnd('.', ':')
        repeat(3) {
            val stripped = working.replaceFirst(leadingGenericWords, "").trim()
            if (stripped != working && stripped.length >= 6) {
                working = stripped
            }
        }

        val splitRegex = Regex("""\s*(?:→|->|=>|↔|<->|,|;|\bdan\b|\band\b|\bterhadap\b|&|/)\s*""", RegexOption.IGNORE_CASE)
        val rawParts = working.split(splitRegex)
            .map { it.trim().trim('(', ')', '.', ':', '-', '–') }
            .filter { it.length in 2..56 }
            .distinctBy { it.lowercase() }

        return if (rawParts.size in 2..6) {
            rawParts.map { part ->
                part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.uppercaseChar() else ch }
            }
        } else {
            emptyList()
        }
    }

    fun extractFigures(sections: List<DocumentSection>): List<FigureEntry> {
        val result = mutableListOf<FigureEntry>()
        val seenKeys = mutableSetOf<String>()

        sections.forEach { sec ->
            if (sec.chapterGroup.equals("AWAL", ignoreCase = true)) return@forEach
            if (sec.content.isBlank()) return@forEach

            val lines = sec.content.replace("\r\n", "\n").lines()
            var i = 0
            while (i < lines.size) {
                val line = lines[i].trim()
                if (line.isNotBlank()) {
                    var parsed = parseFigureCaption(line, sectionTitle = sec.sectionTitle)
                    if (parsed != null) {
                        var cursor = i + 1
                        // Skip blank lines and consume optional (Ilustrasi Konseptual: ...) line
                        var look = cursor
                        while (look < lines.size && lines[look].trim().isBlank() && look - i <= 2) {
                            look++
                        }
                        if (look < lines.size && isFigureFlowDescription(lines[look].trim())) {
                            val (flowNodes, descText) = parseFlowDescription(lines[look].trim())
                            parsed = parsed.copy(
                                conceptNodes = if (flowNodes.size >= 2) flowNodes else parsed.conceptNodes,
                                descriptionLine = descText
                            )
                            i = look
                            look = i + 1
                            while (look < lines.size && lines[look].trim().isBlank() && look - i <= 2) {
                                look++
                            }
                        }
                        var srcLine = ""
                        if (look < lines.size) {
                            val nextClean = stripMarkdownWrapper(lines[look].trim())
                            if (BaitulHikmahJournalHelper.isSourceLine(nextClean)) {
                                srcLine = nextClean
                                i = look
                            }
                        }
                        val key = "${parsed.label.lowercase()}|${parsed.title.lowercase()}"
                        if (seenKeys.add(key)) {
                            result += parsed.copy(sourceLine = srcLine)
                        }
                    }
                }
                i++
            }
        }
        return result
    }

    fun buildFigureSvg(entry: FigureEntry): String {
        val nodes = entry.conceptNodes
        val svgWidth = 680
        if (nodes.size >= 2) {
            val colsPerRow = if (nodes.size <= 3) nodes.size else 2
            val rows = nodes.chunked(colsPerRow)
            val padX = 24
            val gapX = 28
            val gapY = 26
            val boxW = (svgWidth - padX * 2 - gapX * (colsPerRow - 1)) / colsPerRow
            val maxCharsPerLine = (boxW / 7).coerceIn(14, 34)
            val wrappedRows = rows.map { row ->
                row.map { wrapText(it, maxChars = maxCharsPerLine, maxLines = 4) }
            }
            val rowHeights = wrappedRows.map { rowLines ->
                val maxLines = rowLines.maxOfOrNull { it.size } ?: 1
                (44 + (maxLines - 1) * 16).coerceAtLeast(58)
            }
            val topHeaderH = 30
            val totalRowsH = rowHeights.sum() + gapY * (rows.size - 1)
            val svgHeight = topHeaderH + totalRowsH + 16

            return buildString {
                append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $svgWidth $svgHeight" width="100%" role="img" aria-label="${xmlEsc(entry.rawCaption)}" style="display:block;max-width:100%;height:auto;background:#FFFFFF;border-radius:8px;">""")
                append("""<defs><marker id="fig-arrow" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path d="M 0 1 L 10 5 L 0 9 z" fill="#0E7490"/></marker></defs>""")
                append("""<rect x="1" y="1" width="${svgWidth - 2}" height="${svgHeight - 2}" rx="8" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
                append("""<text x="$padX" y="18" font-family="Arial,sans-serif" font-size="10" font-weight="bold" fill="#0E7490" letter-spacing="0.4">${xmlEsc(entry.label.uppercase())} — SKEMA KONSEPTUAL</text>""")

                var curY = topHeaderH
                var globalIdx = 0
                wrappedRows.forEachIndexed { rIdx, rowWrapped ->
                    val boxH = rowHeights[rIdx]
                    val isSingleTail = rowWrapped.size < colsPerRow
                    val rowPadX = if (isSingleTail) (svgWidth - (rowWrapped.size * boxW + (rowWrapped.size - 1) * gapX)) / 2 else padX
                    rowWrapped.forEachIndexed { cIdx, lines ->
                        val x = rowPadX + cIdx * (boxW + gapX)
                        val isLastNode = globalIdx == nodes.lastIndex
                        val fill = if (isLastNode) "#ECFEFF" else "#FFFFFF"
                        val stroke = if (isLastNode) "#0891B2" else "#334155"
                        val strokeW = if (isLastNode) "1.6" else "1.2"
                        append("""<rect x="$x" y="$curY" width="$boxW" height="$boxH" rx="7" fill="$fill" stroke="$stroke" stroke-width="$strokeW"/>""")
                        val centerX = x + boxW / 2
                        val lineHeight = 15
                        val totalTextH = lines.size * lineHeight
                        val startY = curY + (boxH - totalTextH) / 2 + 11
                        lines.forEachIndexed { li, line ->
                            append("""<text x="$centerX" y="${startY + li * lineHeight}" text-anchor="middle" font-family="Arial,sans-serif" font-size="11.5" font-weight="bold" fill="#0F172A">${xmlEsc(line)}</text>""")
                        }
                        if (cIdx < rowWrapped.lastIndex) {
                            val ax1 = x + boxW + 2
                            val ax2 = x + boxW + gapX - 4
                            val ay = curY + boxH / 2
                            append("""<line x1="$ax1" y1="$ay" x2="$ax2" y2="$ay" stroke="#0E7490" stroke-width="1.8" marker-end="url(#fig-arrow)"/>""")
                        }
                        globalIdx++
                    }
                    if (rIdx < wrappedRows.lastIndex) {
                        val arrowX = svgWidth / 2
                        val ay1 = curY + boxH + 2
                        val ay2 = curY + boxH + gapY - 4
                        append("""<line x1="$arrowX" y1="$ay1" x2="$arrowX" y2="$ay2" stroke="#0E7490" stroke-width="1.8" marker-end="url(#fig-arrow)"/>""")
                    }
                    curY += boxH + gapY
                }
                append("</svg>")
            }
        }

        // Single-frame conceptual schematic fallback (zero fabricated data)
        val titleLines = wrapText(entry.title, maxChars = 64, maxLines = 3)
        val descLines = if (entry.descriptionLine.isNotBlank()) {
            wrapText(entry.descriptionLine, maxChars = 70, maxLines = 3)
        } else emptyList()
        val svgHeight = 86 + (titleLines.size - 1) * 18 + if (descLines.isNotEmpty()) descLines.size * 16 + 10 else 0
        return buildString {
            append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $svgWidth $svgHeight" width="100%" role="img" aria-label="${xmlEsc(entry.rawCaption)}" style="display:block;max-width:100%;height:auto;background:#FFFFFF;border-radius:8px;">""")
            append("""<rect x="1" y="1" width="${svgWidth - 2}" height="${svgHeight - 2}" rx="8" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
            append("""<rect x="20" y="16" width="6" height="${svgHeight - 32}" rx="3" fill="#0891B2"/>""")
            append("""<text x="40" y="34" font-family="Arial,sans-serif" font-size="10.5" font-weight="bold" fill="#0E7490" letter-spacing="0.4">${xmlEsc(entry.label.uppercase())} — KERANGKA ILUSTRASI</text>""")
            var ty = 58
            titleLines.forEach { line ->
                append("""<text x="40" y="$ty" font-family="Arial,sans-serif" font-size="13" font-weight="bold" fill="#0F172A">${xmlEsc(line)}</text>""")
                ty += 18
            }
            if (descLines.isNotEmpty()) {
                ty += 4
                descLines.forEach { dLine ->
                    append("""<text x="40" y="$ty" font-family="Arial,sans-serif" font-size="11.5" fill="#334155">${xmlEsc(dLine)}</text>""")
                    ty += 16
                }
            }
            append("</svg>")
        }
    }

    private fun wrapText(text: String, maxChars: Int, maxLines: Int): List<String> {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return listOf(text)
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                lines += current.toString()
                current = StringBuilder(word)
                if (lines.size == maxLines - 1) break
            }
        }
        val consumedCount = lines.sumOf { it.split(Regex("\\s+")).size }
        val rest = words.drop(consumedCount).joinToString(" ")
        if (rest.isNotBlank()) {
            val clipped = if (rest.length > maxChars + 4) rest.take(maxChars + 1).trimEnd() + "…" else rest
            lines += clipped
        }
        return lines.take(maxLines)
    }

    private fun xmlEsc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}
