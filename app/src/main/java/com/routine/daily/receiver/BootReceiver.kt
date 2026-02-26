package com.routine.daily.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.routine.daily.service.RoutineNotificationService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            RoutineNotificationService.start(context)
        }
    }
}
