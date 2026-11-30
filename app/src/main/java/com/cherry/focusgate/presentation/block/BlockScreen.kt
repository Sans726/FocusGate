package com.cherry.focusgate.presentation.block

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cherry.focusgate.FocusGatePalette
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.presentation.profile.ProfileHeroThemeLandscapeV63
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileGlassV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun BlockScreen(
    appName: String,
    packageName: String,
    categoryName: String,
    goBack: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Deja que Activity, tema y primer layout terminen antes de mover la escena.
        // En la pantalla de enforcement importa más un arranque limpio que inmediato.
        withFrameNanos { }
        withFrameNanos { }
        delay(120)
        revealed = true
    }

    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(fg.bg2, fg.bg1, fg.bg0))
        )
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.fillMaxSize().graphicsLayer { alpha = .48f })
        BlockArchiveOverlay(fg)

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BlockSceneReveal(visible = revealed, delayMs = 0, direction = -1) {
                BlockTopBar(fg)
            }
            Spacer(Modifier.weight(.42f))
            BlockSceneReveal(visible = revealed, delayMs = 140, direction = 1, hero = true) {
                SealedGateHero(
                    appName = appName,
                    categoryName = categoryName,
                    packageName = packageName,
                    fg = fg
                )
            }
            Spacer(Modifier.weight(.58f))
            BlockSceneReveal(visible = revealed, delayMs = 430, direction = 1) {
                BlockReflection(fg)
            }
            Spacer(Modifier.height(18.dp))
            BlockSceneReveal(visible = revealed, delayMs = 650, direction = 1) {
                SafeReturnButton(fg = fg, onClick = goBack)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BlockSceneReveal(
    visible: Boolean,
    delayMs: Long,
    direction: Int,
    hero: Boolean = false,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            delay(delayMs)
            progress.animateTo(
                1f,
                tween(
                    durationMillis = if (hero) 1120 else 920,
                    easing = FastOutSlowInEasing
                )
            )
        } else progress.snapTo(0f)
    }
    Box(
        Modifier.fillMaxWidth().graphicsLayer {
            alpha = progress.value * progress.value
            translationY = direction * (1f - progress.value) * if (hero) 28f else 18f
            val scale = (if (hero) .972f else .986f) + progress.value * (if (hero) .028f else .014f)
            scaleX = scale
            scaleY = scale
        }
    ) { content() }
}

@Composable
private fun BlockTopBar(fg: FocusGatePalette) {
    Row(
        Modifier.fillMaxWidth().height(58.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GateStatusMark(fg)
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text("GATE CONTROL", color = profileAccentV61(fg), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black)
            Text("Límite activo", color = fg.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
        }
        Text("SELLADO", color = fg.success, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black,
            modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(fg.success.copy(alpha=.10f))
                .border(1.dp,fg.success.copy(alpha=.24f),RoundedCornerShape(999.dp)).padding(horizontal=10.dp,vertical=6.dp))
    }
}

@Composable
private fun GateStatusMark(fg: FocusGatePalette) {
    val wake = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(4800)
            wake.animateTo(1f,tween(420,easing=FastOutSlowInEasing))
            delay(180)
            wake.animateTo(0f,tween(620,easing=FastOutSlowInEasing))
        }
    }
    Box(Modifier.size(46.dp).clip(CircleShape).background(profileGlassV61(fg,.52f))
        .border(1.dp,profileAccentV61(fg).copy(alpha=.30f),CircleShape), contentAlignment=Alignment.Center) {
        Canvas(Modifier.size(24.dp)) {
            val tone=profileAccentV61(fg); val stroke=1.7.dp.toPx(); val gap=size.width*(.10f-wake.value*.025f)
            drawLine(tone,Offset(center.x-gap,size.height*.18f),Offset(center.x-gap,size.height*.82f),stroke,StrokeCap.Round)
            drawLine(tone,Offset(center.x+gap,size.height*.18f),Offset(center.x+gap,size.height*.82f),stroke,StrokeCap.Round)
            drawCircle(tone.copy(alpha=.34f+wake.value*.42f),size.minDimension*.07f,center)
        }
    }
}

