package com.cherry.focusgate.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.core.data.ProfileDraft
import com.cherry.focusgate.core.data.ProfileRepository
import com.cherry.focusgate.core.data.ProfileSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class EditProfileState(
    val username: String = "",
    val avatar: String? = null,
    val role: String = "member",
    val draft: ProfileDraft = ProfileDraft("", "", ""),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val error: String? = null
)

class EditProfileViewModel(
    private val repository: ProfileRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val cached = repository.cachedProfile()
    private var persistedDraft = cached.toDraft()
    private val mutableState = MutableStateFlow(
        EditProfileState(
            username = cached?.username.orEmpty(),
            avatar = cached?.avatar,
            role = cached?.role ?: "member",
            draft = cached.toDraft(),
            loading = cached == null
        )
    )
    val state: StateFlow<EditProfileState> = mutableState.asStateFlow()

    fun updateDraft(value: ProfileDraft) {
        mutableState.value = mutableState.value.copy(
            draft = value,
            hasUnsavedChanges = value != persistedDraft,
            error = null
        )
    }

    suspend fun refresh() {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        val result = runCatching { io { repository.refresh() } }.getOrNull()
        val refreshedDraft = result?.profile?.toDraft()
        if (result?.ok == true && refreshedDraft != null) persistedDraft = refreshedDraft
        mutableState.value = mutableState.value.copy(
            username = result?.profile?.username ?: mutableState.value.username,
            avatar = result?.profile?.avatar ?: mutableState.value.avatar,
            role = result?.profile?.role ?: mutableState.value.role,
            draft = refreshedDraft ?: mutableState.value.draft,
            hasUnsavedChanges = if (refreshedDraft != null) false else mutableState.value.hasUnsavedChanges,
            loading = false,
            error = if (result?.ok == true) null else result?.error ?: "No se pudo cargar tu perfil."
        )
    }

    suspend fun save(): Boolean {
        mutableState.value = mutableState.value.copy(saving = true, error = null)
        val result = runCatching { io { repository.update(mutableState.value.draft) } }.getOrNull()
        val savedDraft = result?.profile?.toDraft()
        if (result?.ok == true) persistedDraft = savedDraft ?: mutableState.value.draft
        mutableState.value = mutableState.value.copy(
            draft = savedDraft ?: mutableState.value.draft,
            saving = false,
            hasUnsavedChanges = result?.ok != true && mutableState.value.hasUnsavedChanges,
            error = if (result?.ok == true) null else result?.error ?: "No se pudo guardar."
        )
        return result?.ok == true
    }

    private suspend fun <T> io(block: () -> T): T = withContext(ioDispatcher) { block() }

    companion object {
        fun factory(repository: ProfileRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(EditProfileViewModel::class.java))
                    return EditProfileViewModel(repository) as T
                }
            }
    }
}

private fun ProfileSnapshot?.toDraft(): ProfileDraft = ProfileDraft(
    preferredName = this?.preferredName ?: "",
    pronouns = this?.pronouns ?: "",
    note = this?.note ?: ""
)
