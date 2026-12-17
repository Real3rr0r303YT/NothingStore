package com.real3rr0r303yt.nothingstore

import android.content.Context
import android.content.pm.PackageManager
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class Release(val tag: String, val apk: String, val url: String, val sizeMb: Double, val notes: String = "")

object GitHub {
    // shortcut: one unauthenticated API call per app (GitHub allows 60/hour per IP); add caching if the catalog grows.
    /** Latest release with an installable APK, or null if it has none. Blocking: call off the main thread. */
    fun latest(repo: String): Release? {
        val con = URL("https://api.github.com/repos/$OWNER/$repo/releases/latest").openConnection() as HttpURLConnection
        con.setRequestProperty("Accept", "application/vnd.github+json")
        con.connectTimeout = 10_000
        con.readTimeout = 10_000
        try {
            when (con.responseCode) {
                200 -> Unit
                403, 429 -> error("GitHub rate limit reached, try again later")
                404 -> return null
                else -> error("GitHub error ${con.responseCode}")
            }
            val json = JSONObject(con.inputStream.bufferedReader().use { it.readText() })
            val assets = json.getJSONArray("assets")
            val all = (0 until assets.length()).map { assets.getJSONObject(it) }
            val name = pickApk(all.map { it.getString("name") }) ?: return null
            val asset = all.first { it.getString("name") == name }
            return Release(
                json.getString("tag_name"), name,
                asset.getString("browser_download_url"),
                asset.getLong("size") / 1_048_576.0,
                releaseNotes(json.optString("body")),
            )
        } finally {
            con.disconnect()
        }
    }

    /** Installed versionName, or null when the app is not installed. */
    fun installed(context: Context, pkg: String): String? = try {
        context.packageManager.getPackageInfo(pkg, 0).versionName ?: "0"
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
