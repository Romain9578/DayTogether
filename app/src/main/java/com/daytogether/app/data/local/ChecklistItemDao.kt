package com.daytogether.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ChecklistItemDao {
    @Insert
    suspend fun insert(item: ChecklistItemEntity)

    @Query("UPDATE checklist_items SET text = :text WHERE id = :id")
    suspend fun updateText(id: Long, text: String)

    @Query("UPDATE checklist_items SET completed = NOT completed WHERE id = :id")
    suspend fun toggle(id: Long)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun delete(id: Long)
}
