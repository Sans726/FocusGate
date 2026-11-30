package com.cherry.focusgate

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cherry.focusgate.presentation.block.BlockScreen

class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching { requestWindowFeature(android.view.Window.FEATURE_NO_TITLE) }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        title = ""
        actionBar?.hide()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() = goHomeAndClose()
            }
        )

        setFocusGateContent {
            BlockScreen(
                appName = intent.getStringExtra(BLOCKED_APP_EXTRA) ?: "App bloqueada",
                packageName = intent.getStringExtra(BLOCKED_PACKAGE_EXTRA) ?: "unknown",
                categoryName = intent.getStringExtra(BLOCKED_CATEGORY_EXTRA) ?: "FocusGate",
                goBack = ::goHomeAndClose
            )
        }
    }

    private fun goHomeAndClose() {
        startActivity(
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
        finishAndRemoveTask()
    }

    companion object {
        const val BLOCKED_APP_EXTRA = "blocked_app"
        const val BLOCKED_PACKAGE_EXTRA = "blocked_package"
        const val BLOCKED_CATEGORY_EXTRA = "blocked_category"
    }
}
