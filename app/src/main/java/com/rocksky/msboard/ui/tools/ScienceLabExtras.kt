package com.rocksky.msboard.ui.tools

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class BondAtom(
    val id: Long,
    val symbol: String,
    var xNorm: Float,
    var yNorm: Float,
    val valence: Int,
    val color: Color,
    val radiusDp: Float
)

data class BondLink(
    val aIdx: Int,
    val bIdx: Int,
    val order: Int, // 1=single, 2=double
    val isIonic: Boolean
)

data class ProjectileShot(
    var t: Float,
    val v0: Float,
    val angleDeg: Float,
    val gravity: Float,
    val active: Boolean
)

fun DrawScope.drawLabLabel(
    text: String,
    pos: Offset,
    color: Color = Color.White,
    sizePx: Float = 26f,
    bold: Boolean = true,
    alignCenter: Boolean = true
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toArgb()
        textSize = sizePx
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textAlign = if (alignCenter) Paint.Align.CENTER else Paint.Align.LEFT
    }
    drawContext.canvas.nativeCanvas.drawText(text, pos.x, pos.y, paint)
}

fun DrawScope.draw3DGlassBeaker(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    liquidLevelNorm: Float,
    liquidTopColor: Color,
    liquidBotColor: Color,
    time: Float,
    swirlBoost: Float = 0f,
    beakerImg: ImageBitmap? = null
) {
    val liqTopY = top + height * (1f - liquidLevelNorm.coerceIn(0.05f, 0.88f))
    val liqH = (top + height) - liqTopY

    // Base shadow + thick 3D glass floor reflection
    drawOval(
        color = Color(0x88000000),
        topLeft = Offset(left - 12f, top + height - 8f),
        size = Size(width + 24f, 30f)
    )
    drawRoundRect(
        color = Color(0x28E0F2FE),
        topLeft = Offset(left + 2f, top + 2f),
        size = Size(width - 4f, height - 4f),
        cornerRadius = CornerRadius(18f)
    )

    // Liquid body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(liquidTopColor, liquidBotColor)),
        topLeft = Offset(left + 7f, liqTopY),
        size = Size(width - 14f, liqH - 4f),
        cornerRadius = CornerRadius(14f)
    )

    // Animated meniscus wave
    val waveAmp = 4f + swirlBoost * 10f
    val meniscus = Path().apply {
        moveTo(left + 7f, liqTopY)
        quadraticBezierTo(
            left + width * 0.25f,
            liqTopY + sin(time * 5f) * waveAmp,
            left + width * 0.50f,
            liqTopY
        )
        quadraticBezierTo(
            left + width * 0.75f,
            liqTopY - sin(time * 5f) * waveAmp,
            left + width - 7f,
            liqTopY
        )
    }
    drawPath(meniscus, Color(0x99FFFFFF), style = Stroke(width = 3f))

    // Dual 3D specular glass reflections (left main + right edge glint)
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0x70FFFFFF), Color(0x18FFFFFF), Color.Transparent)),
        topLeft = Offset(left + 11f, top + 14f),
        size = Size(width * 0.16f, height - 28f),
        cornerRadius = CornerRadius(10f)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, Color(0x40BAE6FD))),
        topLeft = Offset(left + width * 0.86f, top + 18f),
        size = Size(width * 0.08f, height - 36f),
        cornerRadius = CornerRadius(8f)
    )
    // Thick 3D glass base
    drawRoundRect(
        color = Color(0x66BAE6FD),
        topLeft = Offset(left + 4f, top + height - 11f),
        size = Size(width - 8f, 9f),
        cornerRadius = CornerRadius(6f)
    )

    // Graduation ticks
    for (t in 1..4) {
        val ty = top + height * (t * 0.2f)
        drawLine(Color(0x88E2E8F0), Offset(left + 12f, ty), Offset(left + 30f, ty), strokeWidth = 2f)
    }

    if (beakerImg != null) {
        val imgW = (width / 0.69f).roundToInt().coerceAtLeast(40)
        val imgH = (height / 0.83f).roundToInt().coerceAtLeast(40)
        val imgLeft = (left - imgW * 0.154f).roundToInt()
        val imgTop = (top - imgH * 0.123f).roundToInt()
        drawImage(
            image = beakerImg,
            dstOffset = IntOffset(imgLeft, imgTop),
            dstSize = IntSize(imgW, imgH)
        )
    } else {
        // Glass wall outline + curved rim
        drawRoundRect(
            color = Color(0xCCBAE6FD),
            topLeft = Offset(left, top),
            size = Size(width, height),
            cornerRadius = CornerRadius(18f),
            style = Stroke(width = 4.5f)
        )
        drawOval(
            color = Color(0x99E0F2FE),
            topLeft = Offset(left - 2f, top - 9f),
            size = Size(width + 4f, 18f),
            style = Stroke(width = 3.5f)
        )
    }
}

