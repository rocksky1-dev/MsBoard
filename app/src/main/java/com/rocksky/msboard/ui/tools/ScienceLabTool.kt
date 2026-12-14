package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.zIndex
import com.rocksky.msboard.R
import com.rocksky.msboard.audio.SoundEffects
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

enum class ScienceSubject(val label: String, val accent: Color) {
    PHYSICS("Physics", Color(0xFF38BDF8)),
    CHEMISTRY("Chemistry", Color(0xFF10B981)),
    BIOLOGY("Biology", Color(0xFFA855F7))
}

enum class LabExperimentId(
    val subject: ScienceSubject,
    val title: String,
    val classTag: String,
    val subtitle: String
) {
    // Physics (Class 9 & 10)
    SOUND_WAVES_DRUM(ScienceSubject.PHYSICS, "Sound Waves & Drum", "Class 9", "Tap or flick drumstick to hit drum & blow out candles with real sound waves"),
    SIMPLE_PENDULUM(ScienceSubject.PHYSICS, "Simple Pendulum", "Class 9", "Drag the 3D brass bob and release to observe SHM, period T = 2π√(L/g) & gravity"),
    CONVEX_LENS_OPTICS(ScienceSubject.PHYSICS, "Convex Lens Optics", "Class 10", "Drag the candle along the optical bench to see real-time ray refraction & image"),
    PRISM_DISPERSION(ScienceSubject.PHYSICS, "Prism Dispersion", "Class 10", "Drag to rotate the 3D glass prism and split white light into VIBGYOR spectrum"),
    OHMS_LAW_CIRCUIT(ScienceSubject.PHYSICS, "Ohm's Law Circuit", "Class 10", "Toggle switch, adjust Voltage (V) & Resistance (R) to see electron flow & bulb glow"),
    MAGNETIC_FIELD(ScienceSubject.PHYSICS, "Magnetic Field & Compass", "Class 10", "Drag the 3D Bar Magnet or Compass to inspect live curved magnetic field lines"),
    PROJECTILE_MOTION(ScienceSubject.PHYSICS, "Projectile Motion", "Class 9/10", "Aim the 3D cannon, adjust velocity & fire parabolic projectile under gravity"),
    CONCAVE_MIRROR(ScienceSubject.PHYSICS, "Concave Mirror Optics", "Class 10", "Drag object candle along principal axis to see F, C & reflected ray image"),

    // Chemistry (Class 9 & 10)
    SATURATED_SOLUTION(ScienceSubject.CHEMISTRY, "Saturated Solution Lab", "Class 9", "Add solute spoons, drag 3D glass rod to stir & heat with Bunsen burner"),
    CHEMICAL_BONDING(ScienceSubject.CHEMISTRY, "3D Chemical Bonding", "Class 9/10", "Add & drag 3D atoms (H, O, C, N, Na, Cl, Mg) to snap Ionic & Covalent bonds"),
    TITRATION_LAB(ScienceSubject.CHEMISTRY, "Titration & Neutralization", "Class 10", "Open burette stopcock to drip NaOH into HCl until pink endpoint"),
    ACID_BASE_PH(ScienceSubject.CHEMISTRY, "Acid-Base & pH Lab", "Class 10", "Add HCl (Acid), NaOH (Base), or Water drops to watch 3D beaker color & pH 0–14"),
    ELECTROLYSIS_WATER(ScienceSubject.CHEMISTRY, "Electrolysis of Water", "Class 10", "Switch on DC battery to split H₂O into H₂ (Cathode) and O₂ (Anode) in 2:1 ratio"),
    DISPLACEMENT_FE_CUSO4(ScienceSubject.CHEMISTRY, "Fe + CuSO₄ Reaction", "Class 10", "Dip the 3D Iron nail into blue CuSO₄ to form green FeSO₄ & copper coating"),
    RUTHERFORD_GOLD_FOIL(ScienceSubject.CHEMISTRY, "Rutherford Gold Foil", "Class 9", "Fire α-particles at gold atoms to observe straight pass, deflection & 180° bounce"),
    STATES_OF_MATTER(ScienceSubject.CHEMISTRY, "States of Matter", "Class 9", "Drag the 3D piston & adjust heat to watch Solid, Liquid & Gas molecular motion"),

    // Biology (Class 9 & 10)
    HUMAN_HEART(ScienceSubject.BIOLOGY, "Human Heart & ECG", "Class 10", "Live beating 4-chamber 3D heart with oxygenated/deoxygenated blood flow & ECG"),
    STOMATA_PHOTOSYNTHESIS(ScienceSubject.BIOLOGY, "Stomata & Photosynthesis", "Class 10", "Adjust Sunlight & CO₂ to swell guard cells, open stomata pore & release O₂"),
    NEURON_REFLEX(ScienceSubject.BIOLOGY, "Neuron & Reflex Arc", "Class 10", "Tap stimulus to fire a glowing action-potential wave along the myelinated axon"),
    CELL_EXPLORER_3D(ScienceSubject.BIOLOGY, "Plant & Animal Cell 3D", "Class 9", "Tap any 3D organelle to inspect its structure & role in Plant vs Animal cells"),
    OSMOSIS_CELL(ScienceSubject.BIOLOGY, "Osmosis in Living Cell", "Class 9", "Switch Hypotonic, Isotonic & Hypertonic solutions to watch water cross membrane"),

    // Class 11 & 12 Physics
    NEWTONS_GRAVITY_ORBIT(ScienceSubject.PHYSICS, "Kepler & Satellite Orbit", "Class 11", "Adjust launch velocity to explore circular, elliptical & escape orbits around Earth"),
    WAVE_INTERFERENCE(ScienceSubject.PHYSICS, "Young's Double Slit", "Class 12", "Adjust slit spacing & wavelength to watch live wave interference fringes"),
    PHOTOELECTRIC_EFFECT(ScienceSubject.PHYSICS, "Photoelectric Effect", "Class 12", "Tune light frequency (Red to UV) & intensity to eject photoelectrons"),

    // Class 11 & 12 Chemistry
    BOYLES_CHARLES_GAS_LAW(ScienceSubject.CHEMISTRY, "Ideal Gas Law (PV=nRT)", "Class 11", "Drag the 3D piston & adjust Kelvin temperature to watch pressure gauge"),
    FLAME_TEST_SPECTROSCOPY(ScienceSubject.CHEMISTRY, "Flame Test & Spectra", "Class 11", "Test Na⁺, K⁺, Cu²⁺, Ca²⁺, Ba²⁺, Li⁺ in 3D Bunsen burner for colored flame & spectra"),
    DANIELL_CELL_GALVANIC(ScienceSubject.CHEMISTRY, "Daniell Galvanic Cell", "Class 12", "Zn/Cu half-cells with KCl salt bridge, live e⁻ flow & 1.10 V potential"),

    // Class 11 & 12 Biology
    MITOSIS_CELL_DIVISION(ScienceSubject.BIOLOGY, "Mitosis Cell Division", "Class 11", "Step through Prophase, Metaphase, Anaphase & Telophase with spindle fibers"),
    ENZYME_LOCK_AND_KEY(ScienceSubject.BIOLOGY, "Enzyme Lock & Key", "Class 11", "Drag Substrate into Enzyme active site & adjust temp to watch catalysis"),
    DNA_REPLICATION_3D(ScienceSubject.BIOLOGY, "DNA Replication 3D", "Class 12", "Slide Helicase to unzip the 3D DNA double helix & watch A=T, G≡C pairing")
}

private data class SoundWavePulse(
    val id: Long,
    var progress: Float,
    val strength: Float
)

private data class AlphaParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    var flashed: Boolean = false
)

private data class MoleculeParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float
)

