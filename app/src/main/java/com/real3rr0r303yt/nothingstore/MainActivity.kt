package com.real3rr0r303yt.nothingstore

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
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
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

/** One row per Nothing app: install, update or open. Plain views, no AndroidX. */
class MainActivity : Activity() {

    private val io = Executors.newFixedThreadPool(4)
    private val main = Handler(Looper.getMainLooper())
    private val pending = mutableSetOf<Long>()
    private val updates = mutableMapOf<String, Release>()
    private val cache = mutableMapOf<String, Pair<Long, Result<Release?>>>()
    private lateinit var downloads: DownloadManager
    private lateinit var prefs: SharedPreferences
    private lateinit var list: LinearLayout
    private lateinit var updateAll: Button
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
        prefs = getSharedPreferences("store", MODE_PRIVATE)
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(done, filter, RECEIVER_EXPORTED)
        else registerReceiver(done, filter)

        val auto = prefs.getBoolean(UpdateJob.KEY_AUTO, true)
        UpdateJob.schedule(this, auto)
        if (auto && Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val p = (20 * dp).toInt()
            setPadding(p, (48 * dp).toInt(), p, p)
        }
        col.addView(label("NOTHING STORE", 26f, bold = true))
        col.addView(label("Every Nothing app by $OWNER. Straight from GitHub Releases, no account, no tracking.", 13f, grey = true))
        col.addView(autoSwitch(auto))
        updateAll = button("UPDATE ALL") { updates.values.forEach(::download) }.apply { visibility = View.GONE }
        col.addView(updateAll)
        col.addView(button("REFRESH", primary = false) { load(force = true) })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(list)
        setContentView(ScrollView(this).apply { addView(col) })
    }

    // Reload on every return, so a finished install flips its row to OPEN.
    override fun onResume() {
        super.onResume()
        load()
    }

    override fun onDestroy() {
        unregisterReceiver(done)
        io.shutdownNow()
        super.onDestroy()
    }

    /** Releases fetched in the last 10 minutes are reused, so returning from the installer costs no API calls. */
    private fun load(force: Boolean = false) {
        if (force) cache.clear()
        list.removeAllViews()
        updates.clear()
        updateAll.visibility = View.GONE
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
            val action = button("…") {}.apply { isEnabled = false }
            row.addView(action)
            list.addView(row)

            val have = GitHub.installed(this, app.pkg)
            val cached = cache[app.repo]?.takeIf { System.currentTimeMillis() - it.first < 10 * 60_000 }
            if (cached != null) return@forEachIndexed show(app, have, cached.second, status, action)
            io.execute {
                val result = runCatching { GitHub.latest(app.repo) }
                main.post {
                    cache[app.repo] = System.currentTimeMillis() to result
                    if (isDestroyed) return@post
                    show(app, have, result, status, action)
                }
            }
        }
    }

    private fun show(app: App, have: String?, result: Result<Release?>, status: TextView, action: Button) {
        val installed = have?.let { "installed $it" }
        val rel = result.getOrNull()
        if (rel == null) {
            if (have != null) {
                status.text = listOfNotNull(installed, result.exceptionOrNull()?.message).joinToString(" · ")
                setAction(action, "OPEN", primary = false) { openApp(app) }
            } else {
                status.text = result.exceptionOrNull()?.message ?: "no APK in the latest release"
                setAction(action, "OPEN ON GITHUB", primary = false) { open("https://github.com/$OWNER/${app.repo}/releases/latest") }
            }
            return
        }
        when {
            have == null -> {
                status.text = "${rel.tag} · %.1f MB".format(rel.sizeMb)
                setAction(action, "INSTALL", primary = true) { download(rel) }
            }
            isNewer(rel.tag, have) -> {
                status.text = "$installed → ${rel.tag} · %.1f MB".format(rel.sizeMb)
                setAction(action, "UPDATE TO ${rel.tag}", primary = true) { confirmUpdate(app, rel) }
                updates[app.repo] = rel
                updateAll.text = "UPDATE ALL (${updates.size})"
                updateAll.visibility = View.VISIBLE
            }
            else -> {
                status.text = "$installed · up to date"
                setAction(action, "OPEN", primary = false) { openApp(app) }
            }
        }
    }

    /** Shows what changed before downloading; skips the dialog when the release has no notes. */
    private fun confirmUpdate(app: App, rel: Release) {
        if (rel.notes.isEmpty()) return download(rel)
        AlertDialog.Builder(this)
            .setTitle("${app.repo} ${rel.tag}")
            .setMessage(rel.notes)
            .setPositiveButton("UPDATE") { _, _ -> download(rel) }
            .setNegativeButton("LATER", null)
            .show()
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

    private fun openApp(app: App) {
        val launch = packageManager.getLaunchIntentForPackage(app.pkg)
        if (launch != null) startActivity(launch) else Toast.makeText(this, "${app.repo} has no launcher screen", Toast.LENGTH_SHORT).show()
    }

    private fun open(url: String) = startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    @Suppress("DEPRECATION") // android.widget.Switch keeps us free of AndroidX
    private fun autoSwitch(on: Boolean) = Switch(this).apply {
        text = "Check for updates automatically (twice a day)"
        typeface = Typeface.MONOSPACE
        setTextColor(Color.WHITE)
        isChecked = on
        setPadding(0, (12 * dp).toInt(), 0, (4 * dp).toInt())
        setOnCheckedChangeListener { _, value ->
            prefs.edit().putBoolean(UpdateJob.KEY_AUTO, value).apply()
            UpdateJob.schedule(this@MainActivity, value)
        }
    }

    private fun setAction(b: Button, text: String, primary: Boolean, onClick: () -> Unit) {
        b.text = text
        style(b, primary)
        b.setOnClickListener { onClick() }
        b.isEnabled = true
    }

    private fun style(b: Button, primary: Boolean) {
        b.setTextColor(if (primary) Color.BLACK else Color.WHITE)
        b.setBackgroundColor(if (primary) Color.WHITE else 0xFF1A1A1A.toInt())
    }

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
        style(this, primary)
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = (10 * dp).toInt() }
        setOnClickListener { onClick(it) }
    }

    companion object {
        private const val APK_MIME = "application/vnd.android.package-archive"
        private const val RED = 0xFFD71921.toInt()
    }
}
