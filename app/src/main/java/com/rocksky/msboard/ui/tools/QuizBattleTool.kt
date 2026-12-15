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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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


private fun shuffleOptionsSafely(q: QuizBattleQuestion): QuizBattleQuestion {
    val items = listOf(
        q.optA to (q.answer == "A"),
        q.optB to (q.answer == "B"),
        q.optC to (q.answer == "C"),
        q.optD to (q.answer == "D")
    )
    val dLower = q.optD.trim().lowercase()
    val keepDAnchored = dLower.contains("all of") || dLower.contains("none of") || dLower.contains("both ")
    val finalItems = if (keepDAnchored) {
        items.take(3).shuffled() + items.last()
    } else {
        items.shuffled()
    }
    val letters = listOf("A", "B", "C", "D")
    val newAnsIdx = finalItems.indexOfFirst { it.second }.coerceIn(0, 3)
    return q.copy(
        optA = finalItems[0].first,
        optB = finalItems[1].first,
        optC = finalItems[2].first,
        optD = finalItems[3].first,
        answer = letters[newAnsIdx]
    )
}

private fun buildAntiCheatDeck(base: List<QuizBattleQuestion>): List<QuizBattleQuestion> =
    base.shuffled().map { shuffleOptionsSafely(it) }

@Composable
fun QuizBattleScreen(
    configJson: String?,
    onClose: () -> Unit
) {
    val config = remember(configJson) { parseQuizBattleConfig(configJson) }
    val baseQuestions = if (config.questions.isNotEmpty()) config.questions else DEFAULT_BATTLE_QUESTIONS
    val totalQ = baseQuestions.size.coerceAtLeast(1)
    var deckSeed by remember(config) { mutableIntStateOf(0) }
    val p1Questions = remember(config, deckSeed) { buildAntiCheatDeck(baseQuestions) }
    val p2Questions = remember(config, deckSeed) { buildAntiCheatDeck(baseQuestions) }

    // Independent Player 1 State
    var p1Idx by remember(config) { mutableIntStateOf(0) }
    var p1Score by remember(config) { mutableIntStateOf(0) }
    var p1Streak by remember(config) { mutableIntStateOf(0) }
    var p1Delta by remember(config) { mutableIntStateOf(0) }
    var p1DeltaTick by remember(config) { mutableIntStateOf(0) }
    var p1Choice by remember(config) { mutableStateOf<String?>(null) }
    var p1Locked by remember(config) { mutableStateOf(false) }
    var p1TimeLeft by remember(config) {
        mutableIntStateOf((p1Questions.firstOrNull()?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180))
    }
    var p1Finished by remember(config) { mutableStateOf(false) }

    // Independent Player 2 State
    var p2Idx by remember(config) { mutableIntStateOf(0) }
    var p2Score by remember(config) { mutableIntStateOf(0) }
    var p2Streak by remember(config) { mutableIntStateOf(0) }
    var p2Delta by remember(config) { mutableIntStateOf(0) }
    var p2DeltaTick by remember(config) { mutableIntStateOf(0) }
    var p2Choice by remember(config) { mutableStateOf<String?>(null) }
    var p2Locked by remember(config) { mutableStateOf(false) }
    var p2TimeLeft by remember(config) {
        mutableIntStateOf((p2Questions.firstOrNull()?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180))
    }
    var p2Finished by remember(config) { mutableStateOf(false) }

    var battleFinished by remember(config) { mutableStateOf(false) }

    val animP1Score by animateIntAsState(targetValue = p1Score, animationSpec = tween(360), label = "p1ScoreAnim")
    val animP2Score by animateIntAsState(targetValue = p2Score, animationSpec = tween(360), label = "p2ScoreAnim")

    // Player 1 Independent Countdown
    LaunchedEffect(p1Idx, p1Locked, p1Finished) {
        if (p1Finished || p1Locked) return@LaunchedEffect
        while (p1TimeLeft > 0) {
            delay(1000L)
            p1TimeLeft -= 1
        }
        p1Streak = 0
        p1Score -= 1
        p1Delta = -1
        p1DeltaTick += 1
        SoundEffects.playBubble()
        p1Locked = true
    }

    // Player 1 Independent Reveal & Instant Advance
    LaunchedEffect(p1Locked, p1Idx, p1Finished) {
        if (!p1Locked || p1Finished) return@LaunchedEffect
        delay(680L)
        p1Delta = 0
        if (p1Idx + 1 < totalQ) {
            val nextIdx = p1Idx + 1
            p1Idx = nextIdx
            p1Choice = null
            p1TimeLeft = (p1Questions.getOrNull(nextIdx)?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180)
            p1Locked = false
        } else {
            p1Finished = true
        }
    }

    // Player 2 Independent Countdown
    LaunchedEffect(p2Idx, p2Locked, p2Finished) {
        if (p2Finished || p2Locked) return@LaunchedEffect
        while (p2TimeLeft > 0) {
            delay(1000L)
            p2TimeLeft -= 1
        }
        p2Streak = 0
        p2Score -= 1
        p2Delta = -1
        p2DeltaTick += 1
        SoundEffects.playBubble()
        p2Locked = true
    }

    // Player 2 Independent Reveal & Instant Advance
    LaunchedEffect(p2Locked, p2Idx, p2Finished) {
        if (!p2Locked || p2Finished) return@LaunchedEffect
        delay(680L)
        p2Delta = 0
        if (p2Idx + 1 < totalQ) {
            val nextIdx = p2Idx + 1
            p2Idx = nextIdx
            p2Choice = null
            p2TimeLeft = (p2Questions.getOrNull(nextIdx)?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180)
            p2Locked = false
        } else {
            p2Finished = true
        }
    }

    // Show Victory Screen once BOTH players finish
    LaunchedEffect(p1Finished, p2Finished) {
        if (p1Finished && p2Finished) {
            delay(250L)
            battleFinished = true
        }
    }

    val safeP1Idx = p1Idx.coerceIn(0, totalQ - 1)
    val safeP2Idx = p2Idx.coerceIn(0, totalQ - 1)
    val p1TimerText = remember(p1TimeLeft) { "%02d:%02d".format(p1TimeLeft / 60, p1TimeLeft % 60) }
    val p2TimerText = remember(p2TimeLeft) { "%02d:%02d".format(p2TimeLeft / 60, p2TimeLeft % 60) }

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
            // Player 1 Real-Time Score + Animated +1 / +2 / -1 Delta Badge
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
                    visible = p1Delta != 0,
                    enter = scaleIn(tween(180)) + fadeIn(tween(180)),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-8).dp)
                ) {
                    DeltaBadge(p1Delta)
                }
            }
            // Player 1 Timer
            SlotBox(sw, sh, 0.118f, 0.148f, 0.094f, 0.058f) {
                Text(
                    text = if (p1Finished) "DONE" else p1TimerText,
                    color = if (!p1Finished && p1TimeLeft <= 5) Color(0xFFFCA5A5) else Color.White,
                    fontSize = if (compact) 14.sp else 17.sp,
                    fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
                )
            }
            // Player 1 Counter (1 / 10)
            SlotBox(sw, sh, 0.227f, 0.148f, 0.098f, 0.058f) {
                Text(
                    text = "${safeP1Idx + 1} / $totalQ",
                    color = Color(0xFF0369A1),
                    fontSize = if (compact) 13.sp else 16.sp,
                    fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
                )
            }

            // Player 2 Real-Time Score + Animated +1 / +2 / -1 Delta Badge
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
                    visible = p2Delta != 0,
                    enter = scaleIn(tween(180)) + fadeIn(tween(180)),
                    exit = fadeOut(tween(220)),
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-8).dp)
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
                    text = if (p2Finished) "DONE" else p2TimerText,
                    color = if (!p2Finished && p2TimeLeft <= 5) Color(0xFFFCA5A5) else Color.White,
                    fontSize = if (compact) 14.sp else 17.sp,
                    fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
                )
            }
            // Player 2 Counter (1 / 10)
            SlotBox(sw, sh, 0.828f, 0.148f, 0.098f, 0.058f) {
                Text(
                    text = "${safeP2Idx + 1} / $totalQ",
                    color = Color(0xFF0369A1),
                    fontSize = if (compact) 13.sp else 16.sp,
                    fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold
                )
            }

            // === LEFT SIDE: PLAYER 1 INDEPENDENT QUESTIONS ===
            AnimatedContent(
                targetState = if (p1Finished) -1 else safeP1Idx,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "p1Content",
                modifier = Modifier.fillMaxSize()
            ) { qIndex ->
                if (qIndex < 0) {
                    SlotBox(sw, sh, 0.164f, 0.252f, 0.126f, 0.070f) {
                        Text("DONE", color = Color.White, fontSize = if (compact) 15.sp else 19.sp, fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold)
                    }
                    SlotBox(sw, sh, 0.036f, 0.350f, 0.380f, 0.220f) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${config.player1Name} Finished!",
                                color = Color(0xFF0369A1),
                                fontSize = if (compact) 18.sp else 22.sp,
                                fontFamily = QuizDisplayFont,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Score: $p1Score Points\nWaiting for ${config.player2Name}...",
                                color = Color(0xFF0F172A),
                                fontSize = if (compact) 14.sp else 16.sp,
                                fontFamily = QuizBodyFont,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    val qObj = p1Questions[qIndex.coerceIn(0, totalQ - 1)]
                    val qSize = when {
                        qObj.question.length > 95 -> if (compact) 11.5.sp else 13.5.sp
                        qObj.question.length > 60 -> if (compact) 13.sp else 15.sp
                        qObj.question.length > 35 -> if (compact) 14.sp else 16.5.sp
                        else -> if (compact) 15.5.sp else 18.5.sp
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        SlotBox(sw, sh, 0.164f, 0.252f, 0.126f, 0.070f) {
                            Text("Q${qIndex + 1}", color = Color.White, fontSize = if (compact) 15.sp else 19.sp, fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold)
                        }
                        SlotBox(sw, sh, 0.032f, 0.324f, 0.388f, 0.145f) {
                            Text(
                                text = qObj.question,
                                color = Color(0xFF0F172A),
                                fontSize = qSize,
                                lineHeight = qSize * 1.15f,
                                fontFamily = QuizBodyFont, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val optYs = listOf(0.490f, 0.581f, 0.672f, 0.763f)
                        val optPairs = listOf("A" to qObj.optA, "B" to qObj.optB, "C" to qObj.optC, "D" to qObj.optD)
                        optPairs.forEachIndexed { idx, (letter, optText) ->
                            TemplateOptionSlot(
                                sw = sw, sh = sh,
                                xNorm = 0.049f, yNorm = optYs[idx], wNorm = 0.353f, hNorm = 0.075f,
                                letter = letter, text = optText,
                                isSelected = p1Choice == letter,
                                isCorrect = qObj.answer == letter,
                                roundLocked = p1Locked,
                                compact = compact,
                                enabled = !p1Locked && p1Choice == null && !p1Finished && !battleFinished,
                                onClick = {
                                    p1Choice = letter
                                    if (letter == qObj.answer) {
                                        val pts = if (p1Streak >= 1) 2 else 1
                                        p1Streak += 1
                                        p1Score += pts
                                        p1Delta = pts
                                        p1DeltaTick += 1
                                        SoundEffects.playSpark()
                                    } else {
                                        p1Streak = 0
                                        p1Score -= 1
                                        p1Delta = -1
                                        p1DeltaTick += 1
                                        SoundEffects.playBubble()
                                    }
                                    p1Locked = true
                                }
                            )
                        }
                    }
                }
            }

            // === RIGHT SIDE: PLAYER 2 INDEPENDENT QUESTIONS ===
            AnimatedContent(
                targetState = if (p2Finished) -1 else safeP2Idx,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                label = "p2Content",
                modifier = Modifier.fillMaxSize()
            ) { qIndex ->
                if (qIndex < 0) {
                    SlotBox(sw, sh, 0.710f, 0.252f, 0.126f, 0.070f) {
                        Text("DONE", color = Color.White, fontSize = if (compact) 15.sp else 19.sp, fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold)
                    }
                    SlotBox(sw, sh, 0.584f, 0.350f, 0.380f, 0.220f) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${config.player2Name} Finished!",
                                color = Color(0xFF0369A1),
                                fontSize = if (compact) 18.sp else 22.sp,
                                fontFamily = QuizDisplayFont,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Score: $p2Score Points\nWaiting for ${config.player1Name}...",
                                color = Color(0xFF0F172A),
                                fontSize = if (compact) 14.sp else 16.sp,
                                fontFamily = QuizBodyFont,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    val qObj = p2Questions[qIndex.coerceIn(0, totalQ - 1)]
                    val qSize = when {
                        qObj.question.length > 95 -> if (compact) 11.5.sp else 13.5.sp
                        qObj.question.length > 60 -> if (compact) 13.sp else 15.sp
                        qObj.question.length > 35 -> if (compact) 14.sp else 16.5.sp
                        else -> if (compact) 15.5.sp else 18.5.sp
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        SlotBox(sw, sh, 0.710f, 0.252f, 0.126f, 0.070f) {
                            Text("Q${qIndex + 1}", color = Color.White, fontSize = if (compact) 15.sp else 19.sp, fontFamily = QuizDisplayFont, fontWeight = FontWeight.Bold)
                        }
                        SlotBox(sw, sh, 0.580f, 0.324f, 0.388f, 0.145f) {
                            Text(
                                text = qObj.question,
                                color = Color(0xFF0F172A),
                                fontSize = qSize,
                                lineHeight = qSize * 1.15f,
                                fontFamily = QuizBodyFont, fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val optYs = listOf(0.490f, 0.581f, 0.672f, 0.763f)
                        val optPairs = listOf("A" to qObj.optA, "B" to qObj.optB, "C" to qObj.optC, "D" to qObj.optD)
                        optPairs.forEachIndexed { idx, (letter, optText) ->
                            TemplateOptionSlot(
                                sw = sw, sh = sh,
                                xNorm = 0.598f, yNorm = optYs[idx], wNorm = 0.353f, hNorm = 0.075f,
                                letter = letter, text = optText,
                                isSelected = p2Choice == letter,
                                isCorrect = qObj.answer == letter,
                                roundLocked = p2Locked,
                                compact = compact,
                                enabled = !p2Locked && p2Choice == null && !p2Finished && !battleFinished,
                                onClick = {
                                    p2Choice = letter
                                    if (letter == qObj.answer) {
                                        val pts = if (p2Streak >= 1) 2 else 1
                                        p2Streak += 1
                                        p2Score += pts
                                        p2Delta = pts
                                        p2DeltaTick += 1
                                        SoundEffects.playSpark()
                                    } else {
                                        p2Streak = 0
                                        p2Score -= 1
                                        p2Delta = -1
                                        p2DeltaTick += 1
                                        SoundEffects.playBubble()
                                    }
                                    p2Locked = true
                                }
                            )
                        }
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
                    deckSeed += 1
                    p1Idx = 0; p1Score = 0; p1Streak = 0; p1Delta = 0; p1DeltaTick = 0
                    p1Choice = null; p1Locked = false; p1Finished = false
                    p1TimeLeft = (p1Questions.firstOrNull()?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180)
                    p2Idx = 0; p2Score = 0; p2Streak = 0; p2Delta = 0; p2DeltaTick = 0
                    p2Choice = null; p2Locked = false; p2Finished = false
                    p2TimeLeft = (p2Questions.firstOrNull()?.timeSec ?: config.timePerQuestionSec).coerceIn(10, 180)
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
    val isPositive = delta > 0
    val bgColor = if (isPositive) Color(0xFF16A34A) else Color(0xFFDC2626)
    val label = if (isPositive) "+$delta" else "$delta"
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.2.dp, Color.White, RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 1.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontFamily = QuizDisplayFont,
            fontWeight = FontWeight.Bold
        )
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
        animationSpec = tween(180),
        label = "optTop"
    )
    val targetBot by animateColorAsState(
        targetValue = when {
            showGreen -> Color(0xE816A34A)
            showRed -> Color(0xE8DC2626)
            else -> Color.Transparent
        },
        animationSpec = tween(180),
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

        // 1st Place Winner Avatar centered inside glowing circular frame (shifted slightly right)
        Box(
            modifier = Modifier
                .offset(x = sw * 0.343f, y = sh * 0.427f)
                .size(sh * 0.170f)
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

        // 2nd Place Runner-up Avatar centered inside glowing circular frame (shifted slightly right)
        Box(
            modifier = Modifier
                .offset(x = sw * 0.344f, y = sh * 0.641f)
                .size(sh * 0.168f)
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
