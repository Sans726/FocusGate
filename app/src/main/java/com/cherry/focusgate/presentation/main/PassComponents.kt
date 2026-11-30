package com.cherry.focusgate.presentation.main

import com.cherry.focusgate.*
import com.cherry.focusgate.R
import com.cherry.focusgate.core.formatting.humanOpening
import com.cherry.focusgate.core.formatting.humanRemaining
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.model.PassBudget
import com.cherry.focusgate.presentation.theme.SakuraWashiInfectionLayer
import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import android.view.View
import android.animation.ObjectAnimator
import android.animation.AnimatorSet
import android.animation.AnimatorListenerAdapter
import android.animation.Animator
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.core.content.ContextCompat
import androidx.core.app.ActivityCompat
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import android.widget.Toast
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalFocusManager
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext

internal data class FocusPassOption(
   val kind: String,
   val label: String,
   val icon: String,
   val detail: String,
   val prompt: String,
   val tone: Color,
   val requiresReason: Boolean = false
)

private fun passKindV23(index: Int, option: FocusPassOption): String {
   val blob = (option.kind + " " + option.label + " " + option.detail).lowercase()

   return when {
       "stream" in blob || "media" in blob || "youtube" in blob || "video" in blob || "movie" in blob -> "streaming"
       "game" in blob || "gaming" in blob || "play" in blob || "juego" in blob -> "gaming"
       "shop" in blob || "buy" in blob || "store" in blob || "market" in blob || "compra" in blob -> "shopping"
       "social" in blob || "visit" in blob || "friend" in blob || "guest" in blob || "persona" in blob -> "social"
       "nsfw" in blob || "adult" in blob || "afterdark" in blob || "sensual" in blob -> "nsfw"
       "free" in blob || "unrestricted" in blob || "open" in blob || "libre" in blob -> "free"
       index == 0 -> "streaming"
       index == 1 -> "gaming"
       index == 2 -> "shopping"
       index == 3 -> "social"
       index == 4 -> "nsfw"
       index == 5 -> "free"
       else -> "key"
   }
}

private fun passToneV23(kind: String, fallback: Color): Color = when (kind) {
   "streaming" -> Color(0xFF81A1C1)
   "gaming" -> Color(0xFFB48EAD)
   "shopping" -> Color(0xFFEBCB8B)
   "social" -> Color(0xFF88C0D0)
   "nsfw" -> Color(0xFFD16BA5)
   "free" -> Color(0xFFA3BE8C)
   "dev" -> Color(0xFF5E81AC)
   "food" -> Color(0xFFE5A96A)
   "emergency" -> Color(0xFFBF616A)
   "admin" -> Color(0xFF81A1C1)
   "security" -> Color(0xFF8FBCBB)
   else -> fallback
}

private fun passTitleV23(kind: String, option: FocusPassOption): String = when (kind) {
   "streaming" -> "Streaming"
   "gaming" -> "Gaming"
   "shopping" -> "Shopping"
   "social" -> "Social"
   "nsfw" -> "NSFW"
   "free" -> "Free Pass"
   else -> option.label
}

@Composable
private fun PassFocusSelectorDialogV23(
   passOptions: List<FocusPassOption>,
   selectedPassCategories: Set<String>,
   selectPassCategories: (Set<String>) -> Unit,
   dismiss: () -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
   val allKinds = passOptions.map { it.kind }.toSet()
   val selectorOptions = passOptions + FocusPassOption(
       kind = "total",
       label = "Free Pass",
       icon = "⬡",
       detail = "Todas las categorías",
       prompt = "¿Por qué necesitas abrir todo FocusGate?",
       tone = fgTheme.warning,
       requiresReason = true
   )
   val rows: List<List<FocusPassOption>> = selectorOptions.chunked(2)

   var windowReady by remember { mutableStateOf(false) }
   var contentReady by remember { mutableStateOf(false) }
   var selectedKinds by remember(selectedPassCategories) { mutableStateOf(selectedPassCategories) }

   LaunchedEffect(Unit) {
       delay(80)
       windowReady = true
       delay(720)
       contentReady = true
   }

   Dialog(
       onDismissRequest = dismiss,
       properties = DialogProperties(usePlatformDefaultWidth = false)
   ) {
       val appear by animateFloatAsState(
           targetValue = if (windowReady) 1f else 0f,
           animationSpec = tween(900, easing = FastOutSlowInEasing),
           label = "pass-v23-dialog-rise-fade"
       )

       Box(
           modifier = Modifier
               .fillMaxSize()
               .background(fgTheme.shadow.copy(alpha = if (fgTheme.isLight) 0.24f else 0.86f))
               .padding(horizontal = 20.dp, vertical = 26.dp),
           contentAlignment = Alignment.Center
       ) {
           Card(
               colors = CardDefaults.cardColors(containerColor = fgTheme.surface),
               shape = RoundedCornerShape(34.dp),
               modifier = Modifier
                   .fillMaxWidth()
                   .offset(y = (-27).dp)
                   .graphicsLayer {
                       alpha = appear
                       translationY = (1f - appear) * 180f
                       scaleX = 0.94f + appear * 0.06f
                       scaleY = 0.94f + appear * 0.06f
                   }
                   .border(
                       width = 1.dp,
                       brush = Brush.linearGradient(
                           listOf(
                               fgTheme.borderStrong,
                               fgTheme.border,
                               fgTheme.border
                           )
                       ),
                       shape = RoundedCornerShape(34.dp)
                   )
           ) {
               Column(Modifier.padding(22.dp).verticalScroll(rememberScrollState())) {
                   Row(
                       modifier = Modifier.fillMaxWidth(),
                       verticalAlignment = Alignment.CenterVertically,
                       horizontalArrangement = Arrangement.SpaceBetween
                   ) {
                       Column {
                           Text(
                               text = "Elige tus categorías",
                               color = fgTheme.text,
                               style = MaterialTheme.typography.headlineSmall,
                               fontWeight = FontWeight.Black
                           )

                           Spacer(Modifier.height(5.dp))

                           Text(
                               text = "Puedes combinar cualquiera; el coste sube con cada categoría.",
                               color = fgTheme.textMuted,
                               style = MaterialTheme.typography.bodyMedium,
                               fontWeight = FontWeight.Bold
                           )
                       }

                       PassSelectorCloseButton(enabled=true,onClick=dismiss)
                   }

                   Spacer(Modifier.height(22.dp))

                   var globalIndex = 0
                   for (row in rows) {
                       Row(
                           modifier = Modifier.fillMaxWidth(),
                           horizontalArrangement = Arrangement.spacedBy(12.dp)
                       ) {
                           for (option in row) {
                               PassFocusOptionCardV23(
                                   option = option,
                                   index = globalIndex,
                                   selected = if (option.kind == "total") {
                                       selectedKinds.containsAll(allKinds)
                                   } else option.kind in selectedKinds,
                                   contentReady = contentReady,
                                   committing = false,
                                   interactionLocked = false,
                                   modifier = Modifier.weight(1f),
                                   onClick = {
                                       val updatedKinds = if (option.kind == "total") {
                                           allKinds
                                       } else if (option.kind in selectedKinds) {
                                           selectedKinds - option.kind
                                       } else {
                                           selectedKinds + option.kind
                                       }
                                       if (updatedKinds.isNotEmpty()) {
                                           selectedKinds = updatedKinds
                                           selectPassCategories(updatedKinds)
                                       }
                                   }
                               )

                               globalIndex += 1
                           }

                           val missing = (2 - row.size).coerceAtLeast(0)
                           for (i in 0 until missing) {
                               Spacer(Modifier.weight(1f))
                           }
                       }

                       Spacer(Modifier.height(12.dp))
                   }

               }
           }

           SakuraWashiInfectionLayer(Modifier.matchParentSize())
       }
   }
}

