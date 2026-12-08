package com.rocksky.msboard.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.ui.theme.MsColors
import kotlin.math.roundToInt

private val PresetColors = listOf(
    Color(0xFF0F172A),
    Color(0xFFEF4444),
    Color(0xFF2563EB),
    Color(0xFF16A34A),
    Color(0xFFEAB308),
    Color(0xFFF97316),
    Color(0xFF9333EA),
    Color(0xFFFFFFFF)
)

@Composable
fun PenPopover(
    penStyle: PenStyle,
    activeColor: Color,
    recentColors: List<Color>,
    strokeWidth: Float,
    opacity: Float,
    onPenStyleChange: (PenStyle) -> Unit,
    onColorChange: (Color) -> Unit,
    onWidthChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit
) {
    var showRgbPicker by remember { mutableStateOf(false) }
    val argb = activeColor.toArgb()
    var red by remember(argb) { mutableFloatStateOf(((argb shr 16) and 0xFF).toFloat()) }
    var green by remember(argb) { mutableFloatStateOf(((argb shr 8) and 0xFF).toFloat()) }
    var blue by remember(argb) { mutableFloatStateOf((argb and 0xFF).toFloat()) }
    var hexInput by remember(argb) { mutableStateOf(String.format("#%06X", 0xFFFFFF and argb)) }

    Column(
        modifier = Modifier.width(380.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Pen Types row
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PenStyle.entries.forEach { style ->
                val selected = style == penStyle
                Text(
                    text = style.label,
                    color = if (selected) MsColors.SelectBlue else MsColors.InkDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) MsColors.SelectBlueBg else Color(0xFFF1F5F9))
                        .clickable { onPenStyleChange(style) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // 8 Preset colors + RGB toggle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PresetColors.forEach { c ->
                ColorDot(c, c == activeColor) { onColorChange(c) }
            }
            Text(
                text = if (showRgbPicker) "Hide RGB" else "RGB+",
                color = MsColors.SelectBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MsColors.SelectBlueBg)
                    .clickable { showRgbPicker = !showRgbPicker }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }

        if (recentColors.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Recent:", fontSize = 11.sp, color = MsColors.TextMuted)
                recentColors.take(6).forEach { c ->
                    ColorDot(c, c == activeColor, sizeDp = 20) { onColorChange(c) }
                }
            }
        }

        // Custom RGB + HEX Picker
        if (showRgbPicker) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, MsColors.DockBorder, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(activeColor)
                            .border(1.dp, MsColors.DockBorder, RoundedCornerShape(8.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { txt ->
                            hexInput = txt
                            if (txt.startsWith("#") && txt.length == 7) {
                                runCatching { Color(android.graphics.Color.parseColor(txt)) }
                                    .onSuccess { onColorChange(it) }
                            }
                        },
                        label = { Text("HEX", fontSize = 10.sp) },
                        singleLine = true,
                        modifier = Modifier.width(130.dp)
                    )
                }
                RgbSlider("R", red, Color(0xFFEF4444)) {
                    red = it
                    onColorChange(Color(red.roundToInt(), green.roundToInt(), blue.roundToInt()))
                }
                RgbSlider("G", green, Color(0xFF16A34A)) {
                    green = it
                    onColorChange(Color(red.roundToInt(), green.roundToInt(), blue.roundToInt()))
                }
                RgbSlider("B", blue, Color(0xFF2563EB)) {
                    blue = it
                    onColorChange(Color(red.roundToInt(), green.roundToInt(), blue.roundToInt()))
                }
            }
        }

        // Live Stroke Preview
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFFF8FAFC))
        ) {
            drawLine(
                color = activeColor.copy(alpha = if (penStyle == PenStyle.HIGHLIGHTER) 0.35f else opacity),
                start = Offset(20f, size.height / 2f),
                end = Offset(size.width - 20f, size.height / 2f),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }

        // Size & Opacity
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Size: ${strokeWidth.roundToInt()} px", fontSize = 11.sp, color = MsColors.TextMuted)
                Slider(
                    value = strokeWidth,
                    onValueChange = onWidthChange,
                    valueRange = 2f..32f,
                    colors = SliderDefaults.colors(thumbColor = MsColors.SelectBlue, activeTrackColor = MsColors.SelectBlue)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Opacity: ${(opacity * 100).roundToInt()}%", fontSize = 11.sp, color = MsColors.TextMuted)
                Slider(
                    value = opacity,
                    onValueChange = onOpacityChange,
                    valueRange = 0.2f..1f,
                    colors = SliderDefaults.colors(thumbColor = MsColors.SelectBlue, activeTrackColor = MsColors.SelectBlue)
                )
            }
        }
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, sizeDp: Int = 26, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MsColors.SelectBlue else MsColors.DockBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

@Composable
private fun RgbSlider(label: String, value: Float, tint: Color, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$label ${value.roundToInt()}", fontSize = 11.sp, color = MsColors.InkDark, modifier = Modifier.width(42.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint),
            modifier = Modifier.height(28.dp)
        )
    }
}
