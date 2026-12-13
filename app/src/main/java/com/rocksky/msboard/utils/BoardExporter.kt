package com.rocksky.msboard.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.PenStyle
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil
import kotlin.math.min

object BoardExporter {

    fun renderPageBitmap(
        page: BoardPage,
        widthPx: Int = 1280,
        heightPx: Int = 720,
        srcWidthPx: Int = 0,
        srcHeightPx: Int = 0
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawPageToCanvas(canvas, page, widthPx, heightPx, srcWidthPx, srcHeightPx)
        return bmp
    }

    fun renderFullBoardBitmap(
        pages: List<BoardPage>,
        pageW: Int = 960,
        pageH: Int = 540
    ): Bitmap {
        if (pages.isEmpty()) return renderPageBitmap(BoardPage(1), pageW, pageH)
        if (pages.size == 1) return renderPageBitmap(pages.first(), 1280, 720)
        val limited = pages.take(6)
        val cols = if (limited.size <= 2) limited.size else 2
        val rows = ceil(limited.size / cols.toFloat()).toInt()
        val gap = 16
        val totalW = cols * pageW + (cols + 1) * gap
        val totalH = rows * pageH + (rows + 1) * gap
        val out = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(0xFFE2E8F0.toInt())
        limited.forEachIndexed { idx, p ->
            val col = idx % cols
            val row = idx / cols
            val left = gap + col * (pageW + gap)
            val top = gap + row * (pageH + gap)
            val pageBmp = renderPageBitmap(p, 1280, 720)
            canvas.drawBitmap(pageBmp, null, Rect(left, top, left + pageW, top + pageH), null)
            pageBmp.recycle()
        }
        return out
    }

