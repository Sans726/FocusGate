package com.cherry.focusgate.presentation.security

import com.cherry.focusgate.*
import com.cherry.focusgate.core.storage.AuthStore
import com.cherry.focusgate.core.data.AccountSession
import com.cherry.focusgate.core.data.AccountIdentity
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.BasicTextField
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.cherry.focusgate.presentation.profile.IconCircleButton
import com.cherry.focusgate.presentation.profile.ProfileHeroThemeLandscapeV63
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileGlassV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61
import com.cherry.focusgate.presentation.theme.SakuraWashiInfectionLayer

private val LocalSecurityDialogClose = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun SecurityVaultHero(
    displayName: String,
    username: String,
    role: String,
    emailVerified: Boolean,
    twoFactorEnabled: Boolean,
    sessions: Int,
    loading: Boolean,
    event: String?,
    onEventConsumed: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val accent = profileAccentV61(fg)
    val seal = remember { Animatable(0f) }
    LaunchedEffect(loading, emailVerified, twoFactorEnabled) {
        if (!loading) {
            seal.snapTo(0f)
            seal.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
        }
    }
    var eventVisible by remember { mutableStateOf(false) }
    LaunchedEffect(event) {
        if(event!=null) {
            eventVisible=true
            seal.snapTo(0f);seal.animateTo(1f,tween(620,easing=FastOutSlowInEasing))
            delay(1250);eventVisible=false;delay(320);onEventConsumed()
        }
    }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp))
            .background(profileSurfaceV61(fg, .78f))
            .border(1.dp, accent.copy(alpha=.28f), RoundedCornerShape(36.dp))
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer { alpha=.90f })
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment=Alignment.CenterHorizontally) {
            SecurityVaultInstrument(
                strength = listOf(emailVerified,twoFactorEnabled,sessions>0).count { it },
                loading = loading,
                progress = seal.value,
                fg = fg
            )
            Spacer(Modifier.height(14.dp))
            Text(displayName.ifBlank { username },color=fg.text,style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Black)
            Text("@$username · ${role.uppercase()}",color=accent,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                SecurityStatusPill(if(emailVerified) "EMAIL VERIFICADO" else "EMAIL PENDIENTE",if(emailVerified)fg.success else fg.warning,fg)
                SecurityStatusPill(if(twoFactorEnabled) "2FA ACTIVO" else "2FA INACTIVO",if(twoFactorEnabled)fg.success else fg.textMuted,fg)
            }
            Spacer(Modifier.height(8.dp))
            Text("$sessions ${if(sessions==1) "sesión protegida" else "sesiones protegidas"}",color=fg.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold)
            androidx.compose.animation.AnimatedVisibility(eventVisible) {
                Row(Modifier.padding(top=12.dp).clip(RoundedCornerShape(16.dp)).background(fg.success.copy(alpha=.11f))
                    .border(1.dp,fg.success.copy(alpha=.28f),RoundedCornerShape(16.dp)).padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    SecurityLineIcon("check",fg.success,Modifier.size(18.dp));Spacer(Modifier.width(8.dp))
                    Text(event.orEmpty(),color=fg.success,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun SecurityStatusPill(text:String,tone:Color,fg:FocusGatePalette) {
    Text(text,color=tone,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,
        modifier=Modifier.clip(RoundedCornerShape(999.dp)).background(tone.copy(alpha=if(fg.isLight).10f else .14f))
            .border(1.dp,tone.copy(alpha=.24f),RoundedCornerShape(999.dp)).padding(horizontal=8.dp,vertical=5.dp))
}

@Composable
private fun SecurityVaultInstrument(strength:Int,loading:Boolean,progress:Float,fg:FocusGatePalette) {
    val wake=remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(2600)
        while(true) {
            wake.animateTo(1f,tween(540,easing=FastOutSlowInEasing));delay(180)
            wake.animateTo(0f,tween(720,easing=FastOutSlowInEasing));delay(5400)
        }
    }
    Canvas(Modifier.size(128.dp)) {
        val tone=profileAccentV61(fg);val side=size.minDimension;val stroke=2.2.dp.toPx()
        drawCircle(tone.copy(alpha=.07f+wake.value*.04f),side*.48f)
        repeat(3) { index ->
            val active=index<strength
            drawArc(if(active)fg.success else tone.copy(alpha=.22f),-90f+index*120f,82f*progress,false,
                Offset(side*.08f,side*.08f),androidx.compose.ui.geometry.Size(side*.84f,side*.84f),style=Stroke(stroke,cap=StrokeCap.Round))
        }
        val top=side*.25f;val shield=androidx.compose.ui.graphics.Path().apply {
            moveTo(center.x,top);lineTo(side*.74f,side*.36f);lineTo(side*.68f,side*.68f);lineTo(center.x,side*.82f);lineTo(side*.32f,side*.68f);lineTo(side*.26f,side*.36f);close()
        }
        drawPath(shield,tone,style=Stroke(stroke,cap=StrokeCap.Round))
        if(loading) drawArc(tone,-90f,250f,false,Offset(side*.39f,side*.43f),androidx.compose.ui.geometry.Size(side*.22f,side*.22f),style=Stroke(stroke,cap=StrokeCap.Round))
        else {
            drawLine(fg.success,Offset(side*.39f,side*.54f),Offset(side*.48f,side*.63f),stroke,StrokeCap.Round)
            drawLine(fg.success,Offset(side*.48f,side*.63f),Offset(side*.64f,side*.45f),stroke,StrokeCap.Round)
        }
    }
}

@Composable
fun SecurityDialog(
    onDismissRequest: () -> Unit,
    emblem: String = "shield",
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    containerColor: Color = profileSurfaceV61(LocalFocusGatePalette.current,.98f),
    titleContentColor: Color = LocalFocusGatePalette.current.text,
    textContentColor: Color = LocalFocusGatePalette.current.text
) {
    val fg=LocalFocusGatePalette.current
    var visible by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    val density=androidx.compose.ui.platform.LocalDensity.current
    val imeBottom=WindowInsets.ime.getBottom(density)
    val imeVisible=imeBottom>0
    val requestedLift=with(density){(imeBottom*.42f).toDp()}.coerceAtMost(180.dp)
    val keyboardLift by animateDpAsState(if(imeVisible)requestedLift else 0.dp,tween(420,easing=FastOutSlowInEasing),label="security-dialog-ime-lift")
    val dialogMaxHeight by animateDpAsState(if(imeVisible)480.dp else 680.dp,tween(420,easing=FastOutSlowInEasing),label="security-dialog-ime-height")
    fun close() {
        if(!visible) return
        visible=false
        scope.launch { delay(360);onDismissRequest() }
    }
    LaunchedEffect(Unit) { visible=true }
    Dialog(onDismissRequest={ close() },properties=DialogProperties(usePlatformDefaultWidth=false)) {
        val outsideInteraction=remember{MutableInteractionSource()}
        Box(Modifier.fillMaxSize().clickable(outsideInteraction,null){close()}.padding(horizontal=22.dp,vertical=28.dp),contentAlignment=Alignment.Center) {
        AnimatedVisibility(visible=visible,
            enter=fadeIn(tween(420))+scaleIn(tween(520, easing=FastOutSlowInEasing),initialScale=.88f)+slideInVertically(tween(520,easing=FastOutSlowInEasing)){it/8},
            exit=fadeOut(tween(280))+scaleOut(tween(360,easing=FastOutSlowInEasing),targetScale=.94f)+slideOutVertically(tween(360,easing=FastOutSlowInEasing)){it/12}) {
        Box(
            Modifier.fillMaxWidth().widthIn(max=520.dp).heightIn(max=dialogMaxHeight)
                .graphicsLayer{translationY=-keyboardLift.toPx()}
                .clickable(remember{MutableInteractionSource()},null){}
                .clip(RoundedCornerShape(34.dp)).background(containerColor)
                .border(1.dp,profileAccentV61(fg).copy(alpha=.32f),RoundedCornerShape(32.dp))
        ) {
            ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer { alpha=.38f })
            CompositionLocalProvider(LocalSecurityDialogClose provides { close() }) {
            Column(Modifier.fillMaxWidth().padding(22.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(profileAccentV61(fg).copy(alpha=.11f))
                        .border(1.dp,profileAccentV61(fg).copy(alpha=.28f),CircleShape),contentAlignment=Alignment.Center) {
                        SecurityDialogEmblem(emblem,profileAccentV61(fg),Modifier.size(30.dp))
                    }
                    Box(Modifier.weight(1f).padding(start=13.dp)) {
                        CompositionLocalProvider(LocalContentColor provides titleContentColor) { title() }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Box(Modifier.fillMaxWidth().heightIn(max=520.dp).verticalScroll(rememberScrollState())) {
                    CompositionLocalProvider(LocalContentColor provides textContentColor) { text() }
                }
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End,verticalAlignment=Alignment.CenterVertically) {
                    dismissButton?.invoke()
                    Spacer(Modifier.width(6.dp))
                    confirmButton()
                }
            }
            }
        }
        }
        SakuraWashiInfectionLayer(Modifier.matchParentSize())
        }
    }
}

@Composable
private fun SecurityDialogEmblem(kind:String,tone:Color,modifier:Modifier=Modifier) {
    val wake=remember{Animatable(0f)}
    LaunchedEffect(kind){delay(500);while(true){wake.animateTo(1f,tween(700,easing=FastOutSlowInEasing));wake.animateTo(0f,tween(950,easing=FastOutSlowInEasing));delay(2500L+kind.length*160L)}}
    Box(modifier,contentAlignment=Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val sw=1.3.dp.toPx()
            drawCircle(tone.copy(alpha=.06f+wake.value*.14f),size.minDimension*(.38f+wake.value*.08f))
            drawArc(tone.copy(alpha=.28f+wake.value*.28f),-90f+wake.value*55f,210f+wake.value*75f,false,style=Stroke(sw,cap=StrokeCap.Round))
        }
        val iconModifier=Modifier.size(19.dp).graphicsLayer {
            when(kind){
                "mail"->{translationY=-wake.value*3f;scaleY=1f-wake.value*.08f}
                "edit"->{rotationZ=-wake.value*9f;translationX=wake.value*2f}
                "lock"->{scaleX=1f+wake.value*.14f;scaleY=1f-wake.value*.08f}
                "shield"->{scaleX=1f+wake.value*.16f;scaleY=1f+wake.value*.16f}
                "logout"->{translationX=wake.value*5f}
            }
        }
        SecurityLineIcon(kind,tone,iconModifier)
    }
}

@Composable
fun SecurityTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    enabled: Boolean = true,
    colors: TextFieldColors? = null
) {
    val fg=LocalFocusGatePalette.current
    var focused by remember { mutableStateOf(false) }
    val focus by animateFloatAsState(if(focused)1f else 0f,tween(280),label="security-field-focus")
    val shape=RoundedCornerShape(19.dp)
    Column(modifier.fillMaxWidth().graphicsLayer { alpha=if(enabled)1f else .48f }
        .clip(shape).background(profileSurfaceV61(fg,.76f))
        .border(1.dp,androidx.compose.ui.graphics.lerp(fg.border,profileAccentV61(fg),focus),shape)
        .padding(horizontal=14.dp,vertical=11.dp)) {
        if(label!=null) Box(Modifier.graphicsLayer { alpha=.72f+focus*.28f }) {
            CompositionLocalProvider(LocalContentColor provides if(focused)profileAccentV61(fg) else fg.textMuted) { label() }
        }
        Row(verticalAlignment=Alignment.CenterVertically) {
            BasicTextField(value=value,onValueChange=onValueChange,enabled=enabled,singleLine=singleLine,
                textStyle=textStyle.merge(TextStyle(color=fg.text,fontWeight=FontWeight.Bold)),
                visualTransformation=visualTransformation,keyboardOptions=keyboardOptions,keyboardActions=keyboardActions,
                cursorBrush=Brush.verticalGradient(listOf(profileAccentV61(fg),profileAccentV61(fg))),
                modifier=Modifier.weight(1f).padding(top=4.dp).onFocusChanged { focused=it.isFocused },
                decorationBox={ inner -> Box { if(value.isEmpty()&&placeholder!=null) CompositionLocalProvider(LocalContentColor provides fg.textSubtle){placeholder()};inner() } })
            trailingIcon?.invoke()
        }
        Canvas(Modifier.fillMaxWidth().height(2.dp)) { drawLine(profileAccentV61(fg).copy(alpha=focus),Offset.Zero,Offset(size.width*focus,0f),2.dp.toPx(),StrokeCap.Round) }
    }
}

