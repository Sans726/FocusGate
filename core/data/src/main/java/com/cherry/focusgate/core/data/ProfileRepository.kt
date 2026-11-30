package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.network.ProfileRemoteDataSource
import org.json.JSONObject

data class ProfileSnapshot(
    val accountId: String = "",
    val username: String = "",
    val displayName: String = "",
    val preferredName: String = "",
    val pronouns: String = "",
    val subtitle: String = "",
    val description: String = "",
    val note: String = "",
    val identityPhrase: String = "",
    val avatar: String? = null,
    val avatarHistory: List<String> = emptyList(),
    val role: String? = null,
    val remoteState: RemoteFocusState? = null
)

data class ProfileDraft(
    val preferredName: String,
    val pronouns: String,
    val note: String
)

data class ProfileResult(
    val ok: Boolean,
    val profile: ProfileSnapshot? = null,
    val error: String? = null
)

interface ProfileCache {
    fun cachedUser(): JSONObject?
    fun cachedState(): RemoteFocusState?
    fun save(user: JSONObject, state: RemoteFocusState?)
}

interface ProfileRepository {
    fun cachedProfile(): ProfileSnapshot?
    fun refresh(): ProfileResult
    fun update(draft: ProfileDraft): ProfileResult
    fun selectAvatar(url: String): ProfileResult
    fun uploadAvatar(bytes: ByteArray, extension: String = "jpg"): SecurityActionResult
}

class DefaultProfileRepository(
    private val remote: ProfileRemoteDataSource,
    private val cache: ProfileCache
) : ProfileRepository {
    override fun cachedProfile(): ProfileSnapshot? =
        cache.cachedUser()?.let { map(it, cache.cachedState()) }

    override fun refresh(): ProfileResult {
        val result = remote.fetchMe()
        val user = result.user
        if (!result.ok || user == null) return ProfileResult(false, error = result.error)
        cache.save(user, result.state)
        return ProfileResult(true, map(user, result.state))
    }

    override fun update(draft: ProfileDraft): ProfileResult {
        val body = JSONObject()
            .put("preferred_name", draft.preferredName)
            .put("pronouns", draft.pronouns)
            .put("note", draft.note)
        val result = remote.updateProfile(body)
        return if (result.ok) refresh() else ProfileResult(false, error = result.error)
    }

    override fun selectAvatar(url: String): ProfileResult {
        val result = remote.selectAvatar(url)
        return if (result.ok) refresh() else ProfileResult(false, error = result.error)
    }

    override fun uploadAvatar(bytes: ByteArray, extension: String): SecurityActionResult {
        val result = remote.uploadAvatar(bytes, extension)
        return SecurityActionResult(result.ok, result.error)
    }

    private fun map(user: JSONObject, state: RemoteFocusState?): ProfileSnapshot {
        val profile = user.optJSONObject("profile")
        fun text(key: String): String = profile?.optString(key, "") ?: ""
        val history = mutableListOf<String>()
        profile?.optJSONArray("avatar_history")?.let { rows ->
            for (index in 0 until rows.length()) {
                rows.optJSONObject(index)?.optString("url")
                    ?.takeIf { it.startsWith("/uploads/") }
                    ?.let(history::add)
            }
        }
        return ProfileSnapshot(
            accountId = user.optString("account_id", ""),
            username = user.optString("username", ""),
            displayName = text("display_name").ifBlank { user.optString("display_name", "") },
            preferredName = text("preferred_name"),
            pronouns = text("pronouns"),
            subtitle = text("subtitle"),
            description = text("description"),
            note = text("note"),
            identityPhrase = text("identity_phrase"),
            avatar = text("avatar").takeIf { it.startsWith("/uploads/") },
            avatarHistory = history.distinct().take(4),
            role = user.optString("role", "").takeIf { it.isNotBlank() },
            remoteState = state
        )
    }
}
