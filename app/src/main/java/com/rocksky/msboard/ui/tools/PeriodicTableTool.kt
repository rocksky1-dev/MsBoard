package com.rocksky.msboard.ui.tools

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rocksky.msboard.R
import com.rocksky.msboard.audio.SoundEffects
import kotlin.math.roundToInt

data class PeriodicElementBox(
    val atomicNumber: Int,
    val symbol: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

private object PeriodicTableData {
    private val pRows = listOf(
        0.286f to 0.358f,
        0.365f to 0.437f,
        0.443f to 0.515f,
        0.520f to 0.591f,
        0.596f to 0.667f,
        0.672f to 0.742f,
        0.747f to 0.816f
    )
    private const val X_START = 0.0625f
    private const val COL_PITCH = (0.9880f - 0.0625f) / 18f
    private const val COL_W = COL_PITCH * 0.935f

    private val fRows = listOf(
        0.835f to 0.904f,
        0.912f to 0.981f
    )
    private const val FX_START = 0.142f
    private const val F_PITCH = (0.944f - 0.142f) / 15f
    private const val F_W = F_PITCH * 0.935f

    private fun mainBox(z: Int, sym: String, rowIdx: Int, colIdx: Int): PeriodicElementBox {
        val l = X_START + colIdx * COL_PITCH
        val (t, b) = pRows[rowIdx]
        return PeriodicElementBox(z, sym, l, t, l + COL_W, b)
    }

    private fun fBox(z: Int, sym: String, fRowIdx: Int, fColIdx: Int): PeriodicElementBox {
        val l = FX_START + fColIdx * F_PITCH
        val (t, b) = fRows[fRowIdx]
        return PeriodicElementBox(z, sym, l, t, l + F_W, b)
    }

    val elements: List<PeriodicElementBox> = buildList {
        // Period 1
        add(mainBox(1, "H", 0, 0))
        add(mainBox(2, "He", 0, 17))
        // Period 2
        add(mainBox(3, "Li", 1, 0))
        add(mainBox(4, "Be", 1, 1))
        listOf(5 to "B", 6 to "C", 7 to "N", 8 to "O", 9 to "F", 10 to "Ne").forEachIndexed { i, (z, s) ->
            add(mainBox(z, s, 1, 12 + i))
        }
        // Period 3
        add(mainBox(11, "Na", 2, 0))
        add(mainBox(12, "Mg", 2, 1))
        listOf(13 to "Al", 14 to "Si", 15 to "P", 16 to "S", 17 to "Cl", 18 to "Ar").forEachIndexed { i, (z, s) ->
            add(mainBox(z, s, 2, 12 + i))
        }
        // Period 4
        listOf(
            19 to "K", 20 to "Ca", 21 to "Sc", 22 to "Ti", 23 to "V", 24 to "Cr",
            25 to "Mn", 26 to "Fe", 27 to "Co", 28 to "Ni", 29 to "Cu", 30 to "Zn",
            31 to "Ga", 32 to "Ge", 33 to "As", 34 to "Se", 35 to "Br", 36 to "Kr"
        ).forEachIndexed { c, (z, s) -> add(mainBox(z, s, 3, c)) }
        // Period 5
        listOf(
            37 to "Rb", 38 to "Sr", 39 to "Y", 40 to "Zr", 41 to "Nb", 42 to "Mo",
            43 to "Tc", 44 to "Ru", 45 to "Rh", 46 to "Pd", 47 to "Ag", 48 to "Cd",
            49 to "In", 50 to "Sn", 51 to "Sb", 52 to "Te", 53 to "I", 54 to "Xe"
        ).forEachIndexed { c, (z, s) -> add(mainBox(z, s, 4, c)) }
        // Period 6 (main row, skipping 57-71 placeholder at col 2)
        add(mainBox(55, "Cs", 5, 0))
        add(mainBox(56, "Ba", 5, 1))
        listOf(
            72 to "Hf", 73 to "Ta", 74 to "W", 75 to "Re", 76 to "Os", 77 to "Ir",
            78 to "Pt", 79 to "Au", 80 to "Hg", 81 to "Tl", 82 to "Pb", 83 to "Bi",
            84 to "Po", 85 to "At", 86 to "Rn"
        ).forEachIndexed { i, (z, s) -> add(mainBox(z, s, 5, 3 + i)) }
        // Period 7 (main row, skipping 89-103 placeholder at col 2)
        add(mainBox(87, "Fr", 6, 0))
        add(mainBox(88, "Ra", 6, 1))
        listOf(
            104 to "Rf", 105 to "Db", 106 to "Sg", 107 to "Bh", 108 to "Hs", 109 to "Mt",
            110 to "Ds", 111 to "Rg", 112 to "Cn", 113 to "Nh", 114 to "Fl", 115 to "Mc",
            116 to "Lv", 117 to "Ts", 118 to "Og"
        ).forEachIndexed { i, (z, s) -> add(mainBox(z, s, 6, 3 + i)) }
        // Lanthanides (57..71)
        listOf(
            57 to "La", 58 to "Ce", 59 to "Pr", 60 to "Nd", 61 to "Pm",
            62 to "Sm", 63 to "Eu", 64 to "Gd", 65 to "Tb", 66 to "Dy",
            67 to "Ho", 68 to "Er", 69 to "Tm", 70 to "Yb", 71 to "Lu"
        ).forEachIndexed { i, (z, s) -> add(fBox(z, s, 0, i)) }
        // Actinides (89..103)
        listOf(
            89 to "Ac", 90 to "Th", 91 to "Pa", 92 to "U", 93 to "Np",
            94 to "Pu", 95 to "Am", 96 to "Cm", 97 to "Bk", 98 to "Cf",
            99 to "Es", 100 to "Fm", 101 to "Md", 102 to "No", 103 to "Lr"
        ).forEachIndexed { i, (z, s) -> add(fBox(z, s, 1, i)) }
    }
}

private fun cropElementCard(fullBmp: Bitmap, box: PeriodicElementBox): Bitmap {
    val w = fullBmp.width
    val h = fullBmp.height
    val x = (box.left * w).roundToInt().coerceIn(0, w - 2)
    val y = (box.top * h).roundToInt().coerceIn(0, h - 2)
    val cw = ((box.right - box.left) * w).roundToInt().coerceIn(2, w - x)
    val ch = ((box.bottom - box.top) * h).roundToInt().coerceIn(2, h - y)
    val rawCrop = Bitmap.createBitmap(fullBmp, x, y, cw, ch)

    val outW = 360
    val outH = (outW * ch.toFloat() / cw.toFloat()).roundToInt().coerceAtLeast(180)
    val scaled = Bitmap.createScaledBitmap(rawCrop, outW, outH, true)
    if (scaled !== rawCrop) rawCrop.recycle()

    val rounded = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(rounded)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val rect = RectF(0f, 0f, outW.toFloat(), outH.toFloat())
    canvas.drawRoundRect(rect, 22f, 22f, paint)
    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    canvas.drawBitmap(scaled, 0f, 0f, paint)
    scaled.recycle()
    return rounded
}

@Composable
fun PeriodicTableOverlay(
    onInsertElements: (List<Bitmap>) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var selectedNumbers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val selectedList = remember(selectedNumbers) {
        PeriodicTableData.elements.filter { it.atomicNumber in selectedNumbers }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(65f)
            .background(Color(0xBB0B1628))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume background taps */ }
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .shadow(26.dp, RoundedCornerShape(26.dp), ambientColor = Color(0x552563EB))
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFFF8FBFF), Color(0xFFEAF4FF)))
                )
                .border(1.5.dp, Color.White, RoundedCornerShape(26.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeriodicTableBlueIcon(24.dp)
                    Column {
                        Text(
                            text = "Periodic Table",
                            color = Color(0xFF0F172A),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap any element card to select & insert onto board",
                            color = Color(0xFF475569),
                            fontSize = 11.sp
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Zoom Controls for Teaching (Pinch + Buttons)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "−",
                            color = Color(0xFF0F172A),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    SoundEffects.playClick()
                                    val next = (zoomScale - 0.35f).coerceIn(1f, 4.5f)
                                    zoomScale = next
                                    if (next <= 1.02f) panOffset = Offset.Zero
                                }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "${(zoomScale * 100).roundToInt()}%",
                            color = Color(0xFF2563EB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    SoundEffects.playClick()
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                        Text(
                            text = "+",
                            color = Color(0xFF0F172A),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    SoundEffects.playClick()
                                    zoomScale = (zoomScale + 0.35f).coerceIn(1f, 4.5f)
                                }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (selectedNumbers.isNotEmpty()) {
                        Text(
                            text = "${selectedNumbers.size} selected",
                            color = Color(0xFF1D4ED8),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFDBEAFE))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.dp, Color(0xFFCBD5E1), CircleShape)
                            .clickable {
                                SoundEffects.playClick()
                                onClose()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CloseCrossIcon(Color(0xFF0F172A), 14.dp)
                    }
                }
            }

            // Interactive Zoomable & Pannable Periodic Table Image + Exact Element Card Hitboxes
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var isPanning = false
                            var totalMove = 0f
                            do {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break
                                if (pressed.size >= 2) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val newScale = (zoomScale * zoom).coerceIn(1f, 4.5f)
                                    zoomScale = newScale
                                    if (newScale > 1.02f) {
                                        val maxPanX = size.width * (newScale - 1f) * 0.55f
                                        val maxPanY = size.height * (newScale - 1f) * 0.55f
                                        panOffset = Offset(
                                            (panOffset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + pan.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                    } else {
                                        panOffset = Offset.Zero
                                    }
                                    pressed.forEach { it.consume() }
                                    isPanning = true
                                } else if (zoomScale > 1.05f) {
                                    val ch = pressed.first()
                                    val delta = ch.position - ch.previousPosition
                                    totalMove += abs(delta.x) + abs(delta.y)
                                    if (totalMove > 14f) isPanning = true
                                    if (isPanning) {
                                        val maxPanX = size.width * (zoomScale - 1f) * 0.55f
                                        val maxPanY = size.height * (zoomScale - 1f) * 0.55f
                                        panOffset = Offset(
                                            (panOffset.x + delta.x).coerceIn(-maxPanX, maxPanX),
                                            (panOffset.y + delta.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                        ch.consume()
                                    }
                                }
                            } while (true)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        }
                        .aspectRatio(1672f / 941f)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.2.dp, Color(0xFFBAE6FD), RoundedCornerShape(18.dp))
                ) {
                    val imgW = maxWidth
                    val imgH = maxHeight

                    Image(
                        painter = painterResource(id = R.drawable.periodic_table_bg),
                        contentDescription = "Periodic Table of Elements",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    PeriodicTableData.elements.forEach { el ->
                        val isSel = el.atomicNumber in selectedNumbers
                        val cardW = imgW * (el.right - el.left)
                        val cardH = imgH * (el.bottom - el.top)
                        val cardX = imgW * el.left
                        val cardY = imgH * el.top

                        Box(
                            modifier = Modifier
                                .padding(start = cardX, top = cardY)
                                .size(cardW, cardH)
                                .clip(RoundedCornerShape(6.dp))
                                .then(
                                    if (isSel) {
                                        Modifier
                                            .background(Color(0x280F172A))
                                            .border(3.2.dp, Color(0xFF0F172A), RoundedCornerShape(6.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    SoundEffects.playClick()
                                    selectedNumbers = if (isSel) {
                                        selectedNumbers - el.atomicNumber
                                    } else {
                                        selectedNumbers + el.atomicNumber
                                    }
                                }
                        ) {
                            if (isSel) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(2.dp)
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0F172A)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "✓",
                                        color = Color.White,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Insert / Import (N) Action Bar
        AnimatedVisibility(
            visible = selectedList.isNotEmpty(),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x550F172A))
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFAFFFFFF), Color(0xF0E0F2FE)))
                    )
                    .border(1.5.dp, Color.White, RoundedCornerShape(24.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val previewNames = selectedList.take(4).joinToString(", ") { it.symbol } +
                    if (selectedList.size > 4) " +${selectedList.size - 4}" else ""
                Text(
                    text = "Selected: $previewNames",
                    color = Color(0xFF0F172A),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Clear",
                    color = Color(0xFF475569),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE2E8F0))
                        .clickable {
                            SoundEffects.playClick()
                            selectedNumbers = emptySet()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )

                val actionLabel = if (selectedList.size == 1) {
                    "Insert ${selectedList.first().symbol}"
                } else {
                    "Import (${selectedList.size})"
                }

                Box(
                    modifier = Modifier
                        .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x550284C7))
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8)))
                        )
                        .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(16.dp))
                        .clickable {
                            SoundEffects.playClick()
                            val opts = BitmapFactory.Options().apply { inScaled = false }
                            val fullBmp = BitmapFactory.decodeResource(context.resources, R.drawable.periodic_table_bg, opts)
                            if (fullBmp != null) {
                                val cropped = selectedList.map { cropElementCard(fullBmp, it) }
                                fullBmp.recycle()
                                onInsertElements(cropped)
                            }
                        }
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}


