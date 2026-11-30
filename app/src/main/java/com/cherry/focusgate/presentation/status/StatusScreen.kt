package com.cherry.focusgate.presentation.status

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cherry.focusgate.FocusGateThemeId
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.narrative.*
import com.cherry.focusgate.core.storage.GateStateStore
import com.cherry.focusgate.presentation.profile.*
import com.cherry.focusgate.presentation.theme.SakuraWashiInfectionLayer
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StatusScreen(
    snapshot: NarrativeSnapshot,
    mode: NarrativeMode,
    close: () -> Unit,
    requestUsageAccess: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val context = LocalContext.current
    val devMode = remember { GateStateStore.isDevMode(context) }
    var previewStage by rememberSaveable { mutableIntStateOf(-1) }
    val presentedSnapshot = if (devMode && previewStage >= 0) {
        val previewIntegrity = listOf(100, 78, 62, 44, 26, 6)[previewStage.coerceIn(0, 5)]
        snapshot.copy(
            stage = NarrativeStage.entries.first { it.index == previewStage.coerceIn(0, 5) },
            integrity = previewIntegrity
        )
    } else snapshot
    val scope = rememberCoroutineScope()
    val headerReveal = remember { Animatable(0f) }
    val hostReveal = remember { Animatable(0f) }
    val systemsReveal = remember { Animatable(0f) }
    val autopsyReveal = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }
    var selectedEvidence by remember { mutableStateOf<NarrativeEvidence?>(null) }
    var displayedEvidence by remember { mutableStateOf<NarrativeEvidence?>(null) }
    var examining by remember { mutableStateOf(false) }
    val showEvidence: (NarrativeEvidence) -> Unit = { evidence ->
        displayedEvidence = evidence
        selectedEvidence = evidence
    }
    val dismissEvidence: () -> Unit = { selectedEvidence = null }
    val visibleStage = when (mode) {
        NarrativeMode.OFF -> NarrativeStage.INTACT
        NarrativeMode.VEILED -> NarrativeStage.entries.first { it.index == presentedSnapshot.stage.index.coerceAtMost(3) }
        NarrativeMode.RAW -> presentedSnapshot.stage
    }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { headerReveal.animateTo(1f, tween(680, easing = FastOutSlowInEasing)) }
            launch {
                delay(110)
                hostReveal.animateTo(1f, tween(1180, easing = FastOutSlowInEasing))
            }
            launch {
                delay(520)
                systemsReveal.animateTo(1f, tween(880, easing = FastOutSlowInEasing))
            }
            launch {
                delay(850)
                autopsyReveal.animateTo(1f, tween(920, easing = FastOutSlowInEasing))
            }
        }
    }
    val exit: () -> Unit = {
        if (!leaving) {
            leaving = true
            scope.launch {
                coroutineScope {
                    launch { autopsyReveal.animateTo(0f, tween(300, easing = FastOutSlowInEasing)) }
                    launch { systemsReveal.animateTo(0f, tween(360, easing = FastOutSlowInEasing)) }
                    launch { hostReveal.animateTo(0f, tween(480, easing = FastOutSlowInEasing)) }
                    launch { headerReveal.animateTo(0f, tween(400, easing = FastOutSlowInEasing)) }
                }
                close()
            }
        }
    }
    BackHandler(enabled = selectedEvidence != null, onBack = dismissEvidence)
    BackHandler(enabled = selectedEvidence == null, onBack = exit)

    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(listOf(fg.bg2, fg.bg1, fg.bg0))
        )
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer { alpha = .72f })
        StatusEnvironmentalInfection(presentedSnapshot.stage, mode, Modifier.matchParentSize())

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 38.dp)
        ) {
            Box(Modifier.statusEntrance(headerReveal.value, offsetY = -12f, startScale = .992f)) {
                StatusHeader(visibleStage, exit)
            }
            Spacer(Modifier.height(18.dp))

            Box(Modifier.statusEntrance(hostReveal.value, offsetY = 34f, startScale = .968f)) {
                FigureObservationScene(
                    snapshot = presentedSnapshot,
                    mode = mode,
                    examining = examining,
                    onToggleExamination = { examining = !examining }
                )
            }

            Spacer(Modifier.height(16.dp))

            Box(Modifier.statusEntrance(systemsReveal.value, offsetY = 24f, startScale = .984f)) {
                StatusSystemGrid(presentedSnapshot, visibleStage, showEvidence)
            }

            Spacer(Modifier.height(18.dp))
            Column(Modifier.statusEntrance(autopsyReveal.value, offsetY = 22f, startScale = .989f)) {
                val language = statusLanguage(visibleStage)
                StatusSectionHeading(language.section, language.sectionDetail)
                Spacer(Modifier.height(10.dp))

                presentedSnapshot.evidence.forEach { evidence ->
                    EvidenceInstrument(
                        evidence = evidence,
                        stage = visibleStage,
                        selected = selectedEvidence?.kind == evidence.kind,
                        onClick = { showEvidence(evidence) }
                    )
                    Spacer(Modifier.height(10.dp))
                }

                if (presentedSnapshot.apps.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    StatusSectionHeading(language.appsSection, language.appsDetail)
                    Spacer(Modifier.height(10.dp))
                    presentedSnapshot.apps.forEach { AppTraceRow(it, visibleStage) }
                }

                Spacer(Modifier.height(18.dp))
                if (!presentedSnapshot.usageAccessGranted) {
                    UsageAccessInstrument(requestUsageAccess)
                    Spacer(Modifier.height(14.dp))
                }
                if (devMode) {
                    DeveloperBodyLaboratory(previewStage) { previewStage = it }
                    Spacer(Modifier.height(14.dp))
                }
                Text(
                    "STATUS es una representación narrativa de hábitos observados localmente. No diagnostica daño neurológico ni transmite este historial.",
                    color = fg.textSubtle,
                    style = MaterialTheme.typography.labelSmall,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = selectedEvidence != null,
            enter = fadeIn(tween(260)) + scaleIn(tween(420), initialScale = .92f),
            exit = fadeOut(tween(250)) + scaleOut(tween(300), targetScale = .94f)
        ) {
            displayedEvidence?.let { evidence ->
                EvidenceAutopsyDialog(
                    evidence = evidence,
                    snapshot = presentedSnapshot,
                    stage = visibleStage,
                    close = dismissEvidence
                )
            }
        }
        SakuraWashiInfectionLayer(Modifier.matchParentSize())
    }
}

