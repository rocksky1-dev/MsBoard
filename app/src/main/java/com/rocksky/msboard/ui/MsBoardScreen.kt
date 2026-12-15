package com.rocksky.msboard.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material3.LinearProgressIndicator
import com.rocksky.msboard.model.BoardMediaItem
import com.rocksky.msboard.model.BoardMediaType
import java.io.File
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.zIndex
import androidx.compose.material3.Slider
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import com.rocksky.msboard.ui.theme.liquidGlass3D
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
import com.rocksky.msboard.ui.icons.SendPlaneIcon
import com.rocksky.msboard.ui.icons.AttachClipIcon
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.unit.IntSize
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.rocksky.msboard.utils.BoardExporter
import com.rocksky.msboard.utils.PptxImporter
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R
import com.rocksky.msboard.ai.AgentActions
import com.rocksky.msboard.ai.BoardMetrics
import com.rocksky.msboard.ai.AgentMessage
import com.rocksky.msboard.ai.AiBlueprintEngine
import com.rocksky.msboard.ai.AiShapePenEngine
import com.rocksky.msboard.ai.AiBoardAnimator
import com.rocksky.msboard.ai.AiToolRouter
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
import com.rocksky.msboard.ui.components.Flat3DEraserPuckView
import com.rocksky.msboard.ui.components.BotAnimState
import com.rocksky.msboard.ui.components.MsBotAvatar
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
import com.rocksky.msboard.ui.components.PptTemplatesLibraryDialog
import com.rocksky.msboard.ui.components.SettingsPopup
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.ui.tools.CalculatorToolWindow
import com.rocksky.msboard.ui.tools.CaptureScreenToolWindow
import com.rocksky.msboard.ui.tools.DiceRollerToolWindow
import com.rocksky.msboard.ui.tools.GamesHubToolWindow
import androidx.compose.ui.text.style.TextOverflow
import com.rocksky.msboard.ui.tools.BrowserPopupWindow
import com.rocksky.msboard.ui.tools.MapsToolHelper
import com.rocksky.msboard.ui.tools.MapsToolWindow
import com.rocksky.msboard.ui.tools.MoreToolId
import com.rocksky.msboard.ui.tools.PerfectCircleBoardOverlay
import com.rocksky.msboard.ui.tools.MoreToolsMenuPopover
import com.rocksky.msboard.ui.tools.PeriodicTableHelper
import com.rocksky.msboard.ui.tools.PeriodicTableOverlay
import com.rocksky.msboard.ui.tools.ScienceLabOverlay
import com.rocksky.msboard.ui.tools.PointsCounterToolWindow
import com.rocksky.msboard.ui.tools.RandomPickerToolWindow
import com.rocksky.msboard.ui.tools.StopwatchToolWindow
import com.rocksky.msboard.ui.tools.StopwatchControlState
import com.rocksky.msboard.ui.icons.Cube3DIcon
import com.rocksky.msboard.ui.components.InteractiveCompassOverlay
import com.rocksky.msboard.ui.components.SpotlightOverlay
import com.rocksky.msboard.ui.icons.AiChipIcon
import com.rocksky.msboard.ui.icons.EraserToolIcon
import com.rocksky.msboard.ui.icons.ClearBoardIcon
import com.rocksky.msboard.ui.icons.ChevronLeftIcon
import com.rocksky.msboard.ui.icons.ChevronRightIcon
import com.rocksky.msboard.ui.icons.PlusPageIcon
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
import com.rocksky.msboard.utils.PptxExporter
import com.rocksky.msboard.utils.ScienceImageLibrary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

private enum class ActivePopup {
    NONE, MENU, SETTINGS, CUSTOMIZE_UI, CONTROL, PEN, ERASER, SHAPES, MODEL_3D, GEOMETRY, INSERT, MORE, AI, PAGES
}

private data class TransferProgressState(
    val isExport: Boolean,
    val current: Int,
    val total: Int,
    val label: String
)

private fun hasFullStoragePermission(context: android.content.Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }
}

private fun msBoardPublicFolder(): File = File(Environment.getExternalStorageDirectory(), "MsBoard")

private fun listSavedProjects(context: android.content.Context): List<File> {
    val results = mutableListOf<File>()
    val dirs = listOfNotNull(
        runCatching { msBoardPublicFolder() }.getOrNull(),
        File(context.filesDir, "projects"),
        context.filesDir
    )
    for (dir in dirs) {
        if (dir.exists() && dir.isDirectory) {
            dir.listFiles()?.forEach { f ->
                val n = f.name.lowercase()
                if (f.isFile && (n.endsWith(".pptx") || (n.endsWith(".json") && n != "msboard_autosave.json"))) {
                    results.add(f)
                }
            }
        }
    }
    return results.distinctBy { it.absolutePath }.sortedByDescending { it.lastModified() }
}