object PeriodicTableHelper {
    private val nameToZ = mapOf(
        "hydrogen" to 1, "helium" to 2, "lithium" to 3, "beryllium" to 4, "boron" to 5,
        "carbon" to 6, "nitrogen" to 7, "oxygen" to 8, "fluorine" to 9, "neon" to 10,
        "sodium" to 11, "magnesium" to 12, "aluminium" to 13, "aluminum" to 13, "silicon" to 14,
        "phosphorus" to 15, "sulfur" to 16, "chlorine" to 17, "argon" to 18, "potassium" to 19,
        "calcium" to 20, "scandium" to 21, "titanium" to 22, "vanadium" to 23, "chromium" to 24,
        "manganese" to 25, "iron" to 26, "cobalt" to 27, "nickel" to 28, "copper" to 29,
        "zinc" to 30, "gallium" to 31, "germanium" to 32, "arsenic" to 33, "selenium" to 34,
        "bromine" to 35, "krypton" to 36, "rubidium" to 37, "strontium" to 38, "yttrium" to 39,
        "zirconium" to 40, "niobium" to 41, "molybdenum" to 42, "technetium" to 43, "ruthenium" to 44,
        "rhodium" to 45, "palladium" to 46, "silver" to 47, "cadmium" to 48, "indium" to 49,
        "tin" to 50, "antimony" to 51, "tellurium" to 52, "iodine" to 53, "xenon" to 54,
        "cesium" to 55, "caesium" to 55, "barium" to 56, "lanthanum" to 57, "cerium" to 58,
        "praseodymium" to 59, "neodymium" to 60, "promethium" to 61, "samarium" to 62, "europium" to 63,
        "gadolinium" to 64, "terbium" to 65, "dysprosium" to 66, "holmium" to 67, "erbium" to 68,
        "thulium" to 69, "ytterbium" to 70, "lutetium" to 71, "hafnium" to 72, "tantalum" to 73,
        "tungsten" to 74, "rhenium" to 75, "osmium" to 76, "iridium" to 77, "platinum" to 78,
        "gold" to 79, "mercury" to 80, "thallium" to 81, "lead" to 82, "bismuth" to 83,
        "polonium" to 84, "astatine" to 85, "radon" to 86, "francium" to 87, "radium" to 88,
        "actinium" to 89, "thorium" to 90, "protactinium" to 91, "uranium" to 92, "neptunium" to 93,
        "plutonium" to 94, "americium" to 95, "curium" to 96, "berkelium" to 97, "californium" to 98,
        "einsteinium" to 99, "fermium" to 100, "mendelevium" to 101, "nobelium" to 102, "lawrencium" to 103,
        "rutherfordium" to 104, "dubnium" to 105, "seaborgium" to 106, "bohrium" to 107, "hassium" to 108,
        "meitnerium" to 109, "darmstadtium" to 110, "roentgenium" to 111, "copernicium" to 112, "nihonium" to 113,
        "flerovium" to 114, "moscovium" to 115, "livermorium" to 116, "tennessine" to 117, "oganesson" to 118
    )

    fun cropElementsByQuery(context: android.content.Context, query: String): List<Pair<String, Bitmap>> {
        val tokens = query.split(",", ";", " ").map { it.trim() }.filter { it.isNotEmpty() }
        val matched = mutableListOf<PeriodicElementBox>()
        for (tok in tokens) {
            val z = tok.toIntOrNull() ?: nameToZ[tok.lowercase()]
            val el = if (z != null) {
                PeriodicTableData.elements.firstOrNull { it.atomicNumber == z }
            } else {
                PeriodicTableData.elements.firstOrNull { it.symbol.equals(tok, ignoreCase = true) }
            }
            if (el != null && matched.none { it.atomicNumber == el.atomicNumber }) {
                matched.add(el)
            }
        }
        if (matched.isEmpty()) return emptyList()
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val fullBmp = BitmapFactory.decodeResource(context.resources, R.drawable.periodic_table_bg, opts) ?: return emptyList()
        return try {
            matched.map { el -> "${el.atomicNumber} ${el.symbol}" to cropElementCard(fullBmp, el) }
        } finally {
            fullBmp.recycle()
        }
    }
}
