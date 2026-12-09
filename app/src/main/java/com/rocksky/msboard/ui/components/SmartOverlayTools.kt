package com.rocksky.msboard.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.MathEvaluator
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun DraggableRulerOverlay(onDrawLine: ((Offset, Offset) -> Unit)? = null) {
    var posX by remember { mutableFloatStateOf(260f) }
    var posY by remember { mutableFloatStateOf(190f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .graphicsLayer(rotationZ = rotationDeg)
            .width(500.dp)
            .shadow(12.dp, RoundedCornerShape(10.dp), ambientColor = Color(0x440F172A))
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xD8FFFFFF), Color(0xC4E0F2FE), Color(0xD0BAE6FD))
                )
            )
            .border(
                1.5.dp,
                Brush.verticalGradient(listOf(Color.White, Color(0x9938BDF8))),
                RoundedCornerShape(10.dp)
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
            .padding(bottom = 5.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
            val w = size.width; val h = size.height
            // 3D Acrylic top bevel shine
            drawLine(Color(0xCCFFFFFF), Offset(0f, 2f), Offset(w, 2f), 3f)

            // Invisible embossed Doms/Apsara style "MsBoard" watermark
            val wmLayout = textMeasurer.measure(
                text = "MsBoard",
                style = TextStyle(
                    color = Color(0x1C0F172A),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 3.sp
                )
            )
            drawText(
                wmLayout,
                topLeft = Offset((w - wmLayout.size.width) / 2f, h * 0.44f)
            )

            // 0-15 cm + mm graduated ticks
            val totalMm = 150
            val step = w / totalMm.toFloat()
            for (i in 0..totalMm) {
                val x = i * step
                val tickH = when {
                    i % 10 == 0 -> 28f
                    i % 5 == 0 -> 20f
                    else -> 12f
                }
                drawLine(
                    color = Color(0xCC0F172A),
                    start = Offset(x, 0f),
                    end = Offset(x, tickH),
                    strokeWidth = if (i % 10 == 0) 2.2f else 1.1f
                )
                if (i % 10 == 0 && i in 10..140) {
                    val numLayout = textMeasurer.measure(
                        text = "${i / 10}",
                        style = TextStyle(color = Color(0xCC0F172A), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    )
                    drawText(numLayout, topLeft = Offset(x - numLayout.size.width / 2f, 30f))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${rotationDeg.roundToInt()}°", fontSize = 10.sp, color = MsColors.InkDark, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("⟲15°", fontSize = 11.sp, color = MsColors.SelectBlue, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { rotationDeg -= 15f })
                Text("⟳15°", fontSize = 11.sp, color = MsColors.SelectBlue, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { rotationDeg += 15f })
                if (onDrawLine != null) {
                    Text(
                        text = "✎",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MsColors.SelectBlue)
                            .clickable {
                                val rad = Math.toRadians(rotationDeg.toDouble())
                                val cx = posX + 360f
                                val cy = posY
                                val halfLen = 290f
                                val p1 = Offset((cx - halfLen * cos(rad)).toFloat(), (cy - halfLen * sin(rad)).toFloat())
                                val p2 = Offset((cx + halfLen * cos(rad)).toFloat(), (cy + halfLen * sin(rad)).toFloat())
                                onDrawLine(p1, p2)
                            }
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DraggableProtractorOverlay(onStampAngle: ((Offset, Float, Float) -> Unit)? = null) {
    var posX by remember { mutableFloatStateOf(380f) }
    var posY by remember { mutableFloatStateOf(250f) }
    var measuredDeg by remember { mutableFloatStateOf(45f) }
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(320.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(width = 320.dp, height = 170.dp)) {
            val w = size.width; val h = size.height
            // 3D Translucent Acrylic D-Protractor Body
            drawArc(
                brush = Brush.radialGradient(listOf(Color(0x99FFFFFF), Color(0xCCBAE6FD)), center = Offset(w / 2f, h)),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset.Zero,
                size = Size(w, h * 2f)
            )
            // Inner cutout arc
            drawArc(
                color = Color(0x44FFFFFF),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.24f, h * 0.48f),
                size = Size(w * 0.52f, h * 1.04f)
            )
            // Measured Angle Highlight
            drawArc(Color(0x442563EB), 180f, measuredDeg, true, Offset.Zero, Size(w, h * 2f))
            // 3D Bevel Rim
            drawArc(Color.White.copy(alpha = 0.85f), 180f, 180f, true, Offset(1.5f, 1.5f), Size(w - 3f, h * 2f - 3f), style = Stroke(3f))
            drawArc(MsColors.SelectBlue, 180f, 180f, true, Offset.Zero, Size(w, h * 2f), style = Stroke(2.5f))

            // Invisible embossed "MsBoard" watermark inside protractor
            val wmLayout = textMeasurer.measure(
                text = "MsBoard",
                style = TextStyle(
                    color = Color(0x200F172A),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 2.sp
                )
            )
            drawText(wmLayout, topLeft = Offset((w - wmLayout.size.width) / 2f, h * 0.62f))

            val cx = w / 2f; val cy = h; val rOuter = w / 2f
            for (deg in 0..180 step 5) {
                val rad = Math.toRadians(deg.toDouble())
                val len = when {
                    deg % 30 == 0 -> 24f
                    deg % 10 == 0 -> 16f
                    else -> 9f
                }
                drawLine(
                    Color(0xCC0F172A),
                    Offset((cx - rOuter * cos(rad)).toFloat(), (cy - rOuter * sin(rad)).toFloat()),
                    Offset((cx - (rOuter - len) * cos(rad)).toFloat(), (cy - (rOuter - len) * sin(rad)).toFloat()),
                    if (deg % 10 == 0) 2f else 1f
                )
            }
            // Precision Angle Needle
            val mRad = Math.toRadians(measuredDeg.toDouble())
            drawLine(
                MsColors.SelectBlue,
                Offset(cx, cy),
                Offset((cx - (rOuter - 12f) * cos(mRad)).toFloat(), (cy - (rOuter - 12f) * sin(mRad)).toFloat()),
                4f, StrokeCap.Round
            )
            drawCircle(MsColors.SelectBlue, 6f, Offset(cx, cy))
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xF2FFFFFF))
                .border(1.dp, MsColors.DockBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("${measuredDeg.roundToInt()}°", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
            Slider(
                value = measuredDeg,
                onValueChange = { measuredDeg = it },
                valueRange = 0f..180f,
                modifier = Modifier.width(120.dp).height(24.dp)
            )
            if (onStampAngle != null) {
                Text(
                    text = "✎",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MsColors.SelectBlue)
                        .clickable { onStampAngle(Offset(posX + 230f, posY + 250f), measuredDeg, 190f) }
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun InteractiveCompassOverlay(
    onDrawCircle: (Offset, Float) -> Unit
) {
    var center by remember { mutableStateOf(Offset(560f, 340f)) }
    var radiusPx by remember { mutableFloatStateOf(130f) }
    val sweepAnim = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .offset { IntOffset((center.x - radiusPx - 20f).roundToInt(), (center.y - radiusPx - 50f).roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    center += dragAmount
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val boxDp = ((radiusPx * 2f + 40f) / 2.1f).coerceIn(140f, 300f).dp
        Canvas(modifier = Modifier.size(boxDp)) {
            val c = Offset(size.width / 2f, size.height * 0.56f)
            val r = (size.minDimension * 0.42f)
            val sweepDeg = sweepAnim.value

            // Subtle guide circle + invisible embossed "MsBoard" watermark
            drawCircle(
                color = Color(0x332563EB),
                radius = r,
                center = c,
                style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
            )
            if (sweepDeg > 0f) {
                drawArc(
                    color = MsColors.SelectBlue,
                    startAngle = 0f,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                )
            }
            val wmLayout = textMeasurer.measure(
                text = "MsBoard",
                style = TextStyle(color = Color(0x1E0F172A), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
            )
            drawText(wmLayout, topLeft = Offset(c.x - wmLayout.size.width / 2f, c.y + r * 0.45f))

            // 3D Physical Metal + Acrylic Compass Assembly
            val angleRad = Math.toRadians(sweepDeg.toDouble())
            val pencilTip = Offset((c.x + r * cos(angleRad)).toFloat(), (c.y + r * sin(angleRad)).toFloat())
            val hingeTop = Offset((c.x + pencilTip.x) / 2f, c.y - r * 0.85f)

            // Top Knurled Handle (3D metallic gradient)
            drawLine(
                brush = Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFFE2E8F0), Color(0xFF334155))),
                start = Offset(hingeTop.x, hingeTop.y - 26f),
                end = hingeTop,
                strokeWidth = 10f,
                cap = StrokeCap.Round
            )
            // Left Needle Leg (3D Steel)
            drawLine(
                brush = Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFF475569))),
                start = hingeTop,
                end = c,
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )
            // Sharp Steel Point at Center
            drawCircle(Color(0xFF0F172A), 5f, c)
            drawCircle(MsColors.LightBlue, 2.5f, c)

            // Right Pencil-Holder Leg (3D Steel + Blue Acrylic Clamp)
            drawLine(
                brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF334155))),
                start = hingeTop,
                end = pencilTip,
                strokeWidth = 7f,
                cap = StrokeCap.Round
            )
            // Pencil tip
            drawCircle(MsColors.SelectBlue, 6f, pencilTip)
            // Hinge Joint Screw
            drawCircle(Color(0xFF1E293B), 10f, hingeTop)
            drawCircle(Color(0xFFE2E8F0), 6f, hingeTop)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xF2FFFFFF))
                .border(1.dp, MsColors.DockBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("${radiusPx.roundToInt()}px", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MsColors.InkDark)
            Slider(value = radiusPx, onValueChange = { radiusPx = it }, valueRange = 60f..320f, modifier = Modifier.width(100.dp).height(22.dp))
            Text(
                text = "◯",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(MsColors.SelectBlue)
                    .clickable {
                        scope.launch {
                            sweepAnim.snapTo(0f)
                            sweepAnim.animateTo(360f, tween(520))
                            onDrawCircle(center, radiusPx)
                            sweepAnim.snapTo(0f)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun DraggableSetSquareOverlay(onStampTriangle: ((List<Offset>) -> Unit)? = null) {
    var posX by remember { mutableFloatStateOf(360f) }
    var posY by remember { mutableFloatStateOf(240f) }
    var rotDeg by remember { mutableFloatStateOf(0f) }
    val textMeasurer = rememberTextMeasurer()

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
        Canvas(modifier = Modifier.size(200.dp)) {
            val w = size.width; val h = size.height
            val outer = Path().apply { moveTo(0f, 0f); lineTo(0f, h); lineTo(w, h); close() }
            drawPath(outer, Brush.linearGradient(listOf(Color(0xAAFFFFFF), Color(0xBBBAE6FD))))
            drawPath(outer, MsColors.SelectBlue, style = Stroke(3f, join = StrokeJoin.Round))
            // Inner acrylic cutout triangle
            val inner = Path().apply { moveTo(w * 0.16f, h * 0.36f); lineTo(w * 0.16f, h * 0.84f); lineTo(w * 0.64f, h * 0.84f); close() }
            drawPath(inner, Color(0x55FFFFFF))
            drawPath(inner, Color(0x882563EB), style = Stroke(1.8f))

            // Invisible embossed "MsBoard" watermark
            val wmLayout = textMeasurer.measure(
                text = "MsBoard",
                style = TextStyle(color = Color(0x200F172A), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
            )
            drawText(wmLayout, topLeft = Offset(w * 0.18f, h * 0.72f))
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xF2FFFFFF))
                .border(1.dp, MsColors.DockBorder, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("45°/90°", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MsColors.InkDark)
            Text("⟳15°", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue, modifier = Modifier.clickable { rotDeg += 15f })
            if (onStampTriangle != null) {
                Text(
                    text = "✎",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MsColors.SelectBlue)
                        .clickable {
                            val s = 220f
                            val pts = listOf(
                                Offset(posX, posY),
                                Offset(posX, posY + s),
                                Offset(posX + s, posY + s),
                                Offset(posX, posY)
                            )
                            onStampTriangle(pts)
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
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
            .shadow(14.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xF20F172A), Color(0xF21E293B))))
            .border(1.2.dp, MsColors.LightBlue, RoundedCornerShape(18.dp))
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
        Row(modifier = Modifier.width(190.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("TIMER", fontSize = 10.sp, color = MsColors.LightBlue, fontWeight = FontWeight.Bold)
            Text("✕", color = MsColors.DangerRed, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onClose))
        }
        Text("%02d:%02d".format(mins, secs), fontSize = 30.sp, color = Color.White, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(60 to "1m", 180 to "3m", 300 to "5m", 600 to "10m").forEach { (sec, lbl) ->
                Text(
                    text = lbl,
                    fontSize = 10.sp,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0x3338BDF8))
                        .clickable { running = false; secondsLeft = sec }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (running) "❚❚" else "▶", color = MsColors.NeonGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { running = !running }.padding(4.dp))
            Text("+1m", color = Color.White, fontSize = 11.sp, modifier = Modifier.clickable { secondsLeft += 60 }.padding(4.dp))
            Text("↺", color = Color(0xFF94A3B8), fontSize = 13.sp, modifier = Modifier.clickable { running = false; secondsLeft = 300 }.padding(4.dp))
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

    val keys = listOf(
        listOf("7", "8", "9", "/", "sin("),
        listOf("4", "5", "6", "*", "cos("),
        listOf("1", "2", "3", "-", "sqrt("),
        listOf("0", ".", "(", ")", "+")
    )

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(280.dp)
            .shadow(16.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF7FFFFFF))
            .border(1.2.dp, Color(0xFFCBD5E1), RoundedCornerShape(18.dp))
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
            Text("fx", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
            Text("✕", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.DangerRed, modifier = Modifier.clickable(onClick = onClose))
        }
        OutlinedTextField(
            value = expr,
            onValueChange = { expr = it; result = MathEvaluator.evaluate(it) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            keys.forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { k ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFFF1F5F9))
                                .clickable {
                                    expr += k
                                    result = MathEvaluator.evaluate(expr)
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(k, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MsColors.InkDark)
                        }
                    }
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(result, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue, modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "C",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MsColors.DangerRed,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFEE2E2))
                        .clickable { expr = ""; result = "= 0" }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Text(
                    "📌",
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MsColors.SelectBlue)
                        .clickable { if (expr.isNotBlank()) onPinToBoard("$expr $result") }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun FunctionPlotterWidget(
    onPlotToBoard: (String, List<Offset>) -> Unit,
    onClose: () -> Unit
) {
    var posX by remember { mutableFloatStateOf(360f) }
    var posY by remember { mutableFloatStateOf(80f) }
    var expr by remember { mutableStateOf("sin(x)") }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(300.dp)
            .shadow(16.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF7FFFFFF))
            .border(1.2.dp, MsColors.SelectBlue.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("f(x)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
            Text("✕", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.DangerRed, modifier = Modifier.clickable(onClick = onClose))
        }
        OutlinedTextField(
            value = expr,
            onValueChange = { expr = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("sin(x)", "cos(x)", "x^2", "x^3").forEach { preset ->
                Text(
                    text = preset,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MsColors.SelectBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(MsColors.SelectBlueBg)
                        .clickable { expr = preset }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MsColors.SelectBlue)
                .clickable {
                    val pts = ShapeUtils.buildFunctionPlotPoints(expr)
                    if (pts.isNotEmpty()) onPlotToBoard("y = $expr", pts)
                }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("✎", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ClassroomPickerWidget(
    studentNames: List<String>,
    onPinWinner: (String) -> Unit,
    onClose: () -> Unit
) {
    var posX by remember { mutableFloatStateOf(420f) }
    var posY by remember { mutableFloatStateOf(120f) }
    var picked by remember { mutableStateOf("?") }
    var rolling by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val pool = remember(studentNames) {
        if (studentNames.isNotEmpty()) studentNames else (1..40).map { "#$it" }
    }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(220.dp)
            .shadow(16.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xF50F172A), Color(0xF51E1B4B))))
            .border(1.2.dp, MsColors.AiPurpleStart, RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("🎲", fontSize = 12.sp)
            Text("✕", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.DangerRed, modifier = Modifier.clickable(onClick = onClose))
        }
        Text(picked, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MsColors.NeonGreen)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = if (rolling) "..." else "▶",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MsColors.SelectBlue)
                    .clickable(enabled = !rolling) {
                        rolling = true
                        scope.launch {
                            repeat(12) {
                                picked = pool[Random.nextInt(pool.size)]
                                delay(65L)
                            }
                            rolling = false
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            )
            Text(
                text = "📌",
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White)
                    .clickable { onPinWinner(picked) }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun TeamScoreboardWidget(onClose: () -> Unit) {
    var posX by remember { mutableFloatStateOf(700f) }
    var posY by remember { mutableFloatStateOf(80f) }
    var scoreA by remember { mutableIntStateOf(0) }
    var scoreB by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(220.dp)
            .shadow(14.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF5FFFFFF))
            .border(1.2.dp, Color(0xFFCBD5E1), RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("🏆", fontSize = 12.sp)
            Text("✕", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.DangerRed, modifier = Modifier.clickable(onClick = onClose))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("A", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
                Text("$scoreA", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MsColors.InkDark)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("+", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue, modifier = Modifier.clickable { scoreA++ }.padding(4.dp))
                    Text("−", fontSize = 14.sp, color = MsColors.TextMuted, modifier = Modifier.clickable { if (scoreA > 0) scoreA-- }.padding(4.dp))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("B", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MsColors.AiPurpleStart)
                Text("$scoreB", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = MsColors.InkDark)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("+", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MsColors.AiPurpleStart, modifier = Modifier.clickable { scoreB++ }.padding(4.dp))
                    Text("−", fontSize = 14.sp, color = MsColors.TextMuted, modifier = Modifier.clickable { if (scoreB > 0) scoreB-- }.padding(4.dp))
                }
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
                    center += dragAmount
                }
            }
    ) {
        drawRect(color = Color.Black.copy(alpha = 0.78f))
        drawCircle(color = Color.Transparent, radius = 190f, center = center, blendMode = BlendMode.Clear)
        drawCircle(color = MsColors.LightBlue, radius = 192f, center = center, style = Stroke(width = 3.5f))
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
                .background(Brush.verticalGradient(listOf(Color(0xF50F172A), Color(0xEE1E293B))))
                .border(1.5.dp, MsColors.SelectBlue)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        curtainHeightDp = (curtainHeightDp + dragAmount.y / density).coerceIn(48f, 900f)
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .size(width = 64.dp, height = 5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MsColors.LightBlue)
            )
        }
    }
}
