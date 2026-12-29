package com.aistudio.skripsiku.admin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class AdminSourceFilter(val label: String) {
    ALL("Semua"),
    SINTA("SINTA/ID"),
    OPENALEX("OpenAlex"),
    SEMANTIC_SCHOLAR("Semantic Scholar"),
    CROSSREF("Crossref")
}

data class AdminAcademicRef(
    val id: String,
    val title: String,
    val authors: String,
    val year: String,
    val journalName: String,
    val publisherCity: String,
    val volume: String,
    val issue: String,
    val pages: String,
    val doi: String,
    val doiVerified: Boolean,
    val sourceDb: String,
    val directQuote: String,
    val quotePageNote: String,
    val citationCount: Int = 0,
    val openAccessPdfUrl: String = "",
    val fullAbstract: String = ""
) {
    val bestUrl: String
        get() = when {
            openAccessPdfUrl.startsWith("http") -> openAccessPdfUrl
            doi.startsWith("10.") -> "https://doi.org/$doi"
            doi.startsWith("http") -> doi
            else -> ""
        }
}

object AdminCitationFormatter {
    private val orgKeywords = listOf(
        "undang-undang", "peraturan", "permendikbud", "kementerian", "departemen",
        "badan", "lembaga", "institut", "universitas", "organisasi", "world health",
        "united nations", "unesco", "unicef", "who", "bps", "kemendikbud", "kemenag",
        "mahkamah", "komisi", "pemerintah", "republik indonesia", "anonim"
    )

    private fun splitAuthors(raw: String): List<String> =
        raw.split(Regex("\\s*(?:,|;|\\s+&\\s+|\\s+dan\\s+|\\s+and\\s+)\\s*", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotBlank() }

    private fun isOrg(name: String): Boolean {
        val lower = name.lowercase()
        return orgKeywords.any { lower.contains(it) }
    }

    private fun extractSurname(author: String): String {
        val clean = author.trim()
        if (clean.isBlank()) return "Anonim"
        if (isOrg(clean)) return clean
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        return words.lastOrNull() ?: "Anonim"
    }

    private fun toInitials(given: String): String =
        given.replace(".", ". ")
            .split(Regex("\\s+"))
            .mapNotNull { tk -> tk.firstOrNull { it.isLetter() }?.let { "${it.uppercaseChar()}." } }
            .joinToString(" ")

    private fun formatSingleApa(author: String): String {
        val clean = author.trim()
        if (clean.isBlank()) return "Anonim."
        if (isOrg(clean)) return clean.trimEnd('.') + "."
        val words = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size == 1) return "${words[0]}."
        val surname = words.last()
        val initials = toInitials(words.dropLast(1).joinToString(" "))
        return if (initials.isNotBlank()) "$surname, $initials" else "$surname."
    }

    fun formatInTextApa7(ref: AdminAcademicRef): String {
        val authors = splitAuthors(ref.authors)
        val first = extractSurname(authors.firstOrNull().orEmpty())
        val year = ref.year.ifBlank { "t.t." }
        val pages = ref.pages.trim().takeIf { Regex("""^\d+(?:\s*[-–]\s*\d+)?$""").matches(it) }
        val pageSuffix = if (!pages.isNullOrBlank()) ", hlm. ${pages.replace("–", "-")}" else ""
        return when {
            authors.size >= 3 -> "($first dkk., $year$pageSuffix)"
            authors.size == 2 -> "($first & ${extractSurname(authors[1])}, $year$pageSuffix)"
            else -> "($first, $year$pageSuffix)"
        }
    }

