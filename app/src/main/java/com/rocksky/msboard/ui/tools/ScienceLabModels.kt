package com.rocksky.msboard.ui.tools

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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ScienceSubject(val label: String, val accent: Color) {
    PHYSICS("Physics", Color(0xFF0EA5E9)),
    CHEMISTRY("Chemistry", Color(0xFF0284C7)),
    BIOLOGY("Biology", Color(0xFF10B981))
}

enum class LabExperimentId(
    val subject: ScienceSubject,
    val title: String,
    val explanation: String,
    val classTag: String = "10th"
) {
    // --- PHYSICS (1–15 + 46, 47) ---
    SOUND_WAVES_DRUM(
        ScienceSubject.PHYSICS,
        "Sound Waves & Drum",
        "Vibrating drumhead creates longitudinal sound waves in air that push and flicker the candle flames.",
        "9th"),
    MAGNETISM(
        ScienceSubject.PHYSICS,
        "Magnetism",
        "Magnetic field lines emerge from the North pole and enter the South pole, aligning the compass needle.",
        "10th"),
    NEWTONS_CRADLE(
        ScienceSubject.PHYSICS,
        "Newton's Cradle",
        "Momentum and kinetic energy transfer through elastic collisions from the lifted sphere to the opposite end.",
        "9th"),
    SIMPLE_PENDULUM(
        ScienceSubject.PHYSICS,
        "Simple Pendulum",
        "Time period T = 2π√(L/g) depends on string length L and gravity, not the mass of the bob.",
        "9th"),
    LIGHT_DISPERSION(
        ScienceSubject.PHYSICS,
        "Light Dispersion",
        "White light splits into 7 VIBGYOR colors because each wavelength refracts at a different angle in glass.",
        "10th"),
    CONVEX_LENS(
        ScienceSubject.PHYSICS,
        "Convex Lens",
        "A converging convex lens focuses parallel rays to F and forms real inverted or virtual magnified images.",
        "10th"),
    CONCAVE_LENS(
        ScienceSubject.PHYSICS,
        "Concave Lens",
        "A diverging concave lens spreads light rays outward, always forming a virtual, upright, diminished image.",
        "10th"),
    REFLECTION_OF_LIGHT(
        ScienceSubject.PHYSICS,
        "Reflection of Light",
        "Law of Reflection: Angle of incidence (∠i) is always equal to the angle of reflection (∠r).",
        "10th"),
    REFRACTION_OF_LIGHT(
        ScienceSubject.PHYSICS,
        "Refraction of Light",
        "Light bends toward the normal when entering denser glass/water because its speed decreases.",
        "10th"),
    PERISCOPE(
        ScienceSubject.PHYSICS,
        "Periscope",
        "Two parallel 45° plane mirrors reflect light twice so you can see over obstacles.",
        "10th"),
    INCLINED_PLANE(
        ScienceSubject.PHYSICS,
        "Inclined Plane",
        "A steeper ramp increases the component of gravity g·sin(θ), accelerating the sphere faster.",
        "9th"),
    LEVER(
        ScienceSubject.PHYSICS,
        "Lever",
        "A lever balances when clockwise and anticlockwise torques are equal: Force₁ × d₁ = Force₂ × d₂.",
        "9th"),
    DENSITY_EXPERIMENT(
        ScienceSubject.PHYSICS,
        "Density Experiment",
        "Objects with density < 1.0 g/cm³ (Wood, Ice) float in water; denser objects (Iron, Gold) sink.",
        "9th"),
    ELECTRIC_CIRCUIT(
        ScienceSubject.PHYSICS,
        "Electric Circuit",
        "Closing the switch lets current I = V/R flow from the battery through the resistor and light the bulb.",
        "10th"),
    SOLAR_SYSTEM(
        ScienceSubject.PHYSICS,
        "Solar System",
        "Planets orbit the Sun in elliptical paths; inner planets move faster due to stronger gravitational pull.",
        "11th"),

    // --- CHEMISTRY (16–30 + 48) ---
    ATOMIC_STRUCTURE(
        ScienceSubject.CHEMISTRY,
        "Atomic Structure",
        "Protons and neutrons form the central nucleus while electrons orbit in quantized K, L, M shells.",
        "9th"),
    MOLECULE_BUILDER(
        ScienceSubject.CHEMISTRY,
        "Molecule Builder",
        "Atoms share or transfer valence electrons to achieve stable octets and form covalent or ionic bonds.",
        "11th"),
    PERIODIC_TABLE(
        ScienceSubject.CHEMISTRY,
        "Periodic Table",
        "Elements are arranged by increasing atomic number (Z); elements in the same group share properties.",
        "10th"),
    STATES_OF_MATTER(
        ScienceSubject.CHEMISTRY,
        "States of Matter",
        "Adding heat increases particle kinetic energy, transitioning tightly packed Solids → Liquids → Gases.",
        "9th"),
    ACID_AND_BASE(
        ScienceSubject.CHEMISTRY,
        "Acid & Base",
        "Acids (H⁺) turn litmus/indicator red, bases (OH⁻) turn it blue-purple, and mixing neutralizes them.",
        "10th"),
    PH_SCALE(
        ScienceSubject.CHEMISTRY,
        "pH Scale",
        "The pH scale (0–14) measures H⁺ concentration: 0–6 is acidic, 7 is neutral water, and 8–14 is basic.",
        "10th"),
    CHEMICAL_REACTION(
        ScienceSubject.CHEMISTRY,
        "Chemical Reaction",
        "Iron displaces Copper from blue CuSO₄ solution: Fe + CuSO₄ → FeSO₄ (green) + Cu (brown deposit).",
        "10th"),
    SEPARATION_OF_MIXTURES(
        ScienceSubject.CHEMISTRY,
        "Separation of Mixtures",
        "Filtration traps insoluble solid residue on filter paper while clear liquid filtrate passes into the beaker.",
        "9th"),
    EVAPORATION(
        ScienceSubject.CHEMISTRY,
        "Evaporation",
        "Heating turns liquid water at the surface into rising vapor, leaving dissolved salt crystals behind.",
        "9th"),
    CONDENSATION(
        ScienceSubject.CHEMISTRY,
        "Condensation",
        "Warm water vapor cools on touching the ice-cold glass plate and condenses back into liquid droplets.",
        "9th"),
    CRYSTALLIZATION(
        ScienceSubject.CHEMISTRY,
        "Crystallization",
        "As a hot saturated CuSO₄ solution cools slowly, pure geometric blue crystals grow out of solution.",
        "9th"),
    ELECTROLYSIS_OF_WATER(
        ScienceSubject.CHEMISTRY,
        "Electrolysis of Water",
        "Electric current splits H₂O into 2 parts Hydrogen gas at the cathode and 1 part Oxygen at the anode.",
        "10th"),
    RUSTING_OF_IRON(
        ScienceSubject.CHEMISTRY,
        "Rusting of Iron",
        "Iron reacts with both Oxygen and Water vapor (moisture) to form reddish-brown hydrated iron(III) oxide.",
        "10th"),
    METALS_AND_NON_METALS(
        ScienceSubject.CHEMISTRY,
        "Metals & Non-metals",
        "Metals conduct electricity and are lustrous/malleable; non-metals like sulfur and carbon are insulators.",
        "10th"),
    SOLUBILITY(
        ScienceSubject.CHEMISTRY,
        "Solubility",
        "Stirring and heating increase the rate and maximum amount of solute that dissolves in a solvent.",
        "9th"),

    // --- BIOLOGY (31–45 + 49, 50) ---
    HUMAN_HEART(
        ScienceSubject.BIOLOGY,
        "Human Heart",
        "Four chambers pump deoxygenated blood (right side) to lungs and oxygenated blood (left side) to the body.",
        "10th"),
    HUMAN_LUNGS(
        ScienceSubject.BIOLOGY,
        "Human Lungs",
        "Pulling the diaphragm down lowers chest pressure, drawing air in (inhalation); pushing up exhales air.",
        "10th"),
    HUMAN_BRAIN(
        ScienceSubject.BIOLOGY,
        "Human Brain",
        "Specialized lobes control thinking (Frontal), touch (Parietal), hearing (Temporal), vision (Occipital), and balance.",
        "10th"),
    HUMAN_DIGESTIVE_SYSTEM(
        ScienceSubject.BIOLOGY,
        "Human Digestive System",
        "Food travels from mouth and esophagus to stomach acid/enzymes, then nutrients are absorbed in the intestine.",
        "10th"),
    HUMAN_SKELETON(
        ScienceSubject.BIOLOGY,
        "Human Skeleton",
        "206 bones provide structural support, protect vital organs like brain/heart, and act as levers for muscles.",
        "9th"),
    PLANT_CELL(
        ScienceSubject.BIOLOGY,
        "Plant Cell",
        "Plant cells have a rigid cellulose cell wall, large central vacuole, and chloroplasts for photosynthesis.",
        "9th"),
    ANIMAL_CELL(
        ScienceSubject.BIOLOGY,
        "Animal Cell",
        "Animal cells have a flexible plasma membrane, nucleus, mitochondria (ATP), Golgi body, and lysosomes.",
        "9th"),
    PHOTOSYNTHESIS(
        ScienceSubject.BIOLOGY,
        "Photosynthesis",
        "Chlorophyll uses sunlight to convert CO₂ and H₂O into glucose and release O₂ bubbles through stomata.",
        "10th"),
    TRANSPIRATION(
        ScienceSubject.BIOLOGY,
        "Transpiration",
        "Water absorbed by roots rises through xylem and evaporates as vapor from leaf stomata, cooling the plant.",
        "10th"),
    FLOWER_STRUCTURE(
        ScienceSubject.BIOLOGY,
        "Flower Structure",
        "Stamen (anther + filament) produces pollen; Pistil (stigma, style, ovary) receives pollen for fertilization.",
        "12th"),
    SEED_GERMINATION(
        ScienceSubject.BIOLOGY,
        "Seed Germination",
        "With water, warmth, and oxygen, a seed sprouts its radicle (root) downward and plumule (shoot) upward.",
        "9th"),
    DNA_STRUCTURE(
        ScienceSubject.BIOLOGY,
        "DNA Structure",
        "Double-helix strands pair Adenine with Thymine (A=T) and Guanine with Cytosine (G≡C) via hydrogen bonds.",
        "12th"),
    FOOD_CHAIN(
        ScienceSubject.BIOLOGY,
        "Food Chain",
        "Solar energy flows from Producers (plants) → Primary → Secondary → Tertiary consumers (~10% per level).",
        "10th"),
    HUMAN_EYE(
        ScienceSubject.BIOLOGY,
        "Human Eye",
        "The cornea and crystalline lens focus light onto the retina, where photoreceptors send signals to the brain.",
        "10th"),
    BLOOD_CIRCULATION(
        ScienceSubject.BIOLOGY,
        "Blood Circulation",
        "Double circulation carries O₂-rich blood through arteries to body cells and returns CO₂-rich blood via veins.",
        "10th"),

    // --- 5 EXTRA CLASS 9 EXPERIMENTS (46–50) ---
    MOTION_DISTANCE_TIME(
        ScienceSubject.PHYSICS,
        "Motion & Distance-Time Graph",
        "Slope of a Distance-Time graph gives speed: straight line = uniform motion, flat line = rest.",
        "9th"),
    NEWTONS_LAWS_OF_MOTION(
        ScienceSubject.PHYSICS,
        "Newton's Laws of Motion",
        "1st Law: Inertia resists change; 2nd Law: F = m·a; 3rd Law: Every action has an equal opposite reaction.",
        "9th"),
    DIFFUSION_OF_INK(
        ScienceSubject.CHEMISTRY,
        "Diffusion of Ink in Water",
        "Ink molecules spread spontaneously through water due to random kinetic motion; heat speeds up diffusion.",
        "9th"),
    OSMOSIS_IN_RAISINS(
        ScienceSubject.BIOLOGY,
        "Osmosis in Raisins",
        "In pure water (hypotonic), water enters raisins through their semipermeable skin, making them swell.",
        "9th"),
    ONION_PEEL_CELL(
        ScienceSubject.BIOLOGY,
        "Onion Peel Cell Observation",
        "Stained with iodine under a microscope, onion epidermal cells show rectangular cell walls and nuclei.",
        "9th")
}

