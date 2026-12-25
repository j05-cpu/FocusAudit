package com.focusaudit.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.focusaudit.app.service.NotificationHelper
import com.focusaudit.app.ui.navigation.Screen
import com.focusaudit.app.ui.screens.AppsCategoryScreen
import com.focusaudit.app.ui.screens.DashboardScreen
import com.focusaudit.app.ui.screens.NightReportScreen
import com.focusaudit.app.ui.screens.OnboardingScreen
import com.focusaudit.app.ui.screens.SettingsScreen
import com.focusaudit.app.ui.theme.EmeraldContainer
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.FocusAuditTheme
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.SurfaceDark
import com.focusaudit.app.ui.theme.TextSecondary
import com.focusaudit.app.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private var pendingRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRoute = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_ROUTE)

        setContent {
            FocusAuditTheme {
                FocusAuditRoot(
                    viewModel = viewModel,
                    pendingRoute = pendingRoute,
                    onConsumeRoute = { pendingRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRoute = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_ROUTE)
    }
}

private data class BottomNavItem(
    val screen: Screen,
    val icon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(Screen.Dashboard, Icons.Rounded.Home),
    BottomNavItem(Screen.Apps, Icons.Rounded.Apps),
    BottomNavItem(Screen.Report, Icons.Rounded.Assessment),
    BottomNavItem(Screen.Settings, Icons.Rounded.Settings)
)

@Composable
private fun FocusAuditRoot(
    viewModel: MainViewModel,
    pendingRoute: String?,
    onConsumeRoute: () -> Unit
) {
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val liveState by viewModel.liveState.collectAsStateWithLifecycle()
    val reportState by viewModel.reportState.collectAsStateWithLifecycle()
    val appCategories by viewModel.appCategories.collectAsStateWithLifecycle()
    val contextRules by viewModel.contextRules.collectAsStateWithLifecycle()
    val pendingReports by viewModel.pendingReports.collectAsStateWithLifecycle()
    val thresholdMinutes by viewModel.thresholdMinutes.collectAsStateWithLifecycle()
    val monitoringEnabled by viewModel.monitoringEnabled.collectAsStateWithLifecycle()
    val contextSignalsEnabled by viewModel.contextSignalsEnabled.collectAsStateWithLifecycle()
    val webhookUrl by viewModel.webhookUrl.collectAsStateWithLifecycle()
    val onboardingDone by viewModel.onboardingDone.collectAsStateWithLifecycle()
    val activeOffline by viewModel.activeOffline.collectAsStateWithLifecycle()
    val offlineElapsedMs by viewModel.offlineElapsedMs.collectAsStateWithLifecycle()
    val activeWorkReason by viewModel.activeWorkReason.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val startDestination = if (onboardingDone && permissions.usageAccess) {
        Screen.Dashboard.route
    } else {
        Screen.Onboarding.route
    }

    LaunchedEffect(pendingRoute) {
        if (pendingRoute != null) {
            navController.navigate(pendingRoute) {
                launchSingleTop = true
                popUpTo(Screen.Dashboard.route) { saveState = true }
            }
            onConsumeRoute()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute != Screen.Onboarding.route

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = ObsidianBg,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = SurfaceDark,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentRoute == item.screen.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(item.screen.route) {
                                        popUpTo(Screen.Dashboard.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(imageVector = item.icon, contentDescription = item.screen.label) },
                            label = { Text(item.screen.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = EmeraldWork,
                                selectedTextColor = EmeraldWork,
                                indicatorColor = EmeraldContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(navController = navController, startDestination = startDestination) {
                composable(Screen.Onboarding.route) {
                    OnboardingScreen(
                        permissions = permissions,
                        onRefreshPermissions = { viewModel.refreshPermissions() },
                        onContinue = {
                            viewModel.completeOnboarding()
                            navController.navigate(Screen.Dashboard.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        liveState = liveState,
                        reportState = reportState,
                        permissions = permissions,
                        thresholdMinutes = thresholdMinutes,
                        activeOffline = activeOffline,
                        offlineElapsedMs = offlineElapsedMs,
                        activeWorkReason = activeWorkReason,
                        statusBanner = statusBanner,
                        onDismissBanner = { viewModel.clearStatusBanner() },
                        onMarkCurrentAs = { cat -> viewModel.markCurrentAs(cat) },
                        onFlipLastBlock = { viewModel.flipLastBlock() },
                        onReadClipboardContext = { viewModel.readClipboardContext() },
                        onStartOffline = { tag, reason -> viewModel.startOfflineKaam(tag, reason) },
                        onStopOffline = { viewModel.stopOfflineKaam() },
                        onSetWorkReason = { reason -> viewModel.setActiveWorkReason(reason) },
                        onOpenReport = {
                            navController.navigate(Screen.Report.route) {
                                popUpTo(Screen.Dashboard.route) { saveState = true }
                                launchSingleTop = true
                            }
                        },
                        onOpenSetup = { navController.navigate(Screen.Onboarding.route) },
                        onOpenApps = {
                            navController.navigate(Screen.Apps.route) {
                                popUpTo(Screen.Dashboard.route) { saveState = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(Screen.Apps.route) {
                    AppsCategoryScreen(
                        apps = appCategories,
                        rules = contextRules,
                        onChangeCategory = { app, cat -> viewModel.setAppCategory(app, cat) },
                        onRefreshApps = { viewModel.syncAppsNow() },
                        onAddRule = { pkg, type, pattern, cat, lbl ->
                            viewModel.addContextRule(pkg, type, pattern, cat, lbl)
                        },
                        onToggleRule = { id, enabled -> viewModel.toggleRuleEnabled(id, enabled) },
                        onDeleteRule = { id -> viewModel.deleteRule(id) }
                    )
                }

                composable(Screen.Report.route) {
                    NightReportScreen(
                        reportState = reportState,
                        pendingReports = pendingReports,
                        onBuildShareText = { viewModel.buildShareableReportText() },
                        onQueueAndExportNow = { viewModel.queueAndExportReportNow() },
                        onRetrySync = { viewModel.retryPendingSync() }
                    )
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        thresholdMinutes = thresholdMinutes,
                        monitoringEnabled = monitoringEnabled,
                        contextSignalsEnabled = contextSignalsEnabled,
                        webhookUrl = webhookUrl,
                        permissions = permissions,
                        onSetThreshold = { mins -> viewModel.setThresholdMinutes(mins) },
                        onToggleMonitoring = { enabled -> viewModel.setMonitoringEnabled(enabled) },
                        onToggleContextSignals = { enabled -> viewModel.setContextSignalsEnabled(enabled) },
                        onSaveWebhookUrl = { url -> viewModel.setWebhookUrl(url) },
                        onOpenPermissions = { navController.navigate(Screen.Onboarding.route) },
                        onPreviewOverlay = { viewModel.previewOverlay() },
                        onTestReportNotification = { viewModel.triggerTestNightReport() },
                        onClearHistory = { viewModel.clearAllHistory() }
                    )
                }
            }
        }
    }
}
