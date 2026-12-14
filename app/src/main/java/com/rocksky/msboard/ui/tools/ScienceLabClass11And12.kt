package com.rocksky.msboard.ui.tools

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

// 1. CLASS 11 PHYSICS: KEPLER & SATELLITE ORBIT
fun DrawScope.drawGravityOrbitLab(time: Float, launchVelKms: Float) {
    val w = size.width
    val h = size.height
    val cx = w * 0.44f
    val cy = h * 0.50f

    // Starfield background
    for (s in 0..45) {
        val sx = ((s * 173f + 41f) % w)
        val sy = ((s * 97f + 29f) % h)
        val twinkle = 0.35f + 0.5f * sin(time * 2.5f + s)
        drawCircle(Color.White.copy(alpha = twinkle), 1.5f + (s % 2), Offset(sx, sy))
    }

    // Orbit eccentricity based on velocity (7.9 km/s = circular, 7.9..11.2 = elliptical, >=11.2 = escape)
    val earthR = min(w, h) * 0.13f
    val isEscape = launchVelKms >= 11.2f
    val ecc = ((launchVelKms - 7.9f) / 3.3f).coerceIn(-0.25f, 0.72f)
    val a = earthR * (2.3f + max(0f, ecc) * 1.9f)
    val b = a * (1f - abs(ecc) * 0.55f)
    val focusOffset = a * ecc * 0.55f

    if (!isEscape) {
        // Orbit ellipse
        drawOval(
            color = Color(0x5538BDF8),
            topLeft = Offset(cx + focusOffset - a, cy - b),
            size = Size(a * 2f, b * 2f),
            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)))
        )
    } else {
        // Hyperbolic escape arc
        val escPath = Path().apply {
            moveTo(cx, cy - earthR * 2.1f)
            quadraticBezierTo(cx + a * 0.9f, cy - b * 0.8f, w * 0.96f, h * 0.14f)
        }
        drawPath(escPath, Color(0x88F97316), style = Stroke(width = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f))))
    }

    // 3D Earth with atmospheric glow
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0x5538BDF8), Color.Transparent), center = Offset(cx, cy), radius = earthR * 1.45f),
        radius = earthR * 1.45f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF0F172A)),
            center = Offset(cx - earthR * 0.3f, cy - earthR * 0.3f),
            radius = earthR * 1.35f
        ),
        radius = earthR,
        center = Offset(cx, cy)
    )
    // Continents
    drawOval(Color(0xAA22C55E), Offset(cx - earthR * 0.45f, cy - earthR * 0.35f), Size(earthR * 0.55f, earthR * 0.38f))
    drawOval(Color(0xAA16A34A), Offset(cx + earthR * 0.12f, cy + earthR * 0.05f), Size(earthR * 0.42f, earthR * 0.45f))
    drawLabLabel("Earth", Offset(cx, cy + earthR + 24f), Color(0xFF93C5FD), 20f)

    // Animated Satellite
    val satPos = if (!isEscape) {
        val theta = time * (1.2f + (7.9f / launchVelKms.coerceAtLeast(4f)) * 0.4f)
        Offset(cx + focusOffset + cos(theta) * a, cy + sin(theta) * b)
    } else {
        val t = (time * 0.38f) % 1f
        Offset(cx + t * (w * 0.52f), cy - earthR * 2.1f - t * t * h * 0.25f)
    }

    // Gravity vector toward Earth
    val dirX = cx - satPos.x
    val dirY = cy - satPos.y
    val dist = hypot(dirX, dirY).coerceAtLeast(1f)
    drawLine(Color(0xFFF43F5E), satPos, Offset(satPos.x + (dirX / dist) * 44f, satPos.y + (dirY / dist) * 44f), strokeWidth = 3.5f, cap = StrokeCap.Round)

    // Satellite body + solar panels
    drawRect(Color(0xFF38BDF8), Offset(satPos.x - 26f, satPos.y - 6f), Size(18f, 12f))
    drawRect(Color(0xFF38BDF8), Offset(satPos.x + 8f, satPos.y - 6f), Size(18f, 12f))
    drawCircle(Color(0xFFFACC15), 9f, satPos)

    val modeLabel = when {
        launchVelKms < 7.8f -> "Sub-orbital / Decay"
        launchVelKms < 8.4f -> "Circular Orbit (v ≈ 7.9 km/s)"
        launchVelKms < 11.2f -> "Elliptical Orbit (Kepler's 1st Law)"
        else -> "Escape Trajectory (v ≥ 11.2 km/s)"
    }
    drawLabLabel(modeLabel, Offset(w * 0.5f, h * 0.10f), Color(0xFFFEF08A), 22f)
}

