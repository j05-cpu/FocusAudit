package com.focusaudit.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.model.AppCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles one-tap actions directly from the persistent FocusAudit notification:
 * - Mark as Kaam (mid-session split & switch)
 * - Mark as Timepass (mid-session split & switch)
 * - Flip Last Block (toggle most recent block Kaam <-> Timepass)
 */
class MonitorActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as FocusAuditApp

        when (action) {
            ACTION_MARK_WORK -> {
                UsageMonitorService.overrideCurrent(context, AppCategory.WORK)
            }
            ACTION_MARK_TIMEPASS -> {
                UsageMonitorService.overrideCurrent(context, AppCategory.TIMEPASS)
            }
            ACTION_FLIP_LAST_BLOCK -> {
                if (app.repository.liveState.value.isServiceRunning) {
                    UsageMonitorService.flipLastBlock(context)
                } else {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            app.repository.flipLastBlock()
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_MARK_WORK = "com.focusaudit.app.NOTIF_MARK_WORK"
        const val ACTION_MARK_TIMEPASS = "com.focusaudit.app.NOTIF_MARK_TIMEPASS"
        const val ACTION_FLIP_LAST_BLOCK = "com.focusaudit.app.NOTIF_FLIP_LAST_BLOCK"
    }
}
