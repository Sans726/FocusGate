package com.cherry.focusgate.presentation.profile

import com.cherry.focusgate.*
import com.cherry.focusgate.core.model.RemoteFocusState
import com.cherry.focusgate.core.data.ProfileSnapshot
import com.cherry.focusgate.core.storage.AuthStore
import com.cherry.focusgate.presentation.theme.drawHankoSeal
import com.cherry.focusgate.presentation.theme.drawSakuraBlossom
import com.cherry.focusgate.presentation.theme.drawSakuraPetal
import com.cherry.focusgate.presentation.theme.drawWashiFibers
import com.cherry.focusgate.presentation.theme.drawSakuraWashiLandscape
import com.cherry.focusgate.presentation.theme.LocalNarrativeAmbientState
import com.cherry.focusgate.presentation.theme.SakuraBloomProfile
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.geometry.CornerRadius

@Composable
internal fun ProfileHeroThemeLandscapeV63(
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    val ambient = LocalNarrativeAmbientState.current
    val sakuraProfile = remember(ambient) {
        SakuraBloomProfile.from(ambient.snapshot, ambient.mode)
    }
    val infinite = rememberInfiniteTransition(label = "profile-hero-landscape-v65")

    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "profile-hero-landscape-drift-v65"
    )

    val fall by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "profile-hero-landscape-fall-v65"
    )

    val shooting by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "profile-hero-landscape-shooting-v65"
    )

    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        val dx = kotlin.math.sin(drift * Math.PI * 2.0).toFloat() * w * 0.035f
        val shootFade = kotlin.math.sin(shooting * Math.PI).toFloat().coerceIn(0f, 1f)

        fun mountain(points: List<Offset>, color: Color) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (pt in points.drop(1)) lineTo(pt.x, pt.y)
                close()
            }
            drawPath(path, color)
        }

        fun cloud(cx: Float, cy: Float, scale: Float, color: Color, alpha: Float) {
            drawCircle(color.copy(alpha = alpha), radius = 56f * scale, center = Offset(cx + dx, cy))
            drawCircle(color.copy(alpha = alpha * 0.82f), radius = 42f * scale, center = Offset(cx - 48f * scale + dx, cy + 10f * scale))
            drawCircle(color.copy(alpha = alpha * 0.74f), radius = 48f * scale, center = Offset(cx + 54f * scale + dx, cy + 12f * scale))
            drawOval(
                color = color.copy(alpha = alpha * 0.56f),
                topLeft = Offset(cx - 104f * scale + dx, cy + 24f * scale),
                size = Size(208f * scale, 54f * scale)
            )
        }

        fun star(x: Float, y: Float, r: Float, a: Float) {
            drawCircle(
                color = Color.White.copy(alpha = a),
                radius = r,
                center = Offset(w * x + dx * 0.20f, h * y)
            )
        }

        fun flake(x: Float, yBase: Float, r: Float, a: Float) {
            val y = (yBase + fall) % 1f
            val c = if (fg.id == FocusGateThemeId.NORD_LIGHT) fg.info else Color.White
            val cx = w * x + dx * 0.10f
            val cy = h * y

            drawLine(c.copy(alpha = a), Offset(cx - r, cy), Offset(cx + r, cy), strokeWidth = 1.2f, cap = StrokeCap.Round)
            drawLine(c.copy(alpha = a), Offset(cx, cy - r), Offset(cx, cy + r), strokeWidth = 1.2f, cap = StrokeCap.Round)
            drawLine(c.copy(alpha = a * 0.75f), Offset(cx - r * 0.70f, cy - r * 0.70f), Offset(cx + r * 0.70f, cy + r * 0.70f), strokeWidth = 0.9f, cap = StrokeCap.Round)
            drawLine(c.copy(alpha = a * 0.75f), Offset(cx + r * 0.70f, cy - r * 0.70f), Offset(cx - r * 0.70f, cy + r * 0.70f), strokeWidth = 0.9f, cap = StrokeCap.Round)
        }

        fun shootingStar(startX: Float, startY: Float, len: Float, tilt: Float, alpha: Float) {
            val head = Offset(w * startX + shooting * w * 0.22f, h * startY + shooting * h * 0.06f)
            val tail = Offset(head.x - w * len, head.y + h * tilt)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha * shootFade * 0.38f),
                        fg.info.copy(alpha = alpha * shootFade)
                    ),
                    start = tail,
                    end = head
                ),
                start = tail,
                end = head,
                strokeWidth = 2.2f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = fg.warning.copy(alpha = alpha * shootFade * 0.40f),
                radius = 2.2f,
                center = head
            )
        }

        when (fg.id) {
            FocusGateThemeId.NIGHTCORE -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            profileAccentV61(fg).copy(alpha = 0.088f),
                            fg.info.copy(alpha = 0.042f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.50f, h * 0.27f),
                        radius = w * 0.50f
                    ),
                    radius = w * 0.50f,
                    center = Offset(w * 0.50f, h * 0.27f)
                )

                listOf(
                    Triple(0.06f, 0.10f, 0.22f), Triple(0.14f, 0.20f, 0.16f),
                    Triple(0.22f, 0.08f, 0.18f), Triple(0.30f, 0.16f, 0.14f),
                    Triple(0.38f, 0.11f, 0.20f), Triple(0.46f, 0.06f, 0.22f),
                    Triple(0.54f, 0.13f, 0.18f), Triple(0.62f, 0.09f, 0.20f),
                    Triple(0.70f, 0.18f, 0.16f), Triple(0.78f, 0.10f, 0.20f),
                    Triple(0.86f, 0.15f, 0.18f), Triple(0.94f, 0.07f, 0.16f),
                    Triple(0.10f, 0.32f, 0.12f), Triple(0.25f, 0.28f, 0.14f),
                    Triple(0.74f, 0.30f, 0.12f), Triple(0.88f, 0.26f, 0.14f)
                ).forEachIndexed { i, t ->
                    star(t.first, t.second, 1.1f + (i % 3) * 0.7f, t.third)
                }

                shootingStar(0.18f, 0.14f, 0.12f, 0.05f, 0.25f)
                shootingStar(0.64f, 0.20f, 0.10f, 0.04f, 0.20f)

                cloud(w * 0.18f, h * 0.26f, 0.88f, profileAccentV61(fg), 0.045f)
                cloud(w * 0.82f, h * 0.34f, 1.02f, fg.info, 0.040f)
                cloud(w * 0.54f, h * 0.78f, 1.42f, fg.security, 0.030f)
                cloud(w * 0.20f, h * 0.74f, 1.00f, fg.info, 0.024f)
            }

            FocusGateThemeId.NORD_DARK -> {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            fg.info.copy(alpha = 0.095f),
                            fg.security.copy(alpha = 0.115f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(w * 0.02f + dx, h * 0.13f),
                    size = Size(w * 0.96f, h * 0.18f),
                    cornerRadius = CornerRadius(180f, 180f)
                )

                mountain(listOf(Offset(-w * 0.12f, h * 0.88f), Offset(w * 0.15f, h * 0.54f), Offset(w * 0.42f, h * 0.88f)), fg.info.copy(alpha = 0.060f))
                mountain(listOf(Offset(w * 0.22f, h * 0.90f), Offset(w * 0.52f, h * 0.48f), Offset(w * 0.80f, h * 0.90f)), fg.security.copy(alpha = 0.054f))
                mountain(listOf(Offset(w * 0.56f, h * 0.90f), Offset(w * 0.86f, h * 0.56f), Offset(w * 1.12f, h * 0.90f)), fg.info.copy(alpha = 0.044f))

                repeat(30) { i ->
                    flake(((i * 0.097f) % 1f), ((i * 0.077f + 0.04f) % 1f), 3.0f, 0.062f)
                }

                cloud(w * 0.14f, h * 0.28f, 0.98f, Color.White, 0.032f)
                cloud(w * 0.86f, h * 0.40f, 1.08f, fg.info, 0.030f)
                cloud(w * 0.54f, h * 0.78f, 1.56f, Color.White, 0.028f)
            }

            FocusGateThemeId.NORD_LIGHT -> {
                // Nord Mist v65: más visible, más artístico y full-card.
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.42f),
                            fg.info.copy(alpha = 0.115f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.70f + dx, h * 0.16f),
                        radius = w * 0.54f
                    ),
                    radius = w * 0.54f,
                    center = Offset(w * 0.70f + dx, h * 0.16f)
                )

                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(
                            fg.info.copy(alpha = 0.030f),
                            Color.White.copy(alpha = 0.30f),
                            fg.info.copy(alpha = 0.080f),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(-w * 0.05f + dx, h * 0.08f),
                    size = Size(w * 1.10f, h * 0.28f),
                    cornerRadius = CornerRadius(220f, 220f)
                )

                drawCircle(
                    color = fg.info.copy(alpha = 0.082f),
                    radius = w * 0.58f,
                    center = Offset(w * 0.32f + dx, h * 0.62f)
                )

                mountain(listOf(Offset(-w * 0.12f, h * 0.88f), Offset(w * 0.16f, h * 0.54f), Offset(w * 0.46f, h * 0.88f)), Color.White.copy(alpha = 0.32f))
                mountain(listOf(Offset(w * 0.18f, h * 0.90f), Offset(w * 0.50f, h * 0.46f), Offset(w * 0.82f, h * 0.90f)), fg.info.copy(alpha = 0.105f))
                mountain(listOf(Offset(w * 0.52f, h * 0.90f), Offset(w * 0.84f, h * 0.52f), Offset(w * 1.16f, h * 0.90f)), Color.White.copy(alpha = 0.26f))

                repeat(38) { i ->
                    flake(((i * 0.091f) % 1f), ((i * 0.081f + 0.03f) % 1f), 3.3f, 0.105f)
                }

                cloud(w * 0.14f, h * 0.28f, 1.22f, Color.White, 0.26f)
                cloud(w * 0.82f, h * 0.44f, 1.26f, Color.White, 0.20f)
                cloud(w * 0.48f, h * 0.78f, 1.72f, Color.White, 0.17f)
                cloud(w * 0.16f, h * 0.68f, 1.10f, fg.info, 0.055f)
            }

            FocusGateThemeId.EVERFOREST -> {
                // Forest: an actual woodland scene, independent from Nord geometry.
                drawRect(brush=Brush.verticalGradient(listOf(fg.bg0.copy(alpha=.12f),fg.success.copy(alpha=.060f),fg.shadow.copy(alpha=.34f))))
                drawCircle(fg.warning.copy(alpha=.12f),w*.20f,Offset(w*.73f+dx*.04f,h*.18f))

                // Distant woodland layers create depth across cards and full screens.
                repeat(12){i->
                    val tx=w*((i+.25f)/12f)+dx*.025f
                    val top=h*(.08f+(i%3)*.035f)
                    drawLine(fg.shadow.copy(alpha=.22f),Offset(tx,h*.88f),Offset(tx+((i%2)*2-1)*w*.012f,top),2.5f+(i%3)*1.1f,StrokeCap.Round)
                    drawCircle((if(i%2==0)fg.success else fg.accent).copy(alpha=.13f),w*(.075f+(i%3)*.012f),Offset(tx,top))
                }

                fun foregroundTree(x:Float, direction:Float, scale:Float){
                    val base=Offset(w*x,h*.94f)
                    val crown=Offset(base.x+direction*w*.045f,h*.18f)
                    drawLine(fg.shadow.copy(alpha=.62f),base,crown,w*.020f*scale,StrokeCap.Round)
                    drawLine(fg.shadow.copy(alpha=.48f),Offset(crown.x,crown.y+h*.14f),Offset(crown.x+direction*w*.085f,crown.y-h*.03f),w*.009f*scale,StrokeCap.Round)
                    drawCircle(fg.success.copy(alpha=.29f),w*.13f*scale,crown)
                    drawCircle(fg.accent.copy(alpha=.25f),w*.10f*scale,Offset(crown.x+direction*w*.07f,crown.y+h*.05f))
                    drawCircle(fg.pass.copy(alpha=.20f),w*.09f*scale,Offset(crown.x-direction*w*.06f,crown.y+h*.08f))
                }
                foregroundTree(.025f,1f,1.05f);foregroundTree(.975f,-1f,1.10f)

                val floor=Path().apply{moveTo(0f,h*.78f);quadraticTo(w*.25f,h*.70f,w*.50f,h*.79f);quadraticTo(w*.74f,h*.88f,w,h*.75f);lineTo(w,h);lineTo(0f,h);close()}
                drawPath(floor,fg.success.copy(alpha=.18f))
                repeat(32){i->val x=w*((i*.173f)%1f);val y=h*(.80f+(i%5)*.030f);drawLine(fg.pass.copy(alpha=.18f+(i%4)*.025f),Offset(x,y+10f),Offset(x+((i%3)-1)*3f,y-6f-(i%3)*2f),1.35f,StrokeCap.Round)}

                // Closed organic paths keep every firefly continuous and alive.
                val phase=fall*(Math.PI*2.0)
                repeat(20){i->
                    val bx=w*(.10f+((i*.217f)%1f)*.80f);val by=h*(.24f+((i*.139f)%1f)*.48f)
                    val x=bx+kotlin.math.sin(phase*(1+i%2)+i*.83).toFloat()*w*(.017f+(i%3)*.005f)
                    val y=by+kotlin.math.cos(phase*(1+i%3)+i*1.07).toFloat()*h*(.014f+(i%2)*.006f)
                    val glow=.34f+.48f*kotlin.math.abs(kotlin.math.sin(phase+i*.69).toFloat())
                    drawCircle(fg.warning.copy(alpha=.075f*glow),6f+(i%3),Offset(x,y));drawCircle(fg.warning.copy(alpha=.62f*glow),1.5f+(i%2)*.45f,Offset(x,y))
                }
            }
            FocusGateThemeId.SAKURA_WASHI -> {
                drawSakuraWashiLandscape(
                    palette = fg,
                    profile = sakuraProfile,
                    drift = drift,
                    fall = fall,
                    immersive = false
                )
            }
        }
    }
}