@Composable
fun SecurityTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    closeDialog: Boolean = false,
    symbol: String = "check",
    content: @Composable RowScope.() -> Unit
) {
    val fg=LocalFocusGatePalette.current
    val interaction=remember { MutableInteractionSource() };val pressed by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val tap=remember{Animatable(0f)}
    val scale by animateFloatAsState(if(pressed).93f else 1f,spring(dampingRatio=.62f),label="security-text-action-$symbol")
    val wake=rememberInfiniteTransition(label="security-action-wake")
    val glow by wake.animateFloat(.18f,.42f,infiniteRepeatable(tween(2100,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="security-action-glow")
    val close=LocalSecurityDialogClose.current
    val action:()->Unit={scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(400,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(240))};scope.launch{delay(430);if(closeDialog&&close!=null)close() else onClick()};Unit}
    Row(modifier.heightIn(min=48.dp).graphicsLayer { scaleX=scale;scaleY=scale;alpha=if(enabled)1f else .45f }
        .clip(RoundedCornerShape(18.dp)).background(Brush.horizontalGradient(listOf(profileGlassV61(fg,.54f),profileAccentV61(fg).copy(alpha=.10f))))
        .border(1.dp,profileAccentV61(fg).copy(alpha=glow),RoundedCornerShape(18.dp))
        .clickable(interactionSource=interaction,indication=null,enabled=enabled,onClick=action)
        .padding(start=6.dp,end=13.dp,top=5.dp,bottom=5.dp),horizontalArrangement=Arrangement.Center,verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(13.dp)).background(profileAccentV61(fg).copy(alpha=.14f))
            .border(1.dp,profileAccentV61(fg).copy(alpha=.26f),RoundedCornerShape(13.dp)),contentAlignment=Alignment.Center) {
            SecurityLineIcon(if(closeDialog)"close" else symbol,profileAccentV61(fg),Modifier.size(20.dp).graphicsLayer {
                val kind=if(closeDialog)"close" else symbol
                scaleX=1f+tap.value*if(kind=="check") .22f else .14f;scaleY=scaleX
                rotationZ=when(kind){"key"->-tap.value*28f;"copy"->tap.value*8f;"shield"->tap.value*5f;else->0f}
                translationX=when(kind){"close"->tap.value*5f;"mail"->tap.value*4f;else->phaseOffset(glow)*1.2f}
                translationY=if(kind=="copy")-tap.value*4f else 0f
            })
        }
        Spacer(Modifier.width(9.dp));content()
    }
}

