package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rocksky.msboard.audio.SoundEffects
import kotlin.math.roundToInt

enum class MoreToolId {
    CALCULATOR,
    IMPORT,
    STOPWATCH,
    POINTS_COUNTER,
    MAPS,
    GAME,
    DICE_ROLLER,
    RANDOM_PICKER,
    BROWSER,
    CAPTURE_SCREEN,
    PERFECT_CIRCLE,
    PERIODIC_TABLE,
    SCIENCE_LAB
}

/**
 * Shared compact, bounded, white/light-blue frosted glass floating popup window.
 * Draggable from its top header, clamped inside screen boundaries, and never blocks the board.
 */
@Composable
fun DraggableToolWindow(
    title: String,
    width: Dp,
    height: Dp? = null,
    initialX: Float = 80f,
    initialY: Float = 44f,
    zOrder: Float = 30f,
    headerIcon: @Composable () -> Unit,
    onClose: () -> Unit,
    headerExtra: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val screenWPx = with(density) { config.screenWidthDp.dp.toPx() }
    val screenHPx = with(density) { config.screenHeightDp.dp.toPx() }
    val winWPx = with(density) { width.toPx() }
    val winHPx = with(density) { (height ?: 380.dp).toPx() }

    val maxX = (screenWPx - winWPx - 12f).coerceAtLeast(16f)
    val maxY = (screenHPx - winHPx - 84f).coerceAtLeast(16f)

    var posX by remember { mutableStateOf(initialX.coerceIn(12f, maxX)) }
    var posY by remember { mutableStateOf(initialY.coerceIn(12f, maxY)) }

    val cardModifier = Modifier
        .zIndex(zOrder)
        .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
        .width(width)
        .let { if (height != null) it.height(height) else it }
        .shadow(20.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x402563EB))
        .clip(RoundedCornerShape(22.dp))
        .background(
            Brush.verticalGradient(
                listOf(Color(0xF7FFFFFF), Color(0xECF0F6FF), Color(0xE8E6F0FF))
            )
        )
        .border(
            1.4.dp,
            Brush.verticalGradient(listOf(Color.White, Color(0x9993C5FD))),
            RoundedCornerShape(22.dp)
        )

    Column(modifier = cardModifier) {
        // Draggable Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xCCEEF5FF), Color(0xCCE0ECFF))
                    )
                )
                .pointerInput(screenWPx, screenHPx, winWPx, winHPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        posX = (posX + dragAmount.x).coerceIn(10f, maxX)
                        posY = (posY + dragAmount.y).coerceIn(10f, maxY)
                    }
                }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            headerIcon()
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                color = Color(0xFF0F172A),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (headerExtra != null) {
                headerExtra()
                Spacer(Modifier.width(6.dp))
            }
            // Close X button
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, Color(0xFFDBEAFE), CircleShape)
                    .clickable {
                        SoundEffects.playClick()
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                CloseCrossIcon(Color(0xFF1E293B), 12.dp)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0x6693C5FD))
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (height != null) it.weight(1f) else it }
                .padding(12.dp),
            content = content
        )
    }
}

/**
 * Matches the reference screenshot (1000391110.png):
 * Frosted white+blue glassmorphism card with 4-square blue icon + "More Tools" + X,
 * 2x4 grid (Calculator, Import, Stopwatch, Points Counter, Maps, Game, Dice Roller, Random Picker),
 * and full-width Capture Screen button at the bottom.
 */