@Composable
internal fun IdentityHeroCard(
    initial: String,
    avatarPath: String?,
    displayName: String,
    preferredName: String,
    pronouns: String,
    role: String,
    identityPhrase: String,
    scrollMotion: Float = 0f,
    openAvatarPicker: () -> Unit
) {
    val fg = LocalFocusGatePalette.current

    val heroScale = 1f
    val heroLift = 0f
    val heroAlpha = 1f

    Card(
        colors = CardDefaults.cardColors(containerColor = profileSurfaceV61(fg, 0.66f)),
        shape = RoundedCornerShape(38.dp),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = heroScale
                scaleY = heroScale
                translationY = heroLift
                alpha = heroAlpha
            }
            .border(1.dp, fg.borderStrong.copy(alpha = 0.20f), RoundedCornerShape(36.dp))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ProfileHeroThemeLandscapeV63(
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AvatarCircle(
                    initial = initial,
                    avatarPath = avatarPath,
                    size = 156,
                    editable = true,
                    scrollMotion = scrollMotion,
                    onClick = openAvatarPicker
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = displayName,
                    color = fg.text,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = preferredName,
                    color = profileAccentV61(fg),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(
                        text = role.uppercase(),
                        color = if (fg.isLight) profileAccentV61(fg) else fg.warning,
                        bg = (if (fg.isLight) profileAccentV61(fg) else fg.warning).copy(alpha = 0.13f)
                    )
                    if (pronouns.isNotBlank() && pronouns != "Sin pronombres") {
                        Pill(
                            text = pronouns,
                            color = profileAccentV61(fg),
                            bg = profileAccentV61(fg).copy(alpha = 0.12f)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .padding(horizontal = 4.dp),
                    text = "“$identityPhrase”",
                    color = fg.text,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
            }
        }
    }
}





private fun profileThemeMoodV62(fg: FocusGatePalette): String {
    return when (fg.id) {
        FocusGateThemeId.NORD_LIGHT -> "polar"
        FocusGateThemeId.NORD_DARK -> "nord"
        FocusGateThemeId.NIGHTCORE -> "blue"
        FocusGateThemeId.EVERFOREST -> "forest"
        FocusGateThemeId.SAKURA_WASHI -> "washi"
    }
}

private fun profileAvatarEditToneV62(fg: FocusGatePalette): Color {
    return when (fg.id) {
        FocusGateThemeId.NORD_LIGHT -> Color(0xFF347F99)
        FocusGateThemeId.NORD_DARK -> fg.info
        FocusGateThemeId.NIGHTCORE -> fg.gate
        FocusGateThemeId.EVERFOREST -> fg.accent
        FocusGateThemeId.SAKURA_WASHI -> fg.profile
    }
}

@Composable
private fun ProfileAvatarEditDockV62(
    modifier: Modifier = Modifier,
    tone: Color,
    mood: String,
    isLight: Boolean,
    onClick: () -> Unit
) {
    val scope=rememberCoroutineScope();val haptic=LocalHapticFeedback.current
    val shutter=remember{Animatable(0f)};val flash=remember{Animatable(0f)};val wake=remember{Animatable(0f)}
    LaunchedEffect(Unit) { delay(1300);while(true){wake.animateTo(1f,tween(720,easing=FastOutSlowInEasing));wake.animateTo(0f,tween(980,easing=FastOutSlowInEasing));delay(3900)} }
    val solid=when(mood){"washi"->Color(0xFFFFF9ED);"polar"->Color(0xFFF7FCFF);"nord"->Color(0xFF394250);else->Color(0xFF0A1A2E)}
    val glass=when(mood){"washi"->Color(0xFFEADBC3);"polar"->Color(0xFFE3EDF5);"nord"->Color(0xFF2B323D);else->Color(0xFF0D2038)}
    val companion=when(mood){"washi"->Color(0xFFB66F7C);"polar"->tone;"nord"->Color(0xFFB48EAD);else->Color(0xFFC4B5FD)}
    Box(modifier.size(48.dp).graphicsLayer{scaleX=1f+shutter.value*.10f;scaleY=1f+shutter.value*.10f;rotationZ=wake.value*2.5f}
        .clip(RoundedCornerShape(17.dp)).background(Brush.linearGradient(listOf(solid,glass,companion.copy(alpha=.10f+wake.value*.05f))))
        .border(1.4.dp,tone.copy(alpha=.55f+wake.value*.24f+shutter.value*.18f),RoundedCornerShape(17.dp))
        .clickable{scope.launch{haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);shutter.snapTo(0f);shutter.animateTo(1f,tween(170,easing=FastOutSlowInEasing));flash.snapTo(1f);flash.animateTo(0f,tween(180));onClick();shutter.animateTo(0f,spring(dampingRatio=.42f))}},contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val s=size.minDimension;val c=center;val sw=s*.035f
            drawCircle(companion.copy(alpha=.045f+wake.value*.065f),s*(.38f+wake.value*.04f),c)
            drawArc(companion.copy(alpha=.18f+wake.value*.16f),-80f+wake.value*30f,250f,false,Offset(s*.12f,s*.12f),Size(s*.76f,s*.76f),style=Stroke(sw,cap=StrokeCap.Round))
            val bodyTop=c.y-s*.12f-shutter.value*s*.02f
            drawRoundRect(tone,Offset(c.x-s*.20f,bodyTop),Size(s*.40f,s*.27f),CornerRadius(s*.055f),style=Stroke(sw))
            drawRoundRect(tone,Offset(c.x-s*.14f,bodyTop-s*.075f),Size(s*.13f,s*.075f),CornerRadius(s*.025f))
            drawCircle(tone.copy(alpha=.18f+shutter.value*.35f),s*(.095f+shutter.value*.035f),Offset(c.x,bodyTop+s*.135f))
            drawCircle(tone,s*(.072f-shutter.value*.028f),Offset(c.x,bodyTop+s*.135f),style=Stroke(sw*.75f))
            if(flash.value>0f)drawCircle(Color.White.copy(alpha=flash.value*.72f),s*.44f,c)
        }
    }
}







