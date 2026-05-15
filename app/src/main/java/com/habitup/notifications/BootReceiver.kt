package com.habitup.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val settings = ReminderScheduler.getSettings(context)
            if (settings.enabled) {
                ReminderScheduler.scheduleNextReminder(context, settings.hour, settings.minute)
            }
        }
    }
}
