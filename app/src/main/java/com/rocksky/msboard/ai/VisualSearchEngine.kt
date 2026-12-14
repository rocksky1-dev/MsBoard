package com.rocksky.msboard.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.Base64
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.rocksky.msboard.model.BoardStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.max

data class VisualSearchImage(
    val url: String,
    val title: String,
    val bitmap: Bitmap
)

data class VisualAnalysisResult(
    val title: String,
    val query: String,
    val summary: String
)

object VisualSearchEngine {

    fun renderStrokesToBitmapBase64(strokes: List<BoardStroke>, sizePx: Int = 512): String? {
        val allPts = strokes.flatMap { it.points }
        if (allPts.isEmpty()) return null
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (p in allPts) {
            if (p.x < minX) minX = p.x
            if (p.y < minY) minY = p.y
            if (p.x > maxX) maxX = p.x
            if (p.y > maxY) maxY = p.y
        }
        val bw = (maxX - minX).coerceAtLeast(24f)
        val bh = (maxY - minY).coerceAtLeast(24f)
        val pad = 28f
        val scale = (sizePx - 2f * pad) / max(bw, bh)
        val offsetX = (sizePx - bw * scale) * 0.5f - minX * scale
        val offsetY = (sizePx - bh * scale) * 0.5f - minY * scale

        // Choose dark or white background based on average stroke brightness
        val avgLum = strokes.map {
            val c = it.color
            0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
        }.average()
        val bgColor = if (avgLum > 0.65) android.graphics.Color.rgb(15, 23, 42) else android.graphics.Color.WHITE

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(bgColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        for (s in strokes) {
            if (s.points.size < 2) continue
            paint.color = s.color.toArgb()
            paint.strokeWidth = (s.width * scale).coerceIn(3f, 18f)
            val path = Path()
            val p0 = s.points.first()
            path.moveTo(p0.x * scale + offsetX, p0.y * scale + offsetY)
            for (i in 1 until s.points.size) {
                val p = s.points[i]
                path.lineTo(p.x * scale + offsetX, p.y * scale + offsetY)
            }
            canvas.drawPath(path, paint)
        }

        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 88, baos)
        bmp.recycle()
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
    }

