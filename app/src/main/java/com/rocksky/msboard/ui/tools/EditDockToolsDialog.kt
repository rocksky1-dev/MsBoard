package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
    INSERT("Insert")
}

fun defaultDockOrder(): List<EditableDockItem> = EditableDockItem.values().toList()

fun parseDockOrder(raw: String?): List<EditableDockItem> {
    if (raw == null) return defaultDockOrder()
    if (raw.isBlank()) return emptyList()
    val parsed = raw.split(",")
        .mapNotNull { token -> EditableDockItem.values().firstOrNull { it.name == token.trim() } }
        .distinct()
    return parsed
}

fun serializeDockOrder(items: List<EditableDockItem>): String =
    items.joinToString(",") { it.name }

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
    val popupW = (cfg.screenWidthDp - 32).coerceIn(320, 620).dp
    val popupMaxH = (cfg.screenHeightDp - 48).coerceIn(300, 460).dp

    var activeTools by remember(initialActiveTools) { mutableStateOf(initialActiveTools) }
    val hiddenTools = remember(activeTools) {
        EditableDockItem.values().filter { it !in activeTools }
    }

    var rootBounds by remember { mutableStateOf(Rect.Zero) }
    var topZoneBounds by remember { mutableStateOf(Rect.Zero) }
    var bottomZoneBounds by remember { mutableStateOf(Rect.Zero) }
    val itemBoundsMap = remember { mutableStateMapOf<EditableDockItem, Rect>() }

    var draggingItem by remember { mutableStateOf<EditableDockItem?>(null) }
    var dragFromTop by remember { mutableStateOf(true) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }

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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(70f)
            .background(Color(0x66020617))
            .clickable(enabled = true, onClick = {})
            .onGloballyPositioned { rootBounds = it.boundsInRoot() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = popupW)
                .width(popupW)
                .heightIn(max = popupMaxH)
                .shadow(28.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x552563EB))
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFAFFFFFF), Color(0xEFF0F7FF), Color(0xEAE2EEFF))
                    )
                )
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(Color.White, Color(0xAA60A5FA))),
                    RoundedCornerShape(26.dp)
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                        .border(1.dp, Color(0xAAFFFFFF), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    FourSquaresBlueIcon(18.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Edit Tools",
                        color = Color(0xFF0F172A),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Drag tools to reorder or move between Navigator Bar & Hidden Tray",
                        color = Color(0xFF475569),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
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
                    CloseCrossIcon(Color(0xFF1E293B), 13.dp)
                }
            }

            // TOP HALF: Navigator Bar (Active Tools)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { topZoneBounds = it.boundsInRoot() }
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            if (draggingItem != null && topZoneBounds.contains(dragFingerRoot)) {
                                listOf(Color(0xFFE0F2FE), Color(0xFFD0E8FF))
                            } else {
                                listOf(Color(0xCCFFFFFF), Color(0xBBE8F1FF))
                            }
                        )
                    )
                    .border(
                        1.3.dp,
                        if (draggingItem != null && topZoneBounds.contains(dragFingerRoot)) Color(0xFF38BDF8) else Color(0xAAFFFFFF),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Navigator Bar (${activeTools.size})",
                        color = Color(0xFF0369A1),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Drag sideways to reorder • Drag down to hide",
                        color = Color(0xFF64748B),
                        fontSize = 10.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(6.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x330284C7))
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F7FF)))
                        )
                        .border(1.1.dp, Color(0xFFBAE6FD), RoundedCornerShape(15.dp))
                        .padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeTools.isEmpty()) {
                        Text(
                            text = "Drop tools here",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    } else {
                        activeTools.forEach { item ->
                            val isDragged = draggingItem == item
                            Column(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        itemBoundsMap[item] = coords.boundsInRoot()
                                    }
                                    .alpha(if (isDragged) 0.28f else 1f)
                                    .width(54.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(11.dp))
                                    .pointerInput(item, activeTools) {
                                        detectDragGestures(
                                            onDragStart = { localOffset ->
                                                SoundEffects.playClick()
                                                draggingItem = item
                                                dragFromTop = true
                                                val itemRect = itemBoundsMap[item]
                                                dragFingerRoot = if (itemRect != null) {
                                                    itemRect.topLeft + localOffset
                                                } else {
                                                    topZoneBounds.center
                                                }
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragFingerRoot += dragAmount
                                                if (topZoneBounds.contains(dragFingerRoot) && activeTools.contains(item)) {
                                                    val without = activeTools.filterNot { it == item }
                                                    val targetIdx = computeInsertIndex(dragFingerRoot.x, without)
                                                    val next = without.toMutableList().apply {
                                                        add(targetIdx.coerceIn(0, size), item)
                                                    }
                                                    if (next != activeTools) {
                                                        activeTools = next
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                val dropped = draggingItem
                                                val finger = dragFingerRoot
                                                if (dropped != null) {
                                                    if (bottomZoneBounds.contains(finger) || finger.y > topZoneBounds.bottom + 14f) {
                                                        activeTools = activeTools.filterNot { it == dropped }
                                                    }
                                                }
                                                draggingItem = null
                                            },
                                            onDragCancel = {
                                                draggingItem = null
                                            }
                                        )
                                    }
                                    .padding(vertical = 6.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                EditableDockItemIcon(item, Color(0xFF0F172A), 19)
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

                    // Pinned More button (always stays on Navigator Bar)
                    Column(
                        modifier = Modifier
                            .width(50.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFFE0F2FE).copy(alpha = 0.7f))
                            .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(11.dp))
                            .padding(vertical = 6.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MoreDotsIcon(Color(0xFF0284C7), 19.dp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "More",
                            color = Color(0xFF0284C7),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Divider line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0x5593C5FD))
            )

            // BOTTOM HALF: Hidden / Available Tools Tray
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { bottomZoneBounds = it.boundsInRoot() }
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            if (draggingItem != null && bottomZoneBounds.contains(dragFingerRoot)) {
                                listOf(Color(0xFFE0F2FE), Color(0xFFDBEAFE))
                            } else {
                                listOf(Color(0x99F8FAFC), Color(0xAAE2E8F0))
                            }
                        )
                    )
                    .border(
                        1.2.dp,
                        if (draggingItem != null && bottomZoneBounds.contains(dragFingerRoot)) Color(0xFF38BDF8) else Color(0x99CBD5E1),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hidden Tools (${hiddenTools.size})",
                        color = Color(0xFF334155),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Drag up or tap to restore",
                        color = Color(0xFF64748B),
                        fontSize = 10.sp
                    )
                }

                if (hiddenTools.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x66FFFFFF))
                            .border(1.dp, Color(0x88CBD5E1), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Drag any tool from Navigator Bar down here to hide it",
                            color = Color(0xFF64748B),
                            fontSize = 11.5.sp,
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
                            Column(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        itemBoundsMap[item] = coords.boundsInRoot()
                                    }
                                    .alpha(if (isDragged) 0.28f else 1f)
                                    .width(62.dp)
                                    .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = Color(0x220284C7))
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFBFDBFE), RoundedCornerShape(12.dp))
                                    .clickable {
                                        SoundEffects.playClick()
                                        if (item !in activeTools) {
                                            activeTools = activeTools + item
                                        }
                                    }
                                    .pointerInput(item, activeTools) {
                                        detectDragGestures(
                                            onDragStart = { localOffset ->
                                                SoundEffects.playClick()
                                                draggingItem = item
                                                dragFromTop = false
                                                val itemRect = itemBoundsMap[item]
                                                dragFingerRoot = if (itemRect != null) {
                                                    itemRect.topLeft + localOffset
                                                } else {
                                                    bottomZoneBounds.center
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
                                                    if (topZoneBounds.contains(finger) || finger.y < bottomZoneBounds.top - 10f) {
                                                        if (dropped !in activeTools) {
                                                            val insertIdx = computeInsertIndex(finger.x, activeTools)
                                                            activeTools = activeTools.toMutableList().apply {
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
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                EditableDockItemIcon(item, Color(0xFF1E293B), 20)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = item.label,
                                    color = Color(0xFF1E293B),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Footer: Reset | Cancel | Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .shadow(4.dp, RoundedCornerShape(13.dp))
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(13.dp))
                        .clickable {
                            SoundEffects.playClick()
                            activeTools = defaultDockOrder()
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Reset", color = Color(0xFF334155), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .shadow(4.dp, RoundedCornerShape(13.dp))
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(13.dp))
                        .clickable {
                            SoundEffects.playClick()
                            onDismiss()
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", color = Color(0xFF475569), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }

                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .shadow(10.dp, RoundedCornerShape(13.dp), ambientColor = Color(0x882563EB))
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)))
                        )
                        .border(1.2.dp, Color(0xBBFFFFFF), RoundedCornerShape(13.dp))
                        .clickable {
                            SoundEffects.playClick()
                            onSave(activeTools)
                        }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Floating Drag Ghost Badge under the user's finger
        val activeDrag = draggingItem
        if (activeDrag != null) {
            val localX = (dragFingerRoot.x - rootBounds.left - 34f).roundToInt()
            val localY = (dragFingerRoot.y - rootBounds.top - 34f).roundToInt()
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(localX, localY) }
                    .zIndex(95f)
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                    }
                    .width(64.dp)
                    .shadow(16.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x880284C7))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE))))
                    .border(1.6.dp, Color(0xFF38BDF8), RoundedCornerShape(14.dp))
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    EditableDockItemIcon(activeDrag, Color(0xFF0284C7), 21)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = activeDrag.label,
                        color = Color(0xFF0369A1),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
