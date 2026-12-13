package com.rocksky.msboard.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.ShapeKind
import com.rocksky.msboard.utils.ShapeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

object AiShapePenEngine {

    private val GEOMETRIC_SHAPES = mapOf(
        "circle" to ShapeKind.CIRCLE,
        "oval" to ShapeKind.ELLIPSE,
        "ellipse" to ShapeKind.ELLIPSE,
        "square" to ShapeKind.SQUARE,
        "rectangle" to ShapeKind.RECTANGLE,
        "rect" to ShapeKind.RECTANGLE,
        "triangle" to ShapeKind.TRIANGLE,
        "right triangle" to ShapeKind.RIGHT_TRIANGLE,
        "diamond" to ShapeKind.DIAMOND,
        "rhombus" to ShapeKind.RHOMBUS,
        "pentagon" to ShapeKind.PENTAGON,
        "hexagon" to ShapeKind.HEXAGON,
        "octagon" to ShapeKind.OCTAGON,
        "star" to ShapeKind.STAR,
        "heart" to ShapeKind.HEART,
        "arrow" to ShapeKind.ARROW,
        "double arrow" to ShapeKind.DOUBLE_ARROW,
        "line" to ShapeKind.LINE,
        "cube" to ShapeKind.CUBE_3D,
        "cylinder" to ShapeKind.CYLINDER,
        "cone" to ShapeKind.CONE,
        "sphere" to ShapeKind.SPHERE_3D,
        "pyramid" to ShapeKind.PYRAMID_3D,
        "prism" to ShapeKind.PRISM_3D
    )

    private const val CATALOG_NAMES =
        "Circle, Oval, Square, Rectangle, Triangle, Right Triangle, Diamond, Pentagon, Hexagon, Octagon, Star, Heart, Arrow, Double Arrow, Line, Cube, Cylinder, Cone, Sphere, Pyramid, Prism, " +
        "Apple, Mango, Banana, Strawberry, Pineapple, Watermelon, Grapes, Orange, Cherry, Carrot, Brinjal, Corn, Mushroom, Broccoli, " +
        "Oak Tree, Pine Tree, Palm Tree, Cactus, Rose, Sunflower, Lotus, Sun, Moon, Cloud, Rain Cloud, Rainbow Sky, Sky Scene, Road, " +
        "House, Taj Mahal, Eiffel Tower, Pyramid, India Gate, Car, UFO, Ice Cream Cone, School Bus, Bicycle, Motorcycle, Airplane, Helicopter, Rocket, Sailboat, Train, " +
        "Fish, Goldfish, Shark, Whale, Dolphin, Octopus, Starfish, Crab, Sea Turtle, Butterfly, Honeybee, Ladybug, Spider, Ant, Snail, " +
        "Eagle, Owl, Peacock, Parrot, Duck, Penguin, Flamingo, Swan, Cat, Dog, Lion, Tiger, Elephant, Giraffe, Rabbit, Cow, Horse, Camel, Monkey, Bear, Panda, Snake, Frog, T-Rex, " +
        "Human Heart, Human Brain, Lungs, Kidney, Plant Cell, Animal Cell, DNA Helix, Bohr Atom, Conical Flask, Beaker, Microscope, Solar System, Saturn, Earth Layers, Interstellar Black Hole, " +
        "Boy, Girl, Doraemon, Pikachu, Goku, Naruto, Tanjiro, Spider-Man, Iron Man, Thor, Batman, Superman, " +
        "Laptop, Smartphone, Open Book, Wall Clock, Acoustic Guitar, Football, Cricket Bat, Wrench, Hammer, Scissors, Umbrella, Key, Trophy"

    data class ShapePenCandidate(
        val name: String,
        val score: Float,
        val previewStrokes: List<BoardStroke>
    )

    data class ShapePenOfflineState(
        val batchStrokes: List<BoardStroke>,
        val minX: Float,
        val minY: Float,
        val maxX: Float,
        val maxY: Float,
        val cx: Float,
        val cy: Float,
        val sizePx: Float,
        val candidates: List<ShapePenCandidate>,
        val errorMessage: String? = null
    )

    sealed class ShapePenOutcome {
        data class AutoReplaced(val matchedName: String, val strokes: List<BoardStroke>) : ShapePenOutcome()
        data class OfflineCandidates(val state: ShapePenOfflineState) : ShapePenOutcome()
    }

