package com.rocksky.msboard.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

data class SketchfabModelResult(
    val uid: String,
    val name: String,
    val author: String,
    val viewCount: Int,
    val likeCount: Int = 0,
    val thumbnailUrl: String = "",
    val embedUrl: String
)

object SketchfabRepository {
    private val thumbCache = ConcurrentHashMap<String, Bitmap>()

    suspend fun loadThumbnail(url: String): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        thumbCache[url]?.let { return@withContext it }
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                instanceFollowRedirects = true
            }
            val bmp = conn.inputStream.use { BitmapFactory.decodeStream(it) }
            conn.disconnect()
            if (bmp != null) thumbCache[url] = bmp
            bmp
        }.getOrNull()
    }

    suspend fun searchModels(query: String): Result<List<SketchfabModelResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim().ifBlank { "human heart anatomy" }
            val q = URLEncoder.encode(trimmed, "UTF-8")
            val endpoint = "https://api.sketchfab.com/v3/search?type=models&q=$q&count=20&archives_flavours=false"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = if (code in 200..299) {
                conn.inputStream.bufferedReader().readText()
            } else {
                val err = conn.errorStream?.bufferedReader()?.readText().orEmpty()
                conn.disconnect()
                throw IllegalStateException("Sketchfab HTTP $code: $err")
            }
            conn.disconnect()

            val root = JSONObject(body)
            val resultsArr = root.optJSONArray("results") ?: return@runCatching emptyList()
            val out = mutableListOf<SketchfabModelResult>()
            val queryTokens = trimmed.lowercase().split(Regex("\\s+")).filter { it.length >= 2 }

            for (i in 0 until resultsArr.length()) {
                val item = resultsArr.optJSONObject(i) ?: continue
                val uid = item.optString("uid", "")
                val name = item.optString("name", "3D Model")
                if (uid.isBlank()) continue
                val userObj = item.optJSONObject("user")
                val author = userObj?.optString("displayName", "Sketchfab") ?: "Sketchfab"
                val views = item.optInt("viewCount", 0)
                val likes = item.optInt("likeCount", 0)

                // Pick crisp 256-512px preview photo from thumbnails.images
                var thumbUrl = ""
                val imgs = item.optJSONObject("thumbnails")?.optJSONArray("images")
                if (imgs != null && imgs.length() > 0) {
                    var bestScore = Int.MAX_VALUE
                    for (j in 0 until imgs.length()) {
                        val imgObj = imgs.optJSONObject(j) ?: continue
                        val u = imgObj.optString("url", "")
                        val w = imgObj.optInt("width", 0)
                        if (u.isNotBlank()) {
                            val diff = kotlin.math.abs(w - 360)
                            if (diff < bestScore) {
                                bestScore = diff
                                thumbUrl = u
                            }
                        }
                    }
                }

                val embedUrl = "https://sketchfab.com/models/$uid/embed?autostart=1&transparent=1&ui_infos=0&ui_watermark=0&ui_stop=0&ui_hint=0&ui_theme=dark"
                out.add(
                    SketchfabModelResult(
                        uid = uid,
                        name = name,
                        author = author,
                        viewCount = views,
                        likeCount = likes,
                        thumbnailUrl = thumbUrl,
                        embedUrl = embedUrl
                    )
                )
            }

            // Re-rank slightly so exact title token matches appear first while preserving Sketchfab relevance
            out.sortedByDescending { item ->
                val lowerName = item.name.lowercase()
                val tokenHits = queryTokens.count { lowerName.contains(it) }
                tokenHits * 10000 + item.likeCount.coerceAtMost(5000)
            }
        }
    }
}
