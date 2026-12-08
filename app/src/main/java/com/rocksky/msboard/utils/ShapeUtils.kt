package com.rocksky.msboard.utils

import androidx.compose.ui.geometry.Offset
import com.rocksky.msboard.model.ShapeKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object ShapeUtils {

    fun buildShapePoints(kind: ShapeKind, start: Offset, end: Offset): List<Offset> {
        val minX = min(start.x, end.x)
        val maxX = max(start.x, end.x)
        val minY = min(start.y, end.y)
        val maxY = max(start.y, end.y)
        val w = maxX - minX
        val h = maxY - minY
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f

        return when (kind) {
            ShapeKind.LINE -> listOf(start, end)
            ShapeKind.ARROW -> {
                val angle = atan2(end.y - start.y, end.x - start.x)
                val dist = hypot(end.x - start.x, end.y - start.y)
                val headLen = min(42f, max(16f, dist * 0.22f))
                val left = Offset(end.x - headLen * cos(angle - 0.5f), end.y - headLen * sin(angle - 0.5f))
                val right = Offset(end.x - headLen * cos(angle + 0.5f), end.y - headLen * sin(angle + 0.5f))
                listOf(start, end, left, end, right)
            }
            ShapeKind.RECTANGLE -> listOf(
                Offset(minX, minY), Offset(maxX, minY),
                Offset(maxX, maxY), Offset(minX, maxY), Offset(minX, minY)
            )
            ShapeKind.ROUNDED_RECT -> {
                val r = min(w, h) * 0.18f
                listOf(
                    Offset(minX + r, minY), Offset(maxX - r, minY),
                    Offset(maxX, minY + r), Offset(maxX, maxY - r),
                    Offset(maxX - r, maxY), Offset(minX + r, maxY),
                    Offset(minX, maxY - r), Offset(minX, minY + r),
                    Offset(minX + r, minY)
                )
            }
            ShapeKind.CIRCLE -> {
                val rad = max(w, h) / 2f
                (0..64).map { i ->
                    val a = (2.0 * PI * i / 64.0).toFloat()
                    Offset(cx + rad * cos(a), cy + rad * sin(a))
                }
            }
            ShapeKind.ELLIPSE -> {
                val rx = w / 2f
                val ry = h / 2f
                (0..64).map { i ->
                    val a = (2.0 * PI * i / 64.0).toFloat()
                    Offset(cx + rx * cos(a), cy + ry * sin(a))
                }
            }
            ShapeKind.TRIANGLE -> listOf(
                Offset(cx, minY), Offset(maxX, maxY), Offset(minX, maxY), Offset(cx, minY)
            )
            ShapeKind.STAR -> {
                val outerR = min(w, h) / 2f
                val innerR = outerR * 0.42f
                (0..10).map { i ->
                    val r = if (i % 2 == 0) outerR else innerR
                    val a = (-PI / 2.0 + i * PI / 5.0).toFloat()
                    Offset(cx + r * cos(a), cy + r * sin(a))
                }
            }
            ShapeKind.SPEECH_BUBBLE -> listOf(
                Offset(minX, minY), Offset(maxX, minY),
                Offset(maxX, maxY - h * 0.22f),
                Offset(minX + w * 0.42f, maxY - h * 0.22f),
                Offset(minX + w * 0.22f, maxY),
                Offset(minX + w * 0.24f, maxY - h * 0.22f),
                Offset(minX, maxY - h * 0.22f),
                Offset(minX, minY)
            )
            ShapeKind.AUTO -> listOf(start, end)
        }
    }

    fun recognizeFreehand(raw: List<Offset>): List<Offset> {
        if (raw.size < 6) return raw
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var pathLen = 0f

        for (i in raw.indices) {
            val p = raw[i]
            minX = min(minX, p.x)
            maxX = max(maxX, p.x)
            minY = min(minY, p.y)
            maxY = max(maxY, p.y)
            if (i > 0) pathLen += hypot(p.x - raw[i - 1].x, p.y - raw[i - 1].y)
        }

        val w = maxX - minX
        val h = maxY - minY
        if (w < 24f && h < 24f) return raw

        val start = raw.first()
        val end = raw.last()
        val endDist = hypot(end.x - start.x, end.y - start.y)
        val diag = hypot(w, h)

        if (endDist > 0.85f * pathLen && pathLen > 35f) {
            return listOf(start, end)
        }

        if (endDist < max(45f, 0.28f * diag)) {
            val cx = (minX + maxX) / 2f
            val cy = (minY + maxY) / 2f
            val rx = w / 2f
            val ry = h / 2f
            var radialErr = 0f
            for (p in raw) {
                val nx = if (rx > 1f) (p.x - cx) / rx else 0f
                val ny = if (ry > 1f) (p.y - cy) / ry else 0f
                radialErr += abs(hypot(nx, ny) - 1f)
            }
            return if (radialErr / raw.size < 0.22f) {
                buildShapePoints(ShapeKind.ELLIPSE, Offset(minX, minY), Offset(maxX, maxY))
            } else {
                buildShapePoints(ShapeKind.RECTANGLE, Offset(minX, minY), Offset(maxX, maxY))
            }
        }
        return raw
    }
}