@Composable
fun ScienceLabOverlay(
    onClose: () -> Unit
) {
    var selectedSubject by remember { mutableStateOf(ScienceSubject.PHYSICS) }
    val drumImg = ImageBitmap.imageResource(R.drawable.lab_3d_drum)
    val stickImg = ImageBitmap.imageResource(R.drawable.lab_3d_drumstick)
    val candleImg = ImageBitmap.imageResource(R.drawable.lab_3d_candle)
    val beakerImg = ImageBitmap.imageResource(R.drawable.lab_3d_beaker)
    val magnetImg = ImageBitmap.imageResource(R.drawable.lab_3d_magnet)
    val bunsenImg = ImageBitmap.imageResource(R.drawable.lab_3d_bunsen)
    val prismImg = ImageBitmap.imageResource(R.drawable.lab_3d_prism)
    val heartImg = ImageBitmap.imageResource(R.drawable.lab_3d_heart)
    var selectedExperiment by remember { mutableStateOf(LabExperimentId.SOUND_WAVES_DRUM) }

    // Continuous 60fps simulation clock
    var simTime by remember { mutableFloatStateOf(0f) }

    // --- Experiment States ---
    // 1. Sound Waves & Drum
    var drumHitStrength by remember { mutableFloatStateOf(0.85f) }
    var drumSquash by remember { mutableFloatStateOf(0f) }
    var stickAngle by remember { mutableFloatStateOf(-0.45f) }
    var candle1Lit by remember { mutableStateOf(true) }
    var candle2Lit by remember { mutableStateOf(true) }
    var candle1XNorm by remember { mutableFloatStateOf(0.58f) }
    var candle2XNorm by remember { mutableFloatStateOf(0.76f) }
    var draggingCandleIdx by remember { mutableIntStateOf(-1) }
    val wavePulses = remember { mutableStateListOf<SoundWavePulse>() }

    // 2. Simple Pendulum
    var pendAngle by remember { mutableFloatStateOf(0.55f) }
    var pendVel by remember { mutableFloatStateOf(0f) }
    var pendLengthM by remember { mutableFloatStateOf(1.2f) }
    var pendGravity by remember { mutableFloatStateOf(9.8f) }
    var pendDragging by remember { mutableStateOf(false) }

    // 3. Convex Lens Optics
    var objectUNorm by remember { mutableFloatStateOf(0.24f) } // 0.08..0.46 (lens at 0.52)
    var focalNorm by remember { mutableFloatStateOf(0.14f) }

    // 4. Prism Dispersion
    var prismAngleDeg by remember { mutableFloatStateOf(12f) }

    // 5. Ohm's Law
    var circuitClosed by remember { mutableStateOf(true) }
    var circuitVoltage by remember { mutableFloatStateOf(9.0f) }
    var circuitResistance by remember { mutableFloatStateOf(6.0f) }

    // 6. Magnetic Field
    var magnetCenter by remember { mutableStateOf(Offset(0.36f, 0.50f)) }
    var compassCenter by remember { mutableStateOf(Offset(0.70f, 0.44f)) }
    var draggingMagItem by remember { mutableIntStateOf(0) } // 1=magnet, 2=compass

    // 7. Acid-Base pH
    var currentPh by remember { mutableFloatStateOf(7.0f) }
    var dropFlash by remember { mutableFloatStateOf(0f) }
    var dropColor by remember { mutableStateOf(Color(0xFFEF4444)) }

    // 8. Electrolysis
    var elecOn by remember { mutableStateOf(true) }
    var elecVoltage by remember { mutableFloatStateOf(9.0f) }
    var elecProgress by remember { mutableFloatStateOf(0.28f) }

    // 9. Fe + CuSO4
    var nailDipped by remember { mutableStateOf(true) }
    var reactionProgress by remember { mutableFloatStateOf(0.15f) }

    // 10. Rutherford
    val alphaParticles = remember { mutableStateListOf<AlphaParticle>() }
    var alphaRate by remember { mutableFloatStateOf(1.0f) }

    // 11. States of Matter
    var matterTempC by remember { mutableFloatStateOf(25f) }
    var pistonNormY by remember { mutableFloatStateOf(0.32f) }
    val molecules = remember {
        mutableStateListOf<MoleculeParticle>().apply {
            for (i in 0 until 26) {
                add(
                    MoleculeParticle(
                        x = 0.25f + (i % 6) * 0.08f,
                        y = 0.52f + (i / 6) * 0.07f,
                        vx = ((i * 37) % 100 - 50) * 0.004f,
                        vy = ((i * 53) % 100 - 50) * 0.004f
                    )
                )
            }
        }
    }

    // 12. Human Heart
    var heartBpm by remember { mutableFloatStateOf(76f) }

    // 13. Stomata
    var sunlightPct by remember { mutableFloatStateOf(0.75f) }
    var co2Pct by remember { mutableFloatStateOf(0.65f) }

    // 14. Neuron
    var impulseProgress by remember { mutableFloatStateOf(-1f) } // -1 idle, 0..1 active

    // 15. Cell Explorer
    var isPlantCell by remember { mutableStateOf(true) }
    var selectedOrganelle by remember { mutableStateOf("Nucleus") }

    // 17. Saturated Solution Lab
    var satSoluteIdx by remember { mutableIntStateOf(0) } // 0=NaCl, 1=Sugar, 2=CuSO4
    var satAddedGrams by remember { mutableFloatStateOf(20f) }
    var satTempC by remember { mutableFloatStateOf(25f) }
    var satBurnerOn by remember { mutableStateOf(false) }
    var satStirX by remember { mutableFloatStateOf(0.50f) }
    var satStirBoost by remember { mutableFloatStateOf(0f) }

    // 18. Interactive 3D Chemical Bonding
    val bondAtoms = remember {
        mutableStateListOf(
            BondAtom(1L, "O", 0.48f, 0.45f, 6, Color(0xFFEF4444), 38f),
            BondAtom(2L, "H", 0.28f, 0.56f, 1, Color(0xFFE2E8F0), 26f),
            BondAtom(3L, "H", 0.68f, 0.56f, 1, Color(0xFFE2E8F0), 26f)
        )
    }
    var draggingAtomIdx by remember { mutableIntStateOf(-1) }

    // 19. Titration Lab
    var titBaseMl by remember { mutableFloatStateOf(8f) }
    var titDripping by remember { mutableStateOf(false) }

    // Class 11 & 12 Experiment States (22..30)
    var orbitVelKms by remember { mutableFloatStateOf(8.8f) }
    var slitSepMm by remember { mutableFloatStateOf(1.2f) }
    var slitWavelengthNm by remember { mutableFloatStateOf(532f) }
    var photoFreqThz by remember { mutableFloatStateOf(780f) }
    var photoIntensityPct by remember { mutableFloatStateOf(0.75f) }
    var gasTempK by remember { mutableFloatStateOf(300f) }
    var gasPistonNormY by remember { mutableFloatStateOf(0.36f) }
    var flameIonIdx by remember { mutableIntStateOf(0) }
    var daniellOn by remember { mutableStateOf(true) }
    var mitosisPhaseIdx by remember { mutableIntStateOf(1) }
    var enzymeSubXNorm by remember { mutableFloatStateOf(0.24f) }
    var enzymeTempC by remember { mutableFloatStateOf(37f) }
    var dnaUnzipProgress by remember { mutableFloatStateOf(0.45f) }

    // 20. Projectile Motion
    var projAngleDeg by remember { mutableFloatStateOf(45f) }
    var projVelocity by remember { mutableFloatStateOf(18f) }
    var projGravity by remember { mutableFloatStateOf(9.8f) }
    var projShot by remember { mutableStateOf(ProjectileShot(0f, 18f, 45f, 9.8f, false)) }

    // 21. Concave Mirror
    var mirrorObjXNorm by remember { mutableFloatStateOf(0.32f) }

    // 16. Osmosis
    var osmosisMode by remember { mutableIntStateOf(0) } // 0=Hypotonic, 1=Isotonic, 2=Hypertonic
    var cellScale by remember { mutableFloatStateOf(1.0f) }

    fun triggerDrumHit(strength: Float) {
        SoundEffects.playClick()
        drumSquash = 1.0f
        stickAngle = 0.04f
        wavePulses.add(SoundWavePulse(System.nanoTime(), 0f, strength))
    }

    // 60fps simulation loop
    LaunchedEffect(selectedExperiment) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = ns
                simTime += dt

                when (selectedExperiment) {
                    LabExperimentId.SOUND_WAVES_DRUM -> {
                        drumSquash = max(0f, drumSquash - dt * 4.5f)
                        stickAngle += (-0.45f - stickAngle) * min(1f, dt * 8f)
                        val iter = wavePulses.listIterator()
                        while (iter.hasNext()) {
                            val p = iter.next()
                            p.progress += dt * 0.78f
                            val waveFrontNorm = 0.34f + p.progress * 0.62f
                            if (candle1Lit && abs(waveFrontNorm - candle1XNorm) < 0.03f && p.strength >= 0.45f) {
                                candle1Lit = false
                            }
                            if (candle2Lit && abs(waveFrontNorm - candle2XNorm) < 0.03f && (p.strength >= 0.88f || candle2XNorm < 0.66f)) {
                                candle2Lit = false
                            }
                            if (p.progress >= 1.15f) iter.remove()
                        }
                    }

                    LabExperimentId.SIMPLE_PENDULUM -> {
                        if (!pendDragging) {
                            val acc = -(pendGravity / pendLengthM) * sin(pendAngle)
                            pendVel = (pendVel + acc * dt) * 0.9985f
                            pendAngle += pendVel * dt
                        }
                    }

                    LabExperimentId.ACID_BASE_PH -> {
                        dropFlash = max(0f, dropFlash - dt * 2.2f)
                    }

                    LabExperimentId.ELECTROLYSIS_WATER -> {
                        if (elecOn) {
                            elecProgress = (elecProgress + dt * (elecVoltage / 12f) * 0.06f).coerceAtMost(1f)
                        }
                    }

                    LabExperimentId.DISPLACEMENT_FE_CUSO4 -> {
                        if (nailDipped) {
                            reactionProgress = (reactionProgress + dt * 0.045f).coerceAtMost(1f)
                        }
                    }

                    LabExperimentId.RUTHERFORD_GOLD_FOIL -> {
                        if ((simTime * 12f * alphaRate).toInt() != ((simTime - dt) * 12f * alphaRate).toInt()) {
                            val yOff = 0.25f + ((System.nanoTime() % 1000L) / 1000f) * 0.50f
                            alphaParticles.add(AlphaParticle(0.14f, yOff, 0.55f, 0f, Color(0xFFFACC15)))
                        }
                        val iter = alphaParticles.listIterator()
                        while (iter.hasNext()) {
                            val pt = iter.next()
                            pt.x += pt.vx * dt
                            pt.y += pt.vy * dt
                            if (!pt.flashed && abs(pt.x - 0.50f) < 0.018f) {
                                pt.flashed = true
                                val distToNucleus = minOf(abs(pt.y - 0.35f), abs(pt.y - 0.50f), abs(pt.y - 0.65f))
                                if (distToNucleus < 0.015f) {
                                    pt.vx = -0.45f
                                    pt.vy = (if (pt.y > 0.5f) 0.18f else -0.18f)
                                } else if (distToNucleus < 0.045f) {
                                    pt.vy = if (pt.y > 0.5f) 0.22f else -0.22f
                                }
                            }
                            if (pt.x > 0.92f || pt.x < 0.06f || pt.y < 0.08f || pt.y > 0.92f) {
                                iter.remove()
                            }
                        }
                    }

                    LabExperimentId.STATES_OF_MATTER -> {
                        val speedScale = when {
                            matterTempC < 0f -> 0.15f
                            matterTempC < 100f -> 0.85f
                            else -> 2.1f
                        }
                        val topWall = pistonNormY + 0.04f
                        val bottomWall = 0.84f
                        for (i in molecules.indices) {
                            val m = molecules[i]
                            if (matterTempC < 0f) {
                                val targetX = 0.34f + (i % 6) * 0.055f
                                val targetY = 0.60f + (i / 6) * 0.052f
                                m.x = targetX + sin(simTime * 18f + i) * 0.004f
                                m.y = targetY + cos(simTime * 16f + i) * 0.004f
                            } else {
                                val minY = if (matterTempC < 100f) max(topWall, 0.50f) else topWall
                                m.x += m.vx * speedScale * dt * 60f * 0.08f
                                m.y += m.vy * speedScale * dt * 60f * 0.08f
                                if (m.x < 0.28f) { m.x = 0.28f; m.vx = abs(m.vx) }
                                if (m.x > 0.72f) { m.x = 0.72f; m.vx = -abs(m.vx) }
                                if (m.y < minY) { m.y = minY; m.vy = abs(m.vy) }
                                if (m.y > bottomWall) { m.y = bottomWall; m.vy = -abs(m.vy) }
                            }
                        }
                    }

                    LabExperimentId.NEURON_REFLEX -> {
                        if (impulseProgress >= 0f) {
                            impulseProgress += dt * 0.75f
                            if (impulseProgress > 1.1f) impulseProgress = -1f
                        }
                    }

                    LabExperimentId.SATURATED_SOLUTION -> {
                        satStirBoost = max(0f, satStirBoost - dt * 1.8f)
                        if (satBurnerOn) {
                            satTempC = (satTempC + dt * 6.5f).coerceAtMost(95f)
                        } else if (satTempC > 25f) {
                            satTempC = (satTempC - dt * 1.5f).coerceAtLeast(25f)
                        }
                    }

                    LabExperimentId.TITRATION_LAB -> {
                        if (titDripping) {
                            titBaseMl = (titBaseMl + dt * 3.5f).coerceAtMost(50f)
                            if (titBaseMl >= 50f) titDripping = false
                        }
                    }

                    LabExperimentId.PROJECTILE_MOTION -> {
                        if (projShot.active) {
                            val nextT = projShot.t + dt * 1.4f
                            val rad = projShot.angleDeg * (PI / 180.0).toFloat()
                            val tFlight = (2f * projShot.v0 * sin(rad)) / projShot.gravity
                            projShot = if (nextT >= tFlight) projShot.copy(active = false) else projShot.copy(t = nextT)
                        }
                    }

                    LabExperimentId.SATURATED_SOLUTION -> {
                        LabActionButton("+5g Spoon", Color(0xFF0EA5E9)) { satAddedGrams = (satAddedGrams + 5f).coerceAtMost(95f) }
                        LabActionButton(
                            if (satBurnerOn) "Burner: ON" else "Burner: OFF",
                            if (satBurnerOn) Color(0xFFF97316) else Color(0xFF334155)
                        ) { satBurnerOn = !satBurnerOn }
                        LabActionButton("NaCl", if (satSoluteIdx == 0) Color(0xFF10B981) else Color(0xFF334155)) { satSoluteIdx = 0 }
                        LabActionButton("Sugar", if (satSoluteIdx == 1) Color(0xFF10B981) else Color(0xFF334155)) { satSoluteIdx = 1 }
                        LabActionButton("CuSO₄", if (satSoluteIdx == 2) Color(0xFF10B981) else Color(0xFF334155)) { satSoluteIdx = 2 }
                        LabActionButton("Reset", Color(0xFF475569)) { satAddedGrams = 15f; satTempC = 25f; satBurnerOn = false }
                    }

                    LabExperimentId.CHEMICAL_BONDING -> {
                        fun spawnAtom(sym: String, valE: Int, col: Color, r: Float) {
                            if (bondAtoms.size < 10) {
                                val off = (bondAtoms.size % 4) * 0.08f
                                bondAtoms.add(BondAtom(System.nanoTime(), sym, 0.22f + off, 0.32f, valE, col, r))
                            }
                        }
                        LabActionButton("+H", Color(0xFF64748B)) { spawnAtom("H", 1, Color(0xFFE2E8F0), 26f) }
                        LabActionButton("+O", Color(0xFFEF4444)) { spawnAtom("O", 6, Color(0xFFEF4444), 38f) }
                        LabActionButton("+C", Color(0xFF334155)) { spawnAtom("C", 4, Color(0xFF94A3B8), 40f) }
                        LabActionButton("+N", Color(0xFF3B82F6)) { spawnAtom("N", 5, Color(0xFF60A5FA), 38f) }
                        LabActionButton("+Na", Color(0xFF8B5CF6)) { spawnAtom("Na", 1, Color(0xFFA855F7), 42f) }
                        LabActionButton("+Cl", Color(0xFF10B981)) { spawnAtom("Cl", 7, Color(0xFF22C55E), 40f) }
                        LabActionButton("+Mg", Color(0xFFF59E0B)) { spawnAtom("Mg", 2, Color(0xFFFBBF24), 42f) }
                        LabActionButton("Clear", Color(0xFFDC2626)) { bondAtoms.clear() }
                    }

                    LabExperimentId.TITRATION_LAB -> {
                        LabActionButton(
                            if (titDripping) "Stop Burette" else "Drip NaOH",
                            if (titDripping) Color(0xFFEF4444) else Color(0xFF10B981)
                        ) { titDripping = !titDripping }
                        LabActionButton("+1 mL Drop", Color(0xFF0EA5E9)) { titBaseMl = (titBaseMl + 1f).coerceAtMost(50f) }
                        LabSlider("NaOH (${"%.1f".format(titBaseMl)} mL)", titBaseMl, 0f..50f, Modifier.weight(1f)) { titBaseMl = it }
                        LabActionButton("Reset", Color(0xFF475569)) { titBaseMl = 0f; titDripping = false }
                    }

                    LabExperimentId.PROJECTILE_MOTION -> {
                        LabActionButton("Fire!", Color(0xFFF97316)) {
                            projShot = ProjectileShot(0f, projVelocity, projAngleDeg, projGravity, true)
                        }
                        LabSlider("Angle (${projAngleDeg.roundToInt()}°)", projAngleDeg, 15f..80f, Modifier.weight(1f)) { projAngleDeg = it }
                        LabSlider("Speed (${projVelocity.roundToInt()}m/s)", projVelocity, 10f..26f, Modifier.weight(1f)) { projVelocity = it }
                    }

                    LabExperimentId.CONCAVE_MIRROR -> {
                        LabActionButton("Beyond C", Color(0xFF0EA5E9)) { mirrorObjXNorm = 0.24f }
                        LabActionButton("At C", Color(0xFF0EA5E9)) { mirrorObjXNorm = 0.48f }
                        LabActionButton("Between F & C", Color(0xFF0EA5E9)) { mirrorObjXNorm = 0.56f }
                        Spacer(Modifier.weight(1f))
                    }

                    LabExperimentId.OSMOSIS_CELL -> {
                        val targetScale = when (osmosisMode) {
                            0 -> 1.28f // Hypotonic -> swells
                            1 -> 1.00f // Isotonic -> normal
                            else -> 0.72f // Hypertonic -> shrinks
                        }
                        cellScale += (targetScale - cellScale) * min(1f, dt * 2.5f)
                    }

                    else -> Unit
                }
            }
        }
    }

    val experimentsForSubject = remember(selectedSubject) {
        LabExperimentId.entries.filter { it.subject == selectedSubject }
    }

    // Full-stage floating smartboard overlay
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(42f)
            .background(Color(0x88020617))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(0.94f)
                .shadow(28.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x660EA5E9))
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0F172A), Color(0xFF0B1325), Color(0xFF09101E))
                    )
                )
                .border(
                    1.5.dp,
                    Brush.verticalGradient(listOf(Color(0x8038BDF8), Color(0x3364748B))),
                    RoundedCornerShape(26.dp)
                )
                .padding(14.dp)
        ) {
            // 1. Top Header Bar (Title + 3 Subject Pills + Close)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScienceLabBlueIcon(28.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Science Lab • Class 9 & 10",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${selectedExperiment.classTag} • ${selectedExperiment.title}",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 3 Subject Tabs: Physics, Chemistry, Biology
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1E293B))
                        .border(1.dp, Color(0x3394A3B8), RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ScienceSubject.entries.forEach { subj ->
                        val active = subj == selectedSubject
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) subj.accent.copy(alpha = 0.24f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (active) subj.accent else Color.Transparent,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    SoundEffects.playClick()
                                    selectedSubject = subj
                                    selectedExperiment = LabExperimentId.entries.first { it.subject == subj }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = subj.label,
                                color = if (active) Color.White else Color(0xFF94A3B8),
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                // Close Button
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B))
                        .border(1.dp, Color(0x44FFFFFF), CircleShape)
                        .clickable {
                            SoundEffects.playClick()
                            onClose()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    CloseCrossIcon(Color.White, 14.dp)
                }
            }

            Spacer(Modifier.height(10.dp))

            // 2. Experiment Selector Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                experimentsForSubject.forEach { exp ->
                    val active = exp == selectedExperiment
                    val subjColor = exp.subject.accent
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) subjColor.copy(alpha = 0.22f) else Color(0xFF162032))
                            .border(
                                1.dp,
                                if (active) subjColor else Color(0x2894A3B8),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                SoundEffects.playClick()
                                selectedExperiment = exp
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(subjColor.copy(alpha = 0.22f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = exp.classTag,
                                color = subjColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = exp.title,
                            color = if (active) Color.White else Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Main 3D Touch Simulation Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF16273F), Color(0xFF0C1628), Color(0xFF070D19))
                        )
                    )
                    .border(1.dp, Color(0x3338BDF8), RoundedCornerShape(20.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedExperiment) {
                            detectTapGestures { tap ->
                                val nx = tap.x / size.width.toFloat()
                                val ny = tap.y / size.height.toFloat()
                                when (selectedExperiment) {
                                    LabExperimentId.SOUND_WAVES_DRUM -> {
                                        if (nx < 0.45f) {
                                            triggerDrumHit(drumHitStrength)
                                        } else if (abs(nx - candle1XNorm) < 0.09f && ny in 0.22f..0.90f) {
                                            candle1Lit = true
                                            SoundEffects.playClick()
                                        } else if (abs(nx - candle2XNorm) < 0.09f && ny in 0.22f..0.90f) {
                                            candle2Lit = true
                                            SoundEffects.playClick()
                                        }
                                    }

                                    LabExperimentId.OHMS_LAW_CIRCUIT -> {
                                        if (nx in 0.42f..0.58f && ny > 0.65f) {
                                            circuitClosed = !circuitClosed
                                            SoundEffects.playClick()
                                        }
                                    }

                                    LabExperimentId.ELECTROLYSIS_WATER -> {
                                        elecOn = !elecOn
                                        SoundEffects.playClick()
                                    }

                                    LabExperimentId.DISPLACEMENT_FE_CUSO4 -> {
                                        nailDipped = !nailDipped
                                        SoundEffects.playClick()
                                    }

                                    LabExperimentId.RUTHERFORD_GOLD_FOIL -> {
                                        for (k in -2..2) {
                                            alphaParticles.add(
                                                AlphaParticle(0.14f, 0.50f + k * 0.06f, 0.58f, 0f, Color(0xFFFACC15))
                                            )
                                        }
                                        SoundEffects.playClick()
                                    }

                                    LabExperimentId.NEURON_REFLEX -> {
                                        impulseProgress = 0f
                                        SoundEffects.playClick()
                                    }

                                    LabExperimentId.CELL_EXPLORER_3D -> {
                                        selectedOrganelle = when {
                                            hypot(nx - 0.50f, ny - 0.48f) < 0.11f -> "Nucleus"
                                            nx < 0.36f && ny < 0.45f -> "Mitochondria"
                                            isPlantCell && nx > 0.60f && ny < 0.48f -> "Chloroplast"
                                            isPlantCell && ny > 0.58f -> "Vacuole"
                                            nx > 0.60f -> "Golgi Apparatus"
                                            else -> if (isPlantCell) "Cell Wall" else "Cell Membrane"
                                        }
                                        SoundEffects.playClick()
                                    }

                                    else -> Unit
                                }
                            }
                        }
                        .pointerInput(selectedExperiment) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val nx = start.x / size.width.toFloat()
                                    val ny = start.y / size.height.toFloat()
                                    when (selectedExperiment) {
                                        LabExperimentId.SOUND_WAVES_DRUM -> {
                                            draggingCandleIdx = when {
                                                abs(nx - candle1XNorm) < 0.08f -> 1
                                                abs(nx - candle2XNorm) < 0.08f -> 2
                                                else -> 0
                                            }
                                        }
                                        LabExperimentId.SIMPLE_PENDULUM -> {
                                            pendDragging = true
                                        }
                                        LabExperimentId.CHEMICAL_BONDING -> {
                                            draggingAtomIdx = bondAtoms.indexOfFirst {
                                                hypot(nx - it.xNorm, ny - it.yNorm) < 0.09f
                                            }
                                        }
                                        LabExperimentId.MAGNETIC_FIELD -> {
                                            val dMag = hypot(nx - magnetCenter.x, ny - magnetCenter.y)
                                            val dComp = hypot(nx - compassCenter.x, ny - compassCenter.y)
                                            draggingMagItem = if (dMag <= dComp) 1 else 2
                                        }
                                        else -> Unit
                                    }
                                },
                                onDragEnd = {
                                    if (selectedExperiment == LabExperimentId.SOUND_WAVES_DRUM && draggingCandleIdx == 0) {
                                        triggerDrumHit(drumHitStrength)
                                    }
                                    draggingCandleIdx = -1
                                    pendDragging = false
                                    draggingMagItem = 0; draggingAtomIdx = -1
                                },
                                onDragCancel = {
                                    draggingCandleIdx = -1
                                    pendDragging = false
                                    draggingMagItem = 0; draggingAtomIdx = -1
                                }
                            ) { change, dragAmount ->
                                change.consume()
                                val nx = (change.position.x / size.width.toFloat()).coerceIn(0.06f, 0.94f)
                                val ny = (change.position.y / size.height.toFloat()).coerceIn(0.08f, 0.92f)
                                when (selectedExperiment) {
                                    LabExperimentId.SOUND_WAVES_DRUM -> {
                                        if (draggingCandleIdx == 1) {
                                            candle1XNorm = nx.coerceIn(0.46f, 0.88f)
                                        } else if (draggingCandleIdx == 2) {
                                            candle2XNorm = nx.coerceIn(0.46f, 0.90f)
                                        } else {
                                            stickAngle = (stickAngle + dragAmount.x * 0.008f).coerceIn(-0.9f, 0.15f)
                                        }
                                    }

                                    LabExperimentId.SIMPLE_PENDULUM -> {
                                        val pivotX = size.width * 0.5f
                                        val pivotY = size.height * 0.16f
                                        val dx = change.position.x - pivotX
                                        val dy = (change.position.y - pivotY).coerceAtLeast(20f)
                                        pendAngle = atan2(dx, dy).coerceIn(-1.15f, 1.15f)
                                        pendVel = 0f
                                    }

                                    LabExperimentId.CONVEX_LENS_OPTICS -> {
                                        objectUNorm = nx.coerceIn(0.08f, 0.47f)
                                    }

                                    LabExperimentId.PRISM_DISPERSION -> {
                                        prismAngleDeg = (prismAngleDeg + dragAmount.x * 0.25f).coerceIn(-25f, 35f)
                                    }

                                    LabExperimentId.MAGNETIC_FIELD -> {
                                        if (draggingMagItem == 1) {
                                            magnetCenter = Offset(nx.coerceIn(0.16f, 0.84f), ny.coerceIn(0.20f, 0.80f))
                                        } else if (draggingMagItem == 2) {
                                            compassCenter = Offset(nx.coerceIn(0.10f, 0.90f), ny.coerceIn(0.14f, 0.86f))
                                        }
                                    }

                                    LabExperimentId.SATURATED_SOLUTION -> {
                                        satStirX = nx.coerceIn(0.36f, 0.64f)
                                        satStirBoost = 1.0f
                                    }

                                    LabExperimentId.CHEMICAL_BONDING -> {
                                        if (draggingAtomIdx in bondAtoms.indices) {
                                            bondAtoms[draggingAtomIdx] = bondAtoms[draggingAtomIdx].copy(
                                                xNorm = nx.coerceIn(0.08f, 0.92f),
                                                yNorm = ny.coerceIn(0.14f, 0.88f)
                                            )
                                        }
                                    }

                                    LabExperimentId.CONCAVE_MIRROR -> {
                                        mirrorObjXNorm = nx.coerceIn(0.10f, 0.74f)
                                    }

                                    LabExperimentId.STATES_OF_MATTER -> {
                                        pistonNormY = ny.coerceIn(0.16f, 0.56f)
                                    }

                                    LabExperimentId.BOYLES_CHARLES_GAS_LAW -> {
                                        gasPistonNormY = ny.coerceIn(0.24f, 0.62f)
                                    }

                                    LabExperimentId.ENZYME_LOCK_AND_KEY -> {
                                        enzymeSubXNorm = nx.coerceIn(0.12f, 0.62f)
                                    }

                                    else -> Unit
                                }
                            }
                        }
                ) {
                    drawLabGrid()

                    when (selectedExperiment) {
                        LabExperimentId.SOUND_WAVES_DRUM -> drawSoundWavesDrum(
                            simTime, drumSquash, stickAngle,
                            candle1Lit, candle2Lit, candle1XNorm, candle2XNorm, wavePulses,
                            drumImg, stickImg, candleImg
                        )
                        LabExperimentId.SIMPLE_PENDULUM -> drawSimplePendulum(
                            pendAngle, pendLengthM, pendGravity
                        )
                        LabExperimentId.CONVEX_LENS_OPTICS -> drawConvexLensOptics(
                            simTime, objectUNorm, focalNorm, candleImg
                        )
                        LabExperimentId.PRISM_DISPERSION -> drawPrismDispersion(
                            prismAngleDeg, prismImg
                        )
                        LabExperimentId.OHMS_LAW_CIRCUIT -> drawOhmsLawCircuit(
                            simTime, circuitClosed, circuitVoltage, circuitResistance
                        )
                        LabExperimentId.MAGNETIC_FIELD -> drawMagneticField(
                            magnetCenter, compassCenter, magnetImg
                        )
                        LabExperimentId.ACID_BASE_PH -> drawAcidBasePh(
                            simTime, currentPh, dropFlash, dropColor, beakerImg
                        )
                        LabExperimentId.ELECTROLYSIS_WATER -> drawElectrolysisWater(
                            simTime, elecOn, elecVoltage, elecProgress
                        )
                        LabExperimentId.DISPLACEMENT_FE_CUSO4 -> drawDisplacementFeCuso4(
                            simTime, nailDipped, reactionProgress, beakerImg
                        )
                        LabExperimentId.RUTHERFORD_GOLD_FOIL -> drawRutherfordGoldFoil(
                            simTime, alphaParticles
                        )
                        LabExperimentId.STATES_OF_MATTER -> drawStatesOfMatter(
                            simTime, matterTempC, pistonNormY, molecules
                        )
                        LabExperimentId.HUMAN_HEART -> drawHumanHeart(
                            simTime, heartBpm, heartImg
                        )
                        LabExperimentId.STOMATA_PHOTOSYNTHESIS -> drawStomataPhotosynthesis(
                            simTime, sunlightPct, co2Pct
                        )
                        LabExperimentId.NEURON_REFLEX -> drawNeuronReflex(
                            simTime, impulseProgress
                        )
                        LabExperimentId.CELL_EXPLORER_3D -> drawCellExplorer3D(
                            simTime, isPlantCell, selectedOrganelle
                        )
                        LabExperimentId.SATURATED_SOLUTION -> {
                            val (sName, sCol, baseLim) = when (satSoluteIdx) {
                                0 -> Triple("NaCl (Table Salt)", Color(0xFFE2E8F0), 36f)
                                1 -> Triple("Sugar (Sucrose)", Color(0xFFFEF08A), 45f)
                                else -> Triple("CuSO₄ (Blue Vitriol)", Color(0xFF0EA5E9), 24f)
                            }
                            val solLimit = baseLim + (satTempC - 25f) * (if (satSoluteIdx == 1) 0.8f else 0.45f)
                            drawSaturatedSolutionLab(simTime, sName, sCol, satAddedGrams, solLimit, satTempC, satBurnerOn, satStirX, satStirBoost, beakerImg, bunsenImg)
                        }
                        LabExperimentId.CHEMICAL_BONDING -> {
                            val (links, _) = computeBondsForAtoms(bondAtoms)
                            drawChemicalBondingLab(simTime, bondAtoms, links)
                        }
                        LabExperimentId.TITRATION_LAB -> drawTitrationLab(simTime, titBaseMl, 25.0f, titDripping)
                        LabExperimentId.PROJECTILE_MOTION -> drawProjectileMotionLab(projAngleDeg, projVelocity, projGravity, projShot)
                        LabExperimentId.CONCAVE_MIRROR -> drawConcaveMirrorLab(simTime, mirrorObjXNorm, candleImg)
                        LabExperimentId.OSMOSIS_CELL -> drawOsmosisCell(
                            simTime, osmosisMode, cellScale
                        )
                        LabExperimentId.NEWTONS_GRAVITY_ORBIT -> drawGravityOrbitLab(simTime, orbitVelKms)
                        LabExperimentId.WAVE_INTERFERENCE -> drawWaveInterferenceLab(simTime, slitSepMm, slitWavelengthNm)
                        LabExperimentId.PHOTOELECTRIC_EFFECT -> drawPhotoelectricEffectLab(simTime, photoFreqThz, photoIntensityPct)
                        LabExperimentId.BOYLES_CHARLES_GAS_LAW -> drawIdealGasLawLab(simTime, gasTempK, gasPistonNormY)
                        LabExperimentId.FLAME_TEST_SPECTROSCOPY -> drawFlameTestSpectroscopy(simTime, flameIonIdx, bunsenImg)
                        LabExperimentId.DANIELL_CELL_GALVANIC -> drawDaniellCellLab(simTime, daniellOn, beakerImg)
                        LabExperimentId.MITOSIS_CELL_DIVISION -> drawMitosisLab(simTime, mitosisPhaseIdx)
                        LabExperimentId.ENZYME_LOCK_AND_KEY -> drawEnzymeLockKeyLab(simTime, enzymeSubXNorm, enzymeTempC)
                        LabExperimentId.DNA_REPLICATION_3D -> drawDnaReplicationLab(simTime, dnaUnzipProgress)
                    }
                }

                // Live Telemetry HUD Badge (Top-Left of Stage)
                val hudText = when (selectedExperiment) {
                    LabExperimentId.SOUND_WAVES_DRUM ->
                        "Strike Force: ${(drumHitStrength * 100).roundToInt()}%  •  Candles Lit: ${(if (candle1Lit) 1 else 0) + (if (candle2Lit) 1 else 0)}/2"
                    LabExperimentId.SIMPLE_PENDULUM -> {
                        val period = 2.0 * PI * sqrt((pendLengthM / pendGravity).toDouble())
                        "L = ${"%.2f".format(pendLengthM)} m  •  g = ${"%.1f".format(pendGravity)} m/s²  •  Period T = ${"%.2f".format(period)} s"
                    }
                    LabExperimentId.CONVEX_LENS_OPTICS -> {
                        val uCm = (0.52f - objectUNorm) * 100f
                        val fCm = focalNorm * 100f
                        val vCm = if (abs(uCm - fCm) < 1.2f) 999f else (uCm * fCm) / (uCm - fCm)
                        val vLabel = if (abs(vCm) > 400f) "∞ (Parallel Rays)" else "${"%.1f".format(vCm)} cm"
                        "f = ${"%.1f".format(fCm)} cm  •  u = -${"%.1f".format(uCm)} cm  •  v = $vLabel"
                    }
                    LabExperimentId.PRISM_DISPERSION ->
                        "Prism Tilt: ${prismAngleDeg.roundToInt()}°  •  Violet bends max (n=1.53), Red min (n=1.51)"
                    LabExperimentId.OHMS_LAW_CIRCUIT -> {
                        val iAmp = if (circuitClosed) circuitVoltage / circuitResistance else 0f
                        "V = ${"%.1f".format(circuitVoltage)} V  •  R = ${"%.1f".format(circuitResistance)} Ω  •  I = ${"%.2f".format(iAmp)} A"
                    }
                    LabExperimentId.MAGNETIC_FIELD ->
                        "Drag 3D Bar Magnet or Compass  •  Field runs N → S externally"
                    LabExperimentId.ACID_BASE_PH -> {
                        val nature = when {
                            currentPh < 6.5f -> "Acidic (Turns Blue Litmus Red)"
                            currentPh > 7.5f -> "Basic / Alkaline (Turns Red Litmus Blue)"
                            else -> "Neutral (pH 7.0)"
                        }
                        "pH = ${"%.1f".format(currentPh)}  •  $nature"
                    }
                    LabExperimentId.ELECTROLYSIS_WATER ->
                        "2H₂O(l) → 2H₂(g) + O₂(g)  •  Cathode H₂ : Anode O₂ = 2 : 1  •  Fill: ${(elecProgress * 100).roundToInt()}%"
                    LabExperimentId.DISPLACEMENT_FE_CUSO4 ->
                        "Fe(s) + CuSO₄(aq) → FeSO₄(aq) + Cu(s)  •  Reaction: ${(reactionProgress * 100).roundToInt()}%"
                    LabExperimentId.RUTHERFORD_GOLD_FOIL ->
                        "99.9% pass straight  •  Few deflect  •  1 in 12,000 rebounds 180° (Dense +ve Nucleus)"
                    LabExperimentId.STATES_OF_MATTER -> {
                        val state = when {
                            matterTempC < 0f -> "SOLID (Ice Lattice)"
                            matterTempC < 100f -> "LIQUID (Flowing)"
                            else -> "GAS (Steam Expansion)"
                        }
                        "Temp: ${matterTempC.roundToInt()}°C  •  State: $state"
                    }
                    LabExperimentId.HUMAN_HEART ->
                        "Heart Rate: ${heartBpm.roundToInt()} BPM  •  Blue = Deoxygenated (RA/RV)  •  Red = Oxygenated (LA/LV)"
                    LabExperimentId.STOMATA_PHOTOSYNTHESIS -> {
                        val porePct = ((sunlightPct * 0.65f + co2Pct * 0.35f) * 100).roundToInt()
                        "6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂  •  Stomata Opening: $porePct%"
                    }
                    LabExperimentId.NEURON_REFLEX ->
                        if (impulseProgress >= 0f) "Action Potential Firing! (~100 m/s along Myelinated Axon)" else "Tap 'Fire Stimulus' or anywhere on Dendrites to trigger Reflex Arc"
                    LabExperimentId.CELL_EXPLORER_3D ->
                        "${if (isPlantCell) "Plant Cell" else "Animal Cell"} • Selected: $selectedOrganelle"
                    LabExperimentId.SATURATED_SOLUTION -> {
                        val baseLim = when (satSoluteIdx) { 0 -> 36f; 1 -> 45f; else -> 24f }
                        val solLimit = baseLim + (satTempC - 25f) * (if (satSoluteIdx == 1) 0.8f else 0.45f)
                        val stateStr = when {
                            satAddedGrams < solLimit * 0.96f -> "UNSATURATED"
                            satAddedGrams <= solLimit * 1.04f -> "SATURATED"
                            else -> "SUPERSATURATED (${(satAddedGrams - solLimit).roundToInt()}g Undissolved)"
                        }
                        "Added: ${satAddedGrams.roundToInt()}g / Limit: ${solLimit.roundToInt()}g @ ${satTempC.roundToInt()}°C  •  $stateStr"
                    }
                    LabExperimentId.CHEMICAL_BONDING -> {
                        val (_, formulaLabel) = computeBondsForAtoms(bondAtoms)
                        formulaLabel
                    }
                    LabExperimentId.TITRATION_LAB ->
                        "25 mL HCl (0.1M) + ${"%.1f".format(titBaseMl)} mL NaOH  •  Endpoint: 25.0 mL"
                    LabExperimentId.PROJECTILE_MOTION -> {
                        val rad = projAngleDeg * (PI / 180.0).toFloat()
                        val maxH = (projVelocity * projVelocity * sin(rad) * sin(rad)) / (2f * projGravity)
                        val range = (projVelocity * projVelocity * sin(2f * rad)) / projGravity
                        "Angle: ${projAngleDeg.roundToInt()}°  •  v₀ = ${projVelocity.roundToInt()} m/s  •  Max H = ${"%.1f".format(maxH)} m  •  Range = ${"%.1f".format(range)} m"
                    }
                    LabExperimentId.CONCAVE_MIRROR ->
                        "Drag Candle along Principal Axis  •  F = Focus, C = Center of Curvature (2F)"
                    LabExperimentId.OSMOSIS_CELL -> when (osmosisMode) {
                        0 -> "Hypotonic Solution: Water enters cell → Cell swells (Endosmosis)"
                        1 -> "Isotonic Solution: Equal water movement → Dynamic Equilibrium"
                        else -> "Hypertonic Solution: Water leaves cell → Cell shrinks (Plasmolysis)"
                    }
                    LabExperimentId.NEWTONS_GRAVITY_ORBIT ->
                        "v = ${"%.1f".format(orbitVelKms)} km/s  •  Circular: 7.9 km/s  •  Escape: 11.2 km/s"
                    LabExperimentId.WAVE_INTERFERENCE ->
                        "Slit d = ${"%.1f".format(slitSepMm)} mm  •  λ = ${slitWavelengthNm.roundToInt()} nm  •  Fringe β = λD/d"
                    LabExperimentId.PHOTOELECTRIC_EFFECT ->
                        "ν = ${photoFreqThz.roundToInt()} THz  •  Threshold ν₀ = 620 THz  •  K.E.max = hν - Φ₀"
                    LabExperimentId.BOYLES_CHARLES_GAS_LAW ->
                        "PV = nRT  •  T = ${gasTempK.roundToInt()} K  •  Drag 3D piston to compress gas"
                    LabExperimentId.FLAME_TEST_SPECTROSCOPY ->
                        "Atomic Emission Spectroscopy: Electrons jump & emit characteristic wavelength"
                    LabExperimentId.DANIELL_CELL_GALVANIC ->
                        "Zn(s) + Cu²⁺(aq) → Zn²⁺(aq) + Cu(s)  •  E°cell = +1.10 V"
                    LabExperimentId.MITOSIS_CELL_DIVISION ->
                        "Mitosis: 1 Diploid (2n) → 2 Identical Daughter Cells (2n)"
                    LabExperimentId.ENZYME_LOCK_AND_KEY ->
                        "Temp: ${enzymeTempC.roundToInt()}°C  •  Optimum ~37°C  •  Denatures ≥ 55°C"
                    LabExperimentId.DNA_REPLICATION_3D ->
                        "Semiconservative Replication: Helicase unzips H-bonds; A=T & G≡C pair"
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xCC0F172A))
                        .border(1.dp, Color(0x4438BDF8), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = hudText,
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (selectedExperiment == LabExperimentId.CELL_EXPLORER_3D) {
                    val info = when (selectedOrganelle) {
                        "Nucleus" -> "Control center storing DNA & regulating cell division."
                        "Mitochondria" -> "Powerhouse of the cell — produces ATP via cellular respiration."
                        "Chloroplast" -> "Contains chlorophyll for Photosynthesis (Only in Plant Cells)."
                        "Vacuole" -> "Large central sap sac maintaining turgor pressure in plants."
                        "Golgi Apparatus" -> "Packages and transports proteins & lipids."
                        "Cell Wall" -> "Rigid cellulose outer layer giving shape & protection (Plants only)."
                        else -> "Selectively permeable lipid bilayer controlling transport."
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xD90F172A))
                            .border(1.dp, Color(0x66A855F7), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "$selectedOrganelle: $info",
                            color = Color(0xFFF3E8FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 4. Bottom Interactive Controls Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF131D31))
                    .border(1.dp, Color(0x2894A3B8), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedExperiment) {
                    LabExperimentId.SOUND_WAVES_DRUM -> {
                        LabActionButton("Hit Drum", Color(0xFF0EA5E9)) { triggerDrumHit(drumHitStrength) }
                        LabActionButton("Relight Candles", Color(0xFFF59E0B)) {
                            candle1Lit = true; candle2Lit = true
                        }
                        LabSlider("Strike Force", drumHitStrength, 0.25f..1.0f, Modifier.weight(1f)) {
                            drumHitStrength = it
                        }
                    }

                    LabExperimentId.SIMPLE_PENDULUM -> {
                        LabSlider("Length (${"%.1f".format(pendLengthM)}m)", pendLengthM, 0.5f..2.5f, Modifier.weight(1f)) {
                            pendLengthM = it
                        }
                        LabActionButton("Earth", if (pendGravity == 9.8f) Color(0xFF0EA5E9) else Color(0xFF334155)) { pendGravity = 9.8f }
                        LabActionButton("Moon", if (pendGravity == 1.62f) Color(0xFF0EA5E9) else Color(0xFF334155)) { pendGravity = 1.62f }
                        LabActionButton("Jupiter", if (pendGravity == 24.8f) Color(0xFF0EA5E9) else Color(0xFF334155)) { pendGravity = 24.8f }
                    }

                    LabExperimentId.CONVEX_LENS_OPTICS -> {
                        LabSlider("Focal Length", focalNorm, 0.08f..0.22f, Modifier.weight(1f)) { focalNorm = it }
                        LabActionButton("Beyond 2F", Color(0xFF0EA5E9)) { objectUNorm = 0.16f }
                        LabActionButton("At 2F", Color(0xFF0EA5E9)) { objectUNorm = (0.52f - 2f * focalNorm).coerceIn(0.08f, 0.47f) }
                        LabActionButton("Inside F", Color(0xFFA855F7)) { objectUNorm = (0.52f - 0.6f * focalNorm).coerceIn(0.08f, 0.47f) }
                    }

                    LabExperimentId.PRISM_DISPERSION -> {
                        LabSlider("Prism Tilt (${prismAngleDeg.roundToInt()}°)", prismAngleDeg, -25f..35f, Modifier.weight(1f)) {
                            prismAngleDeg = it
                        }
                        LabActionButton("Reset Angle", Color(0xFF0EA5E9)) { prismAngleDeg = 12f }
                    }

                    LabExperimentId.OHMS_LAW_CIRCUIT -> {
                        LabActionButton(
                            if (circuitClosed) "Switch: ON" else "Switch: OFF",
                            if (circuitClosed) Color(0xFF10B981) else Color(0xFFEF4444)
                        ) { circuitClosed = !circuitClosed }
                        LabSlider("Voltage (${"%.1f".format(circuitVoltage)}V)", circuitVoltage, 1.5f..24f, Modifier.weight(1f)) {
                            circuitVoltage = it
                        }
                        LabSlider("Resistance (${"%.1f".format(circuitResistance)}Ω)", circuitResistance, 2f..20f, Modifier.weight(1f)) {
                            circuitResistance = it
                        }
                    }

                    LabExperimentId.MAGNETIC_FIELD -> {
                        Text(
                            text = "Tip: Touch & drag the 3D Bar Magnet or Magnetic Compass anywhere on the lab stage.",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        LabActionButton("Reset", Color(0xFF0EA5E9)) {
                            magnetCenter = Offset(0.36f, 0.50f)
                            compassCenter = Offset(0.70f, 0.44f)
                        }
                    }

                    LabExperimentId.ACID_BASE_PH -> {
                        LabActionButton("+ Acid (HCl)", Color(0xFFEF4444)) {
                            currentPh = (currentPh - 1.3f).coerceAtLeast(1.0f)
                            dropColor = Color(0xFFEF4444); dropFlash = 1f
                        }
                        LabActionButton("+ Water (H₂O)", Color(0xFF10B981)) {
                            currentPh += (7.0f - currentPh) * 0.45f
                            dropColor = Color(0xFF38BDF8); dropFlash = 1f
                        }
                        LabActionButton("+ Base (NaOH)", Color(0xFF6366F1)) {
                            currentPh = (currentPh + 1.3f).coerceAtMost(14.0f)
                            dropColor = Color(0xFF8B5CF6); dropFlash = 1f
                        }
                        Spacer(Modifier.weight(1f))
                    }

                    LabExperimentId.ELECTROLYSIS_WATER -> {
                        LabActionButton(
                            if (elecOn) "Battery: ON" else "Battery: OFF",
                            if (elecOn) Color(0xFF10B981) else Color(0xFFEF4444)
                        ) { elecOn = !elecOn }
                        LabSlider("Voltage (${"%.0f".format(elecVoltage)}V)", elecVoltage, 3f..18f, Modifier.weight(1f)) {
                            elecVoltage = it
                        }
                        LabActionButton("Reset Tubes", Color(0xFF0EA5E9)) { elecProgress = 0.05f }
                    }

                    LabExperimentId.DISPLACEMENT_FE_CUSO4 -> {
                        LabActionButton(
                            if (nailDipped) "Remove Iron Nail" else "Dip Iron Nail",
                            Color(0xFF10B981)
                        ) { nailDipped = !nailDipped }
                        LabSlider("Reaction Progress", reactionProgress, 0f..1f, Modifier.weight(1f)) {
                            reactionProgress = it
                        }
                        LabActionButton("Reset", Color(0xFF334155)) { reactionProgress = 0f; nailDipped = true }
                    }

                    LabExperimentId.RUTHERFORD_GOLD_FOIL -> {
                        LabSlider("Beam Rate", alphaRate, 0.3f..2.5f, Modifier.weight(1f)) { alphaRate = it }
                        LabActionButton("Fire Burst", Color(0xFFF59E0B)) {
                            for (k in -3..3) {
                                alphaParticles.add(AlphaParticle(0.14f, 0.50f + k * 0.045f, 0.58f, 0f, Color(0xFFFACC15)))
                            }
                        }
                    }

                    LabExperimentId.STATES_OF_MATTER -> {
                        LabSlider("Temperature (${matterTempC.roundToInt()}°C)", matterTempC, -30f..150f, Modifier.weight(1f)) {
                            matterTempC = it
                        }
                        LabActionButton("Solid (-15°C)", Color(0xFF38BDF8)) { matterTempC = -15f }
                        LabActionButton("Liquid (35°C)", Color(0xFF0EA5E9)) { matterTempC = 35f }
                        LabActionButton("Gas (130°C)", Color(0xFFF97316)) { matterTempC = 130f }
                    }

                    LabExperimentId.HUMAN_HEART -> {
                        LabSlider("Heart Rate (${heartBpm.roundToInt()} BPM)", heartBpm, 55f..175f, Modifier.weight(1f)) {
                            heartBpm = it
                        }
                        LabActionButton("Rest (72)", Color(0xFF10B981)) { heartBpm = 72f }
                        LabActionButton("Sprint (155)", Color(0xFFEF4444)) { heartBpm = 155f }
                    }

                    LabExperimentId.STOMATA_PHOTOSYNTHESIS -> {
                        LabSlider("Sunlight", sunlightPct, 0f..1f, Modifier.weight(1f)) { sunlightPct = it }
                        LabSlider("CO₂ Level", co2Pct, 0f..1f, Modifier.weight(1f)) { co2Pct = it }
                    }

                    LabExperimentId.NEURON_REFLEX -> {
                        LabActionButton("Fire Hot Stimulus", Color(0xFFEF4444)) {
                            impulseProgress = 0f
                        }
                        Text(
                            text = "Watch electrical impulse jump across Myelin Sheath nodes (Saltatory Conduction).",
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    LabExperimentId.CELL_EXPLORER_3D -> {
                        LabActionButton("Plant Cell", if (isPlantCell) Color(0xFF10B981) else Color(0xFF334155)) {
                            isPlantCell = true
                        }
                        LabActionButton("Animal Cell", if (!isPlantCell) Color(0xFFA855F7) else Color(0xFF334155)) {
                            isPlantCell = false
                            if (selectedOrganelle == "Chloroplast" || selectedOrganelle == "Cell Wall") {
                                selectedOrganelle = "Nucleus"
                            }
                        }
                        Spacer(Modifier.weight(1f))
                    }

                    LabExperimentId.OSMOSIS_CELL -> {
                        LabActionButton("Hypotonic (Swells)", if (osmosisMode == 0) Color(0xFF0EA5E9) else Color(0xFF334155)) { osmosisMode = 0 }
                        LabActionButton("Isotonic (Equal)", if (osmosisMode == 1) Color(0xFF10B981) else Color(0xFF334155)) { osmosisMode = 1 }
                        LabActionButton("Hypertonic (Shrinks)", if (osmosisMode == 2) Color(0xFFF97316) else Color(0xFF334155)) { osmosisMode = 2 }
                        Spacer(Modifier.weight(1f))
                    }

                    LabExperimentId.NEWTONS_GRAVITY_ORBIT -> {
                        LabSlider("Velocity (${"%.1f".format(orbitVelKms)} km/s)", orbitVelKms, 6.5f..12.2f, Modifier.weight(1f)) { orbitVelKms = it }
                        LabActionButton("Circular", Color(0xFF0EA5E9)) { orbitVelKms = 7.9f }
                        LabActionButton("Elliptical", Color(0xFFA855F7)) { orbitVelKms = 9.6f }
                        LabActionButton("Escape", Color(0xFFF97316)) { orbitVelKms = 11.4f }
                    }

                    LabExperimentId.WAVE_INTERFERENCE -> {
                        LabSlider("Slit d (${"%.1f".format(slitSepMm)}mm)", slitSepMm, 0.5f..2.5f, Modifier.weight(1f)) { slitSepMm = it }
                        LabSlider("λ (${slitWavelengthNm.roundToInt()}nm)", slitWavelengthNm, 400f..700f, Modifier.weight(1f)) { slitWavelengthNm = it }
                    }

                    LabExperimentId.PHOTOELECTRIC_EFFECT -> {
                        LabSlider("Freq (${photoFreqThz.roundToInt()} THz)", photoFreqThz, 450f..1100f, Modifier.weight(1f)) { photoFreqThz = it }
                        LabSlider("Intensity", photoIntensityPct, 0.1f..1.0f, Modifier.weight(1f)) { photoIntensityPct = it }
                    }

                    LabExperimentId.BOYLES_CHARLES_GAS_LAW -> {
                        LabSlider("Temp (${gasTempK.roundToInt()} K)", gasTempK, 200f..550f, Modifier.weight(1f)) { gasTempK = it }
                        LabActionButton("Cool (220K)", Color(0xFF38BDF8)) { gasTempK = 220f }
                        LabActionButton("Heat (500K)", Color(0xFFEF4444)) { gasTempK = 500f }
                    }

                    LabExperimentId.FLAME_TEST_SPECTROSCOPY -> {
                        LabActionButton("Na⁺", if (flameIonIdx == 0) Color(0xFFEAB308) else Color(0xFF334155)) { flameIonIdx = 0 }
                        LabActionButton("K⁺", if (flameIonIdx == 1) Color(0xFFA855F7) else Color(0xFF334155)) { flameIonIdx = 1 }
                        LabActionButton("Cu²⁺", if (flameIonIdx == 2) Color(0xFF10B981) else Color(0xFF334155)) { flameIonIdx = 2 }
                        LabActionButton("Ca²⁺", if (flameIonIdx == 3) Color(0xFFF97316) else Color(0xFF334155)) { flameIonIdx = 3 }
                        LabActionButton("Ba²⁺", if (flameIonIdx == 4) Color(0xFF84CC16) else Color(0xFF334155)) { flameIonIdx = 4 }
                        LabActionButton("Li⁺", if (flameIonIdx == 5) Color(0xFFEF4444) else Color(0xFF334155)) { flameIonIdx = 5 }
                        Spacer(Modifier.weight(1f))
                    }

                    LabExperimentId.DANIELL_CELL_GALVANIC -> {
                        LabActionButton(if (daniellOn) "Circuit: ON" else "Circuit: OFF", if (daniellOn) Color(0xFF10B981) else Color(0xFFEF4444)) {
                            daniellOn = !daniellOn
                        }
                        Spacer(Modifier.weight(1f))
                    }

                    LabExperimentId.MITOSIS_CELL_DIVISION -> {
                        LabActionButton("Prophase", if (mitosisPhaseIdx == 0) Color(0xFFA855F7) else Color(0xFF334155)) { mitosisPhaseIdx = 0 }
                        LabActionButton("Metaphase", if (mitosisPhaseIdx == 1) Color(0xFFA855F7) else Color(0xFF334155)) { mitosisPhaseIdx = 1 }
                        LabActionButton("Anaphase", if (mitosisPhaseIdx == 2) Color(0xFFA855F7) else Color(0xFF334155)) { mitosisPhaseIdx = 2 }
                        LabActionButton("Telophase", if (mitosisPhaseIdx == 3) Color(0xFFA855F7) else Color(0xFF334155)) { mitosisPhaseIdx = 3 }
                        Spacer(Modifier.weight(1f))
                    }

                    LabExperimentId.ENZYME_LOCK_AND_KEY -> {
                        LabSlider("Temp (${enzymeTempC.roundToInt()}°C)", enzymeTempC, 15f..75f, Modifier.weight(1f)) { enzymeTempC = it }
                        LabActionButton("37°C Optimum", Color(0xFF10B981)) { enzymeTempC = 37f }
                        LabActionButton("Bind Substrate", Color(0xFF0EA5E9)) { enzymeSubXNorm = 0.50f }
                    }

                    LabExperimentId.DNA_REPLICATION_3D -> {
                        LabSlider("Helicase Unzip (${(dnaUnzipProgress * 100).roundToInt()}%)", dnaUnzipProgress, 0f..1f, Modifier.weight(1f)) {
                            dnaUnzipProgress = it
                        }
                        LabActionButton("Reset Helix", Color(0xFF334155)) { dnaUnzipProgress = 0f }
                    }
                }
            }
        }
    }
}

