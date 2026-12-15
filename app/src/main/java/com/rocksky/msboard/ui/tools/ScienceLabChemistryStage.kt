package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R
import com.rocksky.msboard.audio.SoundEffects
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class PhSampleItem(val name: String, val ph: Float)

private val PH_LAB_SAMPLES = listOf(
    PhSampleItem("Battery Acid", 1.0f),
    PhSampleItem("Lemon Juice", 2.2f),
    PhSampleItem("Vinegar", 3.0f),
    PhSampleItem("Black Coffee", 5.0f),
    PhSampleItem("Pure Water", 7.0f),
    PhSampleItem("Baking Soda", 8.5f),
    PhSampleItem("Hand Soap", 9.8f),
    PhSampleItem("Bleach", 13.0f)
)

@Composable
fun ChemistryLabStage(experiment: LabExperimentId, resetTrigger: Int) {
    val textMeasurer = rememberTextMeasurer()
    val bunsenBmp = ImageBitmap.imageResource(R.drawable.lab_3d_bunsen)
    val beakerBmp = ImageBitmap.imageResource(R.drawable.lab_3d_beaker)
    val flaskBmp = ImageBitmap.imageResource(R.drawable.lab_3d_flask)

    var timeSec by remember { mutableFloatStateOf(0f) }

    var atomIdx by remember { mutableIntStateOf(2) }
    val bondAtoms = remember {
        mutableStateListOf(
            LabBondAtom(1L, "O", 0.50f, 0.52f, 6, Color(0xFFEF4444), 38f),
            LabBondAtom(2L, "H", 0.34f, 0.62f, 1, Color(0xFF38BDF8), 26f),
            LabBondAtom(3L, "H", 0.66f, 0.62f, 1, Color(0xFF38BDF8), 26f),
            LabBondAtom(4L, "C", 0.20f, 0.68f, 4, Color(0xFF475569), 34f),
            LabBondAtom(5L, "Na", 0.80f, 0.68f, 1, Color(0xFFA855F7), 36f)
        )
    }
    var draggingAtom by remember { mutableIntStateOf(-1) }
    var selectedElementIdx by remember { mutableIntStateOf(0) }
    var matterTempC by remember { mutableFloatStateOf(25f) }
    var pistonNormY by remember { mutableFloatStateOf(0.42f) }
    var burnerOn by remember { mutableStateOf(false) }
    val particles = remember {
        mutableStateListOf<LabMoleculeParticle>().apply {
            for (i in 0 until 24) {
                add(LabMoleculeParticle(0.42f + (i % 6) * 0.032f, 0.56f + (i / 6) * 0.042f, ((i * 37) % 100 - 50) * 0.002f, ((i * 53) % 100 - 50) * 0.002f))
            }
        }
    }
    var currentPh by remember { mutableFloatStateOf(7.0f) }
    var phSampleIdx by remember { mutableIntStateOf(4) }
    var phTargetVal by remember { mutableFloatStateOf(7.0f) }
    var phAnimatedVal by remember { mutableFloatStateOf(7.0f) }
    var phLiquidLevel by remember { mutableFloatStateOf(0.56f) }
    var phDilutedCount by remember { mutableIntStateOf(0) }
    var phCustomSelected by remember { mutableStateOf(false) }
    var phPourTimer by remember { mutableFloatStateOf(0f) }
    var phPourColor by remember { mutableStateOf(Color(0xFF22C55E)) }
    var nailDipped by remember { mutableStateOf(true) }
    var feReaction by remember { mutableFloatStateOf(0.25f) }
    var filtrationProgress by remember { mutableFloatStateOf(0.35f) }
    var evapProgress by remember { mutableFloatStateOf(0.15f) }
    var crystalSize by remember { mutableFloatStateOf(0.25f) }
    var elecOn by remember { mutableStateOf(true) }
    var rustProgress by remember { mutableFloatStateOf(0.2f) }
    var selectedMaterialIdx by remember { mutableIntStateOf(0) }
    var solubilityLevel by remember { mutableFloatStateOf(0.2f) }
    var stirX by remember { mutableFloatStateOf(0.50f) }
    var inkSpread by remember { mutableFloatStateOf(0.10f) }
    var inkHotWater by remember { mutableStateOf(false) }

    LaunchedEffect(experiment, resetTrigger) {
        atomIdx = 2; selectedElementIdx = 0; matterTempC = 25f; pistonNormY = 0.42f; burnerOn = false
        currentPh = 7.0f
        phSampleIdx = 4; phTargetVal = 7.0f; phAnimatedVal = 7.0f; phLiquidLevel = 0.56f
        phDilutedCount = 0; phCustomSelected = false; phPourTimer = 0f; phPourColor = Color(0xFF22C55E)
        nailDipped = true; feReaction = 0.15f
        filtrationProgress = 0.05f; evapProgress = 0.05f; crystalSize = 0.15f; elecOn = true
        rustProgress = 0.1f; selectedMaterialIdx = 0; solubilityLevel = 0.15f; stirX = 0.50f
        inkSpread = 0.06f; inkHotWater = false
        bondAtoms.clear()
        bondAtoms.addAll(
            listOf(
                LabBondAtom(1L, "O", 0.50f, 0.52f, 6, Color(0xFFEF4444), 38f),
                LabBondAtom(2L, "H", 0.34f, 0.62f, 1, Color(0xFF38BDF8), 26f),
                LabBondAtom(3L, "H", 0.66f, 0.62f, 1, Color(0xFF38BDF8), 26f),
                LabBondAtom(4L, "C", 0.20f, 0.68f, 4, Color(0xFF475569), 34f),
                LabBondAtom(5L, "Na", 0.80f, 0.68f, 1, Color(0xFFA855F7), 36f)
            )
        )
    }

    LaunchedEffect(experiment) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns
                timeSec += dt
                when (experiment) {
                    LabExperimentId.STATES_OF_MATTER -> {
                        if (burnerOn) matterTempC = (matterTempC + dt * 28f).coerceAtMost(240f)
                        else if (matterTempC > 25f) matterTempC = (matterTempC - dt * 10f).coerceAtLeast(25f)
                        val speed = (0.12f + matterTempC / 140f) * dt
                        val topBound = pistonNormY + 0.02f; val botBound = 0.755f
                        for (m in particles) {
                            m.x += m.vx * speed * 16f; m.y += m.vy * speed * 16f
                            if (m.x < 0.405f) { m.x = 0.405f; m.vx = abs(m.vx) }
                            if (m.x > 0.595f) { m.x = 0.595f; m.vx = -abs(m.vx) }
                            if (m.y < topBound) { m.y = topBound; m.vy = abs(m.vy) }
                            if (m.y > botBound) { m.y = botBound; m.vy = -abs(m.vy) }
                        }
                    }
                    LabExperimentId.PH_SCALE -> {
                        val diff = phTargetVal - phAnimatedVal
                        phAnimatedVal += diff * (dt * 7.5f).coerceAtMost(1f)
                        if (phPourTimer > 0f) phPourTimer = (phPourTimer - dt).coerceAtLeast(0f)
                    }
                    LabExperimentId.CHEMICAL_REACTION -> if (nailDipped) feReaction = (feReaction + dt * 0.09f).coerceAtMost(1f)
                    LabExperimentId.SEPARATION_OF_MIXTURES -> filtrationProgress = (filtrationProgress + dt * 0.14f).coerceAtMost(1f)
                    LabExperimentId.EVAPORATION -> if (burnerOn) evapProgress = (evapProgress + dt * 0.08f).coerceAtMost(1f)
                    LabExperimentId.CRYSTALLIZATION -> crystalSize = (crystalSize + dt * 0.08f).coerceAtMost(1f)
                    LabExperimentId.RUSTING_OF_IRON -> rustProgress = (rustProgress + dt * 0.07f).coerceAtMost(1f)
                    LabExperimentId.DIFFUSION_OF_INK -> {
                        val rate = if (inkHotWater) 0.22f else 0.075f
                        inkSpread = (inkSpread + dt * rate).coerceAtMost(1f)
                    }
                    else -> Unit
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(experiment) {
                    detectTapGestures { offset ->
                        val nx = offset.x / size.width; val ny = offset.y / size.height
                        when (experiment) {
                            LabExperimentId.ATOMIC_STRUCTURE -> { atomIdx = (atomIdx + 1) % 5; SoundEffects.playSpark() }
                            LabExperimentId.PERIODIC_TABLE -> {
                                val col = ((nx - 0.18f) / 0.16f).toInt().coerceIn(0, 3)
                                val row = ((ny - 0.32f) / 0.20f).toInt().coerceIn(0, 1)
                                selectedElementIdx = (row * 4 + col).coerceIn(0, 7); SoundEffects.playClick()
                            }
                            LabExperimentId.STATES_OF_MATTER -> if (ny > 0.65f) { burnerOn = !burnerOn; SoundEffects.playClick() }
                            LabExperimentId.ACID_AND_BASE -> {
                                when {
                                    nx < 0.36f -> { currentPh = (currentPh - 1.5f).coerceAtLeast(1f); SoundEffects.playBubble() }
                                    nx in 0.36f..0.64f -> { currentPh = 7.0f; SoundEffects.playBubble() }
                                    else -> { currentPh = (currentPh + 1.5f).coerceAtMost(14f); SoundEffects.playBubble() }
                                }
                            }
                            LabExperimentId.PH_SCALE -> {
                                val gridLeft = 0.05f; val colW = 0.21f; val colGap = 0.02f
                                val gridTop = 0.30f; val rowH = 0.078f; val rowGap = 0.016f
                                var hitSample = -1
                                for (idx in PH_LAB_SAMPLES.indices) {
                                    val c = idx % 2; val r = idx / 2
                                    val x0 = gridLeft + c * (colW + colGap)
                                    val y0 = gridTop + r * (rowH + rowGap)
                                    if (nx in x0..(x0 + colW) && ny in y0..(y0 + rowH)) {
                                        hitSample = idx
                                        break
                                    }
                                }
                                if (hitSample >= 0) {
                                    phSampleIdx = hitSample
                                    phCustomSelected = false
                                    phDilutedCount = 0
                                    phTargetVal = PH_LAB_SAMPLES[hitSample].ph
                                    phLiquidLevel = 0.56f
                                    phPourColor = phIndicatorColor(phTargetVal)
                                    phPourTimer = 0.70f
                                    SoundEffects.playBubble()
                                } else if (ny in 0.685f..0.760f && nx in 0.05f..0.275f) {
                                    // + Add Water (Dilute toward pH 7.0)
                                    phTargetVal = (phTargetVal + (7.0f - phTargetVal) * 0.35f).coerceIn(0f, 14f)
                                    phLiquidLevel = (phLiquidLevel + 0.07f).coerceAtMost(0.86f)
                                    phDilutedCount += 1
                                    phPourColor = Color(0xFF38BDF8)
                                    phPourTimer = 0.72f
                                    SoundEffects.playBubble()
                                } else if (ny in 0.685f..0.760f && nx in 0.295f..0.49f) {
                                    // Reset Beaker
                                    phSampleIdx = 4
                                    phCustomSelected = false
                                    phDilutedCount = 0
                                    phTargetVal = 7.0f
                                    phLiquidLevel = 0.56f
                                    phPourColor = phIndicatorColor(7.0f)
                                    phPourTimer = 0.45f
                                    SoundEffects.playClick()
                                } else if (ny in 0.13f..0.24f && nx in 0.14f..0.86f) {
                                    val tappedPh = (((nx - 0.14f) / 0.72f) * 14f).coerceIn(0f, 14f)
                                    phCustomSelected = true
                                    phDilutedCount = 0
                                    phTargetVal = (tappedPh * 10f).roundToInt() / 10f
                                    phPourColor = phIndicatorColor(phTargetVal)
                                    phPourTimer = 0.50f
                                    SoundEffects.playClick()
                                }
                            }
                            LabExperimentId.CHEMICAL_REACTION -> { nailDipped = !nailDipped; if (!nailDipped) feReaction = 0.05f; SoundEffects.playBubble() }
                            LabExperimentId.SEPARATION_OF_MIXTURES -> { filtrationProgress = 0.05f; SoundEffects.playBubble() }
                            LabExperimentId.EVAPORATION -> { burnerOn = !burnerOn; SoundEffects.playClick() }
                            LabExperimentId.CRYSTALLIZATION -> { crystalSize = 0.10f; SoundEffects.playClick() }
                            LabExperimentId.ELECTROLYSIS_OF_WATER -> { elecOn = !elecOn; SoundEffects.playSpark() }
                            LabExperimentId.RUSTING_OF_IRON -> { rustProgress = 0.05f; SoundEffects.playClick() }
                            LabExperimentId.METALS_AND_NON_METALS -> { selectedMaterialIdx = (selectedMaterialIdx + 1) % 4; SoundEffects.playSpark() }
                            LabExperimentId.SOLUBILITY -> { solubilityLevel = (solubilityLevel + 0.18f).coerceAtMost(1f); SoundEffects.playBubble() }
                            LabExperimentId.DIFFUSION_OF_INK -> {
                                if (nx > 0.65f) { inkHotWater = !inkHotWater; inkSpread = 0.06f }
                                else inkSpread = 0.06f
                                SoundEffects.playBubble()
                            }
                            else -> Unit
                        }
                    }
                }
                .pointerInput(experiment) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val nx = start.x / size.width; val ny = start.y / size.height
                            if (experiment == LabExperimentId.MOLECULE_BUILDER) {
                                draggingAtom = bondAtoms.indexOfFirst { hypot(nx - it.xNorm, ny - it.yNorm) < 0.08f }
                            }
                        },
                        onDragEnd = { draggingAtom = -1 },
                        onDragCancel = { draggingAtom = -1 },
                        onDrag = { change, _ ->
                            change.consume()
                            val nx = change.position.x / size.width; val ny = change.position.y / size.height
                            when (experiment) {
                                LabExperimentId.MOLECULE_BUILDER -> if (draggingAtom in bondAtoms.indices) {
                                    bondAtoms[draggingAtom].xNorm = nx.coerceIn(0.10f, 0.90f)
                                    bondAtoms[draggingAtom].yNorm = ny.coerceIn(0.26f, 0.76f)
                                }
                                LabExperimentId.STATES_OF_MATTER -> pistonNormY = ny.coerceIn(0.28f, 0.62f)
                                LabExperimentId.SOLUBILITY -> {
                                    stirX = nx.coerceIn(0.42f, 0.58f)
                                    solubilityLevel = (solubilityLevel + 0.008f).coerceAtMost(1f)
                                }
                                else -> Unit
                            }
                        }
                    )
                }
        ) {
            val w = size.width; val h = size.height; val tableY = h * 0.775f
            when (experiment) {
                LabExperimentId.ATOMIC_STRUCTURE -> drawAtomScene(w, h, tableY, atomIdx, timeSec, textMeasurer)
                LabExperimentId.MOLECULE_BUILDER -> drawMoleculeScene(w, h, tableY, bondAtoms, textMeasurer)
                LabExperimentId.PERIODIC_TABLE -> drawPeriodicScene(w, h, tableY, selectedElementIdx, textMeasurer)
                LabExperimentId.STATES_OF_MATTER -> drawStatesScene(w, h, tableY, bunsenBmp, pistonNormY, burnerOn, matterTempC, particles, timeSec, textMeasurer)
                LabExperimentId.ACID_AND_BASE -> drawAcidBaseScene(w, h, tableY, beakerBmp, currentPh, textMeasurer)
                LabExperimentId.PH_SCALE -> drawPhScaleScene(
                    w, h, tableY, beakerBmp,
                    phSampleIdx, phAnimatedVal, phLiquidLevel, phDilutedCount,
                    phCustomSelected, phPourTimer, phPourColor, timeSec, textMeasurer
                )
                LabExperimentId.CHEMICAL_REACTION -> drawFeCuSo4Scene(w, h, tableY, beakerBmp, nailDipped, feReaction, timeSec, textMeasurer)
                LabExperimentId.SEPARATION_OF_MIXTURES -> drawSeparationScene(w, h, tableY, flaskBmp, filtrationProgress, timeSec, textMeasurer)
                LabExperimentId.EVAPORATION -> drawEvaporationScene(w, h, tableY, bunsenBmp, beakerBmp, burnerOn, evapProgress, timeSec, textMeasurer)
                LabExperimentId.CONDENSATION -> drawCondensationScene(w, h, tableY, beakerBmp, timeSec, textMeasurer)
                LabExperimentId.CRYSTALLIZATION -> drawCrystallizationScene(w, h, tableY, beakerBmp, crystalSize, textMeasurer)
                LabExperimentId.ELECTROLYSIS_OF_WATER -> drawElectrolysisScene(w, h, tableY, beakerBmp, elecOn, timeSec, textMeasurer)
                LabExperimentId.RUSTING_OF_IRON -> drawRustingScene(w, h, tableY, beakerBmp, rustProgress, textMeasurer)
                LabExperimentId.METALS_AND_NON_METALS -> drawMetalsNonMetalsScene(w, h, tableY, selectedMaterialIdx, textMeasurer)
                LabExperimentId.SOLUBILITY -> drawSolubilityScene(w, h, tableY, beakerBmp, stirX, solubilityLevel, textMeasurer)
                LabExperimentId.DIFFUSION_OF_INK -> drawDiffusionInkScene(w, h, tableY, beakerBmp, inkSpread, inkHotWater, textMeasurer)
                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawAtomScene(w: Float, h: Float, tableY: Float, atomIdx: Int, timeSec: Float, tm: TextMeasurer) {
    val names = listOf("Hydrogen (H, Z=1)", "Helium (He, Z=2)", "Carbon (C, Z=6)", "Oxygen (O, Z=8)", "Sodium (Na, Z=11)")
    val electrons = listOf(listOf(1), listOf(2), listOf(2, 4), listOf(2, 6), listOf(2, 8, 1))
    val cx = w * 0.50f; val cy = tableY - h * 0.28f
    drawGlassTableShadow(cx, tableY + 2f, w * 0.14f, 14f, 0.24f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFBAE6FD), Color(0xFF38BDF8))), Offset(cx - 56f, tableY - 22f), Size(112f, 22f), CornerRadius(10f, 10f))
    electrons[atomIdx].forEachIndexed { sIdx, count ->
        val r = 64f + sIdx * 52f
        drawCircle(Color(0xFF0EA5E9).copy(alpha = 0.45f), r, Offset(cx, cy), style = Stroke(2.5f))
        for (e in 0 until count) {
            val a = timeSec * (1.8f - sIdx * 0.4f) + e * (2f * PI.toFloat() / count)
            draw3DSphere(Offset(cx + cos(a) * r, cy + sin(a) * r), 10f, Color(0xFF38BDF8), Color.White)
        }
    }
    draw3DSphere(Offset(cx, cy), 28f, Color(0xFFEF4444), Color(0xFFFCA5A5))
    drawText(tm, "${names[atomIdx]}  •  Tap atom to switch element", Offset(w * 0.34f, cy - 190f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.5.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawMoleculeScene(w: Float, h: Float, tableY: Float, atoms: List<LabBondAtom>, tm: TextMeasurer) {
    for (i in atoms.indices) for (j in i + 1 until atoms.size) {
        val p1 = Offset(w * atoms[i].xNorm, h * atoms[i].yNorm); val p2 = Offset(w * atoms[j].xNorm, h * atoms[j].yNorm)
        if (hypot(p2.x - p1.x, p2.y - p1.y) < w * 0.22f) {
            drawLine(Color(0xFF0EA5E9), p1, p2, strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.7f), p1, p2, strokeWidth = 3.5f, cap = StrokeCap.Round)
        }
    }
    for (a in atoms) {
        val pos = Offset(w * a.xNorm, h * a.yNorm)
        drawGlassTableShadow(pos.x, tableY + 2f, a.radius * 0.9f, 10f, 0.16f)
        draw3DSphere(pos, a.radius, a.color, Color.White)
        drawText(tm, a.symbol, Offset(pos.x - 10f, pos.y - 10f), TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold))
    }
    drawText(tm, "Drag 3D atoms close together to form bonds", Offset(w * 0.32f, tableY - h * 0.45f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
}

private fun DrawScope.drawPeriodicScene(w: Float, h: Float, tableY: Float, selectedIdx: Int, tm: TextMeasurer) {
    val elements = listOf(
        Triple("1  H", "Hydrogen", Color(0xFF0EA5E9)), Triple("2  He", "Helium", Color(0xFF8B5CF6)),
        Triple("6  C", "Carbon", Color(0xFF10B981)), Triple("7  N", "Nitrogen", Color(0xFF3B82F6)),
        Triple("8  O", "Oxygen", Color(0xFFEF4444)), Triple("11 Na", "Sodium", Color(0xFFF59E0B)),
        Triple("17 Cl", "Chlorine", Color(0xFF22C55E)), Triple("26 Fe", "Iron", Color(0xFF64748B))
    )
    elements.forEachIndexed { idx, (sym, name, col) ->
        val bx = w * (0.20f + (idx % 4) * 0.15f); val by = tableY - h * (0.30f - (idx / 4) * 0.17f); val sel = idx == selectedIdx
        drawGlassTableShadow(bx + 54f, by + 94f, 48f, 10f, if (sel) 0.30f else 0.15f)
        drawRoundRect(Brush.verticalGradient(listOf(col.copy(alpha = 0.85f), col)), Offset(bx, by), Size(108f, 88f), CornerRadius(14f, 14f))
        drawRoundRect(if (sel) Color.White else Color.White.copy(alpha = 0.6f), Offset(bx, by), Size(108f, 88f), CornerRadius(14f, 14f), style = Stroke(if (sel) 4f else 2f))
        drawText(tm, sym, Offset(bx + 14f, by + 16f), TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold))
        drawText(tm, name, Offset(bx + 14f, by + 50f), TextStyle(color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp))
    }
}

private fun DrawScope.drawStatesScene(
    w: Float, h: Float, tableY: Float, bunsenBmp: ImageBitmap, pistonNormY: Float,
    burnerOn: Boolean, tempC: Float, particles: List<LabMoleculeParticle>, timeSec: Float, tm: TextMeasurer
) {
    val cx = w * 0.50f; val cylW = w * 0.22f; val cylBot = tableY - if (burnerOn) 90f else 10f; val cylTop = h * 0.26f
    drawGlassTableShadow(cx, tableY + 2f, cylW * 0.65f, 16f, 0.25f)
    if (burnerOn) {
        drawImage(bunsenBmp, dstOffset = IntOffset((cx - 42f).roundToInt(), (tableY - 96f).roundToInt()), dstSize = IntSize(84, 96))
        draw3DCandleFlame(Offset(cx, tableY - 88f), 40f, 0f, timeSec, 0.5f, true)
    }
    drawRoundRect(Color(0x44BAE6FD), Offset(cx - cylW / 2f, cylTop), Size(cylW, cylBot - cylTop), CornerRadius(14f, 14f))
    drawRoundRect(Color(0xEEFFFFFF), Offset(cx - cylW / 2f, cylTop), Size(cylW, cylBot - cylTop), CornerRadius(14f, 14f), style = Stroke(3f))
    val py = (h * pistonNormY).coerceIn(cylTop + 20f, cylBot - 60f)
    drawRoundRect(Color(0xFF64748B), Offset(cx - cylW / 2f + 4f, py), Size(cylW - 8f, 18f), CornerRadius(6f, 6f))
    drawLine(Color(0xFF94A3B8), Offset(cx, py), Offset(cx, cylTop - 40f), strokeWidth = 9f, cap = StrokeCap.Round)
    val pColor = if (tempC > 100f) Color(0xFFEF4444) else if (tempC > 50f) Color(0xFFF59E0B) else Color(0xFF0EA5E9)
    for (m in particles) draw3DSphere(Offset(w * m.x, (h * m.y).coerceIn(py + 24f, cylBot - 10f)), 9f, pColor, Color.White)
    val stateLabel = if (tempC < 40f) "Solid / Cool" else if (tempC < 100f) "Liquid" else "Gas"
    drawText(tm, "$stateLabel (${tempC.roundToInt()}°C)  •  Drag piston or tap bottom for burner", Offset(w * 0.28f, cylTop - 46f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawAcidBaseScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, ph: Float, tm: TextMeasurer
) {
    val phColor = phIndicatorColor(ph)
    draw3DSpriteBeaker(beakerBmp, w * 0.50f, tableY, w * 0.19f, h * 0.34f, 0.68f, phColor)
    draw3DSpriteBeaker(beakerBmp, w * 0.22f, tableY, 84f, 118f, 0.62f, Color(0xFFEF4444))
    draw3DSpriteBeaker(beakerBmp, w * 0.78f, tableY, 84f, 118f, 0.62f, Color(0xFF7C3AED))
    drawText(tm, "HCl (Acid)", Offset(w * 0.22f - 36f, tableY - 144f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold))
    drawText(tm, "NaOH (Base)", Offset(w * 0.78f - 44f, tableY - 144f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold))
    drawText(tm, "pH = ${"%.1f".format(ph)}  •  Tap HCl, Beaker (Reset) or NaOH", Offset(w * 0.28f, tableY - h * 0.42f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawPhScaleScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap,
    sampleIdx: Int, animatedPh: Float, liquidLevel: Float, dilutedCount: Int,
    customSelected: Boolean, pourTimer: Float, pourColor: Color, timeSec: Float, tm: TextMeasurer
) {
    val activeColor = phIndicatorColor(animatedPh)
    val nature = when {
        animatedPh < 3.0f -> "Strongly Acidic"
        animatedPh < 6.5f -> "Weakly Acidic"
        animatedPh <= 7.5f -> "Neutral"
        animatedPh < 10.5f -> "Weakly Basic"
        else -> "Strongly Basic"
    }
    val activeTitle = if (customSelected) {
        "Custom Solution"
    } else {
        val baseName = PH_LAB_SAMPLES[sampleIdx].name
        if (dilutedCount > 0) "$baseName (Diluted ×$dilutedCount)" else baseName
    }

    // 1. Top Digital pH Readout Pill
    val badgeW = w * 0.72f
    val badgeLeft = w * 0.14f
    val badgeTop = h * 0.035f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xEE0F172A), Color(0xEE1E293B))),
        topLeft = Offset(badgeLeft, badgeTop),
        size = Size(badgeW, h * 0.085f),
        cornerRadius = CornerRadius(18f, 18f)
    )
    drawRoundRect(
        color = activeColor.copy(alpha = 0.75f),
        topLeft = Offset(badgeLeft, badgeTop),
        size = Size(badgeW, h * 0.085f),
        cornerRadius = CornerRadius(18f, 18f),
        style = Stroke(2.5f)
    )
    drawCircle(activeColor, 11f, Offset(badgeLeft + 26f, badgeTop + h * 0.0425f))
    drawText(
        tm,
        "pH ${"%.1f".format(animatedPh)}   •   $nature   •   $activeTitle",
        Offset(badgeLeft + 48f, badgeTop + h * 0.022f),
        TextStyle(color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
    )

    // 2. Interactive 0-14 Universal Indicator Spectrum Bar + Sliding Pointer
    val barLeft = w * 0.14f
    val barW = w * 0.72f
    val barTop = h * 0.145f
    val barH = h * 0.052f
    val segW = barW / 15f
    for (i in 0..14) {
        val segCol = phIndicatorColor(i.toFloat())
        val isNearest = i == animatedPh.roundToInt().coerceIn(0, 14)
        drawRoundRect(
            color = segCol,
            topLeft = Offset(barLeft + i * segW + 2f, if (isNearest) barTop - 4f else barTop),
            size = Size(segW - 4f, if (isNearest) barH + 8f else barH),
            cornerRadius = CornerRadius(8f, 8f)
        )
        drawText(
            tm,
            "$i",
            Offset(barLeft + i * segW + segW * 0.30f, barTop + barH + 6f),
            TextStyle(color = Color(0xFF334155), fontSize = 11.5.sp, fontWeight = if (isNearest) FontWeight.Bold else FontWeight.Medium)
        )
    }
    val pointerX = barLeft + (animatedPh.coerceIn(0f, 14f) / 14f) * barW
    drawCircle(Color.White, 12f, Offset(pointerX, barTop + barH / 2f))
    drawCircle(activeColor, 8.5f, Offset(pointerX, barTop + barH / 2f))
    drawCircle(Color(0xFF0F172A), 12f, Offset(pointerX, barTop + barH / 2f), style = Stroke(2.2f))

    // 3. Left Grid of 8 Tappable Substance Reagent Cards (2x4)
    val gridLeft = w * 0.05f
    val colW = w * 0.21f
    val colGap = w * 0.02f
    val gridTop = h * 0.30f
    val rowH = h * 0.078f
    val rowGap = h * 0.016f
    PH_LAB_SAMPLES.forEachIndexed { idx, item ->
        val c = idx % 2; val r = idx / 2
        val cx0 = gridLeft + c * (colW + colGap)
        val cy0 = gridTop + r * (rowH + rowGap)
        val itemCol = phIndicatorColor(item.ph)
        val selected = !customSelected && idx == sampleIdx
        drawRoundRect(
            brush = Brush.verticalGradient(
                if (selected) listOf(Color.White, itemCol.copy(alpha = 0.22f))
                else listOf(Color(0xEEFFFFFF), Color(0xCCE2E8F0))
            ),
            topLeft = Offset(cx0, cy0),
            size = Size(colW, rowH),
            cornerRadius = CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = if (selected) itemCol else Color(0xFFCBD5E1),
            topLeft = Offset(cx0, cy0),
            size = Size(colW, rowH),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(if (selected) 3.2f else 1.5f)
        )
        drawCircle(itemCol, 10f, Offset(cx0 + 20f, cy0 + rowH * 0.50f))
        drawText(
            tm,
            item.name,
            Offset(cx0 + 38f, cy0 + rowH * 0.18f),
            TextStyle(color = Color(0xFF0F172A), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        )
        drawText(
            tm,
            "pH ${item.ph}",
            Offset(cx0 + 38f, cy0 + rowH * 0.54f),
            TextStyle(color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        )
    }

    // 4. Bottom Action Buttons (+ Add Water & Reset)
    val btnY = h * 0.685f
    val btnH = h * 0.068f
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF0EA5E9))),
        topLeft = Offset(w * 0.05f, btnY),
        size = Size(w * 0.225f, btnH),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawText(
        tm,
        "+ Add Water (Dilute)",
        Offset(w * 0.068f, btnY + btnH * 0.28f),
        TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF334155), Color(0xFF475569))),
        topLeft = Offset(w * 0.295f, btnY),
        size = Size(w * 0.195f, btnH),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawText(
        tm,
        "Reset Beaker",
        Offset(w * 0.332f, btnY + btnH * 0.28f),
        TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    )

    // 5. Right-Center 3D Glass Beaker + Dipped Litmus Strip + Pouring Droplets
    val beakerCenterX = w * 0.72f
    val beakerW = w * 0.21f
    val beakerH = h * 0.40f
    draw3DSpriteBeaker(beakerBmp, beakerCenterX, tableY, beakerW, beakerH, liquidLevel, activeColor)

    // Dipped Universal Indicator Paper Strip
    val stripX = beakerCenterX + beakerW * 0.14f
    val stripTop = tableY - beakerH * 1.05f
    val stripW = 20f
    val stripTotalH = beakerH * 0.62f
    val submergedStart = stripTop + stripTotalH * 0.48f
    drawRoundRect(Color(0xFFFEF3C7), Offset(stripX, stripTop), Size(stripW, stripTotalH * 0.50f), CornerRadius(4f, 4f))
    drawRoundRect(activeColor, Offset(stripX, submergedStart), Size(stripW, stripTotalH * 0.52f), CornerRadius(4f, 4f))
    drawRoundRect(Color(0x880F172A), Offset(stripX, stripTop), Size(stripW, stripTotalH), CornerRadius(4f, 4f), style = Stroke(1.5f))
    drawText(
        tm,
        "Indicator Strip",
        Offset(stripX - 28f, stripTop - 24f),
        TextStyle(color = Color(0xFF334155), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    )

    // Animated Pouring Droplets when switching substance or diluting
    if (pourTimer > 0.01f) {
        for (d in 0..4) {
            val fallFrac = ((1f - pourTimer / 0.72f) * 1.4f + d * 0.14f) % 1f
            val dy = (tableY - beakerH * 1.15f) + fallFrac * (beakerH * 0.55f)
            val dx = beakerCenterX - 18f + sin(timeSec * 8f + d) * 6f
            drawCircle(pourColor.copy(alpha = 0.85f), 7f, Offset(dx, dy))
        }
    }
}

