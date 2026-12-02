package com.daytogether.app.reminder

import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.EventReminder
import java.time.Instant
import java.time.ZoneId

internal fun EventInput.reminderTime(zone: ZoneId): Instant? {
    if (reminder == EventReminder.None) return null
    val eventTime = date.atTime(time).atZone(zone)
    return if (reminder == EventReminder.OneDay) eventTime.minusDays(1).toInstant()
    else eventTime.minusMinutes(reminder.minutesBefore.toLong()).toInstant()
}

internal fun EventInput.futureReminder(zone: ZoneId, now: Instant): Instant? =
    reminderTime(zone)?.takeIf { it.isAfter(now) }

internal fun canDeliverReminder(expected: Long?, received: Long, delivered: Long, now: Long): Boolean =
    expected == received && received <= now && delivered != received
