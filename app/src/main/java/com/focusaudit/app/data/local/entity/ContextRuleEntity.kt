package com.focusaudit.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.focusaudit.app.data.model.AppCategory
import com.focusaudit.app.data.model.ContextMatchType

@Entity(
    tableName = "context_rules",
    indices = [
        Index(value = ["matchType", "pattern"]),
        Index(value = ["packagePattern"])
    ]
)
data class ContextRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    /** "*" for global rule, or specific package like "com.android.chrome" / "com.pinterest". */
    val packagePattern: String = "*",
    val matchType: String = ContextMatchType.DOMAIN.name,
    /** Normalized lowercase domain (e.g. "github.com") or keyword (e.g. "wireframe"). */
    val pattern: String,
    val targetCategory: String = AppCategory.WORK.name,
    val label: String? = null,
    val isEnabled: Boolean = true,
    val isUserCreated: Boolean = true,
    val priority: Int = 100
)
