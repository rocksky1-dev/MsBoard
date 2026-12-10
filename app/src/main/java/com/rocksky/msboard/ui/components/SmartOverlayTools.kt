package com.rocksky.msboard.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.MathEvaluator
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun DraggableRulerOverlay(onDrawLine: ((Offset, Offset) -> Unit)? = null) {
    var posX by remember { mutableFloatStateOf(240f) }
    var posY by remember { mutableFloatStateOf(200f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var rulerSize by remember { mutableStateOf(IntSize(1050, 170)) }
    var drawStartX by remember { mutableStateOf<Float?>(null) }
    var drawEndX by remember { mutableStateOf<Float?>(null) }
    val textMeasurer = rememberTextMeasurer()

    val curOnDrawLine by rememberUpdatedState(onDrawLine)
    val curRot by rememberUpdatedState(rotationDeg)

    fun localTopEdgeToBoard(localX: Float): Offset {
        val w = rulerSize.width.toFloat().coerceAtLeast(1f)
        val h = rulerSize.height.toFloat().coerceAtLeast(1f)
        val cx = posX + w / 2f
        val cy = posY + h / 2f
        val dx = localX - w / 2f
        val dy = -h / 2f
        val rad = Math.toRadians(curRot.toDouble())
        val wx = cx + dx * cos(rad).toFloat() - dy * sin(rad).toFloat()
        val wy = cy + dx * sin(rad).toFloat() + dy * cos(rad).toFloat()
        return Offset(wx, wy)
    }

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .onSizeChanged { rulerSize = it }
            .graphicsLayer(rotationZ = rotationDeg)
            .width(520.dp)
            .shadow(14.dp, RoundedCornerShape(10.dp), ambientColor = Color(0x440F172A))
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE0FFFFFF), Color(0xCBE0F2FE), Color(0xD8BAE6FD))
                )
            )
            .border(
                1.5.dp,
                Brush.verticalGradient(listOf(Color.White, Color(0xAA38BDF8))),
                RoundedCornerShape(10.dp)
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    // Top 36% of ruler (cm tick zone) draws straight line along ruler edge!
                    val isEdgeDraw = curOnDrawLine != null && down.position.y <= size.height * 0.52f
                    if (isEdgeDraw) {
                        val sx = down.position.x.coerceIn(0f, size.width.toFloat())
                        drawStartX = sx
                        drawEndX = sx
                    }
                    var lastPos = down.position
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.pressed } ?: break
                        ch.consume()
                        if (isEdgeDraw) {
                            drawEndX = ch.position.x.coerceIn(0f, size.width.toFloat())
                        } else {
                            val delta = ch.position - lastPos
                            val rad = Math.toRadians(curRot.toDouble())
                            val wx = delta.x * cos(rad).toFloat() - delta.y * sin(rad).toFloat()
                            val wy = delta.x * sin(rad).toFloat() + delta.y * cos(rad).toFloat()
                            posX += wx
                            posY += wy
                            lastPos = ch.position - delta
                        }
                    }
                    if (isEdgeDraw && drawStartX != null && drawEndX != null) {
                        val sx = drawStartX!!
                        val ex = drawEndX!!
                        if (abs(ex - sx) > 8f) {
                            curOnDrawLine?.invoke(localTopEdgeToBoard(sx), localTopEdgeToBoard(ex))
                        }
                    }
                    drawStartX = null
                    drawEndX = null
                }
            }
            .padding(bottom = 5.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(72.dp)) {
            val w = size.width; val h = size.height
            // 3D Acrylic top bevel shine + subtle active drawing edge highlight
            drawRect(Color(0x2838BDF8), Offset.Zero, Size(w, h * 0.44f))
            drawLine(Color(0xCCFFFFFF), Offset(0f, 2f), Offset(w, 2f), 3f)

            // Live hand-drawn line preview along the cm edge
            if (drawStartX != null && drawEndX != null) {
                val sx = drawStartX!!
                val ex = drawEndX!!
                drawLine(MsColors.SelectBlue, Offset(sx, 3f), Offset(ex, 3f), 6f, StrokeCap.Round)
                val cmLen = (abs(ex - sx) / w) * 15f
                val badge = textMeasurer.measure(
                    text = String.format("%.1f cm", cmLen),
                    style = TextStyle(color = MsColors.SelectBlue, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                )
                drawText(badge, topLeft = Offset(((sx + ex) / 2f - badge.size.width / 2f).coerceIn(4f, w - badge.size.width - 4f), h * 0.48f))
            } else {
                // Invisible embossed Doms/Apsara style "MsBoard" watermark
                val wmLayout = textMeasurer.measure(
                    text = "MsBoard",
                    style = TextStyle(
                        color = Color(0x1E0F172A),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 3.sp
                    )
                )
                drawText(wmLayout, topLeft = Offset((w - wmLayout.size.width) / 2f, h * 0.48f))
            }

            // 0-15 cm + mm graduated ticks with clear cm numbers
            val totalMm = 150
            val padX = 14f
            val scaleW = w - padX * 2f
            val step = scaleW / totalMm.toFloat()
            for (i in 0..totalMm) {
                val x = padX + i * step
                val tickH = when {
                    i % 10 == 0 -> 26f
                    i % 5 == 0 -> 18f
                    else -> 11f
                }
                drawLine(
                    color = Color(0xDD0F172A),
                    start = Offset(x, 0f),
                    end = Offset(x, tickH),
                    strokeWidth = if (i % 10 == 0) 2.2f else 1.1f
                )
                if (i % 10 == 0) {
                    val cmNum = i / 10
                    val label = if (cmNum == 15) "15cm" else "$cmNum"
                    val numLayout = textMeasurer.measure(
                        text = label,
                        style = TextStyle(color = Color(0xDD0F172A), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    )
                    drawText(
                        numLayout,
                        topLeft = Offset((x - numLayout.size.width / 2f).coerceIn(2f, w - numLayout.size.width - 2f), 27f)
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${rotationDeg.roundToInt()}° • Drag top cm edge to draw", fontSize = 9.5.sp, color = MsColors.InkDark, fontWeight = FontWeight.SemiBold)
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
                                curOnDrawLine?.invoke(localTopEdgeToBoard(14f), localTopEdgeToBoard(rulerSize.width - 14f))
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
    var posX by remember { mutableFloatStateOf(370f) }
    var posY by remember { mutableFloatStateOf(230f) }
    var measuredDeg by remember { mutableFloatStateOf(45f) }
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
            .width(340.dp)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    posX += dragAmount.x
                    posY += dragAmount.y
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(modifier = Modifier.size(width = 340.dp, height = 180.dp)) {
            val w = size.width; val h = size.height
            // 3D Translucent Acrylic D-Protractor Body
            drawArc(
                brush = Brush.radialGradient(listOf(Color(0xA6FFFFFF), Color(0xCCBAE6FD)), center = Offset(w / 2f, h)),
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
                topLeft = Offset(w * 0.25f, h * 0.50f),
                size = Size(w * 0.50f, h)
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
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 2.sp
                )
            )
            drawText(wmLayout, topLeft = Offset((w - wmLayout.size.width) / 2f, h * 0.68f))

            val cx = w / 2f; val cy = h; val rOuter = w / 2f
            for (deg in 0..180 step 5) {
                val rad = Math.toRadians(deg.toDouble())
                val len = when {
                    deg % 30 == 0 -> 24f
                    deg % 10 == 0 -> 16f
                    else -> 9f
                }
                drawLine(
                    Color(0xDD0F172A),
                    Offset((cx - rOuter * cos(rad)).toFloat(), (cy - rOuter * sin(rad)).toFloat()),
                    Offset((cx - (rOuter - len) * cos(rad)).toFloat(), (cy - (rOuter - len) * sin(rad)).toFloat()),
                    if (deg % 10 == 0) 2f else 1f
                )
                // Printed degree numbers 0, 10, 20, ..., 180 along outer scale
                if (deg % 20 == 0 || deg == 90) {
                    val labelR = rOuter - 36f
                    val tx = (cx - labelR * cos(rad)).toFloat()
                    val ty = (cy - labelR * sin(rad)).toFloat()
                    val degLayout = textMeasurer.measure(
                        text = "$deg",
                        style = TextStyle(color = Color(0xDD0F172A), fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    )
                    drawText(
                        degLayout,
                        topLeft = Offset(
                            (tx - degLayout.size.width / 2f).coerceIn(4f, w - degLayout.size.width - 4f),
                            (ty - degLayout.size.height / 2f).coerceIn(4f, h - degLayout.size.height - 2f)
                        )
                    )
                }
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
                        .clickable { onStampAngle(Offset(posX + 240f, posY + 250f), measuredDeg, 190f) }
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun InteractiveCompassOverlay(
    onDrawCircle: (Offset, Float) -> Unit,
    onDrawArc: ((List<Offset>) -> Unit)? = null
) {
    var needleCenter by remember { mutableStateOf(Offset(580f, 360f)) }
    var radiusPx by remember { mutableFloatStateOf(140f) }
    var pencilAngleDeg by remember { mutableFloatStateOf(20f) }
    var lockRadius by remember { mutableStateOf(false) }

    val liveArcPoints = remember { mutableStateListOf<Offset>() }
    val sweepAnim = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    val curOnDrawCircle by rememberUpdatedState(onDrawCircle)
    val curOnDrawArc by rememberUpdatedState(onDrawArc)
    val curLockRadius by rememberUpdatedState(lockRadius)

    fun computeHingeAndTip(c: Offset, r: Float, angleDeg: Float): Pair<Offset, Offset> {
        val rad = Math.toRadians(angleDeg.toDouble())
        val tip = Offset(c.x + r * cos(rad).toFloat(), c.y + r * sin(rad).toFloat())
        val legH = max(145f, r * 0.95f)
        val midX = (c.x + tip.x) / 2f
        val midY = (c.y + tip.y) / 2f - legH
        return Offset(midX, midY) to tip
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val (hingeTop, pencilTip) = computeHingeAndTip(needleCenter, radiusPx, pencilAngleDeg)
                        val clampPos = Offset(
                            hingeTop.x + (pencilTip.x - hingeTop.x) * 0.68f,
                            hingeTop.y + (pencilTip.y - hingeTop.y) * 0.68f
                        )
                        val distHinge = hypot(down.position.x - hingeTop.x, down.position.y - hingeTop.y)
                        val distTip = hypot(down.position.x - pencilTip.x, down.position.y - pencilTip.y)
                        val distCenter = hypot(down.position.x - needleCenter.x, down.position.y - needleCenter.y)
                        val distClamp = hypot(down.position.x - clampPos.x, down.position.y - clampPos.y)

                        val mode = when {
                            distTip <= 76f -> 2 // Rotate pencil tip to draw clean arc/circle at locked radius
                            distClamp <= 64f -> 3 // Drag clamp to adjust radius cleanly WITHOUT drawing
                            distHinge <= 76f || distCenter <= 58f -> 1 // Move entire compass
                            else -> 0
                        }
                        if (mode == 0) return@awaitEachGesture

                        down.consume()
                        liveArcPoints.clear()
                        var lastPos = down.position
                        var prevDeg = pencilAngleDeg
                        var totalSweepDeg = 0f
                        if (mode == 2) {
                            val initRad = Math.toRadians(pencilAngleDeg.toDouble())
                            liveArcPoints.add(Offset(needleCenter.x + radiusPx * cos(initRad).toFloat(), needleCenter.y + radiusPx * sin(initRad).toFloat()))
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val ch = event.changes.firstOrNull { it.pressed } ?: break
                            ch.consume()
                            val pt = ch.position
                            val delta = pt - lastPos
                            lastPos = pt

                            if (mode == 1) {
                                needleCenter += delta
                            } else if (mode == 3) {
                                val dx = pt.x - needleCenter.x
                                val dy = pt.y - needleCenter.y
                                radiusPx = hypot(dx, dy).coerceIn(50f, 340f)
                            } else if (mode == 2) {
                                val dx = pt.x - needleCenter.x
                                val dy = pt.y - needleCenter.y
                                val newDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                var stepDeg = newDeg - prevDeg
                                if (stepDeg > 180f) stepDeg -= 360f
                                if (stepDeg < -180f) stepDeg += 360f
                                totalSweepDeg += stepDeg
                                prevDeg = newDeg
                                pencilAngleDeg = newDeg
                                val rad = Math.toRadians(newDeg.toDouble())
                                val arcPt = Offset(
                                    needleCenter.x + radiusPx * cos(rad).toFloat(),
                                    needleCenter.y + radiusPx * sin(rad).toFloat()
                                )
                                val prev = liveArcPoints.lastOrNull()
                                if (prev == null || hypot(arcPt.x - prev.x, arcPt.y - prev.y) > 3f) {
                                    liveArcPoints.add(arcPt)
                                }
                            }
                        }

                        if (mode == 2 && liveArcPoints.size >= 3) {
                            if (abs(totalSweepDeg) >= 290f || curOnDrawArc == null) {
                                curOnDrawCircle(needleCenter, radiusPx)
                            } else {
                                curOnDrawArc?.invoke(liveArcPoints.toList())
                            }
                        }
                        liveArcPoints.clear()
                    }
                }
        ) {
            val activeDeg = if (sweepAnim.isRunning) sweepAnim.value else pencilAngleDeg
            val (hingeTop, pencilTip) = computeHingeAndTip(needleCenter, radiusPx, activeDeg)

            // Subtle guide circle around needle center
            drawCircle(
                color = Color(0x302563EB),
                radius = radiusPx,
                center = needleCenter,
                style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f))
            )

            // Live pencil arc while rotating compass leg
            if (liveArcPoints.size >= 2) {
                val p = Path().apply {
                    moveTo(liveArcPoints.first().x, liveArcPoints.first().y)
                    for (i in 1 until liveArcPoints.size) lineTo(liveArcPoints[i].x, liveArcPoints[i].y)
                }
                drawPath(p, MsColors.SelectBlue, style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            if (sweepAnim.isRunning && sweepAnim.value > 0f) {
                drawArc(
                    color = MsColors.SelectBlue,
                    startAngle = 0f,
                    sweepAngle = sweepAnim.value,
                    useCenter = false,
                    topLeft = Offset(needleCenter.x - radiusPx, needleCenter.y - radiusPx),
                    size = Size(radiusPx * 2f, radiusPx * 2f),
                    style = Stroke(width = 4f, cap = StrokeCap.Round)
                )
            }

            // Embossed MsBoard watermark
            val wmLayout = textMeasurer.measure(
                text = "MsBoard",
                style = TextStyle(color = Color(0x180F172A), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, fontStyle = FontStyle.Italic)
            )
            drawText(wmLayout, topLeft = Offset(needleCenter.x - wmLayout.size.width / 2f, needleCenter.y + 18f))

            // 1. Left Metallic Chrome Needle Leg
            drawLine(
                brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFF334155))),
                start = hingeTop,
                end = needleCenter,
                strokeWidth = 9f,
                cap = StrokeCap.Round
            )
            // Steel needle tip
            drawCircle(Color(0xFF0F172A), 5.5f, needleCenter)
            drawCircle(Color(0xFF38BDF8), 2.5f, needleCenter)

            // 2. Right Metallic Chrome Leg + Knurled Pencil Clamp (1000391095.jpg style)
            val clampPos = Offset(
                hingeTop.x + (pencilTip.x - hingeTop.x) * 0.68f,
                hingeTop.y + (pencilTip.y - hingeTop.y) * 0.68f
            )
            drawLine(
                brush = Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8), Color(0xFF334155))),
                start = hingeTop,
                end = clampPos,
                strokeWidth = 9f,
                cap = StrokeCap.Round
            )
            // Silver Knurled Clamp Collar + Thumb Screw
            drawCircle(Color(0xFF64748B), 10f, clampPos)
            drawCircle(Color(0xFFE2E8F0), 6.5f, clampPos)
            // Blue-Wooden Pencil inside clamp down to pencilTip
            drawLine(
                brush = Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8))),
                start = Offset(clampPos.x + (clampPos.x - pencilTip.x) * 0.35f, clampPos.y + (clampPos.y - pencilTip.y) * 0.35f),
                end = pencilTip,
                strokeWidth = 8.5f,
                cap = StrokeCap.Round
            )
            // Pencil wood tip + graphite point
            drawCircle(Color(0xFFFDE68A), 6.5f, pencilTip)
            drawCircle(MsColors.SelectBlue, 3.5f, pencilTip)
            // Drag ring around pencil tip
            drawCircle(Color(0x552563EB), 18f, pencilTip, style = Stroke(2f))

            // 3. Top Blue Ribbed Plastic Hinge ("Click to move" - 1000391095.jpg)
            drawLine(
                color = Color(0xFF1D4ED8),
                start = Offset(hingeTop.x, hingeTop.y - 34f),
                end = Offset(hingeTop.x, hingeTop.y - 8f),
                strokeWidth = 13f,
                cap = StrokeCap.Round
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1E40AF))),
                topLeft = Offset(hingeTop.x - 16f, hingeTop.y - 16f),
                size = Size(32f, 30f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            // Metallic Cross-Screw on Hinge
            drawCircle(Color(0xFFE2E8F0), 7.5f, hingeTop)
            drawLine(Color(0xFF475569), Offset(hingeTop.x - 4f, hingeTop.y), Offset(hingeTop.x + 4f, hingeTop.y), 2f)
            drawLine(Color(0xFF475569), Offset(hingeTop.x, hingeTop.y - 4f), Offset(hingeTop.x, hingeTop.y + 4f), 2f)

            // Live Radius in cm badge
            val rCm = radiusPx / 36f
            val rBadge = textMeasurer.measure(
                text = String.format("r = %.1f cm", rCm),
                style = TextStyle(color = MsColors.SelectBlue, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            )
            drawText(rBadge, topLeft = Offset((needleCenter.x + pencilTip.x) / 2f - rBadge.size.width / 2f, (needleCenter.y + pencilTip.y) / 2f - 22f))
        }

        // Compact Floating Controls Pill anchored under compass needle
        Row(
            modifier = Modifier
                .offset { IntOffset((needleCenter.x - 120f).roundToInt(), (needleCenter.y + radiusPx + 18f).roundToInt().coerceAtMost(640)) }
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF5FFFFFF))
                .border(1.dp, MsColors.DockBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "−",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MsColors.SelectBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF1F5F9))
                    .clickable { radiusPx = (radiusPx - 18f).coerceIn(50f, 340f) }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Text(String.format("%.1f cm", radiusPx / 36f), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MsColors.InkDark)
            Text(
                text = "+",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MsColors.SelectBlue,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFF1F5F9))
                    .clickable { radiusPx = (radiusPx + 18f).coerceIn(50f, 340f) }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
            Text(
                text = "◯",
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MsColors.SelectBlue)
                    .clickable {
                        scope.launch {
                            sweepAnim.snapTo(0f)
                            sweepAnim.animateTo(360f, tween(520))
                            curOnDrawCircle(needleCenter, radiusPx)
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
