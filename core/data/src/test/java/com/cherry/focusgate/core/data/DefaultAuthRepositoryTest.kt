package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.network.AuthRemoteDataSource
import com.cherry.focusgate.core.network.LoginResult
import com.cherry.focusgate.core.storage.SessionPersistence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAuthRepositoryTest {
    @Test
    fun `successful login persists the returned session`() {
        val persistence = FakeSessionPersistence()
        val expected = LoginResult(
            ok = true,
            token = "token-123",
            accountId = "account-1",
            username = "DemoUser",
            displayName = "Demo Profile",
            user = org.json.JSONObject()
                .put("account_id", "account-1")
                .put("username", "DemoUser")
        )
        val repository = DefaultAuthRepository(
            remote = AuthRemoteDataSource { _, _, _ -> expected },
            session = persistence
        )

        val actual = repository.login("demo-user", "secret")

        assertTrue(actual.ok)
        assertEquals("token-123", persistence.savedToken)
        assertEquals("account-1", persistence.savedUser?.optString("account_id"))
        assertEquals("account-1", actual.accountId)
        assertEquals("DemoUser", actual.username)
    }

    @Test
    fun `two factor challenge never replaces the current session`() {
        val persistence = FakeSessionPersistence(savedToken = "existing")
        val repository = DefaultAuthRepository(
            remote = AuthRemoteDataSource { _, _, _ ->
                LoginResult(ok = false, twoFactorRequired = true, error = "2fa")
            },
            session = persistence
        )

        val result = repository.login("demo-user", "secret")

        assertTrue(result.twoFactorRequired)
        assertEquals("existing", persistence.savedToken)
        assertEquals(0, persistence.saveCount)
    }

    @Test
    fun `invalid credentials never create a session`() {
        val persistence = FakeSessionPersistence()
        val repository = DefaultAuthRepository(
            remote = AuthRemoteDataSource { _, _, _ -> LoginResult(ok = false, error = "invalid") },
            session = persistence
        )

        val result = repository.login("demo-user", "wrong")

        assertFalse(result.ok)
        assertEquals(0, persistence.saveCount)
    }

    @Test
    fun `remote failure leaves the current session untouched`() {
        val persistence = FakeSessionPersistence(savedToken = "existing")
        val repository = DefaultAuthRepository(
            remote = AuthRemoteDataSource { _, _, _ -> error("offline") },
            session = persistence
        )

        assertThrows(IllegalStateException::class.java) {
            repository.login("demo-user", "secret")
        }
        assertEquals("existing", persistence.savedToken)
        assertEquals(0, persistence.saveCount)
    }

    @Test
    fun `session state and clearing are delegated to persistence`() {
        val persistence = FakeSessionPersistence(hasSession = true)
        val repository = DefaultAuthRepository(
            remote = AuthRemoteDataSource { _, _, _ -> LoginResult(ok = false) },
            session = persistence
        )

        assertTrue(repository.hasSession())
        repository.clearSession()
        assertFalse(repository.hasSession())
    }

    private class FakeSessionPersistence(
        var hasSession: Boolean = false,
        var savedToken: String? = null
    ) : SessionPersistence {
        var saveCount: Int = 0
        var savedUser: org.json.JSONObject? = null

        override fun hasSession(): Boolean = hasSession

        override fun saveSession(token: String, user: org.json.JSONObject?) {
            savedToken = token
            savedUser = user
            hasSession = true
            saveCount += 1
        }

        override fun updateUser(user: org.json.JSONObject?) = Unit

        override fun clear() {
            savedToken = null
            hasSession = false
        }
    }
}
