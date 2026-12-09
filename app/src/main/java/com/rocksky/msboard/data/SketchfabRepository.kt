package com.rocksky.msboard.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class SketchfabModelResult(
    val uid: String,
    val name: String,
    val author: String,
    val viewCount: Int,
    val embedUrl: String
)

object SketchfabRepository {
    suspend fun searchModels(query: String): Result<List<SketchfabModelResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(query.ifBlank { "human heart anatomy" }, "UTF-8")
            val endpoint = "https://api.sketchfab.com/v3/search?type=models&q=$q&count=14&sort_by=-likeCount"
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
            for (i in 0 until resultsArr.length()) {
                val item = resultsArr.optJSONObject(i) ?: continue
                val uid = item.optString("uid", "")
                val name = item.optString("name", "3D Model")
                if (uid.isBlank()) continue
                val userObj = item.optJSONObject("user")
                val author = userObj?.optString("displayName", "Sketchfab") ?: "Sketchfab"
                val views = item.optInt("viewCount", 0)
                val embedUrl = "https://sketchfab.com/models/$uid/embed?autostart=1&transparent=1&ui_infos=0&ui_watermark=0&ui_stop=0&ui_hint=0"
                out.add(
                    SketchfabModelResult(
                        uid = uid,
                        name = name,
                        author = author,
                        viewCount = views,
                        embedUrl = embedUrl
                    )
                )
            }
            out
        }
    }
}
