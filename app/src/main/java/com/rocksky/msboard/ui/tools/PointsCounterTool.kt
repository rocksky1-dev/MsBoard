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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.data.BoardRepository
import org.json.JSONArray
import org.json.JSONObject

private data class TeamEntry(val name: String, val score: Int, val colorHex: Long)

private const val PREF_TEAMS_KEY = "msboard_points_teams_v1"

private val TEAM_PALETTE = listOf(
    0xFF2563EB, 0xFFDC2626, 0xFF16A34A, 0xFFD97706, 0xFF7C3AED, 0xFF0891B2
)

@Composable
fun PointsCounterToolWindow(onClose: () -> Unit) {
    val context = LocalContext.current

    fun loadSavedTeams(): List<TeamEntry> {
        val raw = BoardRepository.loadConfig(context, PREF_TEAMS_KEY)
        if (raw.isBlank()) {
            return listOf(
                TeamEntry("Team Alpha", 0, TEAM_PALETTE[0]),
                TeamEntry("Team Beta", 0, TEAM_PALETTE[1])
            )
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                TeamEntry(
                    name = o.optString("name", "Team ${i + 1}"),
                    score = o.optInt("score", 0),
                    colorHex = o.optLong("color", TEAM_PALETTE[i % TEAM_PALETTE.size])
                )
            }
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: listOf(
            TeamEntry("Team Alpha", 0, TEAM_PALETTE[0]),
            TeamEntry("Team Beta", 0, TEAM_PALETTE[1])
        )
    }

    val teams = remember { mutableStateListOf<TeamEntry>().apply { addAll(loadSavedTeams()) } }
    var editingIdx by remember { mutableStateOf<Int?>(null) }
    var editNameText by remember { mutableStateOf("") }
    var confirmReset by remember { mutableStateOf(false) }

    fun persist() {
        val arr = JSONArray()
        teams.forEach { t ->
            arr.put(JSONObject().put("name", t.name).put("score", t.score).put("color", t.colorHex))
        }
        BoardRepository.saveConfig(context, PREF_TEAMS_KEY, arr.toString())
    }

    DraggableToolWindow(
        title = "Points Counter",
        width = 340.dp,
        initialX = 120f,
        initialY = 48f,
        headerIcon = { TrophyPointsBlueIcon(20.dp) },
        onClose = onClose,
        headerExtra = {
            Text(
                text = "+ Team",
                color = Color(0xFF1D4ED8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFDBEAFE))
                    .clickable(enabled = teams.size < 8) {
                        SoundEffects.playClick()
                        val idx = teams.size
                        teams.add(TeamEntry("Team ${idx + 1}", 0, TEAM_PALETTE[idx % TEAM_PALETTE.size]))
                        persist()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    ) {
        if (editingIdx != null && editingIdx!! in teams.indices) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = editNameText,
                    onValueChange = { editNameText = it },
                    label = { Text("Team Name", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF2563EB))
                        .clickable {
                            SoundEffects.playClick()
                            val idx = editingIdx!!
                            if (editNameText.isNotBlank() && idx in teams.indices) {
                                teams[idx] = teams[idx].copy(name = editNameText.trim())
                                persist()
                            }
                            editingIdx = null
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text("Save", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(teams) { idx, team ->
                val accent = Color(team.colorHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.2.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                SoundEffects.playClick()
                                editingIdx = idx
                                editNameText = team.name
                            }
                    ) {
                        Text(team.name, color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Tap to rename", color = Color(0xFF64748B), fontSize = 10.sp)
                    }

                    // -1 button
                    ScoreStepBtn("−", Color(0xFFFEE2E2), Color(0xFFDC2626)) {
                        SoundEffects.playClick()
                        teams[idx] = team.copy(score = (team.score - 1).coerceAtLeast(0))
                        persist()
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${team.score}",
                        color = accent,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    // +1 button
                    ScoreStepBtn("+1", Color(0xFFDBEAFE), Color(0xFF1D4ED8)) {
                        SoundEffects.playScore()
                        teams[idx] = team.copy(score = team.score + 1)
                        persist()
                    }
                    Spacer(Modifier.width(4.dp))
                    // +5 button
                    ScoreStepBtn("+5", Color(0xFFDCFCE7), Color(0xFF15803D)) {
                        SoundEffects.playScore()
                        teams[idx] = team.copy(score = team.score + 5)
                        persist()
                    }
                    if (teams.size > 1) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "×",
                            color = Color(0xFF94A3B8),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable {
                                    SoundEffects.playClick()
                                    teams.removeAt(idx)
                                    persist()
                                }
                                .padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (confirmReset) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFFEF2F2))
                    .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Reset all scores to 0?", color = Color(0xFF991B1B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Cancel",
                        color = Color(0xFF475569),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .clickable { confirmReset = false }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Text(
                        "Confirm",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFDC2626))
                            .clickable {
                                SoundEffects.playClick()
                                for (i in teams.indices) {
                                    teams[i] = teams[i].copy(score = 0)
                                }
                                persist()
                                confirmReset = false
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFEE2E2), Color(0xFFFECACA))))
                    .clickable {
                        SoundEffects.playClick()
                        confirmReset = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Reset Scores", color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ScoreStepBtn(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
