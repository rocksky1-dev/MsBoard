package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Rect
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

object BoardLayoutAgent {

    data class BoxItem(
        val id: Long,
        val type: String,
        val label: String,
        val rect: Rect,
        val fontSizeSp: Float = 18f
    )

    data class AuditReport(
        val hasIssues: Boolean,
        val overlapCount: Int,
        val clippedCount: Int,
        val undersizedCount: Int,
        val summary: String,
        val json: JSONObject
    )

    fun estimateTextRect(
        x: Float,
        y: Float,
        text: String,
        fontSizeSp: Float,
        density: Float,
        hasBg: Boolean = false
    ): Rect {
        val d = density.coerceIn(1f, 4f)
        val maxBoxW = (if (hasBg) 360f else 680f) * d
        val charW = fontSizeSp * d * 0.56f
        val lineH = fontSizeSp * d * 1.44f
        val pad = if (hasBg) 24f * d else 6f * d

        val hardLines = text.split("\n")
        var maxLineChars = 1
        var totalLines = 0
        val charsPerLine = ((maxBoxW - pad) / charW).toInt().coerceAtLeast(12)
        for (line in hardLines) {
            val len = line.length.coerceAtLeast(1)
            maxLineChars = max(maxLineChars, min(len, charsPerLine))
            totalLines += max(1, ceil(len.toDouble() / charsPerLine).toInt())
        }
        val estW = (maxLineChars * charW + pad).coerceIn(80f * d, maxBoxW)
        val estH = totalLines * lineH + pad
        return Rect(x, y, x + estW, y + estH)
    }

    fun parseBoardItems(boardJson: String, metrics: BoardMetrics): List<BoxItem> {
        val items = mutableListOf<BoxItem>()
        if (boardJson.isBlank()) return items
        runCatching {
            val root = JSONObject(boardJson)
            val texts = root.optJSONArray("text_items")
            if (texts != null) {
                for (i in 0 until texts.length()) {
                    val o = texts.getJSONObject(i)
                    val id = o.optLong("id", -1L)
                    val tx = o.optDouble("x", 0.0).toFloat()
                    val ty = o.optDouble("y", 0.0).toFloat()
                    val txt = o.optString("text", "")
                    val fs = o.optDouble("fontSize", 18.0).toFloat()
                    val hasBg = o.optBoolean("hasBg", false)
                    val rect = estimateTextRect(tx, ty, txt, fs, metrics.density, hasBg)
                    items.add(BoxItem(id, "text", txt.take(28), rect, fs))
                }
            }
            val strokes = root.optJSONArray("strokes")
            if (strokes != null) {
                for (i in 0 until strokes.length()) {
                    val o = strokes.getJSONObject(i)
                    val id = o.optLong("id", -1L)
                    val sx = o.optDouble("minX", 0.0).toFloat()
                    val sy = o.optDouble("minY", 0.0).toFloat()
                    val ex = o.optDouble("maxX", (sx + 40f).toDouble()).toFloat()
                    val ey = o.optDouble("maxY", (sy + 40f).toDouble()).toFloat()
                    items.add(BoxItem(id, "stroke", "stroke#$id", Rect(sx, sy, max(ex, sx + 8f), max(ey, sy + 8f))))
                }
            }
            val imgs = root.optJSONArray("images")
            if (imgs != null) {
                for (i in 0 until imgs.length()) {
                    val o = imgs.getJSONObject(i)
                    val id = o.optLong("id", -1L)
                    val ix = o.optDouble("x", 0.0).toFloat()
                    val iy = o.optDouble("y", 0.0).toFloat()
                    val szPx = o.optDouble("sizeDp", 180.0).toFloat() * metrics.density
                    items.add(BoxItem(id, "image", "image#$id", Rect(ix, iy, ix + szPx, iy + szPx * 0.78f)))
                }
            }
            val models = root.optJSONArray("models_3d")
            if (models != null) {
                for (i in 0 until models.length()) {
                    val o = models.getJSONObject(i)
                    val id = o.optLong("id", -1L)
                    val mx = o.optDouble("x", 0.0).toFloat()
                    val my = o.optDouble("y", 0.0).toFloat()
                    val mw = o.optDouble("w", 320.0).toFloat() * metrics.density
                    val mh = o.optDouble("h", 240.0).toFloat() * metrics.density
                    items.add(BoxItem(id, "3d", o.optString("title", "3D"), Rect(mx, my, mx + mw, my + mh)))
                }
            }
        }
        return items
    }

    private fun rectsOverlap(a: Rect, b: Rect, pad: Float = 4f): Boolean {
        return (a.left + pad) < b.right && (a.right - pad) > b.left &&
            (a.top + pad) < b.bottom && (a.bottom - pad) > b.top
    }

