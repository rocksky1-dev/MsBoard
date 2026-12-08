package com.rocksky.msboard.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.PenStyle
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object BoardExporter {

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

            // Compress slide to low-KB JPEG byte stream then attach onto PDF page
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
        context.startActivity(Intent.createChooser(shareIntent, title))
    }

    private fun drawPageToCanvas(canvas: Canvas, page: BoardPage, w: Int, h: Int) {
        val bgColor = when (page.background) {
            BoardBackground.WHITE, BoardBackground.LIGHT_GRID, BoardBackground.GRAPH_PAPER, BoardBackground.RULED -> 0xFFFFFFFF.toInt()
            BoardBackground.DARK_SLATE -> 0xFF0F172A.toInt()
            BoardBackground.BLACKBOARD -> 0xFF0F2419.toInt()
        }
        canvas.drawColor(bgColor)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in page.strokes) {
            if (stroke.penStyle == PenStyle.LASER || stroke.points.isEmpty()) continue
            paint.color = stroke.color.toArgb()
            val baseAlpha = if (stroke.penStyle == PenStyle.HIGHLIGHTER) 0.35f else stroke.opacity
            paint.alpha = (baseAlpha * 255).toInt().coerceIn(10, 255)
            paint.strokeWidth = stroke.width
            val path = Path()
            path.moveTo(stroke.points.first().x, stroke.points.first().y)
            for (i in 1 until stroke.points.size) {
                path.lineTo(stroke.points[i].x, stroke.points[i].y)
            }
            canvas.drawPath(path, paint)
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 28f }
        for (item in page.textItems) {
            textPaint.color = item.color.toArgb()
            textPaint.textSize = item.fontSizeSp * 1.5f
            textPaint.isFakeBoldText = item.isBold
            canvas.drawText(item.text, item.position.x, item.position.y + 30f, textPaint)
        }

        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x8864748B.toInt()
            textSize = 22f
        }
        canvas.drawText("MsBoard - ${page.title}", 32f, h - 28f, wmPaint)
    }
}
