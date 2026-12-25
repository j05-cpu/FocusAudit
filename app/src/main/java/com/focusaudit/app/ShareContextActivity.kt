package com.focusaudit.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.ContextMatchType
import com.focusaudit.app.data.model.ContextSignal
import com.focusaudit.app.data.model.SignalSource
import com.focusaudit.app.service.ContextSignalBus
import com.focusaudit.app.service.UsageMonitorService
import com.focusaudit.app.ui.theme.CardBorder
import com.focusaudit.app.ui.theme.CardDark
import com.focusaudit.app.ui.theme.CoralTimepass
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.FocusAuditTheme
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.TextPrimary
import com.focusaudit.app.ui.theme.TextSecondary
import com.focusaudit.app.util.ContextSanitizer
import kotlinx.coroutines.launch

/**
 * Lightweight share-target Activity so users can share a link/page from Chrome or Pinterest
 * directly to FocusAudit to classify the context and optionally save a permanent rule.
 */
class ShareContextActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedText = if (intent?.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            null
        }
        val sharedSubject = intent?.getStringExtra(Intent.EXTRA_SUBJECT)
        val safeDomain = ContextSanitizer.extractDomain(sharedText) ?: ContextSanitizer.extractDomain(sharedSubject)
        val safeKeyword = ContextSanitizer.sanitizeSnippet(sharedSubject ?: sharedText, 48)
        val app = application as FocusAuditApp

        setContent {
            FocusAuditTheme {
                val scope = rememberCoroutineScope()
                var detectedTag by remember { mutableStateOf(safeDomain ?: safeKeyword ?: "Unknown context") }
                val activePkg = app.repository.liveState.value.currentPackage ?: "com.android.chrome"

                LaunchedEffect(Unit) {
                    if (safeDomain != null || safeKeyword != null) {
                        ContextSignalBus.publish(
                            ContextSignal(
                                packageName = activePkg,
                                appName = app.repository.resolveAppName(activePkg),
                                domain = safeDomain,
                                shareTag = safeDomain ?: safeKeyword,
                                titleSnippet = safeKeyword,
                                source = SignalSource.SHARE
                            )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xAA05080C))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = CardDark,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(22.dp)) {
                            Text(
                                text = "FOCUSAUDIT • CONTEXT CLASSIFY",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldWork
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = detectedTag,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Sirf clean domain/keyword save hoga — koi raw URL query ya password nahi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val matchType = if (safeDomain != null) ContextMatchType.DOMAIN else ContextMatchType.KEYWORD
                                            val pattern = safeDomain ?: safeKeyword
                                            if (!pattern.isNullOrBlank()) {
                                                app.repository.addOrUpdateRule("*", matchType, pattern, AppCategory.WORK, pattern)
                                            }
                                            UsageMonitorService.overrideCurrent(
                                                this@ShareContextActivity,
                                                AppCategory.WORK,
                                                safeDomain ?: safeKeyword
                                            )
                                            finish()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldWork,
                                        contentColor = ObsidianBg
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Mark Kaam", fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = {
                                        scope.launch {
                                            val matchType = if (safeDomain != null) ContextMatchType.DOMAIN else ContextMatchType.KEYWORD
                                            val pattern = safeDomain ?: safeKeyword
                                            if (!pattern.isNullOrBlank()) {
                                                app.repository.addOrUpdateRule("*", matchType, pattern, AppCategory.TIMEPASS, pattern)
                                            }
                                            UsageMonitorService.overrideCurrent(
                                                this@ShareContextActivity,
                                                AppCategory.TIMEPASS,
                                                safeDomain ?: safeKeyword
                                            )
                                            finish()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoralTimepass,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Timepass", fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { finish() },
                                border = BorderStroke(1.dp, CardBorder),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Close", color = TextSecondary)
                            }
                            TextButton(
                                onClick = {
                                    val launch = Intent(this@ShareContextActivity, MainActivity::class.java)
                                    startActivity(launch)
                                    finish()
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Open FocusAudit", color = EmeraldWork)
                            }
                        }
                    }
                }
            }
        }
    }
}
