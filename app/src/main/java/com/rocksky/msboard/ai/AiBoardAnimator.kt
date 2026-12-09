package com.rocksky.msboard.ai

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.BoardTextItem
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.sin

sealed class AiDrawStep {
    data class StrokeStep(val stroke: BoardStroke) : AiDrawStep()
    data class TextStep(val item: BoardTextItem) : AiDrawStep()
}

class AiBoardAnimator {
    private val queue = Channel<AiDrawStep>(Channel.UNLIMITED)

    var isAnimating by mutableStateOf(false)
        private set

    var pencilPosition by mutableStateOf<Offset?>(null)
        private set

    var activeStroke by mutableStateOf<BoardStroke?>(null)
        private set

    var activeText by mutableStateOf<BoardTextItem?>(null)
        private set

    fun enqueueStroke(stroke: BoardStroke) {
        if (stroke.points.isEmpty()) return
        queue.trySend(AiDrawStep.StrokeStep(stroke))
    }

    fun enqueueText(item: BoardTextItem) {
        if (item.text.isEmpty()) return
        queue.trySend(AiDrawStep.TextStep(item))
    }

    suspend fun runLoop(
        onCommitStroke: (BoardStroke) -> Unit,
        onCommitText: (BoardTextItem) -> Unit
    ) {
        for (step in queue) {
            isAnimating = true
            when (step) {
                is AiDrawStep.StrokeStep -> animateStroke(step.stroke, onCommitStroke)
                is AiDrawStep.TextStep -> animateText(step.item, onCommitText)
            }
            if (queue.isEmpty) {
                delay(180L)
                if (queue.isEmpty) {
                    pencilPosition = null
                    activeStroke = null
                    activeText = null
                    isAnimating = false
                }
            }
        }
    }

    private suspend fun animateStroke(
        stroke: BoardStroke,
        onCommitStroke: (BoardStroke) -> Unit
    ) {
        val pts = stroke.points
        if (pts.size <= 1) {
            pencilPosition = pts.firstOrNull()
            onCommitStroke(stroke)
            return
        }
        // Target ~320-650ms per stroke depending on complexity
        val totalFrames = when {
            pts.size <= 5 -> pts.size
            pts.size <= 24 -> pts.size
            else -> 28
        }
        val stepSize = max(1, (pts.size + totalFrames - 1) / totalFrames)
        var idx = 1
        while (idx < pts.size) {
            val end = idx.coerceAtMost(pts.size)
            val subPts = pts.subList(0, end)
            val subWidths = if (stroke.pointWidths.size >= end) stroke.pointWidths.subList(0, end) else emptyList()
            activeStroke = stroke.copy(points = subPts, pointWidths = subWidths)
            pencilPosition = subPts.last()
            delay(14L)
            idx += stepSize
        }
        activeStroke = null
        pencilPosition = pts.last()
        onCommitStroke(stroke)
    }

    private suspend fun animateText(
        item: BoardTextItem,
        onCommitText: (BoardTextItem) -> Unit
    ) {
        val full = item.text
        val approxCharWidth = (item.fontSizeSp * 0.56f).coerceIn(7f, 22f)
        val totalChars = full.length
        val charStep = when {
            totalChars <= 20 -> 1
            totalChars <= 60 -> 2
            else -> 3
        }
        var count = 1
        while (count < totalChars) {
            val sub = full.substring(0, count)
            val lastLine = sub.substringAfterLast('\n')
            val lineIdx = sub.count { it == '\n' }
            val px = item.position.x + lastLine.length * approxCharWidth + (if (item.bgColor != null) 12f else 0f)
            val py = item.position.y + lineIdx * (item.fontSizeSp * 1.35f) + item.fontSizeSp * 0.9f +
                sin(count * 0.9f) * 3.2f
            pencilPosition = Offset(px, py)
            activeText = item.copy(text = sub)
            delay(15L)
            count += charStep
        }
        activeText = null
        val lastLine = full.substringAfterLast('\n')
        val lineIdx = full.count { it == '\n' }
        pencilPosition = Offset(
            item.position.x + lastLine.length * approxCharWidth,
            item.position.y + lineIdx * (item.fontSizeSp * 1.35f) + item.fontSizeSp * 0.9f
        )
        onCommitText(item)
    }
}
