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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import android.provider.OpenableColumns
import com.rocksky.msboard.utils.PptxImporter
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
import com.rocksky.msboard.data.SketchfabModelResult
import com.rocksky.msboard.data.SketchfabRepository
import com.rocksky.msboard.model.Board3DObject
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardImageItem
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardSketchfabModel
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
import com.rocksky.msboard.ui.components.ClassroomPickerWidget
import com.rocksky.msboard.ui.components.FloatingCalculatorWidget
import com.rocksky.msboard.ui.components.FloatingTimerWidget
import com.rocksky.msboard.ui.components.FunctionPlotterWidget
import com.rocksky.msboard.ui.components.TeamScoreboardWidget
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
import com.rocksky.msboard.ui.icons.CalcIcon
import com.rocksky.msboard.ui.icons.CloseXIcon
import com.rocksky.msboard.ui.icons.CompassToolIcon
import com.rocksky.msboard.ui.icons.CopyIcon
import com.rocksky.msboard.ui.icons.CurtainIcon
import com.rocksky.msboard.ui.icons.DuplicateIcon
import com.rocksky.msboard.ui.icons.FormulaIcon
import com.rocksky.msboard.ui.icons.FunctionGraphIcon
import com.rocksky.msboard.ui.icons.GridPaperIcon
import com.rocksky.msboard.ui.icons.ImageFrameIcon
import com.rocksky.msboard.ui.icons.LaserPointerIcon
import com.rocksky.msboard.ui.icons.LockStateIcon
import com.rocksky.msboard.ui.icons.MindMapIcon
import com.rocksky.msboard.ui.icons.PasteIcon
import com.rocksky.msboard.ui.icons.PdfDocIcon
import com.rocksky.msboard.ui.icons.PickerWheelIcon
import com.rocksky.msboard.ui.icons.PresentPlayIcon
import com.rocksky.msboard.ui.icons.ProtractorIcon
import com.rocksky.msboard.ui.icons.RecolorPaletteIcon
import com.rocksky.msboard.ui.icons.ScoreboardIcon
import com.rocksky.msboard.ui.icons.SetSquareIcon
import com.rocksky.msboard.ui.icons.SizeMinusIcon
import com.rocksky.msboard.ui.icons.SizePlusIcon
import com.rocksky.msboard.ui.icons.TimerClockIcon
import com.rocksky.msboard.ui.icons.UndoIcon
import com.rocksky.msboard.ui.theme.MsColors
import com.rocksky.msboard.utils.BoardExporter
import com.rocksky.msboard.utils.PptxExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    val savedSessionPages = remember {
        BoardRepository.loadPagesLocally(context)?.takeIf { list ->
            list.size > 1 || list.any { it.strokes.isNotEmpty() || it.textItems.isNotEmpty() || it.images.isNotEmpty() || it.sketchfabModels.isNotEmpty() }
        }
    }
    var showRestoreSavedDialog by remember { mutableStateOf(savedSessionPages != null) }
    val pages = remember {
        mutableStateListOf(BoardPage(id = 1))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                if (!showRestoreSavedDialog) {
                    BoardRepository.savePagesLocally(context, pages.toList())
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
    var showPlotter by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showScoreboard by remember { mutableStateOf(false) }
    var presentationMode by remember { mutableStateOf(false) }
    var stickyBgColor by remember { mutableStateOf(Color(0xFFFEF08A)) }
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

    // Sketchfab 3D Library state
    var modelSearch by remember { mutableStateOf("human heart anatomy") }
    var sketchfabResults by remember { mutableStateOf<List<SketchfabModelResult>>(emptyList()) }
    var sketchfabLoading by remember { mutableStateOf(false) }
    var sketchfabError by remember { mutableStateOf<String?>(null) }

    // Settings inputs
    var cloudUrlInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "cloud_sync_url")) }
    var geminiKeyInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "gemini_api_key")) }
    var aiApiKey by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "ai_api_key").ifBlank { BoardRepository.loadConfig(context, "gemini_api_key") }
        )
    }
    var aiModelId by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "ai_model_id").ifBlank { AiToolRouter.DEFAULT_MODEL_ID }
        )
    }
    var aiLoading by remember { mutableStateOf(false) }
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
            val mime = (context.contentResolver.getType(uri) ?: "").lowercase()
            val fileName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else ""
                } ?: ""
            }.getOrDefault("").lowercase()

            when {
                mime.startsWith("image/") || fileName.endsWith(".png") || fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") || fileName.endsWith(".webp") -> {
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
                mime == "application/pdf" || fileName.endsWith(".pdf") -> {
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
                mime.contains("presentation") || fileName.endsWith(".pptx") -> {
                    runCatching {
                        val imported = PptxImporter.importPptxFromUri(context, uri, pages.size + 1)
                        if (imported.isNotEmpty()) {
                            pages.addAll(imported)
                            currentPageIdx = pages.size - imported.size
                            activePopup = ActivePopup.NONE
                        } else {
                            menuStatusMsg = "No slides found in PPTX."
                        }
                    }.onFailure { menuStatusMsg = "PPTX import error: ${it.message}" }
                }
                mime.startsWith("text/") || fileName.endsWith(".txt") -> {
                    runCatching {
                        val textData = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()?.take(1200) ?: ""
                        if (textData.isNotBlank()) {
                            val cur = pages[currentPageIdx]
                            pages[currentPageIdx] = cur.copy(
                                textItems = cur.textItems + BoardTextItem(System.nanoTime(), textData, Offset(180f, 140f))
                            )
                            activePopup = ActivePopup.NONE
                        }
                    }.onFailure { menuStatusMsg = "Text import error: ${it.message}" }
                }
                mime == "application/json" || fileName.endsWith(".json") -> {
                    runCatching {
                        val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                        val loaded = BoardRepository.deserializePages(json)
                        if (loaded.isNotEmpty()) {
                            pages.clear()
                            pages.addAll(loaded)
                            currentPageIdx = 0
                            activePopup = ActivePopup.NONE
                        }
                    }.onFailure { menuStatusMsg = "JSON import error: ${it.message}" }
                }
                else -> {
                    menuStatusMsg = "Unsupported format ($fileName). Supports PDF, PPTX, PNG/JPG, TXT, JSON."
                }
            }
        }
    }

    val currentPage = pages[currentPageIdx.coerceIn(0, pages.lastIndex)]
    LaunchedEffect(currentPage, pages.size, autoSaveEnabled, showRestoreSavedDialog) {
        if (autoSaveEnabled && !showRestoreSavedDialog) {
            delay(1000L)
            val snapshot = pages.toList()
            withContext(Dispatchers.IO) {
                BoardRepository.savePagesLocally(context, snapshot)
            }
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
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    strokes = cur.strokes.map { s ->
                        if (s.id == id && !s.isLocked) s.copy(points = s.points.map { it + delta }) else s
                    }
                )
            },
            onScaleStroke = { id, factor ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    strokes = cur.strokes.map { s ->
                        if (s.id == id && !s.isLocked && s.points.isNotEmpty()) {
                            val minX = s.points.minOf { it.x }
                            val maxX = s.points.maxOf { it.x }
                            val minY = s.points.minOf { it.y }
                            val maxY = s.points.maxOf { it.y }
                            val cx = (minX + maxX) / 2f
                            val cy = (minY + maxY) / 2f
                            s.copy(points = s.points.map { Offset(cx + (it.x - cx) * factor, cy + (it.y - cy) * factor) })
                        } else s
                    }
                )
            },
            onShapeDetectedCandidate = { orig, recognizedPts -> pendingShapeCandidate = orig to recognizedPts },
            onAddStroke = { stroke ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(strokes = cur.strokes + stroke, redoStack = emptyList())
                if ((handwritingEnabled || penInputMode == PenInputMode.AUTO_TEXT) && activeTool == DockTool.PEN && stroke.penStyle != PenStyle.LASER) {
                    showHandwritingConvertBar = true
                }
            },
            onEraseAt = { pt, radius ->
                val cur = pages[currentPageIdx]
                val filtered = cur.strokes.filterNot { stroke ->
                    !stroke.isLocked && stroke.points.any { p -> hypot(p.x - pt.x, p.y - pt.y) <= radius }
                }
                val filtered3D = cur.models3D.filterNot { m ->
                    !m.isLocked && hypot(m.center.x - pt.x, m.center.y - pt.y) <= radius + 40f
                }
                if (filtered.size != cur.strokes.size || filtered3D.size != cur.models3D.size) {
                    pages[currentPageIdx] = cur.copy(strokes = filtered, models3D = filtered3D)
                }
            },
            onExpireLasers = { now ->
                val cur = pages[currentPageIdx]
                val activeOnly = cur.strokes.filter { it.penStyle != PenStyle.LASER || (now - it.createdAtMs) < 2200L }
                if (activeOnly.size != cur.strokes.size) {
                    pages[currentPageIdx] = cur.copy(strokes = activeOnly)
                }
            },
            onMoveSketchfab = { id, delta ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    sketchfabModels = cur.sketchfabModels.map { m ->
                        if (m.id == id && !m.isLocked) m.copy(position = m.position + delta) else m
                    }
                )
            },
            onResizeSketchfab = { id, deltaDp ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    sketchfabModels = cur.sketchfabModels.map { m ->
                        if (m.id == id && !m.isLocked) {
                            m.copy(
                                widthDp = (m.widthDp + deltaDp).coerceIn(240f, 760f),
                                heightDp = (m.heightDp + deltaDp * 0.66f).coerceIn(170f, 520f)
                            )
                        } else m
                    }
                )
            },
            onToggleLockSketchfab = { id ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    sketchfabModels = cur.sketchfabModels.map { m ->
                        if (m.id == id) m.copy(isLocked = !m.isLocked) else m
                    }
                )
            },
            onDeleteSketchfab = { id ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    sketchfabModels = cur.sketchfabModels.filterNot { it.id == id }
                )
            },
            onMoveText = { id, delta ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    textItems = cur.textItems.map { t ->
                        if (t.id == id && !t.isLocked) t.copy(position = t.position + delta) else t
                    }
                )
            },
            onDeleteText = { id ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(textItems = cur.textItems.filterNot { it.id == id })
            },
            onMoveImage = { id, delta ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    images = cur.images.map { img ->
                        if (img.id == id && !img.isLocked) img.copy(position = img.position + delta) else img
                    }
                )
            }
        )

        if (showSpotlight) SpotlightOverlay()
        if (showCurtain) ScreenCurtainOverlay()
        if (showRuler) {
            DraggableRulerOverlay(onDrawLine = { p1, p2 ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    strokes = cur.strokes + BoardStroke(System.nanoTime(), listOf(p1, p2), activeColor, strokeWidth)
                )
            })
        }
        if (showProtractor) {
            DraggableProtractorOverlay(onStampAngle = { origin, deg, len ->
                val cur = pages[currentPageIdx]
                val rad = Math.toRadians(deg.toDouble())
                val pBase = Offset(origin.x - len, origin.y)
                val pRay = Offset((origin.x - len * kotlin.math.cos(rad)).toFloat(), (origin.y - len * kotlin.math.sin(rad)).toFloat())
                pages[currentPageIdx] = cur.copy(
                    strokes = cur.strokes + BoardStroke(System.nanoTime(), listOf(pBase, origin, pRay), activeColor, strokeWidth),
                    textItems = cur.textItems + BoardTextItem(System.nanoTime(), "${deg.toInt()}°", Offset(origin.x - 40f, origin.y - 36f), activeColor, 16f, true)
                )
            })
        }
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
        if (showSetSquare) {
            DraggableSetSquareOverlay(onStampTriangle = { pts ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    strokes = cur.strokes + BoardStroke(System.nanoTime(), pts, activeColor, strokeWidth)
                )
            })
        }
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
                    val cur = pages[currentPageIdx]
                    pages[currentPageIdx] = cur.copy(
                        textItems = cur.textItems + BoardTextItem(System.nanoTime(), text, Offset(320f, 220f), MsColors.SelectBlue, 20f, true)
                    )
                },
                onClose = { showCalculator = false }
            )
        }
        if (showPlotter) {
            FunctionPlotterWidget(
                onPlotToBoard = { label, pts ->
                    val cur = pages[currentPageIdx]
                    val axes = com.rocksky.msboard.utils.ShapeUtils.buildShapePoints(ShapeKind.COORDINATE_AXES, Offset(380f, 190f), Offset(900f, 490f))
                    pages[currentPageIdx] = cur.copy(
                        strokes = cur.strokes +
                            BoardStroke(System.nanoTime(), axes, Color(0xFF64748B), 2.5f) +
                            BoardStroke(System.nanoTime() + 1, pts, activeColor, 4.5f),
                        textItems = cur.textItems + BoardTextItem(System.nanoTime() + 2, label, Offset(660f, 195f), activeColor, 16f, true)
                    )
                },
                onClose = { showPlotter = false }
            )
        }
        if (showPicker) {
            ClassroomPickerWidget(
                studentNames = emptyList(),
                onPinWinner = { winner ->
                    val cur = pages[currentPageIdx]
                    pages[currentPageIdx] = cur.copy(
                        textItems = cur.textItems + BoardTextItem(System.nanoTime(), winner, Offset(360f, 180f), MsColors.InkDark, 20f, true, bgColor = Color(0xFFDCFCE7))
                    )
                },
                onClose = { showPicker = false }
            )
        }
        if (showScoreboard) {
            TeamScoreboardWidget(onClose = { showScoreboard = false })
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
                        .shadow(14.dp, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8F1F5F9))))
                        .border(1.2.dp, Color(0xFFDCE6F7), RoundedCornerShape(16.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBtnChip(onClick = {
                        val c = selStroke.points.firstOrNull() ?: Offset.Zero
                        val cur = pages[currentPageIdx]
                        pages[currentPageIdx] = cur.copy(
                            strokes = cur.strokes.map { s ->
                                if (s.id == selStroke.id) s.copy(points = s.points.map { Offset(c.x + (it.x - c.x) * 1.15f, c.y + (it.y - c.y) * 1.15f) }) else s
                            }
                        )
                    }) { SizePlusIcon(MsColors.InkDark, 17.dp) }
                    IconBtnChip(onClick = {
                        val c = selStroke.points.firstOrNull() ?: Offset.Zero
                        val cur = pages[currentPageIdx]
                        pages[currentPageIdx] = cur.copy(
                            strokes = cur.strokes.map { s ->
                                if (s.id == selStroke.id) s.copy(points = s.points.map { Offset(c.x + (it.x - c.x) * 0.85f, c.y + (it.y - c.y) * 0.85f) }) else s
                            }
                        )
                    }) { SizeMinusIcon(MsColors.InkDark, 17.dp) }
                    IconBtnChip(onClick = {
                        val copy = selStroke.copy(id = System.nanoTime(), points = selStroke.points.map { it + Offset(32f, 32f) })
                        val cur = pages[currentPageIdx]
                        pages[currentPageIdx] = cur.copy(strokes = cur.strokes + copy)
                        selectedStrokeId = copy.id
                    }) { DuplicateIcon(MsColors.InkDark, 17.dp) }
                    IconBtnChip(selected = selStroke.isLocked, onClick = {
                        val cur = pages[currentPageIdx]
                        pages[currentPageIdx] = cur.copy(
                            strokes = cur.strokes.map { if (it.id == selStroke.id) it.copy(isLocked = !it.isLocked) else it }
                        )
                    }) { LockStateIcon(selStroke.isLocked, if (selStroke.isLocked) MsColors.SelectBlue else MsColors.InkDark, 17.dp) }
                    IconBtnChip(onClick = {
                        val cur = pages[currentPageIdx]
                        pages[currentPageIdx] = cur.copy(
                            strokes = cur.strokes.map { if (it.id == selStroke.id) it.copy(color = activeColor) else it }
                        )
                    }) { RecolorPaletteIcon(activeColor, 17.dp) }
                    IconBtnChip(onClick = { clipboardStroke = selStroke }) { CopyIcon(MsColors.InkDark, 17.dp) }
                    if (clipboardStroke != null) {
                        IconBtnChip(onClick = {
                            val pasted = clipboardStroke!!.copy(id = System.nanoTime(), points = clipboardStroke!!.points.map { it + Offset(40f, 40f) })
                            val cur = pages[currentPageIdx]
                            pages[currentPageIdx] = cur.copy(strokes = cur.strokes + pasted)
                        }) { PasteIcon(MsColors.SelectBlue, 17.dp) }
                    }
                    IconBtnChip(isDanger = true, onClick = {
                        val cur = pages[currentPageIdx]
                        pages[currentPageIdx] = cur.copy(strokes = cur.strokes.filterNot { it.id == selStroke.id })
                        selectedStrokeId = null
                    }) { TrashVectorIcon(MsColors.DangerRed, 17.dp) }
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
                onImportFile = { universalImportLauncher.launch(arrayOf("*/*")) },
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
                apiKey = aiApiKey,
                modelId = aiModelId,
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
                onSaveApiConfig = { newKey, newModel ->
                    aiApiKey = newKey
                    aiModelId = newModel.ifBlank { AiToolRouter.DEFAULT_MODEL_ID }
                    BoardRepository.saveConfig(context, "ai_api_key", aiApiKey)
                    BoardRepository.saveConfig(context, "ai_model_id", aiModelId)
                    settingsStatusNote = if (aiApiKey.isNotBlank()) "AI API Key & Model saved." else "API Key cleared."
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
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                EraserMode.entries.forEachIndexed { idx, m ->
                                    val dotDp = (8 + idx * 4).dp
                                    IconBtnChip(selected = eraserMode == m, onClick = { eraserMode = m; activePopup = ActivePopup.NONE }) {
                                        Box(
                                            modifier = Modifier
                                                .size(dotDp)
                                                .clip(RoundedCornerShape(50))
                                                .background(if (eraserMode == m) MsColors.SelectBlue else MsColors.InkDark)
                                        )
                                    }
                                }
                                IconBtnChip(isDanger = true, onClick = { confirmClearPage = true }) { TrashVectorIcon(MsColors.DangerRed, 17.dp) }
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
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            ShapeKind.entries.forEachIndexed { sIdx, k ->
                                IconBtnChip(selected = activeShapeKind == k, onClick = {
                                    activeShapeKind = k
                                    activePopup = ActivePopup.NONE
                                }) {
                                    ShapePreviewIcon(sIdx, if (activeShapeKind == k) MsColors.SelectBlue else MsColors.InkDark, 18.dp)
                                }
                            }
                            IconBtnChip(selected = shapeDashed, onClick = { shapeDashed = !shapeDashed }) {
                                Text(if (shapeDashed) "- -" else "—", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (shapeDashed) MsColors.SelectBlue else MsColors.InkDark)
                            }
                        }
                    }

                    ActivePopup.MODEL_3D -> {
                        LaunchedEffect(Unit) {
                            if (sketchfabResults.isEmpty() && !sketchfabLoading) {
                                sketchfabLoading = true
                                sketchfabError = null
                                SketchfabRepository.searchModels(modelSearch).fold(
                                    onSuccess = { sketchfabResults = it },
                                    onFailure = { sketchfabError = it.message ?: "Network error" }
                                )
                                sketchfabLoading = false
                            }
                        }
                        Column(modifier = Modifier.width(500.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Sketchfab Real 3D Models", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MsColors.InkDark)
                                Text("WebGL Interactive", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = modelSearch,
                                    onValueChange = { modelSearch = it },
                                    label = { Text("Search Sketchfab (Heart, DNA, Solar System...)", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            sketchfabLoading = true
                                            sketchfabError = null
                                            SketchfabRepository.searchModels(modelSearch).fold(
                                                onSuccess = { sketchfabResults = it },
                                                onFailure = { sketchfabError = it.message ?: "Network error" }
                                            )
                                            sketchfabLoading = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MsColors.SelectBlue)
                                ) { Text("Search", fontSize = 11.sp) }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("human heart", "dna helix", "solar system", "atom", "volcano", "plant cell", "electric motor", "earth globe", "brain", "geometry").forEach { topic ->
                                    PopupChip(topic.replaceFirstChar { it.uppercase() }, selected = modelSearch.equals(topic, true)) {
                                        modelSearch = topic
                                        scope.launch {
                                            sketchfabLoading = true
                                            sketchfabError = null
                                            SketchfabRepository.searchModels(topic).fold(
                                                onSuccess = { sketchfabResults = it },
                                                onFailure = { sketchfabError = it.message ?: "Network error" }
                                            )
                                            sketchfabLoading = false
                                        }
                                    }
                                }
                            }
                            if (sketchfabLoading) {
                                Text("Fetching real 3D models from Sketchfab...", fontSize = 11.sp, color = MsColors.SelectBlue, fontWeight = FontWeight.SemiBold)
                            } else if (sketchfabError != null) {
                                Text("Error: $sketchfabError (Check internet)", fontSize = 11.sp, color = MsColors.DangerRed)
                            }
                            LazyColumn(modifier = Modifier.heightIn(max = 185.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                items(sketchfabResults) { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFF8FAFC))
                                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                                            .clickable {
                                                val cur = pages[currentPageIdx]
                                                pages[currentPageIdx] = cur.copy(
                                                    sketchfabModels = cur.sketchfabModels + BoardSketchfabModel(
                                                        id = System.nanoTime(),
                                                        uid = item.uid,
                                                        title = item.name,
                                                        embedUrl = item.embedUrl,
                                                        position = Offset(260f, 120f)
                                                    )
                                                )
                                                activePopup = ActivePopup.NONE
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MsColors.InkDark, maxLines = 1)
                                            Text("by ${item.author} • ${item.viewCount} views", fontSize = 10.sp, color = MsColors.TextMuted)
                                        }
                                        Text("Load 3D", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
                                    }
                                }
                            }
                        }
                    }

                    ActivePopup.GEOMETRY -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconBtnChip(selected = showRuler, onClick = { showRuler = !showRuler; activePopup = ActivePopup.NONE }) { RulerVectorIcon(if (showRuler) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showProtractor, onClick = { showProtractor = !showProtractor; activePopup = ActivePopup.NONE }) { ProtractorIcon(if (showProtractor) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showCompass, onClick = { showCompass = !showCompass; activePopup = ActivePopup.NONE }) { CompassToolIcon(if (showCompass) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showSetSquare, onClick = { showSetSquare = !showSetSquare; activePopup = ActivePopup.NONE }) { SetSquareIcon(if (showSetSquare) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showPlotter, onClick = { showPlotter = !showPlotter; activePopup = ActivePopup.NONE }) { FunctionGraphIcon(if (showPlotter) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = currentPage.background == BoardBackground.GRAPH_PAPER, onClick = {
                                val cur = pages[currentPageIdx]
                                pages[currentPageIdx] = cur.copy(background = if (cur.background == BoardBackground.GRAPH_PAPER) BoardBackground.WHITE else BoardBackground.GRAPH_PAPER)
                                activePopup = ActivePopup.NONE
                            }) { GridPaperIcon(if (currentPage.background == BoardBackground.GRAPH_PAPER) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                        }
                    }

                    ActivePopup.INSERT -> {
                        Column(modifier = Modifier.width(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconBtnChip(onClick = { imagePickerLauncher.launch("image/*") }) { ImageFrameIcon(MsColors.InkDark, 18.dp) }
                                IconBtnChip(onClick = { pdfImportLauncher.launch(arrayOf("application/pdf")) }) { PdfDocIcon(MsColors.InkDark, 18.dp) }
                                IconBtnChip(onClick = {
                                    val cur = pages[currentPageIdx]
                                    val rootC = Offset(620f, 300f)
                                    val b1 = Offset(400f, 180f)
                                    val b2 = Offset(840f, 180f)
                                    val b3 = Offset(620f, 440f)
                                    pages[currentPageIdx] = cur.copy(
                                        strokes = cur.strokes +
                                            BoardStroke(System.nanoTime(), listOf(rootC, b1), MsColors.SelectBlue, 3.5f) +
                                            BoardStroke(System.nanoTime() + 1, listOf(rootC, b2), MsColors.SelectBlue, 3.5f) +
                                            BoardStroke(System.nanoTime() + 2, listOf(rootC, b3), MsColors.SelectBlue, 3.5f),
                                        textItems = cur.textItems +
                                            BoardTextItem(System.nanoTime() + 3, "Main Topic", rootC, MsColors.InkDark, 16f, true, bgColor = Color(0xFFDBEAFE)) +
                                            BoardTextItem(System.nanoTime() + 4, "Subtopic 1", b1, MsColors.InkDark, 14f, true, bgColor = Color(0xFFFEF08A)) +
                                            BoardTextItem(System.nanoTime() + 5, "Subtopic 2", b2, MsColors.InkDark, 14f, true, bgColor = Color(0xFFDCFCE7)) +
                                            BoardTextItem(System.nanoTime() + 6, "Subtopic 3", b3, MsColors.InkDark, 14f, true, bgColor = Color(0xFFFCE7F3))
                                    )
                                    activePopup = ActivePopup.NONE
                                }) { MindMapIcon(MsColors.SelectBlue, 18.dp) }
                                IconBtnChip(onClick = {
                                    val cur = pages[currentPageIdx]
                                    pages[currentPageIdx] = cur.copy(
                                        textItems = cur.textItems + BoardTextItem(
                                            System.nanoTime(),
                                            "E = mc²   |   F = ma   |   a² + b² = c²",
                                            Offset(360f, 140f),
                                            MsColors.InkDark,
                                            16f,
                                            true,
                                            bgColor = Color(0xFFE0F2FE)
                                        )
                                    )
                                    activePopup = ActivePopup.NONE
                                }) { FormulaIcon(MsColors.AiPurpleStart, 18.dp) }
                            }
                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { noteInput = it },
                                label = { Text("Text Box / Sticky Note", fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Note Color:", fontSize = 10.sp, color = MsColors.TextMuted)
                                listOf(Color(0xFFFEF08A), Color(0xFFDBEAFE), Color(0xFFDCFCE7), Color(0xFFFCE7F3)).forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(c)
                                            .border(if (stickyBgColor == c) 2.dp else 1.dp, if (stickyBgColor == c) MsColors.SelectBlue else Color(0xFFCBD5E1), RoundedCornerShape(6.dp))
                                            .clickable { stickyBgColor = c }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (noteInput.isNotBlank()) {
                                            val cur = pages[currentPageIdx]
                                            pages[currentPageIdx] = cur.copy(
                                                textItems = cur.textItems + BoardTextItem(System.nanoTime(), noteInput.trim(), Offset(340f, 220f), activeColor)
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
                                            val cur = pages[currentPageIdx]
                                            pages[currentPageIdx] = cur.copy(
                                                textItems = cur.textItems + BoardTextItem(
                                                    System.nanoTime(), noteInput.trim(), Offset(340f, 220f), bgColor = stickyBgColor
                                                )
                                            )
                                            noteInput = ""
                                            activePopup = ActivePopup.NONE
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = stickyBgColor)
                                ) { Text("Sticky Note", fontSize = 12.sp, color = MsColors.InkDark) }
                            }
                        }
                    }

                    ActivePopup.MORE -> {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconBtnChip(selected = splitMode, onClick = { splitMode = !splitMode; activePopup = ActivePopup.NONE }) { SplitVectorIcon(if (splitMode) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showSpotlight, onClick = { showSpotlight = !showSpotlight; activePopup = ActivePopup.NONE }) { SpotlightVectorIcon(if (showSpotlight) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showCurtain, onClick = { showCurtain = !showCurtain; activePopup = ActivePopup.NONE }) { CurtainIcon(if (showCurtain) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showTimer, onClick = { showTimer = !showTimer; activePopup = ActivePopup.NONE }) { TimerClockIcon(if (showTimer) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showCalculator, onClick = { showCalculator = !showCalculator; activePopup = ActivePopup.NONE }) { CalcIcon(if (showCalculator) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showPicker, onClick = { showPicker = !showPicker; activePopup = ActivePopup.NONE }) { PickerWheelIcon(if (showPicker) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = showScoreboard, onClick = { showScoreboard = !showScoreboard; activePopup = ActivePopup.NONE }) { ScoreboardIcon(if (showScoreboard) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                            IconBtnChip(onClick = { presentationMode = true; activePopup = ActivePopup.NONE }) { PresentPlayIcon(MsColors.InkDark, 19.dp) }
                            IconBtnChip(selected = penStyle == PenStyle.LASER, onClick = {
                                activeTool = DockTool.PEN
                                penStyle = PenStyle.LASER
                                activePopup = ActivePopup.NONE
                            }) { LaserPointerIcon(if (penStyle == PenStyle.LASER) MsColors.DangerRed else MsColors.InkDark, 19.dp) }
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
                        Column(
                            modifier = Modifier
                                .width(480.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xDDF8FAFF), Color(0xCCEEF2FF))))
                                .border(1.2.dp, Brush.verticalGradient(listOf(Color.White, Color(0x887C3AED))), RoundedCornerShape(18.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AiChipIcon(MsColors.AiPurpleStart, 20.dp)
                                    Column {
                                        Text("MsBoard AI", fontWeight = FontWeight.Bold, color = MsColors.InkDark, fontSize = 14.sp)
                                        Text(
                                            text = if (aiApiKey.isNotBlank()) aiModelId else "API Key Required",
                                            fontSize = 10.sp,
                                            color = if (aiApiKey.isNotBlank()) MsColors.SelectBlue else MsColors.DangerRed,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (aiApiKey.isBlank()) {
                                        PopupChip("Settings API", selected = true) { activePopup = ActivePopup.SETTINGS }
                                    }
                                    IconBtnChip(onClick = {
                                        aiMessages.clear()
                                        aiMessages.add(AgentMessage(1L, false, if (aiApiKey.isBlank()) "Enter your API Key & Model ID in Settings to activate AI." else "Ready ($aiModelId)."))
                                    }) { CloseXIcon(MsColors.InkDark, 13.dp) }
                                }
                            }

                            LazyColumn(modifier = Modifier.heightIn(max = 190.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(aiMessages) { msg ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .shadow(4.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x180F172A))
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (msg.isUser) Brush.linearGradient(listOf(Color(0xFFE0EAFF), Color(0xFFD8E6FF)))
                                                else Brush.linearGradient(listOf(Color(0xF5FFFFFF), Color(0xEEF5F3FF)))
                                            )
                                            .border(1.dp, Color.White, RoundedCornerShape(14.dp))
                                            .padding(10.dp)
                                    ) {
                                        Text(msg.text, fontSize = 12.sp, color = MsColors.InkDark)
                                        msg.toolExecuted?.let {
                                            Text("Tool: $it", fontSize = 10.sp, color = MsColors.AiPurpleStart, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            if (aiLoading) {
                                Text("Thinking via $aiModelId...", fontSize = 11.sp, color = MsColors.AiPurpleStart, fontWeight = FontWeight.SemiBold)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = aiInput,
                                    onValueChange = { aiInput = it },
                                    label = { Text(if (aiApiKey.isBlank()) "Add API Key in Settings first..." else "Ask AI...", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    enabled = !aiLoading && aiInput.isNotBlank(),
                                    onClick = {
                                        val q = aiInput.trim()
                                        aiInput = ""
                                        aiMessages.add(AgentMessage(System.nanoTime(), true, q))
                                        aiLoading = true
                                        scope.launch {
                                            val resp = AiToolRouter.runAgent(
                                                baseUrl = BoardRepository.loadConfig(context, "ai_base_url").ifBlank { AiToolRouter.DEFAULT_BASE_URL },
                                                modelId = aiModelId,
                                                apiKey = aiApiKey,
                                                prompt = q,
                                                actions = agentActions
                                            )
                                            aiMessages.add(resp)
                                            aiLoading = false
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

        // Startup iOS 27 3D Glass Popup: Load Saved Pages? (Red NO / Green YES)
        if (showRestoreSavedDialog && savedSessionPages != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x550F172A)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x440F172A))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xE8EAF2FF))))
                        .border(1.5.dp, Color.White, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Load Saved Pages?",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MsColors.InkDark
                    )
                    Text(
                        text = "${savedSessionPages.size} saved page(s) found from your last session.",
                        fontSize = 12.sp,
                        color = MsColors.TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                showRestoreSavedDialog = false
                                BoardRepository.savePagesLocally(context, pages.toList())
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("NO", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
                        Button(
                            onClick = {
                                pages.clear()
                                pages.addAll(savedSessionPages)
                                currentPageIdx = 0
                                showRestoreSavedDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("YES", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                        }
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
private fun IconBtnChip(
    selected: Boolean = false,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val bg = when {
        isDanger -> Color(0xFFFEE2E2)
        selected -> MsColors.SelectBlueBg
        else -> Color(0xFFF1F5F9)
    }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, if (selected) MsColors.SelectBlue.copy(alpha = 0.55f) else Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { icon() }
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
