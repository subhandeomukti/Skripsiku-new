package com.example.data.network

import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.ReferenceItem

data class BibSpan(
    val text: String,
    val italic: Boolean = false
)

object CitationFormatter {

    private val orgKeywords = listOf(
        "undang-undang", "peraturan", "permendikbud", "kementerian", "departemen",
        "badan", "lembaga", "institut", "universitas", "organisasi", "world health",
        "united nations", "unesco", "unicef", "who", "bps", "kemendikbud", "kemenag",
        "mahkamah", "komisi", "pemerintah", "republik indonesia", "anonim"
    )

    private val surnameSuffixes = setOf("jr", "jr.", "sr", "sr.", "ii", "iii", "iv")

    fun splitAuthorNames(rawAuthors: String): List<String> {
        val raw = rawAuthors.trim()
        if (raw.isBlank()) return emptyList()

        // Split major separators first (;, &, dan, and)
        val majorParts = raw
            .split(Regex("\\s*(?:;|\\s+&\\s+|\\s+dan\\s+|\\s+and\\s+)\\s*", RegexOption.IGNORE_CASE))
            .map { it.trim().trimEnd(',') }
            .filter { it.isNotBlank() }

        val out = mutableListOf<String>()
        for (part in majorParts) {
            val commaSegments = part.split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (commaSegments.size <= 1) {
                out += part
                continue
            }
            // Detect whether comma separates "Last, Initials/First" pairs or distinct full names "First Last, First2 Last2"
            val isPairPattern = commaSegments.size == 2 &&
                isLikelyGivenOrInitials(commaSegments[1]) &&
                !looksLikeMultipleFullNames(commaSegments)
            if (isPairPattern) {
                out += "${commaSegments[0]}, ${commaSegments[1]}"
            } else {
                // Re-pair if segments follow alternating Last, Initials, Last2, Initials2
                var i = 0
                while (i < commaSegments.size) {
                    val cur = commaSegments[i]
                    val next = commaSegments.getOrNull(i + 1)
                    if (next != null && isInitialsToken(next) && !isInitialsToken(cur)) {
                        out += "$cur, $next"
                        i += 2
                    } else {
                        out += cur
                        i += 1
                    }
                }
            }
        }
        return out.filter { it.isNotBlank() }
    }

    private fun isInitialsToken(s: String): Boolean {
        val clean = s.trim()
        return clean.matches(Regex("^(?:[A-Za-z]\\.?\\s*){1,4}$"))
    }

    private fun isLikelyGivenOrInitials(s: String): Boolean {
        val clean = s.trim()
        if (isInitialsToken(clean)) return true
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        return words.size == 1 || (words.size == 2 && words.all { it.length <= 2 || it.endsWith(".") })
    }

    private fun looksLikeMultipleFullNames(segments: List<String>): Boolean =
        segments.all { seg ->
            val words = seg.split(Regex("\\s+")).filter { it.isNotBlank() }
            words.size >= 2 && words.none { it.endsWith(".") && it.length <= 2 }
        }

    private fun isOrganizationAuthor(author: String): Boolean {
        val lower = author.lowercase()
        return orgKeywords.any { lower.contains(it) }
    }

    fun extractFirstAuthorSurname(authors: String): String {
        val first = splitAuthorNames(authors).firstOrNull()?.trim().orEmpty()
        if (first.isBlank()) return "Anonim"
        if (isOrganizationAuthor(first)) return first
        if (first.contains(",")) {
            return first.substringBefore(",").trim().ifBlank { "Anonim" }
        }
        val words = first.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return "Anonim"
        val last = words.last()
        return if (last.lowercase() in surnameSuffixes && words.size >= 2) {
            words[words.size - 2]
        } else {
            last
        }
    }

    private fun extractSurnameOfSingleAuthor(author: String): String {
        val clean = author.trim()
        if (clean.isBlank()) return "Anonim"
        if (isOrganizationAuthor(clean)) return clean
        if (clean.contains(",")) {
            return clean.substringBefore(",").trim().ifBlank { "Anonim" }
        }
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return "Anonim"
        val last = words.last()
        return if (last.lowercase() in surnameSuffixes && words.size >= 2) {
            words[words.size - 2]
        } else {
            last
        }
    }

    private fun formatSingleAuthorApa7(author: String): String {
        val clean = author.trim()
        if (clean.isBlank()) return "Anonim."
        if (isOrganizationAuthor(clean)) return clean.trimEnd('.') + "."

        if (clean.contains(",")) {
            val surname = clean.substringBefore(",").trim()
            val given = clean.substringAfter(",").trim()
            val initials = toInitials(given)
            return if (initials.isNotBlank()) "$surname, $initials" else "$surname."
        }

        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size == 1) return "${words[0]}."