// 1. SATURATED & SUPERSATURATED SOLUTION LAB (Class 9)
fun DrawScope.drawSaturatedSolutionLab(
    time: Float,
    soluteName: String,
    soluteColor: Color,
    addedGrams: Float,
    solubilityLimitG: Float,
    tempC: Float,
    burnerOn: Boolean,
    stirNormX: Float,
    stirBoost: Float,
    beakerImg: ImageBitmap? = null,
    bunsenImg: ImageBitmap? = null
) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.86f

    // 3D Lab Table
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0B1325))),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY)
    )

    // Tripod & Bunsen Burner underneath
    val bx = w * 0.34f
    val by = h * 0.24f
    val bw = w * 0.32f
    val bh = h * 0.46f
    val standY = by + bh

    drawLine(Color(0xFF64748B), Offset(bx + 18f, standY), Offset(bx + 4f, floorY), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color(0xFF64748B), Offset(bx + bw - 18f, standY), Offset(bx + bw - 4f, floorY), strokeWidth = 7f, cap = StrokeCap.Round)
    drawRect(Color(0xFF94A3B8), Offset(bx - 10f, standY), Size(bw + 20f, 8f))

    // 3D Studio Bunsen Burner
    val burnerX = w * 0.50f
    if (bunsenImg != null) {
        val bH = (floorY - standY + 14f).coerceAtLeast(56f).roundToInt()
        val bW = (bH * (383f / 512f)).roundToInt().coerceAtLeast(42)
        drawImage(
            image = bunsenImg,
            dstOffset = IntOffset((burnerX - bW * 0.50f).roundToInt(), (floorY - bH).roundToInt()),
            dstSize = IntSize(bW, bH)
        )
    } else {
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF1E293B), Color(0xFF475569), Color(0xFF0F172A))),
            topLeft = Offset(burnerX - 42f, floorY - 12f),
            size = Size(84f, 12f),
            cornerRadius = CornerRadius(6f)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFFCBD5E1), Color(0xFF334155))),
            topLeft = Offset(burnerX - 13f, floorY - 64f),
            size = Size(26f, 54f),
            cornerRadius = CornerRadius(5f)
        )
    }
    if (burnerOn) {
        val flH = 44f + sin(time * 18f) * 5.5f
        // Outer luminous blue-violet cone
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0x5538BDF8), Color.Transparent)),
            radius = 52f,
            center = Offset(burnerX, floorY - 82f)
        )
        val outerCone = Path().apply {
            moveTo(burnerX - 16f, floorY - 64f)
            quadraticBezierTo(burnerX - 12f, floorY - 64f - flH * 0.9f, burnerX + sin(time * 12f) * 3f, floorY - 64f - flH * 1.45f)
            quadraticBezierTo(burnerX + 12f, floorY - 64f - flH * 0.9f, burnerX + 16f, floorY - 64f)
            close()
        }
        drawPath(outerCone, Brush.verticalGradient(listOf(Color(0xAA60A5FA), Color(0xEE0284C7))))
        // Inner bright cyan-white reducing cone
        val innerCone = Path().apply {
            moveTo(burnerX - 8f, floorY - 64f)
            quadraticBezierTo(burnerX, floorY - 64f - flH * 0.95f, burnerX + 8f, floorY - 64f)
            close()
        }
        drawPath(innerCone, Color(0xFFE0F2FE))
    }

    // Solution color deepens with dissolved solute
    val dissolvedRatio = (min(addedGrams, solubilityLimitG) / max(1f, solubilityLimitG)).coerceIn(0f, 1f)
    val baseTop = Color(
        red = (0x38 + (soluteColor.red * 255f - 0x38) * dissolvedRatio * 0.7f) / 255f,
        green = (0xBD + (soluteColor.green * 255f - 0xBD) * dissolvedRatio * 0.7f) / 255f,
        blue = (0xF8 + (soluteColor.blue * 255f - 0xF8) * dissolvedRatio * 0.7f) / 255f,
        alpha = 0.65f + dissolvedRatio * 0.25f
    )
    val baseBot = baseTop.copy(alpha = 0.90f)

    draw3DGlassBeaker(bx, by, bw, bh, 0.70f, baseTop, baseBot, time, stirBoost, beakerImg)

    // Dissolved swirling particles
    val dissolvedCount = (dissolvedRatio * 28).roundToInt()
    for (i in 0 until dissolvedCount) {
        val angle = time * (1.8f + stirBoost * 5f) + i * 0.8f
        val px = bx + bw * 0.5f + cos(angle) * (bw * 0.35f) * (0.3f + (i % 5) * 0.14f)
        val py = by + bh * 0.42f + ((i * 19f) % (bh * 0.46f)) + sin(angle) * 6f
        drawCircle(soluteColor.copy(alpha = 0.85f), 4.5f, Offset(px, py))
    }

    // Excess Undissolved Crystals at bottom when Saturated/Supersaturated!
    val excessG = (addedGrams - solubilityLimitG).coerceAtLeast(0f)
    if (excessG > 0.5f) {
        val crystalCount = (excessG * 1.6f).roundToInt().coerceIn(4, 42)
        for (c in 0 until crystalCount) {
            val cx = bx + 22f + ((c * 37f) % (bw - 44f))
            val cy = by + bh - 14f - (c % 3) * 7f - (stirBoost * ((c % 4) * 18f))
            drawRoundRect(
                color = soluteColor,
                topLeft = Offset(cx, cy),
                size = Size(10f, 8f),
                cornerRadius = CornerRadius(2f)
            )
        }
    }

    // Draggable 3D Glass Stirring Rod
    val rodBottomX = bx + bw * stirNormX.coerceIn(0.18f, 0.82f)
    val rodTopX = rodBottomX + (stirNormX - 0.5f) * 40f
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color(0xCCE0F2FE), Color(0x77FFFFFF))),
        start = Offset(rodTopX, by - 55f),
        end = Offset(rodBottomX, by + bh - 24f),
        strokeWidth = 11f,
        cap = StrokeCap.Round
    )

    // Live Saturation Gauge on Right
    val gx = w * 0.78f
    val gy = h * 0.22f
    val gh = h * 0.52f
    drawRoundRect(Color(0xFF1E293B), Offset(gx, gy), Size(28f, gh), CornerRadius(14f))
    val fillFrac = (addedGrams / (solubilityLimitG * 1.35f)).coerceIn(0f, 1f)
    val barColor = when {
        addedGrams < solubilityLimitG * 0.96f -> Color(0xFF38BDF8)
        addedGrams <= solubilityLimitG * 1.04f -> Color(0xFF22C55E)
        else -> Color(0xFFF59E0B)
    }
    drawRoundRect(
        color = barColor,
        topLeft = Offset(gx + 3f, gy + gh * (1f - fillFrac)),
        size = Size(22f, gh * fillFrac),
        cornerRadius = CornerRadius(12f)
    )
    // Saturation Threshold line
    val satLineY = gy + gh * (1f - (1f / 1.35f))
    drawLine(Color.White, Offset(gx - 10f, satLineY), Offset(gx + 38f, satLineY), strokeWidth = 3f)
    drawLabLabel("Saturation", Offset(gx + 14f, satLineY - 12f), Color(0xFFFEF08A), 19f)
    drawLabLabel("${tempC.roundToInt()}°C", Offset(bx + bw * 0.5f, by - 16f), Color(0xFF7DD3FC), 22f)
    drawLabLabel(soluteName, Offset(bx + bw * 0.5f, by + bh + 30f), Color.White, 22f)
}

