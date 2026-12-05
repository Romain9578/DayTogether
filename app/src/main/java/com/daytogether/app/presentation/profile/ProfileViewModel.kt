package com.daytogether.app.presentation.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.daytogether.app.data.model.Profile
import com.daytogether.app.data.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class ProfileDraft(val id: Long?, val name: String, val color: Int) {
    val isValid: Boolean
        get() = name.isNotBlank() && name.length <= Profile.MAX_NAME_LENGTH
}

internal fun SavedStateHandle.restoreProfileState() = ProfileUiState(
    draft = get<ArrayList<String>>("profileDraft")?.takeIf { it.size == 3 }?.let { fields ->
        fields[2].toIntOrNull()?.let { color -> ProfileDraft(fields[0].toLongOrNull(), fields[1], color) }
    }
)

internal fun SavedStateHandle.saveProfileState(previous: ProfileUiState, next: ProfileUiState) {
    if (previous.draft != next.draft) {
        this["profileDraft"] = next.draft?.let {
            arrayListOf(it.id?.toString().orEmpty(), it.name, it.color.toString())
        }
    }
}

data class ProfileUiState(
    val profiles: List<Profile> = emptyList(),
    val linkedProfileIds: Set<Long> = emptySet(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val draft: ProfileDraft? = null,
    val pendingDeletion: Profile? = null,
    val busy: Boolean = false,
    val deletionBlocked: Boolean = false,
    val actionFailed: Boolean = false
)

class ProfileViewModel(
    application: Application,
    private val savedState: SavedStateHandle
) : AndroidViewModel(application) {
    private val repository = ProfileRepository(application)
    private val mutableUiState = MutableStateFlow(savedState.restoreProfileState())
    val uiState: StateFlow<ProfileUiState> = mutableUiState.asStateFlow()

    private fun updateState(transform: (ProfileUiState) -> ProfileUiState) {
        val previous = mutableUiState.value
        val next = transform(previous)
        savedState.saveProfileState(previous, next)
        mutableUiState.value = next
    }

    init {
        viewModelScope.launch {
            repository.profiles.combine(repository.linkedProfileIds) { profiles, linkedIds ->
                profiles to linkedIds
            }
                .catch { updateState { it.copy(loading = false, loadFailed = true) } }
                .collect { (profiles, linkedIds) ->
                    updateState { state ->
                        state.copy(
                            profiles = profiles,
                            linkedProfileIds = linkedIds,
                            loading = false,
                            deletionBlocked = state.deletionBlocked || state.pendingDeletion?.id in linkedIds
                        )
                    }
                }
        }
    }

    fun openEditor(profile: Profile?, defaultColor: Int) {
        if (uiState.value.busy) return
        val draft = ProfileDraft(profile?.id, profile?.name.orEmpty(), profile?.color ?: defaultColor)
        updateState { it.copy(draft = draft, actionFailed = false) }
    }

    fun changeName(name: String) {
        if (name.length <= Profile.MAX_NAME_LENGTH) {
            updateState { it.copy(draft = it.draft?.copy(name = name), actionFailed = false) }
        }
    }

    fun changeColor(color: Int) {
        updateState { it.copy(draft = it.draft?.copy(color = color), actionFailed = false) }
    }

    fun requestDeletion(profile: Profile) {
        if (uiState.value.busy) return
        updateState {
            it.copy(
                pendingDeletion = profile,
                deletionBlocked = profile.id in it.linkedProfileIds,
                actionFailed = false
            )
        }
    }

    fun dismissDialog() {
        if (uiState.value.busy) return
        updateState { it.copy(draft = null, pendingDeletion = null, deletionBlocked = false, actionFailed = false) }
    }

    fun save() {
        val draft = uiState.value.draft ?: return
        if (!draft.isValid) return
        runAction {
            repository.save(draft.id, draft.name, draft.color)
            true
        }
    }

    fun confirmDeletion() {
        val state = uiState.value
        if (state.deletionBlocked) return
        val profile = state.pendingDeletion ?: return
        runAction { repository.delete(profile.id) }
    }

    private fun runAction(action: suspend () -> Boolean) {
        if (uiState.value.busy) return
        updateState { it.copy(busy = true, actionFailed = false) }
        viewModelScope.launch {
            try {
                if (action()) {
                    updateState { it.copy(busy = false, draft = null, pendingDeletion = null) }
                } else {
                    updateState { it.copy(busy = false, deletionBlocked = true) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                updateState { it.copy(busy = false, actionFailed = true) }
            }
        }
    }
}
