package com.focusaudit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusaudit.app.data.model.ReportSyncStatus

@Entity(
    tableName = "pending_reports",
    indices = [
        Index(value = ["dateKey"]),
        Index(value = ["status"])
    ]
)
data class PendingReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateKey: String,
    val payloadJson: String,
    val formattedText: String,
    val localFilePath: String? = null,
    val webhookUrl: String? = null,
    val status: String = ReportSyncStatus.QUEUED.name,
    val attempts: Int = 0,
    val lastError: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val sentAtMs: Long? = null
)
