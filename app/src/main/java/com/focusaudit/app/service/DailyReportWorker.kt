package com.focusaudit.app.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.local.PreferencesManager
import com.focusaudit.app.util.TimeUtils
import java.util.Calendar

class DailyReportWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as FocusAuditApp
        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val isPastReportTime = hour > PreferencesManager.REPORT_HOUR ||
            (hour == PreferencesManager.REPORT_HOUR && minute >= PreferencesManager.REPORT_MINUTE)

        val todayKey = TimeUtils.todayKey()
        val alreadySent = app.preferences.getLastReportNotifiedDate() == todayKey

        if (isPastReportTime && !alreadySent) {
            val summary = app.repository.getSummaryOrCompute(todayKey)
            app.repository.queueEndOfDayReport(todayKey)
            if (app.preferences.getWebhookUrl().isNotBlank()) {
                DailyReportScheduler.enqueueReportSync(applicationContext)
            }
            NotificationHelper.showNightReportNotification(
                context = applicationContext,
                score = summary.productivityScore,
                workMs = summary.totalKaamMs,
                timepassMs = summary.timepassDurationMs,
                reviewMs = summary.reviewDurationMs,
                verdict = summary.verdict
            )
            app.preferences.setLastReportNotifiedDate(todayKey)
        } else if (app.preferences.getWebhookUrl().isNotBlank()) {
            // Drain any previously queued offline reports once connected
            DailyReportScheduler.enqueueReportSync(applicationContext)
        }

        DailyReportScheduler.scheduleExactAlarm(applicationContext)
        return Result.success()
    }
}
