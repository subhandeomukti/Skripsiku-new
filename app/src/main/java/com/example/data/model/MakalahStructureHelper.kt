package com.example.data.model

object MakalahStructureHelper {

    fun extractRumusanQuestions(rumusanText: String): List<String> {
        if (rumusanText.isBlank()) return emptyList()

        // Pisahkan bila ada beberapa item bernomor yang tergabung dalam satu baris (misal "1. ... 2. ...", "1. ... 2.2 ...", "2.1 ... 2.2 ...")
        val normalized = rumusanText.replace(
            Regex("(?<=[^0-9\\s])\\s+(?=(?:\\d+(?:\\.\\d+)+[.]?|\\d+[.)]|\\(\\d+\\)|\\([a-zA-Z]\\)|[-•*]|[a-zA-Z][.)])\\s+)"),
            "\n"
        )

        val rawLines = normalized.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val numberPattern = Regex("^(?:\\d+(?:\\.\\d+)+[.]?|\\d+[.)]|\\(\\d+\\)|\\([a-zA-Z]\\)|[-•*]|[a-zA-Z][.)])\\s+(.+)$")

        val numbered = rawLines.mapNotNull { line ->
            val m = numberPattern.find(line)
            m?.groupValues?.get(1)?.trim()
        }.filter { it.length >= 8 }

        val fallback = if (numbered.isEmpty()) {
            normalized.split(Regex("(?:\\?\\s+|\\n+)"))
                .map { it.trim() }
                .filter { it.length >= 10 }
        } else numbered

        return fallback.map { q ->
            q.replace(Regex("^(?:\\d+(?:\\.\\d+)+[.]?|\\d+[.)]|\\(\\d+\\)|\\([a-zA-Z]\\)|[-•*]|[a-zA-Z][.)])\\s*"), "").trim()
        }.filter { it.length >= 8 }.take(5)
    }

    private val questionPrefixes = listOf(
        Regex("(?i)^bagaimanakah\\s+"),
        Regex("(?i)^bagaimana\\s+"),
        Regex("(?i)^apa\\s+yang\\s+dimaksud\\s+dengan\\s+"),
        Regex("(?i)^apa\\s+sajakah\\s+"),
        Regex("(?i)^apa\\s+saja\\s+"),
        Regex("(?i)^apakah\\s+"),
        Regex("(?i)^apa\\s+"),
        Regex("(?i)^mengapakah\\s+"),
        Regex("(?i)^mengapa\\s+"),
        Regex("(?i)^sejauh\\s+manakah\\s+"),
        Regex("(?i)^sejauh\\s+mana\\s+"),
        Regex("(?i)^siapa\\s+saja\\s+"),
        Regex("(?i)^faktor\\s+apa\\s+saja\\s+yang\\s+"),
        Regex("(?i)^cara\\s+apa\\s+saja\\s+yang\\s+"),
        Regex("(?i)^langkah\\s+apa\\s+saja\\s+yang\\s+")
    )

    private val danglingConnectors = setOf(
        "dan", "serta", "yang", "di", "ke", "dari", "untuk", "pada",
        "dalam", "dengan", "oleh", "sebagai", "guna", "terhadap", "atau", "maupun"
    )

    private fun stripQuestionPhrases(raw: String): String {
        var cleaned = raw.trim().trimEnd('?', '.', ';', ':', ',').trim()
        cleaned = cleaned.replace(Regex("(?i)\\s+serta\\s+bagaimana(?:kah)?\\s+"), " serta ")
        cleaned = cleaned.replace(Regex("(?i)\\s+dan\\s+bagaimana(?:kah)?\\s+"), " dan ")
        cleaned = cleaned.replace(Regex("(?i)\\s+apa\\s+(?:saja\\s+)?yang\\s+"), " yang ")
        for (rx in questionPrefixes) {
            if (rx.containsMatchIn(cleaned)) {
                val stripped = cleaned.replaceFirst(rx, "").trim()
                if (stripped.length >= 8) {
                    cleaned = stripped
                    break
                }
            }
        }
        cleaned = cleaned.replace(Regex("(?i)\\s+\\d+(?:\\.\\d+)*[.)]?\\s+"), " ")
        cleaned = cleaned.replace(Regex("\\s+"), " ").trim()
        return fixKnownTruncatedSuffixes(cleaned)
    }

    private fun fixKnownTruncatedSuffixes(raw: String): String {
        return when {
            raw.endsWith(" perguruan ti", ignoreCase = true) -> raw + "nggi"
            raw.endsWith(" pergese", ignoreCase = true) -> raw + "ran"
            else -> raw
        }
    }

    private fun trimTrailingConnectors(text: String): String {
        val words = text.trim().split(Regex("\\s+")).toMutableList()
        while (words.size > 4 && words.last().lowercase().trimEnd(',', ';', ':') in danglingConnectors) {
            words.removeAt(words.lastIndex)
        }
        return words.joinToString(" ").trimEnd(',', ';', ':').trim()
    }

