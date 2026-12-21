package com.focusaudit.app

import android.app.Application
import com.focusaudit.app.data.local.FocusAuditDatabase
import com.focusaudit.app.data.local.PreferencesManager
import com.focusaudit.app.data.repository.FocusAuditRepository
import com.focusaudit.app.service.DailyReportScheduler
import com.focusaudit.app.service.NotificationHelper

class FocusAuditApp : Application() {
    lateinit var database: FocusAuditDatabase
        private set

    lateinit var preferences: PreferencesManager
        private set

    lateinit var repository: FocusAuditRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = FocusAuditDatabase.getInstance(this)
        preferences = PreferencesManager(this)
        repository = FocusAuditRepository(this, database, preferences)

        NotificationHelper.ensureChannels(this)
        DailyReportScheduler.scheduleDailyReport(this)
    }
}
