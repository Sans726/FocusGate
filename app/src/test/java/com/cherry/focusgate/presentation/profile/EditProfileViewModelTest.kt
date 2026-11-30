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

class EditProfileViewModelTest {
    @Test
    fun `cache initializes editable fields`() {
        val viewModel = EditProfileViewModel(
            FakeRepository(cached = ProfileSnapshot(username = "cherry", preferredName = "DemoUser", note = "Focus")),
            Dispatchers.Unconfined
        )

        assertEquals("cherry", viewModel.state.value.username)
        assertEquals("DemoUser", viewModel.state.value.draft.preferredName)
        assertEquals("Focus", viewModel.state.value.draft.note)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun `draft changes clear previous error`() = runBlocking {
        val viewModel = EditProfileViewModel(
            FakeRepository(throwOnRefresh = true),
            Dispatchers.Unconfined
        )
        viewModel.refresh()

        viewModel.updateDraft(viewModel.state.value.draft.copy(preferredName = "New"))

        assertEquals("New", viewModel.state.value.draft.preferredName)
        assertTrue(viewModel.state.value.hasUnsavedChanges)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun `save failure releases busy state and exposes error`() = runBlocking {
        val viewModel = EditProfileViewModel(
            FakeRepository(updateResult = ProfileResult(false, error = "denied")),
            Dispatchers.Unconfined
        )

        assertFalse(viewModel.save())
        assertEquals("denied", viewModel.state.value.error)
        assertFalse(viewModel.state.value.saving)
    }

    @Test
    fun `successful save clears unsaved changes`() = runBlocking {
        val viewModel = EditProfileViewModel(FakeRepository(), Dispatchers.Unconfined)
        viewModel.updateDraft(viewModel.state.value.draft.copy(note = "Nueva nota"))

        assertTrue(viewModel.state.value.hasUnsavedChanges)
        assertTrue(viewModel.save())
        assertFalse(viewModel.state.value.hasUnsavedChanges)
    }

    private class FakeRepository(
        private val cached: ProfileSnapshot? = null,
        private val updateResult: ProfileResult = ProfileResult(true),
        private val throwOnRefresh: Boolean = false
    ) : ProfileRepository {
        override fun cachedProfile() = cached
        override fun refresh(): ProfileResult {
            if (throwOnRefresh) error("offline")
            return ProfileResult(true, cached)
        }
        override fun update(draft: ProfileDraft) = updateResult
        override fun selectAvatar(url: String) = ProfileResult(true)
        override fun uploadAvatar(bytes: ByteArray, extension: String) = SecurityActionResult(true)
    }
}
