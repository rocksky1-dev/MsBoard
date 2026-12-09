package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

private data class Spark2(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

private fun MutableList<Spark2>.burst(x: Float, y: Float, color: Color, count: Int = 10) {
    repeat(count) {
        val a = Random.nextFloat() * 6.283f
        val s = Random.nextFloat() * 0.015f + 0.004f
        add(Spark2(x, y, cos(a) * s, sin(a) * s, 1f, color))
    }
}

private fun MutableList<Spark2>.tick() {
    val it = listIterator()
    while (it.hasNext()) {
        val p = it.next()
        p.x += p.vx
        p.y += p.vy
        p.life -= 0.06f
        if (p.life <= 0f) it.remove()
    }
}

// ==========================================
// 6. SPACE SHOOTER (Starfield + Dual Lasers + Explosions + 3 Shields)
// ==========================================
@Composable
fun SpaceShooterGameView(difficulty: GameDifficulty) {
    data class Bolt(var x: Float, var y: Float)
    data class Enemy(var x: Float, var y: Float, var vx: Float, val speed: Float, var hp: Int)

    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var shields by remember { mutableStateOf(3) }
    var shipX by remember { mutableStateOf(0.5f) }
    val bolts = remember { mutableStateListOf<Bolt>() }
    val enemies = remember { mutableStateListOf<Enemy>() }
    val sparks = remember { mutableStateListOf<Spark2>() }
    val stars = remember { List(28) { Offset(Random.nextFloat(), Random.nextFloat()) } }
    var starOffset by remember { mutableStateOf(0f) }

    fun reset() {
        shipX = 0.5f
        bolts.clear()
        enemies.clear()
        sparks.clear()
        score = 0
        shields = 3
        state = GameState.PLAYING
    }

    LaunchedEffect(state, difficulty) {
        var tick = 0
        while (state == GameState.PLAYING) {
            delay(18L)
            tick++
            starOffset = (starOffset + 0.005f) % 1f
            sparks.tick()
            if (tick % 11 == 0) {
                if (score >= 100) {
                    bolts.add(Bolt(shipX - 0.025f, 0.81f))
                    bolts.add(Bolt(shipX + 0.025f, 0.81f))
                } else {
                    bolts.add(Bolt(shipX, 0.80f))
                }
                SoundEffects.playShoot()
            }
            if (tick % (25 / difficulty.speedMult).toInt().coerceAtLeast(11) == 0) {
                val strong = score >= 80 && Random.nextFloat() < 0.3f
                enemies.add(
                    Enemy(
                        x = Random.nextFloat() * 0.84f + 0.08f,
                        y = -0.05f,
                        vx = if (strong) (if (Random.nextBoolean()) 0.004f else -0.004f) else 0f,
                        speed = (0.005f + score * 0.000012f) * difficulty.speedMult,
                        hp = if (strong) 2 else 1
                    )
                )
            }
            val bIter = bolts.listIterator()
            while (bIter.hasNext()) {
                val b = bIter.next()
                b.y -= 0.026f
                if (b.y < -0.05f) bIter.remove()
            }
            val eIter = enemies.listIterator()
            while (eIter.hasNext()) {
                val e = eIter.next()
                e.y += e.speed
                e.x = (e.x + e.vx).coerceIn(0.06f, 0.94f)
                if (e.x <= 0.06f || e.x >= 0.94f) e.vx = -e.vx

                val hitBolt = bolts.firstOrNull { b -> abs(b.x - e.x) < 0.055f && abs(b.y - e.y) < 0.06f }
                if (hitBolt != null) {
                    bolts.remove(hitBolt)
                    e.hp--
                    if (e.hp <= 0) {
                        sparks.burst(e.x, e.y, Color(0xFFF59E0B), 10)
                        eIter.remove()
                        score += 10
                        SoundEffects.playExplosion()
                    } else {
                        sparks.burst(e.x, e.y, Color(0xFF38BDF8), 4)
                        SoundEffects.playBounce()
                    }
                    continue
                }
                if (e.y > 0.98f || (abs(e.x - shipX) < 0.065f && e.y > 0.79f)) {
                    eIter.remove()
                    shields--
                    sparks.burst(shipX, 0.85f, Color(0xFFEF4444), 14)
                    SoundEffects.playHit()
                    if (shields <= 0) {
                        SoundEffects.playGameOver()
                        state = GameState.GAME_OVER
                        break
                    }
                }
            }
        }
    }

    GameShell(
        gameId = GameId.SPACE,
        score = score,
        state = state,
        extraHud = "Shield: $shields",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        shipX = (change.position.x / size.width).coerceIn(0.08f, 0.92f)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF040814), Offset.Zero, Size(w, h))
            stars.forEach { st ->
                val sy = ((st.y + starOffset) % 1f) * h
                drawCircle(Color(0x88E2E8F0), 1.8f, Offset(st.x * w, sy))
            }
            bolts.forEach { b ->
                drawRoundRect(Color(0xFF38BDF8), Offset(b.x * w - 2.5f, b.y * h), Size(5f, 15f), CornerRadius(3f))
            }
            enemies.forEach { e ->
                drawRoundRect(
                    if (e.hp > 1) Color(0xFFA855F7) else Color(0xFFEF4444),
                    Offset(e.x * w - 15f, e.y * h - 10f),
                    Size(30f, 20f),
                    CornerRadius(6f)
                )
            }
            val ship = Path().apply {
                moveTo(shipX * w, h * 0.79f)
                lineTo(shipX * w + 20f, h * 0.92f)
                lineTo(shipX * w, h * 0.88f)
                lineTo(shipX * w - 20f, h * 0.92f)
                close()
            }
            drawPath(ship, Color(0xFF22D3EE))
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 4f, Offset(sp.x * w, sp.y * h))
            }
        }
    }
}

