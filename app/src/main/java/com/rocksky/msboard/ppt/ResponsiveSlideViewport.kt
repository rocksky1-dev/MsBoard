package com.rocksky.msboard.ppt

import kotlin.math.roundToInt

data class ViewportFitRect(
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val scale: Float
) {
    val leftInt: Int get() = leftPx.roundToInt()
    val topInt: Int get() = topPx.roundToInt()
    val widthInt: Int get() = widthPx.roundToInt().coerceAtLeast(1)
    val heightInt: Int get() = heightPx.roundToInt().coerceAtLeast(1)
}

/**
 * Universal Responsive PPT Viewport Engine.
 * Computes aspect-ratio-preserving scale:
 *   scale = min(availableViewportWidth / originalSlideWidth, availableViewportHeight / originalSlideHeight)
 * Centers horizontally and vertically without stretching, cropping, or arbitrary padding.
 */
object ResponsiveSlideViewport {

    fun computeFitRect(
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        slideWidthPx: Float = 1280f,
        slideHeightPx: Float = 720f,
        bottomDockReservePx: Float = 0f
    ): ViewportFitRect {
        val availW = viewportWidthPx.coerceAtLeast(1f)
        val availH = (viewportHeightPx - bottomDockReservePx).coerceAtLeast(1f)
        val srcW = slideWidthPx.coerceAtLeast(1f)
        val srcH = slideHeightPx.coerceAtLeast(1f)

        val isLandscapeViewport = availW >= availH
        val scale = minOf(availW / srcW, availH / srcH)
        val renderedW = if (isLandscapeViewport) availW else srcW * scale
        val renderedH = if (isLandscapeViewport) availH else srcH * scale
        val left = if (isLandscapeViewport) 0f else (availW - renderedW) * 0.5f
        val top = if (isLandscapeViewport) 0f else (availH - renderedH) * 0.5f

        return ViewportFitRect(
            leftPx = left,
            topPx = top,
            widthPx = renderedW,
            heightPx = renderedH,
            scale = scale
        )
    }

    fun slideNormToViewport(
        normX: Float,
        normY: Float,
        fitRect: ViewportFitRect
    ): Pair<Float, Float> {
        val x = fitRect.leftPx + normX.coerceIn(0f, 1f) * fitRect.widthPx
        val y = fitRect.topPx + normY.coerceIn(0f, 1f) * fitRect.heightPx
        return x to y
    }
}