private fun phaseOffset(value:Float):Float=(value-.30f)*5f

@Composable
fun SecurityConfirmDialog(
    title:String,
    message:String,
    confirm:String,
    danger:Boolean,
    busy:Boolean,
    emblem:String="shield",
    dismiss:()->Unit,
    accept:()->Unit
) {
    val fg=LocalFocusGatePalette.current
    SecurityDialog(onDismissRequest=dismiss,emblem=emblem,title={Text(title,color=fg.text,fontWeight=FontWeight.Black,style=MaterialTheme.typography.titleLarge)},
        text={Text(message,color=fg.textMuted,style=MaterialTheme.typography.bodyMedium)},
        dismissButton={SecurityTextButton(onClick=dismiss,enabled=!busy,closeDialog=true){Text("Conservar",color=fg.textMuted,fontWeight=FontWeight.Black)}},
        confirmButton={SecurityPrimaryAction(text=confirm,tone=if(danger)fg.danger else profileAccentV61(fg),busy=busy,onClick=accept)})
}

@Composable
private fun SecurityPrimaryAction(text:String,tone:Color,busy:Boolean,onClick:()->Unit) {
    val fg=LocalFocusGatePalette.current
    val interaction=remember { MutableInteractionSource() };val pressed by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val seal=remember{Animatable(0f)}
    Row(Modifier.height(46.dp).graphicsLayer { scaleX=if(pressed).96f else 1f;scaleY=if(pressed).96f else 1f }
        .clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(tone,tone.copy(alpha=.72f))))
        .border(1.dp,Color.White.copy(alpha=.24f),RoundedCornerShape(16.dp))
        .clickable(interactionSource=interaction,indication=null,enabled=!busy){scope.launch{seal.snapTo(0f);seal.animateTo(1f,tween(420,easing=FastOutSlowInEasing));seal.animateTo(0f,tween(220))};scope.launch{delay(450);onClick()}}.padding(horizontal=14.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
        if(busy) SecurityOrbitMark(Modifier.size(18.dp),if(fg.isLight)Color.White else fg.bg0)
        else SecurityLineIcon("check",if(fg.isLight)Color.White else fg.bg0,Modifier.size(18.dp).graphicsLayer{scaleX=.82f+seal.value*.38f;scaleY=.82f+seal.value*.38f;rotationZ=-8f+seal.value*8f})
        Spacer(Modifier.width(8.dp));Text(text,color=if(fg.isLight)Color.White else fg.bg0,fontWeight=FontWeight.Black)
    }
}

