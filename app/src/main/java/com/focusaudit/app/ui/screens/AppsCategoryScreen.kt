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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.ui.theme.CardBorder
import com.focusaudit.app.ui.theme.CardDark
import com.focusaudit.app.ui.theme.CoralContainer
import com.focusaudit.app.ui.theme.CoralTimepass
import com.focusaudit.app.ui.theme.EmeraldContainer
import com.focusaudit.app.ui.theme.EmeraldWork
import com.focusaudit.app.ui.theme.NeutralContainer
import com.focusaudit.app.ui.theme.ObsidianBg
import com.focusaudit.app.ui.theme.TextPrimary
import com.focusaudit.app.ui.theme.TextSecondary

@Composable
fun AppsCategoryScreen(
    apps: List<AppCategoryEntity>,
    onChangeCategory: (AppCategoryEntity, AppCategory) -> Unit,
    onRefreshApps: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf<AppCategory?>(null) }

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
    val neutralCount = remember(apps) { apps.count { AppCategory.fromName(it.category) == AppCategory.NEUTRAL } }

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
            Column {
                Text(
                    text = "App Categories",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Har app ko Kaam, Timepass ya Neutral set karein",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            IconButton(onClick = onRefreshApps) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Sync installed apps",
                    tint = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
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

        Spacer(Modifier.height(12.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChipPill(
                    label = "All (${apps.size})",
                    selected = selectedFilter == null,
                    selectedBg = CardDark,
                    selectedFg = TextPrimary,
                    selectedBorder = EmeraldWork,
                    onClick = { selectedFilter = null }
                )
            }
            item {
                FilterChipPill(
                    label = "Kaam ($workCount)",
                    selected = selectedFilter == AppCategory.WORK,
                    selectedBg = EmeraldContainer,
                    selectedFg = EmeraldWork,
                    selectedBorder = EmeraldWork,
                    onClick = { selectedFilter = AppCategory.WORK }
                )
            }
            item {
                FilterChipPill(
                    label = "Timepass ($timepassCount)",
                    selected = selectedFilter == AppCategory.TIMEPASS,
                    selectedBg = CoralContainer,
                    selectedFg = CoralTimepass,
                    selectedBorder = CoralTimepass,
                    onClick = { selectedFilter = AppCategory.TIMEPASS }
                )
            }
            item {
                FilterChipPill(
                    label = "Neutral ($neutralCount)",
                    selected = selectedFilter == AppCategory.NEUTRAL,
                    selectedBg = NeutralContainer,
                    selectedFg = TextPrimary,
                    selectedBorder = TextSecondary,
                    onClick = { selectedFilter = AppCategory.NEUTRAL }
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Koi app match nahi hua.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    AppCategoryRowCard(
                        app = app,
                        onSelectCategory = { cat -> onChangeCategory(app, cat) }
                    )
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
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
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NeutralContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategorySegmentButton(
                    label = "Kaam",
                    selected = currentCategory == AppCategory.WORK,
                    activeBg = EmeraldContainer,
                    activeFg = EmeraldWork,
                    activeBorder = EmeraldWork,
                    onClick = { onSelectCategory(AppCategory.WORK) },
                    modifier = Modifier.weight(1f)
                )
                CategorySegmentButton(
                    label = "Timepass",
                    selected = currentCategory == AppCategory.TIMEPASS,
                    activeBg = CoralContainer,
                    activeFg = CoralTimepass,
                    activeBorder = CoralTimepass,
                    onClick = { onSelectCategory(AppCategory.TIMEPASS) },
                    modifier = Modifier.weight(1f)
                )
                CategorySegmentButton(
                    label = "Neutral",
                    selected = currentCategory == AppCategory.NEUTRAL,
                    activeBg = NeutralContainer,
                    activeFg = TextPrimary,
                    activeBorder = TextSecondary,
                    onClick = { onSelectCategory(AppCategory.NEUTRAL) },
                    modifier = Modifier.weight(1f)
                )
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
        Box(
            modifier = Modifier.padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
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