// 2. HAND-INTERACTIVE CHEMICAL BONDING 3D BUILDER (China-level)
fun computeBondsForAtoms(atoms: List<BondAtom>): Pair<List<BondLink>, String> {
    val links = mutableListOf<BondLink>()
    val usedSlots = IntArray(atoms.size) { 0 }
    val maxSlots = IntArray(atoms.size) { i ->
        when (atoms[i].symbol) {
            "H", "Cl", "Na" -> 1
            "O", "Mg" -> 2
            "N" -> 3
            "C" -> 4
            else -> 2
        }
    }

    for (i in atoms.indices) {
        for (j in i + 1 until atoms.size) {
            val d = hypot(atoms[i].xNorm - atoms[j].xNorm, atoms[i].yNorm - atoms[j].yNorm)
            if (d < 0.22f && usedSlots[i] < maxSlots[i] && usedSlots[j] < maxSlots[j]) {
                val a = atoms[i].symbol
                val b = atoms[j].symbol
                val isIonic = (a in setOf("Na", "Mg") && b in setOf("Cl", "O")) ||
                    (b in setOf("Na", "Mg") && a in setOf("Cl", "O"))
                val order = if ((a == "O" && b == "O") || (a == "C" && b == "O") || (a == "O" && b == "C") || (a == "Mg" && b == "O") || (a == "O" && b == "Mg")) {
                    min(2, min(maxSlots[i] - usedSlots[i], maxSlots[j] - usedSlots[j]))
                } else 1
                links.add(BondLink(i, j, order, isIonic))
                usedSlots[i] += order
                usedSlots[j] += order
            }
        }
    }

    // Identify formed molecule if bonded
    val bondedIndices = links.flatMap { listOf(it.aIdx, it.bIdx) }.toSet()
    val counts = bondedIndices.groupingBy { atoms[it].symbol }.eachCount()
    val formulaLabel = when {
        links.isEmpty() -> "Drag atoms close together to form 3D Chemical Bonds!"
        counts == mapOf("H" to 2, "O" to 1) -> "H₂O — Water (Polar Covalent • 104.5° Bent)"
        counts == mapOf("Na" to 1, "Cl" to 1) -> "NaCl — Sodium Chloride (Ionic Bond • e⁻ Transfer)"
        counts == mapOf("C" to 1, "O" to 2) -> "CO₂ — Carbon Dioxide (Double Covalent • Linear)"
        counts == mapOf("C" to 1, "H" to 4) -> "CH₄ — Methane (4 Single Covalent Bonds)"
        counts == mapOf("N" to 1, "H" to 3) -> "NH₃ — Ammonia (3 Covalent Bonds)"
        counts == mapOf("H" to 1, "Cl" to 1) -> "HCl — Hydrogen Chloride (Covalent Bond)"
        counts == mapOf("O" to 2) -> "O₂ — Oxygen Molecule (Double Covalent Bond)"
        counts == mapOf("H" to 2) -> "H₂ — Hydrogen Molecule (Single Covalent Bond)"
        counts == mapOf("Mg" to 1, "O" to 1) -> "MgO — Magnesium Oxide (Ionic Bond • 2e⁻ Transfer)"
        else -> {
            val f = counts.entries.joinToString("") { (k, v) -> if (v > 1) "$k$v" else k }
            "Bonded Structure: $f (${links.size} bond${if (links.size > 1) "s" else ""})"
        }
    }
    return links to formulaLabel
}

