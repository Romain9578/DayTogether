package com.daytogether.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytogether.app.isolatedTargetContext
import com.daytogether.app.data.model.EventReminder
import com.daytogether.app.data.repository.ChecklistRepository
import com.daytogether.app.data.repository.EventRepository
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderMigrationTest {
    @Test
    fun preservesVersionThreeDataAndDefaultsToNoReminder(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = isolatedTargetContext()
        val name = "reminders-test-${UUID.randomUUID()}.db"
        val schema = instrumentation.context.assets
            .open("${AppDatabase::class.java.name}/3.json").bufferedReader().use {
                JSONObject(it.readText()).getJSONObject("database")
            }

        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                val entities = schema.getJSONArray("entities")
                repeat(entities.length()) { index ->
                    val entity = entities.getJSONObject(index)
                    val table = entity.getString("tableName")
                    db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                    entity.optJSONArray("indices")?.let { indices ->
                        repeat(indices.length()) {
                            db.execSQL(indices.getJSONObject(it).getString("createSql").replace("\${TABLE_NAME}", table))
                        }
                    }
                }
                val setup = schema.getJSONArray("setupQueries")
                repeat(setup.length()) { db.execSQL(setup.getString(it)) }
                db.execSQL("INSERT INTO profiles (id, name, color) VALUES (7, 'Camille', 42)")
                db.execSQL("INSERT INTO events (title, date, time, profileId, category) VALUES ('Visite', 20000, 540, 7, 'Health')")
                db.execSQL("INSERT INTO checklists (id, title, profileId, createdAt) VALUES (9, 'Courses', 7, 1000)")
                db.execSQL("INSERT INTO checklist_items (checklistId, text, completed) VALUES (9, 'Pain', 1)")
                db.version = 3
            }

            val database = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            try {
                val events = EventRepository(database.eventDao())
                val event = events.events.first().single()
                assertEquals(EventReminder.None, event.input.reminder)
                assertEquals("Visite", event.input.title)
                assertEquals("Camille", event.profile.name)
                val checklist = ChecklistRepository(database.checklistDao(), database.checklistItemDao())
                    .checklists.first().single()
                assertEquals("Courses", checklist.title)
                assertEquals("Pain", checklist.items.single().text)
                assertTrue(checklist.items.single().completed)

                events.save(event.id, event.input.copy(reminder = EventReminder.OneHour))
                assertEquals(EventReminder.OneHour, events.events.first().single().input.reminder)
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
