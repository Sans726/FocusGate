package com.cherry.focusgate.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.core.data.AuthRepository
import com.cherry.focusgate.core.data.AuthResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class LoginFormState(
    val username: String = "",
    val password: String = "",
    val twoFactorCode: String = ""
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val mutableFormState = MutableStateFlow(LoginFormState())
    val formState: StateFlow<LoginFormState> = mutableFormState.asStateFlow()

    fun updateUsername(value: String) {
        mutableFormState.value = mutableFormState.value.copy(
            username = value,
            twoFactorCode = ""
        )
    }

    fun updatePassword(value: String) {
        mutableFormState.value = mutableFormState.value.copy(
            password = value,
            twoFactorCode = ""
        )
    }

    fun updateTwoFactorCode(value: String) {
        mutableFormState.value = mutableFormState.value.copy(
            twoFactorCode = normalizeTwoFactorCode(value)
        )
    }

    fun clearTwoFactorCode() {
        mutableFormState.value = mutableFormState.value.copy(twoFactorCode = "")
    }

    fun clearCredentials() {
        mutableFormState.value = LoginFormState()
    }

    suspend fun authenticate(twoFactorOverride: String? = null): AuthResult {
        val form = mutableFormState.value
        val cleanCode = normalizeTwoFactorCode(twoFactorOverride ?: form.twoFactorCode)

        return withContext(ioDispatcher) {
            authRepository.login(
                username = form.username.trim(),
                password = form.password,
                totpCode = cleanCode
            )
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(LoginViewModel::class.java))
                    return LoginViewModel(authRepository) as T
                }
            }
        }

        internal fun normalizeTwoFactorCode(value: String): String {
            return value.filter(Char::isDigit).take(6)
        }
    }
}