fun DrawScope.drawChemicalBondingLab(
    time: Float,
    atoms: List<BondAtom>,
    links: List<BondLink>
) {
    val w = size.width
    val h = size.height

    // Draw 3D Bond Cylinders + Shared / Transferred Electrons first
    for (link in links) {
        val a = atoms[link.aIdx]
        val b = atoms[link.bIdx]
        val p1 = Offset(w * a.xNorm, h * a.yNorm)
        val p2 = Offset(w * b.xNorm, h * b.yNorm)
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val nx = -dy / len
        val ny = dx / len

        if (link.isIonic) {
            // Dashed electrostatic attraction + animated electron transfer
            drawLine(
                color = Color(0xFFFACC15),
                start = p1,
                end = p2,
                strokeWidth = 5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            )
            val t = (time * 0.9f) % 1f
            val metalIsA = a.symbol in setOf("Na", "Mg")
            val fromP = if (metalIsA) p1 else p2
            val toP = if (metalIsA) p2 else p1
            val ex = fromP.x + (toP.x - fromP.x) * t
            val ey = fromP.y + (toP.y - fromP.y) * t
            drawCircle(Color(0xFF38BDF8), 7f, Offset(ex, ey))
        } else {
            // Single or Double 3D Covalent Bond Rods
            val offsets = if (link.order == 2) listOf(-9f, 9f) else listOf(0f)
            for (off in offsets) {
                val s = Offset(p1.x + nx * off, p1.y + ny * off)
                val e = Offset(p2.x + nx * off, p2.y + ny * off)
                drawLine(Color(0x9938BDF8), s, e, strokeWidth = 10f, cap = StrokeCap.Round)
                drawLine(Color(0xFFE0F2FE), s, e, strokeWidth = 4f, cap = StrokeCap.Round)
            }
            // Shared electron pair orbiting bond midpoint
            val mid = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
            val eOff = sin(time * 6f) * 10f
            drawCircle(Color(0xFFFDE047), 5.5f, Offset(mid.x + nx * eOff, mid.y + ny * eOff))
            drawCircle(Color(0xFFFDE047), 5.5f, Offset(mid.x - nx * eOff, mid.y - ny * eOff))
        }
    }

    // Draw 3D Shaded Atoms + Orbiting Valence Shell
    for (atom in atoms) {
        val center = Offset(w * atom.xNorm, h * atom.yNorm)
        val r = atom.radiusDp

        // Outer valence orbital ring
        drawCircle(
            color = atom.color.copy(alpha = 0.35f),
            radius = r + 16f,
            center = center,
            style = Stroke(width = 2f)
        )
        for (e in 0 until atom.valence) {
            val ang = time * 2.2f + e * (2f * PI.toFloat() / atom.valence)
            val ep = Offset(center.x + cos(ang) * (r + 16f), center.y + sin(ang) * (r + 16f))
            drawCircle(Color(0xFF7DD3FC), 4.5f, ep)
        }

        // 3D Atom Sphere
        drawCircle(Color(0x55000000), r + 3f, Offset(center.x + 5f, center.y + 7f))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, atom.color, atom.color.copy(alpha = 0.65f)),
                center = Offset(center.x - r * 0.35f, center.y - r * 0.35f),
                radius = r * 1.45f
            ),
            radius = r,
            center = center
        )
        drawLabLabel(atom.symbol, Offset(center.x, center.y + 9f), Color(0xFF0F172A), 26f)
    }
}

