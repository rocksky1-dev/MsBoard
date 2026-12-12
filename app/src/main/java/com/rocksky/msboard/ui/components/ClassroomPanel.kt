package com.rocksky.msboard.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.input.ImeAction
import com.rocksky.msboard.model.isDeveloperPhone
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.data.BoardRepository
import com.rocksky.msboard.data.ClassroomRepository
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.ClassSection
import com.rocksky.msboard.ui.theme.MsColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ControlNavy = Color(0xFF0F172A)
private val ControlBlue = Color(0xFF2563EB)
private val TeacherGold = Color(0xFFD97706)
private val TeacherGoldLight = Color(0xFFF59E0B)
private val IceGlassBg = Brush.verticalGradient(listOf(Color(0xF5F6FAFF), Color(0xEBE4F0FF)))
private val IcePanelBg = Brush.verticalGradient(listOf(Color(0xE8FFFFFF), Color(0xD9EFF6FF)))
private val IceBorder = Brush.linearGradient(listOf(Color(0xFAFFFFFF), Color(0xB893C5FD), Color(0xF0FFFFFF)))

@Composable
fun ClassroomControlPanel(
    repo: ClassroomRepository,
    boardPages: List<BoardPage> = emptyList(),
    boardWidthPx: Int = 1280,
    boardHeightPx: Int = 720,
    onExportAndSharePdf: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config = LocalConfiguration.current
    val panelW = (config.screenWidthDp * 0.86f).coerceIn(520f, 820f).dp
    val panelH = (config.screenHeightDp * 0.64f).coerceIn(270f, 400f).dp

    var selectedClass by remember { mutableStateOf<ClassSection?>(repo.classes.firstOrNull()) }
    var chatInput by remember { mutableStateOf("") }
    var pptTitleInput by remember { mutableStateOf("") }
    var pptTitleError by remember { mutableStateOf(false) }
    var pptQualityP by remember { mutableIntStateOf(420) }
    var showQualitySelector by remember { mutableStateOf(false) }
    var showOtherMenu by remember { mutableStateOf(false) }
    var pptStatus by remember { mutableStateOf<String?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }
    var isSendingPpt by remember { mutableStateOf(false) }
    var sendCurPage by remember { mutableIntStateOf(0) }
    var sendTotalPages by remember { mutableIntStateOf(0) }
    var sendStage by remember { mutableStateOf("") }
    var showBackendConfig by remember { mutableStateOf(false) }
    var backendUrlInput by remember {
        mutableStateOf(BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { ClassroomRepository.DEFAULT_FIREBASE_URL })
    }
    var firebaseSecretInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "firebase_auth_secret")) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showAddStudent by remember { mutableStateOf(false) }
    var newStudentName by remember { mutableStateOf("") }
    var newStudentRoll by remember { mutableStateOf("") }

    val cls = selectedClass ?: repo.classes.firstOrNull() ?: return
    var typingNames by remember(cls.id) { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(cls.id) {
        while (true) {
            typingNames = repo.refreshLiveChatAndPresence(cls.id)
            refreshTick++
            delay(3200L)
        }
    }

    LaunchedEffect(cls.id, chatInput) {
        if (chatInput.isNotBlank()) {
            repo.setTypingStatus(cls.id, "TEACHER", "Teacher", true)
            delay(3200L)
            repo.setTypingStatus(cls.id, "TEACHER", "Teacher", false)
        } else {
            repo.setTypingStatus(cls.id, "TEACHER", "Teacher", false)
        }
    }

    val otherPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            isSendingPpt = true
            sendCurPage = 1
            sendTotalPages = 1
            sendStage = "Sending selected file (${pptQualityP}p)..."
            pptStatus = null
            scope.launch {
                val res = repo.sendPickedOtherFile(cls.id, uri, pptTitleInput, pptQualityP)
                isSendingPpt = false
                refreshTick++
                pptStatus = res.getOrElse { it.message ?: "Delivery failed." }
            }
        }
    }

    val classStudents = remember(cls.id, refreshTick) {
        repo.students.filter { it.classId == cls.id }.sortedBy { it.rollNumber }
    }
    val classMessages = remember(cls.id, refreshTick) {
        repo.messages.filter { it.classId == cls.id }
    }
    val onlineCount = classStudents.count { it.present }
    val devStudentIds = remember(classStudents) {
        classStudents.filter { isDeveloperPhone(it.phone) || isDeveloperPhone(it.id) }.map { it.id }.toSet()
    }
    val devStudentNames = remember(classStudents) {
        classStudents.filter { isDeveloperPhone(it.phone) || isDeveloperPhone(it.id) }
            .map { it.name.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()
    }
    val chatListState = rememberLazyListState()

    LaunchedEffect(classMessages.size) {
        if (classMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(classMessages.lastIndex)
        }
    }

    Row(
        modifier = modifier
            .width(panelW)
            .height(panelH),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // LEFT GLASS SIDEBAR: Select Class
        Column(
            modifier = Modifier
                .width(136.dp)
                .fillMaxHeight()
                .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x380284C7))
                .clip(RoundedCornerShape(24.dp))
                .background(IceGlassBg)
                .border(1.4.dp, IceBorder, RoundedCornerShape(24.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GradCap3DIcon(sizeDp = 22)
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Classes",
                    color = ControlNavy,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                ControlCloseX(ControlNavy, onClick = onClose)
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(repo.classes, key = { it.id }) { cs ->
                    val isSel = cs.id == cls.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(if (isSel) 8.dp else 2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x282563EB))
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSel) Brush.horizontalGradient(listOf(Color(0xFFDBEAFE), Color(0xFFEFF6FF)))
                                else Brush.horizontalGradient(listOf(Color(0xE6FFFFFF), Color(0xD9F8FAFC)))
                            )
                            .border(
                                width = if (isSel) 1.4.dp else 1.dp,
                                color = if (isSel) Color(0xFF60A5FA) else Color(0xAAFFFFFF),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                selectedClass = cs
                                pptStatus = null
                                showQualitySelector = false
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradCap3DIcon(sizeDp = 18, muted = !isSel)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${cs.className} Class",
                            color = if (isSel) Color(0xFF1D4ED8) else ControlNavy,
                            fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSel) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✓", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }

        // RIGHT MAIN GLASS WORKSPACE
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .shadow(22.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x380284C7))
                .clip(RoundedCornerShape(24.dp))
                .background(IceGlassBg)
                .border(1.4.dp, IceBorder, RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // TOP HEADER BAR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(30.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Class ${cls.className}",
                            color = ControlNavy,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Manage class & live chat",
                            color = Color(0xFF64748B),
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Send PPT Glowing 3D Pill -> Opens 420p / 720p iOS 27 Glass Selector
                    Row(
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x662563EB))
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isSendingPpt) Brush.horizontalGradient(listOf(Color(0xFF64748B), Color(0xFF475569)))
                                else Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)))
                            )
                            .border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(999.dp))
                            .clickable(enabled = !isSendingPpt) {
                                showQualitySelector = !showQualitySelector
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaperPlaneIcon(Color.White)
                        Text(
                            text = if (isSendingPpt) "Sending..." else "Send PPT",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Other v Glass Pill
                    Box {
                        Row(
                            modifier = Modifier
                                .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x180F172A))
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xE6FFFFFF))
                                .border(1.dp, Color(0xCCFFFFFF), RoundedCornerShape(999.dp))
                                .clickable { showOtherMenu = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Other ▾", color = ControlNavy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                        DropdownMenu(expanded = showOtherMenu, onDismissRequest = { showOtherMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Send PDF / PPTX / Image...", fontSize = 12.sp) },
                                onClick = {
                                    showOtherMenu = false
                                    otherPicker.launch(
                                        arrayOf(
                                            "image/png",
                                            "image/*",
                                            "application/pdf",
                                            "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                                        )
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Firebase Settings", fontSize = 12.sp) },
                                onClick = {
                                    showOtherMenu = false
                                    showBackendConfig = !showBackendConfig
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export & Share PDF", fontSize = 12.sp) },
                                onClick = {
                                    showOtherMenu = false
                                    onExportAndSharePdf()
                                }
                            )
                        }
                    }

                    // Refresh Glass Pill
                    Row(
                        modifier = Modifier
                            .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x180F172A))
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xE6FFFFFF))
                            .border(1.dp, Color(0xCCFFFFFF), RoundedCornerShape(999.dp))
                            .clickable(enabled = !isRefreshing) {
                                isRefreshing = true
                                scope.launch {
                                    repo.refreshStudents(cls.id)
                                    typingNames = repo.refreshLiveChatAndPresence(cls.id)
                                    isRefreshing = false
                                    refreshTick++
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        RefreshCircleIcon(ControlNavy)
                        Text(
                            text = if (isRefreshing) "..." else "Refresh",
                            color = ControlNavy,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    // Close X Circle
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xD9FFFFFF))
                            .border(1.dp, Color(0xCCFFFFFF), CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        ControlCloseX(ControlNavy, onClick = onClose)
                    }
                }

                // iOS 27 3D GLASS ANIMATED SENDING X / TOTAL PROGRESS CARD
                if (isSendingPpt) {
                    val targetFrac = if (sendTotalPages > 0) (sendCurPage.toFloat() / sendTotalPages.toFloat()).coerceIn(0.06f, 1f) else 0.1f
                    val animFrac by animateFloatAsState(targetValue = targetFrac, animationSpec = tween(260), label = "pptSendProg")
                    val pulse = rememberInfiniteTransition(label = "pptPulse")
                    val pulseAlpha by pulse.animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
                        label = "pptPulseAlpha"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x380EA5E9))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xEB0F172A), Color(0xEB1E3A8A))))
                            .border(1.2.dp, Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x8838BDF8))), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF38BDF8).copy(alpha = pulseAlpha))
                                )
                                Text(
                                    text = sendStage.ifBlank { "Sending PPT..." },
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Sending $sendCurPage / $sendTotalPages",
                                color = Color(0xFF7DD3FC),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { animFrac },
                            color = Color(0xFF38BDF8),
                            trackColor = Color(0x33FFFFFF),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }

                // FIREBASE CONFIG COLLAPSIBLE
                if (showBackendConfig) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = backendUrlInput,
                            onValueChange = { backendUrlInput = it },
                            label = { Text("Firebase RTDB URL", fontSize = 9.5.sp) },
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
                                .clip(RoundedCornerShape(10.dp))
                                .background(ControlBlue)
                                .clickable {
                                    BoardRepository.saveConfig(context, "classroom_api_url", backendUrlInput.trim())
                                    BoardRepository.saveConfig(context, "firebase_auth_secret", firebaseSecretInput.trim())
                                    showBackendConfig = false
                                    pptStatus = "Saved Firebase config!"
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                pptStatus?.let { msg ->
                    val isOk = msg.startsWith("Delivered") || msg.startsWith("Saved") || msg.startsWith("Ready") || msg.startsWith("Uploaded")
                    Text(
                        text = msg,
                        fontSize = 10.5.sp,
                        color = if (isOk) Color(0xFF16A34A) else MsColors.DangerRed,
                        fontWeight = FontWeight.Bold
                    )
                }

                // TWO-COLUMN BODY: STUDENTS (LEFT) | CHATS LIVE (RIGHT)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // LEFT COLUMN: STUDENTS
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x1E0284C7))
                            .clip(RoundedCornerShape(18.dp))
                            .background(IcePanelBg)
                            .border(1.2.dp, Color(0xCCFFFFFF), RoundedCornerShape(18.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StudentsGroup3DIcon(sizeDp = 18)
                                Text(
                                    text = "Students",
                                    color = ControlNavy,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                        }

                        if (false && showAddStudent) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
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
                                    text = "Add",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ControlBlue)
                                        .clickable {
                                            if (newStudentName.isNotBlank()) {
                                                val roll = newStudentRoll.toIntOrNull() ?: (classStudents.size + 1)
                                                val nm = newStudentName.trim()
                                                newStudentName = ""
                                                newStudentRoll = ""
                                                showAddStudent = false
                                                scope.launch {
                                                    repo.addStudent(cls.id, nm, roll)
                                                    refreshTick++
                                                }
                                            }
                                        }
                                        .padding(horizontal = 9.dp, vertical = 8.dp)
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (classStudents.isEmpty()) {
                                item {
                                    Text(
                                        text = "Students not found",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF64748B),
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                            }
                            items(classStudents, key = { it.id }) { stu ->
                                val isDev = isDeveloperPhone(stu.phone) || isDeveloperPhone(stu.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(if (isDev) 6.dp else 3.dp, RoundedCornerShape(16.dp), ambientColor = if (isDev) Color(0x336366F1) else Color(0x180F172A))
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (isDev) Brush.horizontalGradient(listOf(Color(0xF5FFFFFF), Color(0xFFEFF6FF)))
                                            else Brush.horizontalGradient(listOf(Color(0xF2FFFFFF), Color(0xE6F8FAFC)))
                                        )
                                        .border(
                                            width = if (isDev) 1.2.dp else 1.dp,
                                            brush = if (isDev) Brush.linearGradient(listOf(Color(0x99818CF8), Color(0x99F59E0B)))
                                            else Brush.linearGradient(listOf(Color(0xE6FFFFFF), Color(0x99CBD5E1))),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable {
                                            scope.launch {
                                                repo.toggleAttendance(stu.id)
                                                refreshTick++
                                            }
                                        }
                                        .padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Letter3DAvatar(name = stu.name, sizeDp = 26)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stu.name,
                                            color = Color.Black,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isDev) {
                                            AnimatedDeveloperTag(compact = true)
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (stu.present) Color(0xFF22C55E) else Color(0xFF94A3B8))
                                        )
                                        Text(
                                            text = if (stu.present) "Online" else "Offline",
                                            color = if (stu.present) Color(0xFF16A34A) else Color(0xFF64748B),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    SmallChevronIcon(Color(0xFF64748B))
                                }
                            }
                        }
                    }

                    // RIGHT COLUMN: CONNECTED CHATS (LIVE) — iOS 27 3D FROSTED GLASS
                    Column(
                        modifier = Modifier
                            .weight(1.12f)
                            .fillMaxHeight()
                            .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x280284C7))
                            .clip(RoundedCornerShape(20.dp))
                            .background(IcePanelBg)
                            .border(1.3.dp, IceBorder, RoundedCornerShape(20.dp))
                    ) {
                        // Connected Glass Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.horizontalGradient(listOf(Color(0xEBFFFFFF), Color(0xD9EFF6FF))))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Chat3DMiniIcon(sizeDp = 18)
                                Text(
                                    text = "Chats (Live)",
                                    color = ControlNavy,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0x1822C55E))
                                    .border(0.8.dp, Color(0x4422C55E), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(6.5.dp).clip(CircleShape).background(Color(0xFF22C55E)))
                                Text(
                                    text = "$onlineCount online",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF15803D)
                                )
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xB3FFFFFF)))

                        // Messages Area
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            if (classMessages.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        ChatBubblesIcon(ControlBlue)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text("No chat yet", color = ControlNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Live class messages appear here", color = Color(0xFF64748B), fontSize = 10.sp)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = chatListState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    items(classMessages, key = { it.id }) { msg ->
                                        val cleanSender = msg.sender.trim().ifBlank { "Student" }
                                        val isTeacher = cleanSender.equals("Teacher", ignoreCase = true)
                                        val isDevMsg = !isTeacher && (
                                            isDeveloperPhone(msg.senderPhone) ||
                                            isDeveloperPhone(msg.senderId) ||
                                            devStudentIds.contains(msg.senderId) ||
                                            devStudentNames.contains(cleanSender.lowercase())
                                        )
                                        val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(msg.timestampMs))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = if (isTeacher) Arrangement.End else Arrangement.Start,
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            if (!isTeacher) {
                                                Letter3DAvatar(name = cleanSender, sizeDp = 26)
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Column(
                                                horizontalAlignment = if (isTeacher) Alignment.End else Alignment.Start,
                                                modifier = Modifier.fillMaxWidth(0.84f)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    if (isTeacher) {
                                                        Text(
                                                            text = "Teacher",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = TeacherGold
                                                        )
                                                    } else {
                                                        Text(
                                                            text = cleanSender,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.Black
                                                        )
                                                        if (isDevMsg) {
                                                            AnimatedDeveloperTag(compact = true)
                                                        }
                                                    }
                                                    Text(
                                                        text = "• $timeStr",
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = Color(0xFF64748B)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .shadow(
                                                            elevation = 4.dp,
                                                            shape = RoundedCornerShape(
                                                                topStart = 15.dp,
                                                                topEnd = 15.dp,
                                                                bottomStart = if (isTeacher) 15.dp else 4.dp,
                                                                bottomEnd = if (isTeacher) 4.dp else 15.dp
                                                            ),
                                                            ambientColor = if (isTeacher) Color(0x282563EB) else Color(0x180F172A)
                                                        )
                                                        .clip(
                                                            RoundedCornerShape(
                                                                topStart = 15.dp,
                                                                topEnd = 15.dp,
                                                                bottomStart = if (isTeacher) 15.dp else 4.dp,
                                                                bottomEnd = if (isTeacher) 4.dp else 15.dp
                                                            )
                                                        )
                                                        .background(
                                                            if (isTeacher) Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFFBFDBFE)))
                                                            else Brush.linearGradient(listOf(Color(0xFAFFFFFF), Color(0xEDF1F5F9)))
                                                        )
                                                        .border(
                                                            1.dp,
                                                            if (isTeacher) Color(0xFF60A5FA) else Color(0xE6FFFFFF),
                                                            RoundedCornerShape(
                                                                topStart = 15.dp,
                                                                topEnd = 15.dp,
                                                                bottomStart = if (isTeacher) 15.dp else 4.dp,
                                                                bottomEnd = if (isTeacher) 4.dp else 15.dp
                                                            )
                                                        )
                                                        .padding(horizontal = 11.dp, vertical = 7.dp)
                                                ) {
                                                    Text(
                                                        text = msg.text,
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = ControlNavy
                                                    )
                                                }
                                            }
                                            if (isTeacher) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .shadow(4.dp, CircleShape, ambientColor = Color(0x44F59E0B))
                                                        .clip(CircleShape)
                                                        .background(Brush.linearGradient(listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A))))
                                                        .border(1.dp, Color(0xFFF59E0B), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    GradCap3DIcon(sizeDp = 14)
                                                }
                                            }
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
                            Text(
                                text = "${typingNames.joinToString(", ")} typing...",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ControlBlue,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                            )
                        }

                        // CONNECTED FROSTED GLASS INPUT BAR (docked flush with chat section)
                        val sendCurrentMessage = {
                            if (chatInput.isNotBlank()) {
                                val txt = chatInput.trim()
                                chatInput = ""
                                scope.launch {
                                    repo.setTypingStatus(cls.id, "TEACHER", "Teacher", false)
                                    repo.sendMessage(cls.id, "Teacher", txt)
                                    refreshTick++
                                }
                            }
                        }
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xB8FFFFFF)))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Brush.verticalGradient(listOf(Color(0xE8F8FBFF), Color(0xF5FFFFFF))))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x180284C7))
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFAFFFFFF))
                                    .border(1.1.dp, Color(0xCC93C5FD), RoundedCornerShape(999.dp))
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text("☺", color = Color(0xFF64748B), fontSize = 15.sp)
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (chatInput.isEmpty()) {
                                        Text("Type a message...", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                                    }
                                    BasicTextField(
                                        value = chatInput,
                                        onValueChange = { chatInput = it },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(onSend = { sendCurrentMessage() }),
                                        textStyle = TextStyle(color = ControlNavy, fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                                        cursorBrush = SolidColor(ControlBlue),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .shadow(8.dp, CircleShape, ambientColor = Color(0x552563EB))
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                                    .border(1.2.dp, Color(0xB3FFFFFF), CircleShape)
                                    .clickable { sendCurrentMessage() },
                                contentAlignment = Alignment.Center
                            ) {
                                PaperPlaneIcon(Color.White)
                            }
                        }
                    }
                }
            }

            // iOS 27 3D GLASS 420p / 720p SELECTOR DIALOG (proper Window & IME keyboard support)
            if (showQualitySelector) {
                Dialog(
                    onDismissRequest = { showQualitySelector = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
                ) {
                    val pptFocusRequester = remember { FocusRequester() }
                    val keyboardCtrl = LocalSoftwareKeyboardController.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x4D0F172A))
                            .imePadding()
                            .clickable { showQualitySelector = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 340.dp)
                                .fillMaxWidth(0.9f)
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState())
                                .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x550EA5E9))
                                .clip(RoundedCornerShape(24.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xF5F4F9FF), Color(0xEBE0ECFF))))
                                .border(1.5.dp, IceBorder, RoundedCornerShape(24.dp))
                                .clickable(enabled = false) {}
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Send Full-Screen PPT", color = ControlNavy, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                            ControlCloseX(ControlNavy, onClick = { showQualitySelector = false })
                        }
                        OutlinedTextField(
                            value = pptTitleInput,
                            onValueChange = {
                                pptTitleInput = it
                                if (it.isNotBlank()) pptTitleError = false
                            },
                            label = { Text("Enter PPT Name", fontSize = 10.sp) },
                            placeholder = { Text("e.g. Chapter 7 Notes", fontSize = 11.sp) },
                            isError = pptTitleError,
                            supportingText = if (pptTitleError) {
                                { Text("Please enter PPT name", color = Color(0xFFDC2626), fontSize = 10.sp) }
                            } else null,
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(pptFocusRequester)
                                .clickable {
                                    pptFocusRequester.requestFocus()
                                    keyboardCtrl?.show()
                                }
                        )
                        Text("Select Quality", color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                Triple(420, "420p", "Fast Upload"),
                                Triple(720, "720p", "HD Full Clear")
                            ).forEach { (qVal, titleLbl, subLbl) ->
                                val active = pptQualityP == qVal
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .shadow(if (active) 8.dp else 2.dp, RoundedCornerShape(16.dp))
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            if (active) Brush.verticalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB)))
                                            else Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
                                        )
                                        .border(1.2.dp, if (active) Color(0xCCFFFFFF) else Color(0xFFCBD5E1), RoundedCornerShape(16.dp))
                                        .clickable { pptQualityP = qVal }
                                        .padding(vertical = 10.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = titleLbl,
                                        color = if (active) Color.White else ControlNavy,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = subLbl,
                                        color = if (active) Color(0xFFE0F2FE) else Color(0xFF64748B),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x552563EB))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                                .clickable {
                                    val titleToSend = pptTitleInput.trim()
                                    if (titleToSend.isBlank()) {
                                        pptTitleError = true
                                        return@clickable
                                    }
                                    pptTitleError = false
                                    showQualitySelector = false
                                    isSendingPpt = true
                                    sendCurPage = 0
                                    sendTotalPages = boardPages.size.coerceAtLeast(1)
                                    sendStage = "Preparing slides (${pptQualityP}p)..." 
                                    pptStatus = null
                                    scope.launch {
                                        val res = repo.sendBoardPagesAsCompressedPdf(
                                            classId = cls.id,
                                            pages = boardPages,
                                            titleInput = titleToSend,
                                            qualityP = pptQualityP,
                                            srcWidthPx = boardWidthPx,
                                            srcHeightPx = boardHeightPx,
                                            onProgress = { cur, total, stage ->
                                                sendCurPage = cur
                                                sendTotalPages = total
                                                sendStage = stage
                                            }
                                        )
                                        isSendingPpt = false
                                        refreshTick++
                                        pptStatus = res.getOrElse { it.message ?: "Delivery failed." }
                                    }
                                }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PaperPlaneIcon(Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send ${boardPages.size} Pages (${pptQualityP}p)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun GradCap3DIcon(sizeDp: Int = 20, muted: Boolean = false) {
    val topCol = if (muted) Color(0xFF64748B) else Color(0xFF38BDF8)
    val baseCol = if (muted) Color(0xFF475569) else Color(0xFF1D4ED8)
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.50f, h * 0.14f); lineTo(w * 0.94f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.58f); lineTo(w * 0.06f, h * 0.36f); close()
        }
        drawPath(p, topCol)
        drawRoundRect(baseCol, Offset(w * 0.24f, h * 0.50f), Size(w * 0.52f, h * 0.28f), CornerRadius(w * 0.08f))
    }
}

