package com.focusaudit.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusaudit.app.ui.components.PermissionStatusPill
import com.focusaudit.app.ui.theme.AmberContainer
import com.focusaudit.app.ui.theme.AmberOffline
import com.focusaudit.app.ui.theme.CardBorder
import com.focusaudit.app.ui.theme.CardDark
import com.focusaudit.app.ui.theme.EmeraldContainer
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.TextPrimary
import com.focusaudit.app.ui.theme.TextSecondary
import com.focusaudit.app.util.PermissionStatus
import com.focusaudit.app.util.PermissionUtils

@Composable
fun OnboardingScreen(
    permissions: PermissionStatus,
    onRefreshPermissions: () -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    val grantedCount = listOf(
        permissions.usageAccess,
        permissions.overlay,
        permissions.notifications,
        permissions.batteryUnrestricted
    ).count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(EmeraldContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = EmeraldWork,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "FocusAudit Setup",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "100% Offline • Zero Cloud • Total Privacy",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldWork
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Background app tracking, mindless scrolling overlay aur 9:30 PM reality report ke liye yeh 4 permissions enable karein:",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )

        Spacer(Modifier.height(14.dp))

        // Progress badge
        Surface(
            color = CardDark,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Setup Progress",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "$grantedCount / 4 Done",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (grantedCount == 4) EmeraldWork else AmberOffline
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        PermissionStepCard(
            stepNumber = 1,
            title = "Usage Access",
            subtitle = "Active foreground app (Instagram, YouTube, Chrome) detect karne ke liye zaroori.",
            permissionTag = "PACKAGE_USAGE_STATS",
            icon = Icons.Rounded.QueryStats,
            granted = permissions.usageAccess,
            onActionClick = {
                runCatching { context.startActivity(PermissionUtils.usageAccessIntent()) }
            }
        )

        Spacer(Modifier.height(12.dp))

        PermissionStepCard(
            stepNumber = 2,
            title = "Display Over Other Apps",
            subtitle = "Timepass threshold cross hone par 'Kispe & Kyun?' floating dialog dikhane ke liye.",
            permissionTag = "SYSTEM_ALERT_WINDOW",
            icon = Icons.Rounded.Layers,
            granted = permissions.overlay,
            onActionClick = {
                runCatching { context.startActivity(PermissionUtils.overlayPermissionIntent(context)) }
            }
        )

        Spacer(Modifier.height(12.dp))

        PermissionStepCard(
            stepNumber = 3,
            title = "Post Notifications",
            subtitle = "Live Kaam vs Timepass timer aur 9:30 PM Night Report notification ke liye.",
            permissionTag = "POST_NOTIFICATIONS",
            icon = Icons.Rounded.NotificationsActive,
            granted = permissions.notifications,
            onActionClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    onRefreshPermissions()
                }
            }
        )

        Spacer(Modifier.height(12.dp))

        PermissionStepCard(
            stepNumber = 4,
            title = "Battery Optimization Exemption",
            subtitle = "Background tracking ko zinda rakhne ke liye 'Unrestricted / Don't Optimize' allow karein.",
            permissionTag = "IGNORE_BATTERY_OPTIMIZATIONS",
            icon = Icons.Rounded.BatteryChargingFull,
            granted = permissions.batteryUnrestricted,
            extraNote = "Vivo / Funtouch OS Tip: Settings → Battery → Background Power Consumption → FocusAudit ko 'Allow high background power usage' par set karein aur Autostart on rakhein.",
            onActionClick = {
                runCatching {
                    context.startActivity(PermissionUtils.batteryOptimizationIntent(context))
                }.onFailure {
                    runCatching { context.startActivity(PermissionUtils.appDetailsSettingsIntent(context)) }
                }
            }
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldWork,
                contentColor = ObsidianBg
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = if (permissions.allCoreGranted) "Start FocusAudit" else "Continue to Dashboard",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (!permissions.allCoreGranted) {
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onRefreshPermissions) {
                    Text("Re-check Permissions", color = TextSecondary)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: Int,
    title: String,
    subtitle: String,
    permissionTag: String,
    icon: ImageVector,
    granted: Boolean,
    extraNote: String? = null,
    onActionClick: () -> Unit
) {
    Surface(
        color = CardDark,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (granted) EmeraldWork.copy(alpha = 0.55f) else CardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (granted) EmeraldContainer else Color(0xFF202B3A)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (granted) EmeraldWork else TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$stepNumber. $title",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = permissionTag,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
                PermissionStatusPill(granted = granted)
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            if (extraNote != null) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberContainer)
                        .padding(10.dp)
                ) {
                    Text(
                        text = extraNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberOffline,
                        fontSize = 12.sp
                    )
                }
            }

            if (!granted) {
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onActionClick,
                    border = BorderStroke(1.dp, EmeraldWork),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Grant $title",
                        color = EmeraldWork,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