// 3. TITRATION & NEUTRALIZATION LAB (Class 10)
fun DrawScope.drawTitrationLab(
    time: Float,
    baseAddedMl: Float,
    endpointMl: Float,
    dripping: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f

    // 3D Burette on top
    val burTop = h * 0.10f
    val burH = h * 0.36f
    drawRoundRect(Color(0x33FFFFFF), Offset(cx - 14f, burTop), Size(28f, burH), CornerRadius(8f))
    val remFrac = (1f - baseAddedMl / 50f).coerceIn(0.08f, 0.95f)
    drawRoundRect(
        Color(0x8838BDF8),
        Offset(cx - 11f, burTop + burH * (1f - remFrac)),
        Size(22f, burH * remFrac),
        CornerRadius(6f)
    )
    drawRoundRect(Color(0xCCFFFFFF), Offset(cx - 14f, burTop), Size(28f, burH), CornerRadius(8f), style = Stroke(width = 3f))
    // Stopcock valve
    drawRoundRect(Color(0xFFEF4444), Offset(cx - 22f, burTop + burH - 12f), Size(44f, 12f), CornerRadius(6f))

    if (dripping) {
        val dy = burTop + burH + ((time * 180f) % (h * 0.22f))
        drawCircle(Color(0xFF7DD3FC), 6f, Offset(cx, dy))
    }

    // 3D Conical Flask below
    val flaskTop = h * 0.52f
    val flaskBot = h * 0.86f
    val isPink = baseAddedMl >= endpointMl
    val liqColor = if (isPink) Color(0xFFEC4899) else Color(0x55BAE6FD)
    val flaskPath = Path().apply {
        moveTo(cx - 22f, flaskTop)
        lineTo(cx + 22f, flaskTop)
        lineTo(cx + 95f, flaskBot)
        lineTo(cx - 95f, flaskBot)
        close()
    }
    val liqPath = Path().apply {
        moveTo(cx - 58f, flaskTop + (flaskBot - flaskTop) * 0.45f)
        lineTo(cx + 58f, flaskTop + (flaskBot - flaskTop) * 0.45f)
        lineTo(cx + 92f, flaskBot - 4f)
        lineTo(cx - 92f, flaskBot - 4f)
        close()
    }
    drawPath(liqPath, liqColor.copy(alpha = 0.85f))
    drawPath(flaskPath, Color(0xCCFFFFFF), style = Stroke(width = 4f))
    drawLabLabel(
        if (isPink) "Endpoint Reached! (Pink Phenolphthalein)" else "Acidic HCl (Colorless)",
        Offset(cx, flaskBot + 30f),
        if (isPink) Color(0xFFF472B6) else Color(0xFFBAE6FD),
        22f
    )
}

