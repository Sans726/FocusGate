package com.cherry.focusgate

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.presentation.login.LoginScreen
import com.cherry.focusgate.presentation.login.LoginViewModel

class LoginActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        super.onCreate(savedInstanceState)

        if (focusGateContainer.authRepository.hasSession()) {
            openMainAndClearTask()
            return
        }

        val loginViewModel = ViewModelProvider(
            this,
            LoginViewModel.factory(focusGateContainer.authRepository)
        )[LoginViewModel::class.java]

        setFocusGateContent {
            LoginScreen(loginViewModel)
        }
    }

    private fun openMainAndClearTask() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        )
        finish()
    }
}
