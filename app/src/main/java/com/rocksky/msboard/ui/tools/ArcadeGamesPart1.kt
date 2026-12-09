package com.rocksky.msboard.ui.tools

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

private fun MutableList<Spark>.spawnBurst(x: Float, y: Float, color: Color, count: Int = 10) {
    repeat(count) {
        val ang = Random.nextFloat() * 6.283f
        val spd = Random.nextFloat() * 0.015f + 0.005f
        add(Spark(x, y, cos(ang) * spd, sin(ang) * spd, 1f, color))
    }
}

private fun MutableList<Spark>.stepSparks() {
    val it = listIterator()
    while (it.hasNext()) {
        val s = it.next()
        s.x += s.vx
        s.y += s.vy
        s.vy += 0.0006f
        s.life -= 0.06f
        if (s.life <= 0f) it.remove()
    }
}

// ==========================================
// 1. SNAKE (Gradient Body + Golden Fruit + Particles)
// ==========================================
@Composable
fun SnakeGameView(difficulty: GameDifficulty) {
    val cols = 20
    val rows = 13
    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var snake by remember { mutableStateOf(listOf(10 to 6, 9 to 6, 8 to 6)) }
    var dir by remember { mutableStateOf(1 to 0) }
    var nextDir by remember { mutableStateOf(1 to 0) }
    var food by remember { mutableStateOf(15 to 6) }
    var bonusFood by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var bonusTimer by remember { mutableStateOf(0) }
    val sparks = remember { mutableStateListOf<Spark>() }
    var pulse by remember { mutableStateOf(0f) }

    fun spawnFood(body: List<Pair<Int, Int>>, avoid: Pair<Int, Int>? = null): Pair<Int, Int> {
        val free = mutableListOf<Pair<Int, Int>>()
        for (x in 0 until cols) for (y in 0 until rows) {
            if ((x to y) !in body && (x to y) != avoid) free.add(x to y)
        }
        return if (free.isEmpty()) 0 to 0 else free.random()
    }

    fun reset() {
        val init = listOf(10 to 6, 9 to 6, 8 to 6)
        snake = init
        dir = 1 to 0
        nextDir = 1 to 0
        food = spawnFood(init)
        bonusFood = null
        bonusTimer = 0
        sparks.clear()
        score = 0
        state = GameState.PLAYING
    }

    fun steer(d: Pair<Int, Int>) {
        if (d.first != -dir.first || d.second != -dir.second) nextDir = d
    }

    LaunchedEffect(state, difficulty) {
        while (state == GameState.PLAYING) {
            val stepDelay = (155f / difficulty.speedMult - (score * 0.45f)).toLong().coerceIn(60L, 200L)
            delay(stepDelay)
            if (state != GameState.PLAYING) break
            pulse = (pulse + 0.35f) % 6.28f
            sparks.stepSparks()
            if (bonusFood != null) {
                bonusTimer--
                if (bonusTimer <= 0) bonusFood = null
            }
            dir = nextDir
            val head = snake.first()
            val nh = (head.first + dir.first) to (head.second + dir.second)
            if (nh.first !in 0 until cols || nh.second !in 0 until rows || nh in snake) {
                sparks.spawnBurst((head.first + 0.5f) / cols, (head.second + 0.5f) / rows, Color(0xFFEF4444), 16)
                SoundEffects.playExplosion()
                SoundEffects.playGameOver()
                state = GameState.GAME_OVER
            } else if (nh == food) {
                val nb = listOf(nh) + snake
                snake = nb
                score += 10
                sparks.spawnBurst((nh.first + 0.5f) / cols, (nh.second + 0.5f) / rows, Color(0xFF4ADE80), 10)
                food = spawnFood(nb, bonusFood)
                if (bonusFood == null && score % 50 == 0) {
                    bonusFood = spawnFood(nb, food)
                    bonusTimer = 45
                }
                SoundEffects.playScore()
            } else if (nh == bonusFood) {
                val nb = listOf(nh) + snake
                snake = nb
                score += 35
                sparks.spawnBurst((nh.first + 0.5f) / cols, (nh.second + 0.5f) / rows, Color(0xFFFBBF24), 14)
                bonusFood = null
                SoundEffects.playPowerup()
            } else {
                snake = listOf(nh) + snake.dropLast(1)
            }
        }
    }

    GameShell(
        gameId = GameId.SNAKE,
        score = score,
        state = state,
        extraHud = "Len: ${snake.size}",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    var dragTotal = Offset.Zero
                    detectDragGestures(
                        onDragStart = { dragTotal = Offset.Zero },
                        onDrag = { change, drag ->
                            change.consume()
                            dragTotal += drag
                            if (abs(dragTotal.x) > 20f || abs(dragTotal.y) > 20f) {
                                if (abs(dragTotal.x) > abs(dragTotal.y)) {
                                    steer(if (dragTotal.x > 0) 1 to 0 else -1 to 0)
                                } else {
                                    steer(if (dragTotal.y > 0) 0 to 1 else 0 to -1)
                                }
                                dragTotal = Offset.Zero
                            }
                        }
                    )
                }
        ) {
            val cw = size.width / cols
            val ch = size.height / rows
            for (x in 0 until cols) for (y in 0 until rows) {
                if ((x + y) % 2 == 0) {
                    drawRect(Color(0xFF0E1729), Offset(x * cw, y * ch), Size(cw, ch))
                }
            }
            // Pulsing Apple
            val fCenter = Offset(food.first * cw + cw * 0.5f, food.second * ch + ch * 0.5f)
            val fR = minOf(cw, ch) * (0.34f + 0.05f * sin(pulse))
            drawCircle(Color(0x44EF4444), fR * 1.45f, fCenter)
            drawCircle(Color(0xFFEF4444), fR, fCenter)
            drawCircle(Color(0xFF4ADE80), fR * 0.28f, Offset(fCenter.x + fR * 0.3f, fCenter.y - fR * 0.7f))

            // Golden Bonus
            bonusFood?.let { (bx, by) ->
                val bc = Offset(bx * cw + cw * 0.5f, by * ch + ch * 0.5f)
                drawCircle(Color(0x55FBBF24), minOf(cw, ch) * 0.55f, bc)
                drawCircle(Color(0xFFFBBF24), minOf(cw, ch) * 0.36f, bc)
            }

            // Snake segments
            snake.forEachIndexed { idx, (sx, sy) ->
                val t = idx.toFloat() / snake.size.coerceAtLeast(1)
                val col = if (idx == 0) Color(0xFF4ADE80) else Color(
                    red = 0.08f + t * 0.05f,
                    green = 0.72f - t * 0.25f,
                    blue = 0.32f + t * 0.1f
                )
                drawRoundRect(col, Offset(sx * cw + 2f, sy * ch + 2f), Size(cw - 4f, ch - 4f), CornerRadius(7f))
                if (idx == 0) {
                    val ex1 = sx * cw + cw * 0.5f + dir.first * cw * 0.15f - dir.second * cw * 0.18f
                    val ey1 = sy * ch + ch * 0.5f + dir.second * ch * 0.15f + dir.first * ch * 0.18f
                    val ex2 = sx * cw + cw * 0.5f + dir.first * cw * 0.15f + dir.second * cw * 0.18f
                    val ey2 = sy * ch + ch * 0.5f + dir.second * ch * 0.15f - dir.first * ch * 0.18f
                    drawCircle(Color.White, 3.5f, Offset(ex1, ey1))
                    drawCircle(Color.White, 3.5f, Offset(ex2, ey2))
                    drawCircle(Color(0xFF0F172A), 1.8f, Offset(ex1, ey1))
                    drawCircle(Color(0xFF0F172A), 1.8f, Offset(ex2, ey2))
                }
            }
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 4f, Offset(sp.x * size.width, sp.y * size.height))
            }
        }
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PadKey("▲") { steer(0 to -1) }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                PadKey("◀") { steer(-1 to 0) }
                PadKey("▼") { steer(0 to 1) }
                PadKey("▶") { steer(1 to 0) }
            }
        }
    }
}