data class LabSoundWavePulse(
    val id: Long,
    val originX: Float,
    val originY: Float,
    val age: Float,
    val strength: Float
)

data class LabMoleculeParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float
)

data class LabBondAtom(
    val id: Long,
    val symbol: String,
    var xNorm: Float,
    var yNorm: Float,
    val valence: Int,
    val color: Color,
    val radius: Float
)

data class LabDensityBlock(
    val id: Int,
    val name: String,
    val density: Float,
    val color: Color,
    val accent: Color,
    var xNorm: Float,
    var yNorm: Float
)

// --- Shared 2.5D/3D Glass Table Drawing Helpers ---

fun DrawScope.drawGlassTableShadow(centerX: Float, tableY: Float, rx: Float, ry: Float, alpha: Float = 0.28f) {
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0F172A).copy(alpha = alpha), Color.Transparent),
            center = Offset(centerX, tableY),
            radius = rx
        ),
        topLeft = Offset(centerX - rx, tableY - ry),
        size = Size(rx * 2f, ry * 2f)
    )
}

fun DrawScope.drawGlassTableReflection(
    centerX: Float,
    tableY: Float,
    width: Float,
    height: Float,
    color: Color,
    alpha: Float = 0.20f
) {
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0.03f), Color.Transparent),
            startY = tableY,
            endY = tableY + height
        ),
        topLeft = Offset(centerX - width / 2f, tableY + 2f),
        size = Size(width, height),
        cornerRadius = CornerRadius(width * 0.25f, width * 0.25f)
    )
}

