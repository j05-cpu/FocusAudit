package com.focusaudit.app.data.repository

import com.focusaudit.app.data.model.AppCategory

object DefaultCategoryClassifier {

    private val workPackagesExact = setOf(
        "com.android.chrome",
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
        "org.telegram.messenger",
        "com.linkedin.android"
    )

    private val timepassPackagesExact = setOf(
        "com.instagram.android",
        "com.instagram.lite",
        "com.google.android.youtube",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.snapchat.android",
        "com.twitter.android",
        "com.reddit.frontpage",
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
        "com.ludo.king",
        "com.pinterest"
    )

    private val neutralPackagesExact = setOf(
        "com.android.settings",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.vivo.dialer",
        "com.android.contacts",
        "com.google.android.contacts",
        "com.google.android.apps.nbu.paisa.user", // GPay
        "com.phonepe.app",
        "net.one97.paytm",
        "in.org.npci.upiapp", // BHIM
        "com.dreamplug.androidapp", // CRED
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
        "mail", "chrome", "browser", "drive", "classroom", "coursera", "udemy",
        "duolingo", "kindle"
    )

    private val timepassKeywords = listOf(
        "instagram", "youtube", "reels", "shorts", "tiktok", "facebook",
        "snapchat", "reddit", "netflix", "hotstar", "primevideo", "game",
        "games", "gaming", "bgmi", "pubg", "freefire", "ludo", "candy",
        "clash", "moj", "josh", "sharechat", "meme", "twitch"
    )

    private val neutralKeywords = listOf(
        "settings", "dialer", "phone", "contacts", "upi", "paytm", "phonepe",
        "gpay", "paisa", "bhim", "bank", "camera", "clock", "alarm",
        "calculator", "launcher", "systemui", "permission", "gallery"
    )

    fun classify(packageName: String, appName: String): AppCategory {
        val pkg = packageName.lowercase()
        val name = appName.lowercase()

        if (pkg in neutralPackagesExact) return AppCategory.NEUTRAL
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