    suspend fun recognizeAndBuild(
        strokes: List<BoardStroke>,
        baseUrl: String,
        modelId: String,
        apiKey: String,
        activeColor: Color,
        strokeWidth: Float,
        isRainbow: Boolean
    ): ShapePenOutcome? = withContext(Dispatchers.IO) {
        val allPts = strokes.flatMap { it.points }
        if (allPts.size < 2) return@withContext null

        val minX = allPts.minOf { it.x }
        val maxX = allPts.maxOf { it.x }
        val minY = allPts.minOf { it.y }
        val maxY = allPts.maxOf { it.y }
        val w = (maxX - minX).coerceAtLeast(24f)
        val h = (maxY - minY).coerceAtLeast(24f)
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val sizePx = max(w, h).coerceIn(110f, 540f)

        var aiError: String? = null
        val aiRankedNames = if (apiKey.isBlank()) {
            aiError = "No API key configured — showing local matches"
            emptyList()
        } else {
            val sketchB64 = renderSketchBase64(strokes, minX, minY, w, h)
            if (sketchB64.isBlank()) {
                aiError = "Could not capture drawing"
                emptyList()
            } else {
                val res = recognizeTopMatchesWithAiResult(baseUrl, modelId, apiKey, sketchB64, strokes.size, w / h)
                aiError = res.second
                res.first
            }
        }

        // Rank up to 3 candidates scored 1.0–10.0 in descending order of geometric + visual similarity
        val candidates = rankTop3Candidates(strokes, w, h, activeColor, isRainbow, aiRankedNames)
        ShapePenOutcome.OfflineCandidates(
            ShapePenOfflineState(
                batchStrokes = strokes,
                minX = minX,
                minY = minY,
                maxX = maxX,
                maxY = maxY,
                cx = cx,
                cy = cy,
                sizePx = sizePx,
                candidates = candidates,
                errorMessage = aiError
            )
        )
    }

    fun buildCandidateReplacement(
        candidateName: String,
        state: ShapePenOfflineState,
        activeColor: Color,
        strokeWidth: Float,
        isRainbow: Boolean
    ): List<BoardStroke> {
        return buildStrokesForMatch(
            name = candidateName,
            cx = state.cx,
            cy = state.cy,
            minX = state.minX,
            minY = state.minY,
            maxX = state.maxX,
            maxY = state.maxY,
            sizePx = state.sizePx,
            activeColor = activeColor,
            strokeWidth = strokeWidth,
            isRainbow = isRainbow,
            sourceStrokes = state.batchStrokes
        )
    }

