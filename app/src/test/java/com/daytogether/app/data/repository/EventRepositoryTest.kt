package com.daytogether.app.data.repository

import com.daytogether.app.data.local.EventDao
import com.daytogether.app.data.local.EventEntity
import com.daytogether.app.data.local.EventWithProfile
import com.daytogether.app.data.local.ProfileEntity
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.EventReminder
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class EventRepositoryTest {
    private val dao = TestEventDao()
    private val repository = EventRepository(dao)
    private val input = EventInput(LocalDate.of(2026, 12, 31), LocalTime.of(9, 15), "  Rendez-vous  ", profileId = 1)

    @Test
    fun rejectsBlankTitleOrMissingProfile() = runBlocking {
        for (invalid in listOf(input.copy(title = " "), input.copy(profileId = null), input.copy(profileId = 0))) {
            assertFalse(invalid.isValid)
            assertTrue(runCatching { repository.save(null, invalid) }.exceptionOrNull() is IllegalArgumentException)
        }
        assertTrue(repository.events.first().isEmpty())
    }

    @Test
    fun createsEditsAndDeletesEvent() = runBlocking {
        assertEquals(1L, repository.save(null, input.copy(description = " ")))
        val event = repository.events.first().single()
        assertEquals(input.copy(title = "Rendez-vous"), event.input)
        assertEquals(1L, event.profile.id)

        val edited = event.input.copy(
            date = input.date.plusDays(1), time = LocalTime.NOON, title = "Visite",
            description = "Détails", category = EventCategory.Health,
            reminder = EventReminder.FifteenMinutes
        )
        repository.save(event.id, edited)
        assertEquals(event.copy(input = edited), repository.events.first().single())

        repository.delete(event.id)
        assertTrue(repository.events.first().isEmpty())
    }

    private class TestEventDao : EventDao {
        private val rows = MutableStateFlow<List<EventEntity>>(emptyList())
        override fun observeAll() = rows.map { events ->
            events.map { EventWithProfile(it, ProfileEntity(1, "Camille", 42)) }
        }

        override suspend fun insert(event: EventEntity): Long {
            rows.value += event.copy(id = 1)
            return 1
        }

        override suspend fun update(event: EventEntity): Int {
            if (rows.value.none { it.id == event.id }) return 0
            rows.value = rows.value.map { if (it.id == event.id) event else it }
            return 1
        }

        override suspend fun delete(id: Long) {
            rows.value = rows.value.filterNot { it.id == id }
        }
    }
}
