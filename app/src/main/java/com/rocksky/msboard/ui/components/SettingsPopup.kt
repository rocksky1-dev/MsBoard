package com.rocksky.msboard.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.rocksky.msboard.ui.icons.PenToolIcon
import com.rocksky.msboard.ui.icons.SelectCursorIcon
import com.rocksky.msboard.ui.icons.SettingsIcon
import com.rocksky.msboard.ui.theme.MsColors

private val NavyText = Color(0xFF0F172A)
private val BlueAccent = Color(0xFF1D4ED8)
private val SwitchBlue = Color(0xFF1D63ED)
private val SwitchOff = Color(0xFFCBD5E1)

@Composable
fun SettingsPopup(
    palmEraser: Boolean,
    laserPointer: Boolean,
    touchLock: Boolean,
    handwritingRecognition: Boolean,
    pressureSensitivity: Boolean,
    autoSave: Boolean,
    apiKey: String,
    modelId: String,
    statusNote: String?,
    onTogglePalmEraser: (Boolean) -> Unit,
    onToggleLaserPointer: (Boolean) -> Unit,
    onToggleTouchLock: (Boolean) -> Unit,
    onToggleHandwriting: (Boolean) -> Unit,
    onTogglePressure: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onSaveApiConfig: (String, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var keyDraft by remember(apiKey) { mutableStateOf(apiKey) }
    var modelDraft by remember(modelId) { mutableStateOf(modelId) }

    Column(
        modifier = modifier
            .width(308.dp)
            .heightIn(max = 460.dp)
            .verticalScroll(rememberScrollState())
            .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x280F172A))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF2F1F5FF))))
            .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Header: Gear Icon + Settings + Close (X)
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(BlueAccent, sizeDp = 20.dp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Settings",
                color = NavyText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onClose)
                    .padding(4.dp)
            ) {
                SettingsCloseX(NavyText)
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.8.dp)

        SettingToggleRow(
            title = "Palm Eraser",
            subtitle = "Erase with your palm.",
            checked = palmEraser,
            onCheckedChange = onTogglePalmEraser,
            icon = { PalmHandIcon(BlueAccent) }
        )
        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)

        SettingToggleRow(
            title = "Laser Pointer",
            subtitle = "Show laser pointer.",
            checked = laserPointer,
            onCheckedChange = onToggleLaserPointer,
            icon = { SelectCursorIcon(BlueAccent, sizeDp = 19.dp) }
        )
        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)

        SettingToggleRow(
            title = "Touch Lock",
            subtitle = "Lock or unlock touch.",
            checked = touchLock,
            onCheckedChange = onToggleTouchLock,
            icon = { LockPadIcon(BlueAccent) }
        )
        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)

        SettingToggleRow(
            title = "Handwriting Recognition",
            subtitle = "Convert handwriting to text.",
            checked = handwritingRecognition,
            onCheckedChange = onToggleHandwriting,
            icon = { HandwritingScanIcon(BlueAccent) }
        )
        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)

        SettingToggleRow(
            title = "Pressure Sensitivity",
            subtitle = "Adjust pen pressure.",
            checked = pressureSensitivity,
            onCheckedChange = onTogglePressure,
            icon = { PenToolIcon(BlueAccent, sizeDp = 19.dp) }
        )
        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)

        SettingToggleRow(
            title = "Auto Save",
            subtitle = "Save your work automatically.",
            checked = autoSave,
            onCheckedChange = onToggleAutoSave,
            icon = { CloudSaveUpIcon(BlueAccent) }
        )

        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.8.dp)
        Spacer(modifier = Modifier.height(8.dp))
        Text("AI API Configuration", color = NavyText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = keyDraft,
            onValueChange = { keyDraft = it },
            label = { Text("API Key (NVIDIA NIM / Gemini)", fontSize = 10.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = modelDraft,
            onValueChange = { modelDraft = it },
            label = { Text("Model ID", fontSize = 10.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = { onSaveApiConfig(keyDraft.trim(), modelDraft.trim()) },
            colors = ButtonDefaults.buttonColors(containerColor = SwitchBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save API Settings", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        if (!statusNote.isNullOrBlank()) {
            Text(
                text = statusNote,
                fontSize = 10.sp,
                color = BlueAccent,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = NavyText, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = MsColors.TextMuted, fontSize = 10.sp)
        }
        Spacer(modifier = Modifier.width(8.dp))
        CompactBlueSwitch(checked = checked, onToggle = { onCheckedChange(!checked) })
    }
}

@Composable
private fun CompactBlueSwitch(checked: Boolean, onToggle: () -> Unit) {
    val bgColor by animateColorAsState(if (checked) SwitchBlue else SwitchOff, label = "sw_bg")
    val thumbOffset by animateDpAsState(if (checked) 16.dp else 2.dp, label = "sw_thumb")

    Box(
        modifier = Modifier
            .size(width = 38.dp, height = 22.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(18.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun SettingsCloseX(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.13f
        drawLine(tint, Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), sw, StrokeCap.Round)
    }
}

@Composable
private fun PalmHandIcon(tint: Color) {
    Canvas(modifier = Modifier.size(19.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.10f
        drawRoundRect(tint, Offset(w * 0.24f, h * 0.42f), Size(w * 0.52f, h * 0.44f), CornerRadius(w * 0.16f), style = Stroke(sw))
        for (x in listOf(0.28f, 0.43f, 0.57f, 0.72f)) {
            drawLine(tint, Offset(w * x, h * 0.42f), Offset(w * x, h * 0.16f), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun LockPadIcon(tint: Color) {
    Canvas(modifier = Modifier.size(19.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.10f
        drawRoundRect(tint, Offset(w * 0.20f, h * 0.44f), Size(w * 0.60f, h * 0.42f), CornerRadius(w * 0.10f), style = Stroke(sw))
        drawArc(tint, 180f, 180f, false, Offset(w * 0.30f, h * 0.14f), Size(w * 0.40f, h * 0.40f), style = Stroke(sw))
        drawCircle(tint, w * 0.06f, Offset(w * 0.50f, h * 0.65f))
    }
}

@Composable
private fun HandwritingScanIcon(tint: Color) {
    Canvas(modifier = Modifier.size(19.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.10f
        // Corner brackets
        drawLine(tint, Offset(w * 0.16f, h * 0.34f), Offset(w * 0.16f, h * 0.16f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.16f), Offset(w * 0.34f, h * 0.16f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.16f), Offset(w * 0.84f, h * 0.16f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.84f, h * 0.16f), Offset(w * 0.84f, h * 0.34f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.66f), Offset(w * 0.16f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.16f, h * 0.84f), Offset(w * 0.34f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.84f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.84f, h * 0.84f), Offset(w * 0.84f, h * 0.66f), sw, StrokeCap.Round)
        // Plus in center
        drawLine(tint, Offset(w * 0.50f, h * 0.34f), Offset(w * 0.50f, h * 0.66f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.34f, h * 0.50f), Offset(w * 0.66f, h * 0.50f), sw, StrokeCap.Round)
    }
}

@Composable
private fun CloudSaveUpIcon(tint: Color) {
    Canvas(modifier = Modifier.size(19.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.10f
        val p = Path().apply {
            moveTo(w * 0.25f, h * 0.72f)
            lineTo(w * 0.75f, h * 0.72f)
            cubicTo(w * 0.90f, h * 0.72f, w * 0.90f, h * 0.44f, w * 0.72f, h * 0.44f)
            cubicTo(w * 0.68f, h * 0.20f, w * 0.32f, h * 0.20f, w * 0.28f, h * 0.44f)
            cubicTo(w * 0.10f, h * 0.44f, w * 0.10f, h * 0.72f, w * 0.25f, h * 0.72f)
        }
        drawPath(p, tint, style = Stroke(sw, join = StrokeJoin.Round))
        drawLine(tint, Offset(w * 0.50f, h * 0.82f), Offset(w * 0.50f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.38f, h * 0.62f), Offset(w * 0.50f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.62f, h * 0.62f), Offset(w * 0.50f, h * 0.50f), sw, StrokeCap.Round)
    }
}
