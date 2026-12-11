package com.rocksky.msboard.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class BlueprintImageEntry(
    val id: String,
    val name: String,
    val cat: String,
    val aliases: List<String>,
    val file: String
)

object BlueprintImageLibrary {
    @Volatile
    private var cachedEntries: List<BlueprintImageEntry>? = null

    private fun ensureLoaded(context: Context): List<BlueprintImageEntry> {
        cachedEntries?.let { return it }
        synchronized(this) {
            cachedEntries?.let { return it }
            val list = runCatching {
                val raw = context.assets.open("blueprint_images/index.json").bufferedReader().use { it.readText() }
                val arr = JSONArray(raw)
                val out = ArrayList<BlueprintImageEntry>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val alArr = o.optJSONArray("aliases") ?: JSONArray()
                    val aliases = ArrayList<String>(alArr.length())
                    for (j in 0 until alArr.length()) aliases.add(alArr.optString(j, ""))
                    out.add(
                        BlueprintImageEntry(
                            id = o.optString("id", ""),
                            name = o.optString("name", ""),
                            cat = o.optString("cat", ""),
                            aliases = aliases,
                            file = o.optString("file", "")
                        )
                    )
                }
                out
            }.getOrDefault(emptyList())
            cachedEntries = list
            return list
        }
    }

    fun searchBundled(context: Context, query: String, category: String? = null, limit: Int = 8): List<BlueprintImageEntry> {
        val list = ensureLoaded(context)
        val q = query.trim().lowercase()
        val tokens = q.split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
        return list.mapNotNull { e ->
            if (!category.isNullOrBlank() && !e.cat.equals(category, ignoreCase = true)) return@mapNotNull null
            val nl = e.name.lowercase()
            var s = 0
            if (nl == q || e.aliases.any { it.equals(q, true) }) s += 100
            else if (nl.contains(q) || e.aliases.any { it.lowercase().contains(q) }) s += 60
            for (t in tokens) {
                if (nl.contains(t)) s += 15
                if (e.aliases.any { it.lowercase().contains(t) }) s += 12
            }
            if (s > 0) e to s else null
        }.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    fun findBundled(context: Context, query: String): BlueprintImageEntry? {
        val entries = ensureLoaded(context)
        if (entries.isEmpty() || query.isBlank()) return null
        val q = query.trim().lowercase()
        val tokens = q.split(Regex("\\s+")).filter { it.length >= 2 }

        var best: BlueprintImageEntry? = null
        var bestScore = 0
        for (e in entries) {
            val n = e.name.lowercase()
            var score = 0
            if (n == q || e.aliases.any { it.equals(q, ignoreCase = true) }) score += 120
            if (n.contains(q)) score += 60
            for (al in e.aliases) {
                val alLow = al.lowercase()
                if (alLow.contains(q) || q.contains(alLow)) score += 40
            }
            for (t in tokens) {
                if (n.contains(t)) score += 20
                if (e.aliases.any { it.lowercase().contains(t) }) score += 15
            }
            if (score > bestScore) {
                bestScore = score
                best = e
            }
        }
        return if (bestScore >= 25) best else null
    }

    fun loadBundledBitmap(context: Context, entry: BlueprintImageEntry): Bitmap? {
        return runCatching {
            context.assets.open("blueprint_images/${entry.file}").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }

    /**
     * Tier 3: Fetches a real, high-quality image from Wikipedia / Wikimedia Commons for any topic
     * not in the offline 48-item 3D pack or 514-item Science pack, and caches it locally (~5 KB WebP)
     * so app APK size stays tiny while supporting unlimited real-world subjects!
     */
    fun fetchOnlineRealBitmap(context: Context, query: String): Pair<String, Bitmap>? {
        val cleanQ = query.trim()
        if (cleanQ.isBlank()) return null
        val cacheDir = File(context.filesDir, "online_blueprints").apply { mkdirs() }
        val safeKey = cleanQ.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(48)
        val cachedFile = File(cacheDir, "$safeKey.webp")
        if (cachedFile.exists() && cachedFile.length() > 128L) {
            val cachedBmp = runCatching { BitmapFactory.decodeFile(cachedFile.absolutePath) }.getOrNull()
            if (cachedBmp != null) return cleanQ to cachedBmp
        }

        return runCatching {
            val encoded = URLEncoder.encode(cleanQ.replace(" ", "_"), "UTF-8")
            val summaryUrl = "https://en.wikipedia.org/api/rest_v1/page/summary/$encoded"
            var thumbUrl = fetchWikiThumbnailUrl(summaryUrl)

            if (thumbUrl.isNullOrBlank()) {
                val searchEnc = URLEncoder.encode(cleanQ, "UTF-8")
                val searchUrl = "https://en.wikipedia.org/w/api.php?action=query&list=search&srsearch=$searchEnc&srlimit=1&format=json"
                val searchJson = httpGetText(searchUrl)
                val firstTitle = runCatching {
                    JSONObject(searchJson)
                        .optJSONObject("query")
                        ?.optJSONArray("search")
                        ?.optJSONObject(0)
                        ?.optString("title", "")
                }.getOrNull().orEmpty()
                if (firstTitle.isNotBlank()) {
                    val encTitle = URLEncoder.encode(firstTitle.replace(" ", "_"), "UTF-8")
                    thumbUrl = fetchWikiThumbnailUrl("https://en.wikipedia.org/api/rest_v1/page/summary/$encTitle")
                }
            }

            if (thumbUrl.isNullOrBlank()) return null
            val rawBytes = httpGetBytes(thumbUrl) ?: return null
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
            val maxDim = 320f
            val scale = minOf(maxDim / decoded.width.coerceAtLeast(1), maxDim / decoded.height.coerceAtLeast(1), 1f)
            val finalBmp = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(64),
                    (decoded.height * scale).toInt().coerceAtLeast(64),
                    true
                )
            } else decoded

            runCatching {
                FileOutputStream(cachedFile).use { fos ->
                    finalBmp.compress(Bitmap.CompressFormat.WEBP, 62, fos)
                }
            }
            cleanQ to finalBmp
        }.getOrNull()
    }

    private fun fetchWikiThumbnailUrl(apiUrl: String): String? {
        val txt = httpGetText(apiUrl) ?: return null
        val obj = runCatching { JSONObject(txt) }.getOrNull() ?: return null
        return obj.optJSONObject("thumbnail")?.optString("source", "")?.takeIf { it.startsWith("http") }
            ?: obj.optJSONObject("originalimage")?.optString("source", "")?.takeIf { it.startsWith("http") }
    }

    private fun httpGetText(urlStr: String): String? {
        val bytes = httpGetBytes(urlStr) ?: return null
        return bytes.toString(Charsets.UTF_8)
    }

    private fun httpGetBytes(urlStr: String): ByteArray? {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 4500
            readTimeout = 6000
            setRequestProperty("User-Agent", "MsBoardAndroid/1.0")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { it.readBytes() }
            } else null
        } finally {
            conn.disconnect()
        }
    }
}
