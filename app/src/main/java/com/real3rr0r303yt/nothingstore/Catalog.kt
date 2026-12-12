package com.real3rr0r303yt.nothingstore

const val OWNER = "Real3rr0r303YT"

data class App(val repo: String, val about: String)

/** Every Android app of mine that ships an APK on GitHub Releases. */
val CATALOG = listOf(
    App("NothingCall", "Privacy-friendly dialer with a dot-matrix dial pad"),
    App("NothingNotes", "Minimal Markdown notes with local encryption"),
    App("NothingPacker", "Analyse, extract and re-package APK / IPA files"),
    App("NothingClock", "Clock, alarm, timer and stopwatch"),
    App("Calculator", "Calculator in Nothing style"),
    App("NothingCalendar", "Offline calendar"),
    App("NothingBattery", "Battery stats and health"),
    App("NothingCamera", "Private camera, metadata always stripped"),
    App("NothingIsland", "Live island around your camera: music, volume, alerts"),
    App("NothingStore", "This app: all my apps, one download button each"),
    App("Jarvis-Android", "Android system agent with full device control"),
    App("EmojiFontCustomizer", "Swap and customise your emoji font"),
    App("OpenShorts", "Short videos from PeerTube, no account, no ads"),
    App("RomBooter", "Run full Linux desktops on your phone"),
    App("core-breach", "Hacking game: 100-level campaign"),
)

/**
 * Chooses the APK to install from a release's asset names:
 * a signed release build first, then a debug build, never an unsigned one or a bundled helper app.
 */
fun pickApk(names: List<String>): String? {
    val apks = names.filter { it.endsWith(".apk", ignoreCase = true) && !it.contains("termux", ignoreCase = true) }
        .filterNot { it.contains("unsigned", ignoreCase = true) }
    return apks.firstOrNull { !it.contains("debug", ignoreCase = true) } ?: apks.firstOrNull()
}
