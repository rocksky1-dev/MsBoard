package com.rocksky.msboard.ppt

import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.rocksky.msboard.utils.BoardFontCatalog

data class FittedPlaceholderItem(
    val placeholder: TemplatePlaceholder,
    val fittedText: String,
    val fontSizeSp: Float,
    val fontSizePt: Int,
    val fontStyleName: String,
    val xPx: Float,
    val yPx: Float,
    val wPx: Float,
    val hPx: Float,
    val overflowRemainder: String? = null
)

data class FittedVisualBox(
    val xPx: Float,
    val yPx: Float,
    val wPx: Float,
    val hPx: Float,
    val squareSizeDp: Float
)

data class SlideValidationReport(
    val passed: Boolean,
    val issues: List<String>
)

/**
 * Deterministic, code-driven Smart PPT Placeholder Engine.
 * Handles exact text measurement, dynamic font scaling within approved limits,
 * line wrapping, aspect-ratio image fitting, collision detection, and auto-repair.
 */
object SmartPlaceholderEngine {

    fun resolveFontStyle(text: String, ph: TemplatePlaceholder, preferredFont: String? = null): String {
        val hasHindi = Regex("[\u0900-\u097F]").containsMatchIn(text)
        if (!hasHindi && !preferredFont.isNullOrBlank()) {
            val pf = preferredFont.trim()
            if (pf.contains("danbury", ignoreCase = true) && text.any { it.isDigit() || it in "²³¹⁰⁴⁵⁶⁷⁸⁹°×÷±√πθ₹" }) return "geometric"
            return pf
        }
        return when {
            hasHindi && ph.isBold -> "hindi_bold"
            hasHindi -> "hindi_sans"
            ph.type == PlaceholderType.FORMULA || ph.type == PlaceholderType.EQUATION -> "math_serif"
            ph.type == PlaceholderType.MODEL_LABEL || ph.type == PlaceholderType.TIMELINE_DATE -> "geometric"
            ph.type == PlaceholderType.TITLE ||
                ph.type == PlaceholderType.MODEL_NAME ||
                ph.type == PlaceholderType.DIAGRAM_NAME -> "baloo"
            ph.type == PlaceholderType.QUICK_FACT -> "hindi_serif"
            else -> "baloo"
        }
    }

    fun fitTextToPlaceholder(
        rawText: String,
        ph: TemplatePlaceholder,
        boardW: Float,
        boardH: Float,
        density: Float,
        preferredFont: String? = null
    ): FittedPlaceholderItem {
        val safeW = boardW.coerceAtLeast(320f)
        val safeH = boardH.coerceAtLeast(240f)
        val safeDensity = density.coerceIn(1f, 4f)

        val rawBoxW = (ph.wNorm * safeW).coerceAtLeast(48f)
        val rawBoxH = (ph.hNorm * safeH).coerceAtLeast(22f)
        val padX = (ph.paddingXNorm * safeW).coerceAtMost(rawBoxW * 0.06f)
        val padY = (ph.paddingYNorm * safeH).coerceAtMost(rawBoxH * 0.06f)
        val boxX = (ph.xNorm * safeW + padX).coerceIn(0f, safeW - 24f)
        val boxY = (ph.yNorm * safeH + padY).coerceIn(0f, safeH - 20f)
        val boxW = (rawBoxW - padX * 2f).coerceIn(40f, safeW - boxX)
        val boxH = (rawBoxH - padY * 2f).coerceIn(20f, safeH - boxY)

        val cleaned = rawText
            .replace(Regex("\\{\\{[^}]+\\}\\}"), "")
            .replace("[TBD]", "")
            .replace(Regex("\\s+"), " ")
            .trim()

        val fontStyle = resolveFontStyle(cleaned, ph, preferredFont)
        val scaleFactor = (safeH / 720f).coerceIn(0.82f, 1.35f)
        val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            typeface = BoardFontCatalog.resolveTypeface(fontStyle, ph.isBold)
        }

