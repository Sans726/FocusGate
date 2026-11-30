package com.cherry.focusgate

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.cherry.focusgate.presentation.status.NarrativeAmbientOverlay
import com.cherry.focusgate.presentation.theme.NarrativeAmbientProvider

enum class FocusGateThemeId(
    val label: String,
    val shortLabel: String
) {
    NIGHTCORE("Blue Night", "Blue"),
    NORD_DARK("Nord Dark", "Nord D"),
    NORD_LIGHT("Nord Mist", "Nord L"),
    EVERFOREST("Forest", "Forest"),
    SAKURA_WASHI("Sakura Washi", "Sakura")
}





@Immutable
data class FocusGatePalette(
    val id: FocusGateThemeId,
    val isLight: Boolean,

    val bg0: Color,
    val bg1: Color,
    val bg2: Color,

    val surface: Color,
    val surfaceHigh: Color,
    val surfaceGlass: Color,

    val text: Color,
    val textMuted: Color,
    val textSubtle: Color,

    val border: Color,
    val borderStrong: Color,

    val gate: Color,
    val pass: Color,
    val security: Color,
    val profile: Color,

    val accent: Color,
    val info: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,

    val shadow: Color,
)


val LocalFocusGateThemeController = staticCompositionLocalOf<FocusGateThemeController?> {
    null
}

val LocalFocusGatePalette = staticCompositionLocalOf {
    focusGatePalette(FocusGateThemeId.NIGHTCORE)
}

fun focusGatePalette(id: FocusGateThemeId): FocusGatePalette {
    return when (id) {
        // Kept enum id NIGHTCORE for backwards compatibility with saved prefs.
        // Public identity is now Blue Night.
        FocusGateThemeId.NIGHTCORE -> FocusGatePalette(
            id = id,
            isLight = false,
            bg0 = Color(0xFF020814),
            bg1 = Color(0xFF071528),
            bg2 = Color(0xFF12345A),
            surface = Color(0xEA06111F),
            surfaceHigh = Color(0xF00A1A2E),
            surfaceGlass = Color(0xB80D2038),
            text = Color(0xFFF3FAFF),
            textMuted = Color(0xFFA9C6DC),
            textSubtle = Color(0xFF628199),
            border = Color(0x244E7EA1),
            borderStrong = Color(0x557DD3FC),
            gate = Color(0xFF7DD3FC),
            pass = Color(0xFFA7F3D0),
            security = Color(0xFFC4B5FD),
            profile = Color(0xFFFDE68A),
            accent = Color(0xFF38BDF8),
            info = Color(0xFF7DD3FC),
            success = Color(0xFFA7F3D0),
            warning = Color(0xFFFDE68A),
            danger = Color(0xFFFB7185),
            shadow = Color(0xD0020710)
        )

        FocusGateThemeId.NORD_DARK -> FocusGatePalette(
            id = id,
            isLight = false,
            bg0 = Color(0xFF202631),
            bg1 = Color(0xFF2E3440),
            bg2 = Color(0xFF4C566A),
            surface = Color(0xEA2B323D),
            surfaceHigh = Color(0xF0394250),
            surfaceGlass = Color(0xB8444E60),
            text = Color(0xFFECEFF4),
            textMuted = Color(0xFFD8DEE9),
            textSubtle = Color(0xFF91A7C0),
            border = Color(0x334C566A),
            borderStrong = Color(0x6681A1C1),
            gate = Color(0xFF88C0D0),
            pass = Color(0xFFA3BE8C),
            security = Color(0xFFB48EAD),
            profile = Color(0xFFEBCB8B),
            accent = Color(0xFF8FBCBB),
            info = Color(0xFF81A1C1),
            success = Color(0xFFA3BE8C),
            warning = Color(0xFFEBCB8B),
            danger = Color(0xFFBF616A),
            shadow = Color(0xAA151A22)
        )

        FocusGateThemeId.NORD_LIGHT -> FocusGatePalette(
            id = id,
            isLight = true,
            bg0 = Color(0xFFDDE7F0),
            bg1 = Color(0xFFEAF1F7),
            bg2 = Color(0xFFC9D9E8),
            surface = Color(0xF4F5F9FC),
            surfaceHigh = Color(0xFFFFFFFF),
            surfaceGlass = Color(0xDDE3EDF5),
            text = Color(0xFF253140),
            textMuted = Color(0xFF536577),
            textSubtle = Color(0xFF8293A4),
            border = Color(0x4A8BA2B8),
            borderStrong = Color(0x667AA0BD),
            gate = Color(0xFF4F8EA3),
            pass = Color(0xFF5F8A62),
            security = Color(0xFF8C73A4),
            profile = Color(0xFF4F8EA3),
            accent = Color(0xFF6DA6BF),
            info = Color(0xFF5E81AC),
            success = Color(0xFF5F8A62),
            warning = Color(0xFFA8792C),
            danger = Color(0xFFB44B55),
            shadow = Color(0x2F2E3440)
        )

        FocusGateThemeId.EVERFOREST -> FocusGatePalette(
            id = id,
            isLight = false,
            bg0 = Color(0xFF232A2E),
            bg1 = Color(0xFF2D353B),
            bg2 = Color(0xFF343F44),
            surface = Color(0xEA2D353B),
            surfaceHigh = Color(0xF03D484D),
            surfaceGlass = Color(0xB8343F44),
            text = Color(0xFFD3C6AA),
            textMuted = Color(0xFFA7C080),
            textSubtle = Color(0xFF9DA9A0),
            border = Color(0x3D7A8478),
            borderStrong = Color(0x6683C092),
            gate = Color(0xFF7FBBB3),
            pass = Color(0xFFA7C080),
            security = Color(0xFFD699B6),
            profile = Color(0xFFDBBC7F),
            accent = Color(0xFF83C092),
            info = Color(0xFF7FBBB3),
            success = Color(0xFFA7C080),
            warning = Color(0xFFDBBC7F),
            danger = Color(0xFFE67E80),
            shadow = Color(0xD0232A2E)
        )

        FocusGateThemeId.SAKURA_WASHI -> FocusGatePalette(
            id = id,
            isLight = true,
            bg0 = Color(0xFFE7D7BC),
            bg1 = Color(0xFFF3E8D3),
            bg2 = Color(0xFFD7C09E),
            surface = Color(0xF5F8EEDC),
            surfaceHigh = Color(0xFFFFF9ED),
            surfaceGlass = Color(0xE6EADBC3),
            text = Color(0xFF302A27),
            textMuted = Color(0xFF6F6259),
            textSubtle = Color(0xFF8A7568),
            border = Color(0x5CBDA98D),
            borderStrong = Color(0x999C8063),
            gate = Color(0xFF596A70),
            pass = Color(0xFF66784F),
            security = Color(0xFFB66F7C),
            profile = Color(0xFFAA513F),
            accent = Color(0xFFC87584),
            info = Color(0xFF596F78),
            success = Color(0xFF66784F),
            warning = Color(0xFFA76D2F),
            danger = Color(0xFFA43E48),
            shadow = Color(0x4A59473B)
        )
    }
}





