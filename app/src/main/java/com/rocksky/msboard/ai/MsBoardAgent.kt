package com.rocksky.msboard.ai

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.Model3DKind
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.QuizSlidePayload
import com.rocksky.msboard.model.TemplateSlidePayload

data class BoardMetrics(
    val widthPx: Float = 1280f,
    val heightPx: Float = 720f,
    val density: Float = 1.5f
) {
    val safeLeft: Float get() = (36f * density).coerceIn(36f, widthPx * 0.08f)
    val safeTop: Float get() = (24f * density).coerceIn(28f, heightPx * 0.08f)
    val safeRight: Float get() = (widthPx - 36f * density).coerceAtLeast(safeLeft + 300f)
    val safeBottom: Float get() = (heightPx - 96f * density).coerceAtLeast(safeTop + 220f)
    val safeWidth: Float get() = (safeRight - safeLeft).coerceAtLeast(300f)
    val safeHeight: Float get() = (safeBottom - safeTop).coerceAtLeast(220f)
    val diagramScale: Float get() = (safeHeight / 580f).coerceIn(0.85f, 2.3f)
}

data class AgentMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val toolExecuted: String? = null,
    val thinkingLog: String? = null,
    val pendingConfirmationPrompt: String? = null,
    val pendingAction: (() -> String)? = null
)

interface AgentActions {
    fun drawText(text: String, position: Offset, color: Color, fontSizeSp: Float, bold: Boolean, bgColor: Color? = null, fontStyleName: String = "sans")
    fun addTextDirect(text: String, position: Offset, color: Color, fontSizeSp: Float, bold: Boolean, bgColor: Color? = null, fontStyleName: String = "sans", maxWidthPx: Float = 0f, maxHeightPx: Float = 0f, textAlign: String = "left", slideNormX: Float? = null, slideNormY: Float? = null, slideNormW: Float? = null, slideNormH: Float? = null, slideBaseScale: Float = 1f, placeholderId: String? = null) { drawText(text, position, color, fontSizeSp, bold, bgColor, fontStyleName) }
    fun drawStroke(stroke: BoardStroke)
    fun editTextItem(id: Long, newText: String): Boolean
    fun changePenColor(color: Color)
    fun setRainbowPen(enabled: Boolean) {}
    fun changeBrushSize(size: Float)
    fun setPenStyle(style: PenStyle)
    fun setPenOpacity(opacity: Float)
    fun changeBackground(bg: BoardBackground)
    fun changeBackgroundColor(bg: BoardBackground, customColorArgb: Int?) { changeBackground(bg) }
    fun applyQuizTemplateBackground(quizPayload: QuizSlidePayload? = null) {}
    fun applyPptTemplateBackground(templateId: String, payload: TemplateSlidePayload? = null) {}
    fun lockCurrentPage(locked: Boolean = true) {}
    fun isCurrentPageLocked(): Boolean = false
    fun insertSketchfabModelAt(uid: String, title: String, embedUrl: String, xPx: Float, yPx: Float, widthDp: Float, heightDp: Float, locked: Boolean = true, slideNormX: Float? = null, slideNormY: Float? = null, slideNormW: Float? = null, slideNormH: Float? = null) { insertSketchfabModel(uid, title, embedUrl) }
    fun insertPeriodicElements(query: String, startX: Float = 260f, startY: Float = 160f): List<String> = emptyList()
    fun createPage(title: String): Int
    fun switchPage(pageNumber1Based: Int): Boolean
    fun renamePage(title: String)
    fun listPagesJson(): String = "[]"
    fun deleteCurrentPage(): Boolean
    fun deletePageNumber(pageNumber1Based: Int? = null): Boolean = deleteCurrentPage()
    fun searchScienceImages(query: String, subject: String? = null): String = "[]"
    fun insertScienceImage(query: String, x: Float = 660f, y: Float = 110f, sizeDp: Float = 380f): String? = null
    fun insertBlueprintImage(name: String, x: Float = 640f, y: Float = 110f, sizeDp: Float = 360f, showLabels: Boolean = true): String? = null
    fun insertBitmapImage(bitmap: android.graphics.Bitmap, x: Float = 660f, y: Float = 110f, sizeDp: Float = 280f, locked: Boolean = true, slideNormX: Float? = null, slideNormY: Float? = null, slideNormW: Float? = null, slideNormH: Float? = null) {}
    fun clearCurrentPage()
    fun insert3DModel(kind: Model3DKind)
    fun insertSketchfabModel(uid: String, title: String, embedUrl: String)
    fun insertMap(query: String, x: Float = 220f, y: Float = 85f): String? = null
    fun undoAction(): Boolean = false
    fun redoAction(): Boolean = false
    fun setActiveDockTool(toolName: String, penModeName: String? = null) {}
    fun moveItem(itemType: String, id: Long, dx: Float, dy: Float): Boolean
    fun resizeItem(itemType: String, id: Long, scale: Float): Boolean
    fun recolorItem(itemType: String, id: Long, color: Color): Boolean
    fun duplicateItem(itemType: String, id: Long): Boolean
    fun lockItem(itemType: String, id: Long, locked: Boolean): Boolean
    fun deleteItem(itemType: String, id: Long): Boolean
    fun setZoomPan(zoom: Float, pan: Offset)
    fun toggleSplitMode(enabled: Boolean)
    fun openUtilityTool(toolName: String, arg: String = "")
    fun controlStopwatch(action: String, autoStopAfterSec: Int? = null) {}
    fun getBoardContextJson(): String
    fun getStrokePointsJson(strokeId: Long): String = "[]"
    fun getBoardMetrics(): BoardMetrics = BoardMetrics()
    suspend fun flushBoardAnimations() {}
    fun captureBoardImageBase64(): String? = null
    fun exportPresentation(): String
    suspend fun sendPptToClass(classNameOrId: String?, pptTitle: String): String = "{\"status\":\"unsupported\"}"
}
