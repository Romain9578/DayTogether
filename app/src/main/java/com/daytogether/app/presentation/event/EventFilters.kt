package com.daytogether.app.presentation.event

import com.daytogether.app.data.model.Event
import com.daytogether.app.data.model.EventCategory

data class EventFilters(
    val profileIds: Set<Long> = emptySet(),
    val category: EventCategory? = null
) {
    val isActive: Boolean
        get() = profileIds.isNotEmpty() || category != null

    fun applyTo(events: List<Event>): List<Event> {
        if (!isActive) return events
        return events.filter { event ->
            (profileIds.isEmpty() || event.profile.id in profileIds) &&
                (category == null || event.input.category == category)
        }
    }

    fun toggleProfile(id: Long): EventFilters = copy(
        profileIds = if (id in profileIds) profileIds - id else profileIds + id
    )
}
