package com.focusai.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val dueEpochDay: Long?,
    val priority: Int,
    val repeatRule: String,
    val dayPart: String,
    val isCompleted: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedAtMillis: Long? = null
) {
    fun nextOccurrence(): TaskEntity? {
        val days = when (repeatRule) {
            RepeatRule.DAILY.name -> 1L
            RepeatRule.WEEKLY.name -> 7L
            else -> return null
        }
        val today = LocalDate.now().toEpochDay()
        val base = maxOf(dueEpochDay ?: today, today)
        return copy(
            id = UUID.randomUUID().toString(),
            dueEpochDay = base + days,
            isCompleted = false,
            createdAtMillis = System.currentTimeMillis(),
            completedAtMillis = null
        )
    }
}

enum class RepeatRule { NEVER, DAILY, WEEKLY }
enum class DayPart { ANYTIME, MORNING, EVENING }
