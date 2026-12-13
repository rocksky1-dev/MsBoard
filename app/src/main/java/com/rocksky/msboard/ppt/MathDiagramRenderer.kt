package com.rocksky.msboard.ppt

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Renders crisp, textbook-grade labeled mathematical geometry diagrams for tpl_06_math_workspace.
 */
object MathDiagramRenderer {

    fun isMathDiagramQuery(query: String, questionText: String = ""): Boolean {
        val q = "$query $questionText".lowercase()
        val keywords = listOf(
            "circle", "radius", "diameter", "circumference", "trijya", "vritt", "paridhi", "kshetrafal",
            "triangle", "tribhuj", "right triangle", "hypotenuse", "trigonometry", "sin", "cos", "tan", "pythagoras",
            "rectangle", "aayat", "square", "varg", "parallelogram", "trapezium", "rhombus",
            "cylinder", "belan", "cone", "shanku", "sphere", "gola", "hemisphere", "cube", "cuboid", "ghan", "ghanabh",
            "sector", "semicircle", "chord", "tangent", "angle", "kon", "axis", "coordinate", "graph", "line", "parabola"
        )
        return keywords.any { q.contains(it) }
    }

    private fun extractMeasure(text: String, keys: List<String>): String? {
        for (k in keys) {
            val r = Regex("""\b$k\s*(?:=|is|hai|:)?\s*(\d+(?:\.\d+)?\s*(?:cm|m|mm|km|units?|°)?)""", RegexOption.IGNORE_CASE)
            val m = r.find(text)
            if (m != null) return m.groupValues[1].trim()
        }
        return null
    }

    fun renderDiagramBitmap(query: String, questionText: String = "", sizePx: Int = 520): Bitmap {
        val w = sizePx
        val h = (sizePx * 0.72f).toInt().coerceAtLeast(320)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x332563EB
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1D4ED8.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0284C7.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
            pathEffect = DashPathEffect(floatArrayOf(12f, 9f), 0f)
        }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFDC2626.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF0F172A.toInt()
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1D4ED8.toInt()
            textSize = 23f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val combined = "$query $questionText".lowercase()
        val cx = w * 0.5f
        val cy = h * 0.52f
        val rVal = extractMeasure(combined, listOf("radius", "trijya", "r"))
        val dVal = extractMeasure(combined, listOf("diameter", "vyas", "d"))
        val hVal = extractMeasure(combined, listOf("height", "unchai", "h"))
        val lVal = extractMeasure(combined, listOf("length", "lambai", "l"))
        val bVal = extractMeasure(combined, listOf("breadth", "width", "base", "chaudai", "aadhar", "b"))
        val aVal = extractMeasure(combined, listOf("side", "bhuja", "edge", "a"))

