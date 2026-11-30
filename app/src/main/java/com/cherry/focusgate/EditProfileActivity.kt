package com.cherry.focusgate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.presentation.profile.EditProfileScreen
import com.cherry.focusgate.presentation.profile.EditProfileViewModel

class EditProfileActivity : ComponentActivity() {
    private fun finishEditor() {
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
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
        }

        val viewModel = ViewModelProvider(
            this,
            EditProfileViewModel.factory(focusGateContainer.profileRepository)
        )[EditProfileViewModel::class.java]

        setFocusGateContent {
            EditProfileScreen(
                viewModel = viewModel,
                exit = ::finishEditor
            )
        }
    }
}
