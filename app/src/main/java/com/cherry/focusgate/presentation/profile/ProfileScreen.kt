package com.cherry.focusgate.presentation.profile

import com.cherry.focusgate.*
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.data.ProfileSnapshot
import com.cherry.focusgate.core.storage.AuthStore
import android.content.Intent
import android.app.Activity
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.Crossfade
import coil.imageLoader
import coil.request.ImageRequest
import coil.compose.AsyncImage
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.CornerRadius

internal fun profileAccentV61(fg: FocusGatePalette): Color {
    return when (fg.id) {
        FocusGateThemeId.NIGHTCORE -> fg.gate
        FocusGateThemeId.NORD_DARK -> fg.info
        FocusGateThemeId.NORD_LIGHT -> fg.gate
        FocusGateThemeId.EVERFOREST -> fg.accent
        FocusGateThemeId.SAKURA_WASHI -> fg.profile
    }
}

internal fun profileTabSelectionColorsV66(fg: FocusGatePalette): List<Color> =
    if (fg.id == FocusGateThemeId.SAKURA_WASHI) {
        listOf(fg.profile, Color(0xFFC46F68), fg.security)
    } else {
        listOf(profileAccentV61(fg), fg.info, profileAccentV61(fg))
    }

private fun profileModeToneV61(
    mode: String,
    fg: FocusGatePalette
): Color {
    return when (mode) {
        "locked" -> fg.gate
        "pending" -> fg.security
        "open" -> fg.warning
        else -> fg.textMuted
    }
}

internal fun profileSurfaceV61(
    fg: FocusGatePalette,
    alpha: Float
): Color {
    return if (fg.isLight) {
        fg.surfaceHigh.copy(alpha = (alpha * 0.88f).coerceIn(0.18f, 0.94f))
    } else {
        fg.surface.copy(alpha = alpha.coerceIn(0.18f, 0.96f))
    }
}

