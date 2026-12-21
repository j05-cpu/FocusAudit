package com.focusaudit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.focusaudit.app.data.local.entity.AppCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppCategoryDao {
    @Query("SELECT * FROM app_categories ORDER BY appName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AppCategoryEntity>>

    @Query("SELECT * FROM app_categories ORDER BY appName COLLATE NOCASE ASC")
    suspend fun getAll(): List<AppCategoryEntity>

    @Query("SELECT * FROM app_categories WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<AppCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppCategoryEntity)

    @Query("UPDATE app_categories SET category = :category, isUserOverride = 1 WHERE packageName = :packageName")
    suspend fun updateCategory(packageName: String, category: String)
}
