package com.rocksky.msboard.ui.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.data.BoardRepository
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

private data class CircleSegmentPt(
    val pt: Offset,
    val color: Color
)

@Composable
fun PerfectCircleBoardOverlay(
    isDarkBoard: Boolean,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var bestScore by remember {
        mutableFloatStateOf(
            BoardRepository.loadConfig(context, "perfect_circle_best").toFloatOrNull() ?: 0f
        )
    }

    val drawnPoints = remember { mutableStateListOf<CircleSegmentPt>() }
    var isDrawing by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var isNewBest by remember { mutableStateOf(false) }
    var liveScore by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Draw a circle around the dot") }
    var hasAttempted by remember { mutableStateOf(false) }

    // Internal tracking for current stroke
    var targetRadius by remember { mutableFloatStateOf(0f) }
    var errSum by remember { mutableFloatStateOf(0f) }
    var jitterSum by remember { mutableFloatStateOf(0f) }
    var prevRelErr by remember { mutableFloatStateOf(0f) }
    var lastAngle by remember { mutableFloatStateOf(0f) }
    var totalSweptRad by remember { mutableFloatStateOf(0f) }
    var tooClose by remember { mutableStateOf(false) }

    fun accuracyColor(relErr: Float): Color {
        return when {
            relErr <= 0.03f -> Color(0xFF22C55E)
            relErr <= 0.08f -> lerp(Color(0xFF22C55E), Color(0xFF84CC16), (relErr - 0.03f) / 0.05f)
            relErr <= 0.14f -> lerp(Color(0xFF84CC16), Color(0xFFFACC15), (relErr - 0.08f) / 0.06f)
            relErr <= 0.22f -> lerp(Color(0xFFFACC15), Color(0xFFF97316), (relErr - 0.14f) / 0.08f)
            else -> lerp(Color(0xFFF97316), Color(0xFFEF4444), ((relErr - 0.22f) / 0.12f).coerceIn(0f, 1f))
        }
    }

    fun scoreColor(pct: Float): Color = when {
        !hasAttempted -> if (isDarkBoard) Color.White else Color(0xFF0F172A)
        pct >= 93f -> Color(0xFF22C55E)
        pct >= 84f -> Color(0xFF84CC16)
        pct >= 72f -> Color(0xFFFACC15)
        pct >= 55f -> Color(0xFFF97316)
        else -> Color(0xFFEF4444)
    }

    fun resetAttempt() {
        drawnPoints.clear()
        isDrawing = false
        isFinished = false
        isNewBest = false
        liveScore = 0f
        hasAttempted = false
        tooClose = false
        targetRadius = 0f
        errSum = 0f
        jitterSum = 0f
        prevRelErr = 0f
        lastAngle = 0f
        totalSweptRad = 0f
        statusText = "Draw a circle around the dot"
    }

    val pulseInf = rememberInfiniteTransition(label = "pc_dot_pulse")
    val dotPulse by pulseInf.animateFloat(
        initialValue = 1f,
        targetValue = 1.38f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pc_pulse_val"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(35f)
    ) {
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }
        val center = Offset(wPx / 2f, hPx / 2f)
        val minRadiusPx = with(density) { 42.dp.toPx() }

        // Full-board drawing canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(wPx, hPx) {
                    detectDragGestures(
                        onDragStart = { start ->
                            drawnPoints.clear()
                            isDrawing = true
                            isFinished = false
                            isNewBest = false
                            hasAttempted = true
                            tooClose = false
                            errSum = 0f
                            jitterSum = 0f
                            prevRelErr = 0f
                            totalSweptRad = 0f

                            val r0 = hypot(start.x - center.x, start.y - center.y)
                            targetRadius = r0
                            lastAngle = atan2(start.y - center.y, start.x - center.x)

                            if (r0 < minRadiusPx) {
                                tooClose = true
                                liveScore = 0f
                                statusText = "Too close to center dot!"
                                drawnPoints.add(CircleSegmentPt(start, Color(0xFFEF4444)))
                            } else {
                                liveScore = 100f
                                statusText = "Keep going..."
                                drawnPoints.add(CircleSegmentPt(start, Color(0xFF22C55E)))
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pt = change.position
                            val r = hypot(pt.x - center.x, pt.y - center.y)
                            val ang = atan2(pt.y - center.y, pt.x - center.x)

                            var dAng = ang - lastAngle
                            while (dAng > PI.toFloat()) dAng -= (2f * PI.toFloat())
                            while (dAng < -PI.toFloat()) dAng += (2f * PI.toFloat())
                            totalSweptRad += dAng
                            lastAngle = ang

                            if (tooClose || r < minRadiusPx * 0.55f) {
                                tooClose = true
                                liveScore = 0f
                                statusText = "Too close to center dot!"
                                drawnPoints.add(CircleSegmentPt(pt, Color(0xFFEF4444)))
                            } else {
                                val relErr = abs(r - targetRadius) / targetRadius.coerceAtLeast(1f)
                                errSum += relErr
                                jitterSum += abs(relErr - prevRelErr)
                                prevRelErr = relErr

                                val n = drawnPoints.size.coerceAtLeast(1)
                                val meanErr = errSum / n
                                val meanJitter = jitterSum / n
                                val computed = (100f - meanErr * 210f - meanJitter * 95f).coerceIn(0f, 100f)
                                liveScore = computed

                                val sweptDeg = abs(totalSweptRad * 180f / PI.toFloat())
                                statusText = when {
                                    sweptDeg >= 335f -> "Almost closed!"
                                    computed >= 92f -> "Super steady!"
                                    computed >= 80f -> "Nice curve!"
                                    else -> "Stay on the radius"
                                }

                                drawnPoints.add(CircleSegmentPt(pt, accuracyColor(relErr)))
                            }
                        },
                        onDragEnd = {
                            isDrawing = false
                            val sweptDeg = abs(totalSweptRad * 180f / PI.toFloat())
                            if (tooClose || drawnPoints.size < 12) {
                                liveScore = 0f
                                statusText = if (tooClose) "Too close to center dot!" else "Draw a bigger circle!"
                                SoundEffects.playClick()
                            } else if (sweptDeg < 285f) {
                                liveScore = (liveScore * (sweptDeg / 360f)).coerceIn(0f, 75f)
                                statusText = "Incomplete circle — go all the way around!"
                                SoundEffects.playClick()
                            } else {
                                // Closure accuracy check between start and end
                                val startPt = drawnPoints.first().pt
                                val endPt = drawnPoints.last().pt
                                val gapRatio = hypot(endPt.x - startPt.x, endPt.y - startPt.y) / targetRadius.coerceAtLeast(1f)
                                val closurePenalty = (gapRatio * 14f).coerceIn(0f, 15f)
                                val finalPct = (liveScore - closurePenalty).coerceIn(0f, 99.9f)
                                liveScore = finalPct

                                if (finalPct > bestScore) {
                                    bestScore = finalPct
                                    isNewBest = true
                                    BoardRepository.saveConfig(context, "perfect_circle_best", String.format(Locale.US, "%.1f", finalPct))
                                    SoundEffects.playWin()
                                } else {
                                    SoundEffects.playClick()
                                }

                                statusText = when {
                                    finalPct >= 96f -> "Incredible perfection!"
                                    finalPct >= 90f -> "Amazing circle!"
                                    finalPct >= 80f -> "Great job!"
                                    finalPct >= 65f -> "Not bad — try again!"
                                    else -> "Keep practicing!"
                                }
                            }
                            isFinished = true
                        },
                        onDragCancel = {
                            isDrawing = false
                            if (hasAttempted && drawnPoints.size >= 8) {
                                isFinished = true
                            } else {
                                resetAttempt()
                            }
                        }
                    )
                }
        ) {
            // Subtle ideal radius ghost guide while drawing
            if (hasAttempted && !tooClose && targetRadius >= minRadiusPx) {
                drawCircle(
                    color = (if (isDarkBoard) Color.White else Color(0xFF0EA5E9)).copy(alpha = 0.14f),
                    radius = targetRadius,
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.2f)
                )
            }

            // Center dot halo + solid core
            val dotColor = if (isDarkBoard) Color(0xFF38BDF8) else Color(0xFF0284C7)
            drawCircle(
                color = dotColor.copy(alpha = 0.22f),
                radius = (if (isDrawing) 14f else 14f * dotPulse),
                center = center
            )
            drawCircle(
                color = dotColor,
                radius = 7.5f,
                center = center
            )
            drawCircle(
                color = Color.White,
                radius = 3f,
                center = center
            )

            // Color-coded user stroke segments
            for (i in 0 until drawnPoints.lastIndex) {
                val p1 = drawnPoints[i]
                val p2 = drawnPoints[i + 1]
                drawLine(
                    color = p2.color,
                    start = p1.pt,
                    end = p2.pt,
                    strokeWidth = 9.5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Center Score + Best Score + Animated Retry/Exit Buttons
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 88.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = if (hasAttempted) String.format(Locale.US, "%.1f%%", liveScore) else "0.0%",
                fontFamily = FontFamily.SansSerif,
                fontSize = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                color = scoreColor(liveScore)
            )

            Text(
                text = statusText,
                fontFamily = FontFamily.SansSerif,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDarkBoard) Color(0xFFCBD5E1) else Color(0xFF475569)
            )

            // Best Score pill (persisted in local storage)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDarkBoard) Color(0x33FFFFFF) else Color(0xD9FFFFFF))
                    .border(
                        1.dp,
                        if (isNewBest) Color(0xFF22C55E) else if (isDarkBoard) Color(0x44FFFFFF) else Color(0xFFCBD5E1),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (bestScore > 0f) String.format(Locale.US, "Best: %.1f%%", bestScore) else "Best: --%",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDarkBoard) Color.White else Color(0xFF0F172A)
                )
                if (isNewBest) {
                    Text(
                        text = "NEW BEST!",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF22C55E)
                    )
                }
            }

            // Animated Retry & Exit buttons after drawing finishes
            AnimatedVisibility(
                visible = isFinished,
                enter = fadeIn(tween(240)) +
                    scaleIn(
                        initialScale = 0.8f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    ) +
                    slideInVertically(tween(260)) { it / 3 },
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
            ) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x400284C7))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), Color(0xFF2563EB))))
                            .border(1.2.dp, Color(0x88FFFFFF), RoundedCornerShape(16.dp))
                            .clickable {
                                SoundEffects.playClick()
                                resetAttempt()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "↻ Retry",
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x40EF4444))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFFEF4444), Color(0xFFDC2626))))
                            .border(1.2.dp, Color(0x88FFFFFF), RoundedCornerShape(16.dp))
                            .clickable {
                                SoundEffects.playClick()
                                onExit()
                            }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "✕ Exit",
                            fontFamily = FontFamily.SansSerif,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Top-Right Corner Red Cross Back Button
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 18.dp)
                .size(42.dp)
                .shadow(10.dp, CircleShape, ambientColor = Color(0x55EF4444))
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFFF87171), Color(0xFFDC2626))))
                .border(1.6.dp, Color.White, CircleShape)
                .clickable {
                    SoundEffects.playClick()
                    onExit()
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(16.dp)) {
                drawLine(
                    color = Color.White,
                    start = Offset(2f, 2f),
                    end = Offset(size.width - 2f, size.height - 2f),
                    strokeWidth = 3.6f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(size.width - 2f, 2f),
                    end = Offset(2f, size.height - 2f),
                    strokeWidth = 3.6f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
