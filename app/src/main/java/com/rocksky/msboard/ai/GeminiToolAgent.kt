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
        val rawCleanModel = modelId.trim().removePrefix("models/").trim()
        val hasExplicitGeminiModel = rawCleanModel.isNotBlank() && !rawCleanModel.contains("/")
        val primaryModel = if (hasExplicitGeminiModel) rawCleanModel else "gemini-2.5-flash"
        // Strictly use the user's selected/entered model ID; only use fallback list when no Gemini model was specified
        val fallbackModels = if (hasExplicitGeminiModel) {
            listOf(primaryModel)
        } else {
            listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
        }
        var activeModelIdx = 0
        val planSteps = mutableListOf("Model: $primaryModel")
        AiToolRouter.resetLayoutCursor(actions.getBoardContextJson(), actions.getBoardMetrics())
        val initPlan = AiToolRouter.buildInitialPlan(prompt)
        planSteps.add(initPlan)
        onPlanUpdate("Thinking...", "")
        return withContext(Dispatchers.IO) {
            runCatching {
                val contents = JSONArray()
                for (hist in conversationHistory.takeLast(40)) {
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
                onPlanUpdate("Thinking...", "")
                val initialBoardImg = if (!imageBase64.isNullOrBlank()) imageBase64 else if (AiToolRouter.needsBoardVision(prompt) || AiToolCatalog.hasBoardOrActionIntent(prompt)) actions.captureBoardImageBase64() else null
                contents.put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().apply {
                            put(JSONObject().put("text", "BOARD_JSON: ${actions.getBoardContextJson()}\n\nUSER_REQUEST: $prompt"))
                            if (!initialBoardImg.isNullOrBlank()) {
                                put(
                                    JSONObject().put(
                                        "inlineData",
                                        JSONObject()
                                            .put("mimeType", "image/jpeg")
                                            .put("data", initialBoardImg)
                                    )
                                )
                            }
                        })
                )
                val toolsJson = JSONArray().put(
                    JSONObject().put("functionDeclarations", AiToolCatalog.buildGeminiDeclarationsJson(includePpt = AiToolCatalog.hasPptIntent(prompt)))
                )
                val sysInstr = JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", AiToolRouter.SYSTEM_PROMPT))
                )

                val allExecuted = mutableListOf<String>()
                val executedSignatures = hashSetOf<String>()
                val finalReplies = mutableListOf<String>()
                var wroteOnBoard = false
                var didSelfCheck = false
                var didCreatePptDeck = false

                val loopStartMs = System.currentTimeMillis()
                for (step in 0 until 4) {
                    if (step > 0 && System.currentTimeMillis() - loopStartMs > 23_500L) {
                        planSteps.add("⏱ Completed within 30s budget")
                        break
                    }
                    onPhaseChange(BotAnimState.THINKING)
                    val body = JSONObject().apply {
                        put("systemInstruction", sysInstr)
                        put("contents", contents)
                        put("tools", toolsJson)
                        put("generationConfig", JSONObject().put("temperature", 0.25).put("maxOutputTokens", 16384))
                    }.toString()

                    var code = 0
                    var respText = ""
                    while (activeModelIdx < fallbackModels.size) {
                        val curModel = fallbackModels[activeModelIdx]
                        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$curModel:generateContent?key=${apiKey.trim()}")
                        val conn = (url.openConnection() as HttpURLConnection).apply {
                            requestMethod = "POST"
                            connectTimeout = 20000
                            readTimeout = 90000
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
                        val usedM = fallbackModels.getOrElse(activeModelIdx) { primaryModel }
                        return@withContext AgentMessage(
                            id = System.nanoTime(),
                            isUser = false,
                            text = if (errMsg.isNotBlank()) "Gemini ($usedM) error $code: $errMsg" else "Gemini ($usedM) error ($code). Check Model ID & API Key in Settings."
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
                    val hasPptInBatch = (0 until parts.length()).any { idx ->
                        val n = parts.optJSONObject(idx)?.optJSONObject("functionCall")?.optString("name").orEmpty()
                        AiToolRouter.isPptDeckTool(n)
                    }
                    if (hasPptInBatch) didCreatePptDeck = true
                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        if (part.has("text") && !part.optBoolean("thought", false)) {
                            val rawT = part.optString("text", "").trim()
                            val pm = Regex("<plan>(.*?)</plan>", RegexOption.DOT_MATCHES_ALL).find(rawT)
                            if (pm != null) {
                                val lp = pm.groupValues[1].trim()
                                if (lp.isNotBlank()) {
                                    planSteps.add(lp)
                                    onPlanUpdate("Thinking...", lp.lines().take(2).joinToString("\n").take(130))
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
                            val actionVerb = when {
                                name.contains("search") -> "Searching"
                                name.contains("ppt") || name.contains("create") -> "Creating"
                                name.contains("draw") || name.contains("blueprint") -> "Drawing"
                                name.contains("solve") -> "Solving"
                                else -> "Running"
                            }
                            onPlanUpdate("Thinking...", "$actionVerb $prettyTool...")
                            planSteps.add("✓ $prettyTool")
                            val sig = "$name:${args.toString().lowercase().replace(Regex("\\s+"), "")}"
                            val isLayoutFixTool = name in setOf("move_item", "resize_item", "delete_item", "edit_text_item", "analyze_board_image", "inspect_board_layout", "next_page", "prev_page", "switch_page", "list_pages", "control_stopwatch", "play_sound_effect")
                            val resJson = when {
                                didCreatePptDeck && !AiToolRouter.isPostPptAllowedTool(name) ->
                                    """{"status":"blocked_after_ppt","note":"STRICT PPT LOCK: PPT slides are already complete. Do NOT add extra text, headings, lists, or drawings onto the slides. Reply briefly to the user now."}"""
                                didSelfCheck && AiToolRouter.isBoardWriteTool(name) && !isLayoutFixTool ->
                                    """{"status":"skipped_selfcheck","note":"Layout fix phase: only move_item/resize_item/delete_item allowed. Do not re-draw."}"""
                                !isLayoutFixTool && !executedSignatures.add(sig) ->
                                    """{"status":"skipped_duplicate","note":"Already executed this exact action on the board. Do not repeat."}"""
                                else -> AiToolRouter.executeToolCall(name, args, actions, i)
                            }
                            val resStatus = runCatching { JSONObject(resJson).optString("status", "ok") }.getOrDefault("ok")
                            allExecuted.add(name)
                            if (AiToolRouter.isBoardWriteTool(name) && !resStatus.startsWith("skipped")) wroteOnBoard = true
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

                    if (!hadFnCall) {
                        if (wroteOnBoard && !didCreatePptDeck && !didSelfCheck && step < 3 && (System.currentTimeMillis() - loopStartMs) < 21_000L) {
                            didSelfCheck = true
                            onPlanUpdate("Step ${step + 1} • Re-Capturing Screen...", "Flushing strokes, fixing overlaps & verifying live board...")
                            actions.flushBoardAnimations()
                            val autoFixed = BoardLayoutAgent.autoFixIfNeeded(actions)
                            if (autoFixed > 0) planSteps.add("✓ Auto-Refined $autoFixed colliding item(s)")
                            val audit = BoardLayoutAgent.audit(actions.getBoardContextJson(), actions.getBoardMetrics())
                            val postSnap = actions.captureBoardImageBase64()
                            planSteps.add("🔍 Screen Check: ${audit.summary}")
                            if (audit.hasIssues && !postSnap.isNullOrBlank()) {
                                contents.put(
                                    JSONObject()
                                        .put("role", "user")
                                        .put("parts", JSONArray().apply {
                                            put(JSONObject().put("text", "[POST-WRITE SCREEN & AUDIT]\n${audit.json}\nFix ONLY the reported overlap or clipping with move_item / resize_item / delete_item. NEVER re-draw existing items and NEVER call clear_page."))
                                            put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg").put("data", postSnap)))
                                        })
                                )
                                continue
                            }
                            if (audit.hasIssues) {
                                onPlanUpdate("Step ${step + 1} • Issues Found — Refining", audit.summary)
                                contents.put(
                                    JSONObject()
                                        .put("role", "user")
                                        .put("parts", JSONArray().put(
                                            JSONObject().put(
                                                "text",
                                                "[LANGCHAIN REACT SELF-CHECK OBSERVATION]\n${audit.json}\n" +
                                                    "Fix the reported overlaps, dock clipping, or undersized items right now using move_item / resize_item / delete_item. Do NOT finish until layout is clean."
                                            )
                                        ))
                                )
                                continue
                            } else {
                                onPlanUpdate("Verified Clean ✓", audit.summary)
                            }
                        }
                        break
                    }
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
                    if (didSelfCheck) {
                        onPlanUpdate("Verified Clean ✓", "Layout refined & complete")
                        break
                    }
                }

                if (wroteOnBoard && !didCreatePptDeck) {
                    actions.flushBoardAnimations()
                    val autoFixes = BoardLayoutAgent.autoFixIfNeeded(actions)
                    if (autoFixes > 0) {
                        planSteps.add("✓ Auto-Refined $autoFixes overlapping/clipped item(s)")
                    }
                }

                val reply = when {
                    finalReplies.isNotEmpty() -> finalReplies.last()
                    allExecuted.isNotEmpty() -> "Done! Executed ${allExecuted.distinct().joinToString(", ")}."
                    else -> "No text response received from $primaryModel. Please try again."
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
