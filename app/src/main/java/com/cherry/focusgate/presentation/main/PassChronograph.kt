package com.cherry.focusgate.presentation.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cherry.focusgate.FocusGateThemeId
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.core.model.PassBudget
import com.cherry.focusgate.core.model.dialMaximumMinutes
import com.cherry.focusgate.core.enforcement.SchedulePolicy
import com.cherry.focusgate.presentation.profile.profileAccentV61
import com.cherry.focusgate.presentation.profile.profileGlassV61
import com.cherry.focusgate.presentation.profile.profileSurfaceV61
import com.cherry.focusgate.presentation.theme.drawHankoSeal
import com.cherry.focusgate.presentation.theme.drawSakuraBlossom
import com.cherry.focusgate.presentation.theme.drawWashiFibers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.cherry.focusgate.core.model.atTime
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun PassChronographPanel(
    budget: PassBudget,
    selectedMinutes: Int,
    untilCutoff: Boolean,
    enabled: Boolean,
    onMinutesChange: (Int) -> Unit,
    onUntilCutoffChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSeal: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val tone = profileAccentV61(fg)
    val minimum = budget.minimumMinutes.coerceAtLeast(5)
    val step = budget.stepMinutes.coerceAtLeast(1)
    val initialLocalNow = System.currentTimeMillis() / 1000L
    val serverClockOffset = remember(budget.serverNow) {
        if (budget.serverNow > 0L) budget.serverNow - initialLocalNow else 0L
    }
    var nowEpochSeconds by remember {
        androidx.compose.runtime.mutableLongStateOf(initialLocalNow + serverClockOffset)
    }
    LaunchedEffect(serverClockOffset) {
        while (true) {
            nowEpochSeconds = System.currentTimeMillis() / 1000L + serverClockOffset
            delay(15_000L)
        }
    }
    val effectiveBudget = budget.atTime(nowEpochSeconds)
    val realMaximum = effectiveBudget.normalMaxMinutes
    val enabledNow = enabled && effectiveBudget.available
    val cutoffLabel = remember(budget.cutoffAt) {
        if (budget.cutoffAt > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
                timeZone = TimeZone.getTimeZone(SchedulePolicy.TIME_ZONE)
            }.format(Date(budget.cutoffAt * 1000L))
        } else "22:30"
    }
    LaunchedEffect(realMaximum) {
        if (realMaximum >= minimum && selectedMinutes > realMaximum) {
            onMinutesChange(realMaximum)
        }
    }
    var confirmLongSeal by remember { mutableStateOf(false) }

    LaunchedEffect(budget.unlimited) {
        if (!budget.unlimited) {
            confirmLongSeal = false
            onUntilCutoffChange(false)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(tween(620, easing = FastOutSlowInEasing)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChronographBackButton(onBack)
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PASS CHRONOGRAPH",
                    color = tone,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.45.sp
                )
                Text(
                    text = "Calibra tu tiempo consciente",
                    color = fg.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.size(42.dp))
        }

        Spacer(Modifier.height(16.dp))

        PassBudgetRibbon(effectiveBudget)

        Spacer(Modifier.height(16.dp))

        ChronographDial(
            budget = effectiveBudget,
            selectedMinutes = selectedMinutes,
            enabled = enabledNow && !untilCutoff,
            onMinutesChange = onMinutesChange
        )

        Spacer(Modifier.height(14.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChronographStepButton(
                add = false,
                enabled = enabledNow && !untilCutoff && selectedMinutes > minimum,
                onClick = { onMinutesChange((selectedMinutes - step).coerceAtLeast(minimum)) }
            )
            Text(
                text = if (untilCutoff) "Hasta las $cutoffLabel" else formatPassMinutes(selectedMinutes),
                color = if (untilCutoff) fg.warning else fg.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(132.dp)
            )
            ChronographStepButton(
                add = true,
                enabled = enabledNow && !untilCutoff && selectedMinutes < realMaximum,
                onClick = { onMinutesChange((selectedMinutes + step).coerceAtMost(realMaximum)) }
            )
        }

        if (effectiveBudget.untilCutoffAllowed && effectiveBudget.available) {
            Spacer(Modifier.height(14.dp))
            WeekendSealInstrument(
                cutoffLabel = cutoffLabel,
                selected = untilCutoff,
                confirming = confirmLongSeal,
                onChoose = { confirmLongSeal = true },
                onConfirm = {
                    confirmLongSeal = false
                    onUntilCutoffChange(true)
                },
                onCancel = {
                    confirmLongSeal = false
                    onUntilCutoffChange(false)
                }
            )
        }

        Spacer(Modifier.height(18.dp))

        ChronographSealButton(
            label = when {
                untilCutoff -> "Sellar hasta las $cutoffLabel"
                else -> "Sellar ${formatPassMinutes(selectedMinutes)}"
            },
            enabled = enabledNow,
            onClick = onSeal
        )
    }
}

