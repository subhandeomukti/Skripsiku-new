package com.example.export

sealed interface AcademicBlock {
    data class ChapterHeading(val text: String) : AcademicBlock
    data class SubHeading(val text: String) : AcademicBlock
    data class NumberedItem(val numberPrefix: String, val text: String) : AcademicBlock
    data class BodyParagraph(val text: String) : AcademicBlock
    data class TocLine(val title: String, val isMajor: Boolean) : AcademicBlock
}

object AcademicTextFormatter {

    private val subheadingRegex = Regex("^\\d+\\.\\d+(?:\\.\\d+)?\\s+.+")
    private val numberedRegex = Regex("^(\\d+[.)])\\s+(.+)")
    private val bulletRegex = Regex("^[-•*]\\s+(.+)")

    fun cleanBodyText(raw: String, chapterGroup: String, sectionTitle: String): String {
        var text = raw.replace("\r\n", "\n")
            .replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
            .replace("**", "")
            .replace("__", "")
            .replace("```", "")
            .trim()

        val lines = text.lines().toMutableList()
        while (lines.isNotEmpty()) {
            val first = lines.first().trim()
            if (first.isBlank() ||
                first.equals(chapterGroup.trim(), ignoreCase = true) ||
                first.equals(sectionTitle.trim(), ignoreCase = true) ||
                first.removeSuffix(".").equals(sectionTitle.trim().removeSuffix("."), ignoreCase = true)
            ) {
                lines.removeAt(0)
            } else {
                break
            }
        }
        text = lines.joinToString("\n").trim()
        return text
    }

    fun normalizeSubheading(title: String): String =
        title.trim().removeSuffix(".")

    fun splitIntoBalancedParagraphs(rawBody: String): List<String> {
        val rawParas = rawBody.split(Regex("\\n\\s*\\n+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val out = mutableListOf<String>()
        for (para in rawParas) {
            val singleLines = para.lines().map { it.trim() }.filter { it.isNotBlank() }
            if (singleLines.size > 1 && singleLines.all { numberedRegex.matches(it) || bulletRegex.matches(it) || subheadingRegex.matches(it) }) {
                out.addAll(singleLines)
            } else if (para.length > 950 && !numberedRegex.matches(para)) {
                val sentences = para.split(Regex("(?<=[.!?])\\s+")).filter { it.isNotBlank() }
                if (sentences.size >= 6) {
                    val mid = sentences.size / 2
                    out.add(sentences.take(mid).joinToString(" "))
                    out.add(sentences.drop(mid).joinToString(" "))
                } else {
                    out.add(para.replace("\n", " "))
                }
            } else {
                out.add(para.replace("\n", " "))
            }
        }
        return out
    }

    fun parseSectionBlocks(
        chapterGroup: String,
        sectionTitle: String,
        rawContent: String
    ): List<AcademicBlock> {
        val cleaned = cleanBodyText(rawContent, chapterGroup, sectionTitle)
        val blocks = mutableListOf<AcademicBlock>()
        if (sectionTitle != chapterGroup) {
            blocks.add(AcademicBlock.SubHeading(normalizeSubheading(sectionTitle)))
        }
        if (cleaned.isBlank()) {
            blocks.add(AcademicBlock.BodyParagraph("(Bagian ini belum diisi.)"))
            return blocks
        }

        val items = splitIntoBalancedParagraphs(cleaned)
        for (item in items) {
            val numMatch = numberedRegex.find(item)
            val bulMatch = bulletRegex.find(item)
            when {
                subheadingRegex.matches(item) -> blocks.add(AcademicBlock.SubHeading(normalizeSubheading(item)))
                numMatch != null -> blocks.add(
                    AcademicBlock.NumberedItem(numMatch.groupValues[1], numMatch.groupValues[2].trim())
                )
                bulMatch != null -> blocks.add(
                    AcademicBlock.NumberedItem("•", bulMatch.groupValues[1].trim())
                )
                else -> blocks.add(AcademicBlock.BodyParagraph(item))
            }
        }
        return blocks
    }
}
