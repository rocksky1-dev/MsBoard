package com.rocksky.msboard.utils

import androidx.compose.ui.geometry.Offset
import com.rocksky.msboard.model.ShapeKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * High-precision geometric + 108-diagram freehand shape recognizer.
 * Distinguishes corners (RDP + turning angles), edge straightness, circularity,
 * and bounding-box fill ratio so rectangles/triangles/polygons never collapse into circles.
 */
object ShapeRecognizer {

    private data class DiagramTemplate(
        val name: String,
        val normalizedPts: List<Offset>,
        val closed: Boolean = false
    )

    fun recognize(raw: List<Offset>): List<Offset> {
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
        if (w < 20f && h < 20f) return raw

        val start = raw.first()
        val end = raw.last()
        val endDist = hypot(end.x - start.x, end.y - start.y)
        val diag = hypot(w, h)
        val tl = Offset(minX, minY)
        val br = Offset(maxX, maxY)

        // 1. Straight Line (with horizontal/vertical 7-degree snap)
        if (endDist > 0.88f * pathLen && pathLen > 28f) {
            val dx = end.x - start.x
            val dy = end.y - start.y
            val angleDeg = abs(atan2(dy, dx) * 180f / PI.toFloat())
            val snappedEnd = when {
                angleDeg < 7f || angleDeg > 173f -> Offset(end.x, start.y)
                abs(angleDeg - 90f) < 7f -> Offset(start.x, end.y)
                else -> end
            }
            return listOf(start, snappedEnd)
        }

        // Resample to 64 evenly spaced points for stable corner & curvature analysis
        val resampled = resample(raw, 64)
        val openRdpPre = rdpSimplify(resampled, max(10f, 0.045f * diag))
        val preCorners = extractSharpCorners(openRdpPre, minAngleDeg = 25f)
        val totalTurnDeg = cumulativeTurnAngleDeg(openRdpPre)

        // Treat as closed if endpoints are near OR user drew >= 3 sides / >= 225 deg of a box/triangle/circle
        val isIncompleteLoop = endDist < max(110f, 0.62f * diag) && (
            totalTurnDeg >= 215f ||
                (preCorners.size >= 2 && isRightAngledSequence(preCorners))
            )
        val isClosed = endDist < max(48f, 0.30f * diag) || isIncompleteLoop

        if (isClosed) {
            // Ensure closed loop for polygon/area metrics
            val loop = resampled + resampled.first()
            val area = abs(shoelaceArea(loop))
            val perim = polylineLength(loop)
            val bboxArea = max(1f, w * h)
            val fillRatio = area / bboxArea
            val circularity = if (perim > 1f) (4f * PI.toFloat() * area) / (perim * perim) else 0f

            // Ramer-Douglas-Peucker simplification with adaptive epsilon
            val eps = max(10f, 0.045f * diag)
            val rdpClosed = rdpSimplify(loop, eps)
            val corners = extractSharpCorners(rdpClosed, minAngleDeg = 22f)
            val aspect = max(w, h) / max(1f, min(w, h))

            // A) Circle vs Ellipse ONLY when corners are absent/soft AND circularity is high
            if (corners.size <= 2 && circularity >= 0.84f && fillRatio in 0.65f..0.86f) {
                return if (aspect < 1.18f) {
                    ShapeUtils.buildShapePoints(ShapeKind.CIRCLE, tl, br)
                } else {
                    ShapeUtils.buildShapePoints(ShapeKind.ELLIPSE, tl, br)
                }
            }

            // B) Triangle (3 corners)
            if (corners.size == 3 || (corners.size == 4 && fillRatio < 0.60f && hasBottomBase(corners, minY, h))) {
                val c3 = if (corners.size == 3) corners else simplifyToN(corners, 3)
                if (hasRightAngle(c3)) {
                    return ShapeUtils.buildShapePoints(ShapeKind.RIGHT_TRIANGLE, tl, br)
                }
                // Check if drawn pointing down vs up
                val topCount = c3.count { it.y < minY + h * 0.45f }
                return if (topCount <= 1) {
                    ShapeUtils.buildShapePoints(ShapeKind.TRIANGLE, tl, br)
                } else {
                    // Inverted triangle preserving exact 3 corners snapped cleanly
                    listOf(
                        Offset(minX, minY),
                        Offset(maxX, minY),
                        Offset((minX + maxX) / 2f, maxY),
                        Offset(minX, minY)
                    )
                }
            }

            // C) 4-Corner Quadrilaterals: Square, Rectangle, Diamond, Parallelogram, Trapezoid
            if (corners.size == 4) {
                if (isDiamondOrientation(corners, minX, minY, w, h) && fillRatio in 0.36f..0.64f) {
                    return ShapeUtils.buildShapePoints(ShapeKind.DIAMOND, tl, br)
                }
                if (isRightAngledQuad(corners)) {
                    return if (aspect < 1.18f) {
                        ShapeUtils.buildShapePoints(ShapeKind.SQUARE, tl, br)
                    } else {
                        ShapeUtils.buildShapePoints(ShapeKind.RECTANGLE, tl, br)
                    }
                }
                // Trapezoid vs Parallelogram
                val topSpan = spanAtBand(corners, minY, minY + h * 0.35f)
                val botSpan = spanAtBand(corners, minY + h * 0.65f, maxY)
                if (abs(topSpan - botSpan) > w * 0.22f) {
                    return ShapeUtils.buildShapePoints(ShapeKind.TRAPEZOID, tl, br)
                }
                return ShapeUtils.buildShapePoints(ShapeKind.PARALLELOGRAM, tl, br)
            }

            // D) 5, 6, 7, 8-sided Polygons & Stars
            when (corners.size) {
                5 -> return ShapeUtils.buildShapePoints(ShapeKind.PENTAGON, tl, br)
                6 -> return ShapeUtils.buildShapePoints(ShapeKind.HEXAGON, tl, br)
                7 -> return ShapeUtils.buildShapePoints(ShapeKind.HEPTAGON, tl, br)
                8 -> {
                    return if (fillRatio < 0.56f) {
                        ShapeUtils.buildShapePoints(ShapeKind.STAR_4, tl, br)
                    } else {
                        ShapeUtils.buildShapePoints(ShapeKind.OCTAGON, tl, br)
                    }
                }
                in 9..11 -> {
                    return if (fillRatio < 0.58f) {
                        ShapeUtils.buildShapePoints(ShapeKind.STAR, tl, br)
                    } else {
                        ShapeUtils.buildShapePoints(ShapeKind.OCTAGON, tl, br)
                    }
                }
                in 12..14 -> {
                    if (fillRatio < 0.58f) {
                        return ShapeUtils.buildShapePoints(ShapeKind.STAR_6, tl, br)
                    }
                }
            }

            // E) Soft-cornered rounded rectangle / circle fallback
            if (circularity >= 0.86f) {
                return if (aspect < 1.18f) {
                    ShapeUtils.buildShapePoints(ShapeKind.CIRCLE, tl, br)
                } else {
                    ShapeUtils.buildShapePoints(ShapeKind.ELLIPSE, tl, br)
                }
            }
            if (fillRatio > 0.78f && corners.size <= 5) {
                return ShapeUtils.buildShapePoints(ShapeKind.ROUNDED_RECT, tl, br)
            }
        }

        // 2. Open shapes & 108-diagram template matcher (arrows, waves, physics/chem/math/flowchart/3D)
        val openRdp = rdpSimplify(resampled, max(10f, 0.04f * diag))
        if (openRdp.size == 2) {
            return listOf(openRdp.first(), openRdp.last())
        }
        // Check Arrow (main shaft + arrowhead kink near end)
        if (openRdp.size in 4..6 && isArrowPattern(openRdp, diag)) {
            return ShapeUtils.buildShapePoints(ShapeKind.ARROW, start, end)
        }

        // Match against 108+ normalized diagram templates
        val bestTemplate = matchDiagramTemplate(resampled, isClosed)
        if (bestTemplate != null) {
            return bestTemplate.normalizedPts.map { np ->
                Offset(minX + np.x * w, minY + np.y * h)
            }
        }

        return raw
    }

