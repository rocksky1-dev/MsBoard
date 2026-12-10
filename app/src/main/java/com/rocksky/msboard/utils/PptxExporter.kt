package com.rocksky.msboard.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import com.rocksky.msboard.model.BoardBackground
import com.rocksky.msboard.model.BoardPage
import com.rocksky.msboard.model.PenStyle
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object PptxExporter {

    fun exportSlidesToPptxFile(
        pages: List<BoardPage>,
        outFile: File,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): File {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            exportSlidesToPptxStream(pages, fos, onProgress)
        }
        return outFile
    }

    fun exportSlidesToPptxUri(
        context: Context,
        pages: List<BoardPage>,
        uri: Uri,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        context.contentResolver.openOutputStream(uri)?.use { os ->
            exportSlidesToPptxStream(pages, os, onProgress)
        }
    }

    fun exportSlidesToPptxAndShare(
        context: Context,
        pages: List<BoardPage>,
        deckTitle: String = "MsBoard_Presentation",
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "${deckTitle}_${System.currentTimeMillis()}.pptx")
        exportSlidesToPptxFile(pages, outFile, onProgress)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, deckTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Export MsBoard PPTX"))
        return outFile
    }

    private fun exportSlidesToPptxStream(
        pages: List<BoardPage>,
        outputStream: OutputStream,
        onProgress: (current: Int, total: Int) -> Unit
    ) {
        val total = pages.size.coerceAtLeast(1)
        ZipOutputStream(outputStream).use { zos ->
            writeEntry(zos, "[Content_Types].xml", contentTypesXml(pages.size))
            writeEntry(zos, "_rels/.rels", rootRelsXml())
            writeEntry(zos, "ppt/presentation.xml", presentationXml(pages.size))
            writeEntry(zos, "ppt/_rels/presentation.xml.rels", presentationRelsXml(pages.size))
            writeEntry(zos, "ppt/slideLayouts/slideLayout1.xml", slideLayoutXml())
            writeEntry(zos, "ppt/slideMasters/slideMaster1.xml", slideMasterXml())
            writeEntry(zos, "ppt/slideMasters/_rels/slideMaster1.xml.rels", slideMasterRelsXml())

            pages.forEachIndexed { idx, page ->
                val slideNum = idx + 1
                onProgress(slideNum, total)
                val pngBytes = renderPageToPngBytes(page)
                writeBytesEntry(zos, "ppt/media/slide$slideNum.png", pngBytes)
                writeEntry(zos, "ppt/slides/slide$slideNum.xml", slideWithImageXml(slideNum))
                writeEntry(zos, "ppt/slides/_rels/slide$slideNum.xml.rels", slideRelsWithMediaXml(slideNum))
            }
        }
    }

    private fun renderPageToPngBytes(page: BoardPage): ByteArray {
        val w = 1280
        val h = 720
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgInt = page.customBackgroundColor ?: when (page.background) {
            BoardBackground.DARK_SLATE -> 0xFF0F172A.toInt()
            BoardBackground.BLACKBOARD -> 0xFF0F2419.toInt()
            else -> 0xFFFFFFFF.toInt()
        }
        canvas.drawColor(bgInt)

        page.backgroundBitmap?.let { bgBmp ->
            val scaled = Bitmap.createScaledBitmap(bgBmp, w, h, true)
            canvas.drawBitmap(scaled, 0f, 0f, null)
        }

        for (img in page.images) {
            canvas.drawBitmap(img.bitmap, img.position.x, img.position.y, null)
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val vibgyor = intArrayOf(
            0xFFFF1744.toInt(), 0xFFFF9100.toInt(), 0xFFFFEA00.toInt(),
            0xFF00E676.toInt(), 0xFF00B0FF.toInt(), 0xFF3D5AFE.toInt(), 0xFFD500F9.toInt()
        )
        for (stroke in page.strokes) {
            if (stroke.penStyle == PenStyle.LASER || stroke.points.isEmpty()) continue
            val baseAlpha = if (stroke.penStyle == PenStyle.HIGHLIGHTER) 0.35f else stroke.opacity
            paint.strokeWidth = stroke.width
            if (stroke.isRainbow && stroke.points.size > 1) {
                for (i in 1 until stroke.points.size) {
                    paint.color = vibgyor[(i / 3) % vibgyor.size]
                    paint.alpha = (baseAlpha * 255).toInt().coerceIn(10, 255)
                    canvas.drawLine(stroke.points[i - 1].x, stroke.points[i - 1].y, stroke.points[i].x, stroke.points[i].y, paint)
                }
            } else if (stroke.points.size == 1) {
                paint.color = stroke.color.toArgb()
                paint.alpha = (baseAlpha * 255).toInt().coerceIn(10, 255)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(stroke.points[0].x, stroke.points[0].y, stroke.width / 2f, paint)
                paint.style = Paint.Style.STROKE
            } else {
                paint.color = stroke.color.toArgb()
                paint.alpha = (baseAlpha * 255).toInt().coerceIn(10, 255)
                val path = Path().apply {
                    moveTo(stroke.points[0].x, stroke.points[0].y)
                    for (i in 1 until stroke.points.size) {
                        lineTo(stroke.points[i].x, stroke.points[i].y)
                    }
                }
                canvas.drawPath(path, paint)
            }
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (t in page.textItems) {
            textPaint.color = t.color.toArgb()
            textPaint.textSize = t.fontSizeSp * 1.4f
            textPaint.isFakeBoldText = t.isBold
            canvas.drawText(t.text, t.position.x, t.position.y + 24f, textPaint)
        }

        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 92, baos)
        bmp.recycle()
        return baos.toByteArray()
    }

    private fun writeEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }

    private fun writeBytesEntry(zos: ZipOutputStream, name: String, bytes: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun contentTypesXml(slideCount: Int): String {
        val slides = (1..slideCount).joinToString("\n") {
            "<Override PartName=\"/ppt/slides/slide$it.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.presentationml.slide+xml\"/>"
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Default Extension="png" ContentType="image/png"/>
  <Override PartName="/ppt/presentation.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.presentation.main+xml"/>
  <Override PartName="/ppt/slideMasters/slideMaster1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideMaster+xml"/>
  <Override PartName="/ppt/slideLayouts/slideLayout1.xml" ContentType="application/vnd.openxmlformats-officedocument.presentationml.slideLayout+xml"/>
  $slides
</Types>"""
    }

    private fun rootRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="ppt/presentation.xml"/>
</Relationships>"""

    private fun presentationXml(slideCount: Int): String {
        val sldIds = (1..slideCount).joinToString("\n") {
            "<p:sldId id=\"${255 + it}\" r:id=\"rId${it + 1}\"/>"
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:presentation xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:sldMasterIdLst><p:sldMasterId id="2147483648" r:id="rId1"/></p:sldMasterIdLst>
  <p:sldIdLst>$sldIds</p:sldIdLst>
  <p:sldSz cx="12192000" cy="6858000"/>
  <p:notesSz cx="6858000" cy="9144000"/>
</p:presentation>"""
    }

    private fun presentationRelsXml(slideCount: Int): String {
        val slideRels = (1..slideCount).joinToString("\n") {
            "<Relationship Id=\"rId${it + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/slide\" Target=\"slides/slide$it.xml\"/>"
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideMaster" Target="slideMasters/slideMaster1.xml"/>
  $slideRels
</Relationships>"""
    }

    private fun slideRelsWithMediaXml(slideNum: Int) = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="../media/slide$slideNum.png"/>
</Relationships>"""

    private fun slideMasterRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/slideLayout" Target="../slideLayouts/slideLayout1.xml"/>
</Relationships>"""

    private fun slideMasterXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldMaster xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/></p:spTree></p:cSld>
  <p:sldLayoutIdLst><p:sldLayoutId id="2147483649" r:id="rId1"/></p:sldLayoutIdLst>
</p:sldMaster>"""

    private fun slideLayoutXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sldLayout xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main" type="blank">
  <p:cSld><p:spTree><p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr><p:grpSpPr/></p:spTree></p:cSld>
</p:sldLayout>"""

    private fun slideWithImageXml(slideNum: Int): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr/>
      <p:pic>
        <p:nvPicPr><p:cNvPr id="2" name="Slide$slideNum"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>
        <p:blipFill><a:blip r:embed="rId2"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>
        <p:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="12192000" cy="6858000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
      </p:pic>
    </p:spTree>
  </p:cSld>
</p:sld>"""
}