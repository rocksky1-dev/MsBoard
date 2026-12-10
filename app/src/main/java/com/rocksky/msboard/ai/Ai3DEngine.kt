package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.utils.MathEvaluator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * China-smartboard-level 3D Perspective & Isometric Shaded Vector Renderer.
 * Projects true 3D (x, y, z) meshes, mathematical surfaces z = f(x, y),
 * and multi-part 3D science/engineering objects onto the board with
 * depth sorting, directional shading, specular highlights, and cast shadows.
 */
object Ai3DEngine {

    data class Vec3(val x: Float, val y: Float, val z: Float)

    private fun rotate(v: Vec3, yawDeg: Float, pitchDeg: Float): Vec3 {
        val yr = Math.toRadians(yawDeg.toDouble())
        val pr = Math.toRadians(pitchDeg.toDouble())
        val cy = cos(yr).toFloat()
        val sy = sin(yr).toFloat()
        val cp = cos(pr).toFloat()
        val sp = sin(pr).toFloat()

        // Yaw around Y
        val x1 = v.x * cy + v.z * sy
        val z1 = -v.x * sy + v.z * cy
        // Pitch around X
        val y2 = v.y * cp - z1 * sp
        val z2 = v.y * sp + z1 * cp
        return Vec3(x1, y2, z2)
    }

    private fun project(v: Vec3, cx: Float, cy: Float, scale: Float, perspective: Float = 4.2f): Offset {
        val denom = (perspective - v.z).coerceAtLeast(1.2f)
        val factor = (perspective / denom) * scale
        return Offset(cx + v.x * factor, cy - v.y * factor)
    }

    private fun shadeColor(base: Color, lightDot: Float): Color {
        val factor = (0.45f + 0.55f * lightDot.coerceIn(0f, 1f)).coerceIn(0.3f, 1.15f)
        return Color(
            red = (base.red * factor).coerceIn(0f, 1f),
            green = (base.green * factor).coerceIn(0f, 1f),
            blue = (base.blue * factor).coerceIn(0f, 1f),
            alpha = base.alpha
        )
    }

