package com.cherry.focusgate.presentation.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.core.data.AccountIdentity
import com.cherry.focusgate.core.data.AccountIdentityResult
import com.cherry.focusgate.core.data.AccountSecurityRepository
import com.cherry.focusgate.core.data.AccountSession
import com.cherry.focusgate.core.data.AccountSessionsResult
import com.cherry.focusgate.core.data.EmailVerificationStart
import com.cherry.focusgate.core.data.SecurityActionResult
import com.cherry.focusgate.core.data.TwoFactorSetup
import com.cherry.focusgate.core.data.TwoFactorStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class AccountSecurityState(
    val sessions: List<AccountSession> = emptyList(),
    val sessionsError: String? = null,
    val loadingSessions: Boolean = false,
    val identity: AccountIdentity? = null,
    val loadingAccount: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    val twoFactorPending: Boolean = false,
    val loadingTwoFactor: Boolean = false
)

class AccountSecurityViewModel(
    private val repository: AccountSecurityRepository,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {
    private val mutableState = MutableStateFlow(AccountSecurityState())
    val state: StateFlow<AccountSecurityState> = mutableState.asStateFlow()

    suspend fun refreshSessions() {
        mutableState.value = mutableState.value.copy(loadingSessions = true, sessionsError = null)
        val result = runCatching { io { repository.fetchSessions() } }
            .getOrElse { AccountSessionsResult(false, error = "No se pudieron cargar las sesiones.") }
        mutableState.value = mutableState.value.copy(
            sessions = if (result.ok) result.sessions else mutableState.value.sessions,
            sessionsError = if (result.ok) null else result.error,
            loadingSessions = false
        )
    }

    suspend fun refreshAccount() {
        mutableState.value = mutableState.value.copy(loadingAccount = true)
        val result = runCatching { io { repository.fetchAccount() } }
            .getOrElse { AccountIdentityResult(false, error = "No se pudo cargar la cuenta.") }
        mutableState.value = mutableState.value.copy(
            identity = if (result.ok) result.identity else mutableState.value.identity,
            loadingAccount = false
        )
    }

    suspend fun refreshTwoFactorStatus() {
        mutableState.value = mutableState.value.copy(loadingTwoFactor = true)
        val result = runCatching { io { repository.fetchTwoFactorStatus() } }
            .getOrElse { TwoFactorStatus(false, error = "No se pudo cargar 2FA.") }
        mutableState.value = mutableState.value.copy(
            twoFactorEnabled = if (result.ok) result.enabled else mutableState.value.twoFactorEnabled,
            twoFactorPending = if (result.ok) result.pending else mutableState.value.twoFactorPending,
            loadingTwoFactor = false
        )
    }

    suspend fun beginTwoFactorSetup(password: String): TwoFactorSetup =
        safe(TwoFactorSetup(false, error = "No se pudo iniciar 2FA.")) {
            repository.beginTwoFactorSetup(password)
        }

    suspend fun confirmTwoFactorSetup(code: String): SecurityActionResult =
        safeAction("No se pudo confirmar 2FA.") { repository.confirmTwoFactorSetup(code) }

    suspend fun disableTwoFactor(password: String, code: String): SecurityActionResult =
        safeAction("No se pudo desactivar 2FA.") { repository.disableTwoFactor(password, code) }

    suspend fun logoutCurrentDevice(): SecurityActionResult =
        safeAction("No se pudo cerrar sesión.") { repository.logoutCurrentDevice() }

    suspend fun revokeSession(id: String): SecurityActionResult =
        safeAction("No se pudo cerrar esa sesión.") { repository.revokeSession(id) }

    suspend fun beginEmailVerification(email: String, password: String): EmailVerificationStart =
        safe(EmailVerificationStart(false, error = "No se pudo iniciar verificación.")) {
            repository.beginEmailVerification(email, password)
        }

    suspend fun confirmEmailVerification(code: String): AccountIdentityResult =
        safe(AccountIdentityResult(false, error = "No se pudo verificar el email.")) {
            repository.confirmEmailVerification(code)
        }

    suspend fun changeUsername(username: String, password: String): AccountIdentityResult =
        safe(AccountIdentityResult(false, error = "No se pudo cambiar el username.")) {
            repository.changeUsername(username, password)
        }

    suspend fun changePassword(current: String, replacement: String): SecurityActionResult =
        safeAction("No se pudo cambiar el password.") {
            repository.changePassword(current, replacement)
        }

    private suspend fun safeAction(
        error: String,
        block: () -> SecurityActionResult
    ): SecurityActionResult = safe(SecurityActionResult(false, error), block)

    private suspend fun <T> safe(fallback: T, block: () -> T): T =
        runCatching { io(block) }.getOrElse { fallback }

    private suspend fun <T> io(block: () -> T): T = withContext(ioDispatcher) { block() }

    companion object {
        fun factory(repository: AccountSecurityRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(AccountSecurityViewModel::class.java))
                    return AccountSecurityViewModel(repository) as T
                }
            }
    }
}
