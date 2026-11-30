package com.cherry.focusgate.presentation.main

import com.cherry.focusgate.*
import com.cherry.focusgate.R
import com.cherry.focusgate.core.formatting.humanOpening
import com.cherry.focusgate.core.formatting.humanRemaining
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.presentation.theme.drawHankoSeal
import com.cherry.focusgate.presentation.theme.drawSakuraBlossom
import com.cherry.focusgate.presentation.theme.drawSakuraPetal
import com.cherry.focusgate.presentation.theme.drawWashiFibers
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

@Composable
internal fun AutoSyncFooterChipV37(
   tone: Color,
   modifier: Modifier = Modifier
) {
   val fgTheme = LocalFocusGatePalette.current
   Row(
       modifier = modifier
           .clip(RoundedCornerShape(999.dp))
           .background(fgTheme.surfaceGlass)
           .border(
               1.dp,
               tone.copy(alpha = 0.20f),
               RoundedCornerShape(999.dp)
           )
           .padding(horizontal = 8.dp, vertical = 4.dp),
       verticalAlignment = Alignment.CenterVertically,
       horizontalArrangement = Arrangement.spacedBy(5.dp)
   ) {
       Box(
           modifier = Modifier
               .size(5.dp)
               .clip(CircleShape)
               .background(tone.copy(alpha = 0.82f))
       )

       Text(
           text = "SYNC",
           color = fgTheme.textMuted,
           style = MaterialTheme.typography.labelSmall,
           fontWeight = FontWeight.Black,
           letterSpacing = 0.35.sp,
           maxLines = 1
       )
   }
}

@Composable
internal fun ThemeQuickSwitcherV40(
   tone: Color,
   modifier: Modifier = Modifier
) {
   val fg = LocalFocusGatePalette.current
   val controller = LocalFocusGateThemeController.current ?: return

   var open by remember { mutableStateOf(false) }
   var pressed by remember { mutableStateOf(false) }
   var queuedOpen by remember { mutableStateOf(false) }

   val popScale by animateFloatAsState(
       targetValue = if (pressed) 1.18f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMediumLow
       ),
       label = "theme-switcher-pop-scale-v45"
   )

   val popRotation by animateFloatAsState(
       targetValue = if (pressed) -7f else 0f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMedium
       ),
       label = "theme-switcher-pop-rotation-v45"
   )

   val infinite = rememberInfiniteTransition(label = "theme-switcher-idle-v45")
   val idleGlow by infinite.animateFloat(
       initialValue = 0.18f,
       targetValue = 0.52f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "theme-switcher-glow-v45"
   )

   Box(modifier = modifier.size(58.dp), contentAlignment = Alignment.Center) {
     Box(
       modifier = Modifier
           .size(46.dp)
           .graphicsLayer {
               scaleX = popScale
               scaleY = popScale
               rotationZ = popRotation
           }
           .clip(RoundedCornerShape(999.dp))
           .background(
               if (fg.isLight) {
                   fg.surfaceHigh.copy(alpha = 0.94f)
               } else {
                   fg.surfaceGlass.copy(alpha = 0.90f)
               }
           )
           .border(
               1.dp,
               fg.accent.copy(alpha = idleGlow),
               RoundedCornerShape(999.dp)
           )
           .clickable {
               pressed = true
               queuedOpen = true
           },
       contentAlignment = Alignment.Center
     ) {
       ThemeGlyphV43(
           themeId = fg.id,
           tone = fg.accent,
           selected = true,
           modifier = Modifier.size(27.dp)
       )
     }
   }

   LaunchedEffect(queuedOpen) {
       if (queuedOpen) {
           delay(390)
           open = true
           delay(80)
           pressed = false
           queuedOpen = false
       }
   }

   if (open) {
       ThemeQuickSwitcherDialogV40(
           controller = controller,
           onDismiss = { open = false }
       )
   }
}







