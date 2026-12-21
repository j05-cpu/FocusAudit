package com.focusaudit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FocusAuditDarkScheme = darkColorScheme(
    primary = EmeraldWork,
    onPrimary = ObsidianBg,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldWork,
    secondary = AmberOffline,
    onSecondary = ObsidianBg,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOffline,
    tertiary = AccentTeal,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = CardDark,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    error = CoralTimepass,
    onError = TextPrimary,
    errorContainer = CoralContainer,
    onErrorContainer = CoralTimepass
)

@Composable
fun FocusAuditTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FocusAuditDarkScheme,
        typography = FocusAuditTypography,
        content = content
    )
}
