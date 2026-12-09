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
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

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
            ShapeKind.COORDINATE_AXES -> {
                val ah = min(18f, max(8f, min(w, h) * 0.08f))
                listOf(
                    Offset(cx, minY), Offset(cx - ah * 0.6f, minY + ah), Offset(cx, minY), Offset(cx + ah * 0.6f, minY + ah), Offset(cx, minY),
                    Offset(cx, maxY), Offset(cx, cy),
                    Offset(minX, cy), Offset(maxX, cy),
                    Offset(maxX - ah, cy - ah * 0.6f), Offset(maxX, cy), Offset(maxX - ah, cy + ah * 0.6f)
                )
            }
            ShapeKind.NUMBER_LINE -> {
                val pts = mutableListOf(Offset(minX, cy), Offset(maxX, cy))
                val ticks = 8
                val step = w / ticks
                for (i in 0..ticks) {
                    val tx = minX + i * step
                    pts.add(Offset(tx, cy))
                    pts.add(Offset(tx, cy - 12f))
                    pts.add(Offset(tx, cy + 12f))
                    pts.add(Offset(tx, cy))
                }
                pts
            }
            ShapeKind.CUBE_3D -> {
                val dx = w * 0.28f
                val dy = h * 0.28f
                val fw = w - dx
                val fh = h - dy
                val fTL = Offset(minX, minY + dy)
                val fTR = Offset(minX + fw, minY + dy)
                val fBR = Offset(minX + fw, maxY)
                val fBL = Offset(minX, maxY)
                val bTL = Offset(minX + dx, minY)
                val bTR = Offset(maxX, minY)
                val bBR = Offset(maxX, minY + fh)
                val bBL = Offset(minX + dx, minY + fh)
                listOf(
                    fTL, fTR, fBR, fBL, fTL,
                    bTL, bTR, bBR, bBL, bTL,
                    bTR, fTR, fBR, bBR, bBL, fBL
                )
            }
            ShapeKind.CYLINDER -> {
                val rx = w / 2f
                val ry = max(12f, h * 0.16f)
                val topCy = minY + ry
                val botCy = maxY - ry
                val pts = mutableListOf<Offset>()
                for (i in 0..32) {
                    val a = (2.0 * PI * i / 32.0).toFloat()
                    pts.add(Offset(cx + rx * cos(a), topCy + ry * sin(a)))
                }
                pts.add(Offset(maxX, topCy))
                pts.add(Offset(maxX, botCy))
                for (i in 0..16) {
                    val a = (PI * i / 16.0).toFloat()
                    pts.add(Offset(cx + rx * cos(a), botCy + ry * sin(a)))
                }
                pts.add(Offset(minX, botCy))
                pts.add(Offset(minX, topCy))
                pts
            }
            ShapeKind.CONE -> {
                val rx = w / 2f
                val ry = max(12f, h * 0.16f)
                val botCy = maxY - ry
                val apex = Offset(cx, minY)
                val pts = mutableListOf(apex, Offset(minX, botCy))
                for (i in 0..32) {
                    val a = (PI - PI * i / 32.0).toFloat()
                    pts.add(Offset(cx + rx * cos(a), botCy + ry * sin(a)))
                }
                pts.add(apex)
                pts
            }
            ShapeKind.AUTO -> listOf(start, end)
        }
    }

    fun buildFunctionPlotPoints(exprRaw: String, center: Offset = Offset(640f, 340f), widthPx: Float = 520f, heightPx: Float = 300f): List<Offset> {
        val expr = exprRaw.lowercase().replace("y=", "").replace("f(x)=", "").replace(" ", "")
        val pts = mutableListOf<Offset>()
        val xMin = -6.0
        val xMax = 6.0
        val steps = 120
        val scaleX = widthPx / (xMax - xMin).toFloat()
        val scaleY = heightPx / 8f

        for (i in 0..steps) {
            val x = xMin + (xMax - xMin) * i / steps
            val y = evalMathX(expr, x)
            if (!y.isNaN() && !y.isInfinite() && abs(y) <= 12.0) {
                val px = center.x + (x * scaleX).toFloat()
                val py = center.y - (y * scaleY).toFloat()
                pts.add(Offset(px, py))
            }
        }
        return pts
    }

    private fun evalMathX(expr: String, x: Double): Double {
        return when {
            expr.contains("sin") -> sin(x)
            expr.contains("cos") -> cos(x)
            expr.contains("tan") -> tan(x)
            expr.contains("x^3") -> x.pow(3)
            expr.contains("x^2") -> x.pow(2) - 2.0
            expr.contains("sqrt") -> if (x >= 0) sqrt(x) else Double.NaN
            expr.contains("abs") -> abs(x)
            else -> {
                // Support linear a*x+b or fallback x
                val replaced = expr.replace("x", x.toString())
                MathEvaluator.evaluateRaw(replaced) ?: x
            }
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