@Composable
fun MoreToolsMenuPopover(
    onSelectTool: (MoreToolId) -> Unit,
    onEditTools: () -> Unit = {},
    onClose: () -> Unit
) {
    val cfg = LocalConfiguration.current
    val maxPopupHeight = (cfg.screenHeightDp - 104).coerceIn(220, 460).dp
    val maxPopupWidth = (cfg.screenWidthDp - 24).coerceIn(280, 472).dp
    Column(
        modifier = Modifier
            .widthIn(max = maxPopupWidth)
            .width(472.dp)
            .heightIn(max = maxPopupHeight)
            .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = Color(0x382563EB))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF6FFFFFF), Color(0xECF1F6FF), Color(0xE8E8F1FF))
                )
            )
            .border(
                1.4.dp,
                Brush.verticalGradient(listOf(Color.White, Color(0x9993C5FD))),
                RoundedCornerShape(24.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FourSquaresBlueIcon(26.dp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "More Tools",
                color = Color(0xFF0F172A),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .shadow(4.dp, RoundedCornerShape(12.dp), ambientColor = Color(0x330284C7))
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFFE0F2FE), Color(0xFFDBEAFE))))
                    .border(1.dp, Color(0xFF93C5FD), RoundedCornerShape(12.dp))
                    .clickable {
                        SoundEffects.playClick()
                        onEditTools()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Edit Tools",
                    color = Color(0xFF0369A1),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .shadow(5.dp, CircleShape, ambientColor = Color(0x22000000))
                    .clip(CircleShape)
                    .background(Color(0xFFF8FAFC))
                    .border(1.dp, Color.White, CircleShape)
                    .clickable {
                        SoundEffects.playClick()
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                CloseCrossIcon(Color(0xFF1E293B), 14.dp)
            }
        }

        // Scrollable Tools Body so bottom tools are always reachable on compact screens
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
        // Row 1: Calculator, Import, Stopwatch, Points Counter
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MoreToolTile("Calculator", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.CALCULATOR)
            }) { CalculatorBlueIcon(30.dp) }

            MoreToolTile("Import", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.IMPORT)
            }) { ImportFolderBlueIcon(30.dp) }

            MoreToolTile("Stopwatch", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.STOPWATCH)
            }) { StopwatchBlueIcon(30.dp) }

            MoreToolTile("Points\nCounter", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.POINTS_COUNTER)
            }) { TrophyPointsBlueIcon(30.dp) }
        }

        // Row 2: Maps, Game, Dice Roller, Random Picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MoreToolTile("Maps", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.MAPS)
            }) { MapsPinBlueIcon(30.dp) }

            MoreToolTile("MsGame", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.GAME)
            }) { GamepadBlueIcon(30.dp) }

            MoreToolTile("Dice Roller", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.DICE_ROLLER)
            }) { DiceBlueIcon(30.dp) }

            MoreToolTile("Random\nPicker", Modifier.weight(1f), {
                SoundEffects.playClick()
                onSelectTool(MoreToolId.RANDOM_PICKER)
            }) { RandomCubeBlueIcon(30.dp) }
        }

        // Periodic Table + Science Lab 3D Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .shadow(5.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x282563EB))
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFE0F2FE), Color(0xFFDBEAFE)))
                    )
                    .border(1.2.dp, Color.White, RoundedCornerShape(16.dp))
                    .clickable {
                        SoundEffects.playClick()
                        onSelectTool(MoreToolId.PERIODIC_TABLE)
                    }
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PeriodicTableBlueIcon(20.dp)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Periodic Table",
                    color = Color(0xFF0F172A),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .shadow(5.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x300EA5E9))
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.horizontalGradient(listOf(Color(0xFFDBEAFE), Color(0xFFE0E7FF)))
                    )
                    .border(1.2.dp, Color.White, RoundedCornerShape(16.dp))
                    .clickable {
                        SoundEffects.playClick()
                        onSelectTool(MoreToolId.SCIENCE_LAB)
                    }
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScienceLabBlueIcon(21.dp)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Science Lab 3D",
                    color = Color(0xFF0F172A),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Bottom Row: Browser + Perfect Circle + Capture Screen
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(0.9f)
                    .height(48.dp)
                    .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x1E2563EB))
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xEBF1F6FF)))
                    )
                    .border(1.1.dp, Color.White, RoundedCornerShape(16.dp))
                    .clickable {
                        SoundEffects.playClick()
                        onSelectTool(MoreToolId.BROWSER)
                    }
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrowserGlobeBlueIcon(22.dp)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Browser",
                    color = Color(0xFF0F172A),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x1E2563EB))
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xEBF1F6FF)))
                    )
                    .border(1.1.dp, Color.White, RoundedCornerShape(16.dp))
                    .clickable {
                        SoundEffects.playClick()
                        onSelectTool(MoreToolId.PERFECT_CIRCLE)
                    }
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PerfectCircleBlueIcon(22.dp)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Perfect Circle",
                    color = Color(0xFF0F172A),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x1E2563EB))
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xEBF1F6FF)))
                    )
                    .border(1.1.dp, Color.White, RoundedCornerShape(16.dp))
                    .clickable {
                        SoundEffects.playClick()
                        onSelectTool(MoreToolId.CAPTURE_SCREEN)
                    }
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CaptureScreenBlueIcon(22.dp)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Capture",
                    color = Color(0xFF0F172A),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

        }
        }
    }
}

