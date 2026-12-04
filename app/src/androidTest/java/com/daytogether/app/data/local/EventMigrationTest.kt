package com.daytogether.app.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytogether.app.isolatedTargetContext
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.Profile
import com.daytogether.app.data.repository.EventRepository
import com.daytogether.app.data.repository.ProfileRepository
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventMigrationTest {
    @Test
    fun migratesProfilesAndPersistsEventsWithProtectedProfile(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = isolatedTargetContext()
        val name = "events-migration-${UUID.randomUUID()}.db"
        val schemaPath = "${AppDatabase::class.java.name}/1.json"
        val schema = instrumentation.context.assets.open(schemaPath).bufferedReader().use {
            JSONObject(it.readText()).getJSONObject("database")
        }
        val originalProfile = Profile(7, "Camille", 42)
        val day = LocalDate.of(2026, 12, 2)
        val early = EventInput(day, LocalTime.of(8, 0), "Tôt", profileId = originalProfile.id)
        val late = early.copy(time = LocalTime.of(17, 0), title = "Tard")

        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
                val entity = schema.getJSONArray("entities").getJSONObject(0)
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", "profiles"))
                val setup = schema.getJSONArray("setupQueries")
                repeat(setup.length()) { db.execSQL(setup.getString(it)) }
                db.execSQL(
                    "INSERT INTO profiles (id, name, color) VALUES (?, ?, ?)",
                    arrayOf<Any>(originalProfile.id, originalProfile.name, originalProfile.color)
                )
                db.version = 1
            }

            val first = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            try {
                val profiles = ProfileRepository(first.profileDao())
                val events = EventRepository(first.eventDao())
                assertEquals(listOf(originalProfile), profiles.profiles.first())
                events.save(null, late)
                events.save(null, early)
                assertFalse(profiles.delete(originalProfile.id))
                assertTrue(runCatching { events.save(null, early.copy(profileId = 100)) }.isFailure)
            } finally {
                first.close()
            }

            val reopened = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            try {
                val profiles = ProfileRepository(reopened.profileDao())
                val events = EventRepository(reopened.eventDao())
                val persisted = events.events.first()
                assertEquals(listOf(early, late), persisted.map { it.input })
                assertEquals(listOf(originalProfile, originalProfile), persisted.map { it.profile })
                persisted.forEach { events.delete(it.id) }
                assertTrue(profiles.delete(originalProfile.id))
            } finally {
                reopened.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
