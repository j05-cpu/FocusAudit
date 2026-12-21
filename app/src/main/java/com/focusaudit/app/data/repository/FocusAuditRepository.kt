package com.focusaudit.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.focusaudit.app.data.local.FocusAuditDatabase
import com.focusaudit.app.data.local.PreferencesManager
import com.focusaudit.app.data.local.entity.AppCategoryEntity
import com.focusaudit.app.data.local.entity.DailySummaryEntity
import com.focusaudit.app.data.local.entity.UsageSessionEntity
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.PresetTags
import com.focusaudit.app.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class LiveTrackingState(
    val isServiceRunning: Boolean = false,
    val currentPackage: String? = null,
    val currentAppName: String = "Idle",
    val currentCategory: AppCategory = AppCategory.NEUTRAL,
    val currentSessionId: Long? = null,
    val currentSessionElapsedMs: Long = 0L,
    val continuousTimepassMs: Long = 0L,
    val todayWorkMs: Long = 0L,
    val todayOfflineMs: Long = 0L,
    val todayTimepassMs: Long = 0L
) {
    val todayTotalKaamMs: Long
        get() = todayWorkMs + todayOfflineMs
}

data class BreakdownItem(
    val key: String,
    val label: String,
    val packageName: String,
    val isOffline: Boolean,
    val totalDurationMs: Long,
    val sessionCount: Int,
    val reasons: List<String>,
    val wasReclassifiedCount: Int
)

data class DayHistoryItem(
    val dateKey: String,
    val dayLabel: String,
    val workMs: Long,
    val offlineMs: Long,
    val timepassMs: Long,
    val score: Int,
    val hasData: Boolean
) {
    val totalKaamMs: Long get() = workMs + offlineMs
}