@Composable
private fun MoreToolTile(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .height(82.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x1E2563EB))
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xECF1F6FF)))
            )
            .border(1.1.dp, Color.White, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon()
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = Color(0xFF0F172A),
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

// ==========================================
// Custom Blue 3D Glass Vector Icons
// ==========================================

@Composable
fun CloseCrossIcon(tint: Color, size: Dp = 14.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val p = this.size.minDimension * 0.2f
        val m = this.size.minDimension - p
        drawLine(tint, Offset(p, p), Offset(m, m), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(tint, Offset(m, p), Offset(p, m), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun FourSquaresBlueIcon(size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.minDimension
        val box = w * 0.42f
        val gap = w * 0.14f
        val brush = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8)))
        drawRoundRect(brush, Offset(0f, 0f), Size(box, box), CornerRadius(w * 0.12f))
        drawRoundRect(brush, Offset(box + gap, 0f), Size(box, box), CornerRadius(w * 0.12f))
        drawRoundRect(brush, Offset(0f, box + gap), Size(box, box), CornerRadius(w * 0.12f))
        drawRoundRect(
            color = Color(0xFF2563EB),
            topLeft = Offset(box + gap + 1.5f, box + gap + 1.5f),
            size = Size(box - 3f, box - 3f),
            cornerRadius = CornerRadius(w * 0.12f),
            style = Stroke(width = w * 0.11f)
        )
    }
}

@Composable
fun CalculatorBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val padX = w * 0.16f
        val padY = h * 0.08f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
            topLeft = Offset(padX, padY),
            size = Size(w - padX * 2, h - padY * 2),
            cornerRadius = CornerRadius(w * 0.14f)
        )
        drawRoundRect(
            color = Color(0xFFDBEAFE),
            topLeft = Offset(padX + w * 0.1f, padY + h * 0.1f),
            size = Size(w - padX * 2 - w * 0.2f, h * 0.2f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        val startX = padX + w * 0.11f
        val startY = padY + h * 0.37f
        val cell = w * 0.13f
        val gap = w * 0.06f
        for (r in 0..2) {
            for (c in 0..2) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(startX + c * (cell + gap), startY + r * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(w * 0.03f)
                )
            }
        }
    }
}

