package com.cherry.focusgate.presentation.status

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.cherry.focusgate.FocusGateThemeId
import com.cherry.focusgate.LocalFocusGatePalette
import com.cherry.focusgate.narrative.NarrativeSnapshot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

internal data class FigureMotion(
    val distress: Float,
    val tremor: Float,
    val spasm: Float,
    val neckBreak: Float,
    val drift: Float,
    val violence: Float
)

internal data class FigureMotionFrame(
    val globalX: Float,
    val globalY: Float,
    val torsoRotation: Float,
    val headRotation: Float,
    val headShiftX: Float,
    val headShiftY: Float,
    val shoulderKick: Float,
    val impulse: Float
)

internal data class XrayProfile(
    val anomaly: Float,
    val colonies: Float,
    val parasites: Float,
    val deformation: Float
)

internal val FigureSkinColor = Color(0xFFD8DEE9)
internal val FigureSkinEdgeColor = Color(0xFF91A7C0)

internal fun figureMotion(integrity: Int, stage: Int): FigureMotion {
    val ceiling = when (stage.coerceIn(0, 5)) {
        0 -> 0f
        1 -> .29f
        2 -> .46f
        3 -> .64f
        4 -> .82f
        else -> 1f
    }
    val distress = (1f - integrity.coerceIn(0, 100) / 100f).coerceAtMost(ceiling)
    fun ramp(start: Float, end: Float) = ((distress - start) / (end - start)).coerceIn(0f, 1f)
    return FigureMotion(
        distress = distress,
        tremor = ramp(.08f, .56f),
        spasm = ramp(.22f, .74f),
        neckBreak = ramp(.58f, .91f),
        drift = ramp(.08f, .60f),
        violence = ramp(.36f, .90f)
    )
}

internal fun xrayProfile(integrity: Int, stage: Int): XrayProfile {
    val distress = figureMotion(integrity, stage).distress
    fun ramp(start: Float, end: Float) = ((distress - start) / (end - start)).coerceIn(0f, 1f)
    return XrayProfile(
        anomaly = ramp(.14f, .62f),
        colonies = ramp(.40f, .80f),
        parasites = if (stage >= 5) ramp(.70f, .94f) else 0f,
        deformation = ramp(.52f, .90f)
    )
}

internal fun figureMotionFrame(phase: Float, motion: FigureMotion): FigureMotionFrame {
    fun spike(frequency: Float, offset: Float, threshold: Float): Float {
        val wave = abs(sin(phase * frequency + offset))
        val normalized = ((wave - threshold) / (1f - threshold)).coerceIn(0f, 1f)
        return normalized * normalized
    }
    val burstA = spike(5f, .37f, .88f)
    val burstB = spike(9f, 1.71f, .91f)
    val burstC = spike(13f, 2.43f, .93f)
    val signedA = sin(phase * 17f + .61f) * burstA
    val signedB = sin(phase * 23f + 1.37f) * burstB
    val signedC = sin(phase * 29f + 2.11f) * burstC
    return FigureMotionFrame(
        globalX = sin(phase) * motion.drift * .004f + signedA * motion.tremor * .016f + signedB * motion.violence * .034f,
        globalY = cos(phase) * motion.drift * .002f + signedC * motion.tremor * .012f + burstB * motion.violence * .018f,
        torsoRotation = sin(phase) * motion.drift * 1.8f + signedB * motion.spasm * 8f + signedC * motion.violence * 12f,
        headRotation = sin(phase) * (1.1f + motion.drift * 2.8f) + motion.neckBreak * 15f +
            signedA * motion.spasm * 24f + signedC * motion.violence * 31f,
        headShiftX = motion.neckBreak * .042f + signedA * motion.spasm * .025f + signedB * motion.violence * .040f,
        headShiftY = motion.neckBreak * .018f + burstC * motion.violence * .026f,
        shoulderKick = signedB * motion.spasm * .045f + signedC * motion.violence * .075f,
        impulse = maxOf(burstA, burstB, burstC)
    )
}

internal fun dampedOscillation(phase: Float, center: Float): Float {
    val cycle = (PI * 2f).toFloat()
    val age = ((phase - center) % cycle + cycle) % cycle
    if (age > 2.3f) return 0f
    return exp(-age * 1.7f) * sin(age * 11f)
}