class FocusAuditRepository(
    private val context: Context,
    private val database: FocusAuditDatabase,
    val preferences: PreferencesManager
) {
    private val appCategoryDao = database.appCategoryDao()
    private val usageSessionDao = database.usageSessionDao()
    private val dailySummaryDao = database.dailySummaryDao()

    private val _liveState = MutableStateFlow(LiveTrackingState())
    val liveState: StateFlow<LiveTrackingState> = _liveState.asStateFlow()

    fun updateLiveState(transform: (LiveTrackingState) -> LiveTrackingState) {
        _liveState.value = transform(_liveState.value)
    }

    fun observeAppCategories(): Flow<List<AppCategoryEntity>> = appCategoryDao.observeAll()

    fun observeSessionsForDate(dateKey: String): Flow<List<UsageSessionEntity>> =
        usageSessionDao.observeByDate(dateKey)

    fun observeSummaryForDate(dateKey: String): Flow<DailySummaryEntity?> =
        dailySummaryDao.observeByDate(dateKey)

    fun observeRecentSummaries(limit: Int = 7): Flow<List<DailySummaryEntity>> =
        dailySummaryDao.observeRecent(limit)

    suspend fun syncInstalledApps() = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = runCatching {
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())

        val entities = resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(pkg)
                val category = DefaultCategoryClassifier.classify(pkg, label)
                AppCategoryEntity(
                    packageName = pkg,
                    appName = label,
                    category = category.name,
                    isUserOverride = false
                )
            }
            .distinctBy { it.packageName }

        if (entities.isNotEmpty()) {
            appCategoryDao.insertAllIgnore(entities)
        }
    }

    suspend fun getOrClassifyApp(packageName: String): AppCategoryEntity =
        withContext(Dispatchers.IO) {
            val existing = appCategoryDao.getByPackage(packageName)
            if (existing != null) return@withContext existing

            val label = resolveAppName(packageName)
            val category = DefaultCategoryClassifier.classify(packageName, label)
            val entity = AppCategoryEntity(
                packageName = packageName,
                appName = label,
                category = category.name,
                isUserOverride = false
            )
            appCategoryDao.upsert(entity)
            entity
        }

    fun resolveAppName(packageName: String): String {
        return runCatching {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(appInfo).toString()
        }.getOrDefault(packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    suspend fun setAppCategory(packageName: String, appName: String, category: AppCategory) =
        withContext(Dispatchers.IO) {
            appCategoryDao.upsert(
                AppCategoryEntity(
                    packageName = packageName,
                    appName = appName,
                    category = category.name,
                    isUserOverride = true
                )
            )
        }

    suspend fun createSession(
        packageName: String,
        appName: String,
        category: AppCategory,
        startTimeMs: Long,
        reasonTag: String? = null,
        isOffline: Boolean = false,
        offlineTag: String? = null
    ): Long = withContext(Dispatchers.IO) {
        val dateKey = TimeUtils.todayKey(startTimeMs)
        val id = usageSessionDao.insert(
            UsageSessionEntity(
                dateKey = dateKey,
                packageName = packageName,
                appName = appName,
                category = category.name,
                startTimeMs = startTimeMs,
                endTimeMs = startTimeMs,
                durationMs = 0L,
                reasonTag = reasonTag,
                isOffline = isOffline,
                offlineTag = offlineTag
            )
        )
        id
    }

    suspend fun updateSessionProgress(sessionId: Long, endTimeMs: Long) =
        withContext(Dispatchers.IO) {
            val session = usageSessionDao.getById(sessionId) ?: return@withContext
            val duration = (endTimeMs - session.startTimeMs).coerceAtLeast(0L)
            usageSessionDao.update(
                session.copy(
                    endTimeMs = endTimeMs,
                    durationMs = duration
                )
            )
            recomputeDailySummary(session.dateKey)
        }

    suspend fun tagSessionReason(sessionId: Long, reason: String) = withContext(Dispatchers.IO) {
        val session = usageSessionDao.getById(sessionId) ?: return@withContext
        usageSessionDao.updateReason(sessionId, reason)
        recomputeDailySummary(session.dateKey)
    }

    suspend fun reclassifySessionAsWork(sessionId: Long, reason: String) =
        withContext(Dispatchers.IO) {
            val session = usageSessionDao.getById(sessionId) ?: return@withContext
            usageSessionDao.reclassifySession(sessionId, AppCategory.WORK.name, reason)
            recomputeDailySummary(session.dateKey)
        }

    suspend fun recordInterruption(sessionId: Long) = withContext(Dispatchers.IO) {
        usageSessionDao.incrementInterruption(sessionId)
    }

    suspend fun startOfflineKaam(tag: String, reason: String?) {
        preferences.startOfflineSession(tag, reason)
    }

    suspend fun stopOfflineKaam(): Long? = withContext(Dispatchers.IO) {
        val active = preferences.clearOfflineSession() ?: return@withContext null
        val endMs = System.currentTimeMillis()
        val duration = (endMs - active.startTimeMs).coerceAtLeast(1000L)
        val dateKey = TimeUtils.todayKey(active.startTimeMs)
        val id = usageSessionDao.insert(
            UsageSessionEntity(
                dateKey = dateKey,
                packageName = "offline:${active.tag.lowercase().replace("/", "_").replace(" ", "_")}",
                appName = active.tag,
                category = AppCategory.WORK.name,
                startTimeMs = active.startTimeMs,
                endTimeMs = endMs,
                durationMs = duration,
                reasonTag = active.reason ?: active.tag,
                isOffline = true,
                offlineTag = active.tag
            )
        )
        recomputeDailySummary(dateKey)
        // Also update live summary totals
        val summary = getSummaryOrCompute(dateKey)
        updateLiveState {
            it.copy(
                todayWorkMs = summary.workDurationMs,
                todayOfflineMs = summary.offlineDurationMs,
                todayTimepassMs = summary.timepassDurationMs
            )
        }
        id
    }

    suspend fun recomputeDailySummary(dateKey: String = TimeUtils.todayKey()): DailySummaryEntity =
        withContext(Dispatchers.IO) {
            val sessions = usageSessionDao.getByDate(dateKey)
            var workMs = 0L
            var offlineMs = 0L
            var timepassMs = 0L
            var neutralMs = 0L

            val workMap = mutableMapOf<String, Long>()
            val timepassMap = mutableMapOf<String, Long>()

            for (s in sessions) {
                val dur = s.durationMs.coerceAtLeast(0L)
                if (s.isOffline) {
                    offlineMs += dur
                    workMap[s.appName] = (workMap[s.appName] ?: 0L) + dur
                } else {
                    when (AppCategory.fromName(s.category)) {
                        AppCategory.WORK -> {
                            workMs += dur
                            workMap[s.appName] = (workMap[s.appName] ?: 0L) + dur
                        }
                        AppCategory.TIMEPASS -> {
                            timepassMs += dur
                            timepassMap[s.appName] = (timepassMap[s.appName] ?: 0L) + dur
                        }
                        AppCategory.NEUTRAL -> neutralMs += dur
                    }
                }
            }

            val totalKaam = workMs + offlineMs
            val denominator = totalKaam + timepassMs
            val hasData = denominator > 0L
            val score = if (hasData) {
                ((totalKaam * 100.0) / denominator).toInt().coerceIn(0, 100)
            } else {
                0
            }

            val verdict = PresetTags.verdictForScore(score, hasData)
            val topWork = workMap.maxByOrNull { it.value }?.key
            val topTimepass = timepassMap.maxByOrNull { it.value }?.key

            val summary = DailySummaryEntity(
                dateKey = dateKey,
                workDurationMs = workMs,
                offlineDurationMs = offlineMs,
                timepassDurationMs = timepassMs,
                neutralDurationMs = neutralMs,
                productivityScore = score,
                verdict = verdict,
                topTimepassApp = topTimepass,
                topWorkApp = topWork,
                updatedAtMs = System.currentTimeMillis()
            )
            dailySummaryDao.upsert(summary)
            summary
        }

    suspend fun getSummaryOrCompute(dateKey: String = TimeUtils.todayKey()): DailySummaryEntity {
        return recomputeDailySummary(dateKey)
    }

    suspend fun getSessionsForDate(dateKey: String): List<UsageSessionEntity> =
        withContext(Dispatchers.IO) { usageSessionDao.getByDate(dateKey) }

    fun buildBreakdown(
        sessions: List<UsageSessionEntity>,
        category: AppCategory
    ): List<BreakdownItem> {
        return sessions
            .filter {
                if (category == AppCategory.WORK) {
                    it.isOffline || AppCategory.fromName(it.category) == AppCategory.WORK
                } else {
                    !it.isOffline && AppCategory.fromName(it.category) == category
                }
            }
            .filter { it.durationMs > 0L || it.reasonTag != null }
            .groupBy { if (it.isOffline) "offline:${it.offlineTag ?: it.appName}" else it.packageName }
            .map { (key, list) ->
                val first = list.first()
                val reasons = list.mapNotNull { it.reasonTag?.trim()?.takeIf { r -> r.isNotEmpty() } }
                    .distinct()
                BreakdownItem(
                    key = key,
                    label = first.appName,
                    packageName = first.packageName,
                    isOffline = first.isOffline,
                    totalDurationMs = list.sumOf { it.durationMs.coerceAtLeast(0L) },
                    sessionCount = list.size,
                    reasons = reasons,
                    wasReclassifiedCount = list.count { it.wasReclassified }
                )
            }
            .sortedByDescending { it.totalDurationMs }
    }

    fun computeHistoryAndStreak(
        summaries: List<DailySummaryEntity>,
        todayLiveSummary: DailySummaryEntity? = null
    ): Pair<List<DayHistoryItem>, Int> {
        val byDate = summaries.associateBy { it.dateKey }.toMutableMap()
        if (todayLiveSummary != null) {
            byDate[todayLiveSummary.dateKey] = todayLiveSummary
        }

        val last7 = TimeUtils.lastNDaysKeys(7).reversed().map { key ->
            val s = byDate[key]
            val hasData = s != null && (s.totalKaamMs + s.timepassDurationMs) > 0L
            DayHistoryItem(
                dateKey = key,
                dayLabel = TimeUtils.formatShortDay(key),
                workMs = s?.workDurationMs ?: 0L,
                offlineMs = s?.offlineDurationMs ?: 0L,
                timepassMs = s?.timepassDurationMs ?: 0L,
                score = s?.productivityScore ?: 0,
                hasData = hasData
            )
        }

        // Streak = consecutive days ending today (or yesterday if today has no data yet) with score >= 60%
        var streak = 0
        val recentKeys = TimeUtils.lastNDaysKeys(30)
        for ((index, key) in recentKeys.withIndex()) {
            val s = byDate[key]
            val hasData = s != null && (s.totalKaamMs + s.timepassDurationMs) > 0L
            if (index == 0 && !hasData) {
                continue
            }
            if (hasData && (s?.productivityScore ?: 0) >= 60) {
                streak++
            } else {
                break
            }
        }
        return last7 to streak
    }

    suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        usageSessionDao.deleteAll()
        dailySummaryDao.deleteAll()
        updateLiveState {
            it.copy(
                todayWorkMs = 0L,
                todayOfflineMs = 0L,
                todayTimepassMs = 0L,
                currentSessionId = null,
                currentSessionElapsedMs = 0L,
                continuousTimepassMs = 0L
            )
        }
    }
}
