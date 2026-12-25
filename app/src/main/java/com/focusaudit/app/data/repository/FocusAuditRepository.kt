package com.focusaudit.app.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.focusaudit.app.data.local.FocusAuditDatabase
import com.focusaudit.app.data.local.PreferencesManager
import com.focusaudit.app.data.local.entity.AppCategoryEntity
import com.focusaudit.app.data.local.entity.ContextRuleEntity
import com.focusaudit.app.data.local.entity.DailySummaryEntity
import com.focusaudit.app.data.local.entity.PendingReportEntity
import com.focusaudit.app.data.local.entity.UsageSessionEntity
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.ContextMatchResult
import com.focusaudit.app.data.model.ContextMatchType
import com.focusaudit.app.data.model.ContextSignal
import com.focusaudit.app.data.model.ContextSummaryItem
import com.focusaudit.app.data.model.PresetTags
import com.focusaudit.app.data.model.ReportSyncStatus
import com.focusaudit.app.data.model.SignalSource
import com.focusaudit.app.util.ContextSanitizer
import com.focusaudit.app.util.ReportFormatter
import com.focusaudit.app.util.TimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class LiveTrackingState(
    val isServiceRunning: Boolean = false,
    val currentPackage: String? = null,
    val currentAppName: String = "Idle",
    val currentContextTag: String? = null,
    val currentCategory: AppCategory = AppCategory.NEUTRAL,
    val currentConfidence: Float = 0.0f,
    val currentSignalSource: SignalSource = SignalSource.APP,
    val currentSessionId: Long? = null,
    val currentSessionElapsedMs: Long = 0L,
    val continuousTimepassMs: Long = 0L,
    val todayWorkMs: Long = 0L,
    val todayOfflineMs: Long = 0L,
    val todayTimepassMs: Long = 0L,
    val todayReviewMs: Long = 0L,
    val lastOverrideMessage: String? = null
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
    val contextTags: List<String> = emptyList(),
    val avgConfidence: Float = 0.6f,
    val wasReclassifiedCount: Int = 0
)