@Composable
private fun LabActionButton(
    text: String,
    bgColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable {
                SoundEffects.playClick()
                onClick()
            }
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun LabSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = Color(0xFFE2E8F0),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFF38BDF8),
                activeTrackColor = Color(0xFF0EA5E9),
                inactiveTrackColor = Color(0xFF334155)
            )
        )
    }
}

// =========================================================================
// 3D-SHADED EXPERIMENT RENDERERS
// =========================================================================

private fun DrawScope.drawLabGrid() {
    val step = 42f
    var x = step
    while (x < size.width) {
        drawLine(Color(0x1238BDF8), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(Color(0x1238BDF8), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.draw3DCandle(
    cx: Float,
    baseY: Float,
    h: Float,
    lit: Boolean,
    time: Float,
    waveDistortion: Float,
    candleImg: ImageBitmap
) {
    // 327x512 studio candle sprite (visible wax starts at y=0.244, wick tip at x=0.572, y=0.305)
    val dstH = (h / 0.756f).roundToInt().coerceAtLeast(48)
    val dstW = (dstH * (327f / 512f)).roundToInt().coerceAtLeast(30)
    val dstLeft = (cx - dstW * 0.572f).roundToInt()
    val dstTop = (baseY - dstH).roundToInt()

    // Soft studio contact shadow on table
    drawOval(
        color = Color(0x88000000),
        topLeft = Offset(cx - dstW * 0.42f, baseY - 8f),
        size = Size(dstW * 0.84f, 16f)
    )

    drawImage(
        image = candleImg,
        dstOffset = IntOffset(dstLeft, dstTop),
        dstSize = IntSize(dstW, dstH)
    )

    val wickX = dstLeft + dstW * 0.572f
    val wickY = dstTop + dstH * 0.305f
    val w = dstW * 0.52f

    if (lit) {
        val bend = sin(time * 15f + cx) * 3.8f + waveDistortion * 18f
        val flameH = h * (0.42f - waveDistortion * 0.12f).coerceAtLeast(0.22f)
        val flameCenter = Offset(wickX + bend * 0.6f, wickY - flameH * 0.52f)

        // Warm ambient light halo illuminating wax top & surrounding air
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x66FBBF24), Color(0x28F97316), Color.Transparent),
                center = flameCenter,
                radius = h * 0.62f
            ),
            radius = h * 0.62f,
            center = flameCenter
        )

        // Outer amber-orange teardrop flame
        val outerFlame = Path().apply {
            moveTo(wickX, wickY + 4f)
            quadraticBezierTo(wickX - w * 0.46f, wickY - flameH * 0.38f, wickX + bend, wickY - flameH)
            quadraticBezierTo(wickX + w * 0.46f, wickY - flameH * 0.38f, wickX, wickY + 4f)
            close()
        }
        drawPath(
            outerFlame,
            Brush.verticalGradient(
                listOf(Color(0xFFFEF08A), Color(0xFFFB923C), Color(0xCCEA580C)),
                startY = wickY - flameH,
                endY = wickY + 4f
            )
        )

        // Inner incandescent white-yellow core
        val innerFlame = Path().apply {
            moveTo(wickX, wickY)
            quadraticBezierTo(wickX - w * 0.22f, wickY - flameH * 0.28f, wickX + bend * 0.72f, wickY - flameH * 0.64f)
            quadraticBezierTo(wickX + w * 0.22f, wickY - flameH * 0.28f, wickX, wickY)
            close()
        }
        drawPath(
            innerFlame,
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFEF9C3)))
        )

        // Realistic blue-violet combustion base at the wick
        drawOval(
            color = Color(0xBB3B82F6),
            topLeft = Offset(wickX - w * 0.14f, wickY - 4f),
            size = Size(w * 0.28f, 10f)
        )
        drawCircle(Color(0xFFFFEDD5), 3.2f, Offset(wickX, wickY))
    } else {
        // Fading ember + curling smoke wisps + subtle tap-to-relight ring on wick
        drawCircle(Color(0x99FB923C), 2.8f, Offset(wickX, wickY))
        for (s in 0..5) {
            val phase = ((time * 26f + s * 13f) % 58f) / 58f
            val sy = wickY - 6f - phase * 62f
            val sx = wickX + sin(time * 3.6f + s * 1.1f) * (5f + phase * 8f)
            drawCircle(
                color = Color(0xFFCBD5E1).copy(alpha = (1f - phase) * 0.34f),
                radius = 4.5f + phase * 7.5f,
                center = Offset(sx, sy)
            )
        }
        val pulse = 0.45f + 0.35f * sin(time * 4f)
        drawCircle(
            color = Color(0xFFFBBF24).copy(alpha = pulse),
            radius = 15f,
            center = Offset(wickX, wickY),
            style = Stroke(width = 2f)
        )
    }
}

