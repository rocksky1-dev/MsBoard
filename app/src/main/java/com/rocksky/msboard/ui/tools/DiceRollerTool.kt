package com.rocksky.msboard.ui.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun DiceRollerToolWindow(onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var diceCount by remember { mutableStateOf(2) }
    var values by remember { mutableStateOf(listOf(4, 6)) }
    var isRolling by remember { mutableStateOf(false) }
    var spinCount by remember { mutableStateOf(0) }

    val rotation by animateFloatAsState(
        targetValue = spinCount * 360f,
        animationSpec = tween(durationMillis = 480),
        label = "dice_spin"
    )

    fun rollDice() {
        if (isRolling) return
        isRolling = true
        spinCount++
        SoundEffects.playDiceRoll()
        scope.launch {
            repeat(7) {
                values = List(diceCount) { Random.nextInt(1, 7) }
                delay(55L)
            }
            values = List(diceCount) { Random.nextInt(1, 7) }
            isRolling = false
        }
    }

    DraggableToolWindow(
        title = "Dice Roller",
        width = 300.dp,
        initialX = 420f,
        initialY = 60f,
        headerIcon = { DiceBlueIcon(20.dp) },
        onClose = onClose
    ) {
        // Dice count selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dice:", color = Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            (1..4).forEach { cnt ->
                val sel = diceCount == cnt
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) Color(0xFF2563EB) else Color.White)
                        .border(1.dp, if (sel) Color(0xFF1D4ED8) else Color(0xFFCBD5E1), RoundedCornerShape(9.dp))
                        .clickable {
                            SoundEffects.playClick()
                            diceCount = cnt
                            values = List(cnt) { Random.nextInt(1, 7) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$cnt",
                        color = if (sel) Color.White else Color(0xFF0F172A),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Animated Dice Faces
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0F172A))
                .padding(vertical = 18.dp, horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            values.take(diceCount).forEach { face ->
                DieFaceCanvas(
                    value = face,
                    modifier = Modifier
                        .size(54.dp)
                        .rotate(if (isRolling) rotation else 0f)
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // Total score display
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Total Score", color = Color(0xFF475569), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "${values.take(diceCount).sum()}",
                color = Color(0xFF1D4ED8),
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Spacer(Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .shadow(6.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                .clickable { rollDice() },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isRolling) "Rolling..." else "Roll Dice",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DieFaceCanvas(value: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.2f)
        )
        drawRoundRect(
            color = Color(0xFF93C5FD),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.2f),
            style = Stroke(width = 2.5f)
        )
        val p1 = 0.26f
        val p2 = 0.50f
        val p3 = 0.74f
        val pips = when (value) {
            1 -> listOf(p2 to p2)
            2 -> listOf(p1 to p1, p3 to p3)
            3 -> listOf(p1 to p1, p2 to p2, p3 to p3)
            4 -> listOf(p1 to p1, p3 to p1, p1 to p3, p3 to p3)
            5 -> listOf(p1 to p1, p3 to p1, p2 to p2, p1 to p3, p3 to p3)
            else -> listOf(p1 to p1, p3 to p1, p1 to p2, p3 to p2, p1 to p3, p3 to p3)
        }
        val dotColor = if (value == 1) Color(0xFFDC2626) else Color(0xFF0F172A)
        val r = w * 0.085f
        pips.forEach { (px, py) ->
            drawCircle(dotColor, r, Offset(w * px, h * py))
        }
    }
}
