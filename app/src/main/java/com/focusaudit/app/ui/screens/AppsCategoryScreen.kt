package com.focusaudit.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focusaudit.app.data.local.entity.AppCategoryEntity
import com.focusaudit.app.data.local.entity.ContextRuleEntity
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.ContextMatchType
import com.focusaudit.app.data.repository.DefaultCategoryClassifier
import com.focusaudit.app.ui.theme.CardBorder
import com.focusaudit.app.ui.theme.CardDark
import com.focusaudit.app.ui.theme.CoralContainer
import com.focusaudit.app.ui.theme.CoralTimepass
import com.focusaudit.app.ui.theme.EmeraldContainer
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.NeutralContainer
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.SurfaceDark
import com.focusaudit.app.ui.theme.TextPrimary
import com.focusaudit.app.ui.theme.TextSecondary

private val ReviewBg = Color(0xFF0E2530)
private val ReviewFg = Color(0xFF38BDF8)

@Composable
fun AppsCategoryScreen(
    apps: List<AppCategoryEntity>,
    rules: List<ContextRuleEntity>,
    onChangeCategory: (AppCategoryEntity, AppCategory) -> Unit,
    onRefreshApps: () -> Unit,
    onAddRule: (packagePattern: String, matchType: ContextMatchType, pattern: String, category: AppCategory, label: String?) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Apps, 1 = Context Rules
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<AppCategory?>(null) }
    var showAddRuleDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(top = 18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (activeTab == 0) "Apps & Modes" else "Context Rules",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (activeTab == 0) {
                        "Browsers & mixed apps default to context-aware Review"
                    } else {
                        "Domain/keyword allowlists & blocklists (Chrome, Pinterest)"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            if (activeTab == 0) {
                IconButton(onClick = onRefreshApps) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Sync installed apps",
                        tint = TextSecondary
                    )
                }
            } else {
                IconButton(onClick = { showAddRuleDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Rule",
                        tint = EmeraldWork
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Segmented top tab switch: Apps | Context Rules
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = if (activeTab == 0) EmeraldContainer else CardDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (activeTab == 0) EmeraldWork else CardBorder),
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = 0 }
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Installed Apps (${apps.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeTab == 0) EmeraldWork else TextSecondary
                    )
                }
            }
            Surface(
                color = if (activeTab == 1) ReviewBg else CardDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (activeTab == 1) ReviewFg else CardBorder),
                modifier = Modifier
                    .weight(1f)
                    .clickable { activeTab = 1 }
            ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Context Rules (${rules.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (activeTab == 1) ReviewFg else TextSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (activeTab == 0) {
            AppsTabContent(
                apps = apps,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                selectedFilter = selectedFilter,
                onFilterChange = { selectedFilter = it },
                onChangeCategory = onChangeCategory
            )
        } else {
            RulesTabContent(
                rules = rules,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onOpenAdd = { showAddRuleDialog = true },
                onToggleRule = onToggleRule,
                onDeleteRule = onDeleteRule
            )
        }
    }

    if (showAddRuleDialog) {
        AddContextRuleDialog(
            onDismiss = { showAddRuleDialog = false },
            onSave = { pkg, matchType, pattern, cat, label ->
                onAddRule(pkg, matchType, pattern, cat, label)
                showAddRuleDialog = false
            }
        )
    }
}