// ==========================================
// 2. DINO JUMP (Parabolic Gravity + Dust + Pterodactyls)
// ==========================================
@Composable
fun DinoJumpGameView(difficulty: GameDifficulty) {
    data class Cactus(var x: Float, val w: Float, val h: Float, val isBird: Boolean = false)

    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var dinoY by remember { mutableStateOf(0f) }
    var dinoVy by remember { mutableStateOf(0f) }
    var jumpsLeft by remember { mutableStateOf(2) }
    val obstacles = remember { mutableStateListOf<Cactus>() }
    val sparks = remember { mutableStateListOf<Spark>() }
    var tick by remember { mutableStateOf(0) }
    var cloudX by remember { mutableStateOf(0.8f) }

    fun reset() {
        dinoY = 0f
        dinoVy = 0f
        jumpsLeft = 2
        obstacles.clear()
        sparks.clear()
        score = 0
        state = GameState.PLAYING
    }

    fun jump() {
        if (state != GameState.PLAYING) return
        if (dinoY <= 0.005f) {
            dinoVy = 0.037f
            jumpsLeft = if (difficulty == GameDifficulty.EASY) 1 else 0
            sparks.spawnBurst(0.16f, 0.81f, Color(0xFF94A3B8), 6)
            SoundEffects.playJump()
        } else if (jumpsLeft > 0) {
            dinoVy = 0.032f
            jumpsLeft--
            sparks.spawnBurst(0.16f, 0.81f - dinoY, Color(0xFF38BDF8), 6)
            SoundEffects.playJump()
        }
    }

    LaunchedEffect(state, difficulty) {
        var spawnTimer = 25
        while (state == GameState.PLAYING) {
            delay(18L)
            tick++
            cloudX = if (cloudX < -0.2f) 1.15f else cloudX - 0.002f
            sparks.stepSparks()
            val speed = (0.0115f + score * 0.000014f) * difficulty.speedMult
            val prevY = dinoY
            dinoY += dinoVy
            dinoVy -= 0.0021f
            if (dinoY <= 0f) {
                if (prevY > 0.02f) sparks.spawnBurst(0.16f, 0.82f, Color(0xFF64748B), 4)
                dinoY = 0f
                dinoVy = 0f
            }
            spawnTimer--
            if (spawnTimer <= 0) {
                val isBird = score > 120 && Random.nextFloat() < 0.28f
                obstacles.add(
                    Cactus(
                        x = 1.06f,
                        w = if (isBird) 0.058f else Random.nextFloat() * 0.018f + 0.034f,
                        h = if (isBird) 0.06f else Random.nextFloat() * 0.07f + 0.11f,
                        isBird = isBird
                    )
                )
                spawnTimer = Random.nextInt(36, 66)
            }
            val iter = obstacles.listIterator()
            while (iter.hasNext()) {
                val o = iter.next()
                o.x -= speed
                if (o.x < -0.1f) iter.remove()
            }
            val hit = obstacles.any { o ->
                val obsBottom = if (o.isBird) 0.17f else 0f
                val obsTop = obsBottom + o.h
                val xOverlap = o.x < 0.195f && (o.x + o.w) > 0.135f
                val yOverlap = dinoY < obsTop && (dinoY + 0.135f) > obsBottom
                xOverlap && yOverlap
            }
            if (hit) {
                sparks.spawnBurst(0.17f, 0.78f - dinoY, Color(0xFFEF4444), 14)
                SoundEffects.playExplosion()
                SoundEffects.playGameOver()
                state = GameState.GAME_OVER
            } else if (tick % 4 == 0) {
                score++
                if (score > 0 && score % 100 == 0) SoundEffects.playPowerup()
            }
        }
    }

    GameShell(
        gameId = GameId.DINO_JUMP,
        score = score,
        state = state,
        extraHud = "Tap to Jump",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { jump() } }
        ) {
            val w = size.width
            val h = size.height
            val groundY = h * 0.82f
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B))), Offset.Zero, Size(w, h))
            // Sun & Parallax Cloud
            drawCircle(Color(0x33FBBF24), 34f, Offset(w * 0.84f, h * 0.2f))
            drawCircle(Color(0xFFFBBF24), 20f, Offset(w * 0.84f, h * 0.2f))
            drawRoundRect(Color(0x33CBD5E1), Offset(cloudX * w, h * 0.22f), Size(76f, 22f), CornerRadius(12f))
            drawLine(Color(0xFF64748B), Offset(0f, groundY), Offset(w, groundY), 3f)

            // Dino with animated legs
            val dx = w * 0.13f
            val dw = w * 0.068f
            val dh = h * 0.145f
            val dy = groundY - dh - dinoY * h
            val legShift = if (dinoY <= 0.01f && (tick / 5) % 2 == 0) 4f else -4f
            drawRoundRect(Color(0xFF16A34A), Offset(dx + dw * 0.18f, dy + dh * 0.78f + legShift), Size(dw * 0.18f, dh * 0.22f), CornerRadius(3f))
            drawRoundRect(Color(0xFF22C55E), Offset(dx + dw * 0.48f, dy + dh * 0.78f - legShift), Size(dw * 0.18f, dh * 0.22f), CornerRadius(3f))
            drawRoundRect(Color(0xFF22C55E), Offset(dx, dy + dh * 0.25f), Size(dw * 0.72f, dh * 0.65f), CornerRadius(6f))
            drawRoundRect(Color(0xFF4ADE80), Offset(dx + dw * 0.3f, dy), Size(dw * 0.7f, dh * 0.42f), CornerRadius(6f))
            drawCircle(Color(0xFF0F172A), 3.5f, Offset(dx + dw * 0.78f, dy + dh * 0.15f))

            obstacles.forEach { o ->
                if (o.isBird) {
                    val by = groundY - (0.17f + o.h) * h
                    val flap = if ((tick / 6) % 2 == 0) -6f else 6f
                    drawRoundRect(Color(0xFFF59E0B), Offset(o.x * w, by), Size(o.w * w, o.h * h * 0.65f), CornerRadius(8f))
                    drawLine(Color(0xFFFBBF24), Offset(o.x * w + o.w * w * 0.3f, by), Offset(o.x * w + o.w * w * 0.6f, by + flap), 4f)
                } else {
                    drawRoundRect(Color(0xFF10B981), Offset(o.x * w, groundY - o.h * h), Size(o.w * w, o.h * h), CornerRadius(5f))
                    drawRoundRect(Color(0xFF059669), Offset(o.x * w - 5f, groundY - o.h * h * 0.65f), Size(8f, o.h * h * 0.25f), CornerRadius(3f))
                }
            }
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 3.5f, Offset(sp.x * w, sp.y * h))
            }
        }
    }
}

