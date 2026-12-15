package com.rocksky.msboard.ai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class GraphStyle(val label: String, val accentHex: Long, val defaultExpr: String, val xMin: Float, val xMax: Float, val yMin: Float, val yMax: Float) {
    TRIG_WAVE("Cyan Sine", 0xFF00F0FF, "sin(x)", -6.28f, 6.28f, -2.0f, 2.0f),
    COS_HARMONIC("Violet Harmonic", 0xFFC084FC, "sin(x) + 0.5*sin(3*x)", -6.28f, 6.28f, -2.2f, 2.2f),
    DAMPED_WAVE("Emerald Damped", 0xFF10B981, "exp(-0.18*abs(x))*cos(3*x)*1.6", -6.28f, 6.28f, -2.2f, 2.2f),
    PARABOLA("Amber Parabola", 0xFFF59E0B, "0.25*x^2 - 2", -5f, 5f, -4f, 6f),
    TAN_PULSE("Rose Sigmoid", 0xFFFB7185, "1.4*atan(x)", -6f, 6f, -2.5f, 2.5f),
    INTERFERENCE("Aurora Beat", 0xFF2DD4BF, "cos(3.5*x)*cos(0.5*x)*1.4", -6.28f, 6.28f, -2.0f, 2.0f),
    LINEAR("Linear", 0xFF22C55E, "2*x + 1", -6f, 6f, -10f, 10f),
    CUBIC("Cubic Poly", 0xFFF59E0B, "x^3 - 3*x", -3.5f, 3.5f, -6f, 6f),
    EXPONENTIAL("Exponential", 0xFFEF4444, "exp(x)", -3f, 3f, -1f, 12f),
    LOGARITHMIC("Logarithmic", 0xFF14B8A6, "ln(x)", 0.05f, 10f, -4f, 4f),
    CONIC_CIRCLE("Circle / Conic", 0xFFEC4899, "sqrt(16 - x^2)", -5f, 5f, -5f, 5f),
    ABSOLUTE("Modulus |x|", 0xFF06B6D4, "abs(x) - 2", -6f, 6f, -4f, 8f),
    HYPERBOLA("Hyperbola 1/x", 0xFFF97316, "2/x", -6f, 6f, -6f, 6f),
    STEP_FLOOR("Step Function", 0xFF8B5CF6, "floor(x)", -5f, 5f, -5f, 5f),
    AREA_INTEGRAL("Area Integral", 0xFF10B981, "0.4*x^2 + 1", -4f, 4f, -1f, 8f),
    BAR_CHART("Bar Graph", 0xFF3B82F6, "abs(sin(x))*8 + 2", 0f, 8f, 0f, 12f),
    SCATTER_FIT("Scatter + Fit", 0xFFEAB308, "1.3*x + 1.5", 0f, 8f, 0f, 12f),
    POLAR_ROSE("Polar Rose", 0xFFF43F5E, "cos(3*x)", -6.28f, 6.28f, -1.5f, 1.5f)
}

data class GraphSpec(
    val title: String,
    val expression: String,
    val style: GraphStyle,
    val xMin: Float,
    val xMax: Float,
    val yMin: Float,
    val yMax: Float
)

object GraphEngine {

    /**
     * Real recursive-descent math expression evaluator supporting:
     * +, -, *, /, ^, (), implicit multiplication (2x, 3sin(x)),
     * sin, cos, tan, asin, acos, atan, sqrt, abs, ln, log, exp, floor, ceil, pi, e, x
     */
    fun evaluateMath(rawExpr: String, xVal: Double): Double {
        val expr = normalizeExpr(rawExpr)
        if (expr.isEmpty()) return Double.NaN
        return try {
            val parser = ExprParser(expr, xVal)
            val res = parser.parseExpression()
            if (parser.pos < expr.length) Double.NaN else res
        } catch (_: Throwable) {
            Double.NaN
        }
    }

