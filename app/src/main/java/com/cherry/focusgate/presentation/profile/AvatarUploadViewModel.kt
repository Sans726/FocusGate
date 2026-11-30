package com.cherry.focusgate.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.core.data.ProfileRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class AvatarUploadState(
    val uploading: Boolean = false,
    val error: String? = null
)

class AvatarUploadViewModel(
    private val repository: ProfileRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val mutableState = MutableStateFlow(AvatarUploadState())
    val state: StateFlow<AvatarUploadState> = mutableState.asStateFlow()

    suspend fun upload(bytes: ByteArray): Boolean {
        mutableState.value = AvatarUploadState(uploading = true)
        val result = runCatching {
            withContext(ioDispatcher) { repository.uploadAvatar(bytes) }
        }.getOrNull()
        mutableState.value = AvatarUploadState(
            uploading = false,
            error = if (result?.ok == true) null else result?.error ?: "No se pudo subir el avatar."
        )
        return result?.ok == true
    }

    companion object {
        fun factory(repository: ProfileRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(AvatarUploadViewModel::class.java))
                    return AvatarUploadViewModel(repository) as T
                }
            }
    }
}
