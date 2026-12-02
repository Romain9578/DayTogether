package com.daytogether.app.data.repository

import com.daytogether.app.data.local.ProfileDao
import com.daytogether.app.data.local.ProfileEntity
import com.daytogether.app.data.model.Profile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileRepositoryTest {
    private val repository = ProfileRepository(TestProfileDao())

    @Test
    fun createsEditsAndDeletesObservableProfile() = runBlocking {
        repository.save(null, "  Marie Dupont  ", 42)
        val profile = repository.profiles.first().single()
        assertEquals(Profile(1, "Marie Dupont", 42), profile)

        repository.save(profile.id, "Marie Martin", 17)
        assertEquals(Profile(1, "Marie Martin", 17), repository.profiles.first().single())

        repository.delete(profile.id)
        assertTrue(repository.profiles.first().isEmpty())
    }

    @Test
    fun rejectsBlankAndLongNamesWithoutWritingToStorage() = runBlocking {
        repository.save(null, "A".repeat(Profile.MAX_NAME_LENGTH), 42)
        val profile = repository.profiles.first().single()

        assertTrue(runCatching { repository.save(null, " \t ", 42) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(
            runCatching { repository.save(profile.id, "B".repeat(Profile.MAX_NAME_LENGTH + 1), 17) }
                .exceptionOrNull() is IllegalArgumentException
        )
        assertEquals(listOf(profile), repository.profiles.first())
    }

    private class TestProfileDao : ProfileDao {
        private val profiles = MutableStateFlow<List<ProfileEntity>>(emptyList())
        override fun observeAll() = profiles
        override fun observeProfileIdsWithEvents() = flowOf(emptyList<Long>())

        override suspend fun insert(profile: ProfileEntity) {
            profiles.update { it + profile.copy(id = 1) }
        }

        override suspend fun update(profile: ProfileEntity) {
            profiles.update { list -> list.map { if (it.id == profile.id) profile else it } }
        }

        override suspend fun delete(id: Long): Int {
            val previousSize = profiles.value.size
            profiles.update { list -> list.filterNot { it.id == id } }
            return previousSize - profiles.value.size
        }
    }
}
