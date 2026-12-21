package com.focusaudit.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.focusaudit.app.data.model.AppCategory

@Entity(tableName = "app_categories")
data class AppCategoryEntity(
    @PrimaryKey
    val packageName: String,
    val appName: String,
    val category: String = AppCategory.NEUTRAL.name,
    val isUserOverride: Boolean = false
)
