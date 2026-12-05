package com.daytogether.app.presentation.event

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.daytogether.app.data.model.Event
import com.daytogether.app.data.model.EventCategory
import com.daytogether.app.data.model.EventInput
import com.daytogether.app.data.model.EventReminder
import com.daytogether.app.data.model.Profile
import com.daytogether.app.data.repository.EventRepository
import com.daytogether.app.data.repository.ProfileRepository
import com.daytogether.app.reminder.ReminderScheduleResult
import com.daytogether.app.reminder.ReminderScheduler
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class EventEditor(val id: Long?, val input: EventInput)

internal fun SavedStateHandle.restoreEventState(): EventUiState = EventUiState(
    filters = EventFilters(
        profileIds = get<LongArray>("filterProfiles")?.toSet().orEmpty(),
        category = get<String>("filterCategory").toEventCategory()
    ),
    selectedId = get<Long>("selectedEvent"),
    pendingReminderId = get<Long>("pendingReminder"),
    editor = get<ArrayList<String>>("eventDraft")?.toEventEditor()
)

internal fun SavedStateHandle.saveEventState(previous: EventUiState, next: EventUiState) {
    if (previous.filters != next.filters) {
        this["filterProfiles"] = next.filters.profileIds.toLongArray()
        this["filterCategory"] = next.filters.category?.name
    }
    if (previous.selectedId != next.selectedId) this["selectedEvent"] = next.selectedId
    if (previous.pendingReminderId != next.pendingReminderId) this["pendingReminder"] = next.pendingReminderId
    if (previous.editor != next.editor) {
        this["eventDraft"] = next.editor?.let { (id, input) ->
            arrayListOf(
                id?.toString().orEmpty(), input.date.toString(), input.time.toString(),
                input.title, input.description, input.profileId?.toString().orEmpty(),
                input.category.name, input.reminder.minutesBefore.toString()
            )
        }
    }
}

private fun String?.toEventCategory(): EventCategory? =
    EventCategory.entries.firstOrNull { it.name == this }

private fun List<String>.toEventEditor(): EventEditor? {
    if (size != 8) return null
    return try {
        EventEditor(
            id = this[0].toLongOrNull(),
            input = EventInput(
                date = LocalDate.parse(this[1]),
                time = LocalTime.parse(this[2]),
                title = this[3],
                description = this[4],
                profileId = this[5].toLongOrNull(),
                category = this[6].toEventCategory() ?: EventCategory.Other,
                reminder = EventReminder.fromMinutes(this[7].toIntOrNull() ?: -1)
            )
        )
    } catch (_: DateTimeException) {
        null
    }
}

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

class EventViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val app = application
    private val repository = EventRepository(application)
    private val profileRepository = ProfileRepository(application)
    private val mutableUiState = MutableStateFlow(savedState.restoreEventState())
    val uiState: StateFlow<EventUiState> = mutableUiState.asStateFlow()

    private fun updateState(transform: (EventUiState) -> EventUiState) {
        val previous = mutableUiState.value
        val next = transform(previous)
        savedState.saveEventState(previous, next)
        mutableUiState.value = next
    }

    init {
        viewModelScope.launch {
            repository.events.combine(profileRepository.profiles) { events, profiles -> events to profiles }
                .catch { updateState { it.copy(loading = false, loadFailed = true).openPendingReminder() } }
                .collect { (events, profiles) ->
                    val availableIds = profiles.map { it.id }.toSet()
                    updateState { state ->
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
        updateState { state ->
            if (state.profiles.any { it.id == id }) state.copy(filters = state.filters.toggleProfile(id))
            else state
        }
    }

    fun showAllProfiles() {
        updateState { it.copy(filters = it.filters.copy(profileIds = emptySet())) }
    }

    fun filterByCategory(category: EventCategory?) {
        updateState { it.copy(filters = it.filters.copy(category = category)) }
    }

    fun resetFilters() {
        updateState { it.resetFilters() }
    }

    fun create(date: LocalDate) {
        updateState { state ->
            val profile = state.profiles.firstOrNull()
            if (profile == null) state.copy(needsProfile = true)
            else state.copy(
                editor = EventEditor(null, EventInput(date, LocalTime.now().withSecond(0).withNano(0), profileId = profile.id))
            )
        }
    }

    fun showDetails(event: Event) {
        updateState { it.copy(selectedId = event.id) }
    }

    fun openReminderEvent(id: Long) {
        updateState { it.requestReminder(id) }
    }

    fun edit(event: Event) {
        updateState { it.copy(editor = EventEditor(event.id, event.input), actionFailed = false) }
    }

    fun changeInput(input: EventInput) {
        updateState { it.copy(editor = it.editor?.copy(input = input), actionFailed = false) }
    }

    fun requestDeletion() {
        updateState { it.copy(confirmingDelete = true, actionFailed = false) }
    }

    fun dismiss() {
        updateState {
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
        updateState {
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
        updateState { it.copy(busy = true, actionFailed = false) }
        viewModelScope.launch {
            try {
                val failedReminderId = action()
                updateState {
                    it.copy(
                        busy = false, editor = null, selectedId = null,
                        confirmingDelete = false, reminderFailureId = failedReminderId
                    ).openPendingReminder()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { it.copy(busy = false, actionFailed = true) }
            }
        }
    }
}
