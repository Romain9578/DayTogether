package com.daytogether.app.data.repository

import android.content.Context
import com.daytogether.app.data.local.AppDatabase
import com.daytogether.app.data.local.ChecklistDao
import com.daytogether.app.data.local.ChecklistEntity
import com.daytogether.app.data.local.ChecklistItemDao
import com.daytogether.app.data.local.ChecklistItemEntity
import com.daytogether.app.data.model.Checklist
import com.daytogether.app.data.model.ChecklistItem
import java.time.Instant
import kotlinx.coroutines.flow.map

class ChecklistRepository(
    private val checklistDao: ChecklistDao,
    private val itemDao: ChecklistItemDao
) {
    private constructor(database: AppDatabase) : this(database.checklistDao(), database.checklistItemDao())

    constructor(context: Context) : this(AppDatabase.getInstance(context))

    val checklists = checklistDao.observeAll().map { rows ->
        rows.map { (checklist, items) ->
            Checklist(
                checklist.id,
                checklist.title,
                checklist.profileId,
                Instant.ofEpochMilli(checklist.createdAt),
                items.sortedBy { it.id }.map { ChecklistItem(it.id, it.text, it.completed) },
                eventId = checklist.eventId
            )
        }
    }

    suspend fun saveChecklist(id: Long?, title: String, profileId: Long?, eventId: Long? = null) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty())
        if (id == null) {
            checklistDao.insert(ChecklistEntity(title = cleanTitle, profileId = profileId, createdAt = Instant.now().toEpochMilli(), eventId = eventId))
        } else {
            checklistDao.update(id, cleanTitle, profileId, eventId)
        }
    }

    suspend fun saveItem(checklistId: Long, itemId: Long?, text: String) {
        val cleanText = text.trim()
        require(cleanText.isNotEmpty())
        if (itemId == null) {
            itemDao.insert(ChecklistItemEntity(checklistId = checklistId, text = cleanText))
        } else {
            itemDao.updateText(itemId, cleanText)
        }
    }

    suspend fun toggleItem(id: Long) = itemDao.toggle(id)
    suspend fun deleteItem(id: Long) = itemDao.delete(id)
    suspend fun deleteChecklist(id: Long) = checklistDao.delete(id)
}
