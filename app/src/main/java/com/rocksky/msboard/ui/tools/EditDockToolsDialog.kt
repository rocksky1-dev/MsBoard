package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rocksky.msboard.R
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.ui.icons.ClearBoardIcon
import com.rocksky.msboard.ui.icons.Cube3DIcon
import com.rocksky.msboard.ui.icons.EraserToolIcon
import com.rocksky.msboard.ui.icons.GeometryToolIcon
import com.rocksky.msboard.ui.icons.InsertPlusBoxIcon
import com.rocksky.msboard.ui.icons.MoreDotsIcon
import com.rocksky.msboard.ui.icons.PenToolIcon
import com.rocksky.msboard.ui.icons.SelectCursorIcon
import com.rocksky.msboard.ui.icons.ShapesToolIcon
import kotlin.math.roundToInt

enum class EditableDockItem(val label: String) {
    SELECT("Select"),
    PEN("Pen"),
    ERASER("Eraser"),
    CLEAR_ALL("Clear All"),
    SHAPES("Shapes"),
    MODEL_3D("3D Model"),
    GEOMETRY("Geometry"),
    INSERT("Insert"),
    EXIT("Exit")
}

private const val EMPTY_DOCK_SENTINEL = "__NONE__"

fun defaultDockOrder(): List<EditableDockItem> = listOf(
    EditableDockItem.SELECT,
    EditableDockItem.PEN,
    EditableDockItem.ERASER,
    EditableDockItem.CLEAR_ALL,
    EditableDockItem.SHAPES,
    EditableDockItem.MODEL_3D
)

fun parseDockOrder(raw: String?): List<EditableDockItem> {
    if (raw.isNullOrBlank()) return defaultDockOrder()
    if (raw.trim() == EMPTY_DOCK_SENTINEL) return emptyList()
    val parsed = raw.split(",")
        .mapNotNull { token -> EditableDockItem.values().firstOrNull { it.name == token.trim() } }
        .distinct()
    return if (parsed.isEmpty()) defaultDockOrder() else parsed
}

fun serializeDockOrder(items: List<EditableDockItem>): String =
    if (items.isEmpty()) EMPTY_DOCK_SENTINEL else items.joinToString(",") { it.name }

@Composable
fun ExitToolIcon(size: Dp = 20.dp) {
    Image(
        painter = painterResource(id = R.drawable.ms_exit_icon),
        contentDescription = "Exit",
        contentScale = ContentScale.Fit,
        modifier = Modifier.size(size)
    )
}