    fun audit(boardJson: String, metrics: BoardMetrics): AuditReport {
        val items = parseBoardItems(boardJson, metrics)
        val overlaps = JSONArray()
        val clipped = JSONArray()
        val undersized = JSONArray()

        val textItems = items.filter { it.type == "text" }
        // Check text vs text & text vs image/3d/large-stroke overlaps
        for (i in textItems.indices) {
            val a = textItems[i]
            for (j in (i + 1) until textItems.size) {
                val b = textItems[j]
                if (rectsOverlap(a.rect, b.rect, pad = 2f)) {
                    overlaps.put(
                        JSONObject()
                            .put("a", "text(${a.id}: '${a.label}')")
                            .put("b", "text(${b.id}: '${b.label}')")
                            .put("fix", "move_item text id=${b.id} down by ${(a.rect.bottom - b.rect.top + 14f).toInt()}px or to right column")
                    )
                }
            }
            for (other in items) {
                if (other.type == "text") continue
                // Skip tiny strokes (like a single tick mark) when checking text-vs-diagram
                if (other.type == "stroke" && other.rect.width < 28f && other.rect.height < 28f) continue
                if (rectsOverlap(a.rect, other.rect, pad = 4f)) {
                    overlaps.put(
                        JSONObject()
                            .put("a", "text(${a.id}: '${a.label}')")
                            .put("b", "${other.type}(${other.id})")
                            .put("fix", "move_item ${other.type} id=${other.id} or text id=${a.id} so text and diagram do not collide")
                    )
                }
            }
            if (a.rect.bottom > metrics.safeBottom || a.rect.right > metrics.safeRight) {
                clipped.put(
                    JSONObject()
                        .put("item", "text(${a.id}: '${a.label}')")
                        .put("bottom", a.rect.bottom.toInt())
                        .put("safeBottom", metrics.safeBottom.toInt())
                )
            }
            if (a.fontSizeSp < 13f) {
                undersized.put("text(${a.id}) fontSize=${a.fontSizeSp}sp is small")
            }
        }

        // Check overall stroke bounding box (diagram size)
        val strokes = items.filter { it.type == "stroke" }
        if (strokes.isNotEmpty()) {
            val minX = strokes.minOf { it.rect.left }
            val minY = strokes.minOf { it.rect.top }
            val maxX = strokes.maxOf { it.rect.right }
            val maxY = strokes.maxOf { it.rect.bottom }
            val diagH = maxY - minY
            val diagW = maxX - minX
            if (diagH < metrics.safeHeight * 0.16f && diagW < metrics.safeWidth * 0.14f) {
                undersized.put("diagram bounding box (${diagW.toInt()}x${diagH.toInt()}px) is small for canvas ${metrics.widthPx.toInt()}x${metrics.heightPx.toInt()}px")
            }
        }

        val hasIssues = overlaps.length() > 0 || clipped.length() > 0 || undersized.length() > 0
        val summary = buildString {
            append("Board Audit (${items.size} items, canvas ${metrics.widthPx.toInt()}x${metrics.heightPx.toInt()}px): ")
            if (!hasIssues) {
                append("CLEAN — no overlaps, no dock clipping, readable sizes.")
            } else {
                if (overlaps.length() > 0) append("${overlaps.length()} overlap(s); ")
                if (clipped.length() > 0) append("${clipped.length()} clipped/dock-overlap(s); ")
                if (undersized.length() > 0) append("${undersized.length()} undersized item(s).")
            }
        }

        val json = JSONObject()
            .put("status", if (hasIssues) "needs_refinement" else "clean")
            .put("total_items", items.size)
            .put("overlaps", overlaps)
            .put("clipped", clipped)
            .put("undersized", undersized)
            .put("summary", summary)

        return AuditReport(hasIssues, overlaps.length(), clipped.length(), undersized.length(), summary, json)
    }

    /**
     * Deterministic safety-net pass: if any text items still overlap each other or clip below safeBottom,
     * neatly reflows colliding text items without overlapping diagrams.
     */
    fun autoFixIfNeeded(actions: AgentActions): Int {
        val metrics = actions.getBoardMetrics()
        val boardJson = actions.getBoardContextJson()
        val items = parseBoardItems(boardJson, metrics)
        val texts = items.filter { it.type == "text" }.sortedBy { it.rect.top }
        if (texts.isEmpty()) return 0

        var fixes = 0
        val placed = mutableListOf<Rect>()
        // Keep non-text obstacles as reference
        val nonTextObstacles = items.filter { it.type != "text" && (it.rect.width >= 32f || it.rect.height >= 32f) }.map { it.rect }

        for (t in texts) {
            var cur = t.rect
            var dx = 0f
            var dy = 0f

            // 1. Push below any earlier placed text item if overlapping
            var guard = 0
            while (guard++ < 14) {
                val hitText = placed.firstOrNull { rectsOverlap(cur, it, pad = 2f) }
                val hitDiag = nonTextObstacles.firstOrNull { rectsOverlap(cur, it, pad = 4f) }
                val hit = hitText ?: hitDiag ?: break
                val shiftY = (hit.bottom + 10f * metrics.density) - cur.top
                if (cur.top + shiftY + cur.height <= metrics.safeBottom) {
                    dy += shiftY
                    cur = cur.translate(0f, shiftY)
                } else {
                    // Move to right or left free column if vertical space exhausted
                    val targetX = if (cur.left < metrics.widthPx * 0.45f) metrics.widthPx * 0.52f else metrics.safeLeft
                    val shiftX = targetX - cur.left
                    val resetY = metrics.safeTop - cur.top
                    dx += shiftX
                    dy += resetY
                    cur = cur.translate(shiftX, resetY)
                }
            }

            // 2. Clamp inside safe area
            if (cur.bottom > metrics.safeBottom) {
                val shiftY = (metrics.safeBottom - cur.height - cur.top).coerceAtLeast(metrics.safeTop - cur.top)
                dy += shiftY
                cur = cur.translate(0f, shiftY)
            }
            if (cur.right > metrics.safeRight) {
                val shiftX = (metrics.safeRight - cur.width - cur.left).coerceAtLeast(metrics.safeLeft - cur.left)
                dx += shiftX
                cur = cur.translate(shiftX, 0f)
            }

            if (kotlin.math.abs(dx) > 4f || kotlin.math.abs(dy) > 4f) {
                if (actions.moveItem("text", t.id, dx, dy)) {
                    fixes++
                }
            }
            placed.add(cur)
        }
        return fixes
    }
}
