package com.focusaudit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusaudit.app.data.model.AppCategory

@Entity(
    tableName = "usage_sessions",
    indices = [
        Index(value = ["dateKey"]),
        Index(value = ["dateKey", "category"]),
        Index(value = ["packageName"])
    ]
)
data class UsageSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateKey: String,
    val packageName: String,
    val appName: String,
    val category: String = AppCategory.NEUTRAL.name,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationMs: Long,
    val reasonTag: String? = null,
    val isOffline: Boolean = false,
    val offlineTag: String? = null,
    val wasReclassified: Boolean = false,
    val interruptionCount: Int = 0
)
