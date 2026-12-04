package com.daytogether.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytogether.app.isolatedTargetContext
import com.daytogether.app.data.repository.ChecklistRepository
import com.daytogether.app.data.repository.EventRepository
import com.daytogether.app.data.repository.ProfileRepository
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChecklistMigrationTest {
    @Test
    fun preservesEventsAndProfilesAndPersistsChecklist(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = isolatedTargetContext()
        val name = "checklist-migration-${UUID.randomUUID()}.db"
        val schema = instrumentation.context.assets
            .open("${AppDatabase::class.java.name}/2.json").bufferedReader().use {
                JSONObject(it.readText()).getJSONObject("database")
            }
        fun openDatabase(): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, name).build()

        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                val entities = schema.getJSONArray("entities")
                repeat(entities.length()) { index ->
                    val entity = entities.getJSONObject(index)
                    val table = entity.getString("tableName")
                    db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                    val indices = entity.optJSONArray("indices") ?: JSONArray()
                    repeat(indices.length()) {
                        db.execSQL(indices.getJSONObject(it).getString("createSql").replace("\${TABLE_NAME}", table))
                    }
                }
                val setup = schema.getJSONArray("setupQueries")
                repeat(setup.length()) { db.execSQL(setup.getString(it)) }
                db.execSQL("INSERT INTO profiles (id, name, color) VALUES (7, 'Camille', 42), (8, 'Alex', 32)")
                db.execSQL("INSERT INTO events (title, date, time, profileId, category) VALUES ('Visite', 20000, 540, 7, 'Health')")
                db.version = 2
            }

            val first = openDatabase()
            try {
                assertEquals(listOf(7L, 8L), first.profileDao().observeAll().first().map { it.id })
                assertEquals("Visite", EventRepository(first.eventDao()).events.first().single().input.title)
                val repository = ChecklistRepository(first.checklistDao(), first.checklistItemDao())
                repository.saveChecklist(null, "Courses", 8)
                val list = repository.checklists.first().single()
                repository.saveItem(list.id, null, "Pain")
                repository.toggleItem(repository.checklists.first().single().items.single().id)
                assertFalse(ProfileRepository(first.profileDao()).delete(8))
            } finally {
                first.close()
            }

            val reopened = openDatabase()
            try {
                val repository = ChecklistRepository(reopened.checklistDao(), reopened.checklistItemDao())
                val checklist = repository.checklists.first().single()
                assertEquals("Courses", checklist.title)
                assertEquals(1, checklist.completedCount)
                repository.deleteChecklist(checklist.id)
                val sql = reopened.openHelper.readableDatabase
                sql.query("SELECT COUNT(*) FROM checklist_items").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals(0, cursor.getInt(0))
                }
                assertTrue(ProfileRepository(reopened.profileDao()).delete(8))
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