private fun DrawScope.drawSoundWavesDrum(
    time: Float,
    squash: Float,
    stickAngle: Float,
    c1Lit: Boolean,
    c2Lit: Boolean,
    c1XNorm: Float,
    c2XNorm: Float,
    pulses: List<SoundWavePulse>,
    drumImg: ImageBitmap,
    stickImg: ImageBitmap,
    candleImg: ImageBitmap
) {
    val w = size.width
    val h = size.height
    val floorY = h * 0.84f
    // Table surface
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A))),
        topLeft = Offset(0f, floorY),
        size = Size(w, h - floorY)
    )

    // 3D Studio Drum
    val drumCx = w * 0.22f
    val drumSize = (h * 0.56f).roundToInt().coerceAtLeast(80)
    val drumW = (drumSize * (1f - squash * 0.055f)).roundToInt()
    val drumH = (drumSize * (1f + squash * 0.045f)).roundToInt()
    val drumLeft = (drumCx - drumW * 0.50f).roundToInt()
    val drumTop = (floorY - drumH * 0.94f).roundToInt()
    val drumCy = drumTop + drumH * 0.48f

    // Shadow under drum
    drawOval(
        color = Color(0x88000000),
        topLeft = Offset(drumCx - drumW * 0.44f, floorY - 12f),
        size = Size(drumW * 0.88f, 24f)
    )
    drawImage(
        image = drumImg,
        dstOffset = IntOffset(drumLeft, drumTop),
        dstSize = IntSize(drumW, drumH)
    )

    if (squash > 0.04f) {
        drawOval(
            color = Color(0xFF38BDF8).copy(alpha = squash * 0.75f),
            topLeft = Offset(drumCx + drumW * 0.08f, drumCy - drumH * 0.24f),
            size = Size(drumW * 0.20f, drumH * 0.48f),
            style = Stroke(width = 3.5f)
        )
    }

    // 3D Studio Drumstick (mallet head at bottom-left of 420x420 sprite, handle top-right)
    val stickSize = (h * 0.38f).roundToInt().coerceAtLeast(60)
    val stickLeft = (drumLeft + drumW * 0.68f).roundToInt()
    val stickTop = (drumTop + drumH * 0.06f).roundToInt()
    val stickPivot = Offset(stickLeft + stickSize * 0.82f, stickTop + stickSize * 0.22f)
    rotate(degrees = stickAngle * 52f, pivot = stickPivot) {
        drawImage(
            image = stickImg,
            dstOffset = IntOffset(stickLeft, stickTop),
            dstSize = IntSize(stickSize, stickSize)
        )
    }

    // Longitudinal Sound Wave Pulses (Arcs + Air Compression Particles)
    var maxDistortion = 0f
    for (p in pulses) {
        val frontX = w * (0.34f + p.progress * 0.62f)
        val alpha = (1f - p.progress / 1.15f).coerceIn(0f, 1f) * p.strength
        for (ring in 0..2) {
            val rx = frontX - ring * 22f
            if (rx > drumCx + drumW * 0.35f) {
                drawArc(
                    color = Color(0xFF38BDF8).copy(alpha = alpha * (1f - ring * 0.28f)),
                    startAngle = -52f,
                    sweepAngle = 104f,
                    useCenter = false,
                    topLeft = Offset(rx - 80f, drumCy - 110f),
                    size = Size(130f, 220f),
                    style = Stroke(width = 5f - ring * 1.1f, cap = StrokeCap.Round)
                )
            }
        }
        maxDistortion = max(maxDistortion, alpha)
    }

    // Two 3D Studio Candles
    draw3DCandle(w * c1XNorm, floorY, h * 0.34f, c1Lit, time, maxDistortion, candleImg)
    draw3DCandle(w * c2XNorm, floorY, h * 0.30f, c2Lit, time, maxDistortion * 0.7f, candleImg)
}

