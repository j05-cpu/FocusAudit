package com.focusaudit.app.service

import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.content.pm.ServiceInfo
import androidx.core.content.ContextCompat
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.util.PermissionUtils
import com.focusaudit.app.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class UsageMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private lateinit var overlayManager: OverlayManager

    private var activePackage: String? = null
    private var activeAppName: String = "Idle"
    private var activeCategory: AppCategory = AppCategory.NEUTRAL
    private var activeSessionId: Long? = null
    private var activeSessionStartMs: Long = 0L
    private var activeDateKey: String = TimeUtils.todayKey()

    private var continuousTimepassMs: Long = 0L
    private var lastTickMs: Long = 0L
    private var lastQueryMs: Long = 0L
    private var lastOverlayDismissedAtMs: Long = 0L
    private var sessionReclassifiedToWork: Boolean = false

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        overlayManager = OverlayManager(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMonitoring()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_TEST_OVERLAY -> {
                showTestOverlay()
                return START_STICKY
            }
        }

        val app = application as FocusAuditApp
        val live = app.repository.liveState.value
        val notification = NotificationHelper.buildMonitorNotification(
            context = this,
            workMs = live.todayTotalKaamMs,
            timepassMs = live.todayTimepassMs,
            currentAppName = live.currentAppName,
            currentCategory = live.currentCategory,
            isOfflineActive = app.preferences.activeOffline.value != null
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIF_ID_MONITOR,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIF_ID_MONITOR, notification)
        }

        startMonitoringLoop()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopMonitoring()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startMonitoringLoop() {
        if (monitorJob?.isActive == true) return
        val app = application as FocusAuditApp
        val repository = app.repository
        val preferences = app.preferences

        lastTickMs = System.currentTimeMillis()
        lastQueryMs = lastTickMs - 15_000L
        activeDateKey = TimeUtils.todayKey(lastTickMs)

        repository.updateLiveState { it.copy(isServiceRunning = true) }

        monitorJob = serviceScope.launch {
            // Hydrate today's totals on startup
            val initialSummary = repository.getSummaryOrCompute(TimeUtils.todayKey())
            repository.updateLiveState {
                it.copy(
                    todayWorkMs = initialSummary.workDurationMs,
                    todayOfflineMs = initialSummary.offlineDurationMs,
                    todayTimepassMs = initialSummary.timepassDurationMs
                )
            }

            while (isActive) {
                try {
                    val now = System.currentTimeMillis()
                    val tickDelta = (now - lastTickMs).coerceIn(0L, 15_000L)
                    lastTickMs = now

                    // Midnight rollover check
                    val todayKey = TimeUtils.todayKey(now)
                    if (todayKey != activeDateKey) {
                        finalizeActiveSession(now)
                        activeDateKey = todayKey
                        continuousTimepassMs = 0L
                        val summary = repository.getSummaryOrCompute(todayKey)
                        repository.updateLiveState {
                            it.copy(
                                todayWorkMs = summary.workDurationMs,
                                todayOfflineMs = summary.offlineDurationMs,
                                todayTimepassMs = summary.timepassDurationMs
                            )
                        }
                    }

                    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                    val isScreenOn = powerManager.isInteractive

                    if (!isScreenOn) {
                        finalizeActiveSession(now)
                        continuousTimepassMs = 0L
                        activePackage = null
                        activeAppName = "Screen Off"
                        activeCategory = AppCategory.NEUTRAL
                        updateNotificationAndState(repository, preferences, now, 0L)
                        delay(POLL_INTERVAL_MS)
                        continue
                    }

                    if (!PermissionUtils.hasUsageAccess(this@UsageMonitorService)) {
                        activeAppName = "Grant Usage Access"
                        updateNotificationAndState(repository, preferences, now, 0L)
                        delay(POLL_INTERVAL_MS)
                        continue
                    }

                    val detectedPkg = detectForegroundPackage(now) ?: activePackage
                    if (detectedPkg == null) {
                        updateNotificationAndState(repository, preferences, now, 0L)
                        delay(POLL_INTERVAL_MS)
                        continue
                    }

                    // Ignore FocusAudit itself from resetting/adding timepass unless switching directly
                    val isOwnApp = detectedPkg == packageName
                    val appEntry = repository.getOrClassifyApp(detectedPkg)
                    val resolvedCategory = if (isOwnApp) {
                        AppCategory.NEUTRAL
                    } else if (detectedPkg == activePackage && sessionReclassifiedToWork) {
                        AppCategory.WORK
                    } else {
                        AppCategory.fromName(appEntry.category)
                    }

                    if (detectedPkg != activePackage) {
                        // Package changed -> close previous session, start new one
                        finalizeActiveSession(now)
                        sessionReclassifiedToWork = false

                        // Reset continuous timepass when leaving Timepass (except brief overlay/own app check)
                        if (resolvedCategory != AppCategory.TIMEPASS && !isOwnApp) {
                            continuousTimepassMs = 0L
                        }

                        activePackage = detectedPkg
                        activeAppName = appEntry.appName
                        activeCategory = resolvedCategory
                        activeSessionStartMs = now

                        if (!isOwnApp) {
                            val workReason = if (resolvedCategory == AppCategory.WORK) {
                                preferences.activeWorkReason.value
                            } else {
                                null
                            }
                            activeSessionId = repository.createSession(
                                packageName = detectedPkg,
                                appName = appEntry.appName,
                                category = resolvedCategory,
                                startTimeMs = now,
                                reasonTag = workReason
                            )
                        } else {
                            activeSessionId = null
                        }
                    } else {
                        // Same package still in foreground
                        activeCategory = resolvedCategory
                        activeAppName = appEntry.appName
                        activeSessionId?.let { sid ->
                            repository.updateSessionProgress(sid, now)
                        }
                    }

                    // Track continuous Timepass duration & trigger Kispe & Kyun overlay
                    if (!isOwnApp && activeCategory == AppCategory.TIMEPASS && !overlayManager.isShowing) {
                        continuousTimepassMs += tickDelta
                        val thresholdMinutes = preferences.thresholdMinutes.value
                        val thresholdMs = thresholdMinutes * 60_000L
                        val cooldownPassed = (now - lastOverlayDismissedAtMs) >= 15_000L

                        if (continuousTimepassMs >= thresholdMs && cooldownPassed) {
                            val triggeredSessionId = activeSessionId
                            val triggeredAppName = activeAppName
                            if (triggeredSessionId != null) {
                                repository.recordInterruption(triggeredSessionId)
                            }
                            continuousTimepassMs = 0L

                            overlayManager.showInterruption(
                                appName = triggeredAppName,
                                minutes = thresholdMinutes,
                                onReasonSelected = { reason, reclassifyAsWork ->
                                    lastOverlayDismissedAtMs = System.currentTimeMillis()
                                    serviceScope.launch {
                                        if (triggeredSessionId != null) {
                                            if (reclassifyAsWork) {
                                                sessionReclassifiedToWork = true
                                                activeCategory = AppCategory.WORK
                                                repository.reclassifySessionAsWork(
                                                    triggeredSessionId,
                                                    reason
                                                )
                                            } else {
                                                repository.tagSessionReason(
                                                    triggeredSessionId,
                                                    reason
                                                )
                                            }
                                        }
                                        val s = repository.getSummaryOrCompute(TimeUtils.todayKey())
                                        repository.updateLiveState {
                                            it.copy(
                                                currentCategory = activeCategory,
                                                todayWorkMs = s.workDurationMs,
                                                todayOfflineMs = s.offlineDurationMs,
                                                todayTimepassMs = s.timepassDurationMs
                                            )
                                        }
                                    }
                                },
                                onStopAndClose = {
                                    lastOverlayDismissedAtMs = System.currentTimeMillis()
                                    continuousTimepassMs = 0L
                                    serviceScope.launch {
                                        if (triggeredSessionId != null) {
                                            repository.tagSessionReason(
                                                triggeredSessionId,
                                                "Stopped after ${thresholdMinutes}m alert"
                                            )
                                        }
                                        finalizeActiveSession(System.currentTimeMillis())
                                    }
                                },
                                onDismiss = {
                                    lastOverlayDismissedAtMs = System.currentTimeMillis()
                                }
                            )
                        }
                    }

                    val elapsed = if (activeSessionStartMs > 0L) now - activeSessionStartMs else 0L
                    updateNotificationAndState(repository, preferences, now, elapsed)
                } catch (_: Exception) {
                    // Keep the monitor loop resilient against unexpected OEM exceptions
                }

                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun updateNotificationAndState(
        repository: com.focusaudit.app.data.repository.FocusAuditRepository,
        preferences: com.focusaudit.app.data.local.PreferencesManager,
        now: Long,
        sessionElapsedMs: Long
    ) {
        val summary = repository.getSummaryOrCompute(TimeUtils.todayKey(now))
        val offlineActive = preferences.activeOffline.value
        val activeOfflineElapsed = if (offlineActive != null) {
            (now - offlineActive.startTimeMs).coerceAtLeast(0L)
        } else {
            0L
        }

        val liveWorkMs = summary.workDurationMs + summary.offlineDurationMs + activeOfflineElapsed
        val liveTimepassMs = summary.timepassDurationMs

        repository.updateLiveState {
            it.copy(
                isServiceRunning = true,
                currentPackage = activePackage,
                currentAppName = activeAppName,
                currentCategory = activeCategory,
                currentSessionId = activeSessionId,
                currentSessionElapsedMs = sessionElapsedMs,
                continuousTimepassMs = continuousTimepassMs,
                todayWorkMs = summary.workDurationMs,
                todayOfflineMs = summary.offlineDurationMs,
                todayTimepassMs = summary.timepassDurationMs
            )
        }

        val notification = NotificationHelper.buildMonitorNotification(
            context = this,
            workMs = liveWorkMs,
            timepassMs = liveTimepassMs,
            currentAppName = activeAppName,
            currentCategory = activeCategory,
            isOfflineActive = offlineActive != null
        )
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NotificationHelper.NOTIF_ID_MONITOR, notification)
    }

    private suspend fun finalizeActiveSession(endTimeMs: Long) {
        val sid = activeSessionId ?: return
        val app = application as FocusAuditApp
        app.repository.updateSessionProgress(sid, endTimeMs)
        activeSessionId = null
        activeSessionStartMs = 0L
    }

    private fun detectForegroundPackage(nowMs: Long): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val beginTime = (lastQueryMs - 2_000L).coerceAtLeast(nowMs - 60_000L)
        val events = runCatching { usm.queryEvents(beginTime, nowMs) }.getOrNull() ?: return null
        val event = UsageEvents.Event()

        var latestForegroundPkg: String? = null
        var latestTimestamp = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                @Suppress("DEPRECATION")
                (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
            if (isResumed && event.timeStamp >= latestTimestamp && !event.packageName.isNullOrBlank()) {
                latestTimestamp = event.timeStamp
                latestForegroundPkg = event.packageName
            }
        }
        lastQueryMs = nowMs
        return latestForegroundPkg
    }

    private fun showTestOverlay() {
        val app = application as FocusAuditApp
        val minutes = app.preferences.thresholdMinutes.value
        overlayManager.showInterruption(
            appName = "Instagram (Preview)",
            minutes = minutes,
            onReasonSelected = { _, _ -> },
            onStopAndClose = { },
            onDismiss = { }
        )
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        monitorJob = null
        overlayManager.dismiss()
        val app = application as FocusAuditApp
        serviceScope.launch {
            finalizeActiveSession(System.currentTimeMillis())
        }
        app.repository.updateLiveState {
            it.copy(
                isServiceRunning = false,
                currentPackage = null,
                currentAppName = "Paused",
                currentCategory = AppCategory.NEUTRAL,
                currentSessionId = null,
                currentSessionElapsedMs = 0L,
                continuousTimepassMs = 0L
            )
        }
    }

    companion object {
        const val POLL_INTERVAL_MS = 5_000L
        const val ACTION_START = "com.focusaudit.app.ACTION_START_MONITOR"
        const val ACTION_STOP = "com.focusaudit.app.ACTION_STOP_MONITOR"
        const val ACTION_TEST_OVERLAY = "com.focusaudit.app.ACTION_TEST_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }

        fun previewOverlay(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_TEST_OVERLAY
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
