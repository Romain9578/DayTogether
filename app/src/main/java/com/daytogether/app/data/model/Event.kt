package com.daytogether.app.data.model

import java.time.LocalDate
import java.time.LocalTime

enum class EventCategory { Work, Studies, Health, Family, Leisure, Other }

data class EventInput(
    val date: LocalDate,
    val time: LocalTime,
    val title: String = "",
    val description: String = "",
    val profileId: Long? = null,
    val category: EventCategory = EventCategory.Other,
    val reminder: EventReminder = EventReminder.None
) {
    val isValid: Boolean
        get() = title.isNotBlank() && profileId != null && profileId > 0
}

data class Event(val id: Long, val input: EventInput, val profile: Profile)
