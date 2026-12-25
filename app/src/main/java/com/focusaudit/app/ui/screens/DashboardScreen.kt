package com.focusaudit.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentPasteSearch
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusaudit.app.data.local.ActiveOfflineSession
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.repository.LiveTrackingState
import com.focusaudit.app.ui.components.CategoryBadge
import com.focusaudit.app.ui.components.OfflineKaamPickerContent
import com.focusaudit.app.ui.components.ScoreRingGauge
import com.focusaudit.app.ui.components.StatCard
import com.focusaudit.app.ui.components.WorkReasonPickerContent
import com.focusaudit.app.ui.theme.AmberContainer
import com.focusaudit.app.ui.theme.AmberOffline
import com.focusaudit.app.ui.theme.CardBorder
import com.focusaudit.app.ui.theme.CardDark
import com.focusaudit.app.ui.theme.CoralContainer
import com.focusaudit.app.ui.theme.CoralTimepass
import com.focusaudit.app.ui.theme.EmeraldContainer
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.SurfaceDark
import com.focusaudit.app.ui.theme.TextPrimary
import com.focusaudit.app.ui.theme.TextSecondary
import com.focusaudit.app.ui.viewmodel.ReportUiState
import com.focusaudit.app.util.PermissionStatus
import com.focusaudit.app.util.TimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    liveState: LiveTrackingState,
    reportState: ReportUiState,
    permissions: PermissionStatus,
    thresholdMinutes: Int,
    activeOffline: ActiveOfflineSession?,
    offlineElapsedMs: Long,
    activeWorkReason: String?,
    statusBanner: String?,
    onDismissBanner: () -> Unit,
    onMarkCurrentAs: (AppCategory) -> Unit,
    onFlipLastBlock: () -> Unit,
    onReadClipboardContext: () -> Unit,
    onStartOffline: (tag: String, reason: String?) -> Unit,
    onStopOffline: () -> Unit,
    onSetWorkReason: (String) -> Unit,
    onOpenReport: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenApps: () -> Unit
) {
    var showOfflineSheet by remember { mutableStateOf(false) }
    var showWorkReasonSheet by remember { mutableStateOf(false) }

    val summary = reportState.summary
    val hasData = (summary.totalKaamMs + summary.timepassDurationMs + summary.reviewDurationMs) > 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "FocusAudit",
                    style = MaterialTheme.typography.headlineLarge
                )
                Text(
                    text = TimeUtils.formatDisplayDate(reportState.dateKey),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            val isLive = liveState.isServiceRunning && permissions.usageAccess
            Surface(
                color = if (isLive) EmeraldContainer else CoralContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable {
                    if (!permissions.allCoreGranted) onOpenSetup()
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isLive) EmeraldWork else CoralTimepass)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isLive) "Live" else "Setup Needed",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isLive) EmeraldWork else CoralTimepass
                    )
                }
            }
        }

        if (!statusBanner.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = Color(0xFF0E2530),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismissBanner() }
            ) {
                Text(
                    text = statusBanner,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF7DD3FC),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        if (!permissions.usageAccess || !permissions.overlay) {
            Spacer(Modifier.height(14.dp))
            Surface(
                color = AmberContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AmberOffline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenSetup() }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = AmberOffline,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Permissions incomplete",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberOffline
                        )
                        Text(
                            text = "Tap karein Usage Access & Overlay enable karne ke liye.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = AmberOffline
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Focus Score Hero Card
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
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (reportState.streakDays > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AmberContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = AmberOffline,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${reportState.streakDays}d Streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberOffline
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(SurfaceDark)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Alert: ${thresholdMinutes}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    if (summary.reviewDurationMs > 0L) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFF0E2530))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Review: ${TimeUtils.formatDurationCompact(summary.reviewDurationMs)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF38BDF8)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Live Kaam vs Timepass cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                label = "Kaam (Total)",
                value = TimeUtils.formatDurationCompact(summary.totalKaamMs),
                subtitle = if (summary.offlineDurationMs > 0L) {
                    "Offline: ${TimeUtils.formatDurationCompact(summary.offlineDurationMs)}"
                } else {
                    "Phone Work"
                },
                accentColor = EmeraldWork,
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Timepass",
                value = TimeUtils.formatDurationCompact(summary.timepassDurationMs),
                subtitle = summary.topTimepassApp?.let { "Top: $it" } ?: "Clean so far!",
                accentColor = CoralTimepass,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(14.dp))

        // Context-Aware Active Session & Fast One-Tap Flip Card
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenApps() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active Context • ${liveState.currentSignalSource.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = liveState.currentAppName,
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (!liveState.currentContextTag.isNullOrBlank()) {
                            Text(
                                text = "${liveState.currentContextTag}  •  ${(liveState.currentConfidence * 100).toInt()}% conf",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF38BDF8)
                            )
                        }
                    }
                    CategoryBadge(category = liveState.currentCategory)
                }

                Spacer(Modifier.height(12.dp))

                // Fast one-tap mid-session override buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, EmeraldWork.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onMarkCurrentAs(AppCategory.WORK) }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Mark Kaam",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldWork
                            )
                        }
                    }

                    Surface(
                        color = CoralContainer,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, CoralTimepass.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onMarkCurrentAs(AppCategory.TIMEPASS) }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Timepass",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralTimepass
                            )
                        }
                    }

                    Surface(
                        color = ObsidianBg,
                        shape = RoundedCornerShape(11.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onFlipLastBlock() }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Flip Last",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onReadClipboardContext,
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPasteSearch,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Classify Copied Link / Keyword (Clipboard)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }

                if (!liveState.lastOverrideMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = liveState.lastOverrideMessage,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldWork
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Manual Offline Kaam Timer Card
        Surface(
            color = if (activeOffline != null) AmberContainer else CardDark,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                1.dp,
                if (activeOffline != null) AmberOffline else CardBorder
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Offline Kaam Timer",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (activeOffline != null) AmberOffline else TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (activeOffline != null) {
                                "${activeOffline.tag}${activeOffline.reason?.let { " • $it" } ?: ""}"
                            } else {
                                "Field work, study, planning ya non-phone kaam log karo"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    if (activeOffline != null) {
                        Text(
                            text = TimeUtils.formatTimerClock(offlineElapsedMs),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberOffline
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (activeOffline != null) onStopOffline() else showOfflineSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeOffline != null) CoralTimepass else AmberOffline,
                        contentColor = if (activeOffline != null) TextPrimary else ObsidianBg
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (activeOffline != null) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (activeOffline != null) "Stop & Save Offline Kaam" else "Start Offline Kaam",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Quick Work Reason Tag Card
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showWorkReasonSheet = true }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = EmeraldWork,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Active Work Reason (Kyun)",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = activeWorkReason ?: "Tap karke tag karo abhi kis kaam par focus hai",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (activeWorkReason != null) EmeraldWork else TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onOpenReport,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldWork,
                contentColor = ObsidianBg
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Assessment,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "View Today's Report",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(12.dp))
    }

    if (showOfflineSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOfflineSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark
        ) {
            OfflineKaamPickerContent(
                onStart = { tag, reason ->
                    onStartOffline(tag, reason)
                    showOfflineSheet = false
                },
                onCancel = { showOfflineSheet = false }
            )
        }
    }

    if (showWorkReasonSheet) {
        ModalBottomSheet(
            onDismissRequest = { showWorkReasonSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SurfaceDark
        ) {
            WorkReasonPickerContent(
                currentReason = activeWorkReason,
                onSelect = { reason ->
                    onSetWorkReason(reason)
                    showWorkReasonSheet = false
                }
            )
        }
    }
}
