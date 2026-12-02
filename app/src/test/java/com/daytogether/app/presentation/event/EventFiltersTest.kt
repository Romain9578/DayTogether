package com.daytogether.app.presentation.event

import com.daytogether.app.data.model.Event
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventCategory.Health
import com.daytogether.app.data.model.EventCategory.Work
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.Profile
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class EventFiltersTest {
    private val first = event(1, 10, Work)
    private val second = event(2, 20, Health)
    private val third = event(3, 10, Health)
    private val fourth = event(4, 30, Work)
    private val events = listOf(first, second, third, fourth)

    @Test
    fun includesEventsFromAnySelectedProfileInOriginalOrder() {
        val filters = EventFilters().toggleProfile(10).toggleProfile(20)
        assertEquals(listOf(first, second, third), filters.applyTo(events))
        assertEquals(listOf(second), filters.toggleProfile(10).applyTo(events))
    }

    @Test
    fun filtersByCategoryAcrossAllProfiles() {
        assertEquals(listOf(second, third), EventFilters(category = Health).applyTo(events))
    }

    @Test
    fun requiresBothProfileAndCategoryWhenCombined() {
        val filters = EventFilters(profileIds = setOf(10, 30), category = Health)
        assertEquals(listOf(third), filters.applyTo(events))
        assertEquals(emptyList<Event>(), filters.copy(category = EventCategory.Studies).applyTo(events))
    }

    @Test
    fun resetsBothCriteriaWithoutChangingStoredEvents() {
        val state = EventUiState(events = events, filters = EventFilters(setOf(10), Health))
        val reset = state.resetFilters()

        assertFalse(reset.filters.isActive)
        assertEquals(events, reset.filteredEvents)
        assertEquals(events, reset.events)
    }

    private fun event(id: Long, profileId: Long, category: EventCategory): Event {
        val profile = Profile(profileId, "Profil $profileId", 0)
        val input = EventInput(
            date = LocalDate.of(2026, 12, 2),
            time = LocalTime.of(9, id.toInt()),
            title = "Événement $id",
            profileId = profileId,
            category = category
        )
        return Event(id, input, profile)
    }
}
