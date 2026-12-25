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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusaudit.app.data.model.PresetTags
import com.focusaudit.app.ui.components.PermissionStatusPill
import com.focusaudit.app.ui.theme.AmberContainer
import com.focusaudit.app.ui.theme.AmberOffline
import com.focusaudit.app.ui.theme.CardBorder
import com.focusaudit.app.ui.theme.CardDark
import com.focusaudit.app.ui.theme.CoralTimepass
import com.focusaudit.app.ui.theme.EmeraldContainer
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.SurfaceDark
import com.focusaudit.app.ui.theme.TextPrimary
import com.focusaudit.app.ui.theme.TextSecondary
import com.focusaudit.app.util.PermissionStatus
import com.focusaudit.app.util.PermissionUtils

@Composable
fun SettingsScreen(
    thresholdMinutes: Int,
    monitoringEnabled: Boolean,
    contextSignalsEnabled: Boolean,
    webhookUrl: String,
    permissions: PermissionStatus,
    onSetThreshold: (Int) -> Unit,
    onToggleMonitoring: (Boolean) -> Unit,
    onToggleContextSignals: (Boolean) -> Unit,
    onSaveWebhookUrl: (String) -> Unit,
    onOpenPermissions: () -> Unit,
    onPreviewOverlay: () -> Unit,
    onTestReportNotification: () -> Unit,
    onClearHistory: () -> Unit
) {
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }
    var webhookDraft by remember(webhookUrl) { mutableStateOf(webhookUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 18.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge)
        Text(
            text = "Offline-first • Room DB • Zero trackers • Zero 3rd-party SDKs",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(Modifier.height(18.dp))

        // Background Tracking Toggle
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Background Usage Tracking", style = MaterialTheme.typography.titleMedium)
                    Text("Har 5 sec mein active app + context detect karta hai.", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = monitoringEnabled,
                    onCheckedChange = onToggleMonitoring,
                    colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = EmeraldWork)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Optional Context Signals (Accessibility + Notification Listener)
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Context Signals (Optional)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = contextSignalsEnabled,
                        onCheckedChange = onToggleContextSignals,
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = Color(0xFF38BDF8))
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Chrome/Pinterest ka actual Kaam vs Timepass pehchanne ke liye optional readers. Sirf domain aur safe keywords padhta hai.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { runCatching { context.startActivity(PermissionUtils.accessibilitySettingsIntent()) } }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Browser Domain & Title Reader", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("Accessibility (Chrome, Firefox, Pinterest)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    PermissionStatusPill(granted = permissions.accessibilityContext)
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { runCatching { context.startActivity(PermissionUtils.notificationListenerSettingsIntent()) } }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notification Topic Hints", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        Text("Optional • Discards raw message body", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                    PermissionStatusPill(granted = permissions.notificationContext)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Timepass Interruption Threshold (5 / 10 / 15 min)
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Timepass Interruption Threshold", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("Continuous Timepass chalne ke kitne minute baad 'Kispe & Kyun?' overlay aaye:", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PresetTags.thresholdOptionsMinutes.forEach { mins ->
                        val selected = mins == thresholdMinutes
                        Surface(
                            color = if (selected) EmeraldContainer else ObsidianBg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (selected) EmeraldWork else CardBorder),
                            modifier = Modifier.weight(1f).clickable { onSetThreshold(mins) }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$mins min",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) EmeraldWork else TextSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Optional Webhook EOD Report Delivery (Offline-First Queue)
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
                    Text("Optional EOD Report Webhook", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Khali chhodo to 100% local offline export rahega. URL doge to WorkManager network aane par queued JSON report auto-send karega.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = webhookDraft,
                    onValueChange = { webhookDraft = it },
                    placeholder = { Text("https://your-endpoint.example/focusaudit") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldWork,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onSaveWebhookUrl(webhookDraft) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldWork, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (webhookDraft.isBlank()) "Keep 100% Local Only" else "Save Webhook URL", fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Daily Night Report Info
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Alarm, contentDescription = null, tint = AmberOffline, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily Night Report Schedule", style = MaterialTheme.typography.titleMedium)
                    Text("Roz raat 9:30 PM — AlarmManager + WorkManager backup", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Test & Preview
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Test & Preview", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("Overlay aur 9:30 PM notification turant check karein.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onPreviewOverlay,
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = null, tint = EmeraldWork, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Overlay", color = TextPrimary)
                    }
                    OutlinedButton(
                        onClick = onTestReportNotification,
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = AmberOffline, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test 9:30 PM", color = TextPrimary)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Privacy & Battery Guardrails Card
        Surface(
            color = Color(0xFF0E2530),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy & Battery Guardrails", style = MaterialTheme.typography.titleMedium, color = Color(0xFF7DD3FC))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "• Password fields, OTPs, emails & query params are never read or saved.\n• Context reader is throttled (1.5s) and only checks mixed apps/browsers.\n• Tracking pauses when screen is off; sync waits for network via WorkManager.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Surface(
            color = CardDark,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth().clickable { onOpenPermissions() }
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = if (permissions.allCoreGranted) EmeraldWork else AmberOffline, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Permissions & Setup Guide", style = MaterialTheme.typography.titleMedium)
                    Text(if (permissions.allCoreGranted) "Saari core permissions granted" else "Kuch permissions pending hain", style = MaterialTheme.typography.bodyMedium)
                }
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
            }
        }

        Spacer(Modifier.height(14.dp))

        Surface(
            color = AmberContainer,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, AmberOffline.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth().clickable {
                runCatching { context.startActivity(PermissionUtils.appDetailsSettingsIntent(context)) }
            }
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = AmberOffline, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Vivo / Funtouch OS Tip", style = MaterialTheme.typography.titleMedium, color = AmberOffline)
                    Text("Tap karke App Info kholo → Battery → Unrestricted & Background power allow karein.", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        OutlinedButton(
            onClick = { showClearDialog = true },
            border = BorderStroke(1.dp, CoralTimepass.copy(alpha = 0.6f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralTimepass, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Clear Local Usage History", color = CoralTimepass, fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(24.dp))
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SurfaceDark,
            title = { Text("Delete all local history?", color = TextPrimary) },
            text = { Text("Saare recorded usage sessions, daily summaries aur queued reports delete ho jayenge. Rules safe rahengi.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { onClearHistory(); showClearDialog = false }) {
                    Text("Delete", color = CoralTimepass, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
