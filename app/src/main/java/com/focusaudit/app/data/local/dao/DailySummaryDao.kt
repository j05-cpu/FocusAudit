package com.focusaudit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusaudit.app.data.local.entity.DailySummaryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySummaryDao {
    @Query("SELECT * FROM daily_summaries WHERE dateKey = :dateKey LIMIT 1")
    fun observeByDate(dateKey: String): Flow<DailySummaryEntity?>

    @Query("SELECT * FROM daily_summaries WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(dateKey: String): DailySummaryEntity?

    @Query("SELECT * FROM daily_summaries ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecent(limit: Int = 7): Flow<List<DailySummaryEntity>>

    @Query("SELECT * FROM daily_summaries ORDER BY dateKey DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 30): List<DailySummaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(summary: DailySummaryEntity)

    @Query("DELETE FROM daily_summaries")
    suspend fun deleteAll()
}