internal fun profileGlassV61(
    fg: FocusGatePalette,
    alpha: Float
): Color {
    return if (fg.isLight) {
        fg.surface.copy(alpha = (alpha * 0.70f).coerceIn(0.08f, 0.80f))
    } else {
        fg.surfaceGlass.copy(alpha = alpha.coerceIn(0.08f, 0.84f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDashboard(
    viewModel: ProfileViewModel,
    close: () -> Unit,
    openEdit: () -> Unit
) {
    val fg = LocalFocusGatePalette.current

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val remoteState by viewModel.state.collectAsState()
    val tapScope = rememberCoroutineScope()
    var showAvatarSheet by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }
    var avatarSettling by remember { mutableStateOf(false) }
    val avatarBusy = remoteState.avatarBusy || avatarSettling
    var selectedTab by remember { mutableStateOf("Resumen") }
    var screenReveal by remember { mutableStateOf(false) }
    var tabsReady by remember { mutableStateOf(false) }

    val cachedProfile = remember { remoteState.profile }

    val loading = remoteState.loading
    val error = remoteState.error
    val profile = remoteState.profile
    var state by remember {
        mutableStateOf(
            cachedProfile?.remoteState ?: RemoteFocusState(
                ok = cachedProfile != null,
                mode = if (cachedProfile != null) "syncing" else "loading",
                categories = emptyList(),
                score = 0,
                title = if (cachedProfile != null) "Último perfil guardado" else "FocusGate",
                profile = cachedProfile?.displayName?.ifBlank { "—" } ?: "—"
            )
        )
    }

    fun loadProfile() {
        scope.launch {
            viewModel.refresh()
        }
    }

    fun selectAvatar(url: String) {
        scope.launch {
            val changed = viewModel.selectAvatar(url)

            if (changed) {
                // Precalienta la imagen para que el cambio no se sienta seco.
                context.imageLoader.enqueue(
                    buildAvatarImageRequest(
                        context = context,
                        avatarPath = url,
                        crossfade = false
                    )
                )

                avatarSettling = true
                delay(720L)
                avatarSettling = false
            } else {
                delay(350L)
            }
        }
    }


    val cropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) loadProfile()
    }

    val editLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        loadProfile()
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showAvatarSheet = false
            cropLauncher.launch(
                Intent(context, AvatarCropActivity::class.java).apply {
                    putExtra("avatar_uri", uri.toString())
                }
            )
            (context as? Activity)?.overridePendingTransition(
                com.cherry.focusgate.R.anim.avatar_studio_enter,
                com.cherry.focusgate.R.anim.profile_studio_hold
            )
        }
    }


    LaunchedEffect(Unit) {
        delay(70L)
        screenReveal = true
        loadProfile()

        // El contenido de tabs entra al final, no peleando con el panel de tabs.
        delay(1500L)
        tabsReady = true
    }

    LaunchedEffect(remoteState.profile?.remoteState) {
        remoteState.profile?.remoteState?.let { state = it }
    }

    val username = profile?.username?.takeIf { it.isNotBlank() }
        ?: AuthStore.username()
        ?: "usuario"
    val preferredName = profile?.preferredName?.takeIf { it.isNotBlank() }
        ?: username
    val pronouns = profile?.pronouns?.takeIf { it.isNotBlank() } ?: "Sin pronombres"
    val note = profile?.note?.takeIf { it.isNotBlank() }
        ?: "Tu atención vale demasiado para dejarla en piloto automático."
    val avatarPath = profile?.avatar

    val role = profile?.role?.takeIf { it.isNotBlank() } ?: AuthStore.role()
    val initial = preferredName.firstOrNull()?.uppercaseChar()?.toString() ?: "◇"

    val score = state.score.coerceIn(0, 100)
    val scoreLabel = when {
        state.mode == "syncing" -> "Sincronizando cabina"
        state.mode == "loading" -> "Preparando cabina"
        score >= 95 -> "Comandante de la compuerta"
        score >= 80 -> "Guardia de atención"
        score >= 60 -> "En recuperación"
        else -> "Estado por confirmar"
    }

    val stateMessage = when (state.mode) {
        "locked" -> "FocusGate está cerrado. Tu atención está protegida."
        "pending" -> "Hay una apertura pendiente. Respira antes de cruzar."
        "open" -> "La compuerta está abierta. Usa el tiempo con intención."
        "offline" -> "Sin conexión. El sistema local sigue siendo tu ancla."
        "loading" -> "Cargando estado de la cabina…"
        "syncing" -> "Mostrando datos locales mientras FocusGate sincroniza."
        else -> "Estado actual: ${state.mode.uppercase()}"
    }

    val modeColor = when (state.mode) {
        "locked" -> profileAccentV61(fg)
        "pending" -> fg.security
        "open" -> fg.warning
        else -> fg.textMuted
    }

    val bg = Brush.radialGradient(
        colors = listOf(
            fg.bg2,
            fg.bg1,
            fg.bg0
        )
    )

    val profileScrollState = rememberScrollState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
    ) {
        AmbientMotionLayer()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(profileScrollState)
                .padding(horizontal = 22.dp, vertical = 22.dp)
        ) {
            ProfileTopBar(
                close = close,
                openOptions = {
                    showProfileMenu = true
                }
            )
            Spacer(Modifier.height(18.dp))

            ProfileReveal(
                visible = screenReveal,
                delayMs = 0,
                variant = "hero"
            ) {
                IdentityHeroCard(
                    initial = initial,
                    avatarPath = avatarPath,
                    displayName = preferredName,
                    preferredName = "@$username",
                    pronouns = pronouns,
                    role = role,
                    identityPhrase = note,
                    scrollMotion = 0f,
                    openAvatarPicker = { showAvatarSheet = true }
                )
            }

            Spacer(Modifier.height(18.dp))

            ProfileReveal(
                visible = screenReveal,
                delayMs = 420,
                variant = "settle"
            ) {
                TodayFocusCard(
                    score = score,
                    scoreLabel = scoreLabel,
                    mode = state.mode,
                    modeColor = modeColor,
                    stateMessage = stateMessage,
                    title = state.title
                )
            }

            Spacer(Modifier.height(18.dp))

            ProfileReveal(
                visible = screenReveal,
                delayMs = 950,
                variant = "rise"
            ) {
                ProfileTabs(
                    selected = selectedTab,
                    select = { selectedTab = it }
                )
            }

            Spacer(Modifier.height(16.dp))

            ProfileReveal(
                visible = tabsReady,
                delayMs = 0,
                variant = "content"
            ) {
            AnimatedContent(
                targetState = selectedTab,
                label = "profile-tab-horizontal",
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                transitionSpec = {
                    val tabs = listOf("Resumen", "Identidad", "Historial")
                    val initialIndex = tabs.indexOf(initialState).coerceAtLeast(0)
                    val targetIndex = tabs.indexOf(targetState).coerceAtLeast(0)
                    val direction = if (targetIndex >= initialIndex) 1 else -1

                    (
                        fadeIn(animationSpec = tween(420)) +
                            slideInHorizontally(animationSpec = tween(520)) { fullWidth ->
                                fullWidth / 5 * direction
                            }
                    ) togetherWith (
                        fadeOut(animationSpec = tween(260)) +
                            slideOutHorizontally(animationSpec = tween(320)) { fullWidth ->
                                -fullWidth / 6 * direction
                            }
                    )
                }
            ) { tab ->
                when (tab) {
                    "Resumen" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                QuestCard(mode = state.mode, score = score)

                                Spacer(Modifier.height(18.dp))

                                BadgeDeck(role = role, mode = state.mode, score = score)
                            }
                        }
                    }

                    "Identidad" -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                IdentityNotesCard(
                                    pronouns = pronouns,
                                    note = note,
                                    openEdit = {
                                        editLauncher.launch(Intent(context, EditProfileActivity::class.java))
                                        (context as? Activity)?.overridePendingTransition(
                                            com.cherry.focusgate.R.anim.avatar_studio_enter,
                                            com.cherry.focusgate.R.anim.profile_studio_hold
                                        )
                                    }
                                )
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize()
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                HistoryCard(
                                    mode = state.mode,
                                    score = score,
                                    avatarPath = avatarPath
                                )
                            }
                        }
                    }
                }
            }

            }

            if (showProfileMenu) {
                ProfileMenuSheet(
                    close = { showProfileMenu = false },
                    editProfile = {
                        showProfileMenu = false
                        editLauncher.launch(Intent(context, EditProfileActivity::class.java))
                        (context as? Activity)?.overridePendingTransition(
                            com.cherry.focusgate.R.anim.avatar_studio_enter,
                            com.cherry.focusgate.R.anim.profile_studio_hold
                        )
                    },
                    changeAvatar = {
                        showProfileMenu = false
                        showAvatarSheet = true
                    },
                    openSecurity = {
                        showProfileMenu = false
                        context.startActivity(Intent(context, AccountSecurityActivity::class.java))
                        (context as? Activity)?.overridePendingTransition(
                            com.cherry.focusgate.R.anim.avatar_studio_enter,
                            com.cherry.focusgate.R.anim.profile_studio_hold
                        )
                    },
                    logout = {
                        showProfileMenu = false
                        context.focusGateContainer.authRepository.clearSession()
                        context.startActivity(Intent(context, LoginActivity::class.java))
                        close()
                    }
                )
            }

            if (showAvatarSheet) {
                AvatarPickerSheet(
                    profile = profile,
                    selectedAvatar = avatarPath,
                    avatarBusy = avatarBusy,
                    selectAvatar = { url ->
                        showAvatarSheet = false
                        selectAvatar(url)
                    },
                    addAvatar = {
                        avatarPicker.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },
                    close = {
                        showAvatarSheet = false
                    }
                )
            }

            if (error != null) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = error ?: "",
                    color = fg.danger,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(Modifier.height(12.dp))

                ProfileRetryInstrument { loadProfile() }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ProfileRetryInstrument(retry:()->Unit){
    val fg=LocalFocusGatePalette.current;val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val reconnect=remember{Animatable(0f)}
    Row(Modifier.height(50.dp).graphicsLayer{scaleX=if(held).94f else 1f;scaleY=if(held).94f else 1f}.clip(RoundedCornerShape(18.dp)).background(profileGlassV61(fg,.58f)).border(1.dp,fg.danger.copy(alpha=.30f+reconnect.value*.55f),RoundedCornerShape(18.dp)).clickable(interactionSource=interaction,indication=null){scope.launch{reconnect.snapTo(0f);reconnect.animateTo(1f,tween(430,easing=FastOutSlowInEasing));reconnect.animateTo(0f,tween(240))};scope.launch{delay(460);retry()}}.padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically){
        Canvas(Modifier.size(24.dp)){val sw=1.8.dp.toPx();val gap=size.width*(.20f-.17f*reconnect.value);drawArc(fg.danger,55f,210f,false,Offset(gap,size.height*.17f),Size(size.width*.46f,size.height*.66f),style=Stroke(sw,cap=StrokeCap.Round));drawArc(fg.danger,235f,210f,false,Offset(size.width*.54f-gap,size.height*.17f),Size(size.width*.46f,size.height*.66f),style=Stroke(sw,cap=StrokeCap.Round));drawCircle(fg.danger.copy(alpha=reconnect.value),2.7.dp.toPx(),center)}
        Spacer(Modifier.width(9.dp));Text("Reconectar perfil",color=fg.danger,fontWeight=FontWeight.Black)
    }
}


