package com.rocksky.msboard.ui.tools

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.audio.SoundEffects
import com.rocksky.msboard.data.BoardRepository

enum class GameId(val title: String, val badge: String, val accent: Long) {
    SNAKE("Snake", "Classic", 0xFF16A34A),
    DINO_JUMP("Dino Jump", "Runner", 0xFF0284C7),
    PLATFORM("Platform\nAdventure", "Action", 0xFF2563EB),
    FLAPPY("Flappy Wing", "Arcade", 0xFFD97706),
    BRICK("Brick\nBreaker", "Physics", 0xFF7C3AED),
    SPACE("Space\nShooter", "Sci-Fi", 0xFF0891B2),
    CAR_RACE("Car Racing", "Speed", 0xFFDC2626),
    FRUIT("Fruit\nCatcher", "Reflex", 0xFFEA580C),
    MEMORY("Memory\nMatch", "Brain", 0xFF4F46E5),
    TIC_TAC_TOE("Tic-Tac-Toe", "2P / AI", 0xFF0D9488)
}

enum class GameDifficulty(val label: String, val speedMult: Float) {
    EASY("Easy", 0.8f),
    NORMAL("Normal", 1.0f),
    HARD("Hard", 1.35f)
}

enum class GameState { READY, PLAYING, PAUSED, GAME_OVER }

object GameScoreStore {
    fun getHighScore(context: Context, gameId: GameId): Int {
        return BoardRepository.loadConfig(context, "msboard_hs_${gameId.name}").toIntOrNull() ?: 0
    }

    fun updateHighScore(context: Context, gameId: GameId, score: Int): Int {
        val prev = getHighScore(context, gameId)
        if (score > prev) {
            BoardRepository.saveConfig(context, "msboard_hs_${gameId.name}", score.toString())
            return score
        }
        return prev
    }
}