@Composable
private fun StudentsGroup3DIcon(sizeDp: Int = 18) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width; val h = size.height
        drawCircle(Color(0xFF38BDF8), w * 0.16f, Offset(w * 0.36f, h * 0.32f))
        drawArc(Color(0xFF2563EB), 180f, 180f, true, Offset(w * 0.12f, h * 0.52f), Size(w * 0.48f, h * 0.38f))
        drawCircle(Color(0xFF60A5FA), w * 0.13f, Offset(w * 0.68f, h * 0.36f))
        drawArc(Color(0xFF1D4ED8), 180f, 180f, true, Offset(w * 0.50f, h * 0.56f), Size(w * 0.38f, h * 0.32f))
    }
}

@Composable
private fun Chat3DMiniIcon(sizeDp: Int = 18) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width; val h = size.height
        drawRoundRect(Color(0xFF2563EB), Offset(w * 0.08f, h * 0.16f), Size(w * 0.84f, h * 0.62f), CornerRadius(w * 0.20f))
        for (x in listOf(0.30f, 0.50f, 0.70f)) {
            drawCircle(Color.White, w * 0.055f, Offset(w * x, h * 0.47f))
        }
    }
}

@Composable
private fun Person3DAvatar(sizeDp: Int = 24) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width; val h = size.height
        drawCircle(Brush.linearGradient(listOf(Color(0xFFDBEAFE), Color(0xFFBFDBFE))), w * 0.48f, Offset(w * 0.5f, h * 0.5f))
        drawCircle(Color(0xFF2563EB), w * 0.17f, Offset(w * 0.5f, h * 0.36f))
        drawArc(Color(0xFF1D4ED8), 180f, 180f, true, Offset(w * 0.22f, h * 0.54f), Size(w * 0.56f, h * 0.40f))
    }
}