// ==========================================
// 7. CAR RACING (Smooth Lane Glide + Coins + 3 Lives)
// ==========================================
@Composable
fun CarRacingGameView(difficulty: GameDifficulty) {
    data class Traffic(val lane: Int, var y: Float, val color: Color)
    data class RoadCoin(val lane: Int, var y: Float)

    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var lives by remember { mutableStateOf(3) }
    var targetLane by remember { mutableStateOf(1) }
    var smoothLane by remember { mutableStateOf(1f) }
    val traffic = remember { mutableStateListOf<Traffic>() }
    val coins = remember { mutableStateListOf<RoadCoin>() }
    val sparks = remember { mutableStateListOf<Spark2>() }
    var roadOffset by remember { mutableStateOf(0f) }

    fun reset() {
        targetLane = 1
        smoothLane = 1f
        traffic.clear()
        coins.clear()
        sparks.clear()
        score = 0
        lives = 3
        state = GameState.PLAYING
    }

    LaunchedEffect(state, difficulty) {
        var tick = 0
        val colors = listOf(Color(0xFFF59E0B), Color(0xFF38BDF8), Color(0xFF10B981), Color(0xFFA855F7))
        while (state == GameState.PLAYING) {
            delay(18L)
            tick++
            sparks.tick()
            smoothLane += (targetLane - smoothLane) * 0.25f
            val spd = (0.013f + score * 0.000012f) * difficulty.speedMult
            roadOffset = (roadOffset + spd * 2f) % 0.2f
            if (tick % (34 / difficulty.speedMult).toInt().coerceAtLeast(16) == 0) {
                val lane = Random.nextInt(0, 3)
                traffic.add(Traffic(lane, -0.14f, colors.random()))
                if (Random.nextFloat() < 0.45f) {
                    val coinLane = (lane + Random.nextInt(1, 3)) % 3
                    coins.add(RoadCoin(coinLane, -0.10f))
                }
            }
            val cIter = coins.listIterator()
            while (cIter.hasNext()) {
                val c = cIter.next()
                c.y += spd
                if (abs(c.lane - smoothLane) < 0.45f && c.y in 0.72f..0.90f) {
                    cIter.remove()
                    score += 15
                    SoundEffects.playPowerup()
                } else if (c.y > 1.05f) cIter.remove()
            }
            val iter = traffic.listIterator()
            while (iter.hasNext()) {
                val t = iter.next()
                t.y += spd
                if (abs(t.lane - smoothLane) < 0.45f && t.y > 0.68f && t.y < 0.91f) {
                    iter.remove()
                    lives--
                    sparks.burst(0.2f + (smoothLane + 0.5f) * 0.2f, 0.80f, Color(0xFFEF4444), 14)
                    SoundEffects.playExplosion()
                    if (lives <= 0) {
                        SoundEffects.playGameOver()
                        state = GameState.GAME_OVER
                        break
                    }
                }
                if (t.y > 1.05f) {
                    iter.remove()
                    score += 10
                    SoundEffects.playScore()
                }
            }
        }
    }

    GameShell(
        gameId = GameId.CAR_RACE,
        score = score,
        state = state,
        extraHud = "♥ $lives • Tap L/R",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        if (state == GameState.PLAYING) {
                            SoundEffects.playClick()
                            targetLane = if (tap.x < size.width / 2f) (targetLane - 1).coerceAtLeast(0)
                            else (targetLane + 1).coerceAtMost(2)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val roadL = w * 0.2f
            val roadW = w * 0.6f
            drawRect(Color(0xFF14532D), Offset.Zero, Size(w, h))
            drawRect(Color(0xFF1E293B), Offset(roadL, 0f), Size(roadW, h))
            val laneW = roadW / 3f
            for (l in 1..2) {
                val lx = roadL + l * laneW
                var y = -0.2f + roadOffset
                while (y < 1.1f) {
                    drawLine(Color(0xFFCBD5E1), Offset(lx, y * h), Offset(lx, (y + 0.09f) * h), 4f)
                    y += 0.2f
                }
            }
            coins.forEach { c ->
                drawCircle(Color(0xFFFBBF24), 10f, Offset(roadL + c.lane * laneW + laneW * 0.5f, c.y * h))
            }
            traffic.forEach { t ->
                val cx = roadL + t.lane * laneW + laneW * 0.25f
                drawRoundRect(t.color, Offset(cx, t.y * h), Size(laneW * 0.5f, h * 0.14f), CornerRadius(10f))
            }
            val px = roadL + smoothLane * laneW + laneW * 0.25f
            drawRoundRect(Color(0xFFEF4444), Offset(px, h * 0.78f), Size(laneW * 0.5f, h * 0.15f), CornerRadius(10f))
            drawRoundRect(Color(0xFFBAE6FD), Offset(px + 6f, h * 0.80f), Size(laneW * 0.5f - 12f, h * 0.04f), CornerRadius(4f))
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 4f, Offset(sp.x * w, sp.y * h))
            }
        }
    }
}

