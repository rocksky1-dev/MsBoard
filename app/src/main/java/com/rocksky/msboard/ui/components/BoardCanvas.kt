package com.rocksky.msboard.ui.components

import android.graphics.BitmapFactory
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.rocksky.msboard.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.model.BoardSketchfabModel
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.BoardTextItem
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.rotate
import com.rocksky.msboard.model.DockTool
import com.rocksky.msboard.model.EraserMode
import com.rocksky.msboard.model.PenInputMode
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.BoardFontCatalog
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class SelectDragMode {
    NONE,
    LASSO,
    MOVE,
    RESIZE
}

@Composable
fun BoardCanvas(
    page: BoardPage,
    activeTool: DockTool,
    penStyle: PenStyle,
    penInputMode: PenInputMode,
    highlightBlinkEnabled: Boolean = true,
    isRainbowColor: Boolean = false,
    activeColor: Color,
    strokeWidth: Float,
    penOpacity: Float,
    eraserMode: EraserMode,
    eraserRadiusPx: Float = 38f,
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
    selectedStrokeIds: Set<Long> = emptySet(),
    onSelectStroke: (Long?) -> Unit,
    onSelectStrokes: (Set<Long>) -> Unit = {},
    onMoveStroke: (Long, Offset) -> Unit,
    onScaleStroke: (Long, Float) -> Unit,
    onTransformSelectedStrokes: (Set<Long>, Offset, Float, Float) -> Unit = { _, _, _, _ -> },
    onAddStroke: (BoardStroke) -> Unit,
    onPenDrawingStateChanged: (Boolean) -> Unit = {},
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
    onScaleImage: (Long, Float) -> Unit = { _, _ -> },
    onMoveMedia: (Long, Offset) -> Unit = { _, _ -> },
    onResizeMedia: (Long, Float) -> Unit = { _, _ -> },
    onToggleLockMedia: (Long) -> Unit = {},
    onDeleteMedia: (Long) -> Unit = {},
    aiActiveStroke: BoardStroke? = null,
    aiActiveText: BoardTextItem? = null,
    aiPencilPosition: Offset? = null,
    modifier: Modifier = Modifier
) {
    val activePoints = remember { mutableStateListOf<Offset>() }
    val activeMultiStrokes = remember { mutableStateMapOf<Long, Pair<List<Offset>, List<Float>>>() }
    val lassoPoints = remember { mutableStateListOf<Offset>() }
    val activePointWidths = remember { mutableStateListOf<Float>() }
    var shapeStart by remember { mutableStateOf<Offset?>(null) }
    var shapeEnd by remember { mutableStateOf<Offset?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var palmEraserCenter by remember { mutableStateOf<Offset?>(null) }
    var activeEraserCenter by remember { mutableStateOf<Offset?>(null) }
    val eraserTextMeasurer = rememberTextMeasurer()

    // Always keep fresh references inside pointerInput without restarting active gestures
    val currentPageState by rememberUpdatedState(page)
    val currentToolState by rememberUpdatedState(activeTool)
    val currentPenStyleState by rememberUpdatedState(penStyle)
    val currentPenInputModeState by rememberUpdatedState(penInputMode)
    val currentHighlightBlinkState by rememberUpdatedState(highlightBlinkEnabled)
    val currentRainbowState by rememberUpdatedState(isRainbowColor)
    val ctx = LocalContext.current
    val starStampBitmap = remember(ctx) {
        BitmapFactory.decodeResource(ctx.resources, R.drawable.star_pen_stamp)?.asImageBitmap()
    }
    val eraser3dBitmap = remember(ctx) {
        BitmapFactory.decodeResource(ctx.resources, R.drawable.ms_eraser_3d)?.asImageBitmap()
    }
    val eraserDensity = LocalDensity.current
    val effectiveEraserScreenRadiusPx = with(eraserDensity) {
        ((eraserRadiusPx * 1.45f).coerceIn(26f, 210f) * 0.5f).dp.toPx()
    }
    val currentColorState by rememberUpdatedState(activeColor)
    val currentStrokeWidthState by rememberUpdatedState(strokeWidth)
    val currentPenOpacityState by rememberUpdatedState(penOpacity)
    val currentEraserModeState by rememberUpdatedState(eraserMode)
    val currentEraserRadiusState by rememberUpdatedState(effectiveEraserScreenRadiusPx)
    val currentShapeKindState by rememberUpdatedState(activeShapeKind)
    val currentShapeDashedState by rememberUpdatedState(shapeDashed)
    val currentPalmEnabledState by rememberUpdatedState(palmEraserEnabled)
    val currentTouchLockedState by rememberUpdatedState(touchLockEnabled)
    val currentPressureEnabledState by rememberUpdatedState(pressureSensitivityEnabled)
    val currentSelectedIdState by rememberUpdatedState(selectedStrokeId)
    val currentSelectedIdsState by rememberUpdatedState(
        selectedStrokeIds.ifEmpty { selectedStrokeId?.let { setOf(it) } ?: emptySet() }
    )

    val onTransformCanvasState by rememberUpdatedState(onTransformCanvas)
    val onSelectStrokeState by rememberUpdatedState(onSelectStroke)
    val onSelectStrokesState by rememberUpdatedState(onSelectStrokes)
    val onMoveStrokeState by rememberUpdatedState(onMoveStroke)
    val onScaleStrokeState by rememberUpdatedState(onScaleStroke)
    val onTransformSelectedStrokesState by rememberUpdatedState(onTransformSelectedStrokes)
    val onAddStrokeState by rememberUpdatedState(onAddStroke)
    val onPenDrawingStateChangedState by rememberUpdatedState(onPenDrawingStateChanged)
    val onShapeCandidateState by rememberUpdatedState(onShapeDetectedCandidate)
    val onEraseAtState by rememberUpdatedState(onEraseAt)
    val onMoveImageState by rememberUpdatedState(onMoveImage)
    val onScaleImageState by rememberUpdatedState(onScaleImage)
    val currentZoomState by rememberUpdatedState(canvasZoom)
    val currentPanState by rememberUpdatedState(canvasPan)
    var canvasSizePx by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    fun screenToBoard(screenPt: Offset): Offset {
        val z = currentZoomState.coerceAtLeast(0.0005f)
        val cx = canvasSizePx.width / 2f
        val cy = canvasSizePx.height / 2f
        return Offset(
            (screenPt.x - cx - currentPanState.x) / z + cx,
            (screenPt.y - cy - currentPanState.y) / z + cy
        )
    }

    fun boardStrokeWidth(): Float =
        (currentStrokeWidthState / currentZoomState.coerceAtLeast(0.0005f)).coerceIn(0.8f, 4000f)

    LaunchedEffect(page.strokes) {
        while (page.strokes.any { it.penStyle == PenStyle.LASER || it.blinkFade }) {
            androidx.compose.runtime.withFrameMillis {
                nowMs = System.currentTimeMillis()
                onExpireLasers(nowMs)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSizePx = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (currentTouchLockedState) return@awaitEachGesture

                    var multiTouchMode = false
                    var selectDragMode = SelectDragMode.NONE
                    var selectedImageId: Long? = null
                    var draggingImageId: Long? = null
                    var resizingImageId: Long? = null
                    var activeSelectedId: Long? = currentSelectedIdState
                    val downBoard = screenToBoard(down.position)
                    var lastSinglePos = downBoard
                    var lastMoveTimeMs = System.currentTimeMillis()
                    val baseW = boardStrokeWidth()
                    var smoothedWidth = baseW
                    val multiMeta = HashMap<Long, Pair<Offset, Long>>()

                    fun commitMultiStroke(pts: List<Offset>, widths: List<Float>) {
                        if (pts.isEmpty()) return
                        val avgW = if (widths.isNotEmpty()) widths.average().toFloat() else baseW
                        onAddStrokeState(
                            BoardStroke(
                                id = System.nanoTime(),
                                points = pts,
                                color = currentColorState,
                                width = avgW,
                                opacity = currentPenOpacityState,
                                penStyle = currentPenStyleState,
                                pointWidths = if (currentPressureEnabledState) widths else emptyList(),
                                blinkFade = (currentPenStyleState == PenStyle.HIGHLIGHTER && currentHighlightBlinkState),
                                isRainbow = currentRainbowState
                            )
                        )
                    }

                    // Check if initial down is already a stylus eraser
                    if (currentPalmEnabledState && down.type == PointerType.Eraser) {
                        multiTouchMode = true
                        palmEraserCenter = downBoard
                        onEraseAtState(downBoard, (88f / currentZoomState.coerceAtLeast(0.0005f)).coerceIn(24f, 6000f))
                    } else {
                        when (currentToolState) {
                            DockTool.PEN -> {
                                onPenDrawingStateChangedState(true)
                                activeMultiStrokes.clear()
                                activePoints.clear()
                                activePointWidths.clear()
                                val initW = computeDynamicWidth(
                                    baseWidth = baseW,
                                    pressure = down.pressure,
                                    speedPxPerMs = 0f,
                                    prevWidth = baseW,
                                    pressureEnabled = currentPressureEnabledState
                                )
                                smoothedWidth = initW
                                activeMultiStrokes[down.id.value] = listOf(downBoard) to listOf(initW)
                                multiMeta[down.id.value] = downBoard to System.currentTimeMillis()
                            }
                            DockTool.ERASER -> {
                                activeEraserCenter = downBoard
                                onEraseAtState(downBoard, (currentEraserRadiusState / currentZoomState.coerceAtLeast(0.0005f)).coerceIn(8f, 4000f))
                            }
                            DockTool.SHAPES -> {
                                if (currentShapeKindState == ShapeKind.AUTO) {
                                    activePoints.clear()
                                    activePointWidths.clear()
                                    activePoints.add(downBoard)
                                    activePointWidths.add(baseW)
                                } else {
                                    shapeStart = downBoard
                                    shapeEnd = downBoard
                                }
                            }
                            DockTool.SELECT -> {
                                draggingImageId = null
                                resizingImageId = null
                                val imgHit = currentPageState.images.lastOrNull { img ->
                                    if (img.isLocked || img.slideNormX != null) false
                                    else {
                                        val px = with(density) { img.sizeDp.dp.toPx() }
                                        downBoard.x in (img.position.x - 16f)..(img.position.x + px + 16f) &&
                                            downBoard.y in (img.position.y - 16f)..(img.position.y + px + 16f)
                                    }
                                }
                                val selImg = selectedImageId?.let { sid ->
                                    currentPageState.images.firstOrNull { it.id == sid && !it.isLocked && it.slideNormX == null }
                                }
                                val selImgPx = selImg?.let { with(density) { it.sizeDp.dp.toPx() } } ?: 0f
                                val hitResizeCorner = selImg != null &&
                                    hypot(downBoard.x - (selImg.position.x + selImgPx), downBoard.y - (selImg.position.y + selImgPx)) <= 44f

                                val selStrokes = currentPageState.strokes.filter { it.id in currentSelectedIdsState }
                                val selBounds = computeCombinedBounds(selStrokes, 26f)
                                if (hitResizeCorner && selImg != null) {
                                    lassoPoints.clear()
                                    resizingImageId = selImg.id
                                    selectDragMode = SelectDragMode.RESIZE
                                } else if (imgHit != null) {
                                    lassoPoints.clear()
                                    selectedImageId = imgHit.id
                                    draggingImageId = imgHit.id
                                    selectDragMode = SelectDragMode.MOVE
                                } else if (selStrokes.isNotEmpty() && selBounds != null && isNearCornerHandle(downBoard, selBounds)) {
                                    selectedImageId = null
                                    lassoPoints.clear()
                                    selectDragMode = SelectDragMode.RESIZE
                                } else if (selStrokes.isNotEmpty() && selBounds != null &&
                                    downBoard.x in selBounds.left..selBounds.right &&
                                    downBoard.y in selBounds.top..selBounds.bottom
                                ) {
                                    selectedImageId = null
                                    lassoPoints.clear()
                                    selectDragMode = SelectDragMode.MOVE
                                } else {
                                    selectedImageId = null
                                    lassoPoints.clear()
                                    lassoPoints.add(downBoard)
                                    selectDragMode = SelectDragMode.LASSO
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

                        val isStylusEraser = pressed.any { it.type == PointerType.Eraser }
                        // Auto-Eraser triggers on Stylus Eraser OR 3+ fingers/palm contact
                        val isThreeFingerOrEraser = !currentTouchLockedState && (isStylusEraser || pressedCount >= 3)

                        if (isThreeFingerOrEraser) {
                            multiTouchMode = true
                            activeMultiStrokes.clear()
                            activePoints.clear()
                            activePointWidths.clear()
                            shapeStart = null
                            shapeEnd = null
                            lassoPoints.clear()
                            val avgX = pressed.map { it.position.x }.average().toFloat()
                            val avgY = pressed.map { it.position.y }.average().toFloat()
                            val center = screenToBoard(Offset(avgX, avgY))
                            palmEraserCenter = center
                            onEraseAtState(center, (88f / currentZoomState.coerceAtLeast(0.0005f)).coerceIn(24f, 6000f))
                            event.changes.forEach { it.consume() }
                        } else if (!multiTouchMode && currentToolState == DockTool.PEN && pressedCount in 1..2) {
                            palmEraserCenter = null
                            activeEraserCenter = null
                            val now = System.currentTimeMillis()

                            // Commit any finger that just lifted while the other stays down
                            for (c in event.changes) {
                                if (!c.pressed && activeMultiStrokes.containsKey(c.id.value)) {
                                    val pair = activeMultiStrokes.remove(c.id.value)
                                    multiMeta.remove(c.id.value)
                                    if (pair != null) commitMultiStroke(pair.first, pair.second)
                                }
                            }

                            val minStep = (1.2f / currentZoomState.coerceAtLeast(0.0005f)).coerceAtLeast(0.2f)
                            for (change in pressed) {
                                change.consume()
                                val pid = change.id.value
                                val pt = screenToBoard(change.position)
                                val existing = activeMultiStrokes[pid]
                                if (existing == null) {
                                    val initW = computeDynamicWidth(
                                        baseWidth = baseW,
                                        pressure = change.pressure,
                                        speedPxPerMs = 0f,
                                        prevWidth = baseW,
                                        pressureEnabled = currentPressureEnabledState
                                    )
                                    activeMultiStrokes[pid] = listOf(pt) to listOf(initW)
                                    multiMeta[pid] = pt to now
                                } else {
                                    val pts = existing.first
                                    val ws = existing.second
                                    val last = pts.lastOrNull()
                                    if (last == null || hypot(pt.x - last.x, pt.y - last.y) > minStep) {
                                        val meta = multiMeta[pid]
                                        val prevPos = meta?.first ?: pt
                                        val prevT = meta?.second ?: now
                                        val dt = (now - prevT).coerceAtLeast(1L).toFloat()
                                        val dist = hypot(pt.x - prevPos.x, pt.y - prevPos.y)
                                        val prevW = ws.lastOrNull() ?: baseW
                                        val nextW = computeDynamicWidth(
                                            baseWidth = baseW,
                                            pressure = change.pressure,
                                            speedPxPerMs = dist / dt,
                                            prevWidth = prevW,
                                            pressureEnabled = currentPressureEnabledState
                                        )
                                        activeMultiStrokes[pid] = (pts + pt) to (ws + nextW)
                                        multiMeta[pid] = pt to now
                                    }
                                }
                            }
                        } else if (pressedCount == 2) {
                            palmEraserCenter = null
                            activeEraserCenter = null
                            activeMultiStrokes.clear()
                            activePoints.clear()
                            activePointWidths.clear()
                            shapeStart = null
                            shapeEnd = null
                            lassoPoints.clear()
                            // 2-finger zoom/pan/rotate ONLY when SELECT tool is active!
                            if (currentToolState == DockTool.SELECT) {
                                multiTouchMode = true
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                val rot = event.calculateRotation()
                                val selIds = currentSelectedIdsState
                                val mid = screenToBoard(Offset(
                                    (pressed[0].position.x + pressed[1].position.x) / 2f,
                                    (pressed[0].position.y + pressed[1].position.y) / 2f
                                ))
                                val hitImg = currentPageState.images.lastOrNull { img ->
                                    !img.isLocked &&
                                        mid.x >= img.position.x - 40f &&
                                        mid.x <= img.position.x + img.sizeDp * 2.6f &&
                                        mid.y >= img.position.y - 40f &&
                                        mid.y <= img.position.y + img.sizeDp * 2.6f
                                }
                                if (selIds.isNotEmpty() && (zoom != 1f || pan != Offset.Zero || abs(rot) > 0.05f)) {
                                    onTransformSelectedStrokesState(
                                        selIds,
                                        pan / currentZoomState.coerceAtLeast(0.0005f),
                                        zoom.coerceIn(0.85f, 1.18f),
                                        rot
                                    )
                                    event.changes.forEach { it.consume() }
                                } else if (hitImg != null && (zoom != 1f || pan != Offset.Zero)) {
                                    if (pan != Offset.Zero) onMoveImageState(hitImg.id, pan / currentZoomState.coerceAtLeast(0.0005f))
                                    if (zoom != 1f) onScaleImageState(hitImg.id, zoom.coerceIn(0.85f, 1.18f))
                                    event.changes.forEach { it.consume() }
                                } else if (zoom != 1f || pan != Offset.Zero) {
                                    onTransformCanvasState(zoom, pan)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        } else if (!multiTouchMode && pressedCount == 1) {
                            palmEraserCenter = null
                            activeEraserCenter = null
                            val change = pressed.first()
                            change.consume()
                            val pt = screenToBoard(change.position)
                            val dist = hypot(pt.x - lastSinglePos.x, pt.y - lastSinglePos.y)
                            val delta = pt - lastSinglePos
                            lastSinglePos = pt
                            lastMoveTimeMs = System.currentTimeMillis()

                            when (currentToolState) {
                                DockTool.SELECT -> {
                                    val activeResizeImgId = resizingImageId
                                    val activeDragImgId = draggingImageId
                                    if (activeResizeImgId != null && dist > 0.3f) {
                                        val targetImg = currentPageState.images.firstOrNull { it.id == activeResizeImgId }
                                        if (targetImg != null) {
                                            val px = with(density) { targetImg.sizeDp.dp.toPx() }
                                            val center = Offset(targetImg.position.x + px / 2f, targetImg.position.y + px / 2f)
                                            val prevDist = hypot(pt.x - delta.x - center.x, pt.y - delta.y - center.y).coerceAtLeast(24f)
                                            val newDist = hypot(pt.x - center.x, pt.y - center.y).coerceAtLeast(24f)
                                            val factor = (newDist / prevDist).coerceIn(0.85f, 1.18f)
                                            onScaleImageState(activeResizeImgId, factor)
                                        }
                                    } else if (activeDragImgId != null && dist > 0.2f) {
                                        onMoveImageState(activeDragImgId, delta)
                                    } else if (selectDragMode == SelectDragMode.LASSO) {
                                        val last = lassoPoints.lastOrNull()
                                        if (last == null || hypot(pt.x - last.x, pt.y - last.y) > 2.2f) {
                                            lassoPoints.add(pt)
                                        }
                                    } else {
                                        val selIds = currentSelectedIdsState
                                        if (selIds.isNotEmpty() && dist > 0.3f) {
                                            if (selectDragMode == SelectDragMode.RESIZE) {
                                                val selStrokes = currentPageState.strokes.filter { it.id in selIds }
                                                val bounds = computeCombinedBounds(selStrokes, 0f)
                                                if (bounds != null) {
                                                    val center = Offset((bounds.left + bounds.right) / 2f, (bounds.top + bounds.bottom) / 2f)
                                                    val prevDist = hypot(pt.x - delta.x - center.x, pt.y - delta.y - center.y).coerceAtLeast(24f)
                                                    val newDist = hypot(pt.x - center.x, pt.y - center.y).coerceAtLeast(24f)
                                                    val factor = (newDist / prevDist).coerceIn(0.85f, 1.18f)
                                                    onTransformSelectedStrokesState(selIds, Offset.Zero, factor, 0f)
                                                }
                                            } else if (selectDragMode == SelectDragMode.MOVE) {
                                                onTransformSelectedStrokesState(selIds, delta, 1f, 0f)
                                            }
                                        }
                                    }
                                }
                                DockTool.ERASER -> {
                                    activeEraserCenter = pt
                                    onEraseAtState(pt, (currentEraserRadiusState / currentZoomState.coerceAtLeast(0.0005f)).coerceIn(8f, 4000f))
                                }
                                DockTool.SHAPES -> {
                                    if (currentShapeKindState == ShapeKind.AUTO) {
                                        val last = activePoints.lastOrNull()
                                        if (last == null || hypot(pt.x - last.x, pt.y - last.y) > (1.4f / currentZoomState.coerceAtLeast(0.0005f)).coerceAtLeast(0.2f)) {
                                            activePoints.add(pt)
                                            activePointWidths.add(baseW)
                                        }
                                    } else {
                                        shapeEnd = pt
                                    }
                                }
                                else -> Unit
                            }
                        }
                    } while (event.changes.any { it.pressed })

                    draggingImageId = null
                    resizingImageId = null
                    if (currentToolState == DockTool.PEN) {
                        onPenDrawingStateChangedState(false)
                    }
                    palmEraserCenter = null
                    activeEraserCenter = null

                    if (!multiTouchMode) {
                        if (currentToolState == DockTool.PEN && activeMultiStrokes.isNotEmpty()) {
                            activeMultiStrokes.values.forEach { (pts, ws) ->
                                commitMultiStroke(pts, ws)
                            }
                        } else if (currentToolState == DockTool.SHAPES) {
                            if (currentShapeKindState == ShapeKind.AUTO && activePoints.isNotEmpty()) {
                                val newId = System.nanoTime()
                                onAddStrokeState(
                                    BoardStroke(
                                        id = newId,
                                        points = ShapeUtils.recognizeFreehand(activePoints.toList()),
                                        color = currentColorState,
                                        width = baseW,
                                        opacity = currentPenOpacityState,
                                        dashed = currentShapeDashedState,
                                        isGeometric = true
                                    )
                                )
                                onSelectStrokeState(newId)
                            } else if (shapeStart != null && shapeEnd != null) {
                                val s = shapeStart!!
                                val e = shapeEnd!!
                                if (hypot(e.x - s.x, e.y - s.y) > 4f) {
                                    val newId = System.nanoTime()
                                    onAddStrokeState(
                                        BoardStroke(
                                            id = newId,
                                            points = ShapeUtils.buildShapePoints(currentShapeKindState, s, e),
                                            color = currentColorState,
                                            width = baseW,
                                            opacity = currentPenOpacityState,
                                            dashed = currentShapeDashedState || currentShapeKindState == ShapeKind.DASHED_LINE,
                                            isGeometric = true
                                        )
                                    )
                                    onSelectStrokeState(newId)
                                }
                            }
                        } else if (currentToolState == DockTool.SELECT && selectDragMode == SelectDragMode.LASSO) {
                            if (lassoPoints.size >= 4) {
                                val matched = findStrokesInLasso(currentPageState.strokes, lassoPoints)
                                onSelectStrokesState(matched)
                                onSelectStrokeState(matched.firstOrNull())
                            } else {
                                onSelectStrokesState(emptySet())
                                onSelectStrokeState(null)
                            }
                        }
                    }
                    activeMultiStrokes.clear()
                    lassoPoints.clear()
                    activePoints.clear()
                    activePointWidths.clear()
                    shapeStart = null
                    shapeEnd = null
                }
            }
    ) {
        // Infinite Edge-to-Edge Theme Background (never shrinks or shows dark borders when zoomed out!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBackground(page.background, canvasZoom, canvasPan, page.customBackgroundColor)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = canvasZoom,
                    scaleY = canvasZoom,
                    translationX = canvasPan.x,
                    translationY = canvasPan.y
                )
        ) {
            val cachedBgBitmap = remember(page.backgroundBitmap) { page.backgroundBitmap?.asImageBitmap() }
            val ambientBgBitmap = remember(page.backgroundBitmap) {
                page.backgroundBitmap?.takeIf { !it.isRecycled && it.width > 0 && it.height > 0 }?.let { bmp ->
                    runCatching { android.graphics.Bitmap.createScaledBitmap(bmp, 24, 14, true).asImageBitmap() }.getOrNull()
                }
            }
            val density = LocalDensity.current
            val slideFitRect = remember(cachedBgBitmap, canvasSizePx) {
                val imgBmp = cachedBgBitmap
                if (imgBmp == null || canvasSizePx.width <= 0 || canvasSizePx.height <= 0) {
                    null
                } else {
                    val r = com.rocksky.msboard.ppt.ResponsiveSlideViewport.computeFitRect(
                        viewportWidthPx = canvasSizePx.width.toFloat(),
                        viewportHeightPx = canvasSizePx.height.toFloat(),
                        slideWidthPx = imgBmp.width.toFloat(),
                        slideHeightPx = imgBmp.height.toFloat()
                    )
                    intArrayOf(r.leftInt, r.topInt, r.widthInt, r.heightInt)
                }
            }

            // Layer 0.5: Ambient Edge-Fill + Exact Aspect-Fitted PPT / PDF Slide Background (0% stretch, 0% crop)
            if (cachedBgBitmap != null && slideFitRect != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (ambientBgBitmap != null && canvasSizePx.width > 0 && canvasSizePx.height > 0) {
                        drawImage(
                            image = ambientBgBitmap,
                            dstOffset = IntOffset.Zero,
                            dstSize = canvasSizePx,
                            alpha = 0.90f,
                            filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                        )
                        drawRect(color = Color.White.copy(alpha = 0.14f))
                    }
                    drawImage(
                        image = cachedBgBitmap,
                        dstOffset = IntOffset(slideFitRect[0], slideFitRect[1]),
                        dstSize = IntSize(slideFitRect[2], slideFitRect[3]),
                        filterQuality = androidx.compose.ui.graphics.FilterQuality.High
                    )
                }
            }

            // Inserted Images & Attached Maps (rendered ABOVE slide background and underneath ink)
            page.images.forEach { img ->
                key(img.id) {
                val cachedImageBitmap = remember(img.bitmap) { img.bitmap.asImageBitmap() }
                val liveImgX = if (slideFitRect != null && img.slideNormX != null) {
                    (slideFitRect[0] + img.slideNormX * slideFitRect[2]).roundToInt()
                } else img.position.x.roundToInt()
                val liveImgY = if (slideFitRect != null && img.slideNormY != null) {
                    (slideFitRect[1] + img.slideNormY * slideFitRect[3]).roundToInt()
                } else img.position.y.roundToInt()
                val liveImgDp = if (slideFitRect != null && img.slideNormW != null && img.slideNormH != null) {
                    with(density) { minOf(img.slideNormW * slideFitRect[2], img.slideNormH * slideFitRect[3]).toDp() }
                } else img.sizeDp.dp
                val imgModifier = Modifier
                    .offset { IntOffset(liveImgX, liveImgY) }
                    .size(liveImgDp)
                    .clip(RoundedCornerShape(10.dp))
                Image(
                    bitmap = cachedImageBitmap,
                    contentDescription = "Board Image",
                    contentScale = ContentScale.Fit,
                    modifier = imgModifier
                )
                }
            }

            // Embedded PPTX GIFs rendered directly in-place on the slide (no border, no header, no move/delete)
            if (slideFitRect != null) {
                page.mediaItems.filter { it.isSlideEmbedded && it.type == com.rocksky.msboard.model.BoardMediaType.GIF && it.normW > 0f && it.normH > 0f }.forEach { gifItem ->
                    key(gifItem.id) {
                        val gx = (slideFitRect[0] + gifItem.normX * slideFitRect[2]).roundToInt()
                        val gy = (slideFitRect[1] + gifItem.normY * slideFitRect[3]).roundToInt()
                        val gwDp = with(density) { (gifItem.normW * slideFitRect[2]).toDp() }
                        val ghDp = with(density) { (gifItem.normH * slideFitRect[3]).toDp() }
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(gx, gy) }
                                .size(gwDp, ghDp)
                        ) {
                            AnimatedGifPlayer(
                                filePath = gifItem.filePath,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // Layer 1: Static Committed Strokes (only redraws on commit/erase/select)
            Canvas(modifier = Modifier.fillMaxSize()) {
            if (splitMode) {
                val midX = size.width / 2f
                drawLine(MsColors.SelectBlue.copy(alpha = 0.45f), Offset(midX, 0f), Offset(midX, size.height), 3f)
            }
            for (stroke in page.strokes) {
                val alphaOverride = when {
                    stroke.penStyle == PenStyle.LASER -> {
                        val age = (nowMs - stroke.createdAtMs).coerceAtLeast(0L)
                        (1f - age / 2200f).coerceIn(0f, 1f)
                    }
                    stroke.blinkFade -> {
                        val age = (nowMs - stroke.createdAtMs).coerceAtLeast(0L)
                        if (age >= 10_000L) {
                            0f
                        } else {
                            // Ultra-smooth VSYNC cosine breathing blink + cosine ease-out tail
                            val pulse = 0.5f + 0.5f * cos(age * 2f * PI.toFloat() / 1450f)
                            val smoothPulse = pulse * pulse * (3f - 2f * pulse)
                            val softBlink = 0.25f + 0.75f * smoothPulse
                            val gradFade = 1f - (age / 10_000f) * 0.28f
                            val endFade = if (age > 7800L) {
                                val t = ((age - 7800f) / 2200f).coerceIn(0f, 1f)
                                0.5f + 0.5f * cos(t * PI.toFloat())
                            } else 1f
                            (softBlink * gradFade * endFade).coerceIn(0f, 1f)
                        }
                    }
                    else -> 1f
                }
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
                        isSelected = false,
                        isGeometric = stroke.isGeometric,
                        starStampBitmap = starStampBitmap,
                        isRainbow = stroke.isRainbow
                    )
                }
            }

            // Combined glowing bounding box & corner handles for selected strokes
            val allSelIds = selectedStrokeIds.ifEmpty { selectedStrokeId?.let { setOf(it) } ?: emptySet() }
            if (allSelIds.isNotEmpty()) {
                val selStrokes = page.strokes.filter { it.id in allSelIds }
                computeCombinedBounds(selStrokes, 22f)?.let { b ->
                    drawGlowingSelectionBox(b, canvasZoom)
                }
            }

            // Glowing Lasso Outline while drawing with Select tool
            if (lassoPoints.size >= 2) {
                drawGlowingLassoOutline(lassoPoints, canvasZoom)
            }
        }

        // Layer 2: Ultra-Fast Active Ink & Gesture Layer (0ms zero-lag drawing)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            if (activePoints.isNotEmpty()) {
                drawBoardStroke(
                    points = activePoints,
                    pointWidths = if (pressureSensitivityEnabled) activePointWidths else emptyList(),
                    color = activeColor,
                    width = (strokeWidth / canvasZoom.coerceAtLeast(0.0005f)).coerceIn(0.8f, 4000f),
                    opacity = penOpacity,
                    style = penStyle,
                    dashed = false,
                    alphaMul = 1f,
                    isSelected = false,
                    starStampBitmap = starStampBitmap,
                    isRainbow = isRainbowColor
                )
            }
            activeMultiStrokes.values.forEach { (pts, ws) ->
                if (pts.isNotEmpty()) {
                    drawBoardStroke(
                        points = pts,
                        pointWidths = if (pressureSensitivityEnabled) ws else emptyList(),
                        color = activeColor,
                        width = (strokeWidth / canvasZoom.coerceAtLeast(0.0005f)).coerceIn(0.8f, 4000f),
                        opacity = penOpacity,
                        style = penStyle,
                        dashed = false,
                        alphaMul = 1f,
                        isSelected = false,
                        starStampBitmap = starStampBitmap,
                        isRainbow = isRainbowColor
                    )
                }
            }

            aiActiveStroke?.let { s ->
                drawBoardStroke(s.points, s.pointWidths, s.color, s.width, s.opacity, s.penStyle, s.dashed, 1f, false, true)
            }

            if (shapeStart != null && shapeEnd != null && activeShapeKind != ShapeKind.AUTO) {
                val pts = ShapeUtils.buildShapePoints(activeShapeKind, shapeStart!!, shapeEnd!!)
                drawBoardStroke(pts, emptyList(), activeColor, strokeWidth, penOpacity, PenStyle.NORMAL, shapeDashed || activeShapeKind == ShapeKind.DASHED_LINE, 0.85f, false, true)
            }

            // Top-Down Flat 3D Circular Eraser Puck with Exact Cut Border & MsBoard Watermark
            activeEraserCenter?.let { ec ->
                drawFlat3DEraserPuck(ec, (effectiveEraserScreenRadiusPx / canvasZoom.coerceAtLeast(0.0005f)).coerceIn(8f, 4000f), eraserTextMeasurer, eraser3dBitmap)
            }

            // Palm / 3-Finger Eraser uses the exact same 3D Circular Eraser Puck as the toolbar Eraser tool
            palmEraserCenter?.let { pc ->
                val r = (88f / canvasZoom.coerceAtLeast(0.0005f)).coerceIn(24f, 6000f)
                drawFlat3DEraserPuck(pc, r, eraserTextMeasurer, eraser3dBitmap)
            }
        }

        // Real Interactive Sketchfab 3D Models (WebGL) — dynamically aligned to slideFitRect when normalized coords exist
        page.sketchfabModels.forEach { sfModel ->
            val liveSfModel = if (slideFitRect != null && sfModel.slideNormX != null && sfModel.slideNormY != null && sfModel.slideNormW != null && sfModel.slideNormH != null) {
                sfModel.copy(
                    position = Offset(
                        slideFitRect[0] + sfModel.slideNormX * slideFitRect[2],
                        slideFitRect[1] + sfModel.slideNormY * slideFitRect[3]
                    ),
                    widthDp = with(density) { (sfModel.slideNormW * slideFitRect[2]).toDp().value }.coerceIn(140f, 720f),
                    heightDp = with(density) { (sfModel.slideNormH * slideFitRect[3]).toDp().value }.coerceIn(120f, 540f)
                )
            } else sfModel
            SketchfabModelOverlay(
                model = liveSfModel,
                onMove = { delta -> onMoveSketchfab(sfModel.id, delta) },
                onResize = { deltaDp -> onResizeSketchfab(sfModel.id, deltaDp) },
                onToggleLock = { onToggleLockSketchfab(sfModel.id) },
                onDelete = { onDeleteSketchfab(sfModel.id) }
            )
        }

        // Standalone Floating GIF & Video Players (non-slide-embedded items only)
        page.mediaItems.filter { !it.isSlideEmbedded }.forEach { mediaItem ->
            BoardMediaOverlay(
                item = mediaItem,
                onMove = { delta -> onMoveMedia(mediaItem.id, delta) },
                onResize = { deltaDp -> onResizeMedia(mediaItem.id, deltaDp) },
                onToggleLock = { onToggleLockMedia(mediaItem.id) },
                onDelete = { onDeleteMedia(mediaItem.id) }
            )
        }



        // Board Text Items & Sticky Notes (PPT placeholder items scale dynamically with slideFitRect)
        page.textItems.forEach { item ->
            val liveX = if (slideFitRect != null && item.slideNormX != null) {
                (slideFitRect[0] + item.slideNormX * slideFitRect[2]).roundToInt()
            } else item.position.x.roundToInt()
            val liveY = if (slideFitRect != null && item.slideNormY != null) {
                (slideFitRect[1] + item.slideNormY * slideFitRect[3]).roundToInt()
            } else item.position.y.roundToInt()
            val liveMaxW = if (slideFitRect != null && item.slideNormW != null) {
                item.slideNormW * slideFitRect[2]
            } else item.maxWidthPx
            val liveMaxH = if (slideFitRect != null && item.slideNormH != null) {
                item.slideNormH * slideFitRect[3]
            } else item.maxHeightPx
            val liveFontSp = if (slideFitRect != null && item.slideNormX != null) {
                val curScale = minOf(slideFitRect[2] / 1280f, slideFitRect[3] / 720f).coerceAtLeast(0.1f)
                (item.fontSizeSp * (curScale / item.slideBaseScale.coerceAtLeast(0.1f))).coerceIn(8.5f, 44f)
            } else item.fontSizeSp
            val mod = Modifier
                .offset { IntOffset(liveX, liveY) }
                .pointerInput(item.id) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (!item.isLocked) onMoveText(item.id, dragAmount)
                    }
                }
            val safeFontKey = if (item.fontStyleName.contains("danbury", ignoreCase = true) && item.text.any { it.isDigit() || it in "²³¹⁰⁴⁵⁶⁷⁸⁹°×÷±√πθ₹" }) "geometric" else item.fontStyleName
            val fontSpec = BoardFontCatalog.resolve(safeFontKey)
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
                        fontFamily = fontSpec.family,
                        fontWeight = if (item.isBold) FontWeight.Bold else fontSpec.weight,
                        fontStyle = fontSpec.style,
                        letterSpacing = fontSpec.letterSpacing,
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
                val constrainedMod = if (liveMaxW > 0f) {
                    val wMod = mod.width(with(density) { liveMaxW.toDp() })
                    if (liveMaxH > 0f) wMod.heightIn(max = with(density) { liveMaxH.toDp() }) else wMod
                } else mod.widthIn(max = 680.dp)
                val isBadgeNum = item.placeholderId?.startsWith("q_num_") == true || item.placeholderId?.startsWith("ans_num_") == true
                Text(
                    text = item.text,
                    color = item.color,
                    fontSize = liveFontSp.sp,
                    fontFamily = fontSpec.family,
                    fontWeight = if (item.isBold) FontWeight.Bold else fontSpec.weight,
                    fontStyle = fontSpec.style,
                    letterSpacing = fontSpec.letterSpacing,
                    textAlign = if (item.textAlign == "center") androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start,
                    softWrap = !isBadgeNum,
                    overflow = if (isBadgeNum) androidx.compose.ui.text.style.TextOverflow.Visible else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = androidx.compose.ui.text.TextStyle(
                        lineHeight = (liveFontSp * 1.15f).sp
                    ),
                    modifier = constrainedMod
                )
            }
        }

        // Live AI Typing Text Preview
        aiActiveText?.let { item ->
            val mod = Modifier.offset { IntOffset(item.position.x.roundToInt(), item.position.y.roundToInt()) }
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
                        fontWeight = if (item.isBold) FontWeight.Bold else FontWeight.Medium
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

        // Live 3D Animated AI Pencil Cursor on Top of Board
        aiPencilPosition?.let { tip ->
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAiPencil(tip)
            }
        }
        }
    }
}

