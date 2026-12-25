package com.focusaudit.app.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.model.ReportSyncStatus
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Offline-first EOD report delivery worker.
 * Runs ONLY when network is connected (via WorkManager Constraints) and Doze allows.
 * Uses pure Android/JDK HttpURLConnection — zero third-party HTTP libraries or trackers.
 */
class ReportSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as FocusAuditApp
        val repo = app.repository
        val pending = repo.getPendingReportsForSync()
        if (pending.isEmpty()) return Result.success()

        var needsRetry = false
        for (report in pending) {
            val targetUrl = report.webhookUrl?.takeIf { it.isNotBlank() }
                ?: app.preferences.getWebhookUrl().takeIf { it.isNotBlank() }

            if (targetUrl == null || (!targetUrl.startsWith("https://", true) && !targetUrl.startsWith("http://", true))) {
                // No webhook configured — keep safely stored locally as EXPORTED_LOCAL
                repo.updatePendingReport(
                    report.copy(
                        status = ReportSyncStatus.EXPORTED_LOCAL.name,
                        lastError = null
                    )
                )
                continue
            }

            val attemptCount = report.attempts + 1
            val postOutcome = runCatching { postJson(targetUrl, report.payloadJson) }
            val code = postOutcome.getOrNull()

            if (code != null && code in 200..299) {
                repo.updatePendingReport(
                    report.copy(
                        webhookUrl = targetUrl,
                        status = ReportSyncStatus.SENT.name,
                        attempts = attemptCount,
                        lastError = null,
                        sentAtMs = System.currentTimeMillis()
                    )
                )
            } else {
                val errorText = postOutcome.exceptionOrNull()?.message
                    ?: "HTTP ${code ?: "error"}"
                repo.updatePendingReport(
                    report.copy(
                        webhookUrl = targetUrl,
                        status = ReportSyncStatus.FAILED.name,
                        attempts = attemptCount,
                        lastError = errorText.take(160)
                    )
                )
                if (attemptCount < 5) {
                    needsRetry = true
                }
            }
        }

        return if (needsRetry) Result.retry() else Result.success()
    }

    private fun postJson(urlString: String, payloadJson: String): Int {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 10_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("User-Agent", "FocusAudit-Android/1.0")
        }
        return try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payloadJson)
                writer.flush()
            }
            connection.responseCode
        } finally {
            connection.disconnect()
        }
    }
}