// ==========================================
// 8. FRUIT CATCHER (Juicy Splash + 3 Hearts + Combo)
// ==========================================
@Composable
fun FruitCatcherGameView(difficulty: GameDifficulty) {
    data class FallingItem(var x: Float, var y: Float, val isBomb: Boolean, val color: Color)

    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var lives by remember { mutableStateOf(3) }
    var basketX by remember { mutableStateOf(0.5f) }
    val items = remember { mutableStateListOf<FallingItem>() }
    val sparks = remember { mutableStateListOf<Spark2>() }

    fun reset() {
        basketX = 0.5f
        items.clear()
        sparks.clear()
        score = 0
        lives = 3
        state = GameState.PLAYING
    }

    LaunchedEffect(state, difficulty) {
        var tick = 0
        val fruitColors = listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF22C55E), Color(0xFFFBBF24))
        while (state == GameState.PLAYING) {
            delay(18L)
            tick++
            sparks.tick()
            if (tick % (26 / difficulty.speedMult).toInt().coerceAtLeast(12) == 0) {
                val bomb = Random.nextFloat() < 0.22f
                items.add(FallingItem(Random.nextFloat() * 0.86f + 0.07f, -0.05f, bomb, if (bomb) Color(0xFF334155) else fruitColors.random()))
            }
            val spd = (0.010f + score * 0.000012f) * difficulty.speedMult
            val iter = items.listIterator()
            while (iter.hasNext()) {
                val it = iter.next()
                it.y += spd
                if (it.y >= 0.80f && it.y <= 0.90f && abs(it.x - basketX) < 0.115f) {
                    iter.remove()
                    if (it.isBomb) {
                        lives--
                        sparks.burst(it.x, 0.84f, Color(0xFFEF4444), 14)
                        SoundEffects.playExplosion()
                        if (lives <= 0) {
                            SoundEffects.playGameOver()
                            state = GameState.GAME_OVER
                            break
                        }
                    } else {
                        score += 10
                        sparks.burst(it.x, 0.84f, it.color, 8)
                        SoundEffects.playScore()
                    }
                } else if (it.y > 1.02f) {
                    iter.remove()
                }
            }
        }
    }

    GameShell(
        gameId = GameId.FRUIT,
        score = score,
        state = state,
        extraHud = "♥ $lives",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        basketX = (change.position.x / size.width).coerceIn(0.10f, 0.90f)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B))), Offset.Zero, Size(w, h))
            items.forEach { it ->
                if (it.isBomb) {
                    drawCircle(Color(0xFF475569), 14f, Offset(it.x * w, it.y * h))
                    drawCircle(Color(0xFFEF4444), 5f, Offset(it.x * w, it.y * h))
                } else {
                    drawCircle(it.color, 13f, Offset(it.x * w, it.y * h))
                    drawCircle(Color(0xFF4ADE80), 4f, Offset(it.x * w + 4f, it.y * h - 12f))
                }
            }
            drawRoundRect(
                Color(0xFFF59E0B),
                Offset((basketX - 0.10f) * w, h * 0.84f),
                Size(w * 0.20f, h * 0.07f),
                CornerRadius(8f)
            )
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 4f, Offset(sp.x * w, sp.y * h))
            }
        }
    }
}

