package com.rocksky.msboard.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardImageItem
import com.rocksky.msboard.model.BoardMediaItem
import com.rocksky.msboard.model.BoardMediaType
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardTextItem
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

object PptxImporter {

    private val videoExtensions = setOf("mp4", "mov", "webm", "m4v", "avi", "3gp", "mkv", "wmv")
    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp")

    fun importPptxFromUri(
        context: Context,
        uri: Uri,
        startPageId: Int,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): List<BoardPage> {
        val stream = context.contentResolver.openInputStream(uri) ?: return emptyList()
        return stream.use { importPptxFromStream(context, it, startPageId, onProgress) }
    }

    fun importPptxFromFile(
        context: Context,
        file: File,
        startPageId: Int,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): List<BoardPage> {
        if (!file.exists()) return emptyList()
        return FileInputStream(file).use { importPptxFromStream(context, it, startPageId, onProgress) }
    }

    private fun importPptxFromStream(
        context: Context,
        inputStream: InputStream,
        startPageId: Int,
        onProgress: (current: Int, total: Int) -> Unit
    ): List<BoardPage> {
        val slideXmls = sortedMapOf<Int, String>()
        val slideRelsXmls = mutableMapOf<Int, String>()
        val mediaEntries = mutableMapOf<String, ByteArray>()

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.replace("\\", "/")
                if (!entry.isDirectory) {
                    when {
                        name.startsWith("ppt/slides/slide") && name.endsWith(".xml") -> {
                            val num = name.removePrefix("ppt/slides/slide").removeSuffix(".xml").toIntOrNull()
                            if (num != null) {
                                slideXmls[num] = zis.readBytes().toString(Charsets.UTF_8)
                            }
                        }
                        name.startsWith("ppt/slides/_rels/slide") && name.endsWith(".xml.rels") -> {
                            val num = name.removePrefix("ppt/slides/_rels/slide").removeSuffix(".xml.rels").toIntOrNull()
                            if (num != null) {
                                slideRelsXmls[num] = zis.readBytes().toString(Charsets.UTF_8)
                            }
                        }
                        name.startsWith("ppt/media/") -> {
                            mediaEntries[name] = zis.readBytes()
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val mediaCacheDir = File(context.cacheDir, "pptx_media").apply { mkdirs() }
        val sessionPrefix = System.currentTimeMillis().toString()
        val pages = mutableListOf<BoardPage>()

        if (slideXmls.isNotEmpty()) {
            val total = slideXmls.size
            val slideNums = slideXmls.keys.toList()
            slideNums.forEachIndexed { idx, slideNum ->
                onProgress(idx + 1, total)
                val xml = slideXmls[slideNum] ?: ""
                val relsMap = parseRels(slideRelsXmls[slideNum] ?: "")

                val lines = extractTextRuns(xml)
                val textItems = lines.take(12).mapIndexed { lineIdx, txt ->
                    BoardTextItem(
                        id = System.nanoTime() + idx * 100L + lineIdx,
                        text = txt,
                        position = Offset(110f, 80f + lineIdx * 46f),
                        color = Color(0xFF0F172A),
                        fontSizeSp = if (lineIdx == 0) 22f else 17f,
                        isBold = lineIdx == 0
                    )
                }

                val picPlacements = extractPicPlacements(xml)
                var bgBitmap: Bitmap? = null
                val imageItems = mutableListOf<BoardImageItem>()
                val mediaItems = mutableListOf<BoardMediaItem>()
                val handledTargets = mutableSetOf<String>()

                for ((pIdx, pic) in picPlacements.withIndex()) {
                    val target = relsMap[pic.rId] ?: continue
                    val normPath = normalizeMediaPath(target)
                    val bytes = mediaEntries[normPath] ?: continue
                    handledTargets.add(normPath)
                    val ext = normPath.substringAfterLast('.', "").lowercase()
                    val fileName = normPath.substringAfterLast('/')

                    when {
                        ext == "gif" -> {
                            val outFile = File(mediaCacheDir, "${sessionPrefix}_s${slideNum}_${pIdx}_$fileName")
                            outFile.writeBytes(bytes)
                            mediaItems.add(
                                BoardMediaItem(
                                    id = System.nanoTime() + idx * 1000L + pIdx,
                                    type = BoardMediaType.GIF,
                                    filePath = outFile.absolutePath,
                                    title = fileName,
                                    position = Offset(pic.xDp, pic.yDp),
                                    widthDp = pic.wDp.coerceIn(180f, 760f),
                                    heightDp = pic.hDp.coerceIn(140f, 520f)
                                )
                            )
                        }
                        ext in videoExtensions -> {
                            val outFile = File(mediaCacheDir, "${sessionPrefix}_s${slideNum}_${pIdx}_$fileName")
                            outFile.writeBytes(bytes)
                            mediaItems.add(
                                BoardMediaItem(
                                    id = System.nanoTime() + idx * 1000L + pIdx,
                                    type = BoardMediaType.VIDEO,
                                    filePath = outFile.absolutePath,
                                    title = fileName,
                                    position = Offset(pic.xDp, pic.yDp),
                                    widthDp = pic.wDp.coerceIn(240f, 820f),
                                    heightDp = pic.hDp.coerceIn(160f, 540f)
                                )
                            )
                        }
                        ext in imageExtensions -> {
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) {
                                if (bgBitmap == null && pic.wDp >= 820f && pic.hDp >= 460f) {
                                    bgBitmap = bmp
                                } else {
                                    imageItems.add(
                                        BoardImageItem(
                                            id = System.nanoTime() + idx * 1000L + pIdx,
                                            bitmap = bmp,
                                            position = Offset(pic.xDp, pic.yDp),
                                            sizeDp = pic.wDp.coerceIn(140f, 640f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Also check any video/gif relationship on this slide not referenced inside <p:pic> (e.g. <a:videoFile> or <p:oleObj>)
                relsMap.values.forEachIndexed { rIdx, target ->
                    val normPath = normalizeMediaPath(target)
                    if (normPath !in handledTargets) {
                        val bytes = mediaEntries[normPath] ?: return@forEachIndexed
                        val ext = normPath.substringAfterLast('.', "").lowercase()
                        val fileName = normPath.substringAfterLast('/')
                        if (ext == "gif" || ext in videoExtensions) {
                            val outFile = File(mediaCacheDir, "${sessionPrefix}_s${slideNum}_r${rIdx}_$fileName")
                            outFile.writeBytes(bytes)
                            mediaItems.add(
                                BoardMediaItem(
                                    id = System.nanoTime() + idx * 1000L + 500L + rIdx,
                                    type = if (ext == "gif") BoardMediaType.GIF else BoardMediaType.VIDEO,
                                    filePath = outFile.absolutePath,
                                    title = fileName,
                                    position = Offset(240f + (rIdx * 36f), 120f + (rIdx * 28f)),
                                    widthDp = 460f,
                                    heightDp = 280f
                                )
                            )
                        }
                    }
                }

                pages.add(
                    BoardPage(
                        id = startPageId + idx,
                        title = "Slide $slideNum",
                        backgroundBitmap = bgBitmap,
                        textItems = textItems,
                        images = imageItems,
                        mediaItems = mediaItems
                    )
                )
            }
        } else if (mediaEntries.isNotEmpty()) {
            val total = mediaEntries.size
            mediaEntries.entries.forEachIndexed { idx, (path, bytes) ->
                onProgress(idx + 1, total)
                val ext = path.substringAfterLast('.', "").lowercase()
                val fileName = path.substringAfterLast('/')
                when {
                    ext == "gif" || ext in videoExtensions -> {
                        val outFile = File(mediaCacheDir, "${sessionPrefix}_m${idx}_$fileName")
                        outFile.writeBytes(bytes)
                        pages.add(
                            BoardPage(
                                id = startPageId + idx,
                                title = "Slide ${idx + 1}",
                                mediaItems = listOf(
                                    BoardMediaItem(
                                        id = System.nanoTime() + idx,
                                        type = if (ext == "gif") BoardMediaType.GIF else BoardMediaType.VIDEO,
                                        filePath = outFile.absolutePath,
                                        title = fileName,
                                        position = Offset(240f, 110f),
                                        widthDp = 520f,
                                        heightDp = 320f
                                    )
                                )
                            )
                        )
                    }
                    ext in imageExtensions -> {
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        if (bmp != null) {
                            pages.add(
                                BoardPage(
                                    id = startPageId + idx,
                                    title = "Slide ${idx + 1}",
                                    backgroundBitmap = bmp
                                )
                            )
                        }
                    }
                }
            }
        }
        return pages
    }

    private data class PicPlacement(
        val rId: String,
        val xDp: Float,
        val yDp: Float,
        val wDp: Float,
        val hDp: Float
    )

    private fun parseRels(relsXml: String): Map<String, String> {
        if (relsXml.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        val relRegex = Regex("<Relationship\\b[^>]*?>", RegexOption.DOT_MATCHES_ALL)
        val idRegex = Regex("Id\\s*=\\s*\"([^\"]+)\"")
        val targetRegex = Regex("Target\\s*=\\s*\"([^\"]+)\"")
        for (m in relRegex.findAll(relsXml)) {
            val tag = m.value
            val id = idRegex.find(tag)?.groupValues?.getOrNull(1) ?: continue
            val target = targetRegex.find(tag)?.groupValues?.getOrNull(1) ?: continue
            map[id] = target
        }
        return map
    }

    private fun normalizeMediaPath(target: String): String {
        val clean = target.replace("\\", "/").removePrefix("../")
        return if (clean.startsWith("ppt/")) clean else "ppt/$clean"
    }

    private fun extractPicPlacements(xml: String): List<PicPlacement> {
        val list = mutableListOf<PicPlacement>()
        val picRegex = Regex("<p:pic\\b.*?</p:pic>", RegexOption.DOT_MATCHES_ALL)
        val rIdRegex = Regex("r:(?:embed|link)\\s*=\\s*\"([^\"]+)\"")
        val offRegex = Regex("<a:off\\s+x=\"(-?\\d+)\"\\s+y=\"(-?\\d+)\"")
        val extRegex = Regex("<a:ext\\s+cx=\"(\\d+)\"\\s+cy=\"(\\d+)\"")

        // Standard 16:9 PowerPoint slide is 12192000 x 6858000 EMU -> 1280 x 720 canvas units
        val emuToCanvasX = 1280f / 12192000f
        val emuToCanvasY = 720f / 6858000f

        for (m in picRegex.findAll(xml)) {
            val block = m.value
            val rId = rIdRegex.find(block)?.groupValues?.getOrNull(1) ?: continue
            val off = offRegex.find(block)
            val ext = extRegex.find(block)
            val x = (off?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 1200000L) * emuToCanvasX
            val y = (off?.groupValues?.getOrNull(2)?.toLongOrNull() ?: 900000L) * emuToCanvasY
            val w = (ext?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 4500000L) * emuToCanvasX
            val h = (ext?.groupValues?.getOrNull(2)?.toLongOrNull() ?: 2800000L) * emuToCanvasY
            list.add(
                PicPlacement(
                    rId = rId,
                    xDp = x.coerceIn(0f, 1080f),
                    yDp = y.coerceIn(0f, 560f),
                    wDp = w.coerceIn(120f, 1280f),
                    hDp = h.coerceIn(90f, 720f)
                )
            )
        }
        return list
    }

    private fun extractTextRuns(xml: String): List<String> {
        val regex = Regex("<a:t[^>]*>(.*?)</a:t>", RegexOption.DOT_MATCHES_ALL)
        return regex.findAll(xml)
            .map {
                it.groupValues[1]
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .trim()
            }
            .filter { it.isNotBlank() }
            .toList()
    }
}
