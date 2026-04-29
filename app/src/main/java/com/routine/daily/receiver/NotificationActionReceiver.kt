package com.routine.daily.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.routine.daily.data.repository.CompletionRepository
import com.routine.daily.service.RoutineNotificationService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject lateinit var completionRepository: CompletionRepository

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val itemId = intent.getStringExtra(RoutineNotificationService.EXTRA_ITEM_ID) ?: return
        val today = LocalDate.now()

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    RoutineNotificationService.ACTION_COMPLETE -> {
                        completionRepository.markCompleted(itemId, today)
                    }
                    RoutineNotificationService.ACTION_SKIP -> {
                        completionRepository.markSkipped(itemId, today)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
