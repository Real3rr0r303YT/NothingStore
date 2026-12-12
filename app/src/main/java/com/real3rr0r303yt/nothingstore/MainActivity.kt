package com.real3rr0r303yt.nothingstore

import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/** One row per app with its latest release and a download button. Plain views, no AndroidX. */
class MainActivity : Activity() {

    private class Release(val tag: String, val apk: String, val url: String, val sizeMb: Double)

    private val io = Executors.newFixedThreadPool(4)
    private val main = Handler(Looper.getMainLooper())
    private val pending = mutableSetOf<Long>()
    private lateinit var downloads: DownloadManager
    private lateinit var list: LinearLayout
    private val dp get() = resources.displayMetrics.density

    private val done = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val id = i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
            if (pending.remove(id)) install(id)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        downloads = getSystemService(DownloadManager::class.java)
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(done, filter, RECEIVER_EXPORTED)
        else registerReceiver(done, filter)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (20 * dp).toInt()
            setPadding(p, (48 * dp).toInt(), p, p)
        }
        col.addView(label("NOTHING STORE", 26f, bold = true))
        col.addView(label("All apps by $OWNER. Straight from GitHub Releases, no account, no tracking.", 13f, grey = true))
        col.addView(button("REFRESH", primary = false) { load() })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(list)
        setContentView(ScrollView(this).apply { addView(col) })
        load()
    }

    override fun onDestroy() {
        unregisterReceiver(done)
        io.shutdownNow()
        super.onDestroy()
    }

    // shortcut: one unauthenticated API call per app (GitHub allows 60/hour per IP); add caching if the catalog grows.
    private fun load() {
        list.removeAllViews()
        CATALOG.forEachIndexed { index, app ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(0xFF111111.toInt())
                val p = (14 * dp).toInt()
                setPadding(p, p, p, p)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (10 * dp).toInt() }
            }
            row.addView(label("%02d".format(index + 1), 11f, red = true))
            row.addView(label(app.repo, 17f, bold = true))
            row.addView(label(app.about, 12f, grey = true))
            val status = label("checking…", 11f, grey = true)
            row.addView(status)
            val action = button("DOWNLOAD") {}.apply { isEnabled = false }
            row.addView(action)
            list.addView(row)

            io.execute {
                val result = runCatching { latest(app.repo) }
                main.post {
                    if (isDestroyed) return@post
                    val rel = result.getOrNull()
                    if (rel != null) {
                        status.text = "${rel.tag} · ${rel.apk} · %.1f MB".format(rel.sizeMb)
                        action.text = "DOWNLOAD"
                        action.setOnClickListener { download(rel) }
                    } else {
                        status.text = result.exceptionOrNull()?.message ?: "no APK in the latest release"
                        action.text = "OPEN ON GITHUB"
                        action.setOnClickListener { open("https://github.com/$OWNER/${app.repo}/releases/latest") }
                    }
                    action.isEnabled = true
                }
            }
        }
    }

    /** Latest release with an installable APK, or null if it has none. */
    private fun latest(repo: String): Release? {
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
            )
        } finally {
            con.disconnect()
        }
    }

    private fun download(rel: Release) {
        val req = DownloadManager.Request(Uri.parse(rel.url))
            .setTitle(rel.apk)
            .setMimeType(APK_MIME)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            // App-private folder: no storage permission on any Android version.
            .setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, rel.apk)
        pending += downloads.enqueue(req)
        Toast.makeText(this, "Downloading ${rel.apk}…", Toast.LENGTH_SHORT).show()
    }

    private fun install(id: Long) {
        val uri = downloads.getUriForDownloadedFile(id)
        if (uri == null) {
            Toast.makeText(this, "Download failed", Toast.LENGTH_LONG).show()
            return
        }
        // The system installer asks the user to allow this source the first time.
        startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK_MIME)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    private fun open(url: String) = startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun label(text: String, sp: Float, bold: Boolean = false, grey: Boolean = false, red: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = sp
            typeface = Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(if (red) RED else if (grey) 0x99FFFFFF.toInt() else Color.WHITE)
            setPadding(0, (2 * dp).toInt(), 0, (2 * dp).toInt())
        }

    private fun button(text: String, primary: Boolean = true, onClick: (View) -> Unit) = Button(this).apply {
        this.text = text
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        gravity = Gravity.CENTER
        setTextColor(if (primary) Color.BLACK else Color.WHITE)
        setBackgroundColor(if (primary) Color.WHITE else 0xFF1A1A1A.toInt())
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (10 * dp).toInt() }
        setOnClickListener { onClick(it) }
    }

    companion object {
        private const val APK_MIME = "application/vnd.android.package-archive"
        private const val RED = 0xFFD71921.toInt()
    }
}
