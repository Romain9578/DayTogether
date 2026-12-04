package com.daytogether.app.reminder

import kotlinx.coroutines.CancellationException

enum class ReminderScheduleResult { Exact, Inexact, NotNeeded, Failed }

internal fun scheduleReminderAlarm(
    exact: (() -> Unit)?,
    inexact: () -> Unit,
    keepBackup: Boolean,
    onFailure: (Exception) -> Unit
): ReminderScheduleResult {
    fun attempt(schedule: () -> Unit): Boolean = try {
        schedule()
        true
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        onFailure(failure)
        false
    }

    if (exact != null && attempt(exact)) {
        if (keepBackup) attempt(inexact)
        return ReminderScheduleResult.Exact
    }
    return if (attempt(inexact)) ReminderScheduleResult.Inexact else ReminderScheduleResult.Failed
}