// 2. CLASS 12 PHYSICS: YOUNG'S DOUBLE SLIT INTERFERENCE
fun DrawScope.drawWaveInterferenceLab(time: Float, slitSepMm: Float, wavelengthNm: Float) {
    val w = size.width
    val h = size.height
    val wallX = w * 0.26f
    val screenX = w * 0.84f
    val slitGap = h * (0.08f + (slitSepMm - 0.5f) * 0.08f).coerceIn(0.08f, 0.28f)
    val s1 = Offset(wallX, h * 0.50f - slitGap)
    val s2 = Offset(wallX, h * 0.50f + slitGap)

    // Incident plane wave from left
    val waveSpeed = 75f
    val waveLenPx = 22f + ((wavelengthNm - 400f) / 300f) * 20f
    val beamCol = when {
        wavelengthNm < 470f -> Color(0xFF8B5CF6)
        wavelengthNm < 520f -> Color(0xFF38BDF8)
        wavelengthNm < 590f -> Color(0xFF22C55E)
        wavelengthNm < 630f -> Color(0xFFFACC15)
        else -> Color(0xFFEF4444)
    }

    for (i in 0..5) {
        val x = ((time * waveSpeed + i * waveLenPx) % (wallX - 20f)) + 15f
        drawLine(beamCol.copy(alpha = 0.65f), Offset(x, h * 0.22f), Offset(x, h * 0.78f), strokeWidth = 3f)
    }

    // Slit Barrier
    drawLine(Color(0xFF94A3B8), Offset(wallX, h * 0.12f), Offset(wallX, s1.y - 12f), strokeWidth = 10f)
    drawLine(Color(0xFF94A3B8), Offset(wallX, s1.y + 12f), Offset(wallX, s2.y - 12f), strokeWidth = 10f)
    drawLine(Color(0xFF94A3B8), Offset(wallX, s2.y + 12f), Offset(wallX, h * 0.88f), strokeWidth = 10f)

    // Circular Huygens wavelets from S1 & S2
    val maxR = (screenX - wallX)
    val rings = (maxR / waveLenPx).toInt().coerceIn(5, 16)
    for (rIdx in 0..rings) {
        val r = ((time * waveSpeed + rIdx * waveLenPx) % maxR)
        val alpha = (1f - r / maxR).coerceIn(0.08f, 0.70f)
        drawArc(beamCol.copy(alpha = alpha), -75f, 150f, false, Offset(s1.x - r, s1.y - r), Size(r * 2f, r * 2f), style = Stroke(2.5f))
        drawArc(beamCol.copy(alpha = alpha), -75f, 150f, false, Offset(s2.x - r, s2.y - r), Size(r * 2f, r * 2f), style = Stroke(2.5f))
    }

    // Interference Fringe Screen on right
    drawRect(Color(0xFF0F172A), Offset(screenX, h * 0.12f), Size(28f, h * 0.76f))
    val steps = 48
    val stepH = (h * 0.74f) / steps
    for (k in 0 until steps) {
        val py = h * 0.13f + k * stepH
        val dy = py - h * 0.50f
        val pathDiff = abs(hypot(screenX - s1.x, py - s1.y) - hypot(screenX - s2.x, py - s2.y))
        val phase = (pathDiff / waveLenPx) * 2f * PI.toFloat()
        val intensity = ((1f + cos(phase)) * 0.5f).coerceIn(0.04f, 1f)
        drawRect(beamCol.copy(alpha = intensity), Offset(screenX + 3f, py), Size(22f, stepH + 1f))
    }
    drawLabLabel("S₁", Offset(wallX - 24f, s1.y + 8f), Color.White, 20f)
    drawLabLabel("S₂", Offset(wallX - 24f, s2.y + 8f), Color.White, 20f)
    drawLabLabel("Interference Fringes", Offset(screenX + 14f, h * 0.08f), Color(0xFFFEF08A), 19f)
}

