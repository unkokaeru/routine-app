package com.routine.daily.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.routine.daily.data.repository.TagRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/**
 * Runs once per day, at midnight, to advance the value of `ALTERNATE` tags.
 *
 * The notification service observes a date-tick flow and refreshes its UI on its own;
 * this worker only handles persistent state mutations that need to happen exactly once
 * per calendar day even if the app is never opened.
 */
@HiltWorker
class DailyResetWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val tagRepository: TagRepository,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        tagRepository.advanceAlternateTags(LocalDate.now())
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "daily_reset"

        fun schedule(context: Context) {
            val now = LocalDateTime.now()
            val nextMidnight = LocalDateTime.of(now.toLocalDate().plusDays(1), LocalTime.MIDNIGHT)
            val initialDelay = Duration.between(now, nextMidnight)

            val request = PeriodicWorkRequestBuilder<DailyResetWorker>(
                repeatInterval = 1,
                repeatIntervalTimeUnit = TimeUnit.DAYS,
            )
                .setInitialDelay(initialDelay.toMillis(), TimeUnit.MILLISECONDS)
                .build()

            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request,
                )
        }
    }
}