@Composable
private fun AppsTabContent(
    apps: List<AppCategoryEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedFilter: AppCategory?,
    onFilterChange: (AppCategory?) -> Unit,
    onChangeCategory: (AppCategoryEntity, AppCategory) -> Unit
) {
    val filteredApps = remember(apps, searchQuery, selectedFilter) {
        apps.filter { app ->
            val matchesFilter = selectedFilter == null ||
                AppCategory.fromName(app.category) == selectedFilter
            val matchesQuery = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val workCount = remember(apps) { apps.count { AppCategory.fromName(it.category) == AppCategory.WORK } }
    val timepassCount = remember(apps) { apps.count { AppCategory.fromName(it.category) == AppCategory.TIMEPASS } }
    val reviewCount = remember(apps) { apps.count { AppCategory.fromName(it.category) == AppCategory.REVIEW } }
    val neutralCount = remember(apps) { apps.count { AppCategory.fromName(it.category) == AppCategory.NEUTRAL } }

    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search apps...") },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = TextSecondary
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CardDark,
            unfocusedContainerColor = CardDark,
            focusedBorderColor = EmeraldWork,
            unfocusedBorderColor = CardBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    )

    Spacer(Modifier.height(10.dp))

    LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChipPill("All (${apps.size})", selectedFilter == null, CardDark, TextPrimary, EmeraldWork) {
                onFilterChange(null)
            }
        }
        item {
            FilterChipPill("Review ($reviewCount)", selectedFilter == AppCategory.REVIEW, ReviewBg, ReviewFg, ReviewFg) {
                onFilterChange(AppCategory.REVIEW)
            }
        }
        item {
            FilterChipPill("Kaam ($workCount)", selectedFilter == AppCategory.WORK, EmeraldContainer, EmeraldWork, EmeraldWork) {
                onFilterChange(AppCategory.WORK)
            }
        }
        item {
            FilterChipPill("Timepass ($timepassCount)", selectedFilter == AppCategory.TIMEPASS, CoralContainer, CoralTimepass, CoralTimepass) {
                onFilterChange(AppCategory.TIMEPASS)
            }
        }
        item {
            FilterChipPill("Neutral ($neutralCount)", selectedFilter == AppCategory.NEUTRAL, NeutralContainer, TextPrimary, TextSecondary) {
                onFilterChange(AppCategory.NEUTRAL)
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    if (filteredApps.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("Koi app match nahi hua.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredApps, key = { it.packageName }) { app ->
                AppCategoryRowCard(app = app, onSelectCategory = { cat -> onChangeCategory(app, cat) })
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun RulesTabContent(
    rules: List<ContextRuleEntity>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onOpenAdd: () -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onDeleteRule: (Long) -> Unit
) {
    val filtered = remember(rules, searchQuery) {
        if (searchQuery.isBlank()) rules
        else rules.filter {
            it.pattern.contains(searchQuery, true) ||
                (it.label?.contains(searchQuery, true) == true) ||
                it.packagePattern.contains(searchQuery, true)
        }
    }

    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchChange,
        placeholder = { Text("Search domain or keyword...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CardDark,
            unfocusedContainerColor = CardDark,
            focusedBorderColor = ReviewFg,
            unfocusedBorderColor = CardBorder,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    )

    Spacer(Modifier.height(10.dp))

    Button(
        onClick = onOpenAdd,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldWork, contentColor = ObsidianBg),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Add Allowlist / Blocklist Rule", fontWeight = FontWeight.Bold)
    }

    Spacer(Modifier.height(10.dp))

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(filtered, key = { it.id }) { rule ->
            val cat = AppCategory.fromName(rule.targetCategory)
            val (badgeBg, badgeFg) = when (cat) {
                AppCategory.WORK -> EmeraldContainer to EmeraldWork
                AppCategory.TIMEPASS -> CoralContainer to CoralTimepass
                AppCategory.REVIEW -> ReviewBg to ReviewFg
                AppCategory.NEUTRAL -> NeutralContainer to TextSecondary
            }
            Surface(
                color = CardDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = rule.pattern,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(cat.shortLabel, style = MaterialTheme.typography.labelMedium, color = badgeFg)
                            }
                        }
                        val scopeText = if (rule.packagePattern == "*") "All browsers/mixed" else rule.packagePattern.substringAfterLast('.')
                        Text(
                            text = "${rule.matchType} • $scopeText${if (rule.isUserCreated) " • Custom" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = rule.isEnabled,
                        onCheckedChange = { onToggleRule(rule.id, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = EmeraldWork)
                    )
                    IconButton(onClick = { onDeleteRule(rule.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete rule", tint = TextSecondary)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun AddContextRuleDialog(
    onDismiss: () -> Unit,
    onSave: (packagePattern: String, matchType: ContextMatchType, pattern: String, category: AppCategory, label: String?) -> Unit
) {
    var pattern by remember { mutableStateOf("") }
    var matchType by remember { mutableStateOf(ContextMatchType.DOMAIN) }
    var targetCategory by remember { mutableStateOf(AppCategory.WORK) }
    var scopePackage by remember { mutableStateOf("*") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("New Context Rule", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ContextMatchType.DOMAIN, ContextMatchType.KEYWORD).forEach { type ->
                        val selected = type == matchType
                        Surface(
                            color = if (selected) ReviewBg else CardDark,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) ReviewFg else CardBorder),
                            modifier = Modifier.weight(1f).clickable { matchType = type }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(type.label, color = if (selected) ReviewFg else TextSecondary, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = pattern,
                    onValueChange = { pattern = it },
                    label = { Text(if (matchType == ContextMatchType.DOMAIN) "Domain (e.g. figma.com)" else "Keyword (e.g. wireframe)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldWork,
                        unfocusedBorderColor = CardBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Classify as", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(AppCategory.WORK, AppCategory.TIMEPASS, AppCategory.REVIEW).forEach { cat ->
                        val selected = cat == targetCategory
                        val fg = when (cat) {
                            AppCategory.WORK -> EmeraldWork
                            AppCategory.TIMEPASS -> CoralTimepass
                            else -> ReviewFg
                        }
                        Surface(
                            color = if (selected) fg.copy(alpha = 0.16f) else CardDark,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) fg else CardBorder),
                            modifier = Modifier.weight(1f).clickable { targetCategory = cat }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                Text(cat.shortLabel, color = if (selected) fg else TextSecondary, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                Text("Scope", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("*" to "Global", "com.android.chrome" to "Chrome", "com.pinterest" to "Pinterest").forEach { (pkg, lbl) ->
                        val selected = scopePackage == pkg
                        Surface(
                            color = if (selected) NeutralContainer else CardDark,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (selected) TextPrimary else CardBorder),
                            modifier = Modifier.weight(1f).clickable { scopePackage = pkg }
                        ) {
                            Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                Text(lbl, color = if (selected) TextPrimary else TextSecondary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = pattern.trim().length >= 2,
                onClick = { onSave(scopePackage, matchType, pattern.trim(), targetCategory, null) }
            ) {
                Text("Save Rule", color = EmeraldWork, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    selectedBorder: Color,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) selectedBg else CardDark,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (selected) selectedBorder else CardBorder),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) selectedFg else TextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun AppCategoryRowCard(
    app: AppCategoryEntity,
    onSelectCategory: (AppCategory) -> Unit
) {
    val currentCategory = AppCategory.fromName(app.category)
    val isMixed = remember(app.packageName, app.appName) {
        DefaultCategoryClassifier.isMixedContextApp(app.packageName, app.appName)
    }
    val context = LocalContext.current
    val iconBitmap = remember(app.packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(app.packageName)
            drawable.toSafeImageBitmap(96)
        }.getOrNull()
    }

    Surface(
        color = CardDark,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.appName,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(NeutralContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Apps, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = app.appName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isMixed) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ReviewBg)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text("Context", style = MaterialTheme.typography.labelMedium, color = ReviewFg)
                            }
                        }
                    }
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CategorySegmentButton("Kaam", currentCategory == AppCategory.WORK, EmeraldContainer, EmeraldWork, EmeraldWork, { onSelectCategory(AppCategory.WORK) }, Modifier.weight(1f))
                CategorySegmentButton("Timepass", currentCategory == AppCategory.TIMEPASS, CoralContainer, CoralTimepass, CoralTimepass, { onSelectCategory(AppCategory.TIMEPASS) }, Modifier.weight(1f))
                CategorySegmentButton("Review", currentCategory == AppCategory.REVIEW, ReviewBg, ReviewFg, ReviewFg, { onSelectCategory(AppCategory.REVIEW) }, Modifier.weight(1f))
                CategorySegmentButton("Neutral", currentCategory == AppCategory.NEUTRAL, NeutralContainer, TextPrimary, TextSecondary, { onSelectCategory(AppCategory.NEUTRAL) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CategorySegmentButton(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    activeBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) activeBg else ObsidianBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) activeBorder else CardBorder),
        modifier = modifier.clickable { onClick() }
    ) {
        Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) activeFg else TextSecondary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

private fun Drawable.toSafeImageBitmap(sizePx: Int): ImageBitmap {
    if (this is BitmapDrawable && this.bitmap != null) {
        return Bitmap.createScaledBitmap(this.bitmap, sizePx, sizePx, true).asImageBitmap()
    }
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    return bitmap.asImageBitmap()
}
