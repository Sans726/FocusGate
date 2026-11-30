package com.cherry.focusgate.presentation.main

import com.cherry.focusgate.NuModeAccess

import com.cherry.focusgate.*
import com.cherry.focusgate.R
import com.cherry.focusgate.presentation.profile.AmbientMotionLayer
import com.cherry.focusgate.presentation.profile.ProfileReveal
import com.cherry.focusgate.presentation.theme.drawHankoSeal
import com.cherry.focusgate.presentation.theme.drawSakuraBlossom
import com.cherry.focusgate.presentation.theme.drawSakuraPetal
import com.cherry.focusgate.presentation.theme.drawWashiFibers
import com.cherry.focusgate.presentation.theme.SakuraBloomProfile
import com.cherry.focusgate.presentation.theme.drawSakuraBloomInfection
import com.cherry.focusgate.presentation.theme.SakuraWashiInfectionOverlay
import com.cherry.focusgate.presentation.theme.SakuraWashiLandscapeLayer
import com.cherry.focusgate.presentation.theme.LocalNarrativeAmbientState
import com.cherry.focusgate.core.formatting.humanOpening
import com.cherry.focusgate.core.formatting.humanRemaining
import com.cherry.focusgate.core.model.RemoteFocusState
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
import androidx.compose.animation.core.Animatable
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
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import com.cherry.focusgate.narrative.NarrativeTelemetryStore
import com.cherry.focusgate.presentation.status.StatusGateCard
import com.cherry.focusgate.presentation.status.NarrativePresentation
import com.cherry.focusgate.presentation.status.NarrativeIntegrityRing
import com.cherry.focusgate.presentation.status.rememberNarrativePresentation

@Composable
fun FocusGateBrandEntryOverlay(
    visible: Boolean
) {
   val fgTheme = LocalFocusGatePalette.current
    val infinite = rememberInfiniteTransition(label = "brand-entry-breath")

    val breath by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "brand-breath"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(260)) +
            scaleIn(initialScale = 0.975f, animationSpec = tween(360)),
        exit = fadeOut(animationSpec = tween(520)) +
            scaleOut(targetScale = 1.035f, animationSpec = tween(560)) +
            slideOutVertically(animationSpec = tween(560)) { -it / 18 }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            fgTheme.bg2,
                            (if (fgTheme.isLight) fgTheme.surfaceHigh else fgTheme.surface),
                            fgTheme.bg0
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                FocusGateBrandMark(
                    size = 112.dp,
                    modifier = Modifier.scale(breath)
                )

                Spacer(Modifier.height(24.dp))

                FocusGateWordmark(
                    sizeSp = 42,
                    color = fgTheme.text
                )

                Spacer(Modifier.height(8.dp))

            }
        }
    }
}


@Composable
private fun AccessibilityDegradedModeCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A0B12).copy(alpha = 0.94f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = "Modo degradado",
                color = Color(0xFFFCA5A5),
                fontWeight = FontWeight.Black,
                fontSize = 18.sp
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Accessibility está apagado. FocusGate no permitirá pedir passes desde Android hasta que el servicio vuelva a estar activo.",
                color = Color(0xFFE5E7EB),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}


@Composable
fun FocusGateHome(
    viewModel: MainGateViewModel,
    openProfile: () -> Unit,
    openStatus: () -> Unit,
    accessibilityArmed: Boolean,
    notificationShieldArmed: Boolean,
    notificationPostingAllowed: Boolean,
    bankingRearmRequired: Boolean,
    openAccessibilitySettings: () -> Unit,
    openAppRules: () -> Unit,
    openNotificationShieldSettings: () -> Unit,
    requestNotificationPostingPermission: () -> Unit,
    openBankingMode: () -> Unit,
    saveState: (RemoteFocusState) -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gateState by viewModel.state.collectAsState()
    val remoteState = gateState.remoteState
    val narrativePresentation = rememberNarrativePresentation(remoteState.score)
    val busy = gateState.busy
    val operationLabel = gateState.operationLabel
   var mainReveal by remember { mutableStateOf(false) }
   var selectedHomeTab by remember { mutableStateOf("gate") }

   var selectedPassKinds by rememberSaveable { mutableStateOf("streaming") }
   var passReason by rememberSaveable { mutableStateOf("") }
   var selectedPassMinutes by rememberSaveable { mutableIntStateOf(0) }
   var passUntilCutoff by rememberSaveable { mutableStateOf(false) }

   val passOptions = remember {
       listOf(
           FocusPassOption(
               kind = "streaming",
               label = "Streaming",
               icon = "▶",
               detail = "Video / música",
               prompt = "¿Qué vas a ver y por cuánto tiempo?",
               tone = fgTheme.gate
           ),
           FocusPassOption(
               kind = "gaming",
               label = "Gaming",
               icon = "✦",
               detail = "Juego puntual",
               prompt = "¿Qué vas a jugar y cuál es el límite?",
               tone = fgTheme.accent
           ),
           FocusPassOption(
               kind = "shopping",
               label = "Shopping",
               icon = "◍",
               detail = "Compra consciente",
               prompt = "¿Qué vas a comprar? ¿Cuál es tu presupuesto máximo?",
               tone = fgTheme.info,
               requiresReason = true
           ),
           FocusPassOption(
               kind = "social",
               label = "Social",
               icon = "◇",
               detail = "Mensajes / redes",
               prompt = "¿A quién o qué necesitas revisar?",
               tone = fgTheme.security
           ),
           FocusPassOption(
               kind = "nsfw",
               label = "NSFW",
               icon = "◆",
               detail = "Zona sensible",
               prompt = "Escribe una intención clara antes de abrir esta compuerta.",
               tone = fgTheme.danger,
               requiresReason = true
           )
       )
   }

   val selectedPassCategories = selectedPassKinds.split(',').filter(String::isNotBlank).toSet()
   val chosenPassOptions = passOptions.filter { it.kind in selectedPassCategories }
   val selectedPass = when {
       chosenPassOptions.size == passOptions.size -> FocusPassOption(
           kind = "total", label = "Free Pass", icon = "⬡",
           detail = "Todas las categorías", prompt = "¿Por qué necesitas abrir todo FocusGate?",
           tone = fgTheme.warning, requiresReason = true
       )
       chosenPassOptions.size == 1 -> chosenPassOptions.single()
       else -> FocusPassOption(
           kind = "multi",
           label = chosenPassOptions.joinToString(" + ") { it.label },
           icon = "✧",
           detail = "${chosenPassOptions.size} categorías seleccionadas",
           prompt = "¿Qué harás con estas categorías y por cuánto tiempo?",
           tone = chosenPassOptions.firstOrNull()?.tone ?: fgTheme.pass,
           requiresReason = chosenPassOptions.any { it.requiresReason }
       )
   }

   LaunchedEffect(
       remoteState.passBudget.normalMaxMinutes,
       remoteState.passBudget.minimumMinutes,
       remoteState.passBudget.unlimited
   ) {
       val budget = remoteState.passBudget
       if (budget.normalMaxMinutes > 0) {
           selectedPassMinutes = when {
               selectedPassMinutes <= 0 -> budget.normalMaxMinutes
               selectedPassMinutes > budget.normalMaxMinutes -> budget.normalMaxMinutes
               selectedPassMinutes < budget.minimumMinutes -> budget.minimumMinutes
               else -> selectedPassMinutes
           }
       }
       if (!budget.untilCutoffAllowed) passUntilCutoff = false
   }

    LaunchedEffect(Unit) {
       mainReveal = true
        viewModel.initialRefresh()

        while (true) {
            delay(gatePollDelayMs(viewModel.state.value.remoteState.mode))
            viewModel.pollRefresh()
        }
    }

    LaunchedEffect(gateState.revision) {
        if (gateState.revision > 0) saveState(gateState.remoteState)
    }

val fg = fgTheme

val bg = Brush.radialGradient(
    colors = listOf(
        fg.bg2,
        fg.bg1,
        fg.bg0
    )
)

val modeColor = when (remoteState.mode) {
    "locked" -> fg.gate
    "pending" -> fg.security
    "open" -> fg.warning
    else -> fg.textMuted
}

    val gateText = when (remoteState.mode) {
        "locked" -> "Apps sensibles bloqueadas."
        "pending" -> humanOpening(remoteState.opensInSeconds)
        "open" -> "Abierto · ${humanRemaining(remoteState.remainingSeconds)} · ${remoteState.categories.joinToString()}"
        else -> remoteState.error ?: "Esperando conexión."
    }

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
               .verticalScroll(rememberScrollState())
               .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 132.dp)
       ) {
           ProfileReveal(
               visible = mainReveal,
               delayMs = 0,
               variant = "hero"
           ) {
               MainControlTopBar(
                   selectedTab = selectedHomeTab,
                   modeColor = modeColor,
                   busy = busy,
                   operationLabel = operationLabel
               )
           }

           Spacer(Modifier.height(16.dp))

           ProfileReveal(
               visible = mainReveal,
               delayMs = 180,
               variant = "content"
           ) {
               AnimatedContent(
                   targetState = selectedHomeTab,
                   transitionSpec = {
                       val enterScale = when (targetState) {
                           "gate" -> 0.965f
                           "pass" -> 0.940f
                           "security" -> 0.955f
                           else -> 0.960f
                       }

                       val exitScale = when (initialState) {
                           "pass" -> 0.985f
                           "security" -> 0.975f
                           else -> 0.990f
                       }

                       val enter = scaleIn(
                           animationSpec = tween(360, easing = FastOutSlowInEasing),
                           initialScale = enterScale
                       ) + fadeIn(
                           animationSpec = tween(420, easing = FastOutSlowInEasing),
                           initialAlpha = 0.0f
                       )

                       val exit = scaleOut(
                           animationSpec = tween(220, easing = FastOutSlowInEasing),
                           targetScale = exitScale
                       ) + fadeOut(
                           animationSpec = tween(190, easing = FastOutSlowInEasing),
                           targetAlpha = 0.0f
                       )

                       enter togetherWith exit
                   },
                   label = "home-tab-content-pop-v12"
               ) { tab ->
                   Column {
                       when (tab) {
                           "gate" -> {
                               GateHeroCardV3(
                                   remoteState = remoteState,
                                   narrativePresentation = narrativePresentation,
                                   modeColor = modeColor,
                                   gateText = gateText,
                                   busy = busy,
                                   sealNow = {
                                       scope.launch { viewModel.seal() }
                                   },
                                   cancelPending = {
                                       scope.launch { viewModel.cancelPass() }
                                   }
                               )

                               Spacer(Modifier.height(14.dp))

                               CommandStatsBento(
                                   remoteState = remoteState,
                                   modeColor = modeColor,
                                   openProfile = openProfile
                               )

                               Spacer(Modifier.height(14.dp))

                               StatusGateCard(
                                   presentation = narrativePresentation,
                                   openStatus = openStatus
                               )
                           }

                           "pass" -> {
                               if (!accessibilityArmed) {
                                   AccessibilityDegradedModeCard()
                                   Spacer(Modifier.height(14.dp))
                               }

                               QuickPassCommandDeckV28TabFocus(
                                   passOptions = passOptions,
                                   selectedPass = selectedPass,
                                   selectedPassCategories = selectedPassCategories,
                                   passReason = passReason,
                                   passBudget = remoteState.passBudget,
                                   selectedMinutes = selectedPassMinutes,
                                   untilCutoff = passUntilCutoff,
                                   remoteState = remoteState,
                                   passOperationResult = gateState.passOperationResult,
                                   requestAllowedLocally = accessibilityArmed,
                                   openingDelaySeconds = remoteState.devDelaySeconds
                                       .takeIf { remoteState.devEnabled && it > 0 }
                                       ?: PASS_STANDARD_ARTIFICIAL_DELAY_SECONDS,
                                   busy = busy,
                                   selectPassCategories = { categories ->
                                       selectedPassKinds = categories.sorted().joinToString(",")
                                       passReason = ""
                                   },
                                   changeReason = { text ->
                                       passReason = text.take(180)
                                   },
                                   changeMinutes = { selectedPassMinutes = it },
                                   changeUntilCutoff = { passUntilCutoff = it },
                                   requestPass = {
                                       if (!accessibilityArmed) {
                                           Toast.makeText(
                                               context,
                                               "FocusGate está en modo degradado: activa Accessibility para pedir passes.",
                                               Toast.LENGTH_LONG
                                           ).show()
                                           false
                                       } else {
                                           val reason = passReason.trim().ifBlank {
                                               "Android native ${selectedPass.label.lowercase()} pass"
                                           }

                                           scope.launch {
                                               NarrativeTelemetryStore.recordPassRequest(context)
                                               viewModel.requestPass(
                                                   categories = passOptions
                                                       .filter { it.kind in selectedPassCategories }
                                                       .map { it.kind },
                                                   reason = reason,
                                                   label = selectedPass.label,
                                                   durationMinutes = selectedPassMinutes,
                                                   untilCutoff = passUntilCutoff,
                                                   requestId = java.util.UUID.randomUUID().toString()
                                               )
                                           }
                                           true
                                       }
                                   },
                                   cancelPending = {
                                       scope.launch { viewModel.cancelPass() }
                                   }
                               )
                           }

                           "security" -> {
                               Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                   SecurityStripV3(
                                       accessibilityArmed = accessibilityArmed,
                                       notificationShieldArmed = notificationShieldArmed,
                                       notificationPostingAllowed = notificationPostingAllowed,
                                       bankingRearmRequired = bankingRearmRequired,
                                       openAppRules = openAppRules,
                                       openNotificationShieldSettings = openNotificationShieldSettings,
                                       requestNotificationPostingPermission = requestNotificationPostingPermission,
                                       openAccessibilitySettings = openAccessibilitySettings,
                                       openBankingMode = openBankingMode
                                   )
                                   AutomaticProtectionCards()
                               }
                           }
                       }
                   }
               }
           }

           Spacer(Modifier.height(14.dp))

           ProfileReveal(
               visible = mainReveal,
               delayMs = 360,
               variant = "content"
           ) {
               Text(
                   text = operationLabel,
                   color = fgTheme.textSubtle,
                   style = MaterialTheme.typography.bodyMedium
               )
           }

           Spacer(Modifier.height(28.dp))
       }
       Box(
           modifier = Modifier
               .align(Alignment.BottomCenter)
               .fillMaxWidth()
               .padding(horizontal = 16.dp, vertical = 14.dp)
               .navigationBarsPadding()
       ) {
           ProfileReveal(
               visible = mainReveal,
               delayMs = 430,
               variant = "settle"
           ) {
               ControlDeckTabsV5(
                   selectedTab = selectedHomeTab,
                   selectTab = { selectedHomeTab = it },
                   modeColor = modeColor,
                   openProfile = openProfile,
                   remoteState = remoteState,
                   activeShieldCount = listOf(accessibilityArmed, notificationShieldArmed, notificationPostingAllowed).count { it },
                   modifier = Modifier.fillMaxWidth()
               )
           }
       }

   }
}

private fun homeTabIndexV8(tab: String): Int = when (tab) {
   "gate" -> 0
   "pass" -> 1
   "security" -> 2
   "profile" -> 3
   else -> 0
}


@Composable
internal fun MaterialGlyphV7(
   name: String,
   tint: Color,
   modifier: Modifier = Modifier
) {
   val resId = when (name) {
       "gate" -> R.drawable.fg_ic_gate
       "pass" -> R.drawable.fg_ic_pass
       "security" -> R.drawable.fg_ic_security
       "profile" -> R.drawable.fg_ic_profile
       "apps" -> R.drawable.fg_ic_apps
       "notifications" -> R.drawable.fg_ic_notifications
       "bank" -> R.drawable.fg_ic_bank
       "accessibility" -> R.drawable.fg_ic_accessibility
       "test" -> R.drawable.fg_ic_test
       "close" -> R.drawable.fg_ic_close
       else -> R.drawable.fg_ic_gate
   }

   Icon(
       painter = painterResource(resId),
       contentDescription = null,
       tint = tint,
       modifier = modifier
   )
}


