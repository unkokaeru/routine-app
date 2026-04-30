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
import com.routine.daily.util.currentDateFlow
import com.routine.daily.util.currentTimeFlow
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        observeJob?.cancel()
        super.onDestroy()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startObserving() {
        observeJob?.cancel()
        observeJob = serviceScope.launch {
            currentDateFlow()
                .flatMapLatest { date -> notificationStream(date) }
                .collect { updateNotification(it) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun notificationStream(date: LocalDate) =
        routineRepository.observeAllRoutines()
            .map { routines -> routines.firstOrNull { date.dayOfWeek in it.applicableDays } }
            .flatMapLatest { routine ->
                if (routine == null) {
                    flowOf(buildNoRoutineNotification())
                } else {
                    combine(
                        routineRepository.observeItemsByRoutine(routine.id),
                        tagRepository.observeAll(),
                        completionRepository.observeCompletions(date),
                        currentTimeFlow(),
                    ) { items, tags, completions, now ->
                        val tagValues = tags.associate { it.id to it.resolveValueForDate(date) }
                        val visible = items
                            .filter { ConditionEvaluator.evaluate(it.condition, tagValues) }
                            .map { it.copy(completionStatus = completions[it.id] ?: CompletionStatus.PENDING) }
                        completionRepository.initializeForDate(date, visible.map { it.id })
                        buildProgressNotification(routine.name, visible, now)
                    }
                }
            }

    private fun buildProgressNotification(
        routineName: String,
        items: List<RoutineItem>,
        now: LocalTime,
    ): Notification {
        val total = items.size
        val completed = items.count { it.completionStatus == CompletionStatus.COMPLETED }
        val skipped = items.count { it.completionStatus == CompletionStatus.SKIPPED }
        val done = completed + skipped
        val progress = if (total > 0) (done * 100) / total else 0

        val currentItem = findCurrentItem(items, now)
        val nextItem = findNextPendingItem(items, currentItem)

        val contentTitle = getString(
            R.string.notification_progress_format,
            routineName,
            completed,
            total,
        )

        val contentText = buildString {
            if (currentItem != null) {
                formatTimeRange(currentItem)?.let { append("$it ") }
                append(currentItem.title)
            } else if (done == total && total > 0) {
                append(getString(R.string.notification_all_done))
            } else {
                append(getString(R.string.notification_check))
            }
        }

        val bigText = buildString {
            append("━".repeat(20))
            append(" $progress%\n")
            if (currentItem != null) {
                val status = if (currentItem.completionStatus == CompletionStatus.PENDING) "•" else "✓"
                append("$status ")
                append(getString(R.string.notification_current_format, currentItem.title))
                append("\n")
            }
            if (nextItem != null) {
                val timeStr = formatTimeRange(nextItem)?.let { " ($it)" }.orEmpty()
                append("→ ")
                append(getString(R.string.notification_next_format, nextItem.title + timeStr))
                append("\n")
            }
            append("\n")
            append(getString(R.string.notification_summary_format, completed, skipped, total - done))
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
                getString(R.string.action_done),
                createActionIntent(ACTION_COMPLETE, currentItem.id),
            )
            builder.addAction(
                R.drawable.ic_skip,
                getString(R.string.action_skip),
                createActionIntent(ACTION_SKIP, currentItem.id),
            )
        }

        builder.addAction(0, getString(R.string.action_open), createOpenIntent())

        return builder.build()
    }

    private fun buildLoadingNotification(): Notification =
        baseNotification(getString(R.string.notification_loading))

    private fun buildNoRoutineNotification(): Notification =
        baseNotification(getString(R.string.notification_no_routine))

    private fun baseNotification(text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_check)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(createOpenIntent())
            .build()

    private fun findCurrentItem(items: List<RoutineItem>, now: LocalTime): RoutineItem? {
        items.firstOrNull { item ->
            item.completionStatus == CompletionStatus.PENDING &&
                item.startTime != null &&
                item.endTime != null &&
                !now.isBefore(item.startTime) &&
                now.isBefore(item.endTime)
        }?.let { return it }

        return items.firstOrNull { it.completionStatus == CompletionStatus.PENDING }
    }

    private fun findNextPendingItem(
        items: List<RoutineItem>,
        currentItem: RoutineItem?,
    ): RoutineItem? {
        if (currentItem == null) {
            return items.firstOrNull { it.completionStatus == CompletionStatus.PENDING }
        }
        val currentIndex = items.indexOf(currentItem)
        return items.drop(currentIndex + 1)
            .firstOrNull { it.completionStatus == CompletionStatus.PENDING }
    }

    private fun formatTimeRange(item: RoutineItem): String? {
        return when {
            item.startTime != null && item.endTime != null ->
                "${item.startTime.format(TIME_FORMATTER)} – ${item.endTime.format(TIME_FORMATTER)}"
            item.startTime != null -> item.startTime.format(TIME_FORMATTER)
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
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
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

        private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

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
