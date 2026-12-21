package com.focusaudit.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeUtils {
    private fun dateKeyFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun displayDateFormat() = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
    private fun shortDayFormat() = SimpleDateFormat("EEE", Locale.getDefault())

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        return dateKeyFormat().format(Date(nowMs))
    }

    fun formatDisplayDate(dateKey: String): String {
        return runCatching {
            val date = dateKeyFormat().parse(dateKey) ?: return dateKey
            displayDateFormat().format(date)
        }.getOrDefault(dateKey)
    }

    fun formatShortDay(dateKey: String): String {
        return runCatching {
            val date = dateKeyFormat().parse(dateKey) ?: return dateKey
            shortDayFormat().format(date)
        }.getOrDefault(dateKey)
    }

    fun lastNDaysKeys(days: Int = 7, nowMs: Long = System.currentTimeMillis()): List<String> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val fmt = dateKeyFormat()
        val result = mutableListOf<String>()
        for (i in 0 until days) {
            result.add(fmt.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return result
    }

    fun startOfDayMs(nowMs: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            minutes > 0 -> "${minutes}m"
            else -> "${seconds}s"
        }
    }

    fun formatDurationCompact(durationMs: Long): String {
        val totalMinutes = (durationMs.coerceAtLeast(0L)) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatTimerClock(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatMinutes(durationMs: Long): Int {
        return ((durationMs.coerceAtLeast(0L)) / 60_000L).toInt()
    }
}
