package com.daytogether.app.data.local

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytogether.app.data.repository.ChecklistRepository
import com.daytogether.app.data.repository.EventRepository
import com.daytogether.app.isolatedTargetContext
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChecklistEventMigrationTest {
    @Test
    fun migratesVersionFiveAndKeepsLinkedChecklistsWhenEventIsDeleted(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = isolatedTargetContext()
        val name = "checklist-event-migration-${UUID.randomUUID()}.db"
        val schema = instrumentation.context.assets
            .open("${AppDatabase::class.java.name}/5.json").bufferedReader().use {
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
                db.execSQL("INSERT INTO events (id, title, date, time, profileId, category, reminderMinutes) VALUES (10, 'Visite', 20000, 540, 7, 'Health', 15)")
                db.execSQL("INSERT INTO checklists (id, title, profileId, createdAt) VALUES (20, 'Courses', 7, 1000), (21, 'Famille', NULL, 2000)")
                db.execSQL("INSERT INTO checklist_items (id, checklistId, text, completed) VALUES (30, 20, 'Pain', 1), (31, 20, 'Lait', 0), (32, 21, 'Tâche commune', 1)")
                db.execSQL("INSERT INTO public_holidays (year, date, name, fetchedAt) VALUES (2027, '2027-01-01', '1er janvier', 1000)")
                db.version = 5
            }

            val database = AppDatabase.open(context, name)
            try {
                val checklists = ChecklistRepository(database.checklistDao(), database.checklistItemDao())
                val events = EventRepository(database.eventDao())
                val originals = checklists.checklists.first()
                assertEquals(listOf(20L, 21L), originals.map { it.id })
                assertTrue(originals.all { it.eventId == null })
                val (shopping, family) = originals
                assertEquals(listOf(30L, 31L), shopping.items.map { it.id })
                assertEquals(0.5f, shopping.progress, 0f)
                assertEquals(32L, family.items.single().id)
                assertEquals("Camille", database.profileDao().observeAll().first().single().name)
                assertEquals("Visite", events.events.first().single().input.title)
                assertEquals(15, events.events.first().single().input.reminder.minutesBefore)
                assertEquals("1er janvier", database.holidayDao().findYear(2027).single().name)

                checklists.saveChecklist(shopping.id, shopping.title, shopping.profileId, eventId = 10)
                checklists.saveChecklist(null, "Documents", null, eventId = 10)
                val linked = checklists.checklists.first()
                assertEquals(2, linked.count { it.eventId == 10L })
                assertEquals(shopping.copy(eventId = 10), linked.first())
                assertEquals(family, linked[1])

                checklists.saveChecklist(shopping.id, shopping.title, shopping.profileId, eventId = null)
                assertEquals(shopping, checklists.checklists.first().first())
                checklists.saveChecklist(shopping.id, shopping.title, shopping.profileId, eventId = 10)

                events.delete(10)
                assertTrue(events.events.first().isEmpty())
                assertEquals(linked.map { it.copy(eventId = null) }, checklists.checklists.first())
            } finally {
                database.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
