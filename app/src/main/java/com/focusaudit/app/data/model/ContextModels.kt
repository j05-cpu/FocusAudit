package com.focusaudit.app.data.model

enum class ContextMatchType(val label: String) {
    DOMAIN("Domain"),
    KEYWORD("Keyword");

    companion object {
        fun fromName(value: String?): ContextMatchType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: KEYWORD
        }
    }
}

enum class SignalSource(val label: String) {
    APP("App"),
    DOMAIN("URL/Domain"),
    TITLE("Window Title"),
    NOTIFICATION("Notification"),
    CLIPBOARD("Clipboard"),
    SHARE("Share Intent"),
    MANUAL("Manual Override"),
    FLIP("Flipped Block");

    companion object {
        fun fromName(value: String?): SignalSource {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: APP
        }
    }
}

enum class ReportSyncStatus(val label: String) {
    QUEUED("Queued Offline"),
    EXPORTED_LOCAL("Saved Locally"),
    SENT("Delivered"),
    FAILED("Retry Pending");

    companion object {
        fun fromName(value: String?): ReportSyncStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: QUEUED
        }
    }
}

data class ContextSignal(
    val packageName: String,
    val appName: String,
    val domain: String? = null,
    val titleSnippet: String? = null,
    val notificationTag: String? = null,
    val clipboardTag: String? = null,
    val shareTag: String? = null,
    val source: SignalSource = SignalSource.APP,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ContextMatchResult(
    val category: AppCategory,
    val confidence: Float,
    val contextTag: String?,
    val signalSource: SignalSource,
    val matchedRuleId: Long? = null,
    val matchedRuleLabel: String? = null
)

data class ContextSummaryItem(
    val contextTag: String,
    val packageName: String,
    val appName: String,
    val category: AppCategory,
    val totalDurationMs: Long,
    val avgConfidence: Float,
    val sessionCount: Int
)
