package com.focusaudit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_summaries")
data class DailySummaryEntity(
    @PrimaryKey
    val dateKey: String,
    val workDurationMs: Long = 0L,
    val offlineDurationMs: Long = 0L,
    val timepassDurationMs: Long = 0L,
    val reviewDurationMs: Long = 0L,
    val neutralDurationMs: Long = 0L,
    val productivityScore: Int = 0,
    val verdict: String = "",
    val topTimepassApp: String? = null,
    val topWorkApp: String? = null,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val totalKaamMs: Long
        get() = workDurationMs + offlineDurationMs
}
