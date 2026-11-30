package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.network.SecuritySession
import com.cherry.focusgate.core.network.AccountSecurityRemoteDataSource
import com.cherry.focusgate.core.network.SecuritySessionsResult
import com.cherry.focusgate.core.network.SimpleResult
import com.cherry.focusgate.core.network.TwoFactorBeginResult
import com.cherry.focusgate.core.network.TwoFactorStatusResult
import com.cherry.focusgate.core.network.AccountResult
import com.cherry.focusgate.core.network.EmailBeginResult
import com.cherry.focusgate.core.network.EmailConfirmResult
import com.cherry.focusgate.core.network.UsernameChangeResult
import com.cherry.focusgate.core.storage.SessionPersistence
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultAccountSecurityRepositoryTest {
    @Test
    fun `sessions are mapped away from network models`() {
        val remote = FakeRemote(
            sessionsResult = SecuritySessionsResult(
                ok = true,
                sessions = listOf(
                    SecuritySession("abc", "account-1", true, 1L, 2L, 3L, 4L)
                )
            )
        )
        val repository = DefaultAccountSecurityRepository(remote, FakeSessionPersistence())

        val result = repository.fetchSessions()

        assertTrue(result.ok)
        assertEquals(AccountSession("abc", "account-1", true, 1L, 2L, 3L, 4L), result.sessions.single())
    }

    @Test
    fun `successful remote logout clears local session`() {
        val persistence = FakeSessionPersistence(active = true)
        val repository = DefaultAccountSecurityRepository(
            FakeRemote(logoutResult = SimpleResult(ok = true)),
            persistence
        )

        assertTrue(repository.logoutCurrentDevice().ok)
        assertFalse(persistence.active)
    }

    @Test
    fun `failed remote logout preserves local session`() {
        val persistence = FakeSessionPersistence(active = true)
        val repository = DefaultAccountSecurityRepository(
            FakeRemote(logoutResult = SimpleResult(ok = false, error = "offline")),
            persistence
        )

        val result = repository.logoutCurrentDevice()

        assertFalse(result.ok)
        assertEquals("offline", result.error)
        assertTrue(persistence.active)
    }

    @Test
    fun `session revocation delegates the exact identifier`() {
        val remote = FakeRemote(revokeResult = SimpleResult(ok = true))
        val repository = DefaultAccountSecurityRepository(remote, FakeSessionPersistence())

        assertTrue(repository.revokeSession("remote-id").ok)
        assertEquals("remote-id", remote.revokedSessionId)
    }

    @Test
    fun `two factor confirmation normalizes the code`() {
        val remote = FakeRemote()
        val repository = DefaultAccountSecurityRepository(remote, FakeSessionPersistence())

        assertTrue(repository.confirmTwoFactorSetup("12 a34-567").ok)
        assertEquals("123456", remote.confirmedCode)
    }

    @Test
    fun `two factor disable delegates password and normalized code`() {
        val remote = FakeRemote()
        val repository = DefaultAccountSecurityRepository(remote, FakeSessionPersistence())

        assertTrue(repository.disableTwoFactor("secret", "98 7654x").ok)
        assertEquals("secret", remote.disablePassword)
        assertEquals("987654", remote.disableCode)
    }

    @Test
    fun `account identity inputs are trimmed at the repository boundary`() {
        val remote = FakeRemote()
        val repository = DefaultAccountSecurityRepository(remote, FakeSessionPersistence())

        repository.beginEmailVerification("  me@example.com  ", "secret")
        repository.changeUsername("  new-name  ", "secret")

        assertEquals("me@example.com", remote.email)
        assertEquals("new-name", remote.username)
    }

    @Test
    fun `account identity uses explicit username and preserves account id after rename`() {
        val accountId = "f0e8bf51-7d7d-47db-b128-efc25f0f6c69"
        val initial = JSONObject().put("account_id", accountId).put("username", "DemoUser")
        val changed = JSONObject().put("account_id", accountId).put("username", "NewDemoUser")
        val remote = FakeRemote(
            accountResult = AccountResult(ok = true, user = initial),
            usernameResult = UsernameChangeResult(ok = true, accountId = accountId, username = "NewDemoUser", user = changed)
        )
        val repository = DefaultAccountSecurityRepository(remote, FakeSessionPersistence())

        assertEquals(accountId, repository.fetchAccount().identity?.accountId)
        val renamed = repository.changeUsername("NewDemoUser", "secret").identity
        assertEquals(accountId, renamed?.accountId)
        assertEquals("NewDemoUser", renamed?.username)
    }

    private class FakeRemote(
        private val sessionsResult: SecuritySessionsResult = SecuritySessionsResult(ok = true),
        private val revokeResult: SimpleResult = SimpleResult(ok = true),
        private val logoutResult: SimpleResult = SimpleResult(ok = true),
        private val accountResult: AccountResult = AccountResult(ok = true),
        private val usernameResult: UsernameChangeResult = UsernameChangeResult(ok = true)
    ) : AccountSecurityRemoteDataSource {
        var revokedSessionId: String? = null
        var confirmedCode: String? = null
        var disablePassword: String? = null
        var disableCode: String? = null
        var email: String? = null
        var username: String? = null

        override fun fetchSecuritySessions(): SecuritySessionsResult = sessionsResult

        override fun revokeSecuritySession(sessionId: String): SimpleResult {
            revokedSessionId = sessionId
            return revokeResult
        }

        override fun remoteLogout(): SimpleResult = logoutResult
        override fun fetchTwoFactorStatus() = TwoFactorStatusResult(ok = true)
        override fun beginTwoFactorSetup(currentPassword: String) = TwoFactorBeginResult(ok = true)
        override fun confirmTwoFactorSetup(code: String): SimpleResult {
            confirmedCode = code
            return SimpleResult(ok = true)
        }
        override fun disableTwoFactor(currentPassword: String, code: String): SimpleResult {
            disablePassword = currentPassword
            disableCode = code
            return SimpleResult(ok = true)
        }
        override fun fetchAccount() = accountResult
        override fun beginEmailVerification(email: String, currentPassword: String): EmailBeginResult {
            this.email = email
            return EmailBeginResult(ok = true)
        }
        override fun confirmEmailVerification(code: String) = EmailConfirmResult(ok = true)
        override fun changeUsername(newUsername: String, currentPassword: String): UsernameChangeResult {
            username = newUsername
            return usernameResult
        }
        override fun changePassword(currentPassword: String, newPassword: String) = SimpleResult(ok = true)
    }

    private class FakeSessionPersistence(
        var active: Boolean = false
    ) : SessionPersistence {
        override fun hasSession(): Boolean = active
        override fun saveSession(token: String, user: JSONObject?) {
            active = true
        }
        override fun updateUser(user: JSONObject?) = Unit
        override fun clear() {
            active = false
        }
    }
}
