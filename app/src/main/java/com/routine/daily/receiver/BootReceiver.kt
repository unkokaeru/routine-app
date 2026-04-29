package com.routine.daily.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.routine.daily.data.repository.SettingsRepository
import com.routine.daily.service.RoutineNotificationService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (settingsRepository.notificationsEnabled.first()) {
                    RoutineNotificationService.start(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
