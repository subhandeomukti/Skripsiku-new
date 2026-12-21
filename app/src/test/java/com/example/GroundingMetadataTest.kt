package com.example

import com.example.data.model.AiChatGroundingPayload
import com.example.data.model.AiChatMessage
import com.example.data.model.AiChatSource
import com.example.data.model.AiGroundingSupport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GroundingMetadataTest {

    @Test
    fun groundingPayloadEncodesAndDecodesRoundTrip() {
        val original = AiChatGroundingPayload(
            sources = listOf(
                AiChatSource(
                    title = "Berita Pendidikan Terbaru",
                    url = "https://www.kompas.com/edu/read/2026/01/01",
                    snippet = "Ringkasan berita pendidikan.",
                    domain = "kompas.com"
                ),
                AiChatSource(
                    title = "Google Scholar Article",
                    url = "https://scholar.google.com/scholar?q=skripsi",
                    domain = ""
                )
            ),
            webSearchQueries = listOf("kebijakan pendidikan tinggi 2026", "aturan skripsi kemdiktisaintek"),
            supports = listOf(
                AiGroundingSupport(
                    text = "Aturan terbaru mulai berlaku pada 2026",
                    sourceIndices = listOf(0, 1)
                )
            ),
            fallbackNotice = "",
            isGrounded = true
        )

        val encoded = original.encode()
        assertTrue(encoded.isNotBlank())
        assertTrue(encoded.length <= 8900)

        val decoded = AiChatGroundingPayload.decode(encoded)
        assertTrue(decoded.isGrounded)
        assertEquals(2, decoded.sources.size)
        assertEquals("kompas.com", decoded.sources[0].resolvedDomain())
        assertEquals("scholar.google.com", decoded.sources[1].resolvedDomain())
        assertEquals(listOf("kebijakan pendidikan tinggi 2026", "aturan skripsi kemdiktisaintek"), decoded.webSearchQueries)
        assertEquals(1, decoded.supports.size)
        assertEquals(listOf(0, 1), decoded.supports[0].sourceIndices)

        val message = AiChatMessage(sourcesJson = encoded)
        assertEquals(2, message.parsedSources.size)
        assertTrue(message.parsedGrounding.isGrounded)
    }

    @Test
    fun groundingPayloadDecodesLegacyJsonArrayAndFallbackNotice() {
        val legacyArray = """
            [
              {"title":"Wikipedia ID","url":"https://id.wikipedia.org/wiki/Skripsi","snippet":"Pengertian skripsi"}
            ]
        """.trimIndent()
        val legacyDecoded = AiChatGroundingPayload.decode(legacyArray)
        assertEquals(1, legacyDecoded.sources.size)
        assertEquals("id.wikipedia.org", legacyDecoded.sources[0].resolvedDomain())
        assertTrue(legacyDecoded.sources[0].isClickableWebUrl())

        val noticePayload = AiChatGroundingPayload(
            fallbackNotice = "Pencarian web sedang tidak tersedia, menampilkan jawaban tanpa verifikasi web langsung.",
            isGrounded = false
        )
        val decodedNotice = AiChatGroundingPayload.decode(noticePayload.encode())
        assertFalse(decodedNotice.isGrounded)
        assertEquals(noticePayload.fallbackNotice, decodedNotice.fallbackNotice)
    }

    @Test
    fun resolvedDomainAndUrlSafetyHandleMalformedValues() {
        assertEquals(
            "kemdikbud.go.id",
            AiChatSource(url = "https://www.kemdikbud.go.id/berita").resolvedDomain()
        )
        assertEquals(
            "",
            AiChatSource(url = "not a valid :: uri").resolvedDomain()
        )
        assertFalse(AiChatSource(url = "javascript:alert(1)").isClickableWebUrl())
        assertFalse(AiChatSource(url = "").isClickableWebUrl())
        assertTrue(AiChatSource(url = "https://example.org/doc").isClickableWebUrl())
        assertTrue(AiChatSource(url = "http://example.org/doc").isClickableWebUrl())

        // Corrupt JSON must never crash
        val corrupt = AiChatGroundingPayload.decode("{broken json:::")
        assertTrue(corrupt.sources.isEmpty())
        assertTrue(corrupt.webSearchQueries.isEmpty())
    }

    @Test
    fun encodeDropsSupportsWhenPayloadExceedsFirestoreLimit() {
        val bigSources = (1..12).map { i ->
            AiChatSource(
                title = "Sumber $i " + "A".repeat(180),
                url = "https://example$i.com/" + "p".repeat(500),
                snippet = "S".repeat(290),
                domain = "example$i.com"
            )
        }
        val bigSupports = (1..16).map { i ->
            AiGroundingSupport(text = "Klaim ke-$i " + "K".repeat(200), sourceIndices = listOf(0, 1, 2, 3, 4))
        }
        val encoded = AiChatGroundingPayload(
            sources = bigSources,
            webSearchQueries = (1..6).map { "query panjang $it " + "q".repeat(120) },
            supports = bigSupports,
            isGrounded = true
        ).encode()

        assertTrue("Encoded JSON must fit Firestore limit, got ${encoded.length}", encoded.length <= 8900)
        val decoded = AiChatGroundingPayload.decode(encoded)
        assertTrue("Should not crash decoding trimmed payload", decoded.sources.isNotEmpty() || encoded.length == 8900)
    }
}
