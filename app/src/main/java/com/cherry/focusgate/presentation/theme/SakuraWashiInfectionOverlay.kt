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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.cherry.focusgate.FocusGatePalette
import com.cherry.focusgate.FocusGateThemeId
import com.cherry.focusgate.LocalFocusGatePalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun SakuraWashiInfectionLayer(modifier: Modifier = Modifier) {
    val palette = LocalFocusGatePalette.current
    if (palette.id != FocusGateThemeId.SAKURA_WASHI) return
    val state = LocalNarrativeAmbientState.current
    val profile = androidx.compose.runtime.remember(state) {
        SakuraBloomProfile.from(state.snapshot, state.mode)
    }
    SakuraWashiInfectionOverlay(profile, palette, modifier)
}

@Composable
internal fun SakuraWashiInfectionOverlay(
    profile: SakuraBloomProfile,
    palette: FocusGatePalette,
    modifier: Modifier = Modifier
) {
    if (!profile.active) return

    val life = rememberInfiniteTransition(label = "sakura-parasitic-bloom")
    val crawl by life.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
        label = "sakura-capillary-crawl"
    )
    val breath by life.animateFloat(
        .82f, 1f,
        infiniteRepeatable(tween(if (profile.recovering) 4_800 else 2_900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sakura-tissue-breath"
    )
    val misregister by life.animateFloat(
        -1f, 1f,
        infiniteRepeatable(tween(7_600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "sakura-ink-misregistration"
    )

    Canvas(modifier) {
        drawSakuraBloomInfection(profile, palette, crawl, breath, misregister)
    }
}

internal fun DrawScope.drawSakuraBloomInfection(
    profile: SakuraBloomProfile,
    palette: FocusGatePalette,
    crawl: Float,
    breath: Float,
    misregister: Float
) {
    val w = size.width
    val h = size.height
    val stage = profile.stage
    val ink = palette.text
    val parasite = Color(0xFF71353E)
    val bruise = Color(0xFF65505A)
    val damp = Color(0xFF79675B)

    // Fatigue: familiar paper slips out of registration before anything is visibly organic.
    if (stage >= 1) {
        repeat(18) { index ->
            val y = h * (((index * 47 + 9) % 101) / 100f)
            val x = w * (((index * 31 + 7) % 89) / 100f)
            val drift = misregister * (1.2f + index % 3)
            drawLine(
                ink.copy(alpha = .010f + profile.intensity * .025f),
                Offset(x + drift, y),
                Offset((x + w * (.05f + index % 4 * .015f)).coerceAtMost(w), y + drift * .18f),
                .7f + index % 2 * .35f,
                StrokeCap.Round
            )
        }
        drawHankoSeal(
            Offset(w * .79f + misregister * 2.2f, h * .085f),
            size.minDimension * .055f,
            palette.profile,
            alpha = .035f + profile.intensity * .07f
        )
    }

    // Rhythm: moisture accumulates at night and makes the paper translucent at the edges.
    if (stage >= 2 && profile.rhythmDamp > .01f) {
        val wetAlpha = (.025f + profile.rhythmDamp * .18f) * breath
        drawOval(
            Brush.radialGradient(listOf(damp.copy(alpha = wetAlpha), damp.copy(alpha = wetAlpha * .28f), Color.Transparent)),
            Offset(-w * .30f, h * .55f),
            Size(w * .78f, h * .55f)
        )
        drawOval(
            Brush.radialGradient(listOf(bruise.copy(alpha = wetAlpha * .72f), Color.Transparent)),
            Offset(w * .67f, -h * .12f),
            Size(w * .55f, h * .46f)
        )
    }

    // Presence: capillaries follow the screen edges and connect separate surfaces into one tissue.
    if (stage >= 2) {
        val veinCount = (2 + profile.presenceVeins * 15f).toInt().coerceIn(2, 15)
        repeat(veinCount) { index ->
            val fromLeft = index % 2 == 0
            val startX = if (fromLeft) -w * .02f else w * 1.02f
            val startY = h * (((index * 37 + 11) % 97) / 100f)
            val reach = w * (.12f + profile.presenceVeins * (.28f + index % 3 * .05f))
            val direction = if (fromLeft) 1f else -1f
            val path = Path().apply {
                moveTo(startX, startY)
                cubicTo(
                    startX + direction * reach * .34f, startY + sin(index + crawl * PI).toFloat() * 18f,
                    startX + direction * reach * .66f, startY - cos(index * .7 + crawl * PI).toFloat() * 24f,
                    startX + direction * reach, startY + sin(index * 1.3 + crawl * PI * 2).toFloat() * 14f
                )
            }
            drawPath(path, parasite.copy(alpha = .025f + profile.presenceVeins * .22f), style = Stroke(.8f + stage * .16f, cap = StrokeCap.Round))
        }
    }

    // Attention: every interruption leaves another attractive bloom; density is the warning.
    if (stage >= 2) {
        val bloomCount = (1 + profile.attentionBloom * 18f).toInt().coerceIn(1, 14)
        repeat(bloomCount) { index ->
            val anchorX = w * (((index * 29 + 17) % 91) / 100f)
            val anchorY = h * (((index * 61 + 13) % 89) / 100f)
            val pulse = .76f + abs(sin(crawl * PI * 2 + index)).toFloat() * .24f
            drawSakuraBlossom(
                Offset(anchorX, anchorY),
                size.minDimension * (.009f + (index % 3) * .003f) * pulse,
                if (stage >= 4 && index % 3 == 0) parasite else palette.security,
                if (stage >= 4) bruise else palette.warning,
                rotation = index * 23f + crawl * 8f,
                alpha = .045f + profile.attentionBloom * .30f
            )
        }
    }

    // Will: attempts against the gate become tears and forced repairs in the paper.
    if (stage >= 2) {
        val tearCount = (profile.willTears * 12f + profile.shieldWounds * 4f).toInt().coerceIn(0, 10)
        repeat(tearCount) { index ->
            val x = w * (.15f + ((index * .217f) % .70f))
            val y = h * (.14f + ((index * .173f) % .72f))
            val tear = Path().apply {
                moveTo(x, y)
                lineTo(x + (if (index % 2 == 0) 1 else -1) * (7f + stage * 2f), y + 11f)
                lineTo(x + (if (index % 3 == 0) -1 else 1) * (5f + stage), y + 22f)
            }
            drawPath(tear, ink.copy(alpha = .035f + profile.willTears * .28f), style = Stroke(.75f + stage * .12f, cap = StrokeCap.Round))
            if (profile.shieldWounds > .08f) {
                drawLine(palette.profile.copy(alpha=.06f+profile.shieldWounds*.24f),Offset(x-8f,y+13f),Offset(x+9f,y+13f),1.2f,StrokeCap.Round)
            }
        }
    }

    // Necrosis: flowers stop reading as decoration and expose concentric internal tissue.
    if (stage >= 4) {
        val organs = if (stage == 4) 2 else 4
        repeat(organs) { index ->
            val c = Offset(w * (.18f + (index * .233f % .66f)), h * (.22f + (index * .271f % .58f)))
            val radius = size.minDimension * (.025f + index % 2 * .009f) * breath
            drawCircle(parasite.copy(alpha=.035f+profile.intensity*.08f),radius*1.75f,c)
            repeat(3){ring->drawCircle(bruise.copy(alpha=.08f+profile.intensity*.09f-ring*.015f),radius*(1f-ring*.22f),c,style=Stroke((1.1f+ring*.45f)))}
            repeat(5){petal->
                val angle=(petal*72f+(if(stage>=5)-crawl*28f else crawl*8f))*PI.toFloat()/180f
                val inward=Offset(c.x+cos(angle)*radius*.72f,c.y+sin(angle)*radius*.72f)
                drawSakuraPetal(inward,radius*.42f,petal*72f-90f,parasite,.10f+profile.intensity*.16f)
            }
        }
    }

    // Assimilation: ink climbs against gravity and the page is held together by invasive stitches.
    if (stage >= 5) {
        repeat(7) { index ->
            val x = w * (.08f + index * .14f)
            val rise = (crawl + index * .11f) % 1f
            val y = h * (1.04f - rise * .82f)
            drawLine(parasite.copy(alpha=.08f+profile.intensity*.16f),Offset(x,h*1.02f),Offset(x+sin(index+rise*PI).toFloat()*18f,y),1.4f,StrokeCap.Round)
            drawSakuraPetal(Offset(x+sin(index+rise*PI).toFloat()*18f,y),5.5f+index%3,180f-rise*120f,parasite,.14f+profile.intensity*.20f)
        }
    }

    // Scars remain after recovery, but they stop pulsing and are visibly repaired rather than active.
    if (profile.scarMemory > 0f) {
        val stitches = (profile.scarMemory * 8f).toInt().coerceAtLeast(1)
        repeat(stitches) { index ->
            val x = w * (.16f + index * .097f)
            val y = h * (.88f - (index % 3) * .025f)
            drawLine(palette.profile.copy(alpha=.06f+profile.scarMemory*.18f),Offset(x-5f,y-5f),Offset(x+5f,y+5f),1.15f,StrokeCap.Round)
        }
    }
}