@Composable
internal fun TactileSurfaceButtonV6(
   icon: String,
   text: String,
   tone: Color,
   modifier: Modifier = Modifier,
   enabled: Boolean = true,
   filled: Boolean = true,
   compact: Boolean = false,
   onClick: () -> Unit
) {
   GlassActionButtonV10(
       icon = icon,
       text = text,
       tone = tone,
       modifier = modifier,
       enabled = enabled,
       compact = compact,
       danger = !filled,
       onClick = onClick
   )
}









@Composable
private fun ControlDeckTabsV5(
   selectedTab: String,
   selectTab: (String) -> Unit,
   modeColor: Color,
   openProfile: () -> Unit,
   remoteState: RemoteFocusState,
   activeShieldCount: Int,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current

   val activeTone = when (selectedTab) {
       "gate" -> modeColor
       "pass" -> fg.pass
       "security" -> fg.security
       else -> fg.profile
   }

   val index = homeTabIndexV8(selectedTab).coerceIn(0, 3)

   val activeStatus = when (selectedTab) {
       "gate" -> "${remoteState.mode.uppercase()} · ${remoteState.score.coerceIn(0, 100)}/100"
       "pass" -> if (remoteState.mode == "pending") {
           "DELAY · ${humanOpening(remoteState.opensInSeconds)}"
       } else {
           "KEYRING · ${remoteState.categories.size} open"
       }
       "security" -> "DEFENSAS · $activeShieldCount activas"
       else -> remoteState.profile
   }

   Box(modifier = modifier) {
       Card(
           colors = CardDefaults.cardColors(containerColor = fg.surface),
           shape = RoundedCornerShape(34.dp),
           modifier = Modifier
               .fillMaxWidth()
               .border(
                   width = 1.dp,
                   brush = Brush.linearGradient(
                       listOf(
                           fg.borderStrong,
                           activeTone.copy(alpha = if (fg.isLight) 0.34f else 0.44f),
                           fg.border
                       )
                   ),
                   shape = RoundedCornerShape(34.dp)
               )
       ) {
           Column(Modifier.padding(8.dp)) {
               Spacer(Modifier.height(4.dp))

               BoxWithConstraints(
                   modifier = Modifier
                       .fillMaxWidth()
                       .height(62.dp)
                       .clip(RoundedCornerShape(28.dp))
                       .background(fg.surfaceGlass)
                       .border(1.dp, fg.border, RoundedCornerShape(28.dp))
                       .padding(5.dp)
               ) {
                   val segment = maxWidth / 4f
                   val offset by animateDpAsState(
                       targetValue = segment * index,
                       animationSpec = spring(
                           dampingRatio = Spring.DampingRatioNoBouncy,
                           stiffness = Spring.StiffnessLow
                       ),
                       label = "liquid-tab-offset-themed"
                   )

                   LiquidTabIndicatorV10(
                       tone = activeTone,
                       modifier = Modifier
                           .offset(x = offset)
                           .width(segment)
                           .fillMaxHeight()
                   )

                   Row(
                       modifier = Modifier.fillMaxSize(),
                       horizontalArrangement = Arrangement.SpaceBetween,
                       verticalAlignment = Alignment.CenterVertically
                   ) {
                       DeckTabPillV5("gate", "Gate", "gate", selectedTab, modeColor, Modifier.weight(1f), selectTab)
                       DeckTabPillV5("pass", "Pass", "pass", selectedTab, fg.pass, Modifier.weight(1f), selectTab)
                       DeckTabPillV5("security", "Sec", "security", selectedTab, fg.security, Modifier.weight(1f), selectTab)
                       DeckTabPillV5("profile", "Me", "profile", selectedTab, fg.profile, Modifier.weight(1f)) { openProfile() }
                   }
               }

               Spacer(Modifier.height(8.dp))

               Row(
                   modifier = Modifier
                       .fillMaxWidth()
                       .padding(start = 10.dp, end = 8.dp),
                   verticalAlignment = Alignment.CenterVertically,
                   horizontalArrangement = Arrangement.SpaceBetween
               ) {
                   Row(
                       modifier = Modifier.weight(1f),
                       verticalAlignment = Alignment.CenterVertically
                   ) {
                       EnergyDotV5(
                           tone = activeTone,
                           energy = remoteState.score.coerceIn(0, 100) / 100f
                       )

                       Spacer(Modifier.width(10.dp))

                       AnimatedContent(
                           targetState = activeStatus,
                           label = "dock-status-copy-themed"
                       ) { status ->
                           Text(
                               text = status,
                               color = fg.textMuted,
                               style = MaterialTheme.typography.labelSmall,
                               fontWeight = FontWeight.Black,
                               maxLines = 1
                           )
                       }
                   }

                   Spacer(Modifier.width(10.dp))

                   Row(
                       modifier = Modifier.padding(end = 4.dp),
                       verticalAlignment = Alignment.CenterVertically,
                       horizontalArrangement = Arrangement.spacedBy(8.dp)
                   ) {
                       AutoSyncFooterChipV37(tone = activeTone)

                       Text(
                           text = "FOCUSGATE",
                           color = activeTone.copy(alpha = 0.84f),
                           style = MaterialTheme.typography.labelSmall,
                           fontWeight = FontWeight.Black,
                           letterSpacing = 0.85.sp,
                           maxLines = 1
                       )
                   }
               }
           }
       }
   }
}
















@Composable
private fun DeckTabPillV5(
   icon: String,
   text: String,
   tab: String,
   selectedTab: String,
   tone: Color,
   modifier: Modifier = Modifier,
   onClick: (String) -> Unit
) {
   val fgPalette = LocalFocusGatePalette.current
   val selected = tab == selectedTab
   val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope()
   val tap=remember{Animatable(0f)};val wake=remember{Animatable(0f)}
   LaunchedEffect(tab){delay(1200L+homeTabIndexV8(tab)*700L);while(true){wake.animateTo(1f,tween(620,easing=FastOutSlowInEasing));wake.animateTo(0f,tween(780,easing=FastOutSlowInEasing));delay(4400L+homeTabIndexV8(tab)*350L)}}

   val scale by animateFloatAsState(
       targetValue = if (held) if(tab=="pass")1.07f else .93f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMediumLow
       ),
       label = "deck-tab-$tab-themed"
   )

   val labelColor = when {
       selected && fgPalette.isLight -> fgPalette.text
       selected -> fgPalette.text
       else -> fgPalette.textMuted
   }

   val iconTint = if (selected) {
       tone
   } else {
       tone.copy(alpha = if (fgPalette.isLight) 0.50f else 0.58f)
   }

   Box(
       modifier = modifier
           .fillMaxHeight()
           .graphicsLayer {
               scaleX = scale
               scaleY = scale
           }
           .clip(RoundedCornerShape(24.dp))
           .clickable(interactionSource=interaction,indication=null) {
               scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(380,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(240))}
               onClick(tab)
           },
       contentAlignment = Alignment.Center
   ) {
       Column(
           horizontalAlignment = Alignment.CenterHorizontally,
           verticalArrangement = Arrangement.Center
       ) {
           DeckTabSemanticGlyph(tab,iconTint,wake.value,if(held)1f else tap.value,Modifier.size(if(selected)25.dp else 23.dp))

           Spacer(Modifier.height(3.dp))

           Text(
               text = text,
               color = labelColor,
               style = MaterialTheme.typography.labelSmall,
               fontWeight = FontWeight.Black,
               maxLines = 1
           )
       }
   }

}

@Composable
private fun DeckTabSemanticGlyph(kind:String,tone:Color,idle:Float,action:Float,modifier:Modifier=Modifier){
   Canvas(modifier){val s=size.minDimension;val c=center;val sw=s*.075f
       when(kind){
           "gate"->{val gap=s*(.12f+.12f*idle+.18f*action);drawLine(tone,Offset(c.x-gap,c.y-s*.32f),Offset(c.x-gap,c.y+s*.32f),sw,StrokeCap.Round);drawLine(tone,Offset(c.x+gap,c.y-s*.32f),Offset(c.x+gap,c.y+s*.32f),sw,StrokeCap.Round);drawLine(tone.copy(alpha=.45f+action*.55f),Offset(c.x-s*.08f,c.y),Offset(c.x+s*.08f,c.y),sw*.7f,StrokeCap.Round)}
           "pass"->{rotate(-idle*8f-action*34f,c){drawCircle(tone,s*.18f,Offset(c.x-s*.14f,c.y-s*.10f),style=Stroke(sw));drawLine(tone,Offset(c.x,c.y),Offset(c.x+s*.31f,c.y+s*.28f),sw,StrokeCap.Round);drawLine(tone,Offset(c.x+s*.21f,c.y+s*.19f),Offset(c.x+s*.29f,c.y+s*.08f),sw,StrokeCap.Round)}}
           "security"->{val r=s*(.13f+.05f*action);repeat(3){i->val a=Math.toRadians((-90+i*120+idle*12+action*45).toDouble());val p=Offset(c.x+cos(a).toFloat()*s*.30f,c.y+sin(a).toFloat()*s*.30f);drawLine(tone.copy(alpha=.45f+action*.45f),c,p,sw*.45f,StrokeCap.Round);drawCircle(tone,r,p)};drawCircle(tone,s*(.09f+.04f*action),c)}
           else->{drawCircle(tone,s*.15f,Offset(c.x,c.y-s*(.17f-.04f*idle)),style=Stroke(sw));drawArc(tone,205f,130f,false,Offset(s*(.18f-action*.03f),s*.45f),Size(s*(.64f+action*.06f),s*.42f),style=Stroke(sw,cap=StrokeCap.Round));drawCircle(tone.copy(alpha=.15f+action*.35f),s*(.36f+.05f*action),c)}
       }
   }
}












@Composable
private fun EnergyScanLineV5(
   tone: Color,
   energy: Float,
   modifier: Modifier = Modifier
) {
   val infinite = rememberInfiniteTransition(label = "energy-scanline-v5")
   val sweep by infinite.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1500, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "energy-scanline-sweep-v5"
   )

   Box(
       modifier = modifier
           .height(3.dp)
           .graphicsLayer {
               translationY = sweep * 34f
               alpha = 0.25f + energy * 0.72f
           }
           .clip(RoundedCornerShape(999.dp))
           .background(
               Brush.linearGradient(
                   listOf(
                       Color.Transparent,
                       tone.copy(alpha = 0.18f + energy * 0.72f),
                       Color.White.copy(alpha = 0.16f + energy * 0.26f),
                       tone.copy(alpha = 0.10f + energy * 0.46f),
                       Color.Transparent
                   )
               )
           )
   )
}

@Composable
private fun EnergyDotV5(
   tone: Color,
   energy: Float,
   modifier: Modifier = Modifier
) {
   val infinite = rememberInfiniteTransition(label = "energy-dot-v5")
   val alpha by infinite.animateFloat(
       initialValue = 0.35f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 980, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "energy-dot-alpha-v5"
   )

   Box(
       modifier = modifier
           .size(8.dp)
           .clip(CircleShape)
           .background(tone.copy(alpha = (0.18f + energy * alpha).coerceIn(0.18f, 1f)))
   )
}

@Composable
internal fun SecurityCellV5(
   icon: String,
   title: String,
   detail: String,
   tone: Color,
   modifier: Modifier = Modifier,
   onClick: () -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
   val interaction = remember { MutableInteractionSource() }
   val isPressed by interaction.collectIsPressedAsState()
   val scope = rememberCoroutineScope()
   val ritual = remember { Animatable(0f) }
   val tap = remember { Animatable(0f) }
   val press by animateFloatAsState(if(isPressed)1f else 0f,spring(dampingRatio=.52f,stiffness=Spring.StiffnessMedium),label="matrix-hold-$icon")
   val emphasis=maxOf(press,tap.value)
   val targetScale=when(icon){"notifications"->1f+emphasis*.055f;"accessibility"->1f-emphasis*.025f;else->1f-emphasis*.035f}
   val scale by animateFloatAsState(targetScale,spring(dampingRatio=.52f,stiffness=Spring.StiffnessMedium),label="matrix-cell-press-$icon")

   LaunchedEffect(icon) {
       delay(1100L + when(icon){"rules"->0;"notifications"->900;"banking"->1800;else->2700})
       while (true) {
           ritual.animateTo(1f, tween(760, easing=FastOutSlowInEasing))
           ritual.animateTo(0f, tween(680, easing=FastOutSlowInEasing))
           delay(when(icon){"rules"->4200L;"notifications"->5100L;"banking"->5700L;else->4800L})
       }
   }

   Box(
       modifier = modifier.height(94.dp).graphicsLayer{scaleX=scale;scaleY=scale}
           .clip(RoundedCornerShape(28.dp))
           .background(Brush.verticalGradient(listOf(fgTheme.surfaceGlass,fgTheme.surfaceHigh.copy(alpha=.78f))))
           .border(if(emphasis>.1f)2.dp else 1.dp,tone.copy(alpha=.26f+emphasis*.55f+ritual.value*.12f),RoundedCornerShape(28.dp))
           .clickable(interactionSource=interaction,indication=null){
               scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(430,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(260,easing=FastOutSlowInEasing))}
               scope.launch{delay(480);onClick()}
           }
   ) {
       Canvas(Modifier.matchParentSize()) {
           val y=size.height*(.12f+.76f*ritual.value)
           drawLine(tone.copy(alpha=.035f+.10f*ritual.value+.20f*emphasis),Offset(size.width*.06f,y),Offset(size.width*.94f,y),2f+emphasis*3f,StrokeCap.Round)
       }
       Row(Modifier.fillMaxSize().padding(horizontal=16.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
           SecurityInstrumentIconV33(kind=icon,tone=tone,idle=ritual.value,press=press,tap=tap.value,modifier=Modifier.size(54.dp).graphicsLayer{val z=1f+emphasis*(if(icon=="notifications").20f else .12f);scaleX=z;scaleY=z})
           Spacer(Modifier.width(14.dp))
           Column(Modifier.weight(1f)){Text(title,color=fgTheme.text,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Black,maxLines=1);Spacer(Modifier.height(3.dp));Text(detail,color=fgTheme.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold,maxLines=1)}
           Spacer(Modifier.width(10.dp));Box(Modifier.size(8.dp+emphasis.dp*3).clip(CircleShape).background(tone.copy(alpha=.42f+.58f*emphasis)))
       }
   }
}

