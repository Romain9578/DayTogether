package com.daytogether.app.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.daytogether.app.MainActivity
import com.daytogether.app.R
import com.daytogether.app.data.model.Event
import com.daytogether.app.data.repository.EventRepository
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object ReminderScheduler {
    const val CHANNEL_ID = "event_reminders"
    const val OPEN_EVENT = "com.daytogether.app.OPEN_REMINDER_EVENT"
    internal const val ACTION_EXACT = "com.daytogether.app.REMINDER_EXACT"
    internal const val ACTION_FALLBACK = "com.daytogether.app.REMINDER_FALLBACK"
    internal const val TRIGGER = "trigger"

    private val mutex = Mutex()

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.reminder_channel_description)
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun notificationsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL_ID)
        return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            channel?.importance != NotificationManager.IMPORTANCE_NONE
    }

    suspend fun synchronizeEvent(context: Context, id: Long): ReminderScheduleResult = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val event = EventRepository(context).events.first().firstOrNull { it.id == id }
                val result = if (event == null) {
                    delivered(context).edit().remove(id.toString()).apply()
                    ReminderScheduleResult.NotNeeded
                } else {
                    scheduleFuture(context, event)
                }
                if (result == ReminderScheduleResult.NotNeeded) cancelAlarms(context, id)
                if (result != ReminderScheduleResult.Failed) {
                    NotificationManagerCompat.from(context).cancel(id.toString(), 0)
                }
                result
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("DayTogetherReminder", "Could not synchronize reminder", failure)
                ReminderScheduleResult.Failed
            }
        }
    }

    suspend fun reschedule(context: Context, clockChanged: Boolean = false) = withContext(Dispatchers.IO) {
        mutex.withLock {
            createChannel(context)
            EventRepository(context).events.first().forEach { event ->
                if (clockChanged) cancelAlarms(context, event.id)
                scheduleFuture(context, event)
            }
        }
    }

    private fun scheduleFuture(context: Context, event: Event): ReminderScheduleResult {
        val trigger = event.input.futureReminder(ZoneId.systemDefault(), Instant.now())?.toEpochMilli()
            ?: return ReminderScheduleResult.NotNeeded
        if (delivered(context).getLong(event.id.toString(), Long.MIN_VALUE) == trigger) {
            return ReminderScheduleResult.NotNeeded
        }
        val manager = context.getSystemService(AlarmManager::class.java)
        val exact: (() -> Unit)? = if (canScheduleExact(context)) {
            {
                val pending = requireNotNull(alarmIntent(context, event.id, ACTION_EXACT, trigger))
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } else null

        return scheduleReminderAlarm(
            exact = exact,
            inexact = { scheduleFallback(context, manager, event.id, trigger) },
            // The inexact alarm survives revocation of exact-alarm access on Android 12+.
            keepBackup = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            onFailure = { Log.w("DayTogetherReminder", "Could not schedule alarm", it) }
        )
    }

    private fun scheduleFallback(context: Context, manager: AlarmManager, id: Long, trigger: Long) {
        val fallback = requireNotNull(alarmIntent(context, id, ACTION_FALLBACK, trigger))
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, fallback)
    }

    private fun cancelAlarms(context: Context, id: Long) {
        val manager = context.getSystemService(AlarmManager::class.java)
        for (action in listOf(ACTION_EXACT, ACTION_FALLBACK)) {
            alarmIntent(context, id, action, trigger = null)?.let {
                manager.cancel(it)
                it.cancel()
            }
        }
    }

    private fun alarmIntent(context: Context, id: Long, action: String, trigger: Long?): PendingIntent? {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(action)
            .setData(Uri.parse("daytogether://reminder/$id"))
        if (trigger != null) intent.putExtra(TRIGGER, trigger)
        val mode = if (trigger == null) PendingIntent.FLAG_NO_CREATE else PendingIntent.FLAG_UPDATE_CURRENT
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or mode)
    }

    @SuppressLint("MissingPermission")
    internal suspend fun deliver(context: Context, id: Long, trigger: Long) = mutex.withLock {
        val event = EventRepository(context).events.first().firstOrNull { it.id == id } ?: return@withLock
        val expected = event.input.reminderTime(ZoneId.systemDefault())?.toEpochMilli()
        val key = id.toString()
        val history = delivered(context)
        if (!canDeliverReminder(expected, trigger, history.getLong(key, Long.MIN_VALUE), System.currentTimeMillis())) {
            return@withLock
        }

        createChannel(context)
        if (!notificationsAllowed(context)) return@withLock
        val locale = context.resources.configuration.locales[0]
        val date = event.input.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))
        val time = event.input.time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
        val message = context.getString(R.string.reminder_notification_content, date, time, event.profile.name)
        val launch = Intent(context, MainActivity::class.java).setAction(OPEN_EVENT)
            .setData(Uri.parse("daytogether://event/$id"))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val openEvent = PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reminder)
            .setContentTitle(event.input.title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openEvent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        // Persist the claim before posting so a process restart cannot alert twice.
        if (!history.edit().putLong(key, trigger).commit()) return@withLock
        try {
            NotificationManagerCompat.from(context).notify(key, 0, notification)
        } catch (_: SecurityException) {
            history.edit().remove(key).commit()
            return@withLock
        }
        cancelAlarms(context, id)
    }

    private fun delivered(context: Context) =
        context.getSharedPreferences("event_reminder_delivery", Context.MODE_PRIVATE)
}
