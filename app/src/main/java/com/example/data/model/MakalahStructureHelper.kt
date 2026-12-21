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
            Regex("(?i)^apa\\s+yang\\s+dimaksud\\s+dengan\\s+"),
            Regex("(?i)^apa\\s+sajakah\\s+"),
            Regex("(?i)^apa\\s+saja\\s+"),
            Regex("(?i)^apakah\\s+"),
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
            cleaned = cleaned.replace(Regex("(?i)\\s+apa\\s+(?:saja\\s+)?yang\\s+"), " yang ")
            for (rx in prefixes) {
                val stripped = cleaned.replaceFirst(rx, "").trim()
                if (stripped.length >= 8) {
                    cleaned = stripped
                    break
                }
            }
            cleaned = cleaned.replace(Regex("\\s+"), " ").replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase() else ch.toString()
            }.take(95)
            "2.${idx + 1} $cleaned"
        }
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
                entries += (sec.sectionTitle.trimEnd('.') to false)
            }
        }
        if (hasReferences) {
            entries += ("DAFTAR PUSTAKA" to true)
        }
        return entries
    }
}
