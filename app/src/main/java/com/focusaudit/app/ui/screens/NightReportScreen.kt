package com.focusaudit.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusaudit.app.data.local.entity.PendingReportEntity
import com.focusaudit.app.data.model.ContextSummaryItem
import com.focusaudit.app.data.model.ReportSyncStatus
import com.focusaudit.app.data.repository.BreakdownItem
import com.focusaudit.app.data.repository.DayHistoryItem
import com.focusaudit.app.ui.components.CategoryBadge
import com.focusaudit.app.ui.components.ScoreRingGauge
import com.focusaudit.app.ui.components.StatCard
import com.focusaudit.app.ui.theme.AmberContainer
import com.focusaudit.app.ui.theme.AmberOffline
import com.focusaudit.app.ui.theme.CardBorder
import com.focusaudit.app.ui.theme.CardDark
import com.focusaudit.app.ui.theme.CoralContainer
import com.focusaudit.app.ui.theme.CoralTimepass
import com.focusaudit.app.ui.theme.EmeraldContainer
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.SlateNeutral
import com.focusaudit.app.ui.theme.TextPrimary
import com.focusaudit.app.ui.theme.TextSecondary
import com.focusaudit.app.ui.viewmodel.ReportUiState
import com.focusaudit.app.util.TimeUtils
import kotlinx.coroutines.launch

