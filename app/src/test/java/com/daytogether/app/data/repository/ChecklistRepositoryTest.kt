package com.daytogether.app.data.repository

import com.daytogether.app.data.local.ChecklistDao
import com.daytogether.app.data.local.ChecklistEntity
import com.daytogether.app.data.local.ChecklistItemDao
import com.daytogether.app.data.local.ChecklistItemEntity
import com.daytogether.app.data.local.ChecklistWithItems
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChecklistRepositoryTest {
    private val lists = MutableStateFlow<List<ChecklistEntity>>(emptyList())
    private val items = MutableStateFlow<List<ChecklistItemEntity>>(emptyList())
    private val repository = ChecklistRepository(TestChecklistDao(), TestItemDao())

    @Test
    fun createsRenamesReassignsAndDeletesChecklists() = runBlocking {
        repository.saveChecklist(null, "  Courses  ", 8)
        repository.saveChecklist(null, "Voyage", null)
        val original = repository.checklists.first().first()
        assertEquals("Courses", original.title)
        assertEquals(8L, original.profileId)
        assertEquals(2, repository.checklists.first().size)

        repository.saveChecklist(original.id, "Achats", null)
        assertEquals(original.copy(title = "Achats", profileId = null), repository.checklists.first().first())

        repository.deleteChecklist(original.id)
        assertEquals("Voyage", repository.checklists.first().single().title)
    }

    @Test
    fun editsTogglesAndDeletesTask() = runBlocking {
        repository.saveChecklist(null, "Courses", null)
        val id = repository.checklists.first().single().id
        repository.saveItem(id, null, "  Pain  ")
        val task = repository.checklists.first().single().items.single()
        assertEquals("Pain", task.text)
        assertFalse(task.completed)

        repository.toggleItem(task.id)
        repository.saveItem(id, task.id, "Pain complet")
        assertEquals(task.copy(text = "Pain complet", completed = true), repository.checklists.first().single().items.single())
        repository.toggleItem(task.id)
        assertFalse(repository.checklists.first().single().items.single().completed)

        repository.deleteItem(task.id)
        assertTrue(repository.checklists.first().single().items.isEmpty())
    }

    @Test
    fun calculatesProgressForEmptyPartialAndCompletedLists() = runBlocking {
        repository.saveChecklist(null, "Courses", null)
        val empty = repository.checklists.first().single()
        assertEquals(0f, empty.progress, 0f)
        assertEquals(0, empty.remainingCount)

        repository.saveItem(empty.id, null, "Pain")
        repository.saveItem(empty.id, null, "Fruits")
        val itemIds = repository.checklists.first().single().items.map { it.id }
        repository.toggleItem(itemIds[0])
        val partial = repository.checklists.first().single()
        assertEquals(1, partial.completedCount)
        assertEquals(1, partial.remainingCount)
        assertEquals(0.5f, partial.progress, 0f)

        repository.toggleItem(itemIds[1])
        val complete = repository.checklists.first().single()
        assertEquals(2, complete.completedCount)
        assertEquals(0, complete.remainingCount)
        assertEquals(1f, complete.progress, 0f)
    }

    @Test
    fun rejectsBlankTitlesAndTasks() = runBlocking {
        assertTrue(runCatching { repository.saveChecklist(null, "  ", null) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(lists.value.isEmpty())
        repository.saveChecklist(null, "Courses", null)
        val id = repository.checklists.first().single().id
        assertTrue(runCatching { repository.saveItem(id, null, "  ") }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(items.value.isEmpty())
    }

    @Test
    fun associatesAndDissociatesExistingChecklistWithoutChangingItsProgress() = runBlocking {
        repository.saveChecklist(null, "Courses", 8)
        repository.saveChecklist(null, "Famille", null)
        val id = repository.checklists.first().first().id
        repository.saveItem(id, null, "Pain")
        repository.saveItem(id, null, "Fruits")
        repository.toggleItem(repository.checklists.first().first().items.first().id)
        val original = repository.checklists.first().first()

        repository.saveChecklist(id, original.title, original.profileId, eventId = 12)
        val linked = repository.checklists.first()
        assertEquals(original.copy(eventId = 12), linked.first())
        assertEquals(0.5f, linked.first().progress, 0f)
        assertEquals(null, linked.last().eventId)

        repository.saveChecklist(id, original.title, original.profileId, eventId = null)
        assertEquals(original, repository.checklists.first().first())
    }

    @Test
    fun createsSeveralChecklistsForOneEvent() = runBlocking {
        repository.saveChecklist(null, "Sacs", null, eventId = 12)
        repository.saveChecklist(null, "Réservations", 8, eventId = 12)
        assertEquals(listOf(12L, 12L), repository.checklists.first().map { it.eventId })
    }

    private inner class TestChecklistDao : ChecklistDao {
        override fun observeAll() = lists.combine(items) { lists, items ->
            lists.map { checklist -> ChecklistWithItems(checklist, items.filter { it.checklistId == checklist.id }) }
        }

        override suspend fun insert(checklist: ChecklistEntity) {
            lists.update { it + checklist.copy(id = it.size + 1L) }
        }

        override suspend fun update(id: Long, title: String, profileId: Long?, eventId: Long?) {
            lists.update { list -> list.map { if (it.id == id) it.copy(title = title, profileId = profileId, eventId = eventId) else it } }
        }

        override suspend fun delete(id: Long) {
            lists.update { list -> list.filterNot { it.id == id } }
        }
    }

    private inner class TestItemDao : ChecklistItemDao {
        override suspend fun insert(item: ChecklistItemEntity) {
            items.update { it + item.copy(id = it.size + 1L) }
        }

        override suspend fun updateText(id: Long, text: String) {
            items.update { list -> list.map { if (it.id == id) it.copy(text = text) else it } }
        }

        override suspend fun toggle(id: Long) {
            items.update { list -> list.map { if (it.id == id) it.copy(completed = !it.completed) else it } }
        }

        override suspend fun delete(id: Long) {
            items.update { list -> list.filterNot { it.id == id } }
        }
    }
}
