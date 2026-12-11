package com.rocksky.msboard.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray

data class ScienceImageEntry(
    val id: Int,
    val title: String,
    val subject: String,
    val classLevel: String,
    val file: String,
    val keywords: String
)

object ScienceImageLibrary {
    @Volatile
    private var cachedEntries: List<ScienceImageEntry>? = null

    fun getAllEntries(context: Context): List<ScienceImageEntry> {
        cachedEntries?.let { return it }
        synchronized(this) {
            cachedEntries?.let { return it }
            val list = mutableListOf<ScienceImageEntry>()
            runCatching {
                val jsonStr = context.assets.open("science_images/index.json").bufferedReader().use { it.readText() }
                val arr = JSONArray(jsonStr)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    list.add(
                        ScienceImageEntry(
                            id = o.optInt("id", i + 1),
                            title = o.optString("title", ""),
                            subject = o.optString("subject", "Science"),
                            classLevel = o.optString("class", "10"),
                            file = o.optString("file", ""),
                            keywords = o.optString("keywords", "")
                        )
                    )
                }
            }
            cachedEntries = list
            return list
        }
    }

    fun search(context: Context, query: String, subject: String? = null, limit: Int = 8): List<ScienceImageEntry> {
        val all = getAllEntries(context)
        if (all.isEmpty()) return emptyList()
        val tokens = query.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
        val subjFilter = subject?.trim()?.lowercase()?.takeIf { it.isNotBlank() }

        val scored = all.mapNotNull { entry ->
            if (subjFilter != null && !entry.subject.lowercase().contains(subjFilter)) return@mapNotNull null
            val titleLow = entry.title.lowercase()
            val kwLow = entry.keywords.lowercase()
            var score = 0
            if (query.trim().lowercase() == titleLow) score += 100
            else if (titleLow.contains(query.trim().lowercase())) score += 45
            for (tk in tokens) {
                if (titleLow.contains(tk)) score += 18
                else if (kwLow.contains(tk)) score += 7
            }
            if (score > 0) entry to score else null
        }.sortedByDescending { it.second }

        return if (scored.isNotEmpty()) {
            scored.take(limit).map { it.first }
        } else {
            val fallbackPool = if (subjFilter != null) all.filter { it.subject.lowercase().contains(subjFilter) } else all
            fallbackPool.take(limit)
        }
    }

    fun loadBitmap(context: Context, entry: ScienceImageEntry): Bitmap? {
        return runCatching {
            context.assets.open("science_images/${entry.file}").use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }.getOrNull()
    }
}
