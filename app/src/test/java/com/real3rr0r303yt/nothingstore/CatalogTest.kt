package com.real3rr0r303yt.nothingstore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
