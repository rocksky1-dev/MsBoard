package com.rocksky.msboard.ui.tools

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rocksky.msboard.R
import com.rocksky.msboard.audio.SoundEffects
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private val QuizDisplayFont = FontFamily(Font(R.font.font_hindi_baloo, FontWeight.Bold))
private val QuizBodyFont = FontFamily.SansSerif

data class QuizBattleQuestion(
    val question: String,
    val optA: String,
    val optB: String,
    val optC: String,
    val optD: String,
    val answer: String,
    val timeSec: Int? = null
)

data class QuizBattleConfig(
    val topic: String,
    val player1Name: String,
    val player2Name: String,
    val timePerQuestionSec: Int,
    val questions: List<QuizBattleQuestion>
)

private val DEFAULT_BATTLE_QUESTIONS = listOf(
    QuizBattleQuestion("Which planet is known as the Red Planet?", "Earth", "Mars", "Jupiter", "Saturn", "B", 25),
    QuizBattleQuestion("What is the chemical symbol for Water?", "H2O", "CO2", "NaCl", "O2", "A", 20),
    QuizBattleQuestion("Which gas do plants absorb for photosynthesis?", "Oxygen", "Nitrogen", "Carbon Dioxide", "Hydrogen", "C", 30),
    QuizBattleQuestion("What is the SI unit of Force?", "Joule", "Watt", "Pascal", "Newton", "D", 25),
    QuizBattleQuestion("Which organ pumps blood throughout the human body?", "Lungs", "Heart", "Kidney", "Liver", "B", 25),
    QuizBattleQuestion("How many degrees are in a right angle?", "45°", "60°", "90°", "180°", "C", 20),
    QuizBattleQuestion("Which metal is liquid at room temperature?", "Mercury", "Iron", "Copper", "Aluminium", "A", 30),
    QuizBattleQuestion("What is the powerhouse of the cell?", "Nucleus", "Ribosome", "Mitochondria", "Golgi Body", "C", 30),
    QuizBattleQuestion("Which planet is the largest in our Solar System?", "Saturn", "Neptune", "Earth", "Jupiter", "D", 25),
    QuizBattleQuestion("What is the value of 15 × 12?", "160", "180", "175", "190", "B", 45)
)

fun parseQuizBattleConfig(rawJson: String?): QuizBattleConfig {
    if (rawJson.isNullOrBlank()) {
        return QuizBattleConfig("General Science", "Player 1", "Player 2", 30, DEFAULT_BATTLE_QUESTIONS)
    }
    return try {
        val obj = JSONObject(rawJson)
        val topic = obj.optString("topic", "Quiz Battle").ifBlank { "Quiz Battle" }
        val p1 = obj.optString("player1Name", "Player 1").trim().ifBlank { "Player 1" }
        val p2 = obj.optString("player2Name", "Player 2").trim().ifBlank { "Player 2" }
        val sec = obj.optInt("timePerQuestionSec", 30).coerceIn(10, 180)
        val arr = obj.optJSONArray("questions") ?: JSONArray()
        val parsed = mutableListOf<QuizBattleQuestion>()
        for (i in 0 until arr.length()) {
            val q = arr.optJSONObject(i) ?: continue
            val qText = q.optString("question", "").trim()
            val a = q.optString("optA", "").trim()
            val b = q.optString("optB", "").trim()
            val c = q.optString("optC", "").trim()
            val d = q.optString("optD", "").trim()
            val ans = q.optString("answer", "A").trim().uppercase().take(1).ifBlank { "A" }
            val qTimeRaw = q.optInt("timeSec", 0)
            val qTime = if (qTimeRaw > 0) qTimeRaw.coerceIn(10, 180) else null
            if (qText.isNotEmpty() && a.isNotEmpty() && b.isNotEmpty()) {
                parsed.add(
                    QuizBattleQuestion(
                        question = qText,
                        optA = a,
                        optB = b,
                        optC = c.ifBlank { "None of these" },
                        optD = d.ifBlank { "All of these" },
                        answer = if (ans in listOf("A", "B", "C", "D")) ans else "A",
                        timeSec = qTime
                    )
                )
            }
        }
        QuizBattleConfig(
            topic = topic,
            player1Name = p1,
            player2Name = p2,
            timePerQuestionSec = sec,
            questions = if (parsed.isNotEmpty()) parsed else DEFAULT_BATTLE_QUESTIONS
        )
    } catch (_: Exception) {
        QuizBattleConfig("General Science", "Player 1", "Player 2", 30, DEFAULT_BATTLE_QUESTIONS)
    }
}

