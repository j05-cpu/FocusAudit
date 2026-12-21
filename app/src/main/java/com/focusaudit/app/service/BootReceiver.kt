package com.focusaudit.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.util.PermissionUtils

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context.applicationContext as FocusAuditApp
            DailyReportScheduler.scheduleDailyReport(context)
            if (app.preferences.monitoringEnabled.value && PermissionUtils.hasUsageAccess(context)) {
                UsageMonitorService.start(context)
            }
        }
    }
}