// 3. CLASS 12 PHYSICS: PHOTOELECTRIC EFFECT
fun DrawScope.drawPhotoelectricEffectLab(time: Float, freqThz: Float, intensityPct: Float) {
    val w = size.width
    val h = size.height

    // Vacuum quartz tube
    val tubeLeft = w * 0.20f
    val tubeTop = h * 0.24f
    val tubeW = w * 0.60f
    val tubeH = h * 0.46f
    drawRoundRect(Color(0x22E0F2FE), Offset(tubeLeft, tubeTop), Size(tubeW, tubeH), CornerRadius(90f))
    drawRoundRect(Color(0xAA93C5FD), Offset(tubeLeft, tubeTop), Size(tubeW, tubeH), CornerRadius(90f), style = Stroke(4f))

    // Metal Cathode (Left) & Collector Anode (Right)
    val catX = tubeLeft + 44f
    val anoX = tubeLeft + tubeW - 44f
    drawRoundRect(Color(0xFF94A3B8), Offset(catX - 10f, tubeTop + 40f), Size(20f, tubeH - 80f), CornerRadius(8f))
    drawRoundRect(Color(0xFFCBD5E1), Offset(anoX - 8f, tubeTop + 48f), Size(16f, tubeH - 96f), CornerRadius(8f))

    // Light beam color from frequency (450 THz Red -> 1100 THz UV)
    val beamColor = when {
        freqThz < 520f -> Color(0xFFEF4444)
        freqThz < 600f -> Color(0xFFFACC15)
        freqThz < 680f -> Color(0xFF22C55E)
        freqThz < 760f -> Color(0xFF38BDF8)
        else -> Color(0xFFA855F7)
    }

    // Photon packets raining onto cathode
    val lightSrc = Offset(w * 0.46f, h * 0.08f)
    drawCircle(beamColor.copy(alpha = 0.85f), 20f, lightSrc)
    val photonCount = (3 + (intensityPct * 7f).roundToInt()).coerceIn(3, 10)
    for (p in 0 until photonCount) {
        val prog = ((time * 1.4f + p / photonCount.toFloat()) % 1f)
        val px = lightSrc.x + (catX - lightSrc.x) * prog
        val py = lightSrc.y + (tubeTop + tubeH * (0.28f + (p % 4) * 0.14f) - lightSrc.y) * prog
        drawCircle(beamColor, 7f, Offset(px, py))
        drawCircle(Color.White, 3f, Offset(px, py))
    }

    // Threshold frequency f0 = 620 THz (Sodium/Zinc plate)
    val ejected = freqThz >= 620f
    if (ejected) {
        val keNorm = ((freqThz - 620f) / 480f).coerceIn(0.15f, 1.2f)
        val eCount = (2 + (intensityPct * 9f).roundToInt()).coerceIn(2, 11)
        for (e in 0 until eCount) {
            val prog = ((time * (0.9f + keNorm * 1.5f) + e / eCount.toFloat()) % 1f)
            val ex = catX + 12f + (anoX - catX - 24f) * prog
            val ey = tubeTop + tubeH * (0.24f + ((e * 0.17f) % 0.52f)) + sin(prog * 6f + e) * 10f
            drawCircle(Color(0xFF38BDF8), 7f, Offset(ex, ey))
            drawLabLabel("e⁻", Offset(ex, ey - 12f), Color(0xFF7DD3FC), 16f)
        }
    }

    // External circuit + Microammeter
    val botY = h * 0.82f
    drawLine(Color(0xFF64748B), Offset(catX, tubeTop + tubeH - 36f), Offset(catX, botY), strokeWidth = 5f)
    drawLine(Color(0xFF64748B), Offset(anoX, tubeTop + tubeH - 44f), Offset(anoX, botY), strokeWidth = 5f)
    drawLine(Color(0xFF64748B), Offset(catX, botY), Offset(anoX, botY), strokeWidth = 5f)

    drawCircle(Color(0xFF0F172A), 28f, Offset(w * 0.50f, botY))
    drawCircle(if (ejected) Color(0xFF22C55E) else Color(0xFF475569), 28f, Offset(w * 0.50f, botY), style = Stroke(4f))
    val currentMa = if (ejected) (intensityPct * 12f * ((freqThz - 550f) / 550f)).coerceAtLeast(0.4f) else 0f
    drawLabLabel("μA: ${"%.1f".format(currentMa)}", Offset(w * 0.50f, botY + 8f), Color.White, 17f)
    drawLabLabel(
        if (ejected) "Photoelectrons Ejected! (hν > Φ₀)" else "Below Threshold Frequency (No Emission)",
        Offset(w * 0.50f, h * 0.16f),
        if (ejected) Color(0xFF4ADE80) else Color(0xFFFCA5A5),
        20f
    )
}