@Composable
fun QuizBattleScreen(
    configJson: String?,
    onClose: () -> Unit
) {
    val config = remember(configJson) { parseQuizBattleConfig(configJson) }
    val questions = if (config.questions.isNotEmpty()) config.questions else DEFAULT_BATTLE_QUESTIONS
    val totalQ = questions.size.coerceAtLeast(1)

    var currentIdx by remember(config) { mutableIntStateOf(0) }
    var p1Score by remember(config) { mutableIntStateOf(0) }
    var p2Score by remember(config) { mutableIntStateOf(0) }
    var p1Delta by remember(config) { mutableIntStateOf(0) }
    var p2Delta by remember(config) { mutableIntStateOf(0) }
    var p1Choice by remember(config) { mutableStateOf<String?>(null) }
    var p2Choice by remember(config) { mutableStateOf<String?>(null) }
    var firstAnswered by remember(config) { mutableIntStateOf(0) }
    var roundLocked by remember(config) { mutableStateOf(false) }
    var timeLeft by remember(config) {
        mutableIntStateOf((questions.firstOrNull()?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180))
    }
    var battleFinished by remember(config) { mutableStateOf(false) }

    val animP1Score by animateIntAsState(targetValue = p1Score, animationSpec = tween(420), label = "p1ScoreAnim")
    val animP2Score by animateIntAsState(targetValue = p2Score, animationSpec = tween(420), label = "p2ScoreAnim")

    LaunchedEffect(currentIdx, roundLocked, battleFinished) {
        if (battleFinished || roundLocked) return@LaunchedEffect
        while (timeLeft > 0) {
            delay(1000L)
            timeLeft -= 1
        }
        roundLocked = true
    }

    LaunchedEffect(p1Choice, p2Choice, battleFinished) {
        if (!battleFinished && !roundLocked && p1Choice != null && p2Choice != null) {
            delay(250L)
            roundLocked = true
        }
    }

    LaunchedEffect(roundLocked, currentIdx, battleFinished) {
        if (!roundLocked || battleFinished) return@LaunchedEffect
        delay(1300L)
        p1Delta = 0
        p2Delta = 0
        if (currentIdx + 1 < totalQ) {
            val nextIdx = currentIdx + 1
            currentIdx = nextIdx
            p1Choice = null
            p2Choice = null
            firstAnswered = 0
            timeLeft = (questions.getOrNull(nextIdx)?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180)
            roundLocked = false
        } else {
            battleFinished = true
        }
    }

    val safeIdx = currentIdx.coerceIn(0, totalQ - 1)
    val formattedTimer = remember(timeLeft) {
        "%02d:%02d".format(timeLeft / 60, timeLeft % 60)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF041438))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        val sw = maxWidth
        val sh = maxHeight
        val compact = sh < 560.dp || sw < 840.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (battleFinished) Modifier.blur(18.dp) else Modifier)
        ) {
        // AI-Generated 3D Glass UI Template (exact copy of reference 1000392198.png)
        Image(
            painter = painterResource(R.drawable.quiz_battle_template),
            contentDescription = "Quiz Battle Arena",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // === TOP HUD PLACEHOLDERS ===
        // Player 1 Name
        SlotBox(sw, sh, 0.086f, 0.044f, 0.140f, 0.068f) {
            Text(
                text = config.player1Name,
                color = Color(0xFF0F172A),
                fontSize = if (compact) 14.sp else 18.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        // Player 1 Real-Time Score + Floating +10/+12
        Box(
            modifier = Modifier
                .offset(x = sw * 0.232f, y = sh * 0.040f)
                .size(width = sw * 0.072f, height = sh * 0.072f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$animP1Score",
                color = Color.White,
                fontSize = if (compact) 16.sp else 20.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
            )
            AnimatedVisibility(
                visible = p1Delta > 0,
                enter = scaleIn(tween(200)) + fadeIn(tween(200)),
                exit = fadeOut(tween(250)),
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-8).dp)
            ) {
                DeltaBadge(p1Delta)
            }
        }
        // Player 1 Timer
        SlotBox(sw, sh, 0.118f, 0.148f, 0.094f, 0.058f) {
            Text(
                text = formattedTimer,
                color = if (timeLeft <= 5) Color(0xFFFCA5A5) else Color.White,
                fontSize = if (compact) 14.sp else 17.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
            )
        }
        // Player 1 Counter (1 / 10)
        SlotBox(sw, sh, 0.227f, 0.148f, 0.098f, 0.058f) {
            Text(
                text = "${safeIdx + 1} / $totalQ",
                color = Color(0xFF0369A1),
                fontSize = if (compact) 13.sp else 16.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
            )
        }

        // Player 2 Real-Time Score + Floating +10/+12
        Box(
            modifier = Modifier
                .offset(x = sw * 0.696f, y = sh * 0.040f)
                .size(width = sw * 0.072f, height = sh * 0.072f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$animP2Score",
                color = Color.White,
                fontSize = if (compact) 16.sp else 20.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
            )
            AnimatedVisibility(
                visible = p2Delta > 0,
                enter = scaleIn(tween(200)) + fadeIn(tween(200)),
                exit = fadeOut(tween(250)),
                modifier = Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-8).dp)
            ) {
                DeltaBadge(p2Delta)
            }
        }
        // Player 2 Name
        SlotBox(sw, sh, 0.774f, 0.044f, 0.140f, 0.068f) {
            Text(
                text = config.player2Name,
                color = Color(0xFF0F172A),
                fontSize = if (compact) 14.sp else 18.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        // Player 2 Timer
        SlotBox(sw, sh, 0.718f, 0.148f, 0.094f, 0.058f) {
            Text(
                text = formattedTimer,
                color = if (timeLeft <= 5) Color(0xFFFCA5A5) else Color.White,
                fontSize = if (compact) 14.sp else 17.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
            )
        }
        // Player 2 Counter (1 / 10)
        SlotBox(sw, sh, 0.828f, 0.148f, 0.098f, 0.058f) {
            Text(
                text = "${safeIdx + 1} / $totalQ",
                color = Color(0xFF0369A1),
                fontSize = if (compact) 13.sp else 16.sp,
                fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
            )
        }

        // === SMOOTH ANIMATED QUESTION + OPTIONS ===
        AnimatedContent(
            targetState = safeIdx,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "qContent",
            modifier = Modifier.fillMaxSize()
        ) { qIndex ->
            val qObj = questions[qIndex.coerceIn(0, totalQ - 1)]
            val qSize = when {
                qObj.question.length > 90 -> if (compact) 14.sp else 16.sp
                qObj.question.length > 55 -> if (compact) 16.sp else 19.sp
                else -> if (compact) 18.sp else 22.sp
            }
            Box(modifier = Modifier.fillMaxSize()) {
                // Left Q Badge + Question Text
                SlotBox(sw, sh, 0.164f, 0.252f, 0.126f, 0.070f) {
                    Text("Q${qIndex + 1}", color = Color.White, fontSize = if (compact) 15.sp else 19.sp, fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold)
                }
                SlotBox(sw, sh, 0.036f, 0.332f, 0.380f, 0.124f) {
                    Text(
                        text = qObj.question,
                        color = Color(0xFF0F172A),
                        fontSize = qSize,
                        lineHeight = qSize * 1.2f,
                        fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right Q Badge + Question Text
                SlotBox(sw, sh, 0.710f, 0.252f, 0.126f, 0.070f) {
                    Text("Q${qIndex + 1}", color = Color.White, fontSize = if (compact) 15.sp else 19.sp, fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold)
                }
                SlotBox(sw, sh, 0.584f, 0.332f, 0.380f, 0.124f) {
                    Text(
                        text = qObj.question,
                        color = Color(0xFF0F172A),
                        fontSize = qSize,
                        lineHeight = qSize * 1.2f,
                        fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Options A, B, C, D on Left & Right
                val optYs = listOf(0.490f, 0.581f, 0.672f, 0.763f)
                val optPairs = listOf("A" to qObj.optA, "B" to qObj.optB, "C" to qObj.optC, "D" to qObj.optD)
                optPairs.forEachIndexed { idx, (letter, optText) ->
                    val yNorm = optYs[idx]
                    TemplateOptionSlot(
                        sw = sw, sh = sh,
                        xNorm = 0.049f, yNorm = yNorm, wNorm = 0.353f, hNorm = 0.075f,
                        letter = letter, text = optText,
                        isSelected = p1Choice == letter,
                        isCorrect = qObj.answer == letter,
                        roundLocked = roundLocked,
                        compact = compact,
                        enabled = !roundLocked && p1Choice == null && !battleFinished,
                        onClick = {
                            p1Choice = letter
                            if (firstAnswered == 0) firstAnswered = 1
                            if (letter == qObj.answer) {
                                val pts = if (firstAnswered == 1) 12 else 10
                                p1Score += pts
                                p1Delta = pts
                                SoundEffects.playSpark()
                            } else {
                                SoundEffects.playBubble()
                            }
                        }
                    )
                    TemplateOptionSlot(
                        sw = sw, sh = sh,
                        xNorm = 0.598f, yNorm = yNorm, wNorm = 0.353f, hNorm = 0.075f,
                        letter = letter, text = optText,
                        isSelected = p2Choice == letter,
                        isCorrect = qObj.answer == letter,
                        roundLocked = roundLocked,
                        compact = compact,
                        enabled = !roundLocked && p2Choice == null && !battleFinished,
                        onClick = {
                            p2Choice = letter
                            if (firstAnswered == 0) firstAnswered = 2
                            if (letter == qObj.answer) {
                                val pts = if (firstAnswered == 2) 12 else 10
                                p2Score += pts
                                p2Delta = pts
                                SoundEffects.playSpark()
                            } else {
                                SoundEffects.playBubble()
                            }
                        }
                    )
                }
            }
        }

        // === BOTTOM EXIT HITBOX ===
        Box(
            modifier = Modifier
                .offset(x = sw * 0.435f, y = sh * 0.892f)
                .size(width = sw * 0.130f, height = sh * 0.088f)
                .clip(RoundedCornerShape(28.dp))
                .clickable(enabled = !battleFinished) {
                    SoundEffects.playClick()
                    onClose()
                }
        )
        } // end blurred arena Box

        AnimatedVisibility(
            visible = battleFinished,
            enter = fadeIn(tween(320)) + scaleIn(initialScale = 0.94f, animationSpec = tween(320)),
            exit = fadeOut(tween(200))
        ) {
            QuizBattleWinnerOverlay(
                p1Name = config.player1Name,
                p1Score = p1Score,
                p2Name = config.player2Name,
                p2Score = p2Score,
                compact = compact,
                onReplay = {
                    currentIdx = 0
                    p1Score = 0
                    p2Score = 0
                    p1Delta = 0
                    p2Delta = 0
                    p1Choice = null
                    p2Choice = null
                    firstAnswered = 0
                    timeLeft = (questions.firstOrNull()?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180)
                    roundLocked = false
                    battleFinished = false
                    SoundEffects.playClick()
                },
                onExit = onClose
            )
        }
    }
}

@Composable
private fun DeltaBadge(delta: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF16A34A))
            .border(1.2.dp, Color.White, RoundedCornerShape(10.dp))
            .padding(horizontal = 6.dp, vertical = 1.dp)
    ) {
        Text("+$delta", color = Color.White, fontSize = 11.sp, fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SlotBox(
    sw: Dp,
    sh: Dp,
    xNorm: Float,
    yNorm: Float,
    wNorm: Float,
    hNorm: Float,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .offset(x = sw * xNorm, y = sh * yNorm)
            .size(width = sw * wNorm, height = sh * hNorm),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun TemplateOptionSlot(
    sw: Dp,
    sh: Dp,
    xNorm: Float,
    yNorm: Float,
    wNorm: Float,
    hNorm: Float,
    letter: String,
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    roundLocked: Boolean,
    compact: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val showGreen = (isSelected && isCorrect) || (roundLocked && isCorrect)
    val showRed = isSelected && !isCorrect

    val targetTop by animateColorAsState(
        targetValue = when {
            showGreen -> Color(0xE84ADE80)
            showRed -> Color(0xE8F87171)
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "optTop"
    )
    val targetBot by animateColorAsState(
        targetValue = when {
            showGreen -> Color(0xE816A34A)
            showRed -> Color(0xE8DC2626)
            else -> Color.Transparent
        },
        animationSpec = tween(200),
        label = "optBot"
    )
    val borderColor = when {
        showGreen -> Color(0xFF15803D)
        showRed -> Color(0xFFB91C1C)
        else -> Color.Transparent
    }
    val txtColor = if (showGreen || showRed) Color.White else Color(0xFF0F172A)

    val optBadgeRes = when (letter) {
        "A" -> R.drawable.quiz_3d_opt_a
        "B" -> R.drawable.quiz_3d_opt_b
        "C" -> R.drawable.quiz_3d_opt_c
        else -> R.drawable.quiz_3d_opt_d
    }
    Row(
        modifier = Modifier
            .offset(x = sw * xNorm, y = sh * yNorm)
            .size(width = sw * wNorm, height = sh * hNorm)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(targetTop, targetBot)))
            .then(
                if (showGreen || showRed) Modifier.border(2.2.dp, borderColor, RoundedCornerShape(28.dp))
                else Modifier
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(start = 10.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(optBadgeRes),
            contentDescription = letter,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(if (compact) 30.dp else 38.dp)
        )
        Text(
            text = text,
            color = txtColor,
            fontSize = if (text.length > 28) (if (compact) 13.sp else 15.sp) else (if (compact) 15.sp else 18.sp),
            fontFamily = QuizBodyFont,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showGreen || showRed) {
            Image(
                painter = painterResource(if (showGreen) R.drawable.quiz_3d_tick else R.drawable.quiz_3d_cross),
                contentDescription = if (showGreen) "Correct" else "Wrong",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (compact) 28.dp else 34.dp)
            )
        }
    }
}

@Composable
private fun QuizBattleWinnerOverlay(
    p1Name: String,
    p1Score: Int,
    p2Name: String,
    p2Score: Int,
    compact: Boolean,
    onReplay: () -> Unit,
    onExit: () -> Unit
) {
    val p1First = p1Score >= p2Score
    val firstName = if (p1First) p1Name else p2Name
    val firstScore = if (p1First) p1Score else p2Score
    val firstAvatar = if (p1First) R.drawable.quiz_battle_p1_avatar else R.drawable.quiz_battle_p2_avatar

    val secondName = if (p1First) p2Name else p1Name
    val secondScore = if (p1First) p2Score else p1Score
    val secondAvatar = if (p1First) R.drawable.quiz_battle_p2_avatar else R.drawable.quiz_battle_p1_avatar

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { }
    ) {
        val sw = maxWidth
        val sh = maxHeight

        // User-provided 3D Glass Victory Template (1000392214.png)
        Image(
            painter = painterResource(R.drawable.quiz_battle_victory_template),
            contentDescription = "Victory",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // 1st Place Winner Avatar inside glowing circular frame
        Box(
            modifier = Modifier
                .offset(x = sw * 0.332f, y = sh * 0.425f)
                .size(sh * 0.172f)
                .clip(CircleShape)
                .border(1.5.dp, Color(0xFFBAE6FD), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(firstAvatar),
                contentDescription = firstName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 1st Place Winner Name (top glass bar)
        SlotBox(sw, sh, 0.442f, 0.422f, 0.231f, 0.083f) {
            Text(
                text = firstName,
                color = Color.White,
                fontSize = if (compact) 18.sp else 24.sp,
                fontFamily = QuizDisplayFont,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // 1st Place Points (bottom glass bar, next to Gold Trophy)
        Box(
            modifier = Modifier
                .offset(x = sw * 0.517f, y = sh * 0.517f)
                .size(width = sw * 0.156f, height = sh * 0.086f),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "$firstScore Points",
                color = Color(0xFFFACC15),
                fontSize = if (compact) 18.sp else 24.sp,
                fontFamily = QuizDisplayFont,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        // 2nd Place Runner-up Avatar inside glowing circular frame
        Box(
            modifier = Modifier
                .offset(x = sw * 0.333f, y = sh * 0.639f)
                .size(sh * 0.170f)
                .clip(CircleShape)
                .border(1.5.dp, Color(0xFF93C5FD), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(secondAvatar),
                contentDescription = secondName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 2nd Place Runner-up Name (top glass bar)
        SlotBox(sw, sh, 0.442f, 0.636f, 0.231f, 0.083f) {
            Text(
                text = secondName,
                color = Color.White,
                fontSize = if (compact) 18.sp else 23.sp,
                fontFamily = QuizDisplayFont,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        // 2nd Place Points (bottom glass bar, next to Silver Trophy)
        Box(
            modifier = Modifier
                .offset(x = sw * 0.517f, y = sh * 0.731f)
                .size(width = sw * 0.156f, height = sh * 0.086f),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "$secondScore Points",
                color = Color.White,
                fontSize = if (compact) 18.sp else 23.sp,
                fontFamily = QuizDisplayFont,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        // Bottom Exit Button Hitbox (matches template's 3D glass Exit pill)
        Box(
            modifier = Modifier
                .offset(x = sw * 0.391f, y = sh * 0.858f)
                .size(width = sw * 0.218f, height = sh * 0.114f)
                .clip(RoundedCornerShape(32.dp))
                .clickable {
                    SoundEffects.playClick()
                    onExit()
                }
        )
    }
}
