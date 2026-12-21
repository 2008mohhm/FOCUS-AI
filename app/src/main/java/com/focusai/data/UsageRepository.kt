package com.focusai.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import androidx.core.content.getSystemService
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class UsageRepository(
    private val context: Context,
    private val dao: UsageDao
) {
    @Volatile
    private var appLabels: Map<String, String>? = null

    private val packageManager: PackageManager
        get() = context.packageManager

    fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService<AppOpsManager>() ?: return false
        return appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        ) == AppOpsManager.MODE_ALLOWED
    }

    fun launchableApps(): Map<String, String> {
        appLabels?.let { return it }
        return synchronized(this) {
            appLabels ?: run {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
                    .mapNotNull { resolveInfo ->
                        val info = resolveInfo.activityInfo?.applicationInfo ?: return@mapNotNull null
                        info.packageName to packageManager.getApplicationLabel(info).toString()
                    }
                    .toMap()
                    .also { appLabels = it }
            }
        }
    }

    suspend fun refreshRecentDays(days: Int = 7) = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext

        val apps = launchableApps()
        val packages = apps.keys
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        for (offset in (days - 1 downTo 0)) {
            val date = today.minusDays(offset.toLong())
            if (date != today && dao.hasSnapshot(date.toString())) continue
            val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                .coerceAtMost(System.currentTimeMillis())
            if (end <= start) continue

            val events = readEvents(start - DAY_MILLIS, end)
            val totals = UsageEventAggregator.aggregate(events, start, end, packages)
            dao.replaceDate(
                date.toString(),
                totals.map { (packageName, duration) ->
                    DailyUsageEntity(
                        date.toString(),
                        packageName,
                        duration.totalMillis,
                        duration.longestSessionMillis
                    )
                }
            )
        }
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        dao.deleteAll()
        dao.deleteAllSnapshots()
    }

    fun appLabel(packageName: String): String =
        launchableApps()[packageName] ?: packageName

    fun observeSince(fromDate: String): Flow<List<DailyUsageEntity>> =
        dao.observeSince(fromDate)

    private fun readEvents(startMillis: Long, endMillis: Long): List<ForegroundEvent> {
        val manager = context.getSystemService<UsageStatsManager>() ?: return emptyList()
        val usageEvents = manager.queryEvents(startMillis, endMillis)
        val event = UsageEvents.Event()
        val result = mutableListOf<ForegroundEvent>()
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val resumed = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> true
                UsageEvents.Event.ACTIVITY_PAUSED -> false
                else -> continue
            }
            val packageName = event.packageName ?: continue
            result += ForegroundEvent(
                event.timeStamp,
                packageName,
                resumed,
                event.className ?: packageName
            )
        }
        return result
    }

    private companion object {
        const val DAY_MILLIS = 24 * 60 * 60 * 1000L
    }
}
