package com.rocksky.msboard.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

enum class BotAnimState {
    IDLE,
    THINKING,
    EXECUTING
}

@Composable
fun MsBotAvatar(
    state: BotAnimState,
    size: Dp = 44.dp
) {
    val infinite = rememberInfiniteTransition(label = "ms_bot")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )
    val writeOsc by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "write"
    )

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h * 0.54f + (if (state == BotAnimState.IDLE) (pulse - 0.5f) * 2.5f else 0f)

        // Thinking orbital glow ring + sparkles
        if (state == BotAnimState.THINKING) {
            rotate(spin, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color(0x0038BDF8), Color(0xFF38BDF8), Color(0xFF2563EB), Color(0x0038BDF8))),
                    startAngle = 0f,
                    sweepAngle = 240f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.46f, cy - w * 0.46f),
                    size = Size(w * 0.92f, w * 0.92f),
                    style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
                )
            }
            for (i in 0..2) {
                val a = Math.toRadians((spin + i * 120f).toDouble())
                val sx = cx + (w * 0.44f * cos(a)).toFloat()
                val sy = cy + (w * 0.44f * sin(a)).toFloat()
                drawCircle(Color(0xFF38BDF8), radius = w * 0.045f, center = Offset(sx, sy))
            }
        }

        // Antenna
        drawLine(
            color = Color(0xFF2563EB),
            start = Offset(cx, cy - h * 0.30f),
            end = Offset(cx, cy - h * 0.42f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = if (state == BotAnimState.THINKING) Color(0xFF38BDF8) else Color(0xFF60A5FA),
            radius = w * 0.075f,
            center = Offset(cx, cy - h * 0.44f)
        )

        // Cute 3D White-Blue Head Shell
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFDBEAFE))),
            topLeft = Offset(cx - w * 0.36f, cy - h * 0.30f),
            size = Size(w * 0.72f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
        )
        drawRoundRect(
            color = Color(0xFF93C5FD),
            topLeft = Offset(cx - w * 0.36f, cy - h * 0.30f),
            size = Size(w * 0.72f, h * 0.58f),
            cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
            style = Stroke(width = w * 0.03f)
        )

        // Side Ear Pods
        drawRoundRect(Color(0xFF2563EB), Offset(cx - w * 0.43f, cy - h * 0.12f), Size(w * 0.09f, h * 0.22f), CornerRadius(w * 0.05f))
        drawRoundRect(Color(0xFF2563EB), Offset(cx + w * 0.34f, cy - h * 0.12f), Size(w * 0.09f, h * 0.22f), CornerRadius(w * 0.05f))

        // Glossy Dark Visor
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF020617), Color(0xFF0F172A))),
            topLeft = Offset(cx - w * 0.27f, cy - h * 0.20f),
            size = Size(w * 0.54f, h * 0.38f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )

        // Glowing Cyan "M" Logo on Visor / Forehead
        val mPath = Path().apply {
            moveTo(cx - w * 0.14f, cy + h * 0.06f)
            lineTo(cx - w * 0.14f, cy - h * 0.08f)
            lineTo(cx, cy + h * 0.01f)
            lineTo(cx + w * 0.14f, cy - h * 0.08f)
            lineTo(cx + w * 0.14f, cy + h * 0.06f)
        }
        drawPath(
            path = mPath,
            color = Color(0xFF38BDF8),
            style = Stroke(width = w * 0.065f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Executing / Writing Stylus Animation
        if (state == BotAnimState.EXECUTING) {
            val penX = cx + w * 0.28f + writeOsc * w * 0.08f
            val penY = cy + h * 0.22f + kotlin.math.abs(writeOsc) * h * 0.04f
            drawLine(
                color = Color(0xFF2563EB),
                start = Offset(penX + w * 0.12f, penY - h * 0.14f),
                end = Offset(penX, penY),
                strokeWidth = w * 0.07f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFF38BDF8), radius = w * 0.045f, center = Offset(penX, penY))
        }
    }
}
