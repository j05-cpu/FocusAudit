package com.focusaudit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusaudit.app.data.local.entity.ContextRuleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContextRuleDao {
    @Query("SELECT * FROM context_rules ORDER BY isUserCreated DESC, priority DESC, pattern ASC")
    fun observeAll(): Flow<List<ContextRuleEntity>>

    @Query("SELECT * FROM context_rules WHERE isEnabled = 1 ORDER BY isUserCreated DESC, priority DESC")
    suspend fun getEnabledRules(): List<ContextRuleEntity>

    @Query("SELECT COUNT(*) FROM context_rules")
    suspend fun count(): Int

    @Query(
        "SELECT * FROM context_rules WHERE packagePattern = :packagePattern AND matchType = :matchType AND LOWER(pattern) = LOWER(:pattern) LIMIT 1"
    )
    suspend fun findExact(packagePattern: String, matchType: String, pattern: String): ContextRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: ContextRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(rules: List<ContextRuleEntity>)

    @Query("UPDATE context_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Delete
    suspend fun delete(rule: ContextRuleEntity)

    @Query("DELETE FROM context_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}
