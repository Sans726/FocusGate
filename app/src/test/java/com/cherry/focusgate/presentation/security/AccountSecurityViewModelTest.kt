package com.cherry.focusgate.presentation.security

import com.cherry.focusgate.core.data.AccountIdentityResult
import com.cherry.focusgate.core.data.AccountSecurityRepository
import com.cherry.focusgate.core.data.AccountSession
import com.cherry.focusgate.core.data.AccountSessionsResult
import com.cherry.focusgate.core.data.EmailVerificationStart
import com.cherry.focusgate.core.data.SecurityActionResult
import com.cherry.focusgate.core.data.TwoFactorSetup
import com.cherry.focusgate.core.data.TwoFactorStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountSecurityViewModelTest {
    @Test
    fun `session refresh publishes repository sessions`() = runBlocking {
        val expected = AccountSession("id", "account-1", false, 1, 2, 3, 4)
        val repository = FakeRepository(
            sessionsResult = AccountSessionsResult(ok = true, sessions = listOf(expected))
        )
        val viewModel = AccountSecurityViewModel(repository, Dispatchers.Unconfined)

        viewModel.refreshSessions()

        assertEquals(listOf(expected), viewModel.state.value.sessions)
        assertFalse(viewModel.state.value.loadingSessions)
    }

    @Test
    fun `failed refresh exposes error without replacing sessions`() = runBlocking {
        val repository = FakeRepository(
            sessionsResult = AccountSessionsResult(ok = false, error = "offline")
        )
        val viewModel = AccountSecurityViewModel(repository, Dispatchers.Unconfined)

        viewModel.refreshSessions()

        assertEquals("offline", viewModel.state.value.sessionsError)
        assertTrue(viewModel.state.value.sessions.isEmpty())
    }

    @Test
    fun `two factor refresh publishes enabled and pending status`() = runBlocking {
        val repository = FakeRepository(
            twoFactorStatus = TwoFactorStatus(ok = true, enabled = true, pending = true)
        )
        val viewModel = AccountSecurityViewModel(repository, Dispatchers.Unconfined)

        viewModel.refreshTwoFactorStatus()

        assertTrue(viewModel.state.value.twoFactorEnabled)
        assertTrue(viewModel.state.value.twoFactorPending)
        assertFalse(viewModel.state.value.loadingTwoFactor)
    }

    @Test
    fun `transport exception becomes stable session error`() = runBlocking {
        val viewModel = AccountSecurityViewModel(
            FakeRepository(throwOnSessions = true),
            Dispatchers.Unconfined
        )

        viewModel.refreshSessions()

        assertEquals("No se pudieron cargar las sesiones.", viewModel.state.value.sessionsError)
        assertFalse(viewModel.state.value.loadingSessions)
    }

    private class FakeRepository(
        private val sessionsResult: AccountSessionsResult = AccountSessionsResult(ok = true),
        private val twoFactorStatus: TwoFactorStatus = TwoFactorStatus(ok = true),
        private val throwOnSessions: Boolean = false
    ) : AccountSecurityRepository {
        override fun fetchSessions(): AccountSessionsResult {
            if (throwOnSessions) error("offline")
            return sessionsResult
        }
        override fun revokeSession(sessionId: String) = SecurityActionResult(ok = true)
        override fun logoutCurrentDevice() = SecurityActionResult(ok = true)
        override fun fetchTwoFactorStatus() = twoFactorStatus
        override fun beginTwoFactorSetup(currentPassword: String) = TwoFactorSetup(ok = true)
        override fun confirmTwoFactorSetup(code: String) = SecurityActionResult(ok = true)
        override fun disableTwoFactor(currentPassword: String, code: String) = SecurityActionResult(ok = true)
        override fun fetchAccount() = AccountIdentityResult(ok = true)
        override fun beginEmailVerification(email: String, currentPassword: String) =
            EmailVerificationStart(ok = true)
        override fun confirmEmailVerification(code: String) = AccountIdentityResult(ok = true)
        override fun changeUsername(newUsername: String, currentPassword: String) =
            AccountIdentityResult(ok = true)
        override fun changePassword(currentPassword: String, newPassword: String) =
            SecurityActionResult(ok = true)
    }
}
