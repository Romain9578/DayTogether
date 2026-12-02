package com.daytogether.app.reminder

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pending = goAsync()
        val app = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                withTimeout(8_000) {
                    when (action) {
                        ReminderScheduler.ACTION_EXACT, ReminderScheduler.ACTION_FALLBACK -> {
                            val id = intent.data?.lastPathSegment?.toLongOrNull() ?: return@withTimeout
                            ReminderScheduler.deliver(app, id, intent.getLongExtra(ReminderScheduler.TRIGGER, Long.MIN_VALUE))
                        }
                        Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
                        Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
                        AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                            ReminderScheduler.reschedule(app, clockChanged =
                                action == Intent.ACTION_TIME_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("DayTogetherReminder", "Reminder processing failed", failure)
            } finally {
                pending.finish()
            }
        }
    }
}
