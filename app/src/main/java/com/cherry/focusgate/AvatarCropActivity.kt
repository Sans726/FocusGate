package com.cherry.focusgate

import android.net.Uri
import android.os.Bundle
import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.presentation.profile.AvatarUploadViewModel
import com.cherry.focusgate.presentation.profile.avatar.AvatarCropScreen

class AvatarCropActivity : ComponentActivity() {
    private fun finishStudio() {
        finish()
        overridePendingTransition(
            com.cherry.focusgate.R.anim.profile_studio_return,
            com.cherry.focusgate.R.anim.avatar_studio_exit
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching { requestWindowFeature(android.view.Window.FEATURE_NO_TITLE) }
        super.onCreate(savedInstanceState)
        title = ""
        actionBar?.hide()
        enableEdgeToEdge()

        val uri = intent.getStringExtra(AVATAR_URI_EXTRA)?.let(Uri::parse)
        val viewModel = ViewModelProvider(
            this,
            AvatarUploadViewModel.factory(focusGateContainer.profileRepository)
        )[AvatarUploadViewModel::class.java]

        setFocusGateContent {
            AvatarCropScreen(
                viewModel = viewModel,
                uri = uri,
                close = ::finishStudio,
                done = {
                    setResult(Activity.RESULT_OK)
                    finishStudio()
                }
            )
        }
    }

    private companion object {
        const val AVATAR_URI_EXTRA = "avatar_uri"
    }
}
