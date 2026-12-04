package com.daytogether.app.presentation.event

import com.daytogether.app.data.model.Event
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.Profile
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.*
import org.junit.Test

class EventReminderNavigationTest {
    private val input = EventInput(LocalDate.of(2026, 12, 4), LocalTime.NOON, title = "Rendez-vous", profileId = 1)
    private val event = Event(7L, input, Profile(1L, "Camille", 42))
    private val ready = EventUiState(events = listOf(event), loading = false)

    @Test
    fun notificationWaitsForEventsToLoad() {
        val loading = EventUiState().requestReminder(event.id)
        assertNull(loading.selectedId)
        assertEquals(event.id, loading.pendingReminderId)

        val opened = loading.copy(events = listOf(event), loading = false).openPendingReminder()
        assertEquals(event.id, opened.selectedId)
        assertNull(opened.pendingReminderId)
    }

    @Test
    fun keepsDraftAndOpensEventAfterEditorCloses() {
        val draft = EventEditor(null, input.copy(title = "Brouillon"))
        val waiting = ready.copy(editor = draft).requestReminder(event.id)

        assertEquals(draft, waiting.editor)
        assertNull(waiting.selectedId)
        assertEquals(event.id, waiting.pendingReminderId)
        val opened = waiting.copy(editor = null).openPendingReminder()
        assertEquals(event.id, opened.selectedId)
        assertNull(opened.pendingReminderId)
    }

    @Test
    fun missingEventLeavesDraftAndSelectionIntact() {
        val current = ready.copy(selectedId = event.id, editor = EventEditor(event.id, input))
        assertEquals(current, current.requestReminder(99))
    }

    @Test
    fun eventDeletedWhileWaitingDoesNotOpen() {
        val waiting = ready.copy(editor = EventEditor(null, input)).requestReminder(event.id)
        val afterDeletion = waiting.copy(events = emptyList()).openPendingReminder()

        assertNull(afterDeletion.pendingReminderId)
        assertNull(afterDeletion.selectedId)
        assertEquals(waiting.editor, afterDeletion.editor)
    }
}