fun DrawScope.draw3DSphere(center: Offset, radius: Float, baseColor: Color, highlight: Color = Color.White) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                highlight.copy(alpha = 0.92f),
                baseColor,
                Color(
                    red = (baseColor.red * 0.42f).coerceIn(0f, 1f),
                    green = (baseColor.green * 0.42f).coerceIn(0f, 1f),
                    blue = (baseColor.blue * 0.50f).coerceIn(0f, 1f),
                    alpha = baseColor.alpha
                )
            ),
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f),
            radius = radius * 1.45f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.52f),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f)
    )
}

fun DrawScope.draw3DCandleFlame(
    wickTop: Offset,
    flameHeight: Float,
    tiltX: Float,
    timeSec: Float,
    phaseOffset: Float = 0f,
    lit: Boolean = true
) {
    if (!lit) {
        for (i in 0..3) {
            val drift = sin(timeSec * 2.5f + i * 1.4f + phaseOffset) * (6f + i * 4f)
            val y = wickTop.y - 12f - i * 18f - ((timeSec * 22f) % 18f)
            drawCircle(
                color = Color(0xFF94A3B8).copy(alpha = (0.34f - i * 0.07f).coerceAtLeast(0.04f)),
                radius = 5f + i * 3.5f,
                center = Offset(wickTop.x + drift, y)
            )
        }
        return
    }
    val flutter = sin(timeSec * 14f + phaseOffset) * 2.2f + cos(timeSec * 23f + phaseOffset) * 1.1f
    val tipX = wickTop.x + tiltX + flutter
    val tipY = wickTop.y - flameHeight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x88FDE047), Color(0x33FB923C), Color.Transparent),
            center = Offset(wickTop.x + tiltX * 0.4f, wickTop.y - flameHeight * 0.48f),
            radius = flameHeight * 1.35f
        ),
        radius = flameHeight * 1.35f,
        center = Offset(wickTop.x + tiltX * 0.4f, wickTop.y - flameHeight * 0.48f)
    )
    val w = flameHeight * 0.34f
    val outer = Path().apply {
        moveTo(wickTop.x, wickTop.y + 2f)
        cubicTo(
            wickTop.x - w * 1.15f, wickTop.y - flameHeight * 0.28f,
            tipX - w * 0.65f, wickTop.y - flameHeight * 0.72f,
            tipX, tipY
        )
        cubicTo(
            tipX + w * 0.65f, wickTop.y - flameHeight * 0.72f,
            wickTop.x + w * 1.15f, wickTop.y - flameHeight * 0.28f,
            wickTop.x, wickTop.y + 2f
        )
        close()
    }
    drawPath(
        outer,
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFACC15), Color(0xFFF97316)),
            startY = tipY,
            endY = wickTop.y
        )
    )
    val innerH = flameHeight * 0.56f
    val innerW = w * 0.52f
    val inner = Path().apply {
        moveTo(wickTop.x, wickTop.y)
        cubicTo(
            wickTop.x - innerW, wickTop.y - innerH * 0.35f,
            wickTop.x + tiltX * 0.45f - innerW * 0.5f, wickTop.y - innerH * 0.75f,
            wickTop.x + tiltX * 0.55f, wickTop.y - innerH
        )
        cubicTo(
            wickTop.x + tiltX * 0.45f + innerW * 0.5f, wickTop.y - innerH * 0.75f,
            wickTop.x + innerW, wickTop.y - innerH * 0.35f,
            wickTop.x, wickTop.y
        )
        close()
    }
    drawPath(inner, color = Color(0xFFFFFBEB))
}