private fun Modifier.statusEntrance(
    progress: Float,
    offsetY: Float,
    startScale: Float
): Modifier = graphicsLayer {
    alpha = progress
    translationY = (1f - progress) * offsetY
    val scale = startScale + (1f - startScale) * progress
    scaleX = scale
    scaleY = scale
}

@Composable
private fun StatusHeader(stage: NarrativeStage, close: () -> Unit) {
    val fg = LocalFocusGatePalette.current
    val language = statusLanguage(stage)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconCircleButton(
            onClick = close,
            kind = "back",
            modifier = Modifier.semantics { contentDescription = "Salir de Status" }
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(language.system, label = "status-system-title") { label ->
                Text(label, color = if (stage.index >= 4) fg.danger else profileAccentV61(fg),
                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black,
                    letterSpacing = 1.8.sp)
            }
            Text(if (stage == NarrativeStage.ASSIMILATION) "Lectura del recipiente" else "Estado de la Figura", color = fg.text,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text("El tiempo deja tejido", color = fg.textMuted,
                style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.size(48.dp))
    }
}

@Composable
private fun FigureObservationScene(
    snapshot: NarrativeSnapshot,
    mode: NarrativeMode,
    examining: Boolean,
    onToggleExamination: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val held by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (held) .985f else 1f, spring(.7f, 380f), label = "host-hold")
    val rawStage = when (mode) {
        NarrativeMode.OFF -> 0
        NarrativeMode.VEILED -> snapshot.stage.index.coerceAtMost(3)
        NarrativeMode.RAW -> snapshot.stage.index
    }
    val visibleStage = NarrativeStage.entries.first { it.index == rawStage }
    val sceneHeight by animateDpAsState(if (examining) 430.dp else 372.dp, spring(.82f, 210f), label = "anatomy-examine-height")
    val chromeAlpha by animateFloatAsState(if (examining) 0f else 1f, tween(620, easing = FastOutSlowInEasing), label = "anatomy-chrome")

    Box(
        Modifier.fillMaxWidth().height(sceneHeight).graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(42.dp))
            .background(profileSurfaceV61(fg, .80f))
            .border(
                1.dp,
                Brush.linearGradient(listOf(
                    profileAccentV61(fg).copy(alpha = .34f),
                    if (rawStage >= 3) fg.danger.copy(alpha = .46f) else fg.border,
                    fg.border
                )),
                RoundedCornerShape(42.dp)
            )
            .clickable(interactionSource = interaction, indication = null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExamination()
            }
            .semantics { contentDescription = "Observar estado de la Figura, ${statusLanguage(visibleStage).condition}" }
    ) {
        ProfileHeroThemeLandscapeV63(Modifier.matchParentSize().graphicsLayer { alpha = .34f })
        DiagnosticChamber(
            stage = rawStage,
            examining = examining,
            foreground = false,
            modifier = Modifier.matchParentSize()
        )
        StatusFigure(
            snapshot = snapshot,
            stage = rawStage,
            examining = examining,
            reaction = if (held) 1f else 0f,
            compact = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(if (examining) .91f else .82f)
        )
        DiagnosticChamber(
            stage = rawStage,
            examining = examining,
            foreground = true,
            modifier = Modifier.matchParentSize()
        )

        Column(
            Modifier.align(Alignment.TopStart).padding(18.dp)
                .graphicsLayer { alpha = chromeAlpha }
                .clip(RoundedCornerShape(18.dp))
                .background(profileGlassV61(fg, .72f))
                .border(1.dp, profileAccentV61(fg).copy(alpha = .28f), RoundedCornerShape(18.dp))
                .padding(horizontal = 13.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text("INTEGRIDAD", color = profileAccentV61(fg), style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
            Text("${snapshot.integrity}%", color = fg.text,
                style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp)
                .graphicsLayer { alpha = if (examining) 1f else chromeAlpha },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(statusLanguage(visibleStage).condition, color = if (rawStage >= 4) fg.danger else profileAccentV61(fg),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(3.dp))
            AnimatedContent(examining, label = "examination-copy") { open ->
                Text(
                    if (open) statusLanguage(visibleStage).examination else "Toca la Figura para observar más de cerca",
                    color = fg.textMuted, style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = examining,
            enter = fadeIn(tween(360)),
            exit = fadeOut(tween(240)),
            modifier = Modifier.align(Alignment.TopEnd).padding(18.dp)
        ) {
            Text(
                "RADIOGRAFÍA · ${snapshot.integrity}%",
                color = profileAccentV61(fg),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                modifier = Modifier.clip(RoundedCornerShape(16.dp))
                    .background(profileGlassV61(fg, .78f))
                    .border(1.dp, profileAccentV61(fg).copy(alpha = .32f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun DiagnosticChamber(
    stage: Int,
    examining: Boolean,
    foreground: Boolean,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    val accent = if (stage >= 4) fg.danger else profileAccentV61(fg)
    val life = rememberInfiniteTransition(label = if (foreground) "diagnostic-glass" else "diagnostic-chamber")
    val phase by life.animateFloat(
        0f,
        (PI * 2).toFloat(),
        infiniteRepeatable(tween(8_400, easing = LinearEasing)),
        label = "diagnostic-phase"
    )
    val focus by animateFloatAsState(if (examining) 1f else 0f, tween(760, easing = FastOutSlowInEasing), label = "diagnostic-focus")
    Canvas(modifier) {
        // The hero card is the Figure's observation chamber; a nested panel
        // would waste space and make the silhouette look pasted on.
        val left = 12.dp.toPx()
        val right = size.width - 12.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 10.dp.toPx()
        val chamberSize = Size(right - left, bottom - top)
        if (!foreground) {
            drawRect(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = .13f + focus * .06f), fg.surfaceGlass.copy(alpha = .18f), Color.Transparent),
                    center = Offset(size.width * .5f, size.height * .38f),
                    radius = size.minDimension * (.58f + focus * .16f)
                ),
                topLeft = Offset(left, top),
                size = chamberSize
            )
            val railAlpha = .13f * (1f - focus * .45f)
            repeat(5) { index ->
                val y = top + chamberSize.height * (.16f + index * .16f)
                val pulse = (.35f + .65f * ((sin(phase * 2f + index * 1.3f) + 1f) * .5f))
                drawCircle(accent.copy(alpha = railAlpha * pulse), 1.8.dp.toPx(), Offset(left + 5.dp.toPx(), y))
                drawCircle(accent.copy(alpha = railAlpha * pulse), 1.8.dp.toPx(), Offset(right - 5.dp.toPx(), y))
            }
            drawOval(
                color = fg.shadow.copy(alpha = .20f),
                topLeft = Offset(size.width * .28f, bottom - 18.dp.toPx()),
                size = Size(size.width * .44f, 24.dp.toPx())
            )
        } else {
            val scanY = top + ((phase / (PI * 2).toFloat()) % 1f) * chamberSize.height
            drawLine(
                Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = .26f), Color.Transparent)),
                Offset(left + 8.dp.toPx(), scanY),
                Offset(right - 8.dp.toPx(), scanY),
                1.dp.toPx()
            )
            drawLine(Color.White.copy(alpha = .035f), Offset(left, top), Offset(right, top), 1.dp.toPx())
            drawLine(accent.copy(alpha = .035f), Offset(left, bottom), Offset(right, bottom), 1.dp.toPx())
        }
    }
}

@Composable
private fun StatusSystemGrid(snapshot: NarrativeSnapshot, stage: NarrativeStage, select: (NarrativeEvidence) -> Unit) {
    val evidence = snapshot.evidence.associateBy { it.kind }
    val truthRevealed = stage == NarrativeStage.ASSIMILATION
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SystemNode("Atención", snapshot.attention, "attention", truthRevealed, Modifier.weight(1f)) { evidence["attention"]?.let(select) }
            SystemNode("Voluntad", snapshot.will, "will", truthRevealed, Modifier.weight(1f)) { evidence["will"]?.let(select) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SystemNode("Ritmo", snapshot.rhythm, "rhythm", truthRevealed, Modifier.weight(1f)) { evidence["rhythm"]?.let(select) }
            SystemNode("Presencia", snapshot.presence, "presence", truthRevealed, Modifier.weight(1f)) { evidence["presence"]?.let(select) }
        }
    }
}

@Composable
private fun SystemNode(label: String, integrity: Int, kind: String, truthRevealed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val fg = LocalFocusGatePalette.current
    val tone = statusIntegrityTone(integrity)
    val interaction = remember { MutableInteractionSource() }
    val held by interaction.collectIsPressedAsState()
    val impulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Row(
        modifier.height(78.dp).graphicsLayer { scaleX = if (held) 1.025f else 1f; scaleY = scaleX }
            .clip(RoundedCornerShape(25.dp)).background(profileGlassV61(fg, .50f))
            .border(1.dp, tone.copy(alpha = if (held) .68f else .25f), RoundedCornerShape(25.dp))
            .clickable(interactionSource = interaction, indication = null) {
                scope.launch { impulse.snapTo(0f); impulse.animateTo(1f, tween(420)); impulse.animateTo(0f, tween(480)) }
                onClick()
            }.semantics { contentDescription = "$label, $integrity por ciento, ${statusCondition(integrity, truthRevealed)}" }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SystemGlyph(kind, tone, impulse.value, Modifier.size(39.dp))
        Spacer(Modifier.width(9.dp))
        Column {
            Text(label, color = fg.text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
            Text("$integrity% · ${statusCondition(integrity, truthRevealed)}", color = tone,
                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun SystemGlyph(kind: String, tone: Color, reaction: Float, modifier: Modifier) {
    val life = rememberInfiniteTransition(label = "system-$kind-life")
    val phase by life.animateFloat(0f, (PI * 2).toFloat(), infiniteRepeatable(tween(5200 + kind.length * 170, easing = LinearEasing)), label = "system-$kind-phase")
    Canvas(modifier.graphicsLayer { scaleX = 1f + reaction * .16f; scaleY = scaleX }) {
        val sw = 1.7.dp.toPx()
        when (kind) {
            "attention" -> {
                repeat(3) { i ->
                    val p = Offset(size.width * (.24f + i * .26f), size.height * (.50f + sin(phase + i) * .10f))
                    drawCircle(tone.copy(alpha = .18f + reaction * .25f), size.width * (.15f + reaction * .03f), p)
                    drawCircle(tone, size.width * .075f, p, style = Stroke(sw))
                    drawCircle(tone, 1.5.dp.toPx(), p)
                }
            }
            "will" -> {
                drawRoundRect(tone, Offset(size.width*.20f,size.height*.35f), Size(size.width*.60f,size.height*.46f), CornerRadius(6.dp.toPx()), style=Stroke(sw))
                drawArc(tone, 190f-reaction*55f, 160f+reaction*110f, false,
                    Offset(size.width*.29f,size.height*.10f), Size(size.width*.42f,size.height*.48f), style=Stroke(sw, cap=StrokeCap.Round))
                drawCircle(tone, 2.dp.toPx(), Offset(size.width*.5f,size.height*.58f))
            }
            "rhythm" -> {
                val x = size.width * (.18f + ((phase / (PI*2)).toFloat()) * .64f)
                drawCircle(tone.copy(alpha=.12f), size.width*.35f, center)
                drawLine(tone.copy(alpha=.38f),Offset(size.width*.14f,center.y),Offset(size.width*.86f,center.y),sw,StrokeCap.Round)
                drawCircle(tone, (3f+reaction*2f).dp.toPx(), Offset(x,center.y+sin(phase*2f)*size.height*.17f))
            }
            "recovery" -> {
                val wound=Path().apply{moveTo(size.width*.14f,size.height*.64f);cubicTo(size.width*.34f,size.height*.22f,size.width*.58f,size.height*.82f,size.width*.86f,size.height*.34f)}
                drawPath(wound,tone.copy(alpha=.74f),style=Stroke(sw,cap=StrokeCap.Round))
                repeat(4){i->val x=size.width*(.28f+i*.14f);val y=size.height*(.48f+sin(i*1.8f)*.08f);val close=reaction*.05f;drawLine(tone,Offset(x-size.width*(.07f-close),y-size.height*.10f),Offset(x+size.width*(.07f-close),y+size.height*.10f),sw,StrokeCap.Round)}
                drawCircle(tone.copy(alpha=.10f+.12f*reaction),size.width*(.36f+reaction*.05f),center)
            }
            else -> {
                drawCircle(tone.copy(alpha=.15f), size.width*(.29f+reaction*.05f), center)
                drawArc(tone,-90f+phase*8f,250f,false,style=Stroke(sw,cap=StrokeCap.Round))
                repeat(4){i->val a=i*PI.toFloat()/2+phase*.08f;drawCircle(tone,1.7.dp.toPx(),Offset(center.x+cos(a)*size.width*.29f,center.y+sin(a)*size.height*.29f))}
            }
        }
    }
}

@Composable
private fun EvidenceInstrument(evidence: NarrativeEvidence, stage: NarrativeStage, selected: Boolean, onClick: () -> Unit) {
    val fg = LocalFocusGatePalette.current
    val tone = statusTone(evidence.severity)
    val interaction = remember { MutableInteractionSource() }
    val held by interaction.collectIsPressedAsState()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 82.dp).graphicsLayer { scaleX = if (held) .985f else 1f; scaleY = scaleX }
            .clip(RoundedCornerShape(27.dp)).background(profileSurfaceV61(fg, if (selected) .92f else .72f))
            .border(1.dp, tone.copy(alpha = if (selected) .62f else .24f), RoundedCornerShape(27.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(14.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        SystemGlyph(evidence.kind, tone, if (held) 1f else 0f, Modifier.size(43.dp))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(statusEvidenceTitle(evidence, stage), color = fg.text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(3.dp))
            Text(evidence.detail, color = fg.textMuted, style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold, lineHeight = 17.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(evidence.value, color = tone, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun AppTraceRow(trace: NarrativeAppTrace, stage: NarrativeStage) {
    val fg = LocalFocusGatePalette.current
    val truthRevealed = stage == NarrativeStage.ASSIMILATION
    val traceTone = if (truthRevealed) fg.danger else profileAccentV61(fg)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(23.dp))
            .background(profileGlassV61(fg, .34f)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).clip(CircleShape).background(traceTone.copy(alpha=.10f))
            .border(1.dp, traceTone.copy(alpha=.22f), CircleShape), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(24.dp)) {
                if (truthRevealed) {
                    drawCircle(traceTone, 3.dp.toPx(), center)
                    repeat(4){i->val a=i*PI.toFloat()/2;drawLine(traceTone.copy(alpha=.65f),center,
                        Offset(center.x+cos(a)*size.width*.42f,center.y+sin(a)*size.height*.42f),1.dp.toPx(),StrokeCap.Round)}
                } else {
                    drawRoundRect(traceTone.copy(alpha=.78f),Offset(size.width*.20f,size.height*.18f),Size(size.width*.60f,size.height*.64f),CornerRadius(5.dp.toPx()),style=Stroke(1.2.dp.toPx()))
                    drawCircle(traceTone,1.5.dp.toPx(),Offset(size.width*.38f,size.height*.38f))
                    drawLine(traceTone.copy(alpha=.72f),Offset(size.width*.30f,size.height*.65f),Offset(size.width*.70f,size.height*.65f),1.dp.toPx(),StrokeCap.Round)
                }
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(trace.label, color=fg.text, style=MaterialTheme.typography.labelLarge, fontWeight=FontWeight.Black, maxLines=1)
            Text(trace.category, color=fg.textMuted, style=MaterialTheme.typography.labelSmall, fontWeight=FontWeight.Bold)
        }
        Text("${trace.minutes}m · ${trace.openings}×", color=traceTone, style=MaterialTheme.typography.labelMedium, fontWeight=FontWeight.Black)
    }
}

@Composable
private fun UsageAccessInstrument(onClick: () -> Unit) {
    val fg = LocalFocusGatePalette.current
    val interaction = remember { MutableInteractionSource() }
    val held by interaction.collectIsPressedAsState()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(fg.warning.copy(alpha=.10f))
            .border(1.dp,fg.warning.copy(alpha=.34f),RoundedCornerShape(28.dp))
            .clickable(interactionSource=interaction,indication=null,onClick=onClick).padding(16.dp),
        verticalAlignment=Alignment.CenterVertically
    ) {
        SystemGlyph("attention",fg.warning,if(held)1f else 0f,Modifier.size(42.dp))
        Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){
            Text("Completar observación",color=fg.text,fontWeight=FontWeight.Black)
            Text("Concede Usage Access para medir duración y ritmo. Los datos permanecen en este dispositivo.",color=fg.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DeveloperBodyLaboratory(selectedStage: Int, selectStage: (Int) -> Unit) {
    val fg = LocalFocusGatePalette.current
    val haptic = LocalHapticFeedback.current
    val labels = listOf("REAL", "0", "1", "2", "3", "4", "5")
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(profileSurfaceV61(fg, .66f))
            .border(1.dp, profileAccentV61(fg).copy(alpha = .24f), RoundedCornerShape(28.dp))
            .padding(14.dp)
    ) {
        Text(
            "LABORATORIO CORPORAL",
            color = profileAccentV61(fg),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp
        )
        Text(
            "Previsualiza postura y examen sin alterar tu historial real.",
            color = fg.textMuted,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            labels.forEachIndexed { index, label ->
                val value = index - 1
                val active = selectedStage == value
                Box(
                    Modifier.height(40.dp)
                        .widthIn(min = if (index == 0) 62.dp else 44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) profileAccentV61(fg).copy(alpha = .18f) else fg.surfaceGlass)
                        .border(1.dp, if (active) profileAccentV61(fg).copy(alpha = .56f) else fg.border, RoundedCornerShape(16.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectStage(value)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        color = if (active) profileAccentV61(fg) else fg.textMuted,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun EvidenceAutopsyDialog(evidence: NarrativeEvidence, snapshot: NarrativeSnapshot, stage: NarrativeStage, close: () -> Unit) {
    val fg=LocalFocusGatePalette.current
    val tone=statusTone(evidence.severity)
    val haptic=LocalHapticFeedback.current
    val panelInteraction=remember { MutableInteractionSource() }
    Box(Modifier.fillMaxSize().background(fg.bg0.copy(alpha=.84f)).clickable(onClick=close),contentAlignment=Alignment.Center){
        Column(Modifier.fillMaxWidth().padding(horizontal=24.dp).clip(RoundedCornerShape(38.dp))
            .background(Brush.verticalGradient(listOf(profileSurfaceV61(fg,.98f),fg.bg1)))
            .border(1.dp,statusTone(evidence.severity).copy(alpha=.54f),RoundedCornerShape(38.dp))
            .clickable(interactionSource=panelInteraction,indication=null){}.padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally){
            SystemGlyph(evidence.kind,tone,1f,Modifier.size(78.dp))
            Spacer(Modifier.height(14.dp))
            Text(if(stage==NarrativeStage.ASSIMILATION)"AUTOPSIA" else "LECTURA",color=statusTone(evidence.severity),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,letterSpacing=2.sp)
            Text(statusEvidenceTitle(evidence,stage),color=fg.text,style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Black,textAlign=TextAlign.Center)
            Spacer(Modifier.height(10.dp));Text(evidence.detail,color=fg.textMuted,style=MaterialTheme.typography.bodyMedium,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center,lineHeight=21.sp)
            Spacer(Modifier.height(16.dp))
            Text(statusInterpretation(evidence.kind,snapshot.totalMinutes,stage==NarrativeStage.ASSIMILATION),color=fg.text,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.Bold,textAlign=TextAlign.Center,lineHeight=19.sp)
            Spacer(Modifier.height(18.dp))
            Row(Modifier.clip(RoundedCornerShape(21.dp)).background(statusTone(evidence.severity).copy(alpha=.12f))
                .border(1.dp,statusTone(evidence.severity).copy(alpha=.28f),RoundedCornerShape(21.dp))
                .clickable{haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove);close()}.padding(horizontal=22.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
                Canvas(Modifier.size(21.dp)){val sw=2.dp.toPx();drawLine(tone,Offset(size.width*.22f,size.height*.22f),Offset(size.width*.78f,size.height*.78f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.78f,size.height*.22f),Offset(size.width*.22f,size.height*.78f),sw,StrokeCap.Round)}
                Spacer(Modifier.width(9.dp));Text(if(stage==NarrativeStage.ASSIMILATION)"Cerrar tejido" else "Cerrar lectura",color=statusTone(evidence.severity),fontWeight=FontWeight.Black)
            }
        }
    }
}

@Composable
private fun StatusEnvironmentalInfection(stage: NarrativeStage, mode: NarrativeMode, modifier: Modifier) {
    if(mode==NarrativeMode.OFF||stage==NarrativeStage.INTACT)return
    val fg=LocalFocusGatePalette.current
    if(fg.id==FocusGateThemeId.SAKURA_WASHI)return
    val life=rememberInfiniteTransition(label="status-environment-life")
    val phase by life.animateFloat(0f,(PI*2).toFloat(),infiniteRepeatable(tween(11000,easing=LinearEasing)),label="status-environment-phase")
    val level=if(mode==NarrativeMode.VEILED)stage.index.coerceAtMost(2) else stage.index
    Canvas(modifier){
        val infection=if(fg.id==FocusGateThemeId.EVERFOREST)fg.pass else fg.danger
        repeat(level*3){i->
            val x=size.width*((i*37%101)/100f)
            val y=size.height*(.08f+(i*61%83)/100f*.84f)
            val drift=Offset(sin(phase*(.12f+i*.004f)+i)*13.dp.toPx(),cos(phase*(.09f+i*.006f)+i*1.8f)*17.dp.toPx())
            drawCircle(infection.copy(alpha=.05f+.025f*level),(.8f+i%3*.5f).dp.toPx(),Offset(x,y)+drift)
        }
        if(level>=4){
            repeat(3){i->
                val y=size.height*(.34f+i*.19f)+sin(phase*.13f+i)*8.dp.toPx()
                drawLine(infection.copy(alpha=.08f),Offset(size.width*.05f,y),Offset(size.width*(.28f+i*.27f),y+cos(phase*.17f+i)*5.dp.toPx()),(1+i*.25f).dp.toPx(),StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun StatusSectionHeading(title:String,subtitle:String){val fg=LocalFocusGatePalette.current;Column(Modifier.padding(horizontal=4.dp)){Text(title,color=profileAccentV61(fg),style=MaterialTheme.typography.labelSmall,fontWeight=FontWeight.Black,letterSpacing=1.15.sp);Text(subtitle,color=fg.textMuted,style=MaterialTheme.typography.bodySmall,fontWeight=FontWeight.SemiBold)}}

@Composable private fun statusTone(value:Int):Color{val fg=LocalFocusGatePalette.current;return when(value){in 0..20->fg.success;in 21..46->fg.warning;else->fg.danger}}

@Composable
private fun statusIntegrityTone(value: Int): Color {
    val fg = LocalFocusGatePalette.current
    return when (value.coerceIn(0, 100)) {
        in 71..100 -> fg.success
        in 36..70 -> fg.warning
        else -> fg.danger
    }
}