private fun DrawScope.drawSimplePendulum(angle: Float, lengthM: Float, gravity: Float) {
    val w = size.width
    val h = size.height
    val pivot = Offset(w * 0.5f, h * 0.14f)
    // Metallic clamp stand
    drawRoundRect(Color(0xFF475569), Offset(w * 0.35f, h * 0.10f), Size(w * 0.30f, 14f), CornerRadius(7f))
    drawCircle(Color(0xFF94A3B8), 9f, pivot)

    // Protractor arc
    drawArc(
        color = Color(0x4438BDF8),
        startAngle = 25f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = Offset(pivot.x - 80f, pivot.y - 80f),
        size = Size(160f, 160f),
        style = Stroke(width = 2.5f)
    )
    drawLine(
        Color(0x4494A3B8),
        pivot,
        Offset(pivot.x, h * 0.85f),
        strokeWidth = 2f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
    )

    val ropePx = h * (0.28f + (lengthM / 2.5f) * 0.38f)
    val bob = Offset(pivot.x + sin(angle) * ropePx, pivot.y + cos(angle) * ropePx)

    // Rope
    drawLine(Color(0xFFE2E8F0), pivot, bob, strokeWidth = 4f, cap = StrokeCap.Round)

    // 3D Shaded Brass Bob
    val r = 28f
    drawCircle(Color(0x44000000), r * 1.05f, Offset(bob.x + 6f, bob.y + 8f))
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFEF08A), Color(0xFFF59E0B), Color(0xFF78350F)),
            center = Offset(bob.x - r * 0.3f, bob.y - r * 0.3f),
            radius = r * 1.4f
        ),
        radius = r,
        center = bob
    )
    // Gravity vector arrow
    val gLen = (gravity / 25f) * 44f + 16f
    drawLine(Color(0xFF38BDF8), bob, Offset(bob.x, bob.y + gLen), strokeWidth = 3.5f, cap = StrokeCap.Round)
}