        val maxPt = ph.fontSizePt.coerceAtLeast(ph.minFontSizePt)
        val minPt = ph.minFontSizePt.coerceIn(8, maxPt)
        val maxSingleLineSp = (boxH / (safeDensity * 1.22f)).coerceIn(8.5f, 26f)

        var chosenPt = maxPt
        var chosenSp = (chosenPt * scaleFactor).coerceIn(8.5f, minOf(26f, maxSingleLineSp))
        var layout = measureLayout(cleaned, paint, chosenSp * safeDensity, boxW.toInt())

        // Step down font size cleanly until both height and lineCount fit inside the box
        while (chosenPt > minPt && (layout.height > boxH || layout.lineCount > ph.maxLines)) {
            chosenPt -= 1
            chosenSp = (chosenPt * scaleFactor).coerceIn(8.5f, minOf(26f, maxSingleLineSp))
            layout = measureLayout(cleaned, paint, chosenSp * safeDensity, boxW.toInt())
        }
        // Final vertical safety step if dense phone screen still exceeds boxH
        while (chosenSp > 8.5f && layout.height > boxH) {
            chosenSp = (chosenSp - 0.8f).coerceAtLeast(8.5f)
            layout = measureLayout(cleaned, paint, chosenSp * safeDensity, boxW.toInt())
        }

        // If still overflowing at minimum readable font size, split cleanly at word/sentence boundary
        var fittedText = cleaned
        var remainder: String? = null
        if (cleaned.isNotEmpty() && (layout.height > boxH || layout.lineCount > ph.maxLines)) {
            val maxAllowedLines = ph.maxLines.coerceAtLeast(1)
            var lastFitLine = 0
            for (lineIdx in 0 until minOf(layout.lineCount, maxAllowedLines)) {
                if (layout.getLineBottom(lineIdx) <= boxH + 2f) {
                    lastFitLine = lineIdx
                } else {
                    break
                }
            }
            val endOffset = layout.getLineEnd(lastFitLine).coerceIn(0, cleaned.length)
            if (endOffset in 1 until cleaned.length) {
                val head = cleaned.substring(0, endOffset).trim()
                val tail = cleaned.substring(endOffset).trim()
                fittedText = head
                if (tail.length >= 12) {
                    remainder = tail
                }
            }
        }

