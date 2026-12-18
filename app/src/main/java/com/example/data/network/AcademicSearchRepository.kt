package com.example.data.network

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class AcademicSourceFilter(val label: String) {
    ALL("Semua Sumber"),
    SINTA_GARUDA("SINTA / Garuda (ID)"),
    OPENALEX("OpenAlex"),
    CROSSREF("Crossref")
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
    val abstractText: String,
    val directQuote: String,
    val quotePageNote: String
)

class AcademicSearchRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    suspend fun searchPapers(
        query: String,
        filter: AcademicSourceFilter = AcademicSourceFilter.ALL
    ): Result<List<AcademicSearchResult>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext Result.success(emptyList())

        try {
            val combined = coroutineScope {
                val oaDeferred = async {
                    if (filter == AcademicSourceFilter.ALL || filter == AcademicSourceFilter.OPENALEX || filter == AcademicSourceFilter.SINTA_GARUDA) {
                        queryOpenAlex(cleanQuery, indonesianOnly = (filter == AcademicSourceFilter.SINTA_GARUDA))
                    } else emptyList()
                }
                val crDeferred = async {
                    if (filter == AcademicSourceFilter.ALL || filter == AcademicSourceFilter.CROSSREF || filter == AcademicSourceFilter.SINTA_GARUDA) {
                        queryCrossref(
                            if (filter == AcademicSourceFilter.SINTA_GARUDA) "$cleanQuery Indonesia jurnal" else cleanQuery
                        )
                    } else emptyList()
                }
                oaDeferred.await() + crDeferred.await()
            }

            val deduplicated = combined
                .distinctBy { it.doi.lowercase().ifBlank { it.title.lowercase() } }
                .take(20)

            Result.success(deduplicated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AcademicSearch", "Search failed", e)
            Result.failure(e)
        }
    }

    suspend fun verifyDoiActive(rawDoi: String): Boolean = withContext(Dispatchers.IO) {
        val cleanDoi = rawDoi.removePrefix("https://doi.org/")
            .removePrefix("http://doi.org/")
            .removePrefix("doi:")
            .trim()
        if (cleanDoi.isBlank() || !cleanDoi.startsWith("10.")) return@withContext false

        return@withContext try {
            val url = "https://api.crossref.org/works/${URLEncoder.encode(cleanDoi, "UTF-8")}"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKuApp/1.0 (mailto:support@skripsiku.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                resp.isSuccessful
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun queryOpenAlex(query: String, indonesianOnly: Boolean): List<AcademicSearchResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val filterParam = if (indonesianOnly) {
                "&filter=primary_location.source.country_code:ID,has_doi:true"
            } else {
                "&filter=has_doi:true"
            }
            val url = "https://api.openalex.org/works?search=$encoded$filterParam&per-page=10"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKuApp/1.0 (mailto:support@skripsiku.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                val root = JSONObject(body)
                val results = root.optJSONArray("results") ?: return emptyList()
                val out = mutableListOf<AcademicSearchResult>()

                for (i in 0 until results.length()) {
                    val item = results.optJSONObject(i) ?: continue
                    val title = item.optString("title", "").trim()
                    if (title.isBlank()) continue

                    val rawDoi = item.optString("doi", "")
                        .removePrefix("https://doi.org/")
                        .removePrefix("http://doi.org/")
                        .trim()
                    if (rawDoi.isBlank()) continue

                    val year = item.optInt("publication_year", 0).let { if (it > 0) it.toString() else "" }
                    val authorships = item.optJSONArray("authorships")
                    val authorsList = mutableListOf<String>()
                    if (authorships != null) {
                        for (a in 0 until authorships.length().coerceAtMost(5)) {
                            val name = authorships.optJSONObject(a)
                                ?.optJSONObject("author")
                                ?.optString("display_name", "")
                                ?.trim()
                            if (!name.isNullOrBlank()) authorsList.add(name)
                        }
                    }
                    val authors = if (authorsList.isEmpty()) "Penulis Tidak Tercantum" else authorsList.joinToString("; ")

                    val primarySource = item.optJSONObject("primary_location")?.optJSONObject("source")
                    val journalName = primarySource?.optString("display_name", "")?.trim().orEmpty()
                    val countryCode = primarySource?.optString("country_code", "")?.uppercase().orEmpty()

                    val biblio = item.optJSONObject("biblio")
                    val volume = biblio?.optString("volume", "")?.takeIf { it != "null" }.orEmpty()
                    val issue = biblio?.optString("issue", "")?.takeIf { it != "null" }.orEmpty()
                    val firstPage = biblio?.optString("first_page", "")?.takeIf { it != "null" }.orEmpty()
                    val lastPage = biblio?.optString("last_page", "")?.takeIf { it != "null" }.orEmpty()
                    val pages = when {
                        firstPage.isNotBlank() && lastPage.isNotBlank() && firstPage != lastPage -> "$firstPage-$lastPage"
                        firstPage.isNotBlank() -> firstPage
                        else -> ""
                    }

                    val abstractText = reconstructOpenAlexAbstract(item.optJSONObject("abstract_inverted_index"))
                    val quote = extractBestQuoteSentence(abstractText, query)
                    val pageNote = if (pages.isNotBlank()) {
                        "Rentang halaman artikel sumber: $pages (nomor halaman kutipan spesifik ikuti PDF asli)"
                    } else {
                        "Halaman belum tersedia pada metadata sumber"
                    }

                    out.add(
                        AcademicSearchResult(
                            title = title,
                            authors = authors,
                            year = year,
                            journalName = journalName.ifBlank { "Jurnal Ilmiah" },
                            publisherCity = if (countryCode == "ID") "Indonesia (kota tidak tercantum)" else "",
                            volume = volume,
                            issue = issue,
                            pages = pages.ifBlank { "Belum tersedia pada metadata sumber" },
                            doi = rawDoi,
                            doiVerified = true,
                            sourceDb = if (indonesianOnly || countryCode == "ID") "SINTA/Garuda" else "OpenAlex",
                            abstractText = abstractText,
                            directQuote = quote,
                            quotePageNote = pageNote
                        )
                    )
                }
                out
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AcademicSearch", "OpenAlex query error: ${e.message}")
            emptyList()
        }
    }

    private fun queryCrossref(query: String): List<AcademicSearchResult> {
        return try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = "https://api.crossref.org/works?query=$encoded&filter=type:journal-article&rows=10"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "SkripsiKuApp/1.0 (mailto:support@skripsiku.app)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                val items = JSONObject(body)
                    .optJSONObject("message")
                    ?.optJSONArray("items") ?: return emptyList()

                val out = mutableListOf<AcademicSearchResult>()
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val title = item.optJSONArray("title")?.optString(0)?.trim().orEmpty()
                    val doi = item.optString("DOI", "").trim()
                    if (title.isBlank() || doi.isBlank()) continue

                    val authorsArr = item.optJSONArray("author")
                    val authorsList = mutableListOf<String>()
                    if (authorsArr != null) {
                        for (a in 0 until authorsArr.length().coerceAtMost(5)) {
                            val au = authorsArr.optJSONObject(a) ?: continue
                            val family = au.optString("family", "").trim()
                            val given = au.optString("given", "").trim()
                            val formatted = listOf(family, given).filter { it.isNotBlank() }.joinToString(", ")
                            if (formatted.isNotBlank()) authorsList.add(formatted)
                        }
                    }
                    val authors = if (authorsList.isEmpty()) "Penulis Tidak Tercantum" else authorsList.joinToString("; ")

                    val year = extractCrossrefYear(item)
                    val journalName = item.optJSONArray("container-title")?.optString(0)?.trim().orEmpty()
                    val publisherCity = item.optString("publisher-location", "").trim()
                    val volume = item.optString("volume", "").trim()
                    val issue = item.optString("issue", "").trim()
                    val rawPages = item.optString("page", "").trim()
                    val cleanAbstract = item.optString("abstract", "")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()

                    val quote = extractBestQuoteSentence(cleanAbstract, query)
                    val pageNote = if (rawPages.isNotBlank()) {
                        "Rentang halaman artikel sumber: $rawPages"
                    } else {
                        "Halaman belum tersedia pada metadata sumber"
                    }

                    out.add(
                        AcademicSearchResult(
                            title = title,
                            authors = authors,
                            year = year,
                            journalName = journalName.ifBlank { item.optString("publisher", "Crossref") },
                            publisherCity = publisherCity,
                            volume = volume,
                            issue = issue,
                            pages = rawPages.ifBlank { "Belum tersedia pada metadata sumber" },
                            doi = doi,
                            doiVerified = true,
                            sourceDb = "Crossref",
                            abstractText = cleanAbstract,
                            directQuote = quote,
                            quotePageNote = pageNote
                        )
                    )
                }
                out
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AcademicSearch", "Crossref query error: ${e.message}")
            emptyList()
        }
    }

    private fun extractCrossrefYear(item: JSONObject): String {
        val dateKeys = listOf("published-print", "published-online", "issued", "created")
        for (key in dateKeys) {
            val parts = item.optJSONObject(key)?.optJSONArray("date-parts")?.optJSONArray(0)
            val year = parts?.optInt(0, 0) ?: 0
            if (year > 1900) return year.toString()
        }
        return ""
    }

    private fun reconstructOpenAlexAbstract(inv: JSONObject?): String {
        if (inv == null) return ""
        val wordPositions = mutableListOf<Pair<Int, String>>()
        val keys = inv.keys()
        while (keys.hasNext()) {
            val word = keys.next()
            val arr = inv.optJSONArray(word) ?: continue
            for (i in 0 until arr.length()) {
                wordPositions.add(arr.optInt(i) to word)
            }
        }
        if (wordPositions.isEmpty()) return ""
        return wordPositions.sortedBy { it.first }.joinToString(" ") { it.second }
    }

    private fun extractBestQuoteSentence(abstractText: String, query: String): String {
        if (abstractText.isBlank()) return ""
        val sentences = abstractText.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 30 }
        if (sentences.isEmpty()) return abstractText.take(280)
        val keywords = query.lowercase().split(Regex("\\s+")).filter { it.length > 3 }
        val scored = sentences.maxByOrNull { sentence ->
            val low = sentence.lowercase()
            keywords.count { kw -> kw in low }
        }
        return (scored ?: sentences.first()).take(360)
    }
}
