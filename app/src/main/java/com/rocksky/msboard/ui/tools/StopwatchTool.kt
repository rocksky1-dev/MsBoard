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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import kotlinx.coroutines.delay

data class StopwatchControlState(
    val commandId: Long = 0L,
    val action: String = "start", // start, pause, reset, lap
    val autoStopAfterSec: Int? = null
)

@Composable
fun StopwatchToolWindow(
    controlState: StopwatchControlState? = null,
    onClose: () -> Unit
) {
    var isRunning by remember { mutableStateOf(false) }
    var accumulatedMs by remember { mutableStateOf(0L) }
    var startEpochMs by remember { mutableStateOf(0L) }
    var displayMs by remember { mutableStateOf(0L) }
    var targetAutoStopMs by remember { mutableStateOf<Long?>(null) }
    val laps = remember { mutableStateListOf<Pair<Long, Long>>() } // (lapDelta, total)

    // Respond to AI / Agentic stopwatch commands
    LaunchedEffect(controlState?.commandId) {
        val cmd = controlState ?: return@LaunchedEffect
        if (cmd.commandId == 0L) return@LaunchedEffect
        when (cmd.action.lowercase()) {
            "start", "restart" -> {
                accumulatedMs = 0L
                displayMs = 0L
                laps.clear()
                targetAutoStopMs = cmd.autoStopAfterSec?.takeIf { it > 0 }?.let { it * 1000L }
                startEpochMs = System.currentTimeMillis()
                isRunning = true
                SoundEffects.playClick()
            }
            "resume" -> {
                targetAutoStopMs = cmd.autoStopAfterSec?.takeIf { it > 0 }?.let { displayMs + it * 1000L }
                startEpochMs = System.currentTimeMillis()
                isRunning = true
            }
            "pause", "stop" -> {
                if (isRunning) {
                    accumulatedMs += (System.currentTimeMillis() - startEpochMs)
                    displayMs = accumulatedMs
                    isRunning = false
                }
                targetAutoStopMs = null
            }
            "reset" -> {
                isRunning = false
                accumulatedMs = 0L
                displayMs = 0L
                targetAutoStopMs = null
                laps.clear()
            }
            "lap" -> {
                val prevTotal = laps.firstOrNull()?.second ?: 0L
                val currentTotal = if (isRunning) accumulatedMs + (System.currentTimeMillis() - startEpochMs) else displayMs
                laps.add(0, (currentTotal - prevTotal).coerceAtLeast(0L) to currentTotal)
                SoundEffects.playScore()
            }
        }
    }

    LaunchedEffect(isRunning, targetAutoStopMs) {
        if (isRunning) {
            startEpochMs = System.currentTimeMillis()
            while (isRunning) {
                val nowElapsed = accumulatedMs + (System.currentTimeMillis() - startEpochMs)
                val limit = targetAutoStopMs
                if (limit != null && nowElapsed >= limit) {
                    accumulatedMs = limit
                    displayMs = limit
                    isRunning = false
                    targetAutoStopMs = null
                    SoundEffects.playScore()
                    break
                }
                displayMs = nowElapsed
                delay(24L)
            }
        }
    }

    fun formatMs(ms: Long): String {
        val totalSec = ms / 1000L
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        val millis = ms % 1000L
        return String.format("%02d:%02d.%03d", mins, secs, millis)
    }

    DraggableToolWindow(
        title = "Stopwatch",
        width = 300.dp,
        initialX = 360f,
        initialY = 38f,
        headerIcon = { StopwatchBlueIcon(20.dp) },
        onClose = onClose
    ) {
        // Large classroom-friendly timer display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
                .border(1.2.dp, Color(0xFF3B82F6), RoundedCornerShape(16.dp))
                .padding(vertical = 14.dp, horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatMs(displayMs),
                    color = if (isRunning) Color(0xFF38BDF8) else Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                targetAutoStopMs?.let { lim ->
                    Text(
                        text = "Auto-stop at ${lim / 1000L}s",
                        color = Color(0xFF93C5FD),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Controls: Start/Pause/Resume, Lap, Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val primaryLabel = when {
                isRunning -> "Pause"
                displayMs > 0L -> "Resume"
                else -> "Start"
            }
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            if (isRunning) listOf(Color(0xFFF59E0B), Color(0xFFD97706))
                            else listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))
                        )
                    )
                    .clickable {
                        SoundEffects.playClick()
                        if (isRunning) {
                            accumulatedMs += (System.currentTimeMillis() - startEpochMs)
                            displayMs = accumulatedMs
                            isRunning = false
                            targetAutoStopMs = null
                        } else {
                            isRunning = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(primaryLabel, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFE0EAFF))
                    .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(12.dp))
                    .clickable(enabled = displayMs > 0L) {
                        SoundEffects.playScore()
                        val prevTotal = laps.firstOrNull()?.second ?: 0L
                        val currentTotal = if (isRunning) accumulatedMs + (System.currentTimeMillis() - startEpochMs) else displayMs
                        laps.add(0, (currentTotal - prevTotal).coerceAtLeast(0L) to currentTotal)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Lap",
                    color = if (displayMs > 0L) Color(0xFF1D4ED8) else Color(0xFF94A3B8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFEE2E2))
                    .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(12.dp))
                    .clickable {
                        SoundEffects.playClick()
                        isRunning = false
                        accumulatedMs = 0L
                        displayMs = 0L
                        targetAutoStopMs = null
                        laps.clear()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Reset", color = Color(0xFFDC2626), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (laps.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Laps (${laps.size})", color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xCCF8FAFC))
                    .border(1.dp, Color(0xFFDBEAFE), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                itemsIndexed(laps) { idx, (delta, total) ->
                    val lapNum = laps.size - idx
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Lap $lapNum", color = Color(0xFF1E293B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("+${formatMs(delta)}", color = Color(0xFF2563EB), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Text(formatMs(total), color = Color(0xFF0F172A), fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
