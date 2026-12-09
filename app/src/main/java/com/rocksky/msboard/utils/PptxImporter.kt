package com.rocksky.msboard.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.rocksky.msboard.model.BoardImageItem
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.BoardTextItem
import java.util.zip.ZipInputStream

object PptxImporter {

    fun importPptxFromUri(context: Context, uri: Uri, startPageId: Int): List<BoardPage> {
        val slideTexts = sortedMapOf<Int, MutableList<String>>()
        val mediaImages = mutableListOf<Bitmap>()

        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(raw).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    if (!entry.isDirectory) {
                        if (name.startsWith("ppt/slides/slide") && name.endsWith(".xml")) {
                            val numStr = name.removePrefix("ppt/slides/slide").removeSuffix(".xml")
                            val slideNum = numStr.toIntOrNull()
                            if (slideNum != null) {
                                val xml = zis.readBytes().toString(Charsets.UTF_8)
                                val lines = extractTextRuns(xml)
                                slideTexts.getOrPut(slideNum) { mutableListOf() }.addAll(lines)
                            }
                        } else if (name.startsWith("ppt/media/") && (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg"))) {
                            val bytes = zis.readBytes()
                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            if (bmp != null) mediaImages.add(bmp)
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        val pages = mutableListOf<BoardPage>()
        if (slideTexts.isNotEmpty()) {
            slideTexts.entries.forEachIndexed { idx, (slideNum, lines) ->
                val textItems = lines.take(10).mapIndexed { lineIdx, txt ->
                    BoardTextItem(
                        id = System.nanoTime() + idx * 100L + lineIdx,
                        text = txt,
                        position = Offset(120f, 90f + lineIdx * 48f),
                        color = Color(0xFF0F172A),
                        fontSizeSp = if (lineIdx == 0) 22f else 17f,
                        isBold = lineIdx == 0
                    )
                }
                val bgImg = mediaImages.getOrNull(idx)
                pages.add(
                    BoardPage(
                        id = startPageId + idx,
                        title = "PPTX Slide $slideNum",
                        backgroundBitmap = bgImg,
                        textItems = textItems
                    )
                )
            }
        } else if (mediaImages.isNotEmpty()) {
            mediaImages.forEachIndexed { idx, bmp ->
                pages.add(
                    BoardPage(
                        id = startPageId + idx,
                        title = "PPTX Slide ${idx + 1}",
                        backgroundBitmap = bmp
                    )
                )
            }
        }
        return pages
    }

    private fun extractTextRuns(xml: String): List<String> {
        val regex = Regex("<a:t[^>]*>(.*?)</a:t>", RegexOption.DOT_MATCHES_ALL)
        return regex.findAll(xml)
            .map { it.groupValues[1].replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").trim() }
            .filter { it.isNotBlank() }
            .toList()
    }
}
