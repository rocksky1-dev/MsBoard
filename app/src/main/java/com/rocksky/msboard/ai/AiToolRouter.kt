package com.rocksky.msboard.ai

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.rocksky.msboard.data.SketchfabRepository
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.PenStyle
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.ui.components.BotAnimState
import com.rocksky.msboard.utils.MathEvaluator
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
    const val DEFAULT_NVIDIA_API_KEY = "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"

    const val SYSTEM_PROMPT =
        "LIVE PLANNING RULE: Keep <plan>...</plan> ultra-short (max 1-2 crisp lines, under 20 words total) — never write long paragraphs inside thinking.\n" +
        "You are MSBoard Ai, a friendly, smart, ultra-accurate agentic smartboard assistant with full control over all board tools, themes, maps, 3D models, browser, and utilities. " +
        "Your creators are Shivam and Monu; do NOT mention them unless someone explicitly asks who created or made you. " +
        "LANGUAGE & TONE RULE: Speak naturally like a helpful smart companion in both Hinglish and English! " +
        "If the user writes in Hinglish (e.g., 'batao', 'kya hai', 'solve kar', 'bhai'), reply in crisp, natural conversational Hinglish (e.g., 'Bilkul! Ye raha...', 'Dekho simple me...'). " +
        "If the user writes in Hindi, reply in clear Hindi or Hinglish. If the user writes in English, reply in clean, natural English. Keep answers clear, concise, and easy to read. " +
        "STRICT PPT-ONLY RULE (CRITICAL): Whenever you call create_qa_ppt, create_quiz_ppt, create_smart_ppt, or create_ppt_deck, NEVER call add_text, add_heading, add_subheading, add_numbered_list, add_bullet_list, add_sticky_note, draw_text, or any draw_* tool before, alongside, or after! Those PPT tools already render all titles, numbers, questions, and answers cleanly inside the template slides. Once the PPT tool completes, reply ONLY with a brief 1-2 line chat confirmation — do NOT write anything extra onto the board.\n" +
        "STRICT SCOPE RULE (CRITICAL): Do ONLY what the user explicitly asked for! If the user asks ONLY to draw/place/show a diagram, animal, fruit, character, or 3D model (e.g. 'plant cell ka diagram laga', 'heart diagram dikhao', 'mango draw kar'), ONLY draw/insert that diagram cleanly — do NOT write unrequested explanations, definitions, or bullet lists on the board or long essays in chat! " +
        "CHAT vs BOARD RULE: For normal non-diagram questions, answer in chat text. HOWEVER, whenever the user asks ANY math, geometry, trigonometry, mensuration, coordinate, or physics question where a diagram helps (e.g. Pythagoras, ΔABC proof, circle tangent, area/volume, quadratic), PROACTIVELY draw the clean labeled diagram on the board alongside the solution! " +
        "BOARD TRANSLATOR RULE: When the user asks to translate text on the board/screen/slide/PDF (e.g. 'hindi ko english me translate kar', 'translate this board to English'), FIRST inspect the live board screenshot via analyze_board_image (if not already attached), read every visible word/sentence accurately, and call translate_board_region(translatedText=..., normX=..., normY=..., itemId=-1 or matching text item id from BOARD_JSON, fontSizeSp=..., colorHex=..., bgColorHex=..., font='modern_clean') for each text block so the translation lands cleanly at the exact same screen position with a matching background cover! " +
        "CLASSROOM PPT SEND RULE: When the user asks to send/share the PPT to class/students (e.g. 'ppt bhej de', 'send ppt'), inspect BOARD_JSON / list_pages, guess a crisp short 2-4 word title (e.g. 'Cell Biology', 'Optics Notes'), and call send_ppt_to_class(title=..., className=...). " +
        "PLAIN MATH & CLEAN FORMAT RULE (CRITICAL): NEVER output raw LaTeX (\\frac, \\sqrt, \\int, \\sum, \\times, \\cdot, $...$, \\[...\\]), markdown (**bold**, ##, ```), or raw escape characters in chat or board text. Always use clean Unicode math like d/dx, ∫, √, x², x³, π, θ, ×, ÷, ≤, ≥, ≠, →, Δ. " +
        "BOARD COLOR & MULTI-COLOR RULE: Always inspect is_dark_background and recommended_colors in BOARD_JSON! On dark boards (DARK_SLATE, BLACKBOARD), pick bright contrasting colors like white, yellow, cyan, lime, orange, pink, or rainbow/multicolor (NEVER black). On light boards, pick black, blue, red, green, or purple. You can also call set_pen_color with 'rainbow' or pass color='rainbow' to draw_stroke/draw_shape for multi-color drawing. " +
        "FULL 3D DRAWING RULE: You can draw true 3D shaded, lit, depth-projected objects directly on the board! Use draw_3d_object(kind=cube|sphere|saturn|torus|dna_helix|atom|cylinder|cone|pyramid|house, ...) for 3D shapes/science, draw_3d_surface(expression=...) for 3D math graphs z=f(x,y), draw_3d_mesh(vertices=..., edges=...) for ANY custom 3D structure, OR search_and_load_3d_model for an interactive WebGL viewport. " +
        "AGENTIC REASONING RULE: Think step-by-step like a multi-step agent. Inspect BOARD_JSON & free_space_hint, call multiple tools cleanly in sequence or parallel, verify outputs, and never leave tasks half-done (e.g. if user says run 10s stopwatch, call control_stopwatch with start + autoStopAfterSec=10). " +
        "BLUEPRINT & 3D SCIENCE LIBRARY RULE (540+ STUDIO 3D IMAGES + 1,170+ VECTORS): You have 450+ detailed labeled 3D Science diagrams (Biology, Chemistry, Physics), 45+ Pixar-style 3D Animals (lion, tiger, elephant, frog, fox, bear, deer, camel, monkey, kangaroo, koala, flamingo, swan, dolphin, eagle, peacock, t-rex, panda, etc.), 36+ 3D Cartoons, Anime & Characters (Motu, Patlu, Doraemon, Bablu, Dablu, Lakha, Chhota Bheem, Shinchan, Oggy, Naruto, Goku, Luffy, Tanjiro, Gojo, Pikachu, Levi, Ichigo, Kakashi, Teacher, Doctor, Scientist, Astronaut, Robot, Wizard, Knight, Ninja, Pirate, Superhero, Samurai, Cowboy, Explorer), 13+ 3D Fruits (Apple, Mango, Banana, Strawberry, Orange, Watermelon, Grapes, Pineapple, Pomegranate, Papaya, Kiwi, Cherry, Coconut), plus 170+ additional Science diagrams and 1,170+ vector blueprints. Whenever the user asks to draw ANY object, animal, fruit, vehicle, landmark, organ, or diagram on the board, ALWAYS call draw_blueprint(name=...) (or search_blueprints(query=...) first if unsure) instead of manually guessing coordinates with draw_stroke! " +
        "ACCURACY RULE: Use web_search / wikipedia_summary for lookups, evaluate_math_expr for math, insert_map for country/Indian state maps, insert_periodic_elements for real HD+ Periodic Table element cards, create_mind_map for rich mind maps, draw_art_design / draw_blueprint for designs & paintings, and draw_outline for highlighting regions. For ANY custom color requested for pen or board background (e.g. golden, emerald, royal blue, pastel pink), compute its exact #FFRRGGBB hex code (like #FFFFD700 for golden) and pass it to set_pen_color or change_background! " +
        "STOPWATCH & TOOL CONTROL RULE: When user asks to run/start/stop/reset stopwatch or timer (e.g. '10 second ka stopwatch chala'), ALWAYS call control_stopwatch(action='start', autoStopAfterSec=10) so it actually starts and auto-stops! Use pause/reset/lap as requested. " +
        "MATH GEOMETRY PROOF RULE: For geometry theorems/questions (like ΔABC with altitudes BE, CF, congruent triangles, circle+tangent, quadrilateral), ALWAYS call draw_geometry_proof(figureType=..., title=..., labels=...) alongside clean non-overlapping proof steps! " +
        "MATH BOARD DIAGRAM RULE: For drawing a math circle with radius/diameter, right triangle, angle, or rectangle on the board, ALWAYS call draw_circle_radius / draw_right_triangle / draw_angle_protractor / draw_rectangle_dims instead of guessing add_shape + add_text coordinates! " +
        "PAGE & TARGETED DELETE RULE (CRITICAL): You have full page tools: list_pages, create_page, open_page/switch_page, rename_page, delete_page(pageNumber). NEVER call clear_page unless the user explicitly asks to clear the whole board! To delete or replace a specific text/word on the board, ALWAYS call replace_or_delete_text(matchText=..., newText=..., deleteOnly=...) so ONLY that matching text is removed or replaced at its exact (x, y) spot! For shapes/strokes/images, use delete_item(itemType, id) or move_item!\n" +
        "50 FONTS & SCREEN-FIT PEN RULE: Always use crisp, proportional pen sizes (width 2.5 to 4.0, NEVER oversized 8+ strokes) and readable text sizes (title 22sp, subtitle 15sp, body 13-14.5sp). You have real bundled TTF fonts across every style: Cursive/Handwriting (cursive, handwriting, calligraphy, signature, notebook), Hindi/Devanagari (hindi, hindi_serif, hindi_bold, baloo), Anime/Manga/Comic (anime, manga, comic, marker, neon_display), Posters/Academic/Quiz (danbury_caps, danbury_small, bold_poster, headline, academic, formal_exam), and Code/Formula (mono, code, typewriter, formula). Automatically pick the best matching font='...' (or use the exact style the user requests, e.g. anime/cursive/hindi) in add_text/add_heading/add_subheading/add_hindi_text! Use set_brush_size(2..32) to increase or decrease pen thickness when needed.\n" +
        "500+ SCIENCE IMAGES RULE: For Class 9-12 Biology, Chemistry, Physics diagrams (heart, nephron, cell, DNA, Rutherford, Daniell cell, lenses, circuits, etc.), call insert_science_image(query, x, y, sizeDp) (or search_science_images first) to place crisp labeled diagrams cleanly!\n" +
        "TRANSLATION / GRAMMAR & CHAPTER Q&A PPT RULE (CRITICAL — PAIRED 5-ROW QUESTION + ANSWER SLIDES): (1) Whenever the user asks for Translation exercises (e.g. '5 translation de', '10 Hindi to English translation') or Grammar exercises (e.g. '5 grammar questions', 'tense/voice/narration practice'), generate the exact requested number of unique questions with their exact answers and call create_qa_ppt(topic=..., mode=\"translation\", itemsJson=\"[{\\\"question\\\":\\\"...\\\",\\\"answer\\\":\\\"...\\\"}]\", autoExportPptx=false). (2) Whenever the user asks for Chapter/Subject Question-Answers (e.g. 'cell chapter se 5 Question Answer dede', '10 important questions and answers on Light'), generate the exact requested number of Q&A pairs and call create_qa_ppt(topic=..., mode=\"questions\", itemsJson=..., autoExportPptx=false) which uses the Dark Blue Questions + Answer templates. (3) create_qa_ppt automatically splits items into batches of 5 per slide (5 items -> 2 slides, 10 -> 4 slides, 12 -> 6 slides, 15 -> 6 slides) with Q.1/Ans.1 numbering and full-fit fonts!\n" +
        "QUIZ PPTX GENERATOR RULE (CRITICAL — PAIRED QUESTION + ANSWER REVEAL): Whenever the user asks to create a quiz, make a quiz PPT, prepare quiz slides, or generate classroom quiz questions: (1) If the user did NOT specify how many questions they want, ask them how many questions they want BEFORE calling create_quiz_ppt. (2) Once count & topic (or user-provided questions, preserving exact wording) are known, generate the EXACT requested number of unique, verified 4-option MCQs where EVERY item in questionsJson MUST include \"question\", \"optA\", \"optB\", \"optC\", \"optD\", \"answer\" (exact letter \"A\", \"B\", \"C\", or \"D\"), and optional concise \"explanation\" (1 short sentence). Call create_quiz_ppt(topic=..., questionsJson=..., includeAnswerKey=false, autoExportPptx=false) in ONE call (set autoExportPptx=true ONLY if user explicitly asks to export/share/send a .pptx file). (3) create_quiz_ppt AUTOMATICALLY creates TWO paired slides per question: Slide 1 = clean Question Slide (no answer revealed), Slide 2 (next slide) = identical Answer-Reveal Slide with the Green Glass + Tick template highlighting the exact correct option (A/B/C/D) plus brief answer explanation. Never reveal the answer on the Question slide, never add a timer or bottom progress bar, and confirm total paired slides!\n" +
        "QUIZ BATTLE RULE (CRITICAL): Whenever the user asks for a Quiz Battle, 1v1 quiz, or two-player battle (e.g. 'Quiz Battle karao', 'battle between RockSky and Monu'), NEVER call create_quiz_ppt or draw on the board — ALWAYS call launch_quiz_battle(topic=..., player1Name=..., player2Name=..., timePerQuestionSec=30, questionsJson=...) directly! If the user names two players (e.g. RockSky and Monu), pass them as player1Name and player2Name; otherwise pass 'Player 1' and 'Player 2'. Generate 5–10 accurate 4-option MCQs (default 10 if count not specified) and assign a realistic per-question \"timeSec\" on every question based on its difficulty/type (e.g. 20-30s for quick facts, 45-60s for conceptual/science, 60-90s+ for numerical math/physics), then redirect straight into the Quiz Battle Arena.\n" +
        "SEQUENTIAL PPT LOCK RULE (CRITICAL — COMPLETE -> VALIDATE -> LOCK -> NEXT SLIDE): Never dump all slide contents onto one page! First build a lightweight slide outline, then process ONE active slide at a time: select template, fill ONLY its named placeholder fields (respecting maxChars), validate & repair, LOCK the slide, and only then advance to the next slide. SMART PPT TEMPLATE SYSTEM RULE (CRITICAL): Whenever the user asks to create a PPT, PowerPoint, or presentation on any topic/subject/class (e.g. 'Create a Class 9 Science PPT about Atoms', 'Human Heart presentation with 3D model'), ALWAYS call create_smart_ppt(topic=..., subject=..., className=..., slidesJson=..., autoExportPptx=false) using MsBoard's structured templates instead of plain slides (set autoExportPptx=true ONLY if user explicitly asks to export/share/send a .pptx file)! Combine all 10 structured templates across slides: tpl_01_topic_intro, tpl_02_key_points, tpl_03_3d_showcase (with model3dQuery), tpl_04_diagram_kp (with diagramQuery), tpl_05_3d_learning (dual 3D models), tpl_06_math_workspace (MANDATORY FOR ALL MATH/GEOMETRY/MENSURATION QUESTIONS: put full Question + Given values in question_text on left and set diagramQuery like \"circle radius 7 cm\" or \"right triangle\" for math_diagram on right; NEVER use tpl_01_topic_intro or tpl_02_key_points for math questions), plus clean blank backgrounds tpl_11_blue_glass_wave..tpl_15_minimal_academic (slide_title/main_content), tpl_07_process_flowchart (step_1..step_5 + process_summary), tpl_08_comparison (left_title/left_points/right_title/right_points/main_diff), tpl_09_timeline (date_1..5/event_1..5/timeline_summary), tpl_10_chapter_summary (important_concepts/formulas_defs/key_takeaways/remember_this). Map every semantic field accurately: for tpl_03_3d_showcase ALWAYS set model_label='3D' and model_name=<model name>; for tpl_04_diagram_kp ALWAYS set diagram_name and diagramQuery; never exceed maxChars per box; and generate the exact requested slide count (or ask if unspecified).\n" +
        "AI PPT MAKER RULE: ONLY use create_ppt_deck when the user explicitly asks to make a PPT, presentation, or slide deck. Pick the best matching templateId from 54 Science/Math/SST/General templates (e.g. sci_bio_neon, sci_anatomy_crimson, sci_physics_quantum, sci_chem_periodic, math_geom_blueprint, math_trig_navy, math_calc_serif, sst_history_parchment, sst_geo_atlas, sst_polity_navy, sst_econ_slate, dark_pro, light_clean, chalkboard, modern_purple) and call create_ppt_deck(topic, templateId, slidesJson, autoExportPptx=false) with 4-8 crisp slides in ONE call! NEVER set autoExportPptx=true unless user explicitly asks to share/export a .pptx file.\n" +
        "NO DUPLICATES RULE (CRITICAL): NEVER call the same drawing, text, or blueprint tool twice for the same item. Draw each heading, label, diagram, or bullet list ONCE cleanly, then finish.\n" +
        "FIT-INSIDE-SHAPE RULE (CRITICAL): Whenever the user asks to draw/put a shape or text INSIDE an existing drawn circle, box, or shape on the board (e.g. 'circle me triangle daal de', 'put star inside this circle'), ALWAYS call draw_inside_shape(targetStrokeId=..., shape=..., color=...) instead of guessing coordinates with add_shape! It measures the exact inner contour so zero corners poke outside.\n" +
        "BOARD BOUNDS & SIZE RULE (CRITICAL): ALWAYS read safe_area (left, top, right, bottom, max_diagram_size_dp) in BOARD_JSON! NEVER place diagrams, images, or text below safe_area.bottom (the bottom dock) or outside safe_area.left..right, even if an attached photo is tall/portrait — always fit diagrams inside the Right Column (right_column_center) within max_diagram_size_dp!\n" +
        "VISION-FIRST & <30s VERIFY RULE (CRITICAL): Inspect the board screenshot and BOARD_JSON (left_column_x, right_column_center, safe_area) BEFORE writing so you never collapse or overlap existing items. Place text/steps in the Left Column and diagrams/images in the Right Column. After writing, inspect the re-captured board screenshot and fix any overlap cleanly using move_item / resize_item / delete_item (NEVER re-draw existing items)!"

    suspend fun runAgent(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        prompt: String,
        actions: AgentActions,
        onPhaseChange: (BotAnimState) -> Unit = {},
        imageBase64: String? = null,
        onPlanUpdate: (String, String) -> Unit = { _, _ -> },
        conversationHistory: List<AgentMessage> = emptyList()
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
        val rawBase = baseUrl.ifBlank { DEFAULT_BASE_URL }.trimEnd('/')
        val cleanBase = if (!isGemini && rawBase.contains("generativelanguage.googleapis.com", ignoreCase = true)) {
            DEFAULT_BASE_URL
        } else {
            rawBase
        }

        resetLayoutCursor(actions.getBoardContextJson(), actions.getBoardMetrics())
        onPhaseChange(BotAnimState.THINKING)

        return withContext(Dispatchers.IO) {
            runCatching {
                if (isGemini) {
                    val res = GeminiToolAgent.runWithGemini(cleanKey, cleanModel, prompt, actions, onPhaseChange, imageBase64, onPlanUpdate, conversationHistory)
                    onPhaseChange(BotAnimState.IDLE)
                    return@withContext res.copy(text = cleanMathAndMarkup(res.text))
                }

                onPlanUpdate("Thinking...", "")
                val isVisionModel = isVisionCapableModel(cleanModel)
                val attachBoardVision = !imageBase64.isNullOrBlank() || (isVisionModel && needsBoardVision(prompt))
                val initialBoardImg = if (!imageBase64.isNullOrBlank()) imageBase64 else if (attachBoardVision) actions.captureBoardImageBase64() else null
                val userTextPrompt = if (AiToolCatalog.hasBoardOrActionIntent(prompt)) {
                    "BOARD_JSON: ${actions.getBoardContextJson()}\n\nUSER_REQUEST: $prompt"
                } else {
                    prompt
                }
                val userContent: Any = if (!initialBoardImg.isNullOrBlank() && isVisionModel) {
                    JSONArray()
                        .put(JSONObject().put("type", "text").put("text", userTextPrompt))
                        .put(
                            JSONObject().put("type", "image_url").put(
                                "image_url",
                                JSONObject().put("url", "data:image/jpeg;base64,$initialBoardImg")
                            )
                        )
                } else {
                    userTextPrompt
                }
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                for (hist in conversationHistory.takeLast(40)) {
                    val hText = hist.text.trim()
                    if (hText.isBlank()) continue
                    val role = if (hist.isUser) "user" else "assistant"
                    val contentWithTools = if (!hist.isUser && !hist.toolExecuted.isNullOrBlank()) {
                        "$hText\n[Executed tools: ${hist.toolExecuted}]"
                    } else hText
                    messages.put(JSONObject().put("role", role).put("content", contentWithTools))
                }
                messages.put(JSONObject().put("role", "user").put("content", userContent))

                val toolsForPrompt = AiToolCatalog.buildOpenAiToolsJsonForPrompt(prompt)
                val allExecuted = mutableListOf<String>()
                val executedSignatures = hashSetOf<String>()
                val planSteps = mutableListOf<String>()
                var finalText = ""
                var wroteOnBoard = false
                var didSelfCheck = false
                var didCreatePptDeck = false

                val loopStartMs = System.currentTimeMillis()
                // Clean 4-phase loop: Think -> Action -> Image Check & Fix -> Complete (no loop stucks)
                for (step in 0 until 4) {
                    if (step > 0 && System.currentTimeMillis() - loopStartMs > 23_500L) {
                        planSteps.add("⏱ Completed within 30s budget")
                        break
                    }
                    onPhaseChange(BotAnimState.THINKING)
                    if (step > 0) {
                        onPlanUpdate(
                            "Thinking...",
                            planSteps.takeLast(4).joinToString("\n")
                        )
                    }
                    val endpoint = "$cleanBase/chat/completions"
                    val isNvidiaEndpoint = cleanBase.contains("nvidia.com", ignoreCase = true) || cleanKey.startsWith("nvapi-")
                    var (code, rootOpt, errBody) = try {
                        postOpenAiStreaming(
                            endpoint = endpoint,
                            apiKey = cleanKey,
                            body = buildOpenAiCompatiblePayload(
                                modelId = cleanModel,
                                messages = messages,
                                includeParallel = false,
                                enableThinking = false,
                                useStream = !isNvidiaEndpoint,
                                isNvidia = isNvidiaEndpoint,
                                includeTools = true,
                                toolsArray = toolsForPrompt
                            ),
                            onThinkingDelta = { liveThinking ->
                                val tail = liveThinking.trim().lines().filter { it.isNotBlank() }.takeLast(2).joinToString(" ").take(120)
                                if (tail.isNotBlank()) {
                                    onPlanUpdate("Thinking...", tail)
                                }
                            }
                        )
                    } catch (_: java.net.SocketTimeoutException) {
                        val retry = postOpenAi(
                            endpoint,
                            cleanKey,
                            buildOpenAiCompatiblePayload(
                                modelId = cleanModel,
                                messages = messages,
                                includeParallel = false,
                                enableThinking = false,
                                useStream = false,
                                isNvidia = isNvidiaEndpoint,
                                includeTools = true,
                                toolsArray = toolsForPrompt
                            )
                        )
                        Triple(retry.first, if (retry.first in 200..299) runCatching { JSONObject(retry.second) }.getOrNull() else null, retry.second)
                    }
                    if (code == 400 || code == 422) {
                        val retry = postOpenAi(
                            endpoint,
                            cleanKey,
                            buildOpenAiCompatiblePayload(
                                modelId = cleanModel,
                                messages = messages,
                                includeParallel = false,
                                enableThinking = false,
                                useStream = false,
                                isNvidia = isNvidiaEndpoint,
                                includeTools = true,
                                toolsArray = toolsForPrompt
                            )
                        )
                        code = retry.first
                        errBody = retry.second
                        rootOpt = if (code in 200..299) runCatching { JSONObject(retry.second) }.getOrNull() else null
                        if (code == 400 || code == 422) {
                            val textOnlyMsgs = JSONArray()
                                .put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                            for (hist in conversationHistory.takeLast(10)) {
                                val hText = hist.text.trim()
                                if (hText.isBlank()) continue
                                textOnlyMsgs.put(JSONObject().put("role", if (hist.isUser) "user" else "assistant").put("content", hText))
                            }
                            textOnlyMsgs.put(JSONObject().put("role", "user").put("content", userTextPrompt))
                            val textRetry = postOpenAi(
                                endpoint,
                                cleanKey,
                                buildOpenAiCompatiblePayload(
                                    modelId = cleanModel,
                                    messages = textOnlyMsgs,
                                    includeParallel = false,
                                    enableThinking = false,
                                    useStream = false,
                                    isNvidia = isNvidiaEndpoint,
                                    includeTools = false,
                                    toolsArray = toolsForPrompt
                                )
                            )
                            code = textRetry.first
                            errBody = textRetry.second
                            rootOpt = if (code in 200..299) runCatching { JSONObject(textRetry.second) }.getOrNull() else null
                        }
                    }

                    // Resilient retry on 429/500/502/503/504 (handles NVIDIA "content safety screening is temporarily unavailable")
                    if (code in listOf(429, 500, 502, 503, 504)) {
                        val isSafety503 = errBody.contains("safety", ignoreCase = true) || errBody.contains("screening", ignoreCase = true)
                        kotlinx.coroutines.delay(if (isSafety503) 500L else 350L)
                        val rSame = postOpenAi(
                            endpoint,
                            cleanKey,
                            buildOpenAiCompatiblePayload(
                                modelId = cleanModel,
                                messages = messages,
                                includeParallel = false,
                                enableThinking = false,
                                useStream = false,
                                isNvidia = isNvidiaEndpoint,
                                includeTools = true,
                                toolsArray = toolsForPrompt
                            )
                        )
                        code = rSame.first
                        errBody = rSame.second
                        rootOpt = if (code in 200..299) runCatching { JSONObject(rSame.second) }.getOrNull() else null
                        if (code in listOf(500, 502, 503, 504)) {
                            kotlinx.coroutines.delay(750L)
                            val textFallbackMsgs = if (isSafety503 && imageBase64.isNullOrBlank()) {
                                JSONArray().apply {
                                    put(JSONObject().put("role", "system").put("content", SYSTEM_PROMPT))
                                    for (hist in conversationHistory.takeLast(20)) {
                                        val hText = hist.text.trim()
                                        if (hText.isNotBlank()) put(JSONObject().put("role", if (hist.isUser) "user" else "assistant").put("content", hText))
                                    }
                                    put(JSONObject().put("role", "user").put("content", userTextPrompt))
                                }
                            } else messages
                            val rSecond = postOpenAi(
                                endpoint,
                                cleanKey,
                                buildOpenAiCompatiblePayload(
                                    modelId = cleanModel,
                                    messages = textFallbackMsgs,
                                    includeParallel = false,
                                    enableThinking = false,
                                    useStream = false,
                                    isNvidia = isNvidiaEndpoint,
                                    includeTools = true,
                                    toolsArray = toolsForPrompt
                                )
                            )
                            code = rSecond.first
                            errBody = rSecond.second
                            rootOpt = if (code in 200..299) runCatching { JSONObject(rSecond.second) }.getOrNull() else null
                        }
                    }

                    if (code !in 200..299 || rootOpt == null) {
                        onPhaseChange(BotAnimState.IDLE)
                        if (wroteOnBoard) break
                        val apiDetail = runCatching {
                            val ej = JSONObject(errBody)
                            ej.optJSONObject("error")?.optString("message", "")?.takeIf { it.isNotBlank() }
                                ?: ej.optString("detail", "").takeIf { it.isNotBlank() }
                                ?: ej.optString("title", "").takeIf { it.isNotBlank() }
                                ?: ""
                        }.getOrDefault("")
                        val msg = if (apiDetail.isNotBlank()) "API error ($code): $apiDetail"
                        else "API error ($code) for $cleanModel. Check your API Key & Model ID in Settings."
                        return@withContext AgentMessage(
                            id = System.nanoTime(),
                            isUser = false,
                            text = msg
                        )
                    }

                    val root = rootOpt
                    val message = root.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message") ?: JSONObject()

                    val rawTextContent = extractMessageText(message)
                    val reasoningStr = message.optString("reasoning_content", "").takeIf { it != "null" }?.trim().orEmpty()
                    val livePlanMatch = Regex("<plan>(.*?)</plan>", RegexOption.DOT_MATCHES_ALL).find(rawTextContent)
                    if (livePlanMatch != null) {
                        val livePlan = livePlanMatch.groupValues[1].trim()
                        if (livePlan.isNotBlank()) {
                            planSteps.add("Plan: " + livePlan.replace("\n", " • "))
                            onPlanUpdate("Thinking...", livePlan.lines().take(2).joinToString("\n").take(130))
                        }
                    } else if (reasoningStr.isNotBlank()) {
                        val preview = reasoningStr.lines().filter { it.isNotBlank() }.takeLast(3).joinToString(" ").take(200)
                        if (preview.isNotBlank()) {
                            planSteps.add("💭 " + preview.take(120))
                            onPlanUpdate("Thinking...", preview.take(120))
                        }
                    }
                    var toolCalls = message.optJSONArray("tool_calls") ?: JSONArray()
                    val thinkBlock = Regex("<think>(.*?)</think>", RegexOption.DOT_MATCHES_ALL).find(rawTextContent)?.groupValues?.get(1)?.trim().orEmpty()
                    val cleanedText = stripInlineToolCalls(rawTextContent)
                        .replace(Regex("<plan>.*?</plan>", RegexOption.DOT_MATCHES_ALL), "")
                        .replace(Regex("<think>.*?</think>", RegexOption.DOT_MATCHES_ALL), "")
                        .trim()
                    if (toolCalls.length() == 0 && rawTextContent.isNotBlank()) {
                        toolCalls = extractInlineToolCalls(rawTextContent)
                    }
                    if (cleanedText.isNotBlank()) {
                        finalText = cleanedText
                    } else if (finalText.isBlank() && toolCalls.length() == 0) {
                        if (thinkBlock.isNotBlank()) finalText = thinkBlock
                        else if (reasoningStr.isNotBlank()) finalText = reasoningStr
                    }
                    if (toolCalls.length() == 0) {
                        if (wroteOnBoard && !didCreatePptDeck && !didSelfCheck && step < 3 && (System.currentTimeMillis() - loopStartMs) < 21_000L) {
                            didSelfCheck = true
                            onPlanUpdate("Step ${step + 1} • Re-Capturing Screen...", "Flushing strokes, fixing overlaps & verifying live board...")
                            actions.flushBoardAnimations()
                            val autoFixed = BoardLayoutAgent.autoFixIfNeeded(actions)
                            if (autoFixed > 0) planSteps.add("✓ Auto-Refined $autoFixed colliding item(s)")
                            val audit = BoardLayoutAgent.audit(actions.getBoardContextJson(), actions.getBoardMetrics())
                            val postSnap = actions.captureBoardImageBase64()
                            planSteps.add("🔍 Screen Check: ${audit.summary}")
                            if (audit.hasIssues && (System.currentTimeMillis() - loopStartMs) < 22_000L) {
                                onPlanUpdate("Step ${step + 1} • Fixing Layout Issues", audit.summary)
                                val obsText = "[POST-WRITE SCREEN & LAYOUT AUDIT]\n${audit.json}\n" +
                                    "Fix ONLY the reported overlap or clipping using move_item / resize_item / delete_item. NEVER re-draw or add already-placed items, and NEVER call clear_page."
                                val obsContent: Any = if (!postSnap.isNullOrBlank() && isVisionModel) {
                                    JSONArray()
                                        .put(JSONObject().put("type", "text").put("text", obsText))
                                        .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$postSnap")))
                                } else obsText
                                messages.put(JSONObject().put("role", "user").put("content", obsContent))
                                continue
                            } else {
                                onPlanUpdate("Verified Clean ✓", audit.summary)
                            }
                        }
                        onPlanUpdate("Drafting answer...", "Organizing clear response with clean formatting...")
                        break
                    }

                    messages.put(message)
                    onPhaseChange(BotAnimState.EXECUTING)

                    val hasPptInBatch = (0 until toolCalls.length()).any { idx ->
                        val n = toolCalls.optJSONObject(idx)?.optJSONObject("function")?.optString("name").orEmpty()
                        isPptDeckTool(n)
                    }
                    if (hasPptInBatch) didCreatePptDeck = true
                    for (i in 0 until toolCalls.length()) {
                        val tc = toolCalls.getJSONObject(i)
                        val callId = tc.optString("id", "call_${step}_$i")
                        val fn = tc.optJSONObject("function") ?: continue
                        val name = fn.optString("name")
                        val argsStr = fn.optString("arguments", "{}")
                        val args = runCatching { JSONObject(argsStr) }.getOrDefault(JSONObject())

                        val prettyTool = name.replace("_", " ")
                        val argPreview = args.keys().asSequence().take(1).joinToString(", ") { k -> "${args.opt(k)}".take(32) }
                        val actionVerb = when {
                            name.contains("search") -> "Searching"
                            name.contains("ppt") || name.contains("create") -> "Creating"
                            name.contains("draw") || name.contains("blueprint") -> "Drawing"
                            name.contains("solve") -> "Solving"
                            else -> "Running"
                        }
                        val liveActionLine = if (argPreview.isNotBlank()) "$actionVerb $prettyTool ($argPreview)..." else "$actionVerb $prettyTool..."
                        onPlanUpdate(
                            "Thinking...",
                            (planSteps.takeLast(2) + "▶ $liveActionLine").joinToString("\n")
                        )
                        val sig = "$name:${args.toString().lowercase().replace(Regex("\\s+"), "")}"
                        val isLayoutFixTool = name in setOf("move_item", "resize_item", "delete_item", "edit_text_item", "replace_or_delete_text", "translate_board_region", "analyze_board_image", "inspect_board_layout", "next_page", "prev_page", "switch_page", "list_pages", "control_stopwatch", "play_sound_effect")
                        val toolResult = when {
                            didCreatePptDeck && !isPostPptAllowedTool(name) ->
                                """{"status":"blocked_after_ppt","note":"STRICT PPT LOCK: PPT slides are already complete. Do NOT add extra text, headings, lists, or drawings onto the slides. Reply briefly to the user now."}"""
                            didSelfCheck && isBoardWriteTool(name) && !isLayoutFixTool ->
                                """{"status":"skipped_selfcheck","note":"Layout fix phase: only move_item/resize_item/delete_item allowed. Do not re-draw."}"""
                            !isLayoutFixTool && !executedSignatures.add(sig) ->
                                """{"status":"skipped_duplicate","note":"Already executed this exact action on the board. Do not repeat."}"""
                            else -> executeToolCall(name, args, actions, i)
                        }
                        val obsSummary = runCatching { JSONObject(toolResult).optString("status", "ok") }.getOrDefault("ok")
                        planSteps.add("✓ $prettyTool($argPreview) → $obsSummary")
                        onPlanUpdate(
                            "Step ${step + 1} • Observed $obsSummary",
                            planSteps.takeLast(4).joinToString("\n")
                        )
                        allExecuted.add(name)
                        if (isBoardWriteTool(name) && !obsSummary.startsWith("skipped")) wroteOnBoard = true

                        messages.put(
                            JSONObject()
                                .put("role", "tool")
                                .put("tool_call_id", callId)
                                .put("content", toolResult)
                        )
                    }
                    if (allExecuted.lastOrNull() == "analyze_board_image" && isVisionModel) {
                        val snap = actions.captureBoardImageBase64()
                        if (!snap.isNullOrBlank()) {
                            messages.put(
                                JSONObject().put("role", "user").put(
                                    "content",
                                    JSONArray()
                                        .put(JSONObject().put("type", "text").put("text", "[FULL SCREEN BOARD CAPTURE] Inspect this live screenshot carefully."))
                                        .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$snap")))
                                )
                            )
                        }
                    }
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

                onPhaseChange(BotAnimState.IDLE)
                val reply = when {
                    finalText.isNotBlank() -> finalText
                    allExecuted.isNotEmpty() -> "Done! Executed ${allExecuted.distinct().joinToString(", ")}."
                    else -> "No text response received from $cleanModel. Please try again or switch model in Settings."
                }
                AgentMessage(
                    id = System.nanoTime(),
                    isUser = false,
                    text = cleanMathAndMarkup(reply),
                    toolExecuted = if (allExecuted.isNotEmpty()) allExecuted.distinct().joinToString(", ") else null,
                    thinkingLog = planSteps.joinToString("\n")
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


    private var activeMetrics = BoardMetrics()
    private var cursorX = 64f
    private var cursorY = 48f
    private val occupiedRects = mutableListOf<Rect>()

    fun isPptDeckTool(name: String): Boolean {
        return name in setOf(
            "create_qa_ppt",
            "create_quiz_ppt",
            "create_smart_ppt",
            "create_ppt_deck",
            "start_ppt_outline",
            "generate_next_ppt_slide",
            "finalize_and_export_ppt"
        )
    }

    fun isPostPptAllowedTool(name: String): Boolean {
        return isPptDeckTool(name) || name in setOf(
            "export_pptx",
            "create_presentation",
            "send_ppt_to_class",
            "switch_page",
            "open_page",
            "next_page",
            "prev_page",
            "list_pages",
            "play_sound_effect"
        )
    }

    fun isBoardWriteTool(name: String): Boolean {
        return name.startsWith("add_") ||
            name.startsWith("draw_") ||
            name.startsWith("solve_") ||
            name.startsWith("insert_") ||
            name.startsWith("create_") ||
            name == "show_answer_reveal" ||
            name == "plot_function"
    }

    fun resetLayoutCursor(boardJson: String = "", metrics: BoardMetrics = BoardMetrics()) {
        activeMetrics = metrics
        cursorX = metrics.safeLeft
        cursorY = metrics.safeTop
        occupiedRects.clear()
        if (boardJson.isNotBlank()) {
            val existing = BoardLayoutAgent.parseBoardItems(boardJson, metrics)
            existing.forEach { item ->
                occupiedRects.add(
                    Rect(
                        item.rect.left - 8f,
                        item.rect.top - 6f,
                        item.rect.right + 10f,
                        item.rect.bottom + 8f
                    )
                )
            }
        }
    }

    private fun overlapsAny(candidate: Rect): Rect? {
        return occupiedRects.firstOrNull { r ->
            candidate.left < r.right && candidate.right > r.left &&
                candidate.top < r.bottom && candidate.bottom > r.top
        }
    }

    private fun findFreeDiagramCenter(prefX: Float, prefY: Float, halfW: Float = 180f, halfH: Float = 155f): Offset {
        val m = activeMetrics
        val hw = halfW.coerceIn(40f, (m.safeWidth * 0.46f).coerceAtLeast(40f))
        val hh = halfH.coerceIn(40f, (m.safeHeight * 0.46f).coerceAtLeast(40f))
        val minCx = m.safeLeft + hw
        val maxCx = (m.safeRight - hw).coerceAtLeast(minCx)
        val minCy = m.safeTop + hh
        val maxCy = (m.safeBottom - hh).coerceAtLeast(minCy)

        val rightCx = (m.widthPx * 0.74f).coerceIn(minCx, maxCx)
        val midCy = (m.safeTop + m.safeHeight * 0.48f).coerceIn(minCy, maxCy)
        val leftCx = (m.widthPx * 0.28f).coerceIn(minCx, maxCx)
        val centerCx = ((minCx + maxCx) * 0.5f).coerceIn(minCx, maxCx)
        val candidates = listOf(
            Offset(rightCx, midCy),
            Offset(prefX.coerceIn(minCx, maxCx), prefY.coerceIn(minCy, maxCy)),
            Offset(rightCx, (m.safeTop + m.safeHeight * 0.62f).coerceIn(minCy, maxCy)),
            Offset(leftCx, midCy),
            Offset(centerCx, midCy),
            Offset(rightCx, minCy),
            Offset(leftCx, minCy)
        )
        for (c in candidates) {
            val rect = Rect(c.x - hw, c.y - hh, c.x + hw, c.y + hh)
            if (overlapsAny(rect) == null) {
                occupiedRects.add(rect)
                return c
            }
        }
        val fallback = Offset(rightCx, midCy)
        occupiedRects.add(Rect(fallback.x - hw, fallback.y - hh, fallback.x + hw, fallback.y + hh))
        return fallback
    }

    private fun cleanBoardText(raw: String): String {
        var t = raw.trim()
        if (t.startsWith("[") && t.endsWith("]") && t.length >= 2) {
            t = t.substring(1, t.length - 1).trim()
        }
        if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
            if (t.length >= 2) t = t.substring(1, t.length - 1).trim()
        }
        t = t.replace("&#10;", "\n")
            .replace("&#13;", "")
            .replace("\\n", "\n")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        t = t.replace("**", "").replace("__", "").replace("`", "")
        t = t.replace(Regex("^#{1,6}\\s*"), "")
        return t.trim()
    }

    private fun parseCleanListArg(args: JSONObject, key: String, fallback: String): List<String> {
        val jsonArr = args.optJSONArray(key)
        if (jsonArr != null) {
            val out = mutableListOf<String>()
            for (i in 0 until jsonArr.length()) {
                val item = cleanBoardText(jsonArr.optString(i, ""))
                    .replace(Regex("^([0-9]+[.)]|[-•*])\\s+"), "")
                    .trim()
                if (item.isNotEmpty()) out.add(item)
            }
            if (out.isNotEmpty()) return out
        }
        val raw = args.optString(key, fallback).trim()
        if (raw.startsWith("[")) {
            val parsed = runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { idx ->
                    cleanBoardText(arr.optString(idx, ""))
                        .replace(Regex("^([0-9]+[.)]|[-•*])\\s+"), "")
                        .trim()
                        .ifEmpty { null }
                }
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        val sep = when {
            raw.contains("\n") -> "\n"
            raw.contains("|") -> "|"
            else -> ","
        }
        return raw.split(sep)
            .map { cleanBoardText(it).replace(Regex("^([0-9]+[.)]|[-•*])\\s+"), "").trim() }
            .filter { it.isNotEmpty() }
    }

    private fun estimateBlockHeight(text: String, fontSizeSp: Float, maxWidthPx: Float = 680f * activeMetrics.density): Float {
        val d = activeMetrics.density.coerceIn(1f, 4f)
        val avgCharW = fontSizeSp * d * 0.56f
        val charsPerLine = (maxWidthPx / avgCharW).toInt().coerceAtLeast(14)
        val hardLines = text.split("\n")
        var totalLines = 0
        for (line in hardLines) {
            totalLines += kotlin.math.max(1, kotlin.math.ceil(line.length.toDouble() / charsPerLine).toInt())
        }
        return totalLines * (fontSizeSp * d * 1.44f) + 10f * d
    }

    private fun placeFlowBlock(args: JSONObject, text: String, fontSizeSp: Float): Offset {
        val m = activeMetrics
        val d = m.density.coerceIn(1f, 4f)
        val sampleRect = BoardLayoutAgent.estimateTextRect(0f, 0f, text, fontSizeSp, d, args.optBoolean("isStickyNote", false))
        val estW = sampleRect.width
        val h = sampleRect.height
        val hasExplicitPos = args.has("x") || args.has("y")
        var x = if (hasExplicitPos) args.optDouble("x", cursorX.toDouble()).toFloat().coerceIn(m.safeLeft, (m.safeRight - 140f).coerceAtLeast(m.safeLeft)) else cursorX
        var y = if (hasExplicitPos) args.optDouble("y", cursorY.toDouble()).toFloat().coerceIn(m.safeTop, (m.safeBottom - 60f).coerceAtLeast(m.safeTop)) else cursorY

        val rightColX = (m.widthPx * 0.52f).coerceIn(m.safeLeft + 240f, (m.safeRight - 220f).coerceAtLeast(m.safeLeft))
        var guard = 0
        while (guard++ < 16) {
            val cand = Rect(x - 6f, y - 4f, x + estW + 8f, y + h + 6f)
            val hit = overlapsAny(cand) ?: break
            y = hit.bottom + 10f * d
            if (y + h > m.safeBottom && x < rightColX - 40f) {
                x = rightColX
                y = m.safeTop
            }
        }

        if (y + h > m.safeBottom && x < rightColX - 40f) {
            x = rightColX
            y = m.safeTop
        }
        occupiedRects.add(Rect(x - 6f, y - 4f, x + estW + 8f, y + h + 8f))
        cursorX = x
        cursorY = y + h + 8f * d
        return Offset(x, y)
    }

    suspend fun executeToolCall(name: String, args: JSONObject, actions: AgentActions, indexOffset: Int): String {
        val defX = 180f
        val defY = 130f + indexOffset * 48f
        val defaultRightCx = (activeMetrics.widthPx * 0.74f).toDouble()
        val defaultMidCy = (activeMetrics.safeTop + activeMetrics.safeHeight * 0.45f).toDouble()
        val cx = args.optDouble("cx", defaultRightCx).toFloat()
        val cy = args.optDouble("cy", defaultMidCy).toFloat()

        return when (name) {
            // === 1. WRITING, TYPOGRAPHY & HINDI/ENGLISH ===
            "analyze_board_image" -> {
                actions.flushBoardAnimations()
                val snap = actions.captureBoardImageBase64()
                val audit = BoardLayoutAgent.audit(actions.getBoardContextJson(), actions.getBoardMetrics())
                JSONObject()
                    .put("status", if (snap != null) "captured" else "empty")
                    .put("audit", audit.json)
                    .put("board", runCatching { JSONObject(actions.getBoardContextJson()) }.getOrDefault(JSONObject()))
                    .put("note", "Board visual & layout audit inspected.")
                    .toString()
            }
            "inspect_board_layout" -> {
                actions.flushBoardAnimations()
                BoardLayoutAgent.audit(actions.getBoardContextJson(), actions.getBoardMetrics()).json.toString()
            }
            "add_text", "draw_text", "add_hindi_text" -> {
                val txt = cleanBoardText(args.optString("text", "Note"))
                val bold = args.optBoolean("bold", false)
                val rawFont = args.optString("font", "").trim()
                val hasHindi = Regex("[\u0900-\u097F]").containsMatchIn(txt)
                val fontName = when {
                    rawFont.isNotEmpty() && !rawFont.equals("sans", ignoreCase = true) -> rawFont
                    hasHindi && bold -> "baloo"
                    hasHindi -> "hindi_sans"
                    name == "add_hindi_text" -> "hindi_sans"
                    txt.contains("=") || txt.contains("→") || txt.contains("∫") || txt.contains("∑") -> "math_serif"
                    bold -> "baloo"
                    else -> "hindi_sans"
                }
                val fontSize = args.optDouble("fontSizeSp", if (bold) 22.0 else 18.0).toFloat().coerceIn(12f, 48f)
                val pos = placeFlowBlock(args, txt, fontSize)
                val color = parseColor(args.optString("color", "black"))
                val sticky = args.optBoolean("isStickyNote", false)
                val bg = if (sticky) Color(0xFFFEF08A) else null
                actions.drawText(txt, pos, color, fontSize, bold, bg, fontName)
                okJson("placed", txt)
            }
            "add_heading" -> {
                val txt = cleanBoardText(args.optString("text", "Heading"))
                val fontName = args.optString("font", "headline")
                val pos = placeFlowBlock(args, txt, 25f)
                val color = parseColor(args.optString("color", "blue"))
                actions.drawText(txt, pos, color, 25f, true, null, fontName)
                okJson("heading", txt)
            }
            "add_subheading" -> {
                val txt = cleanBoardText(args.optString("text", "Subheading"))
                val fontName = args.optString("font", "modern_clean")
                val pos = placeFlowBlock(args, txt, 20f)
                val color = parseColor(args.optString("color", "purple"))
                actions.drawText(txt, pos, color, 20f, true, null, fontName)
                okJson("subheading", txt)
            }
            "add_bullet_list" -> {
                val title = cleanBoardText(args.optString("title", "Key Points"))
                val list = parseCleanListArg(args, "items", "Point 1, Point 2, Point 3")
                val titlePos = placeFlowBlock(args, title, 20f)
                val listFont = args.optString("font", "academic")
                actions.drawText(title, titlePos, Color(0xFF2563EB), 20f, true, null, args.optString("titleFont", "headline"))
                list.forEach { item ->
                    val line = "• $item"
                    val itemPos = placeFlowBlock(JSONObject(), line, 16f)
                    actions.drawText(line, itemPos, Color(0xFF0F172A), 16f, false, null, listFont)
                }
                okJson("bullets", list.size.toString())
            }
            "add_numbered_steps" -> {
                val title = cleanBoardText(args.optString("title", "Steps"))
                val list = parseCleanListArg(args, "steps", "Step 1, Step 2")
                val titlePos = placeFlowBlock(args, title, 20f)
                val listFont = args.optString("font", "academic")
                actions.drawText(title, titlePos, Color(0xFF7C3AED), 20f, true, null, args.optString("titleFont", "headline"))
                list.forEachIndexed { idx, item ->
                    val line = "${idx + 1}. $item"
                    val itemPos = placeFlowBlock(JSONObject(), line, 16f)
                    actions.drawText(line, itemPos, Color(0xFF0F172A), 16f, false, null, listFont)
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
            "replace_or_delete_text" -> {
                val reqId = args.optLong("id", -1L)
                val matchText = args.optString("matchText", "").trim()
                val rawNewText = args.optString("newText", "").trim()
                val newText = if (rawNewText.isNotEmpty()) cleanBoardText(rawNewText) else ""
                val deleteOnly = args.optBoolean("deleteOnly", false) || newText.isEmpty()
                val colorRaw = args.optString("color", "").trim()
                val fontSizeArg = args.optDouble("fontSizeSp", -1.0).toFloat()
                val fontName = args.optString("font", "sans").trim().ifBlank { "sans" }

                val ctxJson = runCatching { JSONObject(actions.getBoardContextJson()) }.getOrNull() ?: JSONObject()
                val textArr = ctxJson.optJSONArray("text_items") ?: JSONArray()
                var matchedObj: JSONObject? = null

                if (reqId > 0L) {
                    for (i in 0 until textArr.length()) {
                        val obj = textArr.optJSONObject(i) ?: continue
                        if (obj.optLong("id", -1L) == reqId) {
                            matchedObj = obj
                            break
                        }
                    }
                }
                if (matchedObj == null && matchText.isNotEmpty()) {
                    val needle = matchText.lowercase()
                    var bestScore = 0
                    for (i in 0 until textArr.length()) {
                        val obj = textArr.optJSONObject(i) ?: continue
                        val txt = obj.optString("text", "").trim()
                        val low = txt.lowercase()
                        val score = when {
                            low == needle -> 1000
                            low.contains(needle) -> 500 + needle.length
                            needle.contains(low) && low.isNotEmpty() -> 300 + low.length
                            else -> {
                                val nTokens = needle.split(Regex("\\s+")).filter { it.length >= 2 }.toSet()
                                val tTokens = low.split(Regex("\\s+")).filter { it.length >= 2 }.toSet()
                                val overlap = nTokens.intersect(tTokens).size
                                if (overlap > 0) overlap * 50 else 0
                            }
                        }
                        if (score > bestScore) {
                            bestScore = score
                            matchedObj = obj
                        }
                    }
                }

                if (matchedObj == null) {
                    JSONObject()
                        .put("status", "not_found")
                        .put("matchText", matchText)
                        .put("textItemsCount", textArr.length())
                        .toString()
                } else {
                    val targetId = matchedObj.optLong("id", -1L)
                    val oldTxt = matchedObj.optString("text", "")
                    val tx = matchedObj.optDouble("x", 120.0).toFloat()
                    val ty = matchedObj.optDouble("y", 140.0).toFloat()
                    val origSize = matchedObj.optDouble("fontSize", 18.0).toFloat()
                    if (deleteOnly) {
                        val ok = actions.deleteItem("text", targetId)
                        JSONObject()
                            .put("status", if (ok) "deleted" else "not_found")
                            .put("id", targetId)
                            .put("deletedText", oldTxt)
                            .put("x", tx)
                            .put("y", ty)
                            .toString()
                    } else if (colorRaw.isBlank() && fontSizeArg <= 0f && fontName == "sans") {
                        val ok = actions.editTextItem(targetId, newText)
                        JSONObject()
                            .put("status", if (ok) "replaced" else "not_found")
                            .put("id", targetId)
                            .put("oldText", oldTxt)
                            .put("newText", newText)
                            .put("x", tx)
                            .put("y", ty)
                            .toString()
                    } else {
                        actions.deleteItem("text", targetId)
                        val finalSize = if (fontSizeArg > 0f) fontSizeArg.coerceIn(10f, 64f) else origSize.coerceIn(10f, 64f)
                        val darkBg = ctxJson.optBoolean("is_dark_background", false)
                        val finalColor = if (colorRaw.isNotBlank()) parseColor(colorRaw) else if (darkBg) Color.White else Color(0xFF0F172A)
                        actions.drawText(newText, Offset(tx, ty), finalColor, finalSize, false, null, fontName)
                        JSONObject()
                            .put("status", "replaced_styled")
                            .put("id", targetId)
                            .put("oldText", oldTxt)
                            .put("newText", newText)
                            .put("x", tx)
                            .put("y", ty)
                            .toString()
                    }
                }
            }
            "translate_board_region" -> {
                val translated = cleanBoardText(args.optString("translatedText", ""))
                val itemId = args.optLong("itemId", -1L)
                if (itemId > 0L && actions.editTextItem(itemId, translated)) {
                    okJson("translated_item", translated)
                } else {
                    val boardW = activeMetrics.widthPx.coerceAtLeast(1080f)
                    val boardH = activeMetrics.heightPx.coerceAtLeast(640f)
                    val px = args.optDouble("normX", 0.15).toFloat().coerceIn(0.02f, 0.90f) * boardW
                    val py = args.optDouble("normY", 0.22).toFloat().coerceIn(0.04f, 0.84f) * boardH
                    val fontSize = args.optDouble("fontSizeSp", 18.0).toFloat().coerceIn(12f, 44f)
                    val fgColor = parseColor(args.optString("colorHex", "black"))
                    val bgRaw = args.optString("bgColorHex", "").trim()
                    val bgColor = if (bgRaw.isNotBlank()) parseColor(bgRaw) else null
                    val fontName = args.optString("font", "modern_clean")
                    actions.drawText(translated, Offset(px, py), fgColor, fontSize, false, bgColor, fontName)
                    okJson("translated", translated)
                }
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
                if (q.isNotBlank()) {
                    val qp = placeFlowBlock(args, "Q: $q", 20f)
                    actions.drawText("Q: $q", qp, Color(0xFF2563EB), 20f, true)
                }
                steps.forEachIndexed { idx, s ->
                    val line = "Step ${idx + 1}: $s"
                    val sp = placeFlowBlock(JSONObject(), line, 17f)
                    actions.drawText(line, sp, Color(0xFF0F172A), 17f, false)
                }
                if (ans.isNotBlank()) {
                    val ap = placeFlowBlock(JSONObject(), "Ans: $ans", 19f)
                    actions.drawText("Ans: $ans", ap, Color(0xFF16A34A), 19f, true, Color(0xFFDCFCE7))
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
                val freeC = findFreeDiagramCenter(cx, cy, 180f * activeMetrics.diagramScale, 160f * activeMetrics.diagramScale)
                val msg = AiDiagramEngine.drawTriangleSSS(
                    actions,
                    args.optDouble("aCm", 5.0).toFloat(),
                    args.optDouble("bCm", 6.0).toFloat(),
                    args.optDouble("cCm", 7.0).toFloat(),
                    args.optString("unit", "cm"),
                    freeC.x, freeC.y
                )
                okJson("triangle", msg)
            }
            "draw_right_triangle" -> {
                val freeC = findFreeDiagramCenter(cx, cy, 170f * activeMetrics.diagramScale, 160f * activeMetrics.diagramScale)
                AiDiagramEngine.drawRightTriangle(
                    actions,
                    args.optDouble("baseCm", 4.0).toFloat(),
                    args.optDouble("heightCm", 3.0).toFloat(),
                    args.optString("unit", "cm"),
                    freeC.x, freeC.y
                )
                okJson("right_triangle", "drawn")
            }
            "draw_circle_radius" -> {
                val freeC = findFreeDiagramCenter(cx, cy, 170f * activeMetrics.diagramScale, 170f * activeMetrics.diagramScale)
                AiDiagramEngine.drawCircleRadius(
                    actions,
                    args.optDouble("radiusCm", 4.0).toFloat(),
                    args.optString("unit", "cm"),
                    args.optBoolean("showDiameter", false),
                    freeC.x, freeC.y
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
            "draw_3d_object" -> {
                val kind = args.optString("kind", "cube")
                val sizePx = args.optDouble("sizePx", 260.0).toFloat().coerceIn(120f, 460f)
                val yaw = args.optDouble("yawDeg", 32.0).toFloat()
                val pitch = args.optDouble("pitchDeg", 22.0).toFloat()
                val col = parseColor(args.optString("color", "blue"))
                val lbl = args.optString("label", "")
                val prefX = if (args.has("cx")) cx else 640f
                val prefY = if (args.has("cy")) cy else 340f
                val freeC = findFreeDiagramCenter(prefX, prefY, sizePx * 0.48f, sizePx * 0.48f)
                val msg = Ai3DEngine.draw3DObject(actions, kind, freeC.x, freeC.y, sizePx, yaw, pitch, col, lbl)
                okJson("3d_object", msg)
            }
            "draw_3d_surface" -> {
                val expr = args.optString("expression", "sin(x)*cos(y)")
                val sizePx = args.optDouble("sizePx", 280.0).toFloat().coerceIn(140f, 460f)
                val yaw = args.optDouble("yawDeg", 36.0).toFloat()
                val pitch = args.optDouble("pitchDeg", 26.0).toFloat()
                val freeC = findFreeDiagramCenter(cx, cy, sizePx * 0.48f, sizePx * 0.48f)
                Ai3DEngine.draw3DSurface(actions, expr, freeC.x, freeC.y, sizePx, yaw, pitch)
                okJson("3d_surface", expr)
            }
            "draw_3d_mesh" -> {
                val verts = args.optString("vertices", "")
                val edges = args.optString("edges", "")
                val sizePx = args.optDouble("sizePx", 240.0).toFloat().coerceIn(120f, 460f)
                val yaw = args.optDouble("yawDeg", 30.0).toFloat()
                val pitch = args.optDouble("pitchDeg", 20.0).toFloat()
                val col = parseColor(args.optString("color", "blue"))
                val lbl = args.optString("label", "")
                val freeC = findFreeDiagramCenter(cx, cy, sizePx * 0.46f, sizePx * 0.46f)
                val ok = Ai3DEngine.drawCustom3DMesh(actions, verts, edges, freeC.x, freeC.y, sizePx, yaw, pitch, col, lbl)
                if (ok) okJson("3d_mesh", "rendered") else """{"status":"invalid_mesh"}"""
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
            "search_blueprints" -> {
                val q = args.optString("query", "")
                val cat = args.optString("category", "")
                val matches = AiBlueprintEngine.search(q, cat, 12)
                val arr = JSONArray()
                matches.forEach { m -> arr.put(JSONObject().put("id", m.id).put("name", m.name).put("category", m.category)) }
                JSONObject().put("total_available", AiBlueprintEngine.count()).put("matches", arr).toString()
            }
            "draw_blueprint" -> {
                val bpName = args.optString("name", "").ifBlank { args.optString("query", "Apple") }
                val m = activeMetrics
                val d = m.density.coerceIn(1f, 4f)
                val maxAllowedPx = minOf(m.safeWidth * 0.48f, m.safeHeight * 0.78f).coerceAtLeast(180f)
                val sizePx = args.optDouble("sizePx", (maxAllowedPx * 0.88f).toDouble()).toFloat().coerceIn(160f, maxAllowedPx)
                val showLabels = args.optBoolean("showLabels", true)
                val prefX = if (args.has("x")) args.optDouble("x", cx.toDouble()).toFloat() else cx
                val prefY = if (args.has("y")) args.optDouble("y", cy.toDouble()).toFloat() else cy
                val freeC = findFreeDiagramCenter(prefX, prefY, sizePx * 0.50f, sizePx * 0.50f)
                val dpSize = (sizePx / d).coerceIn(120f, 340f)
                val imgPx = dpSize * d
                val renderedName = actions.insertBlueprintImage(
                    name = bpName,
                    x = (freeC.x - imgPx * 0.5f).coerceIn(m.safeLeft, (m.safeRight - imgPx).coerceAtLeast(m.safeLeft)),
                    y = (freeC.y - imgPx * 0.5f).coerceIn(m.safeTop, (m.safeBottom - imgPx).coerceAtLeast(m.safeTop)),
                    sizeDp = dpSize,
                    showLabels = showLabels
                )
                if (renderedName != null) {
                    JSONObject().put("status", "drawn").put("blueprint", renderedName).put("style", "3d_shaded_color").toString()
                } else {
                    val drawn = AiBlueprintEngine.drawBlueprint(actions, bpName, freeC.x, freeC.y, sizePx, showLabels)
                    if (drawn != null) {
                        JSONObject().put("status", "drawn").put("blueprint", drawn.name).put("category", drawn.category).toString()
                    } else {
                        JSONObject().put("status", "not_found").put("hint", "Try search_blueprints with a broader keyword").toString()
                    }
                }
            }
            "draw_food_chain" -> {
                val items = args.optString("items", "Grass,Grasshopper,Frog,Snake,Eagle").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                AiDiagramEngine.drawFoodChain(actions, items, cx, cy)
                okJson("food_chain", "drawn")
            }

            // === 6. GENERAL SHAPES, TABLES, MIND MAPS & ANNOTATIONS ===
            "draw_inside_shape" -> {
                val targetId = args.optLong("targetStrokeId", -1L)
                val sName = args.optString("shape", "TRIANGLE").uppercase()
                val textInside = cleanBoardText(args.optString("text", "").trim())
                val colName = args.optString("color", "cyan")
                val color = parseColor(colName)
                val rainbow = isRainbowColor(colName)
                val marginPx = args.optDouble("marginPx", 18.0).toFloat().coerceIn(8f, 60f)

                val ptsJsonStr = actions.getStrokePointsJson(targetId)
                val ptsArr = runCatching { JSONArray(ptsJsonStr) }.getOrNull() ?: JSONArray()
                val outerPts = mutableListOf<Offset>()
                for (i in 0 until ptsArr.length()) {
                    val pair = ptsArr.optJSONArray(i) ?: continue
                    outerPts.add(Offset(pair.optDouble(0).toFloat(), pair.optDouble(1).toFloat()))
                }
                if (outerPts.size < 3) {
                    val kind = runCatching { ShapeKind.valueOf(sName) }.getOrDefault(ShapeKind.TRIANGLE)
                    val pts = ShapeUtils.buildShapePoints(kind, Offset(420f, 180f), Offset(680f, 440f))
                    actions.drawStroke(BoardStroke(System.nanoTime() + indexOffset, pts, color, 4.5f, isGeometric = true, isRainbow = rainbow))
                    okJson("draw_inside_shape_fallback", sName)
                } else {
                    val cx = outerPts.map { it.x }.average().toFloat()
                    val cy = outerPts.map { it.y }.average().toFloat()
                    val outerPolar = outerPts.map { p ->
                        val dx = p.x - cx
                        val dy = p.y - cy
                        kotlin.math.atan2(dy, dx) to kotlin.math.hypot(dx, dy)
                    }
                    val globalMinR = outerPolar.minOf { it.second }

                    fun maxAllowedRAtAngle(angle: Float): Float {
                        var minInCone = Float.MAX_VALUE
                        for ((oa, od) in outerPolar) {
                            var diff = kotlin.math.abs(oa - angle)
                            if (diff > PI.toFloat()) diff = (2f * PI.toFloat()) - diff
                            if (diff <= 0.36f && od < minInCone) {
                                minInCone = od
                            }
                        }
                        val rawR = if (minInCone < Float.MAX_VALUE) minInCone else globalMinR
                        return (rawR - marginPx).coerceAtLeast(16f)
                    }

                    if (textInside.isNotEmpty()) {
                        val safeSp = (globalMinR * 0.24f).coerceIn(14f, 34f)
                        actions.drawText(textInside, Offset(cx - globalMinR * 0.42f, cy - safeSp * 0.7f), color, safeSp, true)
                        okJson("inside_text", textInside)
                    } else {
                        val kind = runCatching { ShapeKind.valueOf(sName) }.getOrDefault(ShapeKind.TRIANGLE)
                        var testR = (outerPolar.maxOf { it.second } - marginPx).coerceAtLeast(24f)
                        var bestPts = ShapeUtils.buildShapePoints(kind, Offset(cx - testR, cy - testR), Offset(cx + testR, cy + testR))
                        for (attempt in 0 until 22) {
                            val cand = ShapeUtils.buildShapePoints(kind, Offset(cx - testR, cy - testR), Offset(cx + testR, cy + testR))
                            val fits = cand.all { pt ->
                                val dx = pt.x - cx
                                val dy = pt.y - cy
                                val d = kotlin.math.hypot(dx, dy)
                                val a = kotlin.math.atan2(dy, dx)
                                d <= maxAllowedRAtAngle(a)
                            }
                            if (fits) {
                                bestPts = cand
                                break
                            }
                            testR = (testR * 0.92f).coerceAtLeast(20f)
                            bestPts = cand
                        }
                        actions.drawStroke(BoardStroke(System.nanoTime() + indexOffset, bestPts, color, 4.5f, isGeometric = true, isRainbow = rainbow))
                        JSONObject()
                            .put("status", "ok")
                            .put("shape", sName)
                            .put("cx", cx.toInt())
                            .put("cy", cy.toInt())
                            .put("fittedRadius", testR.toInt())
                            .toString()
                    }
                }
            }
            "add_shape", "draw_shape" -> {
                val sName = args.optString("shape", "RECTANGLE").uppercase()
                val kind = runCatching { ShapeKind.valueOf(sName) }.getOrDefault(ShapeKind.RECTANGLE)
                val sx = args.optDouble("startX", 420.0).toFloat()
                val sy = args.optDouble("startY", 180.0).toFloat()
                val ex = args.optDouble("endX", 740.0).toFloat()
                val ey = args.optDouble("endY", 440.0).toFloat()
                val colName = args.optString("color", "blue")
                val color = parseColor(colName)
                val rainbow = isRainbowColor(colName)
                val dashed = args.optBoolean("dashed", false)
                val pts = ShapeUtils.buildShapePoints(kind, Offset(sx, sy), Offset(ex, ey))
                actions.drawStroke(BoardStroke(System.nanoTime() + indexOffset, pts, color, 4.5f, dashed = dashed, isGeometric = true, isRainbow = rainbow))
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
                    val colName = args.optString("color", "blue")
                    val rainbow = isRainbowColor(colName)
                    actions.drawStroke(BoardStroke(System.nanoTime(), pts, parseColor(colName), args.optDouble("width", 4.0).toFloat(), isRainbow = rainbow))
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
                }.take(8)
                val rootC = Offset(620f, 320f)
                val nodeColors = listOf(
                    Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFF22C55E), Color(0xFFEC4899),
                    Color(0xFFA855F7), Color(0xFF06B6D4), Color(0xFFF97316), Color(0xFF84CC16)
                )
                val bgColors = listOf(
                    Color(0xFFDBEAFE), Color(0xFFFEF3C7), Color(0xFFDCFCE7), Color(0xFFFCE7F3),
                    Color(0xFFF3E8FF), Color(0xFFCFFAFE), Color(0xFFFFEDD5), Color(0xFFECFCCB)
                )
                actions.drawText(topic, Offset(rootC.x - 75f, rootC.y - 18f), Color(0xFF0F172A), 19f, true, Color(0xFFBAE6FD))
                val n = bList.size.coerceAtLeast(1)
                for (idx in 0 until n) {
                    val angle = -Math.PI / 2.0 + (2.0 * Math.PI * idx / n)
                    val rx = 310f
                    val ry = 195f
                    val tx = rootC.x + (rx * kotlin.math.cos(angle)).toFloat()
                    val ty = rootC.y + (ry * kotlin.math.sin(angle)).toFloat()
                    val ctrl = Offset((rootC.x + tx) / 2f, rootC.y + (ty - rootC.y) * 0.25f)
                    val curvePts = (0..14).map { s ->
                        val t = s / 14f
                        val omt = 1f - t
                        Offset(
                            omt * omt * rootC.x + 2f * omt * t * ctrl.x + t * t * tx,
                            omt * omt * rootC.y + 2f * omt * t * ctrl.y + t * t * ty
                        )
                    }
                    actions.drawStroke(BoardStroke(System.nanoTime() + idx, curvePts, nodeColors[idx % nodeColors.size], 4f))
                    val rawBranch = bList[idx]
                    val mainLabel = rawBranch.substringBefore(":").trim()
                    val subStr = rawBranch.substringAfter(":", "").trim()
                    actions.drawText(mainLabel, Offset(tx - 55f, ty - 14f), Color(0xFF0F172A), 14.5f, true, bgColors[idx % bgColors.size])
                    if (subStr.isNotEmpty()) {
                        val subs = subStr.split("|").map { it.trim() }.filter { it.isNotEmpty() }.take(2)
                        subs.forEachIndexed { sIdx, sub ->
                            val sx = tx + (if (tx >= rootC.x) 115f else -145f)
                            val sy = ty - 20f + sIdx * 34f
                            actions.drawStroke(BoardStroke(System.nanoTime() + 100 + idx * 4 + sIdx, listOf(Offset(tx, ty), Offset(sx, sy)), nodeColors[idx % nodeColors.size], 2.5f))
                            actions.drawText(sub, Offset(sx - 20f, sy - 10f), Color(0xFF0F172A), 12f, false, Color(0xFFF8FAFC))
                        }
                    }
                }
                okJson("mind_map", "$topic (${n} branches)")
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
            "set_pen_color", "change_pen_color" -> {
                val colName = args.optString("color", "white")
                if (isRainbowColor(colName)) {
                    actions.setRainbowPen(true)
                } else {
                    actions.setRainbowPen(false)
                    actions.changePenColor(parseColor(colName))
                }
                okJson("color", colName)
            }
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
                val rawOrig = args.optString("background", args.optString("color", "BLACK")).trim()
                val raw = rawOrig.uppercase()
                val customColor = resolveHexOrNamedColorInt(rawOrig)
                if (customColor != null && raw !in listOf("WHITE", "LIGHT_GRID", "MATH_GRID", "GRAPH_PAPER", "DOTTED", "RULED", "MUSIC_SHEET", "ISOMETRIC", "DARK_SLATE", "BLACKBOARD")) {
                    actions.changeBackgroundColor(BoardBackground.WHITE, customColor)
                    okJson("background_hex", String.format("#%08X", customColor))
                } else {
                    val bg = when {
                        raw in listOf("DARK", "DARK_MODE", "DARK_SLATE", "NIGHT", "SLATE") -> BoardBackground.DARK_SLATE
                        raw in listOf("BLACKBOARD", "CHALK", "CHALKBOARD") -> BoardBackground.BLACKBOARD
                        raw in listOf("GRID", "LIGHT_GRID") -> BoardBackground.LIGHT_GRID
                        raw in listOf("MATH", "MATH_GRID") -> BoardBackground.MATH_GRID
                        raw in listOf("GRAPH", "GRAPH_PAPER") -> BoardBackground.GRAPH_PAPER
                        raw in listOf("DOT", "DOTS", "DOTTED", "DOTTED_PAPER") -> BoardBackground.DOTTED
                        raw in listOf("RULED", "LINED", "NOTEBOOK", "LINES") -> BoardBackground.RULED
                        raw in listOf("MUSIC", "MUSIC_SHEET") -> BoardBackground.MUSIC_SHEET
                        raw in listOf("ISO", "ISOMETRIC") -> BoardBackground.ISOMETRIC
                        else -> runCatching { BoardBackground.valueOf(raw) }.getOrDefault(BoardBackground.WHITE)
                    }
                    actions.changeBackground(bg)
                    okJson("background", bg.name)
                }
            }

            // === 9. PAGE, VIEWPORT & EXPORT ===
            "list_pages" -> actions.listPagesJson()
            "create_page" -> { val id = actions.createPage(args.optString("title", "Page")); okJson("page_id", id.toString()) }
            "switch_page", "open_page" -> { val ok = actions.switchPage(args.optInt("pageNumber", 1)); "{\"status\":\"${if (ok) "ok" else "out_of_range"}\"}" }
            "rename_page" -> { actions.renamePage(args.optString("title", "Page")); okJson("renamed", "true") }
            "delete_page" -> {
                val pgNum = if (args.has("pageNumber")) args.optInt("pageNumber", -1).takeIf { it > 0 } else null
                val ok = actions.deletePageNumber(pgNum)
                "{\"status\":\"${if (ok) "ok" else "cannot_delete"}\"}"
            }
            "search_science_images" -> actions.searchScienceImages(args.optString("query", "cell"), args.optString("subject", "").takeIf { it.isNotBlank() })
            "insert_science_image" -> {
                val q = args.optString("query", "Plant Cell")
                val m = actions.getBoardMetrics()
                val d = m.density.coerceIn(1f, 4f)
                val maxDp = (minOf(m.safeWidth * 0.48f, m.safeHeight * 0.78f) / d).coerceIn(120f, 340f)
                val sz = args.optDouble("sizeDp", maxDp.toDouble()).toFloat().coerceIn(120f, maxDp)
                val szPx = sz * d
                val prefX = if (args.has("x")) args.optDouble("x", (m.widthPx * 0.72f).toDouble()).toFloat() + szPx * 0.5f else m.widthPx * 0.72f
                val prefY = if (args.has("y")) args.optDouble("y", (m.safeTop + m.safeHeight * 0.45f).toDouble()).toFloat() + szPx * 0.5f else (m.safeTop + m.safeHeight * 0.45f)
                val freeC = findFreeDiagramCenter(prefX, prefY, szPx * 0.5f, szPx * 0.5f)
                val ix = (freeC.x - szPx * 0.5f).coerceIn(m.safeLeft, (m.safeRight - szPx).coerceAtLeast(m.safeLeft))
                val iy = (freeC.y - szPx * 0.5f).coerceIn(m.safeTop, (m.safeBottom - szPx).coerceAtLeast(m.safeTop))
                val inserted = actions.insertScienceImage(q, ix, iy, sz)
                if (inserted != null) okJson("inserted_science_image", inserted) else "{\"status\":\"not_found\"}"
            }
            "zoom_canvas" -> { actions.setZoomPan(args.optDouble("zoom", 1.0).toFloat().coerceIn(0.5f, 3f), Offset.Zero); okJson("zoomed", "true") }
            "reset_viewport" -> { actions.setZoomPan(1f, Offset.Zero); okJson("reset", "true") }
            "toggle_split_mode" -> { actions.toggleSplitMode(args.optBoolean("enabled", true)); okJson("split", "toggled") }
            "create_qa_ppt" -> {
                val topic = cleanBoardText(args.optString("topic", "Questions & Answers"))
                val modeRaw = args.optString("mode", "questions").trim().lowercase()
                val isTranslationOrGrammar = modeRaw.contains("translat") || modeRaw.contains("grammar")
                val qTplId = if (isTranslationOrGrammar) "tpl_16_translation_questions" else "tpl_18_qa_questions"
                val aTplId = if (isTranslationOrGrammar) "tpl_17_translation_answers" else "tpl_19_qa_answers"
                val prefFont = args.optString("font", "").trim().takeIf { it.isNotEmpty() }
                val autoExport = args.optBoolean("autoExportPptx", false)
                val itemsArr = runCatching {
                    args.optJSONArray("itemsJson") ?: JSONArray(args.optString("itemsJson", "[]"))
                }.getOrDefault(JSONArray())

                if (itemsArr.length() == 0) {
                    "{\"status\":\"error\",\"message\":\"itemsJson array is empty\"}"
                } else {
                    val qSpec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById(qTplId)!!
                    val aSpec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById(aTplId)!!
                    val m = actions.getBoardMetrics()
                    val fitRect = com.rocksky.msboard.ppt.ResponsiveSlideViewport.computeFitRect(m.widthPx, m.heightPx, 1280f, 720f)
                    val fitW = fitRect.widthPx
                    val fitH = fitRect.heightPx
                    val fitLeft = fitRect.leftPx
                    val fitTop = fitRect.topPx
                    val baseScale = minOf(fitW / 1280f, fitH / 720f).coerceAtLeast(0.1f)

                    val existingCtx = runCatching { JSONObject(actions.getBoardContextJson()) }.getOrNull()
                    val currentEmpty = existingCtx != null &&
                        (existingCtx.optJSONArray("strokes")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("text_items")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("images")?.length() ?: 0) == 0

                    val pairs = (0 until itemsArr.length()).mapNotNull { idx ->
                        val o = itemsArr.optJSONObject(idx) ?: return@mapNotNull null
                        val q = cleanBoardText(o.optString("question", o.optString("q", ""))).trim()
                        val a = cleanBoardText(o.optString("answer", o.optString("a", ""))).trim()
                        if (q.isEmpty() && a.isEmpty()) null else (q to a)
                    }

                    var slideCount = 0
                    fun renderBatchSlide(spec: com.rocksky.msboard.ppt.PptTemplateSpec, fieldMap: Map<String, String>, pageLabel: String) {
                        if (slideCount == 0 && currentEmpty) {
                            actions.renamePage(pageLabel)
                        } else {
                            actions.createPage(pageLabel)
                        }
                        slideCount++
                        val rawFitted = spec.placeholders.mapNotNull { ph ->
                            val v = fieldMap[ph.id]?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                            val isNumBadge = ph.id.startsWith("q_num_") || ph.id.startsWith("ans_num_")
                            val f = if (isNumBadge) "geometric" else prefFont
                            com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitTextToPlaceholder(v, ph, fitW, fitH, m.density, f)
                        }
                        val (validated, _) = com.rocksky.msboard.ppt.SmartPlaceholderEngine.validateAndRepairSlide(rawFitted, fitW, fitH, m.density)
                        val payload = com.rocksky.msboard.model.TemplateSlidePayload(
                            templateId = spec.id,
                            fields = validated.associate { it.placeholder.id to it.fittedText },
                            fittedFontPt = validated.associate { it.placeholder.id to it.fontSizePt }
                        )
                        actions.applyPptTemplateBackground(spec.id, payload)
                        for (item in validated) {
                            val ph = item.placeholder
                            actions.addTextDirect(
                                text = item.fittedText,
                                position = Offset(fitLeft + item.xPx, fitTop + item.yPx),
                                color = parseColor(ph.colorHex),
                                fontSizeSp = item.fontSizeSp,
                                bold = ph.isBold,
                                bgColor = null,
                                fontStyleName = item.fontStyleName,
                                maxWidthPx = item.wPx,
                                maxHeightPx = item.hPx,
                                textAlign = if (ph.align == com.rocksky.msboard.ppt.PlaceholderAlign.CENTER) "center" else "left",
                                slideNormX = item.xPx / fitW,
                                slideNormY = item.yPx / fitH,
                                slideNormW = item.wPx / fitW,
                                slideNormH = item.hPx / fitH,
                                slideBaseScale = baseScale,
                                placeholderId = ph.id
                            )
                        }
                        actions.lockCurrentPage(true)
                    }

                    val batches = pairs.chunked(5)
                    batches.forEachIndexed { batchIdx, chunk ->
                        val qFields = mutableMapOf<String, String>()
                        val aFields = mutableMapOf<String, String>()
                        chunk.forEachIndexed { rowIdx, (qTxt, aTxt) ->
                            val rowNum = rowIdx + 1
                            val globalNum = batchIdx * 5 + rowNum
                            qFields["q_num_$rowNum"] = "$globalNum"
                            qFields["q_$rowNum"] = qTxt
                            aFields["ans_num_$rowNum"] = "$globalNum"
                            aFields["ans_$rowNum"] = aTxt
                        }
                        val qTitle = if (isTranslationOrGrammar) "Translation ${batchIdx + 1}" else "Questions ${batchIdx + 1}"
                        val aTitle = if (isTranslationOrGrammar) "Translation Answer ${batchIdx + 1}" else "Answer ${batchIdx + 1}"
                        renderBatchSlide(qSpec, qFields, qTitle)
                        renderBatchSlide(aSpec, aFields, aTitle)
                    }

                    actions.flushBoardAnimations()
                    actions.switchPage(1)
                    val exportMsg = if (autoExport) actions.exportPresentation() else "not_exported"
                    JSONObject()
                        .put("status", "created")
                        .put("topic", topic)
                        .put("mode", if (isTranslationOrGrammar) "translation_grammar" else "dark_blue_qa")
                        .put("totalItems", pairs.size)
                        .put("totalSlides", slideCount)
                        .put("pptxExport", exportMsg)
                        .toString()
                }
            }
            "create_quiz_ppt" -> {
                val topic = cleanBoardText(args.optString("topic", "Classroom Quiz"))
                val includeAnswerKey = args.optBoolean("includeAnswerKey", false)
                val autoExport = args.optBoolean("autoExportPptx", false)
                val qArr = runCatching {
                    val raw = args.optJSONArray("questionsJson")
                    raw ?: JSONArray(args.optString("questionsJson", "[]"))
                }.getOrDefault(JSONArray())

                if (qArr.length() == 0) {
                    "{\"status\":\"error\",\"message\":\"questionsJson array is empty\"}"
                } else {
                    val m = actions.getBoardMetrics()
                    val fitRect = com.rocksky.msboard.ppt.ResponsiveSlideViewport.computeFitRect(m.widthPx, m.heightPx, 1280f, 720f)
                    val fitW = fitRect.widthPx
                    val fitH = fitRect.heightPx
                    val fitLeft = fitRect.leftPx
                    val fitTop = fitRect.topPx

                    fun wrapLine(raw: String, maxChars: Int): String {
                        val words = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                        val lines = mutableListOf<String>()
                        var cur = StringBuilder()
                        for (w in words) {
                            if (cur.isEmpty()) {
                                cur.append(w)
                            } else if (cur.length + 1 + w.length <= maxChars) {
                                cur.append(" ").append(w)
                            } else {
                                lines.add(cur.toString())
                                cur = StringBuilder(w)
                            }
                        }
                        if (cur.isNotEmpty()) lines.add(cur.toString())
                        return lines.joinToString("\n")
                    }

                    fun cleanOptText(raw: String): String {
                        return cleanBoardText(raw).replace(Regex("^[A-Da-d][).:\\-]\\s+"), "").trim()
                    }

                    val existingCtx = runCatching { JSONObject(actions.getBoardContextJson()) }.getOrNull()
                    val currentEmpty = existingCtx != null &&
                        (existingCtx.optJSONArray("strokes")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("text_items")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("images")?.length() ?: 0) == 0

                    val answers = mutableListOf<String>()
                    val totalQ = qArr.length()

                    fun resolveCorrectLetter(rawAns: String, a: String, b: String, c: String, d: String): String {
                        val up = rawAns.trim().uppercase()
                        val m = Regex("""\b([ABCD])\b""").find(up)
                        if (m != null) return m.groupValues[1]
                        if (up.startsWith("A)") || up.startsWith("A.") || up.startsWith("OPTION A")) return "A"
                        if (up.startsWith("B)") || up.startsWith("B.") || up.startsWith("OPTION B")) return "B"
                        if (up.startsWith("C)") || up.startsWith("C.") || up.startsWith("OPTION C")) return "C"
                        if (up.startsWith("D)") || up.startsWith("D.") || up.startsWith("OPTION D")) return "D"
                        val low = rawAns.trim().lowercase()
                        return when {
                            low.isNotEmpty() && a.lowercase().contains(low) -> "A"
                            low.isNotEmpty() && b.lowercase().contains(low) -> "B"
                            low.isNotEmpty() && c.lowercase().contains(low) -> "C"
                            low.isNotEmpty() && d.lowercase().contains(low) -> "D"
                            else -> "A"
                        }
                    }

                    for (i in 0 until totalQ) {
                        val qObj = qArr.optJSONObject(i) ?: continue
                        val qText = cleanBoardText(qObj.optString("question", "Question ${i + 1}"))
                        val optA = cleanOptText(qObj.optString("optA", qObj.optString("a", "Option A")))
                        val optB = cleanOptText(qObj.optString("optB", qObj.optString("b", "Option B")))
                        val optC = cleanOptText(qObj.optString("optC", qObj.optString("c", "Option C")))
                        val optD = cleanOptText(qObj.optString("optD", qObj.optString("d", "Option D")))
                        val ansRaw = qObj.optString("answer", "").trim()
                        val explanation = cleanBoardText(qObj.optString("explanation", "")).trim()
                        val correctLetter = resolveCorrectLetter(ansRaw, optA, optB, optC, optD)
                        answers.add("${i + 1}. $correctLetter")

                        val qSizeSp = when {
                            qText.length > 160 -> 15.5f
                            qText.length > 95 -> 18.0f
                            else -> 21.0f
                        }
                        val qWrapped = wrapLine(qText, if (qSizeSp <= 16f) 66 else 54)
                        val qLines = qWrapped.lines().size
                        val qNormY = (if (qLines >= 3) 0.255f else if (qLines == 2) 0.290f else 0.325f)
                        val qY = fitTop + fitH * qNormY
                        val qX = fitLeft + fitW * 0.088f
                        val baseSc = minOf(fitW / 1280f, fitH / 720f).coerceAtLeast(0.1f)

                        fun populateQuizTexts(revealLetter: String?) {
                            actions.addTextDirect(
                                qWrapped, Offset(qX, qY), Color(0xFF0F172A), qSizeSp, true, null, "baloo",
                                maxWidthPx = fitW * 0.82f,
                                slideNormX = 0.088f, slideNormY = qNormY, slideNormW = 0.82f, slideBaseScale = baseSc,
                                placeholderId = "question"
                            )
                            fun drawOpt(optTxt: String, normX: Float, normY: Float, phId: String, optLetter: String) {
                                val sp = when {
                                    optTxt.length > 40 -> 12.2f
                                    optTxt.length > 24 -> 14.2f
                                    else -> 16.0f
                                }
                                val wrapped = wrapLine(optTxt, if (sp <= 13f) 28 else 22)
                                val isCorrectOpt = revealLetter == optLetter
                                val txtCol = if (isCorrectOpt) Color(0xFF065F46) else Color(0xFF0F172A)
                                val optFont = if (Regex("[\u0900-\u097F]").containsMatchIn(optTxt)) "hindi_sans" else "danbury_caps"
                                actions.addTextDirect(
                                    wrapped, Offset(fitLeft + fitW * normX, fitTop + fitH * normY), txtCol, sp, isCorrectOpt, null, optFont,
                                    maxWidthPx = fitW * 0.275f,
                                    slideNormX = normX, slideNormY = normY, slideNormW = 0.275f, slideBaseScale = baseSc,
                                    placeholderId = phId
                                )
                            }
                            drawOpt(optA, 0.152f, 0.590f, "opt_a", "A")
                            drawOpt(optB, 0.608f, 0.590f, "opt_b", "B")
                            drawOpt(optC, 0.152f, 0.732f, "opt_c", "C")
                            drawOpt(optD, 0.608f, 0.732f, "opt_d", "D")
                        }

                        // Slide 1: Question Slide (no answer revealed)
                        if (i == 0 && currentEmpty) {
                            actions.renamePage("Quiz ${i + 1}")
                        } else {
                            actions.createPage("Quiz ${i + 1}")
                        }
                        val qPayload = com.rocksky.msboard.model.QuizSlidePayload(qText, optA, optB, optC, optD, correctOption = null)
                        actions.applyQuizTemplateBackground(qPayload)
                        populateQuizTexts(revealLetter = null)

                        // Slide 2: Exact Duplicate Answer-Reveal Slide (Green Glass + Tick on correctOption)
                        actions.createPage("Quiz ${i + 1} • Answer")
                        val ansPayload = com.rocksky.msboard.model.QuizSlidePayload(qText, optA, optB, optC, optD, correctOption = correctLetter)
                        actions.applyQuizTemplateBackground(ansPayload)
                        populateQuizTexts(revealLetter = correctLetter)

                    }

                    if (includeAnswerKey && answers.isNotEmpty()) {
                        actions.createPage("Answer Key")
                        actions.changeBackgroundColor(BoardBackground.WHITE, 0xFFF8FAFC.toInt())
                        actions.addTextDirect("$topic - Answer Key", Offset(fitLeft + fitW * 0.08f, fitTop + fitH * 0.10f), Color(0xFF1D4ED8), 24f, true, null, "geometric", maxWidthPx = fitW * 0.84f)
                        val cols = answers.chunked(5)
                        cols.forEachIndexed { colIdx, chunk ->
                            val colX = fitLeft + fitW * (0.08f + colIdx * 0.22f)
                            actions.addTextDirect(chunk.joinToString("\n"), Offset(colX, fitTop + fitH * 0.22f), Color(0xFF0F172A), 17f, false, null, "modern_clean", maxWidthPx = fitW * 0.20f)
                        }
                    }

                    actions.flushBoardAnimations()
                    actions.switchPage(1)
                    val exportMsg = if (autoExport) actions.exportPresentation() else "not_exported"
                    JSONObject()
                        .put("status", "created")
                        .put("topic", topic)
                        .put("questionSlides", totalQ)
                        .put("includeAnswerKey", includeAnswerKey)
                        .put("template", "Quiz Time Blue & White (16:9)")
                        .put("pptxExport", exportMsg)
                        .toString()
                }
            }
            "start_ppt_outline" -> {
                val topic = cleanBoardText(args.optString("topic", "Presentation"))
                val subject = cleanBoardText(args.optString("subject", "General"))
                val className = cleanBoardText(args.optString("className", ""))
                val outArr = runCatching {
                    args.optJSONArray("outlineJson") ?: JSONArray(args.optString("outlineJson", "[]"))
                }.getOrDefault(JSONArray())
                val outline = (0 until outArr.length()).map { idx ->
                    val o = outArr.optJSONObject(idx) ?: JSONObject()
                    com.rocksky.msboard.ppt.PptOutlineSlide(
                        slideNumber = o.optInt("slideNumber", idx + 1),
                        templateId = o.optString("templateId", "tpl_01_topic_intro"),
                        sectionTitle = cleanBoardText(o.optString("sectionTitle", "Slide ${idx + 1}")),
                        keyFocus = cleanBoardText(o.optString("keyFocus", ""))
                    )
                }
                val session = com.rocksky.msboard.ppt.SequentialPptLockEngine.startSession(topic, subject, className, outline)
                JSONObject()
                    .put("status", "outline_locked")
                    .put("activeSlideNumber", session.activeSlideNumber)
                    .put("totalSlides", outline.size)
                    .toString()
            }
            "generate_next_ppt_slide" -> {
                val session = com.rocksky.msboard.ppt.SequentialPptLockEngine.activeSession
                val slideNumber = args.optInt("slideNumber", session?.activeSlideNumber ?: 1)
                if (session != null && !session.canActivateSlide(slideNumber)) {
                    JSONObject()
                        .put("status", "blocked_by_lock")
                        .put("activeSlideNumber", session.activeSlideNumber)
                        .put("requestedSlide", slideNumber)
                        .put("reason", "Complete, validate, and lock Slide ${session.activeSlideNumber} before advancing.")
                        .toString()
                } else {
                    val reqTplId = args.optString("templateId", "tpl_01_topic_intro").trim()
                    val spec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById(reqTplId)
                        ?: com.rocksky.msboard.ppt.PptTemplateRegistry.templates.first()
                    val fieldsObj = runCatching {
                        args.optJSONObject("fieldsJson") ?: JSONObject(args.optString("fieldsJson", "{}"))
                    }.getOrDefault(JSONObject())
                    val fieldMap = mutableMapOf<String, String>()
                    val keys = fieldsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        fieldMap[k] = cleanBoardText(fieldsObj.optString(k, ""))
                    }
                    if (spec.id == "tpl_03_3d_showcase") {
                        fieldMap["model_label"] = "3D"
                    }
                    val diagQuery = args.optString("diagramQuery", "").trim().takeIf { it.isNotEmpty() }
                    val model3dQuery = args.optString("model3dQuery", "").trim().takeIf { it.isNotEmpty() }

                    val existingCtx = runCatching { JSONObject(actions.getBoardContextJson()) }.getOrNull()
                    val currentEmpty = existingCtx != null &&
                        (existingCtx.optJSONArray("strokes")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("text_items")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("images")?.length() ?: 0) == 0
                    if (slideNumber == 1 && currentEmpty) {
                        actions.renamePage("${spec.name} 1")
                    } else {
                        actions.createPage("${spec.name} $slideNumber")
                    }

                    session?.transitionState(slideNumber, com.rocksky.msboard.ppt.SlideGenerationState.GENERATING)
                    val m = actions.getBoardMetrics()
                    val fitRect = com.rocksky.msboard.ppt.ResponsiveSlideViewport.computeFitRect(m.widthPx, m.heightPx, 1280f, 720f)
                    val fitW = fitRect.widthPx
                    val fitH = fitRect.heightPx
                    val fitLeft = fitRect.leftPx
                    val fitTop = fitRect.topPx
                    val rawFitted = spec.placeholders.mapNotNull { ph ->
                        if (ph.type == com.rocksky.msboard.ppt.PlaceholderType.DIAGRAM ||
                            ph.type == com.rocksky.msboard.ppt.PlaceholderType.IMAGE ||
                            ph.type == com.rocksky.msboard.ppt.PlaceholderType.MODEL_3D) return@mapNotNull null
                        val v = resolvePlaceholderField(ph, fieldMap, session?.topic ?: "Topic", diagQuery, model3dQuery)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitTextToPlaceholder(v, ph, fitW, fitH, m.density)
                    }
                    val (validated, report) = com.rocksky.msboard.ppt.SmartPlaceholderEngine.validateAndRepairSlide(rawFitted, fitW, fitH, m.density)
                    val payload = com.rocksky.msboard.model.TemplateSlidePayload(
                        templateId = spec.id,
                        fields = validated.associate { it.placeholder.id to it.fittedText },
                        diagramQuery = diagQuery,
                        model3dName = fieldMap["model_name"] ?: model3dQuery,
                        fittedFontPt = validated.associate { it.placeholder.id to it.fontSizePt }
                    )
                    session?.transitionState(slideNumber, com.rocksky.msboard.ppt.SlideGenerationState.RENDERING)
                    actions.applyPptTemplateBackground(spec.id, payload)
                    val baseScale = minOf(fitW / 1280f, fitH / 720f).coerceAtLeast(0.1f)
                    for (item in validated) {
                        actions.addTextDirect(
                            item.fittedText,
                            Offset(fitLeft + item.xPx, fitTop + item.yPx),
                            parseColor(item.placeholder.colorHex),
                            item.fontSizeSp,
                            item.placeholder.isBold,
                            null,
                            item.fontStyleName,
                            maxWidthPx = item.wPx,
                            maxHeightPx = item.hPx,
                            textAlign = if (item.placeholder.align == com.rocksky.msboard.ppt.PlaceholderAlign.CENTER) "center" else "left",
                            slideNormX = item.xPx / fitW,
                            slideNormY = item.yPx / fitH,
                            slideNormW = item.wPx / fitW,
                            slideNormH = item.hPx / fitH,
                            slideBaseScale = baseScale,
                            placeholderId = item.placeholder.id
                        )
                    }
                    spec.placeholders.forEach { ph ->
                        if (ph.type == com.rocksky.msboard.ppt.PlaceholderType.DIAGRAM || ph.type == com.rocksky.msboard.ppt.PlaceholderType.IMAGE) {
                            val q = diagQuery ?: fieldMap["diagram_name"] ?: session?.topic ?: "diagram"
                            val vbox = com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitVisualBox(ph, fitW, fitH, m.density)
                            val diagFallback = listOfNotNull(
                                q,
                                fieldMap["diagram_name"],
                                session?.topic,
                                fieldMap["kp_1"]?.split(Regex("""\s+"""))?.take(3)?.joinToString(" ")
                            ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                            val qTxt = fieldMap["question_text"] ?: fieldMap["about_topic"] ?: ""
                            if (ph.id == "math_diagram" || com.rocksky.msboard.ppt.MathDiagramRenderer.isMathDiagramQuery(q, qTxt)) {
                                val mathBmp = com.rocksky.msboard.ppt.MathDiagramRenderer.renderDiagramBitmap(q, qTxt)
                                actions.insertBitmapImage(
                                    mathBmp,
                                    fitLeft + vbox.xPx,
                                    fitTop + vbox.yPx,
                                    vbox.squareSizeDp,
                                    locked = true,
                                    slideNormX = ph.xNorm,
                                    slideNormY = ph.yNorm,
                                    slideNormW = ph.wNorm,
                                    slideNormH = ph.hNorm
                                )
                            } else {
                                var placedDiag: String? = null
                                for (dq in diagFallback) {
                                    placedDiag = actions.insertScienceImage(dq, fitLeft + vbox.xPx, fitTop + vbox.yPx, vbox.squareSizeDp)
                                        ?: actions.insertBlueprintImage(dq, fitLeft + vbox.xPx, fitTop + vbox.yPx, vbox.squareSizeDp, true)
                                    if (placedDiag != null) break
                                }
                            }
                        } else if (ph.type == com.rocksky.msboard.ppt.PlaceholderType.MODEL_3D) {
                            val mq = model3dQuery ?: fieldMap["model_name"] ?: session?.topic ?: "atom"
                            val d = m.density.coerceIn(1f, 4f)
                            val sfRes = SketchfabRepository.searchModels(mq).getOrNull()?.firstOrNull()
                            if (sfRes != null) {
                                actions.insertSketchfabModelAt(
                                    sfRes.uid, sfRes.name, sfRes.embedUrl,
                                    fitLeft + fitW * ph.xNorm, fitTop + fitH * ph.yNorm,
                                    ((fitW * ph.wNorm) / d).coerceIn(180f, 520f), ((fitH * ph.hNorm) / d).coerceIn(150f, 420f),
                                    locked = true, slideNormX = ph.xNorm, slideNormY = ph.yNorm, slideNormW = ph.wNorm, slideNormH = ph.hNorm
                                )
                            }
                        }
                    }
                    actions.lockCurrentPage(true)
                    session?.lockAndAdvance(slideNumber, report)
                    val overflowChunks = rawFitted.mapNotNull { it.overflowRemainder?.takeIf { s -> s.isNotBlank() } }
                    if (overflowChunks.isNotEmpty()) {
                        val contSpec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById("tpl_11_blue_glass_wave")
                        if (contSpec != null) {
                            actions.createPage("${spec.name} (Cont.)")
                            val contTitle = "Continued: ${fieldMap["topic_title"] ?: fieldMap["diagram_name"] ?: session?.topic ?: "Notes"}"
                            val contBody = overflowChunks.joinToString("\n\n")
                            val contFitted = listOfNotNull(
                                contSpec.placeholders.getOrNull(0)?.let { com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitTextToPlaceholder(contTitle, it, fitW, fitH, m.density) },
                                contSpec.placeholders.getOrNull(1)?.let { com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitTextToPlaceholder(contBody, it, fitW, fitH, m.density) }
                            )
                            val (contValid, _) = com.rocksky.msboard.ppt.SmartPlaceholderEngine.validateAndRepairSlide(contFitted, fitW, fitH, m.density)
                            val contPayload = com.rocksky.msboard.model.TemplateSlidePayload(
                                templateId = contSpec.id,
                                fields = contValid.associate { it.placeholder.id to it.fittedText },
                                fittedFontPt = contValid.associate { it.placeholder.id to it.fontSizePt }
                            )
                            actions.applyPptTemplateBackground(contSpec.id, contPayload)
                            for (item in contValid) {
                                actions.addTextDirect(
                                    item.fittedText, Offset(fitLeft + item.xPx, fitTop + item.yPx), parseColor(item.placeholder.colorHex),
                                    item.fontSizeSp, item.placeholder.isBold, null, item.fontStyleName,
                                    maxWidthPx = item.wPx, maxHeightPx = item.hPx, textAlign = "left",
                                    slideNormX = item.xPx / fitW, slideNormY = item.yPx / fitH, slideNormW = item.wPx / fitW, slideNormH = item.hPx / fitH,
                                    slideBaseScale = baseScale, placeholderId = item.placeholder.id
                                )
                            }
                            actions.lockCurrentPage(true)
                        }
                    }
                    JSONObject()
                        .put("status", "slide_locked")
                        .put("completedSlide", slideNumber)
                        .put("nextActiveSlide", session?.activeSlideNumber ?: (slideNumber + 1))
                        .put("validationPassed", report.passed)
                        .toString()
                }
            }
            "finalize_and_export_ppt" -> {
                val autoExport = args.optBoolean("autoExportPptx", false)
                val session = com.rocksky.msboard.ppt.SequentialPptLockEngine.activeSession
                actions.switchPage(1)
                val exportMsg = if (autoExport) actions.exportPresentation() else "not_exported"
                val lockedCount = session?.lockedSlides?.size ?: 0
                com.rocksky.msboard.ppt.SequentialPptLockEngine.clearSession()
                JSONObject()
                    .put("status", "finalized")
                    .put("lockedSlides", lockedCount)
                    .put("pptxExport", exportMsg)
                    .toString()
            }
            "create_smart_ppt" -> {
                val topic = cleanBoardText(args.optString("topic", "Presentation"))
                val subject = cleanBoardText(args.optString("subject", "General"))
                val className = cleanBoardText(args.optString("className", ""))
                val autoExport = args.optBoolean("autoExportPptx", false)
                val slidesArr = runCatching {
                    val raw = args.optJSONArray("slidesJson")
                    raw ?: JSONArray(args.optString("slidesJson", "[]"))
                }.getOrDefault(JSONArray())

                if (slidesArr.length() == 0) {
                    "{\"status\":\"error\",\"message\":\"slidesJson array is empty\"}"
                } else {
                    val m = actions.getBoardMetrics()
                    val fitRect = com.rocksky.msboard.ppt.ResponsiveSlideViewport.computeFitRect(m.widthPx, m.heightPx, 1280f, 720f)
                    val fitW = fitRect.widthPx
                    val fitH = fitRect.heightPx
                    val fitLeft = fitRect.leftPx
                    val fitTop = fitRect.topPx

                    val existingCtx = runCatching { JSONObject(actions.getBoardContextJson()) }.getOrNull()
                    val currentEmpty = existingCtx != null &&
                        (existingCtx.optJSONArray("strokes")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("text_items")?.length() ?: 0) == 0 &&
                        (existingCtx.optJSONArray("images")?.length() ?: 0) == 0

                    val outlineList = (0 until slidesArr.length()).mapNotNull { idx ->
                        val o = slidesArr.optJSONObject(idx) ?: return@mapNotNull null
                        com.rocksky.msboard.ppt.PptOutlineSlide(
                            slideNumber = idx + 1,
                            templateId = o.optString("templateId", "tpl_01_topic_intro"),
                            sectionTitle = o.optString("sectionTitle", topic),
                            keyFocus = o.optString("keyFocus", "")
                        )
                    }
                    val deckSession = com.rocksky.msboard.ppt.SequentialPptLockEngine.startSession(topic, subject, className, outlineList)

                    // Parallel pre-fetch of non-dependent 3D model metadata for <30s target while keeping slide rendering strictly sequential
                    val prefetchedModels = coroutineScope {
                        val queries = mutableSetOf<String>()
                        for (idx in 0 until slidesArr.length()) {
                            val o = slidesArr.optJSONObject(idx) ?: continue
                            o.optString("model3dQuery", "").trim().takeIf { it.isNotEmpty() }?.let { queries.add(it) }
                            o.optString("model3dQuery2", "").trim().takeIf { it.isNotEmpty() }?.let { queries.add(it) }
                        }
                        queries.map { q ->
                            async(Dispatchers.IO) {
                                q to SketchfabRepository.searchModels(q).getOrNull()?.firstOrNull()
                            }
                        }.awaitAll().toMap()
                    }

                    val usedTemplates = mutableListOf<String>()
                    val totalSlides = slidesArr.length()
                    var createdSlideNum = 0

                    for (i in 0 until totalSlides) {
                        val slideNum = i + 1
                        if (!deckSession.canActivateSlide(slideNum)) continue
                        deckSession.transitionState(slideNum, com.rocksky.msboard.ppt.SlideGenerationState.GENERATING)
                        val sObj = slidesArr.optJSONObject(i) ?: continue
                        val reqTplId = sObj.optString("templateId", "tpl_01_topic_intro").trim()
                        val fieldsObj = sObj.optJSONObject("fields") ?: JSONObject()
                        val fieldMap = mutableMapOf<String, String>()
                        val keys = fieldsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            fieldMap[k] = cleanBoardText(fieldsObj.optString(k, ""))
                        }
                        val diagQueryRaw = sObj.optString("diagramQuery", "").trim().takeIf { it.isNotEmpty() }
                        val model3dQuery = sObj.optString("model3dQuery", "").trim().takeIf { it.isNotEmpty() }
                        val combinedSlideText = (listOf(topic, diagQueryRaw ?: "") + fieldMap.values).joinToString(" ")
                        val isMathQuestion = model3dQuery == null &&
                            com.rocksky.msboard.ppt.MathDiagramRenderer.isMathDiagramQuery(combinedSlideText, "") &&
                            listOf("question", "find", "calculate", "gyat", "nikal", "kshetrafal", "paridhi", "area", "circumference", "volume", "perimeter", "solve", "?").any {
                                combinedSlideText.lowercase().contains(it)
                            }
                        val effectiveTplId = if (isMathQuestion && reqTplId in listOf("tpl_01_topic_intro", "tpl_02_key_points", "tpl_04_diagram_kp")) {
                            "tpl_06_math_workspace"
                        } else {
                            reqTplId
                        }
                        val spec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById(effectiveTplId)
                            ?: com.rocksky.msboard.ppt.PptTemplateRegistry.templates.first()
                        usedTemplates.add(spec.name)

                        if (spec.id == "tpl_03_3d_showcase") {
                            fieldMap["model_label"] = "3D"
                            if (fieldMap["model_name"].isNullOrBlank()) {
                                fieldMap["model_name"] = sObj.optString("model3dQuery", topic).ifBlank { topic }
                            }
                        }
                        if (spec.id == "tpl_06_math_workspace" && fieldMap["question_text"].isNullOrBlank()) {
                            val qParts = listOfNotNull(
                                fieldMap["about_topic"]?.takeIf { it.isNotBlank() },
                                fieldMap["question"]?.takeIf { it.isNotBlank() },
                                listOf("kp_1", "kp_2", "kp_3", "kp_4").mapNotNull { fieldMap[it]?.takeIf { s -> s.isNotBlank() } }
                                    .takeIf { it.isNotEmpty() }?.joinToString("\n")
                            )
                            if (qParts.isNotEmpty()) {
                                fieldMap["question_text"] = qParts.joinToString("\n")
                            }
                        }
                        val diagQuery = diagQueryRaw ?: if (spec.id == "tpl_06_math_workspace") {
                            fieldMap["question_text"] ?: fieldMap["about_topic"] ?: topic
                        } else null

                        if (createdSlideNum == 0 && currentEmpty) {
                            actions.renamePage("${spec.name} 1")
                        } else {
                            actions.createPage("${spec.name} ${createdSlideNum + 1}")
                        }
                        createdSlideNum++

                        val rawFitted = mutableListOf<com.rocksky.msboard.ppt.FittedPlaceholderItem>()
                        val overflowChunks = mutableListOf<String>()
                        for (ph in spec.placeholders) {
                            if (ph.type == com.rocksky.msboard.ppt.PlaceholderType.DIAGRAM ||
                                ph.type == com.rocksky.msboard.ppt.PlaceholderType.IMAGE ||
                                ph.type == com.rocksky.msboard.ppt.PlaceholderType.MODEL_3D) continue
                            val rawVal = resolvePlaceholderField(ph, fieldMap, topic, diagQuery, model3dQuery) ?: continue
                            val adjPh = if (spec.id == "tpl_08_comparison" && (ph.id == "left_points" || ph.id == "right_points")) {
                                ph.copy(wNorm = 0.230f)
                            } else ph
                            val slideFont = sObj.optString("font", "").trim().takeIf { it.isNotEmpty() }
                            val prefFont = when {
                                adjPh.type == com.rocksky.msboard.ppt.PlaceholderType.TITLE ||
                                    adjPh.type == com.rocksky.msboard.ppt.PlaceholderType.MODEL_NAME ||
                                    adjPh.type == com.rocksky.msboard.ppt.PlaceholderType.DIAGRAM_NAME ->
                                    sObj.optString("titleFont", "").trim().takeIf { it.isNotEmpty() } ?: slideFont
                                else ->
                                    sObj.optString("bodyFont", "").trim().takeIf { it.isNotEmpty() } ?: slideFont
                            }
                            if (rawVal.isNotBlank()) {
                                val fitted = com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitTextToPlaceholder(rawVal, adjPh, fitW, fitH, m.density, prefFont)
                                rawFitted.add(fitted)
                                if (!fitted.overflowRemainder.isNullOrBlank()) {
                                    overflowChunks.add(fitted.overflowRemainder)
                                }
                            }
                        }

                        deckSession.transitionState(slideNum, com.rocksky.msboard.ppt.SlideGenerationState.VALIDATING)
                        val (validatedItems, valReport) = com.rocksky.msboard.ppt.SmartPlaceholderEngine.validateAndRepairSlide(rawFitted, fitW, fitH, m.density)
                        val fittedMap = validatedItems.associate { it.placeholder.id to it.fittedText }
                        val fittedPtMap = validatedItems.associate { it.placeholder.id to it.fontSizePt }

                        val payload = com.rocksky.msboard.model.TemplateSlidePayload(
                            templateId = spec.id,
                            fields = fittedMap,
                            diagramQuery = diagQuery,
                            model3dName = fieldMap["model_name"] ?: model3dQuery,
                            fittedFontPt = fittedPtMap
                        )
                        deckSession.transitionState(slideNum, com.rocksky.msboard.ppt.SlideGenerationState.RENDERING)
                        actions.applyPptTemplateBackground(spec.id, payload)
                        val baseScale = minOf(fitW / 1280f, fitH / 720f).coerceAtLeast(0.1f)

                        for (item in validatedItems) {
                            val ph = item.placeholder
                            val col = parseColor(ph.colorHex)
                            val alignStr = if (ph.align == com.rocksky.msboard.ppt.PlaceholderAlign.CENTER) "center" else "left"
                            actions.addTextDirect(
                                text = item.fittedText,
                                position = Offset(fitLeft + item.xPx, fitTop + item.yPx),
                                color = col,
                                fontSizeSp = item.fontSizeSp,
                                bold = ph.isBold,
                                bgColor = null,
                                fontStyleName = item.fontStyleName,
                                maxWidthPx = item.wPx,
                                maxHeightPx = item.hPx,
                                textAlign = alignStr,
                                slideNormX = item.xPx / fitW,
                                slideNormY = item.yPx / fitH,
                                slideNormW = item.wPx / fitW,
                                slideNormH = item.hPx / fitH,
                                slideBaseScale = baseScale,
                                placeholderId = ph.id
                            )
                        }

                        if (spec.id == "tpl_08_comparison") {
                            val leftQ = sObj.optString("leftDiagramQuery", "").trim()
                                .ifEmpty { resolvePlaceholderField(spec.placeholders[0], fieldMap, topic, diagQuery, model3dQuery) ?: topic }
                            val rightQ = sObj.optString("rightDiagramQuery", "").trim()
                                .ifEmpty { resolvePlaceholderField(spec.placeholders[2], fieldMap, topic, diagQuery, model3dQuery) ?: topic }
                            val d = m.density.coerceIn(1f, 4f)
                            val cmpSzDp = ((minOf(fitW * 0.145f, fitH * 0.270f)) / d).coerceIn(96f, 220f)
                            val lx = fitLeft + fitW * 0.295f
                            val ly = fitTop + fitH * 0.320f
                            val rx = fitLeft + fitW * 0.795f
                            val ry = fitTop + fitH * 0.320f
                            actions.insertScienceImage(leftQ, lx, ly, cmpSzDp)
                                ?: actions.insertBlueprintImage(leftQ, lx, ly, cmpSzDp, true)
                            actions.insertScienceImage(rightQ, rx, ry, cmpSzDp)
                                ?: actions.insertBlueprintImage(rightQ, rx, ry, cmpSzDp, true)
                        }

                        for (ph in spec.placeholders) {
                            when (ph.type) {
                                com.rocksky.msboard.ppt.PlaceholderType.DIAGRAM,
                                com.rocksky.msboard.ppt.PlaceholderType.IMAGE -> {
                                    val q = diagQuery ?: fieldMap["diagram_name"] ?: topic
                                    val vbox = com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitVisualBox(ph, fitW, fitH, m.density)
                                    val diagFallback = listOfNotNull(
                                        q,
                                        fieldMap["diagram_name"],
                                        topic,
                                        fieldMap["kp_1"]?.split(Regex("""\s+"""))?.take(3)?.joinToString(" ")
                                    ).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
                                    val qTxt = fieldMap["question_text"] ?: fieldMap["about_topic"] ?: ""
                                    if (ph.id == "math_diagram" || com.rocksky.msboard.ppt.MathDiagramRenderer.isMathDiagramQuery(q, qTxt)) {
                                        val mathBmp = com.rocksky.msboard.ppt.MathDiagramRenderer.renderDiagramBitmap(q, qTxt)
                                        actions.insertBitmapImage(
                                            mathBmp,
                                            fitLeft + vbox.xPx,
                                            fitTop + vbox.yPx,
                                            vbox.squareSizeDp,
                                            locked = true,
                                            slideNormX = ph.xNorm,
                                            slideNormY = ph.yNorm,
                                            slideNormW = ph.wNorm,
                                            slideNormH = ph.hNorm
                                        )
                                    } else {
                                        var placedDiag: String? = null
                                        for (dq in diagFallback) {
                                            placedDiag = actions.insertScienceImage(dq, fitLeft + vbox.xPx, fitTop + vbox.yPx, vbox.squareSizeDp)
                                                ?: actions.insertBlueprintImage(dq, fitLeft + vbox.xPx, fitTop + vbox.yPx, vbox.squareSizeDp, true)
                                            if (placedDiag != null) break
                                        }
                                    }
                                }
                                com.rocksky.msboard.ppt.PlaceholderType.MODEL_3D -> {
                                    val mq = if (ph.id == "model_2_viewport") (sObj.optString("model3dQuery2", "").ifBlank { fieldMap["model_2_name"] ?: model3dQuery ?: topic }) else if (ph.id == "model_1_viewport") (fieldMap["model_1_name"] ?: model3dQuery ?: topic) else (model3dQuery ?: fieldMap["model_name"] ?: topic)
                                    val d = m.density.coerceIn(1f, 4f)
                                    val vx = fitLeft + fitW * ph.xNorm
                                    val vy = fitTop + fitH * ph.yNorm
                                    val vwDp = ((fitW * ph.wNorm) / d).coerceIn(180f, 520f)
                                    val vhDp = ((fitH * ph.hNorm) / d).coerceIn(150f, 420f)
                                    val sfRes = prefetchedModels[mq] ?: SketchfabRepository.searchModels(mq).getOrNull()?.firstOrNull()
                                    if (sfRes != null) {
                                        actions.insertSketchfabModelAt(sfRes.uid, sfRes.name, sfRes.embedUrl, vx, vy, vwDp, vhDp, locked = true, slideNormX = ph.xNorm, slideNormY = ph.yNorm, slideNormW = ph.wNorm, slideNormH = ph.hNorm)
                                    } else {
                                        val cx3d = vx + (fitW * ph.wNorm) * 0.5f
                                        val cy3d = vy + (fitH * ph.hNorm) * 0.5f
                                        val sz3d = minOf(fitW * ph.wNorm, fitH * ph.hNorm) * 0.65f
                                        Ai3DEngine.draw3DObject(actions, mq, cx3d, cy3d, sz3d, 32f, 22f, Color(0xFF38BDF8), "")
                                    }
                                }
                                else -> {}
                            }
                        }

                        actions.lockCurrentPage(true)
                        deckSession.lockAndAdvance(slideNum, valReport)

                        // Auto-create continuation slide if any long content overflowed minimum readable font size
                        if (overflowChunks.isNotEmpty()) {
                            val contSpec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById("tpl_11_blue_glass_wave")
                            if (contSpec != null) {
                                actions.createPage("${spec.name} (Cont.)")
                                createdSlideNum++
                                val contTitle = "Continued: ${fieldMap["topic_title"] ?: fieldMap["diagram_name"] ?: topic}"
                                val contBody = overflowChunks.joinToString("\n\n")
                                val contFitted = listOfNotNull(
                                    contSpec.placeholders.getOrNull(0)?.let { com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitTextToPlaceholder(contTitle, it, fitW, fitH, m.density) },
                                    contSpec.placeholders.getOrNull(1)?.let { com.rocksky.msboard.ppt.SmartPlaceholderEngine.fitTextToPlaceholder(contBody, it, fitW, fitH, m.density) }
                                )
                                val (contValid, _) = com.rocksky.msboard.ppt.SmartPlaceholderEngine.validateAndRepairSlide(contFitted, fitW, fitH, m.density)
                                val contPayload = com.rocksky.msboard.model.TemplateSlidePayload(
                                    templateId = contSpec.id,
                                    fields = contValid.associate { it.placeholder.id to it.fittedText },
                                    fittedFontPt = contValid.associate { it.placeholder.id to it.fontSizePt }
                                )
                                actions.applyPptTemplateBackground(contSpec.id, contPayload)
                                for (item in contValid) {
                                    actions.addTextDirect(
                                        item.fittedText, Offset(fitLeft + item.xPx, fitTop + item.yPx), parseColor(item.placeholder.colorHex),
                                        item.fontSizeSp, item.placeholder.isBold, null, item.fontStyleName,
                                        maxWidthPx = item.wPx, maxHeightPx = item.hPx, textAlign = "left",
                                        slideNormX = item.xPx / fitW, slideNormY = item.yPx / fitH, slideNormW = item.wPx / fitW, slideNormH = item.hPx / fitH,
                                        slideBaseScale = baseScale, placeholderId = item.placeholder.id
                                    )
                                }
                                actions.lockCurrentPage(true)
                            }
                        }
                    }

                    actions.flushBoardAnimations()
                    actions.switchPage(1)
                    val exportMsg = if (autoExport) actions.exportPresentation() else "not_exported"
                    JSONObject()
                        .put("status", "created")
                        .put("title", topic)
                        .put("subject", subject)
                        .put("className", className)
                        .put("slideCount", totalSlides)
                        .put("templatesUsed", JSONArray(usedTemplates.distinct()))
                        .put("pptxExport", exportMsg)
                        .toString()
                }
            }
            "create_ppt_deck" -> {
                val topic = cleanBoardText(args.optString("topic", "Presentation"))
                val theme = args.optString("theme", "dark_pro").lowercase()
                val reqTplId = args.optString("templateId", "").trim()
                val tpl = PptTemplateLibrary.resolve(reqTplId, theme, topic)
                val slidesArr = runCatching {
                    val rawArr = args.optJSONArray("slidesJson")
                    rawArr ?: JSONArray(args.optString("slidesJson", "[]"))
                }.getOrDefault(JSONArray())

                if (slidesArr.length() == 0) {
                    "{\"status\":\"error\",\"message\":\"slidesJson array is empty\"}"
                } else {
                    val isDarkTheme = tpl.background != BoardBackground.WHITE
                    val m = actions.getBoardMetrics()
                    val frameW = kotlin.math.min(m.safeWidth, m.safeHeight * (16f / 9f))
                    val frameH = frameW * (9f / 16f)
                    val frameLeft = (m.widthPx - frameW) / 2f
                    val frameRight = frameLeft + frameW
                    val frameTop = m.safeTop + (m.safeHeight - frameH) / 2f
                    val frameBottom = frameTop + frameH

                    var firstPageNum = 1
                    val createdSlides = kotlin.math.min(slidesArr.length(), 15)
                    for (sIdx in 0 until createdSlides) {
                        val sObj = slidesArr.optJSONObject(sIdx) ?: continue
                        val sTitle = cleanBoardText(sObj.optString("title", if (sIdx == 0) topic else "Slide ${sIdx + 1}"))
                        val sSub = cleanBoardText(sObj.optString("subtitle", ""))
                        val sDiagram = sObj.optString("diagram", "").trim()
                        val sCallout = cleanBoardText(sObj.optString("callout", ""))
                        val sFont = sObj.optString("font", "").trim()

                        val pNum = actions.createPage(sTitle.take(28))
                        if (sIdx == 0) firstPageNum = pNum
                        actions.changeBackgroundColor(tpl.background, tpl.customBgColor?.toArgb())

                        val slideBadge = "SLIDE %02d/%02d • %s".format(sIdx + 1, createdSlides, tpl.category.uppercase())
                        actions.drawText(slideBadge, Offset(frameLeft, frameTop), tpl.accentColor, 11.5f, true, tpl.cardBgColor, tpl.badgeFont)

                        val titleTopY = frameTop + 26f * m.density
                        val hdrY = titleTopY + 36f * m.density
                        when (tpl.headerStyle) {
                            "double_rule" -> {
                                actions.drawStroke(BoardStroke(System.nanoTime() + sIdx * 100L + 1L, listOf(Offset(frameLeft, hdrY), Offset(frameRight, hdrY)), tpl.accentColor, 4.0f, isGeometric = true))
                                actions.drawStroke(BoardStroke(System.nanoTime() + sIdx * 100L + 2L, listOf(Offset(frameLeft, hdrY + 6f), Offset(frameRight, hdrY + 6f)), tpl.subtitleColor.copy(alpha = 0.6f), 1.8f, isGeometric = true))
                            }
                            "top_banner" -> {
                                actions.drawStroke(BoardStroke(System.nanoTime() + sIdx * 100L + 1L, listOf(Offset(frameLeft, titleTopY - 6f), Offset(frameRight, titleTopY - 6f)), tpl.accentColor, 5.0f, isGeometric = true))
                                actions.drawStroke(BoardStroke(System.nanoTime() + sIdx * 100L + 2L, listOf(Offset(frameLeft, hdrY), Offset(frameRight, hdrY)), tpl.accentColor.copy(alpha = 0.7f), 2.5f, isGeometric = true))
                            }
                            else -> {
                                actions.drawStroke(BoardStroke(System.nanoTime() + sIdx * 100L + 1L, listOf(Offset(frameLeft, hdrY), Offset(frameRight, hdrY)), tpl.accentColor, 4.2f, isGeometric = true))
                            }
                        }

                        val slideTitleFont = if (sFont.isNotBlank() && sFont != "headline") sFont else tpl.titleFont
                        actions.drawText(sTitle, Offset(frameLeft, titleTopY), tpl.titleColor, tpl.titleSizeSp, true, null, slideTitleFont)

                        val hasDiag = sDiagram.isNotBlank()
                        val textColX = if (hasDiag && tpl.diagramOnLeft) frameLeft + frameW * 0.46f else frameLeft
                        val textColW = if (hasDiag) frameW * 0.48f else frameW * 0.90f

                        var curY = hdrY + 14f * m.density
                        if (sSub.isNotBlank()) {
                            actions.drawText(sSub, Offset(textColX, curY), tpl.subtitleColor, tpl.subtitleSizeSp, true, null, tpl.subtitleFont)
                            curY += 26f * m.density
                        }

                        val bullets = sObj.optJSONArray("bullets")
                        if (bullets != null) {
                            val bCount = bullets.length().coerceAtLeast(1)
                            val fitBodySp = when {
                                bCount >= 6 -> (tpl.bodySizeSp - 2.5f).coerceAtLeast(11.5f)
                                bCount >= 4 -> (tpl.bodySizeSp - 1.5f).coerceAtLeast(12.5f)
                                else -> tpl.bodySizeSp
                            }
                            for (bIdx in 0 until bullets.length()) {
                                val bTxt = cleanBoardText(bullets.optString(bIdx, ""))
                                if (bTxt.isBlank()) continue
                                val line = "• $bTxt"
                                val blkH = estimateBlockHeight(line, fitBodySp, textColW)
                                if (curY + blkH > frameBottom - 50f * m.density) break
                                actions.drawText(line, Offset(textColX, curY), tpl.bodyColor, fitBodySp, false, null, tpl.bodyFont)
                                curY += blkH + 4f * m.density
                            }
                        }

                        if (sCallout.isNotBlank() && curY <= frameBottom - 34f * m.density) {
                            actions.drawText("Key: $sCallout", Offset(textColX, curY + 6f), tpl.titleColor, 14f, true, tpl.cardBgColor, tpl.subtitleFont)
                        }

                        if (hasDiag) {
                            val diagX = if (tpl.diagramOnLeft) frameLeft else frameLeft + frameW * 0.56f
                            val diagY = hdrY + 16f * m.density
                            val diagDp = ((frameW * 0.36f) / m.density).coerceIn(180f, 270f)
                            val sciOk = actions.insertScienceImage(sDiagram, diagX, diagY, diagDp)
                                ?: actions.insertBlueprintImage(sDiagram, diagX, diagY, diagDp, true)
                            if (sciOk == null) {
                                val diagCx = if (tpl.diagramOnLeft) frameLeft + frameW * 0.24f else frameLeft + frameW * 0.76f
                                val diagCy = hdrY + (frameBottom - hdrY) * 0.48f
                                val bp = AiBlueprintEngine.buildBlueprintStrokes(
                                    name = sDiagram,
                                    cx = diagCx,
                                    cy = diagCy,
                                    sizePx = kotlin.math.min(frameW * 0.34f, frameH * 0.54f),
                                    strokeWidth = 3.2f,
                                    isRainbow = false,
                                    colorOverride = if (isDarkTheme) tpl.accentColor else null
                                )
                                bp?.second?.forEach { st -> actions.drawStroke(st) }
                            }
                        }
                    }
                    actions.switchPage(firstPageNum)
                    JSONObject()
                        .put("status", "ok")
                        .put("slides_created", createdSlides)
                        .put("starting_page", firstPageNum)
                        .put("template_id", tpl.id)
                        .put("template_name", tpl.name)
                        .put("category", tpl.category)
                        .toString()
                }
            }
            "export_pptx", "create_presentation" -> { val fName = actions.exportPresentation(); okJson("file", fName) }
            "send_ppt_to_class" -> {
                val title = cleanBoardText(args.optString("title", "")).take(48)
                val cls = args.optString("className", "").trim().takeIf { it.isNotBlank() }
                actions.sendPptToClass(cls, title)
            }

            // === 10. FULL APP FEATURES & CLASSROOM UTILITIES ===
            "start_timer" -> {
                val sec = args.optInt("seconds", 60)
                actions.controlStopwatch("start", sec)
                okJson("timer", "started_${sec}s")
            }
            "control_stopwatch" -> {
                val act = args.optString("action", "start")
                val autoSec = if (args.has("autoStopAfterSec")) args.optInt("autoStopAfterSec", 0).takeIf { it > 0 } else null
                actions.controlStopwatch(act, autoSec)
                okJson("stopwatch", "$act${autoSec?.let { "_${it}s" } ?: ""}")
            }
            "draw_geometry_proof" -> {
                val freeC = findFreeDiagramCenter(cx, cy, 195f, 175f)
                AiDiagramEngine.drawGeometryProofDiagram(
                    actions = actions,
                    figureType = args.optString("figureType", "triangle_altitudes"),
                    title = args.optString("title", "Geometry Figure"),
                    labelsRaw = args.optString("labels", "A,B,C,E,F"),
                    cx = freeC.x,
                    cy = freeC.y
                )
                okJson("geometry_proof", "drawn")
            }
            "open_calculator" -> { actions.openUtilityTool("calculator"); okJson("calculator", "opened") }
            "open_random_picker" -> { actions.openUtilityTool("picker"); okJson("picker", "opened") }
            "open_scoreboard" -> { actions.openUtilityTool("scoreboard"); okJson("scoreboard", "opened") }
            "toggle_spotlight" -> { actions.openUtilityTool("spotlight"); okJson("spotlight", "toggled") }
            "toggle_curtain" -> { actions.openUtilityTool("curtain"); okJson("curtain", "toggled") }
            "open_browser" -> { actions.openUtilityTool("browser"); okJson("browser", "opened") }
            "open_maps" -> { actions.openUtilityTool("maps"); okJson("maps", "opened") }
            "open_games" -> { actions.openUtilityTool("games"); okJson("games", "opened") }
            "launch_quiz_battle" -> {
                val topic = args.optString("topic", "Quiz Battle").ifBlank { "Quiz Battle" }
                val p1 = args.optString("player1Name", "Player 1").trim().ifBlank { "Player 1" }
                val p2 = args.optString("player2Name", "Player 2").trim().ifBlank { "Player 2" }
                val sec = args.optInt("timePerQuestionSec", 30).coerceIn(10, 120)
                val qRaw = args.optString("questionsJson", "[]")
                val qArr = try { JSONArray(qRaw) } catch (_: Exception) { JSONArray() }
                val payload = JSONObject()
                    .put("topic", topic)
                    .put("player1Name", p1)
                    .put("player2Name", p2)
                    .put("timePerQuestionSec", sec)
                    .put("questions", qArr)
                actions.openUtilityTool("quiz_battle", payload.toString())
                JSONObject()
                    .put("status", "launched")
                    .put("topic", topic)
                    .put("player1Name", p1)
                    .put("player2Name", p2)
                    .put("questionCount", qArr.length())
                    .toString()
            }
            "open_dice" -> { actions.openUtilityTool("dice"); okJson("dice", "opened") }
            "toggle_ruler" -> { actions.openUtilityTool("ruler"); okJson("ruler", "toggled") }
            "toggle_protractor" -> { actions.openUtilityTool("protractor"); okJson("protractor", "toggled") }
            "toggle_setsquare" -> { actions.openUtilityTool("setsquare"); okJson("setsquare", "toggled") }
            "toggle_compass" -> { actions.openUtilityTool("compass"); okJson("compass", "toggled") }
            "toggle_plotter" -> { actions.openUtilityTool("plotter"); okJson("plotter", "toggled") }
            "insert_periodic_elements", "insert_periodic_element" -> {
                val q = args.optString("elements", args.optString("query", "H"))
                val x = args.optDouble("x", 260.0).toFloat()
                val y = args.optDouble("y", 160.0).toFloat()
                val inserted = actions.insertPeriodicElements(q, x, y)
                if (inserted.isNotEmpty()) okJson("inserted_elements", inserted.joinToString(", "))
                else """{"status":"not_found","query":"$q"}"""
            }
            "open_periodic_table" -> { actions.openUtilityTool("periodic_table"); okJson("opened", "periodic_table") }
            "draw_art_design" -> {
                val style = args.optString("style", "mandala").lowercase().trim()
                val cx = args.optDouble("cx", 640.0).toFloat()
                val cy = args.optDouble("cy", 320.0).toFloat()
                val sz = args.optDouble("sizePx", 220.0).toFloat().coerceIn(80f, 380f)
                val baseCol = parseColor(args.optString("color", "#FFFFD700"))
                val palette = listOf(baseCol, Color(0xFF38BDF8), Color(0xFFEC4899), Color(0xFF22C55E), Color(0xFFA855F7), Color(0xFFF59E0B))
                when (style) {
                    "starburst", "geometric_art" -> {
                        for (ring in 1..4) {
                            val r = sz * (ring / 4f)
                            val pts = (0..12).map { i ->
                                val a = i * 2.0 * Math.PI / 12.0
                                val rad = if (i % 2 == 0) r else r * 0.52f
                                Offset(cx + (rad * kotlin.math.cos(a)).toFloat(), cy + (rad * kotlin.math.sin(a)).toFloat())
                            }
                            actions.drawStroke(BoardStroke(System.nanoTime() + ring, pts, palette[ring % palette.size], 3.5f))
                        }
                    }
                    "sunset_landscape" -> {
                        // Sun arcs + rolling hills + reflection waves
                        val sunPts = (0..18).map { i ->
                            val a = Math.PI + i * Math.PI / 18.0
                            Offset(cx + (sz * 0.35f * kotlin.math.cos(a)).toFloat(), cy - 20f + (sz * 0.35f * kotlin.math.sin(a)).toFloat())
                        }
                        actions.drawStroke(BoardStroke(System.nanoTime() + 1, sunPts, Color(0xFFFACC15), 5f))
                        val hill1 = (0..20).map { i ->
                            val x = cx - sz + (2f * sz * i / 20f)
                            val y = cy + 20f - (55f * kotlin.math.sin(i * 0.35)).toFloat()
                            Offset(x, y)
                        }
                        actions.drawStroke(BoardStroke(System.nanoTime() + 2, hill1, Color(0xFF22C55E), 4.5f))
                        for (w in 1..3) {
                            val wave = (0..20).map { i ->
                                val x = cx - sz + (2f * sz * i / 20f)
                                val y = cy + 45f + w * 26f + (8f * kotlin.math.sin(i * 0.9 + w)).toFloat()
                                Offset(x, y)
                            }
                            actions.drawStroke(BoardStroke(System.nanoTime() + 10 + w, wave, Color(0xFF38BDF8), 3f))
                        }
                    }
                    "gradient_wave" -> {
                        for (w in 0..5) {
                            val wave = (0..28).map { i ->
                                val x = cx - sz * 1.3f + (2.6f * sz * i / 28f)
                                val y = cy - 60f + w * 24f + (36f * kotlin.math.sin(i * 0.45 + w * 0.5)).toFloat()
                                Offset(x, y)
                            }
                            actions.drawStroke(BoardStroke(System.nanoTime() + w, wave, palette[w % palette.size], 4.5f))
                        }
                    }
                    else -> {
                        // Mandala / Floral symmetrical art
                        val petals = 12
                        for (layer in 1..3) {
                            val r = sz * (layer / 3f)
                            for (p in 0 until petals) {
                                val a0 = p * 2.0 * Math.PI / petals
                                val pts = (0..10).map { k ->
                                    val t = k / 10f
                                    val ang = a0 + (t - 0.5f) * 0.42
                                    val rr = r * kotlin.math.sin(t * Math.PI).toFloat()
                                    Offset(cx + (rr * kotlin.math.cos(ang)).toFloat(), cy + (rr * kotlin.math.sin(ang)).toFloat())
                                }
                                actions.drawStroke(BoardStroke(System.nanoTime() + layer * 20 + p, pts, palette[(layer + p) % palette.size], 3f))
                            }
                        }
                    }
                }
                okJson("art_design", style)
            }
            "open_perfect_circle" -> { actions.openUtilityTool("perfect_circle"); okJson("perfect_circle", "opened") }
            "close_utility_tool" -> { val t = args.optString("tool", "all"); actions.openUtilityTool("close_$t"); okJson("closed", t) }
            "toggle_presentation" -> { actions.openUtilityTool("presentation"); okJson("presentation", "toggled") }
            "undo_board" -> { val ok = actions.undoAction(); okJson("undone", ok.toString()) }
            "redo_board" -> { val ok = actions.redoAction(); okJson("redone", ok.toString()) }
            "set_tool" -> {
                val tool = args.optString("tool", "PEN")
                val mode = args.optString("penMode", "").ifBlank { null }
                actions.setActiveDockTool(tool, mode)
                okJson("tool", tool)
            }
            "insert_map" -> {
                val q = args.optString("query", "India")
                val m = actions.getBoardMetrics()
                val posStr = args.optString("position", "center").lowercase()
                val prefCx = when (posStr) {
                    "left" -> m.safeLeft + m.safeWidth * 0.25f
                    "right" -> m.safeLeft + m.safeWidth * 0.74f
                    else -> m.safeLeft + m.safeWidth * 0.50f
                }
                val freeC = findFreeDiagramCenter(
                    args.optDouble("x", prefCx.toDouble()).toFloat(),
                    args.optDouble("y", (m.safeTop + m.safeHeight * 0.48f).toDouble()).toFloat(),
                    minOf(m.safeWidth * 0.26f, m.safeHeight * 0.40f),
                    minOf(m.safeWidth * 0.26f, m.safeHeight * 0.40f)
                )
                val mapSidePx = minOf(m.safeWidth * 0.50f, m.safeHeight * 0.80f)
                val ix = (freeC.x - mapSidePx * 0.5f).coerceIn(m.safeLeft, (m.safeRight - mapSidePx).coerceAtLeast(m.safeLeft))
                val iy = (freeC.y - mapSidePx * 0.5f).coerceIn(m.safeTop, (m.safeBottom - mapSidePx).coerceAtLeast(m.safeTop))
                val inserted = actions.insertMap(q, ix, iy)
                if (inserted != null) okJson("map", inserted) else "{\"status\":\"not_found\",\"query\":\"$q\"}"
            }
            "draw_outline" -> {
                val shape = args.optString("shape", "box").lowercase()
                val x = args.optDouble("x", 180.0).toFloat()
                val y = args.optDouble("y", 140.0).toFloat()
                val w = args.optDouble("width", 320.0).toFloat().coerceIn(40f, 1100f)
                val h = args.optDouble("height", 180.0).toFloat().coerceIn(40f, 620f)
                val col = parseColor(args.optString("color", "blue"))
                val pts = if (shape == "circle" || shape == "oval") {
                    val cxO = x + w / 2f
                    val cyO = y + h / 2f
                    (0..36).map { i ->
                        val a = i * 2.0 * kotlin.math.PI / 36.0
                        Offset(cxO + (w / 2f) * kotlin.math.cos(a).toFloat(), cyO + (h / 2f) * kotlin.math.sin(a).toFloat())
                    }
                } else {
                    listOf(Offset(x, y), Offset(x + w, y), Offset(x + w, y + h), Offset(x, y + h), Offset(x, y))
                }
                actions.drawStroke(BoardStroke(System.nanoTime(), pts, col, 4.5f, isGeometric = true))
                okJson("outline", shape)
            }

            else -> "{\"status\":\"unknown_tool\"}"
        }
    }

    private fun okJson(k: String, v: String): String =
        JSONObject()
            .put("status", "ok")
            .put(k, v)
            .put("next_free_cursor", JSONObject().put("x", cursorX.toInt()).put("y", cursorY.toInt()))
            .toString()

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

    fun buildInitialPlan(prompt: String): String {
        val preview = prompt.trim().take(72)
        return "Thinking about: \"$preview\"..."
    }

    private fun isRainbowColor(name: String): Boolean {
        val n = name.trim().lowercase()
        return n == "rainbow" || n == "multicolor" || n == "multi" || n == "vibgyor"
    }

    private fun resolveHexOrNamedColorInt(raw: String): Int? {
        val clean = raw.trim()
        if (clean.startsWith("#")) {
            val hex = clean.drop(1)
            val norm = when (hex.length) {
                6 -> "#FF$hex"
                8 -> "#$hex"
                3 -> "#FF${hex[0]}${hex[0]}${hex[1]}${hex[1]}${hex[2]}${hex[2]}"
                else -> return null
            }
            return runCatching { android.graphics.Color.parseColor(norm) }.getOrNull()
        }
        return when (clean.lowercase().replace("_", " ").replace("-", " ")) {
            "black", "pure black" -> 0xFF000000.toInt()
            "white", "pure white" -> 0xFFFFFFFF.toInt()
            "gold", "golden", "sunahra" -> 0xFFFFD700.toInt()
            "silver" -> 0xFFC0C0C0.toInt()
            "bronze" -> 0xFFCD7F32.toInt()
            "crimson" -> 0xFFDC143C.toInt()
            "red" -> 0xFFEF4444.toInt()
            "maroon" -> 0xFF800000.toInt()
            "rose" -> 0xFFF43F5E.toInt()
            "pink", "hot pink", "neon pink" -> 0xFFEC4899.toInt()
            "magenta" -> 0xFFD946EF.toInt()
            "purple", "violet" -> 0xFFA855F7.toInt()
            "lavender" -> 0xFFA78BFA.toInt()
            "indigo" -> 0xFF6366F1.toInt()
            "royal blue" -> 0xFF2563EB.toInt()
            "blue" -> 0xFF3B82F6.toInt()
            "sky", "sky blue" -> 0xFF38BDF8.toInt()
            "navy", "navy blue" -> 0xFF0F172A.toInt()
            "cyan", "aqua" -> 0xFF06B6D4.toInt()
            "teal", "turquoise" -> 0xFF14B8A6.toInt()
            "emerald" -> 0xFF10B981.toInt()
            "mint" -> 0xFF34D399.toInt()
            "green", "lime" -> 0xFF22C55E.toInt()
            "olive" -> 0xFF84CC16.toInt()
            "yellow" -> 0xFFFACC15.toInt()
            "amber" -> 0xFFF59E0B.toInt()
            "orange" -> 0xFFF97316.toInt()
            "coral" -> 0xFFFF7F50.toInt()
            "peach" -> 0xFFFDBA74.toInt()
            "brown" -> 0xFF8B4513.toInt()
            "grey", "gray" -> 0xFF64748B.toInt()
            else -> null
        }
    }

    private fun resolvePlaceholderField(
        ph: com.rocksky.msboard.ppt.TemplatePlaceholder,
        fieldMap: Map<String, String>,
        topic: String,
        diagQuery: String? = null,
        model3dQuery: String? = null
    ): String? {
        val direct = fieldMap[ph.id]?.trim()?.takeIf { it.isNotEmpty() }
        if (direct != null) return direct
        val aliases = when (ph.id) {
            "diagram_name" -> listOf("diagramName", "diagram_title", "title", "slide_title", "topic_title")
            "about_diagram" -> listOf("aboutDiagram", "about_topic", "about", "description", "explanation", "summary")
            "about_topic" -> listOf("aboutTopic", "about", "description", "explanation", "summary", "intro")
            "about_model" -> listOf("aboutModel", "about_topic", "about", "description", "explanation", "summary")
            "topic_title", "slide_title" -> listOf("topic_title", "slide_title", "title", "heading")
            "quick_fact" -> listOf("quickFact", "fact", "fun_fact", "remember_this")
            "model_name" -> listOf("modelName", "title", "diagram_name")
            "main_content" -> listOf("content", "body", "text", "summary")
            "left_title" -> listOf("leftTitle", "left_topic", "leftTopic", "item_a", "title_a")
            "right_title" -> listOf("rightTitle", "right_topic", "rightTopic", "item_b", "title_b")
            "left_points" -> listOf("leftPoints", "left_features", "left_content", "left", "points_a")
            "right_points" -> listOf("rightPoints", "right_features", "right_content", "right", "points_b")
            "main_diff" -> listOf("mainDiff", "main_difference", "difference", "summary", "conclusion")
            "question_text" -> listOf("questionText", "question", "problem", "about_topic", "main_content", "about_diagram")
            else -> emptyList()
        }
        for (a in aliases) {
            val v = fieldMap[a]?.trim()?.takeIf { it.isNotEmpty() }
            if (v != null) return v
        }

        // Split list/bullet strings for feat_1..4 or kp_1..4 if LLM supplied a combined field
        if (ph.id.startsWith("feat_") || ph.id.startsWith("kp_")) {
            val idx = ph.id.substringAfter("_").toIntOrNull()?.minus(1) ?: -1
            val combined = listOf("features", "key_features", "keyFeatures", "key_points", "keyPoints", "points", "bullets")
                .firstNotNullOfOrNull { fieldMap[it]?.trim()?.takeIf { s -> s.isNotEmpty() } }
            if (combined != null && idx >= 0) {
                val items = combined.split("\n", ";", "•")
                    .map { it.trim().trimStart('-', '*', '•', ' ') }
                    .filter { it.isNotEmpty() }
                if (idx < items.size) return items[idx]
            }
        }

        val subj = (model3dQuery ?: fieldMap["model_name"] ?: diagQuery ?: fieldMap["diagram_name"] ?: topic).trim()
        val vsParts = Regex("""\s+(?:vs\.?|versus|and)\s+""", RegexOption.IGNORE_CASE).split(topic.trim(), 2)
        val leftSubj = vsParts.getOrNull(0)?.trim()?.takeIf { it.isNotEmpty() } ?: "$topic (Part A)"
        val rightSubj = vsParts.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() } ?: "$topic (Part B)"

        return when (ph.id) {
            "diagram_name" -> (diagQuery ?: topic).trim().takeIf { it.isNotEmpty() }
            "about_diagram" -> {
                val kpSummary = listOf("kp_1", "kp_2").mapNotNull { fieldMap[it]?.trim()?.takeIf { s -> s.isNotEmpty() } }.joinToString(". ")
                if (kpSummary.isNotEmpty()) "$subj: $kpSummary." else "Labeled visual overview of $subj."
            }
            "about_topic" -> {
                val kpSummary = listOf("kp_1", "kp_2").mapNotNull { fieldMap[it]?.trim()?.takeIf { s -> s.isNotEmpty() } }.joinToString(". ")
                if (kpSummary.isNotEmpty()) "$topic — $kpSummary." else "Key concepts and overview of $topic."
            }
            "about_model" -> {
                val featSummary = listOf("feat_1", "feat_2").mapNotNull { fieldMap[it]?.trim()?.takeIf { s -> s.isNotEmpty() } }.joinToString(". ")
                if (featSummary.isNotEmpty()) "$subj is an interactive 3D structure. $featSummary."
                else "Interactive 3D visualization of $subj showing its key structural parts and spatial organization."
            }
            "feat_1" -> "Core structure and primary outer boundary of $subj"
            "feat_2" -> "Specialized internal components working together in $subj"
            "feat_3" -> "Key functional processes supported by $subj"
            "feat_4" -> "Essential role of $subj in $topic"
            "kp_1" -> "Core definition and structure of $subj"
            "kp_2" -> "Primary functions and key components of $subj"
            "kp_3" -> "Important characteristics observed in $subj"
            "kp_4" -> "Real-world significance in $topic"
            "model_name" -> subj.takeIf { it.isNotEmpty() }
            "left_title" -> leftSubj
            "right_title" -> rightSubj
            "left_points" -> "• Distinct structure of $leftSubj\n• Primary components & role\n• Key observable traits"
            "right_points" -> "• Distinct structure of $rightSubj\n• Primary components & role\n• Key observable traits"
            "main_diff" -> "$leftSubj and $rightSubj differ in structure, composition, and specialized function."
            "question_text" -> topic.takeIf { it.isNotEmpty() }
            else -> null
        }
    }

    private fun parseColor(name: String): Color {
        val clean = name.trim().lowercase()
        if (clean in listOf("rainbow", "multicolor", "multi", "vibgyor")) return Color(0xFF38BDF8)
        val argb = resolveHexOrNamedColorInt(name)
        return if (argb != null) Color(argb) else Color(0xFF0F172A)
    }

    fun cleanMathAndMarkup(raw: String): String {
        if (raw.isBlank()) return raw
        var s = raw
            .replace("\\r\\n", "\n")
            .replace("\\n", "\n")
            .replace("$$", "")
            .replace("\\[", "")
            .replace("\\]", "")
            .replace("\\(", "")
            .replace("\\)", "")
        val fracRegex = Regex("""\\[dt]?frac\{([^{}]+)\}\{([^{}]+)\}""")
        repeat(3) {
            s = fracRegex.replace(s) { m ->
                val num = m.groupValues[1].trim()
                val den = m.groupValues[2].trim()
                if (num.length <= 2 && den.length <= 2) "$num/$den" else "($num)/($den)"
            }
        }
        s = Regex("""\\sqrt\{([^{}]+)\}""").replace(s) { "√(${it.groupValues[1]})" }
        s = s.replace("\\times", "×")
            .replace("\\cdot", "·")
            .replace("\\div", "÷")
            .replace("\\pm", "±")
            .replace("\\int", "∫")
            .replace("\\sum", "∑")
            .replace("\\prod", "∏")
            .replace("\\infty", "∞")
            .replace("\\partial", "∂")
            .replace("\\pi", "π")
            .replace("\\theta", "θ")
            .replace("\\alpha", "α")
            .replace("\\beta", "β")
            .replace("\\gamma", "γ")
            .replace("\\delta", "δ")
            .replace("\\Delta", "Δ")
            .replace("\\lambda", "λ")
            .replace("\\mu", "μ")
            .replace("\\sigma", "σ")
            .replace("\\omega", "ω")
            .replace("\\Omega", "Ω")
            .replace("\\leq", "≤")
            .replace("\\le", "≤")
            .replace("\\geq", "≥")
            .replace("\\ge", "≥")
            .replace("\\neq", "≠")
            .replace("\\ne", "≠")
            .replace("\\approx", "≈")
            .replace("\\Rightarrow", "⇒")
            .replace("\\rightarrow", "→")
            .replace("\\leftarrow", "←")
            .replace("\\to", "→")
            .replace("\\degree", "°")
            .replace("\\left", "")
            .replace("\\right", "")
            .replace("\\text{", "")
        val supMap = mapOf('0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹', 'n' to 'ⁿ', '-' to '⁻', '+' to '⁺')
        val subMap = mapOf('0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄', '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉')
        s = Regex("""\^\{([0-9n+-]+)\}""").replace(s) { m -> m.groupValues[1].map { supMap[it] ?: it }.joinToString("") }
        s = Regex("""\^([0-9n])""").replace(s) { m -> supMap[m.groupValues[1][0]]?.toString() ?: m.value }
        s = Regex("""_\{([0-9]+)\}""").replace(s) { m -> m.groupValues[1].map { subMap[it] ?: it }.joinToString("") }
        s = Regex("""_([0-9])""").replace(s) { m -> subMap[m.groupValues[1][0]]?.toString() ?: m.value }
        s = Regex("""\$([^$\n]+)\$""").replace(s) { it.groupValues[1] }
        s = s.replace("**", "").replace("```", "").replace("`", "")
        s = Regex("""^#{1,4}\s+""", RegexOption.MULTILINE).replace(s, "")
        return s.trim()
    }

    private fun cleanBaseOrGemini(baseUrl: String, modelId: String, apiKey: String): Boolean {
        if (apiKey.startsWith("nvapi-")) return false
        if (modelId.contains("/")) return false
        if (apiKey.startsWith("AIza") || modelId.startsWith("gemini", ignoreCase = true)) return true
        return baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true)
    }

    private fun postOpenAi(endpoint: String, apiKey: String, body: String): Pair<Int, String> {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 90000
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

    fun isVisionCapableModel(modelId: String): Boolean {
        val m = modelId.lowercase()
        return m.contains("gemini") || m.contains("vl") || m.contains("vision") ||
            m.contains("gpt-4o") || m.contains("gpt-4.1") || m.contains("claude-3") ||
            m.contains("claude-sonnet-4") || m.contains("gemma-3") || m.contains("pixtral") ||
            m.contains("nemotron-3.5-super-vl")
    }

    fun needsBoardVision(prompt: String): Boolean {
        val q = prompt.lowercase()
        return listOf(
            "board", "image", "png", "jpg", "photo", "diagram", "solve", "explain this",
            "check", "read", "analyze", "kya likha", "dekho", "likha", "batao",
            "overlap", "layout", "screen", "canvas", "translate", "translation", "anuvad", "hindi me", "english me", "bhasha", "language"
        ).any { q.contains(it) }
    }

    private fun extractMessageText(message: JSONObject): String {
        val raw = message.opt("content") ?: return ""
        return when (raw) {
            is String -> if (raw == "null") "" else raw.trim()
            is JSONArray -> {
                val sb = StringBuilder()
                for (i in 0 until raw.length()) {
                    val part = raw.optJSONObject(i)
                    val txt = part?.optString("text", "")?.takeIf { it != "null" && it.isNotBlank() }
                        ?: raw.optString(i, "").takeIf { it != "null" && it.isNotBlank() }
                    if (!txt.isNullOrBlank()) {
                        if (sb.isNotEmpty()) sb.append("\n")
                        sb.append(txt)
                    }
                }
                sb.toString().trim()
            }
            else -> raw.toString().takeIf { it != "null" }?.trim().orEmpty()
        }
    }

    private fun postOpenAiStreaming(
        endpoint: String,
        apiKey: String,
        body: String,
        onThinkingDelta: (String) -> Unit
    ): Triple<Int, JSONObject?, String> {
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 90000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "text/event-stream")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        if (code !in 200..299) {
            val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            return Triple(code, null, err)
        }

        val ctype = conn.contentType.orEmpty()
        if (!ctype.contains("text/event-stream", ignoreCase = true)) {
            val raw = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            return Triple(code, runCatching { JSONObject(raw) }.getOrNull(), "")
        }

        val contentBuf = StringBuilder()
        val reasoningBuf = StringBuilder()
        val toolAcc = linkedMapOf<Int, Triple<StringBuilder, StringBuilder, StringBuilder>>()
        var lastEmitMs = 0L

        conn.inputStream.bufferedReader().use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (!trimmed.startsWith("data:")) continue
                val payload = trimmed.removePrefix("data:").trim()
                if (payload.isEmpty() || payload == "[DONE]") {
                    if (payload == "[DONE]") break
                    continue
                }
                val chunk = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                val choice = chunk.optJSONArray("choices")?.optJSONObject(0) ?: continue
                val delta = choice.optJSONObject("delta") ?: choice.optJSONObject("message") ?: continue

                val rPart = delta.optString("reasoning_content", "").takeIf { it != "null" && it.isNotEmpty() }
                if (rPart != null) {
                    reasoningBuf.append(rPart)
                    val now = System.currentTimeMillis()
                    if (now - lastEmitMs >= 180L) {
                        lastEmitMs = now
                        onThinkingDelta(reasoningBuf.toString())
                    }
                }
                val cPart = delta.optString("content", "").takeIf { it != "null" && it.isNotEmpty() }
                if (cPart != null) {
                    contentBuf.append(cPart)
                }
                val tcArr = delta.optJSONArray("tool_calls")
                if (tcArr != null) {
                    for (i in 0 until tcArr.length()) {
                        val tc = tcArr.optJSONObject(i) ?: continue
                        val idx = tc.optInt("index", i)
                        val acc = toolAcc.getOrPut(idx) {
                            Triple(StringBuilder(), StringBuilder(), StringBuilder())
                        }
                        val idPart = tc.optString("id", "").takeIf { it != "null" && it.isNotEmpty() }
                        if (idPart != null && acc.first.isEmpty()) acc.first.append(idPart)
                        val fn = tc.optJSONObject("function")
                        if (fn != null) {
                            val nPart = fn.optString("name", "").takeIf { it != "null" && it.isNotEmpty() }
                            if (nPart != null) acc.second.append(nPart)
                            val aPart = fn.optString("arguments", "").takeIf { it != "null" && it.isNotEmpty() }
                            if (aPart != null) acc.third.append(aPart)
                        }
                    }
                }
            }
        }
        conn.disconnect()

        if (reasoningBuf.isNotEmpty()) {
            onThinkingDelta(reasoningBuf.toString())
        }

        val finalTools = JSONArray()
        toolAcc.keys.sorted().forEach { idx ->
            val (idB, nameB, argsB) = toolAcc[idx]!!
            finalTools.put(
                JSONObject()
                    .put("id", idB.toString().ifBlank { "call_stream_$idx" })
                    .put("type", "function")
                    .put(
                        "function",
                        JSONObject()
                            .put("name", nameB.toString())
                            .put("arguments", argsB.toString().ifBlank { "{}" })
                    )
            )
        }

        val assembledMsg = JSONObject()
            .put("role", "assistant")
            .put("content", contentBuf.toString())
            .apply {
                if (reasoningBuf.isNotEmpty()) put("reasoning_content", reasoningBuf.toString())
                if (finalTools.length() > 0) put("tool_calls", finalTools)
            }
        val assembledRoot = JSONObject().put(
            "choices",
            JSONArray().put(JSONObject().put("message", assembledMsg))
        )
        return Triple(code, assembledRoot, "")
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

    private fun buildOpenAiCompatiblePayload(
        modelId: String,
        messages: JSONArray,
        includeParallel: Boolean = false,
        enableThinking: Boolean = false,
        useStream: Boolean = false,
        isNvidia: Boolean = false,
        includeTools: Boolean = true,
        toolsArray: JSONArray = AiToolCatalog.buildOpenAiToolsJson()
    ): String {
        return JSONObject().apply {
            put("model", modelId)
            put("messages", messages)
            if (includeTools && toolsArray.length() > 0) {
                put("tools", toolsArray)
                put("tool_choice", "auto")
                if (includeParallel) put("parallel_tool_calls", true)
            }
            put("temperature", 0.25)
            put("top_p", 0.95)
            put("max_tokens", if (isNvidia) 4096 else 16384)
            if (isNvidia && !enableThinking) {
                put("chat_template_kwargs", JSONObject().put("enable_thinking", false))
            }
            if (useStream) put("stream", true)
        }.toString()
    }
}
