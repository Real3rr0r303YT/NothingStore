package com.real3rr0r303yt.nothingstore

const val OWNER = "Real3rr0r303YT"

/** [pkg] is the applicationId, used to read the installed version and to open the app. */
data class App(val repo: String, val pkg: String, val about: String)

/** The Nothing apps. Keep the <queries> list in AndroidManifest.xml in step with the package names. */
val CATALOG = listOf(
    App("NothingCall", "com.real3rr0r303yt.nothingcall", "Privacy-friendly dialer with a dot-matrix dial pad"),
    App("NothingNotes", "com.real3rr0r303yt.nothingnotes", "Minimal Markdown notes with local encryption"),
    App("NothingPacker", "com.real3rr0r303yt.nothingpacker", "Analyse, extract and re-package APK / IPA files"),
    App("NothingClock", "com.real3rr0r303yt.nothingclock", "Clock, alarm, timer and stopwatch"),
    App("Calculator", "io.github.r3rr0r.rechner", "Calculator in Nothing style"),
    App("NothingCalendar", "com.real3rr0r303yt.nothingcalendar", "Offline calendar"),
    App("NothingBattery", "io.github.real3rr0r303yt.nothingbattery", "Battery stats and health"),
    App("NothingCamera", "com.real3rr0r303yt.nothingcamera", "Private camera, metadata always stripped"),
    App("NothingIsland", "com.real3rr0r303yt.nothingisland", "Live island around your camera: music, alerts, headphones"),
    App("NothingStore", "com.real3rr0r303yt.nothingstore", "This app: every Nothing app with updates"),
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

/**
 * GitHub release body as plain text for a dialog: Markdown markers dropped, blank runs collapsed,
 * capped at [max] characters. Empty when the release has no notes.
 */
fun releaseNotes(body: String?, max: Int = 1500): String {
    if (body.isNullOrBlank() || body == "null") return ""
    val text = body.replace("\r\n", "\n").lines().joinToString("\n") { line ->
        line.trimEnd()
            .replace(Regex("""^#{1,6}\s*"""), "")
            .replace(Regex("""^\s*[-*]\s+"""), "• ")
            .replace(Regex("""\*\*|__|`"""), "")
            .replace(Regex("""\[([^\]]+)]\([^)]*\)"""), "$1")
    }.replace(Regex("""\n{3,}"""), "\n\n").trim()
    return if (text.length <= max) text else text.take(max).trimEnd() + "…"
}

/** "v1.10.2" -> [1, 10, 2]; anything after the numbers ("-debug", "-build.41") is ignored. */
fun versionParts(v: String): List<Int> =
    Regex("""\d+(\.\d+)*""").find(v)?.value?.split('.')?.map { it.toIntOrNull() ?: 0 } ?: emptyList()

/** True when the release [tag] is newer than the [installed] versionName. */
fun isNewer(tag: String, installed: String?): Boolean {
    if (installed == null) return false
    val a = versionParts(tag)
    val b = versionParts(installed)
    if (a.isEmpty() || b.isEmpty()) return false
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x > y
    }
    return false
}