internal fun earringAngle(
    side: Float,
    phase: Float,
    motion: FigureMotion,
    frame: FigureMotionFrame
): Float {
    val residualSwing =
        dampedOscillation(phase, .37f) * motion.spasm * 24f +
            dampedOscillation(phase, 2.43f) * motion.violence * 42f +
            dampedOscillation(phase, 4.71f) * motion.violence * 36f
    val erraticLag =
        sin(phase * 19f + .61f) * frame.impulse * motion.spasm * 28f +
            sin(phase * 31f + 1.37f) * frame.impulse * motion.violence * 46f
    return side * 3f - frame.headRotation * 1.12f - frame.torsoRotation * .28f +
        sin(phase * 2f - side * .45f) * (2f + motion.drift * 5f) +
        residualSwing + erraticLag
}

@Composable
internal fun StatusFigure(
    snapshot: NarrativeSnapshot,
    stage: Int,
    examining: Boolean,
    reaction: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val fg = LocalFocusGatePalette.current
    val life = rememberInfiniteTransition(label = if (compact) "figure-gate-life" else "figure-status-life")
    val phase by life.animateFloat(
        0f,
        (PI * 2).toFloat(),
        infiniteRepeatable(tween(10_400, easing = LinearEasing)),
        label = "figure-motion-phase"
    )
    val examination by animateFloatAsState(
        if (examining) 1f else 0f,
        tween(720, easing = FastOutSlowInEasing),
        label = "figure-xray-reveal"
    )
    val hair = if (fg.isLight) fg.shadow.copy(alpha = .94f) else fg.surfaceHigh
    val damage = if (fg.id == FocusGateThemeId.NORD_LIGHT) fg.warning else fg.danger
    Canvas(modifier) {
        drawFigure(
            phase = phase,
            reaction = reaction,
            examination = examination,
            motion = figureMotion(snapshot.integrity, stage),
            xray = xrayProfile(snapshot.integrity, stage),
            compact = compact,
            skin = FigureSkinColor,
            skinShade = FigureSkinEdgeColor,
            hair = hair,
            hairShade = fg.bg0.copy(alpha = if (fg.isLight) .84f else .96f),
            hairLight = if (fg.isLight) fg.textSubtle.copy(alpha = .60f) else fg.borderStrong.copy(alpha = .72f),
            gold = Color(0xFFE6AB18),
            damage = damage,
            xrayColor = fg.accent
        )
    }
}

