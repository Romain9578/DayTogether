package com.daytogether.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class EventWithProfile(
    @Embedded val event: EventEntity,
    @Embedded(prefix = "profile_") val profile: ProfileEntity
)

@Dao
interface EventDao {
    @Query("""
        SELECT events.*, profiles.id AS profile_id, profiles.name AS profile_name,
            profiles.color AS profile_color
        FROM events JOIN profiles ON events.profileId = profiles.id
        ORDER BY events.date, events.time, events.id
    """)
    fun observeAll(): Flow<List<EventWithProfile>>

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity): Int

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun delete(id: Long)
}
