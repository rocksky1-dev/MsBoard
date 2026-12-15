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
import androidx.compose.ui.graphics.PathEffect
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
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun PhysicsLabStage(experiment: LabExperimentId, resetTrigger: Int) {
    val textMeasurer = rememberTextMeasurer()
    val drumBmp = ImageBitmap.imageResource(R.drawable.lab_3d_drum)
    val stickBmp = ImageBitmap.imageResource(R.drawable.lab_3d_stick)
    val candleBmp = ImageBitmap.imageResource(R.drawable.lab_3d_candle)
    val magnetBmp = ImageBitmap.imageResource(R.drawable.lab_3d_magnet)
    val prismBmp = ImageBitmap.imageResource(R.drawable.lab_3d_prism)

    var timeSec by remember { mutableFloatStateOf(0f) }

    // 1. Sound Waves & Drum
    var drumSquash by remember { mutableFloatStateOf(0f) }
    var stickSwing by remember { mutableFloatStateOf(0f) }
    var stickPull by remember { mutableFloatStateOf(0f) }
    var draggingStick by remember { mutableStateOf(false) }
    var stickStrikeStrength by remember { mutableFloatStateOf(0f) }
    var candle1Lit by remember { mutableStateOf(true) }
    var candle2Lit by remember { mutableStateOf(true) }
    var candle1Tilt by remember { mutableFloatStateOf(0f) }
    var candle2Tilt by remember { mutableFloatStateOf(0f) }
    var candle1Energy by remember { mutableFloatStateOf(0f) }
    var candle2Energy by remember { mutableFloatStateOf(0f) }
    var candle1XNorm by remember { mutableFloatStateOf(0.13f) }
    var candle2XNorm by remember { mutableFloatStateOf(0.26f) }
    var draggingCandle by remember { mutableIntStateOf(-1) }
    val wavePulses = remember { mutableStateListOf<LabSoundWavePulse>() }

    // 2. Magnetism
    var magnetPos by remember { mutableStateOf(Offset(0.36f, 0.64f)) }
    var compassPos by remember { mutableStateOf(Offset(0.68f, 0.66f)) }
    var dragMagItem by remember { mutableIntStateOf(0) }

    // 3. Newton's Cradle
    var cradleAngle by remember { mutableFloatStateOf(0.58f) }
    var cradleVel by remember { mutableFloatStateOf(0f) }
    var cradleDragging by remember { mutableStateOf(false) }
    var prevCradleSign by remember { mutableIntStateOf(1) }

    // 4. Simple Pendulum
    var pendAngle by remember { mutableFloatStateOf(0.48f) }
    var pendVel by remember { mutableFloatStateOf(0f) }
    var pendLengthIdx by remember { mutableIntStateOf(1) }
    var pendDragging by remember { mutableStateOf(false) }

    // 5. Light Dispersion
    var prismAngleDeg by remember { mutableFloatStateOf(12f) }

    // 6 & 7. Lenses
    var lensObjXNorm by remember { mutableFloatStateOf(0.22f) }

    // 8 & 9. Reflection & Refraction
    var incidentAngleDeg by remember { mutableFloatStateOf(38f) }

    // 10. Periscope
    var periscopeWave by remember { mutableFloatStateOf(0f) }

    // 11. Inclined Plane
    var rampAngleDeg by remember { mutableFloatStateOf(26f) }
    var ballS by remember { mutableFloatStateOf(0.06f) }
    var ballV by remember { mutableFloatStateOf(0f) }

    // 12. Lever
    var leverLeftPos by remember { mutableFloatStateOf(0.32f) }
    var leverRightPos by remember { mutableFloatStateOf(0.26f) }
    var leverLeftMass by remember { mutableFloatStateOf(2f) }
    var leverRightMass by remember { mutableFloatStateOf(3f) }
    var dragLeverSide by remember { mutableIntStateOf(0) }

    // 13. Density
    val densityBlocks = remember {
        mutableStateListOf(
            LabDensityBlock(0, "Wood", 0.60f, Color(0xFFD97706), Color(0xFFFDE68A), 0.16f, 0.72f),
            LabDensityBlock(1, "Ice", 0.92f, Color(0xFF7DD3FC), Color(0xFFFFFFFF), 0.27f, 0.72f),
            LabDensityBlock(2, "Iron", 7.87f, Color(0xFF64748B), Color(0xFFE2E8F0), 0.74f, 0.72f),
            LabDensityBlock(3, "Gold", 19.3f, Color(0xFFF59E0B), Color(0xFFFEF08A), 0.85f, 0.72f)
        )
    }
    var dragBlockIdx by remember { mutableIntStateOf(-1) }

    // 14. Electric Circuit
    var circuitClosed by remember { mutableStateOf(true) }
    var circuitVoltage by remember { mutableFloatStateOf(9f) }

    // 15. Solar System
    var solarPaused by remember { mutableStateOf(false) }
    var solarTime by remember { mutableFloatStateOf(0f) }

    // 46. Motion & Distance-Time Graph (Class 9)
    var motionMode by remember { mutableIntStateOf(0) } // 0=Uniform, 1=Rest, 2=Accelerated
    var motionT by remember { mutableFloatStateOf(0f) }

    // 47. Newton's Laws of Motion (Class 9)
    var newtonLawIdx by remember { mutableIntStateOf(0) } // 0=1st, 1=2nd, 2=3rd
    var newtonPush by remember { mutableFloatStateOf(0.15f) }

    // Reset all experiment states when Reset button or experiment changes
    LaunchedEffect(experiment, resetTrigger) {
        candle1Lit = true; candle2Lit = true; candle1Energy = 0f; candle2Energy = 0f
        candle1XNorm = 0.13f; candle2XNorm = 0.26f; wavePulses.clear()
        magnetPos = Offset(0.36f, 0.64f); compassPos = Offset(0.68f, 0.66f)
        cradleAngle = 0.58f; cradleVel = 0f
        pendAngle = 0.48f; pendVel = 0f; pendLengthIdx = 1
        prismAngleDeg = 12f; lensObjXNorm = 0.22f; incidentAngleDeg = 38f
        rampAngleDeg = 26f; ballS = 0.06f; ballV = 0f
        leverLeftPos = 0.32f; leverRightPos = 0.26f; leverLeftMass = 2f; leverRightMass = 3f
        densityBlocks.clear()
        densityBlocks.addAll(
            listOf(
                LabDensityBlock(0, "Wood", 0.60f, Color(0xFFD97706), Color(0xFFFDE68A), 0.16f, 0.72f),
                LabDensityBlock(1, "Ice", 0.92f, Color(0xFF7DD3FC), Color(0xFFFFFFFF), 0.27f, 0.72f),
                LabDensityBlock(2, "Iron", 7.87f, Color(0xFF64748B), Color(0xFFE2E8F0), 0.74f, 0.72f),
                LabDensityBlock(3, "Gold", 19.3f, Color(0xFFF59E0B), Color(0xFFFEF08A), 0.85f, 0.72f)
            )
        )
        circuitClosed = true; circuitVoltage = 9f
        solarPaused = false; motionMode = 0; motionT = 0f
        newtonLawIdx = 0; newtonPush = 0.15f
    }

    fun hitDrum(strength: Float) {
        SoundEffects.playDrumBeat(strength)
        drumSquash = 1f
        stickSwing = 1f
        wavePulses.add(LabSoundWavePulse(System.nanoTime(), 0.57f, 0.57f, 0f, strength))
    }

    LaunchedEffect(experiment) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNs = ns
                timeSec += dt

                when (experiment) {
                    LabExperimentId.SOUND_WAVES_DRUM -> {
                        drumSquash = (drumSquash - dt * 4.5f).coerceAtLeast(0f)
                        if (!draggingStick && stickStrikeStrength > 0f) {
                            stickPull = (stickPull - dt * 7.5f).coerceAtLeast(0f)
                            if (stickPull <= 0.02f) {
                                val s = stickStrikeStrength
                                stickStrikeStrength = 0f
                                hitDrum(s)
                            }
                        }
                        stickSwing = (stickSwing - dt * 4.2f).coerceAtLeast(0f)
                        candle1Tilt *= (1f - min(0.9f, dt * 4.2f))
                        candle2Tilt *= (1f - min(0.9f, dt * 4.2f))
                        candle1Energy = (candle1Energy - dt * 0.35f).coerceAtLeast(0f)
                        candle2Energy = (candle2Energy - dt * 0.35f).coerceAtLeast(0f)
                        val it = wavePulses.listIterator()
                        while (it.hasNext()) {
                            val p = it.next()
                            val nextAge = p.age + dt
                            val waveX = p.originX - nextAge * 0.52f
                            if (candle2Lit && abs(waveX - candle2XNorm) < 0.032f) {
                                val closeFactor = if (candle2XNorm >= 0.34f) 1.35f else 0.35f
                                candle2Tilt = -32f * p.strength * closeFactor
                                if (candle2XNorm >= 0.34f && p.strength >= 0.45f) {
                                    candle2Energy += p.strength * 1.25f
                                    if (candle2Energy >= 1.0f) candle2Lit = false
                                }
                            }
                            if (candle1Lit && abs(waveX - candle1XNorm) < 0.032f) {
                                val closeFactor = if (candle1XNorm >= 0.34f) 1.35f else 0.35f
                                candle1Tilt = -28f * p.strength * closeFactor
                                if (candle1XNorm >= 0.34f && p.strength >= 0.45f) {
                                    candle1Energy += p.strength * 1.25f
                                    if (candle1Energy >= 1.0f) candle1Lit = false
                                }
                            }
                            if (nextAge > 1.85f) it.remove() else it.set(p.copy(age = nextAge))
                        }
                    }
                    LabExperimentId.NEWTONS_CRADLE -> if (!cradleDragging) {
                        val acc = -(9.8f / 0.9f) * sin(cradleAngle)
                        cradleVel += acc * dt; cradleVel *= (1f - dt * 0.08f); cradleAngle += cradleVel * dt
                        val curSign = if (cradleAngle >= 0f) 1 else -1
                        if (curSign != prevCradleSign && abs(cradleVel) > 0.28f) {
                            SoundEffects.playClack((abs(cradleVel) / 2.5f).coerceIn(0.35f, 1.1f))
                        }
                        prevCradleSign = curSign
                    }
                    LabExperimentId.SIMPLE_PENDULUM -> if (!pendDragging) {
                        val len = when (pendLengthIdx) { 0 -> 0.8f; 1 -> 1.2f; else -> 1.8f }
                        val acc = -(9.8f / len) * sin(pendAngle)
                        pendVel += acc * dt; pendVel *= (1f - dt * 0.06f); pendAngle += pendVel * dt
                    }
                    LabExperimentId.PERISCOPE -> periscopeWave = (periscopeWave + dt * 0.65f) % 1f
                    LabExperimentId.INCLINED_PLANE -> {
                        val rad = rampAngleDeg * (PI / 180.0).toFloat()
                        ballV += 0.42f * sin(rad) * dt; ballS += ballV * dt
                        if (ballS >= 0.94f) { ballS = 0.06f; ballV = 0f }
                    }
                    LabExperimentId.DENSITY_EXPERIMENT -> {
                        for (i in densityBlocks.indices) {
                            if (i == dragBlockIdx) continue
                            val b = densityBlocks[i]
                            val targetY = if (b.xNorm in 0.41f..0.59f) {
                                if (b.density < 1.0f) 0.49f + b.density * 0.055f else 0.735f
                            } else 0.72f
                            b.yNorm += (targetY - b.yNorm) * min(1f, dt * 5.2f)
                        }
                    }
                    LabExperimentId.SOLAR_SYSTEM -> if (!solarPaused) solarTime += dt
                    LabExperimentId.MOTION_DISTANCE_TIME -> {
                        motionT = (motionT + dt * 0.24f) % 1f
                    }
                    LabExperimentId.NEWTONS_LAWS_OF_MOTION -> {
                        newtonPush = (newtonPush + dt * 0.35f) % 1f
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
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()
                        val nx = offset.x / w
                        val ny = offset.y / h
                        when (experiment) {
                            LabExperimentId.SOUND_WAVES_DRUM -> {
                                if (abs(nx - candle1XNorm) < 0.07f && ny in 0.36f..0.80f) {
                                    candle1Lit = !candle1Lit; candle1Energy = 0f; SoundEffects.playClick()
                                } else if (abs(nx - candle2XNorm) < 0.07f && ny in 0.36f..0.80f) {
                                    candle2Lit = !candle2Lit; candle2Energy = 0f; SoundEffects.playClick()
                                }
                            }
                            LabExperimentId.SIMPLE_PENDULUM -> if (nx in 0.30f..0.70f && ny in 0.16f..0.34f) {
                                pendLengthIdx = (pendLengthIdx + 1) % 3; SoundEffects.playClick()
                            }
                            LabExperimentId.INCLINED_PLANE -> { ballS = 0.06f; ballV = 0f; SoundEffects.playBounce() }
                            LabExperimentId.LEVER -> {
                                if (nx < 0.48f) leverLeftMass = (leverLeftMass % 4f) + 1f
                                else leverRightMass = (leverRightMass % 4f) + 1f
                                SoundEffects.playClick()
                            }
                            LabExperimentId.ELECTRIC_CIRCUIT -> {
                                if (nx > 0.54f) circuitClosed = !circuitClosed
                                else circuitVoltage = when (circuitVoltage) { 3f -> 6f; 6f -> 9f; 9f -> 12f; else -> 3f }
                                SoundEffects.playSpark()
                            }
                            LabExperimentId.SOLAR_SYSTEM -> { solarPaused = !solarPaused; SoundEffects.playClick() }
                            LabExperimentId.MOTION_DISTANCE_TIME -> { motionMode = (motionMode + 1) % 3; motionT = 0f; SoundEffects.playClick() }
                            LabExperimentId.NEWTONS_LAWS_OF_MOTION -> { newtonLawIdx = (newtonLawIdx + 1) % 3; newtonPush = 0f; SoundEffects.playClick() }
                            else -> Unit
                        }
                    }
                }
                .pointerInput(experiment) {
                    detectDragGestures(
                        onDragStart = { start ->
                            val w = size.width.toFloat(); val h = size.height.toFloat()
                            val nx = start.x / w; val ny = start.y / h
                            when (experiment) {
                                LabExperimentId.SOUND_WAVES_DRUM -> {
                                    if (nx in 0.44f..0.68f && ny in 0.32f..0.84f) {
                                        draggingStick = true
                                        stickPull = 0.2f
                                        draggingCandle = -1
                                    } else {
                                        draggingStick = false
                                        draggingCandle = when {
                                            abs(nx - candle1XNorm) < 0.075f -> 0
                                            abs(nx - candle2XNorm) < 0.075f -> 1
                                            else -> -1
                                        }
                                    }
                                }
                                LabExperimentId.MAGNETISM -> {
                                    dragMagItem = if (hypot(nx - magnetPos.x, ny - magnetPos.y) < hypot(nx - compassPos.x, ny - compassPos.y)) 1 else 2
                                }
                                LabExperimentId.NEWTONS_CRADLE -> cradleDragging = true
                                LabExperimentId.SIMPLE_PENDULUM -> pendDragging = true
                                LabExperimentId.DENSITY_EXPERIMENT -> {
                                    dragBlockIdx = densityBlocks.indexOfFirst { hypot(nx - it.xNorm, ny - it.yNorm) < 0.08f }
                                }
                                LabExperimentId.LEVER -> dragLeverSide = if (nx < 0.5f) 1 else 2
                                else -> Unit
                            }
                        },
                        onDragEnd = { if (draggingStick && stickPull > 0.18f) { stickStrikeStrength = stickPull.coerceIn(0.45f, 1.25f) } else { stickPull = 0f }; draggingStick = false; draggingCandle = -1; dragMagItem = 0; cradleDragging = false; pendDragging = false; dragBlockIdx = -1; dragLeverSide = 0 },
                        onDragCancel = { draggingCandle = -1; dragMagItem = 0; cradleDragging = false; pendDragging = false; dragBlockIdx = -1; dragLeverSide = 0 },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val w = size.width.toFloat(); val h = size.height.toFloat()
                            val nx = change.position.x / w; val ny = change.position.y / h
                            when (experiment) {
                                LabExperimentId.SOUND_WAVES_DRUM -> {
                                    if (draggingStick) {
                                        stickPull = ((ny - 0.45f) * 2.5f + (0.55f - nx) * 1.6f).coerceIn(0.15f, 1.15f)
                                    } else if (draggingCandle == 0) candle1XNorm = nx.coerceIn(0.08f, 0.46f)
                                    else if (draggingCandle == 1) candle2XNorm = nx.coerceIn(0.12f, 0.48f)
                                }
                                LabExperimentId.MAGNETISM -> {
                                    if (dragMagItem == 1) magnetPos = Offset(nx.coerceIn(0.14f, 0.86f), ny.coerceIn(0.32f, 0.76f))
                                    else if (dragMagItem == 2) compassPos = Offset(nx.coerceIn(0.14f, 0.86f), ny.coerceIn(0.32f, 0.76f))
                                }
                                LabExperimentId.NEWTONS_CRADLE -> { cradleAngle = ((nx - 0.5f) * 2.2f).coerceIn(-0.95f, 0.95f); cradleVel = 0f }
                                LabExperimentId.SIMPLE_PENDULUM -> { pendAngle = atan2(change.position.x - w * 0.5f, maxOf(30f, change.position.y - h * 0.19f)).coerceIn(-1.15f, 1.15f); pendVel = 0f }
                                LabExperimentId.LIGHT_DISPERSION -> prismAngleDeg = (prismAngleDeg + dragAmount.x * 0.25f).coerceIn(-25f, 45f)
                                LabExperimentId.CONVEX_LENS, LabExperimentId.CONCAVE_LENS -> lensObjXNorm = nx.coerceIn(0.12f, 0.45f)
                                LabExperimentId.REFLECTION_OF_LIGHT, LabExperimentId.REFRACTION_OF_LIGHT -> incidentAngleDeg = (incidentAngleDeg + dragAmount.x * 0.25f).coerceIn(10f, 70f)
                                LabExperimentId.INCLINED_PLANE -> rampAngleDeg = (rampAngleDeg - dragAmount.y * 0.14f).coerceIn(10f, 46f)
                                LabExperimentId.DENSITY_EXPERIMENT -> if (dragBlockIdx in densityBlocks.indices) {
                                    densityBlocks[dragBlockIdx].xNorm = nx.coerceIn(0.10f, 0.90f)
                                    densityBlocks[dragBlockIdx].yNorm = ny.coerceIn(0.24f, 0.74f)
                                }
                                LabExperimentId.LEVER -> {
                                    if (dragLeverSide == 1) leverLeftPos = (0.50f - nx).coerceIn(0.08f, 0.34f)
                                    else if (dragLeverSide == 2) leverRightPos = (nx - 0.50f).coerceIn(0.08f, 0.34f)
                                }
                                else -> Unit
                            }
                        }
                    )
                }
        ) {
            val w = size.width; val h = size.height; val tableY = h * 0.775f
            when (experiment) {
                LabExperimentId.SOUND_WAVES_DRUM -> drawSoundWavesDrumScene(w, h, tableY, drumBmp, stickBmp, candleBmp, candle1XNorm, candle2XNorm, candle1Lit, candle2Lit, candle1Tilt, candle2Tilt, drumSquash, stickSwing, stickPull, wavePulses, timeSec, textMeasurer)
                LabExperimentId.MAGNETISM -> drawMagnetismScene(w, h, tableY, magnetBmp, magnetPos, compassPos)
                LabExperimentId.NEWTONS_CRADLE -> drawNewtonsCradleScene(w, h, tableY, cradleAngle, textMeasurer)
                LabExperimentId.SIMPLE_PENDULUM -> drawSimplePendulumScene(w, h, tableY, pendAngle, pendLengthIdx, textMeasurer)
                LabExperimentId.LIGHT_DISPERSION -> drawPrismScene(w, h, tableY, prismBmp, prismAngleDeg)
                LabExperimentId.CONVEX_LENS -> drawLensScene(w, h, tableY, lensObjXNorm, true, timeSec, textMeasurer)
                LabExperimentId.CONCAVE_LENS -> drawLensScene(w, h, tableY, lensObjXNorm, false, timeSec, textMeasurer)
                LabExperimentId.REFLECTION_OF_LIGHT -> drawReflectionScene(w, h, tableY, incidentAngleDeg, textMeasurer)
                LabExperimentId.REFRACTION_OF_LIGHT -> drawRefractionScene(w, h, tableY, incidentAngleDeg, textMeasurer)
                LabExperimentId.PERISCOPE -> drawPeriscopeScene(w, h, tableY, periscopeWave, textMeasurer)
                LabExperimentId.INCLINED_PLANE -> drawInclinedPlaneScene(w, h, tableY, rampAngleDeg, ballS, textMeasurer)
                LabExperimentId.LEVER -> drawLeverScene(w, h, tableY, leverLeftPos, leverRightPos, leverLeftMass, leverRightMass, textMeasurer)
                LabExperimentId.DENSITY_EXPERIMENT -> drawDensityScene(w, h, tableY, densityBlocks, textMeasurer)
                LabExperimentId.ELECTRIC_CIRCUIT -> drawElectricCircuitScene(w, h, tableY, circuitClosed, circuitVoltage, timeSec, textMeasurer)
                LabExperimentId.SOLAR_SYSTEM -> drawSolarSystemScene(w, h, tableY, solarTime, solarPaused, textMeasurer)
                LabExperimentId.MOTION_DISTANCE_TIME -> drawMotionGraphScene(w, h, tableY, motionMode, motionT, textMeasurer)
                LabExperimentId.NEWTONS_LAWS_OF_MOTION -> drawNewtonsLawsScene(w, h, tableY, newtonLawIdx, newtonPush, textMeasurer)
                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawSoundWavesDrumScene(
    w: Float, h: Float, tableY: Float,
    drumBmp: ImageBitmap, stickBmp: ImageBitmap, candleBmp: ImageBitmap,
    c1X: Float, c2X: Float, c1Lit: Boolean, c2Lit: Boolean, c1Tilt: Float, c2Tilt: Float,
    drumSquash: Float, stickSwing: Float, stickPull: Float,
    pulses: List<LabSoundWavePulse>, timeSec: Float, tm: TextMeasurer
) {
    val candleW = (w * 0.072f).coerceIn(62f, 105f)
    val candleH = (h * 0.21f).coerceIn(135f, 220f)

    fun draw3DSpriteCandle(cx: Float, lit: Boolean, tilt: Float, phase: Float) {
        drawGlassTableShadow(cx, tableY + 2f, candleW * 0.45f, 12f, 0.28f)
        drawGlassTableReflection(cx, tableY, candleW * 0.55f, candleH * 0.28f, Color(0xFFEF4444), 0.16f)
        drawImage(
            candleBmp,
            dstOffset = IntOffset((cx - candleW / 2f).roundToInt(), (tableY - candleH).roundToInt()),
            dstSize = IntSize(candleW.roundToInt(), candleH.roundToInt())
        )
        val wickTop = Offset(cx, tableY - candleH + 8f)
        if (lit) {
            draw3DCandleFlame(wickTop, candleH * 0.28f, tilt, timeSec + phase, 0.85f, true)
        } else {
            // Rising smoke wisps when blown out
            for (k in 0..3) {
                val sy = wickTop.y - 12f - ((timeSec * 36f + k * 16f) % 58f)
                val sx = wickTop.x + sin(timeSec * 3f + k * 1.4f) * 8f
                drawCircle(Color(0x99E2E8F0), 5f + k * 1.5f, Offset(sx, sy))
            }
        }
    }

    draw3DSpriteCandle(w * c1X, c1Lit, c1Tilt, 0.2f)
    draw3DSpriteCandle(w * c2X, c2Lit, c2Tilt, 1.9f)

    // Glowing longitudinal sound waves traveling left from drumhead skin
    for (p in pulses) {
        val r = p.age * w * 0.56f
        val alpha = (1f - p.age / 1.85f).coerceIn(0f, 1f) * 0.90f
        val cx = w * p.originX; val cy = h * p.originY
        for (k in 0..2) {
            val rk = (r - k * 28f).coerceAtLeast(18f)
            drawArc(
                Color(0xFF00F0FF).copy(alpha = alpha * (1f - k * 0.25f)),
                148f, 64f, false,
                Offset(cx - rk, cy - rk * 0.85f),
                Size(rk * 2f, rk * 1.70f),
                style = Stroke((7.0f - k * 1.6f).coerceAtLeast(2f), cap = StrokeCap.Round)
            )
        }
    }

    // 3D Red Drum (skin facing LEFT toward candles)
    val drumSize = (h * 0.40f).coerceIn(220f, 385f)
    val drumCX = w * 0.72f; val drumBottom = tableY + 4f
    val squashX = 1f - drumSquash * 0.06f * sin(timeSec * 45f)
    val squashY = 1f + drumSquash * 0.04f * sin(timeSec * 45f)
    drawGlassTableShadow(drumCX, tableY + 2f, drumSize * 0.42f, drumSize * 0.09f, 0.30f)
    drawGlassTableReflection(drumCX, tableY, drumSize * 0.68f, drumSize * 0.38f, Color(0xFFDC2626), 0.16f)
    scale(squashX, squashY, Offset(drumCX, drumBottom)) {
        drawImage(
            drumBmp,
            dstOffset = IntOffset((drumCX - drumSize / 2f).roundToInt(), (drumBottom - drumSize).roundToInt()),
            dstSize = IntSize(drumSize.roundToInt(), drumSize.roundToInt())
        )
    }

    // 3D Drumstick positioned by the LEFT drumhead skin — pull down/back and release to strike!
    val stickH = (h * 0.30f).coerceIn(170f, 285f)
    val stickW = stickH * 0.24f
    val pivotX = w * 0.54f
    val pivotY = tableY - 4f
    val angleDeg = 22f - stickPull * 54f + stickSwing * 16f
    drawGlassTableShadow(pivotX, tableY + 2f, stickW * 0.9f, 10f, 0.24f)
    rotate(angleDeg, Offset(pivotX, pivotY)) {
        drawImage(
            stickBmp,
            dstOffset = IntOffset((pivotX - stickW / 2f).roundToInt(), (pivotY - stickH).roundToInt()),
            dstSize = IntSize(stickW.roundToInt(), stickH.roundToInt())
        )
    }

    drawText(
        tm,
        "Pull & release drumstick to hit skin • Drag candles closer to blow out flame",
        Offset(w * 0.18f, h * 0.14f),
        TextStyle(color = Color(0xFF0F172A), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
    )
}

private fun DrawScope.drawMagnetismScene(w: Float, h: Float, tableY: Float, magnetBmp: ImageBitmap, magnetPos: Offset, compassPos: Offset) {
    val mx = w * magnetPos.x; val my = h * magnetPos.y; val cx = w * compassPos.x; val cy = h * compassPos.y
    val nPole = Offset(mx + w * 0.06f, my); val sPole = Offset(mx - w * 0.06f, my)
    for (k in 1..4) {
        val arch = k * h * 0.075f
        val pt = Path().apply { moveTo(nPole.x, nPole.y); cubicTo(nPole.x + arch * 0.5f, my - arch, sPole.x - arch * 0.5f, my - arch, sPole.x, sPole.y) }
        val pb = Path().apply { moveTo(nPole.x, nPole.y); cubicTo(nPole.x + arch * 0.5f, my + arch, sPole.x - arch * 0.5f, my + arch, sPole.x, sPole.y) }
        drawPath(pt, Color(0xFF0EA5E9).copy(alpha = 0.55f - k * 0.09f), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))))
        drawPath(pb, Color(0xFF0EA5E9).copy(alpha = 0.55f - k * 0.09f), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))))
    }
    val magW = (w * 0.20f).coerceIn(170f, 300f); val magH = magW * 0.62f
    drawGlassTableShadow(mx, my + magH * 0.45f, magW * 0.48f, 16f, 0.26f)
    drawImage(magnetBmp, dstOffset = IntOffset((mx - magW / 2f).roundToInt(), (my - magH / 2f).roundToInt()), dstSize = IntSize(magW.roundToInt(), magH.roundToInt()))
    val compR = (h * 0.085f).coerceIn(48f, 82f)
    drawGlassTableShadow(cx, cy + compR * 0.9f, compR * 0.9f, 14f, 0.26f)
    draw3DSphere(Offset(cx, cy), compR, Color(0xFFCBD5E1), Color.White)
    drawCircle(Color(0xFFF8FAFC), compR * 0.82f, Offset(cx, cy))
    val angleDeg = atan2(my - cy, mx - cx) * (180f / PI.toFloat())
    rotate(angleDeg, Offset(cx, cy)) {
        val nr = Path().apply { moveTo(cx + compR * 0.68f, cy); lineTo(cx, cy - compR * 0.13f); lineTo(cx, cy + compR * 0.13f); close() }
        val nb = Path().apply { moveTo(cx - compR * 0.68f, cy); lineTo(cx, cy - compR * 0.13f); lineTo(cx, cy + compR * 0.13f); close() }
        drawPath(nr, Color(0xFFEF4444)); drawPath(nb, Color(0xFF0284C7))
    }
    drawCircle(Color(0xFF0F172A), compR * 0.10f, Offset(cx, cy))
}