// 4. CLASS 11 CHEMISTRY: IDEAL GAS LAW (PV = nRT)
fun DrawScope.drawIdealGasLawLab(time: Float, tempK: Float, pistonNormY: Float) {
    val w = size.width
    val h = size.height
    val cx = w * 0.42f
    val cylW = w * 0.34f
    val cylLeft = cx - cylW * 0.5f
    val cylTop = h * 0.18f
    val cylBot = h * 0.84f
    val pistonY = (h * pistonNormY.coerceIn(0.24f, 0.62f))

    // Chamber walls
    drawRoundRect(Color(0x2238BDF8), Offset(cylLeft, cylTop), Size(cylW, cylBot - cylTop), CornerRadius(14f))
    drawRoundRect(Color(0xCC94A3B8), Offset(cylLeft, cylTop), Size(cylW, cylBot - cylTop), CornerRadius(14f), style = Stroke(6f))

    // Speed-colored gas molecules inside [pistonY + 14 .. cylBot - 10]
    val speed = 0.6f + (tempK - 200f) / 350f
    val molColor = when {
        tempK < 280f -> Color(0xFF38BDF8)
        tempK < 420f -> Color(0xFFFACC15)
        else -> Color(0xFFEF4444)
    }
    val spanH = (cylBot - pistonY - 30f).coerceAtLeast(30f)
    for (m in 0..22) {
        val mx = cylLeft + 22f + abs(sin(time * speed * (1.3f + (m % 5) * 0.3f) + m * 2.1f)) * (cylW - 44f)
        val my = pistonY + 18f + abs(cos(time * speed * (1.1f + (m % 4) * 0.35f) + m * 1.7f)) * spanH
        drawCircle(molColor, 7f, Offset(mx, my))
        drawCircle(Color.White.copy(alpha = 0.5f), 2.5f, Offset(mx - 2f, my - 2f))
    }

    // 3D Heavy Piston & Handle
    drawLine(Color(0xFFCBD5E1), Offset(cx, h * 0.06f), Offset(cx, pistonY), strokeWidth = 14f, cap = StrokeCap.Round)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF64748B))),
        topLeft = Offset(cylLeft + 4f, pistonY - 12f),
        size = Size(cylW - 8f, 22f),
        cornerRadius = CornerRadius(6f)
    )

    // Analog Pressure Gauge on Right
    val gx = w * 0.78f
    val gy = h * 0.44f
    val gr = min(w, h) * 0.14f
    drawCircle(Color(0xFF0F172A), gr, Offset(gx, gy))
    drawCircle(Color(0xFF38BDF8), gr, Offset(gx, gy), style = Stroke(5f))
    val volFrac = ((cylBot - pistonY) / (cylBot - cylTop)).coerceIn(0.2f, 1.0f)
    val pressureAtm = ((tempK / 300f) / volFrac).coerceIn(0.4f, 6.0f)
    val needleAngle = (-135f + (pressureAtm / 6f) * 270f) * PI.toFloat() / 180f
    drawLine(
        Color(0xFFEF4444),
        Offset(gx, gy),
        Offset(gx + cos(needleAngle) * gr * 0.72f, gy + sin(needleAngle) * gr * 0.72f),
        strokeWidth = 4.5f,
        cap = StrokeCap.Round
    )
    drawCircle(Color.White, 6f, Offset(gx, gy))
    drawLabLabel("${"%.2f".format(pressureAtm)} atm", Offset(gx, gy + gr + 26f), Color(0xFFFEF08A), 22f)
    drawLabLabel("T = ${tempK.roundToInt()} K", Offset(cx, cylBot + 28f), Color(0xFF7DD3FC), 22f)
}

