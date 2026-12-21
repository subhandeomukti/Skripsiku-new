package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class AcademicSourceFilter(val label: String) {
    ALL("Semua"),
    OPENALEX("OpenAlex"),
    SEMANTIC_SCHOLAR("Semantic Scholar"),
    CROSSREF("Crossref"),
    SINTA("SINTA/ID")
}

data class AcademicSearchResult(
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
    val abstractSnippet: String,
    val quotePageNote: String,
    val citationCount: Int = 0,
    val openAccessPdfUrl: String = "",
    val fullAbstract: String = ""
)

class AcademicSearchRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun search(query: String, filter: AcademicSourceFilter): List<AcademicSearchResult> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return@withContext emptyList()
            val encoded = URLEncoder.encode(trimmed, "UTF-8")

            val results = coroutineScope {
                val jobs = buildList {
                    if (filter == AcademicSourceFilter.ALL || filter == AcademicSourceFilter.OPENALEX || filter == AcademicSourceFilter.SINTA) {
                        add(async { fetchOpenAlex(encoded, onlyIndonesian = filter == AcademicSourceFilter.SINTA) })
                    }
                    if (filter == AcademicSourceFilter.ALL || filter == AcademicSourceFilter.SEMANTIC_SCHOLAR) {
                        add(async { fetchSemanticScholar(encoded) })
                    }
                    if (filter == AcademicSourceFilter.ALL || filter == AcademicSourceFilter.CROSSREF) {
                        add(async { fetchCrossref(encoded) })
                    }
                }
                jobs.awaitAll().flatten()
            }

            // Merge duplicates preferring the richest record (full abstract, verified DOI, higher citations, OA PDF)
            results
                .groupBy { it.doi.trim().lowercase().ifBlank { normalizeTitleKey(it.title) } }
                .values
                .map { group -> mergeDuplicates(group) }
                .sortedByDescending { item ->
                    (if (item.doiVerified) 40 else 0) +
                        (if (item.fullAbstract.length >= 120) 35 else if (item.hasUsableSnippet()) 15 else 0) +
                        (if (item.openAccessPdfUrl.isNotBlank()) 10 else 0) +
                        (if ((item.year.toIntOrNull() ?: 0) >= 2020) 10 else 0) +
                        minOf(item.citationCount / 5, 25)
                }
                .take(24)
        }

    private fun AcademicSearchResult.hasUsableSnippet(): Boolean =
        abstractSnippet.isNotBlank() && !abstractSnippet.startsWith("Kutipan langsung belum tersedia")

    private fun normalizeTitleKey(title: String): String =
        title.lowercase().replace(Regex("[^a-z0-9]"), "").take(80)

    private fun mergeDuplicates(group: List<AcademicSearchResult>): AcademicSearchResult {
        if (group.size == 1) return group.first()
        val best = group.maxByOrNull {
            (if (it.doiVerified) 5 else 0) +
                (if (it.fullAbstract.length >= 120) 4 else 0) +
                (if (it.pages.isNotBlank()) 2 else 0) +
                (if (it.journalName.isNotBlank()) 1 else 0)
        } ?: group.first()
        val richestAbstract = group.maxByOrNull { it.fullAbstract.length }?.fullAbstract.orEmpty()
        val richestSnippet = group.firstOrNull { it.hasUsableSnippet() }?.abstractSnippet ?: best.abstractSnippet
        val bestDoi = group.firstOrNull { it.doiVerified }?.doi ?: best.doi
        val bestOaUrl = group.firstOrNull { it.openAccessPdfUrl.isNotBlank() }?.openAccessPdfUrl.orEmpty()
        val maxCitations = group.maxOf { it.citationCount }
        return best.copy(
            doi = bestDoi,
            doiVerified = bestDoi.startsWith("10."),
            fullAbstract = richestAbstract.ifBlank { best.fullAbstract },
            abstractSnippet = richestSnippet,
            citationCount = maxCitations,
            openAccessPdfUrl = bestOaUrl,
            journalName = best.journalName.ifBlank { group.firstOrNull { it.journalName.isNotBlank() }?.journalName.orEmpty() },
            publisherCity = best.publisherCity.ifBlank { group.firstOrNull { it.publisherCity.isNotBlank() }?.publisherCity.orEmpty() },
            pages = best.pages.ifBlank { group.firstOrNull { it.pages.isNotBlank() }?.pages.orEmpty() },
            volume = best.volume.ifBlank { group.firstOrNull { it.volume.isNotBlank() }?.volume.orEmpty() },
            issue = best.issue.ifBlank { group.firstOrNull { it.issue.isNotBlank() }?.issue.orEmpty() }
        )
    }

    private fun fetchOpenAlex(encodedQuery: String, onlyIndonesian: Boolean): List<AcademicSearchResult> {
        val url = buildString {
            append("https://api.openalex.org/works?search=$encodedQuery&per-page=12")
            if (onlyIndonesian) append("&filter=primary_location.source.country_code:ID")
        }
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKu-Android/1.1 (mailto:support@skripsiku.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
                val out = mutableListOf<AcademicSearchResult>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    val year = obj.optInt("publication_year", 0).takeIf { it > 0 }?.toString().orEmpty()
                    val rawDoi = obj.optString("doi").trim().removePrefix("https://doi.org/").removePrefix("http://doi.org/")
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
                    val volume = biblio?.optString("volume").orEmpty().trim()
                    val issue = biblio?.optString("issue").orEmpty().trim()
                    val primaryLoc = obj.optJSONObject("primary_location")
                    val journal = primaryLoc
                        ?.optJSONObject("source")
                        ?.optString("display_name")
                        .orEmpty().trim()
                    val oaPdf = obj.optJSONObject("best_oa_location")?.optString("pdf_url").orEmpty()
                        .ifBlank { primaryLoc?.optString("pdf_url").orEmpty() }
                        .ifBlank { obj.optJSONObject("open_access")?.optString("oa_url").orEmpty() }
                        .takeIf { it.startsWith("http") }
                        .orEmpty()
                    val fullAbstract = reconstructAbstract(obj.optJSONObject("abstract_inverted_index"))
                    val directQuote = extractDirectQuote(fullAbstract)
                    val quoteNote = if (pages.isNotBlank()) {
                        "Halaman sumber: $pages"
                    } else {
                        "Halaman belum tersedia pada metadata sumber"
                    }

                    out += AcademicSearchResult(
                        title = title,
                        authors = authorNames.joinToString(", ").ifBlank { "Anonim" },
                        year = year,
                        journalName = journal,
                        publisherCity = "", // OpenAlex does not expose reliable publisher city; never fabricate
                        volume = volume,
                        issue = issue,
                        pages = pages,
                        doi = rawDoi,
                        doiVerified = rawDoi.startsWith("10."),
                        sourceDb = if (onlyIndonesian) "SINTA/Garuda (ID)" else "OpenAlex",
                        abstractSnippet = directQuote.ifBlank { "Kutipan langsung belum tersedia pada metadata sumber." },
                        quotePageNote = quoteNote,
                        citationCount = citedByCount,
                        openAccessPdfUrl = oaPdf,
                        fullAbstract = fullAbstract
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchSemanticScholar(encodedQuery: String): List<AcademicSearchResult> {
        val url = "https://api.semanticscholar.org/graph/v1/paper/search?query=$encodedQuery&limit=10" +
            "&fields=title,authors,year,venue,journal,abstract,citationCount,externalIds,openAccessPdf,url"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKu-Android/1.1 (academic-research)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val arr = JSONObject(resp.body?.string().orEmpty())
                    .optJSONArray("data") ?: return@runCatching emptyList()
                val out = mutableListOf<AcademicSearchResult>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    val year = obj.optInt("year", 0).takeIf { it > 0 }?.toString().orEmpty()
                    val venue = obj.optString("venue").trim()
                    val citationCount = obj.optInt("citationCount", 0).coerceAtLeast(0)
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
                    val pages = journalObj?.optString("pages").orEmpty().trim()
                        .takeIf { it.isNotBlank() && it != "null" }
                        .orEmpty()
                    val volume = journalObj?.optString("volume").orEmpty().trim()
                        .takeIf { it.isNotBlank() && it != "null" }
                        .orEmpty()
                    val journalName = venue.ifBlank {
                        journalObj?.optString("name").orEmpty().trim()
                            .takeIf { it != "null" }.orEmpty()
                    }
                    val quoteNote = if (pages.isNotBlank()) {
                        "Halaman sumber: $pages"
                    } else {
                        "Halaman belum tersedia pada metadata sumber"
                    }
                    val fullAbstract = obj.optString("abstract").replace(Regex("\\s+"), " ").trim().take(1500)
                    val directQuote = extractDirectQuote(fullAbstract)
                    out += AcademicSearchResult(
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
                        sourceDb = "Semantic Scholar",
                        abstractSnippet = directQuote.ifBlank { "Kutipan langsung belum tersedia pada metadata sumber." },
                        quotePageNote = quoteNote,
                        citationCount = citationCount,
                        openAccessPdfUrl = oaPdf,
                        fullAbstract = fullAbstract
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun extractDirectQuote(rawAbstract: String): String {
        val clean = rawAbstract.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) return ""
        val sentences = clean.split(Regex("(?<=[.!?])\\s+")).filter { it.length >= 25 }
        // Prefer result/conclusion sentence if present, otherwise first substantive sentence
        val findingSentence = sentences.firstOrNull {
            val l = it.lowercase()
            l.contains("result") || l.contains("finding") || l.contains("show") ||
                l.contains("conclud") || l.contains("hasil") || l.contains("menunjukkan") ||
                l.contains("temuan") || l.contains("signifikan") || l.contains("disimpulkan")
        }
        val chosen = findingSentence ?: sentences.firstOrNull() ?: clean
        return chosen.take(360).trim()
    }

    private fun fetchCrossref(encodedQuery: String): List<AcademicSearchResult> {
        val url = "https://api.crossref.org/works?query=$encodedQuery&rows=8"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKu-Android/1.1 (mailto:support@skripsiku.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val items = JSONObject(resp.body?.string().orEmpty())
                    .optJSONObject("message")
                    ?.optJSONArray("items") ?: return@runCatching emptyList()
                val out = mutableListOf<AcademicSearchResult>()
                for (i in 0 until items.length()) {
                    val obj = items.optJSONObject(i) ?: continue
                    val title = obj.optJSONArray("title")?.optString(0)?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val doi = obj.optString("DOI").trim()
                    val citedByCount = obj.optInt("is-referenced-by-count", 0).coerceAtLeast(0)
                    val authorArr = obj.optJSONArray("author")
                    val authors = mutableListOf<String>()
                    if (authorArr != null) {
                        for (j in 0 until minOf(authorArr.length(), 4)) {
                            val a = authorArr.optJSONObject(j) ?: continue
                            val given = a.optString("given").trim()
                            val family = a.optString("family").trim()
                            val full = "$given $family".trim()
                            if (full.isNotBlank()) authors += full
                        }
                    }
                    val year = obj.optJSONObject("issued")
                        ?.optJSONArray("date-parts")
                        ?.optJSONArray(0)
                        ?.optInt(0, 0)
                        ?.takeIf { it > 0 }?.toString().orEmpty()
                    val journal = obj.optJSONArray("container-title")?.optString(0)?.trim().orEmpty()
                    val city = obj.optString("publisher-location").trim()
                    val pages = obj.optString("page").trim()
                    val volume = obj.optString("volume").trim()
                    val issue = obj.optString("issue").trim()
                    val rawAbs = obj.optString("abstract")
                        .replace(Regex("<[^>]*>"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .take(1500)
                    val directQuote = extractDirectQuote(rawAbs)
                    val linksArr = obj.optJSONArray("link")
                    var oaPdf = ""
                    if (linksArr != null) {
                        for (k in 0 until linksArr.length()) {
                            val lk = linksArr.optJSONObject(k) ?: continue
                            val cType = lk.optString("content-type").lowercase()
                            val lkUrl = lk.optString("URL").trim()
                            if (cType.contains("pdf") && lkUrl.startsWith("http")) {
                                oaPdf = lkUrl
                                break
                            }
                        }
                    }
                    val quoteNote = if (pages.isNotBlank()) {
                        "Halaman sumber: $pages"
                    } else {
                        "Halaman belum tersedia pada metadata sumber"
                    }

                    out += AcademicSearchResult(
                        title = title,
                        authors = authors.joinToString(", ").ifBlank { "Anonim" },
                        year = year,
                        journalName = journal,
                        publisherCity = city,
                        volume = volume,
                        issue = issue,
                        pages = pages,
                        doi = doi,
                        doiVerified = doi.startsWith("10."),
                        sourceDb = "Crossref",
                        abstractSnippet = directQuote.ifBlank { "Kutipan langsung belum tersedia pada metadata sumber." },
                        quotePageNote = quoteNote,
                        citationCount = citedByCount,
                        openAccessPdfUrl = oaPdf,
                        fullAbstract = rawAbs
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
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