@Composable
private fun PassFocusOptionCardV23(
   option: FocusPassOption,
   index: Int,
   selected: Boolean,
   contentReady: Boolean,
   committing: Boolean,
   interactionLocked: Boolean,
   modifier: Modifier = Modifier,
   onClick: () -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
   val kind = passKindV23(index, option)
   val tone = passToneV23(kind, option.tone)
   val title = passTitleV23(kind, option)

   var entered by remember(option.kind) { mutableStateOf(false) }

   LaunchedEffect(option.kind, contentReady) {
       entered = false

       if (contentReady) {
           delay(90L + index * 110L)
       } else {
           delay(780L + index * 110L)
       }

       entered = true
   }

   val enterScale by animateFloatAsState(
       targetValue = if (entered) 1f else 0.86f,
       animationSpec = tween(620, easing = FastOutSlowInEasing),
       label = "pass-v25-card-enter-scale-${option.kind}"
   )

   val enterAlpha by animateFloatAsState(
       targetValue = if (entered) 1f else 0.72f,
       animationSpec = tween(520, easing = FastOutSlowInEasing),
       label = "pass-v25-card-enter-alpha-${option.kind}"
   )

   val idle = rememberInfiniteTransition(label = "pass-v25-card-idle-${option.kind}")

   val cardFloat by idle.animateFloat(
       initialValue = -10f,
       targetValue = 10f,
       animationSpec = infiniteRepeatable(
           animation = tween(2200 + index * 120, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v25-card-float-${option.kind}"
   )

   val cardTilt by idle.animateFloat(
       initialValue = -4.0f,
       targetValue = 4.0f,
       animationSpec = infiniteRepeatable(
           animation = tween(2600 + index * 100, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v25-card-tilt-${option.kind}"
   )

   val cardGlow by idle.animateFloat(
       initialValue = 0.26f,
       targetValue = 0.88f,
       animationSpec = infiniteRepeatable(
           animation = tween(1700 + index * 80, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v25-card-glow-${option.kind}"
   )

   val pressProgress by animateFloatAsState(
       targetValue = if (committing) 1f else 0f,
       animationSpec = tween(1120, easing = FastOutSlowInEasing),
       label = "pass-v25-card-press-${option.kind}"
   )

   val pressScale = if (pressProgress < 0.44f) {
       1f + (pressProgress / 0.44f) * 0.22f
   } else {
       1.22f - ((pressProgress - 0.44f) / 0.56f) * 0.18f
   }

   val pressLift = if (pressProgress < 0.44f) {
       - (pressProgress / 0.44f) * 34f
   } else {
       -34f + ((pressProgress - 0.44f) / 0.56f) * 28f
   }

   val pressTilt = (-12f + (index % 2) * 24f) * pressProgress

   Card(
       colors = CardDefaults.cardColors(
           containerColor = if (selected || committing) fgTheme.surfaceHigh else fgTheme.surfaceGlass
       ),
       shape = RoundedCornerShape(30.dp),
       modifier = modifier
           .height(186.dp)
           .graphicsLayer {
               alpha = enterAlpha
               scaleX = enterScale * pressScale
               scaleY = enterScale * pressScale
               translationY = cardFloat + pressLift
               rotationZ = cardTilt + pressTilt
           }
           .border(
               width = 1.dp,
               color = if (selected || committing) {
                   tone.copy(alpha = 0.58f + cardGlow * 0.34f + pressProgress * 0.22f)
               } else {
                   tone.copy(alpha = 0.30f + cardGlow * 0.22f)
               },
               shape = RoundedCornerShape(30.dp)
           )
           .clickable(enabled = !interactionLocked) { onClick() }
   ) {
       Box(
           modifier = Modifier
               .fillMaxSize()
               .background(
                   Brush.radialGradient(
                       listOf(
                           tone.copy(alpha = 0.13f + cardGlow * 0.13f + pressProgress * 0.16f),
                           Color.Transparent
                       )
                   )
               ),
           contentAlignment = Alignment.Center
       ) {
           Column(
               modifier = Modifier
                   .fillMaxSize()
                   .padding(14.dp),
               horizontalAlignment = Alignment.CenterHorizontally,
               verticalArrangement = Arrangement.Center
           ) {
               Box(
                   modifier = Modifier
                       .size(94.dp)
                       .clip(RoundedCornerShape(28.dp))
                       .background(
                           Brush.radialGradient(
                               listOf(
                                   tone.copy(alpha = 0.30f + cardGlow * 0.20f + pressProgress * 0.20f),
                                   tone.copy(alpha = 0.10f),
                                   Color.Transparent
                               )
                           )
                       )
                       .border(
                           1.dp,
                           tone.copy(alpha = 0.40f + cardGlow * 0.34f + pressProgress * 0.24f),
                           RoundedCornerShape(28.dp)
                       ),
                   contentAlignment = Alignment.Center
               ) {
                   PassIconV23(
                       kind = kind,
                       tone = tone,
                       selected = selected || committing,
                       entryReady = entered,
                       pressed = committing,
                       modifier = Modifier.size(64.dp)
                   )
               }

               Spacer(Modifier.height(13.dp))

               Text(
                   text = title,
                   color = fgTheme.text,
                   style = MaterialTheme.typography.titleSmall,
                   fontWeight = FontWeight.Black,
                   maxLines = 1
               )

               Spacer(Modifier.height(4.dp))

               Text(
                   text = when {
                       committing -> "ACTIVATING"
                       selected -> "ACTIVE"
                       else -> "Tap to focus"
                   },
                   color = if (selected || committing) tone else fgTheme.textMuted,
                   style = MaterialTheme.typography.labelSmall,
                   fontWeight = FontWeight.Black,
                   letterSpacing = 0.9.sp,
                   maxLines = 1
               )
           }
       }
   }
}





@Composable
internal fun PassIconV23(
   kind: String,
   tone: Color,
   modifier: Modifier = Modifier,
   selected: Boolean = false,
   entryReady: Boolean = true,
   pressed: Boolean = false
) {
   val idle = rememberInfiniteTransition(label = "pass-v24-icon-idle-$kind")

   val phase by idle.animateFloat(
       initialValue = 0f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(
               durationMillis = when (kind) {
                   "streaming" -> 1250
                   "gaming" -> 760
                   "shopping" -> 1180
                   "social" -> 1120
                   "nsfw" -> 520
                   "free" -> 1320
                   else -> 1300
               },
               easing = FastOutSlowInEasing
           ),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v24-icon-phase-$kind"
   )

   val enter by animateFloatAsState(
       targetValue = if (entryReady) 1f else 0.62f,
       animationSpec = tween(
           durationMillis = when (kind) {
               "shopping" -> 720
               "free" -> 760
               "streaming" -> 620
               "gaming" -> 520
               "social" -> 620
               "nsfw" -> 680
               else -> 600
           },
           easing = FastOutSlowInEasing
       ),
       label = "pass-v24-icon-enter-$kind"
   )

   val press by animateFloatAsState(
       targetValue = if (pressed) 1f else 0f,
       animationSpec = tween(1040, easing = FastOutSlowInEasing),
       label = "pass-v24-icon-press-$kind"
   )

   val entryX = when (kind) {
       "shopping" -> (1f - enter) * -54f
       "social" -> (1f - enter) * 16f
       else -> 0f
   }

   val entryY = when (kind) {
       "streaming" -> (1f - enter) * 26f
       "gaming" -> (1f - enter) * -22f
       "shopping" -> (1f - enter) * 4f
       "social" -> (1f - enter) * 18f
       "free" -> (1f - enter) * 18f
       else -> (1f - enter) * 10f
   }

   val idleX = when (kind) {
       "shopping" -> -10f + phase * 20f
       "social" -> -3f + phase * 6f
       else -> 0f
   }

   val idleY = when (kind) {
       "gaming" -> -6f + phase * 12f
       "shopping" -> -4f + phase * 8f
       "streaming" -> -2f + phase * 4f
       "free" -> -2f + phase * 4f
       else -> -2f + phase * 4f
   }

   val idleRot = when (kind) {
       "gaming" -> -8f + phase * 16f
       "free" -> -10f + phase * 20f
       "nsfw" -> -2.4f + phase * 4.8f
       else -> 0f
   }

   val pressScale = if (press < 0.44f) {
       1f + (press / 0.44f) * 0.22f
   } else {
       1.22f - ((press - 0.44f) / 0.56f) * 0.16f
   }

   val pressLift = if (press < 0.44f) {
       - (press / 0.44f) * 24f
   } else {
       -24f + ((press - 0.44f) / 0.56f) * 18f
   }

   val pressRot = when (kind) {
       "gaming" -> (-16f + phase * 32f) * press
       "shopping" -> (-9f + phase * 18f) * press
       "free" -> (-18f + phase * 36f) * press
       "nsfw" -> (-8f + phase * 16f) * press
       else -> (-7f + phase * 14f) * press
   }

   Canvas(
       modifier = modifier.graphicsLayer {
           alpha = 0.62f + enter * 0.38f
           translationX = entryX + idleX
           translationY = entryY + idleY + pressLift
           rotationZ = idleRot + pressRot
           scaleX = pressScale
           scaleY = pressScale
       }
   ) {
       val w = size.width
       val h = size.height
       val cx = w / 2f
       val cy = h / 2f
       val sw = w * if (selected) 0.080f else 0.064f
       val stroke = Stroke(width = sw, cap = StrokeCap.Round)
       val hot = tone.copy(alpha = 0.66f + phase * 0.30f + press * 0.18f)
       val mid = tone.copy(alpha = 0.40f + phase * 0.30f + press * 0.16f)
       val soft = tone.copy(alpha = 0.20f + phase * 0.22f + press * 0.16f)

       when (kind) {
           "streaming" -> {
               drawRoundRect(soft, topLeft = Offset(w * 0.12f, h * 0.24f), size = Size(w * 0.76f, h * 0.46f))
               drawRoundRect(tone, topLeft = Offset(w * 0.12f, h * 0.24f), size = Size(w * 0.76f, h * 0.46f), style = stroke)

               drawLine(tone.copy(alpha = 0.30f), Offset(w * 0.22f, h * 0.80f), Offset(w * 0.80f, h * 0.80f), strokeWidth = sw * 0.34f, cap = StrokeCap.Round)
               drawLine(hot, Offset(w * 0.22f, h * 0.80f), Offset(w * (0.22f + 0.58f * phase), h * 0.80f), strokeWidth = sw * 0.72f, cap = StrokeCap.Round)

               if (phase < 0.50f) {
                   drawLine(tone, Offset(w * 0.42f, h * 0.38f), Offset(w * 0.42f, h * 0.62f), strokeWidth = sw, cap = StrokeCap.Round)
                   drawLine(tone, Offset(w * 0.42f, h * 0.38f), Offset(w * 0.66f, cy), strokeWidth = sw, cap = StrokeCap.Round)
                   drawLine(tone, Offset(w * 0.42f, h * 0.62f), Offset(w * 0.66f, cy), strokeWidth = sw, cap = StrokeCap.Round)
               } else {
                   drawLine(tone, Offset(w * 0.43f, h * 0.38f), Offset(w * 0.43f, h * 0.62f), strokeWidth = sw * 0.86f, cap = StrokeCap.Round)
                   drawLine(tone, Offset(w * 0.59f, h * 0.38f), Offset(w * 0.59f, h * 0.62f), strokeWidth = sw * 0.86f, cap = StrokeCap.Round)
               }
           }

           "gaming" -> {
               drawRoundRect(soft, topLeft = Offset(w * 0.13f, h * 0.34f), size = Size(w * 0.74f, h * 0.32f))
               drawRoundRect(tone, topLeft = Offset(w * 0.13f, h * 0.34f), size = Size(w * 0.74f, h * 0.32f), style = stroke)

               drawLine(tone, Offset(w * 0.30f, h * 0.43f), Offset(w * 0.30f, h * 0.57f), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(tone, Offset(w * 0.23f, h * 0.50f), Offset(w * 0.37f, h * 0.50f), strokeWidth = sw, cap = StrokeCap.Round)

               drawCircle(tone.copy(alpha = if (phase > 0.55f) 1f else 0.36f), radius = sw * 0.88f, center = Offset(w * 0.64f, h * 0.44f))
               drawCircle(tone.copy(alpha = if (phase < 0.45f) 1f else 0.36f), radius = sw * 0.88f, center = Offset(w * 0.74f, h * 0.56f))
               drawCircle(tone.copy(alpha = 0.34f + phase * 0.38f), radius = sw * 0.64f, center = Offset(w * 0.58f, h * 0.56f))
           }

           "shopping" -> {
               drawLine(mid, Offset(w * 0.00f, h * 0.34f), Offset(w * 0.20f, h * 0.34f), strokeWidth = sw * 0.55f, cap = StrokeCap.Round)
               drawLine(mid.copy(alpha = 0.52f), Offset(w * 0.04f, h * 0.50f), Offset(w * 0.18f, h * 0.50f), strokeWidth = sw * 0.45f, cap = StrokeCap.Round)
               drawLine(mid.copy(alpha = 0.42f), Offset(w * 0.08f, h * 0.66f), Offset(w * 0.22f, h * 0.66f), strokeWidth = sw * 0.40f, cap = StrokeCap.Round)

               drawLine(tone, Offset(w * 0.23f, h * 0.28f), Offset(w * 0.33f, h * 0.28f), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(tone, Offset(w * 0.33f, h * 0.28f), Offset(w * 0.43f, h * 0.60f), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(tone, Offset(w * 0.38f, h * 0.41f), Offset(w * 0.84f, h * 0.41f), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(tone, Offset(w * 0.43f, h * 0.60f), Offset(w * 0.78f, h * 0.60f), strokeWidth = sw, cap = StrokeCap.Round)

               drawCircle(tone, radius = sw * (0.70f + phase * 0.18f), center = Offset(w * 0.50f, h * 0.77f))
               drawCircle(tone, radius = sw * (0.70f + phase * 0.18f), center = Offset(w * 0.72f, h * 0.77f))
           }

           "social" -> {
               drawRoundRect(soft, topLeft = Offset(w * 0.13f, h * 0.24f), size = Size(w * 0.74f, h * 0.36f))
               drawRoundRect(tone, topLeft = Offset(w * 0.13f, h * 0.24f), size = Size(w * 0.74f, h * 0.36f), style = stroke)
               drawLine(tone, Offset(w * 0.42f, h * 0.60f), Offset(w * 0.32f, h * 0.76f), strokeWidth = sw, cap = StrokeCap.Round)

               drawCircle(tone.copy(alpha = if (phase > 0.10f) 1f else 0.25f), radius = sw * 0.62f, center = Offset(w * 0.34f, h * 0.42f))
               drawCircle(tone.copy(alpha = if (phase > 0.36f) 1f else 0.25f), radius = sw * 0.62f, center = Offset(w * 0.50f, h * 0.42f))
               drawCircle(tone.copy(alpha = if (phase > 0.62f) 1f else 0.25f), radius = sw * 0.62f, center = Offset(w * 0.66f, h * 0.42f))
           }

           "nsfw" -> {
               val neon = if (phase > 0.48f) 1f else 0.34f

               drawCircle(
                   color = tone.copy(alpha = 0.24f + neon * 0.30f),
                   radius = w * 0.31f,
                   center = Offset(cx, h * 0.36f),
                   style = Stroke(width = sw * 0.62f, cap = StrokeCap.Round)
               )

               drawCircle(tone.copy(alpha = 0.86f + neon * 0.14f), radius = w * 0.18f, center = Offset(cx, h * 0.36f), style = stroke)
               drawLine(tone.copy(alpha = 0.86f + neon * 0.14f), Offset(cx, h * 0.54f), Offset(cx, h * 0.80f), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(tone.copy(alpha = 0.86f + neon * 0.14f), Offset(w * 0.39f, h * 0.69f), Offset(w * 0.61f, h * 0.69f), strokeWidth = sw, cap = StrokeCap.Round)
           }

           "free" -> {
               drawRoundRect(tone.copy(alpha = 0.10f), topLeft = Offset(w * 0.23f, h * 0.17f), size = Size(w * 0.48f, h * 0.64f))
               drawRoundRect(tone, topLeft = Offset(w * 0.23f, h * 0.17f), size = Size(w * 0.48f, h * 0.64f), style = stroke)

               val open = phase
               val hingeX = w * 0.27f
               val topY = h * 0.22f
               val botY = h * 0.77f
               val farX = w * (0.47f + open * 0.22f)
               val farTopY = h * (0.25f + open * 0.05f)
               val farBotY = h * (0.74f - open * 0.02f)

               drawLine(hot, Offset(hingeX, topY), Offset(farX, farTopY), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(hot, Offset(farX, farTopY), Offset(farX, farBotY), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(hot, Offset(farX, farBotY), Offset(hingeX, botY), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(hot.copy(alpha = 0.46f), Offset(hingeX, topY), Offset(hingeX, botY), strokeWidth = sw * 0.55f, cap = StrokeCap.Round)
               drawCircle(tone, radius = sw * 0.48f, center = Offset(w * (0.39f + open * 0.20f), h * 0.50f))
           }

           else -> {
               drawCircle(tone, radius = w * 0.18f, center = Offset(w * 0.34f, h * 0.38f), style = stroke)
               drawLine(tone, Offset(w * 0.47f, h * 0.50f), Offset(w * 0.82f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(tone, Offset(w * 0.64f, h * 0.61f), Offset(w * 0.59f, h * 0.74f), strokeWidth = sw, cap = StrokeCap.Round)
               drawLine(tone, Offset(w * 0.73f, h * 0.67f), Offset(w * 0.68f, h * 0.80f), strokeWidth = sw, cap = StrokeCap.Round)
           }
       }
   }
}

@Composable
internal fun QuickPassCommandDeckV28TabFocus(
   passOptions: List<FocusPassOption>,
   selectedPass: FocusPassOption,
   selectedPassCategories: Set<String>,
   passReason: String,
   passBudget: PassBudget,
   selectedMinutes: Int,
   untilCutoff: Boolean,
   remoteState: RemoteFocusState,
   passOperationResult: PassOperationResult?,
   openingDelaySeconds: Int,
   busy: Boolean,
   requestAllowedLocally: Boolean,
   selectPassCategories: (Set<String>) -> Unit,
   changeReason: (String) -> Unit,
   changeMinutes: (Int) -> Unit,
   changeUntilCutoff: (Boolean) -> Unit,
   requestPass: () -> Boolean,
   cancelPending: () -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
   val passTone = fgTheme.pass
   val selectedIndex = passOptions.indexOfFirst { it.kind == selectedPass.kind }.coerceAtLeast(0)
   val activeKind = passKindV23(selectedIndex, selectedPass)
   val activeTone = passToneV23(activeKind, selectedPass.tone)
   val canRequest = !busy && requestAllowedLocally && selectedPassCategories.isNotEmpty() && passBudget.available &&
       (!selectedPass.requiresReason || passReason.trim().isNotBlank())

   var showSelector by remember { mutableStateOf(false) }
   var iconPressed by remember { mutableStateOf(false) }
   var intentFocusMode by remember { mutableStateOf(false) }
   var chronographOpen by rememberSaveable { mutableStateOf(false) }

   var passRitualMode by remember { mutableStateOf<PassRitualModeV29?>(null) }
   var passRitualWaitingFor by remember { mutableStateOf<PassOperation?>(null) }
   var passRitualOperation by remember { mutableStateOf(PassOperation.REQUEST) }
   var passRitualBaselineRevision by remember { mutableStateOf(0L) }
   var passRitualPreviousOpensAt by remember { mutableStateOf(0L) }
   var passRitualResult by remember { mutableStateOf<RemoteFocusState?>(null) }
   var passRitualMinElapsed by remember { mutableStateOf(false) }
   var passRitualStartedAtMs by remember { mutableStateOf(0L) }

   LaunchedEffect(iconPressed) {
       if (iconPressed) {
           delay(150)
           iconPressed = false
       }
   }

   LaunchedEffect(
       passOperationResult,
       passRitualWaitingFor,
       passRitualMinElapsed,
       remoteState
   ) {
       val completed = passRitualWaitingFor?.let { operation ->
           completedPassOperation(passOperationResult, passRitualBaselineRevision, operation)
       }
       if (completed != null && passRitualMinElapsed) {
           passRitualWaitingFor = null
           passRitualResult = completed.state
           passRitualMode = passOperationMode(completed)
       }
       passRitualMode?.let { mode ->
           val reconciled = reconciledPassMode(mode, passRitualOperation, remoteState, passRitualPreviousOpensAt)
           if (reconciled != mode) {
               passRitualResult = remoteState
               passRitualMode = reconciled
           }
       }
   }

   LaunchedEffect(passRitualWaitingFor, passRitualBaselineRevision) {
       if (passRitualWaitingFor != null) {
           passRitualMinElapsed = false
           delay(900)
           if (passRitualWaitingFor != null) {
               passRitualMinElapsed = true
           }
       } else {
           passRitualMinElapsed = false
       }
   }



   val idle = rememberInfiniteTransition(label = "pass-v28-main-idle")

   val glow by idle.animateFloat(
       initialValue = 0.18f,
       targetValue = 0.72f,
       animationSpec = infiniteRepeatable(
           animation = tween(2100, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v28-main-glow"
   )

   val floatY by idle.animateFloat(
       initialValue = -4f,
       targetValue = 4f,
       animationSpec = infiniteRepeatable(
           animation = tween(2300, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v28-main-float"
   )

   val iconScale by animateFloatAsState(
       targetValue = if (iconPressed) 0.94f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMedium
       ),
       label = "pass-v28-main-icon-press"
   )

   val panelGlow by animateFloatAsState(
       targetValue = if (intentFocusMode) 0.78f else 0.34f,
       animationSpec = tween(900, easing = FastOutSlowInEasing),
       label = "pass-v28-panel-focus-glow"
   )

   Box(
       modifier = Modifier
           .fillMaxWidth()
           .clip(RoundedCornerShape(34.dp))
   ) {
       Card(
           colors = CardDefaults.cardColors(containerColor = fgTheme.surface),
           shape = RoundedCornerShape(34.dp),
           modifier = Modifier
               .fillMaxWidth()
               .border(
                   width = 1.dp,
                   brush = Brush.linearGradient(
                       listOf(
                           activeTone.copy(alpha = panelGlow),
                           passTone.copy(alpha = 0.20f),
                           fgTheme.border
                       )
                   ),
                   shape = RoundedCornerShape(34.dp)
               )
       ) {
           Column(Modifier.padding(22.dp)) {
               AnimatedVisibility(
                   visible = !chronographOpen,
                   enter = fadeIn(tween(720)) + expandVertically(tween(760)),
                   exit = fadeOut(tween(380)) + shrinkVertically(tween(520))
               ) {
                   Column {
               AnimatedVisibility(
                   visible = !intentFocusMode,
                   enter = fadeIn(tween(820)) + expandVertically(tween(820)),
                   exit = fadeOut(tween(560)) + shrinkVertically(tween(560))
               ) {
                   Column {
                       Row(
                           modifier = Modifier.fillMaxWidth(),
                           verticalAlignment = Alignment.CenterVertically,
                           horizontalArrangement = Arrangement.SpaceBetween
                       ) {
                           Column(modifier = Modifier.weight(1f)) {
                               Text(
                                   text = "Pass Keyring",
                                   color = fgTheme.text,
                                   style = MaterialTheme.typography.headlineSmall,
                                   fontWeight = FontWeight.Black
                               )

                               Spacer(Modifier.height(5.dp))

                               Text(
                                   text = "Tap the emblem to switch access focus",
                                   color = fgTheme.textMuted,
                                   style = MaterialTheme.typography.bodyMedium,
                                   fontWeight = FontWeight.Bold
                               )
                           }

                           MiniStatusPillV4(
                               text = if (canRequest) "READY" else "LOCKED",
                               tone = if (canRequest) passTone else fgTheme.warning
                           )
                       }

                       Spacer(Modifier.height(22.dp))

                       Row(
                           modifier = Modifier.fillMaxWidth(),
                           verticalAlignment = Alignment.CenterVertically,
                           horizontalArrangement = Arrangement.spacedBy(18.dp)
                       ) {
                           Box(
                               modifier = Modifier
                                   .size(108.dp)
                                   .graphicsLayer {
                                       scaleX = iconScale
                                       scaleY = iconScale
                                       translationY = floatY
                                   }
                                   .clip(RoundedCornerShape(34.dp))
                                   .background(
                                       Brush.radialGradient(
                                           listOf(
                                               activeTone.copy(alpha = 0.20f + glow * 0.20f),
                                               activeTone.copy(alpha = 0.06f),
                                               Color.Transparent
                                           )
                                       )
                                   )
                                   .border(
                                       1.dp,
                                       activeTone.copy(alpha = 0.38f + glow * 0.36f),
                                       RoundedCornerShape(34.dp)
                                   )
                                   .clickable(enabled = !busy) {
                                       iconPressed = true
                                       showSelector = true
                                   },
                               contentAlignment = Alignment.Center
                           ) {
                               Box(
                                   modifier = Modifier
                                       .matchParentSize()
                                       .padding(10.dp)
                                       .border(
                                           1.dp,
                                           activeTone.copy(alpha = 0.12f + glow * 0.18f),
                                           RoundedCornerShape(28.dp)
                                       )
                               )

                               PassIconV23(
                                   kind = activeKind,
                                   tone = activeTone,
                                   selected = true,
                                   entryReady = true,
                                   pressed = false,
                                   modifier = Modifier.size(66.dp)
                               )
                           }

                           Column(modifier = Modifier.weight(1f)) {
                               Text(
                                   text = "ACTIVE FOCUS",
                                   color = passTone,
                                   style = MaterialTheme.typography.labelSmall,
                                   fontWeight = FontWeight.Black,
                                   letterSpacing = 1.35.sp
                               )

                               Spacer(Modifier.height(7.dp))

                               AnimatedContent(
                                   targetState = selectedPass,
                                   label = "pass-v28-active-copy"
                               ) { pass ->
                                   Column {
                                       Text(
                                           text = pass.label,
                                           color = fgTheme.text,
                                           style = MaterialTheme.typography.headlineSmall,
                                           fontWeight = FontWeight.Black,
                                           maxLines = 1
                                       )

                                       Spacer(Modifier.height(5.dp))

                                       Text(
                                           text = pass.detail,
                                           color = fgTheme.textMuted,
                                           style = MaterialTheme.typography.bodySmall,
                                           fontWeight = FontWeight.Bold,
                                           maxLines = 3
                                       )
                                   }
                               }

                               Spacer(Modifier.height(10.dp))

                               Text(
                                   text = "Press emblem · choose category",
                                   color = activeTone,
                                   style = MaterialTheme.typography.labelSmall,
                                   fontWeight = FontWeight.Black,
                                   letterSpacing = 0.75.sp
                               )
                           }
                       }

                       Spacer(Modifier.height(22.dp))

                       Box(
                           modifier = Modifier
                               .fillMaxWidth()
                               .height(1.dp)
                               .background(fgTheme.border)
                       )

                       Spacer(Modifier.height(16.dp))
                   }
               }

               AnimatedVisibility(
                   visible = intentFocusMode,
                   enter = fadeIn(tween(900)) + expandVertically(tween(900)),
                   exit = fadeOut(tween(500)) + shrinkVertically(tween(500))
               ) {
                   Column {
                       PassFocusModeRailV28(tone = activeTone)

                       Spacer(Modifier.height(14.dp))

                       Row(
                           modifier = Modifier.fillMaxWidth(),
                           verticalAlignment = Alignment.CenterVertically,
                           horizontalArrangement = Arrangement.SpaceBetween
                       ) {
                           Column(modifier = Modifier.weight(1f)) {
                               Text(
                                   text = "Intent Focus",
                                   color = fgTheme.text,
                                   style = MaterialTheme.typography.headlineSmall,
                                   fontWeight = FontWeight.Black
                               )

                               Spacer(Modifier.height(6.dp))

                               Text(
                                   text = "${selectedPass.label} · canal de intención activo",
                                   color = activeTone,
                                   style = MaterialTheme.typography.bodyMedium,
                                   fontWeight = FontWeight.Bold,
                                   maxLines = 1
                               )
                           }

                           PassIntentDoneButton(activeTone){intentFocusMode=false}
                       }

                       Spacer(Modifier.height(18.dp))
                   }
               }

               PassIntentDockV28(
                   value = passReason,
                   onValueChange = changeReason,
                   enabled = !busy,
                   requiresReason = selectedPass.requiresReason,
                   prompt = selectedPass.prompt,
                   tone = activeTone,
                   focusMode = intentFocusMode,
                   onFocusModeChange = { intentFocusMode = it },
                   modifier = Modifier.fillMaxWidth()
               )

               AnimatedVisibility(
                   visible = selectedPass.requiresReason && passReason.trim().isBlank() && !intentFocusMode,
                   enter = fadeIn(tween(420)) + expandVertically(tween(420)),
                   exit = fadeOut(tween(260)) + shrinkVertically(tween(260))
               ) {
                   Column {
                       Spacer(Modifier.height(8.dp))

                       Text(
                           text = "Este pass necesita intención clara antes de abrir.",
                           color = fgTheme.warning,
                           style = MaterialTheme.typography.bodySmall,
                           fontWeight = FontWeight.Bold
                       )
                   }
               }

               AnimatedVisibility(
                   visible = !intentFocusMode,
                   enter = fadeIn(tween(820)) + expandVertically(tween(820)),
                   exit = fadeOut(tween(520)) + shrinkVertically(tween(520))
               ) {
                   Column {
                       Spacer(Modifier.height(16.dp))

                       SealActionButtonV50(
                           label = if (passBudget.available) {
                               "Calibrar ${selectedPass.label}"
                           } else when (passBudget.unavailableReason) {
                               "pass_active" -> "Ya existe un pass activo"
                               "credits_exhausted" -> "Sin llaves disponibles"
                               "cutoff_reached" -> "Sello nocturno activo"
                               "night_restriction" -> "Pases cerrados de 22:00 a 06:00"
                               "weekend_auto" -> "Fin de semana abierto sin llaves"
                               "not_earned_yet" -> "Disponible desde las 06:00"
                               else -> "Cronógrafo en reposo"
                           },
                           mode = "pending",
                           tone = passSemanticToneV59(selectedPass.label, selectedPass.tone, LocalFocusGatePalette.current),
                           enabled = canRequest,
                           modifier = Modifier.fillMaxWidth(),
                           onClick = { chronographOpen = true }
                       )


                       // Cancel moved to PassRitualOverlayV29.
                   }
               }
                   }
               }

               AnimatedVisibility(
                   visible = chronographOpen,
                   enter = fadeIn(tween(760)) + expandVertically(tween(820)),
                   exit = fadeOut(tween(420)) + shrinkVertically(tween(560))
               ) {
                   PassChronographPanel(
                       budget = passBudget,
                       selectedMinutes = selectedMinutes,
                       untilCutoff = untilCutoff,
                       enabled = canRequest,
                       onMinutesChange = changeMinutes,
                       onUntilCutoffChange = changeUntilCutoff,
                       onBack = { chronographOpen = false },
                       onSeal = {
                           if (passRitualMode == null && passRitualWaitingFor == null && requestPass()) {
                               passRitualMode = PassRitualModeV29.NEGOTIATING
                               passRitualWaitingFor = PassOperation.REQUEST
                               passRitualOperation = PassOperation.REQUEST
                               passRitualBaselineRevision = passOperationResult?.revision ?: 0L
                               passRitualPreviousOpensAt = remoteState.passOpensAtEpochSeconds
                               passRitualResult = null
                               passRitualStartedAtMs = System.currentTimeMillis()
                           }
                       }
                   )
               }
           }
       }

       val ritualMode = passRitualMode

       if (ritualMode != null) {
           PassRitualOverlayV29(
               mode = ritualMode,
               passLabel = selectedPass.label,
               grantedMinutes = passRitualResult?.currentPassGrantedMinutes?.takeIf { it > 0 } ?: selectedMinutes,
               deniedMessage = passRitualResult?.error,
               startedAtMillis = passRitualStartedAtMs,
               opensInSeconds = remoteState.opensInSeconds,
               openingDelaySeconds = openingDelaySeconds,
               onCancel = {
                   passRitualWaitingFor = PassOperation.CANCEL
                   passRitualOperation = PassOperation.CANCEL
                   passRitualBaselineRevision = passOperationResult?.revision ?: 0L
                   passRitualResult = null
                   passRitualMode = PassRitualModeV29.CANCELLING
                   cancelPending()
               },
               onDismiss = {
                   passRitualMode = null
                   passRitualWaitingFor = null
                   passRitualResult = null
                   if (remoteState.ok && remoteState.mode in setOf("pending", "open")) {
                       chronographOpen = false
                   }
               },
               modifier = Modifier.fillMaxSize()
           )
       }
   }

   if (showSelector && !intentFocusMode) {
       PassFocusSelectorDialogV23(
           passOptions = passOptions,
           selectedPassCategories = selectedPassCategories,
           selectPassCategories = selectPassCategories,
           dismiss = { showSelector = false }
       )
   }
}

@Composable
private fun PassIntentDockV28(
   value: String,
   onValueChange: (String) -> Unit,
   enabled: Boolean,
   requiresReason: Boolean,
   prompt: String,
   tone: Color,
   focusMode: Boolean,
   onFocusModeChange: (Boolean) -> Unit,
   modifier: Modifier = Modifier
) {
   val fgTheme = LocalFocusGatePalette.current
   var realInputReady by remember { mutableStateOf(false) }
   val focusRequester = remember { FocusRequester() }
   val focusManager = LocalFocusManager.current
   val hasText = value.trim().isNotEmpty()

   fun exitFocusMode() {
       focusManager.clearFocus(force = true)
       onFocusModeChange(false)
   }

   BackHandler(enabled = focusMode) {
       exitFocusMode()
   }

   LaunchedEffect(focusMode) {
       if (focusMode) {
           realInputReady = false
           delay(420)
           realInputReady = true
       } else {
           realInputReady = false
           focusManager.clearFocus(force = true)
       }
   }

   LaunchedEffect(realInputReady, focusMode) {
       if (focusMode && realInputReady && enabled) {
           delay(90)
           focusRequester.requestFocus()
       }
   }

   val statusText = when {
       requiresReason && !hasText -> "REQUIRED"
       requiresReason && hasText -> "ARMED"
       !requiresReason && hasText -> "NOTED"
       else -> "OPTIONAL"
   }

   val statusTone = when {
       requiresReason && !hasText -> fgTheme.warning
       requiresReason && hasText -> fgTheme.pass
       !requiresReason && hasText -> tone
       else -> fgTheme.textMuted
   }

   Column(
       modifier = modifier.fillMaxWidth()
   ) {
       AnimatedVisibility(
           visible = !focusMode,
           enter = fadeIn(tween(760)) + expandVertically(tween(760)),
           exit = fadeOut(tween(420)) + shrinkVertically(tween(420))
       ) {
           Column {
               Row(
                   modifier = Modifier.fillMaxWidth(),
                   verticalAlignment = Alignment.CenterVertically,
                   horizontalArrangement = Arrangement.SpaceBetween
               ) {
                   Row(verticalAlignment = Alignment.CenterVertically) {
                       Box(
                           modifier = Modifier
                               .size(9.dp)
                               .clip(CircleShape)
                               .background(statusTone.copy(alpha = 0.70f))
                       )

                       Spacer(Modifier.width(10.dp))

                       Text(
                           text = "Intent Dock",
                           color = tone,
                           style = MaterialTheme.typography.labelLarge,
                           fontWeight = FontWeight.Black
                       )
                   }

                   Text(
                       text = statusText,
                       color = statusTone,
                       style = MaterialTheme.typography.labelSmall,
                       fontWeight = FontWeight.Black,
                       letterSpacing = 1.0.sp
                   )
               }

               Spacer(Modifier.height(8.dp))

               Text(
                   text = "Pass intention channel",
                   color = fgTheme.text,
                   style = MaterialTheme.typography.titleMedium,
                   fontWeight = FontWeight.Black
               )

               Spacer(Modifier.height(6.dp))

               Text(
                   text = if (requiresReason) {
                       "Este pass necesita una intención clara antes de abrir."
                   } else {
                       "Puedes dejar una nota antes de abrir esta compuerta."
                   },
                   color = fgTheme.textMuted,
                   style = MaterialTheme.typography.bodySmall,
                   fontWeight = FontWeight.Bold
               )

               Spacer(Modifier.height(14.dp))

               FakePassIntentFieldV28(
                   label = if (requiresReason) "Intención requerida" else "Intención opcional",
                   value = value.ifBlank { "Describe por qué vas a abrir este pass…" },
                   muted = value.isBlank(),
                   tone = tone,
                   onClick = {
                       if (enabled) onFocusModeChange(true)
                   }
               )
           }
       }

       AnimatedVisibility(
           visible = focusMode,
           enter = fadeIn(tween(860)) + expandVertically(tween(860)),
           exit = fadeOut(tween(520)) + shrinkVertically(tween(520))
       ) {
           Column {
               if (realInputReady) {
                   RealPassIntentInputFieldV28(
                       value = value,
                       onValueChange = onValueChange,
                       label = if (requiresReason) "Intención requerida" else "Intención opcional",
                       placeholder = prompt,
                       focusRequester = focusRequester,
                       tone = tone,
                       statusTone = statusTone,
                       enabled = enabled
                   )
               } else {
                   FakePassFocusPlaceholderV28(
                       label = if (requiresReason) "Intención requerida" else "Intención opcional",
                       placeholder = prompt,
                       tone = tone
                   )
               }
           }

       }
   }
}







@Composable
private fun PassSelectorCloseButton(enabled:Boolean,onClick:()->Unit){
   val fg=LocalFocusGatePalette.current;val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState()
   Box(Modifier.size(50.dp),contentAlignment=Alignment.Center){
      Box(Modifier.size(42.dp).graphicsLayer{scaleX=if(held)1.14f else 1f;scaleY=scaleX;rotationZ=if(held)8f else 0f}
         .clip(CircleShape).background(fg.surfaceGlass).border(1.dp,fg.textMuted.copy(alpha=if(held).42f else .14f),CircleShape)
         .clickable(enabled=enabled,interactionSource=interaction,indication=null,onClick=onClick),contentAlignment=Alignment.Center){
         Canvas(Modifier.size(21.dp)){val sw=2.dp.toPx();val spread=if(held).08f else 0f;drawLine(fg.textMuted,Offset(size.width*(.22f-spread),size.height*(.22f-spread)),Offset(size.width*(.78f+spread),size.height*(.78f+spread)),sw,StrokeCap.Round);drawLine(fg.textMuted,Offset(size.width*(.78f+spread),size.height*(.22f-spread)),Offset(size.width*(.22f-spread),size.height*(.78f+spread)),sw,StrokeCap.Round)}
      }
   }
}

@Composable
private fun PassIntentDoneButton(tone:Color,onClick:()->Unit){
   val fg=LocalFocusGatePalette.current;val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState()
   Row(Modifier.graphicsLayer{scaleX=if(held)1.08f else 1f;scaleY=if(held)1.08f else 1f}.clip(RoundedCornerShape(16.dp)).background(fg.surfaceGlass).border(1.dp,tone.copy(alpha=if(held).66f else .34f),RoundedCornerShape(16.dp)).clickable(interactionSource=interaction,indication=null,onClick=onClick).padding(horizontal=11.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
      Canvas(Modifier.size(18.dp)){val sw=2.dp.toPx();drawLine(tone,Offset(size.width*.16f,size.height*(.52f+(if(held).08f else 0f))),Offset(size.width*.40f,size.height*.76f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.40f,size.height*.76f),Offset(size.width*.84f,size.height*(.25f-(if(held).06f else 0f))),sw,StrokeCap.Round)};Spacer(Modifier.width(6.dp));Text("DONE",color=tone,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,letterSpacing=.8.sp)
   }
}

@Composable
private fun PassRitualCloseButton(tone:Color,onClick:()->Unit){
   val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState()
   Row(Modifier.graphicsLayer{translationX=if(held)4f else 0f;scaleX=if(held)1.06f else 1f;scaleY=if(held)1.06f else 1f}.clip(RoundedCornerShape(16.dp)).background(tone.copy(alpha=if(held).17f else .10f)).border(1.dp,tone.copy(alpha=if(held).58f else .26f),RoundedCornerShape(16.dp)).clickable(interactionSource=interaction,indication=null,onClick=onClick).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically){
      Canvas(Modifier.size(18.dp)){val sw=1.8.dp.toPx();drawArc(tone,-70f,230f,false,style=Stroke(sw,cap=StrokeCap.Round));val x=size.width*(if(held).88f else .70f);drawLine(tone,Offset(size.width*.42f,size.height*.5f),Offset(x,size.height*.5f),sw,StrokeCap.Round);drawLine(tone,Offset(x-size.width*.13f,size.height*.36f),Offset(x,size.height*.5f),sw,StrokeCap.Round);drawLine(tone,Offset(x-size.width*.13f,size.height*.64f),Offset(x,size.height*.5f),sw,StrokeCap.Round)};Spacer(Modifier.width(7.dp));Text("Cerrar",color=tone,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,letterSpacing=.7.sp)
   }
}

@Composable
private fun FakePassIntentFieldV28(
   label: String,
   value: String,
   muted: Boolean,
   tone: Color,
   onClick: () -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
   val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState()
   val infinite = rememberInfiniteTransition(label = "pass-v33-fake-field-$label")
   val glow by infinite.animateFloat(
       initialValue = 0.16f,
       targetValue = 0.30f,
       animationSpec = infiniteRepeatable(
           animation = tween(2300, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v33-fake-field-glow"
   )

   Box(
       modifier = Modifier
           .fillMaxWidth()
           .height(66.dp)
           .clip(RoundedCornerShape(20.dp))
           .background(fgTheme.surfaceGlass)
           .border(
               1.dp,
               tone.copy(alpha = glow),
               RoundedCornerShape(20.dp)
           )
           .graphicsLayer{scaleX=if(held)1.025f else 1f;scaleY=if(held)1.025f else 1f}
           .clickable(interactionSource=interaction,indication=null) { onClick() }
           .padding(horizontal = 15.dp),
       contentAlignment = Alignment.CenterStart
   ) {
       Column {
           Text(
               text = label,
               color = tone.copy(alpha = 0.82f),
               style = MaterialTheme.typography.labelSmall,
               fontWeight = FontWeight.Black
           )

           Spacer(Modifier.height(4.dp))

           Text(
               text = value,
               color = if (muted) fgTheme.borderStrong else fgTheme.text,
               style = MaterialTheme.typography.bodyMedium,
               fontWeight = FontWeight.Bold,
               maxLines = 1
           )
       }
       Canvas(Modifier.align(Alignment.CenterEnd).size(30.dp).graphicsLayer{scaleX=if(held)1.18f else 1f;scaleY=scaleX}) {
           val sw=1.5.dp.toPx();val p=if(held)1f else glow
           drawArc(tone.copy(alpha=.42f+p*.45f),-70f,220f,false,style=Stroke(sw,cap=StrokeCap.Round))
           drawCircle(tone.copy(alpha=.18f+p*.30f),size.minDimension*(.19f+.07f*p))
           drawCircle(tone,2.dp.toPx(),Offset(size.width*(.72f-.18f*p),size.height*.30f))
       }
   }
}



@Composable
private fun FakePassFocusPlaceholderV28(
   label: String,
   placeholder: String,
   tone: Color
) {
   val fgTheme = LocalFocusGatePalette.current
   val infinite = rememberInfiniteTransition(label = "pass-v33-fake-focus-placeholder")
   val glow by infinite.animateFloat(
       initialValue = 0.56f,
       targetValue = 0.84f,
       animationSpec = infiniteRepeatable(
           animation = tween(1850, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v33-fake-focus-glow"
   )

   Box(
       modifier = Modifier
           .fillMaxWidth()
           .height(96.dp)
           .clip(RoundedCornerShape(22.dp))
           .background(fgTheme.surfaceGlass)
           .border(
               1.dp,
               tone.copy(alpha = glow),
               RoundedCornerShape(22.dp)
           )
   ) {
       Box(
           modifier = Modifier
               .fillMaxWidth()
               .height(2.dp)
               .background(
                   Brush.horizontalGradient(
                       listOf(
                           Color.Transparent,
                           tone.copy(alpha = 0.82f),
                           Color.Transparent
                       )
                   )
               )
       )

       Text(
           text = label,
           color = tone,
           style = MaterialTheme.typography.labelSmall,
           fontWeight = FontWeight.Black,
           modifier = Modifier
               .align(Alignment.TopStart)
               .padding(start = 16.dp, top = 10.dp)
       )

       Text(
           text = placeholder,
           color = fgTheme.borderStrong,
           style = MaterialTheme.typography.bodyMedium,
           fontWeight = FontWeight.Bold,
           modifier = Modifier
               .align(Alignment.BottomStart)
               .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
           maxLines = 2
       )
   }
}



@Composable
private fun RealPassIntentInputFieldV28(
   value: String,
   onValueChange: (String) -> Unit,
   label: String,
   placeholder: String,
   focusRequester: FocusRequester,
   tone: Color,
   statusTone: Color,
   enabled: Boolean,
   onFocusedChange: (Boolean) -> Unit = {}
) {
   val fgTheme = LocalFocusGatePalette.current
   var focused by remember { mutableStateOf(false) }

   val borderAlpha by animateFloatAsState(
       targetValue = if (focused) 0.86f else 0.58f,
       animationSpec = tween(300, easing = FastOutSlowInEasing),
       label = "pass-v33-real-input-border"
   )

   Box(
       modifier = Modifier
           .fillMaxWidth()
           .clip(RoundedCornerShape(22.dp))
           .background(passIntentInputSurfaceV69(fgTheme))
           .border(
               1.dp,
               tone.copy(alpha = borderAlpha),
               RoundedCornerShape(22.dp)
           )
           .padding(horizontal = 16.dp, vertical = 13.dp)
   ) {
       Column {
           Row(
               modifier = Modifier.fillMaxWidth(),
               verticalAlignment = Alignment.CenterVertically,
               horizontalArrangement = Arrangement.SpaceBetween
           ) {
               Text(
                   text = label,
                   color = tone,
                   style = MaterialTheme.typography.labelSmall,
                   fontWeight = FontWeight.Black
               )

               Text(
                   text = "${value.length}/180",
                   color = if (value.length > 150) Color(0xFFEBCB8B) else statusTone,
                   style = MaterialTheme.typography.labelSmall,
                   fontWeight = FontWeight.Black,
                   letterSpacing = 0.6.sp
               )
           }

           Spacer(Modifier.height(9.dp))

           Box(
               modifier = Modifier
                   .fillMaxWidth()
                   .heightIn(min = 82.dp)
           ) {
               if (value.isBlank()) {
                   Text(
                       text = placeholder,
                       color = fgTheme.textSubtle,
                       style = MaterialTheme.typography.bodyMedium,
                       fontWeight = FontWeight.Bold,
                       modifier = Modifier.padding(top = 1.dp),
                       maxLines = 3
                   )
               }

               BasicTextField(
                   value = value,
                   onValueChange = { onValueChange(it.take(180)) },
                   enabled = enabled,
                   modifier = Modifier
                       .fillMaxWidth()
                       .heightIn(min = 82.dp)
                       .focusRequester(focusRequester)
                       .onFocusChanged {
                           focused = it.isFocused
                           onFocusedChange(it.isFocused)
                       },
                   textStyle = MaterialTheme.typography.bodyMedium.copy(
                       color = passIntentInputTextColorV69(fgTheme),
                       fontWeight = FontWeight.Bold
                   ),
                   cursorBrush = SolidColor(tone),
                   minLines = 3,
                   maxLines = 4
               )
           }
       }
   }
}

internal fun passIntentInputSurfaceV69(fg: FocusGatePalette): Color =
   if (fg.isLight) fg.surfaceHigh else Color(0x20111827)

internal fun passIntentInputTextColorV69(fg: FocusGatePalette): Color = fg.text



@Composable
private fun PassFocusModeRailV28(tone: Color) {
   val infinite = rememberInfiniteTransition(label = "pass-v28-focus-rail")
   val alpha by infinite.animateFloat(
       initialValue = 0.28f,
       targetValue = 0.92f,
       animationSpec = infiniteRepeatable(
           animation = tween(1300, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "pass-v28-focus-rail-alpha"
   )

   Row(
       modifier = Modifier.fillMaxWidth(),
       verticalAlignment = Alignment.CenterVertically
   ) {
       repeat(8) { i ->
           Box(
               modifier = Modifier
                   .weight(1f)
                   .height(3.dp)
                   .clip(RoundedCornerShape(99.dp))
                   .background(
                       tone.copy(
                           alpha = (0.16f + alpha * 0.46f) * (1f - i * 0.055f)
                       )
                   )
           )

           if (i != 7) {
               Spacer(Modifier.width(5.dp))
           }
       }
   }
}

internal const val PASS_RITUAL_EXIT_MILLIS = 1_080L
internal const val PASS_STANDARD_ARTIFICIAL_DELAY_SECONDS = 109

private fun formatRitualMinutes(minutes: Int): String = when {
   minutes % 60 == 0 && minutes > 0 -> "${minutes / 60} h"
   minutes > 60 -> "${minutes / 60} h ${minutes % 60} min"
   else -> "$minutes min"
}

@Composable
private fun PassRitualOverlayV29(
   mode: PassRitualModeV29,
   passLabel: String,
   grantedMinutes: Int,
   deniedMessage: String?,
   startedAtMillis: Long,
   opensInSeconds: Int,
   openingDelaySeconds: Int,
   onCancel: () -> Unit,
   onDismiss: () -> Unit,
   modifier: Modifier = Modifier
) {
   val fgTheme = LocalFocusGatePalette.current
   var visible by remember { mutableStateOf(false) }
   var closing by remember { mutableStateOf(false) }
   var nowMs by remember(mode, startedAtMillis) { mutableStateOf(System.currentTimeMillis()) }
   var displayedOpensInSeconds by remember(mode) { mutableStateOf(opensInSeconds) }

   LaunchedEffect(Unit) {
       delay(80)
       visible = true
   }

   LaunchedEffect(mode, startedAtMillis) {
       while (mode == PassRitualModeV29.NEGOTIATING) {
           nowMs = System.currentTimeMillis()
           delay(1000)
       }
   }

   LaunchedEffect(mode, opensInSeconds) {
       displayedOpensInSeconds = opensInSeconds.coerceAtLeast(0)
       while (
           mode == PassRitualModeV29.PENDING &&
           displayedOpensInSeconds > 0
       ) {
           delay(1000)
           displayedOpensInSeconds = (displayedOpensInSeconds - 1).coerceAtLeast(0)
       }
   }

   LaunchedEffect(mode) {
       if (mode == PassRitualModeV29.OPEN) {
           delay(2600)
           closing = true
       }
   }

   LaunchedEffect(closing) {
       if (closing) {
           visible = false
           // The Dialog must leave composition after its longest exit animation.
           // Otherwise its now-transparent full-screen window keeps consuming taps.
           delay(PASS_RITUAL_EXIT_MILLIS)
           onDismiss()
       }
   }

   val tone = when (mode) {
       PassRitualModeV29.NEGOTIATING -> fgTheme.warning
       PassRitualModeV29.PENDING -> fgTheme.warning
       PassRitualModeV29.OPEN -> fgTheme.pass
       PassRitualModeV29.DENIED -> fgTheme.danger
       PassRitualModeV29.VERIFYING, PassRitualModeV29.CANCELLING -> fgTheme.warning
       PassRitualModeV29.CANCELLED -> fgTheme.textMuted
   }

   val title = when (mode) {
       PassRitualModeV29.NEGOTIATING -> "Negociando pass"
       PassRitualModeV29.PENDING -> "Pass sellado"
       PassRitualModeV29.OPEN -> "Pass abierto"
       PassRitualModeV29.DENIED -> "Acceso denegado"
       PassRitualModeV29.VERIFYING -> "Confirmando estado"
       PassRitualModeV29.CANCELLING -> "Cancelando pass"
       PassRitualModeV29.CANCELLED -> "Pass cancelado"
   }

   val subtitle = when (mode) {
       PassRitualModeV29.NEGOTIATING -> "Validando intención y disponibilidad para " + passLabel
       PassRitualModeV29.PENDING -> "La compuerta abrirá cuando termine el sello de seguridad."
       PassRitualModeV29.OPEN -> "$passLabel · ${formatRitualMinutes(grantedMinutes)} disponibles desde ahora"
       PassRitualModeV29.DENIED -> deniedMessage?.takeIf { it.isNotBlank() }
           ?: "El servidor rechazó la solicitud. Tu calibración sigue intacta."
       PassRitualModeV29.VERIFYING -> "Todavía no se confirmó el resultado. Estamos sincronizando el estado de la compuerta."
       PassRitualModeV29.CANCELLING -> "Esperando la confirmación del servidor antes de dar el pass por cancelado."
       PassRitualModeV29.CANCELLED -> "El servidor confirmó la cancelación. La compuerta sigue sellada."
   }

   val elapsedSeconds = if (startedAtMillis > 0L) {
       ((nowMs - startedAtMillis) / 1000L).toInt().coerceAtLeast(0)
   } else {
       0
   }

   val remainingSeconds = when (mode) {
       PassRitualModeV29.PENDING -> displayedOpensInSeconds
       PassRitualModeV29.NEGOTIATING -> openingDelaySeconds
       else -> 0
   }
   val mm = remainingSeconds / 60
   val ss = remainingSeconds % 60
   val timerText = "%02d:%02d".format(mm, ss)
   val progress = when (mode) {
       PassRitualModeV29.PENDING -> {
           1f - (remainingSeconds.toFloat() / openingDelaySeconds.coerceAtLeast(1).toFloat())
       }
       PassRitualModeV29.NEGOTIATING -> {
           (elapsedSeconds.toFloat() / openingDelaySeconds.coerceAtLeast(1).toFloat())
       }
       else -> 1f
   }.coerceIn(0f, 1f)

   val awaitingOpen = mode == PassRitualModeV29.NEGOTIATING ||
       mode == PassRitualModeV29.PENDING

   val scrimAlpha by animateFloatAsState(
       targetValue = if (visible) 0.96f else 0f,
       animationSpec = tween(920, easing = FastOutSlowInEasing),
       label = "pass-v31-scrim-alpha"
   )

   val cardAlpha by animateFloatAsState(
       targetValue = if (visible) 1f else 0f,
       animationSpec = tween(980, easing = FastOutSlowInEasing),
       label = "pass-v31-card-alpha"
   )

   val cardY by animateFloatAsState(
       targetValue = if (visible) 0f else 90f,
       animationSpec = tween(1040, easing = FastOutSlowInEasing),
       label = "pass-v31-card-y"
   )

   val cardScale by animateFloatAsState(
       targetValue = if (visible) 1f else 0.92f,
       animationSpec = tween(1040, easing = FastOutSlowInEasing),
       label = "pass-v31-card-scale"
   )

   fun requestSoftDismiss() {
       closing = true
   }

   Dialog(
       onDismissRequest = {
           if (!awaitingOpen) {
               requestSoftDismiss()
           }
       },
       properties = DialogProperties(
           usePlatformDefaultWidth = false,
           dismissOnBackPress = !awaitingOpen,
           dismissOnClickOutside = false
       )
   ) {
       BoxWithConstraints(
           modifier = Modifier
               .fillMaxSize()
               .background(Color(0xFF060A12).copy(alpha = scrimAlpha))
               .then(modifier),
           contentAlignment = Alignment.Center
       ) {
           val ritualCardWidth = (maxWidth - 40.dp).coerceAtMost(430.dp)

           Card(
               colors = CardDefaults.cardColors(containerColor = fgTheme.surface),
               shape = RoundedCornerShape(36.dp),
               modifier = Modifier
                   .width(ritualCardWidth)
                   .graphicsLayer {
                       alpha = cardAlpha
                       translationY = cardY
                       scaleX = cardScale
                       scaleY = cardScale
                   }
                   .border(
                       1.dp,
                       tone.copy(alpha = 0.42f),
                       RoundedCornerShape(36.dp)
                   )
           ) {
               Column(
                   modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
                   horizontalAlignment = Alignment.CenterHorizontally
               ) {
                   Box(
                       modifier = Modifier
                           .size(144.dp)
                           .clip(RoundedCornerShape(40.dp))
                           .background(
                               Brush.radialGradient(
                                   listOf(
                                       tone.copy(alpha = 0.25f),
                                       tone.copy(alpha = 0.08f),
                                       Color.Transparent
                                   )
                               )
                           )
                           .border(
                               1.dp,
                               tone.copy(alpha = 0.48f),
                               RoundedCornerShape(40.dp)
                           ),
                       contentAlignment = Alignment.Center
                   ) {
                       PassRitualIconV29(
                           mode = mode,
                           tone = tone,
                           modifier = Modifier.size(96.dp)
                       )
                   }

                   Spacer(Modifier.height(22.dp))

                   Text(
                       text = title,
                       color = fgTheme.text,
                       style = MaterialTheme.typography.headlineSmall,
                       fontWeight = FontWeight.Black,
                       textAlign = TextAlign.Center,
                       modifier = Modifier.fillMaxWidth()
                   )

                   Spacer(Modifier.height(8.dp))

                   Text(
                       text = subtitle,
                       color = fgTheme.textMuted,
                       style = MaterialTheme.typography.bodyMedium,
                       fontWeight = FontWeight.Bold,
                       maxLines = 3,
                       textAlign = TextAlign.Center,
                       modifier = Modifier.fillMaxWidth()
                   )

                   if (awaitingOpen) {
                       Spacer(Modifier.height(18.dp))

                       Row(
                           modifier = Modifier.fillMaxWidth(),
                           verticalAlignment = Alignment.CenterVertically,
                           horizontalArrangement = Arrangement.SpaceBetween
                       ) {
                           Text(
                               text = if (mode == PassRitualModeV29.PENDING) {
                                   "APERTURA REAL"
                               } else {
                                   "SINCRONIZANDO"
                               },
                               color = fgTheme.textMuted,
                               style = MaterialTheme.typography.labelMedium,
                               fontWeight = FontWeight.Black,
                               letterSpacing = 0.5.sp
                           )

                           Text(
                               text = timerText,
                               color = tone,
                               style = MaterialTheme.typography.titleMedium,
                               fontWeight = FontWeight.Black,
                               letterSpacing = 1.1.sp
                           )
                       }

                       Spacer(Modifier.height(9.dp))

                       Box(
                           modifier = Modifier
                               .fillMaxWidth()
                               .height(8.dp)
                               .clip(RoundedCornerShape(99.dp))
                               .background(fgTheme.surfaceGlass)
                               .border(1.dp, tone.copy(alpha = 0.22f), RoundedCornerShape(99.dp))
                       ) {
                           Box(
                               modifier = Modifier
                                   .fillMaxWidth(progress)
                                   .height(8.dp)
                                   .clip(RoundedCornerShape(99.dp))
                                   .background(
                                       Brush.horizontalGradient(
                                           listOf(
                                               tone.copy(alpha = 0.54f),
                                               tone.copy(alpha = 0.95f),
                                               tone.copy(alpha = 0.54f)
                                           )
                                       )
                                   )
                           )
                       }
                   }

                   AnimatedVisibility(
                       visible = awaitingOpen,
                       enter = fadeIn(tween(620)) + expandVertically(tween(620)),
                       exit = fadeOut(tween(420)) + shrinkVertically(tween(420))
                   ) {
                       Column {
                           Spacer(Modifier.height(22.dp))

                           TactileSurfaceButtonV6(
                               icon = "close",
                               text = if (mode == PassRitualModeV29.PENDING) {
                                   "Cancelar pass"
                               } else {
                                   "Cancelar negociación"
                               },
                               tone = tone,
                               enabled = true,
                               filled = false,
                               modifier = Modifier.fillMaxWidth(),
                               onClick = onCancel
                           )
                       }
                   }

                   AnimatedVisibility(
                       visible = !awaitingOpen,
                       enter = fadeIn(tween(620)) + expandVertically(tween(620)),
                       exit = fadeOut(tween(420)) + shrinkVertically(tween(420))
                   ) {
                       Column {
                           Spacer(Modifier.height(16.dp))

                           PassRitualCloseButton(tone,::requestSoftDismiss)
                       }
                   }
               }
           }

           SakuraWashiInfectionLayer(Modifier.matchParentSize())
       }
   }
}





@Composable
private fun PassRitualIconV29(
   mode: PassRitualModeV29,
   tone: Color,
   modifier: Modifier = Modifier
) {
   val loop = rememberInfiniteTransition(label = "pass-v32-ritual-icon-loop")

   val phase by loop.animateFloat(
       initialValue = 0f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(
               durationMillis = if (
                   mode == PassRitualModeV29.NEGOTIATING ||
                   mode == PassRitualModeV29.PENDING
               ) 3400 else 1300,
               easing = LinearEasing
           ),
           repeatMode = RepeatMode.Restart
       ),
       label = "pass-v32-ritual-icon-phase"
   )

   var started by remember(mode) { mutableStateOf(false) }

   LaunchedEffect(mode) {
       started = false
       delay(90)
       started = true
   }

   val once by animateFloatAsState(
       targetValue = if (started) 1f else 0f,
       animationSpec = tween(1120, easing = FastOutSlowInEasing),
       label = "pass-v32-ritual-once"
   )

   Canvas(modifier = modifier) {
       val w = size.width
       val h = size.height
       val cx = w / 2f
       val cy = h / 2f
       val sw = w * 0.056f
       val stroke = Stroke(width = sw, cap = StrokeCap.Round)
       val thin = Stroke(width = sw * 0.46f, cap = StrokeCap.Round)

       fun seg(t: Float, a: Float, b: Float): Float =
           ((t - a) / (b - a)).coerceIn(0f, 1f)

       fun ease(t: Float): Float {
           val x = t.coerceIn(0f, 1f)
           return x * x * (3f - 2f * x)
       }

       fun mix(a: Float, b: Float, t: Float): Float =
           a + (b - a) * t.coerceIn(0f, 1f)

       val bodyLeft = w * 0.29f
       val bodyTop = h * 0.44f
       val bodySize = Size(w * 0.42f, h * 0.34f)
       val keyhole = Offset(cx, h * 0.60f)

       fun drawLock(
           c: Color,
           open: Float = 0f,
           xShift: Float = 0f,
           pulse: Float = 0f
       ) {
           val glow = c.copy(alpha = 0.10f + pulse * 0.15f)

           drawCircle(
               color = glow,
               radius = w * (0.31f + pulse * 0.04f),
               center = Offset(cx + xShift, cy),
               style = Stroke(width = sw * 0.34f, cap = StrokeCap.Round)
           )

           // Shackle: when open, it rises and leans to the right.
           drawArc(
               color = c,
               startAngle = 205f - open * 38f,
               sweepAngle = 130f,
               useCenter = false,
               topLeft = Offset(
                   w * (0.31f + open * 0.09f) + xShift,
                   h * (0.13f - open * 0.045f)
               ),
               size = Size(w * 0.38f, h * 0.43f),
               style = stroke
           )

           // Inner shackle shadow line.
           drawArc(
               color = c.copy(alpha = 0.36f),
               startAngle = 208f - open * 38f,
               sweepAngle = 124f,
               useCenter = false,
               topLeft = Offset(
                   w * (0.35f + open * 0.09f) + xShift,
                   h * (0.19f - open * 0.045f)
               ),
               size = Size(w * 0.30f, h * 0.32f),
               style = thin
           )

           drawRoundRect(
               color = c.copy(alpha = 0.105f),
               topLeft = Offset(bodyLeft + xShift, bodyTop),
               size = bodySize,
               cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
           )

           drawRoundRect(
               color = c,
               topLeft = Offset(bodyLeft + xShift, bodyTop),
               size = bodySize,
               cornerRadius = CornerRadius(w * 0.055f, w * 0.055f),
               style = stroke
           )

           // Keyway.
           drawCircle(
               color = c,
               radius = sw * 0.52f,
               center = Offset(keyhole.x + xShift, keyhole.y)
           )
           drawLine(
               color = c,
               start = Offset(keyhole.x + xShift, keyhole.y + sw * 0.78f),
               end = Offset(keyhole.x + xShift, h * 0.695f),
               strokeWidth = sw * 0.58f,
               cap = StrokeCap.Round
           )
       }

       fun drawKey(
           tip: Offset,
           angle: Float,
           alpha: Float
       ) {
           val c = tone.copy(alpha = alpha.coerceIn(0f, 1f))
           val pivot = keyhole

           rotate(degrees = angle, pivot = pivot) {
               val ringCenter = Offset(tip.x - w * 0.285f, tip.y)
               val shaftStart = Offset(ringCenter.x + sw * 1.45f, ringCenter.y)

               drawCircle(
                   color = c.copy(alpha = 0.18f),
                   radius = sw * 1.95f,
                   center = ringCenter
               )

               drawCircle(
                   color = c,
                   radius = sw * 1.18f,
                   center = ringCenter,
                   style = stroke
               )

               drawLine(
                   color = c,
                   start = shaftStart,
                   end = tip,
                   strokeWidth = sw,
                   cap = StrokeCap.Round
               )

               // Tooth pair, close to the tip so it reads as a key.
               drawLine(
                   color = c,
                   start = Offset(tip.x - w * 0.082f, tip.y),
                   end = Offset(tip.x - w * 0.082f, tip.y + h * 0.072f),
                   strokeWidth = sw * 0.62f,
                   cap = StrokeCap.Round
               )

               drawLine(
                   color = c,
                   start = Offset(tip.x - w * 0.035f, tip.y),
                   end = Offset(tip.x - w * 0.035f, tip.y + h * 0.048f),
                   strokeWidth = sw * 0.62f,
                   cap = StrokeCap.Round
               )

               // Key nose entering the keyway.
               drawCircle(
                   color = c,
                   radius = sw * 0.36f,
                   center = tip
               )
           }
       }

       when (mode) {
           PassRitualModeV29.NEGOTIATING,
           PassRitualModeV29.CANCELLING,
           PassRitualModeV29.VERIFYING,
           PassRitualModeV29.PENDING -> {
               // Professional loop:
               // 1) approach, 2) insert pause, 3) turn, 4) release, 5) withdraw.
               val approach = ease(seg(phase, 0.04f, 0.31f))
               val settle = ease(seg(phase, 0.31f, 0.40f))
               val turn = ease(seg(phase, 0.40f, 0.58f))
               val release = ease(seg(phase, 0.58f, 0.73f))
               val withdraw = ease(seg(phase, 0.73f, 0.96f))

               val insertAmount = (approach * (1f - withdraw)).coerceIn(0f, 1f)
               val keyTipX = mix(w * 0.28f, keyhole.x, insertAmount)
               val keyTipY = keyhole.y
               val keyAngle = 74f * turn * (1f - release)
               val keyAlpha = if (phase < 0.04f || phase > 0.985f) {
                   0f
               } else {
                   0.72f + insertAmount * 0.28f
               }

               val mechanicalPulse = (turn * (1f - release)).coerceIn(0f, 1f)

               drawLock(
                   c = tone.copy(alpha = 0.90f + mechanicalPulse * 0.10f),
                   open = 0f,
                   pulse = mechanicalPulse
               )

               // Tiny rotating keyway indicator, synchronized with the key turn.
               rotate(degrees = keyAngle * 0.62f, pivot = keyhole) {
                   drawLine(
                       color = tone.copy(alpha = 0.35f + mechanicalPulse * 0.45f),
                       start = Offset(keyhole.x, keyhole.y - sw * 1.4f),
                       end = Offset(keyhole.x, keyhole.y + sw * 1.4f),
                       strokeWidth = sw * 0.32f,
                       cap = StrokeCap.Round
                   )
               }

               drawKey(
                   tip = Offset(keyTipX, keyTipY),
                   angle = keyAngle,
                   alpha = keyAlpha
               )

               // Grounding line, subtle; avoids the object floating like a sticker.
               drawLine(
                   color = tone.copy(alpha = 0.18f + mechanicalPulse * 0.14f),
                   start = Offset(w * 0.24f, h * 0.88f),
                   end = Offset(w * 0.76f, h * 0.88f),
                   strokeWidth = sw * 0.20f,
                   cap = StrokeCap.Round
               )
           }

           PassRitualModeV29.OPEN -> {
               val unlock = ease(seg(once, 0.05f, 0.58f))
               val check = ease(seg(once, 0.42f, 1f))

               drawLock(
                   c = tone.copy(alpha = 0.96f),
                   open = unlock,
                   pulse = unlock
               )

               // Check drawn as a real stroke sequence, after the shackle opens.
               drawLine(
                   color = tone,
                   start = Offset(w * 0.255f, h * 0.275f),
                   end = Offset(w * (0.255f + 0.17f * check), h * (0.275f + 0.14f * check)),
                   strokeWidth = sw,
                   cap = StrokeCap.Round
               )

               drawLine(
                   color = tone,
                   start = Offset(w * 0.425f, h * 0.415f),
                   end = Offset(w * (0.425f + 0.34f * check), h * (0.415f - 0.285f * check)),
                   strokeWidth = sw,
                   cap = StrokeCap.Round
               )
           }

           PassRitualModeV29.CANCELLED -> {
               drawLock(c = tone.copy(alpha = 0.96f), open = 0f, pulse = ease(once) * 0.25f)
           }

           PassRitualModeV29.DENIED -> {
               val deny = ease(once)

               val shake = when {
                   once < 0.18f -> mix(0f, -w * 0.020f, once / 0.18f)
                   once < 0.34f -> mix(-w * 0.020f, w * 0.018f, (once - 0.18f) / 0.16f)
                   once < 0.50f -> mix(w * 0.018f, -w * 0.010f, (once - 0.34f) / 0.16f)
                   once < 0.64f -> mix(-w * 0.010f, 0f, (once - 0.50f) / 0.14f)
                   else -> 0f
               }

               drawLock(
                   c = tone.copy(alpha = 0.96f),
                   open = 0f,
                   xShift = shake,
                   pulse = deny * 0.55f
               )

               val badge = ease(seg(once, 0.30f, 1f))
               val badgeCenter = Offset(cx, h * 0.29f)

               drawCircle(
                   color = tone.copy(alpha = 0.10f + badge * 0.12f),
                   radius = w * 0.25f * badge,
                   center = badgeCenter
               )

               drawCircle(
                   color = tone,
                   radius = w * 0.225f * badge,
                   center = badgeCenter,
                   style = stroke
               )

               drawLine(
                   color = tone,
                   start = Offset(w * (0.365f + 0.035f * (1f - badge)), h * (0.175f + 0.030f * (1f - badge))),
                   end = Offset(w * (0.635f - 0.035f * (1f - badge)), h * (0.405f - 0.030f * (1f - badge))),
                   strokeWidth = sw,
                   cap = StrokeCap.Round
               )
           }
       }
   }
}
