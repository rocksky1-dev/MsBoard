package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.Model3DKind
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.sin

object AiToolRouter {
    const val DEFAULT_BASE_URL = "https://integrate.api.nvidia.com/v1"
    const val DEFAULT_MODEL_ID = "nvidia/nemotron-3.5-super-vl-120b-a12b"

    suspend fun runAgent(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        prompt: String,
        actions: AgentActions
    ): AgentMessage {
        if (apiKey.isBlank()) {
            return AgentMessage(
                id = System.nanoTime(),
                isUser = false,
                text = "API Key required. Open Settings -> AI API and enter your API Key & Model ID."
            )
        }
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.ifBlank { DEFAULT_MODEL_ID }.trim()
        val isGemini = cleanBaseOrGemini(baseUrl, cleanModel, cleanKey)
        val cleanBase = baseUrl.ifBlank { DEFAULT_BASE_URL }.trimEnd('/')

        return withContext(Dispatchers.IO) {
            runCatching {
                if (isGemini) {
                    return@withContext GeminiToolAgent.runWithGeminiOrLocal(cleanKey, prompt, actions)
                }
                val endpoint = "$cleanBase/chat/completions"
                val body = buildOpenAiCompatiblePayload(cleanModel, prompt)
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 30000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val respText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText() ?: ""
                conn.disconnect()

                if (code !in 200..299) {
                    return@withContext AgentMessage(
                        id = System.nanoTime(),
                        isUser = false,
                        text = "API returned HTTP $code from $cleanModel. Verify your API Key and Model ID in Settings."
                    )
                }

                parseAndExecuteOpenAiResponse(respText, cleanModel, actions)
            }.getOrElse { err ->
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = "Network/API error: ${err.message ?: "Unknown error"}. Action was NOT executed."
                )
            }
        }
    }

    private fun cleanBaseOrGemini(baseUrl: String, modelId: String, apiKey: String): Boolean {
        return baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true) ||
            modelId.startsWith("gemini", ignoreCase = true) ||
            apiKey.startsWith("AIza")
    }

    private fun buildOpenAiCompatiblePayload(modelId: String, userPrompt: String): String {
        val tools = JSONArray()
            .put(toolSchema("add_text", "Write heading, explanation, or formula text onto the whiteboard", mapOf(
                "text" to "string", "x" to "number", "y" to "number", "bold" to "boolean"
            )))
            .put(toolSchema("add_shape", "Draw a geometric shape on the board (CIRCLE, RECTANGLE, TRIANGLE, ARROW, STAR, LINE, ELLIPSE)", mapOf(
                "shape" to "string"
            )))
            .put(toolSchema("set_pen_color", "Change active pen color (blue, red, green, black, purple, orange, white)", mapOf(
                "color" to "string"
            )))
            .put(toolSchema("set_brush_size", "Change active brush thickness (2 to 28)", mapOf(
                "size" to "number"
            )))
            .put(toolSchema("change_background", "Change board background (WHITE, LIGHT_GRID, GRAPH_PAPER, DOTTED, RULED, MUSIC_SHEET, ISOMETRIC, DARK_SLATE, BLACKBOARD)", mapOf(
                "background" to "string"
            )))
            .put(toolSchema("create_page", "Create and switch to a new whiteboard page", mapOf(
                "title" to "string"
            )))
            .put(toolSchema("insert_3d_model", "Insert an interactive 3D model (CUBE, PYRAMID, ATOM_MODEL, DNA_HELIX, SOLAR_SYSTEM, EARTH_GLOBE, HUMAN_HEART, ELECTRIC_MOTOR, PENDULUM, WATER_MOLECULE, VOLCANO)", mapOf(
                "model" to "string"
            )))
            .put(toolSchema("create_table", "Draw a structured table grid on the whiteboard", mapOf(
                "rows" to "number", "cols" to "number"
            )))
            .put(toolSchema("create_graph", "Plot a mathematical function (sin or parabola) on coordinate axes", mapOf(
                "function_type" to "string"
            )))
            .put(toolSchema("create_presentation", "Export current board slides as a PPTX presentation", mapOf(
                "title" to "string"
            )))

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put(
                "content",
                "You are MsBoard AI Classroom Operator. You MUST execute teacher requests using the provided whiteboard tools (parallel_tool_calls enabled). Never pretend an action succeeded if no tool was called."
            ))
            .put(JSONObject().put("role", "user").put("content", userPrompt))

        return JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            put("tools", tools)
            put("parallel_tool_calls", true)
            put("temperature", 1.0)
            put("top_p", 0.95)
            put("max_tokens", 4096)
            put("seed", 42)
            put("chat_template_kwargs", JSONObject().put("enable_thinking", true))
        }.toString()
    }

    private fun toolSchema(name: String, description: String, props: Map<String, String>): JSONObject {
        val propObj = JSONObject()
        props.forEach { (k, t) -> propObj.put(k, JSONObject().put("type", t)) }
        return JSONObject()
            .put("type", "function")
            .put("function", JSONObject()
                .put("name", name)
                .put("description", description)
                .put("parameters", JSONObject()
                    .put("type", "object")
                    .put("properties", propObj)
                )
            )
    }

    private fun parseAndExecuteOpenAiResponse(rawJson: String, modelId: String, actions: AgentActions): AgentMessage {
        val root = JSONObject(rawJson)
        val message = root.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message") ?: JSONObject()

        val textContent = message.optString("content", "").trim()
        val toolCalls = message.optJSONArray("tool_calls") ?: JSONArray()
        val executed = mutableListOf<String>()

        for (i in 0 until toolCalls.length()) {
            val tc = toolCalls.getJSONObject(i)
            val fn = tc.optJSONObject("function") ?: continue
            val name = fn.optString("name")
            val argsStr = fn.optString("arguments", "{}")
            val args = runCatching { JSONObject(argsStr) }.getOrDefault(JSONObject())

            when (name) {
                "add_text", "draw_text" -> {
                    val txt = args.optString("text", "Note")
                    val x = args.optDouble("x", 160.0).toFloat()
                    val y = args.optDouble("y", 140.0 + i * 48.0).toFloat()
                    val bold = args.optBoolean("bold", false)
                    actions.drawText(txt, Offset(x, y), Color(0xFF0F172A), if (bold) 22f else 18f, bold)
                    executed.add("add_text")
                }
                "add_shape", "draw_shape" -> {
                    val sName = args.optString("shape", "RECTANGLE").uppercase()
                    val kind = runCatching { ShapeKind.valueOf(sName) }.getOrDefault(ShapeKind.RECTANGLE)
                    val pts = ShapeUtils.buildShapePoints(kind, Offset(420f, 180f), Offset(740f, 440f))
                    actions.drawStroke(BoardStroke(System.nanoTime() + i, pts, Color(0xFF2563EB), 5f))
                    executed.add("add_shape($sName)")
                }
                "set_pen_color", "change_pen_color" -> {
                    val c = when (args.optString("color").lowercase()) {
                        "blue" -> Color(0xFF2563EB)
                        "red" -> Color(0xFFEF4444)
                        "green" -> Color(0xFF16A34A)
                        "purple" -> Color(0xFF9333EA)
                        "orange" -> Color(0xFFF97316)
                        "white" -> Color.White
                        else -> Color(0xFF0F172A)
                    }
                    actions.changePenColor(c)
                    executed.add("set_pen_color")
                }
                "set_brush_size", "change_brush_size" -> {
                    val sz = args.optDouble("size", 6.0).toFloat().coerceIn(2f, 28f)
                    actions.changeBrushSize(sz)
                    executed.add("set_brush_size(${sz.toInt()})")
                }
                "change_background", "change_canvas_background" -> {
                    val bName = args.optString("background", "WHITE").uppercase()
                    val bg = runCatching { BoardBackground.valueOf(bName) }.getOrDefault(BoardBackground.WHITE)
                    actions.changeBackground(bg)
                    executed.add("change_background($bName)")
                }
                "create_page" -> {
                    actions.createPage(args.optString("title", "Page"))
                    executed.add("create_page")
                }
                "insert_3d_model" -> {
                    val mName = args.optString("model", "CUBE").uppercase()
                    val kind = runCatching { Model3DKind.valueOf(mName) }.getOrDefault(Model3DKind.CUBE)
                    actions.insert3DModel(kind)
                    executed.add("insert_3d_model($mName)")
                }
                "create_table" -> {
                    val rows = args.optInt("rows", 3).coerceIn(1, 8)
                    val cols = args.optInt("cols", 3).coerceIn(1, 8)
                    val sx = 240f; val sy = 160f; val cw = 160f; val ch = 64f
                    for (r in 0..rows) {
                        actions.drawStroke(BoardStroke(System.nanoTime() + r, listOf(Offset(sx, sy + r * ch), Offset(sx + cols * cw, sy + r * ch)), Color(0xFF0F172A), 3f))
                    }
                    for (c in 0..cols) {
                        actions.drawStroke(BoardStroke(System.nanoTime() + 20 + c, listOf(Offset(sx + c * cw, sy), Offset(sx + c * cw, sy + rows * ch)), Color(0xFF0F172A), 3f))
                    }
                    executed.add("create_table(${rows}x$cols)")
                }
                "create_graph", "generate_graph" -> {
                    val fnType = args.optString("function_type", "sin").lowercase()
                    val cx = 640f; val cy = 340f
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(cx - 260f, cy), Offset(cx + 260f, cy)), Color(0xFF64748B), 3f))
                    actions.drawStroke(BoardStroke(System.nanoTime() + 1, listOf(Offset(cx, cy - 180f), Offset(cx, cy + 180f)), Color(0xFF64748B), 3f))
                    val pts = (-100..100).map { k ->
                        val xNorm = k / 25f
                        val yNorm = if (fnType.contains("sin")) sin(xNorm * 1.4f) * 90f else -(xNorm * xNorm) * 10f
                        Offset(cx + xNorm * 55f, cy - yNorm)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime() + 2, pts, Color(0xFF7C3AED), 5f))
                    executed.add("create_graph($fnType)")
                }
                "create_presentation" -> {
                    val fName = actions.exportPresentation()
                    executed.add("create_presentation($fName)")
                }
            }
        }

        val finalMsg = when {
            executed.isNotEmpty() && textContent.isNotBlank() -> "$textContent\nExecuted: ${executed.joinToString(", ")}"
            executed.isNotEmpty() -> "Executed via $modelId: ${executed.joinToString(", ")}"
            textContent.isNotBlank() -> textContent
            else -> "No tool calls or text returned by $modelId."
        }
        return AgentMessage(
            id = System.nanoTime(),
            isUser = false,
            text = finalMsg,
            toolExecuted = executed.joinToString(", ").ifBlank { null }
        )
    }
}
