package com.focusmate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val startedAtMillis: Long,
    val completedAtMillis: Long,
    val dateKey: String, // ISO-8601 local date: YYYY-MM-DD
    val linkedTaskTitle: String? = null,
    val blockedAppsCount: Int = 0
)
