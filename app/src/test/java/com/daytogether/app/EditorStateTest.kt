package com.daytogether.app

import androidx.lifecycle.SavedStateHandle
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.EventReminder
import com.daytogether.app.presentation.checklist.ChecklistDialog
import com.daytogether.app.presentation.checklist.ChecklistUiState
import com.daytogether.app.presentation.checklist.restoreChecklistState
import com.daytogether.app.presentation.checklist.saveChecklistState
import com.daytogether.app.presentation.event.EventEditor
import com.daytogether.app.presentation.event.EventFilters
import com.daytogether.app.presentation.event.EventUiState
import com.daytogether.app.presentation.event.restoreEventState
import com.daytogether.app.presentation.event.saveEventState
import com.daytogether.app.presentation.profile.ProfileDraft
import com.daytogether.app.presentation.profile.ProfileUiState
import com.daytogether.app.presentation.profile.restoreProfileState
import com.daytogether.app.presentation.profile.saveProfileState
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EditorStateTest {
    @Test
    fun eventDraftFiltersAndDeferredReminderRestoreTogether() {
        val handle = SavedStateHandle()
        val state = EventUiState(
            filters = EventFilters(setOf(7L, 9L), EventCategory.Health),
            selectedId = 12L,
            pendingReminderId = 18L,
            editor = EventEditor(
                12L,
                EventInput(
                    date = LocalDate.of(2026, 12, 4),
                    time = LocalTime.of(18, 30),
                    description = "Brouillon",
                    profileId = 7L,
                    category = EventCategory.Family,
                    reminder = EventReminder.OneHour
                )
            )
        )
        handle.saveEventState(EventUiState(), state)
        assertEquals(state, handle.recreated().restoreEventState())
    }

    @Test
    fun dismissedEditorAndResetFiltersStayCleared() {
        val handle = SavedStateHandle()
        val state = EventUiState(
            filters = EventFilters(setOf(4L), EventCategory.Studies),
            editor = EventEditor(null, EventInput(LocalDate.of(2026, 12, 4), LocalTime.NOON))
        )
        handle.saveEventState(EventUiState(), state)
        val restoredHandle = handle.recreated()
        restoredHandle.saveEventState(restoredHandle.restoreEventState(), EventUiState())
        assertEquals(EventUiState(), restoredHandle.recreated().restoreEventState())
    }

    @Test
    fun profileAndChecklistDraftsRestoreWithTheirAssociations() {
        val profileHandle = SavedStateHandle()
        val profile = ProfileUiState(draft = ProfileDraft(4L, "Brouillon", -123))
        profileHandle.saveProfileState(ProfileUiState(), profile)
        assertEquals(profile, profileHandle.recreated().restoreProfileState())

        val checklistHandle = SavedStateHandle()
        val list = ChecklistUiState(selectedId = 6L, dialog = ChecklistDialog.EditList(6L, "", null, 9L))
        checklistHandle.saveChecklistState(ChecklistUiState(), list)
        assertEquals(list, checklistHandle.recreated().restoreChecklistState())

        val item = list.copy(dialog = ChecklistDialog.EditItem(6L, null, "Tâche"))
        checklistHandle.saveChecklistState(list, item)
        assertEquals(item, checklistHandle.recreated().restoreChecklistState())
    }

    @Test
    fun invalidSavedEventDateDoesNotPreventRestoringFilters() {
        val handle = SavedStateHandle(
            mapOf(
                "eventDraft" to arrayListOf("", "invalid", "12:00", "", "", "", "Other", "-1"),
                "filterCategory" to "Work"
            )
        )
        val state = handle.restoreEventState()
        assertNull(state.editor)
        assertEquals(EventCategory.Work, state.filters.category)
    }

    private fun SavedStateHandle.recreated() = SavedStateHandle(keys().associateWith { get<Any?>(it) })
}
