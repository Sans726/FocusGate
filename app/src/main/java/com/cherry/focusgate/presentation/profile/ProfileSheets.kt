package com.cherry.focusgate.presentation.profile

import com.cherry.focusgate.*
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.data.ProfileSnapshot
import com.cherry.focusgate.core.storage.AuthStore
import android.content.Intent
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

@Composable
fun CartoonSheetTitle(text: String) {
    val fg = LocalFocusGatePalette.current

    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(text) {
        delay(80L)
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(260)) +
            scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) +
            slideInVertically(animationSpec = tween(320)) { it / 4 },
        exit = fadeOut(animationSpec = tween(140)) +
            scaleOut(targetScale = 0.96f, animationSpec = tween(140))
    ) {
        Text(
            text = text,
            color = fg.text,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun CartoonSheetSubtitle(text: String) {
    val fg = LocalFocusGatePalette.current

    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(text) {
        delay(170L)
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(340)) +
            slideInVertically(animationSpec = tween(380)) { it / 5 },
        exit = fadeOut(animationSpec = tween(140))
    ) {
        Text(
            text = text,
            color = fg.textMuted,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun CartoonBubbleReveal(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reveal = remember { Animatable(0f) }

    LaunchedEffect(index) {
        delay(240L + index * 230L)
        reveal.animateTo(1f, tween(920, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier.fillMaxWidth().graphicsLayer {
            alpha = reveal.value
            scaleX = .94f + reveal.value * .06f
            scaleY = .94f + reveal.value * .06f
            translationY = (1f - reveal.value) * 14f
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, .78f)
        },
        contentAlignment = Alignment.TopCenter
    ) {
        content()
    }
}










@Composable
fun ProfileMenuScannerRail(
    active: Boolean
) {
    val fg = LocalFocusGatePalette.current

    val sweep = remember { Animatable(0f) }
    val idle = rememberInfiniteTransition(label = "profile-menu-top-border-idle")

    val glowBreath by idle.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.00f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "profile-menu-top-border-breath"
    )

    LaunchedEffect(active) {
        if (active) {
            sweep.snapTo(0f)
            sweep.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 960,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val y = 4.5f
        val startX = -size.width * 0.20f + (size.width * 1.26f * sweep.value)
        val endX = startX + size.width * 0.30f

        drawLine(
            color = profileAccentV61(fg).copy(alpha = 0.18f + glowBreath * 0.28f),
            start = Offset(size.width * 0.06f, y),
            end = Offset(size.width * 0.94f, y),
            strokeWidth = 3.4f,
            cap = StrokeCap.Round
        )

        drawLine(
            color = profileAccentV61(fg).copy(alpha = 0.27f),
            start = Offset(size.width * 0.14f, y + 5.5f),
            end = Offset(size.width * 0.86f, y + 5.5f),
            strokeWidth = 1.2f,
            cap = StrokeCap.Round
        )

        if (sweep.value < 0.995f) {
            drawLine(
                color = profileAccentV61(fg).copy(alpha = 0.93f),
                start = Offset(startX, y),
                end = Offset(endX, y),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )

            drawCircle(
                color = profileAccentV61(fg).copy(alpha = 0.80f),
                radius = 4.6f,
                center = Offset(endX, y)
            )
        }
    }
}










@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileMenuSheet(
    close: () -> Unit,
    editProfile: () -> Unit,
    changeAvatar: () -> Unit,
    openSecurity: () -> Unit,
    logout: () -> Unit
) {
    val fg = LocalFocusGatePalette.current

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    var reveal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(130L)
        reveal = true
    }

    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = sheetState,
        containerColor = profileSurfaceV61(fg, 0.98f),
        contentColor = fg.text,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            ProfileMenuScannerRail(active = reveal)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            ProfileMenuRow(
                kind = "edit",
                title = "Editar perfil",
                detail = "Nombre, frase e identidad.",
                onClick = editProfile,
                visible = reveal,
                index = 0
            )

            ProfileMenuRow(
                kind = "camera",
                title = "Cambiar avatar",
                detail = "Galería, recorte y memoria reciente.",
                onClick = changeAvatar,
                visible = reveal,
                index = 1
            )

            ProfileMenuRow(
                kind = "shield",
                title = "Cuenta y seguridad",
                detail = "Email, password, sesiones y 2FA.",
                onClick = openSecurity,
                visible = reveal,
                index = 2
            )

            ProfileMenuRow(
                kind = "logout",
                title = "Cerrar sesión",
                detail = "Salir de este dispositivo.",
                onClick = logout,
                danger = true,
                visible = reveal,
                index = 3
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}














@Composable
fun ProfileMenuRow(
    kind: String,
    title: String,
    detail: String,
    onClick: () -> Unit,
    danger: Boolean = false,
    visible: Boolean = true,
    index: Int = 0
) {
    val fg = LocalFocusGatePalette.current

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tapScope = rememberCoroutineScope()

    val tapBurst = remember { Animatable(1f) }
    val tapFlash = remember { Animatable(0f) }
    val wake = remember { Animatable(0f) }

    val editInkPulse = remember { Animatable(0f) }
    val cameraLock = remember { Animatable(0f) }
    val shutterFlash = remember { Animatable(0f) }
    val shieldWake = remember { Animatable(0f) }
    val shieldShine = remember { Animatable(0f) }
    val logoutWake = remember { Animatable(0f) }

    LaunchedEffect(visible, kind) {
        if (visible) {
            delay(180L + index * 190L)

            wake.snapTo(0f)
            wake.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )

            when (kind) {
                "edit" -> {
                    editInkPulse.snapTo(0f)
                    editInkPulse.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                    )
                    editInkPulse.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                    )
                }

                "camera" -> {
                    cameraLock.snapTo(0f)
                    cameraLock.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    shutterFlash.snapTo(1f)
                    shutterFlash.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                    )
                    cameraLock.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
                    )
                }

                "shield" -> {
                    shieldWake.snapTo(0f)
                    shieldWake.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    shieldWake.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                    )

                    shieldShine.snapTo(0f)
                    shieldShine.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                    )
                    shieldShine.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
                }

                "logout" -> {
                    logoutWake.snapTo(0f)
                    logoutWake.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    )
                    logoutWake.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    LaunchedEffect(kind) {
        if (kind == "edit") {
            while (true) {
                delay(5200L)
                editInkPulse.snapTo(0f)
                editInkPulse.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
                delay(90L)
                editInkPulse.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        }

        if (kind == "camera") {
            while (true) {
                delay(4300L)
                cameraLock.snapTo(0f)
                cameraLock.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                shutterFlash.snapTo(1f)
                shutterFlash.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                )
                cameraLock.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
        }

        if (kind == "shield") {
            while (true) {
                delay(4600L)
                shieldShine.snapTo(0f)
                shieldShine.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
                shieldShine.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val rowScale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "profile-menu-row-press-$kind"
    )

    val rowGlow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(180),
        label = "profile-menu-row-glow-$kind"
    )

    val idle = rememberInfiniteTransition(label = "profile-menu-icon-idle-$kind")

    val shieldPulse by idle.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shield-pulse-refined"
    )

    val logoutWarn by idle.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logout-danger-refined"
    )

    val cameraFocusScale = 1.18f - (0.20f * cameraLock.value)
    val cameraFocusAlpha = 0.20f + (0.72f * cameraLock.value)
    val shieldScale = shieldPulse + shieldWake.value * 0.16f
    val dangerAlpha = logoutWarn + logoutWake.value * 0.18f

    val iconScale = when (kind) {
        "camera" -> 1f + cameraLock.value * 0.09f
        "shield" -> shieldScale
        else -> 1f
    }

    val iconRotation = when (kind) {
        "camera" -> -1.5f + cameraLock.value * 3f
        else -> 0f
    }

    val rowEnterOffset = when (kind) {
        "edit" -> 2
        "camera" -> 3
        "shield" -> 4
        "logout" -> 5
        else -> 3
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(
                durationMillis = 540,
                delayMillis = 140 + index * 220,
                easing = FastOutSlowInEasing
            )
        ) + slideInVertically(
            animationSpec = tween(
                durationMillis = 640,
                delayMillis = 140 + index * 220,
                easing = FastOutSlowInEasing
            )
        ) { it / rowEnterOffset } + scaleIn(
            initialScale = when (kind) {
                "logout" -> 0.94f
                "shield" -> 0.88f
                else -> 0.86f
            },
            animationSpec = spring(
                dampingRatio = if (kind == "logout") Spring.DampingRatioNoBouncy else Spring.DampingRatioMediumBouncy,
                stiffness = if (kind == "logout") Spring.StiffnessMediumLow else Spring.StiffnessLow
            )
        ),
        exit = fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.96f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .graphicsLayer {
                    scaleX = rowScale * tapBurst.value
                    scaleY = rowScale * tapBurst.value
                    alpha = 0.90f + 0.10f * wake.value
                }
                .clip(RoundedCornerShape(26.dp))
                .background(
                    when {
                        danger -> fg.danger.copy(alpha = 0.09f)
                        else -> profileGlassV61(fg, 0.14f)
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        danger -> fg.danger.copy(alpha = 0.28f)
                        pressed -> profileAccentV61(fg).copy(alpha = 0.50f)
                        else -> fg.border.copy(alpha = 0.16f)
                    },
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null
                ) {
                    tapScope.launch {
                        tapBurst.stop()
                        tapFlash.stop()

                        tapBurst.snapTo(0.955f)
                        tapFlash.snapTo(0f)

                        tapFlash.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                        )

                        tapScope.launch {
                            delay(320L)
                            onClick()
                        }

                        when (kind) {
                            "edit" -> {
                                editInkPulse.stop()
                                editInkPulse.snapTo(0f)
                                editInkPulse.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                                )
                            }
                            "camera" -> {
                                cameraLock.stop()
                                shutterFlash.stop()
                                cameraLock.snapTo(1f)
                                shutterFlash.snapTo(1f)
                            }
                            "shield" -> {
                                shieldWake.stop()
                                shieldShine.stop()
                                shieldWake.snapTo(1f)
                                shieldShine.snapTo(1f)
                            }
                            "logout" -> {
                                logoutWake.stop()
                                logoutWake.snapTo(1f)
                            }
                        }

                        tapBurst.animateTo(
                            targetValue = 1.045f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )

                        tapFlash.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )

                        tapBurst.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(140)
                        )

                        when (kind) {
                            "edit" -> {
                                editInkPulse.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                                )
                            }
                            "camera" -> {
                                shutterFlash.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                                )
                                cameraLock.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                                )
                            }
                            "shield" -> {
                                shieldShine.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                )
                                shieldWake.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                                )
                            }
                            "logout" -> {
                                logoutWake.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                                )
                            }
                        }

                        // action dispatched early above
                    }
                }
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(if (danger) fg.danger.copy(alpha = 0.13f) else profileSurfaceV61(fg, 0.82f))
                    .border(
                        1.dp,
                        if (danger) fg.danger.copy(alpha = 0.44f) else fg.borderStrong.copy(alpha = 0.20f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (kind == "shield") {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = profileAccentV61(fg).copy(alpha = 0.12f),
                            radius = size.minDimension * 0.47f,
                            style = Stroke(width = size.minDimension * 0.028f)
                        )
                        drawCircle(
                            color = profileAccentV61(fg).copy(alpha = 0.08f),
                            radius = size.minDimension * 0.36f,
                            style = Stroke(width = size.minDimension * 0.018f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(CircleShape)
                        .background(
                            if (danger) {
                                fg.danger.copy(alpha = dangerAlpha + rowGlow * 0.14f + tapFlash.value * 0.14f)
                            } else {
                                profileAccentV61(fg).copy(alpha = 0.08f + rowGlow * 0.18f + tapFlash.value * 0.17f)
                            }
                        )
                )

                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            alpha = tapFlash.value * 0.90f
                            scaleX = 0.74f + tapFlash.value * 0.56f
                            scaleY = 0.74f + tapFlash.value * 0.56f
                        }
                ) {
                    when (kind) {
                        "edit" -> {
                            drawLine(
                                color = profileAccentV61(fg).copy(alpha = 0.80f),
                                start = Offset(size.width * 0.22f, size.height * 0.72f),
                                end = Offset(size.width * 0.82f, size.height * 0.28f),
                                strokeWidth = size.minDimension * 0.055f,
                                cap = StrokeCap.Round
                            )
                        }

                        "camera" -> {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.74f),
                                radius = size.minDimension * 0.38f
                            )
                        }

                        "shield" -> {
                            drawCircle(
                                color = profileAccentV61(fg).copy(alpha = 0.66f),
                                radius = size.minDimension * 0.42f,
                                style = Stroke(width = size.minDimension * 0.055f)
                            )
                        }

                        "logout" -> {
                            drawCircle(
                                color = fg.danger.copy(alpha = 0.66f),
                                radius = size.minDimension * 0.38f,
                                style = Stroke(width = size.minDimension * 0.060f)
                            )
                        }
                    }
                }

                if (kind == "camera") {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = cameraFocusAlpha
                                scaleX = cameraFocusScale
                                scaleY = cameraFocusScale
                            }
                    ) {
                        val c = profileAccentV61(fg).copy(alpha = 0.80f)
                        val sw = size.minDimension * 0.045f
                        val a = size.minDimension * 0.20f
                        val left = size.width * 0.24f
                        val right = size.width * 0.76f
                        val top = size.height * 0.24f
                        val bottom = size.height * 0.76f

                        drawLine(c, Offset(left, top + a), Offset(left, top), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(c, Offset(left, top), Offset(left + a, top), strokeWidth = sw, cap = StrokeCap.Round)

                        drawLine(c, Offset(right - a, top), Offset(right, top), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(c, Offset(right, top), Offset(right, top + a), strokeWidth = sw, cap = StrokeCap.Round)

                        drawLine(c, Offset(left, bottom - a), Offset(left, bottom), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(c, Offset(left, bottom), Offset(left + a, bottom), strokeWidth = sw, cap = StrokeCap.Round)

                        drawLine(c, Offset(right - a, bottom), Offset(right, bottom), strokeWidth = sw, cap = StrokeCap.Round)
                        drawLine(c, Offset(right, bottom), Offset(right, bottom - a), strokeWidth = sw, cap = StrokeCap.Round)
                    }

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = shutterFlash.value * 0.30f))
                    )
                }

                if (kind == "shield") {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = 0.38f + shieldWake.value * 0.26f
                                scaleX = shieldScale
                                scaleY = shieldScale
                            }
                    ) {
                        drawCircle(
                            color = profileAccentV61(fg).copy(alpha = 0.33f),
                            radius = size.minDimension * 0.39f,
                            style = Stroke(width = size.minDimension * 0.045f)
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer {
                                alpha = shieldShine.value
                                translationX = -size.width * 0.34f + size.width * 0.68f * shieldShine.value
                            }
                    ) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.70f),
                            start = Offset(size.width * 0.36f, size.height * 0.16f),
                            end = Offset(size.width * 0.64f, size.height * 0.84f),
                            strokeWidth = size.minDimension * 0.052f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                if (kind == "edit") {
                    Canvas(
                        modifier = Modifier.matchParentSize()
                    ) {
                        val p = editInkPulse.value.coerceIn(0f, 1f)
                        val inkAlpha = 0.64f * p
                        val cursorAlpha = if (p > 0.04f) 0.72f * (1f - kotlin.math.abs(p - 0.50f) * 1.25f).coerceIn(0f, 1f) else 0f

                        // Short ink mark: "ready to edit", not a dancing pencil.
                        drawLine(
                            color = profileAccentV61(fg).copy(alpha = 0.66f).copy(alpha = inkAlpha),
                            start = Offset(size.width * 0.31f, size.height * 0.70f),
                            end = Offset(size.width * (0.31f + 0.34f * p), size.height * (0.70f - 0.08f * p)),
                            strokeWidth = size.minDimension * 0.040f,
                            cap = StrokeCap.Round
                        )

                        // Tiny cursor/pulse dot.
                        drawCircle(
                            color = Color.White.copy(alpha = cursorAlpha),
                            radius = size.minDimension * 0.045f,
                            center = Offset(size.width * 0.68f, size.height * 0.60f)
                        )
                    }
                }

                LineIcon(
                    kind = kind,
                    color = if (danger) fg.danger else profileAccentV61(fg),
                    modifier = Modifier
                        .size(25.dp)
                        .graphicsLayer {
                            scaleX = if (pressed) 1.16f else iconScale
                            scaleY = if (pressed) 1.16f else iconScale
                            rotationZ = if (pressed && kind == "logout") -9f else iconRotation
                        }
                )
            }

            Spacer(Modifier.width(15.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (danger) fg.danger else fg.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Black
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = detail,
                    color = fg.textMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            LineIcon(
                kind = "chevron",
                color = if (pressed) profileAccentV61(fg) else fg.borderStrong,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        translationX = if (pressed) 7f else tapFlash.value * 5f
                        scaleX = if (pressed) 1.18f else 1f
                        scaleY = if (pressed) 1.18f else 1f
                    }
            )
        }
    }
}







