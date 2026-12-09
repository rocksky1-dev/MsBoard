package com.rocksky.msboard.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import com.rocksky.msboard.model.PenInputMode
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.ui.components.BoardCanvas
import com.rocksky.msboard.ui.components.ClassroomControlPanel
import com.rocksky.msboard.ui.components.DraggableProtractorOverlay
import com.rocksky.msboard.ui.components.DraggableRulerOverlay
import com.rocksky.msboard.ui.components.DraggableSetSquareOverlay
import com.rocksky.msboard.ui.components.PenPopover
import com.rocksky.msboard.ui.components.ScreenCurtainOverlay
import com.rocksky.msboard.ui.components.FloatingCalculatorWidget
import com.rocksky.msboard.ui.components.FloatingTimerWidget
import com.rocksky.msboard.ui.components.HamburgerMenuPopup
import com.rocksky.msboard.ui.components.SettingsPopup
import com.rocksky.msboard.ui.components.InteractiveCompassOverlay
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
import com.rocksky.msboard.ui.icons.ExportDocIcon
import com.rocksky.msboard.ui.icons.RulerVectorIcon
import com.rocksky.msboard.ui.icons.ShapePreviewIcon
import com.rocksky.msboard.ui.icons.SplitVectorIcon
import com.rocksky.msboard.ui.icons.SpotlightVectorIcon
import com.rocksky.msboard.ui.icons.TrashVectorIcon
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
    var penInputMode by remember { mutableStateOf(PenInputMode.NORMAL) }
    var autoTextLang by remember { mutableStateOf("English") }
    var pendingShapeCandidate by remember { mutableStateOf<Pair<BoardStroke, List<Offset>>?>(null) }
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
    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var canvasPan by remember { mutableStateOf(Offset.Zero) }
    var showCompass by remember { mutableStateOf(false) }
    var showSetSquare by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var presentationMode by remember { mutableStateOf(false) }
    var menuStatusMsg by remember { mutableStateOf<String?>(null) }
    var palmEraserEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_palm_eraser") != "false") }
    var laserPointerEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_laser_pointer") == "true") }
    var touchLockEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_touch_lock") == "true") }
    var handwritingEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_handwriting") == "true") }
    var pressureEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_pressure") != "false") }
    var autoSaveEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_auto_save") != "false") }
    var settingsStatusNote by remember { mutableStateOf<String?>(null) }
    var showHandwritingConvertBar by remember { mutableStateOf(false) }
    var handwritingDraftText by remember { mutableStateOf("") }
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
    val pdfImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    val renderer = PdfRenderer(pfd)
                    val count = renderer.pageCount.coerceAtMost(20)
                    for (i in 0 until count) {
                        val p = renderer.openPage(i)
                        val bmp = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        p.close()
                        val newId = pages.size + 1
                        pages.add(BoardPage(id = newId, title = "PDF Slide ${i + 1}", backgroundBitmap = bmp))
                    }
                    renderer.close()
                    if (count > 0) currentPageIdx = pages.size - count
                }
            }
            activePopup = ActivePopup.NONE
        }
    }


    val openProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                val loaded = BoardRepository.deserializePages(json)
                if (loaded.isNotEmpty()) {
                    pages.clear()
                    pages.addAll(loaded)
                    currentPageIdx = 0
                    menuStatusMsg = "Project loaded (${loaded.size} pages)."
                    activePopup = ActivePopup.NONE
                } else {
                    menuStatusMsg = "Invalid or empty MSBoard project."
                }
            }.onFailure {
                menuStatusMsg = "Failed to open project: ${it.message}"
            }
        }
    }

    val saveProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val json = BoardRepository.serializePages(pages.toList())
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                BoardRepository.savePagesLocally(context, pages.toList())
                menuStatusMsg = "Project saved successfully."
            }.onFailure {
                menuStatusMsg = "Save failed: ${it.message}"
            }
        }
    }

    val universalImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: ""
            when {
                mime.startsWith("image/") -> {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val bmp = BitmapFactory.decodeStream(stream)
                            if (bmp != null) {
                                val cur = pages[currentPageIdx]
                                pages[currentPageIdx] = cur.copy(
                                    images = cur.images + BoardImageItem(System.nanoTime(), bmp, Offset(380f, 160f))
                                )
                                activePopup = ActivePopup.NONE
                            }
                        }
                    }.onFailure { menuStatusMsg = "Image import error: ${it.message}" }
                }
                mime == "application/pdf" -> {
                    runCatching {
                        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                            val renderer = PdfRenderer(pfd)
                            val count = renderer.pageCount.coerceAtMost(20)
                            for (i in 0 until count) {
                                val p = renderer.openPage(i)
                                val bmp = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                p.close()
                                val newId = pages.size + 1
                                pages.add(BoardPage(id = newId, title = "PDF Slide ${i + 1}", backgroundBitmap = bmp))
                            }
                            renderer.close()
                            if (count > 0) currentPageIdx = pages.size - count
                            activePopup = ActivePopup.NONE
                        }
                    }.onFailure { menuStatusMsg = "PDF import error: ${it.message}" }
                }
                else -> {
                    menuStatusMsg = "Unsupported file type ($mime). Use Image or PDF."
                }
            }
        }
    }

    val currentPage = pages[currentPageIdx.coerceIn(0, pages.lastIndex)]
    LaunchedEffect(currentPage, pages.size, autoSaveEnabled) {
        if (autoSaveEnabled) {
            BoardRepository.savePagesLocally(context, pages.toList())
        }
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF18181B))
            .padding(4.dp)
            .clip(RoundedCornerShape(10.dp))
    ) {
        val uiScale = (maxWidth.value / 1120f).coerceIn(0.60f, 1.15f)
        val sqSize = (50f * uiScale).dp
        val dockH = (56f * uiScale).dp
        val iconSz = (19f * uiScale).dp
        val labelSp = (9.5f * uiScale).sp
        BoardCanvas(
            page = currentPage,
            canvasZoom = canvasZoom,
            canvasPan = canvasPan,
            onTransformCanvas = { z, p ->
                canvasZoom = (canvasZoom * z).coerceIn(0.45f, 3.5f)
                canvasPan += p
            },
            activeTool = activeTool,
            penStyle = penStyle,
            penInputMode = penInputMode,
            activeColor = activeColor,
            strokeWidth = strokeWidth,
            penOpacity = penOpacity,
            eraserMode = eraserMode,
            activeShapeKind = activeShapeKind,
            shapeDashed = shapeDashed,
            splitMode = splitMode,
            palmEraserEnabled = palmEraserEnabled,
            touchLockEnabled = touchLockEnabled,
            pressureSensitivityEnabled = pressureEnabled,
            selectedStrokeId = selectedStrokeId,
            onSelectStroke = { selectedStrokeId = it },
            onMoveStroke = { id, delta ->
                pages[currentPageIdx] = currentPage.copy(
                    strokes = currentPage.strokes.map { s ->
                        if (s.id == id && !s.isLocked) s.copy(points = s.points.map { it + delta }) else s
                    }
                )
            },
            onShapeDetectedCandidate = { orig, recognizedPts -> pendingShapeCandidate = orig to recognizedPts },
            onAddStroke = { stroke ->
                pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes + stroke, redoStack = emptyList())
                if ((handwritingEnabled || penInputMode == PenInputMode.AUTO_TEXT) && activeTool == DockTool.PEN && stroke.penStyle != PenStyle.LASER) {
                    showHandwritingConvertBar = true
                }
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
        if (touchLockEnabled) {
            Text(
                text = "Touch Locked (Tap Settings to Unlock)",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xDD1D4ED8))
                    .clickable { activePopup = ActivePopup.SETTINGS }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        pendingShapeCandidate?.let { (origStroke, recognizedPts) ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp)
                    .shadow(10.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Shape detected. Convert?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MsColors.InkDark)
                PopupChip("Accept Shape", selected = true) {
                    pages[currentPageIdx] = currentPage.copy(
                        strokes = currentPage.strokes.map { if (it.id == origStroke.id) it.copy(points = recognizedPts) else it }
                    )
                    pendingShapeCandidate = null
                }
                PopupChip("Keep Sketch") {
                    pendingShapeCandidate = null
                }
            }
        }
        if ((handwritingEnabled || penInputMode == PenInputMode.AUTO_TEXT) && showHandwritingConvertBar) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 48.dp)
                    .shadow(10.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xF5FFFFFF))
                    .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = handwritingDraftText,
                    onValueChange = { handwritingDraftText = it },
                    label = { Text("Hindi/English Text", fontSize = 10.sp) },
                    singleLine = true,
                    modifier = Modifier.width(190.dp)
                )
                PopupChip("Convert (Keep Ink)") {
                    if (handwritingDraftText.isNotBlank()) {
                        pages[currentPageIdx] = currentPage.copy(
                            textItems = currentPage.textItems + BoardTextItem(System.nanoTime(), handwritingDraftText.trim(), Offset(240f, 180f))
                        )
                        handwritingDraftText = ""
                        showHandwritingConvertBar = false
                    }
                }
                PopupChip("Replace Last") {
                    if (handwritingDraftText.isNotBlank() && currentPage.strokes.isNotEmpty()) {
                        pages[currentPageIdx] = currentPage.copy(
                            strokes = currentPage.strokes.dropLast(1),
                            textItems = currentPage.textItems + BoardTextItem(System.nanoTime(), handwritingDraftText.trim(), Offset(240f, 180f))
                        )
                        handwritingDraftText = ""
                        showHandwritingConvertBar = false
                    }
                }
                Text("X", color = MsColors.DangerRed, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { showHandwritingConvertBar = false }.padding(4.dp))
            }
        }
        if (showSetSquare) DraggableSetSquareOverlay()
        if (showCompass) {
            InteractiveCompassOverlay(onDrawCircle = { center, rad ->
                val pts = (0..64).map { i ->
                    val a = (2.0 * Math.PI * i / 64.0).toFloat()
                    Offset(center.x + rad * kotlin.math.cos(a), center.y + rad * kotlin.math.sin(a))
                }
                pages[currentPageIdx] = currentPage.copy(
                    strokes = currentPage.strokes + BoardStroke(System.nanoTime(), pts, activeColor, strokeWidth)
                )
            })
        }
        if (showTimer) FloatingTimerWidget(onClose = { showTimer = false })
        if (showCalculator) {
            FloatingCalculatorWidget(
                onPinToBoard = { text ->
                    pages[currentPageIdx] = currentPage.copy(
                        textItems = currentPage.textItems + BoardTextItem(System.nanoTime(), text, Offset(320f, 220f), MsColors.SelectBlue, 20f, true)
                    )
                },
                onClose = { showCalculator = false }
            )
        }
        if (canvasZoom != 1f || canvasPan != Offset.Zero) {
            Text(
                text = "${(canvasZoom * 100).toInt()}% (Reset)",
                color = MsColors.SelectBlue,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .shadow(6.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xEBFFFFFF))
                    .border(1.dp, Color.White, RoundedCornerShape(12.dp))
                    .clickable { canvasZoom = 1f; canvasPan = Offset.Zero }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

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
                    PopupChip("Size +") {
                        val c = selStroke.points.firstOrNull() ?: Offset.Zero
                        pages[currentPageIdx] = currentPage.copy(
                            strokes = currentPage.strokes.map { s ->
                                if (s.id == selStroke.id) s.copy(points = s.points.map { Offset(c.x + (it.x - c.x) * 1.15f, c.y + (it.y - c.y) * 1.15f) }) else s
                            }
                        )
                    }
                    PopupChip("Size -") {
                        val c = selStroke.points.firstOrNull() ?: Offset.Zero
                        pages[currentPageIdx] = currentPage.copy(
                            strokes = currentPage.strokes.map { s ->
                                if (s.id == selStroke.id) s.copy(points = s.points.map { Offset(c.x + (it.x - c.x) * 0.85f, c.y + (it.y - c.y) * 0.85f) }) else s
                            }
                        )
                    }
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

        // Click-outside scrim when any popup is open
        if (activePopup != ActivePopup.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activePopup = ActivePopup.NONE }
            )
        }

        // Exact Bottom-Left Hamburger Menu Popup
        if (activePopup == ActivePopup.MENU) {
            HamburgerMenuPopup(
                hasExistingWork = pages.size > 1 || currentPage.strokes.isNotEmpty() || currentPage.textItems.isNotEmpty() || currentPage.models3D.isNotEmpty() || currentPage.images.isNotEmpty(),
                statusMessage = menuStatusMsg,
                onNewBoardConfirmed = {
                    pages.clear()
                    pages.add(BoardPage(id = 1))
                    currentPageIdx = 0
                    selectedStrokeId = null
                    canvasZoom = 1f
                    canvasPan = Offset.Zero
                },
                onOpenProject = { openProjectLauncher.launch(arrayOf("application/json", "*/*")) },
                onSaveProject = { saveProjectLauncher.launch("MsBoard_Project_${System.currentTimeMillis()}.msboard.json") },
                onImportFile = { universalImportLauncher.launch(arrayOf("image/*", "application/pdf")) },
                onExportPdfHd = { BoardExporter.exportAllPagesToPdfAndShare(context, pages.toList()) },
                onExportPdf480p = { BoardExporter.exportCompressed480pPdfAndShare(context, pages.toList()) },
                onExportPng = { BoardExporter.exportPageToPngAndShare(context, currentPage) },
                onExportPptx = { PptxExporter.exportSlidesToPptxAndShare(context, pages.toList()) },
                onApplyBackground = { bg -> pages[currentPageIdx] = currentPage.copy(background = bg) },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = (10f * uiScale).dp, bottom = (70f * uiScale).dp)
            )
        }

        // Exact Settings Popup directly above Settings gear button
        if (activePopup == ActivePopup.SETTINGS) {
            SettingsPopup(
                palmEraser = palmEraserEnabled,
                laserPointer = laserPointerEnabled,
                touchLock = touchLockEnabled,
                handwritingRecognition = handwritingEnabled,
                pressureSensitivity = pressureEnabled,
                autoSave = autoSaveEnabled,
                statusNote = settingsStatusNote,
                onTogglePalmEraser = { v ->
                    palmEraserEnabled = v
                    BoardRepository.saveConfig(context, "set_palm_eraser", v.toString())
                    settingsStatusNote = if (v) "Palm Eraser active (stylus protected)." else "Palm Eraser disabled."
                },
                onToggleLaserPointer = { v ->
                    laserPointerEnabled = v
                    BoardRepository.saveConfig(context, "set_laser_pointer", v.toString())
                    if (v) {
                        activeTool = DockTool.PEN
                        penStyle = PenStyle.LASER
                        settingsStatusNote = "Laser Pointer active (temporary)."
                    } else {
                        if (penStyle == PenStyle.LASER) penStyle = PenStyle.NORMAL
                        settingsStatusNote = "Laser Pointer off."
                    }
                },
                onToggleTouchLock = { v ->
                    touchLockEnabled = v
                    BoardRepository.saveConfig(context, "set_touch_lock", v.toString())
                    settingsStatusNote = if (v) "Canvas touch locked." else "Canvas touch unlocked."
                },
                onToggleHandwriting = { v ->
                    handwritingEnabled = v
                    BoardRepository.saveConfig(context, "set_handwriting", v.toString())
                    if (!v) showHandwritingConvertBar = false
                    settingsStatusNote = if (v) "Handwriting convert bar enabled." else "Normal handwriting mode."
                },
                onTogglePressure = { v ->
                    pressureEnabled = v
                    BoardRepository.saveConfig(context, "set_pressure", v.toString())
                    settingsStatusNote = if (v) "Stylus pressure sensitivity on." else "Fixed stroke width active."
                },
                onToggleAutoSave = { v ->
                    autoSaveEnabled = v
                    BoardRepository.saveConfig(context, "set_auto_save", v.toString())
                    if (v) BoardRepository.savePagesLocally(context, pages.toList())
                    settingsStatusNote = if (v) "Auto Save enabled." else "Auto Save paused (manual Save available)."
                },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = (54f * uiScale).dp, bottom = (70f * uiScale).dp)
            )
        }

        // Exact Control Panel directly above Control button
        if (activePopup == ActivePopup.CONTROL) {
            ClassroomControlPanel(
                repo = classroomRepo,
                onExportAndSharePdf = { BoardExporter.exportCompressed480pPdfAndShare(context, pages.toList()) },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = (96f * uiScale).dp, bottom = (70f * uiScale).dp)
            )
        }

        // Exact Pen Tool Popup above Pen button
        if (activePopup == ActivePopup.PEN) {
            PenPopover(
                penInputMode = penInputMode,
                activeColor = activeColor,
                strokeWidth = strokeWidth,
                autoTextLang = autoTextLang,
                onModeChange = { penInputMode = it },
                onColorChange = { c ->
                    activeColor = c
                    if (!recentColors.contains(c)) recentColors.add(0, c)
                },
                onWidthChange = { strokeWidth = it },
                onAutoTextLangChange = { autoTextLang = it },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (70f * uiScale).dp)
            )
        }

        // Other Compact Floating Popovers above Dock
        if (activePopup != ActivePopup.NONE && activePopup != ActivePopup.MENU && activePopup != ActivePopup.SETTINGS && activePopup != ActivePopup.CONTROL && activePopup != ActivePopup.PEN) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (74f * uiScale).dp)
                    .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x330F172A))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xDCF1F5F9))))
                    .border(1.2.dp, Brush.verticalGradient(listOf(Color.White, Color(0x66CBD5E1))), RoundedCornerShape(22.dp))
                    .padding(12.dp)
            ) {
                when (activePopup) {
                    ActivePopup.MENU, ActivePopup.SETTINGS, ActivePopup.CONTROL, ActivePopup.PEN -> Unit

                    ActivePopup.ERASER -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                EraserMode.entries.forEach { m ->
                                    PopupChip(m.label, selected = eraserMode == m) { eraserMode = m }
                                }
                                IconChip("Clear Page", isDanger = true, icon = { TrashVectorIcon(MsColors.DangerRed, 15.dp) }) { confirmClearPage = true }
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
                                ShapeKind.entries.forEachIndexed { sIdx, k ->
                                    IconChip(k.label, selected = activeShapeKind == k, icon = { ShapePreviewIcon(sIdx, if (activeShapeKind == k) MsColors.SelectBlue else MsColors.InkDark, 15.dp) }) {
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
                            IconChip("Ruler", selected = showRuler, icon = { RulerVectorIcon(if (showRuler) MsColors.SelectBlue else MsColors.InkDark, 15.dp) }) { showRuler = !showRuler }
                            PopupChip("Protractor", selected = showProtractor) { showProtractor = !showProtractor }
                            PopupChip("Compass", selected = showCompass) { showCompass = !showCompass }
                            PopupChip("Set Square", selected = showSetSquare) { showSetSquare = !showSetSquare }
                            PopupChip("Graph Paper", selected = currentPage.background == BoardBackground.GRAPH_PAPER) {
                                pages[currentPageIdx] = currentPage.copy(background = BoardBackground.GRAPH_PAPER)
                            }
                        }
                    }

                    ActivePopup.INSERT -> {
                        Column(modifier = Modifier.width(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PopupChip("Image") { imagePickerLauncher.launch("image/*") }
                                PopupChip("Import PDF") { pdfImportLauncher.launch(arrayOf("application/pdf")) }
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
                            IconChip("Split", selected = splitMode, icon = { SplitVectorIcon(if (splitMode) MsColors.SelectBlue else MsColors.InkDark, 15.dp) }) { splitMode = !splitMode }
                            IconChip("Spotlight", selected = showSpotlight, icon = { SpotlightVectorIcon(if (showSpotlight) MsColors.SelectBlue else MsColors.InkDark, 15.dp) }) { showSpotlight = !showSpotlight }
                            PopupChip("Timer", selected = showTimer) { showTimer = !showTimer; activePopup = ActivePopup.NONE }
                            PopupChip("Calc", selected = showCalculator) { showCalculator = !showCalculator; activePopup = ActivePopup.NONE }
                            PopupChip("Present") { presentationMode = true; activePopup = ActivePopup.NONE }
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

        if (presentationMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .shadow(14.dp, RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xEB0F172A))
                    .border(1.dp, Color(0x5538BDF8), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("< Prev", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = currentPageIdx > 0) { currentPageIdx-- })
                Text("${currentPageIdx + 1} / ${pages.size}", color = MsColors.LightBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("Next >", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = currentPageIdx < pages.lastIndex) { currentPageIdx++ })
                Text("Laser", color = if (penStyle == PenStyle.LASER) MsColors.DangerRed else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { activeTool = DockTool.PEN; penStyle = PenStyle.LASER })
                Text("Exit", color = MsColors.NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { presentationMode = false })
            }
        } else {
        // Auto-Sized iOS 27 Liquid Glass 3D Floating Toolbar
        val glassBrush = Brush.verticalGradient(listOf(Color(0xEBFFFFFF), Color(0xC9F1F5F9)))
        val glassBorder = Brush.verticalGradient(listOf(Color.White, Color(0x66CBD5E1)))

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = (10f * uiScale).dp, vertical = (10f * uiScale).dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Cluster
            Row(horizontalArrangement = Arrangement.spacedBy((5f * uiScale).dp), verticalAlignment = Alignment.CenterVertically) {
                val menuBg = if (activePopup == ActivePopup.MENU) Brush.verticalGradient(listOf(Color(0xFFE0EAFF), Color(0xFFC7D7FE))) else glassBrush
                GlassSquareBtn(sqSize, menuBg, glassBorder, { menuStatusMsg = null; activePopup = if (activePopup == ActivePopup.MENU) ActivePopup.NONE else ActivePopup.MENU }) {
                    MenuIcon(if (activePopup == ActivePopup.MENU) MsColors.SelectBlue else MsColors.InkDark, iconSz)
                }
                val setBg = if (activePopup == ActivePopup.SETTINGS) Brush.verticalGradient(listOf(Color(0xFFE0EAFF), Color(0xFFC7D7FE))) else glassBrush
                GlassSquareBtn(sqSize, setBg, glassBorder, { settingsStatusNote = null; activePopup = if (activePopup == ActivePopup.SETTINGS) ActivePopup.NONE else ActivePopup.SETTINGS }) {
                    SettingsIcon(if (activePopup == ActivePopup.SETTINGS) MsColors.SelectBlue else MsColors.InkDark, iconSz)
                }
                Row(
                    modifier = Modifier
                        .height(sqSize)
                        .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x28000000))
                        .clip(RoundedCornerShape(14.dp))
                        .background(glassBrush)
                        .border(1.dp, glassBorder, RoundedCornerShape(14.dp))
                        .clickable { activePopup = if (activePopup == ActivePopup.CONTROL) ActivePopup.NONE else ActivePopup.CONTROL }
                        .padding(horizontal = (8f * uiScale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((5f * uiScale).dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.msboard_logo),
                        contentDescription = "MsBoard",
                        modifier = Modifier.size((28f * uiScale).dp).clip(RoundedCornerShape(7.dp))
                    )
                    Text("Control", color = MsColors.InkDark, fontSize = (12f * uiScale).sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier
                        .height(sqSize)
                        .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x28000000))
                        .clip(RoundedCornerShape(14.dp))
                        .background(glassBrush)
                        .border(1.dp, glassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = (2f * uiScale).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size((36f * uiScale).dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = currentPage.strokes.isNotEmpty()) {
                            val last = currentPage.strokes.last()
                            pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes.dropLast(1), redoStack = currentPage.redoStack + last)
                        },
                        contentAlignment = Alignment.Center
                    ) { UndoIcon(if (currentPage.strokes.isNotEmpty()) MsColors.InkDark else Color(0xFFCBD5E1), iconSz) }
                    Box(
                        modifier = Modifier.size((36f * uiScale).dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = currentPage.redoStack.isNotEmpty()) {
                            val restored = currentPage.redoStack.last()
                            pages[currentPageIdx] = currentPage.copy(strokes = currentPage.strokes + restored, redoStack = currentPage.redoStack.dropLast(1))
                        },
                        contentAlignment = Alignment.Center
                    ) { RedoIcon(if (currentPage.redoStack.isNotEmpty()) MsColors.InkDark else Color(0xFFCBD5E1), iconSz) }
                }
            }

            // Center Cluster: 8-Tool Glass Pill + Small Glowing Purple AI Icon
            Row(horizontalArrangement = Arrangement.spacedBy((6f * uiScale).dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .height(dockH)
                        .shadow(14.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x2E000000))
                        .clip(RoundedCornerShape(16.dp))
                        .background(glassBrush)
                        .border(1.dp, glassBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = (4f * uiScale).dp, vertical = (3f * uiScale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((1f * uiScale).dp)
                ) {
                    ScaledToolBtn("Select", activeTool == DockTool.SELECT, uiScale, labelSp, { activeTool = DockTool.SELECT; activePopup = ActivePopup.NONE }) { SelectCursorIcon(it, iconSz) }
                    ScaledToolBtn("Pen", activeTool == DockTool.PEN, uiScale, labelSp, {
                        activeTool = DockTool.PEN
                        activePopup = if (activePopup == ActivePopup.PEN) ActivePopup.NONE else ActivePopup.PEN
                    }) { PenToolIcon(it, iconSz) }
                    ScaledToolBtn("Eraser", activeTool == DockTool.ERASER, uiScale, labelSp, {
                        activeTool = DockTool.ERASER
                        activePopup = if (activePopup == ActivePopup.ERASER) ActivePopup.NONE else ActivePopup.ERASER
                    }) { EraserToolIcon(it, iconSz) }
                    ScaledToolBtn("Shapes", activeTool == DockTool.SHAPES, uiScale, labelSp, {
                        activeTool = DockTool.SHAPES
                        activePopup = if (activePopup == ActivePopup.SHAPES) ActivePopup.NONE else ActivePopup.SHAPES
                    }) { ShapesToolIcon(it, iconSz) }
                    ScaledToolBtn("3D Model", activeTool == DockTool.MODEL_3D, uiScale, labelSp, {
                        activeTool = DockTool.MODEL_3D
                        activePopup = if (activePopup == ActivePopup.MODEL_3D) ActivePopup.NONE else ActivePopup.MODEL_3D
                    }) { Cube3DIcon(it, iconSz) }
                    ScaledToolBtn("Geometry", activeTool == DockTool.GEOMETRY, uiScale, labelSp, {
                        activeTool = DockTool.GEOMETRY
                        activePopup = if (activePopup == ActivePopup.GEOMETRY) ActivePopup.NONE else ActivePopup.GEOMETRY
                    }) { GeometryToolIcon(it, iconSz) }
                    ScaledToolBtn("Insert", activeTool == DockTool.INSERT, uiScale, labelSp, {
                        activeTool = DockTool.INSERT
                        activePopup = if (activePopup == ActivePopup.INSERT) ActivePopup.NONE else ActivePopup.INSERT
                    }) { InsertPlusBoxIcon(it, iconSz) }
                    ScaledToolBtn("More", activeTool == DockTool.MORE, uiScale, labelSp, {
                        activeTool = DockTool.MORE
                        activePopup = if (activePopup == ActivePopup.MORE) ActivePopup.NONE else ActivePopup.MORE
                    }) { MoreDotsIcon(it, iconSz) }
                }

                // Small Glowing Purple AI Icon
                Box(
                    modifier = Modifier
                        .size(sqSize)
                        .shadow(18.dp, RoundedCornerShape(15.dp), ambientColor = MsColors.AiPurpleStart, spotColor = MsColors.AiPurpleEnd)
                        .clip(RoundedCornerShape(15.dp))
                        .background(Brush.linearGradient(listOf(MsColors.AiPurpleStart, MsColors.AiPurpleEnd)))
                        .border(1.dp, Color(0x88FFFFFF), RoundedCornerShape(15.dp))
                        .clickable { activePopup = if (activePopup == ActivePopup.AI) ActivePopup.NONE else ActivePopup.AI },
                    contentAlignment = Alignment.Center
                ) {
                    AiChipIcon(Color.White, (23f * uiScale).dp)
                }
            }

            // Right Cluster: [< 1 / 1 >] [+] (Always visible on Phone & Smartboard!)
            Row(horizontalArrangement = Arrangement.spacedBy((5f * uiScale).dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .height(sqSize)
                        .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x28000000))
                        .clip(RoundedCornerShape(14.dp))
                        .background(glassBrush)
                        .border(1.dp, glassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = (6f * uiScale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((4f * uiScale).dp)
                ) {
                    Text(
                        text = "<",
                        color = if (currentPageIdx > 0) MsColors.InkDark else Color(0xFFCBD5E1),
                        fontSize = (15f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(enabled = currentPageIdx > 0) { currentPageIdx-- }.padding(4.dp)
                    )
                    Text(
                        text = "${currentPageIdx + 1}/${pages.size}",
                        color = MsColors.InkDark,
                        fontSize = (12f * uiScale).sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { activePopup = if (activePopup == ActivePopup.PAGES) ActivePopup.NONE else ActivePopup.PAGES }
                    )
                    Text(
                        text = ">",
                        color = if (currentPageIdx < pages.lastIndex) MsColors.InkDark else Color(0xFFCBD5E1),
                        fontSize = (15f * uiScale).sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(enabled = currentPageIdx < pages.lastIndex) { currentPageIdx++ }.padding(4.dp)
                    )
                }
                GlassSquareBtn(sqSize, glassBrush, glassBorder, {
                    val newId = pages.size + 1
                    pages.add(BoardPage(id = newId, title = "Page $newId", background = currentPage.background))
                    currentPageIdx = pages.lastIndex
                }) {
                    Text("+", color = MsColors.InkDark, fontSize = (20f * uiScale).sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        }
    }
}

@Composable
private fun GlassSquareBtn(sizeDp: androidx.compose.ui.unit.Dp, bg: Brush, borderBrush: Brush, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(sizeDp)
            .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x28000000))
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderBrush, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun ScaledToolBtn(
    label: String,
    selected: Boolean,
    uiScale: Float,
    labelSp: androidx.compose.ui.unit.TextUnit,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val tint = if (selected) MsColors.SelectBlue else MsColors.InkDark
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) Brush.verticalGradient(listOf(Color(0xFFEFF6FF), Color(0xFFDBEAFE))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
            .clickable(onClick = onClick)
            .padding(horizontal = (7f * uiScale).dp, vertical = (4f * uiScale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(tint)
        Spacer(modifier = Modifier.height(1.dp))
        Text(label, color = tint, fontSize = labelSp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}

@Composable
private fun IconChip(
    label: String,
    selected: Boolean = false,
    isDanger: Boolean = false,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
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
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, if (selected) MsColors.SelectBlue.copy(alpha = 0.4f) else Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        icon()
        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
