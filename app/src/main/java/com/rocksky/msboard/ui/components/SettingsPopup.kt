package com.rocksky.msboard.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.LaunchedEffect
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
    aiApiKey: String,
    aiModelId: String,
    statusNote: String?,
    onTogglePalmEraser: (Boolean) -> Unit,
    onToggleLaserPointer: (Boolean) -> Unit,
    onToggleTouchLock: (Boolean) -> Unit,
    onToggleHandwriting: (Boolean) -> Unit,
    onTogglePressure: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onSaveAiConfig: (String, String, String) -> Unit,
    onOpenCustomizeUi: () -> Unit = {},
    onSetWallpaper: () -> Unit = {},
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var apiKeyDraft by remember(aiApiKey) { mutableStateOf(aiApiKey) }
    var modelDraft by remember(aiModelId) { mutableStateOf(aiModelId) }
    var fetchedModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetchingModels by remember { mutableStateOf(false) }
    var fetchInfo by remember { mutableStateOf<String?>(null) }
    var lastAutoFetchedKey by remember { mutableStateOf("") }
    val settingsScope = rememberCoroutineScope()

    val trimmedKey = apiKeyDraft.trim()
    val detectedProvider = when {
        trimmedKey.startsWith("AIza") -> "Gemini"
        trimmedKey.startsWith("nvapi-") -> "NVIDIA"
        modelDraft.trim().startsWith("gemini", ignoreCase = true) && !modelDraft.contains("/") -> "Gemini"
        else -> "NVIDIA"
    }

    suspend fun fetchLiveModels(rawKey: String) {
        val k = rawKey.trim()
        if (k.isBlank()) {
            fetchInfo = "Enter your Gemini or NVIDIA API Key first."
            return
        }
        val prov = when {
            k.startsWith("AIza") -> "Gemini"
            k.startsWith("nvapi-") -> "NVIDIA"
            else -> detectedProvider
        }
        isFetchingModels = true
        fetchInfo = "Auto-detecting $prov models (Text & Vision)..."
        val result = withContext(Dispatchers.IO) {
            runCatching {
                if (prov == "Gemini") {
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
                    val skip = listOf("embedding", "aqa", "imagen", "veo", "tts", "audio", "robotics", "computer-use", "learnlm")
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val methods = obj.optJSONArray("supportedGenerationMethods")?.toString() ?: ""
                        val name = obj.optString("name", "").removePrefix("models/")
                        val lower = name.lowercase()
                        if (name.isNotBlank() && methods.contains("generateContent") && skip.none { lower.contains(it) }) {
                            list.add(name)
                        }
                    }
                    list.sortedWith(
                        compareByDescending<String> { it.contains("2.5-flash") && !it.contains("lite") }
                            .thenByDescending { it.contains("3-flash") }
                            .thenByDescending { it.contains("2.5-pro") }
                            .thenByDescending { it.contains("2.0-flash") }
                            .thenByDescending { it }
                    )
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
                    val skip = listOf(
                        "embed", "rerank", "reward", "guard", "shield", "parse", "ocr",
                        "speech", "asr", "tts", "whisper", "stable-diffusion", "flux", "sdxl",
                        "cosmos", "bge-", "e5-", "deplot", "paligemma", "kosmos"
                    )
                    val list = mutableListOf<String>()
                    for (i in 0 until arr.length()) {
                        val id = arr.getJSONObject(i).optString("id", "")
                        val lower = id.lowercase()
                        if (id.isNotBlank() && skip.none { lower.contains(it) }) {
                            list.add(id)
                        }
                    }
                    list.sortedWith(
                        compareByDescending<String> { it.contains("vl", true) || it.contains("vision", true) }
                            .thenByDescending { it.contains("nemotron", true) }
                            .thenByDescending { it.contains("llama-3.3", true) || it.contains("llama-3.2", true) || it.contains("qwen2.5", true) }
                            .thenBy { it }
                    )
                }
            }
        }
        isFetchingModels = false
        result.onSuccess { models ->
            if (models.isNotEmpty()) {
                fetchedModels = models.take(35)
                val cur = modelDraft.trim()
                val matchesProvider = if (prov == "Gemini") !cur.contains("/") && cur.startsWith("gemini", true) else cur.contains("/")
                if (cur.isBlank() || !matchesProvider || cur !in models) {
                    modelDraft = models.first()
                }
                fetchInfo = "Detected $prov • ${models.size} MSBoard models ready"
            } else {
                fetchInfo = "No compatible models returned; enter Model ID manually."
            }
        }.onFailure { err ->
            fetchInfo = "Auto-fetch failed (${err.message}); using recommended defaults."
        }
    }

    LaunchedEffect(trimmedKey) {
        val looksValidGemini = trimmedKey.startsWith("AIza") && trimmedKey.length >= 25
        val looksValidNvidia = trimmedKey.startsWith("nvapi-") && trimmedKey.length >= 25
        if ((looksValidGemini || looksValidNvidia) && trimmedKey != lastAutoFetchedKey) {
            lastAutoFetchedKey = trimmedKey
            fetchLiveModels(trimmedKey)
        }
    }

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
        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenCustomizeUi)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(BlueAccent, sizeDp = 19.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Customize UI", color = NavyText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Tools bar, button & icon scale.", color = Color(0xFF64748B), fontSize = 10.5.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Customize", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.6.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSetWallpaper)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingsIcon(BlueAccent, sizeDp = 19.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Set Wallpaper", color = NavyText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Apply MsBoard glass wallpaper to device.", color = Color(0xFF64748B), fontSize = 10.5.sp)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text("Set Wallpaper", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 0.8.dp)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("MSBoard AI API", color = NavyText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (trimmedKey.isNotBlank()) SwitchBlue.copy(alpha = 0.12f) else Color(0xFFF1F5F9))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (trimmedKey.isBlank()) "Auto-Detect" else "Auto: $detectedProvider",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (trimmedKey.isNotBlank()) SwitchBlue else MsColors.TextMuted
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = apiKeyDraft,
            onValueChange = { v -> apiKeyDraft = v },
            label = { Text("Paste Gemini (AIza...) or NVIDIA (nvapi-...) Key", fontSize = 10.sp) },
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
                value = modelDraft,
                onValueChange = { v -> modelDraft = v },
                label = { Text("Model ID", fontSize = 10.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    settingsScope.launch { fetchLiveModels(apiKeyDraft) }
                },
                enabled = !isFetchingModels,
                colors = ButtonDefaults.buttonColors(containerColor = BlueAccent),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isFetchingModels) "..." else "Fetch", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        val displayModels = if (fetchedModels.isNotEmpty()) {
            fetchedModels.map { mdl ->
                val short = mdl.substringAfterLast("/")
                val isVis = detectedProvider == "Gemini" || mdl.contains("vl", true) || mdl.contains("vision", true)
                val tag = if (isVis) " • Vision+Text" else " • Text"
                (short + tag) to mdl
            }
        } else if (detectedProvider == "Gemini") {
            listOf(
                "gemini-2.5-flash • Vision+Text" to "gemini-2.5-flash",
                "gemini-2.5-pro • Vision+Text" to "gemini-2.5-pro",
                "gemini-2.5-flash-lite • Vision+Text" to "gemini-2.5-flash-lite",
                "gemini-2.0-flash • Vision+Text" to "gemini-2.0-flash",
                "gemini-3-flash-preview • Vision+Text" to "gemini-3-flash-preview"
            )
        } else {
            listOf(
                "Nemotron 3.5 VL 120B • Vision+Text" to "nvidia/nemotron-3.5-super-vl-120b-a12b",
                "Llama 3.2 90B Vision • Vision+Text" to "meta/llama-3.2-90b-vision-instruct",
                "Llama 3.2 11B Vision • Vision+Text" to "meta/llama-3.2-11b-vision-instruct",
                "Qwen 2.5 VL 72B • Vision+Text" to "qwen/qwen2.5-vl-72b-instruct",
                "Llama 3.3 70B • Text" to "meta/llama-3.3-70b-instruct",
                "Qwen 2.5 72B • Text" to "qwen/qwen2.5-72b-instruct"
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            displayModels.forEach { (lbl, mdl) ->
                val sel = modelDraft.trim().equals(mdl, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) SwitchBlue.copy(alpha = 0.16f) else Color(0xFFF1F5F9))
                        .border(1.dp, if (sel) SwitchBlue else Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                        .clickable { modelDraft = mdl }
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
                val cleanK = apiKeyDraft.trim()
                val prov = when {
                    cleanK.startsWith("AIza") -> "Gemini"
                    cleanK.startsWith("nvapi-") -> "NVIDIA"
                    else -> detectedProvider
                }
                val defaultM = if (prov == "Gemini") "gemini-2.5-flash" else "nvidia/nemotron-3.5-super-vl-120b-a12b"
                val cleanM = modelDraft.trim().removePrefix("models/").trim().ifBlank { defaultM }
                onSaveAiConfig(prov, cleanK, cleanM)
            },
            colors = ButtonDefaults.buttonColors(containerColor = SwitchBlue),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save AI Config ($detectedProvider)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
