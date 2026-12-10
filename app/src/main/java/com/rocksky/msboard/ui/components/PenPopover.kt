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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.model.PenInputMode
import com.rocksky.msboard.ui.icons.Cube3DIcon
import com.rocksky.msboard.ui.icons.PenToolIcon
import com.rocksky.msboard.ui.icons.ShapesToolIcon
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.ui.theme.liquidGlass3D
import kotlin.math.roundToInt

private val PenNavy = Color(0xFF0F172A)
private val PenBlue = Color(0xFF1D4ED8)

private val QuickColors = listOf(
    Color(0xFF0F172A), // Black
    Color(0xFFEF4444), // Red
    Color(0xFF2563EB), // Blue
    Color(0xFF16A34A), // Green
    Color(0xFFF97316), // Orange
    Color(0xFFEAB308), // Yellow
    Color(0xFF9333EA)  // Purple
)

@Composable
fun PenPopover(
    penInputMode: PenInputMode,
    activeColor: Color,
    strokeWidth: Float,
    highlightBlinkEnabled: Boolean = true,
    onHighlightBlinkChange: (Boolean) -> Unit = {},
    isRainbowColor: Boolean = false,
    onRainbowSelect: (Boolean) -> Unit = {},
    onModeChange: (PenInputMode) -> Unit,
    onColorChange: (Color) -> Unit,
    onWidthChange: (Float) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvancedPicker by remember { mutableStateOf(false) }

    // HSV state for advanced colour picker
    val hsvInit = remember(activeColor) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(activeColor.toArgb(), arr)
        arr
    }
    var hue by remember(activeColor) { mutableFloatStateOf(hsvInit[0]) }
    var sat by remember(activeColor) { mutableFloatStateOf(hsvInit[1]) }
    var bri by remember(activeColor) { mutableFloatStateOf(hsvInit[2]) }
    val previewColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, bri)))
    var hexText by remember(previewColor) {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and previewColor.toArgb()))
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // Main Compact Pen Popup (matches reference screenshot)
        Column(
            modifier = Modifier
                .width(292.dp)
                .liquidGlass3D(cornerRadius = 20.dp, elevation = 20.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top-right X close button
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClose)
                        .padding(3.dp)
                ) {
                    PenCloseX(PenNavy)
                }
            }

            // Pen Modes: Pen | Star Pen | Highlight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PenModeCard(
                    label = "Pen",
                    selected = penInputMode == PenInputMode.NORMAL,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeChange(PenInputMode.NORMAL) }
                ) { tint -> PenToolIcon(tint, sizeDp = 18.dp) }

                PenModeCard(
                    label = "Shape AI",
                    selected = penInputMode == PenInputMode.SHAPE_PEN,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeChange(PenInputMode.SHAPE_PEN) }
                ) { tint -> ShapesToolIcon(tint, sizeDp = 18.dp) }

                PenModeCard(
                    label = "Star Pen",
                    selected = penInputMode == PenInputMode.STAR_PEN,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeChange(PenInputMode.STAR_PEN) }
                ) { tint -> StarPenIcon(tint) }

                PenModeCard(
                    label = "Highlight",
                    selected = penInputMode == PenInputMode.HIGHLIGHTER,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeChange(PenInputMode.HIGHLIGHTER) }
                ) { tint -> HighlightPenIcon(tint) }
            }

            // Blink ON/OFF toggle when Glowing Highlight Pen is active
            if (penInputMode == PenInputMode.HIGHLIGHTER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Blink:", fontSize = 10.sp, color = MsColors.TextMuted, fontWeight = FontWeight.SemiBold)
                    listOf(true to "Blink ON (5x + Fade)", false to "Blink OFF (Static)").forEach { (isOn, lbl) ->
                        val sel = highlightBlinkEnabled == isOn
                        Text(
                            text = lbl,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) PenBlue else PenNavy,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (sel) Color(0xFFE0EAFF) else Color(0xFFF1F5F9))
                                .border(1.dp, if (sel) PenBlue.copy(alpha = 0.45f) else Color(0xFFE2E8F0), RoundedCornerShape(7.dp))
                                .clickable { onHighlightBlinkChange(isOn) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Thickness Selector: (-) [====Slider====] [4 px] (+)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CircleStepBtn("-") { onWidthChange((strokeWidth - 1f).coerceIn(2f, 32f)) }
                Slider(
                    value = strokeWidth,
                    onValueChange = { onWidthChange(it.coerceIn(2f, 32f)) },
                    valueRange = 2f..32f,
                    colors = SliderDefaults.colors(
                        thumbColor = PenBlue,
                        activeTrackColor = PenBlue,
                        inactiveTrackColor = Color(0xFFDBEAFE)
                    ),
                    modifier = Modifier.weight(1f).height(28.dp)
                )
                Text(
                    text = "${strokeWidth.roundToInt()} px",
                    color = PenNavy,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF1F5F9))
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
                CircleStepBtn("+") { onWidthChange((strokeWidth + 1f).coerceIn(2f, 32f)) }
            }

            // Quick Colour Row + Rainbow Picker Wheel
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickColors.forEach { c ->
                    val isSel = !isRainbowColor && c == activeColor
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(
                                width = if (isSel) 2.5.dp else 1.dp,
                                color = if (isSel) PenBlue else Color(0xFFCBD5E1),
                                shape = CircleShape
                            )
                            .clickable {
                                onRainbowSelect(false)
                                onColorChange(c)
                            }
                    )
                }
                // 7-Color Rainbow Ink Swatch
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFFEF4444),
                                    Color(0xFFF97316),
                                    Color(0xFFEAB308),
                                    Color(0xFF22C55E),
                                    Color(0xFF3B82F6),
                                    Color(0xFF6366F1),
                                    Color(0xFFA855F7)
                                )
                            )
                        )
                        .border(
                            width = if (isRainbowColor) 2.5.dp else 1.dp,
                            color = if (isRainbowColor) PenBlue else Color.White,
                            shape = CircleShape
                        )
                        .clickable { onRainbowSelect(true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("7", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
                // Rainbow Advanced Picker Button
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                            )
                        )
                        .border(1.5.dp, Color.White, CircleShape)
                        .clickable { showAdvancedPicker = !showAdvancedPicker }
                )
            }
        }

        // Secondary Compact Advanced Colour Picker (Hue + Sat/Bri + HEX + Apply)
        if (showAdvancedPicker) {
            Column(
                modifier = Modifier
                    .width(220.dp)
                    .shadow(16.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x280F172A))
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF2F1F5FF))))
                    .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Custom Colour", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PenNavy)

                // Saturation / Brightness 2D Area (Tap + Drag + Crosshair)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(10.dp))
                        .background(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width).coerceIn(0f, 1f)
                                bri = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                                val cInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, bri))
                                hexText = String.format("#%06X", 0xFFFFFF and cInt)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                bri = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                                val cInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, bri))
                                hexText = String.format("#%06X", 0xFFFFFF and cInt)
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
                        val cx = sat.coerceIn(0f, 1f) * size.width
                        val cy = (1f - bri.coerceIn(0f, 1f)) * size.height
                        drawCircle(Color.White, 8f, Offset(cx, cy), style = Stroke(3f))
                        drawCircle(Color(0xFF0F172A), 8f, Offset(cx, cy), style = Stroke(1.4f))
                    }
                }

                // Hue Rainbow Slider (Tap + Drag + Thumb)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(9.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                            )
                        )
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width) * 360f).coerceIn(0f, 360f)
                                if (sat < 0.05f || bri < 0.05f) {
                                    sat = 0.85f
                                    bri = 0.95f
                                }
                                val cInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, bri))
                                hexText = String.format("#%06X", 0xFFFFFF and cInt)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                                if (sat < 0.05f || bri < 0.05f) {
                                    sat = 0.85f
                                    bri = 0.95f
                                }
                                val cInt = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, bri))
                                hexText = String.format("#%06X", 0xFFFFFF and cInt)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val thumbX = (hue / 360f).coerceIn(0f, 1f) * size.width
                        drawCircle(Color.White, 8f, Offset(thumbX, size.height / 2f))
                        drawCircle(Color(0xFF1E293B), 8f, Offset(thumbX, size.height / 2f), style = Stroke(2f))
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(previewColor)
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                    )
                    OutlinedTextField(
                        value = hexText,
                        onValueChange = { txt ->
                            hexText = txt
                            if (txt.startsWith("#") && txt.length == 7) {
                                runCatching { android.graphics.Color.parseColor(txt) }.onSuccess { parsed ->
                                    val arr = FloatArray(3)
                                    android.graphics.Color.colorToHSV(parsed, arr)
                                    hue = arr[0]; sat = arr[1]; bri = arr[2]
                                }
                            }
                        },
                        label = { Text("HEX", fontSize = 9.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(PenBlue)
                        .clickable {
                            onColorChange(previewColor)
                            showAdvancedPicker = false
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Apply Colour",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PenModeCard(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val tint = if (selected) PenBlue else PenNavy
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFFE0EAFF) else Color.White)
            .border(1.dp, if (selected) PenBlue.copy(alpha = 0.45f) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        icon(tint)
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, color = tint, fontSize = 10.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun CircleStepBtn(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color.White)
            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = PenNavy, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PenCloseX(tint: Color) {
    Canvas(modifier = Modifier.size(13.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.13f
        drawLine(tint, Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), sw, StrokeCap.Round)
    }
}

@Composable
private fun StarPenIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        // Sleek diagonal pen
        drawLine(tint, Offset(w * 0.14f, h * 0.86f), Offset(w * 0.56f, h * 0.44f), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.12f, h * 0.88f), Offset(w * 0.25f, h * 0.72f), strokeWidth = 1.8f, cap = StrokeCap.Round)
        // Golden 5-point star beside the pen
        val cx = w * 0.70f
        val cy = h * 0.32f
        val outerR = w * 0.27f
        val innerR = w * 0.12f
        val starPath = Path()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val angle = (-90.0 + i * 36.0) * Math.PI / 180.0
            val px = cx + (r * kotlin.math.cos(angle)).toFloat()
            val py = cy + (r * kotlin.math.sin(angle)).toFloat()
            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
        }
        starPath.close()
        drawPath(starPath, Color(0xFFF59E0B))
        drawPath(starPath, Color(0xFFB45309), style = Stroke(width = 1.1f, join = StrokeJoin.Round))
    }
}

@Composable
private fun HighlightPenIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        drawLine(Color(0x88FACC15), Offset(w * 0.12f, h * 0.86f), Offset(w * 0.88f, h * 0.86f), strokeWidth = 4.2f, cap = StrokeCap.Round)
        val body = Path().apply {
            moveTo(w * 0.26f, h * 0.66f)
            lineTo(w * 0.66f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.30f)
            lineTo(w * 0.44f, h * 0.80f)
            close()
        }
        drawPath(body, tint, style = Stroke(width = 1.8f, join = StrokeJoin.Round))
    }
}
