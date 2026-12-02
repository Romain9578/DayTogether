package com.daytogether.app.data.repository

import android.content.Context
import com.daytogether.app.data.local.AppDatabase
import com.daytogether.app.data.local.EventDao
import com.daytogether.app.data.local.EventEntity
import com.daytogether.app.data.model.Event
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.EventReminder
import com.daytogether.app.data.model.Profile
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.map

class EventRepository(private val dao: EventDao) {
    constructor(context: Context) : this(AppDatabase.getInstance(context).eventDao())

    val events = dao.observeAll().map { rows ->
        rows.map { (event, profile) ->
            Event(
                event.id,
                EventInput(
                    date = LocalDate.ofEpochDay(event.date),
                    time = LocalTime.ofSecondOfDay(event.time * 60L),
                    title = event.title,
                    description = event.description.orEmpty(),
                    profileId = event.profileId,
                    category = EventCategory.valueOf(event.category),
                    reminder = EventReminder.fromMinutes(event.reminderMinutes)
                ),
                Profile(profile.id, profile.name, profile.color)
            )
        }
    }

    suspend fun save(id: Long?, input: EventInput): Long {
        require(input.isValid)
        val event = EventEntity(
            id = id ?: 0,
            title = input.title.trim(),
            description = input.description.trim().ifEmpty { null },
            date = input.date.toEpochDay(),
            time = input.time.hour * 60 + input.time.minute,
            profileId = requireNotNull(input.profileId),
            category = input.category.name,
            reminderMinutes = input.reminder.minutesBefore
        )
        if (id == null) return dao.insert(event)
        check(dao.update(event) == 1)
        return id
    }

    suspend fun delete(id: Long) = dao.delete(id)
}