private fun DrawScope.drawFigure(
    phase: Float,
    reaction: Float,
    examination: Float,
    motion: FigureMotion,
    xray: XrayProfile,
    compact: Boolean,
    skin: Color,
    skinShade: Color,
    hair: Color,
    hairShade: Color,
    hairLight: Color,
    gold: Color,
    damage: Color,
    xrayColor: Color
) {
    val u = size.minDimension
    val cx = size.width * .50f
    val frame = figureMotionFrame(phase, motion)
    val globalX = frame.globalX * u + reaction * u * .012f
    val globalY = frame.globalY * u
    val torsoTop = size.height * (if (compact) .625f else .60f)
    val torsoBottom = size.height * .99f
    val shoulderHalf = u * (if (compact) .220f else .235f)
    val shoulderDrop = u * (.085f + abs(frame.shoulderKick))
    val neckBase = Offset(cx, torsoTop + u * .018f)
    val head = Offset(
        cx + frame.headShiftX * u,
        size.height * (if (compact) .39f else .36f) + sin(phase) * u * .006f + frame.headShiftY * u
    )
    val rx = u * (if (compact) .235f else .245f)
    val ry = u * (if (compact) .255f else .265f)
    val bodyAlpha = figureBodyAlpha(examination)
    val hairAlpha = 1f - examination * .60f

    withTransform({ translate(globalX, globalY) }) {
        // Correct depth: rear hair, clothing, neck/head, then front locks.
        withTransform({ rotate(frame.headRotation, neckBase) }) {
            drawPath(
                backHair(head, rx, ry),
                Brush.verticalGradient(listOf(
                    hairLight.copy(alpha = hairLight.alpha * hairAlpha),
                    hair.copy(alpha = hair.alpha * hairAlpha),
                    hairShade.copy(alpha = hairShade.alpha * hairAlpha)
                ))
            )
        }

        withTransform({ rotate(frame.torsoRotation, Offset(cx, torsoBottom)) }) {
            val torso = droppedShoulderTorso(cx, torsoTop, torsoBottom, shoulderHalf, shoulderDrop)
            // Solid while closed, translucent with the rest of the body in xray.
            drawPath(torso, skin.copy(alpha = .97f * bodyAlpha))
        }

        withTransform({ rotate(frame.headRotation, neckBase) }) {
            val neck = Path().apply {
                moveTo(neckBase.x - u * .050f, neckBase.y)
                lineTo(neckBase.x + u * .050f, neckBase.y)
                lineTo(head.x + rx * .17f, head.y + ry * .68f)
                lineTo(head.x - rx * .17f, head.y + ry * .68f)
                close()
            }
            drawPath(neck, skin.copy(alpha = .90f * bodyAlpha))
            drawPath(neck, damage.copy(alpha = motion.neckBreak * .38f * bodyAlpha), style = Stroke((.7f + motion.neckBreak).dp.toPx()))

            val leftEar = Offset(head.x - rx * .70f, head.y + ry * .10f)
            val rightEar = Offset(head.x + rx * .70f, head.y + ry * .10f)
            drawPath(earShape(leftEar, rx, ry, -1f), skin.copy(alpha = .94f * bodyAlpha))
            drawPath(earShape(rightEar, rx, ry, 1f), skin.copy(alpha = .94f * bodyAlpha))

            val face = balancedFace(head, rx * .78f, ry * .80f)
            drawPath(face, skin.copy(alpha = .97f * bodyAlpha))
            drawPath(face, skinShade.copy(alpha = .18f * bodyAlpha), style = Stroke(.65.dp.toPx(), join = StrokeJoin.Round))

            // The face stays blank; posture carries every emotional cue.
            val frontHair = Brush.linearGradient(listOf(
                hairLight.copy(alpha = hairLight.alpha * hairAlpha),
                hair.copy(alpha = hair.alpha * hairAlpha),
                hairShade.copy(alpha = hairShade.alpha * hairAlpha)
            ))
            drawPath(mainFringe(head, rx, ry), frontHair)
            drawPath(rightTempleLock(head, rx, ry), frontHair)

            val leftAnchor = Offset(leftEar.x + rx * .015f, leftEar.y + ry * .105f)
            val rightAnchor = Offset(rightEar.x - rx * .015f, rightEar.y + ry * .105f)
            drawHoop(leftAnchor, u * .027f, u * .078f, earringAngle(-1f, phase, motion, frame), gold)
            drawHoop(rightAnchor, u * .027f, u * .078f, earringAngle(1f, phase, motion, frame), gold)
        }

        if (examination > .01f) {
            drawXray(
                phase, examination, xray, frame, cx, torsoTop, torsoBottom, shoulderHalf,
                neckBase, head, rx, ry, u, xrayColor, damage
            )
        }
    }
}

internal fun figureBodyAlpha(examination: Float): Float =
    1f - examination.coerceIn(0f, 1f) * .72f

