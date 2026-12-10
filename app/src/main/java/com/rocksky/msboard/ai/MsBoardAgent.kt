package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.Model3DKind
import com.rocksky.msboard.model.PenStyle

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
    fun drawText(text: String, position: Offset, color: Color, fontSizeSp: Float, bold: Boolean, bgColor: Color? = null)
    fun drawStroke(stroke: BoardStroke)
    fun editTextItem(id: Long, newText: String): Boolean
    fun changePenColor(color: Color)
    fun setRainbowPen(enabled: Boolean) {}
    fun changeBrushSize(size: Float)
    fun setPenStyle(style: PenStyle)
    fun setPenOpacity(opacity: Float)
    fun changeBackground(bg: BoardBackground)
    fun changeBackgroundColor(bg: BoardBackground, customColorArgb: Int?) { changeBackground(bg) }
    fun insertPeriodicElements(query: String, startX: Float = 260f, startY: Float = 160f): List<String> = emptyList()
    fun createPage(title: String): Int
    fun switchPage(pageNumber1Based: Int): Boolean
    fun renamePage(title: String)
    fun deleteCurrentPage(): Boolean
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
    fun captureBoardImageBase64(): String? = null
    fun exportPresentation(): String
}
