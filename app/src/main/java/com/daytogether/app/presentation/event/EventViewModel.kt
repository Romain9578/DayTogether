package com.daytogether.app.presentation.event

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daytogether.app.data.model.Event
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.Profile
import com.daytogether.app.data.repository.EventRepository
import com.daytogether.app.data.repository.ProfileRepository
import com.daytogether.app.reminder.ReminderScheduleResult
import com.daytogether.app.reminder.ReminderScheduler
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EventEditor(val id: Long?, val input: EventInput)

data class EventUiState(
    val events: List<Event> = emptyList(),
    val profiles: List<Profile> = emptyList(),
    val filters: EventFilters = EventFilters(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val needsProfile: Boolean = false,
    val selectedId: Long? = null,
    val pendingReminderId: Long? = null,
    val reminderFailureId: Long? = null,
    val editor: EventEditor? = null,
    val confirmingDelete: Boolean = false,
    val busy: Boolean = false,
    val actionFailed: Boolean = false
) {
    val filteredEvents: List<Event>
        get() = filters.applyTo(events)

    fun resetFilters(): EventUiState = copy(filters = EventFilters())

    internal fun requestReminder(id: Long): EventUiState =
        copy(pendingReminderId = id).openPendingReminder()

    internal fun openPendingReminder(): EventUiState {
        val id = pendingReminderId ?: return this
        if (loading) return this
        if (events.none { it.id == id }) return copy(pendingReminderId = null)
        if (busy || editor != null || confirmingDelete || needsProfile || reminderFailureId != null) return this
        return copy(selectedId = id, pendingReminderId = null, actionFailed = false)
    }
}

class EventViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val repository = EventRepository(application)
    private val profileRepository = ProfileRepository(application)
    private val mutableUiState = MutableStateFlow(EventUiState())
    val uiState: StateFlow<EventUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.events.combine(profileRepository.profiles) { events, profiles -> events to profiles }
                .catch { mutableUiState.update { it.copy(loading = false, loadFailed = true).openPendingReminder() } }
                .collect { (events, profiles) ->
                    val availableIds = profiles.map { it.id }.toSet()
                    mutableUiState.update { state ->
                        state.copy(
                            events = events,
                            profiles = profiles,
                            loading = false,
                            filters = state.filters.copy(profileIds = state.filters.profileIds.intersect(availableIds))
                        ).openPendingReminder()
                    }
                }
        }
    }

    fun toggleFilterProfile(id: Long) {
        mutableUiState.update { state ->
            if (state.profiles.any { it.id == id }) state.copy(filters = state.filters.toggleProfile(id))
            else state
        }
    }

    fun showAllProfiles() {
        mutableUiState.update { it.copy(filters = it.filters.copy(profileIds = emptySet())) }
    }

    fun filterByCategory(category: EventCategory?) {
        mutableUiState.update { it.copy(filters = it.filters.copy(category = category)) }
    }

    fun resetFilters() {
        mutableUiState.update { it.resetFilters() }
    }

    fun create(date: LocalDate) {
        mutableUiState.update { state ->
            val profile = state.profiles.firstOrNull()
            if (profile == null) state.copy(needsProfile = true)
            else state.copy(
                editor = EventEditor(null, EventInput(date, LocalTime.now().withSecond(0).withNano(0), profileId = profile.id))
            )
        }
    }

    fun showDetails(event: Event) {
        mutableUiState.update { it.copy(selectedId = event.id) }
    }

    fun openReminderEvent(id: Long) {
        mutableUiState.update { it.requestReminder(id) }
    }

    fun edit(event: Event) {
        mutableUiState.update { it.copy(editor = EventEditor(event.id, event.input), actionFailed = false) }
    }

    fun changeInput(input: EventInput) {
        mutableUiState.update { it.copy(editor = it.editor?.copy(input = input), actionFailed = false) }
    }

    fun requestDeletion() {
        mutableUiState.update { it.copy(confirmingDelete = true, actionFailed = false) }
    }

    fun dismiss() {
        mutableUiState.update {
            when {
                it.busy -> it
                it.editor != null -> it.copy(editor = null, actionFailed = false)
                it.confirmingDelete -> it.copy(confirmingDelete = false, actionFailed = false)
                else -> it.copy(selectedId = null, needsProfile = false, actionFailed = false)
            }.openPendingReminder()
        }
    }

    fun save() {
        val state = uiState.value
        val editor = state.editor ?: return
        if (!editor.input.isValid || state.profiles.none { it.id == editor.input.profileId }) return
        runAction {
            val id = repository.save(editor.id, editor.input)
            id.takeIf { ReminderScheduler.synchronizeEvent(app, id) == ReminderScheduleResult.Failed }
        }
    }

    fun retryReminder() {
        val id = uiState.value.reminderFailureId ?: return
        runAction {
            id.takeIf { ReminderScheduler.synchronizeEvent(app, id) == ReminderScheduleResult.Failed }
        }
    }

    fun dismissReminderWarning() {
        mutableUiState.update {
            if (it.busy) it else it.copy(reminderFailureId = null).openPendingReminder()
        }
    }

    fun confirmDeletion() {
        val id = uiState.value.selectedId ?: return
        runAction {
            repository.delete(id)
            ReminderScheduler.synchronizeEvent(app, id)
            null
        }
    }

    private fun runAction(action: suspend () -> Long?) {
        if (uiState.value.busy) return
        mutableUiState.update { it.copy(busy = true, actionFailed = false) }
        viewModelScope.launch {
            try {
                val failedReminderId = action()
                mutableUiState.update {
                    it.copy(
                        busy = false, editor = null, selectedId = null,
                        confirmingDelete = false, reminderFailureId = failedReminderId
                    ).openPendingReminder()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUiState.update { it.copy(busy = false, actionFailed = true) }
            }
        }
    }
}
