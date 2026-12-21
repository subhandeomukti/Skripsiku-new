package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AiGroundingSupport

private val GeminiInk = Color(0xFF1F1F1F)
private val GeminiInkMuted = Color(0xFF5F6368)
private val GeminiDivider = Color(0xFFE3E8EF)
private val GeminiCodeBg = Color(0xFFF4F6FA)
private val GeminiCitationBlue = Color(0xFF1A73E8)

private val INLINE_MD_TOKEN = Regex("(\\*\\*[^*\\n]+\\*\\*|`[^`\\n]+`|\\*[^*\\n]+\\*)")
private val ORDERED_ITEM_REGEX = Regex("^(\\s*)(\\d+[.)])\\s+(.*)$")
private val TABLE_SEP_REGEX = Regex("^\\s*\\|?(?:\\s*:?-{2,}:?\\s*\\|)+\\s*(?::?-{2,}:?\\s*\\|?)?\\s*$")

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class BulletItem(val indentLevel: Int, val text: String) : MdBlock
    data class OrderedItem(val indentLevel: Int, val marker: String, val text: String) : MdBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data object Divider : MdBlock
}

@Composable
internal fun GeminiMarkdownResponse(
    rawText: String,
    supports: List<AiGroundingSupport>,
    maxSourceCount: Int,
    isStreaming: Boolean,
    onCopySnippet: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSupports = if (isStreaming) emptyList() else supports
    val activeMaxSources = if (isStreaming) 0 else maxSourceCount
    val blocks = remember(rawText) { parseMarkdownBlocks(rawText) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val fontSize = when (block.level) {
                        1 -> 19.sp
                        2 -> 17.sp
                        else -> 15.5.sp
                    }
                    val rendered = remember(block.text, activeSupports, activeMaxSources) {
                        buildGroundedInlineText(block.text, activeSupports, activeMaxSources)
                    }
                    Text(
                        text = rendered,
                        color = GeminiInk,
                        fontSize = fontSize,
                        lineHeight = (fontSize.value + 7f).sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }

                is MdBlock.Paragraph -> {
                    val rendered = remember(block.text, activeSupports, activeMaxSources) {
                        buildGroundedInlineText(block.text, activeSupports, activeMaxSources)
                    }
                    Text(
                        text = rendered,
                        color = GeminiInk,
                        fontSize = 15.5.sp,
                        lineHeight = 24.sp
                    )
                }

                is MdBlock.BulletItem -> {
                    val rendered = remember(block.text, activeSupports, activeMaxSources) {
                        buildGroundedInlineText(block.text, activeSupports, activeMaxSources)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 14 + 4).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = if (block.indentLevel > 0) "◦" else "•",
                            color = GeminiInk,
                            fontSize = 16.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(18.dp)
                        )
                        Text(
                            text = rendered,
                            color = GeminiInk,
                            fontSize = 15.5.sp,
                            lineHeight = 24.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.OrderedItem -> {
                    val rendered = remember(block.text, activeSupports, activeMaxSources) {
                        buildGroundedInlineText(block.text, activeSupports, activeMaxSources)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 14 + 4).dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = block.marker,
                            color = GeminiInk,
                            fontSize = 15.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(26.dp)
                        )
                        Text(
                            text = rendered,
                            color = GeminiInk,
                            fontSize = 15.5.sp,
                            lineHeight = 24.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MdBlock.Table -> {
                    GeminiMarkdownTable(
                        headers = block.headers,
                        rows = block.rows,
                        supports = activeSupports,
                        maxSourceCount = activeMaxSources
                    )
                }

                is MdBlock.CodeBlock -> {
                    Surface(
                        color = GeminiCodeBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = block.language.ifBlank { "Kode / Format" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GeminiInkMuted,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(onClick = { onCopySnippet(block.code) }) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Salin blok kode",
                                        tint = GeminiInkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = block.code,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = GeminiInk,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                }

                MdBlock.Divider -> {
                    HorizontalDivider(
                        color = GeminiDivider,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GeminiMarkdownTable(
    headers: List<String>,
    rows: List<List<String>>,
    supports: List<AiGroundingSupport>,
    maxSourceCount: Int
) {
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    val colWidth = when {
        colCount <= 2 -> 158.dp
        colCount == 3 -> 134.dp
        else -> 122.dp
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .horizontalScroll(rememberScrollState())
    ) {
        // Header Row (clean Gemini style: bold header + bottom hairline, no outer box cage)
        Row(
            modifier = Modifier.width(IntrinsicSize.Min),
            verticalAlignment = Alignment.Top
        ) {
            for (c in 0 until colCount) {
                val cellText = headers.getOrElse(c) { "" }
                val rendered = remember(cellText, supports, maxSourceCount) {
                    buildGroundedInlineText(cellText, supports, maxSourceCount)
                }
                Text(
                    text = rendered,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GeminiInk,
                    modifier = Modifier
                        .width(colWidth)
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                )
            }
        }
        HorizontalDivider(color = GeminiDivider, thickness = 1.dp)

        rows.forEachIndexed { rowIdx, row ->
            Row(
                modifier = Modifier.width(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top
            ) {
                for (c in 0 until colCount) {
                    val cellText = row.getOrElse(c) { "" }
                    val rendered = remember(cellText, supports, maxSourceCount) {
                        buildGroundedInlineText(cellText, supports, maxSourceCount)
                    }
                    Text(
                        text = rendered,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        fontWeight = if (c == 0) FontWeight.Medium else FontWeight.Normal,
                        color = GeminiInk,
                        modifier = Modifier
                            .width(colWidth)
                            .padding(horizontal = 8.dp, vertical = 11.dp)
                    )
                }
            }
            if (rowIdx < rows.lastIndex) {
                HorizontalDivider(color = GeminiDivider.copy(alpha = 0.75f), thickness = 0.8.dp)
            }
        }
    }
}

internal fun extractFollowUpSuggestions(rawText: String): List<String> {
    if (rawText.isBlank()) return emptyList()
    val headings = rawText.lines()
        .mapNotNull { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("### ") -> trimmed.removePrefix("### ")
                trimmed.startsWith("## ") -> trimmed.removePrefix("## ")
                else -> null
            }?.replace("**", "")?.replace("?", "")?.trim()?.take(42)
        }
        .filter { it.length >= 6 && !it.startsWith("contoh", ignoreCase = true) }
        .distinct()

    if (headings.size >= 2) {
        return listOf(
            "Jelaskan lebih detail bagian ${headings[0]}",
            "Berikan contoh penerapan dari ${headings[1]}"
        )
    }
    if (headings.size == 1) {
        return listOf(
            "Jelaskan lebih detail tentang ${headings[0]}",
            "Buatkan ringkasan poin penting beserta sitasinya"
        )
    }
    return listOf(
        "Buatkan ringkasan poin inti jawaban di atas",
        "Berikan contoh konkret dan penerapannya"
    )
}

private fun parseMarkdownBlocks(raw: String): List<MdBlock> {
    if (raw.isBlank()) return emptyList()
    val lines = raw.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MdBlock>()
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            blocks += MdBlock.Paragraph(paragraphBuffer.joinToString("\n"))
            paragraphBuffer.clear()
        }
    }

    var i = 0
    while (i < lines.size) {
        val rawLine = lines[i]
        val trimmed = rawLine.trim()

        // Code block fence ```
        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines += lines[i]
                i++
            }
            blocks += MdBlock.CodeBlock(lang, codeLines.joinToString("\n"))
            i++
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        // Markdown Table detection: header row + separator row (|---|---|)
        if (trimmed.contains('|') && i + 1 < lines.size && TABLE_SEP_REGEX.matches(lines[i + 1].trim())) {
            flushParagraph()
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowLine = lines[i].trim()
                if (rowLine.isEmpty() || !rowLine.contains('|')) break
                if (TABLE_SEP_REGEX.matches(rowLine)) {
                    i++
                    continue
                }
                rows += splitTableRow(rowLine)
                i++
            }
            if (headers.isNotEmpty()) {
                blocks += MdBlock.Table(headers, rows)
            }
            continue
        }

        // Horizontal rule
        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            blocks += MdBlock.Divider
            i++
            continue
        }

        // Headings
        val trimStart = rawLine.trimStart()
        when {
            trimStart.startsWith("### ") -> {
                flushParagraph()
                blocks += MdBlock.Heading(3, trimStart.removePrefix("### ").trim())
                i++
                continue
            }
            trimStart.startsWith("## ") -> {
                flushParagraph()
                blocks += MdBlock.Heading(2, trimStart.removePrefix("## ").trim())
                i++
                continue
            }
            trimStart.startsWith("# ") -> {
                flushParagraph()
                blocks += MdBlock.Heading(1, trimStart.removePrefix("# ").trim())
                i++
                continue
            }
        }

        // Bullet items
        if (trimStart.startsWith("- ") || trimStart.startsWith("* ") || trimStart.startsWith("• ")) {
            flushParagraph()
            val leadingSpaces = rawLine.length - trimStart.length
            val indentLevel = (leadingSpaces / 2).coerceIn(0, 2)
            blocks += MdBlock.BulletItem(indentLevel, trimStart.drop(2).trimStart())
            i++
            continue
        }

        // Ordered items
        val ordMatch = ORDERED_ITEM_REGEX.matchEntire(rawLine)
        if (ordMatch != null) {
            flushParagraph()
            val leadingSpaces = ordMatch.groupValues[1].length
            val indentLevel = (leadingSpaces / 2).coerceIn(0, 2)
            blocks += MdBlock.OrderedItem(
                indentLevel = indentLevel,
                marker = ordMatch.groupValues[2],
                text = ordMatch.groupValues[3].trimStart()
            )
            i++
            continue
        }

        // Normal paragraph line
        paragraphBuffer += rawLine.trimEnd()
        i++
    }
    flushParagraph()
    return blocks
}

private fun splitTableRow(line: String): List<String> {
    val clean = line.trim().removePrefix("|").removeSuffix("|")
    return clean.split('|').map { it.trim() }
}

internal fun buildGroundedInlineText(
    raw: String,
    supports: List<AiGroundingSupport>,
    maxSourceCount: Int
): AnnotatedString {
    if (raw.isEmpty()) return AnnotatedString("")

    data class StyleSpan(val start: Int, val end: Int, val style: SpanStyle)
    val plainBuilder = StringBuilder()
    val spans = mutableListOf<StyleSpan>()

    var cursor = 0
    for (match in INLINE_MD_TOKEN.findAll(raw)) {
        if (match.range.first > cursor) {
            plainBuilder.append(raw.substring(cursor, match.range.first))
        }
        val token = match.value
        val spanStart = plainBuilder.length
        when {
            token.startsWith("**") && token.endsWith("**") && token.length > 4 -> {
                plainBuilder.append(token.substring(2, token.length - 2))
                spans += StyleSpan(spanStart, plainBuilder.length, SpanStyle(fontWeight = FontWeight.SemiBold))
            }
            token.startsWith("`") && token.endsWith("`") && token.length > 2 -> {
                plainBuilder.append(token.substring(1, token.length - 1))
                spans += StyleSpan(
                    spanStart,
                    plainBuilder.length,
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = GeminiCodeBg,
                        fontSize = 13.5.sp
                    )
                )
            }
            token.startsWith("*") && token.endsWith("*") && token.length > 2 -> {
                plainBuilder.append(token.substring(1, token.length - 1))
                spans += StyleSpan(spanStart, plainBuilder.length, SpanStyle(fontStyle = FontStyle.Italic))
            }
            else -> plainBuilder.append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        plainBuilder.append(raw.substring(cursor))
    }

    val plain = plainBuilder.toString()
    if (supports.isEmpty() || maxSourceCount <= 0) {
        return buildAnnotatedString {
            append(plain)
            spans.forEach { s ->
                if (s.start in 0..plain.length && s.end in s.start..plain.length) {
                    addStyle(s.style, s.start, s.end)
                }
            }
        }
    }

    val insertions = mutableMapOf<Int, MutableSet<Int>>()
    val baseCitationStyle = SpanStyle(
        color = GeminiCitationBlue,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        baselineShift = BaselineShift.Superscript
    )
    supports.forEach { sup ->
        val validIndices = sup.sourceIndices.filter { it in 0 until maxSourceCount }.distinct()
        if (validIndices.isEmpty()) return@forEach
        val needle = sup.text.replace("**", "").replace("`", "").trim()
        if (needle.length < 4) return@forEach
        val foundAt = plain.indexOf(needle, ignoreCase = false)
            .takeIf { it >= 0 }
            ?: plain.indexOf(needle.take(48), ignoreCase = true)
        if (foundAt >= 0) {
            val endPos = (foundAt + if (plain.startsWith(needle, foundAt)) needle.length else needle.take(48).length)
                .coerceAtMost(plain.length)
            insertions.getOrPut(endPos) { linkedSetOf() }.addAll(validIndices)
        }
    }

    if (insertions.isEmpty()) {
        return buildAnnotatedString {
            append(plain)
            spans.forEach { s ->
                if (s.start in 0..plain.length && s.end in s.start..plain.length) {
                    addStyle(s.style, s.start, s.end)
                }
            }
        }
    }

    val sortedPositions = insertions.keys.sorted()
    val shiftMap = IntArray(plain.length + 1)
    var totalShift = 0
    var posIdx = 0
    for (i in 0..plain.length) {
        shiftMap[i] = totalShift
        if (posIdx < sortedPositions.size && sortedPositions[posIdx] == i) {
            val badge = insertions[i].orEmpty().sorted().joinToString("") { "[${it + 1}]" }
            if (badge.isNotEmpty()) {
                totalShift += badge.length + 1
            }
            posIdx++
        }
    }

    return buildAnnotatedString {
        var last = 0
        sortedPositions.forEach { pos ->
            if (pos > last && pos <= plain.length) {
                append(plain.substring(last, pos))
            }
            val badge = insertions[pos].orEmpty().sorted().joinToString("") { "[${it + 1}]" }
            if (badge.isNotEmpty()) {
                append(" ")
                val badgeStart = length
                append(badge)
                addStyle(baseCitationStyle, badgeStart, length)
            }
            last = pos
        }
        if (last < plain.length) {
            append(plain.substring(last))
        }
        spans.forEach { s ->
            val safeStart = s.start.coerceIn(0, plain.length)
            val safeEnd = s.end.coerceIn(safeStart, plain.length)
            val newStart = (safeStart + shiftMap[safeStart]).coerceIn(0, length)
            val newEnd = (safeEnd + shiftMap[safeEnd]).coerceIn(newStart, length)
            if (newEnd > newStart) {
                addStyle(s.style, newStart, newEnd)
            }
        }
    }
}