    private fun normalizeExpr(raw: String): String {
        var s = raw.trim()
            .replace("y=", "", ignoreCase = true)
            .replace("y =", "", ignoreCase = true)
            .replace("f(x)=", "", ignoreCase = true)
            .replace("f(x) =", "", ignoreCase = true)
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("π", "pi")
            .replace(" ", "")
            .lowercase()

        // Insert implicit '*' between digit/closing-paren/x and letter/opening-paren/x
        val out = StringBuilder()
        for (i in s.indices) {
            val c = s[i]
            if (i > 0) {
                val prev = s[i - 1]
                val prevIsNumOrXOrClose = prev.isDigit() || prev == ')' || prev == 'x'
                val curStartsFactor = c == '(' || c == 'x' || (c.isLetter() && prev.isDigit()) || (c.isLetter() && prev == ')') || (c.isLetter() && prev == 'x')
                if (prevIsNumOrXOrClose && curStartsFactor) {
                    // Avoid breaking function names like sin, cos, log10
                    if (!(prev.isLetter() && prev != 'x')) {
                        out.append('*')
                    }
                }
            }
            out.append(c)
        }
        return out.toString()
    }

    private class ExprParser(val s: String, val xVal: Double) {
        var pos = 0

        fun parseExpression(): Double {
            var v = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; v += parseTerm() }
                    '-' -> { pos++; v -= parseTerm() }
                    else -> break
                }
            }
            return v
        }

        private fun parseTerm(): Double {
            var v = parsePower()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; v *= parsePower() }
                    '/' -> { pos++; val d = parsePower(); v = if (abs(d) < 1e-9) Double.NaN else v / d }
                    else -> break
                }
            }
            return v
        }

        private fun parsePower(): Double {
            var v = parseUnary()
            if (pos < s.length && s[pos] == '^') {
                pos++
                val expV = parsePower()
                v = v.pow(expV)
            }
            return v
        }

        private fun parseUnary(): Double {
            if (pos < s.length && s[pos] == '+') { pos++; return parseUnary() }
            if (pos < s.length && s[pos] == '-') { pos++; return -parseUnary() }
            return parsePrimary()
        }

        private fun parsePrimary(): Double {
            if (pos >= s.length) return Double.NaN
            if (s[pos] == '(') {
                pos++
                val v = parseExpression()
                if (pos < s.length && s[pos] == ')') pos++
                return v
            }
            if (s[pos] == '|') {
                pos++
                val v = parseExpression()
                if (pos < s.length && s[pos] == '|') pos++
                return abs(v)
            }
            val start = pos
            if (s[pos].isDigit() || s[pos] == '.') {
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                return s.substring(start, pos).toDoubleOrNull() ?: Double.NaN
            }
            if (s[pos].isLetter()) {
                while (pos < s.length && s[pos].isLetter()) pos++
                val name = s.substring(start, pos)
                return when (name) {
                    "x" -> xVal
                    "pi" -> PI
                    "e" -> Math.E
                    else -> {
                        val arg = if (pos < s.length && s[pos] == '(') {
                            pos++
                            val inner = parseExpression()
                            if (pos < s.length && s[pos] == ')') pos++
                            inner
                        } else parseUnary()
                        when (name) {
                            "sin" -> sin(arg)
                            "cos" -> cos(arg)
                            "tan" -> tan(arg)
                            "asin" -> asin(arg)
                            "acos" -> acos(arg)
                            "atan" -> atan(arg)
                            "sqrt" -> if (arg < 0) Double.NaN else sqrt(arg)
                            "abs" -> abs(arg)
                            "ln" -> if (arg <= 0) Double.NaN else ln(arg)
                            "log" -> if (arg <= 0) Double.NaN else log10(arg)
                            "exp" -> exp(arg)
                            "floor" -> floor(arg)
                            "ceil" -> ceil(arg)
                            else -> Double.NaN
                        }
                    }
                }
            }
            return Double.NaN
        }
    }

    suspend fun analyzeHandwritingToGraph(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        imageBase64: String
    ): GraphSpec = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext GraphSpec(
                title = "Sine Wave: y = sin(x)",
                expression = "sin(x)",
                style = GraphStyle.TRIG_WAVE,
                xMin = -6.28f, xMax = 6.28f, yMin = -1.8f, yMax = 1.8f
            )
        }

        val prompt = """
            Carefully read the handwritten math equation, function, or expression in this smartboard selection image.
            Convert it into a plottable y = f(x) expression (using standard syntax: sin(x), cos(x), tan(x), x^2, x^3, exp(x), ln(x), sqrt(x), abs(x), floor(x), 1/x, 2*x+1) and choose the best 2D graph style from:
            TRIG_WAVE, COS_HARMONIC, DAMPED_WAVE, PARABOLA, TAN_PULSE, INTERFERENCE, LINEAR, CUBIC, EXPONENTIAL, LOGARITHMIC, CONIC_CIRCLE, ABSOLUTE, HYPERBOLA, STEP_FLOOR, AREA_INTEGRAL, BAR_CHART, SCATTER_FIT, POLAR_ROSE.
            Return ONLY valid JSON (no markdown fences) with keys:
            {"title": "short title like y = x^2", "expression": "valid f(x)", "style": "ENUM_NAME", "xMin": -6.0, "xMax": 6.0, "yMin": -6.0, "yMax": 6.0}
        """.trimIndent()

        val cleanModel = modelId.trim()
        val isGemini = cleanKey.startsWith("AIza") ||
            cleanModel.startsWith("gemini", ignoreCase = true) ||
            baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true)

        var rawText = ""

        if (isGemini) {
            val candidates = listOf(
                cleanModel.takeIf { it.startsWith("gemini", ignoreCase = true) },
                "gemini-2.5-flash",
                "gemini-2.0-flash"
            ).filterNotNull().distinct()

            for (gm in candidates) {
                var conn: HttpURLConnection? = null
                try {
                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$gm:generateContent?key=$cleanKey")
                    val body = JSONObject().apply {
                        put("contents", JSONArray().put(JSONObject().apply {
                            put("parts", JSONArray().apply {
                                put(JSONObject().put("text", prompt))
                                put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg").put("data", imageBase64)))
                            })
                        }))
                        put("generationConfig", JSONObject().put("temperature", 0.1).put("maxOutputTokens", 512))
                    }
                    conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"; connectTimeout = 10000; readTimeout = 15000; doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                    }
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
                    conn.disconnect()
                    if (code in 200..299) {
                        val txt = JSONObject(resp).optJSONArray("candidates")?.optJSONObject(0)
                            ?.optJSONObject("content")?.optJSONArray("parts")
                            ?.optJSONObject(0)?.optString("text", "").orEmpty()
                            .replace(Regex("<think>.*?</think>", RegexOption.DOT_MATCHES_ALL), "")
                            .trim()
                        if (txt.isNotBlank()) {
                            rawText = txt
                            break
                        }
                    }
                    if (code != 404 && code != 429 && code != 503) break
                } catch (_: Exception) {
                    runCatching { conn?.disconnect() }
                }
            }
        } else {
            val rawBase = baseUrl.ifBlank { AiToolRouter.DEFAULT_BASE_URL }.trimEnd('/')
            val cleanBase = if (rawBase.contains("generativelanguage.googleapis.com", ignoreCase = true)) {
                AiToolRouter.DEFAULT_BASE_URL
            } else rawBase
            val chatVisionModel = if (AiToolRouter.isVisionCapableModel(cleanModel)) cleanModel else AiToolRouter.DEFAULT_MODEL_ID
            val vlmCandidates = listOf(chatVisionModel, AiToolRouter.DEFAULT_MODEL_ID).distinct()

            for (mdl in vlmCandidates) {
                var conn: HttpURLConnection? = null
                try {
                    val body = JSONObject().apply {
                        put("model", mdl)
                        put("temperature", 0.1)
                        put("max_tokens", 1024)
                        put("messages", JSONArray().put(JSONObject().apply {
                            put("role", "user")
                            put("content", JSONArray().apply {
                                put(JSONObject().put("type", "text").put("text", prompt))
                                put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$imageBase64")))
                            })
                        }))
                    }
                    conn = (URL("$cleanBase/chat/completions").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"; connectTimeout = 10000; readTimeout = 15000; doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                        setRequestProperty("Authorization", "Bearer $cleanKey")
                    }
                    conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                    val code = conn.responseCode
                    val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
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
                            rawText = stripped
                            break
                        }
                    }
                    if (code != 404 && code != 429 && code != 503) break
                } catch (_: Exception) {
                    runCatching { conn?.disconnect() }
                }
            }
        }

        val cleaned = rawText.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val obj = runCatching {
            val sIdx = cleaned.indexOf('{')
            val eIdx = cleaned.lastIndexOf('}')
            if (sIdx >= 0 && eIdx > sIdx) JSONObject(cleaned.substring(sIdx, eIdx + 1)) else null
        }.getOrNull()

        val styleName = obj?.optString("style", "TRIG_WAVE").orEmpty()
        val style = GraphStyle.values().firstOrNull { it.name.equals(styleName, ignoreCase = true) } ?: GraphStyle.TRIG_WAVE
        val expr = obj?.optString("expression", "").orEmpty().ifBlank { style.defaultExpr }
        val title = obj?.optString("title", "").orEmpty().ifBlank { "${style.label}: y = $expr" }
        val xMin = obj?.optDouble("xMin", style.xMin.toDouble())?.toFloat() ?: style.xMin
        val xMax = obj?.optDouble("xMax", style.xMax.toDouble())?.toFloat() ?: style.xMax
        val yMin = obj?.optDouble("yMin", style.yMin.toDouble())?.toFloat() ?: style.yMin
        val yMax = obj?.optDouble("yMax", style.yMax.toDouble())?.toFloat() ?: style.yMax

        GraphSpec(
            title = title,
            expression = expr,
            style = style,
            xMin = xMin.coerceAtMost(xMax - 0.5f),
            xMax = xMax.coerceAtLeast(xMin + 0.5f),
            yMin = yMin.coerceAtMost(yMax - 0.5f),
            yMax = yMax.coerceAtLeast(yMin + 0.5f)
        )
    }

    fun renderGraphToBitmap(spec: GraphSpec, w: Int = 960, h: Int = 620): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.rgb(11, 19, 36))

        val padL = 74f; val padR = 32f; val padT = 62f; val padB = 54f
        val plotW = w - padL - padR
        val plotH = h - padT - padB

        fun mapX(x: Float) = padL + ((x - spec.xMin) / (spec.xMax - spec.xMin)) * plotW
        fun mapY(y: Float) = padT + (1f - (y - spec.yMin) / (spec.yMax - spec.yMin)) * plotH

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(45, 56, 189, 248)
            strokeWidth = 1.5f
        }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(203, 213, 225)
            strokeWidth = 3f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(148, 163, 184)
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
        }

        // Grid lines
        for (i in 0..8) {
            val gx = padL + plotW * (i / 8f)
            canvas.drawLine(gx, padT, gx, padT + plotH, gridPaint)
            val xv = spec.xMin + (spec.xMax - spec.xMin) * (i / 8f)
            if (i % 2 == 0) canvas.drawText("%.1f".format(xv), gx - 16f, padT + plotH + 28f, labelPaint)
        }
        for (j in 0..6) {
            val gy = padT + plotH * (j / 6f)
            canvas.drawLine(padL, gy, padL + plotW, gy, gridPaint)
            val yv = spec.yMax - (spec.yMax - spec.yMin) * (j / 6f)
            if (j % 2 == 0) canvas.drawText("%.1f".format(yv), 12f, gy + 7f, labelPaint)
        }

        if (0f in spec.xMin..spec.xMax) {
            val zx = mapX(0f)
            canvas.drawLine(zx, padT, zx, padT + plotH, axisPaint)
        }
        if (0f in spec.yMin..spec.yMax) {
            val zy = mapY(0f)
            canvas.drawLine(padL, zy, padL + plotW, zy, axisPaint)
        }

        // Plot Curve
        val accentInt = spec.style.accentHex.toInt()
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(90, android.graphics.Color.red(accentInt), android.graphics.Color.green(accentInt), android.graphics.Color.blue(accentInt))
            style = Paint.Style.STROKE
            strokeWidth = 11f
            strokeCap = Paint.Cap.ROUND
        }
        val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentInt
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
        }

        val path = Path()
        var started = false
        val steps = 220
        for (k in 0..steps) {
            val xv = spec.xMin + (spec.xMax - spec.xMin) * (k / steps.toFloat())
            val yv = evaluateMath(spec.expression, xv.toDouble()).toFloat()
            if (yv.isFinite() && yv in (spec.yMin - 20f)..(spec.yMax + 20f)) {
                val sx = mapX(xv)
                val sy = mapY(yv).coerceIn(padT, padT + plotH)
                if (!started) {
                    path.moveTo(sx, sy); started = true
                } else {
                    path.lineTo(sx, sy)
                }
            } else {
                started = false
            }
        }
        canvas.drawPath(path, glowPaint)
        canvas.drawPath(path, curvePaint)

        // Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText("${spec.title}   [y = ${spec.expression}]", padL, 38f, titlePaint)
        return bmp
    }
}
