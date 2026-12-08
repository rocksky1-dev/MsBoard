package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.ui.theme.MsColors

private val NavyInk = Color(0xFF1E293B)

private enum class MenuSubPanel {
    NONE, CONFIRM_NEW, EXPORT, BACKGROUND, TEMPLATES
}

@Composable
fun HamburgerMenuPopup(
    hasExistingWork: Boolean,
    statusMessage: String?,
    onNewBoardConfirmed: () -> Unit,
    onOpenProject: () -> Unit,
    onSaveProject: () -> Unit,
    onImportFile: () -> Unit,
    onExportPdfHd: () -> Unit,
    onExportPdf480p: () -> Unit,
    onExportPng: () -> Unit,
    onExportPptx: () -> Unit,
    onApplyBackground: (BoardBackground) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var subPanel by remember { mutableStateOf(MenuSubPanel.NONE) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Main Vertical Hamburger Menu Panel (matches reference screenshot)
        Column(
            modifier = Modifier
                .width(226.dp)
                .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x280F172A))
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF2F1F5FF))))
                .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Top-right Close (X) button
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

        // Compact Submenu Panel (only when needed)
        if (subPanel != MenuSubPanel.NONE) {
            Column(
                modifier = Modifier
                    .width(196.dp)
                    .shadow(16.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x280F172A))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF2F1F5FF))))
                    .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        Text("Export As", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.TextMuted)
                        SubMenuItem("PDF (All Pages)") { onExportPdfHd(); onClose() }
                        SubMenuItem("480p Compressed PDF") { onExportPdf480p(); onClose() }
                        SubMenuItem("PNG (Current Page)") { onExportPng(); onClose() }
                        SubMenuItem("PPTX Presentation") { onExportPptx(); onClose() }
                    }
                    MenuSubPanel.BACKGROUND -> {
                        Text("Board Background", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.TextMuted)
                        SubMenuItem("Plain White") { onApplyBackground(BoardBackground.WHITE); onClose() }
                        SubMenuItem("Light Grid") { onApplyBackground(BoardBackground.LIGHT_GRID); onClose() }
                        SubMenuItem("Dotted") { onApplyBackground(BoardBackground.DOTTED); onClose() }
                        SubMenuItem("Notebook") { onApplyBackground(BoardBackground.RULED); onClose() }
                        SubMenuItem("Graph") { onApplyBackground(BoardBackground.GRAPH_PAPER); onClose() }
                        SubMenuItem("Dark Board") { onApplyBackground(BoardBackground.DARK_SLATE); onClose() }
                    }
                    MenuSubPanel.TEMPLATES -> {
                        Text("Templates", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.TextMuted)
                        SubMenuItem("Blank") { onApplyBackground(BoardBackground.WHITE); onClose() }
                        SubMenuItem("Ruled Notebook") { onApplyBackground(BoardBackground.RULED); onClose() }
                        SubMenuItem("Grid") { onApplyBackground(BoardBackground.LIGHT_GRID); onClose() }
                        SubMenuItem("Graph Paper") { onApplyBackground(BoardBackground.GRAPH_PAPER); onClose() }
                        SubMenuItem("Dotted Paper") { onApplyBackground(BoardBackground.DOTTED); onClose() }
                        SubMenuItem("Isometric Grid") { onApplyBackground(BoardBackground.ISOMETRIC); onClose() }
                        SubMenuItem("Science Notes") { onApplyBackground(BoardBackground.GRAPH_PAPER); onClose() }
                        SubMenuItem("Mathematics") { onApplyBackground(BoardBackground.MATH_GRID); onClose() }
                    }
                    MenuSubPanel.NONE -> Unit
                }
            }
        }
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
            .padding(horizontal = 8.dp, vertical = 8.dp),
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