@Composable
private fun ControlCloseX(tint: Color, onClick: () -> Unit) {
    Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(4.dp)) {
        Canvas(modifier = Modifier.size(13.dp)) {
            val w = size.width; val h = size.height; val sw = w * 0.14f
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
private fun PaperPlaneIcon(tint: Color) {
    Canvas(modifier = Modifier.size(15.dp)) {
        val w = size.width; val h = size.height
        val p = Path().apply {
            moveTo(w * 0.12f, h * 0.50f); lineTo(w * 0.88f, h * 0.14f)
            lineTo(w * 0.62f, h * 0.86f); lineTo(w * 0.46f, h * 0.58f); close()
        }
        drawPath(p, tint, style = Stroke(w * 0.11f, join = StrokeJoin.Round))
    }
}

@Composable
private fun RefreshCircleIcon(tint: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val w = size.width; val h = size.height
        drawArc(tint, 30f, 290f, false, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = Stroke(w * 0.12f, cap = StrokeCap.Round))
    }
}

@Composable
private fun ChatBubblesIcon(tint: Color) {
    Canvas(modifier = Modifier.size(38.dp)) {
        val w = size.width; val h = size.height
        drawRoundRect(tint.copy(alpha = 0.22f), Offset(w * 0.32f, h * 0.26f), Size(w * 0.56f, h * 0.42f), CornerRadius(w * 0.12f))
        drawRoundRect(tint, Offset(w * 0.12f, h * 0.14f), Size(w * 0.60f, h * 0.44f), CornerRadius(w * 0.12f))
        for (x in listOf(0.28f, 0.42f, 0.56f)) {
            drawCircle(Color.White, w * 0.04f, Offset(w * x, h * 0.36f))
        }
    }
}


// Curated 26 A-Z iOS 27 3D Jewel Gradient Palette (auto-assigned by student's first letter)
private val Letter3DPalette = listOf(
    Pair(Color(0xFF38BDF8), Color(0xFF0284C7)), // A
    Pair(Color(0xFF818CF8), Color(0xFF4F46E5)), // B
    Pair(Color(0xFF34D399), Color(0xFF059669)), // C
    Pair(Color(0xFFFBBF24), Color(0xFFD97706)), // D
    Pair(Color(0xFFF472B6), Color(0xFFDB2777)), // E
    Pair(Color(0xFFA78BFA), Color(0xFF7C3AED)), // F
    Pair(Color(0xFF2DD4BF), Color(0xFF0D9488)), // G
    Pair(Color(0xFFFB7185), Color(0xFFE11D48)), // H
    Pair(Color(0xFF60A5FA), Color(0xFF2563EB)), // I
    Pair(Color(0xFF4ADE80), Color(0xFF16A34A)), // J
    Pair(Color(0xFFF97316), Color(0xFFEA580C)), // K
    Pair(Color(0xFF22D3EE), Color(0xFF0891B2)), // L
    Pair(Color(0xFFC084FC), Color(0xFF9333EA)), // M
    Pair(Color(0xFFFACC15), Color(0xFFCA8A04)), // N
    Pair(Color(0xFF38BDF8), Color(0xFF1D4ED8)), // O
    Pair(Color(0xFFEC4899), Color(0xFFBE185D)), // P
    Pair(Color(0xFF10B981), Color(0xFF047857)), // Q
    Pair(Color(0xFFEF4444), Color(0xFFB91C1C)), // R
    Pair(Color(0xFF6366F1), Color(0xFF4338CA)), // S
    Pair(Color(0xFF14B8A6), Color(0xFF0F766E)), // T
    Pair(Color(0xFFF59E0B), Color(0xFFB45309)), // U
    Pair(Color(0xFF8B5CF6), Color(0xFF6D28D9)), // V
    Pair(Color(0xFF06B6D4), Color(0xFF0E7490)), // W
    Pair(Color(0xFFF43F5E), Color(0xFF9F1239)), // X
    Pair(Color(0xFF84CC16), Color(0xFF4D7C0F)), // Y
    Pair(Color(0xFF3B82F6), Color(0xFF1E40AF))  // Z
)

@Composable
private fun Letter3DAvatar(name: String, sizeDp: Int = 26) {
    val ch = name.trim().firstOrNull()?.uppercaseChar() ?: 'S'
    val letter = if (ch in 'A'..'Z') ch else '#'
    val idx = if (ch in 'A'..'Z') (ch - 'A') else 18
    val (topCol, botCol) = Letter3DPalette[idx]
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .shadow(5.dp, CircleShape, ambientColor = botCol.copy(alpha = 0.45f))
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(topCol, botCol), Offset.Zero, Offset(sizeDp * 2f, sizeDp * 2f)))
            .border(1.1.dp, Color(0xB3FFFFFF), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            // 3D top specular glass highlight
            drawOval(
                brush = Brush.verticalGradient(listOf(Color(0x88FFFFFF), Color.Transparent)),
                topLeft = Offset(w * 0.16f, h * 0.07f),
                size = Size(w * 0.68f, h * 0.36f)
            )
            // Bottom rim bounce light
            drawArc(
                color = Color(0x44FFFFFF),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(w * 0.10f, h * 0.10f),
                size = Size(w * 0.80f, h * 0.80f),
                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
            )
        }
        Text(
            text = letter.toString(),
            color = Color.White,
            fontSize = (sizeDp * 0.46f).sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(
                shadow = Shadow(
                    color = Color(0x66000000),
                    offset = Offset(0f, 1.5f),
                    blurRadius = 3f
                )
            )
        )
    }
}