@Composable
private fun SealedGateHero(appName: String, categoryName: String, packageName: String, fg: FocusGatePalette) {
    val accent=profileAccentV61(fg)
    val settle=remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // La compuerta comienza a cerrarse una vez asentado el héroe; no compite
        // con la entrada del contenedor.
        delay(620)
        settle.animateTo(1f,tween(1050,easing=FastOutSlowInEasing))
    }
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(38.dp)).background(profileSurfaceV61(fg,.78f))
            .border(1.dp,accent.copy(alpha=.30f),RoundedCornerShape(38.dp))
            .semantics { contentDescription = "$appName está bloqueada por la categoría $categoryName" }
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal=24.dp,vertical=26.dp), horizontalAlignment=Alignment.CenterHorizontally) {
            SealedGateInstrument(progress=settle.value,fg=fg)
            Spacer(Modifier.height(20.dp))
            Text(categoryName.uppercase(),color=accent,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Black)
            Spacer(Modifier.height(5.dp))
            Text("La compuerta permanece cerrada",color=fg.text,style=MaterialTheme.typography.headlineMedium,
                fontWeight=FontWeight.Black,textAlign=TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text("$appName queda fuera de tu espacio de atención por ahora.",color=fg.textMuted,
                style=MaterialTheme.typography.bodyLarge,textAlign=TextAlign.Center)
            Spacer(Modifier.height(15.dp))
            Text(packageName,color=fg.textSubtle,style=MaterialTheme.typography.labelSmall,
                modifier=Modifier.clip(RoundedCornerShape(999.dp)).background(profileGlassV61(fg,.44f)).padding(horizontal=11.dp,vertical=6.dp))
        }
    }
}

@Composable
private fun SealedGateInstrument(progress: Float, fg: FocusGatePalette) {
    val idle=remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(2100)
        while(true) {
            idle.animateTo(1f,tween(620,easing=FastOutSlowInEasing)); delay(240)
            idle.animateTo(0f,tween(780,easing=FastOutSlowInEasing)); delay(5200)
        }
    }
    Box(Modifier.size(142.dp),contentAlignment=Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val tone=profileAccentV61(fg); val side=size.minDimension; val stroke=2.2.dp.toPx()
            drawCircle(tone.copy(alpha=.07f+idle.value*.05f),side*.48f)
            drawCircle(tone.copy(alpha=.24f),side*.42f,style=Stroke(1.dp.toPx()))
            repeat(4) { i -> drawArc(tone.copy(alpha=.56f+idle.value*.22f),i*90f+idle.value*5f,48f,false,
                Offset(side*.09f,side*.09f),Size(side*.82f,side*.82f),style=Stroke(stroke,cap=StrokeCap.Round)) }
            val gateWidth=side*.39f; val top=side*.27f; val bottom=side*.73f
            val closing=(1f-progress)*side*.10f
            drawRoundRect(tone,Offset(center.x-gateWidth-closing,top),Size(gateWidth,bottom-top),
                androidx.compose.ui.geometry.CornerRadius(side*.05f),style=Stroke(stroke))
            drawRoundRect(tone,Offset(center.x+closing,top),Size(gateWidth,bottom-top),
                androidx.compose.ui.geometry.CornerRadius(side*.05f),style=Stroke(stroke))
            drawLine(tone.copy(alpha=.46f),Offset(center.x,top),Offset(center.x,bottom),stroke*.7f,StrokeCap.Round)
            val lockY=center.y+side*.05f
            drawRoundRect(fg.success,Offset(center.x-side*.105f,lockY),Size(side*.21f,side*.17f),
                androidx.compose.ui.geometry.CornerRadius(side*.035f),style=Stroke(stroke))
            drawArc(fg.success,190f,160f,false,Offset(center.x-side*.07f,lockY-side*.11f),Size(side*.14f,side*.16f),style=Stroke(stroke,cap=StrokeCap.Round))
            drawCircle(fg.success,side*.018f,Offset(center.x,lockY+side*.08f))
        }
    }
}