@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvatarPickerSheet(
    profile: ProfileSnapshot?,
    selectedAvatar: String?,
    avatarBusy: Boolean,
    selectAvatar: (String) -> Unit,
    addAvatar: () -> Unit,
    close: () -> Unit
) {
    val fg = LocalFocusGatePalette.current

    val urls = remember(profile, selectedAvatar) {
        val result = mutableListOf<String>()

        selectedAvatar?.let {
            if (it.startsWith("/uploads/")) result.add(it)
        }

        profile?.avatarHistory?.forEach { url ->
            if (!result.contains(url)) result.add(url)
        }

        result.take(3)
    }

    ModalBottomSheet(
        onDismissRequest = close,
        containerColor = profileSurfaceV61(fg, 0.98f),
        contentColor = fg.text,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp)
        ) {
            CartoonSheetTitle("Cambiar avatar")

            Spacer(Modifier.height(6.dp))

            CartoonSheetSubtitle("Elige una memoria reciente o agrega una nueva desde tu galería.")

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                // Four 78 dp controls must retain their real width. The previous
                // 14 dp gaps squeezed the first (selected) slot on common phones.
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                urls.take(3).forEachIndexed { index, url ->
                    CartoonBubbleReveal(
                        index = index,
                        modifier = Modifier.weight(1f)
                    ) {
                        AvatarChoiceCircle(
                            url = url,
                            selected = url == selectedAvatar,
                            onClick = { selectAvatar(url) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                CartoonBubbleReveal(
                    index = urls.take(3).size,
                    modifier = Modifier.weight(1f)
                ) {
                    AddAvatarCircle(
                        enabled = !avatarBusy,
                        onClick = addAvatar,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                repeat((3 - urls.take(3).size).coerceAtLeast(0)) {
                    Spacer(Modifier.weight(1f))
                }
            }

            if (avatarBusy) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Subiendo avatar…",
                    color = profileAccentV61(fg),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun AvatarChoiceCircle(
    url: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val memory=remember{Animatable(0f)}

    val selectedPop by animateFloatAsState(
        // Selection is expressed by the halo/check, not by enlarging the bitmap
        // beyond its weighted row slot (which clipped the first selected avatar).
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "avatar-choice-selected-pop"
    )

    val idle = rememberInfiniteTransition(label = "avatar-choice-idle")
    val idleFloat by idle.animateFloat(
        initialValue = -1.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar-choice-idle-float"
    )

    Column(
        modifier = modifier.graphicsLayer {
            translationY = idleFloat
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clickable(interactionSource=interaction,indication=null){scope.launch{memory.snapTo(0f);memory.animateTo(1f,tween(430,easing=FastOutSlowInEasing));memory.animateTo(0f,tween(260))};scope.launch{delay(460);onClick()}},
            contentAlignment = Alignment.Center
        ) {
            val context = LocalContext.current
            val avatarModel = remember(url) {
                buildAvatarImageRequest(
                    context = context,
                    avatarPath = url,
                    // The sheet already owns the reveal. A second drawable
                    // crossfade produced a differently measured first frame.
                    crossfade = false
                )
            }

            Box(
                modifier = Modifier
                    .size(70.dp)
                    .scale(selectedPop*(if(held).94f else 1f))
                    .clip(CircleShape)
                    .background(profileSurfaceV61(fg, 0.82f))
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) profileAccentV61(fg) else fg.borderStrong.copy(alpha = 0.20f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = avatarModel,
                    contentDescription = "Avatar guardado",
                    // Preserve the complete uploaded image; the circular frame
                    // must not silently trim its lateral content.
                    // Inside never enlarges the bitmap beyond the circular viewport;
                    // this keeps the first decoded frame from trimming wide avatars.
                    contentScale = ContentScale.Inside,
                    alignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )

                Canvas(Modifier.matchParentSize()) {drawArc(profileAccentV61(fg).copy(alpha=memory.value*.90f),-90f,360f*memory.value,false,style=Stroke((1.5f+memory.value*1.2f).dp.toPx(),cap=StrokeCap.Round));drawCircle(profileAccentV61(fg).copy(alpha=memory.value*.10f),size.minDimension*(.30f+.18f*memory.value))}
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-1).dp, y = (-1).dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(profileSurfaceV61(fg, 0.93f))
                        .border(1.dp, profileAccentV61(fg), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LineIcon(kind="check",color=profileAccentV61(fg),modifier=Modifier.size(12.dp).graphicsLayer{scaleX=1f+memory.value*.25f;scaleY=1f+memory.value*.25f})
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = if (selected) "Actual" else "Reciente",
            color = if (selected) profileAccentV61(fg) else fg.textMuted,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}


@Composable
fun AddAvatarCircle(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scope = rememberCoroutineScope()
    val cameraLock = remember { Animatable(0f) }
    val shutterFlash = remember { Animatable(0f) }
    val tapBurst = remember { Animatable(1f) }

    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        while (true) {
            delay(4300L)
            cameraLock.snapTo(0f)
            cameraLock.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
            shutterFlash.snapTo(1f)
            shutterFlash.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            cameraLock.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "add-avatar-press"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .scale(if (enabled) pressScale * tapBurst.value else 1f)
                .clip(CircleShape)
                .background(profileSurfaceV61(fg, 0.82f))
                .border(1.dp, profileAccentV61(fg).copy(alpha = 0.30f), CircleShape)
                .then(
                    if (enabled) {
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = null
                        ) {
                            scope.launch {
                                tapBurst.snapTo(0.94f)
                                cameraLock.snapTo(1f)
                                shutterFlash.snapTo(1f)
                                tapBurst.animateTo(1.06f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                delay(180)
                                onClick()
                                shutterFlash.animateTo(0f, tween(220))
                                cameraLock.animateTo(0f, tween(320))
                                tapBurst.animateTo(1f, tween(160))
                            }
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(profileAccentV61(fg).copy(alpha = if (enabled) 0.08f + cameraLock.value * 0.14f else 0f))
            )

            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = if (enabled) 0.20f + cameraLock.value * 0.72f else 0f
                        scaleX = 1.18f - cameraLock.value * 0.20f
                        scaleY = 1.18f - cameraLock.value * 0.20f
                    }
            ) {
                val c = profileAccentV61(fg).copy(alpha = 0.80f)
                val sw = size.minDimension * 0.045f
                val a = size.minDimension * 0.20f
                val l = size.width * 0.24f; val r = size.width * 0.76f
                val t = size.height * 0.24f; val b = size.height * 0.76f
                drawLine(c, Offset(l, t + a), Offset(l, t), sw, StrokeCap.Round); drawLine(c, Offset(l, t), Offset(l + a, t), sw, StrokeCap.Round)
                drawLine(c, Offset(r - a, t), Offset(r, t), sw, StrokeCap.Round); drawLine(c, Offset(r, t), Offset(r, t + a), sw, StrokeCap.Round)
                drawLine(c, Offset(l, b - a), Offset(l, b), sw, StrokeCap.Round); drawLine(c, Offset(l, b), Offset(l + a, b), sw, StrokeCap.Round)
                drawLine(c, Offset(r - a, b), Offset(r, b), sw, StrokeCap.Round); drawLine(c, Offset(r, b), Offset(r, b - a), sw, StrokeCap.Round)
            }

            Box(Modifier.matchParentSize().clip(CircleShape).background(Color.White.copy(alpha = shutterFlash.value * 0.30f)))

            LineIcon(
                kind = "camera",
                color = if (enabled) fg.text else fg.textSubtle,
                modifier = Modifier
                    .size(31.dp)
                    .graphicsLayer {
                        rotationZ = -1.5f + cameraLock.value * 3f
                        scaleX = 1f + cameraLock.value * 0.09f
                        scaleY = 1f + cameraLock.value * 0.09f
                    }
            )
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Nueva foto",
            color = if (enabled) profileAccentV61(fg) else fg.textSubtle,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}
