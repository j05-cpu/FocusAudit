package com.focusaudit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.focusaudit.app.data.local.entity.PendingReportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingReportDao {
    @Query("SELECT * FROM pending_reports ORDER BY createdAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 14): Flow<List<PendingReportEntity>>

    @Query("SELECT * FROM pending_reports WHERE status IN ('QUEUED', 'FAILED') ORDER BY createdAtMs ASC")
    suspend fun getPendingForSync(): List<PendingReportEntity>

    @Query("SELECT * FROM pending_reports WHERE dateKey = :dateKey ORDER BY createdAtMs DESC LIMIT 1")
    suspend fun getLatestForDate(dateKey: String): PendingReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(report: PendingReportEntity): Long

    @Update
    suspend fun update(report: PendingReportEntity)

    @Query("DELETE FROM pending_reports")
    suspend fun deleteAll()
}
