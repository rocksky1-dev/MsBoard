package com.rocksky.msboard.ai

import com.rocksky.msboard.ui.components.BotAnimState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object GeminiToolAgent {

    suspend fun runWithGemini(
        apiKey: String,
        modelId: String,
        prompt: String,
        actions: AgentActions,
        onPhaseChange: (BotAnimState) -> Unit = {},
        imageBase64: String? = null,
        onPlanUpdate: (String, String) -> Unit = { _, _ -> },
        conversationHistory: List<AgentMessage> = emptyList()
    ): AgentMessage {
        val primaryModel = if (modelId.startsWith("gemini", ignoreCase = true)) modelId.trim() else "gemini-2.5-flash"
        val fallbackModels = listOf(
            primaryModel,
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.0-flash",
            "gemini-2.0-flash-lite"
        ).distinct()
        var activeModelIdx = 0
        val planSteps = mutableListOf<String>()
        AiToolRouter.resetLayoutCursor(actions.getBoardContextJson())
        val initPlan = AiToolRouter.buildInitialPlan(prompt)
        planSteps.add(initPlan)
        onPlanUpdate("Thinking & Planning...", initPlan)
        return withContext(Dispatchers.IO) {
            runCatching {
                val contents = JSONArray()
                for (hist in conversationHistory.takeLast(14)) {
                    val hText = hist.text.trim()
                    if (hText.isBlank()) continue
                    val role = if (hist.isUser) "user" else "model"
                    val contentWithTools = if (!hist.isUser && !hist.toolExecuted.isNullOrBlank()) {
                        "$hText\n[Executed tools: ${hist.toolExecuted}]"
                    } else hText
                    contents.put(
                        JSONObject()
                            .put("role", role)
                            .put("parts", JSONArray().put(JSONObject().put("text", contentWithTools)))
                    )
                }
                contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().apply {
                            put(JSONObject().put("text", "BOARD_JSON: ${actions.getBoardContextJson()}\n\nUSER_REQUEST: $prompt"))
                            if (!imageBase64.isNullOrBlank()) {
                                put(
                                    JSONObject().put(
                                        "inlineData",
                                        JSONObject()
                                            .put("mimeType", "image/jpeg")
                                            .put("data", imageBase64)
                                    )
                                )
                            }
                        })
                )
                val toolsJson = JSONArray().put(
                    JSONObject().put("functionDeclarations", AiToolCatalog.buildGeminiDeclarationsJson())
                )
                val sysInstr = JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", AiToolRouter.SYSTEM_PROMPT))
                )

                val allExecuted = mutableListOf<String>()
                val finalReplies = mutableListOf<String>()

                for (step in 0 until 8) {
                    onPhaseChange(BotAnimState.THINKING)
                    val body = JSONObject().apply {
                        put("systemInstruction", sysInstr)
                        put("contents", contents)
                        put("tools", toolsJson)
                        put("generationConfig", JSONObject().put("temperature", 0.55).put("maxOutputTokens", 16384))
                    }.toString()

                    var code = 0
                    var respText = ""
                    while (activeModelIdx < fallbackModels.size) {
                        val curModel = fallbackModels[activeModelIdx]
                        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$curModel:generateContent?key=${apiKey.trim()}")
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 12000
                            readTimeout = 30000
                            doOutput = true
                            setRequestProperty("Content-Type", "application/json")
                        }
                        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                        code = conn.responseCode
                        respText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                            ?.bufferedReader()?.readText() ?: ""
                        conn.disconnect()
                        if (code in 200..299) break
                        if (code == 404 || code == 429 || code == 503) {
                            activeModelIdx++
                        } else {
                            break
                        }
                    }

                    if (code !in 200..299) {
                        val errMsg = runCatching {
                            JSONObject(respText).optJSONObject("error")?.optString("message", "")
                        }.getOrNull().orEmpty()
                        return@withContext AgentMessage(
                            id = System.nanoTime(),
                            isUser = false,
                            text = if (errMsg.isNotBlank()) "Gemini API ($code): $errMsg" else "Gemini API error ($code). Check your API Key in Settings."
                        )
                    }

                    val root = JSONObject(respText)
                    val candidateContent = root.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content") ?: break
                    val parts = candidateContent.optJSONArray("parts") ?: break

                    contents.put(candidateContent)

                    val fnResponses = JSONArray()
                    var hadFnCall = false
                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        if (part.has("text")) {
                            val rawT = part.optString("text", "").trim()
                            val pm = Regex("<plan>(.*?)</plan>", RegexOption.DOT_MATCHES_ALL).find(rawT)
                            if (pm != null) {
                                val lp = pm.groupValues[1].trim()
                                if (lp.isNotBlank()) {
                                    planSteps.add(lp)
                                    onPlanUpdate("Step ${step + 1} • AI Live Plan", lp)
                                }
                            }
                            val cleanT = rawT.replace(Regex("<plan>.*?</plan>", RegexOption.DOT_MATCHES_ALL), "").trim()
                            if (cleanT.isNotBlank()) finalReplies.add(cleanT)
                        }
                        if (part.has("functionCall")) {
                            hadFnCall = true
                            onPhaseChange(BotAnimState.EXECUTING)
                            val fc = part.getJSONObject("functionCall")
                            val name = fc.optString("name")
                            val args = fc.optJSONObject("args") ?: JSONObject()
                            val prettyTool = name.replace("_", " ")
                            onPlanUpdate("Step ${step + 1}: $prettyTool", "Thought: Running $prettyTool\n" + planSteps.takeLast(3).joinToString("\n"))
                            planSteps.add("✓ $prettyTool")
                            val resJson = AiToolRouter.executeToolCall(name, args, actions, i)
                            allExecuted.add(name)
                            val resObj = runCatching { JSONObject(resJson) }.getOrDefault(JSONObject().put("result", resJson))
                            fnResponses.put(
                                JSONObject().put(
                                    "functionResponse",
                                    JSONObject()
                                        .put("name", name)
                                        .put("response", resObj)
                                )
                            )
                        }
                    }

                    if (!hadFnCall) break
                    if (allExecuted.lastOrNull() == "analyze_board_image") {
                        val snap = actions.captureBoardImageBase64()
                        if (!snap.isNullOrBlank()) {
                            fnResponses.put(
                                JSONObject().put(
                                    "inlineData",
                                    JSONObject().put("mimeType", "image/jpeg").put("data", snap)
                                )
                            )
                        }
                    }
                    contents.put(JSONObject().put("role", "user").put("parts", fnResponses))
                }

                val reply = when {
                    finalReplies.isNotEmpty() -> finalReplies.last()
                    allExecuted.isNotEmpty() -> "Done! Executed ${allExecuted.distinct().joinToString(", ")}."
                    else -> "Done."
                }
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = reply,
                    toolExecuted = if (allExecuted.isNotEmpty()) allExecuted.distinct().joinToString(", ") else null,
                    thinkingLog = planSteps.joinToString("\n")
                )
            }.getOrElse { err ->
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = "Network error: ${err.message ?: "Check internet"}."
                )
            }
        }
    }
}
