package com.cherry.focusgate.presentation.security

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cherry.focusgate.FocusGatePalette
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.core.data.AccountSession
import com.cherry.focusgate.presentation.profile.IconCircleButton
import com.cherry.focusgate.presentation.profile.ProfileHeroThemeLandscapeV63
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileGlassV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SecurityObservatoryHeader(close:()->Unit) {
    val fg=LocalFocusGatePalette.current
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        IconCircleButton(onClick=close,kind="back",modifier=Modifier.semantics{contentDescription="Volver al perfil"})
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
            Text("OBSERVATORIO",color=profileAccentV61(fg),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black)
            Text("Cuenta y seguridad",color=fg.text,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Black)
            Text("Tu identidad, conexiones y llaves",color=fg.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.SemiBold)
        }
        Spacer(Modifier.size(48.dp))
    }
}

@Composable
fun SecurityIdentityCore(
    displayName:String, username:String, role:String, emailVerified:Boolean,
    twoFactorEnabled:Boolean, sessions:Int, loading:Boolean, event:String?
) {
    val fg=LocalFocusGatePalette.current;val accent=profileAccentV61(fg)
    val settle=remember{Animatable(0f)}
    LaunchedEffect(Unit){settle.animateTo(1f,tween(1150,easing=FastOutSlowInEasing))}
    Box(Modifier.fillMaxWidth().height(310.dp).clip(RoundedCornerShape(40.dp))
        .background(profileSurfaceV61(fg,.74f)).border(1.dp,accent.copy(alpha=.25f),RoundedCornerShape(40.dp))) {
        ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer{alpha=.92f})
        Canvas(Modifier.matchParentSize()) {
            val r=size.minDimension*.32f
            drawCircle(accent.copy(alpha=.05f),r*1.42f,center)
            drawCircle(accent.copy(alpha=.16f),r,center,style=Stroke(1.2.dp.toPx()))
            repeat(3){i->
                val angle=(-90f+i*120f)*Math.PI.toFloat()/180f
                val p=Offset(center.x+kotlin.math.cos(angle)*r,center.y+kotlin.math.sin(angle)*r)
                drawLine(accent.copy(alpha=.18f),center,p,1.dp.toPx(),StrokeCap.Round)
                drawCircle(if(i<listOf(emailVerified,twoFactorEnabled,sessions>0).count{it})fg.success else accent.copy(alpha=.35f),5.dp.toPx(),p)
            }
        }
        Column(Modifier.align(Alignment.Center).graphicsLayer{alpha=settle.value;scaleX=.82f+settle.value*.18f;scaleY=.82f+settle.value*.18f},horizontalAlignment=Alignment.CenterHorizontally) {
            ObservatoryCoreGlyph(loading=loading,healthy=emailVerified&&twoFactorEnabled)
            Spacer(Modifier.height(12.dp))
            Text(displayName.ifBlank{username},color=fg.text,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Black)
            Text("@$username · ${role.uppercase()}",color=accent,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Black)
            Spacer(Modifier.height(9.dp))
            Text(event ?: "${listOf(emailVerified,twoFactorEnabled,sessions>0).count{it}} de 3 sellos enlazados",
                color=if(event!=null)fg.success else fg.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold)
        }
    }
}

@Composable
private fun ObservatoryCoreGlyph(loading:Boolean,healthy:Boolean) {
    val fg=LocalFocusGatePalette.current;val accent=profileAccentV61(fg);val wake=remember{Animatable(0f)}
    LaunchedEffect(Unit){delay(1700);while(true){wake.animateTo(1f,tween(620));wake.animateTo(0f,tween(900));delay(5200)}}
    Canvas(Modifier.size(104.dp)) {
        val sw=2.dp.toPx();val tone=if(healthy)fg.success else accent
        drawCircle(tone.copy(alpha=.08f+wake.value*.09f),size.minDimension*(.43f+wake.value*.04f))
        drawArc(tone,-90f+wake.value*35f,if(loading)220f else 315f,false,style=Stroke(sw,cap=StrokeCap.Round))
        drawCircle(tone.copy(alpha=.28f),size.minDimension*.29f,style=Stroke(sw))
        repeat(3){i->val a=(i*120f-90f+wake.value*14f)*Math.PI.toFloat()/180f;drawCircle(tone,3.dp.toPx(),Offset(center.x+kotlin.math.cos(a)*size.width*.29f,center.y+kotlin.math.sin(a)*size.height*.29f))}
        drawCircle(tone,6.dp.toPx(),center)
    }
}

