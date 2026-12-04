package com.daytogether.app.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class ChecklistWithItems(
    @Embedded val checklist: ChecklistEntity,
    @Relation(parentColumn = "id", entityColumn = "checklistId")
    val items: List<ChecklistItemEntity>
)

@Dao
interface ChecklistDao {
    @Transaction
    @Query("SELECT * FROM checklists ORDER BY id")
    fun observeAll(): Flow<List<ChecklistWithItems>>

    @Insert
    suspend fun insert(checklist: ChecklistEntity)

    @Query("UPDATE checklists SET title = :title, profileId = :profileId, eventId = :eventId WHERE id = :id")
    suspend fun update(id: Long, title: String, profileId: Long?, eventId: Long?)

    @Query("DELETE FROM checklists WHERE id = :id")
    suspend fun delete(id: Long)
}