// ==========================================
// 3. PLATFORM ADVENTURE (MsBot Dash + Particles + Moving Enemies)
// ==========================================
@Composable
fun PlatformAdventureGameView(difficulty: GameDifficulty) {
    data class Plat(val x: Float, val y: Float, val w: Float)
    data class Coin(var x: Float, val y: Float, var collected: Boolean = false)
    data class Spike(val x: Float, val y: Float)

    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var lives by remember { mutableStateOf(3) }
    var px by remember { mutableStateOf(0.12f) }
    var py by remember { mutableStateOf(0.70f) }
    var vx by remember { mutableStateOf(0f) }
    var vy by remember { mutableStateOf(0f) }
    var onGround by remember { mutableStateOf(false) }
    var coyoteFrames by remember { mutableStateOf(0) }
    var worldScroll by remember { mutableStateOf(0f) }
    val sparks = remember { mutableStateListOf<Spark>() }

    val plats = remember {
        mutableStateListOf(
            Plat(0.0f, 0.84f, 0.45f),
            Plat(0.32f, 0.68f, 0.22f),
            Plat(0.56f, 0.56f, 0.24f),
            Plat(0.48f, 0.84f, 0.52f),
            Plat(0.84f, 0.66f, 0.24f),
            Plat(1.12f, 0.52f, 0.24f),
            Plat(1.06f, 0.84f, 0.55f),
            Plat(1.42f, 0.66f, 0.25f)
        )
    }
    val coins = remember {
        mutableStateListOf(
            Coin(0.40f, 0.60f), Coin(0.65f, 0.48f), Coin(0.92f, 0.58f),
            Coin(1.20f, 0.44f), Coin(1.50f, 0.58f)
        )
    }
    val spikes = remember {
        mutableStateListOf(Spike(0.68f, 0.84f), Spike(1.26f, 0.84f))
    }

    fun reset() {
        px = 0.14f
        py = 0.70f
        vx = 0f
        vy = 0f
        worldScroll = 0f
        score = 0
        lives = 3
        coyoteFrames = 0
        sparks.clear()
        coins.forEach { it.collected = false }
        state = GameState.PLAYING
    }

    LaunchedEffect(state, difficulty) {
        while (state == GameState.PLAYING) {
            delay(18L)
            sparks.stepSparks()
            val prevY = py
            px = (px + vx).coerceIn(0.02f, 0.94f)
            vy += 0.0020f
            py += vy
            onGround = false

            for (p in plats) {
                val sx = p.x - worldScroll
                if (px + 0.04f > sx && px < sx + p.w) {
                    if (prevY + 0.08f <= p.y + 0.025f && py + 0.08f >= p.y && vy >= 0f) {
                        py = p.y - 0.08f
                        vy = 0f
                        onGround = true
                        coyoteFrames = 6
                    }
                }
            }
            if (!onGround && coyoteFrames > 0) coyoteFrames--

            if (px > 0.52f && vx > 0f) {
                val delta = px - 0.52f
                px = 0.52f
                worldScroll += delta
                if (worldScroll > 0.85f) {
                    worldScroll = 0f
                    coins.forEach { it.collected = false }
                    score += 30
                    SoundEffects.playPowerup()
                }
            }
            coins.forEach { c ->
                if (!c.collected) {
                    val cx = c.x - worldScroll
                    if (abs((px + 0.025f) - cx) < 0.048f && abs((py + 0.04f) - c.y) < 0.065f) {
                        c.collected = true
                        score += 20
                        sparks.spawnBurst(cx, c.y, Color(0xFFFBBF24), 8)
                        SoundEffects.playScore()
                    }
                }
            }
            val hitSpike = spikes.any { s ->
                val sx = s.x - worldScroll
                abs((px + 0.025f) - sx) < 0.035f && abs((py + 0.08f) - s.y) < 0.04f
            }
            if (py > 1.02f || hitSpike) {
                lives--
                sparks.spawnBurst(px + 0.025f, py + 0.04f, Color(0xFFEF4444), 12)
                SoundEffects.playHit()
                if (lives <= 0) {
                    SoundEffects.playGameOver()
                    state = GameState.GAME_OVER
                } else {
                    px = 0.14f
                    py = 0.65f
                    vy = 0f
                    worldScroll = 0f
                }
            }
        }
    }

    GameShell(
        gameId = GameId.PLATFORM,
        score = score,
        state = state,
        extraHud = "♥ $lives",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0B132B), Color(0xFF1E293B))), Offset.Zero, Size(w, h))

            plats.forEach { p ->
                val sx = (p.x - worldScroll) * w
                drawRoundRect(Color(0xFF334155), Offset(sx, p.y * h), Size(p.w * w, 14f), CornerRadius(5f))
                drawRoundRect(Color(0xFF38BDF8), Offset(sx, p.y * h), Size(p.w * w, 4f), CornerRadius(3f))
            }
            coins.forEach { c ->
                if (!c.collected) {
                    val cx = (c.x - worldScroll) * w
                    drawCircle(Color(0x44FBBF24), 13f, Offset(cx, c.y * h))
                    drawCircle(Color(0xFFFBBF24), 8.5f, Offset(cx, c.y * h))
                }
            }
            spikes.forEach { s ->
                val sx = (s.x - worldScroll) * w
                val sy = s.y * h
                val tri = Path().apply {
                    moveTo(sx - 10f, sy)
                    lineTo(sx, sy - 18f)
                    lineTo(sx + 10f, sy)
                    close()
                }
                drawPath(tri, Color(0xFFEF4444))
            }
            // Original Blue Explorer Bot
            drawRoundRect(Color(0xFF2563EB), Offset(px * w, py * h), Size(w * 0.05f, h * 0.08f), CornerRadius(8f))
            drawCircle(Color(0xFF38BDF8), 4.5f, Offset(px * w + w * 0.032f, py * h + h * 0.025f))
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 3.5f, Offset(sp.x * w, sp.y * h))
            }
        }
        Row(
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PadKey("◀") { vx = -0.011f * difficulty.speedMult }
            PadKey("■") { vx = 0f }
            PadKey("▶") { vx = 0.011f * difficulty.speedMult }
        }
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
            PadKey("JUMP") {
                if (onGround || coyoteFrames > 0) {
                    vy = -0.037f
                    onGround = false
                    coyoteFrames = 0
                    sparks.spawnBurst(px + 0.025f, py + 0.08f, Color(0xFF38BDF8), 5)
                    SoundEffects.playJump()
                }
            }
        }
    }
}