    fun formatBibliographyApa7(ref: AdminAcademicRef, markdownItalics: Boolean = false): String {
        val authorsList = splitAuthors(ref.authors).ifEmpty { listOf("Anonim") }
        val formattedAuthors = authorsList.map(::formatSingleApa).let { list ->
            when {
                list.size == 1 -> list[0]
                list.size <= 20 -> list.dropLast(1).joinToString(", ") + ", & " + list.last()
                else -> list.take(19).joinToString(", ") + ", ... " + list.last()
            }
        }.trimEnd().let { if (it.endsWith(".")) it else "$it." }

        val year = ref.year.ifBlank { "t.t." }
        val title = ref.title.trim().trimEnd('.').ifBlank { "Tanpa Judul" }
        val journal = ref.journalName.trim().ifBlank { ref.sourceDb }
        val sourceAndVol = if (markdownItalics) {
            when {
                ref.volume.isNotBlank() && ref.issue.isNotBlank() -> "*$journal, ${ref.volume.trim()}*(${ref.issue.trim()})"
                ref.volume.isNotBlank() -> "*$journal, ${ref.volume.trim()}*"
                ref.issue.isNotBlank() -> "*$journal*, (${ref.issue.trim()})"
                else -> "*$journal*"
            }
        } else {
            val volIssue = buildString {
                if (ref.volume.isNotBlank()) {
                    append(", ${ref.volume.trim()}")
                    if (ref.issue.isNotBlank()) append("(${ref.issue.trim()})")
                } else if (ref.issue.isNotBlank()) {
                    append(", (${ref.issue.trim()})")
                }
            }
            "$journal$volIssue"
        }
        val pagesPart = if (ref.pages.isNotBlank()) ", ${ref.pages.trim()}" else ""
        val doiPart = ref.doi.trim().takeIf { it.startsWith("10.") }?.let { " https://doi.org/$it" }.orEmpty()
        return "$formattedAuthors ($year). $title. $sourceAndVol$pagesPart.$doiPart".trim()
    }
}

class AdminAcademicSearchRepository {

    suspend fun search(
        query: String,
        filter: AdminSourceFilter,
        indonesianQuery: String = ""
    ): List<AdminAcademicRef> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        val encodedMain = URLEncoder.encode(trimmed, "UTF-8")
        val encodedId = URLEncoder.encode(indonesianQuery.ifBlank { trimmed }, "UTF-8")

        val results = coroutineScope {
            val jobs = buildList {
                if (filter == AdminSourceFilter.ALL || filter == AdminSourceFilter.SINTA) {
                    add(async { fetchOpenAlex(encodedId, onlyIndonesian = true) })
                }
                if (filter == AdminSourceFilter.ALL || filter == AdminSourceFilter.OPENALEX) {
                    add(async { fetchOpenAlex(encodedMain, onlyIndonesian = false) })
                }
                if (filter == AdminSourceFilter.ALL || filter == AdminSourceFilter.SEMANTIC_SCHOLAR) {
                    add(async { fetchSemanticScholar(encodedMain) })
                }
                if (filter == AdminSourceFilter.ALL || filter == AdminSourceFilter.CROSSREF) {
                    add(async { fetchCrossref(encodedId) })
                }
            }
            jobs.awaitAll().flatten()
        }

