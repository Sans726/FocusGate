package com.cherry.focusgate.core.data

import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.network.MeResult
import com.cherry.focusgate.core.network.ProfileRemoteDataSource
import com.cherry.focusgate.core.network.SimpleResult
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultProfileRepositoryTest {
    @Test
    fun `refresh maps and persists profile without leaking json`() {
        val user = userJson()
        val cache = FakeCache()
        val repository = DefaultProfileRepository(
            FakeRemote(fetchResult = MeResult(ok = true, user = user, state = remoteState())),
            cache
        )

        val result = repository.refresh()

        assertTrue(result.ok)
        assertEquals("account-1", result.profile?.accountId)
        assertEquals("DemoUser", result.profile?.username)
        assertEquals("DemoUser", result.profile?.displayName)
        assertEquals(listOf("/uploads/old.jpg"), result.profile?.avatarHistory)
        assertEquals(user.toString(), cache.savedUser?.toString())
    }

    @Test
    fun `successful update refreshes canonical server profile`() {
        val remote = FakeRemote(
            fetchResult = MeResult(ok = true, user = userJson()),
            updateResult = SimpleResult(ok = true)
        )
        val repository = DefaultProfileRepository(remote, FakeCache())

        val result = repository.update(draft())

        assertTrue(result.ok)
        assertEquals("C", remote.updatedBody?.optString("preferred_name"))
        assertEquals(setOf("preferred_name", "pronouns", "note"), remote.updatedBody?.keys()?.asSequence()?.toSet())
        assertEquals(1, remote.fetchCount)
    }

    @Test
    fun `failed avatar selection does not overwrite cache`() {
        val cache = FakeCache(savedUser = userJson())
        val repository = DefaultProfileRepository(
            FakeRemote(selectResult = SimpleResult(ok = false, error = "denied")),
            cache
        )

        val result = repository.selectAvatar("/uploads/new.jpg")

        assertFalse(result.ok)
        assertEquals("denied", result.error)
        assertEquals(0, cache.saveCount)
    }

    private fun userJson() = JSONObject()
        .put("account_id", "account-1")
        .put("username", "DemoUser")
        .put("role", "user")
        .put("profile", JSONObject()
            .put("display_name", "DemoUser")
            .put("avatar", "/uploads/current.jpg")
            .put("avatar_history", JSONArray().put(JSONObject().put("url", "/uploads/old.jpg"))))

    private fun draft() = ProfileDraft("C", "they", "note")

    private fun remoteState() = RemoteFocusState(
        ok = true,
        mode = "locked",
        score = 90,
        title = "FocusGate",
        profile = "DemoUser"
    )

    private class FakeRemote(
        private val fetchResult: MeResult = MeResult(ok = false),
        private val updateResult: SimpleResult = SimpleResult(ok = true),
        private val selectResult: SimpleResult = SimpleResult(ok = true)
    ) : ProfileRemoteDataSource {
        var fetchCount = 0
        var updatedBody: JSONObject? = null
        override fun fetchMe(): MeResult { fetchCount += 1; return fetchResult }
        override fun updateProfile(profile: JSONObject): SimpleResult { updatedBody = profile; return updateResult }
        override fun selectAvatar(avatar: String): SimpleResult = selectResult
        override fun uploadAvatar(imageBytes: ByteArray, ext: String) = SimpleResult(ok = true)
    }

    private class FakeCache(
        var savedUser: JSONObject? = null
    ) : ProfileCache {
        var saveCount = 0
        override fun cachedUser(): JSONObject? = savedUser
        override fun cachedState(): RemoteFocusState? = null
        override fun save(user: JSONObject, state: RemoteFocusState?) {
            savedUser = user
            saveCount += 1
        }
    }
}
