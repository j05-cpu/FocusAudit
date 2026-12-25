package com.focusaudit.app.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.focusaudit.app.FocusAuditApp
import com.focusaudit.app.data.model.ContextSignal
import com.focusaudit.app.data.model.SignalSource
import com.focusaudit.app.data.repository.DefaultCategoryClassifier
import com.focusaudit.app.util.ContextSanitizer

/**
 * Optional, privacy-first AccessibilityService that extracts ONLY:
 * - Browser URL bar domain (e.g. "github.com", stripping path/query/tokens)
 * - Short sanitized window/board title for mixed apps (e.g. Pinterest, YouTube)
 *
 * Guardrails:
 * - Strictly ignores non-mixed/banking/password apps
 * - Never reads node.isPassword or generic editable form inputs
 * - Throttled to at most once every 1.5s to preserve battery
 */
class ContextAccessibilityService : AccessibilityService() {

    private var lastEmitMs: Long = 0L
    private var lastSignature: String = ""

    private val urlBarIds = listOf(
        "url_bar",
        "location_bar_edit_text",
        "search_box_text",
        "mozac_browser_toolbar_url_view",
        "address_bar",
        "omnibox_text_field",
        "url_field"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val app = application as? FocusAuditApp ?: return
        if (!app.preferences.contextSignalsEnabled.value) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (!DefaultCategoryClassifier.isMixedContextApp(pkg)) return

        val now = System.currentTimeMillis()
        if ((now - lastEmitMs) < THROTTLE_MS) return

        val root = runCatching { rootInActiveWindow }.getOrNull()
        var domain: String? = null
        var titleSnippet: String? = null

        try {
            // 1. Check browser URL bar only by explicit view resource IDs
            if (root != null && DefaultCategoryClassifier.isBrowser(pkg)) {
                domain = extractBrowserDomain(root, pkg)
            }

            // 2. Check window title / non-password heading for mixed apps (e.g. Pinterest board / YouTube title)
            val eventTitle = event.text?.firstOrNull()?.toString()
            titleSnippet = ContextSanitizer.sanitizeSnippet(eventTitle)
            if (titleSnippet == null && root != null) {
                titleSnippet = extractSafeTitle(root)
            }
        } finally {
            runCatching {
                @Suppress("DEPRECATION")
                root?.recycle()
            }
        }

        if (domain == null && titleSnippet == null) return

        val sig = "$pkg|${domain.orEmpty()}|${titleSnippet.orEmpty()}"
        if (sig == lastSignature && (now - lastEmitMs) < 10_000L) return

        lastEmitMs = now
        lastSignature = sig

        ContextSignalBus.publish(
            ContextSignal(
                packageName = pkg,
                appName = app.repository.resolveAppName(pkg),
                domain = domain,
                titleSnippet = titleSnippet,
                source = if (domain != null) SignalSource.DOMAIN else SignalSource.TITLE,
                timestampMs = now
            )
        )
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun extractBrowserDomain(root: AccessibilityNodeInfo, pkg: String): String? {
        for (idSuffix in urlBarIds) {
            val nodes = runCatching {
                root.findAccessibilityNodeInfosByViewId("$pkg:id/$idSuffix")
            }.getOrNull() ?: continue

            for (node in nodes) {
                try {
                    if (node.isPassword) continue
                    val raw = node.text?.toString()
                    if (!raw.isNullOrBlank() && !ContextSanitizer.isLikelySensitive(raw)) {
                        val domain = ContextSanitizer.extractDomain(raw)
                        if (domain != null) return domain
                    }
                } finally {
                    runCatching {
                        @Suppress("DEPRECATION")
                        node.recycle()
                    }
                }
            }
        }
        return null
    }

    private fun extractSafeTitle(node: AccessibilityNodeInfo, depth: Int = 0): String? {
        if (depth > 3) return null
        if (node.isPassword || node.isEditable) return null

        val cls = node.className?.toString().orEmpty()
        if (cls.contains("TextView", ignoreCase = true)) {
            val text = node.text?.toString()
            val sanitized = ContextSanitizer.sanitizeSnippet(text, 64)
            if (sanitized != null && sanitized.length >= 6) {
                return sanitized
            }
        }

        val count = node.childCount.coerceAtMost(8)
        for (i in 0 until count) {
            val child = node.getChild(i) ?: continue
            try {
                val found = extractSafeTitle(child, depth + 1)
                if (found != null) return found
            } finally {
                runCatching {
                    @Suppress("DEPRECATION")
                    child.recycle()
                }
            }
        }
        return null
    }

    companion object {
        private const val THROTTLE_MS = 1_500L
    }
}
