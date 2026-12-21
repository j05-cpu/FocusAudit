package com.focusaudit.app.ui.navigation

sealed class Screen(val route: String, val label: String) {
    data object Onboarding : Screen("onboarding", "Setup")
    data object Dashboard : Screen("dashboard", "Home")
    data object Apps : Screen("apps", "Apps")
    data object Report : Screen("report", "Report")
    data object Settings : Screen("settings", "Settings")
}
