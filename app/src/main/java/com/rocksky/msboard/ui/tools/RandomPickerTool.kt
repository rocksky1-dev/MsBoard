package com.rocksky.msboard.ui.tools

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.data.BoardRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray

private const val PREF_PICKER_KEY = "msboard_random_picker_entries_v1"

@Composable
fun RandomPickerToolWindow(onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    fun loadEntries(): List<String> {
        val raw = BoardRepository.loadConfig(context, PREF_PICKER_KEY)
        if (raw.isBlank()) {
            return listOf("Aarav", "Ananya", "Rohan", "Priya", "Kabir", "Sneha")
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: listOf("Aarav", "Ananya", "Rohan", "Priya")
    }

    val entries = remember { mutableStateListOf<String>().apply { addAll(loadEntries()) } }
    val usedEntries = remember { mutableStateListOf<String>() }
    var newEntry by remember { mutableStateOf("") }
    var editingIdx by remember { mutableStateOf<Int?>(null) }
    var pickCount by remember { mutableStateOf(1) }
    var noRepeat by remember { mutableStateOf(true) }
    var isAnimating by remember { mutableStateOf(false) }
    var selectedDisplay by remember { mutableStateOf<List<String>>(emptyList()) }

    fun persist() {
        val arr = JSONArray()
        entries.forEach { arr.put(it) }
        BoardRepository.saveConfig(context, PREF_PICKER_KEY, arr.toString())
    }

    fun pickNow() {
        if (isAnimating || entries.isEmpty()) return
        val pool = if (noRepeat) {
            val avail = entries.filterNot { it in usedEntries }
            if (avail.isEmpty()) {
                usedEntries.clear()
                entries.toList()
            } else avail
        } else {
            entries.toList()
        }
        val actualCount = pickCount.coerceAtMost(pool.size)
        isAnimating = true
        scope.launch {
            repeat(12) {
                selectedDisplay = entries.shuffled().take(actualCount)
                SoundEffects.playPickTick()
                delay(70L)
            }
            val winners = pool.shuffled().take(actualCount)
            selectedDisplay = winners
            if (noRepeat) {
                winners.forEach { if (it !in usedEntries) usedEntries.add(it) }
            }
            SoundEffects.playPickWin()
            isAnimating = false
        }
    }

    DraggableToolWindow(
        title = "Random Picker",
        width = 330.dp,
        initialX = 180f,
        initialY = 44f,
        headerIcon = { RandomCubeBlueIcon(20.dp) },
        onClose = onClose
    ) {
        // Highlighted Winner Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0F172A))
                .border(1.2.dp, Color(0xFF3B82F6), RoundedCornerShape(14.dp))
                .padding(vertical = 12.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (selectedDisplay.isEmpty()) "Ready to Pick (${entries.size})"
                else selectedDisplay.joinToString("  •  "),
                color = if (isAnimating) Color(0xFF38BDF8) else Color(0xFF4ADE80),
                fontSize = if (selectedDisplay.size > 1) 16.sp else 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(8.dp))

        // Add / Edit Entry Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newEntry,
                onValueChange = { newEntry = it },
                label = { Text(if (editingIdx != null) "Edit Entry" else "Add Name / Item", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2563EB))
                    .clickable {
                        val trimmed = newEntry.trim()
                        if (trimmed.isNotEmpty()) {
                            SoundEffects.playClick()
                            val idx = editingIdx
                            if (idx != null && idx in entries.indices) {
                                entries[idx] = trimmed
                                editingIdx = null
                            } else {
                                entries.add(trimmed)
                            }
                            newEntry = ""
                            persist()
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(if (editingIdx != null) "Save" else "Add", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(8.dp))

        // Options Row: Count & No Repeat
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Pick:", color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            listOf(1, 2, 3).forEach { cnt ->
                val sel = pickCount == cnt
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) Color(0xFF2563EB) else Color.White)
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                        .clickable { SoundEffects.playClick(); pickCount = cnt }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text("$cnt", color = if (sel) Color.White else Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (noRepeat) Color(0xFFDBEAFE) else Color.White)
                    .border(1.dp, if (noRepeat) Color(0xFF3B82F6) else Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                    .clickable { SoundEffects.playClick(); noRepeat = !noRepeat }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    if (noRepeat) "No Repeat: ON" else "No Repeat: OFF",
                    color = if (noRepeat) Color(0xFF1D4ED8) else Color(0xFF64748B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Entry List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xCCF8FAFC))
                .border(1.dp, Color(0xFFDBEAFE), RoundedCornerShape(10.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            itemsIndexed(entries) { idx, name ->
                val isUsed = noRepeat && name in usedEntries
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isUsed) Color(0xFFE2E8F0) else Color.White)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${idx + 1}. $name",
                        color = if (isUsed) Color(0xFF94A3B8) else Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f).clickable {
                            editingIdx = idx
                            newEntry = name
                        }
                    )
                    Text(
                        text = "×",
                        color = Color(0xFFEF4444),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable {
                                SoundEffects.playClick()
                                entries.removeAt(idx)
                                usedEntries.remove(name)
                                persist()
                            }
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Action Buttons: Pick, Shuffle, Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                    .clickable { pickNow() },
                contentAlignment = Alignment.Center
            ) {
                Text(if (isAnimating) "Picking..." else "Pick Random", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFFE0EAFF))
                    .clickable {
                        SoundEffects.playClick()
                        entries.shuffle()
                        persist()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Shuffle", color = Color(0xFF1D4ED8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Color(0xFFFEE2E2))
                    .clickable {
                        SoundEffects.playClick()
                        usedEntries.clear()
                        selectedDisplay = emptyList()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Reset", color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
