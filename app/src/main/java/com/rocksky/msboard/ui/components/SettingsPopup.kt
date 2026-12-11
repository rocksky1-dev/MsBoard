package com.rocksky.msboard.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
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
import com.rocksky.msboard.ui.theme.liquidGlass3D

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
    activeProvider: String,
    geminiApiKey: String,
    geminiModelId: String,
    nvidiaApiKey: String,
    nvidiaModelId: String,
    statusNote: String?,
    onTogglePalmEraser: (Boolean) -> Unit,
    onToggleLaserPointer: (Boolean) -> Unit,
    onToggleTouchLock: (Boolean) -> Unit,
    onToggleHandwriting: (Boolean) -> Unit,
    onTogglePressure: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onSaveProviderConfigs: (String, String, String, String, String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeProvState by remember(activeProvider) { mutableStateOf(activeProvider) }
    var selectedTab by remember(activeProvider) { mutableStateOf(activeProvider) }
    var geminiKeyDraft by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
    var geminiModelDraft by remember(geminiModelId) { mutableStateOf(geminiModelId.ifBlank { "gemini-2.5-flash" }) }
    var nvidiaKeyDraft by remember(nvidiaApiKey) { mutableStateOf(nvidiaApiKey) }
    var nvidiaModelDraft by remember(nvidiaModelId) { mutableStateOf(nvidiaModelId.ifBlank { "nvidia/nemotron-3.5-super-vl-120b-a12b" }) }
    var fetchedGeminiModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var fetchedNvidiaModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetchingModels by remember { mutableStateOf(false) }
    var fetchInfo by remember { mutableStateOf<String?>(null) }
    val settingsScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .width(308.dp)
            .heightIn(max = 460.dp)
            .verticalScroll(rememberScrollState())
            .liquidGlass3D(cornerRadius = 20.dp, elevation = 20.dp)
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
        Text("AI Providers (Dual Config + ON/OFF)", color = NavyText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))

        // Dual Provider Cards: Tap to edit, Switch to turn ON/OFF
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                Triple("Gemini", "Google Gemini", geminiKeyDraft.isNotBlank()),
                Triple("NVIDIA", "NVIDIA NIM", nvidiaKeyDraft.isNotBlank())
            ).forEach { (prov, titleLbl, hasKey) ->
                val isTab = selectedTab == prov
                val isOn = activeProvState == prov
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isTab) SwitchBlue.copy(alpha = 0.12f) else Color(0xFFF1F5F9))
                        .border(1.2.dp, if (isTab) SwitchBlue else Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                        .clickable {
                            selectedTab = prov
                            fetchInfo = null
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleLbl,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTab) SwitchBlue else NavyText
                        )
                        Text(
                            text = if (isOn) "ACTIVE (ON) • ${if (hasKey) "Key Set" else "No Key"}"
                            else "OFF • ${if (hasKey) "Saved & Ready" else "Not Configured"}",
                            fontSize = 9.sp,
                            color = if (isOn) Color(0xFF16A34A) else MsColors.TextMuted,
                            fontWeight = if (isOn) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    Text(
                        text = if (isOn) "ON" else "OFF",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isOn) Color(0xFF16A34A) else Color(0xFF64748B),
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    CompactBlueSwitch(
                        checked = isOn,
                        onToggle = {
                            val nextActive = if (isOn) {
                                if (prov == "Gemini") "NVIDIA" else "Gemini"
                            } else {
                                prov
                            }
                            activeProvState = nextActive
                            selectedTab = nextActive
                            onSaveProviderConfigs(
                                nextActive,
                                geminiKeyDraft.trim(),
                                geminiModelDraft.trim().removePrefix("models/").trim(),
                                nvidiaKeyDraft.trim(),
                                nvidiaModelDraft.trim()
                            )
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        val curKey = if (selectedTab == "Gemini") geminiKeyDraft else nvidiaKeyDraft
        val curModel = if (selectedTab == "Gemini") geminiModelDraft else nvidiaModelDraft
        val curFetched = if (selectedTab == "Gemini") fetchedGeminiModels else fetchedNvidiaModels

        OutlinedTextField(
            value = curKey,
            onValueChange = { v ->
                if (selectedTab == "Gemini") geminiKeyDraft = v else nvidiaKeyDraft = v
            },
            label = { Text("$selectedTab API Key", fontSize = 10.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = curModel,
                onValueChange = { v ->
                    if (selectedTab == "Gemini") geminiModelDraft = v else nvidiaModelDraft = v
                },
                label = { Text("$selectedTab Model ID", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val k = curKey.trim()
                    if (k.isBlank()) {
                        fetchInfo = "Enter $selectedTab API Key first."
                        return@Button
                    }
                    val tabSnapshot = selectedTab
                    isFetchingModels = true
                    fetchInfo = "Fetching $tabSnapshot models..."
                    settingsScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            runCatching {
                                if (tabSnapshot == "Gemini") {
                                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models?key=$k")
                                    val conn = (url.openConnection() as HttpURLConnection).apply {
                                        requestMethod = "GET"
                                        connectTimeout = 8000
                                        readTimeout = 10000
                                    }
                                    val code = conn.responseCode
                                    val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                                    conn.disconnect()
                                    if (code !in 200..299) error("HTTP $code")
                                    val arr = JSONObject(body).optJSONArray("models") ?: return@runCatching emptyList<String>()
                                    val list = mutableListOf<String>()
                                    for (i in 0 until arr.length()) {
                                        val obj = arr.getJSONObject(i)
                                        val methods = obj.optJSONArray("supportedGenerationMethods")?.toString() ?: ""
                                        val name = obj.optString("name", "").removePrefix("models/")
                                        if (name.isNotBlank() && methods.contains("generateContent") && !name.contains("embedding", ignoreCase = true)) {
                                            list.add(name)
                                        }
                                    }
                                    list.sortedByDescending { it }
                                } else {
                                    val url = URL("https://integrate.api.nvidia.com/v1/models")
                                    val conn = (url.openConnection() as HttpURLConnection).apply {
                                        requestMethod = "GET"
                                        connectTimeout = 8000
                                        readTimeout = 10000
                                        setRequestProperty("Authorization", "Bearer $k")
                                    }
                                    val code = conn.responseCode
                                    val body = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                                    conn.disconnect()
                                    if (code !in 200..299) error("HTTP $code")
                                    val arr = JSONObject(body).optJSONArray("data") ?: return@runCatching emptyList<String>()
                                    val list = mutableListOf<String>()
                                    for (i in 0 until arr.length()) {
                                        val id = arr.getJSONObject(i).optString("id", "")
                                        if (id.isNotBlank()) list.add(id)
                                    }
                                    list.sortedByDescending { it.contains("nemotron") || it.contains("vl") || it.contains("vision") }
                                }
                            }
                        }
                        isFetchingModels = false
                        result.onSuccess { models ->
                            if (models.isNotEmpty()) {
                                if (tabSnapshot == "Gemini") {
                                    fetchedGeminiModels = models.take(30)
                                    if (geminiModelDraft.isBlank() || geminiModelDraft.contains("/")) geminiModelDraft = models.first()
                                } else {
                                    fetchedNvidiaModels = models.take(30)
                                    if (nvidiaModelDraft.isBlank() || nvidiaModelDraft.startsWith("gemini", ignoreCase = true)) nvidiaModelDraft = models.first()
                                }
                                fetchInfo = "Detected ${models.size} live $tabSnapshot models!"
                            } else {
                                fetchInfo = "No models returned; enter Model ID manually."
                            }
                        }.onFailure { err ->
                            fetchInfo = "Fetch failed (${err.message}); using defaults or enter ID manually."
                        }
                    }
                },
                enabled = !isFetchingModels,
                colors = ButtonDefaults.buttonColors(containerColor = BlueAccent),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isFetchingModels) "..." else "Fetch", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        val displayModels = if (curFetched.isNotEmpty()) {
            curFetched.map { it.substringAfterLast("/") to it }
        } else if (selectedTab == "Gemini") {
            listOf(
                "gemini-3-flash-preview" to "gemini-3-flash-preview",
                "gemini-2.5-pro" to "gemini-2.5-pro",
                "gemini-2.5-flash" to "gemini-2.5-flash",
                "gemini-2.5-flash-lite" to "gemini-2.5-flash-lite",
                "gemini-2.0-flash" to "gemini-2.0-flash"
            )
        } else {
            listOf(
                "Nemotron 3.5 Super VL 120B" to "nvidia/nemotron-3.5-super-vl-120b-a12b",
                "Llama 3.2 90B Vision" to "meta/llama-3.2-90b-vision-instruct",
                "Llama 3.2 11B Vision" to "meta/llama-3.2-11b-vision-instruct",
                "Qwen 2.5 VL 72B" to "qwen/qwen2.5-vl-72b-instruct",
                "Nemotron Ultra 253B" to "nvidia/llama-3.1-nemotron-ultra-253b-v1"
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            displayModels.forEach { (lbl, mdl) ->
                val sel = curModel.equals(mdl, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) SwitchBlue.copy(alpha = 0.16f) else Color(0xFFF1F5F9))
                        .border(1.dp, if (sel) SwitchBlue else Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                        .clickable {
                            if (selectedTab == "Gemini") geminiModelDraft = mdl else nvidiaModelDraft = mdl
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(lbl, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = if (sel) SwitchBlue else NavyText, maxLines = 1)
                }
            }
        }
        if (!fetchInfo.isNullOrBlank()) {
            Text(
                text = fetchInfo!!,
                fontSize = 9.5.sp,
                color = BlueAccent,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Button(
            onClick = {
                onSaveProviderConfigs(
                    activeProvState,
                    geminiKeyDraft.trim(),
                    geminiModelDraft.trim().removePrefix("models/").trim(),
                    nvidiaKeyDraft.trim(),
                    nvidiaModelDraft.trim()
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = SwitchBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Both & Use $activeProvState (ON)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
