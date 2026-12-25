package com.focusaudit.app.util

import com.focusaudit.app.data.local.entity.DailySummaryEntity
import com.focusaudit.app.data.model.ContextSummaryItem
import com.focusaudit.app.data.repository.BreakdownItem
import org.json.JSONArray
import org.json.JSONObject

object ReportFormatter {

    fun formatShareableReport(
        dateKey: String,
        summary: DailySummaryEntity,
        workBreakdown: List<BreakdownItem>,
        timepassBreakdown: List<BreakdownItem>,
        reviewBreakdown: List<BreakdownItem> = emptyList(),
        topContexts: List<ContextSummaryItem> = emptyList(),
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
        if (summary.reviewDurationMs > 0L) {
            appendLine("Unclassified / Review: ${TimeUtils.formatDurationCompact(summary.reviewDurationMs)}")
        }
        appendLine("Productivity Score: ${summary.productivityScore}%")
        appendLine("Verdict: ${summary.verdict}")
        if (streakDays > 0) {
            appendLine("Focus Streak: $streakDays day${if (streakDays == 1) "" else "s"}")
        }
        appendLine()

        if (topContexts.isNotEmpty()) {
            appendLine("TOP DOMAINS / CONTEXTS:")
            topContexts.take(6).forEach { ctx ->
                val confPct = (ctx.avgConfidence * 100).toInt()
                appendLine(
                    "  • ${ctx.contextTag} [${ctx.category.shortLabel}]: ${TimeUtils.formatDurationCompact(ctx.totalDurationMs)} (${confPct}% conf)"
                )
            }
            appendLine()
        }

        appendLine("KISPE & KYUN — KAAM:")
        if (workBreakdown.isEmpty()) {
            appendLine("  • Koi Kaam session record nahi hua")
        } else {
            workBreakdown.forEach { item ->
                val ctx = if (item.contextTags.isEmpty()) "" else " {${item.contextTags.joinToString(", ")}}"
                val reasons = if (item.reasons.isEmpty()) "" else " (${item.reasons.joinToString(", ")})"
                val tag = if (item.isOffline) " [Offline]" else ""
                appendLine("  • ${item.label}$tag: ${TimeUtils.formatDurationCompact(item.totalDurationMs)}$ctx$reasons")
            }
        }
        appendLine()

        appendLine("KISPE & KYUN — TIMEPASS:")
        if (timepassBreakdown.isEmpty()) {
            appendLine("  • Zero Timepass! Respect 🙌")
        } else {
            timepassBreakdown.forEach { item ->
                val ctx = if (item.contextTags.isEmpty()) "" else " {${item.contextTags.joinToString(", ")}}"
                val reasons = if (item.reasons.isEmpty()) "" else " (${item.reasons.joinToString(", ")})"
                appendLine("  • ${item.label}: ${TimeUtils.formatDurationCompact(item.totalDurationMs)}$ctx$reasons")
            }
        }

        if (reviewBreakdown.isNotEmpty()) {
            appendLine()
            appendLine("UNCLASSIFIED / REVIEW:")
            reviewBreakdown.forEach { item ->
                val ctx = if (item.contextTags.isEmpty()) "" else " {${item.contextTags.joinToString(", ")}}"
                appendLine("  • ${item.label}: ${TimeUtils.formatDurationCompact(item.totalDurationMs)}$ctx")
            }
        }

        appendLine()
        appendLine("Tracked offline-first with FocusAudit.")
    }.trim()

    fun formatReportJson(
        dateKey: String,
        summary: DailySummaryEntity,
        workBreakdown: List<BreakdownItem>,
        timepassBreakdown: List<BreakdownItem>,
        reviewBreakdown: List<BreakdownItem>,
        topContexts: List<ContextSummaryItem>,
        streakDays: Int
    ): String {
        val root = JSONObject()
        root.put("app", "FocusAudit")
        root.put("dateKey", dateKey)
        root.put("generatedAtMs", System.currentTimeMillis())
        root.put("workDurationMs", summary.workDurationMs)
        root.put("offlineDurationMs", summary.offlineDurationMs)
        root.put("totalKaamMs", summary.totalKaamMs)
        root.put("timepassDurationMs", summary.timepassDurationMs)
        root.put("reviewDurationMs", summary.reviewDurationMs)
        root.put("neutralDurationMs", summary.neutralDurationMs)
        root.put("productivityScore", summary.productivityScore)
        root.put("verdict", summary.verdict)
        root.put("streakDays", streakDays)

        fun JSONArray.addBreakdown(items: List<BreakdownItem>) {
            items.forEach { item ->
                val obj = JSONObject()
                obj.put("label", item.label)
                obj.put("packageName", item.packageName)
                obj.put("isOffline", item.isOffline)
                obj.put("durationMs", item.totalDurationMs)
                obj.put("sessionCount", item.sessionCount)
                obj.put("avgConfidence", item.avgConfidence.toDouble())
                obj.put("contextTags", JSONArray(item.contextTags))
                obj.put("reasons", JSONArray(item.reasons))
                put(obj)
            }
        }

        root.put("kaam", JSONArray().apply { addBreakdown(workBreakdown) })
        root.put("timepass", JSONArray().apply { addBreakdown(timepassBreakdown) })
        root.put("review", JSONArray().apply { addBreakdown(reviewBreakdown) })

        val contextsArr = JSONArray()
        topContexts.forEach { ctx ->
            contextsArr.put(
                JSONObject().apply {
                    put("contextTag", ctx.contextTag)
                    put("appName", ctx.appName)
                    put("packageName", ctx.packageName)
                    put("category", ctx.category.name)
                    put("durationMs", ctx.totalDurationMs)
                    put("avgConfidence", ctx.avgConfidence.toDouble())
                    put("sessionCount", ctx.sessionCount)
                }
            )
        }
        root.put("topContexts", contextsArr)
        return root.toString(2)
    }
}
