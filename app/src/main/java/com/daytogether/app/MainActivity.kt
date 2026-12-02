package com.daytogether.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.daytogether.app.reminder.ReminderScheduler
import com.daytogether.app.ui.DayTogetherApp
import com.daytogether.app.ui.theme.DayTogetherTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val reminderEvent = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        reminderEvent.value = if (savedInstanceState == null) reminderId(intent)
        else savedInstanceState.getLong("reminderEvent").takeIf { it > 0 }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            DayTogetherTheme {
                DayTogetherApp(reminderEvent) { id -> reminderEvent.compareAndSet(id, null) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            try {
                ReminderScheduler.reschedule(applicationContext)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("DayTogetherReminder", "Could not restore reminders", failure)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        reminderEvent.value = reminderId(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        reminderEvent.value?.let { outState.putLong("reminderEvent", it) }
        super.onSaveInstanceState(outState)
    }

    private fun reminderId(intent: Intent): Long? {
        val data = intent.data ?: return null
        if (intent.action != ReminderScheduler.OPEN_EVENT || data.scheme != "daytogether" || data.host != "event") return null
        return data.pathSegments.singleOrNull()?.toLongOrNull()?.takeIf { it > 0 }
    }
}