@Composable
private fun AnimatedDev3DIcon(sizeDp: Int = 14) {
    val inf = rememberInfiniteTransition(label = "dev3dIcon")
    val pulse by inf.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
        label = "devPulse"
    )
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .graphicsLayer { scaleX = pulse; scaleY = pulse },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            // 3D isometric rounded cube base
            drawRoundRect(
                brush = Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B))),
                topLeft = Offset(w * 0.06f, h * 0.06f),
                size = Size(w * 0.88f, h * 0.88f),
                cornerRadius = CornerRadius(w * 0.28f)
            )
            // Code brackets </>
            val sw = (w * 0.13f).coerceAtLeast(1.4f)
            val ink = Color(0xFF1E1B4B)
            drawLine(ink, Offset(w * 0.36f, h * 0.32f), Offset(w * 0.20f, h * 0.50f), sw, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.20f, h * 0.50f), Offset(w * 0.36f, h * 0.68f), sw, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.64f, h * 0.32f), Offset(w * 0.80f, h * 0.50f), sw, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.80f, h * 0.50f), Offset(w * 0.64f, h * 0.68f), sw, StrokeCap.Round)
            drawLine(ink, Offset(w * 0.55f, h * 0.26f), Offset(w * 0.45f, h * 0.74f), sw, StrokeCap.Round)
        }
    }
}

@Composable
private fun AnimatedDeveloperTag(compact: Boolean = false) {
    val inf = rememberInfiniteTransition(label = "devTagShimmer")
    val shift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 160f,
        animationSpec = infiniteRepeatable(tween(1700, easing = LinearEasing), RepeatMode.Reverse),
        label = "devTagShift"
    )
    Row(
        modifier = Modifier
            .shadow(4.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x666366F1))
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF4F46E5), Color(0xFF9333EA), Color(0xFFF59E0B)),
                    start = Offset(shift - 80f, 0f),
                    end = Offset(shift + 90f, 40f)
                )
            )
            .border(0.9.dp, Color(0xCCFFFFFF), RoundedCornerShape(999.dp))
            .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 2.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        AnimatedDev3DIcon(sizeDp = if (compact) 11 else 13)
        Text(
            text = "Developer",
            color = Color.White,
            fontSize = if (compact) 8.sp else 9.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}
