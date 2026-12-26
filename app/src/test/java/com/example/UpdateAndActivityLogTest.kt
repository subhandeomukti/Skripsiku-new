package com.example

import com.example.data.firebase.ActivityTimeFormatter
import com.example.data.firebase.CloudAppUpdateConfig
import com.example.data.update.AppUpdateManager
import com.example.data.update.RemoteAppVersion
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateAndActivityLogTest {

    @Test
    fun formatDuration_handlesSecondsMinutesHoursAndDays() {
        assertEquals("0 dtk", ActivityTimeFormatter.formatDuration(0L))
        assertEquals("45 dtk", ActivityTimeFormatter.formatDuration(45L))
        assertEquals("1 mnt", ActivityTimeFormatter.formatDuration(60L))
        assertEquals("2 mnt 15 dtk", ActivityTimeFormatter.formatDuration(135L))
        assertEquals("1 jam", ActivityTimeFormatter.formatDuration(3600L))
        assertEquals("2 jam 5 mnt", ActivityTimeFormatter.formatDuration(7500L))
        assertEquals("1 hr 2 jam", ActivityTimeFormatter.formatDuration(26L * 3600L))
        assertEquals("2 hr", ActivityTimeFormatter.formatDuration(48L * 3600L))
    }

    @Test
    fun relativeStatus_andRecentlyActive_behaveCorrectly() {
        val now = 1_750_000_000_000L
        assertEquals("Belum tercatat", ActivityTimeFormatter.formatRelativeStatus(null, now))
        assertFalse(ActivityTimeFormatter.isRecentlyActive(null, now))

        val activeTs = Timestamp(Date(now - 30_000L))
        assertEquals("Aktif sekarang", ActivityTimeFormatter.formatRelativeStatus(activeTs, now))
        assertTrue(ActivityTimeFormatter.isRecentlyActive(activeTs, now))

        val tenMinAgo = Timestamp(Date(now - 600_000L))
        assertEquals("10 mnt lalu", ActivityTimeFormatter.formatRelativeStatus(tenMinAgo, now))
        assertFalse(ActivityTimeFormatter.isRecentlyActive(tenMinAgo, now))

        val threeHoursAgo = Timestamp(Date(now - 3L * 3600_000L))
        assertEquals("3 jam lalu", ActivityTimeFormatter.formatRelativeStatus(threeHoursAgo, now))

        val twoDaysAgo = Timestamp(Date(now - 2L * 86_400_000L))
        assertEquals("2 hr lalu", ActivityTimeFormatter.formatRelativeStatus(twoDaysAgo, now))
    }

    @Test
    fun isVersionNewer_comparesVersionCodeStrictlyToAvoidTagLoops() {
        assertTrue(RemoteAppVersion.isVersionNewer(20, "1.1.0", 19, "1.1.0"))
        assertFalse(RemoteAppVersion.isVersionNewer(18, "1.1.18", 19, "1.1.0"))
        // Same versionCode with different tag/name format (e.g. GitHub tag v1.1.108 vs versionName 1.1.0)
        // must NOT trigger a false infinite update loop.
        assertFalse(RemoteAppVersion.isVersionNewer(108, "1.1.108", 108, "1.1.0"))
        assertFalse(RemoteAppVersion.isVersionNewer(19, "1.0.20", 19, "1.0.19"))
        assertFalse(RemoteAppVersion.isVersionNewer(19, "1.0.19", 19, "1.0.19"))
        assertTrue(RemoteAppVersion.compareVersionNames("v1.0.12", "1.0.9") > 0)
    }

    @Test
    fun deriveGitHubReleasesApiUrl_supportsPagesAndRepoUrls() {
        assertEquals(
            "https://api.github.com/repos/subhandeomukti/Skripsiku-new/releases/latest",
            AppUpdateManager.deriveGitHubReleasesApiUrl("https://subhandeomukti.github.io/Skripsiku-new/version.json")
        )
        assertEquals(
            "https://api.github.com/repos/acme/my-app/releases/latest",
            AppUpdateManager.deriveGitHubReleasesApiUrl("https://github.com/acme/my-app/releases/latest")
        )
    }

    @Test
    fun parseGitHubReleaseJson_extractsApkAndVersionCode() {
        val sampleJson = """
            {
              "tag_name": "v1.0.42",
              "published_at": "2026-12-21T12:00:00Z",
              "body": "Perbaikan sinkronisasi update otomatis.",
              "assets": [
                {
                  "name": "checksums.txt",
                  "browser_download_url": "https://example.com/checksums.txt",
                  "size": 128
                },
                {
                  "name": "SkripsiKu-v1.0.apk",
                  "browser_download_url": "https://github.com/subhandeomukti/Skripsiku-new/releases/download/v1.0.42/SkripsiKu-v1.0.apk",
                  "size": 15420312
                }
              ]
            }
        """.trimIndent()

        val parsed = AppUpdateManager.parseGitHubReleaseJson(sampleJson)
        assertNotNull(parsed)
        assertEquals(42, parsed?.versionCode)
        assertEquals("1.0.42", parsed?.versionName)
        assertEquals(
            "https://github.com/subhandeomukti/Skripsiku-new/releases/download/v1.0.42/SkripsiKu-v1.0.apk",
            parsed?.apkUrl
        )
        assertEquals(15420312L, parsed?.sizeBytes)
        assertNull(AppUpdateManager.parseGitHubReleaseJson("{}"))
    }

    @Test
    fun pickBestRemoteVersion_prefersNewestAndVerifiedHashOnTie() {
        val stalePages = RemoteAppVersion(
            versionCode = 14,
            versionName = "1.0.14",
            apkUrl = "https://example.com/v14.apk",
            releaseUrl = "",
            sha256 = "aaaa",
            sizeBytes = 1000L,
            releaseNotes = "",
            publishedAt = "",
            adminEmails = setOf("subhandeomukti@gmail.com")
        )
        val freshReleaseNoHash = RemoteAppVersion(
            versionCode = 16,
            versionName = "1.0.16",
            apkUrl = "https://github.com/r/v16.apk",
            releaseUrl = "",
            sha256 = "",
            sizeBytes = 1000L,
            releaseNotes = "",
            publishedAt = "",
            adminEmails = emptySet()
        )
        val freshCloudWithHash = CloudAppUpdateConfig(
            latestVersionCode = 16,
            latestVersionName = "1.0.16",
            apkUrl = "https://pages.dev/v16.apk",
            releaseUrl = "https://github.com/r/v16.apk",
            sha256 = "beef1234",
            sizeBytes = 1000L
        ).toRemoteAppVersionOrNull()!!

        val picked = AppUpdateManager.pickBestRemoteVersion(listOf(stalePages, freshReleaseNoHash, freshCloudWithHash))
        assertEquals(16, picked?.versionCode)
        assertEquals("beef1234", picked?.sha256)

        // Equal build 108: verified version.json ("1.1.0" with sha256) must beat GitHub tag ("1.1.108" no sha256)
        val manifest108 = RemoteAppVersion(
            versionCode = 108,
            versionName = "1.1.0",
            apkUrl = "https://pages.dev/KALAM-v1.1.0.apk",
            releaseUrl = "https://github.com/r/v1.1.108/KALAM-v1.1.0.apk",
            sha256 = "abcd1234",
            sizeBytes = 1000L,
            releaseNotes = "",
            publishedAt = "",
            adminEmails = setOf("subhandeomukti@gmail.com")
        )
        val ghTag108 = RemoteAppVersion(
            versionCode = 108,
            versionName = "1.1.108",
            apkUrl = "https://github.com/r/v1.1.108/KALAM-v1.1.0.apk",
            releaseUrl = "https://github.com/r/v1.1.108/KALAM-v1.1.0.apk",
            sha256 = "",
            sizeBytes = 1000L,
            releaseNotes = "",
            publishedAt = "",
            adminEmails = emptySet()
        )
        val picked108 = AppUpdateManager.pickBestRemoteVersion(listOf(ghTag108, manifest108))
        assertEquals(108, picked108?.versionCode)
        assertEquals("1.1.0", picked108?.versionName)
        assertEquals("abcd1234", picked108?.sha256)
    }
}
