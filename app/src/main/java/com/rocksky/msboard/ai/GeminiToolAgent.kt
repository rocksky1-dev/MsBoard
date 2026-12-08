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

object GeminiToolAgent {
    private const val MODEL = "gemini-3.5-flash-lite"

    suspend fun runWithGeminiOrLocal(
        apiKey: String,
        prompt: String,
        actions: AgentActions
    ): AgentMessage {
        if (apiKey.isBlank()) {
            return MsBoardAgent.processCommand(prompt, actions)
        }
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=${apiKey.trim()}")
                val body = buildRequestJson(prompt)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 8000
                    readTimeout = 12000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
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
                        text = "Gemini API error ($code). Falling back to local agent."
                    )
                }

                parseAndExecuteResponse(respText, actions)
            }.getOrElse { err ->
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = "Network error (${err.message}). Using offline local agent."
                )
            }
        }
    }

    private fun buildRequestJson(userPrompt: String): String {
        val declarations = JSONArray()
            .put(fn("draw_text", "Write text or heading onto the whiteboard", mapOf(
                "text" to "string", "x" to "number", "y" to "number", "bold" to "boolean"
            )))
            .put(fn("draw_shape", "Draw a geometric shape (CIRCLE, RECTANGLE, TRIANGLE, ARROW, STAR)", mapOf(
                "shape" to "string"
            )))
            .put(fn("change_pen_color", "Change active pen color (blue, red, green, black, purple, orange)", mapOf(
                "color" to "string"
            )))
            .put(fn("create_page", "Create a new whiteboard page", mapOf(
                "title" to "string"
            )))
            .put(fn("insert_3d_model", "Insert a 3D model (CUBE, PYRAMID, ATOM_MODEL, DNA_HELIX, SOLAR_SYSTEM, EARTH_GLOBE, HUMAN_HEART)", mapOf(
                "model" to "string"
            )))
            .put(fn("change_canvas_background", "Change background (WHITE, LIGHT_GRID, GRAPH_PAPER, DARK_SLATE, BLACKBOARD)", mapOf(
                "background" to "string"
            )))

        return JSONObject().apply {
            put("systemInstruction", JSONObject().put("parts", JSONArray().put(
                JSONObject().put("text", "You are MsBoard AI Classroom Agent. Always use the provided tools to perform actions on the whiteboard instead of only replying in chat.")
            )))
            put("contents", JSONArray().put(
                JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            ))
            put("tools", JSONArray().put(JSONObject().put("functionDeclarations", declarations)))
        }.toString()
    }

    private fun fn(name: String, desc: String, props: Map<String, String>): JSONObject {
        val propObj = JSONObject()
        props.forEach { (k, t) -> propObj.put(k, JSONObject().put("type", t.uppercase())) }
        return JSONObject()
            .put("name", name)
            .put("description", desc)
            .put("parameters", JSONObject().put("type", "OBJECT").put("properties", propObj))
    }

    private fun parseAndExecuteResponse(rawJson: String, actions: AgentActions): AgentMessage {
        val root = JSONObject(rawJson)
        val parts = root.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: JSONArray()

        val executedTools = mutableListOf<String>()
        val textReplies = mutableListOf<String>()

        for (i in 0 until parts.length()) {
            val part = parts.getJSONObject(i)
            if (part.has("text")) textReplies.add(part.getString("text"))
            if (part.has("functionCall")) {
                val fc = part.getJSONObject("functionCall")
                val name = fc.getString("name")
                val args = fc.optJSONObject("args") ?: JSONObject()
                when (name) {
                    "draw_text" -> {
                        val txt = args.optString("text", "Note")
                        val x = args.optDouble("x", 180.0).toFloat()
                        val y = args.optDouble("y", 180.0).toFloat()
                        val bold = args.optBoolean("bold", false)
                        actions.drawText(txt, Offset(x, y), Color(0xFF0F172A), if (bold) 22f else 18f, bold)
                        executedTools.add("draw_text")
                    }
                    "draw_shape" -> {
                        val sName = args.optString("shape", "RECTANGLE").uppercase()
                        val kind = runCatching { ShapeKind.valueOf(sName) }.getOrDefault(ShapeKind.RECTANGLE)
                        val pts = ShapeUtils.buildShapePoints(kind, Offset(420f, 180f), Offset(740f, 440f))
                        actions.drawStroke(BoardStroke(System.nanoTime(), pts, Color(0xFF2563EB), 5f))
                        executedTools.add("draw_shape($sName)")
                    }
                    "change_pen_color" -> {
                        val c = when (args.optString("color").lowercase()) {
                            "blue" -> Color(0xFF2563EB)
                            "red" -> Color(0xFFEF4444)
                            "green" -> Color(0xFF16A34A)
                            "purple" -> Color(0xFF9333EA)
                            "orange" -> Color(0xFFF97316)
                            else -> Color(0xFF0F172A)
                        }
                        actions.changePenColor(c)
                        executedTools.add("change_pen_color")
                    }
                    "create_page" -> {
                        actions.createPage(args.optString("title", "Page"))
                        executedTools.add("create_page")
                    }
                    "insert_3d_model" -> {
                        val mName = args.optString("model", "CUBE").uppercase()
                        val kind = runCatching { Model3DKind.valueOf(mName) }.getOrDefault(Model3DKind.CUBE)
                        actions.insert3DModel(kind)
                        executedTools.add("insert_3d_model($mName)")
                    }
                    "change_canvas_background" -> {
                        val bName = args.optString("background", "WHITE").uppercase()
                        val bg = runCatching { BoardBackground.valueOf(bName) }.getOrDefault(BoardBackground.WHITE)
                        actions.changeBackground(bg)
                        executedTools.add("change_canvas_background($bName)")
                    }
                }
            }
        }

        val summary = if (executedTools.isNotEmpty()) {
            "Executed via Gemini 3.5 Flash-Lite: ${executedTools.joinToString(", ")}"
        } else {
            textReplies.joinToString(" ").ifBlank { "No action executed." }
        }
        return AgentMessage(
            id = System.nanoTime(),
            isUser = false,
            text = summary,
            toolExecuted = executedTools.joinToString(", ").ifBlank { null }
        )
    }
}
