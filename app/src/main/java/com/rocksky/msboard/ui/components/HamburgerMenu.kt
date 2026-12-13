package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.ui.theme.liquidGlass3D

private val NavyInk = Color(0xFF1E293B)

private enum class MenuSubPanel {
    NONE, CONFIRM_NEW, EXPORT, BACKGROUND, TEMPLATES
}

private val PRESET_BG_COLORS = listOf(
    0xFFFFFFFF.toInt(), // Pure White
    0xFFFEFCE8.toInt(), // Warm Cream
    0xFFEFF6FF.toInt(), // Sky Ice
    0xFFECFDF5.toInt(), // Soft Mint
    0xFFFDF2F8.toInt(), // Soft Rose
    0xFF000000.toInt(), // Pure Black
    0xFF0F172A.toInt(), // Dark Slate
    0xFF0F2419.toInt()  // Classic Blackboard
)

private val BG_TYPES = listOf(
    BoardBackground.WHITE to "Blank",
    BoardBackground.LIGHT_GRID to "Grid",
    BoardBackground.DOTTED to "Dotted",
    BoardBackground.RULED to "Notebook",
    BoardBackground.GRAPH_PAPER to "Graph",
    BoardBackground.ISOMETRIC to "Isometric"
)

private fun hsvToColorInt(hue: Float, sat: Float, value: Float): Int {
    return android.graphics.Color.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))
}