// 5. CLASS 11 CHEMISTRY: FLAME TEST & ATOMIC EMISSION SPECTRA
fun DrawScope.drawFlameTestSpectroscopy(
    time: Float,
    ionIdx: Int,
    bunsenImg: ImageBitmap
) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.86f
    drawRect(Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090F1D))), Offset(0f, floorY), Size(w, h - floorY))

    val (ionName, flameOuter, flameInner, specPos) = when (ionIdx) {
        0 -> listOf("Na⁺ (Sodium) — Golden Yellow", Color(0xFFFACC15), Color(0xFFFEF08A), 0.56f)
        1 -> listOf("K⁺ (Potassium) — Lilac / Violet", Color(0xFFC084FC), Color(0xFFF3E8FF), 0.16f)
        2 -> listOf("Cu²⁺ (Copper) — Blue-Green", Color(0xFF10B981), Color(0xFF6EE7B7), 0.42f)
        3 -> listOf("Ca²⁺ (Calcium) — Brick Red", Color(0xFFF97316), Color(0xFFFED7AA), 0.68f)
        4 -> listOf("Ba²⁺ (Barium) — Apple Green", Color(0xFF84CC16), Color(0xFFD9F99D), 0.47f)
        else -> listOf("Li⁺ (Lithium) — Crimson Red", Color(0xFFEF4444), Color(0xFFFCA5A5), 0.78f)
    }
    val outerCol = flameOuter as Color
    val innerCol = flameInner as Color
    val lineFrac = specPos as Float

    // Studio 3D Bunsen Burner
    val burnerH = (h * 0.46f).roundToInt().coerceAtLeast(80)
    val burnerW = (burnerH * (383f / 512f)).roundToInt().coerceAtLeast(60)
    val burnerCx = w * 0.44f
    val burnerLeft = (burnerCx - burnerW * 0.50f).roundToInt()
    val burnerTop = (floorY - burnerH).roundToInt()
    drawOval(Color(0x88000000), Offset(burnerCx - burnerW * 0.48f, floorY - 10f), Size(burnerW * 0.96f, 20f))
    drawImage(bunsenImg, dstOffset = IntOffset(burnerLeft, burnerTop), dstSize = IntSize(burnerW, burnerH))

    // Realistic Colored Flame right at burner nozzle
    val nozzleX = burnerCx - burnerW * 0.03f
    val nozzleY = burnerTop + burnerH * 0.06f
    val sway = sin(time * 14f) * 6f
    val flH = h * 0.30f
    drawCircle(
        brush = Brush.radialGradient(listOf(outerCol.copy(alpha = 0.48f), Color.Transparent)),
        radius = flH * 0.85f,
        center = Offset(nozzleX, nozzleY - flH * 0.45f)
    )
    val outerFlame = Path().apply {
        moveTo(nozzleX - 18f, nozzleY)
        quadraticBezierTo(nozzleX - 28f, nozzleY - flH * 0.48f, nozzleX + sway, nozzleY - flH)
        quadraticBezierTo(nozzleX + 28f, nozzleY - flH * 0.48f, nozzleX + 18f, nozzleY)
        close()
    }
    drawPath(outerFlame, Brush.verticalGradient(listOf(innerCol, outerCol)))
    val innerFlame = Path().apply {
        moveTo(nozzleX - 9f, nozzleY)
        quadraticBezierTo(nozzleX, nozzleY - flH * 0.62f, nozzleX + 9f, nozzleY)
        close()
    }
    drawPath(innerFlame, Color(0xDD38BDF8))

    // Platinum Wire Loop holding sample in flame
    drawLine(Color(0xFF94A3B8), Offset(w * 0.14f, nozzleY - flH * 0.36f), Offset(nozzleX, nozzleY - flH * 0.42f), strokeWidth = 5f, cap = StrokeCap.Round)
    drawCircle(outerCol, 10f, Offset(nozzleX, nozzleY - flH * 0.42f), style = Stroke(3.5f))

    // Emission Spectrum Bar on Right
    val spX = w * 0.74f; val spY = h * 0.18f; val spW = w * 0.20f; val spH = 44f
    drawRect(Color(0xFF050811), Offset(spX, spY), Size(spW, spH))
    drawRect(Color(0xFF334155), Offset(spX, spY), Size(spW, spH), style = Stroke(2.5f))
    val lx = spX + spW * lineFrac
    drawLine(outerCol, Offset(lx, spY + 3f), Offset(lx, spY + spH - 3f), strokeWidth = 5f)
    drawLine(Color.White, Offset(lx, spY + 6f), Offset(lx, spY + spH - 6f), strokeWidth = 2f)
    drawLabLabel("Emission Line", Offset(spX + spW * 0.5f, spY - 12f), Color(0xFFCBD5E1), 18f)
    drawLabLabel(ionName as String, Offset(w * 0.50f, h * 0.10f), outerCol, 24f)
}

