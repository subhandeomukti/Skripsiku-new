package com.example.data.network

import com.example.data.model.CitationMode
import com.example.data.model.CitationStyle
import com.example.data.model.ReferenceItem

object CitationFormatter {

    fun formatInTextOrFootnote(
        ref: ReferenceItem,
        style: CitationStyle,
        mode: CitationMode,
        index: Int
    ): String {
        val surname = ref.authors.split(",").firstOrNull()?.trim()?.split(" ")?.lastOrNull().orEmpty().ifBlank { "Anonim" }
        val year = ref.year.ifBlank { "t.t." }
        if (mode == CitationMode.FOOTNOTE) {
            return "[$index] ${formatBibliography(ref, style, index)}"
        }
        return when (style) {
            CitationStyle.APA7 -> "($surname, $year)"
            CitationStyle.IEEE -> "[$index]"
            CitationStyle.CHICAGO -> "($surname $year)"
            CitationStyle.HARVARD -> "($surname, $year)"
        }
    }

    fun formatBibliography(ref: ReferenceItem, style: CitationStyle, index: Int): String {
        val authors = ref.authors.ifBlank { "Anonim" }
        val year = ref.year.ifBlank { "t.t." }
        val title = ref.title.ifBlank { "Tanpa Judul" }
        val journal = ref.journalName.ifBlank { "Sumber Ilmiah" }
        val volIssue = buildString {
            if (ref.volume.isNotBlank()) append(ref.volume)
            if (ref.issue.isNotBlank()) append("(${ref.issue})")
        }
        val cityPrefix = if (ref.publisherCity.isNotBlank()) "${ref.publisherCity}: " else ""
        val pagesPart = if (ref.pages.isNotBlank()) ", hlm. ${ref.pages}" else ""
        val doiPart = if (ref.doi.isNotBlank()) " https://doi.org/${ref.doi}" else ""

        return when (style) {
            CitationStyle.APA7 -> "$authors. ($year). $title. $cityPrefix$journal${if (volIssue.isNotBlank()) ", $volIssue" else ""}$pagesPart.$doiPart"
            CitationStyle.IEEE -> "[$index] $authors, \"$title,\" $journal${if (volIssue.isNotBlank()) ", vol. $volIssue" else ""}$pagesPart, $year.$doiPart"
            CitationStyle.CHICAGO -> "$authors. $year. \"$title.\" $cityPrefix$journal${if (volIssue.isNotBlank()) " $volIssue" else ""}$pagesPart.$doiPart"
            CitationStyle.HARVARD -> "$authors ($year) '$title', $cityPrefix$journal${if (volIssue.isNotBlank()) ", $volIssue" else ""}$pagesPart.$doiPart"
        }.trim()
    }
}
