package com.rocksky.msboard.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R
import com.rocksky.msboard.ai.AgentActions
import com.rocksky.msboard.ai.AgentMessage
import com.rocksky.msboard.ai.AiToolRouter
import com.rocksky.msboard.ai.MsBoardAgent
import com.rocksky.msboard.data.BoardRepository
import com.rocksky.msboard.data.ClassroomRepository
import com.rocksky.msboard.data.RestCloudSyncBackend
import com.rocksky.msboard.model.Board3DObject
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardImageItem
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.BoardTextItem
import com.rocksky.msboard.model.DockTool
import com.rocksky.msboard.model.EraserMode
import com.rocksky.msboard.model.Model3DCategory
import com.rocksky.msboard.model.Model3DKind
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.ui.components.BoardCanvas
import com.rocksky.msboard.ui.components.ClassroomControlPanel
import com.rocksky.msboard.ui.components.DraggableProtractorOverlay
import com.rocksky.msboard.ui.components.DraggableRulerOverlay
import com.rocksky.msboard.ui.components.PenPopover
import com.rocksky.msboard.ui.components.ScreenCurtainOverlay
import com.rocksky.msboard.ui.components.SpotlightOverlay
import com.rocksky.msboard.ui.icons.AiChipIcon
import com.rocksky.msboard.ui.icons.Cube3DIcon
import com.rocksky.msboard.ui.icons.EraserToolIcon
import com.rocksky.msboard.ui.icons.GeometryToolIcon
import com.rocksky.msboard.ui.icons.InsertPlusBoxIcon
import com.rocksky.msboard.ui.icons.MenuIcon
import com.rocksky.msboard.ui.icons.MoreDotsIcon
import com.rocksky.msboard.ui.icons.PenToolIcon
import com.rocksky.msboard.ui.icons.RedoIcon
import com.rocksky.msboard.ui.icons.SelectCursorIcon
import com.rocksky.msboard.ui.icons.SettingsIcon
import com.rocksky.msboard.ui.icons.ShapesToolIcon
import com.rocksky.msboard.ui.icons.UndoIcon
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.BoardExporter
import com.rocksky.msboard.utils.PptxExporter
import kotlinx.coroutines.launch
import kotlin.math.hypot

private enum class ActivePopup {
    NONE, MENU, SETTINGS, CONTROL, PEN, ERASER, SHAPES, MODEL_3D, GEOMETRY, INSERT, MORE, AI, PAGES
}

