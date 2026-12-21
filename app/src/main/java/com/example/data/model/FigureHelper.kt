package com.example.data.model

data class FigureEntry(
    val label: String,
    val number: String,
    val title: String,
    val rawCaption: String,
    val sourceLine: String = "",
    val sectionTitle: String = "",
    val conceptNodes: List<String> = emptyList()
)

object FigureHelper {
    private val captionRegex = Regex(
        """(?i)^(gambar|figure|skema|bagan|grafik|diagram)\s+(\d+(?:\.\d+)?)\s*[:.\-–]?\s*(.*)$"""
    )

    private val leadingGenericWords = Regex(
        """(?i)^(?:skema|bagan|diagram|grafik|gambar|figure|alur|hubungan|kerangka|konsep|model|proses|struktur|siklus|peta|interaksi|keterkaitan|pengaruh|dinamika|arsitektur|skenario)\s+"""
    )

    fun stripMarkdownWrapper(raw: String): String {
        var s = raw.trim()
        // Strip leading markdown headings or blockquotes
        s = s.replace(Regex("^#{1,6}\\s+"), "").replace(Regex("^>\\s+"), "").trim()
        // Repeatedly strip outer ** / __ / * / _ wrappers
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
        // Remove stray inner bold markers around caption prefix like "**Gambar 1.** Skema..."
        s = s.replace("**", "").replace("__", "").trim()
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

        // Normalize lowercase kinds cleanly ("gambar" -> "Gambar")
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

    fun isFigureCaption(line: String): Boolean = parseFigureCaption(line) != null

    fun extractConceptNodes(title: String): List<String> {
        var working = title.trim().trimEnd('.', ':')
        // Strip leading generic framing phrases repeatedly (e.g. "Skema Hubungan Latar Belakang, ...")
        repeat(3) {
            val stripped = working.replaceFirst(leadingGenericWords, "").trim()
            if (stripped != working && stripped.length >= 6) {
                working = stripped
            }
        }

        val splitRegex = Regex("""\s*(?:→|->|=>|↔|<->|,|;|\bdan\b|\band\b|\bterhadap\b|&|/)\s*""", RegexOption.IGNORE_CASE)
        val rawParts = working.split(splitRegex)
            .map { it.trim().trim('(', ')', '.', ':', '-', '–') }
            .filter { it.length in 2..48 }
            .distinctBy { it.lowercase() }

        return if (rawParts.size in 2..5) {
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
                    val parsed = parseFigureCaption(line, sectionTitle = sec.sectionTitle)
                    if (parsed != null) {
                        // Look ahead for immediately following "Sumber:" / "Source:" line
                        var srcLine = ""
                        var look = i + 1
                        while (look < lines.size && lines[look].trim().isBlank() && look - i <= 2) {
                            look++
                        }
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
            val count = nodes.size
            val padX = 24
            val gap = 28
            val totalGap = gap * (count - 1)
            val boxW = (svgWidth - padX * 2 - totalGap) / count
            val wrappedNodes = nodes.map { wrapText(it, maxChars = (boxW / 7).coerceIn(10, 22), maxLines = 3) }
            val maxLines = wrappedNodes.maxOfOrNull { it.size } ?: 1
            val boxH = (44 + (maxLines - 1) * 16).coerceAtLeast(56)
            val svgHeight = boxH + 46
            val boxY = 28

            return buildString {
                append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $svgWidth $svgHeight" width="100%" role="img" aria-label="${xmlEsc(entry.rawCaption)}" style="display:block;max-width:100%;height:auto;background:#FFFFFF;border-radius:8px;">""")
                append("""<defs><marker id="fig-arrow" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="6" markerHeight="6" orient="auto-start-reverse"><path d="M 0 1 L 10 5 L 0 9 z" fill="#0E7490"/></marker></defs>""")
                append("""<rect x="1" y="1" width="${svgWidth - 2}" height="${svgHeight - 2}" rx="8" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
                append("""<text x="$padX" y="17" font-family="Arial,sans-serif" font-size="10" font-weight="bold" fill="#0E7490" letter-spacing="0.4">${xmlEsc(entry.label.uppercase())} — SKEMA KONSEPTUAL</text>""")

                wrappedNodes.forEachIndexed { idx, lines ->
                    val x = padX + idx * (boxW + gap)
                    val isLast = idx == count - 1
                    val fill = if (isLast) "#ECFEFF" else "#FFFFFF"
                    val stroke = if (isLast) "#0891B2" else "#334155"
                    val strokeW = if (isLast) "1.6" else "1.2"
                    append("""<rect x="$x" y="$boxY" width="$boxW" height="$boxH" rx="6" fill="$fill" stroke="$stroke" stroke-width="$strokeW"/>""")
                    val centerX = x + boxW / 2
                    val lineHeight = 15
                    val totalTextH = lines.size * lineHeight
                    val startY = boxY + (boxH - totalTextH) / 2 + 11
                    lines.forEachIndexed { li, line ->
                        append("""<text x="$centerX" y="${startY + li * lineHeight}" text-anchor="middle" font-family="Arial,sans-serif" font-size="11.5" font-weight="bold" fill="#0F172A">${xmlEsc(line)}</text>""")
                    }
                    if (!isLast) {
                        val ax1 = x + boxW + 2
                        val ax2 = x + boxW + gap - 4
                        val ay = boxY + boxH / 2
                        append("""<line x1="$ax1" y1="$ay" x2="$ax2" y2="$ay" stroke="#0E7490" stroke-width="1.8" marker-end="url(#fig-arrow)"/>""")
                    }
                }
                append("</svg>")
            }
        }

        // Single-frame conceptual schematic fallback (zero fabricated data)
        val lines = wrapText(entry.title, maxChars = 64, maxLines = 3)
        val svgHeight = 96 + (lines.size - 1) * 18
        return buildString {
            append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $svgWidth $svgHeight" width="100%" role="img" aria-label="${xmlEsc(entry.rawCaption)}" style="display:block;max-width:100%;height:auto;background:#FFFFFF;border-radius:8px;">""")
            append("""<rect x="1" y="1" width="${svgWidth - 2}" height="${svgHeight - 2}" rx="8" fill="#F8FAFC" stroke="#CBD5E1" stroke-width="1.2"/>""")
            append("""<rect x="20" y="16" width="6" height="${svgHeight - 32}" rx="3" fill="#0891B2"/>""")
            append("""<text x="40" y="34" font-family="Arial,sans-serif" font-size="10.5" font-weight="bold" fill="#0E7490" letter-spacing="0.4">${xmlEsc(entry.label.uppercase())} — KERANGKA ILUSTRASI</text>""")
            lines.forEachIndexed { idx, line ->
                append("""<text x="40" y="${58 + idx * 18}" font-family="Arial,sans-serif" font-size="13" font-weight="bold" fill="#0F172A">${xmlEsc(line)}</text>""")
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
        // Remaining words go into the last line (ellipsized only if excessively long)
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
