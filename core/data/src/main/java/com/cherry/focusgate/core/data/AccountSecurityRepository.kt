package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.network.AccountSecurityRemoteDataSource
import com.cherry.focusgate.core.storage.SessionPersistence
import org.json.JSONObject

data class AccountSession(
    val id: String,
    val accountId: String,
    val current: Boolean,
    val createdAt: Long,
    val expiresAt: Long,
    val ageSeconds: Long,
    val expiresInSeconds: Long
)

data class AccountSessionsResult(
    val ok: Boolean,
    val sessions: List<AccountSession> = emptyList(),
    val error: String? = null
)

data class SecurityActionResult(
    val ok: Boolean,
    val error: String? = null
)

data class TwoFactorStatus(
    val ok: Boolean,
    val enabled: Boolean = false,
    val pending: Boolean = false,
    val error: String? = null
)

data class TwoFactorSetup(
    val ok: Boolean,
    val secret: String? = null,
    val otpauthUri: String? = null,
    val expiresInSeconds: Long = 0L,
    val error: String? = null
)

data class AccountIdentity(
    val accountId: String? = null,
    val username: String? = null,
    val role: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val emailVerified: Boolean = false
)

data class AccountIdentityResult(
    val ok: Boolean,
    val identity: AccountIdentity? = null,
    val error: String? = null
)

data class EmailVerificationStart(
    val ok: Boolean,
    val pendingEmail: String? = null,
    val devVerificationCode: String? = null,
    val expiresInSeconds: Long = 0L,
    val error: String? = null
)

interface AccountSecurityRepository {
    fun fetchSessions(): AccountSessionsResult
    fun revokeSession(sessionId: String): SecurityActionResult
    fun logoutCurrentDevice(): SecurityActionResult
    fun fetchTwoFactorStatus(): TwoFactorStatus
    fun beginTwoFactorSetup(currentPassword: String): TwoFactorSetup
    fun confirmTwoFactorSetup(code: String): SecurityActionResult
    fun disableTwoFactor(currentPassword: String, code: String): SecurityActionResult
    fun fetchAccount(): AccountIdentityResult
    fun beginEmailVerification(email: String, currentPassword: String): EmailVerificationStart
    fun confirmEmailVerification(code: String): AccountIdentityResult
    fun changeUsername(newUsername: String, currentPassword: String): AccountIdentityResult
    fun changePassword(currentPassword: String, newPassword: String): SecurityActionResult
}

class DefaultAccountSecurityRepository(
    private val remote: AccountSecurityRemoteDataSource,
    private val session: SessionPersistence
) : AccountSecurityRepository {
    override fun fetchSessions(): AccountSessionsResult {
        val result = remote.fetchSecuritySessions()
        return AccountSessionsResult(
            ok = result.ok,
            sessions = result.sessions.map {
                AccountSession(
                    id = it.id,
                    accountId = it.accountId,
                    current = it.current,
                    createdAt = it.createdAt,
                    expiresAt = it.expiresAt,
                    ageSeconds = it.ageSeconds,
                    expiresInSeconds = it.expiresInSeconds
                )
            },
            error = result.error
        )
    }

    override fun revokeSession(sessionId: String): SecurityActionResult {
        val result = remote.revokeSecuritySession(sessionId)
        return SecurityActionResult(ok = result.ok, error = result.error)
    }

    override fun logoutCurrentDevice(): SecurityActionResult {
        val result = remote.remoteLogout()
        if (result.ok) {
            session.clear()
        }
        return SecurityActionResult(ok = result.ok, error = result.error)
    }

    override fun fetchTwoFactorStatus(): TwoFactorStatus {
        val result = remote.fetchTwoFactorStatus()
        return TwoFactorStatus(result.ok, result.enabled, result.pending, result.error)
    }

    override fun beginTwoFactorSetup(currentPassword: String): TwoFactorSetup {
        val result = remote.beginTwoFactorSetup(currentPassword)
        return TwoFactorSetup(
            result.ok,
            result.secret,
            result.otpauthUri,
            result.expiresInSeconds,
            result.error
        )
    }

    override fun confirmTwoFactorSetup(code: String): SecurityActionResult {
        val result = remote.confirmTwoFactorSetup(normalizeCode(code))
        return SecurityActionResult(result.ok, result.error)
    }

    override fun disableTwoFactor(currentPassword: String, code: String): SecurityActionResult {
        val result = remote.disableTwoFactor(currentPassword, normalizeCode(code))
        return SecurityActionResult(result.ok, result.error)
    }

    override fun fetchAccount(): AccountIdentityResult {
        val result = remote.fetchAccount()
        if (result.ok) session.updateUser(result.user)
        return AccountIdentityResult(
            ok = result.ok,
            identity = if (result.ok) mapIdentity(result.user, result.account) else null,
            error = result.error
        )
    }

    override fun beginEmailVerification(
        email: String,
        currentPassword: String
    ): EmailVerificationStart {
        val result = remote.beginEmailVerification(email.trim(), currentPassword)
        return EmailVerificationStart(
            result.ok,
            result.pendingEmail,
            result.devVerificationCode,
            result.expiresInSeconds,
            result.error
        )
    }

    override fun confirmEmailVerification(code: String): AccountIdentityResult {
        val result = remote.confirmEmailVerification(normalizeCode(code))
        if (result.ok) session.updateUser(result.user)
        return AccountIdentityResult(
            result.ok,
            if (result.ok) mapIdentity(result.user, null) else null,
            result.error
        )
    }

    override fun changeUsername(
        newUsername: String,
        currentPassword: String
    ): AccountIdentityResult {
        val result = remote.changeUsername(newUsername.trim(), currentPassword)
        if (result.ok) session.updateUser(result.user)
        return AccountIdentityResult(
            result.ok,
            if (result.ok) mapIdentity(result.user, null) else null,
            result.error
        )
    }

    override fun changePassword(
        currentPassword: String,
        newPassword: String
    ): SecurityActionResult {
        val result = remote.changePassword(currentPassword, newPassword)
        return SecurityActionResult(result.ok, result.error)
    }

    private fun normalizeCode(value: String): String = value.filter(Char::isDigit).take(6)

    private fun mapIdentity(user: JSONObject?, account: JSONObject?): AccountIdentity {
        val profile = user?.optJSONObject("profile")
        fun value(source: JSONObject?, key: String): String? =
            source?.optString(key)?.takeIf { it.isNotBlank() }

        val email = value(account, "email") ?: value(user, "email")
        return AccountIdentity(
            accountId = value(account, "account_id") ?: value(user, "account_id"),
            username = value(account, "username") ?: value(user, "username"),
            role = value(account, "role") ?: value(user, "role"),
            displayName = value(profile, "display_name") ?: value(user, "display_name"),
            email = email,
            emailVerified = (account?.optBoolean("email_verified")
                ?: user?.optBoolean("email_verified")
                ?: false) && !email.isNullOrBlank()
        )
    }
}
