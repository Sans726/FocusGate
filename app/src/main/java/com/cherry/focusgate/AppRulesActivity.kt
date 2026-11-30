package com.cherry.focusgate

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import com.cherry.focusgate.presentation.rules.AppRulesScreen
import com.cherry.focusgate.presentation.rules.AppRulesViewModel

class AppRulesActivity : ComponentActivity() {
    private lateinit var viewModel: AppRulesViewModel

    private fun finishRulesScene() {
        finish()
        overridePendingTransition(R.anim.profile_studio_return, R.anim.avatar_studio_exit)
    }

    private fun openScheduleScene() {
        startActivity(Intent(this, WeeklyScheduleActivity::class.java))
        overridePendingTransition(R.anim.avatar_studio_enter, R.anim.profile_studio_return)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching { requestWindowFeature(android.view.Window.FEATURE_NO_TITLE) }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        title = ""
        actionBar?.hide()

        viewModel = ViewModelProvider(
            this,
            AppRulesViewModel.factory(
                repository = focusGateContainer.appRulesRepository,
                scheduleRepository = focusGateContainer.scheduleRepository
            )
        )[AppRulesViewModel::class.java]

        setFocusGateContent {
            AppRulesScreen(
                viewModel = viewModel,
                close = ::finishRulesScene,
                openSchedule = ::openScheduleScene
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.refreshScheduleSummary()
        }
    }
}