private fun DrawScope.drawConvexLensOptics(time: Float, objUNorm: Float, focalNorm: Float, candleImg: ImageBitmap) {
    val w = size.width
    val h = size.height
    val axisY = h * 0.54f
    val lensX = w * 0.52f
    val fPx = w * focalNorm

    // Principal Axis
    drawLine(Color(0x8894A3B8), Offset(w * 0.04f, axisY), Offset(w * 0.96f, axisY), strokeWidth = 2.5f)

    // F and 2F markers
    listOf(-2f to "2F₁", -1f to "F₁", 1f to "F₂", 2f to "2F₂").forEach { (m, _) ->
        val mx = lensX + m * fPx
        if (mx in w * 0.04f..w * 0.96f) {
            drawCircle(Color(0xFF38BDF8), 5.5f, Offset(mx, axisY))
        }
    }

    // 3D Glass Convex Lens
    val lensH = h * 0.58f
    val lensW = 46f
    val lensPath = Path().apply {
        moveTo(lensX, axisY - lensH * 0.5f)
        quadraticBezierTo(lensX + lensW, axisY, lensX, axisY + lensH * 0.5f)
        quadraticBezierTo(lensX - lensW, axisY, lensX, axisY - lensH * 0.5f)
        close()
    }
    drawPath(lensPath, Brush.horizontalGradient(listOf(Color(0x6638BDF8), Color(0x99BAE6FD), Color(0x660284C7))))
    drawPath(lensPath, Color(0xFF7DD3FC), style = Stroke(width = 3f))

    // Object Candle
    val objX = w * objUNorm
    val objH = h * 0.22f
    val objTop = Offset(objX, axisY - objH)
    draw3DCandle(objX, axisY, objH, true, time, 0f, candleImg)

    // Thin lens formula: 1/v = 1/f - 1/u (with u > 0 left of lens)
    val u = lensX - objX
    val v = if (abs(u - fPx) < 4f) 3000f else (u * fPx) / (u - fPx)
    val imgX = lensX + v
    val m = -v / u
    val imgTopY = axisY - objH * m

    // Ray 1: Parallel -> through F2
    drawLine(Color(0xFFFACC15), objTop, Offset(lensX, objTop.y), strokeWidth = 3f)
    val f2X = lensX + fPx
    val slope1 = (axisY - objTop.y) / (f2X - lensX)
    val endX1 = if (v > 0f) min(w * 0.96f, imgX + 40f) else w * 0.94f
    drawLine(Color(0xFFFACC15), Offset(lensX, objTop.y), Offset(endX1, objTop.y + slope1 * (endX1 - lensX)), strokeWidth = 3f)

    // Ray 2: Optical center (undeviated)
    val slope2 = (axisY - objTop.y) / (lensX - objX)
    drawLine(Color(0xFF34D399), objTop, Offset(endX1, objTop.y + slope2 * (endX1 - objX)), strokeWidth = 3f)

    // Virtual backward extensions if v < 0
    if (v < 0f && imgX > w * 0.04f) {
        drawLine(
            Color(0xAAFB923C),
            Offset(lensX, objTop.y),
            Offset(imgX, imgTopY),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )
        drawLine(
            Color(0xAA34D399),
            objTop,
            Offset(imgX, imgTopY),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        )
    }

    // Formed Image Arrow
    if (imgX in w * 0.04f..w * 0.96f && abs(imgTopY - axisY) < h * 0.45f) {
        val imgColor = if (v > 0f) Color(0xFFF43F5E) else Color(0xFFC084FC)
        drawLine(imgColor, Offset(imgX, axisY), Offset(imgX, imgTopY), strokeWidth = 6f, cap = StrokeCap.Round)
        drawCircle(imgColor, 8f, Offset(imgX, imgTopY))
    }
}

private fun DrawScope.drawPrismDispersion(tiltDeg: Float, prismImg: ImageBitmap) {
    val w = size.width
    val h = size.height
    val cx = w * 0.44f
    val cy = h * 0.52f
    val r = h * 0.30f
    val rad = tiltDeg * (PI / 180.0).toFloat()

    fun rot(dx: Float, dy: Float): Offset {
        return Offset(cx + dx * cos(rad) - dy * sin(rad), cy + dx * sin(rad) + dy * cos(rad))
    }

    val pTop = rot(0f, -r)
    val pLeft = rot(-r * 0.92f, r * 0.72f)
    val pRight = rot(r * 0.92f, r * 0.72f)

    val prism = Path().apply {
        moveTo(pTop.x, pTop.y); lineTo(pRight.x, pRight.y); lineTo(pLeft.x, pLeft.y); close()
    }
    val pSize = (r * 2.1f).roundToInt().coerceAtLeast(60)
    rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
        drawImage(
            image = prismImg,
            dstOffset = IntOffset((cx - pSize * 0.5f).roundToInt(), (cy - pSize * 0.52f).roundToInt()),
            dstSize = IntSize(pSize, pSize)
        )
    }
    drawPath(prism, Color(0x55BAE6FD), style = Stroke(width = 2.5f, join = StrokeJoin.Round))

    // Incident White Light Beam
    val hitLeft = Offset((pTop.x + pLeft.x) * 0.5f, (pTop.y + pLeft.y) * 0.5f)
    drawLine(Color.White, Offset(w * 0.06f, hitLeft.y + 42f), hitLeft, strokeWidth = 7f, cap = StrokeCap.Round)

    // VIBGYOR Dispersion
    val spectrum = listOf(
        Color(0xFFEF4444), // Red (top)
        Color(0xFFF97316),
        Color(0xFFFACC15),
        Color(0xFF22C55E),
        Color(0xFF0EA5E9),
        Color(0xFF6366F1),
        Color(0xFFA855F7)  // Violet (bottom)
    )
    val hitRight = Offset((pTop.x + pRight.x) * 0.52f, (pTop.y + pRight.y) * 0.52f)
    val shift = tiltDeg * 1.4f
    spectrum.forEachIndexed { idx, col ->
        val exitY = hitRight.y + (idx - 3) * 7f
        val endY = exitY + (idx - 1) * 24f + shift
        drawLine(col.copy(alpha = 0.7f), hitLeft, Offset(hitRight.x, exitY), strokeWidth = 4f)
        drawLine(col, Offset(hitRight.x, exitY), Offset(w * 0.94f, endY), strokeWidth = 7f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawOhmsLawCircuit(time: Float, closed: Boolean, voltage: Float, resistance: Float) {
    val w = size.width
    val h = size.height
    val left = w * 0.20f
    val right = w * 0.80f
    val top = h * 0.24f
    val bottom = h * 0.76f
    val current = if (closed) voltage / resistance else 0f

    // Circuit loop wire
    drawRoundRect(
        color = Color(0xFFD97706),
        topLeft = Offset(left, top),
        size = Size(right - left, bottom - top),
        cornerRadius = CornerRadius(24f),
        style = Stroke(width = 8f)
    )

    // Animated electrons along loop
    if (closed && current > 0.05f) {
        val perimeter = 2f * ((right - left) + (bottom - top))
        val speed = current * 45f
        for (e in 0 until 20) {
            val d = ((e * (perimeter / 20f)) + time * speed) % perimeter
            val pos = when {
                d < (right - left) -> Offset(left + d, top)
                d < (right - left) + (bottom - top) -> Offset(right, top + (d - (right - left)))
                d < 2f * (right - left) + (bottom - top) -> Offset(right - (d - (right - left) - (bottom - top)), bottom)
                else -> Offset(left, bottom - (d - 2f * (right - left) - (bottom - top)))
            }
            drawCircle(Color(0xFF38BDF8), 6.5f, pos)
        }
    }

    // 3D Battery Pack (Left)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1E3A8A))),
        topLeft = Offset(left - 24f, h * 0.38f),
        size = Size(48f, h * 0.24f),
        cornerRadius = CornerRadius(10f)
    )
    drawCircle(Color(0xFFEF4444), 7f, Offset(left, h * 0.42f))

    // Glowing 3D Bulb (Top Center)
    val bulbCenter = Offset(w * 0.50f, top)
    val glowAlpha = (current / 5f).coerceIn(0f, 1f)
    if (glowAlpha > 0.02f) {
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = glowAlpha), Color.Transparent)),
            radius = 90f * glowAlpha + 35f,
            center = bulbCenter
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                if (glowAlpha > 0.1f) Color(0xFFFEF08A) else Color(0xFF94A3B8),
                Color(0xFF475569)
            )
        ),
        radius = 30f,
        center = bulbCenter
    )

    // Switch (Bottom Center)
    drawRect(Color(0xFF0F172A), Offset(w * 0.43f, bottom - 18f), Size(w * 0.14f, 36f))
    drawCircle(Color(0xFF94A3B8), 8f, Offset(w * 0.44f, bottom))
    drawCircle(Color(0xFF94A3B8), 8f, Offset(w * 0.56f, bottom))
    val switchEnd = if (closed) Offset(w * 0.56f, bottom) else Offset(w * 0.53f, bottom - 34f)
    drawLine(Color(0xFF38BDF8), Offset(w * 0.44f, bottom), switchEnd, strokeWidth = 6f, cap = StrokeCap.Round)
}

