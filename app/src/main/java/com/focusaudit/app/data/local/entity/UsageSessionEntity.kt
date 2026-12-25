package com.focusaudit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.SignalSource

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
    val interruptionCount: Int = 0,
    /** Sanitized domain, board label, or matched keyword tag (never sensitive text). */
    val contextTag: String? = null,
    /** Confidence score between 0.0 and 1.0 for this segment's classification. */
    val confidence: Float = 0.55f,
    /** Signal source that produced this segment's classification. */
    val signalSource: String = SignalSource.APP.name
)
