package com.cherry.focusgate.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.core.data.ProfileRepository
import com.cherry.focusgate.core.data.ProfileSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class ProfileScreenState(
    val profile: ProfileSnapshot? = null,
    val loading: Boolean = false,
    val avatarBusy: Boolean = false,
    val error: String? = null
)

class ProfileViewModel(
    private val repository: ProfileRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val initialProfile = repository.cachedProfile()
    private val mutableState = MutableStateFlow(
        ProfileScreenState(
            profile = initialProfile,
            loading = initialProfile == null
        )
    )
    val state: StateFlow<ProfileScreenState> = mutableState.asStateFlow()

    suspend fun refresh() {
        mutableState.value = mutableState.value.copy(loading = true, error = null)
        val result = runCatching { io { repository.refresh() } }.getOrNull()
        mutableState.value = mutableState.value.copy(
            profile = result?.profile ?: mutableState.value.profile,
            loading = false,
            error = if (result?.ok == true) null else result?.error ?: "No se pudo cargar tu perfil."
        )
    }

    suspend fun selectAvatar(url: String): Boolean {
        mutableState.value = mutableState.value.copy(avatarBusy = true, error = null)
        val result = runCatching { io { repository.selectAvatar(url) } }.getOrNull()
        mutableState.value = mutableState.value.copy(
            profile = result?.profile ?: mutableState.value.profile,
            avatarBusy = false,
            error = if (result?.ok == true) null else result?.error ?: "No se pudo cambiar el avatar."
        )
        return result?.ok == true
    }

    private suspend fun <T> io(block: () -> T): T = withContext(ioDispatcher) { block() }

    companion object {
        fun factory(repository: ProfileRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(ProfileViewModel::class.java))
                    return ProfileViewModel(repository) as T
                }
            }
    }
}
