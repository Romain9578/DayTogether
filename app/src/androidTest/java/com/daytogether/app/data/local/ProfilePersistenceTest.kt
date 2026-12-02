package com.daytogether.app.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.daytogether.app.data.model.Profile
import com.daytogether.app.data.repository.ProfileRepository
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfilePersistenceTest {
    @Test
    fun readsUpdatedProfileAfterReopeningDatabase(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "profiles-test-${UUID.randomUUID()}.db"
        suspend fun <T> withDatabase(block: suspend (AppDatabase) -> T): T {
            val database = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
            return try {
                block(database)
            } finally {
                database.close()
            }
        }

        try {
            val expected = withDatabase { database ->
                val repository = ProfileRepository(database.profileDao())
                repository.save(null, "Camille", 42)
                val profile = repository.profiles.first().single()
                assertTrue(profile.id > 0)

                repository.save(profile.id, "Camille Martin", 17)
                Profile(profile.id, "Camille Martin", 17)
            }

            withDatabase { database ->
                val repository = ProfileRepository(database.profileDao())
                assertEquals(listOf(expected), repository.profiles.first())
                repository.delete(expected.id)
            }

            withDatabase { database ->
                assertTrue(ProfileRepository(database.profileDao()).profiles.first().isEmpty())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }
}
