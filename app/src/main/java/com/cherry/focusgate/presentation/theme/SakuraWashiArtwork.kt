package com.cherry.focusgate.presentation.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.cherry.focusgate.FocusGatePalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Code-native artwork used only by Sakura Washi. No geometry is inherited from other themes. */
internal fun DrawScope.drawWashiFibers(
    color: Color,
    count: Int = 40,
    alpha: Float = .12f
) {
    repeat(count) { index ->
        val x = size.width * (((index * 37 + 11) % 101) / 100f)
        val y = size.height * (((index * 61 + 7) % 97) / 96f)
        val length = size.width * (.025f + (index % 5) * .009f)
        val rise = size.height * (((index % 3) - 1) * .004f)
        drawLine(
            color = color.copy(alpha = alpha * (.55f + (index % 4) * .14f)),
            start = Offset(x, y),
            end = Offset((x + length).coerceAtMost(size.width), y + rise),
            strokeWidth = .65f + (index % 2) * .35f,
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawSakuraPetal(
    center: Offset,
    radius: Float,
    rotation: Float,
    color: Color,
    alpha: Float = 1f
) {
    rotate(rotation, center) {
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            cubicTo(
                center.x + radius * .78f, center.y - radius * .55f,
                center.x + radius * .68f, center.y + radius * .40f,
                center.x, center.y + radius
            )
            cubicTo(
                center.x - radius * .68f, center.y + radius * .40f,
                center.x - radius * .78f, center.y - radius * .55f,
                center.x, center.y - radius
            )
            close()
        }
        drawPath(path, color.copy(alpha = alpha))
        drawLine(
            color.copy(alpha = alpha * .30f),
            center,
            Offset(center.x, center.y + radius * .66f),
            strokeWidth = (radius * .08f).coerceAtLeast(.7f),
            cap = StrokeCap.Round
        )
    }
}

internal fun DrawScope.drawSakuraBlossom(
    center: Offset,
    radius: Float,
    color: Color,
    centerColor: Color,
    rotation: Float = 0f,
    alpha: Float = 1f
) {
    repeat(5) { index ->
        val angle = rotation + index * 72f
        val radians = angle * PI / 180.0
        drawSakuraPetal(
            center = Offset(
                center.x + cos(radians).toFloat() * radius * .44f,
                center.y + sin(radians).toFloat() * radius * .44f
            ),
            radius = radius * .58f,
            rotation = angle + 90f,
            color = color,
            alpha = alpha
        )
    }
    drawCircle(centerColor.copy(alpha = alpha), radius * .18f, center)
}

internal fun DrawScope.drawHankoSeal(
    topLeft: Offset,
    side: Float,
    color: Color,
    alpha: Float = 1f
) {
    drawRoundRect(
        color.copy(alpha = alpha * .13f),
        topLeft,
        Size(side, side),
        CornerRadius(side * .08f)
    )
    drawRoundRect(
        color.copy(alpha = alpha),
        topLeft,
        Size(side, side),
        CornerRadius(side * .08f),
        style = Stroke((side * .075f).coerceAtLeast(1f))
    )
    val inset = side * .28f
    drawLine(color.copy(alpha = alpha), Offset(topLeft.x + inset, topLeft.y + side * .22f), Offset(topLeft.x + inset, topLeft.y + side * .78f), side * .06f, StrokeCap.Square)
    drawLine(color.copy(alpha = alpha), Offset(topLeft.x + side * .52f, topLeft.y + side * .25f), Offset(topLeft.x + side * .72f, topLeft.y + side * .25f), side * .06f, StrokeCap.Square)
    drawLine(color.copy(alpha = alpha), Offset(topLeft.x + side * .52f, topLeft.y + side * .52f), Offset(topLeft.x + side * .72f, topLeft.y + side * .72f), side * .06f, StrokeCap.Square)
}

/**
 * Sakura's own establishing shot: a quiet waterside shrine that remains visually rich while
 * healthy and becomes progressively less trustworthy as the existing narrative state decays.
 */
internal fun DrawScope.drawSakuraWashiLandscape(
    palette: FocusGatePalette,
    profile: SakuraBloomProfile = SakuraBloomProfile.Clear,
    drift: Float = 0f,
    fall: Float = 0f,
    immersive: Boolean = false
) {
    val w = size.width
    val h = size.height
    val decay = profile.intensity
    val parasite = Color(0xFF71353E)
    val bruisedInk = Color(0xFF4B3A3E)
    val skyWarm = lerp(palette.bg1, Color(0xFFB8A49A), decay * .42f)
    val horizon = lerp(palette.bg0, Color(0xFF75635E), decay * .48f)
    val water = lerp(palette.bg2, Color(0xFF514A48), decay * .56f)

    drawRect(Brush.verticalGradient(listOf(skyWarm, horizon, water)))
    drawWashiFibers(palette.textMuted, count = if (immersive) 74 else 58, alpha = .09f + decay * .025f)

    // A full sun gives the healthy theme a clear focal point instead of empty beige paper.
    val sun = Offset(w * .70f, h * .19f)
    drawCircle(
        Brush.radialGradient(
            listOf(
                lerp(Color(0xFFDDA778), parasite, decay * .72f).copy(alpha = .34f),
                palette.profile.copy(alpha = .11f),
                Color.Transparent
            ),
            center = sun,
            radius = w * .24f
        ),
        w * .24f,
        sun
    )
    drawCircle(
        lerp(Color(0xFFD7906C), bruisedInk, decay * .68f).copy(alpha = .58f),
        w * .085f,
        sun
    )

    // Rounded sumi foothills are dedicated to Sakura; they are not the angular Nord silhouettes.
    val farBank = Path().apply {
        moveTo(-w * .06f, h * .58f)
        cubicTo(w * .12f, h * .42f, w * .27f, h * .55f, w * .42f, h * .45f)
        cubicTo(w * .58f, h * .35f, w * .72f, h * .55f, w * 1.06f, h * .38f)
        lineTo(w * 1.06f, h * .70f)
        lineTo(-w * .06f, h * .70f)
        close()
    }
    drawPath(farBank, lerp(palette.textMuted, parasite, decay * .60f).copy(alpha = .10f + decay * .08f))

    val nearBank = Path().apply {
        moveTo(-w * .08f, h * .67f)
        cubicTo(w * .18f, h * .56f, w * .31f, h * .73f, w * .51f, h * .62f)
        cubicTo(w * .71f, h * .52f, w * .86f, h * .68f, w * 1.08f, h * .57f)
        lineTo(w * 1.08f, h)
        lineTo(-w * .08f, h)
        close()
    }
    drawPath(nearBank, lerp(palette.bg2, bruisedInk, decay * .60f).copy(alpha = .30f + decay * .12f))

    // Water and its reflection make the composition read as a place, not a wallpaper texture.
    repeat(if (immersive) 10 else 7) { index ->
        val y = h * (.67f + index * .027f)
        val shift = sin((drift * PI * 2 + index).toFloat()) * w * .012f
        val half = w * (.10f + (index % 4) * .035f)
        drawLine(
            lerp(palette.profile, parasite, decay).copy(alpha = .09f + (index % 3) * .022f),
            Offset(w * .54f - half + shift, y),
            Offset(w * .54f + half + shift, y),
            1.1f,
            StrokeCap.Round
        )
    }

    // A small torii and arched bridge establish a specifically Japanese garden silhouette.
    val toriiX = w * .18f
    val toriiTop = h * .42f
    val toriiInk = lerp(palette.profile, parasite, decay * .86f).copy(alpha = .44f + decay * .18f)
    drawLine(toriiInk, Offset(toriiX - w * .055f, toriiTop), Offset(toriiX + w * .055f, toriiTop), w * .010f, StrokeCap.Round)
    drawLine(toriiInk, Offset(toriiX - w * .068f, toriiTop - h * .012f), Offset(toriiX + w * .068f, toriiTop - h * .012f), w * .006f, StrokeCap.Round)
    drawLine(toriiInk, Offset(toriiX - w * .035f, toriiTop), Offset(toriiX - w * .028f, h * .58f), w * .009f, StrokeCap.Square)
    drawLine(toriiInk, Offset(toriiX + w * .035f, toriiTop), Offset(toriiX + w * .028f, h * .58f), w * .009f, StrokeCap.Square)

    val bridgeTop = Offset(w * .60f, h * .55f)
    val bridgeSize = Size(w * .30f, h * .20f)
    drawArc(
        lerp(palette.text, parasite, decay * .75f).copy(alpha = .28f + decay * .12f),
        190f,
        160f,
        false,
        bridgeTop,
        bridgeSize,
        style = Stroke(w * .010f, cap = StrokeCap.Round)
    )
    repeat(5) { index ->
        val x = bridgeTop.x + bridgeSize.width * (.14f + index * .18f)
        val rise = kotlin.math.sin(index / 4f * PI).toFloat() * bridgeSize.height * .42f
        drawLine(
            palette.text.copy(alpha = .16f + decay * .08f),
            Offset(x, bridgeTop.y + bridgeSize.height * .72f - rise),
            Offset(x, bridgeTop.y + bridgeSize.height * .84f),
            w * .003f,
            StrokeCap.Round
        )
    }

    val branch = Path().apply {
        moveTo(w * 1.05f, h * .03f)
        cubicTo(w * .87f, h * .09f, w * .90f, h * .23f, w * .72f, h * .29f)
        cubicTo(w * .61f, h * .33f, w * .65f, h * .44f, w * .51f, h * .48f)
    }
    drawPath(branch, lerp(palette.text, parasite, decay * .72f).copy(alpha = .28f + decay * .10f), style = Stroke(w * .010f, cap = StrokeCap.Round))
    listOf(.88f to .14f, .79f to .22f, .70f to .30f, .60f to .39f).forEachIndexed { index, point ->
        drawSakuraBlossom(
            Offset(w * point.first, h * point.second),
            w * (.020f + index % 2 * .005f),
            if (profile.stage >= 4 && index % 2 == 0) parasite else palette.security,
            if (profile.stage >= 4) bruisedInk else palette.warning,
            index * 19f - drift * 5f,
            .55f + index * .06f
        )
    }

    repeat(if (immersive) 13 else 9) { index ->
        val progress = (fall + index * .097f) % 1f
        val x = w * (.06f + ((index * .163f + progress * .28f) % .88f))
        val y = h * (-.04f + progress * 1.08f)
        drawSakuraPetal(
            Offset(x + sin((progress * PI * 2 + index).toFloat()) * w * .018f, y),
            w * (.007f + index % 3 * .002f),
            progress * 190f + index * 31f,
            if (profile.stage >= 4 && index % 3 == 0) parasite else palette.accent,
            .28f + index % 4 * .07f
        )
    }
}

@Composable
internal fun SakuraWashiLandscapeLayer(
    palette: FocusGatePalette,
    profile: SakuraBloomProfile = SakuraBloomProfile.Clear,
    modifier: Modifier = Modifier,
    immersive: Boolean = false
) {
    val motion = rememberInfiniteTransition(label = "sakura-washi-landscape")
    val drift by motion.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
        label = "sakura-landscape-water"
    )
    val fall by motion.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(7_200, easing = LinearEasing), RepeatMode.Restart),
        label = "sakura-landscape-petals"
    )
    Canvas(modifier) {
        drawSakuraWashiLandscape(palette, profile, drift, fall, immersive)
    }
}

