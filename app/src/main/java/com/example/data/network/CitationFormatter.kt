package com.example.data.network

import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.ReferenceItem

object CitationFormatter {

    fun formatBibliographyEntry(ref: ReferenceItem, style: CitationStyle, index: Int): String {
        val authors = ref.authors.ifBlank { "Penulis Tidak Tercantum" }
        val year = ref.year.ifBlank { "t.t." }
        val title = ref.title.trim().removeSuffix(".")
        val journal = ref.journalName.trim()
        val cityPrefix = if (ref.publisherCity.isNotBlank() && !ref.publisherCity.contains("tidak tercantum", ignoreCase = true)) {
            "${ref.publisherCity}: "
        } else ""
        val volIssue = buildString {
            if (ref.volume.isNotBlank()) append(ref.volume)
            if (ref.issue.isNotBlank()) append("(${ref.issue})")
        }
        val validPages = ref.pages.takeIf {
            it.isNotBlank() && !it.contains("belum tersedia", ignoreCase = true)
        }.orEmpty()
        val doiSuffix = if (ref.doi.isNotBlank()) " https://doi.org/${ref.doi}" else ""

        return when (style) {
            CitationStyle.APA7 -> buildString {
                append("$authors ($year). $title.")
                if (journal.isNotBlank()) {
                    append(" $journal")
                    if (volIssue.isNotBlank()) append(", $volIssue")
                    if (validPages.isNotBlank()) append(", $validPages")
                    append(".")
                }
                append(doiSuffix)
            }

            CitationStyle.IEEE -> buildString {
                append("[$index] $authors, \"$title,\"")
                if (journal.isNotBlank()) append(" $journal,")
                if (ref.volume.isNotBlank()) append(" vol. ${ref.volume},")
                if (ref.issue.isNotBlank()) append(" no. ${ref.issue},")
                if (validPages.isNotBlank()) append(" hlm. $validPages,")
                append(" $year.")
                if (ref.doi.isNotBlank()) append(" doi: ${ref.doi}.")
            }

            CitationStyle.CHICAGO -> buildString {
                append("$authors. $year. \"$title.\"")
                if (journal.isNotBlank()) append(" $cityPrefix$journal")
                if (volIssue.isNotBlank()) append(" $volIssue")
                if (validPages.isNotBlank()) append(": $validPages")
                append(".")
                append(doiSuffix)
            }

            CitationStyle.HARVARD -> buildString {
                append("$authors ($year) '$title',")
                if (journal.isNotBlank()) append(" $cityPrefix$journal,")
                if (volIssue.isNotBlank()) append(" $volIssue,")
                if (validPages.isNotBlank()) append(" hlm. $validPages.")
                append(doiSuffix)
            }
        }.replace(Regex("\\s+"), " ").trim()
    }

    fun formatInTextOrFootnote(
        ref: ReferenceItem,
        style: CitationStyle,
        mode: CitationMode,
        index: Int
    ): String {
        val firstAuthor = ref.authors.split(";", ",").firstOrNull()?.trim().orEmpty().ifBlank { "Penulis" }
        val year = ref.year.ifBlank { "t.t." }
        val validPages = ref.pages.takeIf {
            it.isNotBlank() && !it.contains("belum tersedia", ignoreCase = true)
        }
        val pagePart = if (validPages != null) ", hlm. $validPages" else ""

        return when {
            mode == CitationMode.FOOTNOTE -> {
                val entry = formatBibliographyEntry(ref, style, index)
                "[$index] $entry"
            }
            style == CitationStyle.IEEE -> "[$index]"
            else -> "($firstAuthor, $year$pagePart)"
        }
    }
}
