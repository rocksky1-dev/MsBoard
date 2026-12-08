package com.rocksky.msboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.ai.AiToolRouter
import com.rocksky.msboard.data.BoardRepository
import com.rocksky.msboard.data.ClassroomRepository
import androidx.compose.ui.platform.LocalContext
import com.rocksky.msboard.model.ClassSection
import com.rocksky.msboard.model.UserRole
import com.rocksky.msboard.ui.theme.MsColors
import kotlinx.coroutines.launch

@Composable
fun ClassroomControlPanel(
    repo: ClassroomRepository,
    onExportAndSharePdf: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showApiConfig by remember { mutableStateOf(false) }
    var apiBaseUrl by remember { mutableStateOf(BoardRepository.loadConfig(context, "ai_base_url").ifBlank { AiToolRouter.DEFAULT_BASE_URL }) }
    var apiModelId by remember { mutableStateOf(BoardRepository.loadConfig(context, "ai_model_id").ifBlank { AiToolRouter.DEFAULT_MODEL_ID }) }
    var apiKey by remember { mutableStateOf(BoardRepository.loadConfig(context, "ai_api_key")) }
    var selectedClass by remember { mutableStateOf<ClassSection?>(null) }
    var role by remember { mutableStateOf(UserRole.TEACHER) }
    var searchQuery by remember { mutableStateOf("") }
    var announcementText by remember { mutableStateOf("") }

    // Admin inputs
    var newSectionName by remember { mutableStateOf("") }
    var newStudentName by remember { mutableStateOf("") }
    var newStudentRoll by remember { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .width(560.dp)
            .heightIn(max = 430.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedClass == null) "MsBoard Classroom Control" else "${selectedClass!!.className} - Sec ${selectedClass!!.section}",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MsColors.InkDark
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (showApiConfig) "Back" else "API",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MsColors.AiPurpleStart)
                        .clickable { showApiConfig = !showApiConfig }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
                Text(
                    text = role.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (role == UserRole.ADMIN) MsColors.AiPurpleStart else MsColors.SelectBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MsColors.SelectBlueBg)
                        .clickable {
                            role = if (role == UserRole.TEACHER) UserRole.ADMIN else UserRole.TEACHER
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                if (selectedClass != null) {
                    Text(
                        text = "All Classes",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MsColors.InkDark,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF1F5F9))
                            .clickable { selectedClass = null }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Close",
                    fontSize = 11.sp,
                    color = MsColors.DangerRed,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(onClick = onClose).padding(4.dp)
                )
            }
        }

        statusNotice?.let {
            Text(it, fontSize = 11.sp, color = MsColors.SelectBlue, fontWeight = FontWeight.Medium)
        }

        if (showApiConfig) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI Model & API Configuration", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MsColors.AiPurpleStart)
                OutlinedTextField(
                    value = apiBaseUrl,
                    onValueChange = { apiBaseUrl = it },
                    label = { Text("Base URL (NVIDIA NIM / Gemini)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiModelId,
                    onValueChange = { apiModelId = it },
                    label = { Text("AI Model ID", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("NVIDIA / AI API Key", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        BoardRepository.saveConfig(context, "ai_base_url", apiBaseUrl.trim())
                        BoardRepository.saveConfig(context, "ai_model_id", apiModelId.trim())
                        BoardRepository.saveConfig(context, "ai_api_key", apiKey.trim())
                        statusNotice = "Saved AI API config ($apiModelId)."
                        showApiConfig = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MsColors.AiPurpleStart)
                ) {
                    Text("Save API Config", fontSize = 12.sp)
                }
            }
        } else if (selectedClass == null) {
            // Class 1..12 Selector Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 260.dp)
            ) {
                items(repo.classes) { cs ->
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC))
                            .border(1.dp, MsColors.DockBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedClass = cs }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(cs.className, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MsColors.InkDark)
                        Text("Sec ${cs.section}", fontSize = 11.sp, color = MsColors.TextMuted)
                    }
                }
            }

            if (role == UserRole.ADMIN) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newSectionName,
                        onValueChange = { newSectionName = it },
                        label = { Text("Class & Sec (e.g. Class 9,B)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val parts = newSectionName.split(",")
                            if (parts.size == 2) {
                                repo.addClassSection(parts[0].trim(), parts[1].trim(), "Teacher")
                                newSectionName = ""
                                statusNotice = "Added new class section."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MsColors.AiPurpleStart)
                    ) {
                        Text("Add Class", fontSize = 12.sp)
                    }
                }
            }
        } else {
            val cls = selectedClass!!
            val classStudents = repo.students.filter {
                it.classId == cls.id && (searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true))
            }.sortedBy { it.rollNumber }
            val presentCount = classStudents.count { it.present }

            // Stats row
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBadge("Total: ${classStudents.size}", Color(0xFFF1F5F9), MsColors.InkDark)
                StatBadge("Present: $presentCount", Color(0xFFDCFCE7), Color(0xFF166534))
                StatBadge("Absent: ${classStudents.size - presentCount}", Color(0xFFFEE2E2), MsColors.DangerRed)
                StatBadge("Share Board PDF", MsColors.SelectBlueBg, MsColors.SelectBlue) {
                    repo.shareMaterial(cls.id, "MsBoard Notes", "PDF")
                    onExportAndSharePdf()
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search student by name...", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(modifier = Modifier.heightIn(max = 120.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (classStudents.isEmpty()) {
                    item {
                        Text(
                            "No student records added yet for ${cls.className} ${cls.section}. Switch to School Admin role to add students.",
                            fontSize = 11.sp,
                            color = MsColors.TextMuted
                        )
                    }
                }
                items(classStudents) { stu ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${stu.rollNumber} ${stu.name}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MsColors.InkDark)
                        Text(
                            text = if (stu.present) "Present" else "Absent",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (stu.present) Color(0xFF16A34A) else MsColors.DangerRed,
                            modifier = Modifier.clickable { repo.toggleAttendance(stu.id) }
                        )
                    }
                }
            }

            if (role == UserRole.ADMIN) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newStudentName,
                        onValueChange = { newStudentName = it },
                        label = { Text("Student Name", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newStudentRoll,
                        onValueChange = { newStudentRoll = it },
                        label = { Text("Roll", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.width(70.dp)
                    )
                    Button(
                        onClick = {
                            val r = newStudentRoll.toIntOrNull()
                            if (newStudentName.isNotBlank() && r != null) {
                                repo.addStudent(newStudentName.trim(), r, cls.id)
                                newStudentName = ""
                                newStudentRoll = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MsColors.AiPurpleStart)
                    ) {
                        Text("Add", fontSize = 12.sp)
                    }
                }
            }

            // Group Announcement
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = announcementText,
                    onValueChange = { announcementText = it },
                    label = { Text("Send class announcement...", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (announcementText.isNotBlank()) {
                            val msgText = announcementText.trim()
                            announcementText = ""
                            scope.launch {
                                val res = repo.sendAnnouncement(cls.id, "Teacher", msgText)
                                statusNotice = "Announcement: ${res.status.label}"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MsColors.SelectBlue)
                ) {
                    Text("Send", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, bg: Color, fg: Color, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}
