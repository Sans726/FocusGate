package com.cherry.focusgate.presentation.profile

import com.cherry.focusgate.core.data.ProfileDraft
import com.cherry.focusgate.core.data.ProfileRepository
import com.cherry.focusgate.core.data.ProfileResult
import com.cherry.focusgate.core.data.ProfileSnapshot
import com.cherry.focusgate.core.data.SecurityActionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileViewModelTest {
    @Test
    fun `cached profile is available immediately`() {
        val cached = ProfileSnapshot(displayName = "Cached")
        val viewModel = ProfileViewModel(FakeRepository(cached = cached), Dispatchers.Unconfined)

        assertEquals(cached, viewModel.state.value.profile)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun `refresh publishes canonical profile`() = runBlocking {
        val fresh = ProfileSnapshot(displayName = "Fresh")
        val viewModel = ProfileViewModel(
            FakeRepository(refreshResult = ProfileResult(true, fresh)),
            Dispatchers.Unconfined
        )

        viewModel.refresh()

        assertEquals(fresh, viewModel.state.value.profile)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun `transport failure preserves cache and releases loading`() = runBlocking {
        val cached = ProfileSnapshot(displayName = "Cached")
        val viewModel = ProfileViewModel(
            FakeRepository(cached = cached, throwOnRefresh = true),
            Dispatchers.Unconfined
        )

        viewModel.refresh()

        assertEquals(cached, viewModel.state.value.profile)
        assertEquals("No se pudo cargar tu perfil.", viewModel.state.value.error)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun `failed avatar selection preserves profile and releases busy state`() = runBlocking {
        val cached = ProfileSnapshot(avatar = "/uploads/current.jpg")
        val viewModel = ProfileViewModel(
            FakeRepository(cached = cached, selectResult = ProfileResult(false, error = "denied")),
            Dispatchers.Unconfined
        )

        assertFalse(viewModel.selectAvatar("/uploads/new.jpg"))
        assertEquals(cached, viewModel.state.value.profile)
        assertFalse(viewModel.state.value.avatarBusy)
        assertEquals("denied", viewModel.state.value.error)
    }

    private class FakeRepository(
        private val cached: ProfileSnapshot? = null,
        private val refreshResult: ProfileResult = ProfileResult(false),
        private val selectResult: ProfileResult = ProfileResult(true),
        private val throwOnRefresh: Boolean = false
    ) : ProfileRepository {
        override fun cachedProfile(): ProfileSnapshot? = cached
        override fun refresh(): ProfileResult {
            if (throwOnRefresh) error("offline")
            return refreshResult
        }
        override fun update(draft: ProfileDraft) = refreshResult
        override fun selectAvatar(url: String) = selectResult
        override fun uploadAvatar(bytes: ByteArray, extension: String) = SecurityActionResult(true)
    }
}
