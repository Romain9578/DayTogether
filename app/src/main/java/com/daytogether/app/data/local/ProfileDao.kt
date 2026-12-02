package com.daytogether.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT DISTINCT profileId FROM events")
    fun observeProfileIdsWithEvents(): Flow<List<Long>>

    @Insert
    suspend fun insert(profile: ProfileEntity)

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("""
        DELETE FROM profiles WHERE id = :id
        AND NOT EXISTS (SELECT 1 FROM events WHERE profileId = :id)
    """)
    suspend fun delete(id: Long): Int
}
