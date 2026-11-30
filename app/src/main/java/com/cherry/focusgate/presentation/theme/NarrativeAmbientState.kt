package com.cherry.focusgate.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.cherry.focusgate.narrative.NarrativeMode
import com.cherry.focusgate.narrative.NarrativeSettingsStore
import com.cherry.focusgate.narrative.NarrativeSnapshot
import com.cherry.focusgate.narrative.NarrativeSnapshotReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal data class NarrativeAmbientState(
    val snapshot: NarrativeSnapshot,
    val mode: NarrativeMode
)

internal val LocalNarrativeAmbientState = staticCompositionLocalOf {
    NarrativeAmbientState(NarrativeSnapshot.Empty, NarrativeMode.RAW)
}

/** One snapshot reader feeds the root overlay and every dialog in the activity composition. */
@Composable
internal fun NarrativeAmbientProvider(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val state = remember(context) {
        mutableStateOf(
            NarrativeAmbientState(NarrativeSnapshot.Empty, NarrativeSettingsStore.readMode(context))
        )
    }
    LaunchedEffect(context) {
        while (true) {
            val snapshot = withContext(Dispatchers.IO) {
                NarrativeSnapshotReader.read(context)
            }
            state.value = NarrativeAmbientState(
                snapshot = snapshot,
                mode = NarrativeSettingsStore.readMode(context)
            )
            delay(30_000L)
        }
    }
    CompositionLocalProvider(LocalNarrativeAmbientState provides state.value, content = content)
}
