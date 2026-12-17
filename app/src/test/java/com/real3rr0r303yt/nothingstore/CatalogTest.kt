package com.real3rr0r303yt.nothingstore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test fun prefersReleaseOverDebug() =
        assertEquals("app-release.apk", pickApk(listOf("app-debug.apk", "app-release.apk")))

    @Test fun skipsUnsignedAndHelperApps() {
        assertEquals("x-debug.apk", pickApk(listOf("x-release-unsigned.apk", "x-debug.apk")))
        assertEquals("app-debug.apk", pickApk(listOf("app-debug.apk", "Termux.apk")))
    }

    @Test fun ignoresNonApkAssets() {
        assertEquals("Cam-v1.apk", pickApk(listOf("Cam-v1-module.zip", "SHA256SUMS.txt", "Cam-v1.apk")))
        assertNull(pickApk(listOf("module.zip")))
    }

    @Test fun catalogHasNoDuplicates() =
        assertEquals(CATALOG.size, CATALOG.map { it.repo }.toSet().size)

    @Test fun comparesVersions() {
        assertTrue(isNewer("v1.1.0", "1.0.0"))
        assertTrue(isNewer("v1.10.0", "1.9.9"))
        assertTrue(isNewer("v2", "1.9"))
        assertFalse(isNewer("v1.0.0", "1.0.0"))
        assertFalse(isNewer("v1.0.0", "1.0.0-debug"))
        assertFalse(isNewer("v1.0", "1.0.1"))
        assertFalse(isNewer("v1.1.0", null))
        assertFalse(isNewer("latest", "1.0"))
    }

    @Test fun onlyNothingApps() =
        assertTrue(CATALOG.all { it.repo.startsWith("Nothing") || it.repo == "Calculator" })

    @Test
    fun releaseNotesArePlainText() {
        val body = "## What's new\r\n\r\n\r\n- **Faster** start\r\n* See [docs](https://example.com) and `code`"
        assertEquals("What's new\n\n• Faster start\n• See docs and code", releaseNotes(body))
        assertEquals("", releaseNotes(null))
        assertEquals("", releaseNotes("null"))
        assertEquals("abc…", releaseNotes("abcdef", max = 3))
    }
}