@Composable
fun FocusGateThemeProvider(
    themeId: FocusGateThemeId,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalFocusGatePalette provides focusGatePalette(themeId),
        content = content
    )
}

object FocusGateThemeStore {
    private const val PREFS = "focusgate_theme"
    private const val KEY_CURRENT = "current_theme"
    private const val KEY_RECENTS = "recent_themes"

    fun readCurrent(context: Context): FocusGateThemeId {
        val raw = context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CURRENT, FocusGateThemeId.NIGHTCORE.name)

        return FocusGateThemeId.entries.firstOrNull { it.name == raw }
            ?: FocusGateThemeId.NIGHTCORE
    }

    fun writeCurrent(context: Context, themeId: FocusGateThemeId) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val currentRecents = readRecents(context)
            .filterNot { it == themeId }
            .take(3)

        val newRecents = listOf(themeId) + currentRecents

        prefs.edit()
            .putString(KEY_CURRENT, themeId.name)
            .putString(KEY_RECENTS, newRecents.joinToString(",") { it.name })
            .apply()
    }

    fun readRecents(context: Context): List<FocusGateThemeId> {
        val raw = context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_RECENTS, "")
            .orEmpty()

        return raw.split(",")
            .mapNotNull { item ->
                FocusGateThemeId.entries.firstOrNull { it.name == item }
            }
            .distinct()
            .take(3)
    }
}

class FocusGateThemeController internal constructor(
    private val context: Context,
    private val state: androidx.compose.runtime.MutableState<FocusGateThemeId>
) {
    val current: State<FocusGateThemeId> = state

    val palette: FocusGatePalette
        get() = focusGatePalette(state.value)

    fun setTheme(themeId: FocusGateThemeId) {
        state.value = themeId
        FocusGateThemeStore.writeCurrent(context, themeId)
    }

    fun recentThemes(): List<FocusGateThemeId> {
        return FocusGateThemeStore.readRecents(context)
    }
}

@Composable
fun rememberFocusGateThemeController(): FocusGateThemeController {
    val context = LocalContext.current
    val themeState = remember {
        mutableStateOf(FocusGateThemeStore.readCurrent(context))
    }

    return remember(context) {
        FocusGateThemeController(context, themeState)
    }
}

fun ComponentActivity.setFocusGateContent(
    content: @Composable () -> Unit
) {
    setContent {
        val fgThemeController = rememberFocusGateThemeController()

        CompositionLocalProvider(
            LocalFocusGateThemeController provides fgThemeController
        ) {
            FocusGateThemeProvider(
                themeId = fgThemeController.current.value
            ) {
                NarrativeAmbientProvider {
                    Box(Modifier.fillMaxSize()) {
                        content()
                        NarrativeAmbientOverlay(Modifier.matchParentSize())
                    }
                }
            }
        }
    }
}