@Composable
fun ImportFolderBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.1f, h * 0.25f)
            lineTo(w * 0.42f, h * 0.25f)
            lineTo(w * 0.52f, h * 0.34f)
            lineTo(w * 0.9f, h * 0.34f)
            lineTo(w * 0.9f, h * 0.84f)
            lineTo(w * 0.1f, h * 0.84f)
            close()
        }
        drawPath(path, Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
        // Down arrow
        drawLine(Color.White, Offset(w * 0.5f, h * 0.44f), Offset(w * 0.5f, h * 0.72f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.37f, h * 0.6f), Offset(w * 0.5f, h * 0.73f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.63f, h * 0.6f), Offset(w * 0.5f, h * 0.73f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun StopwatchBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.34f
        val c = Offset(w * 0.5f, h * 0.56f)
        drawLine(Color(0xFF1D4ED8), Offset(w * 0.38f, h * 0.12f), Offset(w * 0.62f, h * 0.12f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
        drawLine(Color(0xFF1D4ED8), Offset(w * 0.5f, h * 0.12f), Offset(w * 0.5f, h * 0.24f), strokeWidth = w * 0.09f)
        drawCircle(Color(0xFF2563EB), r, c, style = Stroke(width = w * 0.1f))
        drawCircle(Color(0xFFDBEAFE), r - w * 0.06f, c)
        drawLine(Color(0xFF1D4ED8), c, Offset(c.x, c.y - r * 0.56f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(Color(0xFF3B82F6), c, Offset(c.x + r * 0.45f, c.y + r * 0.2f), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
    }
}

@Composable
fun TrophyPointsBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cup = Path().apply {
            moveTo(w * 0.28f, h * 0.16f)
            lineTo(w * 0.72f, h * 0.16f)
            lineTo(w * 0.66f, h * 0.52f)
            quadraticBezierTo(w * 0.5f, h * 0.66f, w * 0.34f, h * 0.52f)
            close()
        }
        drawPath(cup, Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
        drawArc(
            color = Color(0xFF2563EB),
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.2f, h * 0.24f),
            style = Stroke(width = w * 0.07f)
        )
        drawArc(
            color = Color(0xFF2563EB),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.66f, h * 0.22f),
            size = Size(w * 0.2f, h * 0.24f),
            style = Stroke(width = w * 0.07f)
        )
        drawLine(Color(0xFF1D4ED8), Offset(w * 0.5f, h * 0.58f), Offset(w * 0.5f, h * 0.78f), strokeWidth = w * 0.1f)
        drawRoundRect(Color(0xFF1D4ED8), Offset(w * 0.3f, h * 0.78f), Size(w * 0.4f, h * 0.1f), CornerRadius(4f))
    }
}

@Composable
fun MapsPinBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val mapPath = Path().apply {
            moveTo(w * 0.1f, h * 0.28f)
            lineTo(w * 0.36f, h * 0.2f)
            lineTo(w * 0.64f, h * 0.3f)
            lineTo(w * 0.9f, h * 0.22f)
            lineTo(w * 0.9f, h * 0.78f)
            lineTo(w * 0.64f, h * 0.86f)
            lineTo(w * 0.36f, h * 0.76f)
            lineTo(w * 0.1f, h * 0.84f)
            close()
        }
        drawPath(mapPath, Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFF1D4ED8))))
        drawLine(Color(0x99FFFFFF), Offset(w * 0.36f, h * 0.2f), Offset(w * 0.36f, h * 0.76f), strokeWidth = 2f)
        drawLine(Color(0x99FFFFFF), Offset(w * 0.64f, h * 0.3f), Offset(w * 0.64f, h * 0.86f), strokeWidth = 2f)
        drawCircle(Color(0xFF1E40AF), w * 0.17f, Offset(w * 0.68f, h * 0.32f))
        drawCircle(Color.White, w * 0.07f, Offset(w * 0.68f, h * 0.32f))
    }
}

