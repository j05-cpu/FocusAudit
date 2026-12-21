package com.focusaudit.app.util

import com.focusaudit.app.data.local.entity.DailySummaryEntity
import com.focusaudit.app.data.repository.BreakdownItem

object ReportFormatter {

    fun formatShareableReport(
        dateKey: String,
        summary: DailySummaryEntity,
        workBreakdown: List<BreakdownItem>,
        timepassBreakdown: List<BreakdownItem>,
        streakDays: Int
    ): String = buildString {
        val displayDate = TimeUtils.formatDisplayDate(dateKey)
        appendLine("FocusAudit — Daily Night Report")
        appendLine("Date: $displayDate")
        appendLine("────────────────────────")
        appendLine("Total Kaam: ${TimeUtils.formatDurationCompact(summary.totalKaamMs)}")
        if (summary.offlineDurationMs > 0L) {
            appendLine("  • Phone Work: ${TimeUtils.formatDurationCompact(summary.workDurationMs)}")
            appendLine("  • Offline Kaam: ${TimeUtils.formatDurationCompact(summary.offlineDurationMs)}")
        }
        appendLine("Total Timepass: ${TimeUtils.formatDurationCompact(summary.timepassDurationMs)}")
        appendLine("Productivity Score: ${summary.productivityScore}%")
        appendLine("Verdict: ${summary.verdict}")
        if (streakDays > 0) {
            appendLine("Focus Streak: $streakDays day${if (streakDays == 1) "" else "s"}")
        }
        appendLine()

        appendLine("KISPE & KYUN — KAAM:")
        if (workBreakdown.isEmpty()) {
            appendLine("  • Koi Kaam session record nahi hua")
        } else {
            workBreakdown.forEach { item ->
                val reasons = if (item.reasons.isEmpty()) "" else " (${item.reasons.joinToString(", ")})"
                val tag = if (item.isOffline) " [Offline]" else ""
                appendLine("  • ${item.label}$tag: ${TimeUtils.formatDurationCompact(item.totalDurationMs)}$reasons")
            }
        }
        appendLine()

        appendLine("KISPE & KYUN — TIMEPASS:")
        if (timepassBreakdown.isEmpty()) {
            appendLine("  • Zero Timepass! Respect 🙌")
        } else {
            timepassBreakdown.forEach { item ->
                val reasons = if (item.reasons.isEmpty()) "" else " (${item.reasons.joinToString(", ")})"
                appendLine("  • ${item.label}: ${TimeUtils.formatDurationCompact(item.totalDurationMs)}$reasons")
            }
        }
        appendLine()
        appendLine("Tracked 100% offline with FocusAudit.")
    }.trim()
}
