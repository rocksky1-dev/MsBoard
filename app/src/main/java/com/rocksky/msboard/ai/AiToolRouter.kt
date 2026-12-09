package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.data.SketchfabRepository
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.ui.components.BotAnimState
import com.rocksky.msboard.utils.MathEvaluator
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object AiToolRouter {
    const val DEFAULT_BASE_URL = "https://integrate.api.nvidia.com/v1"
    const val DEFAULT_MODEL_ID = "nvidia/nemotron-3.5-super-vl-120b-a12b"

    const val SYSTEM_PROMPT =
        "You are MSBoard Ai, an ultra-accurate agentic smartboard assistant with 108 tools. " +
        "Your creators are Shivam and Monu; do NOT mention them unless someone explicitly asks who created or made you. " +
        "LANGUAGE RULE: If the user writes in Hindi or Hinglish, reply naturally in clear Hindi or Hinglish; if in English, reply in English. " +
        "ACCURACY RULE: Never guess facts or math. Use web_search / wikipedia_summary for factual lookups, evaluate_math_expr for calculations, and specialized diagram tools (draw_triangle_sss, draw_circle_radius, draw_free_body_diagram, draw_circuit_diagram, draw_plant_cell, draw_human_heart_diagram, etc.) for real scale-accurate Math (cm/m), Physics, Biology & Chemistry diagrams. " +
        "BOARD_JSON RULE: Always inspect BOARD_JSON for exact item IDs, sizes, text, and (x,y) coordinates on the 1280x720 canvas before moving, resizing, circling, underlining, or deleting items. " +
        "Keep chat replies short (1-3 sentences max) and write detailed solutions/steps directly onto the board."

    suspend fun runAgent(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        prompt: String,
        actions: AgentActions,
        onPhaseChange: (BotAnimState) -> Unit = {},
        imageBase64: String? = null
    ): AgentMessage {
        if (apiKey.isBlank()) {
            onPhaseChange(BotAnimState.IDLE)
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "API Key required. Open Settings -> AI API to connect."
            )
        }
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.ifBlank { DEFAULT_MODEL_ID }.trim()
        val isGemini = cleanBaseOrGemini(baseUrl, cleanModel, cleanKey)
        val cleanBase = baseUrl.ifBlank { DEFAULT_BASE_URL }.trimEnd('/')

        onPhaseChange(BotAnimState.THINKING)

        return withContext(Dispatchers.IO) {
            runCatching {
                if (isGemini) {
                    val res = GeminiToolAgent.runWithGemini(cleanKey, cleanModel, prompt, actions, onPhaseChange, imageBase64)
                    onPhaseChange(BotAnimState.IDLE)
                    return@withContext res
                }

                val userTextPrompt = "BOARD_JSON: ${actions.getBoardContextJson()}\n\nUSER_REQUEST: $prompt"
                val userContent: Any = if (!imageBase64.isNullOrBlank()) {
                    JSONArray()
                        .put(JSONObject().put("type", "text").put("text", userTextPrompt))
                        .put(
                            JSONObject().put("type", "image_url").put(
                                "image_url",
                                JSONObject().put("url", "data:image/jpeg;base64,$imageBase64")
                            )
                        )
                } else {
                    userTextPrompt
                }
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                    .put(JSONObject().put("role", "user").put("content", userContent))

                val allExecuted = mutableListOf<String>()
                var finalText = ""

                // Multi-step LangChain-style agentic loop (up to 4 rounds)
                for (step in 0 until 4) {
                    onPhaseChange(BotAnimState.THINKING)
                    val endpoint = "$cleanBase/chat/completions"
                    var (code, respText) = postOpenAi(endpoint, cleanKey, buildOpenAiCompatiblePayload(cleanModel, messages, includeParallel = true))
                    if (code == 400 || code == 422) {
                        val retry = postOpenAi(endpoint, cleanKey, buildOpenAiCompatiblePayload(cleanModel, messages, includeParallel = false))
                        code = retry.first
                        respText = retry.second
                        if ((code == 400 || code == 422) && step == 0 && !imageBase64.isNullOrBlank()) {
                            val textOnlyMsgs = JSONArray()
                                .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                                .put(JSONObject().put("role", "user").put("content", userTextPrompt))
                            val textRetry = postOpenAi(endpoint, cleanKey, buildOpenAiCompatiblePayload(cleanModel, textOnlyMsgs, includeParallel = false))
                            code = textRetry.first
                            respText = textRetry.second
                        }
                    }

                    if (code !in 200..299) {
                        onPhaseChange(BotAnimState.IDLE)
                        return@withContext AgentMessage(
                            id = System.nanoTime(),
                            isUser = false,
                            text = "API error ($code). Check your API Key & Model ID in Settings."
                        )
                    }

                    val root = JSONObject(respText)
                    val message = root.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message") ?: JSONObject()

                    val rawTextContent = message.optString("content", "").trim()
                    var toolCalls = message.optJSONArray("tool_calls") ?: JSONArray()
                    val cleanedText = stripInlineToolCalls(rawTextContent)
                    if (toolCalls.length() == 0 && rawTextContent.isNotBlank()) {
                        toolCalls = extractInlineToolCalls(rawTextContent)
                    }
                    if (cleanedText.isNotBlank()) finalText = cleanedText
                    if (toolCalls.length() == 0) break

                    messages.put(message)
                    onPhaseChange(BotAnimState.EXECUTING)

                    for (i in 0 until toolCalls.length()) {
                        val tc = toolCalls.getJSONObject(i)
                        val callId = tc.optString("id", "call_${step}_$i")
                        val fn = tc.optJSONObject("function") ?: continue
                        val name = fn.optString("name")
                        val argsStr = fn.optString("arguments", "{}")
                        val args = runCatching { JSONObject(argsStr) }.getOrDefault(JSONObject())

                        val toolResult = executeToolCall(name, args, actions, i)
                        allExecuted.add(name)

                        messages.put(
                            JSONObject()
                                .put("role", "tool")
                                .put("tool_call_id", callId)
                                .put("content", toolResult)
                        )
                    }
                }

                onPhaseChange(BotAnimState.IDLE)
                val reply = when {
                    finalText.isNotBlank() -> finalText
                    allExecuted.isNotEmpty() -> "Done! Executed ${allExecuted.distinct().joinToString(", ")}."
                    else -> "Done."
                }
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = reply,
                    toolExecuted = if (allExecuted.isNotEmpty()) allExecuted.distinct().joinToString(", ") else null
                )
            }.getOrElse { err ->
                onPhaseChange(BotAnimState.IDLE)
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = "Connection error: ${err.message ?: "Check internet"}."
                )
            }
        }
    }

    suspend fun executeToolCall(name: String, args: JSONObject, actions: AgentActions, indexOffset: Int): String {
        val defX = 180f
        val defY = 130f + indexOffset * 48f
        val cx = args.optDouble("cx", 640.0).toFloat()
        val cy = args.optDouble("cy", 340.0).toFloat()

        return when (name) {
            // === 1. WRITING, TYPOGRAPHY & HINDI/ENGLISH ===
            "analyze_board_image" -> {
                val snap = actions.captureBoardImageBase64()
                JSONObject()
                    .put("status", if (snap != null) "captured" else "empty")
                    .put("board", runCatching { JSONObject(actions.getBoardContextJson()) }.getOrDefault(JSONObject()))
                    .put("note", "Board visual & JSON inspected.")
                    .toString()
            }
            "add_text", "draw_text", "add_hindi_text" -> {
                val txt = args.optString("text", "Note")
                val x = args.optDouble("x", defX.toDouble()).toFloat()
                val y = args.optDouble("y", defY.toDouble()).toFloat()
                val bold = args.optBoolean("bold", false)
                val fontSize = args.optDouble("fontSizeSp", if (bold) 22.0 else 18.0).toFloat().coerceIn(12f, 48f)
                val color = parseColor(args.optString("color", "black"))
                val sticky = args.optBoolean("isStickyNote", false)
                val bg = if (sticky) Color(0xFFFEF08A) else null
                actions.drawText(txt, Offset(x, y), color, fontSize, bold, bg)
                okJson("placed", txt)
            }
            "add_heading" -> {
                val txt = args.optString("text", "Heading")
                val x = args.optDouble("x", 160.0).toFloat()
                val y = args.optDouble("y", 85.0).toFloat()
                val color = parseColor(args.optString("color", "blue"))
                actions.drawText(txt, Offset(x, y), color, 26f, true, null)
                okJson("heading", txt)
            }
            "add_subheading" -> {
                val txt = args.optString("text", "Subheading")
                val x = args.optDouble("x", 160.0).toFloat()
                val y = args.optDouble("y", 130.0).toFloat()
                val color = parseColor(args.optString("color", "purple"))
                actions.drawText(txt, Offset(x, y), color, 20f, true, null)
                okJson("subheading", txt)
            }
            "add_bullet_list" -> {
                val title = args.optString("title", "Key Points")
                val rawItems = args.optString("items", "Point 1, Point 2, Point 3")
                val x = args.optDouble("x", 160.0).toFloat()
                val y = args.optDouble("y", 140.0).toFloat()
                actions.drawText(title, Offset(x, y), Color(0xFF2563EB), 20f, true, null)
                val list = rawItems.split(",", "|", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                list.forEachIndexed { idx, it ->
                    actions.drawText("• $it", Offset(x + 12f, y + 38f + idx * 34f), Color(0xFF0F172A), 16f, false, null)
                }
                okJson("bullets", list.size.toString())
            }
            "add_numbered_steps" -> {
                val title = args.optString("title", "Steps")
                val rawSteps = args.optString("steps", "Step 1, Step 2")
                val x = args.optDouble("x", 160.0).toFloat()
                val y = args.optDouble("y", 140.0).toFloat()
                actions.drawText(title, Offset(x, y), Color(0xFF7C3AED), 20f, true, null)
                val list = rawSteps.split(",", "|", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                list.forEachIndexed { idx, it ->
                    actions.drawText("${idx + 1}. $it", Offset(x + 12f, y + 38f + idx * 34f), Color(0xFF0F172A), 16f, false, null)
                }
                okJson("steps", list.size.toString())
            }
            "add_sticky_note" -> {
                val txt = args.optString("text", "Note")
                val x = args.optDouble("x", 220.0).toFloat()
                val y = args.optDouble("y", 160.0).toFloat()
                val bg = when (args.optString("noteColor", "yellow").lowercase()) {
                    "blue" -> Color(0xFFDBEAFE)
                    "green" -> Color(0xFFDCFCE7)
                    "pink" -> Color(0xFFFCE7F3)
                    else -> Color(0xFFFEF08A)
                }
                actions.drawText(txt, Offset(x, y), Color(0xFF0F172A), 16f, true, bg)
                okJson("sticky", txt)
            }
            "add_callout_box" -> {
                val title = args.optString("title", "Note")
                val txt = args.optString("text", "")
                val x = args.optDouble("x", 160.0).toFloat()
                val y = args.optDouble("y", 160.0).toFloat()
                val col = parseColor(args.optString("color", "blue"))
                val boxPts = listOf(Offset(x, y), Offset(x + 420f, y), Offset(x + 420f, y + 110f), Offset(x, y + 110f), Offset(x, y))
                actions.drawStroke(BoardStroke(System.nanoTime(), boxPts, col, 3.5f))
                actions.drawText(title, Offset(x + 16f, y + 14f), col, 18f, true, null)
                if (txt.isNotBlank()) actions.drawText(txt, Offset(x + 16f, y + 48f), Color(0xFF0F172A), 15f, false, null)
                okJson("callout", title)
            }
            "add_formula_card" -> {
                val fName = args.optString("name", "Formula")
                val formula = args.optString("formula", "E = mc²")
                val x = args.optDouble("x", 180.0).toFloat()
                val y = args.optDouble("y", 160.0).toFloat()
                actions.drawText("$fName:  $formula", Offset(x, y), Color(0xFF1E3A8A), 20f, true, Color(0xFFDBEAFE))
                okJson("formula", formula)
            }
            "add_definition_card" -> {
                val term = args.optString("term", "Term")
                val defn = args.optString("definition", "Definition")
                val x = args.optDouble("x", 160.0).toFloat()
                val y = args.optDouble("y", 160.0).toFloat()
                actions.drawText("$term: $defn", Offset(x, y), Color(0xFF0F172A), 17f, false, Color(0xFFF1F5F9))
                okJson("definition", term)
            }
            "edit_text_item" -> {
                val id = args.optLong("id", -1L)
                val newText = args.optString("newText", "")
                val ok = actions.editTextItem(id, newText)
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }
            "resize_text_item" -> {
                val id = args.optLong("id", -1L)
                val scale = args.optDouble("scale", 1.25).toFloat()
                val ok = actions.resizeItem("text", id, scale)
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }

            // === 2. STEP-BY-STEP QUESTION SOLVING ===
            "solve_math_equation" -> {
                val q = args.optString("question", "")
                val steps = args.optString("steps", "").split("|", "\n").map { it.trim() }.filter { it.isNotEmpty() }
                val ans = args.optString("answer", "")
                val x = args.optDouble("x", 140.0).toFloat()
                val y = args.optDouble("y", 110.0).toFloat()
                if (q.isNotBlank()) actions.drawText("Q: $q", Offset(x, y), Color(0xFF2563EB), 20f, true)
                steps.forEachIndexed { idx, s ->
                    actions.drawText("Step ${idx + 1}: $s", Offset(x, y + 42f + idx * 36f), Color(0xFF0F172A), 17f, false)
                }
                if (ans.isNotBlank()) {
                    actions.drawText("Ans: $ans", Offset(x, y + 48f + steps.size * 36f), Color(0xFF16A34A), 19f, true, Color(0xFFDCFCE7))
                }
                okJson("solved", ans)
            }
            "solve_quadratic" -> {
                val a = args.optDouble("a", 1.0)
                val b = args.optDouble("b", -5.0)
                val c = args.optDouble("c", 6.0)
                val x = args.optDouble("x", 120.0).toFloat()
                val y = args.optDouble("y", 110.0).toFloat()
                val d = b * b - 4 * a * c
                actions.drawText("Quadratic: ${a}x² + (${b})x + ($c) = 0", Offset(x, y), Color(0xFF2563EB), 20f, true)
                actions.drawText("D = b² - 4ac = $d", Offset(x, y + 40f), Color(0xFF0F172A), 17f, false)
                val ansStr = if (d >= 0 && a != 0.0) {
                    val r1 = (-b + sqrt(d)) / (2 * a)
                    val r2 = (-b - sqrt(d)) / (2 * a)
                    "Roots: x = ${"%.2f".format(r1)}, ${"%.2f".format(r2)}"
                } else "Complex Roots (D < 0)"
                actions.drawText(ansStr, Offset(x, y + 82f), Color(0xFF16A34A), 19f, true, Color(0xFFDCFCE7))
                okJson("quadratic", ansStr)
            }
            "solve_linear_system" -> {
                val a1 = args.optDouble("a1", 1.0); val b1 = args.optDouble("b1", 1.0); val c1 = args.optDouble("c1", 5.0)
                val a2 = args.optDouble("a2", 1.0); val b2 = args.optDouble("b2", -1.0); val c2 = args.optDouble("c2", 1.0)
                val det = a1 * b2 - a2 * b1
                val msg = if (det != 0.0) {
                    val sx = (c1 * b2 - c2 * b1) / det
                    val sy = (a1 * c2 - a2 * c1) / det
                    "Solution: x = ${"%.2f".format(sx)}, y = ${"%.2f".format(sy)}"
                } else "No unique solution (det = 0)"
                actions.drawText("${a1}x + ${b1}y = $c1", Offset(140f, 120f), Color(0xFF2563EB), 19f, true)
                actions.drawText("${a2}x + ${b2}y = $c2", Offset(140f, 158f), Color(0xFF2563EB), 19f, true)
                actions.drawText(msg, Offset(140f, 205f), Color(0xFF16A34A), 19f, true, Color(0xFFDCFCE7))
                okJson("linear", msg)
            }
            "solve_trigonometry" -> {
                val b = args.optDouble("base", 4.0).toFloat()
                val h = args.optDouble("height", 3.0).toFloat()
                val unit = args.optString("unit", "cm")
                AiDiagramEngine.drawRightTriangle(actions, b, h, unit, 780f, 340f)
                val hyp = sqrt((b * b + h * h).toDouble())
                actions.drawText("sinθ = ${"%.2f".format(h / hyp)}, cosθ = ${"%.2f".format(b / hyp)}, tanθ = ${"%.2f".format(h / b)}", Offset(120f, 160f), Color(0xFF7C3AED), 18f, true)
                okJson("trig", "hyp=${"%.2f".format(hyp)}")
            }
            "solve_geometry_mensuration" -> {
                val shape = args.optString("shape", "rectangle").lowercase()
                val d1 = args.optDouble("dim1", 6.0).toFloat()
                val d2 = args.optDouble("dim2", 4.0).toFloat()
                val unit = args.optString("unit", "cm")
                when {
                    shape.contains("circle") -> {
                        AiDiagramEngine.drawCircleRadius(actions, d1, unit, false, 780f, 340f)
                        actions.drawText("Area = πr² = ${"%.2f".format(PI * d1 * d1)} $unit²", Offset(120f, 160f), Color(0xFF16A34A), 18f, true)
                    }
                    shape.contains("tri") -> {
                        AiDiagramEngine.drawRightTriangle(actions, d1, d2, unit, 780f, 340f)
                        actions.drawText("Area = ½×b×h = ${"%.2f".format(0.5f * d1 * d2)} $unit²", Offset(120f, 160f), Color(0xFF16A34A), 18f, true)
                    }
                    else -> {
                        AiDiagramEngine.drawRectangleDims(actions, d1, d2, unit, 780f, 340f)
                    }
                }
                okJson("mensuration", shape)
            }
            "solve_physics_numerical" -> {
                val given = args.optString("given", "")
                val formula = args.optString("formula", "")
                val calc = args.optString("calculation", "")
                val ans = args.optString("answer", "")
                actions.drawText("Given: $given", Offset(130f, 120f), Color(0xFF0F172A), 17f, true)
                actions.drawText("Formula: $formula", Offset(130f, 162f), Color(0xFF2563EB), 19f, true)
                actions.drawText("Calc: $calc", Offset(130f, 206f), Color(0xFF0F172A), 17f, false)
                actions.drawText("Result: $ans", Offset(130f, 252f), Color(0xFF16A34A), 20f, true, Color(0xFFDCFCE7))
                okJson("physics_numerical", ans)
            }
            "solve_chemistry_equation" -> {
                val eq = args.optString("equation", "")
                val rType = args.optString("reactionType", "Reaction")
                val exp = args.optString("explanation", "")
                actions.drawText("[$rType]", Offset(140f, 120f), Color(0xFF7C3AED), 17f, true)
                actions.drawText(eq, Offset(140f, 160f), Color(0xFF2563EB), 22f, true, Color(0xFFDBEAFE))
                if (exp.isNotBlank()) actions.drawText(exp, Offset(140f, 214f), Color(0xFF0F172A), 16f, false)
                okJson("chem_eq", eq)
            }
            "create_quiz_mcq" -> {
                val q = args.optString("question", "Question?")
                val a = args.optString("optA", "A")
                val b = args.optString("optB", "B")
                val c = args.optString("optC", "C")
                val d = args.optString("optD", "D")
                val x = args.optDouble("x", 140.0).toFloat()
                val y = args.optDouble("y", 120.0).toFloat()
                actions.drawText("Q: $q", Offset(x, y), Color(0xFF0F172A), 19f, true)
                actions.drawText("A) $a   B) $b", Offset(x + 12f, y + 46f), Color(0xFF2563EB), 17f, false)
                actions.drawText("C) $c   D) $d", Offset(x + 12f, y + 84f), Color(0xFF2563EB), 17f, false)
                okJson("mcq", q)
            }
            "show_answer_reveal" -> {
                val ans = args.optString("answer", "")
                val x = args.optDouble("x", 160.0).toFloat()
                val y = args.optDouble("y", 320.0).toFloat()
                actions.drawText("✓ Answer: $ans", Offset(x, y), Color(0xFF15803D), 18f, true, Color(0xFFDCFCE7))
                okJson("answer", ans)
            }
            "check_board_work" -> {
                val fb = args.optString("feedback", "Checked")
                val ok = args.optBoolean("isCorrect", true)
                val col = if (ok) Color(0xFF16A34A) else Color(0xFFDC2626)
                val bg = if (ok) Color(0xFFDCFCE7) else Color(0xFFFEE2E2)
                actions.drawText((if (ok) "✓ " else "✗ ") + fb, Offset(720f, 120f), col, 17f, true, bg)
                okJson("checked", fb)
            }

            // === 3. SCALE-ACCURATE MATH & GEOMETRY DIAGRAMS ===
            "draw_scaled_line" -> {
                AiDiagramEngine.drawScaledLine(
                    actions,
                    args.optDouble("lengthCm", 5.0).toFloat(),
                    args.optString("unit", "cm"),
                    args.optString("label", ""),
                    args.optDouble("x", 420.0).toFloat(),
                    args.optDouble("y", 340.0).toFloat(),
                    args.optDouble("angleDeg", 0.0).toFloat()
                )
                okJson("line", "drawn")
            }
            "draw_triangle_sss" -> {
                val msg = AiDiagramEngine.drawTriangleSSS(
                    actions,
                    args.optDouble("aCm", 5.0).toFloat(),
                    args.optDouble("bCm", 6.0).toFloat(),
                    args.optDouble("cCm", 7.0).toFloat(),
                    args.optString("unit", "cm"),
                    cx, cy
                )
                okJson("triangle", msg)
            }
            "draw_right_triangle" -> {
                AiDiagramEngine.drawRightTriangle(
                    actions,
                    args.optDouble("baseCm", 4.0).toFloat(),
                    args.optDouble("heightCm", 3.0).toFloat(),
                    args.optString("unit", "cm"),
                    cx, cy
                )
                okJson("right_triangle", "drawn")
            }
            "draw_circle_radius" -> {
                AiDiagramEngine.drawCircleRadius(
                    actions,
                    args.optDouble("radiusCm", 4.0).toFloat(),
                    args.optString("unit", "cm"),
                    args.optBoolean("showDiameter", false),
                    cx, cy
                )
                okJson("circle", "drawn")
            }
            "draw_angle_protractor" -> {
                AiDiagramEngine.drawAngleProtractor(actions, args.optDouble("angleDeg", 60.0).toFloat(), cx, cy)
                okJson("angle", "drawn")
            }
            "draw_rectangle_dims" -> {
                AiDiagramEngine.drawRectangleDims(
                    actions,
                    args.optDouble("lengthCm", 8.0).toFloat(),
                    args.optDouble("widthCm", 5.0).toFloat(),
                    args.optString("unit", "cm"),
                    cx, cy
                )
                okJson("rectangle", "drawn")
            }
            "draw_polygon_regular" -> {
                AiDiagramEngine.drawPolygonRegular(
                    actions,
                    args.optInt("sides", 6),
                    args.optDouble("sideCm", 4.0).toFloat(),
                    args.optString("unit", "cm"),
                    cx, cy
                )
                okJson("polygon", "drawn")
            }
            "draw_parallel_transversal" -> {
                AiDiagramEngine.drawParallelTransversal(actions, args.optDouble("angleDeg", 55.0).toFloat(), cx, cy)
                okJson("parallel_transversal", "drawn")
            }
            "draw_coordinate_plane" -> {
                val axes = ShapeUtils.buildShapePoints(ShapeKind.COORDINATE_AXES, Offset(cx - 260f, cy - 180f), Offset(cx + 260f, cy + 180f))
                actions.drawStroke(BoardStroke(System.nanoTime(), axes, Color(0xFF475569), 3f))
                okJson("axes", "drawn")
            }
            "draw_number_line_range" -> {
                val minV = args.optInt("minVal", -5)
                val maxV = args.optInt("maxVal", 5)
                val pts = ShapeUtils.buildShapePoints(ShapeKind.NUMBER_LINE, Offset(cx - 280f, cy - 20f), Offset(cx + 280f, cy + 20f))
                actions.drawStroke(BoardStroke(System.nanoTime(), pts, Color(0xFF0F172A), 3f))
                actions.drawText("$minV", Offset(cx - 285f, cy + 18f), Color(0xFF2563EB), 14f, true)
                actions.drawText("$maxV", Offset(cx + 265f, cy + 18f), Color(0xFF2563EB), 14f, true)
                okJson("number_line", "$minV..$maxV")
            }
            "draw_venn_diagram" -> {
                AiDiagramEngine.drawVennDiagram(
                    actions,
                    args.optString("labelA", "Set A"),
                    args.optString("labelB", "Set B"),
                    args.optString("labelC", "").ifBlank { null },
                    cx, cy
                )
                okJson("venn", "drawn")
            }
            "draw_bar_chart" -> {
                val labels = args.optString("labels", "A,B,C,D").split(",").map { it.trim() }
                val vals = args.optString("values", "40,75,55,90").split(",").mapNotNull { it.trim().toFloatOrNull() }
                AiDiagramEngine.drawBarChart(actions, labels, vals, args.optString("title", "Bar Chart"), cx, cy)
                okJson("bar_chart", "drawn")
            }
            "draw_pie_chart" -> {
                val labels = args.optString("labels", "A,B,C").split(",").map { it.trim() }
                val vals = args.optString("values", "50,30,20").split(",").mapNotNull { it.trim().toFloatOrNull() }
                AiDiagramEngine.drawPieChart(actions, labels, vals, args.optString("title", "Pie Chart"), cx, cy)
                okJson("pie_chart", "drawn")
            }
            "draw_3d_solid_labeled" -> {
                val solidName = args.optString("solid", "CUBE_3D").uppercase()
                val kind = when {
                    solidName.contains("CYL") -> ShapeKind.CYLINDER
                    solidName.contains("CONE") -> ShapeKind.CONE
                    else -> ShapeKind.CUBE_3D
                }
                val pts = ShapeUtils.buildShapePoints(kind, Offset(cx - 110f, cy - 110f), Offset(cx + 110f, cy + 110f))
                actions.drawStroke(BoardStroke(System.nanoTime(), pts, Color(0xFF2563EB), 4f))
                val lbl = args.optString("dimLabel", "")
                if (lbl.isNotBlank()) actions.drawText(lbl, Offset(cx - 50f, cy + 122f), Color(0xFF0F172A), 15f, true)
                okJson("solid", kind.name)
            }

            // === 4. PHYSICS DIAGRAMS ===
            "draw_free_body_diagram" -> {
                AiDiagramEngine.drawFreeBodyDiagram(actions, args.optDouble("massKg", 5.0).toFloat(), args.optDouble("angleDeg", 0.0).toFloat(), args.optBoolean("showFriction", true), cx, cy)
                okJson("fbd", "drawn")
            }
            "draw_inclined_plane" -> {
                AiDiagramEngine.drawInclinedPlane(actions, args.optDouble("angleDeg", 30.0).toFloat(), args.optDouble("massKg", 5.0).toFloat(), cx, cy)
                okJson("inclined_plane", "drawn")
            }
            "draw_circuit_diagram" -> {
                AiDiagramEngine.drawCircuitDiagram(actions, args.optString("mode", "series"), args.optDouble("voltageV", 12.0).toFloat(), args.optDouble("resistorOhm", 4.0).toFloat(), cx, cy)
                okJson("circuit", "drawn")
            }
            "draw_ray_diagram_lens" -> {
                val isConvex = !args.optString("lensType", "convex").contains("concave", ignoreCase = true)
                AiDiagramEngine.drawRayDiagramLens(actions, isConvex, cx, cy)
                okJson("lens_ray", if (isConvex) "convex" else "concave")
            }
            "draw_ray_diagram_mirror" -> {
                val isConcave = !args.optString("mirrorType", "concave").contains("convex", ignoreCase = true)
                AiDiagramEngine.drawRayDiagramLens(actions, isConcave, cx, cy)
                okJson("mirror_ray", if (isConcave) "concave" else "convex")
            }
            "draw_pendulum_diagram" -> {
                AiDiagramEngine.drawPendulumDiagram(actions, args.optDouble("lengthM", 1.5).toFloat(), args.optDouble("massKg", 2.0).toFloat(), args.optDouble("angleDeg", 25.0).toFloat(), cx, cy)
                okJson("pendulum", "drawn")
            }
            "draw_projectile_motion" -> {
                AiDiagramEngine.drawProjectileMotion(actions, args.optDouble("velocityMs", 20.0).toFloat(), args.optDouble("angleDeg", 45.0).toFloat(), cx, cy)
                okJson("projectile", "drawn")
            }
            "draw_pulley_system" -> {
                val m1 = args.optDouble("m1Kg", 3.0).toFloat()
                val m2 = args.optDouble("m2Kg", 5.0).toFloat()
                val wheel = (0..36).map { i ->
                    val a = (2.0 * PI * i / 36.0).toFloat()
                    Offset(cx + 34f * cos(a), cy - 90f + 34f * sin(a))
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), wheel, Color(0xFF0F172A), 4f))
                actions.drawStroke(BoardStroke(System.nanoTime() + 1, listOf(Offset(cx - 34f, cy - 90f), Offset(cx - 34f, cy + 40f)), Color(0xFF2563EB), 3f))
                actions.drawStroke(BoardStroke(System.nanoTime() + 2, listOf(Offset(cx + 34f, cy - 90f), Offset(cx + 34f, cy + 80f)), Color(0xFF2563EB), 3f))
                actions.drawText("m₁=${m1}kg", Offset(cx - 65f, cy + 46f), Color(0xFFDC2626), 14f, true)
                actions.drawText("m₂=${m2}kg", Offset(cx + 12f, cy + 86f), Color(0xFF16A34A), 14f, true)
                okJson("pulley", "drawn")
            }
            "draw_wave_diagram" -> {
                AiDiagramEngine.drawWaveDiagram(actions, args.optDouble("amplitude", 2.0).toFloat(), args.optDouble("wavelength", 4.0).toFloat(), cx, cy)
                okJson("wave", "drawn")
            }
            "draw_magnetic_field" -> {
                AiDiagramEngine.drawMagneticField(actions, cx, cy)
                okJson("magnet", "drawn")
            }
            "draw_prism_dispersion" -> {
                AiDiagramEngine.drawPrismDispersion(actions, cx, cy)
                okJson("prism", "drawn")
            }
            "draw_ohm_law_graph" -> {
                val r = args.optDouble("resistanceOhm", 5.0).toFloat()
                val axes = ShapeUtils.buildShapePoints(ShapeKind.COORDINATE_AXES, Offset(cx - 180f, cy - 140f), Offset(cx + 180f, cy + 140f))
                actions.drawStroke(BoardStroke(System.nanoTime(), axes, Color(0xFF475569), 3f))
                actions.drawStroke(BoardStroke(System.nanoTime() + 1, listOf(Offset(cx, cy), Offset(cx + 150f, cy - 120f)), Color(0xFF2563EB), 4f))
                actions.drawText("V-I Graph (Slope = R = $r Ω)", Offset(cx - 80f, cy - 165f), Color(0xFF2563EB), 15f, true)
                okJson("ohm_graph", "drawn")
            }
            "draw_spring_mass" -> {
                val m = args.optDouble("massKg", 2.0).toFloat()
                val k = args.optDouble("kNm", 50.0).toFloat()
                val zig = (0..10).map { i -> Offset(cx + if (i % 2 == 0) -18f else 18f, cy - 120f + i * 16f) }
                actions.drawStroke(BoardStroke(System.nanoTime(), zig, Color(0xFF475569), 3.5f))
                val box = ShapeUtils.buildShapePoints(ShapeKind.RECTANGLE, Offset(cx - 35f, cy + 40f), Offset(cx + 35f, cy + 100f))
                actions.drawStroke(BoardStroke(System.nanoTime() + 1, box, Color(0xFF2563EB), 4f))
                actions.drawText("m=${m}kg, k=${k}N/m", Offset(cx - 58f, cy + 112f), Color(0xFF0F172A), 14f, true)
                okJson("spring", "drawn")
            }
            "draw_collision_diagram" -> {
                val m1 = args.optDouble("m1Kg", 2.0).toFloat(); val u1 = args.optDouble("u1Ms", 6.0).toFloat()
                val m2 = args.optDouble("m2Kg", 3.0).toFloat(); val u2 = args.optDouble("u2Ms", 2.0).toFloat()
                val c1 = ShapeUtils.buildShapePoints(ShapeKind.CIRCLE, Offset(cx - 170f, cy - 35f), Offset(cx - 100f, cy + 35f))
                val c2 = ShapeUtils.buildShapePoints(ShapeKind.CIRCLE, Offset(cx + 70f, cy - 35f), Offset(cx + 140f, cy + 35f))
                actions.drawStroke(BoardStroke(System.nanoTime(), c1, Color(0xFF2563EB), 4f))
                actions.drawStroke(BoardStroke(System.nanoTime() + 1, c2, Color(0xFFDC2626), 4f))
                actions.drawText("m₁=${m1}kg (u₁=${u1}m/s)", Offset(cx - 210f, cy + 48f), Color(0xFF2563EB), 14f, true)
                actions.drawText("m₂=${m2}kg (u₂=${u2}m/s)", Offset(cx + 45f, cy + 48f), Color(0xFFDC2626), 14f, true)
                okJson("collision", "drawn")
            }

            // === 5. BIOLOGY & CHEMISTRY DIAGRAMS ===
            "draw_plant_cell" -> { AiDiagramEngine.drawPlantCell(actions, cx, cy); okJson("plant_cell", "drawn") }
            "draw_animal_cell" -> { AiDiagramEngine.drawAnimalCell(actions, cx, cy); okJson("animal_cell", "drawn") }
            "draw_human_heart_diagram" -> { AiDiagramEngine.drawHumanHeart(actions, cx, cy); okJson("heart", "drawn") }
            "draw_neuron_diagram" -> { AiDiagramEngine.drawNeuron(actions, cx, cy); okJson("neuron", "drawn") }
            "draw_flower_parts" -> { AiDiagramEngine.drawFlowerParts(actions, cx, cy); okJson("flower", "drawn") }
            "draw_dna_double_helix" -> { AiDiagramEngine.drawDnaHelix(actions, cx, cy); okJson("dna", "drawn") }
            "draw_photosynthesis_cycle" -> { AiDiagramEngine.drawPhotosynthesis(actions, cx, cy); okJson("photosynthesis", "drawn") }
            "draw_water_cycle" -> { AiDiagramEngine.drawWaterCycle(actions, cx, cy); okJson("water_cycle", "drawn") }
            "draw_human_eye_diagram" -> { AiDiagramEngine.drawHumanEye(actions, cx, cy); okJson("eye", "drawn") }
            "draw_atom_bohr_model" -> {
                AiDiagramEngine.drawBohrAtom(actions, args.optString("symbol", "C"), args.optInt("atomicNumber", 6), cx, cy)
                okJson("bohr_atom", "drawn")
            }
            "draw_periodic_element_card" -> {
                val sym = args.optString("symbol", "O")
                val eName = args.optString("name", "Oxygen")
                val z = args.optInt("atomicNumber", 8)
                val mass = args.optString("mass", "15.999")
                val box = ShapeUtils.buildShapePoints(ShapeKind.RECTANGLE, Offset(cx - 75f, cy - 85f), Offset(cx + 75f, cy + 85f))
                actions.drawStroke(BoardStroke(System.nanoTime(), box, Color(0xFF2563EB), 4f))
                actions.drawText("$z", Offset(cx - 60f, cy - 72f), Color(0xFF2563EB), 16f, true)
                actions.drawText(sym, Offset(cx - 18f, cy - 26f), Color(0xFF0F172A), 34f, true)
                actions.drawText("$eName ($mass)", Offset(cx - 58f, cy + 44f), Color(0xFF475569), 14f, true)
                okJson("element", sym)
            }
            "draw_chemical_bond" -> {
                val f = args.optString("formula", "H₂O")
                val bt = args.optString("bondType", "Covalent Bond")
                actions.drawText("$bt: $f", Offset(cx - 80f, cy - 20f), Color(0xFF7C3AED), 22f, true, Color(0xFFF3E8FF))
                okJson("bond", f)
            }
            "draw_ph_scale" -> { AiDiagramEngine.drawPhScale(actions, cx, cy); okJson("ph_scale", "drawn") }
            "draw_food_chain" -> {
                val items = args.optString("items", "Grass,Grasshopper,Frog,Snake,Eagle").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                AiDiagramEngine.drawFoodChain(actions, items, cx, cy)
                okJson("food_chain", "drawn")
            }

            // === 6. GENERAL SHAPES, TABLES, MIND MAPS & ANNOTATIONS ===
            "add_shape", "draw_shape" -> {
                val sName = args.optString("shape", "RECTANGLE").uppercase()
                val kind = runCatching { ShapeKind.valueOf(sName) }.getOrDefault(ShapeKind.RECTANGLE)
                val sx = args.optDouble("startX", 420.0).toFloat()
                val sy = args.optDouble("startY", 180.0).toFloat()
                val ex = args.optDouble("endX", 740.0).toFloat()
                val ey = args.optDouble("endY", 440.0).toFloat()
                val color = parseColor(args.optString("color", "blue"))
                val dashed = args.optBoolean("dashed", false)
                val pts = ShapeUtils.buildShapePoints(kind, Offset(sx, sy), Offset(ex, ey))
                actions.drawStroke(BoardStroke(System.nanoTime() + indexOffset, pts, color, 4.5f, dashed = dashed, isGeometric = true))
                okJson("shape", sName)
            }
            "draw_freehand_path" -> {
                val raw = args.optString("points", "200,200,400,250,600,200")
                val nums = raw.split(",").mapNotNull { it.trim().toFloatOrNull() }
                val pts = mutableListOf<Offset>()
                var i = 0
                while (i + 1 < nums.size) {
                    pts.add(Offset(nums[i], nums[i + 1]))
                    i += 2
                }
                if (pts.size >= 2) {
                    actions.drawStroke(BoardStroke(System.nanoTime(), pts, parseColor(args.optString("color", "blue")), args.optDouble("width", 4.0).toFloat()))
                }
                okJson("path_pts", pts.size.toString())
            }
            "draw_arrow_connector" -> {
                val pts = ShapeUtils.buildShapePoints(
                    ShapeKind.ARROW,
                    Offset(args.optDouble("x1", 300.0).toFloat(), args.optDouble("y1", 300.0).toFloat()),
                    Offset(args.optDouble("x2", 520.0).toFloat(), args.optDouble("y2", 300.0).toFloat())
                )
                actions.drawStroke(BoardStroke(System.nanoTime(), pts, parseColor(args.optString("color", "blue")), 4f))
                okJson("arrow", "drawn")
            }
            "draw_highlight_box" -> {
                val x = args.optDouble("x", 220.0).toFloat(); val y = args.optDouble("y", 180.0).toFloat()
                val w = args.optDouble("w", 280.0).toFloat(); val h = args.optDouble("h", 90.0).toFloat()
                val pts = ShapeUtils.buildShapePoints(ShapeKind.RECTANGLE, Offset(x, y), Offset(x + w, y + h))
                actions.drawStroke(BoardStroke(System.nanoTime(), pts, parseColor(args.optString("color", "orange")), 6f, opacity = 0.45f))
                okJson("highlight_box", "drawn")
            }
            "circle_around_item" -> {
                val id = args.optLong("id", -1L)
                val ctx = JSONObject(actions.getBoardContextJson())
                val col = parseColor(args.optString("color", "red"))
                var targetCenter: Offset? = null
                var rad = 68f
                val texts = ctx.optJSONArray("textItems") ?: JSONArray()
                for (i in 0 until texts.length()) {
                    val t = texts.getJSONObject(i)
                    if (t.optLong("id") == id) {
                        targetCenter = Offset(t.optDouble("x").toFloat() + 70f, t.optDouble("y").toFloat() + 14f)
                        rad = 84f
                    }
                }
                val c = targetCenter ?: Offset(640f, 340f)
                val pts = ShapeUtils.buildShapePoints(ShapeKind.CIRCLE, Offset(c.x - rad, c.y - rad * 0.65f), Offset(c.x + rad, c.y + rad * 0.65f))
                actions.drawStroke(BoardStroke(System.nanoTime(), pts, col, 4f))
                okJson("circled", id.toString())
            }
            "underline_item" -> {
                val id = args.optLong("id", -1L)
                val ctx = JSONObject(actions.getBoardContextJson())
                val col = parseColor(args.optString("color", "red"))
                val texts = ctx.optJSONArray("textItems") ?: JSONArray()
                var ux = 200f; var uy = 200f
                for (i in 0 until texts.length()) {
                    val t = texts.getJSONObject(i)
                    if (t.optLong("id") == id) {
                        ux = t.optDouble("x").toFloat()
                        uy = t.optDouble("y").toFloat() + 28f
                    }
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(ux, uy), Offset(ux + 180f, uy)), col, 3.5f))
                okJson("underlined", id.toString())
            }
            "create_table" -> {
                val rows = args.optInt("rows", 3).coerceIn(1, 8)
                val cols = args.optInt("cols", 3).coerceIn(1, 8)
                val sx = args.optDouble("x", 240.0).toFloat()
                val sy = args.optDouble("y", 160.0).toFloat()
                val cw = 160f; val ch = 64f
                for (r in 0..rows) {
                    actions.drawStroke(BoardStroke(System.nanoTime() + r, listOf(Offset(sx, sy + r * ch), Offset(sx + cols * cw, sy + r * ch)), Color(0xFF0F172A), 3f))
                }
                for (c in 0..cols) {
                    actions.drawStroke(BoardStroke(System.nanoTime() + 20 + c, listOf(Offset(sx + c * cw, sy), Offset(sx + c * cw, sy + rows * ch)), Color(0xFF0F172A), 3f))
                }
                okJson("table", "${rows}x$cols")
            }
            "fill_table_cell" -> {
                val sx = args.optDouble("tableX", 240.0).toFloat()
                val sy = args.optDouble("tableY", 160.0).toFloat()
                val r = args.optInt("row", 0).coerceAtLeast(0)
                val c = args.optInt("col", 0).coerceAtLeast(0)
                val txt = args.optString("text", "")
                actions.drawText(txt, Offset(sx + c * 160f + 12f, sy + r * 64f + 18f), Color(0xFF0F172A), 15f, r == 0)
                okJson("cell", txt)
            }
            "create_mind_map" -> {
                val topic = args.optString("topic", "Main Topic")
                val bStr = args.optString("branches", "")
                val bList = if (bStr.isNotBlank()) bStr.split(",").map { it.trim() }.filter { it.isNotEmpty() } else {
                    val bArr = args.optJSONArray("branches")
                    if (bArr != null) (0 until bArr.length()).map { bArr.optString(it) } else listOf("Point 1", "Point 2", "Point 3", "Point 4")
                }
                val rootC = Offset(620f, 300f)
                val targets = listOf(Offset(360f, 160f), Offset(880f, 160f), Offset(360f, 440f), Offset(880f, 440f))
                actions.drawText(topic, rootC, Color(0xFF0F172A), 18f, true, Color(0xFFDBEAFE))
                for (idx in 0 until minOf(bList.size, targets.size)) {
                    val tPos = targets[idx]
                    actions.drawStroke(BoardStroke(System.nanoTime() + idx, listOf(rootC, tPos), Color(0xFF2563EB), 3.5f))
                    actions.drawText(bList[idx], tPos, Color(0xFF0F172A), 14f, true, Color(0xFFFEF08A))
                }
                okJson("mind_map", topic)
            }
            "create_flowchart" -> {
                val steps = args.optString("steps", "Start,Process,Decision,End").split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(5)
                val fx = args.optDouble("cx", 640.0).toFloat()
                val sy = args.optDouble("startY", 90.0).toFloat()
                steps.forEachIndexed { idx, s ->
                    val y = sy + idx * 115f
                    actions.drawText(s, Offset(fx - 75f, y), Color(0xFF0F172A), 16f, true, Color(0xFFDBEAFE))
                    if (idx < steps.lastIndex) {
                        val arrowPts = ShapeUtils.buildShapePoints(ShapeKind.ARROW, Offset(fx, y + 42f), Offset(fx, y + 105f))
                        actions.drawStroke(BoardStroke(System.nanoTime() + idx, arrowPts, Color(0xFF2563EB), 3f))
                    }
                }
                okJson("flowchart", steps.size.toString())
            }
            "create_timeline" -> {
                val events = args.optString("events", "1947,1950,2000,2026").split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(5)
                val ty = args.optDouble("cy", 340.0).toFloat()
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(180f, ty), Offset(1100f, ty)), Color(0xFF2563EB), 4f))
                val step = 800f / maxOf(1, events.size - 1)
                events.forEachIndexed { idx, ev ->
                    val ex = 220f + idx * step
                    actions.drawStroke(BoardStroke(System.nanoTime() + idx + 1, listOf(Offset(ex, ty - 14f), Offset(ex, ty + 14f)), Color(0xFFDC2626), 3.5f))
                    actions.drawText(ev, Offset(ex - 38f, ty - 46f), Color(0xFF0F172A), 14f, true, Color(0xFFFEF08A))
                }
                okJson("timeline", events.size.toString())
            }
            "create_comparison_tchart" -> {
                val lt = args.optString("leftTitle", "Pros")
                val rt = args.optString("rightTitle", "Cons")
                val lp = args.optString("leftPoints", "Point A").split(",")
                val rp = args.optString("rightPoints", "Point B").split(",")
                actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(200f, 160f), Offset(1040f, 160f)), Color(0xFF0F172A), 4f))
                actions.drawStroke(BoardStroke(System.nanoTime() + 1, listOf(Offset(620f, 110f), Offset(620f, 540f)), Color(0xFF0F172A), 4f))
                actions.drawText(lt, Offset(320f, 118f), Color(0xFF16A34A), 20f, true)
                actions.drawText(rt, Offset(760f, 118f), Color(0xFFDC2626), 20f, true)
                lp.forEachIndexed { i, p -> actions.drawText("• ${p.trim()}", Offset(220f, 185f + i * 36f), Color(0xFF0F172A), 16f, false) }
                rp.forEachIndexed { i, p -> actions.drawText("• ${p.trim()}", Offset(650f, 185f + i * 36f), Color(0xFF0F172A), 16f, false) }
                okJson("tchart", "$lt vs $rt")
            }

            // === 7. LIVE SEARCH, WIKIPEDIA, MATH & 3D ===
            "web_search" -> {
                val q = args.optString("query", "")
                val res = AiToolCatalog.webSearch(q)
                JSONObject().put("status", "ok").put("result", res).toString()
            }
            "wikipedia_summary" -> {
                val topic = args.optString("topic", "")
                val lang = args.optString("lang", "en")
                val res = AiToolCatalog.wikipediaSummary(topic, lang)
                JSONObject().put("status", "ok").put("summary", res).toString()
            }
            "evaluate_math_expr" -> {
                val expr = args.optString("expression", "0")
                val res = MathEvaluator.evaluate(expr)
                JSONObject().put("status", "ok").put("result", res).toString()
            }
            "convert_units" -> {
                val v = args.optDouble("value", 1.0)
                val f = args.optString("fromUnit", "cm").lowercase()
                val t = args.optString("toUnit", "m").lowercase()
                val converted = convertUnitValue(v, f, t)
                JSONObject().put("status", "ok").put("result", "$v $f = $converted $t").toString()
            }
            "plot_function", "create_graph", "generate_graph" -> {
                val expr = args.optString("expression", args.optString("function_type", "sin(x)"))
                val pcx = args.optDouble("centerX", 640.0).toFloat()
                val pcy = args.optDouble("centerY", 340.0).toFloat()
                val axes = ShapeUtils.buildShapePoints(ShapeKind.COORDINATE_AXES, Offset(pcx - 260f, pcy - 160f), Offset(pcx + 260f, pcy + 160f))
                val pts = ShapeUtils.buildFunctionPlotPoints(expr, Offset(pcx, pcy))
                actions.drawStroke(BoardStroke(System.nanoTime(), axes, Color(0xFF64748B), 2.5f))
                if (pts.isNotEmpty()) actions.drawStroke(BoardStroke(System.nanoTime() + 1, pts, Color(0xFF2563EB), 4.5f))
                actions.drawText("y = $expr", Offset(pcx + 80f, pcy - 155f), Color(0xFF2563EB), 16f, true, null)
                okJson("plotted", expr)
            }
            "search_and_load_3d_model", "insert_3d_model" -> {
                val q = args.optString("query", args.optString("model", "human heart"))
                val res = SketchfabRepository.searchModels(q).getOrNull()?.firstOrNull()
                if (res != null) {
                    actions.insertSketchfabModel(res.uid, res.name, res.embedUrl)
                    okJson("loaded_3d", res.name)
                } else {
                    "{\"status\":\"error\",\"reason\":\"No Sketchfab model found for $q\"}"
                }
            }

            // === 8. BOARD ITEM MANIPULATION & PEN CONTROL ===
            "move_item" -> {
                val ok = actions.moveItem(args.optString("itemType", "stroke"), args.optLong("id", -1L), args.optDouble("dx", 0.0).toFloat(), args.optDouble("dy", 0.0).toFloat())
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }
            "resize_item" -> {
                val ok = actions.resizeItem(args.optString("itemType", "stroke"), args.optLong("id", -1L), args.optDouble("scale", 1.25).toFloat())
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }
            "recolor_item" -> {
                val ok = actions.recolorItem(args.optString("itemType", "stroke"), args.optLong("id", -1L), parseColor(args.optString("color", "blue")))
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }
            "duplicate_item" -> {
                val ok = actions.duplicateItem(args.optString("itemType", "stroke"), args.optLong("id", -1L))
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }
            "lock_item" -> {
                val ok = actions.lockItem(args.optString("itemType", "stroke"), args.optLong("id", -1L), args.optBoolean("locked", true))
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }
            "delete_item" -> {
                val ok = actions.deleteItem(args.optString("itemType", "stroke"), args.optLong("id", -1L))
                "{\"status\":\"${if (ok) "ok" else "not_found"}\"}"
            }
            "clear_page" -> { actions.clearCurrentPage(); okJson("cleared", "true") }
            "set_pen_color", "change_pen_color" -> { actions.changePenColor(parseColor(args.optString("color", "black"))); okJson("color", "set") }
            "set_brush_size", "change_brush_size" -> { val sz = args.optDouble("size", 6.0).toFloat().coerceIn(2f, 32f); actions.changeBrushSize(sz); okJson("size", sz.toString()) }
            "set_pen_style" -> {
                val st = runCatching { PenStyle.valueOf(args.optString("style", "NORMAL").uppercase()) }.getOrDefault(PenStyle.NORMAL)
                actions.setPenStyle(st)
                okJson("pen_style", st.name)
            }
            "set_pen_opacity" -> {
                val op = args.optDouble("opacity", 1.0).toFloat().coerceIn(0.1f, 1f)
                actions.setPenOpacity(op)
                okJson("opacity", op.toString())
            }
            "change_background", "change_canvas_background" -> {
                val bName = args.optString("background", "WHITE").uppercase()
                val bg = runCatching { BoardBackground.valueOf(bName) }.getOrDefault(BoardBackground.WHITE)
                actions.changeBackground(bg)
                okJson("background", bg.name)
            }

            // === 9. PAGE, VIEWPORT & EXPORT ===
            "create_page" -> { val id = actions.createPage(args.optString("title", "Page")); okJson("page_id", id.toString()) }
            "switch_page" -> { val ok = actions.switchPage(args.optInt("pageNumber", 1)); "{\"status\":\"${if (ok) "ok" else "out_of_range"}\"}" }
            "rename_page" -> { actions.renamePage(args.optString("title", "Page")); okJson("renamed", "true") }
            "delete_page" -> { val ok = actions.deleteCurrentPage(); "{\"status\":\"${if (ok) "ok" else "cannot_delete_last"}\"}" }
            "zoom_canvas" -> { actions.setZoomPan(args.optDouble("zoom", 1.0).toFloat().coerceIn(0.5f, 3f), Offset.Zero); okJson("zoomed", "true") }
            "reset_viewport" -> { actions.setZoomPan(1f, Offset.Zero); okJson("reset", "true") }
            "toggle_split_mode" -> { actions.toggleSplitMode(args.optBoolean("enabled", true)); okJson("split", "toggled") }
            "export_pptx", "create_presentation" -> { val fName = actions.exportPresentation(); okJson("file", fName) }

            // === 10. CLASSROOM UTILITIES ===
            "start_timer" -> { actions.openUtilityTool("timer", args.optInt("seconds", 60).toString()); okJson("timer", "started") }
            "open_calculator" -> { actions.openUtilityTool("calculator"); okJson("calculator", "opened") }
            "open_random_picker" -> { actions.openUtilityTool("picker"); okJson("picker", "opened") }
            "open_scoreboard" -> { actions.openUtilityTool("scoreboard"); okJson("scoreboard", "opened") }
            "toggle_spotlight" -> { actions.openUtilityTool("spotlight"); okJson("spotlight", "toggled") }
            "toggle_curtain" -> { actions.openUtilityTool("curtain"); okJson("curtain", "toggled") }

            else -> "{\"status\":\"unknown_tool\"}"
        }
    }

    private fun okJson(k: String, v: String): String =
        JSONObject().put("status", "ok").put(k, v).toString()

    private fun convertUnitValue(v: Double, from: String, to: String): String {
        val lenToM = mapOf("mm" to 0.001, "cm" to 0.01, "m" to 1.0, "km" to 1000.0)
        val massToKg = mapOf("mg" to 1e-6, "g" to 0.001, "kg" to 1.0)
        val res = when {
            from in lenToM && to in lenToM -> v * lenToM[from]!! / lenToM[to]!!
            from in massToKg && to in massToKg -> v * massToKg[from]!! / massToKg[to]!!
            from == "c" && to == "f" -> v * 9.0 / 5.0 + 32.0
            from == "f" && to == "c" -> (v - 32.0) * 5.0 / 9.0
            from == "c" && to == "k" -> v + 273.15
            from == "k" && to == "c" -> v - 273.15
            from == "deg" && to == "rad" -> Math.toRadians(v)
            from == "rad" && to == "deg" -> Math.toDegrees(v)
            else -> v
        }
        return "%.4f".format(res).trimEnd('0').trimEnd('.')
    }

    private fun parseColor(name: String): Color = when (name.lowercase()) {
        "blue" -> Color(0xFF2563EB)
        "red" -> Color(0xFFEF4444)
        "green" -> Color(0xFF16A34A)
        "purple" -> Color(0xFF9333EA)
        "orange" -> Color(0xFFF97316)
        "cyan" -> Color(0xFF0891B2)
        "white" -> Color.White
        else -> Color(0xFF0F172A)
    }

    private fun cleanBaseOrGemini(baseUrl: String, modelId: String, apiKey: String): Boolean {
        return baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true) ||
            modelId.startsWith("gemini", ignoreCase = true) ||
            apiKey.startsWith("AIza")
    }

    private fun postOpenAi(endpoint: String, apiKey: String, body: String): Pair<Int, String> {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12000
            readTimeout = 40000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val respText = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.readText() ?: ""
        conn.disconnect()
        return code to respText
    }

    private fun extractInlineToolCalls(content: String): JSONArray {
        val arr = JSONArray()
        val tagRegex = Regex("""<tool_call>\s*(\{.*?\})\s*</tool_call>""", RegexOption.DOT_MATCHES_ALL)
        val matches = tagRegex.findAll(content).toList()
        for ((idx, m) in matches.withIndex()) {
            runCatching {
                val obj = JSONObject(m.groupValues[1])
                val fnName = obj.optString("name", "")
                if (fnName.isNotBlank()) {
                    val argsVal = obj.opt("arguments")?.toString() ?: "{}"
                    arr.put(
                        JSONObject()
                            .put("id", "inline_$idx")
                            .put("type", "function")
                            .put("function", JSONObject().put("name", fnName).put("arguments", argsVal))
                    )
                }
            }
        }
        return arr
    }

    private fun stripInlineToolCalls(content: String): String {
        return content.replace(Regex("<tool_call>.*?</tool_call>", RegexOption.DOT_MATCHES_ALL), "").trim()
    }

    private fun buildOpenAiCompatiblePayload(modelId: String, messages: JSONArray, includeParallel: Boolean = true): String {
        return JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            put("tools", AiToolCatalog.buildOpenAiToolsJson())
            put("tool_choice", "auto")
            if (includeParallel) put("parallel_tool_calls", true)
            put("temperature", 0.55)
            put("top_p", 0.95)
            put("max_tokens", 2048)
        }.toString()
    }
}
