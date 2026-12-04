package com.daytogether.app.reminder

import kotlinx.coroutines.CancellationException
import org.junit.Assert.*
import org.junit.Test

class ReminderScheduleResultTest {
    @Test
    fun fallsBackWhenExactPermissionIsRevoked() {
        val calls = mutableListOf<String>()
        val result = scheduleReminderAlarm(
            exact = { throw SecurityException("permission revoked") },
            inexact = { calls.add("fallback") },
            keepBackup = true,
            onFailure = { calls.add("exact failed") }
        )

        assertEquals(ReminderScheduleResult.Inexact, result)
        assertEquals(listOf("exact failed", "fallback"), calls)
    }

    @Test
    fun reportsFailureWhenBothMethodsFailAndAllowsRetry() {
        val errors = mutableListOf<Exception>()
        val result = scheduleReminderAlarm(
            exact = { throw IllegalStateException("exact unavailable") },
            inexact = { throw IllegalStateException("inexact unavailable") },
            keepBackup = true,
            onFailure = { errors.add(it) }
        )

        assertEquals(ReminderScheduleResult.Failed, result)
        assertEquals(2, errors.size)
        assertEquals(ReminderScheduleResult.Inexact, scheduleReminderAlarm(null, {}, true) { fail(it.message) })
    }

    @Test
    fun failedBackupDoesNotInvalidateSuccessfulExactAlarm() {
        val result = scheduleReminderAlarm(
            exact = {},
            inexact = { throw IllegalStateException("backup unavailable") },
            keepBackup = true,
            onFailure = {}
        )
        assertEquals(ReminderScheduleResult.Exact, result)
    }

    @Test
    fun doesNotTryFallbackAfterCancellation() {
        val cancellation = CancellationException("cancelled")
        val thrown = runCatching {
            scheduleReminderAlarm({ throw cancellation }, { fail("unexpected fallback") }, true) {
                fail("cancellation must propagate")
            }
        }.exceptionOrNull()
        assertSame(cancellation, thrown)
    }
}