// 4. PROJECTILE MOTION & GRAVITY LAB (Class 9/10)
fun DrawScope.drawProjectileMotionLab(
    angleDeg: Float,
    velocity: Float,
    gravity: Float,
    shot: ProjectileShot
) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.84f
    val origin = Offset(w * 0.12f, floorY - 18f)

    // Ground
    drawRect(Color(0xFF1E293B), Offset(0f, floorY), Size(w, h - floorY))

    // Predicted parabolic arc
    val rad = angleDeg * (PI / 180.0).toFloat()
    val scale = 2.6f
    val vx = velocity * cos(rad)
    val vy = velocity * sin(rad)
    val tFlight = (2f * vy) / gravity
    val path = Path()
    for (i in 0..48) {
        val ti = tFlight * (i / 48f)
        val px = origin.x + vx * ti * scale
        val py = origin.y - (vy * ti - 0.5f * gravity * ti * ti) * scale
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    drawPath(path, Color(0x6638BDF8), style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))))

    // 3D Cannon Barrel + Carriage Wheel
    val barrelEnd = Offset(origin.x + cos(rad) * 66f, origin.y - sin(rad) * 66f)
    drawLine(Color(0xFF1E293B), origin, barrelEnd, strokeWidth = 26f, cap = StrokeCap.Round)
    drawLine(Color(0xFF94A3B8), origin, barrelEnd, strokeWidth = 18f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFF59E0B), 10f, barrelEnd, style = Stroke(width = 3f))
    // Wooden-brass carriage wheel
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF92400E), Color(0xFF451A03))),
        radius = 22f,
        center = Offset(origin.x, floorY - 18f)
    )
    drawCircle(Color(0xFFD97706), 22f, Offset(origin.x, floorY - 18f), style = Stroke(width = 4f))
    drawCircle(Color(0xFFCBD5E1), 7f, Offset(origin.x, floorY - 18f))

    // Flying 3D Cannonball
    if (shot.active) {
        val sRad = shot.angleDeg * (PI / 180.0).toFloat()
        val svx = shot.v0 * cos(sRad)
        val svy = shot.v0 * sin(sRad)
        val bx = origin.x + svx * shot.t * scale
        val by = origin.y - (svy * shot.t - 0.5f * shot.gravity * shot.t * shot.t) * scale
        if (by <= floorY) {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFFEF08A), Color(0xFFF97316))),
                radius = 13f,
                center = Offset(bx, by)
            )
        }
    }
}