@Composable
private fun SecurityInstrumentIconV33(kind:String,tone:Color,idle:Float,press:Float,tap:Float,modifier:Modifier=Modifier){
   val action=maxOf(press,tap)
   Canvas(modifier.clip(RoundedCornerShape(14.dp)).background(tone.copy(alpha=.09f+.13f*action))) {
       val s=size.minDimension;val c=center;val sw=s*.055f;val ink=tone.copy(alpha=.96f)
       when(kind){
           "rules"->{
               repeat(3){i->val y=s*(.29f+i*.21f);val settle=action*s*(if(i==1).08f else -.04f);drawCircle(ink,s*.045f+action*s*.018f,Offset(s*.27f+settle,y));drawLine(ink,Offset(s*.39f+settle,y),Offset(s*(.73f-action*.06f),y),sw,StrokeCap.Round)}
               drawRoundRect(ink.copy(alpha=.32f),Offset(s*.17f,s*.16f),Size(s*.66f,s*.68f),CornerRadius(s*.12f),style=Stroke(sw*.72f))
               val scannerX=s*(.22f+idle*.56f);drawLine(ink.copy(alpha=.15f+.45f*idle),Offset(scannerX,s*.20f),Offset(scannerX,s*.80f),sw*.55f,StrokeCap.Round)
               if(action>.32f){val a=(action-.32f)/.68f;drawLine(ink,Offset(s*.55f,s*.48f),Offset(s*(.62f+a*.04f),s*(.56f+a*.05f)),sw,StrokeCap.Round);drawLine(ink,Offset(s*(.62f+a*.04f),s*(.56f+a*.05f)),Offset(s*(.78f+a*.02f),s*(.36f-a*.02f)),sw,StrokeCap.Round)}
           }
           "banking"->{
               // A breathing vault aperture while idle; authenticated touch opens
               // the iris and draws a short bridge toward the banking app.
               val breathe = kotlin.math.sin(idle * Math.PI).toFloat().coerceAtLeast(0f)
               val doorTurn = action * 24f
               drawCircle(ink.copy(alpha=.18f+.18f*breathe),s*(.37f+.025f*breathe),c,style=Stroke(sw*.62f))
               rotate(doorTurn,c){
                   drawRoundRect(ink.copy(alpha=.94f),Offset(s*.23f,s*.22f),Size(s*.54f,s*.56f),CornerRadius(s*.13f),style=Stroke(sw))
                   repeat(3){i->
                       val a=Math.toRadians((i*120f-90f+idle*18f).toDouble())
                       val outer=Offset(c.x+cos(a).toFloat()*s*.20f,c.y+sin(a).toFloat()*s*.20f)
                       drawLine(ink.copy(alpha=.78f),c,outer,sw*.68f,StrokeCap.Round)
                       drawCircle(ink,s*.032f,outer)
                   }
                   drawCircle(ink.copy(alpha=.28f),s*.095f,c,style=Stroke(sw*.65f))
                   drawCircle(ink,s*.035f,c)
               }
               if(action>.18f){
                   val open=((action-.18f)/.82f).coerceIn(0f,1f)
                   drawLine(ink.copy(alpha=.30f+.65f*open),Offset(s*.73f,s*.50f),Offset(s*(.73f+.17f*open),s*.50f),sw*.75f,StrokeCap.Round)
                   drawCircle(ink.copy(alpha=open),s*(.025f+.018f*open),Offset(s*(.76f+.14f*open),s*.50f))
               }
           }
           "notifications"->{
               val vibration=kotlin.math.sin(tap*8f*Math.PI).toFloat()*action*9f
               rotate(vibration,c){drawArc(ink,-205f,230f,false,Offset(s*.25f,s*.23f),Size(s*.50f,s*.50f),style=Stroke(sw,cap=StrokeCap.Round));drawLine(ink,Offset(s*.28f,s*.66f),Offset(s*.72f,s*.66f),sw,StrokeCap.Round)}
               val clapper=s*.50f+kotlin.math.sin(idle*2f*Math.PI).toFloat()*s*.12f
               drawCircle(ink,s*.062f+action*s*.018f,Offset(clapper,s*.75f))
               repeat(3){i->val wave=(idle+i*.24f)%1f;drawArc(ink.copy(alpha=(1f-wave)*(.34f+.42f*action)),-42f,84f,false,Offset(clapper+s*(.02f+wave*.12f),s*(.61f-wave*.10f)),Size(s*(.12f+wave*.20f),s*(.25f+wave*.20f)),style=Stroke(sw*.55f,cap=StrokeCap.Round))}
           }
           "clock"->{
               val handAngle=-Math.PI/2+idle*Math.PI*2
               drawCircle(ink.copy(alpha=.20f+.30f*action),s*.34f,c,style=Stroke(sw*.75f))
               drawCircle(ink,s*.045f,c)
               drawLine(ink,c,Offset(c.x+cos(handAngle).toFloat()*s*.22f,c.y+sin(handAngle).toFloat()*s*.22f),sw,StrokeCap.Round)
               drawLine(ink,Offset(c.x,c.y),Offset(c.x+s*(.18f-action*.04f),c.y+s*.10f),sw*.78f,StrokeCap.Round)
               drawArc(ink.copy(alpha=.24f+.46f*action),-90f,250f*idle,false,Offset(s*.16f,s*.16f),Size(s*.68f,s*.68f),style=Stroke(sw*.6f,cap=StrokeCap.Round))
           }
           "monochrome"->{
               drawCircle(ink.copy(alpha=.22f+.22f*idle),s*.34f,c,style=Stroke(sw*.7f))
               drawArc(ink,-90f,180f,true,Offset(s*.19f,s*.19f),Size(s*.62f,s*.62f))
               drawArc(ink.copy(alpha=.25f+.35f*action),90f,180f,true,Offset(s*.19f,s*.19f),Size(s*.62f,s*.62f))
               drawCircle(tone.copy(alpha=.12f),s*.035f,c)
           }
           "usage"->{
               drawLine(ink.copy(alpha=.46f),Offset(s*.20f,s*.78f),Offset(s*.80f,s*.78f),sw*.7f,StrokeCap.Round)
               val bars=listOf(.30f,.52f,.72f)
               bars.forEachIndexed { i, x ->
                   val heights=listOf(.26f,.42f,.62f)
                   drawRoundRect(ink.copy(alpha=.52f+.42f*action),Offset(s*x,s*(.76f-heights[i])),Size(s*.10f,s*heights[i]),CornerRadius(s*.04f))
               }
               val scanX=s*(.18f+.64f*idle)
               drawLine(ink.copy(alpha=.20f+.52f*idle),Offset(scanX,s*.19f),Offset(scanX,s*.78f),sw*.6f,StrokeCap.Round)
           }
           "audio"->{
               val heights=listOf(.24f,.52f,.38f,.68f)
               heights.forEachIndexed { index, height ->
                   val x=s*(.22f+index*.15f)
                   val pulse=if(index%2==0)idle else 1f-idle
                   val half=s*(height*.42f+pulse*.035f)
                   drawLine(ink,Offset(x,c.y-half),Offset(x,c.y+half),sw*1.15f,StrokeCap.Round)
               }
               val wave=s*(.10f+.09f*idle)
               drawArc(ink.copy(alpha=.52f+.38f*action),-55f,110f,false,Offset(s*.66f,s*.28f-wave*.3f),Size(s*(.20f+wave),s*(.44f+wave)),style=Stroke(sw*.68f,cap=StrokeCap.Round))
               if(action>.2f) drawLine(ink,Offset(s*.73f,s*.30f),Offset(s*.73f,s*.70f),sw*.6f,StrokeCap.Round)
            }
           else->{
               val reach=s*(.05f*idle+.22f*action)
               drawCircle(ink.copy(alpha=.20f+.28f*action),s*.26f+reach,c,style=Stroke(sw*(.55f+action*.35f)))
               drawCircle(ink,s*.075f,Offset(c.x,c.y-s*.20f));drawLine(ink,Offset(c.x,c.y-s*.10f),Offset(c.x,c.y+s*.24f),sw,StrokeCap.Round)
               drawLine(ink,Offset(c.x,c.y),Offset(c.x-s*.20f-reach,c.y+s*.12f),sw,StrokeCap.Round);drawLine(ink,Offset(c.x,c.y),Offset(c.x+s*.20f+reach,c.y+s*.12f),sw,StrokeCap.Round)
               repeat(3){i->val a=Math.toRadians((-90+i*120+tap*120).toDouble());drawCircle(ink.copy(alpha=.20f+.60f*action),s*.032f,Offset(c.x+cos(a).toFloat()*s*(.34f+action*.08f),c.y+sin(a).toFloat()*s*(.34f+action*.08f)))}
           }
       }
   }
}




@Composable
private fun DataPulseShellV4(
   pulseKey: Any?,
   modifier: Modifier = Modifier,
   content: @Composable () -> Unit
) {
   var pulsing by remember { mutableStateOf(false) }

   LaunchedEffect(pulseKey) {
       pulsing = true
       delay(220)
       pulsing = false
   }

   val scale by animateFloatAsState(
       targetValue = if (pulsing) 1.018f else 1f,
       animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
       label = "data-pulse-shell"
   )

   Box(
       modifier = modifier.graphicsLayer {
           scaleX = scale
           scaleY = scale
       }
   ) {
       content()
   }
}

@Composable
private fun ScannerRailV4(
   tone: Color,
   modifier: Modifier = Modifier
) {
   val infinite = rememberInfiniteTransition(label = "scanner-rail-v4")
   val alpha by infinite.animateFloat(
       initialValue = 0.28f,
       targetValue = 0.88f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "scanner-rail-alpha-v4"
   )

   Box(
       modifier = modifier
           .fillMaxWidth()
           .height(3.dp)
           .clip(RoundedCornerShape(999.dp))
           .background(
               Brush.linearGradient(
                   listOf(
                       Color.Transparent,
                       tone.copy(alpha = alpha),
                       Color.White.copy(alpha = alpha * 0.22f),
                       tone.copy(alpha = alpha * 0.68f),
                       Color.Transparent
                   )
               )
           )
   )
}

@Composable
private fun ProcessingOverlayV4(
   text: String,
   tone: Color,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current
   val infinite = rememberInfiniteTransition(label = "operation-ritual-v51")

   val pulse by infinite.animateFloat(
       initialValue = 0.28f,
       targetValue = 0.86f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "operation-ritual-pulse-v51"
   )

   val sweep by infinite.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1800, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "operation-ritual-sweep-v51"
   )

   val phaseClock by infinite.animateFloat(
       initialValue = 0f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2600, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "operation-ritual-phase-v51"
   )

   val normalized = text.lowercase()
   val title = when {
       "arming" in normalized || "delay" in normalized -> "Validando ventana"
       "closing" in normalized || "sellando" in normalized -> "Sellando compuerta"
       "pass" in normalized -> "Negociando acceso"
       else -> "Aplicando protocolo"
   }

   val phases = when {
       "pass" in normalized -> listOf("INTENCIÓN", "REGLAS", "TEMPORIZADOR", "RESPUESTA")
       "arming" in normalized || "delay" in normalized -> listOf("SOLICITUD", "VENTANA", "REGLAS", "ARMADO")
       else -> listOf("REGLAS", "SELLO", "PI-HOLE", "CONFIRMACIÓN")
   }

   val activeIndex = ((phaseClock * phases.size).toInt()).coerceIn(0, phases.lastIndex)
   val subtitle = phases.getOrNull(activeIndex)?.let { "Fase ${activeIndex + 1} · $it" } ?: "Sincronizando"

   Box(
       modifier = modifier
           .background(fg.shadow.copy(alpha = if (fg.isLight) 0.10f else 0.20f))
   ) {
       Canvas(modifier = Modifier.matchParentSize()) {
           val w = size.width
           val h = size.height
           val sx = w * (0.14f + 0.72f * ((sweep + 1f) / 2f))

           drawCircle(
               color = tone.copy(alpha = 0.055f + pulse * 0.045f),
               radius = w * 0.42f,
               center = Offset(w * 0.50f, h * 0.30f)
           )

           drawLine(
               color = tone.copy(alpha = 0.20f),
               start = Offset(sx, h * 0.04f),
               end = Offset(sx - w * 0.22f, h * 0.72f),
               strokeWidth = 3.0f,
               cap = StrokeCap.Round
           )
       }

       Card(
           colors = CardDefaults.cardColors(
               containerColor = if (fg.isLight) {
                   fg.surfaceHigh.copy(alpha = 0.92f)
               } else {
                   fg.surface.copy(alpha = 0.86f)
               }
           ),
           shape = RoundedCornerShape(26.dp),
           modifier = Modifier
               .align(Alignment.BottomCenter)
               .padding(horizontal = 16.dp, vertical = 18.dp)
               .fillMaxWidth()
               .border(
                   width = 1.dp,
                   brush = Brush.linearGradient(
                       listOf(
                           tone.copy(alpha = 0.26f + pulse * 0.28f),
                           fg.info.copy(alpha = 0.18f + pulse * 0.18f),
                           fg.border
                       )
                   ),
                   shape = RoundedCornerShape(26.dp)
               )
       ) {
           Column(
               modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp)
           ) {
               Row(
                   verticalAlignment = Alignment.CenterVertically
               ) {
                   Box(
                       modifier = Modifier
                           .size(38.dp)
                           .clip(RoundedCornerShape(15.dp))
                           .background(tone.copy(alpha = if (fg.isLight) 0.12f else 0.16f))
                           .border(
                               1.dp,
                               tone.copy(alpha = 0.30f + pulse * 0.30f),
                               RoundedCornerShape(15.dp)
                           ),
                       contentAlignment = Alignment.Center
                   ) {
                       MaterialGlyphV7(
                           name = "security",
                           tint = tone,
                           modifier = Modifier
                               .size(23.dp)
                               .graphicsLayer {
                                   scaleX = 0.94f + pulse * 0.12f
                                   scaleY = 0.94f + pulse * 0.12f
                               }
                       )
                   }

                   Spacer(Modifier.width(12.dp))

                   Column(modifier = Modifier.weight(1f)) {
                       AnimatedContent(
                           targetState = title,
                           label = "operation-title-v51"
                       ) { value ->
                           Text(
                               text = value,
                               color = fg.text,
                               style = MaterialTheme.typography.labelLarge,
                               fontWeight = FontWeight.Black,
                               maxLines = 1
                           )
                       }

                       Spacer(Modifier.height(3.dp))

                       AnimatedContent(
                           targetState = subtitle,
                           label = "operation-subtitle-v51"
                       ) { value ->
                           Text(
                               text = value.uppercase(),
                               color = fg.textMuted,
                               style = MaterialTheme.typography.labelSmall,
                               fontWeight = FontWeight.Black,
                               letterSpacing = 0.70.sp,
                               maxLines = 1
                           )
                       }
                   }

                   Spacer(Modifier.width(8.dp))

                   Text(
                       text = "LIVE",
                       color = tone.copy(alpha = 0.88f),
                       style = MaterialTheme.typography.labelSmall,
                       fontWeight = FontWeight.Black,
                       letterSpacing = 0.85.sp
                   )
               }

               Spacer(Modifier.height(11.dp))

               Row(
                   modifier = Modifier.fillMaxWidth(),
                   horizontalArrangement = Arrangement.spacedBy(6.dp)
               ) {
                   phases.forEachIndexed { index, phase ->
                       val active = index == activeIndex
                       Box(
                           modifier = Modifier
                               .weight(1f)
                               .height(5.dp)
                               .clip(RoundedCornerShape(999.dp))
                               .background(
                                   if (active) {
                                       tone.copy(alpha = 0.78f)
                                   } else {
                                       fg.borderStrong.copy(alpha = if (fg.isLight) 0.26f else 0.36f)
                                   }
                               )
                       )
                   }
               }
           }
       }
   }
}



@Composable
private fun FocusGateSkeletonV4(
   tone: Color,
   modifier: Modifier = Modifier
) {
   val infinite = rememberInfiniteTransition(label = "focusgate-skeleton-v4")
   val alpha by infinite.animateFloat(
       initialValue = 0.20f,
       targetValue = 0.72f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "skeleton-alpha-v4"
   )

   Column(modifier) {
       repeat(3) { index ->
           Box(
               modifier = Modifier
                   .fillMaxWidth(
                       when (index) {
                           0 -> 0.72f
                           1 -> 0.92f
                           else -> 0.54f
                       }
                   )
                   .height(if (index == 0) 10.dp else 8.dp)
                   .clip(RoundedCornerShape(999.dp))
                   .background(tone.copy(alpha = alpha * (0.72f - index * 0.12f)))
           )

           if (index != 2) {
               Spacer(Modifier.height(8.dp))
           }
       }
   }
}

@Composable
internal fun MiniStatusPillV4(
   text: String,
   tone: Color,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current
   val fillAlpha = if (fg.isLight) 0.10f else 0.12f
   val borderAlpha = if (fg.isLight) 0.28f else 0.36f

   Box(
       modifier = modifier
           .clip(RoundedCornerShape(999.dp))
           .background(tone.copy(alpha = fillAlpha))
           .border(1.dp, tone.copy(alpha = borderAlpha), RoundedCornerShape(999.dp))
           .padding(horizontal = 12.dp, vertical = 7.dp)
   ) {
       Text(
           text = text,
           color = tone,
           style = MaterialTheme.typography.labelSmall,
           fontWeight = FontWeight.Black,
           letterSpacing = 1.0.sp,
           maxLines = 1
       )
   }
}



