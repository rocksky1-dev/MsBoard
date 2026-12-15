package com.rocksky.msboard.ui.tools

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rocksky.msboard.ai.GraphEngine
import com.rocksky.msboard.ai.GraphSpec
import com.rocksky.msboard.ai.GraphStyle
import com.rocksky.msboard.audio.SoundEffects
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun InteractiveGraphPopup(
    spec: GraphSpec,
    isLoading: Boolean,
    onSpecChange: (GraphSpec) -> Unit,
    onInsertToBoard: (Bitmap) -> Unit,
    onClose: () -> Unit
) {
    var traceXNorm by remember { mutableFloatStateOf(0.55f) }
    var showTrace by remember { mutableStateOf(true) }
    var panMode by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x88040812))
            .zIndex(76f)
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.88f)
                .shadow(28.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x6600D2FF))
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF0E172A), Color(0xFF070C17))))
                .border(1.5.dp, Color(0x6638BDF8), RoundedCornerShape(24.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(spec.style.accentHex)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("f(x)", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                    Column {
                        Text(spec.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Interactive 2D Grapher • Touch graph to inspect (x, y)", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0284C7))
                            .clickable {
                                SoundEffects.playClick()
                                val bmp = GraphEngine.renderGraphToBitmap(spec)
                                onInsertToBoard(bmp)
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text("+ Insert to Board", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B))
                            .border(1.dp, Color(0x4494A3B8), CircleShape)
                            .clickable {
                                SoundEffects.playClick()
                                onClose()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }

            // Top Small Bar: y = f(x) + X Range + Y Range selectors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF131D31))
                    .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Editable Equation Input
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0B1324))
                        .border(1.dp, Color(0x5538BDF8), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("y =", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    BasicTextField(
                        value = spec.expression,
                        onValueChange = { onSpecChange(spec.copy(expression = it, title = "${spec.style.label}: y = $it")) },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.width(140.dp)
                    )
                }

                // X Range Small Control Bar
                RangeSmallControl(
                    axis = "X",
                    minVal = spec.xMin,
                    maxVal = spec.xMax,
                    presets = listOf(
                        "-2π..2π" to (-6.28f to 6.28f),
                        "-5..5" to (-5f to 5f),
                        "-10..10" to (-10f to 10f),
                        "0..10" to (0f to 10f)
                    ),
                    onChange = { mn, mx -> onSpecChange(spec.copy(xMin = mn, xMax = mx)) }
                )

                // Y Range Small Control Bar
                RangeSmallControl(
                    axis = "Y",
                    minVal = spec.yMin,
                    maxVal = spec.yMax,
                    presets = listOf(
                        "-2..2" to (-2f to 2f),
                        "-5..5" to (-5f to 5f),
                        "-10..10" to (-10f to 10f),
                        "0..12" to (0f to 12f)
                    ),
                    onChange = { mn, mx -> onSpecChange(spec.copy(yMin = mn, yMax = mx)) }
                )
            }

            // 14 Realistic 2D Graph Styles Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GraphStyle.values().forEach { st ->
                    val selected = st == spec.style
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(st.accentHex) else Color(0xFF172338))
                            .border(1.dp, if (selected) Color.White.copy(alpha = 0.7f) else Color(0x2894A3B8), RoundedCornerShape(10.dp))
                            .clickable {
                                SoundEffects.playClick()
                                onSpecChange(
                                    spec.copy(
                                        style = st,
                                        expression = st.defaultExpr,
                                        title = "${st.label}: y = ${st.defaultExpr}",
                                        xMin = st.xMin,
                                        xMax = st.xMax,
                                        yMin = st.yMin,
                                        yMax = st.yMax
                                    )
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = st.label,
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Main 2D Graph Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF070D19))
                    .border(1.2.dp, Color(0x3338BDF8), RoundedCornerShape(18.dp))
            ) {
                if (isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = Color(0xFF38BDF8), modifier = Modifier.size(38.dp))
                            Text("AI is reading your equation & building 2D Graph...", color = Color(0xFFCBD5E1), fontSize = 13.sp)
                        }
                    }
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(spec, panMode) {
                                detectTapGestures { pos ->
                                    traceXNorm = (pos.x / size.width.toFloat()).coerceIn(0.06f, 0.96f)
                                    showTrace = true
                                }
                            }
                            .pointerInput(spec, panMode) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    if (panMode) {
                                        val dxVal = -(dragAmount.x / size.width.coerceAtLeast(1)) * (spec.xMax - spec.xMin)
                                        val dyVal = (dragAmount.y / size.height.coerceAtLeast(1)) * (spec.yMax - spec.yMin)
                                        onSpecChange(
                                            spec.copy(
                                                xMin = spec.xMin + dxVal,
                                                xMax = spec.xMax + dxVal,
                                                yMin = spec.yMin + dyVal,
                                                yMax = spec.yMax + dyVal
                                            )
                                        )
                                    } else {
                                        traceXNorm = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.96f)
                                        showTrace = true
                                    }
                                }
                            }
                    ) {
                        drawRealistic2DGraph(spec, traceXNorm, showTrace)
                    }

                    // Floating Graph Controls: Trace / Pan & Zoom / + / - / Reset
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xCC0F172A))
                            .border(1.dp, Color(0x4438BDF8), RoundedCornerShape(12.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (!panMode) Color(0xFF0284C7) else Color(0xFF1E293B))
                                .clickable { panMode = false; showTrace = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Trace", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (panMode) Color(0xFF0284C7) else Color(0xFF1E293B))
                                .clickable { panMode = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Pan", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .clickable {
                                    val cx = (spec.xMin + spec.xMax) * 0.5f
                                    val cy = (spec.yMin + spec.yMax) * 0.5f
                                    val hx = ((spec.xMax - spec.xMin) * 0.35f).coerceAtLeast(0.4f)
                                    val hy = ((spec.yMax - spec.yMin) * 0.35f).coerceAtLeast(0.4f)
                                    onSpecChange(spec.copy(xMin = cx - hx, xMax = cx + hx, yMin = cy - hy, yMax = cy + hy))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("+", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .clickable {
                                    val cx = (spec.xMin + spec.xMax) * 0.5f
                                    val cy = (spec.yMin + spec.yMax) * 0.5f
                                    val hx = ((spec.xMax - spec.xMin) * 0.72f).coerceAtMost(100f)
                                    val hy = ((spec.yMax - spec.yMin) * 0.72f).coerceAtMost(100f)
                                    onSpecChange(spec.copy(xMin = cx - hx, xMax = cx + hx, yMin = cy - hy, yMax = cy + hy))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("−", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .clickable {
                                    onSpecChange(
                                        spec.copy(
                                            xMin = spec.style.xMin,
                                            xMax = spec.style.xMax,
                                            yMin = spec.style.yMin,
                                            yMax = spec.style.yMax
                                        )
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Reset", color = Color(0xFF7DD3FC), fontSize = 10.5.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RangeSmallControl(
    axis: String,
    minVal: Float,
    maxVal: Float,
    presets: List<Pair<String, Pair<Float, Float>>>,
    onChange: (Float, Float) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0B1324))
            .border(1.dp, Color(0x3394A3B8), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("$axis:", color = Color(0xFF7DD3FC), fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1E293B))
                .clickable {
                    SoundEffects.playClick()
                    val span = (maxVal - minVal) * 0.25f
                    onChange((minVal - span).coerceAtLeast(-100f), (maxVal + span).coerceAtMost(100f))
                }
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) { Text("−", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }

        Text(
            "[${"%.1f".format(minVal)}, ${"%.1f".format(maxVal)}]",
            color = Color(0xFFE2E8F0),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1E293B))
                .clickable {
                    SoundEffects.playClick()
                    val span = (maxVal - minVal) * 0.18f
                    if (maxVal - minVal > 1.2f) onChange(minVal + span, maxVal - span)
                }
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) { Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp) }

        presets.forEach { (lbl, pair) ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF172554))
                    .clickable {
                        SoundEffects.playClick()
                        onChange(pair.first, pair.second)
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) { Text(lbl, color = Color(0xFF93C5FD), fontSize = 10.5.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

private fun DrawScope.drawRealistic2DGraph(spec: GraphSpec, traceXNorm: Float, showTrace: Boolean) {
    val w = size.width
    val h = size.height
    val padL = 62f; val padR = 28f; val padT = 30f; val padB = 42f
    val plotW = (w - padL - padR).coerceAtLeast(40f)
    val plotH = (h - padT - padB).coerceAtLeast(40f)

    fun mapX(x: Float) = padL + ((x - spec.xMin) / (spec.xMax - spec.xMin)) * plotW
    fun mapY(y: Float) = padT + (1f - (y - spec.yMin) / (spec.yMax - spec.yMin)) * plotH

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(148, 163, 184)
        textSize = 21f
        typeface = Typeface.DEFAULT_BOLD
    }

    // Major + Minor Gridlines
    for (i in 0..10) {
        val gx = padL + plotW * (i / 10f)
        drawLine(Color(0x2238BDF8), Offset(gx, padT), Offset(gx, padT + plotH), strokeWidth = if (i % 2 == 0) 1.6f else 0.8f)
        if (i % 2 == 0) {
            val xv = spec.xMin + (spec.xMax - spec.xMin) * (i / 10f)
            drawContext.canvas.nativeCanvas.drawText("%.1f".format(xv), gx - 16f, padT + plotH + 26f, labelPaint)
        }
    }
    for (j in 0..8) {
        val gy = padT + plotH * (j / 8f)
        drawLine(Color(0x2238BDF8), Offset(padL, gy), Offset(padL + plotW, gy), strokeWidth = if (j % 2 == 0) 1.6f else 0.8f)
        if (j % 2 == 0) {
            val yv = spec.yMax - (spec.yMax - spec.yMin) * (j / 8f)
            drawContext.canvas.nativeCanvas.drawText("%.1f".format(yv), 10f, gy + 7f, labelPaint)
        }
    }

    // X & Y Axes
    if (0f in spec.xMin..spec.xMax) {
        val zx = mapX(0f)
        drawLine(Color(0xFFCBD5E1), Offset(zx, padT), Offset(zx, padT + plotH), strokeWidth = 3f)
    }
    if (0f in spec.yMin..spec.yMax) {
        val zy = mapY(0f)
        drawLine(Color(0xFFCBD5E1), Offset(padL, zy), Offset(padL + plotW, zy), strokeWidth = 3f)
    }

    val accent = Color(spec.style.accentHex)

    // Style-specific realistic rendering
    when (spec.style) {
        GraphStyle.BAR_CHART -> {
            val bars = 10
            val bw = (plotW / bars) * 0.65f
            val baseZeroY = mapY(0f.coerceIn(spec.yMin, spec.yMax))
            for (b in 0 until bars) {
                val xv = spec.xMin + (spec.xMax - spec.xMin) * ((b + 0.5f) / bars)
                val yv = GraphEngine.evaluateMath(spec.expression, xv.toDouble()).toFloat()
                if (yv.isFinite()) {
                    val sy = mapY(yv).coerceIn(padT, padT + plotH)
                    val bx = mapX(xv) - bw * 0.5f
                    val topY = min(sy, baseZeroY)
                    val rectH = abs(baseZeroY - sy).coerceAtLeast(4f)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.45f))),
                        topLeft = Offset(bx, topY),
                        size = Size(bw, rectH),
                        cornerRadius = CornerRadius(8f)
                    )
                }
            }
        }

        GraphStyle.SCATTER_FIT -> {
            // Regression line + scatter dots
            val linePath = Path()
            var started = false
            for (k in 0..80) {
                val xv = spec.xMin + (spec.xMax - spec.xMin) * (k / 80f)
                val yv = GraphEngine.evaluateMath(spec.expression, xv.toDouble()).toFloat()
                if (yv.isFinite()) {
                    val sy = mapY(yv).coerceIn(padT, padT + plotH)
                    if (!started) { linePath.moveTo(mapX(xv), sy); started = true } else linePath.lineTo(mapX(xv), sy)
                }
            }
            drawPath(linePath, accent, style = Stroke(4f, cap = StrokeCap.Round))
            for (p in 0..14) {
                val xv = spec.xMin + (spec.xMax - spec.xMin) * (p / 14f)
                val yv = GraphEngine.evaluateMath(spec.expression, xv.toDouble()).toFloat()
                if (yv.isFinite()) {
                    val jitter = sin(p * 2.7f) * (spec.yMax - spec.yMin) * 0.08f
                    val py = mapY(yv + jitter).coerceIn(padT, padT + plotH)
                    drawCircle(Color(0xFFFEF08A), 7f, Offset(mapX(xv), py))
                }
            }
        }

        GraphStyle.POLAR_ROSE -> {
            val cx = padL + plotW * 0.5f
            val cy = padT + plotH * 0.5f
            val maxR = min(plotW, plotH) * 0.42f
            drawCircle(Color(0x3338BDF8), maxR, Offset(cx, cy), style = Stroke(2f))
            drawCircle(Color(0x2238BDF8), maxR * 0.5f, Offset(cx, cy), style = Stroke(1.5f))
            val path = Path()
            for (deg in 0..360) {
                val theta = deg * (PI / 180.0)
                val rVal = GraphEngine.evaluateMath(spec.expression, theta).toFloat()
                if (rVal.isFinite()) {
                    val rPx = (rVal / max(1f, abs(spec.yMax))) * maxR
                    val px = cx + rPx * cos(theta).toFloat()
                    val py = cy - rPx * sin(theta).toFloat()
                    if (deg == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
            }
            drawPath(path, accent.copy(alpha = 0.35f), style = Stroke(12f, cap = StrokeCap.Round))
            drawPath(path, accent, style = Stroke(4f, cap = StrokeCap.Round))
        }

        else -> {
            val steps = 320
            val path = Path()
            val fillPath = Path()
            val zeroY = mapY(0f.coerceIn(spec.yMin, spec.yMax))
            var started = false
            var lastX = padL
            for (k in 0..steps) {
                val xv = spec.xMin + (spec.xMax - spec.xMin) * (k / steps.toFloat())
                val yv = GraphEngine.evaluateMath(spec.expression, xv.toDouble()).toFloat()
                if (yv.isFinite() && yv in (spec.yMin - 30f)..(spec.yMax + 30f)) {
                    val sx = mapX(xv)
                    val sy = mapY(yv).coerceIn(padT, padT + plotH)
                    if (!started) {
                        path.moveTo(sx, sy)
                        fillPath.moveTo(sx, zeroY)
                        fillPath.lineTo(sx, sy)
                        started = true
                    } else {
                        path.lineTo(sx, sy)
                        fillPath.lineTo(sx, sy)
                    }
                    lastX = sx
                } else {
                    started = false
                }
            }
            if (started) {
                fillPath.lineTo(lastX, zeroY)
                fillPath.close()
                drawPath(
                    fillPath,
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = if (spec.style == GraphStyle.AREA_INTEGRAL) 0.32f else 0.18f), Color.Transparent),
                        startY = padT,
                        endY = padT + plotH
                    )
                )
            }
            // 3-layer realistic neon glow
            drawPath(path, accent.copy(alpha = 0.20f), style = Stroke(24f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, accent.copy(alpha = 0.45f), style = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, accent, style = Stroke(5.0f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, Color.White.copy(alpha = 0.70f), style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }

    // Interactive Crosshair Inspector
    if (showTrace && spec.style != GraphStyle.POLAR_ROSE) {
        val tracePxX = (traceXNorm * w).coerceIn(padL, padL + plotW)
        val xv = spec.xMin + ((tracePxX - padL) / plotW) * (spec.xMax - spec.xMin)
        val yv = GraphEngine.evaluateMath(spec.expression, xv.toDouble()).toFloat()
        if (yv.isFinite()) {
            val tracePxY = mapY(yv).coerceIn(padT, padT + plotH)
            drawLine(Color(0x66FEF08A), Offset(tracePxX, padT), Offset(tracePxX, padT + plotH), strokeWidth = 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
            drawLine(Color(0x66FEF08A), Offset(padL, tracePxY), Offset(padL + plotW, tracePxY), strokeWidth = 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
            drawCircle(Color(0x66FEF08A), 14f, Offset(tracePxX, tracePxY))
            drawCircle(Color.White, 6f, Offset(tracePxX, tracePxY))

            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(254, 240, 138)
                textSize = 23f
                typeface = Typeface.DEFAULT_BOLD
            }
            drawContext.canvas.nativeCanvas.drawText(
                "(${"%.2f".format(xv)}, ${"%.2f".format(yv)})",
                (tracePxX + 12f).coerceAtMost(w - 170f),
                (tracePxY - 14f).coerceAtLeast(padT + 24f),
                badgePaint
            )
        }
    }
}
