package com.cherry.focusgate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.cherry.focusgate.core.model.PassBudget
import com.cherry.focusgate.presentation.main.PassChronographPanel
import java.time.OffsetDateTime

/** Debug-only, isolated UI fixture. No auth, repository or pass request callback. */
class PassChronographTestActivity : ComponentActivity() {
    val minutes = mutableIntStateOf(720)
    val untilCutoff = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        check(packageName == "com.cherry.focusgate.validation")
        enableEdgeToEdge()
        val now = OffsetDateTime.parse("2026-11-07T06:00:00-06:00").toEpochSecond()
        val cutoff = now + 16 * 3600
        val budget = PassBudget(serverNow = now, earnedMaxMinutes = 960,
            normalMaxMinutes = 955, minimumMinutes = 5, stepMinutes = 5,
            cutoffAt = cutoff, requestAllowedUntil = cutoff, openingDelaySeconds = 109,
            unlimited = true, untilCutoffAllowed = true, available = true)
        setFocusGateContent {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())) {
                PassChronographPanel(budget, minutes.intValue, untilCutoff.value, true,
                    onMinutesChange = { minutes.intValue = it },
                    onUntilCutoffChange = { untilCutoff.value = it },
                    onBack = { finish() }, onSeal = {})
            }
        }
    }
}