// ==========================================
// 9. MEMORY MATCH
// ==========================================
@Composable
fun MemoryMatchGameView(difficulty: GameDifficulty) {
    data class MemCard(val id: Int, val symbol: String, var revealed: Boolean = false, var matched: Boolean = false)

    val scope = rememberCoroutineScope()
    val pairCount = when (difficulty) {
        GameDifficulty.EASY -> 6
        GameDifficulty.NORMAL -> 8
        GameDifficulty.HARD -> 10
    }
    val symbols = listOf("★", "▲", "●", "◆", "✚", "✿", "♫", "☀", "⚡", "❄")

    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var moves by remember { mutableStateOf(0) }
    val cards = remember { mutableStateListOf<MemCard>() }
    var firstIdx by remember { mutableStateOf<Int?>(null) }
    var lockBoard by remember { mutableStateOf(false) }

    fun reset() {
        cards.clear()
        val chosen = symbols.take(pairCount)
        val deck = (chosen + chosen).shuffled().mapIndexed { idx, s -> MemCard(idx, s) }
        cards.addAll(deck)
        firstIdx = null
        lockBoard = false
        moves = 0
        score = 0
        state = GameState.PLAYING
    }

    GameShell(
        gameId = GameId.MEMORY,
        score = score,
        state = state,
        extraHud = "Moves: $moves",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        val cols = if (pairCount == 10) 5 else 4
        val rows = (cards.size + cols - 1) / cols
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (r in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (c in 0 until cols) {
                        val idx = r * cols + c
                        if (idx < cards.size) {
                            val card = cards[idx]
                            val shown = card.revealed || card.matched
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            card.matched -> Color(0xFF16A34A)
                                            shown -> Color.White
                                            else -> Color(0xFF2563EB)
                                        }
                                    )
                                    .border(1.5.dp, Color(0xFF93C5FD), RoundedCornerShape(12.dp))
                                    .clickable(enabled = state == GameState.PLAYING && !lockBoard && !shown) {
                                        SoundEffects.playClick()
                                        cards[idx] = card.copy(revealed = true)
                                        val prev = firstIdx
                                        if (prev == null) {
                                            firstIdx = idx
                                        } else {
                                            moves++
                                            lockBoard = true
                                            scope.launch {
                                                delay(420L)
                                                if (cards[prev].symbol == cards[idx].symbol) {
                                                    cards[prev] = cards[prev].copy(matched = true)
                                                    cards[idx] = cards[idx].copy(matched = true)
                                                    score += 25
                                                    SoundEffects.playScore()
                                                    if (cards.all { it.matched }) {
                                                        SoundEffects.playWin()
                                                        score += max(0, (30 - moves) * 5)
                                                        state = GameState.GAME_OVER
                                                    }
                                                } else {
                                                    cards[prev] = cards[prev].copy(revealed = false)
                                                    cards[idx] = cards[idx].copy(revealed = false)
                                                }
                                                firstIdx = null
                                                lockBoard = false
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (shown) card.symbol else "?",
                                    color = if (card.matched) Color.White else if (shown) Color(0xFF1D4ED8) else Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 10. TIC-TAC-TOE (2-Player + Offline Minimax AI + Win Line)
// ==========================================
@Composable
fun TicTacToeGameView(difficulty: GameDifficulty) {
    var vsAi by remember { mutableStateOf(true) }
    var state by remember { mutableStateOf(GameState.PLAYING) }
    var score by remember { mutableStateOf(0) }
    val board = remember { mutableStateListOf("", "", "", "", "", "", "", "", "") }
    var turnX by remember { mutableStateOf(true) }
    var winnerText by remember { mutableStateOf<String?>(null) }
    var winLine by remember { mutableStateOf<List<Int>?>(null) }

    val wins = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6)
    )

    fun checkWinLine(b: List<String>): Pair<String, List<Int>?>? {
        for (line in wins) {
            val a = b[line[0]]
            if (a.isNotEmpty() && a == b[line[1]] && a == b[line[2]]) return a to line
        }
        return if (b.all { it.isNotEmpty() }) "DRAW" to null else null
    }

    fun minimax(b: MutableList<String>, isMax: Boolean): Int {
        val w = checkWinLine(b)?.first
        if (w == "O") return 10
        if (w == "X") return -10
        if (w == "DRAW") return 0
        var best = if (isMax) -100 else 100
        for (i in 0..8) {
            if (b[i].isEmpty()) {
                b[i] = if (isMax) "O" else "X"
                val v = minimax(b, !isMax)
                b[i] = ""
                best = if (isMax) maxOf(best, v) else minOf(best, v)
            }
        }
        return best
    }

    fun bestAiMove(): Int {
        val free = (0..8).filter { board[it].isEmpty() }
        if (free.isEmpty()) return -1
        if (difficulty == GameDifficulty.EASY && Random.nextFloat() < 0.6f) return free.random()
        var bestScore = -1000
        var move = free.first()
        val copy = board.toMutableList()
        for (i in free) {
            copy[i] = "O"
            val s = minimax(copy, false)
            copy[i] = ""
            if (s > bestScore) {
                bestScore = s
                move = i
            }
        }
        return move
    }

    fun reset() {
        for (i in 0..8) board[i] = ""
        turnX = true
        winnerText = null
        winLine = null
        state = GameState.PLAYING
    }

    GameShell(
        gameId = GameId.TIC_TAC_TOE,
        score = score,
        state = state,
        extraHud = if (winnerText != null) winnerText!! else if (turnX) "Turn: X" else "Turn: O",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(true to "Vs Offline AI", false to "2 Players").forEach { (aiMode, lbl) ->
                    val sel = vsAi == aiMode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) Color(0xFF2563EB) else Color(0xFF1E293B))
                            .clickable {
                                SoundEffects.playClick()
                                vsAi = aiMode
                                reset()
                            }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Box(modifier = Modifier.size(216.dp)) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (r in 0..2) {
                        Row(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (c in 0..2) {
                                val idx = r * 3 + c
                                val cell = board[idx]
                                val isWinCell = winLine?.contains(idx) == true
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isWinCell) Color(0xFF1E3A8A) else Color(0xFF1E293B))
                                        .border(1.2.dp, if (isWinCell) Color(0xFF38BDF8) else Color(0xFF334155), RoundedCornerShape(12.dp))
                                        .clickable(enabled = state == GameState.PLAYING && cell.isEmpty() && winnerText == null) {
                                            SoundEffects.playClick()
                                            board[idx] = if (turnX) "X" else "O"
                                            var res = checkWinLine(board)
                                            if (res == null && vsAi && turnX) {
                                                val ai = bestAiMove()
                                                if (ai >= 0) board[ai] = "O"
                                                res = checkWinLine(board)
                                            } else if (res == null) {
                                                turnX = !turnX
                                            }
                                            if (res != null) {
                                                winLine = res.second
                                                winnerText = if (res.first == "DRAW") "Draw!" else "${res.first} Wins!"
                                                if (res.first == "X") {
                                                    score += 10
                                                    SoundEffects.playWin()
                                                } else if (res.first == "O" && vsAi) {
                                                    SoundEffects.playGameOver()
                                                } else {
                                                    score += 10
                                                    SoundEffects.playWin()
                                                }
                                                state = GameState.GAME_OVER
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cell,
                                        color = if (cell == "X") Color(0xFF38BDF8) else Color(0xFFF59E0B),
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
                winLine?.let { line ->
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cellW = size.width / 3f
                        val cellH = size.height / 3f
                        val a = line.first()
                        val b = line.last()
                        val start = Offset((a % 3 + 0.5f) * cellW, (a / 3 + 0.5f) * cellH)
                        val end = Offset((b % 3 + 0.5f) * cellW, (b / 3 + 0.5f) * cellH)
                        drawLine(Color(0xFF4ADE80), start, end, strokeWidth = 8f, cap = StrokeCap.Round)
                    }
                }
            }

            Text(
                text = winnerText ?: if (vsAi) "You are X • AI is O" else "2-Player Pass & Play",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp
            )
        }
    }
}
