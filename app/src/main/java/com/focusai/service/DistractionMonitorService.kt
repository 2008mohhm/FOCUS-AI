package com.focusai.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import androidx.room.Room
import com.focusai.MainActivity
import com.focusai.R
import com.focusai.data.FocusDatabase
import com.focusai.data.UsageEventAggregator
import com.focusai.data.ForegroundEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class DistractionMonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var overlayView: ComposeView? = null
    private val windowManager by lazy { getSystemService<WindowManager>()!! }
    private var lastWarningPackage: String? = null
    private var lastWarningMillis = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch { monitorLoop() }
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlay()
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun monitorLoop() {
        val db = Room.databaseBuilder(
            applicationContext,
            FocusDatabase::class.java,
            "focus-ai.db"
        ).build()
        try {
            while (scope.isActive) {
                val goals = db.appGoalDao().getEnabledOnce()
                if (goals.isNotEmpty() && hasOverlayPermission()) {
                    val packageName = currentForegroundPackage() ?: ""
                    val goal = goals.firstOrNull { it.packageName == packageName }
                    if (goal != null && packageName != applicationContext.packageName) {
                        val usedMinutes = usageMinutesToday(packageName)
                        val limitMinutes = goal.limitMinutes
                        if (usedMinutes >= limitMinutes) {
                            showOverlay(packageName, usedMinutes, limitMinutes, blocked = true)
                        } else if (
                            usedMinutes.toFloat() / limitMinutes >= 0.8f &&
                            (lastWarningPackage != packageName ||
                                System.currentTimeMillis() - lastWarningMillis >= 20 * 60 * 1000L)
                        ) {
                            lastWarningPackage = packageName
                            lastWarningMillis = System.currentTimeMillis()
                            showOverlay(packageName, usedMinutes, limitMinutes, blocked = false)
                        } else if (overlayView != null && lastWarningPackage != packageName) {
                            removeOverlay()
                        }
                    } else if (overlayView != null) {
                        removeOverlay()
                    }
                }
                delay(5_000)
            }
        } finally {
            db.close()
        }
    }

    private fun usageMinutesToday(packageName: String): Int {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = System.currentTimeMillis()
        val manager = getSystemService<UsageStatsManager>() ?: return 0
        val events = manager.queryEvents(start, end)
        val event = UsageEvents.Event()
        val foregroundEvents = mutableListOf<ForegroundEvent>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val resumed = event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            val paused = event.eventType == UsageEvents.Event.ACTIVITY_PAUSED
            val name = event.packageName ?: continue
            if (resumed || paused) {
                foregroundEvents += ForegroundEvent(
                    event.timeStamp,
                    name,
                    resumed,
                    event.className ?: name
                )
            }
        }
        val result = UsageEventAggregator.aggregate(
            foregroundEvents,
            start,
            end,
            setOf(packageName)
        )[packageName]?.totalMillis ?: 0L
        return (result / 60_000).toInt()
    }

    private fun currentForegroundPackage(): String? {
        val manager = getSystemService<UsageStatsManager>() ?: return null
        val now = System.currentTimeMillis()
        val events = manager.queryEvents(now - 30_000, now)
        val event = UsageEvents.Event()
        var current: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED ->
                    current = event.packageName
            }
        }
        return current
    }

    private fun hasOverlayPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this)

    private fun showOverlay(
        packageName: String,
        usedMinutes: Int,
        limitMinutes: Int,
        blocked: Boolean
    ) {
        if (overlayView != null) return
        val view = ComposeView(this).apply {
            setContent {
                MaterialTheme {
                    if (blocked) {
                        BlockOverlay(
                            packageName = packageName,
                            usedMinutes = usedMinutes,
                            limitMinutes = limitMinutes,
                            onClose = ::removeOverlay,
                            onOpenFocusAi = {
                                removeOverlay()
                                startActivity(
                                    Intent(this@DistractionMonitorService, MainActivity::class.java)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        )
                    } else {
                        WarningOverlay(
                            usedMinutes = usedMinutes,
                            limitMinutes = limitMinutes,
                            onClose = ::removeOverlay
                        )
                    }
                }
            }
        }
        val params = WindowManager.LayoutParams(
            if (blocked) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.MATCH_PARENT,
            if (blocked) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            if (blocked)
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
            else
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = if (blocked) Gravity.CENTER else Gravity.BOTTOM
        }
        overlayView = view
        windowManager.addView(view, params)
    }

    private fun removeOverlay() {
        overlayView?.let {
            runCatching { windowManager.removeView(it) }
        }
        overlayView = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "مراقبة التركيز",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService<NotificationManager>()?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_focus)
            .setContentTitle("FOCUS AI يحمي وقتك")
            .setContentText("المراقبة تعمل على هذا الجهاز")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "focus_monitor"
        private const val NOTIFICATION_ID = 8201
    }
}

@Composable
private fun WarningOverlay(
    usedMinutes: Int,
    limitMinutes: Int,
    onClose: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF172A44)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("أنت اقتربت من حدود التركيز", fontWeight = FontWeight.Bold)
            Text(
                "استهلكت ${usedMinutes}د من حد ${limitMinutes}د. خذ استراحة قصيرة قبل أن يكمل استخدامك.",
                color = Color(0xFFB9C9DD)
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(onClick = onClose) { Text("سأستريح") }
            }
        }
    }
}

@Composable
private fun BlockOverlay(
    packageName: String,
    usedMinutes: Int,
    limitMinutes: Int,
    onClose: () -> Unit,
    onOpenFocusAi: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xF0121F35)),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("حان وقت استعادة تركيزك", fontWeight = FontWeight.Bold)
            Text(
                "تجاوزت هدف $limitMinutes دقيقة لهذا التطبيق (استخدام مسجل ${usedMinutes}د). اقترح التطبيق استراحة 10 دقائق، ثم أعد فتحه عندما تكون مستعدًا.",
                color = Color(0xFFB9C9DD)
            )
            Button(onClick = onOpenFocusAi, modifier = Modifier.fillMaxWidth()) {
                Text("فتح خطة FOCUS AI")
            }
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text("أتفهم، سأغلقه الآن")
            }
        }
    }
}
