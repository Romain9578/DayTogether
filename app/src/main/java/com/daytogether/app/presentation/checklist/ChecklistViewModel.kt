package com.daytogether.app.presentation.checklist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.daytogether.app.data.model.Checklist
import com.daytogether.app.data.model.ChecklistItem
import com.daytogether.app.data.model.Profile
import com.daytogether.app.data.repository.ChecklistRepository
import com.daytogether.app.data.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

sealed interface ChecklistDialog {
    data class EditList(
        val id: Long?,
        val title: String,
        val profileId: Long?,
        val eventId: Long? = null
    ) : ChecklistDialog
    data class EditItem(val checklistId: Long, val id: Long?, val text: String) : ChecklistDialog
    data class DeleteList(val id: Long, val title: String) : ChecklistDialog
}

internal fun SavedStateHandle.restoreChecklistState() = ChecklistUiState(
    selectedId = get<Long>("selectedChecklist"),
    dialog = get<ArrayList<String>>("checklistDraft")?.let { fields ->
        when {
            fields.size == 5 && fields[0] == "list" -> ChecklistDialog.EditList(
                fields[1].toLongOrNull(), fields[2], fields[3].toLongOrNull(), fields[4].toLongOrNull()
            )
            fields.size == 4 && fields[0] == "item" -> fields[1].toLongOrNull()?.let { checklistId ->
                ChecklistDialog.EditItem(checklistId, fields[2].toLongOrNull(), fields[3])
            }
            else -> null
        }
    }
)

internal fun SavedStateHandle.saveChecklistState(previous: ChecklistUiState, next: ChecklistUiState) {
    if (previous.selectedId != next.selectedId) this["selectedChecklist"] = next.selectedId
    if (previous.dialog != next.dialog) {
        this["checklistDraft"] = when (val dialog = next.dialog) {
            is ChecklistDialog.EditList -> arrayListOf(
                "list", dialog.id?.toString().orEmpty(), dialog.title,
                dialog.profileId?.toString().orEmpty(), dialog.eventId?.toString().orEmpty()
            )
            is ChecklistDialog.EditItem -> arrayListOf(
                "item", dialog.checklistId.toString(), dialog.id?.toString().orEmpty(), dialog.text
            )
            else -> null
        }
    }
}

data class ChecklistUiState(
    val lists: List<Checklist> = emptyList(),
    val profiles: List<Profile> = emptyList(),
    val selectedId: Long? = null,
    val dialog: ChecklistDialog? = null,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val busy: Boolean = false,
    val actionFailed: Boolean = false
) {
    val selected: Checklist? get() = lists.firstOrNull { it.id == selectedId }
}

class ChecklistViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = ChecklistRepository(application)
    private val profiles = ProfileRepository(application).profiles
    private val mutableUiState = MutableStateFlow(savedState.restoreChecklistState())
    val uiState: StateFlow<ChecklistUiState> = mutableUiState.asStateFlow()

    private fun updateState(transform: (ChecklistUiState) -> ChecklistUiState) {
        val previous = mutableUiState.value
        val next = transform(previous)
        savedState.saveChecklistState(previous, next)
        mutableUiState.value = next
    }

    init {
        viewModelScope.launch {
            repository.checklists.combine(profiles) { lists, profiles -> lists to profiles }
                .catch { updateState { it.copy(loading = false, loadFailed = true) } }
                .collect { (lists, profiles) ->
                    updateState { it.copy(lists = lists, profiles = profiles, loading = false) }
                }
        }
    }

    fun select(id: Long?) {
        if (!uiState.value.busy) updateState { it.copy(selectedId = id, actionFailed = false) }
    }

    fun showDialog(dialog: ChecklistDialog?) {
        if (!uiState.value.busy) updateState { it.copy(dialog = dialog, actionFailed = false) }
    }

    fun confirmDialog() {
        val state = uiState.value
        when (val dialog = state.dialog) {
            is ChecklistDialog.EditList -> {
                if (dialog.title.isBlank()) return
                if (dialog.profileId != null && state.profiles.none { it.id == dialog.profileId }) return
                runAction { repository.saveChecklist(dialog.id, dialog.title, dialog.profileId, dialog.eventId) }
            }
            is ChecklistDialog.EditItem -> {
                if (dialog.text.isBlank()) return
                runAction { repository.saveItem(dialog.checklistId, dialog.id, dialog.text) }
            }
            is ChecklistDialog.DeleteList -> runAction {
                repository.deleteChecklist(dialog.id)
                updateState { it.copy(selectedId = it.selectedId.takeUnless { id -> id == dialog.id }) }
            }
            null -> Unit
        }
    }

    fun toggleItem(item: ChecklistItem) = runAction { repository.toggleItem(item.id) }
    fun deleteItem(item: ChecklistItem) = runAction { repository.deleteItem(item.id) }

    private fun runAction(action: suspend () -> Unit) {
        if (uiState.value.busy) return
        updateState { it.copy(busy = true, actionFailed = false) }
        viewModelScope.launch {
            try {
                action()
                updateState { it.copy(busy = false, dialog = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { it.copy(busy = false, actionFailed = true) }
            }
        }
    }
}