private fun DrawScope.drawNewtonsCradleScene(w: Float, h: Float, tableY: Float, angle: Float, textMeasurer: TextMeasurer) {
    val frameW = w * 0.44f; val frameH = h * 0.48f; val left = w * 0.50f - frameW / 2f; val top = tableY - frameH
    drawGlassTableShadow(w * 0.50f, tableY + 3f, frameW * 0.52f, 18f, 0.25f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))), Offset(left, tableY - 18f), Size(frameW, 20f), CornerRadius(10f, 10f))
    drawLine(Color(0xFF64748B), Offset(left + 18f, tableY - 16f), Offset(left + 32f, top), strokeWidth = 9f, cap = StrokeCap.Round)
    drawLine(Color(0xFF64748B), Offset(left + frameW - 18f, tableY - 16f), Offset(left + frameW - 32f, top), strokeWidth = 9f, cap = StrokeCap.Round)
    drawLine(Color(0xFF475569), Offset(left + 26f, top), Offset(left + frameW - 26f, top), strokeWidth = 10f, cap = StrokeCap.Round)
    val ballR = (frameW * 0.068f).coerceIn(24f, 42f); val stringLen = frameH * 0.68f; val startX = w * 0.50f - ballR * 4.1f
    for (i in 0..4) {
        val anchorX = startX + i * ballR * 2.05f
        val a = when { i == 0 && angle < 0f -> angle; i == 4 && angle > 0f -> angle; else -> 0f }
        val bx = anchorX + sin(a) * stringLen; val by = top + cos(a) * stringLen
        drawLine(Color(0xFF94A3B8), Offset(anchorX, top), Offset(bx, by), strokeWidth = 2.6f)
        draw3DSphere(Offset(bx, by), ballR, Color(0xFF94A3B8), Color.White)
    }
    drawText(textMeasurer, "Drag an outer sphere & release", Offset(w * 0.50f - 115f, top - 34f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
}

private fun DrawScope.drawSimplePendulumScene(w: Float, h: Float, tableY: Float, angle: Float, lengthIdx: Int, textMeasurer: TextMeasurer) {
    val standX = w * 0.35f; val pivot = Offset(w * 0.50f, h * 0.22f)
    drawGlassTableShadow(w * 0.50f, tableY + 2f, w * 0.24f, 16f, 0.24f)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B))), Offset(standX - 70f, tableY - 18f), Size(160f, 18f), CornerRadius(8f, 8f))
    drawLine(Color(0xFF64748B), Offset(standX, tableY - 18f), Offset(standX, pivot.y), strokeWidth = 10f, cap = StrokeCap.Round)
    drawLine(Color(0xFF64748B), Offset(standX, pivot.y), Offset(pivot.x + 12f, pivot.y), strokeWidth = 9f, cap = StrokeCap.Round)
    val stringPx = when (lengthIdx) { 0 -> h * 0.28f; 1 -> h * 0.36f; else -> h * 0.44f }
    val bob = Offset(pivot.x + sin(angle) * stringPx, pivot.y + cos(angle) * stringPx)
    drawLine(Color(0xFF334155), pivot, bob, strokeWidth = 3f)
    drawCircle(Color(0xFF0284C7), 7f, pivot)
    draw3DSphere(bob, 28f, Color(0xFFF59E0B), Color(0xFFFEF3C7))
    val lenM = when (lengthIdx) { 0 -> 0.8f; 1 -> 1.2f; else -> 1.8f }
    val period = 2.0 * PI * sqrt(lenM / 9.8)
    drawText(textMeasurer, "L = ${lenM}m  •  T = ${"%.2f".format(period)}s  (Tap top bar to change L)", Offset(w * 0.50f - 175f, pivot.y - 34f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
}

private fun DrawScope.drawPrismScene(w: Float, h: Float, tableY: Float, prismBmp: ImageBitmap, angleDeg: Float) {
    val cx = w * 0.50f; val cy = tableY - h * 0.20f; val pSize = (h * 0.34f).coerceIn(190f, 300f)
    drawGlassTableShadow(cx, tableY + 2f, pSize * 0.55f, 16f, 0.24f)
    drawLine(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.2f), Color.White)), Offset(w * 0.08f, cy + 16f), Offset(cx - pSize * 0.16f, cy - 8f), strokeWidth = 7f, cap = StrokeCap.Round)
    rotate(angleDeg, Offset(cx, cy)) {
        drawImage(prismBmp, dstOffset = IntOffset((cx - pSize / 2f).roundToInt(), (cy - pSize / 2f).roundToInt()), dstSize = IntSize(pSize.roundToInt(), pSize.roundToInt()))
    }
    val rainbow = listOf(Color(0xFFEF4444), Color(0xFFF97316), Color(0xFFEAB308), Color(0xFF22C55E), Color(0xFF3B82F6), Color(0xFF6366F1), Color(0xFFA855F7))
    rainbow.forEachIndexed { idx, col ->
        val spread = (idx - 3) * 18f + angleDeg * 0.8f
        drawLine(col.copy(alpha = 0.88f), Offset(cx + pSize * 0.16f, cy + idx * 3.5f - 8f), Offset(w * 0.92f, cy + 56f + spread * 2.1f), strokeWidth = 6f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawLensScene(w: Float, h: Float, tableY: Float, objXNorm: Float, isConvex: Boolean, timeSec: Float, textMeasurer: TextMeasurer) {
    val axisY = tableY - h * 0.20f; val lensX = w * 0.52f; val objX = w * objXNorm
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF64748B))), Offset(w * 0.08f, tableY - 14f), Size(w * 0.84f, 14f), CornerRadius(6f, 6f))
    drawLine(Color(0x660F172A), Offset(w * 0.08f, axisY), Offset(w * 0.92f, axisY), strokeWidth = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    draw3DRedCandle(objX, tableY - 14f, 36f, h * 0.17f, true, 0f, timeSec, 0.4f)
    val lensPath = Path().apply {
        if (isConvex) {
            moveTo(lensX, axisY - h * 0.18f); quadraticBezierTo(lensX + 38f, axisY, lensX, axisY + h * 0.18f); quadraticBezierTo(lensX - 38f, axisY, lensX, axisY - h * 0.18f)
        } else {
            moveTo(lensX - 24f, axisY - h * 0.18f); lineTo(lensX + 24f, axisY - h * 0.18f); quadraticBezierTo(lensX + 8f, axisY, lensX + 24f, axisY + h * 0.18f); lineTo(lensX - 24f, axisY + h * 0.18f); quadraticBezierTo(lensX - 8f, axisY, lensX - 24f, axisY - h * 0.18f)
        }
        close()
    }
    drawPath(lensPath, brush = Brush.horizontalGradient(listOf(Color(0xAA7DD3FC), Color(0xCCE0F2FE), Color(0xAA38BDF8))))
    drawPath(lensPath, color = Color(0xFF0284C7), style = Stroke(3f))
    val objTop = Offset(objX, axisY - h * 0.17f); val fPx = w * 0.15f
    if (isConvex) {
        val u = lensX - objX; val v = if (abs(u - fPx) < 12f) w * 0.45f else (u * fPx) / (u - fPx)
        val imgX = (lensX + v).coerceIn(w * 0.12f, w * 0.90f); val mag = -(v / u).coerceIn(-1.6f, 1.6f); val imgTopY = axisY - h * 0.17f * mag
        drawLine(Color(0xFFF59E0B), objTop, Offset(lensX, objTop.y), strokeWidth = 3f)
        drawLine(Color(0xFFF59E0B), Offset(lensX, objTop.y), Offset(imgX, imgTopY), strokeWidth = 3f)
        drawLine(Color(0xFF0EA5E9), objTop, Offset(imgX, imgTopY), strokeWidth = 3f)
        drawLine(Color(0xFFEF4444), Offset(imgX, axisY), Offset(imgX, imgTopY), strokeWidth = 6f, cap = StrokeCap.Round)
    } else {
        val u = lensX - objX; val v = -(u * fPx) / (u + fPx); val imgX = lensX + v; val mag = (-v / u).coerceIn(0.25f, 0.85f); val imgTopY = axisY - h * 0.17f * mag
        drawLine(Color(0xFFF59E0B), objTop, Offset(lensX, objTop.y), strokeWidth = 3f)
        drawLine(Color(0xFFF59E0B), Offset(lensX, objTop.y), Offset(w * 0.88f, objTop.y - 68f), strokeWidth = 3f)
        drawLine(Color(0x88F59E0B), Offset(lensX - fPx, axisY), Offset(lensX, objTop.y), strokeWidth = 2.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
        drawLine(Color(0xFF0EA5E9), objTop, Offset(w * 0.88f, axisY + 45f), strokeWidth = 3f)
        drawLine(Color(0xFF10B981), Offset(imgX, axisY), Offset(imgX, imgTopY), strokeWidth = 5f, cap = StrokeCap.Round)
    }
    drawText(textMeasurer, "Drag candle along optical bench", Offset(w * 0.10f, axisY - h * 0.24f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
}

private fun DrawScope.drawReflectionScene(w: Float, h: Float, tableY: Float, angleDeg: Float, textMeasurer: TextMeasurer) {
    val cx = w * 0.50f; val mirrorY = tableY - 12f
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFFE0F2FE), Color(0xFF0284C7))), Offset(w * 0.24f, mirrorY), Size(w * 0.52f, 14f), CornerRadius(6f, 6f))
    drawLine(Color(0xFF64748B), Offset(cx, mirrorY), Offset(cx, mirrorY - h * 0.42f), strokeWidth = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    val rad = angleDeg * (PI / 180.0).toFloat()
    val len = h * 0.36f
    val srcPt = Offset(cx - sin(rad) * len, mirrorY - cos(rad) * len)
    val refPt = Offset(cx + sin(rad) * len, mirrorY - cos(rad) * len)
    drawLine(Color(0xFFF59E0B), srcPt, Offset(cx, mirrorY), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(Color(0xFFEF4444), Offset(cx, mirrorY), refPt, strokeWidth = 6f, cap = StrokeCap.Round)
    draw3DSphere(srcPt, 18f, Color(0xFF334155), Color.White)
    drawText(textMeasurer, "∠i = ${angleDeg.roundToInt()}°   |   ∠r = ${angleDeg.roundToInt()}°   (Drag horizontally to change angle)", Offset(w * 0.26f, mirrorY - h * 0.46f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawRefractionScene(w: Float, h: Float, tableY: Float, angleDeg: Float, textMeasurer: TextMeasurer) {
    val cx = w * 0.50f; val slabTop = tableY - h * 0.24f; val slabW = w * 0.40f
    drawGlassTableShadow(cx, tableY + 2f, slabW * 0.52f, 14f, 0.22f)
    drawRoundRect(Color(0x667DD3FC), Offset(cx - slabW / 2f, slabTop), Size(slabW, h * 0.24f), CornerRadius(14f, 14f))
    drawRoundRect(Color.White, Offset(cx - slabW / 2f, slabTop), Size(slabW, h * 0.24f), CornerRadius(14f, 14f), style = Stroke(3f))
    drawLine(Color(0xFF64748B), Offset(cx, slabTop - 130f), Offset(cx, tableY + 20f), strokeWidth = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
    val radI = angleDeg * (PI / 180.0).toFloat()
    val radR = asin((sin(radI) / 1.5f).coerceIn(-0.99f, 0.99f))
    val srcPt = Offset(cx - sin(radI) * 165f, slabTop - cos(radI) * 165f)
    val exitX = cx + tan(radR) * (h * 0.24f)
    drawLine(Color(0xFFF59E0B), srcPt, Offset(cx, slabTop), strokeWidth = 5.5f, cap = StrokeCap.Round)
    drawLine(Color(0xFFEF4444), Offset(cx, slabTop), Offset(exitX, tableY), strokeWidth = 5.5f, cap = StrokeCap.Round)
    draw3DSphere(srcPt, 16f, Color(0xFF334155), Color.White)
    drawText(textMeasurer, "Air (n=1.0) ∠i=${angleDeg.roundToInt()}° → Glass (n=1.5) ∠r=${(radR * 180f / PI.toFloat()).roundToInt()}°  (Drag)", Offset(w * 0.24f, slabTop - 160f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawPeriscopeScene(w: Float, h: Float, tableY: Float, wave: Float, textMeasurer: TextMeasurer) {
    val cx = w * 0.50f; val topY = tableY - h * 0.44f; val botY = tableY - 40f
    drawGlassTableShadow(cx, tableY + 2f, 160f, 14f, 0.22f)
    val tube = Path().apply {
        moveTo(cx - 140f, topY); lineTo(cx + 40f, topY); lineTo(cx + 40f, botY); lineTo(cx + 150f, botY)
        lineTo(cx + 150f, botY + 50f); lineTo(cx - 25f, botY + 50f); lineTo(cx - 25f, topY + 50f); lineTo(cx - 140f, topY + 50f); close()
    }
    drawPath(tube, color = Color(0x55BAE6FD)); drawPath(tube, color = Color(0xFF0284C7), style = Stroke(3.5f))
    // 45-degree mirrors
    drawLine(Color.White, Offset(cx - 12f, topY + 6f), Offset(cx + 34f, topY + 52f), strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(cx - 18f, botY - 4f), Offset(cx + 28f, botY + 42f), strokeWidth = 7f, cap = StrokeCap.Round)
    // Light beam path
    val p1 = Offset(cx - 180f, topY + 25f); val p2 = Offset(cx + 10f, topY + 25f)
    val p3 = Offset(cx + 10f, botY + 20f); val p4 = Offset(cx + 185f, botY + 20f)
    drawLine(Color(0xFFF59E0B), p1, p2, strokeWidth = 4.5f)
    drawLine(Color(0xFFF59E0B), p2, p3, strokeWidth = 4.5f)
    drawLine(Color(0xFFF59E0B), p3, p4, strokeWidth = 4.5f)
    val dotY = p2.y + (p3.y - p2.y) * wave
    draw3DSphere(Offset(p2.x, dotY), 9f, Color(0xFFFACC15), Color.White)
    drawText(textMeasurer, "Two 45° Plane Mirrors Reflect Light Twice", Offset(w * 0.34f, topY - 38f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawInclinedPlaneScene(w: Float, h: Float, tableY: Float, angleDeg: Float, ballS: Float, textMeasurer: TextMeasurer) {
    val baseLeft = w * 0.24f; val baseRight = w * 0.76f; val baseW = baseRight - baseLeft
    val rad = angleDeg * (PI / 180.0).toFloat()
    val rampH = (baseW * tan(rad)).coerceAtMost(h * 0.46f)
    val topPt = Offset(baseRight, tableY - rampH); val botPt = Offset(baseLeft, tableY)
    drawGlassTableShadow(w * 0.50f, tableY + 2f, baseW * 0.52f, 16f, 0.26f)
    val ramp = Path().apply { moveTo(botPt.x, botPt.y); lineTo(baseRight, tableY); lineTo(topPt.x, topPt.y); close() }
    drawPath(ramp, brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF1D4ED8))))
    val bx = topPt.x + (botPt.x - topPt.x) * ballS; val by = topPt.y + (botPt.y - topPt.y) * ballS
    draw3DSphere(Offset(bx - sin(rad) * 24f, by - cos(rad) * 24f), 24f, Color(0xFF94A3B8), Color.White)
    drawText(textMeasurer, "θ = ${angleDeg.roundToInt()}°  •  a = ${"%.2f".format(9.8f * sin(rad))} m/s²  (Drag up/down)", Offset(w * 0.26f, tableY - rampH - 42f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
}

private fun DrawScope.drawLeverScene(w: Float, h: Float, tableY: Float, leftPos: Float, rightPos: Float, leftMass: Float, rightMass: Float, textMeasurer: TextMeasurer) {
    val cx = w * 0.50f; val fulTop = Offset(cx, tableY - h * 0.14f)
    drawGlassTableShadow(cx, tableY + 2f, w * 0.32f, 16f, 0.25f)
    val ful = Path().apply { moveTo(fulTop.x, fulTop.y); lineTo(cx - 38f, tableY); lineTo(cx + 38f, tableY); close() }
    drawPath(ful, brush = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF475569))))
    val tiltDeg = (((rightMass * rightPos) - (leftMass * leftPos)) * 26f).coerceIn(-18f, 18f)
    val beamW = w * 0.68f
    rotate(tiltDeg, fulTop) {
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFCD34D), Color(0xFFD97706))), Offset(cx - beamW / 2f, fulTop.y - 14f), Size(beamW, 18f), CornerRadius(8f, 8f))
        draw3DSphere(Offset(cx - w * leftPos, fulTop.y - 32f), 18f + leftMass * 4f, Color(0xFF0EA5E9), Color.White)
        draw3DSphere(Offset(cx + w * rightPos, fulTop.y - 32f), 18f + rightMass * 4f, Color(0xFFEF4444), Color.White)
    }
    drawText(textMeasurer, "Left: ${leftMass.toInt()}kg × ${"%.1f".format(leftPos * 10)}m  |  Right: ${rightMass.toInt()}kg × ${"%.1f".format(rightPos * 10)}m", Offset(w * 0.26f, fulTop.y - h * 0.24f), TextStyle(color = Color(0xFF0F172A), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold))
}

private fun DrawScope.drawDensityScene(w: Float, h: Float, tableY: Float, blocks: List<LabDensityBlock>, textMeasurer: TextMeasurer) {
    draw3DGlassBeaker(w * 0.50f, tableY, w * 0.20f, h * 0.34f, 0.72f, Color(0xFF38BDF8))
    for (b in blocks) {
        val bx = w * b.xNorm; val by = h * b.yNorm; val sz = 58f
        drawGlassTableShadow(bx, by + sz * 0.5f, sz * 0.45f, 9f, 0.20f)
        drawRoundRect(Brush.verticalGradient(listOf(b.accent, b.color)), Offset(bx - sz / 2f, by - sz / 2f), Size(sz, sz), CornerRadius(12f, 12f))
        drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(bx - sz / 2f, by - sz / 2f), Size(sz, sz), CornerRadius(12f, 12f), style = Stroke(2f))
        drawText(textMeasurer, "${b.name}\n${b.density}", Offset(bx - 20f, by - 14f), TextStyle(color = Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.Bold))
    }
    drawText(textMeasurer, "Drag blocks into Water (ρ = 1.0 g/cm³)", Offset(w * 0.36f, tableY - h * 0.40f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
}

private fun DrawScope.drawElectricCircuitScene(w: Float, h: Float, tableY: Float, closed: Boolean, voltage: Float, timeSec: Float, textMeasurer: TextMeasurer) {
    val left = w * 0.26f; val right = w * 0.74f; val top = tableY - h * 0.38f; val bot = tableY - 24f
    drawGlassTableShadow(w * 0.50f, tableY + 2f, w * 0.28f, 16f, 0.22f)
    drawRoundRect(Color(0xFF475569), Offset(left, top), Size(right - left, bot - top), CornerRadius(18f, 18f), style = Stroke(8f))
    // Battery on left
    drawRoundRect(Color(0xFF0284C7), Offset(left - 24f, (top + bot) / 2f - 42f), Size(48f, 84f), CornerRadius(10f, 10f))
    drawText(textMeasurer, "${voltage.toInt()}V", Offset(left - 14f, (top + bot) / 2f - 10f), TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold))
    // Bulb on top
    val bulbC = Offset(w * 0.50f, top)
    if (closed) {
        drawCircle(Brush.radialGradient(listOf(Color(0xAAFEF08A), Color.Transparent), bulbC, 75f + voltage * 3f), 75f + voltage * 3f, bulbC)
    }
    draw3DSphere(bulbC, 34f, if (closed) Color(0xFFFACC15) else Color(0xFFCBD5E1), Color.White)
    // Switch on right
    draw3DSphere(Offset(right, (top + bot) / 2f), 20f, if (closed) Color(0xFF10B981) else Color(0xFFEF4444), Color.White)
    if (closed) {
        val current = voltage / 6f
        for (i in 0..7) {
            val t = ((timeSec * 0.25f * current + i * 0.125f) % 1f)
            val ex = left + (right - left) * t
            drawCircle(Color(0xFF38BDF8), 7f, Offset(ex, bot))
        }
    }
    drawText(textMeasurer, "I = V/R = ${if (closed) "%.2f".format(voltage / 6f) else "0.00"} A  •  Tap Left (Voltage) or Right (Switch)", Offset(w * 0.26f, top - 64f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawSolarSystemScene(w: Float, h: Float, tableY: Float, solarTime: Float, paused: Boolean, textMeasurer: TextMeasurer) {
    val cx = w * 0.50f; val cy = tableY - h * 0.25f
    drawGlassTableShadow(cx, tableY + 2f, w * 0.28f, 16f, 0.22f)
    val planets = listOf(
        Triple(0.09f, 10f, Color(0xFF94A3B8)),
        Triple(0.14f, 14f, Color(0xFFF59E0B)),
        Triple(0.20f, 16f, Color(0xFF0EA5E9)),
        Triple(0.26f, 13f, Color(0xFFEF4444)),
        Triple(0.33f, 24f, Color(0xFFD97706))
    )
    planets.forEachIndexed { idx, (rNorm, rad, col) ->
        val rx = w * rNorm; val ry = rx * 0.42f
        drawOval(Color(0x660284C7), Offset(cx - rx, cy - ry), Size(rx * 2f, ry * 2f), style = Stroke(2f))
        val a = solarTime * (1.8f - idx * 0.28f) + idx * 1.1f
        draw3DSphere(Offset(cx + cos(a) * rx, cy + sin(a) * ry), rad, col, Color.White)
    }
    draw3DSphere(Offset(cx, cy), 34f, Color(0xFFFACC15), Color.White)
    drawText(textMeasurer, "${if (paused) "Paused" else "Orbiting"}  •  Tap anywhere to pause/resume", Offset(w * 0.36f, cy - h * 0.24f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawMotionGraphScene(w: Float, h: Float, tableY: Float, mode: Int, t: Float, textMeasurer: TextMeasurer) {
    val modeName = when (mode) { 0 -> "Uniform Motion (Constant Speed)"; 1 -> "Object at Rest (v = 0)"; else -> "Accelerated Motion" }
    // Car on glass table
    val carNorm = when (mode) { 0 -> t; 1 -> 0.35f; else -> t * t }
    val carX = w * (0.16f + carNorm * 0.68f)
    drawGlassTableShadow(carX, tableY + 2f, 52f, 12f, 0.24f)
    drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF0284C7), Color(0xFF38BDF8))), Offset(carX - 42f, tableY - 46f), Size(84f, 32f), CornerRadius(12f, 12f))
    draw3DSphere(Offset(carX - 24f, tableY - 12f), 12f, Color(0xFF1E293B), Color.White)
    draw3DSphere(Offset(carX + 24f, tableY - 12f), 12f, Color(0xFF1E293B), Color.White)

    // Distance-Time Graph card above table
    val gx = w * 0.34f; val gy = h * 0.22f; val gw = w * 0.32f; val gh = h * 0.34f
    drawRoundRect(Color(0xE8FFFFFF), Offset(gx, gy), Size(gw, gh), CornerRadius(16f, 16f))
    drawRoundRect(Color(0xFFBAE6FD), Offset(gx, gy), Size(gw, gh), CornerRadius(16f, 16f), style = Stroke(2f))
    drawLine(Color(0xFF334155), Offset(gx + 34f, gy + 24f), Offset(gx + 34f, gy + gh - 28f), strokeWidth = 3f)
    drawLine(Color(0xFF334155), Offset(gx + 34f, gy + gh - 28f), Offset(gx + gw - 20f, gy + gh - 28f), strokeWidth = 3f)
    val curve = Path().apply {
        for (i in 0..20) {
            val u = (i / 20f) * t
            val d = when (mode) { 0 -> u; 1 -> 0.35f; else -> u * u }
            val px = gx + 34f + u * (gw - 60f)
            val py = gy + gh - 28f - d * (gh - 60f)
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
    }
    drawPath(curve, Color(0xFF0EA5E9), style = Stroke(5f, cap = StrokeCap.Round))
    drawText(textMeasurer, "$modeName  •  Tap to switch motion", Offset(gx, gy - 32f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}

private fun DrawScope.drawNewtonsLawsScene(w: Float, h: Float, tableY: Float, lawIdx: Int, push: Float, textMeasurer: TextMeasurer) {
    val cx = w * 0.50f
    val lawTitle = when (lawIdx) {
        0 -> "1st Law (Inertia): Coin drops into glass when card snaps"
        1 -> "2nd Law (F = m·a): Applied force accelerates cart"
        else -> "3rd Law: Action Force ←  |  → Reaction Force"
    }
    when (lawIdx) {
        0 -> {
            draw3DGlassBeaker(cx, tableY, 120f, 160f, 0.55f, Color(0xFF38BDF8))
            val cardX = cx + (if (push > 0.3f) (push - 0.3f) * 320f else 0f)
            drawRoundRect(Color.White, Offset(cardX - 75f, tableY - 172f), Size(150f, 10f), CornerRadius(4f, 4f))
            val coinY = if (push > 0.4f) tableY - 188f + (push - 0.4f) * 240f else tableY - 188f
            draw3DSphere(Offset(cx, coinY.coerceAtMost(tableY - 22f)), 18f, Color(0xFFF59E0B), Color.White)
        }
        1 -> {
            val cartX = w * (0.24f + push * push * 0.52f)
            drawGlassTableShadow(cartX, tableY + 2f, 58f, 12f, 0.24f)
            drawRoundRect(Color(0xFF0284C7), Offset(cartX - 48f, tableY - 58f), Size(96f, 42f), CornerRadius(12f, 12f))
            draw3DSphere(Offset(cartX - 28f, tableY - 14f), 13f, Color(0xFF1E293B), Color.White)
            draw3DSphere(Offset(cartX + 28f, tableY - 14f), 13f, Color(0xFF1E293B), Color.White)
            drawLine(Color(0xFFEF4444), Offset(cartX - 110f, tableY - 37f), Offset(cartX - 52f, tableY - 37f), strokeWidth = 8f, cap = StrokeCap.Round)
        }
        else -> {
            val sep = push * 160f
            draw3DSphere(Offset(cx - 32f - sep, tableY - 42f), 32f, Color(0xFF0EA5E9), Color.White)
            draw3DSphere(Offset(cx + 32f + sep, tableY - 42f), 32f, Color(0xFFEF4444), Color.White)
        }
    }
    drawText(textMeasurer, "$lawTitle  •  Tap to switch Law", Offset(w * 0.25f, tableY - h * 0.44f), TextStyle(color = Color(0xFF0F172A), fontSize = 14.sp, fontWeight = FontWeight.Bold))
}
