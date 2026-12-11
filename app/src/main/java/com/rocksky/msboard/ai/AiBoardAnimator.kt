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
    @Volatile
    private var fastFlushRequested = false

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

    suspend fun flushAndWait(maxWaitMs: Long = 1600L) {
        fastFlushRequested = true
        val deadline = System.currentTimeMillis() + maxWaitMs
        while ((isAnimating || !queue.isEmpty) && System.currentTimeMillis() < deadline) {
            delay(25L)
        }
        fastFlushRequested = false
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
                if (!fastFlushRequested) delay(140L)
                if (queue.isEmpty) {
                    pencilPosition = null
                    activeStroke = null
                    activeText = null
                    isAnimating = false
                    fastFlushRequested = false
                }
            }
        }
    }

    private suspend fun animateStroke(
        stroke: BoardStroke,
        onCommitStroke: (BoardStroke) -> Unit
    ) {
        val pts = stroke.points
        if (fastFlushRequested || pts.size <= 1) {
            activeStroke = null
            pencilPosition = pts.lastOrNull()
            onCommitStroke(stroke)
            return
        }
        val totalFrames = when {
            pts.size <= 5 -> pts.size
            pts.size <= 24 -> pts.size
            else -> 24
        }
        val stepSize = max(1, (pts.size + totalFrames - 1) / totalFrames)
        var idx = 1
        while (idx < pts.size && !fastFlushRequested) {
            val end = idx.coerceAtMost(pts.size)
            val subPts = pts.subList(0, end)
            val subWidths = if (stroke.pointWidths.size >= end) stroke.pointWidths.subList(0, end) else emptyList()
            activeStroke = stroke.copy(points = subPts, pointWidths = subWidths)
            pencilPosition = subPts.last()
            delay(12L)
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
        if (fastFlushRequested) {
            activeText = null
            onCommitText(item)
            return
        }
        val approxCharWidth = (item.fontSizeSp * 0.56f).coerceIn(7f, 22f)
        val totalChars = full.length
        val charStep = when {
            totalChars <= 20 -> 1
            totalChars <= 60 -> 2
            else -> 4
        }
        var count = 1
        while (count < totalChars && !fastFlushRequested) {
            val sub = full.substring(0, count)
            val lastLine = sub.substringAfterLast('\n')
            val lineIdx = sub.count { it == '\n' }
            val px = item.position.x + lastLine.length * approxCharWidth + (if (item.bgColor != null) 12f else 0f)
            val py = item.position.y + lineIdx * (item.fontSizeSp * 1.35f) + item.fontSizeSp * 0.9f +
                sin(count * 0.9f) * 3.2f
            pencilPosition = Offset(px, py)
            activeText = item.copy(text = sub)
            delay(12L)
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
