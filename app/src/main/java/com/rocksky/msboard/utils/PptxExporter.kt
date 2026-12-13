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
        srcWidthPx: Int = 0,
        srcHeightPx: Int = 0,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): File {
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            exportSlidesToPptxStream(pages, fos, onProgress, srcWidthPx, srcHeightPx)
        }
        return outFile
    }

    fun exportSlidesToPptxUri(
        context: Context,
        pages: List<BoardPage>,
        uri: Uri,
        srcWidthPx: Int = 0,
        srcHeightPx: Int = 0,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ) {
        context.contentResolver.openOutputStream(uri)?.use { os ->
            exportSlidesToPptxStream(pages, os, onProgress, srcWidthPx, srcHeightPx)
        }
    }

    fun exportSlidesToPptxAndShare(
        context: Context,
        pages: List<BoardPage>,
        deckTitle: String = "MsBoard_Presentation",
        srcWidthPx: Int = 0,
        srcHeightPx: Int = 0,
        onProgress: (current: Int, total: Int) -> Unit = { _, _ -> }
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, "${deckTitle}_${System.currentTimeMillis()}.pptx")
        exportSlidesToPptxFile(pages, outFile, srcWidthPx, srcHeightPx, onProgress)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, deckTitle)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Export MsBoard PPTX").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            runCatching { context.startActivity(chooser) }
        }
        return outFile
    }

    private fun exportSlidesToPptxStream(
        pages: List<BoardPage>,
        outputStream: OutputStream,
        onProgress: (current: Int, total: Int) -> Unit,
        srcWidthPx: Int = 0,
        srcHeightPx: Int = 0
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
                val quiz = page.quizSlidePayload
                val tplData = page.templateSlideData
                if (quiz != null) {
                    val bgOnly = page.copy(textItems = emptyList(), strokes = emptyList(), images = emptyList())
                    val pngBytes = renderPageToPngBytes(bgOnly, srcWidthPx, srcHeightPx)
                    writeBytesEntry(zos, "ppt/media/slide$slideNum.png", pngBytes)
                    writeEntry(zos, "ppt/slides/slide$slideNum.xml", quizSlideXml(slideNum, quiz, page))
                } else if (tplData != null) {
                    val bgWithVisuals = page.copy(textItems = emptyList())
                    val pngBytes = renderPageToPngBytes(bgWithVisuals, srcWidthPx, srcHeightPx)
                    writeBytesEntry(zos, "ppt/media/slide$slideNum.png", pngBytes)
                    writeEntry(zos, "ppt/slides/slide$slideNum.xml", templateSlideXml(slideNum, tplData, page))
                } else {
                    val pngBytes = renderPageToPngBytes(page, srcWidthPx, srcHeightPx)
                    writeBytesEntry(zos, "ppt/media/slide$slideNum.png", pngBytes)
                    writeEntry(zos, "ppt/slides/slide$slideNum.xml", slideWithImageXml(slideNum))
                }
                writeEntry(zos, "ppt/slides/_rels/slide$slideNum.xml.rels", slideRelsWithMediaXml(slideNum))
            }
        }
    }

    private fun renderPageToPngBytes(page: BoardPage, srcWidthPx: Int = 0, srcHeightPx: Int = 0): ByteArray {
        val bmp = BoardExporter.renderPageBitmap(page, 1280, 720, srcWidthPx, srcHeightPx)
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 95, baos)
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

    private fun xmlEscape(raw: String): String {
        return raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun buildTextShapeXml(
        id: Int,
        name: String,
        xNorm: Double,
        yNorm: Double,
        wNorm: Double,
        hNorm: Double,
        text: String,
        fontPt: Int,
        bold: Boolean,
        centerAlign: Boolean,
        colorHex: String = "0F172A",
        fontFamily: String = "Aptos"
    ): String {
        val slideW = 12192000.0
        val slideH = 6858000.0
        val x = (xNorm * slideW).toLong()
        val y = (yNorm * slideH).toLong()
        val w = (wNorm * slideW).toLong()
        val h = (hNorm * slideH).toLong()
        val sz = fontPt * 100
        val bAttr = if (bold) "1" else "0"
        val algn = if (centerAlign) "ctr" else "l"
        val paras = text.split("\n").joinToString("") { line ->
            val safe = xmlEscape(line)
            "<a:p><a:pPr algn=\"$algn\"/><a:r><a:rPr lang=\"en-US\" sz=\"$sz\" b=\"$bAttr\" dirty=\"0\"><a:solidFill><a:srgbClr val=\"${colorHex.removePrefix("#")}\"/></a:solidFill><a:latin typeface=\"$fontFamily\"/><a:ea typeface=\"$fontFamily\"/><a:cs typeface=\"$fontFamily\"/></a:rPr><a:t>$safe</a:t></a:r></a:p>"
        }
        return """
      <p:sp>
        <p:nvSpPr><p:cNvPr id="$id" name="$name"/><p:cNvSpPr txBox="1"/><p:nvPr/></p:nvSpPr>
        <p:spPr>
          <a:xfrm><a:off x="$x" y="$y"/><a:ext cx="$w" cy="$h"/></a:xfrm>
          <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
          <a:noFill/>
        </p:spPr>
        <p:txBody>
          <a:bodyPr wrap="square" anchor="ctr" lIns="45720" tIns="22860" rIns="45720" bIns="22860"><a:normAutofit/></a:bodyPr>
          <a:lstStyle/>
          $paras
        </p:txBody>
      </p:sp>"""
    }

    private fun templateSlideXml(slideNum: Int, data: com.rocksky.msboard.model.TemplateSlidePayload, page: BoardPage): String {
        val spec = com.rocksky.msboard.ppt.PptTemplateRegistry.findById(data.templateId)
        val shapes = buildString {
            if (spec != null) {
                var shapeId = 3
                for (ph in spec.placeholders) {
                    val liveEdited = page.textItems.firstOrNull { it.placeholderId == ph.id }?.text?.trim()
                    val txt = (liveEdited ?: data.fields[ph.id])?.trim().orEmpty()
                    if (txt.isEmpty()) continue
                    append(
                        buildTextShapeXml(
                            id = shapeId++,
                            name = ph.id,
                            xNorm = ph.xNorm.toDouble(),
                            yNorm = ph.yNorm.toDouble(),
                            wNorm = ph.wNorm.toDouble(),
                            hNorm = ph.hNorm.toDouble(),
                            text = txt,
                            fontPt = data.fittedFontPt[ph.id] ?: ph.fontSizePt,
                            bold = ph.isBold,
                            centerAlign = ph.align == com.rocksky.msboard.ppt.PlaceholderAlign.CENTER,
                            colorHex = ph.colorHex,
                            fontFamily = ph.fontFamily
                        )
                    )
                }
            }
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr/>
      <p:pic>
        <p:nvPicPr><p:cNvPr id="2" name="TemplateBg$slideNum"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>
        <p:blipFill><a:blip r:embed="rId2"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>
        <p:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="12192000" cy="6858000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
      </p:pic>$shapes
    </p:spTree>
  </p:cSld>
</p:sld>"""
    }

    private fun quizSlideXml(slideNum: Int, q: com.rocksky.msboard.model.QuizSlidePayload, page: BoardPage): String {
        val quizSpec = com.rocksky.msboard.ppt.PptTemplateRegistry.quizTemplate
        val liveQ = page.textItems.firstOrNull { it.placeholderId == "question" }?.text?.trim() ?: q.question
        val liveA = page.textItems.firstOrNull { it.placeholderId == "opt_a" }?.text?.trim() ?: q.optA
        val liveB = page.textItems.firstOrNull { it.placeholderId == "opt_b" }?.text?.trim() ?: q.optB
        val liveC = page.textItems.firstOrNull { it.placeholderId == "opt_c" }?.text?.trim() ?: q.optC
        val liveD = page.textItems.firstOrNull { it.placeholderId == "opt_d" }?.text?.trim() ?: q.optD
        val qPt = when {
            liveQ.length > 170 -> 18
            liveQ.length > 105 -> 21
            else -> 24
        }
        fun optPt(s: String): Int = when {
            s.length > 48 -> 13
            s.length > 28 -> 15
            else -> 18
        }
        val valueMap = mapOf(
            "question" to (liveQ to qPt),
            "opt_a" to (liveA to optPt(liveA)),
            "opt_b" to (liveB to optPt(liveB)),
            "opt_c" to (liveC to optPt(liveC)),
            "opt_d" to (liveD to optPt(liveD))
        )
        val shapes = buildString {
            var shapeId = 3
            for (ph in quizSpec.placeholders) {
                val (txt, pt) = valueMap[ph.id] ?: continue
                append(
                    buildTextShapeXml(
                        id = shapeId++,
                        name = ph.id,
                        xNorm = ph.xNorm.toDouble(),
                        yNorm = ph.yNorm.toDouble(),
                        wNorm = ph.wNorm.toDouble(),
                        hNorm = ph.hNorm.toDouble(),
                        text = txt,
                        fontPt = pt,
                        bold = ph.isBold,
                        centerAlign = ph.align == com.rocksky.msboard.ppt.PlaceholderAlign.CENTER,
                        colorHex = ph.colorHex,
                        fontFamily = ph.fontFamily
                    )
                )
            }
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<p:sld xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main">
  <p:cSld>
    <p:spTree>
      <p:nvGrpSpPr><p:cNvPr id="1" name=""/><p:cNvGrpSpPr/><p:nvPr/></p:nvGrpSpPr>
      <p:grpSpPr/>
      <p:pic>
        <p:nvPicPr><p:cNvPr id="2" name="QuizBg$slideNum"/><p:cNvPicPr><a:picLocks noChangeAspect="1"/></p:cNvPicPr><p:nvPr/></p:nvPicPr>
        <p:blipFill><a:blip r:embed="rId2"/><a:stretch><a:fillRect/></a:stretch></p:blipFill>
        <p:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="12192000" cy="6858000"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></p:spPr>
      </p:pic>$shapes
    </p:spTree>
  </p:cSld>
</p:sld>"""
    }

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