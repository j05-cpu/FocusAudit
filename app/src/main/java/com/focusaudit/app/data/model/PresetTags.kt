package com.focusaudit.app.data.model

object PresetTags {
    val timepassReasons = listOf(
        "Bore ho raha hoon",
        "Thak gaya hoon / Stress",
        "Aadat se khul gaya",
        "Kaam ki research hai"
    )

    const val REASON_RESEARCH_RECLASSIFY = "Kaam ki research hai"

    val offlineWorkTags = listOf(
        "Field/Delivery Work",
        "Study/Reading",
        "Planning",
        "Other"
    )

    val workSessionReasons = listOf(
        "Client / Task Delivery",
        "Coding / Building",
        "Learning / Docs",
        "Planning / Admin",
        "Quick Reply"
    )

    val thresholdOptionsMinutes = listOf(5, 10, 15)

    fun verdictForScore(scorePercent: Int, hasTrackedData: Boolean): String {
        if (!hasTrackedData) {
            return "Aaj ka data abhi ban raha hai — phone use ya Offline Kaam start karo."
        }
        return when {
            scorePercent >= 80 -> "Solid din tha! Boss level focus 🔥"
            scorePercent >= 60 -> "Badhiya kaam! Thoda aur tight karo toh gold."
            scorePercent >= 40 -> "50-50 din raha — kaam hua, par timepass bhi chala."
            scorePercent >= 20 -> "Aaj Reels ne zyada time le liya — kal strong comeback!"
            else -> "Alarming din! Aaj mindless scrolling ne control le liya."
        }
    }
}
