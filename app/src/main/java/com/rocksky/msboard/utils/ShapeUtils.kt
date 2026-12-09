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

    private fun regularPolygon(n: Int, cx: Float, cy: Float, r: Float, startAngleDeg: Double = -90.0): List<Offset> {
        return (0..n).map { i ->
            val a = Math.toRadians(startAngleDeg + 360.0 * i / n)
            Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }
    }

    private fun starPolygon(pointsCount: Int, cx: Float, cy: Float, outerR: Float, innerRatio: Float = 0.42f): List<Offset> {
        val innerR = outerR * innerRatio
        val total = pointsCount * 2
        return (0..total).map { i ->
            val r = if (i % 2 == 0) outerR else innerR
            val a = -PI / 2.0 + i * PI / pointsCount
            Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat())
        }
    }

    fun buildShapePoints(kind: ShapeKind, start: Offset, end: Offset): List<Offset> {
        val minX = min(start.x, end.x)
        val maxX = max(start.x, end.x)
        val minY = min(start.y, end.y)
        val maxY = max(start.y, end.y)
        val w = max(4f, maxX - minX)
        val h = max(4f, maxY - minY)
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val side = max(w, h)
        val halfSide = side / 2f

        return when (kind) {
            ShapeKind.LINE, ShapeKind.DASHED_LINE -> listOf(start, end)
            ShapeKind.ARROW -> {
                val angle = atan2(end.y - start.y, end.x - start.x)
                val dist = hypot(end.x - start.x, end.y - start.y)
                val headLen = min(40f, max(14f, dist * 0.22f))
                val left = Offset(end.x - headLen * cos(angle - 0.5f), end.y - headLen * sin(angle - 0.5f))
                val right = Offset(end.x - headLen * cos(angle + 0.5f), end.y - headLen * sin(angle + 0.5f))
                listOf(start, end, left, end, right)
            }
            ShapeKind.DOUBLE_ARROW -> {
                val angle = atan2(end.y - start.y, end.x - start.x)
                val dist = hypot(end.x - start.x, end.y - start.y)
                val headLen = min(36f, max(14f, dist * 0.20f))
                val l2 = Offset(end.x - headLen * cos(angle - 0.5f), end.y - headLen * sin(angle - 0.5f))
                val r2 = Offset(end.x - headLen * cos(angle + 0.5f), end.y - headLen * sin(angle + 0.5f))
                val l1 = Offset(start.x + headLen * cos(angle - 0.5f), start.y + headLen * sin(angle - 0.5f))
                val r1 = Offset(start.x + headLen * cos(angle + 0.5f), start.y + headLen * sin(angle + 0.5f))
                listOf(l1, start, r1, start, end, l2, end, r2)
            }
            ShapeKind.RECTANGLE -> listOf(
                Offset(minX, minY), Offset(maxX, minY),
                Offset(maxX, maxY), Offset(minX, maxY), Offset(minX, minY)
            )
            ShapeKind.SQUARE -> listOf(
                Offset(cx - halfSide, cy - halfSide), Offset(cx + halfSide, cy - halfSide),
                Offset(cx + halfSide, cy + halfSide), Offset(cx - halfSide, cy + halfSide),
                Offset(cx - halfSide, cy - halfSide)
            )
            ShapeKind.ROUNDED_RECT -> {
                val r = min(w, h) * 0.18f
                val pts = mutableListOf<Offset>()
                val corners = listOf(
                    Offset(maxX - r, minY + r) to -90f,
                    Offset(maxX - r, maxY - r) to 0f,
                    Offset(minX + r, maxY - r) to 90f,
                    Offset(minX + r, minY + r) to 180f
                )
                for ((center, startDeg) in corners) {
                    for (step in 0..6) {
                        val a = Math.toRadians((startDeg + step * 15f).toDouble())
                        pts.add(Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat()))
                    }
                }
                pts.add(pts.first())
                pts
            }
            ShapeKind.CIRCLE -> {
                (0..64).map { i ->
                    val a = (2.0 * PI * i / 64.0).toFloat()
                    Offset(cx + halfSide * cos(a), cy + halfSide * sin(a))
                }
            }
            ShapeKind.SEMICIRCLE -> {
                val rad = w / 2f
                val baseY = maxY
                val pts = mutableListOf<Offset>()
                for (i in 0..32) {
                    val a = Math.toRadians(180.0 + 180.0 * i / 32.0)
                    pts.add(Offset(cx + rad * cos(a).toFloat(), baseY + rad * sin(a).toFloat()))
                }
                pts.add(pts.first())
                pts
            }
            ShapeKind.ELLIPSE -> {
                val rx = w / 2f
                val ry = h / 2f
                (0..64).map { i ->
                    val a = (2.0 * PI * i / 64.0).toFloat()
                    Offset(cx + rx * cos(a), cy + ry * sin(a))
                }
            }
            ShapeKind.TRIANGLE, ShapeKind.ISOSCELES_TRIANGLE -> listOf(
                Offset(cx, minY), Offset(maxX, maxY), Offset(minX, maxY), Offset(cx, minY)
            )
            ShapeKind.RIGHT_TRIANGLE -> listOf(
                Offset(minX, minY), Offset(minX, maxY), Offset(maxX, maxY), Offset(minX, minY)
            )
            ShapeKind.RHOMBUS, ShapeKind.DIAMOND -> listOf(
                Offset(cx, minY), Offset(maxX, cy), Offset(cx, maxY), Offset(minX, cy), Offset(cx, minY)
            )
            ShapeKind.PARALLELOGRAM -> {
                val skew = w * 0.22f
                listOf(
                    Offset(minX + skew, minY), Offset(maxX, minY),
                    Offset(maxX - skew, maxY), Offset(minX, maxY), Offset(minX + skew, minY)
                )
            }
            ShapeKind.TRAPEZOID -> {
                val inset = w * 0.20f
                listOf(
                    Offset(minX + inset, minY), Offset(maxX - inset, minY),
                    Offset(maxX, maxY), Offset(minX, maxY), Offset(minX + inset, minY)
                )
            }
            ShapeKind.PENTAGON -> regularPolygon(5, cx, cy, min(w, h) / 2f)
            ShapeKind.HEXAGON -> regularPolygon(6, cx, cy, min(w, h) / 2f, 0.0)
            ShapeKind.HEPTAGON -> regularPolygon(7, cx, cy, min(w, h) / 2f)
            ShapeKind.OCTAGON -> regularPolygon(8, cx, cy, min(w, h) / 2f, -67.5)
            ShapeKind.STAR -> starPolygon(5, cx, cy, min(w, h) / 2f, 0.42f)
            ShapeKind.STAR_4 -> starPolygon(4, cx, cy, min(w, h) / 2f, 0.36f)
            ShapeKind.STAR_6 -> starPolygon(6, cx, cy, min(w, h) / 2f, 0.52f)
            ShapeKind.CROSS -> {
                val t = min(w, h) * 0.16f
                listOf(
                    Offset(cx - t, minY), Offset(cx + t, minY), Offset(cx + t, cy - t),
                    Offset(maxX, cy - t), Offset(maxX, cy + t), Offset(cx + t, cy + t),
                    Offset(cx + t, maxY), Offset(cx - t, maxY), Offset(cx - t, cy + t),
                    Offset(minX, cy + t), Offset(minX, cy - t), Offset(cx - t, cy - t),
                    Offset(cx - t, minY)
                )
            }
            ShapeKind.HEART -> {
                val sc = min(w, h) / 34f
                (0..64).map { i ->
                    val t = 2.0 * PI * i / 64.0
                    val hx = 16.0 * sin(t).pow(3.0)
                    val hy = -(13.0 * cos(t) - 5.0 * cos(2 * t) - 2.0 * cos(3 * t) - cos(4 * t))
                    Offset(cx + (hx * sc).toFloat(), cy + (hy * sc).toFloat())
                }
            }
            ShapeKind.CRESCENT -> {
                val r = min(w, h) / 2f
                val pts = mutableListOf<Offset>()
                for (i in 0..24) {
                    val a = Math.toRadians(-60.0 + 300.0 * i / 24.0)
                    pts.add(Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat()))
                }
                for (i in 24 downTo 0) {
                    val a = Math.toRadians(-60.0 + 300.0 * i / 24.0)
                    pts.add(Offset(cx + r * 0.45f + r * 0.72f * cos(a).toFloat(), cy + r * 0.72f * sin(a).toFloat()))
                }
                pts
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
            ShapeKind.CLOUD -> {
                val rx = w / 2f
                val ry = h / 2f
                (0..64).map { i ->
                    val t = 2.0 * PI * i / 64.0
                    val bump = 1.0 + 0.14 * cos(5.0 * t)
                    Offset(cx + (rx * bump * cos(t)).toFloat(), cy + (ry * bump * sin(t)).toFloat())
                }
            }
            ShapeKind.LIGHTNING -> listOf(
                Offset(cx + w * 0.12f, minY),
                Offset(minX + w * 0.18f, cy + h * 0.04f),
                Offset(cx + w * 0.04f, cy + h * 0.04f),
                Offset(cx - w * 0.14f, maxY),
                Offset(maxX - w * 0.16f, cy - h * 0.04f),
                Offset(cx - w * 0.04f, cy - h * 0.04f),
                Offset(cx + w * 0.12f, minY)
            )
            ShapeKind.RING -> {
                val outerR = min(w, h) / 2f
                val innerR = outerR * 0.55f
                val pts = mutableListOf<Offset>()
                for (i in 0..48) {
                    val a = (2.0 * PI * i / 48.0).toFloat()
                    pts.add(Offset(cx + outerR * cos(a), cy + outerR * sin(a)))
                }
                for (i in 48 downTo 0) {
                    val a = (2.0 * PI * i / 48.0).toFloat()
                    pts.add(Offset(cx + innerR * cos(a), cy + innerR * sin(a)))
                }
                pts
            }
            ShapeKind.SECTOR -> {
                val r = min(w, h) / 2f
                val pts = mutableListOf(Offset(cx, cy))
                for (i in 0..24) {
                    val a = Math.toRadians(-90.0 + 120.0 * i / 24.0)
                    pts.add(Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat()))
                }
                pts.add(Offset(cx, cy))
                pts
            }
            ShapeKind.ARC -> {
                val r = min(w, h) / 2f
                (0..32).map { i ->
                    val a = Math.toRadians(180.0 + 180.0 * i / 32.0)
                    Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
                }
            }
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
                val sMinX = cx - halfSide
                val sMinY = cy - halfSide
                val sMaxX = cx + halfSide
                val sMaxY = cy + halfSide
                val dx = side * 0.28f
                val dy = side * 0.28f
                val fw = side - dx
                val fh = side - dy
                val fTL = Offset(sMinX, sMinY + dy)
                val fTR = Offset(sMinX + fw, sMinY + dy)
                val fBR = Offset(sMinX + fw, sMaxY)
                val fBL = Offset(sMinX, sMaxY)
                val bTL = Offset(sMinX + dx, sMinY)
                val bTR = Offset(sMaxX, sMinY)
                val bBR = Offset(sMaxX, sMinY + fh)
                val bBL = Offset(sMinX + dx, sMinY + fh)
                listOf(
                    fTL, fTR, fBR, fBL, fTL,
                    bTL, bTR, bBR, bBL, bTL,
                    bTR, fTR, fBR, bBR, bBL, fBL
                )
            }
            ShapeKind.CUBOID_3D -> {
                val dx = w * 0.25f
                val dy = h * 0.25f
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
            ShapeKind.PYRAMID_3D -> {
                val apex = Offset(cx, minY)
                val bL = Offset(minX, maxY - h * 0.12f)
                val bM = Offset(cx - w * 0.08f, maxY)
                val bR = Offset(maxX, maxY - h * 0.14f)
                val bBack = Offset(cx + w * 0.12f, maxY - h * 0.28f)
                listOf(apex, bL, bM, apex, bR, bM, bL, bBack, bR, apex)
            }
            ShapeKind.SPHERE_3D -> {
                val r = min(w, h) / 2f
                val pts = mutableListOf<Offset>()
                for (i in 0..48) {
                    val a = (2.0 * PI * i / 48.0).toFloat()
                    pts.add(Offset(cx + r * cos(a), cy + r * sin(a)))
                }
                for (i in 0..32) {
                    val a = (2.0 * PI * i / 32.0).toFloat()
                    pts.add(Offset(cx + r * cos(a), cy + r * 0.32f * sin(a)))
                }
                pts
            }
            ShapeKind.PRISM_3D -> {
                val f1 = Offset(minX + w * 0.18f, minY + h * 0.18f)
                val f2 = Offset(minX, maxY)
                val f3 = Offset(minX + w * 0.45f, maxY)
                val b1 = Offset(maxX - w * 0.18f, minY)
                val b2 = Offset(maxX - w * 0.45f, maxY - h * 0.18f)
                val b3 = Offset(maxX, maxY - h * 0.18f)
                listOf(f1, f2, f3, f1, b1, b3, f3, f2, b2, b1, b3, b2)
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
                val replaced = expr.replace("x", x.toString())
                MathEvaluator.evaluateRaw(replaced) ?: x
            }
        }
    }

    fun recognizeFreehand(raw: List<Offset>): List<Offset> = ShapeRecognizer.recognize(raw)
}
