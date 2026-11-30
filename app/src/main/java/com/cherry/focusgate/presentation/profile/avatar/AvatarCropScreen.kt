package com.cherry.focusgate.presentation.profile.avatar

import com.cherry.focusgate.presentation.profile.AvatarUploadViewModel
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.FocusGatePalette
import com.cherry.focusgate.presentation.profile.LineIcon
import com.cherry.focusgate.presentation.profile.AmbientMotionLayer
import com.cherry.focusgate.presentation.profile.IconCircleButton
import com.cherry.focusgate.presentation.profile.ProfileHeroThemeLandscapeV63
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.coroutineScope

internal enum class AvatarSavePhase { READY, SAVING, SAVED }

@Composable
fun AvatarCropScreen(
    viewModel: AvatarUploadViewModel,
    uri: Uri?,
    close: () -> Unit,
    done: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val context = LocalContext.current
    val uploadState by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()

    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val busy = uploadState.uploading

    var viewport by remember { mutableStateOf(AvatarCropViewport()) }
    var manipulating by remember { mutableStateOf(false) }
    var uploadFailed by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var savePhase by remember { mutableStateOf(AvatarSavePhase.READY) }
    val reveal = remember { Animatable(0f) }
    val headerReveal = remember { Animatable(0f) }
    val lensReveal = remember { Animatable(0f) }
    val toolsReveal = remember { Animatable(0f) }
    val actionReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        reveal.snapTo(1f)
        coroutineScope {
            launch {
                headerReveal.animateTo(
                    1f,
                    tween(900, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(120)
                lensReveal.animateTo(
                    1f,
                    tween(1480, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(680)
                toolsReveal.animateTo(
                    1f,
                    tween(1220, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(1320)
                actionReveal.animateTo(
                    1f,
                    tween(1080, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    fun exitAnimated() {
        if (busy) return
        scope.launch {
            reveal.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
            close()
        }
    }

    BackHandler(enabled = !busy) { exitAnimated() }

    LaunchedEffect(uri) {
        if (uri == null) {
            error = "No llegó imagen."
            return@LaunchedEffect
        }

        bitmap = withContext(Dispatchers.IO) {
            decodeBitmapFromUri(context, uri)
        }

        bitmap?.let { bmp ->
            viewport = viewport.reset(bmp.width.toFloat(), bmp.height.toFloat())
        } ?: run {
            error = "No pude abrir esa imagen."
        }
    }

    LaunchedEffect(bitmap, viewport, manipulating) {
        val bmp = bitmap ?: return@LaunchedEffect
        if (manipulating || viewport.canvasWidth <= 1f) return@LaunchedEffect
        delay(140)
        val next = withContext(Dispatchers.Default) {
            cropAvatarBitmapFullscreen(
                bmp, viewport.canvasWidth, viewport.canvasHeight,
                viewport.scale, viewport.offsetX, viewport.offsetY
            )
        }
        preview?.takeUnless(Bitmap::isRecycled)?.recycle()
        preview = next
    }

    LaunchedEffect(viewport) {
        if (manipulating) {
            delay(180)
            manipulating = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(avatarCropBackground(fg))
            .statusBarsPadding()
            .navigationBarsPadding()
            .graphicsLayer { alpha = reveal.value }
    ) {
        AmbientMotionLayer()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    alpha = headerReveal.value
                    translationY = (1f - headerReveal.value) * -22f
                },
                contentAlignment = Alignment.Center
            ) {
                IconCircleButton(
                    kind = "back",
                    onClick = ::exitAnimated,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Estudio de avatar",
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
            }

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(32.dp))
                    .background(profileSurfaceV61(fg, 0.72f))
                    .border(1.dp, profileAccentV61(fg).copy(alpha = 0.30f), RoundedCornerShape(32.dp))
                    .graphicsLayer {
                        alpha = lensReveal.value * lensReveal.value
                        scaleX = 0.992f + lensReveal.value * 0.008f
                        scaleY = 0.992f + lensReveal.value * 0.008f
                        translationY = (1f - lensReveal.value) * -7f
                    }
                    .onSizeChanged {
                        bitmap?.let { bmp ->
                            viewport = viewport.resized(
                                it.width.toFloat(), it.height.toFloat(),
                                bmp.width.toFloat(), bmp.height.toFloat()
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                ProfileHeroThemeLandscapeV63(Modifier.matchParentSize())

                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = if (fg.isLight) 0.24f else 0.34f,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Imagen para avatar",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = viewport.scale
                                scaleY = viewport.scale
                                translationX = viewport.offsetX
                                translationY = viewport.offsetY
                            }
                            .pointerInput(Unit) {
                                detectTransformGestures(
                                    onGesture = { _, pan, zoom, _ ->
                                    manipulating = true
                                    viewport = viewport.transformed(
                                        pan.x, pan.y, zoom,
                                        bmp.width.toFloat(), bmp.height.toFloat()
                                    )
                                }
                                )
                            }
                    )
                } else if (error == null) {
                    StudioLoadingMark(fg)
                }

                CropOverlay(fg = fg, guidesVisible = manipulating, phase = savePhase)

            }

            AnimatedVisibility(
                visible = error != null,
                enter = fadeIn(tween(240)) + slideInVertically(spring(dampingRatio = 0.72f)) { it / 3 },
                exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.96f)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(18.dp))
                        .background(profileSurfaceV61(fg, 0.92f))
                        .border(1.dp, fg.danger.copy(alpha = 0.34f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LineIcon("shield", fg.danger, Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(error.orEmpty(), color = fg.danger, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))

            bitmap?.let { bmp ->
                val previewScale by animateFloatAsState(
                    when (savePhase) {
                        AvatarSavePhase.READY -> 1f
                        AvatarSavePhase.SAVING -> 0.90f
                        AvatarSavePhase.SAVED -> 1.12f
                    },
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "avatar-preview-transfer"
                )
                Row(
                    modifier = Modifier.graphicsLayer {
                        alpha = toolsReveal.value
                        translationY = (1f - toolsReveal.value) * 18f
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    preview?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = "Vista previa exacta del avatar",
                            modifier = Modifier
                                .size(52.dp)
                                .graphicsLayer { scaleX = previewScale; scaleY = previewScale }
                                .clip(CircleShape)
                                .border(2.dp, if (savePhase == AvatarSavePhase.SAVED) fg.success else profileAccentV61(fg), CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Encuadre de identidad", color = fg.text, fontWeight = FontWeight.Black)
                        Text("Toca, desplaza y pellizca el visor", color = fg.textMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    PressableResetButton(fg) {
                        val start = viewport
                        val target = viewport.reset(bmp.width.toFloat(), bmp.height.toFloat())
                        scope.launch {
                            val motion = Animatable(0f)
                            manipulating = true
                            motion.animateTo(
                                1f,
                                tween(760, easing = FastOutSlowInEasing)
                            ) {
                                val t = value
                                viewport = start.copy(
                                    scale = start.scale + (target.scale - start.scale) * t,
                                    offsetX = start.offsetX + (target.offsetX - start.offsetX) * t,
                                    offsetY = start.offsetY + (target.offsetY - start.offsetY) * t
                                )
                            }
                            manipulating = false
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth().graphicsLayer {
                alpha = actionReveal.value
                translationY = (1f - actionReveal.value) * 26f
            }) {
                AvatarSaveButton(
                    phase = savePhase,
                    retry = uploadFailed,
                    enabled = bitmap != null && !busy,
                    fg = fg,
                    onClick = {
                        val bmp = bitmap ?: return@AvatarSaveButton

                        scope.launch {
                            error = null
                            uploadFailed = false
                            savePhase = AvatarSavePhase.SAVING

                            val bytes = withContext(Dispatchers.Default) {
                                cropAvatarBytesFullscreen(
                                    bitmap = bmp,
                                    canvasW = viewport.canvasWidth,
                                    canvasH = viewport.canvasHeight,
                                    scale = viewport.scale,
                                    offsetX = viewport.offsetX,
                                    offsetY = viewport.offsetY
                                )
                            }

                            if (viewModel.upload(bytes)) {
                                savePhase = AvatarSavePhase.SAVED
                                delay(620)
                                reveal.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
                                done()
                            } else {
                                error = viewModel.state.value.error
                                uploadFailed = true
                                savePhase = AvatarSavePhase.READY
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun avatarCropBackground(fg: FocusGatePalette): Brush =
    Brush.verticalGradient(listOf(fg.bg2, fg.bg1, fg.bg0, fg.bg0))

@Composable
private fun PressableResetButton(fg: FocusGatePalette, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.90f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "avatar-reset-press"
    )
    val flash = remember { Animatable(0f) }
    val idle = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit){delay(1800);while(true){idle.animateTo(1f,tween(620,easing=FastOutSlowInEasing));idle.animateTo(0f,tween(820,easing=FastOutSlowInEasing));delay(4200)}}
    Box(
        modifier = Modifier.size(48.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(17.dp))
            .background(profileSurfaceV61(fg, 0.84f))
            .border(1.dp, profileAccentV61(fg).copy(alpha = 0.28f + flash.value * 0.50f), RoundedCornerShape(17.dp))
            .semantics { contentDescription = "Restablecer encuadre" }
            .clickable(interactionSource = interaction, indication = null) {
                scope.launch {flash.snapTo(0f);flash.animateTo(1f,tween(420,easing=FastOutSlowInEasing));flash.animateTo(0f,tween(260,easing=FastOutSlowInEasing))}
                scope.launch {delay(450);onClick()}
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(27.dp).graphicsLayer{scaleX=1f+flash.value*.16f;scaleY=1f+flash.value*.16f;rotationZ=-flash.value*12f}){
            val t=profileAccentV61(fg);val sw=1.8.dp.toPx();val inset=size.width*(.17f-(idle.value*.025f+flash.value*.08f));val arm=size.width*.22f
            drawLine(t,Offset(inset,inset+arm),Offset(inset,inset),sw,StrokeCap.Round);drawLine(t,Offset(inset,inset),Offset(inset+arm,inset),sw,StrokeCap.Round)
            drawLine(t,Offset(size.width-inset-arm,inset),Offset(size.width-inset,inset),sw,StrokeCap.Round);drawLine(t,Offset(size.width-inset,inset),Offset(size.width-inset,inset+arm),sw,StrokeCap.Round)
            drawLine(t,Offset(inset,size.height-inset-arm),Offset(inset,size.height-inset),sw,StrokeCap.Round);drawLine(t,Offset(inset,size.height-inset),Offset(inset+arm,size.height-inset),sw,StrokeCap.Round)
            drawLine(t,Offset(size.width-inset-arm,size.height-inset),Offset(size.width-inset,size.height-inset),sw,StrokeCap.Round);drawLine(t,Offset(size.width-inset,size.height-inset),Offset(size.width-inset,size.height-inset-arm),sw,StrokeCap.Round)
            drawCircle(t.copy(alpha=.18f+flash.value*.38f),size.width*(.08f+flash.value*.08f),center)
        }
    }
}

@Composable
private fun AvatarSaveButton(
    phase: AvatarSavePhase,
    retry: Boolean,
    enabled: Boolean,
    fg: FocusGatePalette,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else if (phase == AvatarSavePhase.SAVED) 1.03f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "avatar-save-feedback"
    )
    val spinner = rememberInfiniteTransition(label = "avatar-upload-spin")
    val rotation by spinner.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(760, easing = LinearEasing)),
        label = "avatar-upload-rotation"
    )
    val sweep by spinner.animateFloat(
        -0.25f, 1.25f,
        infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "avatar-save-sweep"
    )
    val glow by spinner.animateFloat(
        0.20f, 0.52f,
        infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "avatar-save-glow"
    )
    val foreground = if (fg.isLight) Color.White else fg.bg0
    val tone = if (phase == AvatarSavePhase.SAVED) fg.success else profileAccentV61(fg)
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier.fillMaxWidth().height(62.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled || phase != AvatarSavePhase.READY) 1f else 0.48f }
            .clip(shape)
            .background(Brush.linearGradient(listOf(tone.copy(alpha = if (fg.isLight) 0.94f else 0.78f), fg.info.copy(alpha = 0.62f), tone.copy(alpha = 0.82f))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.38f), tone.copy(alpha = glow), fg.border)), shape)
            .clickable(enabled = enabled && phase == AvatarSavePhase.READY, interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val x = size.width * sweep
            drawCircle(Color.White.copy(alpha = 0.10f), size.width * 0.28f, Offset(size.width * 0.03f, 0f))
            drawLine(Color.White.copy(alpha = 0.24f), Offset(x, 0f), Offset(x - size.width * 0.16f, size.height), 3f, StrokeCap.Round)
        }
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(15.dp))
                    .background(if (fg.isLight) Color.White.copy(alpha = 0.34f) else fg.bg0.copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = if (fg.isLight) 0.42f else 0.18f), RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(targetState = phase, transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) }, label = "avatar-save-symbol") { current ->
                    when (current) {
                        AvatarSavePhase.READY -> LineIcon("save", foreground, Modifier.size(22.dp))
                        AvatarSavePhase.SAVING -> CircularProgressIndicator(color = foreground, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = rotation })
                        AvatarSavePhase.SAVED -> LineIcon("check", foreground, Modifier.size(24.dp))
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            AnimatedContent(targetState = phase, label = "avatar-save-label") { current ->
                Text(
                    when (current) {
                        AvatarSavePhase.READY -> if (retry) "Reintentar captura" else "Capturar identidad"
                        AvatarSavePhase.SAVING -> "Revelando avatar…"
                        AvatarSavePhase.SAVED -> "Identidad actualizada"
                    }, color = foreground, fontWeight = FontWeight.Black
                )
            }
        }
    }
}