    // --- Geometry Helpers ---

    private fun resample(pts: List<Offset>, n: Int): List<Offset> {
        if (pts.size <= 1) return pts
        val total = polylineLength(pts)
        if (total < 1e-3f) return pts
        val step = total / (n - 1)
        val out = ArrayList<Offset>(n)
        out.add(pts.first())
        var acc = 0f
        var prev = pts.first()
        var idx = 1
        while (idx < pts.size) {
            val cur = pts[idx]
            val d = hypot(cur.x - prev.x, cur.y - prev.y)
            if (acc + d >= step) {
                val t = (step - acc) / max(1e-4f, d)
                val nx = prev.x + t * (cur.x - prev.x)
                val ny = prev.y + t * (cur.y - prev.y)
                val np = Offset(nx, ny)
                out.add(np)
                prev = np
                acc = 0f
            } else {
                acc += d
                prev = cur
                idx++
            }
        }
        while (out.size < n) out.add(pts.last())
        return out
    }

    private fun polylineLength(pts: List<Offset>): Float {
        var len = 0f
        for (i in 1 until pts.size) {
            len += hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y)
        }
        return len
    }

    private fun shoelaceArea(pts: List<Offset>): Float {
        if (pts.size < 3) return 0f
        var sum = 0f
        for (i in 0 until pts.size - 1) {
            sum += pts[i].x * pts[i + 1].y - pts[i + 1].x * pts[i].y
        }
        return sum * 0.5f
    }

    private fun rdpSimplify(pts: List<Offset>, eps: Float): List<Offset> {
        if (pts.size < 3) return pts
        var maxDist = 0f
        var index = 0
        val a = pts.first()
        val b = pts.last()
        for (i in 1 until pts.size - 1) {
            val d = pointToSegmentDist(pts[i], a, b)
            if (d > maxDist) {
                maxDist = d
                index = i
            }
        }
        return if (maxDist > eps) {
            val left = rdpSimplify(pts.subList(0, index + 1), eps)
            val right = rdpSimplify(pts.subList(index, pts.size), eps)
            left.dropLast(1) + right
        } else {
            listOf(a, b)
        }
    }

    private fun pointToSegmentDist(p: Offset, a: Offset, b: Offset): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val len2 = dx * dx + dy * dy
        if (len2 < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / len2).coerceIn(0f, 1f)
        return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
    }

    private fun extractSharpCorners(closedRdp: List<Offset>, minAngleDeg: Float): List<Offset> {
        val unique = if (closedRdp.size > 1 && hypot(
                closedRdp.first().x - closedRdp.last().x,
                closedRdp.first().y - closedRdp.last().y
            ) < 12f
        ) closedRdp.dropLast(1) else closedRdp
        if (unique.size <= 3) return unique
        val corners = ArrayList<Offset>()
        val n = unique.size
        for (i in 0 until n) {
            val prev = unique[(i - 1 + n) % n]
            val curr = unique[i]
            val next = unique[(i + 1) % n]
            val v1x = prev.x - curr.x
            val v1y = prev.y - curr.y
            val v2x = next.x - curr.x
            val v2y = next.y - curr.y
            val m1 = hypot(v1x, v1y)
            val m2 = hypot(v2x, v2y)
            if (m1 > 1f && m2 > 1f) {
                val dot = ((v1x * v2x + v1y * v2y) / (m1 * m2)).coerceIn(-1f, 1f)
                val interiorDeg = acos(dot) * 180f / PI.toFloat()
                if (180f - interiorDeg >= minAngleDeg) {
                    corners.add(curr)
                }
            }
        }
        return corners
    }

    private fun simplifyToN(pts: List<Offset>, target: Int): List<Offset> {
        val list = pts.toMutableList()
        while (list.size > target && list.size > 3) {
            var minIdx = 0
            var minDist = Float.MAX_VALUE
            for (i in list.indices) {
                val next = list[(i + 1) % list.size]
                val d = hypot(next.x - list[i].x, next.y - list[i].y)
                if (d < minDist) {
                    minDist = d
                    minIdx = i
                }
            }
            list.removeAt(minIdx)
        }
        return list
    }

    private fun cumulativeTurnAngleDeg(pts: List<Offset>): Float {
        if (pts.size < 3) return 0f
        var total = 0f
        for (i in 1 until pts.size - 1) {
            val v1x = pts[i].x - pts[i - 1].x
            val v1y = pts[i].y - pts[i - 1].y
            val v2x = pts[i + 1].x - pts[i].x
            val v2y = pts[i + 1].y - pts[i].y
            val m1 = hypot(v1x, v1y)
            val m2 = hypot(v2x, v2y)
            if (m1 > 1f && m2 > 1f) {
                val dot = ((v1x * v2x + v1y * v2y) / (m1 * m2)).coerceIn(-1f, 1f)
                total += acos(dot) * 180f / PI.toFloat()
            }
        }
        return total
    }

    private fun isRightAngledSequence(pts: List<Offset>): Boolean {
        if (pts.size < 3) return false
        var rightHits = 0
        for (i in 1 until pts.size - 1) {
            val v1x = pts[i].x - pts[i - 1].x
            val v1y = pts[i].y - pts[i - 1].y
            val v2x = pts[i + 1].x - pts[i].x
            val v2y = pts[i + 1].y - pts[i].y
            val m1 = hypot(v1x, v1y)
            val m2 = hypot(v2x, v2y)
            if (m1 > 1f && m2 > 1f) {
                val dot = ((v1x * v2x + v1y * v2y) / (m1 * m2)).coerceIn(-1f, 1f)
                val turn = acos(dot) * 180f / PI.toFloat()
                if (abs(turn - 90f) < 25f) rightHits++
            }
        }
        return rightHits >= 2
    }

    private fun hasBottomBase(corners: List<Offset>, minY: Float, h: Float): Boolean =
        corners.count { it.y > minY + h * 0.65f } >= 2

    private fun hasRightAngle(c: List<Offset>): Boolean {
        if (c.size != 3) return false
        for (i in 0 until 3) {
            val a = c[(i + 2) % 3]
            val b = c[i]
            val d = c[(i + 1) % 3]
            val v1x = a.x - b.x; val v1y = a.y - b.y
            val v2x = d.x - b.x; val v2y = d.y - b.y
            val dot = ((v1x * v2x + v1y * v2y) / max(1f, hypot(v1x, v1y) * hypot(v2x, v2y))).coerceIn(-1f, 1f)
            val deg = acos(dot) * 180f / PI.toFloat()
            if (abs(deg - 90f) < 18f) return true
        }
        return false
    }

    private fun isDiamondOrientation(corners: List<Offset>, minX: Float, minY: Float, w: Float, h: Float): Boolean {
        val cx = minX + w / 2f
        val cy = minY + h / 2f
        val topMid = corners.any { abs(it.x - cx) < w * 0.22f && it.y < minY + h * 0.25f }
        val botMid = corners.any { abs(it.x - cx) < w * 0.22f && it.y > minY + h * 0.75f }
        val leftMid = corners.any { abs(it.y - cy) < h * 0.22f && it.x < minX + w * 0.25f }
        val rightMid = corners.any { abs(it.y - cy) < h * 0.22f && it.x > minX + w * 0.75f }
        return topMid && botMid && leftMid && rightMid
    }

    private fun isRightAngledQuad(corners: List<Offset>): Boolean {
        if (corners.size != 4) return false
        var rightCount = 0
        for (i in 0 until 4) {
            val a = corners[(i + 3) % 4]
            val b = corners[i]
            val d = corners[(i + 1) % 4]
            val v1x = a.x - b.x; val v1y = a.y - b.y
            val v2x = d.x - b.x; val v2y = d.y - b.y
            val dot = ((v1x * v2x + v1y * v2y) / max(1f, hypot(v1x, v1y) * hypot(v2x, v2y))).coerceIn(-1f, 1f)
            val deg = acos(dot) * 180f / PI.toFloat()
            if (abs(deg - 90f) < 22f) rightCount++
        }
        return rightCount >= 3
    }

    private fun spanAtBand(pts: List<Offset>, y0: Float, y1: Float): Float {
        val band = pts.filter { it.y in y0..y1 }
        if (band.size < 2) return 0f
        return band.maxOf { it.x } - band.minOf { it.x }
    }

    private fun isArrowPattern(rdp: List<Offset>, diag: Float): Boolean {
        if (rdp.size < 4) return false
        val firstSeg = hypot(rdp[1].x - rdp[0].x, rdp[1].y - rdp[0].y)
        val lastSeg = hypot(rdp.last().x - rdp[rdp.size - 2].x, rdp.last().y - rdp[rdp.size - 2].y)
        return firstSeg > diag * 0.45f && lastSeg < diag * 0.35f
    }

    // --- Normalized 108-Diagram Template Matcher ---

    private fun matchDiagramTemplate(resampled: List<Offset>, isClosed: Boolean): DiagramTemplate? {
        val normInput = normalizeUnitBox(resampled)
        var best: DiagramTemplate? = null
        var bestDist = Float.MAX_VALUE
        val threshold = 0.24f

        for (tpl in DIAGRAM_TEMPLATES) {
            if (tpl.closed != isClosed) continue
            val tplResampled = resample(tpl.normalizedPts, normInput.size)
            val dFwd = meanPointDistance(normInput, tplResampled)
            val dRev = meanPointDistance(normInput, tplResampled.reversed())
            val d = min(dFwd, dRev)
            if (d < bestDist) {
                bestDist = d
                best = tpl
            }
        }
        return if (bestDist <= threshold) best else null
    }

    private fun normalizeUnitBox(pts: List<Offset>): List<Offset> {
        val minX = pts.minOf { it.x }
        val maxX = pts.maxOf { it.x }
        val minY = pts.minOf { it.y }
        val maxY = pts.maxOf { it.y }
        val w = max(1f, maxX - minX)
        val h = max(1f, maxY - minY)
        return pts.map { Offset((it.x - minX) / w, (it.y - minY) / h) }
    }

    private fun meanPointDistance(a: List<Offset>, b: List<Offset>): Float {
        val n = min(a.size, b.size)
        if (n == 0) return Float.MAX_VALUE
        var sum = 0f
        for (i in 0 until n) {
            sum += hypot(a[i].x - b[i].x, a[i].y - b[i].y)
        }
        return sum / n
    }

    private fun poly(vararg xy: Pair<Float, Float>): List<Offset> = xy.map { Offset(it.first, it.second) }

    private fun arcPts(cx: Float, cy: Float, rx: Float, ry: Float, startDeg: Float, sweepDeg: Float, steps: Int = 20): List<Offset> =
        (0..steps).map { i ->
            val a = (startDeg + sweepDeg * i / steps) * PI.toFloat() / 180f
            Offset(cx + rx * cos(a), cy + ry * sin(a))
        }

    private fun sinePts(cycles: Float, amp: Float = 0.42f, steps: Int = 32): List<Offset> =
        (0..steps).map { i ->
            val t = i.toFloat() / steps
            Offset(t, 0.5f - amp * sin(t * cycles * 2f * PI.toFloat()))
        }

    private fun zigzagPts(peaks: Int): List<Offset> =
        (0..peaks).map { i ->
            Offset(i.toFloat() / peaks, if (i % 2 == 0) 0.85f else 0.15f)
        }

    private fun spiralPts(turns: Float): List<Offset> =
        (0..40).map { i ->
            val t = i / 40f
            val a = t * turns * 2f * PI.toFloat()
            val r = 0.48f * t
            Offset(0.5f + r * cos(a), 0.5f + r * sin(a))
        }

    // 108+ Classroom, STEM, Physics, Chemistry, Biology, Geometry & Flowchart Diagram Templates
    private val DIAGRAM_TEMPLATES: List<DiagramTemplate> by lazy {
        listOf(
            // --- Basic & Open Angles / Checks (1-15) ---
            DiagramTemplate("Right Angle L", poly(0f to 0f, 0f to 1f, 1f to 1f)),
            DiagramTemplate("Acute Angle V", poly(0f to 0.1f, 0.5f to 0.9f, 1f to 0.1f)),
            DiagramTemplate("Obtuse Angle", poly(0f to 0.2f, 0.4f to 0.85f, 1f to 0.85f)),
            DiagramTemplate("Checkmark Tick", poly(0f to 0.55f, 0.35f to 0.95f, 1f to 0.05f)),
            DiagramTemplate("Chevron Right", poly(0.2f to 0f, 0.8f to 0.5f, 0.2f to 1f)),
            DiagramTemplate("Chevron Left", poly(0.8f to 0f, 0.2f to 0.5f, 0.8f to 1f)),
            DiagramTemplate("Chevron Up", poly(0f to 0.8f, 0.5f to 0.2f, 1f to 0.8f)),
            DiagramTemplate("Chevron Down", poly(0f to 0.2f, 0.5f to 0.8f, 1f to 0.2f)),
            DiagramTemplate("Semicircle Top", arcPts(0.5f, 0.9f, 0.48f, 0.8f, 180f, 180f)),
            DiagramTemplate("Semicircle Bottom", arcPts(0.5f, 0.1f, 0.48f, 0.8f, 0f, 180f)),
            DiagramTemplate("Quarter Arc", arcPts(0.1f, 0.9f, 0.85f, 0.85f, 270f, 90f)),
            DiagramTemplate("Three-Quarter Arc", arcPts(0.5f, 0.5f, 0.46f, 0.46f, 45f, 270f)),
            DiagramTemplate("Parabola Up", (0..24).map { i -> val x = i / 24f; val nx = (x - 0.5f) * 2f; Offset(x, 0.9f - 0.8f * (1f - nx * nx)) }),
            DiagramTemplate("Parabola Down", (0..24).map { i -> val x = i / 24f; val nx = (x - 0.5f) * 2f; Offset(x, 0.1f + 0.8f * (1f - nx * nx)) }),
            DiagramTemplate("Cubic Curve", (0..24).map { i -> val x = i / 24f; val nx = (x - 0.5f) * 2f; Offset(x, 0.5f - 0.45f * nx * nx * nx) }),

            // --- Waves, Signals & Math Curves (16-30) ---
            DiagramTemplate("Sine Wave 1 Cycle", sinePts(1f)),
            DiagramTemplate("Sine Wave 2 Cycles", sinePts(2f)),
            DiagramTemplate("Sine Wave 3 Cycles", sinePts(3f)),
            DiagramTemplate("Square Wave", poly(0f to 0.8f, 0f to 0.2f, 0.25f to 0.2f, 0.25f to 0.8f, 0.5f to 0.8f, 0.5f to 0.2f, 0.75f to 0.2f, 0.75f to 0.8f, 1f to 0.8f)),
            DiagramTemplate("Sawtooth Wave", poly(0f to 0.8f, 0.33f to 0.2f, 0.33f to 0.8f, 0.66f to 0.2f, 0.66f to 0.8f, 1f to 0.2f)),
            DiagramTemplate("Triangle Wave 2", zigzagPts(4)),
            DiagramTemplate("Triangle Wave 3", zigzagPts(6)),
            DiagramTemplate("Zigzag Lightning", poly(0.6f to 0f, 0.2f to 0.5f, 0.65f to 0.5f, 0.35f to 1f)),
            DiagramTemplate("Spiral 2 Turns", spiralPts(2f)),
            DiagramTemplate("Spiral 3 Turns", spiralPts(3f)),
            DiagramTemplate("Bell Curve Gaussian", (0..28).map { i -> val x = i / 28f; val z = (x - 0.5f) * 4f; Offset(x, 0.92f - 0.82f * kotlin.math.exp(-0.5f * z * z)) }),
            DiagramTemplate("Exponential Growth", (0..20).map { i -> val x = i / 20f; Offset(x, 0.92f - 0.82f * x * x * x) }),
            DiagramTemplate("Logarithmic Curve", (0..20).map { i -> val x = i / 20f; Offset(x, 0.92f - 0.82f * sqrt(x)) }),
            DiagramTemplate("Step Function", poly(0f to 0.9f, 0.33f to 0.9f, 0.33f to 0.55f, 0.66f to 0.55f, 0.66f to 0.2f, 1f to 0.2f)),
            DiagramTemplate("Infinity Loop", (0..36).map { i -> val t = i / 36f * 2f * PI.toFloat(); Offset(0.5f + 0.45f * sin(t), 0.5f + 0.35f * sin(2f * t)) }, closed = true),

            // --- Arrows & Flowchart Connectors (31-45) ---
            DiagramTemplate("Right Arrow", poly(0f to 0.5f, 0.98f to 0.5f, 0.72f to 0.25f, 0.98f to 0.5f, 0.72f to 0.75f)),
            DiagramTemplate("Left Arrow", poly(1f to 0.5f, 0.02f to 0.5f, 0.28f to 0.25f, 0.02f to 0.5f, 0.28f to 0.75f)),
            DiagramTemplate("Up Arrow", poly(0.5f to 1f, 0.5f to 0.02f, 0.25f to 0.28f, 0.5f to 0.02f, 0.75f to 0.28f)),
            DiagramTemplate("Down Arrow", poly(0.5f to 0f, 0.5f to 0.98f, 0.25f to 0.72f, 0.5f to 0.98f, 0.75f to 0.72f)),
            DiagramTemplate("Block Arrow Right", poly(0f to 0.35f, 0.65f to 0.35f, 0.65f to 0.1f, 1f to 0.5f, 0.65f to 0.9f, 0.65f to 0.65f, 0f to 0.65f, 0f to 0.35f), closed = true),
            DiagramTemplate("Block Arrow Up", poly(0.35f to 1f, 0.35f to 0.35f, 0.1f to 0.35f, 0.5f to 0f, 0.9f to 0.35f, 0.65f to 0.35f, 0.65f to 1f, 0.35f to 1f), closed = true),
            DiagramTemplate("Curved Arrow Right", arcPts(0.5f, 0.8f, 0.45f, 0.65f, 200f, 140f) + poly(0.8f to 0.45f, 0.95f to 0.55f, 0.98f to 0.32f)),
            DiagramTemplate("U-Turn Arrow", poly(0.2f to 0.9f, 0.2f to 0.25f, 0.8f to 0.25f, 0.8f to 0.85f, 0.65f to 0.65f, 0.8f to 0.85f, 0.95f to 0.65f)),
            DiagramTemplate("Elbow Connector", poly(0f to 0.15f, 0.5f to 0.15f, 0.5f to 0.85f, 1f to 0.85f)),
            DiagramTemplate("Loop Cycle Arrow", arcPts(0.5f, 0.5f, 0.44f, 0.44f, 30f, 300f) + poly(0.82f to 0.22f, 0.95f to 0.32f)),
            DiagramTemplate("Flowchart Document", poly(0f to 0.1f, 1f to 0.1f, 1f to 0.8f, 0.7f to 0.9f, 0.3f to 0.75f, 0f to 0.85f, 0f to 0.1f), closed = true),
            DiagramTemplate("Flowchart Database", arcPts(0.5f, 0.18f, 0.45f, 0.12f, 0f, 360f) + poly(0.95f to 0.82f) + arcPts(0.5f, 0.82f, 0.45f, 0.12f, 0f, 180f) + poly(0.05f to 0.18f), closed = true),
            DiagramTemplate("Flowchart Delay", poly(0f to 0.15f, 0.65f to 0.15f) + arcPts(0.65f, 0.5f, 0.32f, 0.35f, -90f, 180f) + poly(0f to 0.85f, 0f to 0.15f), closed = true),
            DiagramTemplate("Flowchart Display", poly(0.25f to 0.15f, 0.85f to 0.15f, 1f to 0.5f, 0.85f to 0.85f, 0.25f to 0.85f, 0f to 0.5f, 0.25f to 0.15f), closed = true),
            DiagramTemplate("Flowchart Preparation", poly(0.2f to 0.15f, 0.8f to 0.15f, 1f to 0.5f, 0.8f to 0.85f, 0.2f to 0.85f, 0f to 0.5f, 0.2f to 0.15f), closed = true),

            // --- Electronics & Physics Circuit Symbols (46-65) ---
            DiagramTemplate("Resistor Zigzag", poly(0f to 0.5f, 0.18f to 0.5f, 0.25f to 0.2f, 0.38f to 0.8f, 0.5f to 0.2f, 0.62f to 0.8f, 0.75f to 0.2f, 0.82f to 0.5f, 1f to 0.5f)),
            DiagramTemplate("Inductor Coil", arcPts(0.25f, 0.5f, 0.12f, 0.25f, 180f, 180f) + arcPts(0.5f, 0.5f, 0.12f, 0.25f, 180f, 180f) + arcPts(0.75f, 0.5f, 0.12f, 0.25f, 180f, 180f)),
            DiagramTemplate("Capacitor", poly(0f to 0.5f, 0.42f to 0.5f, 0.42f to 0.15f, 0.42f to 0.85f, 0.58f to 0.85f, 0.58f to 0.15f, 0.58f to 0.5f, 1f to 0.5f)),
            DiagramTemplate("Battery Cell", poly(0f to 0.5f, 0.4f to 0.5f, 0.4f to 0.1f, 0.4f to 0.9f, 0.6f to 0.7f, 0.6f to 0.3f, 0.6f to 0.5f, 1f to 0.5f)),
            DiagramTemplate("Diode Symbol", poly(0f to 0.5f, 0.35f to 0.5f, 0.35f to 0.2f, 0.68f to 0.5f, 0.35f to 0.8f, 0.35f to 0.5f, 0.68f to 0.2f, 0.68f to 0.8f, 0.68f to 0.5f, 1f to 0.5f)),
            DiagramTemplate("Ground Symbol", poly(0.5f to 0f, 0.5f to 0.5f, 0.1f to 0.5f, 0.9f to 0.5f, 0.25f to 0.72f, 0.75f to 0.72f, 0.4f to 0.92f, 0.6f to 0.92f)),
            DiagramTemplate("Switch Open", poly(0f to 0.7f, 0.3f to 0.7f, 0.7f to 0.25f, 0.72f to 0.7f, 1f to 0.7f)),
            DiagramTemplate("Ammeter / Bulb Circle", arcPts(0.5f, 0.5f, 0.45f, 0.45f, 0f, 360f) + poly(0.2f to 0.2f, 0.8f to 0.8f)),
            DiagramTemplate("Convex Lens", arcPts(0.2f, 0.5f, 0.3f, 0.48f, -65f, 130f) + arcPts(0.8f, 0.5f, 0.3f, 0.48f, 115f, 130f), closed = true),
            DiagramTemplate("Concave Lens", poly(0.15f to 0.05f, 0.85f to 0.05f) + arcPts(0.95f, 0.5f, 0.25f, 0.45f, 115f, 130f) + poly(0.85f to 0.95f, 0.15f to 0.95f) + arcPts(0.05f, 0.5f, 0.25f, 0.45f, -65f, 130f), closed = true),
            DiagramTemplate("Optical Prism", poly(0.5f to 0.08f, 0.92f to 0.88f, 0.08f to 0.88f, 0.5f to 0.08f), closed = true),
            DiagramTemplate("Pendulum", poly(0.2f to 0.05f, 0.8f to 0.05f, 0.5f to 0.05f, 0.5f to 0.72f) + arcPts(0.5f, 0.84f, 0.12f, 0.12f, -90f, 360f)),
            DiagramTemplate("Inclined Plane", poly(0.05f to 0.88f, 0.95f to 0.88f, 0.95f to 0.22f, 0.05f to 0.88f), closed = true),
            DiagramTemplate("Pulley Wheel", poly(0.5f to 0.05f, 0.5f to 0.45f) + arcPts(0.5f, 0.55f, 0.32f, 0.32f, 0f, 360f)),
            DiagramTemplate("Spring Coil", zigzagPts(8)),
            DiagramTemplate("Magnet Horseshoe", poly(0.18f to 0.1f, 0.18f to 0.65f) + arcPts(0.5f, 0.65f, 0.32f, 0.3f, 180f, -180f) + poly(0.82f to 0.1f)),
            DiagramTemplate("Thermometer", arcPts(0.5f, 0.82f, 0.18f, 0.16f, 120f, 300f) + poly(0.6f to 0.1f, 0.4f to 0.1f, 0.4f to 0.7f), closed = true),
            DiagramTemplate("Wave Fronts", arcPts(0.1f, 0.5f, 0.35f, 0.45f, -60f, 120f) + arcPts(0.1f, 0.5f, 0.65f, 0.45f, -60f, 120f)),
            DiagramTemplate("Coordinate Axes", poly(0.5f to 0.05f, 0.5f to 0.95f, 0.5f to 0.5f, 0.05f to 0.5f, 0.95f to 0.5f)),
            DiagramTemplate("Number Line", poly(0.04f to 0.5f, 0.96f to 0.5f, 0.88f to 0.35f, 0.96f to 0.5f, 0.88f to 0.65f)),

            // --- Chemistry Labware & Molecular (66-80) ---
            DiagramTemplate("Conical Flask", poly(0.38f to 0.05f, 0.62f to 0.05f, 0.58f to 0.32f, 0.92f to 0.9f, 0.08f to 0.9f, 0.42f to 0.32f, 0.38f to 0.05f), closed = true),
            DiagramTemplate("Beaker", poly(0.15f to 0.1f, 0.2f to 0.92f, 0.8f to 0.92f, 0.85f to 0.1f)),
            DiagramTemplate("Round Bottom Flask", poly(0.4f to 0.05f, 0.4f to 0.35f) + arcPts(0.5f, 0.65f, 0.35f, 0.32f, 240f, -300f) + poly(0.6f to 0.05f)),
            DiagramTemplate("Test Tube", poly(0.32f to 0.08f, 0.32f to 0.75f) + arcPts(0.5f, 0.75f, 0.18f, 0.2f, 180f, -180f) + poly(0.68f to 0.08f)),
            DiagramTemplate("Funnel", poly(0.08f to 0.1f, 0.92f to 0.1f, 0.58f to 0.52f, 0.58f to 0.95f, 0.42f to 0.95f, 0.42f to 0.52f, 0.08f to 0.1f), closed = true),
            DiagramTemplate("Benzene Ring", (0..6).map { i -> val a = i * 60f * PI.toFloat() / 180f; Offset(0.5f + 0.45f * cos(a), 0.5f + 0.45f * sin(a)) }, closed = true),
            DiagramTemplate("Cyclopentane Ring", (0..5).map { i -> val a = (i * 72f - 90f) * PI.toFloat() / 180f; Offset(0.5f + 0.45f * cos(a), 0.5f + 0.45f * sin(a)) }, closed = true),
            DiagramTemplate("Cyclopropane", poly(0.5f to 0.1f, 0.9f to 0.88f, 0.1f to 0.88f, 0.5f to 0.1f), closed = true),
            DiagramTemplate("Atom Orbit", arcPts(0.5f, 0.5f, 0.46f, 0.2f, 0f, 360f) + arcPts(0.5f, 0.5f, 0.2f, 0.46f, 0f, 360f)),
            DiagramTemplate("Crucible", poly(0.15f to 0.15f, 0.85f to 0.15f, 0.7f to 0.85f, 0.3f to 0.85f, 0.15f to 0.15f), closed = true),
            DiagramTemplate("Pipette Dropper", poly(0.42f to 0.15f, 0.58f to 0.15f, 0.54f to 0.75f, 0.5f to 0.95f, 0.46f to 0.75f, 0.42f to 0.15f), closed = true),
            DiagramTemplate("Distillation Retort", arcPts(0.32f, 0.55f, 0.28f, 0.32f, 0f, 300f) + poly(0.55f to 0.3f, 0.95f to 0.72f)),
            DiagramTemplate("Water Molecule H2O", poly(0.15f to 0.75f, 0.5f to 0.25f, 0.85f to 0.75f)),
            DiagramTemplate("Chair Conformation", poly(0.1f to 0.55f, 0.4f to 0.25f, 0.7f to 0.4f, 0.9f to 0.25f, 0.6f to 0.75f, 0.3f to 0.6f, 0.1f to 0.55f), closed = true),
            DiagramTemplate("Crystal Lattice", poly(0.2f to 0.2f, 0.8f to 0.2f, 0.8f to 0.8f, 0.2f to 0.8f, 0.2f to 0.2f, 0.5f to 0.5f, 0.8f to 0.2f), closed = true),

            // --- 3D Solids & Biology / Everyday Classroom Shapes (81-108) ---
            DiagramTemplate("3D Cube", poly(0.1f to 0.3f, 0.7f to 0.3f, 0.7f to 0.9f, 0.1f to 0.9f, 0.1f to 0.3f, 0.35f to 0.1f, 0.95f to 0.1f, 0.7f to 0.3f), closed = true),
            DiagramTemplate("3D Cylinder", arcPts(0.5f, 0.18f, 0.4f, 0.12f, 0f, 360f) + poly(0.9f to 0.82f) + arcPts(0.5f, 0.82f, 0.4f, 0.12f, 0f, 180f) + poly(0.1f to 0.18f), closed = true),
            DiagramTemplate("3D Cone", poly(0.5f to 0.08f, 0.9f to 0.82f) + arcPts(0.5f, 0.82f, 0.4f, 0.12f, 0f, 180f) + poly(0.5f to 0.08f), closed = true),
            DiagramTemplate("3D Pyramid", poly(0.5f to 0.08f, 0.1f to 0.75f, 0.55f to 0.92f, 0.92f to 0.7f, 0.5f to 0.08f, 0.55f to 0.92f), closed = true),
            DiagramTemplate("Heart Shape", (0..32).map { i -> val t = i / 32f * 2f * PI.toFloat(); val x = 16f * sin(t) * sin(t) * sin(t); val y = -(13f * cos(t) - 5f * cos(2f * t) - 2f * cos(3f * t) - cos(4f * t)); Offset(0.5f + x / 34f, 0.45f + y / 34f) }, closed = true),
            DiagramTemplate("Cloud Shape", arcPts(0.3f, 0.65f, 0.22f, 0.22f, 90f, 180f) + arcPts(0.5f, 0.4f, 0.26f, 0.26f, 180f, 180f) + arcPts(0.74f, 0.65f, 0.2f, 0.22f, 270f, 180f) + poly(0.3f to 0.87f), closed = true),
            DiagramTemplate("Crescent Moon", arcPts(0.55f, 0.5f, 0.44f, 0.44f, 60f, 240f) + arcPts(0.72f, 0.5f, 0.34f, 0.38f, 240f, -120f), closed = true),
            DiagramTemplate("Speech Bubble", poly(0.1f to 0.12f, 0.9f to 0.12f, 0.9f to 0.72f, 0.45f to 0.72f, 0.25f to 0.92f, 0.3f to 0.72f, 0.1f to 0.72f, 0.1f to 0.12f), closed = true),
            DiagramTemplate("Cross Plus", poly(0.35f to 0.1f, 0.65f to 0.1f, 0.65f to 0.35f, 0.9f to 0.35f, 0.9f to 0.65f, 0.65f to 0.65f, 0.65f to 0.9f, 0.35f to 0.9f, 0.35f to 0.65f, 0.1f to 0.65f, 0.1f to 0.35f, 0.35f to 0.35f, 0.35f to 0.1f), closed = true),
            DiagramTemplate("Shield", poly(0.1f to 0.1f, 0.9f to 0.1f, 0.88f to 0.55f, 0.5f to 0.95f, 0.12f to 0.55f, 0.1f to 0.1f), closed = true),
            DiagramTemplate("Crown", poly(0.08f to 0.82f, 0.08f to 0.28f, 0.3f to 0.55f, 0.5f to 0.18f, 0.7f to 0.55f, 0.92f to 0.28f, 0.92f to 0.82f, 0.08f to 0.82f), closed = true),
            DiagramTemplate("House", poly(0.5f to 0.08f, 0.92f to 0.45f, 0.82f to 0.45f, 0.82f to 0.92f, 0.18f to 0.92f, 0.18f to 0.45f, 0.08f to 0.45f, 0.5f to 0.08f), closed = true),
            DiagramTemplate("Leaf", arcPts(0.5f, 0.5f, 0.42f, 0.42f, 135f, 90f) + arcPts(0.5f, 0.5f, 0.42f, 0.42f, 315f, 90f), closed = true),
            DiagramTemplate("Flag Pennant", poly(0.15f to 0.95f, 0.15f to 0.1f, 0.9f to 0.3f, 0.15f to 0.5f)),
            DiagramTemplate("Hourglass", poly(0.15f to 0.08f, 0.85f to 0.08f, 0.5f to 0.5f, 0.85f to 0.92f, 0.15f to 0.92f, 0.5f to 0.5f, 0.15f to 0.08f), closed = true),
            DiagramTemplate("Bowtie", poly(0.1f to 0.15f, 0.1f to 0.85f, 0.5f to 0.5f, 0.9f to 0.85f, 0.9f to 0.15f, 0.5f to 0.5f, 0.1f to 0.15f), closed = true),
            DiagramTemplate("Bookmark Ribbon", poly(0.2f to 0.08f, 0.8f to 0.08f, 0.8f to 0.92f, 0.5f to 0.68f, 0.2f to 0.92f, 0.2f to 0.08f), closed = true),
            DiagramTemplate("Banner Tag", poly(0.08f to 0.25f, 0.72f to 0.25f, 0.95f to 0.5f, 0.72f to 0.75f, 0.08f to 0.75f, 0.08f to 0.25f), closed = true),
            DiagramTemplate("Envelope", poly(0.08f to 0.2f, 0.92f to 0.2f, 0.92f to 0.8f, 0.08f to 0.8f, 0.08f to 0.2f, 0.5f to 0.55f, 0.92f to 0.2f), closed = true),
            DiagramTemplate("Folder", poly(0.08f to 0.18f, 0.42f to 0.18f, 0.5f to 0.28f, 0.92f to 0.28f, 0.92f to 0.85f, 0.08f to 0.85f, 0.08f to 0.18f), closed = true),
            DiagramTemplate("Bell", arcPts(0.5f, 0.4f, 0.3f, 0.35f, 180f, 180f) + poly(0.9f to 0.8f, 0.1f to 0.8f, 0.2f to 0.4f), closed = true),
            DiagramTemplate("Trophy Cup", poly(0.2f to 0.12f, 0.8f to 0.12f, 0.7f to 0.55f, 0.55f to 0.65f, 0.55f to 0.85f, 0.75f to 0.92f, 0.25f to 0.92f, 0.45f to 0.85f, 0.45f to 0.65f, 0.3f to 0.55f, 0.2f to 0.12f), closed = true),
            DiagramTemplate("DNA Double Helix", sinePts(2f, 0.35f) + sinePts(2f, -0.35f)),
            DiagramTemplate("Chromosome X", poly(0.2f to 0.1f, 0.5f to 0.5f, 0.8f to 0.1f, 0.5f to 0.5f, 0.8f to 0.9f, 0.5f to 0.5f, 0.2f to 0.9f)),
            DiagramTemplate("Neuron Dendrite", poly(0.1f to 0.2f, 0.3f to 0.5f, 0.1f to 0.8f, 0.3f to 0.5f, 0.9f to 0.5f)),
            DiagramTemplate("Venn Overlap", arcPts(0.36f, 0.5f, 0.32f, 0.38f, 0f, 360f) + arcPts(0.64f, 0.5f, 0.32f, 0.38f, 0f, 360f)),
            DiagramTemplate("Mountain Peak", poly(0.05f to 0.88f, 0.38f to 0.22f, 0.58f to 0.52f, 0.74f to 0.32f, 0.95f to 0.88f)),
            DiagramTemplate("Tree Pine", poly(0.5f to 0.08f, 0.82f to 0.48f, 0.62f to 0.48f, 0.9f to 0.8f, 0.58f to 0.8f, 0.58f to 0.95f, 0.42f to 0.95f, 0.42f to 0.8f, 0.1f to 0.8f, 0.38f to 0.48f, 0.18f to 0.48f, 0.5f to 0.08f), closed = true)
        )
    }
}
