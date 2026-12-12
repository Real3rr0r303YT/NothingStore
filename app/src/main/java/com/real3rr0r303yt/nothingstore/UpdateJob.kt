package com.real3rr0r303yt.nothingstore

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Checks all installed Nothing apps for updates twice a day and posts one notification if any are behind. */
class UpdateJob : JobService() {

    @Volatile private var thread: Thread? = null

    override fun onStartJob(params: JobParameters): Boolean {
        thread = Thread {
            val behind = CATALOG.mapNotNull { app ->
                val have = GitHub.installed(this, app.pkg) ?: return@mapNotNull null
                val rel = runCatching { GitHub.latest(app.repo) }.getOrNull() ?: return@mapNotNull null
                if (isNewer(rel.tag, have)) "${app.repo} ${rel.tag}" else null
            }
            if (behind.isNotEmpty()) notify(this, behind)
            jobFinished(params, false)
        }.also { it.start() }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        thread?.interrupt()
        return true // retry later
    }

    companion object {
        private const val JOB_ID = 1
        private const val CHANNEL = "updates"
        const val KEY_AUTO = "auto_update"

        /** Schedules (or cancels) the periodic check. Safe to call on every app start. */
        fun schedule(context: Context, on: Boolean) {
            val js = context.getSystemService(JobScheduler::class.java)
            if (!on) return js.cancel(JOB_ID)
            if (js.getPendingJob(JOB_ID) != null) return
            js.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, UpdateJob::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(12 * 60 * 60 * 1000L)
                    .setPersisted(true)
                    .build(),
            )
        }

        fun notify(context: Context, behind: List<String>) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
            val open = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val title = if (behind.size == 1) "Update available" else "${behind.size} updates available"
            nm.notify(
                1,
                Notification.Builder(context, CHANNEL)
                    .setSmallIcon(R.drawable.ic_notify)
                    .setContentTitle(title)
                    .setContentText(behind.joinToString(" · "))
                    .setStyle(Notification.BigTextStyle().bigText(behind.joinToString("\n")))
                    .setContentIntent(open)
                    .setAutoCancel(true)
                    .build(),
            )
        }
    }
}