        return FittedPlaceholderItem(
            placeholder = ph,
            fittedText = fittedText,
            fontSizeSp = chosenSp,
            fontSizePt = chosenPt,
            fontStyleName = fontStyle,
            xPx = boxX,
            yPx = boxY,
            wPx = boxW,
            hPx = boxH,
            overflowRemainder = remainder
        )
    }

    fun fitVisualBox(
        ph: TemplatePlaceholder,
        boardW: Float,
        boardH: Float,
        density: Float
    ): FittedVisualBox {
        val safeW = boardW.coerceAtLeast(320f)
        val safeH = boardH.coerceAtLeast(240f)
        val safeD = density.coerceIn(1f, 4f)
        val rawW = (ph.wNorm * safeW * 0.92f).coerceAtLeast(60f)
        val rawH = (ph.hNorm * safeH * 0.92f).coerceAtLeast(60f)
        val sidePx = minOf(rawW, rawH)
        val squareDp = (sidePx / safeD).coerceIn(96f, 340f)
        val finalSidePx = squareDp * safeD
        val xPx = (ph.xNorm * safeW + (ph.wNorm * safeW - finalSidePx) * 0.5f).coerceIn(0f, safeW - finalSidePx)
        val yPx = (ph.yNorm * safeH + (ph.hNorm * safeH - finalSidePx) * 0.5f).coerceIn(0f, safeH - finalSidePx)
        return FittedVisualBox(xPx, yPx, rawW, rawH, squareDp)
    }

    fun validateAndRepairSlide(
        items: List<FittedPlaceholderItem>,
        boardW: Float,
        boardH: Float,
        density: Float
    ): Pair<List<FittedPlaceholderItem>, SlideValidationReport> {
        val issues = mutableListOf<String>()
        val safeW = boardW.coerceAtLeast(320f)
        val safeH = boardH.coerceAtLeast(240f)
        val safeD = density.coerceIn(1f, 4f)
        val repaired = mutableListOf<FittedPlaceholderItem>()

        for (item in items) {
            var cur = item
            // 1. Bounds check
            if (cur.xPx < 0f || cur.yPx < 0f || cur.xPx + cur.wPx > safeW + 1f || cur.yPx + cur.hPx > safeH + 1f) {
                issues.add("Bounds clamped for ${cur.placeholder.id}")
                val cx = cur.xPx.coerceIn(0f, safeW - 24f)
                val cy = cur.yPx.coerceIn(0f, safeH - 20f)
                val cw = cur.wPx.coerceAtMost(safeW - cx)
                val ch = cur.hPx.coerceAtMost(safeH - cy)
                cur = cur.copy(xPx = cx, yPx = cy, wPx = cw, hPx = ch)
            }

            // 2. Readability check
            if (cur.fontSizePt < cur.placeholder.minFontSizePt) {
                issues.add("Font raised to min readable for ${cur.placeholder.id}")
                val scale = (safeH / 720f).coerceIn(0.82f, 1.35f)
                cur = cur.copy(
                    fontSizePt = cur.placeholder.minFontSizePt,
                    fontSizeSp = (cur.placeholder.minFontSizePt * scale).coerceAtLeast(10f)
                )
            }

            // 3. Overflow re-check
            val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                typeface = BoardFontCatalog.resolveTypeface(cur.fontStyleName, cur.placeholder.isBold)
            }
            val layout = measureLayout(cur.fittedText, paint, cur.fontSizeSp * safeD, cur.wPx.toInt().coerceAtLeast(40))
            if (layout.height > cur.hPx + 4f && layout.lineCount > 1) {
                issues.add("Trimmed overflow lines for ${cur.placeholder.id}")
                var lastOk = 0
                for (l in 0 until layout.lineCount) {
                    if (layout.getLineBottom(l) <= cur.hPx) lastOk = l else break
                }
                val endOff = layout.getLineEnd(lastOk).coerceIn(1, cur.fittedText.length)
                cur = cur.copy(fittedText = cur.fittedText.substring(0, endOff).trim())
            }

            // 4. Collision detection against already placed boxes
            val curRect = RectF(cur.xPx, cur.yPx, cur.xPx + cur.wPx, cur.yPx + cur.hPx)
            for (prev in repaired) {
                val prevRect = RectF(prev.xPx, prev.yPx, prev.xPx + prev.wPx, prev.yPx + prev.hPx)
                if (RectF.intersects(curRect, prevRect)) {
                    issues.add("Collision resolved between ${prev.placeholder.id} and ${cur.placeholder.id}")
                    val safeTop = (prevRect.bottom + 4f).coerceAtMost(safeH - 20f)
                    if (safeTop > cur.yPx && safeTop < cur.yPx + cur.hPx - 16f) {
                        val shrunkH = (cur.yPx + cur.hPx - safeTop).coerceAtLeast(16f)
                        cur = cur.copy(yPx = safeTop, hPx = shrunkH)
                        val reLayout = measureLayout(cur.fittedText, paint, cur.fontSizeSp * safeD, cur.wPx.toInt().coerceAtLeast(40))
                        if (reLayout.height > shrunkH + 2f && reLayout.lineCount > 1) {
                            var lastFit = 0
                            for (l in 0 until reLayout.lineCount) {
                                if (reLayout.getLineBottom(l) <= shrunkH) lastFit = l else break
                            }
                            val endOff = reLayout.getLineEnd(lastFit).coerceIn(1, cur.fittedText.length)
                            cur = cur.copy(fittedText = cur.fittedText.substring(0, endOff).trim())
                        }
                    }
                }
            }

            if (cur.fittedText.isNotBlank()) {
                repaired.add(cur)
            }
        }

        return repaired to SlideValidationReport(passed = issues.isEmpty(), issues = issues)
    }

    private fun measureLayout(text: String, paint: TextPaint, textSizePx: Float, widthPx: Int): StaticLayout {
        paint.textSize = textSizePx.coerceAtLeast(10f)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx.coerceAtLeast(24))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .build()
    }
}