@Composable
fun HamburgerMenuPopup(
    hasExistingWork: Boolean,
    statusMessage: String?,
    currentBackground: BoardBackground = BoardBackground.WHITE,
    currentCustomBgColor: Int? = null,
    onNewBoardConfirmed: () -> Unit,
    onOpenProject: () -> Unit,
    onSaveProject: () -> Unit,
    onImportFile: () -> Unit,
    onExportPdfHd: () -> Unit,
    onExportPdf480p: () -> Unit,
    onExportPng: () -> Unit,
    onExportPptx: () -> Unit,
    onApplyBackground: (BoardBackground) -> Unit,
    onSaveBackgroundWithColor: (BoardBackground, Int?) -> Unit = { bg, _ -> onApplyBackground(bg) },
    onOpenPptTemplates: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subPanel by remember { mutableStateOf(MenuSubPanel.NONE) }

    val initialBgColor = currentCustomBgColor ?: when (currentBackground) {
        BoardBackground.DARK_SLATE -> 0xFF0F172A.toInt()
        BoardBackground.BLACKBOARD -> 0xFF0F2419.toInt()
        else -> 0xFFFFFFFF.toInt()
    }
    var selectedBgColor by remember(currentCustomBgColor, currentBackground) { mutableStateOf(initialBgColor) }
    var selectedBgType by remember(currentBackground) {
        mutableStateOf(
            if (currentBackground == BoardBackground.DARK_SLATE || currentBackground == BoardBackground.BLACKBOARD) {
                BoardBackground.WHITE // Blank pattern
            } else {
                currentBackground
            }
        )
    }
    var hueValue by remember { mutableFloatStateOf(210f) }
    var toneValue by remember { mutableFloatStateOf(0.92f) }
    var satValue by remember { mutableFloatStateOf(0.65f) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        val maxMenuH = (LocalConfiguration.current.screenHeightDp - 74f).coerceIn(250f, 560f).dp
        // Main Vertical Hamburger Menu Panel (scrollable on any screen size)
        Column(
            modifier = Modifier
                .width(226.dp)
                .heightIn(max = maxMenuH)
                .liquidGlass3D(cornerRadius = 20.dp, elevation = 20.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClose)
                        .padding(4.dp)
                ) {
                    CloseXIcon(NavyInk)
                }
            }

            MenuOptionRow("New Board", icon = { NewBoardIcon(NavyInk) }) {
                if (hasExistingWork) {
                    subPanel = MenuSubPanel.CONFIRM_NEW
                } else {
                    onNewBoardConfirmed()
                    onClose()
                }
            }
            MenuOptionRow("Open Project", icon = { FolderOpenIcon(NavyInk) }) {
                onOpenProject()
            }
            MenuOptionRow("Save", icon = { SaveFloppyIcon(NavyInk) }) {
                onSaveProject()
            }
            MenuOptionRow("Import", icon = { ImportDownIcon(NavyInk) }) {
                onImportFile()
            }
            MenuOptionRow("Export", selected = subPanel == MenuSubPanel.EXPORT, icon = { ExportUpIcon(NavyInk) }) {
                subPanel = if (subPanel == MenuSubPanel.EXPORT) MenuSubPanel.NONE else MenuSubPanel.EXPORT
            }
            MenuOptionRow("Background", selected = subPanel == MenuSubPanel.BACKGROUND, icon = { ImageBgIcon(NavyInk) }) {
                subPanel = if (subPanel == MenuSubPanel.BACKGROUND) MenuSubPanel.NONE else MenuSubPanel.BACKGROUND
            }
            MenuOptionRow("PPT Templates", icon = { TemplatesGridIcon(Color(0xFF1D4ED8)) }) {
                onOpenPptTemplates()
                onClose()
            }
            MenuOptionRow("Templates", selected = subPanel == MenuSubPanel.TEMPLATES, icon = { TemplatesGridIcon(NavyInk) }) {
                subPanel = if (subPanel == MenuSubPanel.TEMPLATES) MenuSubPanel.NONE else MenuSubPanel.TEMPLATES
            }

            if (!statusMessage.isNullOrBlank()) {
                Text(
                    text = statusMessage,
                    fontSize = 10.sp,
                    color = MsColors.SelectBlue,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
        }

        // Submenu Panel
        if (subPanel != MenuSubPanel.NONE) {
            val panelWidth = if (subPanel == MenuSubPanel.BACKGROUND) 316.dp else 196.dp
            Column(
                modifier = Modifier
                    .width(panelWidth)
                    .heightIn(max = maxMenuH)
                    .shadow(20.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x302563EB))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xEEF0F6FF))))
                    .border(1.2.dp, Color(0xFFBFDBFE), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (subPanel) {
                    MenuSubPanel.CONFIRM_NEW -> {
                        Text("Create New Board?", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NavyInk)
                        Text("Current unsaved strokes on this view will be cleared.", fontSize = 10.sp, color = MsColors.TextMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            SubMenuItem("New Board", isDanger = true) {
                                onNewBoardConfirmed()
                                subPanel = MenuSubPanel.NONE
                                onClose()
                            }
                            SubMenuItem("Cancel") { subPanel = MenuSubPanel.NONE }
                        }
                    }

                    MenuSubPanel.EXPORT -> {
                        Text("Export PPTX", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.TextMuted)
                        SubMenuItem("Export All Slides (.pptx)") { onExportPptx(); onClose() }
                    }

                    MenuSubPanel.BACKGROUND -> {
                        // Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ImageBgIcon(Color(0xFF1D4ED8))
                                Text("Board Background", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NavyInk)
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(selectedBgColor))
                                    .border(1.5.dp, Color(0xFF93C5FD), CircleShape)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                        // Preset 7 Colors
                        Text("Color Presets", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MsColors.TextMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PRESET_BG_COLORS.forEach { argb ->
                                val isSel = selectedBgColor == argb
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (isSel) 2.5.dp else 1.dp,
                                            color = if (isSel) Color(0xFF2563EB) else Color(0xFFCBD5E1),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedBgColor = argb },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSel) {
                                        val isDarkSwatch = (0.299f * Color(argb).red + 0.587f * Color(argb).green + 0.114f * Color(argb).blue) < 0.45f
                                        CheckTickIcon(if (isDarkSwatch) Color.White else Color(0xFF2563EB))
                                    }
                                }
                            }
                        }

                        // Hue Color Picker Slider + Tone/Brightness Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Custom Hue Picker", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MsColors.TextMuted)
                            Text(
                                text = String.format("#%06X", 0xFFFFFF and selectedBgColor),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8)
                            )
                        }

                        // 2D Saturation / Brightness Box (Accurate HSV)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                                .background(Color(hsvToColorInt(hueValue, 1f, 1f)))
                                .pointerInput(Unit) {
                                    detectTapGestures { pos ->
                                        satValue = (pos.x / size.width).coerceIn(0f, 1f)
                                        toneValue = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                                        selectedBgColor = hsvToColorInt(hueValue, satValue, toneValue)
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        satValue = (change.position.x / size.width).coerceIn(0f, 1f)
                                        toneValue = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                                        selectedBgColor = hsvToColorInt(hueValue, satValue, toneValue)
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Brush.horizontalGradient(listOf(Color.White, Color.Transparent)))
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                            )
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val cx = satValue.coerceIn(0f, 1f) * size.width
                                val cy = (1f - toneValue.coerceIn(0f, 1f)) * size.height
                                drawCircle(Color.White, 8f, Offset(cx, cy), style = Stroke(3f))
                                drawCircle(Color(0xFF0F172A), 8f, Offset(cx, cy), style = Stroke(1.4f))
                            }
                        }

                        // Accurate Rainbow Hue Bar (Tap + Drag)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                                .pointerInput(Unit) {
                                    detectTapGestures { pos ->
                                        hueValue = ((pos.x / size.width).coerceIn(0f, 1f)) * 360f
                                        if (satValue < 0.05f || toneValue < 0.05f) {
                                            satValue = 0.85f
                                            toneValue = 0.90f
                                        }
                                        selectedBgColor = hsvToColorInt(hueValue, satValue, toneValue)
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectDragGestures { change, _ ->
                                        change.consume()
                                        hueValue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                                        if (satValue < 0.05f || toneValue < 0.05f) {
                                            satValue = 0.85f
                                            toneValue = 0.90f
                                        }
                                        selectedBgColor = hsvToColorInt(hueValue, satValue, toneValue)
                                    }
                                }
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val rainbow = listOf(
                                    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                )
                                drawRect(Brush.horizontalGradient(rainbow))
                                val thumbX = (hueValue / 360f).coerceIn(0f, 1f) * size.width
                                drawCircle(Color.White, 8.5f, Offset(thumbX, size.height / 2f))
                                drawCircle(Color(0xFF1E293B), 8.5f, Offset(thumbX, size.height / 2f), style = Stroke(2f))
                            }
                        }

                        // Background Type Grid (Blank default + 5 pattern types with icons)
                        Text("Type", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MsColors.TextMuted)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BG_TYPES.chunked(3).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { (bgKind, label) ->
                                        val isSel = selectedBgType == bgKind
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSel) Color(0xFFDBEAFE) else Color.White)
                                                .border(
                                                    width = if (isSel) 1.5.dp else 1.dp,
                                                    color = if (isSel) Color(0xFF2563EB) else Color(0xFFE2E8F0),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable { selectedBgType = bgKind }
                                                .padding(vertical = 7.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            BgTypeVectorIcon(bgKind, if (isSel) Color(0xFF1D4ED8) else NavyInk)
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) Color(0xFF1D4ED8) else NavyInk
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        }

                        // Save Button (always pinned & visible)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                                .clickable {
                                    onSaveBackgroundWithColor(selectedBgType, selectedBgColor)
                                    subPanel = MenuSubPanel.NONE
                                    onClose()
                                },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SaveFloppyIcon(Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Background", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    MenuSubPanel.TEMPLATES -> {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                        Text("Templates", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.TextMuted)
                        SubMenuItem("Blank") { onSaveBackgroundWithColor(BoardBackground.WHITE, null); onClose() }
                        SubMenuItem("Ruled Notebook") { onSaveBackgroundWithColor(BoardBackground.RULED, null); onClose() }
                        SubMenuItem("Grid") { onSaveBackgroundWithColor(BoardBackground.LIGHT_GRID, null); onClose() }
                        SubMenuItem("Graph Paper") { onSaveBackgroundWithColor(BoardBackground.GRAPH_PAPER, null); onClose() }
                        SubMenuItem("Dotted Paper") { onSaveBackgroundWithColor(BoardBackground.DOTTED, null); onClose() }
                        SubMenuItem("Isometric Grid") { onSaveBackgroundWithColor(BoardBackground.ISOMETRIC, null); onClose() }
                        SubMenuItem("Science Notes") { onSaveBackgroundWithColor(BoardBackground.GRAPH_PAPER, null); onClose() }
                        SubMenuItem("Mathematics") { onSaveBackgroundWithColor(BoardBackground.MATH_GRID, null); onClose() }
                        }
                    }

                    MenuSubPanel.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun BgTypeVectorIcon(kind: BoardBackground, tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val sw = 1.4f
        drawRoundRect(tint, Offset(1f, 1f), Size(w - 2f, h - 2f), CornerRadius(3f), style = Stroke(sw))
        when (kind) {
            BoardBackground.WHITE -> Unit
            BoardBackground.LIGHT_GRID, BoardBackground.GRAPH_PAPER -> {
                val step = if (kind == BoardBackground.GRAPH_PAPER) w / 4f else w / 3f
                var x = step
                while (x < w - 2f) { drawLine(tint, Offset(x, 2f), Offset(x, h - 2f), 1f); x += step }
                var y = step
                while (y < h - 2f) { drawLine(tint, Offset(2f, y), Offset(w - 2f, y), 1f); y += step }
            }
            BoardBackground.DOTTED -> {
                for (ix in 1..3) for (iy in 1..3) {
                    drawCircle(tint, 1.3f, Offset(w * ix / 4f, h * iy / 4f))
                }
            }
            BoardBackground.RULED -> {
                for (iy in 1..3) {
                    val y = h * iy / 4f
                    drawLine(tint, Offset(2f, y), Offset(w - 2f, y), 1.2f)
                }
            }
            BoardBackground.ISOMETRIC -> {
                drawLine(tint, Offset(w * 0.2f, 2f), Offset(w * 0.8f, h - 2f), 1f)
                drawLine(tint, Offset(w * 0.8f, 2f), Offset(w * 0.2f, h - 2f), 1f)
            }
            else -> Unit
        }
    }
}

