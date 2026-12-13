package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.utils.ShapeUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object AiDiagramEngine {
    // 1 cm = 36 px on 1280x720 board, auto-scaled if diagram is too large
    private const val PX_PER_CM = 36f

    private val INK = Color(0xFF0F172A)
    private val BLUE = Color(0xFF2563EB)
    private val RED = Color(0xFFDC2626)
    private val GREEN = Color(0xFF16A34A)
    private val PURPLE = Color(0xFF7C3AED)
    private val ORANGE = Color(0xFFEA580C)
    private val CYAN = Color(0xFF0891B2)
    private val TEAL = Color(0xFF0D9488)
    private val GRAY = Color(0xFF64748B)

    private fun stroke(pts: List<Offset>, color: Color = INK, width: Float = 3.5f, dashed: Boolean = false): BoardStroke {
        return BoardStroke(System.nanoTime(), pts, color, width, dashed = dashed, isGeometric = true)
    }

    private fun arrow(start: Offset, end: Offset, color: Color = BLUE, width: Float = 3.5f): BoardStroke {
        return stroke(ShapeUtils.buildShapePoints(ShapeKind.ARROW, start, end), color, width)
    }

    private fun circlePts(cx: Float, cy: Float, r: Float, steps: Int = 48): List<Offset> {
        return (0..steps).map { i ->
            val a = (2.0 * PI * i / steps).toFloat()
            Offset(cx + r * cos(a), cy + r * sin(a))
        }
    }

    private fun ovalPts(cx: Float, cy: Float, rx: Float, ry: Float, steps: Int = 48): List<Offset> {
        return (0..steps).map { i ->
            val a = (2.0 * PI * i / steps).toFloat()
            Offset(cx + rx * cos(a), cy + ry * sin(a))
        }
    }

    private fun arcPts(cx: Float, cy: Float, r: Float, startDeg: Float, sweepDeg: Float, steps: Int = 24): List<Offset> {
        return (0..steps).map { i ->
            val deg = startDeg + sweepDeg * (i.toFloat() / steps)
            val rad = Math.toRadians(deg.toDouble())
            Offset(cx + r * cos(rad).toFloat(), cy + r * sin(rad).toFloat())
        }
    }

    private fun rectPts(x: Float, y: Float, w: Float, h: Float): List<Offset> {
        return listOf(Offset(x, y), Offset(x + w, y), Offset(x + w, y + h), Offset(x, y + h), Offset(x, y))
    }

    // ==================== 1. MATH & GEOMETRY (SCALE ACCURATE) ====================

    fun drawScaledLine(actions: AgentActions, lengthCm: Float, unit: String, label: String, x: Float, y: Float, angleDeg: Float) {
        val lenPx = (lengthCm * PX_PER_CM).coerceIn(40f, 700f)
        val rad = Math.toRadians(angleDeg.toDouble())
        val p1 = Offset(x, y)
        val p2 = Offset(x + lenPx * cos(rad).toFloat(), y + lenPx * sin(rad).toFloat())
        actions.drawStroke(stroke(listOf(p1, p2), BLUE, 4.5f))
        // End ticks
        val nx = -sin(rad).toFloat() * 10f
        val ny = cos(rad).toFloat() * 10f
        actions.drawStroke(stroke(listOf(Offset(p1.x - nx, p1.y - ny), Offset(p1.x + nx, p1.y + ny)), INK, 2.5f))
        actions.drawStroke(stroke(listOf(Offset(p2.x - nx, p2.y - ny), Offset(p2.x + nx, p2.y + ny)), INK, 2.5f))
        val mid = Offset((p1.x + p2.x) / 2f - 26f, (p1.y + p2.y) / 2f - 30f)
        val txt = label.ifBlank { "${formatNum(lengthCm)} $unit" }
        actions.drawText(txt, mid, BLUE, 16f, true)
    }

    fun drawTriangleSSS(actions: AgentActions, aCm: Float, bCm: Float, cCm: Float, unit: String, cx: Float, cy: Float): String {
        val a = aCm.coerceAtLeast(0.5f)
        val b = bCm.coerceAtLeast(0.5f)
        val c = cCm.coerceAtLeast(0.5f)
        if (a + b <= c || a + c <= b || b + c <= a) {
            return "Invalid triangle: sum of any two sides must exceed third side."
        }
        val maxSide = max(a, max(b, c))
        val dScale = actions.getBoardMetrics().diagramScale
        val scale = min(PX_PER_CM * dScale, (340f * dScale) / maxSide)
        val sa = a * scale
        val sb = b * scale
        val sc = c * scale
        // Base AB = c horizontal, C above using Law of Cosines
        val cosA = ((sb * sb + sc * sc - sa * sa) / (2f * sb * sc)).coerceIn(-0.99f, 0.99f)
        val angleA = acos(cosA)
        val ax = cx - sc / 2f
        val ay = cy + 90f
        val bx = cx + sc / 2f
        val by = ay
        val cxPt = ax + sb * cos(angleA)
        val cyPt = ay - sb * sin(angleA)
        val A = Offset(ax, ay)
        val B = Offset(bx, by)
        val C = Offset(cxPt, cyPt)
        actions.drawStroke(stroke(listOf(A, B, C, A), BLUE, 4f))
        actions.drawText("A", Offset(A.x - 22f, A.y + 4f), INK, 16f, true)
        actions.drawText("B", Offset(B.x + 8f, B.y + 4f), INK, 16f, true)
        actions.drawText("C", Offset(C.x - 6f, C.y - 28f), INK, 16f, true)
        actions.drawText("c = ${formatNum(c)} $unit", Offset((A.x + B.x) / 2f - 34f, A.y + 12f), BLUE, 15f, true)
        actions.drawText("b = ${formatNum(b)} $unit", Offset((A.x + C.x) / 2f - 78f, (A.y + C.y) / 2f - 10f), PURPLE, 15f, true)
        actions.drawText("a = ${formatNum(a)} $unit", Offset((B.x + C.x) / 2f + 12f, (B.y + C.y) / 2f - 10f), GREEN, 15f, true)
        return "Triangle drawn with exact sides $a, $b, $c $unit"
    }

    fun drawRightTriangle(actions: AgentActions, baseCm: Float, heightCm: Float, unit: String, cx: Float, cy: Float) {
        val b = baseCm.coerceAtLeast(1f)
        val h = heightCm.coerceAtLeast(1f)
        val dScale = actions.getBoardMetrics().diagramScale
        val scale = min(PX_PER_CM * dScale, (280f * dScale) / max(b, h))
        val bw = b * scale
        val hh = h * scale
        val B = Offset(cx - bw / 2f, cy + hh / 2f) // 90 deg vertex
        val C = Offset(cx + bw / 2f, cy + hh / 2f)
        val A = Offset(cx - bw / 2f, cy - hh / 2f)
        actions.drawStroke(stroke(listOf(A, B, C, A), BLUE, 4f))
        // Right angle square at B
        val sq = min(24f, min(bw, hh) * 0.22f)
        actions.drawStroke(stroke(listOf(Offset(B.x, B.y - sq), Offset(B.x + sq, B.y - sq), Offset(B.x + sq, B.y)), RED, 2.5f))
        val hyp = sqrt(b * b + h * h)
        actions.drawText("90°", Offset(B.x + sq + 4f, B.y - sq - 18f), RED, 13f, true)
        actions.drawText("Base = ${formatNum(b)} $unit", Offset((B.x + C.x) / 2f - 42f, B.y + 10f), BLUE, 15f, true)
        actions.drawText("Height = ${formatNum(h)} $unit", Offset(B.x - 125f, (A.y + B.y) / 2f - 10f), PURPLE, 15f, true)
        actions.drawText("H = ${formatNum(hyp)} $unit", Offset((A.x + C.x) / 2f + 14f, (A.y + C.y) / 2f - 20f), GREEN, 15f, true)
    }

    fun drawCircleRadius(actions: AgentActions, radiusCm: Float, unit: String, showDiameter: Boolean, cx: Float, cy: Float) {
        val r = radiusCm.coerceAtLeast(0.5f)
        val bm = actions.getBoardMetrics()
        val dScale = bm.diagramScale
        val dens = bm.density.coerceIn(1f, 3.5f)
        val rPx = (r * PX_PER_CM * dScale).coerceIn(95f * dScale, 220f * dScale)
        actions.drawStroke(stroke(circlePts(cx, cy, rPx, 64), BLUE, 4f))
        actions.drawStroke(stroke(circlePts(cx, cy, 4f * dens * 0.5f, 12), RED, 4f))
        if (showDiameter) {
            actions.drawStroke(stroke(listOf(Offset(cx - rPx, cy), Offset(cx + rPx, cy)), RED, 3f, dashed = true))
            actions.drawText("d = ${formatNum(r * 2f)} $unit", Offset(cx - 28f * dens, cy - 24f * dens), RED, 15f, true)
        } else {
            actions.drawStroke(stroke(listOf(Offset(cx, cy), Offset(cx + rPx, cy)), RED, 3f))
            actions.drawText("r = ${formatNum(r)} $unit", Offset(cx + rPx * 0.25f, cy - 24f * dens), RED, 15f, true)
        }
        actions.drawText("O", Offset(cx - 16f * dens, cy + 6f * dens), INK, 15f, true)
    }

    fun drawAngleProtractor(actions: AgentActions, angleDeg: Float, cx: Float, cy: Float) {
        val deg = angleDeg.coerceIn(5f, 355f)
        val len = 210f
        val v = Offset(cx - 80f, cy + 70f)
        val pBase = Offset(v.x + len, v.y)
        val rad = Math.toRadians(-deg.toDouble())
        val pRay = Offset(v.x + len * cos(rad).toFloat(), v.y + len * sin(rad).toFloat())
        actions.drawStroke(arrow(v, pBase, INK, 3.5f))
        actions.drawStroke(arrow(v, pRay, BLUE, 3.5f))
        actions.drawStroke(stroke(arcPts(v.x, v.y, 58f, 0f, -deg), RED, 3f))
        val midRad = Math.toRadians((-deg / 2f).toDouble())
        actions.drawText("${formatNum(deg)}°", Offset(v.x + 76f * cos(midRad).toFloat(), v.y + 76f * sin(midRad).toFloat() - 10f), RED, 16f, true)
    }

    fun drawRectangleDims(actions: AgentActions, lengthCm: Float, widthCm: Float, unit: String, cx: Float, cy: Float) {
        val l = lengthCm.coerceAtLeast(1f)
        val w = widthCm.coerceAtLeast(1f)
        val scale = min(PX_PER_CM, 300f / max(l, w))
        val rw = l * scale
        val rh = w * scale
        val x = cx - rw / 2f
        val y = cy - rh / 2f
        actions.drawStroke(stroke(rectPts(x, y, rw, rh), BLUE, 4f))
        actions.drawText("L = ${formatNum(l)} $unit", Offset(cx - 35f, y - 28f), BLUE, 15f, true)
        actions.drawText("W = ${formatNum(w)} $unit", Offset(x + rw + 12f, cy - 10f), PURPLE, 15f, true)
        actions.drawText("Area = ${formatNum(l * w)} ${unit}²", Offset(cx - 55f, y + rh + 14f), GREEN, 14f, true)
    }

    fun drawPolygonRegular(actions: AgentActions, sides: Int, sideCm: Float, unit: String, cx: Float, cy: Float) {
        val n = sides.coerceIn(3, 12)
        val r = 135f
        val pts = (0..n).map { i ->
            val a = (-PI / 2.0 + 2.0 * PI * i / n).toFloat()
            Offset(cx + r * cos(a), cy + r * sin(a))
        }
        actions.drawStroke(stroke(pts, PURPLE, 4f))
        actions.drawText("$n-gon (side = ${formatNum(sideCm)} $unit)", Offset(cx - 85f, cy + r + 16f), PURPLE, 15f, true)
    }

    fun drawParallelTransversal(actions: AgentActions, angleDeg: Float, cx: Float, cy: Float) {
        actions.drawStroke(arrow(Offset(cx - 210f, cy - 60f), Offset(cx + 210f, cy - 60f), BLUE, 3.5f))
        actions.drawStroke(arrow(Offset(cx - 210f, cy + 60f), Offset(cx + 210f, cy + 60f), BLUE, 3.5f))
        val rad = Math.toRadians(angleDeg.coerceIn(25f, 85f).toDouble())
        val dx = (140f / sin(rad) * cos(rad)).toFloat()
        actions.drawStroke(arrow(Offset(cx - dx, cy + 140f), Offset(cx + dx, cy - 140f), RED, 3.5f))
        actions.drawText("l₁ ∥ l₂", Offset(cx + 160f, cy - 88f), BLUE, 15f, true)
        actions.drawText("Transversal", Offset(cx + dx - 30f, cy - 165f), RED, 14f, true)
    }

    fun drawVennDiagram(actions: AgentActions, labelA: String, labelB: String, labelC: String?, cx: Float, cy: Float) {
        val r = 105f
        actions.drawStroke(stroke(circlePts(cx - 65f, cy, r), BLUE, 3.5f))
        actions.drawStroke(stroke(circlePts(cx + 65f, cy, r), RED, 3.5f))
        actions.drawText(labelA, Offset(cx - 125f, cy - r - 28f), BLUE, 16f, true)
        actions.drawText(labelB, Offset(cx + 65f, cy - r - 28f), RED, 16f, true)
        actions.drawText("A ∩ B", Offset(cx - 22f, cy - 10f), PURPLE, 14f, true)
        if (!labelC.isNullOrBlank()) {
            actions.drawStroke(stroke(circlePts(cx, cy + 85f, r), GREEN, 3.5f))
            actions.drawText(labelC, Offset(cx - 24f, cy + r + 95f), GREEN, 16f, true)
        }
    }

    fun drawBarChart(actions: AgentActions, labels: List<String>, values: List<Float>, title: String, cx: Float, cy: Float) {
        val count = min(labels.size, values.size).coerceIn(1, 7)
        val ox = cx - 200f
        val oy = cy + 110f
        val w = 400f
        val h = 210f
        actions.drawStroke(arrow(Offset(ox, oy), Offset(ox, oy - h - 20f), INK, 3f))
        actions.drawStroke(arrow(Offset(ox, oy), Offset(ox + w + 20f, oy), INK, 3f))
        actions.drawText(title, Offset(cx - 80f, oy - h - 46f), INK, 17f, true)
        val maxVal = values.take(count).maxOrNull()?.coerceAtLeast(1f) ?: 10f
        val barW = (w / count) * 0.58f
        val gap = w / count
        val palette = listOf(BLUE, GREEN, ORANGE, PURPLE, RED, CYAN, INK)
        for (i in 0 until count) {
            val bh = (values[i].coerceAtLeast(0f) / maxVal) * (h - 20f)
            val bx = ox + 16f + i * gap
            val by = oy - bh
            val col = palette[i % palette.size]
            actions.drawStroke(stroke(rectPts(bx, by, barW, bh), col, 3.5f))
            actions.drawText(formatNum(values[i]), Offset(bx + 4f, by - 22f), col, 13f, true)
            actions.drawText(labels[i].take(8), Offset(bx, oy + 8f), INK, 12f, true)
        }
    }

    fun drawPieChart(actions: AgentActions, labels: List<String>, values: List<Float>, title: String, cx: Float, cy: Float) {
        val count = min(labels.size, values.size).coerceIn(1, 6)
        val total = values.take(count).sum().coerceAtLeast(1f)
        val r = 115f
        actions.drawStroke(stroke(circlePts(cx - 60f, cy, r), INK, 3f))
        actions.drawText(title, Offset(cx - 130f, cy - r - 36f), INK, 17f, true)
        val palette = listOf(BLUE, RED, GREEN, ORANGE, PURPLE, CYAN)
        var startDeg = -90f
        for (i in 0 until count) {
            val sweep = (values[i].coerceAtLeast(0f) / total) * 360f
            val rad = Math.toRadians((startDeg + sweep).toDouble())
            val col = palette[i % palette.size]
            actions.drawStroke(stroke(listOf(Offset(cx - 60f, cy), Offset(cx - 60f + r * cos(rad).toFloat(), cy + r * sin(rad).toFloat())), INK, 2.5f))
            val pct = ((values[i] / total) * 100f).toInt()
            actions.drawText("■ ${labels[i]} ($pct%)", Offset(cx + 85f, cy - 85f + i * 32f), col, 14f, true)
            startDeg += sweep
        }
    }

    // ==================== 2. PHYSICS DIAGRAMS ====================

    fun drawFreeBodyDiagram(actions: AgentActions, massKg: Float, angleDeg: Float, showFriction: Boolean, cx: Float, cy: Float) {
        if (angleDeg > 2f) {
            drawInclinedPlane(actions, angleDeg, massKg, cx, cy)
            return
        }
        // Ground + Block
        actions.drawStroke(stroke(listOf(Offset(cx - 190f, cy + 50f), Offset(cx + 190f, cy + 50f)), GRAY, 3.5f))
        actions.drawStroke(stroke(rectPts(cx - 55f, cy - 40f, 110f, 90f), INK, 4f))
        actions.drawText("${formatNum(massKg)} kg", Offset(cx - 24f, cy - 6f), INK, 15f, true)
        // Normal N up
        actions.drawStroke(arrow(Offset(cx, cy - 40f), Offset(cx, cy - 145f), BLUE, 3.5f))
        actions.drawText("N", Offset(cx + 10f, cy - 145f), BLUE, 16f, true)
        // Weight mg down
        actions.drawStroke(arrow(Offset(cx, cy + 50f), Offset(cx, cy + 155f), RED, 3.5f))
        actions.drawText("mg", Offset(cx + 10f, cy + 132f), RED, 16f, true)
        // Applied Force F right
        actions.drawStroke(arrow(Offset(cx + 55f, cy + 5f), Offset(cx + 165f, cy + 5f), GREEN, 3.5f))
        actions.drawText("F", Offset(cx + 145f, cy - 22f), GREEN, 16f, true)
        if (showFriction) {
            actions.drawStroke(arrow(Offset(cx - 55f, cy + 35f), Offset(cx - 155f, cy + 35f), ORANGE, 3.5f))
            actions.drawText("f", Offset(cx - 155f, cy + 8f), ORANGE, 16f, true)
        }
    }

    fun drawInclinedPlane(actions: AgentActions, angleDeg: Float, massKg: Float, cx: Float, cy: Float) {
        val deg = angleDeg.coerceIn(15f, 60f)
        val rad = Math.toRadians(deg.toDouble())
        val baseLen = 320f
        val h = (baseLen * kotlin.math.tan(rad)).toFloat().coerceAtMost(220f)
        val A = Offset(cx - 160f, cy + 110f)
        val B = Offset(cx + 160f, cy + 110f)
        val C = Offset(cx + 160f, cy + 110f - h)
        actions.drawStroke(stroke(listOf(A, B, C, A), INK, 4f))
        actions.drawStroke(stroke(arcPts(A.x, A.y, 46f, 0f, -deg), PURPLE, 2.5f))
        actions.drawText("${formatNum(deg)}°", Offset(A.x + 54f, A.y - 26f), PURPLE, 14f, true)
        // Block on slope midpoint
        val mx = (A.x + C.x) / 2f
        val my = (A.y + C.y) / 2f
        val ux = cos(rad).toFloat()
        val uy = -sin(rad).toFloat()
        val nx = -sin(rad).toFloat()
        val ny = -cos(rad).toFloat()
        val s = 26f
        val p1 = Offset(mx - ux * s, my - uy * s)
        val p2 = Offset(mx + ux * s, my + uy * s)
        val p3 = Offset(p2.x + nx * 42f, p2.y + ny * 42f)
        val p4 = Offset(p1.x + nx * 42f, p1.y + ny * 42f)
        actions.drawStroke(stroke(listOf(p1, p2, p3, p4, p1), BLUE, 3.5f))
        val bc = Offset(mx + nx * 21f, my + ny * 21f)
        actions.drawText("${formatNum(massKg)}kg", Offset(bc.x - 18f, bc.y - 10f), INK, 12f, true)
        // Vectors N and mg
        actions.drawStroke(arrow(bc, Offset(bc.x + nx * 85f, bc.y + ny * 85f), BLUE, 3f))
        actions.drawText("N", Offset(bc.x + nx * 95f, bc.y + ny * 95f), BLUE, 15f, true)
        actions.drawStroke(arrow(bc, Offset(bc.x, bc.y + 95f), RED, 3f))
        actions.drawText("mg", Offset(bc.x + 8f, bc.y + 85f), RED, 15f, true)
        actions.drawStroke(arrow(bc, Offset(bc.x - ux * 75f, bc.y - uy * 75f), GREEN, 3f))
        actions.drawText("mg sinθ", Offset(bc.x - ux * 115f, bc.y - uy * 85f), GREEN, 13f, true)
    }

    fun drawCircuitDiagram(actions: AgentActions, mode: String, voltageV: Float, resistorOhm: Float, cx: Float, cy: Float) {
        val x1 = cx - 170f; val x2 = cx + 170f
        val y1 = cy - 95f; val y2 = cy + 95f
        // Top wire + Resistor zigzag
        actions.drawStroke(stroke(listOf(Offset(x1, y1), Offset(cx - 45f, y1)), INK, 3.5f))
        val zig = listOf(
            Offset(cx - 45f, y1), Offset(cx - 35f, y1 - 16f), Offset(cx - 20f, y1 + 16f),
            Offset(cx - 5f, y1 - 16f), Offset(cx + 10f, y1 + 16f), Offset(cx + 25f, y1 - 16f),
            Offset(cx + 40f, y1 + 16f), Offset(cx + 50f, y1)
        )
        actions.drawStroke(stroke(zig, RED, 3.5f))
        actions.drawStroke(stroke(listOf(Offset(cx + 50f, y1), Offset(x2, y1)), INK, 3.5f))
        actions.drawText("R = ${formatNum(resistorOhm)} Ω", Offset(cx - 34f, y1 - 44f), RED, 14f, true)

        // Right wire + Bulb
        actions.drawStroke(stroke(listOf(Offset(x2, y1), Offset(x2, cy - 22f)), INK, 3.5f))
        actions.drawStroke(stroke(circlePts(x2, cy, 22f), ORANGE, 3.5f))
        actions.drawStroke(stroke(listOf(Offset(x2 - 14f, cy - 14f), Offset(x2 + 14f, cy + 14f)), ORANGE, 2.5f))
        actions.drawStroke(stroke(listOf(Offset(x2 - 14f, cy + 14f), Offset(x2 + 14f, cy - 14f)), ORANGE, 2.5f))
        actions.drawStroke(stroke(listOf(Offset(x2, cy + 22f), Offset(x2, y2)), INK, 3.5f))
        actions.drawText("Bulb", Offset(x2 + 28f, cy - 10f), ORANGE, 14f, true)

        // Bottom wire + Battery
        actions.drawStroke(stroke(listOf(Offset(x2, y2), Offset(cx + 18f, y2)), INK, 3.5f))
        actions.drawStroke(stroke(listOf(Offset(cx + 18f, y2 - 22f), Offset(cx + 18f, y2 + 22f)), BLUE, 4f)) // +
        actions.drawStroke(stroke(listOf(Offset(cx + 4f, y2 - 12f), Offset(cx + 4f, y2 + 12f)), BLUE, 4f))
        actions.drawStroke(stroke(listOf(Offset(cx - 10f, y2 - 22f), Offset(cx - 10f, y2 + 22f)), BLUE, 4f))
        actions.drawStroke(stroke(listOf(Offset(cx - 24f, y2 - 12f), Offset(cx - 24f, y2 + 12f)), BLUE, 4f))
        actions.drawStroke(stroke(listOf(Offset(cx - 24f, y2), Offset(x1, y2)), INK, 3.5f))
        actions.drawText("V = ${formatNum(voltageV)} V", Offset(cx - 32f, y2 + 26f), BLUE, 14f, true)

        // Left wire + Ammeter
        actions.drawStroke(stroke(listOf(Offset(x1, y2), Offset(x1, cy + 20f)), INK, 3.5f))
        actions.drawStroke(stroke(circlePts(x1, cy, 20f), GREEN, 3.5f))
        actions.drawText("A", Offset(x1 - 7f, cy - 10f), GREEN, 15f, true)
        actions.drawStroke(stroke(listOf(Offset(x1, cy - 20f), Offset(x1, y1)), INK, 3.5f))

        if (mode.equals("parallel", ignoreCase = true)) {
            actions.drawStroke(stroke(listOf(Offset(cx - 95f, y1), Offset(cx - 95f, cy), Offset(cx + 95f, cy), Offset(cx + 95f, y1)), PURPLE, 3f))
            actions.drawText("Parallel Branch (R₂)", Offset(cx - 58f, cy - 26f), PURPLE, 13f, true)
        }
    }

    fun drawRayDiagramLens(actions: AgentActions, isConvex: Boolean, cx: Float, cy: Float) {
        // Principal axis
        actions.drawStroke(stroke(listOf(Offset(cx - 280f, cy), Offset(cx + 280f, cy)), GRAY, 2.5f))
        // Lens
        if (isConvex) {
            actions.drawStroke(stroke(arcPts(cx - 75f, cy, 130f, -52f, 104f), CYAN, 4f))
            actions.drawStroke(stroke(arcPts(cx + 75f, cy, 130f, 128f, 104f), CYAN, 4f))
        } else {
            actions.drawStroke(stroke(listOf(Offset(cx - 18f, cy - 100f), Offset(cx + 18f, cy - 100f), Offset(cx + 6f, cy), Offset(cx + 18f, cy + 100f), Offset(cx - 18f, cy + 100f), Offset(cx - 6f, cy), Offset(cx - 18f, cy - 100f)), CYAN, 3.5f))
        }
        val f1 = cx - 95f; val f2 = cx + 95f
        val objX = cx - 185f; val objH = 65f
        actions.drawText("F₁", Offset(f1 - 8f, cy + 8f), INK, 14f, true)
        actions.drawText("F₂", Offset(f2 - 8f, cy + 8f), INK, 14f, true)
        // Object arrow
        actions.drawStroke(arrow(Offset(objX, cy), Offset(objX, cy - objH), BLUE, 3.5f))
        actions.drawText("Object", Offset(objX - 24f, cy - objH - 24f), BLUE, 13f, true)
        if (isConvex) {
            val imgX = cx + 185f
            actions.drawStroke(arrow(Offset(objX, cy - objH), Offset(cx, cy - objH), RED, 2.5f))
            actions.drawStroke(arrow(Offset(cx, cy - objH), Offset(imgX, cy + objH), RED, 2.5f))
            actions.drawStroke(arrow(Offset(objX, cy - objH), Offset(imgX, cy + objH), ORANGE, 2.5f))
            actions.drawStroke(arrow(Offset(imgX, cy), Offset(imgX, cy + objH), GREEN, 3.5f))
            actions.drawText("Real Image", Offset(imgX - 30f, cy + objH + 8f), GREEN, 13f, true)
        } else {
            actions.drawStroke(arrow(Offset(objX, cy - objH), Offset(cx, cy - objH), RED, 2.5f))
            actions.drawStroke(arrow(Offset(cx, cy - objH), Offset(cx + 140f, cy - objH - 55f), RED, 2.5f))
            actions.drawStroke(stroke(listOf(Offset(f1, cy), Offset(cx, cy - objH)), RED, 2f, dashed = true))
        }
    }

    fun drawPendulumDiagram(actions: AgentActions, lengthM: Float, massKg: Float, angleDeg: Float, cx: Float, cy: Float) {
        val len = 190f
        val deg = angleDeg.coerceIn(10f, 45f)
        val rad = Math.toRadians(deg.toDouble())
        val pivot = Offset(cx, cy - 120f)
        actions.drawStroke(stroke(listOf(Offset(cx - 90f, pivot.y), Offset(cx + 90f, pivot.y)), INK, 4.5f))
        actions.drawStroke(stroke(listOf(pivot, Offset(cx, pivot.y + len)), GRAY, 2f, dashed = true))
        val bob = Offset(pivot.x + len * sin(rad).toFloat(), pivot.y + len * cos(rad).toFloat())
        actions.drawStroke(stroke(listOf(pivot, bob), BLUE, 3f))
        actions.drawStroke(stroke(circlePts(bob.x, bob.y, 22f), RED, 4f))
        actions.drawText("θ=${formatNum(deg)}°", Offset(pivot.x + 12f, pivot.y + 52f), PURPLE, 14f, true)
        actions.drawText("L = ${formatNum(lengthM)} m", Offset((pivot.x + bob.x) / 2f + 12f, (pivot.y + bob.y) / 2f - 10f), BLUE, 14f, true)
        actions.drawText("m = ${formatNum(massKg)} kg", Offset(bob.x + 28f, bob.y - 8f), RED, 14f, true)
    }

    fun drawProjectileMotion(actions: AgentActions, velocityMs: Float, angleDeg: Float, cx: Float, cy: Float) {
        val ox = cx - 220f
        val oy = cy + 95f
        actions.drawStroke(arrow(Offset(ox, oy), Offset(cx + 240f, oy), INK, 3f))
        actions.drawStroke(arrow(Offset(ox, oy), Offset(ox, cy - 140f), INK, 3f))
        val pts = (0..40).map { i ->
            val t = i / 40f
            val x = ox + t * 400f
            val y = oy - 4f * 155f * t * (1f - t)
            Offset(x, y)
        }
        actions.drawStroke(stroke(pts, BLUE, 4f))
        actions.drawStroke(arrow(Offset(ox, oy), Offset(ox + 95f, oy - 75f), RED, 3f))
        actions.drawText("u = ${formatNum(velocityMs)} m/s, θ = ${formatNum(angleDeg)}°", Offset(ox + 65f, oy - 105f), RED, 14f, true)
        actions.drawText("H max", Offset(cx - 25f, cy - 90f), PURPLE, 14f, true)
        actions.drawText("Range R", Offset(cx - 35f, oy + 12f), GREEN, 14f, true)
    }

    fun drawWaveDiagram(actions: AgentActions, amplitude: Float, wavelength: Float, cx: Float, cy: Float) {
        val ox = cx - 230f
        actions.drawStroke(arrow(Offset(ox, cy), Offset(cx + 240f, cy), GRAY, 2.5f))
        actions.drawStroke(arrow(Offset(ox, cy + 110f), Offset(ox, cy - 110f), GRAY, 2.5f))
        val pts = (0..90).map { i ->
            val x = ox + i * 5f
            val y = cy - 75f * sin(i * 0.17f)
            Offset(x, y)
        }
        actions.drawStroke(stroke(pts, BLUE, 4f))
        actions.drawText("Crest", Offset(ox + 30f, cy - 102f), BLUE, 13f, true)
        actions.drawText("Trough", Offset(ox + 120f, cy + 84f), RED, 13f, true)
        actions.drawText("λ = ${formatNum(wavelength)}", Offset(ox + 95f, cy - 120f), PURPLE, 14f, true)
        actions.drawText("A = ${formatNum(amplitude)}", Offset(ox + 10f, cy - 42f), GREEN, 14f, true)
    }

    fun drawMagneticField(actions: AgentActions, cx: Float, cy: Float) {
        actions.drawStroke(stroke(rectPts(cx - 110f, cy - 30f, 110f, 60f), RED, 4f))
        actions.drawStroke(stroke(rectPts(cx, cy - 30f, 110f, 60f), BLUE, 4f))
        actions.drawText("N", Offset(cx - 65f, cy - 12f), RED, 20f, true)
        actions.drawText("S", Offset(cx + 48f, cy - 12f), BLUE, 20f, true)
        listOf(-70f, -120f, 70f, 120f).forEach { arcH ->
            val pts = (0..24).map { i ->
                val t = i / 24f
                val x = (cx - 110f) + t * 220f
                val y = cy + arcH * sin(PI * t).toFloat()
                Offset(x, y)
            }
            actions.drawStroke(stroke(pts, GREEN, 2.5f, dashed = true))
        }
        actions.drawText("Magnetic Field Lines (N → S)", Offset(cx - 110f, cy + 138f), INK, 14f, true)
    }

    fun drawPrismDispersion(actions: AgentActions, cx: Float, cy: Float) {
        val A = Offset(cx, cy - 105f)
        val B = Offset(cx - 105f, cy + 90f)
        val C = Offset(cx + 105f, cy + 90f)
        actions.drawStroke(stroke(listOf(A, B, C, A), CYAN, 4f))
        actions.drawStroke(arrow(Offset(cx - 220f, cy + 35f), Offset(cx - 55f, cy - 5f), INK, 3.5f))
        actions.drawText("White Light", Offset(cx - 225f, cy - 2f), INK, 13f, true)
        val colors = listOf(RED, ORANGE, Color(0xFFEAB308), GREEN, BLUE, PURPLE)
        colors.forEachIndexed { idx, col ->
            actions.drawStroke(arrow(Offset(cx + 48f, cy - 5f + idx * 5f), Offset(cx + 215f, cy - 45f + idx * 22f), col, 3f))
        }
        actions.drawText("VIBGYOR Spectrum", Offset(cx + 95f, cy + 96f), PURPLE, 14f, true)
    }

    // ==================== 3. BIOLOGY & CHEMISTRY DIAGRAMS ====================

    fun drawPlantCell(actions: AgentActions, cx: Float, cy: Float) {
        // Outer hexagonal cell wall + inner membrane
        val outer = (0..6).map { i ->
            val a = (PI / 6.0 + 2.0 * PI * i / 6.0).toFloat()
            Offset(cx + 175f * cos(a), cy + 145f * sin(a))
        }
        val inner = (0..6).map { i ->
            val a = (PI / 6.0 + 2.0 * PI * i / 6.0).toFloat()
            Offset(cx + 158f * cos(a), cy + 128f * sin(a))
        }
        actions.drawStroke(stroke(outer, GREEN, 5f))
        actions.drawStroke(stroke(inner, Color(0xFF84CC16), 3f))
        // Large Central Vacuole
        actions.drawStroke(stroke(ovalPts(cx - 22f, cy + 10f, 68f, 55f), CYAN, 3.5f))
        actions.drawText("Vacuole", Offset(cx - 52f, cy), CYAN, 13f, true)
        // Nucleus
        actions.drawStroke(stroke(circlePts(cx + 76f, cy - 35f, 34f), PURPLE, 3.5f))
        actions.drawStroke(stroke(circlePts(cx + 76f, cy - 35f, 10f), PURPLE, 3f))
        actions.drawText("Nucleus", Offset(cx + 185f, cy - 58f), PURPLE, 14f, true)
        // Chloroplasts
        actions.drawStroke(stroke(ovalPts(cx - 95f, cy - 45f, 24f, 12f), GREEN, 3.5f))
        actions.drawStroke(stroke(ovalPts(cx + 55f, cy + 68f, 24f, 12f), GREEN, 3.5f))
        actions.drawText("Chloroplast", Offset(cx - 255f, cy - 60f), GREEN, 14f, true)
        // Mitochondria
        actions.drawStroke(stroke(ovalPts(cx - 88f, cy + 65f, 22f, 11f), ORANGE, 3.5f))
        actions.drawText("Mitochondria", Offset(cx - 260f, cy + 65f), ORANGE, 14f, true)
        actions.drawText("Cell Wall", Offset(cx + 185f, cy + 40f), GREEN, 14f, true)
        actions.drawText("PLANT CELL", Offset(cx - 58f, cy - 178f), GREEN, 17f, true)
    }

    fun drawAnimalCell(actions: AgentActions, cx: Float, cy: Float) {
        actions.drawStroke(stroke(ovalPts(cx, cy, 165f, 125f), BLUE, 4.5f))
        actions.drawStroke(stroke(circlePts(cx, cy - 8f, 40f), PURPLE, 4f))
        actions.drawStroke(stroke(circlePts(cx, cy - 8f, 12f), PURPLE, 3f))
        actions.drawStroke(stroke(ovalPts(cx - 92f, cy - 28f, 24f, 12f), ORANGE, 3.5f))
        actions.drawStroke(stroke(ovalPts(cx + 88f, cy + 32f, 24f, 12f), ORANGE, 3.5f))
        actions.drawStroke(stroke(circlePts(cx - 65f, cy + 58f, 14f), CYAN, 3f))
        actions.drawText("ANIMAL CELL", Offset(cx - 62f, cy - 160f), BLUE, 17f, true)
        actions.drawText("Plasma Membrane", Offset(cx + 165f, cy - 55f), BLUE, 13f, true)
        actions.drawText("Nucleus", Offset(cx + 165f, cy - 10f), PURPLE, 14f, true)
        actions.drawText("Mitochondria", Offset(cx - 255f, cy - 35f), ORANGE, 14f, true)
        actions.drawText("Lysosome", Offset(cx - 230f, cy + 55f), CYAN, 14f, true)
    }

    fun drawHumanHeart(actions: AgentActions, cx: Float, cy: Float) {
        // Simplified anatomical 4-chamber heart outline + septum + vessels
        val outline = listOf(
            Offset(cx, cy - 75f), Offset(cx + 85f, cy - 95f), Offset(cx + 115f, cy - 15f),
            Offset(cx + 75f, cy + 85f), Offset(cx + 10f, cy + 135f),
            Offset(cx - 70f, cy + 75f), Offset(cx - 105f, cy - 15f),
            Offset(cx - 75f, cy - 92f), Offset(cx, cy - 75f)
        )
        actions.drawStroke(stroke(outline, RED, 4.5f))
        // Septum & horizontal valve line
        actions.drawStroke(stroke(listOf(Offset(cx, cy - 75f), Offset(cx + 8f, cy + 130f)), INK, 3.5f))
        actions.drawStroke(stroke(listOf(Offset(cx - 98f, cy - 10f), Offset(cx + 108f, cy - 10f)), INK, 3f, dashed = true))
        // Aorta & Vena Cava
        actions.drawStroke(arrow(Offset(cx + 15f, cy - 78f), Offset(cx + 25f, cy - 145f), RED, 4f))
        actions.drawStroke(arrow(Offset(cx - 55f, cy - 140f), Offset(cx - 50f, cy - 85f), BLUE, 4f))
        actions.drawText("HUMAN HEART", Offset(cx - 65f, cy + 148f), RED, 16f, true)
        actions.drawText("RA", Offset(cx - 65f, cy - 52f), BLUE, 16f, true)
        actions.drawText("RV", Offset(cx - 55f, cy + 35f), BLUE, 16f, true)
        actions.drawText("LA", Offset(cx + 42f, cy - 52f), RED, 16f, true)
        actions.drawText("LV", Offset(cx + 38f, cy + 35f), RED, 16f, true)
        actions.drawText("Aorta", Offset(cx + 35f, cy - 152f), RED, 14f, true)
        actions.drawText("Vena Cava", Offset(cx - 145f, cy - 148f), BLUE, 14f, true)
    }

    fun drawNeuron(actions: AgentActions, cx: Float, cy: Float) {
        val sx = cx - 120f
        // Soma + Nucleus
        actions.drawStroke(stroke(circlePts(sx, cy, 42f), PURPLE, 4f))
        actions.drawStroke(stroke(circlePts(sx, cy, 15f), BLUE, 3.5f))
        // Dendrites
        listOf(-50f, -20f, 20f, 50f).forEach { dy ->
            actions.drawStroke(stroke(listOf(Offset(sx - 36f, cy + dy * 0.4f), Offset(sx - 92f, cy + dy)), PURPLE, 3f))
        }
        // Axon + Myelin Sheath boxes
        actions.drawStroke(stroke(listOf(Offset(sx + 42f, cy), Offset(cx + 165f, cy)), INK, 4f))
        for (i in 0..2) {
            val mx = sx + 60f + i * 74f
            actions.drawStroke(stroke(rectPts(mx, cy - 14f, 56f, 28f), CYAN, 3f))
        }
        // Axon Terminals
        listOf(-36f, 0f, 36f).forEach { dy ->
            actions.drawStroke(arrow(Offset(cx + 165f, cy), Offset(cx + 225f, cy + dy), ORANGE, 3f))
        }
        actions.drawText("NEURON", Offset(cx - 40f, cy - 110f), PURPLE, 17f, true)
        actions.drawText("Dendrites", Offset(sx - 135f, cy - 76f), PURPLE, 13f, true)
        actions.drawText("Cell Body", Offset(sx - 34f, cy + 52f), BLUE, 13f, true)
        actions.drawText("Myelin Sheath", Offset(cx - 15f, cy - 44f), CYAN, 13f, true)
        actions.drawText("Axon Terminals", Offset(cx + 160f, cy + 54f), ORANGE, 13f, true)
    }

    fun drawFlowerParts(actions: AgentActions, cx: Float, cy: Float) {
        // Stem + Receptacle + Ovary
        actions.drawStroke(stroke(listOf(Offset(cx, cy + 55f), Offset(cx, cy + 160f)), GREEN, 5f))
        actions.drawStroke(stroke(ovalPts(cx, cy + 25f, 32f, 38f), GREEN, 3.5f)) // Ovary
        actions.drawStroke(stroke(listOf(Offset(cx - 8f, cy - 12f), Offset(cx - 8f, cy - 80f), Offset(cx + 8f, cy - 80f), Offset(cx + 8f, cy - 12f)), GREEN, 3f))
        // Petals
        actions.drawStroke(stroke(ovalPts(cx - 65f, cy - 25f, 45f, 28f), Color(0xFFEC4899), 3.5f))
        actions.drawStroke(stroke(ovalPts(cx + 65f, cy - 25f, 45f, 28f), Color(0xFFEC4899), 3.5f))
        // Stamens
        actions.drawStroke(stroke(listOf(Offset(cx - 22f, cy + 10f), Offset(cx - 48f, cy - 58f)), ORANGE, 3f))
        actions.drawStroke(stroke(ovalPts(cx - 48f, cy - 64f, 12f, 6f), ORANGE, 3f))
        actions.drawStroke(stroke(listOf(Offset(cx + 22f, cy + 10f), Offset(cx + 48f, cy - 58f)), ORANGE, 3f))
        actions.drawStroke(stroke(ovalPts(cx + 48f, cy - 64f, 12f, 6f), ORANGE, 3f))
        actions.drawText("Stigma & Style", Offset(cx - 45f, cy - 115f), GREEN, 14f, true)
        actions.drawText("Anther", Offset(cx + 65f, cy - 78f), ORANGE, 14f, true)
        actions.drawText("Petal", Offset(cx - 145f, cy - 35f), Color(0xFFEC4899), 14f, true)
        actions.drawText("Ovary", Offset(cx + 45f, cy + 25f), GREEN, 14f, true)
    }

    fun drawDnaHelix(actions: AgentActions, cx: Float, cy: Float) {
        val ptsA = (0..50).map { i ->
            val y = cy - 140f + i * 5.6f
            val x = cx + 58f * sin(i * 0.22f)
            Offset(x, y)
        }
        val ptsB = (0..50).map { i ->
            val y = cy - 140f + i * 5.6f
            val x = cx - 58f * sin(i * 0.22f)
            Offset(x, y)
        }
        actions.drawStroke(stroke(ptsA, BLUE, 4f))
        actions.drawStroke(stroke(ptsB, RED, 4f))
        for (i in 4..46 step 5) {
            val y = cy - 140f + i * 5.6f
            val dx = 54f * sin(i * 0.22f)
            actions.drawStroke(stroke(listOf(Offset(cx - dx, y), Offset(cx + dx, y)), GREEN, 3f))
        }
        actions.drawText("DNA Double Helix", Offset(cx - 72f, cy - 175f), BLUE, 16f, true)
        actions.drawText("A — T / G — C Base Pairs", Offset(cx + 75f, cy), GREEN, 13f, true)
    }

    fun drawBohrAtom(actions: AgentActions, symbol: String, atomicNumber: Int, cx: Float, cy: Float) {
        val z = atomicNumber.coerceIn(1, 18)
        actions.drawStroke(stroke(circlePts(cx, cy, 24f), RED, 4f))
        actions.drawText(symbol.ifBlank { "Atom" }, Offset(cx - 14f, cy - 11f), RED, 15f, true)
        val shells = listOf(2, 8, 8)
        var rem = z
        shells.forEachIndexed { sIdx, cap ->
            if (rem <= 0) return@forEachIndexed
            val inShell = min(rem, cap)
            rem -= inShell
            val r = 64f + sIdx * 48f
            actions.drawStroke(stroke(circlePts(cx, cy, r), BLUE, 2.5f))
            for (e in 0 until inShell) {
                val a = (2.0 * PI * e / inShell).toFloat()
                val ex = cx + r * cos(a)
                val ey = cy + r * sin(a)
                actions.drawStroke(stroke(circlePts(ex, ey, 6f, 10), CYAN, 4f))
            }
        }
        actions.drawText("Bohr Model (Z = $z)", Offset(cx - 75f, cy + 172f), INK, 15f, true)
    }

    fun drawPhotosynthesis(actions: AgentActions, cx: Float, cy: Float) {
        actions.drawStroke(stroke(circlePts(cx - 175f, cy - 105f, 32f), ORANGE, 4f))
        actions.drawText("Sunlight", Offset(cx - 210f, cy - 155f), ORANGE, 14f, true)
        actions.drawStroke(arrow(Offset(cx - 140f, cy - 85f), Offset(cx - 45f, cy - 25f), ORANGE, 3f))
        actions.drawStroke(stroke(ovalPts(cx, cy, 95f, 52f), GREEN, 4.5f))
        actions.drawText("Chloroplast Leaf", Offset(cx - 64f, cy - 10f), GREEN, 14f, true)
        actions.drawStroke(arrow(Offset(cx - 190f, cy + 25f), Offset(cx - 98f, cy + 10f), GRAY, 3f))
        actions.drawText("CO₂ + H₂O", Offset(cx - 245f, cy + 32f), BLUE, 14f, true)
        actions.drawStroke(arrow(Offset(cx + 98f, cy), Offset(cx + 205f, cy), RED, 3f))
        actions.drawText("Glucose + O₂", Offset(cx + 125f, cy - 32f), RED, 15f, true)
    }

    fun drawWaterCycle(actions: AgentActions, cx: Float, cy: Float) {
        actions.drawStroke(stroke(rectPts(cx - 220f, cy + 85f, 440f, 40f), BLUE, 3.5f))
        actions.drawText("Ocean / Water Body", Offset(cx - 75f, cy + 94f), BLUE, 14f, true)
        actions.drawStroke(stroke(circlePts(cx - 170f, cy - 110f, 28f), ORANGE, 4f))
        actions.drawStroke(arrow(Offset(cx - 120f, cy + 80f), Offset(cx - 100f, cy - 40f), CYAN, 3f))
        actions.drawText("Evaporation", Offset(cx - 195f, cy + 15f), CYAN, 14f, true)
        actions.drawStroke(stroke(ovalPts(cx + 25f, cy - 85f, 95f, 38f), GRAY, 4f))
        actions.drawText("Condensation (Clouds)", Offset(cx - 50f, cy - 95f), INK, 14f, true)
        actions.drawStroke(arrow(Offset(cx + 115f, cy - 45f), Offset(cx + 135f, cy + 80f), BLUE, 3f))
        actions.drawText("Precipitation (Rain)", Offset(cx + 145f, cy + 10f), BLUE, 14f, true)
    }

    fun drawHumanEye(actions: AgentActions, cx: Float, cy: Float) {
        actions.drawStroke(stroke(circlePts(cx, cy, 115f), BLUE, 4f))
        actions.drawStroke(stroke(ovalPts(cx - 75f, cy, 18f, 48f), CYAN, 3.5f))
        actions.drawText("Cornea & Lens", Offset(cx - 210f, cy - 75f), CYAN, 14f, true)
        actions.drawStroke(stroke(arcPts(cx, cy, 102f, -65f, 130f), RED, 4f))
        actions.drawText("Retina", Offset(cx + 125f, cy - 25f), RED, 14f, true)
        actions.drawStroke(stroke(listOf(Offset(cx + 112f, cy - 12f), Offset(cx + 195f, cy - 12f)), ORANGE, 4f))
        actions.drawStroke(stroke(listOf(Offset(cx + 112f, cy + 12f), Offset(cx + 195f, cy + 12f)), ORANGE, 4f))
        actions.drawText("Optic Nerve", Offset(cx + 135f, cy + 22f), ORANGE, 14f, true)
    }

    fun drawPhScale(actions: AgentActions, cx: Float, cy: Float) {
        val sx = cx - 280f
        val segW = 40f
        val cols = listOf(
            Color(0xFFDC2626), Color(0xFFEA580C), Color(0xFFF59E0B), Color(0xFFEAB308),
            Color(0xFF84CC16), Color(0xFF22C55E), Color(0xFF10B981), Color(0xFF16A34A),
            Color(0xFF06B6D4), Color(0xFF0EA5E9), Color(0xFF2563EB), Color(0xFF4F46E5),
            Color(0xFF7C3AED), Color(0xFF9333EA), Color(0xFF6B21A8)
        )
        for (p in 0..14) {
            val x = sx + p * segW
            actions.drawStroke(stroke(rectPts(x, cy - 25f, segW, 50f), cols[p], 3.5f))
            actions.drawText("$p", Offset(x + 12f, cy + 32f), cols[p], 13f, true)
        }
        actions.drawText("Acidic (0–6)", Offset(sx + 20f, cy - 55f), RED, 15f, true)
        actions.drawText("Neutral (7)", Offset(cx - 38f, cy - 55f), GREEN, 15f, true)
        actions.drawText("Basic (8–14)", Offset(cx + 145f, cy - 55f), PURPLE, 15f, true)
    }

    fun drawFoodChain(actions: AgentActions, items: List<String>, cx: Float, cy: Float) {
        val nodes = if (items.isNotEmpty()) items.take(5) else listOf("Grass", "Grasshopper", "Frog", "Snake", "Eagle")
        val step = 195f
        val startX = cx - ((nodes.size - 1) * step) / 2f
        nodes.forEachIndexed { idx, label ->
            val x = startX + idx * step
            actions.drawText(label, Offset(x - 45f, cy - 16f), INK, 15f, true, Color(0xFFDCFCE7))
            if (idx < nodes.lastIndex) {
                actions.drawStroke(arrow(Offset(x + 48f, cy), Offset(x + step - 52f, cy), GREEN, 3.5f))
            }
        }
    }


    fun drawGeometryProofDiagram(
        actions: AgentActions,
        figureType: String,
        title: String,
        labelsRaw: String,
        cx: Float,
        cy: Float
    ) {
        val fig = figureType.lowercase()
        val customLabels = labelsRaw.split(",", " ").map { it.trim() }.filter { it.isNotEmpty() }
        if (title.isNotBlank()) {
            actions.drawText(title, Offset(cx - 170f, cy - 175f), BLUE, 18f, true)
        }

        when {
            fig.contains("altitude") || fig.contains("congruent") && (fig.contains("abe") || fig.contains("acf") || labelsRaw.contains("E", true)) -> {
                // ΔABC with equal altitudes BE ⊥ AC and CF ⊥ AB, plus shaded ΔABE & ΔACF accents
                val vA = Offset(cx, cy - 125f)
                val vB = Offset(cx - 135f, cy + 115f)
                val vC = Offset(cx + 135f, cy + 115f)

                // Compute foot of perpendicular E from B onto AC, and F from C onto AB
                fun projectOnto(p: Offset, a: Offset, b: Offset): Offset {
                    val ab = b - a
                    val t = ((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / (ab.x * ab.x + ab.y * ab.y).coerceAtLeast(1f)
                    return Offset(a.x + ab.x * t, a.y + ab.y * t)
                }
                val vE = projectOnto(vB, vA, vC)
                val vF = projectOnto(vC, vA, vB)

                // Soft translucent shading inside ΔABE (sky blue) and ΔACF (purple)
                for (k in 1..6) {
                    val f = k / 7f
                    val p1 = Offset(vA.x + (vB.x - vA.x) * f, vA.y + (vB.y - vA.y) * f)
                    val p2 = Offset(vA.x + (vE.x - vA.x) * f, vA.y + (vE.y - vA.y) * f)
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(p1, p2), Color(0xFF38BDF8), 5f, opacity = 0.22f))
                    val q1 = Offset(vA.x + (vC.x - vA.x) * f, vA.y + (vC.y - vA.y) * f)
                    val q2 = Offset(vA.x + (vF.x - vA.x) * f, vA.y + (vF.y - vA.y) * f)
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(q1, q2), Color(0xFFA855F7), 5f, opacity = 0.22f))
                }

                // Main triangle ΔABC
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(vA, vB, vC, vA), INK, 4.2f, isGeometric = true))
                // Altitudes BE (blue) and CF (red/orange)
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(vB, vE), BLUE, 3.6f, isGeometric = true))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(vC, vF), RED, 3.6f, isGeometric = true))

                // Right-angle square markers at E and F
                fun drawRightAngleMark(foot: Offset, towardVertex: Offset, alongSide: Offset, col: Color) {
                    val u = (towardVertex - foot).let { d -> val l = hypot(d.x, d.y).coerceAtLeast(1f); Offset(d.x / l * 15f, d.y / l * 15f) }
                    val v = (alongSide - foot).let { d -> val l = hypot(d.x, d.y).coerceAtLeast(1f); Offset(d.x / l * 15f, d.y / l * 15f) }
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(foot + u, foot + u + v, foot + v), col, 2.5f, isGeometric = true))
                }
                drawRightAngleMark(vE, vB, vA, BLUE)
                drawRightAngleMark(vF, vC, vA, RED)

                // Equal tick marks on BE and CF
                fun drawEqualTick(a: Offset, b: Offset, col: Color) {
                    val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
                    val dir = b - a
                    val len = hypot(dir.x, dir.y).coerceAtLeast(1f)
                    val perp = Offset(-dir.y / len * 8f, dir.x / len * 8f)
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(mid - perp, mid + perp), col, 2.6f, isGeometric = true))
                }
                drawEqualTick(vB, vE, GREEN)
                drawEqualTick(vC, vF, GREEN)

                // Vertex labels
                val lA = customLabels.getOrNull(0) ?: "A"
                val lB = customLabels.getOrNull(1) ?: "B"
                val lC = customLabels.getOrNull(2) ?: "C"
                val lE = customLabels.getOrNull(3) ?: "E"
                val lF = customLabels.getOrNull(4) ?: "F"
                actions.drawText(lA, Offset(vA.x - 8f, vA.y - 32f), INK, 17f, true)
                actions.drawText(lB, Offset(vB.x - 24f, vB.y + 6f), INK, 17f, true)
                actions.drawText(lC, Offset(vC.x + 12f, vC.y + 6f), INK, 17f, true)
                actions.drawText(lE, Offset(vE.x + 12f, vE.y - 12f), BLUE, 16f, true)
                actions.drawText(lF, Offset(vF.x - 26f, vF.y - 12f), RED, 16f, true)
                actions.drawText("BE = CF (Altitudes, 90°)", Offset(cx - 100f, cy + 136f), GREEN, 14f, true)
            }

            fig.contains("circle") || fig.contains("tangent") || fig.contains("chord") -> {
                val r = 105f
                val center = Offset(cx, cy)
                val circlePts = (0..48).map { i ->
                    val a = i * 2.0 * PI / 48.0
                    Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
                }
                // Soft circle shading
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(cx - r * 0.65f, cy), Offset(cx + r * 0.65f, cy)), Color(0xFF38BDF8), r * 1.1f, opacity = 0.14f))
                actions.drawStroke(BoardStroke(System.nanoTime(), circlePts, BLUE, 4f, isGeometric = true))
                val ptP = Offset(cx, cy + r)
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(center, ptP), RED, 3f, isGeometric = true))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(cx - 170f, ptP.y), Offset(cx + 170f, ptP.y)), PURPLE, 3.6f, isGeometric = true))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(cx, ptP.y - 16f), Offset(cx + 16f, ptP.y - 16f), Offset(cx + 16f, ptP.y)), RED, 2.5f))
                actions.drawText("O", Offset(cx - 8f, cy - 26f), INK, 16f, true)
                actions.drawText("P", Offset(cx - 6f, ptP.y + 8f), PURPLE, 16f, true)
                actions.drawText("OP ⊥ Tangent (90°)", Offset(cx - 85f, ptP.y + 34f), RED, 14f, true)
            }

            fig.contains("quad") || fig.contains("parallel") -> {
                val pA = Offset(cx - 95f, cy - 85f)
                val pB = Offset(cx + 125f, cy - 85f)
                val pC = Offset(cx + 85f, cy + 85f)
                val pD = Offset(cx - 135f, cy + 85f)
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(pA, pB, pC, pD, pA), BLUE, 4f, isGeometric = true))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(pA, pC), PURPLE, 2.6f, dashed = true))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(pB, pD), TEAL, 2.6f, dashed = true))
                actions.drawText("A", Offset(pA.x - 18f, pA.y - 24f), INK, 16f, true)
                actions.drawText("B", Offset(pB.x + 8f, pB.y - 24f), INK, 16f, true)
                actions.drawText("C", Offset(pC.x + 10f, pC.y + 6f), INK, 16f, true)
                actions.drawText("D", Offset(pD.x - 22f, pD.y + 6f), INK, 16f, true)
            }

            else -> {
                // General labeled congruent triangles ΔABC & ΔPQR
                val a1 = Offset(cx - 125f, cy - 80f); val b1 = Offset(cx - 195f, cy + 85f); val c1 = Offset(cx - 45f, cy + 85f)
                val a2 = Offset(cx + 105f, cy - 80f); val b2 = Offset(cx + 35f, cy + 85f); val c2 = Offset(cx + 185f, cy + 85f)
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(a1, b1, c1, a1), BLUE, 3.8f, isGeometric = true))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(a2, b2, c2, a2), PURPLE, 3.8f, isGeometric = true))
                actions.drawText("A", Offset(a1.x - 6f, a1.y - 26f), BLUE, 16f, true)
                actions.drawText("B", Offset(b1.x - 18f, b1.y + 6f), BLUE, 16f, true)
                actions.drawText("C", Offset(c1.x + 6f, c1.y + 6f), BLUE, 16f, true)
                actions.drawText("P", Offset(a2.x - 6f, a2.y - 26f), PURPLE, 16f, true)
                actions.drawText("Q", Offset(b2.x - 18f, b2.y + 6f), PURPLE, 16f, true)
                actions.drawText("R", Offset(c2.x + 6f, c2.y + 6f), PURPLE, 16f, true)
                actions.drawText("≅", Offset(cx - 14f, cy), GREEN, 24f, true)
            }
        }
    }

    private fun formatNum(v: Float): String {
        return if (abs(v - v.toInt()) < 0.01f) v.toInt().toString() else String.format("%.2f", v).trimEnd('0').trimEnd('.')
    }
}