@Composable
private fun ThemeQuickSwitcherDialogV40(
   controller: FocusGateThemeController,
   onDismiss: () -> Unit
) {
   val fg = LocalFocusGatePalette.current
   val current = controller.current.value
   val recents = controller.recentThemes()
       .filterNot { it == current }
       .take(3)

   val orderedThemes = (
       listOf(current) +
           recents +
           FocusGateThemeId.entries.filterNot { it == current || it in recents }
       ).distinct()

   var shown by remember { mutableStateOf(false) }
   val scrimInteraction = remember { MutableInteractionSource() }
   val panelInteraction = remember { MutableInteractionSource() }

   LaunchedEffect(Unit) {
       shown = true
   }

   val enterAlpha by animateFloatAsState(
       targetValue = if (shown) 1f else 0f,
       animationSpec = tween(260, easing = FastOutSlowInEasing),
       label = "theme-dialog-alpha-v45"
   )

   val enterScale by animateFloatAsState(
       targetValue = if (shown) 1f else 0.93f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessLow
       ),
       label = "theme-dialog-scale-v45"
   )

   Dialog(
       onDismissRequest = onDismiss,
       properties = DialogProperties(usePlatformDefaultWidth = false)
   ) {
       Box(
           modifier = Modifier
               .fillMaxSize()
               .background(
                   fg.shadow.copy(
                       alpha = (if (fg.isLight) 0.24f else 0.56f) * enterAlpha
                   )
               )
               .clickable(
                   interactionSource = scrimInteraction,
                   indication = null
               ) { onDismiss() }
               .padding(horizontal = 22.dp),
           contentAlignment = Alignment.Center
       ) {
           Card(
               colors = CardDefaults.cardColors(containerColor = fg.surface),
               shape = RoundedCornerShape(34.dp),
               modifier = Modifier
                   .fillMaxWidth()
                   .graphicsLayer {
                       alpha = enterAlpha
                       scaleX = enterScale
                       scaleY = enterScale
                   }
                   .border(
                       1.dp,
                       Brush.linearGradient(
                           listOf(
                               fg.borderStrong,
                               fg.accent.copy(alpha = 0.42f),
                               fg.border
                           )
                       ),
                       RoundedCornerShape(34.dp)
                   )
                   .clickable(
                       interactionSource = panelInteraction,
                       indication = null
                   ) { }
           ) {
               Column(
                   modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp)
               ) {
                   Row(
                       modifier = Modifier.fillMaxWidth(),
                       verticalAlignment = Alignment.CenterVertically,
                       horizontalArrangement = Arrangement.SpaceBetween
                   ) {
                       Column(modifier = Modifier.weight(1f)) {
                           Text(
                               text = "Theme Switcher",
                               color = fg.text,
                               style = MaterialTheme.typography.titleLarge,
                               fontWeight = FontWeight.Black
                           )

                           Spacer(Modifier.height(4.dp))

                           Text(
                               text = "Cada tarjeta es una preview viva",
                               color = fg.textMuted,
                               style = MaterialTheme.typography.bodySmall,
                               fontWeight = FontWeight.Bold
                           )
                       }

                       Box(
                           modifier = Modifier
                               .size(48.dp)
                               .clip(RoundedCornerShape(17.dp))
                               .background(fg.accent.copy(alpha = if (fg.isLight) 0.11f else 0.16f))
                               .border(1.dp, fg.accent.copy(alpha = 0.38f), RoundedCornerShape(17.dp))
                               .clickable { onDismiss() },
                           contentAlignment = Alignment.Center
                       ) {
                           ThemeGlyphV43(
                               themeId = current,
                               tone = fg.accent,
                               selected = true,
                               modifier = Modifier.size(30.dp)
                           )
                       }
                   }

                   Spacer(Modifier.height(18.dp))

                   orderedThemes.chunked(2).forEachIndexed { rowIndex, row ->
                       Row(
                           modifier = Modifier.fillMaxWidth(),
                           horizontalArrangement = Arrangement.spacedBy(10.dp)
                       ) {
                           row.forEachIndexed { columnIndex, theme ->
                               ThemeOptionCardV40(
                                   themeId = theme,
                                   selected = theme == current,
                                   entryIndex = rowIndex * 2 + columnIndex,
                                   onClick = {
                                       controller.setTheme(theme)
                                       onDismiss()
                                   },
                                   modifier = Modifier.weight(1f)
                               )
                           }

                           if (row.size == 1) {
                               Spacer(Modifier.weight(1f))
                           }
                       }

                       Spacer(Modifier.height(10.dp))
                   }

                   Spacer(Modifier.height(2.dp))

                   Text(
                       text = "Tap fuera para cerrar. Tap en el emblema actual para volver sin cambiar.",
                       color = fg.textSubtle,
                       style = MaterialTheme.typography.labelSmall,
                       fontWeight = FontWeight.Bold,
                       lineHeight = 15.sp
                   )
               }
           }
           SakuraWashiInfectionLayer(Modifier.matchParentSize())
       }
   }
}