// 5. CONCAVE MIRROR & RAY OPTICS (Class 10)
fun DrawScope.drawConcaveMirrorLab(
    time: Float,
    objXNorm: Float,
    candleImg: ImageBitmap? = null
) {
    val w = size.width
    val h = size.height
    val axisY = h * 0.54f
    val poleX = w * 0.80f
    val fPx = w * 0.16f
    val focusX = poleX - fPx
    val centerX = poleX - 2f * fPx

    // Principal axis
    drawLine(Color(0x8894A3B8), Offset(w * 0.05f, axisY), Offset(poleX + 24f, axisY), strokeWidth = 2.5f)
    drawCircle(Color(0xFF38BDF8), 6f, Offset(focusX, axisY))
    drawCircle(Color(0xFFF59E0B), 6f, Offset(centerX, axisY))
    drawLabLabel("F", Offset(focusX, axisY + 26f), Color(0xFF38BDF8), 22f)
    drawLabLabel("C", Offset(centerX, axisY + 26f), Color(0xFFF59E0B), 22f)
    drawLabLabel("P", Offset(poleX + 16f, axisY + 26f), Color.White, 22f)

    // 3D Curved Concave Mirror
    drawArc(
        color = Color(0xFF7DD3FC),
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(poleX - 180f, axisY - 190f),
        size = Size(180f, 380f),
        style = Stroke(width = 9f, cap = StrokeCap.Round)
    )

    // Object Candle (Studio 3D Candle Sprite + Live Flame)
    val objX = w * objXNorm
    val objH = h * 0.22f
    val objTopY = axisY - objH
    if (candleImg != null) {
        val cDstH = (objH / 0.756f).roundToInt().coerceAtLeast(36)
        val cDstW = (cDstH * (327f / 512f)).roundToInt().coerceAtLeast(22)
        val cLeft = (objX - cDstW * 0.572f).roundToInt()
        val cTop = (axisY - cDstH).roundToInt()
        drawImage(candleImg, dstOffset = IntOffset(cLeft, cTop), dstSize = IntSize(cDstW, cDstH))
        val sway = sin(time * 14f) * 3f
        drawCircle(Color(0x55FBBF24), 24f, Offset(objX + sway, objTopY - 8f))
        drawOval(Color(0xFFFB923C), Offset(objX - 6f + sway * 0.5f, objTopY - 18f), Size(12f, 20f))
        drawCircle(Color.White, 4.5f, Offset(objX + sway * 0.4f, objTopY - 8f))
    } else {
        drawLine(Color(0xFFEF4444), Offset(objX, axisY), Offset(objX, objTopY), strokeWidth = 7f, cap = StrokeCap.Round)
        drawCircle(Color(0xFFFDE047), 9f, Offset(objX, objTopY))
    }

    // Mirror formula: 1/v = 1/f - 1/u
    val u = poleX - objX
    val v = if (abs(u - fPx) < 5f) 2400f else (u * fPx) / (u - fPx)
    val imgX = poleX - v
    val m = -v / u
    val imgTopY = axisY - objH * m

    // Ray 1: Parallel -> reflects through F
    drawLine(Color(0xFFFACC15), Offset(objX, objTopY), Offset(poleX, objTopY), strokeWidth = 3f)
    val slope = (axisY - objTopY) / (focusX - poleX)
    val rayEndX = w * 0.06f
    drawLine(Color(0xFFFACC15), Offset(poleX, objTopY), Offset(rayEndX, objTopY + slope * (rayEndX - poleX)), strokeWidth = 3f)

    // Ray 2: Through Pole (angle of incidence = reflection)
    drawLine(Color(0xFF34D399), Offset(objX, objTopY), Offset(poleX, axisY), strokeWidth = 3f)
    val rSlope = (axisY - objTopY) / (poleX - objX)
    drawLine(Color(0xFF34D399), Offset(poleX, axisY), Offset(rayEndX, axisY + rSlope * (poleX - rayEndX)), strokeWidth = 3f)

    if (imgX in w * 0.05f..w * 0.94f && abs(imgTopY - axisY) < h * 0.44f) {
        drawLine(Color(0xFFF43F5E), Offset(imgX, axisY), Offset(imgX, imgTopY), strokeWidth = 6f, cap = StrokeCap.Round)
        drawCircle(Color(0xFFF43F5E), 8f, Offset(imgX, imgTopY))
    }
}
