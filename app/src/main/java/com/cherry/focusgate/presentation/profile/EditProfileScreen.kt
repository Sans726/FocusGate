package com.cherry.focusgate.presentation.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cherry.focusgate.FocusGatePalette
import com.cherry.focusgate.FocusGateThemeId
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.core.data.ProfileDraft
import com.cherry.focusgate.presentation.theme.SakuraWashiInfectionLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditProfileScreen(
    viewModel: EditProfileViewModel,
    exit: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val scope = rememberCoroutineScope()
    val state by viewModel.state.collectAsState()
    val draft = state.draft
    var revealed by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    var saveConfirmed by remember { mutableStateOf(false) }
    val exitAlpha by animateFloatAsState(
        targetValue = if (leaving) 0f else 1f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "edit-profile-exit-alpha"
    )
    val exitOffset by animateFloatAsState(
        targetValue = if (leaving) -14f else 0f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "edit-profile-exit-offset"
    )

    LaunchedEffect(Unit) {
        revealed = true
        viewModel.refresh()
    }

    val leave: () -> Unit = {
        leaving = true
        scope.launch {
            delay(260)
            exit()
        }
    }
    val requestExit: () -> Unit = {
        if (state.hasUnsavedChanges) confirmDiscard = true else leave()
    }
    val saveAndLeave: () -> Unit = {
        scope.launch {
            if (viewModel.save()) {
                saveConfirmed = true
                delay(720)
                revealed = false
                delay(360)
                exit()
            }
        }
    }

    BackHandler(enabled = !state.saving) { requestExit() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(editProfileBackground(fg))
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.fillMaxSize().graphicsLayer { alpha = 0.52f })
        EditProfileAmbient(fg)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = exitAlpha; translationY = exitOffset }
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            ProfileReveal(visible = revealed, variant = "hero") {
                EditProfileHeader(
                    enabled = !state.saving && !state.loading,
                    loading = state.loading,
                    error = state.error != null,
                    fg = fg,
                    requestExit = requestExit
                )
            }

            Spacer(Modifier.height(20.dp))

            ProfileReveal(visible = revealed, delayMs = 150, variant = "settle") {
                EditIdentityHero(
                    username = state.username,
                    avatar = state.avatar,
                    role = state.role,
                    draft = draft,
                    confirmed = saveConfirmed,
                    fg = fg
                )
            }

            Spacer(Modifier.height(16.dp))

            ProfileReveal(visible = revealed, delayMs = 480, variant = "content") {
                EditProfileSection(
                    eyebrow = "INSTRUMENTOS",
                    title = "Define cómo hablas aquí",
                    description = "Cada ajuste se conserva como borrador hasta que selles los cambios.",
                    icon = "identity",
                    fg = fg
                ) {
                    ProfileField(
                        label = "Nombre preferido",
                        hint = "Cómo quieres que FocusGate te llame",
                        value = draft.preferredName,
                        onChange = { viewModel.updateDraft(draft.copy(preferredName = it)) },
                        imeAction = ImeAction.Next,
                        icon = "preferred",
                        fg = fg
                    )
                    ProfileField(
                        label = "Pronombres",
                        hint = "Por ejemplo: ella, él, elle",
                        value = draft.pronouns,
                        onChange = { viewModel.updateDraft(draft.copy(pronouns = it)) },
                        imeAction = ImeAction.Next,
                        icon = "pronouns",
                        fg = fg
                    )
                    ProfileField(
                        label = "Nota",
                        hint = "Una nota breve sobre ti",
                        value = draft.note,
                        onChange = { viewModel.updateDraft(draft.copy(note = it)) },
                        imeAction = ImeAction.Done,
                        icon = "note",
                        singleLine = false,
                        fg = fg
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            ProfileReveal(visible = revealed, delayMs = 780, variant = "rise") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.error?.let {
                        EditProfileErrorSurface(
                            message = it,
                            fg = fg,
                            retry = {
                                if (state.hasUnsavedChanges) saveAndLeave()
                                else scope.launch { viewModel.refresh() }
                            }
                        )
                    }
                    EditProfileSaveDock(
                        enabled = !state.saving && !state.loading,
                        saving = state.saving,
                        confirmed = saveConfirmed,
                        fg = fg,
                        save = saveAndLeave
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }

        if (confirmDiscard) {
            DiscardChangesDialog(
                fg = fg,
                dismiss = { confirmDiscard = false },
                discard = {
                    confirmDiscard = false
                    leave()
                }
            )
        }
    }
}

@Composable
private fun EditProfileHeader(
    enabled: Boolean,
    loading: Boolean,
    error: Boolean,
    fg: FocusGatePalette,
    requestExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
            .height(62.dp),
        contentAlignment = Alignment.Center
    ) {
        IconCircleButton(
            kind = "back",
            onClick = { if (enabled) requestExit() },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "EDITAR PERFIL",
                color = fg.profile,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Afina tu identidad",
                color = fg.text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )
        }
        ProfileSyncMark(
            loading = loading,
            error = error,
            fg = fg,
            modifier = Modifier.align(Alignment.CenterEnd)
        )

    }
}