@Composable
private fun PassBudgetRibbon(budget: PassBudget) {
    val fg = LocalFocusGatePalette.current
    val tone = profileAccentV61(fg)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(profileGlassV61(fg, .74f), RoundedCornerShape(18.dp))
            .border(1.dp, tone.copy(alpha = .20f), RoundedCornerShape(18.dp))
            .padding(horizontal = 13.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("MÁXIMO SOLICITABLE", color = fg.textSubtle, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.05.sp)
            Text(formatPassMinutes(budget.normalMaxMinutes), color = tone, fontWeight = FontWeight.Black)
            Text("Potencial ganado: ${formatPassMinutes(budget.earnedMaxMinutes)}", color = fg.textMuted, fontSize = 10.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("LLAVES", color = fg.textSubtle, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.05.sp)
            Text(
                when {
                    budget.unlimited -> "∞ · fin de semana"
                    budget.rolloverCredit -> "${budget.creditsRemaining ?: 0} · reserva intacta"
                    else -> "${budget.creditsRemaining ?: 0} de ${budget.creditsTotal ?: 0}"
                },
                color = if (budget.rolloverCredit) fg.success else fg.text,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun ChronographDial(
    budget: PassBudget,
    selectedMinutes: Int,
    enabled: Boolean,
    onMinutesChange: (Int) -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val haptics = LocalHapticFeedback.current
    val maximum = budget.normalMaxMinutes.coerceAtLeast(budget.minimumMinutes)
    val minimum = budget.minimumMinutes.coerceAtLeast(5)
    val step = budget.stepMinutes.coerceAtLeast(1)
    val fullPotential = budget.dialMaximumMinutes
    val selectedFraction = (selectedMinutes.toFloat() / fullPotential).coerceIn(0f, 1f)
    val unlockedFraction = (maximum.toFloat() / fullPotential).coerceIn(0f, 1f)
    val animatedSelected by animateFloatAsState(
        targetValue = selectedFraction,
        animationSpec = spring(dampingRatio = .82f, stiffness = 240f),
        label = "chronograph-hand"
    )
    val idle = rememberInfiniteTransition(label = "chronograph-world")
    val worldPhase by idle.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 7200
                0f at 0 using LinearEasing
                .5f at 1600 using FastOutSlowInEasing
                .5f at 5600 using FastOutSlowInEasing
                1f at 7200 using FastOutSlowInEasing
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "chronograph-world-phase"
    )

    fun updateFromPosition(position: Offset, side: Float) {
        if (!enabled) return
        val center = Offset(side / 2f, side / 2f)
        var degrees = Math.toDegrees(
            atan2((position.y - center.y).toDouble(), (position.x - center.x).toDouble())
        ).toFloat() + 90f
        if (degrees < 0f) degrees += 360f
        val raw = (degrees / 360f * fullPotential).roundToInt()
        val snapped = ((raw.toFloat() / step).roundToInt() * step).coerceIn(minimum, maximum)
        if (snapped != selectedMinutes) {
            val milestone = snapped % 60 == 0 || snapped in setOf(15, 30)
            haptics.performHapticFeedback(
                if (milestone) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
            onMinutesChange(snapped)
        }
    }

    Box(
        modifier = Modifier
            .size(274.dp)
            .semantics {
                contentDescription = "Duración del pass, ${formatPassMinutes(selectedMinutes)}"
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = selectedMinutes.toFloat(),
                    range = minimum.toFloat()..maximum.toFloat(),
                    steps = ((maximum - minimum) / step - 1).coerceAtLeast(0)
                )
                setProgress { value ->
                    val snapped = ((value / step).roundToInt() * step).coerceIn(minimum, maximum)
                    onMinutesChange(snapped)
                    true
                }
            }
            .pointerInput(enabled, minimum, maximum, step, fullPotential) {
                detectTapGestures { updateFromPosition(it, size.width.toFloat()) }
            }
            .pointerInput(enabled, minimum, maximum, step, fullPotential) {
                detectDragGestures(
                    onDragStart = { updateFromPosition(it, size.width.toFloat()) },
                    onDrag = { change, _ -> updateFromPosition(change.position, size.width.toFloat()) }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawChronographWorld(fg.id, fg.bg1, fg.textSubtle, profileAccentV61(fg), worldPhase)
            val inset = 31.dp.toPx()
            val arcRect = Rect(inset, inset, size.width - inset, size.height - inset)
            val stroke = 15.dp.toPx()

            drawArc(
                color = fg.textSubtle.copy(alpha = .12f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcRect.topLeft,
                size = arcRect.size,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(profileAccentV61(fg).copy(alpha = .45f), fg.success, profileAccentV61(fg))
                ),
                startAngle = -90f,
                sweepAngle = unlockedFraction * 360f,
                useCenter = false,
                topLeft = arcRect.topLeft,
                size = arcRect.size,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = profileAccentV61(fg).copy(alpha = .22f),
                startAngle = -90f,
                sweepAngle = animatedSelected * 360f,
                useCenter = true,
                topLeft = arcRect.topLeft,
                size = arcRect.size
            )

            val radius = arcRect.width / 2f
            val center = arcRect.center
            val handAngle = animatedSelected * (PI * 2f) - PI / 2f
            val handEnd = Offset(
                center.x + cos(handAngle).toFloat() * radius,
                center.y + sin(handAngle).toFloat() * radius
            )
            drawLine(profileAccentV61(fg), center, handEnd, 4.dp.toPx(), StrokeCap.Round)
            drawCircle(fg.surfaceHigh, 13.dp.toPx(), center)
            drawCircle(profileAccentV61(fg), 7.dp.toPx(), center)
            drawCircle(profileAccentV61(fg), 10.dp.toPx(), handEnd)
            drawCircle(fg.surfaceHigh, 4.dp.toPx(), handEnd)

            for (minute in 0..fullPotential step 15) {
                val fraction = minute.toFloat() / fullPotential
                val angle = fraction * PI * 2f - PI / 2f
                val outer = radius + 21.dp.toPx()
                val inner = outer - if (minute % 60 == 0) 10.dp.toPx() else 6.dp.toPx()
                val p1 = Offset(center.x + cos(angle).toFloat() * inner, center.y + sin(angle).toFloat() * inner)
                val p2 = Offset(center.x + cos(angle).toFloat() * outer, center.y + sin(angle).toFloat() * outer)
                drawLine(
                    if (fraction <= unlockedFraction) profileAccentV61(fg) else fg.textSubtle.copy(alpha = .32f),
                    p1,
                    p2,
                    if (minute % 60 == 0) 2.4.dp.toPx() else 1.2.dp.toPx(),
                    StrokeCap.Round
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (budget.unavailableReason == "night_restriction") "CERRADO" else formatPassMinutes(selectedMinutes),
                color = fg.text,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black
            )
            Text(
                text = if (budget.unavailableReason == "night_restriction") {
                    "PASES CERRADOS 22:00–06:00"
                } else "DE ${formatPassMinutes(maximum)} GANADOS",
                color = profileAccentV61(fg),
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = .85.sp
            )
        }
    }
}

private fun DrawScope.drawChronographWorld(
    theme: FocusGateThemeId,
    background: Color,
    subtle: Color,
    accent: Color,
    phase: Float
) {
    drawCircle(
        brush = Brush.radialGradient(listOf(accent.copy(alpha = .16f), background.copy(alpha = .60f))),
        radius = size.minDimension * .49f
    )
    when (theme) {
        FocusGateThemeId.NIGHTCORE -> {
            val stars = listOf(.20f to .31f, .74f to .22f, .82f to .64f, .28f to .77f, .55f to .13f)
            stars.forEachIndexed { index, point ->
                val pulse = .35f + .55f * ((sin((phase * PI * 2 + index).toDouble()) + 1) / 2).toFloat()
                drawCircle(accent.copy(alpha = pulse), (1.4f + index % 2).dp.toPx(), Offset(size.width * point.first, size.height * point.second))
            }
            drawArc(accent.copy(alpha = .22f), 205f, 92f, false, Offset(size.width*.12f,size.height*.18f), Size(size.width*.76f,size.height*.58f), style=Stroke(1.dp.toPx()))
        }
        FocusGateThemeId.NORD_DARK -> {
            val crystal = Path().apply {
                moveTo(size.width*.50f,size.height*.04f); lineTo(size.width*.69f,size.height*.18f)
                lineTo(size.width*.63f,size.height*.35f); lineTo(size.width*.50f,size.height*.28f)
                lineTo(size.width*.37f,size.height*.35f); lineTo(size.width*.31f,size.height*.18f); close()
            }
            drawPath(crystal, accent.copy(alpha=.13f)); drawPath(crystal, accent.copy(alpha=.36f), style=Stroke(1.2.dp.toPx()))
            val auroraPulse = ((sin((phase * PI * 2).toDouble()) + 1.0) * .5).toFloat()
            drawArc(accent.copy(alpha=.13f + auroraPulse*.10f),188f,164f,false,Offset(size.width*.08f,size.height*.52f),Size(size.width*.84f,size.height*.34f),style=Stroke(5.dp.toPx(),cap=StrokeCap.Round))
        }
        FocusGateThemeId.NORD_LIGHT -> {
            repeat(9) { index ->
                val x = size.width * ((index * .113f + .08f) % 1f)
                val y = size.height * ((index * .173f + .08f) % 1f) +
                    sin((phase * PI * 2 + index * .71).toDouble()).toFloat() * 7.dp.toPx()
                drawCircle(Color.White.copy(alpha=.38f), (1.2f + index%3*.55f).dp.toPx(), Offset(x,y))
            }
            drawArc(subtle.copy(alpha=.18f),198f,144f,false,Offset(size.width*.10f,size.height*.57f),Size(size.width*.80f,size.height*.28f),style=Stroke(4.dp.toPx()))
        }
        FocusGateThemeId.EVERFOREST -> {
            repeat(4) { ring ->
                drawCircle(accent.copy(alpha=.08f + ring*.025f), size.minDimension*(.28f+ring*.055f), style=Stroke((1+ring*.35f).dp.toPx()))
            }
            val fireflies = listOf(.17f to .29f, .78f to .25f, .85f to .67f, .23f to .74f, .63f to .12f, .39f to .87f)
            fireflies.forEachIndexed { index, anchor ->
                val t = phase * PI.toFloat() * 2f + index * .83f
                val x = size.width * anchor.first + sin(t) * 9.dp.toPx()
                val y = size.height * anchor.second + cos(t * 2f + index * .37f) * 7.dp.toPx()
                drawCircle(Color(0xFFF5E6A8).copy(alpha=.16f), 7.dp.toPx(), Offset(x,y))
                drawCircle(Color(0xFFFFF0A8).copy(alpha=.76f), 1.9.dp.toPx(), Offset(x,y))
            }
            drawArc(accent.copy(alpha=.30f),112f,118f,false,Offset(size.width*.09f,size.height*.10f),Size(size.width*.82f,size.height*.82f),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
        }
        FocusGateThemeId.SAKURA_WASHI -> {
            drawWashiFibers(subtle, count = 22, alpha = .18f)
            val branch = Path().apply {
                moveTo(size.width * .95f, size.height * .13f)
                cubicTo(size.width * .76f, size.height * .20f, size.width * .72f, size.height * .38f, size.width * .55f, size.height * .43f)
            }
            drawPath(branch, subtle.copy(alpha = .35f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            drawSakuraBlossom(Offset(size.width * .76f, size.height * .24f), size.minDimension * .055f, accent, Color(0xFFA76D2F), phase * 18f, .72f)
            drawHankoSeal(Offset(size.width * .15f, size.height * .66f), size.minDimension * .14f, Color(0xFFAA513F), .62f)
        }
    }
}

@Composable
private fun WeekendSealInstrument(
    cutoffLabel: String,
    selected: Boolean,
    confirming: Boolean,
    onChoose: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val fg = LocalFocusGatePalette.current
    val interaction = remember { MutableInteractionSource() }
    val held by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = if (held) 1.012f else 1f; scaleY = scaleX }
            .background(profileSurfaceV61(fg, .88f), RoundedCornerShape(22.dp))
            .border(1.dp, (if (selected) fg.warning else profileAccentV61(fg)).copy(alpha=.34f), RoundedCornerShape(22.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onChoose)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeekendSealGlyph(selected || confirming)
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Hasta las $cutoffLabel de hoy", color=fg.text, fontWeight=FontWeight.Black)
                Text("Apertura excepcional · requiere confirmación", color=fg.textMuted, style=MaterialTheme.typography.bodySmall, fontWeight=FontWeight.Bold)
            }
        }
        AnimatedVisibility(
            visible = confirming,
            enter = fadeIn(tween(380)) + expandVertically(tween(480)),
            exit = fadeOut(tween(260)) + shrinkVertically(tween(360))
        ) {
            Row(Modifier.fillMaxWidth().padding(top=13.dp), horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                MiniDecisionButton("Volver", false, Modifier.weight(1f), onCancel)
                MiniDecisionButton("Confirmar sello largo", true, Modifier.weight(1.55f), onConfirm)
            }
        }
    }
}

@Composable
private fun WeekendSealGlyph(active: Boolean) {
    val fg = LocalFocusGatePalette.current
    val turn by animateFloatAsState(if(active) 1f else 0f, tween(540, easing=FastOutSlowInEasing), label="weekend-seal")
    Canvas(Modifier.size(38.dp)) {
        val c=center; val r=size.minDimension*.37f
        drawCircle(fg.warning.copy(alpha=.12f + turn*.12f),r*1.2f,c)
        drawArc(fg.warning,-90f,250f+turn*80f,false,Offset(c.x-r,c.y-r),Size(r*2,r*2),style=Stroke(2.dp.toPx(),cap=StrokeCap.Round))
        drawLine(fg.warning,c,Offset(c.x+cos((-PI/2+turn*PI*1.45).toFloat())*r*.72f,c.y+sin((-PI/2+turn*PI*1.45).toFloat())*r*.72f),2.2.dp.toPx(),StrokeCap.Round)
        drawCircle(fg.warning,3.dp.toPx(),c)
    }
}

@Composable
private fun MiniDecisionButton(label:String, primary:Boolean, modifier:Modifier,onClick:()->Unit){
    val fg=LocalFocusGatePalette.current; val tone=if(primary)fg.warning else fg.textMuted
    Box(modifier.height(42.dp).background(tone.copy(alpha=.10f),RoundedCornerShape(15.dp)).border(1.dp,tone.copy(alpha=.28f),RoundedCornerShape(15.dp)).clickable(onClick=onClick),contentAlignment=Alignment.Center){Text(label,color=tone,fontWeight=FontWeight.Black,fontSize=11.sp,textAlign=TextAlign.Center)}
}

@Composable
private fun ChronographStepButton(add:Boolean,enabled:Boolean,onClick:()->Unit){
    val fg=LocalFocusGatePalette.current; val interaction=remember{MutableInteractionSource()}; val held by interaction.collectIsPressedAsState()
    Box(Modifier.size(48.dp).graphicsLayer{scaleX=if(held)1.10f else 1f;scaleY=scaleX}.background(profileGlassV61(fg,.82f),CircleShape).border(1.dp,profileAccentV61(fg).copy(alpha=if(enabled).38f else .12f),CircleShape).clickable(enabled=enabled,interactionSource=interaction,indication=null,onClick=onClick).semantics{contentDescription=if(add)"Aumentar cinco minutos" else "Reducir cinco minutos"},contentAlignment=Alignment.Center){Canvas(Modifier.size(20.dp)){drawLine(if(enabled)profileAccentV61(fg) else fg.textSubtle,Offset(size.width*.18f,size.height*.5f),Offset(size.width*.82f,size.height*.5f),2.2.dp.toPx(),StrokeCap.Round);if(add)drawLine(if(enabled)profileAccentV61(fg) else fg.textSubtle,Offset(size.width*.5f,size.height*.18f),Offset(size.width*.5f,size.height*.82f),2.2.dp.toPx(),StrokeCap.Round)}}
}

@Composable
private fun ChronographBackButton(onClick:()->Unit){
    val fg=LocalFocusGatePalette.current; val interaction=remember{MutableInteractionSource()}; val held by interaction.collectIsPressedAsState()
    Box(Modifier.size(42.dp).graphicsLayer{translationX=if(held)-4f else 0f}.background(profileGlassV61(fg,.76f),CircleShape).border(1.dp,profileAccentV61(fg).copy(alpha=.28f),CircleShape).clickable(interactionSource=interaction,indication=null,onClick=onClick).semantics{contentDescription="Volver al pass"},contentAlignment=Alignment.Center){Canvas(Modifier.size(20.dp)){val tone=profileAccentV61(fg);drawLine(tone,Offset(size.width*.78f,size.height*.5f),Offset(size.width*.23f,size.height*.5f),2.2.dp.toPx(),StrokeCap.Round);drawLine(tone,Offset(size.width*.23f,size.height*.5f),Offset(size.width*.48f,size.height*.25f),2.2.dp.toPx(),StrokeCap.Round);drawLine(tone,Offset(size.width*.23f,size.height*.5f),Offset(size.width*.48f,size.height*.75f),2.2.dp.toPx(),StrokeCap.Round)}}
}

@Composable
private fun ChronographSealButton(label:String,enabled:Boolean,onClick:()->Unit){
    val fg=LocalFocusGatePalette.current; val tone=profileAccentV61(fg); val interaction=remember{MutableInteractionSource()}; val held by interaction.collectIsPressedAsState(); val breathe by rememberInfiniteTransition(label="seal-breathe").animateFloat(.18f,.48f,infiniteRepeatable(tween(1900,easing=FastOutSlowInEasing),RepeatMode.Reverse),label="seal-light")
    Row(Modifier.fillMaxWidth().height(64.dp).graphicsLayer{scaleX=if(held)1.018f else 1f;scaleY=if(held).97f else 1f}.background(Brush.horizontalGradient(listOf(tone.copy(alpha=.22f+breathe*.18f),fg.surfaceHigh,tone.copy(alpha=.14f))),RoundedCornerShape(22.dp)).border(1.dp,tone.copy(alpha=if(enabled).42f else .14f),RoundedCornerShape(22.dp)).clickable(enabled=enabled,interactionSource=interaction,indication=null,onClick=onClick).padding(horizontal=9.dp),verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(48.dp).background(tone.copy(alpha=.13f),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){Canvas(Modifier.size(28.dp)){val sw=2.dp.toPx();drawCircle(tone,size.width*.34f,style=Stroke(sw));drawLine(tone,Offset(size.width*.5f,size.height*.16f),Offset(size.width*.5f,size.height*.84f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.29f,size.height*.64f),Offset(size.width*.5f,size.height*.84f),sw,StrokeCap.Round);drawLine(tone,Offset(size.width*.71f,size.height*.64f),Offset(size.width*.5f,size.height*.84f),sw,StrokeCap.Round)}};Spacer(Modifier.width(12.dp));Column{Text(label,color=if(enabled)fg.text else fg.textSubtle,fontWeight=FontWeight.Black,style=MaterialTheme.typography.titleSmall);Text("Confirma intención · consume una llave",color=fg.textMuted,fontSize=10.sp,fontWeight=FontWeight.Bold)}}
}

private fun formatPassMinutes(minutes:Int):String=when{minutes<=0->"—";minutes%60==0->"${minutes/60} h";minutes>60->"${minutes/60} h ${minutes%60} min";else->"$minutes min"}