        when {
            combined.contains("cylinder") || combined.contains("belan") -> {
                val rx = w * 0.22f
                val ry = h * 0.09f
                val topY = h * 0.22f
                val botY = h * 0.78f
                val body = RectF(cx - rx, topY, cx + rx, botY)
                canvas.drawRect(body, fillPaint)
                canvas.drawOval(RectF(cx - rx, topY - ry, cx + rx, topY + ry), fillPaint)
                canvas.drawOval(RectF(cx - rx, botY - ry, cx + rx, botY + ry), fillPaint)
                canvas.drawOval(RectF(cx - rx, topY - ry, cx + rx, topY + ry), strokePaint)
                canvas.drawLine(cx - rx, topY, cx - rx, botY, strokePaint)
                canvas.drawLine(cx + rx, topY, cx + rx, botY, strokePaint)
                canvas.drawArc(RectF(cx - rx, botY - ry, cx + rx, botY + ry), 0f, 180f, false, strokePaint)
                canvas.drawArc(RectF(cx - rx, botY - ry, cx + rx, botY + ry), 180f, 180f, false, dashPaint)
                // Radius & height lines
                canvas.drawLine(cx, topY, cx + rx, topY, accentPaint)
                canvas.drawCircle(cx, topY, 5f, dotPaint)
                canvas.drawLine(cx + rx + 26f, topY, cx + rx + 26f, botY, dashPaint)
                canvas.drawText(if (rVal != null) "r = $rVal" else "r", cx + rx * 0.5f, topY - ry - 10f, subLabelPaint)
                canvas.drawText(if (hVal != null) "h = $hVal" else "h", cx + rx + 62f, cy, subLabelPaint)
            }
            combined.contains("cone") || combined.contains("shanku") -> {
                val rx = w * 0.24f
                val ry = h * 0.09f
                val apexY = h * 0.16f
                val baseY = h * 0.78f
                val p = Path().apply {
                    moveTo(cx, apexY); lineTo(cx - rx, baseY); lineTo(cx + rx, baseY); close()
                }
                canvas.drawPath(p, fillPaint)
                canvas.drawOval(RectF(cx - rx, baseY - ry, cx + rx, baseY + ry), fillPaint)
                canvas.drawLine(cx, apexY, cx - rx, baseY, strokePaint)
                canvas.drawLine(cx, apexY, cx + rx, baseY, strokePaint)
                canvas.drawArc(RectF(cx - rx, baseY - ry, cx + rx, baseY + ry), 0f, 180f, false, strokePaint)
                canvas.drawArc(RectF(cx - rx, baseY - ry, cx + rx, baseY + ry), 180f, 180f, false, dashPaint)
                canvas.drawLine(cx, apexY, cx, baseY, dashPaint)
                canvas.drawLine(cx, baseY, cx + rx, baseY, accentPaint)
                canvas.drawCircle(cx, baseY, 5f, dotPaint)
                canvas.drawText(if (hVal != null) "h = $hVal" else "h", cx - 32f, cy, subLabelPaint)
                canvas.drawText(if (rVal != null) "r = $rVal" else "r", cx + rx * 0.5f, baseY + ry + 26f, subLabelPaint)
            }
            combined.contains("sphere") || combined.contains("gola") -> {
                val r = min(w, h) * 0.34f
                canvas.drawCircle(cx, cy, r, fillPaint)
                canvas.drawCircle(cx, cy, r, strokePaint)
                canvas.drawArc(RectF(cx - r, cy - r * 0.32f, cx + r, cy + r * 0.32f), 0f, 180f, false, strokePaint)
                canvas.drawArc(RectF(cx - r, cy - r * 0.32f, cx + r, cy + r * 0.32f), 180f, 180f, false, dashPaint)
                canvas.drawLine(cx, cy, cx + r, cy, accentPaint)
                canvas.drawCircle(cx, cy, 5.5f, dotPaint)
                canvas.drawText("O", cx - 18f, cy + 8f, labelPaint)
                canvas.drawText(if (rVal != null) "r = $rVal" else "r", cx + r * 0.5f, cy - 12f, subLabelPaint)
            }
            combined.contains("cube") || combined.contains("cuboid") || combined.contains("ghan") -> {
                val bw = w * 0.36f
                val bh = h * 0.40f
                val dx = w * 0.11f
                val dy = h * 0.11f
                val fx = cx - bw * 0.55f
                val fy = cy - bh * 0.35f
                canvas.drawRect(fx, fy, fx + bw, fy + bh, fillPaint)
                canvas.drawRect(fx, fy, fx + bw, fy + bh, strokePaint)
                val back = Path().apply {
                    moveTo(fx, fy); lineTo(fx + dx, fy - dy)
                    lineTo(fx + bw + dx, fy - dy); lineTo(fx + bw + dx, fy + bh - dy)
                    lineTo(fx + bw, fy + bh)
                }
                canvas.drawPath(back, strokePaint)
                canvas.drawLine(fx + bw, fy, fx + bw + dx, fy - dy, strokePaint)
                canvas.drawLine(fx, fy + bh, fx + dx, fy + bh - dy, dashPaint)
                canvas.drawLine(fx + dx, fy - dy, fx + dx, fy + bh - dy, dashPaint)
                canvas.drawLine(fx + dx, fy + bh - dy, fx + bw + dx, fy + bh - dy, dashPaint)
                canvas.drawText(if (lVal != null) "l = $lVal" else if (aVal != null) "a = $aVal" else "l", fx + bw * 0.5f, fy + bh + 28f, subLabelPaint)
                canvas.drawText(if (hVal != null) "h = $hVal" else "h", fx + bw + dx + 32f, fy + bh * 0.5f - dy, subLabelPaint)
            }
            combined.contains("right") || combined.contains("pythagoras") || combined.contains("trigon") || combined.contains("sin") || combined.contains("cos") || combined.contains("tan") -> {
                val ax = w * 0.24f; val ay = h * 0.18f
                val bx = w * 0.24f; val by = h * 0.78f
                val cxPt = w * 0.78f; val cyPt = h * 0.78f
                val p = Path().apply { moveTo(ax, ay); lineTo(bx, by); lineTo(cxPt, cyPt); close() }
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
                // 90 deg marker
                val sq = 22f
                canvas.drawLine(bx, by - sq, bx + sq, by - sq, accentPaint)
                canvas.drawLine(bx + sq, by - sq, bx + sq, by, accentPaint)
                canvas.drawText("A", ax - 20f, ay, labelPaint)
                canvas.drawText("B (90°)", bx - 10f, by + 30f, labelPaint)
                canvas.drawText("C", cxPt + 20f, cyPt + 10f, labelPaint)
                canvas.drawText(if (hVal != null) "h = $hVal" else "P", ax - 38f, (ay + by) * 0.5f, subLabelPaint)
                canvas.drawText(if (bVal != null) "b = $bVal" else "B", (bx + cxPt) * 0.5f, by + 30f, subLabelPaint)
                canvas.drawText("H", (ax + cxPt) * 0.5f + 22f, (ay + cyPt) * 0.5f - 10f, subLabelPaint)
            }
            combined.contains("triangle") || combined.contains("tribhuj") -> {
                val ax = cx; val ay = h * 0.17f
                val bx = w * 0.20f; val by = h * 0.78f
                val cxPt = w * 0.80f; val cyPt = h * 0.78f
                val p = Path().apply { moveTo(ax, ay); lineTo(bx, by); lineTo(cxPt, cyPt); close() }
                canvas.drawPath(p, fillPaint)
                canvas.drawPath(p, strokePaint)
                canvas.drawLine(ax, ay, ax, by, dashPaint)
                canvas.drawText("A", ax, ay - 12f, labelPaint)
                canvas.drawText("B", bx - 18f, by + 18f, labelPaint)
                canvas.drawText("C", cxPt + 18f, cyPt + 18f, labelPaint)
                canvas.drawText(if (hVal != null) "h = $hVal" else "h", ax + 26f, (ay + by) * 0.55f, subLabelPaint)
                canvas.drawText(if (bVal != null) "b = $bVal" else "b", cx, by + 30f, subLabelPaint)
            }
            combined.contains("rectangle") || combined.contains("aayat") || combined.contains("square") || combined.contains("varg") -> {
                val isSq = combined.contains("square") || combined.contains("varg")
                val rw = if (isSq) h * 0.52f else w * 0.58f
                val rh = if (isSq) h * 0.52f else h * 0.44f
                val left = cx - rw * 0.5f
                val top = cy - rh * 0.5f
                canvas.drawRect(left, top, left + rw, top + rh, fillPaint)
                canvas.drawRect(left, top, left + rw, top + rh, strokePaint)
                canvas.drawLine(left, top + rh, left + rw, top, dashPaint)
                canvas.drawText("A", left - 18f, top, labelPaint)
                canvas.drawText("B", left + rw + 18f, top, labelPaint)
                canvas.drawText("C", left + rw + 18f, top + rh + 12f, labelPaint)
                canvas.drawText("D", left - 18f, top + rh + 12f, labelPaint)
                val topLbl = if (isSq) (aVal?.let { "a = $it" } ?: "a") else (lVal?.let { "l = $it" } ?: "l")
                val sideLbl = if (isSq) (aVal?.let { "a = $it" } ?: "a") else (bVal?.let { "b = $it" } ?: "b")
                canvas.drawText(topLbl, cx, top - 14f, subLabelPaint)
                canvas.drawText(sideLbl, left + rw + 44f, cy, subLabelPaint)
            }
            combined.contains("sector") -> {
                val r = min(w, h) * 0.36f
                val oval = RectF(cx - r, cy - r, cx + r, cy + r)
                canvas.drawCircle(cx, cy, r, strokePaint)
                canvas.drawArc(oval, -55f, 55f, true, fillPaint)
                canvas.drawLine(cx, cy, cx + r, cy, accentPaint)
                val rad = Math.toRadians(-55.0)
                canvas.drawLine(cx, cy, cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat(), accentPaint)
                canvas.drawCircle(cx, cy, 5.5f, dotPaint)
                canvas.drawText("O", cx - 18f, cy + 8f, labelPaint)
                canvas.drawText(if (rVal != null) "r = $rVal" else "r", cx + r * 0.5f, cy + 26f, subLabelPaint)
            }
            else -> {
                // Default: Crisp Labeled Circle (Center O, Radius r, Diameter d if mentioned)
                val r = min(w, h) * 0.35f
                canvas.drawCircle(cx, cy, r, fillPaint)
                canvas.drawCircle(cx, cy, r, strokePaint)
                if (dVal != null && rVal == null) {
                    canvas.drawLine(cx - r, cy, cx + r, cy, accentPaint)
                    canvas.drawCircle(cx, cy, 5.5f, dotPaint)
                    canvas.drawText("O", cx, cy + 28f, labelPaint)
                    canvas.drawText("d = $dVal", cx, cy - 16f, subLabelPaint)
                } else {
                    canvas.drawLine(cx, cy, cx + r, cy, accentPaint)
                    canvas.drawCircle(cx, cy, 5.5f, dotPaint)
                    canvas.drawText("O", cx - 18f, cy + 8f, labelPaint)
                    canvas.drawText(if (rVal != null) "r = $rVal" else "r", cx + r * 0.5f, cy - 14f, subLabelPaint)
                }
            }
        }
        return bmp
    }
}