@Composable
fun MsBoardScreen() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { AiBlueprintEngine.init(context) }

    val scope = rememberCoroutineScope()
    val classroomRepo = remember { ClassroomRepository(context) }
    val cloudSync = remember { RestCloudSyncBackend() }

    val savedSessionPages = remember {
        BoardRepository.loadPagesLocally(context)?.takeIf { list ->
            list.size > 1 || list.any { it.strokes.isNotEmpty() || it.textItems.isNotEmpty() || it.images.isNotEmpty() || it.backgroundBitmap != null || it.mediaItems.isNotEmpty() || it.sketchfabModels.isNotEmpty() }
        }
    }
    var showRestoreSavedDialog by remember { mutableStateOf(savedSessionPages != null) }
    var transferProgress by remember { mutableStateOf<TransferProgressState?>(null) }
    var showStoragePermissionDialog by remember { mutableStateOf(!hasFullStoragePermission(context)) }
    var showSavePptxDialog by remember { mutableStateOf(false) }
    var savePptxNameInput by remember { mutableStateOf("MsBoard_Presentation") }
    var showOpenProjectDialog by remember { mutableStateOf(false) }
    var showPptTemplatesDialog by remember { mutableStateOf(false) }

    val legacyStoragePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        showStoragePermissionDialog = false
    }

    fun requestFullStorageAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = runCatching {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            }.getOrElse {
                Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            }
            runCatching { context.startActivity(intent) }
            showStoragePermissionDialog = false
        } else {
            legacyStoragePermLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }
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

    var activeTool by remember { mutableStateOf(DockTool.PEN) }
    var penStyle by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "pref_pen_style").let { saved ->
                PenStyle.values().firstOrNull { it.name == saved } ?: PenStyle.NORMAL
            }
        )
    }
    var penInputMode by remember { mutableStateOf(PenInputMode.NORMAL) }
    var highlightBlinkEnabled by remember { mutableStateOf(true) }
    var pendingShapeCandidate by remember { mutableStateOf<Pair<BoardStroke, List<Offset>>?>(null) }
    var activeColor by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "pref_pen_color").toIntOrNull()?.let { Color(it) } ?: Color.White
        )
    }
    var isRainbowColor by remember {
        mutableStateOf(BoardRepository.loadConfig(context, "pref_pen_rainbow") == "true")
    }
    val recentColors = remember { mutableStateListOf<Color>() }
    var strokeWidth by remember {
        mutableFloatStateOf(
            BoardRepository.loadConfig(context, "pref_pen_width").toFloatOrNull()?.coerceIn(1f, 80f) ?: 5f
        )
    }
    var penOpacity by remember {
        mutableFloatStateOf(
            BoardRepository.loadConfig(context, "pref_pen_opacity").toFloatOrNull()?.coerceIn(0.1f, 1f) ?: 1f
        )
    }
    var eraserMode by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "pref_eraser_mode").let { saved ->
                EraserMode.values().firstOrNull { it.name == saved } ?: EraserMode.MEDIUM
            }
        )
    }
    var eraserRadiusPx by remember {
        mutableFloatStateOf(
            BoardRepository.loadConfig(context, "pref_eraser_radius").toFloatOrNull()?.coerceIn(8f, 200f) ?: 38f
        )
    }

    LaunchedEffect(activeColor, isRainbowColor, strokeWidth, penOpacity, penStyle, eraserRadiusPx, eraserMode) {
        BoardRepository.saveConfig(context, "pref_pen_color", activeColor.toArgb().toString())
        BoardRepository.saveConfig(context, "pref_pen_rainbow", isRainbowColor.toString())
        BoardRepository.saveConfig(context, "pref_pen_width", strokeWidth.toString())
        BoardRepository.saveConfig(context, "pref_pen_opacity", penOpacity.toString())
        BoardRepository.saveConfig(context, "pref_pen_style", penStyle.name)
        BoardRepository.saveConfig(context, "pref_eraser_radius", eraserRadiusPx.toString())
        BoardRepository.saveConfig(context, "pref_eraser_mode", eraserMode.name)
    }
    var eraserSizePreviewActive by remember { mutableStateOf(false) }
    var activeShapeKind by remember { mutableStateOf(ShapeKind.RECTANGLE) }
    var shapeDashed by remember { mutableStateOf(false) }
    var shapeSearchQuery by remember { mutableStateOf("") }
    var selectedStrokeId by remember { mutableStateOf<Long?>(null) }
    var selectedStrokeIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var clipboardStroke by remember { mutableStateOf<BoardStroke?>(null) }

    var activePopup by remember { mutableStateOf(ActivePopup.NONE) }
    var splitMode by remember { mutableStateOf(false) }
    var showRuler by remember { mutableStateOf(false) }
    var showProtractor by remember { mutableStateOf(false) }
    var showSpotlight by remember { mutableStateOf(false) }
    var showCurtain by remember { mutableStateOf(false) }
    val pageZooms = remember { mutableStateMapOf<Int, Float>() }
    val pagePans = remember { mutableStateMapOf<Int, Offset>() }
    val activePageId = pages[currentPageIdx].id
    val canvasZoom = pageZooms[activePageId] ?: 1f
    val canvasPan = pagePans[activePageId] ?: Offset.Zero
    var showCompass by remember { mutableStateOf(false) }
    var showSetSquare by remember { mutableStateOf(false) }
    var showTimer by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var showPlotter by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var showScoreboard by remember { mutableStateOf(false) }
    var showStopwatchWin by remember { mutableStateOf(false) }
    var stopwatchControlState by remember { mutableStateOf<StopwatchControlState?>(null) }
    var showMapsWin by remember { mutableStateOf(false) }
    var showBrowserWin by remember { mutableStateOf(false) }
    var showGamesWin by remember { mutableStateOf(false) }
    var showDiceWin by remember { mutableStateOf(false) }
    var showCaptureWin by remember { mutableStateOf(false) }
    var showPerfectCircle by remember { mutableStateOf(false) }
    var showPeriodicTable by remember { mutableStateOf(false) }
    var showScienceLab by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { SoundEffects.init(context) }
    var presentationMode by remember { mutableStateOf(false) }
    var stickyBgColor by remember { mutableStateOf(Color(0xFFFEF08A)) }
    var menuStatusMsg by remember { mutableStateOf<String?>(null) }
    var bgSavedToast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(bgSavedToast) {
        if (bgSavedToast != null) {
            kotlinx.coroutines.delay(2200L)
            bgSavedToast = null
        }
    }
    var palmEraserEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_palm_eraser") != "false") }
    var laserPointerEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_laser_pointer") == "true") }
    var touchLockEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_touch_lock") == "true") }
    var handwritingEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_handwriting") == "true") }
    var pressureEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_pressure") != "false") }
    var autoSaveEnabled by remember { mutableStateOf(BoardRepository.loadConfig(context, "set_auto_save") != "false") }
    var dockBarScale by remember {
        mutableFloatStateOf(BoardRepository.loadConfig(context, "ui_dock_bar_scale").toFloatOrNull()?.coerceIn(0.75f, 1.30f) ?: 1.0f)
    }
    var dockBtnScale by remember {
        mutableFloatStateOf(BoardRepository.loadConfig(context, "ui_dock_btn_scale").toFloatOrNull()?.coerceIn(0.75f, 1.30f) ?: 1.0f)
    }
    var dockBreadthScale by remember {
        mutableFloatStateOf(BoardRepository.loadConfig(context, "ui_dock_breadth_scale").toFloatOrNull()?.coerceIn(0.75f, 1.40f) ?: 1.0f)
    }
    var settingsStatusNote by remember { mutableStateOf<String?>(null) }
    var lastEraseUndoMs by remember { mutableStateOf(0L) }
    val templateBitmapCache = remember { android.util.LruCache<Int, Bitmap>(16) }
    fun decodeTemplateBitmapCached(resId: Int): Bitmap? {
        templateBitmapCache.get(resId)?.takeIf { !it.isRecycled }?.let { return it }
        return try {
            val opts = android.graphics.BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val raw = android.graphics.BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            val bmp = if (raw.width > 1280 || raw.height > 720) {
                val scale = minOf(1280f / raw.width, 720f / raw.height)
                val sw = (raw.width * scale).toInt().coerceAtLeast(1)
                val sh = (raw.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(raw, sw, sh, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else raw
            templateBitmapCache.put(resId, bmp)
            bmp
        } catch (_: Throwable) {
            templateBitmapCache.evictAll()
            System.gc()
            runCatching {
                val fallbackOpts = android.graphics.BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                    inSampleSize = 2
                }
                android.graphics.BitmapFactory.decodeResource(context.resources, resId, fallbackOpts)?.also {
                    templateBitmapCache.put(resId, it)
                }
            }.getOrNull()
        }
    }

    fun mutatePage(
        recordUndo: Boolean = true,
        pageIdx: Int = currentPageIdx,
        transform: (BoardPage) -> BoardPage
    ) {
        if (pages.isEmpty()) return
        val idx = pageIdx.coerceIn(0, pages.lastIndex)
        val cur = pages[idx]
        val next = transform(cur)
        if (next == cur) return
        val undoCap = if (cur.backgroundBitmap != null || cur.images.isNotEmpty()) 12 else 24
        pages[idx] = if (recordUndo) {
            next.copy(
                undoHistory = (cur.undoHistory + cur.toSnapshot()).takeLast(undoCap),
                redoHistory = emptyList()
            )
        } else {
            next
        }
    }
    val pendingInkBatch = remember { mutableStateListOf<BoardStroke>() }
    val shapePenBatch = remember { mutableStateListOf<BoardStroke>() }
    var shapePenTrigger by remember { mutableIntStateOf(0) }
    var isShapePenDrawing by remember { mutableStateOf(false) }
    var shapePenToast by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(shapePenToast) {
        val current = shapePenToast
        if (current != null && current != "__ANALYZING__") {
            delay(1400L)
            if (shapePenToast == current) shapePenToast = null
        }
    }
    var offlineShapePicker by remember { mutableStateOf<AiShapePenEngine.ShapePenOfflineState?>(null) }
    var inkBatchTrigger by remember { mutableStateOf(0) }
    LaunchedEffect(handwritingEnabled) {
        if (handwritingEnabled) {
            com.rocksky.msboard.utils.HandwritingEngine.warmUp()
        }
    }
    LaunchedEffect(inkBatchTrigger) {
        if (inkBatchTrigger == 0 || pendingInkBatch.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(850L)
        val batch = pendingInkBatch.toList()
        val targetPageIdx = currentPageIdx
        val recognized = com.rocksky.msboard.utils.HandwritingEngine.recognizeAuto(batch)
        if (!recognized.isNullOrBlank() && targetPageIdx in pages.indices) {
            val allPts = batch.flatMap { it.points }
            if (allPts.isNotEmpty()) {
                val minX = allPts.minOf { it.x }
                val minY = allPts.minOf { it.y }
                val maxY = allPts.maxOf { it.y }
                val h = kotlin.math.max(24f, maxY - minY)
                val fontSize = (h * 0.54f).coerceIn(18f, 64f)
                val batchIds = batch.map { it.id }.toSet()
                mutatePage(recordUndo = true, pageIdx = targetPageIdx) { curPage ->
                    curPage.copy(
                        strokes = curPage.strokes.filterNot { it.id in batchIds },
                        textItems = curPage.textItems + BoardTextItem(
                            id = System.nanoTime(),
                            text = recognized,
                            position = Offset(minX, minY),
                            color = batch.last().color,
                            fontSizeSp = fontSize
                        )
                    )
                }
            }
        }
        pendingInkBatch.clear()
    }
    var confirmClearPage by remember { mutableStateOf(false) }

    // Sketchfab 3D Library state
    var modelSearch by remember { mutableStateOf("human heart anatomy") }
    var sketchfabResults by remember { mutableStateOf<List<SketchfabModelResult>>(emptyList()) }
    var sketchfabLoading by remember { mutableStateOf(false) }
    var sketchfabError by remember { mutableStateOf<String?>(null) }

    // Settings inputs
    var cloudUrlInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "cloud_sync_url")) }
    var geminiApiKey by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "gemini_api_key").ifBlank {
                val legacy = BoardRepository.loadConfig(context, "ai_api_key")
                if (legacy.startsWith("AIza")) legacy else ""
            }
        )
    }
    var geminiModelId by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "gemini_model_id").ifBlank {
                val legacyM = BoardRepository.loadConfig(context, "ai_model_id")
                if (legacyM.startsWith("gemini", ignoreCase = true)) legacyM else "gemini-2.5-flash"
            }
        )
    }
    val isAiKeyCustomized = remember { BoardRepository.loadConfig(context, "ai_key_customized") == "true" }
    var nvidiaApiKey by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "nvidia_api_key").ifBlank {
                val legacy = BoardRepository.loadConfig(context, "ai_api_key")
                when {
                    legacy.startsWith("nvapi-") -> legacy
                    !isAiKeyCustomized && legacy.isBlank() -> AiToolRouter.DEFAULT_NVIDIA_API_KEY
                    else -> ""
                }
            }
        )
    }
    var nvidiaModelId by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "nvidia_model_id").ifBlank {
                val legacyM = BoardRepository.loadConfig(context, "ai_model_id")
                if (legacyM.contains("/")) legacyM else AiToolRouter.DEFAULT_MODEL_ID
            }
        )
    }
    var activeAiProvider by remember {
        mutableStateOf(
            BoardRepository.loadConfig(context, "active_ai_provider").ifBlank {
                val legacyK = BoardRepository.loadConfig(context, "ai_api_key")
                val legacyM = BoardRepository.loadConfig(context, "ai_model_id")
                if (legacyK.startsWith("AIza") || (legacyM.startsWith("gemini", ignoreCase = true) && !legacyK.startsWith("nvapi-"))) "Gemini" else "NVIDIA"
            }
        )
    }
    var aiApiKey by remember {
        mutableStateOf(
            if (activeAiProvider == "Gemini") geminiApiKey.ifBlank { BoardRepository.loadConfig(context, "ai_api_key") }
            else nvidiaApiKey.ifBlank {
                val saved = BoardRepository.loadConfig(context, "ai_api_key")
                if (!isAiKeyCustomized && saved.isBlank()) AiToolRouter.DEFAULT_NVIDIA_API_KEY else saved
            }
        )
    }
    var aiModelId by remember {
        mutableStateOf(
            if (activeAiProvider == "Gemini") geminiModelId
            else nvidiaModelId
        )
    }
    LaunchedEffect(shapePenTrigger, isShapePenDrawing) {
        if (shapePenTrigger == 0 || shapePenBatch.isEmpty() || isShapePenDrawing) return@LaunchedEffect
        offlineShapePicker = null
        // Allow lifting pen & continuing; trigger 3 seconds after last stroke finishes
        delay(3000L)
        val batch = shapePenBatch.toList()
        shapePenBatch.clear()
        if (batch.isEmpty()) return@LaunchedEffect
        shapePenToast = "__ANALYZING__"
        val outcome = AiShapePenEngine.recognizeAndBuild(
            strokes = batch,
            baseUrl = BoardRepository.loadConfig(context, "ai_base_url").ifBlank { AiToolRouter.DEFAULT_BASE_URL },
            modelId = aiModelId,
            apiKey = aiApiKey,
            activeColor = activeColor,
            strokeWidth = (strokeWidth / canvasZoom.coerceAtLeast(0.0005f)).coerceIn(2f, 24f),
            isRainbow = isRainbowColor
        )
        when (outcome) {
            is AiShapePenEngine.ShapePenOutcome.AutoReplaced -> {
                val removeIds = batch.map { it.id }.toSet()
                val curP = pages[currentPageIdx]
                val darkBoard = (curP.background == BoardBackground.DARK_SLATE || curP.background == BoardBackground.BLACKBOARD)
                val adapted = outcome.strokes.map { st ->
                    val lum = 0.299f * st.color.red + 0.587f * st.color.green + 0.114f * st.color.blue
                    val safeC = when {
                        st.isRainbow -> st.color
                        darkBoard && lum < 0.26f -> Color.White
                        !darkBoard && lum > 0.88f -> Color(0xFF0F172A)
                        else -> st.color
                    }
                    st.copy(color = safeC)
                }
                mutatePage {
                    it.copy(strokes = it.strokes.filterNot { s -> s.id in removeIds } + adapted)
                }
                shapePenToast = outcome.matchedName
                delay(1600L)
                shapePenToast = null
            }
            is AiShapePenEngine.ShapePenOutcome.OfflineCandidates -> {
                shapePenToast = null
                offlineShapePicker = outcome.state
            }
            null -> {
                shapePenToast = null
            }
        }
    }
    var aiLoading by remember { mutableStateOf(false) }
    var botAnimState by remember { mutableStateOf(BotAnimState.IDLE) }
    val aiAnimator = remember { AiBoardAnimator() }
    LaunchedEffect(Unit) {
        aiAnimator.runLoop(
            onCommitStroke = { stroke ->
                mutatePage(recordUndo = stroke.penStyle != PenStyle.LASER) { cur ->
                    cur.copy(strokes = cur.strokes + stroke)
                }
            },
            onCommitText = { item ->
                mutatePage { cur -> cur.copy(textItems = cur.textItems + item) }
            }
        )
    }
    var classroomUrlInput by remember { mutableStateOf(BoardRepository.loadConfig(context, "classroom_api_url").ifBlank { ClassroomRepository.DEFAULT_FIREBASE_URL }) }
    var syncStatusMsg by remember { mutableStateOf<String?>(null) }

    // AI Agent conversation
    var aiInput by remember { mutableStateOf("") }
    var pendingAiImageBase64 by remember { mutableStateOf<String?>(null) }
    var pendingAiImagePreview by remember { mutableStateOf<Bitmap?>(null) }
    var pendingAiImageName by remember { mutableStateOf<String?>(null) }
    val aiImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val rawBmp = BitmapFactory.decodeStream(stream)
                    if (rawBmp != null) {
                        val maxSide = 1024f
                        val scale = minOf(maxSide / rawBmp.width.coerceAtLeast(1), maxSide / rawBmp.height.coerceAtLeast(1), 1f)
                        val scaled = if (scale < 1f) {
                            Bitmap.createScaledBitmap(rawBmp, (rawBmp.width * scale).toInt().coerceAtLeast(1), (rawBmp.height * scale).toInt().coerceAtLeast(1), true)
                        } else rawBmp
                        val baos = java.io.ByteArrayOutputStream()
                        scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                        pendingAiImageBase64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                        pendingAiImagePreview = scaled
                        pendingAiImageName = "Image Attached"
                    }
                }
            }
        }
    }
    val aiMessages = remember {
        mutableStateListOf(
            AgentMessage(
                id = 1L,
                isUser = false,
                text = "Hey! 👋 Ask me anything in English or Hinglish!"
            )
        )
    }
    val aiListState = rememberLazyListState()
    var aiStreamingMsgId by remember { mutableStateOf<Long?>(null) }
    var aiPlanTitle by remember { mutableStateOf("Thinking...") }
    var aiPlanDetail by remember { mutableStateOf("1. Understanding your request...\n2. Selecting best tools & plan...") }
    val expandedThinkingIds = remember { mutableStateListOf<Long>() }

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
                        val pw = p.width.coerceAtLeast(1)
                        val ph = p.height.coerceAtLeast(1)
                        val sc = minOf(1920f / pw, 1440f / ph)
                        val bmp = Bitmap.createBitmap((pw * sc).toInt().coerceAtLeast(1), (ph * sc).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        p.close()
                        val newId = pages.size + 1
                        pages.add(BoardPage(id = newId, title = "PDF Slide ${i + 1}", backgroundBitmap = bmp))
                    }
                    renderer.close()
                    if (count > 0) currentPageIdx = pages.size - count
                        pageZooms[pages[currentPageIdx].id] = 1f
                        pagePans[pages[currentPageIdx].id] = Offset.Zero
                }
            }
            activePopup = ActivePopup.NONE
        }
    }


    fun resolveDisplayName(uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else ""
            } ?: ""
        }.getOrDefault("")
    }

    val openProjectLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = resolveDisplayName(uri).lowercase()
            val mime = (context.contentResolver.getType(uri) ?: "").lowercase()
            if (fileName.endsWith(".pptx") || mime.contains("presentation")) {
                scope.launch {
                    val done = java.util.concurrent.atomic.AtomicBoolean(false)
                    val mainH = android.os.Handler(android.os.Looper.getMainLooper())
                    transferProgress = TransferProgressState(false, 0, 1, "Importing PPTX...")
                    val imported = try {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                PptxImporter.importPptxFromUri(context, uri, 1) { cur, total ->
                                    if (!done.get()) mainH.post {
                                        if (!done.get()) transferProgress = TransferProgressState(false, cur, total, "Rendering Slide $cur / $total ($fileName)")
                                    }
                                }
                            }.getOrDefault(emptyList())
                        }
                    } finally {
                        done.set(true)
                        transferProgress = null
                    }
                    if (imported.isNotEmpty()) {
                        pages.clear()
                        pages.addAll(imported)
                        currentPageIdx = 0
                        menuStatusMsg = "Opened ${imported.size} slides from PPTX."
                        pageZooms[pages[currentPageIdx].id] = 1f
                        pagePans[pages[currentPageIdx].id] = Offset.Zero
                        activePopup = ActivePopup.NONE
                        showOpenProjectDialog = false
                    } else {
                        menuStatusMsg = "No slides found in PPTX."
                    }
                }
            } else {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: ""
                    val loaded = BoardRepository.deserializePages(json)
                    if (loaded.isNotEmpty()) {
                        pages.clear()
                        pages.addAll(loaded)
                        currentPageIdx = 0
                        menuStatusMsg = "Project loaded (${loaded.size} pages)."
                        activePopup = ActivePopup.NONE
                        showOpenProjectDialog = false
                    } else {
                        menuStatusMsg = "Invalid or empty MSBoard project."
                    }
                }.onFailure {
                    menuStatusMsg = "Failed to open project: ${it.message}"
                }
            }
        }
    }

    val savePptxSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.presentationml.presentation")
    ) { uri: Uri? ->
        if (uri != null) {
            val snapshot = pages.toList()
            val dispName = resolveDisplayName(uri).ifBlank { "${savePptxNameInput.trim().ifBlank { "MsBoard_Presentation" }}.pptx" }
            scope.launch {
                val done = java.util.concurrent.atomic.AtomicBoolean(false)
                val mainH = android.os.Handler(android.os.Looper.getMainLooper())
                transferProgress = TransferProgressState(true, 0, snapshot.size.coerceAtLeast(1), "Exporting $dispName")
                val res = try {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            PptxExporter.exportSlidesToPptxUri(context, snapshot, uri) { cur, total ->
                                if (!done.get()) mainH.post {
                                    if (!done.get()) transferProgress = TransferProgressState(true, cur, total, "Exporting $dispName")
                                }
                            }
                            BoardRepository.savePagesLocally(context, snapshot)
                        }
                    }
                } finally {
                    done.set(true)
                    transferProgress = null
                }
                res.onSuccess {
                    menuStatusMsg = "Saved $dispName successfully."
                    showSavePptxDialog = false
                }.onFailure {
                    menuStatusMsg = "Save failed: ${it.message}"
                }
            }
        }
    }

    val universalImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = (context.contentResolver.getType(uri) ?: "").lowercase()
            val origName = resolveDisplayName(uri).ifBlank { "file" }
            val fileName = origName.lowercase()

            when {
                mime == "image/gif" || fileName.endsWith(".gif") -> {
                    scope.launch {
                        val outFile = withContext(Dispatchers.IO) {
                            runCatching {
                                val dir = File(context.cacheDir, "pptx_media").apply { mkdirs() }
                                val f = File(dir, "${System.currentTimeMillis()}_$origName")
                                context.contentResolver.openInputStream(uri)?.use { inp ->
                                    f.outputStream().use { out -> inp.copyTo(out) }
                                }
                                f
                            }.getOrNull()
                        }
                        if (outFile != null && outFile.exists()) {
                            mutatePage { cur ->
                                cur.copy(
                                    mediaItems = cur.mediaItems + BoardMediaItem(
                                        id = System.nanoTime(),
                                        type = BoardMediaType.GIF,
                                        filePath = outFile.absolutePath,
                                        title = origName,
                                        position = Offset(320f, 140f)
                                    )
                                )
                            }
                            activePopup = ActivePopup.NONE
                        }
                    }
                }
                mime.startsWith("video/") || fileName.endsWith(".mp4") || fileName.endsWith(".mov") || fileName.endsWith(".webm") || fileName.endsWith(".m4v") || fileName.endsWith(".mkv") -> {
                    scope.launch {
                        val outFile = withContext(Dispatchers.IO) {
                            runCatching {
                                val dir = File(context.cacheDir, "pptx_media").apply { mkdirs() }
                                val f = File(dir, "${System.currentTimeMillis()}_$origName")
                                context.contentResolver.openInputStream(uri)?.use { inp ->
                                    f.outputStream().use { out -> inp.copyTo(out) }
                                }
                                f
                            }.getOrNull()
                        }
                        if (outFile != null && outFile.exists()) {
                            mutatePage { cur ->
                                cur.copy(
                                    mediaItems = cur.mediaItems + BoardMediaItem(
                                        id = System.nanoTime(),
                                        type = BoardMediaType.VIDEO,
                                        filePath = outFile.absolutePath,
                                        title = origName,
                                        position = Offset(280f, 120f),
                                        widthDp = 480f,
                                        heightDp = 290f
                                    )
                                )
                            }
                            activePopup = ActivePopup.NONE
                        }
                    }
                }
                mime.startsWith("image/") || fileName.endsWith(".png") || fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") || fileName.endsWith(".webp") -> {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val bmp = BitmapFactory.decodeStream(stream)
                            if (bmp != null) {
                                mutatePage { cur ->
                                    cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), bmp, Offset(380f, 160f)))
                                }
                                activePopup = ActivePopup.NONE
                            }
                        }
                    }.onFailure { menuStatusMsg = "Image import error: ${it.message}" }
                }
                mime == "application/pdf" || fileName.endsWith(".pdf") -> {
                    val startId = pages.size + 1
                    scope.launch {
                        val done = java.util.concurrent.atomic.AtomicBoolean(false)
                        val mainH = android.os.Handler(android.os.Looper.getMainLooper())
                        transferProgress = TransferProgressState(false, 0, 1, "Importing $origName")
                        val importedPages = try {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    val list = mutableListOf<BoardPage>()
                                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                                        val renderer = PdfRenderer(pfd)
                                        val count = renderer.pageCount.coerceAtMost(30)
                                        for (i in 0 until count) {
                                            if (!done.get()) mainH.post {
                                                if (!done.get()) transferProgress = TransferProgressState(false, i + 1, count, "Importing $origName")
                                            }
                                        val p = renderer.openPage(i)
                                        val pw = p.width.coerceAtLeast(1)
                                        val ph = p.height.coerceAtLeast(1)
                                        val sc = minOf(1920f / pw, 1440f / ph)
                                        val bmp = Bitmap.createBitmap((pw * sc).toInt().coerceAtLeast(1), (ph * sc).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                                        bmp.eraseColor(android.graphics.Color.WHITE)
                                        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        p.close()
                                        list.add(BoardPage(id = startId + i, title = "PDF Slide ${i + 1}", backgroundBitmap = bmp))
                                    }
                                    renderer.close()
                                }
                                list
                            }.getOrDefault(emptyList())
                            }
                        } finally {
                            done.set(true)
                            transferProgress = null
                        }
                        if (importedPages.isNotEmpty()) {
                            pages.addAll(importedPages)
                            currentPageIdx = pages.size - importedPages.size
                        pageZooms[pages[currentPageIdx].id] = 1f
                        pagePans[pages[currentPageIdx].id] = Offset.Zero
                            activePopup = ActivePopup.NONE
                        } else {
                            menuStatusMsg = "PDF import failed."
                        }
                    }
                }
                mime.contains("presentation") || fileName.endsWith(".pptx") -> {
                    val startId = pages.size + 1
                    scope.launch {
                        val done = java.util.concurrent.atomic.AtomicBoolean(false)
                        val mainH = android.os.Handler(android.os.Looper.getMainLooper())
                        transferProgress = TransferProgressState(false, 0, 1, "Importing $origName")
                        val imported = try {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    PptxImporter.importPptxFromUri(context, uri, startId) { cur, total ->
                                        if (!done.get()) mainH.post {
                                            if (!done.get()) transferProgress = TransferProgressState(false, cur, total, "Rendering Slide $cur / $total ($origName)")
                                        }
                                    }
                                }.getOrDefault(emptyList())
                            }
                        } finally {
                            done.set(true)
                            transferProgress = null
                        }
                        if (imported.isNotEmpty()) {
                            pages.addAll(imported)
                            currentPageIdx = pages.size - imported.size
                        pageZooms[pages[currentPageIdx].id] = 1f
                        pagePans[pages[currentPageIdx].id] = Offset.Zero
                            activePopup = ActivePopup.NONE
                        } else {
                            menuStatusMsg = "No slides found in PPTX."
                        }
                    }
                }
                mime.startsWith("text/") || fileName.endsWith(".txt") -> {
                    runCatching {
                        val textData = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()?.take(1200) ?: ""
                        if (textData.isNotBlank()) {
                            mutatePage { cur ->
                                cur.copy(textItems = cur.textItems + BoardTextItem(System.nanoTime(), textData, Offset(180f, 140f)))
                            }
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
                    menuStatusMsg = "Unsupported format ($fileName). Supports PPTX, PDF, GIF, MP4, PNG/JPG, TXT, JSON."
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
                        mutatePage { cur ->
                            cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), bmp, Offset(420f, 180f)))
                        }
                    }
                }
            }
            activePopup = ActivePopup.NONE
        }
    }

    fun isDarkBoardPage(p: BoardPage): Boolean {
        val custom = p.customBackgroundColor
        if (custom != null) {
            val color = Color(custom)
            val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
            return lum < 0.45f
        }
        return p.background == BoardBackground.DARK_SLATE || p.background == BoardBackground.BLACKBOARD
    }

    fun adaptColorForBoard(c: Color, p: BoardPage, hasLightCardBg: Boolean = false): Color {
        if (hasLightCardBg) return c
        val lum = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
        val dark = isDarkBoardPage(p)
        return when {
            dark && lum < 0.26f -> Color.White
            !dark && lum > 0.88f -> Color(0xFF0F172A)
            else -> c
        }
    }

    var boardViewportSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val localDensityValue = LocalDensity.current.density

    val agentActions = remember(currentPageIdx) {
        object : AgentActions {
            override fun drawText(text: String, position: Offset, color: Color, fontSizeSp: Float, bold: Boolean, bgColor: Color?, fontStyleName: String) {
                val cleanTxt = AiToolRouter.cleanMathAndMarkup(text)
                val hasLightBg = bgColor != null && (0.299f * bgColor.red + 0.587f * bgColor.green + 0.114f * bgColor.blue) > 0.5f
                val safeColor = adaptColorForBoard(color, pages[currentPageIdx], hasLightCardBg = hasLightBg)
                aiAnimator.enqueueText(BoardTextItem(System.nanoTime(), cleanTxt, position, safeColor, fontSizeSp, bold, bgColor, fontStyleName = fontStyleName))
            }
            override fun addTextDirect(text: String, position: Offset, color: Color, fontSizeSp: Float, bold: Boolean, bgColor: Color?, fontStyleName: String, maxWidthPx: Float, maxHeightPx: Float, textAlign: String, slideNormX: Float?, slideNormY: Float?, slideNormW: Float?, slideNormH: Float?, slideBaseScale: Float, placeholderId: String?) {
                val cleanTxt = AiToolRouter.cleanMathAndMarkup(text)
                val hasLightBg = bgColor != null && (0.299f * bgColor.red + 0.587f * bgColor.green + 0.114f * bgColor.blue) > 0.5f
                val isBadgeNum = placeholderId?.startsWith("q_num_") == true || placeholderId?.startsWith("ans_num_") == true
                val safeColor = if (isBadgeNum) color else adaptColorForBoard(color, pages[currentPageIdx], hasLightCardBg = hasLightBg)
                val item = BoardTextItem(
                    id = System.nanoTime(),
                    text = cleanTxt,
                    position = position,
                    color = safeColor,
                    fontSizeSp = fontSizeSp,
                    isBold = bold,
                    bgColor = bgColor,
                    isLocked = true,
                    fontStyleName = fontStyleName,
                    maxWidthPx = maxWidthPx,
                    maxHeightPx = maxHeightPx,
                    textAlign = textAlign,
                    slideNormX = slideNormX,
                    slideNormY = slideNormY,
                    slideNormW = slideNormW,
                    slideNormH = slideNormH,
                    slideBaseScale = slideBaseScale,
                    placeholderId = placeholderId
                )
                mutatePage { cur -> cur.copy(textItems = cur.textItems + item) }
            }
            override fun drawStroke(stroke: BoardStroke) {
                val safeColor = if (stroke.isRainbow) stroke.color else adaptColorForBoard(stroke.color, pages[currentPageIdx])
                aiAnimator.enqueueStroke(stroke.copy(color = safeColor))
            }
            override fun editTextItem(id: Long, newText: String): Boolean {
                val found = pages[currentPageIdx].textItems.any { it.id == id }
                if (found) mutatePage { cur -> cur.copy(textItems = cur.textItems.map { if (it.id == id) it.copy(text = newText) else it }) }
                return found
            }
            override fun changePenColor(color: Color) { activeColor = color; isRainbowColor = false }
            override fun setRainbowPen(enabled: Boolean) { isRainbowColor = enabled }
            override fun changeBrushSize(size: Float) { strokeWidth = size }
            override fun setPenStyle(style: PenStyle) { penStyle = style }
            override fun setPenOpacity(opacity: Float) { penOpacity = opacity }
            override fun changeBackground(bg: BoardBackground) {
                mutatePage { it.copy(background = bg, customBackgroundColor = null, backgroundBitmap = null) }
            }
            override fun changeBackgroundColor(bg: BoardBackground, customColorArgb: Int?) {
                mutatePage { it.copy(background = bg, customBackgroundColor = customColorArgb, backgroundBitmap = null) }
            }
            override fun applyQuizTemplateBackground(quizPayload: com.rocksky.msboard.model.QuizSlidePayload?) {
                val resId = when (quizPayload?.correctOption?.trim()?.uppercase()) {
                    "A" -> com.rocksky.msboard.R.drawable.ms_quiz_template_ans_a
                    "B" -> com.rocksky.msboard.R.drawable.ms_quiz_template_ans_b
                    "C" -> com.rocksky.msboard.R.drawable.ms_quiz_template_ans_c
                    "D" -> com.rocksky.msboard.R.drawable.ms_quiz_template_ans_d
                    else -> com.rocksky.msboard.R.drawable.ms_quiz_template_bg
                }
                val bmp = decodeTemplateBitmapCached(resId)
                if (bmp != null) {
                    mutatePage { it.copy(background = BoardBackground.WHITE, customBackgroundColor = null, backgroundBitmap = bmp, quizSlidePayload = quizPayload) }
                }
            }
            override fun applyPptTemplateBackground(templateId: String, payload: com.rocksky.msboard.model.TemplateSlidePayload?) {
                val spec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById(templateId) ?: return
                val bmp = decodeTemplateBitmapCached(spec.drawableResId)
                if (bmp != null) {
                    mutatePage { it.copy(background = BoardBackground.WHITE, customBackgroundColor = null, backgroundBitmap = bmp, templateSlideData = payload) }
                }
            }
            override fun lockCurrentPage(locked: Boolean) {
                mutatePage { it.copy(isSlideLocked = locked) }
            }
            override fun isCurrentPageLocked(): Boolean = pages.getOrNull(currentPageIdx)?.isSlideLocked == true
            override fun insertPeriodicElements(query: String, startX: Float, startY: Float): List<String> {
                val cropped = PeriodicTableHelper.cropElementsByQuery(context, query)
                if (cropped.isEmpty()) return emptyList()
                mutatePage { cur ->
                    val newImgs = cropped.mapIndexed { idx, (_, bmp) ->
                        val col = idx % 4
                        val row = idx / 4
                        BoardImageItem(
                            id = System.nanoTime() + idx,
                            bitmap = bmp,
                            position = Offset(startX + col * 195f, startY + row * 210f),
                            sizeDp = 155f
                        )
                    }
                    cur.copy(images = cur.images + newImgs)
                }
                return cropped.map { it.first }
            }
            override fun createPage(title: String): Int {
                val newId = pages.size + 1
                val cur = pages[currentPageIdx]
                pages.add(BoardPage(id = newId, title = "$title $newId", background = cur.background, customBackgroundColor = cur.customBackgroundColor))
                currentPageIdx = pages.lastIndex
                return newId
            }
            override fun switchPage(pageNumber1Based: Int): Boolean {
                val idx = pageNumber1Based - 1
                if (idx !in pages.indices) return false
                currentPageIdx = idx
                return true
            }
            override fun renamePage(title: String) {
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(title = title)
            }
            override fun listPagesJson(): String {
                val arr = org.json.JSONArray()
                pages.forEachIndexed { idx, pg ->
                    arr.put(
                        org.json.JSONObject()
                            .put("pageNumber", idx + 1)
                            .put("title", pg.title)
                            .put("items", pg.textItems.size + pg.strokes.size + pg.images.size)
                            .put("isCurrent", idx == currentPageIdx)
                    )
                }
                return arr.toString()
            }
            override fun deleteCurrentPage(): Boolean {
                if (pages.size <= 1) return false
                pages.removeAt(currentPageIdx)
                currentPageIdx = currentPageIdx.coerceAtMost(pages.lastIndex)
                return true
            }
            override fun deletePageNumber(pageNumber1Based: Int?): Boolean {
                if (pages.size <= 1) return false
                val targetIdx = if (pageNumber1Based != null) pageNumber1Based - 1 else currentPageIdx
                if (targetIdx !in pages.indices) return false
                pages.removeAt(targetIdx)
                currentPageIdx = currentPageIdx.coerceAtMost(pages.lastIndex)
                return true
            }
            override fun searchScienceImages(query: String, subject: String?): String {
                val arr = org.json.JSONArray()
                val seen = HashSet<String>()
                val bundled3D = com.rocksky.msboard.utils.BlueprintImageLibrary.searchBundled(context, query, subject, limit = 6)
                bundled3D.forEach { e ->
                    if (seen.add(e.name.lowercase())) {
                        arr.put(
                            org.json.JSONObject()
                                .put("title", e.name)
                                .put("subject", e.cat)
                                .put("type", "3D")
                        )
                    }
                }
                val hits = ScienceImageLibrary.search(context, query, subject, limit = 8)
                hits.forEach { e ->
                    if (arr.length() < 10 && seen.add(e.title.lowercase())) {
                        arr.put(
                            org.json.JSONObject()
                                .put("title", e.title)
                                .put("subject", e.subject)
                                .put("class", e.classLevel)
                        )
                    }
                }
                return arr.toString()
            }
            override fun insertBitmapImage(bitmap: android.graphics.Bitmap, x: Float, y: Float, sizeDp: Float, locked: Boolean, slideNormX: Float?, slideNormY: Float?, slideNormW: Float?, slideNormH: Float?) {
                val m = getBoardMetrics()
                val maxImgDp = (minOf(m.safeWidth * 0.55f, m.safeHeight * 0.85f) / m.density).coerceIn(110f, 420f)
                val sz = sizeDp.coerceIn(110f, maxImgDp)
                val szPx = sz * m.density
                val pos = Offset(
                    x.coerceIn(m.safeLeft, (m.safeRight - szPx).coerceAtLeast(m.safeLeft)),
                    y.coerceIn(m.safeTop, (m.safeBottom - szPx).coerceAtLeast(m.safeTop))
                )
                mutatePage { cur ->
                    cur.copy(
                        images = cur.images + BoardImageItem(
                            id = System.nanoTime(),
                            bitmap = bitmap,
                            position = pos,
                            sizeDp = sz,
                            isLocked = locked,
                            slideNormX = slideNormX,
                            slideNormY = slideNormY,
                            slideNormW = slideNormW,
                            slideNormH = slideNormH
                        )
                    )
                }
            }
            override fun insertScienceImage(query: String, x: Float, y: Float, sizeDp: Float): String? {
                val m = getBoardMetrics()
                val maxImgDp = (minOf(m.safeWidth * 0.50f, m.safeHeight * 0.80f) / m.density).coerceIn(110f, 360f)
                val sz = sizeDp.coerceIn(110f, maxImgDp)
                val szPx = sz * m.density
                val pos = Offset(
                    x.coerceIn(m.safeLeft, (m.safeRight - szPx).coerceAtLeast(m.safeLeft)),
                    y.coerceIn(m.safeTop, (m.safeBottom - szPx).coerceAtLeast(m.safeTop))
                )
                // Priority 1: High-detail 3D Science WebP diagrams (with labeled parts)
                val bundled3D = com.rocksky.msboard.utils.BlueprintImageLibrary.findBundled(context, query)
                if (bundled3D != null) {
                    val bmp3D = com.rocksky.msboard.utils.BlueprintImageLibrary.loadBundledBitmap(context, bundled3D)
                    if (bmp3D != null) {
                        mutatePage { cur -> cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), bmp3D, pos, sz)) }
                        return bundled3D.name
                    }
                }
                // Priority 2: Live Wikipedia/Wikimedia real textbook diagram auto-fetch
                val online = com.rocksky.msboard.utils.BlueprintImageLibrary.fetchOnlineRealBitmap(context, "$query diagram")
                if (online != null) {
                    mutatePage { cur -> cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), online.second, pos, sz)) }
                    return online.first
                }
                // Priority 3: Offline 514 Class 9-12 Science Diagrams fallback
                val hit = ScienceImageLibrary.search(context, query, limit = 1).firstOrNull() ?: return null
                val bmp = ScienceImageLibrary.loadBitmap(context, hit) ?: return null
                mutatePage { cur -> cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), bmp, pos, sz)) }
                return "${hit.title} (Class ${hit.classLevel} ${hit.subject})"
            }
            override fun insertBlueprintImage(name: String, x: Float, y: Float, sizeDp: Float, showLabels: Boolean): String? {
                val m = getBoardMetrics()
                val maxImgDp = (minOf(m.safeWidth * 0.50f, m.safeHeight * 0.80f) / m.density).coerceIn(110f, 360f)
                val sz = sizeDp.coerceIn(110f, maxImgDp)
                val szPx = sz * m.density
                val pos = Offset(
                    x.coerceIn(m.safeLeft, (m.safeRight - szPx).coerceAtLeast(m.safeLeft)),
                    y.coerceIn(m.safeTop, (m.safeBottom - szPx).coerceAtLeast(m.safeTop))
                )

                // Tier 1: Bundled 4-5KB real 3D WebP renders (48 iconic characters, animals, landmarks, objects)
                val bundled = com.rocksky.msboard.utils.BlueprintImageLibrary.findBundled(context, name)
                if (bundled != null) {
                    val bBmp = com.rocksky.msboard.utils.BlueprintImageLibrary.loadBundledBitmap(context, bundled)
                    if (bBmp != null) {
                        mutatePage { cur -> cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), bBmp, pos, sz)) }
                        return bundled.name
                    }
                }

                // Tier 2: Bundled 514 Class 9-12 Science Diagrams
                val sciHit = ScienceImageLibrary.search(context, name, limit = 1).firstOrNull()
                if (sciHit != null && name.trim().lowercase().split(Regex("\\s+")).any { tok -> tok.length >= 4 && sciHit.title.lowercase().contains(tok) }) {
                    val sciBmp = ScienceImageLibrary.loadBitmap(context, sciHit)
                    if (sciBmp != null) {
                        mutatePage { cur -> cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), sciBmp, pos, sz)) }
                        return sciHit.title
                    }
                }

                // Tier 3: Live Wikipedia/Wikimedia real image fetch + ~5KB local cache
                val online = com.rocksky.msboard.utils.BlueprintImageLibrary.fetchOnlineRealBitmap(context, name)
                if (online != null) {
                    mutatePage { cur -> cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), online.second, pos, sz)) }
                    return online.first
                }

                // Tier 4: Offline 3D-shaded BlueprintRenderer fallback
                val entry = AiBlueprintEngine.search(query = name, limit = 1).firstOrNull() ?: return null
                val curBg = currentPage.background
                val darkBg = curBg == BoardBackground.DARK_SLATE || curBg == BoardBackground.BLACKBOARD
                val bmp = com.rocksky.msboard.ai.BlueprintRenderer.renderBlueprintBitmap(
                    entry = entry,
                    sizePx = 512,
                    darkBoard = darkBg,
                    showLabels = showLabels
                )
                mutatePage { cur -> cur.copy(images = cur.images + BoardImageItem(System.nanoTime(), bmp, pos, sz)) }
                return entry.name
            }
            override fun clearCurrentPage() {
                mutatePage { cur ->
                    cur.copy(strokes = emptyList(), textItems = emptyList(), models3D = emptyList(), sketchfabModels = emptyList(), images = emptyList())
                }
            }
            override fun insert3DModel(kind: Model3DKind) {
                mutatePage { cur ->
                    cur.copy(models3D = cur.models3D + Board3DObject(System.nanoTime(), kind, Offset(640f, 340f)))
                }
            }
            override fun insertSketchfabModel(uid: String, title: String, embedUrl: String) {
                mutatePage { cur ->
                    cur.copy(
                        sketchfabModels = cur.sketchfabModels + BoardSketchfabModel(System.nanoTime(), uid, title, embedUrl, Offset(300f, 140f), isLocked = true)
                    )
                }
            }
            override fun insertSketchfabModelAt(uid: String, title: String, embedUrl: String, xPx: Float, yPx: Float, widthDp: Float, heightDp: Float, locked: Boolean, slideNormX: Float?, slideNormY: Float?, slideNormW: Float?, slideNormH: Float?) {
                mutatePage { cur ->
                    cur.copy(
                        sketchfabModels = cur.sketchfabModels + BoardSketchfabModel(
                            id = System.nanoTime(),
                            uid = uid,
                            title = title,
                            embedUrl = embedUrl,
                            position = Offset(xPx, yPx),
                            widthDp = widthDp.coerceIn(180f, 720f),
                            heightDp = heightDp.coerceIn(150f, 540f),
                            isLocked = locked,
                            slideNormX = slideNormX,
                            slideNormY = slideNormY,
                            slideNormW = slideNormW,
                            slideNormH = slideNormH
                        )
                    )
                }
            }
            override fun insertMap(query: String, x: Float, y: Float): String? {
                val found = MapsToolHelper.findAndDecodeMap(context, query) ?: return null
                val m = getBoardMetrics()
                val mapDp = (minOf(m.safeWidth * 0.52f, m.safeHeight * 0.82f) / m.density).coerceIn(140f, 360f)
                val mapPx = mapDp * m.density
                val clampedPos = Offset(
                    x.coerceIn(m.safeLeft, (m.safeRight - mapPx).coerceAtLeast(m.safeLeft)),
                    y.coerceIn(m.safeTop, (m.safeBottom - mapPx).coerceAtLeast(m.safeTop))
                )
                mutatePage { cur ->
                    cur.copy(
                        images = cur.images + BoardImageItem(
                            id = System.nanoTime(),
                            bitmap = found.second,
                            position = clampedPos,
                            sizeDp = mapDp
                        )
                    )
                }
                return found.first
            }
            override fun undoAction(): Boolean {
                val cur = pages[currentPageIdx]
                val prevSnap = cur.undoHistory.lastOrNull() ?: return false
                pages[currentPageIdx] = cur.restoreSnapshot(prevSnap).copy(
                    undoHistory = cur.undoHistory.dropLast(1),
                    redoHistory = (cur.redoHistory + cur.toSnapshot()).takeLast(40)
                )
                return true
            }
            override fun redoAction(): Boolean {
                val cur = pages[currentPageIdx]
                val nextSnap = cur.redoHistory.lastOrNull() ?: return false
                pages[currentPageIdx] = cur.restoreSnapshot(nextSnap).copy(
                    undoHistory = (cur.undoHistory + cur.toSnapshot()).takeLast(40),
                    redoHistory = cur.redoHistory.dropLast(1)
                )
                return true
            }
            override fun setActiveDockTool(toolName: String, penModeName: String?) {
                val t = runCatching { DockTool.valueOf(toolName.trim().uppercase()) }.getOrNull()
                if (t != null) activeTool = t
                if (!penModeName.isNullOrBlank()) {
                    val m = runCatching { PenInputMode.valueOf(penModeName.trim().uppercase()) }.getOrNull()
                    if (m != null) {
                        penInputMode = m
                        activeTool = DockTool.PEN
                    }
                }
            }
            override fun moveItem(itemType: String, id: Long, dx: Float, dy: Float): Boolean {
                val cur0 = pages[currentPageIdx]
                val delta = Offset(dx, dy)
                return when (itemType.lowercase()) {
                    "text" -> {
                        val found = cur0.textItems.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(textItems = cur.textItems.map { if (it.id == id) it.copy(position = it.position + delta) else it }) }
                        found
                    }
                    "image" -> {
                        val found = cur0.images.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(images = cur.images.map { if (it.id == id) it.copy(position = it.position + delta) else it }) }
                        found
                    }
                    "3d" -> {
                        val found = cur0.sketchfabModels.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(sketchfabModels = cur.sketchfabModels.map { if (it.id == id) it.copy(position = it.position + delta) else it }) }
                        found
                    }
                    else -> {
                        val found = cur0.strokes.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(strokes = cur.strokes.map { if (it.id == id) it.copy(points = it.points.map { p -> p + delta }) else it }) }
                        found
                    }
                }
            }
            override fun resizeItem(itemType: String, id: Long, scale: Float): Boolean {
                val cur0 = pages[currentPageIdx]
                val sc = scale.coerceIn(0.35f, 3.0f)
                return when (itemType.lowercase()) {
                    "text" -> {
                        val found = cur0.textItems.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(textItems = cur.textItems.map { if (it.id == id) it.copy(fontSizeSp = (it.fontSizeSp * sc).coerceIn(10f, 64f)) else it }) }
                        found
                    }
                    "image" -> {
                        val found = cur0.images.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(images = cur.images.map { if (it.id == id) it.copy(sizeDp = (it.sizeDp * sc).coerceIn(80f, 640f)) else it }) }
                        found
                    }
                    "3d" -> {
                        val found = cur0.sketchfabModels.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(sketchfabModels = cur.sketchfabModels.map { if (it.id == id) it.copy(widthDp = (it.widthDp * sc).coerceIn(180f, 820f), heightDp = (it.heightDp * sc).coerceIn(140f, 600f)) else it }) }
                        found
                    }
                    else -> {
                        val found = cur0.strokes.any { it.id == id }
                        if (found) {
                            mutatePage { cur ->
                                cur.copy(strokes = cur.strokes.map { s ->
                                    if (s.id == id && s.points.isNotEmpty()) {
                                        val cx = s.points.map { it.x }.average().toFloat()
                                        val cy = s.points.map { it.y }.average().toFloat()
                                        s.copy(points = s.points.map { p -> Offset(cx + (p.x - cx) * sc, cy + (p.y - cy) * sc) })
                                    } else s
                                })
                            }
                        }
                        found
                    }
                }
            }
            override fun recolorItem(itemType: String, id: Long, color: Color): Boolean {
                val cur0 = pages[currentPageIdx]
                return if (itemType.lowercase() == "text") {
                    val found = cur0.textItems.any { it.id == id }
                    if (found) mutatePage { cur -> cur.copy(textItems = cur.textItems.map { if (it.id == id) it.copy(color = color) else it }) }
                    found
                } else {
                    val found = cur0.strokes.any { it.id == id }
                    if (found) mutatePage { cur -> cur.copy(strokes = cur.strokes.map { if (it.id == id) it.copy(color = color) else it }) }
                    found
                }
            }
            override fun duplicateItem(itemType: String, id: Long): Boolean {
                val cur0 = pages[currentPageIdx]
                return if (itemType.lowercase() == "text") {
                    val item = cur0.textItems.firstOrNull { it.id == id } ?: return false
                    mutatePage { cur -> cur.copy(textItems = cur.textItems + item.copy(id = System.nanoTime(), position = item.position + Offset(28f, 28f))) }
                    true
                } else {
                    val s = cur0.strokes.firstOrNull { it.id == id } ?: return false
                    mutatePage { cur -> cur.copy(strokes = cur.strokes + s.copy(id = System.nanoTime(), points = s.points.map { it + Offset(28f, 28f) })) }
                    true
                }
            }
            override fun lockItem(itemType: String, id: Long, locked: Boolean): Boolean {
                val cur0 = pages[currentPageIdx]
                return if (itemType.lowercase() == "text") {
                    val found = cur0.textItems.any { it.id == id }
                    if (found) mutatePage { cur -> cur.copy(textItems = cur.textItems.map { if (it.id == id) it.copy(isLocked = locked) else it }) }
                    found
                } else {
                    val found = cur0.strokes.any { it.id == id }
                    if (found) mutatePage { cur -> cur.copy(strokes = cur.strokes.map { if (it.id == id) it.copy(isLocked = locked) else it }) }
                    found
                }
            }
            override fun setZoomPan(zoom: Float, pan: Offset) {
                pageZooms[pages[currentPageIdx].id] = zoom
                pagePans[pages[currentPageIdx].id] = pan
            }
            override fun toggleSplitMode(enabled: Boolean) {
                splitMode = enabled
            }
            override fun openUtilityTool(toolName: String, arg: String) {
                when (toolName.lowercase()) {
                    "timer", "stopwatch" -> showStopwatchWin = true
                    "calculator" -> showCalculator = true
                    "picker" -> showPicker = true
                    "scoreboard" -> showScoreboard = true
                    "spotlight" -> showSpotlight = !showSpotlight
                    "curtain" -> showCurtain = !showCurtain
                    "browser" -> showBrowserWin = true
                    "maps" -> showMapsWin = true
                    "games" -> showGamesWin = true
                    "dice" -> showDiceWin = true
                    "perfect_circle" -> showPerfectCircle = true
                    "periodic_table" -> showPeriodicTable = true
                    "close_periodic_table" -> showPeriodicTable = false
                    "science_lab" -> showScienceLab = true
                    "close_science_lab" -> showScienceLab = false
                    "capture" -> showCaptureWin = true
                    "ruler" -> showRuler = !showRuler
                    "protractor" -> showProtractor = !showProtractor
                    "setsquare" -> showSetSquare = !showSetSquare
                    "compass" -> showCompass = !showCompass
                    "plotter" -> showPlotter = !showPlotter
                    "presentation" -> presentationMode = !presentationMode
                    "close_stopwatch", "close_timer" -> showStopwatchWin = false
                    "close_calculator" -> showCalculator = false
                    "close_picker" -> showPicker = false
                    "close_scoreboard" -> showScoreboard = false
                    "close_browser" -> showBrowserWin = false
                    "close_maps" -> showMapsWin = false
                    "close_games" -> showGamesWin = false
                    "close_dice" -> showDiceWin = false
                    "close_perfect_circle" -> showPerfectCircle = false
                    "close_all" -> {
                        showStopwatchWin = false; showCalculator = false; showPicker = false
                        showScoreboard = false; showBrowserWin = false; showMapsWin = false
                        showGamesWin = false; showDiceWin = false; showPerfectCircle = false
                    }
                }
            }
            override fun controlStopwatch(action: String, autoStopAfterSec: Int?) {
                showStopwatchWin = true
                stopwatchControlState = StopwatchControlState(System.nanoTime(), action, autoStopAfterSec)
            }
            override fun deleteItem(itemType: String, id: Long): Boolean {
                val cur0 = pages[currentPageIdx]
                return when (itemType.lowercase()) {
                    "text" -> {
                        val found = cur0.textItems.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(textItems = cur.textItems.filterNot { it.id == id }) }
                        found
                    }
                    "image" -> {
                        val found = cur0.images.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(images = cur.images.filterNot { it.id == id }) }
                        found
                    }
                    "3d" -> {
                        val found = cur0.sketchfabModels.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(sketchfabModels = cur.sketchfabModels.filterNot { it.id == id }) }
                        found
                    }
                    else -> {
                        val found = cur0.strokes.any { it.id == id }
                        if (found) mutatePage { cur -> cur.copy(strokes = cur.strokes.filterNot { it.id == id }) }
                        found
                    }
                }
            }
            override fun getStrokePointsJson(strokeId: Long): String {
                val cur = pages[currentPageIdx]
                val target = if (strokeId > 0L) {
                    cur.strokes.firstOrNull { it.id == strokeId }
                } else {
                    cur.strokes.filter { it.points.size >= 4 }.maxByOrNull { s ->
                        val w = (s.points.maxOf { it.x } - s.points.minOf { it.x })
                        val h = (s.points.maxOf { it.y } - s.points.minOf { it.y })
                        w * h
                    }
                } ?: return "[]"
                val arr = org.json.JSONArray()
                val step = (target.points.size / 180).coerceAtLeast(1)
                var idx = 0
                while (idx < target.points.size) {
                    val pt = target.points[idx]
                    arr.put(org.json.JSONArray().put(pt.x.toDouble()).put(pt.y.toDouble()))
                    idx += step
                }
                return arr.toString()
            }
            override fun getBoardContextJson(): String {
                val cur = pages[currentPageIdx]
                val root = org.json.JSONObject()
                val m = getBoardMetrics()
                root.put("canvas", "${m.widthPx.toInt()}x${m.heightPx.toInt()}")
                root.put("density", m.density.toDouble())
                val maxDiagDp = (minOf(m.safeWidth * 0.48f, m.safeHeight * 0.78f) / m.density).coerceIn(120f, 340f).toInt()
                root.put("safe_area", org.json.JSONObject()
                    .put("left", m.safeLeft.toInt())
                    .put("top", m.safeTop.toInt())
                    .put("right", m.safeRight.toInt())
                    .put("bottom", m.safeBottom.toInt())
                    .put("max_diagram_size_dp", maxDiagDp))
                root.put("left_column_x", "${m.safeLeft.toInt()}..${(m.widthPx * 0.49f).toInt()}")
                root.put("right_column_center", org.json.JSONObject()
                    .put("cx", (m.widthPx * 0.74f).toInt())
                    .put("cy", (m.safeTop + m.safeHeight * 0.45f).toInt()))
                root.put("page", currentPageIdx + 1)
                root.put("total_pages", pages.size)
                val darkBg = isDarkBoardPage(cur)
                root.put("background", cur.background.name)
                root.put("is_dark_background", darkBg)
                root.put("active_pen_color", if (isRainbowColor) "rainbow" else String.format("#%06X", 0xFFFFFF and activeColor.hashCode()))
                root.put("recommended_colors", if (darkBg) org.json.JSONArray(listOf("white", "yellow", "cyan", "lime", "orange", "pink", "rainbow")) else org.json.JSONArray(listOf("black", "blue", "red", "green", "purple", "orange", "rainbow")))

                val sArr = org.json.JSONArray()
                cur.strokes.takeLast(45).forEach { s ->
                    if (s.points.isNotEmpty()) {
                        val minX = s.points.minOf { it.x }
                        val minY = s.points.minOf { it.y }
                        val maxX = s.points.maxOf { it.x }
                        val maxY = s.points.maxOf { it.y }
                        val cx = s.points.map { it.x }.average().toFloat()
                        val cy = s.points.map { it.y }.average().toFloat()
                        val minR = s.points.minOf { kotlin.math.hypot(it.x - cx, it.y - cy) }
                        val so = org.json.JSONObject()
                        so.put("id", s.id)
                        so.put("minX", minX.toInt())
                        so.put("minY", minY.toInt())
                        so.put("maxX", maxX.toInt())
                        so.put("maxY", maxY.toInt())
                        so.put("cx", cx.toInt())
                        so.put("cy", cy.toInt())
                        so.put("inscribedR", minR.toInt())
                        so.put("width", s.width.toInt())
                        sArr.put(so)
                    }
                }
                root.put("strokes", sArr)

                val tArr = org.json.JSONArray()
                cur.textItems.forEach { t ->
                    val to = org.json.JSONObject()
                    to.put("id", t.id)
                    to.put("text", t.text)
                    to.put("x", t.position.x.toInt())
                    to.put("y", t.position.y.toInt())
                    to.put("fontSize", t.fontSizeSp.toInt())
                    to.put("hasBg", t.bgColor != null)
                    tArr.put(to)
                }
                root.put("text_items", tArr)

                val mArr = org.json.JSONArray()
                cur.sketchfabModels.forEach { m ->
                    val mo = org.json.JSONObject()
                    mo.put("id", m.id)
                    mo.put("title", m.title)
                    mo.put("x", m.position.x.toInt())
                    mo.put("y", m.position.y.toInt())
                    mo.put("w", m.widthDp.toInt())
                    mo.put("h", m.heightDp.toInt())
                    mArr.put(mo)
                }
                root.put("models_3d", mArr)

                val imgArr = org.json.JSONArray()
                cur.images.forEach { im ->
                    val imo = org.json.JSONObject()
                    imo.put("id", im.id)
                    imo.put("x", im.position.x.toInt())
                    imo.put("y", im.position.y.toInt())
                    imo.put("sizeDp", im.sizeDp.toInt())
                    imo.put("widthPx", im.bitmap.width)
                    imo.put("heightPx", im.bitmap.height)
                    imgArr.put(imo)
                }
                root.put("images", imgArr)
                val maxUsedY = maxOf(
                    cur.textItems.maxOfOrNull { it.position.y + 48f } ?: 78f,
                    cur.strokes.flatMap { it.points }.maxOfOrNull { it.y + 24f } ?: 78f,
                    cur.images.maxOfOrNull { it.position.y + it.sizeDp * 0.75f } ?: 78f
                )
                val freeHintX = if (maxUsedY < 460f) 110 else 660
                val freeHintY = if (maxUsedY < 460f) maxUsedY.toInt().coerceAtLeast(80) else 85
                root.put("free_space_hint", org.json.JSONObject().put("x", freeHintX).put("y", freeHintY))
                return root.toString()
            }
            override fun getBoardMetrics(): BoardMetrics {
                val w = if (boardViewportSize.width > 100) boardViewportSize.width.toFloat() else 1280f
                val h = if (boardViewportSize.height > 100) boardViewportSize.height.toFloat() else 720f
                return BoardMetrics(w, h, localDensityValue.coerceIn(1f, 4f))
            }
            override suspend fun flushBoardAnimations() {
                aiAnimator.flushAndWait()
            }
            override fun captureBoardImageBase64(): String? {
                return runCatching {
                    val m = getBoardMetrics()
                    val idx = currentPageIdx.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
                    val pageSnap = pages.getOrNull(idx) ?: return null
                    val outW = 1280
                    val outH = ((1280f * (m.heightPx / m.widthPx.coerceAtLeast(1f))).toInt()).coerceIn(600, 960)
                    val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                    val canvas = android.graphics.Canvas(bmp)
                    BoardExporter.drawPageToCanvas(
                        canvas = canvas,
                        page = pageSnap,
                        w = outW,
                        h = outH,
                        srcWidthPx = m.widthPx.toInt(),
                        srcHeightPx = m.heightPx.toInt()
                    )
                    val baos = java.io.ByteArrayOutputStream()
                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                    bmp.recycle()
                    android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
                }.getOrNull()
            }
            override suspend fun sendPptToClass(classNameOrId: String?, pptTitle: String): String {
                val targetCls = if (!classNameOrId.isNullOrBlank()) {
                    val q = classNameOrId.lowercase().replace("class", "").trim()
                    classroomRepo.classes.firstOrNull {
                        it.id.equals(q, true) || it.className.lowercase().contains(q) || q.contains(it.className.lowercase())
                    } ?: classroomRepo.classes.firstOrNull()
                } else {
                    classroomRepo.classes.firstOrNull()
                } ?: return """{"status":"error","message":"No classroom configured"}"""

                val rawTitle = pptTitle.trim().ifBlank {
                    pages.firstOrNull()?.textItems?.firstOrNull()?.text?.trim()?.take(28)
                        ?: pages.firstOrNull()?.title?.trim()?.take(28)
                        ?: "Board Notes"
                }
                val shortTitle = rawTitle.split(Regex("\\s+")).filter { it.isNotBlank() }.take(4).joinToString(" ").ifBlank { "Board Notes" }
                val res = classroomRepo.sendBoardPagesAsCompressedPdf(
                    classId = targetCls.id,
                    pages = pages.toList(),
                    titleInput = shortTitle,
                    qualityP = 480,
                    srcWidthPx = boardViewportSize.width,
                    srcHeightPx = boardViewportSize.height
                )
                return res.fold(
                    onSuccess = { msg ->
                        org.json.JSONObject()
                            .put("status", "sent")
                            .put("class", "Class ${targetCls.className}")
                            .put("title", shortTitle)
                            .put("pages", pages.size)
                            .put("detail", msg)
                            .toString()
                    },
                    onFailure = { err ->
                        org.json.JSONObject()
                            .put("status", "error")
                            .put("message", err.message ?: "Failed to send PPT")
                            .toString()
                    }
                )
            }
            override fun exportPresentation(): String {
                val f = PptxExporter.exportSlidesToPptxAndShare(
                    context = context,
                    pages = pages.toList(),
                    srcWidthPx = boardViewportSize.width,
                    srcHeightPx = boardViewportSize.height
                )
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
        val wScale = maxWidth.value / 1120f
        val hScale = maxHeight.value / 640f
        val uiScale = kotlin.math.min(wScale, hScale).coerceIn(0.62f, 1.45f)
        val dockH = (54f * uiScale * dockBarScale * dockBreadthScale).coerceIn(40f, 92f).dp
        val sqSize = dockH
        val iconSz = (21f * uiScale * dockBarScale * dockBtnScale).coerceIn(13f, (dockH.value - 18f).coerceAtLeast(15f)).dp
        val labelSp = (9f * uiScale * dockBarScale * dockBtnScale).coerceIn(7f, 13f).sp
        val popupBottomGap = dockH + (16f * uiScale).dp

        fun geomScreenToBoard(screenPt: Offset): Offset {
            val z = canvasZoom.coerceAtLeast(0.0005f)
            val cx = boardViewportSize.width / 2f
            val cy = boardViewportSize.height / 2f
            return Offset((screenPt.x - cx - canvasPan.x) / z + cx, (screenPt.y - cy - canvasPan.y) / z + cy)
        }
        fun geomStrokeWidth(): Float = (strokeWidth.coerceAtLeast(3.8f) / canvasZoom.coerceAtLeast(0.0005f)).coerceIn(3.5f, 4000f)
        BoardCanvas(
            modifier = Modifier.onSizeChanged { boardViewportSize = it },
            page = currentPage,
            canvasZoom = canvasZoom,
            canvasPan = canvasPan,
            onTransformCanvas = { z, p ->
                val pid = pages[currentPageIdx].id
                pageZooms[pid] = ((pageZooms[pid] ?: 1f) * z).coerceIn(0.0005f, 12f)
                pagePans[pid] = (pagePans[pid] ?: Offset.Zero) + p
            },
            activeTool = activeTool,
            penStyle = penStyle,
            penInputMode = penInputMode,
            highlightBlinkEnabled = highlightBlinkEnabled,
            isRainbowColor = isRainbowColor,
            activeColor = activeColor,
            strokeWidth = strokeWidth,
            penOpacity = penOpacity,
            eraserMode = eraserMode,
            eraserRadiusPx = eraserRadiusPx,
            activeShapeKind = activeShapeKind,
            shapeDashed = shapeDashed,
            splitMode = splitMode,
            palmEraserEnabled = palmEraserEnabled,
            touchLockEnabled = touchLockEnabled,
            pressureSensitivityEnabled = pressureEnabled,
            selectedStrokeId = selectedStrokeId,
            selectedStrokeIds = selectedStrokeIds,
            onSelectStroke = {
                selectedStrokeId = it
                if (it == null) selectedStrokeIds = emptySet() else if (it !in selectedStrokeIds) selectedStrokeIds = setOf(it)
            },
            onSelectStrokes = { ids ->
                selectedStrokeIds = ids
                selectedStrokeId = ids.firstOrNull()
            },
            onTransformSelectedStrokes = { ids, panDelta, scaleFactor, rotDeg ->
                val cur = pages[currentPageIdx]
                val targets = cur.strokes.filter { it.id in ids && !it.isLocked && it.points.isNotEmpty() }
                if (targets.isNotEmpty()) {
                    var minX = Float.MAX_VALUE
                    var minY = Float.MAX_VALUE
                    var maxX = -Float.MAX_VALUE
                    var maxY = -Float.MAX_VALUE
                    for (s in targets) {
                        for (pt in s.points) {
                            if (pt.x < minX) minX = pt.x
                            if (pt.y < minY) minY = pt.y
                            if (pt.x > maxX) maxX = pt.x
                            if (pt.y > maxY) maxY = pt.y
                        }
                    }
                    val cx = (minX + maxX) / 2f
                    val cy = (minY + maxY) / 2f
                    val rad = rotDeg * (kotlin.math.PI.toFloat() / 180f)
                    val cosA = kotlin.math.cos(rad)
                    val sinA = kotlin.math.sin(rad)
                    pages[currentPageIdx] = cur.copy(
                        strokes = cur.strokes.map { s ->
                            if (s.id in ids && !s.isLocked) {
                                s.copy(
                                    points = s.points.map { pt ->
                                        val dx = (pt.x - cx) * scaleFactor
                                        val dy = (pt.y - cy) * scaleFactor
                                        val rx = dx * cosA - dy * sinA
                                        val ry = dx * sinA + dy * cosA
                                        Offset(cx + rx + panDelta.x, cy + ry + panDelta.y)
                                    }
                                )
                            } else s
                        }
                    )
                }
            },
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
            onPenDrawingStateChanged = { active ->
                if (activeTool == DockTool.PEN && penInputMode == PenInputMode.SHAPE_PEN) {
                    isShapePenDrawing = active
                } else {
                    isShapePenDrawing = false
                }
            },
            onAddStroke = { stroke ->
                mutatePage(recordUndo = stroke.penStyle != PenStyle.LASER) { cur ->
                    cur.copy(strokes = cur.strokes + stroke)
                }
                if (activeTool == DockTool.PEN && penInputMode == PenInputMode.SHAPE_PEN && stroke.penStyle != PenStyle.LASER) {
                    shapePenBatch.add(stroke)
                    shapePenTrigger++
                } else if (handwritingEnabled && activeTool == DockTool.PEN && stroke.penStyle != PenStyle.LASER) {
                    pendingInkBatch.add(stroke)
                    inkBatchTrigger++
                }
            },
            onEraseAt = { pt, radius ->
                val cur = pages[currentPageIdx]
                var changed = false
                val nextStrokes = mutableListOf<BoardStroke>()
                for (stroke in cur.strokes) {
                    if (stroke.isLocked || stroke.points.isEmpty()) {
                        nextStrokes.add(stroke)
                        continue
                    }
                    // Densify long segments so straight lines & shapes split cleanly at the exact eraser boundary
                    val densePts = mutableListOf<Offset>()
                    val denseWidths = mutableListOf<Float>()
                    val hasW = stroke.pointWidths.size == stroke.points.size
                    for (i in stroke.points.indices) {
                        val p0 = stroke.points[i]
                        val w0 = if (hasW) stroke.pointWidths[i] else stroke.width
                        densePts.add(p0)
                        if (hasW) denseWidths.add(w0)
                        if (i < stroke.points.lastIndex) {
                            val p1 = stroke.points[i + 1]
                            val w1 = if (hasW) stroke.pointWidths[i + 1] else stroke.width
                            val segLen = hypot(p1.x - p0.x, p1.y - p0.y)
                            if (segLen > 10f) {
                                val steps = (segLen / 8f).toInt().coerceIn(2, 48)
                                for (s in 1 until steps) {
                                    val t = s.toFloat() / steps
                                    densePts.add(Offset(p0.x + (p1.x - p0.x) * t, p0.y + (p1.y - p0.y) * t))
                                    if (hasW) denseWidths.add(w0 + (w1 - w0) * t)
                                }
                            }
                        }
                    }

                    val anyHit = densePts.any { p -> hypot(p.x - pt.x, p.y - pt.y) <= radius }
                    if (!anyHit) {
                        nextStrokes.add(stroke)
                        continue
                    }
                    changed = true
                    var curPts = mutableListOf<Offset>()
                    var curW = mutableListOf<Float>()
                    for (i in densePts.indices) {
                        val p = densePts[i]
                        if (hypot(p.x - pt.x, p.y - pt.y) > radius) {
                            curPts.add(p)
                            if (hasW) curW.add(denseWidths[i])
                        } else if (curPts.isNotEmpty()) {
                            if (curPts.size >= 2) {
                                nextStrokes.add(stroke.copy(
                                    id = System.nanoTime() + nextStrokes.size,
                                    points = curPts,
                                    pointWidths = if (hasW) curW else emptyList(),
                                    isGeometric = false
                                ))
                            }
                            curPts = mutableListOf()
                            curW = mutableListOf()
                        }
                    }
                    if (curPts.size >= 2) {
                        nextStrokes.add(stroke.copy(
                            id = System.nanoTime() + nextStrokes.size,
                            points = curPts,
                            pointWidths = if (hasW) curW else emptyList(),
                            isGeometric = false
                        ))
                    }
                }
                val filtered3D = cur.models3D.filterNot { m ->
                    !m.isLocked && hypot(m.center.x - pt.x, m.center.y - pt.y) <= radius + 40f
                }
                if (changed || filtered3D.size != cur.models3D.size) {
                    val nowErase = System.currentTimeMillis()
                    val shouldPushUndo = nowErase - lastEraseUndoMs > 450L
                    if (shouldPushUndo) lastEraseUndoMs = nowErase
                    mutatePage(recordUndo = shouldPushUndo) {
                        it.copy(strokes = nextStrokes, models3D = filtered3D)
                    }
                }
            },
            onExpireLasers = { now ->
                mutatePage(recordUndo = false) { cur ->
                    val activeOnly = cur.strokes.filter {
                        val age = now - it.createdAtMs
                        (it.penStyle != PenStyle.LASER || age < 2200L) && (!it.blinkFade || age < 10_000L)
                    }
                    if (activeOnly.size != cur.strokes.size) cur.copy(strokes = activeOnly) else cur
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
                mutatePage { cur -> cur.copy(sketchfabModels = cur.sketchfabModels.filterNot { it.id == id }) }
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
                mutatePage { cur -> cur.copy(textItems = cur.textItems.filterNot { it.id == id }) }
            },
            onMoveImage = { id, delta ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    images = cur.images.map { img ->
                        if (img.id == id && !img.isLocked) img.copy(position = img.position + delta) else img
                    }
                )
            },
            onScaleImage = { id, scale ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    images = cur.images.map { img ->
                        if (img.id == id && !img.isLocked) img.copy(sizeDp = (img.sizeDp * scale).coerceIn(140f, 920f)) else img
                    }
                )
            },
            onMoveMedia = { id, delta ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    mediaItems = cur.mediaItems.map { m ->
                        if (m.id == id && !m.isLocked) m.copy(position = m.position + delta) else m
                    }
                )
            },
            onResizeMedia = { id, deltaDp ->
                val cur = pages[currentPageIdx]
                pages[currentPageIdx] = cur.copy(
                    mediaItems = cur.mediaItems.map { m ->
                        if (m.id == id && !m.isLocked) {
                            m.copy(
                                widthDp = (m.widthDp + deltaDp).coerceIn(180f, 820f),
                                heightDp = (m.heightDp + deltaDp * 0.62f).coerceIn(140f, 540f)
                            )
                        } else m
                    }
                )
            },
            onToggleLockMedia = { id ->
                mutatePage { cur ->
                    cur.copy(mediaItems = cur.mediaItems.map { if (it.id == id) it.copy(isLocked = !it.isLocked) else it })
                }
            },
            onDeleteMedia = { id ->
                mutatePage { cur ->
                    cur.copy(mediaItems = cur.mediaItems.filterNot { it.id == id })
                }
            },
            aiActiveStroke = aiAnimator.activeStroke,
            aiActiveText = aiAnimator.activeText,
            aiPencilPosition = aiAnimator.pencilPosition
        )

        if (showSpotlight) SpotlightOverlay()
        offlineShapePicker?.let { picker ->
            OfflineShapePickerOverlay(
                picker = picker,
                canvasZoom = canvasZoom,
                canvasPan = canvasPan,
                boardViewportSize = boardViewportSize,
                activeColor = activeColor,
                strokeWidth = strokeWidth,
                isRainbowColor = isRainbowColor,
                pages = pages,
                currentPageIdx = currentPageIdx,
                mutatePage = { transform -> mutatePage(transform = transform) },
                onDismiss = { offlineShapePicker = null },
                onToast = { shapePenToast = it }
            )
        }

        shapePenToast?.let { toast ->
            val isAnalyzing = toast == "__ANALYZING__"
            val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "shapeAiAnim")
            val spinDeg by inf.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(2200, easing = androidx.compose.animation.core.LinearEasing)
                ),
                label = "shapeSpin"
            )
            val pulseScale by inf.animateFloat(
                initialValue = 0.88f,
                targetValue = 1.12f,
                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                    androidx.compose.animation.core.tween(680),
                    androidx.compose.animation.core.RepeatMode.Reverse
                ),
                label = "shapePulse"
            )
            var dotPhase by remember(isAnalyzing) { mutableIntStateOf(1) }
            LaunchedEffect(isAnalyzing) {
                while (isAnalyzing) {
                    delay(320L)
                    dotPhase = (dotPhase % 3) + 1
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp)
                    .shadow(14.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x440EA5E9))
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xEB0D1B30), Color(0xF0172554))))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(Color(0xCCFFFFFF), Color(0x8838BDF8))),
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            if (isAnalyzing) {
                                rotationZ = spinDeg
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                        }
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val r = size.minDimension * 0.44f
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx, cy - r)
                        quadraticBezierTo(cx, cy, cx + r, cy)
                        quadraticBezierTo(cx, cy, cx, cy + r)
                        quadraticBezierTo(cx, cy, cx - r, cy)
                        quadraticBezierTo(cx, cy, cx, cy - r)
                        close()
                    }
                    drawPath(p, Color(0xFF38BDF8))
                }
                Text(
                    text = if (isAnalyzing) "Analyzing Shape" + ".".repeat(dotPhase) else toast,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (showCurtain) ScreenCurtainOverlay()
        if (showRuler) {
            DraggableRulerOverlay(onDrawLine = { p1, p2 ->
                val bp1 = geomScreenToBoard(p1)
                val bp2 = geomScreenToBoard(p2)
                mutatePage { cur ->
                    cur.copy(strokes = cur.strokes + BoardStroke(System.nanoTime(), listOf(bp1, bp2), adaptColorForBoard(activeColor, cur), geomStrokeWidth(), isGeometric = true, isRainbow = isRainbowColor))
                }
            })
        }
        if (showProtractor) {
            DraggableProtractorOverlay(onStampAngle = { origin, deg, len ->
                val rad = Math.toRadians(deg.toDouble())
                val pBase = geomScreenToBoard(Offset(origin.x - len, origin.y))
                val bOrigin = geomScreenToBoard(origin)
                val pRay = geomScreenToBoard(Offset((origin.x - len * kotlin.math.cos(rad)).toFloat(), (origin.y - len * kotlin.math.sin(rad)).toFloat()))
                mutatePage { cur ->
                    val drawCol = adaptColorForBoard(activeColor, cur)
                    cur.copy(
                        strokes = cur.strokes + BoardStroke(System.nanoTime(), listOf(pBase, bOrigin, pRay), drawCol, geomStrokeWidth(), isGeometric = true, isRainbow = isRainbowColor),
                        textItems = cur.textItems + BoardTextItem(System.nanoTime(), "${deg.toInt()}°", Offset(bOrigin.x - 40f, bOrigin.y - 36f), drawCol, 16f, true)
                    )
                }
            })
        }
        if (eraserSizePreviewActive) {
            val previewDiameterDp = (eraserRadiusPx * 1.45f).coerceIn(26f, 210f).dp
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Flat3DEraserPuckView(sizeDp = previewDiameterDp)
                Text(
                    text = "${eraserRadiusPx.toInt()} px",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC1E293B))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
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
        if (showSetSquare) {
            DraggableSetSquareOverlay(onStampTriangle = { pts ->
                val bPts = pts.map { geomScreenToBoard(it) }
                mutatePage { cur ->
                    cur.copy(strokes = cur.strokes + BoardStroke(System.nanoTime(), bPts, adaptColorForBoard(activeColor, cur), geomStrokeWidth(), isGeometric = true, isRainbow = isRainbowColor))
                }
            })
        }
        if (showCompass) {
            InteractiveCompassOverlay(
                onDrawCircle = { center, rad ->
                    val bCenter = geomScreenToBoard(center)
                    val bRad = rad / canvasZoom.coerceAtLeast(0.0005f)
                    val pts = (0..72).map { i ->
                        val a = (2.0 * Math.PI * i / 72.0).toFloat()
                        Offset(bCenter.x + bRad * kotlin.math.cos(a), bCenter.y + bRad * kotlin.math.sin(a))
                    }
                    mutatePage { cur ->
                        cur.copy(strokes = cur.strokes + BoardStroke(System.nanoTime(), pts, adaptColorForBoard(activeColor, cur), geomStrokeWidth(), isGeometric = true, isRainbow = isRainbowColor))
                    }
                },
                onDrawArc = { arcPts ->
                    val bPts = arcPts.map { geomScreenToBoard(it) }
                    mutatePage { cur ->
                        cur.copy(strokes = cur.strokes + BoardStroke(System.nanoTime(), bPts, adaptColorForBoard(activeColor, cur), geomStrokeWidth(), isGeometric = true, isRainbow = isRainbowColor))
                    }
                }
            )
        }
        if (showTimer) FloatingTimerWidget(onClose = { showTimer = false })
        if (showCalculator) {
            CalculatorToolWindow(
                onPinToBoard = { text ->
                    mutatePage { cur ->
                        cur.copy(textItems = cur.textItems + BoardTextItem(System.nanoTime(), text, Offset(320f, 220f), MsColors.SelectBlue, 20f, true))
                    }
                },
                onClose = { showCalculator = false }
            )
        }
        if (showStopwatchWin) {
            StopwatchToolWindow(controlState = stopwatchControlState, onClose = { showStopwatchWin = false })
        }
        if (showScoreboard) {
            PointsCounterToolWindow(onClose = { showScoreboard = false })
        }
        if (showBrowserWin) {
            BrowserPopupWindow(
                onClose = { showBrowserWin = false },
                onImportImage = { bmp ->
                    mutatePage { cur ->
                        cur.copy(
                            images = cur.images + BoardImageItem(
                                id = System.nanoTime(),
                                bitmap = bmp,
                                position = Offset(280f, 140f),
                                sizeDp = 280f
                            )
                        )
                    }
                    bgSavedToast = "Image imported to board!"
                },
                modifier = Modifier.align(Alignment.Center)
            )
        }
        if (showMapsWin) {
            MapsToolWindow(
                onAttachMapToBoard = { countryName, mapBmp ->
                    mutatePage { cur ->
                        cur.copy(
                            images = cur.images + BoardImageItem(
                                id = System.nanoTime(),
                                bitmap = mapBmp,
                                position = Offset(180f, 50f),
                                sizeDp = 500f
                            )
                        )
                    }
                    showMapsWin = false
                    bgSavedToast = "$countryName Map Attached!"
                },
                onClose = { showMapsWin = false }
            )
        }
        if (showGamesWin) {
            GamesHubToolWindow(onClose = { showGamesWin = false })
        }
        if (showDiceWin) {
            DiceRollerToolWindow(onClose = { showDiceWin = false })
        }
        if (showPicker) {
            RandomPickerToolWindow(onClose = { showPicker = false })
        }
        if (showCaptureWin) {
            CaptureScreenToolWindow(
                pages = pages.toList(),
                currentPageIdx = currentPageIdx,
                onClose = { showCaptureWin = false }
            )
        }
        if (showPeriodicTable) {
            PeriodicTableOverlay(
                onInsertElements = { bitmaps ->
                    if (bitmaps.isNotEmpty()) {
                        mutatePage { cur ->
                            val newImgs = bitmaps.mapIndexed { idx, bmp ->
                                val col = idx % 4
                                val row = idx / 4
                                BoardImageItem(
                                    id = System.nanoTime() + idx,
                                    bitmap = bmp,
                                    position = Offset(280f + col * 195f, 150f + row * 210f),
                                    sizeDp = 155f
                                )
                            }
                            cur.copy(images = cur.images + newImgs)
                        }
                        activeTool = DockTool.SELECT
                    }
                    showPeriodicTable = false
                },
                onClose = { showPeriodicTable = false }
            )
        }
        if (showScienceLab) {
            ScienceLabOverlay(
                onClose = { showScienceLab = false }
            )
        }

        if (showPerfectCircle) {
            val curBg = pages[currentPageIdx].background
            val darkB = curBg == BoardBackground.DARK_SLATE || curBg == BoardBackground.BLACKBOARD
            PerfectCircleBoardOverlay(
                isDarkBoard = darkB,
                onExit = { showPerfectCircle = false }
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


        // Visual Search Side Panel state
        var showVisualSearchPanel by remember { mutableStateOf(false) }
        var visualSearchLoading by remember { mutableStateOf(false) }
        var visualSearchQuery by remember { mutableStateOf("") }
        var visualSearchTitle by remember { mutableStateOf("") }
        var visualSearchSummary by remember { mutableStateOf("") }
        var visualSearchImages by remember { mutableStateOf<List<com.rocksky.msboard.ai.VisualSearchImage>>(emptyList()) }
        var visualSearchAnchorPos by remember { mutableStateOf(Offset(420f, 180f)) }

        // Interactive AI 2D Grapher Popup state
        var showGraphPopup by remember { mutableStateOf(false) }
        var graphLoading by remember { mutableStateOf(false) }
        var graphAnchorPos by remember { mutableStateOf(Offset(420f, 180f)) }
        var graphSpec by remember {
            mutableStateOf(
                com.rocksky.msboard.ai.GraphSpec(
                    title = "Sine Wave: y = sin(x)",
                    expression = "sin(x)",
                    style = com.rocksky.msboard.ai.GraphStyle.TRIG_WAVE,
                    xMin = -6.28f, xMax = 6.28f, yMin = -1.8f, yMax = 1.8f
                )
            )
        }

        // Contextual Select Floating Pill Toolbar below selection box (Color, Search, Flip, Layer, Duplicate, Delete)
        var showSelColorRow by remember(selectedStrokeId, selectedStrokeIds) { mutableStateOf(false) }
        val allSelStrokeIds = selectedStrokeIds.ifEmpty { selectedStrokeId?.let { setOf(it) } ?: emptySet() }
        if (activeTool == DockTool.SELECT && allSelStrokeIds.isNotEmpty()) {
            val selStrokes = currentPage.strokes.filter { it.id in allSelStrokeIds }
            val allSelPts = selStrokes.flatMap { it.points }
            if (selStrokes.isNotEmpty() && allSelPts.isNotEmpty()) {
                val z = canvasZoom.coerceAtLeast(0.0005f)
                val vcx = boardViewportSize.width / 2f
                val vcy = boardViewportSize.height / 2f
                val bMinX = allSelPts.minOf { it.x } - 22f
                val bMaxX = allSelPts.maxOf { it.x } + 22f
                val bMaxY = allSelPts.maxOf { it.y } + 22f
                val scrCenterX = ((bMinX + bMaxX) * 0.5f - vcx) * z + vcx + canvasPan.x
                val scrBottomY = (bMaxY - vcy) * z + vcy + canvasPan.y

                val curDensity = LocalDensity.current
                val barW = with(curDensity) { 336.dp.toPx() }
                val barH = with(curDensity) { 44.dp.toPx() }
                val maxW = with(curDensity) { maxWidth.toPx() }
                val maxH = with(curDensity) { maxHeight.toPx() }
                val dockReserve = with(curDensity) { (dockH + 26.dp).toPx() }
                val padPx = with(curDensity) { 12.dp.toPx() }
                val colorRowH = if (showSelColorRow) with(curDensity) { 46.dp.toPx() } else 0f
                val targetX = (scrCenterX - barW * 0.5f).coerceIn(padPx, (maxW - barW - padPx).coerceAtLeast(padPx))
                val targetY = (scrBottomY + padPx).coerceIn(padPx, (maxH - dockReserve - barH - colorRowH).coerceAtLeast(padPx))

                Column(
                    modifier = Modifier
                        .offset { androidx.compose.ui.unit.IntOffset(targetX.toInt(), targetY.toInt()) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x6600D2FF), spotColor = Color(0x660284C7))
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xEDE0F2FE))))
                            .border(1.2.dp, Brush.verticalGradient(listOf(Color.White, Color(0xAA38BDF8))), RoundedCornerShape(22.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SelectBarPillBtn("Color", selected = showSelColorRow, onClick = {
                            showSelColorRow = !showSelColorRow
                        }) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.rocksky.msboard.R.drawable.sel_glass_color),
                                contentDescription = "Color",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SelectBarPillBtn("Search", onClick = {
                            val bMinY = allSelPts.minOf { it.y }
                            visualSearchAnchorPos = Offset((bMaxX + 40f).coerceAtLeast(120f), bMinY.coerceAtLeast(90f))
                            showVisualSearchPanel = true
                            visualSearchLoading = true
                            visualSearchTitle = ""
                            visualSearchSummary = ""
                            visualSearchImages = emptyList()
                            val capturedStrokes = selStrokes.toList()
                            scope.launch {
                                val b64 = withContext(Dispatchers.Default) {
                                    com.rocksky.msboard.ai.VisualSearchEngine.renderStrokesToBitmapBase64(capturedStrokes)
                                }
                                val curBaseUrl = BoardRepository.loadConfig(context, "ai_base_url").ifBlank { AiToolRouter.DEFAULT_BASE_URL }
                                val analysis = if (b64 != null) {
                                    com.rocksky.msboard.ai.VisualSearchEngine.analyzeSelectionWithAi(
                                        curBaseUrl, aiModelId, aiApiKey, b64
                                    )
                                } else {
                                    com.rocksky.msboard.ai.VisualAnalysisResult("Ms Image", "", "")
                                }
                                visualSearchQuery = analysis.query
                                visualSearchLoading = false
                            }
                        }) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.rocksky.msboard.R.drawable.sel_glass_search),
                                contentDescription = "Search",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SelectBarPillBtn("Graph", onClick = {
                            val bMinY = allSelPts.minOf { it.y }
                            val capturedIds = allSelStrokeIds.toSet()
                            val capturedStrokes = selStrokes.toList()
                            val boxW = (bMaxX - bMinX).coerceAtLeast(280f)
                            val targetPos = Offset(bMinX.coerceAtLeast(40f), (bMinY - 40f).coerceAtLeast(40f))
                            bgSavedToast = "Creating 2D Graph..."
                            scope.launch {
                                val b64 = withContext(Dispatchers.Default) {
                                    com.rocksky.msboard.ai.VisualSearchEngine.renderStrokesToBitmapBase64(capturedStrokes)
                                }
                                val curBaseUrl = BoardRepository.loadConfig(context, "ai_base_url").ifBlank { AiToolRouter.DEFAULT_BASE_URL }
                                val spec = if (b64 != null) {
                                    com.rocksky.msboard.ai.GraphEngine.analyzeHandwritingToGraph(
                                        curBaseUrl, aiModelId, aiApiKey, b64
                                    )
                                } else {
                                    com.rocksky.msboard.ai.GraphSpec(
                                        title = "Linear Graph: y = 2x + 1",
                                        expression = "2*x + 1",
                                        style = com.rocksky.msboard.ai.GraphStyle.LINEAR,
                                        xMin = -6f,
                                        xMax = 6f,
                                        yMin = -10f,
                                        yMax = 10f
                                    )
                                }
                                val bmp = withContext(Dispatchers.Default) {
                                    com.rocksky.msboard.ai.GraphEngine.renderGraphToBitmap(spec, 960, 620)
                                }
                                mutatePage { cur ->
                                    cur.copy(
                                        strokes = cur.strokes.filterNot { it.id in capturedIds },
                                        images = cur.images + BoardImageItem(
                                            id = System.nanoTime(),
                                            bitmap = bmp,
                                            position = targetPos,
                                            sizeDp = (boxW * 0.85f).coerceIn(300f, 460f)
                                        )
                                    )
                                }
                                selectedStrokeId = null
                                selectedStrokeIds = emptySet()
                                bgSavedToast = "2D Graph placed!"
                            }
                        }) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.rocksky.msboard.R.drawable.sel_glass_graph),
                                contentDescription = "Graph",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SelectBarPillBtn("Flip", onClick = {
                            val cxMirror = (bMinX + bMaxX) * 0.5f
                            mutatePage { cur ->
                                cur.copy(strokes = cur.strokes.map { s ->
                                    if (s.id in allSelStrokeIds) {
                                        s.copy(
                                            points = s.points.map { Offset(2f * cxMirror - it.x, it.y) },
                                            pointWidths = s.pointWidths.reversed()
                                        )
                                    } else s
                                })
                            }
                            bgSavedToast = "Flipped horizontally!"
                        }) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.rocksky.msboard.R.drawable.sel_glass_flip),
                                contentDescription = "Flip",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SelectBarPillBtn("Layer", onClick = {
                            var sentBack = false
                            mutatePage { cur ->
                                val selected = cur.strokes.filter { it.id in allSelStrokeIds }
                                val others = cur.strokes.filterNot { it.id in allSelStrokeIds }
                                val alreadyTop = selected.isNotEmpty() && cur.strokes.takeLast(selected.size).map { it.id }.toSet() == allSelStrokeIds
                                sentBack = alreadyTop
                                cur.copy(strokes = if (alreadyTop) selected + others else others + selected)
                            }
                            bgSavedToast = if (sentBack) "Sent to back layer!" else "Brought to front layer!"
                        }) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.rocksky.msboard.R.drawable.sel_glass_layer),
                                contentDescription = "Layer",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SelectBarPillBtn("Duplicate", onClick = {
                            val copies = selStrokes.map { s ->
                                s.copy(id = System.nanoTime() + (s.id % 1000L), points = s.points.map { it + Offset(36f, 36f) })
                            }
                            mutatePage { cur -> cur.copy(strokes = cur.strokes + copies) }
                            val newIds = copies.map { it.id }.toSet()
                            selectedStrokeIds = newIds
                            selectedStrokeId = copies.firstOrNull()?.id
                        }) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.rocksky.msboard.R.drawable.sel_glass_duplicate),
                                contentDescription = "Duplicate",
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        SelectBarPillBtn("Delete", isDanger = true, onClick = {
                            mutatePage { cur -> cur.copy(strokes = cur.strokes.filterNot { it.id in allSelStrokeIds }) }
                            selectedStrokeId = null
                            selectedStrokeIds = emptySet()
                        }) {
                            Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.rocksky.msboard.R.drawable.sel_glass_delete),
                                contentDescription = "Delete",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (showSelColorRow) {
                        val quickColors = listOf(
                            Color.White, Color(0xFF00D2FF), Color(0xFF38BDF8), Color(0xFF22C55E),
                            Color(0xFFFACC15), Color(0xFFF97316), Color(0xFFEF4444), Color(0xFFA855F7), Color.Black
                        )
                        Row(
                            modifier = Modifier
                                .shadow(12.dp, RoundedCornerShape(20.dp))
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xF5FFFFFF))
                                .border(1.dp, Color(0xAA38BDF8), RoundedCornerShape(20.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickColors.forEach { qc ->
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(qc)
                                        .border(1.5.dp, Color(0xFF94A3B8), CircleShape)
                                        .clickable {
                                            mutatePage { cur ->
                                                cur.copy(strokes = cur.strokes.map { if (it.id in allSelStrokeIds) it.copy(color = qc) else it })
                                            }
                                            showSelColorRow = false
                                            bgSavedToast = "Color updated!"
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Ms Image — 3D Glass Google Images Panel (matches reference UI + pre-scrolled + scroll-safe tap-to-import)
        if (showVisualSearchPanel) {
            var panelPickedSrc by remember { mutableStateOf<String?>(null) }
            var panelImporting by remember { mutableStateOf(false) }
            var panelImportErr by remember { mutableStateOf(false) }
            var panelWebView by remember { mutableStateOf<android.webkit.WebView?>(null) }
            var panelLoadedKey by remember { mutableStateOf("") }
            var msImageMode by remember { mutableStateOf("udm=2") } // "", "udm=2", "udm=50", "tbm=shop", "tbm=lcl"

            fun buildGoogleSearchUrl(q: String, mode: String): String {
                val enc = java.net.URLEncoder.encode(q.trim(), "UTF-8")
                return if (mode.isNotEmpty()) "https://www.google.com/search?$mode&q=$enc" else "https://www.google.com/search?q=$enc"
            }

            val googleImgEnhanceJs = """
                (function(){
                  try {
                    // Hide Google's redundant top header/search bar when in Images mode & pre-scroll cleanly to photos
                    if (!window.__msBoardStyled) {
                      window.__msBoardStyled = true;
                      var st = document.createElement('style');
                      st.innerHTML = 'header, #searchform, form[role="search"], .sfbg { max-height: 0px !important; overflow: hidden !important; opacity: 0 !important; pointer-events: none !important; }';
                      (document.head || document.documentElement).appendChild(st);
                      setTimeout(function(){ try { if (window.scrollY < 40) window.scrollTo(0, 72); } catch(e){} }, 180);
                    }
                    if (window.__msBoardPanelImgHooked) return;
                    window.__msBoardPanelImgHooked = true;
                    var __msDownX = 0, __msDownY = 0, __msScrolled = false;
                    document.addEventListener('touchstart', function(e) {
                      if (e.touches && e.touches.length > 0) {
                        __msDownX = e.touches[0].clientX;
                        __msDownY = e.touches[0].clientY;
                        __msScrolled = false;
                      }
                    }, true);
                    document.addEventListener('touchmove', function(e) {
                      if (e.touches && e.touches.length > 0) {
                        if (Math.abs(e.touches[0].clientX - __msDownX) > 14 || Math.abs(e.touches[0].clientY - __msDownY) > 14) {
                          __msScrolled = true;
                        }
                      }
                    }, true);
                    document.addEventListener('click', function(e) {
                      if (__msScrolled) return;
                      try {
                        var el = e.target;
                        var img = null;
                        if (el && el.tagName === 'IMG') {
                          img = el;
                        } else if (el && el.closest) {
                          var container = el.closest('a, figure, g-img, div[data-ri], div[data-ved]');
                          if (container) {
                            var found = container.querySelector('img');
                            if (found) img = found;
                          }
                        }
                        if (img) {
                          var rect = img.getBoundingClientRect();
                          var alt = (img.getAttribute('alt') || '').toLowerCase();
                          if (alt === 'google' || img.id === 'hplogo') return;
                          if (rect.width >= 40 && rect.height >= 40) {
                            var src = img.currentSrc || img.src || img.getAttribute('data-src') || img.getAttribute('data-iurl');
                            var link = img.closest ? img.closest('a[href*="imgres"]') : null;
                            if (link && link.href && link.href.indexOf('imgurl=') !== -1) {
                              if (!src || src.indexOf('data:image') === 0) src = link.href;
                            }
                            if (src && window.MsBoardPanelBridge) {
                              window.MsBoardPanelBridge.onImageTapped(src);
                            }
                          }
                        }
                      } catch(err){}
                    }, true);
                  } catch(e){}
                })();
            """.trimIndent()

            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp, top = 16.dp, bottom = dockH + 22.dp)
                    .width(390.dp)
                    .fillMaxHeight()
                    .shadow(26.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x660EA5E9), spotColor = Color(0x660284C7))
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xF5EDF5FF), Color(0xF0E0EEFF))))
                    .border(1.8.dp, Brush.verticalGradient(listOf(Color.White, Color(0xBB38BDF8))), RoundedCornerShape(26.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: 3D Photo Icon + "Ms Image" + Circular Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Canvas(modifier = Modifier.size(30.dp)) {
                            val w = size.width
                            val h = size.height
                            drawRoundRect(
                                brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.25f, w * 0.25f)
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.45f),
                                topLeft = Offset(w * 0.08f, h * 0.08f),
                                size = androidx.compose.ui.geometry.Size(w * 0.84f, h * 0.36f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.18f, w * 0.18f)
                            )
                            drawCircle(Color(0xFFFDE047), radius = w * 0.11f, center = Offset(w * 0.30f, h * 0.34f))
                            val mtn = androidx.compose.ui.graphics.Path().apply {
                                moveTo(w * 0.14f, h * 0.80f)
                                lineTo(w * 0.44f, h * 0.48f)
                                lineTo(w * 0.62f, h * 0.66f)
                                lineTo(w * 0.76f, h * 0.52f)
                                lineTo(w * 0.88f, h * 0.80f)
                                close()
                            }
                            drawPath(mtn, Color.White)
                        }
                        Text(
                            text = "Ms Image",
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .shadow(6.dp, CircleShape, ambientColor = Color(0x330EA5E9))
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))))
                            .border(1.dp, Color.White, CircleShape)
                            .clickable { showVisualSearchPanel = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("✕", color = Color(0xFF1E293B), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                // 3D Glass Search Pill + Glowing Blue "Go" Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x330EA5E9))
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .border(1.2.dp, Color(0xFFCBD5E1), RoundedCornerShape(22.dp))
                        .padding(start = 14.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (visualSearchQuery.isBlank()) {
                            Text(
                                text = "Search images...",
                                color = Color(0xFF94A3B8),
                                fontSize = 13.5.sp
                            )
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = visualSearchQuery,
                            onValueChange = { visualSearchQuery = it },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = Color(0xFF0F172A),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Search
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onSearch = {
                                    val q = visualSearchQuery.trim()
                                    if (q.isNotEmpty()) {
                                        panelPickedSrc = null
                                        panelImportErr = false
                                        panelLoadedKey = "$q|$msImageMode"
                                        panelWebView?.loadUrl(buildGoogleSearchUrl(q, msImageMode))
                                    }
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .shadow(8.dp, RoundedCornerShape(17.dp), ambientColor = Color(0x660284C7))
                            .clip(RoundedCornerShape(17.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                            .clickable {
                                val q = visualSearchQuery.trim()
                                if (q.isNotEmpty()) {
                                    SoundEffects.playClick()
                                    panelPickedSrc = null
                                    panelImportErr = false
                                    panelLoadedKey = "$q|$msImageMode"
                                    panelWebView?.loadUrl(buildGoogleSearchUrl(q, msImageMode))
                                }
                            }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🔍 Go", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Mode Filter Pills Row: All | Images | AI Mode | Shopping | Maps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        "" to "☰",
                        "udm=2" to "Images",
                        "udm=50" to "AI Mode",
                        "tbm=shop" to "Shopping",
                        "tbm=lcl" to "Maps"
                    )
                    tabs.forEach { (modeKey, label) ->
                        val active = msImageMode == modeKey
                        Box(
                            modifier = Modifier
                                .shadow(if (active) 6.dp else 2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x440EA5E9))
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(Color(0xFFDCEEFF), Color(0xFFBAE6FD)))
                                    else Brush.verticalGradient(listOf(Color.White, Color(0xFFF1F5F9)))
                                )
                                .border(
                                    width = if (active) 1.4.dp else 1.dp,
                                    color = if (active) Color(0xFF0EA5E9) else Color.White,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    SoundEffects.playClick()
                                    msImageMode = modeKey
                                    panelPickedSrc = null
                                    val q = visualSearchQuery.trim()
                                    if (q.isNotEmpty()) {
                                        panelLoadedKey = "$q|$modeKey"
                                        panelWebView?.loadUrl(buildGoogleSearchUrl(q, modeKey))
                                    }
                                }
                                .padding(horizontal = if (label == "☰") 9.dp else 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color(0xFF0369A1) else Color(0xFF1E293B),
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Content Body: Analyzing Spinner or Live Pre-scrolled Google Images WebView
                if (visualSearchLoading) {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.material3.CircularProgressIndicator(color = Color(0xFF0284C7), modifier = Modifier.size(34.dp))
                            Text("Recognizing selection with AI...", color = Color(0xFF475569), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(1.2.dp, Color(0xFFBAE6FD), RoundedCornerShape(18.dp))
                    ) {
                        if (visualSearchQuery.isBlank()) {
                            Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Type a word above & tap Go, or add your AI key in Settings for auto-recognition.",
                                    color = Color(0xFF64748B),
                                    fontSize = 12.5.sp
                                )
                            }
                        } else {
                            androidx.compose.ui.viewinterop.AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
                                    android.webkit.WebView(ctx).apply {
                                        setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                                        layoutParams = android.view.ViewGroup.LayoutParams(
                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                            android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        android.webkit.CookieManager.getInstance().setAcceptCookie(true)
                                        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                        settings.javaScriptEnabled = true
                                        settings.domStorageEnabled = true
                                        settings.loadWithOverviewMode = true
                                        settings.useWideViewPort = true
                                        settings.userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                                        addJavascriptInterface(
                                            object {
                                                @android.webkit.JavascriptInterface
                                                fun onImageTapped(src: String?) {
                                                    val clean = src?.trim().orEmpty()
                                                    if (clean.isNotEmpty()) {
                                                        mainHandler.post {
                                                            panelPickedSrc = clean
                                                            panelImportErr = false
                                                        }
                                                    }
                                                }
                                            },
                                            "MsBoardPanelBridge"
                                        )
                                        var downX = 0f
                                        var downY = 0f
                                        var isScrolling = false
                                        setOnTouchListener { v, event ->
                                            when (event.actionMasked) {
                                                android.view.MotionEvent.ACTION_DOWN -> {
                                                    downX = event.x
                                                    downY = event.y
                                                    isScrolling = false
                                                }
                                                android.view.MotionEvent.ACTION_MOVE -> {
                                                    if (kotlin.math.abs(event.x - downX) > 16f || kotlin.math.abs(event.y - downY) > 16f) {
                                                        isScrolling = true
                                                    }
                                                }
                                                android.view.MotionEvent.ACTION_UP -> {
                                                    if (!isScrolling) {
                                                        val hit = (v as? android.webkit.WebView)?.hitTestResult
                                                        val t = hit?.type
                                                        val ex = hit?.extra
                                                        if ((t == android.webkit.WebView.HitTestResult.IMAGE_TYPE ||
                                                                t == android.webkit.WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                                                            !ex.isNullOrBlank()
                                                        ) {
                                                            panelPickedSrc = ex
                                                            panelImportErr = false
                                                        }
                                                    }
                                                }
                                            }
                                            false
                                        }
                                        webViewClient = object : android.webkit.WebViewClient() {
                                            override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                                                view?.evaluateJavascript(googleImgEnhanceJs, null)
                                                view?.postDelayed({ view.evaluateJavascript(googleImgEnhanceJs, null) }, 700L)
                                            }
                                        }
                                        panelWebView = this
                                        val qInit = visualSearchQuery.trim()
                                        if (qInit.isNotEmpty()) {
                                            panelLoadedKey = "$qInit|$msImageMode"
                                            loadUrl(buildGoogleSearchUrl(qInit, msImageMode))
                                        }
                                    }
                                },
                                update = { wv ->
                                    val qNow = visualSearchQuery.trim()
                                    val targetKey = "$qNow|$msImageMode"
                                    if (qNow.isNotEmpty() && panelLoadedKey.isEmpty()) {
                                        panelLoadedKey = targetKey
                                        wv.loadUrl(buildGoogleSearchUrl(qNow, msImageMode))
                                    }
                                }
                            )
                        }

                        // Floating Side/Bottom "Import" Button (appears ONLY when an image is tapped, never on scroll)
                        if (panelPickedSrc != null) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .shadow(18.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x660284C7), spotColor = Color(0x660EA5E9))
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF5E0F2FE))))
                                    .border(1.5.dp, Color(0xFF38BDF8), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (panelImportErr) {
                                    Text("Retry", color = MsColors.DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                                        .clickable(enabled = !panelImporting) {
                                            val target = panelPickedSrc ?: return@clickable
                                            SoundEffects.playClick()
                                            panelImporting = true
                                            panelImportErr = false
                                            scope.launch {
                                                val bmp = com.rocksky.msboard.ai.VisualSearchEngine.downloadOrDecodeBitmap(target)
                                                panelImporting = false
                                                if (bmp != null) {
                                                    mutatePage { cur ->
                                                        cur.copy(
                                                            images = cur.images + BoardImageItem(
                                                                id = System.nanoTime(),
                                                                bitmap = bmp,
                                                                position = visualSearchAnchorPos,
                                                                sizeDp = 260f
                                                            )
                                                        )
                                                    }
                                                    bgSavedToast = "Image imported to board!"
                                                    panelPickedSrc = null
                                                } else {
                                                    panelImportErr = true
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (panelImporting) {
                                        androidx.compose.material3.CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Text("Import to Board", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFE2E8F0))
                                        .clickable {
                                            panelPickedSrc = null
                                            panelImportErr = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("✕", color = Color(0xFF334155), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showGraphPopup) {
            com.rocksky.msboard.ui.tools.InteractiveGraphPopup(
                spec = graphSpec,
                isLoading = graphLoading,
                onSpecChange = { graphSpec = it },
                onInsertToBoard = { bmp ->
                    mutatePage { cur ->
                        cur.copy(
                            images = cur.images + BoardImageItem(
                                id = System.nanoTime(),
                                bitmap = bmp,
                                position = graphAnchorPos,
                                sizeDp = 340f
                            )
                        )
                    }
                    bgSavedToast = "2D Graph added to board!"
                },
                onClose = { showGraphPopup = false }
            )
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

        if (bgSavedToast != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
                    .shadow(12.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF15803D))
                    .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(20.dp))
                    .padding(horizontal = 18.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "✓  " + (bgSavedToast ?: "Saved!"),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Exact Bottom-Left Hamburger Menu Popup
        if (activePopup == ActivePopup.MENU) {
            HamburgerMenuPopup(
                hasExistingWork = pages.size > 1 || currentPage.strokes.isNotEmpty() || currentPage.textItems.isNotEmpty() || currentPage.models3D.isNotEmpty() || currentPage.images.isNotEmpty(),
                statusMessage = menuStatusMsg,
                currentBackground = currentPage.background,
                currentCustomBgColor = currentPage.customBackgroundColor,
                onNewBoardConfirmed = {
                    pages.clear()
                    pages.add(BoardPage(id = 1, background = BoardBackground.DARK_SLATE, customBackgroundColor = 0xFF000000.toInt()))
                    activeColor = Color.White
                    currentPageIdx = 0
                    selectedStrokeId = null
                    pageZooms[pages[currentPageIdx].id] = 1f
                    pagePans[pages[currentPageIdx].id] = Offset.Zero
                },
                onOpenProject = {
                    activePopup = ActivePopup.NONE
                    showOpenProjectDialog = true
                },
                onSaveProject = {
                    activePopup = ActivePopup.NONE
                    showSavePptxDialog = true
                },
                onImportFile = {
                    activePopup = ActivePopup.NONE
                    universalImportLauncher.launch(arrayOf("*/*"))
                },
                onExportPdfHd = {
                    activePopup = ActivePopup.NONE
                    val snapshot = pages.toList()
                    scope.launch {
                        transferProgress = TransferProgressState(true, 1, snapshot.size.coerceAtLeast(1), "Exporting HD PDF...")
                        try {
                            withContext(Dispatchers.IO) { runCatching { BoardExporter.exportAllPagesToPdfAndShare(context, snapshot) } }
                        } finally { transferProgress = null }
                    }
                },
                onExportPdf480p = {
                    activePopup = ActivePopup.NONE
                    val snapshot = pages.toList()
                    scope.launch {
                        transferProgress = TransferProgressState(true, 1, snapshot.size.coerceAtLeast(1), "Exporting 480p PDF...")
                        try {
                            withContext(Dispatchers.IO) { runCatching { BoardExporter.exportCompressed480pPdfAndShare(context, snapshot) } }
                        } finally { transferProgress = null }
                    }
                },
                onExportPng = {
                    activePopup = ActivePopup.NONE
                    val pageSnap = currentPage
                    scope.launch {
                        transferProgress = TransferProgressState(true, 1, 1, "Exporting PNG...")
                        try {
                            withContext(Dispatchers.IO) { runCatching { BoardExporter.exportPageToPngAndShare(context, pageSnap) } }
                        } finally { transferProgress = null }
                    }
                },
                onExportPptx = {
                    activePopup = ActivePopup.NONE
                    val snapshot = pages.toList()
                    scope.launch {
                        val done = java.util.concurrent.atomic.AtomicBoolean(false)
                        val mainH = android.os.Handler(android.os.Looper.getMainLooper())
                        transferProgress = TransferProgressState(true, 0, snapshot.size.coerceAtLeast(1), "Exporting Presentation.pptx")
                        try {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    PptxExporter.exportSlidesToPptxAndShare(context, snapshot) { cur, total ->
                                        if (!done.get()) mainH.post {
                                            if (!done.get()) transferProgress = TransferProgressState(true, cur, total, "Exporting Presentation.pptx")
                                        }
                                    }
                                }
                            }
                        } finally {
                            done.set(true)
                            transferProgress = null
                        }
                    }
                },
                onApplyBackground = { bg -> mutatePage { it.copy(background = bg, customBackgroundColor = null) } },
                onSaveBackgroundWithColor = { bg, customColor ->
                    mutatePage { it.copy(background = bg, customBackgroundColor = customColor) }
                    bgSavedToast = "Background Saved!"
                },
                onOpenPptTemplates = { showPptTemplatesDialog = true },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = (10f * uiScale).dp, bottom = popupBottomGap)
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
                aiApiKey = aiApiKey,
                aiModelId = aiModelId,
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
                onSaveAiConfig = { prov, key, mdl ->
                    activeAiProvider = prov
                    aiApiKey = key.trim()
                    aiModelId = mdl.trim()
                    BoardRepository.saveConfig(context, "ai_key_customized", "true")
                    BoardRepository.saveConfig(context, "active_ai_provider", activeAiProvider)
                    BoardRepository.saveConfig(context, "ai_api_key", aiApiKey)
                    BoardRepository.saveConfig(context, "ai_model_id", aiModelId)
                    if (prov == "Gemini") {
                        geminiApiKey = aiApiKey
                        geminiModelId = aiModelId
                        BoardRepository.saveConfig(context, "gemini_api_key", geminiApiKey)
                        BoardRepository.saveConfig(context, "gemini_model_id", geminiModelId)
                        BoardRepository.saveConfig(context, "ai_base_url", "https://generativelanguage.googleapis.com/v1beta")
                    } else {
                        nvidiaApiKey = aiApiKey
                        nvidiaModelId = aiModelId
                        BoardRepository.saveConfig(context, "nvidia_api_key", nvidiaApiKey)
                        BoardRepository.saveConfig(context, "nvidia_model_id", nvidiaModelId)
                        BoardRepository.saveConfig(context, "ai_base_url", AiToolRouter.DEFAULT_BASE_URL)
                    }
                    settingsStatusNote = if (aiApiKey.isNotBlank()) {
                        "$prov ($aiModelId) Ready ✓"
                    } else {
                        "Enter a Gemini or NVIDIA API Key!"
                    }
                },
                onOpenCustomizeUi = { activePopup = ActivePopup.CUSTOMIZE_UI },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = (54f * uiScale).dp, bottom = popupBottomGap)
            )
        }

        if (activePopup == ActivePopup.CUSTOMIZE_UI) {
            CustomizeUiPopup(
                dockBarScale = dockBarScale,
                dockBtnScale = dockBtnScale,
                dockBreadthScale = dockBreadthScale,
                onDockBarScaleChange = { v ->
                    dockBarScale = v.coerceIn(0.75f, 1.30f)
                    BoardRepository.saveConfig(context, "ui_dock_bar_scale", dockBarScale.toString())
                },
                onDockBtnScaleChange = { v ->
                    dockBtnScale = v.coerceIn(0.75f, 1.35f)
                    BoardRepository.saveConfig(context, "ui_dock_btn_scale", dockBtnScale.toString())
                },
                onDockBreadthScaleChange = { v ->
                    dockBreadthScale = v.coerceIn(0.75f, 1.40f)
                    BoardRepository.saveConfig(context, "ui_dock_breadth_scale", dockBreadthScale.toString())
                },
                onResetDefaults = {
                    dockBarScale = 1.0f
                    dockBtnScale = 1.0f
                    dockBreadthScale = 1.0f
                    BoardRepository.saveConfig(context, "ui_dock_bar_scale", "1.0")
                    BoardRepository.saveConfig(context, "ui_dock_btn_scale", "1.0")
                    BoardRepository.saveConfig(context, "ui_dock_breadth_scale", "1.0")
                },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = popupBottomGap)
            )
        }

        // Exact Control Panel directly above Control button
        if (activePopup == ActivePopup.CONTROL) {
            ClassroomControlPanel(
                repo = classroomRepo,
                boardPages = pages.toList(),
                boardWidthPx = boardViewportSize.width,
                boardHeightPx = boardViewportSize.height,
                onExportAndSharePdf = { BoardExporter.exportCompressed480pPdfAndShare(context, pages.toList()) },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = dockH + (18f * uiScale).dp)
            )
        }

        // Exact Pen Tool Popup above Pen button
        if (activePopup == ActivePopup.PEN) {
            PenPopover(
                penInputMode = penInputMode,
                highlightBlinkEnabled = highlightBlinkEnabled,
                onHighlightBlinkChange = { highlightBlinkEnabled = it },
                isRainbowColor = isRainbowColor,
                onRainbowSelect = { isRainbowColor = it },
                activeColor = activeColor,
                strokeWidth = strokeWidth,
                onModeChange = { mode ->
                        penInputMode = mode
                        penStyle = when (mode) {
                            PenInputMode.STAR_PEN -> PenStyle.STAR_STAMP
                            PenInputMode.HIGHLIGHTER -> PenStyle.HIGHLIGHTER
                            else -> if (penStyle == PenStyle.STAR_STAMP || penStyle == PenStyle.HIGHLIGHTER) PenStyle.NORMAL else penStyle
                        }
                    },
                onColorChange = { c ->
                    activeColor = c
                    if (!recentColors.contains(c)) recentColors.add(0, c)
                },
                onWidthChange = { strokeWidth = it },
                onClose = { activePopup = ActivePopup.NONE },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = popupBottomGap)
            )
        }

        // Compact iOS 27 3D Glass MSBoard Ai Popup directly above AI button (1000391098.png style)
        if (activePopup == ActivePopup.AI) {
            AiAssistantChatPopup(
                uiScale = uiScale,
                context = context,
                scope = scope,
                currentPage = currentPage,
                agentActions = agentActions,
                aiAnimator = aiAnimator,
                aiApiKey = aiApiKey,
                aiModelId = aiModelId,
                aiMessages = aiMessages,
                aiListState = aiListState,
                aiInput = aiInput,
                onAiInputChange = { aiInput = it },
                aiLoading = aiLoading,
                onAiLoadingChange = { aiLoading = it },
                aiStreamingMsgId = aiStreamingMsgId,
                onAiStreamingMsgIdChange = { aiStreamingMsgId = it },
                aiPlanTitle = aiPlanTitle,
                onAiPlanTitleChange = { aiPlanTitle = it },
                aiPlanDetail = aiPlanDetail,
                onAiPlanDetailChange = { aiPlanDetail = it },
                botAnimState = botAnimState,
                onBotAnimStateChange = { botAnimState = it },
                expandedThinkingIds = expandedThinkingIds,
                pendingAiImageBase64 = pendingAiImageBase64,
                pendingAiImagePreview = pendingAiImagePreview,
                pendingAiImageName = pendingAiImageName,
                onClearPendingImage = {
                    pendingAiImageBase64 = null
                    pendingAiImagePreview = null
                    pendingAiImageName = null
                },
                onPickAiImage = { aiImagePickerLauncher.launch("image/*") },
                onOpenSettings = { activePopup = ActivePopup.SETTINGS },
                onClose = { activePopup = ActivePopup.NONE }
            )
        }
        if (activePopup == ActivePopup.PAGES) {
            MsPagesDrawerPopup(
                uiScale = uiScale,
                popupBottomGap = popupBottomGap,
                pages = pages,
                currentPageIdx = currentPageIdx,
                onSelectPage = { currentPageIdx = it },
                onClose = { activePopup = ActivePopup.NONE }
            )
        }
        if (activePopup != ActivePopup.NONE && activePopup != ActivePopup.MENU && activePopup != ActivePopup.SETTINGS && activePopup != ActivePopup.CUSTOMIZE_UI && activePopup != ActivePopup.CONTROL && activePopup != ActivePopup.PEN && activePopup != ActivePopup.AI && activePopup != ActivePopup.PAGES && activePopup != ActivePopup.MORE) {
            SharedDockPopupsOverlay(
                uiScale = uiScale,
                popupBottomGap = popupBottomGap,
                scope = scope,
                activePopup = activePopup,
                onActivePopupChange = { activePopup = it },
                activeTool = activeTool,
                onActiveToolChange = { activeTool = it },
                activeColor = activeColor,
                activeShapeKind = activeShapeKind,
                onActiveShapeKindChange = { activeShapeKind = it },
                shapeDashed = shapeDashed,
                onShapeDashedChange = { shapeDashed = it },
                shapeSearchQuery = shapeSearchQuery,
                onShapeSearchQueryChange = { shapeSearchQuery = it },
                eraserRadiusPx = eraserRadiusPx,
                onEraserRadiusChange = { eraserRadiusPx = it },
                eraserSizePreviewActive = eraserSizePreviewActive,
                onEraserSizePreviewActiveChange = { eraserSizePreviewActive = it },
                confirmClearPage = confirmClearPage,
                onConfirmClearPageChange = { confirmClearPage = it },
                currentPage = currentPage,
                mutatePage = { transform -> mutatePage(transform = transform) },
                noteInput = noteInput,
                onNoteInputChange = { noteInput = it },
                stickyBgColor = stickyBgColor,
                onStickyBgColorChange = { stickyBgColor = it },
                modelSearch = modelSearch,
                onModelSearchChange = { modelSearch = it },
                sketchfabLoading = sketchfabLoading,
                onSketchfabLoadingChange = { sketchfabLoading = it },
                sketchfabError = sketchfabError,
                onSketchfabErrorChange = { sketchfabError = it },
                sketchfabResults = sketchfabResults,
                onSketchfabResultsChange = { sketchfabResults = it },
                showRuler = showRuler,
                onShowRulerChange = { showRuler = it },
                showProtractor = showProtractor,
                onShowProtractorChange = { showProtractor = it },
                showSetSquare = showSetSquare,
                onShowSetSquareChange = { showSetSquare = it },
                showCompass = showCompass,
                onShowCompassChange = { showCompass = it },
                showPlotter = showPlotter,
                onShowPlotterChange = { showPlotter = it },
                onPickImage = { imagePickerLauncher.launch("image/*") },
                onImportPdf = { pdfImportLauncher.launch(arrayOf("application/pdf")) }
            )
        }

        if (activePopup == ActivePopup.MORE && !presentationMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 96.dp, bottom = popupBottomGap)
            ) {
                MoreToolsMenuPopover(
                    onSelectTool = { toolId ->
                        activePopup = ActivePopup.NONE
                        when (toolId) {
                            MoreToolId.CALCULATOR -> showCalculator = true
                            MoreToolId.IMPORT -> universalImportLauncher.launch(arrayOf("*/*"))
                            MoreToolId.STOPWATCH -> showStopwatchWin = true
                            MoreToolId.POINTS_COUNTER -> showScoreboard = true
                            MoreToolId.MAPS -> showMapsWin = true
                            MoreToolId.BROWSER -> showBrowserWin = true
                            MoreToolId.GAME -> showGamesWin = true
                            MoreToolId.DICE_ROLLER -> showDiceWin = true
                            MoreToolId.RANDOM_PICKER -> showPicker = true
                            MoreToolId.CAPTURE_SCREEN -> showCaptureWin = true
                            MoreToolId.PERFECT_CIRCLE -> showPerfectCircle = true
                            MoreToolId.PERIODIC_TABLE -> showPeriodicTable = true
                            MoreToolId.SCIENCE_LAB -> showScienceLab = true
                        }
                    },
                    onClose = { activePopup = ActivePopup.NONE }
                )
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
        // Auto-Sized iOS 27 3D Liquid Glass Floating Toolbar
        val glassBrush = MsColors.LiquidGlassFill
        val glassBorder = MsColors.LiquidGlassBorder

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = (10f * uiScale).dp, vertical = (8f * uiScale).dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Cluster: Menu + Settings + Control
            Row(horizontalArrangement = Arrangement.spacedBy((6f * uiScale).dp), verticalAlignment = Alignment.CenterVertically) {
                val menuBg = if (activePopup == ActivePopup.MENU) MsColors.LiquidGlassActiveFill else glassBrush
                GlassSquareBtn(sqSize, menuBg, if (activePopup == ActivePopup.MENU) MsColors.LiquidGlassActiveBorder else glassBorder, { menuStatusMsg = null; activePopup = if (activePopup == ActivePopup.MENU) ActivePopup.NONE else ActivePopup.MENU }) {
                    Image(
                        painter = painterResource(id = R.drawable.ms_icon_menu_3d),
                        contentDescription = "Menu",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size((28f * uiScale * dockBarScale).coerceIn(20f, 42f).dp)
                    )
                }
                val compactBtnH = (46f * uiScale * dockBarScale * dockBreadthScale).coerceIn(34f, 78f).dp
                val setBg = if (activePopup == ActivePopup.SETTINGS) MsColors.LiquidGlassActiveFill else glassBrush
                GlassSquareBtn(compactBtnH, setBg, if (activePopup == ActivePopup.SETTINGS) MsColors.LiquidGlassActiveBorder else glassBorder, { settingsStatusNote = null; activePopup = if (activePopup == ActivePopup.SETTINGS) ActivePopup.NONE else ActivePopup.SETTINGS }) {
                    Image(
                        painter = painterResource(id = R.drawable.ms_icon_settings_3d),
                        contentDescription = "Settings",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size((26f * uiScale * dockBarScale).coerceIn(20f, 40f).dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .height(compactBtnH)
                        .liquidGlass3D(cornerRadius = 14.dp, elevation = 14.dp, active = activePopup == ActivePopup.CONTROL)
                        .clickable { activePopup = if (activePopup == ActivePopup.CONTROL) ActivePopup.NONE else ActivePopup.CONTROL }
                        .padding(horizontal = (7.5f * uiScale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((5f * uiScale).dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ms_icon_control_3d),
                        contentDescription = "Control",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size((24f * uiScale * dockBarScale).coerceIn(18f, 38f).dp)
                    )
                    Text("Control", color = MsColors.InkDark, fontSize = (11f * uiScale).sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                }
            }

            // Center Cluster: Attached [Undo | Redo | 9 Tools] 3D Liquid Glass Pill + Glowing AI
            Row(horizontalArrangement = Arrangement.spacedBy((8f * uiScale).dp), verticalAlignment = Alignment.CenterVertically) {
                val canUndo = currentPage.undoHistory.isNotEmpty()
                val canRedo = currentPage.redoHistory.isNotEmpty()
                Row(
                    modifier = Modifier
                        .height(dockH)
                        .liquidGlass3D(cornerRadius = 18.dp, elevation = 18.dp)
                        .padding(horizontal = (5f * uiScale).dp, vertical = (3f * uiScale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((1f * uiScale).dp)
                ) {
                    // Attached Undo & Redo inside the main Tools dock
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = canUndo) {
                                val cur = pages[currentPageIdx]
                                val prevSnap = cur.undoHistory.lastOrNull() ?: return@clickable
                                pages[currentPageIdx] = cur.restoreSnapshot(prevSnap).copy(
                                    undoHistory = cur.undoHistory.dropLast(1),
                                    redoHistory = (cur.redoHistory + cur.toSnapshot()).takeLast(40)
                                )
                                selectedStrokeId = null
                            }
                            .padding(horizontal = (6f * uiScale).dp, vertical = (2f * uiScale).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val uColor = if (canUndo) MsColors.InkDark else Color(0xFF94A3B8).copy(alpha = 0.50f)
                        UndoIcon(uColor, iconSz)
                        Spacer(modifier = Modifier.height(1.dp))
                        Text("Undo", color = uColor, fontSize = labelSp, fontWeight = FontWeight.Medium)
                    }
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = canRedo) {
                                val cur = pages[currentPageIdx]
                                val nextSnap = cur.redoHistory.lastOrNull() ?: return@clickable
                                pages[currentPageIdx] = cur.restoreSnapshot(nextSnap).copy(
                                    undoHistory = (cur.undoHistory + cur.toSnapshot()).takeLast(40),
                                    redoHistory = cur.redoHistory.dropLast(1)
                                )
                                selectedStrokeId = null
                            }
                            .padding(horizontal = (6f * uiScale).dp, vertical = (2f * uiScale).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val rColor = if (canRedo) MsColors.InkDark else Color(0xFF94A3B8).copy(alpha = 0.50f)
                        RedoIcon(rColor, iconSz)
                        Spacer(modifier = Modifier.height(1.dp))
                        Text("Redo", color = rColor, fontSize = labelSp, fontWeight = FontWeight.Medium)
                    }
                    Box(
                        modifier = Modifier
                            .padding(horizontal = (3f * uiScale).dp)
                            .width(1.dp)
                            .height((28f * uiScale).dp)
                            .background(Color(0x4494A3B8))
                    )
                    val toolSlotW = (48f * uiScale * dockBarScale * dockBtnScale).coerceIn(36f, 76f).dp
                    val toolGap = (2f * uiScale * dockBtnScale).coerceIn(1f, 6f).dp
                    val activeToolIdx = when (activeTool) {
                        DockTool.SELECT -> 0
                        DockTool.PEN -> 1
                        DockTool.ERASER -> 2
                        DockTool.SHAPES -> 4
                        DockTool.MODEL_3D -> 5
                        DockTool.GEOMETRY -> 6
                        DockTool.INSERT -> 7
                        DockTool.MORE -> 8
                    }
                    val bubbleOffsetX by animateDpAsState(
                        targetValue = (toolSlotW + toolGap) * activeToolIdx,
                        animationSpec = spring(dampingRatio = 0.84f, stiffness = 1400f),
                        label = "dockBubbleX"
                    )
                    val dockDensity = LocalDensity.current
                    Box(contentAlignment = Alignment.CenterStart) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    translationX = with(dockDensity) { bubbleOffsetX.toPx() }
                                }
                                .width(toolSlotW)
                                .height(dockH - (8f * uiScale).dp)
                                .shadow(10.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x660284C7), spotColor = Color(0x660284C7))
                                .clip(RoundedCornerShape(14.dp))
                                .background(MsColors.LiquidGlassActiveFill)
                                .border(1.3.dp, MsColors.LiquidGlassActiveBorder, RoundedCornerShape(14.dp))
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(toolGap),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ScaledToolBtn("Select", activeTool == DockTool.SELECT, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, { activeTool = DockTool.SELECT; activePopup = ActivePopup.NONE }) { SelectCursorIcon(it, iconSz) }
                            ScaledToolBtn("Pen", activeTool == DockTool.PEN, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                if (activeTool != DockTool.PEN) {
                                    activeTool = DockTool.PEN
                                    activePopup = ActivePopup.NONE
                                } else {
                                    activePopup = if (activePopup == ActivePopup.PEN) ActivePopup.NONE else ActivePopup.PEN
                                }
                            }) { PenToolIcon(it, iconSz) }
                            ScaledToolBtn("Eraser", activeTool == DockTool.ERASER, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                if (activeTool != DockTool.ERASER) {
                                    activeTool = DockTool.ERASER
                                    activePopup = ActivePopup.NONE
                                } else {
                                    activePopup = if (activePopup == ActivePopup.ERASER) ActivePopup.NONE else ActivePopup.ERASER
                                }
                            }) { EraserToolIcon(it, iconSz) }
                            ScaledToolBtn("Clear All", false, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                runCatching {
                                    pendingInkBatch.clear()
                                    shapePenBatch.clear()
                                    isShapePenDrawing = false
                                    offlineShapePicker = null
                                    selectedStrokeId = null
                                    mutatePage { cur ->
                                        cur.copy(
                                            strokes = emptyList(),
                                            textItems = emptyList(),
                                            models3D = emptyList(),
                                            sketchfabModels = emptyList(),
                                            images = emptyList()
                                        )
                                    }
                                    activePopup = ActivePopup.NONE
                                }
                            }) { ClearBoardIcon(it, iconSz) }
                            ScaledToolBtn("Shapes", activeTool == DockTool.SHAPES, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                activeTool = DockTool.SHAPES
                                activePopup = if (activePopup == ActivePopup.SHAPES) ActivePopup.NONE else ActivePopup.SHAPES
                            }) { ShapesToolIcon(it, iconSz) }
                            ScaledToolBtn("3D Model", activeTool == DockTool.MODEL_3D, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                activeTool = DockTool.MODEL_3D
                                activePopup = if (activePopup == ActivePopup.MODEL_3D) ActivePopup.NONE else ActivePopup.MODEL_3D
                            }) { Cube3DIcon(it, iconSz) }
                            ScaledToolBtn("Geometry", activeTool == DockTool.GEOMETRY, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                activeTool = DockTool.GEOMETRY
                                activePopup = if (activePopup == ActivePopup.GEOMETRY) ActivePopup.NONE else ActivePopup.GEOMETRY
                            }) { GeometryToolIcon(it, iconSz) }
                            ScaledToolBtn("Insert", activeTool == DockTool.INSERT, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                activeTool = DockTool.INSERT
                                activePopup = if (activePopup == ActivePopup.INSERT) ActivePopup.NONE else ActivePopup.INSERT
                            }) { InsertPlusBoxIcon(it, iconSz) }
                            ScaledToolBtn("More", activeTool == DockTool.MORE, uiScale, toolSlotW, dockH - (8f * uiScale).dp, labelSp, {
                                activeTool = DockTool.MORE
                                activePopup = if (activePopup == ActivePopup.MORE) ActivePopup.NONE else ActivePopup.MORE
                            }) { MoreDotsIcon(it, iconSz) }
                        }
                    }
                }

                // Glowing 3D Glassy A-Spark AI Icon
                Box(
                    modifier = Modifier
                        .size(dockH)
                        .shadow(18.dp, CircleShape, ambientColor = Color(0xFF00D2FF), spotColor = Color(0xFF0284C7))
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFE0F2FE))))
                        .border(1.4.dp, Color(0xCC38BDF8), CircleShape)
                        .clickable { activePopup = if (activePopup == ActivePopup.AI) ActivePopup.NONE else ActivePopup.AI },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ms_ai_icon),
                        contentDescription = "MsBoard AI",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }
            }

            // Right Cluster: 3D Liquid Glass Page Navigator [< 1/7 >] + [Create Page +]
            val pageBtnH = dockH
            val navIconSz = (28f * uiScale * dockBarScale).coerceIn(20f, 40f).dp
            Row(horizontalArrangement = Arrangement.spacedBy((7f * uiScale).dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .height(pageBtnH)
                        .shadow(16.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x440284C7), spotColor = Color(0x440284C7))
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE6E0F2FE))))
                        .border(1.4.dp, Brush.verticalGradient(listOf(Color.White, Color(0x9938BDF8))), RoundedCornerShape(18.dp))
                        .padding(horizontal = (7f * uiScale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((6f * uiScale).dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size((34f * uiScale * dockBarScale).coerceIn(26f, 46f).dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(enabled = currentPageIdx > 0) { currentPageIdx-- },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ms_icon_prev_3d),
                            contentDescription = "Previous Page",
                            contentScale = ContentScale.Fit,
                            alpha = if (currentPageIdx > 0) 1f else 0.35f,
                            modifier = Modifier.size(navIconSz)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .shadow(5.dp, RoundedCornerShape(11.dp), ambientColor = Color(0x442563EB))
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFDBEAFE))))
                            .border(1.dp, Color(0xAA60A5FA), RoundedCornerShape(11.dp))
                            .clickable { activePopup = if (activePopup == ActivePopup.PAGES) ActivePopup.NONE else ActivePopup.PAGES }
                            .padding(horizontal = (9f * uiScale).dp, vertical = (4f * uiScale).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${currentPageIdx + 1}/${pages.size}",
                            color = Color(0xFF0F172A),
                            fontSize = (13.5f * uiScale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size((34f * uiScale * dockBarScale).coerceIn(26f, 46f).dp)
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(enabled = currentPageIdx < pages.lastIndex) { currentPageIdx++ },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ms_icon_next_3d),
                            contentDescription = "Next Page",
                            contentScale = ContentScale.Fit,
                            alpha = if (currentPageIdx < pages.lastIndex) 1f else 0.35f,
                            modifier = Modifier.size(navIconSz)
                        )
                    }
                }
                GlassSquareBtn(pageBtnH, glassBrush, glassBorder, {
                    val newId = pages.size + 1
                    pages.add(BoardPage(id = newId, title = "Page $newId", background = currentPage.background, customBackgroundColor = currentPage.customBackgroundColor))
                    currentPageIdx = pages.lastIndex
                }) {
                    Image(
                        painter = painterResource(id = R.drawable.ms_icon_add_page_3d),
                        contentDescription = "Add Page",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size((28f * uiScale * dockBarScale).coerceIn(20f, 42f).dp)
                    )
                }
            }
        }
        }

        // Compact Top-Right Real-Time Animated Clock (White + Crisp Black Shadow)
        LiveAnimatedClock(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 14.dp)
        )

        // Startup Full File Access Permission Prompt
        if (showStoragePermissionDialog && !showRestoreSavedDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(90f)
                    .background(Color(0x550F172A)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(380.dp)
                        .liquidGlass3D(cornerRadius = 24.dp, elevation = 24.dp)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Allow Full Files Access",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MsColors.InkDark
                    )
                    Text(
                        text = "Allow full storage access so MsBoard can save presentations directly to MsBoard/name.pptx and open saved .pptx projects.",
                        fontSize = 12.sp,
                        color = MsColors.TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showStoragePermissionDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE2E8F0)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Choose Later", color = MsColors.InkDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Button(
                            onClick = { requestFullStorageAccess() },
                            colors = ButtonDefaults.buttonColors(containerColor = MsColors.SelectBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Allow Full Access", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Save Presentation (.pptx) Dialog -> MsBoard/<name>.pptx or SAF location picker
        if (showSavePptxDialog) {
            SavePptxProjectDialog(
                context = context,
                scope = scope,
                savePptxNameInput = savePptxNameInput,
                onSavePptxNameInputChange = { savePptxNameInput = it },
                pages = pages,
                onDismiss = { showSavePptxDialog = false },
                onRequestFullStorageAccess = { requestFullStorageAccess() },
                onTransferProgress = { transferProgress = it },
                onMenuStatusMsg = { menuStatusMsg = it },
                onLaunchSavePptxSaf = { savePptxSafLauncher.launch(it) }
            )
        }

        // Open Project Dialog (lists MsBoard/ .pptx & .json files + Browse Device button)
        if (showPptTemplatesDialog) {
        PptTemplatesLibraryDialog(
            onUseTemplate = { spec, asNewSlide ->
                val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, spec.drawableResId)
                if (bmp != null) {
                    val cur = pages[currentPageIdx]
                    val curEmpty = cur.strokes.isEmpty() && cur.textItems.isEmpty() && cur.images.isEmpty() && cur.sketchfabModels.isEmpty()
                    val tplPayload = com.rocksky.msboard.model.TemplateSlidePayload(templateId = spec.id)
                    if (asNewSlide && !curEmpty) {
                        val nextId = (pages.maxOfOrNull { it.id } ?: 0) + 1
                        pages.add(BoardPage(id = nextId, title = spec.name, background = BoardBackground.WHITE, customBackgroundColor = null, backgroundBitmap = bmp, templateSlideData = tplPayload))
                        currentPageIdx = pages.lastIndex
                    } else {
                        mutatePage { it.copy(title = spec.name, background = BoardBackground.WHITE, customBackgroundColor = null, backgroundBitmap = bmp, templateSlideData = tplPayload) }
                    }
                    pageZooms[pages[currentPageIdx].id] = 1f
                    pagePans[pages[currentPageIdx].id] = Offset.Zero
                }
            },
            onExportTemplatePptx = { spec ->
                runCatching {
                    val exportDir = java.io.File(context.cacheDir, "exports").apply { mkdirs() }
                    val fileName = spec.pptxAssetPath.substringAfterLast('/')
                    val outFile = java.io.File(exportDir, fileName)
                    context.assets.open(spec.pptxAssetPath).use { inp ->
                        outFile.outputStream().use { out -> inp.copyTo(out) }
                    }
                    val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        putExtra(android.content.Intent.EXTRA_SUBJECT, spec.name)
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Export ${spec.name}"))
                }
            },
            onDismiss = { showPptTemplatesDialog = false }
        )
    }

    if (showOpenProjectDialog) {
            OpenSavedProjectDialog(
                context = context,
                scope = scope,
                showOpenProjectDialog = showOpenProjectDialog,
                pages = pages,
                onCurrentPageIdxChange = { currentPageIdx = it },
                onDismiss = { showOpenProjectDialog = false },
                onTransferProgress = { transferProgress = it },
                onMenuStatusMsg = { menuStatusMsg = it },
                onBrowseDeviceFiles = { openProjectLauncher.launch(arrayOf("*/*")) }
            )
        }

        // Live Import / Export Progress Overlay ("Importing X / Total" & "Exporting X / Total")
        transferProgress?.let { prog ->
            val safeTotal = prog.total.coerceAtLeast(1)
            val fraction = (prog.current.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(98f)
                    .background(Color(0x550F172A)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(340.dp)
                        .liquidGlass3D(cornerRadius = 24.dp, elevation = 24.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (prog.isExport) "Exporting ${prog.current} / $safeTotal" else "Importing ${prog.current} / $safeTotal",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MsColors.SelectBlue
                    )
                    Text(
                        text = prog.label,
                        fontSize = 12.sp,
                        color = MsColors.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp)),
                        color = MsColors.SelectBlue,
                        trackColor = Color(0xFFDBEAFE)
                    )
                    Text(
                        text = "${(fraction * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MsColors.TextMuted
                    )
                    Text(
                        text = "Hide",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MsColors.SelectBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { transferProgress = null }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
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
            .shadow(14.dp, RoundedCornerShape(15.dp), ambientColor = Color(0x300F172A), spotColor = Color(0x262563EB))
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .border(1.25.dp, borderBrush, RoundedCornerShape(15.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun ScaledToolBtn(
    label: String,
    selected: Boolean,
    uiScale: Float,
    slotWidth: Dp,
    slotHeight: Dp,
    labelSp: androidx.compose.ui.unit.TextUnit,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit
) {
    val tint = if (selected) MsColors.SelectBlue else MsColors.InkDark
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 1400f),
        label = "dockIconScale"
    )
    Column(
        modifier = Modifier
            .width(slotWidth)
            .height(slotHeight)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = (2f * uiScale).dp, vertical = (2f * uiScale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
            icon(tint)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(label, color = tint, fontSize = labelSp, lineHeight = labelSp * 1.1f, maxLines = 1, softWrap = false, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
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

@Composable
private fun LiveAnimatedClock(modifier: Modifier = Modifier) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            kotlinx.coroutines.delay(500L)
        }
    }
    val formatted = remember(nowMillis / 1000L) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(nowMillis))
    }
    val parts = remember(formatted) {
        val colonIdx = formatted.indexOf(':')
        val spaceIdx = formatted.indexOf(' ')
        if (colonIdx > 0 && spaceIdx > colonIdx) {
            Triple(
                formatted.substring(0, colonIdx + 1),
                formatted.substring(colonIdx + 1, spaceIdx),
                formatted.substring(spaceIdx)
            )
        } else {
            Triple("", formatted, "")
        }
    }
    val clockStyle = remember {
        TextStyle(
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            shadow = Shadow(
                color = Color(0xE6000000),
                offset = Offset(0f, 1.5f),
                blurRadius = 4.5f
            )
        )
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (parts.first.isNotEmpty()) {
            AnimatedContent(
                targetState = parts.first,
                transitionSpec = {
                    (slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(260))) togetherWith
                        (slideOutVertically(tween(340, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(220)))
                },
                label = "clockHour"
            ) { hourText ->
                Text(text = hourText, style = clockStyle)
            }
        }
        AnimatedContent(
            targetState = parts.second,
            transitionSpec = {
                (slideInVertically(tween(360, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(280))) togetherWith
                    (slideOutVertically(tween(360, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(240)))
            },
            label = "clockMinute"
        ) { minuteText ->
            Text(text = minuteText, style = clockStyle)
        }
        if (parts.third.isNotEmpty()) {
            AnimatedContent(
                targetState = parts.third,
                transitionSpec = {
                    (slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(260))) togetherWith
                        (slideOutVertically(tween(340, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(220)))
                },
                label = "clockAmPm"
            ) { amPmText ->
                Text(text = amPmText, style = clockStyle)
            }
        }
    }
}

@Composable
private fun SkyBlueThinkingSpinner(spinning: Boolean = true, sizeDp: Dp = 17.dp) {
    val rot = if (spinning) {
        val inf = rememberInfiniteTransition(label = "sky_think")
        val anim by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(animation = tween(900, easing = LinearEasing)),
            label = "sky_rot"
        )
        anim
    } else 0f
    Canvas(modifier = Modifier.size(sizeDp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rOuter = size.minDimension * 0.46f
        val rInner = size.minDimension * 0.22f
        val segCount = 8
        for (i in 0 until segCount) {
            val deg = rot + i * (360f / segCount)
            val rad = Math.toRadians(deg.toDouble())
            val t = i.toFloat() / (segCount - 1)
            val col = androidx.compose.ui.graphics.lerp(Color(0xFF38BDF8), Color(0xFF2563EB), t)
            val alpha = if (spinning) (0.28f + 0.72f * (i.toFloat() / segCount)) else 0.9f
            drawLine(
                color = col.copy(alpha = alpha),
                start = Offset(cx + rInner * kotlin.math.cos(rad).toFloat(), cy + rInner * kotlin.math.sin(rad).toFloat()),
                end = Offset(cx + rOuter * kotlin.math.cos(rad).toFloat(), cy + rOuter * kotlin.math.sin(rad).toFloat()),
                strokeWidth = (size.minDimension * 0.13f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun AnimatedVerticalThinkingBar() {
    val inf = rememberInfiniteTransition(label = "v_think_bar")
    val progress by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1050, easing = LinearEasing)),
        label = "v_think_flow"
    )
    Canvas(
        modifier = Modifier
            .width(3.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
    ) {
        val h = size.height.coerceAtLeast(12f)
        val cx = size.width / 2f
        drawRect(color = Color(0x2838BDF8))
        val segLen = (h * 0.28f).coerceIn(8f, 22f)
        val gap = segLen * 0.85f
        val period = segLen + gap
        val shift = progress * period
        var y = -period + shift
        while (y < h + period) {
            val yStart = y.coerceAtLeast(0f)
            val yEnd = (y + segLen).coerceAtMost(h)
            if (yEnd > yStart) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF7DD3FC), Color(0xFF0EA5E9), Color(0xFF2563EB)),
                        startY = yStart,
                        endY = yEnd
                    ),
                    start = Offset(cx, yStart),
                    end = Offset(cx, yEnd),
                    strokeWidth = size.width,
                    cap = StrokeCap.Round
                )
            }
            y += period
        }
    }
}

@Composable
private fun OfflineShapePickerOverlay(
    picker: AiShapePenEngine.ShapePenOfflineState,
    canvasZoom: Float,
    canvasPan: Offset,
    boardViewportSize: IntSize,
    activeColor: Color,
    strokeWidth: Float,
    isRainbowColor: Boolean,
    pages: SnapshotStateList<BoardPage>,
    currentPageIdx: Int,
    mutatePage: ((BoardPage) -> BoardPage) -> Unit,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val z = canvasZoom.coerceAtLeast(0.0005f)
    val vCx = boardViewportSize.width / 2f
    val vCy = boardViewportSize.height / 2f
    fun b2s(pt: Offset): Offset = Offset((pt.x - vCx) * z + vCx + canvasPan.x, (pt.y - vCy) * z + vCy + canvasPan.y)
    val sTL = b2s(Offset(picker.minX, picker.minY))
    val sBR = b2s(Offset(picker.maxX, picker.maxY))
    val padPx = 14f
    val boxL = (sTL.x - padPx).coerceIn(8f, (boardViewportSize.width - 80f).coerceAtLeast(8f))
    val boxT = (sTL.y - padPx).coerceIn(8f, (boardViewportSize.height - 80f).coerceAtLeast(8f))
    val boxW = ((sBR.x - sTL.x) + padPx * 2f).coerceIn(56f, 520f)
    val boxH = ((sBR.y - sTL.y) + padPx * 2f).coerceIn(56f, 420f)

    // 1. Dashed Sky-Blue Outline around the drawn sketch
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRoundRect(
            color = Color(0x3338BDF8),
            topLeft = Offset(boxL, boxT),
            size = androidx.compose.ui.geometry.Size(boxW, boxH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = Color(0xFF0EA5E9),
            topLeft = Offset(boxL, boxT),
            size = androidx.compose.ui.geometry.Size(boxW, boxH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f, 12f),
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f))
        )
    }

    // 2. Anchored Side Scrollable 2x2 Grid Picker Card (10 ordered candidates)
    val density = androidx.compose.ui.platform.LocalDensity.current
    val cardWidthPx = with(density) { 216.dp.toPx() }
    val cardHeightPx = with(density) { 248.dp.toPx() }
    val rightX = boxL + boxW + 14f
    val placeRight = rightX + cardWidthPx <= boardViewportSize.width - 12f
    val cardX = (if (placeRight) rightX else (boxL - cardWidthPx - 14f)).coerceIn(10f, (boardViewportSize.width - cardWidthPx - 10f).coerceAtLeast(10f))
    val cardY = (boxT + boxH / 2f - cardHeightPx / 2f).coerceIn(10f, (boardViewportSize.height - cardHeightPx - 80f).coerceAtLeast(10f))

    Column(
        modifier = Modifier
            .offset { IntOffset(cardX.toInt(), cardY.toInt()) }
            .width(216.dp)
            .height(248.dp)
            .shadow(20.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x380EA5E9))
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF0F0F7FF))))
            .border(1.4.dp, Brush.verticalGradient(listOf(Color.White, Color(0xFF7DD3FC))), RoundedCornerShape(18.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Similar Diagrams (${picker.candidates.size})",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MsColors.InkDark
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE2E8F0))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) { CloseXIcon(MsColors.InkDark, 10.dp) }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            gridItems(picker.candidates) { cand ->
                val idx = picker.candidates.indexOf(cand)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(if (idx == 0) 1.6.dp else 1.dp, if (idx == 0) Color(0xFF0EA5E9) else Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                        .clickable {
                            val built = AiShapePenEngine.buildCandidateReplacement(
                                candidateName = cand.name,
                                state = picker,
                                activeColor = activeColor,
                                strokeWidth = (strokeWidth / canvasZoom.coerceAtLeast(0.0005f)).coerceIn(2f, 24f),
                                isRainbow = isRainbowColor
                            )
                            val removeIds = picker.batchStrokes.map { it.id }.toSet()
                            val curP = pages[currentPageIdx]
                            val darkBoard = (curP.background == BoardBackground.DARK_SLATE || curP.background == BoardBackground.BLACKBOARD)
                            val adapted = built.map { st ->
                                val lum = 0.299f * st.color.red + 0.587f * st.color.green + 0.114f * st.color.blue
                                val safeC = when {
                                    st.isRainbow -> st.color
                                    darkBoard && lum < 0.26f -> Color.White
                                    !darkBoard && lum > 0.88f -> Color(0xFF0F172A)
                                    else -> st.color
                                }
                                st.copy(color = safeC, isLocked = false)
                            }
                            mutatePage {
                                it.copy(strokes = it.strokes.filterNot { s -> s.id in removeIds } + adapted)
                            }
                            onDismiss()
                            onToast(cand.name)
                        }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Canvas(modifier = Modifier.size(54.dp)) {
                        val allPts = cand.previewStrokes.flatMap { it.points }
                        if (allPts.isNotEmpty()) {
                            var minX = Float.POSITIVE_INFINITY
                            var maxX = Float.NEGATIVE_INFINITY
                            var minY = Float.POSITIVE_INFINITY
                            var maxY = Float.NEGATIVE_INFINITY
                            for (pt in allPts) {
                                if (pt.x < minX) minX = pt.x
                                if (pt.x > maxX) maxX = pt.x
                                if (pt.y < minY) minY = pt.y
                                if (pt.y > maxY) maxY = pt.y
                            }
                            val bw = (maxX - minX).coerceAtLeast(1f)
                            val bh = (maxY - minY).coerceAtLeast(1f)
                            val pad = with(density) { 5.dp.toPx() }
                            val availW = (size.width - pad * 2f).coerceAtLeast(8f)
                            val availH = (size.height - pad * 2f).coerceAtLeast(8f)
                            val scale = kotlin.math.min(availW / bw, availH / bh)
                            val bCx = (minX + maxX) * 0.5f
                            val bCy = (minY + maxY) * 0.5f
                            val cCx = size.width * 0.5f
                            val cCy = size.height * 0.5f
                            val strokePx = with(density) { 2.4.dp.toPx() }
                            for (st in cand.previewStrokes) {
                                if (st.points.size < 2) continue
                                val p = androidx.compose.ui.graphics.Path().apply {
                                    moveTo((st.points.first().x - bCx) * scale + cCx, (st.points.first().y - bCy) * scale + cCy)
                                    for (i in 1 until st.points.size) {
                                        lineTo((st.points[i].x - bCx) * scale + cCx, (st.points[i].y - bCy) * scale + cCy)
                                    }
                                }
                                val lum = 0.299f * st.color.red + 0.587f * st.color.green + 0.114f * st.color.blue
                                val previewCol = if (lum > 0.78f) Color(0xFF0284C7) else st.color
                                drawPath(p, previewCol, style = Stroke(width = strokePx, cap = StrokeCap.Round))
                            }
                        }
                    }
                    Text(
                        text = cand.name,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MsColors.InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.AiAssistantChatPopup(
    uiScale: Float,
    context: Context,
    scope: CoroutineScope,
    currentPage: BoardPage,
    agentActions: AgentActions,
    aiAnimator: AiBoardAnimator,
    aiApiKey: String,
    aiModelId: String,
    aiMessages: SnapshotStateList<AgentMessage>,
    aiListState: LazyListState,
    aiInput: String,
    onAiInputChange: (String) -> Unit,
    aiLoading: Boolean,
    onAiLoadingChange: (Boolean) -> Unit,
    aiStreamingMsgId: Long?,
    onAiStreamingMsgIdChange: (Long?) -> Unit,
    aiPlanTitle: String,
    onAiPlanTitleChange: (String) -> Unit,
    aiPlanDetail: String,
    onAiPlanDetailChange: (String) -> Unit,
    botAnimState: BotAnimState,
    onBotAnimStateChange: (BotAnimState) -> Unit,
    expandedThinkingIds: SnapshotStateList<Long>,
    pendingAiImageBase64: String?,
    pendingAiImagePreview: Bitmap?,
    pendingAiImageName: String?,
    onClearPendingImage: () -> Unit,
    onPickAiImage: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val sendPrompt: (String) -> Unit = { q ->
        val attachedImg = pendingAiImageBase64
        val hasBoardVisuals = currentPage.images.isNotEmpty() || currentPage.backgroundBitmap != null || currentPage.strokes.isNotEmpty()
        val lowerQ = q.lowercase()
        val needsBoardVision = attachedImg == null && hasBoardVisuals && (
            currentPage.images.isNotEmpty() ||
            listOf("board", "image", "png", "jpg", "photo", "diagram", "solve", "explain", "check", "read", "analyze", "kya", "dekho", "likha", "batao").any { lowerQ.contains(it) }
        )
        val finalImgBase64 = attachedImg ?: if (needsBoardVision) agentActions.captureBoardImageBase64() else null
        val displayMsg = if (attachedImg != null) "📎 $q" else q
        onClearPendingImage()
        val historySnapshot = aiMessages.toList()
        aiMessages.add(AgentMessage(System.nanoTime(), true, displayMsg))
        onAiPlanTitleChange("Thinking...")
        onAiPlanDetailChange("")
        onAiLoadingChange(true)
        onBotAnimStateChange(BotAnimState.THINKING)
        scope.launch {
            val resp = AiToolRouter.runAgent(
                baseUrl = BoardRepository.loadConfig(context, "ai_base_url").ifBlank { AiToolRouter.DEFAULT_BASE_URL },
                modelId = aiModelId,
                apiKey = aiApiKey,
                prompt = q,
                actions = agentActions,
                onPhaseChange = { phase -> onBotAnimStateChange(phase) },
                imageBase64 = finalImgBase64,
                onPlanUpdate = { title, detail ->
                    onAiPlanTitleChange(title)
                    onAiPlanDetailChange(detail)
                },
                conversationHistory = historySnapshot
            )
            onAiLoadingChange(false)
            val fullText = resp.text
            if (fullText.isNotEmpty()) {
                onBotAnimStateChange(BotAnimState.EXECUTING)
                onAiStreamingMsgIdChange(resp.id)
                aiMessages.add(AgentMessage(resp.id, isUser = false, text = "", toolExecuted = null))
                val msgIdx = aiMessages.lastIndex
                val words = fullText.split(Regex("(?<=\\s)"))
                val stepDelay = if (words.size > 60) 10L else 18L
                val sb = StringBuilder()
                for (w in words) {
                    if (w.isEmpty()) continue
                    sb.append(w)
                    if (msgIdx in aiMessages.indices) {
                        aiMessages[msgIdx] = aiMessages[msgIdx].copy(text = sb.toString())
                    }
                    delay(stepDelay)
                }
                if (msgIdx in aiMessages.indices) {
                    aiMessages[msgIdx] = resp
                }
                onAiStreamingMsgIdChange(null)
            } else {
                aiMessages.add(resp)
            }
            onBotAnimStateChange(BotAnimState.IDLE)
        }
    }

    val chatCfg = LocalConfiguration.current
    val chatScreenW = chatCfg.screenWidthDp.toFloat().coerceAtLeast(480f)
    val chatScreenH = chatCfg.screenHeightDp.toFloat().coerceAtLeast(360f)
    val chatWidthDp = (348f * uiScale).coerceIn(300f, (chatScreenW * 0.44f).coerceAtLeast(310f)).dp
    val chatMaxHeightDp = (chatScreenH - 108f * uiScale).coerceIn(260f, 560f).dp
    val feedMaxHeightDp = (chatMaxHeightDp.value - 158f).coerceAtLeast(120f).dp

    Column(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .imePadding()
            .padding(end = (16f * uiScale).dp, bottom = (72f * uiScale).dp)
            .width(chatWidthDp)
            .heightIn(max = chatMaxHeightDp)
            .shadow(28.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x440284C7), spotColor = Color(0x331E293B))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF2F1F7FF), Color(0xEDE6F0FF))))
            .border(1.6.dp, Brush.linearGradient(listOf(Color.White, Color(0xAA7DD3FC), Color(0x7793C5FD))), RoundedCornerShape(24.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: Animated M Bot Face + MSBoard Ai + Online/Thinking dot + X
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MsBotAvatar(state = if (aiAnimator.isAnimating) BotAnimState.EXECUTING else botAnimState, size = 38.dp)
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("MSBoard", fontWeight = FontWeight.ExtraBold, color = MsColors.InkDark, fontSize = 14.sp)
                        Text("Ai", fontWeight = FontWeight.ExtraBold, color = MsColors.SelectBlue, fontSize = 14.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val dotColor = when {
                            aiApiKey.isBlank() -> MsColors.DangerRed
                            aiAnimator.isAnimating -> MsColors.LightBlue
                            else -> Color(0xFF22C55E)
                        }
                        val statusText = when {
                            aiApiKey.isBlank() -> "API Required"
                            aiAnimator.isAnimating -> "Writing..."
                            else -> "Online"
                        }
                        Box(modifier = Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(dotColor))
                        Text(statusText, fontSize = 10.sp, color = MsColors.TextMuted, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (aiApiKey.isBlank()) {
                    PopupChip("API", selected = true) { onOpenSettings() }
                }
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFF1F5F9))
                        .border(1.dp, Color.White, RoundedCornerShape(50))
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) { CloseXIcon(MsColors.InkDark, 11.dp) }
            }
        }

        // Smooth Auto-Scroll during AI planning, typing & new messages
        LaunchedEffect(aiMessages.size, aiMessages.lastOrNull()?.text?.length, aiLoading, aiPlanTitle, aiPlanDetail) {
            val targetIdx = if (aiLoading) aiMessages.size else (aiMessages.size - 1)
            if (targetIdx >= 0) {
                aiListState.animateScrollToItem(index = targetIdx, scrollOffset = 10_000)
            }
        }

        // Chat Bubble Feed (anti-collapse weighted height for all screen sizes & image attachments)
        LazyColumn(
            state = aiListState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(min = 64.dp, max = feedMaxHeightDp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(aiMessages, key = { it.id }) { msg ->
                val isStreaming = aiStreamingMsgId == msg.id
                val isExpanded = msg.id in expandedThinkingIds
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x140F172A))
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (msg.isUser) Brush.linearGradient(listOf(Color(0xFFE0EAFF), Color(0xFFDCE8FF)))
                            else Brush.linearGradient(listOf(Color(0xFAFFFFFF), Color(0xF4F8FAFC)))
                        )
                        .border(1.dp, Color.White, RoundedCornerShape(14.dp))
                        .padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!msg.isUser && !msg.thinkingLog.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (isExpanded) expandedThinkingIds.remove(msg.id)
                                    else expandedThinkingIds.add(msg.id)
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            SkyBlueThinkingSpinner(spinning = false, sizeDp = 14.dp)
                            Text(
                                text = if (isExpanded) "Hide thinking ⌃" else "Show thinking ⌄",
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0284C7)
                            )
                        }
                        if (isExpanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(start = 6.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
                                )
                                Text(
                                    text = msg.thinkingLog,
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isStreaming) "${msg.text}▍" else msg.text,
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = if (msg.isUser) FontWeight.Medium else FontWeight.Normal,
                        color = Color(0xFF1E293B)
                    )
                    msg.toolExecuted?.let {
                        Text(
                            text = "✓ $it",
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 10.sp,
                            color = MsColors.SelectBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                }
            }
            if (aiLoading) {
                item(key = "ai_thinking_indicator") {
                    var liveThinkingExpanded by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xF6FFFFFF))
                            .border(1.dp, Color(0xCCBAE6FD), RoundedCornerShape(14.dp))
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { liveThinkingExpanded = !liveThinkingExpanded }
                                .padding(vertical = 2.dp)
                        ) {
                            SkyBlueThinkingSpinner(spinning = true, sizeDp = 16.dp)
                            Text(
                                text = if (liveThinkingExpanded) "Thinking... ⌃" else "Thinking... ⌄",
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0284C7),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val liveSummary = aiPlanDetail.lines().lastOrNull { it.isNotBlank() }?.trim().orEmpty()
                        if (aiPlanDetail.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min)
                                    .padding(start = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                AnimatedVerticalThinkingBar()
                                Text(
                                    text = if (liveThinkingExpanded) aiPlanDetail else liveSummary,
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 11.sp,
                                    lineHeight = 15.5.sp,
                                    maxLines = if (liveThinkingExpanded) 5 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }
                }
            }
        }


        // Attached Image Preview Chip (fixed height + single-line ellipsis so chat never collapses)
        if (pendingAiImagePreview != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .shadow(3.dp, RoundedCornerShape(13.dp), ambientColor = Color(0x220284C7))
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFEFF6FF), Color(0xFFDBEAFE))))
                    .border(1.2.dp, Color(0xFF93C5FD), RoundedCornerShape(13.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                androidx.compose.foundation.Image(
                    bitmap = pendingAiImagePreview!!.asImageBitmap(),
                    contentDescription = "Attached Image",
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .border(1.dp, Color.White, RoundedCornerShape(7.dp))
                )
                Text(
                    text = pendingAiImageName ?: "Image ready for AI analysis",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E3A8A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "×",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626),
                    modifier = Modifier
                        .clickable {
                            onClearPendingImage()
                        }
                        .padding(horizontal = 4.dp)
                )
            }
        }

        // Smooth Auto-Expanding Liquid Glass Input Pill (grows smoothly up to 5 lines, then scrolls)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(140))
                .shadow(5.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x1E0284C7))
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE8F8FAFC))))
                .border(1.2.dp, Color.White, RoundedCornerShape(22.dp))
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val inputScroll = rememberScrollState()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 24.dp, max = 96.dp)
                    .padding(vertical = 4.dp)
                    .verticalScroll(inputScroll),
                contentAlignment = Alignment.CenterStart
            ) {
                if (aiInput.isEmpty()) {
                    Text(
                        text = "Ask in Hinglish or English...",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.5.sp,
                        color = MsColors.TextMuted.copy(alpha = 0.8f)
                    )
                }
                BasicTextField(
                    value = aiInput,
                    onValueChange = { onAiInputChange(it) },
                    singleLine = false,
                    maxLines = 5,
                    textStyle = TextStyle(
                        fontFamily = FontFamily.SansSerif,
                        color = Color(0xFF1E293B),
                        fontSize = 12.5.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    cursorBrush = SolidColor(MsColors.SelectBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // Clean Vector Attach Button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (pendingAiImageBase64 != null) Color(0xFFDBEAFE) else Color(0x77E2E8F0))
                    .border(1.dp, Color(0xAAFFFFFF), RoundedCornerShape(50))
                    .clickable(enabled = !aiLoading) {
                        onPickAiImage()
                    },
                contentAlignment = Alignment.Center
            ) {
                AttachClipIcon(
                    tint = if (pendingAiImageBase64 != null) MsColors.SelectBlue else MsColors.InkDark,
                    sizeDp = 17.dp
                )
            }
            val canSend = !aiLoading && (aiInput.isNotBlank() || pendingAiImageBase64 != null)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.linearGradient(
                            if (canSend) listOf(MsColors.SelectBlue, MsColors.AiPurpleStart)
                            else listOf(Color(0xFF93C5FD), Color(0xFFA5B4FC))
                        )
                    )
                    .clickable(enabled = canSend) {
                        val q = aiInput.trim().ifBlank { "Analyze this image and explain clearly." }
                        onAiInputChange("")
                        sendPrompt(q)
                    },
                contentAlignment = Alignment.Center
            ) {
                SendPlaneIcon(tint = Color.White, sizeDp = 17.dp)
            }
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.MsPagesDrawerPopup(
    uiScale: Float,
    popupBottomGap: Dp,
    pages: SnapshotStateList<BoardPage>,
    currentPageIdx: Int,
    onSelectPage: (Int) -> Unit,
    onClose: () -> Unit
) {
    var draggingPageId by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val rowStepPx = with(density) { 102.dp.toPx() }
    val edgeZonePx = with(density) { 46.dp.toPx() }
    val scrollSpeedPx = with(density) { 8.dp.toPx() }
    val latestCurrentIdx by rememberUpdatedState(currentPageIdx)
    val listState = rememberLazyListState()
    var viewportHeightPx by remember { mutableFloatStateOf(0f) }

    fun tryLiveSwap(pageId: Int) {
        var curDrag = pages.indexOfFirst { it.id == pageId }
        if (curDrag !in pages.indices || pages.size < 2) return
        val activeId = pages.getOrNull(latestCurrentIdx)?.id
        while (dragOffsetY > rowStepPx * 0.52f && curDrag < pages.lastIndex) {
            val moved = pages.removeAt(curDrag)
            curDrag += 1
            pages.add(curDrag, moved)
            dragOffsetY -= rowStepPx
        }
        while (dragOffsetY < -rowStepPx * 0.52f && curDrag > 0) {
            val moved = pages.removeAt(curDrag)
            curDrag -= 1
            pages.add(curDrag, moved)
            dragOffsetY += rowStepPx
        }
        if (activeId != null) {
            val newActive = pages.indexOfFirst { it.id == activeId }
            if (newActive >= 0 && newActive != latestCurrentIdx) {
                onSelectPage(newActive)
            }
        }
    }

    LaunchedEffect(draggingPageId) {
        val activeDragId = draggingPageId ?: return@LaunchedEffect
        while (draggingPageId == activeDragId) {
            kotlinx.coroutines.delay(16L)
            val vpH = viewportHeightPx
            if (vpH <= 0f) continue
            val itemInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeDragId } ?: continue
            val visualTop = itemInfo.offset + dragOffsetY
            val visualBottom = visualTop + itemInfo.size
            if (visualBottom > vpH - edgeZonePx && listState.canScrollForward) {
                val scrolled = listState.scrollBy(scrollSpeedPx)
                if (scrolled > 0f) {
                    dragOffsetY += scrolled * 0.35f
                    tryLiveSwap(activeDragId)
                }
            } else if (visualTop < edgeZonePx && listState.canScrollBackward) {
                val scrolled = listState.scrollBy(-scrollSpeedPx)
                if (scrolled < 0f) {
                    dragOffsetY += scrolled * 0.35f
                    tryLiveSwap(activeDragId)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = (10f * uiScale).dp, bottom = popupBottomGap)
            .width(196.dp)
            .shadow(22.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x382563EB))
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xF8FFFFFF), Color(0xEAF0F6FF))))
            .border(1.3.dp, Brush.verticalGradient(listOf(Color.White, Color(0x8893C5FD))), RoundedCornerShape(20.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pages (${pages.size})",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = MsColors.InkDark,
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFF1F5F9))
                    .border(1.dp, Color.White, RoundedCornerShape(50))
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) { CloseXIcon(MsColors.InkDark, 10.dp) }
        }

        val thumbCache = remember { android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(20) }
        val thumbSemaphore = remember { kotlinx.coroutines.sync.Semaphore(2) }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .heightIn(max = 264.dp)
                .onSizeChanged { viewportHeightPx = it.height.toFloat() },
            userScrollEnabled = draggingPageId == null,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(pages, key = { idx, p -> "${p.id}_$idx" }) { idx, p ->
                val isDragging = draggingPageId == p.id
                val isActive = idx == latestCurrentIdx
                val scaleAnim by animateFloatAsState(
                    targetValue = if (isDragging) 1.04f else 1f,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 1200f),
                    label = "page_drag_scale"
                )
                val thumbKey = "${p.id}_${idx}_${p.strokes.size}_${p.backgroundBitmap?.hashCode() ?: 0}_${p.background.name}_${p.customBackgroundColor ?: 0}"
                val bgBmpRef = p.backgroundBitmap
                val bgColorInt = p.customBackgroundColor ?: when (p.background) {
                    BoardBackground.DARK_SLATE -> 0xFF0F172A.toInt()
                    BoardBackground.BLACKBOARD -> 0xFF0F2419.toInt()
                    else -> 0xFFFFFFFF.toInt()
                }
                val strokesSnap = remember(thumbKey) { p.strokes.take(40) }
                val previewBmp by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
                    initialValue = thumbCache.get(thumbKey),
                    key1 = thumbKey
                ) {
                    thumbCache.get(thumbKey)?.let {
                        value = it
                        return@produceState
                    }
                    val rendered = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        thumbSemaphore.acquire()
                        try {
                            val bmp = Bitmap.createBitmap(160, 90, Bitmap.Config.RGB_565)
                            val c = android.graphics.Canvas(bmp)
                            c.drawColor(bgColorInt)
                            if (bgBmpRef != null && !bgBmpRef.isRecycled) {
                                runCatching {
                                    val bw = bgBmpRef.width.toFloat().coerceAtLeast(1f)
                                    val bh = bgBmpRef.height.toFloat().coerceAtLeast(1f)
                                    val sc = minOf(160f / bw, 90f / bh)
                                    val dw = (bw * sc).toInt().coerceAtLeast(1)
                                    val dh = (bh * sc).toInt().coerceAtLeast(1)
                                    val dx = (160 - dw) / 2
                                    val dy = (90 - dh) / 2
                                    val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
                                    c.drawBitmap(bgBmpRef, null, android.graphics.Rect(dx, dy, dx + dw, dy + dh), paint)
                                }
                            }
                            if (strokesSnap.isNotEmpty()) {
                                val sp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                    style = android.graphics.Paint.Style.STROKE
                                    strokeCap = android.graphics.Paint.Cap.ROUND
                                    strokeWidth = 2f
                                }
                                val sx = 160f / 1280f
                                val sy = 90f / 720f
                                for (st in strokesSnap) {
                                    if (st.points.size < 2) continue
                                    sp.color = st.color.toArgb()
                                    val path = android.graphics.Path()
                                    path.moveTo(st.points.first().x * sx, st.points.first().y * sy)
                                    for (ptIdx in 1 until st.points.size step 2) {
                                        path.lineTo(st.points[ptIdx].x * sx, st.points[ptIdx].y * sy)
                                    }
                                    c.drawPath(path, sp)
                                }
                            }
                            bmp.asImageBitmap()
                        } catch (_: Throwable) {
                            thumbCache.evictAll()
                            System.gc()
                            null
                        } finally {
                            thumbSemaphore.release()
                        }
                    }
                    if (rendered != null) {
                        thumbCache.put(thumbKey, rendered)
                        value = rendered
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(94.dp)
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer(
                            scaleX = scaleAnim,
                            scaleY = scaleAnim,
                            translationY = if (isDragging) dragOffsetY else 0f
                        )
                        .shadow(if (isDragging) 14.dp else if (isActive) 7.dp else 2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x380284C7))
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(
                            width = if (isDragging || isActive) 2.2.dp else 1.1.dp,
                            color = if (isDragging || isActive) Color(0xFF0284C7) else Color(0xFFBAE6FD),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .pointerInput(p.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingPageId = p.id
                                    dragOffsetY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetY += dragAmount.y
                                    tryLiveSwap(p.id)
                                },
                                onDragEnd = {
                                    runCatching { tryLiveSwap(p.id) }
                                    draggingPageId = null
                                    dragOffsetY = 0f
                                },
                                onDragCancel = {
                                    draggingPageId = null
                                    dragOffsetY = 0f
                                }
                            )
                        }
                        .clickable {
                            val safeIdx = pages.indexOfFirst { it.id == p.id }
                            if (safeIdx in pages.indices) {
                                onSelectPage(safeIdx)
                                onClose()
                            }
                        }
                ) {
                    val bmpSnap = previewBmp
                    if (bmpSnap != null) {
                        Image(
                            bitmap = bmpSnap,
                            contentDescription = "Slide ${idx + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(p.customBackgroundColor ?: if (p.background == BoardBackground.DARK_SLATE) 0xFF0F172A.toInt() else 0xFFF8FAFC.toInt()))
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .shadow(4.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isActive) Color(0xEE0284C7) else Color(0xCC0F172A))
                            .border(1.dp, Color.White, RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }

                    if (pages.size > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(26.dp)
                                .shadow(3.dp, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xEEFEE2E2))
                                .border(1.dp, Color.White, RoundedCornerShape(8.dp))
                                .clickable {
                                    val rmIdx = pages.indexOfFirst { it.id == p.id }
                                    if (rmIdx in pages.indices && pages.size > 1) {
                                        pages.removeAt(rmIdx)
                                        onSelectPage(latestCurrentIdx.coerceIn(0, pages.lastIndex))
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            TrashVectorIcon(MsColors.DangerRed, 13.dp)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun BoxScope.SharedDockPopupsOverlay(
    uiScale: Float,
    popupBottomGap: Dp,
    scope: CoroutineScope,
    activePopup: ActivePopup,
    onActivePopupChange: (ActivePopup) -> Unit,
    activeTool: DockTool,
    onActiveToolChange: (DockTool) -> Unit,
    activeColor: Color,
    activeShapeKind: ShapeKind,
    onActiveShapeKindChange: (ShapeKind) -> Unit,
    shapeDashed: Boolean,
    onShapeDashedChange: (Boolean) -> Unit,
    shapeSearchQuery: String,
    onShapeSearchQueryChange: (String) -> Unit,
    eraserRadiusPx: Float,
    onEraserRadiusChange: (Float) -> Unit,
    eraserSizePreviewActive: Boolean,
    onEraserSizePreviewActiveChange: (Boolean) -> Unit,
    confirmClearPage: Boolean,
    onConfirmClearPageChange: (Boolean) -> Unit,
    currentPage: BoardPage,
    mutatePage: ((BoardPage) -> BoardPage) -> Unit,
    noteInput: String,
    onNoteInputChange: (String) -> Unit,
    stickyBgColor: Color,
    onStickyBgColorChange: (Color) -> Unit,
    modelSearch: String,
    onModelSearchChange: (String) -> Unit,
    sketchfabLoading: Boolean,
    onSketchfabLoadingChange: (Boolean) -> Unit,
    sketchfabError: String?,
    onSketchfabErrorChange: (String?) -> Unit,
    sketchfabResults: List<SketchfabModelResult>,
    onSketchfabResultsChange: (List<SketchfabModelResult>) -> Unit,
    showRuler: Boolean,
    onShowRulerChange: (Boolean) -> Unit,
    showProtractor: Boolean,
    onShowProtractorChange: (Boolean) -> Unit,
    showSetSquare: Boolean,
    onShowSetSquareChange: (Boolean) -> Unit,
    showCompass: Boolean,
    onShowCompassChange: (Boolean) -> Unit,
    showPlotter: Boolean,
    onShowPlotterChange: (Boolean) -> Unit,
    onPickImage: () -> Unit,
    onImportPdf: () -> Unit
) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .imePadding()
            .padding(bottom = popupBottomGap)
            .shadow(22.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x330F172A))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xDCF1F5F9))))
            .border(1.2.dp, Brush.verticalGradient(listOf(Color.White, Color(0x66CBD5E1))), RoundedCornerShape(22.dp))
            .padding(12.dp)
    ) {
        when (activePopup) {
            ActivePopup.MENU, ActivePopup.SETTINGS, ActivePopup.CUSTOMIZE_UI, ActivePopup.CONTROL, ActivePopup.PEN -> Unit

            ActivePopup.ERASER -> {
                Column(
                    modifier = Modifier.width(330.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Flat3DEraserPuckView(sizeDp = 32.dp)
                        Slider(
                            value = eraserRadiusPx,
                            onValueChange = {
                                onEraserRadiusChange(it)
                                onEraserSizePreviewActiveChange(true)
                            },
                            onValueChangeFinished = { onEraserSizePreviewActiveChange(false )},
                            valueRange = 14f..140f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${eraserRadiusPx.toInt()}px",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MsColors.SelectBlue
                        )
                        IconBtnChip(isDanger = true, onClick = { onConfirmClearPageChange(true )}) { TrashVectorIcon(MsColors.DangerRed, 17.dp) }
                    }
                    if (confirmClearPage) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Confirm clear entire page?", fontSize = 12.sp, color = MsColors.DangerRed, fontWeight = FontWeight.Bold)
                            PopupChip("Yes, Clear", isDanger = true) {
                                mutatePage { it.copy(strokes = emptyList(), textItems = emptyList(), models3D = emptyList(), sketchfabModels = emptyList(), images = emptyList()) }
                                onConfirmClearPageChange(false)
                                onActivePopupChange(ActivePopup.NONE)
                            }
                            PopupChip("Cancel") { onConfirmClearPageChange(false )}
                        }
                    }
                }
            }

            ActivePopup.SHAPES -> {
                val filteredShapes = ShapeKind.entries.mapIndexed { idx, kind -> idx to kind }
                    .filter { (_, kind) ->
                        shapeSearchQuery.isBlank() ||
                            kind.label.contains(shapeSearchQuery, ignoreCase = true) ||
                            kind.name.contains(shapeSearchQuery, ignoreCase = true)
                    }
                Column(
                    modifier = Modifier.width(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Top Row: Search Bar + Dashed Toggle + Close X
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = shapeSearchQuery,
                            onValueChange = { onShapeSearchQueryChange(it )},
                            placeholder = { Text("Search ${ShapeKind.entries.size} shapes...", fontSize = 11.sp, color = MsColors.TextMuted) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconBtnChip(selected = shapeDashed, onClick = { onShapeDashedChange(!shapeDashed )}) {
                            Text(if (shapeDashed) "- -" else "—", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (shapeDashed) MsColors.SelectBlue else MsColors.InkDark)
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFF1F5F9))
                                .border(1.dp, Color.White, RoundedCornerShape(50))
                                .clickable { onActivePopupChange(ActivePopup.NONE )},
                            contentAlignment = Alignment.Center
                        ) { CloseXIcon(MsColors.InkDark, 12.dp) }
                    }
                    // 5-Column Scrollable Grid matching 1000391097.png
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        val rows = filteredShapes.chunked(5)
                        items(rows) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                rowItems.forEach { (sIdx, k) ->
                                    val sel = activeShapeKind == k
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .shadow(if (sel) 6.dp else 2.dp, RoundedCornerShape(14.dp), ambientColor = Color(0x180F172A))
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (sel) Color(0xFFE0EAFF) else Color(0xF5FFFFFF)
                                            )
                                            .border(
                                                width = if (sel) 1.5.dp else 1.dp,
                                                color = if (sel) MsColors.SelectBlue else Color(0xFFDCE6F7),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                onActiveShapeKindChange(k)
                                                onActiveToolChange(DockTool.SHAPES)
                                                onActivePopupChange(ActivePopup.NONE)
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        ShapePreviewIcon(sIdx, if (sel) MsColors.SelectBlue else MsColors.InkDark, 22.dp)
                                        Text(
                                            text = k.label,
                                            fontSize = 9.5.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (sel) MsColors.SelectBlue else MsColors.InkDark,
                                            maxLines = 1
                                        )
                                    }
                                }
                                repeat(5 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            ActivePopup.MODEL_3D -> {
                LaunchedEffect(Unit) {
                    if (sketchfabResults.isEmpty() && !sketchfabLoading) {
                        onSketchfabLoadingChange(true)
                        onSketchfabErrorChange(null)
                        SketchfabRepository.searchModels(modelSearch).fold(
                            onSuccess = { onSketchfabResultsChange(it )},
                            onFailure = { onSketchfabErrorChange(it.message ?: "Network error" )}
                        )
                        onSketchfabLoadingChange(false)
                    }
                }
                Column(modifier = Modifier.width(450.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .shadow(6.dp, RoundedCornerShape(8.dp), ambientColor = Color(0x550284C7))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(MsColors.SelectBlue, MsColors.AiPurpleStart))),
                                contentAlignment = Alignment.Center
                            ) {
                                Cube3DIcon(Color.White, 15.dp)
                            }
                            Text("3D Library", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = MsColors.InkDark)
                            Text("WebGL", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0x180284C7))
                                    .padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9))
                                .border(1.dp, Color.White, CircleShape)
                                .clickable { onActivePopupChange(ActivePopup.NONE) },
                            contentAlignment = Alignment.Center
                        ) { CloseXIcon(MsColors.InkDark, 10.dp) }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xEAFFFFFF))
                            .border(1.dp, Color(0xFFD8E4F8), RoundedCornerShape(14.dp))
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BasicTextField(
                            value = modelSearch,
                            onValueChange = { onModelSearchChange(it) },
                            singleLine = true,
                            textStyle = TextStyle(color = MsColors.InkDark, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(MsColors.SelectBlue),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (modelSearch.isBlank()) {
                                    Text("Search 3D models (Heart, DNA, Atom...)", fontSize = 11.5.sp, color = MsColors.TextMuted)
                                }
                                inner()
                            }
                        )
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.linearGradient(listOf(MsColors.SelectBlue, MsColors.AiPurpleStart)))
                                .clickable {
                                    scope.launch {
                                        onSketchfabLoadingChange(true)
                                        onSketchfabErrorChange(null)
                                        SketchfabRepository.searchModels(modelSearch).fold(
                                            onSuccess = { onSketchfabResultsChange(it) },
                                            onFailure = { onSketchfabErrorChange(it.message ?: "Network error") }
                                        )
                                        onSketchfabLoadingChange(false)
                                    }
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) { Text("Search", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf("human heart", "dna helix", "solar system", "atom", "volcano", "plant cell", "electric motor", "earth globe", "brain", "skeleton").forEach { topic ->
                            PopupChip(topic.replaceFirstChar { it.uppercase() }, selected = modelSearch.equals(topic, true)) {
                                onModelSearchChange(topic)
                                scope.launch {
                                    onSketchfabLoadingChange(true)
                                    onSketchfabErrorChange(null)
                                    SketchfabRepository.searchModels(topic).fold(
                                        onSuccess = { onSketchfabResultsChange(it) },
                                        onFailure = { onSketchfabErrorChange(it.message ?: "Network error") }
                                    )
                                    onSketchfabLoadingChange(false)
                                }
                            }
                        }
                    }
                    if (sketchfabLoading) {
                        Text("Searching 3D models...", fontSize = 10.5.sp, color = MsColors.SelectBlue, fontWeight = FontWeight.SemiBold)
                    } else if (sketchfabError != null) {
                        Text("Error: $sketchfabError", fontSize = 10.5.sp, color = MsColors.DangerRed)
                    }
                    LazyColumn(modifier = Modifier.heightIn(max = 195.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(sketchfabResults, key = { it.uid }) { item ->
                            var thumbBmp by remember(item.uid, item.thumbnailUrl) { mutableStateOf<Bitmap?>(null) }
                            LaunchedEffect(item.uid, item.thumbnailUrl) {
                                if (item.thumbnailUrl.isNotBlank()) {
                                    thumbBmp = SketchfabRepository.loadThumbnail(item.thumbnailUrl)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5FF))))
                                    .border(1.dp, Color(0xFFDCE6F7), RoundedCornerShape(14.dp))
                                    .clickable {
                                        mutatePage { cur ->
                                            cur.copy(
                                                sketchfabModels = cur.sketchfabModels + BoardSketchfabModel(
                                                    id = System.nanoTime(),
                                                    uid = item.uid,
                                                    title = item.name,
                                                    embedUrl = item.embedUrl,
                                                    position = Offset(240f, 100f)
                                                )
                                            )
                                        }
                                        onActivePopupChange(ActivePopup.NONE)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 76.dp, height = 52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))))
                                        .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = thumbBmp
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = item.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text("3D", color = MsColors.LightBlue, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MsColors.InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "by ${item.author} • ${item.likeCount} likes • ${item.viewCount} views",
                                        fontSize = 10.sp,
                                        color = MsColors.TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Open 3D",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(Brush.linearGradient(listOf(MsColors.SelectBlue, MsColors.AiPurpleStart)))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            ActivePopup.GEOMETRY -> {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconBtnChip(selected = showRuler, onClick = { onShowRulerChange(!showRuler); onActivePopupChange(ActivePopup.NONE )}) { RulerVectorIcon(if (showRuler) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                    IconBtnChip(selected = showProtractor, onClick = { onShowProtractorChange(!showProtractor); onActivePopupChange(ActivePopup.NONE )}) { ProtractorIcon(if (showProtractor) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                    IconBtnChip(selected = showCompass, onClick = { onShowCompassChange(!showCompass); onActivePopupChange(ActivePopup.NONE )}) { CompassToolIcon(if (showCompass) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                    IconBtnChip(selected = showSetSquare, onClick = { onShowSetSquareChange(!showSetSquare); onActivePopupChange(ActivePopup.NONE )}) { SetSquareIcon(if (showSetSquare) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                    IconBtnChip(selected = showPlotter, onClick = { onShowPlotterChange(!showPlotter); onActivePopupChange(ActivePopup.NONE )}) { FunctionGraphIcon(if (showPlotter) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                    IconBtnChip(selected = currentPage.background == BoardBackground.GRAPH_PAPER, onClick = {
                        mutatePage { cur -> cur.copy(background = if (cur.background == BoardBackground.GRAPH_PAPER) BoardBackground.WHITE else BoardBackground.GRAPH_PAPER) }
                        onActivePopupChange(ActivePopup.NONE)
                    }) { GridPaperIcon(if (currentPage.background == BoardBackground.GRAPH_PAPER) MsColors.SelectBlue else MsColors.InkDark, 19.dp) }
                }
            }

            ActivePopup.INSERT -> {
                Column(modifier = Modifier.width(380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconBtnChip(onClick = { onPickImage() }) { ImageFrameIcon(MsColors.InkDark, 18.dp) }
                        IconBtnChip(onClick = { onImportPdf() }) { PdfDocIcon(MsColors.InkDark, 18.dp) }
                        IconBtnChip(onClick = {
                            val rootC = Offset(620f, 300f)
                            val b1 = Offset(400f, 180f)
                            val b2 = Offset(840f, 180f)
                            val b3 = Offset(620f, 440f)
                            mutatePage { cur ->
                                cur.copy(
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
                            }
                            onActivePopupChange(ActivePopup.NONE)
                        }) { MindMapIcon(MsColors.SelectBlue, 18.dp) }
                        IconBtnChip(onClick = {
                            mutatePage { cur ->
                                cur.copy(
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
                            }
                            onActivePopupChange(ActivePopup.NONE)
                        }) { FormulaIcon(MsColors.AiPurpleStart, 18.dp) }
                    }
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { onNoteInputChange(it )},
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
                                    .clickable { onStickyBgColorChange(c )}
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (noteInput.isNotBlank()) {
                                    val txt = noteInput.trim()
                                    mutatePage { cur ->
                                        cur.copy(textItems = cur.textItems + BoardTextItem(System.nanoTime(), txt, Offset(340f, 220f), activeColor))
                                    }
                                    onNoteInputChange("")
                                    onActivePopupChange(ActivePopup.NONE)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MsColors.SelectBlue)
                        ) { Text("Add Text", fontSize = 12.sp) }
                        Button(
                            onClick = {
                                if (noteInput.isNotBlank()) {
                                    val txt = noteInput.trim()
                                    mutatePage { cur ->
                                        cur.copy(
                                            textItems = cur.textItems + BoardTextItem(
                                                System.nanoTime(), txt, Offset(340f, 220f), bgColor = stickyBgColor
                                            )
                                        )
                                    }
                                    onNoteInputChange("")
                                    onActivePopupChange(ActivePopup.NONE)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = stickyBgColor)
                        ) { Text("Sticky Note", fontSize = 12.sp, color = MsColors.InkDark) }
                    }
                }
            }

            ActivePopup.MORE -> Unit

            ActivePopup.PAGES -> Unit
            ActivePopup.AI -> Unit
            ActivePopup.NONE -> Unit
        }
    }
}

