package com.focusai.data

import androidx.room.Entity

@Entity(
    tableName = "daily_usage",
    primaryKeys = ["date", "packageName"]
)
data class DailyUsageEntity(
    val date: String,
    val packageName: String,
    val durationMillis: Long,
    val longestSessionMillis: Long
)

@Entity(tableName = "daily_usage_days")
data class DailyUsageSnapshotEntity(
    @androidx.room.PrimaryKey val date: String,
    val capturedAtMillis: Long
)