@Composable
private fun ThemeOptionCardV40(
   themeId: FocusGateThemeId,
   selected: Boolean,
   onClick: () -> Unit,
   modifier: Modifier = Modifier,
   entryIndex: Int = 0
) {
   val p = focusGatePalette(themeId)

   val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val selection=remember{Animatable(0f)}
   var shown by remember(themeId) { mutableStateOf(false) }

   val infinite = rememberInfiniteTransition(label = "theme-card-world-${themeId.name}-v46")

   val worldPulse by infinite.animateFloat(
       initialValue = 0.12f,
       targetValue = 0.34f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "theme-card-world-pulse-${themeId.name}-v46"
   )

   val snowFall by infinite.animateFloat(
       initialValue = 0f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2800, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "theme-card-snowfall-${themeId.name}-v46"
   )

   val shootingStar by infinite.animateFloat(
       initialValue = -0.35f,
       targetValue = 1.25f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 3600, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "theme-card-shooting-star-${themeId.name}-v46"
   )

   LaunchedEffect(themeId) {
       shown = false
       delay(45L * entryIndex)
       shown = true
   }

   val pressScale by animateFloatAsState(
       targetValue = if (held) 1.045f else 1f,
       animationSpec = spring(
           dampingRatio = Spring.DampingRatioMediumBouncy,
           stiffness = Spring.StiffnessMediumLow
       ),
       label = "theme-card-pop-${themeId.name}-v46"
   )

   val enterAlpha by animateFloatAsState(
       targetValue = if (shown) 1f else 0f,
       animationSpec = tween(260, easing = FastOutSlowInEasing),
       label = "theme-card-alpha-${themeId.name}-v46"
   )

   val enterY by animateFloatAsState(
       targetValue = if (shown) 0f else 18f,
       animationSpec = tween(300, easing = FastOutSlowInEasing),
       label = "theme-card-y-${themeId.name}-v46"
   )

   Box(
       modifier = modifier
           .height(108.dp)
           .graphicsLayer {
               alpha = enterAlpha
               translationY = enterY
               scaleX = pressScale
               scaleY = pressScale
           }
           .clip(RoundedCornerShape(25.dp))
           .background(
               Brush.linearGradient(
                   listOf(
                       p.bg2,
                       p.bg1,
                       p.bg0
                   )
               )
           )
           .border(
               1.dp,
               if (selected) p.accent.copy(alpha = 0.88f) else p.accent.copy(alpha=.20f+selection.value*.68f),
               RoundedCornerShape(25.dp)
           )
           .clickable(interactionSource=interaction,indication=null){scope.launch{selection.snapTo(0f);selection.animateTo(1f,tween(430,easing=FastOutSlowInEasing));selection.animateTo(0f,tween(260))};scope.launch{delay(460);onClick()}}
           .padding(12.dp)
   ) {
       Canvas(modifier = Modifier.matchParentSize()) {
           val w = size.width
           val h = size.height
           val maxDim = if (w > h) w else h

           if (themeId != FocusGateThemeId.EVERFOREST && themeId != FocusGateThemeId.SAKURA_WASHI) {
               drawCircle(
                   color = p.accent.copy(alpha = worldPulse),
                   radius = maxDim * 0.46f,
                   center = Offset(w * 0.92f, h * 0.04f)
               )
           }

           when (themeId) {
               FocusGateThemeId.NIGHTCORE -> {
                   // Blue Night: star field + shooting star.
                   val stars = listOf(
                       Offset(w * 0.16f, h * 0.22f),
                       Offset(w * 0.31f, h * 0.15f),
                       Offset(w * 0.52f, h * 0.27f),
                       Offset(w * 0.74f, h * 0.18f),
                       Offset(w * 0.86f, h * 0.42f),
                       Offset(w * 0.22f, h * 0.52f),
                       Offset(w * 0.64f, h * 0.64f)
                   )

                   stars.forEachIndexed { i, star ->
                       drawCircle(
                           color = p.text.copy(alpha = 0.28f + (i % 3) * 0.16f),
                           radius = 1.7f + (i % 2) * 0.9f,
                           center = star
                       )
                   }

                   val sx = w * shootingStar
                   drawLine(
                       color = p.info.copy(alpha = 0.72f),
                       start = Offset(sx, h * 0.20f),
                       end = Offset(sx - w * 0.22f, h * 0.42f),
                       strokeWidth = 2.4f,
                       cap = StrokeCap.Round
                   )
                   drawCircle(
                       color = p.profile.copy(alpha = 0.90f),
                       radius = 2.5f,
                       center = Offset(sx, h * 0.20f)
                   )
               }

               FocusGateThemeId.NORD_DARK,
               FocusGateThemeId.NORD_LIGHT -> {
                   // Polar landscape: horizon + ice mountains + falling flakes.
                   val horizon = h * 0.70f
                   drawRoundRect(
                       color = p.surfaceHigh.copy(alpha = if (p.isLight) 0.42f else 0.28f),
                       topLeft = Offset(0f, horizon),
                       size = Size(w, h - horizon),
                       cornerRadius = CornerRadius(18f, 18f)
                   )

                   drawLine(
                       color = p.info.copy(alpha = 0.38f),
                       start = Offset(w * 0.08f, horizon),
                       end = Offset(w * 0.92f, horizon),
                       strokeWidth = 2f,
                       cap = StrokeCap.Round
                   )

                   drawLine(
                       color = p.textMuted.copy(alpha = 0.34f),
                       start = Offset(w * 0.10f, horizon),
                       end = Offset(w * 0.26f, h * 0.44f),
                       strokeWidth = 2.3f,
                       cap = StrokeCap.Round
                   )
                   drawLine(
                       color = p.textMuted.copy(alpha = 0.34f),
                       start = Offset(w * 0.26f, h * 0.44f),
                       end = Offset(w * 0.42f, horizon),
                       strokeWidth = 2.3f,
                       cap = StrokeCap.Round
                   )
                   drawLine(
                       color = p.textMuted.copy(alpha = 0.28f),
                       start = Offset(w * 0.45f, horizon),
                       end = Offset(w * 0.65f, h * 0.38f),
                       strokeWidth = 2.3f,
                       cap = StrokeCap.Round
                   )
                   drawLine(
                       color = p.textMuted.copy(alpha = 0.28f),
                       start = Offset(w * 0.65f, h * 0.38f),
                       end = Offset(w * 0.88f, horizon),
                       strokeWidth = 2.3f,
                       cap = StrokeCap.Round
                   )

                   fun snowflake(center: Offset, r: Float, c: Color, alpha: Float) {
                       for (a in listOf(0f, 60f, 120f)) {
                           val rad = a.toDouble() * Math.PI / 180.0
                           val dx = (cos(rad) * r).toFloat()
                           val dy = (sin(rad) * r).toFloat()
                           drawLine(
                               color = c.copy(alpha = alpha),
                               start = Offset(center.x - dx, center.y - dy),
                               end = Offset(center.x + dx, center.y + dy),
                               strokeWidth = 1.35f,
                               cap = StrokeCap.Round
                           )
                       }
                   }

                   listOf(0.12f, 0.34f, 0.55f, 0.77f, 0.91f).forEachIndexed { i, x ->
                       val y = ((snowFall + i * 0.19f) % 1f) * h
                       snowflake(
                           center = Offset(w * x, y),
                           r = 4.5f + (i % 3) * 1.4f,
                           c = if (i % 2 == 0) p.info else p.textMuted,
                           alpha = 0.20f + (i % 3) * 0.12f
                       )
                   }
               }

               FocusGateThemeId.EVERFOREST -> {
                   // A miniature forest preview with its own depth and motion.
                   drawRect(brush=Brush.verticalGradient(listOf(p.bg0.copy(alpha=.10f),p.accent.copy(alpha=.07f),p.shadow.copy(alpha=.30f))))
                   drawCircle(p.warning.copy(alpha=.10f+worldPulse*.16f),maxDim*.18f,Offset(w*.79f,h*.20f))
                   repeat(9){i->
                       val x=w*(.04f+i*.12f)
                       drawLine(p.shadow.copy(alpha=.36f),Offset(x,h*.88f),Offset(x+(i%2)*4f,h*(.18f+(i%3)*.04f)),3.2f+(i%3),StrokeCap.Round)
                       drawCircle((if(i%2==0)p.success else p.accent).copy(alpha=.22f),18f+(i%3)*5f,Offset(x,h*(.15f+(i%3)*.04f)))
                   }
                   val floor=Path().apply{moveTo(0f,h*.72f);quadraticTo(w*.28f,h*.63f,w*.52f,h*.75f);quadraticTo(w*.78f,h*.83f,w,h*.68f);lineTo(w,h);lineTo(0f,h);close()}
                   drawPath(floor,p.success.copy(alpha=.22f))
                   repeat(24){i->val x=w*((i*.173f)%1f);val y=h*(.74f+(i%4)*.07f);drawLine(p.pass.copy(alpha=.28f),Offset(x,y+7f),Offset(x+((i%3)-1)*3f,y-5f),1.3f,StrokeCap.Round)}
                   val phase=snowFall*(Math.PI*2.0)
                   repeat(11){i->
                       val bx=w*(.08f+((i*.239f)%1f)*.84f);val by=h*(.20f+((i*.173f)%1f)*.46f)
                       val x=bx+sin(phase*(1+i%2)+i*.77).toFloat()*w*(.018f+(i%3)*.006f)
                       val y=by+cos(phase*(1+i%3)+i*1.09).toFloat()*h*(.025f+(i%2)*.008f)
                       val pulse=.42f+.45f*kotlin.math.abs(sin(phase+i*.63).toFloat())
                       drawCircle(p.warning.copy(alpha=.10f*pulse),5.5f+(i%2)*2f,Offset(x,y));drawCircle(p.warning.copy(alpha=.72f*pulse),1.4f+(i%3)*.35f,Offset(x,y))
                   }
               }

               FocusGateThemeId.SAKURA_WASHI -> {
                   drawWashiFibers(p.textMuted, count = 28, alpha = .16f)
                   val branch = Path().apply {
                       moveTo(w * 1.04f, h * .10f)
                       cubicTo(w * .84f, h * .15f, w * .79f, h * .48f, w * .50f, h * .58f)
                   }
                   drawPath(branch, p.text.copy(alpha = .28f), style = Stroke(3.2f, cap = StrokeCap.Round))
                   listOf(.85f to .21f, .73f to .38f, .57f to .53f).forEachIndexed { i, point ->
                       drawSakuraBlossom(Offset(w * point.first, h * point.second), 8f + i, p.security, p.warning, i * 19f, .74f)
                   }
                   repeat(5) { i ->
                       val y = ((snowFall + i * .21f) % 1f) * h
                       drawSakuraPetal(Offset(w * (.14f + i * .13f), y), 4.4f + i % 2, snowFall * 170f + i * 33f, p.accent, .48f)
                   }
                   drawHankoSeal(Offset(w * .10f, h * .62f), h * .20f, p.profile, .48f)
               }
           }
       }

       Row(
           modifier = Modifier.fillMaxSize(),
           verticalAlignment = Alignment.CenterVertically,
           horizontalArrangement = Arrangement.spacedBy(12.dp)
       ) {
           Box(
               modifier = Modifier.graphicsLayer{scaleX=1f+selection.value*.14f;scaleY=1f+selection.value*.14f;rotationZ=selection.value*when(themeId){FocusGateThemeId.NIGHTCORE->8f;FocusGateThemeId.SAKURA_WASHI->2f;else->-5f}}
                   .size(50.dp)
                   .clip(RoundedCornerShape(17.dp))
                   .background(p.surfaceHigh.copy(alpha = if (p.isLight) 0.78f else 0.72f))
                   .border(
                       1.dp,
                       p.accent.copy(alpha = if (selected) 0.74f else 0.44f),
                       RoundedCornerShape(17.dp)
                   ),
               contentAlignment = Alignment.Center
           ) {
               ThemeGlyphV43(
                   themeId = themeId,
                   tone = p.accent,
                   selected = selected,
                   modifier = Modifier.size(32.dp)
               )
           }

           Column(
               modifier = Modifier.weight(1f),
               verticalArrangement = Arrangement.Center
           ) {
               Text(
                   text = themeId.label,
                   color = p.text,
                   style = MaterialTheme.typography.labelLarge,
                   fontWeight = FontWeight.Black,
                   maxLines = 1
               )

               Spacer(Modifier.height(6.dp))

               Row(
                   verticalAlignment = Alignment.CenterVertically,
                   horizontalArrangement = Arrangement.spacedBy(5.dp)
               ) {
                   listOf(p.gate, p.pass, p.security, p.profile).forEach { c ->
                       Box(
                           modifier = Modifier
                               .size(9.dp)
                               .clip(CircleShape)
                               .background(c)
                       )
                   }
               }

               Spacer(Modifier.height(6.dp))

               Text(
                   text = if (selected) "ACTIVE" else when (themeId) {
                       FocusGateThemeId.SAKURA_WASHI -> "WASHI GARDEN"
                       FocusGateThemeId.NORD_LIGHT -> "POLAR LIGHT"
                       else -> "NIGHT WORLD"
                   },
                   color = p.textMuted,
                   style = MaterialTheme.typography.labelSmall,
                   fontWeight = FontWeight.Black,
                   letterSpacing = 0.60.sp,
                   maxLines = 1
               )
           }
       }
   }

}











