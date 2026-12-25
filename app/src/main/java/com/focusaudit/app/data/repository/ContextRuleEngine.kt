package com.focusaudit.app.data.repository

import com.focusaudit.app.data.local.entity.ContextRuleEntity
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.ContextMatchResult
import com.focusaudit.app.data.model.ContextMatchType
import com.focusaudit.app.data.model.ContextSignal
import com.focusaudit.app.data.model.SignalSource
import com.focusaudit.app.util.ContextSanitizer
import java.util.Locale

object ContextRuleEngine {

    fun builtInSeedRules(): List<ContextRuleEntity> = listOf(
        // Productive / Kaam domains (global for any browser)
        rule("*", ContextMatchType.DOMAIN, "github.com", AppCategory.WORK, "GitHub", 80),
        rule("*", ContextMatchType.DOMAIN, "gitlab.com", AppCategory.WORK, "GitLab", 80),
        rule("*", ContextMatchType.DOMAIN, "stackoverflow.com", AppCategory.WORK, "Stack Overflow", 80),
        rule("*", ContextMatchType.DOMAIN, "developer.android.com", AppCategory.WORK, "Android Docs", 82),
        rule("*", ContextMatchType.DOMAIN, "kotlinlang.org", AppCategory.WORK, "Kotlin Docs", 82),
        rule("*", ContextMatchType.DOMAIN, "docs.google.com", AppCategory.WORK, "Google Docs", 80),
        rule("*", ContextMatchType.DOMAIN, "sheets.google.com", AppCategory.WORK, "Google Sheets", 80),
        rule("*", ContextMatchType.DOMAIN, "drive.google.com", AppCategory.WORK, "Google Drive", 78),
        rule("*", ContextMatchType.DOMAIN, "notion.so", AppCategory.WORK, "Notion", 80),
        rule("*", ContextMatchType.DOMAIN, "figma.com", AppCategory.WORK, "Figma Design", 82),
        rule("*", ContextMatchType.DOMAIN, "linear.app", AppCategory.WORK, "Linear", 80),
        rule("*", ContextMatchType.DOMAIN, "leetcode.com", AppCategory.WORK, "LeetCode", 80),
        rule("*", ContextMatchType.DOMAIN, "coursera.org", AppCategory.WORK, "Coursera", 78),
        rule("*", ContextMatchType.DOMAIN, "udemy.com", AppCategory.WORK, "Udemy", 78),
        rule("*", ContextMatchType.DOMAIN, "firebase.google.com", AppCategory.WORK, "Firebase", 80),
        rule("*", ContextMatchType.DOMAIN, "console.cloud.google.com", AppCategory.WORK, "Google Cloud", 80),
        rule("*", ContextMatchType.DOMAIN, "vercel.com", AppCategory.WORK, "Vercel", 78),
        rule("*", ContextMatchType.DOMAIN, "npmjs.com", AppCategory.WORK, "npm", 78),
        rule("*", ContextMatchType.DOMAIN, "chatgpt.com", AppCategory.WORK, "AI Research", 72),
        rule("*", ContextMatchType.DOMAIN, "claude.ai", AppCategory.WORK, "AI Research", 72),
        rule("*", ContextMatchType.DOMAIN, "developer.mozilla.org", AppCategory.WORK, "MDN Docs", 80),
        rule("*", ContextMatchType.DOMAIN, "behance.net", AppCategory.WORK, "Design Reference", 76),
        rule("*", ContextMatchType.DOMAIN, "dribbble.com", AppCategory.WORK, "UI Reference", 76),

        // Timepass domains (global for any browser)
        rule("*", ContextMatchType.DOMAIN, "instagram.com", AppCategory.TIMEPASS, "Instagram Web", 85),
        rule("*", ContextMatchType.DOMAIN, "facebook.com", AppCategory.TIMEPASS, "Facebook Web", 85),
        rule("*", ContextMatchType.DOMAIN, "tiktok.com", AppCategory.TIMEPASS, "TikTok", 85),
        rule("*", ContextMatchType.DOMAIN, "netflix.com", AppCategory.TIMEPASS, "Netflix", 85),
        rule("*", ContextMatchType.DOMAIN, "hotstar.com", AppCategory.TIMEPASS, "Hotstar", 85),
        rule("*", ContextMatchType.DOMAIN, "jiocinema.com", AppCategory.TIMEPASS, "JioCinema", 85),
        rule("*", ContextMatchType.DOMAIN, "primevideo.com", AppCategory.TIMEPASS, "Prime Video", 85),
        rule("*", ContextMatchType.DOMAIN, "9gag.com", AppCategory.TIMEPASS, "9GAG", 85),
        rule("*", ContextMatchType.DOMAIN, "twitch.tv", AppCategory.TIMEPASS, "Twitch", 82),
        rule("*", ContextMatchType.DOMAIN, "cricbuzz.com", AppCategory.TIMEPASS, "Live Scores", 78),
        rule("*", ContextMatchType.DOMAIN, "espncricinfo.com", AppCategory.TIMEPASS, "Cricket", 78),
        rule("*", ContextMatchType.DOMAIN, "x.com", AppCategory.TIMEPASS, "X / Twitter", 76),
        rule("*", ContextMatchType.DOMAIN, "twitter.com", AppCategory.TIMEPASS, "X / Twitter", 76),
        rule("*", ContextMatchType.DOMAIN, "youtube.com", AppCategory.REVIEW, "YouTube Web (Mixed)", 40),
        rule("*", ContextMatchType.DOMAIN, "pinterest.com", AppCategory.REVIEW, "Pinterest Web (Mixed)", 40),

        // Pinterest mixed keywords (design/reference boards = Kaam, entertainment = Timepass)
        rule("com.pinterest", ContextMatchType.KEYWORD, "wireframe", AppCategory.WORK, "UI Reference", 76),
        rule("com.pinterest", ContextMatchType.KEYWORD, "ui design", AppCategory.WORK, "UI Reference", 76),
        rule("com.pinterest", ContextMatchType.KEYWORD, "ux", AppCategory.WORK, "UX Reference", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "typography", AppCategory.WORK, "Design Board", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "logo", AppCategory.WORK, "Brand Reference", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "branding", AppCategory.WORK, "Brand Reference", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "moodboard", AppCategory.WORK, "Moodboard", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "color palette", AppCategory.WORK, "Design Board", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "mockup", AppCategory.WORK, "Design Mockup", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "blueprint", AppCategory.WORK, "Reference Board", 74),
        rule("com.pinterest", ContextMatchType.KEYWORD, "meme", AppCategory.TIMEPASS, "Memes Feed", 78),
        rule("com.pinterest", ContextMatchType.KEYWORD, "funny", AppCategory.TIMEPASS, "Entertainment Feed", 76),
        rule("com.pinterest", ContextMatchType.KEYWORD, "wallpaper", AppCategory.TIMEPASS, "Casual Browse", 70),
        rule("com.pinterest", ContextMatchType.KEYWORD, "shayari", AppCategory.TIMEPASS, "Casual Feed", 76),
        rule("com.pinterest", ContextMatchType.KEYWORD, "celebrity", AppCategory.TIMEPASS, "Gossip Feed", 76),
        rule("com.pinterest", ContextMatchType.KEYWORD, "status", AppCategory.TIMEPASS, "Status Feed", 74),

        // Global Kaam keywords (tutorials, docs, research)
        rule("*", ContextMatchType.KEYWORD, "tutorial", AppCategory.WORK, "Tutorial", 68),
        rule("*", ContextMatchType.KEYWORD, "documentation", AppCategory.WORK, "Docs", 70),
        rule("*", ContextMatchType.KEYWORD, "course", AppCategory.WORK, "Learning", 68),
        rule("*", ContextMatchType.KEYWORD, "lecture", AppCategory.WORK, "Lecture", 70),
        rule("*", ContextMatchType.KEYWORD, "kotlin", AppCategory.WORK, "Coding", 68),
        rule("*", ContextMatchType.KEYWORD, "jetpack compose", AppCategory.WORK, "Coding", 70),
        rule("*", ContextMatchType.KEYWORD, "system design", AppCategory.WORK, "Study", 70),
        rule("*", ContextMatchType.KEYWORD, "reference", AppCategory.WORK, "Reference", 62),
        rule("*", ContextMatchType.KEYWORD, "interview prep", AppCategory.WORK, "Study", 70),

        // Global Timepass keywords (shorts, reels, entertainment)
        rule("*", ContextMatchType.KEYWORD, "shorts", AppCategory.TIMEPASS, "Shorts", 78),
        rule("*", ContextMatchType.KEYWORD, "reels", AppCategory.TIMEPASS, "Reels", 78),
        rule("*", ContextMatchType.KEYWORD, "prank", AppCategory.TIMEPASS, "Entertainment", 74),
        rule("*", ContextMatchType.KEYWORD, "roast", AppCategory.TIMEPASS, "Entertainment", 74),
        rule("*", ContextMatchType.KEYWORD, "vlog", AppCategory.TIMEPASS, "Vlog", 70),
        rule("*", ContextMatchType.KEYWORD, "comedy", AppCategory.TIMEPASS, "Comedy", 72),
        rule("*", ContextMatchType.KEYWORD, "trailer", AppCategory.TIMEPASS, "Trailer", 70),
        rule("*", ContextMatchType.KEYWORD, "reaction", AppCategory.TIMEPASS, "Reaction", 70),
        rule("*", ContextMatchType.KEYWORD, "memes", AppCategory.TIMEPASS, "Memes", 76),
        rule("*", ContextMatchType.KEYWORD, "highlights", AppCategory.TIMEPASS, "Highlights", 68)
    )