    suspend fun analyzeSelectionWithAi(
        baseUrl: String,
        modelId: String,
        apiKey: String,
        imageBase64: String
    ): VisualAnalysisResult = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext VisualAnalysisResult(
                title = "Selected Drawing",
                query = "educational diagram",
                summary = "Add your AI API key in Settings for automatic visual recognition, or edit the search query below."
            )
        }
        val prompt = """
            Carefully read or identify the handwritten text, formula, object, or drawing in this smartboard selection image.
            Return ONLY valid JSON (no markdown fences) with keys:
            {"title": "short 2-3 word name", "query": "exact accurate Google Images search query for high-quality clear photo or labeled diagram", "summary": ""}
        """.trimIndent()

        val rawText = runCatching {
            val isGemini = cleanKey.startsWith("AIza") ||
                modelId.startsWith("gemini", ignoreCase = true) ||
                baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true)

            if (isGemini) {
                val gm = if (modelId.contains("gemini", ignoreCase = true)) modelId.trim() else "gemini-2.5-flash"
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$gm:generateContent?key=$cleanKey")
                val body = JSONObject().apply {
                    put("contents", JSONArray().put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", prompt))
                            put(JSONObject().put("inlineData", JSONObject().put("mimeType", "image/jpeg").put("data", imageBase64)))
                        })
                    }))
                    put("generationConfig", JSONObject().put("temperature", 0.2).put("maxOutputTokens", 220))
                }
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                }
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val resp = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
                conn.disconnect()
                val root = JSONObject(resp)
                root.optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")
                    ?.optJSONObject(0)?.optString("text", "").orEmpty()
            } else {
                val endpoint = baseUrl.trimEnd('/') + "/chat/completions"
                val url = URL(endpoint)
                val body = JSONObject().apply {
                    put("model", modelId.ifBlank { "gpt-4o-mini" })
                    put("temperature", 0.2)
                    put("max_tokens", 220)
                    put("messages", JSONArray().put(JSONObject().apply {
                        put("role", "user")
                        put("content", JSONArray().apply {
                            put(JSONObject().put("type", "text").put("text", prompt))
                            put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$imageBase64")))
                        })
                    }))
                }
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12000
                    readTimeout = 15000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $cleanKey")
                }
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val resp = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()?.readText().orEmpty()
                conn.disconnect()
                val root = JSONObject(resp)
                root.optJSONArray("choices")?.optJSONObject(0)
                    ?.optJSONObject("message")?.optString("content", "").orEmpty()
            }
        }.getOrDefault("")

        val cleaned = rawText.trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val parsed = runCatching {
            val sIdx = cleaned.indexOf('{')
            val eIdx = cleaned.lastIndexOf('}')
            if (sIdx >= 0 && eIdx > sIdx) JSONObject(cleaned.substring(sIdx, eIdx + 1)) else null
        }.getOrNull()

        val title = parsed?.optString("title", "").orEmpty().ifBlank { "Visual Match" }
        val query = parsed?.optString("query", "").orEmpty().ifBlank { "science diagram" }
        val summary = parsed?.optString("summary", "").orEmpty().ifBlank { "Showing related images for \"$query\"." }
        VisualAnalysisResult(title, query, summary)
    }

    suspend fun downloadOrDecodeBitmap(rawSrc: String): Bitmap? = withContext(Dispatchers.IO) {
        val trimmed = rawSrc.trim()
        if (trimmed.isBlank()) return@withContext null

        // Handle data:image/...;base64,... URIs directly
        if (trimmed.startsWith("data:image", ignoreCase = true)) {
            val commaIdx = trimmed.indexOf(',')
            if (commaIdx > 0 && commaIdx < trimmed.length - 1) {
                return@withContext runCatching {
                    val b64 = trimmed.substring(commaIdx + 1)
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                }.getOrNull()
            }
            return@withContext null
        }

        // Extract direct imgurl if Google imgres link was captured
        var targetUrl = trimmed
        if (targetUrl.contains("google.com/imgres", ignoreCase = true) && targetUrl.contains("imgurl=")) {
            runCatching {
                val queryPart = targetUrl.substringAfter("?", "")
                val imgUrlParam = queryPart.split("&").firstOrNull { it.startsWith("imgurl=") }?.substringAfter("imgurl=")
                if (!imgUrlParam.isNullOrBlank()) {
                    targetUrl = java.net.URLDecoder.decode(imgUrlParam, "UTF-8")
                }
            }
        }
        if (targetUrl.startsWith("//")) targetUrl = "https:$targetUrl"
        if (!targetUrl.startsWith("http://") && !targetUrl.startsWith("https://")) return@withContext null

        runCatching {
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 9000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13; Pixel Tablet) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                setRequestProperty("Referer", "https://www.google.com/")
            }
            if (conn.responseCode in 200..299) {
                val bytes = conn.inputStream.use { it.readBytes() }
                conn.disconnect()
                if (bytes.size in 400..10_000_000) {
                    val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                } else null
            } else {
                conn.disconnect()
                null
            }
        }.getOrNull()
    }

    suspend fun searchImages(query: String, limit: Int = 10): List<VisualSearchImage> = withContext(Dispatchers.IO) {
        val cleanQ = query.trim().ifBlank { return@withContext emptyList() }
        val enc = URLEncoder.encode(cleanQ, "UTF-8")
        val candidateUrls = linkedSetOf<Pair<String, String>>()

        // Genuine Google Images search
        runCatching {
            val gUrl = URL("https://www.google.com/search?udm=2&tbm=isch&q=$enc&safe=active")
            val conn = (gUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 9000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
            val html = conn.inputStream.bufferedReader().readText()
            conn.disconnect()
            val regex = Regex("""https://[^"'\s<>\]+\.(?:jpg|jpeg|png|webp)(?:\?[^"'\s<>\]*)?""", RegexOption.IGNORE_CASE)
            for (m in regex.findAll(html)) {
                val u = m.value
                if (!u.contains("gstatic.com") && !u.contains("google.com") && !u.contains("favicon") && !u.contains("logo")) {
                    candidateUrls.add(u to cleanQ)
                    if (candidateUrls.size >= limit + 8) break
                }
            }
            if (candidateUrls.size < limit) {
                val thumbRegex = Regex("""https://encrypted-tbn0\.gstatic\.com/images\?q=tbn:[^"'\s<>\]+""")
                for (m in thumbRegex.findAll(html)) {
                    val u = m.value.replace("\u003d", "=").replace("\u0026", "&")
                    candidateUrls.add(u to cleanQ)
                    if (candidateUrls.size >= limit + 6) break
                }
            }
        }

        coroutineScope {
            candidateUrls.take(limit + 4).map { (u, title) ->
                async {
                    val bmp = downloadOrDecodeBitmap(u)
                    if (bmp != null && bmp.width >= 60 && bmp.height >= 60) {
                        VisualSearchImage(u, title, bmp)
                    } else null
                }
            }.awaitAll().filterNotNull().take(limit)
        }
    }
}
