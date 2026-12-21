package com.focusai.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.focusai.data.DayPart
import com.focusai.data.FocusPreferences
import com.focusai.data.RepeatRule
import com.focusai.data.TaskEntity
import com.focusai.data.TaskRepository
import com.focusai.data.UsageRepository
import com.focusai.data.DailyUsageEntity
import com.focusai.work.UsageWorkScheduler
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FocusViewModel(
    private val tasksRepository: TaskRepository,
    private val usageRepository: UsageRepository,
    private val preferences: FocusPreferences,
    private val appContext: Context
) : ViewModel() {
    val tasks = tasksRepository.tasks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val usageRows: StateFlow<List<DailyUsageEntity>> = run {
        val weekStart = LocalDate.now().minusDays(6).toString()
        usageRepositoryRows(weekStart)
    }
    val monitoringEnabled = preferences.monitoringEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        false
    )

    private val _hasUsageAccess = MutableStateFlow(usageRepository.hasUsageAccess())
    val hasUsageAccess = _hasUsageAccess.asStateFlow()
    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private fun usageRepositoryRows(fromDate: String): StateFlow<List<DailyUsageEntity>> =
        usageRepository.observeSince(fromDate).stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    fun refreshAccessAndUsage() {
        viewModelScope.launch {
            _hasUsageAccess.value = usageRepository.hasUsageAccess()
            if (_hasUsageAccess.value && monitoringEnabled.value) refreshUsage()
        }
    }

    fun refreshUsage() {
        if (!_hasUsageAccess.value) return
        viewModelScope.launch {
            _refreshing.value = true
            _error.value = null
            try {
                usageRepository.refreshRecentDays()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _error.value = exception.localizedMessage ?: "تعذر تحديث إحصاءات الاستخدام."
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun setMonitoringEnabled(enabled: Boolean) {
        launchSafely {
            preferences.setMonitoringEnabled(enabled)
            if (enabled) {
                UsageWorkScheduler.schedule(appContext)
                refreshAccessAndUsage()
            } else {
                UsageWorkScheduler.stop(appContext)
            }
        }
    }

    fun addTask(
        title: String,
        dueDate: LocalDate?,
        priority: Int,
        repeat: RepeatRule,
        dayPart: DayPart
    ) {
        launchSafely {
            tasksRepository.add(
                TaskEntity(
                    title = title.trim(),
                    dueEpochDay = dueDate?.toEpochDay(),
                    priority = priority,
                    repeatRule = repeat.name,
                    dayPart = dayPart.name
                )
            )
        }
    }

    fun setTaskCompleted(id: String, completed: Boolean) {
        launchSafely { tasksRepository.setCompleted(id, completed) }
    }

    fun deleteAllData() {
        launchSafely {
            UsageWorkScheduler.stop(appContext)
            tasksRepository.deleteAll()
            usageRepository.deleteAll()
            preferences.setMonitoringEnabled(false)
        }
    }

    fun labelFor(packageName: String): String = usageRepository.appLabel(packageName)

    private fun launchSafely(action: suspend () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                _error.value = exception.localizedMessage ?: "تعذر حفظ التغييرات."
            }
        }
    }
}