private fun DrawScope.drawMagneticField(magNorm: Offset, compNorm: Offset, magnetImg: ImageBitmap) {
    val w = size.width
    val h = size.height
    val mx = w * magNorm.x
    val my = h * magNorm.y
    val mw = w * 0.22f
    val mh = h * 0.11f

    // Curved Magnetic Field Lines (N -> S)
    val nPole = Offset(mx - mw * 0.42f, my)
    val sPole = Offset(mx + mw * 0.42f, my)
    listOf(70f, 130f, 195f).forEach { arch ->
        val topArc = Path().apply {
            moveTo(nPole.x, nPole.y - mh * 0.2f)
            cubicTo(nPole.x + arch * 0.4f, my - arch, sPole.x - arch * 0.4f, my - arch, sPole.x, sPole.y - mh * 0.2f)
        }
        val botArc = Path().apply {
            moveTo(nPole.x, nPole.y + mh * 0.2f)
            cubicTo(nPole.x + arch * 0.4f, my + arch, sPole.x - arch * 0.4f, my + arch, sPole.x, sPole.y + mh * 0.2f)
        }
        drawPath(topArc, Color(0x6638BDF8), style = Stroke(width = 2.8f))
        drawPath(botArc, Color(0x6638BDF8), style = Stroke(width = 2.8f))
    }

    // Studio 3D Bar Magnet (560x342 sprite: Red N left, Blue S right -> flip or align poles)
    val magDstW = (mw * 1.15f).roundToInt().coerceAtLeast(80)
    val magDstH = (magDstW * (342f / 560f)).roundToInt().coerceAtLeast(48)
    drawImage(
        image = magnetImg,
        dstOffset = IntOffset((mx - magDstW * 0.5f).roundToInt(), (my - magDstH * 0.5f).roundToInt()),
        dstSize = IntSize(magDstW, magDstH)
    )

    // Draggable 3D Compass aligned with Magnetic Dipole Vector
    val cx = w * compNorm.x
    val cy = h * compNorm.y
    val dxN = cx - nPole.x; val dyN = cy - nPole.y
    val rN = hypot(dxN, dyN).coerceAtLeast(18f)
    val dxS = cx - sPole.x; val dyS = cy - sPole.y
    val rS = hypot(dxS, dyS).coerceAtLeast(18f)
    val bx = (dxN / (rN * rN * rN)) - (dxS / (rS * rS * rS))
    val by = (dyN / (rN * rN * rN)) - (dyS / (rS * rS * rS))
    val angle = atan2(by, bx)

    drawCircle(Color(0xFF1E293B), 38f, Offset(cx, cy))
    drawCircle(Color(0xFF38BDF8), 38f, Offset(cx, cy), style = Stroke(width = 4f))
    val tipN = Offset(cx + cos(angle) * 26f, cy + sin(angle) * 26f)
    val tipS = Offset(cx - cos(angle) * 26f, cy - sin(angle) * 26f)
    drawLine(Color(0xFFEF4444), Offset(cx, cy), tipN, strokeWidth = 7f, cap = StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), Offset(cx, cy), tipS, strokeWidth = 7f, cap = StrokeCap.Round)
    drawCircle(Color(0xFFFACC15), 5f, Offset(cx, cy))
}

private fun DrawScope.drawAcidBasePh(
    time: Float,
    ph: Float,
    dropFlash: Float,
    dropCol: Color,
    beakerImg: ImageBitmap
) {
    val w = size.width
    val h = size.height
    val liqColor = when {
        ph < 3.5f -> Color(0xFFEF4444)
        ph < 5.8f -> Color(0xFFF97316)
        ph < 6.6f -> Color(0xFFFACC15)
        ph < 7.6f -> Color(0xFF22C55E)
        ph < 10.5f -> Color(0xFF0EA5E9)
        else -> Color(0xFF7C3AED)
    }

    val bx = w * 0.34f
    val by = h * 0.30f
    val bw = w * 0.30f
    val bh = h * 0.54f

    // Shadow under beaker
    drawOval(Color(0x77000000), Offset(bx - 12f, by + bh - 8f), Size(bw + 24f, 26f))

    // Animated Liquid inside glass walls
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(liqColor.copy(alpha = 0.76f), liqColor.copy(alpha = 0.94f))),
        topLeft = Offset(bx + 8f, by + bh * 0.32f),
        size = Size(bw - 16f, bh * 0.65f),
        cornerRadius = CornerRadius(14f)
    )
    drawOval(
        color = liqColor.copy(alpha = 0.95f),
        topLeft = Offset(bx + 8f, by + bh * 0.27f),
        size = Size(bw - 16f, 22f)
    )
    for (i in 0..7) {
        val bby = by + bh * 0.90f - ((time * 50f + i * 24f) % (bh * 0.58f))
        val bbx = bx + 28f + ((i * 43f) % (bw - 56f))
        drawCircle(Color(0x77FFFFFF), 4.5f, Offset(bbx, bby))
    }

    // Litmus Strip dipped in liquid
    val litmusColor = if (ph < 6.5f) Color(0xFFEF4444) else if (ph > 7.5f) Color(0xFF3B82F6) else Color(0xFF94A3B8)
    drawRoundRect(Color(0xFFF8FAFC), Offset(bx + bw * 0.70f, by - 36f), Size(18f, bh * 0.45f), CornerRadius(4f))
    drawRoundRect(litmusColor, Offset(bx + bw * 0.70f, by + bh * 0.25f), Size(18f, bh * 0.34f), CornerRadius(4f))

    // 3D Studio Borosilicate Glass Beaker Overlay
    val imgW = (bw / 0.69f).roundToInt().coerceAtLeast(40)
    val imgH = (bh / 0.83f).roundToInt().coerceAtLeast(40)
    drawImage(
        image = beakerImg,
        dstOffset = IntOffset((bx - imgW * 0.154f).roundToInt(), (by - imgH * 0.123f).roundToInt()),
        dstSize = IntSize(imgW, imgH)
    )

    // Falling drop animation
    if (dropFlash > 0.05f) {
        val dy = by - 50f + (1f - dropFlash) * (bh * 0.42f)
        drawCircle(dropCol, 10f, Offset(bx + bw * 0.50f, dy))
    }

    // pH 0..14 Bar on Right
    val barX = w * 0.76f
    val barW = 28f
    val barTop = h * 0.16f
    val barH = h * 0.68f
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF0EA5E9), Color(0xFF7C3AED))
        ),
        topLeft = Offset(barX, barTop),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(14f)
    )
    val markerY = barTop + (ph / 14f) * barH
    drawCircle(Color.White, 12f, Offset(barX + barW * 0.5f, markerY))
}

private fun DrawScope.drawElectrolysisWater(time: Float, on: Boolean, voltage: Float, progress: Float) {
    val w = size.width
    val h = size.height
    val tankX = w * 0.28f; val tankY = h * 0.24f; val tankW = w * 0.44f; val tankH = h * 0.58f

    // Water Tank
    drawRoundRect(Color(0x550EA5E9), Offset(tankX + 6f, tankY + tankH * 0.26f), Size(tankW - 12f, tankH * 0.72f), CornerRadius(14f))
    drawRoundRect(Color(0xAAFFFFFF), Offset(tankX, tankY), Size(tankW, tankH), CornerRadius(18f), style = Stroke(width = 4f))

    // Two Test Tubes (Cathode H2 Left = 2x gas, Anode O2 Right = 1x gas)
    val cX = tankX + tankW * 0.30f
    val aX = tankX + tankW * 0.70f
    val tubeW = 46f
    val tubeH = tankH * 0.72f
    val tubeTop = tankY - 26f

    // Gas pockets (H2 = 2 * O2)
    val h2GasH = tubeH * 0.56f * progress
    val o2GasH = h2GasH * 0.5f
    drawRoundRect(Color(0x44FEF08A), Offset(cX - tubeW * 0.5f, tubeTop), Size(tubeW, h2GasH), CornerRadius(14f))
    drawRoundRect(Color(0x4438BDF8), Offset(aX - tubeW * 0.5f, tubeTop), Size(tubeW, o2GasH), CornerRadius(14f))

    drawRoundRect(Color(0xCCFFFFFF), Offset(cX - tubeW * 0.5f, tubeTop), Size(tubeW, tubeH), CornerRadius(18f), style = Stroke(width = 3f))
    drawRoundRect(Color(0xCCFFFFFF), Offset(aX - tubeW * 0.5f, tubeTop), Size(tubeW, tubeH), CornerRadius(18f), style = Stroke(width = 3f))

    // Carbon Electrodes
    drawRect(Color(0xFF334155), Offset(cX - 7f, tankY + tankH * 0.55f), Size(14f, tankH * 0.38f))
    drawRect(Color(0xFF334155), Offset(aX - 7f, tankY + tankH * 0.55f), Size(14f, tankH * 0.38f))

    if (on) {
        val spd = voltage * 10f
        for (i in 0..8) {
            val y1 = tankY + tankH * 0.75f - ((time * spd + i * 22f) % (tubeH * 0.65f))
            drawCircle(Color(0xFFFEF08A), 4.5f, Offset(cX + sin(i * 2f) * 8f, y1))
            if (i % 2 == 0) {
                val y2 = tankY + tankH * 0.75f - ((time * spd * 0.7f + i * 26f) % (tubeH * 0.65f))
                drawCircle(Color(0xFF7DD3FC), 4.5f, Offset(aX + cos(i * 2f) * 7f, y2))
            }
        }
    }
}

private fun DrawScope.drawDisplacementFeCuso4(
    time: Float,
    dipped: Boolean,
    progress: Float,
    beakerImg: ImageBitmap
) {
    val w = size.width
    val h = size.height
    val bx = w * 0.34f; val by = h * 0.30f; val bw = w * 0.30f; val bh = h * 0.54f

    // Color interpolates from CuSO4 Blue (#0284C7) -> FeSO4 Pale Green (#4ADE80)
    val rCol = (0x02 + (0x4A - 0x02) * progress).toInt()
    val gCol = (0x84 + (0xDE - 0x84) * progress).toInt()
    val bCol = (0xC7 + (0x80 - 0xC7) * progress).toInt()
    val solColor = Color(rCol, gCol, bCol, 210)

    drawOval(Color(0x77000000), Offset(bx - 12f, by + bh - 8f), Size(bw + 24f, 26f))
    drawRoundRect(solColor, Offset(bx + 8f, by + bh * 0.28f), Size(bw - 16f, bh * 0.69f), CornerRadius(14f))
    drawOval(solColor.copy(alpha = 0.95f), Offset(bx + 8f, by + bh * 0.24f), Size(bw - 16f, 20f))

    // 3D Iron Nail
    val nailY = if (dipped) by + bh * 0.10f else by - bh * 0.25f
    val nailX = bx + bw * 0.50f
    drawLine(Color(0xFF94A3B8), Offset(nailX, nailY), Offset(nailX, nailY + bh * 0.72f), strokeWidth = 14f, cap = StrokeCap.Round)
    drawLine(Color(0xFFE2E8F0), Offset(nailX - 18f, nailY), Offset(nailX + 18f, nailY), strokeWidth = 8f, cap = StrokeCap.Round)

    // Reddish-Brown Copper Deposit on submerged part
    if (progress > 0.05f) {
        val depStart = max(nailY + 12f, by + bh * 0.30f)
        val depEnd = nailY + bh * 0.72f
        if (depEnd > depStart) {
            drawLine(
                Color(0xFFB45309).copy(alpha = progress),
                Offset(nailX, depStart),
                Offset(nailX, depEnd),
                strokeWidth = 17f,
                cap = StrokeCap.Round
            )
        }
    }

    // 3D Studio Borosilicate Glass Beaker Overlay
    val imgW = (bw / 0.69f).roundToInt().coerceAtLeast(40)
    val imgH = (bh / 0.83f).roundToInt().coerceAtLeast(40)
    drawImage(
        image = beakerImg,
        dstOffset = IntOffset((bx - imgW * 0.154f).roundToInt(), (by - imgH * 0.123f).roundToInt()),
        dstSize = IntSize(imgW, imgH)
    )
}

