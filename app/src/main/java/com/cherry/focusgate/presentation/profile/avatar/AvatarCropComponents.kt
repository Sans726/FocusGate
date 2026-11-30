package com.cherry.focusgate.presentation.profile.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.min
import com.cherry.focusgate.FocusGatePalette

@Composable
internal fun StudioLoadingMark(fg: FocusGatePalette) {
    val motion = rememberInfiniteTransition(label = "studio-loading-lens")
    val orbit = motion.animateFloat(0f, 360f, infiniteRepeatable(tween(1300), RepeatMode.Restart), label = "studio-loading-orbit").value
    val pulse = motion.animateFloat(0.88f, 1.08f, infiniteRepeatable(tween(720), RepeatMode.Reverse), label = "studio-loading-pulse").value
    Canvas(Modifier.fillMaxSize().padding(42.dp)) {
        val r = size.minDimension * 0.23f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(fg.profile.copy(alpha = 0.16f), r * 1.34f, c)
        drawCircle(fg.profile.copy(alpha = 0.56f), r * pulse, c, style = Stroke(2.dp.toPx()))
        repeat(3) { i ->
            drawArc(
                fg.profile, orbit + i * 120f, 48f, false,
                Offset(c.x - r * 1.18f, c.y - r * 1.18f),
                androidx.compose.ui.geometry.Size(r * 2.36f, r * 2.36f),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun CropOverlay(
    fg: FocusGatePalette,
    guidesVisible: Boolean,
    phase: AvatarSavePhase
) {
    val focusMotion = rememberInfiniteTransition(label = "crop-focus-breathe")
    val focusAlpha = focusMotion.animateFloat(
        0.72f, 1f,
        infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "crop-focus-alpha"
    ).value
    val orbit = focusMotion.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(7200), RepeatMode.Restart),
        label = "crop-lens-orbit"
    ).value
    val capture = animateFloatAsState(
        when (phase) {
            AvatarSavePhase.READY -> 0f
            AvatarSavePhase.SAVING -> 0.58f
            AvatarSavePhase.SAVED -> 1f
        },
        tween(if (phase == AvatarSavePhase.SAVED) 420 else 260),
        label = "crop-capture-state"
    ).value
    val guideAlpha = animateFloatAsState(
        if (guidesVisible) 1f else 0f,
        tween(180),
        label = "crop-guides"
    ).value
    Canvas(modifier = Modifier.fillMaxSize()) {
        val radius = min(size.width, size.height) * (0.36f - capture * 0.012f)
        val center = Offset(size.width / 2f, size.height / 2f)
        val mask = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
            addOval(
                androidx.compose.ui.geometry.Rect(
                    center.x - radius,
                    center.y - radius,
                    center.x + radius,
                    center.y + radius
                )
            )
        }

        drawPath(mask, fg.bg0.copy(alpha = if (fg.isLight) 0.58f else 0.76f))
        drawCircle(fg.profile.copy(alpha = focusAlpha), radius, center, style = Stroke(3.dp.toPx()))
        drawCircle(
            fg.profile.copy(alpha = 0.16f + focusAlpha * 0.12f),
            radius * 1.075f,
            center,
            style = Stroke(1.dp.toPx())
        )

        repeat(4) { index ->
            drawArc(
                color = if (phase == AvatarSavePhase.SAVED) fg.success else fg.profile,
                startAngle = orbit + index * 90f,
                sweepAngle = 34f + capture * 40f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 1.045f, center.y - radius * 1.045f),
                size = androidx.compose.ui.geometry.Size(radius * 2.09f, radius * 2.09f),
                style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        repeat(8) { index ->
            val angle = Math.toRadians((index * 45f + orbit * 0.16f).toDouble())
            val inner = radius * 1.09f
            val outer = radius * 1.14f
            val sx = center.x + kotlin.math.cos(angle).toFloat() * inner
            val sy = center.y + kotlin.math.sin(angle).toFloat() * inner
            val ex = center.x + kotlin.math.cos(angle).toFloat() * outer
            val ey = center.y + kotlin.math.sin(angle).toFloat() * outer
            drawLine(fg.profile.copy(alpha = 0.38f), Offset(sx, sy), Offset(ex, ey), 1.4.dp.toPx(), StrokeCap.Round)
        }

        val third = radius / 3f
        val guideColor = fg.profile.copy(alpha = 0.48f * guideAlpha)
        drawLine(guideColor, Offset(center.x - radius, center.y - third), Offset(center.x + radius, center.y - third), 1.dp.toPx())
        drawLine(guideColor, Offset(center.x - radius, center.y + third), Offset(center.x + radius, center.y + third), 1.dp.toPx())
        drawLine(guideColor, Offset(center.x - third, center.y - radius), Offset(center.x - third, center.y + radius), 1.dp.toPx())
        drawLine(guideColor, Offset(center.x + third, center.y - radius), Offset(center.x + third, center.y + radius), 1.dp.toPx())
    }
}

@Composable
internal fun FullscreenLoadingOverlay(
    title: String,
    subtitle: String,
    fg: FocusGatePalette
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fg.bg0.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = fg.surfaceHigh),
            shape = RoundedCornerShape(30.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 30.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = fg.profile)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = title,
                    color = fg.text,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    color = fg.textMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