@Composable
private fun ProfileSyncMark(
    loading: Boolean,
    error: Boolean,
    fg: FocusGatePalette,
    modifier: Modifier = Modifier
) {
    var validationVisible by remember { mutableStateOf(false) }
    LaunchedEffect(loading, error) {
        if (!loading && !error) {
            validationVisible = true
            delay(1050)
            validationVisible = false
        }
    }
    val shown = loading || error || validationVisible
    val alpha by animateFloatAsState(if (shown) 1f else 0f, tween(360), label = "profile-sync-visibility")
    val motion = rememberInfiniteTransition(label = "profile-sync-motion")
    val rotation by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "profile-sync-rotation")
    val tone = when { error -> fg.danger; loading -> fg.profile; else -> fg.success }
    Box(
        modifier.size(42.dp).graphicsLayer { this.alpha = alpha }
            .clip(CircleShape).background(fg.surfaceGlass.copy(alpha = 0.68f))
            .border(1.dp, tone.copy(alpha = 0.38f), CircleShape)
            .semantics {
                contentDescription = when { error -> "Error al sincronizar perfil"; loading -> "Sincronizando perfil"; else -> "Perfil sincronizado" }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(21.dp).graphicsLayer { rotationZ = if (loading) rotation else 0f }) {
            val stroke = 1.9.dp.toPx()
            if (error) {
                drawLine(tone, Offset(size.width*.25f,size.height*.25f), Offset(size.width*.75f,size.height*.75f), stroke, StrokeCap.Round)
                drawLine(tone, Offset(size.width*.75f,size.height*.25f), Offset(size.width*.25f,size.height*.75f), stroke, StrokeCap.Round)
            } else if (loading) {
                drawArc(tone, -55f, 275f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                drawCircle(tone, 1.7.dp.toPx(), Offset(size.width*.82f,size.height*.30f))
            } else {
                drawLine(tone, Offset(size.width*.16f,size.height*.52f), Offset(size.width*.42f,size.height*.76f), stroke, StrokeCap.Round)
                drawLine(tone, Offset(size.width*.42f,size.height*.76f), Offset(size.width*.84f,size.height*.24f), stroke, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun EditIdentityHero(
    username: String,
    avatar: String?,
    role: String,
    draft: ProfileDraft,
    confirmed: Boolean,
    fg: FocusGatePalette
) {
    val accent = profileAccentV61(fg)
    val name = draft.preferredName.ifBlank { username.ifBlank { "Tu identidad" } }
    val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "◇"
    val seal by animateFloatAsState(if (confirmed) 1f else 0f, tween(560, easing = FastOutSlowInEasing), label = "identity-hero-seal")
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp))
            .background(profileSurfaceV61(fg, 0.72f))
            .border(1.dp, accent.copy(alpha = 0.24f + seal * 0.46f), RoundedCornerShape(34.dp))
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer { alpha = 0.92f })
        Canvas(Modifier.matchParentSize()) {
            drawCircle(accent.copy(alpha = 0.07f), size.width*.40f, Offset(size.width*.08f,size.height*.12f))
            if (seal > 0f) drawCircle(fg.success.copy(alpha = seal*.16f), size.width*.34f, center)
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                AvatarCircle(initial = initial, avatarPath = avatar, size = 94, editable = false)
                IdentitySealGlyph(confirmed = confirmed, tone = if (confirmed) fg.success else accent, fg = fg)
            }
            Spacer(Modifier.height(12.dp))
            Text(name, color = fg.text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, maxLines = 1)
            Text("@${username.ifBlank { "usuario" }}", color = accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IdentityChip(role.uppercase(), accent, fg)
                if (draft.pronouns.isNotBlank()) IdentityChip(draft.pronouns, accent, fg)
                IdentityChip(if (confirmed) "SELLADA" else "BORRADOR", if (confirmed) fg.success else fg.warning, fg)
            }
            if (draft.note.isNotBlank()) {
                Spacer(Modifier.height(13.dp))
                Text("“${draft.note}”", color = fg.textMuted, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
}

@Composable
private fun IdentityChip(text: String, tone: Color, fg: FocusGatePalette) {
    Text(
        text = text,
        color = tone,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Black,
        modifier = Modifier.clip(RoundedCornerShape(999.dp))
            .background(tone.copy(alpha = if (fg.isLight) 0.11f else 0.14f))
            .border(1.dp, tone.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    )
}

@Composable
private fun IdentitySealGlyph(confirmed: Boolean, tone: Color, fg: FocusGatePalette) {
    val settle by animateFloatAsState(if (confirmed) 1f else 0f, spring(dampingRatio = .68f), label = "identity-seal-settle")
    Box(
        Modifier.size(34.dp).graphicsLayer { scaleX = .88f + settle*.12f; scaleY = .88f + settle*.12f }
            .clip(CircleShape).background(profileSurfaceV61(fg, .94f)).border(1.dp, tone.copy(alpha=.56f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(19.dp)) {
            val stroke = 1.8.dp.toPx()
            if (confirmed) {
                drawLine(tone, Offset(size.width*.15f,size.height*.52f), Offset(size.width*.42f,size.height*.76f), stroke, StrokeCap.Round)
                drawLine(tone, Offset(size.width*.42f,size.height*.76f), Offset(size.width*.84f,size.height*.24f), stroke, StrokeCap.Round)
            } else {
                repeat(3) { i ->
                    val angle = Math.toRadians((i*120-90).toDouble())
                    val c = Offset(center.x + kotlin.math.cos(angle).toFloat()*size.width*.27f, center.y + kotlin.math.sin(angle).toFloat()*size.height*.27f)
                    drawCircle(tone, size.minDimension*.075f, c)
                    drawLine(tone.copy(alpha=.52f), center, c, stroke*.55f, StrokeCap.Round)
                }
                drawCircle(tone, size.minDimension*.12f, center, style=Stroke(stroke))
            }
        }
    }
}

@Composable
private fun SaveAndExitIcon(
    enabled: Boolean,
    fg: FocusGatePalette,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val wake = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3600L)
            wake.snapTo(0f)
            wake.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
            wake.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (!enabled) 0.94f else if (pressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "edit-profile-exit-enabled"
    )

    Box(
        modifier = Modifier
            .size(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .clip(CircleShape)
            .background(fg.surfaceGlass.copy(alpha = if (fg.isLight) 0.78f else 0.62f))
            .border(1.dp, fg.profile.copy(alpha = 0.36f), CircleShape)
            .semantics { contentDescription = "Salir del editor" }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        LineIcon(
            kind = "back",
            color = fg.profile.copy(alpha = wake.value * 0.24f),
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { translationX = 4f - wake.value * 8f }
        )
        LineIcon(
            kind = "back",
            color = fg.profile,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { translationX = -wake.value * 4f }
        )
    }
}

@Composable
internal fun DiscardChangesDialog(
    fg: FocusGatePalette,
    dismiss: () -> Unit,
    discard: () -> Unit,
    title: String = "¿Salir sin guardar?",
    description: String = "Tus cambios todavía viven sólo en esta pantalla. Puedes seguir editando o descartarlos."
) {
    val reveal = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val motion = rememberInfiniteTransition(label = "discard-dialog-motion")
    val gate by motion.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "discard-dialog-gate"
    )
    LaunchedEffect(Unit) { reveal.animateTo(1f, spring(dampingRatio = 0.78f)) }
    fun closeThen(action: () -> Unit) {
        scope.launch {
            reveal.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            action()
        }
    }

    Dialog(
        onDismissRequest = { closeThen(dismiss) },
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    alpha = reveal.value
                    scaleX = 0.90f + reveal.value * 0.10f
                    scaleY = 0.90f + reveal.value * 0.10f
                    translationY = (1f - reveal.value) * 28f
                }
                .clip(RoundedCornerShape(32.dp))
                .background(editProfileBackground(fg))
                .border(1.dp, fg.profile.copy(alpha = 0.34f), RoundedCornerShape(32.dp))
                .padding(22.dp)
        ) {
            Canvas(Modifier.matchParentSize()) {
                drawCircle(
                    color = fg.profile.copy(alpha = 0.06f),
                    radius = size.width * 0.44f,
                    center = Offset(size.width * gate, size.height * 0.10f)
                )
            }
            Column {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(fg.profile.copy(alpha = 0.11f))
                        .border(1.dp, fg.profile.copy(alpha = 0.30f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.size(27.dp)) {
                        val stroke = 1.9.dp.toPx()
                        val gap = size.width * (0.08f + gate * 0.07f)
                        drawLine(fg.profile, Offset(center.x - gap, size.height * 0.16f), Offset(center.x - gap, size.height * 0.84f), stroke, StrokeCap.Round)
                        drawLine(fg.profile, Offset(center.x + gap, size.height * 0.16f), Offset(center.x + gap, size.height * 0.84f), stroke, StrokeCap.Round)
                        drawCircle(fg.danger, size.minDimension * 0.07f, Offset(size.width * 0.78f, size.height * 0.24f))
                    }
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = title,
                    color = fg.text,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = description,
                    color = fg.textMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(22.dp))
                DiscardDialogAction(
                    text = "Seguir editando",
                    kind = "return",
                    tone = fg.profile,
                    filled = true,
                    fg = fg,
                    onClick = { closeThen(dismiss) }
                )
                Spacer(Modifier.height(9.dp))
                DiscardDialogAction(
                    text = "Descartar cambios",
                    kind = "discard",
                    tone = fg.danger,
                    filled = false,
                    fg = fg,
                    onClick = { closeThen(discard) }
                )
            }
            SakuraWashiInfectionLayer(Modifier.matchParentSize())
        }
    }
}

@Composable
private fun DiscardDialogAction(
    text: String,
    kind: String,
    tone: Color,
    filled: Boolean,
    fg: FocusGatePalette,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scope=rememberCoroutineScope();val tap=remember{Animatable(0f)}
    val scale by animateFloatAsState(if (pressed) .94f else 1f, spring(dampingRatio=.62f), label="discard-action-$kind")
    Row(
        Modifier.fillMaxWidth().height(54.dp).graphicsLayer { scaleX=scale; scaleY=scale }
            .clip(RoundedCornerShape(18.dp))
            .background(if (filled) Brush.linearGradient(listOf(tone, fg.info.copy(alpha=.72f), tone)) else Brush.linearGradient(listOf(tone.copy(alpha=.08f),tone.copy(alpha=.12f))))
            .border(1.dp, if (filled) Color.White.copy(alpha=.24f) else tone.copy(alpha=.32f), RoundedCornerShape(18.dp))
            .clickable(interactionSource=interaction, indication=null){scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(390,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(220))};scope.launch{delay(420);onClick()}}.padding(horizontal=14.dp),
        verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.Center
    ) {
        Canvas(Modifier.size(23.dp).graphicsLayer{scaleX=1f+tap.value*.15f;scaleY=1f+tap.value*.15f;translationX=if(kind=="return")-tap.value*5f else 0f}) {
            val ink = if (filled && fg.isLight) Color.White else if (filled) fg.bg0 else tone
            val stroke=1.8.dp.toPx()
            if (kind=="return") {
                drawArc(ink, 35f, 285f, false, style=Stroke(stroke,cap=StrokeCap.Round))
                drawLine(ink,Offset(size.width*.18f,size.height*.42f),Offset(size.width*.18f,size.height*.72f),stroke,StrokeCap.Round)
                drawLine(ink,Offset(size.width*.18f,size.height*.42f),Offset(size.width*.46f,size.height*.45f),stroke,StrokeCap.Round)
            } else {
                val split=tap.value*size.width*.10f
                drawLine(ink,Offset(size.width*.28f-split,size.height*.24f),Offset(size.width*.72f-split,size.height*.76f),stroke,StrokeCap.Round)
                drawLine(ink,Offset(size.width*.72f+split,size.height*.24f),Offset(size.width*.28f+split,size.height*.76f),stroke,StrokeCap.Round)
            }
        }
        Spacer(Modifier.size(10.dp))
        Text(text, color=if(filled && fg.isLight) Color.White else if(filled) fg.bg0 else tone, fontWeight=FontWeight.Black)
    }
}

@Composable
private fun EditProfileSection(
    eyebrow: String,
    title: String,
    description: String,
    icon: String,
    fg: FocusGatePalette,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(profileSurfaceV61(fg, 0.72f))
            .border(1.dp, profileAccentV61(fg).copy(alpha = 0.22f), RoundedCornerShape(28.dp))
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            LivingProfileGlyph(
                kind = icon,
                tone = fg.profile,
                fg = fg,
                modifier = Modifier.padding(end = 12.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = eyebrow,
                    color = fg.profile,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = title,
                    color = fg.text,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = description,
                    color = fg.textMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun AccountHandleTile(username: String, fg: FocusGatePalette) {
    val handle = username.ifBlank { "usuario" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(fg.surface.copy(alpha = 0.34f))
            .border(1.dp, fg.border, RoundedCornerShape(18.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(fg.profile.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text("@", color = fg.profile, fontWeight = FontWeight.Black)
            }
            Column(Modifier.padding(start = 12.dp)) {
                Text(
                    text = "@$handle",
                    color = fg.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Usuario de cuenta · no editable aquí",
                    color = fg.textSubtle,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun LivingProfileGlyph(
    kind: String,
    tone: Color,
    fg: FocusGatePalette,
    modifier: Modifier = Modifier
) {
    val signature = remember { Animatable(0f) }
    LaunchedEffect(kind) {
        while (true) {
            delay(4100L)
            signature.snapTo(0f)
            signature.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
            delay(260L)
            signature.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(fg.surfaceHigh.copy(alpha = if (fg.isLight) 0.72f else 0.54f))
            .border(1.dp, tone.copy(alpha = 0.34f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 1.45.dp.toPx()
            repeat(3) { index ->
                val angle = Math.toRadians((index * 120 - 90).toDouble())
                val distance = size.minDimension * (.24f - signature.value*.055f)
                val point = Offset(
                    center.x + kotlin.math.cos(angle).toFloat()*distance,
                    center.y + kotlin.math.sin(angle).toFloat()*distance
                )
                drawLine(tone.copy(alpha=.38f + signature.value*.34f), center, point, stroke*.65f, StrokeCap.Round)
                drawCircle(tone, size.minDimension*.055f, point)
            }
            drawCircle(tone, size.minDimension*(.10f + signature.value*.025f), center, style=Stroke(stroke))
        }
    }
}

@Composable
private fun MiniProfileGlyph(
    kind: String,
    color: Color,
    modifier: Modifier = Modifier.size(19.dp)
) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.095f
        val cx = center.x
        val cy = center.y
        when (kind) {
            "identity", "name", "preferred", "pronouns" -> {
                drawCircle(
                    color = color,
                    radius = size.minDimension * 0.18f,
                    center = Offset(cx, size.height * 0.32f),
                    style = Stroke(stroke)
                )
                drawArc(
                    color = color,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.18f, size.height * 0.48f),
                    size = Size(size.width * 0.64f, size.height * 0.48f),
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
                if (kind == "preferred") {
                    drawCircle(color, size.minDimension * 0.055f, Offset(size.width * 0.80f, size.height * 0.25f))
                }
                if (kind == "pronouns") {
                    drawCircle(color.copy(alpha = 0.72f), size.minDimension * 0.10f, Offset(size.width * 0.76f, size.height * 0.56f), style = Stroke(stroke * 0.72f))
                }
            }
            "signal", "subtitle", "phrase" -> {
                val points = listOf(0.17f to 0.55f, 0.32f to 0.38f, 0.48f to 0.68f, 0.65f to 0.30f, 0.83f to 0.50f)
                points.zipWithNext().forEach { (a, b) ->
                    drawLine(
                        color,
                        Offset(size.width * a.first, size.height * a.second),
                        Offset(size.width * b.first, size.height * b.second),
                        stroke,
                        StrokeCap.Round
                    )
                }
                if (kind == "phrase") {
                    drawCircle(color.copy(alpha = 0.32f), size.minDimension * 0.40f, style = Stroke(stroke * 0.55f))
                }
            }
            else -> {
                drawRoundRect(
                    color = color,
                    topLeft = Offset(size.width * 0.18f, size.height * 0.25f),
                    size = Size(size.width * 0.64f, size.height * 0.56f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.08f),
                    style = Stroke(stroke)
                )
                drawLine(
                    color,
                    Offset(size.width * 0.31f, size.height * 0.18f),
                    Offset(size.width * 0.69f, size.height * 0.18f),
                    stroke,
                    StrokeCap.Round
                )
                if (kind == "description") {
                    drawLine(color, Offset(size.width * 0.32f, size.height * 0.48f), Offset(size.width * 0.68f, size.height * 0.48f), stroke * 0.72f, StrokeCap.Round)
                    drawLine(color, Offset(size.width * 0.32f, size.height * 0.64f), Offset(size.width * 0.58f, size.height * 0.64f), stroke * 0.72f, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun FieldIdentityGlyph(kind: String, color: Color, focus: Float) {
    val wake = remember { Animatable(0f) }
    LaunchedEffect(kind) {
        delay(1200L + when (kind) { "preferred" -> 0L; "pronouns" -> 900L; else -> 1800L })
        while (true) {
            wake.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
            delay(180L)
            wake.animateTo(0f, tween(680, easing = FastOutSlowInEasing))
            delay(5200L + when (kind) { "preferred" -> 0L; "pronouns" -> 700L; else -> 1400L })
        }
    }
    val gesture = maxOf(focus, wake.value)
    Canvas(Modifier.size(24.dp).graphicsLayer {
        scaleX = 1f + focus * 0.10f
        scaleY = 1f + focus * 0.10f
    }) {
        val stroke = 1.65.dp.toPx()
        when (kind) {
            "preferred" -> {
                val written = size.width*(.44f + gesture*.20f)
                drawLine(color, Offset(size.width*.16f,size.height*.68f), Offset(size.width*.31f,size.height*.51f), stroke, StrokeCap.Round)
                drawLine(color, Offset(size.width*.31f,size.height*.51f), Offset(size.width*.42f,size.height*.66f), stroke, StrokeCap.Round)
                drawLine(color, Offset(size.width*.42f,size.height*.66f), Offset(written,size.height*.48f), stroke, StrokeCap.Round)
                drawLine(color.copy(alpha=.48f), Offset(size.width*.15f,size.height*.78f), Offset(size.width*.82f,size.height*.78f), stroke*.65f, StrokeCap.Round)
                drawLine(color.copy(alpha=.55f + gesture*.45f), Offset(written,size.height*.48f), Offset(size.width*(.78f+gesture*.07f),size.height*.24f), stroke, StrokeCap.Round)
                drawCircle(color.copy(alpha=gesture), size.minDimension*.045f, Offset(size.width*.86f,size.height*.20f))
            }
            "pronouns" -> {
                drawCircle(color, size.minDimension*.15f, Offset(size.width*.34f,size.height*.43f), style=Stroke(stroke))
                drawCircle(color.copy(alpha=.72f), size.minDimension*.13f, Offset(size.width*.68f,size.height*.57f), style=Stroke(stroke*.85f))
                val link = .32f + gesture*.45f
                drawLine(color.copy(alpha=link), Offset(size.width*(.43f+gesture*.03f),size.height*.61f), Offset(size.width*(.59f-gesture*.03f),size.height*.39f), stroke*.7f, StrokeCap.Round)
            }
            else -> {
                drawRoundRect(color, Offset(size.width*.18f,size.height*.12f), Size(size.width*.64f,size.height*.76f), androidx.compose.ui.geometry.CornerRadius(size.width*.08f), style=Stroke(stroke))
                drawLine(color, Offset(size.width*.31f,size.height*.40f), Offset(size.width*(.60f+gesture*.10f),size.height*.40f), stroke, StrokeCap.Round)
                drawLine(color.copy(alpha=.72f), Offset(size.width*.31f,size.height*.61f), Offset(size.width*(.53f+gesture*.08f),size.height*.61f), stroke, StrokeCap.Round)
                drawLine(color.copy(alpha=gesture), Offset(size.width*.68f,size.height*.74f), Offset(size.width*.77f,size.height*(.65f-gesture*.05f)), stroke*.7f, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun ProfileField(
    label: String,
    hint: String,
    value: String,
    onChange: (String) -> Unit,
    imeAction: ImeAction,
    icon: String,
    fg: FocusGatePalette,
    singleLine: Boolean = true
) {
    var focused by remember { mutableStateOf(false) }
    var committed by remember { mutableStateOf(false) }
    val focus by animateFloatAsState(if (focused) 1f else 0f, tween(320), label = "instrument-$icon")
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .clip(shape)
            .background(fg.surfaceHigh.copy(alpha = 0.34f + focus * 0.24f))
            .border(1.dp, lerp(fg.border, fg.profile.copy(alpha = 0.82f), focus), shape)
            .padding(horizontal = 15.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).clip(CircleShape)
                    .background(fg.profile.copy(alpha = 0.08f + focus * 0.08f)),
                contentAlignment = Alignment.Center
            ) { FieldIdentityGlyph(icon, fg.profile.copy(alpha = 0.76f + focus * 0.24f), focus) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(label.uppercase(), color = if (focused) fg.profile else fg.textMuted,
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
                BasicTextField(
                    value = value,
                    onValueChange = { committed = false; onChange(it) },
                    singleLine = singleLine,
                    minLines = if (singleLine) 1 else 3,
                    maxLines = if (singleLine) 1 else 6,
                    keyboardOptions = KeyboardOptions(imeAction = imeAction),
                    textStyle = MaterialTheme.typography.bodyLarge.merge(TextStyle(color = fg.text, fontWeight = FontWeight.Medium)),
                    cursorBrush = Brush.verticalGradient(listOf(fg.profile, fg.profile)),
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp).onFocusChanged {
                        if (focused && !it.isFocused) committed = true
                        focused = it.isFocused
                    },
                    decorationBox = { inner ->
                        Box {
                            if (value.isEmpty()) Text(hint, color = fg.textSubtle, style = MaterialTheme.typography.bodyMedium)
                            inner()
                        }
                    }
                )
            }
            val committedAlpha by animateFloatAsState(if (committed) 1f else 0f, tween(280), label="field-commit-$icon")
            Canvas(Modifier.size(20.dp).graphicsLayer { alpha = committedAlpha; scaleX=.82f+committedAlpha*.18f; scaleY=.82f+committedAlpha*.18f }) {
                val stroke=1.7.dp.toPx()
                drawLine(fg.success,Offset(size.width*.14f,size.height*.52f),Offset(size.width*.40f,size.height*.74f),stroke,StrokeCap.Round)
                drawLine(fg.success,Offset(size.width*.40f,size.height*.74f),Offset(size.width*.84f,size.height*.24f),stroke,StrokeCap.Round)
            }
        }
        if (!singleLine) Text("${value.length} caracteres", color = fg.textSubtle,
            style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        Canvas(Modifier.fillMaxWidth().height(2.dp)) {
            drawLine(fg.profile.copy(alpha = focus), Offset.Zero, Offset(size.width * focus, 0f), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun EditProfileErrorSurface(
    message: String,
    fg: FocusGatePalette,
    retry: () -> Unit
) {
    val fracture = remember { Animatable(0f) }
    LaunchedEffect(message) { fracture.animateTo(1f, spring(dampingRatio=.62f, stiffness=Spring.StiffnessMediumLow)) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = fracture.value; translationY = (1f-fracture.value)*12f }
            .clip(RoundedCornerShape(18.dp))
            .background(fg.danger.copy(alpha = if (fg.isLight) 0.10f else 0.08f))
            .border(1.dp, fg.danger.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(24.dp)) {
            val stroke = 1.8.dp.toPx()
            drawLine(fg.danger, Offset(size.width*.23f,size.height*.20f), Offset(size.width*.77f,size.height*.80f), stroke, StrokeCap.Round)
            drawLine(fg.danger, Offset(size.width*.77f,size.height*.20f), Offset(size.width*.23f,size.height*.80f), stroke, StrokeCap.Round)
        }
        Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
            Text("La identidad no pudo sincronizarse", color = fg.danger, fontWeight = FontWeight.Black, style=MaterialTheme.typography.labelLarge)
            Text(message, color = fg.textMuted, style = MaterialTheme.typography.bodySmall)
        }
        val scope=rememberCoroutineScope();val reconnect=remember{Animatable(0f)}
        Row(modifier=Modifier.graphicsLayer{scaleX=if(pressed).93f else 1f;scaleY=if(pressed).93f else 1f}.clip(RoundedCornerShape(13.dp)).clickable(interactionSource=interaction,indication=null){scope.launch{reconnect.snapTo(0f);reconnect.animateTo(1f,tween(430,easing=FastOutSlowInEasing));reconnect.animateTo(0f,tween(240))};scope.launch{delay(460);retry()}}.padding(8.dp),verticalAlignment=Alignment.CenterVertically){
            Canvas(Modifier.size(20.dp)){val sw=1.7.dp.toPx();val gap=size.width*(.20f-.17f*reconnect.value);drawArc(fg.danger,55f,210f,false,Offset(gap, size.height*.18f),Size(size.width*.46f,size.height*.64f),style=Stroke(sw,cap=StrokeCap.Round));drawArc(fg.danger,235f,210f,false,Offset(size.width*.54f-gap,size.height*.18f),Size(size.width*.46f,size.height*.64f),style=Stroke(sw,cap=StrokeCap.Round));drawCircle(fg.danger.copy(alpha=reconnect.value),2.5.dp.toPx(),center)}
            Spacer(Modifier.width(5.dp));Text("Reintentar",color=fg.danger,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelMedium)
        }
    }
}

internal fun editProfileSaveGradientV68(
    fg: FocusGatePalette,
    tone: Color
): List<Color> = if (fg.id == FocusGateThemeId.SAKURA_WASHI) {
    listOf(
        Color(0xFFE8C493),
        Color(0xFFF8E8D6),
        Color(0xFFE2A18E)
    )
} else {
    listOf(
        tone.copy(alpha = if (fg.isLight) 0.94f else 0.78f),
        fg.info.copy(alpha = if (fg.isLight) 0.78f else 0.58f),
        tone.copy(alpha = if (fg.isLight) 0.88f else 0.74f)
    )
}

@Composable
private fun EditProfileSaveDock(
    enabled: Boolean,
    saving: Boolean,
    confirmed: Boolean,
    fg: FocusGatePalette,
    save: () -> Unit
) {
    val idle = rememberInfiniteTransition(label = "edit-profile-save-idle")
    val breathe by idle.animateFloat(
        initialValue = 0.992f,
        targetValue = 1.012f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edit-profile-save-breathe"
    )
    val glow by idle.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edit-profile-save-glow"
    )
    val scale by animateFloatAsState(
        targetValue = if (enabled) breathe else 0.985f,
        animationSpec = tween(220),
        label = "edit-profile-save-scale"
    )

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val stateScale by animateFloatAsState(if (pressed) 0.965f else scale, spring(dampingRatio = 0.72f), label = "save-press")
    val spin by rememberInfiniteTransition(label = "save-seal-spin").animateFloat(
        0f, 360f, infiniteRepeatable(tween(1050, easing = LinearEasing)), label = "save-spin"
    )
    val sweep by idle.animateFloat(
        -0.25f, 1.25f,
        infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "edit-profile-save-sweep"
    )
    val tone = if (confirmed) fg.success else fg.profile
    val gradient = editProfileSaveGradientV68(fg, tone)
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .graphicsLayer { scaleX = stateScale; scaleY = stateScale }
            .clip(shape)
            .background(
                Brush.linearGradient(gradient)
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.40f), tone.copy(alpha = glow), fg.border)),
                shape
            )
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = save)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val x = size.width * sweep
            drawCircle(Color.White.copy(alpha = 0.10f), size.width * 0.28f, Offset(size.width * 0.03f, 0f))
            drawLine(Color.White.copy(alpha = 0.24f), Offset(x, 0f), Offset(x - size.width * 0.16f, size.height), 3f, StrokeCap.Round)
        }
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val ink = if (fg.id == FocusGateThemeId.SAKURA_WASHI) fg.text else if (fg.isLight) Color.White else fg.bg0
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(15.dp))
                    .background(if (fg.isLight) Color.White.copy(alpha = 0.34f) else fg.bg0.copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = if (fg.isLight) 0.42f else 0.18f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.size(23.dp).graphicsLayer { rotationZ = if (saving) spin else 0f }) {
                    val stroke = 2.dp.toPx()
                    if (confirmed) {
                        drawLine(ink, Offset(size.width*.16f,size.height*.52f), Offset(size.width*.42f,size.height*.76f), stroke, StrokeCap.Round)
                        drawLine(ink, Offset(size.width*.42f,size.height*.76f), Offset(size.width*.84f,size.height*.24f), stroke, StrokeCap.Round)
                    } else if (saving) {
                        drawArc(ink, -70f, 285f, false, style=Stroke(stroke, cap=StrokeCap.Round))
                    } else {
                        drawRoundRect(ink, Offset(size.width*.16f,size.height*.12f), Size(size.width*.68f,size.height*.76f), androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style=Stroke(stroke))
                        drawLine(ink, Offset(size.width*.32f,size.height*.12f), Offset(size.width*.32f,size.height*.42f), stroke)
                        drawLine(ink, Offset(size.width*.32f,size.height*.42f), Offset(size.width*.68f,size.height*.42f), stroke)
                    }
                }
            }
            Spacer(Modifier.size(14.dp))
            Text(
                text = when { confirmed -> "Identidad confirmada"; saving -> "Sellando cambios…"; else -> "Guardar cambios" },
                color = ink,
                fontWeight = FontWeight.Black,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun EditProfileAmbient(fg: FocusGatePalette) {
    val motion = rememberInfiniteTransition(label = "edit-profile-ambient")
    val driftX by motion.animateFloat(
        initialValue = -24f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(
            animation = tween(7600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edit-profile-ambient-x"
    )
    val driftY by motion.animateFloat(
        initialValue = 18f,
        targetValue = -18f,
        animationSpec = infiniteRepeatable(
            animation = tween(9200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edit-profile-ambient-y"
    )
    val pulse by motion.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edit-profile-ambient-pulse"
    )
    val scan by motion.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(6400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edit-profile-ambient-scan"
    )

    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(fg.profile.copy(alpha = 0.13f), Color.Transparent),
                center = Offset(center.x + driftX, size.height * 0.12f + driftY),
                radius = size.width * 0.72f
            ),
            radius = size.width * 0.72f,
            center = Offset(center.x + driftX, size.height * 0.12f + driftY),
            alpha = pulse
        )
        drawCircle(
            color = fg.info.copy(alpha = 0.035f * pulse),
            radius = size.width * 0.46f,
            center = Offset(size.width * 0.90f - driftX, size.height * 0.58f - driftY)
        )
        drawLine(
            color = fg.profile.copy(alpha = 0.045f + pulse * 0.055f),
            start = Offset(size.width * 0.08f, size.height * scan),
            end = Offset(size.width * 0.92f, size.height * scan),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun editProfileBackground(fg: FocusGatePalette): Brush =
    Brush.verticalGradient(listOf(fg.bg2, fg.bg1, fg.bg0, fg.bg0))
