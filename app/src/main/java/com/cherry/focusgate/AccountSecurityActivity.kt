package com.cherry.focusgate

import com.cherry.focusgate.core.storage.AuthStore
import com.cherry.focusgate.core.data.AccountSession
import com.cherry.focusgate.core.data.AccountIdentity
import com.cherry.focusgate.presentation.security.AccountSecurityViewModel
import com.cherry.focusgate.presentation.security.AccountSecurityScreen
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class AccountSecurityActivity : ComponentActivity() {
    private fun finishSecurityScene() {
        finish()
        overridePendingTransition(R.anim.profile_studio_return, R.anim.avatar_studio_exit)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        runCatching { requestWindowFeature(android.view.Window.FEATURE_NO_TITLE) }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        title = ""
        actionBar?.hide()

        AuthStore.init(this)

        val viewModel = ViewModelProvider(
            this,
            AccountSecurityViewModel.factory(focusGateContainer.accountSecurityRepository)
        )[AccountSecurityViewModel::class.java]

        setFocusGateContent {
            AccountSecurityScreen(
                viewModel = viewModel,
                close = ::finishSecurityScene
            )
        }
    }
}
