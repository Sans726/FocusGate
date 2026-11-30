package com.cherry.focusgate.presentation.login

import com.cherry.focusgate.core.data.AuthRepository
import com.cherry.focusgate.core.data.AuthResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LoginViewModelTest {
    @Test
    fun `credential edits clear the previous two factor code`() {
        val viewModel = LoginViewModel(FakeAuthRepository(), Dispatchers.Unconfined)

        viewModel.updateTwoFactorCode("123456")
        viewModel.updateUsername("demo-user")
        assertEquals("", viewModel.formState.value.twoFactorCode)

        viewModel.updateTwoFactorCode("654321")
        viewModel.updatePassword("secret")
        assertEquals("", viewModel.formState.value.twoFactorCode)
    }

    @Test
    fun `authentication trims username and normalizes two factor code`() = runBlocking {
        val repository = FakeAuthRepository()
        val viewModel = LoginViewModel(repository, Dispatchers.Unconfined)
        viewModel.updateUsername("  demo-user  ")
        viewModel.updatePassword("secret")

        val result = viewModel.authenticate("12 a34-567")

        assertTrue(result.ok)
        assertEquals("demo-user", repository.username)
        assertEquals("secret", repository.password)
        assertEquals("123456", repository.twoFactorCode)
    }

    @Test
    fun `two factor input is limited to six digits`() {
        val viewModel = LoginViewModel(FakeAuthRepository(), Dispatchers.Unconfined)

        viewModel.updateTwoFactorCode("a12 3456-78")

        assertEquals("123456", viewModel.formState.value.twoFactorCode)
    }

    @Test
    fun `credentials are removed from memory after successful presentation`() {
        val viewModel = LoginViewModel(FakeAuthRepository(), Dispatchers.Unconfined)
        viewModel.updateUsername("demo-user")
        viewModel.updatePassword("secret")
        viewModel.updateTwoFactorCode("123456")

        viewModel.clearCredentials()

        assertEquals(LoginFormState(), viewModel.formState.value)
    }

    private class FakeAuthRepository : AuthRepository {
        var username: String? = null
        var password: String? = null
        var twoFactorCode: String? = null

        override fun hasSession(): Boolean = false

        override fun login(username: String, password: String, totpCode: String): AuthResult {
            this.username = username
            this.password = password
            this.twoFactorCode = totpCode
            return AuthResult(ok = true)
        }

        override fun clearSession() = Unit
    }
}
