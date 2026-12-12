package com.rocksky.msboard.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.Xml
import androidx.compose.ui.geometry.Offset
import com.rocksky.msboard.model.BoardMediaItem
import com.rocksky.msboard.model.BoardMediaType
import com.rocksky.msboard.model.BoardPage
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt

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

    private data class Transform2D(
        val x: Float,
        val y: Float,
        val w: Float,
        val h: Float
    )

    private data class RunStyle(
        val fontSizePt: Float,
        val bold: Boolean,
        val italic: Boolean,
        val color: Int
    )

    private data class ParagraphData(
        val align: Layout.Alignment,
        val bullet: Boolean,
        val runs: List<Pair<String, RunStyle>>
    )

    private fun importPptxFromStream(
        context: Context,
        inputStream: InputStream,
        startPageId: Int,
        onProgress: (current: Int, total: Int) -> Unit
    ): List<BoardPage> {
        var presentationXml = ""
        var presentationRelsXml = ""
        var themeXml = ""
        val masterXmls = mutableMapOf<String, String>()
        val layoutXmls = mutableMapOf<String, String>()
        val allSlideXmls = mutableMapOf<String, String>()
        val allSlideRels = mutableMapOf<String, String>()
        val mediaEntries = mutableMapOf<String, ByteArray>()

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name.replace("\\", "/").trimStart('/')
                if (!entry.isDirectory) {
                    val lower = name.lowercase()
                    when {
                        lower == "ppt/presentation.xml" -> presentationXml = zis.readBytes().toString(Charsets.UTF_8)
                        lower == "ppt/_rels/presentation.xml.rels" -> presentationRelsXml = zis.readBytes().toString(Charsets.UTF_8)
                        lower.startsWith("ppt/theme/theme") && lower.endsWith(".xml") -> {
                            if (themeXml.isEmpty()) themeXml = zis.readBytes().toString(Charsets.UTF_8)
                        }
                        lower.startsWith("ppt/slidemasters/") && lower.endsWith(".xml") -> {
                            masterXmls[name] = zis.readBytes().toString(Charsets.UTF_8)
                        }
                        lower.startsWith("ppt/slidelayouts/") && lower.endsWith(".xml") -> {
                            layoutXmls[name] = zis.readBytes().toString(Charsets.UTF_8)
                        }
                        lower.startsWith("ppt/slides/slide") && lower.endsWith(".xml") -> {
                            allSlideXmls[name] = zis.readBytes().toString(Charsets.UTF_8)
                        }
                        lower.startsWith("ppt/slides/_rels/slide") && lower.endsWith(".xml.rels") -> {
                            allSlideRels[name] = zis.readBytes().toString(Charsets.UTF_8)
                        }
                        lower.startsWith("ppt/media/") -> {
                            mediaEntries[name] = zis.readBytes()
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        // Resolve exact slide order from presentation.xml + presentation.xml.rels (never skips slides!)
        val presRels = parseRels(presentationRelsXml)
        val orderedSlidePaths = mutableListOf<String>()
        if (presentationXml.isNotBlank() && presRels.isNotEmpty()) {
            val sldIdRegex = Regex("<p:sldId\\b[^>]*r:id=\"([^\"]+)\"")
            for (m in sldIdRegex.findAll(presentationXml)) {
                val rId = m.groupValues[1]
                val target = presRels[rId] ?: continue
                val norm = normalizePptPath("ppt/", target)
                if (allSlideXmls.containsKey(norm)) orderedSlidePaths.add(norm)
            }
        }
        // Fallback: numeric sort of ppt/slides/slideN.xml if presentation.xml order missing
        if (orderedSlidePaths.isEmpty() && allSlideXmls.isNotEmpty()) {
            orderedSlidePaths.addAll(
                allSlideXmls.keys.sortedBy { path ->
                    Regex("""slide(\d+)\.xml$""", RegexOption.IGNORE_CASE).find(path)?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE
                }
            )
        }

        // Exact slide dimensions in EMUs (default 16:9 widescreen 12192000 x 6858000)
        val sldSzTag = Regex("<p:sldSz\\b[^>]*>").find(presentationXml)?.value.orEmpty()
        val slideEmuW = (Regex("""cx="(\d+)"""").find(sldSzTag)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 12192000L).coerceAtLeast(1000000L)
        val slideEmuH = (Regex("""cy="(\d+)"""").find(sldSzTag)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 6858000L).coerceAtLeast(1000000L)

        // Crisp HD bitmap (1600w keeps 37+ slides memory-safe without OOM while remaining razor sharp)
        val outW = 1600
        val outH = ((outW.toDouble() * slideEmuH / slideEmuW).roundToInt()).coerceIn(540, 2000)
        val ptToPx = outW.toFloat() / (slideEmuW.toFloat() / 12700f)

        val themeColors = parseThemeColors(themeXml)
        val defaultMasterXml = masterXmls.values.firstOrNull() ?: ""
        val mediaCacheDir = File(context.filesDir, "pptx_media").apply { mkdirs() }
        val sessionPrefix = System.currentTimeMillis().toString()
        val pages = mutableListOf<BoardPage>()

        if (orderedSlidePaths.isNotEmpty()) {
            val total = orderedSlidePaths.size
            orderedSlidePaths.forEachIndexed { idx, slidePath ->
                onProgress(idx + 1, total)
                val slideFile = slidePath.substringAfterLast('/')
                val relsPath = "ppt/slides/_rels/$slideFile.rels"
                val xml = allSlideXmls[slidePath] ?: ""
                val relsMap = parseRels(allSlideRels[relsPath] ?: "")

                val layoutPath = relsMap.values.firstOrNull { it.contains("slideLayout", true) }
                    ?.let { normalizePptPath("ppt/slides/", it) }
                val layoutXml = layoutPath?.let { layoutXmls[it] }.orEmpty()

                val slideBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.RGB_565)
                val canvas = Canvas(slideBmp)

                // 1. Background
                drawSlideBackground(
                    canvas = canvas,
                    outW = outW.toFloat(),
                    outH = outH.toFloat(),
                    slideXml = xml,
                    layoutXml = layoutXml,
                    masterXml = defaultMasterXml,
                    relsMap = relsMap,
                    mediaEntries = mediaEntries,
                    themeColors = themeColors
                )

                val mediaItems = mutableListOf<BoardMediaItem>()
                val handledTargets = mutableSetOf<String>()

                // 2. Parse <p:spTree> recursively using real XmlPullParser (supports <p:grpSp>, <p:sp>, <p:pic>, <a:tbl>)
                runCatching {
                    renderSpTreeWithParser(
                        xml = xml,
                        canvas = canvas,
                        slideEmuW = slideEmuW.toFloat(),
                        slideEmuH = slideEmuH.toFloat(),
                        outW = outW.toFloat(),
                        outH = outH.toFloat(),
                        ptToPx = ptToPx,
                        themeColors = themeColors,
                        relsMap = relsMap,
                        mediaEntries = mediaEntries,
                        handledTargets = handledTargets,
                        mediaItems = mediaItems,
                        mediaCacheDir = mediaCacheDir,
                        sessionPrefix = sessionPrefix,
                        slideIdx = idx
                    )
                }

                // 3. Any unreferenced GIF/Video in slide rels
                relsMap.values.forEachIndexed { rIdx, target ->
                    val normPath = normalizePptPath("ppt/slides/", target)
                    if (normPath !in handledTargets) {
                        val bytes = mediaEntries[normPath] ?: return@forEachIndexed
                        val ext = normPath.substringAfterLast('.', "").lowercase()
                        val fileName = normPath.substringAfterLast('/')
                        if (ext == "gif" || ext in videoExtensions) {
                            val outFile = File(mediaCacheDir, "${sessionPrefix}_s${idx + 1}_r${rIdx}_$fileName")
                            outFile.writeBytes(bytes)
                            mediaItems.add(
                                BoardMediaItem(
                                    id = System.nanoTime() + idx * 1000L + 500L + rIdx,
                                    type = if (ext == "gif") BoardMediaType.GIF else BoardMediaType.VIDEO,
                                    filePath = outFile.absolutePath,
                                    title = fileName,
                                    position = Offset(180f + (rIdx * 36f), 100f + (rIdx * 28f)),
                                    widthDp = 440f,
                                    heightDp = 260f,
                                    isLocked = (ext == "gif"),
                                    isSlideEmbedded = (ext == "gif"),
                                    normX = 0.28f,
                                    normY = 0.22f,
                                    normW = 0.44f,
                                    normH = 0.50f
                                )
                            )
                        }
                    }
                }

                pages.add(
                    BoardPage(
                        id = startPageId + idx,
                        title = "Slide ${idx + 1}",
                        backgroundBitmap = slideBmp,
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

    private fun renderSpTreeWithParser(
        xml: String,
        canvas: Canvas,
        slideEmuW: Float,
        slideEmuH: Float,
        outW: Float,
        outH: Float,
        ptToPx: Float,
        themeColors: Map<String, Int>,
        relsMap: Map<String, String>,
        mediaEntries: Map<String, ByteArray>,
        handledTargets: MutableSet<String>,
        mediaItems: MutableList<BoardMediaItem>,
        mediaCacheDir: File,
        sessionPrefix: String,
        slideIdx: Int
    ) {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        // Group transform stack: (parentOffX, parentOffY, scaleX, scaleY, chOffX, chOffY)
        val groupStack = ArrayDeque<DoubleArray>()
        var event = parser.eventType
        var picCounter = 0

        fun mapRect(xEmu: Double, yEmu: Double, wEmu: Double, hEmu: Double): RectF {
            var gx = xEmu
            var gy = yEmu
            var gw = wEmu
            var gh = hEmu
            for (g in groupStack.reversed()) {
                val pOffX = g[0]; val pOffY = g[1]
                val pExtX = g[2]; val pExtY = g[3]
                val chOffX = g[4]; val chOffY = g[5]
                val chExtX = g[6].coerceAtLeast(1.0); val chExtY = g[7].coerceAtLeast(1.0)
                gx = pOffX + (gx - chOffX) * (pExtX / chExtX)
                gy = pOffY + (gy - chOffY) * (pExtY / chExtY)
                gw *= (pExtX / chExtX)
                gh *= (pExtY / chExtY)
            }
            val l = (gx / slideEmuW * outW).toFloat()
            val t = (gy / slideEmuH * outH).toFloat()
            val w = (gw / slideEmuW * outW).toFloat()
            val h = (gh / slideEmuH * outH).toFloat()
            return RectF(l, t, l + w, t + h)
        }

        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "mc:Fallback" -> skipTag(parser)
                    "p:grpSp" -> {
                        val grpAttrs = readGroupXfrm(parser)
                        groupStack.addLast(grpAttrs)
                    }
                    "p:sp" -> {
                        val spRaw = captureSubtreeXml(parser)
                        val rect = extractRawRect(spRaw)?.let { mapRect(it[0], it[1], it[2], it[3]) }
                        if (rect != null && rect.width() > 1f && rect.height() > 1f) {
                            drawShapeAndText(canvas, spRaw, rect, ptToPx, themeColors)
                        }
                    }
                    "p:pic" -> {
                        val picRaw = captureSubtreeXml(parser)
                        val rect = extractRawRect(picRaw)?.let { mapRect(it[0], it[1], it[2], it[3]) }
                        val rId = Regex("r:(?:embed|link)\\s*=\\s*\"([^\"]+)\"").find(picRaw)?.groupValues?.getOrNull(1)
                        if (rId != null && rect != null && rect.width() > 1f && rect.height() > 1f) {
                            val target = relsMap[rId]
                            if (target != null) {
                                val normPath = normalizePptPath("ppt/slides/", target)
                                handledTargets.add(normPath)
                                val bytes = mediaEntries[normPath]
                                if (bytes != null) {
                                    val ext = normPath.substringAfterLast('.', "").lowercase()
                                    val fileName = normPath.substringAfterLast('/')
                                    when {
                                        ext == "gif" || ext in videoExtensions -> {
                                            val outFile = File(mediaCacheDir, "${sessionPrefix}_s${slideIdx + 1}_${picCounter}_$fileName")
                                            outFile.writeBytes(bytes)
                                            val scaleX = 1280f / outW
                                            val scaleY = 720f / outH
                                            val isGifMedia = (ext == "gif")
                                            mediaItems.add(
                                                BoardMediaItem(
                                                    id = System.nanoTime() + slideIdx * 1000L + picCounter,
                                                    type = if (isGifMedia) BoardMediaType.GIF else BoardMediaType.VIDEO,
                                                    filePath = outFile.absolutePath,
                                                    title = fileName,
                                                    position = Offset(rect.left * scaleX, rect.top * scaleY),
                                                    widthDp = (rect.width() * scaleX).coerceIn(140f, 1200f),
                                                    heightDp = (rect.height() * scaleY).coerceIn(100f, 680f),
                                                    isLocked = isGifMedia,
                                                    isSlideEmbedded = isGifMedia,
                                                    normX = (rect.left / outW).coerceIn(0f, 1f),
                                                    normY = (rect.top / outH).coerceIn(0f, 1f),
                                                    normW = (rect.width() / outW).coerceIn(0.01f, 1f),
                                                    normH = (rect.height() / outH).coerceIn(0.01f, 1f)
                                                )
                                            )
                                        }
                                        ext in imageExtensions -> {
                                            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                            if (bmp != null) {
                                                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                                                canvas.drawBitmap(bmp, null, rect, paint)
                                                bmp.recycle()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        picCounter++
                    }
                    "p:graphicFrame" -> {
                        val gfRaw = captureSubtreeXml(parser)
                        val rect = extractRawRect(gfRaw)?.let { mapRect(it[0], it[1], it[2], it[3]) }
                        if (rect != null && gfRaw.contains("<a:tbl")) {
                            drawTable(canvas, gfRaw, rect, ptToPx, themeColors)
                        }
                    }
                }
            } else if (event == XmlPullParser.END_TAG && parser.name == "p:grpSp") {
                if (groupStack.isNotEmpty()) groupStack.removeLast()
            }
            event = parser.next()
        }
    }

    private fun readGroupXfrm(parser: XmlPullParser): DoubleArray {
        var pOffX = 0.0; var pOffY = 0.0; var pExtX = 1.0; var pExtY = 1.0
        var chOffX = 0.0; var chOffY = 0.0; var chExtX = 1.0; var chExtY = 1.0
        val startDepth = parser.depth
        while (true) {
            val ev = parser.next()
            if (ev == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "a:off" -> {
                        pOffX = parser.getAttributeValue(null, "x")?.toDoubleOrNull() ?: 0.0
                        pOffY = parser.getAttributeValue(null, "y")?.toDoubleOrNull() ?: 0.0
                    }
                    "a:ext" -> {
                        pExtX = parser.getAttributeValue(null, "cx")?.toDoubleOrNull() ?: 1.0
                        pExtY = parser.getAttributeValue(null, "cy")?.toDoubleOrNull() ?: 1.0
                    }
                    "a:chOff" -> {
                        chOffX = parser.getAttributeValue(null, "x")?.toDoubleOrNull() ?: 0.0
                        chOffY = parser.getAttributeValue(null, "y")?.toDoubleOrNull() ?: 0.0
                    }
                    "a:chExt" -> {
                        chExtX = parser.getAttributeValue(null, "cx")?.toDoubleOrNull() ?: 1.0
                        chExtY = parser.getAttributeValue(null, "cy")?.toDoubleOrNull() ?: 1.0
                    }
                    "p:sp", "p:pic", "p:grpSp", "p:graphicFrame" -> {
                        // Done reading grpSpPr; leave parser on first child? No, caller advances with parser.next(),
                        // so we must NOT consume child start tag—actually grpSpPr always precedes children and closes before them.
                    }
                }
            } else if (ev == XmlPullParser.END_TAG && parser.name == "p:grpSpPr") {
                break
            } else if (ev == XmlPullParser.END_TAG && parser.depth == startDepth) {
                break
            } else if (ev == XmlPullParser.END_DOCUMENT) {
                break
            }
        }
        return doubleArrayOf(pOffX, pOffY, pExtX, pExtY, chOffX, chOffY, chExtX, chExtY)
    }

    private fun skipTag(parser: XmlPullParser) {
        var depth = 1
        while (depth > 0) {
            when (parser.next()) {
                XmlPullParser.START_TAG -> depth++
                XmlPullParser.END_TAG -> depth--
                XmlPullParser.END_DOCUMENT -> break
            }
        }
    }

    private fun captureSubtreeXml(parser: XmlPullParser): String {
        val sb = StringBuilder()
        var depth = 0
        while (true) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> {
                    depth++
                    sb.append('<').append(parser.name)
                    for (i in 0 until parser.attributeCount) {
                        sb.append(' ')
                            .append(parser.getAttributeName(i))
                            .append("=\"")
                            .append(escapeAttr(parser.getAttributeValue(i)))
                            .append('"')
                    }
                    sb.append('>')
                }
                XmlPullParser.TEXT -> sb.append(escapeText(parser.text ?: ""))
                XmlPullParser.END_TAG -> {
                    sb.append("</").append(parser.name).append('>')
                    depth--
                    if (depth <= 0) break
                }
                XmlPullParser.END_DOCUMENT -> break
            }
            parser.next()
        }
        return sb.toString()
    }

    private fun escapeAttr(s: String): String =
        s.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;")

    private fun escapeText(s: String): String =
        s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun extractRawRect(xml: String): DoubleArray? {
        val xfrm = Regex("""<(?:p|a):xfrm\b.*?</(?:p|a):xfrm>""", RegexOption.DOT_MATCHES_ALL).find(xml)?.value ?: xml
        val off = Regex("<a:off\\s+[^>]*x=\"(-?\\d+)\"[^>]*y=\"(-?\\d+)\"").find(xfrm) ?: return null
        val ext = Regex("<a:ext\\s+[^>]*cx=\"(\\d+)\"[^>]*cy=\"(\\d+)\"").find(xfrm) ?: return null
        val x = off.groupValues[1].toDoubleOrNull() ?: 0.0
        val y = off.groupValues[2].toDoubleOrNull() ?: 0.0
        val w = ext.groupValues[1].toDoubleOrNull() ?: 0.0
        val h = ext.groupValues[2].toDoubleOrNull() ?: 0.0
        return doubleArrayOf(x, y, w, h)
    }

    private fun drawTable(
        canvas: Canvas,
        gfXml: String,
        rect: RectF,
        ptToPx: Float,
        themeColors: Map<String, Int>
    ) {
        val rows = Regex("""<a:tr\b.*?</a:tr>""", RegexOption.DOT_MATCHES_ALL).findAll(gfXml).map { it.value }.toList()
        if (rows.isEmpty()) return
        val rowH = rect.height() / rows.size.coerceAtLeast(1)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = android.graphics.Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
        }
        rows.forEachIndexed { rIdx, rXml ->
            val cells = Regex("""<a:tc\b.*?</a:tc>""", RegexOption.DOT_MATCHES_ALL).findAll(rXml).map { it.value }.toList()
            if (cells.isEmpty()) return@forEachIndexed
            val colW = rect.width() / cells.size.coerceAtLeast(1)
            cells.forEachIndexed { cIdx, cXml ->
                val cr = RectF(
                    rect.left + cIdx * colW,
                    rect.top + rIdx * rowH,
                    rect.left + (cIdx + 1) * colW,
                    rect.top + (rIdx + 1) * rowH
                )
                val fillColors = extractAllColors(cXml.substringAfter("<a:tcPr", ""), themeColors)
                if (fillColors.isNotEmpty()) {
                    canvas.drawRect(cr, Paint().apply { color = fillColors.first() })
                }
                canvas.drawRect(cr, borderPaint)
                drawTextBlock(canvas, cXml, cr, ptToPx, themeColors, isTitlePlaceholder = (rIdx == 0))
            }
        }
    }

    private fun drawSlideBackground(
        canvas: Canvas,
        outW: Float,
        outH: Float,
        slideXml: String,
        layoutXml: String,
        masterXml: String,
        relsMap: Map<String, String>,
        mediaEntries: Map<String, ByteArray>,
        themeColors: Map<String, Int>
    ) {
        val bgSources = listOf(slideXml, layoutXml, masterXml)
        for (src in bgSources) {
            if (src.isBlank()) continue
            val bgMatch = Regex("""<p:bg\b.*?</p:bg>""", RegexOption.DOT_MATCHES_ALL).find(src) ?: continue
            val bgXml = bgMatch.value

            val rId = Regex("r:embed\\s*=\\s*\"([^\"]+)\"").find(bgXml)?.groupValues?.getOrNull(1)
            if (rId != null) {
                val target = relsMap[rId]?.let { normalizePptPath("ppt/slides/", it) }
                val bytes = target?.let { mediaEntries[it] }
                if (bytes != null) {
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (bmp != null) {
                        canvas.drawBitmap(bmp, null, RectF(0f, 0f, outW, outH), Paint(Paint.FILTER_BITMAP_FLAG))
                        bmp.recycle()
                        return
                    }
                }
            }

            val gradColors = extractAllColors(bgXml, themeColors)
            if (bgXml.contains("<a:gradFill") && gradColors.size >= 2) {
                val p = Paint().apply {
                    shader = LinearGradient(0f, 0f, 0f, outH, gradColors.first(), gradColors.last(), Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, outW, outH, p)
                return
            }

            if (gradColors.isNotEmpty()) {
                canvas.drawColor(gradColors.first())
                return
            }
        }
        canvas.drawColor(android.graphics.Color.WHITE)
    }

    private fun drawShapeAndText(
        canvas: Canvas,
        spXml: String,
        rect: RectF,
        ptToPx: Float,
        themeColors: Map<String, Int>
    ) {
        val spPr = Regex("""<p:spPr\b.*?</p:spPr>""", RegexOption.DOT_MATCHES_ALL).find(spXml)?.value.orEmpty()
        val isRoundRect = spPr.contains("prst=\"roundRect\"")
        val isEllipse = spPr.contains("prst=\"ellipse\"")
        val cornerR = if (isRoundRect) (minOf(rect.width(), rect.height()) * 0.16f).coerceIn(10f, 44f) else 0f

        val spPrNoLn = spPr.replace(Regex("""<a:ln\b.*?</a:ln>""", RegexOption.DOT_MATCHES_ALL), "")
        if (!spPrNoLn.contains("<a:noFill")) {
            val fillColors = extractAllColors(spPrNoLn, themeColors)
            if (spPrNoLn.contains("<a:gradFill") && fillColors.size >= 2) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, fillColors.first(), fillColors.last(), Shader.TileMode.CLAMP)
                }
                drawGeom(canvas, rect, cornerR, isEllipse, p)
            } else if (spPrNoLn.contains("<a:solidFill") && fillColors.isNotEmpty()) {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = fillColors.first()
                }
                drawGeom(canvas, rect, cornerR, isEllipse, p)
            }
        }

        val lnXml = Regex("""<a:ln\b.*?</a:ln>""", RegexOption.DOT_MATCHES_ALL).find(spPr)?.value
        if (lnXml != null && !lnXml.contains("<a:noFill")) {
            val lnColors = extractAllColors(lnXml, themeColors)
            if (lnColors.isNotEmpty()) {
                val wEmu = Regex("w=\"(\\d+)\"").find(lnXml)?.groupValues?.getOrNull(1)?.toFloatOrNull() ?: 12700f
                val strokePx = ((wEmu / 12700f) * ptToPx).coerceIn(1.5f, 14f)
                val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = lnColors.first()
                    strokeWidth = strokePx
                }
                drawGeom(canvas, rect, cornerR, isEllipse, lp)
            }
        }

        val isTitle = spXml.contains("type=\"title\"") || spXml.contains("type=\"ctrTitle\"")
        val txBody = Regex("""<p:txBody\b.*?</p:txBody>""", RegexOption.DOT_MATCHES_ALL).find(spXml)?.value ?: return
        drawTextBlock(canvas, txBody, rect, ptToPx, themeColors, isTitlePlaceholder = isTitle)
    }

    private fun drawTextBlock(
        canvas: Canvas,
        txBody: String,
        rect: RectF,
        ptToPx: Float,
        themeColors: Map<String, Int>,
        isTitlePlaceholder: Boolean = false
    ) {
        val paras = Regex("""<a:p\b.*?</a:p>""", RegexOption.DOT_MATCHES_ALL).findAll(txBody).map { it.value }.toList()
        if (paras.isEmpty()) return

        val padX = (10f * ptToPx * 0.55f).coerceIn(6f, 28f)
        val padY = (6f * ptToPx * 0.55f).coerceIn(4f, 20f)
        val availW = (rect.width() - padX * 2).toInt().coerceAtLeast(24)

        val defaultPt = if (isTitlePlaceholder) 32f else 18f
        val defaultTextColor = themeColors["dk1"] ?: android.graphics.Color.parseColor("#0F172A")
        val ssb = SpannableStringBuilder()
        var firstAlign = if (isTitlePlaceholder) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL

        paras.forEachIndexed { pIdx, pXml ->
            if (pIdx == 0) {
                val algn = Regex("algn=\"([^\"]+)\"").find(pXml)?.groupValues?.getOrNull(1)
                firstAlign = when (algn) {
                    "ctr" -> Layout.Alignment.ALIGN_CENTER
                    "r" -> Layout.Alignment.ALIGN_OPPOSITE
                    "l" -> Layout.Alignment.ALIGN_NORMAL
                    else -> firstAlign
                }
            }
            val pPr = Regex("""<a:pPr\b.*?</a:pPr>""", RegexOption.DOT_MATCHES_ALL).find(pXml)?.value.orEmpty()
            val defRPr = Regex("""<a:defRPr\b.*?</a:defRPr>|<a:defRPr\b[^>]*/>""", RegexOption.DOT_MATCHES_ALL).find(pPr)?.value.orEmpty()
            val hasBullet = pPr.contains("<a:buChar") || pPr.contains("<a:buAutoNum")

            val runs = Regex("""<a:r\b.*?</a:r>""", RegexOption.DOT_MATCHES_ALL).findAll(pXml).map { it.value }.toList()
            if (runs.isEmpty()) {
                val fallbackText = extractXmlText(pXml)
                if (fallbackText.isNotBlank()) {
                    appendStyledSpan(ssb, (if (hasBullet) "• " else "") + fallbackText, defRPr, ptToPx, defaultPt, isTitlePlaceholder, defaultTextColor, themeColors)
                }
            } else {
                if (hasBullet) ssb.append("• ")
                for (rXml in runs) {
                    val t = extractXmlText(rXml)
                    if (t.isEmpty()) continue
                    val rPr = Regex("""<a:rPr\b.*?</a:rPr>|<a:rPr\b[^>]*/>""", RegexOption.DOT_MATCHES_ALL).find(rXml)?.value ?: defRPr
                    appendStyledSpan(ssb, t, rPr.ifBlank { defRPr }, ptToPx, defaultPt, isTitlePlaceholder, defaultTextColor, themeColors)
                }
            }
            if (pIdx < paras.lastIndex) ssb.append("\n")
        }

        if (ssb.isBlank()) return

        val baseTp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = defaultTextColor
            textSize = (defaultPt * ptToPx).coerceIn(14f, 96f)
        }
        val layout = StaticLayout.Builder.obtain(ssb, 0, ssb.length, baseTp, availW)
            .setAlignment(firstAlign)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()

        canvas.save()
        canvas.clipRect(rect)
        val anchor = Regex("anchor=\"([^\"]+)\"").find(txBody)?.groupValues?.getOrNull(1)
        val topOffset = when (anchor) {
            "ctr" -> ((rect.height() - layout.height) / 2f).coerceAtLeast(padY)
            "b" -> (rect.height() - layout.height - padY).coerceAtLeast(padY)
            else -> padY
        }
        canvas.translate(rect.left + padX, rect.top + topOffset)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun appendStyledSpan(
        ssb: SpannableStringBuilder,
        text: String,
        rPrXml: String,
        ptToPx: Float,
        defaultPt: Float,
        defaultBold: Boolean,
        defaultColor: Int,
        themeColors: Map<String, Int>
    ) {
        val start = ssb.length
        ssb.append(text)
        val end = ssb.length

        val szHundredths = Regex("\\bsz=\"(\\d+)\"").find(rPrXml)?.groupValues?.getOrNull(1)?.toFloatOrNull()
        val fontSizePx = if (szHundredths != null) {
            ((szHundredths / 100f) * ptToPx).coerceIn(12f, 140f)
        } else {
            (defaultPt * ptToPx).coerceIn(14f, 96f)
        }
        ssb.setSpan(AbsoluteSizeSpan(fontSizePx.toInt(), false), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val isBold = rPrXml.contains("b=\"1\"") || rPrXml.contains("b=\"true\"") || (defaultBold && !rPrXml.contains("b=\"0\""))
        val isItalic = rPrXml.contains("i=\"1\"") || rPrXml.contains("i=\"true\"")
        val style = when {
            isBold && isItalic -> Typeface.BOLD_ITALIC
            isBold -> Typeface.BOLD
            isItalic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        if (style != Typeface.NORMAL) {
            ssb.setSpan(StyleSpan(style), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        val colors = extractAllColors(rPrXml, themeColors)
        val col = colors.firstOrNull() ?: defaultColor
        ssb.setSpan(ForegroundColorSpan(col), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }

    private fun drawGeom(canvas: Canvas, rect: RectF, cornerR: Float, isEllipse: Boolean, paint: Paint) {
        when {
            isEllipse -> canvas.drawOval(rect, paint)
            cornerR > 0f -> canvas.drawRoundRect(rect, cornerR, cornerR, paint)
            else -> canvas.drawRect(rect, paint)
        }
    }

    private fun parseThemeColors(themeXml: String): Map<String, Int> {
        val map = mutableMapOf(
            "dk1" to android.graphics.Color.parseColor("#0F172A"),
            "lt1" to android.graphics.Color.WHITE,
            "tx1" to android.graphics.Color.parseColor("#0F172A"),
            "bg1" to android.graphics.Color.WHITE,
            "dk2" to android.graphics.Color.parseColor("#1E293B"),
            "lt2" to android.graphics.Color.parseColor("#F1F5F9"),
            "accent1" to android.graphics.Color.parseColor("#2563EB"),
            "accent2" to android.graphics.Color.parseColor("#F59E0B")
        )
        if (themeXml.isBlank()) return map
        for (key in listOf("dk1", "lt1", "dk2", "lt2", "accent1", "accent2", "accent3", "accent4", "accent5", "accent6")) {
            val tagMatch = Regex("""<a:$key>.*?</a:$key>""", RegexOption.DOT_MATCHES_ALL).find(themeXml)?.value ?: continue
            val hex = Regex("val=\"([0-9A-Fa-f]{6})\"").find(tagMatch)?.groupValues?.getOrNull(1) ?: continue
            runCatching { map[key] = android.graphics.Color.parseColor("#$hex") }
        }
        map["tx1"] = map["dk1"] ?: android.graphics.Color.BLACK
        map["bg1"] = map["lt1"] ?: android.graphics.Color.WHITE
        return map
    }

    private fun extractAllColors(xml: String, themeColors: Map<String, Int>): List<Int> {
        val list = mutableListOf<Int>()
        for (m in Regex("<a:srgbClr\\s+val=\"([0-9A-Fa-f]{6})\"").findAll(xml)) {
            runCatching { list.add(android.graphics.Color.parseColor("#${m.groupValues[1]}")) }
        }
        if (list.isEmpty()) {
            for (m in Regex("<a:schemeClr\\s+val=\"([^\"]+)\"").findAll(xml)) {
                themeColors[m.groupValues[1]]?.let { list.add(it) }
            }
        }
        return list
    }

    private fun extractXmlText(xml: String): String {
        return Regex("""<a:t[^>]*>(.*?)</a:t>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(xml)
            .joinToString("") {
                it.groupValues[1]
                    .replace("&amp;", "&")
                    .replace("&lt;", "<")
                    .replace("&gt;", ">")
                    .replace("&quot;", "\"")
                    .replace("&apos;", "'")
            }
    }

    private fun parseRels(relsXml: String): Map<String, String> {
        if (relsXml.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        val relRegex = Regex("""<Relationship\b[^>]*?>""", RegexOption.DOT_MATCHES_ALL)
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

    private fun normalizePptPath(baseDir: String, target: String): String {
        val clean = target.replace("\\", "/").trimStart('/')
        return when {
            clean.startsWith("ppt/") -> clean
            clean.startsWith("../") -> "ppt/" + clean.removePrefix("../")
            else -> baseDir + clean
        }
    }
}
