package com.rocksky.msboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    val cardScale = remember { Animatable(0.92f) }
    val cardAlpha = remember { Animatable(0f) }
    val writeProgress = remember { Animatable(0f) }
    val underlineProgress = remember { Animatable(0f) }
    var showTagline by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch { cardAlpha.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing)) }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(180L)
        // Pen-writing reveal across "MsBoard"
        writeProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
        )
        // Quick underline sweep & subtitle reveal
        launch {
            underlineProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        showTagline = true
        delay(680L)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFF8FAFC), Color(0xFFEFF6FF), Color(0xFFE0F2FE))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Compact, clean frosted-glass splash card
        Column(
            modifier = Modifier
                .width(350.dp)
                .scale(cardScale.value)
                .alpha(cardAlpha.value)
                .shadow(20.dp, RoundedCornerShape(26.dp), ambientColor = Color(0xFF1D4ED8).copy(alpha = 0.14f))
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.White, Color(0xFFF8FBFF))
                    )
                )
                .border(1.2.dp, Color(0xFFBFDBFE), RoundedCornerShape(26.dp))
                .padding(horizontal = 28.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.msboard_logo),
                    contentDescription = "MsBoard Logo",
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Spacer(modifier = Modifier.width(14.dp))

                // Handwriting reveal container for "MsBoard"
                var textWidthPx by remember { mutableStateOf(0) }
                val density = LocalDensity.current

                Box(
                    modifier = Modifier
                        .height(44.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    // Measure full width invisibly first
                    Text(
                        text = "MsBoard",
                        color = Color.Transparent,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.onSizeChanged { textWidthPx = it.width }
                    )

                    // Progressive left-to-right clip simulating handwriting reveal
                    val revealedWidthDp = with(density) { (textWidthPx * writeProgress.value).toDp() }
                    Box(
                        modifier = Modifier
                            .width(revealedWidthDp)
                            .clipToBounds()
                    ) {
                        Text(
                            text = "MsBoard",
                            color = Color(0xFF0F172A),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Sleek animated stylus nib gliding as it writes
                    if (writeProgress.value in 0.01f..0.98f && textWidthPx > 0) {
                        val penX = (textWidthPx * writeProgress.value).roundToInt()
                        val wobbleY = (sin(writeProgress.value * PI * 7.0) * 5.0).roundToInt()
                        Canvas(
                            modifier = Modifier.matchParentSize()
                        ) {
                            val tipX = penX.toFloat()
                            val tipY = size.height * 0.72f + wobbleY
                            // Pen nib + sleek blue barrel
                            val barrel = Path().apply {
                                moveTo(tipX, tipY)
                                lineTo(tipX + 6f, tipY - 14f)
                                lineTo(tipX + 18f, tipY - 34f)
                                lineTo(tipX + 24f, tipY - 30f)
                                lineTo(tipX + 12f, tipY - 10f)
                                close()
                            }
                            drawPath(barrel, color = Color(0xFF2563EB))
                            drawPath(
                                barrel,
                                color = Color(0xFF1E3A8A),
                                style = Stroke(width = 1.5f, join = StrokeJoin.Round)
                            )
                            drawCircle(
                                color = Color(0xFF60A5FA),
                                radius = 3.2f,
                                center = Offset(tipX, tipY)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Clean ink underline sweep
            Canvas(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(3.dp)
            ) {
                val activeW = size.width * underlineProgress.value
                if (activeW > 0f) {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0xFF2563EB), Color(0xFF38BDF8), Color(0xFF2563EB))
                        ),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(activeW, size.height / 2f),
                        strokeWidth = 5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedVisibility(
                visible = showTagline,
                enter = fadeIn(tween(340)) + slideInVertically(tween(340)) { it / 2 }
            ) {
                Text(
                    text = "Future of Education",
                    color = Color(0xFF2563EB),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp
                )
            }
        }
    }
}
