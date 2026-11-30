package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.network.AuthRemoteDataSource
import com.cherry.focusgate.core.storage.SessionPersistence

data class AuthResult(
    val ok: Boolean,
    val accountId: String? = null,
    val username: String? = null,
    val displayName: String? = null,
    val role: String? = null,
    val error: String? = null,
    val twoFactorRequired: Boolean = false
)

interface AuthRepository {
    fun hasSession(): Boolean
    fun login(username: String, password: String, totpCode: String = ""): AuthResult
    fun clearSession()
}

class DefaultAuthRepository(
    private val remote: AuthRemoteDataSource,
    private val session: SessionPersistence
) : AuthRepository {
    override fun hasSession(): Boolean = session.hasSession()

    override fun login(username: String, password: String, totpCode: String): AuthResult {
        val remoteResult = remote.login(username, password, totpCode)
        val token = remoteResult.token
        val hasCanonicalIdentity = !remoteResult.accountId.isNullOrBlank() &&
            !remoteResult.username.isNullOrBlank() &&
            remoteResult.user?.optString("account_id") == remoteResult.accountId &&
            remoteResult.user?.optString("username") == remoteResult.username

        if (remoteResult.ok && !token.isNullOrBlank() && hasCanonicalIdentity) {
            session.saveSession(token, remoteResult.user)
        }

        return AuthResult(
            ok = remoteResult.ok && !token.isNullOrBlank() && hasCanonicalIdentity,
            accountId = remoteResult.accountId,
            username = remoteResult.username,
            displayName = remoteResult.displayName,
            role = remoteResult.role,
            error = remoteResult.error ?: if (remoteResult.ok && !hasCanonicalIdentity) {
                "El servidor devolvió una identidad de cuenta incompleta."
            } else null,
            twoFactorRequired = remoteResult.twoFactorRequired
        )
    }

    override fun clearSession() {
        session.clear()
    }
}