@Composable
private fun SavePptxProjectDialog(
    context: Context,
    scope: CoroutineScope,
    savePptxNameInput: String,
    onSavePptxNameInputChange: (String) -> Unit,
    pages: SnapshotStateList<BoardPage>,
    onDismiss: () -> Unit,
    onRequestFullStorageAccess: () -> Unit,
    onTransferProgress: (TransferProgressState?) -> Unit,
    onMenuStatusMsg: (String?) -> Unit,
    onLaunchSavePptxSaf: (String) -> Unit
) {
    val hasFullPerm = hasFullStoragePermission(context)
    val safeName = savePptxNameInput.trim().ifBlank { "MsBoard_Presentation" }.replace(Regex("""[\\/:*?"<>|]"""), "_").removeSuffix(".pptx")
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(92f)
            .background(Color(0x550F172A))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(390.dp)
                .imePadding()
                .liquidGlass3D(cornerRadius = 24.dp, elevation = 24.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Save Presentation (.pptx)",
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MsColors.InkDark
            )
            OutlinedTextField(
                value = savePptxNameInput,
                onValueChange = { onSavePptxNameInputChange(it) },
                label = { Text("File Name (.pptx)", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (hasFullPerm) {
                Text(
                    text = "Saves directly to: MsBoard/$safeName.pptx",
                    fontSize = 11.sp,
                    color = Color(0xFF15803D),
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = "Full file permission not granted — choose where you want to save $safeName.pptx, or grant permission.",
                    fontSize = 11.sp,
                    color = Color(0xFFB45309),
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE2E8F0))
                ) {
                    Text("Cancel", color = MsColors.InkDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (!hasFullPerm) {
                    Button(
                        onClick = { onRequestFullStorageAccess() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9))
                    ) {
                        Text("Grant", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = {
                        if (hasFullStoragePermission(context)) {
                            val snapshot = pages.toList()
                            val targetFile = File(msBoardPublicFolder(), "$safeName.pptx")
                            scope.launch {
                                onDismiss()
                                val done = java.util.concurrent.atomic.AtomicBoolean(false)
                                val mainH = android.os.Handler(android.os.Looper.getMainLooper())
                                onTransferProgress(TransferProgressState(true, 0, snapshot.size.coerceAtLeast(1), "Exporting $safeName.pptx"))
                                val res = try {
                                    withContext(Dispatchers.IO) {
                                        runCatching {
                                            PptxExporter.exportSlidesToPptxFile(snapshot, targetFile) { cur, total ->
                                                if (!done.get()) mainH.post {
                                                    if (!done.get()) onTransferProgress(TransferProgressState(true, cur, total, "Exporting $safeName.pptx"))
                                                }
                                            }
                                            BoardRepository.savePagesLocally(context, snapshot)
                                        }
                                    }
                                } finally {
                                    done.set(true)
                                    onTransferProgress(null)
                                }
                                res.onSuccess {
                                    onMenuStatusMsg("Saved to MsBoard/$safeName.pptx")
                                }.onFailure {
                                    onMenuStatusMsg("Save failed: ${it.message}")
                                }
                            }
                        } else {
                            onLaunchSavePptxSaf("$safeName.pptx")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MsColors.SelectBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (hasFullPerm) "Save to MsBoard" else "Choose Location",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun OpenSavedProjectDialog(
    context: Context,
    scope: CoroutineScope,
    showOpenProjectDialog: Boolean,
    pages: SnapshotStateList<BoardPage>,
    onCurrentPageIdxChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onTransferProgress: (TransferProgressState?) -> Unit,
    onMenuStatusMsg: (String?) -> Unit,
    onBrowseDeviceFiles: () -> Unit
) {
    val savedFiles = remember(showOpenProjectDialog) { listSavedProjects(context) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(92f)
            .background(Color(0x550F172A))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .heightIn(max = 380.dp)
                .liquidGlass3D(cornerRadius = 24.dp, elevation = 24.dp)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Open Project", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = MsColors.InkDark)
                Text(
                    text = "✕",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MsColors.TextMuted,
                    modifier = Modifier.clickable { onDismiss() }.padding(4.dp)
                )
            }
            if (savedFiles.isEmpty()) {
                Text(
                    text = "No saved .pptx or .json files found in MsBoard/ yet.",
                    fontSize = 12.sp,
                    color = MsColors.TextMuted
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(savedFiles) { file ->
                        val isPptx = file.name.lowercase().endsWith(".pptx")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF1F5F9))
                                .border(1.dp, Color(0xFFDBEAFE), RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isPptx) {
                                        scope.launch {
                                            onDismiss()
                                            val done = java.util.concurrent.atomic.AtomicBoolean(false)
                                            val mainH = android.os.Handler(android.os.Looper.getMainLooper())
                                            onTransferProgress(TransferProgressState(false, 0, 1, "Importing ${file.name}"))
                                            val imported = try {
                                                withContext(Dispatchers.IO) {
                                                    runCatching {
                                                        PptxImporter.importPptxFromFile(context, file, 1) { cur, total ->
                                                            if (!done.get()) mainH.post {
                                                                if (!done.get()) onTransferProgress(TransferProgressState(false, cur, total, "Importing ${file.name}"))
                                                            }
                                                        }
                                                    }.getOrDefault(emptyList())
                                                }
                                            } finally {
                                                done.set(true)
                                                onTransferProgress(null)
                                            }
                                            if (imported.isNotEmpty()) {
                                                pages.clear()
                                                pages.addAll(imported)
                                                onCurrentPageIdxChange(0)
                                                BoardRepository.savePagesLocally(context, pages.toList())
                                                onMenuStatusMsg("Opened ${file.name}")
                                            } else {
                                                onMenuStatusMsg("Could not open ${file.name}")
                                            }
                                        }
                                    } else {
                                        runCatching {
                                            val loaded = BoardRepository.deserializePages(file.readText(Charsets.UTF_8))
                                            if (loaded.isNotEmpty()) {
                                                pages.clear()
                                                pages.addAll(loaded)
                                                onCurrentPageIdxChange(0)
                                                onDismiss()
                                                onMenuStatusMsg("Opened ${file.name}")
                                            }
                                        }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isPptx) Color(0xFFEA580C) else MsColors.SelectBlue)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(if (isPptx) "PPTX" else "JSON", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = file.name,
                                color = MsColors.InkDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { onBrowseDeviceFiles() },
                colors = ButtonDefaults.buttonColors(containerColor = MsColors.SelectBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Browse Device Files (.pptx / .json)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CustomizeUiPopup(
    dockBarScale: Float,
    dockBtnScale: Float,
    dockBreadthScale: Float,
    onDockBarScaleChange: (Float) -> Unit,
    onDockBtnScaleChange: (Float) -> Unit,
    onDockBreadthScaleChange: (Float) -> Unit,
    onResetDefaults: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(340.dp)
            .liquidGlass3D(cornerRadius = 22.dp, elevation = 22.dp)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                SettingsIcon(MsColors.SelectBlue, sizeDp = 18.dp)
                Text("Customize UI", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = MsColors.InkDark)
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF1F5F9))
                    .border(1.dp, Color.White, CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) { CloseXIcon(MsColors.InkDark, 10.dp) }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("1. Tools Navigator Size", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MsColors.InkDark)
                Text("${(dockBarScale * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
            }
            Slider(value = dockBarScale, onValueChange = onDockBarScaleChange, valueRange = 0.75f..1.30f)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("2. Button & Icon Size", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MsColors.InkDark)
                Text("${(dockBtnScale * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
            }
            Slider(value = dockBtnScale, onValueChange = onDockBtnScaleChange, valueRange = 0.75f..1.35f)
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("3. Navigator Bar Breadth", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = MsColors.InkDark)
                Text("${(dockBreadthScale * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MsColors.SelectBlue)
            }
            Slider(value = dockBreadthScale, onValueChange = onDockBreadthScaleChange, valueRange = 0.75f..1.40f)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F5F9)).border(1.dp, Color.White, RoundedCornerShape(12.dp)).clickable { onResetDefaults() }, contentAlignment = Alignment.Center) { Text("Reset Default", color = MsColors.InkDark, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Text("Done", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SelectBarPillBtn(
    label: String,
    selected: Boolean = false,
    isDanger: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                when {
                    selected -> Color(0x330EA5E9)
                    isDanger -> Color(0x12EF4444)
                    else -> Color.Transparent
                }
            )
            .then(
                if (selected) Modifier.border(1.dp, Color(0xFF0284C7), RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable {
                SoundEffects.playClick()
                onClick()
            }
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        icon()
        Text(
            text = label,
            color = if (isDanger) Color(0xFFDC2626) else Color(0xFF0F172A),
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