@Composable
private fun RitualDividerV4(
   tone: Color,
   modifier: Modifier = Modifier
) {
   Box(
       modifier = modifier
           .fillMaxWidth()
           .height(1.dp)
           .background(
               Brush.linearGradient(
                   listOf(
                       Color.Transparent,
                       tone.copy(alpha = 0.32f),
                       Color.White.copy(alpha = 0.08f),
                       tone.copy(alpha = 0.18f),
                       Color.Transparent
                   )
               )
           )
   )
}


@Composable
private fun GateHeroCardV3(
   remoteState: RemoteFocusState,
   narrativePresentation: NarrativePresentation,
   modeColor: Color,
   gateText: String,
   busy: Boolean,
   sealNow: () -> Unit,
   cancelPending: () -> Unit
) {
   val fg = LocalFocusGatePalette.current
   var wisdomOpen by remember { mutableStateOf(false) }
   var orbPressed by remember { mutableStateOf(false) }
   val orbInteraction=remember{MutableInteractionSource()}
   val orbHeld by orbInteraction.collectIsPressedAsState()

   val orbTapScale by animateFloatAsState(
       targetValue = when { orbPressed -> 1.08f; orbHeld -> 1.13f; else -> 1f },
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMediumLow
       ),
       label = "gate-orb-tap-pop-v52"
   )

   LaunchedEffect(orbPressed) {
       if (orbPressed) {
           delay(135)
           orbPressed = false
       }
   }

   val actionLabel = when (remoteState.mode) {
       "pending" -> "Cancelar apertura"
       "open" -> "Sellar ahora"
       "locked" -> "Reforzar sello"
       else -> "Sincronizar sello"
   }

   val processingText = when (remoteState.mode) {
       "pending" -> "ARMING DELAY WINDOW"
       "open" -> "CLOSING LOCAL GATE"
       else -> "PROCESSING CONTROL ROOM"
   }

   DataPulseShellV4(
       pulseKey = "${remoteState.mode}-${remoteState.score}-${remoteState.title}-${remoteState.ok}",
       modifier = Modifier.fillMaxWidth()
   ) {
       Box(
           modifier = Modifier
               .fillMaxWidth()
               .clip(RoundedCornerShape(38.dp))
       ) {
           Card(
               colors = CardDefaults.cardColors(containerColor = fg.surface),
               shape = RoundedCornerShape(38.dp),
               modifier = Modifier
                   .fillMaxWidth()
                   .border(
                       width = 1.dp,
                       brush = Brush.linearGradient(
                           listOf(
                               modeColor.copy(alpha = if (fg.isLight) 0.52f else 0.78f),
                               fg.borderStrong,
                               fg.border
                           )
                       ),
                       shape = RoundedCornerShape(38.dp)
                   )
           ) {
               Column(Modifier.padding(22.dp)) {
                   Spacer(Modifier.height(8.dp))

                   Row(
                       modifier = Modifier.fillMaxWidth(),
                       verticalAlignment = Alignment.CenterVertically,
                       horizontalArrangement = Arrangement.spacedBy(18.dp)
                   ) {
                       Box(
                           modifier = Modifier
                               .graphicsLayer {
                                   scaleX = orbTapScale
                                   scaleY = orbTapScale
                               }
                               .clip(CircleShape)
                               .clickable(interactionSource=orbInteraction,indication=null) {
                                   orbPressed = true
                                   wisdomOpen = true
                               }
                       ) {
                           LivingGateOrbV3(
                               mode = remoteState.mode,
                               score = remoteState.score.coerceIn(0, 100),
                               color = modeColor,
                               narrativePresentation = narrativePresentation
                           )
                       }

                       Column(modifier = Modifier.weight(1f)) {
                           Row(
                               verticalAlignment = Alignment.CenterVertically,
                               horizontalArrangement = Arrangement.spacedBy(8.dp)
                           ) {
                               MiniStatusPillV4(
                                   text = if (remoteState.ok) "LIVE" else "SYNC",
                                   tone = if (remoteState.ok) modeColor else fg.warning
                               )

                               MiniStatusPillV4(
                                   text = "LOCAL",
                                   tone = fg.gate
                               )
                           }

                           Spacer(Modifier.height(12.dp))

                           Text(
                               text = "GATE STATE",
                               color = modeColor,
                               style = MaterialTheme.typography.labelMedium,
                               fontWeight = FontWeight.Black,
                               letterSpacing = 1.8.sp
                           )

                           Spacer(Modifier.height(7.dp))

                           GateStatePopLabelV52(
                               text = remoteState.mode.uppercase(),
                               color = fg.text
                           )

                           Spacer(Modifier.height(8.dp))

                           Crossfade(
                               targetState = gateText,
                               label = "gate-text-crossfade-themed"
                           ) { value ->
                               Text(
                                   text = value,
                                   color = fg.textMuted,
                                   style = MaterialTheme.typography.bodyMedium,
                                   fontWeight = FontWeight.Medium,
                                   maxLines = 3
                               )
                           }
                       }
                   }

                   if (!remoteState.ok) {
                       Spacer(Modifier.height(18.dp))
                       FocusGateSkeletonV4(tone = fg.gate)
                   }

                   if (remoteState.categories.isNotEmpty()) {
                       Spacer(Modifier.height(16.dp))
                       RitualDividerV4(tone = modeColor)
                       Spacer(Modifier.height(12.dp))

                       Text(
                           text = "Compuertas activas · ${remoteState.categories.joinToString(" · ")}",
                           color = fg.textMuted,
                           style = MaterialTheme.typography.bodySmall,
                           fontWeight = FontWeight.Bold
                       )
                   }

                   Spacer(Modifier.height(18.dp))

                   SealActionButtonV50(
                      label = actionLabel,
                      mode = remoteState.mode,
                      tone = modeColor,
                      enabled = !busy,
                      modifier = Modifier.fillMaxWidth(),
                      onClick = {
                          if (remoteState.mode == "pending") cancelPending() else sealNow()
                      }
                  )
               }
           }

           if (busy) {
               ProcessingOverlayV4(
                   text = processingText,
                   tone = modeColor,
                   modifier = Modifier.matchParentSize()
               )
           }
       }
   }


   if (wisdomOpen) {
       GateWisdomPanelV52(
           tone = modeColor,
           mode = remoteState.mode,
           score = remoteState.score.coerceIn(0, 100),
           onDismiss = { wisdomOpen = false }
       )
   }

}




internal fun passSemanticToneV59(
   label: String,
   fallback: Color,
   fg: FocusGatePalette
): Color {
   val key = label.lowercase()

   fun themed(light: Long, dark: Long): Color {
       return if (fg.isLight) Color(light) else Color(dark)
   }

   return when {
       "stream" in key || "video" in key || "vídeo" in key || "musica" in key || "música" in key -> {
           // Streaming / azul
           themed(0xFF2563EB, 0xFF60A5FA)
       }

       "gaming" in key || "game" in key || "juego" in key || "juegos" in key -> {
           // Gaming / rojo
           themed(0xFFDC2626, 0xFFF87171)
       }

       "shopping" in key || "shop" in key || "tienda" in key || "compras" in key || "market" in key -> {
           // Shopping / amarillo
           themed(0xFFD97706, 0xFFFBBF24)
       }

       "social" in key || "chat" in key || "network" in key || "redes" in key -> {
           // Social / celeste
           themed(0xFF0891B2, 0xFF67E8F9)
       }

       "nsfw" in key || "adult" in key || "porno" in key || "sensible" in key -> {
           // NSFW / magenta
           themed(0xFFDB2777, 0xFFF472B6)
       }

       "free" in key || "libre" in key || "temporary" in key || "green" in key || "general" in key -> {
           // Free Pass / verde
           themed(0xFF16A34A, 0xFF86EFAC)
       }

       else -> fallback
   }
}

private fun actionButtonContentColorV59(
   label: String,
   fg: FocusGatePalette
): Color {
   val key = label.lowercase()

   return when {
       // Colores claros: texto oscuro.
       "shopping" in key || "shop" in key || "tienda" in key || "compras" in key -> fg.bg0
       "social" in key || "chat" in key || "redes" in key -> fg.bg0
       "free" in key || "libre" in key || "temporary" in key || "green" in key || "general" in key -> fg.bg0

       // Colores fuertes: texto claro en dark, oscuro en light.
       else -> if (fg.isLight) fg.text else Color.White
   }
}

internal fun sealActionGradientV67(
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
       tone.copy(alpha = if (fg.isLight) 0.92f else 0.76f),
       fg.info.copy(alpha = if (fg.isLight) 0.78f else 0.54f),
       tone.copy(alpha = if (fg.isLight) 0.88f else 0.72f)
   )
}

@Composable
internal fun SealActionButtonV50(
   label: String,
   mode: String,
   tone: Color,
   enabled: Boolean,
   modifier: Modifier = Modifier,
   onClick: () -> Unit
) {
   val fg = LocalFocusGatePalette.current
   var pressed by remember { mutableStateOf(false) }
   var fireClick by remember { mutableStateOf(false) }

   val infinite = rememberInfiniteTransition(label = "seal-action-idle-v51")

   val glow by infinite.animateFloat(
       initialValue = 0.18f,
       targetValue = 0.52f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "seal-action-glow-v51"
   )

   val sweep by infinite.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2600, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "seal-action-sweep-v51"
   )

   val pressScale by animateFloatAsState(
       targetValue = if (pressed) 0.975f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMedium
       ),
       label = "seal-action-press-v51"
   )

   val shieldScale by animateFloatAsState(
       targetValue = if (pressed) 1.18f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMediumLow
       ),
       label = "seal-shield-pop-v51"
   )

   val shape = RoundedCornerShape(24.dp)
   val contentColor = actionButtonContentColorV59(label, fg)
   val iconName = when (mode) {
       "pending" -> "pass"
       "open" -> "gate"
       else -> "security"
   }

   Box(
       modifier = modifier
           .height(58.dp)
           .graphicsLayer {
               scaleX = pressScale
               scaleY = pressScale
               alpha = if (enabled) 1f else 0.48f
           }
           .clip(shape)
           .background(
               Brush.linearGradient(
                   sealActionGradientV67(fg, tone)
               )
           )
           .border(
               width = 1.dp,
               brush = Brush.linearGradient(
                   listOf(
                       Color.White.copy(alpha = if (fg.isLight) 0.46f else 0.20f),
                       tone.copy(alpha = 0.42f + glow * 0.38f),
                       fg.border
                   )
               ),
               shape = shape
           )
           .clickable(enabled = enabled) {
               pressed = true
               fireClick = true
           }
   ) {
       Canvas(modifier = Modifier.matchParentSize()) {
           val sx = size.width * (0.10f + 0.76f * ((sweep + 1f) / 2f))

           drawCircle(
               color = Color.White.copy(alpha = if (fg.isLight) 0.13f else 0.07f),
               radius = size.width * 0.30f,
               center = Offset(size.width * 0.04f, 0f)
           )

           drawLine(
               color = Color.White.copy(alpha = if (fg.isLight) 0.28f else 0.18f),
               start = Offset(sx, 0f),
               end = Offset(sx - size.width * 0.18f, size.height),
               strokeWidth = 3.0f,
               cap = StrokeCap.Round
           )
       }

       Row(
           modifier = Modifier
               .fillMaxSize()
               .padding(horizontal = 15.dp),
           verticalAlignment = Alignment.CenterVertically
       ) {
           Box(
               modifier = Modifier
                   .size(39.dp)
                   .graphicsLayer {
                       scaleX = shieldScale
                       scaleY = shieldScale
                   }
                   .clip(RoundedCornerShape(15.dp))
                   .background(
                       if (fg.isLight) {
                           Color.White.copy(alpha = 0.34f)
                       } else {
                           fg.bg0.copy(alpha = 0.22f)
                       }
                   )
                   .border(
                       1.dp,
                       Color.White.copy(alpha = if (fg.isLight) 0.42f else 0.16f),
                       RoundedCornerShape(15.dp)
                   ),
               contentAlignment = Alignment.Center
           ) {
               MaterialGlyphV7(
                   name = iconName,
                   tint = contentColor,
                   modifier = Modifier.size(23.dp)
               )
           }

           Spacer(Modifier.width(14.dp))

           AnimatedContent(
               targetState = label,
               label = "seal-action-label-v51",
               modifier = Modifier.weight(1f)
           ) { value ->
               Text(
                   text = value,
                   color = contentColor,
                   style = MaterialTheme.typography.labelLarge,
                   fontWeight = FontWeight.Black,
                   letterSpacing = 0.25.sp,
                   maxLines = 1
               )
           }
       }
   }

   LaunchedEffect(fireClick) {
       if (fireClick) {
           delay(115)
           onClick()
           pressed = false
           fireClick = false
       }
   }
}



@Composable
private fun GateStatePopLabelV52(
   text: String,
   color: Color,
   modifier: Modifier = Modifier
) {
   AnimatedContent(
       targetState = text,
       transitionSpec = {
           (
               scaleIn(
                   animationSpec = spring(
                       dampingRatio = Spring.DampingRatioMediumBouncy,
                       stiffness = Spring.StiffnessMediumLow
                   ),
                   initialScale = 0.88f
               ) + fadeIn(
                   animationSpec = tween(220, easing = FastOutSlowInEasing),
                   initialAlpha = 0.20f
               )
           ) togetherWith (
               scaleOut(
                   animationSpec = tween(160, easing = FastOutSlowInEasing),
                   targetScale = 1.08f
               ) + fadeOut(
                   animationSpec = tween(140, easing = FastOutSlowInEasing),
                   targetAlpha = 0f
               )
           )
       },
       label = "gate-state-pop-v52",
       modifier = modifier
   ) { value ->
       Text(
           text = value,
           color = color,
           style = MaterialTheme.typography.headlineLarge,
           fontWeight = FontWeight.Black,
           maxLines = 1
       )
   }
}

private data class DisciplineWisdomV52(
   val source: String,
   val phrase: String
)