@Composable
fun EditableDockItemIcon(item: EditableDockItem, tint: Color = Color(0xFF0F172A), sizeDp: Int = 20) {
    val sz = sizeDp.dp
    when (item) {
        EditableDockItem.SELECT -> SelectCursorIcon(tint, sz)
        EditableDockItem.PEN -> PenToolIcon(tint, sz)
        EditableDockItem.ERASER -> EraserToolIcon(tint, sz)
        EditableDockItem.CLEAR_ALL -> ClearBoardIcon(tint, sz)
        EditableDockItem.SHAPES -> ShapesToolIcon(tint, sz)
        EditableDockItem.MODEL_3D -> Cube3DIcon(tint, sz)
        EditableDockItem.GEOMETRY -> GeometryToolIcon(tint, sz)
        EditableDockItem.INSERT -> InsertPlusBoxIcon(tint, sz)
        EditableDockItem.EXIT -> ExitToolIcon(sz)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditDockToolsPopup(
    initialActiveTools: List<EditableDockItem>,
    onSave: (List<EditableDockItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val cfg = LocalConfiguration.current
    val popupW = (cfg.screenWidthDp - 28).coerceIn(320, 650).dp
    val popupMaxH = (cfg.screenHeightDp - 28).coerceIn(260, 420).dp

    var activeTools by remember(initialActiveTools) { mutableStateOf(initialActiveTools) }
    val hiddenTools = remember(activeTools) {
        EditableDockItem.values().filter { it !in activeTools }
    }

    var rootBounds by remember { mutableStateOf(Rect.Zero) }
    var topZoneBounds by remember { mutableStateOf(Rect.Zero) }
    var bottomZoneBounds by remember { mutableStateOf(Rect.Zero) }
    val itemBoundsMap = remember { mutableStateMapOf<EditableDockItem, Rect>() }

    var draggingItem by remember { mutableStateOf<EditableDockItem?>(null) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }

    val currentActiveTools by rememberUpdatedState(activeTools)
    val currentTopZone by rememberUpdatedState(topZoneBounds)
    val currentBottomZone by rememberUpdatedState(bottomZoneBounds)

    fun computeInsertIndex(pointerX: Float, currentList: List<EditableDockItem>): Int {
        if (currentList.isEmpty()) return 0
        for ((idx, tool) in currentList.withIndex()) {
            val rect = itemBoundsMap[tool]
            if (rect != null && pointerX < rect.center.x) {
                return idx
            }
        }
        return currentList.size
    }

    val scrimInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(70f)
            .background(Color(0x55020617))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = {}
            )
            .onGloballyPositioned { rootBounds = it.boundsInRoot() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = popupW)
                .width(popupW)
                .heightIn(max = popupMaxH)
                .shadow(28.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x552563EB))
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFAFFFFFF), Color(0xEFF0F7FF), Color(0xEAE2EEFF))
                    )
                )
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(Color.White, Color(0xAA60A5FA))),
                    RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header with Reset, Save (next to X), and Close X
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                        .border(1.dp, Color(0xAAFFFFFF), RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    FourSquaresBlueIcon(17.dp)
                }
                Spacer(Modifier.width(9.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Edit Tools",
                        color = Color(0xFF0F172A),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Drag tools between Navigator Bar & Hidden Tray",
                        color = Color(0xFF475569),
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                }

                // Reset button
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(30.dp)
                        .shadow(3.dp, RoundedCornerShape(10.dp))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                        .clickable {
                            SoundEffects.playClick()
                            activeTools = defaultDockOrder()
                        }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Reset", color = Color(0xFF334155), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                // Save button right next to X
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .height(30.dp)
                        .shadow(8.dp, RoundedCornerShape(10.dp), ambientColor = Color(0x882563EB))
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                        .border(1.1.dp, Color(0xCCFFFFFF), RoundedCornerShape(10.dp))
                        .clickable {
                            SoundEffects.playClick()
                            onSave(activeTools)
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Close X button
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color(0xFFDBEAFE), CircleShape)
                        .clickable {
                            SoundEffects.playClick()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CloseCrossIcon(Color(0xFF1E293B), 12.dp)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // TOP HALF: Navigator Bar (Active Tools)
                val isOverTop = draggingItem != null && currentTopZone.contains(dragFingerRoot)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { topZoneBounds = it.boundsInRoot() }
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                if (isOverTop) {
                                    listOf(Color(0xFFE0F2FE), Color(0xFFD0E8FF))
                                } else {
                                    listOf(Color(0xCCFFFFFF), Color(0xBBE8F1FF))
                                }
                            )
                        )
                        .border(
                            1.3.dp,
                            if (isOverTop) Color(0xFF38BDF8) else Color(0xAAFFFFFF),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Navigator Bar (${activeTools.size})",
                            color = Color(0xFF0369A1),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Drag sideways to reorder • Drag down to hide",
                            color = Color(0xFF64748B),
                            fontSize = 9.5.sp
                        )
                    }

                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(5.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x330284C7))
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F7FF))))
                            .border(1.1.dp, Color(0xFFBAE6FD), RoundedCornerShape(14.dp))
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        activeTools.forEach { item ->
                            val isDragged = draggingItem == item
                            Column(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        itemBoundsMap[item] = coords.boundsInRoot()
                                    }
                                    .alpha(if (isDragged) 0.25f else 1f)
                                    .width(50.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                    .pointerInput(item) {
                                        detectDragGestures(
                                            onDragStart = { localOffset ->
                                                SoundEffects.playClick()
                                                draggingItem = item
                                                val itemRect = itemBoundsMap[item]
                                                dragFingerRoot = if (itemRect != null) {
                                                    itemRect.topLeft + localOffset
                                                } else {
                                                    currentTopZone.center
                                                }
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragFingerRoot += dragAmount
                                                val listNow = currentActiveTools
                                                if (currentTopZone.contains(dragFingerRoot) && listNow.contains(item)) {
                                                    val without = listNow.filterNot { it == item }
                                                    val targetIdx = computeInsertIndex(dragFingerRoot.x, without)
                                                    val next = without.toMutableList().apply {
                                                        add(targetIdx.coerceIn(0, size), item)
                                                    }
                                                    if (next != listNow) {
                                                        activeTools = next
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val dropped = draggingItem
                                                val finger = dragFingerRoot
                                                if (dropped != null) {
                                                    if (currentBottomZone.contains(finger) || finger.y > currentTopZone.bottom + 10f) {
                                                        activeTools = currentActiveTools.filterNot { it == dropped }
                                                    }
                                                }
                                                draggingItem = null
                                            },
                                            onDragCancel = {
                                                draggingItem = null
                                            }
                                        )
                                    }
                                    .padding(vertical = 5.dp, horizontal = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                EditableDockItemIcon(item, Color(0xFF0F172A), 18)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    color = Color(0xFF1E293B),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Pinned More button
                        Column(
                            modifier = Modifier
                                .width(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE0F2FE).copy(alpha = 0.7f))
                                .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(10.dp))
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            MoreDotsIcon(Color(0xFF0284C7), 18.dp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "More",
                                color = Color(0xFF0284C7),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // BOTTOM HALF: Hidden Tools Tray
                val isOverBottom = draggingItem != null && currentBottomZone.contains(dragFingerRoot)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { bottomZoneBounds = it.boundsInRoot() }
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                if (isOverBottom) {
                                    listOf(Color(0xFFE0F2FE), Color(0xFFDBEAFE))
                                } else {
                                    listOf(Color(0x99F8FAFC), Color(0xAAE2E8F0))
                                }
                            )
                        )
                        .border(
                            1.2.dp,
                            if (isOverBottom) Color(0xFF38BDF8) else Color(0x99CBD5E1),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hidden Tools (${hiddenTools.size})",
                            color = Color(0xFF334155),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Drag up or tap to add",
                            color = Color(0xFF64748B),
                            fontSize = 9.5.sp
                        )
                    }

                    if (hiddenTools.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0x66FFFFFF))
                                .border(1.dp, Color(0x88CBD5E1), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Drag any tool from Navigator Bar down here to hide it",
                                color = Color(0xFF64748B),
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hiddenTools.forEach { item ->
                                val isDragged = draggingItem == item
                                val tileInteraction = remember { MutableInteractionSource() }
                                Column(
                                    modifier = Modifier
                                        .onGloballyPositioned { coords ->
                                            itemBoundsMap[item] = coords.boundsInRoot()
                                        }
                                        .alpha(if (isDragged) 0.25f else 1f)
                                        .width(60.dp)
                                        .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = Color(0x220284C7))
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(12.dp))
                                        .clickable(
                                            interactionSource = tileInteraction,
                                            indication = null
                                        ) {
                                            SoundEffects.playClick()
                                            if (item !in currentActiveTools) {
                                                activeTools = currentActiveTools + item
                                            }
                                        }
                                        .pointerInput(item) {
                                            detectDragGestures(
                                                onDragStart = { localOffset ->
                                                    SoundEffects.playClick()
                                                    draggingItem = item
                                                    val itemRect = itemBoundsMap[item]
                                                    dragFingerRoot = if (itemRect != null) {
                                                        itemRect.topLeft + localOffset
                                                    } else {
                                                        currentBottomZone.center
                                                    }
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dragFingerRoot += dragAmount
                                                },
                                                onDragEnd = {
                                                    val dropped = draggingItem
                                                    val finger = dragFingerRoot
                                                    if (dropped != null) {
                                                        if (currentTopZone.contains(finger) || finger.y < currentBottomZone.top - 8f) {
                                                            val listNow = currentActiveTools
                                                            if (dropped !in listNow) {
                                                                val insertIdx = computeInsertIndex(finger.x, listNow)
                                                                activeTools = listNow.toMutableList().apply {
                                                                    add(insertIdx.coerceIn(0, size), dropped)
                                                                }
                                                            }
                                                        }
                                                    }
                                                    draggingItem = null
                                                },
                                                onDragCancel = {
                                                    draggingItem = null
                                                }
                                            )
                                        }
                                        .padding(vertical = 7.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    EditableDockItemIcon(item, Color(0xFF1E293B), 19)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = item.label,
                                        color = Color(0xFF1E293B),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smooth Floating Drag Ghost Badge
        val activeDrag = draggingItem
        if (activeDrag != null) {
            val localX = (dragFingerRoot.x - rootBounds.left - 30f).roundToInt()
            val localY = (dragFingerRoot.y - rootBounds.top - 30f).roundToInt()
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(localX, localY) }
                    .zIndex(95f)
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                    }
                    .width(60.dp)
                    .shadow(16.dp, RoundedCornerShape(13.dp), ambientColor = Color(0x880284C7))
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE))))
                    .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(13.dp))
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EditableDockItemIcon(activeDrag, Color(0xFF0284C7), 20)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = activeDrag.label,
                        color = Color(0xFF0369A1),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * iOS 26/27 3D Liquid Glass Exit Confirmation Dialog
 */
