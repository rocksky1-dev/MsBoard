package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.MathEvaluator
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DraggableRulerOverlay() {
    var posX by remember { mutableFloatStateOf(280f) }
    var posY by remember { mutableFloatStateOf(200f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .graphicsLayer(rotationZ = rotationDeg)
            .width(480.dp)
            .shadow(8.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xEBF8FAFC))
            .border(1.5.dp, MsColors.SelectBlue, RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
            .padding(bottom = 4.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
            val step = size.width / 30f
            for (i in 0..30) {
                val x = i * step
                val tickH = if (i % 5 == 0) 28f else 14f
                drawLine(MsColors.InkDark, Offset(x, 0f), Offset(x, tickH), if (i % 5 == 0) 2.5f else 1.5f)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Ruler (0-30 cm) • ${rotationDeg.roundToInt()} deg", fontSize = 10.sp, color = MsColors.TextMuted, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("-15°", fontSize = 11.sp, color = MsColors.SelectBlue, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { rotationDeg -= 15f })
                Text("+15°", fontSize = 11.sp, color = MsColors.SelectBlue, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { rotationDeg += 15f })
            }
        }
    }
}

@Composable
fun DraggableProtractorOverlay() {
    var posX by remember { mutableFloatStateOf(400f) }
    var posY by remember { mutableFloatStateOf(280f) }
    var measuredDeg by remember { mutableFloatStateOf(45f) }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(300.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(width = 300.dp, height = 160.dp)) {
            val w = size.width; val h = size.height
            drawArc(Color(0xCCDBEAFE), 180f, 180f, true, Offset.Zero, Size(w, h * 2f))
            drawArc(MsColors.SelectBlue, 180f, 180f, true, Offset.Zero, Size(w, h * 2f), style = Stroke(3f))
            val cx = w / 2f; val cy = h; val rOuter = w / 2f
            for (deg in 0..180 step 10) {
                val rad = Math.toRadians(deg.toDouble())
                val len = if (deg % 30 == 0) 22f else 12f
                drawLine(
                    MsColors.InkDark,
                    Offset((cx - rOuter * cos(rad)).toFloat(), (cy - rOuter * sin(rad)).toFloat()),
                    Offset((cx - (rOuter - len) * cos(rad)).toFloat(), (cy - (rOuter - len) * sin(rad)).toFloat()),
                    2f
                )
            }
            // Live angle needle
            val mRad = Math.toRadians(measuredDeg.toDouble())
            drawLine(
                MsColors.DangerRed,
                Offset(cx, cy),
                Offset((cx - (rOuter - 16f) * cos(mRad)).toFloat(), (cy - (rOuter - 16f) * sin(mRad)).toFloat()),
                3.5f, StrokeCap.Round
            )
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xEBFFFFFF))
                .border(1.dp, MsColors.DockBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Angle: ${measuredDeg.roundToInt()}°", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.DangerRed)
            Slider(
                value = measuredDeg,
                onValueChange = { measuredDeg = it },
                valueRange = 0f..180f,
                modifier = Modifier.width(130.dp).height(24.dp)
            )
        }
    }
}

@Composable
fun InteractiveCompassOverlay(
    onDrawCircle: (Offset, Float) -> Unit
) {
    var center by remember { mutableStateOf(Offset(540f, 340f)) }
    var radiusPx by remember { mutableFloatStateOf(140f) }

    Column(
        modifier = Modifier
            .offset { IntOffset((center.x - radiusPx).roundToInt(), (center.y - radiusPx).roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    center += dragAmount
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size((radiusPx * 2f / 2.2f).coerceIn(100f, 260f).dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 4f
            drawCircle(MsColors.SelectBlue.copy(alpha = 0.14f), r, c)
            drawCircle(MsColors.SelectBlue, r, c, style = Stroke(2.5f))
            drawCircle(MsColors.DangerRed, 6f, c)
            drawLine(MsColors.InkDark, c, Offset(c.x + r, c.y), 2f)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xEBFFFFFF))
                .border(1.dp, MsColors.DockBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("R=${radiusPx.roundToInt()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MsColors.InkDark)
            Slider(value = radiusPx, onValueChange = { radiusPx = it }, valueRange = 60f..320f, modifier = Modifier.width(100.dp).height(22.dp))
            Text(
                text = "Draw Circle",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(MsColors.SelectBlue)
                    .clickable { onDrawCircle(center, radiusPx) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun FloatingTimerWidget(onClose: () -> Unit) {
    var posX by remember { mutableFloatStateOf(40f) }
    var posY by remember { mutableFloatStateOf(40f) }
    var secondsLeft by remember { mutableIntStateOf(300) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running, secondsLeft) {
        if (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        } else if (secondsLeft == 0) {
            running = false
        }
    }

    val mins = secondsLeft / 60
    val secs = secondsLeft % 60

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xF00F172A))
            .border(1.dp, MsColors.LightBlue, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("CLASS TIMER", fontSize = 10.sp, color = MsColors.LightBlue, fontWeight = FontWeight.Bold)
        Text("%02d:%02d".format(mins, secs), fontSize = 26.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (running) "Pause" else "Start", color = MsColors.NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { running = !running }.padding(4.dp))
            Text("+1m", color = Color.White, fontSize = 11.sp, modifier = Modifier.clickable { secondsLeft += 60 }.padding(4.dp))
            Text("Reset", color = Color(0xFF94A3B8), fontSize = 11.sp, modifier = Modifier.clickable { running = false; secondsLeft = 300 }.padding(4.dp))
            Text("X", color = MsColors.DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClose).padding(4.dp))
        }
    }
}

@Composable
fun FloatingCalculatorWidget(
    onPinToBoard: (String) -> Unit,
    onClose: () -> Unit
) {
    var posX by remember { mutableFloatStateOf(300f) }
    var posY by remember { mutableFloatStateOf(60f) }
    var expr by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("= 0") }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(260.dp)
            .shadow(14.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF5FFFFFF))
            .border(1.dp, MsColors.DockBorder, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Scientific Calculator", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.InkDark)
            Text("X", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.DangerRed, modifier = Modifier.clickable(onClick = onClose))
        }
        OutlinedTextField(
            value = expr,
            onValueChange = { expr = it; result = MathEvaluator.evaluate(it) },
            label = { Text("e.g. sqrt(144)+sin(30)", fontSize = 10.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(result, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
            Text(
                "Pin",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MsColors.SelectBlue)
                    .clickable { if (expr.isNotBlank()) onPinToBoard("$expr $result") }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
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
                    center += dragAmount
                }
            }
    ) {
        drawRect(color = Color.Black.copy(alpha = 0.78f))
        drawCircle(color = Color.Transparent, radius = 180f, center = center, blendMode = BlendMode.Clear)
        drawCircle(color = MsColors.NeonGreen, radius = 182f, center = center, style = Stroke(width = 3.5f))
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

@Composable
fun DraggableSetSquareOverlay() {
    var posX by remember { mutableFloatStateOf(360f) }
    var posY by remember { mutableFloatStateOf(260f) }
    var rotDeg by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .graphicsLayer(rotationZ = rotDeg)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(180.dp)) {
            val w = size.width; val h = size.height
            val p = Path().apply {
                moveTo(0f, 0f); lineTo(0f, h); lineTo(w, h); close()
            }
            drawPath(p, Color(0xAA38BDF8))
            drawPath(p, MsColors.SelectBlue, style = Stroke(3f))
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xEBFFFFFF))
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("45°/90°", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MsColors.InkDark)
            Text("Rot+15°", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue, modifier = Modifier.clickable { rotDeg += 15f })
        }
    }
}