@Composable
fun GamesHubToolWindow(onClose: () -> Unit) {
    val context = LocalContext.current
    var activeGame by remember { mutableStateOf<GameId?>(null) }
    var difficulty by remember { mutableStateOf(GameDifficulty.NORMAL) }
    var muted by remember { mutableStateOf(SoundEffects.isMuted) }
    var bgmOn by remember { mutableStateOf(SoundEffects.isBgmEnabled) }
    var refreshTick by remember { mutableStateOf(0) }

    DisposableEffect(Unit) {
        SoundEffects.init(context)
        muted = SoundEffects.isMuted
        bgmOn = SoundEffects.isBgmEnabled
        if (bgmOn && !muted) SoundEffects.startBgm()
        onDispose {
            SoundEffects.stopBgm()
        }
    }

    DraggableToolWindow(
        title = activeGame?.title?.replace("\n", " ") ?: "MsBoard Arcade (10 Offline Games)",
        width = 500.dp,
        height = 436.dp,
        initialX = 130f,
        initialY = 18f,
        headerIcon = { GamepadBlueIcon(20.dp) },
        onClose = {
            SoundEffects.stopBgm()
            onClose()
        },
        headerExtra = {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                if (activeGame != null) {
                    Text(
                        text = "← Games",
                        color = Color(0xFF1D4ED8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFDBEAFE))
                            .clickable {
                                SoundEffects.playClick()
                                activeGame = null
                                refreshTick++
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = if (bgmOn && !muted) "BGM: ON" else "BGM: OFF",
                    color = if (bgmOn && !muted) Color(0xFF15803D) else Color(0xFF64748B),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (bgmOn && !muted) Color(0xFFDCFCE7) else Color(0xFFF1F5F9))
                        .clickable {
                            val next = !bgmOn
                            bgmOn = next
                            SoundEffects.setBgmEnabled(context, next)
                        }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
                Text(
                    text = if (muted) "Muted" else "SFX",
                    color = if (muted) Color(0xFFDC2626) else Color(0xFF1D4ED8),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (muted) Color(0xFFFEE2E2) else Color(0xFFDBEAFE))
                        .clickable {
                            val next = !muted
                            muted = next
                            SoundEffects.setMuted(context, next)
                            if (!next && bgmOn) SoundEffects.startBgm()
                        }
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                )
            }
        }
    ) {
        if (activeGame == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Difficulty:", color = Color(0xFF475569), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                GameDifficulty.values().forEach { d ->
                    val sel = difficulty == d
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) Color(0xFF2563EB) else Color.White)
                            .border(1.dp, if (sel) Color(0xFF1D4ED8) else Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                            .clickable {
                                SoundEffects.playClick()
                                difficulty = d
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(d.label, color = if (sel) Color.White else Color(0xFF0F172A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("Real Physics • SFX", color = Color(0xFF15803D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(GameId.values().toList()) { g ->
                    val hs = remember(g, refreshTick) { GameScoreStore.getHighScore(context, g) }
                    val accent = Color(g.accent)
                    Column(
                        modifier = Modifier
                            .height(146.dp)
                            .shadow(3.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFF8FAFC))))
                            .border(1.2.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            .clickable {
                                SoundEffects.playClick()
                                activeGame = g
                            }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = g.badge,
                            color = accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        GameIconArt(g, accent, 40.dp)
                        Text(
                            text = g.title,
                            color = Color(0xFF0F172A),
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        Text(
                            text = "Best: $hs",
                            color = Color(0xFF64748B),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            val g = activeGame!!
            when (g) {
                GameId.SNAKE -> SnakeGameView(difficulty)
                GameId.DINO_JUMP -> DinoJumpGameView(difficulty)
                GameId.PLATFORM -> PlatformAdventureGameView(difficulty)
                GameId.FLAPPY -> FlappyWingGameView(difficulty)
                GameId.BRICK -> BrickBreakerGameView(difficulty)
                GameId.SPACE -> SpaceShooterGameView(difficulty)
                GameId.CAR_RACE -> CarRacingGameView(difficulty)
                GameId.FRUIT -> FruitCatcherGameView(difficulty)
                GameId.MEMORY -> MemoryMatchGameView(difficulty)
                GameId.TIC_TAC_TOE -> TicTacToeGameView(difficulty)
            }
        }
    }
}

@Composable
fun GameShell(
    gameId: GameId,
    score: Int,
    state: GameState,
    extraHud: String = "",
    onStart: () -> Unit,
    onPauseToggle: () -> Unit,
    onRestart: () -> Unit,
    board: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val highScore = remember(gameId, score, state) {
        GameScoreStore.updateHighScore(context, gameId, score)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sleek Arcade HUD
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0F172A), Color(0xFF1E293B))))
                .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Score: $score", color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                Text("Best: $highScore", color = Color(0xFFFBBF24), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (extraHud.isNotBlank()) {
                    Text(extraHud, color = Color(0xFFE2E8F0), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state == GameState.PLAYING || state == GameState.PAUSED) {
                    Text(
                        text = if (state == GameState.PAUSED) "▶ Resume" else "❚❚ Pause",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2563EB))
                            .clickable { SoundEffects.playClick(); onPauseToggle() }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "↻ Retry",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF059669))
                        .clickable { SoundEffects.playClick(); onRestart() }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF070D19))
                .border(1.4.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
        ) {
            board()

            if (state != GameState.PLAYING) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xCC090F1E)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xEE1E293B), Color(0xEE0F172A))))
                            .border(1.2.dp, Color(0x6638BDF8), RoundedCornerShape(20.dp))
                            .padding(horizontal = 28.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when (state) {
                                GameState.READY -> gameId.title.replace("\n", " ")
                                GameState.PAUSED -> "Game Paused"
                                GameState.GAME_OVER -> if (score >= highScore && score > 0) "New High Score!" else "Game Over"
                                else -> ""
                            },
                            color = if (state == GameState.GAME_OVER && score >= highScore && score > 0) Color(0xFFFBBF24) else Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (state == GameState.GAME_OVER) {
                            Text(
                                text = "Score: $score   •   Best: $highScore",
                                color = Color(0xFF38BDF8),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))))
                                    .clickable {
                                        SoundEffects.playClick()
                                        when (state) {
                                            GameState.READY -> onStart()
                                            GameState.PAUSED -> onPauseToggle()
                                            GameState.GAME_OVER -> onRestart()
                                            else -> Unit
                                        }
                                    }
                                    .padding(horizontal = 24.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = when (state) {
                                        GameState.READY -> "▶  Play Now"
                                        GameState.PAUSED -> "▶  Resume"
                                        GameState.GAME_OVER -> "↻  Retry"
                                        else -> ""
                                    },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (state == GameState.PAUSED) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF059669))
                                        .clickable {
                                            SoundEffects.playClick()
                                            onRestart()
                                        }
                                        .padding(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text("↻  Retry", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameIconArt(id: GameId, accent: Color, sz: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(sz)) {
        val w = size.width
        val h = size.height
        drawRoundRect(accent.copy(alpha = 0.14f), Offset.Zero, Size(w, h), CornerRadius(w * 0.28f))
        when (id) {
            GameId.SNAKE -> {
                drawRoundRect(accent, Offset(w * 0.2f, h * 0.42f), Size(w * 0.55f, h * 0.18f), CornerRadius(6f))
                drawCircle(Color(0xFFEF4444), w * 0.1f, Offset(w * 0.8f, h * 0.3f))
            }
            GameId.DINO_JUMP -> {
                drawRoundRect(accent, Offset(w * 0.25f, h * 0.35f), Size(w * 0.32f, h * 0.42f), CornerRadius(6f))
                drawRoundRect(accent, Offset(w * 0.42f, h * 0.22f), Size(w * 0.3f, h * 0.22f), CornerRadius(5f))
                drawLine(Color(0xFF64748B), Offset(w * 0.1f, h * 0.82f), Offset(w * 0.9f, h * 0.82f), 3f)
            }
            GameId.PLATFORM -> {
                drawRoundRect(accent, Offset(w * 0.3f, h * 0.26f), Size(w * 0.36f, h * 0.36f), CornerRadius(8f))
                drawRoundRect(Color(0xFFF59E0B), Offset(w * 0.16f, h * 0.68f), Size(w * 0.68f, h * 0.16f), CornerRadius(4f))
            }
            GameId.FLAPPY -> {
                drawCircle(accent, w * 0.22f, Offset(w * 0.48f, h * 0.5f))
                drawCircle(Color.White, w * 0.08f, Offset(w * 0.56f, h * 0.44f))
                drawRoundRect(Color(0xFFEF4444), Offset(w * 0.66f, h * 0.48f), Size(w * 0.18f, h * 0.1f), CornerRadius(3f))
            }
            GameId.BRICK -> {
                drawRoundRect(Color(0xFFEF4444), Offset(w * 0.16f, h * 0.2f), Size(w * 0.3f, h * 0.14f), CornerRadius(3f))
                drawRoundRect(Color(0xFFF59E0B), Offset(w * 0.54f, h * 0.2f), Size(w * 0.3f, h * 0.14f), CornerRadius(3f))
                drawCircle(Color(0xFF38BDF8), w * 0.09f, Offset(w * 0.5f, h * 0.52f))
                drawRoundRect(accent, Offset(w * 0.26f, h * 0.74f), Size(w * 0.48f, h * 0.12f), CornerRadius(5f))
            }
            GameId.SPACE -> {
                val ship = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.5f, h * 0.18f)
                    lineTo(w * 0.78f, h * 0.78f)
                    lineTo(w * 0.5f, h * 0.65f)
                    lineTo(w * 0.22f, h * 0.78f)
                    close()
                }
                drawPath(ship, accent)
            }
            GameId.CAR_RACE -> {
                drawRoundRect(accent, Offset(w * 0.32f, h * 0.2f), Size(w * 0.36f, h * 0.6f), CornerRadius(8f))
                drawRoundRect(Color(0xFFBAE6FD), Offset(w * 0.38f, h * 0.32f), Size(w * 0.24f, h * 0.16f), CornerRadius(3f))
            }
            GameId.FRUIT -> {
                drawCircle(Color(0xFFEF4444), w * 0.2f, Offset(w * 0.5f, h * 0.42f))
                drawRoundRect(accent, Offset(w * 0.24f, h * 0.68f), Size(w * 0.52f, h * 0.18f), CornerRadius(5f))
            }
            GameId.MEMORY -> {
                drawRoundRect(accent, Offset(w * 0.18f, h * 0.22f), Size(w * 0.28f, h * 0.56f), CornerRadius(5f))
                drawRoundRect(Color(0xFF38BDF8), Offset(w * 0.54f, h * 0.22f), Size(w * 0.28f, h * 0.56f), CornerRadius(5f))
            }
            GameId.TIC_TAC_TOE -> {
                drawLine(accent, Offset(w * 0.38f, h * 0.2f), Offset(w * 0.38f, h * 0.8f), 3f)
                drawLine(accent, Offset(w * 0.62f, h * 0.2f), Offset(w * 0.62f, h * 0.8f), 3f)
                drawLine(accent, Offset(w * 0.2f, h * 0.38f), Offset(w * 0.8f, h * 0.38f), 3f)
                drawLine(accent, Offset(w * 0.2f, h * 0.62f), Offset(w * 0.8f, h * 0.62f), 3f)
            }
        }
    }
}
