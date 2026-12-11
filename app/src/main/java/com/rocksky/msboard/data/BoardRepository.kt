package com.rocksky.msboard.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.FileOutputStream
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.rocksky.msboard.model.Board3DObject
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardImageItem
import com.rocksky.msboard.model.BoardMediaItem
import com.rocksky.msboard.model.BoardMediaType
import com.rocksky.msboard.model.BoardSketchfabModel
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardStroke
import com.rocksky.msboard.model.BoardTextItem
import com.rocksky.msboard.model.Model3DKind
import com.rocksky.msboard.model.PenStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

interface CloudSyncBackend {
    suspend fun syncPages(endpointUrl: String, pagesJson: String): Result<String>
}

class RestCloudSyncBackend : CloudSyncBackend {
    override suspend fun syncPages(endpointUrl: String, pagesJson: String): Result<String> = withContext(Dispatchers.IO) {
        if (endpointUrl.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Cloud Sync URL not configured in Settings."))
        }
        return@withContext runCatching {
            val conn = (URL(endpointUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 5000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(pagesJson.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) {
                "Synced to cloud ($code)"
            } else {
                throw IllegalStateException("Server returned HTTP $code")
            }
        }
    }
}

object BoardRepository {
    private const val FILE_NAME = "msboard_autosave.json"
    private const val PREFS_NAME = "msboard_prefs"

    fun savePagesLocally(context: Context, pages: List<BoardPage>) {
        runCatching {
            val slidesDir = File(context.filesDir, "saved_slides").apply { mkdirs() }
            val json = serializePages(pages, slidesDir)
            File(context.filesDir, FILE_NAME).writeText(json, Charsets.UTF_8)
        }
    }

    fun loadPagesLocally(context: Context): List<BoardPage>? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return null
        return runCatching {
            deserializePages(file.readText(Charsets.UTF_8))
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    fun saveConfig(context: Context, key: String, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(key, value).apply()
    }

    fun loadConfig(context: Context, key: String): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(key, "") ?: ""
    }

    fun serializePages(pages: List<BoardPage>, slidesDir: File? = null): String {
        val arr = JSONArray()
        for (p in pages) {
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("title", p.title)
            obj.put("background", p.background.name)
            if (p.customBackgroundColor != null) obj.put("customBgColor", p.customBackgroundColor)
            if (p.backgroundBitmap != null && slidesDir != null) {
                val slideFile = File(slidesDir, "slide_page_${p.id}.jpg")
                runCatching {
                    FileOutputStream(slideFile).use { fos ->
                        p.backgroundBitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                    }
                    obj.put("bgBitmapPath", slideFile.absolutePath)
                }
            }

            val sArr = JSONArray()
            for (s in p.strokes) {
                val so = JSONObject()
                so.put("id", s.id)
                so.put("color", s.color.toArgb())
                so.put("width", s.width.toDouble())
                so.put("opacity", s.opacity.toDouble())
                so.put("penStyle", s.penStyle.name)
                so.put("isLocked", s.isLocked)
                so.put("dashed", s.dashed)
                val pts = JSONArray()
                for (pt in s.points) {
                    pts.put(JSONArray().put(pt.x.toDouble()).put(pt.y.toDouble()))
                }
                so.put("points", pts)
                if (s.pointWidths.isNotEmpty()) {
                    val wArr = JSONArray()
                    for (pw in s.pointWidths) wArr.put(pw.toDouble())
                    so.put("pointWidths", wArr)
                }
                sArr.put(so)
            }
            obj.put("strokes", sArr)

            val tArr = JSONArray()
            for (t in p.textItems) {
                val to = JSONObject()
                to.put("id", t.id)
                to.put("text", t.text)
                to.put("x", t.position.x.toDouble())
                to.put("y", t.position.y.toDouble())
                to.put("color", t.color.toArgb())
                to.put("fontSizeSp", t.fontSizeSp.toDouble())
                to.put("isBold", t.isBold)
                to.put("isLocked", t.isLocked)
                to.put("fontStyleName", t.fontStyleName)
                t.bgColor?.let { to.put("bgColor", it.toArgb()) }
                tArr.put(to)
            }
            obj.put("textItems", tArr)

            val mArr = JSONArray()
            for (m in p.models3D) {
                val mo = JSONObject()
                mo.put("id", m.id)
                mo.put("kind", m.kind.name)
                mo.put("x", m.center.x.toDouble())
                mo.put("y", m.center.y.toDouble())
                mo.put("size", m.size.toDouble())
                mo.put("yaw", m.yawRad.toDouble())
                mo.put("pitch", m.pitchRad.toDouble())
                mo.put("color", m.color.toArgb())
                mArr.put(mo)
            }
            obj.put("models3D", mArr)

            val medArr = JSONArray()
            for (med in p.mediaItems) {
                val md = JSONObject()
                md.put("id", med.id)
                md.put("type", med.type.name)
                md.put("filePath", med.filePath)
                md.put("title", med.title)
                md.put("x", med.position.x.toDouble())
                md.put("y", med.position.y.toDouble())
                md.put("widthDp", med.widthDp.toDouble())
                md.put("heightDp", med.heightDp.toDouble())
                md.put("isLocked", med.isLocked)
                md.put("isSlideEmbedded", med.isSlideEmbedded)
                md.put("normX", med.normX.toDouble())
                md.put("normY", med.normY.toDouble())
                md.put("normW", med.normW.toDouble())
                md.put("normH", med.normH.toDouble())
                medArr.put(md)
            }
            obj.put("mediaItems", medArr)

            val skArr = JSONArray()
            for (sk in p.sketchfabModels) {
                val so = JSONObject()
                so.put("id", sk.id)
                so.put("uid", sk.uid)
                so.put("title", sk.title)
                so.put("embedUrl", sk.embedUrl)
                so.put("x", sk.position.x.toDouble())
                so.put("y", sk.position.y.toDouble())
                so.put("widthDp", sk.widthDp.toDouble())
                so.put("heightDp", sk.heightDp.toDouble())
                so.put("isLocked", sk.isLocked)
                skArr.put(so)
            }
            obj.put("sketchfabModels", skArr)

            val imArr = JSONArray()
            if (slidesDir != null) {
                for (im in p.images) {
                    val imFile = File(slidesDir, "img_${p.id}_${im.id}.png")
                    val savedOk = runCatching {
                        FileOutputStream(imFile).use { fos ->
                            im.bitmap.compress(Bitmap.CompressFormat.PNG, 92, fos)
                        }
                        true
                    }.getOrDefault(false)
                    if (savedOk) {
                        val io = JSONObject()
                        io.put("id", im.id)
                        io.put("path", imFile.absolutePath)
                        io.put("x", im.position.x.toDouble())
                        io.put("y", im.position.y.toDouble())
                        io.put("sizeDp", im.sizeDp.toDouble())
                        io.put("isLocked", im.isLocked)
                        imArr.put(io)
                    }
                }
            }
            obj.put("images", imArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserializePages(raw: String): List<BoardPage> {
        val arr = JSONArray(raw)
        val result = mutableListOf<BoardPage>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.getInt("id")
            val title = o.optString("title", "Page $id")
            val bg = runCatching { BoardBackground.valueOf(o.getString("background")) }.getOrDefault(BoardBackground.WHITE)

            val strokes = mutableListOf<BoardStroke>()
            val sArr = o.optJSONArray("strokes") ?: JSONArray()
            for (j in 0 until sArr.length()) {
                val so = sArr.getJSONObject(j)
                val ptsArr = so.getJSONArray("points")
                val pts = mutableListOf<Offset>()
                for (k in 0 until ptsArr.length()) {
                    val pair = ptsArr.getJSONArray(k)
                    pts.add(Offset(pair.getDouble(0).toFloat(), pair.getDouble(1).toFloat()))
                }
                val pwList = mutableListOf<Float>()
                val wArr = so.optJSONArray("pointWidths")
                if (wArr != null) {
                    for (k in 0 until wArr.length()) {
                        pwList.add(wArr.getDouble(k).toFloat())
                    }
                }
                strokes.add(
                    BoardStroke(
                        id = so.getLong("id"),
                        points = pts,
                        color = Color(so.getInt("color")),
                        width = so.getDouble("width").toFloat(),
                        opacity = so.optDouble("opacity", 1.0).toFloat(),
                        penStyle = runCatching { PenStyle.valueOf(so.getString("penStyle")) }.getOrDefault(PenStyle.NORMAL),
                        dashed = so.optBoolean("dashed", false),
                        isLocked = so.optBoolean("isLocked", false),
                        pointWidths = pwList
                    )
                )
            }

            val textItems = mutableListOf<BoardTextItem>()
            val tArr = o.optJSONArray("textItems") ?: JSONArray()
            for (j in 0 until tArr.length()) {
                val to = tArr.getJSONObject(j)
                textItems.add(
                    BoardTextItem(
                        id = to.getLong("id"),
                        text = to.getString("text"),
                        position = Offset(to.getDouble("x").toFloat(), to.getDouble("y").toFloat()),
                        color = Color(to.getInt("color")),
                        fontSizeSp = to.optDouble("fontSizeSp", 18.0).toFloat(),
                        isBold = to.optBoolean("isBold", false),
                        bgColor = if (to.has("bgColor")) Color(to.getInt("bgColor")) else null,
                        isLocked = to.optBoolean("isLocked", false),
                        fontStyleName = to.optString("fontStyleName", "sans")
                    )
                )
            }

            val models3D = mutableListOf<Board3DObject>()
            val mArr = o.optJSONArray("models3D") ?: JSONArray()
            for (j in 0 until mArr.length()) {
                val mo = mArr.getJSONObject(j)
                models3D.add(
                    Board3DObject(
                        id = mo.getLong("id"),
                        kind = runCatching { Model3DKind.valueOf(mo.getString("kind")) }.getOrDefault(Model3DKind.CUBE),
                        center = Offset(mo.getDouble("x").toFloat(), mo.getDouble("y").toFloat()),
                        size = mo.optDouble("size", 135.0).toFloat(),
                        yawRad = mo.optDouble("yaw", 0.55).toFloat(),
                        pitchRad = mo.optDouble("pitch", 0.35).toFloat(),
                        color = Color(mo.optInt("color", 0xFF2563EB.toInt()))
                    )
                )
            }

            val mediaItems = mutableListOf<BoardMediaItem>()
            val medArr = o.optJSONArray("mediaItems") ?: JSONArray()
            for (j in 0 until medArr.length()) {
                val md = medArr.getJSONObject(j)
                val fp = md.optString("filePath", "")
                if (fp.isNotBlank()) {
                    mediaItems.add(
                        BoardMediaItem(
                            id = md.getLong("id"),
                            type = runCatching { BoardMediaType.valueOf(md.optString("type", "GIF")) }.getOrDefault(if (fp.endsWith(".mp4", true) || fp.endsWith(".webm", true)) BoardMediaType.VIDEO else BoardMediaType.GIF),
                            filePath = fp,
                            title = md.optString("title", ""),
                            position = Offset(md.optDouble("x", 0.0).toFloat(), md.optDouble("y", 0.0).toFloat()),
                            widthDp = md.optDouble("widthDp", 420.0).toFloat(),
                            heightDp = md.optDouble("heightDp", 260.0).toFloat(),
                            isLocked = md.optBoolean("isLocked", false),
                            isSlideEmbedded = md.optBoolean("isSlideEmbedded", false),
                            normX = md.optDouble("normX", 0.0).toFloat(),
                            normY = md.optDouble("normY", 0.0).toFloat(),
                            normW = md.optDouble("normW", 0.0).toFloat(),
                            normH = md.optDouble("normH", 0.0).toFloat()
                        )
                    )
                }
            }

            val sketchfabModels = mutableListOf<BoardSketchfabModel>()
            val skArr = o.optJSONArray("sketchfabModels") ?: JSONArray()
            for (j in 0 until skArr.length()) {
                val sk = skArr.getJSONObject(j)
                sketchfabModels.add(
                    BoardSketchfabModel(
                        id = sk.getLong("id"),
                        uid = sk.optString("uid", ""),
                        title = sk.optString("title", sk.optString("name", "3D Model")),
                        embedUrl = sk.optString("embedUrl", sk.optString("thumbnailUrl", "")),
                        position = Offset(sk.optDouble("x", 160.0).toFloat(), sk.optDouble("y", 100.0).toFloat()),
                        widthDp = sk.optDouble("widthDp", 360.0).toFloat(),
                        heightDp = sk.optDouble("heightDp", 250.0).toFloat(),
                        isLocked = sk.optBoolean("isLocked", false)
                    )
                )
            }

            val bgPath = o.optString("bgBitmapPath", "")
            val bgBmp = if (bgPath.isNotBlank() && File(bgPath).exists()) {
                runCatching { BitmapFactory.decodeFile(bgPath) }.getOrNull()
            } else null

            val images = mutableListOf<BoardImageItem>()
            val imArr = o.optJSONArray("images") ?: JSONArray()
            for (j in 0 until imArr.length()) {
                val io = imArr.getJSONObject(j)
                val path = io.optString("path", "")
                if (path.isNotBlank() && File(path).exists()) {
                    val bmp = runCatching { BitmapFactory.decodeFile(path) }.getOrNull()
                    if (bmp != null) {
                        images.add(
                            BoardImageItem(
                                id = io.getLong("id"),
                                bitmap = bmp,
                                position = Offset(io.optDouble("x", 120.0).toFloat(), io.optDouble("y", 100.0).toFloat()),
                                sizeDp = io.optDouble("sizeDp", 240.0).toFloat(),
                                isLocked = io.optBoolean("isLocked", false)
                            )
                        )
                    }
                }
            }

            result.add(
                BoardPage(
                    id = id,
                    title = title,
                    background = bg,
                    customBackgroundColor = if (o.has("customBgColor")) o.getInt("customBgColor") else null,
                    backgroundBitmap = bgBmp,
                    strokes = strokes,
                    textItems = textItems,
                    models3D = models3D,
                    sketchfabModels = sketchfabModels,
                    images = images,
                    mediaItems = mediaItems
                )
            )
        }
        return result
    }
}