@Composable
private fun ThemeGlyphV43(
   themeId: FocusGateThemeId,
   tone: Color,
   modifier: Modifier = Modifier,
   selected: Boolean = false
) {
   val p = focusGatePalette(themeId)
   val infinite = rememberInfiniteTransition(label = "theme-glyph-${themeId.name}-v46")

   val breath by infinite.animateFloat(
       initialValue = if (selected) 0.95f else 0.985f,
       targetValue = if (selected) 1.10f else 1.04f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "theme-glyph-breath-${themeId.name}-v46"
   )

   val orbit by infinite.animateFloat(
       initialValue = 0f,
       targetValue = 360f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 5200, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "theme-glyph-orbit-${themeId.name}-v46"
   )

   val shimmer by infinite.animateFloat(
       initialValue = -1f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2400, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "theme-glyph-shimmer-${themeId.name}-v46"
   )

   val blink by infinite.animateFloat(
       initialValue = 0.18f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 760, easing = FastOutSlowInEasing),
           repeatMode = RepeatMode.Reverse
       ),
       label = "theme-glyph-blink-${themeId.name}-v46"
   )

   val snowFall by infinite.animateFloat(
       initialValue = 0f,
       targetValue = 1f,
       animationSpec = infiniteRepeatable(
           animation = tween(durationMillis = 2400, easing = LinearEasing),
           repeatMode = RepeatMode.Restart
       ),
       label = "theme-glyph-snowfall-${themeId.name}-v46"
   )

   Canvas(
       modifier = modifier.graphicsLayer {
           scaleX = breath
           scaleY = breath
       }
   ) {
       val w = size.width
       val h = size.height
       val cx = w / 2f
       val cy = h / 2f
       val sw = w * 0.075f

       fun point(angleDeg: Float, radius: Float): Offset {
           val rad = angleDeg.toDouble() * Math.PI / 180.0
           return Offset(
               x = cx + (cos(rad) * radius).toFloat(),
               y = cy + (sin(rad) * radius).toFloat()
           )
       }

       fun axis(angleDeg: Float, radius: Float, color: Color, width: Float = sw) {
           drawLine(
               color = color,
               start = point(angleDeg + 180f, radius),
               end = point(angleDeg, radius),
               strokeWidth = width,
               cap = StrokeCap.Round
           )
       }

       fun smallSnowflake(center: Offset, radius: Float, color: Color, alpha: Float) {
           for (a in listOf(0f, 60f, 120f)) {
               val rad = a.toDouble() * Math.PI / 180.0
               val dx = (cos(rad) * radius).toFloat()
               val dy = (sin(rad) * radius).toFloat()
               drawLine(
                   color = color.copy(alpha = alpha),
                   start = Offset(center.x - dx, center.y - dy),
                   end = Offset(center.x + dx, center.y + dy),
                   strokeWidth = sw * 0.34f,
                   cap = StrokeCap.Round
               )
           }
       }

       when (themeId) {
           FocusGateThemeId.NIGHTCORE -> {
               // Blue Night: moon + stars + shooting star shimmer.
               drawCircle(
                   color = p.accent.copy(alpha = 0.18f + 0.07f * blink),
                   radius = w * 0.43f,
                   center = Offset(cx, cy)
               )
               drawCircle(
                   color = tone,
                   radius = w * 0.25f,
                   center = Offset(cx - w * 0.06f, cy)
               )
               drawCircle(
                   color = p.bg0,
                   radius = w * 0.22f,
                   center = Offset(cx + w * 0.07f, cy - h * 0.04f)
               )

               val sx = w * (0.05f + 0.72f * ((shimmer + 1f) / 2f))
               drawLine(
                   color = p.info.copy(alpha = 0.54f),
                   start = Offset(sx, h * 0.24f),
                   end = Offset(sx - w * 0.20f, h * 0.45f),
                   strokeWidth = sw * 0.48f,
                   cap = StrokeCap.Round
               )
               drawCircle(
                   color = p.profile.copy(alpha = blink),
                   radius = w * 0.034f,
                   center = Offset(w * 0.28f, h * 0.24f)
               )
               drawCircle(
                   color = p.text.copy(alpha = 0.52f),
                   radius = w * 0.020f,
                   center = Offset(w * 0.74f, h * 0.30f)
               )
           }

           FocusGateThemeId.NORD_DARK,
           FocusGateThemeId.NORD_LIGHT -> {
               // Snowflake emblem + falling mini flakes.
               drawCircle(
                   color = p.accent.copy(alpha = 0.13f + blink * 0.04f),
                   radius = w * 0.42f,
                   center = Offset(cx, cy)
               )

               axis(orbit, w * 0.31f, tone, sw)
               axis(orbit + 60f, w * 0.31f, p.info, sw * 0.72f)
               axis(orbit + 120f, w * 0.31f, p.pass, sw * 0.62f)

               drawCircle(
                   color = if (p.isLight) p.surfaceHigh else p.surface,
                   radius = w * 0.082f,
                   center = Offset(cx, cy)
               )
               drawCircle(
                   color = tone,
                   radius = w * 0.042f,
                   center = Offset(cx, cy)
               )

               listOf(0.22f, 0.50f, 0.78f).forEachIndexed { i, x ->
                   val y = ((snowFall + i * 0.31f) % 1f) * h
                   smallSnowflake(
                       center = Offset(w * x, y),
                       radius = w * (0.040f + i * 0.008f),
                       color = if (i % 2 == 0) p.info else p.textMuted,
                       alpha = 0.28f + i * 0.16f
                   )
               }
           }

           FocusGateThemeId.EVERFOREST -> {
               // Forest emblem: a growing tree and free-flying fireflies.
               val phase=orbit*Math.PI.toFloat()/180f
               val sway=sin(phase)*w*.018f
               val trunk=Path().apply{
                   moveTo(cx,cy+h*.30f);quadraticTo(cx-sway,cy+h*.03f,cx+sway,cy-h*.24f)
                   moveTo(cx-sway*.25f,cy-h*.02f);quadraticTo(cx-w*.10f,cy-h*.10f,cx-w*.17f,cy-h*.17f)
                   moveTo(cx+sway*.35f,cy-h*.06f);quadraticTo(cx+w*.10f,cy-h*.13f,cx+w*.18f,cy-h*.18f)
               }
               drawPath(trunk,p.security.copy(alpha=.90f),style=Stroke(sw*.72f,cap=StrokeCap.Round))
               drawCircle(p.success.copy(alpha=.40f+.12f*blink),w*.19f,Offset(cx,cy-h*.22f))
               drawCircle(p.accent.copy(alpha=.48f),w*.15f,Offset(cx-w*.13f,cy-h*.14f))
               drawCircle(p.pass.copy(alpha=.42f),w*.14f,Offset(cx+w*.14f,cy-h*.15f))
               repeat(5){i->
                   val x=cx+sin(phase*(1+i%2)+i*1.17f)*w*(.27f+(i%2)*.05f)
                   val y=cy+cos(phase*(1+i%3)+i*.91f)*h*(.25f+(i%2)*.05f)
                   val pulse=.40f+.60f*kotlin.math.abs(sin(phase+i*.71f))
                   drawCircle(p.warning.copy(alpha=.12f*pulse),w*.07f,Offset(x,y));drawCircle(p.warning.copy(alpha=.88f*pulse),w*.022f,Offset(x,y))
               }
               repeat(5){i->val x=w*(.22f+i*.14f);drawLine(p.success.copy(alpha=.38f),Offset(x,h*.84f),Offset(x+((i%3)-1)*w*.025f,h*(.67f-(i%2)*.04f)),sw*.30f,StrokeCap.Round)}
           }

           FocusGateThemeId.SAKURA_WASHI -> {
               drawWashiFibers(p.textMuted, count = 14, alpha = .20f)
               drawSakuraBlossom(Offset(cx, cy), w * .22f, p.security, p.warning, orbit * .03f, .92f)
               drawHankoSeal(Offset(w * .62f, h * .62f), w * .22f, p.profile, .78f)
               repeat(3) { i ->
                   val y = ((snowFall + i * .31f) % 1f) * h
                   drawSakuraPetal(Offset(w * (.16f + i * .30f), y), w * .045f, snowFall * 140f + i * 37f, p.accent, .58f)
               }
           }
           }
       }
   }

private fun FocusGateThemeId.isLightThemeV40(): Boolean {
   return when (this) {
       FocusGateThemeId.NORD_LIGHT,
       FocusGateThemeId.SAKURA_WASHI -> true
       else -> false
   }
}
