package com.focusai.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.room.Room
import com.focusai.data.FocusDatabase
import com.focusai.data.FocusPreferences
import com.focusai.data.UsageRepository
import kotlinx.coroutines.flow.first

class UsageRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val preferences = FocusPreferences(applicationContext)
        if (!preferences.monitoringEnabled.first()) return Result.success()

        val db = Room.databaseBuilder(
            applicationContext,
            FocusDatabase::class.java,
            "focus-ai.db"
        ).build()
        return try {
            val repository = UsageRepository(applicationContext, db.usageDao())
            if (repository.hasUsageAccess()) repository.refreshRecentDays()
            Result.success()
        } catch (_: SecurityException) {
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        } finally {
            db.close()
        }
    }
}