private fun disciplineWisdomForScoreV53(score: Int): List<DisciplineWisdomV52> {
   return when {
       score >= 85 -> listOf(
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "Tienes poder sobre tu mente, no sobre los acontecimientos externos."
           ),
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "No pierdas más tiempo discutiendo cómo debe ser un buen hombre. Sé uno."
           ),
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "La felicidad de tu vida depende de la calidad de tus pensamientos."
           ),
           DisciplineWisdomV52(
               source = "Epicteto",
               phrase = "Primero dite a ti mismo lo que quieres ser; luego haz lo que tengas que hacer."
           ),
           DisciplineWisdomV52(
               source = "Epicteto",
               phrase = "Lo que depende de ti son tus juicios, impulsos y actos."
           ),
           DisciplineWisdomV52(
               source = "Séneca",
               phrase = "La vida se mide por acciones, no por tiempo."
           ),
           DisciplineWisdomV52(
               source = "Aristóteles",
               phrase = "La virtud se perfecciona por el hábito."
           ),
           DisciplineWisdomV52(
               source = "Confucio",
               phrase = "El hombre superior actúa antes de hablar."
           ),
           DisciplineWisdomV52(
               source = "Lao-Tsé",
               phrase = "Quien se domina a sí mismo es poderoso."
           ),
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "Haz cada acto como si fuera el último de tu vida."
           )
       )

       score >= 55 -> listOf(
           DisciplineWisdomV52(
               source = "Epicteto",
               phrase = "No son las cosas las que nos perturban, sino las opiniones que tenemos de ellas."
           ),
           DisciplineWisdomV52(
               source = "Séneca",
               phrase = "Mientras se demora, la vida pasa."
           ),
           DisciplineWisdomV52(
               source = "Epicteto",
               phrase = "Distingue primero si esto depende de ti."
           ),
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "Si buscas tranquilidad, haz menos."
           ),
           DisciplineWisdomV52(
               source = "Lao-Tsé",
               phrase = "Un viaje de mil millas comienza bajo los pies."
           ),
           DisciplineWisdomV52(
               source = "Confucio",
               phrase = "Saber lo que sabes y lo que no sabes: eso es sabiduría."
           ),
           DisciplineWisdomV52(
               source = "Aristóteles",
               phrase = "Somos lo que hacemos repetidamente."
           ),
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "Vuelve a ti mismo; allí está la fuente del bien."
           ),
           DisciplineWisdomV52(
               source = "Epicteto",
               phrase = "No pretendas que las cosas ocurran como quieres."
           ),
           DisciplineWisdomV52(
               source = "Séneca",
               phrase = "No es pobre quien tiene poco, sino quien desea demasiado."
           )
       )

       else -> listOf(
           DisciplineWisdomV52(
               source = "Séneca",
               phrase = "Sufrimos más en la imaginación que en la realidad."
           ),
           DisciplineWisdomV52(
               source = "Epicteto",
               phrase = "La dificultad muestra lo que son los hombres."
           ),
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "Si algo externo te aflige, no es eso lo que te perturba, sino tu juicio sobre ello."
           ),
           DisciplineWisdomV52(
               source = "Séneca",
               phrase = "No tenemos poco tiempo; perdemos mucho."
           ),
           DisciplineWisdomV52(
               source = "Epicteto",
               phrase = "No pidas que los sucesos sean como quieres; quiere que sean como suceden."
           ),
           DisciplineWisdomV52(
               source = "Lao-Tsé",
               phrase = "El sabio no se aferra; por eso no pierde."
           ),
           DisciplineWisdomV52(
               source = "Confucio",
               phrase = "Aprender sin pensar es inútil; pensar sin aprender es peligroso."
           ),
           DisciplineWisdomV52(
               source = "Marco Aurelio",
               phrase = "El obstáculo se convierte en camino."
           ),
           DisciplineWisdomV52(
               source = "Aristóteles",
               phrase = "Los actos justos forman al hombre justo."
           ),
           DisciplineWisdomV52(
               source = "Séneca",
               phrase = "Comienza a vivir ahora."
           )
       )
   }
}





@Composable
private fun WisdomReadingMistV54(
   tone: Color,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current

   Canvas(modifier = modifier) {
       val w = size.width
       val h = size.height

       val baseColor = when (fg.id) {
           FocusGateThemeId.NORD_LIGHT -> Color.White
           FocusGateThemeId.NORD_DARK -> fg.bg1
           else -> fg.bg1
       }

       val alpha = when (fg.id) {
           FocusGateThemeId.NORD_LIGHT -> 0.58f
           FocusGateThemeId.NORD_DARK -> 0.25f
           else -> 0.21f
       }

       drawCircle(
           brush = Brush.radialGradient(
               colors = listOf(
                   baseColor.copy(alpha = alpha),
                   baseColor.copy(alpha = alpha * 0.40f),
                   Color.Transparent
               ),
               center = Offset(w * 0.50f, h * 0.45f),
               radius = w * 0.58f
           ),
           radius = w * 0.58f,
           center = Offset(w * 0.50f, h * 0.45f)
       )

       drawOval(
           brush = Brush.radialGradient(
               colors = listOf(
                   baseColor.copy(alpha = alpha * 0.64f),
                   baseColor.copy(alpha = alpha * 0.25f),
                   Color.Transparent
               ),
               center = Offset(w * 0.50f, h * 0.48f),
               radius = w * 0.52f
           ),
           topLeft = Offset(w * 0.03f, h * 0.10f),
           size = Size(w * 0.94f, h * 0.76f)
       )

       drawCircle(
           color = tone.copy(alpha = if (fg.isLight) 0.035f else 0.050f),
           radius = w * 0.34f,
           center = Offset(w * 0.52f, h * 0.50f)
       )
   }
}





@Composable
private fun GateWisdomPanelV52(
   tone: Color,
   mode: String,
   score: Int,
   onDismiss: () -> Unit
) {
   val fg = LocalFocusGatePalette.current
   val ambient = LocalNarrativeAmbientState.current
   val sakuraBloom = remember(ambient) {
       SakuraBloomProfile.from(ambient.snapshot, ambient.mode)
   }
   val scrimInteraction = remember { MutableInteractionSource() }

   val quote = remember(score, mode, fg.id) {
       disciplineWisdomForScoreV53(score)
           .random(kotlin.random.Random(System.nanoTime()))
   }

   var shown by remember { mutableStateOf(false) }

   LaunchedEffect(Unit) {
       shown = true
   }

   val alpha by animateFloatAsState(
       targetValue = if (shown) 1f else 0f,
       animationSpec = tween(560, easing = FastOutSlowInEasing),
       label = "wisdom-cloud-alpha-v57"
   )

   val quoteScale by animateFloatAsState(
       targetValue = if (shown) 1f else 0.94f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioNoBouncy,
           stiffness = Spring.StiffnessLow
       ),
       label = "wisdom-quote-scale-v57"
   )

   val landscape = rememberInfiniteTransition(label = "wisdom-cloudscape-landscape-v57")

   val drift by landscape.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 8200, easing = LinearEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "wisdom-cloudscape-drift-v57"
   )

   val snowFall by landscape.animateFloat(
       initialValue = 0f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 4200, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "wisdom-cloudscape-snow-v57"
   )

   val shooting by landscape.animateFloat(
       initialValue = -0.28f,
       targetValue = 1.18f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 5200, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "wisdom-cloudscape-shooting-v57"
   )

   val scrimAlpha = when (fg.id) {
       FocusGateThemeId.SAKURA_WASHI -> 0.32f
       FocusGateThemeId.NORD_LIGHT -> 0.22f
       FocusGateThemeId.NORD_DARK -> 0.52f
       else -> 0.50f
   }

   val quoteColor = when (fg.id) {
       FocusGateThemeId.SAKURA_WASHI -> fg.text
       FocusGateThemeId.NORD_LIGHT -> Color(0xFF1D2B36)
       FocusGateThemeId.NORD_DARK -> Color(0xFFF4F8FB)
       else -> Color(0xFFF2F8FF)
   }

   val authorColor = when (fg.id) {
       FocusGateThemeId.SAKURA_WASHI -> fg.profile
       FocusGateThemeId.NORD_LIGHT -> Color(0xFF43596B)
       FocusGateThemeId.NORD_DARK -> Color(0xFFDDEBF2)
       else -> fg.textMuted
   }

   Dialog(
       onDismissRequest = onDismiss,
       properties = DialogProperties(usePlatformDefaultWidth = false)
   ) {
       Box(
           modifier = Modifier
               .fillMaxSize()
               .background(fg.shadow.copy(alpha = scrimAlpha * alpha))
               .clickable(
                   interactionSource = scrimInteraction,
                   indication = null
               ) { onDismiss() },
           contentAlignment = Alignment.Center
       ) {
           if (fg.id == FocusGateThemeId.SAKURA_WASHI) {
               SakuraWashiLandscapeLayer(
                   palette = fg,
                   profile = sakuraBloom,
                   modifier = Modifier.matchParentSize().graphicsLayer { this.alpha = alpha },
                   immersive = true
               )
               Canvas(Modifier.matchParentSize().graphicsLayer { this.alpha = alpha }) {
                   drawOval(
                       Brush.radialGradient(
                           listOf(
                               fg.surfaceHigh.copy(alpha = .82f),
                               fg.surface.copy(alpha = .48f),
                               Color.Transparent
                           ),
                           center = Offset(size.width * .50f, size.height * .48f),
                           radius = size.width * .52f
                       ),
                       topLeft = Offset(size.width * .04f, size.height * .27f),
                       size = Size(size.width * .92f, size.height * .42f)
                   )
               }
               SakuraWashiInfectionOverlay(
                   profile = sakuraBloom,
                   palette = fg,
                   modifier = Modifier.matchParentSize()
               )
           } else {
               WisdomCloudscapeV54(
                   drift = drift,
                   snowFall = snowFall,
                   shooting = shooting,
                   tone = tone,
                   score = score,
                   modifier = Modifier
                       .matchParentSize()
                       .graphicsLayer { this.alpha = alpha }
               )
           }

           if (fg.id == FocusGateThemeId.EVERFOREST) {
               ForestReadingClearingV1(
                   tone = tone,
                   modifier = Modifier.matchParentSize().graphicsLayer { this.alpha = alpha }
               )
           } else if (fg.id != FocusGateThemeId.SAKURA_WASHI) {
               WisdomReadingMistV54(
                   tone = tone,
                   modifier = Modifier
                       .align(Alignment.Center)
                       .fillMaxWidth()
                       .height(330.dp)
                       .offset(y = (-56).dp)
                       .padding(horizontal = 10.dp)
                       .graphicsLayer { this.alpha = alpha }
               )
           }

           Column(
               modifier = Modifier
                   .align(Alignment.Center)
                   .offset(y = if (fg.id == FocusGateThemeId.SAKURA_WASHI) 12.dp else (-72).dp)
                   .padding(horizontal = 28.dp)
                   .graphicsLayer {
                       this.alpha = alpha
                       scaleX = quoteScale
                       scaleY = quoteScale
                   },
               horizontalAlignment = Alignment.CenterHorizontally
           ) {
               Text(
                   text = quote.phrase,
                   color = quoteColor,
                   style = MaterialTheme.typography.headlineSmall,
                   fontWeight = FontWeight.Black,
                   textAlign = TextAlign.Center,
                   lineHeight = 34.sp,
                   letterSpacing = (-0.35).sp,
                   maxLines = 5
               )

               Spacer(Modifier.height(17.dp))

               Text(
                   text = "— ${quote.source}",
                   color = authorColor.copy(alpha = 0.92f),
                   style = MaterialTheme.typography.titleMedium,
                   fontWeight = FontWeight.Bold,
                   letterSpacing = 0.20.sp,
                   textAlign = TextAlign.Center,
                   maxLines = 1
               )

               Spacer(Modifier.height(22.dp))

               Text(
                   text = "toca en cualquier parte para volver",
                   color = authorColor.copy(alpha = 0.54f),
                   style = MaterialTheme.typography.labelMedium,
                   fontWeight = FontWeight.Bold,
                   letterSpacing = 0.45.sp
               )
           }
       }
   }
}

@Composable
private fun ForestReadingClearingV1(tone: Color, modifier: Modifier = Modifier) {
    val fg = LocalFocusGatePalette.current
    Canvas(modifier) {
        val w=size.width; val h=size.height
        drawOval(
            brush=Brush.radialGradient(listOf(fg.warning.copy(alpha=.13f),fg.accent.copy(alpha=.055f),Color.Transparent),center=Offset(w*.50f,h*.43f),radius=w*.48f),
            topLeft=Offset(w*.08f,h*.18f),size=Size(w*.84f,h*.52f)
        )
        repeat(5){i->
            val x=w*(.26f+i*.12f)
            drawLine(fg.warning.copy(alpha=.018f+i*.006f),Offset(x-w*.09f,0f),Offset(x+w*.10f,h*.70f),18f,StrokeCap.Round)
        }
        drawOval(tone.copy(alpha=.045f),Offset(w*.18f,h*.66f),Size(w*.64f,h*.12f))
    }
}











