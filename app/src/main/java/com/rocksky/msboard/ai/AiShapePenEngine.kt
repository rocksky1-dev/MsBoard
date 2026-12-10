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
        "House, Taj Mahal, Eiffel Tower, Pyramid, India Gate, Car, School Bus, Bicycle, Motorcycle, Airplane, Helicopter, Rocket, Sailboat, Train, " +
        "Fish, Goldfish, Shark, Whale, Dolphin, Octopus, Starfish, Crab, Sea Turtle, Butterfly, Honeybee, Ladybug, Spider, Ant, Snail, " +
        "Eagle, Owl, Peacock, Parrot, Duck, Penguin, Flamingo, Swan, Cat, Dog, Lion, Tiger, Elephant, Giraffe, Rabbit, Cow, Horse, Camel, Monkey, Bear, Panda, Snake, Frog, T-Rex, " +
        "Human Heart, Human Brain, Lungs, Kidney, Plant Cell, Animal Cell, DNA Helix, Bohr Atom, Conical Flask, Beaker, Microscope, Solar System, Saturn, Earth Layers, Interstellar Black Hole, " +
        "Boy, Girl, Doraemon, Pikachu, Goku, Naruto, Tanjiro, Spider-Man, Iron Man, Thor, Batman, Superman, " +
        "Laptop, Smartphone, Open Book, Wall Clock, Acoustic Guitar, Football, Cricket Bat, Wrench, Hammer, Scissors, Umbrella, Key, Trophy"

    data class ShapePenCandidate(
        val name: String,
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
        val candidates: List<ShapePenCandidate>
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

        // Online AI path when API key is configured
        if (apiKey.isNotBlank()) {
            val sketchB64 = renderSketchBase64(strokes, minX, minY, w, h)
            val guessedName = if (sketchB64.isNotBlank()) {
                runCatching {
                    recognizeWithAiFast(baseUrl, modelId, apiKey, sketchB64, strokes.size, w / h)
                }.getOrNull()
            } else null

            if (!guessedName.isNullOrBlank()) {
                val builtStrokes = buildStrokesForMatch(
                    name = guessedName,
                    cx = cx,
                    cy = cy,
                    minX = minX,
                    minY = minY,
                    maxX = maxX,
                    maxY = maxY,
                    sizePx = sizePx,
                    activeColor = activeColor,
                    strokeWidth = strokeWidth,
                    isRainbow = isRainbow
                )
                if (builtStrokes.isNotEmpty()) {
                    return@withContext ShapePenOutcome.AutoReplaced(guessedName, builtStrokes)
                }
            }
        }

        // Offline / No-API / Network-Failed path -> show 10 ranked diagram candidates next to outlined sketch!
        val candidates = rankTop10Candidates(strokes, w, h, activeColor, isRainbow)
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
                candidates = candidates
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
            isRainbow = isRainbow
        )
    }

    private fun rankTop10Candidates(
        strokes: List<BoardStroke>,
        w: Float,
        h: Float,
        activeColor: Color,
        isRainbow: Boolean
    ): List<ShapePenCandidate> {
        val aspect = w / h.coerceAtLeast(1f)
        val firstShape = if (strokes.size == 1) detectSingleStrokeKind(strokes.first().points) else null
        val names = linkedSetOf<String>()

        // Primary geometric guess first
        when (firstShape) {
            ShapeKind.CIRCLE -> names.addAll(listOf("Circle", "Oval", "Sun", "Apple", "Football", "Wall Clock", "Orange", "Earth Layers", "Boy", "Sunflower"))
            ShapeKind.ELLIPSE -> names.addAll(listOf("Oval", "Circle", "Mango", "Human Brain", "Goldfish", "Cloud", "Watermelon", "Human Eye", "Saturn", "Rocket"))
            ShapeKind.SQUARE, ShapeKind.RECTANGLE -> names.addAll(listOf("Square", "Rectangle", "House", "Laptop", "Open Book", "Cube", "Plant Cell", "Smartphone", "Beaker", "Road"))
            ShapeKind.TRIANGLE, ShapeKind.RIGHT_TRIANGLE -> names.addAll(listOf("Triangle", "Right Triangle", "Pyramid", "Cone", "Pine Tree", "Triangle", "Carrot", "Sailboat", "Rocket", "Arrow"))
            ShapeKind.STAR -> names.addAll(listOf("Star", "Starfish", "Sun", "Sunflower", "Trophy", "Star", "Rocket", "Trophy", "Diamond", "Pentagon"))
            ShapeKind.HEART -> names.addAll(listOf("Heart", "Human Heart", "Apple", "Strawberry", "Butterfly", "Rose", "Sunflower", "Mango", "Mango", "Cherry"))
            ShapeKind.DIAMOND, ShapeKind.RHOMBUS -> names.addAll(listOf("Diamond", "Square", "Diamond", "Star", "Arrow", "Triangle", "Hexagon", "Pentagon", "Hexagon", "Pyramid"))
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

        // Pad to 10 guaranteed valid candidates
        val fallbackPool = listOf("Circle", "Square", "Triangle", "Star", "Heart", "Apple", "Sun", "Cloud", "House", "Rocket", "Goldfish", "Butterfly", "Car", "Sunflower")
        for (item in fallbackPool) {
            if (names.size >= 10) break
            names.add(item)
        }

        return names.take(10).map { nm ->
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
                isRainbow = isRainbow
            )
            ShapePenCandidate(nm, preview)
        }
    }

    private fun renderSketchBase64(
        strokes: List<BoardStroke>,
        minX: Float,
        minY: Float,
        w: Float,
        h: Float
    ): String {
        val dim = 224
        val pad = 20f
        val scale = (dim - pad * 2f) / max(w, h).coerceAtLeast(1f)
        val ox = (dim - w * scale) / 2f - minX * scale
        val oy = (dim - h * scale) / 2f - minY * scale
        val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.RGB_565)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 6f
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
        bmp.compress(Bitmap.CompressFormat.JPEG, 76, baos)
        bmp.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    private fun recognizeWithAiFast(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        sketchB64: String,
        strokeCount: Int,
        aspect: Float
    ): String? {
        val cleanKey = apiKey.trim()
        val cleanModel = modelId.ifBlank { AiToolRouter.DEFAULT_MODEL_ID }.trim()
        val isGemini = baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true) ||
            cleanModel.startsWith("gemini", ignoreCase = true) ||
            cleanKey.startsWith("AIza")

        val promptText = "Identify this hand-drawn rough sketch ($strokeCount stroke(s), aspect=${"%.2f".format(aspect)}). " +
            "Reply with ONLY ONE exact matching name from this list (no extra words, no punctuation): $CATALOG_NAMES"

        val rawAnswer: String = if (isGemini) {
            val gm = if (cleanModel.startsWith("gemini", ignoreCase = true)) cleanModel else "gemini-2.5-flash"
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$gm:generateContent?key=$cleanKey")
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
                JSONObject().put("temperature", 0.0).put("maxOutputTokens", 36)
            ).toString()
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
            conn.disconnect()
            if (code !in 200..299) return null
            JSONObject(resp).optJSONArray("candidates")?.optJSONObject(0)
                ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                ?.optString("text", "") ?: ""
        } else {
            val cleanBase = baseUrl.ifBlank { AiToolRouter.DEFAULT_BASE_URL }.trimEnd('/')
            val url = URL("$cleanBase/chat/completions")
            val body = JSONObject()
                .put("model", cleanModel)
                .put("temperature", 0.0)
                .put("max_tokens", 36)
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
                ).toString()
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $cleanKey")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText() ?: ""
            conn.disconnect()
            if (code !in 200..299) return null
            JSONObject(resp).optJSONArray("choices")?.optJSONObject(0)
                ?.optJSONObject("message")?.optString("content", "") ?: ""
        }

        val cleaned = rawAnswer.trim().replace(Regex("[\"'`.*#]"), "").lines().firstOrNull()?.trim() ?: ""
        return cleaned.takeIf { it.isNotBlank() && it.length <= 40 }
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
        return when {
            fillRatio > 0.84f -> if (aspect < 1.22f) ShapeKind.SQUARE else ShapeKind.RECTANGLE
            fillRatio in 0.65f..0.84f -> if (aspect < 1.22f) ShapeKind.CIRCLE else ShapeKind.ELLIPSE
            fillRatio in 0.42f..0.64f -> ShapeKind.TRIANGLE
            fillRatio < 0.42f -> ShapeKind.STAR
            else -> ShapeKind.CIRCLE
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
        isRainbow: Boolean
    ): List<BoardStroke> {
        val key = name.trim().lowercase()
        val geomKind = GEOMETRIC_SHAPES[key]
        if (geomKind != null) {
            val start = Offset(minX, minY)
            val end = Offset(maxX, maxY)
            val pts = ShapeUtils.buildShapePoints(geomKind, start, end)
            return if (pts.size >= 2) {
                listOf(BoardStroke(System.nanoTime(), pts, activeColor, strokeWidth, isGeometric = true, isRainbow = isRainbow))
            } else emptyList()
        }

        val bpMatch = AiBlueprintEngine.buildBlueprintStrokes(
            name = name,
            cx = cx,
            cy = cy,
            sizePx = sizePx,
            strokeWidth = strokeWidth,
            isRainbow = isRainbow,
            colorOverride = null
        )
        if (bpMatch != null) return bpMatch.second

        val pts = ShapeUtils.buildShapePoints(ShapeKind.CIRCLE, Offset(minX, minY), Offset(maxX, maxY))
        return listOf(BoardStroke(System.nanoTime(), pts, activeColor, strokeWidth, isGeometric = true, isRainbow = isRainbow))
    }
}