@Composable
fun AmbientMotionLayer() {
    val fg = LocalFocusGatePalette.current

    val infinite = rememberInfiniteTransition(label = "ambient-motion")

    val driftA by infinite.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient-drift-a"
    )

    val driftB by infinite.animateFloat(
        initialValue = 16f,
        targetValue = -16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient-drift-b"
    )

    val pulse by infinite.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient-pulse"
    )

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f
            }
    ) {
        drawCircle(
            color = profileAccentV61(fg).copy(alpha = 0.055f * pulse),
            radius = size.minDimension * 0.58f,
            center = Offset(
                x = size.width * 0.18f + driftA,
                y = size.height * 0.08f + driftB
            )
        )

        drawCircle(
            color = fg.security.copy(alpha = 0.045f * pulse),
            radius = size.minDimension * 0.48f,
            center = Offset(
                x = size.width * 0.90f + driftB,
                y = size.height * 0.28f + driftA
            )
        )

        drawCircle(
            color = fg.warning.copy(alpha = 0.030f * pulse),
            radius = size.minDimension * 0.36f,
            center = Offset(
                x = size.width * 0.50f,
                y = size.height * 0.92f + driftA
            )
        )
    }
}

@Composable
fun ProfileReveal(
    visible: Boolean,
    delayMs: Long = 0L,
    variant: String = "rise",
    content: @Composable () -> Unit
) {
    var show by remember { mutableStateOf(false) }

    LaunchedEffect(visible, variant) {
        if (visible) {
            delay(delayMs)
            show = true
        } else {
            show = false
        }
    }

    val enter = when (variant) {
        "hero" -> fadeIn(animationSpec = tween(760)) +
            slideInVertically(animationSpec = tween(860)) { -it / 18 } +
            scaleIn(
                initialScale = 0.988f,
                animationSpec = tween(860)
            )

        "settle" -> fadeIn(animationSpec = tween(820)) +
            slideInVertically(animationSpec = tween(900)) { it / 20 } +
            scaleIn(
                initialScale = 0.985f,
                animationSpec = tween(900)
            )

        "content" -> fadeIn(animationSpec = tween(720)) +
            slideInVertically(animationSpec = tween(820)) { it / 16 } +
            scaleIn(
                initialScale = 0.990f,
                animationSpec = tween(820)
            )

        "left" -> fadeIn(animationSpec = tween(620)) +
            slideInHorizontally(animationSpec = tween(720)) { -it / 12 }

        "right" -> fadeIn(animationSpec = tween(620)) +
            slideInHorizontally(animationSpec = tween(720)) { it / 12 }

        else -> fadeIn(animationSpec = tween(720)) +
            slideInVertically(animationSpec = tween(820)) { it / 16 }
    }

    val exit = when (variant) {
        "left" -> fadeOut(animationSpec = tween(220)) +
            slideOutHorizontally(animationSpec = tween(240)) { -it / 16 }

        "right" -> fadeOut(animationSpec = tween(220)) +
            slideOutHorizontally(animationSpec = tween(240)) { it / 16 }

        "hero", "settle", "content" -> fadeOut(animationSpec = tween(240)) +
            scaleOut(
                targetScale = 0.995f,
                animationSpec = tween(260)
            )

        else -> fadeOut(animationSpec = tween(240)) +
            slideOutVertically(animationSpec = tween(260)) { it / 16 }
    }

    AnimatedVisibility(
        visible = show,
        enter = enter,
        exit = exit
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
        ) {
            content()
        }
    }
}