// 6. CLASS 12 CHEMISTRY: DANIELL GALVANIC CELL (Zn | ZnSO4 || CuSO4 | Cu)
fun DrawScope.drawDaniellCellLab(time: Float, circuitOn: Boolean, beakerImg: ImageBitmap) {
    val w = size.width
    val h = size.height
    val bw = w * 0.24f
    val bh = h * 0.44f
    val by = h * 0.40f
    val leftBx = w * 0.14f
    val rightBx = w * 0.62f

    // Left Half-Cell (Zn in ZnSO4 - clear pale blue/grey)
    draw3DGlassBeaker(leftBx, by, bw, bh, 0.72f, Color(0x66CBD5E1), Color(0x8894A3B8), time, 0f, beakerImg)
    // Right Half-Cell (Cu in CuSO4 - rich blue)
    draw3DGlassBeaker(rightBx, by, bw, bh, 0.72f, Color(0xAA38BDF8), Color(0xCC0284C7), time, 0f, beakerImg)

    // Electrodes
    val znX = leftBx + bw * 0.38f
    val cuX = rightBx + bw * 0.62f
    drawRoundRect(Color(0xFFCBD5E1), Offset(znX - 11f, by - 24f), Size(22f, bh * 0.84f), CornerRadius(6f))
    drawRoundRect(Color(0xFFD97706), Offset(cuX - 11f, by - 24f), Size(22f, bh * 0.84f), CornerRadius(6f))

    // U-shaped KCl Salt Bridge connecting both beakers
    val sbPath = Path().apply {
        moveTo(leftBx + bw * 0.75f, by + bh * 0.42f)
        lineTo(leftBx + bw * 0.75f, by - 26f)
        quadraticBezierTo(w * 0.50f, by - 64f, rightBx + bw * 0.25f, by - 26f)
        lineTo(rightBx + bw * 0.25f, by + bh * 0.42f)
    }
    drawPath(sbPath, Color(0x99E2E8F0), style = Stroke(width = 22f, cap = StrokeCap.Round))
    drawPath(sbPath, Color(0xCCF8FAFC), style = Stroke(width = 6f, cap = StrokeCap.Round))

    // External Wire + Voltmeter
    val wireTop = h * 0.14f
    drawLine(Color(0xFF94A3B8), Offset(znX, by - 24f), Offset(znX, wireTop), strokeWidth = 5f)
    drawLine(Color(0xFF94A3B8), Offset(znX, wireTop), Offset(cuX, wireTop), strokeWidth = 5f)
    drawLine(Color(0xFF94A3B8), Offset(cuX, wireTop), Offset(cuX, by - 24f), strokeWidth = 5f)

    if (circuitOn) {
        for (i in 0..5) {
            val ex = znX + ((time * 90f + i * 70f) % (cuX - znX))
            drawCircle(Color(0xFFFACC15), 6.5f, Offset(ex, wireTop))
        }
    }

    drawCircle(Color(0xFF0F172A), 30f, Offset(w * 0.50f, wireTop))
    drawCircle(if (circuitOn) Color(0xFF22C55E) else Color(0xFF64748B), 30f, Offset(w * 0.50f, wireTop), style = Stroke(4f))
    drawLabLabel(if (circuitOn) "1.10 V" else "0.00 V", Offset(w * 0.50f, wireTop + 7f), Color.White, 18f)
    drawLabLabel("Zn Anode (-)", Offset(leftBx + bw * 0.5f, by + bh + 28f), Color(0xFFE2E8F0), 20f)
    drawLabLabel("Cu Cathode (+)", Offset(rightBx + bw * 0.5f, by + bh + 28f), Color(0xFFFDBA74), 20f)
}

