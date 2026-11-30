package com.cherry.focusgate

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val FocusGateTitleFont = FontFamily(
    Font(R.font.syne_variable, FontWeight.SemiBold),
    Font(R.font.syne_variable, FontWeight.Bold),
)

val FocusGateUiFont = FontFamily(
    Font(R.font.sora_variable, FontWeight.Normal),
    Font(R.font.sora_variable, FontWeight.Medium),
    Font(R.font.sora_variable, FontWeight.SemiBold),
)

@Composable
fun FocusGateWordmark(
    modifier: Modifier = Modifier,
    text: String = "FocusGate",
    color: Color = Color(0xFFF2F5FA),
    sizeSp: Int = 34,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = TextStyle(
            fontFamily = FocusGateTitleFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = sizeSp.sp,
            letterSpacing = (-0.6).sp
        )
    )
}

@Composable
fun FocusGateUiText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFD8DEE9),
    weight: FontWeight = FontWeight.Normal,
    sizeSp: Int = 15,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = TextStyle(
            fontFamily = FocusGateUiFont,
            fontWeight = weight,
            fontSize = sizeSp.sp
        )
    )
}

@Composable
fun FocusGateBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2E4158),
                        Color(0xFF16202D),
                        Color(0xFF0B1018)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.62f)) {
            val w = this.size.width
            val h = this.size.height

            // Brazo de cámara / soporte
            drawLine(
                color = Color(0xFF89DCEB),
                start = Offset(w * 0.22f, h * 0.68f),
                end = Offset(w * 0.44f, h * 0.50f),
                strokeWidth = w * 0.06f,
                cap = StrokeCap.Round
            )

            // Cuerpo CCTV
            drawRoundRect(
                color = Color(0xFFEAF6FB),
                topLeft = Offset(w * 0.30f, h * 0.22f),
                size = Size(w * 0.46f, h * 0.29f),
                cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
            )

            // Visera
            drawRoundRect(
                color = Color(0xFFBDEFFF),
                topLeft = Offset(w * 0.20f, h * 0.15f),
                size = Size(w * 0.38f, h * 0.10f),
                cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
            )

            // Lente
            drawCircle(
                color = Color(0xFF0D1B2A),
                radius = w * 0.085f,
                center = Offset(w * 0.62f, h * 0.365f)
            )

            drawCircle(
                color = Color(0xFF89DCEB),
                radius = w * 0.035f,
                center = Offset(w * 0.62f, h * 0.365f)
            )

            // Base
            drawLine(
                color = Color(0xFF89DCEB),
                start = Offset(w * 0.18f, h * 0.72f),
                end = Offset(w * 0.34f, h * 0.72f),
                strokeWidth = w * 0.06f,
                cap = StrokeCap.Round
            )

            // Halo frost
            drawCircle(
                color = Color(0x5589DCEB),
                radius = w * 0.46f,
                center = Offset(w * 0.50f, h * 0.50f),
                style = Stroke(width = w * 0.025f)
            )
        }
    }
}
