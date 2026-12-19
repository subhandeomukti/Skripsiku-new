package com.example.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class AcademicSourceFilter(val label: String) {
    ALL("Semua"),
    OPENALEX("OpenAlex"),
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
    val quotePageNote: String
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
            val results = mutableListOf<AcademicSearchResult>()

            if (filter == AcademicSourceFilter.ALL || filter == AcademicSourceFilter.OPENALEX || filter == AcademicSourceFilter.SINTA) {
                results += fetchOpenAlex(encoded, onlyIndonesian = filter == AcademicSourceFilter.SINTA)
            }
            if (filter == AcademicSourceFilter.ALL || filter == AcademicSourceFilter.CROSSREF) {
                results += fetchCrossref(encoded)
            }

            results.distinctBy { it.doi.ifBlank { it.title.lowercase() } }.take(20)
        }

    private fun fetchOpenAlex(encodedQuery: String, onlyIndonesian: Boolean): List<AcademicSearchResult> {
        val url = buildString {
            append("https://api.openalex.org/works?search=$encodedQuery&per-page=10")
            if (onlyIndonesian) append("&filter=primary_location.source.country_code:ID")
        }
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKu-Android/1.0 (academic-research)")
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
                    val journal = obj.optJSONObject("primary_location")
                        ?.optJSONObject("source")
                        ?.optString("display_name")
                        .orEmpty().trim()
                    val snippet = reconstructAbstract(obj.optJSONObject("abstract_inverted_index"))
                    val directQuote = extractDirectQuote(snippet)
                    val city = obj.optJSONObject("primary_location")
                        ?.optJSONObject("source")
                        ?.optString("host_organization_lineage_names")
                        .orEmpty()
                        .let { "" } // OpenAlex does not expose reliable publisher city; never fabricate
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
                        publisherCity = city,
                        volume = volume,
                        issue = issue,
                        pages = pages,
                        doi = rawDoi,
                        doiVerified = rawDoi.startsWith("10."),
                        sourceDb = if (onlyIndonesian) "SINTA/Garuda (ID)" else "OpenAlex",
                        abstractSnippet = directQuote.ifBlank { "Kutipan langsung belum tersedia pada metadata sumber." },
                        quotePageNote = quoteNote
                    )
                }
                out
            }
        }.getOrDefault(emptyList())
    }

    private fun extractDirectQuote(rawAbstract: String): String {
        val clean = rawAbstract.replace(Regex("\\s+"), " ").trim()
        if (clean.isBlank()) return ""
        val firstSentence = clean.split(Regex("(?<=[.!?])\\s+"))
            .firstOrNull { it.length >= 40 }
            ?: clean
        return firstSentence.take(280).trim()
    }

    private fun fetchCrossref(encodedQuery: String): List<AcademicSearchResult> {
        val url = "https://api.crossref.org/works?query=$encodedQuery&rows=8"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKu-Android/1.0 (mailto:support@skripsiku.app)")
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
                    val rawAbs = obj.optString("abstract").replace(Regex("<[^>]*>"), "").trim().take(360)
                    val directQuote = extractDirectQuote(rawAbs)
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
                        quotePageNote = quoteNote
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
                if (pos in 0..80) wordPositions += pos to word
            }
        }
        return wordPositions.sortedBy { it.first }.joinToString(" ") { it.second }.take(360)
    }
}
