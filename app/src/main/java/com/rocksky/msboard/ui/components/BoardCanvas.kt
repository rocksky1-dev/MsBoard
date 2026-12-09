package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.model.BoardSketchfabModel
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.DockTool
import com.rocksky.msboard.model.EraserMode
import com.rocksky.msboard.model.PenInputMode
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class SelectDragMode {
    NONE,
    MOVE,
    RESIZE
}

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
    onScaleStroke: (Long, Float) -> Unit,
    onAddStroke: (BoardStroke) -> Unit,
    onShapeDetectedCandidate: (BoardStroke, List<Offset>) -> Unit,
    onEraseAt: (Offset, Float) -> Unit,
    onExpireLasers: (Long) -> Unit,
    onMoveSketchfab: (Long, Offset) -> Unit,
    onResizeSketchfab: (Long, Float) -> Unit,
    onToggleLockSketchfab: (Long) -> Unit,
    onDeleteSketchfab: (Long) -> Unit,
    onMoveText: (Long, Offset) -> Unit,
    onDeleteText: (Long) -> Unit,
    onMoveImage: (Long, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePoints = remember { mutableStateListOf<Offset>() }
    val activePointWidths = remember { mutableStateListOf<Float>() }
    var shapeStart by remember { mutableStateOf<Offset?>(null) }
    var shapeEnd by remember { mutableStateOf<Offset?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var palmEraserCenter by remember { mutableStateOf<Offset?>(null) }

    // Always keep fresh references inside pointerInput without restarting active gestures
    val currentPageState by rememberUpdatedState(page)
    val currentToolState by rememberUpdatedState(activeTool)
    val currentPenStyleState by rememberUpdatedState(penStyle)
    val currentPenInputModeState by rememberUpdatedState(penInputMode)
    val currentColorState by rememberUpdatedState(activeColor)
    val currentStrokeWidthState by rememberUpdatedState(strokeWidth)
    val currentPenOpacityState by rememberUpdatedState(penOpacity)
    val currentEraserModeState by rememberUpdatedState(eraserMode)
    val currentShapeKindState by rememberUpdatedState(activeShapeKind)
    val currentShapeDashedState by rememberUpdatedState(shapeDashed)
    val currentPalmEnabledState by rememberUpdatedState(palmEraserEnabled)
    val currentTouchLockedState by rememberUpdatedState(touchLockEnabled)
    val currentPressureEnabledState by rememberUpdatedState(pressureSensitivityEnabled)
    val currentSelectedIdState by rememberUpdatedState(selectedStrokeId)

    val onTransformCanvasState by rememberUpdatedState(onTransformCanvas)
    val onSelectStrokeState by rememberUpdatedState(onSelectStroke)
    val onMoveStrokeState by rememberUpdatedState(onMoveStroke)
    val onScaleStrokeState by rememberUpdatedState(onScaleStroke)
    val onAddStrokeState by rememberUpdatedState(onAddStroke)
    val onShapeCandidateState by rememberUpdatedState(onShapeDetectedCandidate)
    val onEraseAtState by rememberUpdatedState(onEraseAt)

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
            .graphicsLayer(
                scaleX = canvasZoom,
                scaleY = canvasZoom,
                translationX = canvasPan.x,
                translationY = canvasPan.y
            )
    ) {
        val cachedBgBitmap = remember(page.backgroundBitmap) { page.backgroundBitmap?.asImageBitmap() }

        // Layer 1: Static Committed Background + Strokes (only redraws on commit/erase/select)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBackground(page.background)
            cachedBgBitmap?.let { imgBmp ->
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
                        pointWidths = stroke.pointWidths,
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
        }

        // Layer 2: Ultra-Fast Active Ink & Gesture Layer (0ms zero-lag drawing)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (currentTouchLockedState) return@awaitEachGesture

                        var multiTouchMode = false
                        var selectDragMode = SelectDragMode.NONE
                        var activeSelectedId: Long? = currentSelectedIdState
                        var lastSinglePos = down.position
                        var lastMoveTimeMs = System.currentTimeMillis()
                        var smoothedWidth = currentStrokeWidthState

                        // Check if initial down is already a stylus eraser
                        if (currentPalmEnabledState && down.type == PointerType.Eraser) {
                            multiTouchMode = true
                            palmEraserCenter = down.position
                            onEraseAtState(down.position, 74f)
                        } else {
                            // Instant zero-slop response on finger/stylus down
                            when (currentToolState) {
                                DockTool.PEN -> {
                                    activePoints.clear()
                                    activePointWidths.clear()
                                    val initW = computeDynamicWidth(
                                        baseWidth = currentStrokeWidthState,
                                        pressure = down.pressure,
                                        speedPxPerMs = 0f,
                                        prevWidth = currentStrokeWidthState,
                                        pressureEnabled = currentPressureEnabledState
                                    )
                                    smoothedWidth = initW
                                    activePoints.add(down.position)
                                    activePointWidths.add(initW)
                                }
                                DockTool.ERASER -> {
                                    onEraseAtState(down.position, currentEraserModeState.radius)
                                }
                                DockTool.SHAPES -> {
                                    if (currentShapeKindState == ShapeKind.AUTO) {
                                        activePoints.clear()
                                        activePointWidths.clear()
                                        activePoints.add(down.position)
                                        activePointWidths.add(currentStrokeWidthState)
                                    } else {
                                        shapeStart = down.position
                                        shapeEnd = down.position
                                    }
                                }
                                DockTool.SELECT -> {
                                    val selStroke = currentPageState.strokes.firstOrNull { it.id == currentSelectedIdState }
                                    val selBounds = selStroke?.let { computeStrokeBounds(it.points, 22f) }
                                    if (selStroke != null && selBounds != null && isNearCornerHandle(down.position, selBounds)) {
                                        activeSelectedId = selStroke.id
                                        selectDragMode = SelectDragMode.RESIZE
                                    } else {
                                        val hit = findHitStroke(currentPageState.strokes, down.position)
                                        activeSelectedId = hit?.id
                                        onSelectStrokeState(hit?.id)
                                        selectDragMode = if (hit != null) SelectDragMode.MOVE else SelectDragMode.NONE
                                    }
                                }
                                else -> Unit
                            }
                        }

                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            val pressedCount = pressed.size
                            if (pressedCount == 0) break

                            val hasStylus = pressed.any { it.type == PointerType.Stylus }
                            val isStylusEraser = pressed.any { it.type == PointerType.Eraser }
                            // Palm Eraser triggers ONLY on 3+ finger/palm contact or Stylus Eraser — never on single-finger pressure=1.0
                            val isPalmOrThreeFinger = currentPalmEnabledState && !currentTouchLockedState && !hasStylus &&
                                (pressedCount >= 3 || isStylusEraser)

                            if (isPalmOrThreeFinger) {
                                multiTouchMode = true
                                activePoints.clear()
                                activePointWidths.clear()
                                shapeStart = null
                                shapeEnd = null
                                val avgX = pressed.map { it.position.x }.average().toFloat()
                                val avgY = pressed.map { it.position.y }.average().toFloat()
                                val center = Offset(avgX, avgY)
                                palmEraserCenter = center
                                onEraseAtState(center, 74f)
                                event.changes.forEach { it.consume() }
                            } else if (pressedCount == 2) {
                                multiTouchMode = true
                                palmEraserCenter = null
                                activePoints.clear()
                                activePointWidths.clear()
                                shapeStart = null
                                shapeEnd = null
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoom != 1f || pan != Offset.Zero) {
                                    onTransformCanvasState(zoom, pan)
                                    event.changes.forEach { it.consume() }
                                }
                            } else if (!multiTouchMode && pressedCount == 1) {
                                palmEraserCenter = null
                                val change = pressed.first()
                                change.consume()
                                val pt = change.position
                                val now = System.currentTimeMillis()
                                val dt = (now - lastMoveTimeMs).coerceAtLeast(1L).toFloat()
                                val dist = hypot(pt.x - lastSinglePos.x, pt.y - lastSinglePos.y)
                                val delta = pt - lastSinglePos
                                lastSinglePos = pt
                                lastMoveTimeMs = now

                                when (currentToolState) {
                                    DockTool.SELECT -> {
                                        val id = activeSelectedId
                                        if (id != null && dist > 0.3f) {
                                            if (selectDragMode == SelectDragMode.RESIZE) {
                                                val s = currentPageState.strokes.firstOrNull { it.id == id }
                                                val bounds = s?.let { computeStrokeBounds(it.points, 0f) }
                                                if (bounds != null) {
                                                    val center = Offset((bounds.left + bounds.right) / 2f, (bounds.top + bounds.bottom) / 2f)
                                                    val prevDist = hypot(pt.x - delta.x - center.x, pt.y - delta.y - center.y).coerceAtLeast(24f)
                                                    val newDist = hypot(pt.x - center.x, pt.y - center.y).coerceAtLeast(24f)
                                                    val factor = (newDist / prevDist).coerceIn(0.85f, 1.18f)
                                                    onScaleStrokeState(id, factor)
                                                }
                                            } else if (selectDragMode == SelectDragMode.MOVE) {
                                                onMoveStrokeState(id, delta)
                                            }
                                        }
                                    }
                                    DockTool.ERASER -> {
                                        onEraseAtState(pt, currentEraserModeState.radius)
                                    }
                                    DockTool.SHAPES -> {
                                        if (currentShapeKindState == ShapeKind.AUTO) {
                                            val last = activePoints.lastOrNull()
                                            if (last == null || hypot(pt.x - last.x, pt.y - last.y) > 1.4f) {
                                                activePoints.add(pt)
                                                activePointWidths.add(currentStrokeWidthState)
                                            }
                                        } else {
                                            shapeEnd = pt
                                        }
                                    }
                                    DockTool.PEN -> {
                                        val last = activePoints.lastOrNull()
                                        if (last == null || hypot(pt.x - last.x, pt.y - last.y) > 1.2f) {
                                            val speed = dist / dt
                                            val nextW = computeDynamicWidth(
                                                baseWidth = currentStrokeWidthState,
                                                pressure = change.pressure,
                                                speedPxPerMs = speed,
                                                prevWidth = smoothedWidth,
                                                pressureEnabled = currentPressureEnabledState
                                            )
                                            smoothedWidth = nextW
                                            activePoints.add(pt)
                                            activePointWidths.add(nextW)
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        palmEraserCenter = null

                        // Finalize stroke or shape if gesture wasn't cancelled by multi-touch
                        if (!multiTouchMode) {
                            if (currentToolState == DockTool.PEN && activePoints.isNotEmpty()) {
                                val pts = activePoints.toList()
                                val widths = activePointWidths.toList()
                                val avgW = if (widths.isNotEmpty()) widths.average().toFloat() else currentStrokeWidthState
                                val stroke = BoardStroke(
                                    id = System.nanoTime(),
                                    points = pts,
                                    color = currentColorState,
                                    width = avgW,
                                    opacity = currentPenOpacityState,
                                    penStyle = currentPenStyleState,
                                    pointWidths = if (currentPressureEnabledState) widths else emptyList()
                                )
                                onAddStrokeState(stroke)
                                if (currentPenInputModeState == PenInputMode.SHAPE_DETECTION) {
                                    val recognized = ShapeUtils.recognizeFreehand(pts)
                                    if (recognized !== pts && recognized.size != pts.size) {
                                        onShapeCandidateState(stroke, recognized)
                                    }
                                }
                            } else if (currentToolState == DockTool.SHAPES) {
                                if (currentShapeKindState == ShapeKind.AUTO && activePoints.isNotEmpty()) {
                                    onAddStrokeState(
                                        BoardStroke(
                                            id = System.nanoTime(),
                                            points = ShapeUtils.recognizeFreehand(activePoints.toList()),
                                            color = currentColorState,
                                            width = currentStrokeWidthState,
                                            opacity = currentPenOpacityState,
                                            dashed = currentShapeDashedState
                                        )
                                    )
                                } else if (shapeStart != null && shapeEnd != null) {
                                    val s = shapeStart!!
                                    val e = shapeEnd!!
                                    if (hypot(e.x - s.x, e.y - s.y) > 4f) {
                                        onAddStrokeState(
                                            BoardStroke(
                                                id = System.nanoTime(),
                                                points = ShapeUtils.buildShapePoints(currentShapeKindState, s, e),
                                                color = currentColorState,
                                                width = currentStrokeWidthState,
                                                opacity = currentPenOpacityState,
                                                dashed = currentShapeDashedState
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        activePoints.clear()
                        activePointWidths.clear()
                        shapeStart = null
                        shapeEnd = null
                    }
                }
        ) {
            if (activePoints.isNotEmpty()) {
                drawBoardStroke(
                    points = activePoints,
                    pointWidths = if (pressureSensitivityEnabled) activePointWidths else emptyList(),
                    color = activeColor,
                    width = strokeWidth,
                    opacity = penOpacity,
                    style = penStyle,
                    dashed = false,
                    alphaMul = 1f,
                    isSelected = false
                )
            }

            if (shapeStart != null && shapeEnd != null && activeShapeKind != ShapeKind.AUTO) {
                val pts = ShapeUtils.buildShapePoints(activeShapeKind, shapeStart!!, shapeEnd!!)
                drawBoardStroke(pts, emptyList(), activeColor, strokeWidth, penOpacity, PenStyle.NORMAL, shapeDashed, 0.85f, false)
            }

            // Sleek Frosted Light-Blue Glass Palm / 3-Finger Circular Eraser HUD
            palmEraserCenter?.let { pc ->
                val r = 74f
                drawCircle(Color(0x2238BDF8), radius = r, center = pc)
                drawCircle(
                    color = Color(0xCC2563EB),
                    radius = r,
                    center = pc,
                    style = Stroke(width = 3f)
                )
                drawCircle(
                    color = Color(0xBBFFFFFF),
                    radius = r - 7f,
                    center = pc,
                    style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
                )
                drawCircle(Color(0xAA2563EB), radius = 5f, center = pc)
            }
        }

        // Real Interactive Sketchfab 3D Models (WebGL)
        page.sketchfabModels.forEach { sfModel ->
            SketchfabModelOverlay(
                model = sfModel,
                onMove = { delta -> onMoveSketchfab(sfModel.id, delta) },
                onResize = { deltaDp -> onResizeSketchfab(sfModel.id, deltaDp) },
                onToggleLock = { onToggleLockSketchfab(sfModel.id) },
                onDelete = { onDeleteSketchfab(sfModel.id) }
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
                    .border(
                        width = if (activeTool == DockTool.SELECT) 2.dp else 1.dp,
                        color = if (activeTool == DockTool.SELECT) MsColors.SelectBlue.copy(alpha = 0.65f) else MsColors.DockBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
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

private data class StrokeBounds(val left: Float, val top: Float, val right: Float, val bottom: Float)

private fun computeStrokeBounds(points: List<Offset>, pad: Float): StrokeBounds? {
    if (points.isEmpty()) return null
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    for (p in points) {
        if (p.x < minX) minX = p.x
        if (p.y < minY) minY = p.y
        if (p.x > maxX) maxX = p.x
        if (p.y > maxY) maxY = p.y
    }
    return StrokeBounds(minX - pad, minY - pad, maxX + pad, maxY + pad)
}

private fun isNearCornerHandle(pt: Offset, b: StrokeBounds): Boolean {
    val corners = listOf(
        Offset(b.left, b.top),
        Offset(b.right, b.top),
        Offset(b.left, b.bottom),
        Offset(b.right, b.bottom)
    )
    return corners.any { hypot(pt.x - it.x, pt.y - it.y) <= 34f }
}

private fun findHitStroke(strokes: List<BoardStroke>, pt: Offset): BoardStroke? {
    // Prefer direct point hit first, then bounding-box hit
    val direct = strokes.lastOrNull { stroke ->
        stroke.points.any { p -> hypot(p.x - pt.x, p.y - pt.y) <= 36f }
    }
    if (direct != null) return direct
    return strokes.lastOrNull { stroke ->
        val b = computeStrokeBounds(stroke.points, 22f) ?: return@lastOrNull false
        pt.x in b.left..b.right && pt.y in b.top..b.bottom
    }
}

private fun computeDynamicWidth(
    baseWidth: Float,
    pressure: Float,
    speedPxPerMs: Float,
    prevWidth: Float,
    pressureEnabled: Boolean
): Float {
    if (!pressureEnabled) return baseWidth
    // Use hardware pressure if device reports variable pressure (stylus / pressure-sensitive screen)
    val pressureFactor = if (pressure in 0.05f..0.97f) {
        0.55f + pressure * 0.90f
    } else {
        // Capacitive touchscreens report pressure=1.0f: derive natural pen feel from speed/dwell
        // Slow, firm writing = slightly bolder (up to 1.35x); fast flicks = sleeker (down to 0.70x)
        val clampedSpeed = speedPxPerMs.coerceIn(0f, 3.2f)
        1.35f - (clampedSpeed / 3.2f) * 0.65f
    }
    val target = (baseWidth * pressureFactor).coerceIn(max(1.5f, baseWidth * 0.55f), min(42f, baseWidth * 1.55f))
    return prevWidth * 0.62f + target * 0.38f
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
    pointWidths: List<Float>,
    color: Color,
    width: Float,
    opacity: Float,
    style: PenStyle,
    dashed: Boolean,
    alphaMul: Float,
    isSelected: Boolean
) {
    if (points.isEmpty()) return
    val finalAlpha = (opacity * alphaMul).coerceIn(0f, 1f)

    if (points.size == 1) {
        val r = (pointWidths.firstOrNull() ?: width) / 2f
        drawCircle(color.copy(alpha = finalAlpha), r, points.first())
        if (isSelected) {
            drawSelectionBox(points)
        }
        return
    }

    val useVariableWidth = !dashed && pointWidths.size == points.size &&
        (style == PenStyle.NORMAL || style == PenStyle.BRUSH || style == PenStyle.PENCIL || style == PenStyle.CALLIGRAPHY)

    if (useVariableWidth) {
        val styleMul = when (style) {
            PenStyle.BRUSH -> 1.45f
            PenStyle.PENCIL -> 0.82f
            PenStyle.CALLIGRAPHY -> 1.25f
            else -> 1f
        }
        val styleAlpha = when (style) {
            PenStyle.PENCIL -> 0.72f * finalAlpha
            PenStyle.BRUSH -> 0.94f * finalAlpha
            else -> finalAlpha
        }
        val cap = if (style == PenStyle.CALLIGRAPHY) StrokeCap.Butt else StrokeCap.Round
        if (isSelected) {
            val fullPath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            }
            drawPath(fullPath, MsColors.SelectBlue.copy(alpha = 0.22f), style = Stroke(width = width + 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        for (i in 0 until points.size - 1) {
            val segW = ((pointWidths[i] + pointWidths[i + 1]) * 0.5f) * styleMul
            drawLine(
                color = color.copy(alpha = styleAlpha),
                start = points[i],
                end = points[i + 1],
                strokeWidth = segW,
                cap = cap
            )
        }
        if (isSelected) {
            drawSelectionBox(points)
        }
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
        drawPath(path, MsColors.SelectBlue.copy(alpha = 0.22f), style = Stroke(width = width + 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    val dashEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f) else null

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

    if (isSelected) {
        drawSelectionBox(points)
    }
}

private fun DrawScope.drawSelectionBox(points: List<Offset>) {
    val b = computeStrokeBounds(points, 22f) ?: return
    drawRect(
        color = MsColors.SelectBlue,
        topLeft = Offset(b.left, b.top),
        size = Size(b.right - b.left, b.bottom - b.top),
        style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
    )
    val corners = listOf(
        Offset(b.left, b.top),
        Offset(b.right, b.top),
        Offset(b.left, b.bottom),
        Offset(b.right, b.bottom)
    )
    for (c in corners) {
        drawCircle(Color.White, radius = 9f, center = c)
        drawCircle(MsColors.SelectBlue, radius = 9f, center = c, style = Stroke(width = 2.5f))
    }
}