// 7. CLASS 11 BIOLOGY: MITOSIS CELL DIVISION
fun DrawScope.drawMitosisLab(time: Float, phaseIdx: Int) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val cy = h * 0.50f
    val r = min(w, h) * 0.30f

    if (phaseIdx < 3) {
        // Single cell membrane
        drawCircle(Color(0x33A855F7), r, Offset(cx, cy))
        drawCircle(Color(0xFFC084FC), r, Offset(cx, cy), style = Stroke(5f))
    } else {
        // Cytokinesis pinching / two daughter cells
        val sep = r * 0.65f
        drawCircle(Color(0x33A855F7), r * 0.72f, Offset(cx - sep, cy))
        drawCircle(Color(0xFFC084FC), r * 0.72f, Offset(cx - sep, cy), style = Stroke(5f))
        drawCircle(Color(0x33A855F7), r * 0.72f, Offset(cx + sep, cy))
        drawCircle(Color(0xFFC084FC), r * 0.72f, Offset(cx + sep, cy), style = Stroke(5f))
    }

    // Centrosomes + Spindle Fibers
    val pLeft = Offset(cx - r * 0.78f, cy)
    val pRight = Offset(cx + r * 0.78f, cy)
    if (phaseIdx in 1..2) {
        drawCircle(Color(0xFFFACC15), 10f, pLeft)
        drawCircle(Color(0xFFFACC15), 10f, pRight)
        for (i in -2..2) {
            val ty = cy + i * (r * 0.24f)
            val tx = if (phaseIdx == 1) cx else cx - r * 0.32f
            drawLine(Color(0x66FEF08A), pLeft, Offset(tx, ty), strokeWidth = 2f)
            val tx2 = if (phaseIdx == 1) cx else cx + r * 0.32f
            drawLine(Color(0x66FEF08A), pRight, Offset(tx2, ty), strokeWidth = 2f)
        }
    }

    // Chromosomes
    val chromCols = listOf(Color(0xFF38BDF8), Color(0xFFF43F5E), Color(0xFF22C55E), Color(0xFFF97316))
    for (i in 0..3) {
        val offY = (i - 1.5f) * (r * 0.26f)
        val col = chromCols[i]
        when (phaseIdx) {
            0 -> { // Prophase: condensed inside dissolving nucleus
                val px = cx + cos(i * 1.6f + time * 0.6f) * r * 0.25f
                val py = cy + sin(i * 1.6f + time * 0.6f) * r * 0.25f
                drawLine(col, Offset(px - 10f, py - 12f), Offset(px + 10f, py + 12f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(col, Offset(px + 10f, py - 12f), Offset(px - 10f, py + 12f), strokeWidth = 6f, cap = StrokeCap.Round)
            }
            1 -> { // Metaphase: aligned along equator
                drawLine(col, Offset(cx - 10f, cy + offY - 12f), Offset(cx + 10f, cy + offY + 12f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(col, Offset(cx + 10f, cy + offY - 12f), Offset(cx - 10f, cy + offY + 12f), strokeWidth = 6f, cap = StrokeCap.Round)
            }
            2 -> { // Anaphase: sister chromatids pulled apart
                drawLine(col, Offset(cx - r * 0.34f, cy + offY), Offset(cx - r * 0.22f, cy + offY - 12f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(col, Offset(cx - r * 0.34f, cy + offY), Offset(cx - r * 0.22f, cy + offY + 12f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(col, Offset(cx + r * 0.34f, cy + offY), Offset(cx + r * 0.22f, cy + offY - 12f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(col, Offset(cx + r * 0.34f, cy + offY), Offset(cx + r * 0.22f, cy + offY + 12f), strokeWidth = 6f, cap = StrokeCap.Round)
            }
            else -> { // Telophase: two daughter nuclei
                val sep = r * 0.65f
                drawCircle(col, 8f, Offset(cx - sep + (i - 1.5f) * 10f, cy + (i % 2 - 0.5f) * 16f))
                drawCircle(col, 8f, Offset(cx + sep + (i - 1.5f) * 10f, cy + (i % 2 - 0.5f) * 16f))
            }
        }
    }

    val pName = listOf("1. Prophase (Condensation)", "2. Metaphase (Equatorial Alignment)", "3. Anaphase (Chromatid Separation)", "4. Telophase & Cytokinesis (2 Cells)")[phaseIdx.coerceIn(0, 3)]
    drawLabLabel(pName, Offset(cx, h * 0.12f), Color(0xFFE9D5FF), 22f)
}

// 8. CLASS 11 BIOLOGY: ENZYME LOCK & KEY CATALYSIS
fun DrawScope.drawEnzymeLockKeyLab(time: Float, subXNorm: Float, tempC: Float) {
    val w = size.width
    val h = size.height
    val enzPos = Offset(w * 0.56f, h * 0.52f)
    val denatured = tempC >= 55f
    val enzColor = if (denatured) Color(0xFF64748B) else Color(0xFF10B981)

    // 3D Enzyme with Pac-Man Active Site
    drawArc(
        brush = Brush.radialGradient(listOf(enzColor.copy(alpha = 0.9f), enzColor.copy(alpha = 0.5f)), center = enzPos, radius = 95f),
        startAngle = if (denatured) 15f else 35f,
        sweepAngle = if (denatured) 330f else 290f,
        useCenter = true,
        topLeft = Offset(enzPos.x - 86f, enzPos.y - 86f),
        size = Size(172f, 172f)
    )
    drawLabLabel(if (denatured) "Denatured Enzyme" else "Enzyme", Offset(enzPos.x, enzPos.y + 112f), enzColor, 20f)

    // Draggable Substrate
    val subX = w * subXNorm
    val bound = !denatured && abs(subXNorm - 0.50f) < 0.08f
    if (bound) {
        val pulse = 0.5f + 0.5f * sin(time * 8f)
        drawCircle(Color(0x55FACC15), 75f + pulse * 14f, enzPos)
        // Splitting into two Products!
        drawCircle(Color(0xFF38BDF8), 22f, Offset(enzPos.x - 36f - pulse * 26f, enzPos.y - 26f))
        drawCircle(Color(0xFFF43F5E), 22f, Offset(enzPos.x - 36f - pulse * 26f, enzPos.y + 26f))
        drawLabLabel("Enzyme-Substrate Complex → Products!", Offset(w * 0.50f, h * 0.14f), Color(0xFF4ADE80), 22f)
    } else {
        drawRoundRect(Color(0xFFFACC15), Offset(subX - 30f, enzPos.y - 26f), Size(60f, 52f), CornerRadius(14f))
        drawLabLabel("Substrate (Drag →)", Offset(subX, enzPos.y + 52f), Color(0xFFFEF08A), 19f)
        drawLabLabel(if (denatured) "Active Site Lost (> 55°C)" else "Drag Substrate into Active Site", Offset(w * 0.50f, h * 0.14f), Color.White, 22f)
    }
}

// 9. CLASS 12 BIOLOGY: DNA DOUBLE HELIX & REPLICATION
fun DrawScope.drawDnaReplicationLab(time: Float, unzipProgress: Float) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f
    val topY = h * 0.14f
    val botY = h * 0.86f
    val pairs = 14
    val stepY = (botY - topY) / pairs

    for (i in 0..pairs) {
        val y = topY + i * stepY
        val frac = i / pairs.toFloat()
        val isUnzipped = frac < unzipProgress
        val spread = if (isUnzipped) (unzipProgress - frac) * w * 0.24f else 0f
        val wave = sin(time * 2.4f + i * 0.55f) * (if (isUnzipped) 16f else w * 0.10f)
        val lx = cx - spread - abs(wave)
        val rx = cx + spread + abs(wave)

        val baseCol1 = if (i % 2 == 0) Color(0xFF38BDF8) else Color(0xFFF43F5E)
        val baseCol2 = if (i % 2 == 0) Color(0xFFFACC15) else Color(0xFF22C55E)

        if (!isUnzipped) {
            drawLine(baseCol1, Offset(lx, y), Offset(cx, y), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(baseCol2, Offset(cx, y), Offset(rx, y), strokeWidth = 5f, cap = StrokeCap.Round)
        } else {
            // Broken H-bonds + New complementary strand synthesis
            drawLine(baseCol1, Offset(lx, y), Offset(lx + 28f, y), strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(baseCol2, Offset(rx, y), Offset(rx - 28f, y), strokeWidth = 5f, cap = StrokeCap.Round)
        }
        drawCircle(Color(0xFFE2E8F0), 7.5f, Offset(lx, y))
        drawCircle(Color(0xFFE2E8F0), 7.5f, Offset(rx, y))
    }

    // Helicase enzyme at the replication fork
    val forkY = topY + unzipProgress * (botY - topY)
    drawCircle(Color(0xCCEC4899), 22f, Offset(cx, forkY))
    drawLabLabel("Helicase", Offset(cx + 58f, forkY + 6f), Color(0xFFF9A8D4), 18f)
    drawLabLabel("A═T  |  G≡C  (Unzip: ${(unzipProgress * 100).roundToInt()}%)", Offset(cx, h * 0.08f), Color(0xFF7DD3FC), 22f)
}
