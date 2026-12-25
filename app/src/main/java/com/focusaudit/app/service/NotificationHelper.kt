package com.focusaudit.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.focusaudit.app.MainActivity
import com.focusaudit.app.R
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.util.TimeUtils

object NotificationHelper {
    const val CHANNEL_MONITOR = "focusaudit_monitor"
    const val CHANNEL_REPORT = "focusaudit_report"
    const val CHANNEL_ALERT = "focusaudit_alert"

    const val NOTIF_ID_MONITOR = 1001
    const val NOTIF_ID_REPORT = 1002
    const val NOTIF_ID_ALERT = 1003

    const val EXTRA_OPEN_ROUTE = "open_route"
    const val ROUTE_REPORT = "report"
    const val ROUTE_DASHBOARD = "dashboard"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR,
            context.getString(R.string.channel_monitor_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_monitor_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }

        val reportChannel = NotificationChannel(
            CHANNEL_REPORT,
            context.getString(R.string.channel_report_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_report_desc)
            enableVibration(true)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_ALERT,
            context.getString(R.string.channel_alert_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alert_desc)
            enableVibration(true)
        }

        manager.createNotificationChannel(monitorChannel)
        manager.createNotificationChannel(reportChannel)
        manager.createNotificationChannel(alertChannel)
    }

    fun buildMonitorNotification(
        context: Context,
        workMs: Long,
        timepassMs: Long,
        reviewMs: Long = 0L,
        currentAppName: String,
        currentContextTag: String? = null,
        currentCategory: AppCategory,
        isOfflineActive: Boolean
    ): Notification {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_DASHBOARD)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val markWorkIntent = PendingIntent.getBroadcast(
            context,
            201,
            Intent(context, MonitorActionReceiver::class.java).apply {
                action = MonitorActionReceiver.ACTION_MARK_WORK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markTimepassIntent = PendingIntent.getBroadcast(
            context,
            202,
            Intent(context, MonitorActionReceiver::class.java).apply {
                action = MonitorActionReceiver.ACTION_MARK_TIMEPASS
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val flipLastIntent = PendingIntent.getBroadcast(
            context,
            203,
            Intent(context, MonitorActionReceiver::class.java).apply {
                action = MonitorActionReceiver.ACTION_FLIP_LAST_BLOCK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val workText = TimeUtils.formatDurationCompact(workMs)
        val timepassText = TimeUtils.formatDurationCompact(timepassMs)
        val reviewSuffix = if (reviewMs >= 60_000L) "  •  Review: ${TimeUtils.formatDurationCompact(reviewMs)}" else ""
        val title = "FocusAudit — Kaam: $workText  •  Timepass: $timepassText$reviewSuffix"

        val contextLabel = currentContextTag?.takeIf { it.isNotBlank() && !it.equals(currentAppName, true) }
            ?.let { "$currentAppName • $it" }
            ?: currentAppName

        val subtitle = when {
            isOfflineActive -> "Offline Kaam timer chal raha hai"
            currentCategory == AppCategory.TIMEPASS -> "Timepass: $contextLabel"
            currentCategory == AppCategory.WORK -> "Kaam: $contextLabel"
            currentCategory == AppCategory.REVIEW -> "Review: $contextLabel"
            currentAppName == "Idle" || currentAppName == "Screen Off" -> "Tracking active in background"
            else -> "Active: $contextLabel"
        }

        return NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .addAction(0, "Mark Kaam", markWorkIntent)
            .addAction(0, "Timepass", markTimepassIntent)
            .addAction(0, "Flip Last", flipLastIntent)
            .build()
    }

    fun showNightReportNotification(
        context: Context,
        score: Int,
        workMs: Long,
        timepassMs: Long,
        reviewMs: Long = 0L,
        verdict: String
    ) {
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_REPORT)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            102,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val reviewText = if (reviewMs > 0L) " | Review: ${TimeUtils.formatDurationCompact(reviewMs)}" else ""
        val summaryLine =
            "Kaam: ${TimeUtils.formatDurationCompact(workMs)} | Timepass: ${TimeUtils.formatDurationCompact(timepassMs)}$reviewText | Score: $score%"

        val notification = NotificationCompat.Builder(context, CHANNEL_REPORT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Aaj ka Hisab Taiyar Hai — Dekho kitna kaam aur kitna timepass kiya")
            .setContentText(summaryLine)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$summaryLine\n$verdict\n\nTap karke poora Kispe & Kyun report dekho.")
            )
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { manager.notify(NOTIF_ID_REPORT, notification) }
    }

    fun showFallbackInterruptionNotification(
        context: Context,
        appName: String,
        minutes: Int
    ) {
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_REPORT)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            103,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("$minutes mins of Timepass on $appName!")
            .setContentText("Yeh kyun kar rahe ho? Overlay permission on karo full dialog ke liye.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { manager.notify(NOTIF_ID_ALERT, notification) }
    }
}
