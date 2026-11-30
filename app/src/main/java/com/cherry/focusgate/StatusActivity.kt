package com.cherry.focusgate

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.cherry.focusgate.narrative.NarrativeSettingsStore
import com.cherry.focusgate.narrative.NarrativeSnapshot
import com.cherry.focusgate.narrative.NarrativeSnapshotReader
import com.cherry.focusgate.presentation.status.StatusScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class StatusActivity : ComponentActivity() {
    private fun finishStatusScene() {
        finish()
        overridePendingTransition(R.anim.status_scene_return, R.anim.status_scene_exit)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching { requestWindowFeature(android.view.Window.FEATURE_NO_TITLE) }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        title = ""
        actionBar?.hide()

        setFocusGateContent {
            var refreshKey by remember { mutableIntStateOf(0) }
            val mode = remember { NarrativeSettingsStore.readMode(this) }
            var snapshot by remember { mutableStateOf(NarrativeSnapshot.Empty) }
            LaunchedEffect(refreshKey) {
                while (true) {
                    snapshot = withContext(Dispatchers.IO) {
                        NarrativeSnapshotReader.read(this@StatusActivity)
                    }
                    delay(15_000L)
                }
            }

            DisposableEffect(Unit) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) refreshKey++
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            StatusScreen(
                snapshot = snapshot,
                mode = mode,
                close = ::finishStatusScene,
                requestUsageAccess = {
                    startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
            )
        }
    }
}
