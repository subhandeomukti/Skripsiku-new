package com.example.export

sealed interface AcademicBlock {
    data class Paragraph(val text: String) : AcademicBlock
    data class Subheading(val text: String) : AcademicBlock
    data class ListItem(val marker: String, val text: String) : AcademicBlock
    data class Table(
        val headers: List<String>,
        val rows: List<List<String>>
    ) : AcademicBlock
}

object AcademicTextFormatter {
    private val subheadingRegex = Regex("^\\d+\\.\\d+(?:\\.\\d+)?\\s+[^\\n]{2,120}$")
    private val orderedRegex = Regex("^(\\d+[.)])\\s+(.+)$")
    private val bulletRegex = Regex("^[-•*]\\s+(.+)$")
    private val tableSeparatorCellRegex = Regex("^:?-{1,}:?$")
    private val doubleBracketCitationRegex = Regex("\\[(\\([^\\]\\n]+\\))\\]")
    private val inlineSingleAsteriskRegex = Regex("(?<!\\*)\\*([^\\*\\n]{1,120}?)\\*(?!\\*)")

    fun cleanText(raw: String): String = raw
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace("**", "")
        .replace("__", "")
        .replace(doubleBracketCitationRegex, "$1")
        .replace("\r\n", "\n")
        .trim()

    fun stripInlineMarkdown(text: String): String = text
        .replace("**", "")
        .replace("__", "")
        .replace(inlineSingleAsteriskRegex, "$1")
        .replace(doubleBracketCitationRegex, "$1")
        .trim()

    fun isTableRowLine(line: String): Boolean {
        val t = line.trim()
        if (!t.contains('|')) return false
        val pipeCount = t.count { it == '|' }
        return pipeCount >= 2 || (t.startsWith("|") && pipeCount >= 2)
    }

    fun isTableSeparatorLine(line: String): Boolean {
        val cells = splitTableRow(line)
        if (cells.isEmpty()) return false
        return cells.all { cell ->
            val clean = cell.replace(" ", "")
            clean.isNotEmpty() && tableSeparatorCellRegex.matches(clean)
        }
    }

    private fun splitTableRow(line: String): List<String> {
        var t = line.trim()
        if (t.startsWith("|")) t = t.substring(1)
        if (t.endsWith("|")) t = t.substring(0, t.length - 1)
        return t.split("|").map { stripInlineMarkdown(it.trim()) }
    }

    fun computeColumnWeights(table: AcademicBlock.Table): FloatArray {
        val colCount = table.headers.size.coerceAtLeast(1)
        val raw = FloatArray(colCount) { col ->
            val headerLen = table.headers.getOrNull(col)?.length ?: 6
            val avgRowLen = if (table.rows.isNotEmpty()) {
                table.rows.map { it.getOrNull(col)?.length ?: 0 }.average().toFloat()
            } else {
                headerLen.toFloat()
            }
            val score = maxOf(headerLen.toFloat(), avgRowLen).coerceIn(10f, 80f)
            score
        }
        val sum = raw.sum().coerceAtLeast(1f)
        val normalized = FloatArray(colCount) { i -> (raw[i] / sum).coerceAtLeast(0.14f) }
        val normSum = normalized.sum().coerceAtLeast(1f)
        return FloatArray(colCount) { i -> normalized[i] / normSum }
    }

    fun parseBlocks(raw: String): List<AcademicBlock> {
        val cleaned = cleanText(raw)
        if (cleaned.isBlank()) return emptyList()
        val lines = cleaned.split("\n")
        val blocks = mutableListOf<AcademicBlock>()
        var i = 0
        while (i < lines.size) {
            val t = lines[i].trim()
            if (t.isBlank()) {
                i++
                continue
            }

            // Detect Markdown pipe table (header row followed by separator row or >= 2 pipe rows)
            if (isTableRowLine(t)) {
                val tableLines = mutableListOf<String>()
                var j = i
                while (j < lines.size) {
                    val lt = lines[j].trim()
                    if (lt.isBlank()) {
                        // Look ahead 1 line in case rows are separated by blank lines (common in AI output)
                        val nextNonBlank = lines.drop(j + 1).firstOrNull { it.trim().isNotBlank() }?.trim()
                        if (nextNonBlank != null && isTableRowLine(nextNonBlank)) {
                            j++
                            continue
                        }
                        break
                    }
                    if (!isTableRowLine(lt)) break
                    tableLines += lt
                    j++
                }
                val hasSeparator = tableLines.any { isTableSeparatorLine(it) }
                if (tableLines.size >= 2 && (hasSeparator || tableLines.size >= 3)) {
                    val dataRows = tableLines
                        .filterNot { isTableSeparatorLine(it) }
                        .map { splitTableRow(it) }
                        .filter { row -> row.any { it.isNotBlank() } }
                    if (dataRows.isNotEmpty()) {
                        val colCount = dataRows.maxOf { it.size }.coerceAtLeast(1)
                        val headers = dataRows.first().let { h ->
                            List(colCount) { idx -> h.getOrElse(idx) { "" } }
                        }
                        val bodyRows = dataRows.drop(1).map { r ->
                            List(colCount) { idx -> r.getOrElse(idx) { "" } }
                        }
                        blocks += AcademicBlock.Table(headers = headers, rows = bodyRows)
                        i = j
                        continue
                    }
                }
            }

            val ordered = orderedRegex.matchEntire(t)
            val bullet = bulletRegex.matchEntire(t)
            when {
                subheadingRegex.matches(t) && !t.endsWith(".") ->
                    blocks += AcademicBlock.Subheading(stripInlineMarkdown(t))
                ordered != null ->
                    blocks += AcademicBlock.ListItem(ordered.groupValues[1], stripInlineMarkdown(ordered.groupValues[2].trim()))
                bullet != null ->
                    blocks += AcademicBlock.ListItem("•", stripInlineMarkdown(bullet.groupValues[1].trim()))
                else ->
                    blocks += AcademicBlock.Paragraph(stripInlineMarkdown(t))
            }
            i++
        }
        return blocks
    }

    fun filterOutDuplicateHeading(sectionTitle: String, blocks: List<AcademicBlock>): List<AcademicBlock> {
        if (blocks.isEmpty() || sectionTitle.isBlank()) return blocks
        val first = blocks.first()
        val firstText = when (first) {
            is AcademicBlock.Subheading -> first.text
            is AcademicBlock.Paragraph -> if (first.text.length <= 80) first.text else return blocks
            else -> return blocks
        }

        fun norm(s: String) = s.replace(Regex("^#{1,6}\\s*"), "")
            .replace("**", "")
            .replace("__", "")
            .replace("*", "")
            .replace(Regex("[.:;\\-_()]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()

        val normFirst = norm(firstText)
        val normTitle = norm(sectionTitle)
        val titleWithoutNum = sectionTitle.replace(Regex("^\\d+\\.\\d+(?:\\.\\d+)?\\s*"), "").trim()
        val normTitleNoNumber = norm(titleWithoutNum)

        val isDuplicate = when {
            normTitle.isNotBlank() && normFirst == normTitle -> true
            normTitle.isNotBlank() && firstText.length <= sectionTitle.length + 12 && normFirst.startsWith(normTitle) -> true
            normTitleNoNumber.isNotBlank() && normFirst == normTitleNoNumber -> true
            else -> false
        }

        return if (isDuplicate) blocks.drop(1) else blocks
    }
}
