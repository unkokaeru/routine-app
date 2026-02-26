package com.routine.daily.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.routine.daily.MainActivity
import com.routine.daily.R
import com.routine.daily.data.model.CompletionStatus
import com.routine.daily.data.model.ConditionEvaluator
import com.routine.daily.data.model.RoutineItem
import com.routine.daily.data.repository.CompletionRepository
import com.routine.daily.data.repository.RoutineRepository
import com.routine.daily.data.repository.TagRepository
import com.routine.daily.receiver.NotificationActionReceiver
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@AndroidEntryPoint
class RoutineNotificationService : Service() {

    @Inject lateinit var routineRepository: RoutineRepository
    @Inject lateinit var tagRepository: TagRepository
    @Inject lateinit var completionRepository: CompletionRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observeJob: Job? = null
    private var periodicJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(NOTIFICATION_ID, buildLoadingNotification())
        startObserving()
        startPeriodicRefresh()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        observeJob?.cancel()
        periodicJob?.cancel()
        super.onDestroy()
    }

    private fun startObserving() {
        observeJob?.cancel()
        observeJob = serviceScope.launch {
            val today = LocalDate.now()
            val routine = routineRepository.getRoutineForDay(today.dayOfWeek) ?: run {
                updateNotification(buildNoRoutineNotification())
                return@launch
            }

            val itemsFlow = routineRepository.observeItemsByRoutine(routine.id)
            val completionsFlow = completionRepository.observeCompletions(today)
            val tagsFlow = tagRepository.observeAll()

            combine(itemsFlow, completionsFlow, tagsFlow) { items, completions, tags ->
                val tagValues = tags.associate { it.id to it.resolveValueForDate(today) }
                val visibleItems = items.filter { item ->
                    ConditionEvaluator.evaluate(item.condition, tagValues)
                }
                val enrichedItems = visibleItems.map { item ->
                    item.copy(
                        completionStatus = completions[item.id] ?: CompletionStatus.PENDING,
                    )
                }
                Triple(routine.name, enrichedItems, tagValues)
            }.collect { (routineName, items, _) ->
                completionRepository.initializeForDate(today, items.map { it.id })
                val notification = buildProgressNotification(routineName, items)
                updateNotification(notification)
            }
        }
    }

    private fun startPeriodicRefresh() {
        periodicJob?.cancel()
        periodicJob = serviceScope.launch {
            while (true) {
                delay(REFRESH_INTERVAL_MS)
                observeJob?.cancel()
                startObserving()
            }
        }
    }

    private fun buildProgressNotification(
        routineName: String,
        items: List<RoutineItem>,
    ): Notification {
        val now = LocalTime.now()
        val total = items.size
        val completed = items.count { it.completionStatus == CompletionStatus.COMPLETED }
        val skipped = items.count { it.completionStatus == CompletionStatus.SKIPPED }
        val done = completed + skipped
        val progress = if (total > 0) (done * 100) / total else 0

        val currentItem = findCurrentItem(items, now)
        val nextItem = findNextPendingItem(items, currentItem)

        val contentTitle = "$routineName · $completed/$total completed"

        val contentText = buildString {
            if (currentItem != null) {
                val timeStr = formatTimeRange(currentItem)
                if (timeStr != null) append("$timeStr ")
                append(currentItem.title)
            } else if (done == total && total > 0) {
                append("All done for today!")
            } else {
                append("Check your routine")
            }
        }

        val bigText = buildString {
            append("━".repeat(20))
            append(" $progress%\n")

            if (currentItem != null) {
                val status = if (currentItem.completionStatus == CompletionStatus.PENDING) "🔵" else "✅"
                append("$status Current: ${currentItem.title}\n")
            }

            if (nextItem != null) {
                val timeStr = formatTimeRange(nextItem)
                val timeNote = if (timeStr != null) " ($timeStr)" else ""
                append("⏭ Next: ${nextItem.title}$timeNote\n")
            }

            append("\n$completed done · $skipped skipped · ${total - done} remaining")
        }

        val builder = NotificationCompat.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(total, done, false)
            .setContentIntent(createOpenIntent())
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        if (currentItem != null && currentItem.completionStatus == CompletionStatus.PENDING) {
            builder.addAction(
                R.drawable.ic_check,
                "Done ✓",
                createActionIntent(ACTION_COMPLETE, currentItem.id),
            )
            builder.addAction(
                R.drawable.ic_skip,
                "Skip →",
                createActionIntent(ACTION_SKIP, currentItem.id),
            )
        }

        builder.addAction(
            0,
            "Open",
            createOpenIntent(),
        )

        return builder.build()
    }

    private fun buildLoadingNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle("Routine")
            .setContentText("Loading your routine…")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(createOpenIntent())
            .build()

    private fun buildNoRoutineNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle("Routine")
            .setContentText("No routine configured for today.")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(createOpenIntent())
            .build()

    private fun findCurrentItem(items: List<RoutineItem>, now: LocalTime): RoutineItem? {
        val timeBasedCurrent = items.firstOrNull { item ->
            item.completionStatus == CompletionStatus.PENDING &&
                item.startTime != null &&
                item.endTime != null &&
                !now.isBefore(item.startTime) &&
                now.isBefore(item.endTime)
        }
        if (timeBasedCurrent != null) return timeBasedCurrent

        return items.firstOrNull { it.completionStatus == CompletionStatus.PENDING }
    }

    private fun findNextPendingItem(
        items: List<RoutineItem>,
        currentItem: RoutineItem?,
    ): RoutineItem? {
        if (currentItem == null) return items.firstOrNull { it.completionStatus == CompletionStatus.PENDING }

        val currentIndex = items.indexOf(currentItem)
        return items
            .drop(currentIndex + 1)
            .firstOrNull { it.completionStatus == CompletionStatus.PENDING }
    }

    private fun formatTimeRange(item: RoutineItem): String? {
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        return when {
            item.startTime != null && item.endTime != null ->
                "${item.startTime.format(formatter)} - ${item.endTime.format(formatter)}"
            item.startTime != null -> item.startTime.format(formatter)
            else -> null
        }
    }

    private fun createOpenIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createActionIntent(action: String, itemId: String): PendingIntent {
        val intent = Intent(this, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_ITEM_ID, itemId)
        }
        val requestCode = when (action) {
            ACTION_COMPLETE -> REQUEST_COMPLETE
            ACTION_SKIP -> REQUEST_SKIP
            else -> REQUEST_OPEN
        }
        return PendingIntent.getBroadcast(
            this,
            requestCode + itemId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
    }

    private fun updateNotification(notification: Notification) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        val statusChannel = NotificationChannel(
            CHANNEL_STATUS,
            getString(R.string.notification_channel_status),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_status_desc)
            setShowBadge(false)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.notification_channel_reminders_desc)
        }

        manager.createNotificationChannels(listOf(statusChannel, reminderChannel))
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_STATUS = "routine_status"
        const val CHANNEL_REMINDERS = "routine_reminders"
        const val ACTION_COMPLETE = "com.routine.daily.ACTION_COMPLETE"
        const val ACTION_SKIP = "com.routine.daily.ACTION_SKIP"
        const val ACTION_STOP = "com.routine.daily.ACTION_STOP"
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val REQUEST_OPEN = 1000
        const val REQUEST_COMPLETE = 2000
        const val REQUEST_SKIP = 3000
        const val REFRESH_INTERVAL_MS = 60_000L

        fun start(context: Context) {
            val intent = Intent(context, RoutineNotificationService::class.java)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, RoutineNotificationService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
