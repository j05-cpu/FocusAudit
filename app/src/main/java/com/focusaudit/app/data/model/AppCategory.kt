package com.focusaudit.app.data.model

enum class AppCategory(val label: String, val shortLabel: String) {
    WORK("Work / Productive", "Kaam"),
    TIMEPASS("Timepass / Distracting", "Timepass"),
    REVIEW("Unclassified / Review", "Review"),
    NEUTRAL("Neutral", "Neutral");

    companion object {
        fun fromName(value: String?): AppCategory {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NEUTRAL
        }
    }
}
