package com.focusaudit.app.ui.viewmodel

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.local.ActiveOfflineSession
import com.focusaudit.app.data.local.entity.AppCategoryEntity
import com.focusaudit.app.data.local.entity.ContextRuleEntity
import com.focusaudit.app.data.local.entity.DailySummaryEntity
import com.focusaudit.app.data.local.entity.PendingReportEntity
import com.focusaudit.app.data.local.entity.UsageSessionEntity
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.ContextMatchType
import com.focusaudit.app.data.model.ContextSignal
import com.focusaudit.app.data.model.ContextSummaryItem
import com.focusaudit.app.data.model.PresetTags
import com.focusaudit.app.data.model.SignalSource
import com.focusaudit.app.data.repository.BreakdownItem
import com.focusaudit.app.data.repository.DayHistoryItem
import com.focusaudit.app.data.repository.LiveTrackingState
import com.focusaudit.app.service.ContextSignalBus
import com.focusaudit.app.service.DailyReportReceiver
import com.focusaudit.app.service.DailyReportScheduler
import com.focusaudit.app.service.UsageMonitorService
import com.focusaudit.app.util.ContextSanitizer
import com.focusaudit.app.util.PermissionStatus
import com.focusaudit.app.util.PermissionUtils
import com.focusaudit.app.util.ReportFormatter
import com.focusaudit.app.util.TimeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ReportUiState(
    val dateKey: String = TimeUtils.todayKey(),
    val summary: DailySummaryEntity = DailySummaryEntity(
        dateKey = TimeUtils.todayKey(),
        verdict = PresetTags.verdictForScore(0, false)
    ),
    val workBreakdown: List<BreakdownItem> = emptyList(),
    val timepassBreakdown: List<BreakdownItem> = emptyList(),
    val reviewBreakdown: List<BreakdownItem> = emptyList(),
    val topContexts: List<ContextSummaryItem> = emptyList(),
    val history7Days: List<DayHistoryItem> = emptyList(),
    val streakDays: Int = 0
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FocusAuditApp
    private val repo = app.repository
    private val prefs = app.preferences

    private val _todayKey = MutableStateFlow(TimeUtils.todayKey())
    val todayKey: StateFlow<String> = _todayKey.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionUtils.checkAll(application))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _offlineElapsedMs = MutableStateFlow(0L)
    val offlineElapsedMs: StateFlow<Long> = _offlineElapsedMs.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    val liveState: StateFlow<LiveTrackingState> = repo.liveState
    val thresholdMinutes: StateFlow<Int> = prefs.thresholdMinutes
    val monitoringEnabled: StateFlow<Boolean> = prefs.monitoringEnabled
    val onboardingDone: StateFlow<Boolean> = prefs.onboardingDone
    val activeOffline: StateFlow<ActiveOfflineSession?> = prefs.activeOffline
    val activeWorkReason: StateFlow<String?> = prefs.activeWorkReason
    val webhookUrl: StateFlow<String> = prefs.webhookUrl
    val contextSignalsEnabled: StateFlow<Boolean> = prefs.contextSignalsEnabled

    val appCategories: StateFlow<List<AppCategoryEntity>> = repo.observeAppCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contextRules: StateFlow<List<ContextRuleEntity>> = repo.observeContextRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingReports: StateFlow<List<PendingReportEntity>> = repo.observePendingReports(14)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySessions: StateFlow<List<UsageSessionEntity>> =
        repo.observeSessionsForDate(TimeUtils.todayKey())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportState: StateFlow<ReportUiState> = combine(
        repo.observeSessionsForDate(TimeUtils.todayKey()),
        repo.observeSummaryForDate(TimeUtils.todayKey()),
        repo.observeRecentSummaries(30),
        _offlineElapsedMs
    ) { sessions, summaryOrNull, recentSummaries, offlineElapsed ->
        val dateKey = TimeUtils.todayKey()
        val baseSummary = summaryOrNull ?: DailySummaryEntity(
            dateKey = dateKey,
            verdict = PresetTags.verdictForScore(0, false)
        )
        val liveTotalOffline = baseSummary.offlineDurationMs + offlineElapsed
        val totalKaam = baseSummary.workDurationMs + liveTotalOffline
        val denom = totalKaam + baseSummary.timepassDurationMs
        val hasData = (denom + baseSummary.reviewDurationMs) > 0L
        val score = if (denom > 0L) ((totalKaam * 100.0) / denom).toInt().coerceIn(0, 100) else 0
        val effectiveSummary = baseSummary.copy(
            offlineDurationMs = liveTotalOffline,
            productivityScore = score,
            verdict = PresetTags.verdictForScore(score, hasData)
        )

        val workList = repo.buildBreakdown(sessions, AppCategory.WORK)
        val timepassList = repo.buildBreakdown(sessions, AppCategory.TIMEPASS)
        val reviewList = repo.buildBreakdown(sessions, AppCategory.REVIEW)
        val topContexts = repo.buildTopContexts(sessions)
        val (history, streak) = repo.computeHistoryAndStreak(recentSummaries, effectiveSummary)

        ReportUiState(
            dateKey = dateKey,
            summary = effectiveSummary,
            workBreakdown = workList,
            timepassBreakdown = timepassList,
            reviewBreakdown = reviewList,
            topContexts = topContexts,
            history7Days = history,
            streakDays = streak
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ReportUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureDefaultContextRulesSeeded()
            repo.syncInstalledApps()
            repo.recomputeDailySummary(TimeUtils.todayKey())
            ensureServiceIfReady()
        }
        viewModelScope.launch {
            while (true) {
                val active = prefs.activeOffline.value
                _offlineElapsedMs.value = if (active != null) {
                    (System.currentTimeMillis() - active.startTimeMs).coerceAtLeast(0L)
                } else {
                    0L
                }
                val currentKey = TimeUtils.todayKey()
                if (_todayKey.value != currentKey) {
                    _todayKey.value = currentKey
                }
                delay(1000L)
            }
        }
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun refreshPermissions() {
        val status = PermissionUtils.checkAll(app)
        _permissions.value = status
        if (status.usageAccess && prefs.monitoringEnabled.value) {
            UsageMonitorService.start(app)
        }
    }

    fun completeOnboarding() {
        prefs.setOnboardingDone(true)
        refreshPermissions()
        DailyReportScheduler.scheduleDailyReport(app)
    }

    fun ensureServiceIfReady() {
        if (prefs.monitoringEnabled.value && PermissionUtils.hasUsageAccess(app)) {
            UsageMonitorService.start(app)
        }
    }

    fun setMonitoringEnabled(enabled: Boolean) {
        prefs.setMonitoringEnabled(enabled)
        if (enabled && PermissionUtils.hasUsageAccess(app)) {
            UsageMonitorService.start(app)
        } else {
            UsageMonitorService.stop(app)
        }
    }

    fun setThresholdMinutes(minutes: Int) {
        prefs.setThresholdMinutes(minutes)
    }

    fun setContextSignalsEnabled(enabled: Boolean) {
        prefs.setContextSignalsEnabled(enabled)
    }

    fun setWebhookUrl(url: String) {
        prefs.setWebhookUrl(url)
        if (url.trim().isNotEmpty()) {
            DailyReportScheduler.enqueueReportSync(app)
        }
    }

    fun setAppCategory(entity: AppCategoryEntity, newCategory: AppCategory) {
        viewModelScope.launch {
            repo.setAppCategory(entity.packageName, entity.appName, newCategory)
        }
    }

    fun addContextRule(
        packagePattern: String,
        matchType: ContextMatchType,
        pattern: String,
        category: AppCategory,
        label: String? = null
    ) {
        viewModelScope.launch {
            val savedId = repo.addOrUpdateRule(packagePattern, matchType, pattern, category, label)
            _statusBannerMessage.value = if (savedId != null) {
                "Rule saved: $pattern → ${category.shortLabel}"
            } else {
                "Valid domain ya keyword enter karein."
            }
        }
    }

    fun toggleRuleEnabled(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch {
            repo.setRuleEnabled(ruleId, enabled)
        }
    }

    fun deleteRule(ruleId: Long) {
        viewModelScope.launch {
            repo.deleteRule(ruleId)
        }
    }

    fun markCurrentAs(category: AppCategory, contextTag: String? = null) {
        val live = repo.liveState.value
        val activeTag = contextTag ?: live.currentContextTag
        if (live.isServiceRunning) {
            UsageMonitorService.overrideCurrent(app, category, activeTag)
            _statusBannerMessage.value = "Switched to ${category.shortLabel} (prior minutes saved)"
        } else {
            viewModelScope.launch {
                val flipped = repo.flipLastBlock()
                _statusBannerMessage.value = if (flipped != null) {
                    "Updated ${flipped.contextTag ?: flipped.appName} → ${AppCategory.fromName(flipped.category).shortLabel}"
                } else {
                    "Koi active session nahi mila."
                }
            }
        }
    }

    fun flipLastBlock() {
        val live = repo.liveState.value
        if (live.isServiceRunning) {
            UsageMonitorService.flipLastBlock(app)
            _statusBannerMessage.value = "Last block flipped cleanly!"
        } else {
            viewModelScope.launch {
                val flipped = repo.flipLastBlock()
                _statusBannerMessage.value = if (flipped != null) {
                    "Flipped ${flipped.contextTag ?: flipped.appName} → ${AppCategory.fromName(flipped.category).shortLabel}"
                } else {
                    "Flip karne ke liye abhi koi session nahi hai."
                }
            }
        }
    }

    /**
     * Privacy-safe, user-triggered clipboard tag read (never polls silently in background).
     */
    fun readClipboardContext() {
        val cm = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val raw = runCatching {
            cm.primaryClip?.getItemAt(0)?.coerceToText(app)?.toString()
        }.getOrNull()

        if (raw.isNullOrBlank()) {
            _statusBannerMessage.value = "Clipboard khali hai."
            return
        }
        if (ContextSanitizer.isLikelySensitive(raw)) {
            _statusBannerMessage.value = "Sensitive text skipped (privacy guardrail)."
            return
        }

        val domain = ContextSanitizer.extractDomain(raw)
        val tag = domain ?: ContextSanitizer.sanitizeSnippet(raw, 48)
        if (tag == null) {
            _statusBannerMessage.value = "Clipboard mein koi clean domain/keyword nahi mila."
            return
        }

        val targetPkg = repo.liveState.value.currentPackage ?: "com.android.chrome"
        ContextSignalBus.publish(
            ContextSignal(
                packageName = targetPkg,
                appName = repo.resolveAppName(targetPkg),
                domain = domain,
                clipboardTag = tag,
                source = SignalSource.CLIPBOARD
            )
        )
        viewModelScope.launch {
            val appEntry = repo.getOrClassifyApp(targetPkg)
            val result = repo.evaluateContext(
                ContextSignal(
                    packageName = targetPkg,
                    appName = appEntry.appName,
                    domain = domain,
                    clipboardTag = tag,
                    source = SignalSource.CLIPBOARD
                ),
                appEntry
            )
            _statusBannerMessage.value = "Context tag: ${result.contextTag ?: tag} → ${result.category.shortLabel} (${(result.confidence * 100).toInt()}%)"
        }
    }

    fun syncAppsNow() {
        viewModelScope.launch {
            repo.syncInstalledApps()
        }
    }

    fun startOfflineKaam(tag: String, reason: String?) {
        viewModelScope.launch {
            repo.startOfflineKaam(tag, reason)
            _offlineElapsedMs.value = 0L
        }
    }

    fun stopOfflineKaam() {
        viewModelScope.launch {
            repo.stopOfflineKaam()
            _offlineElapsedMs.value = 0L
        }
    }

    fun setActiveWorkReason(reason: String?) {
        prefs.setActiveWorkReason(reason)
        val currentId = repo.liveState.value.currentSessionId
        val currentCat = repo.liveState.value.currentCategory
        if (currentId != null && currentCat == AppCategory.WORK && !reason.isNullOrBlank()) {
            viewModelScope.launch {
                repo.tagSessionReason(currentId, reason)
            }
        }
    }

    fun tagSessionReason(sessionId: Long, reason: String, reclassifyToWork: Boolean = false) {
        viewModelScope.launch {
            if (reclassifyToWork) {
                repo.reclassifySessionAsWork(sessionId, reason)
            } else {
                repo.tagSessionReason(sessionId, reason)
            }
        }
    }

    fun queueAndExportReportNow() {
        viewModelScope.launch {
            val queued = repo.queueEndOfDayReport(TimeUtils.todayKey())
            if (prefs.getWebhookUrl().isNotBlank()) {
                DailyReportScheduler.enqueueReportSync(app)
                _statusBannerMessage.value = "Report queued — auto-sync jab network milega."
            } else {
                _statusBannerMessage.value = "Report locally exported (${queued.dateKey})."
            }
        }
    }

    fun retryPendingSync() {
        if (prefs.getWebhookUrl().isBlank()) {
            _statusBannerMessage.value = "Settings mein Webhook URL set karein auto-send ke liye."
            return
        }
        DailyReportScheduler.enqueueReportSync(app)
        _statusBannerMessage.value = "Sync worker scheduled (network connected hone par bhejega)."
    }

    fun previewOverlay() {
        UsageMonitorService.previewOverlay(app)
    }

    fun triggerTestNightReport() {
        val intent = Intent(app, DailyReportReceiver::class.java).apply {
            putExtra(DailyReportReceiver.EXTRA_FORCE_TEST, true)
        }
        app.sendBroadcast(intent)
    }

    fun buildShareableReportText(): String {
        val state = reportState.value
        return ReportFormatter.formatShareableReport(
            dateKey = state.dateKey,
            summary = state.summary,
            workBreakdown = state.workBreakdown,
            timepassBreakdown = state.timepassBreakdown,
            reviewBreakdown = state.reviewBreakdown,
            topContexts = state.topContexts,
            streakDays = state.streakDays
        )
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repo.clearAllHistory()
        }
    }
}
