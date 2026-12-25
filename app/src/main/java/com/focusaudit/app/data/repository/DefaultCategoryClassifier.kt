package com.focusaudit.app.data.repository

import com.focusaudit.app.data.model.AppCategory
import java.util.Locale

object DefaultCategoryClassifier {

    /**
     * Browsers and mixed-purpose apps whose real Kaam vs Timepass value
     * depends on active domain/title/board/keyword context instead of static package name.
     */
    val browserPackages = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "org.mozilla.firefox",
        "org.mozilla.focus",
        "com.microsoft.emmx",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.sec.android.app.sbrowser",
        "com.duckduckgo.mobile.android",
        "com.kiwibrowser.browser",
        "com.vivaldi.browser",
        "com.vivo.browser"
    )

    val mixedContextPackages = browserPackages + setOf(
        "com.pinterest",
        "com.google.android.youtube",
        "com.reddit.frontpage",
        "com.twitter.android",
        "com.linkedin.android",
        "org.telegram.messenger",
        "com.whatsapp",
        "com.whatsapp.w4b"
    )

    private val workPackagesExact = setOf(
        "com.termux",
        "com.github.android",
        "com.google.android.keep",
        "notion.id",
        "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.apps.docs.editors.slides",
        "com.google.android.gm",
        "com.microsoft.office.word",
        "com.microsoft.office.excel",
        "com.microsoft.office.outlook",
        "com.microsoft.teams",
        "com.slack",
        "com.todoist",
        "com.ticktick.task",
        "com.adobe.reader",
        "com.google.android.calendar",
        "com.openai.chatgpt",
        "com.anthropic.claude",
        "com.google.android.apps.bard",
        "com.figma.mirror"
    )

    private val timepassPackagesExact = setOf(
        "com.instagram.android",
        "com.instagram.lite",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.snapchat.android",
        "com.zhiliaoapp.musically",
        "in.mohalla.sharechat",
        "in.mohalla.video",
        "com.eterno.shortvideos",
        "com.netflix.mediaclient",
        "in.startv.hotstar",
        "com.amazon.avod.thirdpartyclient",
        "com.jio.media.ondemand",
        "com.mxtech.videoplayer.ad",
        "com.pubg.imobile",
        "com.dts.freefireth",
        "com.dts.freefiremax",
        "com.supercell.clashofclans",
        "com.supercell.clashroyale",
        "com.king.candycrushsaga",
        "com.ludo.king"
    )

    private val neutralPackagesExact = setOf(
        "com.android.settings",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.vivo.dialer",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.google.android.apps.nbu.paisa.user",
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp",
        "com.dreamplug.androidapp",
        "com.android.camera",
        "com.android.camera2",
        "com.vivo.camera",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.google.android.calculator",
        "com.android.calculator2",
        "com.google.android.apps.maps",
        "com.focusaudit.app"
    )

    private val workKeywords = listOf(
        "termux", "github", "antigravity", "notes", "keep", "notion", "docs",
        "sheets", "slides", "office", "pdf", "editor", "studio", "code",
        "terminal", "calendar", "task", "todo", "jira", "slack", "teams",
        "mail", "drive", "classroom", "coursera", "udemy", "duolingo", "kindle", "figma"
    )

    private val browserKeywords = listOf(
        "chrome", "browser", "firefox", "brave", "edge", "safari", "opera", "duckduckgo"
    )

    private val timepassKeywords = listOf(
        "instagram", "reels", "shorts", "tiktok", "facebook",
        "snapchat", "netflix", "hotstar", "primevideo", "game",
        "games", "gaming", "bgmi", "pubg", "freefire", "ludo", "candy",
        "clash", "moj", "josh", "sharechat", "meme", "twitch"
    )

    private val neutralKeywords = listOf(
        "settings", "dialer", "phone", "contacts", "upi", "paytm", "phonepe",
        "gpay", "paisa", "bhim", "bank", "camera", "clock", "alarm",
        "calculator", "launcher", "systemui", "permission", "gallery"
    )

    fun isBrowser(packageName: String, appName: String = ""): Boolean {
        val pkg = packageName.lowercase(Locale.US)
        val name = appName.lowercase(Locale.US)
        return pkg in browserPackages || browserKeywords.any { pkg.contains(it) || name.contains(it) }
    }

    fun isMixedContextApp(packageName: String, appName: String = ""): Boolean {
        val pkg = packageName.lowercase(Locale.US)
        val name = appName.lowercase(Locale.US)
        return pkg in mixedContextPackages ||
            isBrowser(pkg, name) ||
            name.contains("pinterest") ||
            name.contains("youtube") ||
            name.contains("reddit")
    }

    fun classify(packageName: String, appName: String): AppCategory {
        val pkg = packageName.lowercase(Locale.US)
        val name = appName.lowercase(Locale.US)

        if (pkg in neutralPackagesExact) return AppCategory.NEUTRAL
        // Browsers & mixed apps are NOT locked into Kaam/Neutral statically
        if (isMixedContextApp(pkg, name)) return AppCategory.REVIEW
        if (pkg in timepassPackagesExact) return AppCategory.TIMEPASS
        if (pkg in workPackagesExact) return AppCategory.WORK

        if (timepassKeywords.any { pkg.contains(it) || name.contains(it) }) {
            return AppCategory.TIMEPASS
        }
        if (workKeywords.any { pkg.contains(it) || name.contains(it) }) {
            return AppCategory.WORK
        }
        if (neutralKeywords.any { pkg.contains(it) || name.contains(it) }) {
            return AppCategory.NEUTRAL
        }

        return AppCategory.NEUTRAL
    }
}
