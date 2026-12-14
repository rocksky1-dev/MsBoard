package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rocksky.msboard.R
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun ScienceLabBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val flask = Path().apply {
            moveTo(w * 0.36f, h * 0.14f)
            lineTo(w * 0.64f, h * 0.14f)
            lineTo(w * 0.60f, h * 0.42f)
            lineTo(w * 0.86f, h * 0.84f)
            quadraticBezierTo(w * 0.89f, h * 0.92f, w * 0.78f, h * 0.92f)
            lineTo(w * 0.22f, h * 0.92f)
            quadraticBezierTo(w * 0.11f, h * 0.92f, w * 0.14f, h * 0.84f)
            lineTo(w * 0.40f, h * 0.42f)
            close()
        }
        drawPath(flask, brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF1D4ED8))))
        drawPath(flask, color = Color(0xFFBAE6FD), style = Stroke(width = w * 0.055f, join = StrokeJoin.Round))
        drawRoundRect(Color(0xFF0284C7), Offset(w * 0.32f, h * 0.10f), Size(w * 0.36f, h * 0.08f), CornerRadius(4f, 4f))
        val liq = Path().apply {
            moveTo(w * 0.28f, h * 0.62f); lineTo(w * 0.72f, h * 0.62f)
            lineTo(w * 0.82f, h * 0.85f); lineTo(w * 0.18f, h * 0.85f); close()
        }
        drawPath(liq, color = Color(0xFF0EA5E9))
        drawCircle(Color.White.copy(alpha = 0.75f), w * 0.05f, Offset(w * 0.44f, h * 0.74f))
        drawCircle(Color.White.copy(alpha = 0.65f), w * 0.04f, Offset(w * 0.56f, h * 0.68f))
    }
}