@Composable
private fun WisdomCloudscapeV54(
   drift: Float,
   snowFall: Float = 0f,
   shooting: Float = 0f,
   tone: Color,
   score: Int,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current

   val density = when {
       score >= 85 -> 0.78f
       score >= 55 -> 0.96f
       else -> 1.14f
   }

   Canvas(modifier = modifier) {
       val w = size.width
       val h = size.height
       val dx = drift * w * 0.075f

       fun cloud(cx: Float, cy: Float, scale: Float, color: Color, alpha: Float) {
           drawCircle(color.copy(alpha = alpha), radius = 64f * scale, center = Offset(cx + dx, cy))
           drawCircle(color.copy(alpha = alpha * 0.90f), radius = 49f * scale, center = Offset(cx - 56f * scale + dx, cy + 14f * scale))
           drawCircle(color.copy(alpha = alpha * 0.84f), radius = 55f * scale, center = Offset(cx + 62f * scale + dx, cy + 17f * scale))
           drawOval(
               color = color.copy(alpha = alpha * 0.78f),
               topLeft = Offset(cx - 124f * scale + dx, cy + 26f * scale),
               size = Size(248f * scale, 66f * scale)
           )
       }

       fun star(x: Float, y: Float, radius: Float, alpha: Float) {
           drawCircle(
               color = fg.text.copy(alpha = alpha),
               radius = radius,
               center = Offset(w * x + dx * 0.15f, h * y)
           )
       }

       fun flake(x: Float, yBase: Float, r: Float, alpha: Float, driftMul: Float = 0.18f) {
           val y = (yBase + snowFall) % 1f
           val c = if (fg.id == FocusGateThemeId.NORD_LIGHT) fg.info else Color.White
           for (a in listOf(0f, 60f, 120f)) {
               val rad = a.toDouble() * Math.PI / 180.0
               val vx = (kotlin.math.cos(rad) * r).toFloat()
               val vy = (kotlin.math.sin(rad) * r).toFloat()
               drawLine(
                   color = c.copy(alpha = alpha),
                   start = Offset(w * x - vx + dx * driftMul, h * y - vy),
                   end = Offset(w * x + vx + dx * driftMul, h * y + vy),
                   strokeWidth = 1.35f,
                   cap = StrokeCap.Round
               )
           }
       }

       fun mountain(points: List<Offset>, color: Color) {
           val path = Path().apply {
               moveTo(points.first().x, points.first().y)
               points.drop(1).forEach { lineTo(it.x, it.y) }
               close()
           }
           drawPath(path, color)
       }

       when (fg.id) {
           FocusGateThemeId.NIGHTCORE -> {
               // Blue Night: cielo de pantalla completa, no recuadro.
               drawCircle(
                   color = fg.accent.copy(alpha = 0.080f),
                   radius = w * 0.42f,
                   center = Offset(w * 0.76f + dx * 0.08f, h * 0.20f)
               )

               drawCircle(
                   color = fg.info.copy(alpha = 0.30f),
                   radius = w * 0.060f,
                   center = Offset(w * 0.75f + dx * 0.10f, h * 0.18f)
               )

               drawCircle(
                   color = fg.shadow.copy(alpha = 0.92f),
                   radius = w * 0.052f,
                   center = Offset(w * 0.78f + dx * 0.10f, h * 0.165f)
               )

               listOf(
                   Triple(0.06f, 0.10f, 0.24f), Triple(0.12f, 0.21f, 0.32f),
                   Triple(0.18f, 0.43f, 0.20f), Triple(0.23f, 0.69f, 0.16f),
                   Triple(0.31f, 0.13f, 0.42f), Triple(0.37f, 0.36f, 0.22f),
                   Triple(0.43f, 0.82f, 0.16f), Triple(0.49f, 0.24f, 0.30f),
                   Triple(0.56f, 0.48f, 0.18f), Triple(0.62f, 0.74f, 0.16f),
                   Triple(0.67f, 0.15f, 0.34f), Triple(0.73f, 0.39f, 0.22f),
                   Triple(0.80f, 0.23f, 0.30f), Triple(0.84f, 0.57f, 0.20f),
                   Triple(0.90f, 0.69f, 0.18f), Triple(0.95f, 0.32f, 0.24f),
                   Triple(0.14f, 0.78f, 0.16f), Triple(0.71f, 0.86f, 0.14f)
               ).forEachIndexed { i, t ->
                   val twinkle = 0.76f + 0.24f * ((snowFall + i * 0.071f) % 1f)
                   star(t.first, t.second, 1.25f + (i % 3) * 0.65f, t.third * twinkle)
               }

               val sx = w * ((shooting * 1.12f + 0.04f) % 1.16f)
               drawLine(
                   color = fg.info.copy(alpha = 0.33f),
                   start = Offset(sx + dx * 0.16f, h * 0.16f),
                   end = Offset(sx - w * 0.24f + dx * 0.16f, h * 0.29f),
                   strokeWidth = 2.4f,
                   cap = StrokeCap.Round
               )

               cloud(w * 0.18f, h * 0.36f, 0.98f * density, fg.info, 0.070f)
               cloud(w * 0.84f, h * 0.53f, 1.10f * density, fg.accent, 0.055f)
               cloud(w * 0.50f, h * 0.77f, 1.52f * density, tone, 0.052f)
               cloud(w * 0.18f, h * 0.88f, 1.18f * density, fg.info, 0.042f)
           }

           FocusGateThemeId.NORD_DARK -> {
               // Nord Dark fullscreen: aurora y paisaje polar por toda la screen.
               drawRoundRect(
                   brush = Brush.horizontalGradient(
                       listOf(
                           Color.Transparent,
                           fg.pass.copy(alpha = 0.12f),
                           fg.info.copy(alpha = 0.22f),
                           fg.security.copy(alpha = 0.11f),
                           Color.Transparent
                       )
                   ),
                   topLeft = Offset(w * 0.03f + dx * 0.18f, h * 0.10f),
                   size = Size(w * 0.94f, h * 0.16f),
                   cornerRadius = CornerRadius(220f, 220f)
               )

               mountain(
                   listOf(
                       Offset(w * 0.02f, h * 0.78f),
                       Offset(w * 0.22f, h * 0.54f),
                       Offset(w * 0.43f, h * 0.78f)
                   ),
                   fg.info.copy(alpha = 0.105f)
               )

               mountain(
                   listOf(
                       Offset(w * 0.34f, h * 0.80f),
                       Offset(w * 0.62f, h * 0.47f),
                       Offset(w * 0.98f, h * 0.80f)
                   ),
                   fg.textMuted.copy(alpha = 0.090f)
               )

               drawLine(
                   color = fg.info.copy(alpha = 0.15f),
                   start = Offset(w * 0.06f + dx * 0.10f, h * 0.78f),
                   end = Offset(w * 0.94f + dx * 0.10f, h * 0.78f),
                   strokeWidth = 2.0f,
                   cap = StrokeCap.Round
               )

               repeat(34) { i ->
                   val x = ((i * 0.173f) % 1f)
                   val yBase = ((i * 0.101f + 0.03f) % 1f)
                   flake(x, yBase, 2.8f + (i % 3) * 1.10f, 0.065f + (i % 4) * 0.030f)
               }

               cloud(w * 0.16f, h * 0.39f, 1.00f * density, Color.White, 0.060f)
               cloud(w * 0.80f, h * 0.52f, 1.18f * density, fg.info, 0.055f)
               cloud(w * 0.50f, h * 0.82f, 1.58f * density, Color.White, 0.045f)
               cloud(w * 0.25f, h * 0.92f, 1.12f * density, fg.info, 0.032f)
           }

           FocusGateThemeId.NORD_LIGHT -> {
               // Nord Mist fullscreen: niebla y flakes amplios.
               drawCircle(
                   color = Color.White.copy(alpha = 0.24f),
                   radius = w * 0.34f,
                   center = Offset(w * 0.72f + dx * 0.08f, h * 0.18f)
               )

               drawCircle(
                   color = fg.info.copy(alpha = 0.080f),
                   radius = w * 0.42f,
                   center = Offset(w * 0.34f + dx * 0.10f, h * 0.53f)
               )

               mountain(
                   listOf(
                       Offset(w * 0.02f, h * 0.80f),
                       Offset(w * 0.28f, h * 0.58f),
                       Offset(w * 0.52f, h * 0.80f)
                   ),
                   fg.info.copy(alpha = 0.070f)
               )

               mountain(
                   listOf(
                       Offset(w * 0.42f, h * 0.82f),
                       Offset(w * 0.72f, h * 0.55f),
                       Offset(w * 1.02f, h * 0.82f)
                   ),
                   fg.textMuted.copy(alpha = 0.055f)
               )

               drawLine(
                   color = fg.info.copy(alpha = 0.13f),
                   start = Offset(w * 0.08f + dx * 0.07f, h * 0.79f),
                   end = Offset(w * 0.92f + dx * 0.07f, h * 0.79f),
                   strokeWidth = 2.0f,
                   cap = StrokeCap.Round
               )

               repeat(32) { i ->
                   val x = ((i * 0.193f) % 1f)
                   val yBase = ((i * 0.119f + 0.04f) % 1f)
                   flake(x, yBase, 2.6f + (i % 2) * 1.0f, 0.090f + (i % 3) * 0.028f)
               }

               cloud(w * 0.14f, h * 0.35f, 1.16f * density, Color.White, 0.24f)
               cloud(w * 0.84f, h * 0.50f, 1.22f * density, Color.White, 0.20f)
               cloud(w * 0.50f, h * 0.82f, 1.70f * density, Color.White, 0.18f)
               cloud(w * 0.36f, h * 0.60f, 0.98f * density, fg.accent, 0.045f)
               cloud(w * 0.74f, h * 0.90f, 1.16f * density, Color.White, 0.13f)
           }

           FocusGateThemeId.EVERFOREST -> {
               // Forest is a woodland scene built independently from the polar landscape.
               drawRect(brush=Brush.verticalGradient(listOf(fg.bg0.copy(alpha=.18f),fg.success.copy(alpha=.055f),fg.shadow.copy(alpha=.42f))))
               drawCircle(fg.warning.copy(alpha=.13f),w*.22f,Offset(w*.72f+dx*.04f,h*.18f))

               // Distant trunks create depth behind the reading clearing.
               repeat(11){i->
                   val x=w*((i+.35f)/11f)+dx*.025f
                   val trunkW=2.2f+(i%3)*1.1f
                   drawLine(fg.shadow.copy(alpha=.22f),Offset(x,h*.82f),Offset(x+(i%2)*5f,h*.12f),trunkW,StrokeCap.Round)
                   drawCircle(fg.success.copy(alpha=.10f+(i%3)*.025f),34f+(i%3)*8f,Offset(x,h*(.10f+(i%2)*.05f)))
               }

               // Near trees frame the quote without covering it.
               fun broadTree(x:Float, side:Float, scale:Float){
                   val base=Offset(w*x,h*.91f)
                   val top=Offset(base.x+side*w*.055f,h*.17f)
                   drawLine(fg.shadow.copy(alpha=.68f),base,top,13f*scale,StrokeCap.Round)
                   drawLine(fg.shadow.copy(alpha=.54f),Offset(top.x,top.y+h*.13f),Offset(top.x+side*w*.09f,top.y-h*.04f),6f*scale,StrokeCap.Round)
                   listOf(Offset(top.x,top.y),Offset(top.x+side*32f*scale,top.y+18f),Offset(top.x-side*24f*scale,top.y+26f)).forEachIndexed{j,p->drawCircle((if(j==1)fg.accent else fg.success).copy(alpha=.30f),52f*scale-j*5f,p)}
               }
               broadTree(.04f,1f,1.15f); broadTree(.96f,-1f,1.22f)

               val floor=Path().apply{moveTo(0f,h*.78f);quadraticTo(w*.25f,h*.72f,w*.48f,h*.79f);quadraticTo(w*.72f,h*.86f,w,h*.76f);lineTo(w,h);lineTo(0f,h);close()}
               drawPath(floor,fg.success.copy(alpha=.18f))
               repeat(34){i->val x=w*((i*.173f)%1f);val y=h*(.79f+(i%5)*.032f);val lean=((i%3)-1)*4f;drawLine(fg.pass.copy(alpha=.20f+(i%4)*.025f),Offset(x,y+13f),Offset(x+lean,y-7f-(i%4)*3f),1.5f,StrokeCap.Round)}

               // Fireflies follow closed Lissajous paths, so the loop has no seam.
               val phase=snowFall*(Math.PI*2.0)
               repeat(18){i->
                   val bx=w*(.12f+((i*.217f)%1f)*.76f);val by=h*(.28f+((i*.137f)%1f)*.43f)
                   val x=bx+kotlin.math.sin(phase*(1+(i%2))+i*.83).toFloat()*w*(.018f+(i%3)*.005f)
                   val y=by+kotlin.math.cos(phase*(1+(i%3))+i*1.11).toFloat()*h*(.012f+(i%2)*.006f)
                   val glow=.35f+.35f*kotlin.math.sin(phase+i*.71).toFloat().let{kotlin.math.abs(it)}
                   drawCircle(fg.warning.copy(alpha=.08f*glow),7f+(i%3),Offset(x,y));drawCircle(fg.warning.copy(alpha=.58f*glow),1.7f+(i%2)*.5f,Offset(x,y))
               }
           }

           FocusGateThemeId.SAKURA_WASHI -> {
               drawWashiFibers(fg.textMuted, count = 76, alpha = .095f)
               val branch=Path().apply{moveTo(w*1.06f,h*.05f);cubicTo(w*.86f,h*.08f,w*.83f,h*.25f,w*.64f,h*.31f);cubicTo(w*.49f,h*.36f,w*.57f,h*.48f,w*.39f,h*.54f)}
               drawPath(branch,fg.text.copy(alpha=.21f),style=Stroke(w*.008f,cap=StrokeCap.Round))
               listOf(.88f to .13f,.78f to .22f,.66f to .30f,.52f to .43f).forEachIndexed{i,p->drawSakuraBlossom(Offset(w*p.first,h*p.second),w*(.020f+i%2*.006f),fg.security,fg.warning,i*23f,.56f)}
               repeat(12){i->
                   val progress=(snowFall+i*.089f)%1f
                   val x=w*(.06f+((i*.137f+progress*.25f)%.88f))+dx*.04f
                   val y=h*(-.03f+progress*1.06f)
                   drawSakuraPetal(Offset(x+sin(progress*Math.PI.toFloat()*2f+i)*w*.017f,y),w*(.008f+i%3*.002f),progress*180f+i*29f,fg.accent,.22f+i%4*.07f)
               }
               drawHankoSeal(Offset(w*.08f,h*.83f),w*.085f,fg.profile,.26f)
           }
       }
   }
}









@Composable
private fun LivingGateOrbV3(
   mode: String,
   score: Int,
   color: Color,
   narrativePresentation: NarrativePresentation
) {
   val fg = LocalFocusGatePalette.current
   val energy = (score.coerceIn(0, 100) / 100f).coerceIn(0.08f, 1f)
   val infinite = rememberInfiniteTransition(label = "living-gate-orb-energy-v5")

   val breath by infinite.animateFloat(
       initialValue = 0.94f,
       targetValue = 1.09f,
       animationSpec = infiniteRepeatable(
           animation = tween(
               durationMillis = (1700 - (energy * 650)).toInt().coerceAtLeast(760),
               easing = FastOutSlowInEasing
           ),
           repeatMode = RepeatMode.Reverse
       ),
       label = "gate-orb-breath-energy-v5"
   )

   val sweep by infinite.animateFloat(
       initialValue = 0f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(
               durationMillis = (2400 - (energy * 900)).toInt().coerceAtLeast(980),
               easing = LinearEasing
           ),
           repeatMode = RepeatMode.Restart
       ),
       label = "gate-orb-sweep-energy-v5"
   )

   var hit by remember { mutableStateOf(false) }

   LaunchedEffect(mode, score) {
       hit = true
       delay(260)
       hit = false
   }

   val dataHit by animateFloatAsState(
       targetValue = if (hit) 1.12f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessLow
       ),
       label = "gate-orb-data-hit-v5"
   )

   if (fg.id == FocusGateThemeId.SAKURA_WASHI) {
       SakuraWashiGateSealV1(mode, score, color, energy, sweep, dataHit, narrativePresentation)
       return
   }

   Box(
       modifier = Modifier.size(118.dp),
       contentAlignment = Alignment.Center
   ) {
       NarrativeIntegrityRing(narrativePresentation, Modifier.matchParentSize())
       Canvas(Modifier.matchParentSize()) {
           val c = center
           when (fg.id) {
               FocusGateThemeId.NIGHTCORE -> {
                   repeat(8) { i ->
                       val a = sweep * (Math.PI * 2.0) + i * .78
                       val orbit = 48f + (i % 3) * 3f
                       val p = Offset(c.x+kotlin.math.cos(a).toFloat()*orbit,c.y+kotlin.math.sin(a).toFloat()*orbit)
                       drawCircle(fg.gate.copy(alpha=.20f),4.4f,p)
                       drawCircle(Color.White.copy(alpha=.66f),1.35f,p)
                   }
               }
               FocusGateThemeId.NORD_DARK -> {
                   repeat(6) { i ->
                       // One sixth-turn is a complete cycle for this sixfold crystal.
                       val a = (i * 60f + sweep * 60f) * Math.PI.toFloat() / 180f
                       val edge=Offset(c.x+kotlin.math.cos(a)*55f,c.y+kotlin.math.sin(a)*55f)
                       drawLine(fg.info.copy(alpha=.34f),c,edge,1.8f,StrokeCap.Round)
                       drawCircle(Color.White.copy(alpha=.42f),2.1f,edge)
                   }
               }
               FocusGateThemeId.NORD_LIGHT -> {
                   repeat(10) { i ->
                       // One tenth-turn lands on the same tenfold frost pattern.
                       // Two slots preserve the alternating near/far radii at the seam.
                       val a = (i * 36f - sweep * 72f) * Math.PI.toFloat() / 180f
                       val radius = if(i % 2 == 0) 54f else 49f
                       val p=Offset(c.x+kotlin.math.cos(a)*radius,c.y+kotlin.math.sin(a)*radius)
                       drawCircle(fg.info.copy(alpha=.16f),5.8f,p)
                       drawCircle(Color.White.copy(alpha=.88f),1.7f,p)
                   }
               }
               FocusGateThemeId.EVERFOREST -> {
                   repeat(7) { i ->
                       val phase = sweep * (Math.PI * 2.0)
                       val a = phase + i * (Math.PI * 2.0 / 7.0)
                       val organicRadius = 49f + kotlin.math.sin(phase * 2.0 + i * 1.37).toFloat() * 4f
                       val p = Offset(c.x+kotlin.math.cos(a).toFloat()*organicRadius,c.y+kotlin.math.sin(a).toFloat()*organicRadius)
                       drawCircle(fg.success.copy(alpha=.25f),5.2f,p)
                       drawCircle(fg.warning.copy(alpha=.56f),1.9f,p)
                   }
               }
               FocusGateThemeId.SAKURA_WASHI -> Unit
           }
       }
       Box(
           modifier = Modifier
               .size(116.dp)
               .graphicsLayer {
                   scaleX = breath
                   scaleY = breath
                   alpha = 0.12f + energy * 0.44f
               }
               .clip(CircleShape)
               .background(color.copy(alpha = 0.06f + energy * 0.08f))
               .border(1.dp, color.copy(alpha = 0.14f + energy * 0.36f), CircleShape)
       )

       Box(
           modifier = Modifier
               .size(102.dp)
               .graphicsLayer {
                   rotationZ = sweep * 360f
                   alpha = 0.28f + energy * 0.72f
               }
               .clip(CircleShape)
               .background(
                   when (fg.id) {
                       FocusGateThemeId.NIGHTCORE -> Brush.sweepGradient(
                           colors = listOf(Color.Transparent, fg.info.copy(alpha=.18f), color.copy(alpha=.88f), Color.White.copy(alpha=.28f), Color.Transparent)
                       )
                       FocusGateThemeId.NORD_DARK -> Brush.sweepGradient(
                           colors = listOf(fg.info.copy(alpha=.10f), Color.Transparent, fg.security.copy(alpha=.55f), fg.pass.copy(alpha=.42f), Color.Transparent, fg.info.copy(alpha=.10f))
                       )
                       FocusGateThemeId.NORD_LIGHT -> Brush.radialGradient(
                           colors = listOf(Color.White.copy(alpha=.62f), fg.info.copy(alpha=.26f), Color.Transparent)
                       )
                       FocusGateThemeId.EVERFOREST -> Brush.radialGradient(
                           colors = listOf(
                               fg.success.copy(alpha = 0.24f + energy * 0.20f),
                               fg.accent.copy(alpha = 0.10f + energy * 0.12f),
                               Color.Transparent
                           )
                       )
                       FocusGateThemeId.SAKURA_WASHI -> Brush.linearGradient(listOf(fg.surfaceHigh, fg.surface, fg.bg2))
                   }
               )
       )

       Box(
           modifier = Modifier
               .size(92.dp)
               .graphicsLayer {
                   scaleX = dataHit
                   scaleY = dataHit
               }
               .clip(CircleShape)
               .background(if (fg.isLight) fg.surfaceHigh else fg.surfaceGlass.copy(alpha = 0.96f))
               .border(2.dp, color.copy(alpha = 0.22f + energy * 0.78f), CircleShape),
           contentAlignment = Alignment.Center
       ) {
           when (fg.id) {
               FocusGateThemeId.NIGHTCORE -> BlueNightOrbCoreV1(color, energy, sweep, Modifier.matchParentSize())
               FocusGateThemeId.NORD_DARK -> NordDarkOrbCoreV1(color, energy, sweep, Modifier.matchParentSize())
               FocusGateThemeId.NORD_LIGHT -> NordMistOrbCoreV1(color, energy, sweep, Modifier.matchParentSize())
               FocusGateThemeId.EVERFOREST -> ForestOrbCoreV1(color, energy, sweep, Modifier.matchParentSize())
               FocusGateThemeId.SAKURA_WASHI -> Unit
           }

           Column(horizontalAlignment = Alignment.CenterHorizontally) {
               AnimatedContent(
                   targetState = score.coerceIn(0, 100),
                   label = "score-morph-energy-v5"
               ) { value ->
                   Text(
                       text = "$value",
                       color = color.copy(alpha = 0.35f + energy * 0.65f),
                       style = MaterialTheme.typography.headlineMedium,
                       fontWeight = FontWeight.Black
                   )
               }

               Text(
                   text = when (mode) {
                       "open" -> "OPEN"
                       "pending" -> "WAIT"
                       "locked" -> "SEAL"
                       else -> "SYNC"
                   },
                   color = fg.textMuted.copy(alpha = 0.55f + energy * 0.45f),
                   style = MaterialTheme.typography.labelSmall,
                   fontWeight = FontWeight.Black,
                   letterSpacing = 1.0.sp
               )
           }
       }

       Box(
           modifier = Modifier
               .align(Alignment.TopEnd)
               .padding(top = 8.dp, end = 8.dp)
       ) {
           EnergyDotV5(
               tone = color,
               energy = energy
           )
       }
   }
}

