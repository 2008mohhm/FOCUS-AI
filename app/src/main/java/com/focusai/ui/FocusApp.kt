package com.focusai.ui

import android.app.Activity
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowInsetsControllerCompat
import com.focusai.data.DayPart
import com.focusai.data.RepeatRule
import com.focusai.data.TaskEntity
import com.focusai.data.DailyUsageEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.focusai.data.AppGoalEntity

private enum class Destination(val title: String) {
    HOME("الرئيسية"),
    ACTIVITY("نشاطي"),
    FOCUS("التركيز"),
    TASKS("المهام"),
    ASSISTANT("المساعد")
}

private enum class MascotType(val key: String, val arabicName: String) {
    NOVA("NOVA", "نورا"),
    RABBIT("RABBIT", "أرنبة"),
    FOX("FOX", "ثعلب"),
    RACCOON("RACCOON", "راكون"),
    PANDA("PANDA", "باندا"),
    BEAR("BEAR", "دبدوب"),
    CAT("CAT", "قطة"),
    OWL("OWL", "بومة"),
    PENGUIN("PENGUIN", "بطريق")
}

@Composable
fun FocusApp(viewModel: FocusViewModel) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val usageRows by viewModel.usageRows.collectAsStateWithLifecycle()
    val monitoringEnabled by viewModel.monitoringEnabled.collectAsStateWithLifecycle()
    val hasUsageAccess by viewModel.hasUsageAccess.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val appGoals by viewModel.appGoals.collectAsStateWithLifecycle()
    val selectedMascot by viewModel.selectedMascot.collectAsStateWithLifecycle()
    val darkTheme by viewModel.darkTheme.collectAsStateWithLifecycle()
    val reduceMotion by viewModel.reduceMotion.collectAsStateWithLifecycle()
    var systemReduceMotion by remember(context) {
        mutableStateOf(readSystemReduceMotion(context))
    }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                systemReduceMotion = readSystemReduceMotion(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.TRANSITION_ANIMATION_SCALE),
            false,
            observer
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    val effectiveReduceMotion = reduceMotion || systemReduceMotion
    val palette = if (darkTheme) DarkFocusPalette else LightFocusPalette
    var destination by remember { mutableStateOf(Destination.HOME) }
    var showSettings by remember { mutableStateOf(false) }

    FocusDesignTheme(palette) {
        SideEffect {
            (hostView.context as? Activity)?.window?.let { window ->
                window.statusBarColor = palette.background.toArgb()
                window.navigationBarColor = palette.background.toArgb()
                WindowInsetsControllerCompat(window, hostView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                containerColor = palette.background,
                bottomBar = {
                    if (!showSettings) {
                        NavigationBar(containerColor = palette.surface) {
                            Destination.entries.forEach { item ->
                                NavigationBarItem(
                                    selected = destination == item,
                                    onClick = { destination = item },
                                    icon = {
                                        Icon(
                                            when (item) {
                                                Destination.HOME -> Icons.Outlined.Home
                                                Destination.ACTIVITY -> Icons.Outlined.Analytics
                                                Destination.FOCUS -> Icons.Outlined.TrackChanges
                                                Destination.TASKS -> Icons.Outlined.CheckCircle
                                                Destination.ASSISTANT -> Icons.Outlined.ChatBubbleOutline
                                            },
                                            contentDescription = item.title
                                        )
                                    },
                                    label = { Text(item.title, maxLines = 1) },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.primary,
                                        selectedTextColor = palette.text,
                                        indicatorColor = palette.primary.copy(alpha = 0.13f),
                                        unselectedIconColor = palette.muted,
                                        unselectedTextColor = palette.muted
                                    ),
                                    modifier = Modifier.testTag("nav_${item.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                if (showSettings) {
                    SettingsScreen(
                        monitoringEnabled = monitoringEnabled,
                        hasUsageAccess = hasUsageAccess,
                        error = error,
                        onMonitoringChanged = viewModel::setMonitoringEnabled,
                        onStartMonitor = viewModel::startDistractionMonitor,
                        onStopMonitor = viewModel::stopDistractionMonitor,
                        darkTheme = darkTheme,
                        reduceMotion = reduceMotion,
                        onDarkThemeChanged = viewModel::setDarkTheme,
                        onReduceMotionChanged = viewModel::setReduceMotion,
                        onDeleteAll = viewModel::deleteAllData,
                        onBack = { showSettings = false },
                        modifier = Modifier.padding(padding)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        palette.background,
                                        lerp(palette.background, palette.surface, 0.35f)
                                    )
                                )
                            )
                            .padding(padding)
                    ) {
                        Header(
                            title = destination.title,
                            onSettings = { showSettings = true }
                        )
                        if (error != null) {
                            Text(
                                text = error.orEmpty(),
                                color = Color(0xFFFF9B9B),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                            )
                        }
                        Crossfade(
                            targetState = destination,
                            animationSpec = tween(if (effectiveReduceMotion) 0 else 180),
                            label = "screen-transition"
                        ) { screen ->
                        when (screen) {
                            Destination.HOME -> HomeScreen(
                                tasks = tasks,
                                usageRows = usageRows,
                                hasUsageAccess = hasUsageAccess,
                                refreshing = refreshing,
                                onOpenUsageAccess = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                                onRefresh = viewModel::refreshUsage,
                                onOpenTasks = { destination = Destination.TASKS },
                                onTaskCompleted = viewModel::setTaskCompleted,
                                mascot = selectedMascot,
                                reduceMotion = effectiveReduceMotion,
                                palette = palette,
                                onMascotChange = viewModel::setMascot,
                                labelFor = viewModel::labelFor
                            )
                            Destination.FOCUS -> FocusScreen(
                                goals = appGoals,
                                launchableApps = viewModel.launchableApps(),
                                usageRows = usageRows,
                                hasUsageAccess = hasUsageAccess,
                                onOpenUsageAccess = {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                },
                                onSetGoal = viewModel::setAppGoal,
                                onDeleteGoal = viewModel::deleteAppGoal,
                                onToggleGoal = viewModel::setAppGoalEnabled
                            )
                            Destination.ACTIVITY -> ActivityScreen(
                                usageRows = usageRows,
                                hasUsageAccess = hasUsageAccess,
                                refreshing = refreshing,
                                onOpenUsageAccess = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                                onRefresh = viewModel::refreshUsage,
                                labelFor = viewModel::labelFor
                            )
                            Destination.TASKS -> TasksScreen(
                                tasks = tasks,
                                onAddTask = viewModel::addTask,
                                onTaskCompleted = viewModel::setTaskCompleted
                            )
                            Destination.ASSISTANT -> AssistantScreen(
                                messages = chatMessages,
                                onSend = viewModel::sendChatMessage
                            )
                        }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(title: String, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "FOCUS AI",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Take Control of Your Time",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HomeScreen(
    tasks: List<TaskEntity>,
    usageRows: List<DailyUsageEntity>,
    hasUsageAccess: Boolean,
    refreshing: Boolean,
    onOpenUsageAccess: () -> Unit,
    onRefresh: () -> Unit,
    onOpenTasks: () -> Unit,
    onTaskCompleted: (String, Boolean) -> Unit,
    mascot: String,
    reduceMotion: Boolean,
    palette: FocusPalette,
    onMascotChange: (String) -> Unit,
    labelFor: (String) -> String
) {
    val today = LocalDate.now().toString()
    val todayEpoch = LocalDate.now().toEpochDay()
    val todayUsage = usageRows.filter { it.date == today }
    val todayTotal = todayUsage.sumOf { it.durationMillis }
    val completedTodayIds = tasks.filter { task ->
        task.isCompleted && task.completedAtMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
        } == true
    }.map { it.id }.toSet()
    val dailyTasks = tasks.filter { it.dueEpochDay == todayEpoch || it.id in completedTodayIds }
    val completedToday = tasks.count { task ->
        task.isCompleted && task.completedAtMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
        } == true
    }
    val dailyProgress = if (dailyTasks.isEmpty()) 0f
    else completedToday.toFloat() / dailyTasks.size
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MascotCard(
                tasks = tasks,
                todayUsage = todayUsage,
                selectedKey = mascot,
                reduceMotion = reduceMotion,
                palette = palette,
                progress = dailyProgress,
                onMascotChange = onMascotChange
            )
        }
        if (!hasUsageAccess) {
            item {
                UsageAccessCard(onOpenUsageAccess)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(
                    title = "وقت الهاتف اليوم",
                    value = if (todayUsage.isEmpty()) "—" else formatDuration(todayTotal),
                    icon = Icons.Outlined.AccessTime,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "مهام أُنجزت اليوم",
                    value = completedToday.toString(),
                    icon = Icons.Outlined.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            SectionTitle("أكثر التطبيقات استخدامًا اليوم")
            if (!hasUsageAccess) {
                EmptyCard("امنح إذن إحصاءات الاستخدام لعرض بيانات حقيقية.")
            } else if (todayUsage.isEmpty()) {
                EmptyCard(
                    if (refreshing) "جارٍ قراءة إحصاءات الاستخدام…" else "لا توجد بيانات محفوظة لهذا اليوم بعد."
                )
            } else {
                UsageList(todayUsage.sortedByDescending { it.durationMillis }.take(3), labelFor)
            }
        }
        item {
            SectionTitle("ملخص الأسبوع")
            WeeklyChart(usageRows)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("مهام مفتوحة", modifier = Modifier.weight(1f))
                TextButton(onClick = onOpenTasks) { Text("عرض الكل") }
            }
            val pending = tasks.filterNot { it.isCompleted }.take(3)
            if (pending.isEmpty()) {
                EmptyCard("لا توجد مهام مفتوحة. أضف مهمة عندما تكون مستعدًا.")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pending.forEach { task ->
                        TaskRow(task) { checked -> onTaskCompleted(task.id, checked) }
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onRefresh,
                enabled = hasUsageAccess && !refreshing,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (refreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                }
                Text("تحديث إحصاءات الاستخدام")
            }
        }
    }
}

@Composable
private fun ActivityScreen(
    usageRows: List<DailyUsageEntity>,
    hasUsageAccess: Boolean,
    refreshing: Boolean,
    onOpenUsageAccess: () -> Unit,
    onRefresh: () -> Unit,
    labelFor: (String) -> String
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!hasUsageAccess) {
            item { UsageAccessCard(onOpenUsageAccess) }
        }
        item {
            SectionTitle("استخدام التطبيقات")
            Text(
                "تُحسب المدد من أحداث ظهور التطبيقات في المقدمة. تُحدّث الملخصات عند فتح التطبيق أو بواسطة مهمة خلفية دورية.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
        item { ReportSummaryCard(usageRows) }
        if (!hasUsageAccess) {
            item { EmptyCard("إذن Usage Access اختياري. لن تُقرأ إحصاءات التطبيقات قبل منحه.") }
        } else if (usageRows.isEmpty()) {
            item {
                EmptyCard(if (refreshing) "جارٍ التحديث…" else "لم تُحفظ بيانات استخدام بعد.")
            }
        } else {
            val grouped = usageRows.groupBy { it.date }.toSortedMap(compareByDescending { it })
            grouped.forEach { (date, entries) ->
                item(key = date) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(formatDate(date), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(formatDuration(entries.sumOf { it.durationMillis }), color = MaterialTheme.colorScheme.primary)
                        }
                        UsageList(entries.sortedByDescending { it.durationMillis }, labelFor)
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onRefresh,
                enabled = hasUsageAccess && !refreshing,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (refreshing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Outlined.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("تحديث الأيام السبعة")
            }
        }
    }
}

@Composable
private fun UsageAccessCard(onOpenSettings: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("ابدأ ببياناتك الحقيقية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "يتطلب قياس وقت التطبيقات إذن Usage Access من إعدادات Android. لا نطلب صلاحية الوصول إلى كل التطبيقات، وتبقى المهام متاحة دون هذا الإذن.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onOpenSettings) { Text("فتح إعداد Usage Access") }
        }
    }
}

@Composable
private fun MascotCard(
    tasks: List<TaskEntity>,
    todayUsage: List<DailyUsageEntity>,
    selectedKey: String,
    reduceMotion: Boolean,
    palette: FocusPalette,
    progress: Float,
    onMascotChange: (String) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val selected = MascotType.entries.firstOrNull { it.key == selectedKey } ?: MascotType.NOVA
    val transition = rememberInfiniteTransition(label = "mascot")
    val floatY by if (reduceMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        transition.animateFloat(
            initialValue = -5f,
            targetValue = 5f,
            animationSpec = infiniteRepeatable(
                tween(1800, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "float"
        )
    }
    val glow by if (reduceMotion) {
        remember { mutableFloatStateOf(0.35f) }
    } else {
        transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.52f,
            animationSpec = infiniteRepeatable(
                tween(2200, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "glow"
        )
    }
    val openTasks = tasks.count { !it.isCompleted }
    val topUsage = todayUsage.maxByOrNull { it.durationMillis }
    val message = when {
        topUsage != null && topUsage.durationMillis >= 60 * 60 * 1000L ->
            "رأيتُ جلسة طويلة اليوم. لنأخذ استراحة قصيرة ونستعد للمهمة التالية."
        openTasks > 0 ->
            "لديك $openTasks مهام مفتوحة. ابدأ بالأكثر أهمية، دقيقة واحدة الآن أفضل من تأجيلها."
        else ->
            "مساحتك هادئة اليوم. حدد مهمة صغيرة وخذ وقتًا لتقوم بها بتركيز."
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(26.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            palette.primary.copy(alpha = 0.18f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val hour = java.time.LocalTime.now().hour
            Text(
                when (hour) {
                    in 5..11 -> "صباح الخير"
                    in 12..17 -> "مساءك هادئ"
                    else -> "مساء الخير"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE، d MMMM", Locale("ar"))),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .semantics { contentDescription = "شخصية ${selected.arabicName}" },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    val cx = size.width / 2
                    val cy = size.height / 2 + floatY
                    drawCircle(
                        color = palette.cyan.copy(alpha = glow * 0.42f),
                        radius = size.minDimension * 0.42f
                    )
                    DrawCuteMascot(selected, cx, cy, size.minDimension)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${selected.arabicName}، رفيقك في التركيز", fontWeight = FontWeight.Bold)
                Text(
                    when {
                        progress >= 0.75f -> "أداء رائع — أنت تقترب من هدفك"
                        progress >= 0.35f -> "خطوة ثابتة تقرّبك من هدفك"
                        topUsage != null && topUsage.durationMillis >= 60 * 60 * 1000L ->
                            "توقف لحظة، التوازن يبدأ باستراحة صغيرة"
                        else -> "لنبدأ بخطوة صغيرة اليوم"
                    },
                    color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.labelSmall
                )
                Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FocusProgressRing(progress = progress, palette = palette, reduceMotion = reduceMotion)
                Text(
                    "إنجاز اليوم",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { showPicker = true }) { Text("تغيير الكائن") }
            }
        }
    }
    if (showPicker) {
        MascotPickerDialog(
            selected = selected,
            onDismiss = { showPicker = false },
            onSelect = { mascot ->
                onMascotChange(mascot.key)
                showPicker = false
            }
        )
    }
}

@Composable
private fun FocusProgressRing(
    progress: Float,
    palette: FocusPalette,
    reduceMotion: Boolean
) {
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(if (reduceMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "daily-progress"
    )
    Box(
        modifier = Modifier.size(58.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = 5.dp.toPx()
            drawArc(
                color = palette.border,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(palette.primary, palette.cyan, palette.violet)),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(strokeWidth, cap = StrokeCap.Round)
            )
        }
        Text(
            "${(animatedProgress * 100).toInt()}٪",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MascotPickerDialog(
    selected: MascotType,
    onDismiss: () -> Unit,
    onSelect: (MascotType) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("اختر رفيقك") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MascotType.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { mascot ->
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(
                                    containerColor =
                                        if (selected == mascot) MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                        else MaterialTheme.colorScheme.surface
                                ),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Canvas(modifier = Modifier.size(72.dp)) {
                                        val cx = size.width / 2
                                        val cy = size.height / 2
                                        DrawCuteMascot(mascot, cx, cy, size.minDimension)
                                    }
                                    Text(mascot.arabicName, fontWeight = FontWeight.Bold)
                                    TextButton(onClick = { onSelect(mascot) }) {
                                        Text(if (selected == mascot) "مختار" else "اختيار")
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("إغلاق") } }
    )
}

private fun DrawScope.DrawCuteMascot(
    mascot: MascotType,
    cx: Float,
    cy: Float,
    diameter: Float,
    progress: Float = 0.5f
) {
    val r = diameter * 0.31f
    val shadowY = cy + r * 0.92f
    drawOval(
        color = Color(0x33000000),
        topLeft = Offset(cx - r * 0.72f, shadowY - r * 0.12f),
        size = Size(r * 1.44f, r * 0.24f)
    )

    val palette = when (mascot) {
        MascotType.RABBIT -> Color(0xFFFFB6C1) to Color(0xFFFFF1F3)
        MascotType.FOX -> Color(0xFFF47B32) to Color(0xFFFFE1C2)
        MascotType.RACCOON -> Color(0xFF8A9199) to Color(0xFFD9DDE2)
        MascotType.PANDA -> Color(0xFFF7F7F2) to Color(0xFFFDFDFB)
        MascotType.BEAR -> Color(0xFFA96F45) to Color(0xFFDDB18B)
        MascotType.CAT -> Color(0xFFE99A65) to Color(0xFFFFD1A8)
        MascotType.OWL -> Color(0xFF9C7A55) to Color(0xFFE0C49A)
        MascotType.PENGUIN -> Color(0xFF2E3A43) to Color(0xFFF8FAFB)
        MascotType.NOVA -> Color(0xFF49D7F2) to Color(0xFFE3FAFF)
    }

    val head = palette.first
    val muzzle = palette.second
    val highlight = listOf(Color(0xFFFFFFFF), head, muzzle)

    if (mascot == MascotType.RABBIT) {
        drawOval(
            color = head,
            topLeft = Offset(cx - r * 0.60f, cy - r * 1.38f),
            size = Size(r * 0.42f, r * 1.15f)
        )
        drawOval(
            color = Color(0xFFFFD6DD),
            topLeft = Offset(cx - r * 0.51f, cy - r * 1.24f),
            size = Size(r * 0.20f, r * 0.79f)
        )
        drawOval(
            color = Color(0xFFFFD6DD),
            topLeft = Offset(cx + r * 0.31f, cy - r * 1.24f),
            size = Size(r * 0.20f, r * 0.79f)
        )
        drawOval(
            color = head,
            topLeft = Offset(cx + r * 0.18f, cy - r * 1.38f),
            size = Size(r * 0.42f, r * 1.15f)
        )
    } else if (mascot == MascotType.CAT) {
        drawCircle(color = head, radius = r * 0.31f, center = Offset(cx - r * 0.64f, cy - r * 0.62f))
        drawCircle(color = head, radius = r * 0.31f, center = Offset(cx + r * 0.64f, cy - r * 0.62f))
    } else if (mascot == MascotType.BEAR) {
        drawCircle(color = head, radius = r * 0.28f, center = Offset(cx - r * 0.66f, cy - r * 0.62f))
        drawCircle(color = head, radius = r * 0.28f, center = Offset(cx + r * 0.66f, cy - r * 0.62f))
    } else if (mascot == MascotType.PANDA) {
        drawCircle(color = Color(0xFF30343A), radius = r * 0.30f, center = Offset(cx - r * 0.67f, cy - r * 0.62f))
        drawCircle(color = Color(0xFF30343A), radius = r * 0.30f, center = Offset(cx + r * 0.67f, cy - r * 0.62f))
    } else if (mascot == MascotType.FOX) {
        drawCircle(color = head, radius = r * 0.35f, center = Offset(cx - r * 0.63f, cy - r * 0.58f))
        drawCircle(color = head, radius = r * 0.35f, center = Offset(cx + r * 0.63f, cy - r * 0.58f))
    } else if (mascot == MascotType.OWL) {
        drawCircle(color = head, radius = r * 0.24f, center = Offset(cx - r * 0.60f, cy - r * 0.70f))
        drawCircle(color = head, radius = r * 0.24f, center = Offset(cx + r * 0.60f, cy - r * 0.70f))
    } else if (mascot == MascotType.PENGUIN) {
        drawOval(
            color = head,
            topLeft = Offset(cx - r * 0.70f, cy - r * 0.30f),
            size = Size(r * 1.40f, r * 1.65f)
        )
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = highlight,
            center = Offset(cx - r * 0.20f, cy - r * 0.28f),
            radius = r * 1.25f
        ),
        radius = r,
        center = Offset(cx, cy)
    )

    if (mascot == MascotType.RACCOON) {
        drawOval(
            color = Color(0xFF4D5358),
            topLeft = Offset(cx - r * 0.82f, cy - r * 0.20f),
            size = Size(r * 1.64f, r * 0.70f)
        )
    } else if (mascot == MascotType.PANDA) {
        drawOval(
            color = Color(0xFF30343A),
            topLeft = Offset(cx - r * 0.63f, cy - r * 0.35f),
            size = Size(r * 0.56f, r * 0.43f)
        )
        drawOval(
            color = Color(0xFF30343A),
            topLeft = Offset(cx + r * 0.07f, cy - r * 0.35f),
            size = Size(r * 0.56f, r * 0.43f)
        )
    } else if (mascot == MascotType.PENGUIN) {
        drawOval(
            color = muzzle,
            topLeft = Offset(cx - r * 0.54f, cy - r * 0.18f),
            size = Size(r * 1.08f, r * 1.28f)
        )
    } else if (mascot == MascotType.OWL) {
        drawOval(
            color = Color(0xFFF7F1DF),
            topLeft = Offset(cx - r * 0.82f, cy - r * 0.30f),
            size = Size(r * 0.76f, r * 0.74f)
        )
        drawOval(
            color = Color(0xFFF7F1DF),
            topLeft = Offset(cx + r * 0.06f, cy - r * 0.30f),
            size = Size(r * 0.76f, r * 0.74f)
        )
    }

    if (mascot != MascotType.PENGUIN) {
        val eyeColor = if (mascot == MascotType.PANDA || mascot == MascotType.RACCOON) Color(0xFF20252A) else Color(0xFF18213C)
        drawCircle(color = eyeColor, radius = r * 0.075f, center = Offset(cx - r * 0.34f, cy - r * 0.10f))
        drawCircle(color = eyeColor, radius = r * 0.075f, center = Offset(cx + r * 0.34f, cy - r * 0.10f))
    } else {
        drawCircle(color = Color(0xFF1E252A), radius = r * 0.080f, center = Offset(cx - r * 0.30f, cy - r * 0.08f))
        drawCircle(color = Color(0xFF1E252A), radius = r * 0.080f, center = Offset(cx + r * 0.30f, cy - r * 0.08f))
    }

    val nose = when (mascot) {
        MascotType.FOX -> Color(0xFF5A2D1F)
        MascotType.RABBIT -> Color(0xFFE88A99)
        MascotType.PANDA -> Color(0xFF20252A)
        MascotType.PENGUIN -> Color(0xFFF7B84B)
        MascotType.OWL -> Color(0xFFD8A12F)
        else -> Color(0xFF4A3B35)
    }
    drawCircle(color = nose, radius = r * 0.09f, center = Offset(cx, cy + r * 0.19f))
    drawArc(
        color = Color(0xFF18213C),
        startAngle = if (progress >= 0.65f) 15f else 205f,
        sweepAngle = if (progress >= 0.65f) 150f else 130f,
        useCenter = false,
        topLeft = Offset(
            cx - r * 0.24f,
            cy + if (progress >= 0.65f) r * 0.16f else r * 0.25f
        ),
        size = Size(r * 0.48f, if (progress >= 0.65f) r * 0.30f else r * 0.20f),
        style = Stroke(width = r * 0.035f)
    )
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun WeeklyChart(rows: List<DailyUsageEntity>) {
    val palette = LocalFocusPalette.current
    val totals = remember(rows) { rows.groupBy { it.date }.mapValues { (_, entries) -> entries.sumOf { it.durationMillis } } }
    val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
    val values = days.map { totals[it.toString()] ?: 0L }
    val maxValue = values.maxOrNull() ?: 0L
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            if (rows.isEmpty()) {
                Text("سيظهر الرسم بعد توفر إحصاءات فعلية.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                ) {
                    val gap = 12.dp.toPx()
                    val barWidth = (size.width - gap * (values.size - 1)) / values.size
                    values.forEachIndexed { index, value ->
                        val heightRatio = if (maxValue == 0L) 0f else value.toFloat() / maxValue
                        val barHeight = (size.height * heightRatio).coerceAtLeast(if (value > 0) 4.dp.toPx() else 0f)
                        val left = index * (barWidth + gap)
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(palette.cyan, palette.primary)),
                            topLeft = androidx.compose.ui.geometry.Offset(left, size.height - barHeight),
                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    days.forEach { day ->
                        Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale("ar")), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageList(rows: List<DailyUsageEntity>, labelFor: (String) -> String) {
    val palette = LocalFocusPalette.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column {
            rows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (index % 2 == 0) palette.primary.copy(alpha = 0.16f)
                                else palette.cyan.copy(alpha = 0.16f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text((index + 1).toString(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(labelFor(row.packageName), maxLines = 1)
                        if (row.longestSessionMillis >= 60 * 60 * 1000L) {
                            Text(
                                "جلسة طويلة · ${formatDuration(row.longestSessionMillis)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Text(formatDuration(row.durationMillis), color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ReportSummaryCard(rows: List<DailyUsageEntity>) {
    val dayTotals = rows.groupBy { it.date }
        .mapValues { (_, entries) -> entries.sumOf { it.durationMillis } }
        .toSortedMap(compareByDescending { it })
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("نظرة على السجل", fontWeight = FontWeight.Bold)
            if (dayTotals.isEmpty()) {
                Text(
                    "يظهر التقرير بعد توفر بيانات استخدام حقيقية.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val recentDays = dayTotals.values.take(7)
                val availableTotal = recentDays.sum()
                val average = availableTotal / recentDays.size
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportMetric(
                        label = "المجموع المحفوظ",
                        value = formatDuration(availableTotal),
                        modifier = Modifier.weight(1f)
                    )
                    ReportMetric(
                        label = "متوسط الأيام المتاحة",
                        value = formatDuration(average),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "يشمل ${recentDays.size} أيام لها سجل استخدام، وليس بالضرورة كامل الأسبوع.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                if (dayTotals.size >= 2) {
                    val recent = dayTotals.values.elementAt(0)
                    val previous = dayTotals.values.elementAt(1)
                    val change = recent - previous
                    Text(
                        "مقارنة بأحدث يومين مسجلين: ${
                            if (change > 0) "زيادة ${formatDuration(change)}"
                            else if (change < 0) "انخفاض ${formatDuration(-change)}"
                            else "لا تغيير"
                        }",
                        color = if (change > 0) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(value, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun TasksScreen(
    tasks: List<TaskEntity>,
    onAddTask: (String, LocalDate?, Int, RepeatRule, DayPart) -> Unit,
    onTaskCompleted: (String, Boolean) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("تنظيم يومك", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("مهمة")
            }
        }
        if (tasks.isEmpty()) {
            EmptyCard(
                "لا توجد مهام بعد. أضف مهمة مع أولوية أو موعد أو تكرار.",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    TaskRow(task) { checked -> onTaskCompleted(task.id, checked) }
                }
            }
        }
    }
    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, date, priority, repeat, part ->
                onAddTask(title, date, priority, repeat, part)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AssistantScreen(
    messages: List<FocusViewModel.ChatMessage>,
    onSend: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Text(
            "محرك محلي للقواعد والقوالب — لا إرسال خارج الجهاز",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall
        )
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = 8.dp,
                bottom = 12.dp
            )
        ) {
            items(messages) { message ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        if (message.fromAssistant) Arrangement.Start else Arrangement.End
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.86f),
                        colors = CardDefaults.cardColors(
                            containerColor =
                                if (message.fromAssistant) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                        ),
                        shape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (message.fromAssistant) 4.dp else 18.dp,
                            bottomEnd = if (message.fromAssistant) 18.dp else 4.dp
                        )
                    ) {
                        Text(
                            message.text,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("اسأل عن وقتك أو مهامك") },
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    onSend(draft)
                    draft = ""
                },
                enabled = draft.isNotBlank()
            ) {
                Text("إرسال")
            }
        }
    }
}

@Composable
private fun TaskRow(task: TaskEntity, onCompleted: (Boolean) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = onCompleted,
                enabled = !task.isCompleted || task.repeatRule == "NEVER"
            )
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(
                    task.title,
                    fontWeight = FontWeight.SemiBold,
                    color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                val metadata = listOfNotNull(
                    task.dueEpochDay?.let { LocalDate.ofEpochDay(it).format(DateTimeFormatter.ISO_LOCAL_DATE) },
                    when (task.priority) { 2 -> "أولوية عالية"; 1 -> "أولوية متوسطة"; else -> "أولوية عادية" },
                    when (task.repeatRule) { "DAILY" -> "يوميًا"; "WEEKLY" -> "أسبوعيًا"; else -> null },
                    when (task.dayPart) { "MORNING" -> "صباحية"; "EVENING" -> "مسائية"; else -> null }
                )
                if (metadata.isNotEmpty()) {
                    Text(metadata.joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, LocalDate?, Int, RepeatRule, DayPart) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dueText by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(1) }
    var repeat by remember { mutableStateOf(RepeatRule.NEVER) }
    var part by remember { mutableStateOf(DayPart.ANYTIME) }
    val parsedDate = remember(dueText) {
        if (dueText.isBlank()) null else runCatching { LocalDate.parse(dueText.trim()) }.getOrNull()
    }
    val invalidDate = dueText.isNotBlank() && parsedDate == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مهمة جديدة") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المهمة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueText,
                    onValueChange = { dueText = it },
                    label = { Text("الموعد (YYYY-MM-DD، اختياري)") },
                    supportingText = { if (invalidDate) Text("أدخل التاريخ بصيغة YYYY-MM-DD") },
                    isError = invalidDate,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ChoiceChips(
                    "الأولوية",
                    priority,
                    listOf(0 to "عادية", 1 to "متوسطة", 2 to "عالية"),
                    onSelected = { priority = it }
                )
                ChoiceChips(
                    "التكرار",
                    repeat,
                    listOf(
                        RepeatRule.NEVER to "مرة واحدة",
                        RepeatRule.DAILY to "يومي",
                        RepeatRule.WEEKLY to "أسبوعي"
                    ),
                    onSelected = { repeat = it }
                )
                ChoiceChips(
                    "وقت اليوم",
                    part,
                    listOf(
                        DayPart.ANYTIME to "مرن",
                        DayPart.MORNING to "صباح",
                        DayPart.EVENING to "مساء"
                    ),
                    onSelected = { part = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), parsedDate, priority, repeat, part) },
                enabled = title.isNotBlank() && !invalidDate
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun <T> ChoiceChips(
    label: String,
    selected: T,
    choices: List<Pair<T, String>>,
    onSelected: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            choices.forEach { (value, text) ->
                FilterChip(
                    selected = selected == value,
                    onClick = { onSelected(value) },
                    label = { Text(text, maxLines = 1) }
                )
            }
        }
    }
}

@Composable
private fun FocusScreen(
    goals: List<AppGoalEntity>,
    launchableApps: Map<String, String>,
    usageRows: List<DailyUsageEntity>,
    hasUsageAccess: Boolean,
    onOpenUsageAccess: () -> Unit,
    onSetGoal: (String, Int) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onToggleGoal: (String, Boolean) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasUsageAccess) {
            item { UsageAccessCard(onOpenUsageAccess) }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("خطة تقليل الإدمان", fontWeight = FontWeight.Bold)
                    Text(
                        "ابدأ بحد واقعي، وقلّصه تدريجيًا كل 3 أيام بمقدار 10 إلى 15 دقيقة. يحتاج قياس التقدم إلى Usage Access، وتحتاج طبقة الحماية إلى إذن العرض فوق التطبيقات.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("أهداف التطبيقات", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Button(onClick = { showAdd = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("هدف")
                }
            }
        }
        if (goals.isEmpty()) {
            item { EmptyCard("لم تضف هدفًا بعد. اختر تطبيقًا وحدد الحد اليومي بالدقائق.") }
        } else {
            goals.forEach { goal ->
                item(key = goal.packageName) {
                    val todayRows = usageRows.filter { it.packageName == goal.packageName && it.date == LocalDate.now().toString() }
                    val usedMinutes = (todayRows.sumOf { it.durationMillis } / 60_000).toInt()
                    val percent = if (goal.limitMinutes > 0) usedMinutes * 100 / goal.limitMinutes else 0
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        launchableApps[goal.packageName] ?: goal.packageName,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("${usedMinutes}د من ${goal.limitMinutes}د • ${percent.coerceAtMost(100)}٪", color = MaterialTheme.colorScheme.primary)
                                }
                                Switch(
                                    checked = goal.enabled,
                                    onCheckedChange = { onToggleGoal(goal.packageName, it) }
                                )
                            }
                            Text(
                                if (percent >= 100) "تم تجاوز الحد اليومي. خذ استراحة ثم حاول مرة أخرى."
                                else "تبقى ${(goal.limitMinutes - usedMinutes).coerceAtLeast(0)} دقيقة وفق البيانات المسجلة.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = { onDeleteGoal(goal.packageName) }) {
                                Text("حذف الهدف", color = Color(0xFFFF9B9B))
                            }
                        }
                    }
                }
            }
        }
    }
    if (showAdd) {
        AddGoalDialog(
            apps = launchableApps,
            onDismiss = { showAdd = false },
            onSave = { packageName, minutes ->
                onSetGoal(packageName, minutes)
                showAdd = false
            }
        )
    }
}

@Composable
private fun AddGoalDialog(
    apps: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var selectedPackage by remember { mutableStateOf(apps.keys.firstOrNull().orEmpty()) }
    var minutesText by remember { mutableStateOf("30") }
    val minutes = minutesText.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("هدف تطبيق") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("التطبيق", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    apps.entries.take(20).forEach { (packageName, label) ->
                        FilterChip(
                            selected = selectedPackage == packageName,
                            onClick = { selectedPackage = packageName },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter(Char::isDigit) },
                    label = { Text("الحد اليومي بالدقائق") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedPackage, minutes ?: 30) },
                enabled = selectedPackage.isNotBlank() && minutes != null && minutes in 5..720
            ) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun SettingsScreen(
    monitoringEnabled: Boolean,
    hasUsageAccess: Boolean,
    error: String?,
    onMonitoringChanged: (Boolean) -> Unit,
    onStartMonitor: () -> Unit,
    onStopMonitor: () -> Unit,
    darkTheme: Boolean,
    reduceMotion: Boolean,
    onDarkThemeChanged: (Boolean) -> Unit,
    onReduceMotionChanged: (Boolean) -> Unit,
    onDeleteAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var distractionMonitorEnabled by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("رجوع") }
                Text("الإعدادات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        if (error != null) {
            item { Text(error, color = Color(0xFFFF9B9B)) }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("المظهر والحركة", fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(if (darkTheme) "الوضع الداكن" else "الوضع الفاتح")
                            Text(
                                "ألوان مصممة خصيصًا لكل وضع",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = onDarkThemeChanged,
                            modifier = Modifier.testTag("theme_toggle")
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تقليل الحركة")
                            Text(
                                "إيقاف حركة الشخصية والحلقات",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = reduceMotion,
                            onCheckedChange = onReduceMotionChanged,
                            modifier = Modifier.testTag("reduce_motion_toggle")
                        )
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مراقبة الاستخدام", fontWeight = FontWeight.Bold)
                    Text(
                        "عند التفعيل، يحفظ التطبيق ملخصات محلية للأيام الأخيرة. قد تتأخر المهمة الخلفية بحسب قيود النظام.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("تفعيل حفظ الملخصات", modifier = Modifier.weight(1f))
                        Switch(
                            checked = monitoringEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !hasUsageAccess) {
                                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                }
                                onMonitoringChanged(enabled)
                            }
                        )
                    }
                    if (!hasUsageAccess) {
                        Text("يلزم منح Usage Access من إعدادات Android.", color = MaterialTheme.colorScheme.primary)
                        OutlinedButton(
                            onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                        ) { Text("فتح إعداد Usage Access") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("حماية التطبيقات المشتتة", fontWeight = FontWeight.Bold)
                    Text(
                        "يعرض تنبيهًا فوق تطبيقات محددة ويوقف التفاعل فوقها عند تجاوز الحد، عبر طبقة Android اختيارية. لا يغلق التطبيق ولا يمنع الرجوع يدويًا.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("تفعيل المراقبة", modifier = Modifier.weight(1f))
                        Switch(
                            checked = distractionMonitorEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (!android.provider.Settings.canDrawOverlays(context)) {
                                        context.startActivity(
                                            Intent(
                                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                android.net.Uri.parse("package:${context.packageName}")
                                            )
                                        )
                                    } else {
                                        distractionMonitorEnabled = true
                                        onStartMonitor()
                                    }
                                } else {
                                    distractionMonitorEnabled = false
                                    onStopMonitor()
                                }
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(
                                    android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    android.net.Uri.parse("package:${context.packageName}")
                                )
                            )
                        }
                    ) { Text("إدارة إذن العرض فوق التطبيقات") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("البيانات والخصوصية", fontWeight = FontWeight.Bold)
                    Text("المهام وملخصات الاستخدام محفوظة محليًا على الجهاز.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حذف كل البيانات المحلية")
                    }
                }
            }
        }
        item {
            Text(
                "النسخ الاحتياطي المشفر والنقاط والمنبه ومؤقت جلسات التركيز ما زالت قيد التطوير.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف كل البيانات؟") },
            text = { Text("سيتم حذف المهام وملخصات الاستخدام نهائيًا من هذا الجهاز.") },
            confirmButton = {
                Button(onClick = {
                    confirmDelete = false
                    onDeleteAll()
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier = modifier.padding(bottom = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun EmptyCard(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp)
    ) {
        Text(text, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatDuration(millis: Long): String {
    val minutes = millis.coerceAtLeast(0L) / 60_000
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    return if (hours > 0) "${hours}س ${remainingMinutes}د" else "${remainingMinutes}د"
}

private fun readSystemReduceMotion(context: android.content.Context): Boolean =
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f || Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.TRANSITION_ANIMATION_SCALE,
        1f
    ) == 0f

private fun formatDate(date: String): String =
    runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEEE، d MMM", Locale("ar"))) }
        .getOrDefault(date)