    fun cleanSubheadingForDisplay(rawTitle: String): String {
        val trimmed = rawTitle.trim().trimEnd('.')
        val numMatch = Regex("^(\\d+\\.\\d+(?:\\.\\d+)?)\\s+(.+)$").find(trimmed)
            ?: return fixKnownTruncatedSuffixes(trimmed)
        val numPrefix = numMatch.groupValues[1]
        val bodyPart = numMatch.groupValues[2].trim()
        if (!numPrefix.startsWith("2.")) {
            return "$numPrefix ${fixKnownTruncatedSuffixes(bodyPart)}"
        }
        var cleaned = trimTrailingConnectors(stripQuestionPhrases(bodyPart))
        cleaned = cleaned.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase() else ch.toString()
        }
        return "$numPrefix $cleaned"
    }

    fun buildDiscussionSubheadings(rumusanText: String): List<String> {
        val questions = extractRumusanQuestions(rumusanText)
        if (questions.isEmpty()) return emptyList()

        return questions.mapIndexed { idx, q ->
            var cleaned = q.trim()
            cleaned = cleaned.replace(Regex("^(?:\\d+(?:\\.\\d+)+[.]?|\\d+[.)]|\\(\\d+\\)|\\([a-zA-Z]\\)|[-•*]|[a-zA-Z][.)])\\s*"), "").trim()
            cleaned = stripQuestionPhrases(cleaned)
            cleaned = cleaned.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase() else ch.toString()
            }
            val safeCleaned = safeTruncateSubheading(cleaned, maxChars = 115)
            "2.${idx + 1} $safeCleaned"
        }
    }

    private fun safeTruncateSubheading(text: String, maxChars: Int = 115): String {
        val base = if (text.length <= maxChars) {
            text
        } else {
            val sub = text.take(maxChars)
            val lastSpace = sub.lastIndexOf(' ')
            if (lastSpace > 35) sub.substring(0, lastSpace).trimEnd() else sub
        }
        return trimTrailingConnectors(base)
    }

    data class KataPengantarParts(
        val bodyParagraphs: String,
        val dateLine: String,
        val authorLine: String,
        val nimLine: String
    )

    fun splitKataPengantar(raw: String, fallbackAuthor: String, fallbackNim: String): KataPengantarParts {
        val cleaned = raw.replace("[BLANK]", "").trim()
        val rawLines = cleaned.lines().map { it.trim() }.filter { it.isNotBlank() }
        val datePattern = Regex("(?:Januari|Februari|Maret|April|Mei|Juni|Juli|Agustus|September|Oktober|November|Desember)", RegexOption.IGNORE_CASE)
        val dateIdx = rawLines.indexOfLast { it.length <= 45 && datePattern.containsMatchIn(it) }

        return if (dateIdx >= 0 && dateIdx >= rawLines.size - 4) {
            val body = rawLines.subList(0, dateIdx).joinToString("\n\n")
            val dateLine = rawLines[dateIdx]
            val trailing = rawLines.subList(dateIdx + 1, rawLines.size)
            val nimLine = trailing.firstOrNull { it.startsWith("NIM", ignoreCase = true) }
                ?: if (fallbackNim.isNotBlank()) "NIM: $fallbackNim" else ""
            val authorLine = trailing.firstOrNull { !it.startsWith("NIM", ignoreCase = true) }
                ?: fallbackAuthor.ifBlank { "Penyusun" }
            KataPengantarParts(body, dateLine, authorLine, nimLine)
        } else {
            val body = rawLines.joinToString("\n\n")
            val fallbackDate = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale("id", "ID")).format(java.util.Date())
            KataPengantarParts(
                bodyParagraphs = body,
                dateLine = fallbackDate,
                authorLine = fallbackAuthor.ifBlank { "Penyusun" },
                nimLine = if (fallbackNim.isNotBlank()) "NIM: $fallbackNim" else ""
            )
        }
    }

    fun buildTocEntries(
        sections: List<DocumentSection>,
        hasReferences: Boolean,
        includeKataPengantar: Boolean = true
    ): List<Pair<String, Boolean>> {
        val entries = mutableListOf<Pair<String, Boolean>>()
        val kataPengantar = sections.firstOrNull { it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) }
        val abstrak = sections.firstOrNull { it.sectionTitle.contains("Abstrak", ignoreCase = true) }
        if (abstrak != null) entries += (abstrak.sectionTitle.uppercase() to true)
        if (includeKataPengantar && kataPengantar != null) entries += ("KATA PENGANTAR" to true)
        entries += ("DAFTAR ISI" to true)
        if (FigureHelper.extractFigures(sections).isNotEmpty()) {
            entries += ("DAFTAR GAMBAR" to true)
        }

        var lastChapter = ""
        sections.forEach { sec ->
            if (sec.chapterGroup.equals("AWAL", ignoreCase = true)) return@forEach
            if (IazMakalahHelper.isLampiranSection(sec) && sec.content.isBlank()) return@forEach
            if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter) {
                entries += (IazMakalahHelper.normalizeChapterGroupTitle(sec.chapterGroup) to true)
                lastChapter = sec.chapterGroup
            }
            if (!IazMakalahHelper.isLampiranSection(sec)) {
                entries += (cleanSubheadingForDisplay(sec.sectionTitle) to false)
            }
        }
        if (hasReferences) {
            entries += ("DAFTAR PUSTAKA" to true)
        }
        return entries
    }
}
