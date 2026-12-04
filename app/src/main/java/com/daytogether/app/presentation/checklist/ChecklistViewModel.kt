package com.daytogether.app.presentation.checklist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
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
import kotlinx.coroutines.flow.update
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

class ChecklistViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ChecklistRepository(application)
    private val profiles = ProfileRepository(application).profiles
    private val mutableUiState = MutableStateFlow(ChecklistUiState())
    val uiState: StateFlow<ChecklistUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.checklists.combine(profiles) { lists, profiles -> lists to profiles }
                .catch { mutableUiState.update { it.copy(loading = false, loadFailed = true) } }
                .collect { (lists, profiles) ->
                    mutableUiState.update { it.copy(lists = lists, profiles = profiles, loading = false) }
                }
        }
    }

    fun select(id: Long?) {
        if (!uiState.value.busy) mutableUiState.update { it.copy(selectedId = id, actionFailed = false) }
    }

    fun showDialog(dialog: ChecklistDialog?) {
        if (!uiState.value.busy) mutableUiState.update { it.copy(dialog = dialog, actionFailed = false) }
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
                mutableUiState.update { it.copy(selectedId = it.selectedId.takeUnless { id -> id == dialog.id }) }
            }
            null -> Unit
        }
    }

    fun toggleItem(item: ChecklistItem) = runAction { repository.toggleItem(item.id) }
    fun deleteItem(item: ChecklistItem) = runAction { repository.deleteItem(item.id) }

    private fun runAction(action: suspend () -> Unit) {
        if (uiState.value.busy) return
        mutableUiState.update { it.copy(busy = true, actionFailed = false) }
        viewModelScope.launch {
            try {
                action()
                mutableUiState.update { it.copy(busy = false, dialog = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUiState.update { it.copy(busy = false, actionFailed = true) }
            }
        }
    }
}