@Composable
internal fun SakuraWashiField(
    palette: FocusGatePalette,
    modifier: Modifier = Modifier,
    intensity: Float = 1f
) {
    val motion = rememberInfiniteTransition(label = "sakura-washi-field")
    val drift by motion.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(9200, easing = LinearEasing), RepeatMode.Restart),
        label = "sakura-petal-drift"
    )
    val breath by motion.animateFloat(
        .82f, 1f,
        infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sakura-ink-breath"
    )

    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(palette.bg1, palette.bg0, palette.bg2.copy(alpha = .70f))))
        drawWashiFibers(palette.textMuted, count = 54, alpha = .10f * intensity)

        val branch = Path().apply {
            moveTo(size.width * 1.04f, size.height * .05f)
            cubicTo(size.width * .88f, size.height * .09f, size.width * .87f, size.height * .25f, size.width * .68f, size.height * .30f)
            cubicTo(size.width * .58f, size.height * .33f, size.width * .60f, size.height * .43f, size.width * .49f, size.height * .48f)
        }
        drawPath(branch, palette.text.copy(alpha = .20f * breath * intensity), style = Stroke(size.width * .008f, cap = StrokeCap.Round))
        drawLine(palette.text.copy(alpha = .16f * intensity), Offset(size.width * .79f, size.height * .23f), Offset(size.width * .72f, size.height * .14f), size.width * .004f, StrokeCap.Round)

        listOf(.86f to .13f, .75f to .20f, .68f to .30f, .57f to .40f).forEachIndexed { index, point ->
            drawSakuraBlossom(
                Offset(size.width * point.first, size.height * point.second),
                size.minDimension * (.020f + (index % 2) * .006f),
                palette.security,
                palette.warning,
                rotation = index * 17f,
                alpha = (.48f + index * .07f) * intensity
            )
        }

        repeat(7) { index ->
            val progress = (drift + index * .147f) % 1f
            val x = size.width * (.08f + ((index * .173f + progress * .34f) % .84f))
            val y = size.height * (-.06f + progress * 1.12f)
            val sway = sin((progress * PI * 2 + index).toFloat()) * size.width * .025f
            drawSakuraPetal(
                Offset(x + sway, y),
                size.minDimension * (.009f + (index % 3) * .003f),
                rotation = progress * 210f + index * 31f,
                color = palette.accent,
                alpha = (.25f + (index % 3) * .10f) * intensity
            )
        }

        drawHankoSeal(
            Offset(size.width * .075f, size.height * .82f),
            size.minDimension * .07f,
            palette.profile,
            alpha = .28f * intensity
        )
    }
}
