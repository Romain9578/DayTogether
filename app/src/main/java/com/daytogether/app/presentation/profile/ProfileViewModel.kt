package com.daytogether.app.presentation.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daytogether.app.data.model.Profile
import com.daytogether.app.data.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileDraft(val id: Long?, val name: String, val color: Int) {
    val isValid: Boolean
        get() = name.isNotBlank() && name.length <= Profile.MAX_NAME_LENGTH
}

data class ProfileUiState(
    val profiles: List<Profile> = emptyList(),
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val draft: ProfileDraft? = null,
    val pendingDeletion: Profile? = null,
    val busy: Boolean = false,
    val actionFailed: Boolean = false
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ProfileRepository(application)
    private val mutableUiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.profiles
                .catch { mutableUiState.update { it.copy(loading = false, loadFailed = true) } }
                .collect { profiles ->
                    mutableUiState.update { it.copy(profiles = profiles, loading = false) }
                }
        }
    }

    fun openEditor(profile: Profile?, defaultColor: Int) {
        if (uiState.value.busy) return
        val draft = ProfileDraft(profile?.id, profile?.name.orEmpty(), profile?.color ?: defaultColor)
        mutableUiState.update { it.copy(draft = draft, actionFailed = false) }
    }

    fun changeName(name: String) {
        if (name.length <= Profile.MAX_NAME_LENGTH) {
            mutableUiState.update { it.copy(draft = it.draft?.copy(name = name), actionFailed = false) }
        }
    }

    fun changeColor(color: Int) {
        mutableUiState.update { it.copy(draft = it.draft?.copy(color = color), actionFailed = false) }
    }

    fun requestDeletion(profile: Profile) {
        if (uiState.value.busy) return
        mutableUiState.update { it.copy(pendingDeletion = profile, actionFailed = false) }
    }

    fun dismissDialog() {
        if (uiState.value.busy) return
        mutableUiState.update { it.copy(draft = null, pendingDeletion = null, actionFailed = false) }
    }

    fun save() {
        val draft = uiState.value.draft ?: return
        if (!draft.isValid) return
        runAction { repository.save(draft.id, draft.name, draft.color) }
    }

    fun confirmDeletion() {
        val profile = uiState.value.pendingDeletion ?: return
        runAction { repository.delete(profile.id) }
    }

    private fun runAction(action: suspend () -> Unit) {
        if (uiState.value.busy) return
        mutableUiState.update { it.copy(busy = true, actionFailed = false) }
        viewModelScope.launch {
            try {
                action()
                mutableUiState.update { it.copy(busy = false, draft = null, pendingDeletion = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUiState.update { it.copy(busy = false, actionFailed = true) }
            }
        }
    }
}
