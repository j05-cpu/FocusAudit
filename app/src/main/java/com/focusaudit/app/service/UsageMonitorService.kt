package com.focusaudit.app.service

import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.ContextSignal
import com.focusaudit.app.data.model.SignalSource
import com.focusaudit.app.util.ContextSanitizer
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
    private var activeContextTag: String? = null
    private var activeCategory: AppCategory = AppCategory.NEUTRAL
    private var activeConfidence: Float = 0.0f
    private var activeSignalSource: SignalSource = SignalSource.APP
    private var activeSessionId: Long? = null
    private var activeSessionStartMs: Long = 0L
    private var activeDateKey: String = TimeUtils.todayKey()

    private var continuousTimepassMs: Long = 0L
    private var lastTickMs: Long = 0L
    private var lastQueryMs: Long = 0L
    private var lastOverlayDismissedAtMs: Long = 0L

    /** Sticky manual override so mid-session flip isn't immediately reverted by rules. */
    private var stickyOverrideKey: String? = null
    private var stickyOverrideCategory: AppCategory? = null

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
            ACTION_OVERRIDE_CURRENT -> {
                val catName = intent.getStringExtra(EXTRA_OVERRIDE_CATEGORY)
                val overrideTag = intent.getStringExtra(EXTRA_OVERRIDE_CONTEXT)
                if (catName != null) {
                    val cat = AppCategory.fromName(catName)
                    serviceScope.launch {
                        handleManualOverride(cat, overrideTag)
                    }
                }
                return START_STICKY
            }
            ACTION_FLIP_LAST -> {
                serviceScope.launch {
                    handleFlipLastBlock()
                }
                return START_STICKY
            }
        }

        val app = application as FocusAuditApp
        val live = app.repository.liveState.value
        val notification = NotificationHelper.buildMonitorNotification(
            context = this,
            workMs = live.todayTotalKaamMs,
            timepassMs = live.todayTimepassMs,
            reviewMs = live.todayReviewMs,
            currentAppName = live.currentAppName,
            currentContextTag = live.currentContextTag,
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
            repository.ensureDefaultContextRulesSeeded()
            val initialSummary = repository.getSummaryOrCompute(TimeUtils.todayKey())
            repository.updateLiveState {
                it.copy(
                    todayWorkMs = initialSummary.workDurationMs,
                    todayOfflineMs = initialSummary.offlineDurationMs,
                    todayTimepassMs = initialSummary.timepassDurationMs,
                    todayReviewMs = initialSummary.reviewDurationMs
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
                        stickyOverrideKey = null
                        stickyOverrideCategory = null
                        val summary = repository.getSummaryOrCompute(todayKey)
                        repository.updateLiveState {
                            it.copy(
                                todayWorkMs = summary.workDurationMs,
                                todayOfflineMs = summary.offlineDurationMs,
                                todayTimepassMs = summary.timepassDurationMs,
                                todayReviewMs = summary.reviewDurationMs
                            )
                        }
                    }

                    val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                    if (!powerManager.isInteractive) {
                        finalizeActiveSession(now)
                        continuousTimepassMs = 0L
                        activePackage = null
                        activeAppName = "Screen Off"
                        activeContextTag = null
                        activeCategory = AppCategory.NEUTRAL
                        activeConfidence = 0.0f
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

                    val isOwnApp = detectedPkg == packageName
                    val appEntry = repository.getOrClassifyApp(detectedPkg)
                    val freshSignal = if (preferences.contextSignalsEnabled.value && !isOwnApp) {
                        ContextSignalBus.getFreshSignal(detectedPkg, now)
                    } else {
                        null
                    }

                    val evalSignal = freshSignal ?: ContextSignal(
                        packageName = detectedPkg,
                        appName = appEntry.appName,
                        source = SignalSource.APP,
                        timestampMs = now
                    )

                    val match = if (isOwnApp) {
                        null
                    } else {
                        repository.evaluateContext(evalSignal, appEntry)
                    }

                    val resolvedContextTag = match?.contextTag
                    val overrideKey = "$detectedPkg|${resolvedContextTag.orEmpty()}"
                    val useSticky = !isOwnApp &&
                        stickyOverrideCategory != null &&
                        (stickyOverrideKey == overrideKey ||
                            (resolvedContextTag == null && stickyOverrideKey?.startsWith("$detectedPkg|") == true))

                    val resolvedCategory = when {
                        isOwnApp -> AppCategory.NEUTRAL
                        useSticky -> stickyOverrideCategory!!
                        else -> match?.category ?: AppCategory.fromName(appEntry.category)
                    }
                    val resolvedConfidence = when {
                        isOwnApp -> 1.0f
                        useSticky -> 1.0f
                        else -> match?.confidence ?: 0.55f
                    }
                    val resolvedSource = when {
                        isOwnApp -> SignalSource.APP
                        useSticky -> SignalSource.MANUAL
                        else -> match?.signalSource ?: SignalSource.APP
                    }

                    val packageChanged = detectedPkg != activePackage
                    val categoryChangedMidSession = !packageChanged &&
                        !isOwnApp &&
                        activeSessionId != null &&
                        resolvedCategory != activeCategory

                    val contextChangedSignificantly = !packageChanged &&
                        !isOwnApp &&
                        activeSessionId != null &&
                        !resolvedContextTag.isNullOrBlank() &&
                        resolvedContextTag != activeContextTag &&
                        resolvedCategory == activeCategory

                    if (packageChanged || categoryChangedMidSession) {
                        // Close previous segment cleanly so prior Kaam/Timepass minutes stay intact!
                        finalizeActiveSession(now)

                        if (packageChanged) {
                            stickyOverrideKey = null
                            stickyOverrideCategory = null
                        }

                        if (resolvedCategory != AppCategory.TIMEPASS && !isOwnApp) {
                            continuousTimepassMs = 0L
                        }

                        activePackage = detectedPkg
                        activeAppName = appEntry.appName
                        activeContextTag = resolvedContextTag
                        activeCategory = resolvedCategory
                        activeConfidence = resolvedConfidence
                        activeSignalSource = resolvedSource
                        activeSessionStartMs = now

                        if (!isOwnApp) {
                            val workReason = if (resolvedCategory == AppCategory.WORK) {
                                preferences.activeWorkReason.value ?: match?.matchedRuleLabel
                            } else {
                                match?.matchedRuleLabel
                            }
                            activeSessionId = repository.createSession(
                                packageName = detectedPkg,
                                appName = appEntry.appName,
                                category = resolvedCategory,
                                startTimeMs = now,
                                reasonTag = workReason,
                                contextTag = resolvedContextTag,
                                confidence = resolvedConfidence,
                                signalSource = resolvedSource
                            )
                        } else {
                            activeSessionId = null
                        }
                    } else if (contextChangedSignificantly) {
                        // Update active segment's context label & confidence without fragmenting if category stayed same
                        activeContextTag = resolvedContextTag
                        activeConfidence = resolvedConfidence
                        activeSignalSource = resolvedSource
                        activeSessionId?.let { sid ->
                            repository.updateSessionContext(sid, resolvedContextTag, resolvedConfidence, resolvedSource)
                            repository.updateSessionProgress(sid, now)
                        }
                    } else {
                        activeCategory = resolvedCategory
                        activeAppName = appEntry.appName
                        activeConfidence = resolvedConfidence
                        activeSignalSource = resolvedSource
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
                            val labelWithCtx = activeContextTag?.let { "${activeAppName} ($it)" } ?: activeAppName
                            if (triggeredSessionId != null) {
                                repository.recordInterruption(triggeredSessionId)
                            }
                            continuousTimepassMs = 0L

                            overlayManager.showInterruption(
                                appName = labelWithCtx,
                                minutes = thresholdMinutes,
                                onReasonSelected = { reason, reclassifyAsWork ->
                                    lastOverlayDismissedAtMs = System.currentTimeMillis()
                                    serviceScope.launch {
                                        if (triggeredSessionId != null) {
                                            if (reclassifyAsWork) {
                                                stickyOverrideKey = "${activePackage.orEmpty()}|${activeContextTag.orEmpty()}"
                                                stickyOverrideCategory = AppCategory.WORK
                                                activeCategory = AppCategory.WORK
                                                activeConfidence = 1.0f
                                                activeSignalSource = SignalSource.MANUAL
                                                repository.reclassifySessionAsWork(
                                                    triggeredSessionId,
                                                    reason,
                                                    SignalSource.MANUAL
                                                )
                                            } else {
                                                repository.tagSessionReason(triggeredSessionId, reason)
                                            }
                                        }
                                        refreshLiveTotals(repository)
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

    /**
     * Mid-session manual flip ("Mark as Kaam" / "Mark as Timepass").
     * Closes the current segment at `now` so prior minutes remain untouched,
     * then immediately opens a new segment in the requested bucket!
     */
    private suspend fun handleManualOverride(newCategory: AppCategory, overrideContextTag: String?) {
        val app = application as FocusAuditApp
        val repo = app.repository
        val now = System.currentTimeMillis()

        val targetPkg = activePackage ?: repo.liveState.value.currentPackage
        if (targetPkg == null || targetPkg == packageName) {
            // Fall back to flipping the latest meaningful recorded block
            repo.flipLastBlock()
            return
        }

        val appName = activeAppName.takeIf { it != "Idle" && it != "Screen Off" }
            ?: repo.resolveAppName(targetPkg)
        val cleanCtx = ContextSanitizer.sanitizeContextTag(overrideContextTag ?: activeContextTag)

        // Close current block at `now` preserving earlier minutes in their original category
        finalizeActiveSession(now)

        stickyOverrideKey = "$targetPkg|${cleanCtx.orEmpty()}"
        stickyOverrideCategory = newCategory
        activePackage = targetPkg
        activeAppName = appName
        activeContextTag = cleanCtx
        activeCategory = newCategory
        activeConfidence = 1.0f
        activeSignalSource = SignalSource.MANUAL
        activeSessionStartMs = now
        continuousTimepassMs = 0L

        activeSessionId = repo.createSession(
            packageName = targetPkg,
            appName = appName,
            category = newCategory,
            startTimeMs = now,
            reasonTag = "Manual: ${newCategory.shortLabel}",
            contextTag = cleanCtx,
            confidence = 1.0f,
            signalSource = SignalSource.MANUAL
        )

        repo.updateLiveState {
            it.copy(
                lastOverrideMessage = "Switched ${cleanCtx ?: appName} → ${newCategory.shortLabel} (prior minutes saved)"
            )
        }
        updateNotificationAndState(repo, app.preferences, now, 0L)
    }

    private suspend fun handleFlipLastBlock() {
        val app = application as FocusAuditApp
        val repo = app.repository
        val flipped = repo.flipLastBlock()
        if (flipped != null) {
            val newCat = AppCategory.fromName(flipped.category)
            if (flipped.id == activeSessionId) {
                activeCategory = newCat
                activeConfidence = 1.0f
                activeSignalSource = SignalSource.FLIP
                stickyOverrideKey = "${flipped.packageName}|${flipped.contextTag.orEmpty()}"
                stickyOverrideCategory = newCat
                if (newCat != AppCategory.TIMEPASS) continuousTimepassMs = 0L
            }
        }
        val now = System.currentTimeMillis()
        val elapsed = if (activeSessionStartMs > 0L) now - activeSessionStartMs else 0L
        updateNotificationAndState(repo, app.preferences, now, elapsed)
    }

    private suspend fun refreshLiveTotals(repository: com.focusaudit.app.data.repository.FocusAuditRepository) {
        val s = repository.getSummaryOrCompute(TimeUtils.todayKey())
        repository.updateLiveState {
            it.copy(
                currentCategory = activeCategory,
                currentContextTag = activeContextTag,
                currentConfidence = activeConfidence,
                currentSignalSource = activeSignalSource,
                todayWorkMs = s.workDurationMs,
                todayOfflineMs = s.offlineDurationMs,
                todayTimepassMs = s.timepassDurationMs,
                todayReviewMs = s.reviewDurationMs
            )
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
        val liveReviewMs = summary.reviewDurationMs

        repository.updateLiveState {
            it.copy(
                isServiceRunning = true,
                currentPackage = activePackage,
                currentAppName = activeAppName,
                currentContextTag = activeContextTag,
                currentCategory = activeCategory,
                currentConfidence = activeConfidence,
                currentSignalSource = activeSignalSource,
                currentSessionId = activeSessionId,
                currentSessionElapsedMs = sessionElapsedMs,
                continuousTimepassMs = continuousTimepassMs,
                todayWorkMs = summary.workDurationMs,
                todayOfflineMs = summary.offlineDurationMs,
                todayTimepassMs = summary.timepassDurationMs,
                todayReviewMs = summary.reviewDurationMs
            )
        }

        val notification = NotificationHelper.buildMonitorNotification(
            context = this,
            workMs = liveWorkMs,
            timepassMs = liveTimepassMs,
            reviewMs = liveReviewMs,
            currentAppName = activeAppName,
            currentContextTag = activeContextTag,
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
            appName = "Chrome (pinterest.com)",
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
                currentContextTag = null,
                currentCategory = AppCategory.NEUTRAL,
                currentConfidence = 0.0f,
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
        const val ACTION_OVERRIDE_CURRENT = "com.focusaudit.app.ACTION_OVERRIDE_CURRENT"
        const val ACTION_FLIP_LAST = "com.focusaudit.app.ACTION_FLIP_LAST"

        const val EXTRA_OVERRIDE_CATEGORY = "extra_override_category"
        const val EXTRA_OVERRIDE_CONTEXT = "extra_override_context"

        fun start(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_START
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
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
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun overrideCurrent(context: Context, category: AppCategory, contextTag: String? = null) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_OVERRIDE_CURRENT
                putExtra(EXTRA_OVERRIDE_CATEGORY, category.name)
                if (contextTag != null) putExtra(EXTRA_OVERRIDE_CONTEXT, contextTag)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun flipLastBlock(context: Context) {
            val intent = Intent(context, UsageMonitorService::class.java).apply {
                action = ACTION_FLIP_LAST
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }
    }
}