    private fun drawShadedQuad(
        actions: AgentActions,
        pts: List<Offset>,
        fillColor: Color,
        edgeColor: Color,
        fillOpacity: Float = 0.28f,
        edgeWidth: Float = 3.2f
    ) {
        if (pts.size < 4) return
        // Soft scanline shading strokes inside quad
        val steps = 6
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val pA = Offset(pts[0].x + (pts[3].x - pts[0].x) * t, pts[0].y + (pts[3].y - pts[0].y) * t)
            val pB = Offset(pts[1].x + (pts[2].x - pts[1].x) * t, pts[1].y + (pts[2].y - pts[1].y) * t)
            actions.drawStroke(BoardStroke(System.nanoTime(), listOf(pA, pB), fillColor, 6f, opacity = fillOpacity))
        }
        actions.drawStroke(
            BoardStroke(System.nanoTime(), listOf(pts[0], pts[1], pts[2], pts[3], pts[0]), edgeColor, edgeWidth, isGeometric = true)
        )
    }

    private fun drawCastShadow(actions: AgentActions, cx: Float, baseY: Float, rx: Float, ry: Float) {
        val pts = (0..28).map { i ->
            val a = i * 2.0 * PI / 28.0
            Offset(cx + rx * cos(a).toFloat(), baseY + ry * sin(a).toFloat())
        }
        actions.drawStroke(BoardStroke(System.nanoTime(), pts, Color(0xFF64748B), 5f, opacity = 0.20f))
    }

    fun draw3DObject(
        actions: AgentActions,
        kindRaw: String,
        cx: Float,
        cy: Float,
        sizePx: Float = 260f,
        yawDeg: Float = 32f,
        pitchDeg: Float = 22f,
        baseColor: Color = Color(0xFF0EA5E9),
        label: String = ""
    ): String {
        val k = kindRaw.trim().lowercase()
        val scale = (sizePx * 0.44f).coerceIn(60f, 220f)
        val lightDir = Vec3(-0.45f, 0.72f, 0.52f)

        if (label.isNotBlank()) {
            actions.drawText(label, Offset(cx - sizePx * 0.36f, cy - sizePx * 0.62f), Color(0xFF1D4ED8), 18f, true)
        }

        when {
            k.contains("sphere") || k.contains("globe") || k.contains("ball") || k.contains("planet") -> {
                drawCastShadow(actions, cx, cy + scale * 1.15f, scale * 0.85f, scale * 0.22f)
                val r = scale * 0.96f
                // Outer shaded sphere body + specular highlight
                val outline = (0..48).map { i ->
                    val a = i * 2.0 * PI / 48.0
                    Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(cx - r * 0.5f, cy), Offset(cx + r * 0.5f, cy)), baseColor, r * 1.15f, opacity = 0.18f))
                actions.drawStroke(BoardStroke(System.nanoTime(), outline, baseColor, 4.2f, isGeometric = true))
                // 3D Latitude & Longitude rings
                for (lat in listOf(-0.55f, 0f, 0.55f)) {
                    val ringPts = (0..36).map { i ->
                        val th = i * 2.0 * PI / 36.0
                        val rr = sqrt((1f - lat * lat).coerceAtLeast(0.05f))
                        val v = rotate(Vec3(rr * cos(th).toFloat(), lat, rr * sin(th).toFloat()), yawDeg, pitchDeg)
                        project(v, cx, cy, scale * 0.96f)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime(), ringPts, shadeColor(baseColor, 0.85f), 2.2f))
                }
                for (lon in listOf(0f, 60f, 120f)) {
                    val lr = Math.toRadians(lon.toDouble())
                    val ringPts = (0..36).map { i ->
                        val ph = i * 2.0 * PI / 36.0
                        val x0 = sin(ph).toFloat() * cos(lr).toFloat()
                        val y0 = cos(ph).toFloat()
                        val z0 = sin(ph).toFloat() * sin(lr).toFloat()
                        project(rotate(Vec3(x0, y0, z0), yawDeg, pitchDeg), cx, cy, scale * 0.96f)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime(), ringPts, shadeColor(baseColor, 0.7f), 2.0f))
                }
                // Specular highlight crescent
                val hi = (0..16).map { i ->
                    val a = Math.toRadians(200.0 + i * 5.0)
                    Offset(cx + r * 0.58f * cos(a).toFloat(), cy + r * 0.58f * sin(a).toFloat())
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), hi, Color.White, 5f, opacity = 0.75f))
                if (k.contains("saturn") || k.contains("planet")) {
                    val rings = (0..40).map { i ->
                        val th = i * 2.0 * PI / 40.0
                        val v = rotate(Vec3(1.65f * cos(th).toFloat(), 0f, 1.65f * sin(th).toFloat()), yawDeg, pitchDeg + 8f)
                        project(v, cx, cy, scale * 0.95f)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime(), rings, Color(0xFFF59E0B), 3.6f))
                }
                return "3D Sphere rendered"
            }

            k.contains("torus") || k.contains("donut") || k.contains("ring") -> {
                drawCastShadow(actions, cx, cy + scale * 0.95f, scale * 1.1f, scale * 0.25f)
                val R = 0.95f
                val rTube = 0.36f
                val uSteps = 22
                val vSteps = 12
                for (iu in 0 until uSteps) {
                    val u = iu * 2.0 * PI / uSteps
                    val ring = (0..vSteps).map { iv ->
                        val v = iv * 2.0 * PI / vSteps
                        val x = ((R + rTube * cos(v)) * cos(u)).toFloat()
                        val y = (rTube * sin(v)).toFloat()
                        val z = ((R + rTube * cos(v)) * sin(u)).toFloat()
                        project(rotate(Vec3(x, y, z), yawDeg, pitchDeg + 25f), cx, cy, scale)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime(), ring, shadeColor(baseColor, 0.7f + 0.3f * sin(u).toFloat()), 2.4f))
                }
                for (iv in listOf(0, 3, 6, 9)) {
                    val v = iv * 2.0 * PI / vSteps
                    val loop = (0..uSteps).map { iu ->
                        val u = iu * 2.0 * PI / uSteps
                        val x = ((R + rTube * cos(v)) * cos(u)).toFloat()
                        val y = (rTube * sin(v)).toFloat()
                        val z = ((R + rTube * cos(v)) * sin(u)).toFloat()
                        project(rotate(Vec3(x, y, z), yawDeg, pitchDeg + 25f), cx, cy, scale)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime(), loop, baseColor, 2.8f))
                }
                return "3D Torus rendered"
            }

            k.contains("dna") || k.contains("helix") -> {
                val turns = 2.2
                val ptsCount = 54
                val strandA = mutableListOf<Offset>()
                val strandB = mutableListOf<Offset>()
                for (i in 0..ptsCount) {
                    val t = i.toFloat() / ptsCount
                    val ang = t * turns * 2.0 * PI
                    val yy = (0.5f - t) * 2.2f
                    val va = rotate(Vec3(0.62f * cos(ang).toFloat(), yy, 0.62f * sin(ang).toFloat()), yawDeg, 12f)
                    val vb = rotate(Vec3(0.62f * cos(ang + PI).toFloat(), yy, 0.62f * sin(ang + PI).toFloat()), yawDeg, 12f)
                    val pa = project(va, cx, cy, scale)
                    val pb = project(vb, cx, cy, scale)
                    strandA.add(pa)
                    strandB.add(pb)
                    if (i % 5 == 0 && i in 2 until ptsCount - 1) {
                        val rungCol = if ((i / 5) % 2 == 0) Color(0xFF22C55E) else Color(0xFFF59E0B)
                        actions.drawStroke(BoardStroke(System.nanoTime(), listOf(pa, pb), rungCol, 3.2f))
                    }
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), strandA, Color(0xFF0EA5E9), 5.2f))
                actions.drawStroke(BoardStroke(System.nanoTime(), strandB, Color(0xFFA855F7), 5.2f))
                actions.drawText("3D DNA Double Helix", Offset(cx - 85f, cy + scale * 1.25f), Color(0xFF2563EB), 14f, true)
                return "3D DNA Double Helix rendered"
            }

            k.contains("atom") || k.contains("orbital") -> {
                val nuc = (0..24).map { i ->
                    val a = i * 2.0 * PI / 24.0
                    Offset(cx + 16f * cos(a).toFloat(), cy + 16f * sin(a).toFloat())
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), nuc, Color(0xFFEF4444), 10f))
                val colors = listOf(Color(0xFF0EA5E9), Color(0xFFA855F7), Color(0xFF22C55E))
                for (ringIdx in 0..2) {
                    val tilt = ringIdx * 55f
                    val pts = (0..40).map { i ->
                        val th = i * 2.0 * PI / 40.0
                        val v0 = Vec3(1.25f * cos(th).toFloat(), 0f, 0.55f * sin(th).toFloat())
                        val vr = rotate(v0, yawDeg + tilt, pitchDeg + tilt * 0.4f)
                        project(vr, cx, cy, scale)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime(), pts, colors[ringIdx], 3.2f))
                    val ep = pts[ringIdx * 11 % pts.size]
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(ep, ep + Offset(1f, 1f)), Color(0xFFFACC15), 11f))
                }
                return "3D Atom Orbitals rendered"
            }

            k.contains("cylinder") || k.contains("beaker") || k.contains("flask") -> {
                drawCastShadow(actions, cx, cy + scale * 1.05f, scale * 0.85f, scale * 0.22f)
                val r = 0.72f
                val h = 1.05f
                val topRing = (0..36).map { i ->
                    val th = i * 2.0 * PI / 36.0
                    project(rotate(Vec3(r * cos(th).toFloat(), h, r * sin(th).toFloat()), yawDeg, pitchDeg), cx, cy, scale)
                }
                val botRing = (0..36).map { i ->
                    val th = i * 2.0 * PI / 36.0
                    project(rotate(Vec3(r * cos(th).toFloat(), -h, r * sin(th).toFloat()), yawDeg, pitchDeg), cx, cy, scale)
                }
                // Shading vertical ribs
                for (i in 0..32 step 4) {
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(topRing[i], botRing[i]), shadeColor(baseColor, 0.65f + 0.35f * (i / 36f)), 3f, opacity = 0.35f))
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), botRing, baseColor, 3.6f))
                actions.drawStroke(BoardStroke(System.nanoTime(), topRing, baseColor, 3.8f))
                val leftEdge = topRing.minBy { it.x } to botRing.minBy { it.x }
                val rightEdge = topRing.maxBy { it.x } to botRing.maxBy { it.x }
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(leftEdge.first, leftEdge.second), baseColor, 3.8f))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(rightEdge.first, rightEdge.second), baseColor, 3.8f))
                return "3D Cylinder rendered"
            }

            k.contains("cone") -> {
                drawCastShadow(actions, cx, cy + scale * 1.02f, scale * 0.9f, scale * 0.22f)
                val apex = project(rotate(Vec3(0f, 1.15f, 0f), yawDeg, pitchDeg), cx, cy, scale)
                val base = (0..36).map { i ->
                    val th = i * 2.0 * PI / 36.0
                    project(rotate(Vec3(0.85f * cos(th).toFloat(), -0.95f, 0.85f * sin(th).toFloat()), yawDeg, pitchDeg), cx, cy, scale)
                }
                for (i in 0..36 step 4) {
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(apex, base[i]), shadeColor(baseColor, 0.6f + 0.4f * (i / 36f)), 2.5f, opacity = 0.3f))
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), base, baseColor, 3.6f))
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(base.minBy { it.x }, apex, base.maxBy { it.x }), baseColor, 4.0f))
                return "3D Cone rendered"
            }

            k.contains("pyramid") || k.contains("tetra") -> {
                drawCastShadow(actions, cx, cy + scale * 1.0f, scale * 0.95f, scale * 0.22f)
                val apex = Vec3(0f, 1.15f, 0f)
                val b0 = Vec3(-0.85f, -0.85f, -0.85f)
                val b1 = Vec3(0.85f, -0.85f, -0.85f)
                val b2 = Vec3(0.85f, -0.85f, 0.85f)
                val b3 = Vec3(-0.85f, -0.85f, 0.85f)
                val verts = listOf(apex, b0, b1, b2, b3).map { rotate(it, yawDeg, pitchDeg) }
                val proj = verts.map { project(it, cx, cy, scale) }
                val faces = listOf(listOf(0, 1, 2), listOf(0, 2, 3), listOf(0, 3, 4), listOf(0, 4, 1))
                faces.sortedBy { f -> f.map { verts[it].z }.average() }.forEach { f ->
                    val p0 = proj[f[0]]; val p1 = proj[f[1]]; val p2 = proj[f[2]]
                    for (tIdx in 1..4) {
                        val t = tIdx / 5f
                        val l1 = Offset(p0.x + (p1.x - p0.x) * t, p0.y + (p1.y - p0.y) * t)
                        val l2 = Offset(p0.x + (p2.x - p0.x) * t, p0.y + (p2.y - p0.y) * t)
                        actions.drawStroke(BoardStroke(System.nanoTime(), listOf(l1, l2), shadeColor(baseColor, 0.7f + 0.25f * t), 4f, opacity = 0.26f))
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(p0, p1, p2, p0), baseColor, 3.6f, isGeometric = true))
                }
                return "3D Pyramid rendered"
            }

            k.contains("house") || k.contains("building") -> {
                drawCastShadow(actions, cx, cy + scale * 1.05f, scale * 1.25f, scale * 0.28f)
                // Base cuboid + pitched roof
                val cubeVerts = listOf(
                    Vec3(-0.85f, -0.7f, 0.65f), Vec3(0.85f, -0.7f, 0.65f),
                    Vec3(0.85f, 0.35f, 0.65f), Vec3(-0.85f, 0.35f, 0.65f),
                    Vec3(-0.85f, -0.7f, -0.65f), Vec3(0.85f, -0.7f, -0.65f),
                    Vec3(0.85f, 0.35f, -0.65f), Vec3(-0.85f, 0.35f, -0.65f),
                    Vec3(0f, 1.05f, 0.65f), Vec3(0f, 1.05f, -0.65f)
                ).map { rotate(it, yawDeg, pitchDeg) }
                val p = cubeVerts.map { project(it, cx, cy, scale) }
                drawShadedQuad(actions, listOf(p[0], p[1], p[2], p[3]), Color(0xFF93C5FD), Color(0xFF1D4ED8))
                drawShadedQuad(actions, listOf(p[1], p[5], p[6], p[2]), Color(0xFF60A5FA), Color(0xFF1E40AF))
                drawShadedQuad(actions, listOf(p[3], p[2], p[8], p[3]), Color(0xFFFCA5A5), Color(0xFFDC2626))
                drawShadedQuad(actions, listOf(p[2], p[6], p[9], p[8]), Color(0xFFEF4444), Color(0xFFB91C1C))
                return "3D House rendered"
            }

            else -> {
                // Default: Rich shaded 3D Cube / Cuboid with painter's face sorting
                drawCastShadow(actions, cx, cy + scale * 1.15f, scale * 1.1f, scale * 0.25f)
                val sx = if (k.contains("cuboid") || k.contains("box")) 1.15f else 0.82f
                val sy = if (k.contains("cuboid") || k.contains("box")) 0.72f else 0.82f
                val sz = 0.82f
                val raw = listOf(
                    Vec3(-sx, -sy, sz), Vec3(sx, -sy, sz), Vec3(sx, sy, sz), Vec3(-sx, sy, sz),
                    Vec3(-sx, -sy, -sz), Vec3(sx, -sy, -sz), Vec3(sx, sy, -sz), Vec3(-sx, sy, -sz)
                )
                val rot = raw.map { rotate(it, yawDeg, pitchDeg) }
                val proj = rot.map { project(it, cx, cy, scale) }
                val faces = listOf(
                    listOf(0, 1, 2, 3), // front
                    listOf(1, 5, 6, 2), // right
                    listOf(3, 2, 6, 7), // top
                    listOf(4, 5, 6, 7), // back
                    listOf(0, 4, 7, 3), // left
                    listOf(0, 1, 5, 4)  // bottom
                )
                val sorted = faces.sortedBy { f -> f.map { rot[it].z }.average() }
                for (f in sorted.takeLast(3)) {
                    val vA = rot[f[1]] - rot[f[0]]
                    val vB = rot[f[2]] - rot[f[0]]
                    val nx = vA.y * vB.z - vA.z * vB.y
                    val ny = vA.z * vB.x - vA.x * vB.z
                    val nz = vA.x * vB.y - vA.y * vB.x
                    val nLen = sqrt((nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f))
                    val dot = ((nx / nLen) * lightDir.x + (ny / nLen) * lightDir.y + (nz / nLen) * lightDir.z + 1f) * 0.5f
                    drawShadedQuad(actions, f.map { proj[it] }, shadeColor(baseColor, dot), baseColor)
                }
                return "3D ${kindRaw.ifBlank { "Cube" }} rendered"
            }
        }
    }

    private operator fun Vec3.minus(other: Vec3) = Vec3(x - other.x, y - other.y, z - other.z)

    /**
     * Plots any 3D mathematical surface z = f(x, y) as a depth-colored 3D wireframe mesh with X, Y, Z axes.
     */
    fun draw3DSurface(
        actions: AgentActions,
        exprRaw: String,
        cx: Float,
        cy: Float,
        sizePx: Float = 280f,
        yawDeg: Float = 36f,
        pitchDeg: Float = 26f
    ) {
        val expr = exprRaw.trim().ifBlank { "sin(x)*cos(y)" }
        val scale = (sizePx * 0.42f).coerceIn(70f, 210f)
        val grid = 11
        val pts = Array(grid) { Array(grid) { Offset.Zero } }
        val zs = Array(grid) { FloatArray(grid) }

        var minZ = Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE
        for (i in 0 until grid) {
            val x = -2.2 + 4.4 * i / (grid - 1)
            for (j in 0 until grid) {
                val y = -2.2 + 4.4 * j / (grid - 1)
                val r = sqrt(x * x + y * y)
                val replaced = expr
                    .replace("r", "(${String.format("%.4f", r)})")
                val zVal = runCatching {
                    // Evaluate expression with x and y substituted
                    val sub = replaced
                        .replace(Regex("""\bx\b"""), "(${String.format("%.4f", x)})")
                        .replace(Regex("""\by\b"""), "(${String.format("%.4f", y)})")
                    MathEvaluator.evaluateRaw(sub) ?: (sin(r) / max(r, 0.35))
                }.getOrElse { sin(r) / max(r, 0.35) }
                val zf = zVal.toFloat().coerceIn(-2.5f, 2.5f)
                zs[i][j] = zf
                minZ = min(minZ, zf)
                maxZ = max(maxZ, zf)
            }
        }

        val zSpan = (maxZ - minZ).coerceAtLeast(0.2f)
        for (i in 0 until grid) {
            val nx = -1f + 2f * i / (grid - 1)
            for (j in 0 until grid) {
                val ny = -1f + 2f * j / (grid - 1)
                val nz = ((zs[i][j] - minZ) / zSpan - 0.5f) * 1.1f
                pts[i][j] = project(rotate(Vec3(nx, nz, ny), yawDeg, pitchDeg), cx, cy, scale)
            }
        }

        // 3D X, Y, Z axes
        val o = project(rotate(Vec3(0f, -0.55f, 0f), yawDeg, pitchDeg), cx, cy, scale)
        val axX = project(rotate(Vec3(1.25f, -0.55f, 0f), yawDeg, pitchDeg), cx, cy, scale)
        val axY = project(rotate(Vec3(0f, -0.55f, 1.25f), yawDeg, pitchDeg), cx, cy, scale)
        val axZ = project(rotate(Vec3(0f, 0.95f, 0f), yawDeg, pitchDeg), cx, cy, scale)
        actions.drawStroke(BoardStroke(System.nanoTime(), listOf(o, axX), Color(0xFFEF4444), 2.5f))
        actions.drawStroke(BoardStroke(System.nanoTime(), listOf(o, axY), Color(0xFF22C55E), 2.5f))
        actions.drawStroke(BoardStroke(System.nanoTime(), listOf(o, axZ), Color(0xFF2563EB), 2.5f))
        actions.drawText("X", axX + Offset(4f, -8f), Color(0xFFEF4444), 13f, true)
        actions.drawText("Y", axY + Offset(4f, -8f), Color(0xFF22C55E), 13f, true)
        actions.drawText("Z", axZ + Offset(4f, -18f), Color(0xFF2563EB), 13f, true)

        // Draw mesh lines colored by height
        for (i in 0 until grid) {
            val rowPts = (0 until grid).map { j -> pts[i][j] }
            val avgH = (0 until grid).map { j -> (zs[i][j] - minZ) / zSpan }.average().toFloat()
            val col = if (avgH > 0.55f) Color(0xFF0EA5E9) else Color(0xFF7C3AED)
            actions.drawStroke(BoardStroke(System.nanoTime(), rowPts, col, 2.3f))
        }
        for (j in 0 until grid) {
            val colPts = (0 until grid).map { i -> pts[i][j] }
            actions.drawStroke(BoardStroke(System.nanoTime(), colPts, Color(0xFF38BDF8), 2.0f, opacity = 0.75f))
        }
        actions.drawText("z = $expr", Offset(cx - 85f, cy - scale * 1.25f), Color(0xFF1D4ED8), 16f, true)
    }

    /**
     * Renders any custom 3D mesh from vertices "x,y,z;..." and edges "0-1,1-2,..."
     */
    fun drawCustom3DMesh(
        actions: AgentActions,
        verticesStr: String,
        edgesStr: String,
        cx: Float,
        cy: Float,
        sizePx: Float = 240f,
        yawDeg: Float = 30f,
        pitchDeg: Float = 20f,
        color: Color = Color(0xFF0EA5E9),
        label: String = ""
    ): Boolean {
        val verts = verticesStr.split(";").mapNotNull { token ->
            val parts = token.trim().split(",").mapNotNull { it.trim().toFloatOrNull() }
            if (parts.size >= 3) Vec3(parts[0], parts[1], parts[2]) else null
        }
        if (verts.size < 2) return false
        val maxAbs = verts.maxOf { max(kotlin.math.abs(it.x), max(kotlin.math.abs(it.y), kotlin.math.abs(it.z))) }.coerceAtLeast(0.5f)
        val scale = (sizePx * 0.44f) / maxAbs
        val proj = verts.map { project(rotate(it, yawDeg, pitchDeg), cx, cy, scale) }

        val edges = edgesStr.split(",").mapNotNull { e ->
            val ab = e.trim().split("-").mapNotNull { it.trim().toIntOrNull() }
            if (ab.size == 2 && ab[0] in proj.indices && ab[1] in proj.indices) ab[0] to ab[1] else null
        }
        if (edges.isEmpty()) {
            actions.drawStroke(BoardStroke(System.nanoTime(), proj, color, 3.6f))
        } else {
            for ((a, b) in edges) {
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(proj[a], proj[b]), color, 3.4f, isGeometric = true))
            }
        }
        if (label.isNotBlank()) {
            actions.drawText(label, Offset(cx - 75f, cy + sizePx * 0.56f), color, 15f, true)
        }
        return true
    }
}
