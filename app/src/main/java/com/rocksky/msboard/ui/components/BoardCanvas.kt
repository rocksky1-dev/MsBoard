package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.model.Board3DObject
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.DockTool
import com.rocksky.msboard.model.EraserMode
import com.rocksky.msboard.model.Model3DKind
import com.rocksky.msboard.model.PenInputMode
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BoardCanvas(
    page: BoardPage,
    activeTool: DockTool,
    penStyle: PenStyle,
    penInputMode: PenInputMode,
    activeColor: Color,
    strokeWidth: Float,
    penOpacity: Float,
    eraserMode: EraserMode,
    activeShapeKind: ShapeKind,
    shapeDashed: Boolean,
    splitMode: Boolean,
    palmEraserEnabled: Boolean,
    touchLockEnabled: Boolean,
    pressureSensitivityEnabled: Boolean,
    canvasZoom: Float,
    canvasPan: Offset,
    onTransformCanvas: (Float, Offset) -> Unit,
    selectedStrokeId: Long?,
    onSelectStroke: (Long?) -> Unit,
    onMoveStroke: (Long, Offset) -> Unit,
    onAddStroke: (BoardStroke) -> Unit,
    onShapeDetectedCandidate: (BoardStroke, List<Offset>) -> Unit,
    onEraseAt: (Offset, Float) -> Unit,
    onExpireLasers: (Long) -> Unit,
    onRotate3D: (Long, Float, Float) -> Unit,
    onMove3D: (Long, Offset) -> Unit,
    onMoveText: (Long, Offset) -> Unit,
    onDeleteText: (Long) -> Unit,
    onMoveImage: (Long, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePoints = remember { mutableStateListOf<Offset>() }
    var lastPressure by remember { mutableFloatStateOf(1f) }
    var shapeStart by remember { mutableStateOf<Offset?>(null) }
    var shapeEnd by remember { mutableStateOf<Offset?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var palmEraserCenter by remember { mutableStateOf<Offset?>(null) }

    LaunchedEffect(page.strokes) {
        while (page.strokes.any { it.penStyle == PenStyle.LASER }) {
            nowMs = System.currentTimeMillis()
            onExpireLasers(nowMs)
            delay(40L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        val pressedCount = pressed.size
                        val hasStylus = pressed.any { it.type == PointerType.Stylus }
                        val isPalmOrThreeFinger = palmEraserEnabled && !touchLockEnabled && !hasStylus && (pressedCount >= 3 || pressed.any { it.pressure > 0.96f })

                        if (isPalmOrThreeFinger && pressed.isNotEmpty()) {
                            val avgX = pressed.map { it.position.x }.average().toFloat()
                            val avgY = pressed.map { it.position.y }.average().toFloat()
                            val center = Offset(avgX, avgY)
                            palmEraserCenter = center
                            onEraseAt(center, 78f)
                            event.changes.forEach { it.consume() }
                        } else {
                            palmEraserCenter = null
                            if (!touchLockEnabled && pressedCount == 2) {
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoom != 1f || pan != Offset.Zero) {
                                    onTransformCanvas(zoom, pan)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                    palmEraserCenter = null
                }
            }
            .graphicsLayer(
                scaleX = canvasZoom,
                scaleY = canvasZoom,
                translationX = canvasPan.x,
                translationY = canvasPan.y
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(activeTool, penStyle, penInputMode, activeColor, strokeWidth, penOpacity, eraserMode, activeShapeKind, shapeDashed, selectedStrokeId, touchLockEnabled, pressureSensitivityEnabled) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (touchLockEnabled) return@detectDragGestures
                            when (activeTool) {
                                DockTool.SELECT -> {
                                    val hit = page.strokes.lastOrNull { stroke ->
                                        stroke.points.any { p -> hypot(p.x - offset.x, p.y - offset.y) <= 32f }
                                    }
                                    onSelectStroke(hit?.id)
                                }
                                DockTool.ERASER -> onEraseAt(offset, eraserMode.radius)
                                DockTool.SHAPES -> {
                                    if (activeShapeKind == ShapeKind.AUTO) {
                                        activePoints.clear()
                                        activePoints.add(offset)
                                    } else {
                                        shapeStart = offset
                                        shapeEnd = offset
                                    }
                                }
                                DockTool.PEN -> {
                                    activePoints.clear()
                                    activePoints.add(offset)
                                }
                                else -> Unit
                            }
                        },
                        onDrag = { change, dragAmount ->
                            if (touchLockEnabled) return@detectDragGestures
                            change.consume()
                            val pt = change.position
                            when (activeTool) {
                                DockTool.SELECT -> selectedStrokeId?.let { onMoveStroke(it, dragAmount) }
                                DockTool.ERASER -> onEraseAt(pt, eraserMode.radius)
                                DockTool.SHAPES -> {
                                    if (activeShapeKind == ShapeKind.AUTO) {
                                        val last = activePoints.lastOrNull()
                                        if (last == null || hypot(pt.x - last.x, pt.y - last.y) > 2.5f) activePoints.add(pt)
                                    } else {
                                        shapeEnd = pt
                                    }
                                }
                                DockTool.PEN -> {
                                    lastPressure = change.pressure
                                    val last = activePoints.lastOrNull()
                                    if (last == null || hypot(pt.x - last.x, pt.y - last.y) > 2.5f) activePoints.add(pt)
                                }
                                else -> Unit
                            }
                        },
                        onDragEnd = {
                            if (activeTool == DockTool.PEN && activePoints.isNotEmpty()) {
                                val finalW = if (pressureSensitivityEnabled && lastPressure > 0f && lastPressure < 0.99f) {
                                    (strokeWidth * (0.5f + lastPressure)).coerceIn(2f, 36f)
                                } else strokeWidth
                                val pts = activePoints.toList()
                                val stroke = BoardStroke(
                                    id = System.nanoTime(),
                                    points = pts,
                                    color = activeColor,
                                    width = finalW,
                                    opacity = penOpacity,
                                    penStyle = penStyle
                                )
                                onAddStroke(stroke)
                                if (penInputMode == PenInputMode.SHAPE_DETECTION) {
                                    val recognized = ShapeUtils.recognizeFreehand(pts)
                                    if (recognized !== pts && recognized.size != pts.size) {
                                        onShapeDetectedCandidate(stroke, recognized)
                                    }
                                }
                            } else if (activeTool == DockTool.SHAPES) {
                                if (activeShapeKind == ShapeKind.AUTO && activePoints.isNotEmpty()) {
                                    onAddStroke(
                                        BoardStroke(
                                            id = System.nanoTime(),
                                            points = ShapeUtils.recognizeFreehand(activePoints.toList()),
                                            color = activeColor,
                                            width = strokeWidth,
                                            opacity = penOpacity,
                                            dashed = shapeDashed
                                        )
                                    )
                                } else if (shapeStart != null && shapeEnd != null) {
                                    onAddStroke(
                                        BoardStroke(
                                            id = System.nanoTime(),
                                            points = ShapeUtils.buildShapePoints(activeShapeKind, shapeStart!!, shapeEnd!!),
                                            color = activeColor,
                                            width = strokeWidth,
                                            opacity = penOpacity,
                                            dashed = shapeDashed
                                        )
                                    )
                                }
                            }
                            activePoints.clear()
                            shapeStart = null
                            shapeEnd = null
                        },
                        onDragCancel = {
                            activePoints.clear()
                            shapeStart = null
                            shapeEnd = null
                        }
                    )
                }
        ) {
            drawBackground(page.background)
            page.backgroundBitmap?.let { bmp ->
                val imgBmp = bmp.asImageBitmap()
                drawImage(
                    image = imgBmp,
                    dstSize = androidx.compose.ui.unit.IntSize(size.width.roundToInt(), size.height.roundToInt())
                )
            }

            if (splitMode) {
                val midX = size.width / 2f
                drawLine(MsColors.SelectBlue.copy(alpha = 0.45f), Offset(midX, 0f), Offset(midX, size.height), 3f)
            }

            for (stroke in page.strokes) {
                val alphaOverride = if (stroke.penStyle == PenStyle.LASER) {
                    val age = (nowMs - stroke.createdAtMs).coerceAtLeast(0L)
                    (1f - age / 2200f).coerceIn(0f, 1f)
                } else 1f
                if (alphaOverride > 0.02f) {
                    drawBoardStroke(
                        points = stroke.points,
                        color = stroke.color,
                        width = stroke.width,
                        opacity = stroke.opacity,
                        style = stroke.penStyle,
                        dashed = stroke.dashed,
                        alphaMul = alphaOverride,
                        isSelected = stroke.id == selectedStrokeId
                    )
                }
            }

            if (activePoints.isNotEmpty()) {
                drawBoardStroke(activePoints, activeColor, strokeWidth, penOpacity, penStyle, false, 1f, false)
            }

            if (shapeStart != null && shapeEnd != null && activeShapeKind != ShapeKind.AUTO) {
                val pts = ShapeUtils.buildShapePoints(activeShapeKind, shapeStart!!, shapeEnd!!)
                drawBoardStroke(pts, activeColor, strokeWidth, penOpacity, PenStyle.NORMAL, shapeDashed, 0.85f, false)
            }

            for (model in page.models3D) {
                draw3DModel(model)
            }

            // Palm / 3-Finger Circular Eraser HUD
            palmEraserCenter?.let { pc ->
                val r = 78f
                drawCircle(Color(0x28EF4444), radius = r, center = pc)
                drawCircle(
                    color = Color(0xFFEF4444),
                    radius = r,
                    center = pc,
                    style = Stroke(width = 4f)
                )
                drawCircle(
                    color = Color(0xAA38BDF8),
                    radius = r - 10f,
                    center = pc,
                    style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f))
                )
                drawCircle(Color(0x88EF4444), radius = 6f, center = pc)
            }
        }

        // 3D Model Touch Hitboxes
        page.models3D.forEach { model ->
            Box(
                modifier = Modifier
                    .offset { IntOffset((model.center.x - 180f).roundToInt(), (model.center.y - 180f).roundToInt()) }
                    .size(160.dp)
                    .pointerInput(model.id, activeTool) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (activeTool == DockTool.SELECT) onMove3D(model.id, dragAmount)
                            else onRotate3D(model.id, dragAmount.x * 0.01f, dragAmount.y * 0.01f)
                        }
                    }
            )
        }

        // Inserted Images
        page.images.forEach { img ->
            Image(
                bitmap = img.bitmap.asImageBitmap(),
                contentDescription = "Board Image",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .offset { IntOffset(img.position.x.roundToInt(), img.position.y.roundToInt()) }
                    .size(img.sizeDp.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MsColors.DockBorder, RoundedCornerShape(12.dp))
                    .pointerInput(img.id) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (!img.isLocked) onMoveImage(img.id, dragAmount)
                        }
                    }
            )
        }

        // Board Text Items & Sticky Notes
        page.textItems.forEach { item ->
            val mod = Modifier
                .offset { IntOffset(item.position.x.roundToInt(), item.position.y.roundToInt()) }
                .pointerInput(item.id) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (!item.isLocked) onMoveText(item.id, dragAmount)
                    }
                }
            if (item.bgColor != null) {
                Box(
                    modifier = mod
                        .shadow(6.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.bgColor)
                        .widthIn(min = 120.dp, max = 360.dp)
                        .padding(12.dp)
                ) {
                    Text(
                        text = item.text,
                        color = item.color,
                        fontSize = item.fontSizeSp.sp,
                        fontWeight = if (item.isBold) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(end = 18.dp)
                    )
                    Text(
                        text = "x",
                        color = MsColors.DangerRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopEnd).clickable { onDeleteText(item.id) }
                    )
                }
            } else {
                Text(
                    text = item.text,
                    color = item.color,
                    fontSize = item.fontSizeSp.sp,
                    fontWeight = if (item.isBold) FontWeight.Bold else FontWeight.Normal,
                    modifier = mod.widthIn(max = 680.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawBackground(bg: BoardBackground) {
    val color = when (bg) {
        BoardBackground.DARK_SLATE -> Color(0xFF0F172A)
        BoardBackground.BLACKBOARD -> Color(0xFF0F2419)
        else -> Color.White
    }
    drawRect(color)

    when (bg) {
        BoardBackground.LIGHT_GRID, BoardBackground.GRAPH_PAPER, BoardBackground.MATH_GRID -> {
            val step = if (bg == BoardBackground.GRAPH_PAPER) 26f else 48f
            val lineColor = if (bg == BoardBackground.GRAPH_PAPER) Color(0xFFDBEAFE) else Color(0xFFE2E8F0)
            var x = 0f
            while (x < size.width) { drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = 0f
            while (y < size.height) { drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1f); y += step }
        }
        BoardBackground.DOTTED -> {
            val step = 40f
            var x = step
            while (x < size.width) {
                var y = step
                while (y < size.height) { drawCircle(Color(0xFFCBD5E1), 2.2f, Offset(x, y)); y += step }
                x += step
            }
        }
        BoardBackground.RULED -> {
            var y = 54f
            while (y < size.height) { drawLine(Color(0xFFCBD5E1), Offset(0f, y), Offset(size.width, y), 1.5f); y += 54f }
        }
        BoardBackground.MUSIC_SHEET -> {
            var staffY = 100f
            while (staffY < size.height - 80f) {
                for (l in 0..4) {
                    val y = staffY + l * 16f
                    drawLine(Color(0xFF94A3B8), Offset(40f, y), Offset(size.width - 40f, y), 1.3f)
                }
                staffY += 140f
            }
        }
        BoardBackground.ISOMETRIC -> {
            val step = 56f
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(Color(0xFFE2E8F0), Offset(x, 0f), Offset(x + size.height * 0.58f, size.height), 1f)
                drawLine(Color(0xFFE2E8F0), Offset(x, 0f), Offset(x - size.height * 0.58f, size.height), 1f)
                x += step
            }
        }
        else -> Unit
    }
}

private fun DrawScope.drawBoardStroke(
    points: List<Offset>,
    color: Color,
    width: Float,
    opacity: Float,
    style: PenStyle,
    dashed: Boolean,
    alphaMul: Float,
    isSelected: Boolean
) {
    if (points.size == 1) {
        drawCircle(color.copy(alpha = opacity * alphaMul), width / 2f, points.first())
        return
    }
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size - 1) {
            val mid = Offset((points[i].x + points[i + 1].x) / 2f, (points[i].y + points[i + 1].y) / 2f)
            quadraticBezierTo(points[i].x, points[i].y, mid.x, mid.y)
        }
        lineTo(points.last().x, points.last().y)
    }

    if (isSelected) {
        drawPath(path, MsColors.SelectBlue.copy(alpha = 0.25f), style = Stroke(width = width + 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    val dashEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f) else null
    val finalAlpha = (opacity * alphaMul).coerceIn(0f, 1f)

    when (style) {
        PenStyle.NEON, PenStyle.LASER -> {
            val base = if (style == PenStyle.LASER) Color(0xFFEF4444) else color
            drawPath(path, base.copy(alpha = 0.28f * finalAlpha), style = Stroke(width * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, base.copy(alpha = 0.95f * finalAlpha), style = Stroke(width * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        PenStyle.HIGHLIGHTER -> {
            drawPath(path, color.copy(alpha = 0.35f * alphaMul), style = Stroke(width * 3.0f, cap = StrokeCap.Square, join = StrokeJoin.Round))
        }
        PenStyle.MARKER -> {
            drawPath(path, color.copy(alpha = finalAlpha), style = Stroke(width * 1.45f, cap = StrokeCap.Square, join = StrokeJoin.Round, pathEffect = dashEffect))
        }
        PenStyle.PENCIL -> {
            drawPath(path, color.copy(alpha = 0.72f * finalAlpha), style = Stroke(width * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect))
        }
        PenStyle.CALLIGRAPHY -> {
            drawPath(path, color.copy(alpha = finalAlpha), style = Stroke(width * 1.3f, cap = StrokeCap.Butt, join = StrokeJoin.Miter, pathEffect = dashEffect))
        }
        PenStyle.BRUSH -> {
            drawPath(path, color.copy(alpha = 0.92f * finalAlpha), style = Stroke(width * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, color.copy(alpha = 0.45f * finalAlpha), style = Stroke(width * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        PenStyle.NORMAL -> {
            drawPath(path, color.copy(alpha = finalAlpha), style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dashEffect))
        }
    }
}

private fun DrawScope.draw3DModel(model: Board3DObject) {
    val s = model.size
    val verts = mutableListOf<Triple<Float, Float, Float>>()
    val edges = mutableListOf<Pair<Int, Int>>()

    when (model.kind) {
        Model3DKind.CUBE -> {
            verts.addAll(listOf(
                Triple(-s, -s, -s), Triple(s, -s, -s), Triple(s, s, -s), Triple(-s, s, -s),
                Triple(-s, -s, s), Triple(s, -s, s), Triple(s, s, s), Triple(-s, s, s)
            ))
            edges.addAll(listOf(0 to 1, 1 to 2, 2 to 3, 3 to 0, 4 to 5, 5 to 6, 6 to 7, 7 to 4, 0 to 4, 1 to 5, 2 to 6, 3 to 7))
        }
        Model3DKind.PYRAMID -> {
            verts.addAll(listOf(
                Triple(0f, -s * 1.15f, 0f),
                Triple(-s, s * 0.85f, -s), Triple(s, s * 0.85f, -s), Triple(s, s * 0.85f, s), Triple(-s, s * 0.85f, s)
            ))
            edges.addAll(listOf(0 to 1, 0 to 2, 0 to 3, 0 to 4, 1 to 2, 2 to 3, 3 to 4, 4 to 1))
        }
        Model3DKind.OCTAHEDRON -> {
            verts.addAll(listOf(
                Triple(0f, -s * 1.2f, 0f), Triple(0f, s * 1.2f, 0f),
                Triple(-s, 0f, 0f), Triple(s, 0f, 0f), Triple(0f, 0f, -s), Triple(0f, 0f, s)
            ))
            edges.addAll(listOf(0 to 2, 0 to 3, 0 to 4, 0 to 5, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 2 to 4, 4 to 3, 3 to 5, 5 to 2))
        }
        Model3DKind.PRISM -> {
            verts.addAll(listOf(
                Triple(0f, -s, -s), Triple(-s, s, -s), Triple(s, s, -s),
                Triple(0f, -s, s), Triple(-s, s, s), Triple(s, s, s)
            ))
            edges.addAll(listOf(0 to 1, 1 to 2, 2 to 0, 3 to 4, 4 to 5, 5 to 3, 0 to 3, 1 to 4, 2 to 5))
        }
        Model3DKind.DNA_HELIX -> {
            val steps = 16
            for (i in 0 until steps) {
                val t = i * 0.45f
                val y = (i - steps / 2f) * (s * 0.16f)
                val r = s * 0.55f
                verts.add(Triple(r * cos(t), y, r * sin(t)))
                verts.add(Triple(-r * cos(t), y, -r * sin(t)))
                val idx = i * 2
                edges.add(idx to idx + 1)
                if (i > 0) {
                    edges.add(idx - 2 to idx)
                    edges.add(idx - 1 to idx + 1)
                }
            }
        }
        Model3DKind.ATOM_MODEL, Model3DKind.SOLAR_SYSTEM -> {
            verts.add(Triple(0f, 0f, 0f))
            val rings = 3
            val segs = 18
            for (rIdx in 0 until rings) {
                val baseIdx = verts.size
                val rad = if (model.kind == Model3DKind.SOLAR_SYSTEM) s * (0.45f + rIdx * 0.32f) else s * 0.95f
                val tilt = rIdx * 1.05f
                for (i in 0 until segs) {
                    val a = (2.0 * PI * i / segs).toFloat()
                    val x = rad * cos(a)
                    val z = rad * sin(a) * cos(tilt)
                    val y = rad * sin(a) * sin(tilt)
                    verts.add(Triple(x, y, z))
                    edges.add((baseIdx + i) to (baseIdx + (i + 1) % segs))
                }
            }
        }
        Model3DKind.WATER_MOLECULE -> {
            verts.addAll(listOf(
                Triple(0f, -s * 0.25f, 0f),
                Triple(-s * 0.85f, s * 0.45f, 0f),
                Triple(s * 0.85f, s * 0.45f, 0f)
            ))
            edges.addAll(listOf(0 to 1, 0 to 2))
        }
        Model3DKind.EARTH_GLOBE, Model3DKind.HUMAN_HEART, Model3DKind.ELECTRIC_MOTOR, Model3DKind.PENDULUM, Model3DKind.PLANT_CELL, Model3DKind.VOLCANO -> {
            val segs = 16
            for (ring in listOf(-0.55f, 0f, 0.55f)) {
                val baseIdx = verts.size
                val r = s * cos(ring * 1.2f)
                val y = s * sin(ring * 1.2f)
                for (i in 0 until segs) {
                    val a = (2.0 * PI * i / segs).toFloat()
                    verts.add(Triple(r * cos(a), y, r * sin(a)))
                    edges.add((baseIdx + i) to (baseIdx + (i + 1) % segs))
                }
            }
        }
    }

    val cy = cos(model.yawRad)
    val sy = sin(model.yawRad)
    val cp = cos(model.pitchRad)
    val sp = sin(model.pitchRad)

    val projected = verts.map { (vx, vy, vz) ->
        val x1 = vx * cy - vz * sy
        val z1 = vx * sy + vz * cy
        val y2 = vy * cp - z1 * sp
        val z2 = vy * sp + z1 * cp
        val factor = 520f / (520f + z2)
        Offset(model.center.x + x1 * factor, model.center.y + y2 * factor)
    }

    for ((a, b) in edges) {
        drawLine(model.color, projected[a], projected[b], strokeWidth = 4f, cap = StrokeCap.Round)
    }
    projected.forEach { pt ->
        drawCircle(MsColors.AiPurpleStart, radius = 5f, center = pt)
    }
}