@Composable
fun SubjectTabIcon(subject: ScienceSubject, active: Boolean, size: Dp = 20.dp) {
    val tint = if (active) Color.White else Color(0xFF0284C7)
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h / 2f)
        when (subject) {
            ScienceSubject.PHYSICS -> {
                for (deg in listOf(0f, 60f, -60f)) {
                    rotate(deg, c) {
                        drawOval(tint, Offset(w * 0.10f, h * 0.33f), Size(w * 0.80f, h * 0.34f), style = Stroke(w * 0.075f))
                    }
                }
                drawCircle(tint, w * 0.10f, c)
            }
            ScienceSubject.CHEMISTRY -> {
                val p = Path().apply {
                    moveTo(w * 0.36f, h * 0.14f); lineTo(w * 0.64f, h * 0.14f)
                    lineTo(w * 0.60f, h * 0.42f); lineTo(w * 0.85f, h * 0.84f)
                    lineTo(w * 0.15f, h * 0.84f); lineTo(w * 0.40f, h * 0.42f); close()
                }
                drawPath(p, color = tint.copy(alpha = if (active) 0.25f else 0.18f))
                drawPath(p, color = tint, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
                drawLine(tint, Offset(w * 0.25f, h * 0.68f), Offset(w * 0.75f, h * 0.68f), strokeWidth = w * 0.08f)
            }
            ScienceSubject.BIOLOGY -> {
                val leafColor = if (active) Color.White else Color(0xFF16A34A)
                val leaf = Path().apply {
                    moveTo(w * 0.20f, h * 0.82f)
                    quadraticBezierTo(w * 0.18f, h * 0.22f, w * 0.84f, h * 0.18f)
                    quadraticBezierTo(w * 0.82f, h * 0.78f, w * 0.20f, h * 0.82f)
                    close()
                }
                drawPath(leaf, color = leafColor)
                drawLine(if (active) Color(0xFF0284C7) else Color.White, Offset(w * 0.24f, h * 0.78f), Offset(w * 0.70f, h * 0.32f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            }
        }
    }
}

@Composable
fun Experiment3DIcon(exp: LabExperimentId, modifier: Modifier = Modifier) {
    when (exp) {
        LabExperimentId.SOUND_WAVES_DRUM -> SpriteIcon(R.drawable.lab_3d_drum, exp.title, modifier)
        LabExperimentId.MAGNETISM -> SpriteIcon(R.drawable.lab_3d_magnet, exp.title, modifier)
        LabExperimentId.LIGHT_DISPERSION -> SpriteIcon(R.drawable.lab_3d_prism, exp.title, modifier)
        LabExperimentId.DENSITY_EXPERIMENT,
        LabExperimentId.ACID_AND_BASE,
        LabExperimentId.CHEMICAL_REACTION,
        LabExperimentId.SOLUBILITY,
        LabExperimentId.DIFFUSION_OF_INK -> SpriteIcon(R.drawable.lab_3d_beaker, exp.title, modifier)
        LabExperimentId.NEWTONS_CRADLE -> SpriteIcon(R.drawable.lab_3d_cradle, exp.title, modifier)
        LabExperimentId.HUMAN_HEART,
        LabExperimentId.BLOOD_CIRCULATION -> SpriteIcon(R.drawable.lab_3d_heart, exp.title, modifier)
        LabExperimentId.HUMAN_LUNGS -> SpriteIcon(R.drawable.lab_3d_lungs, exp.title, modifier)
        LabExperimentId.HUMAN_BRAIN -> SpriteIcon(R.drawable.lab_3d_brain, exp.title, modifier)
        LabExperimentId.HUMAN_DIGESTIVE_SYSTEM -> SpriteIcon(R.drawable.lab_3d_digestive, exp.title, modifier)
        LabExperimentId.HUMAN_SKELETON -> SpriteIcon(R.drawable.lab_3d_skeleton, exp.title, modifier)
        LabExperimentId.PLANT_CELL,
        LabExperimentId.ONION_PEEL_CELL -> SpriteIcon(R.drawable.lab_3d_plant_cell, exp.title, modifier)
        LabExperimentId.ANIMAL_CELL -> SpriteIcon(R.drawable.lab_3d_animal_cell, exp.title, modifier)
        LabExperimentId.FLOWER_STRUCTURE -> SpriteIcon(R.drawable.lab_3d_flower, exp.title, modifier)
        LabExperimentId.DNA_STRUCTURE -> SpriteIcon(R.drawable.lab_3d_dna, exp.title, modifier)
        LabExperimentId.HUMAN_EYE -> SpriteIcon(R.drawable.lab_3d_eye, exp.title, modifier)
        else -> Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val c = Offset(w / 2f, h / 2f)
            drawOval(Color(0x220F172A), Offset(w * 0.18f, h * 0.84f), Size(w * 0.64f, h * 0.10f))
            when (exp) {
                LabExperimentId.NEWTONS_CRADLE -> {
                    drawLine(Color(0xFF64748B), Offset(w * 0.16f, h * 0.20f), Offset(w * 0.84f, h * 0.20f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF475569), Offset(w * 0.16f, h * 0.20f), Offset(w * 0.14f, h * 0.84f), strokeWidth = 4f)
                    drawLine(Color(0xFF475569), Offset(w * 0.84f, h * 0.20f), Offset(w * 0.86f, h * 0.84f), strokeWidth = 4f)
                    for (i in 0..4) {
                        val bx = w * (0.28f + i * 0.11f)
                        val bxx = if (i == 4) w * 0.80f else bx
                        val by = if (i == 4) h * 0.56f else h * 0.66f
                        drawLine(Color(0xFF94A3B8), Offset(bx, h * 0.20f), Offset(bxx, by), strokeWidth = 2f)
                        draw3DSphere(Offset(bxx, by), w * 0.068f, Color(0xFF94A3B8), Color.White)
                    }
                }
                LabExperimentId.SIMPLE_PENDULUM -> {
                    drawLine(Color(0xFF334155), Offset(w * 0.22f, h * 0.84f), Offset(w * 0.22f, h * 0.14f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF334155), Offset(w * 0.22f, h * 0.14f), Offset(w * 0.60f, h * 0.14f), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF475569), Offset(w * 0.52f, h * 0.14f), Offset(w * 0.72f, h * 0.66f), strokeWidth = 2.5f)
                    draw3DSphere(Offset(w * 0.72f, h * 0.66f), w * 0.13f, Color(0xFFF59E0B), Color(0xFFFEF3C7))
                }
                LabExperimentId.CONVEX_LENS -> {
                    drawLine(Color(0xFF334155), Offset(w * 0.58f, h * 0.58f), Offset(w * 0.86f, h * 0.86f), strokeWidth = 9f, cap = StrokeCap.Round)
                    drawCircle(Color(0xFF38BDF8).copy(alpha = 0.28f), w * 0.25f, Offset(w * 0.44f, h * 0.44f))
                    drawCircle(Color(0xFF0284C7), w * 0.25f, Offset(w * 0.44f, h * 0.44f), style = Stroke(6f))
                }
                LabExperimentId.CONCAVE_LENS -> {
                    val lens = Path().apply {
                        moveTo(w * 0.34f, h * 0.16f); lineTo(w * 0.66f, h * 0.16f)
                        quadraticBezierTo(w * 0.50f, h * 0.50f, w * 0.66f, h * 0.84f); lineTo(w * 0.34f, h * 0.84f)
                        quadraticBezierTo(w * 0.50f, h * 0.50f, w * 0.34f, h * 0.16f); close()
                    }
                    drawPath(lens, brush = Brush.horizontalGradient(listOf(Color(0xFF7DD3FC), Color(0xFFE0F2FE), Color(0xFF38BDF8))))
                    drawPath(lens, color = Color(0xFF0284C7), style = Stroke(3.5f))
                }
                LabExperimentId.REFLECTION_OF_LIGHT -> {
                    drawLine(Color(0xFF38BDF8), Offset(w * 0.18f, h * 0.78f), Offset(w * 0.82f, h * 0.78f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFF59E0B), Offset(w * 0.20f, h * 0.24f), Offset(w * 0.50f, h * 0.78f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFEF4444), Offset(w * 0.50f, h * 0.78f), Offset(w * 0.80f, h * 0.24f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                }
                LabExperimentId.REFRACTION_OF_LIGHT -> {
                    drawRoundRect(Color(0x887DD3FC), Offset(w * 0.20f, h * 0.42f), Size(w * 0.60f, h * 0.36f), CornerRadius(10f, 10f))
                    drawLine(Color(0xFFF59E0B), Offset(w * 0.18f, h * 0.18f), Offset(w * 0.44f, h * 0.42f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFEF4444), Offset(w * 0.44f, h * 0.42f), Offset(w * 0.62f, h * 0.78f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                }
                LabExperimentId.PERISCOPE -> {
                    val tube = Path().apply {
                        moveTo(w * 0.24f, h * 0.22f); lineTo(w * 0.56f, h * 0.22f)
                        lineTo(w * 0.56f, h * 0.64f); lineTo(w * 0.78f, h * 0.64f)
                        lineTo(w * 0.78f, h * 0.82f); lineTo(w * 0.40f, h * 0.82f)
                        lineTo(w * 0.40f, h * 0.38f); lineTo(w * 0.24f, h * 0.38f); close()
                    }
                    drawPath(tube, brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))))
                }
                LabExperimentId.INCLINED_PLANE -> {
                    val ramp = Path().apply {
                        moveTo(w * 0.14f, h * 0.80f); lineTo(w * 0.86f, h * 0.80f); lineTo(w * 0.86f, h * 0.28f); close()
                    }
                    drawPath(ramp, brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8))))
                    draw3DSphere(Offset(w * 0.56f, h * 0.42f), w * 0.10f, Color(0xFF94A3B8), Color.White)
                }
                LabExperimentId.LEVER -> {
                    val ful = Path().apply {
                        moveTo(w * 0.50f, h * 0.54f); lineTo(w * 0.38f, h * 0.82f); lineTo(w * 0.62f, h * 0.82f); close()
                    }
                    drawPath(ful, brush = Brush.verticalGradient(listOf(Color(0xFF94A3B8), Color(0xFF475569))))
                    rotate(-14f, Offset(w * 0.50f, h * 0.54f)) {
                        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706))), Offset(w * 0.14f, h * 0.47f), Size(w * 0.72f, h * 0.08f), CornerRadius(6f, 6f))
                        draw3DSphere(Offset(w * 0.24f, h * 0.38f), w * 0.09f, Color(0xFF94A3B8), Color.White)
                    }
                }
                LabExperimentId.ELECTRIC_CIRCUIT -> {
                    drawRoundRect(Color(0xFF475569), Offset(w * 0.18f, h * 0.30f), Size(w * 0.64f, h * 0.46f), CornerRadius(10f, 10f), style = Stroke(4f))
                    draw3DSphere(Offset(w * 0.50f, h * 0.28f), w * 0.14f, Color(0xFFFACC15), Color.White)
                    drawRoundRect(Color(0xFF0284C7), Offset(w * 0.38f, h * 0.68f), Size(w * 0.24f, h * 0.14f), CornerRadius(6f, 6f))
                }
                LabExperimentId.SOLAR_SYSTEM -> {
                    drawCircle(Color(0xFF94A3B8), w * 0.36f, c, style = Stroke(2f))
                    drawCircle(Color(0xFF94A3B8), w * 0.24f, c, style = Stroke(2f))
                    draw3DSphere(c, w * 0.13f, Color(0xFFF59E0B), Color(0xFFFEF08A))
                    draw3DSphere(Offset(w * 0.74f, h * 0.50f), w * 0.06f, Color(0xFF0EA5E9), Color.White)
                    draw3DSphere(Offset(w * 0.24f, h * 0.26f), w * 0.07f, Color(0xFFEF4444), Color.White)
                }
                LabExperimentId.MOTION_DISTANCE_TIME -> {
                    drawLine(Color(0xFF334155), Offset(w * 0.20f, h * 0.20f), Offset(w * 0.20f, h * 0.80f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF334155), Offset(w * 0.20f, h * 0.80f), Offset(w * 0.84f, h * 0.80f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF0EA5E9), Offset(w * 0.22f, h * 0.76f), Offset(w * 0.80f, h * 0.26f), strokeWidth = 5f, cap = StrokeCap.Round)
                }
                LabExperimentId.NEWTONS_LAWS_OF_MOTION -> {
                    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7))), Offset(w * 0.22f, h * 0.42f), Size(w * 0.46f, h * 0.24f), CornerRadius(10f, 10f))
                    draw3DSphere(Offset(w * 0.30f, h * 0.70f), w * 0.08f, Color(0xFF334155), Color.White)
                    draw3DSphere(Offset(w * 0.60f, h * 0.70f), w * 0.08f, Color(0xFF334155), Color.White)
                    drawLine(Color(0xFFEF4444), Offset(w * 0.70f, h * 0.54f), Offset(w * 0.88f, h * 0.54f), strokeWidth = 6f, cap = StrokeCap.Round)
                }
                LabExperimentId.ATOMIC_STRUCTURE -> {
                    for (deg in listOf(0f, 60f, -60f)) {
                        rotate(deg, c) { drawOval(Color(0xFF0EA5E9), Offset(w * 0.12f, h * 0.34f), Size(w * 0.76f, h * 0.32f), style = Stroke(3.2f)) }
                    }
                    draw3DSphere(c, w * 0.11f, Color(0xFF0284C7), Color(0xFFBAE6FD))
                    draw3DSphere(Offset(w * 0.84f, h * 0.50f), w * 0.045f, Color(0xFF38BDF8), Color.White)
                }
                LabExperimentId.MOLECULE_BUILDER -> {
                    drawLine(Color(0xFF64748B), Offset(w * 0.50f, h * 0.42f), Offset(w * 0.26f, h * 0.66f), strokeWidth = 6f)
                    drawLine(Color(0xFF64748B), Offset(w * 0.50f, h * 0.42f), Offset(w * 0.74f, h * 0.66f), strokeWidth = 6f)
                    draw3DSphere(Offset(w * 0.50f, h * 0.38f), w * 0.15f, Color(0xFFEF4444), Color(0xFFFEE2E2))
                    draw3DSphere(Offset(w * 0.25f, h * 0.67f), w * 0.10f, Color(0xFF38BDF8), Color.White)
                    draw3DSphere(Offset(w * 0.75f, h * 0.67f), w * 0.10f, Color(0xFF38BDF8), Color.White)
                }
                LabExperimentId.PERIODIC_TABLE -> {
                    val cols = listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFF3B82F6), Color(0xFF8B5CF6), Color(0xFFEC4899))
                    for (r in 0..1) for (cl in 0..2) {
                        drawRoundRect(cols[r * 3 + cl], Offset(w * (0.14f + cl * 0.25f), h * (0.24f + r * 0.28f)), Size(w * 0.21f, h * 0.23f), CornerRadius(6f, 6f))
                    }
                }
                LabExperimentId.STATES_OF_MATTER -> {
                    drawRoundRect(Color(0xFFE0F2FE), Offset(w * 0.26f, h * 0.16f), Size(w * 0.48f, h * 0.68f), CornerRadius(10f, 10f))
                    drawRoundRect(Color(0xFF0284C7), Offset(w * 0.26f, h * 0.16f), Size(w * 0.48f, h * 0.68f), CornerRadius(10f, 10f), style = Stroke(3f))
                    for (i in 0..5) draw3DSphere(Offset(w * (0.36f + (i % 3) * 0.14f), h * (0.46f + (i / 3) * 0.20f)), w * 0.055f, Color(0xFF0EA5E9), Color.White)
                }
                LabExperimentId.PH_SCALE -> {
                    val cols = listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF22C55E), Color(0xFF0EA5E9), Color(0xFF7C3AED))
                    cols.forEachIndexed { idx, col ->
                        drawRoundRect(col, Offset(w * (0.12f + idx * 0.15f), h * 0.34f), Size(w * 0.13f, h * 0.36f), CornerRadius(5f, 5f))
                    }
                }
                LabExperimentId.SEPARATION_OF_MIXTURES -> {
                    val funnel = Path().apply {
                        moveTo(w * 0.24f, h * 0.18f); lineTo(w * 0.76f, h * 0.18f)
                        lineTo(w * 0.54f, h * 0.52f); lineTo(w * 0.54f, h * 0.68f)
                        lineTo(w * 0.46f, h * 0.68f); lineTo(w * 0.46f, h * 0.52f); close()
                    }
                    drawPath(funnel, brush = Brush.verticalGradient(listOf(Color(0xFFBAE6FD), Color(0xFF38BDF8))))
                    drawCircle(Color(0xFF0EA5E9), w * 0.045f, Offset(w * 0.50f, h * 0.78f))
                }
                LabExperimentId.EVAPORATION, LabExperimentId.CONDENSATION -> {
                    drawRoundRect(Color(0xFFBAE6FD), Offset(w * 0.22f, h * 0.48f), Size(w * 0.56f, h * 0.34f), CornerRadius(12f, 12f))
                    draw3DSphere(Offset(w * 0.38f, h * 0.32f), w * 0.05f, Color(0xFF38BDF8), Color.White)
                    draw3DSphere(Offset(w * 0.56f, h * 0.24f), w * 0.06f, Color(0xFF0EA5E9), Color.White)
                }
                LabExperimentId.CRYSTALLIZATION -> {
                    val crystal = Path().apply {
                        moveTo(w * 0.50f, h * 0.16f); lineTo(w * 0.76f, h * 0.42f)
                        lineTo(w * 0.64f, h * 0.80f); lineTo(w * 0.36f, h * 0.80f); lineTo(w * 0.24f, h * 0.42f); close()
                    }
                    drawPath(crystal, brush = Brush.linearGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0284C7))))
                }
                LabExperimentId.ELECTROLYSIS_OF_WATER -> {
                    drawRoundRect(Color(0xFFBAE6FD).copy(alpha = 0.6f), Offset(w * 0.20f, h * 0.34f), Size(w * 0.60f, h * 0.50f), CornerRadius(10f, 10f))
                    drawRoundRect(Color(0xFF475569), Offset(w * 0.33f, h * 0.20f), Size(w * 0.09f, h * 0.50f), CornerRadius(4f, 4f))
                    drawRoundRect(Color(0xFF475569), Offset(w * 0.58f, h * 0.20f), Size(w * 0.09f, h * 0.50f), CornerRadius(4f, 4f))
                }
                LabExperimentId.RUSTING_OF_IRON -> {
                    drawLine(Color(0xFFB45309), Offset(w * 0.28f, h * 0.22f), Offset(w * 0.72f, h * 0.78f), strokeWidth = 12f, cap = StrokeCap.Round)
                    draw3DSphere(Offset(w * 0.66f, h * 0.30f), w * 0.07f, Color(0xFF38BDF8), Color.White)
                }
                LabExperimentId.METALS_AND_NON_METALS -> {
                    draw3DSphere(Offset(w * 0.34f, h * 0.52f), w * 0.16f, Color(0xFF94A3B8), Color.White)
                    draw3DSphere(Offset(w * 0.68f, h * 0.54f), w * 0.14f, Color(0xFFFACC15), Color.White)
                }
                LabExperimentId.HUMAN_LUNGS -> {
                    drawLine(Color(0xFF94A3B8), Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.44f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawOval(Brush.verticalGradient(listOf(Color(0xFFFDA4AF), Color(0xFFF43F5E))), Offset(w * 0.16f, h * 0.34f), Size(w * 0.30f, h * 0.48f))
                    drawOval(Brush.verticalGradient(listOf(Color(0xFFFDA4AF), Color(0xFFF43F5E))), Offset(w * 0.54f, h * 0.34f), Size(w * 0.30f, h * 0.48f))
                }
                LabExperimentId.HUMAN_BRAIN -> {
                    drawOval(Brush.radialGradient(listOf(Color(0xFFFBCFE8), Color(0xFFEC4899))), Offset(w * 0.16f, h * 0.22f), Size(w * 0.68f, h * 0.54f))
                }
                LabExperimentId.HUMAN_DIGESTIVE_SYSTEM -> {
                    drawLine(Color(0xFFF97316), Offset(w * 0.50f, h * 0.16f), Offset(w * 0.50f, h * 0.36f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawOval(Brush.radialGradient(listOf(Color(0xFFFDBA74), Color(0xFFEA580C))), Offset(w * 0.30f, h * 0.34f), Size(w * 0.40f, h * 0.26f))
                    drawRoundRect(Color(0xFFF59E0B), Offset(w * 0.28f, h * 0.62f), Size(w * 0.44f, h * 0.20f), CornerRadius(14f, 14f))
                }
                LabExperimentId.HUMAN_SKELETON -> {
                    draw3DSphere(Offset(w * 0.50f, h * 0.28f), w * 0.14f, Color(0xFFE2E8F0), Color.White)
                    drawLine(Color(0xFFE2E8F0), Offset(w * 0.50f, h * 0.42f), Offset(w * 0.50f, h * 0.78f), strokeWidth = 6f, cap = StrokeCap.Round)
                    for (i in 0..2) drawLine(Color(0xFFCBD5E1), Offset(w * 0.34f, h * (0.48f + i * 0.08f)), Offset(w * 0.66f, h * (0.48f + i * 0.08f)), strokeWidth = 4f, cap = StrokeCap.Round)
                }
                LabExperimentId.PLANT_CELL, LabExperimentId.ONION_PEEL_CELL -> {
                    drawRoundRect(Color(0xFF16A34A), Offset(w * 0.16f, h * 0.20f), Size(w * 0.68f, h * 0.60f), CornerRadius(18f, 18f))
                    drawRoundRect(Color(0xFF86EFAC), Offset(w * 0.22f, h * 0.26f), Size(w * 0.56f, h * 0.48f), CornerRadius(12f, 12f))
                    drawOval(Color(0xFF38BDF8), Offset(w * 0.32f, h * 0.36f), Size(w * 0.34f, h * 0.26f))
                    draw3DSphere(Offset(w * 0.62f, h * 0.40f), w * 0.10f, Color(0xFF9333EA), Color(0xFFE9D5FF))
                }
                LabExperimentId.ANIMAL_CELL -> {
                    draw3DSphere(c, w * 0.35f, Color(0xFFEC4899), Color(0xFFFCE7F3))
                    draw3DSphere(c, w * 0.13f, Color(0xFF7E22CE), Color(0xFFE9D5FF))
                }
                LabExperimentId.PHOTOSYNTHESIS, LabExperimentId.TRANSPIRATION -> {
                    val leaf = Path().apply {
                        moveTo(w * 0.18f, h * 0.80f)
                        quadraticBezierTo(w * 0.18f, h * 0.20f, w * 0.84f, h * 0.18f)
                        quadraticBezierTo(w * 0.82f, h * 0.80f, w * 0.18f, h * 0.80f); close()
                    }
                    drawPath(leaf, brush = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))))
                    drawLine(Color(0xFFDCFCE7), Offset(w * 0.24f, h * 0.74f), Offset(w * 0.72f, h * 0.28f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                }
                LabExperimentId.FLOWER_STRUCTURE -> {
                    for (deg in 0 until 360 step 60) {
                        rotate(deg.toFloat(), c) { drawOval(Color(0xFFF43F5E), Offset(w * 0.42f, h * 0.16f), Size(w * 0.16f, h * 0.28f)) }
                    }
                    draw3DSphere(c, w * 0.12f, Color(0xFFFACC15), Color.White)
                }
                LabExperimentId.SEED_GERMINATION, LabExperimentId.OSMOSIS_IN_RAISINS -> {
                    drawOval(Brush.radialGradient(listOf(Color(0xFFFDE68A), Color(0xFFD97706))), Offset(w * 0.26f, h * 0.48f), Size(w * 0.48f, h * 0.30f))
                    drawLine(Color(0xFF16A34A), Offset(w * 0.50f, h * 0.48f), Offset(w * 0.56f, h * 0.20f), strokeWidth = 5f, cap = StrokeCap.Round)
                }
                LabExperimentId.DNA_STRUCTURE -> {
                    for (i in 0..10) {
                        val t = i / 10f
                        val y = h * (0.14f + t * 0.72f)
                        val x1 = w * 0.50f + sin(t * PI * 2.2).toFloat() * w * 0.22f
                        val x2 = w * 0.50f - sin(t * PI * 2.2).toFloat() * w * 0.22f
                        drawLine(Color(0xFF38BDF8), Offset(x1, y), Offset(x2, y), strokeWidth = 3.5f, cap = StrokeCap.Round)
                        draw3DSphere(Offset(x1, y), w * 0.045f, Color(0xFF0284C7), Color.White)
                        draw3DSphere(Offset(x2, y), w * 0.045f, Color(0xFFEC4899), Color.White)
                    }
                }
                LabExperimentId.FOOD_CHAIN -> {
                    draw3DSphere(Offset(w * 0.24f, h * 0.62f), w * 0.11f, Color(0xFF22C55E), Color.White)
                    draw3DSphere(Offset(w * 0.50f, h * 0.48f), w * 0.11f, Color(0xFFF59E0B), Color.White)
                    draw3DSphere(Offset(w * 0.76f, h * 0.34f), w * 0.11f, Color(0xFFEF4444), Color.White)
                }
                LabExperimentId.HUMAN_EYE -> {
                    drawOval(Color.White, Offset(w * 0.12f, h * 0.28f), Size(w * 0.76f, h * 0.44f))
                    drawOval(Color(0xFF94A3B8), Offset(w * 0.12f, h * 0.28f), Size(w * 0.76f, h * 0.44f), style = Stroke(3f))
                    draw3DSphere(c, w * 0.16f, Color(0xFF0EA5E9), Color.White)
                    drawCircle(Color(0xFF0F172A), w * 0.08f, c)
                }
                else -> draw3DSphere(c, w * 0.28f, Color(0xFF0EA5E9), Color.White)
            }
        }
    }
}

@Composable
private fun SpriteIcon(resId: Int, desc: String, modifier: Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(resId),
            contentDescription = desc,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}