@Composable
private fun CheckTickIcon(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.2f, h * 0.52f)
            lineTo(w * 0.42f, h * 0.74f)
            lineTo(w * 0.82f, h * 0.28f)
        }
        drawPath(p, tint, style = Stroke(2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun MenuOptionRow(
    label: String,
    selected: Boolean = false,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFFE0EAFF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = NavyInk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        ChevronRightIcon(NavyInk)
    }
}

@Composable
private fun SubMenuItem(label: String, isDanger: Boolean = false, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (isDanger) MsColors.DangerRed else NavyInk,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isDanger) Color(0xFFFEE2E2) else Color(0xFFF8FAFC))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    )
}

@Composable
private fun CloseXIcon(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.13f
        drawLine(tint, Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), sw, StrokeCap.Round)
    }
}

@Composable
private fun ChevronRightIcon(tint: Color) {
    Canvas(modifier = Modifier.size(13.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.13f
        drawLine(tint, Offset(w * 0.35f, h * 0.20f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.68f, h * 0.50f), Offset(w * 0.35f, h * 0.80f), sw, StrokeCap.Round)
    }
}

@Composable
private fun NewBoardIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        val p = Path().apply {
            moveTo(w * 0.22f, h * 0.14f); lineTo(w * 0.62f, h * 0.14f)
            lineTo(w * 0.78f, h * 0.30f); lineTo(w * 0.78f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.86f); close()
        }
        drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.50f, h * 0.44f), Offset(w * 0.50f, h * 0.68f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.56f), Offset(w * 0.62f, h * 0.56f), sw, StrokeCap.Round)
    }
}