@Composable
fun AvatarCircle(
    initial: String,
    avatarPath: String?,
    size: Int,
    editable: Boolean = false,
    busy: Boolean = false,
    scrollMotion: Float = 0f,
    onClick: (() -> Unit)? = null
) {
    val fg = LocalFocusGatePalette.current

    val context = LocalContext.current
    val tapScope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    var acquired by remember(avatarPath) { mutableStateOf(false) }

    LaunchedEffect(avatarPath, busy) {
        acquired = false
        delay(if (busy) 40L else 120L)
        acquired = true
    }

    val acquireProgress by animateFloatAsState(
        targetValue = if (acquired) 1f else 0f,
        animationSpec = tween(1250),
        label = "avatar-focus-acquire"
    )

    val avatarPop = remember { Animatable(1f) }

    LaunchedEffect(pressed) {
        if (pressed) {
            avatarPop.stop()
            avatarPop.snapTo(0.90f)
        }
    }

    val cameraScale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "avatar-camera-scale"
    )

    val pressGlow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(180),
        label = "avatar-press-glow"
    )

    val infinite = rememberInfiniteTransition(label = "avatar-living-system")

    val breath by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar-breath"
    )

    val scannerRotation by infinite.animateFloat(
        initialValue = -22f,
        targetValue = 338f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "avatar-scanner-rotation"
    )

    val cameraWiggle by infinite.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar-camera-idle-wiggle"
    )

    val themeMoodV62 = profileThemeMoodV62(fg)

    val themeHaloBreathV62 by infinite.animateFloat(
        initialValue = 0.82f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "profile-theme-reactive-avatar-v62-breath"
    )

    val themeOrbitV62 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "profile-theme-reactive-avatar-v62-orbit"
    )

    val themeSparkV62 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "profile-theme-reactive-avatar-v62-spark"
    )

    val haloPulse by infinite.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.00f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar-halo-pulse-v61c"
    )

    val anchorPulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar-anchor-pulse-v61c"
    )

    val glintTravel by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "avatar-orbit-glint-v61c"
    )

    val avatarModel = remember(avatarPath) {
        avatarPath?.let {
            buildAvatarImageRequest(
                context = context,
                avatarPath = it,
                crossfade = true
            )
        }
    }

    Box(
        modifier = Modifier
            .size((size + 44).dp)
            .graphicsLayer {
                scaleX = 1f
                scaleY = 1f
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null
                    ) {
                        tapScope.launch {
                            avatarPop.stop()
                            avatarPop.snapTo(0.88f)
                            avatarPop.animateTo(
                                targetValue = 1.16f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                            avatarPop.animateTo(
                                targetValue = 0.985f,
                                animationSpec = tween(90, easing = FastOutSlowInEasing)
                            )
                            avatarPop.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            onClick()
                        }
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // Frost field: presencia ambiental del avatar.
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = breath + (pressGlow * 0.025f)
                    scaleY = breath + (pressGlow * 0.025f)
                    alpha = if (busy) 1f else 0.95f
                }
        ) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension * 0.365f

            drawCircle(
                color = profileAccentV61(fg).copy(alpha = 0.080f + pressGlow * 0.055f + if (busy) 0.080f else 0f),
                radius = baseRadius * (1.18f + acquireProgress * 0.04f + if (busy) 0.08f else 0f),
                center = center
            )

            drawCircle(
                color = fg.security.copy(alpha = 0.035f),
                radius = baseRadius * 1.34f,
                center = center
            )
        }

        // Focus acquisition: aparece primero, como si el sistema "tomara foco".
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = 0.92f
                }
        ) {
            val pad = this.size.minDimension * 0.095f
            val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
            val strokeWidth = this.size.minDimension * 0.014f

            drawArc(
                color = profileAccentV61(fg).copy(alpha = if (busy) 0.82f else 0.58f),
                startAngle = -90f,
                sweepAngle = (if (busy) 350f else 300f) * acquireProgress,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            drawArc(
                color = fg.warning.copy(alpha = 0.34f * acquireProgress),
                startAngle = 150f,
                sweepAngle = 54f,
                useCenter = false,
                topLeft = Offset(pad * 1.34f, pad * 1.34f),
                size = Size(this.size.width - pad * 2.68f, this.size.height - pad * 2.68f),
                style = Stroke(width = strokeWidth * 0.72f, cap = StrokeCap.Round)
            )
        }

        // Scanner idle: se mueve lento, pero ahora sí con un arco más visible.
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    rotationZ = scannerRotation
                    alpha = (if (busy) 1f else 0.78f) * acquireProgress
                }
        ) {
            val pad = this.size.minDimension * 0.108f
            val strokeWidth = this.size.minDimension * 0.013f

            drawArc(
                color = profileAccentV61(fg).copy(alpha = 0.42f + haloPulse * 0.18f),
                startAngle = -18f - anchorPulse * 6f,
                sweepAngle = 72f + anchorPulse * 8f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = Size(this.size.width - pad * 2f, this.size.height - pad * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        // Theme reactive hero ring v62: Blue/Nord/Polar sin copiar Gate.
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    // v62.6: el canvas queda estable; lo que orbita son los detalles.
                    alpha = acquireProgress
                }
        ) {
            val side = this.size.minDimension
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val center = Offset(cx, cy)
            val orbit = themeOrbitV62 * 360f

            val r = side * 0.414f
            val glowR = side * (0.52f + themeHaloBreathV62 * 0.032f)
            val thick = side * 0.012f
            val thin = side * 0.007f
            val micro = side * 0.0048f

            fun polar(deg: Float, radius: Float): Offset {
                val rad = deg.toDouble() * Math.PI / 180.0
                return Offset(
                    cx + kotlin.math.cos(rad).toFloat() * radius,
                    cy + kotlin.math.sin(rad).toFloat() * radius
                )
            }

            fun spoke(
                deg: Float,
                inner: Float,
                outer: Float,
                color: Color,
                width: Float = thin
            ) {
                drawLine(
                    color = color,
                    start = polar(deg, inner),
                    end = polar(deg, outer),
                    strokeWidth = width,
                    cap = StrokeCap.Round
                )
            }

            fun frostSpoke(deg: Float, color: Color) {
                spoke(deg, r * 0.92f, r * 1.15f, color, thin)

                val branchA = polar(deg, r * 1.07f)
                val branchB = polar(deg, r * 1.13f)

                val leftA = deg - 24f
                val rightA = deg + 24f

                drawLine(
                    color = color.copy(alpha = color.alpha * 0.75f),
                    start = branchA,
                    end = Offset(
                        branchA.x + kotlin.math.cos(leftA.toDouble() * Math.PI / 180.0).toFloat() * side * 0.020f,
                        branchA.y + kotlin.math.sin(leftA.toDouble() * Math.PI / 180.0).toFloat() * side * 0.020f
                    ),
                    strokeWidth = micro,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color.copy(alpha = color.alpha * 0.75f),
                    start = branchA,
                    end = Offset(
                        branchA.x + kotlin.math.cos(rightA.toDouble() * Math.PI / 180.0).toFloat() * side * 0.020f,
                        branchA.y + kotlin.math.sin(rightA.toDouble() * Math.PI / 180.0).toFloat() * side * 0.020f
                    ),
                    strokeWidth = micro,
                    cap = StrokeCap.Round
                )

                drawCircle(
                    color = color.copy(alpha = color.alpha * 0.78f),
                    radius = side * 0.0058f,
                    center = branchB
                )
            }

            when (themeMoodV62) {
                "polar" -> {
                    // Nord Light: frost/glass snow orbit.
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.20f + themeSparkV62 * 0.10f),
                                fg.info.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowR
                        ),
                        radius = glowR,
                        center = center
                    )

                    drawCircle(
                        color = fg.info.copy(alpha = 0.42f + themeSparkV62 * 0.12f),
                        radius = r,
                        center = center,
                        style = Stroke(width = thick)
                    )

                    drawCircle(
                        color = Color.White.copy(alpha = 0.34f + themeSparkV62 * 0.10f),
                        radius = r * 1.08f,
                        center = center,
                        style = Stroke(width = thin)
                    )

                    drawArc(
                        color = fg.info.copy(alpha = 0.64f + themeSparkV62 * 0.10f),
                        startAngle = -34f + orbit,
                        sweepAngle = 84f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 1.03f, cy - r * 1.03f),
                        size = Size(r * 2.06f, r * 2.06f),
                        style = Stroke(width = thick, cap = StrokeCap.Round)
                    )

                    drawArc(
                        color = Color.White.copy(alpha = 0.44f),
                        startAngle = 126f - orbit,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.93f, cy - r * 0.93f),
                        size = Size(r * 1.86f, r * 1.86f),
                        style = Stroke(width = thin, cap = StrokeCap.Round)
                    )

                    repeat(8) { i ->
                        frostSpoke(
                            deg = i * 45f + orbit,
                            color = Color.White.copy(alpha = 0.22f + themeSparkV62 * 0.08f)
                        )
                    }
                }

                "nord" -> {
                    // Nord Dark: aurora + snowflake ring suave.
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                fg.security.copy(alpha = 0.13f + themeSparkV62 * 0.08f),
                                fg.info.copy(alpha = 0.065f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowR
                        ),
                        radius = glowR,
                        center = center
                    )

                    drawCircle(
                        color = fg.info.copy(alpha = 0.30f),
                        radius = r * 1.06f,
                        center = center,
                        style = Stroke(width = thin)
                    )

                    drawArc(
                        color = fg.info.copy(alpha = 0.56f + themeSparkV62 * 0.12f),
                        startAngle = -28f + orbit,
                        sweepAngle = 92f,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = thick, cap = StrokeCap.Round)
                    )

                    drawArc(
                        color = fg.security.copy(alpha = 0.46f + themeSparkV62 * 0.10f),
                        startAngle = 138f - orbit,
                        sweepAngle = 70f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.95f, cy - r * 0.95f),
                        size = Size(r * 1.90f, r * 1.90f),
                        style = Stroke(width = thin, cap = StrokeCap.Round)
                    )

                    repeat(8) { i ->
                        frostSpoke(
                            deg = i * 45f + orbit,
                            color = fg.info.copy(alpha = 0.20f + themeSparkV62 * 0.10f)
                        )
                    }

                    repeat(5) { i ->
                        val p = polar(20f + i * 72f - orbit, r * 1.18f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f + themeSparkV62 * 0.08f),
                            radius = side * 0.009f,
                            center = p
                        )
                    }
                }

                "forest" -> {
                    // Everforest: living ring of leaves and fireflies around identity.
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                fg.success.copy(alpha = 0.16f + themeSparkV62 * 0.08f),
                                fg.accent.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowR * 1.08f
                        ),
                        radius = glowR * 1.08f,
                        center = center
                    )

                    drawCircle(
                        color = fg.success.copy(alpha = 0.48f + themeSparkV62 * 0.12f),
                        radius = r,
                        center = center,
                        style = Stroke(width = thick)
                    )

                    drawArc(
                        color = fg.accent.copy(alpha = 0.62f + themeSparkV62 * 0.12f),
                        startAngle = -42f + orbit,
                        sweepAngle = 118f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 1.05f, cy - r * 1.05f),
                        size = Size(r * 2.10f, r * 2.10f),
                        style = Stroke(width = thick, cap = StrokeCap.Round)
                    )

                    repeat(8) { i ->
                        val leaf = polar(i * 45f + orbit, r * (1.10f + (i % 2) * .06f))
                        drawLine(fg.success.copy(alpha=.48f), leaf, polar(i * 45f + orbit + 24f, r * 1.18f), micro * 1.8f, StrokeCap.Round)
                        drawCircle(fg.pass.copy(alpha=.30f + themeSparkV62*.12f), side*.010f, polar(i*45f + orbit + 38f, r*1.20f))
                    }

                    repeat(6) { i ->
                        val phase = themeOrbitV62 * (Math.PI * 2.0) + i * 1.73
                        val flyX = cx + kotlin.math.sin(phase * (0.72 + i * .06)).toFloat() * r * (1.16f + (i % 2) * .22f)
                        val flyY = cy + kotlin.math.cos(phase * (0.58 + i * .05)).toFloat() * r * (1.12f + (i % 3) * .18f)
                        val firefly = Offset(flyX, flyY)
                        drawCircle(fg.warning.copy(alpha=.36f + themeSparkV62*.18f), side*.012f, firefly)
                        drawCircle(fg.warning.copy(alpha=.10f), side*.040f, firefly)
                    }
                }

                "washi" -> {
                    drawWashiFibers(fg.textMuted, count = 18, alpha = .14f)
                    drawCircle(fg.text.copy(alpha=.22f),r,center,style=Stroke(width=thin))
                    drawArc(fg.text.copy(alpha=.58f+themeSparkV62*.10f),-52f+orbit*.05f,286f,false,Offset(cx-r*1.03f,cy-r*1.03f),Size(r*2.06f,r*2.06f),style=Stroke(width=thick,cap=StrokeCap.Round))
                    repeat(5){i->
                        val p=polar(-35f+i*67f+orbit*.025f,r*(1.12f+i%2*.07f))
                        drawSakuraPetal(p,side*.018f,orbit*.07f+i*37f,fg.security,.55f+themeSparkV62*.12f)
                    }
                    drawHankoSeal(Offset(cx+r*.68f,cy+r*.58f),side*.10f,fg.profile,.78f)
                }

                else -> {
                    // Blue Night: avatar como luna, órbita lenta.
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.12f + themeSparkV62 * 0.08f),
                                profileAccentV61(fg).copy(alpha = 0.13f + themeSparkV62 * 0.08f),
                                fg.info.copy(alpha = 0.065f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = glowR * 1.10f
                        ),
                        radius = glowR * 1.10f,
                        center = center
                    )

                    drawCircle(
                        color = profileAccentV61(fg).copy(alpha = 0.52f + themeSparkV62 * 0.12f),
                        radius = r,
                        center = center,
                        style = Stroke(width = thick)
                    )

                    drawArc(
                        color = Color.White.copy(alpha = 0.42f + themeSparkV62 * 0.12f),
                        startAngle = -68f + orbit,
                        sweepAngle = 108f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 1.02f, cy - r * 1.02f),
                        size = Size(r * 2.04f, r * 2.04f),
                        style = Stroke(width = thin, cap = StrokeCap.Round)
                    )

                    drawArc(
                        color = fg.warning.copy(alpha = 0.34f + themeSparkV62 * 0.16f),
                        startAngle = 136f - orbit,
                        sweepAngle = 42f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.92f, cy - r * 0.92f),
                        size = Size(r * 1.84f, r * 1.84f),
                        style = Stroke(width = thin, cap = StrokeCap.Round)
                    )

                    repeat(12) { i ->
                        val p = polar(-86f + i * 30f + orbit, r * 1.17f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f + themeSparkV62 * 0.10f),
                            radius = side * (0.0045f + (i % 3) * 0.0012f),
                            center = p
                        )
                    }

                    repeat(6) { i ->
                        spoke(
                            deg = i * 60f + orbit,
                            inner = r * 0.96f,
                            outer = r * 1.10f,
                            color = profileAccentV61(fg).copy(alpha = 0.16f + themeSparkV62 * 0.08f),
                            width = micro
                        )
                    }

                    val moonDust = polar(30f + orbit, r * 1.20f)
                    drawCircle(
                        color = fg.warning.copy(alpha = 0.16f),
                        radius = side * 0.014f,
                        center = moonDust
                    )
                }
            }
        }

        

        Box(
            modifier = Modifier
                .size(size.dp)
                .scale((0.92f + acquireProgress * 0.08f) * avatarPop.value)
                .clip(CircleShape)
                .background(fg.bg1)
                .border(2.dp, profileAccentV61(fg), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = avatarModel,
                transitionSpec = {
                    (
                        fadeIn(
                            animationSpec = tween(
                                durationMillis = 170,
                                delayMillis = 80,
                                easing = FastOutSlowInEasing
                            )
                        ) +
                            scaleIn(
                                initialScale = 0.46f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) +
                            slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) { it / 7 }
                    ).togetherWith(
                        fadeOut(
                            animationSpec = tween(
                                durationMillis = 210,
                                easing = FastOutSlowInEasing
                            )
                        ) +
                            scaleOut(
                                targetScale = 0.30f,
                                animationSpec = keyframes {
                                    durationMillis = 260
                                    1.10f at 70 using FastOutSlowInEasing
                                    0.30f at 260 using FastOutSlowInEasing
                                }
                            ) +
                            slideOutVertically(
                                animationSpec = tween(
                                    durationMillis = 240,
                                    easing = FastOutSlowInEasing
                                )
                            ) { -it / 10 }
                    )
                },
                label = "avatar-shutter-pop"
            ) { currentModel ->
                if (currentModel != null) {
                    AsyncImage(
                        model = currentModel,
                        contentDescription = "Avatar",
                        contentScale = ContentScale.Inside,
                        alignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                } else {
                    Text(
                        text = initial,
                        color = profileAccentV61(fg),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Flash frost al adquirir foco: visible al entrar/cambiar avatar.
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = (1f - acquireProgress).coerceIn(0f, 1f) * 0.22f
                    }
            ) {
                drawCircle(
                    color = fg.info,
                    radius = this.size.minDimension * (0.20f + acquireProgress * 0.48f),
                    center = Offset(this.size.width / 2f, this.size.height / 2f)
                )
            }
        }

        if (editable) {
            

        }
    

        if (editable && onClick != null) {
            ProfileAvatarEditDockV62(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-18).dp, y = (-18).dp),
                tone = profileAvatarEditToneV62(fg),
                mood = themeMoodV62,
                isLight = fg.isLight,
                onClick = { onClick?.invoke() }
            )
        }
}
}