    private fun rule(
        pkg: String,
        type: ContextMatchType,
        pattern: String,
        category: AppCategory,
        label: String,
        priority: Int
    ) = ContextRuleEntity(
        packagePattern = pkg,
        matchType = type.name,
        pattern = pattern.lowercase(Locale.US),
        targetCategory = category.name,
        label = label,
        isEnabled = true,
        isUserCreated = false,
        priority = priority
    )

    fun evaluate(
        signal: ContextSignal,
        rules: List<ContextRuleEntity>,
        fallbackAppCategory: AppCategory,
        isAppUserOverride: Boolean
    ): ContextMatchResult {
        val pkgLower = signal.packageName.lowercase(Locale.US)
        val isMixed = DefaultCategoryClassifier.isMixedContextApp(signal.packageName, signal.appName)

        val candidateDomain = listOf(signal.domain, signal.shareTag, signal.clipboardTag)
            .firstNotNullOfOrNull { ContextSanitizer.extractDomain(it) }

        val keywordCorpus = listOfNotNull(
            signal.titleSnippet,
            signal.shareTag,
            signal.notificationTag,
            signal.clipboardTag,
            candidateDomain
        ).joinToString(" ").lowercase(Locale.US)

        val applicableRules = rules
            .filter { it.isEnabled && (it.packagePattern == "*" || it.packagePattern.equals(pkgLower, true)) }
            .sortedWith(
                compareByDescending<ContextRuleEntity> { it.isUserCreated }
                    .thenByDescending { it.packagePattern != "*" }
                    .thenByDescending { it.priority }
                    .thenByDescending { it.pattern.length }
            )

        // 1. Check keyword rules specifically if mixed app has title/board signal AND domain is ambiguous/review
        val domainRule = if (candidateDomain != null) {
            applicableRules.firstOrNull {
                ContextMatchType.fromName(it.matchType) == ContextMatchType.DOMAIN &&
                    ContextSanitizer.domainMatches(candidateDomain, it.pattern)
            }
        } else {
            null
        }

        val keywordRule = if (keywordCorpus.isNotBlank()) {
            applicableRules.firstOrNull {
                ContextMatchType.fromName(it.matchType) == ContextMatchType.KEYWORD &&
                    keywordCorpus.contains(it.pattern.lowercase(Locale.US))
            }
        } else {
            null
        }

        // User-created domain rule always wins
        if (domainRule != null && domainRule.isUserCreated) {
            return ContextMatchResult(
                category = AppCategory.fromName(domainRule.targetCategory),
                confidence = if (domainRule.packagePattern != "*") 0.96f else 0.92f,
                contextTag = candidateDomain,
                signalSource = effectiveSource(signal, SignalSource.DOMAIN),
                matchedRuleId = domainRule.id,
                matchedRuleLabel = domainRule.label ?: candidateDomain
            )
        }

        // User-created keyword rule beats built-in domain rules
        if (keywordRule != null && keywordRule.isUserCreated) {
            return ContextMatchResult(
                category = AppCategory.fromName(keywordRule.targetCategory),
                confidence = if (keywordRule.packagePattern != "*") 0.88f else 0.82f,
                contextTag = candidateDomain ?: ContextSanitizer.sanitizeContextTag(keywordRule.label ?: keywordRule.pattern),
                signalSource = effectiveSource(signal, SignalSource.TITLE),
                matchedRuleId = keywordRule.id,
                matchedRuleLabel = keywordRule.label ?: keywordRule.pattern
            )
        }

        // Built-in decisive domain rule (not REVIEW) beats generic keyword rule
        if (domainRule != null && AppCategory.fromName(domainRule.targetCategory) != AppCategory.REVIEW) {
            return ContextMatchResult(
                category = AppCategory.fromName(domainRule.targetCategory),
                confidence = 0.88f,
                contextTag = candidateDomain,
                signalSource = effectiveSource(signal, SignalSource.DOMAIN),
                matchedRuleId = domainRule.id,
                matchedRuleLabel = domainRule.label ?: candidateDomain
            )
        }

        // Built-in keyword rule resolves mixed apps (e.g. YouTube tutorial vs Shorts, Pinterest design vs meme)
        if (keywordRule != null) {
            val tag = buildString {
                if (candidateDomain != null) {
                    append(candidateDomain)
                    append(" • ")
                }
                append(keywordRule.label ?: keywordRule.pattern)
            }.take(48)
            return ContextMatchResult(
                category = AppCategory.fromName(keywordRule.targetCategory),
                confidence = if (keywordRule.packagePattern != "*") 0.78f else 0.72f,
                contextTag = tag,
                signalSource = effectiveSource(signal, SignalSource.TITLE),
                matchedRuleId = keywordRule.id,
                matchedRuleLabel = keywordRule.label ?: keywordRule.pattern
            )
        }

        // Ambiguous mixed-app domain (e.g. generic youtube.com / pinterest.com) -> REVIEW
        if (domainRule != null) {
            return ContextMatchResult(
                category = AppCategory.REVIEW,
                confidence = 0.40f,
                contextTag = candidateDomain,
                signalSource = effectiveSource(signal, SignalSource.DOMAIN),
                matchedRuleId = domainRule.id,
                matchedRuleLabel = domainRule.label ?: candidateDomain
            )
        }

        // Mixed app with no rule match -> REVIEW (don't lock Chrome/Pinterest into Kaam!)
        if (isMixed && !isAppUserOverride) {
            return ContextMatchResult(
                category = AppCategory.REVIEW,
                confidence = 0.35f,
                contextTag = candidateDomain ?: ContextSanitizer.sanitizeContextTag(signal.titleSnippet),
                signalSource = if (candidateDomain != null) effectiveSource(signal, SignalSource.DOMAIN) else signal.source,
                matchedRuleId = null,
                matchedRuleLabel = null
            )
        }

        return ContextMatchResult(
            category = fallbackAppCategory,
            confidence = if (isAppUserOverride) 0.75f else 0.58f,
            contextTag = candidateDomain ?: ContextSanitizer.sanitizeContextTag(signal.titleSnippet),
            signalSource = if (candidateDomain != null) effectiveSource(signal, SignalSource.DOMAIN) else SignalSource.APP,
            matchedRuleId = null,
            matchedRuleLabel = null
        )
    }

    private fun effectiveSource(signal: ContextSignal, defaultSource: SignalSource): SignalSource {
        return when (signal.source) {
            SignalSource.SHARE, SignalSource.CLIPBOARD, SignalSource.NOTIFICATION, SignalSource.MANUAL -> signal.source
            else -> defaultSource
        }
    }
}
