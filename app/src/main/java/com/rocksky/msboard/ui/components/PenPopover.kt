package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.graphics.StrokeCap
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
import com.rocksky.msboard.ui.theme.MsColors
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
    autoTextLang: String,
    onModeChange: (PenInputMode) -> Unit,
    onColorChange: (Color) -> Unit,
    onWidthChange: (Float) -> Unit,
    onAutoTextLangChange: (String) -> Unit,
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
                .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x280F172A))
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF2F1F5FF))))
                .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(18.dp))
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

            // Three Pen Modes: Pen | Auto Text | Shape Pen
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
                    label = "Auto Text",
                    selected = penInputMode == PenInputMode.AUTO_TEXT,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeChange(PenInputMode.AUTO_TEXT) }
                ) { tint -> AutoTextLangIcon(tint) }

                PenModeCard(
                    label = "Shape Pen",
                    selected = penInputMode == PenInputMode.SHAPE_DETECTION,
                    modifier = Modifier.weight(1f),
                    onClick = { onModeChange(PenInputMode.SHAPE_DETECTION) }
                ) { tint -> Cube3DIcon(tint, sizeDp = 18.dp) }
            }

            // Language switcher when Auto Text is active
            if (penInputMode == PenInputMode.AUTO_TEXT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lang:", fontSize = 10.sp, color = MsColors.TextMuted, fontWeight = FontWeight.SemiBold)
                    listOf("English", "Hindi").forEach { lang ->
                        val sel = autoTextLang == lang
                        Text(
                            text = lang,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) PenBlue else PenNavy,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (sel) Color(0xFFE0EAFF) else Color(0xFFF1F5F9))
                                .clickable { onAutoTextLangChange(lang) }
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
                    val isSel = c == activeColor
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
                            .clickable { onColorChange(c) }
                    )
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

                // Saturation / Brightness 2D Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))))
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                bri = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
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
                }

                // Hue Rainbow Slider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                            )
                        )
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width) * 360f).coerceIn(0f, 360f)
                            }
                        }
                )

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
private fun AutoTextLangIcon(tint: Color) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier = Modifier.size(18.dp)) {
        val layout = measurer.measure("文A", style = TextStyle(color = tint, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        drawText(layout, topLeft = Offset((size.width - layout.size.width) / 2f, (size.height - layout.size.height) / 2f))
    }
}