fun DrawScope.draw3DRedCandle(
    baseCenterX: Float,
    tableY: Float,
    candleW: Float,
    candleH: Float,
    lit: Boolean,
    tiltX: Float,
    timeSec: Float,
    phaseOffset: Float
) {
    drawGlassTableShadow(baseCenterX, tableY + 2f, candleW * 0.85f, candleW * 0.20f, 0.28f)
    drawGlassTableReflection(baseCenterX, tableY, candleW * 0.92f, candleH * 0.42f, Color(0xFFEF4444), 0.20f)
    val left = baseCenterX - candleW / 2f
    val top = tableY - candleH
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFB91C1C), Color(0xFFEF4444), Color(0xFFF87171), Color(0xFFDC2626), Color(0xFF991B1B)),
            startX = left,
            endX = left + candleW
        ),
        topLeft = Offset(left, top),
        size = Size(candleW, candleH),
        cornerRadius = CornerRadius(candleW * 0.16f, candleW * 0.16f)
    )
    drawRoundRect(
        color = Color(0xFFF87171),
        topLeft = Offset(left + candleW * 0.10f, top + candleH * 0.08f),
        size = Size(candleW * 0.13f, candleH * 0.24f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = Color(0xFFEF4444),
        topLeft = Offset(left + candleW * 0.72f, top + candleH * 0.08f),
        size = Size(candleW * 0.12f, candleH * 0.16f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFCA5A5), Color(0xFFEF4444)),
            center = Offset(baseCenterX, top + candleW * 0.14f),
            radius = candleW * 0.55f
        ),
        topLeft = Offset(left + 1f, top),
        size = Size(candleW - 2f, candleW * 0.26f)
    )
    drawOval(
        color = Color(0xFF991B1B),
        topLeft = Offset(left - 3f, tableY - candleW * 0.16f),
        size = Size(candleW + 6f, candleW * 0.22f)
    )
    val wickBase = Offset(baseCenterX, top + candleW * 0.10f)
    val wickTop = Offset(baseCenterX, top - candleW * 0.18f)
    drawLine(Color(0xFF1E293B), wickBase, wickTop, strokeWidth = 3.5f, cap = StrokeCap.Round)
    draw3DCandleFlame(wickTop, candleH * 0.34f, tiltX, timeSec, phaseOffset, lit)
}

