package com.daytogether.app.presentation.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.daytogether.app.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationsUiState(
    val notificationsAllowed: Boolean = false,
    val exactAlarmsAllowed: Boolean = false
)

class NotificationsViewModel(private val app: Application) : AndroidViewModel(app) {
    private val mutableUiState = MutableStateFlow(NotificationsUiState())
    val uiState = mutableUiState.asStateFlow()

    fun refresh() {
        ReminderScheduler.createChannel(app)
        mutableUiState.value = NotificationsUiState(
            ReminderScheduler.notificationsAllowed(app),
            ReminderScheduler.canScheduleExact(app)
        )
    }
}
