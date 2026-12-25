package com.focusaudit.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.util.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DailyReportReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val app = appContext as FocusAuditApp

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val todayKey = TimeUtils.todayKey()
                val forceTest = intent?.getBooleanExtra(EXTRA_FORCE_TEST, false) == true

                if (forceTest || app.preferences.getLastReportNotifiedDate() != todayKey) {
                    val summary = app.repository.getSummaryOrCompute(todayKey)
                    // Always queue + locally export the EOD report first (offline-first)
                    app.repository.queueEndOfDayReport(todayKey)
                    if (app.preferences.getWebhookUrl().isNotBlank()) {
                        DailyReportScheduler.enqueueReportSync(appContext)
                    }

                    NotificationHelper.showNightReportNotification(
                        context = appContext,
                        score = summary.productivityScore,
                        workMs = summary.totalKaamMs,
                        timepassMs = summary.timepassDurationMs,
                        reviewMs = summary.reviewDurationMs,
                        verdict = summary.verdict
                    )
                    if (!forceTest) {
                        app.preferences.setLastReportNotifiedDate(todayKey)
                    }
                }
            } finally {
                DailyReportScheduler.scheduleExactAlarm(appContext)
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_FORCE_TEST = "force_test"
    }
}