fun DrawScope.draw3DGlassBeaker(
    centerX: Float,
    tableY: Float,
    beakerW: Float,
    beakerH: Float,
    liquidFraction: Float,
    liquidColor: Color
) {
    drawGlassTableShadow(centerX, tableY + 2f, beakerW * 0.68f, beakerW * 0.16f, 0.22f)
    drawGlassTableReflection(centerX, tableY, beakerW * 0.88f, beakerH * 0.32f, liquidColor, 0.16f)
    val left = centerX - beakerW / 2f
    val top = tableY - beakerH
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0x55E0F2FE), Color(0x28FFFFFF), Color(0x44BAE6FD)),
            startX = left,
            endX = left + beakerW
        ),
        topLeft = Offset(left, top),
        size = Size(beakerW, beakerH),
        cornerRadius = CornerRadius(14f, 14f)
    )
    val liqFrac = liquidFraction.coerceIn(0f, 0.92f)
    if (liqFrac > 0.02f) {
        val liqH = beakerH * liqFrac
        val liqTop = tableY - liqH
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(liquidColor.copy(alpha = 0.85f), liquidColor.copy(alpha = 0.62f), liquidColor.copy(alpha = 0.88f)),
                startX = left + 4f,
                endX = left + beakerW - 4f
            ),
            topLeft = Offset(left + 4f, liqTop),
            size = Size(beakerW - 8f, liqH - 3f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawOval(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(left + 4f, liqTop - 7f),
            size = Size(beakerW - 8f, 14f)
        )
    }
    drawRoundRect(
        color = Color(0xCCFFFFFF),
        topLeft = Offset(left, top),
        size = Size(beakerW, beakerH),
        cornerRadius = CornerRadius(14f, 14f),
        style = Stroke(width = 3f)
    )
    drawOval(
        color = Color(0xEEFFFFFF),
        topLeft = Offset(left - 3f, top - 7f),
        size = Size(beakerW + 6f, 15f),
        style = Stroke(width = 2.6f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(left + beakerW * 0.14f, top + 14f),
        size = Size(beakerW * 0.08f, beakerH - 28f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    for (i in 1..4) {
        val ty = tableY - beakerH * (i * 0.18f)
        drawLine(Color(0xAA0F172A), Offset(left + beakerW * 0.62f, ty), Offset(left + beakerW * 0.78f, ty), strokeWidth = 2f)
    }
}


fun phIndicatorColor(ph: Float): Color {
    val p = ph.coerceIn(0f, 14f)
    return when {
        p < 2.5f -> lerp(Color(0xFFDC2626), Color(0xFFEA580C), p / 2.5f)
        p < 5.0f -> lerp(Color(0xFFEA580C), Color(0xFFF59E0B), (p - 2.5f) / 2.5f)
        p < 6.5f -> lerp(Color(0xFFF59E0B), Color(0xFF84CC16), (p - 5.0f) / 1.5f)
        p <= 7.5f -> lerp(Color(0xFF84CC16), Color(0xFF22C55E), (p - 6.5f))
        p < 9.5f -> lerp(Color(0xFF22C55E), Color(0xFF06B6D4), (p - 7.5f) / 2.0f)
        p < 11.5f -> lerp(Color(0xFF06B6D4), Color(0xFF2563EB), (p - 9.5f) / 2.0f)
        else -> lerp(Color(0xFF2563EB), Color(0xFF7C3AED), (p - 11.5f) / 2.5f)
    }
}

fun DrawScope.draw3DSpriteBeaker(
    beakerBmp: ImageBitmap,
    centerX: Float,
    tableY: Float,
    beakerW: Float,
    beakerH: Float,
    liquidFraction: Float,
    liquidColor: Color
) {
    drawGlassTableShadow(centerX, tableY + 2f, beakerW * 0.62f, beakerW * 0.15f, 0.24f)
    drawGlassTableReflection(centerX, tableY, beakerW * 0.85f, beakerH * 0.30f, liquidColor, 0.18f)
    val left = centerX - beakerW / 2f
    val top = tableY - beakerH
    val innerLeft = left + beakerW * 0.13f
    val innerW = beakerW * 0.74f
    val innerBottom = tableY - beakerH * 0.07f
    val liqFrac = liquidFraction.coerceIn(0f, 0.88f)
    if (liqFrac > 0.02f) {
        val liqH = beakerH * 0.80f * liqFrac
        val liqTop = innerBottom - liqH
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    liquidColor.copy(alpha = 0.82f),
                    liquidColor.copy(alpha = 0.56f),
                    liquidColor.copy(alpha = 0.85f)
                ),
                startX = innerLeft,
                endX = innerLeft + innerW
            ),
            topLeft = Offset(innerLeft, liqTop),
            size = Size(innerW, liqH),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.50f), liquidColor.copy(alpha = 0.75f)),
                center = Offset(centerX, liqTop),
                radius = innerW * 0.55f
            ),
            topLeft = Offset(innerLeft, liqTop - 7f),
            size = Size(innerW, 14f)
        )
    }
    drawImage(
        image = beakerBmp,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(beakerW.roundToInt().coerceAtLeast(1), beakerH.roundToInt().coerceAtLeast(1))
    )
}