    private fun rankTop3Candidates(
        strokes: List<BoardStroke>,
        w: Float,
        h: Float,
        activeColor: Color,
        isRainbow: Boolean,
        aiRankedNames: List<String> = emptyList()
    ): List<ShapePenCandidate> {
        val aspect = w / h.coerceAtLeast(1f)
        val firstShape = if (strokes.size == 1) detectSingleStrokeKind(strokes.first().points) else null
        val names = linkedSetOf<String>()
        val seenLower = hashSetOf<String>()
        fun addUnique(raw: String) {
            val clean = raw.trim().replace(Regex("^[0-9]+[.)]\\s*"), "").trim()
            if (clean.isBlank()) return
            val key = clean.lowercase()
            if (seenLower.add(key)) names.add(clean)
        }

        // 1. If single-stroke geometric shape is clearly detected, put its exact geometric match #1 first!
        val primaryGeomName = when (firstShape) {
            ShapeKind.CIRCLE -> "Circle"
            ShapeKind.ELLIPSE -> "Oval"
            ShapeKind.SQUARE -> "Square"
            ShapeKind.RECTANGLE -> "Rectangle"
            ShapeKind.TRIANGLE -> "Triangle"
            ShapeKind.RIGHT_TRIANGLE -> "Right Triangle"
            ShapeKind.PENTAGON -> "Pentagon"
            ShapeKind.HEXAGON -> "Hexagon"
            ShapeKind.STAR -> "Star"
            ShapeKind.HEART -> "Heart"
            ShapeKind.DIAMOND, ShapeKind.RHOMBUS -> "Diamond"
            ShapeKind.ARROW -> "Arrow"
            ShapeKind.DOUBLE_ARROW -> "Double Arrow"
            ShapeKind.LINE -> "Line"
            else -> null
        }
        if (primaryGeomName != null) {
            addUnique(primaryGeomName)
        }

        // 2. Online AI ranked guesses + matching 1,170+ blueprints
        for (aiGuess in aiRankedNames) {
            addUnique(aiGuess)
            AiBlueprintEngine.search(aiGuess, limit = 2).forEach { bp ->
                addUnique(bp.name)
            }
        }

        // 3. Local geometric & aspect-ratio ranked guesses
        when (firstShape) {
            ShapeKind.CIRCLE -> names.addAll(listOf("Circle", "Oval", "Sun", "Apple", "Football", "Wall Clock", "Orange", "Earth Layers", "Boy", "Sunflower"))
            ShapeKind.ELLIPSE -> names.addAll(listOf("Oval", "Circle", "Mango", "Human Brain", "Goldfish", "Cloud", "Watermelon", "Human Eye", "Saturn", "Rocket"))
            ShapeKind.SQUARE, ShapeKind.RECTANGLE -> names.addAll(listOf("Square", "Rectangle", "House", "Laptop", "Open Book", "Cube", "Plant Cell", "Smartphone", "Beaker", "Road"))
            ShapeKind.TRIANGLE, ShapeKind.RIGHT_TRIANGLE -> names.addAll(listOf("Triangle", "Right Triangle", "Cone", "Pyramid", "Pine Tree", "Carrot", "Sailboat", "Rocket", "Arrow", "Diamond"))
            ShapeKind.PENTAGON -> names.addAll(listOf("Pentagon", "House", "Hexagon", "Diamond", "Square", "Star", "Cone", "Pyramid", "Octagon", "Shield"))
            ShapeKind.HEXAGON -> names.addAll(listOf("Hexagon", "Octagon", "Pentagon", "Cube", "Circle", "Diamond", "Star", "Square", "Benzene", "Nut"))
            ShapeKind.STAR -> names.addAll(listOf("Star", "Starfish", "Sun", "Sunflower", "Trophy", "Rocket", "Diamond", "Pentagon", "Octagon", "Heart"))
            ShapeKind.HEART -> names.addAll(listOf("Heart", "Human Heart", "Apple", "Strawberry", "Butterfly", "Rose", "Sunflower", "Mango", "Cherry", "Peach"))
            ShapeKind.DIAMOND, ShapeKind.RHOMBUS -> names.addAll(listOf("Diamond", "Rhombus", "Square", "Star", "Arrow", "Triangle", "Hexagon", "Pentagon", "Pyramid", "Cube"))
            ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW, ShapeKind.LINE -> names.addAll(listOf("Arrow", "Double Arrow", "Line", "Road", "Rocket", "Airplane", "Rainbow Sky", "Arrow", "Banana", "Snake"))
            else -> {
                when {
                    strokes.size >= 4 && aspect in 0.75f..1.45f ->
                        names.addAll(listOf("House", "Sun", "Sunflower", "Boy", "Girl", "Doraemon", "Butterfly", "Spider", "Oak Tree", "Car"))
                    aspect > 1.7f ->
                        names.addAll(listOf("Car", "School Bus", "Goldfish", "Shark", "Airplane", "Cloud", "Banana", "Snake", "Sailboat", "Road"))
                    aspect < 0.65f ->
                        names.addAll(listOf("Rocket", "Pine Tree", "Eiffel Tower", "Carrot", "Smartphone", "Acoustic Guitar", "Boy", "Girl", "Cylinder", "DNA Helix"))
                    else ->
                        names.addAll(listOf("Circle", "Square", "Triangle", "Star", "Heart", "Apple", "Sun", "Cloud", "House", "Butterfly"))
                }
            }
        }

        val ordered = linkedSetOf<String>()
        val ordSeen = hashSetOf<String>()
        for (n in names) {
            if (ordSeen.add(n.lowercase())) ordered.add(n)
        }
        val fallbackPool = listOf("Circle", "Square", "Rectangle", "Triangle", "Star", "Heart", "Diamond", "Apple", "Sun", "Cloud", "House", "Rocket", "Goldfish", "Butterfly", "Car", "Sunflower")
        for (item in fallbackPool) {
            if (ordered.size >= 10) break
            if (ordSeen.add(item.lowercase())) ordered.add(item)
        }
        names.clear()
        names.addAll(ordered)

        return names.take(3).map { nm ->
            val preview = buildStrokesForMatch(
                name = nm,
                cx = 50f,
                cy = 50f,
                minX = 14f,
                minY = 14f,
                maxX = 86f,
                maxY = 86f,
                sizePx = 76f,
                activeColor = activeColor,
                strokeWidth = 3.2f,
                isRainbow = isRainbow,
                sourceStrokes = strokes
            )
            val realScore = computeRealSimilarityScore(strokes, preview, w, h)
            ShapePenCandidate(nm, realScore, preview)
        }.sortedByDescending { it.score }
    }