data class DayHistoryItem(
    val dateKey: String,
    val dayLabel: String,
    val workMs: Long,
    val offlineMs: Long,
    val timepassMs: Long,
    val reviewMs: Long = 0L,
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
    private val contextRuleDao = database.contextRuleDao()
    private val pendingReportDao = database.pendingReportDao()

    private val _liveState = MutableStateFlow(LiveTrackingState())
    val liveState: StateFlow<LiveTrackingState> = _liveState.asStateFlow()

    fun updateLiveState(transform: (LiveTrackingState) -> LiveTrackingState) {
        _liveState.value = transform(_liveState.value)
    }

    fun observeAppCategories(): Flow<List<AppCategoryEntity>> = appCategoryDao.observeAll()

    fun observeContextRules(): Flow<List<ContextRuleEntity>> = contextRuleDao.observeAll()

    fun observePendingReports(limit: Int = 14): Flow<List<PendingReportEntity>> =
        pendingReportDao.observeRecent(limit)

    fun observeSessionsForDate(dateKey: String): Flow<List<UsageSessionEntity>> =
        usageSessionDao.observeByDate(dateKey)

    fun observeSummaryForDate(dateKey: String): Flow<DailySummaryEntity?> =
        dailySummaryDao.observeByDate(dateKey)

    fun observeRecentSummaries(limit: Int = 7): Flow<List<DailySummaryEntity>> =
        dailySummaryDao.observeRecent(limit)

    suspend fun ensureDefaultContextRulesSeeded() = withContext(Dispatchers.IO) {
        if (contextRuleDao.count() == 0) {
            contextRuleDao.insertAllIgnore(ContextRuleEngine.builtInSeedRules())
        }
    }

    suspend fun getEnabledRules(): List<ContextRuleEntity> = withContext(Dispatchers.IO) {
        ensureDefaultContextRulesSeeded()
        contextRuleDao.getEnabledRules()
    }

    suspend fun addOrUpdateRule(
        packagePattern: String,
        matchType: ContextMatchType,
        rawPattern: String,
        targetCategory: AppCategory,
        label: String? = null,
        priority: Int = 120
    ): Long? = withContext(Dispatchers.IO) {
        val cleanedPattern = if (matchType == ContextMatchType.DOMAIN) {
            ContextSanitizer.extractDomain(rawPattern) ?: rawPattern.trim().lowercase(Locale.US)
                .removePrefix("www.").removePrefix("m.").trim('/')
        } else {
            ContextSanitizer.sanitizeSnippet(rawPattern, 40)?.lowercase(Locale.US)
                ?: return@withContext null
        }
        if (cleanedPattern.length < 2) return@withContext null

        val pkg = packagePattern.trim().ifEmpty { "*" }.lowercase(Locale.US)
        val existing = contextRuleDao.findExact(pkg, matchType.name, cleanedPattern)
        val entity = ContextRuleEntity(
            id = existing?.id ?: 0L,
            packagePattern = pkg,
            matchType = matchType.name,
            pattern = cleanedPattern,
            targetCategory = targetCategory.name,
            label = label?.trim()?.takeIf { it.isNotEmpty() } ?: cleanedPattern,
            isEnabled = true,
            isUserCreated = true,
            priority = priority
        )
        contextRuleDao.upsert(entity)
    }

    suspend fun setRuleEnabled(ruleId: Long, enabled: Boolean) = withContext(Dispatchers.IO) {
        contextRuleDao.setEnabled(ruleId, enabled)
    }

    suspend fun deleteRule(ruleId: Long) = withContext(Dispatchers.IO) {
        contextRuleDao.deleteById(ruleId)
    }

    suspend fun evaluateContext(
        signal: ContextSignal,
        appEntity: AppCategoryEntity
    ): ContextMatchResult = withContext(Dispatchers.IO) {
        val rules = getEnabledRules()
        ContextRuleEngine.evaluate(
            signal = signal,
            rules = rules,
            fallbackAppCategory = AppCategory.fromName(appEntity.category),
            isAppUserOverride = appEntity.isUserOverride
        )
    }

    suspend fun syncInstalledApps() = withContext(Dispatchers.IO) {
        ensureDefaultContextRulesSeeded()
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

        // Migrate any non-overridden browser/mixed apps that were previously locked to WORK/NEUTRAL
        val allExisting = appCategoryDao.getAll()
        for (item in allExisting) {
            if (!item.isUserOverride && DefaultCategoryClassifier.isMixedContextApp(item.packageName, item.appName)) {
                val expected = AppCategory.REVIEW.name
                if (item.category != expected) {
                    appCategoryDao.upsert(item.copy(category = expected))
                }
            }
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
        offlineTag: String? = null,
        contextTag: String? = null,
        confidence: Float = 0.58f,
        signalSource: SignalSource = SignalSource.APP
    ): Long = withContext(Dispatchers.IO) {
        val dateKey = TimeUtils.todayKey(startTimeMs)
        usageSessionDao.insert(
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
                offlineTag = offlineTag,
                contextTag = ContextSanitizer.sanitizeContextTag(contextTag),
                confidence = confidence.coerceIn(0f, 1f),
                signalSource = signalSource.name
            )
        )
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

    suspend fun updateSessionContext(
        sessionId: Long,
        contextTag: String?,
        confidence: Float,
        signalSource: SignalSource
    ) = withContext(Dispatchers.IO) {
        usageSessionDao.updateContextMetadata(
            sessionId = sessionId,
            contextTag = ContextSanitizer.sanitizeContextTag(contextTag),
            confidence = confidence.coerceIn(0f, 1f),
            signalSource = signalSource.name
        )
    }

    suspend fun tagSessionReason(sessionId: Long, reason: String) = withContext(Dispatchers.IO) {
        val session = usageSessionDao.getById(sessionId) ?: return@withContext
        usageSessionDao.updateReason(sessionId, reason)
        recomputeDailySummary(session.dateKey)
    }

    suspend fun reclassifySessionAsWork(
        sessionId: Long,
        reason: String,
        signalSource: SignalSource = SignalSource.MANUAL
    ) = withContext(Dispatchers.IO) {
        val session = usageSessionDao.getById(sessionId) ?: return@withContext
        usageSessionDao.reclassifySession(
            sessionId = sessionId,
            newCategory = AppCategory.WORK.name,
            reasonTag = reason,
            confidence = 1.0f,
            signalSource = signalSource.name
        )
        recomputeDailySummary(session.dateKey)
    }

    suspend fun reclassifySession(
        sessionId: Long,
        newCategory: AppCategory,
        reason: String,
        signalSource: SignalSource = SignalSource.MANUAL
    ) = withContext(Dispatchers.IO) {
        val session = usageSessionDao.getById(sessionId) ?: return@withContext
        usageSessionDao.reclassifySession(
            sessionId = sessionId,
            newCategory = newCategory.name,
            reasonTag = reason,
            confidence = 1.0f,
            signalSource = signalSource.name
        )
        recomputeDailySummary(session.dateKey)
    }

    /**
     * Flips the most recent meaningful app session block between Kaam <-> Timepass
     * (Review -> Timepass, Neutral -> Kaam) without touching earlier blocks.
     */
    suspend fun flipLastBlock(
        preferredExcludeSessionId: Long? = null
    ): UsageSessionEntity? = withContext(Dispatchers.IO) {
        val todayKey = TimeUtils.todayKey()
        val recent = usageSessionDao.getLatestAppSessions(todayKey)
        if (recent.isEmpty()) return@withContext null

        val target = recent.firstOrNull {
            it.id != preferredExcludeSessionId && it.durationMs >= 5_000L
        } ?: recent.firstOrNull {
            it.durationMs >= 5_000L
        } ?: recent.first()

        val oldCat = AppCategory.fromName(target.category)
        val newCat = when (oldCat) {
            AppCategory.WORK -> AppCategory.TIMEPASS
            AppCategory.TIMEPASS -> AppCategory.WORK
            AppCategory.REVIEW -> AppCategory.TIMEPASS
            AppCategory.NEUTRAL -> AppCategory.WORK
        }
        usageSessionDao.reclassifySession(
            sessionId = target.id,
            newCategory = newCat.name,
            reasonTag = "Flipped ${oldCat.shortLabel} → ${newCat.shortLabel}",
            confidence = 1.0f,
            signalSource = SignalSource.FLIP.name
        )
        val updated = usageSessionDao.getById(target.id)
        val summary = recomputeDailySummary(todayKey)
        updateLiveState {
            val isSameActive = it.currentSessionId == target.id
            it.copy(
                currentCategory = if (isSameActive) newCat else it.currentCategory,
                currentConfidence = if (isSameActive) 1.0f else it.currentConfidence,
                currentSignalSource = if (isSameActive) SignalSource.FLIP else it.currentSignalSource,
                todayWorkMs = summary.workDurationMs,
                todayOfflineMs = summary.offlineDurationMs,
                todayTimepassMs = summary.timepassDurationMs,
                todayReviewMs = summary.reviewDurationMs,
                lastOverrideMessage = "Flipped ${target.contextTag ?: target.appName} → ${newCat.shortLabel}"
            )
        }
        updated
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
                packageName = "offline:${active.tag.lowercase(Locale.US).replace("/", "_").replace(" ", "_")}",
                appName = active.tag,
                category = AppCategory.WORK.name,
                startTimeMs = active.startTimeMs,
                endTimeMs = endMs,
                durationMs = duration,
                reasonTag = active.reason ?: active.tag,
                isOffline = true,
                offlineTag = active.tag,
                contextTag = active.tag,
                confidence = 1.0f,
                signalSource = SignalSource.MANUAL.name
            )
        )
        recomputeDailySummary(dateKey)
        val summary = getSummaryOrCompute(dateKey)
        updateLiveState {
            it.copy(
                todayWorkMs = summary.workDurationMs,
                todayOfflineMs = summary.offlineDurationMs,
                todayTimepassMs = summary.timepassDurationMs,
                todayReviewMs = summary.reviewDurationMs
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
            var reviewMs = 0L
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
                            val key = s.contextTag?.let { "${s.appName} ($it)" } ?: s.appName
                            workMap[key] = (workMap[key] ?: 0L) + dur
                        }
                        AppCategory.TIMEPASS -> {
                            timepassMs += dur
                            val key = s.contextTag?.let { "${s.appName} ($it)" } ?: s.appName
                            timepassMap[key] = (timepassMap[key] ?: 0L) + dur
                        }
                        AppCategory.REVIEW -> reviewMs += dur
                        AppCategory.NEUTRAL -> neutralMs += dur
                    }
                }
            }

            val totalKaam = workMs + offlineMs
            val denominator = totalKaam + timepassMs
            val hasData = (denominator + reviewMs) > 0L
            val score = if (denominator > 0L) {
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
                reviewDurationMs = reviewMs,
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
                when (category) {
                    AppCategory.WORK -> it.isOffline || AppCategory.fromName(it.category) == AppCategory.WORK
                    AppCategory.TIMEPASS -> !it.isOffline && AppCategory.fromName(it.category) == AppCategory.TIMEPASS
                    AppCategory.REVIEW -> !it.isOffline && AppCategory.fromName(it.category) == AppCategory.REVIEW
                    AppCategory.NEUTRAL -> !it.isOffline && AppCategory.fromName(it.category) == AppCategory.NEUTRAL
                }
            }
            .filter { it.durationMs > 0L || it.reasonTag != null }
            .groupBy { if (it.isOffline) "offline:${it.offlineTag ?: it.appName}" else it.packageName }
            .map { (key, list) ->
                val first = list.first()
                val reasons = list.mapNotNull { it.reasonTag?.trim()?.takeIf { r -> r.isNotEmpty() } }
                    .distinct()
                val contexts = list.mapNotNull { it.contextTag?.trim()?.takeIf { c -> c.isNotEmpty() } }
                    .distinct()
                    .take(5)
                val avgConf = if (list.isNotEmpty()) {
                    list.map { it.confidence }.average().toFloat()
                } else {
                    0.5f
                }
                BreakdownItem(
                    key = key,
                    label = first.appName,
                    packageName = first.packageName,
                    isOffline = first.isOffline,
                    totalDurationMs = list.sumOf { it.durationMs.coerceAtLeast(0L) },
                    sessionCount = list.size,
                    reasons = reasons,
                    contextTags = contexts,
                    avgConfidence = avgConf,
                    wasReclassifiedCount = list.count { it.wasReclassified }
                )
            }
            .sortedByDescending { it.totalDurationMs }
    }

    fun buildTopContexts(sessions: List<UsageSessionEntity>, limit: Int = 10): List<ContextSummaryItem> {
        return sessions
            .filter { it.durationMs > 0L && (!it.contextTag.isNullOrBlank() || DefaultCategoryClassifier.isMixedContextApp(it.packageName, it.appName)) }
            .groupBy { s ->
                val ctx = s.contextTag?.takeIf { it.isNotBlank() } ?: "${s.appName} (No context)"
                "${ctx.lowercase(Locale.US)}|${s.category}"
            }
            .map { (_, list) ->
                val first = list.first()
                val ctx = first.contextTag?.takeIf { it.isNotBlank() } ?: "${first.appName} (No context)"
                ContextSummaryItem(
                    contextTag = ctx,
                    packageName = first.packageName,
                    appName = first.appName,
                    category = AppCategory.fromName(first.category),
                    totalDurationMs = list.sumOf { it.durationMs.coerceAtLeast(0L) },
                    avgConfidence = list.map { it.confidence }.average().toFloat(),
                    sessionCount = list.size
                )
            }
            .sortedByDescending { it.totalDurationMs }
            .take(limit)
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
            val hasData = s != null && (s.totalKaamMs + s.timepassDurationMs + s.reviewDurationMs) > 0L
            DayHistoryItem(
                dateKey = key,
                dayLabel = TimeUtils.formatShortDay(key),
                workMs = s?.workDurationMs ?: 0L,
                offlineMs = s?.offlineDurationMs ?: 0L,
                timepassMs = s?.timepassDurationMs ?: 0L,
                reviewMs = s?.reviewDurationMs ?: 0L,
                score = s?.productivityScore ?: 0,
                hasData = hasData
            )
        }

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

    /**
     * Generates a local JSON + text export file and enqueues a PendingReportEntity.
     * If webhook URL is set, marks it QUEUED for automatic WorkManager delivery when online.
     * If no webhook URL is set, marks it EXPORTED_LOCAL (100% offline).
     */
    suspend fun queueEndOfDayReport(dateKey: String = TimeUtils.todayKey()): PendingReportEntity =
        withContext(Dispatchers.IO) {
            val summary = recomputeDailySummary(dateKey)
            val sessions = usageSessionDao.getByDate(dateKey)
            val workList = buildBreakdown(sessions, AppCategory.WORK)
            val timepassList = buildBreakdown(sessions, AppCategory.TIMEPASS)
            val reviewList = buildBreakdown(sessions, AppCategory.REVIEW)
            val topContexts = buildTopContexts(sessions)
            val recent = dailySummaryDao.getRecent(30)
            val (_, streak) = computeHistoryAndStreak(recent, summary)

            val formattedText = ReportFormatter.formatShareableReport(
                dateKey = dateKey,
                summary = summary,
                workBreakdown = workList,
                timepassBreakdown = timepassList,
                reviewBreakdown = reviewList,
                topContexts = topContexts,
                streakDays = streak
            )

            val payloadJson = ReportFormatter.formatReportJson(
                dateKey = dateKey,
                summary = summary,
                workBreakdown = workList,
                timepassBreakdown = timepassList,
                reviewBreakdown = reviewList,
                topContexts = topContexts,
                streakDays = streak
            )

            val exportFile = writeLocalExportFile(dateKey, payloadJson, formattedText)
            val webhook = preferences.getWebhookUrl().takeIf {
                it.startsWith("https://", true) || it.startsWith("http://", true)
            }
            val initialStatus = if (webhook != null) {
                ReportSyncStatus.QUEUED.name
            } else {
                ReportSyncStatus.EXPORTED_LOCAL.name
            }

            val entity = PendingReportEntity(
                dateKey = dateKey,
                payloadJson = payloadJson,
                formattedText = formattedText,
                localFilePath = exportFile?.absolutePath,
                webhookUrl = webhook,
                status = initialStatus
            )
            val id = pendingReportDao.insert(entity)
            entity.copy(id = id)
        }

    private fun writeLocalExportFile(dateKey: String, json: String, text: String): File? {
        return runCatching {
            val baseDir = context.getExternalFilesDir("reports") ?: File(context.filesDir, "reports")
            if (!baseDir.exists()) baseDir.mkdirs()
            val jsonFile = File(baseDir, "focusaudit-$dateKey.json")
            val txtFile = File(baseDir, "focusaudit-$dateKey.txt")
            jsonFile.writeText(json)
            txtFile.writeText(text)
            jsonFile
        }.getOrNull()
    }

    suspend fun getPendingReportsForSync(): List<PendingReportEntity> =
        withContext(Dispatchers.IO) { pendingReportDao.getPendingForSync() }

    suspend fun updatePendingReport(report: PendingReportEntity) =
        withContext(Dispatchers.IO) { pendingReportDao.update(report) }

    suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        usageSessionDao.deleteAll()
        dailySummaryDao.deleteAll()
        pendingReportDao.deleteAll()
        updateLiveState {
            it.copy(
                todayWorkMs = 0L,
                todayOfflineMs = 0L,
                todayTimepassMs = 0L,
                todayReviewMs = 0L,
                currentSessionId = null,
                currentSessionElapsedMs = 0L,
                continuousTimepassMs = 0L,
                lastOverrideMessage = null
            )
        }
    }
}