@Composable
fun GamepadBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
            topLeft = Offset(w * 0.1f, h * 0.26f),
            size = Size(w * 0.8f, h * 0.48f),
            cornerRadius = CornerRadius(w * 0.24f)
        )
        // D-pad
        drawLine(Color.White, Offset(w * 0.24f, h * 0.5f), Offset(w * 0.38f, h * 0.5f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(w * 0.31f, h * 0.43f), Offset(w * 0.31f, h * 0.57f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
        // Buttons
        drawCircle(Color.White, w * 0.05f, Offset(w * 0.65f, h * 0.45f))
        drawCircle(Color.White, w * 0.05f, Offset(w * 0.75f, h * 0.54f))
    }
}

@Composable
fun DiceBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            cornerRadius = CornerRadius(w * 0.16f)
        )
        val dotR = w * 0.06f
        drawCircle(Color.White, dotR, Offset(w * 0.33f, h * 0.33f))
        drawCircle(Color.White, dotR, Offset(w * 0.67f, h * 0.33f))
        drawCircle(Color.White, dotR, Offset(w * 0.5f, h * 0.5f))
        drawCircle(Color.White, dotR, Offset(w * 0.33f, h * 0.67f))
        drawCircle(Color.White, dotR, Offset(w * 0.67f, h * 0.67f))
    }
}

@Composable
fun RandomCubeBlueIcon(size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val top = Path().apply {
            moveTo(w * 0.5f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.32f)
            lineTo(w * 0.5f, h * 0.5f)
            lineTo(w * 0.14f, h * 0.32f)
            close()
        }
        val left = Path().apply {
            moveTo(w * 0.14f, h * 0.32f)
            lineTo(w * 0.5f, h * 0.5f)
            lineTo(w * 0.5f, h * 0.86f)
            lineTo(w * 0.14f, h * 0.68f)
            close()
        }
        val right = Path().apply {
            moveTo(w * 0.86f, h * 0.32f)
            lineTo(w * 0.5f, h * 0.5f)
            lineTo(w * 0.5f, h * 0.86f)
            lineTo(w * 0.86f, h * 0.68f)
            close()
        }
        drawPath(top, Color(0xFF60A5FA))
        drawPath(left, Color(0xFF2563EB))
        drawPath(right, Color(0xFF1D4ED8))
        drawCircle(Color.White, w * 0.055f, Offset(w * 0.32f, h * 0.58f))
        drawCircle(Color.White, w * 0.055f, Offset(w * 0.68f, h * 0.58f))
    }
}

@Composable
fun CaptureScreenBlueIcon(size: Dp = 24.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = Color(0xFF1D4ED8),
            topLeft = Offset(w * 0.1f, h * 0.15f),
            size = Size(w * 0.8f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.1f),
            style = Stroke(width = w * 0.09f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFF2563EB))),
            topLeft = Offset(w * 0.18f, h * 0.23f),
            size = Size(w * 0.64f, h * 0.4f),
            cornerRadius = CornerRadius(w * 0.06f)
        )
        drawLine(Color(0xFF1D4ED8), Offset(w * 0.5f, h * 0.71f), Offset(w * 0.5f, h * 0.86f), strokeWidth = w * 0.1f)
        drawLine(Color(0xFF1D4ED8), Offset(w * 0.3f, h * 0.86f), Offset(w * 0.7f, h * 0.86f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
    }
}

@Composable
private fun PerfectCircleBlueIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension * 0.39f
        drawCircle(
            brush = Brush.sweepGradient(
                listOf(Color(0xFF22C55E), Color(0xFF38BDF8), Color(0xFF2563EB), Color(0xFF22C55E))
            ),
            radius = r,
            center = c,
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
        drawCircle(
            color = Color(0xFF2563EB),
            radius = 2.8f,
            center = c
        )
    }
}

@Composable
fun PeriodicTableBlueIcon(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val r = w * 0.08f
        val blue = Color(0xFF2563EB)
        val cyan = Color(0xFF0EA5E9)
        drawRoundRect(blue, Offset(w * 0.1f, h * 0.16f), Size(w * 0.18f, h * 0.68f), CornerRadius(r, r))
        drawRoundRect(cyan, Offset(w * 0.32f, h * 0.36f), Size(w * 0.36f, h * 0.48f), CornerRadius(r, r))
        drawRoundRect(blue, Offset(w * 0.72f, h * 0.16f), Size(w * 0.18f, h * 0.68f), CornerRadius(r, r))
    }
}