@Composable
fun SecurityOrbitSelector(selected:String,onSelect:(String)->Unit) {
    val fg=LocalFocusGatePalette.current
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        listOf("Llaves" to "key","Sesiones" to "sessions","Cerrar sesión" to "logout").forEach{(name,icon)->
            val active=selected==name
            val interaction=remember{MutableInteractionSource()}
            val held by interaction.collectIsPressedAsState()
            val hold by animateFloatAsState(if(held)1f else 0f,spring(dampingRatio=.64f,stiffness=330f),label="orbit-selector-hold-$icon")
            val tap=remember{Animatable(0f)}
            val scope=rememberCoroutineScope()
            val haptic=LocalHapticFeedback.current
            val trigger:()->Unit={haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(400,easing=FastOutSlowInEasing));tap.animateTo(0f,spring(dampingRatio=.48f))};onSelect(name)}
            val reaction=maxOf(tap.value,hold)
            Column(Modifier.weight(1f).graphicsLayer{scaleX=1f-reaction*.055f;scaleY=1f-reaction*.055f;translationY=-reaction*3f}
                .clip(RoundedCornerShape(24.dp)).background(if(active)profileAccentV61(fg).copy(alpha=.14f) else profileGlassV61(fg,.35f))
                .border(1.dp,if(active||reaction>0f)profileAccentV61(fg).copy(alpha=.34f+reaction*.36f) else fg.border.copy(alpha=.12f),RoundedCornerShape(24.dp))
                .clickable(interactionSource=interaction,indication=null,onClick=trigger).padding(vertical=12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                ObservatorySelectorGlyph(icon,if(active)profileAccentV61(fg) else fg.textMuted,reaction)
                Spacer(Modifier.height(5.dp));Text(name,color=if(active)profileAccentV61(fg) else fg.textMuted,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Black)
            }
        }
    }
}

@Composable
private fun ObservatorySelectorGlyph(kind:String,tone:Color,press:Float) {
    val wake=remember{Animatable(0f)}
    LaunchedEffect(kind) {
        delay(700L+kind.length*90L)
        while(true) {
            wake.animateTo(1f,tween(680,easing=FastOutSlowInEasing))
            wake.animateTo(0f,tween(900,easing=FastOutSlowInEasing))
            delay(2300L+kind.length*120L)
        }
    }
    if(kind=="sessions") {
        TalkingSessionsGlyph(tone,press,Modifier.size(33.dp))
        return
    }
    val living=Modifier.size(31.dp).graphicsLayer {
        when(kind) {
            "key" -> { rotationZ=-wake.value*13f;translationX=wake.value*2.5f }
            "logout" -> { translationX=wake.value*7f;scaleX=1f+wake.value*.08f }
        }
    }
    ObservatoryIdleGlyph(kind,tone,living,true,press)
}

