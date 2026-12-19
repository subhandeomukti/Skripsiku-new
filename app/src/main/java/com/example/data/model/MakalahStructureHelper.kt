package com.example.data.model

object MakalahStructureHelper {

    fun extractRumusanQuestions(rumusanText: String): List<String> {
        if (rumusanText.isBlank()) return emptyList()
        val lines = rumusanText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val numbered = lines.mapNotNull { line ->
            val m = Regex("^(?:\\d+[.)]|[-•*]|[a-zA-Z][.)])\\s+(.+)$").find(line)
            m?.groupValues?.get(1)?.trim()
        }.filter { it.length >= 10 }

        val fallback = if (numbered.isEmpty()) {
            rumusanText.split(Regex("(?<=\\?)\\s+"))
                .map { it.trim() }
                .filter { it.length >= 12 && it.contains("?") }
        } else numbered

        return fallback.take(5)
    }

    fun buildDiscussionSubheadings(rumusanText: String): List<String> {
        val questions = extractRumusanQuestions(rumusanText)
        if (questions.isEmpty()) return emptyList()

        val prefixes = listOf(
            Regex("(?i)^bagaimanakah\\s+"),
            Regex("(?i)^bagaimana\\s+"),
            Regex("(?i)^apa\\s+sajakah\\s+"),
            Regex("(?i)^apa\\s+saja\\s+"),
            Regex("(?i)^apakah\\s+"),
            Regex("(?i)^apa\\s+yang\\s+dimaksud\\s+dengan\\s+"),
            Regex("(?i)^apa\\s+"),
            Regex("(?i)^mengapakah\\s+"),
            Regex("(?i)^mengapa\\s+"),
            Regex("(?i)^sejauh\\s+mana\\s+"),
            Regex("(?i)^siapa\\s+saja\\s+"),
            Regex("(?i)^faktor\\s+apa\\s+saja\\s+yang\\s+"),
            Regex("(?i)^cara\\s+apa\\s+saja\\s+yang\\s+")
        )

        return questions.mapIndexed { idx, q ->
            var cleaned = q.trim().trimEnd('?', '.', ';', ':').trim()
            for (rx in prefixes) {
                val stripped = cleaned.replaceFirst(rx, "").trim()
                if (stripped.length >= 8) {
                    cleaned = stripped
                    break
                }
            }
            cleaned = cleaned.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase() else ch.toString()
            }.take(95)
            "2.${idx + 1} $cleaned"
        }
    }

    fun buildTocEntries(
        sections: List<DocumentSection>,
        hasReferences: Boolean
    ): List<Pair<String, Boolean>> {
        val entries = mutableListOf<Pair<String, Boolean>>()
        val kataPengantar = sections.firstOrNull { it.sectionTitle.contains("Kata Pengantar", ignoreCase = true) }
        val abstrak = sections.firstOrNull { it.sectionTitle.contains("Abstrak", ignoreCase = true) }
        if (abstrak != null) entries += (abstrak.sectionTitle.uppercase() to true)
        if (kataPengantar != null) entries += ("KATA PENGANTAR" to true)
        entries += ("DAFTAR ISI" to true)

        var lastChapter = ""
        sections.forEach { sec ->
            if (sec.chapterGroup.equals("AWAL", ignoreCase = true)) return@forEach
            if (sec.chapterGroup.isNotBlank() && sec.chapterGroup != lastChapter) {
                entries += (sec.chapterGroup.uppercase() to true)
                lastChapter = sec.chapterGroup
            }
            entries += (sec.sectionTitle.trimEnd('.') to false)
        }
        if (hasReferences) {
            entries += ("DAFTAR PUSTAKA" to true)
        }
        return entries
    }
}