@Composable
private fun BlockReflection(fg: FocusGatePalette) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(profileGlassV61(fg,.48f))
            .border(1.dp,fg.borderStrong.copy(alpha=.16f),RoundedCornerShape(22.dp)).padding(16.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        Canvas(Modifier.size(34.dp)) {
            val tone=profileAccentV61(fg); val stroke=1.7.dp.toPx()
            drawCircle(tone.copy(alpha=.18f),size.minDimension*.44f)
            drawLine(tone,Offset(size.width*.48f,size.height*.18f),Offset(size.width*.48f,size.height*.58f),stroke,StrokeCap.Round)
            drawCircle(tone,size.minDimension*.045f,Offset(size.width*.48f,size.height*.76f))
        }
        Column(Modifier.padding(start=13.dp)) {
            Text("Una pausa también es una decisión",color=fg.text,fontWeight=FontWeight.Black,style=MaterialTheme.typography.titleSmall)
            Text("Vuelve a tu inicio y elige el siguiente paso con intención.",color=fg.textMuted,style=MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun SafeReturnButton(fg: FocusGatePalette,onClick:()->Unit) {
    val interaction=remember { MutableInteractionSource() }; val pressed by interaction.collectIsPressedAsState()
    val scope=rememberCoroutineScope();val home=remember{Animatable(0f)}
    val scale by animateFloatAsState(if(pressed).95f else 1f,spring(dampingRatio=.62f),label="safe-return-press")
    val idle=rememberInfiniteTransition(label="safe-return-idle")
    val sweep by idle.animateFloat(-.25f,1.25f,infiniteRepeatable(tween(2800,easing=LinearEasing)),label="safe-return-sweep")
    val glow by idle.animateFloat(.22f,.48f,infiniteRepeatable(tween(1800,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="safe-return-glow")
    val tone=profileAccentV61(fg); val ink=if(fg.isLight) Color.White else fg.bg0; val shape=RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().height(62.dp).graphicsLayer { scaleX=scale;scaleY=scale }.clip(shape)
        .background(Brush.linearGradient(listOf(tone.copy(alpha=if(fg.isLight).94f else .78f),fg.info.copy(alpha=.62f),tone.copy(alpha=.82f))))
        .border(1.dp,Brush.linearGradient(listOf(Color.White.copy(alpha=.38f),tone.copy(alpha=glow),fg.border)),shape)
        .clickable(interactionSource=interaction,indication=null){scope.launch{home.snapTo(0f);home.animateTo(1f,tween(480,easing=FastOutSlowInEasing));home.animateTo(0f,tween(220))};scope.launch{delay(510);onClick()}}
        .semantics { contentDescription="Volver al inicio" }) {
        Canvas(Modifier.matchParentSize()) {
            val x=size.width*sweep
            drawCircle(Color.White.copy(alpha=.10f),size.width*.28f,Offset(size.width*.03f,0f))
            drawLine(Color.White.copy(alpha=.24f),Offset(x,0f),Offset(x-size.width*.16f,size.height),3f,StrokeCap.Round)
        }
        Row(Modifier.fillMaxSize().padding(horizontal=14.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).graphicsLayer{scaleX=1f+home.value*.18f;scaleY=1f+home.value*.18f;translationY=-home.value*3f}.clip(RoundedCornerShape(15.dp)).background(if(fg.isLight)Color.White.copy(alpha=.34f) else fg.bg0.copy(alpha=.22f))
                .border(1.dp,Color.White.copy(alpha=if(fg.isLight).42f else .18f),RoundedCornerShape(15.dp)),contentAlignment=Alignment.Center) {
                Canvas(Modifier.size(22.dp)) {
                    val stroke=1.9.dp.toPx()
                    val roof=Path().apply { moveTo(size.width*.14f,size.height*.48f);lineTo(size.width*.50f,size.height*.18f);lineTo(size.width*.86f,size.height*.48f) }
                    drawPath(roof,ink,style=Stroke(stroke,cap=StrokeCap.Round))
                    drawRoundRect(ink,Offset(size.width*.25f,size.height*.45f),Size(size.width*.50f,size.height*.40f),androidx.compose.ui.geometry.CornerRadius(size.width*.05f),style=Stroke(stroke))
                    drawRoundRect(tone.copy(alpha=.25f+home.value*.75f),Offset(size.width*.43f,size.height*.58f),Size(size.width*.15f,size.height*.27f),androidx.compose.ui.geometry.CornerRadius(size.width*.025f))
                    drawCircle(Color.White.copy(alpha=home.value*.80f),size.width*.055f,Offset(size.width*.50f,size.height*.66f))
                }
            }
            Spacer(Modifier.width(14.dp))
            Text("Volver a un lugar seguro",color=ink,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun BlockArchiveOverlay(fg: FocusGatePalette) {
    val motion=rememberInfiniteTransition(label="block-archive")
    val pulse by motion.animateFloat(.35f,.72f,infiniteRepeatable(tween(4200,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="block-archive-pulse")
    Canvas(Modifier.fillMaxSize()) {
        val tone=profileAccentV61(fg)
        listOf(.16f to .22f,.84f to .18f,.10f to .72f,.91f to .68f).forEach { (x,y) ->
            drawCircle(tone.copy(alpha=.05f*pulse),size.minDimension*.12f,Offset(size.width*x,size.height*y),style=Stroke(1.dp.toPx()))
        }
    }
}