// ==========================================
// 4. FLAPPY WING (Pitch Physics + Shaded Pipes + Clouds)
// ==========================================
@Composable
fun FlappyWingGameView(difficulty: GameDifficulty) {
    data class Pipe(var x: Float, val gapY: Float, var passed: Boolean = false)

    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var birdY by remember { mutableStateOf(0.45f) }
    var birdVy by remember { mutableStateOf(0f) }
    val pipes = remember { mutableStateListOf<Pipe>() }
    val sparks = remember { mutableStateListOf<Spark>() }
    var tick by remember { mutableStateOf(0) }

    fun reset() {
        birdY = 0.45f
        birdVy = 0f
        pipes.clear()
        sparks.clear()
        score = 0
        state = GameState.PLAYING
    }

    LaunchedEffect(state, difficulty) {
        var timer = 10
        while (state == GameState.PLAYING) {
            delay(18L)
            tick++
            sparks.stepSparks()
            birdVy += 0.00145f
            birdY += birdVy
            timer--
            if (timer <= 0) {
                pipes.add(Pipe(x = 1.06f, gapY = Random.nextFloat() * 0.42f + 0.28f))
                timer = (70 / difficulty.speedMult).toInt().coerceAtLeast(44)
            }
            val gapHalf = when (difficulty) {
                GameDifficulty.EASY -> 0.16f
                GameDifficulty.NORMAL -> 0.135f
                GameDifficulty.HARD -> 0.11f
            }
            val iter = pipes.listIterator()
            while (iter.hasNext()) {
                val p = iter.next()
                p.x -= 0.0085f * difficulty.speedMult
                if (!p.passed && p.x < 0.22f) {
                    p.passed = true
                    score += 1
                    SoundEffects.playScore()
                }
                if (p.x < -0.12f) iter.remove()
            }
            val hitPipe = pipes.any { p ->
                val inX = 0.25f > p.x && 0.20f < p.x + 0.08f
                val outGap = birdY < p.gapY - gapHalf || birdY + 0.055f > p.gapY + gapHalf
                inX && outGap
            }
            if (birdY < 0f || birdY > 0.94f || hitPipe) {
                sparks.spawnBurst(0.22f, birdY.coerceIn(0.05f, 0.95f), Color(0xFFFBBF24), 14)
                SoundEffects.playExplosion()
                SoundEffects.playGameOver()
                state = GameState.GAME_OVER
            }
        }
    }

    GameShell(
        gameId = GameId.FLAPPY,
        score = score,
        state = state,
        extraHud = "Tap to Flap",
        onStart = { reset() },
        onPauseToggle = { state = if (state == GameState.PLAYING) GameState.PAUSED else GameState.PLAYING },
        onRestart = { reset() }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures {
                        if (state == GameState.PLAYING) {
                            birdVy = -0.022f
                            sparks.spawnBurst(0.20f, birdY + 0.02f, Color.White, 4)
                            SoundEffects.playJump()
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val gapHalf = when (difficulty) {
                GameDifficulty.EASY -> 0.16f
                GameDifficulty.NORMAL -> 0.135f
                GameDifficulty.HARD -> 0.11f
            }
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0369A1), Color(0xFF0C4A6E))), Offset.Zero, Size(w, h))
            pipes.forEach { p ->
                val topH = (p.gapY - gapHalf) * h
                val botY = (p.gapY + gapHalf) * h
                val pw = w * 0.08f
                drawRoundRect(Color(0xFF16A34A), Offset(p.x * w, 0f), Size(pw, topH), CornerRadius(4f))
                drawRoundRect(Color(0xFF22C55E), Offset(p.x * w - 4f, (topH - 14f).coerceAtLeast(0f)), Size(pw + 8f, 14f), CornerRadius(4f))
                drawRoundRect(Color(0xFF16A34A), Offset(p.x * w, botY), Size(pw, h - botY), CornerRadius(4f))
                drawRoundRect(Color(0xFF22C55E), Offset(p.x * w - 4f, botY), Size(pw + 8f, 14f), CornerRadius(4f))
            }
            // Bird with pitch rotation
            val bx = w * 0.22f
            val by = birdY * h
            val tilt = (birdVy * 1400f).coerceIn(-32f, 65f)
            withTransform({ rotate(tilt, Offset(bx, by)) }) {
                drawCircle(Color(0xFFFBBF24), 14f, Offset(bx, by))
                drawCircle(Color(0xFF38BDF8), 7f, Offset(bx - 5f, by + (if ((tick / 4) % 2 == 0) 0f else 4f)))
                drawCircle(Color.White, 4.5f, Offset(bx + 6f, by - 4f))
                drawCircle(Color(0xFF0F172A), 2f, Offset(bx + 7f, by - 4f))
            }
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 3.5f, Offset(sp.x * w, sp.y * h))
            }
        }
    }
}