@Composable
fun ProfileTopBar(
    close: () -> Unit,
    openOptions: () -> Unit
) {
    val fg = LocalFocusGatePalette.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp),
        contentAlignment = Alignment.Center
    ) {
        IconCircleButton(
            kind = "back",
            onClick = close,
            modifier = Modifier.align(Alignment.CenterStart)
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Perfil",
                color = fg.text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )

            Text(
                text = "Cabina de identidad",
                color = profileAccentV61(fg),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }

        IconCircleButton(
            kind = "dots",
            onClick = openOptions,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}




@Composable
fun IconCircleButton(
    kind: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tapScope = rememberCoroutineScope()

    val activation = remember { Animatable(0f) }
    val frostPing = remember { Animatable(0f) }
    val backWake = remember { Animatable(0f) }

    LaunchedEffect(kind) {
        if (kind == "dots") {
            while (true) {
                delay(3000L)
                frostPing.snapTo(0f)
                frostPing.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
                frostPing.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                )
            }
        } else if (kind == "back") {
            while (true) {
                delay(4600L)
                backWake.snapTo(0f)
                backWake.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
                delay(180L)
                backWake.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
            }
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) if(kind=="dots")1.06f else .91f else 1f,
        animationSpec = tween(140),
        label = "icon-button-press-$kind"
    )

    val glowAlpha by animateFloatAsState(
        targetValue = if (pressed) 0.62f else if (kind == "dots") 0.24f else 0.15f,
        animationSpec = tween(180),
        label = "icon-button-glow-$kind"
    )

    Box(
        modifier = modifier
            .size(46.dp)
            .scale(pressScale * (1f + activation.value * if(kind=="dots").10f else .04f))
            .clip(CircleShape)
            .background(profileGlassV61(fg, 0.46f))
            .border(
                width = 1.dp,
                color = if (kind == "dots") profileAccentV61(fg).copy(alpha = 0.33f) else fg.borderStrong.copy(alpha = 0.13f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                tapScope.launch {
                    activation.snapTo(0f)
                    activation.animateTo(1f,tween(if(kind=="back")360 else 420,easing=FastOutSlowInEasing))
                    activation.animateTo(0f,tween(240,easing=FastOutSlowInEasing))
                }
                tapScope.launch { delay(if(kind=="back")390 else 450);onClick() }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .background(profileAccentV61(fg).copy(alpha = glowAlpha * 0.32f))
        )

        if (kind == "dots") {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = frostPing.value * 0.95f
                        scaleX = 0.84f + frostPing.value * 0.84f
                        scaleY = 0.84f + frostPing.value * 0.84f
                    }
            ) {
                drawCircle(
                    color = profileAccentV61(fg).copy(alpha = 0.33f),
                    radius = size.minDimension * 0.34f,
                    style = Stroke(width = size.minDimension * 0.040f)
                )
            }
        }

        if (kind == "back") {
            Canvas(Modifier.matchParentSize()) {
                drawArc(
                    color = profileAccentV61(fg).copy(alpha = backWake.value * 0.46f),
                    startAngle = 118f,
                    sweepAngle = 245f * backWake.value,
                    useCenter = false,
                    topLeft = Offset(size.width*.17f,size.height*.17f),
                    size = Size(size.width*.66f,size.height*.66f),
                    style = Stroke(1.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        if(kind=="dots") Canvas(Modifier.size(25.dp)) {
            repeat(3){i->val spread=activation.value*size.height*.12f;val y=size.height*(.30f+i*.20f)+(i-1)*spread;drawCircle(fg.text.copy(alpha=.84f+activation.value*.16f),size.minDimension*(.075f+activation.value*.025f),Offset(center.x,y))}
            if(activation.value>.15f)drawArc(profileAccentV61(fg).copy(alpha=activation.value*.72f),-90f,300f*activation.value,false,style=Stroke(1.5.dp.toPx(),cap=StrokeCap.Round))
        } else LineIcon(
            kind = kind,color = fg.text,modifier = Modifier.size(22.dp).graphicsLayer {
                translationX = -backWake.value*3.5f-activation.value*8f
                rotationZ = -activation.value*5f
            })
    }
}






@Composable
fun TodayFocusCard(
    score: Int,
    scoreLabel: String,
    mode: String,
    modeColor: Color,
    stateMessage: String,
    title: String
) {
    val fg = LocalFocusGatePalette.current

    Card(
        colors = CardDefaults.cardColors(containerColor = profileSurfaceV61(fg, 0.66f)),
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    label = "Focus Score",
                    value = "$score",
                    detail = scoreLabel,
                    accent = profileAccentV61(fg),
                    modifier = Modifier.weight(1f)
                )

                StatTile(
                    label = "Estado",
                    value = mode.uppercase(),
                    detail = title,
                    accent = modeColor,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))

            LinearProgressIndicator(
                progress = { score / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = modeColor,
                trackColor = fg.border
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = stateMessage,
                color = fg.textMuted,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    detail: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current

    Card(
        colors = CardDefaults.cardColors(containerColor = profileSurfaceV61(fg, 0.82f)),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.border(
            width = 1.dp,
            color = fg.border.copy(alpha = 0.13f),
            shape = RoundedCornerShape(24.dp)
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = label,
                color = accent,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = value,
                color = fg.text,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = detail,
                color = fg.textMuted,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2
            )
        }
    }
}

@Composable
fun ProfileTabs(
    selected: String,
    select: (String) -> Unit
) {
    val fg = LocalFocusGatePalette.current

    val tabs = listOf("Resumen", "Identidad", "Historial")
    val selectedIndex = tabs.indexOf(selected).coerceAtLeast(0)

    Card(
        colors = CardDefaults.cardColors(containerColor = profileGlassV61(fg, 0.40f)),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
                .height(46.dp)
        ) {
            val gap = 6.dp
            val tabWidth = (maxWidth - (gap * 2)) / 3
            val targetX = (tabWidth + gap) * selectedIndex

            val liquidX by animateDpAsState(
                targetValue = targetX,
                animationSpec = tween(460),
                label = "profile-tabs-liquid-x"
            )

            Box(
                modifier = Modifier
                    .offset(x = liquidX)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = profileTabSelectionColorsV66(fg)
                        )
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(gap)
            ) {
                tabs.forEach { tab ->
                    val active = selected == tab
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.965f else 1f,
                        animationSpec = tween(140),
                        label = "tab-press-$tab"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .scale(pressScale)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { select(tab) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            color = if (active) {
                                if (fg.id == FocusGateThemeId.SAKURA_WASHI) fg.surfaceHigh else fg.bg0
                            } else fg.textMuted,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun IdentityNotesCard(
    pronouns: String,
    note: String,
    openEdit: () -> Unit
) {
    val fg = LocalFocusGatePalette.current

    Card(
        colors = CardDefaults.cardColors(containerColor = profileSurfaceV61(fg, 0.66f)),
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Identidad",
                        color = fg.security,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black
                    )

                    Text(
                        text = "Tu manifiesto de atención",
                        color = fg.textSubtle,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconCircleButton(
                    kind = "edit",
                    onClick = openEdit
                )
            }

            Spacer(Modifier.height(18.dp))

            IdentityTextBlock(
                title = "Pronombres",
                body = pronouns
            )

            Spacer(Modifier.height(14.dp))

            IdentityTextBlock(
                title = "Nota",
                body = note
            )
        }
    }
}

@Composable
fun IdentityTextBlock(
    title: String,
    body: String
) {
    val fg = LocalFocusGatePalette.current

    Column {
        Text(
            text = title,
            color = profileAccentV61(fg),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = body,
            color = fg.text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun HistoryCard(
    mode: String,
    score: Int,
    avatarPath: String?
) {
    val fg = LocalFocusGatePalette.current

    val stateLabel = when (mode) {
        "locked" -> "Sello activo"
        "pending" -> "Pass en espera"
        "open" -> "Ventana abierta"
        else -> "Estado no sincronizado"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = profileSurfaceV61(fg, 0.66f)),
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, fg.border.copy(alpha = 0.16f), RoundedCornerShape(30.dp))
    ) {
        Column(Modifier.padding(22.dp)) {
            Text(
                text = "Registro operativo",
                color = fg.warning,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black
            )

            Spacer(Modifier.height(12.dp))

            TimelineRow(
                kind = "lock",
                title = "Estado actual",
                detail = stateLabel
            )

            TimelineRow(
                kind = "gate",
                title = "Score de enfoque",
                detail = "$score/100"
            )

            TimelineRow(
                kind = "camera",
                title = "Identidad visual",
                detail = avatarPath ?: "Sin avatar configurado"
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Snapshot local de tu cabina. El registro histórico real puede conectarse después sin fingir datos.",
                color = fg.textSubtle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}



@Composable
fun TimelineRow(
    kind: String,
    title: String,
    detail: String
) {
    val fg = LocalFocusGatePalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(profileSurfaceV61(fg, 0.82f))
                .border(1.dp, fg.border.copy(alpha = 0.13f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            LineIcon(
                kind = kind,
                color = profileAccentV61(fg),
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = fg.text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = detail,
                color = fg.textMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
    }
}





@Composable
fun BadgeDeck(role: String, mode: String, score: Int) {
    val fg = LocalFocusGatePalette.current

    val modeTitle = when (mode) {
        "locked" -> "Sellado"
        "pending" -> "En espera"
        "open" -> "Abierto"
        else -> "Offline"
    }

    val scoreTitle = when {
        score >= 90 -> "Alto control"
        score >= 70 -> "Estable"
        score >= 45 -> "Frágil"
        else -> "Recuperación"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = profileGlassV61(fg, 0.53f)),
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, fg.border.copy(alpha = 0.14f), RoundedCornerShape(30.dp))
    ) {
        Column(Modifier.padding(22.dp)) {
            Text(
                text = "Credenciales",
                color = fg.warning,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black
            )

            Spacer(Modifier.height(12.dp))

            Row(Modifier.fillMaxWidth()) {
                BadgeTile(
                    kind = "shield",
                    title = role.uppercase(),
                    subtitle = "rol activo",
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                BadgeTile(
                    kind = if (mode == "locked") "lock" else "bolt",
                    title = modeTitle,
                    subtitle = "estado gate",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(Modifier.fillMaxWidth()) {
                BadgeTile(
                    kind = if (score >= 70) "gate" else "seed",
                    title = scoreTitle,
                    subtitle = "$score/100",
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                BadgeTile(
                    kind = "camera",
                    title = "Identidad",
                    subtitle = "perfil local",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}



@Composable
fun BadgeTile(
    kind: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current

    Card(
        colors = CardDefaults.cardColors(containerColor = profileSurfaceV61(fg, 0.82f)),
        shape = RoundedCornerShape(22.dp),
        modifier = modifier.border(1.dp, fg.border.copy(alpha = 0.13f), RoundedCornerShape(22.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            LineIcon(
                kind = kind,
                color = profileAccentV61(fg),
                modifier = Modifier.size(34.dp)
            )

            Spacer(Modifier.height(10.dp))

            Text(
                text = title,
                color = fg.text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )

            Text(
                text = subtitle,
                color = fg.textMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1
            )
        }
    }
}



@Composable
fun QuestCard(mode: String, score: Int) {
    val fg = LocalFocusGatePalette.current

    val movementTitle = when (mode) {
        "locked" -> "Mantén el sello"
        "pending" -> "Prepara la intención"
        "open" -> "Usa el pass y sal"
        else -> "Revisa la sincronización"
    }

    val movementText = when (mode) {
        "locked" -> "Tu cabina está cerrada. No pidas un pass si no hay una tarea concreta."
        "pending" -> "Antes de que abra, decide exactamente qué vas a hacer y cuánto tiempo necesitas."
        "open" -> "Haz solo la tarea que justificó el pass. Cierra antes de extenderlo por impulso."
        else -> "Confirma conexión con FocusGate antes de tomar decisiones de bloqueo o pass."
    }

    val signal = when {
        score >= 90 -> "Control alto"
        score >= 70 -> "Ritmo estable"
        score >= 45 -> "Atención frágil"
        else -> "Modo recuperación"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = profileSurfaceV61(fg, 0.66f)),
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, fg.border.copy(alpha = 0.16f), RoundedCornerShape(30.dp))
    ) {
        Column(Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Siguiente movimiento",
                        color = fg.info,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = movementTitle,
                        color = fg.text,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black
                    )
                }

                Pill(
                    text = signal,
                    color = profileModeToneV61(mode, fg),
                    bg = profileModeToneV61(mode, fg).copy(alpha = if (fg.isLight) 0.12f else 0.16f)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = movementText,
                color = fg.textMuted,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Regla: intención clara antes de abrir cualquier ventana.",
                color = fg.textSubtle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}



@Composable
fun Pill(text: String, color: Color, bg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black
        )
    }
}



fun mobileAvatarUrl(path: String): String {
    val safePath = path.trim()
    return FocusGateConfig.API_BASE +
        "/api/mobile/avatar?path=" +
        java.net.URLEncoder.encode(safePath, "UTF-8")
}

fun avatarCacheKey(path: String): String {
    return "focusgate-profile-avatar:" + path.trim()
}

fun buildAvatarImageRequest(
    context: android.content.Context,
    avatarPath: String,
    crossfade: Boolean
): ImageRequest {
    val key = avatarCacheKey(avatarPath)

    val localFile = ProfileCacheStore.cachedAvatarFileOrNull(context, avatarPath)

    return ImageRequest.Builder(context)
        .data(localFile ?: mobileAvatarUrl(avatarPath))
        .memoryCacheKey(key)
        .diskCacheKey(key)
        .placeholderMemoryCacheKey(key)
        .crossfade(crossfade)
        .build()
}


@Composable
fun LineIcon(kind: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round)

        when (kind) {
            "chevron" -> {
                drawLine(color, Offset(w * 0.38f, h * 0.25f), Offset(w * 0.62f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.62f, h * 0.50f), Offset(w * 0.38f, h * 0.75f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "logout" -> {
                drawLine(color, Offset(w * 0.18f, h * 0.22f), Offset(w * 0.18f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.22f), Offset(w * 0.48f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.78f), Offset(w * 0.48f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.68f, h * 0.35f), Offset(w * 0.82f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.68f, h * 0.65f), Offset(w * 0.82f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "back" -> {
                drawLine(color, Offset(w * 0.65f, h * 0.20f), Offset(w * 0.35f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.35f, h * 0.50f), Offset(w * 0.65f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "dots" -> {
                drawCircle(color, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.25f))
                drawCircle(color, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(color, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.75f))
            }

            "camera" -> {
                // Cámara compacta: cuerpo más claro y lente centrado.
                drawLine(color, Offset(w * 0.30f, h * 0.32f), Offset(w * 0.40f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.40f, h * 0.22f), Offset(w * 0.60f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.60f, h * 0.22f), Offset(w * 0.70f, h * 0.32f), strokeWidth = stroke.width, cap = StrokeCap.Round)

                drawLine(color, Offset(w * 0.18f, h * 0.36f), Offset(w * 0.82f, h * 0.36f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.36f), Offset(w * 0.18f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.82f, h * 0.36f), Offset(w * 0.82f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.76f), Offset(w * 0.82f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)

                drawCircle(
                    color = color,
                    radius = w * 0.14f,
                    center = Offset(w * 0.50f, h * 0.56f),
                    style = stroke
                )
            }


            "edit" -> {
                drawLine(color, Offset(w * 0.28f, h * 0.72f), Offset(w * 0.72f, h * 0.28f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.62f, h * 0.20f), Offset(w * 0.80f, h * 0.38f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.24f, h * 0.78f), Offset(w * 0.39f, h * 0.73f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "check" -> {
                drawLine(color, Offset(w * 0.22f, h * 0.52f), Offset(w * 0.42f, h * 0.72f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.42f, h * 0.72f), Offset(w * 0.80f, h * 0.30f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "save" -> {
                drawRect(color, topLeft = Offset(w * 0.20f, h * 0.16f), size = Size(w * 0.60f, h * 0.68f), style = stroke)
                drawLine(color, Offset(w * 0.32f, h * 0.16f), Offset(w * 0.32f, h * 0.40f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.32f, h * 0.40f), Offset(w * 0.66f, h * 0.40f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(color, radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.66f), style = stroke)
            }

            "reframe" -> {
                drawLine(color, Offset(w * 0.20f, h * 0.38f), Offset(w * 0.20f, h * 0.20f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.20f, h * 0.20f), Offset(w * 0.38f, h * 0.20f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.62f, h * 0.20f), Offset(w * 0.80f, h * 0.20f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.80f, h * 0.20f), Offset(w * 0.80f, h * 0.38f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.20f, h * 0.62f), Offset(w * 0.20f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.20f, h * 0.80f), Offset(w * 0.38f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.62f, h * 0.80f), Offset(w * 0.80f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.80f, h * 0.80f), Offset(w * 0.80f, h * 0.62f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(color, w * 0.15f, Offset(w * 0.50f, h * 0.50f), style = stroke)
            }

            "plus" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.20f), Offset(w * 0.50f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.80f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "shield" -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.82f, h * 0.20f)
                    lineTo(w * 0.76f, h * 0.62f)
                    lineTo(w * 0.50f, h * 0.90f)
                    lineTo(w * 0.24f, h * 0.62f)
                    lineTo(w * 0.18f, h * 0.20f)
                    close()
                }
                drawPath(p, color, style = stroke)
                drawLine(color, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.47f, h * 0.60f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.47f, h * 0.60f), Offset(w * 0.66f, h * 0.38f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "gate" -> {
                drawLine(color, Offset(w * 0.18f, h * 0.80f), Offset(w * 0.82f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.25f, h * 0.80f), Offset(w * 0.25f, h * 0.25f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.75f, h * 0.80f), Offset(w * 0.75f, h * 0.25f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.25f, h * 0.25f), Offset(w * 0.75f, h * 0.25f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.50f, h * 0.25f), Offset(w * 0.50f, h * 0.80f), strokeWidth = stroke.width * 0.75f, cap = StrokeCap.Round)
            }

            "lock" -> {
                drawCircle(color, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.36f), style = stroke)
                drawLine(color, Offset(w * 0.25f, h * 0.50f), Offset(w * 0.75f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.25f, h * 0.50f), Offset(w * 0.25f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.75f, h * 0.50f), Offset(w * 0.75f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.25f, h * 0.82f), Offset(w * 0.75f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "bolt" -> {
                val p = Path().apply {
                    moveTo(w * 0.62f, h * 0.08f)
                    lineTo(w * 0.30f, h * 0.53f)
                    lineTo(w * 0.53f, h * 0.53f)
                    lineTo(w * 0.40f, h * 0.92f)
                    lineTo(w * 0.72f, h * 0.43f)
                    lineTo(w * 0.50f, h * 0.43f)
                    close()
                }
                drawPath(p, color, style = stroke)
            }

            "flame" -> {
                val p = Path().apply {
                    moveTo(w * 0.52f, h * 0.10f)
                    lineTo(w * 0.72f, h * 0.42f)
                    lineTo(w * 0.62f, h * 0.88f)
                    lineTo(w * 0.35f, h * 0.88f)
                    lineTo(w * 0.24f, h * 0.55f)
                    lineTo(w * 0.43f, h * 0.33f)
                    close()
                }
                drawPath(p, color, style = stroke)
            }

            else -> {
                drawCircle(color, radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.43f), style = stroke)
                drawLine(color, Offset(w * 0.50f, h * 0.70f), Offset(w * 0.50f, h * 0.92f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.50f, h * 0.78f), Offset(w * 0.68f, h * 0.66f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
    }
}