private data class StrokeBounds(val left: Float, val top: Float, val right: Float, val bottom: Float)


private fun computeCombinedBounds(strokes: List<BoardStroke>, pad: Float): StrokeBounds? {
    if (strokes.isEmpty()) return null
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    var anyPt = false
    for (s in strokes) {
        for (p in s.points) {
            anyPt = true
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
        }
    }
    if (!anyPt) return null
    return StrokeBounds(minX - pad, minY - pad, maxX + pad, maxY + pad)
}

private fun isPointInPolygon(pt: Offset, poly: List<Offset>): Boolean {
    var inside = false
    var j = poly.size - 1
    for (i in poly.indices) {
        val pi = poly[i]
        val pj = poly[j]
        val intersect = ((pi.y > pt.y) != (pj.y > pt.y)) &&
            (pt.x < (pj.x - pi.x) * (pt.y - pi.y) / ((pj.y - pi.y).let { if (abs(it) < 1e-5f) 1e-5f else it }) + pi.x)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

private fun findStrokesInLasso(strokes: List<BoardStroke>, lasso: List<Offset>): Set<Long> {
    if (lasso.size < 3) return emptySet()
    val lassoBounds = computeStrokeBounds(lasso, 4f) ?: return emptySet()
    val result = linkedSetOf<Long>()
    for (s in strokes) {
        if (s.points.isEmpty()) continue
        val sb = computeStrokeBounds(s.points, 0f) ?: continue
        if (sb.right < lassoBounds.left || sb.left > lassoBounds.right ||
            sb.bottom < lassoBounds.top || sb.top > lassoBounds.bottom
        ) continue
        if (s.points.any { pt -> isPointInPolygon(pt, lasso) }) {
            result.add(s.id)
        }
    }
    return result
}

private fun DrawScope.drawGlowingLassoOutline(points: List<Offset>, zoom: Float) {
    if (points.size < 2) return
    val z = zoom.coerceAtLeast(0.15f)
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val cur = points[i]
            quadraticBezierTo(prev.x, prev.y, (prev.x + cur.x) / 2f, (prev.y + cur.y) / 2f)
        }
        lineTo(points.last().x, points.last().y)
    }
    val closedFill = Path().apply {
        addPath(path)
        close()
    }
    // Soft translucent sky-blue glass fill inside drawn region
    drawPath(closedFill, color = Color(0x1C38BDF8))
    // Outer neon cyan/sky-blue aura
    drawPath(
        path = path,
        color = Color(0x3600E5FF),
        style = Stroke(width = 22f / z, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Mid glow
    drawPath(
        path = path,
        color = Color(0x8838BDF8),
        style = Stroke(width = 11f / z, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Crisp glowing core
    drawPath(
        path = path,
        color = Color(0xFF00F0FF),
        style = Stroke(width = 4.2f / z, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Inner white dashed highlight
    drawPath(
        path = path,
        color = Color.White,
        style = Stroke(
            width = 1.8f / z,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f / z, 10f / z), 0f)
        )
    )
}

private fun DrawScope.drawGlowingSelectionBox(b: StrokeBounds, zoom: Float) {
    val z = zoom.coerceAtLeast(0.15f)
    val tl = Offset(b.left, b.top)
    val sz = Size(b.right - b.left, b.bottom - b.top)
    val cr = androidx.compose.ui.geometry.CornerRadius(6f / z, 6f / z)
    // Smooth outer neon cyan glow
    drawRoundRect(
        color = Color(0x2E00E5FF),
        topLeft = tl,
        size = sz,
        cornerRadius = cr,
        style = Stroke(width = 12f / z, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Crisp bright cyan dashed outline
    drawRoundRect(
        color = Color(0xFF00D2FF),
        topLeft = tl,
        size = sz,
        cornerRadius = cr,
        style = Stroke(
            width = 2.6f / z,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f / z, 7f / z), 0f)
        )
    )
    val r = 8.5f / z
    val corners = listOf(
        Offset(b.left, b.top),
        Offset(b.right, b.top),
        Offset(b.left, b.bottom),
        Offset(b.right, b.bottom)
    )
    for (c in corners) {
        drawCircle(Color(0x5500E5FF), radius = r * 2.1f, center = c)
        drawCircle(Color(0xFF0EA5E9), radius = r * 1.15f, center = c)
        drawCircle(Color.White, radius = r * 0.88f, center = c)
    }
}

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

private fun DrawScope.drawBackground(bg: BoardBackground, zoom: Float = 1f, pan: Offset = Offset.Zero, customColor: Int? = null) {
    val color = if (customColor != null) {
        Color(customColor)
    } else {
        when (bg) {
            BoardBackground.DARK_SLATE -> Color(0xFF0F172A)
            BoardBackground.BLACKBOARD -> Color(0xFF0F2419)
            else -> Color.White
        }
    }
    val isDark = (0.299f * color.red + 0.587f * color.green + 0.114f * color.blue) < 0.45f
    drawRect(color)

    val safeZoom = zoom.coerceIn(0.25f, 4f)
    fun modOffset(p: Float, step: Float): Float {
        val m = p % step
        return if (m < 0f) m + step else m
    }

    when (bg) {
        BoardBackground.LIGHT_GRID, BoardBackground.GRAPH_PAPER, BoardBackground.MATH_GRID -> {
            val step = (if (bg == BoardBackground.GRAPH_PAPER) 26f else 48f) * safeZoom
            val lineColor = if (isDark) Color(0x28FFFFFF) else if (bg == BoardBackground.GRAPH_PAPER) Color(0xFFDBEAFE) else Color(0xFFE2E8F0)
            var x = modOffset(pan.x, step)
            while (x < size.width) { drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), 1f); x += step }
            var y = modOffset(pan.y, step)
            while (y < size.height) { drawLine(lineColor, Offset(0f, y), Offset(size.width, y), 1f); y += step }
        }
        BoardBackground.DOTTED -> {
            val step = 40f * safeZoom
            var x = modOffset(pan.x, step)
            while (x < size.width) {
                var y = modOffset(pan.y, step)
                while (y < size.height) { drawCircle(if (isDark) Color(0x40FFFFFF) else Color(0xFFCBD5E1), (2.2f * safeZoom).coerceIn(1.2f, 4f), Offset(x, y)); y += step }
                x += step
            }
        }
        BoardBackground.RULED -> {
            val step = 54f * safeZoom
            var y = modOffset(pan.y, step)
            while (y < size.height) { drawLine(if (isDark) Color(0x38FFFFFF) else Color(0xFFCBD5E1), Offset(0f, y), Offset(size.width, y), 1.5f); y += step }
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
                drawLine(if (isDark) Color(0x28FFFFFF) else Color(0xFFE2E8F0), Offset(x, 0f), Offset(x + size.height * 0.58f, size.height), 1f)
                drawLine(if (isDark) Color(0x28FFFFFF) else Color(0xFFE2E8F0), Offset(x, 0f), Offset(x - size.height * 0.58f, size.height), 1f)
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
    isSelected: Boolean,
    isGeometric: Boolean = false,
    starStampBitmap: ImageBitmap? = null,
    isRainbow: Boolean = false
) {
    val rainbow7 = listOf(
        Color(0xFFEF4444), // Red
        Color(0xFFF97316), // Orange
        Color(0xFFEAB308), // Yellow
        Color(0xFF22C55E), // Green
        Color(0xFF3B82F6), // Blue
        Color(0xFF6366F1), // Indigo
        Color(0xFFA855F7)  // Violet
    )
    fun rainbowColorAt(t: Float): Color {
        val wrapped = ((t % 1f) + 1f) % 1f
        val scaled = wrapped * (rainbow7.size - 1)
        val idx = scaled.toInt().coerceIn(0, rainbow7.size - 2)
        val frac = scaled - idx
        return lerp(rainbow7[idx], rainbow7[idx + 1], frac)
    }
    if (points.isEmpty()) return
    val finalAlpha = (opacity * alphaMul).coerceIn(0f, 1f)

    if (style == PenStyle.STAR_STAMP) {
        val starPx = (width * 4.2f).coerceIn(24f, 78f).toInt()
        val spacing = starPx * 1.05f
        val stampPts = ArrayList<Offset>()
        stampPts.add(points.first())
        var lastStamped = points.first()
        for (i in 1 until points.size) {
            val pt = points[i]
            if (hypot(pt.x - lastStamped.x, pt.y - lastStamped.y) >= spacing) {
                stampPts.add(pt)
                lastStamped = pt
            }
        }
        if (starStampBitmap != null) {
            for ((idx, pt) in stampPts.withIndex()) {
                val scaleMod = if (idx % 2 == 0) 1.0f else 0.88f
                val sPx = (starPx * scaleMod).toInt().coerceAtLeast(18)
                val half = sPx / 2
                val tiltDeg = when (idx % 4) {
                    0 -> 0f
                    1 -> 12f
                    2 -> -10f
                    else -> 7f
                }
                rotate(degrees = tiltDeg, pivot = pt) {
                    drawImage(
                        image = starStampBitmap,
                        dstOffset = IntOffset(pt.x.toInt() - half, pt.y.toInt() - half),
                        dstSize = IntSize(sPx, sPx),
                        alpha = finalAlpha
                    )
                }
            }
        } else {
            for (pt in stampPts) {
                drawCircle(Color(0xFFF59E0B).copy(alpha = finalAlpha), starPx * 0.4f, pt)
            }
        }
        if (isSelected) {
            drawSelectionBox(points)
        }
        return
    }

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
            val segCol = if (isRainbow) rainbowColorAt(i.toFloat() / (points.size - 1).coerceAtLeast(1)) else color
            drawLine(
                color = segCol.copy(alpha = styleAlpha),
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
        if (isGeometric || points.size <= 16) {
            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
        } else {
            for (i in 1 until points.size - 1) {
                val mid = Offset((points[i].x + points[i + 1].x) / 2f, (points[i].y + points[i + 1].y) / 2f)
                quadraticBezierTo(points[i].x, points[i].y, mid.x, mid.y)
            }
            lineTo(points.last().x, points.last().y)
        }
    }

    if (isSelected) {
        drawPath(path, MsColors.SelectBlue.copy(alpha = 0.22f), style = Stroke(width = width + 14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    val dashEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f) else null

    if (isRainbow) {
        val segCount = (points.size - 1).coerceAtLeast(1)
        val wMul = when (style) {
            PenStyle.HIGHLIGHTER -> 2.1f
            PenStyle.MARKER -> 1.45f
            PenStyle.BRUSH -> 1.6f
            PenStyle.PENCIL -> 0.8f
            else -> 1f
        }
        val aVal = if (style == PenStyle.HIGHLIGHTER) 0.58f * alphaMul else finalAlpha
        for (i in 0 until points.size - 1) {
            val segCol = rainbowColorAt(i.toFloat() / segCount)
            if (style == PenStyle.HIGHLIGHTER || style == PenStyle.NEON) {
                drawLine(segCol.copy(alpha = 0.25f * alphaMul), points[i], points[i + 1], width * wMul * 1.55f, StrokeCap.Round)
            }
            drawLine(segCol.copy(alpha = aVal), points[i], points[i + 1], width * wMul, StrokeCap.Round)
        }
        if (style == PenStyle.HIGHLIGHTER) {
            drawPath(path, Color.White.copy(alpha = 0.65f * alphaMul), style = Stroke(width * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        return
    }

    when (style) {
        PenStyle.NEON, PenStyle.LASER -> {
            val base = if (style == PenStyle.LASER) Color(0xFFEF4444) else color
            drawPath(path, base.copy(alpha = 0.28f * finalAlpha), style = Stroke(width * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, base.copy(alpha = 0.95f * finalAlpha), style = Stroke(width * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        PenStyle.HIGHLIGHTER -> {
            drawPath(path, color.copy(alpha = 0.24f * alphaMul), style = Stroke(width * 3.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, color.copy(alpha = 0.55f * alphaMul), style = Stroke(width * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, Color.White.copy(alpha = 0.72f * alphaMul), style = Stroke(width * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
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
        PenStyle.STAR_STAMP -> Unit
        PenStyle.NORMAL -> {
            drawPath(path, color.copy(alpha = finalAlpha), style = Stroke(width, cap = if (isGeometric) StrokeCap.Square else StrokeCap.Round, join = if (isGeometric) StrokeJoin.Miter else StrokeJoin.Round, pathEffect = dashEffect))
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


private fun DrawScope.drawAiPencil(tip: Offset) {
    // Glowing cyan ink contact halo at tip
    drawCircle(Color(0x3338BDF8), radius = 16f, center = tip)
    drawCircle(Color(0xAA38BDF8), radius = 5f, center = tip)

    // Soft drop shadow under pencil
    rotate(degrees = 36f, pivot = tip) {
        drawRect(
            color = Color(0x280F172A),
            topLeft = Offset(tip.x + 4f, tip.y - 72f),
            size = Size(16f, 64f)
        )
        // Pencil tip cone (wood + glowing blue-cyan lead)
        val cone = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(tip.x - 8f, tip.y - 20f)
            lineTo(tip.x + 8f, tip.y - 20f)
            close()
        }
        drawPath(cone, Color(0xFFFDE68A))
        val lead = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(tip.x - 3.5f, tip.y - 8f)
            lineTo(tip.x + 3.5f, tip.y - 8f)
            close()
        }
        drawPath(lead, Color(0xFF2563EB))

        // Sleek 3D iOS-style Blue-White Stylus Body
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF1D4ED8), Color(0xFF38BDF8), Color(0xFF2563EB)),
                startX = tip.x - 8f,
                endX = tip.x + 8f
            ),
            topLeft = Offset(tip.x - 8f, tip.y - 78f),
            size = Size(16f, 58f)
        )
        // Metallic silver ferrule band
        drawRect(
            color = Color(0xFFE2E8F0),
            topLeft = Offset(tip.x - 8f, tip.y - 86f),
            size = Size(16f, 8f)
        )
        // Top glowing cap / eraser
        drawRect(
            color = Color(0xFFF43F5E),
            topLeft = Offset(tip.x - 7.5f, tip.y - 96f),
            size = Size(15f, 10f)
        )
    }
}


fun DrawScope.drawFlat3DEraserPuck(
    center: Offset,
    radius: Float,
    textMeasurer: TextMeasurer,
    eraserBmp: ImageBitmap? = null
) {
    val r = radius.coerceAtLeast(8f)
    // Outer 3D drop shadow + subtle neon-blue rim glow
    drawCircle(Color(0x38000000), radius = r + 3.5f, center = Offset(center.x, center.y + 3f))
    drawCircle(Color(0x4438BDF8), radius = r + 1.5f, center = center)
    if (eraserBmp != null) {
        val dPx = (r * 2f).roundToInt().coerceAtLeast(6)
        drawImage(
            image = eraserBmp,
            dstOffset = IntOffset((center.x - r).roundToInt(), (center.y - r).roundToInt()),
            dstSize = IntSize(dPx, dPx)
        )
        // Crisp outer erase-boundary indicator ring
        drawCircle(Color(0xDD38BDF8), radius = r, center = center, style = Stroke(width = 2.2f))
    } else {
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(Color(0xCCFFFFFF), Color(0xAA93C5FD), Color(0xBB38BDF8)),
                startY = center.y - r,
                endY = center.y + r
            ),
            radius = r,
            center = center
        )
        drawCircle(Color(0xEE2563EB), radius = r, center = center, style = Stroke(width = 2.5f))
    }
}

@Composable
fun Flat3DEraserPuckView(sizeDp: Dp) {
    Image(
        painter = painterResource(id = R.drawable.ms_eraser_3d),
        contentDescription = "MsBoard 3D Eraser",
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(sizeDp)
            .shadow(10.dp, CircleShape, ambientColor = Color(0x880284C7), spotColor = Color(0x880284C7))
    )
}
