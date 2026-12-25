package com.focusaudit.app.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.model.ContextSignal
import com.focusaudit.app.data.model.SignalSource
import com.focusaudit.app.data.repository.DefaultCategoryClassifier
import com.focusaudit.app.util.ContextSanitizer

/**
 * Optional NotificationListenerService that inspects only mixed/browser notifications
 * in memory to extract a sanitized domain or topic keyword.
 * Never persists raw notification bodies, OTPs, or private messages.
 */
class ContextNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val app = application as? FocusAuditApp ?: return
        if (!app.preferences.contextSignalsEnabled.value) return

        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return
        if (!DefaultCategoryClassifier.isMixedContextApp(pkg)) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val combined = listOfNotNull(title, subText).joinToString(" ")
        if (combined.isBlank() || ContextSanitizer.isLikelySensitive(combined)) return

        val domain = ContextSanitizer.extractDomain(combined)
        val safeTag = domain ?: ContextSanitizer.sanitizeSnippet(title, 48) ?: return

        ContextSignalBus.publish(
            ContextSignal(
                packageName = pkg,
                appName = app.repository.resolveAppName(pkg),
                domain = domain,
                notificationTag = safeTag,
                source = SignalSource.NOTIFICATION,
                timestampMs = System.currentTimeMillis()
            )
        )
    }
}