@Composable
private fun TalkingSessionsGlyph(tone:Color,press:Float,modifier:Modifier=Modifier) {
    val conversation=rememberInfiniteTransition(label="sessions-conversation")
    val phase by conversation.animateFloat(0f,1f,infiniteRepeatable(tween(1500,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="sessions-conversation-phase")
    Canvas(modifier.graphicsLayer{scaleX=1f+press*.08f;scaleY=1f+press*.08f}) {
        val sw=1.7.dp.toPx();val left=phase;val right=1f-phase
        val lp=Offset(size.width*.32f,size.height*.34f);val rp=Offset(size.width*.68f,size.height*.34f)
        drawCircle(tone.copy(alpha=.12f+left*.32f+press*.16f),size.width*(.17f+left*.045f),lp)
        drawCircle(tone.copy(alpha=.12f+right*.32f+press*.16f),size.width*(.17f+right*.045f),rp)
        drawCircle(tone.copy(alpha=.55f+left*.45f),size.width*.105f,lp,style=Stroke(sw))
        drawCircle(tone.copy(alpha=.55f+right*.45f),size.width*.105f,rp,style=Stroke(sw))
        drawArc(tone.copy(alpha=.55f+left*.45f),205f,130f,false,Offset(size.width*.10f,size.height*.48f),androidx.compose.ui.geometry.Size(size.width*.44f,size.height*.36f),style=Stroke(sw,cap=StrokeCap.Round))
        drawArc(tone.copy(alpha=.55f+right*.45f),205f,130f,false,Offset(size.width*.46f,size.height*.48f),androidx.compose.ui.geometry.Size(size.width*.44f,size.height*.36f),style=Stroke(sw,cap=StrokeCap.Round))
        val speaker=if(phase<.5f)lp else rp
        repeat(2){i->drawCircle(tone.copy(alpha=.28f+press*.35f),1.2.dp.toPx(),Offset(speaker.x+(if(speaker==lp)1 else -1)*(8f+i*4f),speaker.y-4f-i*3f))}
        drawLine(tone.copy(alpha=.32f+press*.48f),Offset(size.width*.43f,size.height*.53f),Offset(size.width*.57f,size.height*.53f),sw,StrokeCap.Round)
    }
}

@Composable
private fun ObservatoryInstrumentGlyph(kind:String,tone:Color,press:Float) {
    val wake=remember{Animatable(0f)}
    LaunchedEffect(kind) {
        delay(850L+kind.length*110L)
        while(true) {
            wake.animateTo(1f,tween(720,easing=FastOutSlowInEasing))
            wake.animateTo(0f,tween(980,easing=FastOutSlowInEasing))
            delay(2700L+kind.length*150L)
        }
    }
    val living=Modifier.size(42.dp).graphicsLayer {
        when(kind) {
            "identity" -> { scaleX=1f+wake.value*.15f+press*.10f;scaleY=scaleX;rotationZ=-press*7f }
            "key" -> { rotationZ=-wake.value*17f-press*38f;translationX=wake.value*3f+press*2f }
            "shield" -> { scaleX=1f+wake.value*.16f+press*.12f;scaleY=1f-wake.value*.06f+press*.05f }
        }
    }
    Box(Modifier.size(50.dp),contentAlignment=Alignment.Center) {
        if(kind=="mail") {
            Canvas(Modifier.size(42.dp).graphicsLayer{translationY=-wake.value*2f-press*2f}) {
                val sw=1.8.dp.toPx();val left=size.width*.13f;val right=size.width*.87f
                val top=size.height*.25f;val bottom=size.height*.77f;val hinge=size.height*.34f
                drawRoundRect(tone,Offset(left,top),androidx.compose.ui.geometry.Size(right-left,bottom-top),androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),style=Stroke(sw))
                drawLine(tone,Offset(left+sw,hinge),Offset(center.x,size.height*(.57f+.04f*wake.value)),sw,StrokeCap.Round)
                drawLine(tone,Offset(right-sw,hinge),Offset(center.x,size.height*(.57f+.04f*wake.value)),sw,StrokeCap.Round)
                val flapTipY=size.height*(.57f-.36f*press)
                drawLine(tone,Offset(left+sw,hinge),Offset(center.x,flapTipY),sw,StrokeCap.Round)
                drawLine(tone,Offset(right-sw,hinge),Offset(center.x,flapTipY),sw,StrokeCap.Round)
                if(press>0f) {
                    val letterTop=size.height*(.31f-.15f*press)
                    drawRoundRect(tone.copy(alpha=.13f+.12f*press),Offset(size.width*.29f,letterTop),androidx.compose.ui.geometry.Size(size.width*.42f,size.height*.27f),androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                    drawLine(tone.copy(alpha=press),Offset(size.width*.36f,letterTop+size.height*.08f),Offset(size.width*.64f,letterTop+size.height*.08f),sw*.65f,StrokeCap.Round)
                }
            }
        } else ObservatoryIdleGlyph(kind,tone,living,true,press)
        Canvas(Modifier.matchParentSize()) {
            val sw=1.5.dp.toPx()
            when(kind) {
                "identity" -> repeat(3){i->val a=Math.toRadians((-90f+i*120f+press*72f).toDouble());drawCircle(tone.copy(alpha=press),2.dp.toPx(),Offset(center.x+kotlin.math.cos(a).toFloat()*size.width*.39f,center.y+kotlin.math.sin(a).toFloat()*size.height*.39f))}
                "key" -> {
                    drawArc(tone.copy(alpha=press),-75f,240f,false,Offset(size.width*.05f,size.height*.05f),androidx.compose.ui.geometry.Size(size.width*.90f,size.height*.90f),style=Stroke(sw,cap=StrokeCap.Round))
                    drawCircle(tone.copy(alpha=press*.24f),size.width*.35f,style=Stroke(sw))
                }
                "shield" -> {
                    drawCircle(tone.copy(alpha=press*.18f),size.width*(.35f+.09f*press))
                    drawArc(tone.copy(alpha=press),205f,130f,false,Offset(size.width*.26f,size.height*.28f),androidx.compose.ui.geometry.Size(size.width*.48f,size.height*.42f),style=Stroke(sw,cap=StrokeCap.Round))
                    drawLine(tone.copy(alpha=press),Offset(size.width*.39f,size.height*.50f),Offset(size.width*.48f,size.height*.59f),sw,StrokeCap.Round)
                    drawLine(tone.copy(alpha=press),Offset(size.width*.48f,size.height*.59f),Offset(size.width*.65f,size.height*.39f),sw,StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun SecurityKeyConstellation(
    email:String,emailVerified:Boolean,twoFactorEnabled:Boolean,loading:Boolean,
    openEmail:()->Unit,openUsername:()->Unit,openPassword:()->Unit,openTwoFactor:()->Unit
) {
    val fg=LocalFocusGatePalette.current
    ObservatoryChapter("CONSTELACIÓN DE LLAVES","Cuatro instrumentos sostienen tu acceso") {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            ObservatoryInstrument(Modifier.weight(1f),"mail","CORREO",if(emailVerified)"VERIFICADO" else if(email.isBlank())"SIN ENLAZAR" else "PENDIENTE",emailVerified,loading,openEmail)
            ObservatoryInstrument(Modifier.weight(1f),"identity","ALIAS","IDENTIDAD PÚBLICA",true,loading,openUsername)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            ObservatoryInstrument(Modifier.weight(1f),"key","CONTRASEÑA","LLAVE PRIMARIA",true,false,openPassword)
            ObservatoryInstrument(Modifier.weight(1f),"shield","SEGUNDO FACTOR",if(twoFactorEnabled)"ACTIVO" else "DORMIDO",twoFactorEnabled,loading,openTwoFactor)
        }
    }
}

@Composable
private fun ObservatoryInstrument(modifier:Modifier,kind:String,title:String,status:String,active:Boolean,busy:Boolean,onClick:()->Unit) {
    val fg=LocalFocusGatePalette.current;val accent=profileAccentV61(fg);val interaction=remember{MutableInteractionSource()}
    val held by interaction.collectIsPressedAsState()
    val hold by animateFloatAsState(if(held)1f else 0f,spring(dampingRatio=.66f,stiffness=250f),label="instrument-hold-$kind")
    val tap=remember{Animatable(0f)};val scope=rememberCoroutineScope();val haptic=LocalHapticFeedback.current
    val reaction=maxOf(tap.value,hold)
    val trigger:()->Unit={haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(620,easing=FastOutSlowInEasing));tap.animateTo(0f,tween(380,easing=FastOutSlowInEasing))};scope.launch{delay(640);onClick()}}
    Column(modifier.height(146.dp).graphicsLayer{translationY=-reaction*4f}
        .clip(RoundedCornerShape(28.dp)).background(Brush.verticalGradient(listOf(profileSurfaceV61(fg,.76f),profileGlassV61(fg,.45f))))
        .border(1.dp,(if(active)accent else fg.warning).copy(alpha=.25f+reaction*.48f),RoundedCornerShape(28.dp))
        .clickable(interactionSource=interaction,indication=null,enabled=!busy,onClick=trigger).semantics{contentDescription="$title, $status"}
        .padding(horizontal=10.dp,vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center) {
        Box(Modifier.size(72.dp),contentAlignment=Alignment.Center) {
          Box(Modifier.size(54.dp).graphicsLayer{scaleX=1f+reaction*.24f;scaleY=1f+reaction*.24f}
            .clip(RoundedCornerShape(19.dp)).background((if(active)accent else fg.warning).copy(alpha=.06f+reaction*.16f))
            .border(1.dp,(if(active)accent else fg.warning).copy(alpha=.16f+reaction*.42f),RoundedCornerShape(19.dp)),contentAlignment=Alignment.Center) {
            ObservatoryInstrumentGlyph(kind,if(active)accent else fg.warning,reaction)
          }
        }
        Spacer(Modifier.height(1.dp));Text(title,color=fg.text,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Black)
        Text(status,color=if(active)accent else fg.warning,style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black)
    }
}

@Composable
fun SecuritySignalRadar(sessions:List<AccountSession>,loading:Boolean,error:String?,refresh:()->Unit,revoke:(AccountSession)->Unit) {
    val fg=LocalFocusGatePalette.current
    ObservatoryChapter("RADAR DE SESIONES","Cada señal representa una conexión con tu identidad") {
        Box(Modifier.fillMaxWidth().height(210.dp),contentAlignment=Alignment.Center) {
            SessionRadar(sessions.size,loading)
            Column(Modifier.align(Alignment.Center),horizontalAlignment=Alignment.CenterHorizontally) {
                Text("${sessions.size}",color=fg.text,style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Black)
                Text("SEÑALES",color=profileAccentV61(fg),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black)
            }
        }
        error?.let{Text(it,color=fg.danger,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.bodySmall)}
        sessions.forEach{session->SignalChip(session,revoke)}
        Spacer(Modifier.height(8.dp));ObservatoryCommand("sessions","RECALIBRAR RADAR",if(loading)"BUSCANDO…" else "Buscar conexiones nuevamente",false,!loading,refresh)
    }
}

@Composable
private fun SessionRadar(count:Int,loading:Boolean) {
    val fg=LocalFocusGatePalette.current;val accent=profileAccentV61(fg);val sweep=remember{Animatable(0f)}
    val life=rememberInfiniteTransition(label="session-radar-life")
    val pulse by life.animateFloat(0f,1f,infiniteRepeatable(tween(if(loading)1050 else 1900,easing=LinearEasing),RepeatMode.Restart),label="session-radar-pulse")
    val breathe by life.animateFloat(.72f,1f,infiniteRepeatable(tween(1450,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="session-radar-breathe")
    LaunchedEffect(loading){while(true){sweep.animateTo(1f,tween(if(loading)1200 else 3400,easing=FastOutSlowInEasing));sweep.snapTo(0f);if(!loading)delay(180)}}
    Canvas(Modifier.size(190.dp)) {
        val radius=size.minDimension*.46f
        drawCircle(accent.copy(alpha=.035f+breathe*.025f),radius)
        repeat(3){i->drawCircle(accent.copy(alpha=.10f+i*.025f),size.minDimension*(.16f+i*.13f),style=Stroke((.8f+i*.12f).dp.toPx()))}
        drawLine(accent.copy(alpha=.10f),Offset(center.x-radius,center.y),Offset(center.x+radius,center.y),1.dp.toPx())
        drawLine(accent.copy(alpha=.10f),Offset(center.x,center.y-radius),Offset(center.x,center.y+radius),1.dp.toPx())
        drawCircle(accent.copy(alpha=(1f-pulse)*.22f),radius*pulse,style=Stroke((1.7f-pulse*.7f).dp.toPx()))
        val angle=-90f+sweep.value*360f
        repeat(5){trail->
            val trailAngle=(angle-trail*7f)*Math.PI.toFloat()/180f
            drawLine(accent.copy(alpha=(.55f-trail*.085f).coerceAtLeast(.08f)),center,
                Offset(center.x+kotlin.math.cos(trailAngle)*radius,center.y+kotlin.math.sin(trailAngle)*radius),
                (2f-trail*.25f).dp.toPx(),StrokeCap.Round)
        }
        repeat(count.coerceAtMost(8)){i->
            val a=(i*137f-35f)*Math.PI.toFloat()/180f;val r=size.width*(.25f+(i%3)*.07f)
            val point=Offset(center.x+kotlin.math.cos(a)*r,center.y+kotlin.math.sin(a)*r)
            val echo=((pulse+i*.19f)%1f)
            val tone=if(i==0)fg.success else accent
            drawCircle(tone.copy(alpha=(1f-echo)*.20f),4.dp.toPx()+echo*9.dp.toPx(),point,style=Stroke(1.dp.toPx()))
            drawCircle(tone.copy(alpha=.65f+breathe*.35f),if(i==0)4.8.dp.toPx() else 3.8.dp.toPx(),point)
            drawCircle(Color.White.copy(alpha=.50f),1.2.dp.toPx(),point)
        }
        drawCircle(accent.copy(alpha=.14f+breathe*.08f),7.dp.toPx(),center)
        drawCircle(accent,2.5.dp.toPx(),center)
    }
}

@Composable
private fun SignalChip(session:AccountSession,revoke:(AccountSession)->Unit) {
    val fg=LocalFocusGatePalette.current
    val tap=remember{Animatable(0f)};val scope=rememberCoroutineScope();val haptic=LocalHapticFeedback.current
    val trigger:()->Unit={haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(400,easing=FastOutSlowInEasing));tap.animateTo(0f,spring(dampingRatio=.45f))};scope.launch{delay(430);revoke(session)}}
    Row(Modifier.fillMaxWidth().padding(vertical=5.dp).graphicsLayer{scaleX=1f-tap.value*.025f;scaleY=1f-tap.value*.025f}.clip(RoundedCornerShape(20.dp)).background(profileGlassV61(fg,.38f))
        .border(1.dp,(if(session.current)fg.success else profileAccentV61(fg)).copy(alpha=.22f+tap.value*.42f),RoundedCornerShape(20.dp))
        .clickable(enabled=!session.current,onClick=trigger).padding(13.dp),verticalAlignment=Alignment.CenterVertically) {
        ObservatoryIdleGlyph(if(session.current)"home" else "sessions",if(session.current)fg.success else profileAccentV61(fg),Modifier.size(31.dp),true,tap.value)
        Column(Modifier.weight(1f).padding(start=12.dp)) {Text(if(session.current)"ESTE DISPOSITIVO" else "SEÑAL ${session.id.take(6)}",color=fg.text,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelMedium);Text("Expira en ${formatDurationCompact(session.expiresInSeconds)}",color=fg.textMuted,style=MaterialTheme.typography.bodySmall)}
        if(!session.current) Text("CORTAR",color=fg.danger,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun SecurityAirlock(busy:Boolean,logout:()->Unit) {
    val fg=LocalFocusGatePalette.current
    ObservatoryChapter("CERRAR SESIÓN","Desconecta de forma segura este dispositivo") {
        Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(34.dp)).background(fg.danger.copy(alpha=.055f))
            .border(1.dp,fg.danger.copy(alpha=.22f),RoundedCornerShape(34.dp)),contentAlignment=Alignment.Center) {
            AirlockGlyph(fg.danger)
            Column(Modifier.align(Alignment.BottomCenter).padding(18.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                Text("CERRAR SESIÓN ACTUAL",color=fg.text,fontWeight=FontWeight.Black)
                Text("Necesitarás identificarte nuevamente",color=fg.textMuted,style=MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(14.dp));ObservatoryCommand("logout","CERRAR SESIÓN",if(busy)"DESCONECTANDO…" else "Revocar acceso en este dispositivo",true,!busy,logout)
    }
}

@Composable
private fun AirlockGlyph(tone:Color) { val wake=remember{Animatable(0f)};LaunchedEffect(Unit){delay(1900);while(true){wake.animateTo(1f,tween(800));delay(220);wake.animateTo(0f,tween(900));delay(4800)}};Canvas(Modifier.size(150.dp)){val sw=2.dp.toPx();drawCircle(tone.copy(alpha=.06f+wake.value*.08f),size.minDimension*.46f);drawArc(tone,-215f,250f,false,style=Stroke(sw,cap=StrokeCap.Round));drawLine(tone,Offset(size.width*(.34f-wake.value*.05f),size.height*.28f),Offset(size.width*(.34f-wake.value*.05f),size.height*.72f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*(.66f+wake.value*.05f),size.height*.28f),Offset(size.width*(.66f+wake.value*.05f),size.height*.72f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.43f,size.height*.5f),Offset(size.width*.57f,size.height*.5f),sw,StrokeCap.Round)}}

@Composable
private fun ObservatoryChapter(title:String,subtitle:String,content:@Composable ColumnScope.()->Unit) {val fg=LocalFocusGatePalette.current;Column(Modifier.fillMaxWidth()){Text(title,color=profileAccentV61(fg),style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Black);Text(subtitle,color=fg.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.SemiBold);Spacer(Modifier.height(14.dp));content()}}

@Composable
private fun ObservatoryCommand(kind:String,title:String,subtitle:String,danger:Boolean,enabled:Boolean,onClick:()->Unit) {
    val fg=LocalFocusGatePalette.current;val tone=if(danger)fg.danger else profileAccentV61(fg)
    val interaction=remember{MutableInteractionSource()};val tap=remember{Animatable(0f)}
    val scope=rememberCoroutineScope();val haptic=LocalHapticFeedback.current
    val trigger:()->Unit={haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);scope.launch{tap.snapTo(0f);tap.animateTo(1f,tween(420,easing=FastOutSlowInEasing));tap.animateTo(0f,spring(dampingRatio=.44f))};scope.launch{delay(450);onClick()}}
    Row(Modifier.fillMaxWidth().height(66.dp).graphicsLayer{scaleX=1f-tap.value*.035f;scaleY=1f-tap.value*.035f;alpha=if(enabled)1f else .55f}
        .clip(RoundedCornerShape(23.dp)).background(Brush.horizontalGradient(listOf(tone.copy(alpha=.20f+tap.value*.14f),profileSurfaceV61(fg,.80f),tone.copy(alpha=.10f+tap.value*.10f))))
        .border(1.dp,tone.copy(alpha=.34f+tap.value*.46f),RoundedCornerShape(23.dp)).clickable(interactionSource=interaction,indication=null,enabled=enabled,onClick=trigger).padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
        Box(Modifier.size(49.dp).graphicsLayer{scaleX=1f+tap.value*.10f;scaleY=1f+tap.value*.10f}.clip(RoundedCornerShape(17.dp)).background(tone.copy(alpha=.15f+tap.value*.15f)).border(1.dp,tone.copy(alpha=.28f+tap.value*.35f),RoundedCornerShape(17.dp)),contentAlignment=Alignment.Center){ObservatoryIdleGlyph(kind,tone,Modifier.size(32.dp),true,tap.value)}
        Column(Modifier.weight(1f).padding(horizontal=12.dp)){Text(title,color=fg.text,fontWeight=FontWeight.Black,style=MaterialTheme.typography.labelLarge);Text(subtitle,color=fg.textMuted,style=MaterialTheme.typography.bodySmall)}
        Text("›",color=tone,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Black,modifier=Modifier.graphicsLayer{translationX=tap.value*8f;alpha=.72f+tap.value*.28f})
    }
}

@Composable
private fun ObservatoryIdleGlyph(kind:String,tone:Color,modifier:Modifier,awake:Boolean,press:Float) {
    val reacted=modifier.graphicsLayer {
        when(kind) {
            "mail" -> { translationY=-press*7f;scaleY=1f-press*.08f }
            "identity" -> { scaleX=1f+press*.14f;scaleY=1f+press*.14f;rotationZ=-press*5f }
            "key" -> { rotationZ=-press*24f;translationX=press*3f }
            "shield" -> { scaleX=1f+press*.18f;scaleY=1f-press*.08f }
            "sessions" -> { scaleX=1f+press*.20f;scaleY=1f+press*.06f }
            "logout" -> { translationX=press*9f;scaleX=1f+press*.10f }
            "home" -> { scaleX=1f+press*.10f;scaleY=1f+press*.10f;rotationZ=press*5f }
        }
    }
    ObservatoryIdleGlyph(kind,tone,reacted,awake)
}

@Composable
private fun ObservatoryIdleGlyph(kind:String,tone:Color,modifier:Modifier=Modifier,awake:Boolean) {val pulse=remember{Animatable(0f)};LaunchedEffect(kind,awake){if(awake){delay(900L+(kind.hashCode().toUInt().toLong()%1800));while(true){pulse.animateTo(1f,tween(520,easing=FastOutSlowInEasing));pulse.animateTo(0f,tween(760,easing=FastOutSlowInEasing));delay(4200L+(kind.length*260L))}}};Canvas(modifier){val p=pulse.value;val sw=1.8.dp.toPx();when(kind){"mail"->{drawRoundRect(tone,Offset(size.width*.12f,size.height*(.25f-p*.03f)),androidx.compose.ui.geometry.Size(size.width*.76f,size.height*.52f),androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),style=Stroke(sw));drawLine(tone,Offset(size.width*.14f,size.height*.30f),Offset(size.width*.5f,size.height*(.55f+p*.05f)),sw);drawLine(tone,Offset(size.width*.86f,size.height*.30f),Offset(size.width*.5f,size.height*(.55f+p*.05f)),sw)};"identity"->{drawCircle(tone,size.width*.15f,Offset(size.width*.5f,size.height*(.30f-p*.025f)),style=Stroke(sw));drawArc(tone,205f,130f,false,Offset(size.width*.20f,size.height*.39f),androidx.compose.ui.geometry.Size(size.width*.60f,size.height*.47f),style=Stroke(sw,cap=StrokeCap.Round));drawCircle(tone.copy(alpha=.10f+p*.12f),size.width*(.31f+p*.04f),Offset(size.width*.5f,size.height*.52f))};"key"->{drawCircle(tone,size.width*.17f,Offset(size.width*(.31f+p*.03f),size.height*.43f),style=Stroke(sw));drawLine(tone,Offset(size.width*.45f,size.height*.52f),Offset(size.width*.82f,size.height*.72f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.68f,size.height*.64f),Offset(size.width*.74f,size.height*.54f),sw,StrokeCap.Round)};"shield"->{val path=androidx.compose.ui.graphics.Path().apply{moveTo(size.width*.5f,size.height*(.10f-p*.03f));lineTo(size.width*.82f,size.height*.27f);lineTo(size.width*.73f,size.height*.72f);lineTo(size.width*.5f,size.height*.9f);lineTo(size.width*.27f,size.height*.72f);lineTo(size.width*.18f,size.height*.27f);close()};drawPath(path,tone,style=Stroke(sw));drawCircle(tone.copy(alpha=.10f+p*.13f),size.width*(.25f+p*.05f))};"sessions"->{drawCircle(tone,size.width*.11f,Offset(size.width*.34f,size.height*.34f),style=Stroke(sw));drawCircle(tone,size.width*.11f,Offset(size.width*.66f,size.height*.34f),style=Stroke(sw));drawArc(tone,205f,130f,false,Offset(size.width*.12f,size.height*.46f),androidx.compose.ui.geometry.Size(size.width*.44f,size.height*.38f),style=Stroke(sw,cap=StrokeCap.Round));drawArc(tone,205f,130f,false,Offset(size.width*.44f,size.height*.46f),androidx.compose.ui.geometry.Size(size.width*.44f,size.height*.38f),style=Stroke(sw,cap=StrokeCap.Round));drawLine(tone.copy(alpha=.45f+p*.5f),Offset(size.width*.40f,size.height*.52f),Offset(size.width*.60f,size.height*.52f),sw,StrokeCap.Round)};"logout"->{drawArc(tone,-70f,230f,false,Offset(size.width*.12f,size.height*.12f),androidx.compose.ui.geometry.Size(size.width*.62f,size.height*.76f),style=Stroke(sw,cap=StrokeCap.Round));drawLine(tone,Offset(size.width*(.43f+p*.08f),size.height*.50f),Offset(size.width*.88f,size.height*.50f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.72f,size.height*.35f),Offset(size.width*.88f,size.height*.50f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.72f,size.height*.65f),Offset(size.width*.88f,size.height*.50f),sw,StrokeCap.Round)};"gate"->{drawLine(tone,Offset(size.width*(.28f-p*.06f),size.height*.18f),Offset(size.width*(.28f-p*.06f),size.height*.82f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*(.72f+p*.06f),size.height*.18f),Offset(size.width*(.72f+p*.06f),size.height*.82f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.38f,size.height*.5f),Offset(size.width*.62f,size.height*.5f),sw,StrokeCap.Round)};else->{drawCircle(tone,size.width*(.25f+p*.04f),style=Stroke(sw));drawCircle(tone,3.dp.toPx())}}}}
