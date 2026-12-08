package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.ui.theme.MsColors
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DraggableRulerOverlay() {
    var posX by remember { mutableFloatStateOf(300f) }
    var posY by remember { mutableFloatStateOf(240f) }

    Box(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .size(width = 500.dp, height = 74.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xE6F8FAFC))
            .border(1.5.dp, MsColors.SelectBlue, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = size.width / 30f
            for (i in 0..30) {
                val x = i * step
                val tickH = if (i % 5 == 0) 28f else 14f
                drawLine(
                    color = MsColors.InkDark,
                    start = Offset(x, 0f),
                    end = Offset(x, tickH),
                    strokeWidth = if (i % 5 == 0) 2.5f else 1.5f
                )
            }
        }
        Text(
            text = "MSBOARD RULER (DRAG)",
            color = MsColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
fun DraggableProtractorOverlay() {
    var posX by remember { mutableFloatStateOf(420f) }
    var posY by remember { mutableFloatStateOf(340f) }

    Box(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .size(width = 300.dp, height = 160.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawArc(
                color = Color(0xCCDBEAFE),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(0f, 0f),
                size = Size(w, h * 2f)
            )
            drawArc(
                color = MsColors.SelectBlue,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(0f, 0f),
                size = Size(w, h * 2f),
                style = Stroke(width = 3f)
            )
            val cx = w / 2f
            val cy = h
            val rOuter = w / 2f
            for (deg in 0..180 step 10) {
                val rad = Math.toRadians(deg.toDouble())
                val len = if (deg % 30 == 0) 22f else 12f
                val x1 = (cx - rOuter * cos(rad)).toFloat()
                val y1 = (cy - rOuter * sin(rad)).toFloat()
                val x2 = (cx - (rOuter - len) * cos(rad)).toFloat()
                val y2 = (cy - (rOuter - len) * sin(rad)).toFloat()
                drawLine(MsColors.InkDark, Offset(x1, y1), Offset(x2, y2), strokeWidth = 2f)
            }
        }
    }
}

@Composable
fun SpotlightOverlay() {
    var center by remember { mutableStateOf(Offset(540f, 340f)) }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    center = Offset(center.x + dragAmount.x, center.y + dragAmount.y)
                }
            }
    ) {
        drawRect(color = Color.Black.copy(alpha = 0.78f))
        drawCircle(
            color = Color.Transparent,
            radius = 180f,
            center = center,
            blendMode = BlendMode.Clear
        )
        drawCircle(
            color = MsColors.NeonGreen,
            radius = 182f,
            center = center,
            style = Stroke(width = 3.5f)
        )
    }
}

@Composable
fun ScreenCurtainOverlay() {
    var curtainHeightDp by remember { mutableFloatStateOf(260f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(curtainHeightDp.dp)
                .background(Color(0xF20F172A))
                .border(1.5.dp, MsColors.SelectBlue)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        curtainHeightDp = (curtainHeightDp + dragAmount.y / density).coerceIn(48f, 900f)
                    }
                }
        ) {
            Text(
                text = "SCREEN CURTAIN - DRAG UP / DOWN",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
