package com.focusaudit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.focusaudit.app.data.local.entity.UsageSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UsageSessionDao {
    @Query("SELECT * FROM usage_sessions WHERE dateKey = :dateKey ORDER BY startTimeMs DESC")
    fun observeByDate(dateKey: String): Flow<List<UsageSessionEntity>>

    @Query("SELECT * FROM usage_sessions WHERE dateKey = :dateKey ORDER BY startTimeMs DESC")
    suspend fun getByDate(dateKey: String): List<UsageSessionEntity>

    @Query("SELECT * FROM usage_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): UsageSessionEntity?

    @Query("SELECT * FROM usage_sessions WHERE dateKey = :dateKey AND isOffline = 0 ORDER BY endTimeMs DESC LIMIT 10")
    suspend fun getLatestAppSessions(dateKey: String): List<UsageSessionEntity>

    @Insert
    suspend fun insert(session: UsageSessionEntity): Long

    @Update
    suspend fun update(session: UsageSessionEntity)

    @Query("UPDATE usage_sessions SET reasonTag = :reasonTag WHERE id = :sessionId")
    suspend fun updateReason(sessionId: Long, reasonTag: String)

    @Query(
        "UPDATE usage_sessions SET category = :newCategory, reasonTag = :reasonTag, wasReclassified = 1, confidence = :confidence, signalSource = :signalSource WHERE id = :sessionId"
    )
    suspend fun reclassifySession(
        sessionId: Long,
        newCategory: String,
        reasonTag: String,
        confidence: Float = 1.0f,
        signalSource: String = "MANUAL"
    )

    @Query(
        "UPDATE usage_sessions SET contextTag = :contextTag, confidence = :confidence, signalSource = :signalSource WHERE id = :sessionId"
    )
    suspend fun updateContextMetadata(
        sessionId: Long,
        contextTag: String?,
        confidence: Float,
        signalSource: String
    )

    @Query("UPDATE usage_sessions SET interruptionCount = interruptionCount + 1 WHERE id = :sessionId")
    suspend fun incrementInterruption(sessionId: Long)

    @Query("DELETE FROM usage_sessions WHERE id = :sessionId")
    suspend fun deleteById(sessionId: Long)

    @Query("DELETE FROM usage_sessions")
    suspend fun deleteAll()
}