@Composable
private fun FolderOpenIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        val p = Path().apply {
            moveTo(w * 0.14f, h * 0.24f); lineTo(w * 0.42f, h * 0.24f)
            lineTo(w * 0.52f, h * 0.34f); lineTo(w * 0.86f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.80f); lineTo(w * 0.14f, h * 0.80f); close()
        }
        drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
    }
}

@Composable
private fun SaveFloppyIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), CornerRadius(w * 0.1f), style = Stroke(sw))
        drawRect(tint, Offset(w * 0.30f, h * 0.16f), Size(w * 0.40f, h * 0.24f), style = Stroke(sw))
        drawRect(tint, Offset(w * 0.28f, h * 0.54f), Size(w * 0.44f, h * 0.30f), style = Stroke(sw))
    }
}

@Composable
private fun ImportDownIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.64f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.48f), Offset(w * 0.50f, h * 0.64f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.48f), Offset(w * 0.50f, h * 0.64f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.80f), Offset(w * 0.82f, h * 0.80f), sw, StrokeCap.Round)
    }
}

@Composable
private fun ExportUpIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawLine(tint, Offset(w * 0.50f, h * 0.64f), Offset(w * 0.50f, h * 0.16f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.32f), Offset(w * 0.50f, h * 0.16f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.32f), Offset(w * 0.50f, h * 0.16f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.18f, h * 0.80f), Offset(w * 0.82f, h * 0.80f), sw, StrokeCap.Round)
    }
}

@Composable
private fun ImageBgIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawRoundRect(tint, Offset(w * 0.14f, h * 0.18f), Size(w * 0.72f, h * 0.64f), CornerRadius(w * 0.1f), style = Stroke(sw))
        drawCircle(tint, w * 0.07f, Offset(w * 0.34f, h * 0.38f))
        val p = Path().apply {
            moveTo(w * 0.20f, h * 0.74f); lineTo(w * 0.44f, h * 0.52f)
            lineTo(w * 0.60f, h * 0.66f); lineTo(w * 0.72f, h * 0.56f); lineTo(w * 0.82f, h * 0.74f)
        }
        drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
    }
}

@Composable
private fun TemplatesGridIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.09f
        drawRoundRect(tint, Offset(w * 0.16f, h * 0.16f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), style = Stroke(sw))
        drawRoundRect(tint, Offset(w * 0.56f, h * 0.16f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), style = Stroke(sw))
        drawRoundRect(tint, Offset(w * 0.16f, h * 0.56f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), style = Stroke(sw))
        drawRoundRect(tint, Offset(w * 0.56f, h * 0.56f), Size(w * 0.28f, h * 0.28f), CornerRadius(w * 0.06f), style = Stroke(sw))
    }
}
