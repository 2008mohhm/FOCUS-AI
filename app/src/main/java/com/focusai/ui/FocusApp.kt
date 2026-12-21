package com.focusai.ui

import android.content.Intent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

private val Navy = Color(0xFF07111F)
private val CardColor = Color(0xFF111E31)
private val Cyan = Color(0xFF49D7F2)
private val Blue = Color(0xFF587BFF)
private val Muted = Color(0xFF9AAAC0)

private enum class Destination(val title: String) {
    HOME("الرئيسية"),
    ACTIVITY("نشاطي"),
    FOCUS("التركيز"),
    TASKS("المهام"),
    ASSISTANT("المساعد")
}

@Composable
fun FocusApp(viewModel: FocusViewModel) {
    val context = LocalContext.current
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val usageRows by viewModel.usageRows.collectAsStateWithLifecycle()
    val monitoringEnabled by viewModel.monitoringEnabled.collectAsStateWithLifecycle()
    val hasUsageAccess by viewModel.hasUsageAccess.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val appGoals by viewModel.appGoals.collectAsStateWithLifecycle()
    var destination by remember { mutableStateOf(Destination.HOME) }
    var showSettings by remember { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = MaterialTheme.colorScheme.copy(
            primary = Cyan,
            secondary = Blue,
            background = Navy,
            surface = CardColor,
            onBackground = Color(0xFFF4F7FC),
            onSurface = Color(0xFFF4F7FC)
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Scaffold(
                containerColor = Navy,
                bottomBar = {
                    if (!showSettings) {
                        NavigationBar(containerColor = CardColor) {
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
                                    label = { Text(item.title) }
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
                        onDeleteAll = viewModel::deleteAllData,
                        onBack = { showSettings = false },
                        modifier = Modifier.padding(padding)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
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
                        when (destination) {
                            Destination.HOME -> HomeScreen(
                                tasks = tasks,
                                usageRows = usageRows,
                                hasUsageAccess = hasUsageAccess,
                                refreshing = refreshing,
                                onOpenUsageAccess = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                                onRefresh = viewModel::refreshUsage,
                                onOpenTasks = { destination = Destination.TASKS },
                                onTaskCompleted = viewModel::setTaskCompleted,
                                labelFor = viewModel::labelFor
                            )
                            Destination.FOCUS -> FocusScreen(
                                goals = appGoals,
                                launchableApps = viewModel.launchableApps(),
                                usageRows = usageRows,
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
                    color = Cyan,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Take Control of Your Time",
                    color = Muted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Outlined.Settings, contentDescription = "الإعدادات", tint = Muted)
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
    labelFor: (String) -> String
) {
    val today = LocalDate.now().toString()
    val todayUsage = usageRows.filter { it.date == today }
    val todayTotal = todayUsage.sumOf { it.durationMillis }
    val completedToday = tasks.count { task ->
        task.isCompleted && task.completedAtMillis?.let { millis ->
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
        } == true
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { MascotCard(tasks, todayUsage) }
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
                color = Muted,
                style = MaterialTheme.typography.bodySmall
            )
        }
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
                            Text(formatDuration(entries.sumOf { it.durationMillis }), color = Cyan)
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
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("ابدأ ببياناتك الحقيقية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "يتطلب قياس وقت التطبيقات إذن Usage Access من إعدادات Android. لا نطلب صلاحية الوصول إلى كل التطبيقات، وتبقى المهام متاحة دون هذا الإذن.",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onOpenSettings) { Text("فتح إعداد Usage Access") }
        }
    }
}

@Composable
private fun MascotCard(tasks: List<TaskEntity>, todayUsage: List<DailyUsageEntity>) {
    val transition = rememberInfiniteTransition(label = "mascot")
    val floatY by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            tween(1800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "float"
    )
    val glow by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            tween(2200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "glow"
    )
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
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(92.dp)) {
                    val cx = size.width / 2
                    val cy = size.height / 2 + floatY
                    drawCircle(
                        color = Cyan.copy(alpha = glow),
                        radius = size.minDimension * 0.42f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE3FAFF), Cyan, Blue),
                            center = androidx.compose.ui.geometry.Offset(cx - 12f, cy - 16f),
                            radius = size.minDimension * 0.48f
                        ),
                        radius = size.minDimension * 0.31f,
                        center = androidx.compose.ui.geometry.Offset(cx, cy)
                    )
                    drawCircle(
                        color = Navy,
                        radius = 4.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(cx - 10f, cy - 3f)
                    )
                    drawCircle(
                        color = Navy,
                        radius = 4.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(cx + 10f, cy - 3f)
                    )
                    drawArc(
                        color = Navy,
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = androidx.compose.ui.geometry.Offset(cx - 13f, cy - 1f),
                        size = androidx.compose.ui.geometry.Size(26f, 14f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("نور، رفيقك في التركيز", fontWeight = FontWeight.Bold)
                Text(message, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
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
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Cyan)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(title, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun WeeklyChart(rows: List<DailyUsageEntity>) {
    val totals = remember(rows) { rows.groupBy { it.date }.mapValues { (_, entries) -> entries.sumOf { it.durationMillis } } }
    val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
    val values = days.map { totals[it.toString()] ?: 0L }
    val maxValue = values.maxOrNull() ?: 0L
    Card(
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            if (rows.isEmpty()) {
                Text("سيظهر الرسم بعد توفر إحصاءات فعلية.", color = Muted)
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
                            brush = Brush.verticalGradient(listOf(Cyan, Blue)),
                            topLeft = androidx.compose.ui.geometry.Offset(left, size.height - barHeight),
                            size = androidx.compose.ui.geometry.Size(barWidth, barHeight),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(barWidth / 2)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    days.forEach { day ->
                        Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale("ar")), color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageList(rows: List<DailyUsageEntity>, labelFor: (String) -> String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardColor),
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
                            .background(if (index % 2 == 0) Blue.copy(alpha = 0.25f) else Cyan.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text((index + 1).toString(), color = Cyan, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(labelFor(row.packageName), maxLines = 1)
                        if (row.longestSessionMillis >= 60 * 60 * 1000L) {
                            Text(
                                "جلسة طويلة · ${formatDuration(row.longestSessionMillis)}",
                                color = Muted,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Text(formatDuration(row.durationMillis), color = Cyan)
                }
            }
        }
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
            Text("تنظيم يومك", color = Muted, modifier = Modifier.weight(1f))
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
            color = Muted,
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
                                if (message.fromAssistant) CardColor else Blue.copy(alpha = 0.42f)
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
        colors = CardDefaults.cardColors(containerColor = CardColor),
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
                    color = if (task.isCompleted) Muted else Color(0xFFF4F7FC)
                )
                val metadata = listOfNotNull(
                    task.dueEpochDay?.let { LocalDate.ofEpochDay(it).format(DateTimeFormatter.ISO_LOCAL_DATE) },
                    when (task.priority) { 2 -> "أولوية عالية"; 1 -> "أولوية متوسطة"; else -> "أولوية عادية" },
                    when (task.repeatRule) { "DAILY" -> "يوميًا"; "WEEKLY" -> "أسبوعيًا"; else -> null },
                    when (task.dayPart) { "MORNING" -> "صباحية"; "EVENING" -> "مسائية"; else -> null }
                )
                if (metadata.isNotEmpty()) {
                    Text(metadata.joinToString(" • "), color = Muted, style = MaterialTheme.typography.bodySmall)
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
        Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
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
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardColor),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("خطة تقليل الإدمان", fontWeight = FontWeight.Bold)
                    Text(
                        "ابدأ بحد واقعي، وقلّصه تدريجيًا كل 3 أيام بمقدار 10 إلى 15 دقيقة. يرسل التطبيق تنبيهًا عند 80٪ ويعرض طبقة حماية عند تجاوز الحد.",
                        color = Muted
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
                        colors = CardDefaults.cardColors(containerColor = CardColor),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        launchableApps[goal.packageName] ?: goal.packageName,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("${usedMinutes}د من ${goal.limitMinutes}د • ${percent.coerceAtMost(100)}٪", color = Cyan)
                                }
                                Switch(
                                    checked = goal.enabled,
                                    onCheckedChange = { onToggleGoal(goal.packageName, it) }
                                )
                            }
                            Text(
                                if (percent >= 100) "تم تجاوز الحد اليومي. خذ استراحة ثم حاول مرة أخرى."
                                else "تبقى ${(goal.limitMinutes - usedMinutes).coerceAtLeast(0)} دقيقة وفق البيانات المسجلة.",
                                color = Muted,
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
                Text("التطبيق", color = Muted)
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
            Card(colors = CardDefaults.cardColors(containerColor = CardColor), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("مراقبة الاستخدام", fontWeight = FontWeight.Bold)
                    Text(
                        "عند التفعيل، يحفظ التطبيق ملخصات محلية للأيام الأخيرة. قد تتأخر المهمة الخلفية بحسب قيود النظام.",
                        color = Muted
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
                        Text("يلزم منح Usage Access من إعدادات Android.", color = Cyan)
                        OutlinedButton(
                            onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                        ) { Text("فتح إعداد Usage Access") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardColor), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("حماية التطبيقات المشتتة", fontWeight = FontWeight.Bold)
                    Text(
                        "يعرض تنبيهًا فوق تطبيقات محددة ويوقف التفاعل فوقها عند تجاوز الحد، عبر طبقة Android اختيارية. لا يغلق التطبيق ولا يمنع الرجوع يدويًا.",
                        color = Muted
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
            Card(colors = CardDefaults.cardColors(containerColor = CardColor), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("البيانات والخصوصية", fontWeight = FontWeight.Bold)
                    Text("المهام وملخصات الاستخدام محفوظة محليًا على الجهاز.", color = Muted)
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
                "النسخ الاحتياطي المشفر، النقاط، المنبه، جلسات التركيز والمساعد ليست ضمن هذه المرحلة.",
                color = Muted,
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
        colors = CardDefaults.cardColors(containerColor = CardColor),
        shape = RoundedCornerShape(18.dp)
    ) {
        Text(text, modifier = Modifier.padding(16.dp), color = Muted)
    }
}

private fun formatDuration(millis: Long): String {
    val minutes = millis.coerceAtLeast(0L) / 60_000
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    return if (hours > 0) "${hours}س ${remainingMinutes}د" else "${remainingMinutes}د"
}

private fun formatDate(date: String): String =
    runCatching { LocalDate.parse(date).format(DateTimeFormatter.ofPattern("EEEE، d MMM", Locale("ar"))) }
        .getOrDefault(date)
