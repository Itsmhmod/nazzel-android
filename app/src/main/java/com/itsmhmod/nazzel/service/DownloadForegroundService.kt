package com.itsmhmod.nazzel.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.itsmhmod.nazzel.MainActivity
import com.itsmhmod.nazzel.NazzelApp

/**
 * Clean Android 14/15-safe Foreground Service:
 * - Started ONCE when a queue begins via [start].
 * - Live progress updates go directly through [NotificationManager.notify] (zero startForegroundService spam).
 */
class DownloadForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        ensureChannels(this)
    }

    override fun onDestroy() {
        isRunning = false
        super.onDestroy()
    }

    /**
     * Android 15 (API 35) enforces a daily time limit on `dataSync` foreground services.
     * Handling `onTimeout` gracefully prevents the system from throwing RemoteServiceException.
     */
    override fun onTimeout(startId: Int, fgsType: Int) {
        (application as? NazzelApp)?.queueCoordinator?.cancelAllActive()
        downloadsActive = false
        studioActive = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_ALL -> {
                (application as? NazzelApp)?.queueCoordinator?.cancelAllActive()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: "Nazzel"
                val subtitle = intent?.getStringExtra(EXTRA_SUBTITLE) ?: "Downloading..."
                val progress = intent?.getIntExtra(EXTRA_PROGRESS, -1) ?: -1
                val notification = buildProgressNotification(this, title, subtitle, progress)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
            }
        }
        return START_NOT_STICKY
    }

    companion object {
        const val CHANNEL_PROGRESS = "nazzel_downloads_progress"
        const val CHANNEL_DONE = "nazzel_downloads_done"
        const val NOTIFICATION_ID = 4401
        const val DONE_NOTIFICATION_ID = 4402

        const val ACTION_START = "com.itsmhmod.nazzel.ACTION_START"
        const val ACTION_STOP = "com.itsmhmod.nazzel.ACTION_STOP"
        const val ACTION_CANCEL_ALL = "com.itsmhmod.nazzel.ACTION_CANCEL_ALL"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_PROGRESS = "extra_progress"

        @Volatile
        private var isRunning: Boolean = false

        private fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val progressChannel = NotificationChannel(
                    CHANNEL_PROGRESS,
                    "Active Downloads",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Shows live download progress for Nazzel"
                    setShowBadge(false)
                }
                val doneChannel = NotificationChannel(
                    CHANNEL_DONE,
                    "Completed Downloads",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifies when downloads finish"
                }
                nm.createNotificationChannel(progressChannel)
                nm.createNotificationChannel(doneChannel)
            }
        }

        private fun buildProgressNotification(
            context: Context,
            title: String,
            subtitle: String,
            progress: Int
        ): Notification {
            val openIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cancelIntent = PendingIntent.getService(
                context,
                1,
                Intent(context, DownloadForegroundService::class.java).apply {
                    action = ACTION_CANCEL_ALL
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openIntent)
                .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancelIntent)
                .apply {
                    if (progress in 0..100) {
                        setProgress(100, progress, false)
                    } else {
                        setProgress(0, 0, true)
                    }
                }
                .build()
        }

        @Volatile
        private var downloadsActive: Boolean = false

        fun start(context: Context, title: String, subtitle: String) {
            runCatching {
                downloadsActive = true
                ensureChannels(context)
                val intent = Intent(context, DownloadForegroundService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_SUBTITLE, subtitle)
                    putExtra(EXTRA_PROGRESS, -1)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun updateProgress(context: Context, title: String, subtitle: String, progress: Int) {
            runCatching {
                downloadsActive = true
                if (!isRunning) {
                    start(context, title, subtitle)
                    return
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildProgressNotification(context, title, subtitle, progress))
            }
        }

        fun stopDownloads(context: Context) {
            runCatching {
                downloadsActive = false
                if (!studioActive) {
                    context.stopService(Intent(context, DownloadForegroundService::class.java))
                } else {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.cancel(NOTIFICATION_ID)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                downloadsActive = false
                studioActive = false
                context.stopService(Intent(context, DownloadForegroundService::class.java))
            }
        }

        private const val STUDIO_NOTIFICATION_ID = 4403

        @Volatile
        private var studioActive: Boolean = false

        private fun buildStudioNotification(
            context: Context,
            title: String,
            subtitle: String,
            progress: Int
        ): Notification {
            val openIntent = PendingIntent.getActivity(
                context,
                3,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openIntent)
                .apply {
                    if (progress in 0..100) {
                        setProgress(100, progress, false)
                    } else {
                        setProgress(0, 0, true)
                    }
                }
                .build()
        }

        fun startStudio(context: Context, title: String, subtitle: String) {
            runCatching {
                studioActive = true
                ensureChannels(context)
                if (!isRunning) {
                    val intent = Intent(context, DownloadForegroundService::class.java).apply {
                        action = ACTION_START
                        putExtra(EXTRA_TITLE, title)
                        putExtra(EXTRA_SUBTITLE, subtitle)
                        putExtra(EXTRA_PROGRESS, -1)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } else {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(STUDIO_NOTIFICATION_ID, buildStudioNotification(context, title, subtitle, -1))
                }
            }
        }

        fun updateStudioProgress(context: Context, title: String, subtitle: String, progress: Int) {
            runCatching {
                if (!studioActive) return
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (isRunning) {
                    val targetId = if (downloadsActive) STUDIO_NOTIFICATION_ID else NOTIFICATION_ID
                    nm.notify(targetId, buildStudioNotification(context, title, subtitle, progress))
                }
            }
        }

        fun stopStudio(context: Context, hasActiveDownloads: Boolean) {
            runCatching {
                studioActive = false
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(STUDIO_NOTIFICATION_ID)
                if (!hasActiveDownloads && !downloadsActive) {
                    context.stopService(Intent(context, DownloadForegroundService::class.java))
                }
            }
        }

        fun notifyCompleted(context: Context, title: String, path: String) {
            runCatching {
                ensureChannels(context)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val openIntent = PendingIntent.getActivity(
                    context,
                    2,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val notif = NotificationCompat.Builder(context, CHANNEL_DONE)
                    .setSmallIcon(android.R.drawable.stat_sys_download_done)
                    .setContentTitle(title)
                    .setContentText(path)
                    .setAutoCancel(true)
                    .setContentIntent(openIntent)
                    .build()
                nm.notify(DONE_NOTIFICATION_ID, notif)
            }
        }
    }
}
