package com.focusaudit.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.focusaudit.app.data.local.dao.AppCategoryDao
import com.focusaudit.app.data.local.dao.ContextRuleDao
import com.focusaudit.app.data.local.dao.DailySummaryDao
import com.focusaudit.app.data.local.dao.PendingReportDao
import com.focusaudit.app.data.local.dao.UsageSessionDao
import com.focusaudit.app.data.local.entity.AppCategoryEntity
import com.focusaudit.app.data.local.entity.ContextRuleEntity
import com.focusaudit.app.data.local.entity.DailySummaryEntity
import com.focusaudit.app.data.local.entity.PendingReportEntity
import com.focusaudit.app.data.local.entity.UsageSessionEntity

@Database(
    entities = [
        AppCategoryEntity::class,
        UsageSessionEntity::class,
        DailySummaryEntity::class,
        ContextRuleEntity::class,
        PendingReportEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class FocusAuditDatabase : RoomDatabase() {
    abstract fun appCategoryDao(): AppCategoryDao
    abstract fun usageSessionDao(): UsageSessionDao
    abstract fun dailySummaryDao(): DailySummaryDao
    abstract fun contextRuleDao(): ContextRuleDao
    abstract fun pendingReportDao(): PendingReportDao

    companion object {
        @Volatile
        private var INSTANCE: FocusAuditDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE usage_sessions ADD COLUMN contextTag TEXT")
                db.execSQL("ALTER TABLE usage_sessions ADD COLUMN confidence REAL NOT NULL DEFAULT 0.55")
                db.execSQL("ALTER TABLE usage_sessions ADD COLUMN signalSource TEXT NOT NULL DEFAULT 'APP'")
                db.execSQL("ALTER TABLE daily_summaries ADD COLUMN reviewDurationMs INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS context_rules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        packagePattern TEXT NOT NULL,
                        matchType TEXT NOT NULL,
                        pattern TEXT NOT NULL,
                        targetCategory TEXT NOT NULL,
                        label TEXT,
                        isEnabled INTEGER NOT NULL,
                        isUserCreated INTEGER NOT NULL,
                        priority INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_context_rules_matchType_pattern ON context_rules(matchType, pattern)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_context_rules_packagePattern ON context_rules(packagePattern)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pending_reports (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dateKey TEXT NOT NULL,
                        payloadJson TEXT NOT NULL,
                        formattedText TEXT NOT NULL,
                        localFilePath TEXT,
                        webhookUrl TEXT,
                        status TEXT NOT NULL,
                        attempts INTEGER NOT NULL,
                        lastError TEXT,
                        createdAtMs INTEGER NOT NULL,
                        sentAtMs INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_pending_reports_dateKey ON pending_reports(dateKey)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_pending_reports_status ON pending_reports(status)"
                )
            }
        }

        fun getInstance(context: Context): FocusAuditDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FocusAuditDatabase::class.java,
                    "focus_audit.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