    fun saveBitmapPng(
        context: Context,
        bmp: Bitmap,
        fileName: String = "MsBoard_Capture_${System.currentTimeMillis()}.png"
    ): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MsBoard")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("MediaStore insert failed")
            resolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: throw IllegalStateException("Failed to open output stream")
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Saved to Pictures/MsBoard/$fileName"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "MsBoard").apply { mkdirs() }
            val outFile = File(dir, fileName)
            FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
            "Saved to ${outFile.absolutePath}"
        }
    }

    fun shareBitmapPng(
        context: Context,
        bmp: Bitmap,
        title: String = "Share MsBoard Capture"
    ) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "MsBoard_Capture_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
        shareFile(context, outFile, "image/png", title)
    }

    fun exportCompressed480pPdfAndShare(
        context: Context,
        pages: List<BoardPage>,
        jpegQuality: Int = 62
    ): File {
        val w480 = 854
        val h480 = 480
        val doc = PdfDocument()

        pages.forEachIndexed { index, page ->
            val rawBmp = Bitmap.createBitmap(w480, h480, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(rawBmp)
            canvas.save()
            canvas.scale(w480 / 1280f, h480 / 720f)
            drawPageToCanvas(canvas, page, 1280, 720)
            canvas.restore()

            val baos = ByteArrayOutputStream()
            rawBmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality, baos)
            val compressedBytes = baos.toByteArray()
            val compressedBmp = BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size)

            val pageInfo = PdfDocument.PageInfo.Builder(w480, h480, index + 1).create()
            val pdfPage = doc.startPage(pageInfo)
            pdfPage.canvas.drawBitmap(compressedBmp, null, Rect(0, 0, w480, h480), null)
            doc.finishPage(pdfPage)

            rawBmp.recycle()
            compressedBmp.recycle()
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "MsBoard_480p_Notes_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()

        shareFile(context, outFile, "application/pdf", "Send MsBoard 480p Compressed PDF")
        return outFile
    }

    fun exportAllPagesToPdfAndShare(
        context: Context,
        pages: List<BoardPage>,
        widthPx: Int = 1920,
        heightPx: Int = 1080
    ) {
        val doc = PdfDocument()
        pages.forEachIndexed { index, page ->
            val pageInfo = PdfDocument.PageInfo.Builder(widthPx, heightPx, index + 1).create()
            val pdfPage = doc.startPage(pageInfo)
            drawPageToCanvas(pdfPage.canvas, page, widthPx, heightPx)
            doc.finishPage(pdfPage)
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "MsBoard_Notes_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
        doc.close()

        shareFile(context, outFile, "application/pdf", "Share MsBoard PDF")
    }

    fun exportPageToPngAndShare(
        context: Context,
        page: BoardPage,
        widthPx: Int = 1920,
        heightPx: Int = 1080
    ) {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawPageToCanvas(canvas, page, widthPx, heightPx)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "MsBoard_Page_${page.id}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }

        shareFile(context, outFile, "image/png", "Share MsBoard PNG")
    }

    private fun shareFile(context: Context, file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "MsBoard Class Notes")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching { context.startActivity(chooser) }
        }
    }

    fun drawPageToCanvas(
        canvas: Canvas,
        page: BoardPage,
        w: Int,
        h: Int,
        srcWidthPx: Int = 0,
        srcHeightPx: Int = 0
    ) {
        val bgColor = page.customBackgroundColor ?: when (page.background) {
            BoardBackground.DARK_SLATE -> 0xFF0F172A.toInt()
            BoardBackground.BLACKBOARD -> 0xFF0F2419.toInt()
            else -> 0xFFFFFFFF.toInt()
        }
        canvas.drawColor(bgColor)

        page.backgroundBitmap?.takeIf { !it.isRecycled }?.let { bgBmp ->
            runCatching {
                val safeBmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && bgBmp.config == Bitmap.Config.HARDWARE) {
                    bgBmp.copy(Bitmap.Config.RGB_565, false)
                } else bgBmp
                if (safeBmp != null && !safeBmp.isRecycled) {
                    val bw = safeBmp.width.toFloat().coerceAtLeast(1f)
                    val bh = safeBmp.height.toFloat().coerceAtLeast(1f)
                    val bgScale = min(w.toFloat() / bw, h.toFloat() / bh)
                    val dw = (bw * bgScale).toInt().coerceAtLeast(1)
                    val dh = (bh * bgScale).toInt().coerceAtLeast(1)
                    val dx = (w - dw) / 2
                    val dy = (h - dh) / 2
                    canvas.drawBitmap(safeBmp, null, Rect(dx, dy, dx + dw, dy + dh), null)
                }
            }
        }

        // Compute actual source board bounds so full-screen content never clips or shrinks to half-screen
        val maxStrokeX = page.strokes.flatMap { it.points }.maxOfOrNull { it.x } ?: 0f
        val maxStrokeY = page.strokes.flatMap { it.points }.maxOfOrNull { it.y } ?: 0f
        val maxTextX = page.textItems.maxOfOrNull { it.position.x + 280f } ?: 0f
        val maxTextY = page.textItems.maxOfOrNull { it.position.y + it.fontSizeSp * 3.5f } ?: 0f
        val maxImgX = page.images.maxOfOrNull { it.position.x + it.sizeDp * 2.0f } ?: 0f
        val maxImgY = page.images.maxOfOrNull { it.position.y + it.sizeDp * 2.0f } ?: 0f

        val baseW = if (srcWidthPx > 200) srcWidthPx.toFloat() else 1280f
        val baseH = if (srcHeightPx > 150) srcHeightPx.toFloat() else 720f
        val srcW = maxOf(baseW, maxStrokeX + 36f, maxTextX + 36f, maxImgX + 36f)
        val srcH = maxOf(baseH, maxStrokeY + 36f, maxTextY + 36f, maxImgY + 36f)

        val fitScale = min(w.toFloat() / srcW, h.toFloat() / srcH)
        val offsetX = (w.toFloat() - srcW * fitScale) * 0.5f
        val offsetY = (h.toFloat() - srcH * fitScale) * 0.5f

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(fitScale, fitScale)

        // Draw inserted images preserving aspect ratio
        val imgDensityFactor = (srcH / 540f).coerceIn(1.2f, 3.0f)
        for (img in page.images.toList()) {
            runCatching {
                if (img.bitmap.isRecycled) return@runCatching
                val safeImg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && img.bitmap.config == Bitmap.Config.HARDWARE) {
                    img.bitmap.copy(Bitmap.Config.ARGB_8888, false)
                } else img.bitmap
                if (safeImg == null || safeImg.isRecycled) return@runCatching
                val boxPx = img.sizeDp * imgDensityFactor
                val bw = safeImg.width.toFloat().coerceAtLeast(1f)
                val bh = safeImg.height.toFloat().coerceAtLeast(1f)
                val scale = min(boxPx / bw, boxPx / bh)
                val dw = bw * scale
                val dh = bh * scale
                val dst = RectF(img.position.x, img.position.y, img.position.x + dw, img.position.y + dh)
                canvas.drawBitmap(safeImg, null, dst, null)
            }
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in page.strokes) {
            if (stroke.penStyle == PenStyle.STAR_STAMP && stroke.points.isNotEmpty()) {
                val starR = (stroke.width * 2.1f).coerceIn(12f, 39f)
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF59E0B.toInt(); style = Paint.Style.FILL }
                var lastPt = stroke.points.first()
                fun drawStarAt(cx: Float, cy: Float) {
                    val sp = Path()
                    for (k in 0 until 10) {
                        val r = if (k % 2 == 0) starR else starR * 0.44f
                        val ang = (-90.0 + k * 36.0) * Math.PI / 180.0
                        val px = cx + (r * kotlin.math.cos(ang)).toFloat()
                        val py = cy + (r * kotlin.math.sin(ang)).toFloat()
                        if (k == 0) sp.moveTo(px, py) else sp.lineTo(px, py)
                    }
                    sp.close()
                    canvas.drawPath(sp, starPaint)
                }
                drawStarAt(lastPt.x, lastPt.y)
                for (i in 1 until stroke.points.size) {
                    val pt = stroke.points[i]
                    if (kotlin.math.hypot(pt.x - lastPt.x, pt.y - lastPt.y) >= starR * 2.1f) {
                        drawStarAt(pt.x, pt.y)
                        lastPt = pt
                    }
                }
                continue
            }
            if (stroke.penStyle == PenStyle.LASER || stroke.points.isEmpty()) continue
            val baseAlpha = if (stroke.penStyle == PenStyle.HIGHLIGHTER) 0.35f else stroke.opacity
            paint.strokeWidth = stroke.width
            if (stroke.isRainbow && stroke.points.size > 1) {
                val vibgyor = intArrayOf(
                    0xFFFF1744.toInt(), 0xFFFF9100.toInt(), 0xFFFFEA00.toInt(),
                    0xFF00E676.toInt(), 0xFF00B0FF.toInt(), 0xFF3D5AFE.toInt(), 0xFFD500F9.toInt()
                )
                for (i in 1 until stroke.points.size) {
                    val p0 = stroke.points[i - 1]
                    val p1 = stroke.points[i]
                    paint.color = vibgyor[(i / 3) % vibgyor.size]
                    paint.alpha = (baseAlpha * 255).toInt().coerceIn(10, 255)
                    canvas.drawLine(p0.x, p0.y, p1.x, p1.y, paint)
                }
            } else {
                paint.color = stroke.color.toArgb()
                paint.alpha = (baseAlpha * 255).toInt().coerceIn(10, 255)
                val path = Path()
                path.moveTo(stroke.points.first().x, stroke.points.first().y)
                for (i in 1 until stroke.points.size) {
                    path.lineTo(stroke.points[i].x, stroke.points[i].y)
                }
                canvas.drawPath(path, paint)
            }
        }

        val textDensity = (srcH / 460f).coerceIn(1.35f, 3.0f)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        for (item in page.textItems) {
            textPaint.color = item.color.toArgb()
            textPaint.textSize = item.fontSizeSp * textDensity
            textPaint.isFakeBoldText = item.isBold
            textPaint.typeface = BoardFontCatalog.resolveTypeface(item.fontStyleName, item.isBold)
            val maxWrapW = (if (item.maxWidthPx > 0f) item.maxWidthPx else (srcW - item.position.x - 24f)).coerceAtLeast(120f).toInt()
            val layout = StaticLayout.Builder
                .obtain(item.text, 0, item.text.length, textPaint, maxWrapW)
                .setAlignment(if (item.textAlign == "center") Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(false)
                .build()
            if (item.bgColor != null) {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = item.bgColor.toArgb() }
                val pad = 10f * textDensity
                val boxRect = RectF(
                    item.position.x - pad * 0.4f,
                    item.position.y - pad * 0.4f,
                    item.position.x + layout.width + pad,
                    item.position.y + layout.height + pad * 0.6f
                )
                canvas.drawRoundRect(boxRect, 12f * textDensity, 12f * textDensity, bgPaint)
            }
            canvas.save()
            canvas.translate(item.position.x, item.position.y)
            layout.draw(canvas)
            canvas.restore()
        }

        canvas.restore()

        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x8864748B.toInt()
            textSize = (h * 0.028f).coerceIn(14f, 24f)
        }
        canvas.drawText("MsBoard - ${page.title}", 24f, h - 18f, wmPaint)
    }
}