@Composable
fun MsBoardScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val classroomRepo = remember { ClassroomRepository(context) }
    val cloudSync = remember { RestCloudSyncBackend() }

    val pages = remember {
        val loaded = BoardRepository.loadPagesLocally(context)
        mutableStateListOf<BoardPage>().apply {
            if (loaded != null) addAll(loaded) else add(BoardPage(id = 1))
        }
    }
    var currentPageIdx by remember { mutableIntStateOf(0) }

    var activeTool by remember { mutableStateOf(DockTool.SELECT) }
    var penStyle by remember { mutableStateOf(PenStyle.NORMAL) }
    var activeColor by remember { mutableStateOf(Color(0xFF0F172A)) }
    val recentColors = remember { mutableStateListOf<Color>() }
    var strokeWidth by remember { mutableFloatStateOf(5f) }
    var penOpacity by remember { mutableFloatStateOf(1f) }
    var eraserMode by remember { mutableStateOf(EraserMode.MEDIUM) }
    var activeShapeKind by remember { mutableStateOf(ShapeKind.RECTANGLE) }
    var shapeDashed by remember { mutableStateOf(false) }
    var selectedStrokeId by remember { mutableStateOf<Long?>(null) }
    var clipboardStroke by remember { mutableStateOf<BoardStroke?>(null) }

    var activePopup by remember { mutableStateOf(ActivePopup.NONE) }
    var splitMode by remember { mutableStateOf(false) }
    var showRuler by remember { mutableStateOf(false) }
    var showProtractor by remember { mutableStateOf(false) }
    var showSpotlight by remember { mutableStateOf(false) }
    var showCurtain by remember { mutableStateOf(false) }
    var confirmClearPage by remember { mutableStateOf(false) }

    // 3D Library filters
    var modelSearch by remember { mutableStateOf("") }
    var modelCategory by remember { mutableStateOf(Model3DCategory.ALL) }

    // Settings inputs
    var cloudUrlInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "cloud_sync_url")) }
    var geminiKeyInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "gemini_api_key")) }
    var classroomUrlInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "classroom_api_url")) }
    var syncStatusMsg by remember { mutableStateOf<String?>(null) }

    // AI Agent conversation
    var aiInput by remember { mutableStateOf("") }
    val aiMessages = remember {
        mutableStateListOf(
            AgentMessage(
                id = 1L,
                isUser = false,
                text = "MsBoard AI Agent ready. Ask me to draw diagrams, write Newton's laws, change pen color, add pages, insert 3D models, or export PPTX."
            )
        )
    }

    // Insert text/note
    var noteInput by remember { mutableStateOf("") }

    // Autosave whenever pages change
    val currentPage = pages[currentPageIdx.coerceIn(0, pages.lastIndex)]
    LaunchedEffect(currentPage, pages.size) {
        BoardRepository.savePagesLocally(context, pages.toList())
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream)
                    if (bmp != null) {
                        val cur = pages[currentPageIdx]
                        pages[currentPageIdx] = cur.copy(
                            images = cur.images + BoardImageItem(System.nanoTime(), bmp, Offset(420f, 180f))
                        )
                    }
                }
            }
            activePopup = ActivePopup.NONE
        }
    }

    val agentActions = remember(currentPageIdx) {
        object : AgentActions {
            override fun drawText(text: String, position: Offset, color: Color, fontSizeSp: Float, bold: Boolean) {
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    textItems = cur.textItems + BoardTextItem(System.nanoTime(), text, position, color, fontSizeSp, bold)
                )
            }
            override fun drawStroke(stroke: BoardStroke) {
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(strokes = cur.strokes + stroke, redoStack = emptyList())
            }
            override fun changePenColor(color: Color) { activeColor = color }
            override fun changeBrushSize(size: Float) { strokeWidth = size }
            override fun changeBackground(bg: BoardBackground) {
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(background = bg)
            }
            override fun createPage(title: String): Int {
                val newId = pages.size + 1
                pages.add(BoardPage(id = newId, title = "$title $newId", background = currentPage.background))
                currentPageIdx = pages.lastIndex
                return newId
            }
            override fun deleteCurrentPage(): Boolean {
                if (pages.size <= 1) return false
                pages.removeAt(currentPageIdx)
                currentPageIdx = currentPageIdx.coerceAtMost(pages.lastIndex)
                return true
            }
            override fun clearCurrentPage() {
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(strokes = emptyList(), textItems = emptyList(), models3D = emptyList(), images = emptyList())
            }
            override fun insert3DModel(kind: Model3DKind) {
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    models3D = cur.models3D + Board3DObject(System.nanoTime(), kind, Offset(640f, 340f))
                )
            }
            override fun exportPresentation(): String {
                val f = PptxExporter.exportSlidesToPptxAndShare(context, pages.toList())
                return f.name
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF18181B))
            .padding(6.dp)
            .clip(RoundedCornerShape(10.dp))
    ) {
        BoardCanvas(
            page = currentPage,
            activeTool = activeTool,
            penStyle = penStyle,
            activeColor = activeColor,
            strokeWidth = strokeWidth,
            penOpacity = penOpacity,
            eraserMode = eraserMode,
            activeShapeKind = activeShapeKind,
            shapeDashed = shapeDashed,
            splitMode = splitMode,
            selectedStrokeId = selectedStrokeId,
            onSelectStroke = { selectedStrokeId = it },
            onMoveStroke = { id, delta ->
                pages[currentPageIdx] = currentPage.copy(
                    strokes = currentPage.strokes.map { s ->
                        if (s.id == id && !s.isLocked) s.copy(points = s.points.map { it + delta }) else s
                    }
                )
            },
            onAddStroke = { stroke ->
                pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes + stroke, redoStack = emptyList())
            },
            onEraseAt = { pt, radius ->
                val filtered = currentPage.strokes.filterNot { stroke ->
                    !stroke.isLocked && stroke.points.any { p -> hypot(p.x - pt.x, p.y - pt.y) <= radius }
                }
                val filtered3D = currentPage.models3D.filterNot { m ->
                    !m.isLocked && hypot(m.center.x - pt.x, m.center.y - pt.y) <= radius + 40f
                }
                if (filtered.size != currentPage.strokes.size || filtered3D.size != currentPage.models3D.size) {
                    pages[currentPageIdx] = currentPage.copy(strokes = filtered, models3D = filtered3D)
                }
            },
            onExpireLasers = { now ->
                val activeOnly = currentPage.strokes.filter { it.penStyle != PenStyle.LASER || (now - it.createdAtMs) < 2200L }
                if (activeOnly.size != currentPage.strokes.size) {
                    pages[currentPageIdx] = currentPage.copy(strokes = activeOnly)
                }
            },
            onRotate3D = { id, dyaw, dpitch ->
                pages[currentPageIdx] = currentPage.copy(
                    models3D = currentPage.models3D.map { m ->
                        if (m.id == id) m.copy(yawRad = m.yawRad + dyaw, pitchRad = m.pitchRad + dpitch) else m
                    }
                )
            },
            onMove3D = { id, delta ->
                pages[currentPageIdx] = currentPage.copy(
                    models3D = currentPage.models3D.map { m ->
                        if (m.id == id && !m.isLocked) m.copy(center = m.center + delta) else m
                    }
                )
            },
            onMoveText = { id, delta ->
                pages[currentPageIdx] = currentPage.copy(
                    textItems = currentPage.textItems.map { t ->
                        if (t.id == id && !t.isLocked) t.copy(position = t.position + delta) else t
                    }
                )
            },
            onDeleteText = { id ->
                pages[currentPageIdx] = currentPage.copy(textItems = currentPage.textItems.filterNot { it.id == id })
            },
            onMoveImage = { id, delta ->
                pages[currentPageIdx] = currentPage.copy(
                    images = currentPage.images.map { img ->
                        if (img.id == id && !img.isLocked) img.copy(position = img.position + delta) else img
                    }
                )
            }
        )

        if (showSpotlight) SpotlightOverlay()
        if (showCurtain) ScreenCurtainOverlay()
        if (showRuler) DraggableRulerOverlay()
        if (showProtractor) DraggableProtractorOverlay()

        // Contextual Select Floating Toolbar when a stroke is selected
        if (activeTool == DockTool.SELECT && selectedStrokeId != null) {
            val selStroke = currentPage.strokes.firstOrNull { it.id == selectedStrokeId }
            if (selStroke != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 14.dp)
                        .shadow(10.dp, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                        .background(MsColors.DockSurface)
                        .border(1.dp, MsColors.DockBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PopupChip("Duplicate") {
                        val copy = selStroke.copy(id = System.nanoTime(), points = selStroke.points.map { it + Offset(32f, 32f) })
                        pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes + copy)
                        selectedStrokeId = copy.id
                    }
                    PopupChip(if (selStroke.isLocked) "Unlock" else "Lock") {
                        pages[currentPageIdx] = currentPage.copy(
                            strokes = currentPage.strokes.map { if (it.id == selStroke.id) it.copy(isLocked = !it.isLocked) else it }
                        )
                    }
                    PopupChip("Copy") { clipboardStroke = selStroke }
                    if (clipboardStroke != null) {
                        PopupChip("Paste") {
                            val pasted = clipboardStroke!!.copy(id = System.nanoTime(), points = clipboardStroke!!.points.map { it + Offset(40f, 40f) })
                            pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes + pasted)
                        }
                    }
                    PopupChip("Delete", isDanger = true) {
                        pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes.filterNot { it.id == selStroke.id })
                        selectedStrokeId = null
                    }
                }
            }
        }

        // Compact Floating Popovers above Dock
        if (activePopup != ActivePopup.NONE) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 92.dp)
                    .shadow(16.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(MsColors.DockSurface)
                    .border(1.dp, MsColors.DockBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                when (activePopup) {
                    ActivePopup.MENU -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PopupChip("480p PDF") { BoardExporter.exportCompressed480pPdfAndShare(context, pages.toList()); activePopup = ActivePopup.NONE }
                            PopupChip("HD PDF") { BoardExporter.exportAllPagesToPdfAndShare(context, pages.toList()); activePopup = ActivePopup.NONE }
                            PopupChip("Export PNG") { BoardExporter.exportPageToPngAndShare(context, currentPage); activePopup = ActivePopup.NONE }
                            PopupChip("Export PPTX") { PptxExporter.exportSlidesToPptxAndShare(context, pages.toList()); activePopup = ActivePopup.NONE }
                            PopupChip("Sync Cloud") {
                                scope.launch {
                                    val json = BoardRepository.serializePages(pages.toList())
                                    val res = cloudSync.syncPages(cloudUrlInput, json)
                                    syncStatusMsg = res.getOrElse { it.message ?: "Sync failed" }
                                }
                            }
                        }
                    }

                    ActivePopup.SETTINGS -> {
                        Column(modifier = Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Board & Backend Settings", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MsColors.InkDark)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BoardBackground.entries.forEach { bg ->
                                    PopupChip(bg.label, selected = currentPage.background == bg) {
                                        pages[currentPageIdx] = currentPage.copy(background = bg)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = cloudUrlInput,
                                onValueChange = { cloudUrlInput = it; BoardRepository.saveConfig(context, "cloud_sync_url", it) },
                                label = { Text("Cloud Sync REST Endpoint URL (Optional)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = classroomUrlInput,
                                onValueChange = { classroomUrlInput = it; BoardRepository.saveConfig(context, "classroom_api_url", it) },
                                label = { Text("Classroom Messaging API URL (Optional)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = geminiKeyInput,
                                onValueChange = { geminiKeyInput = it; BoardRepository.saveConfig(context, "gemini_api_key", it) },
                                label = { Text("Gemini API Key (gemini-3.5-flash-lite)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            syncStatusMsg?.let { Text(it, fontSize = 11.sp, color = MsColors.SelectBlue) }
                        }
                    }

                    ActivePopup.CONTROL -> {
                        ClassroomControlPanel(
                            repo = classroomRepo,
                            onExportAndSharePdf = { BoardExporter.exportCompressed480pPdfAndShare(context, pages.toList()) },
                            onClose = { activePopup = ActivePopup.NONE }
                        )
                    }

                    ActivePopup.PEN -> {
                        PenPopover(
                            penStyle = penStyle,
                            activeColor = activeColor,
                            recentColors = recentColors,
                            strokeWidth = strokeWidth,
                            opacity = penOpacity,
                            onPenStyleChange = { penStyle = it },
                            onColorChange = { c ->
                                activeColor = c
                                if (!recentColors.contains(c)) recentColors.add(0, c)
                            },
                            onWidthChange = { strokeWidth = it },
                            onOpacityChange = { penOpacity = it }
                        )
                    }

                    ActivePopup.ERASER -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EraserMode.entries.forEach { m ->
                                    PopupChip(m.label, selected = eraserMode == m) { eraserMode = m }
                                }
                                PopupChip("Clear Page", isDanger = true) { confirmClearPage = true }
                            }
                            if (confirmClearPage) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Confirm clear entire page?", fontSize = 12.sp, color = MsColors.DangerRed, fontWeight = FontWeight.Bold)
                                    PopupChip("Yes, Clear", isDanger = true) {
                                        pages[currentPageIdx] = currentPage.copy(strokes = emptyList(), textItems = emptyList(), models3D = emptyList(), images = emptyList())
                                        confirmClearPage = false
                                        activePopup = ActivePopup.NONE
                                    }
                                    PopupChip("Cancel") { confirmClearPage = false }
                                }
                            }
                        }
                    }

                    ActivePopup.SHAPES -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ShapeKind.entries.forEach { k ->
                                    PopupChip(k.label, selected = activeShapeKind == k) {
                                        activeShapeKind = k
                                        activePopup = ActivePopup.NONE
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PopupChip(if (shapeDashed) "Border: Dashed" else "Border: Solid", selected = shapeDashed) {
                                    shapeDashed = !shapeDashed
                                }
                            }
                        }
                    }

                    ActivePopup.MODEL_3D -> {
                        Column(modifier = Modifier.width(460.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = modelSearch,
                                onValueChange = { modelSearch = it },
                                label = { Text("Search 3D models (Heart, DNA, Atom, Solar...)", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Model3DCategory.entries.forEach { cat ->
                                    PopupChip(cat.label, selected = modelCategory == cat) { modelCategory = cat }
                                }
                            }
                            val filteredModels = Model3DKind.entries.filter {
                                (modelCategory == Model3DCategory.ALL || it.category == modelCategory) &&
                                    (modelSearch.isBlank() || it.label.contains(modelSearch, ignoreCase = true))
                            }
                            LazyColumn(modifier = Modifier.heightIn(max = 170.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(filteredModels) { m ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFF8FAFC))
                                            .clickable {
                                                pages[currentPageIdx] = currentPage.copy(
                                                    models3D = currentPage.models3D + Board3DObject(System.nanoTime(), m, Offset(640f, 340f))
                                                )
                                                activePopup = ActivePopup.NONE
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${m.label} (${m.category.label})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MsColors.InkDark)
                                        Text(m.summary, fontSize = 11.sp, color = MsColors.TextMuted)
                                    }
                                }
                            }
                        }
                    }

                    ActivePopup.GEOMETRY -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PopupChip("Ruler", selected = showRuler) { showRuler = !showRuler }
                            PopupChip("Protractor", selected = showProtractor) { showProtractor = !showProtractor }
                            PopupChip("Graph Paper", selected = currentPage.background == BoardBackground.GRAPH_PAPER) {
                                pages[currentPageIdx] = currentPage.copy(background = BoardBackground.GRAPH_PAPER)
                            }
                        }
                    }

                    ActivePopup.INSERT -> {
                        Column(modifier = Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PopupChip("Image") { imagePickerLauncher.launch("image/*") }
                            }
                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { noteInput = it },
                                label = { Text("Text Box / Sticky Note", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (noteInput.isNotBlank()) {
                                            pages[currentPageIdx] = currentPage.copy(
                                                textItems = currentPage.textItems + BoardTextItem(System.nanoTime(), noteInput.trim(), Offset(340f, 220f))
                                            )
                                            noteInput = ""
                                            activePopup = ActivePopup.NONE
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MsColors.SelectBlue)
                                ) { Text("Add Text", fontSize = 12.sp) }
                                Button(
                                    onClick = {
                                        if (noteInput.isNotBlank()) {
                                            pages[currentPageIdx] = currentPage.copy(
                                                textItems = currentPage.textItems + BoardTextItem(
                                                    System.nanoTime(), noteInput.trim(), Offset(340f, 220f), bgColor = Color(0xFFFEF08A)
                                                )
                                            )
                                            noteInput = ""
                                            activePopup = ActivePopup.NONE
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEAB308))
                                ) { Text("Sticky Note", fontSize = 12.sp, color = MsColors.InkDark) }
                            }
                        }
                    }

                    ActivePopup.MORE -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PopupChip("Split Mode", selected = splitMode) { splitMode = !splitMode }
                            PopupChip("Spotlight", selected = showSpotlight) { showSpotlight = !showSpotlight }
                            PopupChip("Curtain", selected = showCurtain) { showCurtain = !showCurtain }
                            PopupChip("Laser", selected = penStyle == PenStyle.LASER) {
                                activeTool = DockTool.PEN
                                penStyle = PenStyle.LASER
                                activePopup = ActivePopup.NONE
                            }
                        }
                    }

                    ActivePopup.PAGES -> {
                        Column(modifier = Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pages (${pages.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MsColors.InkDark)
                            LazyColumn(modifier = Modifier.heightIn(max = 180.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(pages.indices.toList()) { idx ->
                                    val p = pages[idx]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (idx == currentPageIdx) MsColors.SelectBlueBg else Color(0xFFF8FAFC))
                                            .clickable { currentPageIdx = idx; activePopup = ActivePopup.NONE }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${idx + 1}. ${p.title}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MsColors.InkDark)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Dup", fontSize = 11.sp, color = MsColors.SelectBlue, modifier = Modifier.clickable {
                                                pages.add(p.copy(id = pages.size + 1, title = "${p.title} Copy"))
                                            })
                                            if (pages.size > 1) {
                                                Text("Del", fontSize = 11.sp, color = MsColors.DangerRed, modifier = Modifier.clickable {
                                                    pages.removeAt(idx)
                                                    currentPageIdx = currentPageIdx.coerceAtMost(pages.lastIndex)
                                                })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ActivePopup.AI -> {
                        Column(modifier = Modifier.width(460.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("MsBoard AI Agent", fontWeight = FontWeight.Bold, color = MsColors.AiPurpleStart, fontSize = 14.sp)
                                PopupChip("New Chat") {
                                    aiMessages.clear()
                                    aiMessages.add(AgentMessage(1L, false, "New conversation started."))
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Newton's second law", "Pen color blue", "Create new page", "Insert 3D Atom", "Plot sin graph").forEach { cmd ->
                                    PopupChip(cmd) {
                                        aiMessages.add(AgentMessage(System.nanoTime(), true, cmd))
                                        aiMessages.add(MsBoardAgent.processCommand(cmd, agentActions))
                                    }
                                }
                            }
                            LazyColumn(modifier = Modifier.heightIn(max = 170.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(aiMessages) { msg ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (msg.isUser) MsColors.SelectBlueBg else Color(0xFFF5F3FF))
                                            .padding(8.dp)
                                    ) {
                                        Text(msg.text, fontSize = 12.sp, color = MsColors.InkDark)
                                        msg.toolExecuted?.let {
                                            Text("Tool: $it", fontSize = 10.sp, color = MsColors.AiPurpleStart, fontWeight = FontWeight.Bold)
                                        }
                                        msg.pendingAction?.let { act ->
                                            Spacer(modifier = Modifier.height(4.dp))
                                            PopupChip(msg.pendingConfirmationPrompt ?: "Confirm", isDanger = true) {
                                                val res = act()
                                                aiMessages.add(AgentMessage(System.nanoTime(), false, res, toolExecuted = "confirmed_action"))
                                            }
                                        }
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = aiInput,
                                    onValueChange = { aiInput = it },
                                    label = { Text("Command AI Agent...", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (aiInput.isNotBlank()) {
                                            val q = aiInput.trim()
                                            aiInput = ""
                                            aiMessages.add(AgentMessage(System.nanoTime(), true, q))
                                            scope.launch { aiMessages.add(AiToolRouter.runAgent(
                                                baseUrl = BoardRepository.loadConfig(context, "ai_base_url").ifBlank { AiToolRouter.DEFAULT_BASE_URL },
                                                modelId = BoardRepository.loadConfig(context, "ai_model_id").ifBlank { AiToolRouter.DEFAULT_MODEL_ID },
                                                apiKey = BoardRepository.loadConfig(context, "ai_api_key").ifBlank { geminiKeyInput },
                                                prompt = q,
                                                actions = agentActions
                                            )) }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MsColors.AiPurpleStart)
                                ) { Text("Send", fontSize = 12.sp) }
                            }
                        }
                    }

                    ActivePopup.NONE -> Unit
                }
            }
        }

        // Exact Reference Bottom Floating Toolbar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Menu | Settings | [Logo Control] | [Undo Redo]
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                DockSquareButton({ activePopup = if (activePopup == ActivePopup.MENU) ActivePopup.NONE else ActivePopup.MENU }) {
                    MenuIcon(MsColors.InkDark)
                }
                DockSquareButton({ activePopup = if (activePopup == ActivePopup.SETTINGS) ActivePopup.NONE else ActivePopup.SETTINGS }) {
                    SettingsIcon(MsColors.InkDark)
                }
                Row(
                    modifier = Modifier
                        .height(52.dp)
                        .shadow(8.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x22000000))
                        .clip(RoundedCornerShape(15.dp))
                        .background(MsColors.DockSurface)
                        .border(1.dp, MsColors.DockBorder, RoundedCornerShape(15.dp))
                        .clickable { activePopup = if (activePopup == ActivePopup.CONTROL) ActivePopup.NONE else ActivePopup.CONTROL }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.msboard_logo),
                        contentDescription = "MsBoard",
                        modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Text("Control", color = MsColors.InkDark, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier
                        .height(52.dp)
                        .shadow(8.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x22000000))
                        .clip(RoundedCornerShape(15.dp))
                        .background(MsColors.DockSurface)
                        .border(1.dp, MsColors.DockBorder, RoundedCornerShape(15.dp))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = currentPage.strokes.isNotEmpty()) {
                            val last = currentPage.strokes.last()
                            pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes.dropLast(1), redoStack = currentPage.redoStack + last)
                        },
                        contentAlignment = Alignment.Center
                    ) { UndoIcon(if (currentPage.strokes.isNotEmpty()) MsColors.InkDark else Color(0xFFCBD5E1)) }
                    Box(
                        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = currentPage.redoStack.isNotEmpty()) {
                            val restored = currentPage.redoStack.last()
                            pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes + restored, redoStack = currentPage.redoStack.dropLast(1))
                        },
                        contentAlignment = Alignment.Center
                    ) { RedoIcon(if (currentPage.redoStack.isNotEmpty()) MsColors.InkDark else Color(0xFFCBD5E1)) }
                }
            }

            // Center: 8-Tool Pill + Small Glowing Purple AI Icon
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .height(60.dp)
                        .shadow(12.dp, RoundedCornerShape(17.dp), ambientColor = Color(0x26000000))
                        .clip(RoundedCornerShape(17.dp))
                        .background(MsColors.DockSurface)
                        .border(1.dp, MsColors.DockBorder, RoundedCornerShape(17.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CenterToolButton("Select", activeTool == DockTool.SELECT, { activeTool = DockTool.SELECT; activePopup = ActivePopup.NONE }) { SelectCursorIcon(it) }
                    CenterToolButton("Pen", activeTool == DockTool.PEN, {
                        activeTool = DockTool.PEN
                        activePopup = if (activePopup == ActivePopup.PEN) ActivePopup.NONE else ActivePopup.PEN
                    }) { PenToolIcon(it) }
                    CenterToolButton("Eraser", activeTool == DockTool.ERASER, {
                        activeTool = DockTool.ERASER
                        activePopup = if (activePopup == ActivePopup.ERASER) ActivePopup.NONE else ActivePopup.ERASER
                    }) { EraserToolIcon(it) }
                    CenterToolButton("Shapes", activeTool == DockTool.SHAPES, {
                        activeTool = DockTool.SHAPES
                        activePopup = if (activePopup == ActivePopup.SHAPES) ActivePopup.NONE else ActivePopup.SHAPES
                    }) { ShapesToolIcon(it) }
                    CenterToolButton("3D Model", activeTool == DockTool.MODEL_3D, {
                        activeTool = DockTool.MODEL_3D
                        activePopup = if (activePopup == ActivePopup.MODEL_3D) ActivePopup.NONE else ActivePopup.MODEL_3D
                    }) { Cube3DIcon(it) }
                    CenterToolButton("Geometry", activeTool == DockTool.GEOMETRY, {
                        activeTool = DockTool.GEOMETRY
                        activePopup = if (activePopup == ActivePopup.GEOMETRY) ActivePopup.NONE else ActivePopup.GEOMETRY
                    }) { GeometryToolIcon(it) }
                    CenterToolButton("Insert", activeTool == DockTool.INSERT, {
                        activeTool = DockTool.INSERT
                        activePopup = if (activePopup == ActivePopup.INSERT) ActivePopup.NONE else ActivePopup.INSERT
                    }) { InsertPlusBoxIcon(it) }
                    CenterToolButton("More", activeTool == DockTool.MORE, {
                        activeTool = DockTool.MORE
                        activePopup = if (activePopup == ActivePopup.MORE) ActivePopup.NONE else ActivePopup.MORE
                    }) { MoreDotsIcon(it) }
                }

                // Small Glowing Purple AI Button (matching reference proportions)
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .shadow(18.dp, RoundedCornerShape(16.dp), ambientColor = MsColors.AiPurpleStart, spotColor = MsColors.AiPurpleEnd)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(MsColors.AiPurpleStart, MsColors.AiPurpleEnd)))
                        .clickable { activePopup = if (activePopup == ActivePopup.AI) ActivePopup.NONE else ActivePopup.AI },
                    contentAlignment = Alignment.Center
                ) {
                    AiChipIcon(Color.White)
                }
            }

            // Right: [< 1 / 1 >] [+]
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .height(52.dp)
                        .shadow(8.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x22000000))
                        .clip(RoundedCornerShape(15.dp))
                        .background(MsColors.DockSurface)
                        .border(1.dp, MsColors.DockBorder, RoundedCornerShape(15.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "<",
                        color = if (currentPageIdx > 0) MsColors.InkDark else Color(0xFFCBD5E1),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(enabled = currentPageIdx > 0) { currentPageIdx-- }.padding(6.dp)
                    )
                    Text(
                        text = "${currentPageIdx + 1} / ${pages.size}",
                        color = MsColors.InkDark,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { activePopup = if (activePopup == ActivePopup.PAGES) ActivePopup.NONE else ActivePopup.PAGES }
                    )
                    Text(
                        text = ">",
                        color = if (currentPageIdx < pages.lastIndex) MsColors.InkDark else Color(0xFFCBD5E1),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(enabled = currentPageIdx < pages.lastIndex) { currentPageIdx++ }.padding(6.dp)
                    )
                }
                DockSquareButton({
                    val newId = pages.size + 1
                    pages.add(BoardPage(id = newId, title = "Page $newId", background = currentPage.background))
                    currentPageIdx = pages.lastIndex
                }) {
                    Text("+", color = MsColors.InkDark, fontSize = 22.sp)
                }
            }
        }
    }
}

@Composable
private fun DockSquareButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .shadow(8.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x22000000))
            .clip(RoundedCornerShape(15.dp))
            .background(MsColors.DockSurface)
            .border(1.dp, MsColors.DockBorder, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun CenterToolButton(label: String, selected: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val tint = if (selected) MsColors.SelectBlue else MsColors.InkDark
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MsColors.SelectBlueBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(tint)
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = tint, fontSize = 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
private fun PopupChip(label: String, selected: Boolean = false, isDanger: Boolean = false, onClick: () -> Unit) {
    val bg = when {
        isDanger -> Color(0xFFFEE2E2)
        selected -> MsColors.SelectBlueBg
        else -> Color(0xFFF1F5F9)
    }
    val fg = when {
        isDanger -> MsColors.DangerRed
        selected -> MsColors.SelectBlue
        else -> MsColors.InkDark
    }
    Text(
        text = label,
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp)
    )
}
