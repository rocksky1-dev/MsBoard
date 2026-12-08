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
            return MsBoardAgent.processCommand(prompt, actions)
        }
        val cleanBase = baseUrl.ifBlank { DEFAULT_BASE_URL }.trimEnd('/')
        val cleanModel = modelId.ifBlank { DEFAULT_MODEL_ID }.trim()

        return withContext(Dispatchers.IO) {
            runCatching {
                val endpoint = if (cleanBase.contains("generativelanguage.googleapis.com")) {
                    return@withContext GeminiToolAgent.runWithGeminiOrLocal(apiKey, prompt, actions)
                } else {
                    "$cleanBase/chat/completions"
                }

                val body = buildOpenAiCompatiblePayload(cleanModel, prompt)
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 10000
                    readTimeout = 25000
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
                        text = "API error ($code) from $cleanModel. Check API key or Model ID in Control -> API."
                    )
                }

                parseAndExecuteOpenAiResponse(respText, cleanModel, actions)
            }.getOrElse { err ->
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = "Connection error (${err.message}). Falling back to offline agent."
                )
            }
        }
    }

    private fun buildOpenAiCompatiblePayload(modelId: String, userPrompt: String): String {
        val tools = JSONArray()
            .put(toolSchema("draw_text", "Write heading, explanation, or formula text onto the whiteboard", mapOf(
                "text" to "string", "x" to "number", "y" to "number", "bold" to "boolean"
            )))
            .put(toolSchema("draw_shape", "Draw a shape on the board (CIRCLE, RECTANGLE, TRIANGLE, ARROW, STAR)", mapOf(
                "shape" to "string"
            )))
            .put(toolSchema("change_pen_color", "Change active pen color (blue, red, green, black, purple, orange, white)", mapOf(
                "color" to "string"
            )))
            .put(toolSchema("change_brush_size", "Change active brush thickness (2 to 28)", mapOf(
                "size" to "number"
            )))
            .put(toolSchema("change_canvas_background", "Change board background (WHITE, LIGHT_GRID, GRAPH_PAPER, DARK_SLATE, BLACKBOARD)", mapOf(
                "background" to "string"
            )))
            .put(toolSchema("create_page", "Create and switch to a new whiteboard page", mapOf(
                "title" to "string"
            )))
            .put(toolSchema("insert_3d_model", "Insert a 3D model (CUBE, PYRAMID, ATOM_MODEL, DNA_HELIX, SOLAR_SYSTEM, EARTH_GLOBE, HUMAN_HEART)", mapOf(
                "model" to "string"
            )))
            .put(toolSchema("generate_graph", "Plot a mathematical function (sin or parabola) on coordinate axes", mapOf(
                "function_type" to "string"
            )))
            .put(toolSchema("create_presentation", "Export current board slides as a PPTX presentation", mapOf(
                "title" to "string"
            )))

        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put(
                "content",
                "You are MsBoard AI Classroom Agent. Execute teacher instructions by calling the provided whiteboard tools (parallel_tool_calls supported). Always call tools when modifying or drawing on the board."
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
                "draw_text" -> {
                    val txt = args.optString("text", "Note")
                    val x = args.optDouble("x", 180.0).toFloat()
                    val y = args.optDouble("y", 160.0 + i * 48.0).toFloat()
                    val bold = args.optBoolean("bold", false)
                    actions.drawText(txt, Offset(x, y), Color(0xFF0F172A), if (bold) 22f else 18f, bold)
                    executed.add("draw_text")
                }
                "draw_shape" -> {
                    val sName = args.optString("shape", "RECTANGLE").uppercase()
                    val kind = runCatching { ShapeKind.valueOf(sName) }.getOrDefault(ShapeKind.RECTANGLE)
                    val pts = ShapeUtils.buildShapePoints(kind, Offset(420f, 180f), Offset(740f, 440f))
                    actions.drawStroke(BoardStroke(System.nanoTime() + i, pts, Color(0xFF2563EB), 5f))
                    executed.add("draw_shape($sName)")
                }
                "change_pen_color" -> {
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
                    executed.add("change_pen_color")
                }
                "change_brush_size" -> {
                    val sz = args.optDouble("size", 6.0).toFloat().coerceIn(2f, 28f)
                    actions.changeBrushSize(sz)
                    executed.add("change_brush_size(${sz.toInt()})")
                }
                "change_canvas_background" -> {
                    val bName = args.optString("background", "WHITE").uppercase()
                    val bg = runCatching { BoardBackground.valueOf(bName) }.getOrDefault(BoardBackground.WHITE)
                    actions.changeBackground(bg)
                    executed.add("change_canvas_background($bName)")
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
                "generate_graph" -> {
                    val fnType = args.optString("function_type", "sin").lowercase()
                    val cx = 640f
                    val cy = 340f
                    actions.drawStroke(BoardStroke(System.nanoTime(), listOf(Offset(cx - 260f, cy), Offset(cx + 260f, cy)), Color(0xFF64748B), 3f))
                    actions.drawStroke(BoardStroke(System.nanoTime() + 1, listOf(Offset(cx, cy - 180f), Offset(cx, cy + 180f)), Color(0xFF64748B), 3f))
                    val pts = (-100..100).map { k ->
                        val xNorm = k / 25f
                        val yNorm = if (fnType.contains("sin")) sin(xNorm * 1.4f) * 90f else -(xNorm * xNorm) * 10f
                        Offset(cx + xNorm * 55f, cy - yNorm)
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime() + 2, pts, Color(0xFF7C3AED), 5f))
                    executed.add("generate_graph($fnType)")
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
            else -> "Completed with no output."
        }
        return AgentMessage(
            id = System.nanoTime(),
            isUser = false,
            text = finalMsg,
            toolExecuted = executed.joinToString(", ").ifBlank { null }
        )
    }
}