        results
            .groupBy { it.doi.trim().lowercase().ifBlank { normalizeTitleKey(it.title) } }
            .values
            .map { group -> mergeDuplicates(group) }
            .sortedByDescending { item ->
                (if (item.sourceDb.startsWith("SINTA")) 12 else 0) +
                    (if (item.doiVerified) 40 else 0) +
                    (if (item.fullAbstract.length >= 120) 35 else if (item.hasUsableQuote()) 15 else 0) +
                    (if (item.openAccessPdfUrl.isNotBlank()) 10 else 0) +
                    (if ((item.year.toIntOrNull() ?: 0) >= 2020) 10 else 0) +
                    minOf(item.citationCount / 5, 25)
            }
            .take(20)
    }

    private fun AdminAcademicRef.hasUsableQuote(): Boolean =
        directQuote.isNotBlank() && !directQuote.startsWith("Kutipan langsung belum tersedia")

    private fun normalizeTitleKey(title: String): String =
        title.lowercase().replace(Regex("[^a-z0-9]"), "").take(80)

    private fun stableId(title: String, doi: String, source: String): String {
        val base = doi.ifBlank { normalizeTitleKey(title).ifBlank { source } }
        return base.hashCode().toUInt().toString(16) + "_" + source.take(3).lowercase()
    }

    private fun mergeDuplicates(group: List<AdminAcademicRef>): AdminAcademicRef {
        if (group.size == 1) return group.first()
        val best = group.maxByOrNull {
            (if (it.sourceDb.startsWith("SINTA")) 3 else 0) +
                (if (it.doiVerified) 5 else 0) +
                (if (it.fullAbstract.length >= 120) 4 else 0) +
                (if (it.pages.isNotBlank()) 2 else 0)
        } ?: group.first()
        val richestAbstract = group.maxByOrNull { it.fullAbstract.length }?.fullAbstract.orEmpty()
        val richestQuote = group.firstOrNull { it.hasUsableQuote() }?.directQuote ?: best.directQuote
        val bestDoi = group.firstOrNull { it.doiVerified }?.doi ?: best.doi
        val bestOaUrl = group.firstOrNull { it.openAccessPdfUrl.isNotBlank() }?.openAccessPdfUrl.orEmpty()
        val preferredSource = group.firstOrNull { it.sourceDb.startsWith("SINTA") }?.sourceDb ?: best.sourceDb
        return best.copy(
            sourceDb = preferredSource,
            doi = bestDoi,
            doiVerified = bestDoi.startsWith("10."),
            fullAbstract = richestAbstract.ifBlank { best.fullAbstract },
            directQuote = richestQuote,
            citationCount = group.maxOf { it.citationCount },
            openAccessPdfUrl = bestOaUrl,
            journalName = best.journalName.ifBlank { group.firstOrNull { it.journalName.isNotBlank() }?.journalName.orEmpty() },
            publisherCity = best.publisherCity.ifBlank { group.firstOrNull { it.publisherCity.isNotBlank() }?.publisherCity.orEmpty() },
            pages = best.pages.ifBlank { group.firstOrNull { it.pages.isNotBlank() }?.pages.orEmpty() },
            volume = best.volume.ifBlank { group.firstOrNull { it.volume.isNotBlank() }?.volume.orEmpty() },
            issue = best.issue.ifBlank { group.firstOrNull { it.issue.isNotBlank() }?.issue.orEmpty() }
        )
    }

    private fun httpGetJson(urlStr: String, userAgent: String): JSONObject? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 13_000
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (body.isBlank()) null else JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchOpenAlex(encodedQuery: String, onlyIndonesian: Boolean): List<AdminAcademicRef> {
        val url = buildString {
            append("https://api.openalex.org/works?search=$encodedQuery&per-page=10")
            if (onlyIndonesian) append("&filter=primary_location.source.country_code:ID")
        }
        val root = httpGetJson(url, "KALAM-Admin/1.1 (mailto:support@kalam.app)") ?: return emptyList()
        val arr = root.optJSONArray("results") ?: return emptyList()
        val out = mutableListOf<AdminAcademicRef>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isBlank()) continue
            val year = obj.optInt("publication_year", 0).takeIf { it > 0 }?.toString().orEmpty()
            val rawDoi = obj.optString("doi").trim()
                .removePrefix("https://doi.org/")
                .removePrefix("http://doi.org/")
            val citedByCount = obj.optInt("cited_by_count", 0).coerceAtLeast(0)
            val authorships = obj.optJSONArray("authorships")
            val authorNames = mutableListOf<String>()
            if (authorships != null) {
                for (j in 0 until minOf(authorships.length(), 4)) {
                    val name = authorships.optJSONObject(j)
                        ?.optJSONObject("author")
                        ?.optString("display_name")
                        ?.trim().orEmpty()
                    if (name.isNotBlank()) authorNames += name
                }
            }
            val biblio = obj.optJSONObject("biblio")
            val firstPage = biblio?.optString("first_page").orEmpty().trim()
            val lastPage = biblio?.optString("last_page").orEmpty().trim()
            val pages = when {
                firstPage.isNotBlank() && lastPage.isNotBlank() -> "$firstPage-$lastPage"
                firstPage.isNotBlank() -> firstPage
                else -> ""
            }
            val primaryLoc = obj.optJSONObject("primary_location")
            val journal = primaryLoc?.optJSONObject("source")?.optString("display_name").orEmpty().trim()
            val oaPdf = obj.optJSONObject("best_oa_location")?.optString("pdf_url").orEmpty()
                .ifBlank { primaryLoc?.optString("pdf_url").orEmpty() }
                .ifBlank { obj.optJSONObject("open_access")?.optString("oa_url").orEmpty() }
                .takeIf { it.startsWith("http") }
                .orEmpty()
            val fullAbstract = reconstructAbstract(obj.optJSONObject("abstract_inverted_index"))
            val directQuote = extractDirectQuote(fullAbstract)
            val sourceDb = if (onlyIndonesian) "SINTA/Garuda (ID)" else "OpenAlex"
            out += AdminAcademicRef(
                id = stableId(title, rawDoi, sourceDb),
                title = title,
                authors = authorNames.joinToString(", ").ifBlank { "Anonim" },
                year = year,
                journalName = journal,
                publisherCity = "",
                volume = biblio?.optString("volume").orEmpty().trim(),
                issue = biblio?.optString("issue").orEmpty().trim(),
                pages = pages,
                doi = rawDoi,
                doiVerified = rawDoi.startsWith("10."),
                sourceDb = sourceDb,
                directQuote = directQuote.ifBlank { "Kutipan langsung belum tersedia pada metadata sumber." },
                quotePageNote = if (pages.isNotBlank()) "Halaman sumber: $pages" else "Halaman belum tersedia pada metadata sumber",
                citationCount = citedByCount,
                openAccessPdfUrl = oaPdf,
                fullAbstract = fullAbstract
            )
        }
        return out
    }

    private fun fetchSemanticScholar(encodedQuery: String): List<AdminAcademicRef> {
        val url = "https://api.semanticscholar.org/graph/v1/paper/search?query=$encodedQuery&limit=8" +
            "&fields=title,authors,year,venue,journal,abstract,citationCount,externalIds,openAccessPdf,url"
        val root = httpGetJson(url, "KALAM-Admin/1.1 (academic-article)") ?: return emptyList()
        val arr = root.optJSONArray("data") ?: return emptyList()
        val out = mutableListOf<AdminAcademicRef>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title").trim()
            if (title.isBlank()) continue
            val year = obj.optInt("year", 0).takeIf { it > 0 }?.toString().orEmpty()
            val doi = obj.optJSONObject("externalIds")?.optString("DOI").orEmpty().trim()
            val oaPdf = obj.optJSONObject("openAccessPdf")?.optString("url").orEmpty()
                .takeIf { it.startsWith("http") }
                .orEmpty()
            val authorArr = obj.optJSONArray("authors")
            val authors = mutableListOf<String>()
            if (authorArr != null) {
                for (j in 0 until minOf(authorArr.length(), 4)) {
                    val name = authorArr.optJSONObject(j)?.optString("name").orEmpty().trim()
                    if (name.isNotBlank()) authors += name
                }
            }
            val journalObj = obj.optJSONObject("journal")
            val pages = journalObj?.optString("pages").orEmpty().trim().takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val volume = journalObj?.optString("volume").orEmpty().trim().takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val journalName = obj.optString("venue").trim().ifBlank {
                journalObj?.optString("name").orEmpty().trim().takeIf { it != "null" }.orEmpty()
            }
            val fullAbstract = obj.optString("abstract").replace(Regex("\\s+"), " ").trim().take(1500)
            val directQuote = extractDirectQuote(fullAbstract)
            val sourceDb = "Semantic Scholar"
            out += AdminAcademicRef(
                id = stableId(title, doi, sourceDb),
                title = title,
                authors = authors.joinToString(", ").ifBlank { "Anonim" },
                year = year,
                journalName = journalName,
                publisherCity = "",
                volume = volume,
                issue = "",
                pages = pages,
                doi = doi,
                doiVerified = doi.startsWith("10."),
                sourceDb = sourceDb,
                directQuote = directQuote.ifBlank { "Kutipan langsung belum tersedia pada metadata sumber." },
                quotePageNote = if (pages.isNotBlank()) "Halaman sumber: $pages" else "Halaman belum tersedia pada metadata sumber",
                citationCount = obj.optInt("citationCount", 0).coerceAtLeast(0),
                openAccessPdfUrl = oaPdf,
                fullAbstract = fullAbstract
            )
        }
        return out
    }

    private fun fetchCrossref(encodedQuery: String): List<AdminAcademicRef> {
        val url = "https://api.crossref.org/works?query=$encodedQuery&rows=8"
        val root = httpGetJson(url, "KALAM-Admin/1.1 (mailto:support@kalam.app)") ?: return emptyList()
        val items = root.optJSONObject("message")?.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<AdminAcademicRef>()
        for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val title = obj.optJSONArray("title")?.optString(0)?.trim().orEmpty()
            if (title.isBlank()) continue
            val doi = obj.optString("DOI").trim()
            val authorArr = obj.optJSONArray("author")
            val authors = mutableListOf<String>()
            if (authorArr != null) {
                for (j in 0 until minOf(authorArr.length(), 4)) {
                    val a = authorArr.optJSONObject(j) ?: continue
                    val full = "${a.optString("given").trim()} ${a.optString("family").trim()}".trim()
                    if (full.isNotBlank()) authors += full
                }
            }
            val year = obj.optJSONObject("issued")
                ?.optJSONArray("date-parts")
                ?.optJSONArray(0)
                ?.optInt(0, 0)
                ?.takeIf { it > 0 }?.toString().orEmpty()
            val journal = obj.optJSONArray("container-title")?.optString(0)?.trim().orEmpty()
            val pages = obj.optString("page").trim()
            val rawAbs = obj.optString("abstract")
                .replace(Regex("<[^>]*>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(1500)
            val directQuote = extractDirectQuote(rawAbs)
            var oaPdf = ""
            val linksArr = obj.optJSONArray("link")
            if (linksArr != null) {
                for (k in 0 until linksArr.length()) {
                    val lk = linksArr.optJSONObject(k) ?: continue
                    val lkUrl = lk.optString("URL").trim()
                    if (lk.optString("content-type").lowercase().contains("pdf") && lkUrl.startsWith("http")) {
                        oaPdf = lkUrl
                        break
                    }
                }
            }
            val sourceDb = "Crossref"
            out += AdminAcademicRef(
                id = stableId(title, doi, sourceDb),
                title = title,
                authors = authors.joinToString(", ").ifBlank { "Anonim" },
                year = year,
                journalName = journal,
                publisherCity = obj.optString("publisher-location").trim(),
                volume = obj.optString("volume").trim(),
                issue = obj.optString("issue").trim(),
                pages = pages,
                doi = doi,
                doiVerified = doi.startsWith("10."),
                sourceDb = sourceDb,
                directQuote = directQuote.ifBlank { "Kutipan langsung belum tersedia pada metadata sumber." },
                quotePageNote = if (pages.isNotBlank()) "Halaman sumber: $pages" else "Halaman belum tersedia pada metadata sumber",
                citationCount = obj.optInt("is-referenced-by-count", 0).coerceAtLeast(0),
                openAccessPdfUrl = oaPdf,
                fullAbstract = rawAbs
            )
        }
        return out
    }

    private fun extractDirectQuote(rawAbstract: String): String {
        val clean = rawAbstract.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) return ""
        val sentences = clean.split(Regex("(?<=[.!?])\\s+")).filter { it.length >= 25 }
        val finding = sentences.firstOrNull {
            val l = it.lowercase()
            l.contains("result") || l.contains("finding") || l.contains("show") ||
                l.contains("conclud") || l.contains("hasil") || l.contains("menunjukkan") ||
                l.contains("temuan") || l.contains("signifikan") || l.contains("disimpulkan")
        }
        return (finding ?: sentences.firstOrNull() ?: clean).take(360).trim()
    }

    private fun reconstructAbstract(inverted: JSONObject?): String {
        if (inverted == null) return ""
        val wordPositions = mutableListOf<Pair<Int, String>>()
        val keys = inverted.keys()
        while (keys.hasNext()) {
            val word = keys.next()
            val arr = inverted.optJSONArray(word) ?: continue
            for (i in 0 until arr.length()) {
                val pos = arr.optInt(i, -1)
                if (pos in 0..400) wordPositions += pos to word
            }
        }
        return wordPositions
            .sortedBy { it.first }
            .joinToString(" ") { it.second }
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(1500)
    }
}
