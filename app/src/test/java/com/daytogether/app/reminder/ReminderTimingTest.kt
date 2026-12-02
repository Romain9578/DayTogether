package com.daytogether.app.reminder

import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.EventReminder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ReminderTimingTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val event = EventInput(LocalDate.of(2026, 12, 2), LocalTime.of(10, 0))

    @Test
    fun calculatesEverySupportedOffset() {
        val atTime = Instant.parse("2026-12-02T09:00:00Z")
        assertNull(event.reminderTime(zone))
        EventReminder.entries.filter { it != EventReminder.None }.forEach { option ->
            assertEquals(
                atTime.minusSeconds(option.minutesBefore * 60L),
                event.copy(reminder = option).reminderTime(zone)
            )
        }
    }

    @Test
    fun skipsPastAndCurrentReminders() {
        val input = event.copy(reminder = EventReminder.FiveMinutes)
        val trigger = Instant.parse("2026-12-02T08:55:00Z")
        assertEquals(trigger, input.futureReminder(zone, trigger.minusSeconds(1)))
        assertNull(input.futureReminder(zone, trigger))
        assertNull(input.futureReminder(zone, trigger.plusSeconds(1)))
    }

    @Test
    fun oneDayKeepsLocalTimeAcrossDaylightSavingChange() {
        val input = event.copy(date = LocalDate.of(2026, 3, 29), reminder = EventReminder.OneDay)
        assertEquals(Instant.parse("2026-03-28T09:00:00Z"), input.reminderTime(zone))
    }

    @Test
    fun acceptsLateFallbackAndRejectsDuplicateOrStaleDelivery() {
        assertTrue(canDeliverReminder(200, 200, Long.MIN_VALUE, 250))
        assertFalse(canDeliverReminder(200, 200, 200, 250))
        assertFalse(canDeliverReminder(300, 200, Long.MIN_VALUE, 250))
        assertFalse(canDeliverReminder(null, 200, Long.MIN_VALUE, 250))
        assertFalse(canDeliverReminder(200, 200, Long.MIN_VALUE, 199))
    }
}
