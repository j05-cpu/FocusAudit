package com.focusaudit.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveOfflineSession(
    val startTimeMs: Long,
    val tag: String,
    val reason: String?
)

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("focus_audit_prefs", Context.MODE_PRIVATE)

    private val _thresholdMinutes = MutableStateFlow(prefs.getInt(KEY_THRESHOLD_MINUTES, 10))
    val thresholdMinutes: StateFlow<Int> = _thresholdMinutes.asStateFlow()

    private val _monitoringEnabled = MutableStateFlow(prefs.getBoolean(KEY_MONITORING_ENABLED, true))
    val monitoringEnabled: StateFlow<Boolean> = _monitoringEnabled.asStateFlow()

    private val _onboardingDone = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_DONE, false))
    val onboardingDone: StateFlow<Boolean> = _onboardingDone.asStateFlow()

    private val _activeOffline = MutableStateFlow(loadOfflineSession())
    val activeOffline: StateFlow<ActiveOfflineSession?> = _activeOffline.asStateFlow()

    private val _activeWorkReason = MutableStateFlow(prefs.getString(KEY_ACTIVE_WORK_REASON, null))
    val activeWorkReason: StateFlow<String?> = _activeWorkReason.asStateFlow()

    private val _lastReportNotifiedDate = MutableStateFlow(prefs.getString(KEY_LAST_REPORT_DATE, null))
    val lastReportNotifiedDate: StateFlow<String?> = _lastReportNotifiedDate.asStateFlow()

    private val _webhookUrl = MutableStateFlow(prefs.getString(KEY_WEBHOOK_URL, "") ?: "")
    val webhookUrl: StateFlow<String> = _webhookUrl.asStateFlow()

    private val _contextSignalsEnabled = MutableStateFlow(prefs.getBoolean(KEY_CONTEXT_SIGNALS_ENABLED, true))
    val contextSignalsEnabled: StateFlow<Boolean> = _contextSignalsEnabled.asStateFlow()

    fun setThresholdMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        prefs.edit().putInt(KEY_THRESHOLD_MINUTES, clamped).apply()
        _thresholdMinutes.value = clamped
    }

    fun setMonitoringEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MONITORING_ENABLED, enabled).apply()
        _monitoringEnabled.value = enabled
    }

    fun setOnboardingDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
        _onboardingDone.value = done
    }

    fun startOfflineSession(tag: String, reason: String?) {
        val now = System.currentTimeMillis()
        prefs.edit()
            .putLong(KEY_OFFLINE_START_MS, now)
            .putString(KEY_OFFLINE_TAG, tag)
            .putString(KEY_OFFLINE_REASON, reason?.takeIf { it.isNotBlank() })
            .apply()
        _activeOffline.value = ActiveOfflineSession(now, tag, reason?.takeIf { it.isNotBlank() })
    }

    fun clearOfflineSession(): ActiveOfflineSession? {
        val current = loadOfflineSession()
        prefs.edit()
            .remove(KEY_OFFLINE_START_MS)
            .remove(KEY_OFFLINE_TAG)
            .remove(KEY_OFFLINE_REASON)
            .apply()
        _activeOffline.value = null
        return current
    }

    fun setActiveWorkReason(reason: String?) {
        val cleaned = reason?.takeIf { it.isNotBlank() }
        prefs.edit().putString(KEY_ACTIVE_WORK_REASON, cleaned).apply()
        _activeWorkReason.value = cleaned
    }

    fun getLastReportNotifiedDate(): String? = prefs.getString(KEY_LAST_REPORT_DATE, null)

    fun setLastReportNotifiedDate(dateKey: String) {
        prefs.edit().putString(KEY_LAST_REPORT_DATE, dateKey).apply()
        _lastReportNotifiedDate.value = dateKey
    }

    fun setWebhookUrl(url: String) {
        val cleaned = url.trim()
        prefs.edit().putString(KEY_WEBHOOK_URL, cleaned).apply()
        _webhookUrl.value = cleaned
    }

    fun getWebhookUrl(): String = prefs.getString(KEY_WEBHOOK_URL, "")?.trim().orEmpty()

    fun setContextSignalsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CONTEXT_SIGNALS_ENABLED, enabled).apply()
        _contextSignalsEnabled.value = enabled
    }

    private fun loadOfflineSession(): ActiveOfflineSession? {
        val start = prefs.getLong(KEY_OFFLINE_START_MS, 0L)
        if (start <= 0L) return null
        val tag = prefs.getString(KEY_OFFLINE_TAG, "Other") ?: "Other"
        val reason = prefs.getString(KEY_OFFLINE_REASON, null)
        return ActiveOfflineSession(start, tag, reason)
    }

    companion object {
        private const val KEY_THRESHOLD_MINUTES = "threshold_minutes"
        private const val KEY_MONITORING_ENABLED = "monitoring_enabled"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_OFFLINE_START_MS = "offline_start_ms"
        private const val KEY_OFFLINE_TAG = "offline_tag"
        private const val KEY_OFFLINE_REASON = "offline_reason"
        private const val KEY_ACTIVE_WORK_REASON = "active_work_reason"
        private const val KEY_LAST_REPORT_DATE = "last_report_notified_date"
        private const val KEY_WEBHOOK_URL = "report_webhook_url"
        private const val KEY_CONTEXT_SIGNALS_ENABLED = "context_signals_enabled"

        const val REPORT_HOUR = 21
        const val REPORT_MINUTE = 30
    }
}