    private fun computeRealSimilarityScore(
        origStrokes: List<BoardStroke>,
        candStrokes: List<BoardStroke>,
        origW: Float,
        origH: Float
    ): Float {
        val origPts = origStrokes.flatMap { it.points }
        val candPts = candStrokes.flatMap { it.points }
        if (origPts.size < 2 || candPts.size < 2) return 1.0f

        val gridN = 28
        fun rasterize(strokes: List<BoardStroke>): BooleanArray {
            val pts = strokes.flatMap { it.points }
            val minX = pts.minOf { it.x }
            val maxX = pts.maxOf { it.x }
            val minY = pts.minOf { it.y }
            val maxY = pts.maxOf { it.y }
            val w = (maxX - minX).coerceAtLeast(1f)
            val h = (maxY - minY).coerceAtLeast(1f)
            val grid = BooleanArray(gridN * gridN)
            fun mark(gx: Int, gy: Int) {
                for (dx in -1..1) {
                    for (dy in -1..1) {
                        val nx = gx + dx
                        val ny = gy + dy
                        if (nx in 0 until gridN && ny in 0 until gridN) {
                            grid[ny * gridN + nx] = true
                        }
                    }
                }
            }
            for (s in strokes) {
                if (s.points.size < 2) continue
                for (i in 0 until s.points.lastIndex) {
                    val a = s.points[i]
                    val b = s.points[i + 1]
                    val steps = max(1, (hypot(b.x - a.x, b.y - a.y) / max(w, h) * gridN * 1.5f).toInt())
                    for (st in 0..steps) {
                        val t = st.toFloat() / steps.toFloat()
                        val px = a.x + (b.x - a.x) * t
                        val py = a.y + (b.y - a.y) * t
                        val gx = (((px - minX) / w) * (gridN - 1)).toInt().coerceIn(0, gridN - 1)
                        val gy = (((py - minY) / h) * (gridN - 1)).toInt().coerceIn(0, gridN - 1)
                        mark(gx, gy)
                    }
                }
            }
            return grid
        }

        val gOrig = rasterize(origStrokes)
        val gCand = rasterize(candStrokes)
        var inter = 0
        var cOrig = 0
        var cCand = 0
        for (i in gOrig.indices) {
            if (gOrig[i]) cOrig++
            if (gCand[i]) cCand++
            if (gOrig[i] && gCand[i]) inter++
        }
        val dice = if (cOrig + cCand > 0) (2f * inter.toFloat()) / (cOrig + cCand).toFloat() else 0f

        val cMinX = candPts.minOf { it.x }; val cMaxX = candPts.maxOf { it.x }
        val cMinY = candPts.minOf { it.y }; val cMaxY = candPts.maxOf { it.y }
        val candW = (cMaxX - cMinX).coerceAtLeast(1f)
        val candH = (cMaxY - cMinY).coerceAtLeast(1f)
        val origAspect = (origW / origH.coerceAtLeast(1f)).coerceIn(0.15f, 6f)
        val candAspect = (candW / candH).coerceIn(0.15f, 6f)
        val aspectSim = min(origAspect, candAspect) / max(origAspect, candAspect)

        val origClosed = origStrokes.size == 1 && hypot(origPts.last().x - origPts.first().x, origPts.last().y - origPts.first().y) < max(48f, 0.34f * hypot(origW, origH))
        val candClosed = candStrokes.size == 1 && hypot(candPts.last().x - candPts.first().x, candPts.last().y - candPts.first().y) < max(8f, 0.34f * hypot(candW, candH))
        val closureSim = if (origStrokes.size > 1 && candStrokes.size > 1) 0.9f else if (origClosed == candClosed) 1.0f else 0.45f

        val combined = (0.58f * dice + 0.24f * aspectSim + 0.18f * closureSim).coerceIn(0f, 1f)
        val rawScore = 1.0f + 9.0f * combined
        return (kotlin.math.round(rawScore * 10f) / 10f).coerceIn(1.0f, 10.0f)
    }