@Composable
fun NightReportScreen(
    reportState: ReportUiState,
    pendingReports: List<PendingReportEntity>,
    onBuildShareText: () -> String,
    onQueueAndExportNow: () -> Unit,
    onRetrySync: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val summary = reportState.summary
    val hasData = (summary.totalKaamMs + summary.timepassDurationMs + summary.reviewDurationMs) > 0L
    val reviewColor = Color(0xFF38BDF8)
    val reviewBg = Color(0xFF0E2530)

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Text(text = "Night Reality Report", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Aaj ka Hisab • ${TimeUtils.formatDisplayDate(reportState.dateKey)} • 9:30 PM Daily",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(Modifier.height(16.dp))

            // Verdict & Score Card
            Surface(
                color = CardDark,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ScoreRingGauge(
                        scorePercent = summary.productivityScore,
                        hasData = hasData,
                        size = 148.dp,
                        strokeWidth = 12.dp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = summary.verdict,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    if (reportState.streakDays > 0) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AmberContainer)
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = AmberOffline, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("${reportState.streakDays}-Day Focus Streak", style = MaterialTheme.typography.labelLarge, color = AmberOffline)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Kaam vs Timepass + Review strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    label = "Total Kaam",
                    value = TimeUtils.formatDurationCompact(summary.totalKaamMs),
                    subtitle = "Phone ${TimeUtils.formatDurationCompact(summary.workDurationMs)} • Off ${TimeUtils.formatDurationCompact(summary.offlineDurationMs)}",
                    accentColor = EmeraldWork,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Total Timepass",
                    value = TimeUtils.formatDurationCompact(summary.timepassDurationMs),
                    subtitle = summary.topTimepassApp?.let { "Zyada: $it" } ?: "No distractions",
                    accentColor = CoralTimepass,
                    modifier = Modifier.weight(1f)
                )
            }

            if (summary.reviewDurationMs > 0L) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = reviewBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, reviewColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Unclassified / Review", style = MaterialTheme.typography.titleMedium, color = reviewColor)
                            Text("Mixed browser/app segments needing a domain rule or flip", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                        Text(TimeUtils.formatDurationCompact(summary.reviewDurationMs), style = MaterialTheme.typography.titleMedium, color = reviewColor, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 1-Tap Share / Copy Report
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        val text = onBuildShareText()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("FocusAudit Report", text))
                        scope.launch {
                            snackbarHostState.showSnackbar("Report copied! Notes ya WhatsApp par paste karein.")
                        }
                    },
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        val text = onBuildShareText()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "FocusAudit Daily Night Report")
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Report")) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWork, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share Report", fontWeight = FontWeight.Bold)
                }
            }

            // Top Domains / Contexts Leaderboard
            if (reportState.topContexts.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Text("Top Domains & Contexts", style = MaterialTheme.typography.titleLarge)
                Text("Actual activity context with match confidence", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                TopContextsCard(items = reportState.topContexts)
            }

            Spacer(Modifier.height(22.dp))

            BreakdownSection(
                title = "Kispe & Kyun — Kaam",
                subtitle = "Productive apps, domains aur Offline Kaam",
                emptyMessage = "Aaj koi Kaam session record nahi hua.",
                items = reportState.workBreakdown,
                accentColor = EmeraldWork,
                chipBg = EmeraldContainer
            )

            Spacer(Modifier.height(18.dp))

            BreakdownSection(
                title = "Kispe & Kyun — Timepass",
                subtitle = "Distracting apps/domains aur unki tagged wajah",
                emptyMessage = "Aaj zero Timepass recorded — shaandaar control!",
                items = reportState.timepassBreakdown,
                accentColor = CoralTimepass,
                chipBg = CoralContainer
            )

            if (reportState.reviewBreakdown.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                BreakdownSection(
                    title = "Unclassified / Review",
                    subtitle = "Inhe Context Rules ya Flip Last se classify karein",
                    emptyMessage = "Sab kuch classified hai!",
                    items = reportState.reviewBreakdown,
                    accentColor = reviewColor,
                    chipBg = reviewBg
                )
            }

            Spacer(Modifier.height(22.dp))

            // Offline-First EOD Report Queue & Sync Card
            ReportQueueCard(
                pendingReports = pendingReports,
                onQueueNow = {
                    onQueueAndExportNow()
                    scope.launch { snackbarHostState.showSnackbar("EOD report locally exported & queued.") }
                },
                onRetrySync = {
                    onRetrySync()
                    scope.launch { snackbarHostState.showSnackbar("Sync check scheduled.") }
                }
            )

            Spacer(Modifier.height(22.dp))

            Text("7-Day History", style = MaterialTheme.typography.titleLarge)
            Text("Pichle 7 dinon ka Kaam vs Timepass trend", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            SevenDayHistoryCard(history = reportState.history7Days)

            Spacer(Modifier.height(24.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }
}

@Composable
private fun TopContextsCard(items: List<ContextSummaryItem>) {
    Surface(
        color = CardDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items.take(8).forEach { ctx ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ctx.contextTag, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${ctx.appName} • ${(ctx.avgConfidence * 100).toInt()}% conf",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CategoryBadge(category = ctx.category)
                        Text(
                            text = TimeUtils.formatDurationCompact(ctx.totalDurationMs),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportQueueCard(
    pendingReports: List<PendingReportEntity>,
    onQueueNow: () -> Unit,
    onRetrySync: () -> Unit
) {
    Surface(
        color = CardDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = EmeraldWork, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Offline Report Queue", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Har EOD report pehle local Room DB + JSON/TXT export mein save hota hai. Webhook URL set ho toh online aane par auto-send hota hai.",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp
            )

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onQueueNow,
                    border = BorderStroke(1.dp, EmeraldWork),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Queue & Export", color = EmeraldWork, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onRetrySync,
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Sync Pending", color = TextPrimary)
                }
            }

            if (pendingReports.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                pendingReports.take(4).forEach { r ->
                    val status = ReportSyncStatus.fromName(r.status)
                    val color = when (status) {
                        ReportSyncStatus.SENT -> EmeraldWork
                        ReportSyncStatus.EXPORTED_LOCAL -> Color(0xFF38BDF8)
                        ReportSyncStatus.QUEUED -> AmberOffline
                        ReportSyncStatus.FAILED -> CoralTimepass
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (status == ReportSyncStatus.SENT) Icons.Rounded.CloudDone else Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = color,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(r.dateKey, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                        Text(status.label, style = MaterialTheme.typography.labelMedium, color = color)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreakdownSection(
    title: String,
    subtitle: String,
    emptyMessage: String,
    items: List<BreakdownItem>,
    accentColor: Color,
    chipBg: Color
) {
    Text(text = title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
    Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    Spacer(Modifier.height(10.dp))

    if (items.isEmpty()) {
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(emptyMessage, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.padding(16.dp))
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { item ->
            Surface(
                color = CardDark,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (item.isOffline) AmberOffline else accentColor)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(item.label, style = MaterialTheme.typography.titleMedium)
                            if (item.isOffline) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Rounded.WifiOff, contentDescription = "Offline", tint = AmberOffline, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = TimeUtils.formatDurationCompact(item.totalDurationMs),
                            style = MaterialTheme.typography.titleMedium,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (item.contextTags.isNotEmpty() || item.reasons.isNotEmpty() || item.wasReclassifiedCount > 0) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            item.contextTags.forEach { ctx ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF0E2530))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(ctx, style = MaterialTheme.typography.labelMedium, color = Color(0xFF7DD3FC))
                                }
                            }
                            item.reasons.forEach { reason ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(chipBg)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Kyun: $reason", style = MaterialTheme.typography.labelMedium, color = accentColor)
                                }
                            }
                            if (item.wasReclassifiedCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(EmeraldContainer)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Flipped/Reclassified", style = MaterialTheme.typography.labelMedium, color = EmeraldWork)
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${item.sessionCount} session${if (item.sessionCount == 1) "" else "s"} • ${(item.avgConfidence * 100).toInt()}% conf",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SevenDayHistoryCard(history: List<DayHistoryItem>) {
    Surface(
        color = CardDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(126.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                history.forEach { day ->
                    val barFraction = if (day.hasData) (day.score / 100f).coerceIn(0.08f, 1f) else 0.05f
                    val barColor = when {
                        !day.hasData -> CardBorder
                        day.score >= 70 -> EmeraldWork
                        day.score >= 40 -> AmberOffline
                        else -> CoralTimepass
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (day.hasData) "${day.score}%" else "-", fontSize = 10.sp, color = if (day.hasData) TextPrimary else SlateNeutral)
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(22.dp)
                                .height((82f * barFraction).dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                .background(barColor)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(day.dayLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
            }
        }
    }
}