        val hasSuffix = words.last().lowercase() in surnameSuffixes && words.size >= 3
        val surname = if (hasSuffix) words[words.size - 2] else words.last()
        val givenWords = if (hasSuffix) words.dropLast(2) else words.dropLast(1)
        val suffixPart = if (hasSuffix) ", ${words.last()}" else ""
        val initials = toInitials(givenWords.joinToString(" "))
        return if (initials.isNotBlank()) "$surname, $initials$suffixPart" else "$surname$suffixPart."
    }

    private fun toInitials(given: String): String {
        if (given.isBlank()) return ""
        val tokens = given
            .replace(".", ". ")
            .split(Regex("\\s+"))
            .map { it.trim().trimEnd(',') }
            .filter { it.isNotBlank() }
        return tokens.joinToString(" ") { tk ->
            val firstChar = tk.firstOrNull { it.isLetter() }
            if (firstChar != null) "${firstChar.uppercaseChar()}." else ""
        }.trim()
    }

    fun formatApa7Authors(rawAuthors: String): String {
        val list = splitAuthorNames(rawAuthors)
        if (list.isEmpty()) return "Anonim."
        val formatted = list.map { formatSingleAuthorApa7(it) }
        return when {
            formatted.size == 1 -> formatted[0]
            formatted.size <= 20 -> formatted.dropLast(1).joinToString(", ") + ", & " + formatted.last()
            else -> formatted.take(19).joinToString(", ") + ", ... " + formatted.last()
        }
    }

    fun isBookReference(ref: ReferenceItem): Boolean {
        val j = ref.journalName.trim()
        if (j.isBlank() || j.equals("Sumber Ilmiah", ignoreCase = true)) return true
        val journalHints = listOf("jurnal", "journal", "prosiding", "proceedings", "review", "letters", "annals", "bulletin")
        val looksLikePeriodical = journalHints.any { j.contains(it, ignoreCase = true) } ||
            ref.volume.isNotBlank() ||
            ref.issue.isNotBlank() ||
            ref.doi.isNotBlank()
        return !looksLikePeriodical && ref.publisherCity.isNotBlank()
    }

    private fun normalizeDoiUrl(doi: String): String {
        val trimmed = doi.trim()
        if (trimmed.isBlank()) return ""
        return when {
            trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            else -> "https://doi.org/${trimmed.removePrefix("doi:").trim()}"
        }
    }

    fun extractPageLabel(ref: ReferenceItem): String {
        val rawPages = ref.pages.trim()
            .replace(Regex("(?i)^(?:hlm|hal|pp?|pages?)\\.?\\s*"), "")
            .replace("–", "-")
            .trim()
        if (rawPages.isNotBlank() && Regex("""^\d+(?:\s*-\s*\d+)?$""").matches(rawPages)) {
            return rawPages.replace(Regex("\\s*-\\s*"), "-")
        }
        val note = ref.quotePageNote.trim()
        val noteMatch = Regex("""(?:halaman|hlm\.?|hal\.?|pp?\.?)\s*(?:sumber\s*:?\s*)?(\d+(?:\s*[-–]\s*\d+)?)""", RegexOption.IGNORE_CASE)
            .find(note)
        return noteMatch?.groupValues?.get(1)?.replace("–", "-")?.replace(Regex("\\s*-\\s*"), "-").orEmpty()
    }

    fun formatInTextOrFootnote(
        ref: ReferenceItem,
        style: CitationStyle,
        mode: CitationMode,
        index: Int
    ): String {
        val authorList = splitAuthorNames(ref.authors)
        val firstSurname = extractFirstAuthorSurname(ref.authors)
        val year = ref.year.ifBlank { "t.t." }
        val pageLabel = extractPageLabel(ref)
        val pageSuffix = if (pageLabel.isNotBlank()) ", hlm. $pageLabel" else ""

        if (mode == CitationMode.FOOTNOTE) {
            val bib = formatBibliography(ref, style, index)
            val footnotePage = if (pageLabel.isNotBlank() && !bib.contains(pageLabel)) {
                " hlm. $pageLabel."
            } else {
                ""
            }
            return "[$index] $bib$footnotePage"
        }
        val authorPhrase = when {
            authorList.size >= 3 -> "$firstSurname dkk."
            authorList.size == 2 -> {
                val secondSurname = extractSurnameOfSingleAuthor(authorList[1])
                if (secondSurname.isNotBlank()) "$firstSurname & $secondSurname" else "$firstSurname dkk."
            }
            else -> firstSurname
        }
        return when (style) {
            CitationStyle.APA7 -> "($authorPhrase, $year$pageSuffix)"
            CitationStyle.IEEE -> if (pageLabel.isNotBlank()) "[$index, hlm. $pageLabel]" else "[$index]"
            CitationStyle.CHICAGO -> "($authorPhrase $year$pageSuffix)"
            CitationStyle.HARVARD -> "($authorPhrase, $year$pageSuffix)"
        }
    }

    fun formatBibliographySpans(
        ref: ReferenceItem,
        style: CitationStyle,
        index: Int
    ): List<BibSpan> {
        val year = ref.year.ifBlank { "t.t." }
        val title = ref.title.trim().trimEnd('.').ifBlank { "Tanpa Judul" }
        val journal = ref.journalName.trim()
        val vol = ref.volume.trim()
        val issue = ref.issue.trim()
        val pages = ref.pages.trim()
        val doiUrl = normalizeDoiUrl(ref.doi)
        val doiSuffix = if (doiUrl.isNotBlank()) " $doiUrl" else ""

        if (style != CitationStyle.APA7) {
            val authorsRaw = ref.authors.ifBlank { "Anonim" }
            val journalLabel = journal.ifBlank { "Sumber Ilmiah" }
            val volIssue = buildString {
                if (vol.isNotBlank()) append(vol)
                if (issue.isNotBlank()) append("($issue)")
            }
            val cityPrefix = if (ref.publisherCity.isNotBlank()) "${ref.publisherCity}: " else ""
            val pagesPart = if (pages.isNotBlank()) ", hlm. $pages" else ""
            val plain = when (style) {
                CitationStyle.IEEE -> "[$index] $authorsRaw, \"$title,\" $journalLabel${if (volIssue.isNotBlank()) ", vol. $volIssue" else ""}$pagesPart, $year.$doiSuffix"
                CitationStyle.CHICAGO -> "$authorsRaw. $year. \"$title.\" $cityPrefix$journalLabel${if (volIssue.isNotBlank()) " $volIssue" else ""}$pagesPart.$doiSuffix"
                CitationStyle.HARVARD -> "$authorsRaw ($year) '$title', $cityPrefix$journalLabel${if (volIssue.isNotBlank()) ", $volIssue" else ""}$pagesPart.$doiSuffix"
                CitationStyle.APA7 -> ""
            }.trim()
            return listOf(BibSpan(plain, italic = false))
        }

        val spans = mutableListOf<BibSpan>()
        val authorsApa = formatApa7Authors(ref.authors).trimEnd()
        val authorPart = if (authorsApa.endsWith(".")) authorsApa else "$authorsApa."
        val isBook = isBookReference(ref)

        if (isBook) {
            spans += BibSpan("$authorPart ($year). ")
            spans += BibSpan(title, italic = true)
            spans += BibSpan(".")
            val publisher = when {
                ref.publisherCity.isNotBlank() && journal.isNotBlank() && !journal.equals("Sumber Ilmiah", ignoreCase = true) ->
                    "${ref.publisherCity.trim()}: $journal"
                journal.isNotBlank() && !journal.equals("Sumber Ilmiah", ignoreCase = true) ->
                    journal
                ref.publisherCity.isNotBlank() ->
                    ref.publisherCity.trim()
                else -> ""
            }
            if (publisher.isNotBlank()) {
                spans += BibSpan(" $publisher.")
            }
            if (doiSuffix.isNotBlank()) {
                spans += BibSpan(doiSuffix)
            }
        } else {
            spans += BibSpan("$authorPart ($year). $title. ")
            spans += BibSpan(journal.ifBlank { "Sumber Ilmiah" }, italic = true)
            if (vol.isNotBlank()) {
                spans += BibSpan(", ")
                spans += BibSpan(vol, italic = true)
                if (issue.isNotBlank()) {
                    spans += BibSpan("($issue)")
                }
            } else if (issue.isNotBlank()) {
                spans += BibSpan(", ($issue)")
            }
            if (pages.isNotBlank()) {
                spans += BibSpan(", $pages")
            }
            spans += BibSpan(".")
            if (doiSuffix.isNotBlank()) {
                spans += BibSpan(doiSuffix)
            }
        }
        return spans
    }

    fun formatBibliography(ref: ReferenceItem, style: CitationStyle, index: Int): String =
        formatBibliographySpans(ref, style, index).joinToString("") { it.text }.trim()
}