@Composable
private fun SakuraWashiGateSealV1(
    mode: String,
    score: Int,
    tone: Color,
    energy: Float,
    drift: Float,
    impact: Float,
    narrativePresentation: NarrativePresentation
) {
    val fg=LocalFocusGatePalette.current
    val bloom=remember(narrativePresentation){SakuraBloomProfile.from(narrativePresentation.snapshot,narrativePresentation.mode)}
    Box(Modifier.size(126.dp),contentAlignment=Alignment.Center){
        Canvas(Modifier.matchParentSize().graphicsLayer{scaleX=impact;scaleY=impact}){
            val distortion=sin(drift*Math.PI.toFloat()*2f)*bloom.intensity*2.6f
            val c=Offset(center.x+distortion,center.y-distortion*.18f)
            val r=size.minDimension*.39f

            drawCircle(fg.shadow.copy(alpha=.11f),r*1.03f,Offset(c.x+5f,c.y+6f))
            drawCircle(
                Brush.radialGradient(
                    listOf(fg.surfaceHigh,fg.surface,fg.bg1.copy(alpha=.90f)),
                    center=c,
                    radius=r
                ),
                r,
                c
            )
            drawCircle(fg.profile.copy(alpha=.16f+bloom.intensity*.10f),r,c,style=Stroke(1.4f+bloom.stage*.12f))
            drawCircle(fg.textMuted.copy(alpha=.08f),r*.79f,c,style=Stroke(.8f))

            // Ceremonial ensō: recognisably a ring, deliberately open rather than a notebook page.
            drawArc(
                fg.text.copy(alpha=.18f+bloom.intensity*.11f),
                -74f,
                300f-bloom.stage*10f,
                false,
                Offset(c.x-r*.72f,c.y-r*.72f),
                Size(r*1.44f,r*1.44f),
                style=Stroke(7.2f+bloom.presenceVeins*1.8f,cap=StrokeCap.Round)
            )
            drawArc(
                (if(bloom.stage>=4)fg.danger else tone).copy(alpha=.62f+energy*.28f),
                -70f+drift*7f,
                (score.coerceIn(0,100)/100f)*(258f-bloom.stage*7f),
                false,
                Offset(c.x-r*.62f,c.y-r*.62f),
                Size(r*1.24f,r*1.24f),
                style=Stroke(2.5f+bloom.intensity*1.2f,cap=StrokeCap.Round)
            )

            repeat(3+(bloom.attentionBloom*6f).toInt()){i->
                val progress=(drift+i*.31f)%1f
                val angle=(progress*PI.toFloat()*2f)+i*.72f
                val petal=Offset(c.x+cos(angle)*r*(.83f+i%2*.10f),c.y+sin(angle)*r*(.83f+i%3*.06f))
                drawSakuraPetal(petal,4.0f+i%3,progress*170f+i*41f,if(bloom.stage>=4&&i%3==0)fg.danger else fg.security,.34f+bloom.attentionBloom*.34f)
            }
            drawHankoSeal(Offset(c.x+r*.43f,c.y+r*.42f),size.minDimension*.135f,fg.profile,(.80f-bloom.stage*.075f).coerceAtLeast(.34f))
            if(bloom.active){
                drawSakuraBloomInfection(bloom,fg,drift,.82f+energy*.18f,distortion)
            }
        }
        Column(horizontalAlignment=Alignment.CenterHorizontally){
            AnimatedContent(score.coerceIn(0,100),label="sakura-seal-score"){value->
                Text("$value",color=tone,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Black)
            }
            Text(when(mode){"open"->"OPEN";"pending"->"WAIT";"locked"->"SEAL";else->"SYNC"},color=fg.textMuted,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,letterSpacing=1.sp)
        }
    }
}

@Composable
private fun BlueNightOrbCoreV1(tone: Color, energy: Float, sweep: Float, modifier: Modifier = Modifier) {
    val fg = LocalFocusGatePalette.current
    Canvas(modifier) {
        val c=center; val r=size.minDimension*.33f
        drawArc(fg.info.copy(alpha=.40f), sweep*360f-52f, 250f, false, Offset(c.x-r,c.y-r), Size(r*2,r*2), style=Stroke(1.7f,cap=StrokeCap.Round))
        drawArc(tone.copy(alpha=.34f+energy*.22f), -sweep*360f+135f, 96f, false, Offset(c.x-r*.76f,c.y-r*.76f), Size(r*1.52f,r*1.52f), style=Stroke(2.1f,cap=StrokeCap.Round))
        repeat(5){i->val a=sweep*(Math.PI*2.0)+i*(Math.PI*2.0/5.0);val rr=18f+(i%2)*10f;val p=Offset(c.x+kotlin.math.cos(a).toFloat()*rr,c.y+kotlin.math.sin(a).toFloat()*rr);drawCircle(Color.White.copy(alpha=.24f+i*.07f),1.1f+(i%2),p)}
        val moon=Offset(c.x-22f,c.y-21f);drawCircle(fg.info.copy(alpha=.28f),6.4f,moon);drawCircle((if(fg.isLight)fg.surfaceHigh else fg.surfaceGlass).copy(alpha=.96f),5.4f,Offset(moon.x+3f,moon.y-2f))
    }
}

@Composable
private fun NordDarkOrbCoreV1(tone: Color, energy: Float, sweep: Float, modifier: Modifier = Modifier) {
    val fg = LocalFocusGatePalette.current
    Canvas(modifier) {
        val c=center; val r=size.minDimension*.32f
        repeat(6){i->val a=(i*60f+sweep*60f)*Math.PI.toFloat()/180f;val tip=Offset(c.x+kotlin.math.cos(a)*r,c.y+kotlin.math.sin(a)*r);drawLine(fg.info.copy(alpha=.36f+energy*.16f),c,tip,1.6f,StrokeCap.Round);val mid=Offset(c.x+kotlin.math.cos(a)*r*.62f,c.y+kotlin.math.sin(a)*r*.62f);val b1=a+.48f;val b2=a-.48f;drawLine(fg.security.copy(alpha=.34f),mid,Offset(mid.x+kotlin.math.cos(b1)*8f,mid.y+kotlin.math.sin(b1)*8f),1.25f,StrokeCap.Round);drawLine(fg.pass.copy(alpha=.34f),mid,Offset(mid.x+kotlin.math.cos(b2)*8f,mid.y+kotlin.math.sin(b2)*8f),1.25f,StrokeCap.Round)}
        drawCircle(tone.copy(alpha=.26f),5.2f,c);drawCircle(Color.White.copy(alpha=.70f),1.6f,c)
    }
}

@Composable
private fun NordMistOrbCoreV1(tone: Color, energy: Float, sweep: Float, modifier: Modifier = Modifier) {
    val fg = LocalFocusGatePalette.current
    Canvas(modifier) {
        val c=center;val r=size.minDimension*.32f
        repeat(3){i->drawArc((if(i==0)Color.White else fg.info).copy(alpha=.34f-i*.06f), sweep*360f+i*98f, 118f-i*16f, false, Offset(c.x-r-i*4f,c.y-r-i*4f),Size((r+i*4f)*2,(r+i*4f)*2),style=Stroke(2.2f-i*.35f,cap=StrokeCap.Round))}
        repeat(8){i->val a=i*(Math.PI*2.0/8.0)-sweep*(Math.PI*2.0);val rr=15f+(i%3)*7f;val p=Offset(c.x+kotlin.math.cos(a).toFloat()*rr,c.y+kotlin.math.sin(a).toFloat()*rr);drawCircle(Color.White.copy(alpha=.52f),1.5f+(i%2),p)}
        drawCircle(tone.copy(alpha=.12f+energy*.10f),r*.46f,c)
    }
}