private fun DrawScope.drawRutherfordGoldFoil(time: Float, particles: List<AlphaParticle>) {
    val w = size.width
    val h = size.height
    // Alpha Emitter Box
    drawRoundRect(Color(0xFF475569), Offset(w * 0.06f, h * 0.40f), Size(w * 0.09f, h * 0.20f), CornerRadius(10f))
    // Gold Foil & Nuclei
    drawLine(Color(0xFFFACC15), Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.86f), strokeWidth = 6f)
    listOf(0.35f, 0.50f, 0.65f).forEach { ny ->
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0xFFD97706))),
            radius = 16f,
            center = Offset(w * 0.50f, h * ny)
        )
    }
    // ZnS Fluorescent Screen Arc
    drawArc(
        color = Color(0xAA22C55E),
        startAngle = -135f,
        sweepAngle = 270f,
        useCenter = false,
        topLeft = Offset(w * 0.22f, h * 0.10f),
        size = Size(w * 0.68f, h * 0.80f),
        style = Stroke(width = 8f, cap = StrokeCap.Round)
    )
    // Alpha particles
    for (p in particles) {
        drawCircle(p.color, 6f, Offset(w * p.x, h * p.y))
    }
}

private fun DrawScope.drawStatesOfMatter(time: Float, tempC: Float, pistonNormY: Float, molecules: List<MoleculeParticle>) {
    val w = size.width
    val h = size.height
    val cxLeft = w * 0.26f; val cxRight = w * 0.74f
    val cTop = h * 0.14f; val cBot = h * 0.85f

    // 3D Glass Cylinder
    drawRoundRect(Color(0x22FFFFFF), Offset(cxLeft, cTop), Size(cxRight - cxLeft, cBot - cTop), CornerRadius(14f))
    drawRoundRect(Color(0xAAFFFFFF), Offset(cxLeft, cTop), Size(cxRight - cxLeft, cBot - cTop), CornerRadius(14f), style = Stroke(width = 4f))

    // Draggable 3D Piston
    val py = h * pistonNormY
    drawLine(Color(0xFF94A3B8), Offset(w * 0.5f, 0f), Offset(w * 0.5f, py), strokeWidth = 14f)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF475569))),
        topLeft = Offset(cxLeft + 4f, py),
        size = Size(cxRight - cxLeft - 8f, 24f),
        cornerRadius = CornerRadius(6f)
    )

    // Molecules
    val mColor = when {
        tempC < 0f -> Color(0xFF38BDF8)
        tempC < 100f -> Color(0xFF0EA5E9)
        else -> Color(0xFFF97316)
    }
    for (m in molecules) {
        val pos = Offset(w * m.x, h * m.y)
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, mColor), center = Offset(pos.x - 4f, pos.y - 4f), radius = 16f),
            radius = 12f,
            center = pos
        )
    }

    // Heat Flame underneath if temp > 40
    if (tempC > 40f) {
        val fScale = ((tempC - 40f) / 110f).coerceIn(0.3f, 1.0f)
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0xFFF97316), Color.Transparent)),
            topLeft = Offset(w * 0.44f, cBot + 4f),
            size = Size(w * 0.12f, 36f * fScale)
        )
    }
}

private fun DrawScope.drawHumanHeart(time: Float, bpm: Float, heartImg: ImageBitmap) {
    val w = size.width
    val h = size.height
    val cx = w * 0.40f; val cy = h * 0.50f
    val beatPhase = (time * (bpm / 60f)) % 1f
    val pulse = 1f + 0.08f * sin(beatPhase * 2f * PI.toFloat()).coerceAtLeast(0f)
    val r = h * 0.25f * pulse

    // Studio 3D Anatomical Human Heart pulsing with live BPM
    val hDstH = (r * 2.55f).roundToInt().coerceAtLeast(80)
    val hDstW = (hDstH * (384f / 512f)).roundToInt().coerceAtLeast(60)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0x44EF4444), Color.Transparent), center = Offset(cx, cy), radius = r * 1.5f),
        radius = r * 1.5f,
        center = Offset(cx, cy)
    )
    drawImage(
        image = heartImg,
        dstOffset = IntOffset((cx - hDstW * 0.5f).roundToInt(), (cy - hDstH * 0.5f).roundToInt()),
        dstSize = IntSize(hDstW, hDstH)
    )

    // Animated Blood Cells
    for (k in 0..5) {
        val p = ((time * (bpm / 60f) * 0.6f + k * 0.16f) % 1f)
        drawCircle(Color(0xFF93C5FD), 6.5f, Offset(cx - r * 0.45f, cy - r * 0.7f + p * r * 1.3f))
        drawCircle(Color(0xFFFCA5A5), 6.5f, Offset(cx + r * 0.45f, cy + r * 0.7f - p * r * 1.3f))
    }

    // Live ECG Waveform on Right
    val ecgLeft = w * 0.60f; val ecgW = w * 0.34f; val ecgY = h * 0.52f
    drawRoundRect(Color(0xFF091322), Offset(ecgLeft, h * 0.30f), Size(ecgW, h * 0.44f), CornerRadius(14f))
    val ecgPath = Path()
    for (i in 0..60) {
        val t = i / 60f
        val x = ecgLeft + t * ecgW
        val ph = (t * 2.5f + time * (bpm / 60f)) % 1f
        val spike = when {
            ph in 0.15f..0.22f -> -18f * sin(((ph - 0.15f) / 0.07f) * PI.toFloat())
            ph in 0.35f..0.40f -> -78f * sin(((ph - 0.35f) / 0.05f) * PI.toFloat())
            ph in 0.40f..0.45f -> 30f * sin(((ph - 0.40f) / 0.05f) * PI.toFloat())
            else -> 0f
        }
        val y = ecgY + spike
        if (i == 0) ecgPath.moveTo(x, y) else ecgPath.lineTo(x, y)
    }
    drawPath(ecgPath, Color(0xFF22C55E), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
}

private fun DrawScope.drawStomataPhotosynthesis(time: Float, sunlight: Float, co2: Float) {
    val w = size.width
    val h = size.height
    val cx = w * 0.48f; val cy = h * 0.54f
    val openness = (sunlight * 0.65f + co2 * 0.35f).coerceIn(0.05f, 1.0f)

    // Glowing Sun
    val sunC = Offset(w * 0.16f, h * 0.22f)
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = sunlight), Color.Transparent)),
        radius = 75f * sunlight + 30f,
        center = sunC
    )
    drawCircle(Color(0xFFFACC15), 30f, sunC)

    // Two Guard Cells (Green Kidney Beans)
    val gap = 34f * openness
    drawOval(
        brush = Brush.radialGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D))),
        topLeft = Offset(cx - 86f - gap * 0.5f, cy - 95f),
        size = Size(82f, 190f)
    )
    drawOval(
        brush = Brush.radialGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D))),
        topLeft = Offset(cx + 4f + gap * 0.5f, cy - 95f),
        size = Size(82f, 190f)
    )
    // Stomatal Pore
    drawOval(
        color = Color(0xFF091322),
        topLeft = Offset(cx - gap * 0.7f, cy - 42f),
        size = Size(gap * 1.4f, 84f)
    )

    // Released O2 Bubbles proportional to photosynthesis rate
    val count = (openness * 10).toInt().coerceAtLeast(1)
    for (i in 0 until count) {
        val by = cy - ((time * 65f + i * 26f) % (h * 0.44f))
        val bx = cx + sin(time * 3f + i) * 28f
        drawCircle(Color(0xAA38BDF8), 7f, Offset(bx, by))
    }
}

private fun DrawScope.drawNeuronReflex(time: Float, impulseProgress: Float) {
    val w = size.width
    val h = size.height
    val soma = Offset(w * 0.24f, h * 0.50f)
    val axonEnd = Offset(w * 0.84f, h * 0.50f)

    // Dendrites
    for (a in -2..2) {
        val ang = PI.toFloat() + a * 0.42f
        drawLine(Color(0xFFA855F7), soma, Offset(soma.x + cos(ang) * 75f, soma.y + sin(ang) * 75f), strokeWidth = 5f, cap = StrokeCap.Round)
    }
    // Axon
    drawLine(Color(0xFFC084FC), soma, axonEnd, strokeWidth = 8f, cap = StrokeCap.Round)
    // Myelin Sheath Nodes
    for (n in 0..4) {
        val mx = soma.x + 85f + n * ((axonEnd.x - soma.x - 110f) / 5f)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0284C7))),
            topLeft = Offset(mx, soma.y - 18f),
            size = Size(54f, 36f),
            cornerRadius = CornerRadius(14f)
        )
    }
    // Cell Body (Soma) + Nucleus
    drawCircle(Brush.radialGradient(listOf(Color(0xFFD8B4FE), Color(0xFF7E22CE))), 42f, soma)
    drawCircle(Color(0xFFFDE047), 16f, soma)

    // Traveling Action Potential Wave
    if (impulseProgress in 0f..1f) {
        val ix = soma.x + (axonEnd.x - soma.x) * impulseProgress
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFDE047), Color(0x88F97316), Color.Transparent)),
            radius = 44f,
            center = Offset(ix, soma.y)
        )
        drawCircle(Color.White, 12f, Offset(ix, soma.y))
    }
}

private fun DrawScope.drawCellExplorer3D(time: Float, isPlant: Boolean, selectedOrg: String) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f; val cy = h * 0.50f
    val rx = w * 0.32f; val ry = h * 0.36f

    // Outer Wall / Membrane
    if (isPlant) {
        drawRoundRect(
            color = if (selectedOrg == "Cell Wall") Color(0xFF4ADE80) else Color(0xFF15803D),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            cornerRadius = CornerRadius(40f),
            style = Stroke(width = 14f)
        )
        drawRoundRect(Color(0x3322C55E), Offset(cx - rx + 10f, cy - ry + 10f), Size(rx * 2f - 20f, ry * 2f - 20f), CornerRadius(32f))
    } else {
        drawOval(
            brush = Brush.radialGradient(listOf(Color(0x44A855F7), Color(0x227E22CE))),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        drawOval(
            color = if (selectedOrg == "Cell Membrane") Color(0xFFE879F9) else Color(0xFFA855F7),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 8f)
        )
    }

    // Nucleus
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFC084FC), Color(0xFF6B21A8))),
        radius = if (selectedOrg == "Nucleus") 48f else 42f,
        center = Offset(cx, cy - 10f)
    )
    // Mitochondria
    drawOval(
        color = if (selectedOrg == "Mitochondria") Color(0xFFF97316) else Color(0xFFEA580C),
        topLeft = Offset(cx - rx * 0.65f, cy - ry * 0.45f),
        size = Size(68f, 34f)
    )
    // Chloroplast / Vacuole for Plant Cell
    if (isPlant) {
        drawOval(
            color = if (selectedOrg == "Chloroplast") Color(0xFF4ADE80) else Color(0xFF16A34A),
            topLeft = Offset(cx + rx * 0.25f, cy - ry * 0.48f),
            size = Size(64f, 32f)
        )
        drawOval(
            color = if (selectedOrg == "Vacuole") Color(0xFF38BDF8) else Color(0xAA0284C7),
            topLeft = Offset(cx - rx * 0.35f, cy + ry * 0.16f),
            size = Size(rx * 0.72f, ry * 0.48f)
        )
    }
    // Golgi
    drawRoundRect(
        color = if (selectedOrg == "Golgi Apparatus") Color(0xFFFACC15) else Color(0xFFEAB308),
        topLeft = Offset(cx + rx * 0.28f, cy + ry * 0.10f),
        size = Size(62f, 26f),
        cornerRadius = CornerRadius(12f)
    )
}

private fun DrawScope.drawOsmosisCell(time: Float, mode: Int, cellScale: Float) {
    val w = size.width
    val h = size.height
    val cx = w * 0.50f; val cy = h * 0.52f

    // Solution Beaker
    drawRoundRect(Color(0x330EA5E9), Offset(w * 0.20f, h * 0.18f), Size(w * 0.60f, h * 0.68f), CornerRadius(24f))
    drawRoundRect(Color(0xAAFFFFFF), Offset(w * 0.20f, h * 0.18f), Size(w * 0.60f, h * 0.68f), CornerRadius(24f), style = Stroke(width = 4f))

    // Living Cell
    val r = 74f * cellScale
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0284C7))),
        radius = r,
        center = Offset(cx, cy)
    )
    drawCircle(Color(0xFFE0F2FE), r, Offset(cx, cy), style = Stroke(width = 5f))

    // Animated Water Molecules moving across membrane
    for (i in 0..7) {
        val ang = i * (2f * PI.toFloat() / 8f)
        val p = (time * 0.7f + i * 0.12f) % 1f
        val dist = when (mode) {
            0 -> r + 70f * (1f - p) // Entering
            2 -> r - 10f + 80f * p  // Leaving
            else -> r + sin(p * 2f * PI.toFloat()) * 20f
        }
        drawCircle(Color(0xFF38BDF8), 6f, Offset(cx + cos(ang) * dist, cy + sin(ang) * dist))
    }
}

@Composable
fun ScienceLabBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val flask = Path().apply {
            moveTo(w * 0.38f, h * 0.14f)
            lineTo(w * 0.62f, h * 0.14f)
            lineTo(w * 0.58f, h * 0.42f)
            lineTo(w * 0.84f, h * 0.84f)
            lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.42f, h * 0.42f)
            close()
        }
        drawPath(flask, Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))))
        drawCircle(Color.White, w * 0.06f, Offset(w * 0.44f, h * 0.68f))
        drawCircle(Color.White, w * 0.045f, Offset(w * 0.58f, h * 0.60f))
    }
}
