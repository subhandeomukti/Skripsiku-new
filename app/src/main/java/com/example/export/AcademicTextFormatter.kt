package com.example.export

sealed interface AcademicBlock {
    data class Paragraph(val text: String) : AcademicBlock
    data class Subheading(val text: String) : AcademicBlock
    data class ListItem(val marker: String, val text: String) : AcademicBlock
}

object AcademicTextFormatter {
    private val subheadingRegex = Regex("^\\d+\\.\\d+(?:\\.\\d+)?\\s+[^\\n]{2,120}$")
    private val orderedRegex = Regex("^(\\d+[.)])\\s+(.+)$")
    private val bulletRegex = Regex("^[-•*]\\s+(.+)$")

    fun cleanText(raw: String): String = raw
        .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        .replace("**", "")
        .replace("__", "")
        .replace("\r\n", "\n")
        .trim()

    fun parseBlocks(raw: String): List<AcademicBlock> {
        val cleaned = cleanText(raw)
        if (cleaned.isBlank()) return emptyList()
        val blocks = mutableListOf<AcademicBlock>()
        for (line in cleaned.split("\n")) {
            val t = line.trim()
            if (t.isBlank()) continue
            val ordered = orderedRegex.matchEntire(t)
            val bullet = bulletRegex.matchEntire(t)
            when {
                subheadingRegex.matches(t) && !t.endsWith(".") ->
                    blocks += AcademicBlock.Subheading(t)
                ordered != null ->
                    blocks += AcademicBlock.ListItem(ordered.groupValues[1], ordered.groupValues[2].trim())
                bullet != null ->
                    blocks += AcademicBlock.ListItem("•", bullet.groupValues[1].trim())
                else ->
                    blocks += AcademicBlock.Paragraph(t)
            }
        }
        return blocks
    }
}