private fun DrawScope.drawXray(
    phase: Float,
    reveal: Float,
    profile: XrayProfile,
    frame: FigureMotionFrame,
    cx: Float,
    torsoTop: Float,
    torsoBottom: Float,
    shoulderHalf: Float,
    neckBase: Offset,
    head: Offset,
    rx: Float,
    ry: Float,
    u: Float,
    bone: Color,
    anomaly: Color
) {
    val boneColor = bone.copy(alpha = .30f + reveal * .58f)
    val faintBone = bone.copy(alpha = .12f + reveal * .30f)
    val infection = anomaly.copy(alpha = reveal)
    val deformX = profile.deformation * u * .028f
    withTransform({ rotate(frame.torsoRotation, Offset(cx, torsoBottom)) }) {
        val spineTop = torsoTop + u * .025f
        val spineBottom = torsoBottom - u * .055f
        val spine = Path().apply {
            moveTo(cx, spineTop)
            cubicTo(cx - deformX, spineTop + u * .12f, cx + deformX * 1.5f, spineBottom - u * .10f, cx + deformX, spineBottom)
        }
        drawPath(spine, boneColor, style = Stroke(2.1.dp.toPx(), cap = StrokeCap.Round))
        repeat(9) { index ->
            val t = index / 8f
            drawCircle(faintBone, u * .009f, Offset(cx + sin(t * PI.toFloat() * 2f) * deformX, spineTop + (spineBottom - spineTop) * t), style = Stroke(.8.dp.toPx()))
        }
        drawLine(boneColor, Offset(cx, spineTop + u * .015f), Offset(cx - shoulderHalf * .72f, torsoTop + u * .105f), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(boneColor, Offset(cx, spineTop + u * .015f), Offset(cx + shoulderHalf * .72f, torsoTop + u * .105f), 1.5.dp.toPx(), StrokeCap.Round)
        repeat(4) { index ->
            val y = torsoTop + u * (.075f + index * .055f)
            val width = u * (.16f - index * .015f)
            fun rib(side: Float) = Path().apply {
                moveTo(cx, y)
                quadraticTo(cx + side * width * .68f, y - u * .008f, cx + side * width, y + u * .038f)
                quadraticTo(cx + side * width * .68f, y + u * .072f, cx, y + u * .050f)
            }
            drawPath(rib(-1f), faintBone, style = Stroke(1.05.dp.toPx(), cap = StrokeCap.Round))
            drawPath(rib(1f), faintBone, style = Stroke(1.05.dp.toPx(), cap = StrokeCap.Round))
        }

        if (profile.anomaly > .01f) repeat(3) { index ->
            val side = if (index % 2 == 0) -1f else 1f
            val start = Offset(cx + side * u * .018f, torsoTop + u * (.105f + index * .065f))
            val filament = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(start.x + side * u * .050f, start.y + u * .015f, start.x - side * u * .018f, start.y + u * .080f, start.x + side * u * (.070f + profile.anomaly * .030f), start.y + u * .115f)
            }
            drawPath(filament, infection.copy(alpha = reveal * (.18f + profile.anomaly * .48f)), style = Stroke((.7f + profile.anomaly).dp.toPx(), cap = StrokeCap.Round))
        }
        if (profile.colonies > .01f) repeat(5) { index ->
            val a = index * 1.71f + phase * .12f
            val node = Offset(cx + cos(a) * u * (.035f + index * .008f), torsoTop + u * (.13f + index * .048f))
            drawCircle(infection.copy(alpha = reveal * (.22f + profile.colonies * .58f)), u * (.007f + profile.colonies * .006f), node)
            drawCircle(infection.copy(alpha = reveal * .38f), u * (.014f + profile.colonies * .007f), node, style = Stroke(.65.dp.toPx()))
        }
        if (profile.parasites > .01f) repeat(2) { index ->
            val side = if (index == 0) -1f else 1f
            val parasite = Path().apply {
                moveTo(cx + side * u * .028f, torsoTop + u * (.17f + index * .07f))
                cubicTo(cx + side * u * .11f, torsoTop + u * (.20f + index * .05f), cx - side * u * .06f, torsoTop + u * (.28f + index * .05f), cx + side * u * .08f, torsoTop + u * (.34f + index * .04f))
            }
            drawPath(parasite, infection.copy(alpha = reveal * (.52f + profile.parasites * .38f)), style = Stroke((1.5f + profile.parasites * 1.5f).dp.toPx(), cap = StrokeCap.Round))
        }
    }

    withTransform({ rotate(frame.headRotation, neckBase) }) {
        drawPath(balancedFace(head, rx * .71f, ry * .73f), boneColor, style = Stroke(1.35.dp.toPx(), join = StrokeJoin.Round))
        drawOval(faintBone, Offset(head.x - rx * .43f, head.y - ry * .52f), Size(rx * .86f, ry * .76f), style = Stroke(.9.dp.toPx()))
        drawLine(boneColor, Offset(head.x - rx * .30f, head.y + ry * .48f), Offset(head.x + rx * .30f, head.y + ry * (.48f + profile.deformation * .07f)), 1.dp.toPx(), StrokeCap.Round)
        repeat(4) { index ->
            val t = index / 3f
            val vertebra = Offset(neckBase.x + (head.x - neckBase.x) * t, neckBase.y + (head.y + ry * .64f - neckBase.y) * t)
            drawCircle(boneColor, u * .010f, vertebra, style = Stroke(.75.dp.toPx()))
        }
        if (profile.colonies > .18f) {
            val node = Offset(head.x + rx * .10f, head.y + ry * .60f)
            drawCircle(infection.copy(alpha = reveal * profile.colonies * .72f), u * (.010f + profile.colonies * .009f), node)
            drawCircle(infection.copy(alpha = reveal * .46f), u * .026f, node, style = Stroke(.8.dp.toPx()))
        }
    }
}