/** A living growth-ring core for Everforest; deliberately unlike the scanline used by other themes. */
@Composable
private fun ForestOrbCoreV1(
    tone: Color,
    energy: Float,
    sweep: Float,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    Canvas(modifier = modifier) {
        val c = center
        val radius = size.minDimension * .31f
        repeat(3) { i ->
            val r = radius + i * 8f
            drawArc(
                color = fg.success.copy(alpha = .28f + energy * .18f - i * .04f),
                startAngle = sweep * 360f + i * 74f,
                sweepAngle = 238f - i * 28f,
                useCenter = false,
                topLeft = Offset(c.x - r, c.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = 1.6f, cap = StrokeCap.Round)
            )
        }
        val trunk = Path().apply {
            moveTo(c.x, c.y + 22f); lineTo(c.x, c.y - 18f)
            moveTo(c.x, c.y - 4f); lineTo(c.x - 17f, c.y - 18f)
            moveTo(c.x, c.y + 4f); lineTo(c.x + 18f, c.y - 10f)
        }
        drawPath(trunk, tone.copy(alpha = .52f + energy * .22f), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
        listOf(Offset(c.x - 20f, c.y - 21f), Offset(c.x + 20f, c.y - 13f), Offset(c.x, c.y - 28f)).forEachIndexed { i, p ->
            val pulse = .72f + .28f * kotlin.math.sin((sweep * Math.PI * 2 + i).toFloat()).coerceIn(0f, 1f)
            drawCircle(fg.accent.copy(alpha = .46f * pulse), 4.2f, p)
            drawCircle(fg.warning.copy(alpha = .74f * pulse), 1.35f, p)
        }
    }
}


@Composable
private fun CommandStatsBento(
   remoteState: RemoteFocusState,
   modeColor: Color,
   openProfile: () -> Unit
) {
   val fg = LocalFocusGatePalette.current

   val pulseValue = when {
       !remoteState.ok -> "Sin enlace"
       remoteState.mode == "locked" -> "Sello estable"
       remoteState.mode == "pending" -> "Ventana armada"
       remoteState.mode == "open" -> "Compuerta abierta"
       else -> "Esperando señal"
   }

   val pulseDetail = when {
       !remoteState.ok -> "Revisando servidor local"
       remoteState.mode == "pending" -> humanOpening(remoteState.opensInSeconds)
       remoteState.mode == "open" -> "Ventana activa · ${humanRemaining(remoteState.remainingSeconds)}"
       remoteState.mode == "locked" -> "Sin ventanas abiertas"
       remoteState.categories.isNotEmpty() -> "${remoteState.categories.size} ventanas activas"
       else -> "Estado sincronizado"
   }

   val focusRank = when {
       remoteState.score >= 90 -> "Strong Focus Day"
       remoteState.score >= 70 -> "Stable Focus Day"
       remoteState.score >= 45 -> "Fragile Focus Day"
       else -> "Recovery Mode"
   }

   val focusDetail = "${remoteState.score.coerceIn(0, 100)}/100 · ${remoteState.mode.uppercase()}"

   Row(
       modifier = Modifier.fillMaxWidth(),
       horizontalArrangement = Arrangement.spacedBy(12.dp)
   ) {
       GateInfoTileV51(
           label = "PULSE",
           value = pulseValue,
           detail = pulseDetail,
           tone = if (remoteState.ok) modeColor else fg.warning,
           icon = if (remoteState.ok) "gate" else "security",
           modifier = Modifier.weight(1f)
       )

       GateInfoTileV51(
           label = "FOCUS TODAY",
           value = focusRank,
           detail = focusDetail,
           tone = when {
               remoteState.score >= 90 -> fg.pass
               remoteState.score >= 70 -> modeColor
               remoteState.score >= 45 -> fg.warning
               else -> fg.danger
           },
           icon = "security",
           modifier = Modifier.weight(1f)
       )
   }
}



@Composable
private fun GateInfoTileV51(
   label: String,
   value: String,
   detail: String,
   tone: Color,
   icon: String,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current
   val infinite = rememberInfiniteTransition(label = "gate-info-tile-$label-v51")

   val glow by infinite.animateFloat(
       initialValue = 0.12f,
       targetValue = 0.34f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "gate-info-tile-glow-$label-v51"
   )

   Card(
       colors = CardDefaults.cardColors(
           containerColor = if (fg.isLight) {
               fg.surfaceHigh.copy(alpha = 0.88f)
           } else {
               fg.surfaceGlass.copy(alpha = 0.88f)
           }
       ),
       shape = RoundedCornerShape(24.dp),
       modifier = modifier.border(
           width = 1.dp,
           brush = Brush.linearGradient(
               listOf(
                   tone.copy(alpha = 0.22f + glow),
                   fg.border,
                   fg.borderStrong.copy(alpha = 0.44f)
               )
           ),
           shape = RoundedCornerShape(24.dp)
       )
   ) {
       Column(
           modifier = Modifier.padding(15.dp)
       ) {
           Row(
               verticalAlignment = Alignment.CenterVertically
           ) {
               Box(
                   modifier = Modifier
                       .size(28.dp)
                       .clip(RoundedCornerShape(11.dp))
                       .background(tone.copy(alpha = if (fg.isLight) 0.12f else 0.16f))
                       .border(1.dp, tone.copy(alpha = 0.28f + glow), RoundedCornerShape(11.dp)),
                   contentAlignment = Alignment.Center
               ) {
                   MaterialGlyphV7(
                       name = icon,
                       tint = tone,
                       modifier = Modifier.size(17.dp)
                   )
               }

               Spacer(Modifier.width(8.dp))

               Text(
                   text = label,
                   color = tone,
                   style = MaterialTheme.typography.labelSmall,
                   fontWeight = FontWeight.Black,
                   letterSpacing = 1.0.sp,
                   maxLines = 1
               )
           }

           Spacer(Modifier.height(10.dp))

           Text(
               text = value,
               color = fg.text,
               style = MaterialTheme.typography.bodyMedium,
               fontWeight = FontWeight.Black,
               maxLines = 1
           )

           Spacer(Modifier.height(5.dp))

           Text(
               text = detail,
               color = fg.textMuted,
               style = MaterialTheme.typography.labelSmall,
               fontWeight = FontWeight.Bold,
               maxLines = 1
           )
       }
   }
}




@Composable
private fun SecurityStripV3(
   accessibilityArmed: Boolean,
   notificationShieldArmed: Boolean,
   notificationPostingAllowed: Boolean,
   bankingRearmRequired: Boolean,
   openAppRules: () -> Unit,
   openNotificationShieldSettings: () -> Unit,
   requestNotificationPostingPermission: () -> Unit,
   openAccessibilitySettings: () -> Unit,
   openBankingMode: () -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
   val nuTone=if(fgTheme.isLight)Color(0xFF820AD1) else Color(0xFFC084FC)
   val core=remember{Animatable(0f)}
   val reveal=remember{Animatable(0f)}
   LaunchedEffect(Unit){
       reveal.animateTo(1f,tween(760,easing=FastOutSlowInEasing));delay(1400)
       while(true){core.animateTo(1f,tween(1200,easing=FastOutSlowInEasing));core.animateTo(0f,tween(1500,easing=FastOutSlowInEasing));delay(3600)}
   }
   Column(Modifier.fillMaxWidth().graphicsLayer{alpha=reveal.value;translationY=(1f-reveal.value)*18f}) {
       Box(Modifier.fillMaxWidth().height(154.dp).clip(RoundedCornerShape(34.dp))
           .background(Brush.radialGradient(listOf(fgTheme.gate.copy(alpha=.15f),fgTheme.surfaceGlass,fgTheme.surface)))
           .border(1.dp,Brush.linearGradient(listOf(fgTheme.gate.copy(alpha=.38f),fgTheme.security.copy(alpha=.22f),fgTheme.border)),RoundedCornerShape(34.dp))) {
           Canvas(Modifier.matchParentSize()){
               val c=center;val r=size.minDimension*.27f
               repeat(3){i->drawCircle((if(i==1)fgTheme.security else fgTheme.gate).copy(alpha=.09f+.08f*core.value),r*(1f+i*.34f+core.value*.08f),c,style=Stroke(1.4f+i*.5f))}
               repeat(4){i->val a=Math.toRadians((45.0+i*90)+core.value*9);val p=Offset(c.x+cos(a).toFloat()*r*1.35f,c.y+sin(a).toFloat()*r*1.35f);drawCircle(fgTheme.gate.copy(alpha=.48f),4f+core.value*2f,p)}
           }
           Column(Modifier.align(Alignment.Center).padding(horizontal=24.dp),horizontalAlignment=Alignment.CenterHorizontally){
               Box(Modifier.size(55.dp),contentAlignment=Alignment.Center){
                   SecurityInstrumentIconV33("rules",fgTheme.gate,core.value,0f,0f,Modifier.size(54.dp))
               }
               Spacer(Modifier.height(4.dp))
               Text("Security Matrix",color=fgTheme.text,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Black)
               Text("Núcleo local de defensa",color=fgTheme.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold)
           }
           val defensesArmed=accessibilityArmed&&notificationShieldArmed&&notificationPostingAllowed
           val stateTone=if(defensesArmed)fgTheme.pass else fgTheme.warning
           Row(Modifier.align(Alignment.TopEnd).padding(15.dp).clip(CircleShape).background(stateTone.copy(alpha=.12f)).padding(horizontal=10.dp,vertical=6.dp),verticalAlignment=Alignment.CenterVertically){
               Box(Modifier.size(7.dp).clip(CircleShape).background(stateTone));Spacer(Modifier.width(6.dp));Text(if(defensesArmed)"ARMADO" else "REVISAR",color=stateTone,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black)
           }
       }

       Spacer(Modifier.height(11.dp))
       Text("MÓDULOS DE DEFENSA",color=fgTheme.textSubtle,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,letterSpacing=1.2.sp)
       Spacer(Modifier.height(10.dp))

           SecurityCellV5(icon="rules",title="Reglas",detail="Perímetro de aplicaciones",tone=fgTheme.gate,modifier=Modifier.fillMaxWidth(),onClick=openAppRules)

           Spacer(Modifier.height(12.dp))

           if(accessibilityArmed && NuModeAccess.ENABLED){
               SecurityCellV5(icon="banking",title="Modo Nu",detail="3 aperturas al día · 10 min para rearmar",tone=nuTone,modifier=Modifier.fillMaxWidth(),onClick=openBankingMode)
               Spacer(Modifier.height(12.dp))
           }

           if(!notificationPostingAllowed){SecurityCellV5(icon="notifications",title="Permitir alertas de rearme",detail="Necesarias para los recordatorios de seguridad",tone=fgTheme.warning,modifier=Modifier.fillMaxWidth(),onClick=requestNotificationPostingPermission);Spacer(Modifier.height(12.dp))}
           if(!notificationShieldArmed){SecurityCellV5(icon="notifications",title="Escudo de interrupciones",detail="Concede acceso para vigilar notificaciones",tone=fgTheme.accent,modifier=Modifier.fillMaxWidth(),onClick=openNotificationShieldSettings);Spacer(Modifier.height(12.dp))}
           if(!accessibilityArmed){SecurityCellV5(icon="accessibility",title=if(bankingRearmRequired)"Rearmar Gate" else "Activar Accessibility",detail=if(bankingRearmRequired)"Cierra el modo bancario y recupera la defensa" else "Conecta la defensa local de Android",tone=if(bankingRearmRequired)fgTheme.warning else fgTheme.security,modifier=Modifier.fillMaxWidth(),onClick=openAccessibilitySettings)}

   }
}






@Composable
private fun SemanticTopIconV10(
   tab: String,
   tone: Color,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current
   val infinite = rememberInfiniteTransition(label = "semantic-top-icon-v10")

   val scan by infinite.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1700, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "semantic-scan-v10"
   )

   val keyTurn by infinite.animateFloat(
       initialValue = -5f,
       targetValue = 5f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1450, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "semantic-key-turn-v10"
   )

   val patrol by infinite.animateFloat(
       initialValue = 0f,
       targetValue = 360f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 3200, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "semantic-shield-patrol-v10"
   )

   Box(
       modifier = modifier
           .size(46.dp)
           .clip(CircleShape)
           .background(if (fg.isLight) fg.surfaceHigh else fg.surfaceGlass)
           .border(1.dp, tone.copy(alpha = 0.52f), CircleShape),
       contentAlignment = Alignment.Center
   ) {
       when (tab) {
           "gate" -> {
               MaterialGlyphV7(
                   name = "gate",
                   tint = tone,
                   modifier = Modifier.size(23.dp)
               )

               Box(
                   modifier = Modifier
                       .fillMaxWidth(0.64f)
                       .height(3.dp)
                       .graphicsLayer {
                           translationY = scan * 18f
                           alpha = 0.75f
                       }
                       .clip(RoundedCornerShape(999.dp))
                       .background(
                           Brush.linearGradient(
                               listOf(
                                   Color.Transparent,
                                   tone.copy(alpha = 0.88f),
                                   Color.White.copy(alpha = 0.26f),
                                   Color.Transparent
                               )
                           )
                       )
               )
           }

           "pass" -> {
               MaterialGlyphV7(
                   name = "pass",
                   tint = tone,
                   modifier = Modifier
                       .size(24.dp)
                       .graphicsLayer {
                           rotationZ = keyTurn
                           translationX = keyTurn * 0.28f
                       }
               )
           }

           "security" -> {
               Box(
                   modifier = Modifier
                       .size(34.dp)
                       .graphicsLayer {
                           rotationZ = patrol
                           alpha = 0.68f
                       }
                       .clip(CircleShape)
                       .background(
                           Brush.sweepGradient(
                               listOf(
                                   Color.Transparent,
                                   tone.copy(alpha = 0.10f),
                                   tone.copy(alpha = 0.72f),
                                   Color.White.copy(alpha = 0.18f),
                                   Color.Transparent
                               )
                           )
                       )
               )

               MaterialGlyphV7(
                   name = "security",
                   tint = tone,
                   modifier = Modifier.size(23.dp)
               )
           }

           else -> {
               MaterialGlyphV7(
                   name = "profile",
                   tint = tone,
                   modifier = Modifier.size(23.dp)
               )

               EnergyDotV5(
                   tone = tone,
                   energy = 0.72f,
                   modifier = Modifier
                       .align(Alignment.TopEnd)
                       .padding(top = 8.dp, end = 8.dp)
               )
           }
       }
   }
}

@Composable
private fun LiquidTabIndicatorV10(
   tone: Color,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current
   val infinite = rememberInfiniteTransition(label = "liquid-tab-indicator-themed")

   val shine by infinite.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2200, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "liquid-tab-shine-themed"
   )

   Box(
       modifier = modifier
           .clip(RoundedCornerShape(26.dp))
           .background(tone.copy(alpha = if (fg.isLight) 0.15f else 0.18f))
           .border(
               1.dp,
               tone.copy(alpha = if (fg.isLight) 0.46f else 0.58f),
               RoundedCornerShape(26.dp)
           )
   ) {
       Box(
           modifier = Modifier
               .fillMaxHeight()
               .fillMaxWidth(0.48f)
               .graphicsLayer {
                   translationX = shine * 90f
                   alpha = if (fg.isLight) 0.18f else 0.28f
               }
               .background(
                   Brush.linearGradient(
                       listOf(
                           Color.Transparent,
                           fg.surfaceHigh.copy(alpha = if (fg.isLight) 0.42f else 0.30f),
                           tone.copy(alpha = if (fg.isLight) 0.20f else 0.26f),
                           Color.Transparent
                       )
                   )
               )
       )
   }
}



@Composable
private fun GlassActionButtonV10(
   icon: String,
   text: String,
   tone: Color,
   modifier: Modifier = Modifier,
   enabled: Boolean = true,
   compact: Boolean = false,
   danger: Boolean = false,
   onClick: () -> Unit
) {
   val fgTheme = LocalFocusGatePalette.current
   val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val tap=remember{Animatable(0f)}

   val infinite = rememberInfiniteTransition(label = "glass-action-$text-v10-glow")
   val glow by infinite.animateFloat(
       initialValue = 0.22f,
       targetValue = 0.84f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "glass-action-border-$text-v10-glow"
   )

   val scale by animateFloatAsState(
       targetValue = if (held) 0.93f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMedium
       ),
       label = "glass-action-scale-$text-v10-glow"
   )

   val shape = RoundedCornerShape(if (compact) 18.dp else 22.dp)
   val actualTone = if (danger) fgTheme.danger else tone
   val borderAlpha = if (enabled) glow else 0.18f

   Box(
       modifier = modifier
           .height(if (compact) 48.dp else 58.dp)
           .graphicsLayer {
               scaleX = scale
               scaleY = scale
               alpha = if (enabled) 1f else 0.44f
           }
           .clip(shape)
           .background(fgTheme.surfaceHigh)
           .border(
               width = 1.dp,
               brush = Brush.linearGradient(
                   listOf(
                       actualTone.copy(alpha = borderAlpha * 0.30f),
                       actualTone.copy(alpha = borderAlpha),
                       Color.White.copy(alpha = borderAlpha * 0.14f),
                       actualTone.copy(alpha = borderAlpha * 0.44f)
                   )
               ),
               shape = shape
           )
           .clickable(enabled=enabled,interactionSource=interaction,indication=null){scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(420,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(240))};scope.launch{delay(450);onClick()}}
   ) {
       Box(
           modifier = Modifier
               .matchParentSize()
               .background(
                   Brush.radialGradient(
                       listOf(
                           actualTone.copy(alpha = 0.12f * borderAlpha),
                           actualTone.copy(alpha = 0.04f * borderAlpha),
                           Color.Transparent
                       )
                   )
               )
       )

       Row(
           modifier = Modifier
               .fillMaxSize()
               .padding(horizontal = if (compact) 12.dp else 16.dp),
           verticalAlignment = Alignment.CenterVertically,
           horizontalArrangement = Arrangement.Center
       ) {
           Box(
               modifier = Modifier
                   .size(if (compact) 26.dp else 30.dp)
                   .clip(CircleShape)
                   .background(actualTone.copy(alpha = 0.14f))
                   .border(1.dp, actualTone.copy(alpha = 0.34f + borderAlpha * 0.22f), CircleShape),
               contentAlignment = Alignment.Center
           ) {
               if(icon=="close") Canvas(Modifier.size(if(compact)18.dp else 21.dp).graphicsLayer{scaleX=1f+tap.value*.18f;scaleY=1f+tap.value*.18f}){val sw=2.dp.toPx();val split=tap.value*size.width*.10f;drawLine(actualTone,Offset(size.width*.24f-split,size.height*.24f),Offset(size.width*.76f-split,size.height*.76f),sw,StrokeCap.Round);drawLine(actualTone,Offset(size.width*.76f+split,size.height*.24f),Offset(size.width*.24f+split,size.height*.76f),sw,StrokeCap.Round)} else MaterialGlyphV7(name=icon,tint=actualTone,modifier=Modifier.size(if(compact)16.dp else 18.dp).graphicsLayer{scaleX=1f+tap.value*.15f;scaleY=1f+tap.value*.15f})
           }

           Spacer(Modifier.width(if (compact) 7.dp else 10.dp))

           Text(
               text = text,
               color = fgTheme.text,
               style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
               fontWeight = FontWeight.Black,
               maxLines = 1
           )
       }
   }

}




@Composable
private fun MainControlTopBar(
   selectedTab: String,
   modeColor: Color,
   busy: Boolean,
   operationLabel: String
) {
   val fg = LocalFocusGatePalette.current

   val tone = when (selectedTab) {
       "gate" -> modeColor
       "pass" -> fg.pass
       "security" -> fg.security
       else -> fg.profile
   }

   val title = when (selectedTab) {
       "gate" -> "Gate Control"
       "pass" -> "Pass Keyring"
       "security" -> "Security Matrix"
       else -> "Operator"
   }

   val subtitle = when (selectedTab) {
       "gate" -> if (busy) operationLabel else "Seal status · local gate"
       "pass" -> if (busy) operationLabel else "Green key · temporary access"
       "security" -> if (busy) operationLabel else "Local shields · armed modules"
       else -> if (busy) operationLabel else "Identity dock · profile access"
   }

   Row(
       modifier = Modifier
           .fillMaxWidth()
           .height(62.dp),
       verticalAlignment = Alignment.CenterVertically
   ) {
       SemanticTopIconV10(
           tab = selectedTab,
           tone = tone
       )

       Spacer(Modifier.width(12.dp))

       Column(modifier = Modifier.weight(1f)) {
           AnimatedContent(
               targetState = title,
               label = "topbar-title-themed"
           ) { value ->
               Text(
                   text = value,
                   color = fg.text,
                   style = MaterialTheme.typography.titleLarge,
                   fontWeight = FontWeight.Black,
                   maxLines = 1
               )
           }

           Spacer(Modifier.height(2.dp))

           AnimatedContent(
               targetState = subtitle,
               label = "topbar-subtitle-themed"
           ) { value ->
               Text(
                   text = value,
                   color = tone,
                   style = MaterialTheme.typography.labelMedium,
                   fontWeight = FontWeight.Bold,
                   letterSpacing = 1.05.sp,
                   maxLines = 1
               )
           }
       }

       Row(
           verticalAlignment = Alignment.CenterVertically,
           horizontalArrangement = Arrangement.spacedBy(8.dp)
       ) {
           MiniStatusPillV4(
               text = when (selectedTab) {
                   "gate" -> "LIVE"
                   "pass" -> "KEY"
                   "security" -> "ARMED"
                   else -> "ID"
               },
               tone = tone
           )

           ThemeQuickSwitcherV40(tone = tone)
       }
   }
}