private fun DrawScope.drawFeCuSo4Scene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, nailDipped: Boolean, progress: Float, timeSec: Float, tm: TextMeasurer
) {
    val liqColor = lerp(Color(0xFF0EA5E9), Color(0xFF10B981), progress)
    draw3DSpriteBeaker(beakerBmp, w * 0.50f, tableY, w * 0.21f, h * 0.36f, 0.70f, liqColor)
    val nailTopY = if (nailDipped) tableY - h * 0.34f else tableY - h * 0.54f
    val nailColor = lerp(Color(0xFF94A3B8), Color(0xFFB45309), progress)
    drawLine(nailColor, Offset(w * 0.50f, nailTopY), Offset(w * 0.50f, nailTopY + h * 0.26f), strokeWidth = 14f, cap = StrokeCap.Round)
    if (nailDipped) for (i in 0..5) {
        val by = (nailTopY + h * 0.26f) - ((timeSec * 45f + i * 24f) % (h * 0.18f))
        drawCircle(Color.White.copy(alpha = 0.65f), 4f, Offset(w * 0.50f + sin(i * 2f + timeSec) * 14f, by))
    }
    drawText(tm, "Fe + CuSO₄ → FeSO₄ + Cu (${(progress * 100).roundToInt()}%)  •  Tap to dip/remove", Offset(w * 0.25f, tableY - h * 0.44f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawSeparationScene(
    w: Float, h: Float, tableY: Float, flaskBmp: ImageBitmap, progress: Float, timeSec: Float, tm: TextMeasurer
) {
    val cx = w * 0.50f
    draw3DSpriteBeaker(flaskBmp, cx, tableY, w * 0.15f, h * 0.26f, (progress * 0.75f).coerceIn(0.05f, 0.80f), Color(0xFF38BDF8))
    val funnelTopY = tableY - h * 0.44f
    val funnel = Path().apply {
        moveTo(cx - 75f, funnelTopY); lineTo(cx + 75f, funnelTopY); lineTo(cx + 12f, funnelTopY + 95f)
        lineTo(cx + 12f, funnelTopY + 135f); lineTo(cx - 12f, funnelTopY + 135f); lineTo(cx - 12f, funnelTopY + 95f); close()
    }
    drawPath(funnel, color = Color(0x66BAE6FD)); drawPath(funnel, color = Color.White, style = Stroke(2.8f))
    if (progress < 0.98f) drawCircle(Color(0xFF0EA5E9), 6f, Offset(cx, funnelTopY + 135f + ((timeSec * 140f) % 90f)))
    drawText(tm, "Filtration  •  Tap anywhere to pour mixture again", Offset(w * 0.33f, funnelTopY - 36f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawEvaporationScene(
    w: Float, h: Float, tableY: Float, bunsenBmp: ImageBitmap, beakerBmp: ImageBitmap, burnerOn: Boolean, progress: Float, timeSec: Float, tm: TextMeasurer
) {
    val cx = w * 0.50f
    val dishY = tableY - 96f
    drawImage(bunsenBmp, dstOffset = IntOffset((cx - 42f).roundToInt(), (tableY - 96f).roundToInt()), dstSize = IntSize(84, 96))
    if (burnerOn) draw3DCandleFlame(Offset(cx, tableY - 88f), 38f, 0f, timeSec, 0.2f, true)
    draw3DSpriteBeaker(beakerBmp, cx, dishY, 150f, 115f, (0.72f * (1f - progress * 0.85f)).coerceAtLeast(0.08f), Color(0xFF38BDF8))
    if (burnerOn) for (i in 0..6) {
        val vy = dishY - 120f - ((timeSec * 70f + i * 26f) % 140f)
        drawCircle(Color.White.copy(alpha = 0.65f), 7f, Offset(cx - 45f + i * 15f + sin(timeSec * 2f + i) * 8f, vy))
    }
    if (progress > 0.6f) for (i in -3..3) drawCircle(Color.White, 5f, Offset(cx + i * 14f, dishY - 14f))
    drawText(tm, "Evaporation: ${(progress * 100).roundToInt()}%  •  Tap to toggle Bunsen Burner (${if (burnerOn) "ON" else "OFF"})", Offset(w * 0.24f, dishY - 210f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawCondensationScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, timeSec: Float, tm: TextMeasurer
) {
    val cx = w * 0.50f
    draw3DSpriteBeaker(beakerBmp, cx, tableY, w * 0.19f, h * 0.30f, 0.55f, Color(0xFF38BDF8))
    val plateY = tableY - h * 0.36f
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFBAE6FD), Color.White, Color(0xFF7DD3FC))), Offset(cx - 140f, plateY), Size(280f, 18f), CornerRadius(9f, 9f))
    for (i in -1..1) drawRoundRect(Color(0xFFE0F2FE), Offset(cx + i * 48f - 16f, plateY - 26f), Size(32f, 24f), CornerRadius(6f, 6f))
    for (i in 0..4) {
        val vy = tableY - h * 0.20f - ((timeSec * 45f + i * 22f) % (h * 0.14f))
        drawCircle(Color.White.copy(alpha = 0.6f), 6f, Offset(cx - 48f + i * 24f, vy))
        val dy = plateY + 22f + ((timeSec * 85f + i * 31f) % (h * 0.14f))
        drawCircle(Color(0xFF0EA5E9), 5f, Offset(cx - 36f + i * 18f, dy))
    }
    drawText(tm, "Warm Vapor Cools on Ice Plate → Liquid Droplets", Offset(w * 0.31f, plateY - 62f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawCrystallizationScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, crystalSize: Float, tm: TextMeasurer
) {
    val cx = w * 0.50f
    draw3DSpriteBeaker(beakerBmp, cx, tableY, w * 0.21f, h * 0.36f, 0.75f, Color(0xFF0284C7))
    drawLine(Color(0xFF475569), Offset(cx - 95f, tableY - h * 0.38f), Offset(cx + 95f, tableY - h * 0.38f), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(cx, tableY - h * 0.38f), Offset(cx, tableY - h * 0.14f), strokeWidth = 2.5f)
    val r = 18f + crystalSize * 46f
    val cy = tableY - h * 0.14f
    val crystal = Path().apply {
        moveTo(cx, cy - r); lineTo(cx + r * 0.75f, cy); lineTo(cx, cy + r); lineTo(cx - r * 0.75f, cy); close()
    }
    drawPath(crystal, brush = Brush.linearGradient(listOf(Color(0xFF7DD3FC), Color(0xFF1D4ED8))))
    drawPath(crystal, color = Color.White, style = Stroke(2.5f))
    drawText(tm, "CuSO₄ Crystal Growth: ${(crystalSize * 100).roundToInt()}%  •  Tap to restart", Offset(w * 0.28f, tableY - h * 0.45f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawElectrolysisScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, elecOn: Boolean, timeSec: Float, tm: TextMeasurer
) {
    val cx = w * 0.50f
    draw3DSpriteBeaker(beakerBmp, cx, tableY, w * 0.22f, h * 0.36f, 0.75f, Color(0xFF38BDF8))
    drawRoundRect(Color(0xFF334155), Offset(cx - 54f, tableY - h * 0.42f), Size(16f, h * 0.35f), CornerRadius(5f, 5f))
    drawRoundRect(Color(0xFF334155), Offset(cx + 38f, tableY - h * 0.42f), Size(16f, h * 0.35f), CornerRadius(5f, 5f))
    if (elecOn) for (i in 0..6) {
        val by = tableY - 25f - ((timeSec * 85f + i * 28f) % (h * 0.24f))
        drawCircle(Color.White.copy(alpha = 0.8f), 4.5f, Offset(cx - 46f + sin(i + timeSec) * 6f, by))
        if (i % 2 == 0) drawCircle(Color.White.copy(alpha = 0.7f), 4f, Offset(cx + 46f + cos(i + timeSec) * 5f, by))
    }
    drawText(tm, "2H₂O → 2H₂ (Cathode) + O₂ (Anode)  •  Tap to toggle (${if (elecOn) "ON" else "OFF"})", Offset(w * 0.24f, tableY - h * 0.48f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawRustingScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, progress: Float, tm: TextMeasurer
) {
    val tubes = listOf(Triple(0.26f, "Air + Water (Rusts)", true), Triple(0.50f, "Boiled Water + Oil", false), Triple(0.74f, "Dry Air + CaCl₂", false))
    for ((xNorm, label, rusts) in tubes) {
        val tx = w * xNorm
        draw3DSpriteBeaker(beakerBmp, tx, tableY, 102f, h * 0.32f, if (rusts || xNorm == 0.50f) 0.55f else 0.0f, Color(0xFF38BDF8))
        val nailCol = if (rusts) lerp(Color(0xFF94A3B8), Color(0xFFB45309), progress) else Color(0xFF94A3B8)
        drawLine(nailCol, Offset(tx, tableY - h * 0.24f), Offset(tx, tableY - 20f), strokeWidth = 12f, cap = StrokeCap.Round)
        drawText(tm, label, Offset(tx - 58f, tableY - h * 0.38f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold))
    }
}

private fun DrawScope.drawMetalsNonMetalsScene(w: Float, h: Float, tableY: Float, matIdx: Int, tm: TextMeasurer) {
    val mats = listOf(Triple("Copper (Metal)", true, Color(0xFFD97706)), Triple("Iron (Metal)", true, Color(0xFF94A3B8)), Triple("Sulfur (Non-metal)", false, Color(0xFFFACC15)), Triple("Wood (Non-metal)", false, Color(0xFF92400E)))
    val (name, conducts, col) = mats[matIdx]
    val cx = w * 0.50f; val top = tableY - h * 0.34f
    drawRoundRect(Color(0xFF475569), Offset(cx - 160f, top), Size(320f, h * 0.28f), CornerRadius(14f, 14f), style = Stroke(7f))
    draw3DSphere(Offset(cx, top), 30f, if (conducts) Color(0xFFFACC15) else Color(0xFFCBD5E1), Color.White)
    drawRoundRect(col, Offset(cx - 75f, tableY - h * 0.08f), Size(150f, 24f), CornerRadius(8f, 8f))
    drawText(tm, "$name  →  ${if (conducts) "Conducts Electricity (Bulb ON)" else "Insulator (Bulb OFF)"}  •  Tap to switch", Offset(w * 0.23f, top - 62f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawSolubilityScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, stirX: Float, level: Float, tm: TextMeasurer
) {
    val cx = w * 0.50f
    draw3DSpriteBeaker(beakerBmp, cx, tableY, w * 0.21f, h * 0.34f, 0.72f, lerp(Color(0xFFBAE6FD), Color(0xFF0284C7), level * 0.6f))
    drawLine(Color.White, Offset(w * stirX, tableY - h * 0.42f), Offset(w * stirX, tableY - 24f), strokeWidth = 8f, cap = StrokeCap.Round)
    val crystals = ((1f - level) * 8).roundToInt().coerceAtLeast(0)
    for (i in 0 until crystals) drawCircle(Color.White, 6f, Offset(cx - 35f + i * 10f, tableY - 18f))
    drawText(tm, "Dissolved: ${(level * 100).roundToInt()}%  •  Drag glass rod to stir or tap to add salt", Offset(w * 0.26f, tableY - h * 0.48f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawDiffusionInkScene(
    w: Float, h: Float, tableY: Float, beakerBmp: ImageBitmap, spread: Float, hotWater: Boolean, tm: TextMeasurer
) {
    val cx = w * 0.50f
    draw3DSpriteBeaker(beakerBmp, cx, tableY, w * 0.21f, h * 0.36f, 0.75f, lerp(Color(0xFFBAE6FD), Color(0xFF1D4ED8), spread * 0.85f))
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xDD1E3A8A), Color(0x663B82F6), Color.Transparent), Offset(cx, tableY - h * 0.20f), 16f + spread * 105f),
        radius = 16f + spread * 105f,
        center = Offset(cx, tableY - h * 0.20f)
    )
    drawText(tm, "${if (hotWater) "Hot Water (Fast Diffusion)" else "Cold Water (Slow Diffusion)"}  •  Tap Left (Reset) / Right (Toggle Temp)", Offset(w * 0.20f, tableY - h * 0.44f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
}
