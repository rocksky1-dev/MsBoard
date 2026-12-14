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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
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
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BiologyLabStage(experiment: LabExperimentId, resetTrigger: Int) {
    val textMeasurer = rememberTextMeasurer()
    val heartBmp = ImageBitmap.imageResource(R.drawable.lab_3d_heart)
    val lungsBmp = ImageBitmap.imageResource(R.drawable.lab_3d_lungs)
    val brainBmp = ImageBitmap.imageResource(R.drawable.lab_3d_brain)
    val digestBmp = ImageBitmap.imageResource(R.drawable.lab_3d_digestive)
    val skelBmp = ImageBitmap.imageResource(R.drawable.lab_3d_skeleton)
    val plantCellBmp = ImageBitmap.imageResource(R.drawable.lab_3d_plant_cell)
    val animalCellBmp = ImageBitmap.imageResource(R.drawable.lab_3d_animal_cell)
    val flowerBmp = ImageBitmap.imageResource(R.drawable.lab_3d_flower)
    val dnaBmp = ImageBitmap.imageResource(R.drawable.lab_3d_dna)
    val eyeBmp = ImageBitmap.imageResource(R.drawable.lab_3d_eye)

    var timeSec by remember { mutableFloatStateOf(0f) }

    var heartBpm by remember { mutableFloatStateOf(76f) }
    var diaphragmPull by remember { mutableFloatStateOf(0.55f) }
    var selectedBrainLobe by remember { mutableIntStateOf(0) }
    var digestProgress by remember { mutableFloatStateOf(0.18f) }
    var selectedBone by remember { mutableIntStateOf(0) }
    var selectedOrganelle by remember { mutableIntStateOf(0) }
    var sunDistanceNorm by remember { mutableFloatStateOf(0.60f) }
    var transpirationDrops by remember { mutableFloatStateOf(0.30f) }
    var selectedFlowerPart by remember { mutableIntStateOf(0) }
    var germStage by remember { mutableIntStateOf(2) } // 0..3
    var dnaSpin by remember { mutableFloatStateOf(0f) }
    var dnaUnzip by remember { mutableFloatStateOf(0.20f) }
    var foodLevel by remember { mutableIntStateOf(0) }
    var eyeMode by remember { mutableIntStateOf(0) } // 0=Normal, 1=Myopia, 2=Hypermetropia
    var raisinHypertonic by remember { mutableStateOf(false) }
    var raisinScale by remember { mutableFloatStateOf(1.0f) }
    var onionStained by remember { mutableStateOf(true) }

    LaunchedEffect(experiment, resetTrigger) {
        heartBpm = 76f; diaphragmPull = 0.55f; selectedBrainLobe = 0; digestProgress = 0.10f
        selectedBone = 0; selectedOrganelle = 0; sunDistanceNorm = 0.60f; transpirationDrops = 0.20f
        selectedFlowerPart = 0; germStage = 1; dnaSpin = 0f; dnaUnzip = 0.20f
        foodLevel = 0; eyeMode = 0; raisinHypertonic = false; raisinScale = 1.0f; onionStained = true
    }

    LaunchedEffect(experiment) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns
                timeSec += dt
                when (experiment) {
                    LabExperimentId.HUMAN_DIGESTIVE_SYSTEM -> {
                        digestProgress += dt * 0.12f
                        if (digestProgress > 1f) digestProgress = 0.05f
                    }
                    LabExperimentId.TRANSPIRATION -> {
                        transpirationDrops = (transpirationDrops + dt * 0.08f).coerceAtMost(1f)
                    }
                    LabExperimentId.DNA_STRUCTURE -> dnaSpin += dt * 0.85f
                    LabExperimentId.OSMOSIS_IN_RAISINS -> {
                        val target = if (raisinHypertonic) 0.72f else 1.38f
                        raisinScale += (target - raisinScale) * (dt * 1.8f).coerceAtMost(1f)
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
                        val ny = offset.y / size.height
                        when (experiment) {
                            LabExperimentId.HUMAN_HEART -> { heartBpm = if (heartBpm < 100f) 118f else 72f; SoundEffects.playHeartbeat() }
                            LabExperimentId.HUMAN_BRAIN -> { selectedBrainLobe = (selectedBrainLobe + 1) % 5; SoundEffects.playSpark() }
                            LabExperimentId.HUMAN_DIGESTIVE_SYSTEM -> { digestProgress = 0.04f; SoundEffects.playClick() }
                            LabExperimentId.HUMAN_SKELETON -> {
                                selectedBone = when { ny < 0.36f -> 0; ny < 0.50f -> 1; ny < 0.62f -> 2; else -> 3 }
                                SoundEffects.playClick()
                            }
                            LabExperimentId.PLANT_CELL, LabExperimentId.ANIMAL_CELL -> { selectedOrganelle = (selectedOrganelle + 1) % 5; SoundEffects.playClick() }
                            LabExperimentId.TRANSPIRATION -> { transpirationDrops = 0.10f; SoundEffects.playBubble() }
                            LabExperimentId.FLOWER_STRUCTURE -> { selectedFlowerPart = (selectedFlowerPart + 1) % 4; SoundEffects.playClick() }
                            LabExperimentId.SEED_GERMINATION -> { germStage = (germStage + 1) % 4; SoundEffects.playClick() }
                            LabExperimentId.DNA_STRUCTURE -> { dnaUnzip = if (dnaUnzip < 0.5f) 0.85f else 0.15f; SoundEffects.playClick() }
                            LabExperimentId.FOOD_CHAIN -> { foodLevel = (foodLevel + 1) % 4; SoundEffects.playClick() }
                            LabExperimentId.HUMAN_EYE -> { eyeMode = (eyeMode + 1) % 3; SoundEffects.playClick() }
                            LabExperimentId.OSMOSIS_IN_RAISINS -> { raisinHypertonic = !raisinHypertonic; SoundEffects.playBubble() }
                            LabExperimentId.ONION_PEEL_CELL -> { onionStained = !onionStained; SoundEffects.playClick() }
                            else -> Unit
                        }
                    }
                }
                .pointerInput(experiment) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val nx = change.position.x / size.width; val ny = change.position.y / size.height
                        when (experiment) {
                            LabExperimentId.HUMAN_LUNGS -> diaphragmPull = ((ny - 0.35f) / 0.42f).coerceIn(0.10f, 1.0f)
                            LabExperimentId.PHOTOSYNTHESIS -> sunDistanceNorm = (1f - nx).coerceIn(0.20f, 0.95f)
                            LabExperimentId.DNA_STRUCTURE -> dnaSpin += dragAmount.x * 0.015f
                            else -> Unit
                        }
                    }
                }
        ) {
            val w = size.width; val h = size.height; val tableY = h * 0.775f
            when (experiment) {
                LabExperimentId.HUMAN_HEART -> drawHeartScene(w, h, tableY, heartBmp, heartBpm, timeSec, textMeasurer)
                LabExperimentId.HUMAN_LUNGS -> drawLungsScene(w, h, tableY, lungsBmp, diaphragmPull, textMeasurer)
                LabExperimentId.HUMAN_BRAIN -> drawBrainScene(w, h, tableY, brainBmp, selectedBrainLobe, timeSec, textMeasurer)
                LabExperimentId.HUMAN_DIGESTIVE_SYSTEM -> drawDigestiveScene(w, h, tableY, digestBmp, digestProgress, textMeasurer)
                LabExperimentId.HUMAN_SKELETON -> drawSkeletonScene(w, h, tableY, skelBmp, selectedBone, textMeasurer)
                LabExperimentId.PLANT_CELL -> drawCellScene(w, h, tableY, plantCellBmp, true, selectedOrganelle, textMeasurer)
                LabExperimentId.ANIMAL_CELL -> drawCellScene(w, h, tableY, animalCellBmp, false, selectedOrganelle, textMeasurer)
                LabExperimentId.PHOTOSYNTHESIS -> drawPhotosynthesisScene(w, h, tableY, sunDistanceNorm, timeSec, textMeasurer)
                LabExperimentId.TRANSPIRATION -> drawTranspirationScene(w, h, tableY, transpirationDrops, textMeasurer)
                LabExperimentId.FLOWER_STRUCTURE -> drawFlowerScene(w, h, tableY, flowerBmp, selectedFlowerPart, textMeasurer)
                LabExperimentId.SEED_GERMINATION -> drawSeedGerminationScene(w, h, tableY, germStage, textMeasurer)
                LabExperimentId.DNA_STRUCTURE -> drawDnaScene(w, h, tableY, dnaBmp, dnaSpin, dnaUnzip, textMeasurer)
                LabExperimentId.FOOD_CHAIN -> drawFoodChainScene(w, h, tableY, foodLevel, textMeasurer)
                LabExperimentId.HUMAN_EYE -> drawHumanEyeScene(w, h, tableY, eyeBmp, eyeMode, textMeasurer)
                LabExperimentId.BLOOD_CIRCULATION -> drawBloodCirculationScene(w, h, tableY, timeSec, textMeasurer)
                LabExperimentId.OSMOSIS_IN_RAISINS -> drawOsmosisRaisinsScene(w, h, tableY, raisinHypertonic, raisinScale, textMeasurer)
                LabExperimentId.ONION_PEEL_CELL -> drawOnionPeelScene(w, h, tableY, onionStained, textMeasurer)
                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawHeartScene(w: Float, h: Float, tableY: Float, heartBmp: ImageBitmap, bpm: Float, timeSec: Float, tm: TextMeasurer) {
    val cx = w * 0.50f; val cy = tableY - h * 0.24f
    val beat = 1f + 0.07f * abs(sin(timeSec * (bpm / 60f) * PI.toFloat()))
    val sz = (h * 0.42f).coerceIn(220f, 360f)
    drawGlassTableShadow(cx, tableY + 2f, sz * 0.42f, 16f, 0.25f)
    scale(beat, beat, Offset(cx, cy)) {
        drawImage(heartBmp, dstOffset = IntOffset((cx - sz / 2f).roundToInt(), (cy - sz / 2f).roundToInt()), dstSize = IntSize(sz.roundToInt(), sz.roundToInt()))
    }
    drawText(tm, "Heart Rate: ${bpm.roundToInt()} BPM  •  Tap heart to toggle BPM", Offset(w * 0.34f, cy - sz * 0.56f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.5.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawLungsScene(w: Float, h: Float, tableY: Float, lungsBmp: ImageBitmap, pull: Float, tm: TextMeasurer) {
    val cx = w * 0.50f; val cy = tableY - h * 0.25f; val sz = (h * 0.42f).coerceIn(220f, 360f)
    val breath = 0.88f + pull * 0.22f
    drawGlassTableShadow(cx, tableY + 2f, sz * 0.45f, 16f, 0.24f)
    scale(breath, breath, Offset(cx, cy)) {
        drawImage(lungsBmp, dstOffset = IntOffset((cx - sz * 0.40f).roundToInt(), (cy - sz * 0.50f).roundToInt()), dstSize = IntSize((sz * 0.80f).roundToInt(), sz.roundToInt()))
    }
    val diapY = tableY - 18f + (pull - 0.5f) * 26f
    drawLine(Color(0xFF0EA5E9), Offset(cx - sz * 0.42f, tableY - 8f), Offset(cx, diapY), strokeWidth = 8f, cap = StrokeCap.Round)
    drawLine(Color(0xFF0EA5E9), Offset(cx, diapY), Offset(cx + sz * 0.42f, tableY - 8f), strokeWidth = 8f, cap = StrokeCap.Round)
    drawText(tm, "${if (pull > 0.55f) "Inhaling (Diaphragm Down)" else "Exhaling (Diaphragm Up)"}  •  Drag diaphragm up/down", Offset(w * 0.28f, cy - sz * 0.56f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawBrainScene(w: Float, h: Float, tableY: Float, brainBmp: ImageBitmap, selectedLobe: Int, timeSec: Float, tm: TextMeasurer) {
    val lobes = listOf("Frontal Lobe — Reasoning & Speech", "Parietal Lobe — Touch & Spatial", "Temporal Lobe — Hearing & Memory", "Occipital Lobe — Vision", "Cerebellum — Balance & Posture")
    val cx = w * 0.50f; val cy = tableY - h * 0.24f; val sz = (h * 0.40f).coerceIn(210f, 340f)
    drawGlassTableShadow(cx, tableY + 2f, sz * 0.46f, 16f, 0.24f)
    drawImage(brainBmp, dstOffset = IntOffset((cx - sz / 2f).roundToInt(), (cy - sz * 0.44f).roundToInt()), dstSize = IntSize(sz.roundToInt(), (sz * 0.88f).roundToInt()))
    val lobeSpots = listOf(Offset(-sz * 0.22f, -sz * 0.14f), Offset(sz * 0.08f, -sz * 0.22f), Offset(-sz * 0.04f, sz * 0.05f), Offset(sz * 0.28f, -sz * 0.04f), Offset(sz * 0.16f, sz * 0.20f))
    val spot = Offset(cx + lobeSpots[selectedLobe].x, cy + lobeSpots[selectedLobe].y)
    val pulseR = 16f + 6f * sin(timeSec * 5f)
    drawCircle(Color(0x660EA5E9), pulseR, spot)
    drawCircle(Color(0xFF0EA5E9), 8f, spot)
    drawText(tm, "${lobes[selectedLobe]}  •  Tap brain to switch lobe", Offset(w * 0.28f, cy - sz * 0.54f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawDigestiveScene(w: Float, h: Float, tableY: Float, digestBmp: ImageBitmap, progress: Float, tm: TextMeasurer) {
    val cx = w * 0.50f; val szH = (h * 0.48f).coerceIn(250f, 410f); val szW = szH * 0.52f; val topY = tableY - szH
    drawGlassTableShadow(cx, tableY + 2f, szW * 0.55f, 15f, 0.24f)
    drawImage(digestBmp, dstOffset = IntOffset((cx - szW / 2f).roundToInt(), topY.roundToInt()), dstSize = IntSize(szW.roundToInt(), szH.roundToInt()))
    val bolusY = topY + progress * szH * 0.86f
    val bolusX = cx + sin(progress * 10f) * 18f
    draw3DSphere(Offset(bolusX, bolusY), 11f, Color(0xFFFACC15), Color.White)
    drawText(tm, "Esophagus → Stomach → Intestine  •  Tap to restart bolus", Offset(w * 0.28f, topY - 32f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawSkeletonScene(w: Float, h: Float, tableY: Float, skelBmp: ImageBitmap, selectedBone: Int, tm: TextMeasurer) {
    val cx = w * 0.50f; val szH = (h * 0.50f).coerceIn(260f, 430f); val szW = szH * 0.48f; val top = tableY - szH
    val boneNames = listOf("Cranium (Skull) — Protects Brain", "Ribcage — Protects Heart & Lungs", "Vertebral Column — Central Support", "Femur — Longest & Strongest Bone")
    drawGlassTableShadow(cx, tableY + 2f, szW * 0.50f, 14f, 0.24f)
    drawImage(skelBmp, dstOffset = IntOffset((cx - szW / 2f).roundToInt(), top.roundToInt()), dstSize = IntSize(szW.roundToInt(), szH.roundToInt()))
    val spotY = top + szH * when (selectedBone) { 0 -> 0.10f; 1 -> 0.28f; 2 -> 0.40f; else -> 0.65f }
    drawCircle(Color(0x550EA5E9), 26f, Offset(cx, spotY))
    drawCircle(Color(0xFF0284C7), 26f, Offset(cx, spotY), style = Stroke(3f))
    drawText(tm, "${boneNames[selectedBone]}  •  Tap any bone", Offset(w * 0.30f, top - 32f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawCellScene(w: Float, h: Float, tableY: Float, cellBmp: ImageBitmap, isPlant: Boolean, selectedOrg: Int, tm: TextMeasurer) {
    val cx = w * 0.50f; val cy = tableY - h * 0.25f; val sz = (h * 0.44f).coerceIn(230f, 380f)
    val orgs = if (isPlant) listOf("Cell Wall (Cellulose)", "Large Central Vacuole", "Nucleus (DNA)", "Chloroplast", "Mitochondria (ATP)")
    else listOf("Plasma Membrane", "Nucleus (DNA)", "Mitochondria (ATP)", "Golgi Apparatus", "Lysosome")
    drawGlassTableShadow(cx, tableY + 2f, sz * 0.46f, 16f, 0.24f)
    drawImage(cellBmp, dstOffset = IntOffset((cx - sz / 2f).roundToInt(), (cy - sz / 2f).roundToInt()), dstSize = IntSize(sz.roundToInt(), sz.roundToInt()))
    val offsets = listOf(Offset(-sz * 0.26f, -sz * 0.12f), Offset(0f, 0f), Offset(sz * 0.16f, sz * 0.08f), Offset(-sz * 0.18f, sz * 0.18f), Offset(sz * 0.22f, -sz * 0.18f))
    val spot = Offset(cx + offsets[selectedOrg].x, cy + offsets[selectedOrg].y)
    drawCircle(Color(0x660EA5E9), 22f, spot)
    drawCircle(Color(0xFF0284C7), 22f, spot, style = Stroke(3f))
    drawText(tm, "${orgs[selectedOrg]}  •  Tap cell to inspect organelles", Offset(w * 0.30f, cy - sz * 0.56f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawPhotosynthesisScene(w: Float, h: Float, tableY: Float, sunNorm: Float, timeSec: Float, tm: TextMeasurer) {
    val sunX = w * (1f - sunNorm * 0.65f).coerceIn(0.18f, 0.80f); val sunY = h * 0.28f
    draw3DSphere(Offset(sunX, sunY), 46f, Color(0xFFFACC15), Color.White)
    val cx = w * 0.50f; val cy = tableY - h * 0.18f
    drawGlassTableShadow(cx, tableY + 2f, w * 0.18f, 15f, 0.24f)
    val leaf = Path().apply { moveTo(cx - 140f, cy + 40f); quadraticBezierTo(cx - 120f, cy - 110f, cx + 140f, cy - 85f); quadraticBezierTo(cx + 120f, cy + 70f, cx - 140f, cy + 40f); close() }
    drawPath(leaf, brush = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A))))
    val rate = (1.1f - sunNorm).coerceIn(0.15f, 1f)
    for (i in 0 until (rate * 6).roundToInt().coerceAtLeast(1)) {
        drawCircle(Color(0xFF38BDF8), 7f, Offset(cx - 40f + i * 22f, cy - ((timeSec * 60f * rate + i * 26f) % 120f)))
    }
    drawText(tm, "O₂ Production: ${(rate * 100).roundToInt()}%  •  Drag Sun horizontally", Offset(w * 0.30f, sunY + 62f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawTranspirationScene(w: Float, h: Float, tableY: Float, drops: Float, tm: TextMeasurer) {
    val cx = w * 0.50f
    drawGlassTableShadow(cx, tableY + 2f, 130f, 15f, 0.24f)
    // Pot on glass table
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFD97706), Color(0xFF92400E))), Offset(cx - 65f, tableY - 95f), Size(130f, 95f), CornerRadius(14f, 14f))
    // Plant stem & leaves
    drawLine(Color(0xFF16A34A), Offset(cx, tableY - 95f), Offset(cx, tableY - 240f), strokeWidth = 10f, cap = StrokeCap.Round)
    drawOval(Color(0xFF22C55E), Offset(cx - 85f, tableY - 220f), Size(85f, 44f))
    drawOval(Color(0xFF22C55E), Offset(cx, tableY - 240f), Size(85f, 44f))
    // Clear Bell Jar with water droplets
    drawRoundRect(Color(0x33BAE6FD), Offset(cx - 120f, tableY - 320f), Size(240f, 230f), CornerRadius(90f, 90f))
    drawRoundRect(Color.White, Offset(cx - 120f, tableY - 320f), Size(240f, 230f), CornerRadius(90f, 90f), style = Stroke(3f))
    for (i in 0 until (drops * 10).roundToInt().coerceAtLeast(1)) {
        drawCircle(Color(0xFF0EA5E9), 5.5f, Offset(cx - 90f + (i % 5) * 44f, tableY - 285f + (i / 5) * 46f))
    }
    drawText(tm, "Water Vapor Condenses Inside Bell Jar  •  Tap to reset droplets", Offset(w * 0.28f, tableY - 355f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawFlowerScene(w: Float, h: Float, tableY: Float, flowerBmp: ImageBitmap, partIdx: Int, tm: TextMeasurer) {
    val parts = listOf("Petals (Corolla) — Attract Pollinators", "Stamen (Anther + Filament) — Produces Pollen", "Pistil (Stigma + Ovary) — Produces Ovules", "Sepals (Calyx) — Protects Bud")
    val cx = w * 0.50f; val sz = (h * 0.45f).coerceIn(230f, 380f); val top = tableY - sz
    drawGlassTableShadow(cx, tableY + 2f, sz * 0.42f, 15f, 0.24f)
    drawImage(flowerBmp, dstOffset = IntOffset((cx - sz / 2f).roundToInt(), top.roundToInt()), dstSize = IntSize(sz.roundToInt(), sz.roundToInt()))
    val spotY = top + sz * when (partIdx) { 0 -> 0.42f; 1 -> 0.28f; 2 -> 0.72f; else -> 0.82f }
    drawCircle(Color(0x550EA5E9), 24f, Offset(cx, spotY))
    drawCircle(Color(0xFF0284C7), 24f, Offset(cx, spotY), style = Stroke(3f))
    drawText(tm, "${parts[partIdx]}  •  Tap flower to inspect parts", Offset(w * 0.28f, top - 32f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawSeedGerminationScene(w: Float, h: Float, tableY: Float, stage: Int, tm: TextMeasurer) {
    val labels = listOf("Stage 1: Dry Seed Absorbing Water", "Stage 2: Radicle (Root) Emerges", "Stage 3: Plumule (Shoot) Grows Up", "Stage 4: True Leaves Photosynthesis")
    val cx = w * 0.50f
    draw3DGlassBeaker(cx, tableY, w * 0.22f, h * 0.34f, 0.30f, Color(0xFF92400E))
    val sy = tableY - h * 0.11f
    if (stage >= 1) drawLine(Color(0xFFFEF3C7), Offset(cx, sy), Offset(cx, sy + 52f), strokeWidth = 7f, cap = StrokeCap.Round)
    if (stage >= 2) drawLine(Color(0xFF16A34A), Offset(cx, sy), Offset(cx, sy - 110f), strokeWidth = 8f, cap = StrokeCap.Round)
    if (stage >= 3) {
        drawOval(Color(0xFF22C55E), Offset(cx - 56f, sy - 125f), Size(54f, 30f))
        drawOval(Color(0xFF22C55E), Offset(cx + 2f, sy - 135f), Size(54f, 30f))
    }
    drawOval(Brush.radialGradient(listOf(Color(0xFFFDE68A), Color(0xFFD97706))), Offset(cx - 24f, sy - 16f), Size(48f, 32f))
    drawText(tm, "${labels[stage]}  •  Tap to advance stage", Offset(w * 0.30f, tableY - h * 0.42f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawDnaScene(w: Float, h: Float, tableY: Float, dnaBmp: ImageBitmap, spin: Float, unzip: Float, tm: TextMeasurer) {
    val cx = w * 0.50f; val szH = (h * 0.48f).coerceIn(240f, 400f); val szW = szH * 0.42f; val top = tableY - szH
    drawGlassTableShadow(cx, tableY + 2f, szW * 0.55f, 14f, 0.24f)
    val twist = 0.85f + 0.15f * cos(spin)
    scale(twist, 1f, Offset(cx, top + szH / 2f)) {
        drawImage(dnaBmp, dstOffset = IntOffset((cx - szW / 2f).roundToInt(), top.roundToInt()), dstSize = IntSize(szW.roundToInt(), szH.roundToInt()))
    }
    if (unzip > 0.4f) {
        drawText(tm, "Hydrogen Bonds Unzipping (A=T, G≡C)", Offset(w * 0.34f, top + szH * 0.50f), TextStyle(color = Color(0xFF0284C7), fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
    }
    drawText(tm, "A = T  •  G ≡ C   (Drag to spin, Tap to unzip)", Offset(w * 0.32f, top - 32f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawFoodChainScene(w: Float, h: Float, tableY: Float, level: Int, tm: TextMeasurer) {
    val levels = listOf(
        Triple(0.20f, "1. Grass (Producer)", Color(0xFF22C55E)),
        Triple(0.40f, "2. Grasshopper (1°)", Color(0xFF84CC16)),
        Triple(0.60f, "3. Frog (2°)", Color(0xFFF59E0B)),
        Triple(0.80f, "4. Eagle (3°)", Color(0xFFEF4444))
    )
    val cy = tableY - h * 0.22f
    for (i in 0..2) drawLine(Color(0xFF0EA5E9), Offset(w * levels[i].first + 45f, cy), Offset(w * levels[i + 1].first - 45f, cy), strokeWidth = 6f, cap = StrokeCap.Round)
    levels.forEachIndexed { idx, (xNorm, label, col) ->
        val x = w * xNorm; val r = if (idx == level) 56f else 42f
        drawGlassTableShadow(x, tableY + 2f, r, 12f, 0.22f)
        draw3DSphere(Offset(x, cy), r, col, Color.White)
        drawText(tm, label, Offset(x - 55f, cy + 68f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.sp, fontWeight = FontWeight.Bold))
    }
    drawText(tm, "10% Energy Transfers at Each Trophic Level  •  Tap to highlight", Offset(w * 0.28f, cy - 110f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawHumanEyeScene(w: Float, h: Float, tableY: Float, eyeBmp: ImageBitmap, eyeMode: Int, tm: TextMeasurer) {
    val labels = listOf("Normal Vision — Focuses on Retina", "Myopia (Nearsighted) — Focuses in Front of Retina", "Hypermetropia (Farsighted) — Focuses Behind Retina")
    val cx = w * 0.55f; val cy = tableY - h * 0.24f; val sz = (h * 0.38f).coerceIn(200f, 330f)
    drawGlassTableShadow(cx, tableY + 2f, sz * 0.45f, 14f, 0.24f)
    drawImage(eyeBmp, dstOffset = IntOffset((cx - sz / 2f).roundToInt(), (cy - sz * 0.44f).roundToInt()), dstSize = IntSize(sz.roundToInt(), (sz * 0.88f).roundToInt()))
    val lensX = cx - sz * 0.20f
    val focusX = when (eyeMode) { 0 -> cx + sz * 0.36f; 1 -> cx + sz * 0.14f; else -> cx + sz * 0.52f }
    drawLine(Color(0xFFF59E0B), Offset(w * 0.14f, cy - 42f), Offset(lensX, cy - 42f), strokeWidth = 4f)
    drawLine(Color(0xFFF59E0B), Offset(lensX, cy - 42f), Offset(focusX, cy), strokeWidth = 4f)
    drawLine(Color(0xFFF59E0B), Offset(w * 0.14f, cy + 42f), Offset(lensX, cy + 42f), strokeWidth = 4f)
    drawLine(Color(0xFFF59E0B), Offset(lensX, cy + 42f), Offset(focusX, cy), strokeWidth = 4f)
    drawCircle(Color(0xFFEF4444), 9f, Offset(focusX, cy))
    drawText(tm, "${labels[eyeMode]}  •  Tap to switch condition", Offset(w * 0.26f, cy - sz * 0.56f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawBloodCirculationScene(w: Float, h: Float, tableY: Float, timeSec: Float, tm: TextMeasurer) {
    val cx = w * 0.50f; val cy = tableY - h * 0.24f
    val rx = w * 0.24f; val ry = h * 0.18f
    drawOval(Color(0xFFEF4444), Offset(cx - rx, cy - ry), Size(rx, ry * 2f), style = Stroke(8f))
    drawOval(Color(0xFF0284C7), Offset(cx, cy - ry), Size(rx, ry * 2f), style = Stroke(8f))
    draw3DSphere(Offset(cx, cy), 38f, Color(0xFFF43F5E), Color.White)
    draw3DSphere(Offset(cx - rx, cy), 28f, Color(0xFF7DD3FC), Color.White)
    draw3DSphere(Offset(cx + rx, cy), 28f, Color(0xFFF59E0B), Color.White)
    val a = timeSec * 2.2f
    drawCircle(Color.White, 8f, Offset(cx - rx / 2f + cos(a) * rx / 2f, cy + sin(a) * ry))
    drawCircle(Color.White, 8f, Offset(cx + rx / 2f + cos(-a) * rx / 2f, cy + sin(-a) * ry))
    drawText(tm, "Lungs (O₂) ↔ Heart ↔ Body Cells (CO₂)", Offset(w * 0.34f, cy - ry - 44f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawOsmosisRaisinsScene(w: Float, h: Float, tableY: Float, hypertonic: Boolean, rScale: Float, tm: TextMeasurer) {
    val cx = w * 0.50f
    draw3DGlassBeaker(cx, tableY, w * 0.22f, h * 0.34f, 0.72f, if (hypertonic) Color(0xFFF59E0B) else Color(0xFF38BDF8))
    val ry = tableY - h * 0.14f
    scale(rScale, rScale, Offset(cx, ry)) {
        drawOval(Brush.radialGradient(listOf(Color(0xFF92400E), Color(0xFF451A03))), Offset(cx - 32f, ry - 22f), Size(64f, 44f))
    }
    drawText(tm, "${if (hypertonic) "Hypertonic Sugar Solution (Raisin Shrinks)" else "Hypotonic Pure Water (Raisin Swells)"}  •  Tap to switch", Offset(w * 0.22f, tableY - h * 0.42f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawOnionPeelScene(w: Float, h: Float, tableY: Float, stained: Boolean, tm: TextMeasurer) {
    val cx = w * 0.50f; val cy = tableY - h * 0.26f; val r = h * 0.22f
    drawGlassTableShadow(cx, tableY + 2f, r, 14f, 0.24f)
    drawCircle(if (stained) Color(0xFFFDE68A) else Color(0xFFF8FAFC), r, Offset(cx, cy))
    drawCircle(Color(0xFF334155), r, Offset(cx, cy), style = Stroke(8f))
    val wallCol = if (stained) Color(0xFF92400E) else Color(0xFF94A3B8)
    for (row in -1..1) for (col in -1..1) {
        val x = cx + col * 64f - 28f; val y = cy + row * 40f - 16f
        drawRoundRect(wallCol, Offset(x, y), Size(58f, 34f), CornerRadius(6f, 6f), style = Stroke(2.5f))
        drawCircle(if (stained) Color(0xFF78350F) else Color(0xFFCBD5E1), 6f, Offset(x + 28f, y + 17f))
    }
    drawText(tm, "Onion Epidermal Cells (${if (stained) "Iodine Stained" else "Unstained"})  •  Tap to toggle stain", Offset(w * 0.26f, cy - r - 38f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}