// ==========================================
// 5. BRICK BREAKER (True Normal Collision + Powerups + 3 Lives)
// ==========================================
@Composable
fun BrickBreakerGameView(difficulty: GameDifficulty) {
    data class Brick(val r: Int, val c: Int, var hp: Int, val color: Color)
    data class Drop(var x: Float, var y: Float, val isWide: Boolean)

    val rows = 4
    val cols = 7
    var state by remember { mutableStateOf(GameState.READY) }
    var score by remember { mutableStateOf(0) }
    var lives by remember { mutableStateOf(3) }
    var paddleX by remember { mutableStateOf(0.5f) }
    var paddleHalfW by remember { mutableStateOf(0.11f) }
    var ballX by remember { mutableStateOf(0.5f) }
    var ballY by remember { mutableStateOf(0.75f) }
    var ballVx by remember { mutableStateOf(0.008f) }
    var ballVy by remember { mutableStateOf(-0.011f) }
    val bricks = remember { mutableStateListOf<Brick>() }
    val drops = remember { mutableStateListOf<Drop>() }
    val sparks = remember { mutableStateListOf<Spark>() }

    fun initBricks() {
        bricks.clear()
        val colors = listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFF38BDF8))
        for (r in 0 until rows) for (c in 0 until cols) {
            bricks.add(Brick(r, c, if (r == 0) 2 else 1, colors[r % colors.size]))
        }
    }

    fun reset() {
        initBricks()
        drops.clear()
        sparks.clear()
        paddleX = 0.5f
        paddleHalfW = 0.11f
        ballX = 0.5f
        ballY = 0.76f
        ballVx = 0.008f * difficulty.speedMult
        ballVy = -0.012f * difficulty.speedMult
        score = 0
        lives = 3
        state = GameState.PLAYING
    }

    LaunchedEffect(state, difficulty) {
        while (state == GameState.PLAYING) {
            delay(16L)
            sparks.stepSparks()
            ballX += ballVx
            ballY += ballVy
            if (ballX <= 0.02f || ballX >= 0.98f) {
                ballVx = -ballVx
                ballX = ballX.coerceIn(0.02f, 0.98f)
                SoundEffects.playBounce()
            }
            if (ballY <= 0.03f) {
                ballVy = -ballVy
                ballY = 0.03f
                SoundEffects.playBounce()
            }
            if (ballY >= 0.85f && ballY <= 0.90f && abs(ballX - paddleX) <= paddleHalfW + 0.02f && ballVy > 0f) {
                ballVy = -abs(ballVy)
                ballVx = ((ballX - paddleX) / paddleHalfW) * 0.014f * difficulty.speedMult
                sparks.spawnBurst(ballX, 0.87f, Color(0xFF38BDF8), 5)
                SoundEffects.playBounce()
            }

            // Falling Power-ups
            val dIter = drops.listIterator()
            while (dIter.hasNext()) {
                val d = dIter.next()
                d.y += 0.006f
                if (d.y in 0.84f..0.92f && abs(d.x - paddleX) <= paddleHalfW + 0.03f) {
                    dIter.remove()
                    if (d.isWide) paddleHalfW = 0.16f else score += 50
                    SoundEffects.playPowerup()
                } else if (d.y > 1.02f) dIter.remove()
            }

            // Brick collision
            val bw = 1f / cols
            val bh = 0.075f
            for (b in bricks) {
                if (b.hp <= 0) continue
                val bx0 = b.c * bw + 0.008f
                val bx1 = bx0 + bw - 0.016f
                val by0 = 0.08f + b.r * bh
                val by1 = by0 + bh - 0.01f
                if (ballX in bx0..bx1 && ballY in by0..by1) {
                    b.hp--
                    val dxLeft = abs(ballX - bx0)
                    val dxRight = abs(bx1 - ballX)
                    val dyTop = abs(ballY - by0)
                    val dyBot = abs(by1 - ballY)
                    if (minOf(dxLeft, dxRight) < minOf(dyTop, dyBot)) ballVx = -ballVx else ballVy = -ballVy
                    sparks.spawnBurst(ballX, ballY, b.color, 8)
                    if (b.hp <= 0) {
                        score += 15
                        if (Random.nextFloat() < 0.18f) drops.add(Drop((bx0 + bx1) / 2f, by1, Random.nextBoolean()))
                        SoundEffects.playScore()
                    } else {
                        SoundEffects.playBounce()
                    }
                    break
                }
            }
            if (bricks.all { it.hp <= 0 }) {
                initBricks()
                ballY = 0.72f
                ballVy = -abs(ballVy) * 1.05f
                SoundEffects.playWin()
            }
            if (ballY > 0.98f) {
                lives--
                SoundEffects.playHit()
                if (lives <= 0) {
                    SoundEffects.playGameOver()
                    state = GameState.GAME_OVER
                } else {
                    ballX = paddleX
                    ballY = 0.74f
                    ballVy = -abs(ballVy)
                    paddleHalfW = 0.11f
                }
            }
        }
    }

    GameShell(
        gameId = GameId.BRICK,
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
                        paddleX = (change.position.x / size.width).coerceIn(paddleHalfW, 1f - paddleHalfW)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            drawRect(Color(0xFF0A1122), Offset.Zero, Size(w, h))
            val bw = w / cols
            val bh = h * 0.075f
            bricks.forEach { b ->
                if (b.hp > 0) {
                    drawRoundRect(
                        if (b.hp > 1) b.color else b.color.copy(alpha = 0.85f),
                        Offset(b.c * bw + 4f, h * 0.08f + b.r * bh + 3f),
                        Size(bw - 8f, bh - 6f),
                        CornerRadius(5f)
                    )
                }
            }
            drops.forEach { d ->
                drawCircle(if (d.isWide) Color(0xFF38BDF8) else Color(0xFFFBBF24), 8f, Offset(d.x * w, d.y * h))
            }
            drawRoundRect(
                Color(0xFF38BDF8),
                Offset((paddleX - paddleHalfW) * w, h * 0.88f),
                Size(w * paddleHalfW * 2f, h * 0.04f),
                CornerRadius(8f)
            )
            drawCircle(Color.White, 8f, Offset(ballX * w, ballY * h))
            sparks.forEach { sp ->
                drawCircle(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), 3.5f, Offset(sp.x * w, sp.y * h))
            }
        }
    }
}

@Composable
fun PadKey(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xAA1E293B))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}
