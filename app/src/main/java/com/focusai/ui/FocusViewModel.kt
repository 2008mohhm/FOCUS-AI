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
import com.focusai.data.AppGoalRepository
import com.focusai.data.AppGoalEntity
import com.focusai.work.UsageWorkScheduler
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.content.Intent
import com.focusai.service.DistractionMonitorService

class FocusViewModel(
    private val tasksRepository: TaskRepository,
    private val usageRepository: UsageRepository,
    private val preferences: FocusPreferences,
    private val appContext: Context,
    private val appGoalRepository: AppGoalRepository
) : ViewModel() {
    data class ChatMessage(val text: String, val fromAssistant: Boolean)

    private val _chatMessages = MutableStateFlow(
        listOf(ChatMessage(
            "مرحبًا، أنا مساعد FOCUS AI المحلي. اسألني عن وقتك، مهامك، أو أكثر التطبيقات استخدامًا.",
            true
        ))
    )
    val chatMessages = _chatMessages.asStateFlow()
    val appGoals = appGoalRepository.goals.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList()
    )
    val selectedMascot = preferences.selectedMascot.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        "NOVA"
    )
    val darkTheme = preferences.darkTheme.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        true
    )
    val reduceMotion = preferences.reduceMotion.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        false
    )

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
            appGoalRepository.deleteAll()
            preferences.setMonitoringEnabled(false)
        }
    }

    fun labelFor(packageName: String): String = usageRepository.appLabel(packageName)

    fun launchableApps(): Map<String, String> = usageRepository.launchableApps()

    fun setAppGoal(packageName: String, limitMinutes: Int) {
        launchSafely { appGoalRepository.setGoal(packageName, limitMinutes) }
    }

    fun setAppGoalEnabled(packageName: String, enabled: Boolean) {
        launchSafely { appGoalRepository.setEnabled(packageName, enabled) }
    }

    fun deleteAppGoal(packageName: String) {
        launchSafely { appGoalRepository.delete(packageName) }
    }

    fun setMascot(mascot: String) {
        launchSafely { preferences.setSelectedMascot(mascot) }
    }

    fun setDarkTheme(enabled: Boolean) {
        launchSafely { preferences.setDarkTheme(enabled) }
    }

    fun setReduceMotion(enabled: Boolean) {
        launchSafely { preferences.setReduceMotion(enabled) }
    }

    fun startDistractionMonitor() {
        val intent = Intent(appContext, DistractionMonitorService::class.java)
        appContext.startForegroundService(intent)
    }

    fun stopDistractionMonitor() {
        appContext.stopService(Intent(appContext, DistractionMonitorService::class.java))
    }

    fun sendChatMessage(message: String) {
        val cleaned = message.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            _chatMessages.value = _chatMessages.value + ChatMessage(cleaned, false)
            val reply = buildOfflineReply(cleaned)
            _chatMessages.value = _chatMessages.value + ChatMessage(reply, true)
        }
    }

    private suspend fun buildOfflineReply(question: String): String {
        val taskList = tasks.value
        val openTasks = taskList.count { !it.isCompleted }
        val completedTasks = taskList.count { it.isCompleted }
        val usageRows = usageRows.value
        val today = LocalDate.now().toString()
        val todayRows = usageRows.filter { it.date == today }
        val totalToday = todayRows.sumOf { it.durationMillis }
        val topApps = todayRows
            .sortedByDescending { it.durationMillis }
            .take(3)

        val normalized = question.lowercase()
        return when {
            normalized.contains("وقت") || normalized.contains("استهلاك") ||
                normalized.contains("هاتف") -> {
                if (todayRows.isEmpty()) {
                    "لا توجد بيانات استخدام محلية لهذا اليوم بعد. فعّل مراقبة الاستخدام ومنح صلاحية Usage Access، ثم حدّث البيانات من شاشة نشاطي."
                } else {
                    val apps = topApps.joinToString("، ") { row ->
                        "${labelFor(row.packageName)} (${formatChatDuration(row.durationMillis)})"
                    }
                    "استهلاك الهاتف المسجل اليوم هو ${formatChatDuration(totalToday)}. أكثر استخدامًا: $apps."
                }
            }
            normalized.contains("مهمة") || normalized.contains("مهام") ||
                normalized.contains("إنجاز") -> {
                if (taskList.isEmpty()) {
                    "لا توجد مهام مسجلة. أضف مهمة في قسم المهام لأبدأ بمتابعة إنجازك."
                } else {
                    "لديك حاليًا $openTasks مهمة مفتوحة و$completedTasks مهمة مكتملة."
                }
            }
            normalized.contains("تركيز") || normalized.contains("بومودورو") ||
                normalized.contains("تشتت") -> {
                    "سجل تركيزك وسيقفز أداء يومك عندما تُحدد بداية ونهاية جلسة واحدة بلا تبديل التطبيقات. وضع جلسات التركيز المؤقتة والمنع التلقائي لم يُنفّذا بعد في هذه المرحلة."
            }
            normalized.contains("خصوصية") || normalized.contains("بيانات") ||
                normalized.contains("خارج") || normalized.contains("انترنت") ||
                normalized.contains("إنترنت") -> {
                "أعمل بالكامل على الجهاز ولا أرسل أي محتوى للإنترنت في النسخة الحالية. تُحلل المهام وملخصات الاستخدام المحلية فقط."
            }
            normalized.contains("نصيحة") || normalized.contains("اقترح") ||
                normalized.contains("تحسين") -> {
                if (todayRows.isEmpty()) {
                    "ابدأ بمهام واضحة قصيرة، مثل مهمة واحدة لا تتجاوز 25 دقيقة. تزداد جودة النصائح بعد توفر بيانات الاستخدام."
                } else {
                    val top = topApps.firstOrNull()
                    val appAdvice = top?.let {
                        "ابدأ بتحديد مدة محدودة لـ${labelFor(it.packageName)}، فهو التطبيق الأعلى تسجيلًا اليوم."
                    } ?: "ابدأ بتحديد موعد واضح لأهم مهمة."
                    "قسّم عملك إلى جلسات 25 دقيقة، وخذ استراحة قصيرة بين الجلسات. $appAdvice"
                }
            }
            else -> "يمكنني تلخيص وقت الهاتف، مهامك، التطبيقات الأعلى استخدامًا، ونصائح التركيز. اسأل: «كم استهلك هاتفي؟» أو «ما مهامي؟»"
        }
    }

    private fun formatChatDuration(millis: Long): String {
        val minutes = millis / 60_000
        val hours = minutes / 60
        val remaining = minutes % 60
        return if (hours > 0) "${hours}س و${remaining}د" else "${remaining}د"
    }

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