@Composable
fun PasswordVisibilityIcon(
    visible: Boolean,
    onToggle: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val interaction=remember{MutableInteractionSource()};val held by interaction.collectIsPressedAsState();val scope=rememberCoroutineScope();val blink=remember{Animatable(0f)}
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer{scaleX=if(held).88f else 1f;scaleY=scaleX}
            .clip(CircleShape)
            .clickable(interactionSource=interaction,indication=null){scope.launch{blink.snapTo(0f);blink.animateTo(1f,tween(260,easing=FastOutSlowInEasing));blink.animateTo(0f,tween(220))};scope.launch{delay(290);onToggle()}},
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(24.dp).graphicsLayer{scaleY=1f-blink.value*.62f;rotationZ=if(visible)-blink.value*4f else blink.value*4f}) {
            val w = size.width
            val h = size.height
            val frost = profileAccentV61(fg)
            val muted = fg.textMuted
            val strokeWidth = w * 0.075f

            if (visible) {
                // Open eye.
                drawLine(
                    color = frost,
                    start = Offset(w * 0.10f, h * 0.50f),
                    end = Offset(w * 0.26f, h * 0.34f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = frost,
                    start = Offset(w * 0.26f, h * 0.34f),
                    end = Offset(w * 0.50f, h * 0.27f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = frost,
                    start = Offset(w * 0.50f, h * 0.27f),
                    end = Offset(w * 0.74f, h * 0.34f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = frost,
                    start = Offset(w * 0.74f, h * 0.34f),
                    end = Offset(w * 0.90f, h * 0.50f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )

                drawLine(
                    color = frost,
                    start = Offset(w * 0.10f, h * 0.50f),
                    end = Offset(w * 0.26f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = frost,
                    start = Offset(w * 0.26f, h * 0.66f),
                    end = Offset(w * 0.50f, h * 0.73f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = frost,
                    start = Offset(w * 0.50f, h * 0.73f),
                    end = Offset(w * 0.74f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = frost,
                    start = Offset(w * 0.74f, h * 0.66f),
                    end = Offset(w * 0.90f, h * 0.50f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )

                drawCircle(
                    color = frost,
                    radius = w * 0.105f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
            } else {
                // Closed eye.
                drawLine(
                    color = muted,
                    start = Offset(w * 0.16f, h * 0.56f),
                    end = Offset(w * 0.32f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = muted,
                    start = Offset(w * 0.32f, h * 0.66f),
                    end = Offset(w * 0.50f, h * 0.70f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = muted,
                    start = Offset(w * 0.50f, h * 0.70f),
                    end = Offset(w * 0.68f, h * 0.66f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = muted,
                    start = Offset(w * 0.68f, h * 0.66f),
                    end = Offset(w * 0.84f, h * 0.56f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round
                )

                // Little lashes.
                drawLine(
                    color = muted,
                    start = Offset(w * 0.32f, h * 0.66f),
                    end = Offset(w * 0.26f, h * 0.78f),
                    strokeWidth = strokeWidth * 0.78f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = muted,
                    start = Offset(w * 0.50f, h * 0.70f),
                    end = Offset(w * 0.50f, h * 0.84f),
                    strokeWidth = strokeWidth * 0.78f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = muted,
                    start = Offset(w * 0.68f, h * 0.66f),
                    end = Offset(w * 0.74f, h * 0.78f),
                    strokeWidth = strokeWidth * 0.78f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}


@Composable
fun SecurityOrbitMark(modifier:Modifier=Modifier.size(24.dp),tone:Color=profileAccentV61(LocalFocusGatePalette.current)) {
    val orbit=rememberInfiniteTransition(label="security-orbit")
    val angle by orbit.animateFloat(0f,360f,infiniteRepeatable(tween(1050,easing=LinearEasing)),label="security-orbit-angle")
    Canvas(modifier.graphicsLayer { rotationZ=angle }) {
        val stroke=1.8.dp.toPx()
        drawArc(tone,-55f,265f,false,style=Stroke(stroke,cap=StrokeCap.Round))
        drawCircle(tone,size.minDimension*.075f,Offset(size.width*.84f,size.height*.30f))
    }
}

fun formatDurationCompact(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val days = safe / 86_400L
    val hours = (safe % 86_400L) / 3_600L
    val minutes = (safe % 3_600L) / 60L

    return when {
        days > 0 -> "${days}d ${hours}h"
        hours > 0 -> "${hours}h ${minutes}m"
        else -> "${minutes}m"
    }
}

@Composable
fun SecurityTopBar(close: () -> Unit) {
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
                text = "Cuenta y seguridad",
                color = fg.text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black
            )

            Text(
                text = "Control de acceso",
                color = profileAccentV61(fg),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SecurityInfoRow(label: String, value: String) {
    val fg = LocalFocusGatePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = fg.textMuted,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = value,
            color = fg.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun SecuritySectionCard(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val fg=LocalFocusGatePalette.current
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(profileSurfaceV61(fg,.72f))
        .border(1.dp,profileAccentV61(fg).copy(alpha=.20f),RoundedCornerShape(30.dp))) {
        Column(Modifier.padding(20.dp)) {
            Text(
                text = title,
                color = profileAccentV61(fg),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Black
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = subtitle,
                color = fg.textMuted,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(14.dp))

            content()
        }
    }
}

@Composable
fun SecurityLineIcon(kind: String, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round)

        when (kind) {
            "back" -> {
                drawLine(color, Offset(w * 0.65f, h * 0.20f), Offset(w * 0.35f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.35f, h * 0.50f), Offset(w * 0.65f, h * 0.80f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "chevron" -> {
                drawLine(color, Offset(w * 0.38f, h * 0.25f), Offset(w * 0.62f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.62f, h * 0.50f), Offset(w * 0.38f, h * 0.75f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "check" -> {
                drawLine(color, Offset(w * 0.22f, h * 0.52f), Offset(w * 0.42f, h * 0.72f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.42f, h * 0.72f), Offset(w * 0.80f, h * 0.30f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "close" -> {
                drawLine(color, Offset(w * 0.25f, h * 0.25f), Offset(w * 0.75f, h * 0.75f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.75f, h * 0.25f), Offset(w * 0.25f, h * 0.75f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "mail" -> {
                drawLine(color, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.84f, h * 0.28f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.16f, h * 0.28f), Offset(w * 0.16f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.84f, h * 0.28f), Offset(w * 0.84f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.16f, h * 0.76f), Offset(w * 0.84f, h * 0.76f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.32f), Offset(w * 0.50f, h * 0.56f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.82f, h * 0.32f), Offset(w * 0.50f, h * 0.56f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "logout" -> {
                drawLine(color, Offset(w * 0.18f, h * 0.22f), Offset(w * 0.18f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.22f), Offset(w * 0.48f, h * 0.22f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.78f), Offset(w * 0.48f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.38f, h * 0.50f), Offset(w * 0.82f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.68f, h * 0.35f), Offset(w * 0.82f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.68f, h * 0.65f), Offset(w * 0.82f, h * 0.50f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "lock" -> {
                drawRoundRect(color = color, topLeft = Offset(w * 0.22f, h * 0.42f), size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.38f), style = stroke)
                drawArc(color, startAngle = 200f, sweepAngle = 140f, useCenter = false, topLeft = Offset(w * 0.30f, h * 0.12f), size = androidx.compose.ui.geometry.Size(w * 0.40f, h * 0.50f), style = stroke)
            }

            "shield" -> {
                drawLine(color, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.78f, h * 0.28f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.78f, h * 0.28f), Offset(w * 0.70f, h * 0.68f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.70f, h * 0.68f), Offset(w * 0.50f, h * 0.84f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.50f, h * 0.84f), Offset(w * 0.30f, h * 0.68f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.30f, h * 0.68f), Offset(w * 0.22f, h * 0.28f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.28f), Offset(w * 0.50f, h * 0.14f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "gate" -> {
                drawLine(color, Offset(w * 0.22f, h * 0.20f), Offset(w * 0.22f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.78f, h * 0.20f), Offset(w * 0.78f, h * 0.82f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.28f), Offset(w * 0.78f, h * 0.28f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.32f, h * 0.46f), Offset(w * 0.68f, h * 0.46f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.32f, h * 0.64f), Offset(w * 0.68f, h * 0.64f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            "edit" -> {
                drawLine(color, Offset(w * 0.24f, h * 0.78f), Offset(w * 0.72f, h * 0.30f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.64f, h * 0.22f), Offset(w * 0.78f, h * 0.36f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(w * 0.22f, h * 0.82f), Offset(w * 0.38f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            else -> {
                drawCircle(color, radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawLine(color, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.52f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(color, radius = w * 0.02f, center = Offset(w * 0.50f, h * 0.66f))
            }
        }
    }
}