private fun droppedShoulderTorso(cx: Float, top: Float, bottom: Float, half: Float, drop: Float): Path = Path().apply {
    moveTo(cx - half, top + drop)
    quadraticTo(cx - half * .55f, top + drop * .35f, cx - half * .22f, top)
    lineTo(cx + half * .22f, top)
    quadraticTo(cx + half * .55f, top + drop * .35f, cx + half, top + drop)
    lineTo(cx + half * .72f, bottom)
    lineTo(cx - half * .72f, bottom)
    close()
}

private fun backHair(c: Offset, rx: Float, ry: Float): Path = Path().apply {
    moveTo(c.x - rx * .92f, c.y - ry * .50f)
    cubicTo(c.x - rx * .78f, c.y - ry * 1.08f, c.x + rx * .42f, c.y - ry * 1.12f, c.x + rx * .90f, c.y - ry * .48f)
    cubicTo(c.x + rx, c.y + ry * .18f, c.x + rx * .82f, c.y + ry * 1.47f, c.x + rx * .44f, c.y + ry * 1.58f)
    lineTo(c.x + rx * .10f, c.y + ry * 1.25f)
    lineTo(c.x - rx * .32f, c.y + ry * 1.57f)
    cubicTo(c.x - rx * .86f, c.y + ry * 1.40f, c.x - rx * 1.02f, c.y + ry * .12f, c.x - rx * .92f, c.y - ry * .50f)
    close()
}

private fun balancedFace(c: Offset, rx: Float, ry: Float): Path = Path().apply {
    moveTo(c.x, c.y - ry * .84f)
    lineTo(c.x - rx * .43f, c.y - ry * .75f)
    lineTo(c.x - rx * .72f, c.y - ry * .44f)
    lineTo(c.x - rx * .79f, c.y + ry * .04f)
    lineTo(c.x - rx * .66f, c.y + ry * .43f)
    lineTo(c.x - rx * .34f, c.y + ry * .69f)
    lineTo(c.x, c.y + ry * .82f)
    lineTo(c.x + rx * .34f, c.y + ry * .69f)
    lineTo(c.x + rx * .66f, c.y + ry * .43f)
    lineTo(c.x + rx * .79f, c.y + ry * .04f)
    lineTo(c.x + rx * .72f, c.y - ry * .44f)
    lineTo(c.x + rx * .43f, c.y - ry * .75f)
    close()
}

private fun earShape(c: Offset, rx: Float, ry: Float, side: Float): Path = Path().apply {
    moveTo(c.x, c.y - ry * .13f)
    quadraticTo(c.x + side * rx * .075f, c.y - ry * .02f, c.x + side * rx * .028f, c.y + ry * .15f)
    quadraticTo(c.x - side * rx * .040f, c.y + ry * .08f, c.x, c.y - ry * .13f)
    close()
}

private fun mainFringe(c: Offset, rx: Float, ry: Float): Path = Path().apply {
    moveTo(c.x - rx * .82f, c.y - ry * .42f)
    lineTo(c.x - rx * .43f, c.y - ry * .94f)
    lineTo(c.x + rx * .32f, c.y - ry * .89f)
    lineTo(c.x + rx * .10f, c.y - ry * .20f)
    lineTo(c.x - rx * .22f, c.y + ry * .08f)
    lineTo(c.x - rx * .70f, c.y + ry * .30f)
    close()
}

private fun rightTempleLock(c: Offset, rx: Float, ry: Float): Path = Path().apply {
    moveTo(c.x + rx * .14f, c.y - ry * .88f)
    lineTo(c.x + rx * .58f, c.y - ry * .68f)
    lineTo(c.x + rx * .73f, c.y - ry * .30f)
    lineTo(c.x + rx * .62f, c.y + ry * .10f)
    lineTo(c.x + rx * .37f, c.y - ry * .05f)
    lineTo(c.x + rx * .24f, c.y - ry * .47f)
    close()
}

private fun DrawScope.drawHoop(anchor: Offset, width: Float, height: Float, degrees: Float, color: Color) {
    withTransform({ rotate(degrees, anchor) }) {
        drawCircle(color, 1.35.dp.toPx(), anchor)
        drawLine(color, anchor, Offset(anchor.x, anchor.y + height * .16f), 1.25.dp.toPx(), StrokeCap.Round)
        drawOval(color, Offset(anchor.x - width * .5f, anchor.y + height * .12f), Size(width, height), style = Stroke(1.7.dp.toPx()))
    }
}
