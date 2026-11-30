package com.cherry.focusgate.presentation.status

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.FocusGateThemeId
import com.cherry.focusgate.narrative.*
import com.cherry.focusgate.presentation.theme.SakuraBloomProfile
import com.cherry.focusgate.presentation.theme.drawSakuraBloomInfection
import com.cherry.focusgate.presentation.profile.ProfileHeroThemeLandscapeV63
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class NarrativePresentation(
    val snapshot: NarrativeSnapshot,
    val mode: NarrativeMode
)

@Composable
fun rememberNarrativePresentation(remoteScore: Int): NarrativePresentation {
    val context = androidx.compose.ui.platform.LocalContext.current
    var mode by remember { mutableStateOf(NarrativeSettingsStore.readMode(context)) }
    var snapshot by remember { mutableStateOf(NarrativeSnapshot.Empty) }
    LaunchedEffect(remoteScore) {
        while (true) {
            mode = NarrativeSettingsStore.readMode(context)
            snapshot = withContext(Dispatchers.IO) { NarrativeSnapshotReader.read(context, remoteScore) }
            delay(30_000L)
        }
    }
    return NarrativePresentation(snapshot, mode)
}

@Composable
fun StatusGateCard(presentation: NarrativePresentation, openStatus: () -> Unit) {
    val fg = LocalFocusGatePalette.current
    val mode = presentation.mode
    val snapshot = presentation.snapshot
    val interaction = remember { MutableInteractionSource() }
    val held by interaction.collectIsPressedAsState()
    val activation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var navigating by remember { mutableStateOf(false) }
    val stage = if (mode == NarrativeMode.OFF) 0 else snapshot.stage.index
    val language = statusLanguage(if (mode == NarrativeMode.OFF) NarrativeStage.INTACT else snapshot.stage)

    Box(
        Modifier.fillMaxWidth().height(148.dp).graphicsLayer {
            scaleX = if (held) .982f else 1f
            scaleY = scaleX
        }.clip(RoundedCornerShape(34.dp))
            .background(profileSurfaceV61(fg, .74f))
            .border(
                1.dp,
                Brush.linearGradient(listOf(
                    profileAccentV61(fg).copy(alpha=.34f),
                    if(stage>=3)fg.danger.copy(alpha=.36f) else fg.border,
                    fg.border
                )), RoundedCornerShape(34.dp)
            )
            .clickable(interactionSource=interaction, indication=null) {
                if (navigating) return@clickable
                navigating = true
                scope.launch {
                    activation.snapTo(0f)
                    activation.animateTo(1f, tween(420, easing=FastOutSlowInEasing))
                    activation.animateTo(0f, tween(260))
                }
                openStatus()
                scope.launch { delay(700L); navigating = false }
            }.semantics { contentDescription = "Abrir Status, integridad de la Figura ${snapshot.integrity} por ciento" }
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer { alpha=.30f })
        Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment=Alignment.CenterVertically) {
            StatusFigure(
                snapshot = snapshot,
                stage = stage,
                examining = false,
                reaction = activation.value,
                compact = true,
                modifier = Modifier.size(110.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(language.system, color=if(stage>=4)fg.danger else profileAccentV61(fg),
                    style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,letterSpacing=1.5.sp)
                Spacer(Modifier.height(2.dp))
                Text("Integridad de la Figura",color=fg.text,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Black)
                Spacer(Modifier.height(5.dp))
                Text(if(snapshot.recovering)"${snapshot.integrity}% · recuperando el ritmo" else "${snapshot.integrity}% · ${language.condition}",color=if(stage>=3)fg.danger else fg.textMuted,
                    style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment=Alignment.CenterVertically){
                    Canvas(Modifier.size(18.dp)){drawCircle(profileAccentV61(fg).copy(alpha=.14f),size.minDimension*.48f);drawCircle(profileAccentV61(fg),2.dp.toPx(),center);drawLine(profileAccentV61(fg),Offset(size.width*.52f,size.height*.5f),Offset(size.width*.82f,size.height*.5f),1.5.dp.toPx(),StrokeCap.Round)}
                    Spacer(Modifier.width(6.dp));Text("OBSERVAR ESTADO",color=profileAccentV61(fg),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun NarrativeIntegrityRing(presentation: NarrativePresentation, modifier: Modifier = Modifier) {
    val fg=LocalFocusGatePalette.current
    val raw=when(presentation.mode){NarrativeMode.OFF->0;NarrativeMode.VEILED->(presentation.snapshot.stage.index-1).coerceAtLeast(0);NarrativeMode.RAW->presentation.snapshot.stage.index}
    if(raw<1)return
    val life=rememberInfiniteTransition(label="gate-ring-integrity")
    val phase by life.animateFloat(0f,(PI*2).toFloat(),infiniteRepeatable(tween(9800,easing=LinearEasing)),label="gate-ring-integrity-phase")
    val sakuraBloom=remember(presentation){SakuraBloomProfile.from(presentation.snapshot,presentation.mode)}
    Canvas(modifier){
        val r=size.minDimension*.43f
        when(fg.id){
            FocusGateThemeId.NIGHTCORE->{
                val count=3+raw
                val points=List(count){i->
                    val a=i*PI.toFloat()*2f/count+sin(phase*.11f+i)*.16f
                    Offset(center.x+cos(a)*r*(.84f+i%2*.13f),center.y+sin(a)*r*(.84f+i%3*.08f))
                }
                points.zipWithNext().forEach{(a,b)->drawLine(fg.danger.copy(alpha=.12f+raw*.035f),a,b,(.8f+raw*.12f).dp.toPx(),StrokeCap.Round)}
                points.forEachIndexed { i, p ->
                    drawCircle(fg.danger.copy(alpha=.30f+raw*.06f),(1.5f+i%2).dp.toPx(),p)
                }
            }
            FocusGateThemeId.NORD_DARK->{
                repeat(2+raw){i->
                    val a=-PI.toFloat()*.72f+i*PI.toFloat()*1.45f/(raw+1)
                    val outer=Offset(center.x+cos(a)*r*1.14f,center.y+sin(a)*r*1.14f)
                    val inner=Offset(center.x+cos(a+sin(phase*.09f+i)*.08f)*r*.43f,center.y+sin(a+sin(phase*.09f+i)*.08f)*r*.43f)
                    drawLine(fg.shadow.copy(alpha=.35f+raw*.07f),outer,inner,(1f+raw*.18f).dp.toPx(),StrokeCap.Round)
                    drawCircle(fg.danger.copy(alpha=.28f),1.6.dp.toPx(),inner)
                }
            }
            FocusGateThemeId.NORD_LIGHT->{
                repeat(raw+2){i->
                    val a=i*PI.toFloat()*2f/(raw+2)+phase*.018f
                    val p=Offset(center.x+cos(a)*r*(.65f+i%2*.27f),center.y+sin(a)*r*(.65f+i%3*.10f))
                    drawCircle(fg.danger.copy(alpha=.11f+raw*.025f),(4+i%3*2).dp.toPx(),p,style=Stroke(.8.dp.toPx()))
                    if(raw>=3)drawCircle(fg.shadow.copy(alpha=.28f),1.1.dp.toPx(),p)
                }
            }
            FocusGateThemeId.EVERFOREST->{
                repeat(raw+3){i->
                    val a=i*PI.toFloat()*2f/(raw+3)+sin(phase*(.07f+i*.003f)+i)*.24f
                    val organic=r*(.72f+sin(phase*(.09f+i*.004f)+i*1.3f)*.22f)
                    val p=Offset(center.x+cos(a)*organic,center.y+sin(a)*organic)
                    drawCircle(fg.pass.copy(alpha=.24f+raw*.055f),(1.3f+i%3*.65f).dp.toPx(),p)
                    if(i<raw){
                        val root=Path().apply{moveTo(p.x,p.y);quadraticTo((p.x+center.x)*.5f+sin(phase+i)*5.dp.toPx(),(p.y+center.y)*.5f,center.x,center.y)}
                        drawPath(root,fg.danger.copy(alpha=.12f+raw*.025f),style=Stroke((.8f+raw*.1f).dp.toPx(),cap=StrokeCap.Round))
                    }
                }
            }
            FocusGateThemeId.SAKURA_WASHI->{
                val loop=(phase/(PI.toFloat()*2f)).coerceIn(0f,1f)
                drawSakuraBloomInfection(sakuraBloom,fg,loop,.88f+.12f*abs(sin(phase)),sin(phase*.37f)*sakuraBloom.intensity)
            }
        }
    }
}
