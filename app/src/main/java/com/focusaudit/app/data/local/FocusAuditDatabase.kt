package com.focusaudit.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.focusaudit.app.data.local.dao.AppCategoryDao
import com.focusaudit.app.data.local.dao.DailySummaryDao
import com.focusaudit.app.data.local.dao.UsageSessionDao
import com.focusaudit.app.data.local.entity.AppCategoryEntity
import com.focusaudit.app.data.local.entity.DailySummaryEntity
import com.focusaudit.app.data.local.entity.UsageSessionEntity

@Database(
    entities = [
        AppCategoryEntity::class,
        UsageSessionEntity::class,
        DailySummaryEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FocusAuditDatabase : RoomDatabase() {
    abstract fun appCategoryDao(): AppCategoryDao
    abstract fun usageSessionDao(): UsageSessionDao
    abstract fun dailySummaryDao(): DailySummaryDao

    companion object {
        @Volatile
        private var INSTANCE: FocusAuditDatabase? = null

        fun getInstance(context: Context): FocusAuditDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusAuditDatabase::class.java,
                    "focus_audit.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
