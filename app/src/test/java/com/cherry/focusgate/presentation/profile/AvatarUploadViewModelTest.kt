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

class AvatarUploadViewModelTest {
    @Test
    fun `successful upload releases busy state`() = runBlocking {
        val viewModel = AvatarUploadViewModel(FakeRepository(), Dispatchers.Unconfined)

        assertTrue(viewModel.upload(byteArrayOf(1, 2, 3)))
        assertFalse(viewModel.state.value.uploading)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun `transport failure becomes visible error`() = runBlocking {
        val viewModel = AvatarUploadViewModel(
            FakeRepository(throwOnUpload = true),
            Dispatchers.Unconfined
        )

        assertFalse(viewModel.upload(byteArrayOf(1)))
        assertFalse(viewModel.state.value.uploading)
        assertEquals("No se pudo subir el avatar.", viewModel.state.value.error)
    }

    private class FakeRepository(
        private val throwOnUpload: Boolean = false
    ) : ProfileRepository {
        override fun cachedProfile(): ProfileSnapshot? = null
        override fun refresh() = ProfileResult(false)
        override fun update(draft: ProfileDraft) = ProfileResult(false)
        override fun selectAvatar(url: String) = ProfileResult(false)
        override fun uploadAvatar(bytes: ByteArray, extension: String): SecurityActionResult {
            if (throwOnUpload) error("offline")
            return SecurityActionResult(true)
        }
    }
}
