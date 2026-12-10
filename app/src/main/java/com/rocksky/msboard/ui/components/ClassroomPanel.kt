package com.rocksky.msboard.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.data.BoardRepository
import com.rocksky.msboard.data.ClassroomRepository
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.ClassSection
import com.rocksky.msboard.ui.theme.MsColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ControlNavy = Color(0xFF0F172A)
private val ControlBlue = Color(0xFF1D4ED8)
private val ControlCardBg = Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF2F1F5FF)))

@Composable
fun ClassroomControlPanel(
    repo: ClassroomRepository,
    boardPages: List<BoardPage> = emptyList(),
    onExportAndSharePdf: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedClass by remember { mutableStateOf<ClassSection?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var pptTitleInput by remember { mutableStateOf("") }
    var pptQualityP by remember { mutableIntStateOf(480) }
    var pptStatus by remember { mutableStateOf<String?>(null) }
    var studentStatus by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isSendingPpt by remember { mutableStateOf(false) }
    var showBackendConfig by remember { mutableStateOf(false) }
    var backendUrlInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { ClassroomRepository.DEFAULT_FIREBASE_URL }) }
    var firebaseSecretInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "firebase_auth_secret")) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showAddStudent by remember { mutableStateOf(false) }
    var newStudentName by remember { mutableStateOf("") }
    var newStudentRoll by remember { mutableStateOf("") }

    if (selectedClass == null) {
        // SCREEN 1: Select Class (2x2 Grid for 9th, 10th, 11th, 12th)
        Column(
            modifier = modifier
                .width(326.dp)
                .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x280F172A))
                .clip(RoundedCornerShape(18.dp))
                .background(ControlCardBg)
                .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GradCapIcon(ControlBlue, sizeDp = 24)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Select Class", color = ControlNavy, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Choose your class to manage", color = MsColors.TextMuted, fontSize = 11.sp)
                }
                ControlCloseX(ControlNavy, onClick = onClose)
            }

            // 2x2 Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (rowIdx in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        for (colIdx in 0..1) {
                            val cs = repo.classes[rowIdx * 2 + colIdx]
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                                    .clickable {
                                        selectedClass = cs
                                        pptStatus = null
                                        studentStatus = null
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFE8F1FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GradCapIcon(ControlBlue, sizeDp = 18)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cs.className, color = ControlNavy, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Class", color = MsColors.TextMuted, fontSize = 10.sp)
                                }
                                SmallChevronIcon(ControlNavy)
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoCircleIcon(MsColors.TextMuted)
                Text("Select a class to continue", color = MsColors.TextMuted, fontSize = 11.sp)
            }
        }
    } else {
        // SCREEN 2: Dual-Panel Class Management (Left: Class Switcher, Right: Send PPT + Students + Chats)
        val cls = selectedClass!!
        var typingNames by remember(cls.id) { mutableStateOf<List<String>>(emptyList()) }

        LaunchedEffect(cls.id) {
            while (true) {
                typingNames = repo.refreshLiveChatAndPresence(cls.id)
                refreshTick++
                delay(3500L)
            }
        }

        LaunchedEffect(cls.id, chatInput) {
            if (chatInput.isNotBlank()) {
                repo.setTypingStatus(cls.id, "TEACHER", "Teacher", true)
                delay(3500L)
                repo.setTypingStatus(cls.id, "TEACHER", "Teacher", false)
            } else {
                repo.setTypingStatus(cls.id, "TEACHER", "Teacher", false)
            }
        }

        val otherPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                isSendingPpt = true
                pptStatus = "Compressing & sending selected file (${pptQualityP}p)..."
                scope.launch {
                    val res = repo.sendPickedOtherFile(cls.id, uri, pptTitleInput, pptQualityP)
                    isSendingPpt = false
                    refreshTick++
                    pptStatus = res.getOrElse { it.message ?: "Delivery failed." }
                }
            }
        }
        val classStudents = remember(cls.id, searchQuery, refreshTick) {
            repo.students.filter {
                it.classId == cls.id && (searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true))
            }.sortedBy { it.rollNumber }
        }
        val classMessages = remember(cls.id, refreshTick) {
            repo.messages.filter { it.classId == cls.id }
        }

        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Switcher Card
            Column(
                modifier = Modifier
                    .width(185.dp)
                    .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x280F172A))
                    .clip(RoundedCornerShape(18.dp))
                    .background(ControlCardBg)
                    .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GradCapIcon(ControlBlue, sizeDp = 18)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Select Class", color = ControlNavy, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    ControlCloseX(ControlNavy, onClick = { selectedClass = null })
                }
                repo.classes.forEach { cs ->
                    val isSel = cs.id == cls.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) Color(0xFFE8F1FF) else Color.White)
                            .border(1.dp, if (isSel) ControlBlue.copy(alpha = 0.4f) else Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .clickable {
                                selectedClass = cs
                                pptStatus = null
                                studentStatus = null
                            }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradCapIcon(if (isSel) ControlBlue else MsColors.TextMuted, sizeDp = 15)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("${cs.className} Class", color = if (isSel) ControlBlue else ControlNavy, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        if (isSel) {
                            Box(
                                modifier = Modifier.size(16.dp).clip(CircleShape).background(ControlBlue),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✓", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Right Main Class Dashboard Card
            Column(
                modifier = Modifier
                    .width(460.dp)
                    .height(340.dp)
                    .shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x280F172A))
                    .clip(RoundedCornerShape(18.dp))
                    .background(ControlCardBg)
                    .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Header
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Class ${cls.className}", color = ControlNavy, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Manage your class students", color = MsColors.TextMuted, fontSize = 11.sp)
                    }
                    ControlCloseX(ControlNavy, onClick = onClose)
                }

                // Top Action: Send Picked PPT + Send Current Board PPT + API + Refresh
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pptTitleInput,
                        onValueChange = { pptTitleInput = it },
                        label = { Text("PPT Name (e.g. Physics Ch 2)", fontSize = 9.5.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1.25f)
                    )
                    listOf(480, 720).forEach { q ->
                        val activeQ = pptQualityP == q
                        Text(
                            text = "${q}p",
                            color = if (activeQ) Color.White else ControlNavy,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (activeQ) ControlBlue else Color.White)
                                .border(1.dp, if (activeQ) ControlBlue else Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                                .clickable { pptQualityP = q }
                                .padding(horizontal = 7.dp, vertical = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSendingPpt) Color(0xFF94A3B8) else ControlBlue)
                            .clickable(enabled = !isSendingPpt) {
                                isSendingPpt = true
                                val titleToSend = pptTitleInput.trim().ifBlank { "Class ${cls.className} Notes" }
                                pptStatus = "Compressing ${boardPages.size} pages (${pptQualityP}p PDF)..."
                                scope.launch {
                                    val res = repo.sendBoardPagesAsCompressedPdf(cls.id, boardPages, titleToSend, pptQualityP)
                                    isSendingPpt = false
                                    refreshTick++
                                    pptStatus = res.getOrElse { it.message ?: "Delivery failed." }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        PaperPlaneIcon(Color.White)
                        Text(
                            text = if (isSendingPpt) "Sending..." else "Send PPT",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Other",
                        color = ControlBlue,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White)
                            .border(1.2.dp, ControlBlue, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isSendingPpt) {
                                otherPicker.launch(
                                    arrayOf(
                                        "image/png",
                                        "image/*",
                                        "application/pdf",
                                        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                                    )
                                )
                            }
                            .padding(horizontal = 9.dp, vertical = 9.dp)
                    )
                    Text(
                        text = "Firebase",
                        color = ControlBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(8.dp))
                            .clickable { showBackendConfig = !showBackendConfig }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .clickable(enabled = !isRefreshing) {
                                isRefreshing = true
                                scope.launch {
                                    val res = repo.refreshStudents(cls.id)
                                    isRefreshing = false
                                    refreshTick++
                                    studentStatus = res.fold(
                                        onSuccess = { "Loaded $it students." },
                                        onFailure = { it.message ?: "Backend not connected." }
                                    )
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        RefreshCircleIcon(ControlNavy)
                        Text(if (isRefreshing) "..." else "Refresh", color = ControlNavy, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (showBackendConfig) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = backendUrlInput,
                            onValueChange = { backendUrlInput = it },
                            label = { Text("Firebase RTDB URL (or API URL)", fontSize = 9.5.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = firebaseSecretInput,
                            onValueChange = { firebaseSecretInput = it },
                            label = { Text("Auth Token (opt)", fontSize = 9.5.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                        Text(
                            text = "Save",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(ControlBlue)
                                .clickable {
                                    BoardRepository.saveConfig(context, "classroom_api_url", backendUrlInput.trim())
                                    BoardRepository.saveConfig(context, "firebase_auth_secret", firebaseSecretInput.trim())
                                    showBackendConfig = false
                                    studentStatus = "Firebase config saved! Tap Refresh."
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
                        listOf(
                            "US Default (msboard-app)" to "https://msboard-app-default-rtdb.firebaseio.com",
                            "Asia SE1 (msboard-app)" to "https://msboard-app-default-rtdb.asia-southeast1.firebasedatabase.app"
                        ).forEach { (lbl, u) ->
                            Text(
                                text = lbl,
                                fontSize = 9.sp,
                                color = ControlBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFEFF6FF))
                                    .border(1.dp, Color(0x442563EB), RoundedCornerShape(6.dp))
                                    .clickable { backendUrlInput = u }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                pptStatus?.let {
                    val isOk = it.startsWith("Delivered") || it.startsWith("Saved") || it.startsWith("Ready")
                    Text(it, fontSize = 10.sp, color = if (isOk) Color(0xFF16A34A) else MsColors.DangerRed, fontWeight = FontWeight.SemiBold)
                }

                // Two Categories Split: Students (Left) | Chats (Right)
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Category 1: Students
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Students (${classStudents.count { it.present }}/${classStudents.size} online)", color = ControlBlue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (showAddStudent) "Cancel" else "+ Add",
                                color = ControlBlue,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFE8F1FF))
                                    .clickable { showAddStudent = !showAddStudent }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        if (showAddStudent) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = newStudentName,
                                    onValueChange = { newStudentName = it },
                                    label = { Text("Name", fontSize = 9.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = newStudentRoll,
                                    onValueChange = { newStudentRoll = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Roll", fontSize = 9.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.7f)
                                )
                                Text(
                                    text = "Save",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ControlBlue)
                                        .clickable {
                                            if (newStudentName.isNotBlank()) {
                                                val roll = newStudentRoll.toIntOrNull() ?: (classStudents.size + 1)
                                                val nameSnap = newStudentName.trim()
                                                newStudentName = ""
                                                newStudentRoll = ""
                                                showAddStudent = false
                                                scope.launch {
                                                    repo.addStudent(cls.id, nameSnap, roll)
                                                    refreshTick++
                                                }
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 7.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = ControlBlue, thickness = 1.5.dp)
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search student...", fontSize = 10.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        studentStatus?.let { Text(it, fontSize = 9.5.sp, color = MsColors.TextMuted) }
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (classStudents.isEmpty()) {
                                item {
                                    Text(
                                        "No students loaded for Class ${cls.className}. Tap API to connect your school backend, then Refresh.",
                                        fontSize = 10.5.sp,
                                        color = MsColors.TextMuted,
                                        modifier = Modifier.padding(4.dp)
                                    )
                                }
                            }
                            items(classStudents) { stu ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFF8FAFC))
                                        .padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AvatarCircleIcon(ControlBlue)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("#${stu.rollNumber} ${stu.name}", fontSize = 10.5.sp, color = ControlNavy, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                    Text(
                                        text = if (stu.present) "Online" else "Offline",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (stu.present) Color(0xFF16A34A) else MsColors.TextMuted,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (stu.present) Color(0xFFDCFCE7) else Color(0xFFE2E8F0))
                                            .clickable {
                                                scope.launch {
                                                    repo.toggleAttendance(stu.id)
                                                    refreshTick++
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Category 2: Chats (Live WhatsApp-style + Typing Indicator)
                    val chatListState = rememberLazyListState()
                    LaunchedEffect(classMessages.size) {
                        if (classMessages.isNotEmpty()) {
                            chatListState.animateScrollToItem(classMessages.lastIndex)
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Chats (Live)", color = ControlNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${classStudents.count { it.present }} online",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF16A34A)
                            )
                        }
                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)

                        if (classMessages.isEmpty()) {
                            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ChatBubblesIcon(ControlBlue)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("No chat yet", color = ControlNavy, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    Text("Start chatting with your class students", color = MsColors.TextMuted, fontSize = 10.sp)
                                }
                            }
                        } else {
                            LazyColumn(
                                state = chatListState,
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(classMessages, key = { it.id }) { msg ->
                                    val isTeacher = msg.sender.equals("Teacher", ignoreCase = true)
                                    val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestampMs))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = if (isTeacher) Arrangement.End else Arrangement.Start
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth(0.86f)
                                                .clip(
                                                    RoundedCornerShape(
                                                        topStart = 12.dp,
                                                        topEnd = 12.dp,
                                                        bottomStart = if (isTeacher) 12.dp else 3.dp,
                                                        bottomEnd = if (isTeacher) 3.dp else 12.dp
                                                    )
                                                )
                                                .background(if (isTeacher) ControlBlue else Color(0xFFF0F9FF))
                                                .border(
                                                    1.dp,
                                                    if (isTeacher) ControlBlue else Color(0xFFBAE6FD),
                                                    RoundedCornerShape(
                                                        topStart = 12.dp,
                                                        topEnd = 12.dp,
                                                        bottomStart = if (isTeacher) 12.dp else 3.dp,
                                                        bottomEnd = if (isTeacher) 3.dp else 12.dp
                                                    )
                                                )
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = msg.sender,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (isTeacher) Color(0xFFBAE6FD) else ControlBlue
                                                )
                                                Text(
                                                    text = timeStr,
                                                    fontSize = 8.5.sp,
                                                    color = if (isTeacher) Color(0xCCFFFFFF) else MsColors.TextMuted
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = msg.text,
                                                fontSize = 11.sp,
                                                color = if (isTeacher) Color.White else ControlNavy
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = typingNames.isNotEmpty(),
                            enter = fadeIn(tween(180)),
                            exit = fadeOut(tween(180))
                        ) {
                            val inf = rememberInfiniteTransition(label = "board_typing")
                            val d1 by inf.animateFloat(0f, -4f, infiniteRepeatable(tween(420), RepeatMode.Reverse), label = "bd1")
                            val d2 by inf.animateFloat(0f, -4f, infiniteRepeatable(tween(420, delayMillis = 130), RepeatMode.Reverse), label = "bd2")
                            val d3 by inf.animateFloat(0f, -4f, infiniteRepeatable(tween(420, delayMillis = 260), RepeatMode.Reverse), label = "bd3")
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFE0F2FE))
                                    .border(1.dp, Color(0xFF7DD3FC), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    listOf(d1, d2, d3).forEach { dy ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .graphicsLayer { translationY = dy }
                                                .clip(CircleShape)
                                                .background(ControlBlue)
                                        )
                                    }
                                }
                                Text(
                                    text = "${typingNames.joinToString(", ")} typing...",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ControlBlue
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = chatInput,
                                onValueChange = { chatInput = it },
                                label = { Text("Type a message...", fontSize = 10.sp) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ControlBlue)
                                    .clickable {
                                        if (chatInput.isNotBlank()) {
                                            val txt = chatInput.trim()
                                            chatInput = ""
                                            scope.launch {
                                                repo.setTypingStatus(cls.id, "TEACHER", "Teacher", false)
                                                repo.sendMessage(cls.id, "Teacher", txt)
                                                refreshTick++
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                PaperPlaneIcon(Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlCloseX(tint: Color, onClick: () -> Unit) {
    Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Canvas(modifier = Modifier.size(14.dp)) {
            val w = size.width; val h = size.height; val sw = w * 0.13f
            drawLine(tint, Offset(w * 0.2f, h * 0.2f), Offset(w * 0.8f, h * 0.8f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.8f, h * 0.2f), Offset(w * 0.2f, h * 0.8f), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun SmallChevronIcon(tint: Color) {
    Canvas(modifier = Modifier.size(12.dp)) {
        val w = size.width; val h = size.height; val sw = w * 0.14f
        drawLine(tint, Offset(w * 0.35f, h * 0.20f), Offset(w * 0.68f, h * 0.50f), sw, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.68f, h * 0.50f), Offset(w * 0.35f, h * 0.80f), sw, StrokeCap.Round)
    }
}

@Composable
private fun GradCapIcon(tint: Color, sizeDp: Int = 20) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.16f); lineTo(w * 0.92f, h * 0.38f)
            lineTo(w * 0.50f, h * 0.60f); lineTo(w * 0.08f, h * 0.38f); close()
        }
        drawPath(p, tint)
        drawLine(tint, Offset(w * 0.24f, h * 0.52f), Offset(w * 0.24f, h * 0.74f), w * 0.08f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.76f, h * 0.52f), Offset(w * 0.76f, h * 0.74f), w * 0.08f, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.24f, h * 0.74f), Offset(w * 0.76f, h * 0.74f), w * 0.08f, StrokeCap.Round)
    }
}

@Composable
private fun InfoCircleIcon(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width; val h = size.height
        drawCircle(tint, w * 0.42f, Offset(w * 0.5f, h * 0.5f), style = Stroke(w * 0.09f))
        drawLine(tint, Offset(w * 0.5f, h * 0.44f), Offset(w * 0.5f, h * 0.72f), w * 0.1f, StrokeCap.Round)
        drawCircle(tint, w * 0.06f, Offset(w * 0.5f, h * 0.30f))
    }
}

@Composable
private fun PaperPlaneIcon(tint: Color) {
    Canvas(modifier = Modifier.size(16.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.12f, h * 0.50f); lineTo(w * 0.88f, h * 0.14f)
            lineTo(w * 0.62f, h * 0.86f); lineTo(w * 0.46f, h * 0.58f); close()
        }
        drawPath(p, tint, style = Stroke(w * 0.10f, join = StrokeJoin.Round))
    }
}

@Composable
private fun RefreshCircleIcon(tint: Color) {
    Canvas(modifier = Modifier.size(15.dp)) {
        val w = size.width; val h = size.height
        drawArc(tint, 30f, 290f, false, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = Stroke(w * 0.11f, cap = StrokeCap.Round))
    }
}

@Composable
private fun AvatarCircleIcon(tint: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width; val h = size.height
        drawCircle(tint.copy(alpha = 0.15f), w * 0.46f, Offset(w * 0.5f, h * 0.5f))
        drawCircle(tint, w * 0.16f, Offset(w * 0.5f, h * 0.36f))
        drawArc(tint, 180f, 180f, true, Offset(w * 0.24f, h * 0.56f), Size(w * 0.52f, h * 0.40f))
    }
}

@Composable
private fun ChatBubblesIcon(tint: Color) {
    Canvas(modifier = Modifier.size(40.dp)) {
        val w = size.width; val h = size.height
        drawRoundRect(tint.copy(alpha = 0.22f), Offset(w * 0.32f, h * 0.26f), Size(w * 0.56f, h * 0.42f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.14f), Size(w * 0.60f, h * 0.44f), CornerRadius(w * 0.12f))
        for (x in listOf(0.28f, 0.42f, 0.56f)) {
            drawCircle(Color.White, w * 0.04f, Offset(w * x, h * 0.36f))
        }
    }
}