@Composable
fun ExitConfirmGlassDialog(
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit
) {
    val scrimInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(85f)
            .background(Color(0x66020617))
            .clickable(
                interactionSource = scrimInteraction,
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        val cardInteraction = remember { MutableInteractionSource() }
        Column(
            modifier = Modifier
                .widthIn(min = 290.dp, max = 350.dp)
                .shadow(30.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x660EA5E9))
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF8FFFFFF), Color(0xEEF0F7FF), Color(0xE8E2EEFF))
                    )
                )
                .border(
                    1.6.dp,
                    Brush.verticalGradient(listOf(Color.White, Color(0x9938BDF8))),
                    RoundedCornerShape(28.dp)
                )
                .clickable(interactionSource = cardInteraction, indication = null, onClick = {})
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .shadow(12.dp, CircleShape, ambientColor = Color(0x55EF4444))
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color.White, Color(0xFFFEE2E2))))
                    .border(1.4.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                ExitToolIcon(34.dp)
            }

            Text(
                text = "Do you want to exit?",
                color = Color(0xFF0F172A),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Your whiteboard pages are saved automatically.",
                color = Color(0xFF475569),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .shadow(6.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x22000000))
                        .clip(RoundedCornerShape(15.dp))
                        .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9))))
                        .border(1.2.dp, Color(0xFFCBD5E1), RoundedCornerShape(15.dp))
                        .clickable {
                            SoundEffects.playClick()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("No", color = Color(0xFF1E293B), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .shadow(10.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x77EF4444))
                        .clip(RoundedCornerShape(15.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFFDC2626))))
                        .border(1.2.dp, Color(0xBBFFFFFF), RoundedCornerShape(15.dp))
                        .clickable {
                            SoundEffects.playClick()
                            onConfirmExit()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Yes", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