    private fun renderSketchBase64(
        strokes: List<BoardStroke>,
        minX: Float,
        minY: Float,
        w: Float,
        h: Float
    ): String {
        val dim = 320
        val pad = 14f
        val scale = (dim - pad * 2f) / max(w, h).coerceAtLeast(1f)
        val ox = (dim - w * scale) / 2f - minX * scale
        val oy = (dim - h * scale) / 2f - minY * scale
        val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 8.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (s in strokes) {
            if (s.points.size < 2) continue
            val p = Path()
            p.moveTo(s.points.first().x * scale + ox, s.points.first().y * scale + oy)
            for (i in 1 until s.points.size) {
                p.lineTo(s.points[i].x * scale + ox, s.points[i].y * scale + oy)
            }
            canvas.drawPath(p, paint)
        }
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        bmp.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    private fun recognizeTopMatchesWithAiResult(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        sketchB64: String,
        strokeCount: Int,
        aspect: Float
    ): Pair<List<String>, String?> {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.ifBlank { AiToolRouter.DEFAULT_MODEL_ID }.trim()
        val isGemini = if (cleanKey.startsWith("nvapi-") || cleanModel.contains("/")) {
            false
        } else {
            cleanKey.startsWith("AIza") ||
                cleanModel.startsWith("gemini", ignoreCase = true) ||
                baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true)
        }

        val promptText = "Do NOT output <think> or explanations. Look closely at this tightly cropped hand-drawn sketch ($strokeCount stroke(s), aspect=${"%.2f".format(aspect)}). " +
            "Identify the intended shape or diagram and reply with ONLY up to 3 comma-separated best matching names ordered from MOST similar (#1) to least similar (#3), " +
            "choosing from geometric shapes or diagrams in this catalog: $CATALOG_NAMES"

        var rawAnswer = ""
        var lastErr: String? = null
        if (isGemini) {
            val normGm = cleanModel.removePrefix("models/").trim()
            val gmList = if (normGm.isNotBlank() && !normGm.contains("/")) {
                listOf(normGm)
            } else {
                listOf("gemini-2.5-flash", "gemini-2.0-flash")
            }
            val body = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user").put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", promptText))
                            .put(
                                JSONObject().put(
                                    "inlineData",
                                    JSONObject().put("mimeType", "image/jpeg").put("data", sketchB64)
                                )
                            )
                    )
                )
            ).put(
                "generationConfig",
                JSONObject().put("temperature", 0.0).put("maxOutputTokens", 128)
            ).toString()

            for (gm in gmList) {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$gm:generateContent?key=$cleanKey")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 2500
                    readTimeout = 5500
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                try {
                    conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                    conn.disconnect()
                    if (code in 200..299) {
                        val text = JSONObject(resp).optJSONArray("candidates")?.optJSONObject(0)
                            ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                            ?.optString("text", "") ?: ""
                        if (text.isNotBlank()) {
                            rawAnswer = text
                            lastErr = null
                            break
                        }
                    } else {
                        lastErr = "Vision AI error (HTTP $code) — showing local matches"
                    }
                    if (code != 404 && code != 429 && code != 503) break
                } catch (e: Exception) {
                    runCatching { conn.disconnect() }
                    lastErr = "Network error (${e.javaClass.simpleName}) — showing local matches"
                }
            }
        } else {
            val rawBase = baseUrl.ifBlank { AiToolRouter.DEFAULT_BASE_URL }.trimEnd('/')
            val cleanBase = if (rawBase.contains("generativelanguage.googleapis.com", ignoreCase = true)) {
                AiToolRouter.DEFAULT_BASE_URL
            } else rawBase
            val url = URL("$cleanBase/chat/completions")
            val vlmCandidates = buildList {
                if (AiToolRouter.isVisionCapableModel(cleanModel)) add(cleanModel)
                add(AiToolRouter.DEFAULT_MODEL_ID)
                add("qwen/qwen2.5-vl-72b-instruct")
            }.distinct()

            for (mdl in vlmCandidates) {
                val bodyObj = JSONObject()
                    .put("model", mdl)
                    .put("temperature", 0.0)
                    .put("max_tokens", 640)
                    .put(
                        "messages",
                        JSONArray().put(
                            JSONObject().put("role", "user").put(
                                "content",
                                JSONArray()
                                    .put(JSONObject().put("type", "text").put("text", promptText))
                                    .put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$sketchB64")))
                            )
                        )
                    )
                var code = 0
                var resp = ""
                try {
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 2500
                        readTimeout = 5500
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Authorization", "Bearer $cleanKey")
                    }
                    conn.outputStream.use { it.write(bodyObj.toString().toByteArray(Charsets.UTF_8)) }
                    code = conn.responseCode
                    resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
                    conn.disconnect()
                    if (code in 200..299) {
                        val msgObj = JSONObject(resp).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                        val contentStr = msgObj?.optString("content", "")?.takeIf { it != "null" }.orEmpty()
                        val reasonStr = msgObj?.optString("reasoning_content", "")?.takeIf { it != "null" }.orEmpty()
                        val stripped = (if (contentStr.isNotBlank()) contentStr else reasonStr)
                            .replace(Regex("<think>.*?</think>", RegexOption.DOT_MATCHES_ALL), "")
                            .replace(Regex("<think>.*", RegexOption.DOT_MATCHES_ALL), "")
                            .trim()
                        if (stripped.isNotBlank()) {
                            rawAnswer = stripped
                            lastErr = null
                            break
                        }
                    } else {
                        lastErr = "Vision AI error (HTTP $code) — showing local matches"
                    }
                } catch (e: Exception) {
                    lastErr = "Network error (${e.javaClass.simpleName}) — showing local matches"
                }
            }
        }

        if (rawAnswer.isBlank()) return emptyList<String>() to (lastErr ?: "No match from Vision AI — showing local matches")
        val catalogList = CATALOG_NAMES.split(",").map { it.trim() }.filter { it.isNotBlank() }
        val catalogMap = catalogList.associateBy { it.lowercase() }
        val bannedWords = listOf("looking", "scan", "catalog", "think", "because", "seems", "appears", "the top", "define", "yes", "no")
        val cleaned = rawAnswer.trim().replace(Regex("""["'`*#]"""), "").replace("\n", ",")
        val out = mutableListOf<String>()
        for (rawTok in cleaned.split(",", "|")) {
            val tok = rawTok.replace(Regex("^[0-9]+[.)]\\s*"), "").trim().trimEnd('.')
            if (tok.isBlank() || tok.length > 28 || tok.contains(":") || tok.split(Regex("\\s+")).size > 3) continue
            val low = tok.lowercase()
            if (bannedWords.any { low.contains(it) }) continue
            val resolved = when {
                GEOMETRIC_SHAPES.containsKey(low) -> tok
                ALIAS_MAP.containsKey(low) -> ALIAS_MAP[low]!!
                catalogMap.containsKey(low) -> catalogMap[low]!!
                else -> AiBlueprintEngine.search(tok, limit = 1).firstOrNull()?.name
            }
            if (!resolved.isNullOrBlank()) out.add(resolved)
        }
        return out.distinctBy { it.lowercase() }.take(3) to null
    }

    private fun detectSingleStrokeKind(raw: List<Offset>): ShapeKind? {
        if (raw.size < 6) return null
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var pathLen = 0f
        for (i in raw.indices) {
            val p = raw[i]
            minX = min(minX, p.x)
            maxX = max(maxX, p.x)
            minY = min(minY, p.y)
            maxY = max(maxY, p.y)
            if (i > 0) pathLen += hypot(p.x - raw[i - 1].x, p.y - raw[i - 1].y)
        }
        val w = (maxX - minX).coerceAtLeast(1f)
        val h = (maxY - minY).coerceAtLeast(1f)
        val diag = hypot(w, h)
        val endDist = hypot(raw.last().x - raw.first().x, raw.last().y - raw.first().y)
        if (endDist > 0.85f * pathLen && pathLen > 24f) return ShapeKind.LINE
        val closed = endDist < max(48f, 0.32f * diag)
        if (!closed) return null
        // Shoelace area & fill ratio vs bounding box
        var area = 0f
        for (i in raw.indices) {
            val p1 = raw[i]
            val p2 = raw[(i + 1) % raw.size]
            area += (p1.x * p2.y - p2.x * p1.y)
        }
        val fillRatio = abs(area * 0.5f) / (w * h)
        val aspect = max(w, h) / min(w, h)
        val corners = countPolygonCorners(raw, max(12f, diag * 0.085f))
        return when {
            corners == 3 -> if (isRightTriangleStroke(raw)) ShapeKind.RIGHT_TRIANGLE else ShapeKind.TRIANGLE
            corners == 4 -> {
                if (fillRatio < 0.68f) ShapeKind.DIAMOND
                else if (aspect < 1.24f) ShapeKind.SQUARE
                else ShapeKind.RECTANGLE
            }
            corners == 5 -> ShapeKind.PENTAGON
            corners == 6 -> ShapeKind.HEXAGON
            corners >= 8 && fillRatio < 0.56f -> ShapeKind.STAR
            fillRatio > 0.84f -> if (aspect < 1.22f) ShapeKind.SQUARE else ShapeKind.RECTANGLE
            fillRatio in 0.64f..0.84f -> if (aspect < 1.22f) ShapeKind.CIRCLE else ShapeKind.ELLIPSE
            fillRatio in 0.42f..0.64f -> ShapeKind.TRIANGLE
            fillRatio < 0.42f -> ShapeKind.STAR
            else -> ShapeKind.CIRCLE
        }
    }


    private fun countPolygonCorners(pts: List<Offset>, eps: Float): Int {
        if (pts.size < 6) return 0
        fun perpDist(p: Offset, a: Offset, b: Offset): Float {
            val dx = b.x - a.x
            val dy = b.y - a.y
            val lenSq = dx * dx + dy * dy
            if (lenSq < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
            val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
            return hypot(p.x - (a.x + t * dx), p.y - (a.y + t * dy))
        }
        fun rdp(sub: List<Offset>): List<Offset> {
            if (sub.size <= 2) return sub
            var maxD = 0f
            var idx = 0
            for (i in 1 until sub.lastIndex) {
                val d = perpDist(sub[i], sub.first(), sub.last())
                if (d > maxD) {
                    maxD = d
                    idx = i
                }
            }
            return if (maxD > eps) {
                val l = rdp(sub.subList(0, idx + 1))
                val r = rdp(sub.subList(idx, sub.size))
                l.dropLast(1) + r
            } else {
                listOf(sub.first(), sub.last())
            }
        }
        val simplified = rdp(pts)
        return (simplified.size - 1).coerceAtLeast(0)
    }

    private val ALIAS_MAP = mapOf(
        "cuboid" to "Cube", "box" to "Cube", "dice" to "Cube", "3d cube" to "Cube", "block" to "Cube",
        "ball" to "Sphere", "globe" to "Earth Layers", "earth" to "Earth Layers", "planet" to "Saturn",
        "volcano" to "Pyramid", "mountain" to "Pyramid", "tent" to "Triangle", "ice cream" to "Cone", "ice cream cone" to "Cone", "ufo" to "Saturn", "spaceship" to "Rocket",
        "cell" to "Plant Cell", "nucleus" to "Animal Cell", "atom" to "Bohr Atom", "molecule" to "DNA Helix",
        "flask" to "Conical Flask", "test tube" to "Beaker", "clock" to "Wall Clock", "watch" to "Wall Clock",
        "book" to "Open Book", "notebook" to "Open Book", "phone" to "Smartphone", "mobile" to "Smartphone",
        "computer" to "Laptop", "pc" to "Laptop", "monitor" to "Laptop",
        "truck" to "School Bus", "bus" to "School Bus", "van" to "School Bus",
        "bike" to "Bicycle", "cycle" to "Bicycle", "motorbike" to "Motorcycle",
        "plane" to "Airplane", "jet" to "Airplane", "ship" to "Sailboat", "boat" to "Sailboat",
        "tree" to "Oak Tree", "flower" to "Sunflower", "plant" to "Rose", "leaf" to "Oak Tree",
        "home" to "House", "building" to "House", "hut" to "House",
        "person" to "Boy", "man" to "Boy", "woman" to "Girl", "face" to "Boy", "smiley" to "Boy",
        "guitar" to "Acoustic Guitar", "bat" to "Cricket Bat", "soccer" to "Football", "cup" to "Trophy",
        "fish" to "Goldfish", "bird" to "Parrot", "bee" to "Honeybee", "dino" to "T-Rex", "dinosaur" to "T-Rex"
    )

    private fun isRightTriangleStroke(pts: List<Offset>): Boolean {
        if (pts.size < 6) return false
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in pts) {
            minX = min(minX, p.x); maxX = max(maxX, p.x)
            minY = min(minY, p.y); maxY = max(maxY, p.y)
        }
        val w = (maxX - minX).coerceAtLeast(1f)
        val h = (maxY - minY).coerceAtLeast(1f)
        val unitCorners = listOf(0f to 0f, 1f to 0f, 1f to 1f, 0f to 1f)
        val cornerMinDists = unitCorners.map { (ux, uy) ->
            var best = Float.MAX_VALUE
            for (p in pts) {
                val dx = (p.x - minX) / w - ux
                val dy = (p.y - minY) / h - uy
                val d = dx * dx + dy * dy
                if (d < best) best = d
            }
            best
        }
        val maxEmpty = cornerMinDists.maxOrNull() ?: 0f
        val minOcc = cornerMinDists.minOrNull() ?: 0f
        return maxEmpty > 0.14f && minOcc < 0.035f
    }

    private fun buildOrientedGeometricPoints(
        kind: ShapeKind,
        sourceStrokes: List<BoardStroke>,
        minX: Float,
        minY: Float,
        maxX: Float,
        maxY: Float
    ): List<Offset> {
        val srcPts = sourceStrokes.flatMap { it.points }
        if (srcPts.size < 2) return ShapeUtils.buildShapePoints(kind, Offset(minX, minY), Offset(maxX, maxY))
        var sMinX = Float.MAX_VALUE; var sMaxX = -Float.MAX_VALUE
        var sMinY = Float.MAX_VALUE; var sMaxY = -Float.MAX_VALUE
        for (p in srcPts) {
            sMinX = min(sMinX, p.x); sMaxX = max(sMaxX, p.x)
            sMinY = min(sMinY, p.y); sMaxY = max(sMaxY, p.y)
        }
        val sw = (sMaxX - sMinX).coerceAtLeast(1f)
        val sh = (sMaxY - sMinY).coerceAtLeast(1f)
        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f

        return when (kind) {
            ShapeKind.TRIANGLE, ShapeKind.ISOSCELES_TRIANGLE -> {
                val topPts = srcPts.filter { it.y <= sMinY + sh * 0.28f }
                val botPts = srcPts.filter { it.y >= sMaxY - sh * 0.28f }
                val leftPts = srcPts.filter { it.x <= sMinX + sw * 0.28f }
                val rightPts = srcPts.filter { it.x >= sMaxX - sw * 0.28f }
                val topSpan = if (topPts.isNotEmpty()) topPts.maxOf { it.x } - topPts.minOf { it.x } else 0f
                val botSpan = if (botPts.isNotEmpty()) botPts.maxOf { it.x } - botPts.minOf { it.x } else 0f
                val leftSpan = if (leftPts.isNotEmpty()) leftPts.maxOf { it.y } - leftPts.minOf { it.y } else 0f
                val rightSpan = if (rightPts.isNotEmpty()) rightPts.maxOf { it.y } - rightPts.minOf { it.y } else 0f
                when {
                    topSpan > botSpan * 1.35f && topSpan > sw * 0.42f ->
                        listOf(Offset(minX, minY), Offset(maxX, minY), Offset(cx, maxY), Offset(minX, minY))
                    leftSpan > rightSpan * 1.35f && leftSpan > sh * 0.42f && botSpan <= topSpan * 1.35f ->
                        listOf(Offset(minX, minY), Offset(maxX, cy), Offset(minX, maxY), Offset(minX, minY))
                    rightSpan > leftSpan * 1.35f && rightSpan > sh * 0.42f && botSpan <= topSpan * 1.35f ->
                        listOf(Offset(maxX, minY), Offset(maxX, maxY), Offset(minX, cy), Offset(maxX, minY))
                    else ->
                        listOf(Offset(cx, minY), Offset(maxX, maxY), Offset(minX, maxY), Offset(cx, minY))
                }
            }
            ShapeKind.RIGHT_TRIANGLE -> {
                val unitCorners = listOf(0f to 0f, 1f to 0f, 1f to 1f, 0f to 1f)
                var emptyIdx = 2
                var maxEmptyDist = -1f
                unitCorners.forEachIndexed { idx, (ux, uy) ->
                    var minD = Float.MAX_VALUE
                    for (p in srcPts) {
                        val dx = (p.x - sMinX) / sw - ux
                        val dy = (p.y - sMinY) / sh - uy
                        val d = dx * dx + dy * dy
                        if (d < minD) minD = d
                    }
                    if (minD > maxEmptyDist) {
                        maxEmptyDist = minD
                        emptyIdx = idx
                    }
                }
                // Opposite corner to the empty hypotenuse-side corner is the 90-degree vertex
                when ((emptyIdx + 2) % 4) {
                    0 -> listOf(Offset(minX, minY), Offset(maxX, minY), Offset(minX, maxY), Offset(minX, minY))
                    1 -> listOf(Offset(maxX, minY), Offset(maxX, maxY), Offset(minX, minY), Offset(maxX, minY))
                    2 -> listOf(Offset(maxX, maxY), Offset(minX, maxY), Offset(maxX, minY), Offset(maxX, maxY))
                    else -> listOf(Offset(minX, maxY), Offset(minX, minY), Offset(maxX, maxY), Offset(minX, maxY))
                }
            }
            ShapeKind.LINE, ShapeKind.DASHED_LINE, ShapeKind.ARROW, ShapeKind.DOUBLE_ARROW -> {
                val rawStart = sourceStrokes.first().points.first()
                val rawEnd = sourceStrokes.last().points.last()
                val tw = (maxX - minX).coerceAtLeast(1f)
                val th = (maxY - minY).coerceAtLeast(1f)
                var p1 = Offset(minX + ((rawStart.x - sMinX) / sw) * tw, minY + ((rawStart.y - sMinY) / sh) * th)
                var p2 = Offset(minX + ((rawEnd.x - sMinX) / sw) * tw, minY + ((rawEnd.y - sMinY) / sh) * th)
                val dx = p2.x - p1.x
                val dy = p2.y - p1.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)
                if (abs(dy) < dist * 0.14f) {
                    val midY = (p1.y + p2.y) / 2f
                    p1 = Offset(p1.x, midY)
                    p2 = Offset(p2.x, midY)
                } else if (abs(dx) < dist * 0.14f) {
                    val midX = (p1.x + p2.x) / 2f
                    p1 = Offset(midX, p1.y)
                    p2 = Offset(midX, p2.y)
                }
                ShapeUtils.buildShapePoints(kind, p1, p2)
            }
            else -> ShapeUtils.buildShapePoints(kind, Offset(minX, minY), Offset(maxX, maxY))
        }
    }

    private fun buildStrokesForMatch(
        name: String,
        cx: Float,
        cy: Float,
        minX: Float,
        minY: Float,
        maxX: Float,
        maxY: Float,
        sizePx: Float,
        activeColor: Color,
        strokeWidth: Float,
        isRainbow: Boolean,
        sourceStrokes: List<BoardStroke> = emptyList()
    ): List<BoardStroke> {
        val rawKey = name.trim().lowercase()
        val resolvedName = ALIAS_MAP[rawKey]
            ?: ALIAS_MAP.entries.firstOrNull { rawKey.contains(it.key) }?.value
            ?: name.trim()
        val key = resolvedName.lowercase()
        val boldWidth = strokeWidth.coerceAtLeast(4.8f)

        val geomKind = GEOMETRIC_SHAPES[key]
        if (geomKind != null) {
            val pts = buildOrientedGeometricPoints(geomKind, sourceStrokes, minX, minY, maxX, maxY)
            return if (pts.size >= 2) {
                listOf(BoardStroke(System.nanoTime(), pts, activeColor, boldWidth, isGeometric = true, isRainbow = isRainbow))
            } else emptyList()
        }

        val bpMatch = AiBlueprintEngine.buildBlueprintStrokes(
            name = resolvedName,
            cx = cx,
            cy = cy,
            sizePx = sizePx,
            strokeWidth = boldWidth,
            isRainbow = isRainbow,
            colorOverride = if (isRainbow) null else activeColor
        )
        if (bpMatch != null) {
            return bpMatch.second.map { st ->
                st.copy(width = (st.width * 1.32f).coerceIn(3.6f, 7.2f))
            }
        }

        val fallbackKind = detectSingleStrokeKind(listOf(Offset(minX, minY), Offset(maxX, minY), Offset(maxX, maxY), Offset(minX, maxY)))
            ?: ShapeKind.CIRCLE
        val pts = ShapeUtils.buildShapePoints(fallbackKind, Offset(minX, minY), Offset(maxX, maxY))
        return listOf(BoardStroke(System.nanoTime(), pts, activeColor, boldWidth, isGeometric = true, isRainbow = isRainbow))
    }
}
